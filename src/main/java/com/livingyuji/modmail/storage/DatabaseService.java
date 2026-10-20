package com.livingyuji.modmail.storage;

import com.livingyuji.modmail.models.AuditLogEntry;
import com.livingyuji.modmail.models.CaseNote;
import com.livingyuji.modmail.models.CaseType;
import com.livingyuji.modmail.models.PlayerReport;
import com.livingyuji.modmail.models.StaffReport;
import com.livingyuji.modmail.models.StatusHistoryEntry;
import com.livingyuji.modmail.models.Ticket;
import com.livingyuji.modmail.models.TicketMessage;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface DatabaseService {
    CompletableFuture<Void> initialize();
    void shutdown();

    // Tickets
    CompletableFuture<Void> saveTicket(Ticket ticket);
    CompletableFuture<Void> updateTicket(Ticket ticket);
    CompletableFuture<Optional<Ticket>> getTicket(String id);
    CompletableFuture<List<Ticket>> getTicketsByOwner(UUID ownerUuid);
    CompletableFuture<List<Ticket>> getActiveTickets();
    CompletableFuture<List<Ticket>> getAllTickets(int page, int pageSize);
    CompletableFuture<Integer> countOpenTickets(UUID ownerUuid);
    CompletableFuture<Integer> getNextTicketSequence();

    // Ticket Messages
    CompletableFuture<Void> addTicketMessage(TicketMessage message);
    CompletableFuture<List<TicketMessage>> getTicketMessages(String ticketId);

    // Player Reports
    CompletableFuture<Void> savePlayerReport(PlayerReport report);
    CompletableFuture<Void> updatePlayerReport(PlayerReport report);
    CompletableFuture<Optional<PlayerReport>> getPlayerReport(String id);
    CompletableFuture<List<PlayerReport>> getPendingReports();
    CompletableFuture<List<PlayerReport>> getAllReports(int page, int pageSize);
    CompletableFuture<Integer> getNextReportSequence();

    // Staff Reports (Restricted)
    CompletableFuture<Void> saveStaffReport(StaffReport report);
    CompletableFuture<Void> updateStaffReport(StaffReport report);
    CompletableFuture<Optional<StaffReport>> getStaffReport(String id);
    CompletableFuture<List<StaffReport>> getPendingStaffReports();
    CompletableFuture<List<StaffReport>> getAllStaffReports(int page, int pageSize);
    CompletableFuture<Integer> getNextStaffReportSequence();

    // Notes
    CompletableFuture<Void> addCaseNote(CaseNote note);
    CompletableFuture<List<CaseNote>> getCaseNotes(String caseId, CaseType type);

    // Status History
    CompletableFuture<Void> addStatusHistory(StatusHistoryEntry entry);
    CompletableFuture<List<StatusHistoryEntry>> getStatusHistory(String caseId);

    // Audit Logging
    CompletableFuture<Void> logAudit(AuditLogEntry entry);
    CompletableFuture<List<AuditLogEntry>> getAuditLogs(int limit);

    // Unread Notifications
    CompletableFuture<Void> markUnreadNotification(UUID playerUuid, String ticketId);
    CompletableFuture<List<String>> getAndClearUnreadNotifications(UUID playerUuid);

    // Maintenance
    CompletableFuture<File> createBackup(File targetDir);
    CompletableFuture<Integer> purgeOldData(int retentionDays);
    CompletableFuture<Map<String, Object>> getDatabaseStats();
}
