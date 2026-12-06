---
onderwerp: takenlijst van Lonneke bij het FTD van de app v2.7 (Productdetail, inloggen en registreren, vingerafdruk)
tags: [takenlijst, proftaak, periode-2, android, kotlin-multiplatform]
status: actueel
oorsprong: samenwerking-eva-en-claude
aangemaakt: 2026-12-06
gewijzigd: 2026-12-06
gerelateerd:
  - "[[FTD-restpartijen-android-app-v2_7]]"
  - "[[FTD-restpartijen-android-app-v2_7-tasks]]"
type: takenlijst
title: "Takenlijst restpartijen app — Lonneke"
description: "Eigen to-do's van Lonneke bij FTD app v2.7, per phase van de algemene lijst: Productdetail, inloggen en registreren, de vingerafdruk en de open punten van GB-3."
timestamp: 2026-12-06T00:00:00
---

# Takenlijst restpartijen app — Lonneke

Bron: [[FTD-restpartijen-android-app-v2_7]]. De phases, hun DoD, de aanvullingen (A1 tot en met A4) en de begrippen (`<src>`, `<android>`, `<test>`) staan in de [[FTD-restpartijen-android-app-v2_7-tasks|algemene lijst]]. Elk item zegt wat en waarom; het hoe ontwerp je zelf.

De lijst volgt je twee epics; elke story is een phase met een eigen issue. Volgorde: phase 10 (inloggen) is het handigst vóór phase 7 (reserveren), omdat reserveren dan met een echte login te testen is. Het kan ook andersom, met het tijdelijke inlogscherm.

## Voorbereiding

### Phase 0 — Voorbereiding: de basis waar de lijst op steunt, is nagekeken

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 0 — Voorbereiding de basis waar de lijst op steunt, is nagekeken|algemene lijst]]

#### To-do
- [ ] Haal een verse `main` binnen en bouw het project ([[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|GB-4]])
      ```bash
      # Haalt main op en bouwt alle modules
      git switch main && git pull && ./kotlin build
      ```
      Verwacht: de build slaagt zonder warnings. Als het misgaat: na een upgrade van de toolchain eerst `./kotlin clean`, dan opnieuw bouwen.
- [ ] Draai de tests van de app ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
      ```bash
      # Draait alle unit tests van de module shared
      ./kotlin test -m shared
      ```
      Verwacht: alle tests groen. Als het misgaat: stop en meld het in de groep; een rode `main` gaat vóór je eigen werk.
- [ ] Controleer ktlint ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
      ```bash
      # Toont de versie; daarna de controle van alle Kotlin-code
      ktlint --version
      ktlint "server/**/*.kt" "shared/**/*.kt" "android/**/*.kt"
      ```
      Verwacht: versie 1.8.0 en geen meldingen. Is ktlint er niet: de installatie staat in `README.md`.
- [ ] Start de server met https en start de app op de emulator met *Run 'android'* in IntelliJ ([[FTD-restpartijen-android-app-v2_7#11.3 Https|§11.3]])
      Verwacht: de app toont de producten, en in Logcat (tag `Ktor Client`) staat `<-- 200 OK`. Als het misgaat: een time-out betekent dat de toestemming voor het lokale netwerk ontbreekt (§11.4); een typefout in `HTTPS_PORT` zet https stil uit (§12.1).
- [ ] Draai het coveragescript ([[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|GB-7]])
      ```bash
      # Draait de tests van shared en schrijft het JaCoCo-rapport; Windows: coverage-shared.bat
      ./coverage-shared.sh
      ```
      Verwacht: het rapport `build/coverage/shared/index.html`. Als het misgaat: het script heeft `java` en `jar` op het `PATH` nodig.
- [ ] Lees in `docs/FTD-restpartijen-webapi-v3_0.md` jouw endpoints in §10.1 en jouw use cases in §18.4. Deze lijst is gemaakt zonder die paragrafen te lezen; klopt een item niet met wat daar staat, meld het ([[FTD-restpartijen-android-app-v2_7#11.1 Gebruik van de API|§11.1]])

## Epic 4 — Productdetail

Epic: [#165](https://github.com/renee77/restpartijen-api/issues/165)

### Phase 6 — US-07: een afhaler ziet de prijsopbouw van een partij

Story: [#166](https://github.com/renee77/restpartijen-api/issues/166). Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 6 — US-07 een afhaler ziet de prijsopbouw van een partij|algemene lijst]]
Endpoint: `GET /products/{id}`

#### Voordat je begint
- [ ] Lees issue [#166](https://github.com/renee77/restpartijen-api/issues/166): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```
- [ ] Leg je wireframe van Productdetail naast de acceptatiecriteria en noteer wat er verschilt ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-16]])

#### To-do
- [ ] Teken het klassendiagram van Productdetail: scherm, `ProductDetailViewModel`, `ProductDetailRepository`. De namen in §6 zijn een voorstel ([[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6]])
- [ ] Schrijf de repository-test voor `GET /products/{id}` in `<test>/pricing/data/`, met `MockEngine`: een `200` en een `404`. Eerst rood ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Bouw `ProductDetailRepository` (interface en Ktor-versie) met DTO en app-model in `<src>/pricing/data/`, via `ApiClient.call` ([[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling|§11.2]])
- [ ] Reken de bedragen in de repository één keer om van euro's naar centen, afgerond op de dichtstbijzijnde cent ([[FTD-restpartijen-android-app-v2_7#11.1 Gebruik van de API|§11.1]])
- [ ] Schrijf de tests van `ProductDetailViewModel` in `<test>/pricing/ui/`, met een fake repository: de prijsopbouw; `EXPIRED`; een `404`. Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] Bouw `ProductDetailViewModel` in `<src>/pricing/ui/`. Hij leest het `productId` uit `ProductDetailRoute` en laadt de partij zelf ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A1]])
- [ ] Bouw het stateless scherm Productdetail in `<src>/pricing/ui/`: oorspronkelijke prijs, kortingspercentage en actuele prijs, met `formatPrice` en de taal van het toestel; bij `EXPIRED` de tekst "niet meer beschikbaar" ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] Zet elke tekst in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml` ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Meld de klassen aan in `<src>/pricing/PricingModule.kt`; `AppModuleTest` blijft groen ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-29]])
- [ ] Koppel `ProductDetailRoute` in `<src>/navigation/AppNavigation.kt` aan het echte scherm. Beide anderen reviewen ([[FTD-restpartijen-android-app-v2_7#8.4 Navigatie|§8.4]])
- [ ] Controleer dat `<src>/pricing/` niets importeert uit `reservation`, `product` of `security` ([[FTD-restpartijen-android-app-v2_7#8.3 Modules en packages (A-14)|§8.3]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Eva — O-12 beantwoord]]. Schrijf de UI-test "Productdetail toont de prijsopbouw" ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium na op de emulator en vink het af in issue [#166](https://github.com/renee77/restpartijen-api/issues/166) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #166` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Lever je deel voor het FTD aan bij Eva: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

### Phase 7 — US-05: een afhaler reserveert een partij

Story: [#167](https://github.com/renee77/restpartijen-api/issues/167). Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 7 — US-05 een afhaler reserveert een partij|algemene lijst]]
Endpoint: `POST /reservations`, via `ReservationRepository` uit `core` (K-A2)

#### Voordat je begint
- [ ] Lees issue [#167](https://github.com/renee77/restpartijen-api/issues/167): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```
- [ ] Lees `<src>/core/route/LoginRetry.kt` en `<test>/core/route/LoginRetryTest.kt`: zo werkt "inloggen nodig" ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A3]])

#### To-do
- [ ] Voeg `ReservationRepository` en `LoginRetry` uit `core` toe aan je klassendiagram, en teken het sequencediagram van "reserveren zonder token" ([[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6]])
- [ ] Schrijf de tests van `ProductDetailViewModel` voor reserveren, met `FakeReservationRepository`: `201` toont de reservering; `409` geeft een melding en ververst; `401` meldt "inloggen nodig" en voert de actie na het inloggen alsnog uit. Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] Laat de ViewModel bij een `401` de actie aan zijn eigen `LoginRetry` geven en `loginRequired` in de UiState zetten ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A3]])
- [ ] Voeg de knop "Reserveren" toe aan het scherm; bij `EXPIRED` is er geen knop ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] Laat het scherm `onLoginRequired()` aanroepen en daarna `loginHandled()`, en `onShown()` elke keer dat het zichtbaar wordt ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A3]])
- [ ] Toon na `201` de reservering met de vastgelegde prijs en het afhaalvenster ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] Zet de nieuwe teksten in beide `strings.xml` ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 7 — US-05 een afhaler reserveert een partij|Stefan — de echte `reserve` staat op main]]. Test de knop opnieuw op de emulator, met een seedaccount van een afhaler ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A2]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Eva — O-12 beantwoord]]. Schrijf de UI-test "reserveren met `409` geeft een melding en ververste gegevens" ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium na op de emulator en vink het af in issue [#167](https://github.com/renee77/restpartijen-api/issues/167) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #167` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Lever je deel voor het FTD aan bij Eva: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Epic 6 — Inloggen, registreren en vingerafdruk

Epic: [#172](https://github.com/renee77/restpartijen-api/issues/172). Phase 10 is het handigst vóór phase 7: reserveren is dan met een echte login te testen.

### Phase 10 — US-12: een gebruiker logt in en uit

Story: [#173](https://github.com/renee77/restpartijen-api/issues/173). Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 10 — US-12 een gebruiker logt in en uit|algemene lijst]]
Endpoint: `POST /auth/login`

#### Voordat je begint
- [ ] Lees issue [#173](https://github.com/renee77/restpartijen-api/issues/173): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```
- [ ] Leg je wireframe van het inlogscherm naast de acceptatiecriteria en noteer wat er verschilt ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-16]])
- [ ] Kies met je wireframe op welk scherm de knop "Uitloggen" komt; het FTD zegt dat niet ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])

#### To-do
- [ ] Teken het klassendiagram van inloggen: scherm, `AuthViewModel`, `AuthRepository`, `SessionStore` ([[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6]])
- [ ] Beslis waar je State-pattern komt en teken het in het diagram ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-15]])
- [ ] Schrijf de repository-test in `<test>/security/data/` met `MockEngine`: `POST /auth/login` met `200` en `401`. Eerst rood ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Bouw `AuthRepository` (interface en Ktor-versie) met de DTO's in `<src>/security/data/`, via `ApiClient.call` ([[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling|§11.2]])
- [ ] Schrijf de tests van `AuthViewModel` in `<test>/security/ui/`, met een fake repository en `FakeSessionStore`: een geslaagde login zet token, rol en `supplierId` in de `SessionStore`; `401` geeft één melding; uitloggen wist de sessie. Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Bouw `AuthViewModel` in `<src>/security/ui/`. Het wachtwoord staat alleen in het geheugen tijdens het request ([[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]])
- [ ] Bouw het echte stateless inlogscherm met de handtekening `LoginScreen(onLoggedIn, onBack)`, zodat de navigatie niet verandert ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-32]])
- [ ] Verwijder het tijdelijke scherm met de twee testknoppen en zijn test, of vervang ze: `<src>/security/ui/LoginScreen.kt`, `LoginUiState.kt`, `LoginViewModel.kt` en `<test>/security/ui/LoginViewModelTest.kt`. Daarmee vervalt ook het deel van issue #155 over de inlog-ViewModel ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-20]])
- [ ] Bouw uitloggen op het gekozen scherm ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Zet elke tekst in beide `strings.xml`; de melding bij `401` zegt niet welk veld fout is ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Meld de klassen aan in `<src>/security/SecurityModule.kt`; `AppModuleTest` blijft groen ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-29]])
- [ ] Controleer in Logcat dat tijdens het inloggen geen wachtwoord en geen token in de log staat ([[FTD-restpartijen-android-app-v2_7#16.6 Logging|§16.6]])
- [ ] Test met de seedaccounts: een afhaler ziet de tab Mijn aanbod niet, een aanbieder wel ([[FTD-restpartijen-android-app-v2_7#16.2 Autorisatie|§16.2]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Eva — O-12 beantwoord]]. Schrijf de UI-test voor de hoofdactie inloggen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium na op de emulator en vink het af in issue [#173](https://github.com/renee77/restpartijen-api/issues/173) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #173` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Lever je deel voor het FTD aan bij Eva: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

### Phase 11 — US-13: een nieuwe gebruiker maakt een account

Story: [#174](https://github.com/renee77/restpartijen-api/issues/174). Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 11 — US-13 een nieuwe gebruiker maakt een account|algemene lijst]]
Endpoint: `POST /auth/register`

#### Voordat je begint
- [ ] Lees issue [#174](https://github.com/renee77/restpartijen-api/issues/174): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```

#### To-do
- [ ] Schrijf de repository-test met `MockEngine`: `POST /auth/register` met `201`, `400` met `field` en `409`. Eerst rood ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Breid `AuthRepository` uit met registreren ([[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling|§11.2]])
- [ ] Schrijf de tests van `AuthViewModel` voor registreren: een te kort wachtwoord geeft de melding bij het veld; `409` meldt dat het e-mailadres al bestaat; na `201` is de gebruiker direct ingelogd. Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Breid `AuthViewModel` uit tot die tests groen zijn ([[FTD-restpartijen-android-app-v2_7#8.2 Drie lagen en unidirectional data flow (A-09, tevens containerniveau C4)|§8.2]])
- [ ] Bouw het registratiedeel van het scherm: e-mailadres, wachtwoord en weergavenaam ([[FTD-restpartijen-android-app-v2_7#4.2 Nieuwe stories (Lonneke)|US-13]])
- [ ] Zet de nieuwe teksten in beide `strings.xml` ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Controleer op de emulator dat een nieuw account een afhaler is: de tab Mijn aanbod is verborgen ([[FTD-restpartijen-android-app-v2_7#16.2 Autorisatie|§16.2]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Eva — O-12 beantwoord]]. Schrijf de UI-test "een te kort wachtwoord geeft een melding bij het veld" ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium na op de emulator en vink het af in issue [#174](https://github.com/renee77/restpartijen-api/issues/174) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #174` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Lever je deel voor het FTD aan bij Eva: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

### Phase 12 — US-14: een gebruiker ontgrendelt de app met de vingerafdruk

Story: [#175](https://github.com/renee77/restpartijen-api/issues/175). Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 12 — US-14 een gebruiker ontgrendelt de app met de vingerafdruk|algemene lijst]]
Endpoint: geen

#### Voordat je begint
- [ ] Lees issue [#175](https://github.com/renee77/restpartijen-api/issues/175): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```
- [ ] Lees [[literaire-onderbouwing-token-en-vingerafdruk]] (vraag Eva om de notitie; zij staat in haar vault) en §16.3, het deel "De vingerafdruk" ([[FTD-restpartijen-android-app-v2_7#16.3 Versleuteling|§16.3]])
- [ ] Beslis O-18: blijft de sessie op een toestel zonder biometrie op het toestel staan, of alleen in het geheugen? Meld het besluit aan Eva voor het FTD ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-18]])

#### To-do
- [ ] Teken het sequencediagram van de eerste login met "ja" op de vingerafdruk, en van het openen van de app met een bewaard token ([[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)|§5.7]])
- [ ] Leg de interface `BiometricUnlock` vast in `<src>/security/data/` en schrijf een fake in `<test>/security/data/` die "herkend" of "mislukt" geeft ([[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10]])
- [ ] Schrijf UT-L3 in `<test>/security/ui/`: herkend geeft ingelogd; mislukt of geen biometrie geeft het inlogscherm; "nee" op het aanbod bewaart het token niet; weggeklikt geeft bezoeker; verlopen token (`401`) wist het token. Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)|§5.7]])
- [ ] Breid `AuthViewModel` uit tot UT-L3 groen is ([[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6]])
- [ ] Voeg AndroidX Biometric toe met een vaste versie in `libs.versions.toml` en `shared/module.yaml` ([[FTD-restpartijen-android-app-v2_7#8.6 Technische keuzes (A-08)|§8.6]])
- [ ] Bouw de Android-versie in `<android>/security/data/`: eerst `BiometricManager.canAuthenticate`; een eigen Keystore-sleutel die een vingerafdruk eist bij elk gebruik en ongeldig wordt als er een vingerafdruk bij komt; gebruik via een `CryptoObject` in `BiometricPrompt`. Meld haar aan in `<android>/security/SecurityPlatformModule.kt` ([[FTD-restpartijen-android-app-v2_7#16.3 Versleuteling|§16.3]])
- [ ] Bied de vingerafdruk aan direct na de eerste login met wachtwoord ([[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)|§5.7]])
- [ ] Test op de emulator met het consolecommando `finger touch`: aanzetten, app sluiten, openen, ontgrendelen. Dit sluit O-7 (a) ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-7]])
- [ ] Bevestig O-10 in de bouw: een verlopen token direct na een vingerafdruk wist het token en vraagt het wachtwoord ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-10]])
- [ ] Controleer of `EncryptedSharedPreferences` door Google is afgeschaft en geef de bron aan Eva voor §16.4 ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-7]])
- [ ] Zet elke tekst in beide `strings.xml` ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium na op de emulator en vink het af in issue [#175](https://github.com/renee77/restpartijen-api/issues/175) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #175` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Lever je deel voor het FTD aan bij Eva: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Gezamenlijk werk

### Phase 13 — Gezamenlijke basis: reviewpunten en open punten zijn afgehandeld

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|algemene lijst]]

#### To-do
- [ ] Werk de punten van issue #152 af (reviewpunten GB-3) en sluit het issue via een pull request (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Werk issue #155 af: de sessiecode in `<src>/core/session/` die JVM- en Android-API's gebruikt (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Maak issue #115 af: de voorbeeldtest voor een aanroep die een rol vraagt. Sluit daarna de epic #109 ([[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|GB-3]])
- [ ] Beslis O-22: bouw je herstel van de sessieopslag (sleutelset en bestand verwijderen en opnieuw beginnen), of beschrijf je het restrisico? Geef de tekst aan Eva voor §16.3 ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-22]])
- [ ] Geef Eva de uitkomst van L-06 (schrijft Tink zelf een waarschuwing in release?) voor regel 7 van de weeklijst (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])

### Phase 14 — Ontwerp: het FTD beschrijft wat er gebouwd is

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 14 — Ontwerp het FTD beschrijft wat er gebouwd is|algemene lijst]]

#### To-do
- [ ] Maak voor State en voor Builder een klassendiagram en een sequencediagram, en vul in `docs/besluiten-ftd-app.md` in waar ze in de code staan ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] Lees het hele FTD en geef Eva je akkoord of je opmerkingen ([[FTD-restpartijen-android-app-v2_7#Documentbeheer|Documentbeheer]])

### Phase 15 — Integratie: de app werkt als geheel en haalt de NFR's

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 15 — Integratie de app werkt als geheel en haalt de NFR's|algemene lijst]]

#### To-do
- [ ] Draai de coverage en lees de regeldekking van `pricing` en `security`
      ```bash
      # Windows; draait de tests van shared en schrijft het JaCoCo-rapport
      coverage-shared.bat
      ```
      Verwacht: `build/coverage/shared/index.html`, met minimaal 80% voor ViewModels en repository's. Uitleg: `samenwerken/android/uitleg-coverage-shared.md` ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A3]])
- [ ] Loop je schermen na op toegankelijkheid: `contentDescription`, aanraakdoelen van minimaal 48 dp ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A7]])
- [ ] Controleer het contrast in het thema: `RestpartijenColorsTest` is groen ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A7]])
- [ ] Doorloop je schermen in het Nederlands en in het Engels en zoek tekst die niet uit de resources komt ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A1]])
- [ ] Test het scenario "sensor ontbreekt": zonder vingerafdruklezer staat het gewone inlogscherm er ([[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's|§8.7]])
- [ ] Test de vingerafdruk op een echte telefoon, zodra O-14 is afgehandeld ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])

### Phase 16 — Oplevering: demofilm en inleveren

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 16 — Oplevering demofilm en inleveren|algemene lijst]]

#### To-do
- [ ] Neem je deel van de demofilm op: registreren, inloggen, ontgrendelen met de vingerafdruk, en een partij bekijken ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
