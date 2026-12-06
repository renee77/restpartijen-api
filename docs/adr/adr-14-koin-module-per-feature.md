---
type: ADR
title: "ADR-14 — Een Koin-module per feature, met strenge modus"
description: "Elke feature en core hebben een eigen Koin-module, de Android-implementaties staan in platform-modules, en een dubbele definitie laat de app bij het starten falen."
tags: [adr, restpartijen, app, koin, dependency-injection]
timestamp: 2026-12-06T00:00:00
---

# ADR-14 — Een Koin-module per feature, met strenge modus

> Dit ADR hoort bij de app en legt besluit A-29 vast. Verwijzingen naar paragrafen (§) en besluiten (A-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_7]]).

- **Context.** De app gebruikt Koin voor dependency injection (A-08). Drie studenten bouwen elk hun eigen feature en moeten daarbij niet steeds hetzelfde bestand wijzigen. Code in `src/` kan een klasse uit `src@android/` niet zien, terwijl de Android-implementaties van de interfaces wel moeten worden aangemeld (§8.8). En zolang een echte implementatie niet af is, bestaat er een nepversie; laadt de app per ongeluk beide, dan vervangt Koin standaard de eerste stil door de tweede.
- **Besluit.** Elke feature heeft een eigen Koin-module en er is één `coreModule`; `appModule` voegt ze samen met `includes()`. De Android-implementaties staan per feature in een platform-module in `src@android/`, samen in `platformModule`. `startKoin` laadt `appModule` en `platformModule` (de lijst `koinModules`) in strenge modus: een tweede definitie van hetzelfde type geeft een fout bij het starten. `AppModuleTest` controleert met dezelfde lijst dat elke afhankelijkheid een definitie heeft en dat geen type dubbel is gedefinieerd. Eén module staat buiten die lijst: een kleine `debugModule` met de logger van de `HttpClient` en de `SessionLogger`, die alleen in een debug-build wordt geladen. Wie zo'n logger gebruikt, vraagt hem op met `getOrNull()` (Koin, z.j.-c; §16.6). Eva bouwde het geraamte (GB-1, 15 november 2026).
- **Status.** Aangenomen.
- **Gevolgen.** Positief: ieder schrijft alleen in de module van de eigen feature. Een dubbele definitie, zoals een nepversie van `SessionStore` naast de versleutelde, valt op bij het starten en in de test, en niet pas bij het gebruik. Een release-build laadt geen logger, dus logt de app daar niets. Negatief: `koinModules` is in debug niet meer precies wat de app laadt. Dat `RestpartijenApplication` de `debugModule` alleen in debug laadt, is niet door een unit test gedekt. Er zijn meer bestanden: twee modules per feature, waarvan een deel nog leeg is.
- **Alternatieven.** `expect`/`actual` voor de platform-modules, zoals de Koin-documentatie beschrijft (Koin, z.j.-b). Niet gebruikt: het werkt met de toolchain, maar IntelliJ markeert het bij één platform als fout (`docs/tooling-issues/`). Eén Koin-module voor de hele app. Afgewezen: dan wijzigt iedereen hetzelfde bestand, en Koin raadt `includes()` met meerdere modules aan (Koin, z.j.-a).

## Bronnen

Koin. (z.j.-a). *Modules*. Geraadpleegd op 15 november 2026, van https://github.com/insertkoinio/koin/blob/main/docs/reference/koin-core/modules.md

Koin. (z.j.-b). *Kotlin Multiplatform shared modules*. Geraadpleegd op 15 november 2026, van https://github.com/insertkoinio/koin/blob/main/docs/reference/koin-core/kmp-shared-modules.md

Koin. (z.j.-c). *Definitions* [Optional dependencies, versie 4.2.2]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/InsertKoinIO/koin/blob/4.2.2/docs/reference/koin-core/definitions.md