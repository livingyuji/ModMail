# ModMail — Installation & Setup Guide

**Author & Credits:** LivingYuji  
**Plugin Version:** 1.0.0  
**Target Server Platform:** Paper 1.21.1+ (Java 21)

---

## 1. Prerequisites

Before installing ModMail, verify your environment meets these requirements:

- **Minecraft Server Software:** [PaperMC](https://papermc.io) 1.21.1 or compatible forks (Purpur, Folia).
- **Java Runtime Environment:** Java 21 LTS (64-bit). Verify with:
  ```bash
  java -version
  ```
- **Permissions Plugin (Optional):** [LuckPerms](https://luckperms.net) for role and permission management.
- **Database (Optional):** MySQL 8.0+ or MariaDB 10.5+ if you choose not to use the default embedded SQLite database.

---

## 2. Installation Steps (Windows & Linux)

### Step 1: Obtain the Plugin JAR
You can build the plugin from source (see [BUILDING.md](BUILDING.md)) or locate the compiled release JAR:
`build/libs/ModMail-1.0.0.jar`

### Step 2: Stop Your Minecraft Server
Gracefully shut down your server via console:
```text
stop
```

### Step 3: Copy the Plugin JAR
Move or copy `ModMail-1.0.0.jar` into your Minecraft server's `plugins/` directory:
- **Windows:** `C:\path\to\minecraft_server\plugins\ModMail-1.0.0.jar`
- **Linux:** `/home/minecraft/server/plugins/ModMail-1.0.0.jar`

### Step 4: Start the Server
Start your Minecraft server to allow ModMail to generate default configuration and messages files:
```text
[ModMail] Database schema and indexes successfully initialized.
[ModMail] Discord webhook integration is disabled in configuration.
=================================================
 ModMail v1.0.0 — Loaded Successfully
 Developed and Credited to: LivingYuji
 Storage Backend: SQLITE
 Discord Webhook Outgoing Integration: DISABLED
 Operator Staff Report Protection: ACTIVE
=================================================
```

### Step 5: Configure Plugin Settings
Open `plugins/ModMail/config.yml` in a text editor to customize:
- Storage backend (SQLite or MySQL).
- Ticket limits and cooldowns.
- Discord webhooks.

### Step 6: Configure Discord Webhooks (Optional)
If you wish to send notifications to Discord:
1. In your Discord server, open **Server Settings > Integrations > Webhooks**.
2. Create separate webhooks for **Support Tickets**, **Player Reports**, **Confidential Staff Reports**, and **Actions**.
3. **CRITICAL SECURITY NOTE:** The `staff-reports` webhook channel MUST be private and restricted exclusively to server owners / top administrators.
4. Paste the webhook URLs into `config.yml` and set `discord.enabled: true`.

### Step 7: Reload or Restart
Apply your changes:
```text
/modmail reload
```

---

## 3. Verification & Testing

Verify that ModMail is operating correctly:
1. Join the server as a player and type `/modmail`. The **Support Hub GUI** should open.
2. Click **Create Ticket** and follow the chat prompt. Confirm the ticket ID generates (`TICK-000001`).
3. As an operator or staff member, type `/modmail tickets` and confirm the ticket appears in the queue.
4. Test player reporting with `/modmail report <player> <description...>`.
5. Test confidential staff reporting with `/modmail reportstaff <staffMember> <description...>`. Confirm that only server operators can see the complaint.
