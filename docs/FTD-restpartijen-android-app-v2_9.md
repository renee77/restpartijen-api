---
onderwerp: ontwerp van de app (Kotlin Multiplatform, met Android als target) op de Ktor API uit periode 1
tags: [ftd, scenario-project, kotlin-multiplatform, compose-multiplatform, android, kotlin, proftaak, periode-2]
status: actueel
oorsprong: samenwerking-eva-en-claude
aangemaakt: 2026-11-10
gewijzigd: 2026-12-29
gerelateerd:
  - "[[FTD-restpartijen-webapi-v3_0]]"
  - "[[besluiten-ftd-app]]"
  - "[[context-periode-2]]"
  - "[[ftd-restpartijen-android-app-v1-3]]"
  - "[[eva-proef-kotlin-toolchain-android]]"
  - "[[draaiboek-startsessie-android-v2]]"
  - "[[status-grote-check-ftd-draaiboek-codebase]]"
  - "[[literaire-onderbouwing-token-en-vingerafdruk]]"
  - "[[overdracht-stefan-startsessie]]"
  - "[[ftd-wijzigingen-week3]]"
  - "[[ftd-wijzigingen-week4]]"
  - "[[ftd-wijzigingen-week5]]"
  - "[[ftd-wijzigingen-week6]]"
type: FTD
title: "Restpartijenplatform — Functioneel Technisch Ontwerp app"
description: "Ontwerp van de app (Kotlin Multiplatform met Compose Multiplatform, met Android als target) waarmee aanbieders restpartijen plaatsen en afhalers die zoeken, reserveren en ophalen, op de Ktor Web API uit periode 1."
---

# Restpartijenplatform — Functioneel Technisch Ontwerp app

> **Leeswijzer.** Dit is het ontwerp van deel 2 van de proftaak: de app. Vanaf v2.0 is de app een Kotlin Multiplatform-project met Compose Multiplatform, met Android als target (A-03). Het is een los document naast het *Functioneel Technisch Ontwerp Web API* versie 3.0 (hierna: [[FTD-restpartijen-webapi-v3_0|FTD v3]]). Alles wat de API al vastlegt, staat hier niet opnieuw; FTD v3 wijzigt niet zomaar, en wat er aan de API verandert, staat in §12 (A-18). Een verwijzing als "[[FTD-restpartijen-webapi-v3_0#18.4 Request-flow tussen de app en de API|FTD v3 §18.4]]" wijst naar dat document. Het ontwerp groeit per feature mee: een feature is pas af als haar deel in dit document af is (A-02). Links naar andere notities dan FTD v3 en [[besluiten-ftd-app]] wijzen naar vaultnotities van Eva; die staan niet in de repository.

## Documentbeheer

| Veld | Waarde |
|------|--------|
| Document ID | FTD-restpartijen-android-app-v2.9 |
| Scenario | project |
| Auteurs | Eva Bouwman, Lonneke van Oers, Stefan Pellikaan |
| Datum | 2026-12-29 |
| Status | Concept. De besluiten van de startsessie van 14 november 2026 en het nalopen van het draaiboek van sessie 2 (15 november) zijn verwerkt, en ook de wijzigingen van week 3 met de aanvullingen van Lonneke en Stefan (1 december) die van week 4 met de input van Lonneke en Stefan (6 december), die van week 5 met de input van Stefan en Lonneke (20 december), en die van week 6 met de input van Stefan (29 december) |
| Classificatie | Intern (schoolproject) |
| Module | AI-powered software development, periode 2, LU1 |
| Akkoord | Besluiten A-01 t/m A-19: profgroep en vakdocent, 7 t/m 10 november 2026 (A-13, A-14 en A-19 aangepast door Eva, 12 november). A-20 t/m A-28: profgroep, startsessie 14 november 2026. A-29 en A-30: Eva, 15 november 2026. A-31 t/m A-33: Stefan, met Eva (A-31) en Lonneke (A-32), 15 en 22 november 2026. A-34: Stefan, met Eva, 3 december 2026. A-35: Eva, 8 december 2026, met het hele team besproken op 22 december. A-36: profgroep, 8 december 2026. A-37: Eva, met Lonneke (6 december) en Stefan (10 december), #154. Het document zelf: nog door Stefan en Lonneke te lezen |
| Hoort bij | [[FTD-restpartijen-webapi-v3_0\|FTD v3]]; [[besluiten-ftd-app]] |

## Revisiehistorie

| Versie | Datum | Auteur | Wijziging |
|--------|-------|--------|-----------|
| 1.0 | 2026-11-07 | Eva Bouwman, namens de profgroep | Eerste versie. Op 5 november voorbereid door Eva samen met Claude; de besluiten zijn op 7 november 2026 met Lonneke en Stefan besproken en daarna verwerkt |
| 1.1 | 2026-11-10 | Eva Bouwman, samen met Claude | Antwoord van de vakdocent van 8 november verwerkt: akkoord op CameraX, ML Kit en AndroidX Biometric (A-10, A-11) en op https (W-A1); bouwtool Kotlin Toolchain in IntelliJ IDEA (A-14); R-A1 vervallen, R-A2 vervangen; O-1 en O-2 afgehandeld |
| 1.2 | 2026-11-10 | Eva Bouwman, samen met Claude | §6 gelijkgetrokken met K-A2: US-05 staat op een eigen rij, bij het scherm Productdetail van Lonneke, met de `ReservationRepository` uit `core`; O-11 toegevoegd. Nieuw onderdeel GB-7 in §9: de coverage-meting, van Eva, af vóór haar eigen schermen; §2, §3, NFR-A3 en §18 daarop aangepast |
| 1.3 | 2026-11-10 | Eva Bouwman, samen met Claude | O-11 beslist: de UI-test voor reserveren met `409` hoort bij Lonneke, want een UI-test test een scherm en Productdetail is haar scherm. §6 en §13 aangepast. Voor Stefan staat in §13 een voorstel voor een andere foutsituatie op zijn eigen scherm; hij bevestigt dat (O-11) |
| 2.0 | 2026-11-10 | Eva Bouwman, samen met Claude | Overstap naar Kotlin Multiplatform met Compose Multiplatform, met Android als target, op advies van de vakdocent (A-03). Navigation 3 en Koin blijven, ook op advies van de vakdocent. Desktop als tweede target is overwogen en valt af (Eva, 10 nov). Gevolgen verwerkt in de besluiten (A-03, A-08, A-10 t/m A-14, nieuw A-19), §1, §5.8, §7, §8, §9, §10, §12.1, §13, §14, §17 en §18; nieuw §8.8 (platformcode). Eigen bestand volgens de versieregel; v1.3 blijft bestaan als [[ftd-restpartijen-android-app-v1-3]] |
| 2.1 | 2026-11-10 | Eva Bouwman, samen met Claude | A-19 aangepast op advies van de vakdocent: voor iconen hoeft de groep niet te kiezen tussen de Valkyrie-plugin en Compose Multiplatform resources; welke past, hangt af van de situatie |
| 2.2 | 2026-11-12 | Door Eva samen met Claude | Uitkomsten van de proef met de Kotlin Toolchain van 11 en 12 november verwerkt ([[eva-proef-kotlin-toolchain-android]]), met de besluiten van Eva. Geraakt: A-13, A-14, A-19, §3, §5.8, §6, §8.3, §8.4, §8.6, §8.7, §8.8, §9, §10, §11, §12, §13, §14, §15, §16, §17 en §19 |
| 2.3 | 2026-11-12 | Door Eva samen met Claude | Grote check van 12 november verwerkt ([[status-grote-check-ftd-draaiboek-codebase]]): fouten gecorrigeerd, de besluiten van Eva verwerkt en de tekst ingekort. Het token met vingerafdruk is onderbouwd in [[literaire-onderbouwing-token-en-vingerafdruk]]. Geraakt: A-13, §2, §5, §8.3, §8.6, §9, §10, §11.2, §11.3, §12.1, §13, §14, §16.3, §16.4, §16.6, §17, §19 en §20. R-A1, O-1 en O-2 zijn weg (afgehandeld) |
| 2.4 | 2026-11-14 | Door Eva samen met Claude | Besluiten van de startsessie van 14 november verwerkt ([[draaiboek-startsessie-android-v2]]; gebouwd in PR #88). Nieuw: A-20 t/m A-28 (beslispunten 1, 3, 4, 5, 7, 8, 9 en 10, en de vorm van K-A3). Bevestigd: A-13 en de antwoorden op O-7. Ingevuld: A-15 (design patterns). Geraakt: §5.7, §8.3, §8.5, §8.6, §8.8, §9, §11.2, §16.3 en §19.2 |
| 2.5 | 2026-11-15 | Door Eva samen met Claude | Keuzes bij het nalopen van het draaiboek van sessie 2 ([[draaiboek-sessie-2-android]]) en de review van de Koin-opzet verwerkt: A-29 (een Koin-module per feature, Android-code in `platformModule`, strenge modus tegen dubbele definities), A-30 (token en `401` via de eigen plugin `SessionAuthorization`), de eigenaren van `formatPrice` en van de toestemming voor het lokale netwerk, O-16 afgehandeld en O-17 nieuw. Geraakt: §8.3, §8.6, §8.8, §9, §11.4, §16.1 en §19.2 |
| 2.6 | 2026-12-01 | Door Eva samen met Claude | Wijzigingen van week 3 verwerkt ([[ftd-wijzigingen-week3]]), met de aanvullingen van Lonneke en Stefan. Nieuw: A-31 (omzetten naar `ApiResult`; O-17 afgehandeld), A-32 (tijdelijk inlogscherm) en A-33 (tabs per rol). Aangepast: A-23 (de navigatie van de app in een eigen package, #129), A-28 (`formatPrice` krijgt de taal mee; duizendtallen gegroepeerd), A-29 (`debugModule`; de echte `SessionStore` in Koin) en A-30 (geen redirects; wanneer een `401` de sessie wist). Verder: Kotlin Toolchain 0.14.1, de vraag om toestemming voor het lokale netwerk bij de start (`core/permission`), logging alleen in debug (O-14 deels beantwoord), de opbouw van de sessie-opslag, en tussenruimte, knoppen en kleurrollen in het thema. De regel over het AI-logboek vervalt uit §7. W-A1 (https) is afgesloten na PR #134: §11.3, §12, §12.1, §16.3, R-A6 en O-14 volgen wat is gebouwd. §5.6 (uitloggen) en §1.4 (navigatie per rol) passen nu bij A-33. Sessie 2 is op 5 december (§9). De bronnen van week 3 staan in §20. GB-7 in §9 was al op 29 november bijgewerkt (PR #132, #133). Geraakt: §1.4, §5.6, §7, §8.3, §8.6, §8.8, §9, §11.1, §11.3, §11.4, §12, §13, §15, §16.1, §16.2, §16.3, §16.6, §17, §19.2 en §20 |
| 2.7 | 2026-12-06 | Door Eva samen met Claude | Wijzigingen van week 4 verwerkt ([[ftd-wijzigingen-week4]]), met de input van Stefan en Lonneke; elke bewering is nagekeken in de code. Nieuw: A-34 (één ingang naar de API: `ApiClient`, PR #144). Aangepast: A-22 (kanttekening: een `200` met onpasbare JSON gooit een exceptie), A-23 (`core.navigation` heet nu `core.route` en houdt ook `LoginRetry`, PR #149), A-27 (`LoginRetry` onthoudt de wachtende actie, PR #145) en A-29 (`debugModule` heeft twee definities; `SessionLogger`, PR #139). Verder: K-A3 beschreven zoals gebouwd (§8.5), de tekst per fout met de naam in `strings.xml` en drie ontbrekende gevallen (§11.2, PR #142), de vormcontrole van de barcode in de ViewModel (§10), logging van de sessieopslag alleen in debug (§16.3, §16.6), aanvullingen op W-A1 (§12.1: de regel alle vier of geen, de typefout in `HTTPS_PORT`, `.gitignore`, de opzet van de test), O-4 (het invullen van de design patterns is geparkeerd, #108; de eis blijft) en O-14 (b). Daarna nagelezen op interne consistentie (6 dec): wanneer het token op het toestel blijft (§5.6, §5.7, §10, §15; O-18 nieuw), verlopen termijnen (A-16, O-5, O-7, O-11, O-14, O-15) en de uitloop van fase 1 (§3), de uitzondering voor US-14 (§7), wat een test-ID is (§6), `navigation` in het diagram van §8.3, de tegelserver (§15), O-19 nieuw, en kleine correcties. De lijst met open punten is opgeschoond: open en afgehandeld staan apart, O-14 houdt alleen wat nog openstaat, en O-20 t/m O-25 zijn nieuw: punten die al in de tekst stonden, maar niet in de lijst (tijdelijke code weghalen, melden bij JetBrains, herstel van de sessieopslag, de back-up testen, predictive back en de barcode coderen). Geraakt: Leeswijzer, Documentbeheer, Besluiten, §3, §5.6, §5.7, §6, §7, §8.3, §8.5, §8.8, §9, §10, §11.1, §11.2, §12.1, §15, §16.3, §16.4, §16.6, §19.2 en §20 |
| 2.8 | 2026-12-20 | Door Eva samen met Claude | Wijzigingen van week 5 verwerkt ([[ftd-wijzigingen-week5]]), met de input van Stefan en Lonneke (20 dec) en wat de pull requests sinds v2.7 noemden; elke bewering is nagekeken op `main` (`14f549f`). Nieuw: A-37 (module `core`, PR #210) en W-A3 t/m W-A6 in §12 (A-18). Vervallen: A-32 (tijdelijk inlogscherm), R-A9 (UI-tests draaien, PR #228) en R-A10 (Material 3 is stabiel, PR #223). Afgehandeld: O-7, O-10, O-12, O-18 (PR #236), O-19 en O-23. Aangepast: A-11 (`FragmentActivity`), A-22 (een ontbrekende prijs is een programmeerfout, PR #234), A-14 (module `core`; `shared` ook voor de JVM, PR #227), A-28 (taal uit `LocalLocale`; alleen `nl` krijgt de Nederlandse notatie, L-04), A-29 (twee `SessionStore`'s), A-30 (Ktor 3.6.2) en A-31 (`ErrorResponse` uit `core`). Verder: registreren en de vingerafdruk zoals gebouwd (§5.6, §5.7, §6, §13, §15, §16.3; PR #211, #221), de uitkomst van de back-uptest (§16.3, #196), het herstel van een onbeschermde sleutelset (§16.3, O-22, L-01), de limiet per actie van `LoginRetry` (§8.5, S-02), `AppRoute` en het bewaren van de back stacks (§8.4, Stefan), de map `permission` en het adres van de server in `src@android` (§8.3, §11.1, PR #156), headless UI-tests in `test@jvm` (§9, §13), de regel voor `src@android/`: bedoeld voor Android in plaats van een Android-library nodig (§8.8, W5-1), nieuwe versies (§8.6, §16.6, §20), screenshots en NFR-A7 in de DoD (§7, §14, PR #198) en de tijdelijke code in O-20, desugaring bij NFR-A6 (PR #220) en de naam `SupplierOfferViewModel` in §6, zoals in de code. Geraakt: Documentbeheer, Besluiten, §5.6, §5.7, §6, §7, §8.3, §8.4, §8.5, §8.6, §8.8, §9, §10, §11.1, §11.2, §12, §13, §14, §15, §16.3, §16.4, §16.6, §17, §19.2 en §20. Nieuwe bestandsnaam `v2_8`; de links in README, de ADR's en de takenlijsten wijzen mee |
| 2.9 | 2026-12-29 | Door Eva samen met Claude | Wijzigingen van week 6 verwerkt ([[ftd-wijzigingen-week6]]), met de input van Stefan (29 dec); wat al gebouwd is, is nagekeken op `main` (`60a8c5d`). Nieuw: A-35 (Room voor het eigen aanbod, nog te bouwen, #200), A-36 (thema kiezen, PR #250), US-15, R-A11, O-26 en W-A7 in §12 (`field` bij een `422`, PR #249). Aangepast: A-18 (FTD v3 wijzigt niet zomaar), A-23 (`LoginRequiredEffect` en de top app bar), A-28 (`formatBestBefore` en `formatTime`) en A-33 (lege tabbalk tot de sessie is gelezen). Verder: het detailscherm en de openingstijden van Mijn aanbod (§5.2; PR #247, #251), de repository geeft een `Flow` en werk dat moet afmaken draait in de scope van de app (§8.2, §8.3), de routes `SupplierProductDetailRoute` en `OpeningHoursRoute`, de top app bar, het toetsenbord en de snackbar (§8.4), K-A3 na registreren en `LoginRequiredEffect` (§8.5), Tink 1.20.0 (§8.6, §16.3, §20), de opslag van het eigen aanbod en van de themakeuze (§8.6, §15, §16.3), `onDarkThemeChange` (§8.8) en `FakeReservationRepository` in `test/` (§8.5, O-20). Ook bijgewerkt na PR #241 (Lonneke): het tijdelijke inlogscherm is weg (A-32, O-20) en de tests van inloggen, registreren en de vingerafdruk zijn er (§5.7, §6, §13, O-10). Het package `example` is verwijderd (§8.3, O-20, #179). Room staat niet meer buiten scope (§1.4), en ADR-09 is daarop gecorrigeerd. Geraakt: Documentbeheer, Besluiten, §1.3, §1.4, §4.2, §5.2, §5.7, §5.8, §6, §8.2, §8.3, §8.4, §8.5, §8.6, §8.8, §13, §15, §16.3, §17, §18, §19.1, §19.2 en §20. Nieuwe bestandsnaam `v2_9`; de links in README, de ADR's en de takenlijsten wijzen mee |

## Besluiten

De nummering begint bij A-01, zodat zij niet botst met B-01 tot en met B-64 in FTD v3. De onderbouwing van A-01 t/m A-12 staat in [[besluiten-ftd-app]] (daar P-1 t/m P-12). Latere besluiten zijn in de tabel zelf onderbouwd.

| # | Onderwerp | Besluit | Wie, wanneer | Status |
|---|-----------|---------|--------------|--------|
| A-01 | Planning | Fase 1 gezamenlijke basis 8–29 nov (18–22 nov persoonlijke ontwikkeling); fase 2 eigen features 30 nov–27 dec; alles af op 10 jan 2027; fase 3 finetunen en film 11–17 jan | Profgroep, 7 nov | Vast |
| A-02 | Definition of Done | Een feature is pas af als haar deel in dit document af is | Profgroep, 7 nov | Vast |
| A-03 | Platform | Kotlin Multiplatform met Compose Multiplatform. Target: Android. Desktop als tweede target is overwogen, maar valt af. iOS, desktop en web vallen buiten scope | Vakdocent, 10 nov (verving: alleen Android met Jetpack Compose, Eva 5 nov); desktop eruit: Eva, 10 nov | Vast |
| A-04 | Vorm van het ontwerp | Los document met verwijzingen naar FTD v3; zelfde werkwijze met revisiehistorie en besluitentabel | Profgroep, 7 nov | Vast |
| A-05 | Verdeling | Eva: Mijn aanbod, Partij toevoegen. Stefan: Ontdekken, Mijn reserveringen, Reserveringsdetail. Lonneke: Inloggen en registreren, Productdetail | Profgroep, 7 nov | Vast |
| A-06 | Sensoren | Camera (Eva), GPS (Stefan), vingerafdruk (Lonneke). De accelerometer uit [[FTD-restpartijen-webapi-v3_0#18.1 Sensoren\|FTD v3 §18.1]] vervalt als reserve | Profgroep, 7 nov | Vast |
| A-07 | HTTPS | De API krijgt https; taak in de gezamenlijke basis (GB-3). Uitwerking in §12 | Eva, 5 nov | Vast |
| A-08 | Technieken | De technieken uit de lessen zijn de standaard, in hun multiplatform-variant waar die bestaat (§8.6) | Eva, 5 nov; aangepast 10 nov (A-03) | Vast |
| A-09 | Architectuur | Drie lagen: scherm, ViewModel, repository; unidirectional data flow; geen MVI | Profgroep, 7 nov | Vast |
| A-10 | Camera en barcode | CameraX met ML Kit Barcode Scanning, gebundelde variant; niet de Google Code Scanner. Platformcode (§8.8) | Profgroep, 7 nov; akkoord vakdocent, 8 nov | Vast |
| A-11 | Vingerafdruk | AndroidX Biometric (`BiometricPrompt`); eerste keer met wachtwoord, daarna met vingerafdruk. Platformcode (§8.8). Gebouwd in US-14 (Lonneke, PR #221) met `androidx.biometric` 1.4.0. Die library neemt `androidx.fragment` (1.6.2) mee: `BiometricPrompt` vraagt een `FragmentActivity`, daarom is `MainActivity` er een | Profgroep, 7 nov; akkoord vakdocent, 8 nov | Vast |
| A-12 | GPS en kaart | MapLibre Compose (multiplatform) met `FusedLocationProviderClient` | Vakdocent, september ([[FTD-restpartijen-webapi-v3_0#20. Terugkoppeling van de vakdocent\|FTD v3 §20]]) | Vast |
| A-13 | Token bewaren | Het token versleuteld bewaren: een DataStore met `datastore-tink`, de sleutel beschermd door de Android Keystore (§16.3). Bewezen in de proef van 12 nov. Er is geen terugval naar onversleuteld bewaren. Lonneke bouwde het (GB-3, PR #123) | Profgroep, 7 nov; vorm aangepast door Eva, 12 nov (was: Preferences DataStore, met een terugval en beslisdatum 20 dec); optie B voor de vingerafdruk bevestigd door Lonneke, 14 nov (§16.3) | Vast |
| A-14 | Modules en packages | Zelfde repository. Een gedeelde module `shared` (`kmp/lib`) met packages per feature, een dunne Android-app (`android/app`) en de module `core` die de server en de app delen (A-37) (§8.3). `shared` bouwt voor Android en voor de JVM; de JVM is er alleen voor de UI-tests zonder emulator (#186, PR #227). Bouwtool en IDE: Kotlin Toolchain in IntelliJ IDEA, op advies van de vakdocent. Terugval: omzetten naar Gradle met ktc-to-gradle | Profgroep, 7 nov; bouwtool vakdocent, 8 nov; twee modules 10 nov (A-03); namen `shared` en `android`: Eva, 12 nov; module `core`: 10 dec (A-37); `shared` ook voor de JVM: 17 dec (PR #227) | Vast |
| A-15 | Design patterns | Ieder kiest 2 patterns (1 in eigen code, 1 herkend in een library), zonder dubbele. MVVM, Repository en DI tellen niet mee. Gekozen: Lonneke State en Builder; Stefan Adapter en Facade; Eva Strategy (barcode scannen of handmatig invoeren) en Chain of Responsibility (de plugins van de Ktor Client). Waar ze in de code komen: [[besluiten-ftd-app#Gekozen design patterns (14 nov)]] | Profgroep, 7 nov; keuze 14 nov | Vast |
| A-16 | Wireframes | Gegenereerd uit de user stories en [[FTD-restpartijen-webapi-v3_0#18.4 Request-flow tussen de app en de API\|FTD v3 §18.4]], daarna door ieder gecontroleerd; klaar vóór 30 nov | Profgroep, 7 nov | Vast; de wireframes zijn klaar (Eva, 6 dec) |
| A-17 | Testen | Test-driven; unit tests voor ViewModels en repository's, UI-tests op de stateless schermen; sensoren vervangen door nepinvoer; seeddata van de API als testdata (§13) | Eva, 5 nov | Vast |
| A-18 | FTD v3 wijzigt niet zomaar | FTD v3 blijft de bron voor de API. De tekst wijzigt alleen als een besluit over de API dat nodig maakt. Elke wijziging aan de API staat ook in §12 van dit document, met het nummer van de paragraaf in FTD v3 die erdoor geraakt wordt | Eva, 7 nov; aangepast 29 dec | Vast |
| A-19 | Iconen | Standaard: iconen als Android-XML in `composeResources/drawable/`, getoond met `painterResource`. De Valkyrie-plugin (SVG naar `ImageVector` in Kotlin-code) alleen als we het pad in code bewerken. Uitwerking in §8.6 | Advies vakdocent, 10 nov: welke past, hangt af van de use case. Uitgewerkt naar best practice (Eva, 12 nov) | Vast |
| A-20 | Packagenaam | `nl.restpartijen.app`, ook als `namespace` en `applicationId` van de Android-app (§8.3). De server heet `com.restpartijen.api` | Startsessie, 14 nov (beslispunt 1) | Vast |
| A-21 | Standaardtaal | Engels in `composeResources/values/`, Nederlands in `composeResources/values-nl/`. Een toestel in een andere taal krijgt Engels | Startsessie, 14 nov (beslispunt 3) | Vast |
| A-22 | Fouten uit een repository | Een repository geeft een `ApiResult` terug (`Success` of `Failure`), geen exceptie. `ApiError` is sealed: `Http(status, message, field?)` als de server een fout geeft, en `Network` als er geen antwoord kwam (§11.2). Kanttekening: een `200` met JSON die niet bij de DTO past, gooit bewust een exceptie; dat is een programmeerfout (§11.2). Hetzelfde geldt voor een waarde die de DTO wel toestaat maar het endpoint uitsluit, zoals een ontbrekende prijs bij een `LISTED` of `RESERVED` partij. De omzetting gooit dan een exceptie (`toSupplierProduct()`, `toProductDetail()`), en er komt geen foutscherm (#213, PR #234) | Startsessie, 14 nov (beslispunt 4); vorm van `ApiError`: Stefan; kanttekening: Eva, 3 dec (review #141); ontbrekende prijs: Eva, 20 dec | Vast |
| A-23 | Waar de schermen samenkomen | Routes in `core.route`; de koppeling van route aan scherm in `AppNavigation.kt` in `nl.restpartijen.app.navigation`, buiten `core`: de enige plek die alle features kent, zoals `module()` op de server. Daar staan ook de tabs (`TopLevelTab.kt`) en hun back stacks (`TabNavigator.kt`). `core.route` houdt de routes en `LoginRetry`, de helper voor de inlogterugkeer (K-A3), zodat elke feature ze kan gebruiken zonder de app te kennen. Het package heette eerst `core.navigation`. Omdat de navigatie van de app in `nl.restpartijen.app.navigation` staat, heetten twee packages `navigation`; daarom is het hernoemd. `core.route` houdt ook `LoginRequiredEffect`, het schermdeel van K-A3 (§8.5). In `nl.restpartijen.app.navigation` staan ook de top app bar (`AppTopBar.kt`) en de titel per route (`RouteTitle.kt`) (§8.4) | Startsessie, 14 nov (beslispunt 5); package 29 nov (#129); hernoemd 5 dec (Stefan, PR #149); `LoginRequiredEffect`: Stefan, 20 dec (#214, PR #235); top app bar: Stefan, 25 dec (#206, PR #245) | Vast |
| A-24 | App-model van een feature | Staat in `data` van die feature, niet in `core.model`. Alleen types die meerdere features delen, staan in `core.model` (§8.3) | Startsessie, 14 nov (beslispunt 7) | Vast |
| A-25 | Bedragen | Een bedrag is een `Long` in centen, zoals `reservedPriceInCents`; dezelfde regel als B-13 op de server | Startsessie, 14 nov (beslispunt 8) | Vast |
| A-26 | Platformcode | Android-code staat in `src@android/`, gedeelde code in `src/` (§8.8) | Startsessie, 14 nov (beslispunt 9) | Vast |
| A-27 | Inloggen en terug (K-A3) | Een ViewModel meldt "inloggen nodig" als toestand in de UiState, niet als losse gebeurtenis. `LoginRetry` in `core.route` onthoudt de actie die wacht; elke ViewModel maakt er zelf één met zijn `viewModelScope`. Zonder sessie voert hij de actie uit na de eerste login; met een sessie gaat de actie meteen nog één keer (§8.5) | Startsessie, 14 nov; uitwerking 5 dec (Stefan, #106, PR #145) | Vast |
| A-28 | Prijsweergave | Een prijs staat altijd in euro, ook in de Engelse interface. De notatie (decimaalteken, plek van het €-teken, groepering van duizendtallen) volgt de taal van het toestel: EN `€2.39` en `€1,234.56`, NL `€ 2,39` en `€ 1.234,56`. De prijs komt binnen als centen (A-25) en wordt op één plek in `core` omgezet naar tekst: `formatPrice(cents: Long, languageTag: String)`. De taal is een verplichte parameter; het scherm geeft de taal van het toestel mee, gelezen uit `LocalLocale` (Compose 1.13.0; #224, PR #232). Zo blijft de functie puur en makkelijk te testen. Alleen een taal die met `nl` begint, krijgt de Nederlandse notatie; elke andere taal krijgt de Engelse, net als de teksten (A-21). Lonneke bouwde die (GB-3, Eva 15 nov; PR #118). Op dezelfde manier toont `formatBestBefore` in `core/ui` de houdbaarheidsdatum in de taal van het toestel: NL "ma 14 dec 2026", EN "Mon 14 Dec 2026". De API geeft het begin van de volgende dag ([[FTD-restpartijen-webapi-v3_0#Besluiten in v3.0\|FTD v3 B-62]]). De functie rekent dat terug naar de laatste houdbare dag; zonder haar toont een scherm een dag te laat. Ook Lonneke en Stefan kunnen haar gebruiken. `formatTime` in `core/ui` toont een tijd in de taal van het toestel: NL "8.00", EN "8:00". `formatPickupWindow` gebruikt dezelfde functie, dus een tijd ziet er overal hetzelfde uit | Startsessie, 14 nov (beslispunt 10); taal als parameter (review van Eva) en groepering (keuze van Lonneke): PR #118, 22 nov; andere talen dan NL krijgen de Engelse notatie: L-04, PR #201; `formatBestBefore`: Eva, 24 dec (commit `2e8ee80`); `formatTime`: Eva, 26 dec (commit `10b2f1f`) | Vast |
| A-29 | Koin-modules | Een Koin-module per feature en één `coreModule`, samengevoegd in `appModule` met `includes()`. De Android-implementaties staan per feature in een platform-module in `src@android/`, samen in `platformModule`. `startKoin` laadt `appModule` en `platformModule` (de lijst `koinModules`), in strenge modus: een tweede definitie van hetzelfde type geeft een fout bij het starten in plaats van de eerste stil te vervangen (Koin, z.j.-a). `AppModuleTest` controleert met dezelfde lijst dat elke constructor-afhankelijkheid een definitie heeft en dat geen type dubbel is gedefinieerd. Koin raadt `includes()` aan en laat meerdere modules aan `startKoin` toe (Koin, z.j.-a). Code in `src/` kan geen klasse uit `src@android/` zien, en met een module per feature schrijft ieder alleen in de eigen feature (§8.3, §8.8). `expect`/`actual` (Koin, z.j.-b) werkt met de toolchain, maar IntelliJ markeert het bij één platform als fout; daarom niet gebruikt (`docs/tooling-issues/`). Eva bouwde het geraamte op 15 nov (GB-1). Sinds US-14 heeft Koin twee `SessionStore`'s (Lonneke, PR #221). De `SessionStore` zonder naam is de sessie in gebruik: altijd `MemorySessionStore`, en de hele app leest daaruit (K-A4). De `SessionStore` met de naam `persistedSessionStore` (`SessionStoreNames.kt` in `core.session`) is de gewone versleutelde opslag: `corePlatformModule` maakt die met `encryptedSessionStore(androidContext(), getOrNull<SessionLogger>())`, en alleen `AuthViewModel` vraagt erom (§16.3). Een definitie met een naam botst niet met de strenge modus. `SessionStoreDefinitionTest` controleert dat er precies één `SessionStore` zonder naam en één met deze naam is. `FakeSessionStore` staat in `shared/test/` (Lonneke, PR #123). Eén module staat buiten `koinModules`: een kleine `debugModule` in `src@android/` met twee definities: de `Logger` voor de `HttpClient` (`single<Logger> { Logger.ANDROID }`) en de `SessionLogger` voor de sessieopslag (§16.6). `RestpartijenApplication` roept `modules(koinModules)` aan en in debug ook `modules(debugModule)`; elke aanroep laadt er modules bij (Koin 4.2.2, `KoinApplication.kt`; Koin, z.j.-e). `coreModule` geeft de logger door met `getOrNull()`, want Koin kan geen `null` bewaren. Een optionele afhankelijkheid met `getOrNull()` (Koin, z.j.-c) en een module "only in debug builds" (Koin, z.j.-d) staan zo in de Koin-docs (4.2.2). `koinModules` is in debug dus niet meer precies wat de app laadt (§16.6, PR #131) | Eva, 15 nov; `debugModule`: Eva, 28 nov; `SessionLogger`: Lonneke, 2 dec (#137, PR #139) | Vast |
| A-30 | Token en `401` | Een eigen client-plugin `SessionAuthorization` in `core.network`. In `onRequest` stuurt hij `Authorization: Bearer <token>` mee als er een sessie is, alleen naar de eigen host en over het eigen protocol (`allowedHost` en `allowedProtocol`; het protocol sinds PR #134), en laat hij een bestaande header staan. In `on(Send)` wist hij de sessie bij een `401`, maar alleen als het request het token van de huidige sessie meestuurde; een `401` bij het inloggen, bij een verzoek naar een andere host of bij een oud verzoek wist dus niets (§5.6). Dat werkt ook met `expectSuccess`; een test bewijst het. De `401` zelf gaat onveranderd door (A-22, A-27). De sessie wordt bij elk request opnieuw gelezen; er is geen token-cache. Ktor noemt `on(Send)` bedoeld voor onder meer authenticatie (JetBrains, z.j.-l). De `Auth`-plugin met `bearer` (JetBrains, z.j.-k) is overwogen; zijn meerwaarde zit in refresh tokens, die er niet zijn, en hij onthoudt het token tenzij je dat uitzet. Lonneke bouwde het (GB-3, PR #90 en PR #117). De `HttpClient` volgt geen redirects (`followRedirects = false`): de API redirect nooit, dus een redirect is een fout (een verkeerd adres, of iets tussen app en server) die de app moet zien in plaats van stil te volgen. Dat is niet om het token: Ktor 3.6.2 haalt `Authorization` al weg bij een andere host of poort (`HttpRedirect.kt`, regel 100–101; JetBrains, z.j.-n) (PR #121) | Eva, 15 nov; vorm van Lonneke; redirects: Eva, 21 nov | Vast |
| A-31 | Omzetten naar `ApiResult` (beslissing 1) | Eva levert de `HttpClient` en `ErrorResponseDto` (PR #121); Stefan bouwt de omzetting van antwoord of exceptie naar `ApiResult` (GB-2). `ApiError.Http` krijgt geen `code`: de app beslist op `status`, omdat FTD v3 §10.2 één `code` per status geeft. `code` staat in het foutmodel, alleen voor de log (sluit O-17). Sinds A-37 is `ErrorResponseDto` vervangen door `ErrorResponse` uit `core`; `code` is daar een `ErrorCode` en geen tekst | Stefan en Eva, 22 nov | Vast |
| A-32 | Tijdelijk inlogscherm (beslissing 3) | Lonneke bouwt in `security` een tijdelijk `LoginScreen(onLoggedIn: () -> Unit, onBack: () -> Unit)` met twee knoppen: een testsessie als `COLLECTOR` en als `SUPPLIER`, via de `SessionStore` van Koin. Nodig om K-A3 te testen; weg vóór inlevering. Vervallen: de navigatie opent het echte inlogscherm `AuthScreen` (US-12, US-13). De bestanden van het tijdelijke scherm zijn weg sinds PR #241 (24 dec) | Stefan en Lonneke, 15 nov | Vervallen |
| A-33 | Tabs per rol (beslissing 6, §16.2) | Stefan (GB-2) beheert de zichtbaarheid van de tabs in de bottom bar. Niet ingelogd: alle drie de tabs zichtbaar; Reserveringen en Mijn aanbod melden `loginRequired` (A-27). Afhaler (`COLLECTOR`): Mijn aanbod verborgen. Aanbieder en beheerder: alle drie zichtbaar. Verdwijnt de tab waar de gebruiker op staat, dan gaat de app naar Ontdekken en vervalt de back stack van die tab. Zolang de sessie nog niet is gelezen, is de tabbalk leeg: `null` betekent hier "nog niet bekend", niet "uitgelogd" (PR #229). Een verborgen tab is geen beveiliging; de API beslist | Stefan, 22 nov | Vast |
| A-34 | Eén ingang naar de API | Een repository bereikt de API alleen via `ApiClient.call`; elke aanroep geeft zo een `ApiResult` (A-22). `ApiClient` (in `core.network`) houdt de `HttpClient` en de logger bij elkaar en is een dunne schil om `apiCall` (A-31). Koin heeft alleen `ApiClient`, als `single` in `coreModule`. De `HttpClient` wordt daarbinnen gemaakt en heeft geen eigen definitie. Een repository kan hem dus niet aan Koin vragen: zo dwingt de code A-22 af, niet alleen de review. De logger geeft Koin één keer mee, met `getOrNull()` (A-29). Daarmee vervalt de afspraak van 22 november dat Stefan niets aanmeldt in `coreModule`. Grens: `ApiClient.client` is `internal`, omdat `AppModuleTest` erop controleert dat release geen logging heeft (§16.6). Code in `shared` kan er dus nog bij; dat blijft een punt voor de review. Android Developers noemt zo'n klasse een data source class: "the bridge between the application and the system for data operations" (Android Developers, z.j.-w) | Voorstel Stefan (#140), akkoord Eva, 3 dec; PR #144 | Vast |
| A-35 | Room voor het eigen aanbod | Room komt in de app, als lokale kopie van het eigen aanbod in Mijn aanbod (US-03). Het scherm leest uit Room; de repository ververst Room met `GET /suppliers/{id}/products`. Wijzigen en verwijderen gaan via de API, daarna ververst Room. Uitloggen en een `401` wissen de lokale kopie, net als de sessie (§15). Room 3.0.3 (`androidx.room3`) met de KSP van de toolchain (JetBrains, z.j.-u); een eigen `ProductDatabase` in `product/data`, de builder met `Context` in `src@android/` via Koin (A-29). Waarom: de vakdocent verplicht Room; les 12 gebruikt Room om data van de backend lokaal te bewaren; Google noemt dit het offline-first patroon met Room als *single source of truth* (Android Developers, z.j.-ab). Tot Room er is, staat het eigen aanbod in het geheugen van de repository (§8.2). Wat de proef uit #200 nog moet uitwijzen, staat in O-26 | Eva, 8 dec; met het hele team besproken tijdens de les, 22 dec | Vast; nog te bouwen (#200) |
| A-36 | Thema kiezen (US-15) | De gebruiker kiest het thema: Systeem, Licht of Donker. De standaard is Systeem. Rechtsboven in de top app bar opent een thema-icoon een menu met de drie keuzes; ernaast staat de uitlogknop (§8.4). De keuze staat in Preferences DataStore (`datastore-preferences` 1.3.0), in een eigen bestand `theme.preferences_pb` naast `session.bin`. Dat bestand is niet versleuteld, want de keuze is geen persoonsgegeven. De keuze blijft staan na uitloggen en na een `401`: zij hoort bij het toestel, en ook een bezoeker kiest een thema. Er is één DataStore per bestand, als `single<ThemeStore>` in Koin (A-29). Het bestand wordt aangemaakt in `src@android/` (§8.8). Waarom: Preferences DataStore is verplicht volgens de les, net als Room. Google raadt deze drie keuzes aan, met Systeem als standaard (Android Developers, z.j.-ac). Vanaf Android 12 kan het systeem de keuze zelf bewaren, maar `minSdk` is 24. Een menu en geen schakelaar, omdat een schakelaar maar twee standen heeft; het menu is een `DropdownMenu` onder een `IconButton` (Android Developers, z.j.-ad). Stefan bouwde het (#205, PR #250) | Profgroep, 8 dec (plek rechtsboven: Lonneke) | Vast |
| A-37 | Module `core` voor server en app ([ADR-17](adr/adr-17-module-core-voor-server-en-app.md)) | Code die de server en de app allebei gebruiken, staat in de module `core` (`kmp/lib`, platforms `jvm` en `android`, package `nl.restpartijen.core`). Daarin staan de enums (`Allergen`, `ProductCategory`, `ProductStatus`, `Role`, `ReservationStatus`), de request- en responsemodellen van alle features, `ErrorResponse` met `ErrorCode`, één `PickupWindowResponse`, en de pure regels `eurosToCents`, `isValidBarcode`, `MAX_TEXT_LENGTH` en `RegistrationRules`. Elke kant zet de modellen zelf om naar zijn eigen typen, in bestanden `<Model>Mapping.kt`. Waarom: een kopie in de app kon achterlopen op de server, en niets bewaakte dat (#154). JetBrains raadt een module `core` aan "for code shared between the server and clients, such as models and validation" (JetBrains, z.j.-r). Een wijziging in `core` raakt de server en de app tegelijk en vraagt daarom twee reviews | Voorstel Eva, akkoord Lonneke (6 dec) en Stefan (10 dec), #154; package: Eva, 10 dec; PR #210 | Vast |

## Inhoudsopgave

1. Scope en doelstellingen
2. Betrokkenen en verdeling
3. Planning en werkwijze
4. User stories
5. Acceptatiecriteria
6. Traceability matrix
7. Definition of Done
8. Architectuur
9. Gezamenlijke basis
10. Sensoren
11. API en integratie
12. Wijzigingen aan de Web API
13. Teststrategie
14. Niet-functionele eisen (NFR)
15. Privacy by design
16. Security by design
17. Risico's
18. Begrippenlijst
19. Weggelaten secties en open punten
20. Bronnen

## 1. Scope en doelstellingen

### 1.1 Probleemstelling

De Web API uit periode 1 werkt, maar is alleen met een HTTP-client te bedienen. Een aanbieder in de winkel en een afhaler onderweg hebben een telefoon, geen IntelliJ. Zonder app bereikt het platform zijn gebruikers niet, en blijven de sensoren die de casus sterk maken (barcode scannen, aanbod in de buurt) onbenut.

### 1.2 Doel

Een app in Kotlin Multiplatform met Compose Multiplatform, met Android als target, waarmee een aanbieder restpartijen plaatst en beheert, en een afhaler aanbod in de buurt vindt, reserveert en het ophalen bevestigt. De app gebruikt de Ktor API uit periode 1 als enige bron van data ([[FTD-restpartijen-webapi-v3_0#18.3 Wat de API nu al biedt voor periode 2|FTD v3 §18.3]]).

### 1.3 In scope

- Drie tabs met detailschermen, samen zeven schermen ([[FTD-restpartijen-webapi-v3_0#18.2 Navigatiestructuur|FTD v3 §18.2]]), plus een inlogscherm.
- De user stories US-01 t/m US-07, US-10 en US-11 uit FTD v3, nu als schermen in de app, drie nieuwe stories voor inloggen en één voor het thema (§4.2).
- Kotlin Multiplatform met Android als target; schermen en logica staan in de gedeelde module (A-03).
- Drie sensoren: camera, GPS en vingerafdruk (A-06).
- Nederlandse en Engelse gebruikersinterface; code en commentaar in het Engels.
- Https op de Ktor API (A-07).
- Unit tests en UI-tests (§13).

### 1.4 Buiten scope

- De beheerfuncties US-08 en US-09. Zij blijven bereikbaar via de HTTP-client van IntelliJ ([[FTD-restpartijen-webapi-v3_0#18.4 Request-flow tussen de app en de API|FTD v3 §18.4]]).
- Een grafiek met het prijsverloop. Lonneke koos voor inloggen en registreren ([[FTD-restpartijen-webapi-v3_0#21. Open punten|FTD v3 §21]]).
- iOS, desktop en web als target, offline werken, een eigen navigatie per rol (een tab verbergen mag, A-33), en alles wat [[FTD-restpartijen-webapi-v3_0#1.6 Buiten scope|FTD v3 §1.6]] al uitsluit.

### 1.5 Succescriteria

- Elke use case uit [[FTD-restpartijen-webapi-v3_0#18.4 Request-flow tussen de app en de API|FTD v3 §18.4]] is in de app te doorlopen en staat in de demofilm.
- De drie sensoren werken in de gebruikersflow op de emulator en op een echte telefoon.
- Per student minimaal drie unit tests; voor de app minimaal drie UI-tests (toetsdocument, deel 2).
- Per student twee design patterns, met klassen- en sequencediagram (A-15).
- Alles werkt op 10 januari 2027; inleveren uiterlijk 17 januari 2027 (A-01).

## 2. Betrokkenen en verdeling

| Wie | Rol | Schermen | Endpoints ([[FTD-restpartijen-webapi-v3_0#10.1 Endpoints\|FTD v3 §10.1]]) | Sensor | Gezamenlijke basis |
|-----|-----|----------|--------------------------|--------|--------------------|
| Eva Bouwman | Student, F1 | Mijn aanbod, Partij toevoegen | `GET /products/lookup/{barcode}`, `POST /products`, `PUT` en `DELETE /products/{id}`, `GET /suppliers/{id}/products`, `GET` en `PUT /suppliers/{id}/opening-hours` | Camera | GB-1, GB-7 |
| Stefan Pellikaan | Student, F2 | Ontdekken (lijst en kaart), Mijn reserveringen, Reserveringsdetail | `GET /products`, `POST` en `GET /reservations`, `DELETE /reservations/{id}`, `POST /reservations/{id}/collect` | GPS | GB-2 |
| Lonneke van Oers | Student, F3 | Inloggen en registreren, Productdetail | `POST /auth/login`, `POST /auth/register`, `GET /products/{id}` | Vingerafdruk | GB-3 |
| Paul de Mast | Vakdocent, assessor | Beoordeelt sensoren, libraries buiten de lessen en de bouwtool (§19) | | | |

Verantwoordelijkheden volgen de verdeling: ieder is verantwoordelijk voor de eigen schermen, inclusief tests en het deel in dit document. Besluiten over de gezamenlijke basis en de koppelvlakken neemt de profgroep samen. Een aparte RACI-matrix voegt daar niets aan toe.

De gebruikersrollen zijn die van de API: afhaler, aanbieder en beheerder ([[FTD-restpartijen-webapi-v3_0#1.3 Doelgroep|FTD v3 §1.3]]). De app heeft geen beheerschermen. Zonder inloggen kan een gebruiker zoeken en een partij bekijken; bij de eerste actie die een rol vraagt, verschijnt het inlogscherm ([[FTD-restpartijen-webapi-v3_0#18.4 Request-flow tussen de app en de API|FTD v3 §18.4]]).

## 3. Planning en werkwijze

| Fase | Periode | Inhoud |
|------|---------|--------|
| 0 | t/m 7 nov | Besluiten en dit document (v1.0) |
| 1 | 8 t/m 29 nov | Gezamenlijke basis GB-1 t/m GB-7 (§9). 18 t/m 22 nov: persoonlijke ontwikkeling, geen werk aan de basis |
| 2 | 30 nov t/m 27 dec | Ieder de eigen schermen en sensor |
| Buffer | 28 dec t/m 10 jan | Uitloop en ziekte; alles af op 10 jan |
| 3 | 11 t/m 17 jan | Finetunen, demofilm, inleveren |

**Gezamenlijke basis (besluit Eva, 12 nov).** Zaterdag 14 november bouwen we samen de gezamenlijke basis ([[draaiboek-startsessie-android-v2]]). Ongeveer twee weken later heeft ieder het eigen gedeelde deel af (GB-1, GB-2, GB-3, GB-7). Daarna werkt ieder verder op een eigen branch. Dit past binnen fase 1. Stand 6 december: het werk aan de basis liep door tot sessie 2 op 5 december (A-23, A-27, A-34; §9), een week na het einde van fase 1.

In periode 1 werd het einde een race tegen de klok. Daarom is de buffer geen werktijd en is een feature pas af als haar deel in dit document af is (A-02). De profgroep overlegt elke zaterdag online en werkt dinsdags samen op school.

## 4. User stories

Format: "Als *rol*, wil ik *actie*, zodat *waarde*". De stories uit periode 1 zijn niet herschreven; de app geeft ze een scherm.

### 4.1 Stories uit FTD v3

US-01 t/m US-07, US-10 en US-11 krijgen een scherm in de app. Welke story op welk scherm landt en van wie het is, staat in de traceability matrix (§6). US-08 en US-09 blijven buiten de app (§1.4).

### 4.2 Nieuwe stories (Lonneke)

**US-12 — Inloggen**
Als **gebruiker** wil ik inloggen met mijn e-mailadres en wachtwoord, zodat ik kan reserveren of mijn aanbod kan beheren.
*Prioriteit: Must.* INVEST: onafhankelijk van de andere schermen; waarde voor elke actie die een rol vraagt; klein (één scherm, één endpoint); testbaar met een nep-repository.

**US-13 — Account aanmaken**
Als **nieuwe gebruiker** wil ik een account aanmaken met e-mailadres, wachtwoord en weergavenaam, zodat ik partijen kan reserveren.
*Prioriteit: Must.* INVEST: zelfde scherm als US-12 maar een eigen flow; een nieuw account is altijd een afhaler ([[FTD-restpartijen-webapi-v3_0#GI-3 Authenticatie en rollen — uitvoering: Lonneke|FTD v3 GI-3, besluit 3.7]]).

**US-14 — Inloggen met vingerafdruk**
Als **gebruiker die al eens is ingelogd** wil ik de app met mijn vingerafdruk ontgrendelen, zodat ik niet elke keer mijn wachtwoord hoef in te typen.
*Prioriteit: Should.* INVEST: bouwt op US-12 en op het bewaarde token (A-13); valt zonder gevolgen terug op wachtwoord als het toestel geen biometrie heeft. De API verandert niet.

**US-15 — Thema kiezen (Stefan)**
Als **gebruiker** wil ik kiezen of de app licht, donker of volgens mijn toestel wordt getoond, zodat ik de app prettig kan lezen, in het donker en bij fel licht.
*Prioriteit: Must.* Preferences DataStore is verplicht volgens de les, net als Room (8 dec). De API verandert niet (A-36, #205).

## 5. Acceptatiecriteria
<!-- ac-format: bullets -->

De criteria beschrijven wat de app doet. Wat de API teruggeeft, staat in [[FTD-restpartijen-webapi-v3_0#5. Acceptatiecriteria|FTD v3 §5]] en [[FTD-restpartijen-webapi-v3_0#18.4 Request-flow tussen de app en de API|§18.4]] en wordt hier niet herhaald.

### 5.1 Partij toevoegen (US-01, US-02 — Eva)

- Na het scannen van een geldige barcode zijn de velden productnaam en allergenen voorgevuld met het antwoord van `GET /products/lookup/{barcode}`.
- Bij `404`, een leeg antwoord of `manualEntryRequired` blijft het formulier leeg en kan de aanbieder alles zelf invullen; plaatsen blijft mogelijk.
- Zonder cameratoestemming toont het scherm een uitleg en een knop "Handmatig invoeren".
- Een lege productnaam geeft een melding bij het veld voordat er een request gaat.
- Bij `422` toont de app een eigen tekst bij het veld dat `field` noemt (§11.2).
- Bij `201` gaat de app terug naar Mijn aanbod en staat de nieuwe partij in de lijst.

### 5.2 Mijn aanbod (US-03, US-10 — Eva)

- Het scherm toont de partijen met status `LISTED` en `RESERVED` van de ingelogde aanbieder, met naam, actuele prijs en afhaalvenster.
- Een `LISTED` partij is te wijzigen en te verwijderen; bij een `RESERVED` partij zijn beide acties uitgeschakeld, met uitleg.
- De knop "Openingstijden" bovenaan Mijn aanbod opent een formulier met de zeven dagen van de week. Hij staat er ook als het aanbod nog leeg is.
- Elke dag heeft een schakelaar voor open of gesloten, en bij een open dag de openings- en sluitingstijd. De huidige tijden zijn ingevuld. Een gesloten dag die open gaat, begint op 8.00–18.00.
- "Opslaan" verstuurt de hele week in één keer. Een dag die gesloten is, gaat niet mee. Tijdens het versturen staat het hele formulier uit.
- De app controleert de week voordat zij die verstuurt. Sluit een open dag niet na de openingstijd, dan staat er een melding bij die dag en één boven de knop. Is geen enkele dag open, dan staat er een melding boven de knop.
- Een andere fout, zoals geen netwerk of een `422`, staat boven de knop. Wat is ingevuld, blijft staan.
- Bij een `401` opent het inlogscherm. Na het inloggen met hetzelfde account wordt dezelfde week alsnog opgeslagen. Logt iemand in met een ander account, dan weigert de server de week (`403`) en zegt de app dat de tijden bij een ander account horen.
- Na het opslaan gaat de app terug naar Mijn aanbod, met een korte bevestiging.
- Het formulier meldt dat de nieuwe tijden alleen gelden voor nieuwe partijen. Een partij die al online staat, houdt haar afhaalvenster tot zij gewijzigd wordt ([[FTD-restpartijen-webapi-v3_0#Besluiten in v3.0|FTD v3 B-61]]).
- Een tik op een partij opent een eigen detailscherm. Het toont de naam, de status, de oorspronkelijke en de actuele prijs voor de hele partij, het aantal, de houdbaarheidsdatum, de allergenen en de barcode.
- Zijn er geen allergenen of is er geen barcode, dan staat er "Geen opgegeven".
- Verwijderen vraagt eerst om bevestiging. Bij `204` gaat de app terug naar Mijn aanbod en is de partij uit de lijst. Mislukt het, dan toont het scherm een foutmelding.
- Is de partij intussen verlopen of opgehaald, dan toont het scherm alleen de naam en een melding.
- De knop Wijzigen staat op het scherm en krijgt zijn werking met het formulier van Partij toevoegen (#158).

### 5.3 Ontdekken (US-04 — Stefan)

- De lijst toont per partij naam, productsoort, actuele prijs, resterende houdbaarheid en de afstand tot de gebruiker.
- Filteren op productsoort, maximumprijs en minimale houdbaarheid stuurt de filters mee in `GET /products`; de lijst toont alleen passende partijen.
- Zonder locatietoestemming toont de lijst geen afstand en toont de kaart geen eigen positie; de rest werkt.
- De kaart toont elke aanbieder uit het resultaat als marker op de eigen coördinaten; tikken op een marker opent Productdetail.

### 5.4 Productdetail (US-07, US-05 — Lonneke, Stefan)

- Het scherm toont oorspronkelijke prijs, kortingspercentage en actuele prijs, zoals de API ze geeft.
- Een partij met status `EXPIRED` toont "niet meer beschikbaar" en geen knop "Reserveren".
- "Reserveren" zonder geldig token opent het inlogscherm; na inloggen keert de app terug naar dit scherm en voert de reservering alsnog uit.
- Bij `201` toont de app de reservering met de vastgelegde prijs en het afhaalvenster; bij `409` een melding en daarna ververste gegevens.

### 5.5 Mijn reserveringen en Reserveringsdetail (US-06, US-11 — Stefan)

- De lijst toont de eigen reserveringen, de nieuwste eerst, met status en afhaalvenster.
- Intrekken vraagt om bevestiging; bij `204` verdwijnt de reservering uit de lijst; bij `409` legt de melding uit dat zij al is afgehandeld.
- Ophalen bevestigen toont bij `200` een bevestigingsscherm dat de aanbieder kan zien; bij `422` meldt de app dat het moment buiten het afhaalvenster valt.

### 5.6 Inloggen en registreren (US-12, US-13 — Lonneke)

- Inloggen met een juist e-mailadres en wachtwoord zet het token, de rol en bij een aanbieder het `supplierId` in de sessie in gebruik, en gaat terug naar de actie waar de gebruiker mee bezig was. Of de sessie ook op het toestel blijft staan, hangt af van de vingerafdruk (§5.7).
- Bij `401` toont de app één melding ("e-mailadres of wachtwoord klopt niet") zonder te zeggen welk veld fout is.
- Het registratieformulier controleert de invoer bij een tik op "Account aanmaken", niet tijdens het typen. De regels komen uit `RegistrationRules` in `core` (A-37): e-mailadres ingevuld, niet te lang en eenvoudig van vorm; weergavenaam ingevuld en niet te lang; wachtwoord tussen de minimale en de maximale lengte. De grenzen staan alleen in `core`. Klopt een veld niet, dan krijgt het een eigen melding en gaat er geen verzoek uit.
- De server controleert daarna alles opnieuw ([[FTD-restpartijen-webapi-v3_0#Besluiten in v3.0|FTD v3 B-56]]): bij `400` met `field` toont de app `error_invalid_field` bij dat veld; bij `409` meldt de app dat het e-mailadres al bestaat.
- Na `201` bij registreren (zonder token) logt de app de gebruiker zelf in. Lukt dat niet, dan meldt de app dat het account bestaat en dat de gebruiker kan inloggen (`RegisteredNotLoggedIn`). Na het registreren volgt hetzelfde aanbod van de vingerafdruk als na een login (§5.7).
- De wachtwoordvelden zijn een `OutlinedSecureTextField`, dat de tekst zelf verbergt (#225, PR #232).
- Uitloggen wist de sessie overal: de sessie in gebruik, de gewone opslag en de kopie achter de vingerafdruk. De schermen die een rol vragen, vragen weer om inloggen (A-33).

### 5.7 Inloggen met vingerafdruk (US-14 — Lonneke)

- Na een login of registratie op een toestel met een ingestelde vingerafdruk biedt de app de vingerafdruk aan, in een dialoog. "Vingerafdruk gebruiken" vraagt meteen een vingerafdruk om de sessie op te slaan (§16.3). "Niet nu", de terugknop of buiten de dialoog tikken telt als nee: de app bewaart het token dan niet op het toestel, en de sessie leeft alleen in het geheugen tot de app sluit (Lonneke, 14 nov; §16.3).
- De sessie in gebruik start pas na het antwoord. Anders verdwijnt het scherm met de dialoog: de tabbalk volgt de rol, en een afhaler verliest de tab Mijn aanbod (A-33).
- Bij het starten van de app zet de app de sessie van de vorige keer terug, één keer per proces; de ViewModel bewaakt dat. Eerst uit de gewone versleutelde opslag (een toestel zonder vingerafdruk, O-18), daarna met de vraag om een vingerafdruk als er een sessie achter de vingerafdruk staat.
- Staat er bij de start een sessie in de gewone opslag terwijl het toestel nu wél een vingerafdruk heeft (ingelogd zonder vingerafdruk, en die later ingesteld), dan wist de app die kopie. De gebruiker logt één keer in met het wachtwoord en krijgt daarna het gewone aanbod. Zo bewaart de app op een toestel met biometrie alleen iets na een "ja". Besloten op 20 dec (voorstel Eva, akkoord Lonneke en Stefan); gebouwd in `unlockWithFingerprint()` (Lonneke, PR #236). Kan de kopie niet worden gewist, dan gebruikt de app haar ook niet en wordt de state `Error`.
- Uitkomsten van die vraag. Herkend: de gebruiker is ingelogd zonder wachtwoord. Niet herkend, geen biometrie meer, een ongeldige sleutel of een falende Keystore: het gewone inlogscherm. Weggeklikt: de gebruiker gaat verder als bezoeker, zonder inlogscherm; zoeken kan zonder inloggen (§2), en een actie die een rol vraagt, opent het inlogscherm (K-A3) (Lonneke, 14 nov). Niets opgeslagen: bezoeker.
- Na 3 vingers die niet passen, sluit de app de vraag zelf en opent zij het inlogscherm. De eigen blokkade van Android na 5 pogingen toont de pincode van het toestel en bereikt de app niet als antwoord (gezien op de emulator). Dat na 3 pogingen het inlogscherm verschijnt, is op de emulator niet gezien: daar bleef de blokkade van Android op de voorgrond (PR #221).
- Komt er een vingerafdruk bij, dan wordt de sleutel ongeldig. De app wist de kopie achter de vingerafdruk, de gebruiker logt in met het wachtwoord, en daarna komt het aanbod terug. Gedekt door een unit test, niet op de emulator nagelopen (PR #221).
- Eindigt de sessie in gebruik (een `401` of uitloggen), dan wist de app ook de bewaarde kopieën: de gewone en die achter de vingerafdruk. Is het token verlopen terwijl de gebruiker net een vingerafdruk gaf, dan wist de app dus beide kopieën en opent zij het gewone inlogscherm met wachtwoord (K-A3). Gebouwd in `AuthViewModel.removeKeptCopiesWhenTheSessionEnds()`, aangeroepen in `AppNavigation`, en op de emulator nagelopen (PR #221). Vier unit tests in `AuthViewModelFingerprintTest` dekken deze functie (UT-L3; O-10, PR #241).

### 5.8 Geldt voor alle schermen

- Elke tekst in de interface komt uit de resources (`strings.xml` in `composeResources`) en is in het Nederlands en het Engels beschikbaar; de taal volgt het toestel.
- Draaien van het scherm verliest geen ingevulde invoer en geen geladen lijst.
- De gebruiker kiest Systeem, Licht of Donker via een icoon in de top app bar. Zonder eerdere keuze volgt de app het toestel. De keuze geldt meteen en blijft bewaard na een herstart, uitloggen of een `401` (US-15, A-36).
- Tijdens het laden toont het scherm een voortgangsindicator. Een fout toont altijd een eigen tekst uit `strings.xml`, in het Nederlands en het Engels (§11.2). De `message` uit het foutmodel ([[FTD-restpartijen-webapi-v3_0#10.2 Validatie en foutafhandeling|FTD v3 §10.2]]) is Engels; de app toont hem nooit en schrijft hem alleen naar de log.

## 6. Traceability matrix

| Story | Scherm | ViewModel en repository | Endpoint | Test | Eigenaar |
|-------|--------|-------------------------|----------|------|----------|
| US-01, US-02 | Partij toevoegen | `AddProductViewModel`, `ProductRepository`, `BarcodeScanner` | `GET /products/lookup/{barcode}`, `POST /products` | UT-E1, UI-E1 | Eva |
| US-03, US-10 | Mijn aanbod | `SupplierOfferViewModel`, `ProductRepository`, `OpeningHoursRepository` | `GET /suppliers/{id}/products`, `PUT`/`DELETE /products/{id}`, `GET`/`PUT /suppliers/{id}/opening-hours` | UT-E2, UI-E2 | Eva |
| US-04 | Ontdekken | `DiscoverViewModel`, `SearchRepository`, `LocationProvider` | `GET /products` | UT-S1, UI-S1 | Stefan |
| US-05 | Productdetail (knop "Reserveren") | `ProductDetailViewModel` roept `ReservationRepository` uit `core` aan (K-A2) | `POST /reservations` | UT-S2 (repository, Stefan); UI-L1 (knop en `409`, Lonneke) | Lonneke: knop en ViewModel. Stefan: de repository |
| US-06, US-11 | Mijn reserveringen, Reserveringsdetail | `ReservationViewModel`, `ReservationRepository` | `GET /reservations`, `DELETE /reservations/{id}`, `POST /reservations/{id}/collect` | UT-S2, UI-S2 | Stefan |
| US-07 | Productdetail | `ProductDetailViewModel`, `ProductDetailRepository` | `GET /products/{id}` | UT-L1, UI-L1 | Lonneke |
| US-12, US-13 | Inloggen en registreren | `AuthViewModel`, `AuthRepository`, `SessionStore` | `POST /auth/login`, `POST /auth/register` | UT-L2 (`AuthViewModelTest`, `AuthRepositoryTest`, `RegistrationFormTest`), UI-L2 (`AuthContentTest`, `RegisterContentTest`, `LoginNavigationTest`) | Lonneke |
| US-14 | Inloggen (vingerafdruk) | `AuthViewModel`, `BiometricUnlock`, twee `SessionStore`'s (A-29) | geen | UT-L3 (`AuthViewModelFingerprintTest`) | Lonneke |
| US-15 | Thema kiezen (top app bar) | `ThemeViewModel`, `ThemeStore` (A-36) | geen | `ThemeModeTest`, `ThemeStorageTest`; UI-test `ThemeMenuTest` | Stefan |

Productdetail is één scherm met één ViewModel, en het scherm is van Lonneke (A-05). De knop "Reserveren" hoort daarom bij haar; wat de knop doet, zit in de `ReservationRepository` van Stefan. Zo gebruikt de ene feature de andere niet rechtstreeks (§8.3, K-A2). Productdetail heeft een eigen repository in `pricing/data`, zodat features los blijven van elkaar (§8.3).

Een test-ID staat voor de groep tests bij die rij (ViewModel en repository), niet voor één test. Het minimum per student staat in §13.

De klassennamen zijn een voorstel. Ieder werkt de eigen rij uit in het klassendiagram van de eigen feature (§19, open punt O-5).

## 7. Definition of Done

Een story is af als:

- [ ] De code is gemerged via een pull request met minimaal één review door een groepsgenoot.
- [ ] De unit tests voor de ViewModel en de repository zijn groen, inclusief minimaal één foutsituatie.
- [ ] De UI-test voor de hoofdactie van de story is groen (§13). Uitzondering: voor US-14 volstaat de unit test UT-L3 met een nep-`BiometricUnlock`, omdat een sensor in een test altijd nepinvoer krijgt (§10, §13; Eva, 6 dec).
- [ ] Alle acceptatiecriteria uit §5 zijn aantoonbaar gehaald, op de emulator.
- [ ] Alle teksten staan in `strings.xml` in NL en EN.
- [ ] Raakt de pull request een scherm, dan staat er van elk gewijzigd scherm een screenshot in, en is het scherm nagelopen op NFR-A7: elk icoon een `contentDescription` (decoratief `null`) en elk aanraakdoel minstens 48 dp (§14). Dezelfde regel staat in de PR-template (PR #198).
- [ ] ktlint geeft geen meldingen en de build heeft geen warnings.
- [ ] Het deel van deze story in dit document is bijgewerkt: acceptatiecriteria, traceability, klassendiagram (A-02).
- [ ] De eigenaar kan de code, de keuzes en de testaanpak zelfstandig toelichten.

## 8. Architectuur

### 8.1 Context (C4 niveau 1)

```mermaid
C4Context
    title Restpartijenplatform — context van de app
    Person(supplier, "Aanbieder", "Plaatst en beheert restpartijen")
    Person(collector, "Afhaler", "Zoekt, reserveert en haalt op")
    System(app, "App", "Kotlin Multiplatform, Compose Multiplatform; Android")
    System_Ext(api, "Ktor Web API", "Periode 1; enige bron van data")
    System_Ext(off, "Open Food Facts", "Productgegevens op barcode, via de API")
    Rel(supplier, app, "Gebruikt", "touch, camera")
    Rel(collector, app, "Gebruikt", "touch, GPS, vingerafdruk")
    Rel(app, api, "JSON over https", "Ktor Client")
    Rel(api, off, "https")
```

De app praat alleen met de eigen API. Open Food Facts bereikt zij nooit rechtstreeks: de lookup loopt via `GET /products/lookup/{barcode}` ([[FTD-restpartijen-webapi-v3_0#10.3 Integratie met Open Food Facts|FTD v3 §10.3]]). De kaarttegels van MapLibre komen van een tegelserver; dat is de enige andere externe verbinding (§10).

### 8.2 Drie lagen en unidirectional data flow (A-09, tevens containerniveau C4)

Een scherm toont de state en stuurt acties naar de ViewModel. De ViewModel verwerkt de actie, vraagt de repository om data en zet de nieuwe state in een `StateFlow`. Het scherm tekent zichzelf opnieuw. Data stroomt dus één kant op; een scherm wijzigt nooit zelf data. Dit is de opbouw die Google aanraadt en die de lessen 10 t/m 12 behandelen (Android Developers, z.j.-a). ViewModel en lifecycle komen uit de multiplatform-variant van Jetpack Lifecycle (JetBrains, z.j.-d).

Data die verandert terwijl een scherm haar toont, geeft de repository als `Flow` uit één bron; een eenmalige actie is een `suspend`-functie. Een wijziging gaat eerst naar de API. Lukt dat, dan werkt de repository de bron bij en krijgt elk scherm dat meekijkt de nieuwe data (Android Developers, z.j.-w; z.j.-ab). Voorlopig geldt dit alleen voor Mijn aanbod: `getSupplierProductsStream` geeft een `Flow`, en `refreshSupplierProducts` en `deleteProduct` zijn `suspend`-functies. Waarom: het overzicht laadt één keer per account, dus na verwijderen bleef de partij in de lijst staan (Eva, 22 dec). De bron is nu een lijst in het geheugen van de repository (#161); met Room wordt het de database (A-35).

Werk dat moet afmaken als de gebruiker het scherm verlaat, draait in de scope van de app en niet in `viewModelScope`. `coreModule` maakt die ene `CoroutineScope` met `SupervisorJob()` en `Dispatchers.Default`, onder de Koin-naam `applicationScopeName`. Een repository krijgt hem via de constructor. Voorlopig gebruikt alleen `deleteProduct` hem; het plaatsen van een partij (#158) volgt. Waarom: gaat de gebruiker terug terwijl de server de partij al verwijdert, dan moet de lijst in de app toch bijgewerkt worden (Eva, 25 dec; PR #247; Android Developers, z.j.-w).

```mermaid
flowchart LR
    S["Scherm (Compose)<br/>stateless, krijgt state en callbacks"] -- "actie" --> V["ViewModel<br/>UiState in StateFlow"]
    V -- "state" --> S
    V -- "suspend" --> R["Repository<br/>interface + Ktor-implementatie"]
    R -- "Flow" --> V
    R --> C["Ktor Client"] --> API["Ktor Web API"]
    R --> D["DataStore, versleuteld<br/>token, rol, supplierId"]
    R --> RM["Room (A-35, nog te bouwen)<br/>eigen aanbod"]
```

Dit is de scheiding tussen UI en logica die de toets vraagt: het scherm bevat geen bedrijfsregels, de ViewModel bevat geen Compose, en de repository is een interface die in tests door een nep-implementatie wordt vervangen. MVI is overwogen en afgewezen: het voegt voor deze omvang alleen ceremonie toe en zit niet in de lessen.

### 8.3 Modules en packages (A-14)

De app heeft twee modules (JetBrains, z.j.-c). De namen zijn `shared` en `android` (Eva, 12 nov). Daarnaast is er de module `core`, die de app met de server deelt (A-37). In `project.yaml` staan ze naast `server`: vier modules.

| Module | Soort (`product`) | Inhoud |
|--------|-------------------|--------|
| `shared` | `kmp/lib`, platforms `android` en `jvm` | Alle schermen, ViewModels, repository's en het package `core`. Code die een Android-library nodig heeft, staat in een eigen map (§8.8). De JVM is er alleen voor de UI-tests zonder emulator (§13, PR #227) |
| `core` | `kmp/lib`, platforms `jvm` en `android` | Wat de server en de app allebei gebruiken: de enums, de request- en responsemodellen, `ErrorResponse` en de pure regels (A-37). De mappen in `core/src/` staan zonder de gemeenschappelijke wortel van het package, zoals de Kotlin-codeerconventies aanraden (JetBrains, z.j.-s) |
| `android` | `android/app` | `MainActivity` en de `Application`-klasse die Koin start: start de gedeelde app op Android. Ook het manifest, `res/xml` (netwerk- en back-upregels) en het certificaat in `res/raw` (§12.1) |

De Android-app is dun: zij doet alleen het opstarten. Alles wat getest moet worden, staat in `shared`. Binnen `shared` gelden de packages hieronder.

```mermaid
flowchart TD
    subgraph root["nl.restpartijen.app"]
        navigation["navigation<br/><i>koppelt routes aan schermen; kent alle features (A-23)</i>"]
        core["core<br/><i>gedeeld: netwerk, sessie, routes, thema, fouten</i>"]
        product["product<br/><i>Eva: Mijn aanbod, Partij toevoegen, camera</i>"]
        reservation["reservation<br/><i>Stefan: Ontdekken, reserveringen, GPS en kaart</i>"]
        security["security<br/><i>Lonneke: inloggen, registreren, vingerafdruk</i>"]
        pricing["pricing<br/><i>Lonneke: Productdetail</i>"]
    end
    product --> core
    reservation --> core
    security --> core
    pricing --> core
    navigation --> product
    navigation --> reservation
    navigation --> security
    navigation --> pricing
    navigation --> core
```

Elke featurepackage heeft `ui` (schermen en ViewModels) en `data` (repository, DTO's, sensoradapter). Code die een Android-library nodig heeft, zoals de camera, staat in `src@android` (§8.8). Features gebruiken `core`, nooit elkaar. Alleen `navigation` kent alle features (A-23). Wat de ene feature van de andere nodig heeft, loopt via navigatie-argumenten of via een interface in `core` (§8.5). De indeling spiegelt de API ([[FTD-restpartijen-webapi-v3_0#8.3 Packagestructuur|FTD v3 §8.3]]), zodat bij het assessment direct te zien is welke code van wie is. De packagenaam is `nl.restpartijen.app` (A-20).

De doelstructuur van de codebase:

```
restpartijen-api/
├── server/                          bestaande Ktor-API
├── core/                            kmp/lib, jvm en android: gedeeld door server en app (A-37)
│   ├── src/                         enums, ErrorResponse, eurosToCents; per feature dto/ en regels (isValidBarcode, RegistrationRules)
│   └── test/
├── shared/                          kmp/lib, platforms android en jvm (jvm alleen voor UI-tests)
│   ├── module.yaml
│   ├── composeResources/
│   │   ├── drawable/                iconen en het logo als Android-XML (A-19)
│   │   ├── font/                    Montserrat en Inter, Regular en Bold (§8.6)
│   │   ├── values/strings.xml       Engels, de standaardtaal (A-21)
│   │   └── values-nl/strings.xml    Nederlands
│   ├── src/<package>/               nl.restpartijen.app (A-20)
│   │   ├── App.kt                   thema + permissionGate rond de navigatie
│   │   ├── navigation/              de navigatie van de app (A-23)
│   │   │   ├── AppNavigation.kt     routes → schermen, Scaffold met bottom bar + NavDisplay
│   │   │   ├── AppSavedStateConfiguration.kt  alle routes, om de back stacks te bewaren (§8.4)
│   │   │   ├── TopLevelTab.kt       de drie tabs, en welke een rol ziet (A-33)
│   │   │   ├── TabNavigator.kt      een back stack per tab
│   │   │   ├── AppTopBar.kt         de top app bar: logo en knoppen, terugpijl en titel (§8.4)
│   │   │   ├── RouteTitle.kt        de titel per route (§8.4)
│   │   │   └── AppSnackbar.kt       de snackbar in onze kleuren (§8.4)
│   │   ├── AppModule.kt             Koin: voegt de modules van core en de features samen (A-29)
│   │   ├── <feature>/<Feature>Module.kt   Koin-module per feature en voor core (A-29)
│   │   ├── core/                    gedeeld, iedereen
│   │   │   ├── network/             HttpClient (GB-1), ApiConfig (§11.1), ApiResult en ApiError (A-22), apiCall en ApiClient (GB-2, A-34)
│   │   │   ├── session/             SessionStore-interface, SessionData, DataStoreSessionStore, MemorySessionStore,
│   │   │   │                        chooseSessionStore, keysetIsTrusted (L-01) en de Koin-naam persistedSessionStore
│   │   │   │                        (GB-3, K-A4, A-29, §16.3)
│   │   │   ├── route/               routes (AppRoute), LoginRetry en LoginRequiredEffect (GB-2, K-A3)
│   │   │   ├── error/               fout → melding (GB-2)
│   │   │   ├── theme/               Material 3-thema (GB-5); de themakeuze: ThemeMode, ThemeStore, ThemeViewModel,
│   │   │   │                        ThemeMenu (US-15, A-36)
│   │   │   ├── ui/                  gedeelde laad- en foutonderdelen (GB-5)
│   │   │   ├── model/               gedeelde types: Session, Reservation (A-24); Role komt uit de module core
│   │   │   └── reservation/         ReservationRepository-interface (K-A2); de nepversie staat in test/
│   │   ├── product/                 Eva: Mijn aanbod, Partij toevoegen
│   │   │   ├── ui/                  schermen + ViewModels
│   │   │   └── data/                ProductRepository, OpeningHoursRepository, BarcodeScanner-interface,
│   │   │                            <Model>Mapping.kt: de modellen uit core omzetten naar eigen typen (A-37);
│   │   │                            ProductDatabase (Room, A-35; nog te bouwen, #200)
│   │   ├── reservation/             Stefan: Ontdekken, reserveringen, GPS en kaart
│   │   │   ├── ui/
│   │   │   └── data/                SearchRepository, ReservationRepository-implementatie, LocationProvider-interface
│   │   ├── security/                Lonneke: inloggen, registreren, vingerafdruk
│   │   │   ├── ui/                  AuthScreen, RegisterScreen, AuthViewModel, RegistrationForm (controle van het formulier)
│   │   │   └── data/                AuthRepository, BiometricUnlock-interface met UnlockResult en StoreResult
│   │   └── pricing/                 Lonneke: Productdetail
│   │       ├── ui/
│   │       └── data/                ProductDetailRepository
│   ├── src@android/<package>/       Android-implementaties (§8.8, A-26)
│   │   ├── PlatformModule.kt        platformModule en koinModules (A-29)
│   │   ├── DebugModule.kt           debugModule: de Logger voor de HttpClient en de SessionLogger, alleen in debug geladen (A-29, §16.6)
│   │   ├── <feature>/<Feature>PlatformModule.kt   Koin-module met de Android-implementaties per feature
│   │   ├── core/CorePlatformModule.kt  de engine, ApiConfig met het adres (§11.1) en de twee SessionStore's (A-29)
│   │   ├── core/session/            AndroidSessionStorage.kt: encryptedSessionStore(context, logger) en SessionLogger;
│   │   │                            SessionDataSerializer en StorageErrorsSerializer (§16.3, §16.6)
│   │   ├── core/theme/              AndroidThemeStorage.kt: het bestand theme.preferences_pb (A-36)
│   │   ├── core/permission/         de toestemmingsregel van §15 (PermissionStep, nextPermissionStep), PermissionRequestState,
│   │   │                            het uitlegscherm en LocalNetworkPermissionGate (§11.4)
│   │   ├── product/data/            BarcodeScanner met CameraX + ML Kit; de builder van ProductDatabase (A-35, #200)
│   │   ├── reservation/data/        LocationProvider
│   │   └── security/data/           AndroidBiometricUnlock (AndroidX Biometric, eigen Keystore-sleutel) en CurrentActivity
│   │                                (de activity in beeld, aangemeld door MainActivity)
│   ├── test/<package>/              zelfde packages als src/; ook FakeSessionStore, FakeBiometricUnlock en FakeReservationRepository
│   ├── test@android/<package>/      tests die code uit src@android gebruiken: AppModuleTest, SessionStoreDefinitionTest,
│   │                                de toestemmingsregel en de sessieopslag
│   └── test@jvm/<package>/          UI-tests, headless op de JVM (§13), en AppSavedStateConfigurationTest
├── android/                         android/app, alleen opstarten
│   ├── module.yaml
│   ├── src/
│   │   ├── AndroidManifest.xml
│   │   └── <package>/               MainActivity.kt (een FragmentActivity, A-11), RestpartijenApplication.kt
│   └── res/                         xml/ (netwerk- en back-upregels), raw/restpartijen.crt (§12.1), app-icoon (mipmap/, drawable/, values/colors.xml)
├── project.yaml                     modules: android, core, server, shared
├── libs.versions.toml
├── coverage.sh/.bat                 server
└── coverage-shared.sh/.bat          shared (GB-7)
```

Elke feature en `core` hebben een eigen Koin-module (A-29); de Android-implementaties staan in een platform-module in `src@android/`. `coreModule` maakt ook de `CoroutineScope` van de app, onder de naam `applicationScopeName` (§8.2). Een interface die maar één feature gebruikt, staat in `data/` van die feature. Interfaces die meerdere features gebruiken (`SessionStore`, `ReservationRepository`), staan in `core`. De nepversie van zo'n interface staat ernaast in `src/`, zolang de echte versie er nog niet is. Is de echte versie af, dan verhuist de nepversie naar `test/`, net als bij de server. `test/` volgt dezelfde packages als `src/`, de gangbare conventie. De besluiten van de startsessie staan als (A-nummer).

**Toestemmingen in `core/permission/` (Eva, 22 en 28 nov; PR #127).** De vaste toestemmingsregel van §15 geldt voor camera, locatie en lokaal netwerk. Het is dus logica die meerdere features delen, en die hoort in `core`. Een eigen package houdt `core/network` bij HTTP. Het hele package staat in `src@android/`: de regel beschrijft het toestemmingsmodel van Android (`shouldShowRequestPermissionRationale`, een dialoog die Android maar een beperkt aantal keer toont). De toestand van één vraag en de bewaking tegen een dubbele dialoog staan in `PermissionRequestState`, een gewone klasse zonder Android-code. De poort leest de feiten bij Android en geeft ze door. De tests van de regel en van `PermissionRequestState` staan in `test@android/` ([[toestemming-lokaal-netwerk]]; E-03 van #153, PR #156). `App()` krijgt de parameter `permissionGate` (een slot) en houdt het thema; `MainActivity` geeft de Android-gate `LocalNetworkPermissionGate` mee (§8.8). `shared/module.yaml` noemt `androidx.activity:activity-compose` zelf, onder `dependencies@android` (PR #227), omdat de gate `rememberLauncherForActivityResult` gebruikt. Eerst kwam die library alleen indirect binnen via Koin (1.12.4); nu is het overal 1.13.0, de versie uit `libs.versions.toml`.

**Geen vaste domain-laag.** Elke feature heeft alleen `ui` en `data`. Google noemt een domain-laag met use cases optioneel: die is alleen nodig als meerdere ViewModels dezelfde bedrijfslogica gebruiken, of als één ViewModel te complex wordt (Android Developers, z.j.-r). In onze app rekent de server prijs en korting uit ([[FTD-restpartijen-webapi-v3_0#Besluiten van de startsessie en daarna (v2.2)|FTD v3, B-24]]), en rekent de repository euro's één keer om naar centen (§11.1). Ontstaat er toch zulke logica, dan krijgt die feature een map `domain/` met een `…UseCase`-klasse. Logica die meerdere features delen, gaat naar `core`.

### 8.4 Navigatie

Navigation 3 met een bottom navigation van drie tabs: Ontdekken, Reserveringen, Mijn aanbod ([[FTD-restpartijen-webapi-v3_0#18.2 Navigatiestructuur|FTD v3 §18.2]]). Elk scherm is een route: een eigen `NavKey` die `AppRoute` implementeert (zie hieronder); het inlogscherm is een route die bovenop elke tab kan verschijnen en na succes terugkeert naar de route die hem opende. Navigation 3 is nieuw (stabiel sinds november 2025); AI-tools en oudere voorbeelden leveren vaak code voor de oudere Navigation Compose. Dat is een vast punt in de AI-verantwoording: elke suggestie wordt tegen de actuele documentatie gecontroleerd.

We gebruiken de multiplatform-variant van Navigation 3 (`org.jetbrains.androidx.navigation3:navigation3-ui`), versie 1.2.0 (JetBrains, z.j.-d). De proef van 11 nov liet twee dingen zien. Eén: zonder extra instelling hangt elke ViewModel aan de Activity, niet aan het scherm. Daarom krijgt `NavDisplay` vanaf het begin twee decorators: `rememberSaveableStateHolderNavEntryDecorator()` en `rememberViewModelStoreNavEntryDecorator()` uit `lifecycle-viewmodel-navigation3`. Twee: een `SavedStateConfiguration` met alle routes was toen niet nodig, omdat Android het enige target was. Op Android vindt `rememberNavBackStack` de routes via reflectie. Sinds `shared` ook voor de JVM bouwt, zodat UI-tests zonder emulator draaien (#186), is dat anders: de gedeelde `rememberNavBackStack` weigert de standaardconfiguratie en wil weten welke routes er zijn. Daarom implementeert elke route de sealed en `@Serializable` interface `AppRoute` in `core.route`. `appSavedStateConfiguration` in `navigation/AppSavedStateConfiguration.kt` meldt ze in één keer aan met `subclassesOfSealed<AppRoute>()`. Een nieuwe route hoeft dus alleen `AppRoute` te implementeren om bewaard te worden. `TopLevelTab.root` en `TabNavigator.navigate` nemen een `AppRoute` en geen willekeurige `NavKey`. Zo compileert een route die niet bewaard kan worden niet, in plaats van dat de app crasht zodra zij de back stack bewaart. `AppSavedStateConfigurationTest` (in `test@jvm`) bewaart en herstelt een back stack met elke route (Eva, afgestemd met Stefan, PR #227). Een scherm krijgt een `onBack`-callback, niet de back stack ([[eva-proef-kotlin-toolchain-android]]).

**Routes van Mijn aanbod.** Het detailscherm heeft de route `SupplierProductDetailRoute(productId)` in `core.route`; hij krijgt alleen het `productId`, zoals bij K-A1 (§5.2, PR #247). Openingstijden heeft de route `OpeningHoursRoute` in `core.route`. Hij heeft geen argumenten: de aanbieder komt uit de sessie (K-A4). De titel staat via `RouteTitle.kt` in de top app bar (#162, PR #251).

**Top app bar (Stefan; #206, PR #245).** `AppTopBar` staat op elk scherm. Regel 1: het logo en de knoppen. Regel 2: de terugpijl en de titel van het scherm. `RouteTitle.kt` geeft elke route een vaste titel, of `null` als het scherm nog niet is overgezet. Een nieuwe route moet daar ook in, anders compileert de app niet. Een scherm dat is overgezet, heeft zelf geen titel en terugknop meer. De knoppen zijn het thema-icoon (A-36) en de uitlogknop. De uitlogknop staat er alleen als iemand is ingelogd (#208, PR #252).

**Toetsenbord.** `MainActivity` gebruikt `adjustResize` en `AppNavigation` gebruikt `imePadding()`. Daardoor eindigt elk scherm boven het toetsenbord (PR #245).

**Snackbar.** Een korte bevestiging, zoals na het opslaan, is een snackbar. Die staat in de ene `Scaffold` van `AppNavigation.kt`, zodat hij blijft staan als het scherm sluit. `AppSnackbar` geeft hem ons groen, met gecentreerde tekst: donkergroen (`secondary`) in het lichte thema en bladgroen (`primary`) in het donkere thema. Een fout van een veld of formulier staat op het scherm zelf en niet in een snackbar, want een snackbar verdwijnt vanzelf. Een fout die bij geen scherm hoort, zoals mislukt uitloggen, is wel een snackbar. Die is rood (`error`, met `onError` voor de tekst), zodat hij niet op een bevestiging lijkt. Nu gebruiken Openingstijden (bevestiging) en de uitlogknop (fout, #208) hem (Eva, 26 en 29 dec; Android Developers, z.j.-ae).

### 8.5 Koppelvlakken tussen de features

| # | Van | Naar | Afspraak |
|---|-----|------|----------|
| K-A1 | Ontdekken (Stefan) | Productdetail (Lonneke) | De route krijgt het `productId` als argument; niets anders |
| K-A2 | Productdetail (Lonneke) | Reserveren (Stefan) | Lonneke tekent de knop; de knop roept `ReservationRepository.reserve(productId)` uit `core` aan, die Stefan implementeert |
| K-A3 | Elke actie die een rol vraagt | Inloggen (Lonneke) | Bij een `401` zonder sessie zet de navigatie `LoginRoute` bovenop de back stack; het scherm eronder blijft staan. Na een geslaagde login of registratie haalt `TabNavigator.closeLogin()` `LoginRoute` eraf, met alles wat erboven staat (`RegisterRoute`), alleen op de huidige tab, en gaat de actie alsnog door. Bij een `401` met een sessie gaat de actie één keer opnieuw, zonder inlogscherm. Uitwerking hieronder (A-27) |
| K-A4 | Inloggen (Lonneke) | Mijn aanbod (Eva) | Na inloggen staan rol en `supplierId` in `SessionStore` in `core`; Mijn aanbod leest het `supplierId` daar |

De afspraken staan als code in `core` (PR #88): `ProductDetailRoute(productId)` en `LoginRoute` in `core.route`, `ReservationRepository` in `core.reservation` en `SessionStore` in `core.session`, elk met een nepversie in `src/` tot de echte versie af is. Voor `ReservationRepository` is dat zo: Koin levert `KtorReservationRepository`, en `FakeReservationRepository` staat in `shared/test/` (#168, PR #238).

**K-A3 in code (A-27).** Een ViewModel meldt "inloggen nodig" als toestand: de UiState krijgt een veld zoals `loginRequired = true`. Het scherm ziet dat, roept zijn callback `onLoginRequired()` aan en meldt de ViewModel met `loginHandled()` dat het is afgehandeld. Een scherm met een actie die een rol vraagt, gebruikt daarvoor de composable `LoginRequiredEffect` uit `core.route`. Die roept `onShown()` aan elke keer dat het scherm zichtbaar wordt. Is `loginRequired` `true`, dan roept hij eerst `onLoginRequired()` aan en daarna `loginHandled()`. `LoginRetry.onShown()` is een `suspend`-functie en geeft alleen `true` terug als de wachtende actie is vervallen (Stefan; #214, PR #235). Google raadt aan een gebeurtenis uit de ViewModel altijd als update van de UI-state te geven, en noemt een `Channel` daarvoor een anti-pattern: de gebeurtenis kan verloren gaan (Android Developers, z.j.-s).

De actie die wacht, bijvoorbeeld `reserve(42)`, onthoudt `LoginRetry` in `core.route`. Elke ViewModel maakt er zelf één met zijn `viewModelScope` en zet `loginRequired` in zijn UiState. Krijgt de ViewModel een `401`, dan geeft hij de actie aan `LoginRetry.require(actie)`. Die kijkt één keer naar de sessie:

- Geen sessie: de plugin heeft haar gewist, dus het token was verlopen (A-30). `loginRequired` wordt `true`. `LoginRetry` wacht op de eerste sessie en voert dan de actie uit. Zodra de sessie binnenkomt, gaat `loginRequired` terug naar `false` (PR #226).
- Wel een sessie: de `401` hoorde bij een ouder token (A-30). De actie gaat meteen nog één keer, zonder inloggen. Dat is veilig: de server weigerde het eerste verzoek, dus er gebeurt niets dubbel.
- Weer een `401` in die herhaling, terwijl er nog een sessie is: `require()` geeft `false` en de ViewModel toont een fout. Zo herhaalt de actie nooit eindeloos, ook niet als het token nooit naar de API gaat (een verkeerde host of een verkeerd protocol, A-30). De limiet geldt per actie: `require()` is een `suspend`-functie en herkent aan de coroutine of de `401` uit de directe herhaling van deze actie komt. Een andere actie krijgt dus haar eigen herhaling. Dat werkt alleen als de actie zelf het werk doet (`{ reserveNow(42) }`) en geen eigen coroutine start (S-02, #151, PR #226).
- Terug vanaf het inlogscherm laat de actie vervallen. Het scherm meldt `onShown()` elke keer dat het zichtbaar wordt. Is er dan geen sessie terwijl het inlogscherm al geopend was, dan ging de gebruiker terug en vervalt de actie. Zo gaat een reservering niet later onverwacht door.
- Een nieuwe tik vervangt een actie die nog wacht. `loginRequired` gaat dan eerst terug naar `false`; zonder sessie vraagt de nieuwe actie opnieuw om inloggen (PR #226).
- Bekende grens: breekt de gebruiker predictive back af, dan is de wachtende actie al vervallen en tikt hij opnieuw (gemeld door Stefan; niet gedekt door een test).

Dat werkt omdat de ViewModel onder het inlogscherm blijft bestaan, dankzij de decorators van §8.4. `LoginRetryTest` heeft één test per gedrag. Stefan bouwde dit (GB-2; keuzes uit #106, PR #145, review Eva).

### 8.6 Technische keuzes (A-08)

| Keuze | Waarom | Alternatief, afgewezen omdat |
|-------|--------|------------------------------|
| Compose Multiplatform, Material 3 | Advies van de vakdocent (A-03). De API is gelijk aan die van Jetpack Compose uit de lessen. Compose 1.13.0, vastgezet in `shared` en `android`. Material 3 `1.13.0`: de changelog van Compose Multiplatform 1.13.0 noemt die stabiele versie als de bijbehorende (JetBrains, z.j.-t). Alle libraries staan op de nieuwste stabiele versie, op verzoek van de vakdocent (PR #223, 16 dec) | Jetpack Compose: geen Kotlin Multiplatform. Views: verouderd |
| Navigation 3, multiplatform-variant | Lesstof (les 10); advies vakdocent, 10 nov; bestaat voor Compose Multiplatform (§8.4) | Navigation Compose: oudere API |
| ViewModel en Lifecycle, multiplatform-variant | Lesstof (les 10 t/m 12); bestaat voor Compose Multiplatform (JetBrains, z.j.-d). Lifecycle 2.11.0, de versie die bij Compose 1.13 hoort (JetBrains, z.j.-t). Schermen verzamelen state met `collectAsStateWithLifecycle()` | – |
| Ktor Client, kotlinx.serialization | Lesstof (les 11); zelfde libraries als de API; multiplatform. Ktor 3.6.2, dezelfde versie als de server, met de engine OkHttp. Eén `HttpClient` met `expectSuccess` en time-outs (proef, 12 nov), en zonder redirects (A-30). Logging alleen in debug: `createHttpClient` krijgt `logger: Logger? = null`; bij `null` wordt `Logging` niet geïnstalleerd. In debug komt `Logger.ANDROID` uit de `debugModule` (A-29), met `LogLevel.INFO` (geen headers, geen body) en `format = LoggingFormat.OkHttp`; `sanitizeHeader` voor `Authorization` is het vangnet (§16.6). Zo kan een test met een eigen `Logger` de regels lezen en heeft release geen logcode (Eva, 28 nov; PR #131) | Retrofit: door de docent verouderd genoemd; alleen Android |
| Koin | Dependency injection uit de lessen; advies vakdocent, 10 nov; verbindt ook de platformcode met de gedeelde code (§8.8); eenvoudig te vervangen door nep-implementaties in tests. Koin 4.2.2, gestart in een eigen `Application`-klasse met `koin-android` (proef, 12 nov). Een module per feature; platformcode in `platformModule` (A-29). Koin logt alleen in debug: `androidLogger()` wordt alleen aangeroepen als de app debuggable is; in release gebruikt Koin zijn standaard `EmptyLogger`, die niets logt (Koin 4.2.2; Koin, z.j.-f; §16.6) | Hilt: meer configuratie, niet in de les; alleen Android |
| DataStore met `datastore-tink` voor de sessie, Preferences DataStore voor de themakeuze | De app bewaart de sessie versleuteld (A-13). DataStore 1.3.0 met `datastore-tink` versleutelt het hele sessiebestand. Tink 1.20.0: `datastore-tink` 1.3.0 vraagt in zijn pom om `tink-android` 1.20.0, en het project noemt Tink zelf nergens (`libs.versions.toml`, `shared/module.yaml`). De proef van 12 nov gebruikte 1.24.0. De themakeuze staat in Preferences DataStore (`datastore-preferences` 1.3.0), in een eigen bestand dat niet versleuteld is (A-36) | – |
| Room voor het eigen aanbod (A-35) | Een lokale kopie van het eigen aanbod in Mijn aanbod: het scherm leest uit Room en de repository ververst Room met de API. Lesstof (les 12); Google noemt dit het offline-first patroon met Room als *single source of truth* (Android Developers, z.j.-ab). Room 3.0.3 (`androidx.room3`) met de KSP van de toolchain (JetBrains, z.j.-u). Nog te bouwen (#200); tot dan staat het eigen aanbod in het geheugen van de repository (§8.2) | – |
| Coil 3 | Lesstof; afbeeldingen van producten als die er komen. Productfoto's zijn gewenst (Eva, 12 nov), maar de API heeft nog geen veld voor een afbeelding (O-13, W-A2). Niet in de proef getest; multiplatform (Claude, na te kijken) | – |
| MapLibre Compose, `FusedLocationProviderClient` | Advies van de docent (A-12). MapLibre Compose is multiplatform en op Android Beta (MapLibre, z.j.) | Google Maps: sleutel en account nodig |
| CameraX, ML Kit Barcode Scanning (gebundeld) | Eigen camerascherm laat de sensor zien; werkt zonder download (A-10). Platformcode (§8.8) | Google Code Scanner: camera in Play services, niet in onze app |
| AndroidX Biometric | Jetpack; Android raadt wachtwoord eerst en biometrie daarna aan (A-11). Platformcode (§8.8) | Eigen implementatie: onnodig en onveiliger |
| Kotlin Toolchain in IntelliJ IDEA | Advies van de vakdocent voor nieuwe projecten; zelfde bouwtool als de server; ondersteunt Kotlin Multiplatform met Android (JetBrains, z.j.-c); terugval naar Gradle kan met ktc-to-gradle (A-14). Toolchain 0.15.0, IntelliJ IDEA 2026.3. Kotlin 2.5.0, vastgezet in elke module, net als bij de server (PR #223, 16 dec). Libraries buiten de catalogi van de toolchain staan met een vaste versie in `libs.versions.toml` (Eva, 11 en 12 nov) | Gradle in Android Studio: later overstappen naar de Toolchain is veel lastiger dan andersom |
| Compose Multiplatform resources | Teksten in NL en EN (`composeResources/values/strings.xml`) en afbeeldingen, bruikbaar in de gedeelde code (JetBrains, z.j.-c) | `res/values` van Android: hoort bij de Android-app, niet bij de gedeelde code (Claude, na te kijken) |
| Eigen thema `RestpartijenTheme` in `core.theme` | Elk scherm haalt kleuren, lettertypes en vormen uit `MaterialTheme`; niemand kiest zelf een kleur. Kleuren licht van Lonneke. De donkere kleuren zijn het schema "C Grey green", dat de groep uit de mockups koos (US-15). Elk paar heeft een contrast van minstens 4,5:1. De app volgt standaard het toestel, of de keuze van de gebruiker: alleen bij Systeem volgt zij de stand van het toestel (A-36). Het thema zet alle kleurrollen die Material 3-onderdelen gebruiken (onder meer `secondaryContainer`, `surfaceContainer` en `outline`), licht en donker. Ze zijn berekend uit de primary, secondary en tertiary van Lonneke met de Material Color Utilities (het algoritme van de Material Theme Builder; Material Foundation, z.j.). Zonder dat vallen ze terug op het paarse standaardkleur van Material 3. `RestpartijenColorsTest` bewaakt dat en het contrast (PR #125). Vormen: 8 dp voor kaarten en chips (14 nov) en voor invoervelden (`extraSmall`, 28 nov). Knoppen: Material 3 maakt knoppen helemaal rond en 40 dp hoog, en het thema kan dat niet wijzigen (Google, z.j.-d; gelezen in de hoofdbranch, niet in de exacte versie `1.13.0`). Daarom gebruikt elk scherm `PrimaryButton` en `SecondaryButton` uit `core.ui`: hoeken van 8 dp en minimaal 48 dp hoog, ook het minimale aanraakdoel van NFR-A7 (PR #125). Tussenruimte: `object Spacing` in `core.theme`, met `small` 8 dp, `medium` 16 dp en `large` 24 dp, gemeten in het ontwerp van Lonneke. Een gewoon object en geen deel van `MaterialTheme`, omdat de maat niet per thema verschilt. Verschilt de maat later wel per thema, dan beschrijft Google de route met een `CompositionLocal` in het thema (Android Developers, z.j.-t) (PR #125) | De standaardkleuren van Material 3: niet onze huisstijl |
| Lettertypes Montserrat (koppen) en Inter (lopende tekst), als losse bestanden per gewicht | Keuze van Lonneke. Regular en Bold, in `composeResources/font/`. Losse bestanden, geen variabel font: een variabel font verliest zijn gewichten onder API 26, en `minSdk` is 24 (Eva, 14 nov). Beide onder de SIL Open Font License; de licenties staan in `docs/licenses/` | Roboto, het standaardlettertype: niet onze huisstijl |
| Iconen als Android-XML in Compose Multiplatform resources (A-19) | Google adviseert Material Symbols als XML van Google Fonts (Android Developers, z.j.-p). XML-vectoren laden met `painterResource` in de gedeelde code (JetBrains, z.j.-i) | De oude Material-iconenbibliotheek (`material-icons`): wordt niet meer onderhouden en Google raadt haar af (Android Developers, z.j.-p). SVG: werkt niet op Android (JetBrains, z.j.-i) |

**Iconen (A-19).** Welke route bij welke use case hoort:

| Use case | Route |
|---|---|
| Gewoon een icoon tonen | XML in `composeResources/drawable/` + `painterResource` |
| Variant per thema of taal | XML in mappen met een qualifier, zoals `drawable-dark` (JetBrains, z.j.-j) |
| Een API eist een `ImageVector` | XML + `vectorResource(Res.drawable.…)` (Android Developers, z.j.-q; JetBrains, z.j.-i) |
| Het pad bewerken in code | `ImageVector` in code (Valkyrie) |

Extra libraries buiten deze tabel mogen, als ze op klibs.io staan (akkoord vakdocent, 8 nov).

### 8.7 Kwaliteitsscenario's

- **Draaien.** De gebruiker draait het toestel tijdens het invullen van Partij toevoegen; alle ingevulde velden blijven staan (UI-test).
- **Geen netwerk.** De API is onbereikbaar; Ontdekken toont binnen 5 seconden een melding met "Opnieuw" en de app crasht niet. Daarom is de time-out voor verbinden 5 seconden, en voor het hele request 15 seconden (besluit Eva, 12 nov; bouwen in GB-1).
- **Verlopen token.** Een aanroep krijgt `401`; de app wist het token, opent het inlogscherm en keert na inloggen terug naar de actie (K-A3).
- **Sensor ontbreekt.** Geen camera, geen GPS of geen vingerafdruklezer: elk scherm heeft een route zonder de sensor (§5.1, §5.3, §5.7).

### 8.8 Platformcode

Gedeelde code staat in `src/` van de module `shared`. Code die alleen voor Android bedoeld is, staat in `src@android/`, ook als zij geen Android-library nodig heeft. In `src/` staat alleen wat elk platform zou kunnen gebruiken (JetBrains, z.j.-c). Zo staat de map `permission` in `src@android/`, al is het gewone Kotlin (PR #156; Eva, 6 dec, akkoord Stefan en Lonneke). De regel: de gedeelde code kent alleen een interface, en `src@android` levert de implementatie. Koin koppelt die twee (advies vakdocent, 10 nov), via een platform-module per feature in `src@android/`, samen in `platformModule` (A-29). Het zijn dezelfde interfaces die we al voor de tests hadden (§10).

De proef van 12 nov liet zien dat code in `src/` ook Android-API's mag gebruiken, omdat Android het enige platform is. Toch houden we `src@android/` aan, zoals deze paragraaf voorschrijft (A-26, startsessie 14 nov). Sinds `shared` ook voor de JVM bouwt (PR #227), compileert Android-code in `src/` niet meer: de build dwingt dit nu zelf af.

Eén stuk platformcode loopt niet via Koin: de gate voor het lokale netwerk (§11.4). `App()` heeft de parameter `permissionGate`, een slot, en houdt het thema. `MainActivity` geeft de Android-gate `LocalNetworkPermissionGate` mee, die in `src@android/core/permission/` staat. Zo krijgt elk platform het thema via `App()`, en hoeft code in `src/` `src@android/` niet te kennen (A-29) (Eva, 28 nov; PR #127). `App()` heeft naast `permissionGate` een tweede slot: `onDarkThemeChange`. Daarmee past `MainActivity` de kleur van de iconen in de systeembalken aan (US-15, PR #250).

| Interface | Implementatie in `src@android` |
|-----------|--------------------------------|
| `BarcodeScanner` | CameraX met ML Kit (A-10) |
| `LocationProvider` | `FusedLocationProviderClient` (A-12) |
| `BiometricUnlock` | `AndroidBiometricUnlock`: AndroidX Biometric met een eigen Keystore-sleutel (A-11, §16.3). `BiometricPrompt` heeft de activity in beeld nodig; die geeft `CurrentActivity`, waar `MainActivity` zich bij aanmeldt |
| `SessionStore` | `encryptedSessionStore`: Tink en de Android Keystore (A-13). De opslag op DataStore zelf (`DataStoreSessionStore`) staat in `src/` (§16.3) |
| `ThemeStore` | `themeStore(context)` in `AndroidThemeStorage.kt`: het bestand `theme.preferences_pb` (A-36). De opslag op Preferences DataStore zelf (`DataStoreThemeStore`) staat in `src/` |

## 9. Gezamenlijke basis

Klaar in fase 1, voordat iemand aan de eigen schermen begint. Ieder bouwt het gedeelde deel dat bij de eigen rol past, net als in periode 1 ([[FTD-restpartijen-webapi-v3_0#13. Gedeelde infrastructuur (GI-1 t/m GI-6)|FTD v3 §13]]).

| # | Onderdeel | Inhoud | Eigenaar |
|---|-----------|--------|----------|
| GB-1 | Data- en netwerklaag | Ktor Client met kotlinx.serialization, basis-URL per omgeving (O-14), Koin-opzet met een module per feature (A-29, gebouwd 15 nov), elke repository als interface (§8.2), DTO's van het foutmodel. Ook de netwerkregels uit §11.3, de vraag om toestemming voor het lokale netwerk (§11.4, §15) en loggen alleen in debug (§16.6) | Eva |
| GB-2 | Navigatie en foutafhandeling | Navigation 3, bottom navigation, het foutmodel van de API op één plek omzetten naar een melding ([[FTD-restpartijen-webapi-v3_0#10.2 Validatie en foutafhandeling\|FTD v3 §10.2]]), K-A3 | Stefan |
| GB-3 | Sessie en beveiliging | `SessionStore` op DataStore (A-13), token en `401` via de plugin `SessionAuthorization` (A-30), https op de Ktor API (A-07), en `formatPrice` (A-28) | Lonneke |
| GB-4 | Projectopzet | De modules uit §8.3, Kotlin Toolchain (A-14), ktlint, lege packages; de app start op de emulator | Samen |
| GB-5 | Thema en teksten | Material 3-thema, teksten in NL en EN via Compose Multiplatform resources, iconen (A-19), gedeelde onderdelen voor laden en fouten | Samen |
| GB-6 | Test-setup | Eén voorbeeld-unit test (ViewModel met nep-repository) en één voorbeeld-UI-test. De eerste UI-test is `SupplierOfferContentTest` (9 tests), headless op de JVM (§13, #186, PR #228) | Samen |
| GB-7 | Coverage-meting | De regeldekking van NFR-A3 in de module `shared` meten. De proef liet zien dat de JaCoCo-plugin van de server niet werkt voor `shared`: de toolchain draait Maven-plugins alleen voor JVM-modules. Daarom meten `coverage-shared.sh` en `coverage-shared.bat` met de JaCoCo-agent en de JaCoCo-CLI; het rapport staat in `build/coverage/shared/index.html`. De scripts kwamen mee met de pull request van het geraamte (PR #85). In PR #132 (29 nov) laten ze de gegenereerde code van `composeResources` buiten het rapport, en werken de paden ook op Windows; Lonneke en Stefan testten de `.bat` op Windows (#133). De scripts hebben een JDK nodig (`java` en `jar`). Hoe je de meting draait en het rapport leest: `samenwerken/android/uitleg-coverage-shared.md` | Eva |

**Stand na de startsessie (14 nov).** GB-4, GB-5 en GB-6 zijn samen gebouwd, in PR #88: de twee modules, het thema met lettertypes, logo en app-icoon, de teksten in twee talen, de gedeelde onderdelen voor laden en fouten, het voorbeeld in `example` door alle lagen met twee unit tests (op 29 december verwijderd, O-20), en de koppelvlakken van §8.5 in `core`. De UI-test van GB-6 wachtte op O-12; sinds 17 december draaien UI-tests (§13). Ieder bouwt nu het eigen deel (GB-1, GB-2, GB-3 en GB-7). Voor Stefan staat de overdracht in [[overdracht-stefan-startsessie]]. Sessie 2, waarin ieder het eigen deel overdraagt, was op 5 december ([[draaiboek-sessie-2-android]]).

Navigatie komt pas in les 10 en de Ktor Client in les 11; tot die tijd leert ieder vooruit met unit 3 en 4 en de voorbeeldcode van de docent.

## 10. Sensoren

De code van de sensoren staat in `src@android`; de gedeelde code kent alleen de interface (§8.8).

| Sensor | Eigenaar | Library | Toestemming | In de flow | In tests |
|--------|----------|---------|-------------|------------|----------|
| Camera | Eva | CameraX met ML Kit Barcode Scanning, gebundeld (`com.google.mlkit:barcode-scanning`) | `CAMERA`, gevraagd op het moment van scannen | Partij toevoegen: scannen vult naam en allergenen voor (US-02) | `BarcodeScanner` is een interface; de test geeft een vaste barcode |
| GPS | Stefan | `FusedLocationProviderClient`; kaart met MapLibre Compose | `ACCESS_COARSE_LOCATION` en `ACCESS_FINE_LOCATION`, gevraagd bij het openen van Ontdekken | Afstand per partij en eigen positie op de kaart (US-04) | `LocationProvider` is een interface; de test geeft een vaste locatie |
| Vingerafdruk | Lonneke | AndroidX Biometric (`BiometricPrompt`) | Geen aparte toestemming; het toestel moet biometrie hebben | App ontgrendelen bij een bewaard token (US-14) | `BiometricUnlock` is een interface; de test geeft "herkend" of "mislukt" |

**Camera.** ML Kit herkent EAN-13, EAN-8, UPC-A en UPC-E, de barcodes op levensmiddelen. De gebundelde variant zit in de APK, dus scannen werkt zonder download. Na de eerste herkende barcode stopt de analyse en gaat de code naar de ViewModel. De ViewModel van Partij toevoegen controleert eerst de vorm (7 t/m 14 cijfers, zoals [[FTD-restpartijen-webapi-v3_0#Besluiten in v3.0|FTD v3 B-58]]), met `isValidBarcode` uit `core`, dezelfde regel als op de server (A-37); alleen een geldige barcode gaat naar `lookup`. De API controleert hem daarna opnieuw, want daar ligt de vertrouwensgrens. Waarom: `KtorProductRepository.lookup` zet de barcode letterlijk in het pad, en een proef op 4 december liet zien dat een `/` of `?` het pad of de query verandert. Een lek is niet aangetoond: het verzoek gaat naar de eigen API met het eigen token, en de server controleert de vorm. Coderen in de repository is een extra vangnet voor later ([[tweaks-voor-later#Barcode in de URL van de lookup]]) (Eva, 4 dec; #97).

**GPS.** De app berekent de afstand zelf met de coördinaten van de aanbieder uit het zoekresultaat; de positie van de gebruiker gaat nooit naar de API ([[FTD-restpartijen-webapi-v3_0#18.1 Sensoren|FTD v3 §18.1]]). Welke tegelserver de kaart gebruikt, bepaalt Stefan in fase 2 (O-6).

**Vingerafdruk.** De eerste keer logt de gebruiker in met het wachtwoord; daarna bewaart de app het token versleuteld (A-13), als de gebruiker de vingerafdruk aanzet (§5.7). Bij het openen vraagt `BiometricPrompt` om een vingerafdruk. Zonder vingerafdruk gaat het token niet open; hoe dat werkt, staat in §16.3. Lonneke bouwt dit in US-14. De emulator doet een vingerafdruk na met het consolecommando `finger touch`. Na 24 uur is het token verlopen en is het wachtwoord weer nodig ([[FTD-restpartijen-webapi-v3_0#16.1 Authenticatie en sessiebeheer|FTD v3 §16.1]]).

## 11. API en integratie

### 11.1 Gebruik van de API

Alle endpoints staan in [[FTD-restpartijen-webapi-v3_0#10.1 Endpoints|FTD v3 §10.1]]; welke de app per use case aanroept, en in welke volgorde, in [[FTD-restpartijen-webapi-v3_0#18.4 Request-flow tussen de app en de API|FTD v3 §18.4]]. Basis-URL: `https://<host>:<poort>/api/v1/`; voor de emulator is dat `https://10.0.2.2:8443/api/v1/`. De host staat op één plek, in `corePlatformModule` in `src@android/…/core/` (`ApiConfig(host = "10.0.2.2")`; GB-1, O-14). `ApiConfig` in `core/network/` is een klasse die de host meekrijgt en er de basis-URL van maakt; poort en pad staan daar. `createHttpClient` krijgt de `ApiConfig` uit Koin, net als de engine (A-29). De emulator gebruikt `10.0.2.2`, en een telefoon in hetzelfde netwerk werkt door één regel in `corePlatformModule` aan te passen. `10.0.2.2` is het adres van de Android-emulator, en hoort daarom niet in `src/` (E-03 van #153, PR #156). De `HttpClient` volgt geen redirects (A-30). Bedragen komen in euro's binnen, als `Double`. De app rekent ze één keer om naar centen in een `Long`, bij het omzetten van het antwoord (`<Model>Mapping.kt`, A-37) met `eurosToCents` uit `core`, en rondt daarbij af naar de dichtstbijzijnde cent ([[FTD-restpartijen-webapi-v3_0#Besluiten van de startsessie en daarna (v2.2)|FTD v3 B-25]]). Daarna rekent de rest van de app alleen met centen. Een `Double` kan bedragen als 0,10 niet precies bewaren: `0,29 × 100` is als `Double` 28,999999999999996, en afkappen zou 28 cent geven. Dit is iets anders dan B-24: de korting rondt de server naar beneden af. Bewezen met een test in de proef van 12 nov (was in v2.1: "worden niet omgerekend").

### 11.2 Foutafhandeling

Elke fout heeft één vorm: `code`, `message`, optioneel `field` ([[FTD-restpartijen-webapi-v3_0#10.2 Validatie en foutafhandeling|FTD v3 §10.2]]). Een repository geeft geen exceptie, maar een `ApiResult` terug (A-22). Hij krijgt die via `ApiClient.call`, de enige ingang naar de API (A-34):

```kotlin
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

sealed interface ApiError {
    data class Http(val status: Int, val message: String, val field: String? = null) : ApiError
    data object Network : ApiError
}
```

Omdat beide types sealed zijn, dwingt de compiler elke ViewModel om elk geval af te handelen. `Network` dekt "geen netwerk" en een time-out, die geen statuscode hebben. De types staan in `core.network` (PR #88).

**Kanttekening bij "geen exceptie" (Eva, 3 dec; review #141).** Dat geldt voor fouten die de gebruiker kan tegenkomen: een foutstatus of geen netwerk. Een `200` waarvan de JSON niet bij de DTO past (een verplicht veld ontbreekt, een type klopt niet), gooit bewust een `JsonConvertException` door `apiCall` heen, en de app crasht. Dat is een programmeerfout: DTO en server passen niet bij elkaar, en de gebruiker lost dat niet op met "Opnieuw". Hetzelfde geldt voor een ontbrekende prijs bij een `LISTED` of `RESERVED` partij: de omzetting gooit een exceptie, en er komt geen foutscherm (A-22; #213, PR #234). Kotlin gebruikt voor zulke fouten excepties die centraal worden gelogd, en een eigen type, zoals een sealed class, voor fouten die de aanroeper zelf afhandelt (JetBrains, z.j.-q). Een exceptie die niemand vangt, laat de app crashen; Google raadt aan alleen de excepties te vangen die je verwacht (Android Developers, z.j.-x). Repository-tests met echte JSON (zoals #97) vangen zo'n fout vóór de app. Overwogen en afgewezen: een nieuw soort `ApiError`; dat verandert A-22, `ApiError`, elke `when` in de ViewModels en `toErrorMessage`. Sinds A-37 bouwen de app en de server hun modellen uit dezelfde module `core`. Een model dat niet bij de server past, kan dan alleen nog ontstaan als app en server met een verschillende versie van `core` zijn gebouwd.

GB-2 zet een antwoord van de API op één plek om naar app-gedrag:

| Fout | Gedrag in de app | Tekst (naam in `strings.xml`) |
|------|------------------|-------------------------------|
| `400` met `field` | Eigen tekst bij dat veld | `error_invalid_field` |
| `400` zonder `field` | Fout in de app zelf: algemene melding en een regel in de log | `error_unexpected` |
| `401` | K-A3: zonder sessie het inlogscherm en daarna terug; met een sessie één keer opnieuw (§8.5). Het token wist de plugin (A-30) | `error_login_required` |
| `403` | Melding "hiervoor heb je een ander soort account nodig" | `error_forbidden` |
| `404` | Melding en terug naar het vorige scherm | `error_not_found` |
| `409` | Eigen melding, daarna de gegevens verversen | `error_conflict` |
| `422` met `field` | Eigen tekst bij het veld dat `field` noemt | `error_rule_field` |
| `422` zonder `field` | Melding: een regel van de API die niet over één veld gaat, zoals een afhaalperiode die voorbij is | `error_rule` |
| `500` en elke andere `5xx` | Melding en een knop "Opnieuw" | `error_server` |
| Netwerkfout (geen antwoord, time-out) | Melding en een knop "Opnieuw" | `error_network` |
| Elke andere status | Algemene melding | `common_error` |

**Teksten van meldingen (besluit Eva, 12 nov; Stefan bouwde dit in GB-2, #105, PR #142).**
- Elke melding is een eigen tekst uit `strings.xml`, in het Nederlands en het Engels. Twee talen is een toetsvoorwaarde (§1.3). De UI-laag kiest de tekst uit de resources (Android Developers, z.j.-n).
- `toErrorMessage()` in `core.error` kiest de tekst op de status; `ApiError.Network` krijgt `error_network`. De namen staan in de tabel hierboven. De Nederlandse en Engelse teksten staan in `samenwerken/android/fouttekst-tabel.md` in de repository.
- `canRetry()` in `core.error` beslist of een scherm de knop "Opnieuw" toont: alleen bij een netwerkfout en een `5xx` (#215). Wat er bij een andere status gebeurt, zoals inloggen bij `401` of verversen bij `409`, staat in de tabel hierboven.
- Bij een fout met `field` hoort de tekst bij dat veld. `core.error` geeft dan één algemene tekst en geeft het veld door. Een scherm dat een eigen tekst voor een eigen veld wil, maakt die zelf. Zo hoeft `core` de formulieren van de features niet te kennen.
- De `message` van de server is Engels. De app toont hem nooit; hij gaat alleen naar de log. Dat geldt ook bij `409` en bij een onbekende 4xx. De test `neverUsesTheServerMessage` in `ErrorMessageTest` bewijst dat.

### 11.3 Https

Android staat standaard geen onversleuteld http toe. De API heeft daarom https (A-07; W-A1 is af sinds 29 nov, PR #134). Wat er aan de API veranderde, staat in §12; wat de app doet, in §16.3.

**Netwerkregels (bouwen in GB-1).**

| Wanneer | Wat er in `network_security_config.xml` staat |
|---------|-----------------------------------------------|
| Tot W-A1 af was (29 nov) | Http stond aan voor alleen `10.0.2.2`, het adres waarmee de emulator de laptop bereikt. Dat gebeurde met een `<domain-config>` en gold in elke build (proef, 12 nov) |
| Sinds W-A1 (PR #134) | Http staat nergens meer aan: `<base-config>` zegt `cleartextTrafficPermitted="false"` en de `<domain-config>` is weg. Het zelfondertekende certificaat van onze API (`res/raw/restpartijen.crt`) staat als vertrouwd in `<debug-overrides>`. Android gebruikt dat deel alleen als de app debuggable is |

`<debug-overrides>` mag alleen `<trust-anchors>` bevatten. Http toestaan kan daar niet; dat kan alleen in `<base-config>` en `<domain-config>` (Android Developers, z.j.-e). Een release-build vertrouwt het certificaat niet en bereikt de API dus niet. Dat is een bewuste keuze (§19.1). Getest in PR #134: de regels zitten in de debug-APK (gecontroleerd met `aapt2`), en de app haalt op de emulator de producten op via `https://10.0.2.2:8443/api/v1/`.

### 11.4 Android 17 en het lokale netwerk

De toolchain zet `targetSdk` gelijk aan `compileSdk`, en dat is 37 (Android 17). Vanaf `targetSdk` 37 is het lokale netwerk dicht. Een app moet dan `ACCESS_LOCAL_NETWORK` declareren, en de gebruiker moet toestemming geven: het is een runtime-permissie in de groep "Apparaten in de buurt" (Android Developers, z.j.-g). De proef van 12 nov mat dat `10.0.2.2` meetelt als lokaal netwerk: zonder toestemming een timeout, met toestemming de lijst.

**Besluit Eva, 12 nov.** We houden `targetSdk` 37 en de app vraagt de toestemming. Toestemming vragen wordt de standaard, en we doen deze opdracht om te leren. `targetSdk` 36 stelt het probleem alleen uit. Op Android 16 en lager bestaat de permissie niet; daar vraagt de app niets. Eva bouwt de vraag om toestemming in GB-1, op het moment en volgens de regel van §15 (Eva, 15 nov). Risico: R-A8.

**Besluit Eva, 22 nov (gebouwd in PR #127).** De app vraagt `ACCESS_LOCAL_NETWORK` bij de start, om `App()` heen, alleen op Android 17 en hoger. De gebruiker krijgt uitleg en een knop "Niet nu". Bij "Niet nu" opent de app gewoon en tonen de schermen de netwerkfout met "Opnieuw" (§11.2). Vragen gaat via de Activity Result API (het `RequestPermission`-contract; Android Developers, z.j.-m), niet via Accompanist, waarvan de permissie-API experimenteel is (Google, z.j.-c). De code staat in `core/permission/` (§8.3, §8.8); de onderbouwing in [[toestemming-lokaal-netwerk]].

## 12. Wijzigingen aan de Web API

FTD v3 wijzigt niet zomaar (A-18): de tekst wijzigt alleen als een besluit over de API dat nodig maakt. Dit hoofdstuk noemt elke wijziging aan de API. Per wijziging staat welke paragraaf van FTD v3 erdoor geraakt wordt, zodat FTD v3 bruikbaar blijft als bron.

| # | Wijziging | Achterhaalt in FTD v3 | Eigenaar | Status |
|---|-----------|-----------------------|----------|--------|
| W-A1 | De API luistert op https met een zelfondertekend certificaat | §16.3 (http als bewuste keuze), §8.1 en §8.2 (noemen al https) | Lonneke (GB-3) | Af (PR #134, 29 nov). Akkoord vakdocent, 8 nov |
| W-A2 | Een afbeelding per product, voor foto's in het productoverzicht | Nog te bepalen; de API heeft nu geen veld voor een afbeelding | Nog te bepalen | Gepland, niet beslist (O-13) |
| W-A3 | `GET /suppliers/{id}/products` laat ook een verlopen gereserveerde partij weg: het filter kijkt naar een ontbrekende prijs in plaats van naar de status `EXPIRED`. Zo'n partij kwam terug met `currentPrice: null`, en niemand kan haar nog ophalen (#219) | B-64 en §10.1 ("de partijen met status `LISTED` en `RESERVED`") | Lonneke | Af (PR #222, 16 dec) |
| W-A4 | `GET /products/{id}`: een `RESERVED` partij zonder prijs (houdbaarheid voorbij) krijgt de status `EXPIRED`, net als een `LISTED` partij. `COLLECTED` blijft `COLLECTED` (#213) | §9.5 (statusmachine) | Lonneke | Af (PR #234, 19 dec) |
| W-A5 | De enums `Role`, `ProductStatus`, `ProductCategory` en `Allergen`, de request- en responsemodellen, `ReservationStatus` en `ErrorResponse` met `ErrorCode` (was `plugins`) staan in de module `core` (A-37). De omzetting blijft op de server, in `<feature>/dto/<Model>Mapping.kt`. `shared` van de server houdt de waarde-typen, de excepties en de contracten. Het afhaalvenster is één klasse, `PickupWindowResponse` in `core`. In `ProductResponse` zijn `category` en `status` een enum in plaats van `String`, net als `category` in `SearchResultResponse`; de JSON blijft gelijk. De server gebruikt de regels uit `core`: `eurosToCents` (in `Money.fromEuros`, B-25), `isValidBarcode`, `MAX_TEXT_LENGTH` (was `product/model/TextLimits.kt`, B-58) en `RegistrationRules` (in `RegistrationValidator`, B-56). De server gooit zelf nog de `ValidationException` (#154) | §8.3 (packagestructuur) en §13 (GI-5) | Eva | Af (PR #210, 11 dec) |
| W-A6 | Nieuwe versies, op verzoek van de vakdocent om van alle libraries de nieuwste stabiele versie te gebruiken (doorgegeven door Eva, 16 dec): Kotlin 2.5.0 (was 2.4.20), Ktor 3.6.2 (was 3.6.0), Exposed 1.6.2 (was 1.5.0), Kotlin Toolchain 0.15.0 (was 0.12.2), H2 2.5.252 (was 2.4.240), logback 1.6.8, MockK 1.14.13, Spring 7.1.0, Spring Security 7.2.0, Bouncy Castle 1.87, commons-logging 1.4.0 en JaCoCo 0.8.16. `kotlinx-datetime` blijft `0.8.0-0.6.x-compat`, omdat Exposed 1.6.2 nog de compat-variant vraagt. Kotlin 2.5 meldt een genegeerd resultaat van functies uit de standaardbibliotheek; wie dat bewust doet, schrijft `val _ =`, zoals bij de rijvergrendeling in `ExposedSupplierRepository`. H2 2.5.252 opent een databasebestand van 2.4.240 (getest op 16 dec) | §3.2 (versietabel en de alinea eronder), §8.2, §9.6, §13 (GI-1 regel 1.5, GI-2 regel 2.5) en §16.6 | Eva | Af (PR #223, 16 dec) |
| W-A7 | `POST /products` en `PUT /products/{id}`: is de aanbieder niet open vóór de houdbaarheidsdatum, of zijn er geen openingstijden, dan heeft de `422` `field` gelijk aan `openingHours` (was `bestBeforeAt`). Een datum die voorbij of te ver weg is, houdt `bestBeforeAt`. De app kan de twee gevallen zo uit elkaar houden (§11.2), en het scherm Partij toevoegen kan aanbieden om de openingstijden aan te passen (#158, nog te bouwen) (#248) | B-61, §5.1, §5.10 en §9.9. De tekst daar is in dezelfde PR ook aangepast | Eva | Af (PR #249, 25 dec) |

Verder biedt de API alles wat de app nodig heeft ([[FTD-restpartijen-webapi-v3_0#18.3 Wat de API nu al biedt voor periode 2|FTD v3 §18.3]]). Wat er in fase 2 bijkwam, staat in W-A3 en verder; een nieuwe wijziging krijgt het volgende nummer.

### 12.1 W-A1: https op de Ktor API

- **Waarom.** Android blokkeert standaard verkeer over http (`cleartextTrafficPermitted` staat uit). De lesbeschrijving noemt dit; zonder https bereikt de app de API niet.
- **Akkoord.** De vakdocent vindt https zelfs beter dan http (8 nov).
- **Wat.** Ktor krijgt naast de http-connector een `sslConnector` met een keystore. De instellingen komen uit de omgeving, net als `JWT_SECRET` ([[FTD-restpartijen-webapi-v3_0#16.4 Secrets|FTD v3 §16.4]]): pad naar de keystore, wachtwoord van de keystore en van de sleutel, en de alias. `.env.example` en de README noemen ze. De http-connector blijft bestaan voor de HTTP-client van IntelliJ en de demo-frontend. Gebouwd in PR #134 (Lonneke, 29 nov): de https-connector is geen eigen code geworden, maar komt uit de ingebouwde configuratie van Ktor in `application.yaml` (`ktor.deployment.sslPort` en `ktor.security.ssl.*`). De instellingen heten `HTTPS_PORT`, `HTTPS_KEYSTORE_PATH`, `HTTPS_KEYSTORE_PASSWORD`, `HTTPS_KEY_PASSWORD` en `HTTPS_KEY_ALIAS`. Zonder `HTTPS_PORT` staat https uit en draait de server alleen op http (poort 8080). De app gebruikt poort 8443. De eerste vier horen bij elkaar: alle vier, of geen. `HTTPS_KEY_ALIAS` is optioneel; de standaard is `restpartijen`. Let op bij een typefout in de naam `HTTPS_PORT`: door `$?` in `application.yaml` staat https dan stil uit, zonder foutmelding. Is `HTTPS_PORT` gezet en ontbreekt een van de andere drie, dan stopt de server met een melding (README; niet opnieuw gemeten) (Lonneke, 2 dec; #137, PR #139).
- **Certificaat.** Zelfondertekend, gemaakt met `keytool`, geldig voor `localhost`, `127.0.0.1` en `10.0.2.2`, 365 dagen (tot 28 november 2027). Het certificaat (niet de sleutel) staat als `.crt` in de Android-app (`android/res/raw/restpartijen.crt`) zodat de app het kan vertrouwen (§16.3). De keystore zelf staat niet in de repository. `.gitignore` sluit keystore- en sleutelbestanden uit (`.jks`, `.p12`, `.pfx`, `.keystore`, `.key`, `.pem`); `.crt` staat er bewust niet in, want dat gaat de app in (Lonneke, 2 dec; PR #139). De groep deelt één keystore via een privékanaal; het wachtwoord gaat via een ander kanaal. Open: een echte telefoon bereikt de laptop op een ander adres, en daarvoor geldt dit certificaat niet (O-14).
- **Wat niet verandert.** Endpoints, foutmodel, JWT en seeddata blijven zoals in FTD v3. De code freeze van 24 oktober 2026 wordt voor deze ene wijziging opgeheven; de wijziging komt via een pull request met review.
- **Test.** Een integratietest die over https inlogt en een beschermde endpoint aanroept (`HttpsLoginRealAppTest`). De test start de server met `EngineMain.createServer`, dus via dezelfde route als `main()`, maakt zelf een wegwerpcertificaat en gebruikt poort 0. De https-instellingen gaan mee als JVM-systeemeigenschappen in plaats van omgevingsvariabelen. Daarnaast de bestaande testen, die via `testApplication` geen connector gebruiken en dus niet veranderen.
- **Terugval.** Werkt het certificaat niet op de emulator of de telefoon (R-A6), dan blijft de API tijdelijk ook op http bereikbaar en houdt de app http aan voor alleen de host van de API, via `<domain-config>`. Dat geldt dan in elke build (§11.3). Het staat dan hier als eigen W-A-regel met motivatie. Voor de emulator is de terugval niet nodig gebleken: https werkt daar (PR #134). De echte telefoon is nog open (O-14).

### 12.2 W-A2: productfoto's (gepland, niet beslist)

- **Waarom.** Eva wil foto's in het productoverzicht (12 nov). Coil 3 staat al in §8.6 voor afbeeldingen.
- **Wat ontbreekt.** De API heeft geen veld voor een afbeelding.
- **Opties, nog niet gekozen.** (1) De URL van de productfoto uit Open Food Facts, via de barcode. (2) Een upload door de aanbieder.
- **Nog te bepalen.** De eigenaar, de bron en welke paragrafen van FTD v3 erdoor achterhaald worden. Zie O-13.

## 13. Teststrategie (A-17)

| Soort | Wat | Hoe | Minimum |
|-------|-----|-----|---------|
| Unit test | ViewModels | Nep-repository, `runTest`, controle van de `UiState` na een actie | 3 per student, waarvan 1 foutsituatie |
| Unit test | Repository's | Ktor `MockEngine` met een vast JSON-antwoord, ook het foutmodel | Per repository minimaal 1 |
| UI-test | Stateless schermen | Compose UI testing (`runComposeUiTest`): het scherm krijgt een vaste state, de test drukt en controleert. De test draait headless op de JVM, zonder emulator (#186) | 3 voor de app; per student 1 hoofdactie en 1 foutsituatie, plus 1 navigatietest |
| Nepinvoer | Sensoren | De interfaces uit §10 krijgen een nep-implementatie | Geen echte sensor in een test |

Representatieve UI-tests per student (uit [[besluiten-ftd-app]]): Eva: na het scannen is het formulier voorgevuld; lege naam geeft een melding. Stefan: filter op maximumprijs toont alleen passende partijen; intrekken met `409` meldt dat de reservering al is afgehandeld (voorstel, O-11). Lonneke: Productdetail toont de prijsopbouw; reserveren met `409` geeft een melding en ververste gegevens; een te kort wachtwoord geeft een melding bij het veld. Een UI-test hoort bij de eigenaar van het scherm: daarom staat reserveren met `409` bij Lonneke en niet bij Stefan (v1.3). Dat de repository de `409` goed doorgeeft, test Stefan in zijn unit test. Testdata is de seeddata van de API ([[FTD-restpartijen-webapi-v3_0#9.7 Seeddata|FTD v3 §9.7]]), zodat de docent met dezelfde accounts kan testen.

Werkwijze: test-driven, van rood naar groen, zoals in periode 1. Een test die alleen controleert of een tekst op het scherm staat, telt niet als representatief.

**Zo draaien de tests.** Het bewijs staat in [[eva-proef-kotlin-toolchain-android]].
- Unit tests staan in `shared/test/` en draaien met `./kotlin test -m shared`, met JUnit 5. Tests die code uit `src@android/` gebruiken, staan in `shared/test@android/` (PR #227). Test-dependencies: `kotlinx-coroutines-test` en de `MockEngine` van Ktor. We gebruiken fakes, geen mocks.
- Een test zet `Dispatchers.setMain(UnconfinedTestDispatcher())` vóór elke test en `resetMain()` erna, omdat `viewModelScope` `Dispatchers.Main` gebruikt (Android Developers, z.j.-h).
- **UI-tests staan in `shared/test@jvm/`, niet in `test/`.** Code in `test/` draait ook als Android-unittest, en daar faalt `runComposeUiTest` met `Method getMainLooper in android.os.Looper not mocked`. Op de JVM tekent Compose met Skiko en is Android niet nodig. Er is één testafhankelijkheid: `$compose.uiTest`. Instrumented tests op de emulator kent de toolchain niet: de documentatie noemt alleen `test/` en `test@platform/` (JetBrains, z.j.-g). De vakdocent liet op 15 december in zijn voorbeeldproject zien dat headless UI-tests werken met de Kotlin Toolchain (O-12). Hij gebruikt ook `kotlinx-coroutines-swing`; wij niet, omdat onze UI-tests geen ViewModel tekenen (A-17). Op `main` staan nu (29 dec) UI-tests voor Mijn aanbod (`SupplierOfferContentTest`, `SupplierProductDetailContentTest`, `OpeningHoursContentTest`), Productdetail (`ProductDetailContentTest`), inloggen en registreren (`AuthContentTest`, `RegisterContentTest`), de top app bar, de snackbar en het themamenu (`AppTopBarTest`, `AppSnackbarTest`, `ThemeMenuTest`), en twee navigatietests (`LoginNavigationTest`, `ProductDetailNavigationTest`). Minimaal drie UI-tests zijn verplicht (§1.5).
- **Vingerafdruk en registreren (Lonneke, PR #211 en #221).** UT-L3 test de ViewModel van de vingerafdruk met een `FakeBiometricUnlock` (standaard zonder vingerafdruk), die bij de gedeelde testhulpen in `test/` staat: ontgrendelen, het aanbod, ja, nee, een weggeklikte vraag, een ongeldige sleutel, uitloggen, één keer per start en het herstellen uit de gewone opslag. `RegistrationFormTest` test de controle van het formulier met de constanten uit `core`. Voor US-14 is er geen UI-test van de dialoog: dat mag volgens de uitzondering in §7. De echte `BiometricPrompt` en de Keystore-sleutel zijn alleen op de emulator gecontroleerd.
- UI-tests die later de Espresso Device API gebruiken, hebben op API 37 ook `ACCESS_LOCAL_NETWORK` nodig (Android Developers, z.j.-i).

## 14. Niet-functionele eisen (NFR)

| ID | Onderwerp | Eigenschap | Meeteenheid | Drempel | Verificatie |
|----|-----------|------------|-------------|---------|-------------|
| NFR-A1 | Interface | tweetaligheid | teksten buiten de resources | 0 | Review bij elke pull request. `./kotlin build` draait geen Android Lint (proef, 12 nov); een automatische controle is er dus nog niet |
| NFR-A2 | Broncode | stijl | ktlint-meldingen en compilerwarnings | 0 | ktlint 1.8.0 als los programma, en `allWarningsAsErrors` in elke `module.yaml`. Getest op de code van de proef op 12 nov: de build is groen en ktlint geeft nul meldingen na `ktlint --format`. In `.editorconfig` staat een uitzondering voor functies met `@Composable` |
| NFR-A3 | ViewModels en repository's | testdekking | regeldekking | ≥ 80% | `coverage-shared.sh` of `.bat` met JaCoCo (GB-7); rapport in `build/coverage/shared/index.html`, export in de testrapportage |
| NFR-A4 | Ontdekken | responsiviteit | tijd van antwoord van de API tot getekende lijst | < 1 s | Handmatig met de seeddata op de emulator, in de testrapportage |
| NFR-A5 | Alle schermen | robuustheid | crashes bij draaien, geen netwerk, geen sensor | 0 | De kwaliteitsscenario's in §8.7 als tests |
| NFR-A6 | App | compatibiliteit | minimale Android-versie | `minSdk` 24 (O-3). `compileSdk` en `targetSdk` zijn 37 (§11.4). Desugaring staat aan in `shared` en `android`: `kotlinx-datetime` gebruikt op Android `java.time`, en dat bestaat pas vanaf API 26. Met desugaring werkt `formatPickupWindow` ook op Android 7 (PR #220; Android Developers, z.j.-aa) | `minSdk` in de build |
| NFR-A7 | Alle schermen | toegankelijkheid | iconen en afbeeldingen zonder `contentDescription` (decoratieve krijgen `null`); aanraakdoelen kleiner dan 48dp; tekst met een contrast onder 4,5:1 | 0 | Vast (Eva, 12 nov). Ieder controleert de eigen schermen bij elke pull request, en de pull request bevat een screenshot van elk gewijzigd scherm (§7). Lonneke controleert het contrast in het thema (Android Developers, z.j.-o) |

De drempels zijn bescheiden: de app draait op een emulator en één telefoon, tegen een API op dezelfde laptop.

## 15. Privacy by design

De app verwerkt persoonsgegevens, maar alleen verzonnen seeddata en alleen voor de demo. Het ontwerp beschrijft wel wat bij echt gebruik zou gelden.

| Gegeven | Waar | Waarvoor | Blijft op het toestel? |
|---------|------|----------|------------------------|
| E-mailadres, wachtwoord | Inlogscherm, alleen in het geheugen tijdens het request | Inloggen | Nee: naar de API over https; nooit opgeslagen |
| Token, rol, `supplierId` | Altijd in het geheugen (de sessie in gebruik). Op het toestel alleen achter de vingerafdruk, of op een toestel zonder vingerafdruk in de gewone versleutelde opslag (A-13, O-18). Zegt de gebruiker nee op het aanbod van de vingerafdruk, dan alleen in het geheugen (§5.7, §16.3) | Sessie | Ja; gewist bij uitloggen en bij `401`, ook de bewaarde kopieën |
| Locatie van de gebruiker | Geheugen van de ViewModel | Afstand en kaart | Ja: gaat nooit naar de API ([[FTD-restpartijen-webapi-v3_0#18.1 Sensoren\|FTD v3 §18.1]]) |
| Camerabeelden | Geheugen, tijdens het scannen | Barcode herkennen | Ja: alleen de barcode gaat naar de API; geen beeld wordt bewaard |
| Vingerafdruk | Beveiligde hardware van het toestel | Ontgrendelen | Ja: de app ziet alleen "herkend" of "mislukt", nooit de afdruk |
| Themakeuze | Preferences DataStore, `theme.preferences_pb`, niet versleuteld (A-36) | Thema | Ja; geen persoonsgegeven. Blijft staan na uitloggen en na een `401` |
| Eigen aanbod van een aanbieder | Nu in het geheugen van de repository (§8.2); met Room in een database op het toestel (A-35) | Mijn aanbod | Nu niet. Met Room wel: openbare gegevens, dus niet versleuteld; gewist bij uitloggen en bij `401` |

- **Dataminimalisatie.** De app bewaart op het toestel alleen de sessie en de themakeuze (A-36): geen locatiegeschiedenis, geen beelden. Het eigen aanbod van een aanbieder staat alleen in het geheugen, zolang de app open is. De lijst in het geheugen wordt nog niet gewist bij uitloggen of een `401`; dat komt bij Room (#200). Met Room blijft het eigen aanbod op het toestel (A-35). Dat zijn openbare gegevens, dus de database is niet versleuteld. Uitloggen en een `401` wissen de lokale kopie, net als de sessie.
- **Doelbinding.** Locatie dient alleen voor afstand en kaart; de camera alleen voor de barcode; biometrie alleen voor ontgrendelen.
- **Kaarttegels.** De kaart haalt haar tegels bij een tegelserver buiten de eigen API (§8.1). Die server ziet het IP-adres van het toestel en welk gebied de gebruiker bekijkt. Welke server het wordt en onder welke voorwaarden, staat nog open (O-6).
- **Toestemming op het moment zelf.** Camera- en locatietoestemming worden gevraagd bij de actie die ze nodig heeft, met uitleg, en zijn te weigeren zonder dat de rest stopt (§5.1, §5.3). Op Android 17 vraagt de app ook `ACCESS_LOCAL_NETWORK` (§11.4). Dat gebeurt bij de start, omdat elk scherm de API nodig heeft (Eva, 22 nov). Zonder die toestemming kan de app de API niet bereiken; het uitlegscherm legt dat uit en kan opnieuw vragen. Met de knop "Niet nu" opent de app toch, en tonen de schermen de netwerkfout met "Opnieuw" (§11.2).
- **Vaste regel voor camera, locatie en lokaal netwerk** (besluit Eva, 12 nov; Android Developers, z.j.-m):
  1. Weigert de gebruiker de eerste keer, dan geeft `shouldShowRequestPermissionRationale` `true`. De app legt dan uit waarom zij de toestemming nodig heeft, en vraagt daarna opnieuw.
  2. Weigert de gebruiker herhaaldelijk, dan toont Android de dialoog niet meer. De app blijft werken zonder die functie, en zegt waar de gebruiker de toestemming zelf kan aanzetten.
  3. De app heeft geen knop naar de instellingen om de gebruiker over te halen. Google raadt dat af.
- **Vaste regel voor de vingerafdruk (Lonneke, US-14):**
  1. Voor de vingerafdruk vraagt de app geen toestemming aan de gebruiker. Er is dus niets te weigeren.
  2. De app controleert eerst met `BiometricManager.canAuthenticate` of inloggen met de vingerafdruk kan op dit toestel.
  3. Kan het niet, of breekt de gebruiker de vingerafdruk af, dan toont de app het gewone inlogscherm met wachtwoord (§5.7).
- **Rechten van betrokkenen.** Inzage, correctie en verwijdering van een account zijn geen onderdeel van dit project; [[FTD-restpartijen-webapi-v3_0#15. Privacy by design|FTD v3 §15]] legt uit waarom.

## 16. Security by design

### 16.1 Authenticatie en sessie

- JWT van `POST /auth/login`, 24 uur geldig, geen refresh tokens ([[FTD-restpartijen-webapi-v3_0#16.1 Authenticatie en sessiebeheer|FTD v3 §16.1]]). De app stuurt het mee als `Authorization: Bearer <token>` via de eigen plugin `SessionAuthorization`, op één plek (GB-3, A-30). Bij een `401` met het huidige token wist dezelfde plugin de sessie; daarna meldt de ViewModel "inloggen nodig" (K-A3, A-27). Een `401` bij het inloggen zelf, bij een verzoek naar een andere host of bij een oud verzoek wist niets (§5.6, A-30).
- Alleen de server hasht wachtwoorden; de app stuurt het wachtwoord één keer over https en bewaart het nooit.
- Biometrie vervangt het wachtwoord niet: zij ontgrendelt een bewaard token dat de server eerder uitgaf (§10).

### 16.2 Autorisatie

De API beslist ([[FTD-restpartijen-webapi-v3_0#16.2 Autorisatiemodel|FTD v3 §16.2]]). De app verbergt alleen wat voor de rol niet zinvol is, zoals de tab Mijn aanbod voor een afhaler (A-33), en toont bij `403` een melding. Een verborgen knop is geen beveiliging; daarom controleert de app nooit zelf of iets mag.

### 16.3 Versleuteling

- In transit: https naar de API (A-07). De netwerkregels staan in §11.3: sinds W-A1 (PR #134, 29 nov) alleen https, en alleen de debug-build vertrouwt het zelfondertekende certificaat van onze API (§12.1). Het token gaat ook alleen over https mee (A-30).
- At rest: de sessie in DataStore, versleuteld (A-13). Bewezen in de proef ([[eva-proef-kotlin-toolchain-android]]):
  - De Android Keystore bewaart een hoofdsleutel in de beveiligde hardware. Die sleutel verlaat de telefoon niet.
  - Tink (`AndroidKeysetManager`) maakt de echte sleutel, AES-256-GCM, en bewaart die versleuteld met de hoofdsleutel.
  - De `AeadSerializer` uit `datastore-tink` versleutelt het hele sessiebestand (Android Developers, z.j.-j). Hij gebruikt geen `associatedData`.
  - Opbouw (Lonneke, PR #123). De opslag is in losse delen gebouwd, zodat de logica op de JVM te testen is: `SessionData` (de opslagvorm, met omzetting), `SessionDataSerializer`, `DataStoreSessionStore`, `MemorySessionStore` en de functie `chooseSessionStore`. De klasse `EncryptedSessionStore` uit de eerste opzet is vervangen door die functie. De Android-kant is `encryptedSessionStore(context, logger: SessionLogger? = null)` in `AndroidSessionStorage.kt` (`src@android`, A-26); de `SessionLogger` staat in hetzelfde bestand.
  - Opslagvorm: JSON (kotlinx.serialization) met het token, de rol als naam en het `supplierId`. Een ontbrekende of onbekende rol geeft geen sessie, en geen crash.
  - Namen: het sessiebestand is `session.bin`, in de privé-bestanden van de app. De sleutelset staat in de shared preferences `session_keyset_prefs` (sleutel `session_keyset`). De hoofdsleutel is `android-keystore://session_master_key`, het sjabloon `AES256_GCM`.
  - Kan het bestand niet worden ontsleuteld, dan begint de opslag leeg: de gebruiker is uitgelogd en de app crasht niet.
  - Gooit `AndroidKeysetManager.build()` een fout, bijvoorbeeld omdat de hoofdsleutel weg is, dan valt de app terug op `MemorySessionStore`: de sessie leeft alleen in het geheugen. In debug staat er dan een waarschuwing in Logcat, in release niets (§16.6). Voor die fout is geen herstel gebouwd (O-22).
  - Een sleutelset die niet beschermd was (L-01, PR #201). Faalt de Keystore bij een eerste start kort, dan kan Tink de sleutelset onversleuteld wegschrijven. Werkt de Keystore bij een volgende start wel, dan leest Tink die sleutelset in en zegt `isUsingKeystore()` toch ja. Daarom krijgt een sleutelset die is gemaakt terwijl de Keystore werkte, een markering. Een sleutelset zonder markering wordt niet vertrouwd (`keysetIsTrusted` in `core.session`): de app wist hem samen met `session.bin`, en de gebruiker logt opnieuw in. Op de emulator bewezen door een sleutelset zonder markering na te maken; een echte storing van de Keystore is niet getest.
  - Na uitloggen blijft `session.bin` bestaan als een lege versleutelde sessie (35 bytes), want DataStore verwijdert zijn bestand niet. Er staat dan geen token in. Een lege opslag wordt niet opnieuw gewist, zodat er geen leeg bestand bij komt (PR #221).
  - Risico: Tink raadt zelf af om de Keystore te gebruiken, omdat zij op sommige toestellen onbetrouwbaar is (Javadoc van `AndroidKeysetManager`, Tink 1.20.0, de versie die de app krijgt (§8.6); in 1.24.0 is het bestand hetzelfde, nagekeken op 22 dec; Google, z.j.-a). Op een toestel waar de Keystore hapert, schakelt Tink haar uit en staat de sleutelset onversleuteld op het toestel. We kiezen toch de Keystore, met de terugval naar het geheugen: de opzet blijft zoals in de proef (Eva, 12 nov). Zegt `isUsingKeystore()` van Tink nee, dan bewaart de app het token niet; het token staat dan dus niet op het toestel. De gebruiker gaat door als bezoeker, kan met het wachtwoord inloggen, en de sessie leeft dan alleen in het geheugen tot de app sluit (Lonneke, 14 nov).
- De vingerafdruk (US-14; Lonneke, PR #221). Het token staat op drie plekken:
  - De sessie in gebruik: altijd in het geheugen (de `SessionStore` zonder naam, A-29). De hele app leest daaruit.
  - De gewone versleutelde opslag hierboven (Koin-naam `persistedSessionStore`): alleen op een toestel zonder vingerafdruk (O-18).
  - De opslag achter de vingerafdruk. Een token achter de vingerafdruk staat niet ook in de gewone opslag.
  - Achter de vingerafdruk staan het token en het `supplierId` versleuteld met AES-GCM, met een eigen sleutel in de Android Keystore. De sleutel eist een vingerafdruk bij elk gebruik (`setUserAuthenticationRequired(true)`, `BIOMETRIC_STRONG`, tijdvenster 0) en wordt ongeldig als er een vingerafdruk bij komt (`setInvalidatedByBiometricEnrollment(true)`). De app gebruikt de sleutel via een `CryptoObject` in `BiometricPrompt` (Android Developers, z.j.-c).
  - De rol staat leesbaar in hetzelfde bestand: die hoeft niet beschermd te worden (besluit Lonneke, PR #221). De rol telt wel mee als associated data van AES-GCM, dus met een gewijzigde rol mislukt het ontsleutelen.
  - Het bestand heet `session_biometric.json`, in de privé-bestanden van de app. `AtomicFile` schrijft het, en maakt daarbij een `.bak`-bestand.
  - Dit is de best practice (OWASP, z.j.-a). De opties en de bronnen staan in [[literaire-onderbouwing-token-en-vingerafdruk]].
  - Via Tink kan dit niet: Tink maakt zijn sleutel en zijn `Cipher` zelf (Google, z.j.-a). Daarom een eigen sleutel.
  - De opslag zonder vingerafdruk blijft de basis. Zij werkt op elk toestel en blijft staan als US-14 vervalt (R-A5).
  - Zodra de sessie in gebruik eindigt (een `401` of uitloggen), wist de app ook de bewaarde kopieën. De `AuthViewModel` volgt daarvoor de sessie in gebruik (§5.7).
  - De keuze is van Eva (12 nov) en door Lonneke bevestigd (14 nov). Er is geen terugval. De echte `BiometricPrompt` en de sleutel zijn alleen op de emulator gecontroleerd.
- Back-up: het sessiebestand (`session.bin`), de sleutelset (`session_keyset_prefs`) en het bestand van de vingerafdruk (`session_biometric.json`, met de `.bak`- en `.new`-bestanden van `AtomicFile`) zijn uitgesloten van de back-up (`data_extraction_rules.xml` en `backup_rules.xml`). De Keystore-sleutel gaat niet mee in een back-up, dus een teruggezet bestand is niet te ontsleutelen (Android Developers, z.j.-k). Getest op 19 december 2026 op een Pixel 6-emulator (API 37), met de debug-build van `main` (Lonneke, #196; verslag in `docs/testresults/backup-restore-test-issue-196.md`). Een controlebestand dat niet is uitgesloten (`backup_canary.txt`), kwam in elke ronde terug; zo staat vast dat het terugzetten echt gebeurde.
  - Lokale Auto Backup, met vingerafdruk: vóór de back-up stonden er `session_biometric.json` en `session_keyset_prefs.xml`; `session.bin` was er al niet. Na het terugzetten kwamen die twee niet terug. Over `session.bin` zegt dit scenario dus niets.
  - Lokale Auto Backup, gewone sessie: `session.bin` en `session_keyset_prefs.xml` kwamen niet terug.
  - De D2D-testmodus van Android 12 en hoger, gewone sessie: `session.bin` en `session_keyset_prefs.xml` kwamen niet terug. De uitsluiting van `session.bin` is dus bewezen in het gewone scenario en in de D2D-test.
  - In elke ronde startte de app na het terugzetten zonder crash en uitgelogd, en lukte opnieuw inloggen (met vingerafdruk ook de vraag om de vingerafdruk).
  - Het bestand van de themakeuze (`theme.preferences_pb`) gaat bewust wel mee in de back-up: er staat niets privés in (A-36, PR #250).
  - De database van Room (A-35): of die mee gaat in de back-up, is nog te kiezen (#200).
  - Niet getest: een echte back-up in de cloud en een overdracht tussen twee toestellen (de lokale transport en de D2D-testmodus doen die na op één emulator); API 30 en lager, dus `backup_rules.xml`; de `.bak`- en `.new`-bestanden; en de uitsluiting van het bestand van de vingerafdruk in de D2D-test.

### 16.4 Terugvaloptie voor het token (A-13)

Vervallen in v2.3 (Eva, 12 nov). Versleuteld bewaren is in de proef bewezen (§16.3); er is geen terugval naar onversleuteld bewaren. `EncryptedSharedPreferences` gebruiken we niet: Google heeft alle API's van `security-crypto` afgeschaft, sinds versie 1.1.0-alpha07 en ook in de stabiele 1.1.0, "in favour of existing platform APIs and direct use of Android Keystore" (Android Developers, z.j.-y; z.j.-z).

### 16.5 Secrets en afhankelijkheden

- De app bevat geen secrets; het JWT-secret staat alleen op de server. Versies staan vast in de buildconfiguratie (A-14); een automatische kwetsbaarheidsscan is er niet, net als in [[FTD-restpartijen-webapi-v3_0#16.6 Afhankelijkheden|FTD v3 §16.6]]. Dependabot aanzetten in GitHub staat als taak in O-15.
- De ingeleverde zip bevat geen `.env`, `.git` of `.claude/settings.local.json` (les uit periode 1).

### 16.6 Logging

De app logt alleen als zij debuggable is: methode, URL en statuscode van elk request, één regel heen en één terug, zonder bodies. De sessieopslag logt ook alleen in debug, en alleen de klassenaam van de fout, nooit gegevens. In een release-build logt onze eigen code niets; Tink schrijft zelf een waarschuwing zonder gegevens als de Keystore niet werkt (L-06, #152; overgenomen uit de review, niet zelf in de code van Tink nagekeken). Nooit het token, wachtwoorden of locaties: headers komen niet in de log; bij een hoger niveau verbergt `sanitizeHeader` de waarde van `Authorization` (Ktor 3.6.2 toont in het OkHttp-format `██` en negeert de placeholder, `Logging.kt` regel 316 en 418; JetBrains, z.j.-m). Google raadt aan geen persoonsgegevens te loggen en loggen in productie te beperken (Android Developers, z.j.-l); OWASP raadt aan logcode uit een release-build te houden (OWASP, z.j.-b). Gebouwd in GB-1 (Eva, 12 nov; PR #131).

**Hoe het werkt (keuzes van Eva, 28 nov; [[issue-96-logging]]).**
- De Ktor Client logt via `Logger.ANDROID` naar Logcat (tag `Ktor Client`), met `LogLevel.INFO` en `format = LoggingFormat.OkHttp`. Per request twee regels, met de hele URL: één heen (`--> GET <url>`) en één terug (`<-- 200 OK <url> (12ms, 345-byte body)`). Dat is de vorm van het laagste niveau van OkHttp (`BASIC`), de gangbare vorm (Square, z.j.). Komt er geen antwoord, dan staat de regel heen er toch, gevolgd door `<-- HTTP FAILED`.
- De logger komt uit de `debugModule` in `src@android/`, die alleen in debug wordt geladen (A-29). Zonder logger installeert `createHttpClient` de plugin `Logging` niet (§8.6).
- De sessieopslag logt via een `SessionLogger` uit dezelfde `debugModule`, naar Logcat (tag `SessionStorage`). `corePlatformModule` geeft hem door met `getOrNull()`. In release is er geen logger, dus `encryptedSessionStore` logt dan niets (A-29, §16.3; Lonneke, 2 dec; #137, PR #139).
- De app weet dat zij debuggable is via `ApplicationInfo.FLAG_DEBUGGABLE`, gelezen in `RestpartijenApplication` (O-14 b; Android Developers, z.j.-v). De vlag komt uit `android:debuggable` in het manifest. Een debug-build is standaard debuggable, en voor release zet de toolchain `release.isDebuggable = false` (toolchain 0.14.1, `plugin.kt` regel 250; JetBrains, z.j.-p). `BuildConfig.DEBUG` kan niet: AGP 8 maakt standaard geen `BuildConfig` (Android Developers, z.j.-u), de toolchain zet hem niet aan, en `shared` zou hem niet zien.
- Koin logt ook alleen in debug: `androidLogger()` wordt alleen aangeroepen als de app debuggable is. In release gebruikt Koin zijn standaard `EmptyLogger`, die niets logt (Koin 4.2.2; Koin, z.j.-f).
- Kanttekening bij "in een release-build logt zij niets": de app zelf logt in release niets (geen `Ktor Client`, geen `[Koin]`, geen `SessionStorage`), maar bij de start verschijnen drie waarschuwingen van SLF4J op `System.err` ("No SLF4J providers were found … NOP"). Die komen van de interne loggers van Ktor (`KtorSimpleLoggerJvm.kt`, Ktor 3.6.2; JetBrains, z.j.-o) en bevatten geen gegevens: geen URL, geen token. Sinds Ktor 3.6.2 start SLF4J zijn initialisatie op Android op een eigen achtergrondthread (`ktor-slf4j-init`); de waarschuwingen komen uit diezelfde initialisatie en zouden er dus nog moeten zijn, nu vanuit die thread. Dat is afgeleid uit de code, niet op de emulator bekeken. Dat is bewust geaccepteerd: weghalen vraagt een extra library (een lege SLF4J-provider) voor een melding zonder inhoud. Let op: komt er later een SLF4J-provider bij (bijvoorbeeld logback-android), dan gaan de interne logs van Ktor aan en schrijft `Logger.ANDROID` via SLF4J (release-check, 29 nov).

## 17. Risico's

| ID | Risico | Kans | Impact | Maatregel | Eigenaar |
|----|--------|------|--------|-----------|----------|
| R-A2 | De Kotlin Toolchain is Alpha: een Gradle compiler plugin kan ontbreken, en IntelliJ loopt achter op Android Studio bij de Android-tools | Midden | Midden | Probleem melden bij Kotlin Toolchain (issues worden snel opgepakt); voor Android-tools kort naar Android Studio; onoplosbaar, dan omzetten naar Gradle met ktc-to-gradle. Bekende valkuil uit de proef (12 nov): na een wijziging in alleen het manifest of in `android/res/` slaagt de build, maar de APK houdt de oude versie. Oplossing: server stoppen, `./kotlin clean`, opnieuw bouwen, en met `aapt2` controleren. Te melden bij JetBrains | Samen |
| R-A3 | Navigatie en Ktor Client komen pas in les 10 en 11, na de start van fase 1 | Hoog | Midden | Vooruit leren met unit 3 en 4 en de voorbeeldcode van de docent (`fsa-lunch-tray-nav3`, `fsaSimpleRick`) | Stefan, Eva |
| R-A4 | Het token achter de vingerafdruk (US-14, §16.3) kost Lonneke te veel tijd | Midden | Laag | De opslag zonder vingerafdruk is bewezen (12 nov) en werkt los van US-14. US-14 is een Should-story en kan vervallen (R-A5). Er is geen terugval naar onversleuteld bewaren (Eva, 12 nov) | Lonneke |
| R-A5 | De buffer is kleiner dan in het oorspronkelijke plan; fase 3 is één week | Midden | Midden | Elke zaterdag toetsen of ieder op schema ligt; bij achterstand een Should-story laten vallen (US-10, US-14) | Samen |
| R-A6 | Https met een zelfondertekend certificaat werkt niet op de emulator of de telefoon | Midden | Hoog | In GB-3 als eerste testen; terugval is http voor alleen de host van de API via `<domain-config>`, in elke build (§11.3), vastgelegd als eigen W-A-regel in §12. Stand 29 nov: https werkt op de emulator (PR #134) en de terugval is niet gebruikt; de echte telefoon is nog open (O-14) | Lonneke |
| R-A7 | Compose Multiplatform en de multiplatform-varianten wijken af van de lesstof (Jetpack Compose). Voorbeelden en AI-uitvoer zijn vaak alleen voor Android | Hoog | Midden | Elke stap controleren tegen de multiplatform-documentatie. Navigation 3 en ViewModel hebben een multiplatform-variant met dezelfde API. Vast punt in de AI-verantwoording | Samen |
| R-A8 | Android 17 sluit het lokale netwerk af (`targetSdk` 37). Zonder toestemming `ACCESS_LOCAL_NETWORK` bereikt de app de API niet, en weigert de gebruiker twee keer, dan toont Android de vraag niet meer | Midden | Hoog | De app vraagt de toestemming en legt uit waarom (besluit Eva, 12 nov; §11.4) | Samen |
| R-A11 | Room (A-35): de lokale kopie toont verouderde prijzen, en DAO-tests draaien mogelijk niet met de toolchain | Nog te bepalen | Nog te bepalen | De repository ververst Room met `GET /suppliers/{id}/products`; wijzigen en verwijderen gaan via de API, daarna ververst Room. Of DAO-tests draaien met `./kotlin test -m shared`, wijst de proef uit #200 uit (O-26) | Eva |

## 18. Begrippenlijst

| Term | Betekenis |
|------|-----------|
| Compose Multiplatform | De variant van Jetpack Compose voor meerdere platforms; schermen zijn functies, net als in Jetpack Compose |
| Kotlin Multiplatform (KMP) | Kotlin-project waarvan de code op meerdere platforms kan draaien; hier met Android als enige target |
| Gedeelde code | Code in `src/` van `shared`, voor alle platforms |
| Platformcode | Code in `src@android/` die een Android-library nodig heeft (§8.8) |
| State hoisting | De toestand niet in het scherm bewaren maar erboven, zodat het scherm stateless en testbaar is |
| ViewModel | Klasse die de toestand van een scherm bijhoudt en het draaien van het scherm overleeft |
| Repository | Laag die de data haalt en bewaart; de ViewModel kent alleen de interface |
| DataStore | Jetpack-opslag voor kleine hoeveelheden data; hier de sessie, als één versleuteld bestand, en de themakeuze |
| Preferences DataStore | DataStore die losse sleutels met een waarde bewaart, zonder eigen schema; hier de themakeuze (A-36) |
| Room | Jetpack-library voor een lokale database op SQLite; hier de kopie van het eigen aanbod (A-35) |
| Tink | Cryptografie-library van Google; maakt en gebruikt de sleutel waarmee de sessie wordt versleuteld |
| `targetSdk` | De Android-versie waarvoor de app is gebouwd; bepaalt welke regels van Android gelden (§11.4) |
| Keystore | Beveiligde sleutelopslag van Android; sleutels verlaten haar niet |
| GB | Gezamenlijke basis; de zeven onderdelen uit §9 |
| K-A | Koppelvlak in de app; de vier afspraken uit §8.5 |

## 19. Weggelaten secties en open punten

### 19.1 Weggelaten secties

| Sectie | Reden |
|--------|-------|
| Executive summary | De leeswijzer en §1 volstaan voor een document van deze omvang |
| RACI-matrix | De verdeling in §2 is de volledige verantwoordelijkheid; een matrix zou haar herhalen |
| Bedrijfscontext en benefit hypothesis | Schoolproject zonder meetbare bedrijfsdoelstelling; de toetscriteria zijn het doel (§1.5) |
| Definition of Ready | De besluiten en user stories zijn vóór de start vastgelegd; een aparte DoR herhaalt §4 en §5 |
| Datamodel | De API beheert alle data ([[FTD-restpartijen-webapi-v3_0#9. Datamodel en persistentie\|FTD v3 §9]]). De app bewaart de sessie, de themakeuze (A-36) en, met Room, een kopie van het eigen aanbod (A-35, §15). Het model van die kopie komt bij #200 |
| Deployment en rollback | De app draait op een emulator of één telefoon; installatie staat in het ontwikkeldocument. Een release-build bereikt de API niet, want alleen de debug-build vertrouwt het certificaat (§11.3). Dat is een bewuste keuze (Eva, 12 nov). Wat bekend is over de release-build, staat bij O-14 |
| Observability, migratie en runbook | Logging staat in §16.6; verder niet van toepassing voor een nieuwe app zonder bestaande data |
| Compliance evidence, threat model, SBOM | Niet vereist voor scenario project; privacy en security staan in §15 en §16 |
| Approvals en sign-off | Eén regel "Akkoord" in Documentbeheer volstaat voor een profgroep van drie |

### 19.2 Open punten

Wat nog openstaat. De nummers O-1 en O-2 zijn in v2.3 vervallen.

| # | Punt | Wie | Wanneer |
|---|------|-----|---------|
| O-4 | Design patterns: ieder kiest er twee (A-15) | Ieder | Gekozen (14 nov). De eis blijft staan (A-15, §1.5). Geparkeerd (#108): het invullen waar de patterns van Lonneke en Stefan in de code komen ([[besluiten-ftd-app]]) |
| O-5 | Per feature: klassendiagram, sequencediagram en wireframes (A-16). Komen in dit document bij de feature | Ieder | Wireframes: klaar (Eva, 6 dec). Diagrammen per feature (A-02) |
| O-6 | Tegelserver voor MapLibre en de voorwaarden daarvan | Stefan | Fase 2 |
| O-8 | De bronnen in §20 nalopen vóór inlevering; de lijst is op 7 nov niet gecontroleerd. Ook: de beweringen met "(Claude)" in de tekst nakijken of schrappen (§8.6); bronnen die nergens worden aangehaald (Android Developers z.j.-b, -d en -f; JetBrains z.j.-a, -b en -f, die laatste sinds R-A10 is vervallen; Heapy; Google z.j.-b); JetBrains z.j.-e ontbreekt in de reeks | Eva | Fase 3 |
| O-11 | De UI-test voor reserveren met `409` is van Lonneke (beslist 10 nov, Eva). Nog te bevestigen: de nieuwe foutsituatie voor de UI-test van Stefan, voorstel "intrekken met `409`" (§5.5, §13) | Stefan | Vóór 10 januari (Eva, 6 dec; was: vóór fase 2) |
| O-13 | Productfoto's in het productoverzicht (W-A2). De API heeft geen veld voor een afbeelding. Opties: de foto-URL uit Open Food Facts via de barcode, of een upload door de aanbieder. Eigenaar en bron nog te bepalen | Nog te bepalen | Nog te bepalen; niet in de startsessie |
| O-14 | De echte telefoon (§1.5): het certificaat geldt alleen voor `localhost`, `127.0.0.1` en `10.0.2.2` (§12.1) en http staat nergens meer aan (§11.3), terwijl een telefoon de laptop op een ander adres bereikt. Bekend over de release-build: `kotlin package -m android` maakt een release-AAB, met R8 (minify en shrink resources) standaard aan. Ondertekenen kan met `settings.android.signing: enabled` en `kotlin tool generate-keystore`; `keystore.properties` en de keystore komen nooit in Git (JetBrains, z.j.-h). De documentatie noemt geen aparte bronnen of manifest per build type. Niet getest | Eva (GB-1) | Vóór 10 januari (Eva, 6 dec; was: fase 1) |
| O-15 | GB-4: (a) uitzoeken hoe Android Lint draait met de Kotlin Toolchain (NFR-A1); `./kotlin build` draait geen Android Lint. ktlint en `allWarningsAsErrors` zijn getest op 12 nov (NFR-A2). (b) Dependabot aanzetten in GitHub, zodat de afhankelijkheden op bekende kwetsbaarheden worden gescand (§16.5) | Eva | Vóór 10 januari (Eva, 6 dec; was: fase 1) |
| O-20 | Tijdelijke code weghalen. Er staat nog: `TemporaryScreens.kt` (nog gebruikt voor Ontdekken en Reserveringen). Al weg: het package `example` met het voorbeeld van de startsessie en zijn test (29 dec, #179), het tijdelijke inlogscherm (A-32, PR #241), `NoBiometricUnlock` en de testknoppen in `AppNavigation.kt` (PR #220, S-06). `FakeReservationRepository` staat sinds PR #238 in `test/`, en Koin levert `KtorReservationRepository` | Stefan (`TemporaryScreens.kt`) | Vóór inlevering |
| O-21 | Melden bij JetBrains: na een wijziging in alleen het manifest of `android/res/` houdt de APK de oude versie (R-A2) | Nog te bepalen | Nog te bepalen |
| O-22 | Herstel van de sessieopslag: gooit `AndroidKeysetManager.build()` een fout, dan valt de app terug op het geheugen. Sleutelset en bestand verwijderen en opnieuw beginnen is voor dat geval niet gebouwd. Wel gebouwd: een sleutelset zonder markering wordt met `session.bin` gewist (L-01, PR #201; §16.3) | Lonneke | Nog te bepalen |
| O-24 | Predictive back afbreken tijdens het inloggen: de wachtende actie is dan al vervallen en de gebruiker tikt opnieuw. Niet gedekt door een test (§8.5) | Stefan | Nog te bepalen |
| O-25 | De barcode coderen in `KtorProductRepository.lookup`, als extra vangnet naast de vormcontrole in de ViewModel en op de server (§10; [[tweaks-voor-later#Barcode in de URL van de lookup]]) | Eva | Nog te bepalen |
| O-26 | De proef uit #200 (A-35): werkt Room zonder `@ConstructedBy`, en draaien DAO-tests met `./kotlin test -m shared` (R-A11)? | Eva | Bij #200; het punt vervalt na de proef |

**Afgehandeld.** Deze punten blijven staan, omdat de tekst ernaar verwijst.

| # | Punt | Uitkomst |
|---|------|----------|
| O-3 | Minimale Android-versie (NFR-A6) | 14 nov: `minSdk` 24 is de standaard van de toolchain; geen instelling nodig |
| O-7 | Vingerafdruk en token (US-14, §16.3): (a) testen of het werkt, ook op de emulator, en controleren of `EncryptedSharedPreferences` is afgeschaft. (b) tot en met (e) zijn beantwoord op 12 en 14 nov (§5.7, §16.3) | 19 dec: getest op een Pixel 6-emulator (API 37): de sessie wordt achter de vingerafdruk opgeslagen en de vraag om de vingerafdruk werkt (Lonneke, PR #221, #196). De app gebruikt een eigen versleutelde DataStore met Tink en een eigen Keystore-sleutel. `EncryptedSharedPreferences` is afgeschaft in `security-crypto` 1.1.0 (§16.4) |
| O-9 | Terugval van A-13 | Vervallen op 12 nov: er is geen terugval; A-13 ligt vast (§16.4) |
| O-10 | Wat de app toont als het token is verlopen terwijl de gebruiker net een vingerafdruk gaf (§5.7) | 18 dec: de app wist de gewone kopie en de kopie achter de vingerafdruk, en opent het gewone inlogscherm met wachtwoord (§5.7; Lonneke, PR #221). De unit tests kwamen op 24 dec (PR #241) |
| O-12 | UI-tests draaiden niet met de Kotlin Toolchain (§13) | 15 dec: de vakdocent liet in zijn voorbeeldproject zien dat headless UI-tests werken met de Kotlin Toolchain (commit `40a93c3` van `pjfmast/inventory-kmp-ktc`). Sinds 17 dec draaien onze UI-tests headless op de JVM, in `test@jvm` (#186, PR #228) |
| O-14, deels | Het adres van de server per build type, en (b) hoe de app weet dat zij debuggable is | 21 nov: de toolchain (0.13.0 en 0.14.1) kan geen waarde per build type, want er is geen `buildConfigField` of `resValue`; niet opnieuw nagekeken voor 0.15.0 (JetBrains, z.j.-h, versie 0.14.1). Het adres staat in `corePlatformModule` (`src@android/`, sinds PR #156); een ander adres is één regel aanpassen (§11.1). Voor de demo op de emulator is het niet nodig. 28 nov: (b) via `ApplicationInfo.FLAG_DEBUGGABLE`; loggen alleen in debug geldt ook voor de sessieopslag (§16.6) |
| O-16 | Het lichtgroene randje om het app-icoon op een Pixel 9-emulator met Android 17 | 15 nov: geen fout. Het icoon stond als app-suggestie in de favorietenrij; de Pixel Launcher geeft suggesties een gekleurde rand. In de app-lade is het icoon goed (gemeten op API 37) |
| O-17 | Heeft de app de `code` uit het foutmodel nodig? | 22 nov: nee, geen `code` in `ApiError.Http` (A-31) |
| O-18 | Een toestel zonder vingerafdruk: blijft de sessie daar op het toestel staan, en wat als er later een vingerafdruk bij komt? | 20 dec: de sessie staat in de gewone versleutelde opslag (A-13). Komt er later een vingerafdruk bij, dan wist de app die kopie bij de start, en volgt na één login met het wachtwoord het gewone aanbod (§5.7; voorstel Eva, akkoord Lonneke en Stefan). Gebouwd in PR #236, met twee unit tests in `AuthViewModelFingerprintTest` (UT-L3) |
| O-19 | Mijn aanbod zonder sessie: hoe meldt de ViewModel dat er ingelogd moet worden, zonder `supplierId` (K-A4)? | 16 dec: zonder sessie vraagt Mijn aanbod via `LoginRetry` om inloggen (K-A3). Wie teruggaat zonder in te loggen, ziet "Log in om verder te gaan." met Opnieuw. Een beheerder heeft geen `supplierId` en ziet de tekst van een `403`, zonder Opnieuw (besluit 13 dec; Eva, PR #220) |
| O-23 | Een echte back-up maken en terugzetten was niet getest (§16.3) | 19 dec: getest met lokale Auto Backup en de D2D-testmodus op een Pixel 6-emulator (API 37). De sessie- en sleutelbestanden kwamen niet terug; de app startte uitgelogd en opnieuw inloggen lukte. Niet getest: een echte cloudback-up, overdracht tussen twee toestellen, API 30 en lager, en de `.bak`- en `.new`-bestanden (§16.3; Lonneke, #196, PR #233) |

## 20. Bronnen

Nog te controleren vóór inlevering (O-8). De bronnen van 12 november komen uit de bronnenlijst van de proef; daar zijn ze gelezen. Persoonlijke communicatie met de vakdocent staat volgens APA alleen in de tekst.

- Android Developers. (z.j.-a). *Guide to app architecture*. https://developer.android.com/topic/architecture
- Android Developers. (z.j.-b). *Navigation 3*. https://developer.android.com/guide/navigation/navigation-3
- Android Developers. (z.j.-c). *Show a biometric authentication dialog*. https://developer.android.com/identity/sign-in/biometric-auth
- Android Developers. (z.j.-d). *CameraX overview*. https://developer.android.com/media/camera/camerax
- Android Developers. (z.j.-e). *Network security configuration*. https://developer.android.com/privacy-and-security/security-config
- Android Developers. (z.j.-f). *Send emulator console commands*. https://developer.android.com/studio/run/emulator-console
- Android Developers. (z.j.-g). *Local network permission*. https://developer.android.com/privacy-and-security/local-network-permission
- Android Developers. (z.j.-h). *Test Kotlin coroutines on Android*. Geraadpleegd op 12 november 2026, van https://developer.android.com/kotlin/coroutines/test
- Android Developers. (z.j.-i). *Espresso API* [Espresso Device API en ACCESS_LOCAL_NETWORK op Android 17]. https://developer.android.com/studio/test/espresso-api
- Android Developers. (z.j.-j). *DataStore* [Release notes]. https://developer.android.com/jetpack/androidx/releases/datastore
- Android Developers. (z.j.-k). *Back up user data with Auto Backup*. https://developer.android.com/identity/data/autobackup
- Android Developers. (z.j.-l). *Security tips* [User data: logging]. Geraadpleegd op 12 november 2026, van https://developer.android.com/privacy-and-security/security-tips
- Android Developers. (z.j.-m). *Request runtime permissions*. Geraadpleegd op 12 november 2026, van https://developer.android.com/training/permissions/requesting
- Android Developers. (z.j.-n). *UI layer*. Geraadpleegd op 12 november 2026, van https://developer.android.com/topic/architecture/ui-layer
- Android Developers. (z.j.-o). *Make apps more accessible*. Geraadpleegd op 12 november 2026, van https://developer.android.com/guide/topics/ui/accessibility/apps
- Android Developers. (z.j.-p). *Material icons*. Geraadpleegd op 12 november 2026, van https://developer.android.com/develop/ui/compose/graphics/images/material
- Android Developers. (z.j.-q). *ImageVector.Companion.vectorResource* [API reference]. Geraadpleegd op 12 november 2026, van https://developer.android.com/reference/kotlin/androidx/compose/ui/res/vectorResource.composable
- Android Developers. (z.j.-r). *Recommendations for Android architecture*. Geraadpleegd op 12 november 2026, van https://developer.android.com/topic/architecture/recommendations
- Android Developers. (z.j.-s). *UI events*. Geraadpleegd op 14 november 2026, van https://developer.android.com/topic/architecture/ui-layer/events
- Android Developers. (z.j.-t). *Custom design systems in Compose*. Geraadpleegd op 1 december 2026, van https://developer.android.com/develop/ui/compose/designsystems/custom
- Android Developers. (z.j.-u). *Android Gradle Plugin 8.0.0 (April 2023)* [Release notes]. Geraadpleegd op 1 december 2026, van https://developer.android.com/build/releases/past-releases/agp-8-0-0-release-notes
- Android Developers. (z.j.-v). *ApplicationInfo* [API reference]. Geraadpleegd op 1 december 2026, van https://developer.android.com/reference/android/content/pm/ApplicationInfo
- Android Developers. (z.j.-w). *Data layer*. Geraadpleegd op 6 december 2026, van https://developer.android.com/topic/architecture/data-layer
- Android Developers. (z.j.-x). *Best practices for coroutines in Android*. Geraadpleegd op 6 december 2026, van https://developer.android.com/kotlin/coroutines/coroutines-best-practices
- Android Developers. (z.j.-y). *EncryptedSharedPreferences* [API reference]. Geraadpleegd op 20 december 2026, van https://developer.android.com/reference/androidx/security/crypto/EncryptedSharedPreferences
- Android Developers. (z.j.-z). *Security* [Release notes van `androidx.security`]. Geraadpleegd op 20 december 2026, van https://developer.android.com/jetpack/androidx/releases/security
- Android Developers. (z.j.-aa). *Java 8+ API desugaring support*. Geraadpleegd op 20 december 2026, van https://developer.android.com/studio/write/java8-support
- Android Developers. (z.j.-ab). *Build an offline-first app*. Geraadpleegd op 22 december 2026, van https://developer.android.com/topic/architecture/data-layer/offline-first
- Android Developers. (z.j.-ac). *Implement dark theme*. Geraadpleegd op 8 december 2026, van https://developer.android.com/develop/ui/views/theming/darktheme
- Android Developers. (z.j.-ad). *Menus*. Geraadpleegd op 8 december 2026, van https://developer.android.com/develop/ui/compose/components/menu
- Android Developers. (z.j.-ae). *Snackbar*. Geraadpleegd op 26 december 2026, van https://developer.android.com/develop/ui/compose/components/snackbar
- Bouwman, E. (2026). *Proef: Kotlin Multiplatform-project met de Kotlin Toolchain* [Vaultnotitie, 10 t/m 12 november 2026]. [[eva-proef-kotlin-toolchain-android]]
- Google. (z.j.-a). *AndroidKeysetManager.java* (Tink Java 1.20.0) [Broncode]. Geraadpleegd op 22 december 2026, van https://raw.githubusercontent.com/tink-crypto/tink-java/v1.20.0/src/main/java/com/google/crypto/tink/integration/android/AndroidKeysetManager.java
- Google. (z.j.-b). *Scan barcodes with ML Kit on Android*. https://developers.google.com/ml-kit/vision/barcode-scanning/android
- Google. (z.j.-c). *Jetpack Compose Permissions* [Documentatie van Accompanist]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/google/accompanist/blob/main/docs/permissions.md
- Google. (z.j.-d). *Button.kt* (Compose Material 3, branch `androidx-main`) [Broncode]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/Button.kt
- Heapy. (z.j.). *ktc-to-gradle* [Software]. GitHub. https://github.com/Heapy/ktc-to-gradle
- JetBrains. (z.j.-a). *klibs.io*. https://klibs.io/
- JetBrains. (z.j.-b). *SSL and certificates*. https://ktor.io/docs/server-ssl.html
- JetBrains. (z.j.-c). *Kotlin Toolchain: multiplatform* en *Compose Multiplatform* [Documentatie in de repository]. GitHub. Geraadpleegd op 10 november 2026, van https://github.com/jetbrains/kotlin-toolchain/tree/main/docs/src/user-guide
- JetBrains. (z.j.-d). *Navigation 3 in Compose Multiplatform* en *ViewModel* [Documentatie]. Geraadpleegd op 10 november 2026, van https://github.com/jetbrains/kotlin-multiplatform-dev-docs/tree/master/topics/compose
- JetBrains. (z.j.-f). *What's new in Compose Multiplatform* 1.9.3, 1.10.3, 1.11.1 en 1.12.2 [Documentatie]. Geraadpleegd op 11 november 2026, van https://github.com/JetBrains/kotlin-multiplatform-dev-docs/tree/master/topics/whats-new
- JetBrains. (z.j.-g). *Testing* [Kotlin Toolchain user guide]. GitHub. Geraadpleegd op 12 november 2026, van https://github.com/jetbrains/kotlin-toolchain/blob/main/docs/src/user-guide/testing.md
- JetBrains. (z.j.-h). *Android app* [Kotlin Toolchain user guide: Code shrinking, Signing]. GitHub. Geraadpleegd op 12 november 2026, van https://github.com/jetbrains/kotlin-toolchain/blob/main/docs/src/user-guide/product-types/android-app.md
- JetBrains. (z.j.-i). *Using multiplatform resources in your app*. Kotlin Multiplatform. Geraadpleegd op 12 november 2026, van https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html
- JetBrains. (z.j.-j). *Setup and configuration for multiplatform resources* [Qualifiers]. Kotlin Multiplatform. Geraadpleegd op 12 november 2026, van https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-setup.html
- JetBrains. (z.j.-k). *Bearer authentication in Ktor Client*. Ktor. Geraadpleegd op 15 november 2026, van https://ktor.io/docs/client-bearer-auth.html
- JetBrains. (z.j.-l). *Custom client plugins*. Ktor. Geraadpleegd op 15 november 2026, van https://ktor.io/docs/client-custom-plugins.html
- JetBrains. (z.j.-m). *Logging.kt* (Ktor 3.6.2) [Broncode]. GitHub. Geraadpleegd op 16 december 2026, van https://github.com/ktorio/ktor/blob/3.6.2/ktor-client/ktor-client-plugins/ktor-client-logging/common/src/io/ktor/client/plugins/logging/Logging.kt
- JetBrains. (z.j.-n). *HttpRedirect.kt* (Ktor 3.6.2) [Broncode]. GitHub. Geraadpleegd op 16 december 2026, van https://github.com/ktorio/ktor/blob/3.6.2/ktor-client/ktor-client-core/common/src/io/ktor/client/plugins/HttpRedirect.kt
- JetBrains. (z.j.-o). *KtorSimpleLoggerJvm.kt* (Ktor 3.6.2) [Broncode]. GitHub. Geraadpleegd op 16 december 2026, van https://github.com/ktorio/ktor/blob/3.6.2/ktor-utils/jvm/src/io/ktor/util/logging/KtorSimpleLoggerJvm.kt
- JetBrains. (z.j.-p). *plugin.kt* (Kotlin Toolchain v0.14.1) [Broncode]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/JetBrains/kotlin-toolchain/blob/v0.14.1/sources/android-integration/amper-android-gradle-plugin/src/org/jetbrains/amper/android/gradle/plugin.kt
- JetBrains. (z.j.-q). *Result* (Kotlin KEEP, standaardbibliotheek) [Ontwerpvoorstel]. GitHub. Geraadpleegd op 6 december 2026, van https://github.com/Kotlin/KEEP/blob/master/proposals/stdlib/result.md
- JetBrains. (z.j.-r). *Recommended Kotlin Multiplatform project structure*. Kotlin Multiplatform Documentation. Geraadpleegd op 10 december 2026, van https://kotlinlang.org/docs/multiplatform/multiplatform-project-recommended-structure.html
- JetBrains. (z.j.-s). *Coding conventions*. Kotlin Documentation. Geraadpleegd op 10 december 2026, van https://kotlinlang.org/docs/coding-conventions.html
- JetBrains. (z.j.-t). *CHANGELOG.md*, versie 1.13.0 (Compose Multiplatform) [Documentatie]. GitHub. Geraadpleegd op 16 december 2026, van https://github.com/JetBrains/compose-multiplatform/blob/master/CHANGELOG.md
- JetBrains. (z.j.-u). *Room* [Kotlin Toolchain user guide, v0.14.1]. GitHub. Geraadpleegd op 8 december 2026, van https://github.com/JetBrains/kotlin-toolchain/blob/v0.14.1/docs/src/user-guide/builtin-tech/ksp/room.md
- Koin. (z.j.-a). *Modules*. Geraadpleegd op 15 november 2026, van https://github.com/insertkoinio/koin/blob/main/docs/reference/koin-core/modules.md
- Koin. (z.j.-b). *Kotlin Multiplatform shared modules*. Geraadpleegd op 15 november 2026, van https://github.com/insertkoinio/koin/blob/main/docs/reference/koin-core/kmp-shared-modules.md
- Koin. (z.j.-c). *Definitions* [Optional dependencies, versie 4.2.2]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/InsertKoinIO/koin/blob/4.2.2/docs/reference/koin-core/definitions.md
- Koin. (z.j.-d). *Modules in Android* [versie 4.2.2]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/InsertKoinIO/koin/blob/4.2.2/docs/reference/koin-android/modules-android.md
- Koin. (z.j.-e). *KoinApplication.kt* (Koin 4.2.2) [Broncode]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/InsertKoinIO/koin/blob/4.2.2/projects/core/koin-core/src/commonMain/kotlin/org/koin/core/KoinApplication.kt
- Koin. (z.j.-f). *EmptyLogger.kt* (Koin 4.2.2) [Broncode]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/InsertKoinIO/koin/blob/4.2.2/projects/core/koin-core/src/commonMain/kotlin/org/koin/core/logger/EmptyLogger.kt
- MapLibre. (z.j.). *MapLibre Compose*. Geraadpleegd op 10 november 2026 (platformtabel), van https://maplibre.org/maplibre-compose/
- Material Foundation. (z.j.). *Material Color Utilities* [Software]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/material-foundation/material-color-utilities
- OWASP. (z.j.-a). *MASTG-BEST-0036: Use cryptographic binding for biometric authentication*. Geraadpleegd op 12 november 2026, van https://raw.githubusercontent.com/OWASP/owasp-mastg/master/best-practices/MASTG-BEST-0036.md
- OWASP. (z.j.-b). *MASTG-BEST-0002: Remove logging code*. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/OWASP/owasp-mastg/blob/master/best-practices/MASTG-BEST-0002.md
- Profgroep. (2026). *Restpartijenplatform — Functioneel Technisch Ontwerp Web API* (versie 3.0).
- Square. (z.j.). *HttpLoggingInterceptor.kt* (OkHttp 4.12.0) [Broncode]. GitHub. Geraadpleegd op 1 december 2026, van https://github.com/square/okhttp/blob/parent-4.12.0/okhttp-logging-interceptor/src/main/kotlin/okhttp3/logging/HttpLoggingInterceptor.kt
- Toetsdocument proftaak AI-powered software development, periode 2.
