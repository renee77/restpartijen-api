---
type: ADR
title: "ADR-09 — De sessie versleuteld bewaren met DataStore en Tink"
description: "Het token staat versleuteld in een DataStore met datastore-tink, met de sleutel beschermd door de Android Keystore; er is geen terugval naar onversleuteld bewaren."
tags: [adr, restpartijen, app, sessie, datastore, tink, keystore]
timestamp: 2026-12-29T00:00:00
---

# ADR-09 — De sessie versleuteld bewaren met DataStore en Tink

> Dit ADR hoort bij de app en legt besluit A-13 vast. Verwijzingen naar paragrafen (§), besluiten (A-), risico's (R-A) en open punten (O-) gaan over het FTD van de app ([[FTD-restpartijen-android-app-v2_9]]).

- **Context.** De API geeft bij het inloggen een JWT dat 24 uur geldig is, zonder refresh tokens (§16.1). De app bewaart de sessie (token, rol en `supplierId`), zodat de gebruiker ingelogd blijft en later met de vingerafdruk kan ontgrendelen (US-14). Wie het token leest, kan tot het verloopt namens de gebruiker handelen. Het eerste besluit (profgroep, 7 november 2026) was een Preferences DataStore, versleuteld met een sleutel uit de Android Keystore, met een terugval naar onversleuteld bewaren en een beslisdatum op 20 december. De proef van 12 november bewees dat versleuteld bewaren werkt.
- **Besluit.** De sessie staat in een getypte DataStore. De `AeadSerializer` van `datastore-tink` versleutelt het hele sessiebestand. Tink maakt de sleutel (AES-256-GCM) en bewaart die versleuteld met een hoofdsleutel in de Android Keystore. Er is geen terugval naar onversleuteld bewaren (Eva, 12 november 2026). Kan de sleutelset niet worden geopend, of zegt `isUsingKeystore()` van Tink nee, dan bewaart de app het token niet: de sessie leeft dan alleen in het geheugen (`MemorySessionStore`). Het sessiebestand en de sleutelset zijn uitgesloten van de back-up. Lonneke bouwde dit (GB-3, PR #123). De uitwerking staat in §16.3.
- **Status.** Aangenomen.
- **Gevolgen.** Positief: het token staat niet leesbaar op het toestel. De opslag is in losse delen gebouwd (`SessionData`, `SessionDataSerializer`, `DataStoreSessionStore`, `chooseSessionStore`), zodat de logica op de JVM te testen is. Een bestand dat niet te ontsleutelen is, geeft een lege sessie en geen crash. Negatief: Tink raadt zelf af om op de Keystore te vertrouwen, omdat zij op sommige toestellen onbetrouwbaar is (Google, z.j.). Herstel na een fout in de sleutelset is niet gebouwd (O-22). Een echte back-up terugzetten is niet getest (O-23). De sleutel die een vingerafdruk eist, kan niet via Tink en wordt een eigen Keystore-sleutel naast deze opslag; dat is nog niet gebouwd (O-7). De review van 6 december vond een pad waarop `isUsingKeystore()` ja zegt terwijl de sleutelset onversleuteld staat; daarover is nog niet besloten (issue #152, L-01).
- **Alternatieven.** Onversleuteld bewaren als terugval, met de vingerafdruk alleen als schermvergrendeling. Vervallen op 12 november, omdat de proef liet zien dat versleutelen werkt (§16.4). Een Preferences DataStore met eigen versleuteling. Niet nodig: de getypte DataStore met de `AeadSerializer` versleutelt het hele bestand (§8.6). `EncryptedSharedPreferences`. Niet gebruikt: volgens Claude is die library door Google afgeschaft; dat is nog niet nagekeken (O-7). Room. Niet gebruikt voor de sessie: die staat in de versleutelde DataStore van dit besluit. Room komt wel in de app, voor het eigen aanbod van een aanbieder, want de vakdocent verplicht Room (A-35, §8.6, #200).

## Bronnen

Google. (z.j.). *AndroidKeysetManager.java* (Tink Java 1.24.0) [Broncode]. Geraadpleegd op 12 november 2026, van https://raw.githubusercontent.com/tink-crypto/tink-java/v1.24.0/src/main/java/com/google/crypto/tink/integration/android/AndroidKeysetManager.java
