package com.livingyuji.modmail.listeners;

import com.livingyuji.modmail.ModMailPlugin;
import java.io.File;
import com.livingyuji.modmail.gui.GuiManager;
import com.livingyuji.modmail.gui.MenuType;
import com.livingyuji.modmail.gui.ModMailHolder;
import com.livingyuji.modmail.models.*;
import com.livingyuji.modmail.permissions.PermissionChecker;
import com.livingyuji.modmail.services.InputSessionService;
import com.livingyuji.modmail.services.PlayerReportService;
import com.livingyuji.modmail.services.StaffReportService;
import com.livingyuji.modmail.services.TicketService;
import com.livingyuji.modmail.util.TextUtil;
import com.livingyuji.modmail.util.ValidationUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

public class GuiListener implements Listener {
    private final ModMailPlugin plugin;
    private final GuiManager guiManager;
    private final TicketService ticketService;
    private final PlayerReportService reportService;
    private final StaffReportService staffReportService;
    private final InputSessionService inputService;

    public GuiListener(ModMailPlugin plugin, GuiManager guiManager, TicketService ticketService,
                       PlayerReportService reportService, StaffReportService staffReportService,
                       InputSessionService inputService) {
        this.plugin = plugin;
        this.guiManager = guiManager;
        this.ticketService = ticketService;
        this.reportService = reportService;
        this.staffReportService = staffReportService;
        this.inputService = inputService;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder() instanceof ModMailHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ModMailHolder holder)) {
            return;
        }

        // Anti-theft cancellation for all GUI interactions
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= event.getInventory().getSize()) {
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR || clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) {
            return;
        }

        MenuType type = holder.getMenuType();
        switch (type) {
            case MAIN -> handleMainMenu(player, slot);
            case TICKET_CATEGORY -> handleCategoryMenu(player, slot, clicked);
            case PLAYER_REPORT -> handlePlayerReportCategoryMenu(player, slot, clicked);
            case MY_TICKETS -> handleMyTicketsMenu(player, slot, clicked);
            case STAFF_TICKET_QUEUE -> handleStaffQueueMenu(player, slot, clicked);
            case PLAYER_REPORT_QUEUE -> handlePlayerReportQueue(player, slot, clicked);
            case OP_STAFF_REPORT_QUEUE -> handleOpStaffReportQueue(player, slot, clicked);
            case TICKET_DETAILS -> handleTicketDetails(player, slot, holder);
            case REPORT_DETAILS -> handleReportDetails(player, slot, holder);
            case ADMIN_CONFIG -> handleAdminMenu(player, slot);
            case STATISTICS -> {
                if (slot == 18) guiManager.openMainMenu(player);
            }
        }
    }

    private void handleMainMenu(Player player, int slot) {
        switch (slot) {
            case 10 -> guiManager.openCategoryMenu(player);
            case 12 -> guiManager.openMyTickets(player);
            case 14 -> guiManager.openPlayerReportMenu(player);
            case 16 -> startStaffReportWorkflow(player);
            case 22 -> {
                if (PermissionChecker.isStaff(player)) {
                    guiManager.openStaffTicketQueue(player);
                }
            }
        }
    }

    private void handleCategoryMenu(Player player, int slot, ItemStack clicked) {
        if (slot == 18) {
            guiManager.openMainMenu(player);
            return;
        }

        TicketCategory selectedCat = null;
        for (TicketCategory cat : TicketCategory.values()) {
            if (cat.getIcon() == clicked.getType()) {
                selectedCat = cat;
                break;
            }
        }
        if (selectedCat == null) return;

        if (selectedCat.isRoutesToStaffReport()) {
            startStaffReportWorkflow(player);
        } else if (selectedCat.isRoutesToPlayerReport()) {
            guiManager.openPlayerReportMenu(player);
        } else {
            promptTicketDescription(player, selectedCat);
        }
    }

    private void handlePlayerReportCategoryMenu(Player player, int slot, ItemStack clicked) {
        if (slot == 18) {
            guiManager.openMainMenu(player);
            return;
        }

        ReportCategory selectedCat = null;
        for (ReportCategory cat : ReportCategory.values()) {
            if (cat.getIcon() == clicked.getType()) {
                selectedCat = cat;
                break;
            }
        }
        if (selectedCat == null) {
            selectedCat = ReportCategory.OTHER;
        }

        startPlayerReportWorkflow(player, selectedCat);
    }

    private void promptTicketDescription(Player player, TicketCategory cat) {
        inputService.startSession(player, InputSessionService.InputType.TICKET_DESCRIPTION, null, cat,
                TextUtil.colorize("&8[&bModMail&8] &ePlease describe your support request for &b" + cat.getDisplayName() + " &ein chat:"),
                text -> {
                    if (!ValidationUtil.isValidMessage(text, 5, 2000)) {
                        player.sendMessage(TextUtil.colorize("&cTicket description must be between 5 and 2000 characters."));
                        promptTicketDescription(player, cat);
                        return;
                    }
                    ticketService.createTicket(player, cat, text);
                });
    }

    private void handleMyTicketsMenu(Player player, int slot, ItemStack clicked) {
        if (slot == 49) {
            guiManager.openMainMenu(player);
            return;
        }
        String ticketId = extractIdFromItem(clicked);
        if (ticketId != null) {
            guiManager.openTicketDetails(player, ticketId);
        }
    }

    private void handleStaffQueueMenu(Player player, int slot, ItemStack clicked) {
        if (slot == 49) {
            guiManager.openMainMenu(player);
            return;
        }
        String ticketId = extractIdFromItem(clicked);
        if (ticketId != null) {
            guiManager.openTicketDetails(player, ticketId);
        }
    }

    private void handlePlayerReportQueue(Player player, int slot, ItemStack clicked) {
        if (slot == 49) {
            guiManager.openMainMenu(player);
            return;
        }
        String reportId = extractIdFromItem(clicked);
        if (reportId != null) {
            guiManager.openReportDetails(player, reportId);
        }
    }

    private void handleOpStaffReportQueue(Player player, int slot, ItemStack clicked) {
        if (!PermissionChecker.isAuthoritativeOp(player)) {
            player.sendMessage(TextUtil.colorize("&cUnknown command or insufficient permission."));
            player.closeInventory();
            return;
        }
        if (slot == 49) {
            guiManager.openMainMenu(player);
            return;
        }
        String reportId = extractIdFromItem(clicked);
        if (reportId != null) {
            player.closeInventory();
            staffReportService.getStaffReport(player, reportId).thenAccept(opt -> opt.ifPresent(r -> {
                player.sendMessage(TextUtil.colorize("&4================ [CONFIDENTIAL COMPLAINT] ================"));
                player.sendMessage(TextUtil.colorize("&eID: &f" + r.getId() + "  &eCategory: &f" + r.getCategory() + "  &eStatus: " + r.getStatus().getFormatted()));
                player.sendMessage(TextUtil.colorize("&eReporter: &f" + r.getReporterName() + "  &eAccused Staff: &c" + r.getAccusedStaffName()));
                player.sendMessage(TextUtil.colorize("&eIncident Time: &f" + (r.getIncidentTime() != null ? r.getIncidentTime() : "Unspecified")));
                player.sendMessage(TextUtil.colorize("&eEvidence URL: &f" + (r.getEvidenceUrl() != null ? r.getEvidenceUrl() : "None")));
                player.sendMessage(TextUtil.colorize("&eDescription: &f" + r.getDescription()));
                player.sendMessage(TextUtil.colorize("&7Use &b/modmail staffreportstatus " + r.getId() + " <STATUS> &7to update."));
                player.sendMessage(TextUtil.colorize("&4=========================================================="));
            }));
        }
    }

    private void handleTicketDetails(Player player, int slot, ModMailHolder holder) {
        String ticketId = holder.getTargetId();
        if (ticketId == null) return;

        switch (slot) {
            case 45 -> { // Reply
                inputService.startSession(player, InputSessionService.InputType.TICKET_REPLY, ticketId, null,
                        TextUtil.colorize("&eType your reply for ticket &b" + ticketId + " &ein chat:"),
                        text -> ticketService.replyTicket(player, ticketId, text));
            }
            case 47 -> { // Claim
                if (PermissionChecker.canClaim(player)) {
                    ticketService.claimTicket(player, ticketId).thenRun(() ->
                            Bukkit.getScheduler().runTask(plugin, () -> guiManager.openTicketDetails(player, ticketId)));
                }
            }
            case 48 -> { // Change Priority
                if (PermissionChecker.canViewTickets(player)) {
                    Ticket t = (Ticket) holder.getExtraData();
                    TicketPriority next = switch (t.getPriority()) {
                        case LOW -> TicketPriority.MEDIUM;
                        case MEDIUM -> TicketPriority.HIGH;
                        case HIGH -> TicketPriority.URGENT;
                        case URGENT -> TicketPriority.LOW;
                    };
                    ticketService.updatePriority(player, ticketId, next).thenRun(() ->
                            Bukkit.getScheduler().runTask(plugin, () -> guiManager.openTicketDetails(player, ticketId)));
                }
            }
            case 49 -> { // Internal Note
                if (PermissionChecker.canAddNotes(player)) {
                    inputService.startSession(player, InputSessionService.InputType.TICKET_NOTE, ticketId, null,
                            TextUtil.colorize("&eType private internal note for ticket &b" + ticketId + " &e(staff-only):"),
                            note -> ticketService.addInternalNote(player, ticketId, note));
                }
            }
            case 51 -> { // Close / Reopen
                if (PermissionChecker.canViewTickets(player)) {
                    Ticket t = (Ticket) holder.getExtraData();
                    TicketStatus targetStatus = t.isOpen() ? TicketStatus.CLOSED : TicketStatus.OPEN;
                    ticketService.updateStatus(player, ticketId, targetStatus, "Toggled in GUI").thenRun(() ->
                            Bukkit.getScheduler().runTask(plugin, () -> guiManager.openTicketDetails(player, ticketId)));
                }
            }
            case 53 -> { // Back
                if (PermissionChecker.isStaff(player)) {
                    guiManager.openStaffTicketQueue(player);
                } else {
                    guiManager.openMyTickets(player);
                }
            }
        }
    }

    private void handleReportDetails(Player player, int slot, ModMailHolder holder) {
        String reportId = holder.getTargetId();
        if (reportId == null) return;

        switch (slot) {
            case 45 -> { // Claim
                reportService.claimReport(player, reportId).thenRun(() ->
                        Bukkit.getScheduler().runTask(plugin, () -> guiManager.openReportDetails(player, reportId)));
            }
            case 47 -> { // Add Note
                inputService.startSession(player, InputSessionService.InputType.REPORT_NOTE, reportId, null,
                        TextUtil.colorize("&eType investigation note for report &c" + reportId + "&e:"),
                        note -> reportService.addNote(player, reportId, note));
            }
            case 49 -> { // Mark Action Taken
                inputService.startSession(player, InputSessionService.InputType.REPORT_ACTION_TAKEN, reportId, null,
                        TextUtil.colorize("&eType punishment / action taken for &c" + reportId + "&e:"),
                        action -> reportService.updateStatus(player, reportId, ReportStatus.ACTION_TAKEN, action, "Action recorded in GUI"));
            }
            case 51 -> { // Reject / Close
                reportService.updateStatus(player, reportId, ReportStatus.REJECTED, null, "Dismissed in GUI").thenRun(() ->
                        Bukkit.getScheduler().runTask(plugin, () -> guiManager.openPlayerReportQueue(player)));
            }
            case 53 -> guiManager.openPlayerReportQueue(player);
        }
    }

    private void handleAdminMenu(Player player, int slot) {
        switch (slot) {
            case 10 -> { // Reload
                plugin.reloadConfiguration();
                player.sendMessage(TextUtil.colorize("&a[ModMail] Configuration and messages safely reloaded!"));
            }
            case 12 -> { // Backup
                plugin.getDatabaseService().createBackup(new File(plugin.getDataFolder(), "backups")).thenAccept(file ->
                        player.sendMessage(TextUtil.colorize("&a[ModMail] Database backup generated: &e" + file.getName())));
            }
            case 14 -> { // Purge
                plugin.getDatabaseService().purgeOldData(plugin.getModMailConfig().getRetentionDays()).thenAccept(count ->
                        player.sendMessage(TextUtil.colorize("&a[ModMail] Purged &e" + count + " &aold records beyond retention period.")));
            }
            case 16 -> guiManager.openStatsMenu(player);
        }
    }

    public void startPlayerReportWorkflow(Player player) {
        startPlayerReportWorkflow(player, ReportCategory.OTHER);
    }

    public void startPlayerReportWorkflow(Player player, ReportCategory category) {
        promptReportAccused(player, category != null ? category : ReportCategory.OTHER);
    }

    private void promptReportAccused(Player player, ReportCategory category) {
        inputService.startSession(player, InputSessionService.InputType.PLAYER_REPORT_ACCUSED, null, category,
                TextUtil.colorize("&8[&bModMail&8] &ePlease type the accused player's Minecraft username:"),
                accusedName -> {
                    if (!ValidationUtil.isValidUsername(accusedName)) {
                        player.sendMessage(TextUtil.colorize("&cInvalid Minecraft username format."));
                        promptReportAccused(player, category);
                        return;
                    }
                    promptReportDescription(player, category, accusedName);
                });
    }

    private void promptReportDescription(Player player, ReportCategory category, String accusedName) {
        inputService.startSession(player, InputSessionService.InputType.PLAYER_REPORT_DESCRIPTION, null, new Object[]{category, accusedName},
                TextUtil.colorize("&8[&bModMail&8] &ePlease describe what happened in detail for &b" + category.getDisplayName() + " &e(5-2000 chars):"),
                desc -> {
                    if (!ValidationUtil.isValidMessage(desc, 5, 2000)) {
                        player.sendMessage(TextUtil.colorize("&cDescription must be between 5 and 2000 characters."));
                        promptReportDescription(player, category, accusedName);
                        return;
                    }
                    promptReportEvidence(player, category, accusedName, desc);
                });
    }

    private void promptReportEvidence(Player player, ReportCategory category, String accusedName, String desc) {
        inputService.startSession(player, InputSessionService.InputType.PLAYER_REPORT_EVIDENCE, null, new Object[]{category, accusedName, desc},
                TextUtil.colorize("&8[&bModMail&8] &ePlease enter evidence URL (or type &cskip&e):"),
                evidence -> {
                    String url = evidence.equalsIgnoreCase("skip") ? null : evidence;
                    if (url != null && !ValidationUtil.isValidEvidenceUrl(url)) {
                        player.sendMessage(TextUtil.colorize("&cInvalid or unsafe evidence URL. Submitting report without evidence URL."));
                        url = null;
                    }
                    reportService.createReport(player, accusedName, category, desc, "Recent", url, null);
                });
    }

    public void startStaffReportWorkflow(Player player) {
        promptStaffReportAccused(player);
    }

    private void promptStaffReportAccused(Player player) {
        inputService.startSession(player, InputSessionService.InputType.STAFF_REPORT_ACCUSED, null, null,
                TextUtil.colorize("&4[Confidential Staff Report] &ePlease type the staff member's username:"),
                accusedStaff -> {
                    if (!ValidationUtil.isValidUsername(accusedStaff)) {
                        player.sendMessage(TextUtil.colorize("&cInvalid username format."));
                        promptStaffReportAccused(player);
                        return;
                    }
                    promptStaffReportDescription(player, accusedStaff);
                });
    }

    private void promptStaffReportDescription(Player player, String accusedStaff) {
        inputService.startSession(player, InputSessionService.InputType.STAFF_REPORT_DESCRIPTION, null, accusedStaff,
                TextUtil.colorize("&4[Confidential Staff Report] &ePlease describe the misconduct in detail (5-2000 chars):"),
                desc -> {
                    if (!ValidationUtil.isValidMessage(desc, 5, 2000)) {
                        player.sendMessage(TextUtil.colorize("&cDescription must be 5-2000 characters."));
                        promptStaffReportDescription(player, accusedStaff);
                        return;
                    }
                    promptStaffReportEvidence(player, accusedStaff, desc);
                });
    }

    private void promptStaffReportEvidence(Player player, String accusedStaff, String desc) {
        inputService.startSession(player, InputSessionService.InputType.STAFF_REPORT_EVIDENCE, null, new String[]{accusedStaff, desc},
                TextUtil.colorize("&4[Confidential Staff Report] &ePlease enter evidence URL (or type &cskip&e):"),
                evidence -> {
                    String url = evidence.equalsIgnoreCase("skip") ? null : evidence;
                    if (url != null && !ValidationUtil.isValidEvidenceUrl(url)) {
                        player.sendMessage(TextUtil.colorize("&cInvalid or unsafe evidence URL. Submitting report without evidence URL."));
                        url = null;
                    }
                    staffReportService.submitStaffReport(player, accusedStaff, "Misconduct", desc, "Recent", url, null);
                });
    }

    private String extractIdFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return null;
        String name = TextUtil.stripColor(item.getItemMeta().getDisplayName());
        for (String part : name.split(" ")) {
            if (part.startsWith("TICK-") || part.startsWith("RPT-") || part.startsWith("SR-")) {
                return part;
            }
        }
        return null;
    }
}
