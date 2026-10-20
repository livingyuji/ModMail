# ModMail Changelog

All notable changes to the **ModMail** project will be documented in this file.
The project adheres to [Semantic Versioning](https://semver.org/).

**Author & Project Credits:** LivingYuji

---

## [1.0.0] - 2026-10-13

### Initial Production Release

#### Added
- **Player Support Ticket Engine**:
  - Full support ticket workflow with `/modmail` interactive GUI and `/modmail create`.
  - 8 core categories: General Support, Bug Report, Player Report, Appeal, Store/Payment, Account Issue, Staff Complaint, and Other.
  - Automatic routing of specialized categories (Player Reports and Staff Complaints).
  - Status lifecycle tracking (`OPEN`, `CLAIMED`, `IN_PROGRESS`, `WAITING_FOR_PLAYER`, `RESOLVED`, `CLOSED`) with strict validation.
  - Configurable concurrent ticket limits per player (default: 2) and anti-spam submission cooldowns.
  - Persistent message history distinguishing player replies, staff replies, internal notes, and system events.
  - Offline player join notification engine alerting players of unread staff responses without public chat exposure.

#### Added
- **Dedicated Player-vs-Player Reporting System**:
  - Command `/modmail report <player> <description...>` and GUI submission flow.
  - 9 incident categories (Hacking/Cheating, Harassment, Chat Abuse, Scamming, Bug Abuse, Exploiting, Griefing, Inappropriate Behaviour, Other).
  - Unique report numbering (`RPT-000001`).
  - Evidence URL and witness recording with SSRF protection against loopback/internal addresses.
  - Prevention of accidental self-reporting unless explicitly toggled in configuration.
  - Investigation review workflow with claiming, notes, action taken notes, and status auditing.

#### Added
- **Strictly Confidential OP-Only Staff Complaint System**:
  - Command `/modmail reportstaff <staffMember> <description...>` and confidential submission GUI.
  - Unique case tracking (`SR-000001`).
  - **Server-Authoritative Operator Isolation**: Non-OP users (including users with `modmail.admin` or `*`) are completely denied from reading or modifying staff reports.
  - Anti-probing generic security denial: guessing staff report IDs returns generic permission errors and never leaks ID existence.
  - Confidential audit logging recording which operator viewed or updated which report.
  - Independent Discord notification channel: staff complaints are routed exclusively to `staff-reports` webhook with zero fallback to general channels.

#### Added
- **Outgoing-Only Discord Webhook Integration**:
  - Outgoing HTTP POST webhook engine built using native Java 21 `HttpClient`.
  - Strictly non-bot: zero bot tokens, zero Gateway connection, zero OAuth, and zero Discord-side commands.
  - Independent destination channels: `tickets`, `player-reports`, `staff-reports`, `actions`, and `system-logs`.
  - Asynchronous bounded queue with rate limiting (max 30/min) and exponential backoff retry.
  - Webhook URL secret redaction in all logging outputs.
  - Global allowed mentions suppression (`"allowed_mentions": {"parse": []}`) preventing mass mention abuse.

#### Added
- **Inventory GUI Architecture**:
  - 13 distinct GUI menus using vanilla Minecraft items and color-coded status blocks.
  - Multi-layer anti-theft cancellation across clicks, shift-clicks, hotbar swaps, and inventory drags.
  - Safe interactive chat input sessions with customizable timeout and cancellation keywords (`cancel` / `/modmail cancel`).

#### Added
- **Storage & Database Engine**:
  - Native SQLite backend as zero-configuration default.
  - Optional MySQL/MariaDB backend with connection pooling via HikariCP.
  - Thread-safe asynchronous prepared statement execution via dedicated worker threads.
  - Automated timestamped backup engine (ZIP archives for SQLite, SQL dumps for MySQL).
  - Retention purging for expired closed cases.
