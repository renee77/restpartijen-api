# Bevindingen back-up en terugzetten (#196)

**Uitgevoerd:** 19 december 2026  
**App:** `nl.restpartijen.app`, debug-build  
**Emulator:** AVD `Pixel_6`, `emulator-5554`, API 37 / Android 17  
**Apparaten:** één emulator; geen fysiek toestel. `emulator -list-avds` gaf alleen `Pixel_6`.

## Resultaat

De app is gebouwd en gestart op `main` (commit `5a309ec`, waarin PR #221 voor US-14 is gemerged). De appcode en back-upregels zijn niet gewijzigd.

Op API 37 zijn twee Auto Backup-herstelrondes met de lokale Android-transport uitgevoerd: één met een biometrische sessie en één met de gewone versleutelde sessie. Daarnaast is de officiële single-device D2D-testmodus voor Android 12+ gebruikt met de gewone sessie.

In alle drie herstelrondes kwam `files/backup_canary.txt` terug. De vóór de back-up aanwezige sessiebestanden kwamen niet terug:

| Test | Aanwezig vóór back-up | Na restore, vóór eerste appstart |
|---|---|---|
| Lokale Auto Backup, biometriesessie | `backup_canary.txt`, `session_biometric.json`, `session_keyset_prefs.xml`; geen `session.bin` | `backup_canary.txt`; geen `session_biometric.json` of `session_keyset_prefs.xml` |
| Lokale Auto Backup, gewone sessie | `backup_canary.txt`, `session.bin`, `session_keyset_prefs.xml`; geen biometriebestand | `backup_canary.txt`; geen `session.bin` of `session_keyset_prefs.xml` |
| D2D-testmodus, gewone sessie | `backup_canary.txt`, `session.bin`, `session_keyset_prefs.xml`; geen biometriebestand | `backup_canary.txt`; geen `session.bin` of `session_keyset_prefs.xml` |

Na elke restore startte de app zonder waargenomen crash, toonde zij het inlogscherm en lukte opnieuw inloggen. In het biometriescenario is ook de vingerafdrukprompt na herinstallatie afgehandeld.

## Herhalen

In deze PowerShell-sessie stond `adb` niet op `PATH`. De opdrachten zijn uitgevoerd met het standaardpad van de Android SDK en een tijdelijk APK-bestand in de tijdelijke map van de gebruiker. Beide paden zijn afgeleid van omgevingsvariabelen, zodat ze op elke Windows-machine werken. Staat de SDK elders, pas dan `$adb` aan.

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$apk = "$env:TEMP\restpartijen-196-api37-debug.apk"
```

De app is gebouwd en gestart met:

```powershell
.\kotlin.bat build
.\kotlin.bat run -m android -p android -d emulator-5554 -v debug
```

Uitkomst: `Build successful`; daarna startte `nl.restpartijen.app/.MainActivity`.

Voor de lokale Auto Backup-test zijn deze opdrachten gebruikt:

```powershell
& $adb -s emulator-5554 shell bmgr transport com.android.localtransport/.LocalTransport
& $adb -s emulator-5554 shell bmgr enable true
& $adb -s emulator-5554 shell settings put secure backup_local_transport_parameters is_encrypted=true
& $adb -s emulator-5554 shell run-as nl.restpartijen.app touch files/backup_canary.txt
& $adb -s emulator-5554 shell bmgr backupnow nl.restpartijen.app
& $adb -s emulator-5554 shell pm path nl.restpartijen.app
& $adb -s emulator-5554 pull '/data/app/~~z-ttwUnOmlU5_nvD5SDYOA==/nl.restpartijen.app-nzDcBGg3vtTRibvrJgzDwA==/base.apk' $apk
& $adb -s emulator-5554 uninstall nl.restpartijen.app
& $adb -s emulator-5554 install $apk
& $adb -s emulator-5554 shell run-as nl.restpartijen.app ls files shared_prefs
& $adb -s emulator-5554 shell am start -n nl.restpartijen.app/.MainActivity
```

`pm path` gaf in deze run `package:/data/app/~~z-ttwUnOmlU5_nvD5SDYOA==/nl.restpartijen.app-nzDcBGg3vtTRibvrJgzDwA==/base.apk`. Android genereert dit pad opnieuw bij herinstallatie; bij herhalen moet de actuele uitvoer van `pm path` worden gebruikt.

De succesvolle back-upuitvoer bevatte:

```text
Package nl.restpartijen.app with result: Success
Backup finished with result: Success
```

De eerste poging, nadat de app met `am force-stop` was gestopt, gaf `Package nl.restpartijen.app with result: Backup is not allowed`. Die poging is niet als geslaagd geteld. Na het opnieuw openen van de app en deze via Home naar de achtergrond te zetten, slaagde dezelfde back-upopdracht. De APK-installatie gaf `Success`; de teruggekomen canary bevestigde dat restore daadwerkelijk plaatsvond.

Voor de gewone-sessietest zijn de vingerafdrukken uit de emulator verwijderd en is de appdata gereset. Na opnieuw inloggen zonder biometrie is met `run-as ... ls files shared_prefs` bevestigd dat `session.bin` en `session_keyset_prefs.xml` aanwezig waren. De lokale back-up en restore zijn daarna met dezelfde opdrachten uitgevoerd.

Voor de D2D-testmodus zijn deze aanvullende instellingen en transportopdrachten gebruikt:

```powershell
& $adb -s emulator-5554 shell settings put secure backup_enable_d2d_test_mode 1
& $adb -s emulator-5554 shell bmgr transport com.google.android.gms/.backup.migrate.service.D2dTransport
& $adb -s emulator-5554 shell bmgr init com.google.android.gms/.backup.migrate.service.D2dTransport
& $adb -s emulator-5554 shell bmgr list transports
& $adb -s emulator-5554 shell bmgr backupnow nl.restpartijen.app
& $adb -s emulator-5554 uninstall nl.restpartijen.app
& $adb -s emulator-5554 shell bmgr transport com.google.android.gms/.backup.BackupTransportService
& $adb -s emulator-5554 install $apk
& $adb -s emulator-5554 shell run-as nl.restpartijen.app ls files shared_prefs
& $adb -s emulator-5554 shell settings put secure backup_enable_d2d_test_mode 0
& $adb -s emulator-5554 shell bmgr transport com.google.android.gms/.backup.BackupTransportService
```

De D2D-back-up gaf `Package nl.restpartijen.app with result: Success`. Na de test stond `backup_enable_d2d_test_mode` op `0` en was `com.google.android.gms/.backup.BackupTransportService` weer de actieve transport. Het tijdelijke APK-bestand is verwijderd.

## Niet getest en beperkingen

- De lokale transport simuleert Auto Backup, maar dit was geen echte Google-cloudback-up via een account.
- D2D is met Androids officiële testmodus op één emulator gesimuleerd; een echte overdracht tussen twee toestellen is niet uitgevoerd.
- Er was geen emulator met API 30 of lager. `backup_rules.xml` (Android 11 en lager) is daarom niet getest; de resultaten betreffen API 37 en `data_extraction_rules.xml`.
- `.bak`- en `.new`-bestanden zijn niet aangemaakt. Hun uitsluiting is dus niet afzonderlijk empirisch aangetoond.
- In de D2D-test was geen biometriebestand aanwezig vóór de back-up. De D2D-uitsluiting van dat bestand is niet afzonderlijk getest.
- `session.bin` was niet aanwezig vóór de biometriesessie-back-up. De uitsluiting daarvan is empirisch gecontroleerd in de gewone-sessie- en D2D-tests.

## Voorgestelde FTD-tekst

Vervang de laatste zin van de back-upregel in §16.3 door:

> Getest op 19 december 2026 op een Pixel 6-emulator (API 37): bij lokale Auto Backup kwamen in het biometriescenario `backup_canary.txt` wel en de aanwezige `session_biometric.json` en `session_keyset_prefs.xml` niet terug; in het gewone-sessiescenario kwamen `backup_canary.txt` wel en de aanwezige `session.bin` en `session_keyset_prefs.xml` niet terug. Bij de D2D-testmodus op dezelfde emulator kwamen `backup_canary.txt` wel en de aanwezige `session.bin` en `session_keyset_prefs.xml` niet terug. De app startte na restore uitgelogd en opnieuw inloggen lukte. Dit was geen echte Google-cloudback-up of overdracht tussen twee toestellen; API 30 en lager en de `.bak`- en `.new`-varianten zijn niet getest.

Verplaats O-23 in §19.2 naar **Afgehandeld** en vermeld de uitkomst en beperkingen hierboven. Laat de FTD-wijziging de revisiehistorie en Documentbeheer volgen (A-02).
 
