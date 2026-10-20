package com.livingyuji.modmail.services;

import com.livingyuji.modmail.config.MessageConfig;
import com.livingyuji.modmail.config.ModMailConfig;
import com.livingyuji.modmail.discord.DiscordWebhookService;
import com.livingyuji.modmail.models.*;
import com.livingyuji.modmail.permissions.PermissionChecker;
import com.livingyuji.modmail.storage.DatabaseService;
import com.livingyuji.modmail.util.TextUtil;
import com.livingyuji.modmail.util.TranscriptUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Confidential Staff Report Service.
 * CRITICAL SECURITY INVARIANT:
 * All retrieval and modification operations STRICTLY require server-authoritative OP status.
 * Developed and credited to LivingYuji.
 */
public class StaffReportService {
    private final Logger logger;
    private final ModMailConfig config;
    private final MessageConfig messages;
    private final DatabaseService database;
    private final DiscordWebhookService discord;

    private final Map<UUID, Long> reportCooldowns = new ConcurrentHashMap<>();
    private final Set<UUID> reportDebounce = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public StaffReportService(Logger logger, ModMailConfig config, MessageConfig messages,
                              DatabaseService database, DiscordWebhookService discord) {
        this.logger = logger;
        this.config = config;
        this.messages = messages;
        this.database = database;
        this.discord = discord;
    }

    public CompletableFuture<StaffReport> submitStaffReport(Player reporter, String accusedStaffName, String category,
                                                           String description, String incidentTime, String evidenceUrl, String witnesses) {
        if (reporter == null) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Reporter cannot be null"));
        }

        if (!reportDebounce.add(reporter.getUniqueId())) {
            reporter.sendMessage(TextUtil.colorize("&cPlease wait a moment before submitting again."));
            return CompletableFuture.completedFuture(null);
        }

        try {
            long now = System.currentTimeMillis();
            Long last = reportCooldowns.get(reporter.getUniqueId());
            if (last != null) {
                long elapsed = (now - last) / 1000;
                if (elapsed < config.getReportCooldownSeconds()) {
                    long remaining = config.getReportCooldownSeconds() - elapsed;
                    reporter.sendMessage(messages.format("report-cooldown", "seconds", String.valueOf(remaining)));
                    return CompletableFuture.completedFuture(null);
                }
            }

            return database.getNextStaffReportSequence().thenCompose(seq -> {
                String id = String.format("SR-%06d", seq);
                StaffReport report = new StaffReport(
                        id,
                        reporter.getUniqueId(),
                        reporter.getName(),
                        accusedStaffName,
                        category,
                        description,
                        incidentTime,
                        evidenceUrl,
                        witnesses,
                        StaffReportStatus.PENDING,
                        null,
                        null,
                        null,
                        now,
                        now
                );

                return database.saveStaffReport(report).thenApply(v -> {
                    reportCooldowns.put(reporter.getUniqueId(), now);
                    reporter.sendMessage(messages.format("staff-report-submitted", "id", id));

                    // Alert ONLY true server Operators online. Normal staff are NEVER alerted!
                    String opAlert = TextUtil.colorize("&4[&cModMail Confidential&4] &eA new staff complaint has been filed: &c" + id + " &7(Operators Only)");
                    for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                        if (onlinePlayer.isOp()) {
                            onlinePlayer.sendMessage(opAlert);
                        }
                    }

                    // Dispatch ONLY to dedicated staff-reports webhook (never fallback)
                    discord.sendStaffReport(report);

                    // Audit log
                    database.logAudit(new AuditLogEntry(0, "CREATE_STAFF_REPORT", reporter.getUniqueId(), reporter.getName(), id, "Confidential Complaint Filed", now));
                    return report;
                });
            });
        } finally {
            reportDebounce.remove(reporter.getUniqueId());
        }
    }

    /**
     * Retrieves a staff report if and ONLY if sender is an authoritative OP.
     * Non-OP senders receive empty and do not learn if ID exists.
     */
    public CompletableFuture<Optional<StaffReport>> getStaffReport(CommandSender sender, String reportId) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            // Generic security response - do not reveal if guessed ID exists
            sender.sendMessage(messages.get("staff-report-denied"));
            UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("UNKNOWN".getBytes());
            database.logAudit(new AuditLogEntry(0, "UNAUTHORIZED_STAFF_REPORT_ACCESS_ATTEMPT", actorUuid, sender.getName(), reportId, "Non-OP Access Denied", System.currentTimeMillis()));
            return CompletableFuture.completedFuture(Optional.empty());
        }

        return database.getStaffReport(reportId).thenApply(opt -> {
            opt.ifPresent(report -> {
                UUID opUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
                database.logAudit(new AuditLogEntry(0, "OP_VIEW_STAFF_REPORT", opUuid, sender.getName(), reportId, "Viewed by Operator", System.currentTimeMillis()));
            });
            return opt;
        });
    }

    public CompletableFuture<List<StaffReport>> getPendingReports(CommandSender sender) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return CompletableFuture.completedFuture(Collections.emptyList());
        }
        return database.getPendingStaffReports();
    }

    public CompletableFuture<List<StaffReport>> getAllReports(CommandSender sender, int page, int pageSize) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return CompletableFuture.completedFuture(Collections.emptyList());
        }
        return database.getAllStaffReports(page, pageSize);
    }

    public CompletableFuture<Boolean> updateStatus(CommandSender sender, String reportId, StaffReportStatus newStatus, String resolutionNote) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return CompletableFuture.completedFuture(false);
        }

        return database.getStaffReport(reportId).thenCompose(optReport -> {
            if (optReport.isEmpty()) {
                sender.sendMessage(TextUtil.colorize("&cStaff report &e" + reportId + " &cnot found."));
                return CompletableFuture.completedFuture(false);
            }

            StaffReport report = optReport.get();
            StaffReportStatus oldStatus = report.getStatus();
            long now = System.currentTimeMillis();

            report.setStatus(newStatus);
            if (resolutionNote != null && !resolutionNote.isEmpty()) {
                report.setResolutionNote(resolutionNote);
            }
            if (sender instanceof Player opPlayer) {
                report.setAssignedOpUuid(opPlayer.getUniqueId());
                report.setAssignedOpName(opPlayer.getName());
            }
            report.setUpdatedAt(now);

            UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
            StatusHistoryEntry entry = new StatusHistoryEntry(0, reportId, CaseType.STAFF_REPORT, actorUuid, sender.getName(), oldStatus.name(), newStatus.name(), resolutionNote, now);

            return database.updateStaffReport(report)
                    .thenCompose(v -> database.addStatusHistory(entry))
                    .thenApply(v -> {
                        sender.sendMessage(TextUtil.colorize("&aStaff complaint &e" + reportId + " &astatus set to " + newStatus.getFormatted()));
                        database.logAudit(new AuditLogEntry(0, "OP_STAFF_REPORT_STATUS_CHANGE", actorUuid, sender.getName(), reportId, oldStatus.name() + " -> " + newStatus.name(), now));
                        return true;
                    });
        });
    }

    public CompletableFuture<Boolean> addNote(CommandSender sender, String reportId, String note) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return CompletableFuture.completedFuture(false);
        }

        return database.getStaffReport(reportId).thenCompose(optReport -> {
            if (optReport.isEmpty()) {
                sender.sendMessage(TextUtil.colorize("&cStaff report &e" + reportId + " &cnot found."));
                return CompletableFuture.completedFuture(false);
            }

            long now = System.currentTimeMillis();
            UUID authorUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
            CaseNote caseNote = new CaseNote(0, reportId, CaseType.STAFF_REPORT, authorUuid, sender.getName(), note, now);

            return database.addCaseNote(caseNote).thenApply(v -> {
                sender.sendMessage(TextUtil.colorize("&bConfidential OP note added to staff report &e" + reportId));
                database.logAudit(new AuditLogEntry(0, "OP_STAFF_REPORT_NOTE", authorUuid, sender.getName(), reportId, "Added Confidential Note", now));
                return true;
            });
        });
    }

    public CompletableFuture<String> exportTranscript(CommandSender sender, String reportId) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return CompletableFuture.completedFuture(null);
        }

        return database.getStaffReport(reportId).thenCompose(optReport -> {
            if (optReport.isEmpty()) return CompletableFuture.completedFuture(null);
            StaffReport report = optReport.get();

            return database.getCaseNotes(reportId, CaseType.STAFF_REPORT).thenCompose(notes ->
                    database.getStatusHistory(reportId).thenApply(history -> {
                        UUID opUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
                        database.logAudit(new AuditLogEntry(0, "OP_STAFF_REPORT_EXPORT", opUuid, sender.getName(), reportId, "Transcript Exported", System.currentTimeMillis()));
                        return TranscriptUtil.buildStaffReportTranscript(report, notes, history);
                    })
            );
        });
    }
}
