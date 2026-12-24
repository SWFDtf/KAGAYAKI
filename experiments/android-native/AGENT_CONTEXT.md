# experiments/android-native

Native Android-App, erste 2D-Stufe (GLES 3.0, minSdk 29, nur `android.*`, ohne NDK und LWJGL). Sie fuehrt
`demo/project` mit der unveraenderten Engine aus. Eigener Gradle-Build, nicht Teil des Hauptbuilds.

Bauen (JDK 21, `ANDROID_HOME` gesetzt): `./gradlew jar`, dann
`./gradlew -p experiments/android-native assembleDebug`.

Intent-Extras: `--ez testszene true` (feste Szene ohne Engine), `--ei autoplay N` (N Schritte),
`--ez probe true` (Klassen-Selbsttest). Logcat-Tag `Probe`.

| Typ | Aufgabe |
| --- | --- |
| `MainActivity` | Fenster, Safe-Area, Touch, Lebenszyklus, Assets entpacken |
| `GameRenderer` | GL-Thread: Hintergrund (bildschirmfuellend), Sprites, Textkasten, Menue, Treffertest |
| `TextPanel` | Text mit Umbruch (`StaticLayout`) als Bild |
| `Game` | Schnittstelle Spiel zu Darstellung (Schnappschuss in 1920x1080) |
| `ScriptGame` | Engine-Sitzung als `Game` |
| `TestGame` | feste Pruefszene |
| `ScriptDriver` | Skript schrittweise ausfuehren, gleich auf JDK und ART |
| `EngineProbe` | jede Engine-Klasse auf ART laden, gezielte Aufrufe |
| `Precompile` | Desktop-Vorstufe: `@->{}<<`-Bloecke kompilieren, Assets und Referenz-Dialogfolge erzeugen |

Regeln: Spiel und Texturen gehoeren dem GL-Thread (Eingaben per `queueEvent`). Nach Kontextverlust werden
Texturen aus Dateien bzw. behaltenen Bildern neu erzeugt.

Fehlt noch: Zuschnitt und Spiegeln von Sprites, Textkasten waehrend Pausen, Zustand ueber Zurueck/Neustart, Ton, Uebergaenge und Farbeffekte, Texteingabe (Tippen uebernimmt die Vorgabe), Speichern und
Prozess-Neustart, Stil/Farben innerhalb einer Zeile, Ruby ueber der Zeile, Pause-Menue, frei waehlbares Projekt.

## Stand (2026-12-24, Emulator API 29 und 36)

- Testszene: Darstellung, Umbruch, Menue (gesperrte Option), Kontextneuaufbau, Ausschnitt in beiden Querlagen (36).
- Skript mit unveraenderter Engine: stoppt auf beiden beim Projektlesen (`Files.readString` fehlt).
- Skript mit Wegwerf-Kopie der Engine (nur ersetzt: `Files.readString/writeString`, `Path.of`, `Stream.toList`,
  `Module` in `ConditionEvaluator`): die ersten 37 Zeilen gleichen dem JDK, Menuewahl wirkt.

## Messergebnis Probebau (2026-12-24, Geraet mit API 37)

- 66 von 6996 Klassen scheitern beim Laden: JDK-APIs 28, Regex 14, LWJGL 9, nicht mitgepackte Bibliotheken 2,
  `VJavaCallSites` 1 (Zahlen auf oberste Klassen bezogen, 53 verschiedene).
- `quickSave`/`quickLoad` scheitert: `Field.trySetAccessible` fehlt in ART.
- Statisch gegen API 29: 603 Klassen rufen neuere APIs auf, 32 davon in der Skript-Huelle. Noetig: Core Library
  Desugaring (`com.android.tools:desugar_jdk_libs`, noch nicht genehmigt) oder Code-Anpassung.
