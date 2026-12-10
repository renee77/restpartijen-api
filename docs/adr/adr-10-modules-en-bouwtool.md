---
type: ADR
title: "ADR-10 — Twee modules in dezelfde repository, gebouwd met de Kotlin Toolchain"
description: "De app bestaat uit een gedeelde module en een dunne Android-app in de repository van de server, gebouwd met de Kotlin Toolchain in IntelliJ IDEA."
tags: [adr, restpartijen, app, modules, kotlin-toolchain]
timestamp: 2026-12-10T00:00:00
---

# ADR-10 — Twee modules in dezelfde repository, gebouwd met de Kotlin Toolchain

> Dit ADR hoort bij de app en legt besluit A-14 vast. Verwijzingen naar paragrafen (§), besluiten (A-), risico's (R-A) en open punten (O-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_7]]).

- **Context.** De server staat in deze repository en wordt gebouwd met de Kotlin Toolchain. De app had een plek, een indeling in modules en een bouwtool nodig. De lesvoorbeelden gebruiken Gradle in Android Studio. De profgroep legde de vakdocent twee combinaties voor: de Kotlin Toolchain in IntelliJ IDEA, zoals de server, of Gradle in Android Studio, zoals de lessen. Voor de server was de toolchain een verplichting en geen besluit ([log](log.md), 2026-09-18); voor de app was er een keuze.
- **Besluit.** De app staat in dezelfde repository als de server. Zij heeft twee modules (§8.3). `shared` (`kmp/lib`, platform Android) bevat alle schermen, ViewModels, repository's en `core`, met packages per feature. `android` (`android/app`) is dun en doet alleen het opstarten: `MainActivity`, de `Application`-klasse, het manifest en de resources van Android. Bouwtool en IDE zijn de Kotlin Toolchain in IntelliJ IDEA, op advies van de vakdocent (P. de Mast, persoonlijke communicatie, 8 november 2026). De toolchain ondersteunt Kotlin Multiplatform met Android (JetBrains, z.j.). De terugval is omzetten naar Gradle met ktc-to-gradle (Heapy, z.j.). De namen `shared` en `android` koos Eva op 12 november. Wat de server en de app allebei gebruiken, staat niet in `shared` maar in een eigen module `core` ([ADR-17](adr-17-module-core-voor-server-en-app.md)); die is iets anders dan de package `core` in `shared`.
- **Status.** Aangenomen.
- **Gevolgen.** Positief: server en app hebben één bouwtool en één catalogus met versies (`libs.versions.toml`). Alles wat getest moet worden, staat in `shared`; de Android-app bevat geen logica. De packages per feature spiegelen de API, zodat te zien is welke code van wie is. Negatief: de toolchain is Alpha (R-A2). UI-tests draaien er niet mee, terwijl drie UI-tests verplicht zijn (R-A9, O-12). `./kotlin build` draait geen Android Lint (O-15). Een waarde per build type kan niet, dus het adres van de server staat in code (O-14). Na een wijziging in alleen het manifest of `android/res/` houdt de APK de oude versie (R-A2). De JaCoCo-plugin van de server werkt niet voor `shared`; de dekking wordt met eigen scripts gemeten (GB-7, §9). IntelliJ loopt bij de Android-tools achter op Android Studio.
- **Alternatieven.** Gradle in Android Studio, zoals de lesvoorbeelden. Afgewezen: dat geeft twee bouwtools in één repository, en later overstappen naar de toolchain is veel lastiger dan andersom (`docs/besluiten-ftd-app.md`, open punt D). Eén module, het besluit van 7 november. Vervangen op 10 november: door de overstap naar Kotlin Multiplatform ([ADR-08](adr-08-kotlin-multiplatform-met-android.md)) staat de gedeelde code in een eigen module.

## Bronnen

Heapy. (z.j.). *ktc-to-gradle* [Software]. GitHub. https://github.com/Heapy/ktc-to-gradle

JetBrains. (z.j.). *Kotlin Toolchain: multiplatform* en *Compose Multiplatform* [Documentatie in de repository]. GitHub. Geraadpleegd op 10 november 2026, van https://github.com/jetbrains/kotlin-toolchain/tree/main/docs/src/user-guide
