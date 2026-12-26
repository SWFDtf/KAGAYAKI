# `de.swfdtf.graphics`: StyledTextLayout.TypewriterController bis TlsfAllocator

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `TextTagParser`

```text
final class TextTagParser
```

Parser for KAGAYAKI Visual Novel rich text strings supporting `[variable]` interpolation, escaped `[[` / &#123;&#123; sequences, inline formatting/metric tags, flow-control cues, Furigana ( &#123;rb&#125;/&#123;rt&#125; ), inline images ( &#123;image=...&#125; ), hyperlinks ( &#123;a=...&#125; ), and real-time text shader tags ( &#123;wave&#125; , &#123;jitter&#125; / &#123;shake&#125; , &#123;gradient=...&#125; ).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OBJECT_REPLACEMENT_CHAR` | `char` | `￼` | Unicode Object Replacement Character inserted into `ParsedRichText#plainText()` at the character position of each `{image=...}` inline image span. |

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

## `TextureManager`

```text
final class TextureManager
```

Pure LWJGL / STB texture loader, CPU image codec helper, procedural fallback generator, and canonical-path GPU texture cache. Decodes images via `STBImage`, converts straight RGBA8 pixels to premultiplied RGBA8, and uploads them to OpenGL 2D textures. Missing or corrupt assets never crash the engine: a structured warning is logged through `EngineLogger` and a cached magenta/dark-purple diagonal-hatched fallback `Texture` (`Texture#isFallback()``== true`) is returned instead.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FALLBACK_WIDTH` | `int` | `128` | Default width in pixels for the generated missing-asset fallback texture. |
| `DEFAULT_FALLBACK_HEIGHT` | `int` | `128` | Default height in pixels for the generated missing-asset fallback texture. |
| `DEFAULT_MEMORY_BUDGET_BYTES` | `long` | `536870912` | Default texture VRAM budget in bytes (512 MiB). |
| `DEFAULT_MAX_UPLOADS_PER_FRAME` | `int` | `2` | Default cap on deferred texture uploads per frame to prevent GPU stalls. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureManager()` | Creates a `TextureManager` with an internal default `EngineLogger` and no asset root. | – | – |
| `TextureManager(EngineLogger logger)` | Creates a `TextureManager` logging warnings to `logger` with no asset root. | `logger`: structured engine logger (must not be `null`) | – |
| `TextureManager(Path assetRoot)` | Creates a `TextureManager` with an internal default `EngineLogger` and base asset root. | `assetRoot`: optional root directory used to resolve relative asset paths (may be `null`) | – |
| `TextureManager(EngineLogger logger, Path assetRoot)` | Creates a `TextureManager` with an explicit `EngineLogger` and optional base asset root. | `logger`: structured engine logger (must not be `null`)<br>`assetRoot`: optional root directory for resolving relative paths (may be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] generateMissingAssetRgba(int width, int height)` | Generates a crisp magenta (`#FF00FF`) and dark-purple (`#1A0A1E`) diagonal-hatched warning frame with a solid 2-pixel magenta border in tightly packed RGBA8 format. All pixels are fully opaque (`A = 255`), making the generated buffer valid as both straight and premultiplied RGBA8. | `width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`) | tightly packed top-to-bottom RGBA8 pixel array of length `4 * width * height` | `IllegalArgumentException`: if `width <= 0` or `height <= 0` |
| `static void writePng(Path destination, int width, int height, byte[] straightRgba)` | Writes straight RGBA8 pixel bytes to a PNG file via `STBImageWrite#stbi_write_png`, automatically creating missing parent directories. | `destination`: target PNG file path (must not be `null`)<br>`width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`)<br>`straightRgba`: tightly packed top-to-bottom straight RGBA8 bytes (`4 * width * height`) | – | `IllegalArgumentException`: if dimensions are non-positive or byte array length mismatches<br>`UncheckedIOException`: if parent directory creation fails<br>`IllegalStateException`: if `stbi_write_png` fails to encode or write the file |
| `static byte[] readImageFileRgba(Path path, int[] outSize)` | Decodes an image file (PNG, JPG, BMP, TGA, etc.) on the CPU into straight RGBA8 bytes using `STBImage#stbi_load_from_memory`. | `path`: source image path (must not be `null`)<br>`outSize`: optional array of length `>= 2` receiving `[width, height]` (may be `null`) | tightly packed top-to-bottom straight RGBA8 byte array | `IllegalArgumentException`: if `outSize != null && outSize.length < 2`<br>`UncheckedIOException`: if the file cannot be read<br>`IllegalStateException`: if the file is empty or cannot be decoded by `STBImage` |
| `static byte[] decodeImageBytesRgba(byte[] fileBytes, int[] outSize, String sourceName)` | Decodes in-memory image bytes (PNG, JPEG, BMP, TGA, or lossless WebP) into straight RGBA8. | `fileBytes`: encoded image bytes (must not be `null` or empty)<br>`outSize`: optional array of length `>= 2` receiving `[width, height]`<br>`sourceName`: logical source name for error diagnostics | straight RGBA8 pixel bytes | – |
| `void setPathOverlay(UnaryOperator<Path> pathOverlay)` | Sets a redirection for resolved asset paths, e.g. the mod overlay (`#5844`). Redirected files get their own cache entry, so switching the overlay takes effect on the next load. | `pathOverlay`: redirection of absolute paths, or `null` to remove it | – | – |
| `void setResourceProvider(ResourceProvider resourceProvider)` | Attaches an optional `ResourceProvider` fallback for loading textures directly from packed `.vpak` archives when loose files are absent on disk. | `resourceProvider`: resource provider instance (may be `null`) | – | – |
| `boolean isPackaged(String relativePath)` | Liefert, ob das Spielpaket (`.vpak` oder JAR) die Datei enthält. | `relativePath`: Pfad relativ zum Projekt | `true`, wenn ein Paket angebunden ist und die Datei kennt | – |
| `Texture loadTexture(String assetPath)` | Loads (or retrieves from cache) a premultiplied OpenGL `Texture` from an asset path string. Relative paths are resolved against `getAssetRoot()` when set. Missing, unreadable, or corrupt assets log a structured warning via `EngineLogger` and return the cached fallback texture (`Texture#isFallback()``== true`). | `assetPath`: path or asset key relative to `getAssetRoot()` or absolute | cached or newly uploaded `Texture`, or the cached fallback texture on failure | – |
| `Texture loadTexture(Path path)` | Loads (or retrieves from cache) a premultiplied OpenGL `Texture` from a filesystem `Path`. Missing, unreadable, or corrupt files log a structured warning via `EngineLogger` and return the cached fallback texture (`Texture#isFallback()``== true`). | `path`: filesystem path to the image asset | cached or newly uploaded `Texture`, or the cached fallback texture on failure | – |
| `void setMaxTextureDimension(int maxTextureDimension)` | Begrenzt die Kantenlänge neu geladener Dateitexturen (`#5581`); die logische Größe bleibt erhalten. | `maxTextureDimension`: größte Kantenlänge in Pixeln, mindestens `1` | – | – |
| `Texture getOrCreateFallbackTexture()` | Returns the cached fallback `Texture`, creating and uploading it on first demand. | – | cached fallback `Texture` with `Texture#isFallback()``== true` | – |
| `Texture getCached(String assetPath)` | Looks up a previously loaded texture in the cache without loading from disk. | `assetPath`: asset path string | cached `Texture`, or `null` if not cached or invalid path | – |
| `Texture getCached(Path path)` | Looks up a previously loaded texture in the cache without loading from disk. | `path`: filesystem path | cached `Texture`, or `null` if not cached | – |
| `int getCacheSize()` | Returns the number of non-fallback textures currently stored in the cache. | – | number of non-fallback textures currently stored in the cache | – |
| `Path getAssetRoot()` | Returns the configured base asset directory for relative path resolution. | – | configured base asset directory for relative path resolution, or `null` | – |
| `void setAssetRoot(Path assetRoot)` | Updates the base asset directory used when resolving relative paths. | `assetRoot`: root directory, or `null` to resolve relative to working directory | – | – |
| `EngineLogger getLogger()` | Returns the logger used for missing or corrupt texture warnings. | – | logger used for missing/corrupt texture warnings | – |
| `void clearCache()` | Disposes all cached textures (including the cached fallback texture) and clears the cache. | – | – | – |
| `void dispose()` | Disposes all OpenGL textures managed by this `TextureManager` and stops preload worker threads. Safe to call multiple times. | – | – | – |
| `CompletableFuture<Boolean> preloadAsync(String assetPath)` | Queues an asset path for asynchronous CPU image decoding on a background worker thread. Missing, invalid, or corrupt assets never throw uncaught exceptions; failures log a structured warning and resolve the returned future to `false`. | `assetPath`: relative or absolute asset path string | future completing with `true` if decoded or already cached, `false` on error | – |
| `CompletableFuture<Boolean> preloadAsync(Path path)` | Queues a filesystem image path for asynchronous CPU image decoding on a background worker thread. | `path`: image path to decode into the CPU preload cache | future completing with `true` if decoded or already cached, `false` on error | – |
| `CompletableFuture<Integer> preloadAllAsync(Collection<Path> paths)` | Queues multiple image paths concurrently on worker threads and returns a future resolving to the number of successfully decoded images. | `paths`: collection of image paths to preload | future completing with count of successfully preloaded images | – |
| `boolean isPreloaded(String assetPath)` | Returns whether an asset path currently has a CPU-decoded image ready in the preload cache. | `assetPath`: asset path string | `true` if decoded in the CPU preload cache | – |
| `boolean isPreloaded(Path path)` | Returns whether `path` currently has a CPU-decoded image ready in the preload cache. | `path`: image path | `true` if decoded in the CPU preload cache | – |
| `int getPreloadedCount()` | Returns the number of CPU-decoded images waiting in the preload cache. | – | number of preloaded CPU images | – |
| `int uploadPreloadedTextures()` | Uploads up to `Integer#MAX_VALUE` CPU-preloaded images to OpenGL on the active render thread and caches the resulting GPU `Texture` handles. | – | number of newly uploaded OpenGL textures | – |
| `int uploadPreloadedTextures(int maxUploadsPerFrame)` | Uploads at most `maxUploadsPerFrame` CPU-preloaded images to OpenGL on the active render thread, keeping per-frame upload stalls bounded during fast gallery/CG scrolling. | `maxUploadsPerFrame`: maximum textures to upload in this call (`>= 0`) | number of newly uploaded OpenGL textures | – |
| `void setMaxMemoryBudgetBytes(long maxMemoryBudgetBytes)` | Sets the maximum LRU VRAM memory budget in bytes (`<= 0` disables automatic eviction). Immediately evicts least-recently-used unpinned entries if current usage exceeds the budget. | `maxMemoryBudgetBytes`: target memory ceiling in bytes | – | – |
| `long getMaxMemoryBudgetBytes()` | Returns the configured LRU VRAM memory budget in bytes. | – | memory budget in bytes (`0` means unbounded) | – |
| `long getCurrentMemoryBytes()` | Computes total estimated RGBA8 VRAM footprint across all live cached textures. | – | estimated bytes held in texture cache | – |
| `void pinPersistent(String assetPath)` | Pins an asset key in the unified persistent texture registry so scene transitions and LRU eviction never unload shared UI frames or recurring character base textures. | `assetPath`: asset path or canonical cache key | – | – |
| `void unpinPersistent(String assetPath)` | Unpins a previously pinned persistent texture key. | `assetPath`: asset path or canonical cache key | – | – |
| `boolean isPersistentPinned(String assetPath)` | Returns whether an asset key is pinned in the persistent registry or present live in the cache. | `assetPath`: asset path | `true` if pinned persistently | – |
| `void putCachedTexture(String cacheKey, Texture texture)` | Registers or updates a texture directly under `cacheKey` (useful for testing or shared runtime atlases) and enforces the LRU memory budget. | `cacheKey`: unique lookup key<br>`texture`: texture handle | – | – |
| `int clearTransientSceneTextures()` | Evicts non-pinned scene textures while preserving persistent pinned textures on scene changes. | – | number of evicted textures | – |
| `int evictToBudget()` | Evicts least-recently-used unpinned textures until total cache bytes fit within `maxMemoryBudgetBytes`. | – | number of evicted entries | – |
| `boolean isCacheHit(String assetPath)` | Returns whether an asset currently resolves as an active cache hit (or pinned lookup). | `assetPath`: asset path string | `true` if present and non-disposed in cache | – |
| `void setDefaultSamplingMode(Texture.SamplingMode samplingMode)` | Sets the default `Texture.SamplingMode` applied to newly loaded textures. | `samplingMode`: sampling mode (must not be `null`) | – | – |
| `Texture.SamplingMode getDefaultSamplingMode()` | Returns the default `Texture.SamplingMode`. | – | default `Texture.SamplingMode` | – |
| `long getCacheHitCount()` | Returns total texture cache hits recorded. | – | cache hit count | – |
| `long getCacheMissCount()` | Returns total texture cache misses recorded. | – | cache miss count | – |

## `TextureManager.DecodedImage`

```text
static final record TextureManager.DecodedImage
```

CPU-decoded image payload produced asynchronously during asset preloading.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | image width in pixels (`> 0`) |
| `height` | `int` | image height in pixels (`> 0`) |
| `straightRgba` | `byte[]` | tightly packed top-to-bottom straight RGBA8 pixel bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DecodedImage(int width, int height, byte[] straightRgba)` | Validates dimensions and copies pixel bytes defensively. | `width`<br>`height`<br>`straightRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] straightRgba()` | Returns a defensive copy of the straight RGBA8 pixel bytes. | – | cloned RGBA8 byte array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `ThetaStarPathfinder2D`

```text
final class ThetaStarPathfinder2D
```

Any-Angle-Pfadsuche Theta\* und Lazy-Theta\* auf `GridMap`-Navigationsgittern (`#1139`). Sichtlinien laufen zwischen Kachelmittelpunkten und dürfen Ecken blockierter Kacheln nicht schneiden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean lineOfSight(GridPathfinder2D.GridMap grid, GridPathfinder2D.GridCell a, GridPathfinder2D.GridCell b)` | Prüft die Sichtlinie zwischen zwei Kachelmittelpunkten (alle berührten Kacheln müssen frei sein). | `grid`: Gitter<br>`a`: Start<br>`b`: Ende | `true` bei freier Sicht | – |
| `static List<GridPathfinder2D.GridCell> findPath(GridPathfinder2D.GridMap grid, GridPathfinder2D.GridCell start, GridPathfinder2D.GridCell goal, boolean lazy)` | Sucht einen Pfad beliebiger Richtung. | `grid`: Gitter<br>`start`: Start<br>`goal`: Ziel<br>`lazy`: `true` für Lazy-Theta\* (Sichtprüfung erst beim Expandieren) | Knickpunkte einschließlich Start und Ziel, leer wenn unerreichbar | – |

## `TiledMeshSprite`

```text
final class TiledMeshSprite
```

9-Slice als ein einziges Vertex-Mesh: skalierte Ecken, gekachelte Ränder, elastisches Inneres (`#1487`). Ränder werden mit konstanter Texeldichte wiederholt; die letzte Kachel wird per UV beschnitten statt gestaucht. Jede Kachel ist ein eigenes Quad (kein `GL_REPEAT`, damit Atlas-Texturen funktionieren). Vertices liegen als `x, y, u, v` vor, je Quad vier Ecken (im Uhrzeigersinn ab links oben).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiledMeshSprite(int texWidth, int texHeight, int left, int top, int right, int bottom, float scale)` | Erzeugt das Sprite. | `texWidth`: Texturbreite in Texeln<br>`texHeight`: Texturhöhe in Texeln<br>`left`: linker Rand in Texeln<br>`top`: oberer Rand in Texeln<br>`right`: rechter Rand in Texeln<br>`bottom`: unterer Rand in Texeln<br>`scale`: Pixel je Texel für Ecken und Ränder | `IllegalArgumentException`: wenn kein Mittelbereich bleibt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TiledMeshSprite.Mesh build(float width, float height)` | Baut das Mesh für die Zielgröße. | `width`: Zielbreite in Pixeln (mindestens beide Ränder)<br>`height`: Zielhöhe in Pixeln | Mesh | `IllegalArgumentException`: wenn die Größe kleiner als die Ränder ist |

## `TiledMeshSprite.Mesh`

```text
static final record TiledMeshSprite.Mesh
```

Fertiges Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | `x, y, u, v` je Vertex |
| `indices` | `int[]` | Dreiecksindizes |
| `repeatsX` | `int` | Anzahl Kacheln (inklusive angeschnittener) je waagerechtem Rand |
| `repeatsY` | `int` | Anzahl Kacheln je senkrechtem Rand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] vertices, int[] indices, int repeatsX, int repeatsY)` | – | `vertices`<br>`indices`<br>`repeatsX`<br>`repeatsY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `int repeatsX()` | – | – | – | – |
| `int repeatsY()` | – | – | – | – |

## `TilemapChunkMeshBaker`

```text
final class TilemapChunkMeshBaker
```

Tilemap-Chunk-Mesh-Baker mit Greedy-Quad-Merging (`#3831`). Wandelt einen statischen Tile-Chunk (`columns × rows` Tile-IDs, `EMPTY` = leer) in einen optimierten Vertex-/Index-Puffer um. `greedyMerge` fasst benachbarte Tiles mit identischer ID zu möglichst wenigen Rechtecken zusammen (zeilenweise Läufe, dann nach unten erweitert); jedes Rechteck wird zu genau einem Quad. Weil ein verschmolzenes Quad mehrere Atlas-Tiles überdeckt, trägt jeder Vertex lokale Wiederholungs- koordinaten (`0..w`, `0..h`); der Fragment-Shader (`FRAGMENT_SHADER_GLSL`) bildet `fract(local)` auf das Atlas-Tile ab. Texture-Bleeding: Die gebackene UV-Box jedes Quads ist an allen Seiten um ein halbes Texel nach innen versetzt (Half-Texel-Inset); der Shader klemmt die Abtastposition darauf, sodass auch bei bilinearer Filterung und Subpixel-Kamerabewegung nie Texel des Nachbar-Tiles im Atlas gemischt werden. Alle Quad-Ecken liegen auf ganzzahligen Tile-Koordinaten; gemeinsame Kanten (auch T-Verbindungen zwischen unterschiedlich großen Quads) sind achsparallel und bitgleich, daher entstehen bei der Rasterisierung keine Nähte. Vertex-Layout (`FLOATS_PER_VERTEX` Floats): `x, y` (Chunk-Raum, Tile-Einheiten mal `tileSize`), `localU, localV` (Wiederholungen), `u0, v0, u1, v1` (UV-Box des Tiles mit Inset). Die `v`-Achse läuft wie die Zeilen der hochgeladenen Atlas-Daten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY` | `int` | `-1` | Tile-ID eines leeren Feldes. |
| `FLOATS_PER_VERTEX` | `int` | `8` | Floats je Vertex: `x, y, localU, localV, u0, v0, u1, v1`. |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aPos; layout(location = 1) in vec2 aLocal; layout(location = 2) in vec4 aRect; uniform mat4 uViewProjection; uniform vec2 uOrigin; out vec2 vLocal; flat out vec4 vRect; void main() { vLocal = aLocal; vRect = aRect; gl_Position = uViewProjection * vec4(aPos + uOrigin, 0.0, 1.0); } "` | GLSL-330-Vertex-Shader: Attribut 0 = `(x, y)`, 1 = `(localU, localV)`, 2 = UV-Box. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 vLocal; flat in vec4 vRect; uniform sampler2D uAtlas; uniform vec2 uTileUv; uniform vec2 uInsetUv; out vec4 fragColor; void main() { vec2 origin = vRect.xy - uInsetUv; vec2 uv = clamp(origin + fract(vLocal) * uTileUv, vRect.xy, vRect.zw); fragColor = texture(uAtlas, uv); } "` | GLSL-330-Fragment-Shader: wiederholt das Tile per `fract` und klemmt auf die gebackene Inset-UV-Box. `uTileUv` ist die Tile-Größe im UV-Raum, `uInsetUv` das beim Backen verwendete Inset (ein halbes Texel, bzw. `0` ohne Inset). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TilemapChunkMeshBaker.Quad> greedyMerge(int[] tiles, int columns, int rows)` | Greedy-Merging: zerlegt alle nicht leeren Felder überlappungsfrei in Rechtecke gleicher ID. | `tiles`: Tile-IDs zeilenweise (`y * columns + x`), `EMPTY` für leer<br>`columns`: Spalten<br>`rows`: Zeilen | Rechtecke in Zeilen-Reihenfolge der linken oberen Ecke | `IllegalArgumentException`: bei falscher Feldgröße |
| `static TilemapChunkMeshBaker.Mesh bake(int[] tiles, int columns, int rows, TilemapChunkMeshBaker.Atlas atlas, float tileSize, boolean merge, boolean halfTexelInset)` | Backt einen Chunk zu einem Mesh. | `tiles`: Tile-IDs zeilenweise, `EMPTY` für leer<br>`columns`: Spalten<br>`rows`: Zeilen<br>`atlas`: Atlas-Aufteilung<br>`tileSize`: Kantenlänge eines Tiles im Chunk-Raum<br>`merge`: `true` = Greedy-Merging, `false` = ein Quad je Tile (Referenz)<br>`halfTexelInset`: `true` = UV-Box um ein halbes Texel einziehen | Mesh | `IllegalArgumentException`: bei falscher Feldgröße, ungültiger Tile-ID oder `tileSize <= 0` |

## `TilemapChunkMeshBaker.Atlas`

```text
static final record TilemapChunkMeshBaker.Atlas
```

Atlas-Aufteilung: gleich große Tiles zeilenweise ohne Rand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Atlasbreite in Texeln |
| `height` | `int` | Atlashöhe in Texeln |
| `tileWidth` | `int` | Tilebreite in Texeln |
| `tileHeight` | `int` | Tilehöhe in Texeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Atlas(int width, int height, int tileWidth, int tileHeight)` | Prüft die Maße. | `width`<br>`height`<br>`tileWidth`<br>`tileHeight` | `IllegalArgumentException`: wenn ein Maß nicht positiv ist oder der Atlas kein Tile fasst |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int columns()` | Tiles je Atlaszeile. | – | Spaltenzahl | – |
| `int rows()` | Tiles je Atlasspalte. | – | Zeilenzahl | – |
| `float[] uvBox(int tile, boolean halfTexelIn)` | UV-Box eines Tiles. | `tile`: Tile-ID (zeilenweise im Atlas)<br>`halfTexelIn`: `true` = an allen Seiten ein halbes Texel nach innen versetzt | `{u0, v0, u1, v1}` | `IllegalArgumentException`: wenn die ID außerhalb des Atlas liegt |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int tileWidth()` | – | – | – | – |
| `int tileHeight()` | – | – | – | – |

## `TilemapChunkMeshBaker.Mesh`

```text
static final record TilemapChunkMeshBaker.Mesh
```

Gebackenes Chunk-Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | Vertexdaten (`FLOATS_PER_VERTEX` Floats je Vertex, 4 Vertices je Quad) |
| `indices` | `int[]` | Dreiecksindizes (6 je Quad) |
| `quadCount` | `int` | Anzahl der Quads |
| `sourceTileCount` | `int` | Anzahl der nicht leeren Tiles der Quelle (= Quads ohne Merging) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] vertices, int[] indices, int quadCount, int sourceTileCount)` | – | `vertices`<br>`indices`<br>`quadCount`<br>`sourceTileCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double quadReduction()` | Anteil eingesparter Quads gegenüber einem Quad je Tile. | – | Wert in `[0, 1]`; `0` bei leerem Chunk | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `int quadCount()` | – | – | – | – |
| `int sourceTileCount()` | – | – | – | – |

## `TilemapChunkMeshBaker.Quad`

```text
static final record TilemapChunkMeshBaker.Quad
```

Ein verschmolzenes Rechteck gleicher Tiles.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Spalte |
| `y` | `int` | obere Zeile |
| `width` | `int` | Breite in Tiles |
| `height` | `int` | Höhe in Tiles |
| `tile` | `int` | Tile-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quad(int x, int y, int width, int height, int tile)` | – | `x`<br>`y`<br>`width`<br>`height`<br>`tile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int tile()` | – | – | – | – |

## `TileMotionBlurPass`

```text
final class TileMotionBlurPass implements AutoCloseable
```

Bewegungsunschärfe für Kamera und Objekte mit Velocity-Tile-Nachbarschaft (`#1691`). Geschwindigkeit ist wie beim TAA-Velocity-Buffer `aktuell − vorher` in Pixeln (RG, Float). Die Gewichtung folgt McGuire: Ein Vordergrundpixel trägt nur so weit bei, wie seine eigene Bewegung reicht, daher blutet scharfer Vordergrund nicht in einen bewegten Hintergrund.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TILE` | `int` | `16` | Kachelgröße und größte Unschärfelänge in Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileMotionBlurPass(int width, int height)` | Legt die Kacheltextur an. | `width`: Bildbreite<br>`height`: Bildhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] cameraVelocity(Matrix4f previous, Matrix4f current, float x, float y, float z, int width, int height)` | Kamerabedingte Geschwindigkeit eines ruhenden Weltpunkts in Pixeln (`aktuell − vorher`). | `previous`: Kameramatrix des Vorframes<br>`current`: aktuelle Kameramatrix<br>`x`: Welt X<br>`y`: Welt Y<br>`z`: Welt Z<br>`width`: Bildbreite<br>`height`: Bildhöhe | Geschwindigkeit | – |
| `void render(int colorTexture, int velocityTexture, int linearDepthTexture, int targetFbo)` | Rendert die Bewegungsunschärfe. | `colorTexture`: Szene<br>`velocityTexture`: Geschwindigkeit in Pixeln (RG, Float)<br>`linearDepthTexture`: Distanz (R, Float)<br>`targetFbo`: Ziel | – | – |
| `void close()` | – | – | – | – |

## `TiltShiftDofPass`

```text
final class TiltShiftDofPass
```

Tilt-Shift-Miniatureffekt (#1570), CPU-Referenz. Eine schräge Schärfeebene wird als Band um eine Gerade durch den Fokuspunkt definiert. Der Unschärferadius wächst linear mit dem Abstand zum Band und ist innerhalb des Bandes null. Zusätzlich wird die Sättigung angehoben, damit die Diorama-Optik entsteht. Fokuspunkt, Winkel und Bandbreite lassen sich zur Laufzeit verschieben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiltShiftDofPass(int width, int height, int maxRadius)` | Erzeugt den Pass mit einem Fokusband in der Bildmitte und horizontaler Ausrichtung. | `width`: Bildbreite<br>`height`: Bildhöhe<br>`maxRadius`: maximaler Unschärferadius in Pixeln (0 bis 16) | `IllegalArgumentException`: bei ungültigen Maßen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setFocus(double centerX, double centerY, double angleRadians, double bandHalfWidth)` | Legt das scharfe Band fest. | `centerX`: x-Koordinate des Fokuspunkts in Pixeln<br>`centerY`: y-Koordinate des Fokuspunkts in Pixeln<br>`angleRadians`: Neigung der Fokuslinie in Radiant, 0 ist horizontal<br>`bandHalfWidth`: halbe Breite des scharfen Bandes in Pixeln (mindestens 0) | – | `IllegalArgumentException`: bei nicht-endlichen Werten oder negativer Bandbreite |
| `void setSaturation(double factor)` | Legt die Sättigungsverstärkung fest. 1 lässt die Farben unverändert. | `factor`: Faktor im Bereich 0 bis 2 | – | `IllegalArgumentException`: bei Werten außerhalb des Bereichs |
| `double blurRadiusAt(int x, int y)` | Unschärferadius an einer Pixelposition. | `x`: Pixel-x<br>`y`: Pixel-y | Radius in Pixeln von 0 bis `maxRadius` | – |
| `int[] apply(int[] argb)` | Wendet Unschärfe und Sättigung auf ein Bild an. | `argb`: Eingabepixel als ARGB, Länge `width * height` | verarbeitetes Bild gleicher Größe | `IllegalArgumentException`: bei falscher Pixelanzahl |

## `TiltShiftProfile`

```text
final record TiltShiftProfile
```

Stufenlos einstellbares Tilt-Shift-Profil (`#1764`): Fokusband-Winkel, Bandbreite und Sättigungs-Boost. Alle Werte sind kontinuierlich; `lerp(TiltShiftProfile, double)` interpoliert zwischen zwei Profilen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `angleRadians` | `double` | Winkel der Fokuslinie im Bildschirmraum (Bogenmaß, beliebig, wird nicht geklemmt) |
| `bandHalfWidth` | `double` | halbe Breite des scharfen Bandes in Pixeln, geklemmt auf `[MIN_BAND, MAX_BAND]` |
| `saturation` | `double` | Sättigungsfaktor, geklemmt auf `[MIN_SATURATION, MAX_SATURATION]` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_BAND` | `double` | `0.5` | Kleinste zulässige halbe Bandbreite in Pixeln. |
| `MAX_BAND` | `double` | `512.0` | Größte zulässige halbe Bandbreite in Pixeln. |
| `MIN_SATURATION` | `double` | `0.0` | Kleinster zulässiger Sättigungsfaktor (0 = Graustufen). |
| `MAX_SATURATION` | `double` | `3.0` | Größter zulässiger Sättigungsfaktor. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiltShiftProfile(double angleRadians, double bandHalfWidth, double saturation)` | Erzeugt ein Profil und klemmt Bandbreite und Sättigung auf ihre Grenzen. | `angleRadians`<br>`bandHalfWidth`<br>`saturation` | `IllegalArgumentException`: wenn ein Wert nicht endlich ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TiltShiftProfile lerp(TiltShiftProfile other, double t)` | Interpoliert linear zwischen zwei Profilen; `t` wird auf `[0, 1]` geklemmt. | `other`: Zielprofil für `t = 1`<br>`t`: Interpolationsfaktor | interpoliertes Profil | `IllegalArgumentException`: wenn `t` nicht endlich ist |
| `void applyTo(TiltShiftDofPass pass, double centerX, double centerY)` | Schreibt dieses Profil in einen Tilt-Shift-Pass. | `pass`: Ziel-Pass<br>`centerX`: Fokuszentrum X in Pixeln<br>`centerY`: Fokuszentrum Y in Pixeln | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double angleRadians()` | – | – | – | – |
| `double bandHalfWidth()` | – | – | – | – |
| `double saturation()` | – | – | – | – |

## `TimelineFrameScheduler`

```text
final class TimelineFrameScheduler implements AutoCloseable
```

Frame-Scheduler auf Timeline-Semaphoren (`#4624`). Ersetzt Fences pro Frame durch je eine monoton steigende `TimelineSemaphore` pro Queue: Frame `n` signalisiert auf der Grafik-Queue den Wert `n`; bevor die CPU den Frame-Slot `n mod F` wieder beschreibt, wartet sie auf `n − F` (F = Frames-in-Flight). Asynchrone Uploads laufen auf der Transfer-Queue und signalisieren deren Timeline; ein Frame, der Uploads verbraucht, wartet in seinem `SubmitInfo2` (Sync2-Stage-Mask `PipelineStage#VERTEX_INPUT` | `PipelineStage#FRAGMENT_SHADER`) auf den höchsten Upload-Wert — ohne CPU-Blockade. Die Queues sind über die SPI `GpuQueue` angebunden (`vkQueueSubmit2`); mitgeliefert wird die headless `SimulatedQueue`, die Submits in Reihenfolge auf einem eigenen Thread ausführt. Alle Zugriffe auf Frame-Slots und Uploads werden dem `SynchronizationValidator` gemeldet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineFrameScheduler(int framesInFlight, TimelineFrameScheduler.GpuQueue graphics, TimelineFrameScheduler.GpuQueue transfer, SynchronizationValidator validator)` | Erzeugt den Scheduler. | `framesInFlight`: Frames-in-Flight (1..8)<br>`graphics`: Grafik-Queue<br>`transfer`: Transfer-Queue (darf gleich `graphics` sein)<br>`validator`: Synchronization-Validator | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimelineFrameScheduler.Frame beginFrame()` | Beginnt Frame `n`: wartet (nur falls nötig) auf Timeline-Wert `n − F` und beschreibt danach den Frame-Slot von der CPU aus. | – | Frame | `IllegalStateException`: wenn der vorige Frame nicht abgeschickt wurde |
| `long uploadAsync(Runnable copyCommands)` | Startet einen asynchronen Upload auf der Transfer-Queue; der nächste `submitFrame` wartet GPU-seitig darauf. | `copyCommands`: Kopierbefehle | Timeline-Wert des Uploads | – |
| `void submitFrame(TimelineFrameScheduler.Frame frame, Runnable commands)` | Schickt den offenen Frame ab: wartet GPU-seitig auf seine Uploads und signalisiert Timeline-Wert `n`. | `frame`: begonnener Frame<br>`commands`: Frame-Befehle | – | `IllegalArgumentException`: wenn `frame` nicht der offene Frame ist |
| `void waitIdle()` | Wartet, bis alle abgeschickten Frames und Uploads abgeschlossen sind. | – | – | – |
| `TimelineSemaphore graphicsTimeline()` | Timeline der Grafik-Queue (Wert = zuletzt abgeschlossener Frame). | – | Semaphore | – |
| `TimelineSemaphore transferTimeline()` | Timeline der Transfer-Queue (Wert = zuletzt abgeschlossener Upload). | – | Semaphore | – |
| `int framesInFlight()` | Konfigurierte Frames-in-Flight. | – | Anzahl | – |
| `long cpuWaits()` | Anzahl der `beginFrame()`-Aufrufe, bei denen die CPU tatsächlich warten musste. | – | Anzahl | – |
| `long maxFramesInFlight()` | Höchste beobachtete Zahl gleichzeitig unfertiger Frames direkt nach einem Submit. | – | Maximum | – |
| `void close()` | Wartet auf Leerlauf; die Queues gehören dem Aufrufer. | – | – | – |

## `TimelineFrameScheduler.Frame`

```text
static final record TimelineFrameScheduler.Frame
```

Ein begonnener Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `number` | `long` | Frame-Nummer (ab 1) |
| `slot` | `int` | Frame-Slot `number mod framesInFlight` |
| `slotResource` | `String` | Name der Slot-Ressourcen im Validator |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(long number, int slot, String slotResource)` | – | `number`<br>`slot`<br>`slotResource` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long number()` | – | – | – | – |
| `int slot()` | – | – | – | – |
| `String slotResource()` | – | – | – | – |

## `TimelineFrameScheduler.GpuQueue`

```text
static interface TimelineFrameScheduler.GpuQueue extends AutoCloseable
```

Queue-SPI (`vkQueueSubmit2`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name der Queue. | – | Name | – |
| `void submit2(TimelineFrameScheduler.SubmitInfo2 submit)` | Reiht einen Submit ein; kehrt sofort zurück. | `submit`: Submit | – | – |
| `void close()` | Arbeitet alle Submits ab und gibt die Queue frei. | – | – | – |

## `TimelineFrameScheduler.PipelineStage`

```text
static final enum TimelineFrameScheduler.PipelineStage
```

Sync2-Pipeline-Stages (`VkPipelineStageFlagBits2`) als 64-Bit-Masken.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOP_OF_PIPE` | `TOP_OF_PIPE`. |
| `DRAW_INDIRECT` | `DRAW_INDIRECT`. |
| `VERTEX_INPUT` | `VERTEX_INPUT`. |
| `VERTEX_SHADER` | `VERTEX_SHADER`. |
| `FRAGMENT_SHADER` | `FRAGMENT_SHADER`. |
| `COLOR_ATTACHMENT_OUTPUT` | `COLOR_ATTACHMENT_OUTPUT`. |
| `COMPUTE_SHADER` | `COMPUTE_SHADER`. |
| `ALL_COMMANDS` | `ALL_COMMANDS`. |
| `COPY` | `COPY` (Sync2-spezifisch). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineFrameScheduler.PipelineStage[] values()` | – | – | – | – |
| `static TimelineFrameScheduler.PipelineStage valueOf(String name)` | – | `name` | – | – |
| `long mask()` | Bitmaske der Stage. | – | Maske | – |

## `TimelineFrameScheduler.SemaphoreSubmitInfo`

```text
static final record TimelineFrameScheduler.SemaphoreSubmitInfo
```

Semaphore-Operation eines Submits (`VkSemaphoreSubmitInfo`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `semaphore` | `TimelineSemaphore` | Timeline-Semaphore |
| `value` | `long` | Wert |
| `stageMask` | `long` | Sync2-Stage-Mask |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SemaphoreSubmitInfo(TimelineSemaphore semaphore, long value, long stageMask)` | – | `semaphore`<br>`value`<br>`stageMask` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TimelineSemaphore semaphore()` | – | – | – | – |
| `long value()` | – | – | – | – |
| `long stageMask()` | – | – | – | – |

## `TimelineFrameScheduler.SimulatedQueue`

```text
static final class TimelineFrameScheduler.SimulatedQueue implements TimelineFrameScheduler.GpuQueue
```

Headless Queue: führt Submits in Reihenfolge auf einem eigenen Daemon-Thread aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedQueue(String name)` | Startet die Queue. | `name`: Name | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | – | – | – | – |
| `void submit2(TimelineFrameScheduler.SubmitInfo2 submit)` | – | `submit` | – | – |
| `Throwable failure()` | Erster in einem Submit aufgetretener Fehler. | – | Fehler oder `null` | – |
| `void close()` | – | – | – | – |

## `TimelineFrameScheduler.SubmitInfo2`

```text
static final record TimelineFrameScheduler.SubmitInfo2
```

Submit (`VkSubmitInfo2`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `waits` | `List<TimelineFrameScheduler.SemaphoreSubmitInfo>` | Wartebedingungen |
| `commands` | `Runnable` | aufgezeichnete Befehle (headless als Callback) |
| `signals` | `List<TimelineFrameScheduler.SemaphoreSubmitInfo>` | Signale nach Abschluss |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubmitInfo2(List<TimelineFrameScheduler.SemaphoreSubmitInfo> waits, Runnable commands, List<TimelineFrameScheduler.SemaphoreSubmitInfo> signals)` | Kopiert die Listen. | `waits`: Wartebedingungen<br>`commands`: Befehle<br>`signals`: Signale | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TimelineFrameScheduler.SemaphoreSubmitInfo> waits()` | – | – | – | – |
| `Runnable commands()` | – | – | – | – |
| `List<TimelineFrameScheduler.SemaphoreSubmitInfo> signals()` | – | – | – | – |

## `TimelineSemaphore`

```text
final class TimelineSemaphore
```

Timeline-Semaphore mit monoton steigendem 64-Bit-Zähler (`VK_SEMAPHORE_TYPE_TIMELINE`, `#4624`). Headless Referenz für die Semantik von `vkSignalSemaphore`/`vkWaitSemaphores`: ein Signal muss den Wert echt erhöhen, Warten blockiert, bis der Zähler mindestens den Zielwert erreicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineSemaphore(String name, long initialValue)` | Erzeugt eine Semaphore. | `name`: Name (Diagnose)<br>`initialValue`: Startwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name der Semaphore. | – | Name | – |
| `long value()` | Aktueller Zählerstand (`vkGetSemaphoreCounterValue`). | – | Wert | – |
| `void signal(long newValue)` | Setzt den Zähler (`vkSignalSemaphore` bzw. Signal-Operation einer Queue). | `newValue`: neuer Wert (muss größer als der aktuelle sein) | – | `IllegalStateException`: wenn der Wert nicht steigt (`VUID-VkSemaphoreSignalInfo-value-03258`) |
| `boolean await(long target)` | Wartet, bis der Zähler mindestens `target` erreicht (`vkWaitSemaphores` ohne Timeout). | `target`: Zielwert | `true`, wenn tatsächlich gewartet werden musste | – |
| `String toString()` | – | – | – | – |

## `TimeScrubCursor`

```text
final class TimeScrubCursor
```

Zeit-Cursor für Spline-Scrubbing (Ziel `#1189`). Die Zeit wird als ganzzahliger Tick-Zähler gehalten. Objektkoordinaten sind eine reine Funktion der Zeit (`Trajectory`) und werden nie integriert; Vorwärts- und Rückwärtsspulen verändern daher nur den Zähler. Gleiche Ticks liefern bitgleiche Koordinaten, unabhängig vom Spulweg.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimeScrubCursor(int ticksPerSecond)` | Erzeugt einen Cursor bei Zeit 0. | `ticksPerSecond`: Auflösung der Zeit in Ticks pro Sekunde, muss größer als 0 sein | `IllegalArgumentException`: wenn `ticksPerSecond` nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long tick()` | Liefert den aktuellen Tick-Zähler. | – | Tick-Zähler, nie negativ | – |
| `double time()` | Liefert die aktuelle Zeit in Sekunden. | – | Zeit als `tick / ticksPerSecond` | – |
| `void seek(double t)` | Springt auf die Zeit `t`, auf den nächsten Tick gerundet; negative Zeiten werden auf 0 geklemmt. | `t`: Zeit in Sekunden | – | – |
| `void step(long deltaTicks)` | Verschiebt den Cursor um ganze Ticks; negative Werte spulen zurück, das Ergebnis wird auf 0 geklemmt. | `deltaTicks`: Tick-Anzahl, Vorzeichen bestimmt die Richtung | – | – |
| `void evaluate(TimeScrubCursor.Trajectory trajectory, double[] out)` | Wertet die Zeitfunktion an der aktuellen Cursor-Zeit aus. | `trajectory`: Zeitfunktion des Objekts<br>`out`: Ziel mit mindestens zwei Elementen | – | – |

## `TimeScrubCursor.Trajectory`

```text
static interface TimeScrubCursor.Trajectory
```

Zeitfunktion eines Objekts (Plattform, Projektil, Aufzug).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void at(double t, double[] out)` | Schreibt die Weltkoordinaten zur Zeit `t` in `out`. | `t`: Zeit in Sekunden<br>`out`: Ziel mit mindestens zwei Elementen: `out[0]` = x, `out[1]` = y | – | – |

## `TlsfAllocator`

```text
final class TlsfAllocator
```

Two-Level-Segregated-Fit-Suballokator über einen linearen Adressbereich (`#4625`). Freie Blöcke liegen in `64 × 16` Freilisten (erste Ebene: Zweierpotenz, zweite Ebene: 16 lineare Unterteilungen); zwei Bitmaps finden die passende nicht leere Liste mit `numberOfTrailingZeros` in O(1). Gesucht wird „good fit“ (Anfrage auf die nächste Listengrenze aufgerundet), freigegebene Blöcke verschmelzen sofort mit freien physischen Nachbarn. Blockdaten stehen in parallelen Arrays, Block-IDs werden recycelt — im eingeschwungenen Zustand ist der Allokator allokationsfrei.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TlsfAllocator(long capacity, long granularity)` | Erzeugt einen Allokator über `[0, capacity)`. | `capacity`: Größe in Bytes (Vielfaches von `granularity`)<br>`granularity`: Mindestgröße/-ausrichtung jedes Blocks (Zweierpotenz ≥ 16) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int allocate(long size, long alignment)` | Belegt einen Block. | `size`: Größe in Bytes (&gt; 0, wird auf die Granularität aufgerundet)<br>`alignment`: Ausrichtung (Zweierpotenz) | Block-ID oder `-1`, wenn kein passender freier Block existiert | `IllegalArgumentException`: bei `size <= 0` oder ungültiger Ausrichtung |
| `void free(int block)` | Gibt einen Block frei und verschmilzt ihn mit freien Nachbarn. | `block`: Block-ID aus `allocate` | – | `IllegalArgumentException`: bei unbekanntem oder bereits freiem Block |
| `long offset(int block)` | Offset eines belegten Blocks. | `block`: Block-ID | Offset in Bytes | – |
| `long size(int block)` | Größe eines Blocks (aufgerundet). | `block`: Block-ID | Größe in Bytes | – |
| `long capacity()` | Gesamtgröße. | – | Bytes | – |
| `long freeBytes()` | Freie Bytes. | – | Bytes | – |
| `long usedBytes()` | Belegte Bytes. | – | Bytes | – |
| `long requestedBytes()` | Summe der ursprünglich angefragten Bytes aller lebenden Allokationen (ohne Rundung/Ausrichtung). | – | Bytes | – |
| `int liveAllocations()` | Anzahl lebender Allokationen. | – | Anzahl | – |
| `long largestFreeBlock()` | Größter freier Block. | – | Bytes (`0`, wenn voll) | – |
| `long spanBytes()` | Belegte Spanne: Ende des höchsten belegten Blocks (alles darüber ist ein zusammenhängender freier Rest). | – | Bytes | – |
| `double spanWaste()` | Verschnitt innerhalb der belegten Spanne `1 − belegte Bytes / Spanne` (Fragmentierungsmaß nach Masmano et al., TLSF). | – | Anteil `0..1` (`0` ohne Belegung) | – |
| `double fragmentation()` | Externe Fragmentierung `1 − größter freier Block / freie Bytes`. | – | Anteil `0..1` (`0` ohne freien Speicher) | – |
