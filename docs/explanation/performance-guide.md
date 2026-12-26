# Leistung: Richtwerte und Gründe

Diese Seite sammelt nur Werte, die im Code, in `perf/` oder in den Messergebnissen des Projekts stehen, jeweils mit Quelle. Wo kein Wert gemessen wurde, steht das dabei.

## Womit du rechnen musst

Bei 60 Bildern pro Sekunde hast du für ein Bild 16,7 Millisekunden. In dieser Zeit laufen Skript, Java-Code und Zeichnen nacheinander auf einem Thread. Ein langsamer Teil verzögert also alles.

```mermaid
flowchart LR
    A["Eingabe"] --> B["feste Schritte zu 1/60 s"]
    B --> C["Bühne zeichnen"]
    C --> D["Oberfläche zeichnen"]
    D --> E["Nachbearbeitung und Anzeige"]
    E --> A
```

Dauert ein Bild länger, holt die Uhr die Schritte im nächsten Bild nach. Dann kostet die Simulation noch mehr Zeit. Damit das nicht eskaliert, gibt es Obergrenzen:

| Grenze | Wert | Quelle |
| :--- | :--- | :--- |
| Länge eines Schritts | 1/60 s | `GameClock` |
| höchste anerkannte Bildzeit | 0,25 s | `GameClock` |
| Schritte pro Bild | höchstens 15 | `GameClock` |
| Zielbildrate ohne VSync | 120 | `EngineConfig.DEFAULT_TARGET_FPS` |

VSync (Warten auf den Bildschirm) ist voreingestellt an. Schaltest du es mit `--no-vsync` aus, wartet die Engine aktiv auf den nächsten Bildzeitpunkt. Das lastet einen Prozessorkern aus und kostet auf Laptops Akku.

## Messwerte

Die Zahlen stammen von einem Mac mit ARM-Prozessor und Java 21. Auf deinem Rechner sind sie anders. Sie taugen zum Vergleichen der Teile untereinander, nicht als Zusage.

### Einzelne Arbeitsschritte

Quelle: [BENCHMARKS.md](../BENCHMARKS.md), gemessen mit Version 1.0.0.

| Schritt | Zeit je Aufruf | Umfang |
| :--- | ---: | :--- |
| Skript in Zeichen zerlegen (`VJavaLexer.tokenize`) | 6,758 µs | 15 Zeilen |
| Skript verstehen (`VJavaParser.parse`) | 23,622 µs | dasselbe Skript |
| 2D-Bewegung (`ObjectMotionController.update`) | 0,622 µs | ein Schritt |
| Szene durchlaufen (`SceneGraph.traverseOrdered`) | 3,043 µs | 100 Knoten |
| Text umbrechen (`StyledTextLayout.layout`) | 19,574 µs | ein Text |

### Vergleichswerte für Regressionen

Eine Regression ist eine unbeabsichtigte Verschlechterung. Quelle: `perf/baseline.json`, 8 Kerne, Schwelle 5 Prozent.

| Messung | Zeit | Speicher je Aufruf | Umfang |
| :--- | ---: | ---: | :--- |
| `lexer` | 69,93 µs | 140 464 B | 40-fach wiederholtes Skript |
| `textShaping` | 111,99 µs | 282 125 B | vier Absätze zu 352 Zeichen |
| `audioMixing` | 113,96 µs | 342 B | acht Blöcke zu 512 Samples |
| `batchBuild` | 40,70 µs | 0,1 B | 4096 Sprites, 8 Materialien |
| `ecsIteration` | 10,60 µs | 0,03 B | 20 000 Objekte |

`batchBuild` und `ecsIteration` messen Bibliotheksteile, die das normale Spiel nicht verwendet.

Quelle: `perf/parser-baseline.json`, Schwelle 10 Prozent.

| Messung | Durchsatz |
| :--- | ---: |
| `parse` | 1413 pro Sekunde |
| `lexer` | 4299 pro Sekunde |
| `incrementalReparse` | 8822 pro Sekunde |

**Was du daraus lernst:** Text ist der teuerste der gemessenen Schritte und erzeugt am meisten Speichermüll. Lies also in `@Draw` und `@EveryFrame` keinen langen Text neu zusammen, wenn er sich nicht ändert.

## Bilder

| Grenze | Wert | Quelle |
| :--- | :--- | :--- |
| Texturspeicher | 512 MiB | `TextureManager.DEFAULT_MEMORY_BUDGET_BYTES` |
| Uploads vorgeladener Bilder je Bild | 2 | `TextureManager.DEFAULT_MAX_UPLOADS_PER_FRAME` |
| Schriften-Textur | 512, wächst bis 4096 Pixel Kantenlänge | `FontAtlas` |

Ein Bild belegt im Speicher Breite × Höhe × 4 Byte, egal wie klein die Datei ist. Ein Hintergrund mit 1920 × 1080 braucht rund 7,9 MiB. In 512 MiB passen davon rechnerisch etwa 64. Ein Bild mit 3840 × 2160 braucht das Vierfache.

- Liefere Bilder in der Größe, in der sie auf der logischen Bühne erscheinen.
- Schneide leere Ränder von Figuren weg.
- Die Anweisung `preload` wird verstanden, hat im laufenden Spiel aber **keine Wirkung**. Die Engine schließt dafür nichts an. Aus Java kannst du `TextureManager.preloadAsync` selbst aufrufen und musst die Bilder dann mit `uploadPreloadedTextures` übernehmen.

Für Geräte mit wenig Speicher gibt es `LowMemoryProfile.MB_512`: Kantenlänge höchstens 1024, Texturspeicher 96 MiB, Tonspeicher 32 MiB. Die Engine wählt es nicht selbst. Du musst es vor dem Start als Dienst anmelden.

## Ton

Ogg-Dateien aus einem losen Ordner werden stückweise gelesen, je 4096 Samples (`OggVorbisStream`). In einem `.vpak` wird jede Ogg-Datei vollständig entschlüsselt. Eine Minute Stereo mit 44 100 Hz und 16 Bit sind rund 10 MiB. Halte Musikstücke im ausgelieferten Spiel deshalb kurz und lass sie in Schleife laufen.

## 3D-Bühne

| Grenze | Wert | Quelle |
| :--- | :--- | :--- |
| Punktlichter gleichzeitig | 8, die nächsten gewinnen | `Stage3D.MAX_POINT_LIGHTS` |
| Schattenkarte | 2048 × 2048 | `Stage3DRenderer` |
| Reichweite der Schatten | 30 m um den Betrachter | `Stage3DRenderer` |
| Sichtweite | 0,1 bis 500 m | `Stage3DRenderer` |
| Gelenke je Teilnetz | 64 | `GltfImporter`; mehr Gelenke bleiben starr |
| Physik | 1/60 s, höchstens 8 Schritte am Stück | `Stage3D` |

Der Linter nennt ein Modell mit 250 000 Eckpunkten als Beispiel für zu groß. Gemessene Obergrenzen für Modelle gibt es nicht.

### Automatische Qualität

Im Browser und in den mobilen Fassungen passt `Stage3DQuality` die 3D-Auflösung an. Am Desktop ist sie nicht aktiv.

| Stufe | Auflösung | Schattenkarte |
| :---: | :---: | :---: |
| 1 | 100 % | 2048 |
| 2 | 85 % | 1536 |
| 3 | 72 % | 1024 |
| 4 | 60 % | 1024 |
| 5 | 50 % | 512 |

Eine Stufe herunter geht es, wenn ein Bild im Mittel länger als 1/54 Sekunde dauert. Herauf geht es erst nach mehreren guten Messfenstern unter 1/58 Sekunde. So springt die Auflösung nicht hin und her. Die Oberfläche bleibt immer scharf.

## Skripte und Java

| Grenze | Wert | Quelle |
| :--- | :--- | :--- |
| Anweisungen ohne Wartepunkt | 100 000 | `ScriptRuntime` |
| Schleifendurchläufe | 1000 | `ScriptRuntime` |
| verschachtelte Aufrufe | 128 | `ScriptRuntime` |
| Warnung bei langsamen eigenen Klassen | ab 100 ms | `GameHost` |
| Schnappschüsse zum Zurückrollen | 200 | `RevertableStateStore` |
| Dialogverlauf | 500 Einträge | `HistoryLog` |

Die Grenzen schützen vor Endlosschleifen, sie sind keine Empfehlung. 100 Millisekunden sind schon sechs verpasste Bilder.

Jeder Schnappschuss kopiert deine Variablen. Große Listen werden also bis zu 200-mal gehalten. Leg feste Daten wie Gegenstandslisten in Java-Konstanten ab, nicht in Skriptvariablen.

### Vorab übersetzen

| | Beim Start übersetzen | Fertige Klassen im Spielpaket |
| :--- | :--- | :--- |
| Wann | loser Projektordner beim Entwickeln | `.vpak`, JAR, Web, mobile Fassungen |
| Vorteil | Änderungen wirken sofort | schnellerer Start, kein JDK beim Spieler |
| Nachteil | Start dauert länger | jede Änderung braucht einen neuen Build |

Beim Entwickeln hilft ein Zwischenspeicher unter `build/.vjava-cache`. Vergleichszeiten für den Start liegen nicht vor.

## Selbst messen

| Befehl | Was er macht |
| :--- | :--- |
| `./gradlew jmh` | misst die heißen Stellen der Engine mit Speicherverbrauch |
| `./gradlew jmhBench` | führt alle JMH-Messungen aus |
| `./gradlew parserPerfGate` | vergleicht den Parser mit `perf/parser-baseline.json` |

JMH ist ein Messwerkzeug für kleine Java-Abschnitte. Vergleiche nur Messungen von demselben Rechner. Für dein Spiel ist die Bildrate im Studio aussagekräftiger. Die Tasks beschreibt [Kommandozeile und Build-Tasks](../reference/cli-and-build-tasks.md).

## Checkliste bei Rucklern

1. Steht eine Warnung über langsame Java-Aufrufe im Protokoll? Dann verteile die Arbeit auf mehrere Schritte.
2. Ruckelt es beim ersten Zeigen eines Bildes? Dann ist das Bild zu groß.
3. Ruckelt nur die 3D-Szene? Verringere Lichter und Eckpunkte.
4. Wird es mit der Zeit langsamer? Prüfe, ob Listen in Variablen endlos wachsen.
5. Tritt es nur im Browser auf? Lies die [Plattformgrenzen](platform-constraints.md).

## Siehe auch

- [Architektur](architecture.md)
- [Assets und Konventionen](../reference/assets-and-conventions.md)
