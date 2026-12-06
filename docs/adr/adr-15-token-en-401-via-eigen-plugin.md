---
type: ADR
title: "ADR-15 — Token en `401` via de eigen plugin `SessionAuthorization`"
description: "Een eigen plugin van de Ktor Client stuurt het token mee naar de eigen API en wist de sessie bij een 401, in plaats van de Auth-plugin van Ktor."
tags: [adr, restpartijen, app, ktor-client, sessie, security]
timestamp: 2026-12-06T00:00:00
---

# ADR-15 — Token en `401` via de eigen plugin `SessionAuthorization`

> Dit ADR hoort bij de app en legt besluit A-30 vast. Verwijzingen naar paragrafen (§) en besluiten (A-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_7]]).

- **Context.** Elk verzoek dat een rol vraagt, heeft de header `Authorization: Bearer <token>` nodig. Verloopt het token, dan antwoordt de API met `401`; de app moet de sessie dan wissen, zodat de gebruiker opnieuw inlogt ([ADR-13](adr-13-inloggen-nodig-als-toestand.md)). Dat moet op één plek gebeuren, zodat geen repository het zelf regelt. De API heeft geen refresh tokens (§16.1).
- **Besluit.** De app heeft een eigen client-plugin, `SessionAuthorization`, in `core.network`. Vóór het versturen zet hij het token in de header als er een sessie is, alleen naar de eigen host en over het eigen protocol; een header die er al staat, blijft staan. Na het antwoord wist hij de sessie bij een `401`, maar alleen als het verzoek het token van de huidige sessie meestuurde. De `401` zelf gaat onveranderd door, zodat hij een `ApiError.Http(401)` wordt ([ADR-12](adr-12-apiresult-in-plaats-van-excepties.md)). Het wissen gebeurt in de hook `on(Send)`, die Ktor onder meer voor authenticatie bedoelt (JetBrains, z.j.-b). De sessie wordt bij elk verzoek opnieuw gelezen; er is geen token-cache. De `HttpClient` volgt geen redirects. Lonneke bouwde de plugin (GB-3, PR #90 en PR #117).
- **Status.** Aangenomen.
- **Gevolgen.** Positief: het token gaat alleen over https naar de eigen API. Een `401` bij het inloggen, bij een verzoek naar een andere host of bij een oud verzoek wist niets. Het werkt ook met `expectSuccess`; een test bewijst dat. Zonder cache gebruikt een verzoek na het uitloggen nooit een oud token. Negatief: het is eigen code die het team zelf onderhoudt en test, op een plek waar een fout de beveiliging raakt. Elk verzoek leest de sessie uit de opslag. De review van 6 december vond twee punten waarover nog niet is besloten: de plugin vergelijkt de host en het protocol, niet de poort, en een fout bij het wissen van de sessie maakt van de `401` een netwerkfout (issue #152, L-07 en L-03).
- **Alternatieven.** De `Auth`-plugin van Ktor met `bearer` (JetBrains, z.j.-a). Overwogen en afgewezen: zijn meerwaarde zit in refresh tokens, die er niet zijn, en hij onthoudt het token tenzij je dat uitzet. Redirects volgen, de standaard van Ktor. Afgewezen: de API redirect nooit, dus een redirect is een fout die de app moet zien in plaats van stil te volgen. Het is niet om het token: Ktor haalt `Authorization` al weg bij een andere host of poort (JetBrains, z.j.-c).

## Bronnen

JetBrains. (z.j.-a). *Bearer authentication in Ktor Client*. Ktor. Geraadpleegd op 15 november 2026, van https://ktor.io/docs/client-bearer-auth.html

JetBrains. (z.j.-b). *Custom client plugins*. Ktor. Geraadpleegd op 15 november 2026, van https://ktor.io/docs/client-custom-plugins.html

JetBrains. (z.j.-c). *HttpRedirect.kt* (Ktor 3.6.0) [Broncode]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/ktorio/ktor/blob/3.6.0/ktor-client/ktor-client-core/common/src/io/ktor/client/plugins/HttpRedirect.kt
