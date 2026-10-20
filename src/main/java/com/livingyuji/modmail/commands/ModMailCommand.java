package com.livingyuji.modmail.commands;

import com.livingyuji.modmail.ModMailPlugin;
import com.livingyuji.modmail.config.MessageConfig;
import com.livingyuji.modmail.config.ModMailConfig;
import com.livingyuji.modmail.gui.GuiManager;
import com.livingyuji.modmail.models.*;
import com.livingyuji.modmail.permissions.PermissionChecker;
import com.livingyuji.modmail.services.InputSessionService;
import com.livingyuji.modmail.services.PlayerReportService;
import com.livingyuji.modmail.services.StaffReportService;
import com.livingyuji.modmail.services.TicketService;
import com.livingyuji.modmail.util.TextUtil;
import com.livingyuji.modmail.util.TimeUtil;
import com.livingyuji.modmail.util.ValidationUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.FileWriter;
import java.util.*;
import java.util.stream.Collectors;

public class ModMailCommand implements CommandExecutor, TabCompleter {
    private final ModMailPlugin plugin;
    private final ModMailConfig config;
    private final MessageConfig messages;
    private final TicketService ticketService;
    private final PlayerReportService reportService;
    private final StaffReportService staffReportService;
    private final GuiManager guiManager;
    private final InputSessionService inputService;

    public ModMailCommand(ModMailPlugin plugin, ModMailConfig config, MessageConfig messages,
                          TicketService ticketService, PlayerReportService reportService,
                          StaffReportService staffReportService, GuiManager guiManager,
                          InputSessionService inputService) {
        this.plugin = plugin;
        this.config = config;
        this.messages = messages;
        this.ticketService = ticketService;
        this.reportService = reportService;
        this.staffReportService = staffReportService;
        this.guiManager = guiManager;
        this.inputService = inputService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!PermissionChecker.canUse(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return true;
        }

        if (args.length == 0) {
            if (sender instanceof Player player) {
                guiManager.openMainMenu(player);
            } else {
                sendHelp(sender);
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            // Player commands
            case "create" -> handleCreate(sender, args);
            case "report" -> handleReport(sender, args);
            case "reportstaff" -> handleReportStaff(sender, args);
            case "mytickets" -> handleMyTickets(sender);
            case "history" -> handleHistory(sender, args);
            case "reply" -> handleReply(sender, args);
            case "cancel" -> handleCancel(sender);

            // Staff commands
            case "tickets" -> handleTicketsQueue(sender);
            case "reports" -> handleReportsQueue(sender);
            case "claim" -> handleClaim(sender, args);
            case "assign" -> handleAssign(sender, args);
            case "note" -> handleNote(sender, args);
            case "priority" -> handlePriority(sender, args);
            case "status" -> handleStatus(sender, args);
            case "close" -> handleClose(sender, args);
            case "reopen" -> handleReopen(sender, args);

            // OP-only staff report commands
            case "staffreports" -> handleStaffReports(sender);
            case "staffreport" -> handleStaffReportDetails(sender, args);
            case "staffreportstatus" -> handleStaffReportStatus(sender, args);
            case "staffreportnote" -> handleStaffReportNote(sender, args);
            case "staffreportexport" -> handleStaffReportExport(sender, args);

            // Admin commands
            case "admin" -> handleAdmin(sender);
            case "reload" -> handleReload(sender);
            case "stats" -> handleStats(sender);
            case "backup" -> handleBackup(sender);
            case "export" -> handleExport(sender, args);
            case "cleanup" -> handleCleanup(sender);

            default -> sendHelp(sender);
        }

        return true;
    }

    // ==========================================
    // SUBCOMMAND IMPLEMENTATIONS
    // ==========================================

    private void handleCreate(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only"));
            return;
        }
        if (!PermissionChecker.canCreate(player)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }

        if (args.length < 2) {
            guiManager.openCategoryMenu(player);
            return;
        }

        String desc = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        ticketService.createTicket(player, TicketCategory.GENERAL_SUPPORT, desc);
    }

    private void handleReport(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only"));
            return;
        }
        if (!PermissionChecker.canReport(player)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }

        if (args.length < 2) {
            guiManager.openPlayerReportMenu(player);
            return;
        }

        if (args.length == 2) {
            String accused = args[1];
            if (!ValidationUtil.isValidUsername(accused)) {
                player.sendMessage(TextUtil.colorize("&cInvalid username format: " + accused));
                return;
            }
            inputService.startSession(player, InputSessionService.InputType.PLAYER_REPORT_DESCRIPTION, null, new Object[]{ReportCategory.OTHER, accused},
                    TextUtil.colorize("&8[&bModMail&8] &ePlease describe what happened in detail (5-2000 chars):"),
                    desc -> {
                        if (!ValidationUtil.isValidMessage(desc, 5, 2000)) {
                            player.sendMessage(TextUtil.colorize("&cDescription must be 5-2000 characters."));
                            return;
                        }
                        reportService.createReport(player, accused, ReportCategory.OTHER, desc, "Recent", null, null);
                    });
            return;
        }

        String accused = args[1];
        String desc = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        reportService.createReport(player, accused, ReportCategory.OTHER, desc, "Recent", null, null);
    }

    private void handleReportStaff(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only"));
            return;
        }
        if (!PermissionChecker.canReportStaff(player)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }

        if (args.length < 2) {
            inputService.startSession(player, InputSessionService.InputType.STAFF_REPORT_ACCUSED, null, null,
                    TextUtil.colorize("&4[Confidential Staff Report] &ePlease type the staff member's username:"),
                    accusedStaff -> {
                        if (!ValidationUtil.isValidUsername(accusedStaff)) {
                            player.sendMessage(TextUtil.colorize("&cInvalid username format."));
                            return;
                        }
                        inputService.startSession(player, InputSessionService.InputType.STAFF_REPORT_DESCRIPTION, null, accusedStaff,
                                TextUtil.colorize("&4[Confidential Staff Report] &ePlease type your confidential misconduct description:"),
                                desc -> staffReportService.submitStaffReport(player, accusedStaff, "Misconduct", desc, "Recent", null, null));
                    });
            return;
        }

        if (args.length == 2) {
            String accused = args[1];
            inputService.startSession(player, InputSessionService.InputType.STAFF_REPORT_DESCRIPTION, null, accused,
                    TextUtil.colorize("&4[Confidential Staff Report] &ePlease describe the misconduct in detail (5-2000 chars):"),
                    desc -> staffReportService.submitStaffReport(player, accused, "Misconduct", desc, "Recent", null, null));
            return;
        }

        String accused = args[1];
        String desc = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        staffReportService.submitStaffReport(player, accused, "Misconduct", desc, "Recent", null, null);
    }

    private void handleMyTickets(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only"));
            return;
        }
        if (!PermissionChecker.canViewSelfHistory(player)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        guiManager.openMyTickets(player);
    }

    private void handleHistory(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail history <ticket-id>"));
            return;
        }

        String ticketId = args[1];
        ticketService.exportTranscript(sender, ticketId).thenAccept(transcript -> {
            if (transcript == null) {
                sender.sendMessage(TextUtil.colorize("&cTranscript could not be loaded or ticket not found."));
                return;
            }

            // Print summary in chat
            for (String line : transcript.split("\n")) {
                sender.sendMessage(TextUtil.colorize("&7" + line));
            }
        });
    }

    private void handleReply(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail reply <id> <message...>"));
            return;
        }

        String id = args[1];
        String msg = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        ticketService.replyTicket(sender, id, msg);
    }

    private void handleCancel(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only"));
            return;
        }
        if (!inputService.cancelSession(player)) {
            player.sendMessage(TextUtil.colorize("&7No active input session to cancel."));
        }
    }

    private void handleTicketsQueue(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only"));
            return;
        }
        if (!PermissionChecker.canViewTickets(player)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        guiManager.openStaffTicketQueue(player);
    }

    private void handleReportsQueue(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only"));
            return;
        }
        if (!PermissionChecker.canViewReports(player)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        guiManager.openPlayerReportQueue(player);
    }

    private void handleClaim(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(messages.get("player-only"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail claim <id>"));
            return;
        }

        String id = args[1].toUpperCase();
        if (id.startsWith("TICK-")) {
            ticketService.claimTicket(player, id);
        } else if (id.startsWith("RPT-")) {
            reportService.claimReport(player, id);
        } else {
            sender.sendMessage(TextUtil.colorize("&cInvalid case ID format."));
        }
    }

    private void handleAssign(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail assign <id> <staffPlayer>"));
            return;
        }

        String id = args[1];
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            sender.sendMessage(TextUtil.colorize("&cStaff member &e" + args[2] + " &cnot found online."));
            return;
        }

        ticketService.assignTicket(sender, id, target);
    }

    private void handleNote(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail note <id> <message...>"));
            return;
        }

        String id = args[1].toUpperCase();
        String note = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        if (id.startsWith("TICK-")) {
            ticketService.addInternalNote(sender, id, note);
        } else if (id.startsWith("RPT-")) {
            reportService.addNote(sender, id, note);
        } else {
            sender.sendMessage(TextUtil.colorize("&cInvalid case ID format."));
        }
    }

    private void handlePriority(CommandSender sender, String[] args) {
        if (!PermissionChecker.canViewTickets(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail priority <id> <LOW|MEDIUM|HIGH|URGENT>"));
            return;
        }

        String id = args[1];
        TicketPriority p = TicketPriority.fromString(args[2]);
        ticketService.updatePriority(sender, id, p);
    }

    private void handleStatus(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail status <id> <status>"));
            return;
        }

        String id = args[1].toUpperCase();
        if (id.startsWith("TICK-")) {
            TicketStatus status = TicketStatus.fromString(args[2]);
            ticketService.updateStatus(sender, id, status, "Changed via command");
        } else if (id.startsWith("RPT-")) {
            ReportStatus status = ReportStatus.fromString(args[2]);
            reportService.updateStatus(sender, id, status, null, "Changed via command");
        } else {
            sender.sendMessage(TextUtil.colorize("&cInvalid case ID format."));
        }
    }

    private void handleClose(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail close <id>"));
            return;
        }
        String id = args[1].toUpperCase();
        if (id.startsWith("TICK-")) {
            ticketService.updateStatus(sender, id, TicketStatus.CLOSED, "Closed by " + sender.getName());
        } else if (id.startsWith("RPT-")) {
            reportService.updateStatus(sender, id, ReportStatus.CLOSED, null, "Closed by " + sender.getName());
        }
    }

    private void handleReopen(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail reopen <id>"));
            return;
        }
        String id = args[1].toUpperCase();
        if (id.startsWith("TICK-")) {
            ticketService.updateStatus(sender, id, TicketStatus.OPEN, "Reopened by " + sender.getName());
        }
    }

    // ==========================================
    // OP-ONLY STAFF REPORT COMMANDS
    // ==========================================

    private void handleStaffReports(CommandSender sender) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return;
        }
        if (sender instanceof Player player) {
            guiManager.openOpStaffReportQueue(player);
        } else {
            staffReportService.getPendingReports(sender).thenAccept(list -> {
                sender.sendMessage(TextUtil.colorize("&4[Confidential Staff Complaints Queue] &7Count: " + list.size()));
                for (StaffReport r : list) {
                    sender.sendMessage(TextUtil.colorize("&e" + r.getId() + " &7- Accused: &c" + r.getAccusedStaffName() + " &7- Status: " + r.getStatus().name()));
                }
            });
        }
    }

    private void handleStaffReportDetails(CommandSender sender, String[] args) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail staffreport <id>"));
            return;
        }

        String id = args[1].toUpperCase();
        staffReportService.getStaffReport(sender, id).thenAccept(opt -> {
            if (opt.isEmpty()) {
                sender.sendMessage(TextUtil.colorize("&cStaff report not found."));
                return;
            }
            StaffReport r = opt.get();
            sender.sendMessage(TextUtil.colorize("&4================ [CONFIDENTIAL COMPLAINT] ================"));
            sender.sendMessage(TextUtil.colorize("&eID: &f" + r.getId() + "  &eCategory: &f" + r.getCategory() + "  &eStatus: " + r.getStatus().getFormatted()));
            sender.sendMessage(TextUtil.colorize("&eReporter: &f" + r.getReporterName() + "  &eAccused Staff: &c" + r.getAccusedStaffName()));
            sender.sendMessage(TextUtil.colorize("&eIncident Time: &f" + (r.getIncidentTime() != null ? r.getIncidentTime() : "Unspecified")));
            sender.sendMessage(TextUtil.colorize("&eEvidence: &f" + (r.getEvidenceUrl() != null ? r.getEvidenceUrl() : "None")));
            sender.sendMessage(TextUtil.colorize("&eDescription: &f" + r.getDescription()));
            sender.sendMessage(TextUtil.colorize("&4=========================================================="));
        });
    }

    private void handleStaffReportStatus(CommandSender sender, String[] args) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail staffreportstatus <id> <PENDING|UNDER_INVESTIGATION|RESOLVED|DISMISSED|CLOSED>"));
            return;
        }

        String id = args[1].toUpperCase();
        StaffReportStatus status = StaffReportStatus.fromString(args[2]);
        staffReportService.updateStatus(sender, id, status, "Status updated by OP");
    }

    private void handleStaffReportNote(CommandSender sender, String[] args) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return;
        }
        if (args.length < 3) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail staffreportnote <id> <message...>"));
            return;
        }

        String id = args[1].toUpperCase();
        String note = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
        staffReportService.addNote(sender, id, note);
    }

    private void handleStaffReportExport(CommandSender sender, String[] args) {
        if (!PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(messages.get("staff-report-denied"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail staffreportexport <id>"));
            return;
        }

        String id = args[1].toUpperCase();
        staffReportService.exportTranscript(sender, id).thenAccept(transcript -> {
            if (transcript == null) {
                sender.sendMessage(TextUtil.colorize("&cFailed to export transcript or record not found."));
                return;
            }

            File exportDir = new File(plugin.getDataFolder(), "exports");
            if (!exportDir.exists()) exportDir.mkdirs();
            File file = new File(exportDir, id + "_confidential.txt");

            try (FileWriter fw = new FileWriter(file)) {
                fw.write(transcript);
                sender.sendMessage(TextUtil.colorize("&aConfidential transcript exported to: &e" + file.getAbsolutePath()));
            } catch (Exception e) {
                sender.sendMessage(TextUtil.colorize("&cError saving export: " + e.getMessage()));
            }
        });
    }

    // ==========================================
    // ADMIN COMMANDS
    // ==========================================

    private void handleAdmin(CommandSender sender) {
        if (!PermissionChecker.isAdmin(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        if (sender instanceof Player player) {
            guiManager.openAdminMenu(player);
        } else {
            sender.sendMessage(TextUtil.colorize("&e[ModMail] Admin commands: /modmail <reload|backup|stats|cleanup|export>"));
        }
    }

    private void handleReload(CommandSender sender) {
        if (!PermissionChecker.canReload(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        plugin.reloadConfiguration();
        sender.sendMessage(TextUtil.colorize("&a[ModMail] Configuration and messages safely reloaded!"));
    }

    private void handleStats(CommandSender sender) {
        if (sender instanceof Player player) {
            guiManager.openStatsMenu(player);
        } else {
            plugin.getDatabaseService().getDatabaseStats().thenAccept(stats -> {
                sender.sendMessage(TextUtil.colorize("&9=== ModMail Statistics ==="));
                stats.forEach((k, v) -> sender.sendMessage(TextUtil.colorize("&7" + k + ": &e" + v)));
            });
        }
    }

    private void handleBackup(CommandSender sender) {
        if (!PermissionChecker.canBackup(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        plugin.getDatabaseService().createBackup(new File(plugin.getDataFolder(), "backups")).thenAccept(file ->
                sender.sendMessage(TextUtil.colorize("&a[ModMail] Database backup generated: &e" + file.getName())));
    }

    private void handleExport(CommandSender sender, String[] args) {
        if (!PermissionChecker.canExport(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(TextUtil.colorize("&cUsage: /modmail export <ticket-or-report-id>"));
            return;
        }

        String id = args[1].toUpperCase();
        if (id.startsWith("TICK-")) {
            ticketService.exportTranscript(sender, id).thenAccept(t -> saveExportFile(sender, id, t));
        } else if (id.startsWith("RPT-")) {
            reportService.exportTranscript(sender, id).thenAccept(t -> saveExportFile(sender, id, t));
        } else if (id.startsWith("SR-")) {
            handleStaffReportExport(sender, args);
        } else {
            sender.sendMessage(TextUtil.colorize("&cInvalid case ID."));
        }
    }

    private void saveExportFile(CommandSender sender, String id, String transcript) {
        if (transcript == null) {
            sender.sendMessage(TextUtil.colorize("&cCase not found or permission denied."));
            return;
        }
        File exportDir = new File(plugin.getDataFolder(), "exports");
        if (!exportDir.exists()) exportDir.mkdirs();
        File file = new File(exportDir, id + "_transcript.txt");

        try (FileWriter fw = new FileWriter(file)) {
            fw.write(transcript);
            sender.sendMessage(TextUtil.colorize("&aTranscript exported to: &e" + file.getAbsolutePath()));
        } catch (Exception e) {
            sender.sendMessage(TextUtil.colorize("&cError writing export file: " + e.getMessage()));
        }
    }

    private void handleCleanup(CommandSender sender) {
        if (!PermissionChecker.isAdmin(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return;
        }
        plugin.getDatabaseService().purgeOldData(config.getRetentionDays()).thenAccept(count ->
                sender.sendMessage(TextUtil.colorize("&a[ModMail] Purged &e" + count + " &arecords older than " + config.getRetentionDays() + " days.")));
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(TextUtil.colorize("&8=== &bModMail v1.0.0 &7by LivingYuji &8==="));
        sender.sendMessage(TextUtil.colorize("&b/modmail &7- Open Support Hub GUI"));
        sender.sendMessage(TextUtil.colorize("&b/modmail create &7- Open ticket creation menu"));
        sender.sendMessage(TextUtil.colorize("&b/modmail report <player> <desc> &7- Report a player"));
        sender.sendMessage(TextUtil.colorize("&b/modmail reportstaff <staff> <desc> &7- Report a staff member (Confidential)"));
        sender.sendMessage(TextUtil.colorize("&b/modmail mytickets &7- View your tickets"));
        sender.sendMessage(TextUtil.colorize("&b/modmail reply <id> <msg> &7- Reply to a ticket"));
        sender.sendMessage(TextUtil.colorize("&b/modmail cancel &7- Cancel current chat input"));

        if (PermissionChecker.isStaff(sender)) {
            sender.sendMessage(TextUtil.colorize("&6--- Staff Commands ---"));
            sender.sendMessage(TextUtil.colorize("&e/modmail tickets &7- Open staff ticket queue"));
            sender.sendMessage(TextUtil.colorize("&e/modmail reports &7- Open player report queue"));
            sender.sendMessage(TextUtil.colorize("&e/modmail claim <id> &7- Claim ticket/report"));
            sender.sendMessage(TextUtil.colorize("&e/modmail assign <id> <player> &7- Assign ticket"));
            sender.sendMessage(TextUtil.colorize("&e/modmail note <id> <msg> &7- Add internal note"));
            sender.sendMessage(TextUtil.colorize("&e/modmail priority <id> <priority> &7- Change priority"));
            sender.sendMessage(TextUtil.colorize("&e/modmail status <id> <status> &7- Update status"));
            sender.sendMessage(TextUtil.colorize("&e/modmail close <id> &7- Close ticket"));
            sender.sendMessage(TextUtil.colorize("&e/modmail reopen <id> &7- Reopen ticket"));
            sender.sendMessage(TextUtil.colorize("&e/modmail history <id> &7- View case history"));
        }

        if (PermissionChecker.isAuthoritativeOp(sender)) {
            sender.sendMessage(TextUtil.colorize("&4--- Confidential OP Commands ---"));
            sender.sendMessage(TextUtil.colorize("&c/modmail staffreports &7- OP staff complaint queue"));
            sender.sendMessage(TextUtil.colorize("&c/modmail staffreport <id> &7- View complaint"));
            sender.sendMessage(TextUtil.colorize("&c/modmail staffreportstatus <id> <status> &7- Update status"));
            sender.sendMessage(TextUtil.colorize("&c/modmail staffreportnote <id> <msg> &7- Add OP note"));
            sender.sendMessage(TextUtil.colorize("&c/modmail staffreportexport <id> &7- Export transcript"));
        }

        if (PermissionChecker.isAdmin(sender)) {
            sender.sendMessage(TextUtil.colorize("&4--- Admin Commands ---"));
            sender.sendMessage(TextUtil.colorize("&c/modmail admin &7- Open admin GUI"));
            sender.sendMessage(TextUtil.colorize("&c/modmail reload &7- Reload config"));
            sender.sendMessage(TextUtil.colorize("&c/modmail stats &7- View statistics"));
            sender.sendMessage(TextUtil.colorize("&c/modmail backup &7- Create DB backup"));
            sender.sendMessage(TextUtil.colorize("&c/modmail export <id> &7- Export transcript"));
            sender.sendMessage(TextUtil.colorize("&c/modmail cleanup &7- Purge old records"));
        }
    }

    // ==========================================
    // TAB COMPLETION
    // ==========================================

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> list = new ArrayList<>(Arrays.asList("create", "report", "reportstaff", "mytickets", "history", "reply", "cancel"));

            if (PermissionChecker.isStaff(sender)) {
                list.addAll(Arrays.asList("tickets", "reports", "claim", "assign", "note", "priority", "status", "close", "reopen"));
            }

            // CRITICAL: Only suggest staffreport commands if sender is true OP!
            if (PermissionChecker.isAuthoritativeOp(sender)) {
                list.addAll(Arrays.asList("staffreports", "staffreport", "staffreportstatus", "staffreportnote", "staffreportexport"));
            }

            if (PermissionChecker.isAdmin(sender)) {
                list.addAll(Arrays.asList("admin", "reload", "stats", "backup", "export", "cleanup"));
            }

            return list.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("priority")) {
                return Arrays.stream(TicketPriority.values())
                        .map(Enum::name)
                        .filter(s -> s.startsWith(args[1].toUpperCase()))
                        .collect(Collectors.toList());
            }
            if (sub.equals("status")) {
                return Arrays.stream(TicketStatus.values())
                        .map(Enum::name)
                        .filter(s -> s.startsWith(args[1].toUpperCase()))
                        .collect(Collectors.toList());
            }
            if (sub.equals("staffreportstatus") && PermissionChecker.isAuthoritativeOp(sender)) {
                return Arrays.stream(StaffReportStatus.values())
                        .map(Enum::name)
                        .filter(s -> s.startsWith(args[1].toUpperCase()))
                        .collect(Collectors.toList());
            }
            if (sub.equals("assign") || sub.equals("report") || sub.equals("reportstaff")) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }

        return Collections.emptyList();
    }
}
