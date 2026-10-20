package com.livingyuji.modmail.gui;

import com.livingyuji.modmail.config.ModMailConfig;
import com.livingyuji.modmail.discord.DiscordWebhookService;
import com.livingyuji.modmail.models.*;
import com.livingyuji.modmail.permissions.PermissionChecker;
import com.livingyuji.modmail.storage.DatabaseService;
import com.livingyuji.modmail.util.TextUtil;
import com.livingyuji.modmail.util.TimeUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GuiManager {
    private final org.bukkit.plugin.Plugin plugin;
    private final ModMailConfig config;
    private final DatabaseService database;
    private final DiscordWebhookService discord;

    public GuiManager(org.bukkit.plugin.Plugin plugin, ModMailConfig config, DatabaseService database, DiscordWebhookService discord) {
        this.plugin = plugin;
        this.config = config;
        this.database = database;
        this.discord = discord;
    }

    public GuiManager(ModMailConfig config, DatabaseService database, DiscordWebhookService discord) {
        this(null, config, database, discord);
    }

    private org.bukkit.plugin.Plugin getPlugin() {
        return plugin != null ? plugin : Bukkit.getPluginManager().getPlugin("ModMail");
    }

    private ItemStack createItem(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(TextUtil.colorize(name));
            if (lore != null && lore.length > 0) {
                List<String> loreList = new ArrayList<>();
                for (String l : lore) {
                    loreList.add(TextUtil.colorize(l));
                }
                meta.setLore(loreList);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    private void fillBorders(Inventory inv) {
        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        int size = inv.getSize();
        if (size == 27) {
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i) == null) inv.setItem(i, filler);
            }
            inv.setItem(9, filler);
            inv.setItem(17, filler);
            for (int i = 18; i < 27; i++) {
                if (inv.getItem(i) == null) inv.setItem(i, filler);
            }
        } else if (size == 54) {
            for (int i = 0; i < 9; i++) {
                if (inv.getItem(i) == null) inv.setItem(i, filler);
            }
            for (int i = 45; i < 54; i++) {
                if (inv.getItem(i) == null) inv.setItem(i, filler);
            }
            for (int i = 9; i < 45; i += 9) {
                if (inv.getItem(i) == null) inv.setItem(i, filler);
                if (inv.getItem(i + 8) == null) inv.setItem(i + 8, filler);
            }
        }
    }

    // 1. MAIN MENU
    public void openMainMenu(Player player) {
        ModMailHolder holder = new ModMailHolder(MenuType.MAIN);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.colorize("&8[&bModMail&8] &9Support Hub"));
        holder.setInventory(inv);

        fillBorders(inv);

        inv.setItem(10, createItem(Material.WRITABLE_BOOK, "&aCreate Ticket", "&7Open a private support ticket", "&7with server staff."));
        inv.setItem(12, createItem(Material.CHEST, "&eMy Tickets", "&7View your active and past tickets."));
        inv.setItem(14, createItem(Material.IRON_SWORD, "&cReport Player", "&7Report a player for hacking,", "&7griefing, harassment, etc."));
        inv.setItem(16, createItem(Material.NETHER_STAR, "&4Report Staff Member", "&7Confidential misconduct complaint.", "&cRestricted strictly to Server OPs."));

        if (PermissionChecker.isStaff(player)) {
            inv.setItem(22, createItem(Material.COMPASS, "&bStaff Dashboard", "&7Access ticket & report queues."));
        }

        player.openInventory(inv);
    }

    // 2. CATEGORY MENU
    public void openCategoryMenu(Player player) {
        ModMailHolder holder = new ModMailHolder(MenuType.TICKET_CATEGORY);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.colorize("&8[&bModMail&8] &9Select Category"));
        holder.setInventory(inv);

        fillBorders(inv);

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 22};
        TicketCategory[] categories = TicketCategory.values();
        for (int i = 0; i < categories.length && i < slots.length; i++) {
            TicketCategory cat = categories[i];
            String note = cat.isRoutesToStaffReport() ? "&c(Routes to OP-Only Staff Complaint)" : (cat.isRoutesToPlayerReport() ? "&e(Routes to Player Report)" : "&7Click to open ticket.");
            inv.setItem(slots[i], createItem(cat.getIcon(), "&b" + cat.getDisplayName(), "&7" + cat.getDescription(), note));
        }

        inv.setItem(18, createItem(Material.ARROW, "&cBack to Menu", "&7Return to main support hub."));
        player.openInventory(inv);
    }

    // 2B. PLAYER REPORT CATEGORY MENU
    public void openPlayerReportMenu(Player player) {
        ModMailHolder holder = new ModMailHolder(MenuType.PLAYER_REPORT);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.colorize("&8[&bModMail&8] &cPlayer Report"));
        holder.setInventory(inv);

        fillBorders(inv);

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 21, 22};
        ReportCategory[] categories = ReportCategory.values();
        for (int i = 0; i < categories.length && i < slots.length; i++) {
            ReportCategory cat = categories[i];
            inv.setItem(slots[i], createItem(cat.getIcon(), "&c" + cat.getDisplayName(), "&7" + cat.getDescription(), "", "&eClick to report for this category."));
        }

        inv.setItem(18, createItem(Material.ARROW, "&cBack to Menu", "&7Return to main support hub."));
        player.openInventory(inv);
    }

    // 3. MY TICKETS MENU
    public void openMyTickets(Player player) {
        ModMailHolder holder = new ModMailHolder(MenuType.MY_TICKETS);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&bModMail&8] &9My Tickets"));
        holder.setInventory(inv);

        fillBorders(inv);
        inv.setItem(49, createItem(Material.ARROW, "&cBack", "&7Return to main menu."));

        database.getTicketsByOwner(player.getUniqueId()).thenAccept(tickets -> {
            Bukkit.getScheduler().runTask(getPlugin(), () -> {
                int slot = 10;
                for (Ticket t : tickets) {
                    if (slot > 43) break;
                    if ((slot + 1) % 9 == 0) slot += 2;

                    Material mat = t.isOpen() ? Material.PAPER : Material.BOOK;
                    ItemStack item = createItem(mat, "&e" + t.getId() + " &7[" + t.getCategory().getDisplayName() + "]",
                            "&7Status: " + t.getStatus().getFormatted(),
                            "&7Priority: " + t.getPriority().getFormatted(),
                            "&7Created: &f" + TimeUtil.formatDate(t.getCreatedAt()),
                            "&7Staff: &f" + (t.getAssignedStaffName() != null ? t.getAssignedStaffName() : "Unassigned"),
                            "",
                            "&eClick to view details & conversation.");
                    inv.setItem(slot++, item);
                }
                player.openInventory(inv);
            });
        });
    }

    // 4. STAFF TICKET QUEUE
    public void openStaffTicketQueue(Player player) {
        if (!PermissionChecker.canViewTickets(player)) {
            player.sendMessage(TextUtil.colorize("&cYou do not have permission to view staff tickets."));
            return;
        }

        ModMailHolder holder = new ModMailHolder(MenuType.STAFF_TICKET_QUEUE);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&bModMail&8] &6Staff Ticket Queue"));
        holder.setInventory(inv);

        fillBorders(inv);
        inv.setItem(49, createItem(Material.ARROW, "&cBack", "&7Return to staff hub."));

        database.getActiveTickets().thenAccept(tickets -> {
            Bukkit.getScheduler().runTask(getPlugin(), () -> {
                int slot = 10;
                for (Ticket t : tickets) {
                    if (slot > 43) break;
                    if ((slot + 1) % 9 == 0) slot += 2;

                    ItemStack item = createItem(t.getCategory().getIcon(), "&e" + t.getId() + " &7- &f" + t.getOwnerName(),
                            "&7Category: &b" + t.getCategory().getDisplayName(),
                            "&7Status: " + t.getStatus().getFormatted(),
                            "&7Priority: " + t.getPriority().getFormatted(),
                            "&7Assigned: &f" + (t.getAssignedStaffName() != null ? t.getAssignedStaffName() : "&cUnassigned"),
                            "&7Age: &f" + TimeUtil.formatRelative(t.getCreatedAt()),
                            "",
                            "&eClick to open ticket control center.");
                    inv.setItem(slot++, item);
                }
                player.openInventory(inv);
            });
        });
    }

    // 5. PLAYER REPORT QUEUE
    public void openPlayerReportQueue(Player player) {
        if (!PermissionChecker.canViewReports(player)) {
            player.sendMessage(TextUtil.colorize("&cYou do not have permission to view player reports."));
            return;
        }

        ModMailHolder holder = new ModMailHolder(MenuType.PLAYER_REPORT_QUEUE);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&bModMail&8] &cPlayer Report Queue"));
        holder.setInventory(inv);

        fillBorders(inv);
        inv.setItem(49, createItem(Material.ARROW, "&cBack", "&7Return to staff hub."));

        database.getPendingReports().thenAccept(reports -> {
            Bukkit.getScheduler().runTask(getPlugin(), () -> {
                int slot = 10;
                for (PlayerReport r : reports) {
                    if (slot > 43) break;
                    if ((slot + 1) % 9 == 0) slot += 2;

                    ItemStack item = createItem(r.getCategory().getIcon(), "&c" + r.getId() + " &7- Accused: &e" + r.getAccusedName(),
                            "&7Reporter: &f" + r.getReporterName(),
                            "&7Category: &b" + r.getCategory().getDisplayName(),
                            "&7Status: " + r.getStatus().getFormatted(),
                            "&7Investigator: &f" + (r.getAssignedStaffName() != null ? r.getAssignedStaffName() : "&cUnassigned"),
                            "&7Age: &f" + TimeUtil.formatRelative(r.getCreatedAt()),
                            "",
                            "&eClick to investigate report.");
                    inv.setItem(slot++, item);
                }
                player.openInventory(inv);
            });
        });
    }

    // 6. OP-ONLY STAFF REPORT QUEUE
    public void openOpStaffReportQueue(Player player) {
        if (!PermissionChecker.isAuthoritativeOp(player)) {
            player.sendMessage(TextUtil.colorize("&cUnknown command or insufficient permission."));
            return;
        }

        ModMailHolder holder = new ModMailHolder(MenuType.OP_STAFF_REPORT_QUEUE);
        Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&4[&cModMail Confidential&4] &eOP Review"));
        holder.setInventory(inv);

        fillBorders(inv);
        inv.setItem(49, createItem(Material.ARROW, "&cBack", "&7Return."));

        database.getPendingStaffReports().thenAccept(reports -> {
            Bukkit.getScheduler().runTask(getPlugin(), () -> {
                int slot = 10;
                for (StaffReport r : reports) {
                    if (slot > 43) break;
                    if ((slot + 1) % 9 == 0) slot += 2;

                    ItemStack item = createItem(Material.NETHER_STAR, "&4" + r.getId() + " &7- Accused: &c" + r.getAccusedStaffName(),
                            "&7Reporter: &f" + r.getReporterName(),
                            "&7Category: &e" + r.getCategory(),
                            "&7Status: " + r.getStatus().getFormatted(),
                            "&7Reviewing OP: &f" + (r.getAssignedOpName() != null ? r.getAssignedOpName() : "&cUnassigned"),
                            "&7Age: &f" + TimeUtil.formatRelative(r.getCreatedAt()),
                            "",
                            "&c[OP-ONLY] Click to review confidential case.");
                    inv.setItem(slot++, item);
                }
                player.openInventory(inv);
            });
        });
    }

    // 7. TICKET DETAILS MENU
    public void openTicketDetails(Player player, String ticketId) {
        database.getTicket(ticketId).thenAccept(optTicket -> {
            if (optTicket.isEmpty()) {
                player.sendMessage(TextUtil.colorize("&cTicket &e" + ticketId + " &cnot found."));
                return;
            }

            Ticket t = optTicket.get();
            boolean isStaff = PermissionChecker.isStaff(player);
            boolean isOwner = player.getUniqueId().equals(t.getOwnerUuid());

            if (!isStaff && !isOwner) {
                player.sendMessage(TextUtil.colorize("&cYou do not have permission to view this ticket."));
                return;
            }

            Bukkit.getScheduler().runTask(getPlugin(), () -> {
                ModMailHolder holder = new ModMailHolder(MenuType.TICKET_DETAILS, 1, ticketId, t);
                Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&bModMail&8] &a" + t.getId()));
                holder.setInventory(inv);

                fillBorders(inv);

                // Information banner
                inv.setItem(4, createItem(t.getCategory().getIcon(), "&bTicket: " + t.getId(),
                        "&7Owner: &f" + t.getOwnerName(),
                        "&7Category: &b" + t.getCategory().getDisplayName(),
                        "&7Priority: " + t.getPriority().getFormatted(),
                        "&7Status: " + t.getStatus().getFormatted(),
                        "&7Assigned: &f" + (t.getAssignedStaffName() != null ? t.getAssignedStaffName() : "&cUnassigned"),
                        "&7Created: &f" + TimeUtil.formatDate(t.getCreatedAt()),
                        "",
                        "&7Description:",
                        "&f" + TextUtil.truncate(t.getInitialMessage(), 80)));

                // Interaction controls
                inv.setItem(45, createItem(Material.WRITABLE_BOOK, "&aReply to Ticket", "&7Click to type a reply in chat."));
                if (isStaff) {
                    inv.setItem(47, createItem(Material.NAME_TAG, "&bClaim / Assign", "&7Claim ticket or assign to staff."));
                    inv.setItem(48, createItem(Material.REDSTONE, "&eChange Priority", "&7Cycle priority (Low/Med/High/Urgent)."));
                    inv.setItem(49, createItem(Material.BOOK, "&dInternal Note", "&7Add private staff note (hidden from player)."));
                    inv.setItem(51, createItem(t.isOpen() ? Material.RED_CONCRETE : Material.LIME_CONCRETE,
                            t.isOpen() ? "&cClose Ticket" : "&aReopen Ticket",
                            "&7Toggle ticket status."));
                }
                inv.setItem(53, createItem(Material.ARROW, "&cBack", "&7Return to previous list."));

                // Populate recent messages in center
                database.getTicketMessages(ticketId).thenAccept(messages -> {
                    Bukkit.getScheduler().runTask(getPlugin(), () -> {
                        int msgSlot = 19;
                        for (TicketMessage msg : messages) {
                            if (msgSlot > 34) break;
                            if ((msgSlot + 1) % 9 == 0) msgSlot += 2;

                            if (!isStaff && !msg.getMessageType().isVisibleToPlayer()) {
                                continue;
                            }

                            Material icon = switch (msg.getMessageType()) {
                                case PLAYER_REPLY -> Material.PAPER;
                                case STAFF_REPLY -> Material.MAP;
                                case INTERNAL_NOTE -> Material.PURPLE_DYE;
                                case SYSTEM_EVENT -> Material.GRAY_DYE;
                            };

                            ItemStack msgItem = createItem(icon, "&e" + msg.getSenderName() + " &7[" + msg.getMessageType().getDisplayName() + "]",
                                    "&7Time: &f" + TimeUtil.formatRelative(msg.getTimestamp()),
                                    "",
                                    "&f" + TextUtil.truncate(msg.getContent(), 120));
                            inv.setItem(msgSlot++, msgItem);
                        }
                        player.openInventory(inv);
                    });
                });
            });
        });
    }

    // 8. REPORT DETAILS MENU
    public void openReportDetails(Player player, String reportId) {
        if (!PermissionChecker.canViewReports(player)) {
            player.sendMessage(TextUtil.colorize("&cYou do not have permission to view reports."));
            return;
        }

        database.getPlayerReport(reportId).thenAccept(optReport -> {
            if (optReport.isEmpty()) {
                player.sendMessage(TextUtil.colorize("&cReport &e" + reportId + " &cnot found."));
                return;
            }

            PlayerReport r = optReport.get();
            Bukkit.getScheduler().runTask(getPlugin(), () -> {
                ModMailHolder holder = new ModMailHolder(MenuType.REPORT_DETAILS, 1, reportId, r);
                Inventory inv = Bukkit.createInventory(holder, 54, TextUtil.colorize("&8[&bModMail&8] &c" + r.getId()));
                holder.setInventory(inv);

                fillBorders(inv);

                inv.setItem(4, createItem(r.getCategory().getIcon(), "&cReport: " + r.getId(),
                        "&7Accused: &e" + r.getAccusedName(),
                        "&7Reporter: &f" + r.getReporterName(),
                        "&7Category: &b" + r.getCategory().getDisplayName(),
                        "&7Status: " + r.getStatus().getFormatted(),
                        "&7Investigator: &f" + (r.getAssignedStaffName() != null ? r.getAssignedStaffName() : "&cUnassigned"),
                        "&7Evidence: &f" + (r.getEvidenceUrl() != null ? r.getEvidenceUrl() : "None"),
                        "",
                        "&7Description:",
                        "&f" + TextUtil.truncate(r.getDescription(), 80)));

                inv.setItem(45, createItem(Material.NAME_TAG, "&aClaim Investigation", "&7Claim this report as investigator."));
                inv.setItem(47, createItem(Material.BOOK, "&bAdd Note", "&7Add internal investigation note."));
                inv.setItem(49, createItem(Material.LIME_CONCRETE, "&aMark Action Taken", "&7Record punishment/resolution."));
                inv.setItem(51, createItem(Material.RED_CONCRETE, "&cReject / Close", "&7Dismiss unsubstantiated report."));
                inv.setItem(53, createItem(Material.ARROW, "&cBack", "&7Return to queue."));

                player.openInventory(inv);
            });
        });
    }

    // 9. ADMIN CONFIG & 10. STATISTICS MENUS
    public void openAdminMenu(Player player) {
        if (!PermissionChecker.isAdmin(player)) {
            player.sendMessage(TextUtil.colorize("&cYou do not have permission to access admin controls."));
            return;
        }

        ModMailHolder holder = new ModMailHolder(MenuType.ADMIN_CONFIG);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.colorize("&8[&bModMail&8] &4Admin Management"));
        holder.setInventory(inv);

        fillBorders(inv);

        inv.setItem(10, createItem(Material.COMMAND_BLOCK, "&eReload Config", "&7Reloads config.yml and messages safely."));
        inv.setItem(12, createItem(Material.ANVIL, "&bCreate Database Backup", "&7Generates a timestamped zip/sql backup."));
        inv.setItem(14, createItem(Material.BARRIER, "&cPurge Old Data", "&7Clean closed records older than retention days."));
        inv.setItem(16, createItem(Material.BEACON, "&aSystem Statistics", "&7View database stats, queues, and health."));

        player.openInventory(inv);
    }

    public void openStatsMenu(Player player) {
        boolean isOp = PermissionChecker.isAuthoritativeOp(player);
        if (!PermissionChecker.isAdmin(player) && !isOp) {
            player.sendMessage(TextUtil.colorize("&cYou do not have permission to view statistics."));
            return;
        }

        ModMailHolder holder = new ModMailHolder(MenuType.STATISTICS);
        Inventory inv = Bukkit.createInventory(holder, 27, TextUtil.colorize("&8[&bModMail&8] &9System Statistics"));
        holder.setInventory(inv);

        fillBorders(inv);

        database.getDatabaseStats().thenAccept(stats -> {
            Bukkit.getScheduler().runTask(getPlugin(), () -> {
                inv.setItem(10, createItem(Material.BOOK, "&aTickets Overview",
                        "&7Open Tickets: &e" + stats.getOrDefault("open_tickets", 0),
                        "&7Closed Tickets: &f" + stats.getOrDefault("closed_tickets", 0)));

                inv.setItem(12, createItem(Material.IRON_SWORD, "&cPlayer Reports",
                        "&7Pending Reports: &e" + stats.getOrDefault("pending_reports", 0),
                        "&7Resolved Reports: &f" + stats.getOrDefault("closed_reports", 0)));

                if (isOp) {
                    // Only OPs can see staff complaint stats!
                    inv.setItem(14, createItem(Material.NETHER_STAR, "&4Confidential Staff Reports",
                            "&7Pending Review: &c" + stats.getOrDefault("pending_staff_reports", 0),
                            "&7Total Audit Logs: &e" + stats.getOrDefault("total_audit_logs", 0)));
                } else {
                    inv.setItem(14, createItem(Material.GRAY_DYE, "&8Staff Complaints", "&7(Restricted - Operator Access Only)"));
                }

                inv.setItem(16, createItem(Material.REDSTONE_TORCH, "&bIntegration & Queue",
                        "&7Storage Backend: &f" + config.getStorageType(),
                        "&7Discord Enabled: &f" + config.isDiscordEnabled(),
                        "&7Discord Queue Size: &e" + discord.getQueueSize()));

                inv.setItem(18, createItem(Material.ARROW, "&cBack", "&7Return."));
                player.openInventory(inv);
            });
        });
    }
}
