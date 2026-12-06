---
type: ADR
title: "ADR-16 — Eén ingang naar de API: `ApiClient`"
description: "Een repository bereikt de API alleen via ApiClient.call; Koin kent de HttpClient zelf niet, zodat de code afdwingt dat elke aanroep een ApiResult geeft."
tags: [adr, restpartijen, app, netwerk, koin]
timestamp: 2026-12-06T00:00:00
---

# ADR-16 — Eén ingang naar de API: `ApiClient`

> Dit ADR hoort bij de app en legt besluit A-34 vast. Verwijzingen naar paragrafen (§) en besluiten (A-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_7]]).

- **Context.** Een repository geeft een `ApiResult` terug en geen exceptie ([ADR-12](adr-12-apiresult-in-plaats-van-excepties.md)). De omzetting staat in `apiCall`. Zolang Koin de `HttpClient` zelf aanbood, kon een repository die opvragen en een verzoek sturen zonder `apiCall`; een exceptie van Ktor bereikte dan de ViewModel. Alleen de review bewaakte dat. Stefan stelde voor dit in de code af te dwingen (issue #140).
- **Besluit.** Een repository bereikt de API alleen via `ApiClient.call`. `ApiClient` staat in `core.network`, houdt de `HttpClient` en de logger bij elkaar en is een dunne schil om `apiCall`. Koin heeft alleen `ApiClient`, als `single` in `coreModule`. De `HttpClient` wordt daarbinnen gemaakt en heeft geen eigen definitie, dus een repository kan hem niet aan Koin vragen. De logger geeft Koin één keer mee, met `getOrNull()` ([ADR-14](adr-14-koin-module-per-feature.md)). Daarmee vervalt de afspraak van 22 november dat Stefan niets aanmeldt in `coreModule`. Akkoord van Eva op 3 december 2026; gebouwd in PR #144.
- **Status.** Aangenomen.
- **Gevolgen.** Positief: de code dwingt af dat elke aanroep een `ApiResult` geeft, en niet alleen de review. Er is één client voor de hele app, dus elke repository gebruikt dezelfde instellingen. Negatief: `ApiClient.client` is `internal`, omdat `AppModuleTest` erop controleert dat een release-build geen logging heeft (§16.6). Code in `shared` kan er dus nog bij; dat blijft een punt voor de review.
- **Alternatieven.** De `HttpClient` als eigen definitie in Koin houden, met de afspraak dat een repository altijd `apiCall` gebruikt. Dat was de situatie tot 3 december. Afgewezen: alleen de review bewaakte de afspraak. `client` in `ApiClient` `private` maken. Kan niet zonder de test te verliezen die bewijst dat een release-build niet logt.

## Bronnen

Android Developers. (z.j.). *Data layer*. Geraadpleegd op 6 december 2026, van https://developer.android.com/topic/architecture/data-layer
