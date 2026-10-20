package com.livingyuji.modmail;

import com.livingyuji.modmail.models.*;
import com.livingyuji.modmail.storage.SqliteDatabaseService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class DatabasePersistenceTest {
    @TempDir
    Path tempDir;

    private SqliteDatabaseService databaseService;
    private File dataFolder;

    @BeforeEach
    void setup() {
        dataFolder = tempDir.toFile();
        databaseService = new SqliteDatabaseService(Logger.getLogger("TestLogger"), dataFolder, "mm_");
        databaseService.initialize().join();
    }

    @AfterEach
    void cleanup() {
        if (databaseService != null) {
            databaseService.shutdown();
        }
    }

    @Test
    @DisplayName("Ticket persistence, retrieval and count operations work correctly")
    void testTicketPersistence() {
        UUID ownerUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();
        Ticket ticket = new Ticket("TICK-000001", ownerUuid, "LivingYuji", TicketCategory.BUG_REPORT,
                TicketPriority.HIGH, TicketStatus.OPEN, null, null, "Found a bug", now, now, 0);

        databaseService.saveTicket(ticket).join();

        Optional<Ticket> fetched = databaseService.getTicket("TICK-000001").join();
        assertTrue(fetched.isPresent());
        assertEquals("LivingYuji", fetched.get().getOwnerName());
        assertEquals(TicketCategory.BUG_REPORT, fetched.get().getCategory());
        assertEquals(TicketPriority.HIGH, fetched.get().getPriority());
        assertEquals(TicketStatus.OPEN, fetched.get().getStatus());

        int openCount = databaseService.countOpenTickets(ownerUuid).join();
        assertEquals(1, openCount);

        // Update ticket
        ticket.setStatus(TicketStatus.CLAIMED);
        ticket.setAssignedStaffName("ModStaff");
        databaseService.updateTicket(ticket).join();

        Optional<Ticket> updated = databaseService.getTicket("TICK-000001").join();
        assertTrue(updated.isPresent());
        assertEquals(TicketStatus.CLAIMED, updated.get().getStatus());
        assertEquals("ModStaff", updated.get().getAssignedStaffName());
    }

    @Test
    @DisplayName("Player reports and confidential staff reports persist correctly")
    void testReportsPersistence() {
        UUID reporterUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();

        // Player Report
        PlayerReport pr = new PlayerReport("RPT-000001", reporterUuid, "Reporter1", null, "BadGuy",
                ReportCategory.HACKING_OR_CHEATING, "Speed hacking", "Today", "https://imgur.com/evidence",
                "Witness1", ReportStatus.PENDING, TicketPriority.HIGH, null, null, null, now, now);
        databaseService.savePlayerReport(pr).join();

        Optional<PlayerReport> fetchedPr = databaseService.getPlayerReport("RPT-000001").join();
        assertTrue(fetchedPr.isPresent());
        assertEquals("BadGuy", fetchedPr.get().getAccusedName());
        assertEquals(ReportCategory.HACKING_OR_CHEATING, fetchedPr.get().getCategory());

        // Staff Report
        StaffReport sr = new StaffReport("SR-000001", reporterUuid, "Reporter1", "CorruptMod",
                "Abuse of Power", "Spawned items unfairly", "Yesterday", null, null,
                StaffReportStatus.PENDING, null, null, null, now, now);
        databaseService.saveStaffReport(sr).join();

        Optional<StaffReport> fetchedSr = databaseService.getStaffReport("SR-000001").join();
        assertTrue(fetchedSr.isPresent());
        assertEquals("CorruptMod", fetchedSr.get().getAccusedStaffName());
        assertEquals(StaffReportStatus.PENDING, fetchedSr.get().getStatus());
    }

    @Test
    @DisplayName("Data persists accurately across simulated server restart")
    void testRestartPersistence() {
        UUID owner = UUID.randomUUID();
        Ticket ticket = new Ticket("TICK-000099", owner, "Owner99", TicketCategory.GENERAL_SUPPORT,
                TicketPriority.URGENT, TicketStatus.OPEN, null, null, "Restart test",
                System.currentTimeMillis(), System.currentTimeMillis(), 0);
        databaseService.saveTicket(ticket).join();

        // Simulate server shutdown
        databaseService.shutdown();

        // Reconnect new database service to the existing data folder
        SqliteDatabaseService restartedDb = new SqliteDatabaseService(Logger.getLogger("TestLogger"), dataFolder, "mm_");
        restartedDb.initialize().join();

        Optional<Ticket> restoredTicket = restartedDb.getTicket("TICK-000099").join();
        assertTrue(restoredTicket.isPresent(), "Data must persist across server restarts!");
        assertEquals("Owner99", restoredTicket.get().getOwnerName());
        assertEquals(TicketPriority.URGENT, restoredTicket.get().getPriority());

        restartedDb.shutdown();
    }

    @Test
    @DisplayName("Backup creation generates valid non-empty archive")
    void testBackupCreation() {
        File backupDir = new File(dataFolder, "backups");
        File backupFile = databaseService.createBackup(backupDir).join();

        assertNotNull(backupFile);
        assertTrue(backupFile.exists());
        assertTrue(backupFile.length() > 0, "Backup file should be non-empty");
        assertTrue(backupFile.getName().endsWith(".zip"));
    }

    @Test
    @DisplayName("Database statistics and health checks calculate correctly")
    void testDatabaseStats() {
        Map<String, Object> stats = databaseService.getDatabaseStats().join();
        assertNotNull(stats);
        assertTrue(stats.containsKey("open_tickets"));
        assertTrue(stats.containsKey("pending_reports"));
        assertTrue(stats.containsKey("pending_staff_reports"));
    }
}
