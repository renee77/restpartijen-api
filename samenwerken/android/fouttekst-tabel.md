---
tags: [tabel, GB-2, foutafhandeling, android]
branch: gb-2-error-messages
---

# Teksten bij een fout van de API (GB-2, S4)

Welke tekst de gebruiker ziet bij welke fout van de API. Het FTD geeft het gedrag per statuscode (§11.2); de teksten werkt Stefan uit (besluit Eva, 12 nov). Deze tabel is bedoeld voor §11.2 van het FTD (#105).

De keuze van de tekst staat op één plek: `core/error/`. Die geeft een `StringResource` terug en, bij een fout met `field`, ook dat veld. Het scherm zet de tekst om met `stringResource(...)`, in de taal van het toestel. Wat de app daarna doet (terug, verversen, de knop Opnieuw, het inlogscherm), beslist de ViewModel.

## Tabel

| Fout | Gedrag in de app (§11.2) | Naam in `strings.xml` | NL | EN |
|---|---|---|---|---|
| `400` met `field` | Eigen tekst bij dat veld | `error_invalid_field` | Controleer dit veld. | Check this field. |
| `400` zonder `field` | Fout in de app zelf: algemene melding en een regel in de log | `error_unexpected` | Er ging iets mis in de app. Probeer het later opnieuw. | Something went wrong in the app. Please try again later. |
| `401` | Token wissen, inlogscherm, daarna terug (K-A3) | `error_login_required` | Log in om verder te gaan. | Log in to continue. |
| `403` | Melding "hiervoor heb je een ander soort account nodig" | `error_forbidden` | Hiervoor heb je een ander soort account nodig. | You need a different kind of account for this. |
| `404` | Melding en terug naar het vorige scherm | `error_not_found` | Dit is niet meer beschikbaar. | This is no longer available. |
| `409` | Eigen melding, daarna de gegevens verversen | `error_conflict` | Dit is intussen veranderd. Kijk het nog even na. | This has changed in the meantime. Please check it again. |
| `422` met `field` | Eigen tekst bij het veld dat `field` noemt | `error_rule_field` | Deze waarde is hier niet toegestaan. | This value is not allowed here. |
| `422` zonder `field` | Niet in §11.2; een regel van de API die niet over één veld gaat, zoals een afhaalperiode die voorbij is | `error_rule` | Dit kan nu niet. | This is not possible right now. |
| `500` en elke andere `5xx` | Melding en een knop "Opnieuw" | `error_server` | De server heeft een probleem. Probeer het opnieuw. | The server ran into a problem. Please try again. |
| Netwerkfout (geen antwoord, time-out) | Melding en een knop "Opnieuw" | `error_network` | Geen verbinding met de server. Controleer je verbinding en probeer het opnieuw. | Cannot reach the server. Check your connection and try again. |
| Elke andere status | Niet in §11.2; algemene melding | `common_error` (bestond al) | Er ging iets mis. | Something went wrong. |

De `message` van de server komt in geen enkele rij op het scherm. Hij is Engels en gaat alleen naar de log (§11.2, #104).

## Keuzes

- **Algemene teksten bij een veld.** Bij `400` en `422` met `field` geeft `core/error/` één algemene tekst en geeft het veld door. Een scherm dat een eigen tekst voor een eigen veld wil, gebruikt die zelf. Waarom: de API kent ongeveer vijftien velden (onder andere `name`, `barcode`, `originalPrice`, `bestBeforeAt`, `openingHours`, `maxPrice`, `quantity`). Die horen bij de formulieren van Eva, Lonneke en Stefan. Een tekst per veld in `core` zou betekenen dat `core` de formulieren van de features kent, en bij elk nieuw veld moet veranderen.
- **Twee teksten voor een veld.** `400` (de invoer klopt niet, zoals een tikfout of een verkeerd formaat) en `422` (geldige invoer die een regel breekt, zoals een houdbaarheidsdatum in het verleden) krijgen elk een eigen tekst.
- **`409` bij registreren.** De `409` voor een bezet e-mailadres (`EMAIL_TAKEN`) krijgt een eigen tekst in het registratiescherm van Lonneke. De algemene `409`-tekst past bij reserveren, waar een product intussen gereserveerd of veranderd kan zijn.
- **`422` zonder `field` krijgt een eigen tekst.** De API stuurt hem, bijvoorbeeld als de afhaalperiode van een product voorbij is. §11.2 noemt alleen `422` met `field`, en "deze waarde is hier niet toegestaan" past niet zonder invoerveld. `common_error` zou de gebruiker niet vertellen dat het om een regel gaat, en niet om een fout.
- **Elke `5xx` krijgt de tekst van `500`.** Een `502` of `503` (een proxy, een server die opstart) is ook een probleem van de server, waarbij opnieuw proberen kan helpen.
- **`400` zonder `field` zegt "later".** Het is een fout in de app, dus meteen opnieuw proberen helpt niet. Bij een `500` misschien wel; daarom staat daar geen "later".
- **`401` heeft ook een tekst.** Volgens A-27 gaat de app meteen naar het inlogscherm, dus de tekst is misschien nooit te zien. Hij is er omdat elke fout een tekst krijgt; hij kan ook als titel boven het inlogscherm dienen.
- **Een onbekende status gebruikt `common_error`.** Die tekst bestond al, en zegt precies wat er te zeggen valt.
