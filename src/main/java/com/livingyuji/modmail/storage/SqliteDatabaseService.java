package com.livingyuji.modmail.storage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class SqliteDatabaseService extends AbstractDatabaseService {
    private final File dbFile;
    private final String connectionUrl;

    public SqliteDatabaseService(Logger logger, File dataFolder, String tablePrefix) {
        super(logger, tablePrefix);
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.dbFile = new File(dataFolder, "modmail.db");
        this.connectionUrl = "jdbc:sqlite:" + dbFile.getAbsolutePath();
    }

    @Override
    protected Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(connectionUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA busy_timeout = 5000;");
        } catch (SQLException ignored) {}
        return conn;
    }

    @Override
    protected boolean isMySql() {
        return false;
    }

    @Override
    public void shutdown() {
        super.shutdown();
    }

    @Override
    public CompletableFuture<File> createBackup(File targetDir) {
        return CompletableFuture.supplyAsync(() -> {
            if (!targetDir.exists()) {
                targetDir.mkdirs();
            }
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").withZone(ZoneId.of("UTC"));
            String filename = "modmail_backup_" + dtf.format(Instant.now()) + ".zip";
            File backupZip = new File(targetDir, filename);

            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(backupZip));
                 FileInputStream fis = new FileInputStream(dbFile)) {
                ZipEntry entry = new ZipEntry("modmail.db");
                zos.putNextEntry(entry);
                byte[] buffer = new byte[8192];
                int len;
                while ((len = fis.read(buffer)) > 0) {
                    zos.write(buffer, 0, len);
                }
                zos.closeEntry();
                logger.info("[ModMail] Successfully created database backup: " + backupZip.getName());
                return backupZip;
            } catch (Exception e) {
                logger.log(Level.SEVERE, "[ModMail] Failed to create database backup", e);
                throw new RuntimeException("Backup failed", e);
            }
        }, executor);
    }
}
