# 🔐 Antwoorden Sessie 2 — Lonneke

> **Leeswijzer**
> 📁 = plek in de code · 📚 = bron · ✅ = gecontroleerd · ⚠️ = let op · ❌ = niet getest / niet gebouwd · ⬜ = nog te doen

| #  | Onderwerp                              | Kernwoorden                                     |
|----|----------------------------------------|-------------------------------------------------|
| 1  | Wat staat er in de sessie en waar?     | `Session`, `session.bin`, privémap              |
| 2  | Wie versleutelt wat?                   | Keystore, Tink, `AeadSerializer`                |
| 3  | Als ontsleutelen mislukt               | `CorruptionException`, `MemorySessionStore`     |
| 4  | Waarom een `Flow`?                     | `null`, `collectAsStateWithLifecycle`           |
| 5  | `SessionAuthorization`                 | `onRequest`, `on(Send)`, host en protocol       |
| 6  | Wat gebeurt er bij een `401`?          | `store.clear()`, `LoginRoute`                   |
| 7  | Sessie buiten de back-up               | `backup_rules.xml`, `data_extraction_rules.xml` |
| 8  | Zelfondertekend certificaat            | `keytool`, `.p12`, `.crt`                       |
| 9  | Keystore en wachtwoorden van de server | `HTTPS_*`, `../../../.gitignore`                |
| 10 | Wat verandert er voor Eva en Stefan?   | https, `ApiConfig.BASE_URL`                     |
| 11 | Vingerafdruk (nog niet gebouwd)        | `BiometricPrompt`, `CryptoObject`               |
| 12 | `formatPrice`                          | centen, taal van het toestel                    |

---

## 1. Wat staat er in de sessie, en waar staat zij op de telefoon?

### Wat

Een `Session` bestaat uit drie velden:

| Veld           | Inhoud                             | Opmerking                                               |
|----------------|------------------------------------|---------------------------------------------------------|
| **token**      | De JWT van `POST /auth/login`      | 24 uur geldig. `Session.toString()` toont het als `***` |
| **rol**        | `SUPPLIER`, `COLLECTOR` of `ADMIN` |                                                         |
| **supplierId** | Het id van de aanbieder            | Alleen gevuld voor een aanbieder, anders `null`         |

> 🔒 Het **wachtwoord** staat er niet in en wordt nergens bewaard (FTD §16.1). Door de `***` komt het token niet in een
> log of op een scherm terecht (gezien in de lokale testregel op de emulator).

### Waar

Twee bestanden in de privémap van de app. Die map is voor andere apps niet leesbaar.

```text
📱 Telefoon
└── Privémap van de app (niet leesbaar voor andere apps)
    ├── files/
    │   └── session.bin                  ← de sessie als JSON, versleuteld
    └── shared_prefs/
        └── session_keyset_prefs.xml     ← sleutelset van Tink
```

| Bestand                                                        | Map             | Wat zit erin                                                                                                       |
|----------------------------------------------------------------|-----------------|--------------------------------------------------------------------------------------------------------------------|
| `session.bin`                                                  | `files/`        | De sessie als JSON, versleuteld                                                                                    |
| `session_keyset_prefs.xml` (in de code `session_keyset_prefs`) | `shared_prefs/` | De sleutel waarmee `session.bin` is versleuteld, zelf weer versleuteld met de hoofdsleutel uit de Android Keystore |

> ⚠️ Is de Keystore niet te gebruiken, dan staat het token **niet op schijf**: de sessie leeft dan alleen in het
> geheugen (zie vraag 3).

📁 **Plek in de code.** `Session.kt` in `core/model`. `SessionData.kt` (de opslagvorm). `AndroidSessionStorage.kt` (de
bestandsnamen staan bovenaan als constanten `SESSION_FILE_NAME` en `KEYSET_PREFS_NAME`).

✅ **Gecontroleerd.** De twee namen kloppen met de back-upregels (zie vraag 7): `session.bin` en
`session_keyset_prefs.xml`.

---

## 2. Wie versleutelt wat? De rol van de Keystore, van Tink en van de `AeadSerializer`

Er zijn **twee sleutels** en **drie onderdelen** (FTD §16.3).

| Onderdeel                                                                                                  | Wat het doet                                                                                                                                                                        | Wat het *niet* doet                                                             |
|------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------|
| 🏦 **Android Keystore**                                                                                    | Bewaart een **hoofdsleutel** in beveiligde hardware. Die sleutel verlaat de telefoon niet.                                                                                          | Versleutelt zelf geen sessie. Hij beschermt alleen de sleutel die dat wel doet. |
| 🔑 **Tink** (`AndroidKeysetManager`)                                                                       | Maakt de echte sleutel (AES-256-GCM) en bewaart die als sleutelset, versleuteld met de hoofdsleutel. Levert daaruit een `Aead`, het onderdeel dat kan versleutelen en ontsleutelen. | Bewaart de hoofdsleutel niet.                                                   |
| 📦 **`AeadSerializer`** (uit `datastore-tink`, *Authenticated Encryption with Associated Data Serializer*) | Omhult onze eigen serializer en past de `Aead` toe op het bestand.                                                                                                                  | Maakt of beheert geen sleutels.                                                 |

### Wie beschermt wie

```mermaid
flowchart LR
    K["🏦 Android Keystore<br/>hoofdsleutel<br/>verlaat de telefoon niet"]
    T["🔑 Tink sleutelset<br/>AES-256-GCM<br/>in session_keyset_prefs.xml"]
    A["📦 AeadSerializer"]
    F[("session.bin")]
    K -- " versleutelt " --> T
    T -- " levert Aead " --> A
    A -- " versleutelt en ontsleutelt " --> F
```

### Schrijven en lezen

```mermaid
flowchart LR
    subgraph Schrijven
        direction LR
        S1["Session"] --> S2["SessionDataSerializer<br/>maakt JSON-bytes"]
        S2 --> S3["AeadSerializer<br/>versleutelt met Aead"]
        S3 --> S4[("session.bin")]
    end
    subgraph Lezen
        direction LR
        L1[("session.bin")] --> L2["AeadSerializer<br/>ontsleutelt eerst"]
        L2 --> L3["SessionDataSerializer<br/>JSON naar Session"]
    end
```

> 💡 **Kort:** de Keystore beschermt de hoofdsleutel, Tink beheert de echte sleutel, en de `AeadSerializer` past die toe
> op het bestand.

📁 **Plek in de code.** `AndroidSessionStorage.kt` (`openKeyset` en `createDataStore`), `SessionDataSerializer.kt`.

📚 **Bron.** FTD §16.3. De bron van `AndroidKeysetManager` (Tink 1.24.0) en van `AeadSerializer` (androidx
datastore-tink).

---

## 3. Wat gebeurt er als het sessiebestand niet te ontsleutelen is? En als Tink meldt dat de Keystore niet wordt gebruikt?

### Beslisboom bij het opstarten

```mermaid
flowchart TD
    A(["App start"]) --> B{"Keystore te gebruiken?<br/>isUsingKeystore"}
    B -- " nee " --> M["MemorySessionStore<br/>sessie alleen in geheugen"]
    B -- " ja " --> C{"Sleutelset te openen?<br/>AndroidKeysetManager.build"}
    C -- " nee<br/>GeneralSecurityException " --> M
    C -- " ja " --> D{"session.bin te ontsleutelen?"}
    D -- " nee<br/>CorruptionException " --> E["Lege SessionData<br/>gebruiker is uitgelogd"]
    D -- " ja " --> F["Sessie hersteld"]
```

### De drie gevallen naast elkaar

| Situatie                                                  | Wat gebeurt er                                                                                                                                               | Gevolg voor de gebruiker                                                                                                               | Herstel                                                                 |
|-----------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------|
| **A. Bestand niet te ontsleutelen**                       | `AeadSerializer` gooit een `CorruptionException`. De `ReplaceFileCorruptionHandler` in `createDataStore` vangt dat op en geeft een lege `SessionData` terug. | Geen sessie: uitgelogd, de app crasht niet (FTD §16.3).                                                                                | ✅ Vanzelf, door opnieuw in te loggen                                   |
| **B. Hoofdsleutel in de Keystore weg, sleutelset er nog** | `AndroidKeysetManager.build()` faalt met een `GeneralSecurityException`. `openKeyset` vangt dat, de app valt terug op `MemorySessionStore`.                  | Sessie wordt nooit meer bewaard.                                                                                                       | ❌ Niet gebouwd (sleutelset en bestand verwijderen en opnieuw beginnen) |
| **C. Tink meldt dat de Keystore niet wordt gebruikt**     | `isUsingKeystore()` geeft `false`. `chooseSessionStore` kiest `MemorySessionStore` en bouwt de versleutelde store niet.                                      | De gebruiker gaat door als bezoeker, kan inloggen met het wachtwoord, en de sessie leeft tot de app sluit (jouw besluit, 14 november). | n.v.t.                                                                  |

> ⚠️ **Geval B is het gevaarlijkste**, omdat het niet vanzelf herstelt (zie ook vraag 7).
>
> ⚠️ **Geval C:** de sleutelset zelf kan dan wel onversleuteld op het toestel staan. Dat is het risico uit §16.3.
>
> ℹ️ **Bij geval A:** slaagt het terugschrijven van die lege waarde niet, dan gooit DataStore de oorspronkelijke
> `CorruptionException` opnieuw (bron: `DataStoreImpl`). In onze JVM-tests op Windows gebeurt dat.

📁 **Plek in de code.** `ChooseSessionStore.kt`, `MemorySessionStore.kt`, `AndroidSessionStorage.kt`. Tests:
`ChooseSessionStoreTest`, `SessionDataSerializerTest`.

👀 **Wat er op de emulator te zien was.** In de lokale testapp stond bij het opstarten een sessie uit een eerdere proef
in de store (`SUPPLIER`, `supplierId=7`). Een nieuwe tik op een knop overschreef die.

---

## 4. Waarom is `session` een `Flow`, en wat betekent `null`?

|            | Betekenis                                                                                                                                                                                                                                                          |
|------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **`null`** | Niemand is ingelogd (KDoc van `SessionStore`).                                                                                                                                                                                                                     |
| **`Flow`** | De sessie verandert terwijl de app draait: na inloggen, na uitloggen en na een `401`. Een `Flow` zendt dan opnieuw uit, dus wie de sessie volgt, hoeft niet te vragen of er iets veranderd is. De interface zegt het zelf: *"Emits again after login and logout."* |

```mermaid
flowchart LR
    L["Inloggen<br/>save"] --> S[("SessionStore")]
    O["Uitloggen of 401<br/>clear"] --> S
    S --> F["Flow: session<br/>zendt opnieuw uit"]
    F -- " Session " --> U["Scherm voor ingelogde gebruiker"]
    F -- " null " --> R["Inlogroute<br/>LoginRoute (A-27)"]
```

Bij de echte store komt de `Flow` van `DataStore.data`, die opnieuw uitzendt na elke wijziging.

👀 **Wat te zien was.** In mijn lokale testapp las een tekstregel `session` mee met `collectAsStateWithLifecycle`. Na een
tik op "Continue as collector" veranderde die regel:

| Moment      | Tekstregel                                            |
|-------------|-------------------------------------------------------|
| Voor de tik | de oude sessie                                        |
| Na de tik   | `Session(token=***, role=COLLECTOR, supplierId=null)` |

Er werkte niets de regel zelf bij. Dat is de `Flow` die na `save` opnieuw uitzendt.

📁 **Plek in de code.** `SessionStore.kt` in `core/session`. `DataStoreSessionStore.kt` (de omzetting van `data` naar
`Session?`).

---

## 5. Hoe werkt `SessionAuthorization`? Wat doen `onRequest` en `on(Send)`? Waarom alleen de eigen host, en waarom wist een `401` alleen bij het huidige token?

| Haakje               | Moment                                                                                                   | Taak                                                                                              |
|----------------------|----------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------|
| **`onRequest`** (L4) | Vóór het verzoek de deur uitgaat                                                                         | Leest de sessie uit de store en zet `Authorization: Bearer <token>`                               |
| **`on(Send)`** (L5)  | Rond het versturen, ziet het antwoord vóórdat `expectSuccess` een 4xx in een uitzondering kan veranderen | Wist de sessie bij een `401` op het huidige token. Het antwoord geeft hij altijd ongewijzigd door |

### `onRequest`: krijgt dit verzoek een token?

```mermaid
flowchart TD
    A(["Verzoek gaat uit"]) --> B{"Al een<br/>Authorization-header?"}
    B -- " ja " --> Z["Niets doen"]
    B -- " nee " --> C{"Andere host dan<br/>allowedHost?"}
    C -- " ja " --> Z
    C -- " nee " --> D{"Ander protocol dan<br/>allowedProtocol?"}
    D -- " ja " --> Z
    D -- " nee " --> E{"Is er een sessie?"}
    E -- " nee " --> Z
    E -- " ja " --> F["✅ Zet Authorization: Bearer token"]
```

> ℹ️ Is `allowedProtocol` `null`, dan krijgt elk protocol het token (net als bij `allowedHost`).

### `on(Send)`: wissen we de sessie?

```mermaid
flowchart TD
    A(["Antwoord binnen"]) --> B{"Status 401?"}
    B -- " nee " --> R["Antwoord ongewijzigd door"]
    B -- " ja " --> C{"Ging er een<br/>Authorization-header mee?"}
    C -- " nee " --> R
    C -- " ja " --> D{"Token in die header =<br/>token van de huidige sessie?"}
    D -- " nee " --> R
    D -- " ja " --> E["store.clear()"]
    E --> R
```

Hij onthoudt welke header er echt is meegegaan, verstuurt het verzoek en leest bij een `401` de sessie opnieuw.

### Waarom alleen de eigen host

Het token mag niet naar een andere partij. Door de header alleen aan de eigen host te geven, kan een derde partij ook
onze sessie niet beëindigen: een `401` van een andere host heeft nooit een header meegekregen, dus de vergelijking in
`on(Send)` slaat niet aan.

### Waarom ook het protocol (de host-check uit review #117)

Alleen de host vergelijken laat een gat: een aanroep naar `http://<dezelfde host>` kreeg ook het token, en dat gaat dan
onversleuteld over het netwerk.

| Besluit                                        | Uitwerking                                                                                                                                                                 |
|------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Tweede, optionele instelling `allowedProtocol` | `null` = elk protocol krijgt het token (net als bij `allowedHost`). Zo blijven de bestaande tests werken.                                                                  |
| Waarde komt uit `ApiConfig.BASE_URL`           | `createHttpClient` leest het protocol daaruit. Nu is dat `http`. Zodra de basis-URL `https` wordt (W-A1), volgt de check vanzelf. Zo kunnen de twee niet uit elkaar lopen. |
| Zelfde PR als L6                               | Je koos voor een eigen commit met eigen tests.                                                                                                                             |
| Poort vergelijken we niet                      | Dat stond niet in de review. Noteer het als mogelijk vervolg.                                                                                                              |
| FTD aanpassen                                  | A-30 zegt nu "alleen naar de eigen host". Dat wordt "eigen host en protocol".                                                                                              |

**Acties:**

- ⬜ Poortcontrole noteren als mogelijk vervolg
- ⬜ FTD A-30 laten aanpassen en aan Eva melden voor de wekelijkse update (A-02)

### Waarom alleen bij het huidige token

Eén vergelijking (`sentAuthorization == bearer(current.token)`) dekt drie gevallen:

| # | Situatie                                                     | Waarom er niets (verkeerds) gewist wordt                                             |
|---|--------------------------------------------------------------|--------------------------------------------------------------------------------------|
| 1 | De loginaanroep                                              | Draagt geen header, dus een `401` door een verkeerd wachtwoord wist niets (§5.6)     |
| 2 | Een verzoek naar een andere host                             | Kreeg nooit een header                                                               |
| 3 | Een oud verzoek dat pas na opnieuw inloggen een `401` krijgt | Het token in zijn header is niet meer het huidige, dus het nieuwe token blijft staan |

📁 **Plek in de code.** `../../../shared/src/nl/restpartijen/app/core/network/SessionAuthorization.kt` (de plugin en
`SessionAuthorizationConfig`) en `CreateHttpClient.kt` (waar de instellingen worden gezet).

🧪 **Tests**

| Testklasse                             | Wat                                                                                                                                                         |
|----------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `SessionAuthorizationTest`             | Bestaande tests, plus drie nieuwe voor de host-check: geen token over een ander protocol, wel over het toegestane, en alles blijft werken zonder instelling |
| `SessionAuthorizationUnauthorizedTest` | Gedrag bij `401`                                                                                                                                            |
| `HttpClientTest`                       | Bestaande tests, plus één nieuwe: de echte client stuurt geen token over het andere protocol dan `ApiConfig.BASE_URL`                                       |

---

## 6. Wat gebeurt er bij een `401`, in welke volgorde, en wie doet welk deel? Waarom wist een `401` bij het inloggen niets?

### Volgorde

```mermaid
sequenceDiagram
    participant UI as Scherm en ViewModel
    participant R as Repository
    participant P as SessionAuthorization
    participant ST as SessionStore
    participant API as Server
    R ->> P: 1. verzoek
    P ->> ST: onRequest leest sessie
    P ->> API: 1. verzoek met Bearer token
    API -->> P: 2. 401 (token verlopen of ongeldig)
    P ->> ST: 3. on(Send) roept store.clear() aan
    Note over ST: session zendt nu null uit
    P -->> R: 4. antwoord ongewijzigd (expectSuccess gooit daarna de uitzondering)
    R -->> UI: 5. ApiError.Http(401) (A-22)
    UI ->> UI: 6. ViewModel meldt inloggen nodig, navigatie opent LoginRoute
    Note over UI: 7. Na geslaagde login gaat LoginRoute weg, het scherm probeert zijn actie opnieuw
```

| Stap | Wat                                                                                                                                                                          |
|------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1    | De app stuurt een verzoek. `onRequest` zet de header met het token van de sessie.                                                                                            |
| 2    | De server antwoordt `401` (het token is verlopen of ongeldig).                                                                                                               |
| 3    | `on(Send)` ziet het antwoord. Het verzoek droeg het token van de huidige sessie, dus roept hij `store.clear()` aan. `session` zendt nu `null` uit.                           |
| 4    | De plugin geeft het antwoord ongewijzigd door. Staat `expectSuccess` aan, dan gooit Ktor daarna de uitzondering.                                                             |
| 5    | De repository maakt van de `401` een `ApiError.Http(401)` (A-22).                                                                                                            |
| 6    | De ViewModel meldt "inloggen nodig", en de navigatie opent `LoginRoute` (K-A3, A-27).                                                                                        |
| 7    | Na een geslaagde login haalt de navigatie `LoginRoute` weg. De gebruiker is terug waar hij was, en dat scherm probeert zijn actie opnieuw (KDoc bij `LoginRoute`, FTD §5.4). |

### Wie doet wat

| Wie         | Deel                                                                                                                                                            | Stappen |
|-------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------|---------|
| **Lonneke** | De plugin en de store                                                                                                                                           | 1 t/m 4 |
| **Eva**     | De `HttpClient` en het installeren van de plugin (GB-1). Voor het wissen hoeft zij niets te doen, dat gebeurt in de plugin. De repositories zetten de `401` om. | 5       |
| **Stefan**  | De reactie op `null` met `loginRequired` en de inlogroute (A-27, S5)                                                                                            | 6 en 7  |

### Waarom wist een `401` bij het inloggen niets?

```mermaid
flowchart LR
    A["Login-aanroep<br/>nog geen token"] --> B["Geen Authorization-header"]
    B --> C["Server: 401<br/>verkeerd wachtwoord"]
    C --> D{"Header meegegaan?"}
    D -- " nee " --> E["✅ Sessie blijft met rust<br/>(FTD §16.1)"]
```

### Het tijdelijke inlogscherm (PR #128)

| Stap                                                    | Gevolg                                                  |
|---------------------------------------------------------|---------------------------------------------------------|
| Slaat een nep-token (`test-token`) op met een rol       |                                                         |
| Naar de **echte API**                                   | Geeft een `401`, en dan wist je plugin de sessie (#117) |
| In **S5** gaat de actie via `FakeReservationRepository` | Die gebruikt het token niet, dus faalt niet             |

📁 **Plek in de code.** `SessionAuthorization.kt`, `LoginRoute.kt` in `core/navigation`.

**Nog in te vullen:**

- [ ] Welke repository en ViewModel dit in de app nu al doen
- [ ] Je Logcat-controle uit fase 3 staat in je overzicht als klaar (de header staat als `***`). Noteer wat je precies
  zag.
- [ ] Of je de `401` met het nep-token op de echte API zelf hebt geprobeerd (optionele stap E8). Dat staat niet vast.

---

## 7. Waarom blijft de sessie buiten de back-up?

> 💡 De hoofdsleutel zit in de Android Keystore en gaat **niet** mee in een back-up. Zou het sessiebestand wel meegaan,
> dan staat het na terugzetten op een nieuw toestel zonder zijn sleutel, en is het niet te ontsleutelen. Daarom sluiten we
> **beide** bestanden uit: het sessiebestand en de sleutelset (FTD §16.3).

### Waarom twee regelbestanden

Android kent twee systemen. De app heeft `minSdk` 24 en `targetSdk` 37, dus beide zijn nodig.

| Systeem | Regelbestand                | Manifest-attribuut            | Android-versie | Opmerking                                                                                        |
|---------|-----------------------------|-------------------------------|----------------|--------------------------------------------------------------------------------------------------|
| Oud     | `backup_rules.xml`          | `android:fullBackupContent`   | 11 en lager    | Twee `exclude`-regels                                                                            |
| Nieuw   | `data_extraction_rules.xml` | `android:dataExtractionRules` | 12 en hoger    | Aparte regels voor `cloud-backup` (Google Drive) en `device-transfer` (van toestel naar toestel) |

Elke regel noemt een **domein** en een **pad**:

| Wat wordt uitgesloten | Domein       | Pad                        |
|-----------------------|--------------|----------------------------|
| Het sessiebestand     | `file`       | `session.bin`              |
| De sleutelset         | `sharedpref` | `session_keyset_prefs.xml` |

### Waarom beide bestanden, en niet één

Dit is wat de code naar verwachting doet bij een teruggezet bestand (uit de code gelezen, niet getest):

| Wat er terugkomt op het nieuwe toestel      | Wat er gebeurt                                                                                                                                                                             | Herstelt vanzelf? |
|---------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------|
| Alleen het sessiebestand                    | Er komt een nieuwe sleutelset. Het oude bestand is met een andere sleutel versleuteld, dus de `ReplaceFileCorruptionHandler` maakt er een lege sessie van. De gebruiker is stil uitgelogd. | ✅ Ja             |
| De sleutelset (met of zonder sessiebestand) | De set staat er, maar de hoofdsleutel om hem te openen ontbreekt. `openKeyset` geeft `null`, en de app valt terug op `MemorySessionStore`. De sessie wordt dan nooit meer bewaard.         | ❌ Nee            |
| Geen van beide                              | Er is niets om te mislukken. **Dit is het doel.**                                                                                                                                          | ✅ n.v.t.         |

### De controle (28 november)

Na `./kotlin clean` en een nieuwe build liet `aapt2 dump xmltree` zien:

| Onderdeel                                          | Resultaat                                                                                                  |
|----------------------------------------------------|------------------------------------------------------------------------------------------------------------|
| Manifest, `application`-element                    | ✅ Heeft zowel `android:fullBackupContent` als `android:dataExtractionRules`                               |
| `backup_rules`                                     | ✅ Twee `exclude`-regels: `file` + `session.bin` en `sharedpref` + `session_keyset_prefs.xml`              |
| `data_extraction_rules`                            | ✅ Dezelfde twee regels onder zowel `cloud-backup` als `device-transfer`, dus vier regels                  |
| Echte back-up met terugzetten op een ander toestel | ❌ **Niet getest.** Het FTD zegt dat zelf ook, en jij schreef het in je PR onder "Bekend en geaccepteerd". |

📁 **Plek in de code.** `../../../android/res/xml/backup_rules.xml`, `android/res/xml/data_extraction_rules.xml` en
`android/src/AndroidManifest.xml`.

📚 **Bron.** Android-documentatie "Back up user data with Auto Backup".

---

## 8. Wat is een zelfondertekend certificaat? Waarom vertrouwt alleen de debug-build het?

### Zelfondertekend certificaat

Een certificaat dat door onszelf is ondertekend, en niet door een certificeringsinstantie die Android al vertrouwt. Je
maakt het met `keytool`. Android vertrouwt het niet vanzelf, dus de app moet het expliciet als vertrouwd opnemen.

### Wat zit er in welk bestand

| Bestand                                  | Bevat                                                  | Waar                | Geheim? |
|------------------------------------------|--------------------------------------------------------|---------------------|---------|
| `restpartijen.p12` (de **keystore**)     | De **privésleutel** en het certificaat                 | Alleen op de server | 🔒 Ja   |
| `restpartijen.crt` (het **certificaat**) | De openbare helft: "deze sleutel hoort bij deze namen" | Mag in de app       | 🌐 Nee  |

### Voor welke adressen geldt het?

Het is bedoeld voor `localhost` en `10.0.2.2` (FTD §12.1); in het certificaat staat ook `127.0.0.1`. Die namen zijn de
*Subject Alternative Name*. Een client controleert of het adres waarmee hij verbindt daarin staat.

| Adres                                              | In het certificaat | Werkt?    |
|----------------------------------------------------|--------------------|-----------|
| `10.0.2.2` (waarmee de emulator je laptop bereikt) | ✅                 | ✅        |
| `localhost`                                        | ✅                 | ✅        |
| `127.0.0.1`                                        | ✅                 | ✅        |
| Echte telefoon op een ander adres                  | ❌                 | ❌ (O-14) |

### Hoe `keytool` het maakt

```mermaid
flowchart LR
    A["1. Sleutelpaar maken<br/>RSA 2048"] --> B["2. Certificaat opstellen<br/>namen, geldigheid,<br/>openbare sleutel"]
    B --> C["3. Ondertekenen met de<br/>eigen privésleutel<br/>SHA-256"]
    C --> D[("4. Sleutel en certificaat samen in<br/>één bestand met wachtwoord<br/>minimaal 6 tekens")]
```

Je maakte het met een geldigheid van **365 dagen**.

### Waarom alleen de debug-build

In `network_security_config.xml` staat het certificaat als `.crt` onder `<debug-overrides>`. Android gebruikt dat deel
alleen als de app debuggable is.

| Build       | Vertrouwt het certificaat | Bereikt de API |
|-------------|---------------------------|----------------|
| **Debug**   | ✅ Ja                     | ✅ Ja          |
| **Release** | ❌ Nee                    | ❌ Nee         |

Dat is een bewuste keuze van Eva (12 november, FTD §11.3 en §19.1).

> 💡 **Algemene reden (niet uit het FTD).** Een release-build mag geen certificaat vertrouwen waarvan de sleutel op
> laptops van ontwikkelaars staat.

📁 **Plek in de code.** `../../../server/resources/application.yaml`, `android/res/xml/network_security_config.xml`,
`android/res/raw/restpartijen.crt` (nog te maken ⬜).

---

## 9. Waar staan de keystore en de wachtwoorden van de server, en waarom niet in Git?

### Waar

De instellingen komen uit de omgeving, net als `JWT_SECRET`:

| Variabele                 | Wat                                                                                              |
|---------------------------|--------------------------------------------------------------------------------------------------|
| `HTTPS_PORT`              | De https-poort (8443). Zonder deze variabele staat https uit en draait de server op alleen http. |
| `HTTPS_KEYSTORE_PATH`     | Het pad naar de keystore.                                                                        |
| `HTTPS_KEYSTORE_PASSWORD` | Het wachtwoord van de keystore.                                                                  |
| `HTTPS_KEY_PASSWORD`      | Het wachtwoord van de sleutel. Bij een `.p12`-bestand is dat hetzelfde wachtwoord.               |
| `HTTPS_KEY_ALIAS`         | De alias in de keystore. Optioneel, standaard `restpartijen`.                                    |

```text
Wat staat waar?

  .env.example + README   →  alleen de NAMEN van de variabelen
                             (uitgecommentarieerd, kopje "Https (optional)")
  Eigen omgeving          →  de WAARDEN
  Git-repository          →  de keystore zelf NIET (FTD §12.1)
```

**De keuze voor deze aanpak.** Ktor kan een https-connector zelf maken uit deze sleutels in `application.yaml`, met
`$?NAAM` voor een optionele waarde. Het FTD vraagt een `sslConnector` met een keystore en instellingen uit de omgeving,
en schrijft geen eigen code voor. Je hoefde daarom geen eigen functie te schrijven.

### Eén gedeelde keystore

Omdat de app alleen het `.crt` van dit ene certificaat vertrouwt, moeten Eva en Stefan **dezelfde keystore** gebruiken.
Je koos daarvoor.

| Afspraak                                                              |              |
|-----------------------------------------------------------------------|--------------|
| Het bestand en het wachtwoord gaan via **twee verschillende kanalen** | ✅           |
| Buiten git                                                            | ✅           |
| Naar een map buiten de projectmap                                     | ✅           |
| Bericht met de instructies naar Eva en Stefan                         | ✅ verstuurd |

### Waarom niet in Git

Wat eenmaal in Git staat, blijft in de geschiedenis, ook als je het later verwijdert. Een sleutel of wachtwoord in een
commit is dus **gelekt**. De ingeleverde zip mag ook geen `.env` bevatten (FTD §16.5). Daarom:

| Bestandstype                                        | In Git?                               | Waarom                        |
|-----------------------------------------------------|---------------------------------------|-------------------------------|
| `.jks`, `.p12`, `.pfx`, `.keystore`, `.key`, `.pem` | ❌ Genegeerd in `../../../.gitignore` | Sleutel- en keystorebestanden |
| `.crt`                                              | ✅ Niet genegeerd                     | Gaat in de app                |
| `.env`                                              | ❌ Niet in de ingeleverde zip         | FTD §16.5                     |

Gewoonte vóór elke commit:

- ✅ De keystore staat buiten de projectmap
- ✅ `git status` controleren
- ✅ Bestanden per stuk toevoegen

> 🚨 **Staat er toch een geheim in een commit?**
>
> 1. **Stop.**
> 2. **Meld het aan de groep.**
> 3. **Los het niet alleen op.**
>
> Een nieuwe commit die het weghaalt is niet genoeg: de keystore en de wachtwoorden gelden als gelekt, en het
> herschrijven van de geschiedenis raakt ieders branch.

---

## 10. Wat verandert er voor Eva en Stefan nu de API op https luistert?

### Wat het FTD zegt (§11.3 en §12.1)

| Onderwerp                                         | Nu                 | Na de overstap naar https                                                                                         |
|---------------------------------------------------|--------------------|-------------------------------------------------------------------------------------------------------------------|
| Server                                            | Een http-connector | Daarnaast een **https-connector**. De http-connector blijft voor de HTTP-client van IntelliJ en de demo-frontend. |
| App naar API                                      | `http`             | `https`. Het adres wijzigt van http naar https.                                                                   |
| `network_security_config.xml` (van Eva, E2 en E3) | Http staat aan     | Na W-A1 staat http nergens meer aan                                                                               |
| Certificaat in de app                             |                    | Vertrouwd, alleen in de debug-build                                                                               |
| Echte telefoon                                    |                    | Bereikt de laptop op een ander adres, en daarvoor geldt het certificaat niet (O-14)                               |
| Werkt het niet op de emulator                     |                    | Dan geldt de terugval uit §12.1 (R-A6)                                                                            |

### Wat het voor hen betekent in de praktijk

| Wat                                | Gevolg                                                                                                                    |
|------------------------------------|---------------------------------------------------------------------------------------------------------------------------|
| **Server starten**                 | Start zonder aanpassing nog gewoon op http, want https staat uit zonder `HTTPS_PORT`.                                     |
| **Zodra de app op https overgaat** | Ze hebben de gedeelde keystore en de vijf `HTTPS_`-variabelen nodig, anders bereikt hun app de API niet.                  |
| **Adres en poort van de app**      | `ApiConfig.BASE_URL` wordt `https://10.0.2.2:8443/api/v1/`. Tests die hun URL uit `ApiConfig` opbouwen, blijven kloppen.  |
| **Toestel met `targetSdk` 37**     | Android blokkeert het lokale netwerk (ook `10.0.2.2`) zonder toestemming. Eva's PR heeft daarvoor een toestemmingsscherm. |
| **Release-build**                  | Vertrouwt het certificaat niet. Dat is bewust.                                                                            |

> ⚠️ Zonder die lokale-netwerktoestemming krijg je een **timeout**, geen certificaatfout (FTD §11.4).

---

## 11. Wat is nog niet gebouwd voor de vingerafdruk, en waarom wordt dat een eigen sleutel naast Tink?

### Nog niet gebouwd of getest (US-14, FTD §16.3 en O-7)

**Alles:**

| Status | Onderdeel                                                                                                                                                                                     |
|--------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| ❌     | Een eigen sleutel in de Android Keystore, die bij elk gebruik een vingerafdruk eist (`setUserAuthenticationRequired(true)`, tijdvenster 0) en ongeldig wordt als er een vingerafdruk bij komt |
| ❌     | Het gebruik van die sleutel via een `CryptoObject` in `BiometricPrompt`                                                                                                                       |
| ❌     | Het tweede, met de vingerafdruk beveiligde token naast de gewone opslag                                                                                                                       |
| ❌     | Het wissen daarvan bij een `401`: het wissen van de sessie moet dat tweede token ook verwijderen                                                                                              |

### Waarom een eigen sleutel

```mermaid
flowchart LR
    B["BiometricPrompt"] --> C["CryptoObject"]
    C --> D["heeft een Cipher nodig<br/>die bij een sleutel in<br/>de Keystore hoort"]
    D --> E{"Wie maakt Cipher en sleutel?"}
    E -- " Tink<br/>maakt ze zelf " --> F["❌ Past niet"]
    E -- " Eigen sleutel<br/>in de Keystore " --> G["✅ Past"]
```

Via Tink kan het niet: Tink maakt zijn sleutel en zijn `Cipher` zelf, en een `CryptoObject` heeft een `Cipher` nodig die
bij de sleutel in de Keystore hoort (FTD §16.3, met de bron van Tink).

|                         |                                                                           |
|-------------------------|---------------------------------------------------------------------------|
| **Wie besloot**         | Eva (12 november), door jou bevestigd (14 november)                       |
| **Wat blijft de basis** | De opslag zonder vingerafdruk. Die blijft staan als US-14 vervalt (R-A5). |

📁 **Plek in de code.** Nog geen. Wel `BiometricPrompt.PromptInfo.Builder` als voorbeeld voor het Builder-pattern.

---

## 12. Hoe zet `formatPrice` centen om naar tekst, en waarom volgt de notatie de taal van het toestel?

### Hoe

`formatPrice(cents: Long, languageTag: String)`

```mermaid
flowchart LR
    IN["cents: Long<br/>hele centen (A-25)"] --> E["euro's = cents / 100<br/>in groepen van drie cijfers"]
    IN --> C["centen = cents % 100<br/>opgevuld tot 2 cijfers<br/>5 cent wordt 05"]
    E --> T{"languageTag<br/>begint met en?"}
    C --> T
    T -- " ja " --> EN["€2.39"]
    T -- " nee " --> OT["€ 2,39"]
```

| Eigenschap | Keuze                                                                                   |
|------------|-----------------------------------------------------------------------------------------|
| Rekenen    | Met hele getallen, niet met een `Double`, want 3,49 kan een `Double` niet exact opslaan |
| Valuta     | Altijd de euro, ook in de Engelse interface (A-28)                                      |

### Notatie per taal

| Taal                          | Teken             | Decimaalteken | Duizendtallen | Voorbeeld |
|-------------------------------|-------------------|---------------|---------------|-----------|
| Begint met `en` (ook `en-US`) | `€` zonder spatie | punt          | komma         | `€2.39`   |
| Alle andere talen             | `€` met spatie    | komma         | punt          | `€ 2,39`  |

### Voorbeelden (volgens bovenstaande regels)

| `cents`  | Engels (`en`) | Andere talen (`nl`) |
|----------|---------------|---------------------|
| `239`    | `€2.39`       | `€ 2,39`            |
| `305`    | `€3.05`       | `€ 3,05`            |
| `123456` | `€1,234.56`   | `€ 1.234,56`        |

### Waarom de taal van het toestel

De prijs moet er uitzien zoals de gebruiker hem gewend is. Elke prijs in de app komt via **één plek**, dus alle prijzen
zien er hetzelfde uit (A-28). De taal komt als parameter binnen: de aanroeper (het scherm) geeft de taal van het toestel
mee. Zo blijft de functie **puur** en makkelijk te testen.

📁 **Plek in de code.** `../../../shared/src/nl/restpartijen/app/core/ui/PriceFormat.kt`. Tests: `PriceFormatTest`.
