# `de.swfdtf.graphics`: SteeringBehaviors.Seek bis TextureImporter.ImportedTexture

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SteeringBehaviors.Seek`

```text
static final class SteeringBehaviors.Seek implements SteeringBehaviors.Behavior
```

Läuft mit voller Geschwindigkeit auf das Ziel zu.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Seek(Supplier<Vec2f> target, float responseTime)` | Erzeugt das Verhalten. | `target`: liefert die aktuelle Zielposition<br>`responseTime`: Zeitkonstante der Geschwindigkeitsangleichung in Sekunden (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `StencilSilhouettePass`

```text
final class StencilSilhouettePass
```

Stencil-Zustände für Röntgen-Silhouetten (`#1693`); Raumfenster übernehmen `PortalStencilPass` und `PortalRenderPass`. Ablauf: Verdecker mit `markOccluder` zeichnen (schreibt die Referenz), dann die Figur im Silhouettenzustand vor ihrem normalen Draw zeichnen. Farbe entsteht nur, wo der Tiefentest fehlschlägt (`GL_GREATER`, ohne Tiefenschreiben) und die Referenz übereinstimmt. Genutzt wird nur `MASK`, damit die Portal-Zähler in den unteren Bits unberührt bleiben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MASK` | `int` | `240` | Stencil-Bits der Silhouettenmasken (obere vier). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void markOccluder(int stencilRef)` | Zustand für Verdecker: Tiefe normal, Referenz in die Silhouettenbits. | `stencilRef`: Referenz in den Bits von `MASK` | – | – |
| `static void drawSilhouette(int stencilRef)` | Zustand für die Silhouette: nur verdeckte Fragmente über passenden Verdeckern. | `stencilRef`: gesuchte Referenz | – | – |
| `static void end()` | Stellt den Normalzustand wieder her (Stencil aus, `GL_LESS`, Tiefe schreibbar). | – | – | – |

## `StereoSbsExport`

```text
final record StereoSbsExport
```

Stereoskopischer Side-by-Side-Export (`#1774`, CPU-Modell): Konvergenz über einen asymmetrischen Frustum-Versatz, sodass Punkte in der Konvergenzebene ohne Disparität erscheinen, und das Zusammensetzen zweier Augenbilder nebeneinander.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `interpupillaryDistance` | `double` | Augenabstand in Welteinheiten (`> 0`) |
| `convergenceDistance` | `double` | Abstand der Konvergenzebene in Welteinheiten (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StereoSbsExport(double interpupillaryDistance, double convergenceDistance)` | Prüft die Konvergenzparameter. | `interpupillaryDistance`<br>`convergenceDistance` | `IllegalArgumentException`: wenn ein Wert nicht endlich oder nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double eyeOffset(boolean right)` | Liefert die Augenposition relativ zur Mitte. | `right`: `true` für das rechte Auge | `+ipd/2` für rechts, `-ipd/2` für links | – |
| `double projectX(double worldX, double worldZ, double focal, boolean right)` | Projiziert einen Weltpunkt auf die Bildebene des gewählten Auges mit asymmetrischem Frustum-Versatz. | `worldX`: Weltkoordinate X<br>`worldZ`: Tiefe des Punktes (`> 0`)<br>`focal`: Brennweite in Pixeln<br>`right`: `true` für das rechte Auge | Bildkoordinate X in Pixeln | `IllegalArgumentException`: wenn `worldZ` nicht positiv ist |
| `double disparity(double worldX, double worldZ, double focal)` | Berechnet die Disparität zwischen rechtem und linkem Bild eines Punktes in Pixeln. | `worldX`: Weltkoordinate X<br>`worldZ`: Tiefe des Punktes (`> 0`)<br>`focal`: Brennweite in Pixeln | Disparität `xRechts - xLinks`; genau `0` in der Konvergenzebene | – |
| `static int[] sideBySide(int[] left, int[] right, int width, int height)` | Setzt zwei Augenbilder nebeneinander zu einem Bild mit doppelter Breite zusammen; links steht das linke Auge. | `left`: ARGB-Pixel des linken Auges, Zeile für Zeile<br>`right`: ARGB-Pixel des rechten Auges, Zeile für Zeile<br>`width`: Breite eines Augenbildes in Pixeln (`> 0`)<br>`height`: Höhe in Pixeln (`> 0`) | ARGB-Pixel des Side-by-Side-Bildes mit der Breite `2 * width` | `IllegalArgumentException`: wenn Größen nicht passen |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double interpupillaryDistance()` | – | – | – | – |
| `double convergenceDistance()` | – | – | – | – |

## `StochasticAlphaPass`

```text
final class StochasticAlphaPass
```

Stochastische Transparenz für Schattenwerfer und Laub (`#1543`): Fragmente werden gegen eine je Bild wechselnde Schwelle verworfen, sodass der Tiefentest ohne Sortierung stimmt; `TemporalAntiAliasing` mittelt das Muster zu glatten Verläufen. Im Raum liegen neun Stufen gekachelt, sodass jedes 3×3-Fenster alle enthält (das Varianz-Clipping des TAA sieht dann beide Werte), in der Zeit läuft eine Goldene-Schnitt-Folge. Die Rechnung ist ganzzahlig und damit auf CPU und GPU bitgleich. Nahe Deckung `0` und `1` (unter `1/9`) bleibt durch das Clipping eine kleine Verschiebung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uAlpha; uniform int uFrame; out vec4 fragColor; void main() { uvec2 p = uvec2(gl_FragCoord.xy); uint h = (p.x % 3u + 3u * (p.y % 3u)) * 477218588u + uint(uFrame) * 2654435769u; if (texelFetch(uAlpha, ivec2(p), 0).r <= float(h >> 8u) / 16777216.0) { discard; } fragColor = vec4(1.0); } "` | Fragment-Shader des Werfers: Deckung aus dem Rotkanal, verworfene Fragmente schreiben keine Tiefe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float threshold(int x, int y, int frame)` | Schwelle eines Pixels. | `x`: Spalte<br>`y`: Zeile<br>`frame`: Bildnummer | Schwelle in `[0, 1)` | – |
| `static boolean covers(float alpha, int x, int y, int frame)` | Deckungstest. | `alpha`: Deckung<br>`x`: Spalte<br>`y`: Zeile<br>`frame`: Bildnummer | ob das Fragment geschrieben wird | – |

## `StochasticAlphaPass.GlPass`

```text
static final class StochasticAlphaPass.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int alphaTexture, int frame, int targetFbo, int width, int height)` | Zeichnet die geditherte Deckung weiß auf den vorhandenen Zielinhalt. | `alphaTexture`: Deckung<br>`frame`: Bildnummer<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `StyledTextLayout`

```text
final class StyledTextLayout
```

Rich text word-wrapping, layout, animation-aware OpenGL renderer, and progressive `TypewriterController` for KAGAYAKI Visual Novel text. Consumes a `TextTagParser.ParsedRichText` and lays out positioned `GlyphQuad`s, `LineDecoration`s (underlines, strikethroughs, drop-shadow/outline metadata), centered Furigana `RubyLayout`s, `InlineImageLayout`s, and clickable `HyperlinkHitbox` bounds without requiring `java.awt`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StyledTextLayout(TextTagParser.ParsedRichText richText, FontManager fontManager, float maxWidth, float baseFontSize, float lineSpacing, String baseColorHex, boolean uploadGl)` | Lays out and word-wraps `richText` using `fontManager`. | `richText`: parsed rich text model<br>`fontManager`: font atlas provider and accessibility settings<br>`maxWidth`: maximum line width in pixels (`<= 0` or `Infinite` disables wrapping)<br>`baseFontSize`: base pixel font size (`> 0`)<br>`lineSpacing`: line height multiplier (`> 0`, e.g. `1.2f`)<br>`baseColorHex`: default hex color (e.g. `"#f0f6fc"`), or `null` for white<br>`uploadGl`: whether requested font atlases should be uploaded to OpenGL | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StyledTextLayout layout(TextTagParser.ParsedRichText richText, FontManager fontManager, float maxWidth, float baseFontSize, float lineSpacing, String baseColorHex, boolean uploadGl)` | Convenience factory delegating to `StyledTextLayout`. | `richText`: parsed rich text model<br>`fontManager`: font atlas provider<br>`maxWidth`: maximum line width in pixels<br>`baseFontSize`: base pixel font size<br>`lineSpacing`: line height multiplier<br>`baseColorHex`: default hex color<br>`uploadGl`: whether to upload atlases to OpenGL | computed `StyledTextLayout` | – |
| `StyledTextLayout setDropShadow(float offsetX, float offsetY, String shadowColorHex)` | Configures drop-shadow rendering offset and color (set offsets to `0` to disable). | `offsetX`: horizontal shadow offset in pixels<br>`offsetY`: vertical shadow offset in pixels<br>`shadowColorHex`: hex shadow color (e.g. `"#000000b3"`) | `this` for fluent chaining | – |
| `StyledTextLayout setReveal(StyledTextLayout.RevealEffect effect, IntToDoubleFunction progress)` | Setzt den Einblende-Effekt. | `effect`: Effekt<br>`progress`: Fortschritt 0..1 je Zeichenindex | `this` | – |
| `StyledTextLayout setOutline(float thickness, String outlineColorHex)` | Configures character outline rendering thickness and color (set `thickness <= 0` to disable). | `thickness`: outline offset radius in pixels (`>= 0`)<br>`outlineColorHex`: hex outline color (e.g. `"#0d0e15"`) | `this` for fluent chaining | – |
| `void render(RenderPipeline2D pipeline, TextureManager textureManager, float originX, float originY, double elapsedTimeSeconds)` | Renders the complete layout (all characters visible at full opacity). | `pipeline`: active 2D render pipeline<br>`textureManager`: texture manager for inline images (may be `null`)<br>`originX`: top-left canvas X coordinate<br>`originY`: top-left canvas Y coordinate<br>`elapsedTimeSeconds`: total elapsed animation clock in seconds | – | – |
| `void render(RenderPipeline2D pipeline, TextureManager textureManager, float originX, float originY, double elapsedTimeSeconds, int visibleCharLimit, float globalAlpha)` | Renders visible glyphs, drop shadows/outlines, decorations, Furigana, and inline images through `RenderPipeline2D`, applying real-time `{wave}`, `{jitter}`, and `{gradient}` effects. | `pipeline`: initialized 2D render pipeline<br>`textureManager`: texture manager for `{image=...}` inline icons (may be `null`)<br>`originX`: top-left X origin on the logical canvas<br>`originY`: top-left Y origin on the logical canvas<br>`elapsedTimeSeconds`: elapsed animation time in seconds for `{wave}` / `{jitter}`<br>`visibleCharLimit`: maximum visible character index (`< 0` reveals all characters)<br>`globalAlpha`: global opacity multiplier in `[0, 1]` | – | – |
| `void setEdgeFade(float from, float to)` | Blendet Glyphen zum Rand hin aus (`#2708`): voll bis `from`, unsichtbar ab `to`. Liegt `to` links von `from`, geht der Verlauf nach links. Gleiche Werte schalten ihn ab. | `from`: x im Layout, ab dem ausgeblendet wird<br>`to`: x im Layout, ab dem nichts mehr zu sehen ist | – | – |
| `void setLeftFade(float from, float to)` | Zweiter Verlauf am linken Rand, für Laufschrift (`#2783`). Gleiche Werte schalten ihn ab. | `from`: x im Layout, links davon ist nichts zu sehen<br>`to`: x im Layout, ab dem alles zu sehen ist | – | – |
| `float edgeFadeAlpha(float x)` | Deckkraft des Randverlaufs. | `x`: Mitte einer Glyphe im Layout | Faktor von 0 bis 1 | – |
| `StyledTextLayout setStylePreset(TextStylePreset value)` | Legt einen Textstil über die Glyphen; er ersetzt Schatten und Kontur. | `value`: Stil oder `null` | `this` | – |
| `Optional<String> hitTestHyperlink(float localX, float localY)` | Tests whether a point in layout-local coordinates hits any hyperlink hitbox. | `localX`: X coordinate relative to layout origin<br>`localY`: Y coordinate relative to layout origin | matching hyperlink target string, or empty if no link was hit | – |
| `Optional<String> hitTestHyperlink(float canvasX, float canvasY, float originX, float originY)` | Tests whether a canvas point hits any hyperlink hitbox given layout origin `(originX, originY)`. | `canvasX`: X coordinate in logical canvas space<br>`canvasY`: Y coordinate in logical canvas space<br>`originX`: layout top-left X in logical canvas space<br>`originY`: layout top-left Y in logical canvas space | matching hyperlink target string, or empty if no link was hit | – |
| `TextTagParser.ParsedRichText getRichText()` | Returns source `TextTagParser.ParsedRichText`. | – | source `TextTagParser.ParsedRichText` | – |
| `float getMaxWidth()` | Returns configured maximum wrapping width (`Float#POSITIVE_INFINITY` if unwrapped). | – | configured maximum wrapping width (`Float#POSITIVE_INFINITY` if unwrapped) | – |
| `float getBaseFontSize()` | Returns configured unscaled base font size. | – | configured unscaled base font size | – |
| `float getLineSpacing()` | Returns configured line spacing multiplier. | – | configured line spacing multiplier | – |
| `List<StyledTextLayout.GlyphQuad> getGlyphQuads()` | Returns immutable list of all positioned glyph quads. | – | immutable list of all positioned glyph quads | – |
| `List<StyledTextLayout.LineDecoration> getDecorations()` | Returns immutable list of all underline/strikethrough line decorations. | – | immutable list of all underline/strikethrough line decorations | – |
| `List<StyledTextLayout.RubyLayout> getRubyLayouts()` | Returns immutable list of all Furigana `RubyLayout`s. | – | immutable list of all Furigana `RubyLayout`s | – |
| `List<StyledTextLayout.InlineImageLayout> getInlineImages()` | Returns immutable list of all positioned `InlineImageLayout`s. | – | immutable list of all positioned `InlineImageLayout`s | – |
| `List<StyledTextLayout.HyperlinkHitbox> getHyperlinkHitboxes()` | Returns immutable list of clickable `HyperlinkHitbox` bounds. | – | immutable list of clickable `HyperlinkHitbox` bounds | – |
| `List<StyledTextLayout.TextLine> getLines()` | Returns immutable list of wrapped `TextLine` metrics. | – | immutable list of wrapped `TextLine` metrics | – |
| `int getLineCount()` | Returns number of wrapped lines. | – | number of wrapped lines | – |
| `float getTotalWidth()` | Returns widest wrapped line width in pixels. | – | widest wrapped line width in pixels | – |
| `float getTotalHeight()` | Returns total vertical layout height in pixels. | – | total vertical layout height in pixels | – |
| `float getShadowOffsetX()` | Returns configured drop shadow horizontal offset. | – | configured drop shadow horizontal offset | – |
| `float getShadowOffsetY()` | Returns configured drop shadow vertical offset. | – | configured drop shadow vertical offset | – |
| `float getOutlineThickness()` | Returns configured outline radius in pixels. | – | configured outline radius in pixels | – |

## `StyledTextLayout.DecorationKind`

```text
static final enum StyledTextLayout.DecorationKind
```

Decoration categories generated or applied by `StyledTextLayout`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDERLINE` | Underline option. |
| `STRIKETHROUGH` | Strikethrough option. |
| `DROP_SHADOW` | Drop Shadow option. |
| `OUTLINE` | Outline option. |
| `WAVY_UNDERLINE` | Wellenförmige Unterstreichung (`#2722`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StyledTextLayout.DecorationKind[] values()` | – | – | – | – |
| `static StyledTextLayout.DecorationKind valueOf(String name)` | – | `name` | – | – |

## `StyledTextLayout.GlyphQuad`

```text
static final record StyledTextLayout.GlyphQuad
```

Immutable positioned glyph quad ready for rendering or hit-testing.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `atlas` | `FontAtlas` | backing `FontAtlas` |
| `codepoint` | `int` | rendered Unicode codepoint (already uppercased when `smallCapsApplied` is true) |
| `charIndex` | `int` | 0-based character index in `TextTagParser.ParsedRichText#plainText()` |
| `lineIndex` | `int` | 0-based wrapped line index |
| `x` | `float` | quad left X in layout-local coordinates |
| `y` | `float` | quad top Y in layout-local coordinates |
| `width` | `float` | quad width in pixels |
| `height` | `float` | quad height in pixels |
| `advance` | `float` | horizontal pen advance consumed by this glyph |
| `baselineY` | `float` | baseline Y of the owning line in layout-local coordinates |
| `effectiveSizePx` | `float` | effective font size in pixels |
| `uvRect` | `Rect2f` | normalized atlas UV sub-rectangle |
| `colorRgba` | `float[]` | straight RGBA color `[r, g, b, a]` |
| `bold` | `boolean` | whether bold embolden pass is active |
| `italic` | `boolean` | whether italic slant is active |
| `smallCaps` | `boolean` | whether small-caps transformation was applied to a lowercase letter |
| `wave` | `boolean` | whether `{wave}` animation is active |
| `jitter` | `boolean` | whether `{jitter}`/`{shake}` animation is active |
| `hasGradient` | `boolean` | whether `{gradient=...}` was applied to this glyph |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphQuad(FontAtlas atlas, int codepoint, int charIndex, int lineIndex, float x, float y, float width, float height, float advance, float baselineY, float effectiveSizePx, Rect2f uvRect, float[] colorRgba, boolean bold, boolean italic, boolean smallCaps, boolean wave, boolean jitter, boolean hasGradient)` | Validates and clones the glyph tint array. | `atlas`<br>`codepoint`<br>`charIndex`<br>`lineIndex`<br>`x`<br>`y`<br>`width`<br>`height`<br>`advance`<br>`baselineY`<br>`effectiveSizePx`<br>`uvRect`<br>`colorRgba`<br>`bold`<br>`italic`<br>`smallCaps`<br>`wave`<br>`jitter`<br>`hasGradient` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] colorRgba()` | Returns a defensive copy of the straight RGBA color array. | – | cloned RGBA array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FontAtlas atlas()` | – | – | – | – |
| `int codepoint()` | – | – | – | – |
| `int charIndex()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float advance()` | – | – | – | – |
| `float baselineY()` | – | – | – | – |
| `float effectiveSizePx()` | – | – | – | – |
| `Rect2f uvRect()` | – | – | – | – |
| `boolean bold()` | – | – | – | – |
| `boolean italic()` | – | – | – | – |
| `boolean smallCaps()` | – | – | – | – |
| `boolean wave()` | – | – | – | – |
| `boolean jitter()` | – | – | – | – |
| `boolean hasGradient()` | – | – | – | – |

## `StyledTextLayout.HyperlinkHitbox`

```text
static final record StyledTextLayout.HyperlinkHitbox
```

Immutable clickable hyperlink hitbox produced from `{a=target}...{/a}`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bounds` | `Rect2f` | axis-aligned bounding rectangle in layout-local coordinates |
| `actionTarget` | `String` | action/target payload from `{a=...}` |
| `lineIndex` | `int` | 0-based wrapped line index |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HyperlinkHitbox(Rect2f bounds, String actionTarget, int lineIndex)` | Validates non-null hyperlink hitbox bounds and action target. | `bounds`<br>`actionTarget`<br>`lineIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f bounds()` | – | – | – | – |
| `String actionTarget()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |

## `StyledTextLayout.InlineImageLayout`

```text
static final record StyledTextLayout.InlineImageLayout
```

Immutable positioned inline image slot generated from `{image=...}`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `imagePath` | `String` | asset path of the inline image |
| `charIndex` | `int` | character index of the `￼` placeholder in `plainText` |
| `lineIndex` | `int` | 0-based wrapped line index |
| `x` | `float` | left X in layout-local coordinates |
| `y` | `float` | top Y in layout-local coordinates |
| `width` | `float` | allocated width in pixels |
| `height` | `float` | allocated height in pixels |
| `alpha` | `float` | effective straight opacity in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InlineImageLayout(String imagePath, int charIndex, int lineIndex, float x, float y, float width, float height, float alpha)` | – | `imagePath`<br>`charIndex`<br>`lineIndex`<br>`x`<br>`y`<br>`width`<br>`height`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String imagePath()` | – | – | – | – |
| `int charIndex()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float alpha()` | – | – | – | – |

## `StyledTextLayout.LineDecoration`

```text
static final record StyledTextLayout.LineDecoration
```

Immutable line decoration descriptor (underline, strikethrough, drop-shadow, or outline rule).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `StyledTextLayout.DecorationKind` | decoration type |
| `lineIndex` | `int` | 0-based wrapped line index |
| `x` | `float` | left X coordinate in layout-local space |
| `y` | `float` | top Y coordinate in layout-local space |
| `width` | `float` | span width in pixels |
| `thickness` | `float` | stroke thickness in pixels |
| `colorRgba` | `float[]` | straight RGBA color `[r, g, b, a]` |
| `startCharIndex` | `int` | inclusive start character index in `plainText` |
| `endCharIndex` | `int` | exclusive end character index in `plainText` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LineDecoration(StyledTextLayout.DecorationKind kind, int lineIndex, float x, float y, float width, float thickness, float[] colorRgba, int startCharIndex, int endCharIndex)` | Validates decoration kind and clones the color array. | `kind`<br>`lineIndex`<br>`x`<br>`y`<br>`width`<br>`thickness`<br>`colorRgba`<br>`startCharIndex`<br>`endCharIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] colorRgba()` | Returns a defensive copy of the decoration RGBA color array. | – | cloned RGBA array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StyledTextLayout.DecorationKind kind()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float thickness()` | – | – | – | – |
| `int startCharIndex()` | – | – | – | – |
| `int endCharIndex()` | – | – | – | – |

## `StyledTextLayout.PunctuationPauses`

```text
static final record StyledTextLayout.PunctuationPauses
```

`#2669`: Mikro-Pausen des Typewriters nach Satzzeichen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `comma` | `double` | Sekunden nach Komma und Doppelpunkt |
| `period` | `double` | Sekunden nach Satzende |
| `ellipsis` | `double` | Sekunden nach Auslassungspunkten |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `StyledTextLayout.PunctuationPauses` | – | Keine Pausen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PunctuationPauses(double comma, double period, double ellipsis)` | – | `comma`<br>`period`<br>`ellipsis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StyledTextLayout.PunctuationPauses parse(String value)` | Liest ein Sprachprofil: `true` für 90, 220 und 350 ms, sonst `"komma,punkt,auslassung"` in ms. | `value`: Konfigurationswert | Pausen, `NONE` bei allem anderen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double comma()` | – | – | – | – |
| `double period()` | – | – | – | – |
| `double ellipsis()` | – | – | – | – |

## `StyledTextLayout.RevealEffect`

```text
static final enum StyledTextLayout.RevealEffect
```

Wie neu erscheinende Zeichen einblenden (`#2781`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Sofort da. |
| `INK` | Tinte, die in die Form zieht. |
| `STAMP` | Anschlag einer Schreibmaschine. |
| `SPARKS` | Davonstiebende Funken. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StyledTextLayout.RevealEffect[] values()` | – | – | – | – |
| `static StyledTextLayout.RevealEffect valueOf(String name)` | – | `name` | – | – |

## `StyledTextLayout.RubyLayout`

```text
static final record StyledTextLayout.RubyLayout
```

Immutable Furigana/Ruby annotation positioned directly centered above its base text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rubyText` | `String` | phonetic reading text |
| `atlas` | `FontAtlas` | backing `FontAtlas` |
| `lineIndex` | `int` | 0-based wrapped line index |
| `x` | `float` | left X of the centered ruby run in layout-local coordinates |
| `baselineY` | `float` | baseline Y of the ruby run above the base text |
| `width` | `float` | measured width of the ruby run in pixels |
| `height` | `float` | line height of the ruby run in pixels |
| `baseCenterX` | `float` | exact horizontal center X of the base text span |
| `fontSize` | `float` | ruby font size in pixels |
| `startCharIndex` | `int` | inclusive start character index of the base text in `plainText` |
| `endCharIndex` | `int` | exclusive end character index of the base text in `plainText` |
| `rubyQuads` | `List<StyledTextLayout.GlyphQuad>` | immutable list of positioned `GlyphQuad`s for the ruby characters |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RubyLayout(String rubyText, FontAtlas atlas, int lineIndex, float x, float baselineY, float width, float height, float baseCenterX, float fontSize, int startCharIndex, int endCharIndex, List<StyledTextLayout.GlyphQuad> rubyQuads)` | Stores an immutable copy of the ruby glyph quads. | `rubyText`<br>`atlas`<br>`lineIndex`<br>`x`<br>`baselineY`<br>`width`<br>`height`<br>`baseCenterX`<br>`fontSize`<br>`startCharIndex`<br>`endCharIndex`<br>`rubyQuads` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String rubyText()` | – | – | – | – |
| `FontAtlas atlas()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float baselineY()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float baseCenterX()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `int startCharIndex()` | – | – | – | – |
| `int endCharIndex()` | – | – | – | – |
| `List<StyledTextLayout.GlyphQuad> rubyQuads()` | – | – | – | – |

## `StyledTextLayout.TextLine`

```text
static final record StyledTextLayout.TextLine
```

Immutable metrics for a single wrapped line in the layout.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineIndex` | `int` | 0-based line index |
| `y` | `float` | top Y of the line in layout-local coordinates |
| `baselineY` | `float` | baseline Y in layout-local coordinates |
| `width` | `float` | rendered horizontal width of the line in pixels |
| `height` | `float` | total vertical line height in pixels (including ruby headroom if present) |
| `startCharIndex` | `int` | inclusive start character index in `plainText` |
| `endCharIndex` | `int` | exclusive end character index in `plainText` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextLine(int lineIndex, float y, float baselineY, float width, float height, int startCharIndex, int endCharIndex)` | – | `lineIndex`<br>`y`<br>`baselineY`<br>`width`<br>`height`<br>`startCharIndex`<br>`endCharIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int lineIndex()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float baselineY()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `int startCharIndex()` | – | – | – | – |
| `int endCharIndex()` | – | – | – | – |

## `StyledTextLayout.TypewriterController`

```text
static final class StyledTextLayout.TypewriterController
```

Progressive typewriter reveal controller managing `{cps=...}`, `{fast}`, `{w}`, `{w=t}`, `{p}`, `{p=t}`, and `{nw}` cues.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CPS` | `float` | `40.0` | Default reveal rate in characters per second when no `{cps=...}` tag is active. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TypewriterController(TextTagParser.ParsedRichText richText)` | Creates a `TypewriterController` with the default `{@value #DEFAULT_CPS}` CPS speed. | `richText`: parsed rich text to control | – |
| `TypewriterController(TextTagParser.ParsedRichText richText, float defaultCps)` | Creates a `TypewriterController` with a caller-specified default CPS speed. | `richText`: parsed rich text to control<br>`defaultCps`: characters per second (`<= 0` reveals instantaneously unless paused by cues) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void setPauseSource(Supplier<StyledTextLayout.PunctuationPauses> source)` | Setzt das Pausenprofil für danach erzeugte Controller (`#2669`). | `source`: Profil der aktiven Sprache, `null` schaltet die Pausen ab | – | – |
| `static void setRevealUnitSource(Supplier<StyledTextLayout.TypewriterController.RevealUnit> source)` | Setzt die Einblend-Einheit für danach erzeugte Controller (`#2800`). | `source`: Einheit, `null` blendet wieder zeichenweise ein | – | – |
| `void setCharTimes(double[] times)` | Lässt den Text nach festen Zeitpunkten erscheinen statt nach Zeichen je Sekunde (`#2689`). | `times`: Sekunde je Zeichen, aufsteigend; `null` oder falsche Länge wird ignoriert | – | – |
| `void reset()` | Resets the typewriter back to the initial state (immediately revealing any unblocked `{fast}` prefix and triggering any cue at index `0`). | – | – | – |
| `void advance(double dt)` | Advances the typewriter simulation by `dt` seconds. | `dt`: elapsed delta time in seconds (`>= 0`) | – | `IllegalArgumentException`: if `dt < 0` or not finite |
| `boolean clickOrAdvance()` | Handles a player click/confirm input: • If currently paused at a wait cue (`{w}`, `{w=t}`, `{p}`, `{p=t}`), consumes the wait and immediately advances past any `{p}` newline and `{fast}` prefix. • If currently typing, immediately reveals all characters up to the next blocking wait cue (entering that wait) or to the end of the text. | – | `true` if state changed, `false` if already finished | – |
| `boolean isWaiting()` | Returns `true` if paused at a `{w}`, `{w=t}`, `{p}`, or `{p=t}` cue. | – | `true` if paused at a `{w}`, `{w=t}`, `{p}`, or `{p=t}` cue | – |
| `boolean isTimedWait()` | Returns `true` if currently paused on a timed wait cue. | – | `true` if currently paused on a timed wait cue | – |
| `double getWaitRemainingSeconds()` | Returns remaining seconds on the active timed wait, or `0.0`. | – | remaining seconds on the active timed wait, or `0.0` | – |
| `TextTagParser.TextCue getActiveWaitCue()` | Returns currently active wait cue, or `null`. | – | currently active wait cue, or `null` | – |
| `boolean isFinished()` | Returns `true` if all characters are visible and no pending wait cues remain. | – | `true` if all characters are visible and no pending wait cues remain | – |
| `int getVisibleCharCount()` | Returns number of characters currently revealed in `TextTagParser.ParsedRichText#plainText()`. | – | number of characters currently revealed in `TextTagParser.ParsedRichText#plainText()` | – |
| `int getTotalCharCount()` | Returns total character count in `TextTagParser.ParsedRichText#plainText()`. | – | total character count in `TextTagParser.ParsedRichText#plainText()` | – |
| `boolean hasNoWait()` | Returns `true` if the parsed rich text contained `{nw}`. | – | `true` if the parsed rich text contained `{nw}` | – |
| `boolean shouldAutoAdvance()` | Returns `true` if finished and `{nw}` requests immediate auto-advance. | – | `true` if finished and `{nw}` requests immediate auto-advance | – |
| `float getDefaultCps()` | Returns configured default CPS speed. | – | configured default CPS speed | – |
| `void setDefaultCps(float defaultCps)` | Updates the default CPS speed used when no local `{cps=...}` tag overrides it. | `defaultCps`: characters per second (`<= 0` means instant) | – | – |

## `StyledTextLayout.TypewriterController.RevealUnit`

```text
static final enum StyledTextLayout.TypewriterController.RevealUnit
```

Was der Schreibmaschinen-Effekt auf einmal zeigt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHARACTER` | Zeichen für Zeichen. |
| `WORD` | Ganze Wörter; verbundene Schriften wie Arabisch brechen so nicht auf. |
| `LINE` | Ganze Zeilen bis zum Umbruch im Text. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StyledTextLayout.TypewriterController.RevealUnit[] values()` | – | – | – | – |
| `static StyledTextLayout.TypewriterController.RevealUnit valueOf(String name)` | – | `name` | – | – |

## `SubpixelFontPass`

```text
final class SubpixelFontPass implements AutoCloseable
```

Subpixel-LCD-Text (RGB-Streifen) auf dem MSDF-Pfad (`#1522`). Je Pixel werden sieben Stützstellen im Drittelpixel-Abstand abgetastet und mit dem 5-Tap-Filter `[8, 77, 86, 77, 8] / 256` (FreeType-Standard) gegen Farbsäume geglättet; die kanalweise Deckung wird per Dual-Source-Blending über jeden Hintergrund gemischt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D u_msdf; uniform float u_pxRange; uniform vec4 u_textColor; uniform float u_subpixel; in vec2 v_uv; layout(location = 0, index = 0) out vec4 fragColor; layout(location = 0, index = 1) out vec4 fragMask; float dist(vec2 uv) { vec3 s = texture(u_msdf, uv).rgb; return max(min(s.r, s.g), min(max(s.r, s.g), s.b)) - 0.5; } void main() { vec2 unit = vec2(u_pxRange) / vec2(textureSize(u_msdf, 0)); vec2 dx = dFdx(v_uv); vec2 dy = dFdy(v_uv); float spr = max(0.5 * dot(unit, vec2(1.0) / fwidth(v_uv)), 1.0); float d0 = dist(v_uv); vec3 cov; if (u_subpixel > 0.5) { // Steigung des Distanzfelds je Pixel, horizontal auf Subpixelbreite verengt. vec2 grad = spr * vec2(dist(v_uv + dx * 0.5) - dist(v_uv - dx * 0.5), dist(v_uv + dy * 0.5) - dist(v_uv - dy * 0.5)); float ramp = max(length(grad * vec2(1.0 / 3.0, 1.0)), 1e-3); float c[7]; for (int i = 0; i < 7; i++) { float d = dist(v_uv + dx * (float(i - 3) / 3.0)); c[i] = clamp(spr * d / ramp + 0.5, 0.0, 1.0); } for (int ch = 0; ch < 3; ch++) { int m = ch + 2; cov[ch] = (8.0 * c[m - 2] + 77.0 * c[m - 1] + 86.0 * c[m] + 77.0 * c[m + 1] + 8.0 * c[m + 2]) / 256.0; } } else { cov = vec3(clamp(spr * d0 + 0.5, 0.0, 1.0)); } cov *= u_textColor.a; fragColor = vec4(u_textColor.rgb, 1.0); fragMask = vec4(cov, max(cov.r, max(cov.g, cov.b))); } "` | Fragment-Shader; Uniforms wie `MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubpixelFontPass(int maxGlyphs)` | Erzeugt den Pass (GL-Kontext erforderlich). | `maxGlyphs`: Glyphen je Draw-Call | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSubpixel(boolean enabled)` | Schaltet zwischen Subpixel- und Graustufen-Glättung. | `enabled`: `true` für Subpixel | – | – |
| `void draw(int texture, float pxRange, float[] color, float[] instances, int count, int viewportW, int viewportH)` | Zeichnet Glyphen in den aktuellen Framebuffer. | `texture`: MSDF-Atlas<br>`pxRange`: Distanzbereich in Texeln<br>`color`: Textfarbe RGBA<br>`instances`: Instanzdaten wie bei `MsdfTextGlRenderer`<br>`count`: Glyphenzahl<br>`viewportW`: Zielbreite<br>`viewportH`: Zielhöhe | – | – |
| `void close()` | – | – | – | – |

## `SubsurfaceBlurPass`

```text
final class SubsurfaceBlurPass implements AutoCloseable
```

Separabler Screen-Space-Subsurface-Scattering-Pass (`#1696`) für Haut und Wachs. Zwei orthogonale Gauß-Pässe mit je Farbkanal verschiedener Breite (Rot streut am weitesten). Nur Pixel mit der Streu-Material-ID werden gefiltert, und nur Nachbarn mit derselben ID gehen ein (Gewichte werden neu normiert); alle anderen Pixel werden bitgleich durchgereicht. Verlangt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubsurfaceBlurPass(int width, int height)` | Erzeugt den Pass. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int color, int material, int scatterId, int radius, int targetFbo)` | Führt beide Filterpässe aus. | `color`: Diffuslicht-Textur<br>`material`: Material-ID im Rotkanal (`ID/255`)<br>`scatterId`: Streu-Material-ID<br>`radius`: Radius in Pixeln, `>= 1`<br>`targetFbo`: Ziel | – | – |
| `void render(int color, int material, int scatterId, int radius, int targetFbo, boolean maskNeighbors)` | Wie `render(int, int, int, int, int)`, Maskierung der Nachbarn abschaltbar (nur zum Vergleich). | `color`: Diffuslicht-Textur<br>`material`: Material-ID<br>`scatterId`: Streu-Material-ID<br>`radius`: Radius<br>`targetFbo`: Ziel<br>`maskNeighbors`: `true`, um fremde Materialien auszuschließen | – | – |
| `void close()` | – | – | – | – |

## `SunShadow2D`

```text
final class SunShadow2D
```

Gerichtete 2D-Sonnen-/Mondschatten über große Scroll-Welten (`#1456`) mit Ortho-Kaskaden. Verdecker werden auf die Achse quer zur Lichtrichtung projiziert; jede Kaskade speichert je Texel die kleinste Tiefe entlang der Lichtrichtung. Die Texel liegen auf einem weltfesten Raster (`index = floor(u / texel)`), die Kamera verschiebt nur das gespeicherte Fenster um ganze Texel — daher ändert sich die Sichtbarkeit eines Weltpunkts beim Schwenk nicht (kein Kantenzittern). Kaskade `c` hat die vierfache Texelgröße der vorigen; in den äußeren 20 % wird stufenlos zur nächsten überblendet. Zitterfreiheit gilt, solange der sichtbare Bereich innerhalb der inneren 80 % der Kaskade 0 liegt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uDepth; uniform vec2 uDir; uniform vec2 uOrigin; uniform float uTexel; uniform int uFirst; out vec4 fragColor; float lit(int i, float d) { int n = textureSize(uDepth, 0).x; if (i < 0 \|\| i >= n) { return 1.0; } return d > texelFetch(uDepth, ivec2(i, 0), 0).r + 0.5 ? 0.0 : 1.0; } void main() { vec2 p = uOrigin + gl_FragCoord.xy; float x = dot(p, vec2(-uDir.y, uDir.x)) / uTexel - 0.5; float d = dot(p, uDir); float base = floor(x); int i = int(base) - uFirst; fragColor = vec4(mix(lit(i, d), lit(i + 1, d), x - base), 0.0, 0.0, 1.0); } "` | GLSL-Sichtbarkeit einer Kaskade: Tiefenkarte als `R32F`-Zeile, gleiche Texelindizes wie auf der CPU. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SunShadow2D(double dirX, double dirY, int cascades, int resolution, double baseTexel)` | Erzeugt die Kaskaden. | `dirX`: Lichtlaufrichtung x (von der Sonne weg)<br>`dirY`: Lichtlaufrichtung y<br>`cascades`: Zahl der Kaskaden (`>= 1`)<br>`resolution`: Texel je Kaskade (`>= 8`)<br>`baseTexel`: Texelgröße der Kaskade 0 in Weltpixeln (`> 0`) | `IllegalArgumentException`: bei Nullrichtung oder ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double texelSize(int cascade)` | Texelgröße einer Kaskade. | `cascade`: Index | Weltpixel je Texel | – |
| `long firstTexel(int cascade)` | Absoluter Weltindex des ersten Texels einer Kaskade (seit dem letzten `render`). | `cascade`: Index | Texelindex | – |
| `float[] depthMap(int cascade)` | Tiefenkarte einer Kaskade (Kopie), `+Infinity` = kein Verdecker. | `cascade`: Index | Tiefen | – |
| `void render(double cameraX, double cameraY, List<SunShadow2D.Occluder> occluders)` | Rastert die Verdecker in alle Kaskaden um die Kamera. | `cameraX`: Kameramitte x<br>`cameraY`: Kameramitte y<br>`occluders`: Verdecker | – | – |
| `double visibility(double x, double y)` | Sichtbarkeit eines Weltpunkts zur Sonne. | `x`: Welt x<br>`y`: Welt y | `0` (Schatten) bis `1` (Licht), an Kanten linear gefiltert | – |

## `SunShadow2D.Occluder`

```text
static final record SunShadow2D.Occluder
```

Verdeckende Strecke in Weltkoordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x1` | `double` | Anfang x |
| `y1` | `double` | Anfang y |
| `x2` | `double` | Ende x |
| `y2` | `double` | Ende y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Occluder(double x1, double y1, double x2, double y2)` | – | `x1`<br>`y1`<br>`x2`<br>`y2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x1()` | – | – | – | – |
| `double y1()` | – | – | – | – |
| `double x2()` | – | – | – | – |
| `double y2()` | – | – | – | – |

## `SurfaceGravityWalker2D`

```text
final class SurfaceGravityWalker2D
```

Wandlauf auf der Außenkante eines konvexen Polygons mit rotierender Gravitation (`#1150`). Die Figur bewegt sich über einen Bogenlängenparameter entlang des Umfangs; ihre Position liegt damit immer exakt auf einer Kante. Der lokale Gravitationsvektor zeigt in die Oberfläche hinein (Gegenrichtung der Außennormalen). An Ecken rotiert er innerhalb eines Übergangsfensters der Breite `cornerBlendLength` stetig vom Winkel der einen Kante zum Winkel der nächsten Kante, sodass die Figur einen Klotz vollständig umlaufen kann. Polygonpunkte müssen gegen den Uhrzeigersinn angegeben und konvex sein.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SurfaceGravityWalker2D(double[] polygon, double cornerBlendLength, double startArc)` | Erzeugt einen Wandläufer auf einem konvexen Polygon. | `polygon`: Eckpunkte als `x0, y0, x1, y1, ...` gegen den Uhrzeigersinn, mindestens drei Ecken<br>`cornerBlendLength`: Breite des Gravitations-Übergangs an jeder Ecke, positiv und kleiner als jede Kante<br>`startArc`: Startposition als Bogenlänge entlang des Umfangs | `IllegalArgumentException`: bei ungültigem Polygon oder ungültiger Übergangsbreite |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void move(double distance)` | Bewegt die Figur um eine Bogenlänge entlang des Umfangs; negative Werte laufen rückwärts. | `distance`: Bogenlänge | – | – |
| `double[] position(double[] out)` | Liefert die aktuelle Position auf dem Umfang. | `out`: Ziel für `x, y`; wird neu angelegt, wenn null | Feld mit `x, y` | – |
| `double[] gravity(double[] out)` | Liefert den lokalen Gravitationsvektor als Einheitsvektor, der in die Oberfläche zeigt. | `out`: Ziel für `x, y`; wird neu angelegt, wenn null | Feld mit `x, y` des Einheitsvektors | – |
| `double perimeter()` | Liefert den Umfang des Polygons. | – | Umfang | – |
| `double arc()` | Liefert die aktuelle Bogenlänge. | – | Bogenlänge in `[0, perimeter)` | – |

## `SvgIconCache`

```text
final class SvgIconCache implements AutoCloseable
```

SVG-Icons aus dem Projektverzeichnis (`#1885`): wird bei Bedarf in genau der physischen Zielgröße (`logische Größe * UI-Skalierung`) gerastert und in einen `DynamicTextureAtlas` gepackt, nie aus einer Bitmap hochskaliert. Unterstützte Teilmenge: `viewBox`, `<path d="...">` mit den Befehlen aus `SvgPathImporter` (`M L Q C A Z`), Füllregel `nonzero` in einer Farbe. Striche, Transformationen, Grundformen und Stile werden nicht ausgewertet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SvgIconCache(Path projectDir)` | Erzeugt den Cache. | `projectDir`: Projektverzeichnis, aus dem die Icons stammen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DynamicTextureAtlas.AtlasRegion region(String file, float logicalSize, float scale, int rgb)` | Liefert die Atlas-Region des Icons in Zielauflösung. UVs gelten bis zum nächsten neuen Icon (der Atlas kann wachsen), also je Bild neu abfragen. | `file`: SVG-Datei relativ zum Projektverzeichnis<br>`logicalSize`: Kantenlänge in logischen Einheiten<br>`scale`: physische Pixel je logischer Einheit (UI-Zoom bzw. HiDPI-Dichte)<br>`rgb`: Farbe `0xRRGGBB` | Region mit `round(logicalSize * scale)` Pixeln Kantenlänge | `IllegalArgumentException`: bei Pfaden außerhalb des Projekts oder nicht unterstütztem SVG<br>`UncheckedIOException`: wenn die Datei nicht lesbar ist |
| `int textureId()` | Lädt neue Regionen hoch und liefert die Atlas-Textur (GL-Kontext erforderlich). | – | GL-Texturhandle | – |
| `void close()` | – | – | – | – |
| `static byte[] rasterize(String svg, int pixels, int rgb)` | Rastert ein SVG-Dokument quadratisch; die `viewBox` wird seitentreu zentriert. Kantenglättung: je Zeile `{@value #SUB_ROWS}` Abtastlinien mit exakter waagerechter Überdeckung. | `svg`: SVG-Dokument<br>`pixels`: Kantenlänge<br>`rgb`: Farbe `0xRRGGBB` | RGBA mit geradem Alpha, zeilenweise von oben | `IllegalArgumentException`: ohne `viewBox` oder Pfad bzw. bei unbekannten Pfadbefehlen |

## `SvgPathImporter`

```text
final class SvgPathImporter
```

Importer für SVG-Pfaddaten mit den Befehlen `M, L, Q, C, A, Z` (absolut und relativ) nach `SplinePath2D` (`#1178`). Elliptische Bögen werden nach der SVG-Spezifikation (Endpunkt- in Mittelpunktsparametrisierung) berechnet und in kubische Segmente von höchstens 90 Grad zerlegt. Flags der Bogenbefehle dürfen ohne Trennzeichen geschrieben werden. Andere Befehle wie `H, V, S, T` werden abgelehnt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SplinePath2D parse(String d)` | Parst SVG-Pfaddaten in einen Spline-Pfad. | `d`: SVG-Attribut `d` | geparster Pfad | `IllegalArgumentException`: bei unbekannten Befehlen oder fehlerhaften Argumenten |

## `SwapchainDriver`

```text
interface SwapchainDriver
```

Service-Provider-Schnittstelle zu `VK_KHR_swapchain` und `VK_KHR_surface` (`#4632`). Ein natives Backend bildet die Aufrufe auf `vkGetPhysicalDeviceSurface*KHR`, `vkCreateSwapchainKHR`, `vkAcquireNextImageKHR`, `vkQueuePresentKHR` und `vkDestroySwapchainKHR` ab. Mitgeliefert wird die headless Referenz `SimulatedSwapchainDriver`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<SwapchainDriver.SurfaceFormat> surfaceFormats()` | Unterstützte Surface-Formate. | – | Formate | – |
| `Set<SwapchainDriver.PresentMode> presentModes()` | Unterstützte Present-Modi. | – | Modi | – |
| `SwapchainDriver.SurfaceCapabilities capabilities()` | Aktuelle Surface-Fähigkeiten. | – | Fähigkeiten | – |
| `long createSwapchain(SwapchainDriver.SwapchainCreateInfo info)` | Erzeugt eine Swapchain. | `info`: Parameter | Swapchain-Handle | `VulkanDriver.VulkanException`: bei ungültigem Umfang (z. B. `0×0`) |
| `SwapchainDriver.Acquired acquire(long swapchain, long timeoutNanos)` | Holt das nächste Image (`vkAcquireNextImageKHR`). | `swapchain`: Swapchain<br>`timeoutNanos`: Frist in Nanosekunden (`Long#MAX_VALUE` = unendlich, kann hängen) | Ergebnis | – |
| `SwapchainDriver.Result present(long swapchain, int imageIndex)` | Zeigt ein Image an (`vkQueuePresentKHR`). | `swapchain`: Swapchain<br>`imageIndex`: Image | Ergebnis | – |
| `void destroySwapchain(long swapchain)` | Zerstört eine Swapchain samt ihrer Images. | `swapchain`: Swapchain | – | – |
| `void deviceWaitIdle()` | Wartet, bis das Gerät untätig ist (`vkDeviceWaitIdle`). | – | – | – |

## `SwapchainDriver.Acquired`

```text
static final record SwapchainDriver.Acquired
```

Ergebnis von `acquire`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `result` | `SwapchainDriver.Result` | Ergebnis |
| `imageIndex` | `int` | Index des Images (nur bei `SUCCESS`/`SUBOPTIMAL`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Acquired(SwapchainDriver.Result result, int imageIndex)` | – | `result`<br>`imageIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SwapchainDriver.Result result()` | – | – | – | – |
| `int imageIndex()` | – | – | – | – |

## `SwapchainDriver.ColorSpace`

```text
static final enum SwapchainDriver.ColorSpace
```

`VkColorSpaceKHR` (Auswahl).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SRGB_NONLINEAR` | sRGB, nichtlinear (SDR). |
| `HDR10_ST2084` | HDR10 (BT.2020, ST.2084/PQ). |
| `EXTENDED_SRGB_LINEAR` | Erweiterter linearer sRGB-Raum (scRGB, HDR). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SwapchainDriver.ColorSpace[] values()` | – | – | – | – |
| `static SwapchainDriver.ColorSpace valueOf(String name)` | – | `name` | – | – |

## `SwapchainDriver.PresentMode`

```text
static final enum SwapchainDriver.PresentMode
```

`VkPresentModeKHR`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FIFO` | Vertikale Synchronisation, immer verfügbar. |
| `MAILBOX` | Dreifachpufferung ohne Tearing. |
| `IMMEDIATE` | Sofortige Ausgabe, Tearing möglich. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SwapchainDriver.PresentMode[] values()` | – | – | – | – |
| `static SwapchainDriver.PresentMode valueOf(String name)` | – | `name` | – | – |

## `SwapchainDriver.Result`

```text
static final enum SwapchainDriver.Result
```

`VkResult`-Teilmenge der Swapchain-Aufrufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | `VK_SUCCESS`. |
| `SUBOPTIMAL` | `VK_SUBOPTIMAL_KHR`: nutzbar, aber nicht mehr optimal. |
| `OUT_OF_DATE` | `VK_ERROR_OUT_OF_DATE_KHR`: neu erzeugen. |
| `TIMEOUT` | `VK_TIMEOUT`: innerhalb der Frist wurde kein Image frei (z. B. minimiertes Fenster). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SwapchainDriver.Result[] values()` | – | – | – | – |
| `static SwapchainDriver.Result valueOf(String name)` | – | `name` | – | – |

## `SwapchainDriver.SurfaceCapabilities`

```text
static final record SwapchainDriver.SurfaceCapabilities
```

Surface-Fähigkeiten (`VkSurfaceCapabilitiesKHR`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `currentWidth` | `int` | aktuelle Breite der Surface (0 bei minimiertem Fenster) |
| `currentHeight` | `int` | aktuelle Höhe der Surface (0 bei minimiertem Fenster) |
| `minImageCount` | `int` | kleinste Image-Anzahl |
| `maxImageCount` | `int` | größte Image-Anzahl |
| `maxExtent` | `int` | größte Kantenlänge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SurfaceCapabilities(int currentWidth, int currentHeight, int minImageCount, int maxImageCount, int maxExtent)` | – | `currentWidth`<br>`currentHeight`<br>`minImageCount`<br>`maxImageCount`<br>`maxExtent` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int currentWidth()` | – | – | – | – |
| `int currentHeight()` | – | – | – | – |
| `int minImageCount()` | – | – | – | – |
| `int maxImageCount()` | – | – | – | – |
| `int maxExtent()` | – | – | – | – |

## `SwapchainDriver.SurfaceFormat`

```text
static final record SwapchainDriver.SurfaceFormat
```

Surface-Format (`VkSurfaceFormatKHR`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `format` | `String` | Formatname (z. B. `B8G8R8A8_UNORM`) |
| `colorSpace` | `SwapchainDriver.ColorSpace` | Farbraum |
| `bytesPerPixel` | `int` | Speicherbedarf je Pixel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SurfaceFormat(String format, SwapchainDriver.ColorSpace colorSpace, int bytesPerPixel)` | – | `format`<br>`colorSpace`<br>`bytesPerPixel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isHdr()` | Gibt an, ob das Format ein HDR-Farbraum ist. | – | `true` bei HDR10 oder scRGB | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String format()` | – | – | – | – |
| `SwapchainDriver.ColorSpace colorSpace()` | – | – | – | – |
| `int bytesPerPixel()` | – | – | – | – |

## `SwapchainDriver.SwapchainCreateInfo`

```text
static final record SwapchainDriver.SwapchainCreateInfo
```

Parameter von `createSwapchain` (`VkSwapchainCreateInfoKHR`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `imageCount` | `int` | Image-Anzahl |
| `format` | `SwapchainDriver.SurfaceFormat` | Surface-Format |
| `presentMode` | `SwapchainDriver.PresentMode` | Present-Modus |
| `oldSwapchain` | `long` | Vorgänger oder `0` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SwapchainCreateInfo(int width, int height, int imageCount, SwapchainDriver.SurfaceFormat format, SwapchainDriver.PresentMode presentMode, long oldSwapchain)` | – | `width`<br>`height`<br>`imageCount`<br>`format`<br>`presentMode`<br>`oldSwapchain` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int imageCount()` | – | – | – | – |
| `SwapchainDriver.SurfaceFormat format()` | – | – | – | – |
| `SwapchainDriver.PresentMode presentMode()` | – | – | – | – |
| `long oldSwapchain()` | – | – | – | – |

## `SynchronizationValidator`

```text
final class SynchronizationValidator
```

Headless Nachbildung der Synchronization-Validation der Khronos-Validation-Layer (`#4624`). Jede überwachte Ressource trägt eine Inhaltsversion (wer sie zuletzt geschrieben hat) und die Zahl laufender GPU-Zugriffe. Erkannt werden: • `HazardType#READ_AFTER_WRITE`: ein GPU-Zugriff beginnt, bevor der erwartete Schreibvorgang (CPU-Update oder Upload auf einer anderen Queue) sichtbar ist, oder der Inhalt wurde schon überschrieben, • `HazardType#WRITE_AFTER_READ`: die CPU schreibt, während ein GPU-Zugriff läuft, bzw. der Inhalt ändert sich während des Zugriffs. Thread-sicher; wird von CPU-Thread und Queue-Threads gleichzeitig aufgerufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SynchronizationValidator()` | Erzeugt einen leeren Validator. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void hostWrite(String resource, long version)` | CPU schreibt eine Ressource (z. B. persistent gemappter Uniform-Ring). | `resource`: Ressource<br>`version`: neue Inhaltsversion | – | – |
| `void deviceWrite(String resource, long version)` | Eine Queue schreibt eine Ressource (z. B. Upload per Transfer-Queue); sichtbar ab diesem Aufruf. | `resource`: Ressource<br>`version`: neue Inhaltsversion | – | – |
| `void deviceReadBegin(String resource, long expectedVersion)` | Beginn eines GPU-Lesezugriffs, der Inhaltsversion `expectedVersion` voraussetzt. | `resource`: Ressource<br>`expectedVersion`: erwartete Version | – | – |
| `void deviceReadEnd(String resource, long expectedVersion)` | Ende eines GPU-Lesezugriffs. | `resource`: Ressource<br>`expectedVersion`: erwartete Version | – | – |
| `void forget(String resource)` | Entfernt eine nicht mehr benötigte Ressource. | `resource`: Ressource | – | – |
| `List<SynchronizationValidator.Hazard> hazards()` | Bisher gefundene Hazards. | – | Hazards | – |
| `long checks()` | Anzahl durchgeführter Prüfungen. | – | Anzahl | – |

## `SynchronizationValidator.Hazard`

```text
static final record SynchronizationValidator.Hazard
```

Gemeldeter Hazard.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `SynchronizationValidator.HazardType` | Art |
| `resource` | `String` | Ressource |
| `detail` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hazard(SynchronizationValidator.HazardType type, String resource, String detail)` | – | `type`<br>`resource`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SynchronizationValidator.HazardType type()` | – | – | – | – |
| `String resource()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `SynchronizationValidator.HazardType`

```text
static final enum SynchronizationValidator.HazardType
```

Art eines Hazards.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READ_AFTER_WRITE` | Lesen vor Sichtbarkeit des Schreibens. |
| `WRITE_AFTER_READ` | Schreiben während eines laufenden Lesezugriffs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SynchronizationValidator.HazardType[] values()` | – | – | – | – |
| `static SynchronizationValidator.HazardType valueOf(String name)` | – | `name` | – | – |

## `SyncMarkerTrack`

```text
final class SyncMarkerTrack
```

Sync-Marker (z. B. Fußkontakte) eines zyklischen Clips (`#4829`). Die Markerphase ist `Markerindex + Anteil bis zum nächsten Marker` im Bereich `[0, markerCount)`; zwischen Markern wird linear in der Clipzeit abgebildet. Eine `Group` führt mehrere Spuren mit gleicher Markerfolge über eine gemeinsame Phase: der Clip mit dem größten Gewicht gibt das Tempo vor, alle anderen werden markerweise nachgeführt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyncMarkerTrack(float duration, List<SyncMarkerTrack.Marker> markers)` | Erzeugt eine Spur. | `duration`: Zyklusdauer in Sekunden<br>`markers`: Marker, streng aufsteigend in `[0, duration)` | `IllegalArgumentException`: bei ungültigen Zeiten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float duration()` | Zyklusdauer. | – | Sekunden | – |
| `int markerCount()` | Anzahl der Marker. | – | Marker | – |
| `double phaseAt(double time)` | Rechnet eine Clipzeit in die Markerphase um. | `time`: Zeit in Sekunden (wird zyklisch gewickelt) | Phase in `[0, markerCount)` | – |
| `double timeAt(double phase)` | Rechnet eine Markerphase in die Clipzeit um. | `phase`: Phase (wird zyklisch gewickelt) | Zeit in `[0, duration)` | – |

## `SyncMarkerTrack.Group`

```text
static final class SyncMarkerTrack.Group
```

Sync-Gruppe mit gemeinsamer Phase (bezogen auf die Markerfolge der ersten Spur). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Group(List<SyncMarkerTrack> tracks)` | Erzeugt eine Gruppe. | `tracks`: Spuren mit gleicher zyklischer Namensfolge der Marker | `IllegalArgumentException`: bei leerer Liste oder abweichender Markerfolge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void advance(double dt, float[] weights)` | Schreitet die gemeinsame Phase im Tempo des Führungsclips fort. | `dt`: Zeitschritt in Sekunden (≥ 0)<br>`weights`: Blend-Gewicht je Spur | – | – |
| `double phase()` | Gemeinsame Markerphase. | – | Phase in `[0, markerCount)` | – |
| `int leader()` | Aktueller Führungsclip. | – | Spurindex | – |
| `double time(int track)` | Phasengleiche Clipzeit einer Spur. | `track`: Spurindex | Zeit in Sekunden | – |

## `SyncMarkerTrack.Marker`

```text
static final record SyncMarkerTrack.Marker
```

Ein Marker.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name (z. B. `"L"` / `"R"`) |
| `time` | `float` | Zeit in Sekunden innerhalb `[0, duration)` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Marker(String name, float time)` | – | `name`<br>`time` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `float time()` | – | – | – | – |

## `Taa2DPass`

```text
final class Taa2DPass
```

2D-Temporal-Anti-Aliasing (`#1513`): Halton-Jitter für 2D-Projektionen und Historie über `TemporalAntiAliasing` (Reprojektion, YCoCg-Variance-Clipping). Bewegungsvektoren liefert `VelocityBuffer2D` aus ungejitterten Transformationen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLES` | `int` | `16` | Länge der Halton-Sequenz. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Taa2DPass(int width, int height, TemporalAntiAliasing.Params params)` | Erzeugt den Pass. | `width`: Breite<br>`height`: Höhe<br>`params`: Resolve-Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] jitter()` | Jitter des aktuellen Bildes in Pixeln. | – | `{dx, dy}` | – |
| `float[] jitteredOrtho(float[] ortho)` | Liefert eine Kopie der orthografischen Projektion, die um den aktuellen Jitter verschoben ist (Verschiebungsterme, anders als bei der Perspektivprojektion). | `ortho`: column-major 4×4 | gejitterte Kopie | – |
| `float[] resolve(float[] current, float[] velocity)` | CPU-Resolve: verrechnet das gejittert gerenderte Bild mit der Historie und schaltet den Jitter weiter. | `current`: RGB-Bild<br>`velocity`: Bewegungsvektoren in Pixeln | aufgelöstes Bild | – |
| `void reset()` | Verwirft die Historie (z. B. nach einem Szenenschnitt). | – | – | – |

## `Taa2DPass.GlPass`

```text
static final class Taa2DPass.GlPass implements AutoCloseable
```

GPU-Variante mit Ping-Pong-Historie (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height)` | Legt die Historienpuffer an. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] jitter()` | Jitter des als Nächstes zu rendernden Bildes. | – | `{dx, dy}` in Pixeln | – |
| `float[] jitteredOrtho(float[] ortho)` | Gejitterte Orthoprojektion des nächsten Bildes. | `ortho`: column-major 4×4 | Kopie mit Jitter | – |
| `void reset()` | Verwirft die Historie (z. B. nach einem Szenenschnitt). | – | – | – |
| `int resolve(int currentTex, int velocityTex, TemporalAntiAliasing.Params params)` | Löst ein Bild auf; das erste Bild wird unverändert übernommen. | `currentTex`: gejittert gerendertes Bild<br>`velocityTex`: Bewegungsvektoren<br>`params`: Parameter | Textur mit dem Ergebnis (bis zum nächsten Aufruf gültig) | – |
| `int resultFramebuffer()` | Liefert das FBO des zuletzt geschriebenen Ergebnisses. | – | FBO-ID | – |
| `void close()` | – | – | – | – |

## `TacticalInfluenceMap2D`

```text
final class TacticalInfluenceMap2D
```

Taktische Einflusskarte mit Sichtlinien-Deckungssuche (`#1142`): Gefahrenradien und Lichtkegel ergeben Kosten je Kachel, Wandnachbarschaft in Richtung der Bedrohung zählt als Deckung. Die Sichtlinie nutzt `ThetaStarPathfinder2D#lineOfSight`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TacticalInfluenceMap2D(GridPathfinder2D.GridMap grid)` | Erzeugt eine leere Karte. | `grid`: Gitter; blockierte Kacheln sind Wände | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addThreat(TacticalInfluenceMap2D.Threat threat)` | Fügt eine Bedrohung hinzu. | `threat`: Bedrohung | – | – |
| `boolean isVisible(GridPathfinder2D.GridCell cell)` | Sieht irgendein Gegner die Kachel? | `cell`: Kachel | `true`, wenn sie in einem Sichtkegel mit freier Sichtlinie liegt | – |
| `double cost(GridPathfinder2D.GridCell cell)` | Gewichtete Kosten einer Kachel: Gefahrenradius (linear abfallend), Sichtbarkeit (+1) und Deckungsbonus (−0,25 je Wand, deren Normale von der Bedrohung weg zur Kachel zeigt). | `cell`: Kachel | Kosten, kleiner ist besser | – |
| `Optional<GridPathfinder2D.GridCell> findCover(GridPathfinder2D.GridCell from)` | Sucht die nach Laufweg (4er-Schritte) nächste Kachel außerhalb aller Sichtfelder. Bei gleichem Laufweg entscheiden die Kosten, danach Zeile und Spalte. | `from`: Standort des Flüchtenden | Deckungskachel oder leer | – |

## `TacticalInfluenceMap2D.Threat`

```text
static final record TacticalInfluenceMap2D.Threat
```

Gegner mit Sichtkegel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cell` | `GridPathfinder2D.GridCell` | Kachel |
| `facing` | `double` | Blickrichtung in rad (0 = `+x`, positiv Richtung `+y`) |
| `halfAngle` | `double` | halber Öffnungswinkel in rad |
| `viewRange` | `double` | Sichtweite in Kacheln |
| `dangerRadius` | `double` | Gefahrenradius in Kacheln (unabhängig von der Blickrichtung) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Threat(GridPathfinder2D.GridCell cell, double facing, double halfAngle, double viewRange, double dangerRadius)` | – | `cell`<br>`facing`<br>`halfAngle`<br>`viewRange`<br>`dangerRadius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GridPathfinder2D.GridCell cell()` | – | – | – | – |
| `double facing()` | – | – | – | – |
| `double halfAngle()` | – | – | – | – |
| `double viewRange()` | – | – | – | – |
| `double dangerRadius()` | – | – | – | – |

## `TargetGroupFraming`

```text
final class TargetGroupFraming
```

TargetGroup-Multi-Actor-Kamera-Framing mit dynamischem FOV/Dolly (`#1640`). Aus den gewichteten Akteuren (`Member`) wird kontinuierlich die gewichtete Bounding-Sphere (`boundingSphere`) gebildet; ihr Mittelpunkt ist der Blickpunkt der Kamera (feste Orientierung, die Kamera sitzt `Abstand` hinter dem Mittelpunkt). Die sichtbarkeitsgarantierende Größe wird nicht aus der Kugel geschätzt, sondern exakt je Akteur gelöst: Jeder Akteur samt Radius muss innerhalb des Safe-Frames liegen (`Settings#safeFrame()`, z. B. `0,85`), also `(|x|+r) / (Tiefe·tan(fov/2)·aspect) ≤ safe` und entsprechend vertikal. • `Mode#DOLLY`: Abstand in `[minDistance, maxDistance]` bei festem Basis-FOV; reicht der größte Abstand nicht, wird zusätzlich das FOV bis `maxFov` geweitet. • `Mode#FOV`: fester Abstand `minDistance`, das FOV wird in `[minFov, maxFov]` gelöst. Vergrößerungen (mehr Abstand, weiteres FOV) werden sofort übernommen, Verkleinerungen mit der Dämpfungszeit `Settings#shrinkDamping()` gedämpft, aber nie unter den geforderten Wert; damit bleiben alle Akteure in jedem Tick im Safe-Frame, solange die Grenzen (`saturated()`) nicht erreicht sind.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetGroupFraming(TargetGroupFraming.Settings settings, double aperture)` | Erzeugt das Framing. | `settings`: Parameter<br>`aperture`: Blendenzahl, die in den Kamerazuständen steht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetGroupFraming.Sphere boundingSphere(List<TargetGroupFraming.Member> members)` | Berechnet die gewichtete Bounding-Sphere. | `members`: Akteure (nicht leer) | Mittelpunkt = gewichteter Schwerpunkt (bei Gesamtgewicht `0` das ungewichtete Mittel), Radius umschließt alle Akteure samt Radius | `IllegalArgumentException`: bei leerer Gruppe |
| `double distance()` | Liefert den aktuellen Abstand Kamera–Blickpunkt. | – | Abstand in Metern | – |
| `double fovDegrees()` | Liefert das aktuelle FOV. | – | vertikales FOV in Grad | – |
| `boolean saturated()` | Gibt an, ob die Grenzen für Abstand und FOV erreicht sind und die Gruppe nicht mehr vollständig in den Safe-Frame passt. | – | `true` bei Sättigung | – |
| `VirtualCamera.State update(List<TargetGroupFraming.Member> members, double dt)` | Führt die Kamera für den aktuellen Zustand der Gruppe nach. | `members`: Akteure (nicht leer)<br>`dt`: Zeitschritt in Sekunden | Kamerazustand mit Position, Orientierung, FOV und Fokusabstand | – |

## `TargetGroupFraming.Member`

```text
static final record TargetGroupFraming.Member
```

Akteur der Gruppe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Weltposition |
| `weight` | `double` | Gewicht für den Blickpunkt (`≥ 0`; die Sichtbarkeit gilt unabhängig vom Gewicht) |
| `radius` | `double` | Radius des Akteurs in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Member(Vec3 position, double weight, double radius)` | Prüft die Parameter. | `position`<br>`weight`<br>`radius` | `IllegalArgumentException`: bei negativem Gewicht oder Radius |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `double weight()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `TargetGroupFraming.Mode`

```text
static final enum TargetGroupFraming.Mode
```

Art der Sichtbarkeitsregelung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DOLLY` | Abstand regeln (bei Bedarf zusätzlich FOV weiten). |
| `FOV` | FOV regeln, Abstand fest. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetGroupFraming.Mode[] values()` | – | – | – | – |
| `static TargetGroupFraming.Mode valueOf(String name)` | – | `name` | – | – |

## `TargetGroupFraming.Settings`

```text
static final record TargetGroupFraming.Settings
```

Parameter des Framings.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `TargetGroupFraming.Mode` | Regelung |
| `rotation` | `Quat` | feste Kameraorientierung (blickt entlang lokal `−z`) |
| `aspect` | `double` | Seitenverhältnis |
| `safeFrame` | `double` | Anteil des Bildes `0..1`, in dem alle Akteure bleiben (z. B. `0,85`) |
| `minDistance` | `double` | kleinster Abstand (im `Mode#FOV`-Modus der feste Abstand) |
| `maxDistance` | `double` | größter Abstand |
| `baseFov` | `double` | Basis-FOV in Grad im `Mode#DOLLY`-Modus |
| `minFov` | `double` | kleinstes FOV in Grad |
| `maxFov` | `double` | größtes FOV in Grad |
| `shrinkDamping` | `double` | Dämpfungszeit in Sekunden beim Verkleinern (`0` = sofort) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(TargetGroupFraming.Mode mode, Quat rotation, double aspect, double safeFrame, double minDistance, double maxDistance, double baseFov, double minFov, double maxFov, double shrinkDamping)` | Prüft die Parameter. | `mode`<br>`rotation`<br>`aspect`<br>`safeFrame`<br>`minDistance`<br>`maxDistance`<br>`baseFov`<br>`minFov`<br>`maxFov`<br>`shrinkDamping` | `IllegalArgumentException`: bei unplausiblen Grenzen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TargetGroupFraming.Mode mode()` | – | – | – | – |
| `Quat rotation()` | – | – | – | – |
| `double aspect()` | – | – | – | – |
| `double safeFrame()` | – | – | – | – |
| `double minDistance()` | – | – | – | – |
| `double maxDistance()` | – | – | – | – |
| `double baseFov()` | – | – | – | – |
| `double minFov()` | – | – | – | – |
| `double maxFov()` | – | – | – | – |
| `double shrinkDamping()` | – | – | – | – |

## `TargetGroupFraming.Sphere`

```text
static final record TargetGroupFraming.Sphere
```

Bounding-Sphere der Gruppe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `center` | `Vec3` | Mittelpunkt (gewichteter Schwerpunkt) |
| `radius` | `double` | Radius, der alle Akteure samt Radius umschließt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sphere(Vec3 center, double radius)` | – | `center`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 center()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `TargetLockOrbit`

```text
final class TargetLockOrbit
```

Target-Lock-On mit tangentialer Strafe-Umkreisung (Ziel `#1191`). Die Position liegt exakt auf dem Kreis um das Ziel: sie wird aus dem Winkel bestimmt und nicht durch Euler-Schritte entlang der Tangente. Dadurch wächst der Abstand auch über viele Umläufe nicht. Die Blickrichtung zeigt immer auf das Ziel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetLockOrbit(double radius, double angularSpeed, double startAngle, double targetX, double targetY)` | Erzeugt eine Umkreisung und setzt die Startposition auf das Ziel. | `radius`: Abstand zum Ziel, muss größer als 0 sein<br>`angularSpeed`: Winkelgeschwindigkeit in rad/s; positiv gegen den Uhrzeigersinn<br>`startAngle`: Startwinkel in rad<br>`targetX`: Zielposition x<br>`targetY`: Zielposition y | `IllegalArgumentException`: wenn `radius` nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double dt, double targetX, double targetY)` | Schreitet die Umkreisung um `dt` Sekunden fort und richtet sie auf das aktuelle Ziel aus. | `dt`: Zeitschritt in Sekunden<br>`targetX`: aktuelle Zielposition x (kann sich bewegen)<br>`targetY`: aktuelle Zielposition y | – | – |
| `double x()` | Liefert die x-Position des Agenten. | – | x-Koordinate | – |
| `double y()` | Liefert die y-Position des Agenten. | – | y-Koordinate | – |
| `double heading()` | Liefert die Blickrichtung zum Ziel. | – | Winkel in rad von der x-Achse aus | – |
| `double distanceTo(double targetX, double targetY)` | Liefert den Abstand zu einem Zielpunkt. | `targetX`: Zielposition x<br>`targetY`: Zielposition y | euklidischer Abstand | – |

## `TemporalAntiAliasing`

```text
final class TemporalAntiAliasing
```

Temporal Anti-Aliasing (`#1637`) mit Velocity-Buffer und YCoCg-Variance-Clipping. Jedes Bild wird mit einem Halton-(2,3)-Subpixel-Jitter gerendert (`jitter`). Der Resolve-Schritt (`resolve`) reprojiziert das Vorbild über per-Pixel-Bewegungsvektoren (Catmull-Rom-Abtastung, damit wiederholtes Resampling nicht verwäscht), bildet aus der 3×3-Nachbarschaft des aktuellen Bildes im YCoCg-Raum Mittelwert und Standardabweichung und klemmt die Historie in die Varianz-Box (`μ ± γ·σ`), indem sie entlang der Linie zum Boxzentrum zurückgezogen wird (kein harter Kanal-Clamp, Farbton bleibt erhalten). Das mischt das Ergebnis mit einem geschwindigkeitsabhängigen Rückkopplungsfaktor. Dadurch bleiben Kanten stabil, während Nachzieh-Geister (Historie, die zum aktuellen Bild nicht mehr passt) verworfen werden. Bilder sind `float[w·h·3]` (RGB, Zeile `y = 0` zuerst), Bewegungsvektoren `float[w·h·2]` in Pixeln als `aktuelle − vorherige Position`. `FRAGMENT_SHADER_GLSL` und `GlPass` berechnen dasselbe auf der GPU.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uCurrent; uniform sampler2D uHistory; uniform sampler2D uVelocity; uniform float uFeedbackMin; uniform float uFeedbackMax; uniform float uGamma; uniform float uVelocityRange; uniform int uClipping; in vec2 vUv; out vec4 fragColor; vec3 toYCoCg(vec3 c) { return vec3(0.25 * c.r + 0.5 * c.g + 0.25 * c.b, 0.5 * c.r - 0.5 * c.b, -0.25 * c.r + 0.5 * c.g - 0.25 * c.b); } vec3 fromYCoCg(vec3 c) { return vec3(c.x + c.y - c.z, c.x + c.z, c.x - c.y - c.z); } vec4 weights(float t) { float t2 = t * t; float t3 = t2 * t; return vec4(-0.5 * t3 + t2 - 0.5 * t, 1.5 * t3 - 2.5 * t2 + 1.0, -1.5 * t3 + 2.0 * t2 + 0.5 * t, 0.5 * t3 - 0.5 * t2); } vec3 fetchClamped(sampler2D s, ivec2 p, ivec2 size) { return texelFetch(s, clamp(p, ivec2(0), size - 1), 0).rgb; } vec3 sampleCubic(sampler2D s, vec2 pixelPos, ivec2 size) { vec2 f = pixelPos - 0.5; ivec2 i0 = ivec2(floor(f)); vec2 t = f - vec2(i0); vec4 wx = weights(t.x); vec4 wy = weights(t.y); vec3 sum = vec3(0.0); for (int j = 0; j < 4; ++j) { vec3 row = vec3(0.0); for (int i = 0; i < 4; ++i) { row += wx[i] * fetchClamped(s, i0 + ivec2(i - 1, j - 1), size); } sum += wy[j] * row; } return max(sum, vec3(0.0)); } void main() { ivec2 size = textureSize(uCurrent, 0); ivec2 p = ivec2(gl_FragCoord.xy); vec3 cur = texelFetch(uCurrent, p, 0).rgb; vec2 vel = texelFetch(uVelocity, p, 0).rg; vec3 hist = sampleCubic(uHistory, vec2(p) + 0.5 - vel, size); vec3 c = toYCoCg(cur); vec3 h = toYCoCg(hist); if (uClipping != 0) { vec3 m1 = vec3(0.0); vec3 m2 = vec3(0.0); for (int dy = -1; dy <= 1; ++dy) { for (int dx = -1; dx <= 1; ++dx) { vec3 n = toYCoCg(fetchClamped(uCurrent, p + ivec2(dx, dy), size)); m1 += n; m2 += n * n; } } m1 /= 9.0; vec3 sigma = sqrt(max(m2 / 9.0 - m1 * m1, vec3(0.0))); vec3 e = max(uGamma * sigma, vec3(1e-4)); vec3 d = h - m1; float scale = max(max(abs(d.x) / e.x, abs(d.y) / e.y), abs(d.z) / e.z); if (scale > 1.0) { h = m1 + d / scale; } } float k = clamp(length(vel) / uVelocityRange, 0.0, 1.0); float feedback = mix(uFeedbackMax, uFeedbackMin, k); fragColor = vec4(max(fromYCoCg(mix(c, h, feedback)), vec3(0.0)), 1.0); } "` | GLSL-330-Fragment-Shader des Resolve-Schritts (Vollbild-Dreieck mit Varying `vUv`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double halton(int index, int base)` | Liefert den Wert der Halton-Folge (radikale Inverse) zu einem Index. | `index`: Index (`>= 1` für Werte ungleich 0)<br>`base`: Basis (`>= 2`) | Wert in `[0, 1)` | – |
| `static double[] jitter(int frame, int sampleCount)` | Berechnet den Subpixel-Jitter eines Bildes aus der Halton-(2,3)-Folge. | `frame`: Bildzähler<br>`sampleCount`: Länge der Jitter-Sequenz (z. B. 8 oder 16) | `{dx, dy}` in Pixeln, jeweils in `(-0.5, 0.5)` | – |
| `static void applyJitter(float[] projection, double jitterX, double jitterY, int width, int height)` | Verschiebt eine spaltenweise gespeicherte Perspektivmatrix um den Jitter (NDC-Offset `2·jitter/Auflösung`). | `projection`: Projektionsmatrix (16 Floats, column-major), wird verändert<br>`jitterX`: Jitter in Pixeln (x)<br>`jitterY`: Jitter in Pixeln (y)<br>`width`: Auflösung (Breite)<br>`height`: Auflösung (Höhe) | – | – |
| `static float[] resolve(float[] current, float[] history, float[] velocity, int width, int height, TemporalAntiAliasing.Params params)` | Führt den Resolve-Schritt auf der CPU aus (GPU-Gegenstück: `FRAGMENT_SHADER_GLSL`). | `current`: aktuelles, gejittertes Bild (RGB)<br>`history`: Ergebnis des Vorbildes (RGB) oder `null` im ersten Bild<br>`velocity`: Bewegungsvektoren in Pixeln (`aktuell − vorher`, 2 Floats je Pixel)<br>`width`: Breite<br>`height`: Höhe<br>`params`: Parameter | aufgelöstes Bild (RGB) | – |
| `static void toYCoCg(double r, double g, double b, double[] out)` | Wandelt RGB in YCoCg. | `r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`out`: Ausgabe `{Y, Co, Cg}` (darf auf die Eingabe zeigen, wenn diese bereits kopiert wurde) | – | – |

## `TemporalAntiAliasing.GlPass`

```text
static final class TemporalAntiAliasing.GlPass implements AutoCloseable
```

GPU-Ausführung des Resolve-Schritts (verlangt einen aktuellen GL-Kontext). Alle Eingaben sind `NEAREST`-gefilterte Texturen gleicher Größe; das Ziel ist ein FBO.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int currentTex, int historyTex, int velocityTex, int width, int height, TemporalAntiAliasing.Params params, int targetFbo)` | Rendert den Resolve-Schritt in das Ziel-FBO. | `currentTex`: aktuelles Bild<br>`historyTex`: Historie<br>`velocityTex`: Bewegungsvektoren (`RG`, Pixel)<br>`width`: Breite<br>`height`: Höhe<br>`params`: Parameter<br>`targetFbo`: Ziel-FBO | – | – |
| `void close()` | – | – | – | – |

## `TemporalAntiAliasing.Params`

```text
static final record TemporalAntiAliasing.Params
```

Parameter des Resolve-Schritts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `feedbackMin` | `double` | Historiengewicht bei schneller Bewegung |
| `feedbackMax` | `double` | Historiengewicht bei Stillstand |
| `gamma` | `double` | Breite der Varianz-Box in Standardabweichungen |
| `velocityRange` | `double` | Bewegungslänge in Pixeln, ab der `feedbackMin` gilt |
| `clipping` | `boolean` | `true` für YCoCg-Variance-Clipping (aus nur für Kontrollmessungen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Params(double feedbackMin, double feedbackMax, double gamma, double velocityRange, boolean clipping)` | – | `feedbackMin`<br>`feedbackMax`<br>`gamma`<br>`velocityRange`<br>`clipping` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TemporalAntiAliasing.Params defaults()` | Liefert die Standardparameter. | – | Standardwerte (0,90 … 0,96 Rückkopplung, γ = 1,25, Bewegungsbereich 16 px) | – |
| `TemporalAntiAliasing.Params withClipping(boolean enabled)` | Liefert diese Parameter mit umgeschaltetem Clipping. | `enabled`: `true` für Variance-Clipping | neue Parameter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double feedbackMin()` | – | – | – | – |
| `double feedbackMax()` | – | – | – | – |
| `double gamma()` | – | – | – | – |
| `double velocityRange()` | – | – | – | – |
| `boolean clipping()` | – | – | – | – |

## `TemporalBlueNoisePass`

```text
final class TemporalBlueNoisePass implements AutoCloseable
```

Zeitliches Blue-Noise-Dithering (`#1497`): eine 64x64x16-Textur (16 unabhängige Void-and-Cluster-Lagen) mit Golden-Ratio-Versatz je Frame quantisiert RGB und Alpha ohne Banding und harte Kanten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SIZE` | `int` | `64` | Kantenlänge einer Lage. |
| `SLICES` | `int` | `16` | Anzahl Lagen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemporalBlueNoisePass()` | Erzeugt Shader und Rauschtextur. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] noiseVolume()` | Liefert die Rauschwerte, Lage für Lage; jede Lage enthält jeden Rang `(r + 0,5) / 4096` einmal. | – | `64 * 64 * 16` Werte | – |
| `void render(int sourceTexture, int targetFbo, int width, int height, int levels, int frame)` | Quantisiert die Quelle ins Ziel. | `sourceTexture`: Quelle<br>`targetFbo`: Ziel-Framebuffer<br>`width`: Breite<br>`height`: Höhe<br>`levels`: Stufen je Kanal (`>= 2`)<br>`frame`: Frame-Nummer | – | – |
| `void close()` | – | – | – | – |

## `TemporalGiCache`

```text
final class TemporalGiCache
```

Temporaler 2D-GI-Cache (`#1605`): akkumuliert Strahlungswerte je Zelle über mehrere Frames. Weicht ein neuer Messwert stark vom gespeicherten Verlauf ab (bewegte Lichtquelle, Verdeckung), wird der Verlauf verworfen, damit kein Nachleuchten entsteht. Kleine Abweichungen, etwa durch Rauschen, werden exponentiell geglättet. Die Klasse ist ein CPU-Modell des Akkumulationsschritts und nicht an eine GPU-Kaskade angebunden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemporalGiCache(int width, int height, double blend, double rejectThreshold)` | Erstellt den Cache. | `width`: Breite in Zellen (&gt; 0)<br>`height`: Höhe in Zellen (&gt; 0)<br>`blend`: Glättungsfaktor des neuen Messwerts in (0, 1\]<br>`rejectThreshold`: Abweichung, ab der der Verlauf verworfen wird (&gt; 0) | `IllegalArgumentException`: bei ungültigen Größen oder Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void accumulate(double[] sample)` | Nimmt die Messwerte eines Frames auf. Der erste Aufruf übernimmt die Werte unverändert. | `sample`: Messwerte, zeilenweise, Länge `width * height` | – | `IllegalArgumentException`: bei falscher Länge |
| `double value(int x, int y)` | Liefert den akkumulierten Wert einer Zelle. | `x`: Spalte<br>`y`: Zeile | akkumulierte Strahlung der Zelle | `IndexOutOfBoundsException`: bei Koordinaten außerhalb des Gitters |
| `int frameCount()` | Anzahl bereits aufgenommener Frames. | – | Frame-Anzahl | – |

## `TemporalHistoryGuard`

```text
final class TemporalHistoryGuard
```

Erkennt diskontinuierliche Kamerasprünge (Schnitte) und verwirft die Temporal-History (`#1744`). Ein Schnitt liegt vor, wenn die Kamera zwischen zwei Frames weiter als `maxTranslation` springt oder ihre Blickrichtung um mehr als `maxAngleDegrees` dreht. Bei einem Schnitt liefert `resolve` den aktuellen Frame unverändert, ohne Anteile aus dem Verlauf. Der Hinweis gilt für TAA, Froxel-Fog, SSR und HBAO. Die Anbindung der vier Pässe fehlt in diesem Paket.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isCut(Vec3 prevPos, Vec3 curPos, Vec3 prevForward, Vec3 curForward, double maxTranslation, double maxAngleDegrees)` | Prüft, ob zwischen zwei Frames ein Kamerasprung liegt. | `prevPos`: Kameraposition im vorherigen Frame<br>`curPos`: Kameraposition im aktuellen Frame<br>`prevForward`: Blickrichtung im vorherigen Frame (nicht null-Länge)<br>`curForward`: Blickrichtung im aktuellen Frame (nicht null-Länge)<br>`maxTranslation`: größte erlaubte Verschiebung pro Frame in Metern, größer 0<br>`maxAngleDegrees`: größte erlaubte Blickdrehung pro Frame in Grad, größer 0 | `true` bei einem Schnitt | – |
| `static float[] resolve(float[] current, float[] history, boolean cut, float historyWeight)` | Löst einen Pixelpuffer auf: ohne Schnitt als gewichtete Mischung mit der History, mit Schnitt exakt der aktuelle Frame. | `current`: aktueller Frame<br>`history`: Verlauf aus den Vorframes, gleiche Länge<br>`cut`: Ergebnis von `isCut`<br>`historyWeight`: Gewicht des Verlaufs ohne Schnitt, im Bereich `0..1` | neuer Puffer mit der Auflösung | – |

## `TerrainHeightmap`

```text
final class TerrainHeightmap
```

Regelmäßige Höhenkarte für Terrain (`#3825`, `#3827`): `samplesX × samplesZ` Höhenwerte als `float` im Abstand `spacing`, Sample `(0, 0)` liegt im Weltursprung. Bietet bilineares Abtasten (exakt auf Gitterpunkten), rechteckiges Lesen/Schreiben für Editor-Deltas und einen Inhalts-Hash.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TerrainHeightmap(int samplesX, int samplesZ, double spacing)` | Erzeugt eine flache Höhenkarte (alle Höhen `0`). | `samplesX`: Samples entlang X (`>= 2`)<br>`samplesZ`: Samples entlang Z (`>= 2`)<br>`spacing`: Abstand benachbarter Samples (`> 0`) | `IllegalArgumentException`: bei ungültigen Maßen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int samplesX()` | Samples entlang X. | – | Anzahl | – |
| `int samplesZ()` | Samples entlang Z. | – | Anzahl | – |
| `double spacing()` | Sample-Abstand. | – | Abstand in Welteinheiten | – |
| `float height(int ix, int iz)` | Höhe eines Samples. | `ix`: Index X<br>`iz`: Index Z | Höhe | – |
| `void setHeight(int ix, int iz, float height)` | Setzt die Höhe eines Samples. | `ix`: Index X<br>`iz`: Index Z<br>`height`: Höhe (endlich) | – | – |
| `double sample(double x, double z)` | Bilinear abgetastete Höhe an einer Weltposition (außerhalb auf den Rand geklemmt). Auf Gitterpunkten ist das Ergebnis exakt der Sample-Wert. | `x`: Welt X<br>`z`: Welt Z | Höhe | – |
| `float[] minMax(int x0, int z0, int x1, int z1)` | Minimum und Maximum der Samples im Rechteck `[x0, x1] × [z0, z1]` (inklusive). | `x0`: erster Index X<br>`z0`: erster Index Z<br>`x1`: letzter Index X<br>`z1`: letzter Index Z | `{min, max}` | – |
| `void readRect(int x0, int z0, int w, int h, float[] out)` | Liest ein Rechteck zeilenweise. | `x0`: erster Index X<br>`z0`: erster Index Z<br>`w`: Breite in Samples<br>`h`: Höhe in Samples<br>`out`: Ziel der Länge `>= w * h` | – | – |
| `void writeRect(int x0, int z0, int w, int h, float[] src)` | Schreibt ein Rechteck zeilenweise. | `x0`: erster Index X<br>`z0`: erster Index Z<br>`w`: Breite in Samples<br>`h`: Höhe in Samples<br>`src`: Quelle der Länge `>= w * h` | – | – |
| `long contentHash()` | Inhalts-Hash (FNV-1a über die Bitmuster aller Höhen). | – | Hash | – |
| `float[] toArray()` | Kopie aller Höhen (zeilenweise, Z-Major). | – | neue Kopie | – |

## `TerrainHoleMask`

```text
final class TerrainHoleMask
```

Per-Quad-Bitmaske für Terrain-Löcher (`#3839`): markierte Höhenkarten-Zellen werden im Terrain-Fragment-Shader per `discard` verworfen (Höhleneingänge, Tunnel) und können über `isHole` als Lochmaske an den Physik-Collider (`HeightfieldShape.setHoleCells`) gegeben werden, sodass Sicht, Licht, Kamera und Charakter-Collider dieselben Zellen durchlässig behandeln. Die Maske liegt als `R32UI`-Textur vor: Texel `(x / 32, z)` trägt 32 Zellen entlang X, Bit `x % 32` markiert das Loch. Der Shader (`FRAGMENT_SHADER_GLSL`) bestimmt die Zelle exakt aus der interpolierten Welt-XZ-Position und `uSampleSpacing`; er verwirft ausschließlich Fragmente innerhalb markierter Zellen. Nachbarzellen werden nie verändert, es entstehen also keine Risse; die Lochkante verläuft unabhängig von der CDLOD-Stufe und vom Vertex-Morphing exakt auf dem Zellraster.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in float vHeight; in vec2 vWorldXZ; uniform vec2 uHeightRange; uniform float uSampleSpacing; uniform usampler2D uHoleMask; uniform ivec2 uHoleCells; out vec4 fragColor; void main() { ivec2 cell = ivec2(floor(vWorldXZ / uSampleSpacing)); if (cell.x >= 0 && cell.y >= 0 && cell.x < uHoleCells.x && cell.y < uHoleCells.y) { uint word = texelFetch(uHoleMask, ivec2(cell.x >> 5, cell.y), 0).r; if (((word >> uint(cell.x & 31)) & 1u) != 0u) { discard; } } float t = clamp((vHeight - uHeightRange.x) / max(uHeightRange.y - uHeightRange.x, 1e-6), 0.0, 1.0); fragColor = vec4(mix(vec3(0.20, 0.35, 0.15), vec3(0.85, 0.85, 0.80), t), 1.0); } "` | GLSL-330-Fragment-Shader des Terrains mit Lochmaske (Varying `vWorldXZ` des `CdlodTerrain#VERTEX_SHADER_GLSL`); färbt wie `CdlodTerrain#FRAGMENT_SHADER_GLSL`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TerrainHoleMask(int cellsX, int cellsZ)` | Erzeugt eine leere Maske (keine Löcher). | `cellsX`: Zellen entlang X (`samplesX - 1`, `>= 1`)<br>`cellsZ`: Zellen entlang Z (`samplesZ - 1`, `>= 1`) | `IllegalArgumentException`: bei nicht positiven Maßen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int cellsX()` | Zellen entlang X. | – | Anzahl | – |
| `int cellsZ()` | Zellen entlang Z. | – | Anzahl | – |
| `int wordsX()` | 32-Bit-Wörter je Zeile (Breite der `R32UI`-Textur). | – | Anzahl | – |
| `int version()` | Zähler, der bei jeder Änderung steigt (für das erneute Hochladen der Textur). | – | Versionsnummer | – |
| `int holeCount()` | Anzahl markierter Zellen. | – | Lochzellen | – |
| `void setHole(int cellX, int cellZ, boolean hole)` | Markiert oder löscht eine Zelle. | `cellX`: Zellspalte<br>`cellZ`: Zellzeile<br>`hole`: `true` = Loch | – | `IndexOutOfBoundsException`: außerhalb der Karte |
| `void fillRect(int x0, int z0, int w, int h, boolean hole)` | Markiert oder löscht ein Rechteck von Zellen. | `x0`: erste Spalte<br>`z0`: erste Zeile<br>`w`: Breite in Zellen<br>`h`: Höhe in Zellen<br>`hole`: `true` = Loch | – | – |
| `boolean isHole(int cellX, int cellZ)` | Ob eine Zelle ein Loch ist; Zellen außerhalb der Karte zählen nie als Loch. | `cellX`: Zellspalte<br>`cellZ`: Zellzeile | `true` bei Loch | – |
| `boolean isHoleAt(double x, double z, double spacing)` | Ob eine Weltposition in einer Loch-Zelle liegt (CPU-Referenz des Shader-Tests). | `x`: Welt X<br>`z`: Welt Z<br>`spacing`: Zellgröße (`TerrainHeightmap.spacing()`) | `true` bei Loch | – |
| `int[] words()` | Kopie der Maske im Texturlayout (`wordsX × cellsZ`, zeilenweise). | – | Wörter | – |

## `TerrainSplatBlender`

```text
final class TerrainSplatBlender
```

8-Layer-Splatmap-Height-Blending für Terrain-Materialien (`#3835`): CPU-Referenz und GLSL-Shader. Jede Terrain-Fläche mischt bis zu `LAYERS` Materialien (Albedo, Normale, Roughness/AO). Statt eines weichen Alpha-Blendings entscheiden die Material-Höhen: Aus Splat-Gewicht `w` und Höhe `h` der Material-Heightmap wird `a = h + w` gebildet, `m = max(a)` bestimmt die oberste Schicht, und jede Schicht behält `b = max(a − m + depth, 0)` (nur Schichten mit `w > 0`). Eine Schicht, die um mehr als `depth` unter der obersten liegt, verschwindet vollständig — Stein ragt scharf aus dem Gras, statt matschig zu verlaufen. Die normierten `b` sind die Mischgewichte aller drei Material-Texturen. Texturlayout (`GL_TEXTURE_2D_ARRAY`, eine Ebene je Schicht): `uAlbedoHeight` = `RGBA8` mit Albedo in `rgb` und Höhe in `a`; `uNormalRA` = `RGBA8` mit Tangent-Space-Normale `(x, y)` in `rg` (auf `[0, 1]` kodiert), Roughness in `b` und Ambient-Occlusion in `a`. Die Splat-Gewichte liegen in zwei `RGBA8`-Texturen (`uSplat0`: Schichten 0–3, `uSplat1`: Schichten 4–7). Der Shader wertet nur Schichten mit `w >``MIN_WEIGHT` aus (Early-out), Normal/Roughness/AO nur für Schichten mit `b > 0`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LAYERS` | `int` | `8` | Anzahl der Material-Schichten. |
| `MIN_WEIGHT` | `float` | `0.0019607844` | Gewichte bis zu diesem Wert gelten als 0 (halbe 8-Bit-Stufe). |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNormal; uniform mat4 uViewProjection; out vec3 vWorld; out vec3 vNormal; void main() { vWorld = aPos; vNormal = aNormal; gl_Position = uViewProjection * vec4(aPos, 1.0); } "` | GLSL-330-Vertex-Shader: Attribut 0 = Weltposition, 1 = Normale. |
| `FRAGMENT_SHADER_GLSL` | `String` | – | GLSL-330-Fragment-Shader. `uMode`: 0 = PBR-beleuchtet, 1 = nur Albedo, 2/3 = normierte Mischgewichte der Schichten 0–3 / 4–7 (für Tests). Der Quelltext ist je Schicht abgerollt (skalare Variablen statt Arrays), und alle Texturabtastungen stehen in gleichförmigem Kontrollfluss (kein `if` um `texture`): Gemessen auf Apple M3 ist das mehr als doppelt so schnell wie verzweigte Abtastungen mit expliziter Mip-Stufe. Schichten mit Gewicht 0 werden trotz Abtastung nie gemischt (`b = 0`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] blendWeights(float[] splat, float[] height, float depth)` | CPU-Referenz der Höhen-Mischung (identisch zum Shader). | `splat`: Splat-Gewichte der acht Schichten (beliebige nicht negative Werte; sie werden normiert)<br>`height`: Material-Höhen der acht Schichten in `[0, 1]`<br>`depth`: Übergangstiefe (`>= 0`); kleiner = schärfere Kanten | normierte Mischgewichte (Summe 1) oder lauter Nullen, wenn alle Splat-Gewichte `0` sind | `IllegalArgumentException`: bei falscher Feldgröße oder negativer `depth` |

## `TetherConstraint2D`

```text
final class TetherConstraint2D
```

Begrenzt den Maximalabstand zweier bewegter Figuren, hart oder elastisch, mit Impulsverteilung nach Masse (`#1186`). Ist der Abstand größer als `maxLength`, wird die Überdehnung proportional zu den inversen Massen auf beide Partner verteilt: die leichtere Figur bewegt sich mehr. Die Steifigkeit bestimmt, welcher Anteil der Überdehnung je Durchlauf korrigiert wird; `1` ist hart und löst die Bedingung in einem Durchlauf exakt. Zusätzlich wird die auseinanderlaufende Relativgeschwindigkeit entlang der Verbindung entfernt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TetherConstraint2D(double maxLength, double stiffness)` | Erzeugt eine Verbindung mit maximalem Abstand. | `maxLength`: maximaler Abstand, nicht negativ<br>`stiffness`: Steifigkeit in `(0, 1]`; `1` ist hart | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void solve(TetherConstraint2D.Particle a, TetherConstraint2D.Particle b)` | Führt einen Constraint-Durchlauf zwischen zwei Akteuren aus. | `a`: erster Akteur<br>`b`: zweiter Akteur | – | – |
| `double maxLength()` | Liefert den maximalen Abstand. | – | maximaler Abstand | – |

## `TetherConstraint2D.Particle`

```text
static final class TetherConstraint2D.Particle
```

Ein Akteur mit Position, Geschwindigkeit und inverser Masse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Particle(double x, double y, double mass)` | Erzeugt einen Akteur. | `x`: Position X<br>`y`: Position Y<br>`mass`: Masse, positiv; `Double#POSITIVE_INFINITY` ergibt eine inverse Masse von `0`, der Akteur bewegt sich dann nicht | `IllegalArgumentException`: wenn die Masse nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double x()` | Liefert die X-Position. | – | X-Koordinate | – |
| `double y()` | Liefert die Y-Position. | – | Y-Koordinate | – |
| `void setVelocity(double vx, double vy)` | Setzt die Geschwindigkeit. | `vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y | – | – |
| `double vx()` | Liefert die Geschwindigkeit X. | – | Geschwindigkeit X | – |
| `double vy()` | Liefert die Geschwindigkeit Y. | – | Geschwindigkeit Y | – |

## `TexelDensityChecker`

```text
final class TexelDensityChecker
```

Texel-Dichte-Prüfung für Level-Meshes (Kapitel 4, `#1780`). Die Dichte eines Dreiecks in Pixeln pro Meter ist `sqrt(uvArea * texturePixels / worldArea)`. Dabei ist `uvArea` die Fläche in UV-Einheiten (0..1), `texturePixels` die Pixelzahl der Textur (Breite mal Höhe) und `worldArea` die Fläche in Metern nach Anwendung der Modellskalierung. Flächen über `OVER_DENSITY` (strikt größer) gelten als überaufgelöst, Flächen unter `UNDER_DENSITY` (strikt kleiner) als unteraufgelöst. Genau 128 und 1024 Pixel pro Meter sind in Ordnung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OVER_DENSITY` | `double` | `1024.0` | Obergrenze in Pixeln pro Meter; darüber ist die Fläche überaufgelöst. |
| `UNDER_DENSITY` | `double` | `128.0` | Untergrenze in Pixeln pro Meter; darunter ist die Fläche unteraufgelöst. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double density(double uvArea, double texturePixels, double worldArea)` | Berechnet die Texel-Dichte einer Fläche. | `uvArea`: Fläche in UV-Einheiten, nicht negativ<br>`texturePixels`: Pixelzahl der Textur, positiv<br>`worldArea`: Weltfläche in Quadratmetern, positiv | Dichte in Pixeln pro Meter | `IllegalArgumentException`: wenn eine Fläche nicht positiv beziehungsweise negativ ist |
| `static double triangleDensity(Vec3[] positions, double[] uv, Vec3 scale, int textureWidth, int textureHeight)` | Texel-Dichte eines Dreiecks mit skalierten Weltkoordinaten. | `positions`: Eckpunkte in lokalen Koordinaten, genau drei<br>`uv`: UV-Koordinaten als `u0, v0, u1, v1, u2, v2`<br>`scale`: Modellskalierung je Achse<br>`textureWidth`: Breite der Textur in Pixeln<br>`textureHeight`: Höhe der Textur in Pixeln | Dichte in Pixeln pro Meter | `IllegalArgumentException`: wenn die Dreiecksfläche in Welt- oder UV-Raum entartet ist |
| `static TexelDensityChecker.Verdict classify(double pixelsPerMeter)` | Stuft eine Dichte gegen die Grenzen ein. | `pixelsPerMeter`: Dichte in Pixeln pro Meter | Einstufung | – |
| `static int colorFor(double pixelsPerMeter)` | Farbcodierung für das Debug-Material: grün im Bereich, rot überaufgelöst, blau unteraufgelöst. | `pixelsPerMeter`: Dichte in Pixeln pro Meter | ARGB-Farbe | – |

## `TexelDensityChecker.Verdict`

```text
static final enum TexelDensityChecker.Verdict
```

Einstufung einer Fläche.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Dichte im erlaubten Bereich. |
| `OVER_RESOLVED` | Dichte über `OVER_DENSITY`. |
| `UNDER_RESOLVED` | Dichte unter `UNDER_DENSITY`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TexelDensityChecker.Verdict[] values()` | – | – | – | – |
| `static TexelDensityChecker.Verdict valueOf(String name)` | – | `name` | – | – |

## `TextPerfStats`

```text
final class TextPerfStats
```

Messwerte der Text-Pipeline (`#2757`): Zeiten werden laufend addiert und je Frame mit `endFrame()` abgeholt. Die Zeiten sind CPU-Zeiten; die GPU-Arbeit nach dem Absenden zählt nicht mit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `THRASHING_UPLOADS` | `int` | `50` | Ab so vielen Atlas-Uploads je Sekunde gilt der Atlas als überlastet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int uploadsPerSecond(long now)` | Uploads der letzten Sekunde. | `now`: `System#nanoTime()` | Anzahl | – |
| `static TextPerfStats.Frame endFrame()` | Liefert die Werte seit dem letzten Aufruf und beginnt von vorn. | – | Werte in Mikrosekunden | – |

## `TextPerfStats.Frame`

```text
static final record TextPerfStats.Frame
```

Ein Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `shapingMicros` | `long` | Glyphen und Positionen |
| `breakingMicros` | `long` | Zeilenumbruch |
| `uploadMicros` | `long` | Atlas-Uploads |
| `rasterMicros` | `long` | Zeichnen der Glyphen |
| `layouts` | `long` | neu geformte Texte; 0 heißt, alles kam aus dem Cache (`#2720`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(long shapingMicros, long breakingMicros, long uploadMicros, long rasterMicros, long layouts)` | – | `shapingMicros`<br>`breakingMicros`<br>`uploadMicros`<br>`rasterMicros`<br>`layouts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long shapingMicros()` | – | – | – | – |
| `long breakingMicros()` | – | – | – | – |
| `long uploadMicros()` | – | – | – | – |
| `long rasterMicros()` | – | – | – | – |
| `long layouts()` | – | – | – | – |

## `TextShaper`

```text
interface TextShaper
```

SPI für OpenType-Textformung (`#2622`). Ergebnisse entsprechen dem HarfBuzz-Modell: je Glyphe eine `hb_glyph_info_t`-artige Glyph-ID plus Cluster (UTF-16-Index des ersten Zeichens im Cluster) und eine `hb_glyph_position_t`-artige Position (Vorschub/Offset in Font-Einheiten). Die Glyphen liegen wie bei HarfBuzz in visueller Reihenfolge vor (RTL-Läufe also gespiegelt).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextShaper.ShapedRun shape(String text, String script, TextShaper.Direction direction)` | Formt einen Textlauf. | `text`: Eingabetext (ein Skript, eine Richtung)<br>`script`: OpenType-Skript-Tag oder `null` für automatische Erkennung<br>`direction`: Richtung oder `null` für die Standardrichtung des Skripts | geformter Lauf | – |
| `TextShaper.ShapedRun shape(String text, String script, TextShaper.Direction direction, FontFeatureSet features)` | Formt einen Text unter zusätzlicher OpenType-Feature-Steuerung (`#2649`). Die Standardimplementierung ignoriert die Feature-Menge und delegiert an `shape(String, String, Direction)`; Shaper mit Feature-Unterstützung überschreiben sie. | `text`: Eingabetext<br>`script`: OpenType-Skript-Tag oder `null` für automatische Erkennung<br>`direction`: Laufrichtung oder `null` für die Skript-Standardrichtung<br>`features`: zu aktivierende/deaktivierende Features | visuell geordneter Lauf | – |
| `String backendName()` | Liefert den Namen des Backends (z. B. `harfbuzz` oder `opentype-java-reference`). | – | Backend-Name | – |

## `TextShaper.Direction`

```text
static final enum TextShaper.Direction
```

Laufrichtung eines Shaping-Laufs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LTR` | Links nach rechts. |
| `RTL` | Rechts nach links. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TextShaper.Direction[] values()` | – | – | – | – |
| `static TextShaper.Direction valueOf(String name)` | – | `name` | – | – |

## `TextShaper.ShapedGlyph`

```text
static final record TextShaper.ShapedGlyph
```

Geformte Glyphe (entspricht `hb_glyph_info_t` + `hb_glyph_position_t`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glyphId` | `int` | Glyph-ID in der Schrift |
| `cluster` | `int` | Cluster-ID (UTF-16-Index im Eingabetext) |
| `xAdvance` | `int` | horizontaler Vorschub (Font-Einheiten) |
| `yAdvance` | `int` | vertikaler Vorschub (Font-Einheiten) |
| `xOffset` | `int` | horizontaler Zeichenversatz (Font-Einheiten) |
| `yOffset` | `int` | vertikaler Zeichenversatz (Font-Einheiten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShapedGlyph(int glyphId, int cluster, int xAdvance, int yAdvance, int xOffset, int yOffset)` | – | `glyphId`<br>`cluster`<br>`xAdvance`<br>`yAdvance`<br>`xOffset`<br>`yOffset` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int glyphId()` | – | – | – | – |
| `int cluster()` | – | – | – | – |
| `int xAdvance()` | – | – | – | – |
| `int yAdvance()` | – | – | – | – |
| `int xOffset()` | – | – | – | – |
| `int yOffset()` | – | – | – | – |

## `TextShaper.ShapedRun`

```text
static final record TextShaper.ShapedRun
```

Ergebnis eines Shaping-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glyphs` | `List<TextShaper.ShapedGlyph>` | Glyphen in visueller Reihenfolge |
| `script` | `String` | verwendetes OpenType-Skript-Tag (z. B. `latn`, `arab`, `dev2`) |
| `direction` | `TextShaper.Direction` | Laufrichtung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShapedRun(List<TextShaper.ShapedGlyph> glyphs, String script, TextShaper.Direction direction)` | Validiert und kopiert die Glyphenliste. | `glyphs`: Glyphen<br>`script`: Skript-Tag<br>`direction`: Richtung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int totalAdvance()` | Liefert die Summe aller Vorschübe. | – | Gesamtbreite in Font-Einheiten | – |
| `int[] glyphIds()` | Liefert die Glyph-IDs in visueller Reihenfolge. | – | Glyph-IDs | – |
| `int[] clusters()` | Liefert die Cluster-IDs in visueller Reihenfolge. | – | Cluster-IDs | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TextShaper.ShapedGlyph> glyphs()` | – | – | – | – |
| `String script()` | – | – | – | – |
| `TextShaper.Direction direction()` | – | – | – | – |

## `TextStylePreset`

```text
final record TextStylePreset
```

Textstil aus einem `textstyle <name>:`-Block (`#2671`): mehrere Schatten, Kontur in wählbarer Dicke, innerer Schein und ein waagerechter Verlauf. Alles entsteht aus zusätzlichen Quads, ohne neuen Shader.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `shadows` | `List<TextStylePreset.Shadow>` | Schatten, der erste liegt zuunterst |
| `outlineWidth` | `float` | Kontur in Pixeln, 0 ohne |
| `outlineColor` | `float[]` | Konturfarbe |
| `glowWidth` | `int` | Breite des inneren Scheins in Atlas-Pixeln, 0 ohne |
| `glowColor` | `float[]` | Farbe des Scheins |
| `gradient` | `float[][]` | Farben links und rechts oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextStylePreset(List<TextStylePreset.Shadow> shadows, float outlineWidth, float[] outlineColor, int glowWidth, float[] glowColor, float[][] gradient)` | – | `shadows`<br>`outlineWidth`<br>`outlineColor`<br>`glowWidth`<br>`glowColor`<br>`gradient` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<TextStylePreset> fromConfig(Map<String, String> config, String name)` | Liest `textstyle.<name>.*`: `shadow = "2 2 #000000b0; 0 6 #0006"`, `outline = "3 #101020"`, `glow = "2 #ffd166"`, `gradient = "#ffffff #ffd166"`. | `config`: Konfiguration des Projekts<br>`name`: Stilname | Stil, leer wenn das Projekt ihn nicht definiert | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TextStylePreset.Shadow> shadows()` | – | – | – | – |
| `float outlineWidth()` | – | – | – | – |
| `float[] outlineColor()` | – | – | – | – |
| `int glowWidth()` | – | – | – | – |
| `float[] glowColor()` | – | – | – | – |
| `float[][] gradient()` | – | – | – | – |

## `TextStylePreset.Shadow`

```text
static final record TextStylePreset.Shadow
```

Ein Schatten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `dx` | `float` | Versatz x |
| `dy` | `float` | Versatz y |
| `color` | `float[]` | Farbe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Shadow(float dx, float dy, float[] color)` | – | `dx`<br>`dy`<br>`color` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float dx()` | – | – | – | – |
| `float dy()` | – | – | – | – |
| `float[] color()` | – | – | – | – |

## `TextTagParser`

```text
final class TextTagParser
```

Parser for KAGAYAKI Visual Novel rich text strings supporting `[variable]` interpolation, escaped `[[` / &#123;&#123; sequences, inline formatting/metric tags, flow-control cues, Furigana ( &#123;rb&#125;/&#123;rt&#125; ), inline images ( &#123;image=...&#125; ), hyperlinks ( &#123;a=...&#125; ), and real-time text shader tags ( &#123;wave&#125; , &#123;jitter&#125; / &#123;shake&#125; , &#123;gradient=...&#125; ).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OBJECT_REPLACEMENT_CHAR` | `char` | `￼` | Unicode Object Replacement Character inserted into `ParsedRichText#plainText()` at the character position of each `{image=...}` inline image span. |
| `KUNTEN_MARK` | `String` | `""` | Kennzeichnet in der Lesung eine Lesemarke (`{kunten=レ}`, `#2712`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String interpolateVariables(String raw, Function<String, Object> lookup)` | Expands `[variable]` placeholders in `raw` using `lookup`, while unescaping `[[` to literal `[`. Escaped &#123;&#123; sequences are preserved intact for tag parsing. If `lookup` is `null` or returns `null` for a key, the placeholder `[key]` is preserved verbatim. | `raw`: raw VN string (if `null`, returns `""`)<br>`lookup`: variable lookup function (may be `null`) | interpolated string | – |
| `static TextTagParser.ParsedRichText parse(String raw)` | Parses a VN rich text string without variable interpolation (escaped `[[` and &#123;&#123; are still unescaped). | `raw`: raw VN string (if `null`, returns an empty `ParsedRichText`) | parsed rich text representation | – |
| `static TextTagParser.ParsedRichText parse(String raw, Function<String, Object> lookup)` | Interpolates `[variable]` placeholders via `lookup` and parses all inline VN tags. | `raw`: raw VN string (if `null`, returns an empty `ParsedRichText`)<br>`lookup`: optional variable lookup callback (may be `null`) | parsed rich text representation | – |

## `TextTagParser.CueKind`

```text
static final enum TextTagParser.CueKind
```

Flow-control cue categories parsed from inline text tags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAIT_CLICK` | `{w}` — wait indefinitely for player click/advance. |
| `WAIT_TIMED` | `{w=1.5}` — pause typing for a timed duration in seconds. |
| `PARAGRAPH` | `{p}` or `{p=0.5}` — paragraph newline and click/timed pause. |
| `NO_WAIT` | `{nw}` — advance dialogue automatically without waiting for player click. |
| `FAST` | `{fast}` — reveal all characters prior to this tag instantaneously. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TextTagParser.CueKind[] values()` | – | – | – | – |
| `static TextTagParser.CueKind valueOf(String name)` | – | `name` | – | – |

## `TextTagParser.InlineImageSpan`

```text
static final record TextTagParser.InlineImageSpan
```

Immutable inline image descriptor positioned at a character slot in `ParsedRichText#plainText()`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `charIndex` | `int` | character index of the `OBJECT_REPLACEMENT_CHAR` placeholder in `plainText` |
| `imagePath` | `String` | image asset path |
| `width` | `float` | optional explicit display width in pixels (`<= 0` auto-scales to line height) |
| `height` | `float` | optional explicit display height in pixels (`<= 0` auto-scales to line height) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InlineImageSpan(int charIndex, String imagePath, float width, float height)` | Validates non-null image asset path. | `charIndex`<br>`imagePath`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int charIndex()` | – | – | – | – |
| `String imagePath()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `TextTagParser.ParsedRichText`

```text
static final record TextTagParser.ParsedRichText
```

Immutable result of parsing a VN rich text string.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `plainText` | `String` | rendered character stream (with `\n` for `{p}` and `￼` for inline images) |
| `spans` | `List<TextTagParser.TextSpan>` | ordered immutable list of `TextSpan` runs |
| `cues` | `List<TextTagParser.TextCue>` | ordered immutable list of `TextCue` flow-control events |
| `fastPrefixEndIndex` | `int` | exclusive end character index for `{fast}` instant reveal (`0` if absent) |
| `hasNoWait` | `boolean` | `true` if `{nw}` is present anywhere in the text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParsedRichText(String plainText, List<TextTagParser.TextSpan> spans, List<TextTagParser.TextCue> cues, int fastPrefixEndIndex, boolean hasNoWait)` | Enforces non-null text and creates immutable copies of span and cue lists. | `plainText`<br>`spans`<br>`cues`<br>`fastPrefixEndIndex`<br>`hasNoWait` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<TextTagParser.RubyPair> rubyPairs()` | Derives contiguous `RubyPair` ranges from the parsed `spans()`. | – | immutable list of `RubyPair` entries in character order | – |
| `List<TextTagParser.InlineImageSpan> inlineImages()` | Derives all `InlineImageSpan` descriptors from the parsed `spans()`. | – | immutable list of `InlineImageSpan` entries in character order | – |
| `String spokenText()` | Returns the plain text stripped of `OBJECT_REPLACEMENT_CHAR` placeholders (useful for TTS / logs). | – | human-readable plain text without image placeholders | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String plainText()` | – | – | – | – |
| `List<TextTagParser.TextSpan> spans()` | – | – | – | – |
| `List<TextTagParser.TextCue> cues()` | – | – | – | – |
| `int fastPrefixEndIndex()` | – | – | – | – |
| `boolean hasNoWait()` | – | – | – | – |

## `TextTagParser.RubyPair`

```text
static final record TextTagParser.RubyPair
```

Immutable Furigana/Ruby annotation pair spanning a base text range in `ParsedRichText#plainText()`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startIndex` | `int` | inclusive start character index in `plainText` |
| `endIndex` | `int` | exclusive end character index in `plainText` |
| `baseText` | `String` | base characters (e.g. Kanji) |
| `rubyText` | `String` | phonetic/ruby reading displayed above the base text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RubyPair(int startIndex, int endIndex, String baseText, String rubyText)` | Validates non-null base and ruby text. | `startIndex`<br>`endIndex`<br>`baseText`<br>`rubyText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startIndex()` | – | – | – | – |
| `int endIndex()` | – | – | – | – |
| `String baseText()` | – | – | – | – |
| `String rubyText()` | – | – | – | – |

## `TextTagParser.TextCue`

```text
static final record TextTagParser.TextCue
```

Immutable flow-control cue positioned at a character index in `ParsedRichText#plainText()`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | 0-based character index in `plainText` where the cue triggers |
| `kind` | `TextTagParser.CueKind` | cue type |
| `seconds` | `double` | timed wait duration in seconds (for `CueKind#WAIT_TIMED` or timed `CueKind#PARAGRAPH`), or `0.0` for untimed/click cues |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextCue(int index, TextTagParser.CueKind kind, double seconds)` | Validates cue kind, non-negative index, and finite duration. | `index`<br>`kind`<br>`seconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `TextTagParser.CueKind kind()` | – | – | – | – |
| `double seconds()` | – | – | – | – |

## `TextTagParser.TextSpan`

```text
static final record TextTagParser.TextSpan
```

Immutable styled run within a `ParsedRichText`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | plain character text for this run (or `"￼"` for an inline image) |
| `style` | `TextTagParser.TextStyle` | active `TextStyle` for this run |
| `rubyReading` | `String` | optional Furigana reading attached via `{rb}...{/rb}{rt}...{/rt}`, or `null` |
| `inlineImagePath` | `String` | optional image asset path attached via `{image=...}`, or `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextSpan(String text, TextTagParser.TextStyle style, String rubyReading, String inlineImagePath)` | Validates non-null text and active style. | `text`<br>`style`<br>`rubyReading`<br>`inlineImagePath` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextTagParser.TextSpan withRubyReading(String reading)` | Returns a copy of this span with the supplied Furigana reading attached. | `reading`: ruby reading string | updated `TextSpan` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `TextTagParser.TextStyle style()` | – | – | – | – |
| `String rubyReading()` | – | – | – | – |
| `String inlineImagePath()` | – | – | – | – |

## `TextTagParser.TextStyle`

```text
static final record TextTagParser.TextStyle
```

Immutable active style state attached to a `TextSpan`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bold` | `boolean` | whether bold weight/embolden rendering is active |
| `italic` | `boolean` | whether italic slant rendering is active |
| `underline` | `boolean` | whether underline decoration is active |
| `strikethrough` | `boolean` | whether strikethrough decoration is active |
| `smallCaps` | `boolean` | whether lowercase letters are rendered as small capitals |
| `colorHex` | `String` | optional hex color override (e.g. `"#RRGGBB"`), or `null` for default color |
| `alpha` | `float` | opacity multiplier in `[0, 1]` (default `1.0f`) |
| `fontSize` | `float` | absolute pixel font size override (`<= 0` inherits base size) |
| `sizeDelta` | `float` | relative pixel size offset applied after `fontSize`/base size |
| `fontPath` | `String` | optional font asset path override, or `null` for default font |
| `kerning` | `float` | extra per-character horizontal spacing in pixels |
| `cps` | `float` | local typewriter speed in chars/sec (`< 0` uses controller default, `0` = instant) |
| `wave` | `boolean` | whether sine-wave vertical animation is active |
| `jitter` | `boolean` | whether jitter/shake animation is active |
| `gradientStartHex` | `String` | optional left/start gradient hex color, or `null` |
| `gradientEndHex` | `String` | optional right/end gradient hex color, or `null` |
| `hyperlinkTarget` | `String` | optional hyperlink target action string from `{a=...}`, or `null` |
| `otFeatures` | `String` | optional OpenType feature list from `{ot=smcp,onum}` (see `FontFeatureSet#parse(String)`), or `null` |
| `axisSettings` | `String` | optional variable-font axis list from `{axis=wght:650,wdth:90}` (see `VariationAxisSettings#parse(String)`), or `null` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `TextTagParser.TextStyle` | – | Default neutral text style with no active tags. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextStyle(boolean bold, boolean italic, boolean underline, boolean strikethrough, boolean smallCaps, String colorHex, float alpha, float fontSize, float sizeDelta, String fontPath, float kerning, float cps, boolean wave, boolean jitter, String gradientStartHex, String gradientEndHex, String hyperlinkTarget, String otFeatures, String axisSettings)` | – | `bold`<br>`italic`<br>`underline`<br>`strikethrough`<br>`smallCaps`<br>`colorHex`<br>`alpha`<br>`fontSize`<br>`sizeDelta`<br>`fontPath`<br>`kerning`<br>`cps`<br>`wave`<br>`jitter`<br>`gradientStartHex`<br>`gradientEndHex`<br>`hyperlinkTarget`<br>`otFeatures`<br>`axisSettings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FontFeatureSet featureSet()` | Liefert die aktiven OpenType-Features dieses Stils (`#2649`). | – | Feature-Menge, nie `null` | – |
| `VariationAxisSettings axes()` | Liefert die Variable-Font-Achsenwerte dieses Stils (`#2637`). | – | Achsenwerte, nie `null` | – |
| `float resolveFontSize(float baseFontSize)` | Resolves the effective pixel font size given the layout's base font size. | `baseFontSize`: base font size in pixels | effective pixel font size clamped to at least `1.0f` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean bold()` | – | – | – | – |
| `boolean italic()` | – | – | – | – |
| `boolean underline()` | – | – | – | – |
| `boolean strikethrough()` | – | – | – | – |
| `boolean smallCaps()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `float alpha()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `float sizeDelta()` | – | – | – | – |
| `String fontPath()` | – | – | – | – |
| `float kerning()` | – | – | – | – |
| `float cps()` | – | – | – | – |
| `boolean wave()` | – | – | – | – |
| `boolean jitter()` | – | – | – | – |
| `String gradientStartHex()` | – | – | – | – |
| `String gradientEndHex()` | – | – | – | – |
| `String hyperlinkTarget()` | – | – | – | – |
| `String otFeatures()` | – | – | – | – |
| `String axisSettings()` | – | – | – | – |

## `Texture`

```text
final class Texture
```

Immutable-metadata OpenGL 2D texture handle storing pixel data in premultiplied RGBA8 format. All textures uploaded via `createFromRgba(int, int, byte[], boolean, String)` use `GL_LINEAR` min/mag filtering by default and `GL_CLAMP_TO_EDGE` wrapping to avoid dark halo fringes and edge bleeding under `GL_ONE, GL_ONE_MINUS_SRC_ALPHA` blending.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Texture(int textureId, int width, int height, String name, boolean premultiplied, boolean fallback)` | Constructs a `Texture` descriptor wrapping an OpenGL texture handle. | `textureId`: OpenGL texture ID (`>= 0`)<br>`width`: texture width in pixels (`> 0`)<br>`height`: texture height in pixels (`> 0`)<br>`name`: diagnostic texture name or asset key (normalized to `""` if `null`)<br>`premultiplied`: `true` if stored texels are premultiplied RGBA<br>`fallback`: `true` if this texture is a generated missing-asset placeholder | `IllegalArgumentException`: if `textureId < 0` or dimensions are non-positive |
| `Texture(int textureId, int width, int height, String name, boolean premultiplied)` | Constructs a non-fallback `Texture` descriptor wrapping an OpenGL texture handle. | `textureId`: OpenGL texture ID (`>= 0`)<br>`width`: texture width in pixels (`> 0`)<br>`height`: texture height in pixels (`> 0`)<br>`name`: diagnostic texture name or asset key<br>`premultiplied`: `true` if stored texels are premultiplied RGBA | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] premultiplyRgba(byte[] straightRgba)` | Converts straight (unassociated) RGBA8 bytes `[R, G, B, A, ...]` into premultiplied RGBA8 bytes `[R*A, G*A, B*A, A, ...]` using rounded integer scaling `(c * a + 127) / 255`. The input array is never mutated; a new array of equal length is returned. | `straightRgba`: tightly packed straight RGBA8 byte array (length divisible by 4, non-null) | newly allocated premultiplied RGBA8 byte array | `NullPointerException`: if `straightRgba` is `null`<br>`IllegalArgumentException`: if `straightRgba.length % 4 != 0` |
| `static boolean verifyPremultipliedBuffer(byte[] rgbaBytes)` | Verifies whether a tightly packed RGBA8 buffer satisfies the premultiplied-alpha invariant (`R <= A`, `G <= A`, `B <= A` for every texel) so bilinear downscaling does not introduce dark fringe halos. | `rgbaBytes`: RGBA8 buffer to verify (length divisible by 4) | `true` if every texel has `max(R, G, B) <= A` | – |
| `static byte[] unpremultiplyRgba(byte[] premulRgba)` | Converts a premultiplied RGBA8 buffer back to straight RGBA8 bytes (zeroing RGB where `A == 0`). | `premulRgba`: premultiplied RGBA8 buffer (length divisible by 4) | newly allocated straight RGBA8 buffer | – |
| `static Texture createFromRgba(int width, int height, byte[] rgbaBytes, boolean alreadyPremultiplied, String name)` | Uploads an RGBA8 pixel buffer to a new OpenGL `GL_TEXTURE_2D` with `GL_LINEAR` filtering and `GL_CLAMP_TO_EDGE` wrapping, converting straight RGBA to premultiplied RGBA when `alreadyPremultiplied` is `false`. | `width`: texture width in pixels (`> 0`)<br>`height`: texture height in pixels (`> 0`)<br>`rgbaBytes`: tightly packed top-to-bottom RGBA8 pixel bytes (`4 * width * height`)<br>`alreadyPremultiplied`: `true` if `rgbaBytes` is already premultiplied<br>`name`: diagnostic texture name or asset key | uploaded `Texture` | – |
| `long getLastUsedNanos()` | Zeitpunkt der letzten Bindung bzw. der Erzeugung (`#1285`). | – | `System#nanoTime()` | – |
| `void bind(int textureUnit)` | Activates texture unit `GL_TEXTURE0 + textureUnit` and binds this texture to `GL_TEXTURE_2D`. | `textureUnit`: zero-based texture unit index in `[0, 31]` | – | `IllegalArgumentException`: if `textureUnit` is out of range `[0, 31]`<br>`IllegalStateException`: if this texture has been disposed or has `textureId == 0` |
| `void unbind()` | Unbinds any 2D texture from the currently active texture unit (`glBindTexture(GL_TEXTURE_2D, 0)`). | – | – | – |
| `void dispose()` | Releases the underlying OpenGL texture object. Safe to invoke multiple times or headlessly. | – | – | – |
| `int getTextureId()` | Returns the native OpenGL texture ID. | – | native OpenGL texture ID, or `0` after `dispose()` | – |
| `int getWidth()` | Returns the texture width in pixels. | – | texture width in pixels | – |
| `int getHeight()` | Returns the texture height in pixels. | – | texture height in pixels | – |
| `String getName()` | Returns the diagnostic texture name or asset key. | – | diagnostic texture name or asset key | – |
| `boolean isPremultiplied()` | Returns whether the texture stores premultiplied RGBA texels. | – | `true` if the texture stores premultiplied RGBA texels | – |
| `boolean isFallback()` | Returns whether this texture is a generated missing-asset fallback. | – | `true` if this texture is a generated missing-asset fallback | – |
| `long getEstimatedMemoryBytes()` | Returns the estimated RGBA8 VRAM footprint of this texture in bytes. | – | `(long) width * height * 4L` (plus ~33% when mipmaps are enabled) | – |
| `Texture.SamplingMode getSamplingMode()` | Returns the configured `SamplingMode`. | – | configured `SamplingMode` | – |
| `void setSamplingMode(Texture.SamplingMode samplingMode, boolean applyGlParameters)` | Sets the texture sampling mode (`SamplingMode#LINEAR` or `SamplingMode#NEAREST`) and updates OpenGL texture parameters if a live texture handle is present and `applyGlParameters` is `true`. | `samplingMode`: sampling mode (must not be `null`)<br>`applyGlParameters`: whether to issue `glTexParameteri` immediately on the current GL context | – | – |
| `boolean isMipmapsEnabled()` | Returns whether mipmap generation is enabled for downscaled CG rendering. | – | `true` if mipmaps are enabled | – |
| `void configureMipmaps(boolean enabled, float anisotropyLevel, boolean applyGlParameters)` | Configures mipmap generation and anisotropic filtering level metadata, optionally generating OpenGL mipmaps immediately when a GL context is current. | `enabled`: whether mipmaps are enabled<br>`anisotropyLevel`: requested anisotropy factor (`>= 1.0f`)<br>`applyGlParameters`: whether to generate mipmaps and apply filters immediately in OpenGL | – | – |
| `float getAnisotropyLevel()` | Returns the configured anisotropic filtering level. | – | anisotropy level (`>= 1.0f`) | – |
| `boolean isDisposed()` | Returns whether `dispose()` has been called. | – | `true` if `dispose()` has been called | – |

## `Texture.SamplingMode`

```text
static final enum Texture.SamplingMode
```

Texture magnification/minification filtering mode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Smooth bilinear interpolation suitable for illustrated art and UI. |
| `NEAREST` | Crisp nearest-neighbor sampling suitable for pixel art. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Texture.SamplingMode[] values()` | – | – | – | – |
| `static Texture.SamplingMode valueOf(String name)` | – | `name` | – | – |

## `TextureCompressionPreset`

```text
final enum TextureCompressionPreset
```

Texturkompressions-Voreinstellungen je Asset-Klasse mit plattformbezogener Zielauswahl (`#5639`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UI` | UI: verlustfrei (RGBA8, nicht vormultipliziert, ohne Mipmaps) auf allen Plattformen. |
| `BACKGROUND` | Hintergründe: BC7 auf dem Desktop, ASTC 6×6 auf Mobilgeräten. |
| `SPRITE` | Sprites: BC7 auf dem Desktop, ASTC 4×4 auf Mobilgeräten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TextureCompressionPreset[] values()` | – | – | – | – |
| `static TextureCompressionPreset valueOf(String name)` | – | `name` | – | – |
| `TextureCompressionPreset.Format formatFor(TextureCompressionPreset.TargetPlatform platform)` | Wählt das Zielformat dieses Presets für eine Plattform. | `platform`: Zielplattform | Zielformat | – |

## `TextureCompressionPreset.Format`

```text
static final enum TextureCompressionPreset.Format
```

Zielformat eines Artefakts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | Unkomprimiertes RGBA8 (`VK_FORMAT_R8G8B8A8_UNORM`). |
| `BC7` | BC7 4×4. |
| `ASTC_4X4` | ASTC LDR 4×4. |
| `ASTC_6X6` | ASTC LDR 6×6. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TextureCompressionPreset.Format[] values()` | – | – | – | – |
| `static TextureCompressionPreset.Format valueOf(String name)` | – | `name` | – | – |
| `int vkFormat()` | Liefert das Vulkan-Format für den KTX2-Header. | – | `VkFormat`-Wert | – |
| `byte[] encode(int width, int height, byte[] rgba)` | Komprimiert ein RGBA8-Bild in dieses Format. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: `width * height * 4` Bytes | Nutzdaten eines Mip-Levels | – |
| `long levelBytes(int width, int height)` | Größe eines Mip-Levels in diesem Format. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | Bytes | – |

## `TextureCompressionPreset.TargetPlatform`

```text
static final enum TextureCompressionPreset.TargetPlatform
```

Zielplattform des Imports.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Windows, Linux, macOS: BC7. |
| `MOBILE` | Android, iOS: ASTC. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TextureCompressionPreset.TargetPlatform[] values()` | – | – | – | – |
| `static TextureCompressionPreset.TargetPlatform valueOf(String name)` | – | `name` | – | – |

## `TextureImporter`

```text
final class TextureImporter
```

Textur-Import nach `TextureCompressionPreset` (`#5639`): erzeugt ein KTX2-Artefakt und schreibt Format und Größe ins Import-Log (Kategorie `{@value #LOG_CATEGORY}`). Verlustbehaftete Presets laufen durch Kantenausblutung (`PremultipliedAlpha`, `#5650`), gammakorrekte Mipmaps (`MipmapGenerator`, `#5649`), Premultiplication und Blockkompression. `TextureCompressionPreset#UI` speichert die Quellpixel unverändert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOG_CATEGORY` | `String` | `"TextureImport"` | Log-Kategorie der Import-Meldungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureImporter(EngineLogger logger)` | Erzeugt einen Importer. | `logger`: Ziel des Import-Logs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextureImporter.ImportedTexture importTexture(String assetPath, int width, int height, byte[] rgba, TextureCompressionPreset preset, TextureCompressionPreset.TargetPlatform platform)` | Importiert eine Textur. | `assetPath`: Asset-Pfad für das Log<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: nicht vormultipliziertes RGBA8<br>`preset`: Voreinstellung der Asset-Klasse<br>`platform`: Zielplattform | Artefakt samt Metadaten | – |

## `TextureImporter.ImportedTexture`

```text
static final record TextureImporter.ImportedTexture
```

Ergebnis eines Imports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `format` | `TextureCompressionPreset.Format` | Zielformat |
| `levelCount` | `int` | Anzahl der Mip-Stufen |
| `premultiplied` | `boolean` | `true`, wenn die Pixel vormultipliziert gespeichert sind |
| `ktx2` | `byte[]` | KTX2-Artefakt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportedTexture(TextureCompressionPreset.Format format, int levelCount, boolean premultiplied, byte[] ktx2)` | – | `format`<br>`levelCount`<br>`premultiplied`<br>`ktx2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TextureCompressionPreset.Format format()` | – | – | – | – |
| `int levelCount()` | – | – | – | – |
| `boolean premultiplied()` | – | – | – | – |
| `byte[] ktx2()` | – | – | – | – |
