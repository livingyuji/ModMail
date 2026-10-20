package com.livingyuji.modmail.util;

import java.net.URI;
import java.net.URL;
import java.util.regex.Pattern;

public final class ValidationUtil {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_. *]{2,20}$");
    private static final Pattern TICKET_ID_PATTERN = Pattern.compile("^TICK-\\d{6}$");
    private static final Pattern REPORT_ID_PATTERN = Pattern.compile("^RPT-\\d{6}$");
    private static final Pattern STAFF_REPORT_ID_PATTERN = Pattern.compile("^SR-\\d{6}$");

    private ValidationUtil() {}

    public static boolean isValidUsername(String username) {
        if (username == null) return false;
        return USERNAME_PATTERN.matcher(username).matches();
    }

    public static boolean isValidTicketId(String id) {
        return id != null && TICKET_ID_PATTERN.matcher(id.toUpperCase()).matches();
    }

    public static boolean isValidReportId(String id) {
        return id != null && REPORT_ID_PATTERN.matcher(id.toUpperCase()).matches();
    }

    public static boolean isValidStaffReportId(String id) {
        return id != null && STAFF_REPORT_ID_PATTERN.matcher(id.toUpperCase()).matches();
    }

    public static boolean isValidMessage(String message, int minLength, int maxLength) {
        if (message == null) return false;
        String trimmed = message.trim();
        return trimmed.length() >= minLength && trimmed.length() <= maxLength;
    }

    /**
     * Validates that an evidence URL is safe and valid.
     * Prevents SSRF to internal loopback and private networks.
     */
    public static boolean isValidEvidenceUrl(String urlString) {
        if (urlString == null || urlString.trim().isEmpty()) {
            return false;
        }
        try {
            URI uri = URI.create(urlString.trim());
            URL url = uri.toURL();
            String protocol = url.getProtocol().toLowerCase();
            if (!"http".equals(protocol) && !"https".equals(protocol)) {
                return false;
            }
            String host = url.getHost();
            if (host == null || host.isEmpty()) {
                return false;
            }
            host = host.toLowerCase();
            if (host.equals("localhost") || host.equals("127.0.0.1") || host.equals("::1")) {
                return false;
            }
            if (host.startsWith("10.") || host.startsWith("192.168.") || host.startsWith("169.254.")) {
                return false;
            }
            if (host.matches("^172\\.(1[6-9]|2[0-9]|3[0-1])\\..*")) {
                return false;
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * Validates Discord webhook URL format.
     */
    public static boolean isValidDiscordWebhook(String urlString) {
        if (urlString == null || urlString.trim().isEmpty()) {
            return false;
        }
        String trimmed = urlString.trim();
        return trimmed.startsWith("https://discord.com/api/webhooks/")
                || trimmed.startsWith("https://discordapp.com/api/webhooks/")
                || trimmed.startsWith("https://canary.discord.com/api/webhooks/")
                || trimmed.startsWith("https://ptb.discord.com/api/webhooks/");
    }

    public static String redactWebhookUrl(String url) {
        if (url == null || url.isEmpty()) return "";
        int lastSlash = url.lastIndexOf('/');
        if (lastSlash > 0) {
            return url.substring(0, lastSlash) + "/***/";
        }
        return "***";
    }
}
