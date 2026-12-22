# Hosting-Recherche KnechtPedia

Stand: 22.12.2026

## Was muss gehostet werden?

Laut [SRS](https://github.com/Lohnknechte/KnechtPedia/blob/main/Documentation/SRS.md) läuft die App lokal, mit SQLite auf dem Gerät. Server, Datenbank und Login müssen daher nicht gehostet werden. Nötig sind:

- **Builds und Tests:** auf Windows, Linux und macOS, weil jeder Installer auf seinem eigenen Betriebssystem gebaut werden muss
- **Downloads:** Installer für Desktop und Android
- **Webseite:** optional, eine kleine Seite mit Download-Links

## Empfehlung

### Beste Option: GitHub

GitHub übernimmt alles: Actions für Builds, Releases für Downloads, Pages für die Webseite.

- kostenlos, solange das Repo öffentlich ist
- baut für Windows, Linux, macOS, Android und iOS
- von uns schon genutzt, kein zweiter Anbieter nötig

### Alternativen

Bei allen Alternativen bleiben die Builds bei GitHub, weil macOS dort am günstigsten abgedeckt ist.

| Rang | Lösung | Kosten | Sinnvoll, wenn |
| --- | --- | --- | --- |
| 1 | **GitHub + Vercel** (Webseite) | 0 $, Pro ab 20 $/Monat | die Webseite größer wird oder kleine Backend-Funktionen braucht |
| 2 | **GitHub + Hetzner** (Webseite, Backend) | ab 5,49 €/Monat zzgl. USt. | ein eigenes Backend nötig wird, z. B. für den AI-Reviewer |
| 3 | **GitHub + Cloudflare** (Webseite, Downloads) | 0 $ bis 10 GB Speicher | Downloads unabhängig von GitHub angeboten werden sollen |
| 4 | **GitHub mit privatem Code** und öffentlichem Repo nur für Releases | 0 $ bis 12 $ Build-Guthaben/Monat, danach nach Verbrauch | der Code nicht öffentlich sein soll |

**Nicht empfohlen:** GitLab (macOS-Builds meist nur bezahlt) und Codemagic (kostenlos nur für eine Person, keine Webseite).

Unabhängig vom Hosting kosten die Stores extra: Apple 99 $/Jahr, Google Play einmalig 25 $.

## Anbieter im Detail

### GitHub

- **Kosten:** 0 $, Team-Plan 4 $ pro Nutzer/Monat
- **Builds:** bei öffentlichen Repos kostenlos, auch macOS
- **Downloads:** unter 2 GiB pro Datei, kein Bandbreitenlimit
- **Webseite:** bis 1 GB Größe und etwa 100 GB Traffic/Monat
- **Vorteil:** alles an einem Ort, von uns schon genutzt
- **Nachteil:** bei privatem Repo sind die kostenlosen Builds stark begrenzt

### GitLab

- **Kosten:** 0 $, Premium 29 $ pro Nutzer/Monat
- **Builds:** kostenlos 400 Minuten/Monat; macOS nur mit Premium, Ultimate oder für Open-Source-Programme
- **Downloads:** 10 GiB Speicher pro Projekt
- **Webseite:** bis 1 GB Größe
- **Vorteil:** ebenfalls alles an einem Ort
- **Nachteil:** wegen macOS für uns teuer, dazu Umzug von GitHub nötig

### Codemagic

- **Kosten:** 250 macOS-Minuten/Monat kostenlos, danach 0,095 $/Minute
- **Builds:** macOS, Windows und Linux; Windows und Linux kosten 0,045 $/Minute
- **Downloads:** Dateien bleiben im kostenlosen Plan nur 30 Tage gespeichert
- **Vorteil:** auf mobile Apps spezialisiert
- **Nachteil:** kostenlos nur für eine Person, keine Webseite

### Cloudflare

- **Kosten:** 0 $ bis 10 GB Speicher, danach nach Verbrauch
- **Builds:** keine Installer, nur Webseiten
- **Downloads:** kein Aufpreis für Traffic
- **Webseite:** unbegrenzte Aufrufe
- **Vorteil:** gut bei sehr vielen Downloads
- **Nachteil:** nur als Ergänzung zu GitHub sinnvoll

### Vercel

- **Kosten:** 0 $ (Hobby), Pro ab 20 $/Monat
- **Builds:** nur unter Linux, daher keine Installer für Windows, macOS und iOS
- **Downloads:** kostenlos nur 1 GB Speicher und 10 GB Traffic/Monat
- **Webseite:** kostenlos 100 GB Traffic/Monat
- **Vorteil:** sehr einfach für Webseiten, auch kleine Backend-Funktionen möglich
- **Nachteil:** bei überschrittenen Limits wird die Nutzung im kostenlosen Plan bis zu 30 Tage pausiert; dort kann außerdem nur eine Person deployen

### Hetzner (eigener Server)

- **Kosten:** ab 5,49 €/Monat zzgl. USt., Backups +20 %
- **Builds:** keine für macOS und iOS
- **Downloads und Webseite:** 20 GB Speicher, mindestens 20 TB Traffic/Monat
- **Vorteil:** volle Kontrolle, Standort Deutschland oder Finnland, auch für ein Backend geeignet
- **Nachteil:** Updates und Sicherheit müssen wir selbst übernehmen

## Vergleich

| | Builds inkl. macOS | Downloads | Webseite | Aufwand |
| --- | --- | --- | --- | --- |
| **GitHub** | ja, kostenlos | ja | ja | gering |
| **GitLab** | meist nur bezahlt | ja | ja | mittel |
| **Codemagic** | ja, begrenzt | nur kurzzeitig | nein | mittel |
| **Cloudflare** | nein | ja | ja | mittel |
| **Vercel** | nein | sehr begrenzt | ja | gering |
| **Hetzner** | nein | ja | ja | hoch |

## Quellen

- GitHub: [Preise](https://github.com/pricing), [Builds](https://docs.github.com/en/billing/concepts/product-billing/github-actions), [Downloads](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases), [Webseite](https://docs.github.com/en/pages/getting-started-with-github-pages/github-pages-limits)
- GitLab: [Preise](https://about.gitlab.com/pricing/), [macOS-Builds](https://docs.gitlab.com/ci/runners/hosted_runners/macos/), [Limits](https://docs.gitlab.com/user/gitlab_com/)
- Codemagic: [Preise](https://codemagic.io/pricing/)
- Cloudflare: [Speicher](https://developers.cloudflare.com/r2/pricing/), [Webseite](https://developers.cloudflare.com/workers/static-assets/billing-and-limitations/)
- Vercel: [Preise](https://vercel.com/pricing), [Hobby-Plan](https://vercel.com/docs/plans/hobby), [Builds](https://vercel.com/docs/builds/build-image), [Speicher](https://vercel.com/docs/vercel-blob/usage-and-pricing), [Git](https://vercel.com/docs/git)
- Hetzner: [Server](https://www.hetzner.com/cloud/regular-performance/), [Backups](https://docs.hetzner.com/cloud/billing/faq/)
- Stores: [Apple](https://developer.apple.com/programs/whats-included/), [Google Play](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en)
