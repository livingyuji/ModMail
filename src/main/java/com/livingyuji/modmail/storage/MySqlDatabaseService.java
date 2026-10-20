package com.livingyuji.modmail.storage;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.File;
import java.io.FileWriter;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MySqlDatabaseService extends AbstractDatabaseService {
    private final String jdbcUrl;
    private final String username;
    private final String password;
    private HikariDataSource hikariDataSource;

    public MySqlDatabaseService(Logger logger, String host, int port, String database,
                                String username, String password, int maxPoolSize,
                                int connectionTimeoutMs, String tablePrefix) {
        super(logger, tablePrefix);
        this.username = username;
        this.password = password;
        this.jdbcUrl = "jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8";

        try {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(jdbcUrl);
            config.setUsername(username);
            config.setPassword(password);
            config.setMaximumPoolSize(maxPoolSize);
            config.setConnectionTimeout(connectionTimeoutMs);
            config.setPoolName("ModMail-MySQL-Pool");
            config.addDataSourceProperty("cachePrepStmts", "true");
            config.addDataSourceProperty("prepStmtCacheSize", "250");
            config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            this.hikariDataSource = new HikariDataSource(config);
            logger.info("[ModMail] HikariCP connection pool initialized for MySQL.");
        } catch (Throwable t) {
            logger.log(Level.WARNING, "[ModMail] HikariCP initialization failed, falling back to direct JDBC driver", t);
        }
    }

    @Override
    protected Connection getConnection() throws SQLException {
        if (hikariDataSource != null && !hikariDataSource.isClosed()) {
            return hikariDataSource.getConnection();
        }
        return DriverManager.getConnection(jdbcUrl, username, password);
    }

    @Override
    protected boolean isMySql() {
        return true;
    }

    @Override
    public synchronized void shutdown() {
        if (hikariDataSource != null && !hikariDataSource.isClosed()) {
            hikariDataSource.close();
        }
        super.shutdown();
    }

    @Override
    public CompletableFuture<File> createBackup(File targetDir) {
        return CompletableFuture.supplyAsync(() -> {
            if (!targetDir.exists()) {
                targetDir.mkdirs();
            }
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss").withZone(ZoneId.of("UTC"));
            String filename = "modmail_mysql_backup_" + dtf.format(Instant.now()) + ".sql";
            File backupFile = new File(targetDir, filename);

            try (Connection conn = getConnection(); Statement st = conn.createStatement();
                 FileWriter writer = new FileWriter(backupFile)) {
                writer.write("-- ModMail MySQL Data Export\n");
                writer.write("-- Date: " + Instant.now() + "\n\n");

                String[] tables = {
                        tablePrefix + "tickets",
                        tablePrefix + "ticket_messages",
                        tablePrefix + "player_reports",
                        tablePrefix + "staff_reports",
                        tablePrefix + "case_notes",
                        tablePrefix + "status_history",
                        tablePrefix + "audit_logs"
                };

                for (String tbl : tables) {
                    writer.write("-- Table: " + tbl + "\n");
                    try (ResultSet rs = st.executeQuery("SELECT * FROM " + tbl)) {
                        int cols = rs.getMetaData().getColumnCount();
                        while (rs.next()) {
                            writer.write("INSERT INTO " + tbl + " VALUES (");
                            for (int i = 1; i <= cols; i++) {
                                Object val = rs.getObject(i);
                                if (val == null) {
                                    writer.write("NULL");
                                } else if (val instanceof Number) {
                                    writer.write(val.toString());
                                } else {
                                    writer.write("'" + val.toString().replace("'", "\\'") + "'");
                                }
                                if (i < cols) writer.write(", ");
                            }
                            writer.write(");\n");
                        }
                    }
                    writer.write("\n");
                }
                logger.info("[ModMail] Successfully exported MySQL data backup to: " + backupFile.getName());
                return backupFile;
            } catch (Exception e) {
                logger.log(Level.SEVERE, "[ModMail] Failed to export MySQL data backup", e);
                throw new RuntimeException("MySQL backup failed", e);
            }
        }, executor);
    }
}
