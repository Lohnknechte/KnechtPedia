# KnechtPedia

Lernsoftware für deutsche Lehrlinge und Studierende im IT-Bereich: Software Engineering, Systemadministration, Datenbankadministration sowie Programmierung in Java, HTML/CSS/JS und SQL.

KnechtPedia läuft als eigenständige App auf **Desktop** (Windows, macOS, Linux), **Android** und **iOS**. Alle Daten bleiben lokal auf dem Gerät: kein Server, kein Docker, keine Cloud, kein Login.

> **Status:** In Entwicklung. Die Infrastruktur (Profile, Datenbank, Backup/Restore) wird zuerst umgesetzt, die Fachdomäne (Lerninhalte) folgt danach. Details stehen in der [Anforderungsspezifikation](Documentation/SRS.md).

## Funktionen

- **Lokale Profile:** Mehrere Nutzer pro Gerät, getrennt voneinander und ohne Passwort oder Konto.
- **Lokale Datenhaltung:** SQLite über SQLDelight, mit automatischen Schema-Migrationen.
- **Backup & Restore:** Export und Import einzelner Profile als ZIP, inklusive Integritätsprüfung.
- **Robust:** Abgeschlossene Schreibvorgänge überstehen einen harten Programmabbruch; eine defekte Profilliste wird automatisch wiederhergestellt.
- **Datensparsam:** Keine Telemetrie, keine Analyse-SDKs, keine automatischen Absturzberichte.
- **Native Oberflächen:** Compose for Desktop, Jetpack Compose und SwiftUI, auf einer gemeinsamen Kotlin-Multiplatform-Basis.

## Ausführung

### Installation (Release)

| Plattform | Paket |
| --- | --- |
| Windows | `.msi` |
| macOS | `.dmg` |
| Linux | `.deb` / `.rpm` |
| Android | `.apk` / `.aab` |
| iOS | `.ipa` |

Für den Desktop wird weder Java noch Docker benötigt, die Laufzeit ist im Installer enthalten.

### Speicherort der Daten

Standardmäßig liegen die Daten im plattformspezifischen `DATA_ROOT`:

| Plattform | Pfad |
| --- | --- |
| Windows | `%LOCALAPPDATA%\KnechtPedia` |
| macOS | `~/Library/Application Support/KnechtPedia` |
| Linux | `${XDG_DATA_HOME:-~/.local/share}/KnechtPedia` |
| Android | `context.filesDir` |
| iOS | `NSApplicationSupportDirectory/KnechtPedia` |

Jedes Profil liegt in `<DATA_ROOT>/profiles/<slug>/`. Das Löschen dieses Ordners entfernt die gespeicherten Daten des Profils.

### Desktop-Optionen

| Option | Wirkung |
| --- | --- |
| `KNECHTPEDIA_DATA_ROOT` | Umgebungsvariable, überschreibt den Datenordner |
| `--profile=<slug>` | Startet direkt mit dem angegebenen Profil |
| `KNECHTPEDIA_PROFILE=<slug>` | Umgebungsvariable mit gleicher Wirkung (die CLI-Option hat Vorrang) |

Pro Profil kann nur eine Desktop-Instanz gleichzeitig laufen. Verschiedene Profile lassen sich parallel öffnen.

## Entwicklung

### Voraussetzungen

- JDK 21 (Toolchain wird über Gradle konfiguriert)
- Git
- IntelliJ IDEA oder Android Studio (alternativ VS Code); für iOS zusätzlich Xcode
- Android SDK mit `minSdk = 26` für Android-Builds
- Für Installer: WiX Toolset (Windows), macOS 13+ mit Xcode Command Line Tools, bzw. `dpkg-deb`, `fakeroot` und `rpmbuild` (Linux)

Desktop-Installer lassen sich nicht cross-kompilieren, jedes Paket wird auf einem Host mit passendem Betriebssystem und passender Architektur gebaut.

### Projektstruktur

```text
KnechtPedia/
├── gradle/libs.versions.toml   # Version Catalog (alle Abhängigkeitsversionen)
├── settings.gradle.kts
├── gradle.properties           # app.version (X.Y.Z)
├── shared/
│   ├── core/                   # Modelle, Validierung, Slug, Result-Typen, UUIDv7, Clock
│   └── database/               # SQLDelight, Migrationen, Profile, Locks, Backup/Restore
└── app/
    ├── desktop/                # Compose for Desktop, CLI-Flags, jpackage
    ├── android/                # Jetpack Compose
    └── ios/                    # Xcode-Projekt, SwiftUI
```

Abhängigkeiten verlaufen ausschließlich in eine Richtung: `app:* → shared:database → shared:core`. Geschäfts- und Datenzugriffslogik gehört nicht in die App-Module.

### Bauen und testen

```bash
# Linux / macOS
./gradlew check

# Windows
.\gradlew.bat check
```

`check` führt JVM-Tests, Android-Unit-Tests, `koverVerify` (mindestens 60 % Zeilenabdeckung für `:shared:core` und `:shared:database`) und SQLDelight `verifyMigrations` aus.

iOS-Tests (nur macOS):

```bash
./gradlew iosSimulatorArm64Test linkDebugFrameworkIosSimulatorArm64
```

### Arbeitsweise

1. Nie direkt auf `main` arbeiten, sondern einen Topic-Branch von einem aktuellen `main` anlegen:
   ```bash
   git switch main
   git pull
   git switch -c feature/kurze-beschreibung
   ```
   Empfohlene Präfixe: `feature/`, `fix/`, `docs/`, `refactor/`, `test/`.
2. Kleine, fokussierte Commits im Imperativ (z. B. `Add slug collision handling`).
3. Änderungen per Pull Request in `main` einbringen; direkte Pushes und Force-Pushes sind nicht erlaubt.

Jede Verhaltensänderung braucht Tests (inklusive Fehlerfällen). Die vollständigen Regeln zu Architektur, Tests, Logging und der Pull-Request-Checkliste stehen in [CONTRIBUTING.md](CONTRIBUTING.md).

## Technologie

| Bereich | Technologie |
| --- | --- |
| Sprache / Basis | Kotlin Multiplatform |
| Build | Gradle (Kotlin DSL), Version Catalog |
| UI | Compose for Desktop, Jetpack Compose, SwiftUI |
| Datenbank | SQLite via SQLDelight 2.x |
| Serialisierung / I/O | kotlinx-serialization, kotlinx-datetime, okio |
| Asynchronität | kotlinx-coroutines |
| Logging | Kermit |
| Tests | kotlin.test, Turbine, JUnit 5, Kover |

## Dokumentation

- [Software-Anforderungsspezifikation (SRS)](Documentation/SRS.md): Anforderungen, Akzeptanzkriterien, Risiken und Meilensteine
- [CONTRIBUTING.md](CONTRIBUTING.md): Richtlinien für Mitwirkende
