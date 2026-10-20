package com.livingyuji.modmail;

import com.livingyuji.modmail.commands.ModMailCommand;
import com.livingyuji.modmail.config.MessageConfig;
import com.livingyuji.modmail.config.ModMailConfig;
import com.livingyuji.modmail.discord.DiscordWebhookService;
import com.livingyuji.modmail.gui.GuiManager;
import com.livingyuji.modmail.gui.ModMailHolder;
import com.livingyuji.modmail.listeners.ChatInputListener;
import com.livingyuji.modmail.listeners.GuiListener;
import com.livingyuji.modmail.listeners.PlayerJoinListener;
import com.livingyuji.modmail.services.InputSessionService;
import com.livingyuji.modmail.services.PlayerReportService;
import com.livingyuji.modmail.services.StaffReportService;
import com.livingyuji.modmail.services.TicketService;
import com.livingyuji.modmail.storage.DatabaseService;
import com.livingyuji.modmail.storage.MySqlDatabaseService;
import com.livingyuji.modmail.storage.SqliteDatabaseService;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.logging.Level;

/**
 * ModMail - Production-Ready Minecraft Support Ticket & Moderation Case Management System.
 * Author & Original Project Credits: LivingYuji
 * Plugin Version: 1.0.0
 */
public class ModMailPlugin extends JavaPlugin {
    private static ModMailPlugin instance;

    private ModMailConfig modMailConfig;
    private MessageConfig messageConfig;
    private DatabaseService databaseService;
    private DiscordWebhookService discordService;
    private InputSessionService inputSessionService;
    private GuiManager guiManager;
    private TicketService ticketService;
    private PlayerReportService playerReportService;
    private StaffReportService staffReportService;

    @Override
    public void onEnable() {
        instance = this;

        // 1. Save default resource files
        saveDefaultConfig();
        saveResourceIfNotExists("messages.yml");

        // 2. Load configurations
        this.modMailConfig = new ModMailConfig(getLogger());
        this.modMailConfig.load(getConfig());

        this.messageConfig = new MessageConfig();
        File messagesFile = new File(getDataFolder(), "messages.yml");
        if (messagesFile.exists()) {
            this.messageConfig.load(YamlConfiguration.loadConfiguration(messagesFile));
        }

        // 3. Initialize Database Storage
        if ("MYSQL".equalsIgnoreCase(modMailConfig.getStorageType()) || "MARIADB".equalsIgnoreCase(modMailConfig.getStorageType())) {
            this.databaseService = new MySqlDatabaseService(
                    getLogger(),
                    modMailConfig.getMysqlHost(),
                    modMailConfig.getMysqlPort(),
                    modMailConfig.getMysqlDatabase(),
                    modMailConfig.getMysqlUsername(),
                    modMailConfig.getMysqlPassword(),
                    modMailConfig.getMysqlMaxPoolSize(),
                    modMailConfig.getMysqlConnectionTimeoutMs(),
                    modMailConfig.getMysqlTablePrefix()
            );
        } else {
            this.databaseService = new SqliteDatabaseService(getLogger(), getDataFolder(), "mm_");
        }

        try {
            databaseService.initialize().join();
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "[ModMail] CRITICAL: Failed to initialize storage backend!", e);
        }

        // 4. Initialize Outgoing-Only Discord Service
        this.discordService = new DiscordWebhookService(getLogger(), modMailConfig);
        this.discordService.start();

        // 5. Initialize Subsystems & Services
        this.inputSessionService = new InputSessionService(this, modMailConfig, messageConfig);
        this.guiManager = new GuiManager(this, modMailConfig, databaseService, discordService);
        this.ticketService = new TicketService(getLogger(), modMailConfig, messageConfig, databaseService, discordService);
        this.playerReportService = new PlayerReportService(getLogger(), modMailConfig, messageConfig, databaseService, discordService);
        this.staffReportService = new StaffReportService(getLogger(), modMailConfig, messageConfig, databaseService, discordService);

        // 6. Register Commands
        ModMailCommand cmdExecutor = new ModMailCommand(this, modMailConfig, messageConfig, ticketService, playerReportService, staffReportService, guiManager, inputSessionService);
        PluginCommand mainCmd = getCommand("modmail");
        if (mainCmd != null) {
            mainCmd.setExecutor(cmdExecutor);
            mainCmd.setTabCompleter(cmdExecutor);
        }

        // 7. Register Listeners
        Bukkit.getPluginManager().registerEvents(new GuiListener(this, guiManager, ticketService, playerReportService, staffReportService, inputSessionService), this);
        Bukkit.getPluginManager().registerEvents(new ChatInputListener(this, inputSessionService), this);
        Bukkit.getPluginManager().registerEvents(new PlayerJoinListener(this, databaseService, messageConfig), this);

        // 8. Recurring Tasks (Session cleanup & Retention Purges)
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> {
            inputSessionService.cleanupExpired();
        }, 600L, 600L); // Every 30 seconds

        // Startup banner
        getLogger().info("=================================================");
        getLogger().info(" ModMail v1.0.0 — Loaded Successfully");
        getLogger().info(" Author & Original Credits: LivingYuji");
        getLogger().info(" Target: Paper 1.21.11 / 1.21.x | Java 21");
        getLogger().info(" Storage Backend: " + modMailConfig.getStorageType());
        getLogger().info(" Discord Webhook Outgoing Integration: " + (modMailConfig.isDiscordEnabled() ? "ENABLED" : "DISABLED"));
        getLogger().info(" Operator Staff Report Protection: ACTIVE");
        getLogger().info("=================================================");
    }

    @Override
    public void onDisable() {
        getLogger().info("[ModMail] Shutting down ModMail plugin...");

        // Close any active plugin GUI inventories to prevent item anomalies
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof ModMailHolder) {
                p.closeInventory();
            }
        }

        if (discordService != null) {
            discordService.shutdown();
        }

        if (databaseService != null) {
            databaseService.shutdown();
        }

        instance = null;
        getLogger().info("[ModMail] Shutdown complete. Goodbye!");
    }

    public void reloadConfiguration() {
        reloadConfig();
        this.modMailConfig.load(getConfig());

        File messagesFile = new File(getDataFolder(), "messages.yml");
        if (messagesFile.exists()) {
            this.messageConfig.load(YamlConfiguration.loadConfiguration(messagesFile));
        }

        getLogger().info("[ModMail] Configuration reloaded successfully.");
    }

    private void saveResourceIfNotExists(String resourcePath) {
        File file = new File(getDataFolder(), resourcePath);
        if (!file.exists()) {
            saveResource(resourcePath, false);
        }
    }

    public static ModMailPlugin getInstance() { return instance; }
    public ModMailConfig getModMailConfig() { return modMailConfig; }
    public MessageConfig getMessageConfig() { return messageConfig; }
    public DatabaseService getDatabaseService() { return databaseService; }
    public DiscordWebhookService getDiscordService() { return discordService; }
    public InputSessionService getInputSessionService() { return inputSessionService; }
    public GuiManager getGuiManager() { return guiManager; }
    public TicketService getTicketService() { return ticketService; }
    public PlayerReportService getPlayerReportService() { return playerReportService; }
    public StaffReportService getStaffReportService() { return staffReportService; }
}
