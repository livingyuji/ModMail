# Contributing to ModMail

Thank you for your interest in contributing to **ModMail**!
ModMail is developed and credited to **LivingYuji**.

---

## 1. Code of Conduct

When interacting with issues, discussions, or pull requests, please maintain a polite, respectful, and constructive environment.

---

## 2. Development Guidelines

1. **Target Environment**:
   - Java 21 LTS
   - Paper API 1.21.1+
   - Gradle 8.8+
2. **Coding Standards**:
   - Maintain clear separation of concerns (commands, GUI, services, storage, models, config, discord, util).
   - Never use NMS (net.minecraft.server) internals unless absolutely necessary; always prefer stable Paper/Bukkit APIs.
   - All database queries must use prepared statements.
   - All Discord interactions must remain outgoing-only webhooks. **Do not introduce Discord bots, bot tokens, or Gateway libraries.**
3. **Security Invariants**:
   - Confidential staff reports MUST remain strictly server-authoritative OP only (`player.isOp()`). Custom permissions must never bypass operator status.
   - Webhook tokens and URLs must never be printed to console logs or exception messages.

---

## 3. Pull Request Process

1. Fork the repository and create your feature branch from `main`.
2. Ensure all unit and integration tests pass:
   ```powershell
   .\gradlew.bat clean test
   ```
3. Commit your changes with descriptive messages crediting LivingYuji where appropriate.
4. Open a Pull Request with a clear summary of your changes.
