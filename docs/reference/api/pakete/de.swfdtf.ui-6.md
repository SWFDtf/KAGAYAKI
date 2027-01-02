# `de.swfdtf.ui`: StyledSubtitleRenderer bis UiThemeTokenSheet

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `StyledSubtitleRenderer`

```text
final class StyledSubtitleRenderer
```

Layout und Darstellung gestalteter ASS/SSA- und TTML-Untertitel (`#2046`). `layout(SubtitleTrack, long, int, int)` löst zu einem Zeitpunkt alle aktiven Ereignisse in ganzzahlige Pixelrechtecke auf: Skalierung von der Skriptauflösung auf die Zielauflösung (Schrift und Vertikales mit `H/PlayResY`, Horizontales mit `W/PlayResX`), Ausrichtung `\an1..9`, feste Positionen (`\pos`, `\move`), Ränder, Umbruch an Leerzeichen, Karaoke (`\k`, `\kf`, `\ko`), `\t`-Farbverläufe, Vier-Ecken-Verläufe (`\1vc`), Ein-/Ausblenden und Kollisionsvermeidung wie in libass: Ereignisse ohne feste Position weichen in derselben Ebene bereits platzierten Blöcken in Ausrichtungsrichtung aus (unten: nach oben, sonst nach unten), Ereignisse mit `\pos` bleiben exakt an ihrer Position und dürfen überlappen. Der Zeitpunkt ist rein funktional, es gibt keinen verborgenen Zustand. `rasterize(Frame)` zeichnet die Zellen deterministisch in einen `0xAARRGGBB`-Puffer (Schatten, Kontur, Füllung je Ereignis; Quelle-über-Ziel in Ganzzahlarithmetik) und ist die Grundlage der pixelgenauen Konformitätstests; `draw` zeichnet dasselbe Ergebnis mit Engine-Schrift. Nicht umgesetzt: Glyph-Konturen/Weichzeichnung (`\blur`), `\clip`, Rotationen, `BorderStyle=3` und das ausgleichende Umbruchverfahren von `WrapStyle=0` (es wird gierig umgebrochen).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StyledSubtitleRenderer()` | Erzeugt einen Renderer mit `MonospaceMetrics`. | – | – |
| `StyledSubtitleRenderer(StyledSubtitleRenderer.TextMetrics metrics)` | Erzeugt einen Renderer mit eigener Metrik. | `metrics`: Textmessung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StyledSubtitleRenderer.Frame layout(SubtitleTrack track, long timeMs, int width, int height)` | Löst alle zum Zeitpunkt aktiven Ereignisse in Pixelgeometrie auf. | `track`: Spur<br>`timeMs`: Zeitpunkt in Millisekunden<br>`width`: Zielbreite in Pixeln<br>`height`: Zielhöhe in Pixeln | Frame mit Zeilen in Zeichenreihenfolge | – |
| `int[] rasterize(StyledSubtitleRenderer.Frame frame)` | Zeichnet einen Frame deterministisch in einen Puffer: je Ereignis Schatten, Kontur, Füllung (Zellrechtecke der Textstücke; Kontur = Rechteck um `outlinePx` erweitert, Schatten = Kontur um `shadowPx` versetzt). Quelle-über-Ziel in Ganzzahlarithmetik, Ebenen und Dateireihenfolge wie in `Frame`. | `frame`: Frame | `width * height` Pixel als `0xAARRGGBB` (nicht vormultipliziert, Start transparent) | – |
| `void draw(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, StyledSubtitleRenderer.Frame frame)` | Zeichnet einen Frame mit der Engine-Schrift: Schatten, Kontur (acht Versätze) und Füllung je Textstück, Karaoke-Teilfüllung per Scissor. | `pipeline`: 2D-Pipeline<br>`fontManager`: Schriften (kopflos `null`)<br>`textureManager`: Texturen<br>`frame`: Frame aus `layout` | – | – |

## `StyledSubtitleRenderer.EngineTextMetrics`

```text
static final class StyledSubtitleRenderer.EngineTextMetrics implements StyledSubtitleRenderer.TextMetrics
```

Metrik der Engine-Schrift (Kopfloser Rückfall inklusive).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineTextMetrics()` | Erzeugt die Engine-Metrik. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | – | `text`<br>`sizePx`<br>`bold`<br>`italic` | – | – |
| `float lineHeight(float sizePx)` | – | `sizePx` | – | – |

## `StyledSubtitleRenderer.Frame`

```text
static final record StyledSubtitleRenderer.Frame
```

Ergebnis eines Layoutlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Zielbreite in Pixeln |
| `height` | `int` | Zielhöhe in Pixeln |
| `lines` | `List<StyledSubtitleRenderer.LineItem>` | Zeilen in Zeichenreihenfolge (Ebene, dann Dateireihenfolge) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(int width, int height, List<StyledSubtitleRenderer.LineItem> lines)` | Kopiert die Liste defensiv. | `width`: Zielbreite<br>`height`: Zielhöhe<br>`lines`: Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<StyledSubtitleRenderer.LineItem> lines()` | – | – | – | – |

## `StyledSubtitleRenderer.LineItem`

```text
static final record StyledSubtitleRenderer.LineItem
```

Eine gesetzte Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cueIndex` | `int` | Index des Ereignisses in `SubtitleTrack#cues()` |
| `layer` | `int` | Ebene |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `runs` | `List<StyledSubtitleRenderer.RunItem>` | Textstücke von links nach rechts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineItem(int cueIndex, int layer, int x, int y, int width, int height, List<StyledSubtitleRenderer.RunItem> runs)` | Kopiert die Liste defensiv. | `cueIndex`: Ereignisindex<br>`layer`: Ebene<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`runs`: Textstücke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den zusammengesetzten Zeilentext. | – | Text der Stücke | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int cueIndex()` | – | – | – | – |
| `int layer()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<StyledSubtitleRenderer.RunItem> runs()` | – | – | – | – |

## `StyledSubtitleRenderer.MonospaceMetrics`

```text
static final class StyledSubtitleRenderer.MonospaceMetrics implements StyledSubtitleRenderer.TextMetrics
```

Deterministische Metrik: Breite `0,5 em` je Zeichen, Zeilenhöhe `1 em`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MonospaceMetrics()` | Erzeugt die Standardmetrik. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | – | `text`<br>`sizePx`<br>`bold`<br>`italic` | – | – |
| `float lineHeight(float sizePx)` | – | `sizePx` | – | – |

## `StyledSubtitleRenderer.RunItem`

```text
static final record StyledSubtitleRenderer.RunItem
```

Ein Textstück mit Pixelgeometrie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `fill` | `int` | Füllfarbe (ARGB) |
| `secondary` | `int` | Farbe des noch nicht gefüllten Karaoke-Anteils |
| `outlineColor` | `int` | Konturfarbe |
| `shadowColor` | `int` | Schattenfarbe |
| `outlinePx` | `int` | Konturbreite in Pixeln |
| `shadowPx` | `int` | Schattenversatz in Pixeln |
| `filledWidth` | `int` | Breite des mit `fill` gefüllten Anteils von links (`0..width`) |
| `gradient` | `int[]` | Vier-Ecken-Verlauf der Füllung oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RunItem(String text, int x, int y, int width, int height, int fill, int secondary, int outlineColor, int shadowColor, int outlinePx, int shadowPx, int filledWidth, int[] gradient)` | Kopiert den Verlauf defensiv. | `text`: Text<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`fill`: Füllfarbe<br>`secondary`: Sekundärfarbe<br>`outlineColor`: Konturfarbe<br>`shadowColor`: Schattenfarbe<br>`outlinePx`: Konturbreite<br>`shadowPx`: Schattenversatz<br>`filledWidth`: gefüllte Breite<br>`gradient`: Verlauf oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int fill()` | – | – | – | – |
| `int secondary()` | – | – | – | – |
| `int outlineColor()` | – | – | – | – |
| `int shadowColor()` | – | – | – | – |
| `int outlinePx()` | – | – | – | – |
| `int shadowPx()` | – | – | – | – |
| `int filledWidth()` | – | – | – | – |
| `int[] gradient()` | – | – | – | – |

## `StyledSubtitleRenderer.TextMetrics`

```text
static interface StyledSubtitleRenderer.TextMetrics
```

Textmessung; austauschbar, damit Tests und Engine dieselbe Geometrie ableiten können.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float advance(String text, float sizePx, boolean bold, boolean italic)` | Liefert die Breite eines Textes. | `text`: Text<br>`sizePx`: Schriftgröße in Pixeln<br>`bold`: fett<br>`italic`: kursiv | Breite in Pixeln | – |
| `float lineHeight(float sizePx)` | Liefert die Zeilenhöhe. | `sizePx`: Schriftgröße in Pixeln | Höhe in Pixeln | – |

## `SubtitleNudger`

```text
final class SubtitleNudger
```

Verschiebt Zeitmarken in `.srt`-, `.vtt`- und `.ass`-Text (`#2194`); alles andere bleibt Zeichen für Zeichen erhalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String shift(String text, long offsetMs, int first, int last)` | Verschiebt ausgewählte Einträge. | `text`: Untertiteldatei<br>`offsetMs`: Verschiebung, negativ früher<br>`first`: erster Eintrag, ab 0<br>`last`: letzter Eintrag, einschließlich | geänderter Text; Zeiten unter null bleiben bei null | – |

## `SubtitleTrack`

```text
final record SubtitleTrack
```

Format-neutrales Datenmodell gestalteter Untertitel (`#2046`): Ergebnis von `AssSubtitleParser` (ASS/SSA) und `TtmlSubtitleParser` (TTML), Eingabe für `StyledSubtitleRenderer`. Alle Längen sind in den Koordinaten der Skriptauflösung (`playResX()` x `playResY()`); Farben sind `0xAARRGGBB` (Alpha `255` = deckend, also bereits in die übliche Richtung gewandelt; ASS speichert die Transparenz invertiert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `playResX` | `int` | Breite der Skriptauflösung |
| `playResY` | `int` | Höhe der Skriptauflösung |
| `scaledBorderAndShadow` | `boolean` | `true`: Kontur und Schatten skalieren mit der Zielauflösung |
| `wrapStyle` | `int` | ASS-`WrapStyle` (`0..3`; `2` = kein automatischer Umbruch) |
| `styles` | `Map<String, SubtitleTrack.Style>` | benannte Stile |
| `cues` | `List<SubtitleTrack.Cue>` | Ereignisse in Dateireihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubtitleTrack(int playResX, int playResY, boolean scaledBorderAndShadow, int wrapStyle, Map<String, SubtitleTrack.Style> styles, List<SubtitleTrack.Cue> cues)` | Kopiert die Collections defensiv. | `playResX`: Breite der Skriptauflösung<br>`playResY`: Höhe der Skriptauflösung<br>`scaledBorderAndShadow`: Kontur-/Schatten-Skalierung<br>`wrapStyle`: Umbruchstil<br>`styles`: Stile<br>`cues`: Ereignisse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int playResX()` | – | – | – | – |
| `int playResY()` | – | – | – | – |
| `boolean scaledBorderAndShadow()` | – | – | – | – |
| `int wrapStyle()` | – | – | – | – |
| `Map<String, SubtitleTrack.Style> styles()` | – | – | – | – |
| `List<SubtitleTrack.Cue> cues()` | – | – | – | – |

## `SubtitleTrack.Cue`

```text
static final record SubtitleTrack.Cue
```

Ein Untertitel-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layer` | `int` | Ebene (höhere Ebenen liegen oben) |
| `startMs` | `long` | Beginn in Millisekunden |
| `endMs` | `long` | Ende in Millisekunden (ausschließlich) |
| `styleName` | `String` | Stilname |
| `alignment` | `int` | Ziffernblock-Ausrichtung `1..9` |
| `marginL` | `int` | linker Rand in Skript-Pixeln |
| `marginR` | `int` | rechter Rand in Skript-Pixeln |
| `marginV` | `int` | vertikaler Rand in Skript-Pixeln |
| `posX` | `Float` | feste X-Position (`\pos`) oder `null` |
| `posY` | `Float` | feste Y-Position oder `null` |
| `move` | `SubtitleTrack.Move` | Bewegung oder `null` |
| `fadeInMs` | `long` | Einblenddauer |
| `fadeOutMs` | `long` | Ausblenddauer |
| `wrapWidth` | `float` | Umbruchbreite in Skript-Pixeln bei fester Position oder `0` (Ränder gelten) |
| `lines` | `List<List<SubtitleTrack.Span>>` | Zeilen (`\N`) mit ihren Spans |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cue(int layer, long startMs, long endMs, String styleName, int alignment, int marginL, int marginR, int marginV, Float posX, Float posY, SubtitleTrack.Move move, long fadeInMs, long fadeOutMs, float wrapWidth, List<List<SubtitleTrack.Span>> lines)` | Kopiert die Zeilenlisten defensiv. | `layer`: Ebene<br>`startMs`: Beginn<br>`endMs`: Ende<br>`styleName`: Stilname<br>`alignment`: Ausrichtung<br>`marginL`: linker Rand<br>`marginR`: rechter Rand<br>`marginV`: vertikaler Rand<br>`posX`: feste X-Position<br>`posY`: feste Y-Position<br>`move`: Bewegung<br>`fadeInMs`: Einblenddauer<br>`fadeOutMs`: Ausblenddauer<br>`wrapWidth`: Umbruchbreite<br>`lines`: Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isPositioned()` | Liefert, ob das Ereignis eine feste Position trägt (`\pos` oder `\move`) und deshalb keiner Kollisionsvermeidung unterliegt. | – | `true` bei fester Position | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int layer()` | – | – | – | – |
| `long startMs()` | – | – | – | – |
| `long endMs()` | – | – | – | – |
| `String styleName()` | – | – | – | – |
| `int alignment()` | – | – | – | – |
| `int marginL()` | – | – | – | – |
| `int marginR()` | – | – | – | – |
| `int marginV()` | – | – | – | – |
| `Float posX()` | – | – | – | – |
| `Float posY()` | – | – | – | – |
| `SubtitleTrack.Move move()` | – | – | – | – |
| `long fadeInMs()` | – | – | – | – |
| `long fadeOutMs()` | – | – | – | – |
| `float wrapWidth()` | – | – | – | – |
| `List<List<SubtitleTrack.Span>> lines()` | – | – | – | – |

## `SubtitleTrack.KaraokeKind`

```text
static final enum SubtitleTrack.KaraokeKind
```

Karaoke-Art einer Silbe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein Karaoke. |
| `K` | `\k`: Silbe springt zu Beginn auf die Füllfarbe. |
| `KF` | `\kf`/`\K`: Füllfarbe läuft während der Silbe von links nach rechts durch. |
| `KO` | `\ko`: wie `\k`, aber die Kontur erscheint erst zu Beginn der Silbe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SubtitleTrack.KaraokeKind[] values()` | – | – | – | – |
| `static SubtitleTrack.KaraokeKind valueOf(String name)` | – | `name` | – | – |

## `SubtitleTrack.Move`

```text
static final record SubtitleTrack.Move
```

Bewegung (`\move`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x1` | `float` | Startpunkt X |
| `y1` | `float` | Startpunkt Y |
| `x2` | `float` | Endpunkt X |
| `y2` | `float` | Endpunkt Y |
| `startMs` | `long` | Bewegungsbeginn relativ zum Ereignisbeginn |
| `endMs` | `long` | Bewegungsende relativ zum Ereignisbeginn (`<= startMs`: ganze Dauer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Move(float x1, float y1, float x2, float y2, long startMs, long endMs)` | – | `x1`<br>`y1`<br>`x2`<br>`y2`<br>`startMs`<br>`endMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x1()` | – | – | – | – |
| `float y1()` | – | – | – | – |
| `float x2()` | – | – | – | – |
| `float y2()` | – | – | – | – |
| `long startMs()` | – | – | – | – |
| `long endMs()` | – | – | – | – |

## `SubtitleTrack.Span`

```text
static final record SubtitleTrack.Span
```

Zusammenhängender Text mit einheitlicher Gestaltung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Text ohne Steuerzeichen (`\h` als `U+00A0`) |
| `fontSize` | `float` | Schriftgröße in Skript-Pixeln |
| `bold` | `boolean` | fett |
| `italic` | `boolean` | kursiv |
| `underline` | `boolean` | unterstrichen |
| `strikeOut` | `boolean` | durchgestrichen |
| `scaleX` | `float` | horizontale Skalierung in Prozent |
| `scaleY` | `float` | vertikale Skalierung in Prozent |
| `spacing` | `float` | Zeichenabstand in Skript-Pixeln |
| `primary` | `int` | Füllfarbe |
| `secondary` | `int` | Karaoke-Farbe vor der Hervorhebung |
| `outlineColor` | `int` | Konturfarbe |
| `backColor` | `int` | Schattenfarbe |
| `outline` | `float` | Konturbreite in Skript-Pixeln |
| `shadow` | `float` | Schattenversatz in Skript-Pixeln |
| `gradient` | `int[]` | Vier-Ecken-Verlauf `{oben links, oben rechts, unten links, unten rechts}` (`\1vc`) oder `null` |
| `karaoke` | `SubtitleTrack.KaraokeKind` | Karaoke-Art |
| `karaokeStart` | `long` | Silbenbeginn relativ zum Ereignisbeginn |
| `karaokeLength` | `long` | Silbendauer |
| `transforms` | `List<SubtitleTrack.Transform>` | Animationen in Reihenfolge ihres Auftretens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Span(String text, float fontSize, boolean bold, boolean italic, boolean underline, boolean strikeOut, float scaleX, float scaleY, float spacing, int primary, int secondary, int outlineColor, int backColor, float outline, float shadow, int[] gradient, SubtitleTrack.KaraokeKind karaoke, long karaokeStart, long karaokeLength, List<SubtitleTrack.Transform> transforms)` | Kopiert die Transformationsliste und den Verlauf defensiv. | `text`: Text<br>`fontSize`: Schriftgröße<br>`bold`: fett<br>`italic`: kursiv<br>`underline`: unterstrichen<br>`strikeOut`: durchgestrichen<br>`scaleX`: horizontale Skalierung<br>`scaleY`: vertikale Skalierung<br>`spacing`: Zeichenabstand<br>`primary`: Füllfarbe<br>`secondary`: Karaoke-Farbe<br>`outlineColor`: Konturfarbe<br>`backColor`: Schattenfarbe<br>`outline`: Konturbreite<br>`shadow`: Schattenversatz<br>`gradient`: Verlauf oder `null`<br>`karaoke`: Karaoke-Art<br>`karaokeStart`: Silbenbeginn<br>`karaokeLength`: Silbendauer<br>`transforms`: Animationen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SubtitleTrack.Span withText(String newText)` | Liefert eine Kopie mit anderem Text (für Zeilenumbruch). | `newText`: neuer Text | Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `boolean bold()` | – | – | – | – |
| `boolean italic()` | – | – | – | – |
| `boolean underline()` | – | – | – | – |
| `boolean strikeOut()` | – | – | – | – |
| `float scaleX()` | – | – | – | – |
| `float scaleY()` | – | – | – | – |
| `float spacing()` | – | – | – | – |
| `int primary()` | – | – | – | – |
| `int secondary()` | – | – | – | – |
| `int outlineColor()` | – | – | – | – |
| `int backColor()` | – | – | – | – |
| `float outline()` | – | – | – | – |
| `float shadow()` | – | – | – | – |
| `int[] gradient()` | – | – | – | – |
| `SubtitleTrack.KaraokeKind karaoke()` | – | – | – | – |
| `long karaokeStart()` | – | – | – | – |
| `long karaokeLength()` | – | – | – | – |
| `List<SubtitleTrack.Transform> transforms()` | – | – | – | – |

## `SubtitleTrack.Style`

```text
static final record SubtitleTrack.Style
```

Stil eines Ereignisses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Stilname |
| `fontName` | `String` | Schriftname |
| `fontSize` | `float` | Schriftgröße in Skript-Pixeln |
| `primary` | `int` | Füllfarbe |
| `secondary` | `int` | Karaoke-Farbe vor der Hervorhebung |
| `outlineColor` | `int` | Konturfarbe |
| `backColor` | `int` | Schattenfarbe |
| `bold` | `boolean` | fett |
| `italic` | `boolean` | kursiv |
| `underline` | `boolean` | unterstrichen |
| `strikeOut` | `boolean` | durchgestrichen |
| `scaleX` | `float` | horizontale Skalierung in Prozent |
| `scaleY` | `float` | vertikale Skalierung in Prozent |
| `spacing` | `float` | zusätzlicher Zeichenabstand in Skript-Pixeln |
| `outline` | `float` | Konturbreite in Skript-Pixeln |
| `shadow` | `float` | Schattenversatz in Skript-Pixeln |
| `alignment` | `int` | Ziffernblock-Ausrichtung `1..9` |
| `marginL` | `int` | linker Rand |
| `marginR` | `int` | rechter Rand |
| `marginV` | `int` | vertikaler Rand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Style(String name, String fontName, float fontSize, int primary, int secondary, int outlineColor, int backColor, boolean bold, boolean italic, boolean underline, boolean strikeOut, float scaleX, float scaleY, float spacing, float outline, float shadow, int alignment, int marginL, int marginR, int marginV)` | – | `name`<br>`fontName`<br>`fontSize`<br>`primary`<br>`secondary`<br>`outlineColor`<br>`backColor`<br>`bold`<br>`italic`<br>`underline`<br>`strikeOut`<br>`scaleX`<br>`scaleY`<br>`spacing`<br>`outline`<br>`shadow`<br>`alignment`<br>`marginL`<br>`marginR`<br>`marginV` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String fontName()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `int primary()` | – | – | – | – |
| `int secondary()` | – | – | – | – |
| `int outlineColor()` | – | – | – | – |
| `int backColor()` | – | – | – | – |
| `boolean bold()` | – | – | – | – |
| `boolean italic()` | – | – | – | – |
| `boolean underline()` | – | – | – | – |
| `boolean strikeOut()` | – | – | – | – |
| `float scaleX()` | – | – | – | – |
| `float scaleY()` | – | – | – | – |
| `float spacing()` | – | – | – | – |
| `float outline()` | – | – | – | – |
| `float shadow()` | – | – | – | – |
| `int alignment()` | – | – | – | – |
| `int marginL()` | – | – | – | – |
| `int marginR()` | – | – | – | – |
| `int marginV()` | – | – | – | – |

## `SubtitleTrack.Transform`

```text
static final record SubtitleTrack.Transform
```

Animierte Änderung (`\t`); `null`-Felder bleiben unberührt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startMs` | `long` | Beginn relativ zum Ereignisbeginn |
| `endMs` | `long` | Ende relativ zum Ereignisbeginn |
| `accel` | `float` | Beschleunigungsexponent (`1` = linear) |
| `primary` | `Integer` | Ziel-Füllfarbe |
| `outlineColor` | `Integer` | Ziel-Konturfarbe |
| `fontSize` | `Float` | Ziel-Schriftgröße |
| `outline` | `Float` | Ziel-Konturbreite |
| `shadow` | `Float` | Ziel-Schattenversatz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transform(long startMs, long endMs, float accel, Integer primary, Integer outlineColor, Float fontSize, Float outline, Float shadow)` | – | `startMs`<br>`endMs`<br>`accel`<br>`primary`<br>`outlineColor`<br>`fontSize`<br>`outline`<br>`shadow` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long startMs()` | – | – | – | – |
| `long endMs()` | – | – | – | – |
| `float accel()` | – | – | – | – |
| `Integer primary()` | – | – | – | – |
| `Integer outlineColor()` | – | – | – | – |
| `Float fontSize()` | – | – | – | – |
| `Float outline()` | – | – | – | – |
| `Float shadow()` | – | – | – | – |

## `SwitchScanningNavigator`

```text
final class SwitchScanningNavigator
```

Ein-Tasten-Bedienung (`#1881`): Gruppen (gemeinsamer Container) und darin Steuerelemente werden im Takt durchlaufen; ein Druck wählt. Dialoge erhalten ein Ziel „Weiter“, modale Screens ein Ziel „Zurück“, Regler „weniger/mehr“, offene Auswahlfelder „hoch/runter“. Die Auswahl wird zusätzlich oben links angeschrieben, weil Gruppen, „Weiter“ und „Zurück“ keinen eigenen Fokusrahmen haben. Freie Texteingabe ist nicht abgedeckt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SwitchScanningNavigator(ScreenManager screens, int glfwKey, double intervalSeconds)` | Erzeugt den Navigator und reserviert die Taste. | `screens`: Screen-Stack<br>`glfwKey`: die einzige Eingabetaste<br>`intervalSeconds`: Taktintervall | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Gibt die Taste wieder frei und entfernt Hervorhebung und Anzeige. | – | – | – |
| `void update(double dt, InputManager input)` | Treibt Takt und Taste; je Frame nach `ScreenManager#update` aufrufen. | `dt`: Sekunden<br>`input`: Eingabe | – | – |
| `String highlightedId()` | Beschriftung des hervorgehobenen Einzelziels. | – | ID oder leer während der Gruppenwahl | – |
| `List<String> highlightedGroup()` | Beschriftungen der hervorgehobenen Gruppe. | – | Beschriftungen | – |
| `String highlightedLabel()` | Beschriftung des hervorgehobenen Einzelziels. | – | Text oder leer | – |

## `TabPanel`

```text
class TabPanel extends UiNode
```

Multi-tabbed UI container with clickable tab strip headers and `Ctrl+Tab` wrapping.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabPanel()` | Creates an empty `TabPanel`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TabPanel addTab(String title, UiNode content)` | Appends a new named tab containing `content` as its panel body. | `title`: tab header title<br>`content`: tab body container/node | `this` | – |
| `TabPanel selectTab(int index)` | Selects the tab at `index`, clamping out-of-range values modulo tab count if non-empty. | `index`: target tab index | `this` | – |
| `TabPanel cycleTab(boolean reverse)` | Cycles to the next or previous tab, wrapping cleanly around ends. | `reverse`: `true` to move backward, `false` to move forward | `this` | – |
| `int getActiveTabIndex()` | Returns the zero-based active tab index. | – | active tab index | – |
| `int getTabCount()` | Returns the number of registered tabs. | – | tab count | – |
| `String getActiveTabTitle()` | Returns the title of the currently active tab, or `""` if empty. | – | active tab title | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `boolean dispatchKeyPressed(int key, int mods)` | – | `key`<br>`mods` | – | – |

## `TabWellNode`

```text
final class TabWellNode extends DockNode
```

Blatt des Docking-Baums (`#1222`): ein Tab-Container mit geordneten Panel-IDs und aktivem Reiter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_WIDTH` | `int` | `64` | Mindestbreite eines Tab-Containers in Pixeln. |
| `MIN_HEIGHT` | `int` | `48` | Mindesthöhe eines Tab-Containers in Pixeln (Reiterleiste + Inhalt). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabWellNode(String id, List<String> tabs, int activeIndex)` | Erzeugt einen Tab-Container. | `id`: Knoten-ID<br>`tabs`: Panel-IDs in Reiterreihenfolge<br>`activeIndex`: aktiver Reiter (wird geklemmt) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> tabs()` | Liefert die Panel-IDs (unveränderliche Kopie). | – | Reiter | – |
| `int activeIndex()` | Liefert den aktiven Reiterindex. | – | Index | – |
| `String activeTab()` | Liefert die aktive Panel-ID. | – | Panel-ID oder `null` bei leerem Container | – |
| `void activate(int index)` | Aktiviert einen Reiter. | `index`: Reiterindex | – | – |
| `void addTab(String panelId)` | Fügt ein Panel als aktiven Reiter hinzu. | `panelId`: Panel-ID | – | – |
| `boolean removeTab(String panelId)` | Entfernt ein Panel. | `panelId`: Panel-ID | `true`, falls vorhanden | – |
| `void moveTab(String panelId, int index)` | Verschiebt einen Reiter an eine neue Position; der aktive Reiter bleibt aktiv. | `panelId`: Panel-ID<br>`index`: Zielposition (wird geklemmt) | – | – |
| `int minWidth(int splitterThickness)` | – | `splitterThickness` | – | – |
| `int minHeight(int splitterThickness)` | – | `splitterThickness` | – | – |
| `int depth()` | – | – | – | – |

## `TelemetryCornerHud`

```text
final class TelemetryCornerHud extends Screen
```

Kleines Telemetrie-HUD in einer Bildschirmecke (`#1965`): Bildrate, Frametime mit Verlaufslinie, belegter Texturspeicher und Renderer. Gezeichnet wird mit Ausschnitt-Löschen und eigener 3×5-Schrift, ohne Speicher anzufordern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"telemetry_hud"` | Screen-Name. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TelemetryCornerHud(LongSupplier textureBytes, float canvasWidth, float canvasHeight)` | Erzeugt das HUD. | `textureBytes`: belegter Texturspeicher in Byte<br>`canvasWidth`: logische Breite<br>`canvasHeight`: logische Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCorner(TelemetryCornerHud.Corner value)` | Legt die Ecke fest. | `value`: Ecke | – | – |
| `void record(double seconds)` | Nimmt die Dauer eines Frames auf. | `seconds`: Dauer | – | – |
| `void draw(RenderPipeline2D pipeline)` | Zeichnet das HUD in den aktuellen Framebuffer der Pipeline. | `pipeline`: Pipeline | – | – |

## `TelemetryCornerHud.Corner`

```text
static final enum TelemetryCornerHud.Corner
```

Ecke.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOP_LEFT` | Oben links. |
| `TOP_RIGHT` | Oben rechts. |
| `BOTTOM_LEFT` | Unten links. |
| `BOTTOM_RIGHT` | Unten rechts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TelemetryCornerHud.Corner[] values()` | – | – | – | – |
| `static TelemetryCornerHud.Corner valueOf(String name)` | – | `name` | – | – |

## `TextButton`

```text
class TextButton extends UiNode
```

Interactive Dark-Slate button widget displaying rich text and reacting to mouse clicks as well as keyboard `Enter`/`Space` activation when focused.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FONT_SIZE` | `float` | `22.0` | Default label font size in logical pixels. |
| `DEFAULT_CORNER_RADIUS` | `float` | `6.0` | Default corner radius in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextButton(String label, Runnable onClick)` | Creates a `TextButton` with the given label and click handler. | `label`: button label text<br>`onClick`: click callback (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextButton setText(String text)` | Updates the button label text. | `text`: new label text (null treated as empty string) | `this` | – |
| `String getText()` | Returns button label text. | – | button label text | – |
| `TextButton setOnClick(Runnable onClick)` | Updates the click callback invoked on mouse click or focused Enter/Space key press. | `onClick`: callback (nullable) | `this` | – |
| `Runnable getOnClick()` | Returns configured click callback. | – | configured click callback | – |
| `TextButton setSelected(boolean selected)` | Sets the active/selected toggle state (styled with `ThemePalette#ACTIVE_SELECTED`). | `selected`: `true` when selected | `this` | – |
| `boolean isSelected()` | Returns `true` if selected. | – | `true` if selected | – |
| `TextButton setFontSize(float fontSize)` | Sets the label font size in logical pixels. | `fontSize`: font size (`> 0`) | `this` | – |
| `float getFontSize()` | Returns label font size. | – | label font size | – |
| `TextButton setReduceMotion(boolean reduceMotion)` | Enables or disables reduced motion for button hover scaling (`#0396`). | `reduceMotion`: `true` to keep hover scale pinned at `1.0` | `this` | – |
| `boolean isReduceMotion()` | Returns whether reduced-motion hover snap is enabled. | – | `true` if reduced motion is active | – |
| `float getHoverScale()` | Returns current animated hover scale factor in `[1.0, 1.04]` (`#0396`). | – | hover scale multiplier | – |
| `void updateHoverAnimation(double dt)` | Advances hover scale interpolation over `dt` seconds. | `dt`: delta seconds | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `String getCurrentSurfaceColorHex()` | Returns the resolved Dark-Slate `ThemePalette` surface hex color for the current state: `ThemePalette#DISABLED`, `ThemePalette#ACTIVE_SELECTED`, `ThemePalette#ACCENT_HOVER`, or `ThemePalette#ELEVATED`. | – | active surface hex color | – |
| `String getCurrentBorderColorHex()` | Returns the resolved `ThemePalette` border hex color for the current interaction state. | – | active border hex color | – |
| `String getCurrentTextColorHex()` | Returns the resolved `ThemePalette` label text hex color for the current state. | – | active text hex color | – |
| `void click()` | Triggers the configured `onClick` action if the button is enabled. | – | – | – |
| `Rect2f getContentBounds()` | Im Lesbarkeitsprofil darf das größere Label den senkrechten Innenrand mitnutzen (`#1835`). | – | – | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `TextInput`

```text
class TextInput extends UiNode
```

Interactive single-line text input box supporting character whitelisting, maximum length clamping, Backspace deletion, placeholder text, and Enter submission.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WIDTH` | `float` | `340.0` | Default preferred width in logical pixels. |
| `DEFAULT_HEIGHT` | `float` | `44.0` | Default preferred height in logical pixels. |
| `DEFAULT_FONT_SIZE` | `float` | `20.0` | Default input font size in logical pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextInput(String initialText, Consumer<String> onSubmit)` | Creates a `TextInput` field. | `initialText`: initial text value (nullable)<br>`onSubmit`: callback invoked on Enter key press (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextInput setText(String text)` | Sets the current input text, applying any active character filter and length cap. | `text`: new text value (null treated as empty) | `this` | – |
| `int getCursorIndex()` | Returns current zero-based caret offset inside `getText()`. | – | cursor character index | – |
| `TextInput setCursorIndex(int cursorIndex)` | Moves the caret to `cursorIndex`, clamped to `[0, getText().length()]`. | `cursorIndex`: desired cursor position | `this` | – |
| `String getText()` | Returns current input text. | – | current input text | – |
| `TextInput setPlaceholder(String placeholder)` | Sets placeholder text shown in muted color when the input is empty. | `placeholder`: placeholder string (null treated as empty) | `this` | – |
| `String getPlaceholder()` | Returns placeholder text. | – | placeholder text | – |
| `TextInput setAllowChars(String allowChars)` | Restricts typed characters to those contained in `allowChars` (null/empty allows all). | `allowChars`: whitelist string (nullable) | `this` | – |
| `String getAllowChars()` | Returns allowed-character whitelist, or `null`. | – | allowed-character whitelist, or `null` | – |
| `TextInput setMaxLength(int maxLength)` | Sets the maximum number of characters (`<= 0` means unlimited). | `maxLength`: max character count | `this` | – |
| `int getMaxLength()` | Returns maximum allowed length (`0` when unlimited). | – | maximum allowed length (`0` when unlimited) | – |
| `TextInput setOnSubmit(Consumer<String> onSubmit)` | Sets the Enter-submit callback. | `onSubmit`: submit callback (nullable) | `this` | – |
| `TextInput setOnChanged(Consumer<String> onChanged)` | Sets an optional live-change callback invoked whenever characters are inserted or deleted. | `onChanged`: change listener (nullable) | `this` | – |
| `TextInput setFontSize(float fontSize)` | Sets the text font size in logical pixels. | `fontSize`: font size (`> 0`) | `this` | – |
| `float getFontSize()` | Returns font size in logical pixels. | – | font size in logical pixels | – |
| `TextInput setMultiline(boolean multiline)` | Enables or disables preservation of newline and tab characters for multiline editors. | `multiline`: `true` to allow newlines and tabs | `this` | – |
| `boolean isMultiline()` | Returns whether multiline characters (`\n`, `\r`, `\t`) are preserved. | – | `true` if multiline mode is enabled | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `TextWidget`

```text
class TextWidget extends UiNode
```

Rich-text UI widget powered by `TextTagParser` and `StyledTextLayout`, supporting word wrapping, drop shadows, progressive `StyledTextLayout.TypewriterController` reveal, and automatic headless `FontManager` fallback.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FONT_SIZE` | `float` | `24.0` | Default text size in logical pixels. |
| `DEFAULT_LINE_SPACING` | `float` | `1.15` | Default line height multiplier. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextWidget(String text)` | Creates a `TextWidget` displaying the given raw or rich-tagged text. | `text`: text content (may contain `{b}`, `{color=...}`, etc.) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextWidget setText(String text)` | Replaces the text content and rebuilds the rich-text parse tree and typewriter state. | `text`: new text (null treated as empty string) | `this` | – |
| `String getText()` | Returns the displayed text with `{action:name}` tags already resolved to their current prompt glyphs (identical to `getSourceText()` without a resolver). | – | displayed text | – |
| `String getSourceText()` | Returns the text as set, including unresolved `{action:name}` tags. | – | source text | – |
| `TextWidget setActionGlyphResolver(ActionGlyphResolver resolver)` | Binds the resolver that expands `{action:name}` tags (`#2442`); the text is rebuilt in the next `update(double)` whenever `ActionGlyphResolver#revision()` changes. | `resolver`: resolver or `null` to leave tags unresolved | `this` | – |
| `ActionGlyphResolver getActionGlyphResolver()` | Returns the bound prompt glyph resolver. | – | resolver or `null` | – |
| `TextWidget setFontSize(float fontSize)` | Sets base font size in logical pixels. | `fontSize`: font size (`> 0`) | `this` | – |
| `float getFontSize()` | Returns base font size in logical pixels. | – | base font size in logical pixels | – |
| `TextWidget setLineSpacing(float lineSpacing)` | Sets line spacing multiplier. | `lineSpacing`: line spacing multiplier (`> 0`) | `this` | – |
| `float getLineSpacing()` | Returns line spacing multiplier. | – | line spacing multiplier | – |
| `TextWidget setColorHex(String colorHex)` | Sets default foreground text color hex string. | `colorHex`: hex color (defaults to `ThemePalette#TEXT_PRIMARY` if null/blank) | `this` | – |
| `String getColorHex()` | Returns foreground hex color. | – | foreground hex color | – |
| `TextWidget setDropShadow(boolean dropShadow)` | Enables or disables a subtle drop shadow behind rendered glyphs. | `dropShadow`: `true` to enable drop shadow | `this` | – |
| `boolean isDropShadow()` | Returns `true` if drop shadow is enabled. | – | `true` if drop shadow is enabled | – |
| `TextWidget setTypewriterCps(float cps)` | Configures progressive typewriter reveal speed in characters per second (`<= 0` disables). | `cps`: reveal speed in characters per second | `this` | – |
| `float getTypewriterCps()` | Returns configured typewriter CPS (`0` when disabled). | – | configured typewriter CPS (`0` when disabled) | – |
| `TextWidget setFontManager(FontManager fontManager)` | Sets an explicit `FontManager` for layout and rendering (optional). | `fontManager`: font manager (nullable) | `this` | – |
| `StyledTextLayout.TypewriterController getTypewriter()` | Returns active `StyledTextLayout.TypewriterController`, or `null` if disabled. | – | active `StyledTextLayout.TypewriterController`, or `null` if disabled | – |
| `StyledTextLayout getLayout()` | Returns the computed `StyledTextLayout`, building it lazily with headless fallback if needed. | – | computed `StyledTextLayout` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void shiftReveal(double seconds)` | Shifts the typewriter reveal of the current text against its audio (`#2109`). | `seconds`: positive holds the reveal back, negative starts it that much ahead | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `ThemeContrastChecker`

```text
final class ThemeContrastChecker
```

WCAG-2.2-Kontrastprüfung der `theme`-Blöcke (`#1905`). Token mit `text`, `foreground`, `fg` oder `title` im Namen gelten als Vordergrund, solche mit `bg`, `background`, `surface` oder `panel` als Hintergrund; geprüft wird je Theme jedes Paar mit deckenden `#rrggbb`-Werten, Vererbung und `var()` aufgelöst.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MINIMUM_RATIO` | `double` | `4.5` | Mindestkontrast für Fließtext. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ThemeContrastChecker.Violation> check(Map<String, String> config)` | Prüft alle Themes der Konfiguration. | `config`: zusammengeführte Projekt-Konfiguration | Verstöße | – |
| `static double ratio(String first, String second)` | WCAG-Kontrastverhältnis zweier Farben. | `first`: `#rrggbb`<br>`second`: `#rrggbb` | Verhältnis `[1, 21]` | – |

## `ThemeContrastChecker.Violation`

```text
static final record ThemeContrastChecker.Violation
```

Unterschrittenes Paar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `theme` | `String` | Theme |
| `foreground` | `String` | Vordergrund-Token |
| `background` | `String` | Hintergrund-Token |
| `ratio` | `double` | Kontrastverhältnis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String theme, String foreground, String background, double ratio)` | – | `theme`<br>`foreground`<br>`background`<br>`ratio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String message()` | Meldungstext mit ungerundet abgeschnittenem Wert. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String theme()` | – | – | – | – |
| `String foreground()` | – | – | – | – |
| `String background()` | – | – | – | – |
| `double ratio()` | – | – | – | – |

## `ThemePalette`

```text
final class ThemePalette
```

Canonical KAGAYAKI Dark Immersive UI color palette (Blueprint Section 6.2).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CANVAS_BG` | `String` | `"#0d0e15"` | Canvas / deepest background (`#0d0e15`). |
| `PANEL_SURFACE` | `String` | `"#161822"` | Panel / card surface (`#161822`). |
| `PANEL_GLASS` | `String` | `"#161822d9"` | Semi-transparent frosted glass modal backdrop (`#161822d9`). |
| `ELEVATED` | `String` | `"#1f2232"` | Elevated interactive surface such as buttons &amp; dialogue box (`#1f2232`). |
| `BORDER` | `String` | `"#2e334a"` | 1px structural border lines (`#2e334a`). |
| `ACCENT_IDLE` | `String` | `"#388bfd"` | Primary accent in idle state (`#388bfd`). |
| `ACCENT_HOVER` | `String` | `"#58a6ff"` | Hover and keyboard focus accent (`#58a6ff`). |
| `ACTIVE_SELECTED` | `String` | `"#f0883e"` | Active / selected highlight (`#f0883e`). |
| `DISABLED` | `String` | `"#8b949e7f"` | Disabled text / control tint (`#8b949e7f`). |
| `TEXT_PRIMARY` | `String` | `"#f0f6fc"` | Primary readable body text (`#f0f6fc`). |
| `TEXT_MUTED` | `String` | `"#8b949e"` | Secondary muted label text (`#8b949e`). |
| `SUCCESS` | `String` | `"#3fb950"` | Success status accent (`#3fb950`). |
| `WARNING` | `String` | `"#d29922"` | Warning / caution accent (`#d29922`). |
| `ERROR` | `String` | `"#f85149"` | Error / destructive action accent (`#f85149`). |
| `WCAG_AA_NORMAL_CONTRAST` | `double` | `4.5` | WCAG 2.1 Level AA minimum contrast ratio for normal body text (`4.5:1`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] straightRgba(String hex)` | Parses a hex string into straight RGBA floats `[r, g, b, a]`. | `hex`: `#RRGGBB` or `#RRGGBBAA` | 4-float straight RGBA array | – |
| `static float[] premultipliedRgba(String hex, float alphaMultiplier)` | Parses a hex string and converts to premultiplied RGBA scaled by `alphaMultiplier`. | `hex`: `#RRGGBB` or `#RRGGBBAA`<br>`alphaMultiplier`: additional opacity multiplier | 4-float premultiplied RGBA array | – |
| `static double relativeLuminance(String hex)` | Computes WCAG 2.1 relative luminance in `[0.0, 1.0]` for an sRGB hex color. | `hex`: color hex string (`#RRGGBB` or `#RRGGBBAA`) | relative luminance | – |
| `static double contrastRatio(String foregroundHex, String backgroundHex)` | Computes WCAG 2.1 contrast ratio between foreground and background colors (`1.0`..`21.0`). | `foregroundHex`: foreground color hex<br>`backgroundHex`: background color hex | contrast ratio (`>= 1.0`) | – |
| `static boolean meetsWcagAA(String foregroundHex, String backgroundHex)` | Returns whether the contrast ratio between `foregroundHex` and `backgroundHex` meets WCAG 2.1 Level AA (`>= 4.5:1`). | `foregroundHex`: foreground color hex<br>`backgroundHex`: background color hex | `true` if compliant with WCAG AA normal text contrast | – |
| `static String resolveProjectAccentHex(ProjectDescriptor descriptor)` | Resolves project accent hex from `descriptor`, falling back to `ACCENT_HOVER` (`#58a6ff`) when unset or invalid (`#0409`). | `descriptor`: project descriptor (nullable) | resolved `#RRGGBB` or `#RRGGBBAA` accent hex string | – |

## `ThemePalette.ThemeVariant`

```text
static final enum ThemePalette.ThemeVariant
```

Curated Studio &amp; UI color theme variants (`#0129`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DARK_SLATE` | Default KAGAYAKI Dark Slate palette. |
| `MIDNIGHT_HIGH_CONTRAST` | High-contrast dark palette for accessibility and bright studio rooms. |
| `DAYLIGHT` | Soft daylight palette for brightly lit workspaces. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ThemePalette.ThemeVariant[] values()` | – | – | – | – |
| `static ThemePalette.ThemeVariant valueOf(String name)` | – | `name` | – | – |
| `String displayName()` | Returns the human-readable theme display name. | – | human-readable theme display name | – |
| `String canvasBg()` | Returns the canvas background hex color. | – | canvas background hex | – |
| `String panelSurface()` | Returns the panel surface hex color. | – | panel surface hex | – |
| `String panelGlass()` | Returns the semi-transparent glass modal hex color. | – | semi-transparent glass modal hex | – |
| `String elevated()` | Returns the elevated surface hex color. | – | elevated control/button background hex | – |
| `String border()` | Returns the structural border hex color. | – | border color hex | – |
| `String accentIdle()` | Returns the idle accent hex color. | – | idle accent color hex | – |
| `String accentHover()` | Returns the hover/focus accent hex color. | – | hover/focus accent color hex | – |
| `String activeSelected()` | Returns the selected highlight hex color. | – | selected highlight color hex | – |
| `String textPrimary()` | Returns the primary text hex color. | – | primary text color hex | – |
| `String textMuted()` | Returns the secondary muted text hex color. | – | muted text color hex | – |
| `String success()` | Returns the success indicator hex color. | – | success color hex | – |
| `String warning()` | Returns the warning indicator hex color. | – | warning color hex | – |
| `String error()` | Returns the error indicator hex color. | – | error color hex | – |
| `static ThemePalette.ThemeVariant fromNameOrDefault(String raw)` | Resolves a variant by enum name or display name, defaulting to `DARK_SLATE`. | `raw`: candidate variant string (nullable) | matching `ThemeVariant` | – |

## `ThemeTokenEditor`

```text
final class ThemeTokenEditor
```

Token-Editor für Studio-Themes (`#1289`): Farben, Abstände, Rundungen und Schriftgewichte mit sofortigem Refresh über `UiThemeTokenSheet`, Speichern als JSON mit automatischer Kontrastprüfung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ThemeTokenEditor(String name, UiThemeTokenSheet sheet)` | Erzeugt einen Editor mit den Dark-Slate-Vorgaben. | `name`: Theme-Name (Buchstaben, Ziffern, `-`, `_`)<br>`sheet`: Token-Blatt der Oberfläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> defaults()` | Liefert alle editierbaren Tokens mit Vorgabewerten. | – | Token zu Wert | – |
| `Map<String, String> tokens()` | Liefert den aktuellen Token-Stand. | – | unveränderliche Kopie | – |
| `boolean set(String token, String value)` | Ändert ein Token und aktualisiert die Oberfläche sofort. | `token`: bekanntes Token<br>`value`: Farbe `#rrggbb[aa]` bzw. Zahl | `false`, falls Token unbekannt oder Wert ungültig | – |
| `List<ThemeTokenEditor.Contrast> contrasts()` | Prüft die Kontrastpaare des Themes. | – | Ergebnis je Paar (WCAG AA, 4,5:1) | – |
| `static Path defaultDirectory()` | Liefert das Standardverzeichnis `~/.kagayaki/themes`. | – | Verzeichnis | – |
| `List<ThemeTokenEditor.Contrast> save(Path directory)` | Speichert das Theme und prüft dabei die Kontraste. | `directory`: Zielverzeichnis, üblicherweise `defaultDirectory()` | nicht erfüllte Kontrastpaare | `IOException`: bei Schreibfehlern |
| `void load(Path directory)` | Lädt gespeicherte Token-Werte; unbekannte oder ungültige Einträge werden übergangen. | `directory`: Quellverzeichnis | – | `IOException`: bei Lesefehlern |
| `UiNode createPanel()` | Baut das Bedienfeld: je Token ein Eingabefeld, Änderungen wirken sofort. | – | Wurzelknoten | – |

## `ThemeTokenEditor.Contrast`

```text
static final record ThemeTokenEditor.Contrast
```

Kontrastprüfung eines Farbpaars.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `foreground` | `String` | Token des Vordergrunds |
| `background` | `String` | Token des Hintergrunds |
| `ratio` | `double` | WCAG-Verhältnis |
| `required` | `double` | Mindestverhältnis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Contrast(String foreground, String background, double ratio, double required)` | – | `foreground`<br>`background`<br>`ratio`<br>`required` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passes()` | Prüft die Mindestanforderung. | – | `true`, falls erfüllt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String foreground()` | – | – | – | – |
| `String background()` | – | – | – | – |
| `double ratio()` | – | – | – | – |
| `double required()` | – | – | – | – |

## `TimelineCues`

```text
final class TimelineCues
```

Benannte Marker auf der Zeitachse, die beim Abspielen Ereignisse auslösen (`#1271`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineCues()` | Zeitachse ohne Marker. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(TimelineCues.Cue cue)` | Fügt einen Marker hinzu. | `cue`: Marker | – | – |
| `List<TimelineCues.Cue> cues()` | Alle Marker nach Zeit. | – | unveränderliche Sicht | – |
| `void fire(double from, double to, Consumer<? super TimelineCues.Cue> sink)` | Löst alle Marker im Intervall `(from, to]` aus; lückenlos aneinandergereihte Intervalle feuern jeden Marker genau einmal. | `from`: Start (exklusiv; `-1` zu Beginn der Wiedergabe)<br>`to`: Ende (inklusiv)<br>`sink`: Empfänger, z. B. `bus::publish` | – | – |

## `TimelineCues.Action`

```text
static final enum TimelineCues.Action
```

Was ein Marker auslöst.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAY_SFX` | `play sfx`. |
| `SCREEN` | `screen`. |
| `EVENT` | Benutzerdefiniertes Signal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineCues.Action[] values()` | – | – | – | – |
| `static TimelineCues.Action valueOf(String name)` | – | `name` | – | – |

## `TimelineCues.Cue`

```text
static final record TimelineCues.Cue implements EngineEvent
```

Marker und zugleich das beim Durchlaufen ausgelöste Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Markername |
| `time` | `double` | Sekunden (`>= 0`) |
| `action` | `TimelineCues.Action` | Art |
| `argument` | `String` | Asset-Pfad, Screen-Name oder Signalnutzlast |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cue(String name, double time, TimelineCues.Action action, String argument)` | Prüft Name und Zeit. | `name`<br>`time`<br>`action`<br>`argument` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double time()` | – | – | – | – |
| `TimelineCues.Action action()` | – | – | – | – |
| `String argument()` | – | – | – | – |

## `TimelineScrubberWidget`

```text
final class TimelineScrubberWidget extends UiNode
```

Keyframe-Timeline mit Scrubber (`#1916`) über `SceneTimeline`: Spuren, Keyframe-Rauten, Loop-Marker, Abspielkopf mit Einrasten. Die Vorschau wird noch innerhalb des Maus-Ereignisses, also vor dem nächsten Frame, aktualisiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineScrubberWidget(SceneTimeline timeline, double duration)` | Erzeugt das Widget. | `timeline`: Timeline<br>`duration`: Dauer in Sekunden (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPreview(BiConsumer<Double, Map<String, Transform2D>> listener)` | Meldet jede Positionsänderung mit den ausgewerteten Transformationen je Ziel. | `listener`: Vorschau | – | – |
| `void setLoop(double start, double end)` | Setzt die Loop-Marker. | `start`: Anfang<br>`end`: Ende | – | – |
| `void setSnapEnabled(boolean enabled)` | Schaltet das Einrasten. | `enabled`: an oder aus | – | – |
| `void setPlaying(boolean value)` | Startet oder stoppt die Wiedergabe. | `value`: abspielen | – | – |
| `double playhead()` | Abspielposition. | – | Sekunden | – |
| `void seek(double time)` | Setzt die Position und aktualisiert die Vorschau. | `time`: Sekunden | – | – |
| `float toX(double time)` | Bildschirm-X eines Zeitpunkts. | `time`: Sekunden | X | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void dispose()` | Gibt GL-Ressourcen frei. | – | – | – |

## `TimelineWaveform`

```text
final class TimelineWaveform
```

Min/Max-Hüllkurve je Kanal einer Musikspur für den Dope-Sheet-Hintergrund (`#1267`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUCKETS_PER_SECOND` | `int` | `100` | Hüllkurven-Abschnitte je Sekunde. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineWaveform of(AudioDecoder.DecodedAudio audio)` | Berechnet die Hüllkurve; Mono-Spuren liefern einen, alle anderen zwei Kanäle (links, rechts). | `audio`: dekodierte Spur | Wellenform | – |
| `int channels()` | Kanalzahl. | – | `1` oder `2` | – |
| `int buckets()` | Anzahl der Abschnitte. | – | Abschnitte | – |
| `float min(int channel, int bucket)` | Minimum eines Abschnitts. | `channel`: Kanal<br>`bucket`: Abschnitt | Wert `<= 0` | – |
| `float max(int channel, int bucket)` | Maximum eines Abschnitts. | `channel`: Kanal<br>`bucket`: Abschnitt | Wert `>= 0` | – |

## `ToggleSwitch`

```text
class ToggleSwitch extends UiNode
```

Pill-style boolean toggle switch widget supporting mouse clicks and keyboard `Space`/`Enter`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToggleSwitch()` | Creates an untoggled `ToggleSwitch` with an empty label. | – | – |
| `ToggleSwitch(String label)` | Creates an untoggled `ToggleSwitch` with the specified label. | `label`: display text | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getLabel()` | Returns the display label. | – | display label | – |
| `ToggleSwitch setLabel(String label)` | Sets the display label. | `label`: label text (null treated as empty string) | `this` | – |
| `boolean isToggled()` | Returns whether the switch is currently on. | – | `true` if on | – |
| `ToggleSwitch setToggled(boolean toggled)` | Sets switch state without invoking `onChanged`. | `toggled`: target state | `this` | – |
| `ToggleSwitch setToggled(boolean toggled, boolean notify)` | Sets switch state and optionally notifies `onChanged`. | `toggled`: target state<br>`notify`: whether to fire change listener | `this` | – |
| `boolean toggle()` | Flips switch state if enabled and notifies `onChanged`. | – | updated toggle state | – |
| `ToggleSwitch setOnChanged(Consumer<Boolean> onChanged)` | Registers a callback invoked when toggle state changes via interaction. | `onChanged`: change listener (nullable) | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | – | `availableWidth`<br>`availableHeight` | – | – |

## `TooltipLockManager`

```text
final class TooltipLockManager
```

Regelt, wann ein Tooltip erscheint (`#1961`): Beim ersten Ziel nach der eingestellten Verzögerung; ist schon einer offen (oder gerade geschlossen), öffnet der eines Nachbarn derselben Gruppe sofort. Gruppe ist der gemeinsame Elternknoten, z. B. eine Werkzeugleiste.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DELAY_SECONDS` | `double` | `1.5` | Größte einstellbare Verzögerung. |
| `GRACE_SECONDS` | `double` | `0.3` | So lange bleibt die Sofortöffnung nach dem Verlassen erhalten, etwa im Spalt zwischen zwei Icons. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TooltipLockManager()` | Erzeugt den Verwalter mit der bisherigen Standard-Verzögerung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDelaySeconds(double seconds)` | Setzt die globale Einblendverzögerung. | `seconds`: Sekunden, auf 0 bis `{@value #MAX_DELAY_SECONDS}` geklemmt | – | – |
| `double getDelaySeconds()` | Globale Einblendverzögerung. | – | Sekunden | – |
| `void reset()` | Vergisst Ziel und Gruppe. | – | – | – |
| `UiNode update(UiNode hit, double dt)` | Schreibt die Zeit fort. | `hit`: Knoten mit Tooltip unter Zeiger oder Tastaturfokus, sonst `null`<br>`dt`: Sekunden | Knoten, dessen Tooltip jetzt sichtbar ist, oder `null` | – |

## `TransformGizmo`

```text
final class TransformGizmo extends UiNode
```

Transformations-Gizmo auf dem Live-Canvas (`#1294`): Verschieben, Drehen, Skalieren und Pivot per Maus; beim Loslassen werden die exakten Werte in den ATL-Block des aktiven AST-Knotens geschrieben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROTATE_ARM` | `float` | `80.0` | Abstand des Drehgriffs über dem Pivot. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransformGizmo()` | Erzeugt ein Gizmo. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void attach(Transform2D current, float nodeWidth, float nodeHeight, SplitEditorDocument source, int line)` | Wählt das Ziel. | `current`: aktuelle Pose (`xpos`/`ypos` = Pivot-Position)<br>`nodeWidth`: Breite des Sprites<br>`nodeHeight`: Höhe des Sprites<br>`source`: Skript<br>`line`: 1-basierte Zeile des aktiven AST-Knotens (`transform` oder `show`) | – | – |
| `Transform2D pose()` | Liefert die aktuelle Pose. | – | Kopie | – |
| `Rect2f handleAt(TransformGizmo.Handle handle)` | Liefert die Lage eines Griffs relativ zum Gizmo-Ursprung. | `handle`: Griff | Punkt als Rechteck der Größe null | – |

## `TransformGizmo.Handle`

```text
static final enum TransformGizmo.Handle
```

Griffarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Verschieben (Fläche). |
| `ROTATE` | Drehen (Griff über dem Pivot). |
| `SCALE` | Skalieren (Eckgriff). |
| `PIVOT` | Pivot-Punkt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TransformGizmo.Handle[] values()` | – | – | – | – |
| `static TransformGizmo.Handle valueOf(String name)` | – | `name` | – | – |

## `TtmlSubtitleParser`

```text
final class TtmlSubtitleParser
```

Parser für TTML-/DFXP-Untertitel (`#2046`) in das `SubtitleTrack`-Modell. Ausgewertet werden `tt`-Wurzelausdehnung, `styling/style` (mit `style`-Verweisen und Vererbung `p -> span`), `layout/region` (`tts:origin`, `tts:extent`, `tts:displayAlign`, `tts:textAlign`), `body/div/p` mit `begin`/`end`/`dur` sowie `span` und `br`. Gestaltung: `tts:color`, `tts:fontSize` (`px`, `%`, `c`), `tts:fontWeight`, `tts:fontStyle`, `tts:textDecoration`, `tts:textOutline`, `tts:textShadow`. Jeder Absatz wird zu einem Ereignis mit fester Position am Regionsanker und Umbruchbreite = Regionsbreite. DOCTYPE-Deklarationen werden abgewiesen (XXE-Schutz).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SubtitleTrack parse(String xml)` | Liest ein TTML-Dokument. | `xml`: TTML-Text | Spur mit einem Ereignis je `p`-Element mit gültiger Zeitangabe | `IllegalArgumentException`: bei ungültigem oder DOCTYPE-haltigem XML |

## `TutorialSpotlightOverlay`

```text
final class TutorialSpotlightOverlay extends UiNode
```

Tutorial-Maske (`#1955`): dunkelt alles außer einem pulsierend umrandeten Ausschnitt um das Ziel-Widget ab, zeigt daneben eine Erklärung und lässt Klicks nur ins Ziel durch. Die Lage wird bei jedem Zeichnen und Klicken vom Ziel gelesen und folgt ihm deshalb im selben Frame.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TutorialSpotlightOverlay(UiNode target, String text)` | Erzeugt die Maske. | `target`: Ziel-Widget<br>`text`: Erklärung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Screen asScreen()` | Verpackt die Maske in ein Overlay über allen Screens. | – | Screen | – |
| `Rect2f cutout()` | Ausschnitt um das Ziel. | – | Rechteck | – |
| `Rect2f callout()` | Lage der Erklärung: unter dem Ausschnitt, sonst darüber. | – | Rechteck | – |

## `UiAccessibilityAuditRunner`

```text
final class UiAccessibilityAuditRunner
```

Automatisierter WCAG- und Touch-Target-Auditor für Screens (`#1851`). Nach einem kopflosen Layoutlauf prüft `audit(Screen, Options)` jeden sichtbaren Knoten auf drei Regeln: `RULE_TOUCH_TARGET` (interaktive Widgets mindestens `44 x 44 dp`), `RULE_CONTRAST` (WCAG-2.1-AA-Kontrast von Text gegen den zusammengesetzten Hintergrund: `4,5:1`, großer Text ab `24 px` `3:1`; deaktivierte Widgets sind ausgenommen) und `RULE_NAME` (Screenreader-Name laut `PlatformAccessibilityBridge`; kein Name = kritisch, nur die Widget-ID als Name = Warnung). Jeder Befund trägt den Widget-Pfad `screen/Klasse[Index]#id/...`. Textfarben aus Text-Tags (`{color=…}`) werden nicht ausgewertet. CLI: `UiAccessibilityAuditRunner --project <Ordner> [--out <audit.json>] [--screens a,b] [--no-builtin] [--dp-scale 1.0] [--width 1920] [--height 1080]`. Geprüft werden die `screen`-Definitionen des Projekts und die eingebauten Screens. Exit-Code `0` ohne kritische Verstöße, `1` bei mindestens einem kritischen Verstoß, `2` bei Aufruf- oder Ladefehlern. Das JSON wird in jedem Fall geschrieben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RULE_TOUCH_TARGET` | `String` | `"MIN_TOUCH_TARGET"` | Regel-ID: Mindestgröße interaktiver Widgets. |
| `RULE_CONTRAST` | `String` | `"TEXT_CONTRAST"` | Regel-ID: Textkontrast. |
| `RULE_NAME` | `String` | `"SCREEN_READER_NAME"` | Regel-ID: Screenreader-Beschreibung. |
| `MIN_TOUCH_DP` | `float` | `44.0` | Mindestgröße einer Berührungsfläche in dp. |
| `LARGE_TEXT_PX` | `float` | `24.0` | Ab dieser Schriftgröße (px) gilt der Schwellwert für großen Text. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiAccessibilityAuditRunner.Report audit(Screen screen, UiAccessibilityAuditRunner.Options options)` | Prüft einen Screen nach einem kopflosen Layoutlauf bei `options.width() x options.height()`. | `screen`: Screen (wird gelayoutet)<br>`options`: Einstellungen | Bericht mit genau diesem Screen | – |
| `static UiAccessibilityAuditRunner.Report audit(List<Screen> screens, Map<String, String> skipped, UiAccessibilityAuditRunner.Options options)` | Prüft mehrere Screens. | `screens`: Screens (werden gelayoutet)<br>`skipped`: bereits bekannte, nicht aufgebaute Screens mit Grund<br>`options`: Einstellungen | Bericht | – |
| `static void main(String[] args)` | CLI-Einstiegspunkt; beendet die JVM mit dem Exit-Code von `run(String[], PrintStream, PrintStream)`. | `args`: Argumente, siehe Klassenbeschreibung | – | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt einen CLI-Lauf aus, ohne die JVM zu beenden. | `args`: Argumente, siehe Klassenbeschreibung<br>`out`: Ausgabe für Zusammenfassung und (ohne `--out`) das JSON<br>`err`: Ausgabe für Fehlermeldungen | `0` ohne kritische Verstöße, `1` bei kritischen Verstößen, `2` bei Fehlern | – |

## `UiAccessibilityAuditRunner.Finding`

```text
static final record UiAccessibilityAuditRunner.Finding
```

Ein Verstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rule` | `String` | Regel-ID |
| `severity` | `UiAccessibilityAuditRunner.Severity` | Schwere |
| `screen` | `String` | Screen-Name |
| `path` | `String` | Widget-Pfad `screen/Klasse[Index]#id/...` |
| `message` | `String` | Beschreibung |
| `measured` | `double` | gemessener Wert (dp bzw. Kontrastverhältnis, `0` bei Namensregel) |
| `required` | `double` | geforderter Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String rule, UiAccessibilityAuditRunner.Severity severity, String screen, String path, String message, double measured, double required)` | – | `rule`<br>`severity`<br>`screen`<br>`path`<br>`message`<br>`measured`<br>`required` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String rule()` | – | – | – | – |
| `UiAccessibilityAuditRunner.Severity severity()` | – | – | – | – |
| `String screen()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `double measured()` | – | – | – | – |
| `double required()` | – | – | – | – |

## `UiAccessibilityAuditRunner.Options`

```text
static final record UiAccessibilityAuditRunner.Options
```

Prüfeinstellungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `float` | logische Breite des Layoutlaufs |
| `height` | `float` | logische Höhe des Layoutlaufs |
| `dpScale` | `float` | Layoutpixel je dp (`> 0`) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `UiAccessibilityAuditRunner.Options` | – | Standard: `1920 x 1080`, ein Pixel je dp. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(float width, float height, float dpScale)` | Validiert die Werte. | `width`: Breite<br>`height`: Höhe<br>`dpScale`: Pixel je dp | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float dpScale()` | – | – | – | – |

## `UiAccessibilityAuditRunner.Report`

```text
static final record UiAccessibilityAuditRunner.Report
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `options` | `UiAccessibilityAuditRunner.Options` | verwendete Einstellungen |
| `screens` | `List<String>` | geprüfte Screens |
| `skipped` | `Map<String, String>` | nicht aufgebaute Screens mit Grund |
| `widgets` | `int` | Anzahl geprüfter sichtbarer Knoten |
| `findings` | `List<UiAccessibilityAuditRunner.Finding>` | Befunde in Baumreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(UiAccessibilityAuditRunner.Options options, List<String> screens, Map<String, String> skipped, int widgets, List<UiAccessibilityAuditRunner.Finding> findings)` | – | `options`<br>`screens`<br>`skipped`<br>`widgets`<br>`findings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long criticalCount()` | Zählt kritische Befunde. | – | Anzahl | – |
| `String toJson()` | Serialisiert den Bericht. | – | formatiertes JSON | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UiAccessibilityAuditRunner.Options options()` | – | – | – | – |
| `List<String> screens()` | – | – | – | – |
| `Map<String, String> skipped()` | – | – | – | – |
| `int widgets()` | – | – | – | – |
| `List<UiAccessibilityAuditRunner.Finding> findings()` | – | – | – | – |

## `UiAccessibilityAuditRunner.Severity`

```text
static final enum UiAccessibilityAuditRunner.Severity
```

Schwere eines Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRITICAL` | Verstoß, der den CLI-Lauf scheitern lässt. |
| `WARNING` | Hinweis ohne Einfluss auf den Exit-Code. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiAccessibilityAuditRunner.Severity[] values()` | – | – | – | – |
| `static UiAccessibilityAuditRunner.Severity valueOf(String name)` | – | `name` | – | – |

## `UiAtlasProfilerOverlay`

```text
final class UiAtlasProfilerOverlay extends Screen
```

Debug-Minikarte der UI-Texturen und Glyphen-Seiten (`#1993`, Entwicklungsmodus, `Shift+F11`). Seiten ab mehr als 85 % Belegung werden mit freiem Rest, größtem freien Block und Verdrängungs-Zahlen gemeldet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCREEN_NAME` | `String` | `"atlas_profiler"` | Name in der Screen-Registry. |
| `WARN_OCCUPANCY` | `double` | `0.85` | Belegung, ab der gemeldet wird. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiAtlasProfilerOverlay(FontManager fonts, TextureManager textures)` | Erzeugt den Profiler. | `fonts`: Schriften (Glyphen-Seiten) oder `null`<br>`textures`: Texturen oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String name, DynamicTextureAtlas atlas)` | Meldet einen weiteren Texturatlas an. | `name`: Anzeigename<br>`atlas`: Atlas | – | – |
| `static UiAtlasProfilerOverlay.Page analyze(String name, int width, int height, List<Rect2f> used)` | Wertet eine Seite aus. | `name`: Seite<br>`width`: Breite<br>`height`: Höhe<br>`used`: belegte, sich nicht überlappende Rechtecke | Auswertung | – |
| `String refresh()` | Sammelt alle Seiten neu und baut den Bericht. | – | Bericht | – |
| `List<UiAtlasProfilerOverlay.Page> pages()` | Seiten des letzten `refresh()`. | – | Seiten | – |
| `void onShow()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |

## `UiAtlasProfilerOverlay.Page`

```text
static final record UiAtlasProfilerOverlay.Page
```

Auswertung einer Atlas-Seite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Seite |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `used` | `List<Rect2f>` | belegte Rechtecke |
| `occupancy` | `double` | belegter Anteil |
| `largestFree` | `long` | Fläche des größten freien Blocks in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Page(String name, int width, int height, List<Rect2f> used, double occupancy, long largestFree)` | – | `name`<br>`width`<br>`height`<br>`used`<br>`occupancy`<br>`largestFree` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double fragmentation()` | Anteil der freien Fläche, der nicht im größten Block liegt. | – | `[0, 1]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<Rect2f> used()` | – | – | – | – |
| `double occupancy()` | – | – | – | – |
| `long largestFree()` | – | – | – | – |

## `UiAudioThemeSheet`

```text
final class UiAudioThemeSheet
```

Zentrale Zuordnung von Widget-Rollen zu UI-Klängen, Tonhöhen-Jitter und Ducking (`#1946`). Widgets speichern nur ihre Rolle; der Token wird erst beim Abspielen aufgelöst, sodass ein Überschreiben sofort für alle Widgets der Rolle gilt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUTTON_PRIMARY` | `String` | `"button.primary"` | Rolle für Schaltflächen. |
| `TAB` | `String` | `"tab"` | Rolle für Reiter. |
| `MODAL_OPEN` | `String` | `"modal.open"` | Rolle beim Öffnen eines modalen Screens. |
| `SLIDER_TICK` | `String` | `"slider.tick"` | Rolle für Schieberegler-Schritte. |
| `WIDGET` | `String` | `"widget"` | Rolle aller übrigen Widgets. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiAudioThemeSheet()` | Erzeugt das Standard-Theme mit leisen synthetischen Ticks. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiAudioThemeSheet override(String role, UiAudioThemeSheet.Token token)` | Überschreibt oder ergänzt den Token einer Rolle. | `role`: Rolle<br>`token`: neuer Token | dieses Theme | – |
| `UiAudioThemeSheet.Token resolve(String role)` | Löst eine Rolle auf; unbekannte Rollen fallen auf `WIDGET` zurück. | `role`: Rolle | aktueller Token | – |
| `static String roleOf(UiNode node)` | Liefert die Rolle eines Widgets: ausdrücklich gesetzt oder nach Typ. | `node`: Widget | Rolle | – |

## `UiAudioThemeSheet.Token`

```text
static final record UiAudioThemeSheet.Token
```

Audio-Token einer Rolle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cue` | `String` | `tone:<Hz>`, Cue-ID oder Asset-Pfad |
| `volume` | `float` | Lautstärke in `[0, 1]` |
| `pitchJitter` | `float` | maximale zufällige Tonhöhenabweichung (`0.02` = 2 %) |
| `duckGain` | `float` | Absenkung von Musik/Ambiente, `1` ohne Ducking |
| `duckSeconds` | `double` | Dauer der Absenkung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(String cue, float volume, float pitchJitter, float duckGain, double duckSeconds)` | Prüft die Wertebereiche. | `cue`<br>`volume`<br>`pitchJitter`<br>`duckGain`<br>`duckSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String cue()` | – | – | – | – |
| `float volume()` | – | – | – | – |
| `float pitchJitter()` | – | – | – | – |
| `float duckGain()` | – | – | – | – |
| `double duckSeconds()` | – | – | – | – |

## `UiBindingExpression`

```text
final class UiBindingExpression
```

Einmal übersetzter Bindungsausdruck der Direktiven `bind(…)`, `twoWay($pfad)` und `expr(…)` (`#1829`). Der Ausdruck wird zu einem Baum aus Lambdas kompiliert (keine Reflection, kein erneutes Parsen je Frame) und lässt sich gegen ein Pfad-Schema typprüfen. Grammatik: Zahlen, Zeichenketten, `true`/`false`, `$pfad.teil`, Klammern, `! - * / % + - < <= > >= == != && || ?:`. `+` verkettet, sobald eine Seite eine Zeichenkette ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiBindingExpression.Kind directiveOf(String raw)` | Erkennt eine Direktive in einem Eigenschaftswert. | `raw`: Wert wie `bind($a + 1)`, `twoWay($a)` oder `expr: $a > 0` | Art oder `null`, wenn es keine Direktive ist | – |
| `static UiBindingExpression compile(String raw)` | Übersetzt den Inhalt einer Direktive. | `raw`: Wert, für den `directiveOf(String)` nicht `null` liefert | Ausdruck | `IllegalArgumentException`: bei Syntaxfehlern |
| `Object evaluate(StateStore state)` | Wertet gegen den State aus. | `state`: Variablen | Zahl, Zeichenkette, Wahrheitswert oder `null` | – |
| `UiBindingExpression.Type check(Function<String, UiBindingExpression.Type> schema, List<String> errors)` | Typprüfung gegen ein Schema. | `schema`: Typ je Pfad; `null` bedeutet unbekannter Pfad<br>`errors`: sammelt Fehlermeldungen | Ergebnistyp | – |
| `Set<String> paths()` | Verwendete Pfade ohne `$`. | – | Pfade | – |
| `boolean isSinglePath()` | Ob der Ausdruck genau ein Pfad ist (Voraussetzung für `twoWay`). | – | `true` bei `$pfad` | – |
| `static String format(Object value)` | Darstellung eines Ergebnisses als Text; ganze Zahlen ohne `.0`. | `value`: Wert | Text, für `null` leer | – |
| `String toString()` | – | – | – | – |

## `UiBindingExpression.Kind`

```text
static final enum UiBindingExpression.Kind
```

Art der Direktive.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BIND` | Reaktiv: folgt dem State. |
| `TWO_WAY` | Reaktiv in beide Richtungen. |
| `EXPR` | Einmalig beim Aufbau berechnet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiBindingExpression.Kind[] values()` | – | – | – | – |
| `static UiBindingExpression.Kind valueOf(String name)` | – | `name` | – | – |

## `UiBindingExpression.Type`

```text
static final enum UiBindingExpression.Type
```

Statischer Typ eines Ausdrucks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NUMBER` | Zahl. |
| `STRING` | Zeichenkette. |
| `BOOLEAN` | Wahrheitswert. |
| `UNKNOWN` | Nicht statisch bestimmbar. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiBindingExpression.Type[] values()` | – | – | – | – |
| `static UiBindingExpression.Type valueOf(String name)` | – | `name` | – | – |

## `UiCanvasParticleSystem`

```text
class UiCanvasParticleSystem extends UiNode implements AutoCloseable
```

UI-Partikel als gewöhnlicher Knoten (`#1947`): was davor im Baum steht, liegt darunter, was danach kommt, darüber. Alle Partikel gehen in einem instanziierten Draw-Call (`SdfUiBoxShader`) ins Ziel. Bei reduzierter Bewegung stehen die Partikel still (kein Altern) und neue Ausbrüche entfallen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiCanvasParticleSystem(int capacity, BooleanSupplier reduceMotion, long seed)` | Erzeugt das System. | `capacity`: größte Zahl gleichzeitiger Partikel<br>`reduceMotion`: live gelesen, z. B. `preferences::isReduceMotion`<br>`seed`: Startwert der Zufallsfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int burst(UiCanvasParticleSystem.Effect effect, float x, float y, int count)` | Startet Partikel an einem Punkt relativ zum Knoten. | `effect`: Art<br>`x`: X in logischen Pixeln<br>`y`: Y in logischen Pixeln<br>`count`: Wunschzahl, begrenzt auf die freie Kapazität | tatsächlich erzeugte Zahl | – |
| `int activeCount()` | Zahl der lebenden Partikel. | – | Anzahl | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void close()` | – | – | – | – |

## `UiCanvasParticleSystem.Effect`

```text
static final enum UiCanvasParticleSystem.Effect
```

Art eines Ausbruchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEVEL_UP` | Aufsteigende goldene Funken (Level-Up). |
| `CARD_GLITTER` | Kurzes Glitzern an Ort und Stelle (Karten). |
| `CONFETTI` | Fallendes Konfetti. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiCanvasParticleSystem.Effect[] values()` | – | – | – | – |
| `static UiCanvasParticleSystem.Effect valueOf(String name)` | – | `name` | – | – |

## `UiCssSizes`

```text
final class UiCssSizes
```

Layout-Pass für Maßausdrücke (`#1855`) und `aspect-ratio` (`#1856`). `Screen#layout` ruft `apply` bis zur Stabilität und danach `finish`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float parseRatio(String value)` | Liest ein Seitenverhältnis (`16/9`, `16:9` oder Dezimalzahl). | `value`: Text | Breite durch Höhe | `IllegalArgumentException`: bei ungültigem Wert |
| `static boolean apply(UiNode node, float viewWidth, float viewHeight)` | Schreibt ausgewertete Maße in die Vorzugsgrößen. | `node`: Wurzel<br>`viewWidth`: Viewport-Breite<br>`viewHeight`: Viewport-Höhe | `true`, wenn sich etwas geändert hat (neues Layout nötig) | – |
| `static void finish(UiNode node)` | Erzwingt das Seitenverhältnis auf den aufgelösten Flächen, auch wenn ein Container eine Dimension gestreckt hat. | `node`: Wurzel | – | – |

## `UiDirectiveBinder`

```text
final class UiDirectiveBinder
```

Regeln und Verdrahtung der Bindungs-Direktiven an Screen-Widgets (`#1829`): `check` liefert dem Linter Diagnosen, `rewriteTwoWay`/`attach` nutzt der `ScreenAstBuilder`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> check(VJavaAst.ScreenItem item, Function<String, UiBindingExpression.Type> schema)` | Prüft alle Direktiven eines Screen-Elements (ohne Kinder). | `item`: Element<br>`schema`: Typ je StateStore-Pfad; `null` bedeutet unbekannt | Fehlermeldungen, leer wenn alles passt | – |

## `UiEvent`

```text
final record UiEvent
```

Bedienereignis der Oberfläche, unabhängig vom Eingabegerät (`#2015`): lokale Eingabe und Companion-Gerät erzeugen dasselbe Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | Aktion, z. B. `use_item`, `travel` oder `advance` |
| `target` | `String` | Ziel der Aktion (Gegenstands- oder Orts-ID) oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiEvent(String action, String target)` | Prüft die Aktion und ersetzt ein fehlendes Ziel durch Leertext. | `action`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String target()` | – | – | – | – |

## `UiEventReplayHarness`

```text
final class UiEventReplayHarness
```

Zeichnet Maus-, Tastatur-, Fokus- und Größen-Ereignisse mit Zeitstempel auf und spielt sie deterministisch ab (`#1957`). Alle Ereignisse laufen über dieselbe Zustellung, die Zeit kommt aus dem Log und nicht aus der Uhr.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiEventReplayHarness(ScreenManager screens)` | Erzeugt das Harness. | `screens`: Oberfläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(long millis, UiEventReplayHarness.Type type, float x, float y, int code, int mods)` | Stellt ein Ereignis zu und zeichnet es auf. | `millis`: Zeit seit Aufnahmebeginn, nicht fallend<br>`type`: Art<br>`x`: X<br>`y`: Y<br>`code`: Code<br>`mods`: Modifier | – | – |
| `String toJson()` | Log als JSON. | – | JSON-Liste | – |
| `int replay(String json)` | Spielt ein Log ab. | `json`: Ausgabe von `toJson()` | Anzahl der Ereignisse | – |
| `String stateHash()` | Prüfsumme des sichtbaren Zustands: Screens, Widgetbaum, Lage, Zustände und Werte. | – | SHA-256 als Hex-Text | – |

## `UiEventReplayHarness.Event`

```text
static final record UiEventReplayHarness.Event
```

Ein Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `millis` | `long` | Zeit seit Aufnahmebeginn |
| `type` | `UiEventReplayHarness.Type` | Art |
| `x` | `float` | X, Breite oder Radweg |
| `y` | `float` | Y oder Höhe |
| `code` | `int` | Taste, Maustaste oder Zeichen |
| `mods` | `int` | Modifier |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(long millis, UiEventReplayHarness.Type type, float x, float y, int code, int mods)` | – | `millis`<br>`type`<br>`x`<br>`y`<br>`code`<br>`mods` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long millis()` | – | – | – | – |
| `UiEventReplayHarness.Type type()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `int code()` | – | – | – | – |
| `int mods()` | – | – | – | – |

## `UiEventReplayHarness.Type`

```text
static final enum UiEventReplayHarness.Type
```

Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Zeiger bewegt. |
| `DOWN` | Maustaste gedrückt. |
| `UP` | Maustaste losgelassen. |
| `SCROLL` | Mausrad. |
| `KEY` | Taste. |
| `CHAR` | Zeichen. |
| `FOCUS` | Fokus weiter (`code = 0`) oder zurück (`code = 1`). |
| `RESIZE` | Fenstergröße geändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiEventReplayHarness.Type[] values()` | – | – | – | – |
| `static UiEventReplayHarness.Type valueOf(String name)` | – | `name` | – | – |

## `UiGestureRecognizer`

```text
final class UiGestureRecognizer
```

Gesten-Arena vor Scroll-Containern (`#1929`). Pinch, Rotation und Long-Press kommen aus `TouchGestureRecognizer`; hier entscheidet ein Schwellenwinkel deterministisch zwischen Zoom/Drehen und Scrollen, dazu Rand-Wischgesten und Maus (Ziehen als ein Finger, Strg+Rad als Zoom). Die Entscheidung bleibt bis zum Loslassen aller Finger bestehen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiGestureRecognizer(Rect2f area, UiGestureRecognizer.Listener listener)` | Erzeugt die Arena. | `area`: Fläche (für Randgesten)<br>`listener`: Empfänger | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setArea(Rect2f bounds)` | Setzt die Fläche. | `bounds`: Fläche | – | – |
| `void setThresholdDegrees(double degrees)` | Schwellenwinkel: Zwei Finger, deren Bewegungsrichtungen weniger voneinander abweichen, scrollen; darüber wird gezoomt oder gedreht. | `degrees`: Grad in `(0, 180)` | – | – |
| `UiGestureRecognizer.Verdict verdict()` | Aktueller Sieger. | – | Verdict | – |
| `void process(TouchGestureRecognizer.TouchPoint point)` | Verarbeitet einen Zeigerpunkt. | `point`: Zeiger | – | – |
| `void poll(long timestampNanos)` | Prüft zeitbasierte Gesten (Long-Press). | `timestampNanos`: Zeit | – | – |
| `void mouseWheel(float x, float y, double scrollY, boolean control)` | Mausrad: mit Strg Zoom, sonst Scrollen. | `x`: Zeiger X<br>`y`: Zeiger Y<br>`scrollY`: Rad<br>`control`: Strg gedrückt | – | – |

## `UiGestureRecognizer.Edge`

```text
static final enum UiGestureRecognizer.Edge
```

Rand, an dem eine Wischgeste beginnt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `RIGHT` | Rechts. |
| `TOP` | Oben. |
| `BOTTOM` | Unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiGestureRecognizer.Edge[] values()` | – | – | – | – |
| `static UiGestureRecognizer.Edge valueOf(String name)` | – | `name` | – | – |

## `UiGestureRecognizer.Listener`

```text
static interface UiGestureRecognizer.Listener
```

Empfänger der Ergebnisse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onScroll(float dx, float dy)` | Scrollbewegung. | `dx`: Pixel<br>`dy`: Pixel | – | – |
| `void onGesture(TouchGestureRecognizer.GestureEvent event)` | Erkannte Multi-Touch-Geste (Pinch, Rotation, Long-Press). | `event`: Ereignis | – | – |
| `void onEdgeSwipe(UiGestureRecognizer.Edge edge)` | Abgeschlossene Rand-Wischgeste. | `edge`: Ausgangsrand | – | – |
| `void onWheelZoom(float factor, float x, float y)` | Zoom per Maus. | `factor`: Faktor<br>`x`: Zentrum X<br>`y`: Zentrum Y | – | – |

## `UiGestureRecognizer.Verdict`

```text
static final enum UiGestureRecognizer.Verdict
```

Sieger der Arena.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDECIDED` | Noch offen. |
| `SCROLL` | Der Scroll-Container erhält die Bewegung. |
| `ZOOM` | Zoom oder Drehung. |
| `EDGE_SWIPE` | Wischen vom Rand. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiGestureRecognizer.Verdict[] values()` | – | – | – | – |
| `static UiGestureRecognizer.Verdict valueOf(String name)` | – | `name` | – | – |

## `UiLabel`

```text
@interface UiLabel
```

Beschriftung einer Record-Komponente für `RecordSchemaFormBuilder` (`#1932`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String value()` | Angezeigter Text. | – | Beschriftung | – |

## `UiLayoutDirection`

```text
final enum UiLayoutDirection
```

Schreib- und Layoutrichtung der Oberfläche (`#2634`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LTR` | Links nach rechts. |
| `RTL` | Rechts nach links (Arabisch, Hebräisch, Persisch, Urdu …). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiLayoutDirection[] values()` | – | – | – | – |
| `static UiLayoutDirection valueOf(String name)` | – | `name` | – | – |
| `static UiLayoutDirection forLanguage(String language)` | Leitet die Richtung aus einer Sprachkennung ab. Erkannt werden BCP-47-/POSIX-Kennungen (`ar_SA`, `ar-EG`, `he`) sowie ausgeschriebene Sprachnamen (`arabic`). | `language`: Sprachkennung, darf `null` sein | `RTL` für rechts-nach-links-Sprachen, sonst `LTR` | – |

## `UiNode`

```text
abstract class UiNode
```

Base layout and interaction node for all KAGAYAKI declarative UI containers and widgets.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int activeModifiers()` | Liefert die beim laufenden Maus-Ereignis gehaltenen GLFW-Modifikatoren (gesetzt vom `ScreenManager`; Maus-Dispatch selbst trägt keine Maske). | – | GLFW-Modifikator-Bitmaske | – |
| `Map<String, String> getThemeStyle()` | Liefert die Theme-Bindungen dieses Knotens (`#1842`): Eigenschaft zu `var(--token)`-Ausdruck bzw. lokale Token-Überschreibung (`--name` zu Wert). | – | unveränderliche Zuordnung | – |
| `UiNode setThemeStyle(Map<String, String> style)` | Setzt die Theme-Bindungen; angewendet werden sie von `UiThemeTokenSheet`. | `style`: Zuordnung (darf `null` sein) | `this` | – |
| `Vec2f measure(float availableWidth, float availableHeight)` | Computes preferred dimensions given available container space. | `availableWidth`: available width in logical pixels<br>`availableHeight`: available height in logical pixels | desired `Vec2f` dimensions | – |
| `void layout(Rect2f resolvedBounds)` | Assigns resolved layout bounds and recursively lays out children. | `resolvedBounds`: resolved bounds in logical canvas coordinates | – | – |
| `void update(double dt)` | Advances animations/timers for this node and visible children. | `dt`: frame delta in seconds | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | Renders this node and its visible children via `RenderPipeline2D`. | `pipeline`: active 2D render pipeline<br>`fontManager`: font manager (nullable in headless tests)<br>`textureManager`: texture manager (nullable in headless tests)<br>`elapsedSeconds`: total elapsed clock seconds for animated text/effects | – | – |
| `UiNode dispatchMouseMove(float lx, float ly)` | Dispatches a mouse move event in logical canvas coordinates and updates `hovered`. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate | deepest hovered interactive node, if any | – |
| `boolean dispatchMouseDown(float lx, float ly, int button)` | Dispatches a mouse button press event in top-down z-order (last child first). | `lx`: logical X coordinate<br>`ly`: logical Y coordinate<br>`button`: GLFW mouse button code | `true` if consumed by this node or a descendant | – |
| `boolean dispatchMouseUp(float lx, float ly, int button)` | Dispatches a mouse button release event. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate<br>`button`: GLFW mouse button code | `true` if handled | – |
| `boolean dispatchMouseScroll(float lx, float ly, double scrollY)` | Dispatches mouse wheel scrolling inside bounds. | `lx`: logical X coordinate<br>`ly`: logical Y coordinate<br>`scrollY`: scroll wheel delta | `true` if consumed | – |
| `boolean dispatchKeyPressed(int key, int mods)` | Dispatches a key press to this node or its children. | `key`: GLFW key code<br>`mods`: active GLFW modifier flags | `true` if consumed | – |
| `boolean dispatchCharTyped(char ch)` | Dispatches a typed Unicode character to this node or its children. | `ch`: typed Unicode character | `true` if consumed | – |
| `void setHoveredDeep(boolean hovered)` | Sets the hoveredDeep value. | `hovered`: the hovered argument | – | – |
| `UiNode addChild(UiNode child)` | Executes `addChild`. | `child`: the child argument | the resulting value | – |
| `boolean removeChild(UiNode child)` | Executes `removeChild`. | `child`: the child argument | the resulting value | – |
| `void clearChildren()` | Executes `clearChildren`. | – | – | – |
| `List<UiNode> getChildren()` | Returns the children value. | – | the resulting value | – |
| `UiNode getParent()` | Returns the parent value. | – | the resulting value | – |
| `Rect2f getContentBounds()` | Returns the contentBounds value. | – | the resulting value | – |
| `UiNode setPadding(float all)` | Sets the padding value. | `all`: the all argument | the resulting value | – |
| `UiNode setPadding(float horizontal, float vertical)` | Executes `setPadding`. | `horizontal`: the horizontal argument<br>`vertical`: the vertical argument | the resulting value | – |
| `UiNode setPadding(float left, float top, float right, float bottom)` | Executes `setPadding`. | `left`: the left argument<br>`top`: the top argument<br>`right`: the right argument<br>`bottom`: the bottom argument | the resulting value | – |
| `String getId()` | Returns the id value. | – | the resulting value | – |
| `UiNode setId(String id)` | Sets the id value. | `id`: the id argument | the resulting value | – |
| `Rect2f getBounds()` | Returns the bounds value. | – | the resulting value | – |
| `UiNode setBounds(Rect2f bounds)` | Sets the bounds value. | `bounds`: the bounds argument | the resulting value | – |
| `float getPreferredWidth()` | Returns the preferredWidth value. | – | the resulting value | – |
| `UiNode setPreferredWidth(float w)` | Sets the preferredWidth value. | `w`: the w argument | the resulting value | – |
| `float getPreferredHeight()` | Returns the preferredHeight value. | – | the resulting value | – |
| `UiNode setPreferredHeight(float h)` | Sets the preferredHeight value. | `h`: the h argument | the resulting value | – |
| `UiNode setPreferredSize(float w, float h)` | Executes `setPreferredSize`. | `w`: the w argument<br>`h`: the h argument | the resulting value | – |
| `float getPaddingLeft()` | Returns the paddingLeft value. | – | the resulting value | – |
| `float getPaddingTop()` | Returns the paddingTop value. | – | the resulting value | – |
| `float getPaddingRight()` | Returns the paddingRight value. | – | the resulting value | – |
| `float getPaddingBottom()` | Returns the paddingBottom value. | – | the resulting value | – |
| `boolean isVisible()` | Returns whether visible is active. | – | the resulting value | – |
| `UiNode setVisible(boolean visible)` | Sets the visible value. | `visible`: the visible argument | the resulting value | – |
| `boolean isEnabled()` | Returns whether enabled is active. | – | the resulting value | – |
| `UiNode setEnabled(boolean enabled)` | Sets the enabled value. | `enabled`: the enabled argument | the resulting value | – |
| `int getTabIndex()` | Manueller Platz in der Tab-Reihenfolge (`#1903`): positive Werte zuerst und aufsteigend, `0` in Baumreihenfolge, negative werden von Tab übersprungen. | – | Tab-Index | – |
| `UiNode setTabIndex(int index)` | Setzt den Tab-Index (`#1903`). | `index`: Tab-Index | dieser Knoten | – |
| `boolean isFocusable()` | Returns whether focusable is active. | – | the resulting value | – |
| `UiNode setFocusable(boolean focusable)` | Sets the focusable value. | `focusable`: the focusable argument | the resulting value | – |
| `boolean isHovered()` | Returns whether hovered is active. | – | the resulting value | – |
| `boolean isFocused()` | Returns whether focused is active. | – | the resulting value | – |
| `UiNode setFocused(boolean focused)` | Sets the focused value. | `focused`: the focused argument | the resulting value | – |
| `boolean isPressed()` | Returns whether pressed is active. | – | the resulting value | – |
| `float getAlpha()` | Returns the alpha value. | – | the resulting value | – |
| `UiNode setAlpha(float alpha)` | Sets the alpha value. | `alpha`: the alpha argument | the resulting value | – |
| `String getBackgroundColorHex()` | Returns the backgroundColorHex value. | – | the resulting value | – |
| `UiNode setBackgroundColorHex(String hex)` | Sets the backgroundColorHex value. | `hex`: the hex argument | the resulting value | – |
| `String getBorderColorHex()` | Returns the borderColorHex value. | – | the resulting value | – |
| `UiNode setBorderColorHex(String hex)` | Sets the borderColorHex value. | `hex`: the hex argument | the resulting value | – |
| `float getBorderThickness()` | Returns the borderThickness value. | – | the resulting value | – |
| `UiNode setBorderThickness(float t)` | Sets the borderThickness value. | `t`: the t argument | the resulting value | – |
| `float getCornerRadius()` | Returns the cornerRadius value. | – | the resulting value | – |
| `UiNode setCornerRadius(float r)` | Sets the cornerRadius value. | `r`: the r argument | the resulting value | – |
| `String getAudioRole()` | Liefert die Audio-Rolle für das `UiAudioThemeSheet` (`#1946`). | – | Rolle oder `null` für die Rolle nach Widget-Typ | – |
| `UiNode setAudioRole(String role)` | Setzt die Audio-Rolle, z. B. `button.primary`. | `role`: Rolle oder `null` | dieser Knoten | – |
| `int getElevation()` | Liefert die Höhenstufe für den Schattenwurf (`#1994`). | – | `0` (flach) bis `5` | – |
| `UiNode setElevation(int level)` | Setzt die Höhenstufe; höhere Knoten werfen breitere und weichere Schatten. | `level`: `0` bis `5` | dieser Knoten | – |
| `String getTooltipText()` | Returns the hover tooltip text associated with this UI node. | – | tooltip text (empty string if unset) | – |
| `UiNode setTooltipText(String tooltipText)` | Sets hover tooltip text shown when the pointer rests over this UI node. | `tooltipText`: tooltip text (null treated as empty) | `this` | – |
| `boolean isMirrored()` | Liefert, ob dieser Knoten gerade horizontal gespiegelt (RTL) angeordnet ist (`#2634`). Widgets mit interner Laufrichtung (Fortschrittsbalken, Scrollbar, Navigationspfeile) werten das Flag beim Zeichnen aus. | – | `true` bei aktivem RTL-Spiegeln | – |
| `List<UiResponsive.Rule> getResponsiveRules()` | Liefert die responsiven `@media`-/`@container`-Regeln dieses Knotens (`#1846`). | – | unveränderliche Regelliste | – |
| `UiNode setResponsiveRules(List<UiResponsive.Rule> rules)` | Setzt die responsiven Regeln; ausgewertet werden sie bei jedem `Screen#layout(float, float)`. | `rules`: Regeln (darf `null` sein) | `this` | – |
| `int getZIndex()` | Liefert den `z-index` dieses Knotens (`#1852`). | – | Stapelwert, Standard `0` | – |
| `UiNode setZIndex(int value)` | Setzt den `z-index` gegenüber den Geschwistern. Jeder Knoten bildet für seine Kinder einen eigenen Stapelkontext (`isolation: isolate` gilt damit immer): Kinder durchbrechen nie die Ebene ihres Elternteils. | `value`: Stapelwert; höher liegt weiter oben, bei Gleichstand zählt die Kind-Reihenfolge | `this` | – |
| `UiStateStyles getStateStyles()` | Liefert die Pseudo-Klassen-Styles (`#1861`). | – | Styles oder `null` | – |
| `UiNode setStateStyles(UiStateStyles styles)` | Setzt die Pseudo-Klassen-Styles; sie überlagern beim Zeichnen die Grundwerte. | `styles`: Styles oder `null` | `this` | – |
| `boolean isInvalid()` | Liefert, ob der Knoten als ungültig markiert ist (`:invalid`). | – | `true` bei ungültiger Eingabe | – |
| `UiNode setInvalid(boolean value)` | Markiert den Knoten als ungültig. | `value`: `true` bei ungültiger Eingabe | `this` | – |
| `UiNode setAspectRatio(float ratio)` | Setzt das Seitenverhältnis Breite/Höhe (`#1856`); wirkt, wenn höchstens eine Dimension vorgegeben ist. | `ratio`: Verhältnis, `0` schaltet ab | `this` | – |
| `float getAspectRatio()` | Liefert das Seitenverhältnis. | – | Breite durch Höhe oder `0` | – |
| `UiNode setSizeExpressions(CssExpression width, CssExpression height)` | Setzt vorkompilierte Maßausdrücke (`#1855`); ausgewertet werden sie bei jedem Screen-Layout. | `width`: Breite oder `null`<br>`height`: Höhe oder `null` | `this` | – |

## `UiPolishAndServices`

```text
final class UiPolishAndServices
```

Cohesive suite of runtime UI polish, accessibility, layout auditing, skinning, and interactive HUD helpers completing Wave P2-5 Chapter 5 goals (`#0358`–`#0425`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f applySafezoneMargin(Rect2f baseBounds, PreferencesState prefs, float logicalWidth, float logicalHeight)` | Computes horizontal safezone-inset bounds honoring `PreferencesState#getSafezoneMarginPx()` symmetrically (`#0398`). | `baseBounds`: unpadded edge HUD bounds<br>`prefs`: active preferences state<br>`logicalWidth`: logical canvas width<br>`logicalHeight`: logical canvas height | clamped bounds inside safezone margins | – |

## `UiPolishAndServices.AdaptiveDialogueBoxCalculator`

```text
static final class UiPolishAndServices.AdaptiveDialogueBoxCalculator
```

Calculates adaptive dialogue container height for long translations and speaker plaque alignment based on active character X coordinate (`#0416`, `#0417`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float computeBoxHeight(float baseHeight, int lineCount, float lineHeightPx)` | Computes adaptive dialogue box height preventing overflow when wrapped lines exceed 4. | `baseHeight`: default box height (e.g. `250 px`)<br>`lineCount`: wrapped dialogue line count<br>`lineHeightPx`: height per wrapped line | adaptive height `>= baseHeight` | – |
| `static UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment computeNameBoxAlignment(float speakerStageX, float logicalWidth)` | Determines horizontal speaker plaque alignment from speaker sprite stage X (`[0..1920]`). | `speakerStageX`: speaker center X position in logical pixels<br>`logicalWidth`: logical stage width | `NameBoxAlignment` | – |

## `UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment`

```text
static final enum UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment
```

Plaque alignment relative to character stage position.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Align speaker plaque left above left-stage characters. |
| `CENTER` | Align speaker plaque center above centered characters or narrator. |
| `RIGHT` | Align speaker plaque right above right-stage characters. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment[] values()` | – | – | – | – |
| `static UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment valueOf(String name)` | – | `name` | – | – |

## `UiPolishAndServices.BubbleCollisionResolver`

```text
static final class UiPolishAndServices.BubbleCollisionResolver
```

Resolves vertical collisions among simultaneous speech bubbles while keeping character eye exclusion rectangles unobstructed (`#0380`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Rect2f> resolveOverlaps(List<Rect2f> bubbles, List<Rect2f> eyeZones, float paddingPx)` | Adjusts bubble rectangles in place so no two bubbles overlap and none cover eye zones. | `bubbles`: mutable list of bubble bounds<br>`eyeZones`: head/eye exclusion rectangles<br>`paddingPx`: minimum separation gap in pixels | resolved non-overlapping list of `Rect2f` bounds | – |

## `UiPolishAndServices.ChoiceHistoryTracker`

```text
static final class UiPolishAndServices.ChoiceHistoryTracker
```

Tracks previously picked menu options globally inside `PersistentAccess` across playthroughs and saves (`#0422`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void recordChoice(PersistentAccess persistent, String labelName, String optionText)` | Records that `optionText` under `labelName` was chosen previously. | `persistent`: persistent cross-save store<br>`labelName`: menu label identifier<br>`optionText`: visible option text | – | – |
| `static boolean wasPreviouslyChosen(PersistentAccess persistent, String labelName, String optionText)` | Returns whether `optionText` under `labelName` was already picked before. | `persistent`: persistent cross-save store<br>`labelName`: menu label identifier<br>`optionText`: visible option text | `true` if chosen in any prior run | – |

## `UiPolishAndServices.ControlLegendFormatter`

```text
static final class UiPolishAndServices.ControlLegendFormatter
```

Generates live keyboard &amp; controller binding legend strings for About/Help overlays reflecting custom remappings (`#1004`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ControlLegendFormatter()` | Creates a `ControlLegendFormatter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> formatBindings(KeybindingRemapper remapper, String language)` | Formats ordered legend rows from `remapper` (`#1004`). | `remapper`: keybinding remapper (must not be `null`)<br>`language`: locale language code (`"de"` or `"en"`) | immutable list of `"action: keyName"` legend lines | – |

## `UiPolishAndServices.DialoguePunctuationPacer`

```text
static final class UiPolishAndServices.DialoguePunctuationPacer
```

Evaluates punctuation pauses (`180 ms`) and explicit `{p}` cues during typewriter text reveal, disabling all pauses when instant text mode is active (`#0384`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PUNCTUATION_PAUSE_SEC` | `double` | `0.18` | Standard punctuation pause duration in seconds. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double computePauseSeconds(char ch, boolean explicitCue, double textSpeedCps, double maxCps)` | Computes pause duration in seconds after character `ch` (or `{p}` tag), returning `0.0` when instant reveal (`textSpeedCps >= maxCps`) is active. | `ch`: revealed character<br>`explicitCue`: `true` when an explicit `{p}` pause tag was reached<br>`textSpeedCps`: active characters-per-second speed<br>`maxCps`: threshold treated as instant reveal | pause delay in seconds | – |

## `UiPolishAndServices.GalleryViewerController`

```text
static final class UiPolishAndServices.GalleryViewerController
```

Fullscreen CG zoom, pan, double-click Fit-to-Screen reset, and variation switcher backing `GalleryScreen` (`#0370`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GalleryViewerController()` | Creates a new CG gallery viewer controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setZoom(float zoom)` | Adjusts zoom clamped within `[1.0, 4.0]`. | `zoom`: target zoom scale | – | – |
| `void pan(float dx, float dy)` | Pans current CG view offset. | `dx`: delta X<br>`dy`: delta Y | – | – |
| `void onDoubleClickReset()` | Handles double-click resetting zoom cleanly to `1.0x` Fit-to-Screen and centering pan. | – | – | – |
| `int switchVariation(int delta, int totalVariations)` | Advances variation index wrapping around `totalVariations`. | `delta`: step (`+1` / `-1`)<br>`totalVariations`: total variation count | updated 0-based variation index | – |
| `float getZoom()` | Returns current zoom scale (`1.0`..`4.0`). | – | zoom factor | – |
| `float getPanX()` | Returns current X pan offset. | – | pan X | – |
| `float getPanY()` | Returns current Y pan offset. | – | pan Y | – |
| `int getVariationIndex()` | Returns active variation index. | – | variation index | – |

## `UiPolishAndServices.GameplayStatsPresenter`

```text
static final class UiPolishAndServices.GameplayStatsPresenter
```

Tracks live gameplay session statistics (pausing cleanly while menus are open) and formats main-menu completion badges alongside `EngineVersion` (`#0386`, `#0400`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameplayStatsPresenter()` | Creates a new gameplay statistics presenter. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void tickPlayTime(double dt, boolean pauseMenuOpen)` | Advances active play timer unless the pause/main menu is currently open. | `dt`: delta seconds<br>`pauseMenuOpen`: `true` when pause overlay suppresses play time counting | – | – |
| `void updateStats(int readLines, int unlockedEndings, int totalEndings)` | Updates progression counters shown in About/Status and MainMenu screens. | `readLines`: number of dialogue lines read<br>`unlockedEndings`: number of discovered endings<br>`totalEndings`: total defined endings | – | – |
| `double getActivePlaySeconds()` | Returns accumulated active gameplay duration in seconds. | – | active play time in seconds | – |
| `int getCompletionPercent()` | Computes completion percentage `[0..100]` across discovered endings. | – | completion percent | – |
| `String formatMainMenuBadge()` | Formats the MainMenu status badge string showing completion percent and engine version. | – | main-menu badge text | – |

## `UiPolishAndServices.HotbarInventoryBinder`

```text
static final class UiPolishAndServices.HotbarInventoryBinder
```

Binds clickable UI inventory hotbar items to `$selected_item` in `StateStore` and optional label/use callbacks (`#0363`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotbarInventoryBinder()` | Creates a new hotbar inventory binder. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerItem(String itemId, Runnable onSelect)` | Registers a usable item slot with an action callback. | `itemId`: item identifier<br>`onSelect`: optional callback triggered when item is selected | – | – |
| `void selectItem(String itemId, StateStore stateStore)` | Selects `itemId`, sets `selected_item` in `stateStore`, and runs its callback. | `itemId`: selected item identifier<br>`stateStore`: active state store | – | – |

## `UiPolishAndServices.HoverGlossaryPreview`

```text
static final class UiPolishAndServices.HoverGlossaryPreview
```

Lightweight hover preview popup state for inline codex/glossary links that automatically dismisses on dialogue advance (`#0393`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoverGlossaryPreview()` | Creates a new hover glossary preview controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void showTerm(String termId, String summary)` | Activates the glossary hover preview for a term ID and summary. | `termId`: codex term identifier<br>`summary`: short explanation text | – | – |
| `void onDialogueAdvance()` | Clears active popup preview when advancing to the next dialogue line. | – | – | – |
| `boolean isVisible()` | Returns whether a glossary preview popup is active. | – | `true` if visible | – |
| `String getActiveSummary()` | Returns summary text shown in the hover popup. | – | summary text or null | – |

## `UiPolishAndServices.HudVisibilityController`

```text
static final class UiPolishAndServices.HudVisibilityController
```

Manages screenshot-friendly HUD hiding via `H` key or middle mouse click (`#0358`), refusing `H` whenever a `TextInput` currently holds keyboard focus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HudVisibilityController()` | Creates a new HUD visibility controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean toggleWithHKey(boolean textInputFocused)` | Handles pressing the `H` key. | `textInputFocused`: `true` if the user is typing in a text field | current HUD hidden state after handling | – |
| `boolean toggleWithMiddleClick()` | Toggles HUD visibility on middle mouse button click. | – | updated HUD hidden state | – |
| `boolean restoreOnPrimaryClick()` | Restores hidden HUD cleanly on the next standard mouse click. | – | `true` if this click restored a hidden HUD and should be consumed | – |
| `boolean isHudHidden()` | Returns whether dialogue box, quick menu, and HUD are currently hidden. | – | `true` when HUD is hidden | – |

## `UiPolishAndServices.InputDevicePromptFamily`

```text
static final enum UiPolishAndServices.InputDevicePromptFamily
```

Active input device family controlling prompt glyphs (`#0411`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD` | Standard PC keyboard and mouse glyphs. |
| `XBOX` | Xbox / XInput controller glyphs. |
| `PLAYSTATION` | PlayStation controller glyphs. |
| `NINTENDO` | Nintendo Switch controller glyphs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiPolishAndServices.InputDevicePromptFamily[] values()` | – | – | – | – |
| `static UiPolishAndServices.InputDevicePromptFamily valueOf(String name)` | – | `name` | – | – |

## `UiPolishAndServices.MusicRoomSeekController`

```text
static final class UiPolishAndServices.MusicRoomSeekController
```

Seek bar and Repeat-One controller for `MusicRoomScreen` (`#0371`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicRoomSeekController()` | Creates a new music room seek controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTrackDurationSeconds(double trackDurationSeconds)` | Sets active track duration in seconds. | `trackDurationSeconds`: total duration in seconds | – | – |
| `double seekByProgressClick(float normalizedRatio)` | Seeks to normalized progress bar click position `[0..1]`, returning target second. | `normalizedRatio`: clicked X ratio along seek bar | target playback position in seconds | – |
| `boolean toggleRepeatOne()` | Toggles Repeat-One track looping mode. | – | new Repeat-One state | – |
| `double getPositionSeconds()` | Returns current playback position in seconds. | – | playback position | – |
| `boolean isRepeatOne()` | Returns whether Repeat-One is enabled. | – | `true` if Repeat-One is active | – |

## `UiPolishAndServices.PromptGlyphMapper`

```text
static final class UiPolishAndServices.PromptGlyphMapper
```

Automatically swaps UI action glyphs (`[Space]` vs `[A]` vs `[✕]`) according to the most recently observed input device (`#0411`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PromptGlyphMapper()` | Creates a new prompt glyph mapper defaulting to keyboard glyphs. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setActiveFamily(UiPolishAndServices.InputDevicePromptFamily family)` | Updates the active prompt glyph family from latest input event. | `family`: active device family | – | – |
| `UiPolishAndServices.InputDevicePromptFamily getActiveFamily()` | Returns the active prompt glyph family. | – | device family | – |
| `String getPromptGlyph(String action)` | Resolves the localized prompt glyph token for an abstract UI action (`confirm`, `cancel`, `menu`). | `action`: abstract action identifier | display glyph badge (e.g., `"[Space]"`, `"[A]"`, `"[✕]"`) | – |

## `UiPolishAndServices.SaveSlotMetaManager`

```text
static final class UiPolishAndServices.SaveSlotMetaManager
```

Manages custom save-slot labels, favorite write-protection pinning, and `1..9` keyboard page jumping (`#0392`, `#0401`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSlotMetaManager()` | Creates a new save-slot metadata manager. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void renameSlot(String slotId, String label)` | Renames a save slot with a player-chosen label. | `slotId`: save slot identifier<br>`label`: custom label | – | – |
| `String getSlotLabel(String slotId)` | Returns custom slot label if present. | `slotId`: save slot identifier | custom label or empty string | – |
| `void setPinned(String slotId, boolean pinned)` | Pins or unpins a save slot to protect against accidental overwrite/deletion. | `slotId`: save slot identifier<br>`pinned`: `true` to enable write protection | – | – |
| `boolean isPinned(String slotId)` | Returns whether `slotId` is favorite-pinned. | `slotId`: save slot identifier | `true` when write-protected | – |
| `boolean canModifySlot(String slotId, boolean explicitUnlock)` | Checks whether overwriting/deleting `slotId` is allowed unless explicitly unlocked. | `slotId`: save slot identifier<br>`explicitUnlock`: `true` when player explicitly confirmed unlocking | `true` if modification is permitted | – |
| `int jumpToPage(int pageNumber, int totalPages)` | Jumps directly to save-slot page `[1..9]` via number hotkeys. | `pageNumber`: requested 1-based page number<br>`totalPages`: maximum available pages | resulting active page number | – |
| `int getCurrentPage()` | Returns current 1-based page index. | – | active page | – |

## `UiPolishAndServices.SpeakerDimmingDirector`

```text
static final class UiPolishAndServices.SpeakerDimmingDirector
```

Smoothly dims non-speaking sprites to `0.72` alpha/brightness while brightening the active speaker to `1.0` over `0.15 s` (`#0361`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIM_ALPHA` | `float` | `0.72` | Canonical non-speaking brightness/alpha target. |
| `BLEND_DURATION_SECONDS` | `double` | `0.15` | Transition duration in seconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeakerDimmingDirector()` | Creates a new speaker dimming director. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setActiveSpeakerTag(String speakerTag)` | Sets the currently speaking character sprite tag. | `speakerTag`: speaking tag (null/blank means narrator, dimming none) | – | – |
| `void update(SceneController controller, double dt)` | Advances alpha interpolation across all active stage sprites on `controller`. | `controller`: active scene stage controller<br>`dt`: frame delta seconds | – | – |
| `float getSpriteBrightness(String spriteTag)` | Returns tracked alpha multiplier for `spriteTag`. | `spriteTag`: sprite tag | alpha in `[0.72, 1.0]` | – |

## `UiPolishAndServices.TabOrderAuditor`

```text
static final class UiPolishAndServices.TabOrderAuditor
```

Walks a `Screen` UI tree to verify keyboard focus/Tab reachability across visible focusable widgets (`#0981`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabOrderAuditor()` | Creates a `TabOrderAuditor`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> collectFocusableIds(Screen screen)` | Collects IDs of all visible, enabled, focusable widgets in pre-order traversal (`#0981`). | `screen`: UI screen to audit (must not be `null`) | immutable list of focusable node identifiers | – |

## `UiPolishAndServices.UiCue`

```text
static final enum UiPolishAndServices.UiCue
```

UI audio cues routed by `UiSoundCueRouter` (`#0381`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOVER` | Pointer or keyboard focus entered a widget. |
| `CLICK` | Button or menu option activated. |
| `BACK` | Screen closed or navigated back. |
| `SAVE` | Game progress saved to a slot. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiPolishAndServices.UiCue[] values()` | – | – | – | – |
| `static UiPolishAndServices.UiCue valueOf(String name)` | – | `name` | – | – |

## `UiPolishAndServices.UiLayoutOverlapAuditor`

```text
static final class UiPolishAndServices.UiLayoutOverlapAuditor
```

Audits built-in `Screen`s across standard and compact resolutions (`1920x1080`, `1280x720`, `800x600`) to detect unintended sibling button overlaps (`#0419`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> findSiblingButtonOverlaps(List<Screen> screens, float width, float height)` | Audits sibling interactive widgets within `screens` at `(width, height)`. | `screens`: screens to lay out and inspect<br>`width`: logical test width<br>`height`: logical test height | list of overlap descriptions (empty means 0 overlaps) | – |

## `UiPolishAndServices.UiSkinRegistry`

```text
static final class UiPolishAndServices.UiSkinRegistry
```

Registers project-level `NineSliceDrawable` UI skins with seamless fallback to the default Dark-Slate vector style (`#0377`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiSkinRegistry()` | Creates an empty UI skin registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerSkin(String slotKey, NineSliceDrawable drawable)` | Registers a custom nine-slice skin under a widget slot key (e.g. `"dialogue_box"`). | `slotKey`: UI slot key<br>`drawable`: custom nine-slice border skin | – | – |
| `NineSliceDrawable resolveSkinOrFallback(String slotKey)` | Resolves a registered custom skin or returns `null` to trigger clean Dark-Slate fallback. | `slotKey`: UI slot key | registered `NineSliceDrawable`, or `null` for vector fallback | – |

## `UiPolishAndServices.UiSoundCueRouter`

```text
static final class UiPolishAndServices.UiSoundCueRouter
```

Routes UI sound cues while strictly honoring SFX mute (`volume <= 0`) (`#0381`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiSoundCueRouter()` | Creates a new UI sound cue router. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSfxVolume(float sfxVolume)` | Updates active SFX volume multiplier `[0, 1]`. | `sfxVolume`: normalized SFX gain | – | – |
| `float getSfxVolume()` | Returns configured SFX volume. | – | SFX gain in `[0, 1]` | – |
| `boolean trigger(UiPolishAndServices.UiCue cue)` | Emits a UI sound cue if SFX gain is above zero. | `cue`: UI sound cue | `true` if the cue was emitted (not muted) | – |
| `List<UiPolishAndServices.UiCue> getEmittedCues()` | Returns unmodifiable list of recorded non-muted cues. | – | emitted UI cues | – |

## `UiPolishAndServices.UiWidgetTreeDumper`

```text
static final class UiPolishAndServices.UiWidgetTreeDumper
```

Debug inspector utility (`Shift+U`, `#0414`) formatting a readable widget tree dump with computed `Rect2f` layout bounds across all visible screens.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String dump(ScreenManager manager)` | Dumps all visible screens and nested `UiNode` bounds registered in `manager`. | `manager`: screen manager to inspect | structured multi-line hierarchy report | – |

## `UiPolishAndServices.WasdArenaHudGuide`

```text
static final class UiPolishAndServices.WasdArenaHudGuide
```

Walkable arena control hint banner tied to `wasd_init` / `wasd_stop` (`#0394`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BANNER_TEXT` | `String` | `"[WASD] Bewegen · [Leertaste] Springen · [Esc] Menü"` | Canonical German/localized control banner text. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WasdArenaHudGuide()` | Creates a new hidden WASD arena HUD guide. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void syncFromWasdState(boolean wasdActive)` | Updates guide visibility from active exploration state. | `wasdActive`: `true` when `wasd_init` is active | – | – |
| `boolean isVisible()` | Returns whether the WASD HUD guide is visible. | – | `true` if active | – |

## `UiRange`

```text
@interface UiRange
```

Zulässiger Zahlenbereich einer Record-Komponente für `RecordSchemaFormBuilder` (`#1932`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double min()` | Untergrenze. | – | Minimum | – |
| `double max()` | Obergrenze. | – | Maximum | – |

## `UiResponsive`

```text
final class UiResponsive
```

Responsive `@media`- und `@container`-Layout-Queries (`#1846`): schalten Flex-/Grid-Richtung, Schriftgrößen, Sichtbarkeit und Maße von Widgets anhand von Viewport-Aspect oder Breite des Elterncontainers um. In `.vjava` stehen die Regeln als Block innerhalb eines Widgets: flexbox direction=row: &#64;media (orientation: portrait): direction column &#64;container (max-width: 700): font\_size 18 Bedingungen sind `(feature: wert)`-Gruppen, mit `and` verknüpft. Features: `orientation` (`portrait`, `landscape`, `square`), `aspect`/`min-aspect`/`max-aspect` (Breite durch Höhe, geschrieben `9:16`, `9/16` oder als Dezimalzahl) sowie `min-width`, `max-width`, `min-height`, `max-height` in logischen Pixeln. `@media` wertet den Viewport aus, `@container` die Inhaltsfläche des Elternknotens. Überschreibbare Eigenschaften: `direction`, `wrap`, `gap` (Flexbox), `cols` (GridBox), `spacing` (VBox/HBox), `font_size` (Text, Button), `visible`, `alpha`, `width`, `height` (Pixel oder `%` des Elternknotens) sowie `xalign`/`yalign` (Kinder von `Fixed` mit Ausrichtung). Greift keine Regel mehr, kehrt der Knoten zu seinen ursprünglichen Werten zurück.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PASSES` | `int` | `4` | Maximale Anzahl Layout-Durchläufe, bis die Regeln stabil sind. |
| `PROPERTIES` | `Set<String>` | – | Eigenschaften, die Regeln überschreiben dürfen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String encodeKey(UiResponsive.Kind kind, String condition, String property)` | Kodiert eine Regel-Eigenschaft als Schlüssel der `ScreenItem`-Eigenschaften, z. B. `@media (orientation: portrait)\|direction`. | `kind`: Art<br>`condition`: Bedingung<br>`property`: Eigenschaft | Schlüssel | – |
| `static boolean isRuleKey(String key)` | Liefert, ob der Schlüssel eine Regel kodiert. | `key`: Eigenschaftsschlüssel | `true` bei `@media`/`@container` | – |
| `static Map<String, String> plainProperties(Map<String, String> properties)` | Entfernt alle Regel-Schlüssel aus einer Eigenschaftszuordnung. | `properties`: Widget-Eigenschaften | Zuordnung ohne Regeln | – |
| `static List<UiResponsive.Rule> rulesOf(Map<String, String> properties)` | Dekodiert die Regeln aus Widget-Eigenschaften. | `properties`: Widget-Eigenschaften | Regeln in Reihenfolge der Bedingungen | `IllegalArgumentException`: bei ungültiger Bedingung oder Eigenschaft |
| `static List<String> check(Map<String, String> properties)` | Prüft die Regeln eines Widgets ohne Aufbau (für den Linter). | `properties`: Widget-Eigenschaften | Fehlermeldungen; leer, wenn alles gültig ist | – |
| `static boolean apply(UiNode root, float viewportWidth, float viewportHeight)` | Wertet die Regeln aller Knoten unterhalb von `root` aus und schreibt geänderte Eigenschaften. | `root`: Wurzel<br>`viewportWidth`: Viewport-Breite<br>`viewportHeight`: Viewport-Höhe | `true`, wenn sich mindestens eine Eigenschaft geändert hat (neues Layout nötig) | – |

## `UiResponsive.Kind`

```text
static final enum UiResponsive.Kind
```

Art der Abfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MEDIA` | Viewport-Abfrage. |
| `CONTAINER` | Abfrage der Elterncontainer-Fläche. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiResponsive.Kind[] values()` | – | – | – | – |
| `static UiResponsive.Kind valueOf(String name)` | – | `name` | – | – |
| `String keyword()` | Liefert das `.vjava`-Schlüsselwort. | – | `@media` oder `@container` | – |

## `UiResponsive.Rule`

```text
static final record UiResponsive.Rule
```

Eine Abfrage samt Überschreibungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `UiResponsive.Kind` | `Kind#MEDIA` oder `Kind#CONTAINER` |
| `condition` | `String` | Bedingung, z. B. `(orientation: portrait)` |
| `properties` | `Map<String, String>` | Eigenschaft zu Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rule(UiResponsive.Kind kind, String condition, Map<String, String> properties)` | Prüft Bedingung und Eigenschaften und kopiert die Zuordnung. | `kind`<br>`condition`<br>`properties` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiResponsive.Rule media(String condition, Map<String, String> properties)` | Erzeugt eine `@media`-Regel. | `condition`: Bedingung<br>`properties`: Überschreibungen | Regel | – |
| `static UiResponsive.Rule container(String condition, Map<String, String> properties)` | Erzeugt eine `@container`-Regel. | `condition`: Bedingung<br>`properties`: Überschreibungen | Regel | – |
| `boolean matches(UiResponsive.Size size)` | Prüft die Bedingung. | `size`: Viewport bzw. Containerfläche, je nach `kind()` | `true`, wenn alle Gruppen zutreffen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UiResponsive.Kind kind()` | – | – | – | – |
| `String condition()` | – | – | – | – |
| `Map<String, String> properties()` | – | – | – | – |

## `UiResponsive.Size`

```text
static final record UiResponsive.Size
```

Messgrößen, gegen die eine Bedingung geprüft wird.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `float` | Breite in logischen Pixeln |
| `height` | `float` | Höhe in logischen Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Size(float width, float height)` | – | `width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `UiShaderEffectNode`

```text
class UiShaderEffectNode extends UiNode implements AutoCloseable
```

Container, der auf seinen Teilbaum einen Post-Effekt legt (`#1922`). Bei reduzierten Effekten werden die Kinder direkt gezeichnet; das Layout ist in beiden Fällen dasselbe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiShaderEffectNode(UiLayerPass.Effect effect, BooleanSupplier reducedEffects)` | Erzeugt den Effekt-Container. | `effect`: Effekt<br>`reducedEffects`: live gelesen, z. B. `preferences::isReduceMotion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiShaderEffectNode add(UiNode child)` | Fügt ein Kind hinzu. | `child`: Kind | `this` | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)` | – | `pipeline`<br>`fontManager`<br>`textureManager`<br>`elapsedSeconds` | – | – |
| `void close()` | – | – | – | – |

## `UiSignalBindings`

```text
final class UiSignalBindings
```

Bindet `SignalNode`s aus `de.swfdtf.state` an `UiNode`-Eigenschaften (`#1824`). Die numerischen Bindungen (`alpha`, `visible`, `enabled`, Bar-Wert, bevorzugte Größe) sind im Steady-State allokationsfrei; Textbindungen erzeugen naturgemäß Strings, sofern der Signalwert kein String ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SignalBinding bindAlpha(UiNode node, SignalNode signal)` | Bindet `UiNode#setAlpha(float)`. | `node`: Knoten<br>`signal`: Signal (Wert 0..1) | Binding | – |
| `static SignalBinding bindVisible(UiNode node, SignalNode signal)` | Bindet `UiNode#setVisible(boolean)` (sichtbar bei Wert ≠ 0). | `node`: Knoten<br>`signal`: Signal | Binding | – |
| `static SignalBinding bindEnabled(UiNode node, SignalNode signal)` | Bindet `UiNode#setEnabled(boolean)` (aktiv bei Wert ≠ 0). | `node`: Knoten<br>`signal`: Signal | Binding | – |
| `static SignalBinding bindPreferredWidth(UiNode node, SignalNode signal)` | Bindet `UiNode#setPreferredWidth(float)`. | `node`: Knoten<br>`signal`: Signal (Pixel) | Binding | – |
| `static SignalBinding bindBarValue(Bar bar, SignalNode signal)` | Bindet `Bar#setValue(float)`. | `bar`: Balken<br>`signal`: Signal | Binding | – |
| `static SignalBinding bindText(TextWidget text, SignalNode signal)` | Bindet `TextWidget#setText(String)` an den Objektwert (Rückfall: numerischer Wert). | `text`: Text-Widget<br>`signal`: Signal | Binding | – |

## `UiSnippetHistoryDrawer`

```text
final class UiSnippetHistoryDrawer extends VBox
```

Schublade mit fertigen Flexbox-/Grid-Mustern und den zuletzt kopierten Widget-Blöcken (`#1982`). Ein Klick fügt den Block als eigene Zeilen an der Cursorposition ein, eingerückt wie die Umgebung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HISTORY_LIMIT` | `int` | `25` | Höchstzahl gemerkter Blöcke. |
| `PATTERNS` | `List<List<String>>` | – | Fertige Muster: Titel und Block. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiSnippetHistoryDrawer(Supplier<TextInput> editor)` | Erzeugt die Schublade. | `editor`: Ziel-Editor oder `null`, wenn keiner offen ist | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void observeClipboard(String copied)` | Übernimmt einen Inhalt der Zwischenablage, wenn er neu ist und wie ein Widget-Block aussieht. | `copied`: Zwischenablage | – | – |
| `List<String> history()` | Gemerkte Blöcke, neueste zuerst. | – | Kopie | – |
| `boolean insert(String block)` | Fügt einen Block an der Cursorposition ein. | `block`: Block ohne Einrückung | ob ein Editor offen war | – |

## `UiStateStyles`

```text
final class UiStateStyles
```

Pseudo-Klassen-Styles eines Widgets (`#1861`). In `.vjava`: textbutton "Start": :hover: background "#202840" :focus-visible: border\_color "#58a6ff" border\_thickness 2 Treffen mehrere Zustände zu, gewinnt der später in `Pseudo` genannte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BACKGROUND` | `String` | `"background"` | Hintergrundfarbe. |
| `BORDER_COLOR` | `String` | `"border_color"` | Rahmenfarbe. |
| `BORDER_THICKNESS` | `String` | `"border_thickness"` | Rahmenstärke in Pixeln. |
| `COLOR` | `String` | `"color"` | Textfarbe (Buttons). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiStateStyles of(Map<String, String> properties)` | Liest die Zustandsblöcke aus Widget-Eigenschaften (Schlüssel `:zustand\|eigenschaft`). | `properties`: Widget-Eigenschaften | Styles oder `null`, wenn keine vorhanden sind | `IllegalArgumentException`: bei unbekanntem Zustand oder unbekannter Eigenschaft |
| `static Map<String, String> plainProperties(Map<String, String> properties)` | Entfernt alle Zustands-Schlüssel. | `properties`: Widget-Eigenschaften | Zuordnung ohne Zustandsblöcke | – |
| `String resolve(UiNode node, String property, String base)` | Liefert den wirksamen Wert. | `node`: Knoten<br>`property`: Eigenschaft<br>`base`: Grundwert | Wert des höchstpriorisierten aktiven Zustands oder `base` | – |

## `UiStateStyles.Pseudo`

```text
static final enum UiStateStyles.Pseudo
```

Unterstützte Pseudo-Klassen in aufsteigender Priorität.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOVER` | Zeiger über dem Widget. |
| `FOCUS` | Widget hat den Fokus. |
| `FOCUS_VISIBLE` | Fokus per Tastatur oder Gamepad. |
| `CHECKED` | Checkbox oder Schalter ist an. |
| `INVALID` | Als ungültig markiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiStateStyles.Pseudo[] values()` | – | – | – | – |
| `static UiStateStyles.Pseudo valueOf(String name)` | – | `name` | – | – |
| `boolean matches(UiNode node)` | Prüft, ob der Zustand auf den Knoten zutrifft. | `node`: Knoten | `true`, wenn aktiv | – |

## `UiStyleHotPatchBridge`

```text
final class UiStyleHotPatchBridge implements AutoCloseable
```

Lokale Socket-Brücke, die Tokens, Abstände und Flex-Eigenschaften in das laufende Vorschau-Spiel patcht (`#1937`). Nur Loopback, mit Einmal-Schlüssel. Empfang im Hintergrund, Anwenden auf dem Render-Thread, ohne Neubau der Szene.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiStyleHotPatchBridge(Runnable wake)` | Startet die Spielseite auf einem freien Port. | `wake`: wird bei jedem Empfang aufgerufen, z. B. `GLFW::glfwPostEmptyEvent` | `IOException`: wenn kein Socket geöffnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Port. | – | Loopback-Port | – |
| `String key()` | Schlüssel, den das Studio vorlegen muss. | – | Hex-Text | – |
| `int applyPending(UiNode root, UiThemeTokenSheet themes)` | Wendet alle empfangenen Patches an (Render-Thread) und layoutet neu. | `root`: laufender Widget-Baum<br>`themes`: Token-Sheet des Baums | Anzahl angewandter Patches | – |
| `int applyPending(List<UiNode> roots, UiThemeTokenSheet themes)` | Wie `applyPending(UiNode, UiThemeTokenSheet)` für mehrere Bäume, etwa alle sichtbaren Screens. | `roots`: Widget-Bäume<br>`themes`: Token-Sheet | Anzahl angewandter Patches | – |
| `void close()` | – | – | – | `IOException` |

## `UiStyleHotPatchBridge.Client`

```text
static final class UiStyleHotPatchBridge.Client implements AutoCloseable
```

Studio-Seite: hält eine Verbindung offen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Client(int port, String key)` | Verbindet mit dem Spiel. | `port`: Port<br>`key`: Schlüssel | `IOException`: bei Verbindungsfehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void send(String nodeId, String property, String value)` | Sendet eine Änderung. | `nodeId`: Knoten-ID oder leer<br>`property`: Eigenschaft oder Token<br>`value`: Wert (ohne Zeilenumbruch und Tab) | – | `IOException`: bei Verbindungsfehlern |
| `void close()` | – | – | – | `IOException` |

## `UiStyleHotPatchBridge.Patch`

```text
static final record UiStyleHotPatchBridge.Patch
```

Ein Patch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeId` | `String` | Knoten-ID, leer für Theme-Tokens |
| `property` | `String` | Token (`--name`) oder Eigenschaft |
| `value` | `String` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Patch(String nodeId, String property, String value)` | – | `nodeId`<br>`property`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String nodeId()` | – | – | – | – |
| `String property()` | – | – | – | – |
| `String value()` | – | – | – | – |

## `UiThemeTokenSheet`

```text
final class UiThemeTokenSheet
```

Design-Token- und Theme-System mit kaskadierenden Variablen und Live-Wechsel (`#1842`). Themes entstehen in `.vjava` per `theme <name> [extends <parent>]:` oder per `defineTheme`. Widgets binden Eigenschaften mit `var(--token)` bzw. `var(--token, ersatz)`; eine Eigenschaft `--token` an einem Container überschreibt den Wert für dessen Teilbaum. Kaskade: lokale Überschreibung, aktives Theme, dessen Eltern-Themes, Ersatzwert. `activate` schreibt alle gebundenen Styles sofort in die bestehenden Widgets (kein AST-Neubau), sodass bereits der nächste Frame sie zeigt. Nicht auflösbare Token lassen die Eigenschaft unverändert. Nur aus dem UI-Thread verwenden. Live themebar: `background`, `border_color`, `color` (Text, Balken), `corner_radius`, `border_thickness`, `alpha`, `padding`, `xpadding`, `ypadding`, `spacing` (VBox, HBox, GridBox), `size` (Text, Button), `width`/`xsize`, `height`/`ysize`. `var()` an anderen Eigenschaften wird nicht gebunden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiThemeTokenSheet()` | Erzeugt ein leeres Token-Sheet. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void defineTheme(String name, String parent, Map<String, String> tokens)` | Definiert oder ersetzt ein Theme. Das erste definierte Theme wird aktiv. | `name`: Name<br>`parent`: Eltern-Theme oder `null`<br>`tokens`: Token (`--name`) zu Wert | – | – |
| `void load(Map<String, String> config)` | Lädt die aus `theme`-Blöcken erzeugten Einträge `theme.<name>.<--token\|extends>`. Aktiv wird `config: theme = "..."`, sonst `default`, sonst der alphabetisch erste Name. | `config`: zusammengeführte Projekt-Konfiguration | – | – |
| `void setToken(String token, String value)` | Ändert ein Token des aktiven Themes (Live-Patch, `#1937`) und aktualisiert die Widget-Bäume. | `token`: Token (`--name`)<br>`value`: Wert | – | – |
| `boolean activate(String name)` | Wechselt das aktive Theme und aktualisiert alle angemeldeten Widget-Bäume. | `name`: Theme-Name | `false`, wenn das Theme unbekannt ist | – |
| `String getActiveTheme()` | Liefert das aktive Theme. | – | Name oder `null` | – |
| `void attach(UiNode root)` | Meldet einen Widget-Baum an (schwach referenziert) und wendet das aktive Theme an. Später hinzugefügte Kinder werden beim nächsten Wechsel bzw. `refresh()` erfasst. | `root`: Wurzel | – | – |
| `void refresh()` | Wendet das aktive Theme erneut auf alle angemeldeten Bäume an. | – | – | – |
| `String resolve(String expression)` | Löst einen Ausdruck mit `var(...)`-Verweisen gegen das aktive Theme auf. | `expression`: Ausdruck | Wert oder `null` bei unbekanntem Token oder Zyklus | – |
