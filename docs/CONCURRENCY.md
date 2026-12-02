# BUILD AND PACKAGE — Windows Desktop EXE

## 1. Goal

Produce a Windows desktop application that staff can launch from a shortcut or Start Menu. Use `jpackage` from the JDK. The app remains a JavaFX desktop application; it is not a web app.

## 2. Packaging prerequisites

- Build on Windows to produce a Windows installer.
- Install JDK 17+ with `jpackage`.
- Ensure JavaFX runtime modules and native libraries are included correctly.
- Ensure SQLite JDBC native components are packaged correctly.
- Test on a clean Windows machine or VM that does not have the development JDK installed.

## 3. Packaging approaches

Choose and document one:
- `jpackage --type exe` to create an EXE installer (requires the appropriate Windows installer tooling, commonly WiX depending on JDK packaging requirements).
- `jpackage --type app-image` to create an application image folder containing the launcher executable and runtime.

Do not confuse an application image's launcher `.exe` with a standalone installer `.exe`.

## 4. Maven packaging

Create a reproducible build:
1. Run tests.
2. Build the application artifact.
3. Assemble runtime dependencies or a modular runtime image.
4. Include JavaFX modules and required native libraries.
5. Run `jpackage`.
6. Verify the resulting launcher starts and can create/open its SQLite database.

The exact Maven plugin and packaging command must match the final project. Do not invent a command and claim it works without testing it.

## 5. Database location

The SQLite database must be outside the installation directory, for example:
`%LOCALAPPDATA%\HotelBookingApp\hotel-booking.db`

Uninstalling/updating the application should not silently delete the user's database. Document backup and restore.

## 6. Versioning and metadata

Set:
- application name: `HotelBookingApp`
- vendor: a neutral project/vendor value supplied by the owner
- version: `1.0.0` for first release
- launcher icon if provided
- application description

Do not invent a company identity or copyrighted icon.

## 7. Release checklist

- [ ] `mvn clean test` passes.
- [ ] Package build succeeds.
- [ ] EXE/app-image launches on Windows.
- [ ] SQLite database is created in the documented user data directory.
- [ ] Data remains after restart.
- [ ] Booking and cancellation work in packaged build.
- [ ] No console window appears unless intentionally configured.
- [ ] Installer upgrade does not erase database.
- [ ] App can be uninstalled without deleting user data unexpectedly.
- [ ] Build steps are documented.

## 8. Honesty requirement

If the current agent environment is not Windows, it may prepare the packaging configuration but must not claim that a Windows installer has been generated or tested. Provide the exact Windows command for the user to run after verifying the build configuration.
