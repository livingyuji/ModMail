package com.livingyuji.modmail.discord;

import com.livingyuji.modmail.util.TextUtil;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class DiscordPayload {
    private String username = "ModMail";
    private String avatarUrl = "https://raw.githubusercontent.com/LivingYuji/ModMail/main/assets/icon.png";
    private final List<Embed> embeds = new ArrayList<>();

    public static class EmbedField {
        private final String name;
        private final String value;
        private final boolean inline;

        public EmbedField(String name, String value, boolean inline) {
            this.name = TextUtil.truncate(TextUtil.escapeDiscord(name), 256);
            this.value = TextUtil.truncate(TextUtil.escapeDiscord(value), 1024);
            this.inline = inline;
        }

        public String toJson() {
            return "{\"name\":\"" + escapeJson(name) + "\",\"value\":\"" + escapeJson(value) + "\",\"inline\":" + inline + "}";
        }
    }

    public static class Embed {
        private String title;
        private String description;
        private int color = 0x3498DB; // Default blue
        private final List<EmbedField> fields = new ArrayList<>();
        private String footerText = "ModMail v1.0.0 by LivingYuji";
        private String timestamp = Instant.now().toString();

        public Embed setTitle(String title) {
            this.title = TextUtil.truncate(TextUtil.escapeDiscord(title), 256);
            return this;
        }

        public Embed setDescription(String description) {
            this.description = TextUtil.truncate(TextUtil.escapeDiscord(description), 4096);
            return this;
        }

        public Embed setColor(int color) {
            this.color = color;
            return this;
        }

        public Embed addField(String name, String value, boolean inline) {
            if (fields.size() < 25) {
                fields.add(new EmbedField(name, value, inline));
            }
            return this;
        }

        public Embed setFooter(String footerText) {
            this.footerText = TextUtil.truncate(footerText, 2048);
            return this;
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder("{");
            if (title != null) {
                sb.append("\"title\":\"").append(escapeJson(title)).append("\",");
            }
            if (description != null) {
                sb.append("\"description\":\"").append(escapeJson(description)).append("\",");
            }
            sb.append("\"color\":").append(color).append(",");
            sb.append("\"fields\":[");
            for (int i = 0; i < fields.size(); i++) {
                sb.append(fields.get(i).toJson());
                if (i < fields.size() - 1) sb.append(",");
            }
            sb.append("],");
            if (footerText != null) {
                sb.append("\"footer\":{\"text\":\"").append(escapeJson(footerText)).append("\"},");
            }
            sb.append("\"timestamp\":\"").append(escapeJson(timestamp)).append("\"");
            sb.append("}");
            return sb.toString();
        }
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public void addEmbed(Embed embed) {
        this.embeds.add(embed);
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"username\":\"").append(escapeJson(username)).append("\",");
        if (avatarUrl != null && !avatarUrl.isEmpty()) {
            sb.append("\"avatar_url\":\"").append(escapeJson(avatarUrl)).append("\",");
        }
        sb.append("\"allowed_mentions\":{\"parse\":[]},"); // Disables mass mentions completely
        sb.append("\"embeds\":[");
        for (int i = 0; i < embeds.size(); i++) {
            sb.append(embeds.get(i).toJson());
            if (i < embeds.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    private static String escapeJson(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < ' ') {
                        String t = "000" + Integer.toHexString(c);
                        sb.append("\\u").append(t.substring(t.length() - 4));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
