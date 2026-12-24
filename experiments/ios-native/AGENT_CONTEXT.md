# experiments/ios-native

Die unveraenderte Engine als GraalVM Native Image (statisch gelinkt) in einer iOS-App mit OpenGL ES 3.0, UIKit
und AVFoundation. **Inoffizieller Weg** (GraalVM CE kennt iOS nicht); nicht Teil von `build`/`check`.

Bauen (macOS arm64, Xcode, GraalVM CE 25):
`./gradlew buildIosNative -PmobileProject=<vJava-Ordner> -PgraalvmHome=<Home>` (`gradle/ios-native.gradle`),
Ergebnis in `build/ios-native/`. `build.sh` wird nur von Gradle aufgerufen.

Bedienung: Tippen = weiter; Menueoptionen, "Text eingeben" und "Pause" (Weiter, Speichern, Laden, Neustart) sind
UIKit-Knoepfe in der Safe-Area. Startargument `--steps N` spielt N Autoplay-Schritte. Die Zeilen `KG LINE ...` im
Log sind mit `build/ios-native/gen/reference.txt` vergleichbar (nur mit `--steps`); `KG SAVED`/`KG LOADED` listen
die Variablen.

| Typ | Aufgabe |
| --- | --- |
| `Bridge` | `@CEntryPoint`s (Start, Schritt, Wahl, Eingabe, Speichern, Laden, Neustart, Ansicht, Ton); `main` fuer die Agentenlaeufe |
| `src/host/main.m` | UIKit-Szene, `GLKView` (Buehne), Overlays, `AVAudioPlayer` je Kanal, Lebenszyklus |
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
6. Die Heap-Adressraum-Reservierung der SVM kann auf echten Geraeten scheitern (dann `graal_create_isolate`
   ungleich 0; ggf. `-R:ReservedAddressSpaceSize` setzen oder Entitlement `extended-virtual-addressing`, das eine
   kostenlose Apple-ID nicht bekommt). Nicht geprueft.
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
- Per XCUITest (Testprojekt nicht eingecheckt): Laden ohne Spielstand, Menuewahl (nicht die erste Option),
  Texteingabe mit Umlauten, Speichern, App beenden, Laden, Neustart, Home und zurueck; an der Demo und an einem
  zweiten Projekt (Hochformat 720x1280, eigene Java-Typen, Block nur hinter der fuenften Option).
- Ton: nur per Log (`playing=1`, Pause/weiter), nicht gehoert. Nur WAV.
- Geraet (`ios`): nur gebaut und gelinkt, unsigniert, nie ausgefuehrt.
- Fehlt: Rich-Text, Drehung/Zuschnitt, `LayeredImage`, Uebergaenge, NVL-Seiten, Bewegungen, Spielstandplaetze,
  Rollback, Verlauf.
