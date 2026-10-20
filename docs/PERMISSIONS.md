# ModMail — Permissions Reference

**Author & Credits:** LivingYuji  
**Compatible Permissions Managers:** LuckPerms, UltraPermissions, Vault Permissions

---

## 1. Permission Nodes Overview

| Permission Node | Default | Description |
|---|---|---|
| `modmail.use` | `true` | Allows players to open the main ModMail GUI and cancel input sessions. |
| `modmail.create` | `true` | Allows players to submit support tickets. |
| `modmail.report` | `true` | Allows players to submit reports against other players. |
| `modmail.reportstaff` | `true` | Allows players to file confidential complaints against staff members. |
| `modmail.history.self` | `true` | Allows players to view their own ticket history. |
| `modmail.reply` | `true` | Allows players to reply to their active tickets. |
| `modmail.staff` | `op` | Base permission for server moderators and staff members. |
| `modmail.tickets.view` | `op` | Allows viewing and managing the staff ticket queue. |
| `modmail.claim` | `op` | Allows staff to claim support tickets and player reports. |
| `modmail.assign` | `op` | Allows assigning tickets to other staff members. |
| `modmail.notes` | `op` | Allows writing private internal notes on tickets and reports. |
| `modmail.reports.view` | `op` | Allows viewing pending player misconduct reports. |
| `modmail.reports.manage` | `op` | Allows updating and resolving player reports. |
| `modmail.history.others`| `op` | Allows viewing ticket and report history of other players. |
| `modmail.admin` | `op` | Allows accessing administrative statistics and cleanup commands. |
| `modmail.reload` | `op` | Allows reloading configuration and message files. |
| `modmail.export` | `op` | Allows exporting transcripts to disk. |
| `modmail.backup` | `op` | Allows triggering manual database backups. |

---

## 2. Critical Security Distinction: Staff Complaints

> [!IMPORTANT]
> The confidential staff complaint system (`/modmail staffreports`, `/modmail staffreport`, etc.) **does NOT use a permission node**.
>
> In accordance with zero-trust moderation principles, staff complaint access is governed strictly by the player's server-authoritative operator status (`player.isOp()`).
>
> Even if a user has `modmail.admin`, `modmail.*`, or global wildcard `*` via LuckPerms, they **CANNOT** view staff complaints unless their player object is genuinely OP on the Minecraft server (`/op <player>`).

---

## 3. Recommended LuckPerms Configuration Examples

### Default Player Group (`default`)
```yaml
# In-game command: lp group default permission set <node> true
modmail.use: true
modmail.create: true
modmail.report: true
modmail.reportstaff: true
modmail.history.self: true
modmail.reply: true
```

### Moderator Group (`moderator`)
```yaml
# In-game command: lp group moderator permission set <node> true
modmail.staff: true
modmail.tickets.view: true
modmail.claim: true
modmail.assign: true
modmail.notes: true
modmail.reports.view: true
modmail.reports.manage: true
modmail.history.others: true
```

### Senior Admin Group (`admin`)
```yaml
# In-game command: lp group admin permission set <node> true
modmail.admin: true
modmail.reload: true
modmail.export: true
modmail.backup: true
```
*(Note: To allow administrators to review confidential staff reports, execute `/op <player>` directly in server console).*
