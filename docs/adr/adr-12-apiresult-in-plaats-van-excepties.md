---
type: ADR
title: "ADR-12 — Een repository geeft een `ApiResult` terug, geen exceptie"
description: "Een fout van de API is een gewone uitkomst: een repository geeft Success of Failure terug, met een sealed ApiError voor een foutstatus of geen antwoord."
tags: [adr, restpartijen, app, foutafhandeling, netwerk]
timestamp: 2026-12-10T00:00:00
---

# ADR-12 — Een repository geeft een `ApiResult` terug, geen exceptie

> Dit ADR hoort bij de app en legt de besluiten A-22 en A-31 vast. Verwijzingen naar paragrafen (§) en besluiten (A-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_7]]).

- **Context.** De API geeft elke fout in één vorm: `code`, `message` en optioneel `field` (FTD v3 §10.2). De Ktor Client gooit met `expectSuccess` een exceptie bij een foutstatus, en ook als er geen antwoord komt. Elke ViewModel moet een fout omzetten naar iets wat de gebruiker ziet: een tekst bij een veld, een melding, een knop "Opnieuw" of het inlogscherm (§11.2). De vraag was hoe een repository een fout doorgeeft (startsessie van 14 november 2026, beslispunt 4).
- **Besluit.** Een repository geeft een `ApiResult` terug: `Success(data)` of `Failure(error)`, en geen exceptie. `ApiError` is sealed: `Http(status, message, field?)` als de server een fout geeft, en `Network` als er geen antwoord kwam. De omzetting van antwoord of exceptie naar `ApiResult` staat op één plek, in `apiCall` (Stefan, GB-2). `ApiError.Http` heeft geen `code`: de app beslist op `status`, omdat de API één `code` per status geeft; `code` staat alleen in `ErrorResponse`, het foutmodel uit de module `core` ([ADR-17](adr-17-module-core-voor-server-en-app.md)), voor de log (A-31). Daar is `code` een `ErrorCode` en geen tekst meer; kent een oudere app een code niet, dan valt zij terug op de statustekst zonder `field` (zie ADR-17). Eén uitzondering is bewust: een `200` waarvan de JSON niet bij de DTO past, gooit een exceptie door `apiCall` heen. Dat is een programmeerfout die de gebruiker niet met "Opnieuw" oplost (Eva, 3 december 2026).
- **Status.** Aangenomen.
- **Gevolgen.** Positief: beide types zijn sealed, dus de compiler dwingt elke ViewModel om elk geval af te handelen. `Network` dekt "geen netwerk" en een time-out, die geen statuscode hebben. De tekst per fout wordt op één plek gekozen, in `toErrorMessage()` (§11.2). Negatief: komt er een soort fout bij, dan verandert elke `when` in de ViewModels. Een `200` met JSON die niet past, laat de app crashen: Google raadt aan alleen de excepties te vangen die je verwacht (Android Developers, z.j.). Een test van de repository met echte JSON moet zo'n fout vóór de app vangen. Voor de lookup van een barcode ontbreekt die test nog (issue #153, E-01).
- **Alternatieven.** Excepties laten doorgaan naar de ViewModel. Afgewezen: voor fouten die de aanroeper zelf afhandelt, gebruikt Kotlin een eigen type zoals een sealed class, en excepties voor programmeerfouten die centraal worden gelogd (JetBrains, z.j.). Een nieuw soort `ApiError` voor een `200` met JSON die niet past. Afgewezen: dat verandert `ApiError`, elke `when` in de ViewModels en `toErrorMessage()`, voor een fout die de gebruiker niet kan oplossen. De `code` van de server opnemen in `ApiError.Http`. Afgewezen: de `status` zegt hetzelfde (A-31).

## Bronnen

Android Developers. (z.j.). *Best practices for coroutines in Android*. Geraadpleegd op 6 december 2026, van https://developer.android.com/kotlin/coroutines/coroutines-best-practices

JetBrains. (z.j.). *Result* (Kotlin KEEP, standaardbibliotheek) [Ontwerpvoorstel]. GitHub. Geraadpleegd op 6 december 2026, van https://github.com/Kotlin/KEEP/blob/master/proposals/stdlib/result.md
