# experiments/android-native

Native Android-App (GLES 3.0, minSdk 29, nur `android.*`, ohne NDK und LWJGL) fuer beliebige vJava-Projekte mit der
unveraenderten Engine. Eigener Gradle-Build, gestartet vom Hauptbuild:
`./gradlew buildAndroidNative [-PmobileProject=<Ordner>] [-PkgReference]` (`gradle/android-native.gradle`; Manifest,
Name, Icons und App-ID schreibt `de.swfdtf.tools.AndroidNativeGenerator`). `experiments/ios-native` nutzt
`Precompile` und `ScriptDriver` mit.

Bedienung: Tippen = weiter, Tippen bei `input` oeffnet den Eingabedialog, Menueknopf oben rechts oder Zurueck
oeffnet Weiter / Speichern / Laden / Neustart / Beenden. Spielstaende liegen in `files/saves`, je Platz mit einer
Begleitdatei `.audio` (der Spielstand der Engine kennt die Kanaele nicht).

Intent-Extras (nur Debug-Build): `--ez testszene true` (feste Szene ohne Engine), `--ei autoplay N` (N Schritte, endet am
Skriptende), `--ez save true` (danach Schnellspeichern), `--ez load true` (vorher Schnellladen),
`--ez probe true` (Selbsttest: Klassen, Sandbox, Speicher-Codec). Logcat-Tag `Probe`; die Desktop-Referenz (`-PkgReference`)
liegt in `build/android-native/inner/gen/reference.txt` im Repo-Stamm.

| Typ | Aufgabe |
| --- | --- |
| `MainActivity` | Fenster, Safe-Area, Touch, Zurueck, Eingabedialog, Lebenszyklus, Assets entpacken |
| `GameRenderer` | GL-Thread: Hintergrund (bildschirmfuellend), Sprites, Textkasten, Menue, Treffertest |
| `TextPanel` | Text mit Umbruch (`StaticLayout`) als Bild |
| `Game` | Schnittstelle Spiel zu Darstellung (Schnappschuss der Buehne) |
| `ScriptGame` | Engine-Sitzung als `Game` |
| `PauseMenu` | Speicherplaetze, Laden, Neustart, Beenden ueber dem Spiel |
| `Saves` | Speicherplaetze der Engine plus Ton-Begleitdatei |
| `Fades` | Zeitverlauf der `with`-Uebergaenge (`TransitionManager` ohne GL) |
| `Compositor` | Ueberblenden in Framebuffern mit dem Shader der Desktop-Engine |
| `AndroidAudio` | `ScriptRuntime.AudioBridge` mit `MediaPlayer`, ein Spieler je Kanal |
| `TestGame` | feste Pruefszene |
| `ScriptDriver` | Skript schrittweise ausfuehren und Zustand ausgeben, gleich auf JDK und ART |
| `EngineProbe` | jede Engine-Klasse auf ART laden, Sandbox-Angriffe, Records, Speichern |
| `SaveTypes` | Records und unveraenderliche Klasse fuer den Speicher-Codec |
| `TransitionExport` | Desktop-Vorstufe: Ueberblend-Shader und Modusnummern der Engine in die Assets |
| `Precompile` | Desktop-Vorstufe: `@->{}<<`-Bloecke kompilieren, Assets und Referenz-Dialogfolge erzeugen |

Regeln: Spiel und Texturen gehoeren dem GL-Thread (Eingaben per `queueEvent`). Nach Kontextverlust werden
Texturen aus Dateien bzw. behaltenen Bildern neu erzeugt.

Fehlt noch: Farbeffekte und Weichzeichner, Stil/Farben innerhalb einer Zeile, Ruby ueber der Zeile, `screen`-Bloecke,
3D, Wiederaufnahme nach Prozessende ohne Speichern. Der Speichercodec der Engine schreibt laufende Bewegungen
(`follow`) nicht mit: nach dem Laden steht die Figur still.

## Stand (2026-12-24, Emulator API 29 und 36, ohne Desugaring-Bibliothek)

- `demo/project` per Autoplay 79 Zeilen wie auf dem JDK; ein frisch erzeugtes Projekt (STARTER, Hochformat) mit
  Uebergaengen, Speicherplaetzen und Ton nach dem Laden, auch nach Prozessende.
- Auf ART weiterhin nicht nutzbar: Kompilieren zur Laufzeit (`javax.tools`), `AstJsonSerializer`/
  `CompiledScriptBundle` (Record-Komponenten), `VJavaCallSites`, `CowArena`, `KStateV2Codec` und `InputTape`
  (`CRC32C`), Textur-Lecksuche (`StackWalker`), `ATLTransform`-Zufallswahl (`RandomGenerator`), Teile von Audio,
  Grafik und Werkzeugen (Regex, fehlende JDK-APIs, LWJGL).
- ART nutzt ICU-Regex: `\w`, `\d`, `\s` sind dort Unicode-weit, auf dem JDK nur ASCII.
- Die Sandbox weist Thread, ClassLoader, File, private JDK-Felder, Android-Typen und Plattformklassen im
  Spielstand ab (Messung API 29).
