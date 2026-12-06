---
onderwerp: takenlijst van Stefan bij het FTD van de app v2.7 (Ontdekken, reserveringen, GPS en kaart)
tags: [takenlijst, proftaak, periode-2, android, kotlin-multiplatform]
status: actueel
oorsprong: samenwerking-eva-en-claude
aangemaakt: 2026-12-06
gewijzigd: 2026-12-06
gerelateerd:
  - "[[FTD-restpartijen-android-app-v2_7]]"
  - "[[FTD-restpartijen-android-app-v2_7-tasks]]"
type: takenlijst
title: "Takenlijst restpartijen app — Stefan"
description: "Eigen to-do's van Stefan bij FTD app v2.7, per phase van de algemene lijst: Ontdekken met GPS en kaart, reserveren, Mijn reserveringen en Reserveringsdetail, en de open punten van GB-2."
timestamp: 2026-12-06T00:00:00
---

# Takenlijst restpartijen app — Stefan

Bron: [[FTD-restpartijen-android-app-v2_7]]. De phases, hun DoD, de aanvullingen (A1 tot en met A4) en de begrippen (`<src>`, `<android>`, `<test>`) staan in de [[FTD-restpartijen-android-app-v2_7-tasks|algemene lijst]]. Elk item zegt wat en waarom; het hoe ontwerp je zelf.

De lijst volgt je epics; elke story is een phase met een eigen issue. Volgorde: de echte `reserve` van phase 7 (taak #168) is klein en Lonneke wacht erop. Doe die vroeg.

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

## Epic 2 — Mijn aanbod

Epic: [#160](https://github.com/renee77/restpartijen-api/issues/160) (van Eva; jij helpt bij één besluit)

### Phase 3 — US-03: een aanbieder ziet, wijzigt en verwijdert het eigen aanbod

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 3 — US-03 een aanbieder ziet, wijzigt en verwijdert het eigen aanbod|algemene lijst]]

#### To-do
- [ ] Beslis met Eva hoe een ViewModel zonder sessie "inloggen nodig" meldt met `LoginRetry`, als er nog geen `401` is geweest. Het geldt ook voor jouw scherm Reserveringen ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-19]])

## Epic 3 — Ontdekken

Epic: [#163](https://github.com/renee77/restpartijen-api/issues/163)

### Phase 5 — US-04: een afhaler vindt aanbod in de buurt, in een lijst en op de kaart

Story: [#164](https://github.com/renee77/restpartijen-api/issues/164). Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 5 — US-04 een afhaler vindt aanbod in de buurt, in een lijst en op de kaart|algemene lijst]]
Endpoint: `GET /products`

#### Voordat je begint
- [ ] Lees issue [#164](https://github.com/renee77/restpartijen-api/issues/164): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```
- [ ] Leg je wireframe van Ontdekken naast de acceptatiecriteria en noteer wat er verschilt ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-16]])

#### To-do
- [ ] Teken het klassendiagram van Ontdekken: scherm (lijst en kaart), `DiscoverViewModel`, `SearchRepository`, `LocationProvider`. De namen in §6 zijn een voorstel ([[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6]])
- [ ] Beslis waar je Adapter-pattern komt en teken het in het diagram ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-15]])
- [ ] Schrijf de repository-test voor `GET /products` in `<test>/reservation/data/`, met `MockEngine`: een `200` met partijen; de filters productsoort, maximumprijs en minimale houdbaarheid staan in de query; een fout uit het foutmodel. Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)|§5.3]])
- [ ] Bouw `SearchRepository` (interface en Ktor-versie) met DTO en app-model in `<src>/reservation/data/`, via `ApiClient.call` ([[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling|§11.2]])
- [ ] Reken de bedragen in de repository één keer om van euro's naar centen, afgerond op de dichtstbijzijnde cent ([[FTD-restpartijen-android-app-v2_7#11.1 Gebruik van de API|§11.1]])
- [ ] Schrijf de tests van `DiscoverViewModel` in `<test>/reservation/ui/`, met een fake repository en een fake `LocationProvider` met een vaste locatie: de lijst met afstand; een filter geeft alleen passende partijen; zonder locatie geen afstand; een netwerkfout geeft de melding met "Opnieuw". Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)|§5.3]])
- [ ] Bouw `DiscoverViewModel` in `<src>/reservation/ui/`. De afstand rekent de app zelf uit met de coördinaten van de aanbieder; de positie van de gebruiker blijft in het geheugen van de ViewModel ([[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10]])
- [ ] Bouw het stateless lijstscherm: naam, productsoort, actuele prijs via `formatPrice`, resterende houdbaarheid, afstand, en de drie filters ([[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)|§5.3]])
- [ ] Zet elke tekst in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml` ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Meld de klassen aan in `<src>/reservation/ReservationModule.kt`; `AppModuleTest` blijft groen ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-29]])
- [ ] Koppel `DiscoverRoute` in `<src>/navigation/AppNavigation.kt` aan het echte scherm; tikken op een partij zet `ProductDetailRoute(productId)` op de back stack, niets anders. Beide anderen reviewen ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A1]])
- [ ] Leg de interface `LocationProvider` vast in `<src>/reservation/data/` ([[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10]])
- [ ] Voeg de locatie-library en MapLibre Compose toe met een vaste versie in `libs.versions.toml` en `shared/module.yaml`. Controleer de namen in de documentatie van die versie ([[FTD-restpartijen-android-app-v2_7#8.6 Technische keuzes (A-08)|§8.6]])
- [ ] Bouw de Android-versie met `FusedLocationProviderClient` in `<android>/reservation/data/` en meld haar aan in `<android>/reservation/ReservationPlatformModule.kt` ([[FTD-restpartijen-android-app-v2_7#8.8 Platformcode|§8.8]])
- [ ] Vraag de locatietoestemmingen bij het openen van Ontdekken, volgens de vaste regel van §15: uitleg na de eerste weigering, geen knop naar de instellingen. Kijk eerst wat je uit `<android>/core/permission/` kunt hergebruiken ([[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]])
- [ ] Kies de tegelserver voor de kaart en lees zijn voorwaarden. Geef naam, adres en voorwaarden aan Eva voor §10 en §15 ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-6]])
- [ ] Bouw de kaart: elke aanbieder uit het resultaat als marker op de eigen coördinaten, de eigen positie alleen met toestemming; tikken op een marker opent Productdetail ([[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)|§5.3]])
- [ ] Controleer op de emulator, met de server uit, dat Ontdekken binnen 5 seconden de melding met "Opnieuw" toont en niet crasht ([[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's|§8.7]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Eva — O-12 beantwoord]]. Schrijf de UI-test "filter op maximumprijs toont alleen passende partijen" ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium na op de emulator en vink het af in issue [#164](https://github.com/renee77/restpartijen-api/issues/164) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #164` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Lever je deel voor het FTD aan bij Eva: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Epic 4 — Productdetail

Epic: [#165](https://github.com/renee77/restpartijen-api/issues/165) (het scherm is van Lonneke; de repository achter de knop is van jou). Deze taak is klein en Lonneke wacht erop: doe haar vroeg.

### Phase 7 — US-05: een afhaler reserveert een partij

Taak: [#168](https://github.com/renee77/restpartijen-api/issues/168), onder de epic [#165](https://github.com/renee77/restpartijen-api/issues/165). De story [#167](https://github.com/renee77/restpartijen-api/issues/167) van Lonneke wacht erop. Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 7 — US-05 een afhaler reserveert een partij|algemene lijst]]
Endpoint: `POST /reservations`

#### Voordat je begint
- [ ] Lees issue [#168](https://github.com/renee77/restpartijen-api/issues/168): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```

#### To-do
- [ ] Schrijf de repository-test voor `POST /reservations` in `<test>/reservation/data/`, met `MockEngine`: een `201` geeft een `Reservation` met `reservedPriceInCents`; een `409` geeft `ApiResult.Failure`. Eerst rood ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Bouw de echte versie van `ReservationRepository` in `<src>/reservation/data/`, via `ApiClient.call`. De interface in `<src>/core/reservation/ReservationRepository.kt` blijft ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A2]])
- [ ] Meld de echte versie aan in Koin in plaats van de fake; `AppModuleTest` blijft groen ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-29]])
- [ ] Verplaats `FakeReservationRepository.kt` van `<src>/core/reservation/` naar `<test>/core/reservation/`. De code van de fake blijft gelijk ([[FTD-restpartijen-android-app-v2_7#8.3 Modules en packages (A-14)|§8.3]])
- [ ] Draai `./kotlin test -m shared`, ktlint en `./kotlin build`. Verwacht: alles groen, geen meldingen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Open een pull request met `Closes #168`; hij raakt `core`, dus beide anderen reviewen (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Meld Lonneke dat de echte `reserve` op `main` staat ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A2]])

## Epic 5 — Mijn reserveringen en Reserveringsdetail

Epic: [#169](https://github.com/renee77/restpartijen-api/issues/169)

### Phase 8 — US-06: een afhaler ziet de eigen reserveringen en trekt er een in

Story: [#170](https://github.com/renee77/restpartijen-api/issues/170). Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 8 — US-06 een afhaler ziet de eigen reserveringen en trekt er een in|algemene lijst]]
Endpoints: `GET /reservations`, `DELETE /reservations/{id}`

#### Voordat je begint
- [ ] Lees issue [#170](https://github.com/renee77/restpartijen-api/issues/170): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```
- [ ] Leg je wireframes van Mijn reserveringen en Reserveringsdetail naast de acceptatiecriteria en noteer wat er verschilt ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-16]])
- [ ] Bevestig O-11: is "intrekken met `409`" de foutsituatie voor je UI-test? Meld het aan Eva voor §13 ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-11]])

#### To-do
- [ ] Teken het klassendiagram van Mijn reserveringen en Reserveringsdetail. Beslis daarin waar de lijst, intrekken en ophalen komen: in de interface in `core` of in een eigen interface in `reservation/data`. In `core` hoort alleen wat meerdere features delen ([[FTD-restpartijen-android-app-v2_7#8.3 Modules en packages (A-14)|§8.3]])
- [ ] Schrijf de repository-tests met `MockEngine`: `GET /reservations`; `DELETE /reservations/{id}` met `204` en `409`. Eerst rood ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Bouw die twee aanroepen in `<src>/reservation/data/`, via `ApiClient.call` ([[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling|§11.2]])
- [ ] Schrijf de tests van `ReservationViewModel` in `<test>/reservation/ui/`, met een fake repository: de lijst met de nieuwste eerst; intrekken met `204` haalt de reservering uit de lijst; `409` geeft de uitleg; zonder sessie "inloggen nodig". Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]])
- [ ] Bouw `ReservationViewModel` in `<src>/reservation/ui/`, met `LoginRetry` voor "inloggen nodig" ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A3]])
- [ ] Bouw het stateless scherm Mijn reserveringen: status en afhaalvenster per reservering, en intrekken met een bevestiging ([[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]])
- [ ] Koppel `ReservationsRoute` in `<src>/navigation/AppNavigation.kt` aan het echte scherm. Beide anderen reviewen ([[FTD-restpartijen-android-app-v2_7#8.4 Navigatie|§8.4]])
- [ ] Zet elke tekst in beide `strings.xml` ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Meld de klassen aan in `<src>/reservation/ReservationModule.kt`; `AppModuleTest` blijft groen ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-29]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Eva — O-12 beantwoord]]. Schrijf de UI-test voor de hoofdactie en de UI-test van de bij O-11 bevestigde foutsituatie ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium na op de emulator en vink het af in issue [#170](https://github.com/renee77/restpartijen-api/issues/170) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #170` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Lever je deel voor het FTD aan bij Eva: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

### Phase 9 — US-11: een afhaler bevestigt het ophalen

Story: [#171](https://github.com/renee77/restpartijen-api/issues/171). Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 9 — US-11 een afhaler bevestigt het ophalen|algemene lijst]]
Endpoint: `POST /reservations/{id}/collect`

#### Voordat je begint
- [ ] Lees issue [#171](https://github.com/renee77/restpartijen-api/issues/171): de acceptatiecriteria daar zijn de DoD van deze phase. Zet het issue in het project op "In progress" (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```

#### To-do
- [ ] Schrijf de repository-test met `MockEngine`: `POST /reservations/{id}/collect` met `200` en `422`. Eerst rood ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Bouw die aanroep in `<src>/reservation/data/`, via `ApiClient.call` ([[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling|§11.2]])
- [ ] Schrijf de ViewModel-tests: ophalen met `200` toont de bevestiging; `422` meldt "buiten het afhaalvenster". Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]])
- [ ] Breid de ViewModel uit tot die tests groen zijn ([[FTD-restpartijen-android-app-v2_7#8.2 Drie lagen en unidirectional data flow (A-09, tevens containerniveau C4)|§8.2]])
- [ ] Bouw het stateless scherm Reserveringsdetail, met ophalen bevestigen en een bevestigingsscherm dat de aanbieder kan zien ([[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]])
- [ ] Voeg de route voor Reserveringsdetail toe in `<src>/core/route/` en koppel haar in `<src>/navigation/AppNavigation.kt`. Beide anderen reviewen ([[FTD-restpartijen-android-app-v2_7#8.4 Navigatie|§8.4]])
- [ ] Zet de nieuwe teksten in beide `strings.xml` ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Eva — O-12 beantwoord]]. Schrijf de UI-test voor ophalen bevestigen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium na op de emulator en vink het af in issue [#171](https://github.com/renee77/restpartijen-api/issues/171) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #171` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Lever je deel voor het FTD aan bij Eva: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Gezamenlijk werk

### Phase 13 — Gezamenlijke basis: reviewpunten en open punten zijn afgehandeld

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 13 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|algemene lijst]]

#### To-do
- [ ] Werk de punten van issue #151 af (reviewpunten GB-2) en sluit het issue via een pull request (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Beslis S-02 uit issue #151: de limiet van `LoginRetry` per actie of per ViewModel. Geef de tekst aan Eva voor §8.5 (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Beslis O-24: schrijf je een test voor predictive back afbreken tijdens het inloggen, of blijft het een beschreven grens? ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-24]])
- [ ] Bevestig dat jij de eigenaar bent van het weghalen van `<src>/TemporaryScreens.kt` en de testknoppen in `AppNavigation.kt` (regel 5 van de weeklijst) (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])

### Phase 14 — Ontwerp: het FTD beschrijft wat er gebouwd is

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 14 — Ontwerp het FTD beschrijft wat er gebouwd is|algemene lijst]]

#### To-do
- [ ] Maak voor Adapter en voor Facade een klassendiagram en een sequencediagram, en vul in `docs/besluiten-ftd-app.md` in waar ze in de code staan ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] Lees het hele FTD en geef Eva je akkoord of je opmerkingen ([[FTD-restpartijen-android-app-v2_7#Documentbeheer|Documentbeheer]])

### Phase 15 — Integratie: de app werkt als geheel en haalt de NFR's

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 15 — Integratie de app werkt als geheel en haalt de NFR's|algemene lijst]]

#### To-do
- [ ] Verwijder `<src>/TemporaryScreens.kt` en de testknoppen in `<src>/navigation/AppNavigation.kt`, zodra elk echt scherm aan zijn route hangt. De routes en de tabs blijven ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-20]])
- [ ] Draai de coverage en lees de regeldekking van `reservation`
      ```bash
      # Windows; draait de tests van shared en schrijft het JaCoCo-rapport
      coverage-shared.bat
      ```
      Verwacht: `build/coverage/shared/index.html`, met minimaal 80% voor ViewModels en repository's. Uitleg: `samenwerken/android/uitleg-coverage-shared.md` ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A3]])
- [ ] Meet in Ontdekken, met de seeddata op de emulator, de tijd van het antwoord van de API tot de getekende lijst. Noteer de meting voor de testrapportage ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A4]])
- [ ] Loop je schermen na op toegankelijkheid: `contentDescription`, aanraakdoelen van minimaal 48 dp ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A7]])
- [ ] Doorloop je schermen in het Nederlands en in het Engels en zoek tekst die niet uit de resources komt ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A1]])
- [ ] Maak van het scenario "geen netwerk" een test ([[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's|§8.7]])
- [ ] Test het scenario "sensor ontbreekt": Ontdekken werkt zonder GPS ([[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's|§8.7]])
- [ ] Test de afstand en de kaart op een echte telefoon, zodra O-14 is afgehandeld ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])

### Phase 16 — Oplevering: demofilm en inleveren

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 16 — Oplevering demofilm en inleveren|algemene lijst]]

#### To-do
- [ ] Neem je deel van de demofilm op: zoeken met filters en kaart, reserveren, intrekken en het ophalen bevestigen ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
