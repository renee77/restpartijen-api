---
type: ADR
title: "ADR-08 — Kotlin Multiplatform met Android als enige target"
description: "De app is een Kotlin Multiplatform-project met Compose Multiplatform, met Android als enige target, in plaats van een Android-app met Jetpack Compose."
tags: [adr, restpartijen, app, kotlin-multiplatform, compose-multiplatform]
timestamp: 2026-12-06T00:00:00
---

# ADR-08 — Kotlin Multiplatform met Android als enige target

> Dit ADR hoort bij de app en legt besluit A-03 vast. Verwijzingen naar paragrafen (§), besluiten (A-), risico's (R-A) en open punten (O-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_7]]).

- **Context.** Deel 2 van de proftaak is een app op de Ktor API uit periode 1. De lessen behandelen Jetpack Compose voor Android, en de toets vraagt een app "volgens de in de les aangeboden technieken". Tot en met FTD v1.3 was de app daarom alleen Android met Jetpack Compose (Eva, 5 november 2026); Kotlin Multiplatform zou een nieuw project in periode 3 worden. De vakdocent adviseerde op 10 november om nu al over te stappen (P. de Mast, persoonlijke communicatie, 10 november 2026). De Web API hield daar al rekening mee: bedragen zijn hele centen in een `Long`, zodat het type op elk platform werkt ([ADR-07](adr-07-bedragen-in-centen.md)).
- **Besluit.** De app is een Kotlin Multiplatform-project met Compose Multiplatform. Android is het enige target. Schermen en logica staan in de gedeelde module ([ADR-10](adr-10-modules-en-bouwtool.md)). De technieken uit de lessen blijven de standaard, in hun multiplatform-variant waar die bestaat (A-08): Navigation 3, ViewModel en Lifecycle, Ktor Client en Koin. iOS, desktop en web vallen buiten scope (§1.4).
- **Status.** Aangenomen.
- **Gevolgen.** Positief: de API van Compose Multiplatform is gelijk aan die van Jetpack Compose uit de lessen (§8.6). Navigation 3 en ViewModel hebben een multiplatform-variant met dezelfde API (R-A7). Negatief: de app wijkt af van de lesstof. Voorbeelden en AI-uitvoer zijn vaak alleen voor Android, dus elke stap moet tegen de multiplatform-documentatie worden gecontroleerd (R-A7). JetBrains levert Material 3 alleen als alfa mee (R-A10). Code die een Android-library nodig heeft, staat in een eigen map, `src@android/`, achter een interface (§8.8, A-26). Omdat Android het enige platform is, mag code in `src/` toch Android-API's gebruiken; de scheiding is dus een afspraak die de build niet afdwingt (§8.8). `expect`/`actual` werkt met de toolchain, maar IntelliJ markeert het bij één platform als fout ([ADR-14](adr-14-koin-module-per-feature.md)).
- **Alternatieven.** Alleen Android met Jetpack Compose, de keuze tot en met FTD v1.3. Vervangen op advies van de vakdocent: het is geen Kotlin Multiplatform (§8.6). Desktop als tweede target. Overwogen en afgevallen (Eva, 10 november 2026); het FTD legt de reden niet vast.
