---
onderwerp: antwoorden van Stefan op de tien vragen van deel B voor sessie 2 (GB-2, navigatie en foutafhandeling)
tags: [ proftaak, periode-2, android, sessie-2 ]
status: concept
oorsprong: samenwerking-stefan-en-claude
aangemaakt: 2026-12-05
gerelateerd:
  - "[[draaiboek-sessie-2-android]]"
  - "[[takenlijst-sessie-2-android-stefan-v2]]"
---

# Antwoorden sessie 2 — Stefan

De tien vragen voor Stefan uit [[draaiboek-sessie-2-android#Vragen voor Stefan|deel B]]. Per vraag eerst het antwoord in
één of twee zinnen, dan een tabel met de uitleg en de plek in de code naast elkaar. In blok 3 wijs ik de plek aan;
voorlezen mag niet.

De regelnummers gelden voor `main` op 5 december. Paden in de tabellen zijn relatief aan
`shared/src/nl/restpartijen/app/`, tenzij anders vermeld.

| #  | Onderwerp                                             | Kernwoorden                              |
|----|-------------------------------------------------------|------------------------------------------|
| 1  | Route, back stack en `NavDisplay`                     | `NavKey`, `data object`, `data class`    |
| 2  | De twee decorators                                    | saveable state, ViewModel per scherm     |
| 3  | Waar routes en schermen staan                         | `core.navigation`, `entryProvider`, A-23 |
| 4  | Van Ontdekken naar Productdetail                      | K-A1, callback met `productId`           |
| 5  | Wisselen van tab                                      | back stack per tab                       |
| 6  | `onBack` in plaats van de back stack                  | A-23                                     |
| 7  | Een `409` tot de tekst                                | `apiCall`, `toErrorMessage()`, §11.2     |
| 8  | Een time-out                                          | `IOException`, `ApiError.Network`        |
| 9  | De vier stappen van K-A3                              | `LoginRetry`, A-27                       |
| 10 | Bestanden voor een nieuw scherm en een nieuwe melding |                                          |

---

## 1. Wat is een route, wat is de back stack, en wat doet `NavDisplay`?

**Kort.** Een route is het adres van een scherm. De back stack is een stapel routes; de bovenste zie je. `NavDisplay`
maakt van de bovenste route een zichtbaar scherm.

| Onderdeel                 | Uitleg                                                                                                                                                                                                             | In de code                                                        |
|---------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------|
| Route                     | Een `NavKey`: een klein object dat zegt wélk scherm, met de gegevens die het nodig heeft.                                                                                                                          | `core/navigation/`                                                |
| Route zonder gegevens     | Een `data object`: er hoeft er maar één van te bestaan. `DiscoverRoute` heeft niets nodig.                                                                                                                         | `core/navigation/DiscoverRoute.kt:12`                             |
| Route met gegevens        | Een `data class` met parameters. `ProductDetailRoute` moet weten welk product, dus elk product is een eigen route.                                                                                                 | `core/navigation/ProductDetailRoute.kt:11`                        |
| `@Serializable`           | Op elke route, zodat Navigation 3 de back stack kan bewaren en die het draaien van het scherm overleeft.                                                                                                           | De regel boven elke route                                         |
| Back stack                | Een lijst routes. Wij hebben er één per tab, met de wortel van die tab als eerste route.                                                                                                                           | `navigation/AppNavigation.kt:51`: `rememberNavBackStack(it.root)` |
| Naar een scherm, en terug | `navigate` zet een route bovenop, `goBack` haalt de bovenste eraf.                                                                                                                                                 | `navigation/TabNavigator.kt:35` (`navigate`), `:40` (`goBack`)    |
| `NavDisplay`              | Krijgt de entries van de back stacks en `onBack`, en doet de rest: het bovenste scherm tonen, terug opvangen (ook predictive back) en de overgang animeren. Dat is een Facade: één ingang boven vier deelsystemen. | `navigation/AppNavigation.kt:128`                                 |

---

## 2. Waarom staan er twee decorators op `NavDisplay`? Wat gaat er mis zonder?

**Kort.** Ze bewaren de toestand van een scherm en zijn ViewModel terwijl het scherm op de stapel staat. Elke decorator
zorgt voor een andere soort toestand.

| Decorator                                      | Wat hij doet                                                                                                                                                                   | Zonder hem                                                                                                                 | In de code                        |
|------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------|-----------------------------------|
| `rememberSaveableStateHolderNavEntryDecorator` | Bewaart de UI-toestand van een scherm (`rememberSaveable`, zoals een scrollpositie of een half ingevuld formulier) als het van beeld gaat, en zet die terug als het terugkomt. | Die toestand is weg zodra je terugkomt.                                                                                    | `navigation/AppNavigation.kt:106` |
| `rememberViewModelStoreNavEntryDecorator`      | Geeft elk scherm op de stapel een eigen ViewModel. Die leeft zolang het scherm op de stapel staat en wordt opgeruimd als het eraf gaat.                                        | De ViewModel hoort bij de Activity: twee productschermen delen dezelfde ViewModel, en een ViewModel wordt nooit opgeruimd. | `navigation/AppNavigation.kt:107` |

| Waarom dit telt | Uitleg                                                                                                                                                                | In de code                                            |
|-----------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------|
| De proef van S1 | Het tijdelijke productscherm telt met twee tellers: één in een ViewModel en één met `rememberSaveable`. Zo zie je per decorator wat er verandert als je hem weghaalt. | `TemporaryScreens.kt`, `TemporaryProductDetailScreen` |
| Facade          | Zonder decorators moest ik zelf bijhouden welke toestand bij welk scherm hoort, en die bewaren, terugzetten en opruimen.                                              | `navigation/AppNavigation.kt:106`–`107`               |
| K-A3            | Werkt dankzij de tweede decorator: de ViewModel van het productscherm blijft bestaan terwijl het inlogscherm erbovenop staat (vraag 9).                               | `core/navigation/LoginRetry.kt`                       |

---

## 3. Waar staan de routes, en waar staat welk scherm bij welke route hoort? Waarom daar?

**Kort.** Alle routes staan in `core/navigation`, elk in een eigen bestand. De koppeling van route aan scherm staat in
de `entryProvider` in `AppNavigation.kt`, buiten `core`. Dat is besluit A-23.

| Wat                       | Waar                                                                                    | Waarom daar                                                                                                                                                                                                                                                | In de code                                                                                         |
|---------------------------|-----------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------|
| De routes                 | `core/navigation/`, één bestand per route                                               | Elke feature moet ze kunnen gebruiken, en een feature mag alleen `core` gebruiken, nooit een andere feature (FTD §8.3). Een eigen bestand per route voorkomt dat twee mensen in hetzelfde bestand werken.                                                  | `core/navigation/DiscoverRoute.kt`, `ProductDetailRoute.kt`, `LoginRoute.kt`, …                    |
| Route aan scherm koppelen | `navigation/AppNavigation.kt`, package `nl.restpartijen.app.navigation` (sinds PR #135) | Om te koppelen moet je alle schermen kennen, dus alle features. Dat mag `core` niet: dan hangt `core` af van de features, terwijl de features van `core` afhangen. `AppNavigation` is de enige plek die alle features kent, zoals `module()` op de server. | `navigation/AppNavigation.kt:65`: de `entryProvider`; per route een `entry<…>`, bijvoorbeeld `:69` |
| Callbacks naar navigatie  | De `entryProvider`                                                                      | Een scherm krijgt alleen waarden en callbacks, nooit de back stack (vraag 6). Hier wordt een callback een `navigate` of `goBack`.                                                                                                                          | `navigation/AppNavigation.kt:69`–`75`                                                              |

---

## 4. Een feature mag een andere feature niet gebruiken. Hoe komt Ontdekken dan bij Productdetail (K-A1)?

**Kort.** Ontdekken weet níet waar het heen gaat. Het meldt alleen "op dit product is getikt", met het `productId`. Pas
de lambda in de entry van Ontdekken, in `AppNavigation`, maakt daar een route van.

| Stap                                      | Uitleg                                                                                                                                     | In de code                                 |
|-------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------|
| 1. Ontdekken meldt een tik                | Via de callback `onProductClick: (Long) -> Unit`. Ontdekken kent zo alleen een `Long`, niet het scherm van Lonneke en niet de back stack.  | `TemporaryScreens.kt:101`                  |
| 2. `AppNavigation` maakt er een route van | De lambda in `entry<DiscoverRoute>` maakt van de tik `navigator.navigate(ProductDetailRoute(productId))`.                                  | `navigation/AppNavigation.kt:66`–`67`      |
| 3. Productdetail krijgt het `productId`   | Alleen het `productId`, niets anders (K-A1). De route staat in `core`, dus beide features gebruiken hem zonder elkaar te kennen (vraag 3). | `core/navigation/ProductDetailRoute.kt:11` |
| Voordeel                                  | Moet een tik later iets anders openen, dan verandert alleen `AppNavigation`, niet het scherm.                                              | `navigation/AppNavigation.kt:67`           |

---

## 5. Wat gebeurt er met de back stack als je van tab wisselt?

**Kort.** Niets. Elke tab heeft een eigen back stack, en wisselen verandert alleen welke tab actief is. Wissel je terug,
dan sta je weer waar je was. Dit is de recipe "multiple back stacks" van Navigation 3 (FTD §8.4).

| Situatie                       | Wat er gebeurt                                                                                                                                                                                   | In de code                           |
|--------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------|
| Bij de start                   | Elke tab krijgt meteen een eigen back stack, niet pas als je hem opent.                                                                                                                          | `navigation/AppNavigation.kt:51`     |
| Van tab wisselen               | `selectTab` verandert alleen de actieve tab; geen enkele stack verandert. Je staat na terugwisselen weer op hetzelfde scherm, bijvoorbeeld een product binnen Reserveringen.                     | `navigation/TabNavigator.kt:30`      |
| Terug op de wortel van een tab | Sluit de app níet. Op de wortel van Reserveringen of Mijn aanbod gaat terug naar Ontdekken ("exit through home"). Alleen terug op de wortel van Ontdekken sluit de app.                          | `navigation/TabNavigator.kt:40`–`45` |
| Wat `NavDisplay` krijgt        | `tabsInUse` geeft altijd Ontdekken mee, onder de huidige tab. Daardoor werkt terug naar Ontdekken.                                                                                               | `navigation/TabNavigator.kt:22`      |
| Een tab verdwijnt (A-33)       | Logt een aanbieder uit en wordt hij afhaler, dan verdwijnt Mijn aanbod. `showOnly` maakt de stack van die tab leeg tot de wortel; staat de gebruiker op die tab, dan gaat de app naar Ontdekken. | `navigation/TabNavigator.kt:53`      |
| Het scherm draait              | De actieve tab en de stacks zijn saveable, dus ze blijven bewaard.                                                                                                                               | `navigation/AppNavigation.kt:51`     |

---

## 6. Waarom krijgt een scherm een `onBack` mee en niet de back stack?

**Kort.** Een scherm meldt alleen dát de gebruiker terug wil; `AppNavigation` beslist wat dat betekent. Zo beslist één
plek over navigatie (A-23).

| Reden                             | Uitleg                                                                                                                                                                                                                                                                                | In de code                                                                          |
|-----------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------|
| Eén plek beslist over navigatie   | "Terug" is niet altijd "de bovenste eraf": op de wortel van een tab gaat terug naar Ontdekken (vraag 5). Die regel staat in `TabNavigator`. Kreeg elk scherm de back stack, dan moest elk scherm die regel zelf goed doen, en kon één fout scherm de stapel van een ander kapotmaken. | `navigation/TabNavigator.kt:40`–`45`                                                |
| Een scherm is los te testen       | Een UI-test geeft een lege lambda, of een die bijhoudt dat hij is aangeroepen. Met de back stack als parameter moest de test een hele navigatie opbouwen.                                                                                                                             | `TemporaryScreens.kt:156`: alleen waarden en callbacks                              |
| Een scherm is overal te gebruiken | `LoginScreen` van Lonneke weet niet of hij boven een product, een tab of iets anders staat. Hij roept alleen `onLoggedIn` of `onBack` aan; `AppNavigation` maakt van beide `goBack`.                                                                                                  | `navigation/AppNavigation.kt:80`–`81`                                               |
| Zo werkt Compose                  | Gegevens gaan naar beneden, gebeurtenissen naar boven (unidirectional data flow, state hoisting). Dezelfde regel geldt voor `onProductClick` (vraag 4) en `onLoginRequired` (vraag 9).                                                                                                | `navigation/AppNavigation.kt:69`–`75`: van elke callback een `navigate` of `goBack` |

---

## 7. Volg een `409` van de API tot aan de tekst op het scherm. Waar staat die tekst? Waarom tonen wij nooit de `message` van de server?

**Kort.** `apiCall` vangt de fout op en maakt er een `ApiError.Http` met status `409` van. De ViewModel kiest daarbij de
tekst met `toErrorMessage()`, en die tekst staat in `strings.xml`. De `message` van de server tonen we nooit: die is
Engels en voor ontwikkelaars.

**De hele weg:**

| Stap                           | Wat er gebeurt                                                                                                                                   | In de code                                                                     |
|--------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------|
| 1. De server                   | Antwoordt `409` met het foutmodel, bijvoorbeeld `{"code":"CONFLICT","message":"Product is no longer available"}`.                                | `core/network/ErrorResponseDto.kt:15`: de vorm van het foutmodel in de app     |
| 2. De `HttpClient`             | Gooit een `ClientRequestException` (een `ResponseException`), omdat `expectSuccess` aan staat: elke `3xx`, `4xx` en `5xx` wordt een exceptie.    | `core/network/CreateHttpClient.kt:83`                                          |
| 3a. Ingang voor een repository | Een repository komt bij `apiCall` via `ApiClient.call` (A-34).                                                                                   | `core/network/ApiClient.kt:21`                                                 |
| 3b. `apiCall` vangt op         | Vangt de `ResponseException` op. De servermelding gaat naar de log, alleen in debug. Het resultaat is `ApiResult.Failure`, geen exceptie (A-22). | `core/network/ApiCall.kt:23` (`catch`), `:29` (log), `:30` (`Failure`)         |
| 3c. Het foutmodel lezen        | `toHttpError()` leest het foutmodel en maakt er `ApiError.Http(409, message)` van.                                                               | `core/network/ApiCall.kt:38`–`47`                                              |
| 4. De ViewModel                | Krijgt de `Failure` en kiest de tekst met `toErrorMessage()`. Die beslist op de status: `409` wordt `error_conflict`.                            | `core/error/ErrorMessage.kt:29` (`toErrorMessage()`), `:48` (`409`)            |
| 5a. De tekst                   | `stringResource(...)` maakt er woorden van, in de taal van het toestel.                                                                          | `composeResources/values-nl/strings.xml:17` (NL), `values/strings.xml:17` (EN) |
| 5b. Het scherm                 | Kan de tekst tonen met `ErrorMessage` uit `core/ui`, met de knop Opnieuw. Nog geen echt scherm doet dit; dat komt met de eerste ViewModels.      | `core/ui/ErrorMessage.kt:18`                                                   |
| De hele weg in één test        | Van een `409` van `FakeApi` tot `error_conflict`.                                                                                                | `core/error/ServerErrorToTextTest.kt:26`                                       |

**Waar staat de tekst?** In `strings.xml`: "Dit is intussen veranderd. Kijk het nog even na." (NL) en "This has changed
in the meantime. Please check it again." (EN). De keuze per status staat in `fouttekst-tabel.md`.

**Waarom nooit de `message` van de server?**

| Reden                       | Uitleg                                                                                                                                                                                | In de code                                                                                               |
|-----------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------|
| Hij is Engels               | De app moet elke tekst in het Nederlands en het Engels tonen; dat is een toetsvoorwaarde (FTD §1.3, §11.2).                                                                           | `values-nl/strings.xml`, `values/strings.xml`                                                            |
| Hij is voor ontwikkelaars   | Hij kan technisch zijn, en de server kan hem veranderen zonder dat de app het weet.                                                                                                   | `core/network/ErrorResponseDto.kt:15`                                                                    |
| De app beslist op de status | Elke status heeft één tekst (O-17, besluit Eva 12 november). `neverUsesTheServerMessage` bewijst dat: twee verschillende `message`s met dezelfde status geven precies dezelfde tekst. | `core/error/ErrorMessageTest.kt:61` (`409` geeft `error_conflict`), `:115` (`neverUsesTheServerMessage`) |
| Hij is niet weg             | In een debug-build gaat hij naar de log.                                                                                                                                              | `core/network/ApiCall.kt:29`                                                                             |

---

## 8. Hoe komt een time-out, die geen statuscode heeft, door `ApiError` heen?

**Kort.** Er komt geen antwoord en dus geen status. `apiCall` vangt de time-out op als `IOException` en maakt er
`ApiError.Network` van: een eigen soort fout, zonder status.

| Stap                             | Uitleg                                                                                                                                                                                                                                                   | In de code                                                                          |
|----------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------|
| 1. Waar de time-out vandaan komt | De `HttpClient` heeft `HttpTimeout`: 5 seconden om verbinding te maken, 15 seconden voor het hele verzoek. Duurt het langer, dan gooit Ktor een `HttpRequestTimeoutException`. Staat de server uit, dan komt er een `ConnectException`.                  | `core/network/CreateHttpClient.kt:46`–`48`                                          |
| 2. `apiCall` vangt op            | Beide zijn een `IOException`. `apiCall` vangt die op en geeft `ApiResult.Failure(ApiError.Network)`.                                                                                                                                                     | `core/network/ApiCall.kt:31`–`33`                                                   |
| 3. Een eigen soort fout          | `ApiError` heeft twee soorten: `Http`, met status, als de server antwoordde, en `Network`, zonder status, als er geen antwoord kwam. Omdat `ApiError` `sealed` is, moet `toErrorMessage()` beide afhandelen; een vergeten geval geeft een compileerfout. | `core/network/ApiError.kt`                                                          |
| 4. De tekst                      | `ApiError.Network` wordt `error_network`: "Geen verbinding met de server. Controleer je verbinding en probeer het opnieuw."                                                                                                                              | `core/error/ErrorMessage.kt:30`                                                     |
| Uitzondering                     | Een geannuleerde coroutine (`CancellationException`) wordt níet opgevangen; die gaat ongewijzigd door.                                                                                                                                                   | `core/network/ApiCall.kt`                                                           |
| Tests                            | De time-out, en een geweigerde verbinding.                                                                                                                                                                                                               | `ApiCallTest.kt:51`, en de test voor een geweigerde verbinding in hetzelfde bestand |

---

## 9. Loop de vier stappen van K-A3 langs in de code. Waarom is "inloggen nodig" een toestand en geen losse gebeurtenis? Hoe weet de ViewModel dat de actie opnieuw moet?

**Kort.** De ViewModel geeft de actie aan `LoginRetry`, die onthoudt hem en zet `loginRequired` in de UI-state. Het
scherm opent daarop het inlogscherm. Na het inloggen voert `LoginRetry` de actie alsnog uit.

**De vier stappen,** met de tijdelijke knop Reserveer als voorbeeld:

| Stap                               | Wat er gebeurt                                                                                                                                                                            | In de code                                                                                            |
|------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------------|
| 1. De ViewModel krijgt een `401`   | Geeft de actie aan `LoginRetry.require { reserveNow(productId) }`. Was het token verlopen, dan had de plugin van Lonneke de sessie al gewist. `loginRequired` wordt `true` in de UiState. | `TemporaryScreens.kt:82`; `core/navigation/LoginRetry.kt:56` (`require()`)                            |
| 2. Het scherm ziet `loginRequired` | Roept `onLoginRequired()` aan, en meldt de ViewModel daarna met `loginHandled()` dat het is afgehandeld. `AppNavigation` zet `LoginRoute` bovenop de stapel van de huidige tab.           | `TemporaryScreens.kt:175`–`177`; `core/navigation/LoginRetry.kt:75`; `navigation/AppNavigation.kt:74` |
| 3. De gebruiker logt in            | Het inlogscherm bewaart een sessie en roept `onLoggedIn` aan; `AppNavigation` haalt `LoginRoute` van de stapel. De gebruiker staat weer op hetzelfde product.                             | `navigation/AppNavigation.kt:80`–`81`                                                                 |
| 4. De ViewModel voert de actie uit | `LoginRetry` wachtte op de eerste sessie en start nu `reserveNow` opnieuw. Dat kan, omdat de ViewModel onder het inlogscherm bleef bestaan dankzij de decorators (vraag 2).               | `core/navigation/LoginRetry.kt:67`                                                                    |

**Waarom een toestand en geen gebeurtenis?** Google raadt aan een gebeurtenis uit de ViewModel als update van de
UI-state te geven, en noemt een `Channel` daarvoor een anti-pattern: de gebeurtenis kan verloren gaan, bijvoorbeeld als
het scherm net draait of niet zichtbaar is (A-27, FTD §8.5). Een toestand blijft staan tot iemand hem afhandelt. Daarom
is `loginHandled()` in stap 2 nodig: zonder blijft `loginRequired` `true`, en zet het scherm `LoginRoute` elke keer dat
het zichtbaar wordt opnieuw op de stapel.

**Hoe weet de ViewModel dat de actie opnieuw moet?** `LoginRetry` onthoudt de actie en kijkt bij `require()` één keer
naar `SessionStore.session`:

| Situatie bij `require()` | Wat `LoginRetry` doet                                                                                                                                                                                                                                                                                          | In de code                         |
|--------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------|
| Geen sessie              | Om inloggen vragen, wachten tot er een sessie is, dan de actie uitvoeren.                                                                                                                                                                                                                                      | `core/navigation/LoginRetry.kt:67` |
| Wel een sessie           | De `401` hoorde bij een ouder token, want de plugin wist de sessie alleen als het verzoek het huidige token meedroeg (A-30). Inloggen is niet nodig: de actie gaat meteen nog één keer, met het huidige token. Dat is veilig, want de server weigerde het eerste verzoek, dus er is niets dubbel gereserveerd. | `core/navigation/LoginRetry.kt:56` |
| Weer een `401`           | `require()` geeft `false` terug en de ViewModel toont een fout, zodat een fout in de instellingen niet eindeloos herhaalt.                                                                                                                                                                                     | `TemporaryScreens.kt:82`           |

**Twee keuzes uit #106** (nog voor het FTD):

| Keuze                                               | Uitleg                                                                                                                                                                                                        | In de code                                                    |
|-----------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------------------------------|
| Terug vanaf het inlogscherm laat de actie vervallen | Het scherm meldt `onShown()` elke keer dat het zichtbaar wordt. Is er dan nog geen sessie, terwijl het inlogscherm open was, dan ging de gebruiker terug. Zo gaat een reservering niet later onverwacht door. | `core/navigation/LoginRetry.kt:81`; `TemporaryScreens.kt:172` |
| Een nieuwe tik vervangt een wachtende actie         | Er wachten nooit twee reserveringen tegelijk.                                                                                                                                                                 | `core/navigation/LoginRetry.kt:56`                            |

Deze uitwerking komt uit de review van Eva op #145: mijn eerste versie wachtte op "eerst geen sessie, dan een nieuwe",
tegen een race die niet kan optreden, en bleef daardoor hangen als de sessie direct van oud naar nieuw ging.

**Test:** `LoginRetryTest.kt`, één test per gedrag.

---

## 10. Welke bestanden raakt een ander aan voor een nieuw scherm en voor een nieuwe melding?

**Een nieuw scherm**, bijvoorbeeld Partij toevoegen van Eva:

| Stap                                                | Bestand                                                             | In `core` of gedeeld? | Voorbeeld in de code                       |
|-----------------------------------------------------|---------------------------------------------------------------------|-----------------------|--------------------------------------------|
| 1. Route (alleen als het scherm nieuw te openen is) | `core/navigation/<Naam>Route.kt`, een eigen bestand                 | Ja                    | `core/navigation/ProductDetailRoute.kt:11` |
| 2. Scherm en ViewModel                              | `<feature>/ui/`, bijvoorbeeld `product/ui/`                         | Nee                   | `TemporaryScreens.kt:156` (tijdelijk)      |
| 3. De ViewModel aanmelden                           | `<feature>/<Feature>Module.kt`, bijvoorbeeld `productModule` (A-29) | Nee                   | `security/SecurityModule.kt:9`             |
| 4. Route aan scherm koppelen                        | `navigation/AppNavigation.kt`: één `entry<…>` met de callbacks      | Ja, gedeeld           | `navigation/AppNavigation.kt:65`           |
| 5. Teksten                                          | `composeResources/values/strings.xml` en `values-nl/strings.xml`    | Ja, gedeeld           | `values-nl/strings.xml:17`                 |
| 6. Alleen bij een nieuwe tab                        | `navigation/TopLevelTab.kt`, plus een icoon                         | Ja, gedeeld           | `navigation/TopLevelTab.kt`                |

Wat het scherm verder nodig heeft:

| Als het scherm…                         | Dan gebruikt…                                                            | In de code                                                    |
|-----------------------------------------|--------------------------------------------------------------------------|---------------------------------------------------------------|
| alleen waarden en callbacks mag krijgen | — altijd zo (vraag 6)                                                    | `navigation/AppNavigation.kt:69`–`75`                         |
| een fout moet tonen                     | de ViewModel `toErrorMessage()`, het scherm `ErrorMessage` uit `core/ui` | `core/error/ErrorMessage.kt:29`, `core/ui/ErrorMessage.kt:18` |
| om inloggen moet kunnen vragen          | de ViewModel `LoginRetry`, het scherm `onLoginRequired`                  | `core/navigation/LoginRetry.kt:56`                            |

**Een nieuwe melding:**

| Geval                                                                     | Bestanden                                                                                                                         | In de code                                                  |
|---------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------|-------------------------------------------------------------|
| Een bestaande fout tonen                                                  | Niets nieuws: de ViewModel roept `toErrorMessage()` aan, het scherm toont de tekst.                                               | `core/error/ErrorMessage.kt:29`                             |
| Een eigen tekst voor een eigen veld of geval, zoals een bezet e-mailadres | `strings.xml` (NL en EN), en de keuze in de eigen ViewModel.                                                                      | `composeResources/values*/strings.xml`                      |
| Een nieuwe status of een andere tekst voor alle schermen                  | `core/error/ErrorMessage.kt`, een test in `ErrorMessageTest.kt`, `strings.xml` (NL en EN), en een rij in `samenwerken/android/fouttekst-tabel.md`. | `core/error/ErrorMessage.kt:48` als voorbeeld van één regel |

**Waarom dit telt voor de review.** Raakt een pull request `core/`, `AppNavigation.kt` of `strings.xml`, dan reviewen
beide anderen (`afspraken-app.md`). Een nieuw scherm raakt bijna altijd `AppNavigation.kt` en `strings.xml`, dus twee
reviews. Een scherm zonder nieuwe route of teksten kan met één.
