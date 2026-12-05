---
onderwerp: antwoorden van Stefan op de tien vragen van deel B voor sessie 2 (GB-2, navigatie en foutafhandeling)
tags: [proftaak, periode-2, android, sessie-2]
status: concept
oorsprong: samenwerking-stefan-en-claude
aangemaakt: 2026-12-05
gerelateerd:
  - "[[draaiboek-sessie-2-android]]"
  - "[[takenlijst-sessie-2-android-stefan-v2]]"
  - "[[naslag-design-patterns-stefan]]"
---

# Antwoorden sessie 2 — Stefan

De tien vragen voor Stefan uit [[draaiboek-sessie-2-android#Vragen voor Stefan|deel B]]. Per vraag eerst mijn eigen antwoord, dan een aanvulling met wat we eerder uitzochten, en de plek in de code. In blok 3 wijs ik de plek aan; voorlezen mag niet.

De regelnummers gelden voor `main` op 5 december.

| # | Onderwerp | Kernwoorden |
|---|---|---|
| 1 | Route, back stack en `NavDisplay` | `NavKey`, `data object`, `data class` |
| 2 | De twee decorators | saveable state, ViewModel per scherm |
| 3 | Waar routes en schermen staan | `core.navigation`, `entryProvider`, A-23 |
| 4 | Van Ontdekken naar Productdetail | K-A1, callback met `productId` |
| 5 | Wisselen van tab | back stack per tab |
| 6 | `onBack` in plaats van de back stack | A-23 |
| 7 | Een `409` tot de tekst | `apiCall`, `toErrorMessage()`, §11.2 |
| 8 | Een time-out | `IOException`, `ApiError.Network` |
| 9 | De vier stappen van K-A3 | `LoginRetry`, A-27 |
| 10 | Bestanden voor een nieuw scherm en een nieuwe melding | |

---

## 1. Wat is een route, wat is de back stack, en wat doet `NavDisplay`?

**Mijn antwoord.** Een route is het adres van een scherm. Een scherm zonder gegevens kan een `object` zijn, want er hoeft er maar één van te bestaan. Een scherm dat gegevens nodig heeft, is een `class` met parameters. De back stack (bij ons één per tab) is een stapel met de sleutels van de schermen. `NavDisplay` regelt alles om van een sleutel een zichtbaar scherm te maken.

**Aanvulling.**
- **Route.** Een route is een `NavKey`: een klein object dat zegt wélk scherm, met de gegevens die het nodig heeft. `DiscoverRoute` heeft niets nodig, dus een `data object`. `ProductDetailRoute` moet weten welk product, dus een `data class` met `productId`: elk product is een eigen route. Elke route is `@Serializable`, zodat Navigation 3 de back stack kan bewaren en die het draaien van het scherm overleeft.
- **Back stack.** Een lijst van routes; de bovenste is het scherm dat je ziet. Naar een scherm gaan zet een route bovenop (`navigate`), terug haalt de bovenste eraf (`goBack`). Wij hebben er één per tab, elk met de wortel van die tab als eerste route.
- **`NavDisplay`.** Krijgt de entries van de back stacks en een callback `onBack`, en doet de rest: het bovenste scherm tonen, terug opvangen (ook predictive back) en de overgang animeren. Dat is de Facade uit mijn [[naslag-design-patterns-stefan|naslagnotitie]]: één ingang boven vier deelsystemen.

**In de code.**
- `core/navigation/DiscoverRoute.kt:12` (`data object`) en `ProductDetailRoute.kt:11` (`data class` met `productId`), met `@Serializable` op de regel erboven.
- `navigation/AppNavigation.kt:51`: één back stack per tab, `rememberNavBackStack(it.root)`.
- `navigation/TabNavigator.kt:35` (`navigate`) en `:40` (`goBack`).
- `navigation/AppNavigation.kt:128`: `NavDisplay(…)`.

---

## 2. Waarom staan er twee decorators op `NavDisplay`? Wat gaat er mis zonder?

**Mijn antwoord.** Ze zorgen ervoor dat de toestand van een scherm en zijn ViewModel blijft bestaan als je van scherm wisselt.

**Aanvulling.** Het zijn twee verschillende soorten toestand, en elke decorator zorgt voor één:
- **`rememberSaveableStateHolderNavEntryDecorator`** bewaart de UI-toestand van een scherm (`rememberSaveable`, zoals een scrollpositie of een half ingevuld formulier). Gaat het scherm van beeld, dan wordt die toestand bewaard; komt het terug, dan staat alles er weer. Zonder deze decorator is die toestand weg zodra je terugkomt.
- **`rememberViewModelStoreNavEntryDecorator`** geeft elk scherm op de stapel een eigen ViewModel. Die leeft zolang het scherm op de stapel staat en wordt opgeruimd als het eraf gaat. Zonder deze decorator hoort de ViewModel bij de Activity: twee productschermen delen dan dezelfde ViewModel, en een ViewModel wordt nooit opgeruimd.

In de proef van S1 telde het tijdelijke productscherm met twee tellers: één in een ViewModel en één met `rememberSaveable`. Zo zie je per decorator wat er verandert als je hem weghaalt.

**Waarom dit belangrijk is (Facade).** Zonder deze decorators had ik zelf moeten bijhouden welke toestand bij welk scherm hoort, en die bewaren, terugzetten en opruimen. K-A3 werkt juist dankzij de tweede decorator: de ViewModel van het productscherm blijft bestaan terwijl het inlogscherm erbovenop staat, en kan de reservering daarna alsnog uitvoeren (zie vraag 9).

**In de code.**
- `navigation/AppNavigation.kt:106`: `rememberSaveableStateHolderNavEntryDecorator`.
- `navigation/AppNavigation.kt:107`: `rememberViewModelStoreNavEntryDecorator`.
- `TemporaryScreens.kt`, `TemporaryProductDetailScreen`: de tellers "ViewModel" en "rememberSaveable" uit de proef.

---

## 3. Waar staan de routes, en waar staat welk scherm bij welke route hoort? Waarom daar?

**Mijn antwoord.** Alle routes staan in `core/navigation`, elk in een eigen bestand om conflicten te voorkomen. De koppeling van scherm aan route staat in de `entryProvider`.

**Aanvulling: waarom daar (A-23).**
- **De routes staan in `core`,** omdat elke feature ze moet kunnen gebruiken. Een feature mag alleen `core` gebruiken, nooit een andere feature (FTD §8.3). Zo kan Ontdekken naar `ProductDetailRoute` gaan zonder iets van de feature van Lonneke te kennen. Een bestand per route betekent ook dat twee mensen die elk een route toevoegen, niet in hetzelfde bestand werken.
- **De koppeling staat buiten `core`,** in `AppNavigation.kt` in `nl.restpartijen.app.navigation`. Om route aan scherm te koppelen, moet je alle schermen kennen, dus alle features. Dat mag `core` niet: dan zou `core` afhangen van de features, terwijl de features van `core` afhangen. `AppNavigation` is daarom de enige plek die alle features kent, zoals `module()` op de server.
- **Een scherm krijgt alleen waarden en callbacks,** nooit de back stack (zie vraag 6). De `entryProvider` is de plek waar een callback van een scherm een `navigate` of `goBack` wordt.

**In de code.**
- `core/navigation/`: alle routes, elk in een eigen bestand (`DiscoverRoute.kt`, `ProductDetailRoute.kt`, `LoginRoute.kt`, …).
- `navigation/AppNavigation.kt:65`: de `entryProvider`, met per route een `entry<…>`, bijvoorbeeld `entry<ProductDetailRoute>` op `:69`.
- A-23 in het FTD; het package `nl.restpartijen.app.navigation` sinds PR #135.

---

## 4. Een feature mag een andere feature niet gebruiken. Hoe komt Ontdekken dan bij Productdetail (K-A1)?

**Mijn antwoord.** De route staat in de lambda van de entry van Ontdekken.

**Aanvulling.** Het scherm Ontdekken weet juist **niet** waar het heen gaat. Het meldt alleen "op dit product is getikt", met het `productId`, via zijn callback `onProductClick: (Long) -> Unit`. Pas in `AppNavigation` wordt die melding een route: de lambda in `entry<DiscoverRoute>` maakt er `navigator.navigate(ProductDetailRoute(productId))` van.
- Ontdekken kent zo alleen een `Long`, niet het scherm van Lonneke en niet de back stack.
- Productdetail krijgt alleen het `productId` mee, niets anders (K-A1). De route `ProductDetailRoute` staat in `core`, zodat beide features hem kunnen gebruiken zonder elkaar te kennen (vraag 3).
- Wil iemand later dat een tik iets anders opent, dan verandert alleen `AppNavigation`, niet het scherm.

**In de code.**
- `TemporaryScreens.kt:101`: `TemporaryDiscoverScreen(onProductClick: (Long) -> Unit)`.
- `navigation/AppNavigation.kt:66`–`67`: `entry<DiscoverRoute> { TemporaryDiscoverScreen { productId -> navigator.navigate(ProductDetailRoute(productId)) } }`.
- `core/navigation/ProductDetailRoute.kt:11`.

---

## 5. Wat gebeurt er met de back stack als je van tab wisselt?

**Mijn antwoord.** De nieuwe tab heeft een eigen back stack, en die van de vorige tab blijft bewaard. Wissel je terug, dan krijg je weer de back stack van die tab.

**Aanvulling.**
- **Elke tab heeft vanaf de start een eigen back stack,** niet pas als je hem opent. Wisselen verandert alleen welke tab actief is (`selectTab`); geen enkele stack verandert. Zo sta je na terugwisselen weer op het scherm waar je was, bijvoorbeeld een product binnen Reserveringen. Dit is de recipe "multiple back stacks" van Navigation 3 (FTD §8.4).
- **Terug op de wortel van een tab sluit de app níet.** Op de wortel van Reserveringen of Mijn aanbod gaat terug eerst naar Ontdekken ("exit through home"). Alleen terug op de wortel van Ontdekken sluit de app. Daarom geeft `tabsInUse` aan `NavDisplay` altijd Ontdekken mee, onder de huidige tab.
- **Een tab die verdwijnt, verliest zijn stack** (A-33). Logt een aanbieder uit en wordt hij afhaler, dan verdwijnt Mijn aanbod. `showOnly` maakt de stack van die tab leeg tot de wortel, en staat de gebruiker op die tab, dan gaat de app naar Ontdekken.
- De actieve tab en de stacks zijn saveable, dus ze overleven ook het draaien van het scherm.

**In de code.**
- `navigation/AppNavigation.kt:51`: één back stack per tab, allemaal bij de start.
- `navigation/TabNavigator.kt:30`: `selectTab`, wisselt alleen de actieve tab.
- `navigation/TabNavigator.kt:40`–`45`: `goBack`, met op de wortel van een andere tab naar Ontdekken.
- `navigation/TabNavigator.kt:22`: `tabsInUse`, Ontdekken altijd eronder.
- `navigation/TabNavigator.kt:53`: `showOnly`, een verborgen tab verliest zijn stack.

---

## 6. Waarom krijgt een scherm een `onBack` mee en niet de back stack?

**Mijn antwoord.** Het scherm kent alleen `onBack` en nooit de back stack.

**Aanvulling: waarom (A-23).**
- **Eén plek beslist over navigatie.** Wat "terug" betekent, is niet altijd "de bovenste eraf": op de wortel van een tab gaat terug naar Ontdekken (vraag 5). Die regel staat in `TabNavigator`. Kreeg elk scherm de back stack, dan moest elk scherm die regel zelf goed doen, en kon één fout scherm de stapel van een ander kapotmaken.
- **Een scherm is los te testen.** Een UI-test geeft het scherm een lege lambda of een die bijhoudt dat hij is aangeroepen. Met de back stack als parameter moest de test een hele navigatie opbouwen.
- **Een scherm is overal te gebruiken.** `LoginScreen` van Lonneke weet niet of hij boven een product, een tab of iets anders staat. Hij roept alleen `onLoggedIn` of `onBack` aan; `AppNavigation` beslist dat beide `goBack` worden.
- **Gegevens gaan naar beneden, gebeurtenissen naar boven.** Dat is hoe Compose werkt (unidirectional data flow, state hoisting): een scherm krijgt waarden en geeft gebeurtenissen terug via callbacks. Dezelfde regel geldt voor `onProductClick` (vraag 4) en `onLoginRequired` (vraag 9).

**In de code.**
- `TemporaryScreens.kt:156`: `TemporaryProductDetailScreen(productId, onNextProduct, onLoginRequired, onBack)`, alleen waarden en callbacks.
- `navigation/AppNavigation.kt:69`–`75`: de entry maakt van elke callback een `navigate` of `goBack`.
- `navigation/AppNavigation.kt:80`–`81`: `LoginScreen(onLoggedIn = navigator::goBack, onBack = navigator::goBack)`.

---

## 7. Volg een `409` van de API tot aan de tekst op het scherm. Waar staat die tekst? Waarom tonen wij nooit de `message` van de server?

**Mijn antwoord.** `apiCall` krijgt een fout, die daar wordt opgevangen.

**Aanvulling: de hele weg.** Per stap de plek in de code.

1. **De server** antwoordt `409` met het foutmodel, bijvoorbeeld `{"code":"CONFLICT","message":"Product is no longer available"}`.
   - 📁 De vorm van het foutmodel in de app: `core/network/ErrorResponseDto.kt:15`.
2. **De `HttpClient`** gooit een `ClientRequestException` (een `ResponseException`), omdat `expectSuccess` aan staat: elke `3xx`, `4xx` en `5xx` wordt een exceptie.
   - 📁 `core/network/CreateHttpClient.kt:83`: `expectSuccess = true`.
3. **`apiCall`** vangt de `ResponseException` op. `toHttpError()` leest het foutmodel (`ErrorResponseDto`) en maakt er `ApiError.Http(409, message)` van. Het resultaat is `ApiResult.Failure`, geen exceptie (A-22). Een repository komt hier via `ApiClient.call` (A-34).
   - 📁 `core/network/ApiClient.kt:21`: `call()` geeft het verzoek door aan `apiCall`.
   - 📁 `core/network/ApiCall.kt:23`: `catch (e: ResponseException)`; `:29` de servermelding naar de log (alleen in debug); `:30` `ApiResult.Failure(error)`.
   - 📁 `core/network/ApiCall.kt:38`–`:47`: `toHttpError()` leest het foutmodel.
4. **De ViewModel** krijgt de `Failure` en kiest de tekst met `toErrorMessage()`. Die beslist op de status: `409` wordt `ErrorMessage(Res.string.error_conflict)`.
   - 📁 `core/error/ErrorMessage.kt:29`: `toErrorMessage()`; `:48`: `status == 409 -> error_conflict`.
5. **Het scherm** maakt er woorden van met `stringResource(...)`, in de taal van het toestel, en kan hem tonen met `ErrorMessage` uit `core/ui`, met de knop Opnieuw. Nog geen echt scherm doet dit; dat komt met de eerste ViewModels.
   - 📁 `composeResources/values-nl/strings.xml:17` (NL) en `values/strings.xml:17` (EN): de tekst.
   - 📁 `core/ui/ErrorMessage.kt:18`: de composable met de tekst en de knop Opnieuw.

📁 **De hele weg in één test:** `core/error/ServerErrorToTextTest.kt:26`, van een `409` van `FakeApi` tot `error_conflict`.

**Waar staat de tekst?** In `strings.xml`: "Dit is intussen veranderd. Kijk het nog even na." (NL) en "This has changed in the meantime. Please check it again." (EN). De keuze per status staat in `fouttekst-tabel.md`.

**Waarom nooit de `message` van de server?**
- De `message` is Engels. De app moet elke tekst in het Nederlands en het Engels tonen; dat is een toetsvoorwaarde (FTD §1.3, §11.2).
- De `message` is voor ontwikkelaars, niet voor gebruikers. Hij kan technisch zijn, en de server kan hem veranderen zonder dat de app het weet.
- De app beslist op de status, en elke status heeft één tekst (O-17, besluit Eva 12 november). `neverUsesTheServerMessage` bewijst dat: twee verschillende `message`s met dezelfde status geven precies dezelfde tekst.
- De `message` is niet weg: in een debug-build gaat hij naar de log.

**Tests bij de servermelding.** `core/error/ErrorMessageTest.kt:61` (`409` geeft `error_conflict`) en `:115` (`neverUsesTheServerMessage`).

---

## 8. Hoe komt een time-out, die geen statuscode heeft, door `ApiError` heen?

**Mijn antwoord.** In `apiCall` komt er geen goed antwoord en geen foutstatus. De time-out wordt opgevangen als `IOException`, en dat wordt een netwerkfout.

**Aanvulling.**
- **Waar de time-out vandaan komt.** De `HttpClient` heeft `HttpTimeout`: 5 seconden om verbinding te maken, 15 seconden voor het hele verzoek. Duurt het langer, dan gooit Ktor een `HttpRequestTimeoutException`. Staat de server uit, dan komt er een `ConnectException`.
- **Waarom `IOException`.** Beide zijn een `IOException`. `apiCall` vangt die op en geeft `ApiResult.Failure(ApiError.Network)`.
- **Waarom een eigen soort fout.** Er is geen antwoord, dus ook geen status. Daarom heeft `ApiError` twee soorten: `Http`, met een status, voor als de server antwoordde, en `Network`, zonder status, voor als er geen antwoord kwam. Omdat `ApiError` `sealed` is, moet `toErrorMessage()` beide afhandelen; een vergeten geval geeft een compileerfout.
- **De tekst.** `ApiError.Network` wordt `error_network`: "Geen verbinding met de server. Controleer je verbinding en probeer het opnieuw."
- Een geannuleerde coroutine (`CancellationException`) wordt níet opgevangen; die gaat ongewijzigd door.

**In de code.**
- `core/network/CreateHttpClient.kt:46`–`48`: `HttpTimeout`, 5 s en 15 s.
- `core/network/ApiCall.kt:31`–`33`: `catch (e: IOException)` wordt `ApiError.Network`.
- `core/network/ApiError.kt`: `Http` met status, `Network` zonder.
- `core/error/ErrorMessage.kt:30`: `ApiError.Network -> error_network`.
- Tests: `ApiCallTest.kt:51` (time-out), en de test voor een geweigerde verbinding in hetzelfde bestand.

---

## 9. Loop de vier stappen van K-A3 langs in de code. Waarom is "inloggen nodig" een toestand en geen losse gebeurtenis? Hoe weet de ViewModel dat de actie opnieuw moet?

**De vier stappen,** met de tijdelijke knop Reserveer als voorbeeld:
1. **De ViewModel krijgt een `401`** en geeft de actie aan `LoginRetry.require { reserveNow(productId) }`. Is er geen sessie, dan had de plugin van Lonneke de sessie al gewist: het token was verlopen. `loginRequired` wordt `true` in de UiState.
2. **Het scherm ziet `loginRequired`,** roept `onLoginRequired()` aan, en meldt de ViewModel daarna met `loginHandled()` dat het is afgehandeld. `AppNavigation` zet `LoginRoute` bovenop de stapel van de huidige tab.
3. **De gebruiker logt in.** Het inlogscherm bewaart een sessie en roept `onLoggedIn` aan; `AppNavigation` haalt `LoginRoute` weer van de stapel. De gebruiker staat weer op hetzelfde product.
4. **De ViewModel voert de actie uit.** `LoginRetry` wachtte op de eerste sessie en start nu `reserveNow` opnieuw. Dat kan, omdat de ViewModel onder het inlogscherm bleef bestaan, dankzij de decorators (vraag 2).

**Waarom een toestand en geen gebeurtenis?** Google raadt aan een gebeurtenis uit de ViewModel altijd als update van de UI-state te geven, en noemt een `Channel` daarvoor een anti-pattern: de gebeurtenis kan verloren gaan, bijvoorbeeld als het scherm net draait of niet zichtbaar is (A-27, FTD §8.5). Een toestand blijft staan tot iemand hem afhandelt. Daarom is stap 2 nodig: zonder `loginHandled()` blijft `loginRequired` `true`, en zet het scherm `LoginRoute` bij elke keer zichtbaar worden opnieuw op de stapel.

**Hoe weet de ViewModel dat de actie opnieuw moet?** `LoginRetry` onthoudt de actie en kijkt bij `require()` één keer naar `SessionStore.session`:
- **Geen sessie:** om inloggen vragen en wachten tot er een sessie is; dan de actie uitvoeren.
- **Wel een sessie:** de `401` hoorde bij een ouder token, want de plugin wist de sessie alleen als het verzoek het huidige token meedroeg (A-30). Dan is inloggen niet nodig, en wordt de actie meteen nog één keer uitgevoerd, met het huidige token. Dat is veilig: de server weigerde het eerste verzoek, dus er is niets dubbel gereserveerd. Geeft die nieuwe poging weer een `401`, dan geeft `require()` `false` terug en toont de ViewModel een fout, zodat een fout in de instellingen niet eindeloos herhaalt.

**Twee keuzes uit #106** (nog voor het FTD):
- Gaat de gebruiker terug vanaf het inlogscherm, dan vervalt de actie. Het scherm meldt `onShown()` elke keer dat het zichtbaar wordt; is er dan nog geen sessie, terwijl het inlogscherm open was, dan ging de gebruiker terug. Zo gaat een reservering niet later onverwacht door.
- Een nieuwe tik vervangt een actie die nog wacht, zodat er nooit twee reserveringen tegelijk wachten.

Deze uitwerking is ontstaan uit de review van Eva op #145: mijn eerste versie wachtte op "eerst geen sessie, dan een nieuwe", tegen een race die niet kan optreden, en bleef daardoor hangen als de sessie direct van oud naar nieuw ging.

**In de code.**
- `core/navigation/LoginRetry.kt:56`: `require()`, met `:67` het wachten op de eerste sessie.
- `core/navigation/LoginRetry.kt:75`: `loginHandled()`; `:81`: `onShown()`.
- `TemporaryScreens.kt:82`: de ViewModel geeft de actie aan `require()`, en toont een fout bij `false`.
- `TemporaryScreens.kt:172`: `onShown()`; `:175`–`177`: `loginRequired` geeft `onLoginRequired()` en daarna `loginHandled()`.
- `navigation/AppNavigation.kt:74`: `onLoginRequired = { navigator.navigate(LoginRoute) }`; `:80`–`81`: de entry met het inlogscherm.
- Test: `LoginRetryTest.kt`, één test per gedrag.

---

## 10. Welke bestanden raakt een ander aan voor een nieuw scherm en voor een nieuwe melding?

**Een nieuw scherm**, bijvoorbeeld Partij toevoegen van Eva:

| Stap | Bestand | In `core` of gedeeld? |
|---|---|---|
| 1. Route (alleen als het scherm nieuw te openen is) | `core/navigation/<Naam>Route.kt`, een eigen bestand | Ja |
| 2. Scherm en ViewModel | `<feature>/ui/`, bijvoorbeeld `product/ui/` | Nee |
| 3. De ViewModel aanmelden | `<feature>/<Feature>Module.kt`, bijvoorbeeld `productModule` (A-29) | Nee |
| 4. Route aan scherm koppelen | `navigation/AppNavigation.kt`: één `entry<…>` met de callbacks | Ja, gedeeld |
| 5. Teksten | `composeResources/values/strings.xml` en `values-nl/strings.xml` | Ja, gedeeld |
| 6. Alleen bij een nieuwe tab | `navigation/TopLevelTab.kt`, plus een icoon | Ja, gedeeld |

Het scherm krijgt alleen waarden en callbacks (vraag 6). Heeft het een fout te tonen, dan gebruikt de ViewModel `toErrorMessage()`, en het scherm `ErrorMessage` uit `core/ui`. Moet het om inloggen kunnen vragen, dan gebruikt de ViewModel `LoginRetry`, en krijgt het scherm `onLoginRequired`.

**Een nieuwe melding:**

| Geval | Bestand |
|---|---|
| Een bestaande fout tonen | Niets nieuws: de ViewModel roept `toErrorMessage()` aan, het scherm toont de tekst |
| Een eigen tekst voor een eigen veld of geval, zoals een bezet e-mailadres | `strings.xml` (NL en EN), en de keuze in de eigen ViewModel |
| Een nieuwe status of een andere tekst voor alle schermen | `core/error/ErrorMessage.kt`, een test in `ErrorMessageTest.kt`, `strings.xml` (NL en EN), en een rij in `samenwerken/android/fouttekst-tabel.md` |

**Waarom dit telt voor de review.** Raakt een pull request `core/`, `AppNavigation.kt` of `strings.xml`, dan reviewen beide anderen (`afspraken-app.md`). Een nieuw scherm raakt bijna altijd `AppNavigation.kt` en `strings.xml`, dus twee reviews. Een scherm zonder nieuwe route of teksten kan met één.

**In de code.**
- `core/navigation/` (routes), `navigation/AppNavigation.kt:65` (de `entryProvider`).
- `security/SecurityModule.kt:9`: een ViewModel aangemeld in de eigen module.
- `core/error/ErrorMessage.kt`, `core/ui/ErrorMessage.kt:18`, `core/navigation/LoginRetry.kt`.
