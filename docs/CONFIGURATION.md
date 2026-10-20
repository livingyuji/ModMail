# ModMail — Configuration Reference (`config.yml`)

**Author & Credits:** LivingYuji  
**File Location:** `plugins/ModMail/config.yml`

---

## 1. Complete Configuration Structure

```yaml
# General Plugin Settings
general:
  debug: false
  prefix: "&8[&bModMail&8]&r "

# Storage Configuration
storage:
  type: "SQLITE" # Options: SQLITE, MYSQL, MARIADB
  mysql:
    host: "127.0.0.1"
    port: 3306
    database: "modmail"
    username: "modmail_user"
    password: ""
    max-pool-size: 10
    connection-timeout-ms: 5000
    table-prefix: "mm_"

# Player Support Ticket System
tickets:
  max-open-per-player: 2
  cooldown-seconds: 30
  min-message-length: 5
  max-message-length: 2000
  default-priority: "MEDIUM"

# Player Report System
reports:
  cooldown-seconds: 60
  allow-self-report: false

# Interactive Chat Input Sessions
input:
  timeout-seconds: 60

# Data Retention and Automated Maintenance
retention:
  days: 90

# Database Backups
backups:
  enabled: true
  directory: "backups"

# Staff Report Security Configuration
staff-reports:
  log-op-access: true
  require-operator-confirmation: true

# Outgoing-Only Discord Webhook Integration
discord:
  enabled: false
  timeout-seconds: 5
  retry-attempts: 3
  queue-capacity: 1000
  max-messages-per-minute: 30
  disable-mentions: true
  webhooks:
    tickets: ""
    player-reports: ""
    staff-reports: ""
    actions: ""
    system-logs: ""
```

---

## 2. Setting Descriptions & Data Types

| Key | Type | Default | Description |
|---|---|---|---|
| `general.debug` | Boolean | `false` | Enables verbose diagnostic logging in console. |
| `general.prefix` | String | `&8[&bModMail&8]&r ` | In-game chat message prefix supporting `&` color codes. |
| `storage.type` | String | `SQLITE` | Storage engine backend (`SQLITE` or `MYSQL`). |
| `storage.mysql.host` | String | `127.0.0.1` | MySQL/MariaDB database host address. |
| `storage.mysql.port` | Integer | `3306` | MySQL/MariaDB database listening port. |
| `storage.mysql.database`| String | `modmail` | Database schema name. |
| `storage.mysql.username`| String | `modmail_user` | Database user account name. |
| `storage.mysql.password`| String | `""` | Database password. |
| `storage.mysql.max-pool-size` | Integer | `10` | Maximum concurrent database connections in HikariCP pool. |
| `storage.mysql.table-prefix` | String | `mm_` | Prefix prepended to all database tables. |
| `tickets.max-open-per-player` | Integer | `2` | Maximum concurrent active tickets per player. |
| `tickets.cooldown-seconds` | Integer | `30` | Seconds a player must wait between creating tickets. |
| `tickets.min-message-length` | Integer | `5` | Minimum character length for ticket messages. |
| `tickets.max-message-length` | Integer | `2000` | Maximum character length for ticket messages. |
| `reports.cooldown-seconds` | Integer | `60` | Seconds a player must wait between filing reports. |
| `reports.allow-self-report`| Boolean | `false` | When false, players cannot file reports against themselves. |
| `input.timeout-seconds` | Integer | `60` | Time before interactive chat input session expires. |
| `retention.days` | Integer | `90` | Closed cases older than this value are purged by `/modmail cleanup`. |
| `backups.enabled` | Boolean | `true` | Enables database backup generation. |
| `discord.enabled` | Boolean | `false` | Master toggle for outgoing Discord webhook delivery. |
| `discord.timeout-seconds` | Integer | `5` | HTTP request timeout for outgoing webhook calls. |
| `discord.retry-attempts` | Integer | `3` | Maximum retry attempts with exponential backoff on HTTP failure. |
| `discord.queue-capacity` | Integer | `1000` | Bounded memory capacity for the webhook request queue. |
| `discord.max-messages-per-minute` | Integer | `30` | Outgoing webhook rate limit to prevent Discord 429 errors. |
| `discord.disable-mentions`| Boolean | `true` | Suppresses `@everyone` and `@here` pings in webhook payloads. |
