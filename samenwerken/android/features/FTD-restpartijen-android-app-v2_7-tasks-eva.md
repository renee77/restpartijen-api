---
onderwerp: takenlijst van Eva bij het FTD van de app v2.7 (Partij toevoegen, Mijn aanbod, camera, en het FTD zelf)
tags: [takenlijst, proftaak, periode-2, android, kotlin-multiplatform]
status: actueel
oorsprong: samenwerking-eva-en-claude
aangemaakt: 2026-12-06
gewijzigd: 2026-12-06
gerelateerd:
  - "[[FTD-restpartijen-android-app-v2_7]]"
  - "[[FTD-restpartijen-android-app-v2_7-tasks]]"
  - "[[ftd-wijzigingen-week5]]"
  - "[[tweaks-voor-later]]"
type: takenlijst
title: "Takenlijst restpartijen app — Eva"
description: "Eigen to-do's van Eva bij FTD app v2.7, per phase van de algemene lijst: Partij toevoegen met de camera, Mijn aanbod, de open punten van GB-1 en het bijwerken van het FTD."
timestamp: 2026-12-06T00:00:00
---

# Takenlijst restpartijen app — Eva

Bron: [[FTD-restpartijen-android-app-v2_7]]. De phases, hun DoD, de aanvullingen (A1 tot en met A4) en de begrippen (`<src>`, `<android>`, `<test>`) staan in de [[FTD-restpartijen-android-app-v2_7-tasks|algemene lijst]]. Elk item zegt wat en waarom; het hoe ontwerp je zelf.

## Phase 0 — Voorbereiding: de basis waar de lijst op steunt, is nagekeken

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 0 — Voorbereiding de basis waar de lijst op steunt, is nagekeken|algemene lijst]]

### To-do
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

## Phase 1 — US-01, US-02: een aanbieder plaatst een partij, met of zonder scan

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 1 — US-01, US-02 een aanbieder plaatst een partij, met of zonder scan|algemene lijst]]

### Voordat je begint
- [ ] Zoek op GitHub of er al een issue voor deze story is. Is er geen, maak er dan één met de template `user-story` en de labels van de packages die je raakt (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```
- [ ] Leg je wireframe van dit scherm naast de acceptatiecriteria en noteer wat er verschilt ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-16]])

### To-do
- [ ] Teken het klassendiagram van Partij toevoegen: scherm, `AddProductViewModel`, `ProductRepository`, `BarcodeScanner`. Zo zie je vóór het bouwen welke klasse wat weet. De namen in §6 zijn een voorstel ([[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6]])
- [ ] Beslis waar je Strategy-pattern komt: scannen of handmatig invoeren, twee manieren achter één interface. Teken het in het klassendiagram ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-15]])
- [ ] Schrijf de repository-test voor `POST /products` in `<test>/product/data/ProductRepositoryTest.kt`, met `MockEngine`: een `201` en een `422` met `field`. Eerst rood ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Breid `<src>/product/data/ProductRepository.kt` en `KtorProductRepository.kt` uit met het plaatsen van een partij, via `ApiClient.call`. De bestaande `lookup` blijft ([[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling|§11.2]])
- [ ] Reken een bedrag in de repository één keer om van euro's naar centen en rond af op de dichtstbijzijnde cent; test het met `0,29` ([[FTD-restpartijen-android-app-v2_7#11.1 Gebruik van de API|§11.1]])
- [ ] Schrijf de tests van `AddProductViewModel` in `<test>/product/ui/`, met een fake repository: voorvullen na een geldige barcode; leeg formulier bij `404`, een leeg antwoord en `manualEntryRequired`; lege naam geeft een veldmelding zonder request; `422` zet de tekst bij het veld. Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Voeg de test toe dat een barcode die geen 7 tot 14 cijfers is, niet naar `lookup` gaat. Waarom: de barcode staat letterlijk in het pad ([[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10]])
- [ ] Bouw `AddProductViewModel` in `<src>/product/ui/` met de `UiState` in een `StateFlow`, tot de tests groen zijn ([[FTD-restpartijen-android-app-v2_7#8.2 Drie lagen en unidirectional data flow (A-09, tevens containerniveau C4)|§8.2]])
- [ ] Bouw het stateless scherm Partij toevoegen in `<src>/product/ui/`: het krijgt state en callbacks. Gebruik `PrimaryButton`, de laad- en foutonderdelen uit `core.ui` en kleuren uit `MaterialTheme` ([[FTD-restpartijen-android-app-v2_7#8.6 Technische keuzes (A-08)|§8.6]])
- [ ] Zet elke tekst van het scherm in `shared/composeResources/values/strings.xml` (Engels) en `values-nl/strings.xml` (Nederlands) ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Meld de ViewModel en de repository aan in `<src>/product/ProductModule.kt`
      ```bash
      # Draait ook AppModuleTest: elke afhankelijkheid heeft een definitie, geen type dubbel
      ./kotlin test -m shared
      ```
      Verwacht: `AppModuleTest` is groen ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-29]])
- [ ] Voeg de route voor Partij toevoegen toe in `<src>/core/route/` en koppel haar aan het scherm in `<src>/navigation/AppNavigation.kt`. Het scherm krijgt `onBack`, niet de back stack. Dit raakt `core` en `AppNavigation.kt`: beide anderen reviewen ([[FTD-restpartijen-android-app-v2_7#8.4 Navigatie|§8.4]])
- [ ] Laat de app bij `201` teruggaan naar Mijn aanbod ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Leg de interface `BarcodeScanner` vast in `<src>/product/data/` en schrijf een fake met een vaste barcode in `<test>/product/data/` ([[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10]])
- [ ] Voeg CameraX en ML Kit Barcode Scanning (gebundeld) toe met een vaste versie in `libs.versions.toml` en `shared/module.yaml`. Controleer de namen in de documentatie van die versie ([[FTD-restpartijen-android-app-v2_7#8.6 Technische keuzes (A-08)|§8.6]])
- [ ] Bouw de Android-scanner in `<android>/product/data/`: EAN-13, EAN-8, UPC-A en UPC-E; na de eerste herkende barcode stopt de analyse. Meld hem aan in `<android>/product/ProductPlatformModule.kt` ([[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10]])
- [ ] Vraag `CAMERA` op het moment van scannen, volgens de vaste regel van §15: uitleg na de eerste weigering, geen knop naar de instellingen. Kijk eerst wat je uit `<android>/core/permission/` kunt hergebruiken ([[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]])
- [ ] Toon zonder cameratoestemming de uitleg en de knop "Handmatig invoeren" ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Controleer dat geen camerabeeld wordt bewaard ([[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 8 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|O-12 beantwoord]]. Schrijf de twee UI-tests: "na het scannen is het formulier voorgevuld" en "lege naam geeft een melding" ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Schrijf de UI-test voor draaien: alle ingevulde velden blijven staan ([[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's|§8.7]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium van deze phase na op de emulator en noteer per criterium wat je zag ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #<nummer van je issue>` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Zet je deel voor het FTD in de weeklijst: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 2 — US-03, US-10: een aanbieder beheert het eigen aanbod en de openingstijden

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 2 — US-03, US-10 een aanbieder beheert het eigen aanbod en de openingstijden|algemene lijst]]

### Voordat je begint
- [ ] Zoek op GitHub of er al een issue voor deze story is. Is er geen, maak er dan één met de template `user-story` en de labels van de packages die je raakt (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Maak een nieuwe branch vanaf een verse `main` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
      ```bash
      # Haalt de laatste main op en maakt daar je branch van
      git switch main && git pull && git switch -c <naam-van-je-branch>
      ```
- [ ] Leg je wireframe van dit scherm naast de acceptatiecriteria en noteer wat er verschilt ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-16]])
- [ ] Beslis met Stefan hoe de ViewModel "inloggen nodig" meldt zonder sessie; dat is het gedeelde to-do van deze phase ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-19]])

### To-do
- [ ] Teken het klassendiagram van Mijn aanbod: scherm, `MyOfferViewModel`, `ProductRepository`, `OpeningHoursRepository`, `SessionStore` ([[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6]])
- [ ] Schrijf de repository-tests met `MockEngine` voor `GET /suppliers/{id}/products`, `PUT` en `DELETE /products/{id}`, elk met één fout uit het foutmodel. Eerst rood ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Breid `ProductRepository` en `KtorProductRepository` daarmee uit, via `ApiClient.call` ([[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling|§11.2]])
- [ ] Schrijf de test en daarna `OpeningHoursRepository` in `<src>/product/data/` voor `GET` en `PUT /suppliers/{id}/opening-hours`, met de `422` met `field` ([[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6]])
- [ ] Schrijf de tests van `MyOfferViewModel` met een fake repository en `FakeSessionStore`: de lijst van de aanbieder uit de sessie; wijzigen en verwijderen bij `LISTED`; beide uit bij `RESERVED`; `422` bij een dag; geen sessie. Eerst rood ([[FTD-restpartijen-android-app-v2_7#5.2 Mijn aanbod (US-03, US-10 — Eva)|§5.2]])
- [ ] Bouw `MyOfferViewModel` in `<src>/product/ui/`. Het `supplierId` komt uit de `SessionStore`, niet uit een argument ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A4]])
- [ ] Bouw het stateless scherm Mijn aanbod: per partij naam, actuele prijs via `formatPrice` en afhaalvenster; bij `RESERVED` uitgeschakelde acties met uitleg ([[FTD-restpartijen-android-app-v2_7#5.2 Mijn aanbod (US-03, US-10 — Eva)|§5.2]])
- [ ] Bouw het deel voor de openingstijden: per dag bekijken en wijzigen, met de eigen tekst bij de dag bij `422` ([[FTD-restpartijen-android-app-v2_7#5.2 Mijn aanbod (US-03, US-10 — Eva)|§5.2]])
- [ ] Zet elke tekst in beide `strings.xml` ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] Meld de nieuwe klassen aan in `<src>/product/ProductModule.kt`; `AppModuleTest` blijft groen ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-29]])
- [ ] Koppel `MyOfferRoute` in `<src>/navigation/AppNavigation.kt` aan het echte scherm, in plaats van het tijdelijke. Beide anderen reviewen ([[FTD-restpartijen-android-app-v2_7#8.4 Navigatie|§8.4]])
- [ ] Controleer op de emulator dat een partij uit Partij toevoegen in de lijst staat ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Start na: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 8 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|O-12 beantwoord]]. Schrijf de UI-test voor de hoofdactie van dit scherm en één foutsituatie ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai alle tests van de app met `./kotlin test -m shared`. Verwacht: alles groen ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Draai ktlint en `./kotlin build`. Verwacht: geen meldingen en geen warnings ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Loop elk acceptatiecriterium van deze phase na op de emulator en noteer per criterium wat je zag ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Open een pull request volgens `.github/pull_request_template.md`, met `Closes #<nummer van je issue>` (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A1 Werkafspraken van de groep|A1]])
- [ ] Zet je deel voor het FTD in de weeklijst: wat anders is gebouwd dan §5 en §6 zeggen, de echte klassennamen, het klassendiagram en een sequencediagram van de hoofdactie ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Leg je code, je keuzes en je testaanpak uit aan een groepsgenoot, zonder hulp ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 8 — Gezamenlijke basis: reviewpunten en open punten zijn afgehandeld

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 8 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|algemene lijst]]

### To-do
- [ ] Rond issue #153 af: laat PR #156 reviewen door Lonneke en Stefan en merge hem (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Test opnieuw of een UI-test draait met Kotlin Toolchain 0.14.1; noteer de foutmelding als het niet lukt. Het FTD testte alleen 0.13.0 ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-12]])
- [ ] Leg de vraag over de UI-tests voor aan de vakdocent, met [[voorleggen-paul-proef-android]]. Zet het antwoord in de weeklijst ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-12]])
- [ ] Maak met het antwoord één voorbeeld-UI-test groen en vertel de anderen hoe ze hem draaien. Dit maakt GB-6 af ([[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|GB-6]])
- [ ] Zoek uit hoe een echte telefoon de API bereikt: het certificaat geldt alleen voor `localhost`, `127.0.0.1` en `10.0.2.2`. Leg de opties eerst aan de groep voor; kies daarna ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-14]])
- [ ] Zoek uit hoe Android Lint draait met de Kotlin Toolchain, of leg vast dat het niet kan ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-15]])
- [ ] Zet Dependabot aan in GitHub. Dit wijzigt een instelling van de repository; stem het af met de eigenaar van de repository ([[FTD-restpartijen-android-app-v2_7#16.5 Secrets en afhankelijkheden|§16.5]])
- [ ] Beslis of je de barcode in `KtorProductRepository.lookup` codeert. Zo ja: eerst een test met een `/` en een `?` in de barcode. Zo nee: beschrijf het als geaccepteerd ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-25]])

## Phase 9 — Ontwerp: het FTD beschrijft wat er gebouwd is

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 9 — Ontwerp het FTD beschrijft wat er gebouwd is|algemene lijst]]

### To-do
- [ ] Kijk voor regel 6 van de weeklijst de Javadoc van `AndroidKeysetManager` in Tink 1.20.0 na (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Loop de regels 1 tot en met 8 van [[ftd-wijzigingen-week5]] door en verwerk wat een "ja" heeft in een nieuwe FTD-versie, met een regel in de revisiehistorie (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Beslis waar de diagrammen per feature in het FTD komen (open vraag 2 van de algemene lijst) ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-5]])
- [ ] Zet per afgeronde feature het aangeleverde deel in het FTD: acceptatiecriteria, de rij in §6, klassendiagram en sequencediagram ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Maak voor Strategy en voor Chain of Responsibility een klassendiagram en een sequencediagram ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] Kijk de beweringen met "(Claude, na te kijken)" in §8.6 na (Coil 3 multiplatform; `res/values`), of schrap ze ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-8]])
- [ ] Loop elke bron in §20 na en haal de bronnen weg die nergens worden aangehaald ([[FTD-restpartijen-android-app-v2_7#20. Bronnen|§20]])
- [ ] Werk de tabel met open punten bij: elk afgehandeld punt naar "Afgehandeld", met de uitkomst ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|§19.2]])
- [ ] Vraag Stefan en Lonneke het document te lezen en zet hun akkoord in Documentbeheer ([[FTD-restpartijen-android-app-v2_7#Documentbeheer|Documentbeheer]])
- [ ] Werk `samenwerken/afspraken-app.md` bij naar de laatste FTD-versie (A-23 heet nu `core.route`; A-31 tot en met A-33 ontbreken) (aanvulling, [[FTD-restpartijen-android-app-v2_7-tasks#A4 Het FTD op main en de afsprakenlijst|A4]])

## Phase 10 — Integratie: de app werkt als geheel en haalt de NFR's

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 10 — Integratie de app werkt als geheel en haalt de NFR's|algemene lijst]]

### To-do
- [ ] Draai de coverage en lees de regeldekking van `product` en van je deel van `core`
      ```bash
      # Draait de tests van shared en schrijft het JaCoCo-rapport
      ./coverage-shared.sh
      ```
      Verwacht: `build/coverage/shared/index.html`, met minimaal 80% voor ViewModels en repository's. Als het misgaat: de scripts hebben `java` en `jar` op het `PATH` nodig ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A3]])
- [ ] Loop je twee schermen na op toegankelijkheid: `contentDescription`, aanraakdoelen van minimaal 48 dp ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A7]])
- [ ] Doorloop je twee schermen in het Nederlands en in het Engels en zoek tekst die niet uit de resources komt ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A1]])
- [ ] Test het scenario "sensor ontbreekt" voor de camera: Partij toevoegen werkt zonder camera ([[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's|§8.7]])
- [ ] Test Partij toevoegen met de camera op een echte telefoon, zodra O-14 is afgehandeld ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])

## Phase 11 — Oplevering: demofilm en inleveren

Status en DoD: [[FTD-restpartijen-android-app-v2_7-tasks#Phase 11 — Oplevering demofilm en inleveren|algemene lijst]]

### To-do
- [ ] Neem je deel van de demofilm op: een partij plaatsen met een scan, en je aanbod beheren ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
