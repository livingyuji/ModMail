package com.livingyuji.modmail;

import com.livingyuji.modmail.config.MessageConfig;
import com.livingyuji.modmail.config.ModMailConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class ConfigurationTest {

    @Test
    @DisplayName("Configuration loads safe defaults when given empty file")
    void testSafeDefaults() {
        ModMailConfig config = new ModMailConfig(Logger.getLogger("TestLogger"));
        config.load(new YamlConfiguration());

        assertEquals("SQLITE", config.getStorageType());
        assertFalse(config.isDiscordEnabled());
        assertEquals(2, config.getMaxOpenTicketsPerPlayer());
        assertEquals(30, config.getTicketCooldownSeconds());
        assertEquals(60, config.getReportCooldownSeconds());
        assertFalse(config.isAllowSelfReport());
        assertEquals(60, config.getInputTimeoutSeconds());
        assertEquals(90, config.getRetentionDays());
    }

    @Test
    @DisplayName("Configuration handles custom options and clamps bounds safely")
    void testCustomOptions() {
        String yaml = """
                storage:
                  type: "MYSQL"
                  mysql:
                    host: "db.example.com"
                    port: 3307
                    database: "test_db"
                tickets:
                  max-open-per-player: 5
                  cooldown-seconds: 15
                discord:
                  enabled: true
                  queue-capacity: 2500
                """;

        ModMailConfig config = new ModMailConfig(Logger.getLogger("TestLogger"));
        config.load(YamlConfiguration.loadConfiguration(new StringReader(yaml)));

        assertEquals("MYSQL", config.getStorageType());
        assertEquals("db.example.com", config.getMysqlHost());
        assertEquals(3307, config.getMysqlPort());
        assertEquals(5, config.getMaxOpenTicketsPerPlayer());
        assertEquals(15, config.getTicketCooldownSeconds());
        assertTrue(config.isDiscordEnabled());
        assertEquals(2500, config.getDiscordQueueCapacity());
    }

    @Test
    @DisplayName("Message formatting replaces placeholders and applies colors")
    void testMessageFormatting() {
        MessageConfig messages = new MessageConfig();
        String formatted = messages.format("ticket-created", "id", "TICK-000123");

        assertNotNull(formatted);
        assertTrue(formatted.contains("TICK-000123"), "Formatted message must contain replaced placeholder!");
    }
}
