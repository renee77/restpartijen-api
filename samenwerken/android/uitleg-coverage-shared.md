---
tags: [uitleg, GB-7, coverage, android]
branch: build/eva-gb7-coverage-shared
---

# Coverage van de app meten en lezen (GB-7)

Hoe je de testdekking van de modules `shared` en `core` meet, waar het rapport staat en hoe je het leest.

## 1. Waarom

De eis is 80% regeldekking voor ViewModels en repository's (NFR-A3 in het FTD van de app, §14). Dat geldt voor ieders eigen feature.

De server meet zijn dekking met de JaCoCo-plugin (`coverage.sh`). Die werkt niet voor `shared`: de Kotlin Toolchain draait Maven-plugins alleen voor JVM-modules, en `shared` is een `kmp/lib`. Daarom heeft `shared` een eigen script (FTD §9, GB-7).

## 2. Wat je nodig hebt

| Wat | Waarom | Controle |
|---|---|---|
| Een JDK op het `PATH` | Het script gebruikt `java` en `jar`. `jar` zit in een JDK, niet in een JRE | `java -version` en `jar --version` |
| Internet, de eerste keer | Het script haalt JaCoCo 0.8.15 op van Maven Central en controleert de SHA-1 | Daarna staat het in `build/coverage-tools/` |
| Windows: `curl.exe` en `certutil` | Ophalen en controleren van JaCoCo | Zitten standaard in Windows 10 en later |

## 3. Draaien

Vanuit de hoofdmap van de repository.

Linux en macOS:

```bash
./coverage-shared.sh
```

Windows:

```bat
coverage-shared.bat
```

Het script draait alle tests van `shared` en `core` (`./kotlin test -m shared -m core`) met de JaCoCo-agent erbij. `core` is de module die de server en de app delen (#154); zijn packages (`nl.restpartijen.core…`) staan in hetzelfde rapport. Daarna maakt het het rapport. Faalt een test, dan stopt het script. Het oude rapport blijft dan staan; kijk dus naar de uitvoer in je terminal.

Je server mag blijven draaien: het script doet geen `./kotlin clean`.

## 4. Waar het rapport staat

`build/coverage/shared/index.html`. Open het in je browser:

- Linux: `xdg-open build/coverage/shared/index.html`
- Windows: `start build\coverage\shared\index.html`
- IntelliJ: rechtsklik op `index.html`, dan *Open In* en *Browser*.

Elke geslaagde run maakt het rapport opnieuw. Metingen van eerdere runs tellen niet mee: het script wist ze eerst.

## 5. Hoe je het leest

### De kolommen

Het rapport opent met een tabel per package. Klik op een package voor de klassen, en op een klasse voor de methodes.

| Kolom | Wat het is |
|---|---|
| Missed Instructions, **Cov.** | Dekking van bytecode-instructies, in procenten |
| Missed Branches, Cov. | Dekking van keuzes (`if`, `when`), in procenten |
| Missed, Cxty | Complexiteit: aantal paden door de code, en hoeveel daarvan niet getest |
| **Missed, Lines** | Aantal regels zonder test, en het totaal aantal regels |
| Missed, Methods | Aantal methodes, en hoeveel daarvan niet geraakt |
| Missed, Classes | Aantal klassen, en hoeveel daarvan niet geraakt |

Elke kolom "Missed" hoort bij het getal rechts ervan.

**Let op: de eerste "Cov." is níet de regeldekking.** Dat is de dekking van instructies. Voor regels geeft het rapport geen percentage, alleen twee getallen. Je rekent het zelf uit:

> regeldekking = (Lines − Missed) ÷ Lines

Voorbeeld, package `core.network` (29 november): Lines 48, Missed 1. Dus 47 ÷ 48 = 98%. De instructiedekking van hetzelfde package is 86%.

### Wat telt voor de 80%

- **Kijk per klasse, niet naar de totaalregel.** NFR-A3 gaat over ViewModels en repository's. Het totaal telt ook schermen, het thema en `App.kt` mee. Die hebben geen unit tests, want UI-tests draaien nog niet met de toolchain (FTD §13, O-12).
- **Gegenereerde code telt niet mee.** De code die Compose maakt voor `strings.xml` en de lettertypes (`shared.generated.resources`) laat het script weg. Die heeft geen eigen tests en trok het totaal omlaag.

### Welke regels nog een test nodig hebben

Klik in een klasse op een methode, of kies op de pagina van een package rechtsboven *Source Files*. Je ziet dan je eigen code met kleuren (JaCoCo, z.j.):

| Kleur | Betekenis |
|---|---|
| Groen | De regel is uitgevoerd in een test |
| Geel | Deels: niet elke keuze in de regel is getest |
| Rood | Geen enkele test komt op deze regel |

Een ruit in de kantlijn betekent een keuze (`if`, `when`). Ga er met de muis op staan, dan zie je bijvoorbeeld "1 of 2 branches missed."

Een regel telt als gedekt zodra één instructie op die regel is uitgevoerd (JaCoCo, z.j.). Een gele regel telt dus als gedekt voor Lines. Wil je zeker zijn van een keuze, kijk dan ook naar Branches.

## 6. Als het misgaat

- **De `.bat` is nog niet op Windows getest.** Gaat er iets mis, noteer dan de foutmelding letterlijk en stuur die aan Eva.
- `'jar' is not recognized` of `jar: command not found`: je hebt alleen een JRE, of de JDK staat niet op het `PATH`.
- `Checksum mismatch`: het downloaden van JaCoCo ging fout. Draai het script nog een keer.
- Een test faalt: los eerst de test op. Het script maakt alleen een nieuw rapport als alle tests groen zijn.

## Bronnen

- JaCoCo. (z.j.). *Coverage counters*. Geraadpleegd op 29 november 2026, van https://www.jacoco.org/jacoco/trunk/doc/counters.html
- JaCoCo. (z.j.). *Command line interface*. Geraadpleegd op 29 november 2026, van https://www.jacoco.org/jacoco/trunk/doc/cli.html
