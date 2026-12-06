---
type: ADR
title: "ADR-13 — \"Inloggen nodig\" als toestand, met `LoginRetry` voor de wachtende actie"
description: "Een ViewModel meldt dat inloggen nodig is als veld in de UiState, en LoginRetry onthoudt de actie die na het inloggen alsnog doorgaat."
tags: [adr, restpartijen, app, navigatie, sessie, inloggen]
timestamp: 2026-12-06T00:00:00
---

# ADR-13 — "Inloggen nodig" als toestand, met `LoginRetry` voor de wachtende actie

> Dit ADR hoort bij de app en legt besluit A-27 vast. Verwijzingen naar paragrafen (§), besluiten (A-), koppelvlakken (K-A) en open punten (O-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_7]]).

- **Context.** Zonder inloggen kan een gebruiker zoeken en een partij bekijken. Een actie die een rol vraagt, zoals reserveren, krijgt dan een `401`. De app moet het inlogscherm bovenop het huidige scherm tonen en na het inloggen de actie alsnog uitvoeren (koppelvlak K-A3, §8.5). Twee vragen lagen open: hoe meldt een ViewModel aan het scherm dat inloggen nodig is, en wie onthoudt de actie die wacht?
- **Besluit.** Een ViewModel meldt "inloggen nodig" als toestand in de UiState (`loginRequired`), niet als losse gebeurtenis. Het scherm opent het inlogscherm en meldt de ViewModel dat dit is gebeurd. De wachtende actie onthoudt `LoginRetry` in `core.route`; elke ViewModel maakt er zelf één met zijn `viewModelScope`. Zonder sessie voert `LoginRetry` de actie uit na de eerste login. Is er wel een sessie, dan hoorde de `401` bij een ouder token en gaat de actie meteen nog één keer. Krijgt die herhaling weer een `401`, dan stopt het en toont de ViewModel een fout. Gaat de gebruiker terug vanaf het inlogscherm, dan vervalt de actie. Stefan bouwde dit (GB-2, PR #145).
- **Status.** Aangenomen.
- **Gevolgen.** Positief: een toestand kan niet verloren gaan zoals een losse gebeurtenis, ook niet bij het draaien van het scherm. De ViewModel blijft onder het inlogscherm bestaan, dankzij de decorators van Navigation 3 (§8.4), dus de actie gaat door op het scherm waar de gebruiker was. Een actie herhaalt nooit eindeloos. `LoginRetryTest` heeft een test per gedrag. Negatief: elk scherm met zo'n actie volgt hetzelfde contract van drie aanroepen (het inlogscherm openen, dat melden, en melden dat het scherm weer zichtbaar is); vergeet een scherm er één, dan opent het inlogscherm opnieuw of gaat een actie later onverwacht door. Breekt de gebruiker predictive back af, dan is de wachtende actie al vervallen (O-24). De review van 6 december vond twee randgevallen waarover nog niet is besloten: de limiet op herhalen geldt voor de hele ViewModel en niet per actie, en `loginRequired` kan `true` blijven (issue #151, S-02 en S-03).
- **Alternatieven.** De melding als losse gebeurtenis sturen, bijvoorbeeld via een `Channel`. Afgewezen: Google raadt aan een gebeurtenis uit de ViewModel altijd als update van de UI-state te geven en noemt een `Channel` daarvoor een anti-pattern, omdat de gebeurtenis verloren kan gaan (Android Developers, z.j.).

## Bronnen

Android Developers. (z.j.). *UI events*. Geraadpleegd op 14 november 2026, van https://developer.android.com/topic/architecture/ui-layer/events
