# experiments/android-native

Native Android-App, erste 2D-Stufe (GLES 3.0, minSdk 29, nur `android.*`, ohne NDK und LWJGL). Sie fuehrt
`demo/project` mit der unveraenderten Engine aus. Eigener Gradle-Build, nicht Teil des Hauptbuilds.

Bauen (JDK 21, `ANDROID_HOME` gesetzt): `./gradlew jar`, dann
`./gradlew -p experiments/android-native assembleDebug`.

Bedienung: Tippen = weiter, Tippen bei `input` oeffnet den Eingabedialog, Menueknopf oben rechts oder Zurueck
oeffnet Weiter / Speichern / Laden / Neustart / Beenden.

Intent-Extras: `--ez testszene true` (feste Szene ohne Engine), `--ei autoplay N` (N Schritte, endet am
Skriptende), `--ez save true` (danach Schnellspeichern), `--ez load true` (vorher Schnellladen),
`--ez probe true` (Selbsttest: Klassen, Sandbox, Speicher-Codec). Logcat-Tag `Probe`; die Desktop-Referenz liegt
in `build/gen/reference.txt`.

| Typ | Aufgabe |
| --- | --- |
| `MainActivity` | Fenster, Safe-Area, Touch, Zurueck, Eingabedialog, Lebenszyklus, Assets entpacken |
| `GameRenderer` | GL-Thread: Hintergrund (bildschirmfuellend), Sprites, Textkasten, Menue, Treffertest |
| `TextPanel` | Text mit Umbruch (`StaticLayout`) als Bild |
| `Game` | Schnittstelle Spiel zu Darstellung (Schnappschuss in 1920x1080) |
| `ScriptGame` | Engine-Sitzung als `Game` |
| `PauseMenu` | Speichern, Laden, Neustart, Beenden ueber dem Spiel |
| `AndroidAudio` | `ScriptRuntime.AudioBridge` mit `MediaPlayer`, ein Spieler je Kanal |
| `TestGame` | feste Pruefszene |
| `ScriptDriver` | Skript schrittweise ausfuehren und Zustand ausgeben, gleich auf JDK und ART |
| `EngineProbe` | jede Engine-Klasse auf ART laden, Sandbox-Angriffe, Records, Speichern |
| `SaveTypes` | Records und unveraenderliche Klasse fuer den Speicher-Codec |
| `Precompile` | Desktop-Vorstufe: `@->{}<<`-Bloecke kompilieren, Assets und Referenz-Dialogfolge erzeugen |

Regeln: Spiel und Texturen gehoeren dem GL-Thread (Eingaben per `queueEvent`). Nach Kontextverlust werden
Texturen aus Dateien bzw. behaltenen Bildern neu erzeugt.

Fehlt noch: Uebergaenge und Farbeffekte, Zuschnitt und Spiegeln von Sprites, Stil/Farben innerhalb einer Zeile,
Ruby ueber der Zeile, Speicherplaetze ausser dem Schnellspielstand, Ton nach dem Laden wiederherstellen,
Wiederaufnahme nach Prozessende ohne Speichern, frei waehlbares Projekt. Der Speichercodec der Engine schreibt
laufende Bewegungen (`follow`) nicht mit: nach dem Laden steht die Figur still.

## Stand (2026-12-24, Emulator API 29 und 36, ohne Desugaring-Bibliothek)

- `demo/project` laeuft bis zum Ende: per Autoplay 79 Zeilen wie auf dem JDK, per Touch (mit Eingabedialog) bis
  `[ENDED]`.
- Speichern, Laden (auch nach Prozessende), Neustart und Beenden ueber das Pausenmenue; Zustand (38 Variablen)
  nach `--ez save` und `--ez load` gleich. Ton spielt und pausiert im Menue und im Hintergrund.
- Auf ART weiterhin nicht nutzbar: Kompilieren zur Laufzeit (`javax.tools`), `AstJsonSerializer`/
  `CompiledScriptBundle` (Record-Komponenten), `VJavaCallSites`, `CowArena`, `KStateV2Codec` und `InputTape`
  (`CRC32C`), Textur-Lecksuche (`StackWalker`), `ATLTransform`-Zufallswahl (`RandomGenerator`), Teile von Audio,
  Grafik und Werkzeugen (Regex, fehlende JDK-APIs, LWJGL).
- ART nutzt ICU-Regex: `\w`, `\d`, `\s` sind dort Unicode-weit, auf dem JDK nur ASCII.
- Die Sandbox weist Thread, ClassLoader, File, private JDK-Felder, Android-Typen und Plattformklassen im
  Spielstand ab (Messung API 29).
