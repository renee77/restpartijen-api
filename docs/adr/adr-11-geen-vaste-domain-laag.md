---
type: ADR
title: "ADR-11 — Geen vaste domain-laag"
description: "Elke feature heeft alleen de lagen ui en data; een domain-laag met use cases komt er pas als een feature die nodig heeft."
tags: [adr, restpartijen, app, architectuur, lagen]
timestamp: 2026-12-06T00:00:00
---

# ADR-11 — Geen vaste domain-laag

> Dit ADR hoort bij de app en legt de keuze uit §8.3 vast. Verwijzingen naar paragrafen (§) en besluiten (A-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_7]]).

- **Context.** De app heeft drie lagen: scherm, ViewModel en repository (A-09). De architectuur die Google aanraadt, kent daartussen een domain-laag met use cases. Google noemt die laag optioneel: zij is alleen nodig als meerdere ViewModels dezelfde bedrijfslogica gebruiken, of als één ViewModel te complex wordt (Android Developers, z.j.). In deze app zit de bedrijfslogica op de server: die rekent de prijs en de korting uit (FTD v3, B-24). De app rekent alleen euro's één keer om naar centen, in de repository (§11.1).
- **Besluit.** Elke feature heeft alleen `ui` (schermen en ViewModels) en `data` (repository, DTO's, sensoradapter). Er is geen vaste domain-laag. Ontstaat er toch logica die meerdere ViewModels delen, of wordt een ViewModel te complex, dan krijgt die feature een map `domain/` met een `…UseCase`-klasse. Logica die meerdere features delen, gaat naar `core`.
- **Status.** Aangenomen.
- **Gevolgen.** Positief: minder lagen en minder klassen voor een app van deze omvang. De scheiding tussen UI en logica die de toets vraagt, blijft: het scherm bevat geen bedrijfsregels en de ViewModel bevat geen Compose (§8.2). Negatief: logica aan de kant van de app komt in een ViewModel of een repository terecht. Het team moet zelf zien wanneer een feature de grens bereikt waarop een `domain/` nodig is; de build dwingt dat niet af.
- **Alternatieven.** Een vaste domain-laag met use cases in elke feature. Afgewezen: Google noemt de laag optioneel, en in deze app zou zij vooral doorgeven wat de repository levert.

## Bronnen

Android Developers. (z.j.). *Recommendations for Android architecture*. Geraadpleegd op 12 november 2026, van https://developer.android.com/topic/architecture/recommendations
