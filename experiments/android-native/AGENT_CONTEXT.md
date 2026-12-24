# experiments/android-native

Probebau (Messung, kein Produktcode): native Android-App (GLES 3.0, minSdk 29, ohne NDK und ohne LWJGL), die
`demo/project` mit der unveraenderten Engine ausfuehrt. Nicht Teil des Hauptbuilds.

Bauen (JDK 21, `ANDROID_HOME` gesetzt): `./gradlew jar`, dann
`./gradlew -p experiments/android-native assembleDebug`.
Intent-Extras: `--ei autoplay N` (N Schritte, endet am Skriptende), `--ez save true` (danach Schnellspeichern),
`--ez load true` (vorher Schnellladen), `--ez probe true` (Selbsttest: Klassen, Sandbox, Speicher-Codec).
Logcat-Tag `Probe`; die Desktop-Referenz liegt in `build/gen/reference.txt`.

| Typ | Aufgabe |
| --- | --- |
| `MainActivity` | Assets entpacken, Skript starten, Sprite und Dialogzeile, Tippen = weiter |
| `SpriteRenderer` | ein texturiertes Rechteck mit GLES 3.0 |
| `EngineProbe` | jede Engine-Klasse auf ART laden, Sandbox-Angriffe, Records, Speichern |
| `SaveTypes` | Records und unveraenderliche Klasse fuer den Speicher-Codec |
| `ScriptDriver` | Skript schrittweise ausfuehren und Zustand ausgeben, gleich auf JDK und ART |
| `Precompile` | Desktop-Vorstufe: `@->{}<<`-Bloecke kompilieren, Assets und Referenz-Dialogfolge erzeugen |

## Messergebnis (2026-12-24, Emulator API 29, ohne Desugaring-Bibliothek)

- `demo/project` laeuft bis zum Ende (79 Zeilen, identisch mit dem Desktop).
- Schnellspeichern mit eigenen Typen der Bloecke, Prozess beendet, Schnellladen: Zustand identisch, Rest identisch.
- Die Sandbox weist Thread, ClassLoader, File, private JDK-Felder, Android-Typen und Plattformklassen im Spielstand ab.
- Auf ART weiterhin nicht nutzbar: Kompilieren zur Laufzeit (`javax.tools`), `AstJsonSerializer`/`CompiledScriptBundle`
  (Record-Komponenten), `VJavaCallSites`, `CowArena`, `KStateV2Codec` und `InputTape` (`CRC32C`), Textur-Lecksuche (`StackWalker`), `ATLTransform`-Zufallswahl
  (`RandomGenerator`), Teile von Audio, Grafik und Werkzeugen (Regex, fehlende JDK-APIs, LWJGL).
- ART nutzt ICU-Regex: `\w`, `\d`, `\s` sind dort Unicode-weit, auf dem JDK nur ASCII.
