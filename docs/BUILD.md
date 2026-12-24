# KAGAYAKI bauen

Anleitung für das Engine-Repository. Wer KAGAYAKI nur als Bibliothek nutzt, liest [BIBLIOTHEK.md](BIBLIOTHEK.md).

## Voraussetzungen

- JDK 21 (z. B. Temurin), `JAVA_HOME` zeigt darauf
- Git
- Gradle musst du nicht installieren, der Wrapper liegt bei

```bash
git clone https://github.com/SWFDtf/KAGAYAKI.git
```

In den Beispielen steht `./gradlew` (macOS, Linux). Unter Windows heißt es `gradlew.bat`, in PowerShell
`.\gradlew.bat`.

## Bauen, prüfen, starten

| Zweck | Befehl |
|---|---|
| Kompilieren und alle Prüfungen | `./gradlew check javadoc` |
| Nur Tests | `./gradlew test` |
| Spiel starten (Standalone) | `./gradlew runStandalone` |
| Studio starten | `./gradlew runStudio` |

`runStandalone` nimmt mit `-PkagayakiProject=<Ordner>` ein eigenes Projekt. Unter macOS setzen die Gradle-Tasks
`-XstartOnFirstThread` selbst.

## JARs

| Befehl | Ergebnis | Inhalt |
|---|---|---|
| `./gradlew releaseAllJar` | `build/release/kagayaki-<Version>-all.jar` | Spiel, Studio, Natives für Windows, macOS und Linux |
| `./gradlew releaseLibraryJar` | `build/release/kagayaki-<Version>.jar` | nur die Bibliothek |
| `./gradlew packageStandalone` | `build/dist/kagayaki-standalone-<Version>.jar` | Spiel ohne Studio, Natives nur für das bauende System |

`-PkagayakiVersion=1.2.0` setzt die Version der beiden `release`-JARs.

Die All-in-one-JAR starten:

```bash
java -jar build/release/kagayaki-<Version>-all.jar --project demo/project
```

Mit `--studio` öffnet sich das Studio. Unter macOS gehört `-XstartOnFirstThread` vor `-jar`, falls das Fenster
nicht erscheint.

## Native App (macOS, Windows, Linux)

```bash
./gradlew jpackageBundle
```

`jpackage` baut immer nur für das System, auf dem es läuft. Für jede Plattform brauchst du also einen Rechner oder
CI-Runner dieser Plattform. Das Ergebnis liegt in `build/jpackage/`.

| System | Standard (`app-image`) | Installer mit `-PkagayakiBundleType=` | Zusätzlich nötig |
|---|---|---|---|
| macOS | `KAGAYAKI.app` | `dmg`, `pkg` | Xcode Command Line Tools |
| Windows | Ordner mit `KAGAYAKI.exe` | `msi`, `exe` | für `msi`/`exe` das WiX Toolset |
| Linux | Ordner mit Startprogramm | `deb`, `rpm` | die Paketwerkzeuge der Distribution |

Geprüft ist hier nur `app-image` unter macOS. Die Windows- und Linux-Varianten sind die Standardtypen von `jpackage`
und in diesem Repository nicht getestet. Der Task erzeugt kein AppImage.

Gibt es das Ergebnis schon, bricht `jpackage` ab. Lösche dann zuerst `build/jpackage/`.

Die App enthält nur die Engine. Dein Spiel (`game.vpak`) kommt nicht automatisch hinein, siehe
[PACKAGING_AND_MODDING.md](PACKAGING_AND_MODDING.md).

### Signieren

macOS (Developer ID nötig):

```bash
export KAGAYAKI_SIGN_IDENTITY="Developer ID Application: ..."
export KAGAYAKI_NOTARY_PROFILE="<notarytool-Profil>"
./gradlew notarizeMac
```

Windows mit eigenem Zertifikat: `signtool sign /fd SHA256 /tr <Zeitstempel-URL> /td SHA256 KAGAYAKI.exe`.

## Web (experimentell)

```bash
./gradlew webBuild
```

Baut das Demo-Projekt `demo/project` mit TeaVM nach WebAssembly, Ergebnis in `build/web/demo-vn/`. Ein eigenes
Projekt gibst du mit `-PwebProject=<Ordner>` an.

Die Seite muss über HTTP ausgeliefert werden, ein Öffnen als Datei reicht nicht. Lokal zum Ausprobieren:

```bash
python3 -m http.server 8000 --bind 127.0.0.1 --directory build/web/demo-vn
```

Danach `http://127.0.0.1:8000` öffnen. Der Browser muss WebAssembly GC unterstützen.

`./gradlew webTest` prüft in Chromium, Firefox und WebKit über Playwright (auf CI übersprungen). Google Chrome und
Safari selbst werden nicht getestet.

## Android, iOS, Konsolen

Dafür gibt es keinen Build. `./gradlew buildTarget -Ptarget=<os-arch>` plant nur einen Cross-Build und erzeugt kein
lauffähiges Programm.

## Spiel exportieren

Im Studio über **Export** oder ohne Oberfläche mit `standalone-build <Projekt> <Ordner>`, siehe
[WERKZEUGE.md](WERKZEUGE.md). Die Startskripte erwarten `kagayaki-standalone.jar` daneben: Baue sie mit
`packageStandalone` und kopiere sie unter diesem Namen dorthin.
