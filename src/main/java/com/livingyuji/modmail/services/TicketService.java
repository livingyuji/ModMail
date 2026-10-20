package com.livingyuji.modmail.services;

import com.livingyuji.modmail.config.MessageConfig;
import com.livingyuji.modmail.config.ModMailConfig;
import com.livingyuji.modmail.discord.DiscordWebhookService;
import com.livingyuji.modmail.models.*;
import com.livingyuji.modmail.permissions.PermissionChecker;
import com.livingyuji.modmail.permissions.PermissionNode;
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

public class TicketService {
    private final Logger logger;
    private final ModMailConfig config;
    private final MessageConfig messages;
    private final DatabaseService database;
    private final DiscordWebhookService discord;

    // Cooldown and Debounce tracking
    private final Map<UUID, Long> creationCooldowns = new ConcurrentHashMap<>();
    private final Set<UUID> clickDebounce = Collections.newSetFromMap(new ConcurrentHashMap<>());

    public TicketService(Logger logger, ModMailConfig config, MessageConfig messages,
                         DatabaseService database, DiscordWebhookService discord) {
        this.logger = logger;
        this.config = config;
        this.messages = messages;
        this.database = database;
        this.discord = discord;
    }

    public CompletableFuture<Ticket> createTicket(Player owner, TicketCategory category, String messageContent) {
        if (owner == null) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Owner cannot be null"));
        }

        // Debounce protection
        if (!clickDebounce.add(owner.getUniqueId())) {
            owner.sendMessage(TextUtil.colorize("&cPlease wait a moment before submitting again."));
            return CompletableFuture.completedFuture(null);
        }

        return database.countOpenTickets(owner.getUniqueId()).thenCompose(openCount -> {
            try {
                if (openCount >= config.getMaxOpenTicketsPerPlayer()) {
                    owner.sendMessage(messages.format("ticket-limit-reached", "limit", String.valueOf(config.getMaxOpenTicketsPerPlayer())));
                    return CompletableFuture.completedFuture(null);
                }

                long now = System.currentTimeMillis();
                Long lastCreated = creationCooldowns.get(owner.getUniqueId());
                if (lastCreated != null) {
                    long elapsedSeconds = (now - lastCreated) / 1000;
                    if (elapsedSeconds < config.getTicketCooldownSeconds()) {
                        long remaining = config.getTicketCooldownSeconds() - elapsedSeconds;
                        owner.sendMessage(messages.format("ticket-cooldown", "seconds", String.valueOf(remaining)));
                        return CompletableFuture.completedFuture(null);
                    }
                }

                return database.getNextTicketSequence().thenCompose(seq -> {
                    String id = String.format("TICK-%06d", seq);
                    Ticket ticket = new Ticket(
                            id,
                            owner.getUniqueId(),
                            owner.getName(),
                            category,
                            TicketPriority.MEDIUM,
                            TicketStatus.OPEN,
                            null,
                            null,
                            messageContent,
                            now,
                            now,
                            0
                    );

                    TicketMessage initialMsg = new TicketMessage(
                            0,
                            id,
                            owner.getUniqueId(),
                            owner.getName(),
                            MessageType.PLAYER_REPLY,
                            messageContent,
                            now
                    );

                    return database.saveTicket(ticket)
                            .thenCompose(v -> database.addTicketMessage(initialMsg))
                            .thenApply(v -> {
                                creationCooldowns.put(owner.getUniqueId(), now);

                                // Notify owner
                                owner.sendMessage(messages.format("ticket-created", "id", id));

                                // Notify staff in-game
                                String staffAlert = TextUtil.colorize("&8[&bModMail&8] &eNew ticket &b" + id + " &efrom &f" + owner.getName() + " &7[" + category.getDisplayName() + "]");
                                for (Player staff : Bukkit.getOnlinePlayers()) {
                                    if (PermissionChecker.canViewTickets(staff)) {
                                        staff.sendMessage(staffAlert);
                                    }
                                }

                                // Send Discord webhook notification
                                discord.sendTicketCreated(ticket);

                                // Audit Log
                                database.logAudit(new AuditLogEntry(0, "CREATE_TICKET", owner.getUniqueId(), owner.getName(), id, "Category: " + category.name(), now));

                                return ticket;
                            });
                });
            } finally {
                clickDebounce.remove(owner.getUniqueId());
            }
        });
    }

    public CompletableFuture<Boolean> replyTicket(CommandSender sender, String ticketId, String messageContent) {
        return database.getTicket(ticketId).thenCompose(optTicket -> {
            if (optTicket.isEmpty()) {
                sender.sendMessage(messages.format("ticket-not-found", "id", ticketId));
                return CompletableFuture.completedFuture(false);
            }

            Ticket ticket = optTicket.get();
            long now = System.currentTimeMillis();
            boolean isStaff = PermissionChecker.isStaff(sender);
            boolean isOwner = sender instanceof Player player && player.getUniqueId().equals(ticket.getOwnerUuid());

            if (!isStaff && !isOwner) {
                sender.sendMessage(messages.get("no-permission"));
                return CompletableFuture.completedFuture(false);
            }

            MessageType type;
            UUID senderUuid;
            String senderName = sender.getName();

            if (isOwner) {
                type = MessageType.PLAYER_REPLY;
                senderUuid = ticket.getOwnerUuid();
                if (ticket.getStatus() == TicketStatus.WAITING_FOR_PLAYER) {
                    ticket.setStatus(TicketStatus.IN_PROGRESS);
                }
            } else {
                type = MessageType.STAFF_REPLY;
                senderUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
                if (ticket.getStatus() == TicketStatus.OPEN) {
                    ticket.setStatus(TicketStatus.IN_PROGRESS);
                }
            }

            ticket.setUpdatedAt(now);
            TicketMessage msg = new TicketMessage(0, ticketId, senderUuid, senderName, type, messageContent, now);

            return database.addTicketMessage(msg)
                    .thenCompose(v -> database.updateTicket(ticket))
                    .thenApply(v -> {
                        sender.sendMessage(messages.format("reply-sent", "id", ticketId));

                        // Player or Staff notification
                        if (isStaff) {
                            Player ownerPlayer = Bukkit.getPlayer(ticket.getOwnerUuid());
                            if (ownerPlayer != null && ownerPlayer.isOnline()) {
                                ownerPlayer.sendMessage(TextUtil.colorize("&8[&bModMail&8] &eStaff member &b" + senderName + " &ereplied to your ticket &a" + ticketId + "&e:"));
                                ownerPlayer.sendMessage(TextUtil.colorize("&7\"" + messageContent + "\""));
                            } else {
                                // Mark unread notification for offline player
                                database.markUnreadNotification(ticket.getOwnerUuid(), ticketId);
                            }
                        } else {
                            // Notify assigned staff or online staff
                            String alert = TextUtil.colorize("&8[&bModMail&8] &ePlayer &f" + senderName + " &ereplied to ticket &b" + ticketId);
                            for (Player staff : Bukkit.getOnlinePlayers()) {
                                if (PermissionChecker.canViewTickets(staff)) {
                                    staff.sendMessage(alert);
                                }
                            }
                        }

                        database.logAudit(new AuditLogEntry(0, "REPLY_TICKET", senderUuid, senderName, ticketId, "Type: " + type.name(), now));
                        return true;
                    });
        });
    }

    public CompletableFuture<Boolean> addInternalNote(CommandSender sender, String ticketId, String note) {
        if (!PermissionChecker.canAddNotes(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return CompletableFuture.completedFuture(false);
        }

        return database.getTicket(ticketId).thenCompose(optTicket -> {
            if (optTicket.isEmpty()) {
                sender.sendMessage(messages.format("ticket-not-found", "id", ticketId));
                return CompletableFuture.completedFuture(false);
            }

            long now = System.currentTimeMillis();
            UUID authorUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
            CaseNote caseNote = new CaseNote(0, ticketId, CaseType.TICKET, authorUuid, sender.getName(), note, now);
            TicketMessage msg = new TicketMessage(0, ticketId, authorUuid, sender.getName(), MessageType.INTERNAL_NOTE, note, now);

            return database.addCaseNote(caseNote)
                    .thenCompose(v -> database.addTicketMessage(msg))
                    .thenApply(v -> {
                        sender.sendMessage(messages.format("note-added", "id", ticketId));
                        database.logAudit(new AuditLogEntry(0, "ADD_NOTE", authorUuid, sender.getName(), ticketId, "Internal Note", now));
                        return true;
                    });
        });
    }

    public CompletableFuture<Boolean> claimTicket(Player staff, String ticketId) {
        if (!PermissionChecker.canClaim(staff)) {
            staff.sendMessage(messages.get("no-permission"));
            return CompletableFuture.completedFuture(false);
        }

        return database.getTicket(ticketId).thenCompose(optTicket -> {
            if (optTicket.isEmpty()) {
                staff.sendMessage(messages.format("ticket-not-found", "id", ticketId));
                return CompletableFuture.completedFuture(false);
            }

            Ticket ticket = optTicket.get();
            ticket.setAssignedStaffUuid(staff.getUniqueId());
            ticket.setAssignedStaffName(staff.getName());
            if (ticket.getStatus() == TicketStatus.OPEN) {
                ticket.setStatus(TicketStatus.CLAIMED);
            }
            ticket.setUpdatedAt(System.currentTimeMillis());

            return database.updateTicket(ticket).thenApply(v -> {
                staff.sendMessage(messages.format("ticket-claimed", "id", ticketId, "staff", staff.getName()));
                discord.sendTicketClaimed(ticket, staff.getName());
                database.logAudit(new AuditLogEntry(0, "CLAIM_TICKET", staff.getUniqueId(), staff.getName(), ticketId, "Claimed", System.currentTimeMillis()));
                return true;
            });
        });
    }

    public CompletableFuture<Boolean> assignTicket(CommandSender sender, String ticketId, Player targetStaff) {
        if (!PermissionChecker.canAssign(sender)) {
            sender.sendMessage(messages.get("no-permission"));
            return CompletableFuture.completedFuture(false);
        }

        return database.getTicket(ticketId).thenCompose(optTicket -> {
            if (optTicket.isEmpty()) {
                sender.sendMessage(messages.format("ticket-not-found", "id", ticketId));
                return CompletableFuture.completedFuture(false);
            }

            Ticket ticket = optTicket.get();
            ticket.setAssignedStaffUuid(targetStaff.getUniqueId());
            ticket.setAssignedStaffName(targetStaff.getName());
            if (ticket.getStatus() == TicketStatus.OPEN) {
                ticket.setStatus(TicketStatus.CLAIMED);
            }
            ticket.setUpdatedAt(System.currentTimeMillis());

            UUID senderUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());

            return database.updateTicket(ticket).thenApply(v -> {
                sender.sendMessage(messages.format("ticket-assigned", "id", ticketId, "staff", targetStaff.getName()));
                targetStaff.sendMessage(TextUtil.colorize("&8[&bModMail&8] &eYou have been assigned to ticket &b" + ticketId + " &eby &f" + sender.getName()));
                database.logAudit(new AuditLogEntry(0, "ASSIGN_TICKET", senderUuid, sender.getName(), ticketId, "Assigned to " + targetStaff.getName(), System.currentTimeMillis()));
                return true;
            });
        });
    }

    public CompletableFuture<Boolean> updateStatus(CommandSender sender, String ticketId, TicketStatus newStatus, String reason) {
        return database.getTicket(ticketId).thenCompose(optTicket -> {
            if (optTicket.isEmpty()) {
                sender.sendMessage(messages.format("ticket-not-found", "id", ticketId));
                return CompletableFuture.completedFuture(false);
            }

            Ticket ticket = optTicket.get();
            TicketStatus oldStatus = ticket.getStatus();

            if (!oldStatus.canTransitionTo(newStatus)) {
                sender.sendMessage(TextUtil.colorize("&cInvalid status transition from &e" + oldStatus.name() + " &cto &e" + newStatus.name()));
                return CompletableFuture.completedFuture(false);
            }

            long now = System.currentTimeMillis();
            ticket.setStatus(newStatus);
            ticket.setUpdatedAt(now);
            if (newStatus == TicketStatus.CLOSED || newStatus == TicketStatus.RESOLVED) {
                ticket.setClosedAt(now);
            } else if (newStatus == TicketStatus.OPEN || newStatus == TicketStatus.IN_PROGRESS) {
                ticket.setClosedAt(0);
            }

            UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());
            StatusHistoryEntry entry = new StatusHistoryEntry(0, ticketId, CaseType.TICKET, actorUuid, sender.getName(), oldStatus.name(), newStatus.name(), reason, now);

            return database.updateTicket(ticket)
                    .thenCompose(v -> database.addStatusHistory(entry))
                    .thenApply(v -> {
                        if (newStatus == TicketStatus.CLOSED) {
                            sender.sendMessage(messages.format("ticket-closed", "id", ticketId, "actor", sender.getName()));
                        } else if (oldStatus == TicketStatus.CLOSED && newStatus.isActive()) {
                            sender.sendMessage(messages.format("ticket-reopened", "id", ticketId, "actor", sender.getName()));
                        } else {
                            sender.sendMessage(TextUtil.colorize("&aStatus updated to &e" + newStatus.getDisplayName() + " &afor ticket &e" + ticketId));
                        }

                        // Notify owner if online
                        Player ownerPlayer = Bukkit.getPlayer(ticket.getOwnerUuid());
                        if (ownerPlayer != null && ownerPlayer.isOnline()) {
                            ownerPlayer.sendMessage(TextUtil.colorize("&8[&bModMail&8] &eYour ticket &b" + ticketId + " &estatus has been changed to " + newStatus.getFormatted()));
                        }

                        discord.sendTicketStatusChanged(ticket, sender.getName(), oldStatus.name(), newStatus.name());
                        database.logAudit(new AuditLogEntry(0, "STATUS_CHANGE", actorUuid, sender.getName(), ticketId, oldStatus.name() + " -> " + newStatus.name(), now));
                        return true;
                    });
        });
    }

    public CompletableFuture<Boolean> updatePriority(CommandSender sender, String ticketId, TicketPriority priority) {
        return database.getTicket(ticketId).thenCompose(optTicket -> {
            if (optTicket.isEmpty()) {
                sender.sendMessage(messages.format("ticket-not-found", "id", ticketId));
                return CompletableFuture.completedFuture(false);
            }

            Ticket ticket = optTicket.get();
            ticket.setPriority(priority);
            ticket.setUpdatedAt(System.currentTimeMillis());

            UUID actorUuid = sender instanceof Player p ? p.getUniqueId() : UUID.nameUUIDFromBytes("CONSOLE".getBytes());

            return database.updateTicket(ticket).thenApply(v -> {
                sender.sendMessage(TextUtil.colorize("&aPriority for ticket &e" + ticketId + " &aset to " + priority.getFormatted()));
                database.logAudit(new AuditLogEntry(0, "PRIORITY_CHANGE", actorUuid, sender.getName(), ticketId, priority.name(), System.currentTimeMillis()));
                return true;
            });
        });
    }

    public CompletableFuture<String> exportTranscript(CommandSender sender, String ticketId) {
        return database.getTicket(ticketId).thenCompose(optTicket -> {
            if (optTicket.isEmpty()) {
                return CompletableFuture.completedFuture(null);
            }

            Ticket ticket = optTicket.get();
            boolean isStaff = PermissionChecker.isStaff(sender);
            boolean isOwner = sender instanceof Player p && p.getUniqueId().equals(ticket.getOwnerUuid());

            if (!isStaff && !isOwner) {
                return CompletableFuture.completedFuture(null);
            }

            boolean canExportOthers = PermissionChecker.canExport(sender) || PermissionChecker.canViewOthersHistory(sender);
            if (!isOwner && !canExportOthers) {
                return CompletableFuture.completedFuture(null);
            }

            return database.getTicketMessages(ticketId).thenCompose(messages ->
                    database.getCaseNotes(ticketId, CaseType.TICKET).thenCompose(notes ->
                            database.getStatusHistory(ticketId).thenApply(history -> {
                                boolean includeInternal = isStaff && PermissionChecker.hasPermission(sender, PermissionNode.NOTES);
                                return TranscriptUtil.buildTicketTranscript(ticket, messages, notes, history, includeInternal);
                            })
                    )
            );
        });
    }
}
