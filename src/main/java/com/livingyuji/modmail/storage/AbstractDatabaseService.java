package com.livingyuji.modmail.storage;

import com.livingyuji.modmail.models.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public abstract class AbstractDatabaseService implements DatabaseService {
    protected final Logger logger;
    protected final String tablePrefix;
    protected final ExecutorService executor;

    protected AbstractDatabaseService(Logger logger, String tablePrefix) {
        this.logger = logger;
        this.tablePrefix = tablePrefix != null ? tablePrefix : "mm_";
        this.executor = Executors.newFixedThreadPool(4, r -> {
            Thread thread = new Thread(r, "ModMail-Database-Worker");
            thread.setDaemon(true);
            return thread;
        });
    }

    protected abstract Connection getConnection() throws SQLException;
    protected abstract boolean isMySql();

    protected String getAutoIncrementSyntax() {
        return isMySql() ? "BIGINT AUTO_INCREMENT PRIMARY KEY" : "INTEGER PRIMARY KEY AUTOINCREMENT";
    }

    @Override
    public CompletableFuture<Void> initialize() {
        return CompletableFuture.runAsync(() -> {
            try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
                String autoInc = getAutoIncrementSyntax();

                // 1. Tickets
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "tickets (" +
                        "id VARCHAR(32) PRIMARY KEY, " +
                        "owner_uuid VARCHAR(36) NOT NULL, " +
                        "owner_name VARCHAR(32) NOT NULL, " +
                        "category VARCHAR(32) NOT NULL, " +
                        "priority VARCHAR(16) NOT NULL, " +
                        "status VARCHAR(32) NOT NULL, " +
                        "assigned_staff_uuid VARCHAR(36), " +
                        "assigned_staff_name VARCHAR(32), " +
                        "initial_message TEXT, " +
                        "created_at BIGINT NOT NULL, " +
                        "updated_at BIGINT NOT NULL, " +
                        "closed_at BIGINT NOT NULL)");

                // 2. Ticket Messages
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "ticket_messages (" +
                        "id " + autoInc + ", " +
                        "ticket_id VARCHAR(32) NOT NULL, " +
                        "sender_uuid VARCHAR(36) NOT NULL, " +
                        "sender_name VARCHAR(32) NOT NULL, " +
                        "message_type VARCHAR(32) NOT NULL, " +
                        "content TEXT NOT NULL, " +
                        "timestamp BIGINT NOT NULL)");

                // 3. Player Reports
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "player_reports (" +
                        "id VARCHAR(32) PRIMARY KEY, " +
                        "reporter_uuid VARCHAR(36) NOT NULL, " +
                        "reporter_name VARCHAR(32) NOT NULL, " +
                        "accused_uuid VARCHAR(36), " +
                        "accused_name VARCHAR(32) NOT NULL, " +
                        "category VARCHAR(32) NOT NULL, " +
                        "description TEXT NOT NULL, " +
                        "incident_time VARCHAR(64), " +
                        "evidence_url VARCHAR(256), " +
                        "witness_names VARCHAR(128), " +
                        "status VARCHAR(32) NOT NULL, " +
                        "priority VARCHAR(16) NOT NULL, " +
                        "assigned_staff_uuid VARCHAR(36), " +
                        "assigned_staff_name VARCHAR(32), " +
                        "action_taken TEXT, " +
                        "created_at BIGINT NOT NULL, " +
                        "updated_at BIGINT NOT NULL)");

                // 4. Staff Reports
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "staff_reports (" +
                        "id VARCHAR(32) PRIMARY KEY, " +
                        "reporter_uuid VARCHAR(36) NOT NULL, " +
                        "reporter_name VARCHAR(32) NOT NULL, " +
                        "accused_staff_name VARCHAR(32) NOT NULL, " +
                        "category VARCHAR(32) NOT NULL, " +
                        "description TEXT NOT NULL, " +
                        "incident_time VARCHAR(64), " +
                        "evidence_url VARCHAR(256), " +
                        "witness_names VARCHAR(128), " +
                        "status VARCHAR(32) NOT NULL, " +
                        "assigned_op_uuid VARCHAR(36), " +
                        "assigned_op_name VARCHAR(32), " +
                        "resolution_note TEXT, " +
                        "created_at BIGINT NOT NULL, " +
                        "updated_at BIGINT NOT NULL)");

                // 5. Case Notes
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "case_notes (" +
                        "id " + autoInc + ", " +
                        "case_id VARCHAR(32) NOT NULL, " +
                        "case_type VARCHAR(32) NOT NULL, " +
                        "author_uuid VARCHAR(36) NOT NULL, " +
                        "author_name VARCHAR(32) NOT NULL, " +
                        "note TEXT NOT NULL, " +
                        "timestamp BIGINT NOT NULL)");

                // 6. Status History
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "status_history (" +
                        "id " + autoInc + ", " +
                        "case_id VARCHAR(32) NOT NULL, " +
                        "case_type VARCHAR(32) NOT NULL, " +
                        "actor_uuid VARCHAR(36) NOT NULL, " +
                        "actor_name VARCHAR(32) NOT NULL, " +
                        "previous_status VARCHAR(32) NOT NULL, " +
                        "new_status VARCHAR(32) NOT NULL, " +
                        "reason VARCHAR(256), " +
                        "timestamp BIGINT NOT NULL)");

                // 7. Audit Logs
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "audit_logs (" +
                        "id " + autoInc + ", " +
                        "action VARCHAR(64) NOT NULL, " +
                        "actor_uuid VARCHAR(36) NOT NULL, " +
                        "actor_name VARCHAR(32) NOT NULL, " +
                        "target_id VARCHAR(32), " +
                        "details TEXT, " +
                        "timestamp BIGINT NOT NULL)");

                // 8. Unread Notifications
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + tablePrefix + "unread_notifications (" +
                        "id " + autoInc + ", " +
                        "player_uuid VARCHAR(36) NOT NULL, " +
                        "ticket_id VARCHAR(32) NOT NULL, " +
                        "timestamp BIGINT NOT NULL)");

                // Create Indexes for optimal performance
                createIndexSafe(stmt, "idx_tickets_owner", tablePrefix + "tickets", "owner_uuid");
                createIndexSafe(stmt, "idx_tickets_status", tablePrefix + "tickets", "status");
                createIndexSafe(stmt, "idx_msg_ticket", tablePrefix + "ticket_messages", "ticket_id");
                createIndexSafe(stmt, "idx_rpt_status", tablePrefix + "player_reports", "status");
                createIndexSafe(stmt, "idx_sr_status", tablePrefix + "staff_reports", "status");
                createIndexSafe(stmt, "idx_notes_case", tablePrefix + "case_notes", "case_id");
                createIndexSafe(stmt, "idx_history_case", tablePrefix + "status_history", "case_id");
                createIndexSafe(stmt, "idx_notif_player", tablePrefix + "unread_notifications", "player_uuid");

                logger.info("[ModMail] Database schema and indexes successfully initialized.");
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Failed to initialize database schema", e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    private void createIndexSafe(Statement stmt, String indexName, String table, String column) {
        try {
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS " + indexName + " ON " + table + " (" + column + ")");
        } catch (SQLException ignored) {
            // Index might already exist on MySQL without IF NOT EXISTS support in older versions
        }
    }

    @Override
    public void shutdown() {
        executor.shutdown();
    }

    // ==========================================
    // TICKETS
    // ==========================================

    @Override
    public CompletableFuture<Void> saveTicket(Ticket ticket) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO " + tablePrefix + "tickets (id, owner_uuid, owner_name, category, priority, status, assigned_staff_uuid, assigned_staff_name, initial_message, created_at, updated_at, closed_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, ticket.getId());
                ps.setString(2, ticket.getOwnerUuid().toString());
                ps.setString(3, ticket.getOwnerName());
                ps.setString(4, ticket.getCategory().name());
                ps.setString(5, ticket.getPriority().name());
                ps.setString(6, ticket.getStatus().name());
                ps.setString(7, ticket.getAssignedStaffUuid() != null ? ticket.getAssignedStaffUuid().toString() : null);
                ps.setString(8, ticket.getAssignedStaffName());
                ps.setString(9, ticket.getInitialMessage());
                ps.setLong(10, ticket.getCreatedAt());
                ps.setLong(11, ticket.getUpdatedAt());
                ps.setLong(12, ticket.getClosedAt());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error saving ticket " + ticket.getId(), e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> updateTicket(Ticket ticket) {
        return CompletableFuture.runAsync(() -> {
            String sql = "UPDATE " + tablePrefix + "tickets SET category = ?, priority = ?, status = ?, assigned_staff_uuid = ?, assigned_staff_name = ?, initial_message = ?, updated_at = ?, closed_at = ? WHERE id = ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, ticket.getCategory().name());
                ps.setString(2, ticket.getPriority().name());
                ps.setString(3, ticket.getStatus().name());
                ps.setString(4, ticket.getAssignedStaffUuid() != null ? ticket.getAssignedStaffUuid().toString() : null);
                ps.setString(5, ticket.getAssignedStaffName());
                ps.setString(6, ticket.getInitialMessage());
                ps.setLong(7, ticket.getUpdatedAt());
                ps.setLong(8, ticket.getClosedAt());
                ps.setString(9, ticket.getId());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error updating ticket " + ticket.getId(), e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Optional<Ticket>> getTicket(String id) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM " + tablePrefix + "tickets WHERE id = ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapTicket(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching ticket " + id, e);
            }
            return Optional.empty();
        }, executor);
    }

    @Override
    public CompletableFuture<List<Ticket>> getTicketsByOwner(UUID ownerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<Ticket> list = new ArrayList<>();
            String sql = "SELECT * FROM " + tablePrefix + "tickets WHERE owner_uuid = ? ORDER BY created_at DESC";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, ownerUuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapTicket(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching tickets for player " + ownerUuid, e);
            }
            return list;
        }, executor);
    }

    @Override
    public CompletableFuture<List<Ticket>> getActiveTickets() {
        return CompletableFuture.supplyAsync(() -> {
            List<Ticket> list = new ArrayList<>();
            String sql = "SELECT * FROM " + tablePrefix + "tickets WHERE status NOT IN ('RESOLVED', 'CLOSED') ORDER BY created_at ASC";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTicket(rs));
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching active tickets", e);
            }
            return list;
        }, executor);
    }

    @Override
    public CompletableFuture<List<Ticket>> getAllTickets(int page, int pageSize) {
        return CompletableFuture.supplyAsync(() -> {
            List<Ticket> list = new ArrayList<>();
            int offset = Math.max(0, (page - 1) * pageSize);
            String sql = "SELECT * FROM " + tablePrefix + "tickets ORDER BY created_at DESC LIMIT ? OFFSET ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, pageSize);
                ps.setInt(2, offset);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapTicket(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching paginated tickets", e);
            }
            return list;
        }, executor);
    }

    @Override
    public CompletableFuture<Integer> countOpenTickets(UUID ownerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT COUNT(*) FROM " + tablePrefix + "tickets WHERE owner_uuid = ? AND status NOT IN ('RESOLVED', 'CLOSED')";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, ownerUuid.toString());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error counting open tickets for " + ownerUuid, e);
            }
            return 0;
        }, executor);
    }

    @Override
    public CompletableFuture<Integer> getNextTicketSequence() {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT COUNT(*) FROM " + tablePrefix + "tickets";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) + 1;
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error getting ticket sequence", e);
            }
            return 1;
        }, executor);
    }

    private Ticket mapTicket(ResultSet rs) throws SQLException {
        String assignedUuidStr = rs.getString("assigned_staff_uuid");
        UUID assignedUuid = assignedUuidStr != null ? UUID.fromString(assignedUuidStr) : null;
        return new Ticket(
                rs.getString("id"),
                UUID.fromString(rs.getString("owner_uuid")),
                rs.getString("owner_name"),
                TicketCategory.fromString(rs.getString("category")),
                TicketPriority.fromString(rs.getString("priority")),
                TicketStatus.fromString(rs.getString("status")),
                assignedUuid,
                rs.getString("assigned_staff_name"),
                rs.getString("initial_message"),
                rs.getLong("created_at"),
                rs.getLong("updated_at"),
                rs.getLong("closed_at")
        );
    }

    // ==========================================
    // TICKET MESSAGES
    // ==========================================

    @Override
    public CompletableFuture<Void> addTicketMessage(TicketMessage message) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO " + tablePrefix + "ticket_messages (ticket_id, sender_uuid, sender_name, message_type, content, timestamp) VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, message.getTicketId());
                ps.setString(2, message.getSenderUuid().toString());
                ps.setString(3, message.getSenderName());
                ps.setString(4, message.getMessageType().name());
                ps.setString(5, message.getContent());
                ps.setLong(6, message.getTimestamp());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error adding ticket message", e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<TicketMessage>> getTicketMessages(String ticketId) {
        return CompletableFuture.supplyAsync(() -> {
            List<TicketMessage> list = new ArrayList<>();
            String sql = "SELECT * FROM " + tablePrefix + "ticket_messages WHERE ticket_id = ? ORDER BY timestamp ASC";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, ticketId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new TicketMessage(
                                rs.getLong("id"),
                                rs.getString("ticket_id"),
                                UUID.fromString(rs.getString("sender_uuid")),
                                rs.getString("sender_name"),
                                MessageType.valueOf(rs.getString("message_type")),
                                rs.getString("content"),
                                rs.getLong("timestamp")
                        ));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching messages for ticket " + ticketId, e);
            }
            return list;
        }, executor);
    }

    // ==========================================
    // PLAYER REPORTS
    // ==========================================

    @Override
    public CompletableFuture<Void> savePlayerReport(PlayerReport report) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO " + tablePrefix + "player_reports (id, reporter_uuid, reporter_name, accused_uuid, accused_name, category, description, incident_time, evidence_url, witness_names, status, priority, assigned_staff_uuid, assigned_staff_name, action_taken, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, report.getId());
                ps.setString(2, report.getReporterUuid().toString());
                ps.setString(3, report.getReporterName());
                ps.setString(4, report.getAccusedUuid() != null ? report.getAccusedUuid().toString() : null);
                ps.setString(5, report.getAccusedName());
                ps.setString(6, report.getCategory().name());
                ps.setString(7, report.getDescription());
                ps.setString(8, report.getIncidentTime());
                ps.setString(9, report.getEvidenceUrl());
                ps.setString(10, report.getWitnessNames());
                ps.setString(11, report.getStatus().name());
                ps.setString(12, report.getPriority().name());
                ps.setString(13, report.getAssignedStaffUuid() != null ? report.getAssignedStaffUuid().toString() : null);
                ps.setString(14, report.getAssignedStaffName());
                ps.setString(15, report.getActionTaken());
                ps.setLong(16, report.getCreatedAt());
                ps.setLong(17, report.getUpdatedAt());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error saving player report " + report.getId(), e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> updatePlayerReport(PlayerReport report) {
        return CompletableFuture.runAsync(() -> {
            String sql = "UPDATE " + tablePrefix + "player_reports SET status = ?, priority = ?, assigned_staff_uuid = ?, assigned_staff_name = ?, action_taken = ?, updated_at = ? WHERE id = ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, report.getStatus().name());
                ps.setString(2, report.getPriority().name());
                ps.setString(3, report.getAssignedStaffUuid() != null ? report.getAssignedStaffUuid().toString() : null);
                ps.setString(4, report.getAssignedStaffName());
                ps.setString(5, report.getActionTaken());
                ps.setLong(6, report.getUpdatedAt());
                ps.setString(7, report.getId());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error updating report " + report.getId(), e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Optional<PlayerReport>> getPlayerReport(String id) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM " + tablePrefix + "player_reports WHERE id = ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapPlayerReport(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching report " + id, e);
            }
            return Optional.empty();
        }, executor);
    }

    @Override
    public CompletableFuture<List<PlayerReport>> getPendingReports() {
        return CompletableFuture.supplyAsync(() -> {
            List<PlayerReport> list = new ArrayList<>();
            String sql = "SELECT * FROM " + tablePrefix + "player_reports WHERE status IN ('PENDING', 'UNDER_REVIEW', 'NEEDS_INFORMATION') ORDER BY created_at ASC";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPlayerReport(rs));
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching pending reports", e);
            }
            return list;
        }, executor);
    }

    @Override
    public CompletableFuture<List<PlayerReport>> getAllReports(int page, int pageSize) {
        return CompletableFuture.supplyAsync(() -> {
            List<PlayerReport> list = new ArrayList<>();
            int offset = Math.max(0, (page - 1) * pageSize);
            String sql = "SELECT * FROM " + tablePrefix + "player_reports ORDER BY created_at DESC LIMIT ? OFFSET ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, pageSize);
                ps.setInt(2, offset);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapPlayerReport(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching paginated reports", e);
            }
            return list;
        }, executor);
    }

    @Override
    public CompletableFuture<Integer> getNextReportSequence() {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT COUNT(*) FROM " + tablePrefix + "player_reports";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) + 1;
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error getting report sequence", e);
            }
            return 1;
        }, executor);
    }

    private PlayerReport mapPlayerReport(ResultSet rs) throws SQLException {
        String accUuidStr = rs.getString("accused_uuid");
        UUID accUuid = accUuidStr != null ? UUID.fromString(accUuidStr) : null;
        String staffUuidStr = rs.getString("assigned_staff_uuid");
        UUID staffUuid = staffUuidStr != null ? UUID.fromString(staffUuidStr) : null;

        return new PlayerReport(
                rs.getString("id"),
                UUID.fromString(rs.getString("reporter_uuid")),
                rs.getString("reporter_name"),
                accUuid,
                rs.getString("accused_name"),
                ReportCategory.fromString(rs.getString("category")),
                rs.getString("description"),
                rs.getString("incident_time"),
                rs.getString("evidence_url"),
                rs.getString("witness_names"),
                ReportStatus.fromString(rs.getString("status")),
                TicketPriority.fromString(rs.getString("priority")),
                staffUuid,
                rs.getString("assigned_staff_name"),
                rs.getString("action_taken"),
                rs.getLong("created_at"),
                rs.getLong("updated_at")
        );
    }

    // ==========================================
    // STAFF REPORTS (CONFIDENTIAL)
    // ==========================================

    @Override
    public CompletableFuture<Void> saveStaffReport(StaffReport report) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO " + tablePrefix + "staff_reports (id, reporter_uuid, reporter_name, accused_staff_name, category, description, incident_time, evidence_url, witness_names, status, assigned_op_uuid, assigned_op_name, resolution_note, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, report.getId());
                ps.setString(2, report.getReporterUuid().toString());
                ps.setString(3, report.getReporterName());
                ps.setString(4, report.getAccusedStaffName());
                ps.setString(5, report.getCategory());
                ps.setString(6, report.getDescription());
                ps.setString(7, report.getIncidentTime());
                ps.setString(8, report.getEvidenceUrl());
                ps.setString(9, report.getWitnessNames());
                ps.setString(10, report.getStatus().name());
                ps.setString(11, report.getAssignedOpUuid() != null ? report.getAssignedOpUuid().toString() : null);
                ps.setString(12, report.getAssignedOpName());
                ps.setString(13, report.getResolutionNote());
                ps.setLong(14, report.getCreatedAt());
                ps.setLong(15, report.getUpdatedAt());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error saving staff report " + report.getId(), e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Void> updateStaffReport(StaffReport report) {
        return CompletableFuture.runAsync(() -> {
            String sql = "UPDATE " + tablePrefix + "staff_reports SET status = ?, assigned_op_uuid = ?, assigned_op_name = ?, resolution_note = ?, updated_at = ? WHERE id = ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, report.getStatus().name());
                ps.setString(2, report.getAssignedOpUuid() != null ? report.getAssignedOpUuid().toString() : null);
                ps.setString(3, report.getAssignedOpName());
                ps.setString(4, report.getResolutionNote());
                ps.setLong(5, report.getUpdatedAt());
                ps.setString(6, report.getId());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error updating staff report " + report.getId(), e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<Optional<StaffReport>> getStaffReport(String id) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT * FROM " + tablePrefix + "staff_reports WHERE id = ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapStaffReport(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching staff report " + id, e);
            }
            return Optional.empty();
        }, executor);
    }

    @Override
    public CompletableFuture<List<StaffReport>> getPendingStaffReports() {
        return CompletableFuture.supplyAsync(() -> {
            List<StaffReport> list = new ArrayList<>();
            String sql = "SELECT * FROM " + tablePrefix + "staff_reports WHERE status IN ('PENDING', 'UNDER_INVESTIGATION') ORDER BY created_at ASC";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapStaffReport(rs));
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching pending staff reports", e);
            }
            return list;
        }, executor);
    }

    @Override
    public CompletableFuture<List<StaffReport>> getAllStaffReports(int page, int pageSize) {
        return CompletableFuture.supplyAsync(() -> {
            List<StaffReport> list = new ArrayList<>();
            int offset = Math.max(0, (page - 1) * pageSize);
            String sql = "SELECT * FROM " + tablePrefix + "staff_reports ORDER BY created_at DESC LIMIT ? OFFSET ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, pageSize);
                ps.setInt(2, offset);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapStaffReport(rs));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching paginated staff reports", e);
            }
            return list;
        }, executor);
    }

    @Override
    public CompletableFuture<Integer> getNextStaffReportSequence() {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT COUNT(*) FROM " + tablePrefix + "staff_reports";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) + 1;
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error getting staff report sequence", e);
            }
            return 1;
        }, executor);
    }

    private StaffReport mapStaffReport(ResultSet rs) throws SQLException {
        String opUuidStr = rs.getString("assigned_op_uuid");
        UUID opUuid = opUuidStr != null ? UUID.fromString(opUuidStr) : null;
        return new StaffReport(
                rs.getString("id"),
                UUID.fromString(rs.getString("reporter_uuid")),
                rs.getString("reporter_name"),
                rs.getString("accused_staff_name"),
                rs.getString("category"),
                rs.getString("description"),
                rs.getString("incident_time"),
                rs.getString("evidence_url"),
                rs.getString("witness_names"),
                StaffReportStatus.fromString(rs.getString("status")),
                opUuid,
                rs.getString("assigned_op_name"),
                rs.getString("resolution_note"),
                rs.getLong("created_at"),
                rs.getLong("updated_at")
        );
    }

    // ==========================================
    // CASE NOTES
    // ==========================================

    @Override
    public CompletableFuture<Void> addCaseNote(CaseNote note) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO " + tablePrefix + "case_notes (case_id, case_type, author_uuid, author_name, note, timestamp) VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, note.getCaseId());
                ps.setString(2, note.getCaseType().name());
                ps.setString(3, note.getAuthorUuid().toString());
                ps.setString(4, note.getAuthorName());
                ps.setString(5, note.getNote());
                ps.setLong(6, note.getTimestamp());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error adding case note", e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<CaseNote>> getCaseNotes(String caseId, CaseType type) {
        return CompletableFuture.supplyAsync(() -> {
            List<CaseNote> list = new ArrayList<>();
            String sql = "SELECT * FROM " + tablePrefix + "case_notes WHERE case_id = ? AND case_type = ? ORDER BY timestamp ASC";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, caseId);
                ps.setString(2, type.name());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new CaseNote(
                                rs.getLong("id"),
                                rs.getString("case_id"),
                                CaseType.valueOf(rs.getString("case_type")),
                                UUID.fromString(rs.getString("author_uuid")),
                                rs.getString("author_name"),
                                rs.getString("note"),
                                rs.getLong("timestamp")
                        ));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching case notes for " + caseId, e);
            }
            return list;
        }, executor);
    }

    // ==========================================
    // STATUS HISTORY
    // ==========================================

    @Override
    public CompletableFuture<Void> addStatusHistory(StatusHistoryEntry entry) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO " + tablePrefix + "status_history (case_id, case_type, actor_uuid, actor_name, previous_status, new_status, reason, timestamp) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, entry.getCaseId());
                ps.setString(2, entry.getCaseType().name());
                ps.setString(3, entry.getActorUuid().toString());
                ps.setString(4, entry.getActorName());
                ps.setString(5, entry.getPreviousStatus());
                ps.setString(6, entry.getNewStatus());
                ps.setString(7, entry.getReason());
                ps.setLong(8, entry.getTimestamp());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error adding status history entry", e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<StatusHistoryEntry>> getStatusHistory(String caseId) {
        return CompletableFuture.supplyAsync(() -> {
            List<StatusHistoryEntry> list = new ArrayList<>();
            String sql = "SELECT * FROM " + tablePrefix + "status_history WHERE case_id = ? ORDER BY timestamp ASC";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, caseId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new StatusHistoryEntry(
                                rs.getLong("id"),
                                rs.getString("case_id"),
                                CaseType.valueOf(rs.getString("case_type")),
                                UUID.fromString(rs.getString("actor_uuid")),
                                rs.getString("actor_name"),
                                rs.getString("previous_status"),
                                rs.getString("new_status"),
                                rs.getString("reason"),
                                rs.getLong("timestamp")
                        ));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching status history for " + caseId, e);
            }
            return list;
        }, executor);
    }

    // ==========================================
    // AUDIT LOGS
    // ==========================================

    @Override
    public CompletableFuture<Void> logAudit(AuditLogEntry entry) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO " + tablePrefix + "audit_logs (action, actor_uuid, actor_name, target_id, details, timestamp) VALUES (?, ?, ?, ?, ?, ?)";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, entry.getAction());
                ps.setString(2, entry.getActorUuid().toString());
                ps.setString(3, entry.getActorName());
                ps.setString(4, entry.getTargetId());
                ps.setString(5, entry.getDetails());
                ps.setLong(6, entry.getTimestamp());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error writing audit log", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<AuditLogEntry>> getAuditLogs(int limit) {
        return CompletableFuture.supplyAsync(() -> {
            List<AuditLogEntry> list = new ArrayList<>();
            String sql = "SELECT * FROM " + tablePrefix + "audit_logs ORDER BY timestamp DESC LIMIT ?";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, Math.max(1, limit));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(new AuditLogEntry(
                                rs.getLong("id"),
                                rs.getString("action"),
                                UUID.fromString(rs.getString("actor_uuid")),
                                rs.getString("actor_name"),
                                rs.getString("target_id"),
                                rs.getString("details"),
                                rs.getLong("timestamp")
                        ));
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching audit logs", e);
            }
            return list;
        }, executor);
    }

    // ==========================================
    // UNREAD NOTIFICATIONS
    // ==========================================

    @Override
    public CompletableFuture<Void> markUnreadNotification(UUID playerUuid, String ticketId) {
        return CompletableFuture.runAsync(() -> {
            String sql = "INSERT INTO " + tablePrefix + "unread_notifications (player_uuid, ticket_id, timestamp) VALUES (?, ?, ?)";
            try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, playerUuid.toString());
                ps.setString(2, ticketId);
                ps.setLong(3, System.currentTimeMillis());
                ps.executeUpdate();
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error marking unread notification", e);
            }
        }, executor);
    }

    @Override
    public CompletableFuture<List<String>> getAndClearUnreadNotifications(UUID playerUuid) {
        return CompletableFuture.supplyAsync(() -> {
            List<String> list = new ArrayList<>();
            String selectSql = "SELECT ticket_id FROM " + tablePrefix + "unread_notifications WHERE player_uuid = ?";
            String deleteSql = "DELETE FROM " + tablePrefix + "unread_notifications WHERE player_uuid = ?";
            try (Connection conn = getConnection()) {
                try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                    ps.setString(1, playerUuid.toString());
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            list.add(rs.getString("ticket_id"));
                        }
                    }
                }
                if (!list.isEmpty()) {
                    try (PreparedStatement delPs = conn.prepareStatement(deleteSql)) {
                        delPs.setString(1, playerUuid.toString());
                        delPs.executeUpdate();
                    }
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error fetching unread notifications for " + playerUuid, e);
            }
            return list;
        }, executor);
    }

    // ==========================================
    // MAINTENANCE & STATS
    // ==========================================

    @Override
    public CompletableFuture<Integer> purgeOldData(int retentionDays) {
        return CompletableFuture.supplyAsync(() -> {
            long cutoff = System.currentTimeMillis() - (retentionDays * 86400000L);
            int purged = 0;
            String purgeTickets = "DELETE FROM " + tablePrefix + "tickets WHERE status IN ('RESOLVED', 'CLOSED') AND closed_at > 0 AND closed_at < ?";
            String purgeReports = "DELETE FROM " + tablePrefix + "player_reports WHERE status IN ('ACTION_TAKEN', 'REJECTED', 'CLOSED') AND updated_at < ?";

            try (Connection conn = getConnection()) {
                try (PreparedStatement ps = conn.prepareStatement(purgeTickets)) {
                    ps.setLong(1, cutoff);
                    purged += ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement(purgeReports)) {
                    ps.setLong(1, cutoff);
                    purged += ps.executeUpdate();
                }
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error executing data retention cleanup", e);
            }
            return purged;
        }, executor);
    }

    @Override
    public CompletableFuture<Map<String, Object>> getDatabaseStats() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Object> stats = new LinkedHashMap<>();
            try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
                stats.put("open_tickets", countQuery(st, "SELECT COUNT(*) FROM " + tablePrefix + "tickets WHERE status NOT IN ('RESOLVED', 'CLOSED')"));
                stats.put("closed_tickets", countQuery(st, "SELECT COUNT(*) FROM " + tablePrefix + "tickets WHERE status IN ('RESOLVED', 'CLOSED')"));
                stats.put("pending_reports", countQuery(st, "SELECT COUNT(*) FROM " + tablePrefix + "player_reports WHERE status IN ('PENDING', 'UNDER_REVIEW', 'NEEDS_INFORMATION')"));
                stats.put("closed_reports", countQuery(st, "SELECT COUNT(*) FROM " + tablePrefix + "player_reports WHERE status IN ('ACTION_TAKEN', 'REJECTED', 'CLOSED')"));
                stats.put("pending_staff_reports", countQuery(st, "SELECT COUNT(*) FROM " + tablePrefix + "staff_reports WHERE status IN ('PENDING', 'UNDER_INVESTIGATION')"));
                stats.put("total_audit_logs", countQuery(st, "SELECT COUNT(*) FROM " + tablePrefix + "audit_logs"));
            } catch (SQLException e) {
                logger.log(Level.SEVERE, "[ModMail] Error calculating database stats", e);
            }
            return stats;
        }, executor);
    }

    private int countQuery(Statement st, String sql) {
        try (ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException ignored) {}
        return 0;
    }
}
