---
onderwerp: antwoorden van Eva op de negen vragen van deel B van sessie 2 van de app (GB-1, GB-7)
tags: [werk-in-uitvoering, proftaak, periode-2, android, sessie-2, deel-b]
status: actueel
oorsprong: samenwerking-eva-en-claude
aangemaakt: 2026-12-04
gewijzigd: 2026-12-04
gerelateerd:
  - "draaiboek-sessie-2-android"
  - "takenlijst-sessie-2-android-eva-v2"
  - "FTD-restpartijen-android-app-v2_6"
  - "eva-proef-kotlin-toolchain-android"
  - "issue-96-logging"
  - "instructie-koin-modules"
---

# Antwoorden sessie 2 app — Eva

Dit zijn mijn antwoorden op de negen vragen voor Eva uit het draaiboek. Het is fase 8 van mijn takenlijst. In blok 2 van de sessie (5 december) leg ik elk antwoord uit en wijs ik de plek in de code aan. Voorlezen mag niet; deze notitie is om te oefenen en om terug te kijken.

De antwoorden komen uit mijn eigen uitleg, die Claude naast de code heeft gelegd. De regelnummers zijn op 4 december nagelopen tegen `main` (commit `37570f7`, na de merge van PR #144 en #146).

## Voortgang

- [x] 1. Waar wordt de `HttpClient` gemaakt, en waarom is er maar één?
- [x] 2. Wat doet `expectSuccess`, en wat zou er zonder gebeuren?
- [x] 3. Waarom 5 en 15 seconden? Wat ziet de gebruiker bij een time-out?
- [x] 4. Waar staat het adres van de server? Waarom `10.0.2.2` en niet `localhost`?
- [x] 5. Waarom vraagt de app toestemming voor het lokale netwerk? (Aangepast op 4 december: het draaiboek vraagt ook naar http naar `10.0.2.2`, maar sinds W-A1 staat http nergens meer aan. Https en het certificaat legt Lonneke uit, in haar vragen 8 en 10.)
- [x] 6. Wat logt de app, wat nooit, en waarom alleen in debug?
- [x] 7. Waarom is elke repository een interface? Waar worden euro's centen?
- [x] 8. Hoe meldt een ander een repository en ViewModel aan in Koin?
- [x] 9. Hoe draai je de coverage-meting, en waar staat het rapport?

---

## 1. Waar wordt de `HttpClient` gemaakt, en waarom is er maar één?

**In het kort.** De app heeft één onderdeel dat met de server praat: de `HttpClient`. Hoe die eruitziet, staat op één plek. Hij wordt op één andere plek één keer gemaakt. Daarna gebruikt de hele app diezelfde. Zo gelden overal dezelfde instellingen en regels.

### Waar: twee plekken

Het helpt om het te zien als een recept en het koken.

| | Wat | Waar in de code |
|---|---|---|
| **Het recept** | De functie `createHttpClient` beschrijft hoe de client eruitziet: het adres van de server, JSON, de time-outs, het token en het loggen | `core/network/CreateHttpClient.kt`, regel 33 |
| **Het koken** | Koin roept die functie aan en bewaart het resultaat | `core/CoreModule.kt`, regel 14 t/m 17 |

Een recept maakt zelf niets. Pas op de tweede plek ontstaat de client echt.

### Waarom het er één blijft: het woord `single`

De aanroep staat in een blok dat `single` heet. Daarmee zeg je tegen Koin: maak dit één keer, en geef daarna steeds hetzelfde terug. Had er `factory` gestaan, dan kreeg iedereen die erom vraagt een nieuwe (Koin, z.j.).

```mermaid
flowchart LR
    R["Het recept<br/>createHttpClient<br/>CreateHttpClient.kt"] --> K["Koin maakt hem één keer<br/>single in CoreModule.kt"]
    K --> C(["Eén client<br/>voor de hele app"])
    C --> P["Repository van Eva"]
    C --> S["Repository van Stefan"]
    C --> L["Repository van Lonneke"]
```

### Waarom wij er maar één willen

Zou elke repository een eigen client maken, dan heeft ieder eigen instellingen en eigen regels. De een wacht 5 seconden op de server, de ander 30. De een stuurt het token mee, de ander vergeet het. Met één client staat alles op één plek, en gedraagt elke aanroep naar de server zich hetzelfde (FTD §8.6).

Het voorkomt ook dubbele code: wat nu één keer geregeld is, had anders in elke repository opnieuw gestaan.

### De `ApiClient` eromheen

Een repository krijgt niet de `HttpClient` zelf, maar de `ApiClient`. Die zit eromheen (`core/network/ApiClient.kt`, regel 19 t/m 22). Dit was een voorstel van Stefan (Stepell, 2026), waar ik op 3 december mee akkoord ging; het wordt besluit A-34.

Het verschil, als een bezorgdienst:

- De **`HttpClient`** is de bezorger. Hij brengt het verzoek naar de server. Gaat er iets mis, dan krijg je een foutmelding die de app kan laten crashen als niemand haar opvangt.
- De **`ApiClient`** is de balie. Je geeft je verzoek daar af, en je krijgt altijd een bonnetje terug: "gelukt, hier is het antwoord" of "mislukt, om deze reden". Dat bonnetje heet `ApiResult`.

| | `HttpClient` | `ApiClient` |
|---|---|---|
| Van wie | Ktor, een library | Van ons |
| Wat het doet | Het verzoek versturen | Het verzoek doorgeven en van de uitkomst een `ApiResult` maken |
| Bij een fout | Gooit een exception | Geeft een `ApiResult` met de fout erin |
| Wie krijgt hem | Alleen de `ApiClient` | Elke repository, via Koin |

```mermaid
flowchart LR
    Repo["Repository"] -- "api.call { ... }" --> A["ApiClient<br/>de balie"]
    A --> H["HttpClient<br/>de bezorger"]
    H --> Srv[("Server")]
    Srv -. "antwoord of fout" .-> H
    H -. "antwoord of exception" .-> A
    A -. "altijd een ApiResult" .-> Repo
```

Waarom Stefan dit voorstelde: een repository kon eerst vergeten om de uitkomst om te zetten naar een `ApiResult`. Dan ging een fout van de server als exception door naar de ViewModel. Nu kan een repository de server alleen via de balie bereiken, dus vergeten kan niet meer. Koin kent daarom alleen de `ApiClient`; de `HttpClient` zit erin. Hij is `internal` en niet `private`, omdat `AppModuleTest` erop controleert dat een release-build geen logging heeft. Een repository gebruikt hem nooit rechtstreeks, altijd `call`.

De `ApiClient` vervangt de `HttpClient` niet. Alles uit het recept doet nog steeds zijn werk; er zit alleen een laag omheen.

### Aanwijzen in de sessie

1. `CreateHttpClient.kt`, regel 33: het recept.
2. `CoreModule.kt`, regel 14: het woord `single`.
3. `CoreModule.kt`, regel 16: de `ApiClient` die om de client heen wordt gezet.

### Let op

`ApiClient` staat sinds 4 december op `main`: de pull request van Stefan (#144) is gemerged, en mijn `ProductRepository` (#146) ook.

## 2. Wat doet `expectSuccess`, en wat zou er zonder gebeuren?

**In het kort.** `expectSuccess` zorgt dat Ktor alarm slaat zodra de server een fout terugstuurt, zoals een `404` of een `409`. Dat alarm vangt de `ApiClient` op, en die maakt er een `ApiResult` met de fout van. Zonder die regel slaat Ktor geen alarm: de fout komt binnen alsof het een goed antwoord is, de app probeert er een product van te maken, en dat mislukt op een plek waar niemand het opvangt.

In één zin: het zorgt dat elke fout van de server op één plek binnenkomt, waar wij haar opvangen.

De formulering hierboven heeft Claude op mijn verzoek uitgeschreven, nadat ik het zelf twee keer had geprobeerd.

### Twee stappen, twee onderdelen

Ik haalde deze twee eerst door elkaar. `expectSuccess` vangt niets op; het gooit alleen.

| Stap | Wie | Waar in de code |
|---|---|---|
| Een fout van de server wordt een exception | `expectSuccess = true` (Ktor, z.j.) | `core/network/CreateHttpClient.kt`, regel 83 |
| Die exception wordt opgevangen en wordt een `ApiResult.Failure` met een `ApiError.Http` | `apiCall`, aangeroepen door `ApiClient.call` | `core/network/ApiCall.kt`, regel 23 t/m 30 |

Wat eruit komt is nog geen tekst voor de gebruiker. Die tekst kiest daarna het deel van Stefan in `core/error/` (GB-2).

### Het beeld: de postkamer

De server stuurt een brief terug. Met `expectSuccess` kijkt de postkamer eerst op de envelop. Staat er "fout" op, dan gaat de brief naar de afdeling klachten (`apiCall`). Zonder die controle gaat elke brief naar de afdeling bestellingen, en die weet niet wat ze met een klacht aan moet.

### Met en zonder

```mermaid
flowchart TD
    S["Server antwoordt 404<br/>met code, message, field"] --> Q{"expectSuccess?"}
    Q -- "aan" --> E["Ktor gooit een<br/>ResponseException"]
    E --> C["apiCall vangt haar op"]
    C --> F(["ApiResult.Failure<br/>de gebruiker ziet een melding"])
    Q -- "uit" --> N["Ktor gooit niets<br/>het antwoord gaat door"]
    N --> B["De repository leest de<br/>foutbody als product"]
    B --> X["Dat mislukt:<br/>een conversiefout"]
    X --> D(["apiCall vangt die niet op<br/>de app kan crashen"])
```

| Stap | Met `expectSuccess` | Zonder |
|---|---|---|
| Server antwoordt `404` | Ktor gooit een `ResponseException` | Ktor gooit niets; het antwoord gaat door alsof het goed is |
| De repository leest de body | Komt hier niet | Mislukt: de foutbody past niet in een product |
| `apiCall` | Vangt de exception en maakt er `ApiError.Http(404, …)` van | Vangt alleen `ResponseException` en `IOException`; de conversiefout gaat erdoorheen |
| Resultaat | Een nette `ApiResult.Failure` | De exception bereikt de ViewModel; vangt die haar niet, dan crasht de app. De status `404` is ook verloren |

De kolom "Zonder" is uit de code gelezen, niet apart gedraaid. Mijn eigen bewijs is de controle van E7 (4 december): met `expectSuccess` uit faalden veertien tests, waaronder `givesAFailureForAnUnknownBarcode`.

### Aanwijzen in de sessie

1. `CreateHttpClient.kt`, regel 83: `expectSuccess = true`.
2. `ApiCall.kt`, regel 23: de `catch` die het alarm opvangt.
3. `ApiCall.kt`, regel 30: de `ApiResult.Failure` die eruit komt.

---

## 3. Waarom 5 seconden voor verbinden en 15 voor het hele request? Wat ziet de gebruiker bij een time-out?

**In het kort.** Verbinden is de lijn openzetten, het hele request is alles van verzenden tot ontvangen. Lukt verbinden niet binnen 5 seconden, dan is de server er niet, en dat melden wij snel. Is er wel verbinding, dan mag de server even werken, tot maximaal 15 seconden. Daarna krijgt de gebruiker een melding met "Opnieuw".

### Twee getallen, twee vragen

| | Vraag die het beantwoordt | Als het te lang duurt |
|---|---|---|
| **Verbinden, 5 seconden** | Is de server er überhaupt? | Hij is onbereikbaar: geen netwerk, server uit of een verkeerd adres. Langer wachten helpt niet. |
| **Hele request, 15 seconden** | Komt het antwoord nog? | De server is er wel, maar is bezig of het antwoord is groot. Even wachten heeft dan zin. |

```mermaid
flowchart LR
    A(["Verzoek start"]) --> B{"Verbinding<br/>binnen 5 s?"}
    B -- "nee" --> T["Time-out"]
    B -- "ja" --> C{"Antwoord compleet<br/>binnen 15 s vanaf de start?"}
    C -- "nee" --> T
    C -- "ja" --> OK(["Antwoord"])
    T --> N["ApiError.Network"]
    N --> M(["Melding met 'Opnieuw'"])
```

### Waarom deze getallen

- **De 5** komt uit het FTD: in het scenario "Geen netwerk" toont de app binnen 5 seconden een melding en crasht zij niet (FTD §8.7, mijn besluit van 12 november).
- **De 15** komt uit mijn proef met de Kotlin-toolchain; daar stond het nog op 10 seconden verbinden en 15 totaal.
- **Waarom 15 groter is dan 5:** een server die er niet is, antwoordt na 30 seconden ook niet. Een server die er wel is, kan een paar seconden nodig hebben. Met allebei 5 breek je verzoeken af die gelukt waren. Met allebei 15 wacht de gebruiker zonder netwerk drie keer zo lang. Dit is een redenering van Claude; het FTD geeft voor de 15 geen aparte reden.

### Waarom ik de standaard niet kon laten staan

Ik heb de getallen zelf ingesteld, omdat de standaard te lang duurt en de gebruiker dan niet weet waar hij aan toe is. Nagekeken op 4 december:

| Laag | Standaard |
|---|---|
| Ktor `HttpTimeout` | Geen: alle drie de time-outs zijn `null`, de engine bepaalt het (JetBrains, z.j.-a) |
| OkHttp, verbinden | 10 seconden (Square, z.j.) |
| OkHttp, lezen en schrijven | Elk 10 seconden, per losse actie (Square, z.j.) |
| OkHttp, de hele aanroep | 0, en dat betekent geen grens (Square, z.j.) |

Verbinden hangt dus niet eeuwig, maar 10 seconden is te lang voor de 5 uit het FTD. Voor het hele request is er standaard geen grens; mijn 15 seconden zet daar een plafond op.

Niet nagekeken: of Ktor de standaarden van OkHttp ongemoeid laat zonder `HttpTimeout`, en welke versie van OkHttp bij Ktor 3.6.0 hoort. De broncode van Ktor is van `main`, de documentatie van OkHttp van 5.x. Een advies van Android Developers over time-outs heb ik niet teruggevonden en noem ik daarom niet.

### Wat de gebruiker ziet

Een time-out heeft geen statuscode en komt dus niet binnen via `expectSuccess`. Hij is een `IOException`, en `apiCall` maakt er een `ApiError.Network` van. De tekst op het scherm, een melding met "Opnieuw", is het deel van Stefan (GB-2): `core/error/ErrorMessage.kt`, regel 30, koppelt `ApiError.Network` aan de tekst `error_network`.

### Aanwijzen in de sessie

1. `CreateHttpClient.kt`, regel 46 t/m 49: de twee time-outs.
2. `ApiCall.kt`, regel 31 t/m 33: de `catch` die een time-out omzet naar `ApiError.Network`.
3. `core/error/ErrorMessage.kt`, regel 30: de tekst bij `ApiError.Network` (van Stefan).
4. FTD §8.7, scenario "Geen netwerk": de reden voor de 5.

### Let op

De `MockEngine` ondersteunt de time-out voor verbinden niet (JetBrains, z.j.-b). De 5 seconden zijn dus alleen op de emulator aan te tonen, niet met een unit test.

---

## 4. Waar staat het adres van de server? Waarom `10.0.2.2` en niet `localhost`?

**In het kort.** Het adres staat op één plek, in `ApiConfig`. `localhost` betekent "ikzelf". In de app is dat de emulator, en daar draait geen server. De server draait op mijn laptop. `10.0.2.2` is het adres waarmee de emulator naar de laptop wijst.

### Waar: één plek

| Wat | Waar in de code |
|---|---|
| Het adres zelf: `HOST = "10.0.2.2"` | `core/network/ApiConfig.kt`, regel 13 |
| Het volledige adres, opgebouwd uit `HOST` en de poort: `BASE_URL` | `core/network/ApiConfig.kt`, regel 21 |

`BASE_URL` gebruikt `HOST` en schrijft het adres niet nog een keer uit. Daardoor geeft zoeken op `10.0.2.2` in `../../../shared` één treffer; dat is de controle van E2 uit het draaiboek.

### Waarom op één plek

Wil ik de app op een echte telefoon draaien, dan verandert het adres. Stond het in elke repository, dan moest het overal veranderen. Nu alleen hier (FTD §11.1).

Een eerlijke kanttekening: het is wel één plek, maar ik moet de code aanpassen en opnieuw bouwen. De toolchain kan geen waarde per omgeving instellen (O-14), en een telefoon heeft ook een certificaat nodig dat voor dat andere adres geldt.

### Waarom niet `localhost`

Ik dacht eerst dat `localhost` al bezet was door de server. Dat klopt niet. `localhost` is als het woord "thuis": het is niet bezet, het wijst voor iedereen naar een andere plek. Op elk apparaat betekent het "ikzelf".

| Waar je het typt | Wat `localhost` (`127.0.0.1`) betekent | Draait daar de server? |
|---|---|---|
| In de browser op de laptop | De laptop | Ja |
| In de app op de emulator | De emulator zelf | Nee |

De emulator is een eigen apparaat op een eigen netwerkje. Om vanuit dat netwerkje naar de laptop te wijzen is er een apart adres (Android Developers, z.j.):

| Adres | Wat het is |
|---|---|
| `127.0.0.1` | De emulator zelf |
| `10.0.2.15` of `10.0.2.16` | Het adres van de emulator in zijn eigen netwerkje |
| `10.0.2.2` | De laptop waar de emulator op draait |

```mermaid
flowchart LR
    subgraph Laptop
        Srv[("Server<br/>luistert op localhost")]
        subgraph Emulator
            App["App"]
        end
    end
    App -- "localhost: komt bij de emulator zelf uit, daar is geen server" --> App
    App -- "10.0.2.2: wijst naar de laptop" --> Srv
```

### Aanwijzen in de sessie

1. `ApiConfig.kt`, regel 13: `HOST`.
2. `ApiConfig.kt`, regel 21: `BASE_URL`, opgebouwd uit `HOST`.

---

## 5. Waarom vraagt de app toestemming voor het lokale netwerk?

De vraag in het draaiboek gaat ook over http naar `10.0.2.2`. Dat deel is vervallen: sinds W-A1 staat http nergens meer aan. Https en het certificaat legt Lonneke uit, in haar vragen 8 en 10.

**In het kort.** Vanaf Android 17 blokkeert Android het lokale netwerk tot de gebruiker toestemming geeft. Het adres van onze server, `10.0.2.2`, valt daaronder. Zonder toestemming krijgt de app niets terug. Daarom heb ik toestemmingsregels ingebouwd: Android vraagt maximaal twee keer, ik leg ertussen uit waarom, en na een tweede weigering zeg ik waar de gebruiker het zelf kan aanzetten. Met "Niet nu" komt de vraag een volgende keer terug.

### Waarom dit onze app raakt

- De regel is van Android zelf en geldt vanaf Android 17, in de code `targetSdk` 37 (FTD §11.4). De permissie heet `ACCESS_LOCAL_NETWORK`.
- Zonder toestemming geeft Android geen foutmelding. De aanroep krijgt een time-out op het verbinden, ook als de server gewoon draait. Voor de app ziet dat er hetzelfde uit als een server die uit staat.
- Dat `10.0.2.2` als lokaal netwerk telt, staat niet letterlijk in de documentatie. Ik heb het gemeten in de proef: toestemming ingetrokken gaf de time-out, toestemming gegeven gaf de lijst (proef met de Kotlin-toolchain).
- Op Android 16 en lager bestaat de permissie niet; daar vraagt de app niets.

### Wat de gebruiker ziet

De vaste regel uit het FTD (FTD §15) heeft vier stappen. De eerste die past, wint.

| Situatie | Wat de gebruiker ziet | Stap in de code |
|---|---|---|
| Toestemming gegeven, of "Niet nu" gekozen | De app zelf | `ShowApp` |
| Eén keer geweigerd | Mijn uitlegscherm, met "Opnieuw vragen" en "Niet nu" | `ExplainAndAskAgain` |
| Nog niet gevraagd | Het venster van Android | `AskSystem` |
| Opnieuw geweigerd | Mijn scherm dat zegt waar je het zelf aanzet, met "Niet nu" | `ExplainWhereToTurnOn` |

```mermaid
flowchart TD
    A(["App start op Android 17"]) --> B["Venster van Android<br/>eerste vraag"]
    B -- "toestaan" --> OK(["De app"])
    B -- "weigeren" --> C["Uitlegscherm<br/>waarom de app dit nodig heeft"]
    C -- "Opnieuw vragen" --> D["Venster van Android<br/>tweede vraag"]
    C -- "Niet nu" --> NN(["De app, zonder netwerk<br/>volgende keer vraagt hij opnieuw"])
    D -- "toestaan" --> OK
    D -- "weigeren" --> E["Scherm: waar je het<br/>zelf aanzet"]
    E -- "Niet nu" --> NN
    E -- "aangezet in de instellingen<br/>en terug naar de app" --> OK
```

Let op de volgorde: de eerste keer komt meteen het venster van Android. Mijn uitleg komt pas na de eerste weigering, vóór de tweede vraag. Ik zei het eerst andersom.

### Waarom zo

- **Android vraagt maximaal twee keer.** Daarna toont het zijn venster niet meer. Daarom heeft het laatste scherm geen knop "Opnieuw vragen" en zegt het waar de gebruiker het zelf aanzet. Dit staat zo in de comment in de code; in de documentatie van Android heb ik het op 4 december niet nagekeken.
- **"Niet nu" blokkeert de app nooit.** De gebruiker komt gewoon binnen. De schermen tonen dan de netwerkfout met "Opnieuw": geen toestemming geeft een time-out, en die wordt `ApiError.Network` (zie vraag 3).
- **"Niet nu" komt terug.** De keuze wordt alleen onthouden zolang de app draait. Voor Android telt het niet als weigering.
- **Terug uit de instellingen.** Komt de gebruiker terug in de app, dan kijkt de app opnieuw en gaat hij vanzelf open.

### Aanwijzen in de sessie

1. `../../../android/src/AndroidManifest.xml`, regel 7: de permissie.
2. `core/permission/PermissionRule.kt`, regel 45 t/m 56: de vaste regel, vier stappen.
3. `core/permission/LocalNetworkPermissionGate.kt` (in `src@android/`), regel 92 t/m 112: wat er per stap op het scherm komt.

---

## 6. Wat logt de app, wat nooit, en waarom alleen in debug?

**In het kort.** De app logt bij elk verzoek de methode, het adres en de statuscode, en bij een fout ook de melding van de server. Headers en bodies logt hij nooit, dus het token en het wachtwoord komen er niet in. Dat is alleen in debug: bij het opstarten vraagt de app aan Android of hij debuggable is. Alleen dan laadt Koin de module met de logger. Een release-build heeft dus geen logger en logt niets.

De formulering hierboven heeft Claude op mijn verzoek uitgeschreven. Mijn eigen antwoord had de reden en de eerste plek goed; de inhoud van de logregel en de keten kwamen uit de code.

### Waarom alleen in debug

Om in productie zo min mogelijk prijs te geven. Een token of wachtwoord in een log is een lek (FTD §16.6). De keuzes staan uitgewerkt in issue #96.

### Wat wel en wat niet

| | Wat | Waar in de code |
|---|---|---|
| **Wel, bij elk verzoek** | Methode, URL en statuscode, ook als het goed gaat | `core/network/CreateHttpClient.kt`, regel 62 t/m 68 (`LogLevel.INFO`) |
| **Wel, alleen bij een fout** | De statuscode met de `message` van de server | `core/network/ApiCall.kt`, regel 29 |
| **Nooit** | Headers: daar staat het token in | Niveau `INFO` logt geen headers |
| **Nooit** | Bodies: daar staan gebruikersnaam en wachtwoord in bij het inloggen | Niveau `INFO` logt geen bodies |

Als vangnet wordt de `Authorization`-header ook gemaskeerd, voor het geval iemand het logniveau later hoger zet (`CreateHttpClient.kt`, regel 73).

Ik zei eerst dat ook klassenamen nooit in een log komen. Dat klopt niet: de sessiecode logt bij een fout de naam van de foutklasse. Het gaat om gegevens van gebruikers, niet om klassenamen.

### Hoe de app weet dat hij debug is

Met `-v release` bouw ik een release. De app zelf moet bij het opstarten nog ontdekken wat hij is.

```mermaid
flowchart TD
    A(["App start"]) --> B{"FLAG_DEBUGGABLE?<br/>RestpartijenApplication.kt"}
    B -- "ja: debug" --> C["Koin laadt de debugModule<br/>daarin zit de logger"]
    B -- "nee: release" --> D["Koin laadt de debugModule niet<br/>er is geen logger"]
    C --> E["coreModule krijgt een logger"]
    D --> F["coreModule krijgt null"]
    E --> G(["createHttpClient installeert logging"])
    F --> H(["createHttpClient installeert niets<br/>de app logt niets"])
```

| Stap | Wat                                                                           | Waar in de code                                                                           |
| ---- | ----------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| 1    | De app vraagt aan Android: ben ik debuggable?                                 | `android/src/.../RestpartijenApplication.kt`, regel 16                                    |
| 2    | Alleen dan laadt Koin de `debugModule`, met daarin de logger                  | `RestpartijenApplication.kt`, regel 29, en `DebugModule.kt` (in `src@android/`), regel 17 |
| 3    | `coreModule` vraagt om een logger met `getOrNull()`; in release is dat `null` | `core/CoreModule.kt`, regel 15                                                            |
| 4    | `createHttpClient` installeert logging alleen als er een logger is            | `core/network/CreateHttpClient.kt`, regel 62                                              |

Een release-build heeft de logger dus niet uitgezet; hij heeft hem niet. Er valt niets per ongeluk aan te zetten.

### Aanwijzen in de sessie

1. `RestpartijenApplication.kt`, regel 16 en 29: de controle en het laden van de `debugModule`.
2. `DebugModule.kt`, regel 17: de logger.
3. `CreateHttpClient.kt`, regel 62 t/m 73: logging alleen met een logger, op niveau `INFO`, met het vangnet voor `Authorization`.

---

## 7. Waarom is elke repository een interface? Waar worden euro's centen, en waarom maar op één plek?

**In het kort.** Een repository is een interface, zodat een ViewModel in een test een nepversie kan krijgen in plaats van de echte, en zodat je een scherm kunt bouwen voordat de echte repository af is. De API stuurt bedragen in euro's. De repository rekent ze één keer om naar centen, met afronden, omdat een kommagetal bedragen niet precies kan bewaren. Daarna rekent de hele app met centen.

De formulering hierboven heeft Claude op mijn verzoek uitgeschreven. Mijn eigen antwoord: een interface is een belofte van wat er kan, die ergens vervuld wordt, en het omrekenen hoort bij de DTO en het model.

### Waarom een interface

Een interface is een belofte: dit kan een repository. Wie de belofte vervult, staat er los van. Een ViewModel kent alleen de belofte, niet de klasse erachter (FTD §8.2).

| Wie | Krijgt | Waarom |
|---|---|---|
| De app | `KtorProductRepository` | Praat echt met de API |
| Een test van een ViewModel | Een nepversie (fake) | Geeft direct een vast antwoord, zonder server |

```mermaid
flowchart TD
    VM["ViewModel<br/>kent alleen de belofte"] --> I{{"ProductRepository<br/>de interface"}}
    I -. "in de app" .-> K["KtorProductRepository<br/>praat met de API"]
    I -. "in een test" .-> F["Een nepversie<br/>vast antwoord, geen netwerk"]
```

Zonder interface heeft elke test van een ViewModel de echte repository nodig, en dus een `HttpClient` en een nagebootste server. Dan test je twee dingen tegelijk, en weet je bij een rode test niet welke van de twee stuk is.

Het tweede voordeel: je kunt een scherm bouwen voordat de echte repository bestaat. Het voorbeeldscherm van de startsessie draait op `FakeExampleRepository`. In blok 5 van de sessie komt daar de echte versie voor in de plaats, zonder dat het scherm of de ViewModel verandert.

### Waar euro's centen worden

In de repository, op het moment dat de DTO een model wordt (FTD §11.1). Niet in de DTO zelf, zoals ik eerst zei: de DTO blijft een exacte kopie van de JSON.

|                                 | Wat                                                                         | Type          |
| ------------------------------- | --------------------------------------------------------------------------- | ------------- |
| De DTO                          | Het bedrag zoals de API het stuurt, in euro's                               | `Double`      |
| Het omzetten van DTO naar model | Hier wordt omgerekend, één keer, met afronden naar de dichtstbijzijnde cent |               |
| Het model                       | Het bedrag in centen                                                        | `Long` (A-25) |

Op `main` is deze omrekening op 4 december nog niet gebouwd. In `../../../shared/src` staan alleen `formatPrice` van Lonneke (centen naar tekst) en `reservedPriceInCents` in het model van een reservering. Ik kan de plek dus uitleggen, maar nog niet aanwijzen.

### Waarom omrekenen, en waarom op één plek

Een `Double` kan bedragen als 0,10 niet precies bewaren. Het voorbeeld uit het FTD, bewezen met een test in mijn proef van 12 november: `0,29 × 100` is als `Double` 28,999999999999996. Afkappen geeft 28 cent in plaats van 29. Daarom wordt er afgerond.

Op één plek, omdat:

- de hele app daarna alleen nog met centen in een `Long` rekent, en dat is exact. De onnauwkeurigheid komt niet verder dan de repository;
- anders het ene scherm kan afronden en het andere afkappen. Dan toont één scherm 29 cent en een ander 28 voor hetzelfde product.

### Aanwijzen in de sessie

1. `product/data/ProductRepository.kt`, regel 6: de interface.
2. `product/data/KtorProductRepository.kt`, regel 9: de echte versie.
3. `example/data/FakeExampleRepository.kt`: een nepversie.
4. De omrekening naar centen: nog geen plek in de code; FTD §11.1.

---

## 8. Hoe meldt een ander een eigen repository en ViewModel aan in Koin?

**In het kort.** Je meldt een repository en een ViewModel aan in de module van je eigen feature. Daardoor werkt ieder in een eigen bestand en krijgen wij geen merge-conflicten. Android-code staat in een aparte `platformModule`, omdat gedeelde code de Android-code niet kan zien. Vergeet je het aanmelden, dan kan Koin het onderdeel niet maken: de test `AppModuleTest` wordt rood, of de app crasht zodra het scherm opent.

Dit antwoord heeft Claude op mijn verzoek uitgeschreven, uit mijn eigen instructie over Koin-modules van 15 november en de code op `main`.

### Hoe je aanmeldt

In de module van je eigen feature. Het voorbeeld van de startsessie (`example/ExampleModule.kt`, regel 14 en 15):

| Wat | Hoe | Betekenis |
|---|---|---|
| Een repository | `single<Interface> { Implementatie(get()) }` | Eén exemplaar voor de hele app, opgevraagd via de interface |
| Een ViewModel | `viewModel { MijnViewModel(get()) }` | Een ViewModel die Koin maakt |
| `get()` | | Koin zoekt zelf op wat het onderdeel nodig heeft |

### De opbouw

```mermaid
flowchart TD
    Start["RestpartijenApplication<br/>start Koin met koinModules"] --> App["appModule<br/>gedeelde code, in src/"]
    Start --> Plat["platformModule<br/>Android-code, in src@android/"]
    App --> Core["coreModule"]
    App --> Prod["productModule<br/>Eva"]
    App --> Res["reservationModule<br/>Stefan"]
    App --> Sec["securityModule en pricingModule<br/>Lonneke"]
    Plat --> CoreP["corePlatformModule"]
    Plat --> ProdP["productPlatformModule"]
    Plat --> Other["reservation- en<br/>securityPlatformModule"]
```

### Waarom zo

| Keuze | Reden | Waar in de code |
|---|---|---|
| Een module per feature | Ieder schrijft alleen in de eigen module. `AppModule.kt` verandert alleen als er een feature bijkomt, dus onze pull requests botsen niet (A-29) | `AppModule.kt`, regel 13 t/m 23 |
| Een aparte `platformModule` | Code in `src/` kan geen klasse uit `src@android/` zien. De gedeelde code kent alleen de interface; de Android-versie wordt in `src@android/` aangemeld | `PlatformModule.kt` (in `src@android/`), regel 13 t/m 21 |
| Strenge modus | Hetzelfde type twee keer aanmelden stopt de app bij het starten, in plaats van dat de laatste stil wint | `RestpartijenApplication.kt`, regel 25 |

### Wat er gebeurt als je het vergeet

- **Vraagt iets erom via een constructor**, dan wordt `AppModuleTest` rood met "Missing definition".
- **Wat de test niet ziet:** wat ontbreekt binnen de `{ }` van een definitie op een interface, en een feature-module die niet in `includes(...)` staat. Dat merk je pas als de app draait en het scherm opent. Start de app dus altijd even op de emulator na een nieuwe aanmelding.
- **Vraagt nog niets erom, dan merk je niets.** Voorbeeld uit mijn eigen code: `productModule` is op 4 december nog leeg (`product/ProductModule.kt`, regel 6), dus `KtorProductRepository` is niet aangemeld. Geen test is rood, omdat nog geen ViewModel de repository nodig heeft.

### Aanwijzen in de sessie

1. `example/ExampleModule.kt`, regel 14 en 15: een repository en een ViewModel aanmelden.
2. `AppModule.kt`, regel 13 t/m 23: alle feature-modules bij elkaar.
3. `PlatformModule.kt`, regel 13 t/m 21 en regel 29: de Android-modules en de lijst `koinModules`.
4. `../../../shared/test/nl/restpartijen/app/AppModuleTest.kt`: de controle.

---

## 9. Hoe draai je de coverage-meting, en waar staat het rapport?

**In het kort.** Je draait `./coverage-shared.sh` vanuit de hoofdmap, op Windows `coverage-shared.bat`. Het rapport staat in `../../../build/coverage/shared/index.html`. De JaCoCo-plugin van de server werkt niet voor `shared`, omdat de toolchain Maven-plugins alleen draait voor JVM-modules, en `shared` is een multiplatform-library. Daarom hebben wij een eigen script.

Dit antwoord heeft Claude op mijn verzoek uitgeschreven, uit mijn eigen uitleg in de repo: `../uitleg-coverage-shared.md`.

### Draaien en vinden

| | Linux en macOS | Windows |
|---|---|---|
| Draaien, vanuit de hoofdmap | `./coverage-shared.sh` | `coverage-shared.bat` |
| Het rapport | `../../../build/coverage/shared/index.html` | `build\coverage\shared\index.html` |

Het script draait alle tests van `shared` met de JaCoCo-agent erbij en maakt daarna het rapport. Faalt een test, dan stopt het en blijft het oude rapport staan.

### Waarom een eigen script

De server meet zijn dekking met de JaCoCo-plugin. De Kotlin Toolchain draait Maven-plugins alleen voor JVM-modules, en `shared` is een `kmp/lib`. De plugin werkt daar dus niet (FTD §9, GB-7).

### Het rapport lezen

- **De eerste kolom "Cov." is niet de regeldekking.** Dat is de dekking van instructies. De regeldekking reken je zelf uit: (Lines − Missed) ÷ Lines. Voorbeeld van 29 november, package `core.network`: 48 regels, 1 gemist, dus 47 ÷ 48 = 98%.
- **Kijk per klasse, niet naar het totaal.** De drempel van 80% geldt voor ViewModels en repository's (NFR-A3, FTD §14). Het totaal telt ook schermen en het thema mee, en die hebben geen unit tests.
- **Kleuren in de broncode:** groen is getest, geel is deels getest, rood is niet getest.

### Aanwijzen in de sessie

1. `../../../coverage-shared.sh` en `coverage-shared.bat` in de hoofdmap.
2. `../../../build/coverage/shared/index.html`: het rapport.
3. `../uitleg-coverage-shared.md`: de uitleg.

### Let op

In de uitleg in de repo staat nog dat de `.bat` niet op Windows is getest. In mijn takenlijst is dat afgevinkt (fase 6). De uitleg loopt daar achter.

---

## Bronnen

- Android Developers. (z.j.). *Emulator networking addresses*. Geraadpleegd op 4 december 2026, van https://developer.android.com/studio/run/emulator-networking-address

- JetBrains. (z.j.-a). *HttpTimeout.kt* [Broncode]. GitHub. Geraadpleegd op 4 december 2026, van https://github.com/ktorio/ktor/blob/main/ktor-client/ktor-client-core/common/src/io/ktor/client/plugins/HttpTimeout.kt
- JetBrains. (z.j.-b). *Timeout*. Ktor. Geraadpleegd op 4 december 2026, van https://ktor.io/docs/client-timeout.html
- Koin. (z.j.). *Definitions* (versie 4.2.2). Geraadpleegd op 4 december 2026, van https://github.com/insertkoinio/koin/blob/4.2.2/docs/reference/koin-core/definitions.md
- Ktor. (z.j.). *Response validation*. Geraadpleegd op 4 december 2026, van https://ktor.io/docs/client-response-validation.html
- Square. (z.j.). *OkHttpClient.Builder* (5.x). Geraadpleegd op 4 december 2026 via een spiegel van de documentatie (lysine.dev); officiële plek: https://square.github.io/okhttp/5.x/okhttp/okhttp3/-ok-http-client/-builder/
- Stepell. (2026, 2 december). *Repository's kunnen de HttpClient aanroepen zonder omzetting naar ApiResult* (Issue #140). GitHub. https://github.com/renee77/restpartijen-api/issues/140
