# Contributing to KnechtPedia

Thanks for helping out. This guide covers how to set up the project, how we work with Git, our architecture conventions, and what a change needs before it can be merged.

If you use an AI coding agent, it may also utilize this file.

## Prerequisites

All contributors need:
- JDK 21 (toolchain configured via Gradle)
- Git
- IDE: IntelliJ IDEA / Android Studio (or VS Code); Xcode is required for iOS work.

Platform-specific packaging/testing tools:
- Windows (`.msi`): Windows 10/11 (x64) and WiX Toolset (matching the JDK's required version)
- macOS (`.dmg` / `.ipa`): macOS 13+ (ARM64/x64), matching JDK per target architecture, Xcode & Xcode Command Line Tools
- Linux (`.deb` / `.rpm`): Linux host per target architecture with `dpkg-deb`, `fakeroot`, and `rpmbuild`
- Android (`.apk` / `.aab`): Android SDK (`minSdk = 26`)

## Repository layout

KnechtPedia is a multi-module Gradle (Kotlin DSL) project with dependencies centralized in `gradle/libs.versions.toml`:

```text
KnechtPedia/
├── gradle/libs.versions.toml   # Version catalog (single source of dependency versions)
├── settings.gradle.kts
├── gradle.properties           # Single source of app.version (X.Y.Z)
├── shared/
│   ├── core/                   # commonMain only (models, validation, Slug, Result types, UUIDv7, Clock)
│   └── database/               # SQLDelight schemas (.sq), migrations (.sqm), drivers, profiles, locks, backup/restore
└── app/
    ├── desktop/                # JVM entry point, Compose for Desktop, CLI flags, jpackage
    ├── android/                # Application, MainActivity, Jetpack Compose
    └── ios/                    # Xcode project, SwiftUI, integration with :shared:database
```

Dependencies flow strictly in one direction: `app:* → shared:database → shared:core`.

## Getting started

1. Data root override (Desktop testing / local runs)
No server, Docker, or `.env` file is required. By default, data is stored in the OS-specific `DATA_ROOT`:
* Windows: `%LOCALAPPDATA%\KnechtPedia`
* macOS: `~/Library/Application Support/KnechtPedia`
* Linux: `${XDG_DATA_HOME:-~/.local/share}/KnechtPedia`
* Android: `context.filesDir`
* iOS: `NSApplicationSupportDirectory/KnechtPedia`


On Desktop, you can override this with `KNECHTPEDIA_DATA_ROOT` and select a profile via `--profile=<slug>` or `KNECHTPEDIA_PROFILE=<slug>` (CLI takes precedence).
2. Build & run checks
```bash
# Linux / macOS
./gradlew check

# Windows
.\gradlew.bat check
```


`check` runs JVM tests, Android unit tests, `koverVerify`, and SQLDelight `verifyMigrations`.
3. iOS tests (macOS only)
```bash
./gradlew iosSimulatorArm64Test linkDebugFrameworkIosSimulatorArm64

```

4. Packaging
* Desktop artifacts (`.msi`, `.dmg`, `.deb`, `.rpm`) are built via the Compose Desktop plugin (`jpackage`/`jlink`) and cannot be cross-compiled — build each artifact on a host matching the target OS and architecture.
* Android produces `.apk` and signable `.aab` via Gradle.
* iOS produces `.ipa` via `xcodebuild archive` / `-exportArchive` on macOS.

> Deleting `<DATA_ROOT>/profiles/<slug>/` removes that profile's saved data. Do this only when you want a clean slate.

## Workflow
Branching strategy is 

    Main <- Dev <- PR01, PR02, ...

Pull Request from Main to Dev will only occur on major releases.

1. Create a Issue and create a related Branch. Checkout from this branch and work on it.
    ```bash
    git pull
    git checkout branch
    ```
2. Make small, focused commits (e.g., `Add slug collision handling to better manage achievements`).
3. Do not mix unrelated changes in one branch.
4. Before pushing, verify your branch:
    ```bash
    git branch --show-current
    git push -u origin <topic-branch>
    ```

5. Once the issue is implemented and tested, open a pull request into `dev`. Pushes must be initiated by the human in the loop, never by agentic coders.

## Architecture & Coding Rules

* `:shared:core`: Pure Kotlin (`commonMain` only). No dependencies on `java.*` (beyond standard Kotlin mapping), Android SDK, iOS/UIKit, Compose, SQLDelight, or `okio`. Only Kotlin stdlib, `kotlinx-datetime`, and `kotlinx-serialization` are allowed.
* `:shared:database`: SQLDelight 2.x schemas (`.sq`), numbered migrations (`.sqm`) with checked-in snapshots (`databases/<n>.db`), `DatabaseOpener`, repositories, atomic `profiles.json` registry writes, OS file locks, and ZIP backup/restore.
* `:app:*`: Native UI only (Compose for Desktop, Jetpack Compose, SwiftUI), state holders, navigation, adaptive layouts (`< 600 dp` compact / `≥ 600 dp` expanded), theming, German string resources, OS dialogs, and Desktop CLI parsing. No business or data-access logic belongs here.
* Unidirectional Data Flow (UDF): UI and repositories observe the active session via `StateFlow<ActiveProfileSession?>` using `flatMapLatest`.
* Error handling: Return typed `sealed interface` results (`ValidationFailed`, `DatabaseError`, `CorruptBackup`, `SchemaTooNew`, `MigrationFailed`, `ProfileLocked`, `InsufficientStorage`) instead of throwing exceptions for control flow. Always rethrow `CancellationException`.
* SQL & timestamps: Always use parameterized SQLDelight queries (no string concatenation). Store `created_at`/`updated_at` as UTC Unix milliseconds (`INTEGER NOT NULL`) using the injected `Clock`; use ISO-8601 UTC only in JSON files (`profiles.json`, `profile.json`, `manifest.json`).
* Concurrency: Run all SQLite and file I/O on `Dispatchers.IO`, with writes serialized on a dedicated writer dispatcher (e.g., `limitedParallelism(1)`).
* Version management: Keep all dependency versions in `gradle/libs.versions.toml` and the app version solely in `gradle.properties` (`app.version = X.Y.Z`).

## Tests and coverage

* Every behavior change must include tests, including error cases.
* Coverage: `koverVerify` enforces at least 60% line coverage across `:shared:core` and `:shared:database` (measured on the JVM target). Do not lower thresholds or exclude production code to make a build pass.
* Test layers:
* `commonTest`: Validation, slug normalization (FR-2.5), pure logic.
* `jvmTest`: CRUD with active foreign keys, Turbine state-holder tests against a real JDBC DB, backup/restore integrity, atomic registry/corruption recovery, crash consistency during delete/import.
* SQLDelight: `verifyMigrations` from v1 to the latest schema version.
* Platform driver tests (Android Emulator API 26+ & current; iOS Simulator): Verify `PRAGMA` readbacks (`foreign_keys=1`, `journal_mode=wal`, `synchronous=1`, `busy_timeout`), `sqlite_version() >= 3.27`, and `VACUUM INTO`/fallback.
* CI matrix: Both Linux/Windows (`./gradlew check`) and macOS (`iosSimulatorArm64Test` + `linkDebugFrameworkIosSimulatorArm64`) must pass for releases.

## Configuration, secrets & logging

* No secrets in Git: Android keystores, signing passwords, Apple certificates, and local properties must never be committed; use CI secrets or untracked local properties. Update `.gitignore` immediately when adding secrets anywhere.
* Privacy-conscious logging: Use Kermit. Release logs must never contain user input, domain data, `displayName`, `slug` (log profile `id` instead), or absolute paths (log paths relative to `DATA_ROOT`). No telemetry, analytics SDKs, or automatic crash reporting.

## Pull request checklist

Write [ ] for unrelated/unknown/unfullfilled or [X] for fulfilled tasks.

* [ ] Branch is a topic branch, not `main`
* [ ] Change is small and focused
* [ ] Architecture boundaries respected (`app:* → shared:database → shared:core`)
* [ ] Tests added or updated (including error cases)
* [ ] `./gradlew check` passes locally (and macOS iOS tests pass in CI)
* [ ] Kover coverage is at least 60% for `:shared:core` and `:shared:database`
* [ ] Schema changes include numbered `.sqm` migrations and `databases/<n>.db` snapshots
* [ ] No secrets, keystores, or unrelated files included
* [ ] Docs updated if behavior, requirements, or setup changed

## Questions

Open an issue or ask in the pull request.
