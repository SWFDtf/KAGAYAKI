# KAGAYAKI bauen

Anleitung für das Engine-Repository. Wer KAGAYAKI nur als Bibliothek nutzt, liest [BIBLIOTHEK.md](BIBLIOTHEK.md).

## Was baut was

| Ziel | Befehl | Ergebnis | Braucht |
|---|---|---|---|
| Desktop-JAR | `./gradlew releaseAllJar` | `build/release/` | JDK 21 |
| Desktop-App | `./gradlew jpackageBundle` | `build/jpackage/` | JDK 21, Zielsystem |
| Web (installierbar) | `./gradlew webBuild` | `build/web/demo-vn/` | JDK 21 |
| Android (WebView) | `./gradlew buildAndroid` | `<Projekt>/dist/android/app-debug.apk`, `.aab` | Android-SDK |
| Android nativ | `./gradlew buildAndroidNative` | `<Projekt>/dist/android/app-native-debug.apk`, `.aab` | Android-SDK |
| iOS (WebView) | `./gradlew buildIos` | `build/ios/` | macOS, Xcode |
| iOS nativ | `./gradlew buildIosNative` | `build/ios-native/` | macOS (Apple Silicon), Xcode, GraalVM CE 25 |

Die vier Mobil-Tasks nehmen mit `-PmobileProject=<Ordner>` ein eigenes vJava-Projekt (Standard: `demo/project`).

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

`-PkagayakiVersion=1.3.0` setzt die Version der beiden `release`-JARs.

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
Projekt gibst du mit `-PwebProject=<Ordner>` an, zum Beispiel `./gradlew webBuild -PwebProject=2d-dem`. Der
Ausgabeordner heißt immer `demo-vn`, der Seitentitel kommt aus `project.vjava.json`. Skripte und alle `assets/`
liegen unter `game/`; `buildAndroid` und `buildIos` nehmen sie mit (Projekt dort mit `-PmobileProject=<Ordner>`).

Die Web-Laufzeit zeigt Hintergründe und Figuren mit einfachen Übergängen, Sprechblasen (`dialogueMode` `BUBBLE`),
Projekt-Screens (HUD, `overlay_screen`, Fenster) und ein Startmenü mit Schnellspeicher und sechs Slots. 2D-Spiele
laufen mit WASD oder Pfeiltasten und E, am Handy mit Joystick und E-Knopf, am Gamepad mit linkem Stick und A oder X.
Während Dialog, Auswahl und Eingabe steht die Figur. Bilder gehen als PNG oder JPEG (kein WebP).
Einschränkung: Wie am Desktop fehlen nach dem Laden `on_interact`, `attract` und `collider` bis zum nächsten
Zonenwechsel.

Die Seite muss über HTTP ausgeliefert werden, ein Öffnen als Datei reicht nicht. Lokal zum Ausprobieren:

```bash
python3 -m http.server 8000 --bind 127.0.0.1 --directory build/web/demo-vn
```

Danach `http://127.0.0.1:8000` öffnen. Der Browser muss WebAssembly GC unterstützen.

### Web-App installieren

Der Web-Build ist eine installierbare Web-App: Manifest (`manifest.webmanifest`), Icons (192/512 px, Maskable,
Apple-Icon), iOS-Meta-Tags und ein Service Worker (`sw.js`), der alle ausgelieferten Dateien offline vorhält.
Installieren geht nur über **HTTPS** oder **`localhost`** (bzw. `127.0.0.1`); über eine reine IP im Netz
registriert der Browser den Service Worker nicht, und das Spiel läuft dann nur online.

- **Chrome und Edge (Desktop):** Adressleisten-Symbol „Installieren“ bzw. Menü → „App installieren“.
- **Chrome (Android):** Menü → „Zum Startbildschirm hinzufügen“ bzw. „App installieren“.
- **Safari (iOS/iPadOS):** Teilen → „Zum Home-Bildschirm“. Safari nutzt das Apple-Icon, kein Manifest-Icon.
- **Firefox:** Desktop-Installation wird nicht angeboten; die Seite läuft im Browser, Offline-Cache gilt trotzdem.

Ein neuer Build ändert die Cache-Version. Der neue Stand wird aktiv, sobald alle Fenster des alten Stands
geschlossen sind (kein Sofort-Umschalten mitten in der Partie). Die Ausrichtung im Manifest folgt dem
Projektformat (Querformat bei breiten Projekten): Eine installierte App hält sie dort ein, wo der Browser das
unterstützt, der Browser-Tab nicht.

Die Android- und iOS-Hüllen bauen ohne Manifest und Service Worker (eigene Modi `js` und `wasm` in `WebBuild`).

### Steuerung im Browser

- **Gamepad** (Standardbelegung): A = Weiter/Bestätigen, B = Zurück bzw. Overlay schließen, X = Auto,
  Y = Verlauf, LB = Laden, RB = Speichern, Start oder Select = Menü, Steuerkreuz bzw. linker Stick = Auswahl.
  Solange eine Figur läuft, bewegen Stick und Steuerkreuz die Figur, A oder X benutzen (Interaktion).
- **Tastatur:** Leertaste oder Enter = Weiter, ESC = Menü, dazu die `key`-Bindungen der Screens (z. B. M).
- **Touch:** Tippen = Weiter bzw. Auswahl, Wischen nach oben = Verlauf, langes Drücken = Menü.
- **Schritt zurück:** Knopf `↶` oder `Bild auf` (Rollback, bis 200 Schritte; nicht hinter `block_rollback`).
- **3D:** Steht eine Bühne, gehören Stick, Steuerkreuz und Finger ihr, siehe [3D im Browser](3D.md#im-browser).
- **Bildschirm:** Knöpfe sind mindestens 44 px hoch; Hoch- und Querformat bleiben ohne abgeschnittenen Inhalt
  (Sicherheitsbereiche per `env(safe-area-inset-*)`).

`./gradlew webTest` prüft in Chromium, Firefox und WebKit über Playwright (auf CI übersprungen). Google Chrome und
Safari selbst werden nicht getestet.

## Android-SDK einrichten

Ohne Android Studio reichen die [Command Line Tools](https://developer.android.com/studio#command-line-tools-only),
entpackt nach `<SDK>/cmdline-tools/latest/`. Danach:

```bash
~/Library/Android/sdk/cmdline-tools/latest/bin/sdkmanager "platforms;android-36" "build-tools;36.0.0" "platform-tools"
```

Liegt das SDK nicht unter `~/Library/Android/sdk`, setze `ANDROID_HOME`. Der erste Android-Build lädt das Android
Gradle Plugin nach. Für die Installation per Kabel auf dem Telefon die Entwickleroptionen und darin USB-Debugging
einschalten; `adb` liegt in `<SDK>/platform-tools/`.

## iOS (WKWebView-Hülle um den Web-Build)

Nur unter macOS mit Xcode. Braucht eine iOS-SDK und für den Test eine Simulator-Laufzeit; die App verlangt
iOS 18.0 oder neuer (geprüft nur mit 18.3).

Anders als `webBuild` übersetzt `buildIos` das Spiel nach JavaScript (`build/web-js/`): Das WASM-Modul von TeaVM
nutzt `exnref`, das WebKit erst ab iOS 18.4 liest.

```bash
./gradlew buildIos -PmobileProject=demo/project
```

`-PmobileProject` ist der vJava-Ordner (Standard `demo/project`). In `build/ios/` liegen danach das Xcode-Projekt
`KagayakiGame.xcodeproj` und die unsignierte Simulator-App `products/Debug-iphonesimulator/KagayakiGame.app`.
Auf einem gestarteten Simulator installieren und starten:

```bash
xcrun simctl install booted build/ios/products/Debug-iphonesimulator/KagayakiGame.app
xcrun simctl launch booted <App-Kennung>
```

Name und Version kommen aus `project.vjava.json`. Die App-Kennung ist `io.github.swfdtf.<Projektordner in
Kleinbuchstaben und Ziffern>`, bei Android und iOS gleich. Optional im Projekt, `kagayaki.toml`:

```toml
orientation = "portrait"            # Standard: landscape

[ios]
application_id = "de.beispiel.spiel"
audio_session = "ambient"           # respektiert den Stummschalter; Standard: playback
```

Die Hülle fordert bis zu 120 Hz an (`CADisplayLink`), leitet Speicherwarnungen an die Audio-Caches weiter und
verbindet die Zwischenablage mit `UIPasteboard`. Auf einem echten iPhone sind Stummschalter und ProMotion nicht geprüft.

Spielstände liegen in der IndexedDB der App und bleiben bei Updates mit derselben App-Kennung erhalten.

### Echtes iPhone (Signieren, hier nicht geprüft)

1. `build/ios/KagayakiGame.xcodeproj` in Xcode öffnen.
2. Unter Settings → Accounts die eigene Apple-ID anmelden (kostenlos reicht).
3. Target `KagayakiGame` → Signing & Capabilities → „Automatically manage signing“, als Team „Personal Team“.
4. iPhone anschließen, als Ziel wählen, Run. Auf dem Gerät den Entwicklermodus einschalten und dem Zertifikat
   vertrauen.

Mit kostenloser Apple-ID läuft die Installation nach 7 Tagen ab. `buildIos` überschreibt das Xcode-Projekt, das
Team muss danach neu gewählt werden. TestFlight und App Store brauchen das Apple Developer Program und ein
App-Icon als Asset-Katalog, das die Hülle noch nicht mitbringt. Das Gradle-Plugin `io.github.swfdtf` hat keinen
`buildIos`-Task, weil der Web-Build nur im Engine-Repository liegt.

## iOS nativ (GraalVM Native Image, inoffiziell)

`buildIosNative` übersetzt Engine und `java`-Blöcke mit GraalVM Native Image in Maschinencode und baut daraus ohne
WebView eine App mit OpenGL ES 3.0, UIKit und AVFoundation. GraalVM CE kennt iOS nicht: die statischen
macOS-Bibliotheken werden nur umetikettiert (Kniffe und Risiken in `experiments/ios-native/AGENT_CONTEXT.md`).

Braucht macOS auf Apple Silicon, Xcode mit iOS-SDK und GraalVM CE 25 (nicht Teil des Repositorys). Geprüft ist
`graal-25.5.5.0.3` von den [GraalVM-CE-Releases](https://github.com/graalvm/graalvm-ce-builds/releases)
(macOS aarch64, rund 340 MB); entpacken genügt, eine Installation ist nicht nötig.

```bash
./gradlew buildIosNative -PmobileProject=demo/project -PgraalvmHome=<GraalVM>/Contents/Home
# oder GRAALVM_HOME statt -PgraalvmHome
```

In `build/ios-native/` liegen danach `ios-simulator/KagayakiGame.app` und `ios/KagayakiGame.app` (Gerät,
unsigniert, nie ausgeführt; anders als bei `buildIos` gibt es kein Xcode-Projekt zum Signieren). Name, Version, App-Kennung und `audio_session` wie bei `buildIos`. Die native App läuft
immer im Querformat; `orientation` wird nicht ausgewertet, und ein Projekt mit hochkanter Bühne bekommt 1920x1080.

```bash
xcrun simctl install booted build/ios-native/ios-simulator/KagayakiGame.app
xcrun simctl launch --console-pty booted <App-Kennung>
```

- Bedienung wie am Desktop: Hauptmenü, Speicherplätze (fünf Seiten, Schnell- und Auto-Stände), Einstellungen,
  Verlauf, Schnellleiste und die übrigen Fenster sind dieselben Java-Screens aus `de.swfdtf.ui`; der iOS-Teil
  zeichnet sie nur. Spielstände bleiben bei Updates mit derselben App-Kennung erhalten.
- Mobil angepasst: Das Hauptmenü zeigt je Seite drei große Knöpfe mit Pfeilen. Die Schnellleiste unten mittig ist
  fingergroß.
- „Menü“ (untere Leiste und oben rechts) ersetzt die Escape-Taste und öffnet während eines Spiels das Hauptmenü;
  „Weiterspielen“ führt zurück.
- „UI Text Scale“ vergrößert Schrift, Menü-, Leisten- und Auswahlknöpfe und den Dialogkasten.
- Schalter im Skript: `$ quick_menu = false` blendet die untere Leiste aus (Standard: an),
  `$ textbox_quick_menu = true` zeigt die Zweitleiste im Dialogkasten (Standard: aus).
- Reflection-Metadaten: der Bau führt das Projekt auf der JVM mit dem native-image-Agent aus (vier
  Menüstrategien, alle Screens, Speichern und Laden je Schritt) und trägt alle Blockklassen und Spielstand-Datentypen fest ein.
  `java`-Blöcke, die selbst per Reflection auf JDK- oder Bibliotheksklassen zugreifen und dabei in keinem dieser
  Läufe erreicht werden, scheitern erst zur Laufzeit.
- Die Vorstufe spielt das Projekt einmal mit der jeweils ersten Menüoption durch und schreibt dabei `saves/` in
  eine Kopie, nicht in das Projekt.
- Einschränkungen: Rich-Text erscheint als reiner Text; Drehung/Zuschnitt, `LayeredImage`, Übergänge fehlen.
  „Replay Voice“ und die Wiedergabe im Musikraum sind ohne Funktion. Die Screens nutzen das Desktop-Layout: auf
  Telefonen sind Knöpfe außerhalb von Hauptmenü und Schnellleiste klein. Ton nur in Formaten, die `AVAudioPlayer` liest (geprüft: WAV). „Beenden“ beendet die App; der App
  Store lehnt das üblicherweise ab.

**3D.** Die Bühne aus [3D.md](3D.md) läuft wie unter „Android nativ“ (OpenGL ES 3.0, dieselben Knöpfe, Stick,
Wischen, Antippen, Sprechblasen, selbstregelnde Auflösung). Die Konsole zeigt alle fünf Sekunden
`KG STAGE PERF fps= cpu= scale= shadow= player= yaw= camera=`. Beim Wechsel in den Hintergrund wird das laufende Spiel
im Platz `resume` gesichert; beendet das System die App, geht es beim nächsten Start dort weiter. Stürzt sie im
Vordergrund ab, ist das der Stand vom letzten Wechsel in den Hintergrund. Wischt man die App selbst weg, verwirft iOS
den Wiederherstellungszustand üblicherweise (nicht geprüft). Ein Controller wird auf iOS nicht ausgewertet.

Nur im Simulator geprüft. Dessen Software-Renderer lässt große Dreiecke aus; der Simulator-Build unterteilt sie
beim Laden (vereinzelt fehlt trotzdem ein Stück Boden) und zeichnet die Bühne mit einfacher Pixeldichte. Er schafft je nach Stufe nur etwa 2 bis 27 Bilder/s, was über die
Leistung eines iPhones nichts sagt.

## Android (WebView-Hülle um den Web-Build)

Braucht das Android-SDK (Plattform 36, Build-Tools 36) in `ANDROID_HOME` oder `~/Library/Android/sdk`. Die App läuft
ab Android 10. Das Spiel wird wie bei iOS nach JavaScript übersetzt. Mit `-PandroidWasm` entsteht stattdessen
WebAssembly; das braucht eine neuere System-WebView (WebView 133 reicht nicht, 159 reicht).

```bash
./gradlew buildAndroid -PmobileProject=demo/project
```

Das Debug-APK liegt danach in `build/android/app/build/outputs/apk/debug/` und als Kopie in
`<Projekt>/dist/android/`. Auf ein Gerät mit eingeschaltetem USB-Debugging installieren:

```bash
adb install -r demo/project/dist/android/app-debug.apk
```

Name, Version, Ausrichtung und App-Kennung stehen in `kagayaki.toml` im Abschnitt `[android]`. Zusätzlich entsteht
ein unsigniertes App-Bundle `<Projekt>/dist/android/app-release.aab`; den Signierschlüssel für den Store legst du
selbst an. Ein signiertes Release-APK erzeugt der Task nicht. Geprüft ist der Start auf einem Gerät mit Android 17.

Die App nutzt den ganzen Bildschirm (Text hält Abstand zur Kameraaussparung), pausiert im Hintergrund, fordert je
nach Szene eine Bildrate an und gibt bei Speicherdruck Audio-Puffer frei. Spielstände liegen zusätzlich in
`files/saves` und gehen ins Android-Auto-Backup; „Exportieren“ schreibt sie als ZIP in einen gewählten Ordner.

Instrumentierungstest auf einem eigenen Emulator (API 36), nach `buildAndroid`:

```bash
src/test/android/run-instrumentation.sh emulator-5554
```

## Android nativ (ohne WebView)

Zeichnet mit OpenGL ES 3.0 und führt das Spiel mit der Skript-Laufzeit der Engine direkt auf ART aus. Gleiche
Voraussetzungen wie oben (Android ab 10, SDK 36), kein NDK.

```bash
./gradlew buildAndroidNative -PmobileProject=<vJava-Ordner>
adb install -r <vJava-Ordner>/dist/android/app-native-debug.apk
```

In `<Projekt>/dist/android/` liegen danach `app-native-debug.apk` und das unsignierte `app-native-release.aab`.
App-Kennung, Name, Version (`kagayaki.toml`, `[android]`) und Icon gelten wie bei `buildAndroid`. Beide
Apps haben dieselbe Kennung, auf einem Gerät ersetzt also die eine die andere. Die Bühne hat die Maße
aus `project.vjava.json`, die größere Zahl als Breite. Die `@->{ ... }<<`-Blöcke werden beim Bauen kompiliert.
Der Ordner darf keine Dateien mit führendem `_` enthalten; `build/`, `dist/`, `saves/` und Punktdateien kommen nicht
in die App.

Die App zeigt die Oberfläche des Desktop-Spiels: Startmenü, Laden und Speichern (6 Plätze je Seite, 5 Seiten,
Schnell- und Auto-Speicher), Einstellungen, Verlauf, Schnellmenü, Galerie, Musikraum, Enden, Erfolge, Steuerung und
Über. Für das Telefon ist angepasst: Das Startmenü zeigt drei große Einträge je Seite mit Pfeilen, die Schnellleiste
ist groß und unten mittig, die Textbox rückt darüber. `$ quick_menu = false` blendet die Leiste aus. „Menü“ in der
Leiste öffnet das Startmenü, „Weiterspielen“ führt ins laufende Spiel zurück. Zurück wirkt
wie Esc, bei Texteingaben öffnet sich die Android-Tastatur. Die native App läuft immer im Querformat, auch wenn
`orientation` oder die Projektmaße hochkant sind.

**3D.** Die Bühne aus [3D.md](3D.md) läuft mit (Schatten, Punktlichter, Nebel, Bloom, Figuren, Modelle und
Modellkollision). Beim Laufen ersetzen Bildschirmknöpfe die Schnellleiste: oben rechts „Speichern“ und „Menü“
(`$ quick_menu = false` blendet beide aus), unten rechts „Kamera“ und, wenn etwas in Reichweite ist, „Aktion“. Links
unten ist der Stick, Wischen dreht den Blick, Antippen interagiert oder läuft hin (`world3d.touch`); mehrere Finger
wirken gleichzeitig. Ein Controller bedient wie am Desktop (L3 Menümodus), die Knöpfe verschwinden dann. Auflösung
und Schatten der Bühne regeln sich auf 60 Bilder/s, die Oberfläche bleibt scharf; `adb logcat -s Probe` zeigt alle
fünf Sekunden `PERF fps= cpu= scale= shadow=`.

**Hintergrund und Wiederkehr.** Beim Verlassen wird das laufende Spiel im Platz `resume` gesichert. Beendet Android
die App oder geht der Grafikkontext verloren, geht es dort weiter; „Fortsetzen“ im Startmenü kennt diesen Stand auch.

Es fehlen: Vorschaubilder der Spielstände, Ton bei der Sprachwiederholung im Verlauf, Video. Die übrigen Screens
haben Desktop-Maße, ihre Knöpfe sind auf dem Telefon klein. Ein Farbwert in einem Übergang braucht Anführungszeichen (`fade(1.0, "#ff0000")`), sonst liest der Parser ab
`#` einen Kommentar.

## Konsolen

Dafür gibt es keinen Build. `./gradlew buildTarget -Ptarget=<os-arch>` plant nur einen Cross-Build und erzeugt kein
lauffähiges Programm.

## Spiel exportieren

Im Studio über **Export** oder ohne Oberfläche mit `standalone-build <Projekt> <Ordner>`, siehe
[WERKZEUGE.md](WERKZEUGE.md). Die Startskripte erwarten `kagayaki-standalone.jar` daneben: Baue sie mit
`packageStandalone` und kopiere sie unter diesem Namen dorthin.

## Spiel als JAR exportieren (optional, nur Desktop)

Standard bleibt `game.vpak`. Beide Fassungen lesen und schreiben dieselben Spielstände (`saves/`).

```bash
./gradlew transformJava -PkagayakiProject=meinspiel          # nur ansehen: build/generated/vjava/
./gradlew exportGame -PkagayakiProject=meinspiel             # game.vpak (Standard)
./gradlew exportGame -PkagayakiProject=meinspiel -Pexport=jar -Pobfuscate -PencryptStrings
```

Ausgabe: `build/export/` (ändern mit `-PoutputDir=`). Mit dem Gradle-Plugin heißen die Aufgaben gleich;
das Laufzeit-JAR wird dort mit `-PstandaloneJar=<datei>` beigelegt.

- `-Pexport=jar`: `game.jar` enthält die Skripte und `@->{ }<<`-Blöcke als Klassen, `project.vjava.json`, `assets/`
  und `tl/`, aber keine `.vjava`-Dateien. Beim Spieler reicht eine Java-21-Laufzeit, kein JDK.
  `vpakEncryptionKey` gilt hier nicht.
- `-Pobfuscate`: benennt Klassen, Methoden und Felder um und entfernt Zeilennummern und Variablennamen. Die
  Zuordnung steht neben dem Ausgabeordner (`export-mapping.txt`) und wird nicht ausgeliefert. Schwächer als
  ProGuard: kein Entfernen ungenutzten Codes, Ablauf und Texte bleiben erkennbar.
  Namen behalten: Typen aus Java-Blöcken samt Mitgliedern (sie stehen in Spielständen), `@Keep`, `@VJava`-Methoden,
  `@Save`-Felder, Record- und Enum-Zugriffe und alles, was Engine- oder JDK-Methoden überschreibt. Neue Namen
  hängen nur vom alten Namen ab und bleiben über Builds gleich. Wer Objekte eigener Klassen in Spielständen
  zwischen `.vpak` und JAR tauschen will, markiert die Klasse mit `@Keep`.
- `-PencryptStrings`: Texte aus den Skripten und Dateien unter `tl/` liegen verschlüsselt im JAR. Der Schlüssel
  steckt im Spiel: das verhindert Mitlesen mit einem Editor, mehr nicht. Texte **in** Java-Blöcken und in
  `assets/` bleiben lesbar.
