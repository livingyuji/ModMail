# ModMail — Database & Backup Guide

**Author & Credits:** LivingYuji  
**Supported Storage Engines:** SQLite (Default), MySQL, MariaDB

---

## 1. Storage Architecture

ModMail stores all cases persistently across server restarts:
- `tickets`: Core ticket records, creator UUID, priority, assigned staff, status.
- `ticket_messages`: Every message, sender UUID, timestamp, and message type (player reply, staff reply, internal note).
- `player_reports`: Player misconduct reports, evidence URLs, incident times.
- `staff_reports`: Confidential staff complaints (OP-accessible only).
- `case_notes`: Internal investigation notes attached to tickets or reports.
- `status_history`: Complete audit trail of every status transition and reason.
- `audit_logs`: Detailed administrative action logs.
- `unread_notifications`: Tracking unread replies for offline players.

---

## 2. Default SQLite Backend

ModMail defaults to SQLite, requiring zero external server configuration.
- Database file: `plugins/ModMail/modmail.db`
- Embedded, fast, zero network overhead.
- Perfect for single-server setups and networks not sharing cross-server cases.

---

## 3. MySQL / MariaDB Backend

For servers requiring centralized storage:
1. Create a MySQL database and user:
   ```sql
   CREATE DATABASE modmail CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   CREATE USER 'modmail_user'@'%' IDENTIFIED BY 'YourSecurePasswordHere';
   GRANT ALL PRIVILEGES ON modmail.* TO 'modmail_user'@'%';
   FLUSH PRIVILEGES;
   ```
2. Edit `plugins/ModMail/config.yml`:
   ```yaml
   storage:
     type: "MYSQL"
     mysql:
       host: "127.0.0.1"
       port: 3306
       database: "modmail"
       username: "modmail_user"
       password: "YourSecurePasswordHere"
       max-pool-size: 10
       connection-timeout-ms: 5000
       table-prefix: "mm_"
   ```
3. Restart your server. ModMail initializes all tables and indexes automatically.

---

## 4. Backups and Disaster Recovery

### Automatic & Manual Backups
- **Command:** Run `/modmail backup` in-game or via console.
- **SQLite:** Creates a timestamped `.zip` containing a compressed copy of `modmail.db` in `plugins/ModMail/backups/`.
- **MySQL:** Generates a timestamped `.sql` dump containing SQL insert statements in `plugins/ModMail/backups/`.

### Restoring from Backup
- **SQLite:** Stop the server, extract the backup archive, replace `plugins/ModMail/modmail.db`, and start the server.
- **MySQL:** Import the `.sql` backup file using the MySQL CLI:
  ```bash
  mysql -u modmail_user -p modmail < modmail_mysql_backup_20261013_120000.sql
  ```

---

## 5. Data Retention & Cleanup

To prevent database bloat over long periods:
1. Configure `retention.days` in `config.yml` (default: 90 days).
2. Execute `/modmail cleanup` to purge closed cases older than the retention threshold while preserving active cases and recent audit logs.
