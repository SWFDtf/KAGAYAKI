# experiments/android-native

Probebau (Messung, kein Produktcode): native Android-App (GLES 3.0, minSdk 29, ohne NDK und ohne LWJGL), die
`demo/project` mit der unveraenderten Engine ausfuehrt. Nicht Teil des Hauptbuilds.

Bauen (JDK 21, `ANDROID_HOME` gesetzt): `./gradlew jar`, dann
`./gradlew -p experiments/android-native assembleDebug`.
Intent-Extras: `--ei autoplay N` (N Schritte), `--ez probe true` (Klassen-Selbsttest, Logcat-Tag `Probe`).

| Typ | Aufgabe |
| --- | --- |
| `MainActivity` | Assets entpacken, Skript starten, Sprite und Dialogzeile, Tippen = weiter |
| `SpriteRenderer` | ein texturiertes Rechteck mit GLES 3.0 |
| `EngineProbe` | jede Engine-Klasse auf ART laden, gezielte Aufrufe (Records, Compiler, Speichern) |
| `ScriptDriver` | Skript schrittweise ausfuehren, gleich auf JDK und ART |
| `Precompile` | Desktop-Vorstufe: `@->{}<<`-Bloecke kompilieren, Assets und Referenz-Dialogfolge erzeugen |

## Messergebnis (2026-12-24, Geraet mit API 37)

- Skript laeuft mit vorkompilierten Bloecken (`JavaBlockCompiler.loadFromBytecode`, Klassen im Dex) bis zur ersten
  Ueberschreitung von `ConditionEvaluator.isRestrictedClass` (`java.lang.Module` fehlt).
- 66 von 6996 Klassen scheitern beim Laden: JDK-APIs 28, Regex 14, LWJGL 9, nicht mitgepackte Bibliotheken 2,
  `VJavaCallSites` 1 (Zahlen auf oberste Klassen bezogen, 53 verschiedene).
- `quickSave`/`quickLoad` scheitert: `Field.trySetAccessible` fehlt in ART.
- Statisch gegen API 29 (nicht auf einem API-29-Geraet getestet): 603 Klassen rufen neuere APIs auf, 32 davon in der
  Skript-Huelle (`Path.of` ab 34, `Stream.toList` ab 34). Noetig: Core Library Desugaring
  (`com.android.tools:desugar_jdk_libs`, noch nicht genehmigt) oder Code-Anpassung.
