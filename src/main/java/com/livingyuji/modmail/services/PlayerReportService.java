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

public class PlayerReportService {
    private final Logger logger;
    private final ModMailConfig config;
    private final MessageConfig messages;
    private final DatabaseService database;
    private final DiscordWebhookService discord;

    private final Map<UUID, Long> reportCooldowns = new ConcurrentHashMap<>();
    private final Set<UUID> reportDebounce = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public PlayerReportService(Logger logger, ModMailConfig config, MessageConfig messages,
                               DatabaseService database, DiscordWebhookService discord) {
        this.logger = logger;
        this.config = config;
        this.messages = messages;
        this.database = database;
        this.discord = discord;
    }

    public CompletableFuture<PlayerReport> createReport(Player reporter, String accusedName, ReportCategory category,
                                                        String description, String incidentTime, String evidenceUrl, String witnesses) {
        if (reporter == null) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Reporter cannot be null"));
        }

        if (!reportDebounce.add(reporter.getUniqueId())) {
            reporter.sendMessage(TextUtil.colorize("&cPlease wait a moment before submitting again."));
            return CompletableFuture.completedFuture(null);
        }

        try {
            // Self report check
            if (!config.isAllowSelfReport() && accusedName != null && accusedName.equalsIgnoreCase(reporter.getName())) {
                reporter.sendMessage(messages.get("report-self-denied"));
                return CompletableFuture.completedFuture(null);
            }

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

            Player accusedPlayer = Bukkit.getPlayerExact(accusedName);
            UUID accusedUuid = accusedPlayer != null ? accusedPlayer.getUniqueId() : null;

            return database.getNextReportSequence().thenCompose(seq -> {
                String id = String.format("RPT-%06d", seq);
                PlayerReport report = new PlayerReport(
                        id,
                        reporter.getUniqueId(),
                        reporter.getName(),
                        accusedUuid,
                        accusedName,
                        category,
                        description,
                        incidentTime,
                        evidenceUrl,
                        witnesses,
                        ReportStatus.PENDING,
                        TicketPriority.MEDIUM,
                        null,
                        null,
                        null,
                        now,
                        now
                );

                return database.savePlayerReport(report).thenApply(v -> {
                    reportCooldowns.put(reporter.getUniqueId(), now);
                    reporter.sendMessage(messages.format("report-submitted", "id", id));

                    // Alert staff
                    String alert = TextUtil.colorize("&8[&bModMail&8] &cNew report &e" + id + " &cagainst &f" + accusedName + " &7[" + category.getDisplayName() + "]");
                    for (Player staff : Bukkit.getOnlinePlayers()) {
                        if (PermissionChecker.canViewReports(staff)) {
                            staff.sendMessage(alert);
                        }
                    }

                    // Webhook
                    discord.sendPlayerReport(report);
                    database.logAudit(new AuditLogEntry(0, "CREATE_REPORT", reporter.getUniqueId(), reporter.getName(), id, "Accused: " + accusedName, now));
                    return report;
                });
            });
        } finally {
            reportDebounce.remove(reporter.getUniqueId());
        }
    }

    public CompletableFuture<Boolean> claimReport(Player staff, String reportId) {
        if (!PermissionChecker.canManageReports(staff)) {
            staff.sendMessage(messages.get("no-permission"));
            return CompletableFuture.completedFuture(false);
        }

        return database.getPlayerReport(reportId).thenCompose(optReport -> {
            if (optReport.isEmpty()) {
                staff.sendMessage(messages.format("report-not-found", "id", reportId));
                return CompletableFuture.completedFuture(false);
            }

            PlayerReport report = optReport.get();
            report.setAssignedStaffUuid(staff.getUniqueId());
            report.setAssignedStaffName(staff.getName());
            if (report.getStatus() == ReportStatus.PENDING) {
                report.setStatus(ReportStatus.UNDER_REVIEW);
            }
            report.setUpdatedAt(System.currentTimeMillis());

            return database.updatePlayerReport(report).thenApply(v -> {
                staff.sendMessage(TextUtil.colorize("&aYou have claimed investigation for report &e" + reportId));
                database.logAudit(new AuditLogEntry(0, "CLAIM_REPORT", staff.getUniqueId(), staff.getName(), reportId, "Claimed", System.currentTimeMillis()));
                return true;
            });
        });
    }

    public CompletableFuture<Boolean> updateStatus(CommandSender sender, String reportId, ReportStatus newStatus, String actionTaken, String reason) {
        if (!PermissionChecker.canManageReports(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return CompletableFuture.completedFuture(false);
        }

        return database.getPlayerReport(reportId).thenCompose(optReport -> {
            if (optReport.isEmpty()) {
                sender.sendMessage(messages.format("report-not-found", "id", reportId));
                return CompletableFuture.completedFuture(false);
            }

            PlayerReport report = optReport.get();
            ReportStatus oldStatus = report.getStatus();
            long now = System.currentTimeMillis();

            report.setStatus(newStatus);
            if (actionTaken != null && !actionTaken.isEmpty()) {
                report.setActionTaken(actionTaken);
            }
            report.setUpdatedAt(now);

            UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
            StatusHistoryEntry entry = new StatusHistoryEntry(0, reportId, CaseType.PLAYER_REPORT, actorUuid, sender.getName(), oldStatus.name(), newStatus.name(), reason, now);

            return database.updatePlayerReport(report)
                    .thenCompose(v -> database.addStatusHistory(entry))
                    .thenApply(v -> {
                        sender.sendMessage(TextUtil.colorize("&aReport &e" + reportId + " &astatus updated to " + newStatus.getFormatted()));
                        discord.sendPlayerReportStatusChanged(report, sender.getName(), oldStatus.name(), newStatus.name());
                        database.logAudit(new AuditLogEntry(0, "REPORT_STATUS_CHANGE", actorUuid, sender.getName(), reportId, oldStatus.name() + " -> " + newStatus.name(), now));
                        return true;
                    });
        });
    }

    public CompletableFuture<Boolean> addNote(CommandSender sender, String reportId, String note) {
        if (!PermissionChecker.canManageReports(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return CompletableFuture.completedFuture(false);
        }

        return database.getPlayerReport(reportId).thenCompose(optReport -> {
            if (optReport.isEmpty()) {
                sender.sendMessage(messages.format("report-not-found", "id", reportId));
                return CompletableFuture.completedFuture(false);
            }

            long now = System.currentTimeMillis();
            UUID authorUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
            CaseNote caseNote = new CaseNote(0, reportId, CaseType.PLAYER_REPORT, authorUuid, sender.getName(), note, now);

            return database.addCaseNote(caseNote).thenApply(v -> {
                sender.sendMessage(TextUtil.colorize("&bInvestigation note added to report &e" + reportId));
                database.logAudit(new AuditLogEntry(0, "REPORT_NOTE", authorUuid, sender.getName(), reportId, "Added Note", now));
                return true;
            });
        });
    }

    public CompletableFuture<String> exportTranscript(CommandSender sender, String reportId) {
        if (!PermissionChecker.canManageReports(sender) && !PermissionChecker.canExport(sender)) {
            return CompletableFuture.completedFuture(null);
        }

        return database.getPlayerReport(reportId).thenCompose(optReport -> {
            if (optReport.isEmpty()) return CompletableFuture.completedFuture(null);
            PlayerReport report = optReport.get();

            return database.getCaseNotes(reportId, CaseType.PLAYER_REPORT).thenCompose(notes ->
                    database.getStatusHistory(reportId).thenApply(history ->
                            TranscriptUtil.buildReportTranscript(report, notes, history)
                    )
            );
        });
    }
}
