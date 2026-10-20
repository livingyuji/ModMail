package com.livingyuji.modmail.config;

import com.livingyuji.modmail.util.ValidationUtil;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.logging.Logger;

public class ModMailConfig {
    private final Logger logger;

    // Storage
    private String storageType = "SQLITE";
    private String mysqlHost = "127.0.0.1";
    private int mysqlPort = 3306;
    private String mysqlDatabase = "modmail";
    private String mysqlUsername = "root";
    private String mysqlPassword = "";
    private int mysqlMaxPoolSize = 10;
    private int mysqlConnectionTimeoutMs = 5000;
    private String mysqlTablePrefix = "mm_";

    // Tickets
    private int maxOpenTicketsPerPlayer = 2;
    private int ticketCooldownSeconds = 30;
    private int minMessageLength = 5;
    private int maxMessageLength = 2000;

    // Reports
    private int reportCooldownSeconds = 60;
    private boolean allowSelfReport = false;

    // Input Sessions
    private int inputTimeoutSeconds = 60;

    // Retention & Backups
    private int retentionDays = 90;
    private boolean backupEnabled = true;

    // Discord Webhooks
    private boolean discordEnabled = false;
    private int discordTimeoutSeconds = 5;
    private int discordRetryAttempts = 3;
    private int discordQueueCapacity = 1000;
    private int discordMaxMessagesPerMinute = 30;
    private boolean discordDisableMentions = true;

    private String webhookTickets = "";
    private String webhookPlayerReports = "";
    private String webhookStaffReports = "";
    private String webhookActions = "";
    private String webhookSystemLogs = "";

    public ModMailConfig(Logger logger) {
        this.logger = logger;
    }

    public void load(FileConfiguration config) {
        if (config == null) return;

        // Storage
        this.storageType = config.getString("storage.type", "SQLITE").toUpperCase();
        this.mysqlHost = config.getString("storage.mysql.host", "127.0.0.1");
        this.mysqlPort = config.getInt("storage.mysql.port", 3306);
        this.mysqlDatabase = config.getString("storage.mysql.database", "modmail");
        this.mysqlUsername = config.getString("storage.mysql.username", "root");
        this.mysqlPassword = config.getString("storage.mysql.password", "");
        this.mysqlMaxPoolSize = Math.max(1, config.getInt("storage.mysql.max-pool-size", 10));
        this.mysqlConnectionTimeoutMs = Math.max(1000, config.getInt("storage.mysql.connection-timeout-ms", 5000));
        this.mysqlTablePrefix = config.getString("storage.mysql.table-prefix", "mm_");

        // Tickets
        this.maxOpenTicketsPerPlayer = Math.max(1, config.getInt("tickets.max-open-per-player", 2));
        this.ticketCooldownSeconds = Math.max(0, config.getInt("tickets.cooldown-seconds", 30));
        this.minMessageLength = Math.max(1, config.getInt("tickets.min-message-length", 5));
        this.maxMessageLength = Math.min(4000, Math.max(100, config.getInt("tickets.max-message-length", 2000)));

        // Reports
        this.reportCooldownSeconds = Math.max(0, config.getInt("reports.cooldown-seconds", 60));
        this.allowSelfReport = config.getBoolean("reports.allow-self-report", false);

        // Input Sessions
        this.inputTimeoutSeconds = Math.max(10, config.getInt("input.timeout-seconds", 60));

        // Retention & Backups
        this.retentionDays = Math.max(7, config.getInt("retention.days", 90));
        this.backupEnabled = config.getBoolean("backups.enabled", true);

        // Discord
        this.discordEnabled = config.getBoolean("discord.enabled", false);
        this.discordTimeoutSeconds = Math.max(1, config.getInt("discord.timeout-seconds", 5));
        this.discordRetryAttempts = Math.max(0, Math.min(5, config.getInt("discord.retry-attempts", 3)));
        this.discordQueueCapacity = Math.max(50, Math.min(5000, config.getInt("discord.queue-capacity", 1000)));
        this.discordMaxMessagesPerMinute = Math.max(5, Math.min(60, config.getInt("discord.max-messages-per-minute", 30)));
        this.discordDisableMentions = config.getBoolean("discord.disable-mentions", true);

        this.webhookTickets = config.getString("discord.webhooks.tickets", "").trim();
        this.webhookPlayerReports = config.getString("discord.webhooks.player-reports", "").trim();
        this.webhookStaffReports = config.getString("discord.webhooks.staff-reports", "").trim();
        this.webhookActions = config.getString("discord.webhooks.actions", "").trim();
        this.webhookSystemLogs = config.getString("discord.webhooks.system-logs", "").trim();

        // Validate webhooks if enabled
        if (discordEnabled) {
            validateWebhook("Tickets", webhookTickets);
            validateWebhook("Player Reports", webhookPlayerReports);
            validateWebhook("Staff Reports", webhookStaffReports);
            validateWebhook("Actions", webhookActions);
            validateWebhook("System Logs", webhookSystemLogs);
        }
    }

    private void validateWebhook(String name, String url) {
        if (!url.isEmpty() && !ValidationUtil.isValidDiscordWebhook(url)) {
            logger.warning("[ModMail] Configured Discord webhook for '" + name + "' appears to be invalid or insecure!");
        }
    }

    public String getStorageType() { return storageType; }
    public String getMysqlHost() { return mysqlHost; }
    public int getMysqlPort() { return mysqlPort; }
    public String getMysqlDatabase() { return mysqlDatabase; }
    public String getMysqlUsername() { return mysqlUsername; }
    public String getMysqlPassword() { return mysqlPassword; }
    public int getMysqlMaxPoolSize() { return mysqlMaxPoolSize; }
    public int getMysqlConnectionTimeoutMs() { return mysqlConnectionTimeoutMs; }
    public String getMysqlTablePrefix() { return mysqlTablePrefix; }

    public int getMaxOpenTicketsPerPlayer() { return maxOpenTicketsPerPlayer; }
    public int getTicketCooldownSeconds() { return ticketCooldownSeconds; }
    public int getMinMessageLength() { return minMessageLength; }
    public int getMaxMessageLength() { return maxMessageLength; }

    public int getReportCooldownSeconds() { return reportCooldownSeconds; }
    public boolean isAllowSelfReport() { return allowSelfReport; }

    public int getInputTimeoutSeconds() { return inputTimeoutSeconds; }
    public int getRetentionDays() { return retentionDays; }
    public boolean isBackupEnabled() { return backupEnabled; }

    public boolean isDiscordEnabled() { return discordEnabled; }
    public int getDiscordTimeoutSeconds() { return discordTimeoutSeconds; }
    public int getDiscordRetryAttempts() { return discordRetryAttempts; }
    public int getDiscordQueueCapacity() { return discordQueueCapacity; }
    public int getDiscordMaxMessagesPerMinute() { return discordMaxMessagesPerMinute; }
    public boolean isDiscordDisableMentions() { return discordDisableMentions; }

    public String getWebhookTickets() { return webhookTickets; }
    public String getWebhookPlayerReports() { return webhookPlayerReports; }
    public String getWebhookStaffReports() { return webhookStaffReports; }
    public String getWebhookActions() { return webhookActions; }
    public String getWebhookSystemLogs() { return webhookSystemLogs; }
}
