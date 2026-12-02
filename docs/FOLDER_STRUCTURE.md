# DEVTOOLS — Java, Maven, JavaFX and SQLite

## 1. Prerequisites

For development:
- JDK 17 or newer.
- Maven 3.9+ recommended.
- IntelliJ IDEA or another Java IDE.
- Windows for building the Windows `.exe`.

Verify:
```powershell
java -version
javac -version
mvn -version
```

Ensure `JAVA_HOME` points to the intended JDK.

## 2. Maven project

Use Maven and keep dependencies in `pom.xml`.

Expected dependencies:
- JavaFX Controls.
- JavaFX FXML if FXML is used.
- Xerial SQLite JDBC.
- JUnit Jupiter for tests.
- Logging API and one logging implementation.

Use compatible pinned versions. JavaFX 21 is suitable for JDK 17. Avoid mixing JavaFX major versions.

## 3. Typical commands

Compile:
```powershell
mvn clean compile
```

Run tests:
```powershell
mvn test
```

Package:
```powershell
mvn clean package
```

Run the JavaFX application using the configured JavaFX Maven plugin or documented Java command. The exact command must match the actual `pom.xml`; do not publish a guessed command as verified.

## 4. Configuration

Provide:
- `README.md`
- `.gitignore`
- `.env.example` only if environment variables are genuinely used.
- `application.properties` or a small Java configuration class for non-secret defaults.

SQLite database path should be configurable for tests and development. Do not commit a real database containing guest data.

## 5. Logging

Log:
- startup and shutdown;
- migration completion;
- booking created/cancelled events with reservation ID where appropriate;
- unexpected failures and diagnostic details.

Do not log passwords, unnecessary guest contact information or full database contents.

## 6. Git hygiene

Ignore:
- `target/`
- IDE-specific generated files where appropriate.
- local database files (`*.db`, `*.sqlite`, `*.sqlite3`) and WAL/SHM files.
- logs.
- packaged build output if not intentionally versioned.

Do commit:
- source code;
- migrations;
- tests;
- Maven configuration;
- documentation;
- safe sample configuration.

## 7. Agent verification

Run the commands that are available in the environment. State which checks actually passed. If JavaFX cannot launch in a headless environment, explain that limitation and still run compilation and non-UI tests.
