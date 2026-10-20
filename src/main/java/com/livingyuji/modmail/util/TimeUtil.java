package com.livingyuji.modmail.util;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class TimeUtil {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'")
            .withZone(ZoneId.of("UTC"));

    private TimeUtil() {}

    public static String formatDate(long millis) {
        if (millis <= 0) return "Never";
        return FORMATTER.format(Instant.ofEpochMilli(millis));
    }

    public static String formatRelative(long millis) {
        if (millis <= 0) return "Never";
        long diffSeconds = Math.max(0, (System.currentTimeMillis() - millis) / 1000);
        if (diffSeconds < 60) return diffSeconds + "s ago";
        long diffMinutes = diffSeconds / 60;
        if (diffMinutes < 60) return diffMinutes + "m ago";
        long diffHours = diffMinutes / 60;
        if (diffHours < 24) return diffHours + "h ago";
        long diffDays = diffHours / 24;
        return diffDays + "d ago";
    }

    public static String formatDuration(long millis) {
        if (millis <= 0) return "0s";
        long seconds = millis / 1000;
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long remSeconds = seconds % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        if (remSeconds > 0 || sb.isEmpty()) sb.append(remSeconds).append("s");
        return sb.toString().trim();
    }
}
