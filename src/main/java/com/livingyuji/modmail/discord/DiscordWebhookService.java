package com.livingyuji.modmail.discord;

import com.livingyuji.modmail.config.ModMailConfig;
import com.livingyuji.modmail.models.PlayerReport;
import com.livingyuji.modmail.models.StaffReport;
import com.livingyuji.modmail.models.Ticket;
import com.livingyuji.modmail.util.TimeUtil;
import com.livingyuji.modmail.util.ValidationUtil;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Outgoing-only Discord Webhook dispatcher for ModMail.
 * Strictly avoids Discord bot tokens, Gateway, or two-way messaging.
 * Developed and credited to LivingYuji.
 */
public class DiscordWebhookService {
    private final Logger logger;
    private final ModMailConfig config;
    private final BlockingQueue<QueuedWebhookRequest> queue;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private HttpClient httpClient;
    private Thread workerThread;

    public static class QueuedWebhookRequest {
        private final String destinationName;
        private final String webhookUrl;
        private final DiscordPayload payload;
        private int attempts;

        public QueuedWebhookRequest(String destinationName, String webhookUrl, DiscordPayload payload) {
            this.destinationName = destinationName;
            this.webhookUrl = webhookUrl;
            this.payload = payload;
            this.attempts = 0;
        }

        public String getDestinationName() { return destinationName; }
        public String getWebhookUrl() { return webhookUrl; }
        public DiscordPayload getPayload() { return payload; }
        public int getAttempts() { return attempts; }
        public void incrementAttempts() { this.attempts++; }
    }

    public DiscordWebhookService(Logger logger, ModMailConfig config) {
        this(logger, config, HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(config != null ? config.getDiscordTimeoutSeconds() : 5))
                .build());
    }

    public DiscordWebhookService(Logger logger, ModMailConfig config, HttpClient httpClient) {
        this.logger = logger;
        this.config = config;
        this.httpClient = httpClient;
        int capacity = config != null ? config.getDiscordQueueCapacity() : 1000;
        this.queue = new LinkedBlockingQueue<>(capacity);
    }

    public void setHttpClient(HttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public void start() {
        if (!config.isDiscordEnabled()) {
            logger.info("[ModMail] Discord webhook integration is disabled in configuration.");
            return;
        }

        running.set(true);
        workerThread = new Thread(this::processQueue, "ModMail-Discord-Webhook-Worker");
        workerThread.setDaemon(true);
        workerThread.start();
        logger.info("[ModMail] Discord outgoing webhook service started.");
    }

    public void shutdown() {
        running.set(false);
        if (workerThread != null) {
            workerThread.interrupt();
        }
    }

    public int getQueueSize() {
        return queue.size();
    }

    public boolean enqueue(String destinationName, String webhookUrl, DiscordPayload payload) {
        if (!config.isDiscordEnabled()) {
            return false;
        }

        if (webhookUrl == null || webhookUrl.trim().isEmpty()) {
            return false;
        }

        if (!ValidationUtil.isValidDiscordWebhook(webhookUrl)) {
            logger.warning("[ModMail] Skipped sending to invalid Discord webhook destination: " + destinationName);
            return false;
        }

        QueuedWebhookRequest req = new QueuedWebhookRequest(destinationName, webhookUrl.trim(), payload);
        boolean offered = queue.offer(req);
        if (!offered) {
            logger.warning("[ModMail] Webhook queue overflow! Preserving Minecraft case data while dropping webhook notification for: " + destinationName);
        }
        return offered;
    }

    private void processQueue() {
        long minIntervalMillis = Math.max(1000, 60000 / config.getDiscordMaxMessagesPerMinute());
        long lastSendTime = 0;

        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                QueuedWebhookRequest request = queue.poll(500, TimeUnit.MILLISECONDS);
                if (request == null) {
                    continue;
                }

                // Respect rate limit interval
                long now = System.currentTimeMillis();
                long elapsed = now - lastSendTime;
                if (elapsed < minIntervalMillis) {
                    Thread.sleep(minIntervalMillis - elapsed);
                }

                boolean success = dispatch(request);
                lastSendTime = System.currentTimeMillis();

                if (!success && request.getAttempts() < config.getDiscordRetryAttempts()) {
                    // Exponential backoff retry
                    long backoff = (long) Math.pow(2, request.getAttempts()) * 1000L;
                    Thread.sleep(Math.min(backoff, 10000L));
                    queue.offer(request);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                logger.log(Level.WARNING, "[ModMail] Unexpected error in webhook worker thread", e);
            }
        }
    }

    public boolean dispatch(QueuedWebhookRequest request) {
        request.incrementAttempts();
        try {
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(request.getWebhookUrl()))
                    .timeout(Duration.ofSeconds(config.getDiscordTimeoutSeconds()))
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "ModMail-Minecraft-Plugin/1.0.0 (LivingYuji)")
                    .POST(HttpRequest.BodyPublishers.ofString(request.getPayload().toJson()))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            int code = response.statusCode();

            if (code >= 200 && code < 300) {
                return true;
            } else if (code == 429) {
                logger.warning("[ModMail] Discord rate limit reached on destination: " + request.getDestinationName() + " (Attempt " + request.getAttempts() + ")");
                return false;
            } else {
                logger.warning("[ModMail] Discord webhook returned HTTP " + code + " on destination: " + request.getDestinationName());
                return false;
            }
        } catch (Exception e) {
            logger.warning("[ModMail] Failed to deliver webhook to destination: " + request.getDestinationName() + " (Error: " + e.getMessage() + ")");
            return false;
        }
    }

    // ==========================================
    // NOTIFICATION EVENT DISPATCHERS
    // ==========================================

    public void sendTicketCreated(Ticket ticket) {
        DiscordPayload payload = new DiscordPayload();
        DiscordPayload.Embed embed = new DiscordPayload.Embed()
                .setTitle("📩 New Support Ticket Created: " + ticket.getId())
                .setColor(0x2ECC71) // Green
                .addField("Ticket ID", ticket.getId(), true)
                .addField("Category", ticket.getCategory().getDisplayName(), true)
                .addField("Priority", ticket.getPriority().getDisplayName(), true)
                .addField("Owner", ticket.getOwnerName(), true)
                .addField("Created At", TimeUtil.formatDate(ticket.getCreatedAt()), true)
                .addField("Initial Message", ticket.getInitialMessage(), false);

        payload.addEmbed(embed);
        enqueue("tickets", config.getWebhookTickets(), payload);
    }

    public void sendTicketStatusChanged(Ticket ticket, String actor, String oldStatus, String newStatus) {
        DiscordPayload payload = new DiscordPayload();
        DiscordPayload.Embed embed = new DiscordPayload.Embed()
                .setTitle("🔄 Ticket Status Updated: " + ticket.getId())
                .setColor(0x3498DB) // Blue
                .addField("Ticket ID", ticket.getId(), true)
                .addField("Status Transition", oldStatus + " ➔ **" + newStatus + "**", true)
                .addField("Updated By", actor, true)
                .addField("Owner", ticket.getOwnerName(), true);

        payload.addEmbed(embed);
        enqueue("actions", config.getWebhookActions(), payload);
    }

    public void sendTicketClaimed(Ticket ticket, String staff) {
        DiscordPayload payload = new DiscordPayload();
        DiscordPayload.Embed embed = new DiscordPayload.Embed()
                .setTitle("✋ Ticket Claimed: " + ticket.getId())
                .setColor(0x9B59B6) // Purple
                .addField("Ticket ID", ticket.getId(), true)
                .addField("Claimed By Staff", staff, true)
                .addField("Owner", ticket.getOwnerName(), true);

        payload.addEmbed(embed);
        enqueue("actions", config.getWebhookActions(), payload);
    }

    public void sendPlayerReport(PlayerReport report) {
        DiscordPayload payload = new DiscordPayload();
        DiscordPayload.Embed embed = new DiscordPayload.Embed()
                .setTitle("🚨 New Player Report: " + report.getId())
                .setColor(0xE74C3C) // Red
                .addField("Report ID", report.getId(), true)
                .addField("Reported Player", report.getAccusedName(), true)
                .addField("Reporter", report.getReporterName(), true)
                .addField("Category", report.getCategory().getDisplayName(), true)
                .addField("Incident Time", report.getIncidentTime() != null ? report.getIncidentTime() : "Not specified", true)
                .addField("Witnesses", report.getWitnessNames() != null ? report.getWitnessNames() : "None", true)
                .addField("Description", report.getDescription(), false);

        if (report.getEvidenceUrl() != null && !report.getEvidenceUrl().isEmpty()) {
            embed.addField("Evidence URL", report.getEvidenceUrl(), false);
        }

        payload.addEmbed(embed);
        enqueue("player-reports", config.getWebhookPlayerReports(), payload);
    }

    public void sendPlayerReportStatusChanged(PlayerReport report, String actor, String oldStatus, String newStatus) {
        DiscordPayload payload = new DiscordPayload();
        DiscordPayload.Embed embed = new DiscordPayload.Embed()
                .setTitle("⚖️ Report Status Changed: " + report.getId())
                .setColor(0xF39C12) // Orange
                .addField("Report ID", report.getId(), true)
                .addField("Target", report.getAccusedName(), true)
                .addField("Status Transition", oldStatus + " ➔ **" + newStatus + "**", true)
                .addField("Moderator", actor, true);

        if (report.getActionTaken() != null && !report.getActionTaken().isEmpty()) {
            embed.addField("Action Taken", report.getActionTaken(), false);
        }

        payload.addEmbed(embed);
        enqueue("actions", config.getWebhookActions(), payload);
    }

    /**
     * CRITICAL SECURITY REQUIREMENT:
     * Staff reports MUST be sent EXCLUSIVELY to the dedicated staff-reports webhook.
     * NEVER fall back to tickets, player-reports, actions, or system-logs webhooks!
     */
    public void sendStaffReport(StaffReport report) {
        String staffWebhook = config.getWebhookStaffReports();
        if (staffWebhook == null || staffWebhook.trim().isEmpty()) {
            logger.info("[ModMail] Staff report " + report.getId() + " saved to Minecraft database. Dedicated staff-reports webhook is not configured; no external notification dispatched.");
            return;
        }

        DiscordPayload payload = new DiscordPayload();
        DiscordPayload.Embed embed = new DiscordPayload.Embed()
                .setTitle("🔒 [CONFIDENTIAL] New Staff Complaint: " + report.getId())
                .setColor(0x992D22) // Dark Red
                .setDescription("**ATTENTION: RESTRICTED ACCESS (OPERATORS ONLY)**\nA confidential staff misconduct report has been filed.")
                .addField("Case ID", report.getId(), true)
                .addField("Accused Staff", report.getAccusedStaffName(), true)
                .addField("Category", report.getCategory(), true)
                .addField("Incident Time", report.getIncidentTime() != null ? report.getIncidentTime() : "Not specified", true)
                .addField("Witnesses", report.getWitnessNames() != null ? report.getWitnessNames() : "None", true)
                .addField("Description", report.getDescription(), false);

        if (report.getEvidenceUrl() != null && !report.getEvidenceUrl().isEmpty()) {
            embed.addField("Evidence URL", report.getEvidenceUrl(), false);
        }

        payload.addEmbed(embed);

        // ONLY enqueued to "staff-reports" using the dedicated webhook URL!
        enqueue("staff-reports", staffWebhook, payload);
    }

    public void sendSystemLog(String title, String message, boolean isError) {
        DiscordPayload payload = new DiscordPayload();
        DiscordPayload.Embed embed = new DiscordPayload.Embed()
                .setTitle((isError ? "⚠️ [ERROR] " : "ℹ️ [SYSTEM] ") + title)
                .setColor(isError ? 0xC0392B : 0x7F8C8D)
                .setDescription(message);

        payload.addEmbed(embed);
        enqueue("system-logs", config.getWebhookSystemLogs(), payload);
    }
}
