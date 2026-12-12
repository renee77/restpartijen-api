---
type: Index
title: "Architectuurbeslissingen (ADR's) — Restpartijenplatform"
description: "Overzicht van alle architectuurbeslissingen van de Web API en de app, met per ADR het onderdeel, de status, de eigenaar en een korte samenvatting."
tags: [adr, restpartijen, index]
timestamp: 2026-12-10T00:00:00
---

# Architectuurbeslissingen

Elk ADR legt één besluit vast: de context, het besluit, de status, de gevolgen en de alternatieven. ADR-01 tot en met
ADR-07 horen bij de Web API. Tot en met v2.3 stonden zij in §8.6 van het
[FTD van de Web API](../FTD-restpartijen-webapi-v3_0.md). ADR-08 en verder horen bij de app en leggen besluiten vast
uit het [FTD van de app](../FTD-restpartijen-android-app-v2_7.md); ADR-17 hoort bij beide. Wat er sinds het begin aan de ADR's is veranderd,
staat in het [log](log.md).

| ADR | Onderdeel | Titel                                                                                                         | Status     | Eigenaar        | Samenvatting                                                                                         |
|-----|-----------|---------------------------------------------------------------------------------------------------------------|------------|-----------------|------------------------------------------------------------------------------------------------------|
| 01  | Server    | [Ktor met featuregerichte packages in plaats van laaggerichte](adr-01-featuregerichte-packages.md)            | Aangenomen | Allen           | De packages volgen de features. Zo werkt elke student in een eigen package.                          |
| 02  | Server    | [Afprijzing als aparte policy-hiërarchie](adr-02-afprijzing-als-policy-hierarchie.md)                         | Aangenomen | Lonneke         | De afprijzing staat in een eigen `DiscountPolicy`-hiërarchie, los van de producthiërarchie.          |
| 03  | Server    | [Exposed 0.x in plaats van 1.0](adr-03-exposed-versie.md)                                                     | Vervallen  | Eva             | In v1.0 gekozen. Vervallen omdat de module Exposed 1.5.0 voorschrijft.                               |
| 04  | Server    | [Ktor's eigen dependency-injectionplugin](adr-04-ktor-di-plugin.md)                                           | Aangenomen | Stefan          | De DI-plugin van Ktor, zodat tests een dependency door een fake kunnen vervangen.                    |
| 05  | Server    | [Ktor-plugins en verantwoordelijkheden](adr-05-ktor-plugins.md)                                               | Aangenomen | Stefan, Lonneke | Welke plugins de applicatie installeert, met per plugin de verantwoordelijkheid en de eigenaar.      |
| 06  | Server    | [Staffels in plaats van doorlopende afprijscurves](adr-06-staffels-afprijzing.md)                             | Aangenomen | Stefan, Lonneke | Kortingen in staffels per productsoort. De prijs van het moment van reserveren ligt vast.            |
| 07  | Beide     | [Bedragen als hele centen in een `Long`](adr-07-bedragen-in-centen.md)                                        | Aangenomen | Lonneke, Eva    | Bedragen in hele eurocenten en kortingen als heel percentage, zodat `Money` op elk platform werkt.   |
| 08  | App       | [Kotlin Multiplatform met Android als enige target](adr-08-kotlin-multiplatform-met-android.md)               | Aangenomen | Eva             | Kotlin Multiplatform met Compose Multiplatform, op advies van de vakdocent. Android is het enige target. |
| 09  | App       | [De sessie versleuteld bewaren met DataStore en Tink](adr-09-token-versleuteld-bewaren.md)                    | Aangenomen | Lonneke, Eva    | Het token staat versleuteld op het toestel. Lukt dat niet, dan leeft de sessie alleen in het geheugen. |
| 10  | App       | [Twee modules in dezelfde repository, gebouwd met de Kotlin Toolchain](adr-10-modules-en-bouwtool.md)         | Aangenomen | Eva             | Een gedeelde module `shared` en een dunne `android`, met dezelfde bouwtool als de server.            |
| 11  | App       | [Geen vaste domain-laag](adr-11-geen-vaste-domain-laag.md)                                                    | Aangenomen | Eva             | Elke feature heeft alleen `ui` en `data`. Een `domain/` komt er pas als een feature die nodig heeft. |
| 12  | App       | [Een repository geeft een `ApiResult` terug, geen exceptie](adr-12-apiresult-in-plaats-van-excepties.md)      | Aangenomen | Stefan, Eva     | Een fout van de API is een gewone uitkomst: `Success` of `Failure` met een sealed `ApiError`.        |
| 13  | App       | ["Inloggen nodig" als toestand, met `LoginRetry` voor de wachtende actie](adr-13-inloggen-nodig-als-toestand.md) | Aangenomen | Stefan          | Een ViewModel meldt "inloggen nodig" in de UiState. `LoginRetry` onthoudt de actie die wacht.        |
| 14  | App       | [Een Koin-module per feature, met strenge modus](adr-14-koin-module-per-feature.md)                           | Aangenomen | Eva, Lonneke    | Een module per feature en per platform. Een dubbele definitie geeft een fout bij het starten.        |
| 15  | App       | [Token en `401` via de eigen plugin `SessionAuthorization`](adr-15-token-en-401-via-eigen-plugin.md)          | Aangenomen | Lonneke, Eva    | Een eigen plugin stuurt het token mee naar de eigen API en wist de sessie bij een `401`.             |
| 16  | App       | [Eén ingang naar de API: `ApiClient`](adr-16-een-ingang-naar-de-api.md)                                       | Aangenomen | Stefan, Eva     | Een repository bereikt de API alleen via `ApiClient.call`. Koin kent de `HttpClient` zelf niet.      |
| 17  | Beide     | [Een module `core` voor wat de server en de app delen](adr-17-module-core-voor-server-en-app.md)              | Voorgesteld | Eva            | Modellen, enums en regels die beide kanten gebruiken, staan in één module in plaats van in kopieën.  |

De eigenaren van ADR-01 tot en met ADR-07 komen uit de takenlijst van het team
(`../../samenwerken/api/FTD-restpartijen-webapi-v2_2-tasks.md`). Die van ADR-08 en verder komen uit de kolom
"Wie, wanneer" van de besluitentabel in het FTD van de app.

## Een nieuw ADR toevoegen

- Neem het volgende vrije nummer. Een nummer wordt niet opnieuw gebruikt.
- Noem het bestand `adr-NN-korte-titel.md` en gebruik de vijf vaste onderdelen.
- Zet het ADR in de tabel hierboven en noteer de wijziging in het [log](log.md).
- Geldt een besluit niet meer? Verwijder het dan niet, maar zet de status op "Vervallen" en schrijf erbij waarom.
