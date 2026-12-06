## 1. Wat staat er in de sessie, en waar staat zij op de telefoon?
**Wat.** Een `Session` bestaat uit drie velden: 
- Het token (de JWT van `POST /auth/login`, 24 uur geldig)
- De rol (`SUPPLIER`, `COLLECTOR` of `ADMIN`) 
- Het `supplierId` (alleen gevuld voor een aanbieder, anders `null`).

Het wachtwoord staat er niet in en wordt nergens bewaard (FTD §16.1). `Session.toString()` toont het token als `***`, zodat het niet in een log of op een scherm terechtkomt (gezien in de lokale testregel op de emulator).

**Waar.** Twee bestanden in de privémap van de app. Die map is voor andere apps niet leesbaar.
- Het sessiebestand `session.bin`, in de privé-bestanden van de app (`files/`). Het bevat de sessie als JSON, versleuteld.
- De sleutelset van Tink, in een shared-preferences-bestand. In de code heet het `session_keyset_prefs`, en Android bewaart het als `session_keyset_prefs.xml` (`shared_prefs/`). Dat bevat de sleutel waarmee `session.bin` is versleuteld, zelf weer versleuteld met de hoofdsleutel uit de Android Keystore.

Is de Keystore niet te gebruiken, dan staat het token niet op schijf: de sessie leeft dan alleen in het geheugen (zie vraag 3).

**Plek in de code.** `Session.kt` in `core/model`. `SessionData.kt` (de opslagvorm). `AndroidSessionStorage.kt` (de bestandsnamen staan bovenaan als constanten `SESSION_FILE_NAME` en `KEYSET_PREFS_NAME`).

**Gecontroleerd.** De twee namen kloppen met de back-upregels (zie vraag 7): `session.bin` en `session_keyset_prefs.xml`.

---

## 2. Wie versleutelt wat? De rol van de Keystore, van Tink en van de `AeadSerializer`
Er zijn twee sleutels en drie onderdelen (FTD §16.3):
- **De Android Keystore** bewaart een **hoofdsleutel** in beveiligde hardware. Die sleutel verlaat de telefoon niet. De Keystore versleutelt zelf geen sessie. Hij beschermt alleen de sleutel die dat wel doet.
- **Tink** (`AndroidKeysetManager`) maakt de echte sleutel, AES-256-GCM, en bewaart die als sleutelset versleuteld met de hoofdsleutel. Tink levert daaruit een `Aead`, het onderdeel dat kan versleutelen en ontsleutelen.
- **De `AeadSerializer`** (uit `datastore-tink`, zijnde Authenticated Encryption with Associated Data Serializer) omhult onze eigen serializer. Bij schrijven maakt onze `SessionDataSerializer` er JSON-bytes van, en de `AeadSerializer` versleutelt die met de `Aead` voordat ze in het bestand komen. Bij lezen ontsleutelt hij eerst, en geeft de bytes dan aan onze serializer.

Kort: de Keystore beschermt de hoofdsleutel, Tink beheert de echte sleutel, en de `AeadSerializer` past die toe op het bestand.

**Plek in de code.** `AndroidSessionStorage.kt` (`openKeyset` en `createDataStore`), `SessionDataSerializer.kt`.

**Bron.** FTD §16.3. De bron van `AndroidKeysetManager` (Tink 1.24.0) en van `AeadSerializer` (androidx datastore-tink).

---

## 3. Wat gebeurt er als het sessiebestand niet te ontsleutelen is? En als Tink meldt dat de Keystore niet wordt gebruikt?

**Bestand niet te ontsleutelen.** De `AeadSerializer` gooit dan een `CorruptionException`. De `ReplaceFileCorruptionHandler` in `createDataStore` vangt dat op en geeft een lege `SessionData` terug. Het resultaat is geen sessie: de gebruiker is uitgelogd en de app crasht niet (FTD §16.3). Slaagt het terugschrijven van die lege waarde niet, dan gooit DataStore de oorspronkelijke `CorruptionException` opnieuw (bron: `DataStoreImpl`). In onze JVM-tests op Windows gebeurt dat.

**Hoofdsleutel in de Keystore weg, sleutelset er nog.** Dan faalt `AndroidKeysetManager.build()` met een `GeneralSecurityException`. `openKeyset` vangt dat, en de app valt terug op `MemorySessionStore`. Herstel (sleutelset en bestand verwijderen en opnieuw beginnen) is niet gebouwd. Dit is het gevaarlijkste geval, omdat het niet vanzelf herstelt (zie ook vraag 7).

**Tink meldt dat de Keystore niet wordt gebruikt.** `isUsingKeystore()` geeft dan `false`. De app bewaart het token niet op schijf: de gebruiker gaat door als bezoeker, kan inloggen met het wachtwoord, en de sessie leeft in het geheugen tot de app sluit (jouw besluit, 14 november). De functie `chooseSessionStore` kiest dan `MemorySessionStore` en bouwt de versleutelde store niet. De sleutelset zelf kan dan wel onversleuteld op het toestel staan. Dat is het risico uit §16.3.

**Plek in de code.** `ChooseSessionStore.kt`, `MemorySessionStore.kt`, `AndroidSessionStorage.kt`. Tests: `ChooseSessionStoreTest`, `SessionDataSerializerTest`.

**Wat er op de emulator te zien was.** In de lokale testapp stond bij het opstarten een sessie uit een eerdere proef in de store (`SUPPLIER`, `supplierId=7`). Een nieuwe tik op een knop overschreef die.

---

## 4. Waarom is `session` een `Flow`, en wat betekent `null`?

**`null`.** Niemand is ingelogd (KDoc van `SessionStore`).

**`Flow`.** De sessie verandert terwijl de app draait: na inloggen, na uitloggen en na een `401`. Een `Flow` zendt dan opnieuw uit, dus wie de sessie volgt, hoeft niet te vragen of er iets veranderd is. De interface zegt het zelf: "Emits again after login and logout." Zo kan de app reageren op `null` met de inlogroute (A-27). Bij de echte store komt de `Flow` van `DataStore.data`, die opnieuw uitzendt na elke wijziging.

**Wat te zien was.** In mijn lokale testapp las een tekstregel `session` mee met `collectAsStateWithLifecycle`. Na een tik op "Continue as collector" veranderde die regel van de oude sessie naar `Session(token=***, role=COLLECTOR, supplierId=null)`, zonder dat iets de regel zelf bijwerkte. Dat is de `Flow` die na `save` opnieuw uitzendt.

**Plek in de code.** `SessionStore.kt` in `core/session`. `DataStoreSessionStore.kt` (de omzetting van `data` naar `Session?`).

---

## 5. Hoe werkt `SessionAuthorization`? Wat doen `onRequest` en `on(Send)`? Waarom alleen de eigen host, en waarom wist een `401` alleen bij het huidige token?

**`onRequest` (L4).** Loopt vóór het verzoek de deur uitgaat. Hij leest de sessie uit de store en zet `Authorization: Bearer <token>`. Hij doet niets als het verzoek al een `Authorization`-header heeft, als het naar een andere host gaat dan `allowedHost`, als het over een ander protocol gaat dan `allowedProtocol` (zie hieronder), of als er geen sessie is.

**`on(Send)` (L5).** Omhult het versturen en ziet het antwoord vóórdat `expectSuccess` een 4xx in een uitzondering kan veranderen. Hij onthoudt welke header er echt is meegegaan, verstuurt het verzoek, en kijkt of het antwoord `401` is. Zo ja en er ging een header mee, dan leest hij de sessie opnieuw. Is het token in die header gelijk aan het token van de **huidige** sessie, dan roept hij `store.clear()` aan. Het antwoord geeft hij altijd ongewijzigd door.

**Waarom alleen de eigen host.** Het token mag niet naar een andere partij. Door de header alleen aan de eigen host te geven, kan een derde partij ook onze sessie niet beëindigen: een `401` van een andere host heeft nooit een header meegekregen, dus de vergelijking in `on(Send)` slaat niet aan.

**Waarom ook het protocol (de host-check uit review #117).** Alleen de host vergelijken laat een gat: een aanroep naar `http://<dezelfde host>` kreeg ook het token, en dat gaat dan onversleuteld over het netwerk. Het besluit:
- Je voegt een tweede, optionele instelling toe: `allowedProtocol`. Is hij `null`, dan krijgt elk protocol het token (net als bij `allowedHost`). Zo blijven de bestaande tests werken.
- `createHttpClient` leest de waarde uit het protocol van `ApiConfig.BASE_URL`. Dat is nu `http`. Zodra de basis-URL `https` wordt (W-A1), volgt de check vanzelf, zonder dat iemand hem nog hoeft aan te passen. Zo kunnen de twee niet uit elkaar lopen.
- Je koos ervoor dit in dezelfde PR te doen als L6, als eigen commit met eigen tests.
- De poort vergelijken we niet. Dat stond niet in de review. Noteer het als mogelijk vervolg.
- Het FTD (A-30) zegt nu "alleen naar de eigen host". Dat wordt "eigen host en protocol". Meld het aan Eva voor de wekelijkse update (A-02).

**Waarom alleen bij het huidige token.** Eén vergelijking (`sentAuthorization == bearer(current.token)`) dekt drie gevallen:
1. De loginaanroep draagt geen header, dus een `401` door een verkeerd wachtwoord wist niets (§5.6).
2. Een verzoek naar een andere host kreeg nooit een header.
3. Een oud verzoek dat pas na opnieuw inloggen een `401` krijgt, wist het nieuwe token niet.

**Plek in de code.** `../../../shared/src/nl/restpartijen/app/core/network/SessionAuthorization.kt` (de plugin en `SessionAuthorizationConfig`) en `CreateHttpClient.kt` (waar de instellingen worden gezet). Tests: `SessionAuthorizationTest`, `SessionAuthorizationUnauthorizedTest` en `HttpClientTest`. Voor de host-check komen daar drie tests bij in `SessionAuthorizationTest` (geen token over een ander protocol, wel over het toegestane, en alles blijft werken zonder instelling) en één in `HttpClientTest` (de echte client stuurt geen token over het andere protocol dan `ApiConfig.BASE_URL`).

---

## 6. Wat gebeurt er bij een `401`, in welke volgorde, en wie doet welk deel? Waarom wist een `401` bij het inloggen niets?

**Volgorde**
1. De app stuurt een verzoek. `onRequest` zet de header met het token van de sessie.
2. De server antwoordt `401` (het token is verlopen of ongeldig).
3. `on(Send)` ziet het antwoord. Het verzoek droeg het token van de huidige sessie, dus roept hij `store.clear()` aan. `session` zendt nu `null` uit.
4. De plugin geeft het antwoord ongewijzigd door. Staat `expectSuccess` aan, dan gooit Ktor daarna de uitzondering.
5. De repository maakt van de `401` een `ApiError.Http(401)` (A-22).
6. De ViewModel meldt "inloggen nodig", en de navigatie opent `LoginRoute` (K-A3, A-27).
7. Na een geslaagde login haalt de navigatie `LoginRoute` weg. De gebruiker is terug waar hij was, en dat scherm probeert zijn actie opnieuw (KDoc bij `LoginRoute`, FTD §5.4).

**Wie doet wat**
- **Lonneke:** de plugin (stap 1 tot en met 4) en de store.
- **Eva:** de `HttpClient` en het installeren van de plugin (GB-1). Voor het wissen hoeft zij niets te doen, dat gebeurt in de plugin. De repositories zetten de `401` om.
- **Stefan:** de reactie op `null` met `loginRequired` en de inlogroute (A-27, S5).

**Waarom wist een `401` bij het inloggen niets.** De loginaanroep heeft geen `Authorization`-header, want er is nog geen token. `on(Send)` wist alleen als er een header is meegegaan. Een `401` door een verkeerd wachtwoord laat de sessie dus met rust (FTD §16.1).

**Het tijdelijke inlogscherm (PR #128).** Het slaat een nep-token (`test-token`) op met een rol. Naar de echte API geeft dat een `401`, en dan wist je plugin de sessie (#117). In S5 gaat de actie via `FakeReservationRepository`, die het token niet gebruikt, en dus niet faalt.

**Plek in de code.** `SessionAuthorization.kt`, `LoginRoute.kt` in `core/navigation`.

**Nog in te vullen:**
- Welke repository en ViewModel dit in de app nu al doen.
- Je Logcat-controle uit fase 3 staat in je overzicht als klaar (de header staat als `***`). Noteer wat je precies zag.
- Of je de `401` met het nep-token op de echte API zelf hebt geprobeerd (optionele stap E8). Dat staat niet vast.

---

## 7. Waarom blijft de sessie buiten de back-up?

De hoofdsleutel zit in de Android Keystore en gaat niet mee in een back-up. Zou het sessiebestand wel meegaan, dan staat het na terugzetten op een nieuw toestel zonder zijn sleutel, en is het niet te ontsleutelen. Daarom sluiten we beide bestanden uit: het sessiebestand en de sleutelset. Dat gebeurt in `data_extraction_rules.xml` en `backup_rules.xml` (FTD §16.3).

**Waarom twee bestanden.** Android kent twee systemen. `backup_rules.xml` (via `android:fullBackupContent`) geldt voor Android 11 en lager. `data_extraction_rules.xml` (via `android:dataExtractionRules`) geldt voor Android 12 en hoger, met aparte regels voor `cloud-backup` (Google Drive) en `device-transfer` (van toestel naar toestel). De app heeft `minSdk` 24 en `targetSdk` 37, dus beide zijn nodig. Elke regel noemt een **domein** en een **pad**: `file` + `session.bin` voor het sessiebestand en `sharedpref` + `session_keyset_prefs.xml` voor de sleutelset.

**Waarom allebei, en niet één.** Dit is wat de code naar verwachting doet bij een teruggezet bestand (uit de code gelezen, niet getest):

| Wat er terugkomt op het nieuwe toestel | Wat er gebeurt |
|---|---|
| Alleen het sessiebestand | Er komt een nieuwe sleutelset. Het oude bestand is met een andere sleutel versleuteld, dus de `ReplaceFileCorruptionHandler` maakt er een lege sessie van. De gebruiker is stil uitgelogd, en het herstelt vanzelf. |
| De sleutelset (met of zonder sessiebestand) | De set staat er, maar de hoofdsleutel om hem te openen ontbreekt. `openKeyset` geeft `null`, en de app valt terug op `MemorySessionStore`. De sessie wordt dan nooit meer bewaard. Dat herstelt niet vanzelf. |
| Geen van beide | Er is niets om te mislukken. Dit is het doel. |

**De controle (28 november).** Na `./kotlin clean` en een nieuwe build liet `aapt2 dump xmltree` zien:
- Het manifest heeft op het `application`-element zowel `android:fullBackupContent` als `android:dataExtractionRules`.
- `backup_rules` heeft twee `exclude`-regels: `file` + `session.bin` en `sharedpref` + `session_keyset_prefs.xml`.
- `data_extraction_rules` heeft die twee regels onder zowel `cloud-backup` als `device-transfer`, dus vier regels.

**Niet getest.** Een echte back-up met terugzetten op een ander toestel. Het FTD zegt dat zelf ook, en jij schreef het in je PR onder "Bekend en geaccepteerd".

**Plek in de code.** `../../../android/res/xml/backup_rules.xml`, `android/res/xml/data_extraction_rules.xml` en `android/src/AndroidManifest.xml`.

**Bron.** Android-documentatie "Back up user data with Auto Backup".

---

## 8. Wat is een zelfondertekend certificaat? Waarom vertrouwt alleen de debug-build het?

**Zelfondertekend certificaat.** Een certificaat dat door onszelf is ondertekend, en niet door een certificeringsinstantie die Android al vertrouwt. Je maakt het met `keytool`. Het is bedoeld voor `localhost` en `10.0.2.2` (FTD §12.1); in het certificaat staan ook `127.0.0.1`. Android vertrouwt het niet vanzelf, dus de app moet het expliciet als vertrouwd opnemen.

**Wat zit er in welk bestand.**
- De **keystore** (`restpartijen.p12`) bevat de **privésleutel** en het certificaat. De sleutel is geheim en staat alleen op de server.
- Het **certificaat** (`restpartijen.crt`) is de openbare helft: "deze sleutel hoort bij deze namen". Dat mag in de app.
- In het certificaat staan de namen en adressen waarvoor het geldt (de *Subject Alternative Name*). Een client controleert of het adres waarmee hij verbindt daarin staat. Daarom werkt `10.0.2.2` (het adres waarmee de emulator je laptop bereikt), maar werkt een echte telefoon op een ander adres niet (O-14).

**Hoe `keytool` het maakt.** Het maakt een sleutelpaar (RSA 2048), stelt een certificaat op met de namen, de geldigheid en de openbare sleutel, ondertekent dat met de eigen privésleutel (SHA-256), en bewaart sleutel en certificaat samen in één bestand dat met een wachtwoord is beschermd. Je maakte het met een geldigheid van 365 dagen. Een wachtwoord van minimaal 6 tekens is verplicht.

**Waarom alleen de debug-build.** In `network_security_config.xml` staat het certificaat als `.crt` onder `<debug-overrides>`. Android gebruikt dat deel alleen als de app debuggable is. Een release-build vertrouwt het certificaat dus niet, en bereikt de API niet. Dat is een bewuste keuze van Eva (12 november, FTD §11.3 en §19.1).

**Algemene reden (niet uit het FTD).** Een release-build mag geen certificaat vertrouwen waarvan de sleutel op laptops van ontwikkelaars staat.

**Plek in de code.** `../../../server/resources/application.yaml`, `android/res/xml/network_security_config.xml`, `android/res/raw/restpartijen.crt` (nog te maken).

---

## 9. Waar staan de keystore en de wachtwoorden van de server, en waarom niet in Git?

**Waar.** De instellingen komen uit de omgeving, net als `JWT_SECRET`:

| Variabele                 | Wat                                                                                              |
| ------------------------- | ------------------------------------------------------------------------------------------------ |
| `HTTPS_PORT`              | De https-poort (8443). Zonder deze variabele staat https uit en draait de server op alleen http. |
| `HTTPS_KEYSTORE_PATH`     | Het pad naar de keystore.                                                                        |
| `HTTPS_KEYSTORE_PASSWORD` | Het wachtwoord van de keystore.                                                                  |
| `HTTPS_KEY_PASSWORD`      | Het wachtwoord van de sleutel. Bij een `.p12`-bestand is dat hetzelfde wachtwoord.               |
| `HTTPS_KEY_ALIAS`         | De alias in de keystore. Optioneel, standaard `restpartijen`.                                    |

Alleen de **namen** staan in `.env.example` (uitgecommentarieerd) en in de README, in het kopje "Https (optional)". De keystore zelf staat niet in de repository (FTD §12.1).

**De keuze voor deze aanpak.** Ktor kan een https-connector zelf maken uit deze sleutels in `application.yaml`, met `$?NAAM` voor een optionele waarde. Het FTD vraagt een `sslConnector` met een keystore en instellingen uit de omgeving, en schrijft geen eigen code voor. Je hoefde daarom geen eigen functie te schrijven.

**Eén gedeelde keystore.** Omdat de app alleen het `.crt` van dit ene certificaat vertrouwt, moeten Eva en Stefan dezelfde keystore gebruiken. Je koos daarvoor. De afspraken: het bestand en het wachtwoord gaan via twee verschillende kanalen, buiten git, naar een map buiten de projectmap, en je hebt het bericht met de instructies naar Eva en Stefan gestuurd.

**Waarom niet in Git.** Wat eenmaal in Git staat, blijft in de geschiedenis, ook als je het later verwijdert. Een sleutel of wachtwoord in een commit is dus gelekt. De ingeleverde zip mag ook geen `.env` bevatten (FTD §16.5). Daarom:
- staat de keystore buiten de projectmap;
- zet je `../../../.gitignore` de typen keystore- en sleutelbestanden uit (`.jks`, `.p12`, `.pfx`, `.keystore`, `.key`, `.pem`), maar niet `.crt`, want dat gaat in de app;
- controleer je vóór elke commit `git status`, en voeg je bestanden per stuk toe.

Staat er toch een geheim in een commit, dan stop je en meld je het aan de groep. Je lost het niet alleen op: een nieuwe commit die het weghaalt is niet genoeg, de keystore en de wachtwoorden gelden als gelekt, en het herschrijven van de geschiedenis raakt ieders branch.

---

## 10. Wat verandert er voor Eva en Stefan nu de API op https luistert?

Wat het FTD zegt (§11.3 en §12.1):
- De server heeft naast de http-connector een https-connector. De http-connector blijft bestaan voor de HTTP-client van IntelliJ en de demo-frontend.
- De app praat via https met de API. Het adres wijzigt van http naar https.
- Na W-A1 staat http nergens meer aan in `network_security_config.xml`. Dat bestand is van Eva (E2 en E3).
- Het certificaat staat in de app als vertrouwd, alleen in de debug-build.
- Een echte telefoon bereikt de laptop op een ander adres, en daarvoor geldt het certificaat niet (O-14).
- Werkt het niet op de emulator, dan geldt de terugval uit §12.1 (R-A6).

**Wat het voor hen betekent in de praktijk.**
- De server start zonder aanpassing nog gewoon op http, want https staat uit zonder `HTTPS_PORT`. Zodra de app op https overgaat, hebben ze wel de gedeelde keystore en de vijf `HTTPS_`-variabelen nodig, anders bereikt hun app de API niet.
- Het adres en de poort van de app: `ApiConfig.BASE_URL` wordt `https://10.0.2.2:8443/api/v1/`. Tests die hun URL uit `ApiConfig` opbouwen, blijven kloppen.
- Op een toestel met `targetSdk` 37 blokkeert Android het lokale netwerk (ook `10.0.2.2`) zonder toestemming. Zonder die toestemming krijg je een timeout, geen certificaatfout (FTD §11.4). Eva's PR heeft daarvoor een toestemmingsscherm.
- Een release-build vertrouwt het certificaat niet. Dat is bewust.

---

## 11. Wat is nog niet gebouwd voor de vingerafdruk, en waarom wordt dat een eigen sleutel naast Tink?

**Nog niet gebouwd of getest (US-14, FTD §16.3 en O-7).** Alles:
- een eigen sleutel in de Android Keystore, die bij elk gebruik een vingerafdruk eist (`setUserAuthenticationRequired(true)`, tijdvenster 0) en ongeldig wordt als er een vingerafdruk bij komt;
- het gebruik van die sleutel via een `CryptoObject` in `BiometricPrompt`;
- het tweede, met de vingerafdruk beveiligde token naast de gewone opslag;
- het wissen daarvan bij een `401`: het wissen van de sessie moet dat tweede token ook verwijderen.

**Waarom een eigen sleutel.** Via Tink kan het niet: Tink maakt zijn sleutel en zijn `Cipher` zelf, en een `CryptoObject` heeft een `Cipher` nodig die bij de sleutel in de Keystore hoort (FTD §16.3, met de bron van Tink). De keuze is van Eva (12 november) en door jou bevestigd (14 november). De opslag zonder vingerafdruk blijft de basis, en blijft staan als US-14 vervalt (R-A5).

**Plek in de code.** Nog geen. Wel `BiometricPrompt.PromptInfo.Builder` als voorbeeld voor het Builder-pattern.

---

## 12. Hoe zet `formatPrice` centen om naar tekst, en waarom volgt de notatie de taal van het toestel?

**Hoe.** `formatPrice(cents: Long, languageTag: String)`:
- Het bedrag komt als hele centen binnen (A-25). De functie rekent met hele getallen en niet met een `Double`, want 3,49 kan een `Double` niet exact opslaan.
- De euro's zijn `cents / 100`, in groepen van drie cijfers gescheiden. De centen zijn `cents % 100`, opgevuld tot twee cijfers (5 cent wordt `05`).
- Een taal die met `en` begint (ook `en-US`) krijgt `€2.39`: het teken zonder spatie, een punt als decimaalteken en een komma voor duizendtallen. Alle andere talen krijgen `€ 2,39`: een spatie na het teken, een komma als decimaalteken en een punt voor duizendtallen.
- De valuta is altijd de euro, ook in de Engelse interface (A-28).

**Waarom de taal van het toestel.** De prijs moet er uitzien zoals de gebruiker hem gewend is. Elke prijs in de app komt via één plek, dus alle prijzen zien er hetzelfde uit (A-28). De taal komt als parameter binnen: de aanroeper (het scherm) geeft de taal van het toestel mee. Zo blijft de functie puur en makkelijk te testen.

**Plek in de code.** `../../../shared/src/nl/restpartijen/app/core/ui/PriceFormat.kt`. Tests: `PriceFormatTest`.
