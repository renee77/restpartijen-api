@echo off
rem Measures test coverage of the app (shared) and of core, the module the server and the app share (#154),
rem and renders one JaCoCo HTML report. The Kotlin Toolchain runs Maven plugins only for JVM modules, so the
rem server's JaCoCo setup (coverage.bat) does not work for shared and core, both kmp/lib modules. Instead
rem this script attaches the JaCoCo agent through `kotlin.bat test --jvm-args` and renders the report with
rem the JaCoCo CLI.
rem Windows version of coverage-shared.sh; keep both in step.
setlocal
cd /d "%~dp0"

rem Same version as the jacoco-maven-plugin in project.yaml and as coverage-shared.sh: raise them together.
set JACOCO_VERSION=0.8.16
rem One folder per version, so raising JACOCO_VERSION downloads the new jars instead of reusing the old ones.
set TOOLS=build\coverage-tools\%JACOCO_VERSION%
set EXEC=build\coverage\shared.exec
set REPORT=build\coverage\shared
set JAR=build\tasks\_shared_jarAndroidDebug\shared-jvm.jar
rem The JVM build of core: its classes must be the ones the tests ran, or JaCoCo cannot match them.
set CORE_JAR=build\tasks\_core_jarJvm\core-jvm.jar
set CLASSES=build\coverage\shared-classes
rem The sources of core under their package path. JaCoCo looks a source up as <dir>\nl\restpartijen\core\<File>.kt,
rem but core\src leaves out the common root of the package, as the Kotlin coding conventions recommend.
set CORE_SOURCES=build\coverage\core-sources

call :fetch org.jacoco.agent runtime || exit /b 1
call :fetch org.jacoco.cli nodeps || exit /b 1

rem The agent appends to the exec file, so remove the old one; otherwise earlier runs would count too.
if exist %EXEC% del %EXEC%
rem Absolute paths: the test JVM does not start in the project directory.
rem --jvm-args reads a backslash as an escape character and drops it, so the paths get forward
rem slashes: the :\=/ substitution replaces every \ with /. Java on Windows accepts those.
set "ROOT=%CD:\=/%"
rem --jvm-args also splits on spaces, so a space in the path is escaped as "\ ". Quotes inside
rem the quoted cmd argument would leave the path unquoted for cmd, hence the escape instead.
set "ROOT=%ROOT: =\ %"
call kotlin.bat test -m shared -m core --jvm-args="-javaagent:%ROOT%/%TOOLS:\=/%/org.jacoco.agent.jar=destfile=%ROOT%/%EXEC:\=/%"
if errorlevel 1 exit /b 1

rem The JaCoCo CLI has no option to exclude classes, so the report only gets our own package (nl\).
rem The rest of the shared jar is generated accessor code for composeResources (shared.generated.resources);
rem it has no tests of its own and would pull the total down.
if exist %CLASSES% rmdir /s /q %CLASSES%
mkdir %CLASSES%
rem jar xf extracts into the working directory, so it runs inside %CLASSES% with an absolute jar path.
set JAR_FILE=%CD%\%JAR%
set CORE_JAR_FILE=%CD%\%CORE_JAR%
pushd %CLASSES%
jar xf "%JAR_FILE%" nl
if errorlevel 1 (
    popd
    exit /b 1
)
jar xf "%CORE_JAR_FILE%" nl
if errorlevel 1 (
    popd
    exit /b 1
)
popd

if exist %CORE_SOURCES% rmdir /s /q %CORE_SOURCES%
rem xcopy /e copies the subfolders too, /i treats the target as a folder, /q lists no files.
xcopy /e /i /q core\src %CORE_SOURCES%\nl\restpartijen\core > nul
if errorlevel 1 exit /b 1

java -jar %TOOLS%\org.jacoco.cli.jar report %EXEC% ^
    --classfiles %CLASSES% ^
    --sourcefiles shared\src ^
    --sourcefiles shared\src@android ^
    --sourcefiles %CORE_SOURCES% ^
    --html %REPORT%
if errorlevel 1 exit /b 1
echo Coverage report: %REPORT%\index.html
exit /b 0

rem Downloads a JaCoCo jar from Maven Central once and checks it against the published SHA-1.
rem curl.exe (not the PowerShell alias curl) and certutil ship with Windows 10 and later.
:fetch
set URL=https://repo1.maven.org/maven2/org/jacoco/%1/%JACOCO_VERSION%/%1-%JACOCO_VERSION%-%2.jar
set TARGET=%TOOLS%\%1.jar
if exist %TARGET% exit /b 0
if not exist %TOOLS% mkdir %TOOLS%
curl.exe -sSfL -o %TARGET% %URL%
if errorlevel 1 exit /b 1
set EXPECTED=
for /f %%h in ('curl.exe -sSfL %URL%.sha1') do set EXPECTED=%%h
rem certutil prints a header line, the hash and a status line; only the hash line has no colon.
set ACTUAL=
for /f %%h in ('certutil -hashfile %TARGET% SHA1 ^| findstr /v ":"') do set ACTUAL=%%h
rem /i: certutil's hex case differs between Windows versions.
if /i not "%EXPECTED%"=="%ACTUAL%" (
    del %TARGET%
    echo Checksum mismatch for %1 1>&2
    exit /b 1
)
exit /b 0
