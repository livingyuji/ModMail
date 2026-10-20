# ModMail — Command Reference

**Author & Credits:** LivingYuji  
**Main Command:** `/modmail`  
**Command Alias:** `/mm`

---

## 1. Player Commands

All player commands require basic access (`modmail.use`).

| Command | Arguments | Permission | Description |
|---|---|---|---|
| `/modmail` | None | `modmail.use` | Opens the main interactive ModMail Support Hub inventory GUI. |
| `/modmail create` | `[description...]` | `modmail.create` | Opens category selection GUI or creates ticket immediately if description provided. |
| `/modmail report` | `<player> <desc...>` | `modmail.report` | Files a formal report against an accused player. |
| `/modmail reportstaff` | `<staff> <desc...>` | `modmail.reportstaff` | Confidentially files a misconduct complaint against a staff member. |
| `/modmail mytickets` | None | `modmail.history.self` | Opens the GUI displaying your personal active and closed support tickets. |
| `/modmail history` | `<ticket-id>` | `modmail.history.self` | Displays a chat transcript of your ticket. Excludes internal staff notes. |
| `/modmail reply` | `<ticket-id> <msg...>` | `modmail.reply` | Sends a reply message to an active ticket. |
| `/modmail cancel` | None | `modmail.use` | Aborts an active interactive chat input session. |

---

## 2. Staff Management Commands

Staff commands require `modmail.staff` or the specific subcommand permission.

| Command | Arguments | Permission | Description |
|---|---|---|---|
| `/modmail tickets` | None | `modmail.tickets.view` | Opens the interactive Staff Ticket Queue GUI. |
| `/modmail reports` | None | `modmail.reports.view` | Opens the interactive Player Report Queue GUI. |
| `/modmail claim` | `<case-id>` | `modmail.claim` | Claims a ticket or report as the primary handler/investigator. |
| `/modmail assign` | `<id> <player>` | `modmail.assign` | Assigns a ticket to another online staff member. |
| `/modmail note` | `<id> <note...>` | `modmail.notes` | Adds a private internal staff note (never displayed to ticket owner). |
| `/modmail priority` | `<id> <LOW\|MED\|HIGH\|URGENT>` | `modmail.tickets.view` | Updates ticket priority level. |
| `/modmail status` | `<id> <status>` | `modmail.tickets.view` | Changes ticket status (`CLAIMED`, `IN_PROGRESS`, `WAITING_FOR_PLAYER`, etc.). |
| `/modmail close` | `<case-id>` | `modmail.tickets.view` | Closes an active ticket or player report. |
| `/modmail reopen` | `<ticket-id>` | `modmail.tickets.view` | Reopens a closed support ticket. |
| `/modmail history` | `<case-id>` | `modmail.history.others` | Displays full case history, including internal notes if permitted. |

---

## 3. Operator-Only Staff Complaint Commands

> [!CAUTION]
> **STRICT SECURITY INVARIANT**:  
> These commands require **authoritative server operator status** (`player.isOp() == true` or console).  
> Custom permissions (`modmail.admin`, `modmail.staff`, `*`) CANNOT bypass this restriction.  
> If an unauthorized user attempts to execute these commands or guess report IDs, the server returns a generic permission denied error and never reveals whether the ID exists.

| Command | Arguments | Access Requirement | Description |
|---|---|---|---|
| `/modmail staffreports` | None | **Server Operator Only** | Opens the confidential OP review queue GUI for staff complaints. |
| `/modmail staffreport` | `<report-id>` | **Server Operator Only** | Displays complete confidential complaint details, witnesses, and evidence in chat. |
| `/modmail staffreportstatus` | `<id> <STATUS>` | **Server Operator Only** | Updates complaint status (`PENDING`, `UNDER_INVESTIGATION`, `RESOLVED`, `DISMISSED`, `CLOSED`). |
| `/modmail staffreportnote` | `<id> <note...>` | **Server Operator Only** | Records a confidential operator investigation note. |
| `/modmail staffreportexport` | `<report-id>` | **Server Operator Only** | Exports the complete confidential investigation transcript to `plugins/ModMail/exports/`. |

---

## 4. Administrative Commands

| Command | Arguments | Permission | Description |
|---|---|---|---|
| `/modmail admin` | None | `modmail.admin` | Opens the Admin Management GUI. |
| `/modmail reload` | None | `modmail.reload` | Reloads `config.yml` and `messages.yml` without resetting database connections. |
| `/modmail stats` | None | `modmail.admin` | Displays storage metrics, active queues, and system health. |
| `/modmail backup` | None | `modmail.backup` | Generates a timestamped database backup archive in `plugins/ModMail/backups/`. |
| `/modmail export` | `<case-id>` | `modmail.export` | Exports a case transcript to a text file. |
| `/modmail cleanup` | None | `modmail.admin` | Purges closed cases older than configured data retention days. |
