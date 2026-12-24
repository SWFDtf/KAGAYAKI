# experiments/ios-native

Probebau: die unveraenderte Engine als GraalVM Native Image (statisch gelinkt) in einer iOS-App mit
OpenGL ES 3.0. Kein Teil des Hauptbuilds, **inoffizieller Weg** (GraalVM CE kennt iOS nicht).

Bauen (macOS arm64, Xcode, GraalVM CE 25, gson/joml/LWJGL-JARs im Gradle-Cache):
`./gradlew jar`, dann `GRAALVM_HOME=... experiments/ios-native/build.sh [ausgabe]`.
Starten: `simctl install <geraet> <ausgabe>/ios-simulator/KGProbe.app`, dann
`simctl launch --console-pty <geraet> io.github.swfdtf.iosprobe [--steps N]`.

Bedienung: Tippen = weiter; im Menue waehlt es die erste Option, bei `input` die Vorgabe. `--steps N` spielt N
Schritte ohne Tippen. Zeilen `LINE ...` auf stdout sind mit `<ausgabe>/gen/reference.txt` vergleichbar.

| Typ | Aufgabe |
| --- | --- |
| `Bridge` | `@CEntryPoint`s `kg_start`, `kg_step`, `kg_update`, `kg_view`; `main` fuer den Agentenlauf |
| `src/host/main.m` | UIKit-Szene, `GLKView`, Sprites und Textkasten in GLES 3.0, Tippen |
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
8. Reflection-Metadaten stammen aus einem Agentenlauf ueber `demo/project` (Autoplay, erste Menueoption).
   Andere Zweige, Speichern/Laden oder andere Projekte koennen weitere Eintraege brauchen.
9. `OpenGLES`/`GLKit` sind seit iOS 12 abgekuendigt; fuer mehr als die Probe ANGLE/Metal oder Metal.
10. App-Store-Pruefung mit umetikettierten Bibliotheken ist unbekannt.

## Stand (2026-12-24, Simulator iOS 18.3, Xcode 27.3, GraalVM CE 25.5.5)

- Simulator: GLES 3.0, Hintergrund, Sprites und Textkasten sichtbar; `--steps 200` liefert alle 79 Zeilen der
  JVM-Referenz.
- Geraet (`ios`): nur gebaut und gelinkt, unsigniert, nie ausgefuehrt.
- Nicht geprueft: Antippen mit dem Finger bzw. per Werkzeug (nur der Weg ueber `--steps`), Speichern/Laden,
  App-Wechsel.
- Fehlt: Ton, Menueauswahl, Texteingabe, Rich-Text, Drehung/Zuschnitt, `LayeredImage`, Uebergaenge,
  Speichern/Laden, Safe-Area.
