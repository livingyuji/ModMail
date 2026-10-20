# ModMail — Discord Webhook Integration Guide

**Author & Credits:** LivingYuji  
**Integration Architecture:** Outgoing-Only HTTP POST to Discord Webhooks  
**External Bot Dependency:** None (No bot token, No Gateway, No two-way sync)

---

## 1. Why Outgoing-Only Webhooks?

ModMail is designed with server stability, security, and simplicity in mind:

- **No Bot Maintenance:** You do not need to host a secondary Discord bot application, generate bot tokens, configure Discord developer portals, or maintain a WebSocket Gateway connection.
- **Zero Risk of Discord Token Leaks:** Because no Discord bot token exists, there are no secrets that could be compromised if configuration files are inspected.
- **Server-Authoritative Moderation:** All ticket handling, conversation replies, claims, and case closures occur directly inside Minecraft. Discord is utilized purely as an alerting and observation feed.

---

## 2. Setting Up Discord Webhooks

### Step 1: Create Destination Channels in Discord
We recommend organizing distinct Discord channels:
1. `#modmail-tickets` (Viewable by staff)
2. `#modmail-reports` (Viewable by staff)
3. `#confidential-staff-reports` (**LOCKED PRIVATE CHANNEL** viewable only by Server Owners / Administrators)
4. `#modmail-log` (Staff audit feed)

### Step 2: Generate Webhooks in Discord
For each channel:
1. Right-click the channel in Discord and select **Edit Channel**.
2. Navigate to **Integrations > Webhooks > New Webhook**.
3. Name the webhook (e.g., `ModMail Tickets`) and click **Copy Webhook URL**.

### Step 3: Populate `config.yml`
Open `plugins/ModMail/config.yml` and paste your URLs:

```yaml
discord:
  enabled: true
  timeout-seconds: 5
  retry-attempts: 3
  queue-capacity: 1000
  max-messages-per-minute: 30
  disable-mentions: true
  webhooks:
    tickets: "https://discord.com/api/webhooks/123456789/tickets_token"
    player-reports: "https://discord.com/api/webhooks/123456789/reports_token"
    staff-reports: "https://discord.com/api/webhooks/123456789/staff_token"
    actions: "https://discord.com/api/webhooks/123456789/actions_token"
    system-logs: "https://discord.com/api/webhooks/123456789/logs_token"
```

Save the file and run `/modmail reload`.

---

## 3. Strict Staff Report Isolation

> [!CAUTION]
> **CRITICAL SECURITY REQUIREMENT**:  
> Staff complaints filed through `/modmail reportstaff` are dispatched **ONLY** to `discord.webhooks.staff-reports`.
>
> If `discord.webhooks.staff-reports` is empty or omitted, the plugin saves the report in Minecraft storage and **NEVER falls back** to the general tickets or player-reports webhooks. This prevents sensitive complaints against staff from accidentally leaking to ordinary moderators.

---

## 4. Rate Limiting & Reliability

1. **Non-Blocking Execution:** All HTTP POST requests run on dedicated background daemon threads. Webhook latency or network interruptions never lag or freeze the Minecraft main thread.
2. **Rate Limit Throttling:** Outbound requests are metered (default: max 30 per minute) to comply with Discord's webhook rate limits.
3. **Queue Overflow Protection:** If Discord goes down or rate limits persist, case data remains safely saved in the persistent database. If the queue overflows, notifications are dropped and an administrator warning is logged.
4. **Mass Mention Protection:** Payload allowed mentions are hard-disabled (`"allowed_mentions": {"parse": []}`) and all text is sanitized to neutralize `@everyone` and `@here` mentions.
