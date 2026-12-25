# experiments/ios-native

Die unveraenderte Engine als GraalVM Native Image (statisch gelinkt) in einer iOS-App mit OpenGL ES 3.0, UIKit
und AVFoundation. **Inoffizieller Weg** (GraalVM CE kennt iOS nicht); nicht Teil von `build`/`check`.

Bauen (macOS arm64, Xcode, GraalVM CE 25):
`./gradlew buildIosNative -PmobileProject=<vJava-Ordner> -PgraalvmHome=<Home>` (`gradle/ios-native.gradle`),
Ergebnis in `build/ios-native/`. `build.sh` wird nur von Gradle aufgerufen.

Oberflaeche: die Desktop-Screens (`de.swfdtf.ui`) laufen im Image; `UiExport` schreibt ihren Widgetbaum als
Zeichenliste, der Host zeichnet sie als UIKit-Ansichten in der Safe-Area und gibt Beruehrungen an den
`ScreenManager` zurueck. Menues gibt es im Host nicht; einzig der Knopf "Menü" ersetzt die Escape-Taste.
Die App ist fest im Querformat (Vorgabe des Nutzers), `orientation` aus `kagayaki.toml` gilt hier nicht; eine hochkante Buehne wird zu 1920x1080.
Startargument `--steps N` spielt N Autoplay-Schritte ohne Hauptmenue. Die Zeilen `KG LINE ...` im Log sind dann mit
`build/ios-native/gen/reference.txt` vergleichbar; beim Wechsel in den Hintergrund listet `KG STATE` die Variablen.

| Typ | Aufgabe |
| --- | --- |
| `Bridge` | `@CEntryPoint`s (Start, Takt, Beruehrung, Text, Ansicht, Ton); `main` fuer die Agentenlaeufe |
| `UiHost` | Sitzung und Screens, verdrahtet wie `GameRuntimeCoordinator` (bei Aenderungen dort nachziehen) |
| `MobileLayout` | Hauptmenue mit drei Eintraegen je Seite, fingergrosse Schnellleiste, angehobene Textbox |
| `UiExport` (`de.swfdtf.ui`) | Zeichenliste; bildet `renderSelf` der Widgets und Sprechblasen nach (neue Widgets hier ergaenzen) |
| `UiStage` (`de.swfdtf.ui`) | 3D-Verdrahtung: `Stage3DControls`, Fingerverteilung, `overlay_screen`, `{action:...}` |
| `IosGl3` | `graphics.stage3d.Gl3` ueber `@CFunction` nach `src/host/gl3.m` |
| `IosStage3DAssets` | Dateien wie am Desktop, Bilder dekodiert UIKit (kein STB) |
| `src/host/main.m` | UIKit-Szene, `GLKView` (Buehne), Finger, Zeichenliste, `AVAudioPlayer` je Kanal, Lebenszyklus |
| `src/host/gl3.m` | OpenGL-ES-3.0-Aufrufe und Bilddekoder; Unterteilung grosser Dreiecke im Simulator |
| `src/host/Info.plist` | Vorlage; Platzhalter fuellt `IosProjectGenerator --plist` aus dem Projekt |
| `retag.py` | setzt `LC_BUILD_VERSION` in Kopien der statischen macOS-Bibliotheken auf iOS bzw. Simulator |
| `build.sh` | Vorstufe, Agent, `native-image`, Umetikettieren, `libkagayaki.a`, App |

`Precompile` und `ScriptDriver` kommen aus `experiments/android-native`.

## Kniffe und Risiken

1. `native-image` baut eine macOS-dylib; verwendet wird nur deren Zwischendatei `libkg.o` (aus
   `-H:TempDirectory`). Das Verzeichnislayout dort ist nicht zugesichert.
2. `libkg.o` hat kein `LC_BUILD_VERSION`; `ld` nimmt die Zielplattform an (Warnung).
3. Die JDK-/SVM-Bibliotheken (`libjava`, `libnio`, `libnet`, `libzip`, `libjvm`, `libdarwin`,
   `liblibchelper`) sind gegen das macOS-SDK uebersetzt und nur umetikettiert. Gelinkt ohne Stubs; ein Pfad, der
   sich auf iOS anders verhaelt (Sandbox, fehlende Dienste, `Platform` = macOS, also `os.name`, Standardpfade),
   faellt erst zur Laufzeit auf.
4. `-Wl,-U,___darwin_check_fd_set_overflow` (aus der Linkzeile von `native-image`) laesst dieses Symbol offen.
5. `ld` verringert die Segmentausrichtung von 64 KiB auf 16 KiB (Warnung).
6. Die Heap-Adressraum-Reservierung der SVM scheitert auf echten Geraeten mit der Vorgabe (`graal_create_isolate`
   = 801). `main.m` begrenzt sie auf 1 GiB; auf einem iPad (10. Generation) damit gelaufen.
7. LWJGL: nur die Java-Typen liegen auf dem Image-Klassenpfad (`InputManager` hat Callback-Felder), ohne sie
   scheitert dessen Initialisierung. Keine nativen LWJGL-Bibliotheken.
8. Reflection-Metadaten: vier Agentenlaeufe (Menuewahl 1 bis 4, Speichern je Schritt, Laden in einer zweiten
   Sitzung; Laden in der laufenden Sitzung haelt den Lauf an derselben Stelle fest) plus feste Eintraege fuer alle
   Blockklassen und die Datensaetze des Spielstands (Liste in `build.sh`). Ein neuer Datentyp im Spielstand muss
   dort ergaenzt werden, sonst scheitert erst das Laden auf dem Geraet.
9. `OpenGLES`/`GLKit` sind seit iOS 12 abgekuendigt; fuer mehr als die Probe ANGLE/Metal oder Metal.
10. App-Store-Pruefung mit umetikettierten Bibliotheken ist unbekannt.

## Stand (2026-12-24, Simulator iPhone 16 / iOS 18.3, Xcode 27.3, GraalVM CE 25.5.5)

- Autoplay der Demo (`--steps 200`) liefert alle 79 Zeilen der JVM-Referenz.
- Per XCUITest (Testprojekt nicht eingecheckt), Demo: Blaettern im Hauptmenue, Einstellung aendern, Unterfenster
  oeffnen, Texteingabe mit Umlauten, Menuewahl, Speichern auf Seite 2 mit Ueberschreib-Dialog, Neustart der App,
  Fortsetzen, Laden, Loeschen, Beenden. Zweites Projekt (hochkant 720x1280, eigene Java-Typen, Block hinter der
  fuenften Option): Schnellspeichern, Fortsetzen, beide `quick_menu`-Schalter.
- Ton: nur per Log (`playing=1`, Pause/weiter), nicht gehoert. Nur WAV.
- Geraet (`ios`): nur gebaut und gelinkt, unsigniert, nie ausgefuehrt.
- Screens: nachgewiesen Hauptmenue, Speichern/Laden, Bestaetigung, Einstellungen, Verlauf, Schnellleiste, ADV, NVL,
  Menue, Eingabe. Nur geoeffnet: Galerie, Musikraum, Enden, Erfolge, Steuerung, Ueber. Registriert, ungeprueft:
  Codex, Kapitelwahl, Beziehungen, Zitatebuch.
- Fehlt: Stimmwiedergabe aus Verlauf und Musikraum, `template_save_screen`-Umhuellung, Credits-Ablauf,
  Rich-Text, Drehung/Zuschnitt, `LayeredImage`, Uebergaenge, Gamepad, Editor der Sprechblasen, fingergrosse Knoepfe in den Unterfenstern.
- "UI Text Scale" wirkt: `UiExport` skaliert jede Schrift, `MobileLayout.scale` laesst Menue-, Leisten- und
  Auswahlknoepfe sowie die Textbox mitwachsen (gedeckelt, damit alles auf 1920x1080 bleibt). Zu lange Zeilen in
  einzeiligen Feldern (Titel, Menue-Frage) werden verkleinert statt umbrochen; Knoepfe der Unterfenster wachsen nicht.
  Sonst ist `applyPreferencesToSubsystems` nicht gespiegelt: Legasthenie-Schrift, Farbsehen und Vorlesen wirken
  nicht.
- Waehrend eines Spiels: Knopf "Menü" in der unteren Leiste (und oben rechts, falls die Leiste aus ist) oeffnet das
  Hauptmenue; dessen erster Eintrag "Weiterspielen" fuehrt ohne Verlust zurueck.
- Hinter dem Hauptmenue steht das Spiel (kein `session.update`); jeder Weg ins Menue laeuft ueber `showMainMenu`.
- NVL-Absaetze bekommen eine aus der Zeichenzahl geschaetzte Hoehe (`MobileLayout.wrapNvl`), weil ohne
  Schriftmessung sonst jeder Absatz einzeilig ist.

## Stand 3D (2026-12-25, nur Simulator iPhone 16e / iOS 18.3)

Die Buehne zeichnet die unveraenderte Engine (`Stage3DBackdrop`, `Stage3DRenderer`) in den 16:9-Ausschnitt des
`GLKView`, die 2D-Ebenen und die UIKit-Ansichten liegen darueber. Gemessen wird mit `KG STAGE PERF` (alle 5 s).

- `3d-dem` per Simulator-Eingaben: beide Kameras, Stick und Wischen gleichzeitig, Antippen zum Hinlaufen und
  Ansprechen, Knopf "Aktion" und "Kamera", Sprechblasen, Auswahl, Karte, Speichern und Laden (auch in neuem
  Prozess), Beenden im Hintergrund mit Fortsetzen.
- `Apple Software Renderer` (Simulator) laesst grosse Dreiecke ganz oder teilweise aus. Beobachtet mit Schatten an,
  in den Vergleichslaeufen ohne Schatten nicht verlaesslich; Ursache nicht geklaert, der Desktop zeigt dasselbe Bild
  richtig. Umgehung nur fuer den Simulator: `gl3.m` unterteilt unbewegte Netze mit langen Kanten beim Hochladen.
  Sie ist nicht vollstaendig: nahe der Kamera fehlte einmal noch ein Keil Boden. Ob Geraete das brauchen, ist
  ungeprueft. glTF-/OBJ-Netze mit mehr als 36 Indizes bleiben unveraendert.
- `.obj` samt `world3d.collision = mesh` mit einer Wegwerfkopie von `3d-dem` geprueft (Wuerfel im Weg, Figur
  gleitet daran vorbei).
- `--steps` stellt keinen `resume`-Stand wieder her, damit der Referenzvergleich am Anfang beginnt.
- Die Agentenlaeufe springen beim Laufen jedes Label einmal an und zeichnen die Buehne gegen ein leeres `Gl3`.
- `Stage3DQuality` ignoriert Bildabstaende ueber 0,25 s: unter 4 Bilder/s regelt nichts.
- Fehlt: Controller, Debug-Ansicht (nur Studio), Echtgeraet.

## Eigene `.java`-Dateien

`Precompile` uebersetzt sie beim App-Bau (Sperre wird dabei geprueft) und legt die Klassen in `blocks.jar`, die
Namen ans Ende von `blocks.bin`; `ScriptDriver.installOwnClasses` setzt sie mit `GameCode.fromClasses`.
Quelltext und `lib/` kommen nicht in die App; `lib/*.jar` (nur `fullAccess`) wird mit uebersetzt.
`@Draw` und 2D-`@OnClick`: `UiStage.draw`/`press` (mit `GameDrawing` wie am Desktop), `UiExport` schreibt die
Befehlsliste (`J` gestrecktes Bild, `D` Linie). Ohne eigene Klassen aendert sich nichts.
