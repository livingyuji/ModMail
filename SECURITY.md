# Security Policy for ModMail

ModMail is built with security and confidentiality as core design pillars.

**Author & Credits:** LivingYuji

---

## 1. Supported Versions

| Version | Supported          |
| ------- | ------------------ |
| 1.0.x   | :white_check_mark: |
| < 1.0   | :x:                |

---

## 2. Core Security Invariants

### 2.1 Operator Isolation for Confidential Staff Complaints
- Complaints filed against staff members via `/modmail reportstaff` are restricted strictly to server operators (`player.isOp()`).
- High-level permissions such as `modmail.admin`, `modmail.staff`, or wildcard `*` **do not** bypass the operator check.
- Non-OP players cannot access staff reports by guessing IDs, opening GUIs, or running commands. Any unauthorized attempt returns a generic permission denial and does not reveal whether the report ID exists.
- In-game operator checks and Discord channel permissions are distinct. Server owners must ensure the Discord webhook destination for staff reports (`discord.webhooks.staff-reports`) points to a private Discord channel visible only to trusted owners/operators.

### 2.2 SQL Injection Prevention
- All database operations in SQLite and MySQL use parameterized prepared statements.
- User input is never concatenated directly into SQL queries.

### 2.3 SSRF (Server-Side Request Forgery) Protection
- Evidence URLs and Discord webhook URLs are validated before outbound requests are made.
- Requests to loopback addresses (`127.0.0.1`, `localhost`, `::1`) and private IPv4 ranges (`10.0.0.0/8`, `192.168.0.0/16`, `172.16.0.0/12`, `169.254.0.0/16`) are blocked.

### 2.4 Webhook Token Protection & Mention Suppression
- Webhook URLs are redacted (`/***/`) in console logs and error diagnostics.
- All outgoing Discord webhooks enforce `"allowed_mentions": {"parse": []}` and sanitize `@everyone` and `@here` strings to prevent mention abuse.

---

## 3. Reporting a Vulnerability

If you discover a security vulnerability in ModMail:
1. Please do not open a public issue.
2. Contact LivingYuji privately with technical details and reproduction steps.
3. Vulnerabilities will be validated and patched promptly.
