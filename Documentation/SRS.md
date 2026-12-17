# Software-Anforderungsspezifikation (SRS): KnechtPedia

Standalone-App für Desktop, Android und iOS · Version 1.0 · Sprache: Deutsch

----

- [Software-Anforderungsspezifikation (SRS): KnechtPedia](#software-anforderungsspezifikation-srs-knechtpedia)
  - [1. Einleitung](#1-einleitung)
    - [Zweck](#zweck)
    - [Umfang](#umfang)
    - [Nicht-Ziele](#nicht-ziele)
    - [Konventionen](#konventionen)
  - [2. Architektur \& Technologie-Stack](#2-architektur--technologie-stack)
    - [Architekturmodell](#architekturmodell)
    - [Technologie-Stack](#technologie-stack)
    - [Betriebsumgebungen \& Build-Hosts](#betriebsumgebungen--build-hosts)
  - [3. Funktionale Anforderungen](#3-funktionale-anforderungen)
    - [3.1 Build \& Paketierung](#31-build--paketierung)
    - [3.2 Lokale Profile \& Profil-Register](#32-lokale-profile--profil-register)
    - [3.3 Persistente Datenhaltung (SQLite + SQLDelight)](#33-persistente-datenhaltung-sqlite--sqldelight)
    - [3.4 Backup \& Restore (pro Profil)](#34-backup--restore-pro-profil)
    - [3.5 Fehlerbehandlung, Prozessschutz \& Plattform-Integration](#35-fehlerbehandlung-prozessschutz--plattform-integration)
    - [3.6 Fachliche Kernfunktionen](#36-fachliche-kernfunktionen)
  - [4. Nicht-funktionale Anforderungen](#4-nicht-funktionale-anforderungen)
    - [4.1 Zuverlässigkeit \& Datenintegrität](#41-zuverlässigkeit--datenintegrität)
    - [4.2 Performance](#42-performance)
    - [4.3 Qualität \& Tests](#43-qualität--tests)
    - [4.4 Sicherheit](#44-sicherheit)
  - [5. Verifikation \& Akzeptanzkriterien](#5-verifikation--akzeptanzkriterien)
  - [6. Risiken und Umsetzungshinweise](#6-risiken-und-umsetzungshinweise)
    - [Empfohlene Meilensteine](#empfohlene-meilensteine)


## 1. Einleitung

### Zweck

Definiert die technischen, funktionalen und betrieblichen Anforderungen für den Neubau von KnechtPedia als lokale Multiplatform-Anwendung für Desktop (Windows, macOS, Linux), Android und iOS. KnechtPedia ist eine Lernsoftware für deutsche Lehrlinge und Studierende im IT-Bereich (Software Engineering, Systemadministration, Datenbankadministration, Programmierung in Java, HTML/CSS/JS, SQL).

### Umfang

- Gemeinsame Kotlin-Codebasis (Kotlin Multiplatform) für Datenmodelle, Datenbankzugriff und Zustandsverwaltung; getrennte, native Oberflächen je Plattform.
- Build: Gradle (Kotlin DSL) mit Version Catalog (`gradle/libs.versions.toml`).
- Daten: lokales SQLite via SQLDelight. Kein Server, kein Docker, keine externe Datenbank.
- Nutzertrennung: mehrere lokale Profile pro Gerät ohne Login, Passwort oder Cloud-Konto.
- Artefakte: Windows `.msi`, macOS `.dmg`, Linux `.deb`/`.rpm`, Android `.apk`/`.aab`, iOS `.ipa`.

### Nicht-Ziele

Keine Authentifizierung, Rollenrechte oder Master-Passwort · keine Cloud-Synchronisation · keine Web-Version (Wasm/JS) · keine App-seitige Verschlüsselung (es gelten die Mechanismen des Betriebssystems).

### Konventionen

- Anforderungen sind verbindlich (MUSS), außer als SOLL (empfohlen) oder KANN (optional) gekennzeichnet.
- ID-Format `FR-n.m` bzw. `NFR-n.m`; `n` entspricht dem Themenblock (3.1 → FR-1.x, 3.2 → FR-2.x, … 3.6 → FR-6.x; 4.1 → NFR-1.x usw.).
- Alle Zeitangaben sind UTC.
- Offene Punkte sind mit `E-nn` referenziert.

## 2. Architektur & Technologie-Stack

### Architekturmodell

Mehrschichtige Client-Architektur mit Unidirectional Data Flow (UDF), geteiltem Kern und nativer UI. Abhängigkeiten verlaufen ausschließlich `app:* → shared:database → shared:core`.

```text
KnechtPedia/
├── gradle/libs.versions.toml   # Abhängigkeitskatalog
├── settings.gradle.kts
├── shared/
│   ├── core/                   # commonMain only
│   └── database/               # SQLDelight + Persistenz-/Dateisystemlogik
└── app/
    ├── desktop/                # JVM-Einstieg, Compose Desktop, CLI-Flags, jpackage
    ├── android/                # Application, MainActivity, Jetpack Compose
    └── ios/                    # Xcode-Projekt, SwiftUI, Anbindung an :shared:database
```

| Modul | Verantwortung |
| --- | --- |
| `:shared:core` | Datenmodelle, Validierung, Slug-Normalisierung (FR-2.5), Fehler-/Ergebnis-Typen (FR-5.2), UUIDv7, `Clock`-Abstraktion. Abhängigkeiten nur: Kotlin-Stdlib, `kotlinx-datetime`, `kotlinx-serialization` (FR-5.1). |
| `:shared:database` | SQLDelight-Schemata (`.sq`), Migrationen (`.sqm`), Treiber-Factories, `DatabaseOpener` (FR-3.4), Repositories, Profil-Register inkl. atomarem Schreiben, Profil-/Register-Locks, Backup/Restore inkl. ZIP. |
| `:app:*` | Native UI je Plattform, State-Holder, Navigation, adaptive Layouts, Theme, String-Ressourcen, App-Start, Lebenszyklus, OS-Dialoge, CLI-Parsing (Desktop). Keine Geschäfts- oder Datenzugriffslogik. |

### Technologie-Stack

| Bereich | Technologie / Begründung |
| --- | --- |
| Build | Gradle (Kotlin DSL), `libs.versions.toml`, JDK-21-Toolchain; alle Versionen im Katalog fixiert. |
| Geteilte Logik | Kotlin Multiplatform in `:shared:*`. |
| UI (nicht geteilt) | Compose for Desktop, Jetpack Compose, SwiftUI. |
| Persistenz | SQLDelight 2.x (`JdbcSqliteDriver`, `AndroidSqliteDriver`, `NativeSqliteDriver`); Flow-Anbindung, `.sqm`-Migrationen; Mindest-SQLite siehe FR-3.6. |
| Serialisierung & I/O | `kotlinx-serialization-json`, `okio` (`FileSystem`, atomares Verschieben, `FileHandle.flush()`, SHA-256; `kotlinx-io` bietet kein Hashing). Projektweite Entscheidung (E-10). |
| ZIP | `expect`/`actual` oder KMP-Bibliothek (weder `okio` noch `kotlinx-io` schreiben ZIP in `commonMain`); Spike in M0 (E-06). |
| Zeit & IDs | `kotlinx-datetime`; UUIDv7 über `kotlin.uuid.Uuid.generateV7()` nur, falls in der gewählten Kotlin-Version vorhanden (Opt-in, zu verifizieren), sonst eigene RFC-9562-Implementierung in `:shared:core` mit injizierbarer `Clock`/`Random` (E-12). |
| Asynchronität | `kotlinx-coroutines`; DB und Dateizugriffe auf `Dispatchers.IO` bzw. dediziertem Writer-Dispatcher. |
| State/Navigation/DI/Logging | Plattformeigene Navigation und State-Holder (`ViewModel`/ObservableObject), manuelle Konstruktor-Injektion (`AppGraph`), Kermit (E-10). |
| Tests | `kotlin.test`, Turbine, JUnit 5 (nur JVM), Kover (siehe NFR-3.x). |
| Desktop-Bundling | Compose Desktop Plugin (`jpackage`/`jlink`), inkl. minimaler JVM-Runtime. |

### Betriebsumgebungen & Build-Hosts

- Desktop: Windows 10/11 (x64), macOS 13+ (x64/ARM64), Linux (glibc, z. B. Ubuntu 22.04+, Fedora; x64/ARM64).
- Mobil: Android 8.0+ (`minSdk = 26`), iOS 16+.

`jpackage` kann nicht cross-kompilieren; jedes Desktop-Artefakt MUSS auf einem Host des Ziel-OS und der Zielarchitektur gebaut werden. Die CI MUSS daher mindestens Linux, Windows und macOS abdecken (NFR-3.1).

| Artefakt | Build-Host / Werkzeuge |
| --- | --- |
| Windows `.msi` | Windows x64, WiX Toolset (in der vom JDK geforderten Version) |
| macOS `.dmg` | macOS, je Zielarchitektur ein passendes JDK (ARM64, x64), Xcode Command Line Tools |
| Linux `.deb`/`.rpm` | Linux-Host je Architektur; `dpkg-deb`, `fakeroot`, `rpmbuild` |
| Android `.apk`/`.aab` | Beliebiger Host mit JDK und Android SDK |
| iOS `.ipa` | macOS mit aktuellem Xcode |

## 3. Funktionale Anforderungen

### 3.1 Build & Paketierung

- FR-1.1: Gradle-Tasks bauen die Artefakte für `:app:desktop`, `:app:android` und `:app:ios` aus derselben Codebasis.
- FR-1.2: Desktop-Builds nutzen `jpackage` mit per `jlink` reduzierter JVM-Runtime.
  - Windows: `.msi` (Pflicht), `.exe` (KANN) · macOS: `.dmg` (Pflicht), `.pkg` (KANN) · Linux: `.deb` und `.rpm` (Pflicht), App-Image (KANN).
  - Die Runtime MUSS alle benötigten JDK-Module enthalten (mindestens `java.sql`; weitere per Test ermitteln; AC-2 prüft auf sauberem System).
  - `packageVersion` folgt den jpackage-Regeln (`MAJOR.MINOR.PATCH`, unter macOS `MAJOR ≥ 1`). Unter Windows MUSS eine feste `upgradeUuid` gesetzt sein, damit Updates die Vorversion ersetzen.
- FR-1.3: Android erzeugt `.apk` (Direktinstallation/Tests) und signierbares `.aab` (Play Store). Keystores/Passwörter nicht im Repository (CI-Secrets/lokale Properties).
- FR-1.4: iOS erzeugt über `xcodebuild archive`/`-exportArchive` eine `.ipa`. Für Geräte-/Store-Distribution ist ein Apple-Developer-Konto nötig (E-03). Privacy-Manifest (`PrivacyInfo.xcprivacy`), falls vom Review gefordert.
- FR-1.5 (Versionierung): Einzige Versionsquelle ist `gradle.properties` (`app.version = X.Y.Z`). Abgeleitet werden jpackage-`packageVersion`, Android `versionName` und streng monotoner `versionCode`, iOS `CFBundleShortVersionString` und `CFBundleVersion`.
- FR-1.6 (Signierung): macOS-Releases mit Developer-ID signiert und notarisiert. Windows-Code-Signing optional (E-04); unsignierte Installer lösen OS-Warnungen aus und sind in der Release-Doku zu erwähnen.
- FR-1.7 (Kennungen): `applicationId` (Android), Bundle-ID (iOS/macOS), Hersteller- und Produktname sind \[OFFEN, E-03\] und zentral im Build konfiguriert.

### 3.2 Lokale Profile & Profil-Register

- FR-2.1 (Struktur): Metadaten je Profil:
  - `id`: UUIDv7, unveränderlich
  - `displayName`: nach `trim()` 1–64 Unicode-Codepoints, keine Steuerzeichen, Duplikate erlaubt
  - `slug`: eindeutiger, normalisierter Ordnername (`^[a-z0-9][a-z0-9_-]{0,47}$`), unveränderlich
  - `createdAt`, `lastUsedAt`: ISO-8601-UTC (`lastUsedAt` wird beim Öffnen aktualisiert)
- FR-2.2 (Register): Alle Profile liegen in `<DATA_ROOT>/profiles.json`, Format `{ "schemaVersion": 1, "profiles": [ … ] }`. Unbekannte Felder werden ignoriert; eine höhere `schemaVersion` als bekannt führt zu einer Fehlermeldung ohne Überschreiben.
  - Atomares Schreiben: nach `profiles.json.tmp` schreiben, Flush/`fsync` (okio `FileHandle.flush()`), atomar ersetzen (JVM: `ATOMIC_MOVE` + `REPLACE_EXISTING`; Native: `FileSystem.atomicMove`); wo möglich zusätzlich Verzeichnis synchronisieren.
  - Vor dem Ersetzen bleibt die letzte gültige Version als `profiles.json.bak`.
  - Jede Änderung ist ein Read-Modify-Write unter dem Register-Lock (FR-5.3).
- FR-2.3 (Start-Reihenfolge): Das aktive Profil wird so bestimmt:
  1. Nur Desktop: CLI-Flag `--profile=<slug>`, sonst Umgebungsvariable `KNECHTPEDIA_PROFILE=<slug>` (CLI hat Vorrang). Existiert das Profil nicht: Exit-Code `2`, Meldung auf `stderr` und als native Dialogbox (GUI-Apps unter Windows haben keine Konsole).
  2. Kein Profil vorhanden (Erststart): Profil `Default` (`slug = "default"`) anlegen und öffnen.
  3. Genau ein Profil: direkt öffnen.
  4. Mehrere Profile: Profilauswahl mit vorgewähltem zuletzt genutztem Profil; in anderen Desktop-Instanzen geöffnete Profile (FR-5.3) sind als belegt markiert.
  - Fehlt der Ordner eines Registereintrags: Reparaturoption (Eintrag entfernen). Fehlt nur `knechtpedia.db`: neue leere Datenbank anlegen, Vorfall loggen.
- FR-2.4 (Verwaltung): Im Profil-Menü können Nutzer:
  - Profile anlegen (`slug` nach FR-2.5, bei Kollision automatisch eindeutig; Duplikate werden nicht abgewiesen).
  - `displayName` umbenennen (`slug` und Ordner bleiben; `profile.json` und Register werden aktualisiert).
  - Im Betrieb das Profil wechseln (Ablauf nach FR-3.5).
  - Profile löschen. Voraussetzungen: explizite Bestätigung unter Nennung des Anzeigenamens; Profil nicht aktiv; in keiner anderen Instanz geöffnet (Profil-Lock erwerbbar). Crash-sicherer Ablauf: (1) Profil-Lock erwerben, (2) Ordner umbenennen zu `<DATA_ROOT>/profiles/.deleted-<id>`, (3) Registereintrag atomar entfernen, (4) Tombstone-Ordner rekursiv löschen.
  - Beim Start werden übrige `.deleted-*`-Ordner gelöscht; ein Registereintrag ohne Ordner, aber mit zugehörigem `.deleted-<id>`, wird entfernt.
  - Das letzte Profil darf gelöscht werden; danach greift FR-2.3 Schritt 2.
- FR-2.5 (Slug-Normalisierung): Deterministisch, in dieser Reihenfolge:
  1. `trim()`
  2. Kleinschreibung (locale-unabhängig)
  3. `ä→ae`, `ö→oe`, `ü→ue`, `ß→ss`
  4. Whitespace-Folgen → ein `-`
  5. Zeichen außerhalb `[a-z0-9_-]` entfernen (damit entfallen `/`, `\`, `.`, `..`)
  6. Mehrfach-`-` zusammenfassen; führende/nachfolgende `-`/`_` entfernen
  7. Auf 48 Zeichen kürzen, danach Schritt 6 (Ränder) wiederholen
  8. Leer oder reservierter Windows-Gerätename (`con`, `prn`, `aux`, `nul`, `com1`–`com9`, `lpt1`–`lpt9`) → `profile`
  9. Kollision (im Register oder als Ordner): `-2`, `-3`, … anhängen (Basis so kürzen, dass Gesamtlänge ≤ 48)

  Das Ergebnis erfüllt immer den Regex aus FR-2.1.

  | Eingabe | Ergebnis (ohne Kollision) |
  | :-- | :-- |
  | `Übung #1` | `uebung-1` |
  | `../../etc/passwd` | `etcpasswd` |
  | `A/B\C` | `abc` |
  | `   ` | `profile` |
  | `  Straße__Ä  ` | `strasse__ae` |
  | `CON` | `profile` |
- FR-2.6 (Profil-Metadaten): Jeder Profil-Ordner enthält `profile.json` (`id`, `displayName`, `createdAt`), atomar geschrieben wie `profiles.json`; Grundlage der Rekonstruktion (NFR-1.3).

### 3.3 Persistente Datenhaltung (SQLite + SQLDelight)

- FR-3.1 (Speicherorte): `<DATA_ROOT>/profiles/<slug>/knechtpedia.db` mit `DATA_ROOT`:
  - Windows: `%LOCALAPPDATA%\KnechtPedia` (bewusst nicht Roaming)
  - macOS: `~/Library/Application Support/KnechtPedia`
  - Linux: `${XDG_DATA_HOME:-~/.local/share}/KnechtPedia`
  - Android: `context.filesDir`
  - iOS: `NSApplicationSupportDirectory/KnechtPedia`
  - Desktop: `KNECHTPEDIA_DATA_ROOT` überschreibt `DATA_ROOT` (Tests, portable Nutzung).
  - Linux/macOS: `DATA_ROOT` mit Rechten `0700`.
  - OS-Backup: iOS-Daten werden nicht vom Backup ausgeschlossen; Android `allowBackup=false` in v1, Sicherung über FR-4.x (E-07).
- FR-3.2 (SQLite-Konfiguration): Effektiv je Verbindung `foreign_keys = ON`, `journal_mode = WAL`, `synchronous = NORMAL`, `busy_timeout = 5000` ms (ist der Wert nicht setzbar, genügt der dokumentierte Plattform-Default, sofern ein Test ihn belegt). Mechanismus plattformspezifisch (JDBC: Connection-Properties; Android: `onConfigure`/`enableWriteAheadLogging`; iOS: `DatabaseConfiguration`); verbindlich ist der per `PRAGMA` zurückgelesene Wert im automatisierten Test (AC-13). PRAGMAs mit Ergebniszeile über die Query-API des Treibers, nicht über `execute`.
- FR-3.3 (Schlüssel & Zeitstempel): Hauptentitäten haben UUIDv7 (Kleinbuchstaben, 36 Zeichen) als `TEXT`-Primärschlüssel sowie `created_at` und `updated_at` als `INTEGER NOT NULL` (Unix-Millisekunden, UTC), im Repository mit der injizierten `Clock` gesetzt (keine Trigger). ISO-8601 nur in JSON-Dateien (Register, Manifest, `profile.json`).
- FR-3.4 (Migrationen & Pre-Migration-Backup): Schemaänderungen nur über nummerierte `.sqm`-Dateien, je Version ein eingecheckter Snapshot (`databases/<n>.db`). Migration nicht implizit durch den Treiber, sondern explizit im `DatabaseOpener`:
  1. Profil-Lock erwerben (FR-5.3).
  2. `PRAGMA user_version` lesen, ohne zu migrieren (Kopfbytes 60–63 oder Verbindung ohne Schema-Callback).
  3. Datei-Version > App-Version: Öffnen verweigern (`SchemaTooNew`), nichts verändern.
  4. Datei-Version < App-Version: freien Speicher prüfen (≥ 2× DB-Größe, sonst Abbruch mit Meldung) und konsistentes Backup `knechtpedia.db.bak.<old_version>` anlegen (`wal_checkpoint(TRUNCATE)` + Schließen vor dem Kopieren, oder `VACUUM INTO`; bloßes Kopieren einer offenen DB samt `-wal` ist unzulässig).
  5. Migrationsschritte in einer Transaktion.
  6. Startprüfung: `PRAGMA quick_check` = `ok`, `user_version` = aktuelle Version.
  7. Schlägt 5 oder 6 fehl: DB schließen, Backup zurückspielen, `MigrationFailed` anzeigen. Nur dieses Profil ist betroffen.
  8. Pro Profil bleibt nur das jüngste `.bak.<n>`; ältere werden nach erfolgreicher Migration und Startprüfung entfernt.
- FR-3.5 (Verbindungs-Lebenszyklus): Die aktive Session ist ein `StateFlow<ActiveProfileSession?>`; UI/Repositories beziehen Flows ausschließlich per `flatMapLatest` darauf. Bei Profilwechsel oder Beenden zwingend:
  1. `ActiveProfileSession` auf `null` setzen (UI beendet DB-Abos).
  2. Session-`CoroutineScope` abbrechen und `join()`.
  3. Ausstehende Schreibvorgänge abwarten (Timeout 5 s).
  4. `PRAGMA wal_checkpoint(TRUNCATE)` (Best-Effort; Fehlschlag wegen Lock ist kein Fehler).
  5. `driver.close()`.
  6. Profil-Lock freigeben.
  7. Erst danach das neue Profil öffnen.
  - Auf Android/iOS darf die Korrektheit nie von Shutdown-Hooks abhängen; die WAL-Wiederherstellung sichert die Konsistenz.
- FR-3.6 (SQLite-Mindestversion): Zur Laufzeit MUSS SQLite ≥ 3.27 verfügbar sein (`VACUUM INTO`). Die System-SQLite von Android erfüllt das nach heutigem Kenntnisstand erst ab API 30; daher bündelt die Android-App eine eigene SQLite (E-05; Alternative `minSdk = 30`). Prüfung von `sqlite_version()` beim Start mit kontrolliertem Fehler statt Absturz. Fallback für FR-4.1 ohne `VACUUM INTO` zulässig (Checkpoint + Schließen + Kopie).

### 3.4 Backup & Restore (pro Profil)

- FR-4.1 (Export): Das aktive Profil wird als ZIP `knechtpedia-<slug>-<YYYY-MM-DD>.zip` (Datum UTC) exportiert.
  - Zuerst konsistenter Snapshot (`VACUUM INTO` in temporäre Datei, alternativ FR-3.6-Fallback); eine offene `-wal` wird nie direkt kopiert.
  - Archivinhalt genau `manifest.json` und `knechtpedia.db`. Manifest: `formatVersion` (1), `appVersion`, `schemaVersion` (= `user_version`), `profile` (`id`, `displayName`, `slug`), `createdAt`, `dbSha256`.
  - Speicherprüfung vorab; temporäre Dateien werden in jedem Fall gelöscht.
  - Ausgabe: Desktop nativer Speichern-Dialog; Android SAF (`ACTION_CREATE_DOCUMENT`) oder Share-Intent; iOS Share-Sheet/Dokument-Export.
- FR-4.2 (Import): Ein Backup wird immer als neues Profil importiert (nie Überschreiben). Auswahl: Desktop-Dialog, Android `ACTION_OPEN_DOCUMENT`, iOS Document Picker. Ablauf:
  1. Archiv validieren: genau die zwei Einträge; jeder andere Eintrag oder Name mit Pfadanteil (`/`, `\`, `..`, absolut) → `CorruptBackup` (Zip-Slip-Schutz). Entpackte Größe begrenzt (konfigurierbar, Standard 4 GiB; Zip-Bomben).
  2. Streaming-Entpacken nach `<DATA_ROOT>/.import-<uuid>/` (nicht vollständig in den Speicher).
  3. SHA-256 gegen `dbSha256` prüfen; `PRAGMA integrity_check` muss `ok` liefern.
  4. Schema-Version: größer als App → `SchemaTooNew`; kleiner → Migration beim ersten Öffnen (FR-3.4).
  5. Neue `id` (UUIDv7), `displayName` aus Manifest, `slug` nach FR-2.5.
  6. Temp-Ordner per Rename zum Profil-Ordner, `profile.json` schreiben, danach Registereintrag atomar anlegen. Bei Fehler wird der Temp-Ordner entfernt.
- FR-4.3 (Aufräumen): Beim Start werden verwaiste `.import-*`-Ordner und temporäre Export-Dateien gelöscht.

### 3.5 Fehlerbehandlung, Prozessschutz & Plattform-Integration

- FR-5.1 (Plattformfreier Kern): `:shared:core` hat keine Abhängigkeiten zu `java.*` (außer Standard-Kotlin-Mapping), Android SDK, iOS/UIKit, Compose, SQLDelight oder `okio`.
- FR-5.2 (Typisierte Ergebnisse): Repository- und Logikmethoden liefern erwartbare Fehler (`ValidationFailed`, `DatabaseError`, `CorruptBackup`, `SchemaTooNew`, `MigrationFailed`, `ProfileLocked`, `InsufficientStorage`) als `sealed interface`-Resultate statt Exceptions als Kontrollfluss. `CancellationException` wird nie umgewandelt, sondern weitergereicht.
- FR-5.3 (Single-Instance-Schutz Desktop, pro Profil):
  - Beim Öffnen einer Session hält die App einen exklusiven OS-Lock (`FileChannel.tryLock()`) auf `<profil-ordner>/.profile.lock`; der Channel bleibt bis Sessionende offen. Die Existenz der Datei ist unerheblich (keine PID-Prüfung), damit verwaiste Dateien nach Absturz nicht blockieren.
  - `OverlappingFileLockException` (gleiche JVM) gilt als belegter Lock.
  - Bei belegtem Lock: Meldung „Profil bereits geöffnet“ und Auswahl eines anderen Profils. Fokussieren des bestehenden Fensters ist KANN (erfordert IPC).
  - Zwei Instanzen auf unterschiedlichen Profilen sind erlaubt (`--profile=`).
  - Änderungen an `profiles.json` unter kurzlebigem Lock auf `<DATA_ROOT>/.registry.lock`.
  - Android/iOS: Single-Process; `MainActivity` als `singleTask`.
- FR-5.4 (Adaptive UI): Jede `:app:*`-UI unterstützt zwei Layout-Klassen nach Fensterbreite (z. B. `WindowSizeClass`), live bei Größenänderung:
  - *Kompakt* (< 600 dp, Smartphone): einspaltig, Bottom-Navigation/Tab-Bar.
  - *Erweitert* (≥ 600 dp, Desktop/Tablet): mehrspaltig (Liste + Detail), Navigation-Rail/Sidebar.
  - Desktop-Mindestfenstergröße 360 × 480 dp.
- FR-5.5 (Plattformbedienung):
  - Desktop: Fenstergröße/-position in `<DATA_ROOT>/settings.json` (Wiederherstellung nur auf vorhandenem Bildschirm); native Datei-Dialoge für Export/Import; Tastenkürzel `Strg/Cmd+N` (Neu) und `Strg/Cmd+F` (Suche), sobald FR-6.x definiert ist.
  - Android/iOS: Edge-to-Edge, System-Back-Geste/Predictive Back, natives Share-Sheet bzw. SAF/Document Picker (FR-4.x).
- FR-5.6 (Lokalisierung & Barrierefreiheit): UI-Texte in plattformeigenen String-Ressourcen, Standardsprache Deutsch (E-08). Mindestens: Content-Descriptions für alle interaktiven Elemente (TalkBack/VoiceOver), System-Schriftgrößen, Hell-/Dunkelmodus, ausreichender Kontrast.

### 3.6 Fachliche Kernfunktionen

Domäne: IT-Lerninhalte für Ausbildung und Studium (Software Engineering, Systemadministration, Datenbankadministration, Java, HTML/CSS/JS, SQL).

- FR-6.1 Entitäten: Felder, Pflichtfelder, Constraints, Beziehungen (Fremdschlüssel, Löschverhalten).
- FR-6.2 Operationen und Screens: Anlegen, Lesen, Ändern, Löschen, Navigation, Liste/Detail.
- FR-6.3 Suche: Umfang und Technik (z. B. SQLite FTS5; Verfügbarkeit je Plattform prüfen).
- FR-6.4 Medien/Anhänge: ja/nein; Speicherform (BLOB oder Dateien im Profil-Ordner; beeinflusst FR-4.x).
- FR-6.5 Datenmengen: erwartete Datensatzzahl und maximale Profilgröße (Grundlage für NFR-2.x und ZIP-Limits).

Die Infrastruktur nach 3.1–3.5 ist unabhängig davon umsetzbar (M0–M4).

## 4. Nicht-funktionale Anforderungen

### 4.1 Zuverlässigkeit & Datenintegrität

- NFR-1.1: Abgeschlossene Schreibtransaktionen bleiben nach erzwungenem App-Abbruch (`kill -9`, `taskkill /F`) und Neustart vollständig erhalten. Bei Stromausfall/OS-Absturz können wegen `synchronous = NORMAL` die zuletzt committeten Transaktionen verloren gehen; die DB bleibt konsistent (akzeptiertes Restrisiko).
- NFR-1.2: App-Update, Installer-Deinstallation (Desktop) oder Löschen von Build-/Cache-Verzeichnissen löscht keine Dateien in `DATA_ROOT`; Profildaten ändern sich nur durch definierte Migrationen (FR-3.4). Android/iOS löschen bei Deinstallation die App-Daten; die Backup-Funktion weist darauf hin.
- NFR-1.3: Bei defekter `profiles.json` stürzt die App nicht ab:
  1. Datei als `profiles.json.corrupt-<Zeitstempel>` sichern (nie still überschreiben).
  2. `profiles.json.bak` versuchen.
  3. Sonst aus `profiles/*/profile.json` und gültigen `knechtpedia.db` (`PRAGMA quick_check`) rekonstruieren; Ordner ohne `profile.json` erhalten `displayName = slug` und neue `id`; `.deleted-*` und `.import-*` werden ignoriert.
  4. Wiederherstellungshinweis an den Nutzer.
- NFR-1.4: Datenträger-voll- und I/O-Fehler führen zu typisierten Fehlern (`DatabaseError`, `InsufficientStorage`), nie zu Datenverlust oder Absturz.

### 4.2 Performance

- NFR-2.1 (Kaltstart): Release-Build, p95 über ≥ 10 Läufe auf dokumentierten Referenzgeräten (z. B. Desktop: SSD, 4 Kerne, 8 GB; Android: Mittelklasse; iOS: iPhone 12 oder neuer): Prozessstart bis erste interaktive Darstellung < 2,0 s. Läufe mit Migration ausgenommen (Risiko JVM-Startzeit: Abschnitt 6).
- NFR-2.2 (UI-Reaktivität): Alle SQLite- und Dateisystemoperationen auf `Dispatchers.IO`, Schreibzugriffe serialisiert über Writer-Dispatcher (z. B. `limitedParallelism(1)`); die UI blockiert nie.
- NFR-2.3: Export, Import und Migration zeigen Fortschritt, sind abbrechbar (ohne halbfertige Profile) und streamen Daten (konstanter Speicherbedarf).

### 4.3 Qualität & Tests

- NFR-3.1 (CI-Matrix): Linux/Windows: `./gradlew check` (JVM-Tests, Android-Unit-Tests, `koverVerify`, `verifyMigrations`). macOS: `iosSimulatorArm64Test` und `linkDebugFrameworkIosSimulatorArm64`. Beide Jobs sind für Releases verpflichtend; auf Nicht-macOS-Hosts überspringt Gradle iOS-Tasks, das ersetzt den macOS-Job nicht.
- NFR-3.2 (Abdeckung): ≥ 60 % Zeilenabdeckung (Kover) über `:shared:core` und `:shared:database`, gemessen auf dem JVM-Target; `koverVerify` ist Teil von `check`. Für `:app:*` kein Schwellwert.
- NFR-3.3 (Pflicht-Tests):
  - `commonTest`: Validierung, Slug-Normalisierung (Tabelle FR-2.5, Sonderzeichen, Path-Traversal), reine Logik.
  - `jvmTest` (JDBC, temporäres Verzeichnis/In-Memory): CRUD mit aktiven Foreign Keys; State-Holder-Übergänge mit Turbine gegen echte Test-DB; Backup/Restore-Integrität; Profil-Register (atomares Schreiben, Korruption, Rekonstruktion); Crash-Konsistenz bei Löschen und Import (Abbruch zwischen Einzelschritten).
  - SQLDelight `verifyMigrations` von v1 bis aktuell.
  - Plattform-Treiber-Tests (Android-Instrumented auf Emulator API 26 und aktuell; iOS-Simulator): PRAGMA-Rücklesung (AC-13), `sqlite_version()`, WAL, `VACUUM INTO`/Fallback.
  - Prozess-Test (NFR-1.1): Kindprozess schreibt Transaktionen und wird hart beendet; danach Konsistenz- und Vollständigkeitsprüfung.
- NFR-3.4 (Datensparsamkeit & Logging): Release-Logs enthalten keine Nutzereingaben/Fachdaten, keine `displayName`/`slug` (stattdessen Profil-`id`) und keine absoluten Pfade (nur relativ ab `DATA_ROOT`); Stacktraces werden bereinigt. Keine Telemetrie, Analyse-SDKs oder automatische Absturzberichte.

### 4.4 Sicherheit

- NFR-4.1: Alle SQL-Zugriffe nutzen parametrisierte SQLDelight-Queries, keine String-Konkatenation.
- NFR-4.2: Import-Archive gelten als nicht vertrauenswürdig (FR-4.2 Schritte 1–3).
- NFR-4.3: Dateirechte gemäß FR-3.1 (`0700` auf POSIX-Desktops; Android/iOS privater App-Speicher).

## 5. Verifikation & Akzeptanzkriterien

| ID | Kriterium | Prüfmethode | Deckt ab |
| :-- | :-- | :-- | :-- |
| AC-1 | `./gradlew check` für `:shared:*`, `:app:desktop`, `:app:android` auf Linux/Windows erfolgreich, ≥ 60 % Kover-Coverage für `:shared:core`/`:shared:database`. | CI | NFR-3.1, 3.2 |
| AC-2 | Desktop-Installer (`.msi`, `.dmg`, `.deb`, `.rpm`) installieren und starten auf sauberem System ohne Java/Docker und legen ein Profil samt DB an. | Manuell je Plattform | FR-1.2 |
| AC-3 | Daten in Profil `alice` sind nach Neustart vollständig vorhanden. | Integrations-/Smoke-Test | FR-3.x |
| AC-4 | Nach Wechsel auf `bob` sind keine Daten von `alice` sichtbar; Löschen von `alice` lässt `bob` unverändert. | Integrationstest | FR-2.4, 3.5 |
| AC-5 | Alle Eingaben der Tabelle in FR-2.5 liefern exakt die genannten Ergebnisse, erfüllen den Regex aus FR-2.1; Kollisionen erzeugen `-2`, `-3`. | Unit-Test `commonTest` | FR-2.5 |
| AC-6 | DB älterer Schemaversion wird gesichert (`.bak.<n>`) und migriert (`verifyMigrations` + Starttest); Fehlschlag stellt das Backup wieder her. Bis zur ersten echten Schemaänderung mit Test-Schemaversion geprüft. | CI-Migrationstest | FR-3.4 |
| AC-7 | Export als ZIP und Import als neues Profil liefert konsistente DB mit bestandenem `integrity_check`; Manifest und SHA-256 stimmen. | Integrationstest | FR-4.1, 4.2 |
| AC-8 | Zweite Desktop-Instanz auf demselben Profil wird blockiert, auf anderem Profil startet sie; nach hartem Beenden ist das Profil sofort wieder öffenbar. | Manuell + automatisiert | FR-5.3 |
| AC-9 | Android (`.apk`) und iOS (`.ipa`) persistieren Daten über `AndroidSqliteDriver`/`NativeSqliteDriver` über Neustarts. | Geräte-/Emulator-Test | FR-3.x |
| AC-10 | macOS-CI-Job (`iosSimulatorArm64Test`, Framework-Link) ist grün. | CI | NFR-3.1 |
| AC-11 | Nach `kill -9` während Schreibvorgängen enthält die DB alle abgeschlossenen Transaktionen und besteht `quick_check`. | Prozess-Test | NFR-1.1 |
| AC-12 | Bei gelöschter, leerer, abgeschnittener oder ungültiger `profiles.json` startet die App, sichert als `.corrupt-*` und stellt Profile aus `.bak` bzw. Ordnern wieder her. | Integrationstest | FR-2.2, NFR-1.3 |
| AC-13 | Je Plattform: `foreign_keys=1`, `journal_mode=wal`, `synchronous=1`, `busy_timeout` wie FR-3.2, `sqlite_version() ≥ 3.27`. | Treiber-Tests | FR-3.2, 3.6 |
| AC-14 | Import weist ab: Zip-Slip, Zusatzeinträge, falscher SHA-256, defekte DB, zu große entpackte Größe, höhere Schemaversion (`SchemaTooNew`); weder Profil noch Temp-Rest entstehen. | Unit-/Integrationstest | FR-4.2, NFR-4.2 |
| AC-15 | Bei simuliertem Abbruch zwischen den Schritten von Profil-Löschen bzw. -Import bleibt das System konsistent; ein gelöschtes Profil taucht nach Neustart und Rekonstruktion nicht wieder auf. | Integrationstest | FR-2.4, 4.2 |
| AC-16 | Eine DB mit höherer Schemaversion wird weder geöffnet noch verändert. | Integrationstest | FR-3.4 |
| AC-17 | Kaltstart < 2,0 s (p95) auf den Referenzgeräten. | Messung am Release-Build | NFR-2.1 |
| AC-18 | Beim Profilwechsel mit aktiven Flow-Collectors tritt beim `driver.close()` keine Exception auf. | Integrationstest | FR-3.5 |

## 6. Risiken und Umsetzungshinweise

| Risiko | Auswirkung | Maßnahme |
| :-- | :-- | :-- |
| System-SQLite auf Android 8–10 < 3.27 (kein `VACUUM INTO`) | Backup scheitert auf Teilen der Zielgeräte | Gebündelte SQLite oder `minSdk = 30` (FR-3.6, E-05); Fallback Checkpoint + Kopie; früher Test auf API-26-Emulator |
| Treiber wird beim Profilwechsel bei laufenden `asFlow()`-Collectors geschlossen | Exceptions/Abstürze | Schließreihenfolge FR-3.5, `flatMapLatest`, AC-18 |
| Auto-Migration der Android-/Native-Treiber kollidiert mit Pre-Migration-Backup | Backup entsteht zu spät | Explizite Migration im `DatabaseOpener` (FR-3.4) |
| ZIP in `commonMain` nicht verfügbar | Backup blockiert | Spike in M0, `expect`/`actual` (E-06) |
| iOS-Build nur auf macOS | `commonMain`-Änderungen brechen Native-Build unbemerkt | macOS-Runner von Beginn an in der CI (NFR-3.1) |
| `jpackage` ohne Cross-Build; `jlink`-Runtime ohne benötigte Module | Installer fehlen oder starten nicht | CI-Matrix, Modulliste (FR-1.2), AC-2 |
| Verwaiste Lock-Dateien nach Absturz | App startet nicht | OS-Lock statt Dateiexistenz (FR-5.3) |
| JVM + Compose Cold-Start nahe 2,0 s | NFR-2.1 verfehlt | Frühe Messung, AppCDS/jlink-Optimierung, Migration/Prüfläufe nicht im Startpfad; Zielwert ggf. anpassen |
| Fachdomäne nicht spezifiziert | Schema v1 und UI nicht entwerfbar | Abschnitt 3.6 vor M5 (E-02) |

### Empfohlene Meilensteine

- M0 – Spikes: ZIP-Lösung, SQLite-Version auf Android, jpackage-Modulliste, File-Picker-Bibliothek, UUIDv7-Quelle.
- M1 – Skelett & CI: Modulstruktur, Version Catalog, CI-Matrix (Linux/Windows/macOS), leere Apps auf allen Plattformen.
- M2 – Profile: Core (Slug, Ergebnis-Typen), Register, Locks, Profilauswahl.
- M3 – Datenbank: `DatabaseOpener`, PRAGMAs, Migrationspfad, Session-Lebenszyklus.
- M4 – Backup/Restore.
- M5 – Fachdomäne (nach Vorliegen von 3.6).
- M6 – Packaging, Signierung, Release.
