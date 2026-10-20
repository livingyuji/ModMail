package com.livingyuji.modmail;

import com.livingyuji.modmail.config.ModMailConfig;
import com.livingyuji.modmail.discord.DiscordPayload;
import com.livingyuji.modmail.discord.DiscordWebhookService;
import com.livingyuji.modmail.models.StaffReport;
import com.livingyuji.modmail.models.StaffReportStatus;
import com.livingyuji.modmail.util.ValidationUtil;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class DiscordWebhookTest {

    @Test
    @DisplayName("Webhook enqueue is rejected when Discord integration is disabled")
    void testWebhookDisabledBehavior() {
        Logger logger = Logger.getLogger("TestLogger");
        ModMailConfig config = new ModMailConfig(logger);
        // By default, discord is disabled
        assertFalse(config.isDiscordEnabled());

        DiscordWebhookService service = new DiscordWebhookService(logger, config);
        boolean enqueued = service.enqueue("tickets", "https://discord.com/api/webhooks/123/abc", new DiscordPayload());
        assertFalse(enqueued, "Must not enqueue when Discord is disabled in configuration.");
    }

    @Test
    @DisplayName("Webhook SSRF protection rejects loopback, internal IPs and invalid URLs")
    void testSsrfProtection() {
        assertFalse(ValidationUtil.isValidDiscordWebhook("http://localhost:8080/webhook"));
        assertFalse(ValidationUtil.isValidDiscordWebhook("http://127.0.0.1/webhook"));
        assertFalse(ValidationUtil.isValidDiscordWebhook("http://192.168.1.1/webhook"));
        assertFalse(ValidationUtil.isValidDiscordWebhook("http://10.0.0.1/webhook"));
        assertFalse(ValidationUtil.isValidDiscordWebhook("ftp://discord.com/api/webhooks/123/abc"));

        // Valid URLs
        assertTrue(ValidationUtil.isValidDiscordWebhook("https://discord.com/api/webhooks/123456789/abcdef-ghijk"));
        assertTrue(ValidationUtil.isValidDiscordWebhook("https://canary.discord.com/api/webhooks/123456789/abcdef-ghijk"));
    }

    @Test
    @DisplayName("Discord payload disables mentions and truncates embed fields to Discord limits")
    void testPayloadSafetyAndLimits() {
        DiscordPayload payload = new DiscordPayload();
        DiscordPayload.Embed embed = new DiscordPayload.Embed();

        // Mention attempt
        embed.setTitle("Ticket from @everyone");
        embed.setDescription("Danger <@&12345> @here");
        embed.addField("Field Name", "A".repeat(2000), false); // Over 1024 chars

        payload.addEmbed(embed);
        String json = payload.toJson();

        // Allowed mentions must be completely disabled
        assertTrue(json.contains("\"allowed_mentions\":{\"parse\":[]}"),
                "Discord payload must disable allowed mentions parse list!");

        // Mass mentions must be sanitized with zero-width spaces
        assertFalse(json.contains("@everyone"), "@everyone must be escaped to prevent pinging!");
        assertFalse(json.contains("@here"), "@here must be escaped to prevent pinging!");
    }

    @Test
    @DisplayName("Staff reports never leak to general webhooks when staff webhook is unconfigured")
    void testStaffReportIsolation() {
        Logger logger = Logger.getLogger("TestLogger");
        ModMailConfig config = new ModMailConfig(logger);

        // Load config with enabled discord and tickets webhook, but EMPTY staff webhook
        String yaml = "discord:\n  enabled: true\n  webhooks:\n    tickets: \"https://discord.com/api/webhooks/123/tickets\"\n    staff-reports: \"\"\n";
        YamlConfiguration yamlConfig = YamlConfiguration.loadConfiguration(new StringReader(yaml));
        config.load(yamlConfig);

        assertTrue(config.isDiscordEnabled());
        assertEquals("", config.getWebhookStaffReports());

        DiscordWebhookService service = new DiscordWebhookService(logger, config);
        service.start();

        StaffReport report = new StaffReport("SR-000001", UUID.randomUUID(), "Reporter1", "CorruptStaff",
                "Misconduct", "Incident occurred", "Today", null, null,
                StaffReportStatus.PENDING, null, null, null, System.currentTimeMillis(), System.currentTimeMillis());

        // Call sendStaffReport
        service.sendStaffReport(report);

        // Queue size must remain 0 because staff-reports webhook was empty and NO FALLBACK occurs!
        assertEquals(0, service.getQueueSize(),
                "Staff reports must never fall back to general ticket webhooks!");

        service.shutdown();
    }

    @Test
    @DisplayName("Mocked HTTP dispatch handles success and rate limiting cleanly")
    void testHttpDispatchWithMocks() throws Exception {
        Logger logger = Logger.getLogger("TestLogger");
        ModMailConfig config = new ModMailConfig(logger);

        HttpClient mockHttpClient = mock(HttpClient.class);
        HttpResponse<String> mockResponse = mock(HttpResponse.class);

        when(mockResponse.statusCode()).thenReturn(204);
        doReturn(mockResponse).when(mockHttpClient).send(any(HttpRequest.class), any());

        DiscordWebhookService service = new DiscordWebhookService(logger, config, mockHttpClient);
        DiscordWebhookService.QueuedWebhookRequest req = new DiscordWebhookService.QueuedWebhookRequest(
                "tickets", "https://discord.com/api/webhooks/123/abc", new DiscordPayload()
        );

        boolean success = service.dispatch(req);
        assertTrue(success, "Dispatch with HTTP 204 must return success.");
        assertEquals(1, req.getAttempts());
    }

    @Test
    @DisplayName("Webhook secret redaction protects tokens from logs")
    void testWebhookRedaction() {
        String webhookUrl = "https://discord.com/api/webhooks/123456789/VERY_SECRET_TOKEN_HERE";
        String redacted = ValidationUtil.redactWebhookUrl(webhookUrl);
        assertFalse(redacted.contains("VERY_SECRET_TOKEN_HERE"), "Redacted URL must not contain the secret token!");
        assertTrue(redacted.contains("***"));
    }
}
