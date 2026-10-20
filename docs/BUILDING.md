# ModMail — Building from Source

**Author & Credits:** LivingYuji  
**Build System:** Gradle 8.8 (Wrapper included)  
**JDK Requirement:** OpenJDK 21 LTS

---

## 1. System Requirements

- **Java Development Kit (JDK):** Version 21 (Adoptium Temurin, Amazon Corretto, Oracle JDK 21).
- **RAM:** Minimum 2 GB allocated to Gradle.
- **Git:** Standard git client.

Verify your installed Java version:
```bash
java -version
javac -version
```

---

## 2. Compiling the Plugin

### Windows (PowerShell / Command Prompt)
```powershell
# Clean and run all tests
.\gradlew.bat clean test

# Build release JAR
.\gradlew.bat build
```

### Linux / macOS
```bash
# Make gradlew executable
chmod +x ./gradlew

# Clean and run all tests
./gradlew clean test

# Build release JAR
./gradlew build
```

---

## 3. Build Artifacts

Upon a successful build:
- The compiled plugin JAR will be located at:
  `build/libs/ModMail-1.0.0.jar`
- Test execution reports will be located at:
  `build/reports/tests/test/index.html`

To assemble distribution archives:
```powershell
# Copy build output to dist/
Copy-Item build\libs\ModMail-1.0.0.jar dist\
```
