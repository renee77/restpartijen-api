# Restpartijen

The restpartijenplatform (proftaak, AI-powered software development). The repository has four modules:

| Module | What | Period |
|---|---|---|
| `server` | Ktor Web API | 1 |
| `shared` | The app: screens, ViewModels, repositories and the package `core` (Kotlin Multiplatform, target Android) | 2 |
| `android` | The thin Android app that starts `shared` | 2 |
| `core` | The contract between the server and the app: the enums, every request and response model of the API, and the rules both sides may check, such as the barcode format (Kotlin Multiplatform, targets JVM and Android, #154) | 2 |

Design documents in `docs/`:

- Web API: `docs/FTD-restpartijen-webapi-v3_0.md`, with the architecture decisions in `docs/adr/`.
- App: `docs/FTD-restpartijen-android-app-v2_7.md`, with the background of its decisions in `docs/besluiten-ftd-app.md`.
- Tooling: known problems with the Kotlin Toolchain and IntelliJ, with workarounds, in `docs/tooling-issues/`.

## Requirements

- IntelliJ IDEA 2026.3 or newer with the Kotlin Toolchain plugin
- No JDK needed: the Kotlin Toolchain downloads it on the first run
- For the app: the Android SDK and an emulator (Device Manager in IntelliJ). An x86_64 image without Google Play, with 2048 MB RAM, keeps a 16 GB laptop responsive

## Run

The server:

    ./kotlin run -m server

On Windows: `kotlin.bat run -m server`. It needs the environment variables from [Configuration](#configuration).

The app: start an emulator and choose *Run 'android'* in IntelliJ. `./kotlin build` builds the app but does not install it.

The app reaches the server at `https://10.0.2.2:8443`, the emulator's address for your laptop (see Https below). On a real phone, change the host of `ApiConfig` in `shared/src@android/nl/restpartijen/app/core/CorePlatformModule.kt`, use a certificate that is valid for that address, and build again.

After a change in only `android/src/AndroidManifest.xml` or in `android/res/`, the build still uses the old files. Stop the server, run `./kotlin clean` and build again. `clean` wipes the whole project, including the server.

## Test

    ./kotlin test              # all modules
    ./kotlin test -m shared    # only the app

Coverage (NFR-03): runs the tests and writes the JaCoCo report to `build/maven-target/reports/jacoco/index.html`.

    ./coverage.sh        # Windows: coverage.bat

Coverage of the app (NFR-A3): runs the tests of `shared` and `core` and writes one JaCoCo report to `build/coverage/shared/index.html`, with the packages of both modules. It needs a JDK on the `PATH` (`java` and `jar`). Generated resource code (`shared.generated.resources`) is left out of the report. How to read it: `samenwerken/android/uitleg-coverage-shared.md`.

    ./coverage-shared.sh        # Windows: coverage-shared.bat

Tests live in `<module>/test`, not in `<module>/src`.

## Demo accounts

On an empty database the app seeds six accounts, three suppliers and 21 products (`server/src/seed/SeedData.kt`).
All accounts share one password, for the demo only: `Demo-Restpartij-2026`.

| Email | Role |
|---|---|
| `admin@mail.com` | ADMIN |
| `supermarkt@mail.com` | SUPPLIER |
| `bakker@mail.com` | SUPPLIER |
| `groothandel@mail.com` | SUPPLIER |
| `afhaler-a@mail.com` | COLLECTOR |
| `afhaler-b@mail.com` | COLLECTOR |

The dates are relative to the moment of starting. Overdue products and reservations are processed by the
first maintenance run, five minutes after the start.

## Working agreements

- `main` always works. Nobody commits directly to `main`.
- Every change goes through a pull request with at least one review.
- Changes in the module `core`, in `shared/src/nl/restpartijen/app/core/` and in the shared files `App.kt`, `AppModule.kt`, `AppNavigation.kt`, `strings.xml`, `libs.versions.toml` and the `module.yaml` files need a review from both other team members: everyone builds on them.

## Configuration

The application reads three environment variables. If a required one is missing, the application stops at startup and the error message names it (FTD §16.4, decision B-52, issue #5). Setting `JWT_SECRET` is not a "manual step" in the sense of GI-2.

| Variable | Required | Values | Default |
|---|---|---|---|
| `JWT_SECRET` | yes | any string of at least 32 bytes | none: the application stops |
| `OFF_CONTACT_EMAIL` | yes | one e-mail address, sent to Open Food Facts in the User-Agent (US-02) | none: the application stops |
| `DB_MODE` | no | `memory` or `file` | `memory` |

There are two ways to set them:

- **In the terminal** (below). The variables last only as long as that terminal window, and only apps started from that window see them.
- **In the IntelliJ run configuration**, under *Environment variables*. They are kept between runs.

`.env.example` lists the variables. You can copy it to `.env` (ignored by git) to keep your values in one place, but **the application does not read `.env` by itself**: load it into the terminal first, as shown below. If a value in `.env` is empty, the variable counts as not set and the application stops.

Write each value in `.env` without quotes: `JWT_SECRET=abc...`. Bash reads `.env` as a script, so save it with Unix line endings (LF).

To fill in `OFF_CONTACT_EMAIL` in `.env`, enter a real e-mail address after the `=`: `OFF_CONTACT_EMAIL=you@example.com`. Open Food Facts uses it to contact you if your app causes problems.

To fill in `JWT_SECRET`, generate a random secret and copy the line it prints. In `.env`, paste it after `JWT_SECRET=`; in the terminal, use it as shown below.

```powershell
# PowerShell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```

```bash
# Bash
openssl rand -base64 32
```

The secret is the key the application uses to sign its tokens (JWTs). It is not a token itself. Keep it out of git, chats and screenshots.

A new `JWT_SECRET` makes all tokens issued before it invalid, so after a restart with a new secret everyone has to log in again.

### PowerShell

Set the variables, with the secret you generated above:

```powershell
$env:JWT_SECRET = "<your secret>"
$env:OFF_CONTACT_EMAIL = "you@example.com"
```
(Use a real e-mail address.)

Or load them from `.env`:

```powershell
Get-Content .env | Where-Object { $_ -match '^\s*[^#\s][^=]*=' } | ForEach-Object {
    $name, $value = $_ -split '=', 2
    Set-Item "Env:$($name.Trim())" $value.Trim()
}
```

Then start the application:

```powershell
./kotlin.bat run -m server
```

To remove the variables before closing the window:

```powershell
Remove-Item Env:JWT_SECRET, Env:OFF_CONTACT_EMAIL
```

### Bash

Set the variables, with the secret you generated above:

```bash
export JWT_SECRET="<your secret>"
export OFF_CONTACT_EMAIL="you@example.com"
```
(Use a real e-mail address.)

Or load them from `.env`:

```bash
set -a; . ./.env; set +a
```

Then start the application:

```bash
./kotlin run -m server
```

To remove the variables before closing the window:

```bash
unset JWT_SECRET OFF_CONTACT_EMAIL
```

## Code style

The Kotlin code in `server/`, `core/`, `shared/` and `android/` is checked with ktlint 1.8.0. The rules are in `.editorconfig`: the `intellij_idea` code style with a maximum line length of 120 characters.

Install ktlint once:

- Download `ktlint` from the [1.8.0 release](https://github.com/pinterest/ktlint/releases/tag/1.8.0).
- Make it executable with `chmod +x ktlint` and put it in a folder on your `PATH`.
- On Windows, also download `ktlint.bat`, keep it in the same folder as `ktlint` and run `ktlint.bat`.

ktlint needs a Java runtime on the `PATH`; the application itself does not.

Check the code:

```bash
ktlint "server/**/*.kt" "core/**/*.kt" "shared/**/*.kt" "android/**/*.kt"
```

Fix what ktlint can fix by itself:

```bash
ktlint --format "server/**/*.kt" "core/**/*.kt" "shared/**/*.kt" "android/**/*.kt"
```

Until `shared/src/nl/restpartijen/app/AppNavigation.kt` has code, ktlint reports it as an empty file. That is expected.

The formatting commits are listed in `.git-blame-ignore-revs`. Run this once, so `git blame` skips them and shows the real author of a line (GitHub does this automatically):

```bash
git config blame.ignoreRevsFile .git-blame-ignore-revs
```

### Https (optional)

The API always listens on http (port 8080). It can also listen on https, which the Android app needs (FTD W-A1). Https is off unless you set `HTTPS_PORT`.

| Variable | What it is |
|---|---|
| `HTTPS_PORT` | The https port, for example `8443`. Setting it turns https on. |
| `HTTPS_KEYSTORE_PATH` | Full path to the keystore file (`restpartijen.p12`). Keep it outside the project folder, in a path without spaces. |
| `HTTPS_KEYSTORE_PASSWORD` | The password of the keystore. |
| `HTTPS_KEY_PASSWORD` | The password of the key. For a `.p12` file it is the same as the keystore password. |
| `HTTPS_KEY_ALIAS` | The name of the key in the keystore. Optional, defaults to `restpartijen`. |

Set all of the first four, or none. If `HTTPS_PORT` is set but something else is missing, the application stops with a message that says what.

The team shares one keystore with a self-signed certificate, valid for `localhost`, `127.0.0.1` and `10.0.2.2` (the emulator's name for your laptop). Ask for the file and the password in a private message. **Never put the keystore or its passwords in git, a chat or a screenshot.** `.gitignore` also keeps keystore file types out, but that is a safety net, not a plan.

Set the variables the same way as the others, in the terminal, in `.env` or in the IntelliJ run configuration. Then start the application as usual. The log should show two connectors: 8080 and your https port.

To check https from the command line, with the certificate file (`restpartijen.crt`):

```bash
curl --cacert restpartijen.crt https://localhost:8443/api/v1/products
```

Without `--cacert`, curl and your browser reject the certificate, because it is self-signed. That is expected.
