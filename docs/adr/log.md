---
type: Log
title: "Log architectuurbeslissingen — Restpartijenplatform"
description: "Wijzigingen aan de ADR's, de nieuwste bovenaan. De versies voor oktober 2026 zijn afgeleid uit de revisiehistorie van het FTD."
tags: [adr, restpartijen, log]
timestamp: 2026-12-29T00:00:00
---

# Log architectuurbeslissingen

De nieuwste wijziging staat bovenaan. Het overzicht van alle ADR's staat in de [index](index.md).

## 2026-12-29 — FTD v2.9

- ADR-09: bij de alternatieven stond dat Room was afgewezen, omdat de app alleen de sessie zou bewaren. Dat klopt niet meer: Room komt in de app voor het eigen aanbod (A-35), want de vakdocent verplicht Room. Het besluit over de sessie is niet veranderd.
- De links naar het FTD van de app wijzen naar `FTD-restpartijen-android-app-v2_9`.

## 2026-12-20 — FTD v2.8

- ADR-17 is aangenomen: de pull request van #154 (PR #210) is op 11 december 2026 gemerged. A-37 staat nu in het FTD van de app.
- De links naar het FTD van de app wijzen naar `FTD-restpartijen-android-app-v2_8`.

## 2026-12-10 — ADR-17 toegevoegd

- Nieuw: ADR-17, een module `core` voor wat de server en de app delen (voorgesteld besluit A-37, #154). Status "Voorgesteld" tot de pull request van #154 is goedgekeurd.
- ADR-10: een zin dat gedeelde code in de module `core` staat, en dat die iets anders is dan de package `core` in `shared`. Het besluit is niet veranderd.
- ADR-12: `ErrorResponseDto` heet nu `ErrorResponse` en staat in `core`, met `code` als `ErrorCode` in plaats van tekst. Het besluit is niet veranderd; het gevolg bij een onbekende code staat in ADR-17.
- ADR-17 beschrijft `core` als het contract tussen server en app, ook voor modellen die de app nog niet gebruikt.

## 2026-12-06 — ADR's van de app toegevoegd

- Nieuw: ADR-08 tot en met ADR-16, de eerste ADR's van de app. Zij leggen besluiten vast die al in het FTD van de app (v2.7) staan; er is geen nieuw besluit genomen.
- ADR-08: Kotlin Multiplatform met Android als enige target (A-03).
- ADR-09: de sessie versleuteld bewaren met DataStore en Tink (A-13).
- ADR-10: twee modules in dezelfde repository, gebouwd met de Kotlin Toolchain (A-14). Anders dan bij de server (zie 2026-09-18) was de toolchain hier een keuze, op advies van de vakdocent.
- ADR-11: geen vaste domain-laag (§8.3).
- ADR-12: een repository geeft een `ApiResult` terug, geen exceptie (A-22 en A-31).
- ADR-13: "inloggen nodig" als toestand, met `LoginRetry` (A-27).
- ADR-14: een Koin-module per feature, met strenge modus (A-29).
- ADR-15: token en `401` via de eigen plugin `SessionAuthorization` (A-30).
- ADR-16: één ingang naar de API, `ApiClient` (A-34).
- De index heeft een kolom "Onderdeel" (server, app of beide) en gaat niet meer alleen over de Web API. ADR-07 staat op "Beide", omdat de app dezelfde centen gebruikt.

## 2026-10-24 — ADR's naast de code en FTD v3.0 gelegd

- Alle ADR's en de index verwijzen nu naar FTD v3.0 in plaats van v2.4. De §-nummers zijn gelijk gebleven.
- ADR-01: `security` staat bij de featurepackages, en de gedeelde packages zijn genoemd. De laagindeling geldt voor zover een feature de laag nodig heeft: `pricing` heeft geen `repository`.
- ADR-02: `shelfLifeRemaining(clock)` met de `Clock` als parameter, zoals in de code.
- ADR-05: de reden voor `CORS` is de demo-frontend in de browser. De Android-app heeft CORS niet nodig, want alleen browsers handhaven het. Er is een bronnenlijst bij gekomen. De tekst bij Gevolgen is opgeschoond. Het besluit zelf is niet veranderd.
- ADR-06: het polymorfisme zit in `tiers()`. `discountPercentage(remaining)` staat één keer in de interface.
- ADR-07: `shared` is een package in de module `server`, geen aparte module.

## 2026-10-08 — ADR-05 bijgewerkt

- De tabel met plugins in ADR-05 bevat nu ook `RoleCheck`: de eigen, route-scoped plugin uit GI-3 (Lonneke) die na de authenticatie de rol controleert. De plugin staat sinds 1 oktober 2026 in de code (`security/service/Rolecheck.kt`).

## 2026-10-04 — Hernummering doorgevoerd

- Alle verwijzingen naar ADR-08 zijn ADR-07 geworden: in de revisiehistorie van het FTD, in de takenlijst in `samenwerken/` en in de ADR-map. Het volgende nieuwe ADR krijgt nummer 08.

## 2026-10-04 — ADR's naar een eigen map

- De ADR's staan niet meer in §8.6 van het FTD v2.3, maar in `docs/adr/`, met één bestand per ADR. In het FTD staat onder hoofdstuk 8 een verwijzing naar deze map. §8.7 Kwaliteitsscenario's heet daardoor nu §8.6.
- ADR-08 (bedragen in centen) heet nu ADR-07. Het nummer 7 was vrij: het eerdere ADR-07 was een concept dat nooit in een uitgebrachte versie heeft gestaan (zie 2026-09-18).
- ADR-03 heeft weer de oorspronkelijke tekst uit FTD v1.0, met de status "Vervallen" en een kopje "Wat er nu geldt".
- ADR-03 en ADR-04 hebben een eigen bronnenlijst. De bron "Exposed 1.0 is now available" staat alleen nog bij ADR-03.
- Index en log toegevoegd.

## 2026-09-29 — FTD v2.2

- Nieuw: ADR-07 (toen genummerd als ADR-08), bedragen als hele centen in een `Long`. Besloten door de docent op 20 september 2026.

## 2026-09-18 — FTD v1.1

- Nieuw: ADR-06, staffels in plaats van doorlopende afprijscurves (W-1).
- ADR-03 vervallen: de module schrijft de versies voor (W-9).
- Een concept-ADR-07 is geschrapt voordat v1.1 af was (W-13). De inhoud is niet bewaard. De reden was: "de toolchain is een verplichting en geen besluit".

## 2026-09-12 — FTD v1.0

- Eerste versie met ADR-01 tot en met ADR-05.
