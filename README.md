# ModMail

![Java](https://img.shields.io/badge/Java-21%20LTS-orange.svg)
![Platform](https://img.shields.io/badge/Platform-Paper%201.21.x-blue.svg)
![Version](https://img.shields.io/badge/Version-1.0.0-green.svg)
![License](https://img.shields.io/badge/License-MIT-purple.svg)
![Author](https://img.shields.io/badge/Author-LivingYuji-gold.svg)

> **ModMail** is a private support ticket, player reporting, confidential staff reporting, and moderation case management system for Minecraft servers.
>
> **Original Author & Credits:** LivingYuji  
> **Release Version:** 1.0.0

---

## Table of Contents

1. [Key Features](#key-features)
2. [Security & Staff Report Confidentiality](#security--staff-report-confidentiality)
3. [Discord Webhook Integration (Outgoing Only)](#discord-webhook-integration-outgoing-only)
4. [Commands & Permissions](#commands--permissions)
5. [Storage & Database](#storage--database)
6. [Installation Quickstart](#installation-quickstart)
7. [Building from Source](#building-from-source)
8. [Documentation Index](#documentation-index)
9. [License & Credits](#license--credits)

---

## 1. Key Features

- **Player Support Ticket Engine**:
  - Open private tickets directly in-game using `/modmail` or `/modmail create`.
  - 8 organized categories with automatic routing for reports and staff complaints.
  - Active lifecycle management (`OPEN`, `CLAIMED`, `IN_PROGRESS`, `WAITING_FOR_PLAYER`, `RESOLVED`, `CLOSED`).
  - Strict anti-spam creation cooldowns and configurable concurrent open-ticket limits per player.
  - Offline player join notification engine: alerts players of unread staff replies without leaking details in public chat.
- **Dedicated Player Reporting System**:
  - Report rule violators via `/modmail report <player> <description...>`.
  - Accused player resolution, incident timestamps, evidence URL validation, and witness logs.
  - Full investigation workflow: claim cases, add internal notes, record punishments, and reject false claims.
- **Confidential Staff Complaint System (OP-Only)**:
  - Submit complaints against staff members with `/modmail reportstaff <staffMember> <description...>`.
  - **Server-Authoritative OP Protection**: Only true Minecraft Operators (`player.isOp()`) can view, manage, or export staff reports. Custom permissions cannot bypass this.
  - Dedicated isolated Discord webhook destination (`staff-reports`) with zero fallback to public channels.
- **Modern Inventory GUI Architecture**:
  - 13 distinct inventory menus using vanilla Minecraft items with anti-theft cancellation.
  - Interactive chat input sessions with customizable timeout and instant cancellation (`/modmail cancel`).
- **Flexible Storage**:
  - Embedded zero-config SQLite by default.
  - Full MySQL / MariaDB support with HikariCP connection pooling.
  - Automated timestamped backup generation (ZIP / SQL).

---

## 2. Security & Staff Report Confidentiality

ModMail is built around strict security invariants:

1. **Operator-Only Staff Reports**:
   - Access to confidential staff complaints is validated on the server side using `player.isOp()`.
   - Permissions such as `modmail.admin`, `modmail.staff`, or wildcard `*` **do not grant access**.
   - If a non-OP attempts to view, guess an ID, or export a staff report, the server returns a generic permission denied error and does not disclose whether the ID exists.
2. **Channel Isolation**:
   - Staff reports are dispatched exclusively to the configured `staff-reports` Discord webhook.
   - If the staff report webhook is missing or blank, the report is saved in Minecraft storage and **never** falls back to general tickets or reports.
3. **SSRF & Injection Defense**:
   - Evidence URLs and webhooks are validated against private and loopback IP ranges.
   - Parameterized SQL prepared statements prevent injection attacks.
4. **Mention Suppression**:
   - All outgoing Discord webhooks enforce `"allowed_mentions": {"parse": []}` and sanitize mass pings.

---

## 3. Discord Webhook Integration (Outgoing Only)

ModMail strictly adheres to an **outgoing-only webhook architecture**:
- **No Discord bot is used or required.**
- **No bot tokens, Gateway connections, OAuth, or two-way messaging.**
- Minecraft remains the single authoritative platform for all ticket management, staff actions, and replies.
- High-performance asynchronous background dispatch with rate-limiting (max 30 msgs/min) and retry with exponential backoff.

Configurable destination channels:
- `tickets`: New support tickets
- `player-reports`: Player violation reports
- `staff-reports`: Confidential staff complaints (restricted Discord channel)
- `actions`: Ticket claims, closures, and status changes
- `system-logs`: Server maintenance and health events

---

## 4. Commands & Permissions

### Player Commands
| Command | Permission | Description |
|---|---|---|
| `/modmail` | `modmail.use` | Opens the main ModMail Support Hub GUI |
| `/modmail create` | `modmail.create` | Opens ticket category creation menu |
| `/modmail report <player> <desc>` | `modmail.report` | Submits a player report |
| `/modmail reportstaff <staff> <desc>` | `modmail.reportstaff` | Submits a confidential staff complaint |
| `/modmail mytickets` | `modmail.history.self` | Opens personal ticket history GUI |
| `/modmail reply <id> <message>` | `modmail.reply` | Sends a reply to an active ticket |
| `/modmail cancel` | `modmail.use` | Cancels active chat input session |

### Staff Commands
| Command | Permission | Description |
|---|---|---|
| `/modmail tickets` | `modmail.tickets.view` | Opens the active staff ticket queue GUI |
| `/modmail reports` | `modmail.reports.view` | Opens the player report queue GUI |
| `/modmail claim <id>` | `modmail.claim` | Claims a ticket or report |
| `/modmail assign <id> <player>` | `modmail.assign` | Assigns a ticket to another staff member |
| `/modmail note <id> <message>` | `modmail.notes` | Adds an internal staff note (hidden from player) |
| `/modmail priority <id> <level>` | `modmail.tickets.view` | Updates ticket priority (Low, Med, High, Urgent) |
| `/modmail status <id> <status>` | `modmail.tickets.view` | Updates ticket or report status |
| `/modmail close <id>` | `modmail.tickets.view` | Closes a ticket or report |
| `/modmail reopen <id>` | `modmail.tickets.view` | Reopens a closed ticket |
| `/modmail history <id>` | `modmail.history.others` | Displays ticket history transcript in chat |

### Operator-Only Staff Report Commands (Strict OP Check)
| Command | Requirement | Description |
|---|---|---|
| `/modmail staffreports` | **Server OP** | Opens confidential staff complaint queue |
| `/modmail staffreport <id>` | **Server OP** | Views confidential complaint details |
| `/modmail staffreportstatus <id> <st>` | **Server OP** | Updates staff complaint status |
| `/modmail staffreportnote <id> <msg>` | **Server OP** | Adds confidential operator note |
| `/modmail staffreportexport <id>` | **Server OP** | Exports confidential case transcript |

### Admin Commands
| Command | Permission | Description |
|---|---|---|
| `/modmail admin` | `modmail.admin` | Opens admin configuration GUI |
| `/modmail reload` | `modmail.reload` | Reloads `config.yml` and `messages.yml` |
| `/modmail stats` | `modmail.admin` | Displays system and database stats |
| `/modmail backup` | `modmail.backup` | Triggers a database backup |
| `/modmail export <id>` | `modmail.export` | Exports ticket or report transcript to file |
| `/modmail cleanup` | `modmail.admin` | Purges closed cases older than retention days |

---

## 5. Storage & Database

ModMail supports two database backends:
1. **SQLite (Default)**: Embedded, zero-configuration file stored at `plugins/ModMail/modmail.db`.
2. **MySQL / MariaDB**: Enterprise database with HikariCP connection pooling.

Both backends include thread-safe asynchronous execution, prepared statements, automatic schema initialization, and automated backup generation.

---

## 6. Installation Quickstart

1. Ensure the server runs **Java 21** and **Paper 1.21.1+**.
2. Download or compile `ModMail-1.0.0.jar`.
3. Place `ModMail-1.0.0.jar` into your server's `plugins/` directory.
4. Start the server to generate default `config.yml` and `messages.yml`.
5. *(Optional)* Configure Discord webhooks in `config.yml` and set `discord.enabled: true`.
6. Run `/modmail reload` or restart the server.

For complete setup instructions, see [docs/INSTALLATION.md](docs/INSTALLATION.md).

---

## 7. Building from Source

Requirements: Java 21 LTS, Gradle wrapper included.

```powershell
# Windows
.\gradlew.bat clean build

# Linux / macOS
./gradlew clean build
```

Compiled JAR will be located at:
`build/libs/ModMail-1.0.0.jar`

---

## 8. Documentation Index

- [Installation Guide](docs/INSTALLATION.md)
- [Commands Reference](docs/COMMANDS.md)
- [Permissions Reference](docs/PERMISSIONS.md)
- [Configuration Guide](docs/CONFIGURATION.md)
- [Discord Webhook Setup](docs/DISCORD_WEBHOOKS.md)
- [Database & Backups](docs/DATABASE_AND_BACKUP.md)
- [Staff Report Security & Confidentiality](docs/STAFF_REPORT_SECURITY.md)
- [Building & Compilation](docs/BUILDING.md)

---

## 9. License & Credits

Developed and credited to **LivingYuji**.
Licensed under the [MIT License](LICENSE).
See [COPYRIGHT.md](COPYRIGHT.md) for full trademark notices.
