# `de.swfdtf.graphics`: UiOverdrawHeatmapPass bis VulkanShaderCompiler.Stage

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `UiOverdrawHeatmapPass`

```text
final class UiOverdrawHeatmapPass implements AutoCloseable
```

UI-Overdraw-Heatmap (`#1887`): `RenderPipeline2D#beginUiOverdraw` leitet alle UI-Quads hierher um; jedes geschriebene Fragment zählt 1. `resolve` färbt die Zahl von Blau (1x) über Grün und Gelb bis Rot (`>= 6x`); Pixel ohne UI bleiben unverändert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiOverdrawHeatmapPass()` | Erzeugt den Pass; GL-Objekte entstehen beim ersten `begin`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | – | – | – | – |

## `UnicodeBidiAlgorithm`

```text
final class UnicodeBidiAlgorithm
```

Reine-Java-Implementierung des Unicode Bidirectional Algorithm (UAX #9, Unicode 15) für `#2624`: Absatzebene (P2/P3), explizite Einbettungen/Overrides und Isolate (X1–X8 inklusive `LRI`/`RLI`/`FSI`/`PDI` und Überlaufzählern, Tiefe 125), X9-Entfernung, isolierende Laufsequenzen (X10), schwache Typen (W1–W7), Paired-Bracket-Auflösung (BD16/N0 inklusive kanonischer Äquivalente U+2329/U+232A ↔ U+3008/U+3009), neutrale Typen (N1/N2), implizite Ebenen (I1/I2), Zeilenende-Rücksetzung (L1) und visuelle Umordnung (L2). Zusätzlich liest `runBidiTestFile(Path)` bzw. `runBidiCharacterTestFile(Path)` die offiziellen Konformitätsdateien `BidiTest.txt`/`BidiCharacterTest.txt` im Originalformat ein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DEPTH` | `int` | `125` | Maximale explizite Einbettungstiefe (`max_depth`). |
| `REMOVED` | `int` | `-1` | Ebenenwert für durch X9 entfernte Zeichen. |
| `DIRECTION_AUTO` | `int` | `-1` | Automatische Absatzrichtung (P2/P3). |
| `DIRECTION_LTR` | `int` | `0` | Absatzrichtung links-nach-rechts. |
| `DIRECTION_RTL` | `int` | `1` | Absatzrichtung rechts-nach-links. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeBidiAlgorithm.Result resolve(String text, int paragraphDirection)` | Löst einen Absatz aus Text auf (Ebenen je UTF-16-Codeeinheit; Surrogatpaare erhalten dieselbe Ebene). | `text`: Absatztext<br>`paragraphDirection`: `DIRECTION_AUTO`, `DIRECTION_LTR` oder `DIRECTION_RTL` | Ergebnis mit Ebenen je `char` | – |
| `static UnicodeBidiAlgorithm.Result resolveCodepoints(int[] codepoints, int paragraphDirection)` | Löst einen Absatz aus Codepoints auf (Bidi-Klassen und Klammerpaare aus den Unicode-Daten). | `codepoints`: Codepoints<br>`paragraphDirection`: `DIRECTION_AUTO`, `DIRECTION_LTR` oder `DIRECTION_RTL` | Ergebnis je Codepoint | – |
| `static UnicodeBidiAlgorithm.Result resolveClasses(UnicodeBidiAlgorithm.BidiClass[] classes, int paragraphDirection)` | Löst eine reine Klassenfolge auf (Format von `BidiTest.txt`; ohne Klammerpaare). | `classes`: Bidi-Klassen<br>`paragraphDirection`: `DIRECTION_AUTO`, `DIRECTION_LTR` oder `DIRECTION_RTL` | Ergebnis je Element | – |
| `static String toVisual(String text, int paragraphDirection)` | Ordnet einen einzeiligen Text visuell um (Zeichen in visueller Reihenfolge, X9-Zeichen entfernt, gespiegelte Zeichen werden nicht ersetzt). | `text`: logischer Text<br>`paragraphDirection`: Absatzrichtung | visueller Text | – |
| `static int[] reorderLine(int[] levels)` | Berechnet die L2-Umordnung für eine Zeile. | `levels`: Ebenen je Element (`REMOVED` wird übersprungen) | Indizes in visueller Reihenfolge | – |
| `static UnicodeBidiAlgorithm.ConformanceReport runBidiTestFile(Path file)` | Führt die offizielle Datei `BidiTest.txt` aus (Ebenen und Umordnung je Absatzrichtung). | `file`: Pfad zu `BidiTest.txt` | Bericht | `IOException`: bei Lesefehlern |
| `static UnicodeBidiAlgorithm.ConformanceReport runBidiTestLines(List<String> lines)` | Führt Testfälle im `BidiTest.txt`-Format aus. | `lines`: Zeilen im Originalformat (`@Levels:`, `@Reorder:`, Datenzeilen) | Bericht | – |
| `static UnicodeBidiAlgorithm.ConformanceReport runBidiCharacterTestFile(Path file)` | Führt die offizielle Datei `BidiCharacterTest.txt` aus. | `file`: Pfad zu `BidiCharacterTest.txt` | Bericht | `IOException`: bei Lesefehlern |
| `static UnicodeBidiAlgorithm.ConformanceReport runBidiCharacterTestLines(List<String> lines)` | Führt Testfälle im `BidiCharacterTest.txt`-Format aus (`Codepoints; Richtung 0/1/2; Absatzebene; Ebenen; Reihenfolge`). | `lines`: Zeilen im Originalformat | Bericht | – |

## `UnicodeBidiAlgorithm.BidiClass`

```text
static final enum UnicodeBidiAlgorithm.BidiClass
```

Bidi-Klassen (`Bidi_Class`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `L` | Left-to-Right. |
| `R` | Right-to-Left. |
| `AL` | Arabic Letter. |
| `EN` | European Number. |
| `ES` | European Separator. |
| `ET` | European Terminator. |
| `AN` | Arabic Number. |
| `CS` | Common Separator. |
| `NSM` | Nonspacing Mark. |
| `BN` | Boundary Neutral. |
| `B` | Paragraph Separator. |
| `S` | Segment Separator. |
| `WS` | Whitespace. |
| `ON` | Other Neutral. |
| `LRE` | Left-to-Right Embedding. |
| `LRO` | Left-to-Right Override. |
| `RLE` | Right-to-Left Embedding. |
| `RLO` | Right-to-Left Override. |
| `PDF` | Pop Directional Format. |
| `LRI` | Left-to-Right Isolate. |
| `RLI` | Right-to-Left Isolate. |
| `FSI` | First Strong Isolate. |
| `PDI` | Pop Directional Isolate. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeBidiAlgorithm.BidiClass[] values()` | – | – | – | – |
| `static UnicodeBidiAlgorithm.BidiClass valueOf(String name)` | – | `name` | – | – |
| `static UnicodeBidiAlgorithm.BidiClass of(int codepoint)` | Ermittelt die Bidi-Klasse eines Codepoints aus den JDK-Unicode-Daten. | `codepoint`: Codepoint | Bidi-Klasse (nicht zugeordnete Codepoints → `L`) | – |

## `UnicodeBidiAlgorithm.ConformanceReport`

```text
static final record UnicodeBidiAlgorithm.ConformanceReport
```

Ergebnis eines Konformitätslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `total` | `int` | Anzahl geprüfter Testfälle |
| `passed` | `int` | Anzahl bestandener Testfälle |
| `failures` | `List<String>` | erste fehlgeschlagene Fälle (höchstens 20) zur Diagnose |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConformanceReport(int total, int passed, List<String> failures)` | Kopiert die Fehlerliste. | `total`: Anzahl Fälle<br>`passed`: bestanden<br>`failures`: Diagnosen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double passRate()` | Liefert die Bestehensquote. | – | Quote in `[0, 1]` (1 bei 0 Fällen) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int total()` | – | – | – | – |
| `int passed()` | – | – | – | – |
| `List<String> failures()` | – | – | – | – |

## `UnicodeBidiAlgorithm.Result`

```text
static final record UnicodeBidiAlgorithm.Result
```

Ergebnis der Auflösung eines Absatzes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `paragraphLevel` | `int` | aufgelöste Absatzebene |
| `levels` | `int[]` | Ebene je Eingabeelement (`REMOVED` für X9-entfernte Zeichen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int paragraphLevel, int[] levels)` | Kopiert das Ebenenfeld. | `paragraphLevel`: Absatzebene<br>`levels`: Ebenen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] levels()` | Liefert eine Kopie der Ebenen. | – | Ebenen | – |
| `int[] visualOrder()` | Liefert die visuelle Reihenfolge (L2) der nicht entfernten Elemente als Indizes der Eingabe. | – | Indizes in visueller Reihenfolge von links nach rechts | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `int paragraphLevel()` | – | – | – | – |

## `UnicodeFallbackFontChain`

```text
final class UnicodeFallbackFontChain
```

Fallback-Kette aus beliebigen Schriften (`#1935`): die erste ist die Hauptschrift, die Rolle jeder weiteren folgt aus ihrem Inhalt (Farbglyphen, Han, Arabisch). Auswahl je Grapheme-Cluster, Formung und Bidi übernimmt `FontCascadeResolver`. Die Engine liefert keine Schriften mit: Zeichen, die keine Schrift der Kette kennt, meldet `missing`. Farbglyphen dekodiert `ColorGlyphDecoder` (COLR, CBDT, sbix; COLRv1 nur teilweise).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnicodeFallbackFontChain(List<OpenTypeFontFile> fonts)` | Baut die Kette. | `fonts`: Schriften in Reihenfolge des Vorrangs, mindestens eine | `IllegalArgumentException`: bei leerer Liste |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FontCascadeResolver resolver()` | Liefert den Resolver der Kette, etwa zum Zeichnen mit `ColorTextBatch`. | – | Resolver | – |
| `FontCascadeResolver.Layout layout(String text, float pixelSize)` | Setzt eine Zeile, jedes Zeichen in der ersten passenden Schrift. | `text`: Text<br>`pixelSize`: Schriftgröße in Pixeln | Layout | – |
| `int[] missing(String text)` | Zeichen, für die keine Schrift der Kette eine Glyphe hat (sonst erschiene `□`). | `text`: Text | fehlende Codepoints ohne Wiederholungen | – |

## `UnicodeLineBreaker`

```text
final class UnicodeLineBreaker
```

UAX-#14-Unicode-Zeilenumbruch-Engine (`#2629`). Ersetzt die einfache Leerzeichen-Trennung durch die vollständigen Break-Klassen und Regeln `LB2`–`LB31` (inklusive `LB8a` Zero-Width-Joiner, `LB9`/`LB10` kombinierende Zeichen, `LB11` Word-Joiner `U+2060`, `LB12`/`LB12a` No-Break-Space `U+00A0`, CJK-/Thai-/Emoji-/Hangul-/Aksara-Regeln). Die Eigenschaftstabelle liegt als Ressource `unicode/LineBreak.txt` vor (`LB1` ist dort bereits aufgelöst: `AI`/`SG`/`XX` → `AL`, `SA` → `CM`/`AL`, `CJ` → `NS`). Thai und andere Südostasien-Schriften (Klasse `SA`) werden ohne Wörterbuch wie `AL` behandelt (keine Wortgrenzen innerhalb eines Laufs). Alle Methoden sind zustandslos und thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeLineBreaker.LineBreakClass lineBreakClassOf(int codePoint)` | Liefert die Line\_Break-Klasse eines Code Points (nach `LB1`). | `codePoint`: Unicode-Skalarwert | Break-Klasse; `LineBreakClass#AL` für nicht tabellierte Werte | – |
| `static UnicodeLineBreaker.BreakKind[] classify(int[] codePoints)` | Berechnet für jede Grenze vor einem Code Point die UAX-#14-Entscheidung. Index `i` beschreibt die Grenze direkt vor `codePoints[i]`; Index `0` ist `BreakKind#PROHIBITED` (`LB2`), Index `length` ist `BreakKind#MANDATORY` (`LB3`). | `codePoints`: Text als Code Points | Entscheidungen, Länge `codePoints.length + 1` | – |
| `static List<Integer> breakOpportunities(String text)` | Liefert alle Umbruchmöglichkeiten als UTF-16-Offsets (ohne `0`, inklusive Textende). | `text`: Eingabetext | aufsteigende Offsets, an denen vor dem Zeichen umgebrochen werden darf (oder muss) | – |
| `static List<String> segments(String text)` | Teilt den Text an allen Umbruchmöglichkeiten in unteilbare Segmente. | `text`: Eingabetext | Segmente, deren Verkettung `text` ergibt | – |
| `static List<String> wrap(String text, double maxWidth, ToDoubleFunction<String> measure)` | Bricht Text gierig an UAX-#14-Möglichkeiten um; nachlaufende Leerzeichen zählen nicht zur Breite (Hanging Space) und zwingende Umbrüche beenden die Zeile. | `text`: Eingabetext<br>`maxWidth`: maximale Zeilenbreite (&gt; 0)<br>`measure`: Breite eines Textstücks | Zeilen (ohne die zwingenden Zeilenendezeichen am Ende jeder Zeile abzuschneiden) | – |

## `UnicodeLineBreaker.BreakKind`

```text
static final enum UnicodeLineBreaker.BreakKind
```

Entscheidung an einer Position zwischen zwei Code Points.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PROHIBITED` | Kein Umbruch erlaubt (`×`). |
| `ALLOWED` | Umbruch möglich (`÷`). |
| `MANDATORY` | Zwingender Umbruch (`!`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeLineBreaker.BreakKind[] values()` | – | – | – | – |
| `static UnicodeLineBreaker.BreakKind valueOf(String name)` | – | `name` | – | – |

## `UnicodeLineBreaker.LineBreakClass`

```text
static final enum UnicodeLineBreaker.LineBreakClass
```

Line\_Break-Klassen (nach `LB1`; `AI`, `SG`, `XX`, `SA`, `CJ` entfallen).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BK` | Mandatory Break. |
| `CR` | Carriage Return. |
| `LF` | Line Feed. |
| `CM` | Combining Mark. |
| `NL` | Next Line. |
| `WJ` | Word Joiner. |
| `ZW` | Zero Width Space. |
| `GL` | Non-breaking (Glue). |
| `SP` | Space. |
| `ZWJ` | Zero Width Joiner. |
| `B2` | Break Opportunity Before and After. |
| `BA` | Break After. |
| `BB` | Break Before. |
| `HY` | Hyphen. |
| `CB` | Contingent Break. |
| `CL` | Close Punctuation. |
| `CP` | Close Parenthesis. |
| `EX` | Exclamation/Interrogation. |
| `IN` | Inseparable. |
| `NS` | Nonstarter. |
| `OP` | Open Punctuation. |
| `QU` | Quotation. |
| `IS` | Infix Numeric Separator. |
| `NU` | Numeric. |
| `PO` | Postfix Numeric. |
| `PR` | Prefix Numeric. |
| `SY` | Symbols Allowing Break After. |
| `AL` | Alphabetic. |
| `EB` | Emoji Base. |
| `EM` | Emoji Modifier. |
| `H2` | Hangul LV Syllable. |
| `H3` | Hangul LVT Syllable. |
| `HL` | Hebrew Letter. |
| `ID` | Ideographic. |
| `JL` | Hangul L Jamo. |
| `JV` | Hangul V Jamo. |
| `JT` | Hangul T Jamo. |
| `RI` | Regional Indicator. |
| `AK` | Aksara. |
| `AP` | Aksara Pre-Base. |
| `AS` | Aksara Start. |
| `VF` | Virama Final. |
| `VI` | Virama. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UnicodeLineBreaker.LineBreakClass[] values()` | – | – | – | – |
| `static UnicodeLineBreaker.LineBreakClass valueOf(String name)` | – | `name` | – | – |

## `VariableFont`

```text
final class VariableFont
```

Reiner Java-Interpolator für OpenType-Variable-Fonts (`#2637`): liest `fvar` (Achsen), `avar` (Achsen-Segmentabbildung) und `gvar` (Glyph-Deltas) und berechnet Umrisse sowie Vorschübe für beliebige Achsenwerte (`wght`, `wdth`, `opsz`, `slnt` …). Unterstützt: Shared-/eingebettete Peak-Tupel, Intermediate-Regionen, Shared-/private Punktnummern, gepackte Deltas, IUP (Interpolation unberührter Punkte) und Phantompunkte (Vorschub, linker Ursprung). Nicht unterstützt: `HVAR`/`MVAR`, Deltas für Composite-Glyphen (deren Standardumriss wird geliefert), `CFF2`-Blend-Operatoren.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isVariable(OpenTypeFontFile font)` | Prüft, ob eine Schrift eine `fvar`-Tabelle besitzt. | `font`: geparste Schrift | `true` bei Variable Font | – |
| `static VariableFont of(OpenTypeFontFile font)` | Öffnet die Variationsdaten einer Schrift. | `font`: geparste Schrift mit `fvar` | Variable-Font-Sicht | `IllegalArgumentException`: wenn die Schrift keine `fvar`-Tabelle hat |
| `OpenTypeFontFile font()` | Liefert die zugrunde liegende Schrift. | – | Schrift | – |
| `List<VariableFont.Axis> axes()` | Liefert die Achsen in `fvar`-Reihenfolge. | – | unveränderliche Achsenliste | – |
| `float[] normalize(VariationAxisSettings settings)` | Rechnet Benutzerwerte in normalisierte Koordinaten (−1..1) um, inklusive `avar`-Abbildung. Werte außerhalb von `min`/`max` werden begrenzt; fehlende Achsen stehen auf dem Standard. | `settings`: Achsenwerte im Benutzerraum | normalisierte Koordinaten je Achse | – |
| `VariableFont.GlyphInstance instance(int glyphId, VariationAxisSettings settings)` | Berechnet Umriss und Vorschub einer Glyphe für Achsenwerte. | `glyphId`: Glyph-ID<br>`settings`: Achsenwerte im Benutzerraum | interpolierte Instanz | – |
| `double advance(int glyphId, VariationAxisSettings settings)` | Berechnet nur den Vorschub einer Glyphe (Font-Einheiten, ungerundet). | `glyphId`: Glyph-ID<br>`settings`: Achsenwerte im Benutzerraum | Vorschub | – |

## `VariableFont.Axis`

```text
static final record VariableFont.Axis
```

Eine Variationsachse aus der `fvar`-Tabelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | vierstelliges Achsen-Tag (z. B. `wght`) |
| `min` | `float` | kleinster Benutzerwert |
| `defaultValue` | `float` | Standardwert (entspricht den Basis-Outlines) |
| `max` | `float` | größter Benutzerwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Axis(String tag, float min, float defaultValue, float max)` | – | `tag`<br>`min`<br>`defaultValue`<br>`max` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float min()` | – | – | – | – |
| `float defaultValue()` | – | – | – | – |
| `float max()` | – | – | – | – |

## `VariableFont.GlyphInstance`

```text
static final record VariableFont.GlyphInstance
```

Ergebnis einer Instanz-Berechnung für eine Glyphe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `outline` | `OpenTypeFontFile.GlyphOutline` | interpolierter Umriss in Font-Einheiten (auf ganze Einheiten gerundet) |
| `advance` | `double` | interpolierter Vorschub in Font-Einheiten (exakt, ungerundet) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphInstance(OpenTypeFontFile.GlyphOutline outline, double advance)` | – | `outline`<br>`advance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `OpenTypeFontFile.GlyphOutline outline()` | – | – | – | – |
| `double advance()` | – | – | – | – |

## `VariableGlyphCache`

```text
final class VariableGlyphCache
```

LRU-Cache für interpolierte Variable-Font-Glyphen (`#2637`). Achsenwerte werden auf ein Raster (`quantum`, z. B. 1,0 für `wght`) gerundet. Dadurch erzeugt eine Animation von `wght=300` nach `wght=800` je Frame höchstens eine neue Instanz pro Glyphe, und beim Wiederholen oder Rückwärtsspielen trifft jeder Frame den Cache. Die Kapazität ist hart begrenzt; Verdrängungen werden gezählt (`evictions()`), damit Cache-Thrashing messbar bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VariableGlyphCache(VariableFont font, float quantum, int capacity)` | Erzeugt einen Cache. | `font`: Variable Font<br>`quantum`: Rasterweite der Achsenwerte im Benutzerraum (&gt; 0)<br>`capacity`: maximale Anzahl gespeicherter Glyphen-Instanzen (&gt; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VariationAxisSettings snap(VariationAxisSettings settings)` | Rundet Achsenwerte auf das Cache-Raster. | `settings`: Achsenwerte | gerasterte Achsenwerte (alle Achsen der Schrift) | – |
| `VariableFont.GlyphInstance get(int glyphId, VariationAxisSettings settings)` | Liefert die Instanz einer Glyphe, berechnet sie bei Bedarf. | `glyphId`: Glyph-ID<br>`settings`: Achsenwerte (werden auf das Raster gerundet) | interpolierte Glyphe | – |
| `long hits()` | Liefert die Zahl der Cache-Treffer seit Erzeugung. | – | Treffer | – |
| `long misses()` | Liefert die Zahl der Berechnungen (Cache-Fehlgriffe) seit Erzeugung. | – | Fehlgriffe | – |
| `long evictions()` | Liefert die Zahl der verdrängten Einträge seit Erzeugung. | – | Verdrängungen | – |
| `int size()` | Liefert die aktuelle Zahl gespeicherter Instanzen. | – | Eintragszahl | – |

## `VariationAxisSettings`

```text
final class VariationAxisSettings
```

Unveränderliche Achsenwerte einer Variable-Font-Instanz (`#2637`), z. B. `wght:650,wdth:90`. Die Werte liegen im Benutzerraum der `fvar`-Achsen (bei `wght` also 1–1000). Achsen ohne Eintrag verwenden den Standardwert der Schrift. Die Syntax entspricht dem Inline-Tag `{axis=wght:650}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY` | `VariationAxisSettings` | – | Keine Achse gesetzt: alle Achsen stehen auf ihrem Standardwert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VariationAxisSettings parse(String spec)` | Parst eine kommagetrennte Liste `tag:wert`. Ungültige Einträge (Tag nicht vierstellig, Wert keine endliche Zahl) werden ignoriert. | `spec`: Liste, z. B. `"wght:650,opsz:14"`; `null` ergibt `EMPTY` | Achsenwerte | – |
| `static VariationAxisSettings of(String tag, float value)` | Erzeugt Achsenwerte für genau eine Achse. | `tag`: Achsen-Tag (vier Zeichen)<br>`value`: Wert im Benutzerraum | Achsenwerte | – |
| `VariationAxisSettings with(String tag, float value)` | Liefert eine Kopie mit gesetzter Achse. | `tag`: Achsen-Tag (vier Zeichen)<br>`value`: Wert im Benutzerraum | neue Achsenwerte | – |
| `float get(String tag, float fallback)` | Liefert den Wert einer Achse oder einen Ersatzwert. | `tag`: Achsen-Tag<br>`fallback`: Wert, falls die Achse nicht gesetzt ist | Achsenwert | – |
| `Map<String, Float> values()` | Liefert alle gesetzten Achsen. | – | unveränderliche, nach Tag sortierte Karte | – |
| `boolean isEmpty()` | Gibt an, ob keine Achse gesetzt ist. | – | `true` bei leerer Menge | – |
| `static VariationAxisSettings lerp(VariationAxisSettings from, VariationAxisSettings to, float t)` | Interpoliert linear zwischen zwei Achsenwertmengen (für Animationen von z. B. `wght`). Achsen, die nur in einer Menge vorkommen, werden unverändert übernommen. | `from`: Startwerte<br>`to`: Zielwerte<br>`t`: Anteil 0..1 (wird begrenzt) | interpolierte Werte | – |
| `String toSpec()` | Serialisiert in die Syntax von `parse(String)`. | – | Liste, z. B. `"wght:650.0"` | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `VectorPathUiCanvas`

```text
final class VectorPathUiCanvas implements AutoCloseable
```

Vektorpfade für Skill-Tree-Linien und Radial-Diagramme (`#1914`). Kurven werden zu Kanten zerlegt, die Fläche aber nicht trianguliert: der Fragment-Shader summiert je Pixel die vorzeichenbehaftete Deckung aller Kanten (analytisches Anti-Aliasing) und wendet die Füllregel an. Selbstschneidungen können so keine Löcher erzeugen. Koordinaten sind Zielpixel von oben links.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VectorPathUiCanvas()` | Legt Shader und Kantentextur an; verlangt einen aktuellen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VectorPathUiCanvas moveTo(double x, double y)` | Beginnt einen Teilpfad. | `x`: X<br>`y`: Y | `this` | – |
| `VectorPathUiCanvas lineTo(double x, double y)` | Gerade zum Punkt (auch für Polygone); ohne Teilpfad beginnt sie einen. | `x`: X<br>`y`: Y | `this` | – |
| `VectorPathUiCanvas cubicTo(double x1, double y1, double x2, double y2, double x, double y)` | Kubische Bézierkurve ab dem letzten Punkt. | `x1`: erster Kontrollpunkt<br>`y1`: erster Kontrollpunkt<br>`x2`: zweiter Kontrollpunkt<br>`y2`: zweiter Kontrollpunkt<br>`x`: Endpunkt<br>`y`: Endpunkt | `this` | – |
| `VectorPathUiCanvas arc(double cx, double cy, double radius, double start, double sweep)` | Kreisbogen; er wird mit dem letzten Punkt durch eine Gerade verbunden. | `cx`: Mittelpunkt<br>`cy`: Mittelpunkt<br>`radius`: Radius<br>`start`: Startwinkel im Bogenmaß (0 = rechts, positiv = im Uhrzeigersinn)<br>`sweep`: überstrichener Winkel | `this` | – |
| `VectorPathUiCanvas closePath()` | Schließt den letzten Teilpfad. | – | `this` | – |
| `void fill(VectorPathUiCanvas.FillRule rule, float[] rgba, int targetFbo, int viewportWidth, int viewportHeight)` | Füllt alle Teilpfade (offene gelten als geschlossen) und leert den Pfad. | `rule`: Füllregel<br>`rgba`: Farbe ohne Premultiplikation<br>`targetFbo`: Ziel<br>`viewportWidth`: Breite des Ziels<br>`viewportHeight`: Höhe des Ziels | – | – |
| `void stroke(double width, float[] rgba, int targetFbo, int viewportWidth, int viewportHeight)` | Zeichnet alle Teilpfade als Linie mit runden Enden und Ecken und leert den Pfad. | `width`: Linienbreite<br>`rgba`: Farbe ohne Premultiplikation<br>`targetFbo`: Ziel<br>`viewportWidth`: Breite des Ziels<br>`viewportHeight`: Höhe des Ziels | – | – |
| `void close()` | – | – | – | – |

## `VectorPathUiCanvas.FillRule`

```text
static final enum VectorPathUiCanvas.FillRule
```

Füllregel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVEN_ODD` | Ungerade Windungszahl ist innen. |
| `NON_ZERO` | Windungszahl ungleich null ist innen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VectorPathUiCanvas.FillRule[] values()` | – | – | – | – |
| `static VectorPathUiCanvas.FillRule valueOf(String name)` | – | `name` | – | – |

## `VectorSdfLayer`

```text
final class VectorSdfLayer
```

Auflösungsunabhängiger Bezier-Pfad-Renderer (`#1464`): Kubische und quadratische Segmente werden im Fragment-Shader ohne Zerlegung in Linien ausgewertet (Abstand per Newton-Iteration, Füllung per Bisektion auf y-monotonen Teilkurven, Gerade-Ungerade-Regel). Die Segmente liegen als `RGBA32F`-Textur mit zwei Texeln je Segment vor (`toTexels()`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uSegments; uniform int uCount; uniform vec2 uOrigin; uniform float uZoom; uniform float uHalfWidth; uniform vec4 uStroke; uniform vec4 uFill; out vec4 fragColor; vec2 a0, a1, a2, a3; vec2 point(float t) { float s = 1.0 - t; return s * s * s * a0 + 3.0 * s * s * t * a1 + 3.0 * s * t * t * a2 + t * t * t * a3; } float refine(vec2 p, float t) { for (int i = 0; i < 6; i++) { float s = 1.0 - t; vec2 q = point(t) - p; vec2 d1 = 3.0 * (s * s * (a1 - a0) + 2.0 * s * t * (a2 - a1) + t * t * (a3 - a2)); vec2 d2 = 6.0 * (s * (a2 - 2.0 * a1 + a0) + t * (a3 - 2.0 * a2 + a1)); float slope = dot(d1, d1) + dot(q, d2); if (slope <= 0.0) { slope = max(dot(d1, d1), 1e-12); } t = clamp(t - dot(q, d1) / slope, 0.0, 1.0); } return distance(point(t), p); } void main() { vec2 p = uOrigin + gl_FragCoord.xy / uZoom; float best = 1e30; int crossings = 0; for (int i = 0; i < uCount; i++) { vec4 x = texelFetch(uSegments, ivec2(2 * i, 0), 0); vec4 y = texelFetch(uSegments, ivec2(2 * i + 1, 0), 0); a0 = x.xy; a1 = x.zw; a2 = y.xy; a3 = y.zw; float before = 1e30; float here = distance(a0, p); for (int k = 1; k <= 24; k++) { float after = distance(point(float(k) / 24.0), p); if (here <= before && here <= after) { best = min(best, min(here, refine(p, float(k - 1) / 24.0))); } before = here; here = after; } if (here <= before) { best = min(best, min(here, refine(p, 1.0))); } if ((a0.y <= p.y) != (a3.y <= p.y)) { float low = 0.0; float high = 1.0; bool rising = a3.y > a0.y; for (int k = 0; k < 24; k++) { float mid = 0.5 * (low + high); if ((point(mid).y <= p.y) == rising) { low = mid; } else { high = mid; } } if (point(0.5 * (low + high)).x > p.x) { crossings++; } } } float signedDistance = (crossings % 2 == 1 ? -best : best) * uZoom; vec4 fill = uFill * clamp(0.5 - signedDistance, 0.0, 1.0); float stroke = uHalfWidth > 0.0 ? clamp(0.5 - (best - uHalfWidth) * uZoom, 0.0, 1.0) : 0.0; vec4 line = uStroke * stroke; fragColor = line + fill * (1.0 - line.a); } "` | Fragment-Shader. Pfadkoordinate = `uOrigin + gl_FragCoord.xy / uZoom`; `uHalfWidth` ist die halbe Strichbreite in Pfadeinheiten. Ausgabe vormultipliziert. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VectorSdfLayer()` | Erzeugt eine leere Ebene. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void quadratic(double x0, double y0, double cx, double cy, double x1, double y1)` | Fügt ein quadratisches Segment an (verlustfrei als kubisches). | `x0`: Start X<br>`y0`: Start Y<br>`cx`: Kontrollpunkt X<br>`cy`: Kontrollpunkt Y<br>`x1`: Ende X<br>`y1`: Ende Y | – | – |
| `void cubic(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3)` | Fügt ein kubisches Segment an und teilt es an seinen y-Extrema. | `x0`: Start X<br>`y0`: Start Y<br>`x1`: erster Kontrollpunkt X<br>`y1`: erster Kontrollpunkt Y<br>`x2`: zweiter Kontrollpunkt X<br>`y2`: zweiter Kontrollpunkt Y<br>`x3`: Ende X<br>`y3`: Ende Y | – | – |
| `int segmentCount()` | Anzahl der (y-monotonen) Segmente für `uCount`. | – | Anzahl | – |
| `float[] toTexels()` | Texturdaten: `2 * segmentCount()` RGBA-Texel in einer Zeile. | – | Floats | – |
| `double distance(double px, double py)` | CPU-Referenz des Abstands zum Pfad. | `px`: Punkt X<br>`py`: Punkt Y | Abstand in Pfadeinheiten | – |

## `VelocityBuffer2D`

```text
final class VelocityBuffer2D
```

2D-Bewegungsvektor-Puffer (`#1514`): je Pixel `aktuelle − vorherige Position` in Pixeln. Konvention wie `TemporalAntiAliasing`: Zeile `y = 0` zuerst, RG-Werte in Pixeln. Die Rechtecke müssen aus ungejitterten Transformationen stammen, damit ruhende Objekte exakt `(0, 0)` liefern. Unbedeckte Pixel sind `(0, 0)`; später gezeichnete Objekte überschreiben frühere.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VelocityBuffer2D()` | Erzeugt einen leeren Puffer ohne bekannte Vorlagen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VelocityBuffer2D.Motion track(Object key, VelocityBuffer2D.Quad quad)` | Meldet die Lage eines Objekts im aktuellen Bild. | `key`: Objekt-Schlüssel (über Bilder hinweg stabil)<br>`quad`: aktuelle Lage | Bewegung; beim ersten Auftauchen ohne Verschiebung | – |
| `void endFrame()` | Schließt das Bild ab; nicht mehr gemeldete Objekte werden vergessen. | – | – | – |
| `static float[] rasterize(List<VelocityBuffer2D.Motion> motions, int width, int height)` | CPU-Referenz des Velocity-Passes. | `motions`: Bewegungen in Zeichenreihenfolge<br>`width`: Pufferbreite<br>`height`: Pufferhöhe | `float[width·height·2]` | – |

## `VelocityBuffer2D.GlPass`

```text
static final class VelocityBuffer2D.GlPass implements AutoCloseable
```

GPU-Velocity-Pass in eine `RG32F`-Textur (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height)` | Legt Puffer und Programm an. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(List<VelocityBuffer2D.Motion> motions)` | Schreibt die Bewegungsvektoren des Bildes (Puffer wird zuvor geleert, Blending aus). | `motions`: Bewegungen in Zeichenreihenfolge | – | – |
| `int texture()` | Liefert die Velocity-Textur. | – | Textur-ID | – |
| `int framebuffer()` | Liefert das FBO (z. B. zum Auslesen). | – | FBO-ID | – |
| `void close()` | – | – | – | – |

## `VelocityBuffer2D.Motion`

```text
static final record VelocityBuffer2D.Motion
```

Bewegung eines Objekts zwischen zwei Bildern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `previous` | `VelocityBuffer2D.Quad` | Lage im Vorbild |
| `current` | `VelocityBuffer2D.Quad` | Lage im aktuellen Bild |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Motion(VelocityBuffer2D.Quad previous, VelocityBuffer2D.Quad current)` | – | `previous`<br>`current` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VelocityBuffer2D.Quad previous()` | – | – | – | – |
| `VelocityBuffer2D.Quad current()` | – | – | – | – |

## `VelocityBuffer2D.Quad`

```text
static final record VelocityBuffer2D.Quad
```

Achsenparalleles Rechteck in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | linke Kante |
| `y` | `float` | erste Zeile |
| `width` | `float` | Breite |
| `height` | `float` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quad(float x, float y, float width, float height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `VerletRope2D`

```text
final class VerletRope2D
```

Verlet-Seil bzw. -Kette (`#1082`) mit Distanz- und Biege-Constraints, gepinnten Ankern und mehreren Gauss-Seidel-Relaxationen je Teilschritt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerletRope2D(double x0, double y0, double x1, double y1, int nodes)` | Erzeugt ein gerades, ruhendes Seil. | `x0`: Anfang X<br>`y0`: Anfang Y<br>`x1`: Ende X<br>`y1`: Ende Y<br>`nodes`: Anzahl der Knoten (mindestens 2) | `IllegalArgumentException`: bei weniger als zwei Knoten oder Länge 0 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void configure(double newGravity, double newDamping, double newBendStiffness, int newIterations)` | Setzt die Simulationsparameter. | `newGravity`: Schwerkraft in px/s² (positiv = abwärts)<br>`newDamping`: Geschwindigkeitsverlust je Teilschritt in `[0, 1]`<br>`newBendStiffness`: Biegesteifigkeit in `[0, 1]`<br>`newIterations`: Relaxationen je Teilschritt (mindestens 1) | – | – |
| `void pin(int node, double px, double py)` | Fixiert einen Knoten an einer Position (auch zum Bewegen eines Ankers). | `node`: Knotenindex<br>`px`: X<br>`py`: Y | – | – |
| `void unpin(int node)` | Löst einen Anker. | `node`: Knotenindex | – | – |
| `double x(int node)` | X eines Knotens. | `node`: Knotenindex | X | – |
| `double y(int node)` | Y eines Knotens. | `node`: Knotenindex | Y | – |
| `double restLength()` | Ruhelänge des gesamten Seils. | – | Länge | – |
| `double totalLength()` | Aktuelle Länge des gesamten Seils. | – | Summe der Segmentlängen | – |
| `void step(double dt)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in Sekunden | – | – |

## `VertexBaker`

```text
final class VertexBaker
```

Backt beim Mesh-Import je Vertex Ambient Occlusion (Monte-Carlo-Strahlen) und Kantenkrümmung (`#1735`). Die Strahlen werden je Vertex geseedet, das Ergebnis hängt also nicht von der Thread-Verteilung ab. Der Strahltest ist linear über alle Dreiecke und für Import-Zeit gedacht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VertexBaker.Baked bake(Mesh3D mesh, int rays, double maxDistance, long seed)` | Backt beide Attribute. | `mesh`: Mesh mit Vertex-Normalen<br>`rays`: Strahlen je Vertex<br>`maxDistance`: Reichweite der Verdeckung<br>`seed`: Zufallsstartwert | Werte je Vertex | – |

## `VertexBaker.Baked`

```text
static final record VertexBaker.Baked
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ao` | `float[]` | 0 = vollständig verdeckt, 1 = frei |
| `curvature` | `float[]` | -1 = scharfe Fuge, 0 = eben, 1 = konvexe Kante ab 90 Grad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Baked(float[] ao, float[] curvature)` | – | `ao`<br>`curvature` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] ao()` | – | – | – | – |
| `float[] curvature()` | – | – | – | – |

## `VertexPulling`

```text
final class VertexPulling
```

Vertex-Pulling-Layout und gemeinsamer Shadercode (`#4649`): Vertex-, Instanz- und Materialdaten liegen in Buffern; der Vertex-Shader liest sie über 64-Bit-Zeiger (`PointerBlock` als Push-Constants) bzw. in OpenGL über Buffer-Texturen. Die Pipeline enthält keinen Vertex-Input-Binding-Eintrag.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_FLOATS` | `int` | `8` | Floats je Vertex: Position(3), Normale(3), UV(2). |
| `INSTANCE_FLOATS` | `int` | `20` | Floats je Instanz: Modellmatrix spaltenweise(16), Material-Index(1), Padding(3). |
| `MATERIAL_FLOATS` | `int` | `4` | Floats je Material: Farbe RGBA. |
| `POINTER_BLOCK_BYTES` | `int` | `24` | Größe des `PointerBlock` in Bytes. |
| `VERTEX_INPUT_BINDING_COUNT` | `int` | `0` | Anzahl der Vertex-Input-Bindings der Pulling-Pipeline (`pVertexBindingDescriptions`). |
| `VULKAN_GLSL` | `String` | – | Vulkan-GLSL der Zeigerzugriffe (`GL_EXT_buffer_reference`); dokumentiert, wird hier nicht kompiliert. |
| `SHADE_GLSL` | `String` | – | Gemeinsame GLSL-Funktion der Beleuchtung (identisch im Attribut- und im Pulling-Pfad). |
| `GL_VERTEX_SHADER` | `String` | – | GLSL-330-Vertex-Shader des Pulling-Pfads (Buffer-Texturen, keinerlei Vertex-Attribute). |
| `GL_FRAGMENT_SHADER` | `String` | – | GLSL-330-Fragment-Shader (gemeinsam für beide Pfade). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] fetchVertex(DeviceAddressSpace space, VertexPulling.PointerBlock pointers, int vertexIndex)` | Emuliert den Shader-Zugriff: liest die Attribute eines Vertex ausschließlich über die Zeiger. | `space`: Adressraum der GPU<br>`pointers`: Zeigerblock<br>`vertexIndex`: Vertex-Index | `float[8]`: Position, Normale, UV | – |
| `static float[] fetchMaterial(DeviceAddressSpace space, VertexPulling.PointerBlock pointers, int instance)` | Emuliert den Shader-Zugriff auf die Materialfarbe einer Instanz. | `space`: Adressraum der GPU<br>`pointers`: Zeigerblock<br>`instance`: Instanz-Index | RGBA-Farbe | – |

## `VertexPulling.PointerBlock`

```text
static final record VertexPulling.PointerBlock
```

Die drei Zeiger, die als Push-Constants an den Shader gehen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `long` | Geräteadresse der Vertexdaten |
| `instances` | `long` | Geräteadresse der Instanzdaten |
| `materials` | `long` | Geräteadresse der Materialdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointerBlock(long vertices, long instances, long materials)` | – | `vertices`<br>`instances`<br>`materials` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toBytes()` | Serialisiert den Block als Push-Constant-Bytes (3 × 64 Bit, Little Endian). | – | 24 Bytes | – |
| `static VertexPulling.PointerBlock fromBytes(byte[] bytes)` | Liest einen Block aus Push-Constant-Bytes. | `bytes`: 24 Bytes | Block | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long vertices()` | – | – | – | – |
| `long instances()` | – | – | – | – |
| `long materials()` | – | – | – | – |

## `VertexQuantization`

```text
final class VertexQuantization
```

16-Bit-SNORM-Quantisierung von Vertex-Attributen relativ zur Bounding-Box (`#1761`). Ein Wert wird auf `[center - half, center + half]` abgebildet und als `short` im Bereich `-32767..32767` gespeichert. Die Normale nutzt die Oktaeder-Kodierung aus `de.swfdtf.math.OctahedralNormals`. Das ergibt pro Vertex 16 Byte (Position 4 × int16 mit Padding, Normale als int, UV 2 × int16) gegenüber 32 Byte bei Float (Position, Normale und UV je 3 bzw. 2 Floats). Der Wert wird im Shader über `x / 32767` rekonstruiert. Die Java-Funktionen sind die Referenz dafür.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SNORM16_MAX` | `int` | `32767` | Größter Betrag eines SNORM-16-Werts. |
| `FLOAT_STRIDE_BYTES` | `int` | `32` | Byte pro Vertex bei Float-Attributen (Position 3, Normale 3, UV 2). |
| `QUANTIZED_STRIDE_BYTES` | `int` | `16` | Byte pro Vertex bei quantisierten Attributen (Position 4 × int16, Normale int, UV 2 × int16). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static short quantize(double value, double min, double max)` | Quantisiert einen Wert auf eine Achse einer Bounding-Box. | `value`: Wert, wird auf `[min, max]` geklemmt<br>`min`: kleinste Koordinate der Achse<br>`max`: größte Koordinate der Achse | SNORM-16-Wert | – |
| `static double dequantize(short q, double min, double max)` | Rekonstruiert einen Wert aus einem SNORM-16-Wert. | `q`: quantisierter Wert<br>`min`: kleinste Koordinate der Achse<br>`max`: größte Koordinate der Achse | rekonstruierter Wert | – |
| `static short[] quantizePositions(float[] xyz, double[] min, double[] max)` | Quantisiert eine Position mit gegebener Bounding-Box. | `xyz`: Positionen als flaches Array `x0, y0, z0, x1, ...`<br>`min`: Bounding-Box-Minimum `{x, y, z}`<br>`max`: Bounding-Box-Maximum `{x, y, z}` | je Vertex vier Werte `x, y, z, 0` (Padding) | – |
| `static double[] dequantizePositions(short[] packed, double[] min, double[] max)` | Rekonstruiert Positionen aus quantisierten Werten (4 je Vertex). | `packed`: quantisierte Positionen aus `quantizePositions`<br>`min`: Bounding-Box-Minimum `{x, y, z}`<br>`max`: Bounding-Box-Maximum `{x, y, z}` | Positionen als flaches Array `x0, y0, z0, ...` | – |

## `VerticalOrientation`

```text
final enum VerticalOrientation
```

Unicode-Eigenschaft `Vertical_Orientation` nach UAX #50 (`#2632`). Die Tabelle liegt als Ressource `unicode/VerticalOrientation.txt` vor und enthält nur Bereiche mit einem Wert ungleich `R`; alle übrigen Code Points sind laut UAX #50 `R`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `U` | Upright: aufrecht, so wie im Zeichensatz gezeichnet. |
| `R` | Rotated: um 90 Grad im Uhrzeigersinn gedreht. |
| `Tu` | Transformed Upright: vertikale Variante, ersatzweise aufrecht. |
| `Tr` | Transformed Rotated: vertikale Variante, ersatzweise gedreht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalOrientation[] values()` | – | – | – | – |
| `static VerticalOrientation valueOf(String name)` | – | `name` | – | – |
| `static VerticalOrientation of(int codePoint)` | Liefert den `Vertical_Orientation`-Wert eines Code Points. | `codePoint`: Unicode-Skalarwert | `U`, `Tu`, `Tr` oder (Standard) `R` | – |

## `VerticalTextLayout`

```text
final class VerticalTextLayout
```

Tategaki-Layout mit UAX-#50-Orientierung und `vmtx`/`VORG`-Metriken (`#2632`) sowie Tatechuyoko-Querstellung (`#2633`). Alle Längen sind in Em (1,0 = Schriftgröße); `x` wächst nach rechts, `y` nach unten, die Spaltenmitte liegt bei `x = 0`. Pro Grapheme Cluster entsteht eine `Cell`: • `VerticalOrientation#U` und `VerticalOrientation#Tu`: aufrecht, Vorschub aus `vmtx` (`advanceHeight`), Ursprung aus `VORG`, horizontal zentriert; • `VerticalOrientation#R`: 90 Grad im Uhrzeigersinn gedreht, Vorschub ist der horizontale Vorschub, die Em-Box wird auf der Spaltenmitte zentriert; • `VerticalOrientation#Tu`/`VerticalOrientation#Tr`: bei vorhandener `vert`-Glyphe deren Form (`CellKind#VERTICAL_FORM`), sonst aufrecht bzw. gedreht; • Tatechuyoko (`{tcy}25{/tcy}` und automatisch genau zwei Ziffern): der ganze Lauf belegt exakt eine Vertikalzelle (Vorschub `1,0`), die Zeichen stehen nebeneinander im Geviert und werden bei Überbreite gestaucht. Spaltenumbrüche (`layoutColumns`) folgen UAX #14 (damit gelten die JLREQ-Kinsoku-Regeln für Klammern und schließende Satzzeichen) und trennen einen Tatechuyoko-Lauf nie.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextLayout.Metrics fromFont(OpenTypeFontFile font)` | Erzeugt Metriken aus einer OpenType-Schrift (`hmtx`, `vmtx`, `VORG`, `vert`). | `font`: geparste Schrift | Metriken in Em | – |
| `static VerticalTextLayout.Layout layout(String markup, VerticalTextLayout.Metrics metrics, VerticalTextLayout.Options options)` | Berechnet das Einspalten-Layout. | `markup`: Text, optional mit `{tcy}…{/tcy}`<br>`metrics`: Schriftmetriken<br>`options`: Optionen | Zellen mit Orientierung, Vorschüben und Ursprüngen | – |
| `static List<VerticalTextLayout.Column> layoutColumns(String markup, double maxLengthEm, VerticalTextLayout.Metrics metrics, VerticalTextLayout.Options options)` | Bricht das Layout in Spalten um: an UAX-#14-Möglichkeiten (JLREQ-Kinsoku für Klammern und schließende Zeichen), ohne einen Tatechuyoko-Lauf zu trennen. | `markup`: Text, optional mit `{tcy}…{/tcy}`<br>`maxLengthEm`: maximale Spaltenlänge in Em (`> 0`)<br>`metrics`: Schriftmetriken<br>`options`: Optionen | Spalten in Lesereihenfolge (erste Spalte steht ganz rechts) | – |

## `VerticalTextLayout.Cell`

```text
static final record VerticalTextLayout.Cell
```

Eine Layoutzelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn im Klartext (UTF-16, ohne Tags) |
| `end` | `int` | Ende im Klartext (exklusiv) |
| `codePoint` | `int` | erster Code Point |
| `orientation` | `VerticalOrientation` | `Vertical_Orientation` des ersten Code Points |
| `kind` | `VerticalTextLayout.CellKind` | Darstellungsart |
| `y` | `double` | Oberkante der Zelle entlang der Spalte |
| `advance` | `double` | Länge der Zelle entlang der Spalte |
| `originX` | `double` | x des Glyphenursprungs relativ zur Spaltenmitte |
| `originY` | `double` | y des Glyphenursprungs (Grundlinie) in Spaltenrichtung |
| `rotationDegrees` | `int` | 0 oder 90 (im Uhrzeigersinn) |
| `inkAlongTop` | `double` | Beginn der Tinte entlang der Spalte |
| `inkAlongBottom` | `double` | Ende der Tinte entlang der Spalte |
| `inkCrossLeft` | `double` | linke Tintenkante quer zur Spalte |
| `inkCrossRight` | `double` | rechte Tintenkante quer zur Spalte |
| `contentWidth` | `double` | Breite des Inhalts quer zur Spalte (bei Tatechuyoko der gestauchte Lauf) |
| `tcyGlyphs` | `List<VerticalTextLayout.TcyGlyph>` | Zeichen einer Tatechuyoko-Zelle, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cell(int start, int end, int codePoint, VerticalOrientation orientation, VerticalTextLayout.CellKind kind, double y, double advance, double originX, double originY, int rotationDegrees, double inkAlongTop, double inkAlongBottom, double inkCrossLeft, double inkCrossRight, double contentWidth, List<VerticalTextLayout.TcyGlyph> tcyGlyphs)` | – | `start`<br>`end`<br>`codePoint`<br>`orientation`<br>`kind`<br>`y`<br>`advance`<br>`originX`<br>`originY`<br>`rotationDegrees`<br>`inkAlongTop`<br>`inkAlongBottom`<br>`inkCrossLeft`<br>`inkCrossRight`<br>`contentWidth`<br>`tcyGlyphs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VerticalTextLayout.Cell shifted(double dy)` | Verschiebt die Zelle entlang der Spalte. | `dy`: Verschiebung in Em | verschobene Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `int codePoint()` | – | – | – | – |
| `VerticalOrientation orientation()` | – | – | – | – |
| `VerticalTextLayout.CellKind kind()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double advance()` | – | – | – | – |
| `double originX()` | – | – | – | – |
| `double originY()` | – | – | – | – |
| `int rotationDegrees()` | – | – | – | – |
| `double inkAlongTop()` | – | – | – | – |
| `double inkAlongBottom()` | – | – | – | – |
| `double inkCrossLeft()` | – | – | – | – |
| `double inkCrossRight()` | – | – | – | – |
| `double contentWidth()` | – | – | – | – |
| `List<VerticalTextLayout.TcyGlyph> tcyGlyphs()` | – | – | – | – |

## `VerticalTextLayout.CellKind`

```text
static final enum VerticalTextLayout.CellKind
```

Darstellungsart einer Zelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UPRIGHT` | Aufrecht. |
| `ROTATED` | Um 90 Grad im Uhrzeigersinn gedreht. |
| `VERTICAL_FORM` | Aufrecht mit der `vert`-Glyphe. |
| `TATECHUYOKO` | Tatechuyoko: mehrere Zeichen nebeneinander in einer Zelle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextLayout.CellKind[] values()` | – | – | – | – |
| `static VerticalTextLayout.CellKind valueOf(String name)` | – | `name` | – | – |

## `VerticalTextLayout.Column`

```text
static final record VerticalTextLayout.Column
```

Eine umgebrochene Spalte (Zellen relativ zur Spaltenoberkante).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cells` | `List<VerticalTextLayout.Cell>` | Zellen |
| `length` | `double` | Länge der Spalte in Em |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Column(List<VerticalTextLayout.Cell> cells, double length)` | – | `cells`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VerticalTextLayout.Cell> cells()` | – | – | – | – |
| `double length()` | – | – | – | – |

## `VerticalTextLayout.Layout`

```text
static final record VerticalTextLayout.Layout
```

Ergebnis eines Einspalten-Layouts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `plainText` | `String` | Klartext ohne `{tcy}`-Tags |
| `cells` | `List<VerticalTextLayout.Cell>` | Zellen in Lesereihenfolge (von oben nach unten) |
| `length` | `double` | Gesamtlänge der Spalte in Em |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(String plainText, List<VerticalTextLayout.Cell> cells, double length)` | – | `plainText`<br>`cells`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String plainText()` | – | – | – | – |
| `List<VerticalTextLayout.Cell> cells()` | – | – | – | – |
| `double length()` | – | – | – | – |

## `VerticalTextLayout.Metrics`

```text
static interface VerticalTextLayout.Metrics
```

Schriftmetriken in Em (1,0 = Schriftgröße), je Code Point.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double horizontalAdvance(int codePoint, boolean verticalForm)` | Horizontaler Vorschub. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | Vorschub in Em | – |
| `double verticalAdvance(int codePoint, boolean verticalForm)` | Vertikaler Vorschub (`vmtx`). | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | Vorschub in Em | – |
| `double verticalOriginY(int codePoint, boolean verticalForm)` | Vertikaler Ursprung (`VORG`): Abstand Oberkante der Zelle zur Grundlinie. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | y des Ursprungs in Em (nach oben positiv) | – |
| `double[] ink(int codePoint, boolean verticalForm)` | Tinten-Box der Glyphe relativ zu ihrem Ursprung. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | `{xMin, yMin, xMax, yMax}` in Em (y nach oben) oder `null` ohne Kontur | – |
| `boolean hasVerticalForm(int codePoint)` | Gibt an, ob für den Code Point eine `vert`-Glyphe existiert. | `codePoint`: Code Point | `true`, wenn eine vertikale Form vorhanden ist | – |
| `double ascender()` | Liefert den Ascender. | – | Ascender in Em | – |
| `double descender()` | Liefert den Descender. | – | Descender in Em (negativ) | – |

## `VerticalTextLayout.Options`

```text
static final record VerticalTextLayout.Options
```

Layout-Optionen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `autoTwoDigitTatechuyoko` | `boolean` | `true`: genau zweistellige Ziffernfolgen werden automatisch Tatechuyoko |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `VerticalTextLayout.Options` | – | Standard: automatische Zwei-Ziffern-Querstellung an. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(boolean autoTwoDigitTatechuyoko)` | – | `autoTwoDigitTatechuyoko` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean autoTwoDigitTatechuyoko()` | – | – | – | – |

## `VerticalTextLayout.TcyGlyph`

```text
static final record VerticalTextLayout.TcyGlyph
```

Ein Zeichen innerhalb einer Tatechuyoko-Zelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `codePoint` | `int` | Code Point |
| `originX` | `double` | x des Glyphenursprungs relativ zur Spaltenmitte (Em) |
| `scaleX` | `double` | horizontale Stauchung (1,0 = unverändert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TcyGlyph(int codePoint, double originX, double scaleX)` | – | `codePoint`<br>`originX`<br>`scaleX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int codePoint()` | – | – | – | – |
| `double originX()` | – | – | – | – |
| `double scaleX()` | – | – | – | – |

## `VerticalTextRenderer`

```text
final class VerticalTextRenderer
```

Setzt Text senkrecht (`#2700`): Spalten von rechts nach links nach `VerticalTextLayout`, mit Furigana rechts (`{ruby=…}`) und zusätzlich links nach `|` (`#2655`), Zhuyin neben jedem Zeichen (`#2663`) und Lesemarken links unten (`{kunten=レ}`, `#2712`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PITCH` | `float` | `2.0` | Spaltenabstand in Schriftgrößen: Zelle plus je eine halbe Lesehilfe beiderseits. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextRenderer.Layout layout(TextTagParser.ParsedRichText text, FontManager fonts, float size, float right, float top, float height, String colorHex, boolean uploadGl)` | Setzt den Text. | `text`: Text mit Tags<br>`fonts`: Schriften<br>`size`: Schriftgröße in Pixeln<br>`right`: rechte Kante der ersten Spalte<br>`top`: Oberkante<br>`height`: Spaltenhöhe<br>`colorHex`: Grundfarbe<br>`uploadGl`: Atlanten hochladen | Zeichen in Lesereihenfolge | – |
| `static void render(RenderPipeline2D pipeline, VerticalTextRenderer.Layout layout, int visible, float alpha)` | Zeichnet die Glyphen bis zum Schreibmaschinenstand. | `pipeline`: Pipeline<br>`layout`: Ergebnis von `layout`<br>`visible`: sichtbare Grundzeichen, negativ für alle<br>`alpha`: Deckkraft | – | – |

## `VerticalTextRenderer.Glyph`

```text
static final record VerticalTextRenderer.Glyph
```

Ein gesetztes Zeichen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `codePoint` | `int` | Zeichen |
| `role` | `VerticalTextRenderer.Role` | Rolle |
| `column` | `int` | Spalte, 0 steht ganz rechts (Mongolisch: ganz links) |
| `charIndex` | `int` | Zeichen des Grundtexts, für die Schreibmaschine |
| `cell` | `Rect2f` | Feld des Zeichens vor der Drehung |
| `glyph` | `Rect2f` | Bild vor der Drehung; leer ohne Kontur |
| `pivot` | `Vec2f` | Drehpunkt |
| `degrees` | `float` | Drehung im Uhrzeigersinn |
| `atlas` | `FontAtlas` | Glyphen-Seite |
| `uv` | `Rect2f` | Ausschnitt |
| `color` | `float[]` | Farbe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Glyph(int codePoint, VerticalTextRenderer.Role role, int column, int charIndex, Rect2f cell, Rect2f glyph, Vec2f pivot, float degrees, FontAtlas atlas, Rect2f uv, float[] color)` | – | `codePoint`<br>`role`<br>`column`<br>`charIndex`<br>`cell`<br>`glyph`<br>`pivot`<br>`degrees`<br>`atlas`<br>`uv`<br>`color` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int codePoint()` | – | – | – | – |
| `VerticalTextRenderer.Role role()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `int charIndex()` | – | – | – | – |
| `Rect2f cell()` | – | – | – | – |
| `Rect2f glyph()` | – | – | – | – |
| `Vec2f pivot()` | – | – | – | – |
| `float degrees()` | – | – | – | – |
| `FontAtlas atlas()` | – | – | – | – |
| `Rect2f uv()` | – | – | – | – |
| `float[] color()` | – | – | – | – |

## `VerticalTextRenderer.Layout`

```text
static final record VerticalTextRenderer.Layout
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glyphs` | `List<VerticalTextRenderer.Glyph>` | Zeichen |
| `columns` | `int` | Anzahl Spalten |
| `pitch` | `float` | Spaltenbreite in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(List<VerticalTextRenderer.Glyph> glyphs, int columns, float pitch)` | – | `glyphs`<br>`columns`<br>`pitch` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VerticalTextRenderer.Glyph> glyphs()` | – | – | – | – |
| `int columns()` | – | – | – | – |
| `float pitch()` | – | – | – | – |

## `VerticalTextRenderer.Role`

```text
static final enum VerticalTextRenderer.Role
```

Rolle eines Zeichens.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BASE` | Grundtext. |
| `OVER` | Lesehilfe rechts. |
| `UNDER` | Lesehilfe links. |
| `ZHUYIN` | Zhuyin-Zeichen. |
| `TONE` | Zhuyin-Ton neben der Zhuyin-Spalte. |
| `KUNTEN` | Lesemarke. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextRenderer.Role[] values()` | – | – | – | – |
| `static VerticalTextRenderer.Role valueOf(String name)` | – | `name` | – | – |

## `VhsGlitchPass`

```text
final class VhsGlitchPass
```

VHS-Tracking- und Datamosh-Preset als ein Composer-Pass (`#1538`): Chroma-Unterabtastung, Zeilen-Jitter, Block-Fehler, Tracking-Band und Bandrauschen, zeitgesteuert und reproduzierbar (ganzzahliger Hash, 24 Bilder/s). Bei Intensität `0` wird der Pass im `PostFxComposer` abgeschaltet; seine Leser lesen dann direkt seinen Eingang, es entsteht weder ein Ziel-Puffer noch eine Kopie.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform float uIntensity; uniform int uFrame; out vec4 fragColor; float rnd(int a, int b, int c) { uint h = uint(a) * 374761393u + uint(b) * 668265263u + uint(c) * 2246822519u; h = (h ^ (h >> 13u)) * 1274126177u; h ^= h >> 16u; return float(h >> 8u) / 16777216.0; } void main() { ivec2 size = textureSize(uSource, 0); ivec2 p = ivec2(gl_FragCoord.xy); int shift = int(floor((rnd(p.y / 2, uFrame, 1) - 0.5) * 8.0 * uIntensity + 0.5)); if (rnd(p.x / 32, p.y / 8, 1000 + uFrame / 2) < 0.06 * uIntensity) { shift += int(rnd(p.x / 32, p.y / 8, 2000 + uFrame / 2) * 48.0) - 24; } int band = (uFrame * 3) % (size.y + 16) - 16; bool tracking = p.y >= band && p.y < band + 16; if (tracking) { shift += int(floor(12.0 * uIntensity + 0.5)); } int x = clamp(p.x + shift, 0, size.x - 1); vec3 c = texelFetch(uSource, ivec2(x, p.y), 0).rgb; vec3 sum = vec3(0.0); int base = x - x % 4; for (int i = 0; i < 4; ++i) { sum += texelFetch(uSource, ivec2(min(base + i, size.x - 1), p.y), 0).rgb; } vec3 low = sum * 0.25; vec3 weights = vec3(0.299, 0.587, 0.114); vec3 chroma = mix(c - dot(c, weights), low - dot(low, weights), uIntensity); float noise = (rnd(p.x, p.y, 3000 + uFrame) - 0.5) * (tracking ? 0.5 : 0.12) * uIntensity; fragColor = vec4(clamp(dot(c, weights) + chroma + noise, 0.0, 1.0), 1.0); } "` | Fragment-Shader. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VhsGlitchPass(PostFxComposer composer, String passName)` | Hängt den Pass an das Ende der Kette, zunächst mit Intensität `0` (umgangen). | `composer`: Ziel-Composer<br>`passName`: Name des Passes und seines Ausgangs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setIntensity(float value)` | Setzt die Stärke; der Graph wird nur beim Wechsel zwischen aus und an neu gebaut. | `value`: Stärke `0..1` | – | `IllegalArgumentException`: außerhalb des Bereichs |
| `float intensity()` | Liefert die Stärke. | – | `0..1` | – |
| `static int frameAt(double seconds)` | Bildnummer zur Zeit (24 Bilder je Sekunde). | `seconds`: Zeit | Bildnummer | – |
| `static float[] apply(float[] rgb, int width, int height, float intensity, int frame)` | CPU-Referenz des Shaders. | `rgb`: Quelle, `3·w·h`<br>`width`: Breite<br>`height`: Höhe<br>`intensity`: Stärke<br>`frame`: Bildnummer | Ausgabe | – |

## `VhsGlitchPass.GlPass`

```text
static final class VhsGlitchPass.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, float intensity, int frame, int targetFbo, int width, int height)` | Rendert den Effekt. | `sourceTexture`: Quelle<br>`intensity`: Stärke<br>`frame`: Bildnummer<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `VideoPlayer`

```text
final class VideoPlayer implements AutoCloseable
```

Video playback controller supporting pluggable `FrameSource` streams, deterministic procedural test frames (`ProceduralTestFrameSource`), live FFmpeg raw RGBA process streaming on Java 21 Virtual Threads (`FfmpegProcessFrameSource`), and optional OpenGL 2D texture uploads.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VideoPlayer()` | Creates a headless-safe `VideoPlayer` with OpenGL texture uploads disabled. | – | – |
| `VideoPlayer(boolean glEnabled)` | Creates a `VideoPlayer` with explicit OpenGL upload control. | `glEnabled`: `true` to upload decoded frames to an OpenGL `Texture` | – |
| `VideoPlayer(EngineLogger logger, boolean glEnabled)` | Creates a `VideoPlayer` with explicit logger and OpenGL upload control. | `logger`: structured engine logger (non-null)<br>`glEnabled`: `true` to upload decoded frames to an OpenGL `Texture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void play(Path videoPath)` | Begins playback from a filesystem video path using `FfmpegProcessFrameSource`. Fails gracefully without crashing if `ffmpeg` or the file is absent. | `videoPath`: path to the video file (non-null) | – | – |
| `void play(VideoPlayer.FrameSource source)` | Begins playback using a caller-supplied `FrameSource`. | `source`: frame producer (non-null) | – | – |
| `void pause()` | Pauses playback if currently playing. | – | – | – |
| `void resume()` | Resumes playback if currently paused. | – | – | – |
| `void stop()` | Stops playback and resets the active `FrameSource` back to frame 0. | – | – | – |
| `void setLoop(boolean loop)` | Enables or disables automatic looping at end-of-stream. | `loop`: `true` to restart from frame 0 at EOF | – | – |
| `boolean isLoop()` | Returns `true` if looping is enabled. | – | `true` if looping is enabled | – |
| `void update(double dt)` | Advances video frame timing by `dt` seconds, pulling new frames at the source's FPS and uploading to OpenGL if enabled. | `dt`: elapsed frame delta in seconds | – | – |
| `void close()` | – | – | – | – |
| `Texture getCurrentTexture()` | Returns latest uploaded OpenGL `Texture`, or `null` when GL is disabled or no frame uploaded. | – | latest uploaded OpenGL `Texture`, or `null` when GL is disabled or no frame uploaded | – |
| `byte[] getLatestFrameRgba()` | Returns defensive copy of the most recently decoded straight RGBA8 frame, or `null`. | – | defensive copy of the most recently decoded straight RGBA8 frame, or `null` | – |
| `VideoPlayer.FrameSource getFrameSource()` | Returns active `FrameSource`, or `null`. | – | active `FrameSource`, or `null` | – |
| `void skip()` | Immediately skips/cancels active video playback, transitions to `State#ENDED`, releases any buffered pixel array and GPU texture handle, and resets the stream. | – | – | – |
| `VideoPlayer.State getState()` | Returns current playback `State`. | – | current playback `State` | – |
| `boolean isPlaying()` | Returns whether playing is active. | – | the resulting value | – |
| `boolean isPaused()` | Returns whether paused is active. | – | the resulting value | – |
| `boolean isStopped()` | Returns whether stopped is active. | – | the resulting value | – |
| `boolean isEnded()` | Returns whether ended is active. | – | the resulting value | – |
| `long getCurrentFrameIndex()` | Returns zero-based index of the currently displayed frame, or `-1` if none. | – | zero-based index of the currently displayed frame, or `-1` if none | – |
| `int getWidth()` | Returns current video width in pixels, or `0` if no source is attached. | – | current video width in pixels, or `0` if no source is attached | – |
| `int getHeight()` | Returns current video height in pixels, or `0` if no source is attached. | – | current video height in pixels, or `0` if no source is attached | – |
| `double getFps()` | Returns nominal video frame rate, or `0.0` if no source is attached. | – | nominal video frame rate, or `0.0` if no source is attached | – |
| `boolean isGlEnabled()` | Returns `true` if OpenGL texture uploading is enabled. | – | `true` if OpenGL texture uploading is enabled | – |
| `void setGlEnabled(boolean glEnabled)` | Enables or disables OpenGL texture upload on frame updates. | `glEnabled`: `true` to upload decoded frames to OpenGL | – | – |

## `VideoPlayer.FfmpegProcessFrameSource`

```text
static final class VideoPlayer.FfmpegProcessFrameSource implements VideoPlayer.FrameSource
```

Streaming `FrameSource` backed by an external `ffmpeg` process outputting raw `rgba` frames on stdout and decoded asynchronously on a Java 21 Virtual Thread into a bounded frame queue. If `ffmpeg` is unavailable on `PATH` or the video file cannot be opened, errors are logged via `EngineLogger` and `nextRgbaFrame()` gracefully returns `null` without throwing or crashing the engine.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FfmpegProcessFrameSource(Path videoPath)` | Opens a video stream probing dimensions and frame rate via `ffprobe` when available. | `videoPath`: path to the video asset | – |
| `FfmpegProcessFrameSource(Path videoPath, int width, int height, double fps)` | Opens a video stream with explicit target dimensions and FPS. | `videoPath`: path to the video asset<br>`width`: target output width in pixels<br>`height`: target output height in pixels<br>`fps`: nominal playback FPS | – |
| `FfmpegProcessFrameSource(Path videoPath, int width, int height, double fps, EngineLogger logger)` | Opens a video stream with explicit dimensions, FPS, and logger. | `videoPath`: path to the video asset<br>`width`: target width (`<= 0` to auto-probe via `ffprobe`)<br>`height`: target height (`<= 0` to auto-probe via `ffprobe`)<br>`fps`: nominal FPS (`<= 0` to auto-probe via `ffprobe`)<br>`logger`: structured logger (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isFfmpegAvailable()` | Checks whether `ffmpeg` is executable on the system `PATH`. | – | `true` if `ffmpeg -version` exits cleanly | – |
| `int getWidth()` | – | – | – | – |
| `int getHeight()` | – | – | – | – |
| `double getFps()` | – | – | – | – |
| `byte[] nextRgbaFrame()` | – | – | – | – |
| `void reset()` | – | – | – | – |
| `void close()` | – | – | – | – |
| `boolean isAvailable()` | Returns `true` if the FFmpeg process launched successfully. | – | `true` if the FFmpeg process launched successfully | – |
| `String getErrorMessage()` | Returns diagnostic error message if launch failed, or `null`. | – | diagnostic error message if launch failed, or `null` | – |

## `VideoPlayer.FrameSource`

```text
static interface VideoPlayer.FrameSource extends AutoCloseable
```

Pluggable decoded RGBA frame producer for video playback.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int getWidth()` | Returns frame width in pixels (`> 0`). | – | frame width in pixels (`> 0`) | – |
| `int getHeight()` | Returns frame height in pixels (`> 0`). | – | frame height in pixels (`> 0`) | – |
| `double getFps()` | Returns nominal playback frame rate in frames per second (`> 0`). | – | nominal playback frame rate in frames per second (`> 0`) | – |
| `byte[] nextRgbaFrame()` | Returns the next tightly packed top-to-bottom RGBA8 frame (`4 * width * height` bytes), or `null` when end-of-stream is reached. | – | RGBA8 frame bytes, or `null` on EOF | – |
| `void reset()` | Resets the stream back to frame 0 so playback can loop or restart. | – | – | – |
| `void close()` | – | – | – | – |

## `VideoPlayer.ProceduralTestFrameSource`

```text
static final class VideoPlayer.ProceduralTestFrameSource implements VideoPlayer.FrameSource
```

Deterministic, headless-safe procedural RGBA frame generator suitable for unit tests and animated fallback backgrounds.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProceduralTestFrameSource(int width, int height, double fps)` | Creates an infinite procedural frame source. | `width`: frame width in pixels (`> 0`)<br>`height`: frame height in pixels (`> 0`)<br>`fps`: frames per second (`> 0`) | – |
| `ProceduralTestFrameSource(int width, int height, double fps, int totalFrames)` | Creates a procedural frame source with an optional finite frame limit. | `width`: frame width in pixels (`> 0`)<br>`height`: frame height in pixels (`> 0`)<br>`fps`: frames per second (`> 0`)<br>`totalFrames`: maximum frames before EOF (`<= 0` means infinite) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int getWidth()` | – | – | – | – |
| `int getHeight()` | – | – | – | – |
| `double getFps()` | – | – | – | – |
| `byte[] nextRgbaFrame()` | – | – | – | – |
| `void reset()` | – | – | – | – |
| `void close()` | – | – | – | – |
| `int getFrameIndex()` | Returns zero-based index of the next frame to be emitted. | – | zero-based index of the next frame to be emitted | – |
| `int getTotalFrames()` | Returns total finite frames, or `<= 0` if infinite. | – | total finite frames, or `<= 0` if infinite | – |

## `VideoPlayer.State`

```text
static final enum VideoPlayer.State
```

Playback lifecycle state of a `VideoPlayer`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STOPPED` | Stopped option. |
| `PLAYING` | Playing option. |
| `PAUSED` | Paused option. |
| `ENDED` | Ended option. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VideoPlayer.State[] values()` | – | – | – | – |
| `static VideoPlayer.State valueOf(String name)` | – | `name` | – | – |

## `VirtualCamera`

```text
final class VirtualCamera
```

Virtuelle Kamera für den `CameraBrain` (`#1627`): ein benannter Kamerazustand mit Priorität. Die Kamera rendert nicht selbst; der `CameraBrain` wählt unter allen aktivierten Kameras die mit der höchsten Priorität und überblendet bei einem Wechsel. Zustand und Priorität dürfen sich jederzeit ändern (z. B. eine Verfolgerkamera, die ihre Position jeden Tick nachführt).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualCamera(String name, int priority, VirtualCamera.State state)` | Erzeugt eine virtuelle Kamera. | `name`: eindeutiger Name<br>`priority`: Priorität (höher gewinnt)<br>`state`: Anfangszustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen. | – | Name | – |
| `int priority()` | Liefert die Priorität. | – | Priorität | – |
| `void setPriority(int newPriority)` | Setzt die Priorität; bei Gleichstand gewinnt die zuletzt angehobene bzw. aktivierte Kamera. | `newPriority`: neue Priorität | – | – |
| `boolean isEnabled()` | Gibt an, ob die Kamera am Auswahlverfahren teilnimmt. | – | `true`, wenn aktiviert | – |
| `void setEnabled(boolean value)` | Aktiviert oder deaktiviert die Kamera. | `value`: neuer Zustand | – | – |
| `VirtualCamera.State state()` | Liefert den aktuellen Zustand. | – | Zustand | – |
| `void setState(VirtualCamera.State newState)` | Setzt den Zustand. | `newState`: neuer Zustand | – | – |

## `VirtualCamera.State`

```text
static final record VirtualCamera.State
```

Kamerazustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Weltposition |
| `rotation` | `Quat` | Orientierung (Kamera blickt entlang lokal `-z`, oben = lokal `+y`) |
| `fovDegrees` | `double` | vertikales Sichtfeld in Grad |
| `focusDistance` | `double` | Fokusdistanz der Tiefenunschärfe |
| `aperture` | `double` | Blendenzahl (f-Stop) der Tiefenunschärfe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(Vec3 position, Quat rotation, double fovDegrees, double focusDistance, double aperture)` | Validiert den Zustand. | `position`: Weltposition<br>`rotation`: Orientierung<br>`fovDegrees`: Sichtfeld<br>`focusDistance`: Fokusdistanz<br>`aperture`: Blendenzahl | `IllegalArgumentException`: bei Sichtfeld außerhalb `(0, 180)` oder nicht positiver DoF |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualCamera.State blend(VirtualCamera.State target, double t)` | Interpoliert deterministisch zu einem Zielzustand: Position, Sichtfeld und DoF linear, Rotation per normalisierter Quaternion-Interpolation entlang des kürzeren Bogens. | `target`: Zielzustand<br>`t`: Gewicht `0..1` | Zwischenzustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat rotation()` | – | – | – | – |
| `double fovDegrees()` | – | – | – | – |
| `double focusDistance()` | – | – | – | – |
| `double aperture()` | – | – | – | – |

## `VirtualShadowMap`

```text
final class VirtualShadowMap
```

Virtual-Shadow-Map-Clipmap (`#1716`): je Stufe eine virtuelle 16k×16k-Karte aus Seiten; nur Seiten, die sichtbare Bildschirmpixel brauchen, belegen einen Platz im physischen Pool. Die Stufe wird abgerundet gewählt, der Schatten-Texel ist dadurch nie größer als der Pixel-Fußabdruck (Stufe 0 begrenzt nach unten: dort gilt `Texel = baseTexel`). Koordinaten sind Positionen in der Lichtebene relativ zum Clipmap-Zentrum (Kamera). Ein voller Pool wird gemeldet und nie durch heimliches Vergröbern kaschiert. Das Rendern der Seiten selbst ist Sache des Schatten-Passes.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VIRTUAL_SIZE` | `int` | `16384` | Virtuelle Auflösung je Stufe in Texeln. |
| `PAGE_SIZE` | `int` | `128` | Kantenlänge einer Seite in Texeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualShadowMap(double baseTexel, int levels, int poolPages)` | Erzeugt die Clipmap. | `baseTexel`: Welt-Texelgröße der feinsten Stufe<br>`levels`: Anzahl Stufen<br>`poolPages`: physische Seiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double pixelFootprint(double distance, double verticalFovRad, int screenHeight)` | Weltgröße eines Bildschirmpixels in gegebener Entfernung. | `distance`: Entfernung<br>`verticalFovRad`: vertikaler Öffnungswinkel<br>`screenHeight`: Bildschirmhöhe in Pixeln | Fußabdruck | – |
| `double texelSize(int level)` | Welt-Texelgröße einer Stufe. | `level`: Stufe | Texelgröße | – |
| `int levelFor(double footprint, double x, double y)` | Stufe für einen Fußabdruck und eine Lage; nie gröber als der Fußabdruck, außer die Lage liegt außerhalb. | `footprint`: Pixel-Fußabdruck<br>`x`: Lage X relativ zum Zentrum<br>`y`: Lage Y relativ zum Zentrum | Stufe | `IllegalStateException`: wenn keine ausreichend feine Stufe die Lage abdeckt |
| `VirtualShadowMap.Page mark(double x, double y, double footprint)` | Merkt die Seite vor, die ein sichtbarer Pixel braucht. | `x`: Lage X in der Lichtebene<br>`y`: Lage Y in der Lichtebene<br>`footprint`: Pixel-Fußabdruck | benötigte Seite | – |
| `Set<VirtualShadowMap.Page> allocate()` | Belegt die vorgemerkten Seiten im Pool und gibt nicht mehr benötigte frei. | – | Seiten, die neu belegt wurden und gerendert werden müssen | `IllegalStateException`: wenn der Pool nicht ausreicht |
| `int physicalSlot(VirtualShadowMap.Page page)` | Physischer Platz einer Seite. | `page`: Seite | Platz oder `-1` | – |
| `int residentPages()` | Anzahl belegter Seiten. | – | Anzahl | – |

## `VirtualShadowMap.Page`

```text
static final record VirtualShadowMap.Page
```

Adresse einer virtuellen Seite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `int` | Clipmap-Stufe |
| `x` | `int` | Seiten-Index X |
| `y` | `int` | Seiten-Index Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Page(int level, int x, int y)` | – | `level`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int level()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `VirtualTileMap2D`

```text
final class VirtualTileMap2D
```

Virtuelle 32K×32K-Kachelkarte (`#1512`): 256×256-Kacheln mit Mip-Stufen werden nach Bedarf in einen festen Pool geladen (LRU). Eine Indirection-Textur verweist je Kachel auf die feinste residente Stufe; die gröbste Kachel ist immer resident (Fallback während des Ladens). Den Bedarf liefert ein Feedback-Pass.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WORLD_SIZE` | `int` | `32768` | Kartenkante in Texeln. |
| `TILE_SIZE` | `int` | `256` | Kachelkante in Texeln. |
| `MAX_VRAM_BYTES` | `long` | `134217728` | Obergrenze des Kachel-VRAM. |
| `LEVELS` | `int` | `8` | Mip-Stufen (0 = volle Auflösung, `LEVELS − 1` = eine Kachel). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualTileMap2D(int poolTiles)` | Erzeugt die Residenzverwaltung; die Wurzelkachel belegt Layer 0 und ist vom Aufrufer zu laden. | `poolTiles`: Kacheln im Pool | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualTileMap2D.TileId root()` | Die immer residente Kachel. | – | Wurzel | – |
| `static int level(float texelsPerPixel)` | Mip-Stufe zu einer Vergrößerung. | `texelsPerPixel`: Texel je Bildschirmpixel | Stufe | – |
| `static Set<VirtualTileMap2D.TileId> visibleTiles(float centerX, float centerY, float texelsPerPixel, int width, int height)` | Sichtbare Kacheln einer Kamera (CPU-Gegenstück des Feedback-Passes). | `centerX`: Kameramitte x in Texeln<br>`centerY`: Kameramitte y<br>`texelsPerPixel`: Zoom<br>`width`: Bildbreite<br>`height`: Bildhöhe | Kacheln | – |
| `List<VirtualTileMap2D.Upload> update(Collection<VirtualTileMap2D.TileId> requested, int maxUploads)` | Verarbeitet den Bedarf eines Bildes. | `requested`: benötigte Kacheln<br>`maxUploads`: höchstens so viele Ladeaufträge (gröbste zuerst) | auszuführende Ladeaufträge | – |
| `VirtualTileMap2D.TileId resolve(VirtualTileMap2D.TileId tile)` | Feinste residente Kachel, die eine Adresse abdeckt. | `tile`: gewünschte Kachel | residente Kachel (Vorfahre oder sie selbst) | – |
| `int residentCount()` | Anzahl residenter Kacheln. | – | Kacheln | – |

## `VirtualTileMap2D.GlPass`

```text
static final class VirtualTileMap2D.GlPass implements AutoCloseable
```

GPU-Seite: Kachel-Array, Indirection-Textur und Feedback-Pass (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height, int poolTiles, VirtualTileMap2D.TileSource source)` | Legt Pool, Indirection und Feedback-Ziel an und lädt die Wurzelkachel. | `width`: Bildbreite<br>`height`: Bildhöhe<br>`poolTiles`: Kacheln im Pool<br>`source`: Kachelquelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long vramBytes()` | Aktiver VRAM von Pool, Indirection und Feedback-Ziel in Bytes. | – | Bytes | – |
| `VirtualTileMap2D cache()` | Residenzverwaltung. | – | Cache | – |
| `int render(float centerX, float centerY, float texelsPerPixel, int maxUploads, int targetFbo)` | Feedback, Nachladen und Zeichnen eines Bildes. | `centerX`: Kameramitte x<br>`centerY`: Kameramitte y<br>`texelsPerPixel`: Zoom<br>`maxUploads`: Ladeaufträge je Bild<br>`targetFbo`: Ziel in Bildgröße | Zahl geladener Kacheln | – |
| `void close()` | – | – | – | – |

## `VirtualTileMap2D.TileId`

```text
static final record VirtualTileMap2D.TileId
```

Kachel-Adresse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `int` | Mip-Stufe |
| `x` | `int` | Kachelspalte |
| `y` | `int` | Kachelzeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileId(int level, int x, int y)` | – | `level`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int level()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `VirtualTileMap2D.TileSource`

```text
static interface VirtualTileMap2D.TileSource
```

Füllt Kachelpixel; `x/y` sind Texel der Stufe inklusive eines Rands von einem Texel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int rgb(int level, int x, int y)` | Farbe eines Texels. | `level`: Mip-Stufe<br>`x`: Texelspalte der Stufe<br>`y`: Texelzeile der Stufe | `0xRRGGBB` | – |

## `VirtualTileMap2D.Upload`

```text
static final record VirtualTileMap2D.Upload
```

Ladeauftrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tile` | `VirtualTileMap2D.TileId` | Kachel |
| `layer` | `int` | Ziel-Layer im Pool |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Upload(VirtualTileMap2D.TileId tile, int layer)` | – | `tile`<br>`layer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VirtualTileMap2D.TileId tile()` | – | – | – | – |
| `int layer()` | – | – | – | – |

## `VkDebugMessenger`

```text
final class VkDebugMessenger
```

Router für `VK_EXT_debug_utils`-Meldungen (`#4631`): leitet jede Meldung nach Schweregrad in das Engine-Log und ab Mindest-Schweregrad als `ProblemEntry` in das Studio-Problems-Panel (`ProblemsSink`) — mit Objektnamen (`vkSetDebugUtilsObjectNameEXT`, siehe `setObjectName`) und einem Hash des Java-Callstacks. Wiederholungen derselben Meldung zum selben Objekt vom selben Aufrufort erzeugen keinen zweiten Eintrag, sondern erhöhen `ProblemEntry#occurrences()`. `onMessage(Message)` entspricht dem `PFN_vkDebugUtilsMessengerCallbackEXT`; ein natives Backend ruft es aus dem Callback auf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VkDebugMessenger(EngineLogger log, VkDebugMessenger.ProblemsSink sink, VkDebugMessenger.Severity minProblemSeverity)` | Erzeugt den Router. | `log`: Engine-Log<br>`sink`: Problems-Panel<br>`minProblemSeverity`: kleinster Schweregrad, der im Problems-Panel landet (üblich: `Severity#WARNING`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setObjectName(long handle, String name)` | Vergibt einen Debug-Namen (`vkSetDebugUtilsObjectNameEXT`). | `handle`: Objekt-Handle<br>`name`: Name | – | – |
| `void clearObjectName(long handle)` | Entfernt den Namen eines zerstörten Objekts. | `handle`: Objekt-Handle | – | – |
| `void onMessage(VkDebugMessenger.Message message)` | Verarbeitet eine Meldung; der Callstack-Hash wird aus dem aktuellen Java-Callstack gebildet. | `message`: Meldung | – | – |
| `void onMessage(VkDebugMessenger.Message message, int callstackHash)` | Verarbeitet eine Meldung mit vorgegebenem Callstack-Hash (z. B. von einem Aufzeichnungs-Thread). | `message`: Meldung<br>`callstackHash`: Hash | – | – |
| `List<VkDebugMessenger.ProblemEntry> problems()` | Momentaufnahme der Problems-Einträge samt Wiederholungszähler. | – | Einträge in Eintreffensreihenfolge | – |

## `VkDebugMessenger.Message`

```text
static final record VkDebugMessenger.Message
```

Eingehende Meldung (`VkDebugUtilsMessengerCallbackDataEXT`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `VkDebugMessenger.Severity` | Schweregrad |
| `type` | `VkDebugMessenger.MessageType` | Meldungsart |
| `messageIdName` | `String` | `pMessageIdName`, z. B. eine VUID |
| `text` | `String` | `pMessage` |
| `objects` | `List<VkDebugMessenger.ObjectRef>` | betroffene Objekte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Message(VkDebugMessenger.Severity severity, VkDebugMessenger.MessageType type, String messageIdName, String text, List<VkDebugMessenger.ObjectRef> objects)` | Validiert und kopiert die Werte. | `severity`: Schweregrad<br>`type`: Meldungsart<br>`messageIdName`: Meldungs-ID<br>`text`: Text<br>`objects`: Objekte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VkDebugMessenger.Severity severity()` | – | – | – | – |
| `VkDebugMessenger.MessageType type()` | – | – | – | – |
| `String messageIdName()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `List<VkDebugMessenger.ObjectRef> objects()` | – | – | – | – |

## `VkDebugMessenger.MessageType`

```text
static final enum VkDebugMessenger.MessageType
```

`VkDebugUtilsMessageTypeFlagBitsEXT`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GENERAL` | Allgemein. |
| `VALIDATION` | Validation. |
| `PERFORMANCE` | Performance. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VkDebugMessenger.MessageType[] values()` | – | – | – | – |
| `static VkDebugMessenger.MessageType valueOf(String name)` | – | `name` | – | – |

## `VkDebugMessenger.ObjectRef`

```text
static final record VkDebugMessenger.ObjectRef
```

Ein betroffenes Vulkan-Objekt (`VkDebugUtilsObjectNameInfoEXT`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `VulkanObjectType` | Objekttyp |
| `handle` | `long` | Handle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectRef(VulkanObjectType type, long handle)` | – | `type`<br>`handle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VulkanObjectType type()` | – | – | – | – |
| `long handle()` | – | – | – | – |

## `VkDebugMessenger.ProblemEntry`

```text
static final record VkDebugMessenger.ProblemEntry
```

Eintrag im Problems-Panel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `VkDebugMessenger.Severity` | Schweregrad |
| `messageId` | `String` | Meldungs-ID |
| `text` | `String` | Meldungstext |
| `objectNames` | `List<String>` | Namen der betroffenen Objekte (unbenannte als `TYP@0xHandle`) |
| `callstackHash` | `int` | Hash des Java-Callstacks am Auslöser |
| `occurrences` | `int` | Anzahl identischer Meldungen (mindestens 1) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProblemEntry(VkDebugMessenger.Severity severity, String messageId, String text, List<String> objectNames, int callstackHash, int occurrences)` | – | `severity`<br>`messageId`<br>`text`<br>`objectNames`<br>`callstackHash`<br>`occurrences` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VkDebugMessenger.Severity severity()` | – | – | – | – |
| `String messageId()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `List<String> objectNames()` | – | – | – | – |
| `int callstackHash()` | – | – | – | – |
| `int occurrences()` | – | – | – | – |

## `VkDebugMessenger.ProblemsSink`

```text
static interface VkDebugMessenger.ProblemsSink
```

Senke des Studio-Problems-Panels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void report(VkDebugMessenger.ProblemEntry entry)` | Nimmt einen neuen Problems-Eintrag entgegen (einmal je eindeutiger Meldung). | `entry`: Eintrag mit `occurrences == 1` | – | – |

## `VkDebugMessenger.Severity`

```text
static final enum VkDebugMessenger.Severity
```

`VkDebugUtilsMessageSeverityFlagBitsEXT`, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERBOSE` | Ausführliche Diagnose. |
| `INFO` | Information. |
| `WARNING` | Warnung (möglicher Fehler, Performance). |
| `ERROR` | Fehler (Verstoß gegen die Spezifikation). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VkDebugMessenger.Severity[] values()` | – | – | – | – |
| `static VkDebugMessenger.Severity valueOf(String name)` | – | `name` | – | – |

## `VkMemoryAllocator`

```text
final class VkMemoryAllocator
```

GPU-Speicher-Suballokator mit TLSF-Blöcken (`#4625`). Je Memory-Type werden 256-MiB-Pages per `vkAllocateMemory` angelegt und mit je einem `TlsfAllocator` unterteilt. Große Ressourcen (ab `dedicatedThreshold`, Standard halbe Page-Größe) oder solche mit `prefersDedicatedAllocation` erhalten eine eigene Dedicated-Allocation. Vor jeder neuen Geräteallokation wird das Heap-Budget über `DeviceMemory#budget(int)` (`VK_EXT_memory_budget`) geprüft; beim Überschreiten scheitert die Anfrage mit `VK_ERROR_OUT_OF_DEVICE_MEMORY`, statt den Treiber in Paging zu treiben. Der schnelle Pfad `allocateHandle`/`free(long)` arbeitet mit gepackten `long`-Handles (`type << 48 | page << 32 | block`) und ist im eingeschwungenen Zustand allokationsfrei. Die native Anbindung erfolgt über die SPI `DeviceMemory`; mitgeliefert wird `SimulatedDeviceMemory`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PAGE_SIZE` | `long` | `268435456` | Standard-Page-Größe: 256 MiB. |
| `DEFAULT_GRANULARITY` | `long` | `256` | Standard-Granularität der Suballokationen (`bufferImageGranularity`-konservativ). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VkMemoryAllocator(VkMemoryAllocator.DeviceMemory memory)` | Erzeugt einen Allokator mit 256-MiB-Pages und Dedicated-Schwelle 128 MiB. | `memory`: Gerätespeicher-SPI | – |
| `VkMemoryAllocator(VkMemoryAllocator.DeviceMemory memory, long pageSize, long granularity, long dedicatedThreshold)` | Erzeugt einen Allokator. | `memory`: Gerätespeicher-SPI<br>`pageSize`: Page-Größe<br>`granularity`: Granularität (Zweierpotenz ≥ 16)<br>`dedicatedThreshold`: Größe, ab der eine Dedicated-Allocation gewählt wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean shouldUseDedicated(long size, boolean prefersDedicated)` | Dedicated-Allocation-Heuristik. | `size`: Ressourcengröße<br>`prefersDedicated`: `VkMemoryDedicatedRequirements::prefersDedicatedAllocation` | `true`, wenn eine eigene Geräteallokation gewählt wird | – |
| `VkMemoryAllocator.Allocation allocate(int memoryType, long size, long alignment, boolean prefersDedicated)` | Allokiert Speicher für eine Ressource (Suballokation oder Dedicated). | `memoryType`: Memory-Type<br>`size`: Bytes<br>`alignment`: Ausrichtung (Zweierpotenz)<br>`prefersDedicated`: Treiber-Hinweis auf Dedicated-Allocation | Allokation | `IllegalStateException`: bei überschrittenem Budget (`VK_ERROR_OUT_OF_DEVICE_MEMORY`) |
| `long allocateHandle(int memoryType, long size, long alignment)` | Schneller, allokationsfreier Suballokationspfad. | `memoryType`: Memory-Type<br>`size`: Bytes (≤ Page-Größe)<br>`alignment`: Ausrichtung (Zweierpotenz) | gepacktes Handle | `IllegalStateException`: bei überschrittenem Budget |
| `long offsetOf(long handle)` | Offset einer Suballokation in ihrer Page. | `handle`: Handle aus `allocateHandle` | Offset | – |
| `void free(long handle)` | Gibt eine Suballokation frei. | `handle`: Handle aus `allocateHandle` | – | – |
| `void free(VkMemoryAllocator.Allocation allocation)` | Gibt eine Allokation frei. | `allocation`: Allokation | – | – |
| `int trim()` | Gibt leere Pages an das Gerät zurück. | – | Anzahl freigegebener Pages | – |
| `VkMemoryAllocator.MemoryBudget budget(int memoryType)` | Budget des Heaps eines Memory-Types. | `memoryType`: Memory-Type | Budget | – |
| `int pageCount(int memoryType)` | Anzahl angelegter Pages eines Memory-Types. | `memoryType`: Memory-Type | Anzahl | – |
| `int dedicatedCount()` | Anzahl lebender Dedicated-Allocations. | – | Anzahl | – |
| `long usedBytes(int memoryType)` | In Pages belegte Bytes eines Memory-Types. | `memoryType`: Memory-Type | Bytes | – |
| `double fragmentation(int memoryType)` | Externe Fragmentierung eines Memory-Types: `1 − Σ größter freier Block / Σ freie Bytes` über alle Pages. | `memoryType`: Memory-Type | Anteil `0..1` | – |
| `double spanWaste(int memoryType)` | Verschnitt eines Memory-Types innerhalb der belegten Spannen: `1 − Σ belegte Bytes / Σ Spanne` über alle Pages (Fragmentierungsmaß nach Masmano et al.; siehe `TlsfAllocator#spanWaste()`). | `memoryType`: Memory-Type | Anteil `0..1` | – |
| `double totalWaste(int memoryType)` | Gesamtverschnitt eines Memory-Types inkl. internem Verschnitt: `1 − Σ angefragte Bytes / Σ Spanne`. | `memoryType`: Memory-Type | Anteil `0..1` | – |
| `long pageSize()` | Page-Größe. | – | Bytes | – |

## `VkMemoryAllocator.Allocation`

```text
static final record VkMemoryAllocator.Allocation
```

Ergebnis einer Allokation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `handle` | `long` | gepacktes Handle (für `free(Allocation)`) |
| `memoryType` | `int` | Memory-Type |
| `deviceMemory` | `long` | `VkDeviceMemory`-Handle |
| `offset` | `long` | Offset in der Geräteallokation |
| `size` | `long` | reservierte Bytes |
| `dedicated` | `boolean` | eigene Dedicated-Allocation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Allocation(long handle, int memoryType, long deviceMemory, long offset, long size, boolean dedicated)` | – | `handle`<br>`memoryType`<br>`deviceMemory`<br>`offset`<br>`size`<br>`dedicated` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long handle()` | – | – | – | – |
| `int memoryType()` | – | – | – | – |
| `long deviceMemory()` | – | – | – | – |
| `long offset()` | – | – | – | – |
| `long size()` | – | – | – | – |
| `boolean dedicated()` | – | – | – | – |

## `VkMemoryAllocator.DeviceMemory`

```text
static interface VkMemoryAllocator.DeviceMemory
```

SPI zum Gerätespeicher (`vkAllocateMemory`, `vkFreeMemory`, Budget-Abfrage).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int memoryTypeCount()` | Anzahl Memory-Types. | – | Anzahl (≤ 32) | – |
| `int heapIndex(int memoryType)` | Heap eines Memory-Types. | `memoryType`: Memory-Type | Heap-Index | – |
| `long allocate(int memoryType, long size)` | Allokiert Gerätespeicher. | `memoryType`: Memory-Type<br>`size`: Bytes | Handle oder `-1` bei `VK_ERROR_OUT_OF_DEVICE_MEMORY` | – |
| `void free(long memory)` | Gibt Gerätespeicher frei. | `memory`: Handle | – | – |
| `VkMemoryAllocator.MemoryBudget budget(int heap)` | Aktuelles Budget eines Heaps. | `heap`: Heap-Index | Budget | – |

## `VkMemoryAllocator.MemoryBudget`

```text
static final record VkMemoryAllocator.MemoryBudget
```

Budget eines Heaps laut `VkPhysicalDeviceMemoryBudgetPropertiesEXT`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `budget` | `long` | Bytes, die der Prozess nutzen sollte |
| `usage` | `long` | aktuell genutzte Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MemoryBudget(long budget, long usage)` | – | `budget`<br>`usage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long available()` | Noch verfügbare Bytes. | – | `max(0, budget − usage)` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long budget()` | – | – | – | – |
| `long usage()` | – | – | – | – |

## `VkMemoryAllocator.SimulatedDeviceMemory`

```text
static final class VkMemoryAllocator.SimulatedDeviceMemory implements VkMemoryAllocator.DeviceMemory
```

Headless Gerätespeicher mit festen Heap-Größen; Budget = Heap-Größe − Fremdnutzung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedDeviceMemory(long[] heapSizes, int[] typeToHeap)` | Erzeugt den Speicher. | `heapSizes`: Heap-Größen in Bytes<br>`typeToHeap`: Heap je Memory-Type | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int memoryTypeCount()` | – | – | – | – |
| `int heapIndex(int memoryType)` | – | `memoryType` | – | – |
| `long allocate(int memoryType, long size)` | – | `memoryType`<br>`size` | – | – |
| `void free(long memory)` | – | `memory` | – | – |
| `VkMemoryAllocator.MemoryBudget budget(int heap)` | – | `heap` | – | – |
| `void setExternalUsage(int heap, long bytes)` | Simuliert Speicherverbrauch anderer Prozesse (senkt das Budget). | `heap`: Heap<br>`bytes`: Fremdnutzung | – | – |
| `int allocateCalls()` | Anzahl erfolgreicher `vkAllocateMemory`-Aufrufe. | – | Anzahl | – |
| `int liveAllocations()` | Anzahl lebender Geräteallokationen. | – | Anzahl | – |

## `VkObjectNamer`

```text
final class VkObjectNamer
```

Ressourcen-Debugnamen und Command-Labels (`#4646`): Jedes über den Namer erzeugte Vulkan-Objekt (Images, Buffer, Pipelines, …) erhält automatisch einen `vkSetDebugUtilsObjectNameEXT`-Namen — ohne expliziten Namen einen generierten (`image_3`). Pro Render-Graph-Pass entsteht ein verschachteltes Label (`labeled(FrameGraph2D.PassExecutor)`, `scope(String)`). Nicht threadsicher: ein Namer gehört zu einem Aufzeichnungs-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VkObjectNamer(VulkanDevice device, DebugUtilsBackend backend)` | Erzeugt den Namer. | `device`: Gerät, über das Objekte erzeugt werden<br>`backend`: Debug-Utils-Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long create(VulkanObjectType type, String name)` | Erzeugt ein Objekt und benennt es. | `type`: Objekttyp<br>`name`: Anzeigename oder `null` für einen generierten Namen | Handle | – |
| `void name(VulkanObjectType type, long handle, String name)` | Benennt ein extern erzeugtes Objekt. | `type`: Objekttyp<br>`handle`: Handle<br>`name`: Anzeigename oder `null` für einen generierten Namen | – | – |
| `void destroy(long handle)` | Zerstört ein Objekt und entfernt es aus der Buchführung. | `handle`: Handle | – | – |
| `int namedCount(VulkanObjectType type)` | Liefert die Zahl benannter, lebender Objekte eines Typs. | `type`: Objekttyp | Anzahl | – |
| `double coverage(ToIntFunction<VulkanObjectType> liveCount, VulkanObjectType... types)` | Berechnet den Anteil benannter Objekte der angegebenen Typen gegenüber den insgesamt lebenden. | `liveCount`: Quelle der Gesamtzahl lebender Objekte je Typ (z. B. `driver::liveCount`)<br>`types`: betrachtete Typen | Anteil in \[0, 1\]; 1, wenn keine Objekte leben | – |
| `VkObjectNamer.Scope scope(String name)` | Öffnet ein verschachteltes Label (`vkCmdBeginDebugUtilsLabelEXT`). | `name`: Label-Name | Scope, der per `close()` das Label beendet | – |
| `int openDepth()` | Liefert die aktuelle Verschachtelungstiefe offener Labels. | – | Tiefe | – |
| `FrameGraph2D.PassExecutor labeled(FrameGraph2D.PassExecutor inner)` | Umhüllt einen Render-Graph-Pass-Executor: Pro Ausführung wird ein Label mit dem Pass-Namen geöffnet. | `inner`: eigentlicher Executor | Executor mit Label | – |

## `VkObjectNamer.Scope`

```text
final class VkObjectNamer.Scope implements AutoCloseable
```

Label-Scope; schließt das Label bei `close()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Beendet das Label. | – | – | – |

## `VkSwapchainManager`

```text
final class VkSwapchainManager implements AutoCloseable
```

Swapchain-Verwaltung mit Recreate-on-Resize (`#4632`). Behandelt `OUT_OF_DATE` (neu erzeugen und Acquire wiederholen) und `SUBOPTIMAL` (Frame noch zeigen, danach neu erzeugen), wählt Present-Modus (gewünschter Modus, sonst `FIFO`) und Surface-Format (HDR10, sonst scRGB, sonst SDR, wenn HDR gewünscht ist) und kommt mit Minimierung ohne Deadlock aus: Bei `0×0`-Surface wird kein Acquire abgesetzt (`Status#SKIPPED`), sonst nur mit endlicher Frist. Beim Neuerzeugen wird der Vorgänger übergeben, nach `vkDeviceWaitIdle` zerstört; es lebt nie mehr als eine Swapchain.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ACQUIRE_TIMEOUT_NANOS` | `long` | `50000000` | Frist eines Acquire-Aufrufs in Nanosekunden (verhindert Hängen bei plötzlicher Minimierung). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VkSwapchainManager(SwapchainDriver driver, SwapchainDriver.PresentMode preferred, boolean preferHdr)` | Erzeugt den Manager (die Swapchain entsteht beim ersten `acquire()`). | `driver`: Treiber<br>`preferred`: gewünschter Present-Modus (`FIFO` ist immer verfügbar und dient als Rückfall)<br>`preferHdr`: ob ein HDR-Format bevorzugt wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void requestResize()` | Meldet eine Größenänderung (aus dem Fenster-Callback, beliebiger Thread); die Swapchain wird beim nächsten `acquire()` neu erzeugt. | – | – | – |
| `VkSwapchainManager.Frame acquire()` | Holt den nächsten Frame; erzeugt die Swapchain bei Bedarf neu. | – | Frame; bei `Status#SKIPPED` darf nicht gerendert werden | – |
| `void present(VkSwapchainManager.Frame frame)` | Zeigt einen Frame an; `OUT_OF_DATE` und `SUBOPTIMAL` lösen das Neuerzeugen vor dem nächsten Acquire aus. | `frame`: Frame aus `acquire()` | – | `IllegalArgumentException`: wenn der Frame nicht gerendert werden sollte |
| `int width()` | Aktuelle Breite der Swapchain. | – | Breite oder `0` vor dem ersten Acquire | – |
| `int height()` | Aktuelle Höhe der Swapchain. | – | Höhe oder `0` vor dem ersten Acquire | – |
| `SwapchainDriver.SurfaceFormat format()` | Gewähltes Surface-Format. | – | Format oder `null` vor dem ersten Acquire | – |
| `SwapchainDriver.PresentMode presentMode()` | Gewählter Present-Modus. | – | Modus oder `null` vor dem ersten Acquire | – |
| `int recreateCount()` | Anzahl bisheriger Neuerzeugungen (inklusive der ersten Erzeugung). | – | Anzahl | – |
| `void close()` | Zerstört die Swapchain. | – | – | – |

## `VkSwapchainManager.Frame`

```text
static final record VkSwapchainManager.Frame
```

Ein geholter Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `status` | `VkSwapchainManager.Status` | Zustand |
| `imageIndex` | `int` | Index des Images oder `-1` |
| `width` | `int` | Breite der Swapchain |
| `height` | `int` | Höhe der Swapchain |
| `recreated` | `boolean` | ob für diesen Frame die Swapchain neu erzeugt wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(VkSwapchainManager.Status status, int imageIndex, int width, int height, boolean recreated)` | – | `status`<br>`imageIndex`<br>`width`<br>`height`<br>`recreated` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VkSwapchainManager.Status status()` | – | – | – | – |
| `int imageIndex()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `boolean recreated()` | – | – | – | – |

## `VkSwapchainManager.Status`

```text
static final enum VkSwapchainManager.Status
```

Zustand eines Frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RENDER` | Ein Image wurde geholt; es kann gerendert werden. |
| `SKIPPED` | Fenster minimiert, kein Image frei oder die Surface ändert sich noch: Frame überspringen, Events weiter pumpen, später erneut versuchen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VkSwapchainManager.Status[] values()` | – | – | – | – |
| `static VkSwapchainManager.Status valueOf(String name)` | – | `name` | – | – |

## `VolumetricCloudPass`

```text
final class VolumetricCloudPass implements AutoCloseable
```

Volumetrische Wolken per Raymarching mit Worley/Perlin-Dichte und Wetterkarte (`#1712`). Zwei Schichten, Vorwärtsstreuung (Silberrand) und Powder-Effekt. Je Frame wird nur eines der 4×4 Subpixel des Wolkenpuffers (halbe Bildauflösung) marschiert; die übrigen werden aus dem Verlauf reprojiziert. Eine Schattenkarte liefert die Transmission zur Sonne am Boden. Verlangt einen aktuellen GL-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SHADOW_SIZE` | `int` | `256` | Kantenlänge der Bodenschattenkarte in Texeln. |
| `SHADOW_EXTENT` | `float` | `8000.0` | Von der Schattenkarte abgedeckte Weltbreite. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VolumetricCloudPass(int width, int height, long seed)` | Erzeugt Rauschtexturen und Puffer. | `width`: Bildbreite<br>`height`: Bildhöhe<br>`seed`: Zufalls-Seed | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(VolumetricCloudPass.View view, Vector3f sun, float windX, float windZ, int targetFbo)` | Rechnet Wolken, Bodenschatten und das Himmelsbild eines Frames. | `view`: Kamera<br>`sun`: Richtung zur Sonne (`y > 0`)<br>`windX`: bisher zurückgelegte Windstrecke X<br>`windZ`: bisher zurückgelegte Windstrecke Z<br>`targetFbo`: Ziel in Bildauflösung | – | – |
| `int cloudTexture()` | Wolkenpuffer des letzten Frames (`rgb` Streulicht, `a` Transmission). | – | Textur-ID | – |
| `int shadowTexture()` | Wolkenschattenkarte am Boden (`r` = Sonnentransmission). | – | Textur-ID | – |
| `void close()` | – | – | – | – |

## `VolumetricCloudPass.View`

```text
static final record VolumetricCloudPass.View
```

Kamerabasis eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vector3f` | Position |
| `forward` | `Vector3f` | Blickrichtung (normiert) |
| `right` | `Vector3f` | rechts (normiert) |
| `up` | `Vector3f` | oben (normiert) |
| `tanHalfFovY` | `float` | `tan(fov/2)` vertikal |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `View(Vector3f position, Vector3f forward, Vector3f right, Vector3f up, float tanHalfFovY)` | – | `position`<br>`forward`<br>`right`<br>`up`<br>`tanHalfFovY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f position()` | – | – | – | – |
| `Vector3f forward()` | – | – | – | – |
| `Vector3f right()` | – | – | – | – |
| `Vector3f up()` | – | – | – | – |
| `float tanHalfFovY()` | – | – | – | – |

## `VoronoiShatterPass`

```text
final class VoronoiShatterPass
```

Prozeduraler Voronoi-Bruch (`#1469`): Zerlegt ein Sprite in `cells x cells` Scherben, verschiebt sie und bricht das Licht an den Kanten. Die Stützpunkte stammen aus einem Ganzzahl-Hash über Zelle und Saat (reproduzierbar auf CPU und GPU) und wiederholen sich mit der Gitterweite, die Grenzen schließen also an den Rändern nahtlos ab. Ohne Versatz und Brechung entsteht bitgenau das Originalbild.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uSprite; uniform int uCells; uniform uint uSeed; uniform float uExplode; uniform float uRefract; uniform float uEdgeWidth; uniform int uDebug; out vec4 fragColor; uint hash(ivec2 c, uint salt) { uvec2 w = uvec2((c % uCells + uCells) % uCells); uint h = (w.x * 1597334673u) ^ (w.y * 3812015801u) ^ ((uSeed + salt) * 2654435761u); h *= 1274126177u; return h ^ (h >> 16u); } vec2 site(ivec2 c, uint salt) { uint h = hash(c, salt); return vec2(float(h & 0xFFFFu), float(h >> 16u)) / 65536.0; } ivec2 nearest(vec2 p, out vec2 delta) { ivec2 base = ivec2(floor(p)); float best = 1e9; ivec2 cell = base; for (int y = -2; y <= 2; y++) { for (int x = -2; x <= 2; x++) { ivec2 c = base + ivec2(x, y); vec2 r = vec2(c) + site(c, 0u) - p; float d = dot(r, r); if (d < best) { best = d; cell = c; delta = r; } } } return cell; } vec3 edge(vec2 p, ivec2 cell, vec2 delta) { float best = 1e9; vec2 normal = vec2(0.0); for (int y = -2; y <= 2; y++) { for (int x = -2; x <= 2; x++) { ivec2 c = cell + ivec2(x, y); if (c != cell) { vec2 r = vec2(c) + site(c, 0u) - p; vec2 n = normalize(r - delta); float d = dot(0.5 * (delta + r), n); if (d < best) { best = d; normal = n; } } } } return vec3(normal, best); } void main() { vec2 p = vUv * float(uCells); vec2 delta; ivec2 base = ivec2(floor(p)); bool found = uExplode <= 0.0; vec2 q = p; ivec2 cell = nearest(p, delta); for (int y = -2; y <= 2 && !found; y++) { for (int x = -2; x <= 2 && !found; x++) { ivec2 c = base + ivec2(x, y); vec2 candidate = p - (site(c, 7u) * 2.0 - 1.0) * uExplode; vec2 d; if (nearest(candidate, d) == c && all(greaterThanEqual(candidate, vec2(0.0))) && all(lessThanEqual(candidate, vec2(float(uCells))))) { found = true; q = candidate; cell = c; delta = d; } } } if (!found) { fragColor = vec4(0.0); return; } vec3 e = edge(q, cell, delta); if (uDebug == 1) { fragColor = vec4(vec2((cell % uCells + uCells) % uCells), e.z, 1.0); return; } vec2 bend = e.z < uEdgeWidth ? e.xy * uRefract * (1.0 - e.z / uEdgeWidth) : vec2(0.0); fragColor = texture(uSprite, q / float(uCells) + bend); } "` | Fragment-Shader. `uExplode` ist der größte Scherbenversatz in Zellbreiten (höchstens 1), `uRefract` die Verschiebung der Abtastung innerhalb `uEdgeWidth` (Zelleinheiten). `uDebug = 1` schreibt Zellindex `(x, y)` und Kantenabstand statt Farbe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int cellAt(float u, float v, int cells, int seed)` | CPU-Referenz der Zellzuordnung. | `u`: U in `[0, 1]`<br>`v`: V in `[0, 1]`<br>`cells`: Zellen je Achse<br>`seed`: Zufallssaat | Index `y * cells + x` der (umgebrochenen) Zelle | – |

## `VrsFocusPass`

```text
final class VrsFocusPass
```

Variable-Rate-Shading-Maske für den Vignette-Rand (`#1614`). Die Klasse berechnet, welche 2x2-Pixelblöcke außerhalb einer elliptischen Fokuszone liegen und grob schattiert werden dürfen. Eine Hardware-VRS-Anbindung und eine Messung der Fragment-Zeit enthält sie nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COARSE_BLOCK` | `int` | `2` | Kantenlänge eines Grobblocks in Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VrsFocusPass(int width, int height, double innerRadius)` | Berechnet die Maske. Der Radius ist normiert, sodass die Bildmitte 0 und die Ecken 1 ergeben. | `width`: Bildbreite in Pixeln (&gt; 0)<br>`height`: Bildhöhe in Pixeln (&gt; 0)<br>`innerRadius`: Radius der Fokuszone in (0, 1\]; Blöcke außerhalb werden grob geschattiert | `IllegalArgumentException`: bei ungültiger Größe oder ungültigem Radius |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int blocksX()` | Anzahl Blöcke in x-Richtung. | – | Blockanzahl x | – |
| `int blocksY()` | Anzahl Blöcke in y-Richtung. | – | Blockanzahl y | – |
| `boolean isCoarse(int bx, int by)` | Ob ein Block grob schattiert wird. | `bx`: Blockspalte<br>`by`: Blockzeile | true, wenn der Block außerhalb der Fokuszone liegt | `IndexOutOfBoundsException`: bei Koordinaten außerhalb der Maske |
| `double coarseFraction()` | Anteil grob schattierter Blöcke. | – | Anteil in \[0, 1\] | – |

## `VulkanBarrierExecutor`

```text
final class VulkanBarrierExecutor
```

Führt einen `BarrierPlanner.Plan` über echte Vulkan-1.3-Sync2-Befehle (`vkCmdPipelineBarrier2`, `vkCmdSetEvent2`, `vkCmdWaitEvents2`) auf einem `VkCommandBuffer` aus (`#4634`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long[] createEvents(VkDevice device, BarrierPlanner.Plan plan)` | Erzeugt je Split-Barriere des Plans ein `VkEvent` (`VK_EVENT_CREATE_DEVICE_ONLY_BIT`). | `device`: logisches Vulkan-Gerät<br>`plan`: Barrierenplan | Array der Event-Handles (Länge `plan.splitCount()`) | – |
| `static void destroyEvents(VkDevice device, long[] events)` | Zerstört alle zuvor mit `createEvents` erzeugten Events. | `device`: logisches Vulkan-Gerät<br>`events`: Event-Handles | – | – |
| `static int recordBeforePass(VkCommandBuffer commandBuffer, BarrierPlanner.Plan plan, int passIndex, Map<String, VulkanBarrierExecutor.ImageResource> images, long[] events, boolean swapchainEnabled)` | Zeichnet alle Befehle des Plans auf, die vor Pass `passIndex` liegen (`passes.size()` = nach dem letzten Pass). | `commandBuffer`: aktiver primärer Command-Buffer (außerhalb von Dynamic Rendering)<br>`plan`: Barrierenplan<br>`passIndex`: Pass-Position<br>`images`: Zuordnung Ressourcenname → `ImageResource`<br>`events`: Event-Handles aus `createEvents`<br>`swapchainEnabled`: `true`, wenn `VK_KHR_swapchain` aktiv ist | Anzahl aufgezeichneter Vulkan-Synchronisationsbefehle | – |
| `static int toVkLayout(BarrierPlanner.Layout layout, boolean swapchainEnabled)` | Übersetzt ein `BarrierPlanner.Layout` in das entsprechende `VkImageLayout`. | `layout`: Planer-Layout<br>`swapchainEnabled`: `true`, wenn `VK_KHR_swapchain` auf dem Gerät aktiviert ist | `VkImageLayout`-Konstante | – |

## `VulkanBarrierExecutor.ImageResource`

```text
static final record VulkanBarrierExecutor.ImageResource
```

Zuordnung eines Ressourcennamens aus dem `BarrierPlanner` auf ein echtes Vulkan-Image samt Aspect-Mask.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `image` | `long` | `VkImage`-Handle |
| `aspectMask` | `int` | `VK_IMAGE_ASPECT_COLOR_BIT` oder `VK_IMAGE_ASPECT_DEPTH_BIT` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImageResource(long image, int aspectMask)` | – | `image`<br>`aspectMask` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long image()` | – | – | – | – |
| `int aspectMask()` | – | – | – | – |

## `VulkanBindlessDescriptorHeap`

```text
final class VulkanBindlessDescriptorHeap implements AutoCloseable
```

Echte Vulkan-1.2/1.3-Anbindung des `BindlessDescriptorHeap` über Descriptor-Indexing (`#4623`). Erzeugt genau ein globales `VkDescriptorSet` mit drei `UPDATE_AFTER_BIND | PARTIALLY_BOUND | UPDATE_UNUSED_WHILE_PENDING`-Bindings (0: `SAMPLED_IMAGE`, 1: `STORAGE_BUFFER`, 2: `SAMPLER`). Die 32-Bit-Handle-Vergabe, Generationsprüfung und das verzögerte Slot-Recycling nach `retireFrames(long)` delegiert diese Klasse an `BindlessDescriptorHeap`; jeder Slot-Eintrag wird per `vkUpdateDescriptorSets` in das Vulkan-Set geschrieben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanBindlessDescriptorHeap(VulkanDevice device, int capacityPerType)` | Erzeugt den Bindless-Heap mit gleicher Kapazität je Binding. | `device`: Vulkan-Gerät mit `VulkanFeature#DESCRIPTOR_INDEXING`<br>`capacityPerType`: Einträge je Binding | – |
| `VulkanBindlessDescriptorHeap(VulkanDevice device, int sampledImageCapacity, int storageBufferCapacity, int samplerCapacity)` | Erzeugt den Bindless-Heap mit getrennt konfigurierbaren Kapazitäten je Binding. | `device`: Vulkan-Gerät mit `VulkanFeature#DESCRIPTOR_INDEXING`<br>`sampledImageCapacity`: Kapazität für Binding 0 (`SAMPLED_IMAGE`)<br>`storageBufferCapacity`: Kapazität für Binding 1 (`STORAGE_BUFFER`)<br>`samplerCapacity`: Kapazität für Binding 2 (`SAMPLER`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanBindlessDescriptorHeap.Limits queryLimits(VulkanDevice device)` | Fragt die Descriptor-Indexing-Grenzen des physischen Geräts ab. | `device`: Vulkan-Gerät mit `LwjglVulkanDriver` | Gerätegrenzen | – |
| `int allocateSampledImage(long imageView)` | Belegt einen Sampled-Image-Slot und schreibt den Descriptor per `vkUpdateDescriptorSets`. | `imageView`: `VkImageView`-Handle (Image muss beim Sampling in `SHADER_READ_ONLY_OPTIMAL` sein) | 32-Bit-Handle für Push-Constants/Buffer | – |
| `int[] allocateSampledImages(long[] imageViews)` | Belegt viele Sampled-Image-Slots auf einmal und schreibt die Descriptoren gebündelt über `vkUpdateDescriptorSets`. | `imageViews`: Array der `VkImageView`-Handles | zugehörige 32-Bit-Handles | – |
| `void updateSampledImage(int handle, long imageView)` | Aktualisiert das `VkImageView` eines bestehenden Sampled-Image-Handles (Update-after-bind). | `handle`: gültiges Handle<br>`imageView`: neues `VkImageView`-Handle | – | – |
| `int allocateStorageBuffer(long buffer, long offset, long range)` | Belegt einen Storage-Buffer-Slot und schreibt den Descriptor. | `buffer`: `VkBuffer`-Handle<br>`offset`: Byte-Offset<br>`range`: Größe in Bytes oder `VK_WHOLE_SIZE` | 32-Bit-Handle | – |
| `int allocateSampler(long sampler)` | Belegt einen Sampler-Slot und schreibt den Descriptor. | `sampler`: `VkSampler`-Handle | 32-Bit-Handle | – |
| `void release(int handle, long lastUsedInFrame)` | Merkt ein Handle zur Freigabe vor; der Slot wird erst nach `retireFrames(long)` recycelt. | `handle`: Handle<br>`lastUsedInFrame`: Frame-Nummer der letzten GPU-Nutzung | – | – |
| `int retireFrames(long completedFrame)` | Gibt alle vorgemerkten Slots bis einschließlich `completedFrame` zur Wiederverwendung frei. | `completedFrame`: abgeschlossene Frame-Nummer (z. B. Wert der Grafik-Timeline) | Anzahl recycelter Slots | – |
| `void bind(VkCommandBuffer commandBuffer, long pipelineLayout, int bindPoint)` | Bindet das globale Bindless-Set an Set 0 des Command-Buffers und zählt die Bindung im `logicalHeap()`. | `commandBuffer`: Command-Buffer<br>`pipelineLayout`: Pipeline-Layout, das `descriptorSetLayout()` an Set 0 nutzt<br>`bindPoint`: `VK_PIPELINE_BIND_POINT_GRAPHICS` oder `VK_PIPELINE_BIND_POINT_COMPUTE` | – | – |
| `BindlessDescriptorHeap logicalHeap()` | Zugrunde liegende logische Slot-Verwaltung. | – | `BindlessDescriptorHeap` | – |
| `long descriptorSetLayout()` | `VkDescriptorSetLayout`-Handle des globalen Sets. | – | Handle | – |
| `long descriptorSet()` | `VkDescriptorSet`-Handle des globalen Sets. | – | Handle | – |
| `int sampledImageCapacity()` | Kapazität für Sampled-Images (Binding 0). | – | Kapazität | – |
| `int storageBufferCapacity()` | Kapazität für Storage-Buffer (Binding 1). | – | Kapazität | – |
| `int samplerCapacity()` | Kapazität für Sampler (Binding 2). | – | Kapazität | – |
| `int setBindCount()` | Anzahl bisheriger `bind`-Aufrufe. | – | Set-Bindungen | – |
| `void close()` | Zerstört Descriptor-Pool und Descriptor-Set-Layout. | – | – | – |

## `VulkanBindlessDescriptorHeap.Limits`

```text
static final record VulkanBindlessDescriptorHeap.Limits
```

Vom physischen Gerät gemeldete Descriptor-Indexing-Grenzen (auf `BindlessDescriptorHeap#MAX_DESCRIPTORS` begrenzt).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxSampledImages` | `int` | maximal erlaubte Sampled-Images im Update-after-bind-Set |
| `maxStorageBuffers` | `int` | maximal erlaubte Storage-Buffer im Update-after-bind-Set |
| `maxSamplers` | `int` | maximal erlaubte Sampler im Update-after-bind-Set |
| `maxTotalDescriptors` | `int` | maximale Gesamtzahl über alle Update-after-bind-Pools |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Limits(int maxSampledImages, int maxStorageBuffers, int maxSamplers, int maxTotalDescriptors)` | – | `maxSampledImages`<br>`maxStorageBuffers`<br>`maxSamplers`<br>`maxTotalDescriptors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int maxSampledImages()` | – | – | – | – |
| `int maxStorageBuffers()` | – | – | – | – |
| `int maxSamplers()` | – | – | – | – |
| `int maxTotalDescriptors()` | – | – | – | – |

## `VulkanDevice`

```text
final class VulkanDevice implements AutoCloseable
```

Vulkan-1.3-Backend-Kern: Instance, Wahl des physischen Geräts, Queue-Familien (Graphics/Compute/Transfer) und logisches Gerät mit Feature-Chain (`#4622`). Die Auswahl- und Aufbaulogik ist reines Java und arbeitet gegen die SPI `VulkanDriver`; der Build liefert nur die headless Referenz `HeadlessVulkanDriver` mit. Ablauf von `create`: • `vkCreateInstance` mit API 1.3 (optional mit Validation-Layern), • Gerätewahl: Vulkan ≥ 1.3, alle geforderten Merkmale, mindestens eine Grafik-Queue; Präferenz diskret → integriert → virtuell → CPU, bei Gleichstand höhere API-Version, • Queue-Familien: Grafik; Compute bevorzugt asynchron (ohne Grafik-Bit); Transfer bevorzugt dediziert (weder Grafik noch Compute) — sonst Rückfall auf eine gemeinsame Familie, • Feature-Chain nach Struktur gruppiert (`VkPhysicalDeviceVulkan12Features` → `VkPhysicalDeviceVulkan13Features`) plus Extensions wie `VK_EXT_memory_budget`. `close()` zerstört alle über `createObject` angelegten Objekte, dann Gerät und Instance.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `API_VERSION_1_3` | `int` | – | `VK_API_VERSION_1_3`. |
| `DEFAULT_FEATURES` | `Set<VulkanFeature>` | – | Standardmerkmale des KAGAYAKI-Vulkan-Pfads. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanDevice create(VulkanDriver driver, String applicationName, Set<VulkanFeature> required, boolean validation)` | Initialisiert Instance und logisches Gerät. | `driver`: Loader-SPI<br>`applicationName`: Anwendungsname<br>`required`: geforderte Merkmale<br>`validation`: Validation-Layer aktivieren | Gerät | `VulkanUnavailableException`: ohne Loader oder ohne geeignetes Gerät |
| `static VulkanPhysicalDeviceInfo selectPhysicalDevice(List<VulkanPhysicalDeviceInfo> candidates, Set<VulkanFeature> required)` | Wählt das beste geeignete physische Gerät. | `candidates`: Geräte<br>`required`: geforderte Merkmale | Gerät oder `null`, wenn keines geeignet ist | – |
| `static VulkanDevice.QueueFamilies selectQueueFamilies(VulkanPhysicalDeviceInfo device)` | Wählt Grafik-, Compute- und Transfer-Familie. | `device`: physisches Gerät | Familien | `IllegalArgumentException`: ohne Grafik-Familie |
| `static List<VulkanDriver.FeatureStruct> buildFeatureChain(Set<VulkanFeature> features)` | Baut die `pNext`-Feature-Chain, gruppiert nach Struktur in aufsteigender Kern-Version. | `features`: Merkmale | Chain (ohne reine Extensions) | – |
| `long createObject(VulkanObjectType type)` | Erzeugt ein Kind-Objekt, das beim `close()` automatisch zerstört wird. | `type`: Objekttyp | Handle | – |
| `void destroyObject(long handle)` | Zerstört ein Kind-Objekt vorzeitig. | `handle`: Handle | – | – |
| `VulkanDriver driver()` | Treiber-SPI. | – | Treiber | – |
| `VulkanPhysicalDeviceInfo physicalDevice()` | Gewähltes physisches Gerät. | – | Gerät | – |
| `VulkanDevice.QueueFamilies queueFamilies()` | Gewählte Queue-Familien. | – | Familien | – |
| `Set<VulkanFeature> enabledFeatures()` | Aktivierte Merkmale. | – | Merkmale | – |
| `boolean isEnabled(VulkanFeature feature)` | Prüft ein aktiviertes Merkmal. | `feature`: Merkmal | `true`, wenn aktiviert | – |
| `List<VulkanDriver.FeatureStruct> featureChain()` | Verwendete Feature-Chain. | – | Chain | – |
| `List<String> extensions()` | Aktivierte Geräte-Extensions. | – | Extensions | – |
| `long handle()` | Logisches Geräte-Handle. | – | Handle | – |
| `boolean isClosed()` | Gibt an, ob das Gerät bereits zerstört ist. | – | `true` nach `close()` | – |
| `void close()` | Zerstört Kind-Objekte (in umgekehrter Erzeugungsreihenfolge), Gerät und Instance. | – | – | – |

## `VulkanDevice.QueueFamilies`

```text
static final record VulkanDevice.QueueFamilies
```

Gewählte Queue-Familien.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `graphics` | `int` | Grafik-Familie |
| `compute` | `int` | Compute-Familie |
| `transfer` | `int` | Transfer-Familie |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueFamilies(int graphics, int compute, int transfer)` | – | `graphics`<br>`compute`<br>`transfer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean asyncCompute()` | Gibt an, ob Compute auf einer eigenen Familie läuft. | – | `true` bei asynchronem Compute | – |
| `boolean dedicatedTransfer()` | Gibt an, ob Transfers auf einer eigenen Familie laufen. | – | `true` bei dedizierter Transfer-Familie | – |
| `List<Integer> distinct()` | Liefert die verschiedenen Familien in der Reihenfolge Grafik, Compute, Transfer. | – | eindeutige Familienindizes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int graphics()` | – | – | – | – |
| `int compute()` | – | – | – | – |
| `int transfer()` | – | – | – | – |

## `VulkanDevice.VulkanUnavailableException`

```text
static final class VulkanDevice.VulkanUnavailableException extends RuntimeException
```

Kein passendes Gerät bzw. kein Loader vorhanden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanUnavailableException(String message, Throwable cause)` | Erzeugt die Ausnahme. | `message`: Grund<br>`cause`: Ursache oder `null` | – |

## `VulkanDriver`

```text
interface VulkanDriver
```

Service-Provider-Schnittstelle zum Vulkan-Loader (`#4622`). Ein natives Backend (LWJGL-`vulkan`-Bindings bzw. FFM gegen `libvulkan`/MoltenVK) bildet diese Aufrufe eins zu eins auf `vkCreateInstance`, `vkEnumeratePhysicalDevices`, `vkCreateDevice`, `vkCreate*`/`vkDestroy*` und den `VK_EXT_debug_utils`-Messenger ab. Der Build enthält bewusst keine `lwjgl-vulkan`-Abhängigkeit; mitgeliefert wird die headless Referenz `HeadlessVulkanDriver`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String loaderName()` | Name des Loaders bzw. der Implementierung. | – | Name | – |
| `boolean loaderAvailable()` | Gibt an, ob die Loader-Bibliothek (`libvulkan`, `vulkan-1.dll`, MoltenVK) geladen werden konnte. | – | `true`, wenn verfügbar | – |
| `long createInstance(String applicationName, int apiVersion, boolean validation)` | Erzeugt eine Instance. | `applicationName`: Anwendungsname<br>`apiVersion`: angeforderte API-Version<br>`validation`: ob die Validation-Layer (inkl. Synchronization-Validation) aktiviert werden | Instance-Handle | `VulkanException`: wenn kein Loader vorhanden ist (`VK_ERROR_INCOMPATIBLE_DRIVER`) |
| `List<VulkanPhysicalDeviceInfo> enumeratePhysicalDevices(long instance)` | Zählt die physischen Geräte auf. | `instance`: Instance | Geräte | – |
| `long createDevice(long instance, VulkanPhysicalDeviceInfo physical, List<VulkanDriver.QueueRequest> queues, List<VulkanDriver.FeatureStruct> featureChain, List<String> extensions)` | Erzeugt ein logisches Gerät. | `instance`: Instance<br>`physical`: physisches Gerät<br>`queues`: Queue-Anforderungen<br>`featureChain`: Feature-Chain<br>`extensions`: Geräte-Extensions | Device-Handle | `VulkanException`: bei `VK_ERROR_FEATURE_NOT_PRESENT` u. ä. |
| `long createObject(long device, VulkanObjectType type)` | Erzeugt ein Kind-Objekt eines Geräts. | `device`: Gerät<br>`type`: Objekttyp | Handle | – |
| `void destroyObject(long device, long handle)` | Zerstört ein Kind-Objekt. | `device`: Gerät<br>`handle`: Objekt-Handle | – | – |
| `void destroyDevice(long device)` | Zerstört ein logisches Gerät (`vkDestroyDevice`). | `device`: Gerät | – | – |
| `void destroyInstance(long instance)` | Zerstört eine Instance. | `instance`: Instance | – | – |
| `List<String> validationMessages()` | Bisher gemeldete Validation-Meldungen (Fehler und Warnungen der Validation-Layer). | – | Meldungen in Meldungsreihenfolge | – |

## `VulkanDriver.FeatureStruct`

```text
static final record VulkanDriver.FeatureStruct
```

Ein Glied der `pNext`-Feature-Chain von `VkDeviceCreateInfo`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `structure` | `String` | Strukturname (z. B. `VkPhysicalDeviceVulkan13Features`) |
| `enabled` | `Set<VulkanFeature>` | in dieser Struktur eingeschaltete Merkmale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FeatureStruct(String structure, Set<VulkanFeature> enabled)` | Validiert und kopiert die Werte. | `structure`: Strukturname<br>`enabled`: Merkmale | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String structure()` | – | – | – | – |
| `Set<VulkanFeature> enabled()` | – | – | – | – |

## `VulkanDriver.QueueRequest`

```text
static final record VulkanDriver.QueueRequest
```

Anforderung von Queues einer Familie (`VkDeviceQueueCreateInfo`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `familyIndex` | `int` | Familienindex |
| `queueCount` | `int` | Anzahl Queues |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueRequest(int familyIndex, int queueCount)` | – | `familyIndex`<br>`queueCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int familyIndex()` | – | – | – | – |
| `int queueCount()` | – | – | – | – |

## `VulkanDriver.VulkanException`

```text
static final class VulkanDriver.VulkanException extends RuntimeException
```

Fehler eines Vulkan-Aufrufs (`VkResult` ungleich `VK_SUCCESS`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung inkl. `VkResult` | – |

## `VulkanDynamicRenderer`

```text
final class VulkanDynamicRenderer implements AutoCloseable
```

Führt aufgezeichnete `DynamicRenderingEncoder.Command`s auf einem echten Vulkan-1.3-Gerät per `vkCmdBeginRendering` ohne `VkRenderPass`- oder `VkFramebuffer`-Objekte aus (`#4627`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanDynamicRenderer(VulkanDevice device)` | Erzeugt den Dynamic-Rendering-Ausführer für ein Vulkan-1.3-Gerät. | `device`: Gerät mit `LwjglVulkanDriver`, `VulkanFeature#DYNAMIC_RENDERING` und `VulkanFeature#SYNCHRONIZATION_2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long ensurePipeline(GpuTextureFormat format, RenderBlendMode blend)` | Erzeugt bei Bedarf eine Dynamic-Rendering-Pipeline (mit `VkPipelineRenderingCreateInfo`, ohne `VkRenderPass`) für Format und Mischmodus. | `format`: Farbziel-Format<br>`blend`: Mischmodus | `VkPipeline`-Handle | – |
| `int pipelineCount()` | Anzahl bisher erzeugter Vulkan-Pipelines. | – | Anzahl | – |
| `void execute(List<DynamicRenderingEncoder.Command> commands, RenderTarget target)` | Führt die aufgezeichneten Dynamic-Rendering-Befehle auf der GPU aus und liest das Ergebnis in `target` zurück (inklusive vertikalem Flip in die OpenGL-Konvention von `RenderTarget`). | `commands`: aufgezeichnete Befehle eines `DynamicRenderingEncoder`<br>`target`: Ausgabe-Ziel | – | – |
| `void close()` | Gibt alle Pipelines, Shader, Puffer, Images und den Command-Pool frei. | – | – | – |

## `VulkanFeature`

```text
final enum VulkanFeature
```

Für KAGAYAKI relevante Vulkan-Gerätemerkmale samt Feature-Struktur bzw. Extension, über die sie aktiviert werden (`#4622`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DYNAMIC_RENDERING` | `dynamicRendering` (Vulkan 1.3) — Rendering ohne `VkRenderPass`/`VkFramebuffer`. |
| `SYNCHRONIZATION_2` | `synchronization2` (Vulkan 1.3) — `vkQueueSubmit2` und 64-Bit-Stage-Masks. |
| `TIMELINE_SEMAPHORE` | `timelineSemaphore` (Vulkan 1.2). |
| `DESCRIPTOR_INDEXING` | `descriptorIndexing` inkl. `UPDATE_AFTER_BIND` und `PARTIALLY_BOUND` (Vulkan 1.2). |
| `BUFFER_DEVICE_ADDRESS` | `bufferDeviceAddress` (Vulkan 1.2). |
| `MEMORY_BUDGET` | Speicherbudget-Abfrage über die Geräte-Extension `VK_EXT_memory_budget`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanFeature[] values()` | – | – | – | – |
| `static VulkanFeature valueOf(String name)` | – | `name` | – | – |
| `String featureStructure()` | Name der `pNext`-Feature-Struktur, in der das Merkmal eingeschaltet wird. | – | Strukturname oder `null` bei reinen Extensions | – |
| `String extension()` | Name der zu aktivierenden Geräte-Extension. | – | Extension-Name oder `null` bei Kern-Merkmalen | – |
| `int minMinorVersion()` | Kleinste Vulkan-1.x-Minor-Version, ab der das Merkmal zum Kern gehört. | – | Minor-Version (`0` für Extensions) | – |

## `VulkanObjectType`

```text
final enum VulkanObjectType
```

Vulkan-Objekttypen, die ein `VulkanDriver` je Gerät buchführt (`#4622`, `#4627`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMAGE` | `VkImage`. |
| `IMAGE_VIEW` | `VkImageView`. |
| `BUFFER` | `VkBuffer`. |
| `DEVICE_MEMORY` | `VkDeviceMemory`. |
| `SAMPLER` | `VkSampler`. |
| `PIPELINE` | `VkPipeline`. |
| `PIPELINE_LAYOUT` | `VkPipelineLayout`. |
| `DESCRIPTOR_SET_LAYOUT` | `VkDescriptorSetLayout`. |
| `DESCRIPTOR_POOL` | `VkDescriptorPool`. |
| `SEMAPHORE` | `VkSemaphore` (binär oder Timeline). |
| `COMMAND_POOL` | `VkCommandPool`. |
| `COMMAND_BUFFER` | `VkCommandBuffer`. |
| `QUEUE` | `VkQueue`. |
| `EVENT` | `VkEvent`. |
| `SHADER_MODULE` | `VkShaderModule`. |
| `DESCRIPTOR_SET` | `VkDescriptorSet`. |
| `RENDER_PASS` | `VkRenderPass` — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. |
| `FRAMEBUFFER` | `VkFramebuffer` — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanObjectType[] values()` | – | – | – | – |
| `static VulkanObjectType valueOf(String name)` | – | `name` | – | – |

## `VulkanPhysicalDeviceInfo`

```text
final record VulkanPhysicalDeviceInfo
```

Beschreibung eines physischen Vulkan-Geräts, wie sie `vkGetPhysicalDeviceProperties2`, `vkGetPhysicalDeviceQueueFamilyProperties` und `vkGetPhysicalDeviceFeatures2` liefern (`#4622`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Gerätename |
| `type` | `VulkanPhysicalDeviceInfo.DeviceType` | Gerätetyp |
| `apiVersion` | `int` | unterstützte API-Version (gepackt, siehe `apiVersion(int, int, int)`) |
| `queueFamilies` | `List<VulkanPhysicalDeviceInfo.QueueFamily>` | Queue-Familien in Indexreihenfolge |
| `features` | `Set<VulkanFeature>` | unterstützte Merkmale |
| `maxImageDimension2D` | `int` | maximale 2D-Bildkantenlänge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanPhysicalDeviceInfo(String name, VulkanPhysicalDeviceInfo.DeviceType type, int apiVersion, List<VulkanPhysicalDeviceInfo.QueueFamily> queueFamilies, Set<VulkanFeature> features, int maxImageDimension2D)` | Validiert und kopiert die Werte. | `name`: Gerätename<br>`type`: Gerätetyp<br>`apiVersion`: API-Version<br>`queueFamilies`: Queue-Familien<br>`features`: Merkmale<br>`maxImageDimension2D`: maximale Bildkantenlänge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int apiVersion(int major, int minor, int patch)` | Packt eine Version wie `VK_MAKE_API_VERSION(0, major, minor, patch)`. | `major`: Major-Version<br>`minor`: Minor-Version<br>`patch`: Patch-Version | gepackte Version | – |
| `static int major(int version)` | Major-Version einer gepackten Version. | `version`: gepackte Version | Major | – |
| `static int minor(int version)` | Minor-Version einer gepackten Version. | `version`: gepackte Version | Minor | – |
| `boolean supportsVulkan13()` | Prüft, ob das Gerät mindestens Vulkan 1.3 unterstützt. | – | `true` ab 1.3 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VulkanPhysicalDeviceInfo.DeviceType type()` | – | – | – | – |
| `int apiVersion()` | – | – | – | – |
| `List<VulkanPhysicalDeviceInfo.QueueFamily> queueFamilies()` | – | – | – | – |
| `Set<VulkanFeature> features()` | – | – | – | – |
| `int maxImageDimension2D()` | – | – | – | – |

## `VulkanPhysicalDeviceInfo.DeviceType`

```text
static final enum VulkanPhysicalDeviceInfo.DeviceType
```

Gerätetyp (`VkPhysicalDeviceType`); die Reihenfolge entspricht absteigender Präferenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DISCRETE_GPU` | Diskrete GPU. |
| `INTEGRATED_GPU` | Integrierte GPU. |
| `VIRTUAL_GPU` | Virtuelle GPU. |
| `CPU` | Software-Implementierung auf der CPU (z. B. Lavapipe). |
| `OTHER` | Sonstiges Gerät. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanPhysicalDeviceInfo.DeviceType[] values()` | – | – | – | – |
| `static VulkanPhysicalDeviceInfo.DeviceType valueOf(String name)` | – | `name` | – | – |

## `VulkanPhysicalDeviceInfo.QueueFamily`

```text
static final record VulkanPhysicalDeviceInfo.QueueFamily
```

Queue-Familie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Familienindex |
| `queueCount` | `int` | Anzahl Queues |
| `graphics` | `boolean` | `VK_QUEUE_GRAPHICS_BIT` |
| `compute` | `boolean` | `VK_QUEUE_COMPUTE_BIT` |
| `transfer` | `boolean` | `VK_QUEUE_TRANSFER_BIT` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueFamily(int index, int queueCount, boolean graphics, boolean compute, boolean transfer)` | Validiert die Werte. | `index`: Familienindex (≥ 0)<br>`queueCount`: Anzahl Queues (≥ 1)<br>`graphics`: Grafikfähigkeit<br>`compute`: Compute-Fähigkeit<br>`transfer`: Transferfähigkeit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `int queueCount()` | – | – | – | – |
| `boolean graphics()` | – | – | – | – |
| `boolean compute()` | – | – | – | – |
| `boolean transfer()` | – | – | – | – |

## `VulkanRenderDevice`

```text
final class VulkanRenderDevice implements RenderDevice, AutoCloseable
```

Vulkan-1.3-Implementierung von `RenderDevice` auf Basis von `VulkanDevice` und `DynamicRenderingEncoder` (`#4626`, `#4627`). Jeder `submit` baut einen `FrameGraph3D` mit dem importierten Ziel als Color-Attachment eines `FrameGraph3D.PassKind#FORWARD_PLUS`-Passes, übersetzt den backend-neutralen Befehlspuffer in Dynamic-Rendering-Befehle (führender Clear → `LOAD_OP_CLEAR`, späterer Clear → `vkCmdClearAttachments`, GL-Viewport → Vulkan-Viewport mit negativer Höhe, Blend-Modus → Pipeline) und führt sie aus. Pipelines werden je Blend-Modus einmal über das Gerät erzeugt; `VkRenderPass`- oder `VkFramebuffer`-Objekte entstehen nie. Mit `LwjglVulkanDriver` rendert `VulkanDynamicRenderer` echt über `vkCmdBeginRendering`; headless läuft die Ausführung über `DynamicRenderingEncoder#replay` auf dem `SoftwareRasterizer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanRenderDevice(VulkanDevice device)` | Erzeugt das Render-Gerät. | `device`: Vulkan-Gerät mit `VulkanFeature#DYNAMIC_RENDERING` | `IllegalArgumentException`: ohne Dynamic Rendering |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |
| `List<DynamicRenderingEncoder.Command> lastCommands()` | Befehle des letzten `submit`. | – | Befehle | – |
| `int pipelineCount()` | Anzahl erzeugter Pipelines. | – | Anzahl | – |
| `VulkanDevice device()` | Zugrunde liegendes Vulkan-Gerät. | – | Gerät | – |
| `void close()` | Gibt ggf. erzeugte Vulkan-GPU-Ressourcen frei; das `VulkanDevice` gehört dem Aufrufer. | – | – | – |

## `VulkanShaderCompiler`

```text
final class VulkanShaderCompiler
```

Übersetzt GLSL-450-Quelltext über `lwjgl-shaderc` in Vulkan-1.3-SPIR-V und erzeugt `VkShaderModule`s (`#4623`, `#4627`, `#4634`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] compileGlsl(String source, VulkanShaderCompiler.Stage stage, String sourceName)` | Kompiliert GLSL-Quelltext nach Vulkan-1.3-SPIR-V (mit Performance-Optimierung). | `source`: GLSL-Quelltext<br>`stage`: Shader-Stufe<br>`sourceName`: virtueller Dateiname für Fehlermeldungen | SPIR-V-Bytes (Länge ist ein Vielfaches von 4) | `IllegalStateException`: bei Kompilierfehler |
| `static byte[] compileGlsl(String source, VulkanShaderCompiler.Stage stage, String sourceName, boolean optimize)` | Kompiliert GLSL-Quelltext nach Vulkan-1.3-SPIR-V. | `source`: GLSL-Quelltext<br>`stage`: Shader-Stufe<br>`sourceName`: virtueller Dateiname für Fehlermeldungen<br>`optimize`: `true` für Performance-Optimierung, `false` für unoptimiertes SPIR-V | SPIR-V-Bytes (Länge ist ein Vielfaches von 4) | `IllegalStateException`: bei Kompilierfehler |
| `static long createShaderModule(VkDevice device, byte[] spirv)` | Erzeugt ein `VkShaderModule` aus SPIR-V-Bytes. | `device`: logisches Vulkan-Gerät<br>`spirv`: SPIR-V-Bytes | Shader-Modul-Handle | `VulkanDriver.VulkanException`: bei Vulkan-Fehler |

## `VulkanShaderCompiler.Stage`

```text
static final enum VulkanShaderCompiler.Stage
```

Unterstützte Shader-Stufen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTEX` | Vertex-Shader. |
| `FRAGMENT` | Fragment-Shader. |
| `COMPUTE` | Compute-Shader. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanShaderCompiler.Stage[] values()` | – | – | – | – |
| `static VulkanShaderCompiler.Stage valueOf(String name)` | – | `name` | – | – |
