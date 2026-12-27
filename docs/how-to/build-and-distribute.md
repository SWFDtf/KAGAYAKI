# Bauen und verteilen

Dein Spiel läuft auf deinem Rechner, und jetzt sollen andere es spielen. Diese Anleitung führt vom Export für den Desktop über Web, Android und iOS bis zu Signierung und automatischen Prüfungen.

## Welcher Weg für welches Ziel?

| Ziel | Befehl | Ergebnis | Du brauchst |
| :-- | :-- | :-- | :-- |
| Desktop, Spielordner | `./gradlew exportGame` | `build/export/` | JDK 21 |
| Desktop, App mit eigener Java-Laufzeit | `jpackage`, siehe [unten](#app-mit-eigener-java-laufzeit) | App-Ordner oder Installer | JDK 21, das Zielsystem |
| Browser | `./gradlew webBuild` | `build/web/demo-vn/` | Engine-Repository, JDK 21 |
| Android über WebView | `./gradlew buildAndroid` | `<Projekt>/dist/android/app-debug.apk` und `app-release.aab` | Engine-Repository, Android-SDK |
| Android nativ | `./gradlew buildAndroidNative` | `<Projekt>/dist/android/app-native-debug.apk` und `app-native-release.aab` | Engine-Repository, Android-SDK |
| iOS über WebView | `./gradlew buildIos` | `build/ios/` | Engine-Repository, macOS, Xcode |
| iOS nativ | `./gradlew buildIosNative` | `build/ios-native/` | Engine-Repository, macOS mit Apple Silicon, Xcode, GraalVM CE 25 |

`exportGame` gibt es im Gradle-Plugin und im Engine-Repository. Alle Aufgaben für Web und Mobilgeräte gibt es nur im Engine-Repository:

```bash
git clone https://github.com/SWFDtf/KAGAYAKI.git
cd KAGAYAKI
```

Für Spielkonsolen gibt es keinen Build. `./gradlew buildTarget -Ptarget=<os-arch>` plant nur einen Cross-Build und erzeugt kein lauffähiges Programm.

## Vor dem Export prüfen

```bash
./gradlew vjtool -Ptool=de.swfdtf.tools.StudioCliRunner --args="preflight project"
```

Die Aufgabe `vjtool` legst du wie in [KAGAYAKI als Bibliothek nutzen](use-as-library.md#kommandozeilenwerkzeuge-aufrufen) an. `preflight` prüft Projektdatei, Linter, Assets und Übersetzungen und zeigt eine Checkliste. Jeder Export ruft den Linter selbst noch einmal auf und bricht bei Fehlern ab.

## Spiel exportieren

Im eigenen Projekt mit dem Gradle-Plugin:

```bash
./gradlew exportGame -PstandaloneJar=kagayaki-standalone.jar
```

Im Engine-Repository:

```bash
./gradlew exportGame -PkagayakiProject=meinspiel
```

| Option | Wirkung |
| :-- | :-- |
| `-PkagayakiProject=<Ordner>` | Spielordner. Im Repository Pflicht. Im Plugin gilt sonst `-Pdir` und danach `project` |
| `-PoutputDir=<Ordner>` | Ausgabeordner, Standard `build/export` |
| `-PstandaloneJar=<Datei>` | Laufzeit-JAR beilegen. Nur im Plugin nötig, das Repository baut und kopiert sie selbst |
| `-Pexport=jar` | Schreibt `game.jar` statt `game.vpak`, siehe [unten](#export-als-jar-mit-obfuskator) |

Im Ausgabeordner liegen danach:

| Datei | Zweck |
| :-- | :-- |
| `game.vpak` oder `game.jar` | dein Spiel |
| `kagayaki-standalone.jar` | die Engine ohne Studio |
| `run_game.sh`, `run_game.bat` | Startskripte für macOS und Linux sowie Windows |
| `standalone-packaging.json` | Angaben für `jlink` und `jpackage` |
| `checksums.sha256` | Prüfsummen aller Dateien |
| `STANDALONE_RUNTIME_README.txt` | nur, wenn die Laufzeit-JAR fehlt: Hinweis, wie du sie ergänzt |
| `lib/` | nur bei `fullAccess` und eigenen JAR-Dateien im Projekt |

### Die Laufzeit-JAR

Ohne `kagayaki-standalone.jar` startet der Export nicht. Du baust sie im Engine-Repository:

```bash
./gradlew packageStandalone
```

Das Ergebnis `build/dist/kagayaki-standalone-<Version>.jar` kopierst du unter dem Namen `kagayaki-standalone.jar` in deinen Gradle-Ordner und übergibst es mit `-PstandaloneJar=kagayaki-standalone.jar`. Du kannst die Datei auch von Hand in den Ausgabeordner legen. Die Datei enthält nur die Natives des Systems, auf dem du sie baust. Für jedes Zielsystem brauchst du also einen eigenen Bau.

Willst du nur eine Datei für alle Desktop-Systeme, nimm `kagayaki-<Version>-all.jar` aus dem GitHub-Release oder aus `./gradlew releaseAllJar`. Sie enthält zusätzlich das Studio und ist größer.

### Ausprobieren

```bash
cd build/export
./run_game.sh
```

Beim Spieler muss Java 21 installiert sein. Eine Laufzeit reicht, ein JDK ist nicht nötig. Mit der Umgebungsvariablen `KAGAYAKI_STANDALONE_JAR` nutzt das Startskript eine JAR an einem anderen Ort.

## App mit eigener Java-Laufzeit

Mit `jpackage` aus dem JDK packst du Java gleich mit ein. Lege `game.vpak` und `kagayaki-standalone.jar` in einen Ordner `eingabe`:

```bash
jpackage --type app-image --name MeinSpiel --app-version 1.0.0 \
  --input eingabe --main-jar kagayaki-standalone.jar \
  --main-class de.swfdtf.StandaloneMain \
  --arguments '--standalone $APPDIR' --dest ausgabe
```

`$APPDIR` ersetzt der Starter durch den Ordner, in dem `game.vpak` liegt. Unter macOS ergänzt du `--java-options -XstartOnFirstThread`. Geprüft ist dieser Weg mit `app-image` unter Linux.

Spielstände landen im Ordner `saves` neben `game.vpak`, also innerhalb der App. Installiere die App deshalb an einen Ort, an dem der Spieler schreiben darf. In einem geschützten Programmordner schlägt Speichern fehl.

`jpackage` baut immer nur für das System, auf dem es läuft:

| System | Ergebnis von `app-image` | Installer mit `--type` | Zusätzlich nötig |
| :-- | :-- | :-- | :-- |
| macOS | `MeinSpiel.app` | `dmg`, `pkg` | Xcode Command Line Tools |
| Windows | Ordner mit `MeinSpiel.exe` | `msi`, `exe` | WiX Toolset |
| Linux | Ordner mit Startprogramm | `deb`, `rpm` | Paketwerkzeuge der Distribution |

### Die Engine-App des Repositorys

`./gradlew jpackageBundle` baut im Engine-Repository eine App namens `KAGAYAKI` nach `build/jpackage/`. Mit `-PkagayakiBundleType=<Typ>` wählst du einen Installer. Diese App enthält nur die Engine, dein Spiel kommt nicht automatisch hinein. Die Aufgabe räumt alte Ergebnisse vorher selbst weg.

## Export als JAR mit Obfuskator

Standard ist `game.vpak`. Willst du Skripte schwerer lesbar machen, exportiere als JAR:

```bash
./gradlew exportGame -Pexport=jar -Pobfuscate -PencryptStrings -PstandaloneJar=kagayaki-standalone.jar
```

`game.jar` enthält Skripte und Java-Blöcke als übersetzte Klassen, dazu `project.vjava.json`, `assets/` und `tl/`. Es enthält keine `.vjava`- und keine `.java`-Dateien. Zum Bauen brauchst du ein JDK.

| Schalter | Was passiert | Was bleibt |
| :-- | :-- | :-- |
| `-Pobfuscate` | Klassen, Methoden und Felder bekommen neue Namen. Zeilennummern und Variablennamen fallen weg | Ablauf und Texte bleiben erkennbar, ungenutzter Code wird nicht entfernt |
| `-PencryptStrings` | Skripttexte und Dateien unter `tl/` liegen verschlüsselt im JAR | Der Schlüssel steckt im Spiel. Texte in Java-Blöcken und in `assets/` bleiben lesbar |

Beide Schalter wirken nur mit `-Pexport=jar`. Es zählt, ob sie da sind, nicht ihr Wert.

Diese Namen bleiben beim Verschleiern erhalten:

- Klassen, Felder und Parameter deiner `.java`-Dateien
- Typen aus Java-Blöcken samt Mitgliedern, weil sie in Spielständen stehen
- Methoden mit `@VJava`, mit Ereignis-Annotationen oder mit `@Keep`, Felder mit `@Save`
- Zugriffe auf Records und Enums sowie Methoden, die Engine- oder JDK-Methoden überschreiben

Neue Namen hängen nur vom alten Namen ab und bleiben von Bau zu Bau gleich. Die Zuordnung steht neben dem Ausgabeordner, zum Beispiel in `build/export-mapping.txt`. Bewahre sie für Fehlerberichte auf und liefere sie nicht aus.

`vpakEncryptionKey` aus der Projektdatei gilt für JAR nicht. Beide Formate lesen und schreiben dieselben Spielstände. Willst du Objekte eigener Klassen zwischen `.vpak` und JAR tauschen, markiere die Klassen mit `@Keep`.

So siehst du, wie dein Skript als Java aussieht:

```bash
./gradlew transformJava
```

Das Ergebnis liegt in `build/generated/vjava/` und dient nur zum Ansehen.

## Web

Der Web-Build übersetzt das Spiel mit TeaVM nach JavaScript und zeigt dieselbe Oberfläche wie am Desktop, gezeichnet mit WebGL 2. Er ist experimentell.

```bash
./gradlew webRun -PwebProject=meinspiel
```

`webRun` baut das Spiel und liefert es unter `http://127.0.0.1:8000` aus (anderer Port mit `-PwebPort`), bis du mit `Strg+C` abbrichst. Nur bauen:

```bash
./gradlew webBuild -PwebProject=meinspiel
```

Ohne `-PwebProject` wird `demo/project` gebaut. Der Ausgabeordner heißt immer `build/web/demo-vn/`, den Seitentitel liefert `project.vjava.json`. Als Datei geöffnet läuft die Seite nicht. Zum Veröffentlichen lädst du den ganzen Ordner auf einen Webserver.

### Was im Web läuft

- Menüs, Dialoge, NVL, Sprechblasen, eigene Screens, 2D und die 3D-Bühne wie am Desktop
- Ton, Spielstände und Einstellungen; sie liegen im Speicher des Browsers (IndexedDB)
- Maus, Tastatur, Gamepad und Antippen mit derselben Belegung wie am Desktop
- eigene Java-Klassen ohne Dateizugriff, Threads und Reflexion. Nutzt eine Klasse so etwas, bricht der Bau mit Datei und Zeile ab

Es fehlen noch die Bildschirmtastatur (Texteingaben brauchen eine echte Tastatur) und Rechts-nach-links-Schrift.

### Frühere HTML-Oberfläche

Mit `-PwebHtml` entsteht die bisherige, kleinere HTML-Oberfläche als WebAssembly. Sie hat eine Bildschirmtastatur, Wischen und langes Drücken, braucht aber einen Browser mit WebAssembly GC. Die WebView-Apps für Android und iOS benutzen sie weiterhin.

Spielstände der beiden Oberflächen werden nicht untereinander übernommen.

### Als App installieren

Der Web-Build bringt Manifest, Symbole und einen Service Worker mit. Ein Service Worker ist ein Skript, das alle Dateien für den Offline-Betrieb speichert. Installieren geht nur über HTTPS oder `localhost`.

| Browser | So geht es |
| :-- | :-- |
| Chrome und Edge am Desktop | Symbol „Installieren“ in der Adressleiste |
| Chrome unter Android | Menü, dann „App installieren“ oder „Zum Startbildschirm hinzufügen“ |
| Safari unter iOS | Teilen, dann „Zum Home-Bildschirm“ |
| Firefox | keine Installation am Desktop, offline läuft die Seite trotzdem |

Ein neuer Bau wird aktiv, sobald alle Fenster des alten Stands geschlossen sind.

`./gradlew webTest` prüft in Chromium, Firefox und WebKit. Google Chrome und Safari selbst werden dabei nicht getestet.

## Android

### SDK einrichten

Ohne Android Studio reichen die [Command Line Tools](https://developer.android.com/studio#command-line-tools-only), entpackt nach `<SDK>/cmdline-tools/latest/`:

```bash
~/Library/Android/sdk/cmdline-tools/latest/bin/sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"
```

Liegt das SDK nicht unter `~/Library/Android/sdk`, setze `ANDROID_HOME`. Die Apps laufen ab Android 10.

### Name, Kennung und Ausrichtung

Lege im Spielordner `kagayaki.toml` an:

```toml
[android]
application_id = "de.beispiel.spiel"
name = "Mein Spiel"
version = "1.0.0"
orientation = "landscape"
```

Ohne `application_id` heißt die App `io.github.swfdtf.` plus Name des Projektordners in Kleinbuchstaben und Ziffern. `orientation` ist `landscape` (Standard) oder `portrait`.

### WebView oder nativ?

| | `buildAndroid` (WebView) | `buildAndroidNative` |
| :-- | :-- | :-- |
| Technik | Web-Build in einer App-Hülle | Engine direkt auf Android mit OpenGL ES 3.0 |
| Ausrichtung | nach `kagayaki.toml` | immer Querformat |
| Oberfläche | die HTML-Oberfläche des Web-Builds | die des Desktop-Spiels mit größeren Knöpfen |
| Es fehlt | was auch im Web fehlt | Vorschaubilder der Spielstände, Ton bei der Sprachwiederholung im Verlauf, Video |

```bash
./gradlew buildAndroid -PmobileProject=meinspiel
adb install -r meinspiel/dist/android/app-debug.apk
```

```bash
./gradlew buildAndroidNative -PmobileProject=meinspiel
adb install -r meinspiel/dist/android/app-native-debug.apk
```

Zum Installieren schaltest du auf dem Gerät USB-Debugging ein. Beide Apps haben dieselbe Kennung und ersetzen sich deshalb gegenseitig.

Weitere Hinweise:

- `buildAndroid` übersetzt nach JavaScript. Mit `-PandroidWasm` entsteht WebAssembly, das eine neuere System-WebView braucht. Version 133 reicht nicht, 159 reicht.
- Für die native App darf der Projektordner keine Dateien mit führendem `_` enthalten.
- Die native App sichert beim Verlassen automatisch und setzt nach einem Neustart dort fort.
- `$ quick_menu = false` blendet in der nativen App die Schnellleiste aus.

## iOS

### WebView-App

```bash
./gradlew buildIos -PmobileProject=meinspiel
xcrun simctl install booted build/ios/products/Debug-iphonesimulator/KagayakiGame.app
xcrun simctl launch booted <App-Kennung>
```

Das baut eine unsignierte App für den Simulator und das Xcode-Projekt `build/ios/KagayakiGame.xcodeproj`. Die App verlangt iOS 18.0 oder neuer. Optional in `kagayaki.toml`:

```toml
orientation = "portrait"

[ios]
application_id = "de.beispiel.spiel"
audio_session = "ambient"
```

`audio_session = "ambient"` beachtet den Stummschalter. Standard ist `playback`.

### Native App

```bash
./gradlew buildIosNative -PmobileProject=meinspiel -PgraalvmHome=<GraalVM>/Contents/Home
xcrun simctl install booted build/ios-native/ios-simulator/KagayakiGame.app
xcrun simctl launch --console-pty booted <App-Kennung>
```

Statt `-PgraalvmHome` geht auch die Umgebungsvariable `GRAALVM_HOME`. GraalVM unterstützt iOS nicht offiziell. Der Bau ist deshalb ein Experiment.

- Die App läuft immer im Querformat.
- Es fehlen `LayeredImage`, Übergänge, Drehung und Zuschnitt. Text mit Auszeichnung erscheint als reiner Text.
- Ton läuft nur in Formaten, die iOS selbst abspielt. Geprüft ist WAV.
- Java-Blöcke, die selbst Reflexion nutzen, können erst zur Laufzeit scheitern.
- Unter `build/ios-native/ios/` liegt auch eine unsignierte App für echte Geräte. Sie wurde nie ausgeführt.

## Signieren

### macOS

Du brauchst eine Developer ID von Apple. Im Engine-Repository signiert diese Aufgabe die Engine-App aus `jpackageBundle` und lässt sie von Apple prüfen (Notarisierung):

```bash
export KAGAYAKI_SIGN_IDENTITY="Developer ID Application: ..."
export KAGAYAKI_NOTARY_PROFILE="<notarytool-Profil>"
./gradlew notarizeMac
```

Die Aufgabe kennt nur `build/jpackage/KAGAYAKI.app`. Eine App mit deinem Spiel signierst du selbst mit `codesign` und `notarytool`. Beachte dabei: Schreibt das Spiel Spielstände in die signierte App, passt die Signatur danach nicht mehr.

### Windows

Mit eigenem Zertifikat:

```bash
signtool sign /fd SHA256 /tr http://timestamp.digicert.com /td SHA256 MeinSpiel.exe
```

### Android

Das `.aab` ist unsigniert. Lege einmal einen Schlüssel an und signiere das Paket mit den Werkzeugen des JDK:

```bash
keytool -genkeypair -keystore mein.keystore -alias spiel -keyalg RSA -keysize 4096 -validity 10000
jarsigner -keystore mein.keystore meinspiel/dist/android/app-release.aab spiel
```

Checke den Schlüssel nie ein und sichere ihn gut. Ein signiertes Release-APK erzeugt KAGAYAKI nicht.

### iOS

1. Öffne `build/ios/KagayakiGame.xcodeproj` in Xcode.
2. Melde unter Settings, Accounts deine Apple-ID an.
3. Wähle beim Target `KagayakiGame` unter Signing & Capabilities die automatische Signierung und dein Team.
4. Schließe das iPhone an, wähle es als Ziel und starte.

Mit einer kostenlosen Apple-ID läuft die Installation nach 7 Tagen ab. `buildIos` überschreibt das Xcode-Projekt, danach wählst du das Team neu. Für TestFlight und App Store brauchst du das Apple Developer Program und ein App-Icon als Asset-Katalog, den die Hülle nicht mitbringt. Dieser Weg ist auf echten Geräten nicht geprüft.

## Automatisch prüfen und bauen

Linter, Export und Smoke-Test brauchen keinen Bildschirm. Ein Smoke-Test startet das Spiel kurz und beendet es wieder. So sieht ein Ablauf für GitHub Actions in deinem Projekt aus:

```yaml
name: Spiel
on: [push]
jobs:
  pruefen:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - uses: gradle/actions/setup-gradle@v4
      - run: ./gradlew lintGame
      - run: ./gradlew run --args="--headless --smoke-test"
      - run: ./gradlew exportGame
      - uses: actions/upload-artifact@v4
        with:
          name: spiel
          path: build/export
```

Die Aufgabe `lintGame` steht in [KAGAYAKI als Bibliothek nutzen](use-as-library.md#kommandozeilenwerkzeuge-aufrufen).

- `game.vpak` ist bei gleichem Inhalt Byte für Byte gleich. Du kannst also Prüfsummen vergleichen.
- Für macOS-, Windows- und Linux-Apps brauchst du je einen Runner des Systems.
- Lege Schlüssel und Passwörter als Secrets ab, nicht im Repository.

Im Engine-Repository prüfen `./gradlew check javadoc` den Code, `platformSmoke` Start, Szene und Speichern ohne Bildschirm und `validateAllTemplates` alle Vorlagen. `webTest` überspringt sich, wenn die Umgebungsvariable `CI` auf `true` steht. Alle Aufgaben listet die [Referenz](../reference/cli-and-build-tasks.md).

## Troubleshooting

| Meldung oder Problem | Ursache | Lösung |
| :-- | :-- | :-- |
| `Standalone export aborted due to N lint error(s)` | Der Linter fand Fehler | Führe `lint` aus und behebe die Meldungen |
| Export bricht wegen Übersetzungsqualität ab | Eine `lqa.json` im Projekt setzt eine Mindestqualität | Ergänze die Übersetzungen oder ändere die Schwelle |
| `Standalone runtime JAR not found: kagayaki-standalone.jar` | Die Engine fehlt im Ausgabeordner | Lege die [Laufzeit-JAR](#die-laufzeit-jar) dazu |
| Spiel startet auf dem anderen System nicht, Meldung zu LWJGL | Die Laufzeit-JAR enthält nur die Natives deines Systems | Baue sie auf dem Zielsystem, oder nimm die All-JAR |
| `--obfuscate` oder `--encrypt-strings` wird abgelehnt | Die Schalter gelten nur für JAR | Ergänze `-Pexport=jar` |
| `Encrypted VPAK archive requires a decryption key (--vpak-key).` | Das Archiv ist verschlüsselt | Starte mit `--vpak-key <Schlüssel>`, siehe [Verpacken und Modding](packaging-and-modding.md#verschlüsseln) |
| Webseite bleibt leer | Als Datei geöffnet, oder der Browser kennt WebGL 2 nicht (mit `-PwebHtml`: WebAssembly GC) | Nutze einen Webserver und einen aktuellen Browser |
| Installieren wird im Browser nicht angeboten | Die Seite kommt über eine IP-Adresse ohne HTTPS | Nutze HTTPS oder `localhost` |
| `buildAndroid` findet das SDK nicht | `ANDROID_HOME` fehlt | Setze die Variable auf den SDK-Ordner |
| Farbe im Übergang wirkt mobil nicht | Ein `#` ohne Anführungszeichen beginnt einen Kommentar | Schreibe `fade(1.0, "#ff0000")` |
| Fertiges Spiel speichert nicht | Der Installationsordner ist schreibgeschützt | Installiere in einen Ordner mit Schreibrecht |

Welche Plattform was kann, erklärt [Plattformgrenzen](../explanation/platform-constraints.md).
