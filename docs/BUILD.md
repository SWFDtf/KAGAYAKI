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
Projekt gibst du mit `-PwebProject=<Ordner>` an.

Die Seite muss über HTTP ausgeliefert werden, ein Öffnen als Datei reicht nicht. Lokal zum Ausprobieren:

```bash
python3 -m http.server 8000 --bind 127.0.0.1 --directory build/web/demo-vn
```

Danach `http://127.0.0.1:8000` öffnen. Der Browser muss WebAssembly GC unterstützen.

`./gradlew webTest` prüft in Chromium, Firefox und WebKit über Playwright (auf CI übersprungen). Google Chrome und
Safari selbst werden nicht getestet.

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

Braucht macOS auf Apple Silicon, Xcode mit iOS-SDK und GraalVM CE 25 (nicht Teil des Repositorys).

```bash
./gradlew buildIosNative -PmobileProject=demo/project -PgraalvmHome=<GraalVM>/Contents/Home
# oder GRAALVM_HOME statt -PgraalvmHome
```

In `build/ios-native/` liegen danach `ios-simulator/KagayakiGame.app` und `ios/KagayakiGame.app` (Gerät,
unsigniert, nie ausgeführt). Name, Version, App-Kennung und `audio_session` wie bei `buildIos`. Die native App läuft
immer im Querformat; `orientation` wird nicht ausgewertet, und ein Projekt mit hochkanter Bühne bekommt 1920x1080.

```bash
xcrun simctl install booted build/ios-native/ios-simulator/KagayakiGame.app
xcrun simctl launch --console-pty booted <App-Kennung>
```

- Bedienung wie am Desktop: Hauptmenü, Speicherplätze (fünf Seiten, Schnell- und Auto-Stände), Einstellungen,
  Verlauf, Schnellleiste und die übrigen Fenster sind dieselben Java-Screens aus `de.swfdtf.ui`; der iOS-Teil
  zeichnet sie nur. Spielstände bleiben bei Updates mit derselben App-Kennung erhalten.
- Mobil angepasst: Das Hauptmenü zeigt je Seite drei große Knöpfe mit Pfeilen. Die Schnellleiste unten mittig ist
  fingergroß. Der Knopf „Menü“ oben rechts ersetzt die Escape-Taste.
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

"UI Text Scale" vergrößert Schrift, Menü-, Leisten- und Auswahlknöpfe und den Dialogkasten.
Während eines Spiels öffnet "Menü" (untere Leiste, oben rechts) das Hauptmenü; "Weiterspielen" führt zurück.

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

### Nativer Android-Stand (Versuch)

`experiments/android-native/` zeichnet ohne WebView mit OpenGL ES 3.0 und nutzt die unveränderte Skript-Laufzeit
der Engine. Er spielt die Demo, ist aber noch kein Export für eigene Projekte.

```bash
ANDROID_HOME=~/Library/Android/sdk ./gradlew -p experiments/android-native assembleDebug
```

## Konsolen

Dafür gibt es keinen Build. `./gradlew buildTarget -Ptarget=<os-arch>` plant nur einen Cross-Build und erzeugt kein
lauffähiges Programm.

## Spiel exportieren

Im Studio über **Export** oder ohne Oberfläche mit `standalone-build <Projekt> <Ordner>`, siehe
[WERKZEUGE.md](WERKZEUGE.md). Die Startskripte erwarten `kagayaki-standalone.jar` daneben: Baue sie mit
`packageStandalone` und kopiere sie unter diesem Namen dorthin.
