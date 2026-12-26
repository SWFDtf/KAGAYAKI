# experiments/android-native

Native Android-App (GLES 3.0, minSdk 29, nur `android.*`, ohne NDK und LWJGL) fuer beliebige vJava-Projekte mit der
unveraenderten Engine. Eigener Gradle-Build, gestartet vom Hauptbuild:
`./gradlew buildAndroidNative [-PmobileProject=<Ordner>] [-PkgReference]` (`gradle/android-native.gradle`; Manifest,
Name, Icons und App-ID schreibt `de.swfdtf.tools.AndroidNativeGenerator`). `experiments/ios-native` nutzt
`Precompile` und `ScriptDriver` mit.

Gezeichnet und bedient wird das Desktop-Spiel selbst: `ui.GameRuntimeCoordinator` mit allen Screens auf
`graphics.RenderPipeline2D`. Unter `src/main/java/org/lwjgl/` liegt ein kleiner Ersatz der benutzten LWJGL-Methoden
(GL nach `GLES30`, stb nach `BitmapFactory`/`Paint`). `build.gradle` schreibt beim Bauen Aufrufe der Engine um, die
Android nicht kennt oder die hier anders laufen muessen (Klasse `Compat`): JDK-Methoden nach API 29, `StackWalker`,
Ton je Speicherplatz, Musikraum, der bildschirmfuellende Hintergrund und der Clip in `TextInput`/`VpGrid` (beides
Fehler auch am Desktop). Die App laeuft immer im Querformat.

Bedienung: Startmenue mit drei grossen Eintraegen je Seite und Pfeilen, grosse Schnellleiste unten mittig
(`$ quick_menu = false` blendet sie aus, `$ textbox_quick_menu = true` zeigt die Zweitleiste im Dialogkasten),
Zurueck wie Esc. Spielstaende liegen in `files/project/saves`, je Platz mit einer Begleitdatei `.audio`.

Intent-Extras (nur Debug-Build): `--ei autoplay N` (N Schritte, endet am Skriptende), `--ez save true` (danach
Schnellspeichern), `--ez load true` (vorher Schnellladen), `--ez losecontext true` (Pausieren verliert den
GL-Kontext), `--ez probe true` (Selbsttest: Klassen, Sandbox,
Speicher-Codec). Logcat-Tag `Probe`; die Desktop-Referenz (`-PkgReference`) liegt in
`build/android-native/inner/gen/reference.txt` im Repo-Stamm.

| Typ | Aufgabe |
| --- | --- |
| `MainActivity` | Fenster, Touch, Zurueck, Eingabedialog, Lebenszyklus, Assets entpacken |
| `DesktopHost` | Hauptschleife des Desktop-Spiels im GL-Thread, Eingaben an den `InputManager` |
| `TouchRouter` (+ `Sample`, `Mouse`) | Je Finger beim Aufsetzen: 3D-Buehne (mehrere) oder Maus der Oberflaeche |
| `AndroidGamepad` | Controller als GLFW-Gamepad im Slot 0 |
| `MobileLayout` | Startmenue und Schnellleiste fuer Finger anordnen |
| `Compat` | Ziele der beim Bauen umgeschriebenen Aufrufe |
| `AndroidAudio` | `ScriptRuntime.AudioBridge` mit `MediaPlayer`, ein Spieler je Kanal |
| `ScriptDriver` | Skript schrittweise ausfuehren und Zustand ausgeben, gleich auf JDK und ART |
| `EngineProbe` | jede Engine-Klasse auf ART laden, Sandbox-Angriffe, Records, Speichern |
| `SaveTypes` | Records und unveraenderliche Klasse fuer den Speicher-Codec |
| `Precompile` | Desktop-Vorstufe: `@->{}<<`-Bloecke kompilieren, Assets und Referenz-Dialogfolge erzeugen |
| `org.lwjgl.*` | Ersatz fuer `GL*`, `STB*`, `MemoryStack`, `MemoryUtil`, `GLFW.glfwGetGamepadName` |

Regeln: Das Spiel gehoert dem GL-Thread (Eingaben per `queueEvent`, ein Maus-/Tastenwechsel je Bild). Geht der
GL-Kontext verloren, startet die Activity neu und laedt den beim Pausieren gesicherten Platz `resume` (ebenso nach
Prozessende). Neue LWJGL-Aufrufe der Engine brauchen hier ein Gegenstueck, sonst
scheitert erst die Ausfuehrung.

3D: Die Buehne zeichnet die Engine selbst (`Stage3DBackdrop` ueber den GL-Ersatz, Shaderkopf in `GL20`). Beim Laufen
legt `MobileLayout` Knoepfe fuer Aktion, Kamera, Speichern und Menue an; `Stage3DQuality` haelt 60 Bilder/s. JDK-
Methoden in neu benutzten Engine-Klassen muessen gegen das APK geprueft werden (`dexdump -d`): D8 ersetzt vieles,
`ByteBuffer.slice(int,int)` zum Beispiel nicht.

Fehlt noch: Vorschaubilder der Slots (der Desktop-Speicherweg erzeugt keine), Ton in Verlauf-Wiederholung, Video.
Die uebrigen Screens haben Desktop-Groesse (kleine Knoepfe auf dem Telefon).

## Stand 3D (2026-12-25, Emulator API 29 und 36)

`3d-dem` (beide Kameras, Touch, Gespraech, Speicherplatz, Kontextverlust, Prozessende) und ein Netz-Projekt (`.obj`,
`.glb`, `world3d.collision = mesh`). Nicht auf einem echten Geraet gemessen; Controller nur mit eingespielten Tasten,
Analogsticks und zwei Finger gleichzeitig nur in JVM-Tests der Engine.

## Stand (2026-12-24, Emulator API 29 und 36, ohne Desugaring-Bibliothek)

- `demo/project` per Autoplay 79 Zeilen wie auf dem JDK; ein frisch erzeugtes Projekt (STARTER, hochkant angelegt) mit
  Uebergaengen, Speicherplaetzen und Ton nach dem Laden, auch nach Prozessende.
- Auf ART weiterhin nicht nutzbar: Kompilieren zur Laufzeit (`javax.tools`), `AstJsonSerializer`/
  `CompiledScriptBundle` (Record-Komponenten), `VJavaCallSites`, `CowArena`, `KStateV2Codec` und `InputTape`
  (`CRC32C`), Textur-Lecksuche (`StackWalker`), `ATLTransform`-Zufallswahl (`RandomGenerator`), Teile von Audio,
  Grafik und Werkzeugen (Regex, fehlende JDK-APIs, LWJGL).
- ART nutzt ICU-Regex: `\w`, `\d`, `\s` sind dort Unicode-weit, auf dem JDK nur ASCII.
- Die Sandbox weist Thread, ClassLoader, File, private JDK-Felder, Android-Typen und Plattformklassen im
  Spielstand ab (Messung API 29).

## Eigene `.java`-Dateien

`Precompile` uebersetzt sie beim App-Bau (Sperre wird dabei geprueft) und legt die Klassen in `blocks.jar`, die
Namen ans Ende von `blocks.bin`; `ScriptDriver.installOwnClasses` setzt sie mit `GameCode.fromClasses`.
Quelltext und `lib/` kommen nicht in die App; `lib/*.jar` (nur `fullAccess`) wird mit uebersetzt.
