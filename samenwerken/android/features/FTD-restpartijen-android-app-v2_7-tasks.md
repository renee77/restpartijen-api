---
onderwerp: gezamenlijke takenlijst bij het FTD van de app v2.7, per feature, voor Eva, Lonneke en Stefan
tags: [takenlijst, proftaak, periode-2, android, kotlin-multiplatform]
status: actueel
oorsprong: samenwerking-eva-en-claude
aangemaakt: 2026-12-06
gewijzigd: 2026-12-06
gerelateerd:
  - "[[FTD-restpartijen-android-app-v2_7]]"
  - "[[FTD-restpartijen-android-app-v2_7-tasks-eva]]"
  - "[[FTD-restpartijen-android-app-v2_7-tasks-lonneke]]"
  - "[[FTD-restpartijen-android-app-v2_7-tasks-stefan]]"
  - "[[ftd-wijzigingen-week5]]"
type: takenlijst
title: "Takenlijst restpartijen app — algemeen"
description: "Gezamenlijke takenlijst bij FTD app v2.7: alle phases met hun DoD, de gedeelde to-do's, aanvullingen, dekking en open vragen. De eigen to-do's staan in de lijsten van Eva, Lonneke en Stefan."
timestamp: 2026-12-06T00:00:00
---

# Takenlijst restpartijen app — algemeen

Bron: [[FTD-restpartijen-android-app-v2_7]] (v2.7, 6 december 2026; op `main` sinds de merge van PR #150 op 6 december: `docs/FTD-restpartijen-android-app-v2_7.md`). Variant: team. Plafond: alles wat nog nodig is om het FTD af te ronden: de zeven features bouwen tot de Definition of Done van §7, de open punten van §19.2, de NFR's, de succescriteria van §1.5 en de oplevering.

**Stand op 6 december** (gelezen op `origin/main` en de branch `core/issue153`). De gezamenlijke basis staat in `core`. Van de features staat er alleen: `ProductRepository.lookup` met een test (Eva), het tijdelijke inlogscherm (Lonneke, A-32) en de routes en tabs (Stefan). De mappen `ui/` van `product`, `reservation` en `pricing` zijn leeg. Voor de zeven stories bestaat nog geen issue op GitHub. Open issues: #109 met #115, #151 tot en met #155. Open pull request: #156.

## Leeswijzer

- **Markering.** Elk item eindigt met een link naar de plek in het FTD (zoals §5.1), of met `(aanvulling, A1)`: dan staat het niet in het FTD en legt [[#Aanvullingen]] uit waarom het er toch staat.
- **Wie.** Een phase wordt hier gesloten, met de DoD. Je eigen to-do's staan in je eigen lijst; de regel `Toegewezen` linkt erheen. Een item zegt *wat* en *waarom*. Het *hoe* ontwerp je zelf: je moet je code zelfstandig kunnen toelichten (§7).
- **`Phase` en `fase`.** Een `Phase` is een deel van deze lijst. `Fase 1, 2 en 3` zijn de perioden uit §3 van het FTD. Alle feature-phases horen in fase 2 (tot en met 27 december); alles is af op 10 januari.

## Aanvullingen

### A1 Werkafspraken van de groep
- **Wat het FTD niet zegt.** Dat elke story een issue krijgt, dat elke pull request een nieuwe branch vanaf een verse `main` is, wie moet reviewen en hoe de pull request naar het issue verwijst.
- **Waarom de lijst het nodig heeft.** §7 vraagt een merge via een pull request met review. De afspraken daarover staan in `samenwerken/afspraken-app.md` (Werkafspraken) en in `CLAUDE.md` van de repository. Raakt een pull request `core/`, `App.kt`, `AppModule.kt`, `AppNavigation.kt`, `strings.xml`, `libs.versions.toml` of een `module.yaml`, dan reviewen beide anderen.
- **Wie bevestigt.** De profgroep.

### A2 Volgorde binnen een feature
- **Wat het FTD niet zegt.** In welke volgorde je de lagen van een scherm bouwt.
- **Waarom de lijst het nodig heeft.** De lijst moet een volgorde hebben. Gekozen: eerst één dunne route door alle lagen (repository, ViewModel, scherm, navigatie) voor de hoofdactie, daarna de foutsituaties en de sensor. Zo is er vroeg iets te zien op de emulator en kan elke stap rood vóór groen (§13). Je mag de volgorde binnen je eigen phase omgooien.
- **Wie bevestigt.** De eigenaar van de feature.

### A3 Reviewpunten van 6 december en de weeklijst
- **Wat het FTD niet zegt.** De review van 6 december leverde de issues #151 tot en met #155 op, en acht regels in [[ftd-wijzigingen-week5]] die nog niet in v2.7 staan.
- **Waarom de lijst het nodig heeft.** Het FTD is pas af als het beschrijft wat er gebouwd is (A-02). Deze punten raken §8.3, §8.8, §11.1, §16.3, §16.6 en O-20. De inhoud van de issues #151, #152, #154 en #155 is voor deze lijst niet gelezen; de items verwijzen naar het issue.
- **Wie bevestigt.** Eva (weeklijst); ieder voor het eigen issue.

### A4 Het FTD op main en de afsprakenlijst
- **Wat het FTD niet zegt.** Dat `samenwerken/afspraken-app.md` de korte versie van de besluiten is. Die lijst heeft de stand van 22 november en noemt v2.6 en `core.navigation`; v2.7 staat sinds 6 december op `main` (PR #150).
- **Waarom de lijst het nodig heeft.** Lonneke en Stefan lezen de afspraken in de repository. Een lijst die achterloopt op het FTD geeft twee waarheden.
- **Wie bevestigt.** Eva.

## Begrippen

- `<src>` staat voor `shared/src/nl/restpartijen/app`, `<android>` voor `shared/src@android/nl/restpartijen/app` en `<test>` voor `shared/test/nl/restpartijen/app` ([[FTD-restpartijen-android-app-v2_7#8.3 Modules en packages (A-14)|§8.3]]).
- **Rood vóór groen**: je schrijft eerst de test, draait hem en ziet hem falen om de reden die je verwacht. Dan pas de code ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]]).
- **Fake**: een nepversie van een interface voor in een test. We gebruiken fakes, geen mocks ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]]).
- Op Windows is `./kotlin` overal `.\kotlin.bat` en `./coverage-shared.sh` is `coverage-shared.bat`.
- De overige begrippen staan in [[FTD-restpartijen-android-app-v2_7#18. Begrippenlijst|§18]] van het FTD.

## Phase 0 — Voorbereiding: de basis waar de lijst op steunt, is nagekeken

Basis: [[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|§9]], [[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]], [[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|§14]], [[FTD-restpartijen-android-app-v2_7#11.1 Gebruik van de API|§11.1]]
Raakt: niets in de repository; alleen je eigen machine
Start na: –
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 0 — Voorbereiding de basis waar de lijst op steunt, is nagekeken|Eva]], [[FTD-restpartijen-android-app-v2_7-tasks-lonneke#Phase 0 — Voorbereiding de basis waar de lijst op steunt, is nagekeken|Lonneke]], [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 0 — Voorbereiding de basis waar de lijst op steunt, is nagekeken|Stefan]]

Wat voor deze lijst is nagekeken (6 december): de bestanden waar het FTD naar verwijst, bestaan (`docs/besluiten-ftd-app.md`, `samenwerken/android/fouttekst-tabel.md`, `samenwerken/android/uitleg-coverage-shared.md`, `coverage-shared.sh` en `.bat`), en de commando's staan in `README.md`. Niet gedraaid: de build, de tests en de coverage. Dat doet ieder zelf in deze phase.

### DoD
- [ ] Bij ieder van de drie is `./kotlin build` groen op een verse `main`; bewijs: de laatste regel van de uitvoer ([[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|GB-4]])
- [ ] Bij ieder zijn de tests van de app groen; bewijs: uitvoer van `./kotlin test -m shared` ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Bij ieder geeft ktlint 1.8.0 nul meldingen; bewijs: `ktlint --version` en lege uitvoer van de controle ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] Bij ieder haalt de app op de emulator de producten op via `https://10.0.2.2:8443/api/v1/`; bewijs: de regel `<-- 200 OK` in Logcat, tag `Ktor Client` ([[FTD-restpartijen-android-app-v2_7#11.3 Https|§11.3]])
- [ ] Bij ieder maakt het coveragescript het rapport `build/coverage/shared/index.html` ([[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|GB-7]])
- [ ] Ieder heeft de eigen endpoints en de request-flow in FTD v3 §10.1 en §18.4 gelezen ([[FTD-restpartijen-android-app-v2_7#11.1 Gebruik van de API|§11.1]])

## Phase 1 — US-01, US-02: een aanbieder plaatst een partij, met of zonder scan

Basis: [[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]], [[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6 (US-01, US-02)]], [[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10 Camera]], [[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]]
Raakt: `<src>/product/`, `<android>/product/`, `<test>/product/`, `<src>/navigation/AppNavigation.kt`, `shared/composeResources/values*/strings.xml`, `shared/module.yaml` en `libs.versions.toml` (CameraX, ML Kit), `android/src/AndroidManifest.xml` (`CAMERA`)
Start na: phase 0
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 1 — US-01, US-02 een aanbieder plaatst een partij, met of zonder scan|Eva]]

### DoD
- [ ] Na het scannen van een geldige barcode zijn productnaam en allergenen voorgevuld; bewijs: emulator, en de UI-test "na het scannen is het formulier voorgevuld" ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Bij `404`, een leeg antwoord of `manualEntryRequired` blijft het formulier leeg en kan de aanbieder toch plaatsen; bewijs: unit test van de ViewModel ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Zonder cameratoestemming staan er een uitleg en de knop "Handmatig invoeren"; bewijs: emulator met geweigerde toestemming ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Een barcode die geen 7 tot 14 cijfers is, gaat niet naar `lookup`; bewijs: unit test van de ViewModel, eerst rood ([[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10]])
- [ ] Een lege productnaam geeft een melding bij het veld en er gaat geen request; bewijs: UI-test "lege naam geeft een melding" ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Bij `422` staat er een eigen tekst bij het veld dat `field` noemt; bewijs: unit test ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Bij `201` gaat de app terug naar Mijn aanbod; bewijs: emulator. Dat de partij in de lijst staat, wordt in phase 2 afgevinkt ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Geen camerabeeld wordt bewaard en alleen de barcode gaat naar de API; bewijs: review van de scannercode ([[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]])
- [ ] De test van de scanner gebruikt een fake `BarcodeScanner` met een vaste barcode ([[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10]])
- [ ] De unit tests van de ViewModel en de repository zijn groen, met minimaal één foutsituatie; bewijs: uitvoer van `./kotlin test -m shared` ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De UI-test voor de hoofdactie is groen; bewijs: de testuitvoer. Pas af te vinken als O-12 is beantwoord (phase 8) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Alle teksten van deze schermen staan in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml`; bewijs: de review van de pull request ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] ktlint geeft nul meldingen en `./kotlin build` is groen zonder warnings; bewijs: de uitvoer ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Het deel van deze story voor het FTD is aangeleverd: acceptatiecriteria, de rij in §6, klassendiagram en sequencediagram ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De code is gemerged via een pull request met review volgens de afspraak van de groep ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De eigenaar heeft code, keuzes en testaanpak zonder hulp toegelicht aan een groepsgenoot; bewijs: datum en naam ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 2 — US-03, US-10: een aanbieder beheert het eigen aanbod en de openingstijden

Basis: [[FTD-restpartijen-android-app-v2_7#5.2 Mijn aanbod (US-03, US-10 — Eva)|§5.2]], [[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6 (US-03, US-10)]], [[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A4]], [[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-19]]
Raakt: `<src>/product/`, `<test>/product/`, `<src>/navigation/AppNavigation.kt`, `shared/composeResources/values*/strings.xml`
Start na: phase 0. O-19 is beslist vóór de ViewModel van Mijn aanbod wordt gebouwd
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 2 — US-03, US-10 een aanbieder beheert het eigen aanbod en de openingstijden|Eva]], [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 2 — US-03, US-10 een aanbieder beheert het eigen aanbod en de openingstijden|Stefan]] (O-19)

### Gedeelde to-do
- [ ] Eva en Stefan beslissen hoe de ViewModel van Mijn aanbod "inloggen nodig" meldt als er geen sessie is, en dus geen `supplierId` om een verzoek mee te doen. Leg het besluit vast voor §8.5 ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-19]])

### DoD
- [ ] Het scherm toont de partijen met status `LISTED` en `RESERVED` van de ingelogde aanbieder, met naam, actuele prijs en afhaalvenster; bewijs: emulator met een seedaccount van een aanbieder ([[FTD-restpartijen-android-app-v2_7#5.2 Mijn aanbod (US-03, US-10 — Eva)|§5.2]])
- [ ] Het `supplierId` komt uit de `SessionStore`; bewijs: unit test met `FakeSessionStore` ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A4]])
- [ ] Een partij die net is geplaatst in Partij toevoegen, staat in de lijst; bewijs: emulator ([[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)|§5.1]])
- [ ] Een `LISTED` partij is te wijzigen en te verwijderen; bij een `RESERVED` partij zijn beide acties uitgeschakeld, met uitleg; bewijs: UI-test of emulator ([[FTD-restpartijen-android-app-v2_7#5.2 Mijn aanbod (US-03, US-10 — Eva)|§5.2]])
- [ ] De openingstijden zijn per dag te bekijken en te wijzigen; bij `422` staat er een eigen tekst bij die dag; bewijs: unit test en emulator ([[FTD-restpartijen-android-app-v2_7#5.2 Mijn aanbod (US-03, US-10 — Eva)|§5.2]])
- [ ] Zonder sessie meldt het scherm "inloggen nodig" zoals bij O-19 besloten; bewijs: unit test ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-19]])
- [ ] Een prijs staat op het scherm via `formatPrice`, met de taal van het toestel; bewijs: review ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-28]])
- [ ] De unit tests van de ViewModel en de repository zijn groen, met minimaal één foutsituatie; bewijs: uitvoer van `./kotlin test -m shared` ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De UI-test voor de hoofdactie is groen; bewijs: de testuitvoer. Pas af te vinken als O-12 is beantwoord (phase 8) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Alle teksten van deze schermen staan in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml`; bewijs: de review van de pull request ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] ktlint geeft nul meldingen en `./kotlin build` is groen zonder warnings; bewijs: de uitvoer ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Het deel van deze story voor het FTD is aangeleverd: acceptatiecriteria, de rij in §6, klassendiagram en sequencediagram ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De code is gemerged via een pull request met review volgens de afspraak van de groep ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De eigenaar heeft code, keuzes en testaanpak zonder hulp toegelicht aan een groepsgenoot; bewijs: datum en naam ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 3 — US-04: een afhaler vindt aanbod in de buurt, in een lijst en op de kaart

Basis: [[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)|§5.3]], [[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6 (US-04)]], [[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10 GPS]], [[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A1]], [[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]], [[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-6]]
Raakt: `<src>/reservation/`, `<android>/reservation/`, `<test>/reservation/`, `<src>/navigation/AppNavigation.kt`, `shared/composeResources/values*/strings.xml`, `shared/module.yaml` en `libs.versions.toml` (MapLibre Compose, de locatie-library), `android/src/AndroidManifest.xml` (locatietoestemmingen)
Start na: phase 0
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 3 — US-04 een afhaler vindt aanbod in de buurt, in een lijst en op de kaart|Stefan]]

### DoD
- [ ] De lijst toont per partij naam, productsoort, actuele prijs, resterende houdbaarheid en afstand; bewijs: emulator met seeddata ([[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)|§5.3]])
- [ ] Filters op productsoort, maximumprijs en minimale houdbaarheid gaan mee in `GET /products`; bewijs: repository-test met `MockEngine` die de query controleert, en de UI-test "filter op maximumprijs toont alleen passende partijen" ([[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)|§5.3]])
- [ ] Zonder locatietoestemming toont de lijst geen afstand en de kaart geen eigen positie; de rest werkt; bewijs: emulator met geweigerde toestemming en een unit test met een fake `LocationProvider` ([[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)|§5.3]])
- [ ] De kaart toont elke aanbieder als marker; tikken opent Productdetail met alleen het `productId`; bewijs: emulator ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A1]])
- [ ] De positie van de gebruiker gaat nooit naar de API; bewijs: de repository-test laat zien dat het request geen coördinaten van de gebruiker bevat ([[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]])
- [ ] De tegelserver en zijn voorwaarden zijn gekozen en staan klaar voor §10 en §15 ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-6]])
- [ ] Is de API onbereikbaar, dan toont Ontdekken binnen 5 seconden een melding met "Opnieuw"; bewijs: emulator met de server uit ([[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's|§8.7]])
- [ ] De unit tests van de ViewModel en de repository zijn groen, met minimaal één foutsituatie; bewijs: uitvoer van `./kotlin test -m shared` ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De UI-test voor de hoofdactie is groen; bewijs: de testuitvoer. Pas af te vinken als O-12 is beantwoord (phase 8) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Alle teksten van deze schermen staan in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml`; bewijs: de review van de pull request ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] ktlint geeft nul meldingen en `./kotlin build` is groen zonder warnings; bewijs: de uitvoer ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Het deel van deze story voor het FTD is aangeleverd: acceptatiecriteria, de rij in §6, klassendiagram en sequencediagram ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De code is gemerged via een pull request met review volgens de afspraak van de groep ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De eigenaar heeft code, keuzes en testaanpak zonder hulp toegelicht aan een groepsgenoot; bewijs: datum en naam ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 4 — US-07, US-05: een afhaler bekijkt een partij en reserveert

Basis: [[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]], [[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6 (US-07, US-05)]], [[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A1, K-A2, K-A3]]
Raakt: `<src>/pricing/`, `<test>/pricing/`, `<src>/reservation/data/`, `<test>/reservation/data/`, `<src>/core/reservation/FakeReservationRepository.kt`, `<src>/navigation/AppNavigation.kt`, `shared/composeResources/values*/strings.xml`
Start na: phase 0. De knop werkt eerst met `FakeReservationRepository`; de echte `reserve` komt van Stefan
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-lonneke#Phase 4 — US-07, US-05 een afhaler bekijkt een partij en reserveert|Lonneke]], [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 4 — US-07, US-05 een afhaler bekijkt een partij en reserveert|Stefan]]

### Gedeelde to-do
- [ ] Stefan meldt Lonneke dat de echte `ReservationRepository.reserve` op `main` staat en in Koin is aangemeld; Lonneke test de knop daarna opnieuw op de emulator ([[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features|K-A2]])

### DoD
- [ ] Het scherm toont oorspronkelijke prijs, kortingspercentage en actuele prijs zoals de API ze geeft; bewijs: de UI-test "Productdetail toont de prijsopbouw" ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] Een partij met status `EXPIRED` toont "niet meer beschikbaar" en geen knop "Reserveren"; bewijs: unit test en UI-test of emulator ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] "Reserveren" zonder geldig token opent het inlogscherm; na inloggen is de reservering alsnog gedaan; bewijs: unit test van de ViewModel met `LoginRetry`, en emulator ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] Bij `201` toont de app de reservering met de vastgelegde prijs en het afhaalvenster ([[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)|§5.4]])
- [ ] Bij `409` staat er een melding en zijn de gegevens ververst; bewijs: de UI-test "reserveren met `409`" van Lonneke ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] De echte `reserve` geeft een `409` door als `ApiResult.Failure`; bewijs: de repository-test van Stefan met `MockEngine` ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] `FakeReservationRepository` staat in `<test>/core/reservation/` en niet meer in `<src>/` ([[FTD-restpartijen-android-app-v2_7#8.3 Modules en packages (A-14)|§8.3]])
- [ ] `pricing` gebruikt niets uit `reservation`: alleen `core`; bewijs: de imports in `<src>/pricing/` ([[FTD-restpartijen-android-app-v2_7#8.3 Modules en packages (A-14)|§8.3]])
- [ ] De unit tests van de ViewModel en de repository zijn groen, met minimaal één foutsituatie; bewijs: uitvoer van `./kotlin test -m shared` ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De UI-test voor de hoofdactie is groen; bewijs: de testuitvoer. Pas af te vinken als O-12 is beantwoord (phase 8) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Alle teksten van deze schermen staan in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml`; bewijs: de review van de pull request ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] ktlint geeft nul meldingen en `./kotlin build` is groen zonder warnings; bewijs: de uitvoer ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Het deel van deze story voor het FTD is aangeleverd: acceptatiecriteria, de rij in §6, klassendiagram en sequencediagram ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De code is gemerged via een pull request met review volgens de afspraak van de groep ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De eigenaar heeft code, keuzes en testaanpak zonder hulp toegelicht aan een groepsgenoot; bewijs: datum en naam ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 5 — US-06, US-11: een afhaler beheert reserveringen en bevestigt het ophalen

Basis: [[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]], [[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6 (US-06, US-11)]], [[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-11]]
Raakt: `<src>/reservation/`, `<test>/reservation/`, `<src>/core/route/`, `<src>/navigation/AppNavigation.kt`, `shared/composeResources/values*/strings.xml`
Start na: phase 0
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 5 — US-06, US-11 een afhaler beheert reserveringen en bevestigt het ophalen|Stefan]]

### DoD
- [ ] De lijst toont de eigen reserveringen, de nieuwste eerst, met status en afhaalvenster; bewijs: unit test en emulator ([[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]])
- [ ] Intrekken vraagt om bevestiging; bij `204` verdwijnt de reservering uit de lijst ([[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]])
- [ ] Bij `409` legt de melding uit dat de reservering al is afgehandeld; bewijs: de UI-test van Stefan, als O-11 zo is bevestigd ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-11]])
- [ ] Ophalen bevestigen toont bij `200` een bevestigingsscherm dat de aanbieder kan zien ([[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]])
- [ ] Bij `422` meldt de app dat het moment buiten het afhaalvenster valt; bewijs: unit test ([[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)|§5.5]])
- [ ] Zonder sessie meldt het scherm "inloggen nodig"; bewijs: unit test ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-33]])
- [ ] De unit tests van de ViewModel en de repository zijn groen, met minimaal één foutsituatie; bewijs: uitvoer van `./kotlin test -m shared` ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De UI-test voor de hoofdactie is groen; bewijs: de testuitvoer. Pas af te vinken als O-12 is beantwoord (phase 8) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Alle teksten van deze schermen staan in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml`; bewijs: de review van de pull request ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] ktlint geeft nul meldingen en `./kotlin build` is groen zonder warnings; bewijs: de uitvoer ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Het deel van deze story voor het FTD is aangeleverd: acceptatiecriteria, de rij in §6, klassendiagram en sequencediagram ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De code is gemerged via een pull request met review volgens de afspraak van de groep ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De eigenaar heeft code, keuzes en testaanpak zonder hulp toegelicht aan een groepsgenoot; bewijs: datum en naam ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 6 — US-12, US-13: een gebruiker logt in of maakt een account

Basis: [[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]], [[FTD-restpartijen-android-app-v2_7#4.2 Nieuwe stories (Lonneke)|US-12, US-13]], [[FTD-restpartijen-android-app-v2_7#6. Traceability matrix|§6 (US-12, US-13)]], [[FTD-restpartijen-android-app-v2_7#16.1 Authenticatie en sessie|§16.1]]
Raakt: `<src>/security/`, `<test>/security/`, `<src>/navigation/AppNavigation.kt`, `shared/composeResources/values*/strings.xml`
Start na: phase 0
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-lonneke#Phase 6 — US-12, US-13 een gebruiker logt in of maakt een account|Lonneke]]

### DoD
- [ ] Inloggen met een juist e-mailadres en wachtwoord zet token, rol en bij een aanbieder het `supplierId` in de `SessionStore`, en de actie die wachtte gaat door; bewijs: unit test en emulator met de seedaccounts ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Bij `401` staat er één melding die niet zegt welk veld fout is; bewijs: unit test. Deze `401` wist geen sessie ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Een wachtwoord korter dan 8 tekens geeft de melding bij het veld; bewijs: de UI-test "te kort wachtwoord" ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Bij `409` meldt de app dat het e-mailadres al bestaat; bewijs: unit test ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Na `201` bij registreren is de gebruiker direct ingelogd ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Uitloggen wist het token; Reserveringen en Mijn aanbod vragen weer om inloggen; bewijs: emulator ([[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)|§5.6]])
- [ ] Het wachtwoord wordt nergens bewaard of gelogd; bewijs: review en Logcat tijdens het inloggen ([[FTD-restpartijen-android-app-v2_7#16.1 Authenticatie en sessie|§16.1]])
- [ ] Het tijdelijke inlogscherm met de twee testknoppen is weg ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-20]])
- [ ] De unit tests van de ViewModel en de repository zijn groen, met minimaal één foutsituatie; bewijs: uitvoer van `./kotlin test -m shared` ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De UI-test voor de hoofdactie is groen; bewijs: de testuitvoer. Pas af te vinken als O-12 is beantwoord (phase 8) ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Alle teksten van deze schermen staan in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml`; bewijs: de review van de pull request ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] ktlint geeft nul meldingen en `./kotlin build` is groen zonder warnings; bewijs: de uitvoer ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Het deel van deze story voor het FTD is aangeleverd: acceptatiecriteria, de rij in §6, klassendiagram en sequencediagram ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De code is gemerged via een pull request met review volgens de afspraak van de groep ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De eigenaar heeft code, keuzes en testaanpak zonder hulp toegelicht aan een groepsgenoot; bewijs: datum en naam ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 7 — US-14: een gebruiker ontgrendelt de app met de vingerafdruk

Basis: [[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)|§5.7]], [[FTD-restpartijen-android-app-v2_7#4.2 Nieuwe stories (Lonneke)|US-14]], [[FTD-restpartijen-android-app-v2_7#10. Sensoren|§10 Vingerafdruk]], [[FTD-restpartijen-android-app-v2_7#16.3 Versleuteling|§16.3]], [[FTD-restpartijen-android-app-v2_7#15. Privacy by design|§15]], [[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-7, O-10, O-18]]
Raakt: `<src>/security/`, `<android>/security/`, `<test>/security/`, `shared/module.yaml` en `libs.versions.toml` (AndroidX Biometric)
Start na: phase 6. US-14 is een Should-story: bij achterstand kan zij vervallen; dat besluit de profgroep op een zaterdag (R-A4, R-A5)
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-lonneke#Phase 7 — US-14 een gebruiker ontgrendelt de app met de vingerafdruk|Lonneke]]

### DoD
- [ ] Bij het openen van de app met een bewaard token vraagt de app om een vingerafdruk; na herkenning is de gebruiker ingelogd; bewijs: emulator met `finger touch` ([[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)|§5.7]])
- [ ] Mislukt de herkenning, of heeft het toestel geen biometrie, dan staat het gewone inlogscherm er; bewijs: UT-L3 met een fake `BiometricUnlock` ([[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)|§5.7]])
- [ ] Na de eerste login met wachtwoord biedt de app de vingerafdruk aan. Ja: een vingerafdruk is nodig om het token op te slaan. Nee: het token staat niet op het toestel; bewijs: unit test en emulator (app sluiten en opnieuw openen) ([[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)|§5.7]])
- [ ] Wie de vraag om een vingerafdruk wegklikt, gaat verder als bezoeker ([[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)|§5.7]])
- [ ] Een verlopen token (`401`) wordt gewist en de app vraagt het wachtwoord; O-10 is daarmee bevestigd ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-10]])
- [ ] De sleutel eist een vingerafdruk bij elk gebruik en loopt via een `CryptoObject`; bewijs: review van de code in `<android>/security/data/` ([[FTD-restpartijen-android-app-v2_7#16.3 Versleuteling|§16.3]])
- [ ] O-18 is beslist: wat er op een toestel zonder biometrie met de sessie gebeurt ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-18]])
- [ ] O-7 (a) is afgehandeld: het werkt op de emulator ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-7]])
- [ ] De unit tests van de ViewModel en de repository zijn groen, met minimaal één foutsituatie; bewijs: uitvoer van `./kotlin test -m shared` ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De unit test UT-L3 met een fake `BiometricUnlock` is groen; voor US-14 is geen UI-test nodig ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Alle teksten van deze schermen staan in `shared/composeResources/values/strings.xml` en `values-nl/strings.xml`; bewijs: de review van de pull request ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] ktlint geeft nul meldingen en `./kotlin build` is groen zonder warnings; bewijs: de uitvoer ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] Het deel van deze story voor het FTD is aangeleverd: acceptatiecriteria, de rij in §6, klassendiagram en sequencediagram ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De code is gemerged via een pull request met review volgens de afspraak van de groep ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])
- [ ] De eigenaar heeft code, keuzes en testaanpak zonder hulp toegelicht aan een groepsgenoot; bewijs: datum en naam ([[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]])

## Phase 8 — Gezamenlijke basis: reviewpunten en open punten zijn afgehandeld

Basis: [[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|§9]], [[FTD-restpartijen-android-app-v2_7#19.2 Open punten|§19.2]], [[FTD-restpartijen-android-app-v2_7#17. Risico's|§17]]
Raakt: `<src>/core/`, `<android>/core/`, `<test>/core/`, `.github/` (Dependabot), instellingen van de repository op GitHub
Start na: phase 0; loopt naast de feature-phases
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 8 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Eva]], [[FTD-restpartijen-android-app-v2_7-tasks-lonneke#Phase 8 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Lonneke]], [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 8 — Gezamenlijke basis reviewpunten en open punten zijn afgehandeld|Stefan]]

### Gedeelde to-do
- [ ] Bespreek op zaterdag 12 december regel 1 van [[ftd-wijzigingen-week5]]: code die alleen voor Android bedoeld is, staat in `src@android/` (aanvulling, [[#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Beslis samen over issue #154: hoe de kopie van `Allergen` in de app gelijk blijft met de server (aanvulling, [[#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Beslis samen de notatie van prijzen in andere talen dan Engels en Nederlands (L-04 uit issue #152) (aanvulling, [[#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Beslis of productfoto's (W-A2) er komen. Zo ja: kies de bron en de eigenaar. Zo nee: schrap W-A2 en O-13 ([[FTD-restpartijen-android-app-v2_7#12.2 W-A2 productfoto's (gepland, niet beslist)|§12.2]])
- [ ] Wijs een eigenaar aan voor O-21 (twee meldingen bij JetBrains) en voor O-23 (een echte back-up maken en terugzetten) ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-21, O-23]])
- [ ] Toets elke zaterdag of ieder op schema ligt; bij achterstand besluit de groep of US-10 of US-14 vervalt ([[FTD-restpartijen-android-app-v2_7#17. Risico's|R-A5]])

### DoD
- [ ] De issues #151, #152, #153 en #155 zijn gesloten via een pull request ([[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|§9]])
- [ ] Issue #115 is gesloten en daarna de epic #109 (alle sub-issues af) ([[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis|GB-3]])
- [ ] O-12 is beantwoord: de groep weet hoe de UI-tests draaien, en één voorbeeld-UI-test is groen; bewijs: testuitvoer ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-12]])
- [ ] O-14 is afgehandeld: de app bereikt de API vanaf een echte telefoon; bewijs: de regel `<-- 200 OK` in Logcat van de telefoon ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-14]])
- [ ] O-15 is afgehandeld: (a) er is uitgezocht hoe Android Lint draait, of vastgelegd dat het niet kan; (b) Dependabot staat aan ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-15]])
- [ ] O-22, O-24 en O-25 zijn gebouwd, of als geaccepteerd risico beschreven ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-22, O-24, O-25]])
- [ ] O-21 en O-23 zijn gedaan door de aangewezen eigenaar, of als geaccepteerd beschreven ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-21, O-23]])
- [ ] W-A2 is beslist ([[FTD-restpartijen-android-app-v2_7#12.2 W-A2 productfoto's (gepland, niet beslist)|§12.2]])

## Phase 9 — Ontwerp: het FTD beschrijft wat er gebouwd is

Basis: [[FTD-restpartijen-android-app-v2_7#Besluiten|A-02]], [[FTD-restpartijen-android-app-v2_7#7. Definition of Done|§7]], [[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]], [[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-4, O-5, O-8]], [[FTD-restpartijen-android-app-v2_7#20. Bronnen|§20]], [[FTD-restpartijen-android-app-v2_7#Documentbeheer|Documentbeheer]]
Raakt: `docs/FTD-restpartijen-android-app-v2_7.md` en opvolgers, `docs/besluiten-ftd-app.md`, `samenwerken/afspraken-app.md`
Start na: loopt mee met elke feature-phase; sluit na phase 1 tot en met 8
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 9 — Ontwerp het FTD beschrijft wat er gebouwd is|Eva]], [[FTD-restpartijen-android-app-v2_7-tasks-lonneke#Phase 9 — Ontwerp het FTD beschrijft wat er gebouwd is|Lonneke]], [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 9 — Ontwerp het FTD beschrijft wat er gebouwd is|Stefan]]

### Gedeelde to-do
- [ ] Loop na elke zaterdag de open regels van de weeklijst samen door; na Eva's "ja" komt een regel in het FTD (aanvulling, [[#A3 Reviewpunten van 6 december en de weeklijst|A3]])

### DoD
- [ ] De acht regels van [[ftd-wijzigingen-week5]] zijn verwerkt of vervallen (aanvulling, [[#A3 Reviewpunten van 6 december en de weeklijst|A3]])
- [ ] Voor elk van de zeven features staan in het FTD: de bijgewerkte acceptatiecriteria, de traceability-rij met de echte klassennamen, een klassendiagram en een sequencediagram ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-5]])
- [ ] Ieder heeft twee design patterns, elk met een klassendiagram en een sequencediagram, en `docs/besluiten-ftd-app.md` noemt waar ze in de code staan; issue #108 is gesloten ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] Elke bron in §20 is nagelopen; bronnen die nergens worden aangehaald zijn weg; de beweringen met "(Claude, na te kijken)" in §8.6 zijn nagekeken of geschrapt ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-8]])
- [ ] De tabel met open punten heeft geen open regel meer zonder uitkomst ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|§19.2]])
- [ ] Stefan en Lonneke hebben het document gelezen; de regel Akkoord in Documentbeheer noemt hun naam en datum ([[FTD-restpartijen-android-app-v2_7#Documentbeheer|Documentbeheer]])
- [ ] `samenwerken/afspraken-app.md` heeft de stand van de laatste FTD-versie (aanvulling, [[#A4 Het FTD op main en de afsprakenlijst|A4]])

## Phase 10 — Integratie: de app werkt als geheel en haalt de NFR's

Basis: [[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|§14]], [[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's|§8.7]], [[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]], [[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]], [[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]], [[FTD-restpartijen-android-app-v2_7#16.5 Secrets en afhankelijkheden|§16.5]], [[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-20]]
Raakt: heel `shared/` en `android/`
Start na: phase 1 tot en met 8 (zonder een vervallen Should-story)
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 10 — Integratie de app werkt als geheel en haalt de NFR's|Eva]], [[FTD-restpartijen-android-app-v2_7-tasks-lonneke#Phase 10 — Integratie de app werkt als geheel en haalt de NFR's|Lonneke]], [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 10 — Integratie de app werkt als geheel en haalt de NFR's|Stefan]]

### Gedeelde to-do
- [ ] Beslis of "plus 1 navigatietest" in §13 één test per student is of één voor de app, en wie hem schrijft ([[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)|§13]])
- [ ] Verwijder samen het package `<src>/example/` en zijn test en Koin-module; `AppModuleTest` blijft groen ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-20]])
- [ ] Doorloop samen elke use case uit FTD v3 §18.4 in de app, op de emulator, en noteer per use case of het lukt ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])

### DoD
- [ ] NFR-A1: geen tekst in de interface staat buiten de resources; bewijs: de app in het Nederlands en in het Engels doorlopen, elk scherm ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A1]])
- [ ] NFR-A2: ktlint nul meldingen en een build zonder warnings op `main` ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A2]])
- [ ] NFR-A3: de regeldekking van ViewModels en repository's is minimaal 80%; bewijs: `build/coverage/shared/index.html` ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A3]])
- [ ] NFR-A4: in Ontdekken staat de lijst binnen 1 seconde na het antwoord van de API; bewijs: de meting in de testrapportage ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A4]])
- [ ] NFR-A5: de vier kwaliteitsscenario's van §8.7 zijn tests en zijn groen: draaien, geen netwerk, verlopen token, sensor ontbreekt ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A5]])
- [ ] NFR-A6: `minSdk` is 24 en `targetSdk` 37; bewijs: uitvoer van `aapt2 dump badging` op de APK ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A6]])
- [ ] NFR-A7: op elk scherm heeft elk icoon een `contentDescription` (decoratief: `null`), is elk aanraakdoel minimaal 48 dp en is het contrast minimaal 4,5:1; bewijs: ieder de eigen schermen, `RestpartijenColorsTest` groen ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A7]])
- [ ] Draaien van het scherm verliest op geen enkel scherm invoer of een geladen lijst ([[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen|§5.8]])
- [ ] De drie sensoren werken in de flow op de emulator en op een echte telefoon ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] Er zijn minimaal drie UI-tests voor de app, en per student minimaal drie unit tests waarvan één foutsituatie; bewijs: testuitvoer per package ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] Er is geen tijdelijke code meer: het tijdelijke inlogscherm, `<src>/example/`, `<src>/TemporaryScreens.kt`, de testknoppen in `AppNavigation.kt` en `FakeReservationRepository` in `<src>/` ([[FTD-restpartijen-android-app-v2_7#19.2 Open punten|O-20]])
- [ ] Elke `@OptIn(ExperimentalMaterial3…)` is gemeld, met waar en waarom; bewijs: `grep -rn "ExperimentalMaterial3" shared/` naast de lijst met meldingen ([[FTD-restpartijen-android-app-v2_7#17. Risico's|R-A10]])
- [ ] In een release-build logt de app niets van zichzelf; `AppModuleTest` bewaakt dat release geen logging heeft ([[FTD-restpartijen-android-app-v2_7#16.6 Logging|§16.6]])
- [ ] Elke use case uit FTD v3 §18.4 is in de app te doorlopen ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])

## Phase 11 — Oplevering: demofilm en inleveren

Basis: [[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]], [[FTD-restpartijen-android-app-v2_7#3. Planning en werkwijze|§3]], [[FTD-restpartijen-android-app-v2_7#16.5 Secrets en afhankelijkheden|§16.5]]
Raakt: niets in de code; de inlevermap
Start na: phase 9 en 10. Alles werkt op 10 januari 2027; inleveren uiterlijk 17 januari 2027
Toegewezen: [[FTD-restpartijen-android-app-v2_7-tasks-eva#Phase 11 — Oplevering demofilm en inleveren|Eva]], [[FTD-restpartijen-android-app-v2_7-tasks-lonneke#Phase 11 — Oplevering demofilm en inleveren|Lonneke]], [[FTD-restpartijen-android-app-v2_7-tasks-stefan#Phase 11 — Oplevering demofilm en inleveren|Stefan]]

### Gedeelde to-do
- [ ] Spreek af wie de demofilm monteert en wie de zip maakt en inlevert ([[FTD-restpartijen-android-app-v2_7#3. Planning en werkwijze|§3]])
- [ ] Neem de demofilm op: elke use case uit FTD v3 §18.4 en de drie sensoren in de flow ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] Zet de coverage-export en de meting van NFR-A4 in de testrapportage ([[FTD-restpartijen-android-app-v2_7#14. Niet-functionele eisen (NFR)|NFR-A3, NFR-A4]])

### DoD
- [ ] Op 10 januari 2027 werkt alles op `main`: build, tests en de doorloop van phase 10 ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] De demofilm toont elke use case en de drie sensoren ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])
- [ ] De zip bevat geen `.env`, geen `.git` en geen `.claude/settings.local.json`; bewijs: de inhoudslijst van de zip ([[FTD-restpartijen-android-app-v2_7#16.5 Secrets en afhankelijkheden|§16.5]])
- [ ] Ingeleverd uiterlijk 17 januari 2027 ([[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria|§1.5]])

## DoD van de lijst

- [ ] Alle phases zijn gesloten, of een Should-story is met een besluit van de profgroep vervallen ([[FTD-restpartijen-android-app-v2_7#17. Risico's|R-A5]])
- [ ] De app bevat geen secrets; bewijs: `git grep -n -iE "secret|password|token" -- shared android` nagelopen in de review ([[FTD-restpartijen-android-app-v2_7#16.5 Secrets en afhankelijkheden|§16.5]])
- [ ] Features gebruiken `core` en nooit elkaar; alleen `navigation` kent alle features; bewijs: de imports per featurepackage ([[FTD-restpartijen-android-app-v2_7#8.3 Modules en packages (A-14)|§8.3]])
- [ ] Elke repository bereikt de API alleen via `ApiClient.call` ([[FTD-restpartijen-android-app-v2_7#Besluiten|A-34]])

## Dekking

| Element uit het FTD | Waar |
|---|---|
| [[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria\|§1.5]] use cases in de app en in de film | Phase 10, 11 (samen) |
| [[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria\|§1.5]] drie sensoren op emulator en telefoon | Phase 1 (Eva), 3 (Stefan), 7 (Lonneke), 8 (O-14), 10 |
| [[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria\|§1.5]] drie unit tests per student, drie UI-tests | Phase 1 tot en met 7, 10 |
| [[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria\|§1.5]] twee design patterns per student | Phase 9 (ieder) |
| [[FTD-restpartijen-android-app-v2_7#1.5 Succescriteria\|§1.5]] 10 en 17 januari | Phase 11 |
| US-01, US-02 en [[FTD-restpartijen-android-app-v2_7#5.1 Partij toevoegen (US-01, US-02 — Eva)\|§5.1]] | Phase 1 (Eva) |
| US-03, US-10 en [[FTD-restpartijen-android-app-v2_7#5.2 Mijn aanbod (US-03, US-10 — Eva)\|§5.2]] | Phase 2 (Eva) |
| US-04 en [[FTD-restpartijen-android-app-v2_7#5.3 Ontdekken (US-04 — Stefan)\|§5.3]] | Phase 3 (Stefan) |
| US-07, US-05 en [[FTD-restpartijen-android-app-v2_7#5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)\|§5.4]] | Phase 4 (Lonneke; Stefan de repository) |
| US-06, US-11 en [[FTD-restpartijen-android-app-v2_7#5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)\|§5.5]] | Phase 5 (Stefan) |
| US-12, US-13 en [[FTD-restpartijen-android-app-v2_7#5.6 Inloggen en registreren (US-12, US-13 — Lonneke)\|§5.6]] | Phase 6 (Lonneke) |
| US-14 en [[FTD-restpartijen-android-app-v2_7#5.7 Inloggen met vingerafdruk (US-14 — Lonneke)\|§5.7]] | Phase 7 (Lonneke) |
| [[FTD-restpartijen-android-app-v2_7#5.8 Geldt voor alle schermen\|§5.8]] teksten, draaien, laden en fouten | Elke feature-phase (DoD §7), phase 10 |
| [[FTD-restpartijen-android-app-v2_7#7. Definition of Done\|§7]] Definition of Done | DoD van phase 1 tot en met 7 |
| [[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features\|K-A1]] | Phase 3, 4 |
| [[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features\|K-A2]] | Phase 4 |
| [[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features\|K-A3]] | Gebouwd (PR #145); gebruikt in phase 2, 4, 5 |
| [[FTD-restpartijen-android-app-v2_7#8.5 Koppelvlakken tussen de features\|K-A4]] | Phase 2, 6 |
| [[FTD-restpartijen-android-app-v2_7#8.7 Kwaliteitsscenario's\|§8.7]] vier kwaliteitsscenario's | Phase 10 (NFR-A5); geen netwerk ook phase 3 |
| [[FTD-restpartijen-android-app-v2_7#9. Gezamenlijke basis\|GB-1 tot en met GB-7]] | Gebouwd; de rest is phase 8 (#151, #152, #153, #155, #115) en O-12 voor GB-6 |
| [[FTD-restpartijen-android-app-v2_7#10. Sensoren\|§10]] camera, GPS, vingerafdruk | Phase 1, 3, 7 |
| [[FTD-restpartijen-android-app-v2_7#11.2 Foutafhandeling\|§11.2]] foutafhandeling | Gebouwd in `core.error`; per scherm in phase 1 tot en met 7 |
| [[FTD-restpartijen-android-app-v2_7#11.3 Https\|§11.3]] en [[FTD-restpartijen-android-app-v2_7#11.4 Android 17 en het lokale netwerk\|§11.4]] | Gebouwd; gecontroleerd in phase 0 |
| [[FTD-restpartijen-android-app-v2_7#12.1 W-A1 https op de Ktor API\|W-A1]] | Af (PR #134); de telefoon in phase 8 (O-14) |
| [[FTD-restpartijen-android-app-v2_7#12.2 W-A2 productfoto's (gepland, niet beslist)\|W-A2]] | Phase 8 (besluit) |
| [[FTD-restpartijen-android-app-v2_7#13. Teststrategie (A-17)\|§13]] teststrategie | Elke feature-phase; UI-tests wachten op O-12 (phase 8) |
| NFR-A1 tot en met NFR-A7 | Phase 10; NFR-A2 ook per phase |
| [[FTD-restpartijen-android-app-v2_7#15. Privacy by design\|§15]] privacy | Phase 1 (camera), 3 (locatie, tegelserver), 6 (wachtwoord), 7 (vingerafdruk) |
| [[FTD-restpartijen-android-app-v2_7#16.1 Authenticatie en sessie\|§16.1]], [[FTD-restpartijen-android-app-v2_7#16.2 Autorisatie\|§16.2]] | Phase 6; tabs per rol zijn gebouwd (A-33) |
| [[FTD-restpartijen-android-app-v2_7#16.3 Versleuteling\|§16.3]] | Opslag gebouwd; vingerafdruk phase 7; O-22 en O-23 phase 8 |
| [[FTD-restpartijen-android-app-v2_7#16.5 Secrets en afhankelijkheden\|§16.5]] | Phase 8 (Dependabot), phase 11 (zip), lijst-DoD |
| [[FTD-restpartijen-android-app-v2_7#16.6 Logging\|§16.6]] | Gebouwd; phase 10; regel 7 van de weeklijst in phase 9 |
| R-A2 | Phase 8 (O-21) |
| R-A3 | Niet in deze lijst: de lessen 10 en 11 zijn geweest |
| R-A4, R-A5 | Phase 7 (kop), phase 8 (elke zaterdag toetsen) |
| R-A6 | Phase 8 (O-14) |
| R-A7 | Niet als eigen item: elke stap tegen de multiplatform-documentatie controleren hoort bij elk to-do; de AI-verantwoording staat bij Open vragen |
| R-A8 | Gebouwd (PR #127); gecontroleerd in phase 0 |
| R-A9 | Phase 8 (O-12) |
| R-A10 | Phase 10 |
| O-4, O-5, O-8 | Phase 9 |
| O-6 | Phase 3 |
| O-7, O-10, O-18 | Phase 7 |
| O-11 | Phase 5 |
| O-12, O-14, O-15, O-21 tot en met O-25 | Phase 8 |
| O-13 | Phase 8 (W-A2) |
| O-19 | Phase 2 |
| O-20 | Phase 6 (inlogscherm), phase 10 (de rest) |
| A-01 tot en met A-34 | Vaste besluiten: geen eigen item. Wel als check waar een phase ze raakt (A-28, A-33, A-34), en A-15 in phase 9 |
| [[FTD-restpartijen-android-app-v2_7#19.1 Weggelaten secties\|§19.1]] weggelaten secties | Niet in deze lijst: er is niets te doen |

## Open vragen

1. **UI-tests (O-12).** Zolang de UI-tests niet draaien met de toolchain, kan geen enkele story de DoD van §7 halen. Dit is de grootste blokkade van de lijst. Eva vraagt het de vakdocent (phase 8).
2. **Waar komen de diagrammen per feature in het FTD?** O-5 zegt "in dit document bij de feature", maar het FTD heeft nog geen paragraaf per feature. Eva beslist de plek (phase 9).
3. **Waar staan de wireframes?** A-16 noemt ze klaar (Eva, 6 december). De plek is voor deze lijst niet gevonden; de items zeggen daarom "je wireframe".
4. **Uitloggen.** §5.6 zegt wat uitloggen doet, niet op welk scherm de knop staat. Lonneke kiest dat bij phase 6, met de wireframes.
5. **Navigatietest.** §13 zegt "per student 1 hoofdactie en 1 foutsituatie, plus 1 navigatietest". Per student of één voor de app? Gedeeld to-do in phase 10.
6. **Testrapportage en AI-verantwoording.** NFR-A3 en NFR-A4 noemen een testrapportage, §8.4 en R-A7 een AI-verantwoording. Het FTD zegt niet waar die staan of wie ze schrijft.
7. **Eigenaar onbekend.** O-13 (W-A2), O-21 en O-23 hebben in het FTD "nog te bepalen". Ze staan als gedeeld besluit in phase 8, niet in een eigen lijst.
8. **Niet gelezen voor deze lijst.** FTD v3 (de endpoints en use cases), de inhoud van de issues #151, #152, #154 en #155, en de wireframes. De items verwijzen ernaar; ieder leest het eigen deel in phase 0.
9. **De methoden van `ReservationRepository`.** De interface in `core` heeft alleen `reserve` (K-A2). Waar de lijst, intrekken en ophalen komen (dezelfde interface of een eigen in `reservation/data`), ontwerpt Stefan in phase 5.
