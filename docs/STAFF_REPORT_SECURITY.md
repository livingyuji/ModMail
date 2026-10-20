# ModMail — Staff Report Security & Confidentiality Guide

**Author & Credits:** LivingYuji  
**Target Subsystem:** Confidential Staff Complaints (`/modmail reportstaff`)

---

## 1. Problem Statement & Threat Model

On many Minecraft servers, normal players who experience misconduct, harassment, or abuse of power from moderators hesitate to speak up because:
1. Conventional ticket plugins allow all moderators to view all incoming tickets.
2. The reported staff member can see the complaint, identify the reporting player, and retaliate.
3. Ordinary staff members often have broad permissions (e.g. `modmail.staff` or `modmail.admin`) that allow them to browse all moderation queues.

---

## 2. The ModMail Zero-Trust Solution

ModMail implements a **hard isolation boundary** for staff complaints:

```mermaid
flowchart TD
    Player["Player files /modmail reportstaff"] --> Core["ModMail Core Engine"]
    Core --> DB[("Database Storage (Restricted)")]
    Core --> Disc["Dedicated Discord Webhook (Private Admin Channel)"]
    
    Sub1["Ordinary Staff / Moderator"] -- "Tries to view GUI/Command" --> Check1{"Is sender true OP?"}
    Check1 -- No --> Deny["ACCESS DENIED (Generic 404/Permission Error)"]
    
    Sub2["Server Operator (OP)"] -- "Executes /modmail staffreports" --> Check2{"Is sender true OP?"}
    Check2 -- Yes --> Allow["ACCESS GRANTED + Audit Log Entry"]
```

---

## 3. Core Principles

### 3.1 Server-Authoritative Operator Verification
- Every reading, updating, or exporting action on staff reports requires `player.isOp() == true` or console.
- **Custom permissions CANNOT bypass this check.** Granting `modmail.admin`, `modmail.staff`, `modmail.*`, or wildcard `*` to a moderator group in LuckPerms **does not** give them access to staff complaints unless they are genuine server OPs in `ops.json`.

### 3.2 Anti-Probing & Generic Denial
- If a non-OP user attempts to guess a staff report ID (e.g. `/modmail staffreport SR-000001`), the server returns:
  `Unknown command or insufficient permission.`
- The server does **not** disclose whether `SR-000001` exists.

### 3.3 Strict Discord Destination Isolation
- Staff report events are routed **exclusively** to `discord.webhooks.staff-reports`.
- If the `staff-reports` webhook URL is blank, ModMail logs an informational warning to the server console and **never** routes the event to general tickets or reports.

### 3.4 Tamper-Proof Audit Logging
- Every time an Operator inspects, updates, or exports a confidential staff complaint, a permanent entry is recorded in `modmail_audit_logs`.
- Operators cannot delete audit log entries from in-game commands.
