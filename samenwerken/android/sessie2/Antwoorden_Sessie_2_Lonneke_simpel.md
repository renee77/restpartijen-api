## 1. Wat staat er in de sessie, en waar staat zij op de telefoon?

**In het kort:** de sessie is een klein pakketje met je inloggegevens (zonder wachtwoord). Het staat versleuteld in een
bestand dat alleen onze app kan lezen.

**Wat zit erin?** Een `Session` heeft drie velden:

- het **token** (de JWT van `POST /auth/login`, 24 uur geldig);
- de **rol** (`SUPPLIER`, `COLLECTOR` of `ADMIN`);
- het **`supplierId`** (alleen ingevuld bij een aanbieder, anders `null`).

Het wachtwoord staat er niet in en wordt nergens bewaard (FTD §16.1). `Session.toString()` laat het token zien als
`***`, zodat het niet in een log of op een scherm komt.

**Waar staat het?** In de privémap van de app, die andere apps niet kunnen lezen. Het zijn twee bestanden:

- `session.bin`: de sessie als JSON, versleuteld.
- `session_keyset_prefs.xml`: de sleutel waarmee `session.bin` is versleuteld. Ook die sleutel is weer versleuteld, met
  de hoofdsleutel uit de Android Keystore.

Kan de Keystore niet gebruikt worden? Dan gaat het token niet naar schijf. De sessie staat dan alleen in het geheugen
(zie vraag 3).

**In de code:** `Session.kt`, `SessionData.kt`, `AndroidSessionStorage.kt` (daar staan de bestandsnamen als constanten
bovenaan).

---

## 2. Wie versleutelt wat? Keystore, Tink en `AeadSerializer`

**In het kort:** de Keystore bewaart de hoofdsleutel, Tink beheert de echte sleutel, en de `AeadSerializer` versleutelt
het bestand daarmee.

Er zijn twee sleutels en drie onderdelen (FTD §16.3):

- **Android Keystore:** bewaart de **hoofdsleutel** in beveiligde hardware. Die sleutel verlaat de telefoon nooit. De
  Keystore versleutelt zelf niets van de sessie, hij beschermt alleen de sleutel die dat wel doet.
- **Tink** (`AndroidKeysetManager`): maakt de echte sleutel (AES-256-GCM) en bewaart die versleuteld met de
  hoofdsleutel. Tink geeft een `Aead`, een onderdeel dat kan versleutelen en ontsleutelen.
- **`AeadSerializer`:** zit om onze eigen serializer heen.
    - Schrijven: `SessionDataSerializer` maakt JSON van de sessie, en de `AeadSerializer` versleutelt dat voordat het in
      het bestand komt.
    - Lezen: eerst ontsleutelen, dan geeft hij het door aan onze serializer.

**In de code:** `AndroidSessionStorage.kt` (`openKeyset` en `createDataStore`) en `SessionDataSerializer.kt`.

---

## 3. Wat als het sessiebestand niet te ontsleutelen is, of de Keystore niet gebruikt wordt?

**In het kort:** meestal word je gewoon uitgelogd en crasht de app niet. Eén geval herstelt niet vanzelf.

**Geval 1: bestand niet te ontsleutelen.**

- De `AeadSerializer` geeft een `CorruptionException`.
- De `ReplaceFileCorruptionHandler` vangt die op en maakt er een lege sessie van.
- Gevolg: de gebruiker is uitgelogd, de app crasht niet (FTD §16.3).
- Lukt het terugschrijven van die lege sessie niet, dan gooit DataStore de fout alsnog. In onze JVM-tests op Windows
  gebeurt dat.

**Geval 2: hoofdsleutel weg, sleutelset er nog.**

- `AndroidKeysetManager.build()` faalt met een `GeneralSecurityException`.
- `openKeyset` vangt dat op en de app gebruikt `MemorySessionStore` (alleen geheugen).
- Herstel (sleutelset en bestand verwijderen en opnieuw beginnen) is **niet gebouwd**.
- Dit is het gevaarlijkste geval, want het herstelt niet vanzelf (zie ook vraag 7).

**Geval 3: Tink zegt dat de Keystore niet wordt gebruikt.**

- `isUsingKeystore()` geeft `false`.
- Het token gaat niet naar schijf. De gebruiker gaat door als bezoeker en kan inloggen met een wachtwoord. De sessie
  leeft tot de app sluit (jouw besluit van 14 november).
- `chooseSessionStore` kiest `MemorySessionStore`.
- Risico: de sleutelset zelf kan dan onversleuteld op het toestel staan (§16.3).

**Op de emulator:** in de lokale testapp stond bij het opstarten nog een sessie van een eerdere proef (`SUPPLIER`,
`supplierId=7`). Een tik op een knop overschreef die.

**In de code:** `ChooseSessionStore.kt`, `MemorySessionStore.kt`, `AndroidSessionStorage.kt`. Tests:
`ChooseSessionStoreTest`, `SessionDataSerializerTest`.

---

## 4. Waarom is `session` een `Flow`, en wat betekent `null`?

**In het kort:** `null` betekent "niemand is ingelogd". Een `Flow` laat de app vanzelf weten als dat verandert.

- **`null`:** niemand is ingelogd (KDoc van `SessionStore`).
- **`Flow`:** de sessie verandert terwijl de app draait (na inloggen, uitloggen of een `401`). Een `Flow` stuurt dan
  automatisch een nieuwe waarde. Wie meekijkt hoeft dus niet steeds te vragen of er iets veranderd is. Zo kan de app bij
  `null` naar het inlogscherm gaan (A-27). Bij de echte store komt de `Flow` van `DataStore.data`.

**Op de emulator:** een tekstregel in de testapp las `session` mee. Na een tik op "Continue as collector" veranderde de
regel vanzelf naar `Session(token=***, role=COLLECTOR, supplierId=null)`. Dat is de `Flow` die na `save` opnieuw een
waarde stuurt.

**In de code:** `SessionStore.kt` en `DataStoreSessionStore.kt`.

---

## 5. Hoe werkt `SessionAuthorization`?

**In het kort:** een plugin die het token meestuurt met verzoeken naar onze eigen server, en de sessie wist als de
server `401` zegt over precies dat token.

**`onRequest`** (loopt voordat het verzoek weggaat): leest de sessie en zet `Authorization: Bearer <token>` erbij. Hij
doet niets als:

- het verzoek al een `Authorization`-header heeft;
- het naar een andere host gaat dan `allowedHost`;
- het een ander protocol gebruikt dan `allowedProtocol`;
- er geen sessie is.

**`on(Send)`** (kijkt naar het antwoord, vóórdat `expectSuccess` er een fout van maakt):

1. Hij onthoudt welke header er echt is meegegaan.
2. Hij verstuurt het verzoek.
3. Is het antwoord `401` en ging er een header mee? Dan leest hij de sessie opnieuw.
4. Is het token in die header gelijk aan het token van de **huidige** sessie? Dan roept hij `store.clear()` aan.
5. Het antwoord geeft hij altijd ongewijzigd door.

**Waarom alleen de eigen host?** Het token mag niet naar andere partijen. Een `401` van een andere host kreeg nooit een
header mee, dus zo'n partij kan onze sessie ook niet wissen.

**Waarom ook het protocol (review #117)?** Alleen de host controleren liet een gat: een verzoek naar
`http://<dezelfde host>` kreeg ook het token, en dat gaat dan onversleuteld over het netwerk. De oplossing:

- Een tweede, optionele instelling `allowedProtocol`. Is die `null`, dan mag elk protocol (zo blijven bestaande tests
  werken).
- `createHttpClient` haalt de waarde uit `ApiConfig.BASE_URL` (nu `http`). Wordt dat `https` (W-A1), dan volgt de check
  vanzelf.

**Waarom wist een `401` alleen bij het huidige token?** Eén vergelijking (`sentAuthorization == bearer(current.token)`)
dekt drie gevallen:

1. De loginaanroep heeft geen header, dus een `401` door een fout wachtwoord wist niets (§5.6).
2. Een verzoek naar een andere host kreeg nooit een header.
3. Een oud verzoek dat pas na opnieuw inloggen een `401` krijgt, wist het nieuwe token niet.

**In de code:** `SessionAuthorization.kt` (plugin en `SessionAuthorizationConfig`) en `CreateHttpClient.kt`.
Tests: `SessionAuthorizationTest`, `SessionAuthorizationUnauthorizedTest`, `HttpClientTest`. Voor de protocol-check
komen er drie tests bij in `SessionAuthorizationTest` (geen token over een ander protocol, wel over het toegestane,
alles werkt zonder instelling) en één in `HttpClientTest`.

---

## 6. Wat gebeurt er bij een `401`?

**In het kort:** de server zegt "niet ingelogd", de plugin wist de sessie, en de app stuurt de gebruiker naar het
inlogscherm.

**Volgorde:**

1. De app stuurt een verzoek. `onRequest` zet het token erbij.
2. De server antwoordt `401` (token verlopen of ongeldig).
3. `on(Send)` ziet dat het verzoek het huidige token droeg en roept `store.clear()` aan. `session` wordt `null`.
4. De plugin geeft het antwoord ongewijzigd door. Staat `expectSuccess` aan, dan gooit Ktor daarna een fout.
5. De repository maakt er een `ApiError.Http(401)` van (A-22).
6. De ViewModel meldt "inloggen nodig", en de navigatie opent `LoginRoute` (K-A3, A-27).
7. Na een geslaagde login verdwijnt `LoginRoute`. De gebruiker is terug waar hij was en dat scherm probeert de actie
   opnieuw (FTD §5.4).

**Wie doet wat:**

- **Lonneke:** de plugin (stap 1 t/m 4) en de store.
- **Eva:** de `HttpClient` en het installeren van de plugin (GB-1). De repositories zetten de `401` om.
- **Stefan:** reageren op `null` met `loginRequired` en de inlogroute (A-27, S5).

**Waarom wist een `401` bij het inloggen niets?** De loginaanroep heeft geen `Authorization`-header (er is nog geen
token). `on(Send)` wist alleen als er een header is meegegaan. Een `401` door een fout wachtwoord laat de sessie dus met
rust (FTD §16.1).

**In de code:** `SessionAuthorization.kt` en `LoginRoute.kt` (in `core/navigation`).

---

## 7. Waarom blijft de sessie buiten de back-up?

**In het kort:** de hoofdsleutel gaat niet mee in een back-up. Zou het bestand wel meegaan, dan is het op een nieuw
toestel niet meer te openen.

Daarom sluiten we twee dingen uit van back-ups: het sessiebestand en de sleutelset. Dat staat in
`data_extraction_rules.xml` en `backup_rules.xml` (FTD §16.3).

**Waarom twee bestanden met regels?** Android heeft twee systemen:

- `backup_rules.xml` (via `android:fullBackupContent`): Android 11 en lager.
- `data_extraction_rules.xml` (via `android:dataExtractionRules`): Android 12 en hoger, met aparte regels voor
  `cloud-backup` (Google Drive) en `device-transfer` (toestel naar toestel).

De app heeft `minSdk` 24 en `targetSdk` 37, dus we hebben beide nodig. Elke regel noemt een **domein** en een **pad**:

- `file` + `session.bin` (sessiebestand)
- `sharedpref` + `session_keyset_prefs.xml` (sleutelset)

**Waarom beide bestanden uitsluiten?** Dit verwachten we van de code bij een teruggezet bestand (uit de code gelezen,
niet getest):

| Wat komt er terug op het nieuwe toestel?    | Wat gebeurt er?                                                                                                                                                                      |
|---------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Alleen het sessiebestand                    | Er komt een nieuwe sleutelset. Het oude bestand past niet, dus de `ReplaceFileCorruptionHandler` maakt er een lege sessie van. De gebruiker is stil uitgelogd. Dat herstelt vanzelf. |
| De sleutelset (met of zonder sessiebestand) | De hoofdsleutel om de set te openen ontbreekt. De app valt terug op `MemorySessionStore` en bewaart de sessie nooit meer. Dat herstelt **niet** vanzelf.                             |
| Geen van beide                              | Er is niets om te mislukken. Dit is het doel.                                                                                                                                        |

**In de code:** `../../../android/res/xml/backup_rules.xml`, `android/res/xml/data_extraction_rules.xml`,
`android/src/AndroidManifest.xml`.

**Bron:** Android-documentatie "Back up user data with Auto Backup".

---

## 8. Wat is een zelfondertekend certificaat? Waarom vertrouwt alleen de debug-build het?

**In het kort:** een certificaat dat we zelf hebben gemaakt, en dat Android niet vanzelf vertrouwt. Alleen de
debug-build mag het vertrouwen.

**Zelfondertekend certificaat:** ondertekend door onszelf, niet door een instantie die Android al vertrouwt. Je maakt
het met `keytool`. Het is bedoeld voor `localhost` en `10.0.2.2` (FTD §12.1), en `127.0.0.1` staat er ook in. De app
moet het dus expliciet als vertrouwd opnemen.

**Wat staat in welk bestand?**

- **Keystore** (`restpartijen.p12`): de **privésleutel** en het certificaat. De sleutel is geheim en staat alleen op de
  persoonlijke accounts van het team.
- **Certificaat** (`restpartijen.crt`): de openbare helft, ongeveer "deze sleutel hoort bij deze namen". Dit mag in de
  app.
- In het certificaat staan de namen en adressen waarvoor het geldt (*Subject Alternative Name*). De client controleert
  of het adres waarmee hij verbindt daarin staat. Daarom werkt `10.0.2.2` (het adres waarmee de emulator je laptop
  bereikt), maar een echte telefoon op een ander adres niet (O-14).

**Hoe maakt `keytool` het?**

1. Maakt een sleutelpaar (RSA 2048).
2. Stelt een certificaat op met de namen, de geldigheid en de openbare sleutel.
3. Ondertekent het met de eigen privésleutel (SHA-256).
4. Bewaart sleutel en certificaat samen in één bestand met een wachtwoord (minimaal 6 tekens).

Jouw certificaat is 365 dagen geldig.

**Waarom alleen de debug-build?** In `network_security_config.xml` staat het `.crt` onder `<debug-overrides>`. Android
gebruikt dat alleen als de app debuggable is. Een release-build vertrouwt het certificaat dus niet en bereikt de API
niet. Dat is een bewuste keuze van Eva (12 november, FTD §11.3 en §19.1).

**Algemene reden (niet uit het FTD):** een release-build mag geen certificaat vertrouwen waarvan de sleutel op laptops
van ontwikkelaars staat.

**In de code:** `../../../server/resources/application.yaml`, `android/res/xml/network_security_config.xml`,
`android/res/raw/restpartijen.crt` (nog te maken).

---

## 9. Waar staan de keystore en wachtwoorden van de server, en waarom niet in Git?

**In het kort:** in de omgeving van de server (net als `JWT_SECRET`), nooit in de repository.

**Welke instellingen?**

| Variabele                 | Wat                                                                                    |
|---------------------------|----------------------------------------------------------------------------------------|
| `HTTPS_PORT`              | De https-poort (8443). Zonder deze staat https uit en draait de server alleen op http. |
| `HTTPS_KEYSTORE_PATH`     | Het pad naar de keystore.                                                              |
| `HTTPS_KEYSTORE_PASSWORD` | Het wachtwoord van de keystore.                                                        |
| `HTTPS_KEY_PASSWORD`      | Het wachtwoord van de sleutel (bij `.p12` hetzelfde wachtwoord).                       |
| `HTTPS_KEY_ALIAS`         | De alias in de keystore. Optioneel, standaard `restpartijen`.                          |

Alleen de **namen** staan in `.env.example` (uitgecommentarieerd) en in de README onder "Https (optional)". De keystore
zelf staat niet in de repository (FTD §12.1).

**Waarom deze aanpak?** Ktor kan zelf een https-connector maken uit deze instellingen in `application.yaml` (met
`$?NAAM` voor een optionele waarde). Je hoefde dus geen eigen code te schrijven.

**Eén gedeelde keystore.** De app vertrouwt alleen het `.crt` van dit ene certificaat, dus Eva en Stefan moeten dezelfde
keystore gebruiken. De afspraken:

- bestand en wachtwoord gaan via twee verschillende kanalen;
- buiten git;
- naar een map buiten de projectmap.

Je hebt het bericht met instructies naar Eva en Stefan gestuurd.

**Waarom niet in Git?** Wat eenmaal in Git staat, blijft in de geschiedenis, ook als je het later verwijdert. Een
sleutel of wachtwoord in een commit is dus gelekt. De ingeleverde zip mag ook geen `.env` bevatten (FTD §16.5). Daarom:

- staat de keystore buiten de projectmap;
- negeert je `../../../.gitignore` keystore- en sleutelbestanden (`.jks`, `.p12`, `.pfx`, `.keystore`, `.key`, `.pem`),
  maar **niet** `.crt`, want dat gaat in de app;
- check je vóór elke commit `git status` en voeg je bestanden één voor één toe.

**Staat er toch een geheim in een commit?** Stop en meld het aan de groep. Los het niet alleen op: een nieuwe commit die
het weghaalt is niet genoeg. De keystore en wachtwoorden gelden als gelekt, en de geschiedenis herschrijven raakt ieders
branch.

---

## 10. Wat verandert er voor Eva en Stefan nu de API op https luistert?

**In het kort:** de app gaat via https praten, en daarvoor hebben ze de gedeelde keystore en de `HTTPS_`-variabelen
nodig.

**Wat het FTD zegt (§11.3 en §12.1):**

- De server heeft naast de http-connector ook een https-connector. De http-connector blijft voor de HTTP-client van
  IntelliJ en de demo-frontend.
- De app praat via https met de API.
- Na W-A1 staat http nergens meer aan in `network_security_config.xml` (dat bestand is van Eva, E2 en E3).
- Het certificaat is alleen in de debug-build als vertrouwd opgenomen.
- Een echte telefoon bereikt de laptop op een ander adres, waarvoor het certificaat niet geldt (O-14).
- Werkt het niet op de emulator, dan geldt de terugval uit §12.1 (R-A6).

**In de praktijk:**

- De server start nog gewoon op http, want zonder `HTTPS_PORT` staat https uit. Gaat de app over op https, dan hebben ze
  de gedeelde keystore en de vijf `HTTPS_`-variabelen nodig, anders bereikt de app de API niet.
- `ApiConfig.BASE_URL` wordt `https://10.0.2.2:8443/api/v1/`. Tests die hun URL uit `ApiConfig` opbouwen, blijven
  kloppen.
- Op een toestel met `targetSdk` 37 blokkeert Android het lokale netwerk (ook `10.0.2.2`) zonder toestemming. Je krijgt
  dan een timeout, geen certificaatfout (FTD §11.4). Eva's PR heeft daarvoor een toestemmingsscherm.
- Een release-build vertrouwt het certificaat niet. Dat is bewust.

---

## 11. Wat is nog niet gebouwd voor de vingerafdruk, en waarom een eigen sleutel naast Tink?

**In het kort:** voor de vingerafdruk is nog niets gebouwd. Het moet een eigen sleutel worden, omdat Tink het niet kan.

**Nog niet gebouwd of getest (US-14, FTD §16.3, O-7):**

- een eigen sleutel in de Android Keystore die bij elk gebruik een vingerafdruk vraagt
  (`setUserAuthenticationRequired(true)`, tijdvenster 0) en ongeldig wordt als er een vingerafdruk bijkomt;
- het gebruik van die sleutel via een `CryptoObject` in `BiometricPrompt`;
- een tweede token, beveiligd met de vingerafdruk, naast de gewone opslag;
- het wissen van dat tweede token bij een `401` (het wissen van de sessie moet dat ook doen).

**Waarom een eigen sleutel?** Tink maakt zijn sleutel en `Cipher` zelf, maar een `CryptoObject` heeft een `Cipher` nodig
die bij een sleutel in de Keystore hoort (FTD §16.3). De opslag zonder vingerafdruk blijft de basis, ook als US-14
vervalt (R-A5).

---

## 12. Hoe zet `formatPrice` centen om naar tekst, en waarom volgt de notatie de taal van het toestel?

**In het kort:** de functie rekent met hele getallen en schrijft het bedrag op zoals de taal van de gebruiker dat gewend
is.

**Hoe werkt `formatPrice(cents: Long, languageTag: String)`?**

- Het bedrag komt binnen in hele centen (A-25). We rekenen met hele getallen en niet met een `Double`, want 3,49 kan een
  `Double` niet precies opslaan.
- Euro's = `cents / 100`, met duizendtallen gescheiden. Centen = `cents % 100`, aangevuld tot twee cijfers (5 cent wordt
  `05`).
- Talen die met `en` beginnen (ook `en-US`) krijgen `€2.39`: geen spatie, punt als decimaalteken, komma voor
  duizendtallen.
- Alle andere talen krijgen `€ 2,39`: spatie na het teken, komma als decimaalteken, punt voor duizendtallen.
- De valuta is altijd de euro, ook in de Engelse interface (A-28).

**Waarom de taal van het toestel?** De prijs moet eruitzien zoals de gebruiker gewend is. Alle prijzen komen via één
plek, dus ze zien er overal hetzelfde uit (A-28). De taal komt als parameter binnen (het scherm geeft de taal van het
toestel mee), zodat de functie puur en makkelijk te testen blijft.

**In de code:** `../../../shared/src/nl/restpartijen/app/core/ui/PriceFormat.kt`. Tests: `PriceFormatTest`.
