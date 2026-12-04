---
onderwerp: naslagnotitie van Stefan over zijn twee design patterns, Adapter (zelf toegepast) en Facade (herkend in een library)
tags: [proftaak, periode-2, android, sessie-2, design-patterns]
status: concept
oorsprong: samenwerking-stefan-en-claude
aangemaakt: 2026-12-04
gerelateerd:
  - "[[takenlijst-sessie-2-android-stefan-v2]]"
  - "[[besluiten-ftd-app]]"
  - "[[FTD-restpartijen-android-app-v2_6]]"
---

# Design patterns van Stefan: Adapter en Facade

Het FTD vraagt per student twee design patterns, elk met een klassen- en een sequencediagram (A-15). Stefan koos in de startsessie Adapter (zelf toegepast) en Facade (herkend in een library). Dit is de naslag bij Phase 3b van de [[takenlijst-sessie-2-android-stefan-v2|takenlijst]] en issue #108.

De regelnummers gelden voor de stand van 4 december. `ApiClient` staat in PR #144 en is nog niet gemerged; de diagrammen tekenen de code zoals die na die merge is.

## Adapter: `ApiClient` en `apiCall` (zelf toegepast)

**Het probleem.** Ktor meldt een fout met een exceptie: een `ResponseException` bij een foutstatus (omdat `expectSuccess` aan staat) en een `IOException` als er geen antwoord komt. De rest van de app wil geen excepties, maar een `ApiResult`: `Success` of `Failure` met een `ApiError` (A-22). Een Adapter zet de interface van Ktor om naar de interface die de app verwacht.

### Rollen

| Rol | In onze code | Plek |
|---|---|---|
| Client | De repository's, bijvoorbeeld `KtorProductRepository` van Eva (#146) | `product/data/KtorProductRepository.kt` |
| Target | "Een aanroep geeft een `ApiResult` en gooit niet": `ApiResult` met `ApiError` | `core/network/ApiResult.kt:7`, `ApiError.kt:4` |
| Adapter | `ApiClient.call`, die het werk doorgeeft aan `apiCall` | `core/network/ApiClient.kt:19` en `:21`; `ApiCall.kt:21` |
| Adaptee | De `HttpClient` van Ktor, met `expectSuccess` | `core/network/CreateHttpClient.kt:83` |

Wat de Adapter per uitkomst doet (`ApiCall.kt`):
- Een goed antwoord wordt `ApiResult.Success` (`:22`).
- Een foutstatus (`ResponseException`) wordt `ApiError.Http` met de status, de melding en het veld uit het foutmodel (`:23`, `:38`–`:47`).
- Geen antwoord (`IOException`, zoals een time-out of een server die uit staat) wordt `ApiError.Network` (`:31`).

**Een object-adapter.** `ApiClient` houdt de `HttpClient` vast (compositie) en erft niet van Ktor. Dat is de object-adapter uit het boek. Eerst was de Adapter alleen de functie `apiCall` (#104): een functionele Adapter, zonder klasse. Met `ApiClient` (#140, #144) kan een repository de `HttpClient` niet meer zelf uit Koin halen, zodat niemand om de Adapter heen kan (A-34).

**Afwijking van het boek.** Er is geen apart Target-interface met een methode. Het doel is een vorm: elke aanroep geeft een `ApiResult` en gooit geen exceptie van Ktor. `ApiClient` is een gewone klasse; een interface ervoor was niet nodig, omdat tests de echte klasse gebruiken met een `MockEngine` (FTD §13).

**Wat geen Adapter is.** `toErrorMessage()` (#105) zet een `ApiError` om naar een tekst uit `strings.xml`. Dat is een mapping tussen twee eigen types, zonder library erachter die moet passen. Er is dus geen Adaptee.

### Klassendiagram

```mermaid
classDiagram
    direction LR
    class KtorProductRepository {
        <<Client>>
        +lookup(barcode) ApiResult~ProductLookup~
    }
    class ApiClient {
        <<Adapter>>
        ~client: HttpClient
        -logger: Logger?
        +call(request) ApiResult~T~
    }
    class HttpClient {
        <<Adaptee, Ktor>>
        +get(path) HttpResponse
        +post(path) HttpResponse
    }
    class ApiResult~T~ {
        <<Target, sealed>>
    }
    class Success~T~ {
        +data: T
    }
    class Failure {
        +error: ApiError
    }
    class ApiError {
        <<sealed>>
    }
    class Http {
        +status: Int
        +message: String
        +field: String?
    }
    class Network

    KtorProductRepository --> ApiClient : call { get(...) }
    ApiClient --> HttpClient : request()
    ApiClient ..> ApiResult : geeft terug
    ApiResult <|-- Success
    ApiResult <|-- Failure
    Failure --> ApiError
    ApiError <|-- Http
    ApiError <|-- Network
```

`~client` is `internal`: alleen `AppModuleTest` gebruikt hem, om te controleren dat een release-build niet logt.

### Sequencediagram: een `409` wordt een `Failure`

```mermaid
sequenceDiagram
    participant R as Repository (Client)
    participant A as ApiClient (Adapter)
    participant C as apiCall
    participant H as HttpClient (Adaptee)
    participant S as Server

    R->>A: call { post("reservations") }
    A->>C: apiCall(logger) { client.request() }
    C->>H: post("reservations")
    H->>S: POST /api/v1/reservations
    S-->>H: 409 met foutmodel
    H--xC: gooit ClientRequestException (expectSuccess)
    C->>C: toHttpError() leest ErrorResponseDto
    C-->>A: Failure(Http(409, message))
    A-->>R: ApiResult.Failure
```

Daarna kiest de ViewModel de tekst met `toErrorMessage()`: `error_conflict`. De hele keten staat in één test: `ServerErrorToTextTest` (#107).

### Meerwaarde

1. Zonder de Adapter moet elke repository zelf weten welke excepties Ktor gooit en hoe je ze afhandelt; nu staat die kennis op één plek.
2. Een vergeten `catch` kan de app niet meer laten crashen: elke uitkomst is een `ApiResult`, en een repository kan niet om `ApiClient` heen.
3. Verandert Ktor zijn excepties, of kiezen we een andere library, dan verandert alleen de Adapter, niet elke repository.

## Facade: `NavDisplay` van Navigation 3 (herkend in een library)

**Het probleem.** Navigeren tussen schermen bestaat uit een paar lastige deelsystemen: een back stack met de toestand van elk scherm, welke schermen samen zichtbaar zijn, de knop en het gebaar voor terug, en de animatie. Een Facade geeft één eenvoudige ingang tot zo'n heel deelsysteem.

### Rollen

| Rol | In onze code | Plek |
|---|---|---|
| Client | `AppNavigation` | `navigation/AppNavigation.kt:47` |
| Facade | `NavDisplay` (Navigation 3, versie 1.2.0) | `AppNavigation.kt:119` |
| Deelsysteem: entries en decorators | `rememberDecoratedNavEntries`, met de decorators voor saveable state en ViewModels | `AppNavigation.kt:94` |
| Deelsysteem: scenes | `rememberSceneState`, `SinglePaneSceneStrategy` | in de library |
| Deelsysteem: terug | `NavigationBackHandler`, ook predictive back | in de library |
| Deelsysteem: animatie | `AnimatedContent` | in de library |

Wij geven `NavDisplay` alleen de entries en `onBack = navigator::goBack` (`:121`, `:122`). Scenes, terug en animatie gebruiken we zonder er code voor te schrijven.

**Langs de Facade.** Voor de back stack per tab (Phase 2) roepen we `rememberDecoratedNavEntries` zelf aan, één keer per tab, omdat de eenvoudigste ingang van `NavDisplay` maar één back stack kent. Dat mag: een Facade biedt een eenvoudige ingang, maar verbiedt niet om een laag lager te werken.

**Verschil met Adapter.** Een Adapter laat iets passen op een interface die de client al verwacht. Een Facade maakt een nieuwe, eenvoudigere interface boven een heel deelsysteem.

### Klassendiagram

De blokken zijn composables, geen klassen; het diagram laat zien wie wie gebruikt.

```mermaid
classDiagram
    direction TB
    class AppNavigation {
        <<Client>>
    }
    class NavDisplay {
        <<Facade>>
        +NavDisplay(entries, onBack, modifier)
    }
    class rememberDecoratedNavEntries {
        <<Deelsysteem: entries en decorators>>
    }
    class SceneState {
        <<Deelsysteem: scenes>>
    }
    class NavigationBackHandler {
        <<Deelsysteem: terug>>
    }
    class AnimatedContent {
        <<Deelsysteem: animatie>>
    }
    class TabNavigator {
        +goBack()
    }

    AppNavigation --> NavDisplay : entries, onBack
    AppNavigation ..> rememberDecoratedNavEntries : per tab, langs de Facade
    AppNavigation --> TabNavigator
    NavDisplay --> SceneState
    NavDisplay --> NavigationBackHandler
    NavDisplay --> AnimatedContent
```

### Sequencediagram: terug met predictive back

Vereenvoudigd: alleen de stappen die laten zien wat de Facade voor ons doet.

```mermaid
sequenceDiagram
    actor G as Gebruiker
    participant B as NavigationBackHandler
    participant N as NavDisplay (Facade)
    participant AC as AnimatedContent
    participant AN as AppNavigation (Client)
    participant T as TabNavigator

    G->>B: begint terug te vegen
    B->>N: voortgang van het gebaar
    N->>AC: tekent het scherm eronder mee
    G->>B: laat los
    B->>N: terug bevestigd
    N->>AN: onBack()
    AN->>T: goBack()
    T->>T: haalt de bovenste route van de stapel
    N->>AC: animeert naar het scherm eronder
```

Breekt de gebruiker het gebaar af, dan zet `NavDisplay` alles terug en wordt `onBack()` niet aangeroepen.

### Meerwaarde

1. Zonder `NavDisplay` had ik zelf een back stack moeten bouwen, en de UI-state en de ViewModel van elk scherm in leven moeten houden en opruimen; K-A3 werkt juist omdat de ViewModel onder het inlogscherm blijft bestaan.
2. Terug opvangen, beslissen wat terug betekent, en vooral predictive back (twee schermen tegelijk tekenen, de voortgang animeren en bij afbreken alles terugzetten) is nu één regel: `onBack = navigator::goBack`.
3. Eva en Lonneke geven hun schermen alleen waarden en callbacks (A-23); zij hoeven niets te weten van stacks, decorators of terug.

## Bronnen

- Gamma, E., Helm, R., Johnson, R., & Vlissides, J. (1994). *Design patterns: Elements of reusable object-oriented software*. Addison-Wesley.
- JetBrains. (z.j.). *Navigation 3* (Compose Multiplatform, versie 1.2.0).
