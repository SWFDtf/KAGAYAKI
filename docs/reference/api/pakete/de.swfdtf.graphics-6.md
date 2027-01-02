# `de.swfdtf.graphics`: GraphicsQualityAndFramingServices.TransitionConvergenceVerifier bis LayeredImage.LayerRenderInfo

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `GraphicsQualityAndFramingServices.TransitionConvergenceVerifier`

```text
static final class GraphicsQualityAndFramingServices.TransitionConvergenceVerifier
```

Simulates `Transition` duration convergence independently of display refresh rate (e.g. 60 Hz vs 144 Hz) (`#0998`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransitionConvergenceVerifier()` | Creates a `TransitionConvergenceVerifier`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double simulateAtRate(Transition transition, int hz)` | Steps `transition` using fixed steps of `1.0 / hz` until completion (`#0998`). | `transition`: descriptor under test (must not be `null`)<br>`hz`: simulated refresh rate in Hz (`> 0`) | measured elapsed seconds until `!isActive()` | – |

## `GraphicsQualityAndFramingServices.ViewportSanitizer`

```text
static final class GraphicsQualityAndFramingServices.ViewportSanitizer
```

Guards scissor/viewport rectangles against negative dimensions and non-finite coordinates to prevent OpenGL `GL_INVALID_VALUE` errors (`#0985`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ViewportSanitizer()` | Creates a `ViewportSanitizer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f safeRect(float x, float y, float width, float height)` | Clamps negative dimensions to `0.0f` and normalizes non-finite values (`#0985`). | `x`: viewport X<br>`y`: viewport Y<br>`width`: candidate width<br>`height`: candidate height | safe non-negative `Rect2f` | – |
| `static Rect2f requireNonNegativeRect(float x, float y, float width, float height)` | Strictly rejects negative dimensions or non-finite bounds with `IllegalArgumentException`. | `x`: viewport X<br>`y`: viewport Y<br>`width`: required non-negative width<br>`height`: required non-negative height | validated `Rect2f` | – |

## `GraphicsRuntimeServices`

```text
final class GraphicsRuntimeServices
```

Cohesive suite of headless-capable 2D graphics utilities and post-processing/UI runtime helpers for KAGAYAKI: • `FramePacer` — configurable FPS cap (`30/60/120/unlimited`) and `15 FPS` idle throttle • `SoftwareRasterizer` — CPU RGBA8 rasterizer for headless screenshot &amp; UI overlap tests • `AnimatedImageDecoder` — multi-frame GIF decoder via `stbi_load_gif_from_memory` • `VectorDebugRenderer` &amp; `SpeechBubblePointer` — anti-aliased line/Bezier/bubble strips • `ColorMatrixKeyframeTimeline` — keyframed color grading transitions returning to identity • `ColorLut`, `HdrToneMapper`, `SplitViewConfig`, `SafeAreaGuides`, `AdaptiveContrastAdvisor`, `FocusVignetteController`, `ReflectionZone`, `MotionTrailTracker`, `GradientSpec`, `SoftwareCursorRenderer`, and `MaskConfig`

## `GraphicsRuntimeServices.AdaptiveContrastAdvisor`

```text
static final class GraphicsRuntimeServices.AdaptiveContrastAdvisor
```

Adaptive UI contrast advisor computing average scene luminance and suggesting higher textbox backdrop opacity in bright daylight scenes so dialogue text always remains crisp and legible.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float computeMeanLuminance(byte[] rgbaBytes)` | Computes average Rec. 709 relative luminance in `[0, 1]` from an RGBA8 framebuffer snapshot. | `rgbaBytes`: tightly packed RGBA8 pixel array | mean luminance in `[0, 1]` | – |
| `static float recommendBackdropAlpha(float sceneLuminance, float baseAlpha, float maxAlpha)` | Suggests elevated dark-panel opacity in `[baseAlpha, maxAlpha]` when scene luminance is bright. | `sceneLuminance`: mean scene luminance in `[0, 1]`<br>`baseAlpha`: default dark-mode backdrop opacity (e.g. `0.72f`)<br>`maxAlpha`: maximum boosted opacity (e.g. `0.94f`) | recommended textbox opacity | – |

## `GraphicsRuntimeServices.AnimatedImageDecoder`

```text
static final class GraphicsRuntimeServices.AnimatedImageDecoder
```

Multi-frame animated sticker / GIF image sequence holding straight RGBA8 frames and per-frame millisecond delays. Decodes GIF bytes natively via `STBImage#stbi_load_gif_from_memory`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<GraphicsRuntimeServices.AnimatedImageDecoder.AnimatedFrame> decodeGif(byte[] gifBytes)` | Decodes an animated GIF byte buffer using `STBImage.stbi_load_gif_from_memory`. | `gifBytes`: raw animated GIF file bytes | list of `AnimatedFrame`s preserving per-frame millisecond delays | – |
| `static int resolveFrameIndexAtMs(List<GraphicsRuntimeServices.AnimatedImageDecoder.AnimatedFrame> frames, long elapsedMs)` | Resolves which frame index should be displayed at elapsed playback time `elapsedMs`. | `frames`: non-empty frame sequence<br>`elapsedMs`: elapsed milliseconds (`>= 0`) | zero-based active frame index | – |

## `GraphicsRuntimeServices.AnimatedImageDecoder.AnimatedFrame`

```text
static final record GraphicsRuntimeServices.AnimatedImageDecoder.AnimatedFrame
```

Immutable single decoded animation frame with exact millisecond delay.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | frame width in pixels |
| `height` | `int` | frame height in pixels |
| `delayMs` | `int` | frame display duration in milliseconds |
| `straightRgba` | `byte[]` | tightly packed RGBA8 pixels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimatedFrame(int width, int height, int delayMs, byte[] straightRgba)` | – | `width`<br>`height`<br>`delayMs`<br>`straightRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int delayMs()` | – | – | – | – |
| `byte[] straightRgba()` | – | – | – | – |

## `GraphicsRuntimeServices.ColorLut`

```text
static final class GraphicsRuntimeServices.ColorLut
```

3D strip PNG Color Lookup Table (`NxN x N` flattened horizontal strip) for filmic grading, preserving identity mapping within `<= 1` 8-bit quantization step.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GraphicsRuntimeServices.ColorLut createIdentity(int size)` | Builds an exact neutral identity strip LUT of dimension `size^3` (e.g. `16`). | `size`: cube dimension (`>= 2 && <= 64`) | identity `ColorLut` | – |
| `int[] mapRgb(int r, int g, int b)` | Looks up transformed straight RGB `[0..255]` for an input RGB triple via nearest LUT cell. | `r`: red `[0..255]`<br>`g`: green `[0..255]`<br>`b`: blue `[0..255]` | 3-element array `[rOut, gOut, bOut]` in `[0..255]` | – |
| `int getSize()` | Returns cube dimension `N` (`width = N*N, height = N`). | – | LUT cube dimension | – |

## `GraphicsRuntimeServices.ColorMatrixKeyframeTimeline`

```text
static final class GraphicsRuntimeServices.ColorMatrixKeyframeTimeline
```

Keyframed `ColorMatrix4f` timeline (`animate color`) returning cleanly to `ColorMatrix4f#identity()` once the timed flash/desaturation effect ends.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorMatrixKeyframeTimeline()` | Creates an idle timeline initialized to `ColorMatrix4f#identity()`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startFlashToIdentity(ColorMatrix4f targetMatrix, double durationSeconds)` | Starts a flash/grade timeline surging immediately toward `targetMatrix` and returning cleanly to `ColorMatrix4f#identity()` after `durationSeconds`. | `targetMatrix`: target color matrix at effect onset/peak<br>`durationSeconds`: total effect duration in seconds | – | – |
| `void update(double dt)` | Advances the timeline by `dt` seconds. | `dt`: delta time in seconds | – | – |
| `ColorMatrix4f getCurrentMatrix()` | Returns current interpolated `ColorMatrix4f`. | – | current matrix | – |
| `boolean isActive()` | Returns whether timeline playback is still running. | – | `true` if active | – |

## `GraphicsRuntimeServices.FocusVignetteController`

```text
static final class GraphicsRuntimeServices.FocusVignetteController
```

Tracks dynamic attention-focus vignette target coupled to a speaking `SceneNode`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FocusVignetteController()` | Creates a centered idle `FocusVignetteController`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void focusOnNode(SceneNode speakerNode, float logicalW, float logicalH, float intensity)` | Updates normalized vignette focus center directly from a `SceneNode`'s stage position. | `speakerNode`: target sprite node<br>`logicalW`: logical stage width<br>`logicalH`: logical stage height<br>`intensity`: vignette strength in `[0, 1]` | – | – |
| `float getCenterX()` | Returns normalized focus X in `[0, 1]`. | – | focus X | – |
| `float getCenterY()` | Returns normalized focus Y in `[0, 1]`. | – | focus Y | – |
| `float getIntensity()` | Returns active vignette intensity in `[0, 1]`. | – | intensity | – |

## `GraphicsRuntimeServices.FramePacer`

```text
static final class GraphicsRuntimeServices.FramePacer
```

Frame pacing controller supporting configurable FPS caps (`30`, `60`, `120`, or `0` = unlimited) and automatic `15 FPS` idle throttling that wakes within 1 frame on input.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDLE_THROTTLE_FPS` | `int` | `15` | Target FPS when idle throttling activates. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FramePacer()` | Creates a `FramePacer` defaulting to `60 FPS` with idle throttling enabled. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTargetFps(int targetFps)` | Configures target FPS cap (`0` = unlimited, otherwise `>= 15`). | `targetFps`: target FPS cap | – | – |
| `int getTargetFps()` | Returns configured active target FPS (`0` = unlimited). | – | active target FPS | – |
| `void setIdleThrottleEnabled(boolean enabled)` | Enables or disables automatic `15 FPS` idle power-saving throttle. | `enabled`: `true` to enable idle throttling | – | – |
| `void setIdleThresholdSeconds(double idleThresholdSeconds)` | Sets inactivity threshold before idle throttling engages. | `idleThresholdSeconds`: threshold in seconds (`>= 0.1`) | – | – |
| `void notifyActivity()` | Notifies the pacer of user input or active animation, waking immediately back to full FPS within 1 frame. | – | – | – |
| `void update(double dt, boolean hasActiveMotion)` | Advances frame clock by `dt` seconds and updates idle throttle status. | `dt`: elapsed time in seconds<br>`hasActiveMotion`: `true` if input or animation occurred this frame | – | – |
| `int getEffectiveFpsLimit()` | Returns effective FPS limit considering active idle throttling. | – | effective FPS limit (`0` = unlimited) | – |
| `long getTargetFrameTimeNanos()` | Returns target frame interval in nanoseconds (`0L` when uncapped). | – | frame interval in nanoseconds | – |
| `boolean isCurrentlyThrottled()` | Returns whether idle power-saving throttling is currently active. | – | `true` when throttled to 15 FPS | – |

## `GraphicsRuntimeServices.GradientSpec`

```text
static final record GraphicsRuntimeServices.GradientSpec
```

Multi-stop directional linear/radial gradient badge specification supporting arbitrary angles `0..360°`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `angleDegrees` | `float` | gradient angle in degrees |
| `radial` | `boolean` | `true` for radial falloff, `false` for directional linear |
| `startRgba` | `float[]` | start stop color |
| `endRgba` | `float[]` | end stop color |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GradientSpec(float angleDegrees, boolean radial, float[] startRgba, float[] endRgba)` | – | `angleDegrees`<br>`radial`<br>`startRgba`<br>`endRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] sampleColorAt(float u, float v)` | Evaluates gradient color at normalized quad coordinate `(u, v) in [0, 1]^2`. | `u`: normalized X<br>`v`: normalized Y | interpolated 4-element RGBA color | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float angleDegrees()` | – | – | – | – |
| `boolean radial()` | – | – | – | – |
| `float[] startRgba()` | – | – | – | – |
| `float[] endRgba()` | – | – | – | – |

## `GraphicsRuntimeServices.HdrToneMapper`

```text
static final class GraphicsRuntimeServices.HdrToneMapper
```

HDR ACES Filmic tone mapping and 8-bit triangular dithering helper eliminating dark-sky banding.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float acesFilmic(float hdrValue)` | Applies ACES Filmic curve preserving highlight hue &amp; saturation for HDR bloom values `> 1.0`. | `hdrValue`: linear HDR channel value (`>= 0`) | tone-mapped display value in `[0, 1]` | – |
| `static float triangularDitherLuvLsb(int x, int y)` | Evaluates deterministic triangular PDF dither noise bounded cleanly within `+/- 1 / 255.0f` (1 LSB). | `x`: pixel X coordinate<br>`y`: pixel Y coordinate | signed dither delta bounded in `[-1/255, +1/255]` | – |

## `GraphicsRuntimeServices.MaskConfig`

```text
static final record GraphicsRuntimeServices.MaskConfig
```

Circular or custom alpha-mask node descriptor ensuring pixels outside radius remain completely transparent.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `circular` | `boolean` | `true` for normalized circular portrait mask |
| `radiusNormalized` | `float` | normalized radius inside `[0, 0.5]` (default `0.5f`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaskConfig(boolean circular, float radiusNormalized)` | – | `circular`<br>`radiusNormalized` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float sampleMaskAlpha(float u, float v)` | Evaluates mask opacity (`0.0f` outside mask, `1.0f` inside) at normalized `(u, v)`. | `u`: normalized X in `[0, 1]`<br>`v`: normalized Y in `[0, 1]` | alpha mask value (`0.0f` or `1.0f`) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean circular()` | – | – | – | – |
| `float radiusNormalized()` | – | – | – | – |

## `GraphicsRuntimeServices.MotionTrailTracker`

```text
static final class GraphicsRuntimeServices.MotionTrailTracker
```

Stores 3–6 decaying ghost motion poses for fast sprite dashes (`motion_trail`) that clear cleanly within `<= 0.2 s` once the sprite comes to rest.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionTrailTracker(int maxSamples)` | Creates a tracker storing up to `maxSamples` (clamped `3..6`) decaying over `0.2 s`. | `maxSamples`: trail length (`3..6`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(float x, float y, double dt)` | Records current sprite position and decays existing trail poses by `dt`. | `x`: current sprite X<br>`y`: current sprite Y<br>`dt`: frame delta in seconds | – | – |
| `List<GraphicsRuntimeServices.MotionTrailTracker.TrailSample> getSamples()` | Returns current immutable snapshot of active trail ghosts. | – | list of `TrailSample`s | – |

## `GraphicsRuntimeServices.MotionTrailTracker.TrailSample`

```text
static final record GraphicsRuntimeServices.MotionTrailTracker.TrailSample
```

Single ghost trail pose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | pose X |
| `y` | `float` | pose Y |
| `alpha` | `float` | decaying alpha in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrailSample(float x, float y, float alpha)` | – | `x`<br>`y`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float alpha()` | – | – | – | – |

## `GraphicsRuntimeServices.ReflectionZone`

```text
static final record GraphicsRuntimeServices.ReflectionZone
```

Floor/water planar reflection zone clipping reflected geometry tightly inside `surfaceBounds`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `surfaceBounds` | `Rect2f` | clip rectangle of floor/water region |
| `opacity` | `float` | reflection opacity in `[0, 1]` |
| `waveAmplitudePx` | `float` | sinusoidal horizontal wave amplitude in pixels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReflectionZone(Rect2f surfaceBounds, float opacity, float waveAmplitudePx)` | – | `surfaceBounds`<br>`opacity`<br>`waveAmplitudePx` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float computeReflectedY(float worldY)` | Computes reflected Y coordinate mirrored vertically across `surfaceBounds.y()`, clamping strictly within `surfaceBounds`. | `worldY`: source object Y coordinate | reflected Y coordinate or `Float#NaN` if clipped outside zone | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f surfaceBounds()` | – | – | – | – |
| `float opacity()` | – | – | – | – |
| `float waveAmplitudePx()` | – | – | – | – |

## `GraphicsRuntimeServices.SafeAreaGuides`

```text
static final class GraphicsRuntimeServices.SafeAreaGuides
```

Broadcast / SteamDeck Safe-Area overlay guide calculator (`Title Safe 90%`, `Action Safe 95%`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f titleSafe90(float logicalW, float logicalH)` | Returns broadcast Title Safe rectangle (`90%`) centered inside `logicalW x logicalH`. | `logicalW`: canvas width<br>`logicalH`: canvas height | Title Safe rectangle | – |
| `static Rect2f actionSafe95(float logicalW, float logicalH)` | Returns broadcast Action Safe rectangle (`95%`) centered inside `logicalW x logicalH`. | `logicalW`: canvas width<br>`logicalH`: canvas height | Action Safe rectangle | – |

## `GraphicsRuntimeServices.SoftwareCursorRenderer`

```text
static final record GraphicsRuntimeServices.SoftwareCursorRenderer
```

Software mouse cursor / crosshair renderer mapping hotspot offsets precisely to logical cursor coordinates.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hotspotX` | `float` | horizontal hotspot pixel offset inside sprite |
| `hotspotY` | `float` | vertical hotspot pixel offset inside sprite |
| `sizeW` | `float` | cursor sprite width |
| `sizeH` | `float` | cursor sprite height |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoftwareCursorRenderer(float hotspotX, float hotspotY, float sizeW, float sizeH)` | – | `hotspotX`<br>`hotspotY`<br>`sizeW`<br>`sizeH` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Rect2f computeDrawRect(float cursorX, float cursorY)` | Computes cursor draw quad placing exact hotspot at `(cursorX, cursorY)`. | `cursorX`: logical cursor X from `InputManager`<br>`cursorY`: logical cursor Y from `InputManager` | quad rectangle aligning hotspot to `(cursorX, cursorY)` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float hotspotX()` | – | – | – | – |
| `float hotspotY()` | – | – | – | – |
| `float sizeW()` | – | – | – | – |
| `float sizeH()` | – | – | – | – |

## `GraphicsRuntimeServices.SoftwareRasterizer`

```text
static final class GraphicsRuntimeServices.SoftwareRasterizer
```

Headless CPU RGBA8 software rasterizer rendering `SceneGraph` rectangles, node colors, and verifying UI layout overlaps without an OpenGL driver or GLFW window.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] rasterize(SceneGraph graph, int width, int height)` | Renders visible nodes of `graph` sorted by layer and node Z-order onto a straight RGBA8 buffer. | `graph`: scene graph to rasterize<br>`width`: output width in pixels (`> 0`)<br>`height`: output height in pixels (`> 0`) | straight RGBA8 byte buffer (`width * height * 4`) | – |
| `static float computeOverlapArea(Rect2f a, Rect2f b)` | Computes intersection area between two layout bounds rectangles to detect unwanted UI overlaps in headless CI layout verification. | `a`: first rectangle<br>`b`: second rectangle | intersection area in square logical pixels (`0.0f` when disjoint) | – |

## `GraphicsRuntimeServices.SpeechBubblePointer`

```text
static final class GraphicsRuntimeServices.SpeechBubblePointer
```

Dynamic speech-bubble vector tail calculator targeting a speaking `SceneNode`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] computePointerTriangle(Rect2f bubbleBounds, SceneNode speakerNode, float logicalW, float logicalH)` | Computes the triangle vertices `[baseLeftX, baseLeftY, tipX, tipY, baseRightX, baseRightY]` pointing smoothly toward the speaking character's face center. | `bubbleBounds`: dialogue bubble rectangle<br>`speakerNode`: speaking `SceneNode`<br>`logicalW`: logical stage width<br>`logicalH`: logical stage height | 6-float triangle vertex array | – |

## `GraphicsRuntimeServices.SplitViewConfig`

```text
static final record GraphicsRuntimeServices.SplitViewConfig
```

Splitscreen dual-panel scissor configuration (`split_view`) with guaranteed non-overlapping left/right viewports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `boolean` | whether split view is enabled |
| `dividerGapPx` | `float` | center divider gap in logical pixels |
| `leftViewport` | `Rect2f` | scissor/camera bounds for left panel |
| `rightViewport` | `Rect2f` | scissor/camera bounds for right panel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitViewConfig(boolean enabled, float dividerGapPx, Rect2f leftViewport, Rect2f rightViewport)` | – | `enabled`<br>`dividerGapPx`<br>`leftViewport`<br>`rightViewport` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GraphicsRuntimeServices.SplitViewConfig horizontalSplit(float logicalW, float logicalH, float dividerGapPx)` | Creates a non-overlapping left/right split viewport inside `logicalW x logicalH`. | `logicalW`: canvas width<br>`logicalH`: canvas height<br>`dividerGapPx`: gap between halves (`>= 0`) | configured `SplitViewConfig` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean enabled()` | – | – | – | – |
| `float dividerGapPx()` | – | – | – | – |
| `Rect2f leftViewport()` | – | – | – | – |
| `Rect2f rightViewport()` | – | – | – | – |

## `GraphicsRuntimeServices.VectorDebugRenderer`

```text
static final class GraphicsRuntimeServices.VectorDebugRenderer
```

CPU tessellator for anti-aliased variable-thickness vector lines, polygons, and cubic Bezier curves rendered cleanly with GPU triangles under macOS OpenGL Core Profile (bypassing 1px `glLineWidth` limits).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] evaluateCubicBezier(float x0, float y0, float cx1, float cy1, float cx2, float cy2, float x1, float y1, float t)` | Evaluates a point along a cubic Bezier curve at parameter `t in [0, 1]`. | `x0`: start X<br>`y0`: start Y<br>`cx1`: control 1 X<br>`cy1`: control 1 Y<br>`cx2`: control 2 X<br>`cy2`: control 2 Y<br>`x1`: end X<br>`y1`: end Y<br>`t`: curve parameter `[0, 1]` | 2-element array `[x, y]` | – |
| `static GraphicsRuntimeServices.VectorDebugRenderer.TessellatedMesh tessellatePolyline(float[] pointsXY, float thicknessPx)` | Tessellates a polyline segment list of thickness `thicknessPx > 1` into GPU-ready triangles. | `pointsXY`: flattened XY polyline coordinates (even length `>= 4`)<br>`thicknessPx`: stroke thickness in logical pixels (`> 0`) | tessellated `TessellatedMesh` | – |
| `static void drawLine(RenderPipeline2D pipeline, float x0, float y0, float x1, float y1, float thicknessPx, float[] rgba)` | Draws a thick straight vector segment in `RenderPipeline2D` via rotated quad geometry. | `pipeline`: active 2D pipeline<br>`x0`: start X<br>`y0`: start Y<br>`x1`: end X<br>`y1`: end Y<br>`thicknessPx`: stroke width in pixels<br>`rgba`: straight RGBA color `[r, g, b, a]` | – | – |

## `GraphicsRuntimeServices.VectorDebugRenderer.TessellatedMesh`

```text
static final record GraphicsRuntimeServices.VectorDebugRenderer.TessellatedMesh
```

Tessellated triangle vertex list in screen-space `[x0, y0, x1, y1, ...]` pairs (6 floats per tri).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `triangleVertices` | `float[]` | float array of length divisible by 6 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TessellatedMesh(float[] triangleVertices)` | – | `triangleVertices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Returns triangle count. | – | number of triangles | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] triangleVertices()` | – | – | – | – |

## `GrapplePendulum2D`

```text
final class GrapplePendulum2D
```

Enterhaken-/Pendelsteuerung mit Seil-Längenbeschränkung, tangentialer Impulserhaltung und Aufrollen (`#1089`). Bildschirmkoordinaten (Y nach unten). Bei straffem Seil wird im Winkelraum mit Runge-Kutta vierter Ordnung integriert (energieerhaltend); wird die Seilspannung negativ, fliegt der Körper frei, bis das Seil wieder strafft. Beim Straffen bleibt nur der tangentiale Geschwindigkeitsanteil erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GrapplePendulum2D(double anchorX, double anchorY, double x, double y, double vx, double vy, double gravity)` | Hängt den Körper an den Anker. | `anchorX`: Anker X<br>`anchorY`: Anker Y<br>`x`: Körper X<br>`y`: Körper Y<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`gravity`: Schwerkraft (positiv, abwärts) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double dt)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in s | – | – |
| `void reel(double delta, double minLength)` | Rollt das Seil auf oder gibt Seil nach. Am straffen Seil bleibt der Drehimpuls erhalten. | `delta`: gewünschte Längenänderung (negativ rollt auf)<br>`minLength`: kleinste zulässige Länge (positiv) | – | – |
| `double energy()` | Mechanische Energie je Masseeinheit; Nullniveau ist die Ankerhöhe. | – | kinetische plus potenzielle Energie | – |
| `double kineticEnergy()` | Kinetische Energie je Masseeinheit. | – | `v²/2` | – |
| `double potentialEnergy()` | Potenzielle Energie je Masseeinheit bezogen auf den Anker. | – | `-g · Höhe unter dem Anker` | – |
| `double x()` | Körperposition X. | – | X | – |
| `double y()` | Körperposition Y. | – | Y | – |
| `double vx()` | Geschwindigkeit X. | – | X-Anteil | – |
| `double vy()` | Geschwindigkeit Y. | – | Y-Anteil | – |
| `double length()` | Aktuelle Seillänge. | – | Länge | – |
| `boolean isTaut()` | Ist das Seil gespannt? | – | `true` beim Schwingen | – |

## `GrassBendMap`

```text
final class GrassBendMap
```

Verdrängungskarte für Gras: Akteure biegen Halme radial weg, danach federn sie kritisch gedämpft zurück und sind nach etwa 1,2 s wieder in Ruhe (`#1726`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OMEGA` | `double` | `4.916666666666667` | Eigenfrequenz: `(1+ωt)·e^(-ωt)` ist bei t = 1,2 s unter 2 %. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GrassBendMap(int resolution, double size)` | Erzeugt eine quadratische Karte mit Ursprung (0, 0). | `resolution`: Zellen je Kante<br>`size`: Kantenlänge in Welteinheiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void press(double x, double z, double radius)` | Drückt das Gras um einen Akteur radial weg. | `x`: Akteur x<br>`z`: Akteur z<br>`radius`: Wirkradius | – | – |
| `void update(double dt)` | Federt exakt (bildratenunabhängig) zurück. | `dt`: Zeitschritt | – | – |
| `float[] bendAt(int i, int j)` | Biegung an einer Zelle. | `i`: Spalte<br>`j`: Zeile | \{x, z\} | – |
| `int resolution()` | `{@return Zellen je Kante}` | – | – | – |
| `double size()` | `{@return Kantenlänge}` | – | – | – |

## `GrassFieldPass`

```text
final class GrassFieldPass implements AutoCloseable
```

Instanziertes Zeichnen zehntausender gekrümmter Grashalme mit `GrassBendMap` und Windböen (`#1726`). Braucht einen aktiven GL-3.3-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SEGMENTS` | `int` | `5` | Segmente je Halm. |
| `VERTICES_PER_BLADE` | `int` | `12` | Vertices je Halm (Triangle-Strip). |
| `VERTEX_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec4 aBlade; uniform sampler2D uBend; uniform float uSize; uniform float uTime; uniform float uWind; uniform mat4 uViewProjection; out vec3 vWorld; void main() { float s = float(gl_VertexID / 2) / 5.0; float side = float(gl_VertexID % 2) * 2.0 - 1.0; vec2 bend = texture(uBend, aBlade.xy / uSize).rg; float gust = uWind * sin(uTime * 2.0 + aBlade.x * 0.7 + aBlade.y * 0.4); float h = aBlade.z; vec2 across = vec2(cos(aBlade.w), sin(aBlade.w)); vec2 lean = (bend * 0.9 + vec2(-across.y, across.x) * 0.2 + vec2(gust, 0.0)) * h * s * s; float amount = min(length(bend), 1.0); vec3 p = vec3(aBlade.x, h * s * (1.0 - 0.6 * amount * s), aBlade.y); p.xz += lean + across * side * 0.02 * (1.0 - s); vWorld = p; gl_Position = uViewProjection * vec4(p, 1.0); } "` | Vertex-Shader mit Ausgang `vWorld`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GrassFieldPass(int count, double size, long seed)` | Streut Halme deterministisch über die Fläche der Karte. | `count`: Halmzahl<br>`size`: Kantenlänge<br>`seed`: Startwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] blades(int count, double size, long seed)` | Instanzdaten je Halm: x, z, Höhe, Drehung. | `count`: Halmzahl<br>`size`: Kantenlänge<br>`seed`: Startwert | `count*4` Werte | – |
| `void render(GrassBendMap map, float[] viewProjection, float time, float wind)` | Zeichnet das Feld in das gebundene Ziel. | `map`: Biegekarte<br>`viewProjection`: Matrix (spaltenweise)<br>`time`: Zeit<br>`wind`: Windstärke | – | – |
| `void close()` | – | – | – | – |

## `GridPathfinder2D`

```text
final class GridPathfinder2D
```

Deterministic 2D A\* grid pathfinder allowing companion characters and actors to navigate around obstacles inside top-down rooms (`#0056`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<List<GridPathfinder2D.GridCell>> findPath(GridPathfinder2D.GridMap grid, GridPathfinder2D.GridCell start, GridPathfinder2D.GridCell goal)` | Finds the shortest 4-directional walkable path from `start` to `goal`. | `grid`: walkability grid (must not be `null`)<br>`start`: start coordinate (must not be `null`)<br>`goal`: goal coordinate (must not be `null`) | shortest path inclusive of `start` and `goal`, or `Optional#empty()` if blocked | – |
| `static Optional<List<GridPathfinder2D.GridCell>> findPath(GridPathfinder2D.GridMap grid, GridPathfinder2D.GridCell start, GridPathfinder2D.GridCell goal, boolean allowDiagonal)` | Finds the shortest walkable path from `start` to `goal` with optional diagonal movement (enforcing strict corner-cutting prevention). | `grid`: walkability grid (must not be `null`)<br>`start`: start coordinate (must not be `null`)<br>`goal`: goal coordinate (must not be `null`)<br>`allowDiagonal`: `true` to allow 8-way diagonal steps when adjacent edges are walkable | shortest path inclusive of `start` and `goal`, or `Optional#empty()` if blocked | – |

## `GridPathfinder2D.GridCell`

```text
static final record GridPathfinder2D.GridCell
```

Discrete 2D tile coordinate on a `GridMap`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | zero-based horizontal grid coordinate |
| `y` | `int` | zero-based vertical grid coordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridCell(int x, int y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `GridPathfinder2D.GridMap`

```text
static final class GridPathfinder2D.GridMap
```

Mutable 2D walkability grid defining room dimensions and blocked obstacle cells.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridMap(int width, int height)` | Creates an unobstructed `GridMap` of the given dimensions. | `width`: grid width in cells (`> 0`)<br>`height`: grid height in cells (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int getWidth()` | Returns the horizontal cell count. | – | grid width in cells | – |
| `int getHeight()` | Returns the vertical cell count. | – | grid height in cells | – |
| `boolean isInBounds(int x, int y)` | Checks whether `(x, y)` lies inside the grid bounds. | `x`: X coordinate<br>`y`: Y coordinate | `true` if within bounds | – |
| `GridPathfinder2D.GridMap setBlocked(int x, int y, boolean isSolid)` | Marks or unmarks cell `(x, y)` as blocked. | `x`: X coordinate<br>`y`: Y coordinate<br>`isSolid`: `true` to block walkability | `this` for fluent chaining | – |
| `boolean isBlocked(int x, int y)` | Returns whether cell `(x, y)` is blocked (out-of-bounds is treated as blocked). | `x`: X coordinate<br>`y`: Y coordinate | `true` if blocked or out of bounds | – |
| `boolean isWalkable(int x, int y)` | Returns whether cell `(x, y)` is inside bounds and unblocked. | `x`: X coordinate<br>`y`: Y coordinate | `true` if walkable | – |

## `GroundShadowDecal`

```text
final record GroundShadowDecal
```

Weicher Boden-Kontaktschatten unter 2.5D-Billboards, dessen Radius und Deckkraft mit der Höhe über dem Boden abnehmen (`#1670`). Falloff-Kurve mit `t = clamp(h / maxHeight, 0, 1)`: `f = (1 - t)²`, `radius = baseRadius · (minRadiusScale + (1 - minRadiusScale) · f)`, `alpha = baseAlpha · f`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseRadius` | `double` | Radius bei Bodenkontakt in Metern |
| `baseAlpha` | `double` | Deckkraft bei Bodenkontakt |
| `maxHeight` | `double` | Höhe, ab der der Schatten verschwunden ist |
| `minRadiusScale` | `double` | Radiusanteil bei maximaler Höhe |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core in vec2 vLocal; uniform float uRadius; uniform float uAlpha; out vec4 fragColor; void main() { float d = length(vLocal) / uRadius; fragColor = vec4(0.0, 0.0, 0.0, uAlpha * (1.0 - smoothstep(0.5, 1.0, d))); } "` | Fragment-Shader des Decals; `vLocal` ist die Bodenposition relativ zur Figur in Metern. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GroundShadowDecal(double baseRadius, double baseAlpha, double maxHeight, double minRadiusScale)` | – | `baseRadius`<br>`baseAlpha`<br>`maxHeight`<br>`minRadiusScale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GroundShadowDecal.State at(double feetY, double groundY)` | Berechnet das Decal aus Fußhöhe und Bodenhöhe. | `feetY`: Welt-Y der Füße<br>`groundY`: Welt-Y des Bodens direkt darunter | Zustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double baseRadius()` | – | – | – | – |
| `double baseAlpha()` | – | – | – | – |
| `double maxHeight()` | – | – | – | – |
| `double minRadiusScale()` | – | – | – | – |

## `GroundShadowDecal.State`

```text
static final record GroundShadowDecal.State
```

Zustand des Decals für eine Figur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `radius` | `double` | Radius in Metern |
| `alpha` | `double` | Deckkraft in der Mitte |
| `y` | `double` | Höhe der Bodenfläche, auf der das Decal liegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(double radius, double alpha, double y)` | – | `radius`<br>`alpha`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double radius()` | – | – | – | – |
| `double alpha()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `HarfBuzzTextShaper`

```text
final class HarfBuzzTextShaper implements TextShaper
```

Primäre Shaping-Fassade (`#2622`) mit HarfBuzz-kompatiblem Ergebnis (`TextShaper.ShapedRun`). Das native Binding `org.lwjgl.util.harfbuzz` ist keine Abhängigkeit des Projekts (Leitplanke: keine neuen Abhängigkeiten). Die Fassade prüft daher zur Laufzeit, ob das Binding auf dem Klassenpfad liegt (`isNativeBindingAvailable()`), und delegiert in jedem Fall an einen austauschbaren `TextShaper`-Delegaten — standardmäßig die reine Java-Referenz `OpenTypeShaper`. Ein natives Backend kann über `HarfBuzzTextShaper(TextShaper)` eingehängt werden, ohne Aufrufer zu ändern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NATIVE_BINDING_CLASS` | `String` | `"org.lwjgl.util.harfbuzz.HarfBuzz"` | Klassenname des optionalen LWJGL-HarfBuzz-Bindings. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HarfBuzzTextShaper(OpenTypeFontFile font)` | Erzeugt die Fassade mit der reinen Java-Referenz für die gegebene Schrift. | `font`: geparste Schrift | – |
| `HarfBuzzTextShaper(TextShaper delegate)` | Erzeugt die Fassade mit einem expliziten Backend (z. B. einem nativen HarfBuzz-Adapter). | `delegate`: Shaping-Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isNativeBindingAvailable()` | Gibt an, ob das native LWJGL-HarfBuzz-Binding auf dem Klassenpfad liegt. | – | `true`, wenn `{@value #NATIVE_BINDING_CLASS}` ladbar ist | – |
| `TextShaper delegate()` | Liefert das aktive Backend. | – | Delegat | – |
| `TextShaper.ShapedRun shape(String text, String script, TextShaper.Direction direction)` | – | `text`<br>`script`<br>`direction` | – | – |
| `TextShaper.ShapedRun shape(String text, String script, TextShaper.Direction direction, FontFeatureSet features)` | – | `text`<br>`script`<br>`direction`<br>`features` | – | – |
| `String backendName()` | – | – | – | – |

## `HatchingShader2D`

```text
final class HatchingShader2D
```

Schraffur-Schattierung mit sechs verschachtelten Tonstufen (`#1540`). Jede Stufe fügt der helleren eine weitere Federstrich-Schar hinzu (verschachtelte Tonal-Art-Map); zwischen zwei Stufen wird linear überblendet, sodass es keine harten Bänder gibt. Strichbreite und -abstand sind in logischen Pixeln angegeben und skalieren mit dem Anzeigefaktor, nicht mit dem Motiv.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LEVELS` | `int` | `6` | Anzahl der Schraffur-Dichten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform float uScale; uniform vec3 uInk; uniform vec3 uPaper; out vec4 fragColor; const vec2 FAMILIES[6] = vec2[6](vec2(45.0, 0.0), vec2(-45.0, 0.0), vec2(45.0, 0.5), vec2(-45.0, 0.5), vec2(0.0, 0.25), vec2(90.0, 0.75)); float stroke(vec2 p, vec2 family) { float a = radians(family.x); float spacing = 8.0 * uScale; float d = fract((-sin(a) * p.x + cos(a) * p.y) / spacing - family.y); float dist = min(d, 1.0 - d) * spacing; return clamp(0.7 * uScale - dist + 0.5, 0.0, 1.0); } void main() { vec3 src = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0).rgb; float level = clamp(1.0 - dot(src, vec3(0.2126, 0.7152, 0.0722)), 0.0, 1.0) * 6.0; float clear = 1.0; float ink = 0.0; for (int i = 0; i < 6; ++i) { float previous = 1.0 - clear; clear *= 1.0 - stroke(gl_FragCoord.xy, FAMILIES[i]); ink += clamp(level - float(i), 0.0, 1.0) * ((1.0 - clear) - previous); } fragColor = vec4(mix(uPaper, uInk, ink), 1.0); } "` | Fragment-Shader; dunkle Quellpixel erhalten dichte Schraffur. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float coverage(float x, float y, float darkness, float scale)` | Tintendeckung eines Pixels. | `x`: Pixelmitte X<br>`y`: Pixelmitte Y<br>`darkness`: Dunkelheit `0..1`<br>`scale`: Anzeigefaktor (Gerätepixel je logischem Pixel) | Deckung `0..1` | – |

## `HatchingShader2D.GlPass`

```text
static final class HatchingShader2D.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, float scale, int targetFbo, int width, int height)` | Rendert die Schraffur (schwarze Tinte auf weißem Papier). | `sourceTexture`: Quelle<br>`scale`: Anzeigefaktor<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `HbaoPass`

```text
final class HbaoPass implements AutoCloseable
```

Horizon-Based Ambient Occlusion mit 4×4-Cross-Bilateral-Denoiser (`#1677`). Eingaben sind die lineare View-Tiefe (positiv, Rotkanal) und View-Space-Normalen; die Ausgabe ist die Sichtbarkeit `1 - AO`. Proben außerhalb des Weltradius zählen nicht, deshalb entstehen um Vordergrundfiguren keine Halos.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HbaoPass(int width, int height)` | Legt das Zwischenziel an. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int depthTexture, int normalTexture, int targetFbo, float tanHalfY, float radius)` | Berechnet und entrauscht die Verdeckung. | `depthTexture`: lineare View-Tiefe<br>`normalTexture`: View-Space-Normalen<br>`targetFbo`: Ziel<br>`tanHalfY`: Tangens des halben vertikalen Sichtfelds<br>`radius`: Weltradius | – | – |
| `void close()` | – | – | – | – |

## `Hdr10OutputPass`

```text
final class Hdr10OutputPass
```

Ausgabe-Pass für 10-Bit-Monitore (`#1544`): Rec.2020 mit PQ-Kennlinie (SMPTE ST 2084), sonst sRGB8. Eingang ist linear in Rec.709-Primärfarben, `1.0` entspricht Papierweiß. Der Pass rechnet nur das Signal; OpenGL auf macOS kann dem Display den Rec.2020-PQ-Farbraum nicht anzeigen, eine echte HDR-Ausgabe braucht ein Backend mit HDR-Swapchain.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PAPER_WHITE_NITS` | `double` | `203.0` | Papierweiß in cd/m² nach ITU-R BT.2408. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform int uHdr; out vec4 fragColor; void main() { vec3 c = max(texelFetch(uSource, ivec2(gl_FragCoord.xy), 0).rgb, vec3(0.0)); if (uHdr == 1) { vec3 r = vec3(dot(c, vec3(0.627404, 0.329283, 0.043313)), dot(c, vec3(0.069097, 0.919540, 0.011362)), dot(c, vec3(0.016391, 0.088013, 0.895595))); vec3 y = pow(clamp(r * 203.0 / 10000.0, 0.0, 1.0), vec3(0.1593017578125)); fragColor = vec4(pow((0.8359375 + 18.8515625 * y) / (1.0 + 18.6875 * y), vec3(78.84375)), 1.0); } else { vec3 s = min(c, vec3(1.0)); fragColor = vec4(mix(s * 12.92, 1.055 * pow(s, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), s)), 1.0); } } "` | Fragment-Shader beider Ausgabearten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hdr10OutputPass()` | Beginnt im SDR-Modus, bis ein Monitor gemeldet wurde. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSdrFallback(boolean forced)` | Erzwingt sRGB8 unabhängig vom Monitor. | `forced`: erzwungener Rückfall | – | – |
| `Hdr10OutputPass.Mode onDisplayChanged(Hdr10OutputPass.Display current)` | Meldet den Monitor unter dem Fenster (nach jedem Verschieben aufrufen). | `current`: Monitor oder `null` | Ausgabeart ab jetzt | – |
| `Hdr10OutputPass.Mode mode()` | Liefert die Ausgabeart. | – | `HDR10_PQ` nur auf Monitoren ab 10 Bit ohne erzwungenen Rückfall | – |
| `static Hdr10OutputPass.Display displayFor(List<Hdr10OutputPass.Display> displays, int x, int y, int width, int height)` | Wählt den Monitor mit der größten Überdeckung des Fensters. | `displays`: Monitore<br>`x`: Fenster X<br>`y`: Fenster Y<br>`width`: Fensterbreite<br>`height`: Fensterhöhe | Monitor oder `null` ohne Überdeckung | – |
| `static Hdr10OutputPass.Display probe(long window)` | Fragt GLFW nach dem Monitor unter einem Fenster (nur Haupt-Thread, GLFW initialisiert). | `window`: GLFW-Fenster | Monitor oder `null` | – |
| `static double pqEncode(double nits)` | PQ-Kodierung nach ST 2084. | `nits`: Leuchtdichte `0..10000` | Signal `0..1` | – |
| `static double[] encode(Hdr10OutputPass.Mode mode, float[] linear)` | CPU-Referenz eines Pixels. | `mode`: Ausgabeart<br>`linear`: lineares Rec.709-RGB | Signalwerte | – |

## `Hdr10OutputPass.Display`

```text
static final record Hdr10OutputPass.Display
```

Rechteck und Farbtiefe eines Monitors.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante im virtuellen Desktop |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `bitsPerChannel` | `int` | Bits je Farbkanal |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Display(int x, int y, int width, int height, int bitsPerChannel)` | – | `x`<br>`y`<br>`width`<br>`height`<br>`bitsPerChannel` | – |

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
| `int bitsPerChannel()` | – | – | – | – |

## `Hdr10OutputPass.GlPass`

```text
static final class Hdr10OutputPass.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, Hdr10OutputPass.Mode mode, int targetFbo, int width, int height)` | Rendert die Ausgabe. | `sourceTexture`: lineare Quelle<br>`mode`: Ausgabeart<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `Hdr10OutputPass.Mode`

```text
static final enum Hdr10OutputPass.Mode
```

Ausgabeart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SDR_SRGB8` | 8 Bit sRGB. |
| `HDR10_PQ` | 10 Bit Rec.2020 PQ. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Hdr10OutputPass.Mode[] values()` | – | – | – | – |
| `static Hdr10OutputPass.Mode valueOf(String name)` | – | `name` | – | – |

## `HdrAutoExposurePipeline`

```text
final class HdrAutoExposurePipeline
```

HDR-Tone-Mapping-Pipeline mit Auto-Exposure (`#1647`): 64-Bin-Luminanzhistogramm des HDR-Framebuffers, zeitlich geglättete Augen-Adaption und Abbildung auf SDR per AgX (`ToneMappingPass`). Die Luminanz (Rec.&nbsp;709) jedes Pixels wird über `log2(L)` im Bereich `[minEv, maxEv]` in `{@value #BINS}` Bins einsortiert; Bin 0 nimmt praktisch schwarze Pixel auf und zählt nicht zum Mittelwert. Aus dem Histogramm folgt der Ziel-EV `log2(Lavg / 0,18) + Kompensation`. Der aktuelle EV nähert sich dem Ziel exponentiell mit der Rate `adaptSpeed` (in `1/s`); der Schritt `1 − e^(−adaptSpeed·dt)` ist exakt und damit unabhängig von der Framerate. Der Belichtungsfaktor `2^(−EV)` skaliert die HDR-Farbe vor dem Tone-Mapping; weil AgX nach oben auf `1` begrenzt ist, kann das Bild nicht übersteuern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BINS` | `int` | `64` | Anzahl der Histogramm-Bins. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HdrAutoExposurePipeline(double minEv, double maxEv, double adaptSpeed)` | Erzeugt die Pipeline mit AgX (ohne Farbtonrestaurierung). | `minEv`: untere Grenze der Log2-Luminanz<br>`maxEv`: obere Grenze der Log2-Luminanz<br>`adaptSpeed`: Adaptionsrate in `1/s` (größer = schnellere Anpassung) | `IllegalArgumentException`: bei ungültigem Bereich oder nicht positiver Rate |
| `HdrAutoExposurePipeline(double minEv, double maxEv, double adaptSpeed, double compensationEv, ToneMappingPass toneMapper)` | Erzeugt die Pipeline mit eigener Konfiguration. | `minEv`: untere Grenze der Log2-Luminanz<br>`maxEv`: obere Grenze der Log2-Luminanz<br>`adaptSpeed`: Adaptionsrate in `1/s`<br>`compensationEv`: Belichtungskorrektur in EV<br>`toneMapper`: Tone-Mapping-Operator | `IllegalArgumentException`: bei ungültigem Bereich oder nicht positiver Rate |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double luminance(double r, double g, double b)` | Liefert die Rec.-709-Luminanz. | `r`: Rot (linear)<br>`g`: Grün (linear)<br>`b`: Blau (linear) | Luminanz | – |
| `int binOf(double lum)` | Ordnet eine Luminanz einem Bin zu. | `lum`: Luminanz (linear) | Bin `0..63` (0 = praktisch schwarz) | – |
| `double binCenterEv(int bin)` | Liefert den Log2-Luminanzwert der Mitte eines Bins. | `bin`: Bin `1..63` | `log2(L)` der Bin-Mitte | – |
| `int[] buildHistogram(float[] rgb, int stride, int pixelCount)` | Baut das Histogramm aus HDR-Pixeln. | `rgb`: linearer HDR-Puffer (`r,g,b` oder `r,g,b,a` je Pixel)<br>`stride`: Kanäle je Pixel (`3` oder `4`)<br>`pixelCount`: Anzahl der Pixel | Histogramm mit `{@value #BINS}` Zählern | – |
| `double targetEvOf(int[] hist)` | Berechnet den Ziel-EV aus dem Histogramm (ohne Bin 0). | `hist`: Histogramm mit `{@value #BINS}` Zählern | `log2(Lavg / 0,18) + Kompensation`; bei komplett schwarzem Bild `minEv` | – |
| `double update(int[] hist, double dt)` | Führt einen Adaptionsschritt aus. Der erste Aufruf springt direkt auf das Ziel. | `hist`: Histogramm der aktuellen Szene<br>`dt`: Frame-Zeit in Sekunden | adaptierter EV | – |
| `double adapt(float[] rgb, int stride, int pixelCount, double dt)` | Misst eine Szene und adaptiert die Belichtung. | `rgb`: linearer HDR-Puffer<br>`stride`: Kanäle je Pixel<br>`pixelCount`: Anzahl der Pixel<br>`dt`: Frame-Zeit in Sekunden | adaptierter EV | – |
| `double[] toneMap(double r, double g, double b)` | Belichtet und bildet einen HDR-Wert per AgX auf SDR ab. | `r`: Rot (linear, HDR)<br>`g`: Grün<br>`b`: Blau | lineares sRGB in `[0, 1]` | – |
| `double targetEv()` | Liefert den Ziel-EV der letzten Messung. | – | Ziel-EV | – |
| `double currentEv()` | Liefert den adaptierten EV. | – | aktueller EV | – |
| `double exposureMultiplier()` | Liefert den Belichtungsfaktor, mit dem die HDR-Farbe multipliziert wird. | – | `2^(−EV)` | – |
| `double adaptSpeed()` | Liefert die Adaptionsrate. | – | `adaptSpeed` in `1/s` | – |

## `HdrBloomPass`

```text
final class HdrBloomPass implements AutoCloseable
```

HDR-Bloom mit Dual-Kawase-Pyramide, Soft-Knee und optionalem anamorphotischem Streak (`#1676`). Die Pyramide hat eine feste Größe (`{@value #BASE_WIDTH}`×`{@value #BASE_HEIGHT}`); der Vorfilter mittelt flächengenau jeden Quellpixel, deshalb ist die Bloom-Energie auflösungsunabhängig und ein wandernder Ein-Pixel-Punkt flackert nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASE_WIDTH` | `int` | `256` | Breite der ersten Pyramidenstufe. |
| `BASE_HEIGHT` | `int` | `144` | Höhe der ersten Pyramidenstufe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HdrBloomPass()` | Legt die Pyramide an (Stufen 0..4 abwärts, 5..8 aufwärts, 9 Streak). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sceneTexture, int targetFbo, int width, int height, float threshold, float knee, float intensity, float anamorphic)` | Addiert den Bloom auf die Szene. | `sceneTexture`: HDR-Szene (`LINEAR`-Filter)<br>`targetFbo`: Ziel in Szenengröße<br>`width`: Zielbreite<br>`height`: Zielhöhe<br>`threshold`: Schwelle<br>`knee`: Soft-Knee-Breite<br>`intensity`: Stärke<br>`anamorphic`: Anteil horizontaler Streaks `0..1` | – | – |
| `void close()` | – | – | – | – |

## `HeadlessVulkanDriver`

```text
final class HeadlessVulkanDriver implements VulkanDriver
```

Headless Referenz-Implementierung von `VulkanDriver` (`#4622`). Bildet den Lebenszyklus von Instance, Gerät und Kind-Objekten mit den Prüfungen nach, die die Khronos-Validation-Layer an diesen Stellen vornehmen: nicht unterstützte Merkmale/Extensions, ungültige Queue-Familien, nicht zerstörte Kind-Objekte beim `vkDestroyDevice`, nicht zerstörte Geräte beim `vkDestroyInstance`, doppelte oder unbekannte Handles. Verstöße landen in `validationMessages()`. Zusätzlich zählt der Treiber je `VulkanObjectType` erzeugte und lebende Objekte. `lavapipe()` beschreibt ein Mesa-Lavapipe-artiges CPU-Gerät (Vulkan 1.3, eine Queue-Familie für Grafik/Compute/Transfer); `missingLoader()` simuliert ein System ohne `libvulkan`. Es wird nichts gerendert und keine native Bibliothek geladen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadlessVulkanDriver(String loaderName, boolean loaderAvailable, List<VulkanPhysicalDeviceInfo> devices)` | Erzeugt einen Treiber mit frei gewählten Geräten. | `loaderName`: Name des simulierten Loaders<br>`loaderAvailable`: ob die Loader-Bibliothek „gefunden“ wird<br>`devices`: physische Geräte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HeadlessVulkanDriver lavapipe()` | Lavapipe-artiges CPU-Gerät mit Vulkan 1.3 und allen `VulkanFeature`s. | – | Treiber | – |
| `static VulkanPhysicalDeviceInfo lavapipeDevice()` | Beschreibung des Lavapipe-artigen CPU-Geräts. | – | Gerät | – |
| `static HeadlessVulkanDriver missingLoader()` | Simuliert ein System ohne Vulkan-Loader. | – | Treiber, dessen `createInstance` fehlschlägt | – |
| `String loaderName()` | – | – | – | – |
| `boolean loaderAvailable()` | – | – | – | – |
| `long createInstance(String applicationName, int apiVersion, boolean validation)` | – | `applicationName`<br>`apiVersion`<br>`validation` | – | – |
| `List<VulkanPhysicalDeviceInfo> enumeratePhysicalDevices(long instance)` | – | `instance` | – | – |
| `long createDevice(long instance, VulkanPhysicalDeviceInfo physical, List<VulkanDriver.QueueRequest> queues, List<VulkanDriver.FeatureStruct> featureChain, List<String> extensions)` | – | `instance`<br>`physical`<br>`queues`<br>`featureChain`<br>`extensions` | – | – |
| `long createObject(long device, VulkanObjectType type)` | – | `device`<br>`type` | – | – |
| `void destroyObject(long device, long handle)` | – | `device`<br>`handle` | – | – |
| `void destroyDevice(long device)` | – | `device` | – | – |
| `void destroyInstance(long instance)` | – | `instance` | – | – |
| `List<String> validationMessages()` | – | – | – | – |
| `int createdCount(VulkanObjectType type)` | Anzahl der seit Start erzeugten Objekte eines Typs. | `type`: Objekttyp | Anzahl | – |
| `int liveCount(VulkanObjectType type)` | Anzahl der lebenden Objekte eines Typs über alle Geräte. | `type`: Objekttyp | Anzahl | – |
| `int liveDeviceCount()` | Anzahl lebender logischer Geräte. | – | Anzahl | – |
| `int liveInstanceCount()` | Anzahl lebender Instances. | – | Anzahl | – |

## `HeadLookAtLayer`

```text
final class HeadLookAtLayer
```

Begrenzter LookAt-Layer für Nacken und Kopf über einer Animation (`#1686`). Gewinkelt wird relativ zum Körper (Elternraum des Nackens). Der endgültige Kopf-Yaw samt Animation wird auf die Grenze geklemmt; geglättet wird der geklemmte Skalar, daher dreht der Kopf beim Seitenwechsel des Ziels vorne herum. Ohne Ziel blendet das Gewicht aus und die Pose entspricht wieder exakt der Animation. State-Machine und Blend-Trees liefern `AnimGraph` und `BlendSpace2D`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadLookAtLayer(float yawLimitDegrees, float rate)` | Erzeugt den Layer. | `yawLimitDegrees`: größter Betrag des Kopf-Yaws<br>`rate`: Annäherungsrate je Sekunde | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float weight()` | Liefert: Einblendgewicht in `[0, 1]`. | – | Einblendgewicht in `[0, 1]` | – |
| `void apply(PoseBuffer pose, int index, int neck, int head, float dt, boolean hasTarget, float targetYaw)` | Wendet den Blick auf eine Pose an (Nacken erhält die halbe Korrektur). | `pose`: Posenpuffer mit der Animationspose<br>`index`: Pose-Index<br>`neck`: Nacken-Bone<br>`head`: Kopf-Bone (Kind des Nackens)<br>`dt`: Zeitschritt in Sekunden<br>`hasTarget`: `true`, solange Sprecher oder Spieler in Reichweite ist<br>`targetYaw`: Richtung zum Ziel in Radiant, `0` = vorne (+Z) | – | – |

## `HeatHazeField`

```text
final class HeatHazeField
```

Tiefenabhängige Hitzeverzerrung (`#1768`, CPU-Modell): Hintergrundpixel hinter einem Hitze-Volumen werden entlang eines animierten 2D-Value-Noise-Felds verschoben. Pixel vor oder auf der Volumen-Nahebene bleiben exakt unverzerrt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeatHazeField(float volumeNear, float volumeFar, float strengthPixels, float noiseScale)` | Erzeugt ein Hitze-Volumen zwischen zwei Tiefen. | `volumeNear`: Tiefe der Volumen-Vorderkante (`>= 0`)<br>`volumeFar`: Tiefe, ab der die Verzerrung voll wirkt (`> volumeNear`)<br>`strengthPixels`: maximale Verschiebung in Pixeln (`>= 0`)<br>`noiseScale`: Skalierung des Noise-Felds in Pixeln je Einheit (`> 0`) | `IllegalArgumentException`: wenn ein Parameter außerhalb seines Bereichs liegt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] offsetAt(int px, int py, float sceneDepth, double time)` | Berechnet die Verschiebung eines Pixels in Pixeln als `{dx, dy}`. Pixel mit einer Szenentiefe `<= volumeNear` erhalten exakt `{0, 0}`. | `px`: Pixel X<br>`py`: Pixel Y<br>`sceneDepth`: Szenentiefe des Pixels<br>`time`: Zeit in Sekunden für die Animation | Verschiebung `{dx, dy}` in Pixeln | – |
| `static double valueNoise(double x, double y)` | Deterministisches 2D-Value-Noise mit Werten in `[0, 1]`. | `x`: Koordinate X<br>`y`: Koordinate Y | Rauschwert in `[0, 1]` | – |

## `HeightGrid`

```text
final record HeightGrid
```

Importierte Höhenkarte (`#3834`): `width × height` Höhenwerte zeilenweise (Zeile 0 zuerst). Der Import ist verlustfrei: 16-Bit-Ganzzahlen werden zu `v / 65535` normalisiert (in `float` eindeutig umkehrbar, siehe `toR16()`), 32-Bit-Gleitkommawerte aus EXR bleiben unverändert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Samples |
| `height` | `int` | Höhe in Samples |
| `samples` | `float[]` | Werte, Länge `width · height` |
| `integerSource` | `boolean` | `true`, wenn die Quelle 16-Bit-Ganzzahlen waren (Werte in `[0, 1]`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeightGrid(int width, int height, float[] samples, boolean integerSource)` | Prüft die Maße. | `width`<br>`height`<br>`samples`<br>`integerSource` | `IllegalArgumentException`: bei nicht positiven Maßen oder falscher Arraylänge |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float at(int x, int y)` | Wert eines Samples. | `x`: Spalte<br>`y`: Zeile | Höhe (normalisiert bzw. wie in der Quelle) | – |
| `short[] toR16()` | Rückumwandlung in 16-Bit-Ganzzahlen (`round(v · 65535)`); für Ganzzahl-Quellen exakt die Originalwerte. | – | Werte `0..65535` als `short`-Bitmuster | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `float[] samples()` | – | – | – | – |
| `boolean integerSource()` | – | – | – | – |

## `HeightmapLoader`

```text
final class HeightmapLoader
```

Verlustfreier Import von 16-Bit-Ganzzahl- und 32-Bit-Gleitkomma-Heightmaps (`#3834`). • R16 (`.r16`/`.raw`): rohe vorzeichenlose 16-Bit-Werte, zeilenweise; `mapR16` bildet die Datei ohne Kopie als direkten `ByteBuffer` ab (Quelle für `GL_R16`-Textur-Uploads), `loadR16` normalisiert nach `v / 65535`. • OpenEXR (`loadExr`): einkanalige oder mehrkanalige Scanline-Dateien mit `FLOAT`- oder `HALF`-Kanälen und Kompression `NONE`, `ZIPS` oder `ZIP`; gelesen wird der Kanal `Y`, `R`, `Z` oder `H` (in dieser Reihenfolge), sonst der erste. Kachel-, Deep- und Multipart-Dateien sowie die Kompressionen RLE/PIZ/PXR24/B44 werden mit einer Ausnahme abgelehnt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ByteBuffer mapR16(Path file, int width, int height)` | Bildet eine rohe R16-Datei (little-endian) ohne Kopie in den Speicher ab. | `file`: Datei mit `width · height · 2` Bytes<br>`width`: Breite in Samples<br>`height`: Höhe in Samples | direkter, schreibgeschützter `ByteBuffer` (little-endian) | `IOException`: bei Lesefehlern<br>`IllegalArgumentException`: wenn die Dateigröße nicht zu den Maßen passt |
| `static HeightGrid loadR16(ByteBuffer raw, int width, int height, ByteOrder order)` | Liest rohe 16-Bit-Werte und normalisiert sie verlustfrei nach `v / 65535`. | `raw`: Daten ab `position()`, `width · height · 2` Bytes<br>`width`: Breite<br>`height`: Höhe<br>`order`: Byte-Reihenfolge der Quelle | Höhenkarte (Ganzzahl-Quelle) | `IllegalArgumentException`: wenn zu wenig Daten vorliegen |
| `static HeightGrid loadExr(ByteBuffer file)` | Liest eine OpenEXR-Scanline-Datei. | `file`: komplette Datei (ab `position()`) | Höhenkarte mit den unveränderten Gleitkommawerten (Gleitkomma-Quelle) | `IOException`: bei ungültigem oder nicht unterstütztem Format |

## `HeightmapNormals`

```text
final class HeightmapNormals
```

CPU-Referenz der Normal- und Tangent-Map-Erzeugung für Terrain-Kacheln (`#3834`); entspricht Schritt für Schritt dem Fragment-Shader von `GlHeightmapNormalBaker`. Die Steigung wird mit einem 3×3-Sobel-Filter auf den (normalisierten) Höhenwerten bestimmt (`dh/dx = Σ(rechts) − Σ(links)` gewichtet `1-2-1`, geteilt durch `8 · spacing`); Ränder werden geklemmt. Die Normale ist `normalize(−dh/dx, 1, −dh/dz)` und wird als `(nx, nz)` abgelegt (`ny = sqrt(1 − nx² − nz²)`); der Tangent entlang `+x` ist `normalize(1, dh/dx, 0)` und wird als `(tx, ty)` abgelegt (`tz = 0`). Die Berechnung läuft in 32-Bit-Gleitkomma über mehrere Kerne.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[][] bake(HeightGrid grid, double spacing, double heightScale)` | Berechnet Normal- und Tangent-Map. | `grid`: Höhenkarte<br>`spacing`: Sample-Abstand in Metern (`> 0`)<br>`heightScale`: Höhe in Metern, die dem Wert `1.0` entspricht (`> 0`) | `{normals, tangents}`, je `2 · width · height` Floats zeilenweise | `IllegalArgumentException`: bei nicht positivem Abstand oder Maßstab |

## `HeightToNormalPass`

```text
final class HeightToNormalPass
```

Sobel-/Scharr-Normal-Maps aus Graustufen-Höhenkarten für Sprites (`#1460`). Tangent-Space wie bei `SpriteNormalRimLighting`: `+x` rechts, `+y` in Richtung wachsender Zeile der Höhenkarte, `+z` zum Betrachter. Die Normale ist `normalize(−∂h/∂x, −∂h/∂y, 1)`, Ränder werden geklemmt. Für Terrain-Kacheln (y-oben) siehe `HeightmapNormals`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uHeightMap; uniform float uStrength; uniform float uSide; uniform float uCenter; out vec4 fragColor; float h(int dx, int dy) { ivec2 q = clamp(ivec2(gl_FragCoord.xy) + ivec2(dx, dy), ivec2(0), textureSize(uHeightMap, 0) - 1); return texelFetch(uHeightMap, q, 0).r; } void main() { float k = uStrength / (2.0 * (2.0 * uSide + uCenter)); float gx = (uSide * (h(1, -1) - h(-1, -1)) + uCenter * (h(1, 0) - h(-1, 0)) + uSide * (h(1, 1) - h(-1, 1))) * k; float gy = (uSide * (h(-1, 1) - h(-1, -1)) + uCenter * (h(0, 1) - h(0, -1)) + uSide * (h(1, 1) - h(1, -1))) * k; fragColor = vec4(normalize(vec3(-gx, -gy, 1.0)), 1.0); } "` | GLSL-Pendant zu `generate`; Ausgabe ist die unkodierte Normale in RGB (Float-Ziel). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] generate(HeightGrid grid, HeightToNormalPass.Kernel kernel, float strength)` | Erzeugt die Normal-Map. | `grid`: Höhenkarte<br>`kernel`: Ableitungskern<br>`strength`: Höhe in Texeln beim Wert `1` | `3 · width · height` Floats, Einheitsvektoren | – |

## `HeightToNormalPass.Kernel`

```text
static final enum HeightToNormalPass.Kernel
```

Ableitungskern.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOBEL` | 3×3-Sobel (1-2-1). |
| `SCHARR` | 3×3-Scharr (3-10-3), rotationsgenauer. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HeightToNormalPass.Kernel[] values()` | – | – | – | – |
| `static HeightToNormalPass.Kernel valueOf(String name)` | – | `name` | – | – |

## `HexagonBokehPass`

```text
final class HexagonBokehPass implements AutoCloseable
```

Blenden-Bokeh (`#1496`): sammelt je Zielpixel alle Texel der Blendenöffnung (Sechseck oder Kreis), sodass Spitzlichter als gefüllte Scheiben ohne Lücken oder Blöcke erscheinen. Energieerhaltend.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_RADIUS` | `int` | `32` | Größter Blendenradius in Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HexagonBokehPass()` | Kompiliert den Shader. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int targetFbo, int width, int height, float radius, HexagonBokehPass.Aperture aperture)` | Zeichnet die Unschärfe. | `sourceTexture`: HDR-Quelle<br>`targetFbo`: Ziel-Framebuffer<br>`width`: Breite<br>`height`: Höhe<br>`radius`: Zerstreuungskreis in Pixeln, `0..``{@value #MAX_RADIUS}`<br>`aperture`: Blendenform | – | – |
| `void close()` | – | – | – | – |

## `HexagonBokehPass.Aperture`

```text
static final enum HexagonBokehPass.Aperture
```

Blendenform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEXAGON` | Sechseck mit Ecken auf der Waagerechten. |
| `CIRCLE` | Kreisscheibe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HexagonBokehPass.Aperture[] values()` | – | – | – | – |
| `static HexagonBokehPass.Aperture valueOf(String name)` | – | `name` | – | – |

## `HexBokehDofPass`

```text
final class HexBokehDofPass implements AutoCloseable
```

Tiefenunschärfe aus Blende, Brennweite und Fokusdistanz mit CoC-Tile-Max und sechseckigem Gather (`#1690`). Ein Tile-Pass sammelt den größten Vordergrund-CoC je Kachel; der Gather weitet ihn auf die Nachbarkacheln aus, damit unscharfer Vordergrund weich über scharfe Flächen ausläuft.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TILE` | `int` | `16` | Kachelgröße und zugleich größter CoC-Radius in Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HexBokehDofPass(int width, int height)` | Legt die Kacheltextur an. | `width`: Bildbreite<br>`height`: Bildhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double cocRadius(double focalMm, double fStop, double focusM, double depthM, int imageHeight)` | CoC-Radius in Pixeln nach der Dünnlinsen-Formel (negativ = vor der Fokusebene). | `focalMm`: Brennweite<br>`fStop`: Blendenzahl<br>`focusM`: Fokusdistanz in Metern<br>`depthM`: Objektdistanz in Metern<br>`imageHeight`: Bildhöhe in Pixeln (24 mm Sensorhöhe) | Radius, auf `TILE` begrenzt | – |
| `void render(int colorTexture, int linearDepthTexture, int targetFbo, double focalMm, double fStop, double focusM)` | Rendert die Tiefenunschärfe. | `colorTexture`: Szene<br>`linearDepthTexture`: Distanz in Metern (R-Kanal, Float)<br>`targetFbo`: Ziel<br>`focalMm`: Brennweite<br>`fStop`: Blendenzahl<br>`focusM`: Fokusdistanz in Metern | – | – |
| `void close()` | – | – | – | – |

## `HierarchicalPathfinder2D`

```text
final class HierarchicalPathfinder2D
```

HPA\*-Pfadsuche (`#1140`): Das Gitter wird in Cluster zerlegt, Übergänge an den Clustergrenzen werden zu Portalknoten, deren Wege innerhalb eines Clusters vorberechnet sind. Eine Anfrage verbindet nur Start und Ziel mit ihren Clustern, sucht im Portalgraphen (gewichtetes A\*) und liefert sofort den ersten Schritt; spätere Abschnitte verfeinert `refine`. Schrittkosten 10 gerade, 14 diagonal ohne Eckenschneiden. Nach Gitteränderungen neu erzeugen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HierarchicalPathfinder2D(GridPathfinder2D.GridMap grid, int clusterSize)` | Berechnet den Portalgraphen. | `grid`: Gitter<br>`clusterSize`: Kantenlänge eines Clusters (≥ 4) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HierarchicalPathfinder2D.Route find(GridPathfinder2D.GridCell start, GridPathfinder2D.GridCell goal)` | Plant eine Route. | `start`: Start<br>`goal`: Ziel | Route oder `null`, wenn unerreichbar | – |
| `List<GridPathfinder2D.GridCell> refine(GridPathfinder2D.GridCell a, GridPathfinder2D.GridCell b)` | Verfeinert einen Abschnitt zwischen zwei aufeinanderfolgenden Portalkacheln. | `a`: Anfang<br>`b`: Ende (im selben Cluster oder direkt benachbart) | Kacheln von `a` bis `b` | – |

## `HierarchicalPathfinder2D.Route`

```text
static final record HierarchicalPathfinder2D.Route
```

Ergebnis einer Anfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `firstStep` | `GridPathfinder2D.GridCell` | erster Bewegungsvektor in Kacheln (`-1..1`), als Kachel kodiert |
| `portals` | `List<GridPathfinder2D.GridCell>` | Start, durchlaufene Portalkacheln, Ziel |
| `cost` | `int` | Wegkosten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Route(GridPathfinder2D.GridCell firstStep, List<GridPathfinder2D.GridCell> portals, int cost)` | – | `firstStep`<br>`portals`<br>`cost` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GridPathfinder2D.GridCell firstStep()` | – | – | – | – |
| `List<GridPathfinder2D.GridCell> portals()` | – | – | – | – |
| `int cost()` | – | – | – | – |

## `HingeConstraint2D`

```text
final record HingeConstraint2D
```

Winkelschranke eines 2D-IK-Gelenks (`#1080`): der Winkel eines Segments relativ zu seinem Elternsegment bleibt im Intervall `[minDeg, maxDeg]`. Wird von `FabrikSolver2D` und `CcdIkSolver2D` angewendet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minDeg` | `double` | kleinster Winkel in Grad, mindestens `-180` |
| `maxDeg` | `double` | größter Winkel in Grad, höchstens `180` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HingeConstraint2D(double minDeg, double maxDeg)` | Prüft die Grenzen. | `minDeg`<br>`maxDeg` | `IllegalArgumentException`: wenn nicht `-180 <= minDeg <= maxDeg <= 180` gilt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double clamp(double radians)` | Klemmt einen Winkel auf die nächstgelegene gültige Stellung. | `radians`: Winkel in Radiant (beliebig oft umlaufend) | gültiger Winkel in Radiant | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minDeg()` | – | – | – | – |
| `double maxDeg()` | – | – | – | – |

## `HiZOcclusionCuller`

```text
final class HiZOcclusionCuller
```

Zweiphasiges Hi-Z-Occlusion-Culling für verdeckte 3D-Geometrie (`#1629`). Je Frame: • Phase 1: Jede Mesh-AABB wird gegen die Hi-Z-Pyramide des Vorframes (mit der View-Projektion des Vorframes) getestet; alle nicht verdeckten Objekte werden gezeichnet. • Aus dem Tiefenpuffer dieser Objekte entsteht die aktuelle Hi-Z-Pyramide (`HiZPyramid`). • Phase 2: Die in Phase 1 aussortierten Objekte werden gegen die aktuelle Pyramide mit der aktuellen View-Projektion erneut getestet; neu enthüllte Nachzügler werden nachgezeichnet. • Der finale Tiefenpuffer wird die Pyramide des nächsten Frames. Der Test einer AABB ist konservativ (acht Ecken → Bildschirmrechteck, Mip-Ebene mit höchstens 2×2 überdeckten Texeln, nächster Ecktiefenwert gegen den fernsten Pyramidenwert); Objekte am Nahclipping, außerhalb des Tiefenbereichs oder ohne Verlauf gelten als sichtbar. Ein in Phase 2 verworfenes Objekt ist von der Geometrie aus Phase 1 verdeckt und damit auch im vollständigen Bild unsichtbar — das Endbild ist identisch zum Zeichnen aller Objekte, es gibt kein Popping. Im allerersten Frame (kein Verlauf) wird alles gezeichnet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BIAS` | `float` | `2.0E-6` | Standard-Tiefenversatz (Fensterkoordinaten), um den Test gegen Rundungsfehler abzusichern. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HiZOcclusionCuller(int width, int height, HiZPyramid.Convention convention)` | Erzeugt einen Culler ohne Verlauf. | `width`: Breite des Tiefenpuffers<br>`height`: Höhe des Tiefenpuffers<br>`convention`: Tiefenkonvention (Reversed-Z empfohlen) | – |
| `HiZOcclusionCuller(int width, int height, HiZPyramid.Convention convention, float bias)` | Erzeugt einen Culler ohne Verlauf mit explizitem Tiefenversatz. | `width`: Breite des Tiefenpuffers<br>`height`: Höhe des Tiefenpuffers<br>`convention`: Tiefenkonvention<br>`bias`: Tiefenversatz in Fensterkoordinaten (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset()` | Verwirft den Verlauf (z. B. nach Kameraschnitt); der nächste Frame zeichnet alles in Phase 1. | – | – | – |
| `HiZOcclusionCuller.FrameStats frame(List<HiZOcclusionCuller.Occludee> objects, float[] viewProj, HiZOcclusionCuller.Renderer renderer)` | Führt einen Frame aus. | `objects`: alle cullbaren Objekte<br>`viewProj`: View-Projektion des Frames (Spaltenhauptordnung, 16 Floats)<br>`renderer`: Renderer | Statistik | – |
| `boolean isOccluded(HiZPyramid pyramid, float[] viewProj, HiZOcclusionCuller.Occludee object)` | Konservativer Verdeckungstest einer AABB gegen eine Hi-Z-Pyramide. | `pyramid`: Pyramide (gleiche Konvention wie dieser Culler)<br>`viewProj`: View-Projektion, mit der die Pyramide entstanden ist<br>`object`: Objekt | `true`, wenn die AABB garantiert vollständig verdeckt ist | – |

## `HiZOcclusionCuller.FrameStats`

```text
static final record HiZOcclusionCuller.FrameStats
```

Ergebnis eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `total` | `int` | Anzahl aller Objekte |
| `phase1Drawn` | `int` | in Phase 1 gezeichnete Objekte |
| `phase2Drawn` | `int` | in Phase 2 nachgezeichnete Objekte (Nachzügler) |
| `culled` | `int` | nicht gezeichnete (verdeckte) Objekte |
| `drawnIds` | `int[]` | alle gezeichneten Objekt-IDs in Zeichenreihenfolge |
| `hadHistory` | `boolean` | ob ein Vorframe-Hi-Z vorlag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameStats(int total, int phase1Drawn, int phase2Drawn, int culled, int[] drawnIds, boolean hadHistory)` | – | `total`<br>`phase1Drawn`<br>`phase2Drawn`<br>`culled`<br>`drawnIds`<br>`hadHistory` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int effectiveDrawCalls()` | Liefert die effektiven Draw-Calls. | – | Phase 1 + Phase 2 | – |
| `double drawCallReduction()` | Liefert die Einsparung gegenüber dem Zeichnen aller Objekte. | – | Anteil `0..1` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int total()` | – | – | – | – |
| `int phase1Drawn()` | – | – | – | – |
| `int phase2Drawn()` | – | – | – | – |
| `int culled()` | – | – | – | – |
| `int[] drawnIds()` | – | – | – | – |
| `boolean hadHistory()` | – | – | – | – |

## `HiZOcclusionCuller.Occludee`

```text
static final record HiZOcclusionCuller.Occludee
```

Cullbares Objekt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Objekt-ID (`> 0`) |
| `min` | `float[]` | Weltraum-AABB-Minimum `(x, y, z)` |
| `max` | `float[]` | Weltraum-AABB-Maximum `(x, y, z)` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Occludee(int id, float[] min, float[] max)` | Prüft die Eingaben. | `id`: Objekt-ID<br>`min`: Minimum<br>`max`: Maximum | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `float[] min()` | – | – | – | – |
| `float[] max()` | – | – | – | – |

## `HiZOcclusionCuller.Renderer`

```text
static interface HiZOcclusionCuller.Renderer
```

Zeichen-Rückruf des Renderers; ein Aufruf entspricht den Draw-Calls der übergebenen Objekte.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginFrame()` | Beginnt einen Frame: leert Tiefe und Farbe. | – | – | – |
| `void draw(int[] ids)` | Zeichnet Objekte in den aktuellen Tiefenpuffer. | `ids`: Objekt-IDs | – | – |
| `float[] readDepth()` | Liefert den aktuellen Tiefenpuffer (Zeile 0 zuerst, `width · height`). | – | Tiefenwerte | – |

## `HiZOcclusionCuller.SoftwareRenderer`

```text
static final class HiZOcclusionCuller.SoftwareRenderer implements HiZOcclusionCuller.Renderer
```

Software-Renderer (CPU, ohne GPU): rastert Objekt-AABBs (vor der Kamera) als je 12 Dreiecke in einen `DepthBuffer` mit Objekt-IDs. Dient als Headless-Fallback und als Referenz für Tests.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoftwareRenderer(int width, int height, ReversedZDepth.DepthMode mode, float[] viewProj, List<HiZOcclusionCuller.Occludee> scene)` | Erzeugt den Renderer. | `width`: Breite<br>`height`: Höhe<br>`mode`: Tiefenmodus des Puffers<br>`viewProj`: View-Projektion<br>`scene`: alle Objekte (Zugriff über die ID) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginFrame()` | – | – | – | – |
| `void draw(int[] ids)` | – | `ids` | – | – |
| `float[] readDepth()` | – | – | – | – |
| `int id(int x, int y)` | Liefert die Objekt-ID eines Pixels des aktuellen Bildes. | `x`: Spalte<br>`y`: Zeile | ID oder `0` | – |

## `HiZPyramid`

```text
final class HiZPyramid
```

Hierarchical-Z-Tiefenpyramide (`#1628`) mit konservativen Fernwerten: Nach dem Depth-Pre-Pass entsteht eine log2-Mip-Kette, in der jeder Texel von Mip `k+1` exakt der fernste Wert der vier Vorgänger-Texel (2×2-Block in Mip `k`) ist — `max` bei klassischer Tiefe, `min` bei Reversed-Z (`near = 1`, `far = 0`). Damit gilt für Occlusion-Culling und SSR-Raymarching: ein Objekt, dessen nächster Tiefenwert hinter dem Pyramidenwert liegt, ist garantiert vollständig verdeckt. Mip-Größen sind `max(1, w/2) × max(1, h/2)` (ganzzahlig abgerundet, wie es eine GL-Mip-Kette verlangt) bis `1×1`. Bei gerader Größe sind es exakt die vier Vorgänger; bei ungerader Breite/Höhe deckt der letzte Zieltexel einer Zeile/Spalte zusätzlich den überzähligen Randtexel ab (bis zu 3×3 Vorgänger), sodass nie ein Quelltexel unberücksichtigt bleibt und die Pyramide konservativ bleibt. Die Klasse enthält die CPU-Referenz (`build`) und denselben Algorithmus als GLSL-Shader (`FRAGMENT_SHADER_GLSL`); `GlBuilder` erzeugt die Pyramide als `R32F`-Textur mit allen Mips auf der GPU (nur GL 3.3-Funktionen).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader: Vollbilddreieck ohne Vertexdaten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSrc; uniform ivec2 uSrcSize; uniform ivec2 uDstSize; uniform int uReversed; out vec4 fragColor; void main() { ivec2 d = ivec2(gl_FragCoord.xy); ivec2 s = min(d * 2, uSrcSize - 1); ivec2 e = ivec2(d.x == uDstSize.x - 1 ? uSrcSize.x - 1 : s.x + 1, d.y == uDstSize.y - 1 ? uSrcSize.y - 1 : s.y + 1); float r = texelFetch(uSrc, s, 0).r; for (int y = s.y; y <= e.y; y++) { for (int x = s.x; x <= e.x; x++) { float v = texelFetch(uSrc, ivec2(x, y), 0).r; r = uReversed != 0 ? min(r, v) : max(r, v); } } fragColor = vec4(r, 0.0, 0.0, 1.0); } "` | Fragment-Shader: fernster Wert des 2×2-Blocks (letzter Zieltexel einer ungeraden Zeile/Spalte: bis 3 breit). `uSrc` ist der Vorgänger-Mip (Basisebene der Textur). |
| `COPY_FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSrc; out vec4 fragColor; void main() { fragColor = vec4(texelFetch(uSrc, ivec2(gl_FragCoord.xy), 0).r, 0.0, 0.0, 1.0); } "` | Fragment-Shader der Kopie von Level 0 (Tiefentextur → `R32F`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HiZPyramid build(float[] depth, int width, int height, HiZPyramid.Convention convention)` | Baut die Pyramide aus einem Tiefenpuffer (CPU-Referenz). | `depth`: Tiefenwerte, Zeile 0 zuerst (`width · height`)<br>`width`: Breite<br>`height`: Höhe<br>`convention`: Tiefenkonvention | Pyramide mit allen Mips bis `1×1` | `IllegalArgumentException`: bei ungültiger Größe oder Länge |
| `int levels()` | Liefert die Anzahl der Mip-Ebenen (`floor(log2(max(w, h))) + 1`). | – | Ebenen | – |
| `int width(int level)` | Liefert die Breite einer Ebene. | `level`: Mip-Ebene | Breite | – |
| `int height(int level)` | Liefert die Höhe einer Ebene. | `level`: Mip-Ebene | Höhe | – |
| `float get(int level, int x, int y)` | Liefert den Tiefenwert eines Texels. | `level`: Mip-Ebene<br>`x`: Spalte<br>`y`: Zeile | konservativer Fernwert | – |
| `float[] level(int level)` | Liefert eine Kopie einer Ebene. | `level`: Mip-Ebene | Werte, Zeile 0 zuerst | – |
| `HiZPyramid.Convention convention()` | Liefert die Tiefenkonvention. | – | Konvention | – |

## `HiZPyramid.Convention`

```text
static final enum HiZPyramid.Convention
```

Tiefenkonvention, die festlegt, welcher Wert „fern“ ist.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDARD` | Klassisch (`near = 0`, `far = 1`): fern = `max`. |
| `REVERSED_Z` | Reversed-Z (`near = 1`, `far = 0`): fern = `min`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HiZPyramid.Convention[] values()` | – | – | – | – |
| `static HiZPyramid.Convention valueOf(String name)` | – | `name` | – | – |
| `float farther(float a, float b)` | Liefert den ferneren von zwei Tiefenwerten. | `a`: Wert A<br>`b`: Wert B | der fernere Wert | – |
| `float nearer(float a, float b)` | Liefert den näheren von zwei Tiefenwerten. | `a`: Wert A<br>`b`: Wert B | der nähere Wert | – |
| `boolean isBehind(float a, float b)` | Prüft, ob `a` strikt weiter entfernt ist als `b`. | `a`: Wert A<br>`b`: Wert B | `true`, wenn `a` hinter `b` liegt | – |

## `HiZPyramid.GlBuilder`

```text
static final class HiZPyramid.GlBuilder implements AutoCloseable
```

GPU-Aufbau der Pyramide als `R32F`-Textur mit allen Mips (aktueller GL-Kontext). Jede Ebene wird in einem eigenen Vollbild-Pass aus der vorherigen gerechnet; beim Lesen sind `GL_TEXTURE_BASE_LEVEL` und `GL_TEXTURE_MAX_LEVEL` auf die Quellebene begrenzt (kein Feedback-Loop).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlBuilder(int width, int height, HiZPyramid.Convention convention)` | Legt die Pyramiden-Textur und die Shader an. | `width`: Breite der Tiefentextur<br>`height`: Höhe der Tiefentextur<br>`convention`: Tiefenkonvention | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int levels()` | Liefert die Zahl der Mip-Ebenen. | – | Ebenen | – |
| `int texture()` | Liefert die GL-Textur-ID der Pyramide (`R32F`, alle Mips; Basis-/Max-Level sind nach `build` zurückgesetzt). | – | Textur-ID | – |
| `void build(int depthTexture)` | Baut die Pyramide aus einer Tiefentextur (z. B. `DEPTH_COMPONENT32F` nach dem Depth-Pre-Pass; Vergleichsmodus aus, Filter `NEAREST`). | `depthTexture`: Tiefentextur gleicher Größe | – | – |
| `void close()` | – | – | – | – |

## `HologramDissolve`

```text
final class HologramDissolve
```

Hologramm-Aufbau (`#1770`, CPU-Modell): Ein `dissolveProgress` von `0.0` bis `1.0` baut das Hologramm von der Basis (Höhe 0) bis zum Scheitel (Höhe 1) auf. Eine leuchtende Schnittkante wandert mit dem Fortschritt mit. Dazu gehören Fresnel-Randleuchten und Scanlines.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EDGE_WIDTH` | `double` | `0.06` | Halbe Breite der leuchtenden Schnittkante in normierter Höhe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HologramDissolve(double progress)` | Erzeugt ein Hologramm mit dem gegebenen Aufbaustand. | `progress`: Fortschritt, geklemmt auf `[0, 1]` | `IllegalArgumentException`: wenn `progress` nicht endlich ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setProgress(double progress)` | Setzt den Aufbaustand. | `progress`: Fortschritt, geklemmt auf `[0, 1]` | – | `IllegalArgumentException`: wenn `progress` nicht endlich ist |
| `double progress()` | Liefert den Aufbaustand. | – | Fortschritt in `[0, 1]` | – |
| `boolean isVisible(double heightFraction)` | Prüft, ob eine Höhe bereits aufgebaut ist. Bei Fortschritt 0 ist nichts sichtbar, bei 1 alles. | `heightFraction`: normierte Höhe in `[0, 1]` (0 = Basis, 1 = Scheitel) | `true`, wenn die Höhe sichtbar ist | – |
| `double edgeGlow(double heightFraction)` | Liefert die Helligkeit der leuchtenden Schnittkante an einer Höhe: `1` genau an der Front, `0` ausserhalb von `EDGE_WIDTH`. | `heightFraction`: normierte Höhe in `[0, 1]` | Kantenhelligkeit in `[0, 1]` | – |
| `static double fresnelRim(double nDotV, double power)` | Berechnet die Fresnel-Randleuchte: `0` bei senkrechter Sicht, `1` bei streifendem Blick. | `nDotV`: Skalarprodukt von Normale und Blickrichtung<br>`power`: Exponent (`> 0`), größer heißt schmalere Kante | Randleuchte in `[0, 1]` | `IllegalArgumentException`: wenn `power` nicht positiv ist |
| `static double scanline(double heightFraction, double time, double frequency)` | Berechnet eine wandernde Scanline-Helligkeit. | `heightFraction`: normierte Höhe in `[0, 1]`<br>`time`: Zeit in Sekunden<br>`frequency`: Linien pro Höheneinheit | Helligkeit in `[0, 1]` | – |

## `IdleMicroMotion`

```text
final class IdleMicroMotion
```

Additive Idle-Pose-Schicht für Atmung, Blinzeln und Kopfmikrobewegungen (`#1183`). Die Schicht addiert ihre Offsets auf ein Pose-Array und überschreibt nichts: Bei Gewicht `0` bleibt die Basispose bitgenau unverändert. Die Atmung ist eine periodische Sinuswelle mit fester Periode; die Kopfbewegung nutzt eine deterministische, glatt interpolierte Wertrauschfunktion als Perlin-artigen Offset. Das Blinzeln ist ein kurzer periodischer Impuls mit fester Frequenz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BREATH_PERIOD` | `double` | `4.0` | Periode der Atmung in Sekunden. |
| `BLINK_INTERVAL` | `double` | `3.5` | Abstand der Blinzelimpulse in Sekunden. |
| `BLINK_DURATION` | `double` | `0.15` | Dauer eines Blinzelimpulses in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IdleMicroMotion(int chestChannel, int headChannel, int blinkChannel, double breathAmplitude)` | Erzeugt die Idle-Schicht für drei Pose-Kanäle. | `chestChannel`: Index des Brustkorb-Kanals im Pose-Array<br>`headChannel`: Index des Kopf-Kanals im Pose-Array<br>`blinkChannel`: Index des Blinz-Kanals im Pose-Array<br>`breathAmplitude`: Amplitude der Atmung, nicht negativ | `IllegalArgumentException`: bei negativen Kanalindizes oder Amplitude |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(float[] pose, double timeSeconds, float weight)` | Addiert die Idle-Offsets gewichtet auf das Pose-Array. | `pose`: Pose-Array, wird additiv verändert<br>`timeSeconds`: Zeit in Sekunden<br>`weight`: Gewicht in `[0, 1]`, wird begrenzt | – | – |
| `double breathOffset(double timeSeconds)` | Liefert den Atem-Offset des Brustkorbs. | `timeSeconds`: Zeit in Sekunden | Offset mit Periode `BREATH_PERIOD` | – |
| `double blinkOffset(double timeSeconds)` | Liefert den Blinz-Offset: ein kurzer negativer Halbsinus-Impuls alle `BLINK_INTERVAL` Sekunden. | `timeSeconds`: Zeit in Sekunden | Offset in `[-1, 0]` | – |
| `double headOffset(double timeSeconds)` | Liefert den Kopf-Offset als glatt interpolierte Wertrauschfunktion. | `timeSeconds`: Zeit in Sekunden | Offset im Bereich `[-HEAD_AMPLITUDE, HEAD_AMPLITUDE]` | – |

## `IndexedPaletteSprite`

```text
final class IndexedPaletteSprite implements AutoCloseable
```

Palette-Swap-Sprite (`#1500`): eine R8-Indextextur plus eine Palettentextur mit einer Zeile je Outfit, Teamfarbe oder Tageszeit. Ein Sprite wird mit genau einem Draw-Call gezeichnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IndexedPaletteSprite(int width, int height, byte[] indices, int[][] palettes)` | Lädt Indexbild und Paletten. | `width`: Sprite-Breite<br>`height`: Sprite-Höhe<br>`indices`: Palettenindex je Pixel, erste Zeile unten<br>`palettes`: je Zeile bis zu 256 Farben `0xAARRGGBB` | `IllegalArgumentException`: bei falschen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int paletteRow, float x, float y, float w, float h)` | Zeichnet das Sprite in den gebundenen Framebuffer. | `paletteRow`: Palettenzeile<br>`x`: linke Kante in NDC<br>`y`: untere Kante in NDC<br>`w`: Breite in NDC<br>`h`: Höhe in NDC | – | – |
| `int drawCalls()` | Anzahl der bisher abgesetzten Draw-Calls. | – | Zähler | – |
| `void close()` | – | – | – | – |

## `IndirectCountSubmitter`

```text
final class IndirectCountSubmitter
```

Reicht vom Culling erzeugte Draw-Listen mit genau einem Indirect-Count-Aufruf je Material-Bucket ein (`#4651`). Puffer-Layout wie bei `vkCmdDrawIndexedIndirectCount`: je Bucket ein fester Bereich aus `VkDrawIndexedIndirectCommand`s (5 × 32 Bit) und ein 32-Bit-Zähler. Das Culling schreibt beides; der Submitter kennt nur Offsets und Kapazitäten und liest die Puffer nie (kein CPU-Readback). Das Projekt hat keine Vulkan-Anbindung: `Backend` ist die Schnittstelle dafür, `cullReference` die headless Referenz des Compute-Culling-Passes und `GlInstancedBucketBackend` der OpenGL-4.1-Ersatz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COMMAND_BYTES` | `int` | `20` | Bytes je `VkDrawIndexedIndirectCommand`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IndirectCountSubmitter(int[] bucketCapacities)` | Legt die festen Bucket-Bereiche an. | `bucketCapacities`: maximale Objekte je Material-Bucket (jeweils ≥ 0) | `IllegalArgumentException`: bei negativer Kapazität |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int firstSlot(int bucket)` | Erster Command-Slot eines Buckets. | `bucket`: Bucket | Slot-Index | – |
| `int commandBufferBytes()` | Größe des Command-Puffers. | – | Bytes | – |
| `int countBufferBytes()` | Größe des Zähler-Puffers. | – | Bytes | – |
| `int submit(IndirectCountSubmitter.Backend backend)` | Reicht je Bucket mit Kapazität &gt; 0 genau einen Draw ein. | `backend`: Backend | Anzahl der Draw-Aufrufe | – |
| `void cullReference(float[] spheres, int[] bucketOf, float[] planes, int indexCount, ByteBuffer commands, ByteBuffer counts)` | Headless Referenz des Culling-Passes: Kugel-gegen-Frustum, schreibt je sichtbarem Objekt ein Command (`instanceCount = 1`, `firstInstance =` Objektindex) und die Zähler. | `spheres`: `x, y, z, radius` je Objekt<br>`bucketOf`: Bucket je Objekt<br>`planes`: Ebenen `nx, ny, nz, d` (innen: `n·p + d ≥ -radius`)<br>`indexCount`: Indizes je Mesh<br>`commands`: Command-Puffer mit `commandBufferBytes()` Bytes<br>`counts`: Zähler-Puffer mit `countBufferBytes()` Bytes | – | `IllegalStateException`: wenn ein Bucket mehr sichtbare Objekte als Kapazität erhält |

## `IndirectCountSubmitter.Backend`

```text
static interface IndirectCountSubmitter.Backend
```

Grafik-Backend.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bindMaterial(int bucket)` | Bindet Pipeline und Deskriptoren eines Buckets. | `bucket`: Material-Bucket | – | – |
| `void drawIndexedIndirectCount(long commandByteOffset, long countByteOffset, int maxDrawCount, int stride)` | Entspricht `vkCmdDrawIndexedIndirectCount`. | `commandByteOffset`: Offset der Commands des Buckets<br>`countByteOffset`: Offset des Zählers<br>`maxDrawCount`: Kapazität des Buckets<br>`stride`: Abstand der Commands in Bytes | – | – |

## `InertialBlender`

```text
final class InertialBlender
```

Inertialisierungs-Übergänge (`#4830`): statt zwei Quellen zu überblenden wird nur noch das Ziel ausgewertet und die Differenz zur zuletzt gezeigten Pose quintisch auf null abgebaut. Beim Übergang werden je Bone Differenz `x0` und Differenzgeschwindigkeit `v0` aus den letzten zwei Ausgabeposen und zwei Zielposen bestimmt. Die Abklingkurve ist `x(s) = x0·(1 − 10s³ + 15s⁴ − 6s⁵) + v0·T·(s − 6s³ + 8s⁴ − 3s⁵)` mit `s = t/T`: Startwert und -geschwindigkeit entsprechen der laufenden Bewegung, am Ende sind Wert, Geschwindigkeit und Beschleunigung null. Rotationen werden über den Vektoranteil der Differenzquaternion abgebaut (keine Winkelfunktionen je Bone). Ein erneuter Übergang während des Abklingens ist erlaubt. Nicht thread-sicher. Ablauf je Frame: Zielpose auswerten, `apply` aufrufen. Zum Wechseln vorher `transition` mit der Zielpose zum Zeitpunkt des letzten und des vorletzten Frames aufrufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InertialBlender(SkeletonAsset skeleton)` | Erzeugt einen Blender für einen Charakter. | `skeleton`: Skelett | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isActive()` | Ob gerade eine Differenz abklingt. | – | `true` während des Übergangs | – |
| `void transition(PoseBuffer targetAtLast, int lastPose, PoseBuffer targetBefore, int beforePose, float seconds)` | Startet einen Übergang auf ein neues Ziel. | `targetAtLast`: Zielpose zum Zeitpunkt des zuletzt ausgegebenen Frames<br>`lastPose`: Pose-Index darin<br>`targetBefore`: Zielpose einen Frame davor<br>`beforePose`: Pose-Index darin<br>`seconds`: Abklingdauer (&gt; 0) | – | `IllegalStateException`: wenn noch keine zwei Frames ausgegeben wurden<br>`IllegalArgumentException`: bei Dauer ≤ 0 |
| `void apply(PoseBuffer pose, int index, float dt)` | Addiert die abklingende Differenz auf die Zielpose und merkt sich das Ergebnis. | `pose`: Zielpose dieses Frames (wird verändert)<br>`index`: Pose-Index<br>`dt`: Zeitschritt seit dem letzten Frame in Sekunden (&gt; 0) | – | – |

## `InfluenceVolumeGizmo`

```text
final class InfluenceVolumeGizmo
```

Gizmo mit Kanten-Griffen für Decal-, Probe- und Portal-Volumen (`#1685`). Das Volumen ist ein orientierter Quader (Mitte, Rotation, halbe Ausdehnungen) mit Falloff-Hülle. Eine Portal-Ebene ist ein Quader mit Ausdehnung `0` in Z. Wird eine Kante gezogen, ändern sich nur die zwei Ausdehnungen quer zur Kante, symmetrisch um die Mitte: Die Position bleibt unverändert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InfluenceVolumeGizmo(Vector3f center, Quaternionf rotation, Vector3f extents, float falloff)` | Erzeugt das Gizmo. | `center`: Mitte (Probe-Position)<br>`rotation`: Orientierung<br>`extents`: halbe Ausdehnungen<br>`falloff`: Breite der Falloff-Hülle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vector3f center()` | Liefert: Mitte des Volumens. | – | Mitte des Volumens | – |
| `Vector3f extents()` | Liefert: halbe Ausdehnungen. | – | halbe Ausdehnungen | – |
| `static List<InfluenceVolumeGizmo.Edge> edges()` | Liefert: alle zwölf Kanten. | – | alle zwölf Kanten | – |
| `Vector3f[] edgeSegment(InfluenceVolumeGizmo.Edge edge, boolean hull)` | Endpunkte einer Kante in Weltkoordinaten. | `edge`: Kante<br>`hull`: `true` für die Falloff-Hülle | Anfang und Ende | – |
| `InfluenceVolumeGizmo.Edge pick(Vector3f origin, Vector3f direction, float tolerance)` | Wählt die Kante, die dem Strahl am nächsten liegt. | `origin`: Strahlursprung<br>`direction`: Strahlrichtung<br>`tolerance`: größter erlaubter Abstand | Kante oder `null` | – |
| `void drag(InfluenceVolumeGizmo.Edge edge, Vector3f worldPoint)` | Zieht eine Kante auf den Punkt unter dem Mauszeiger. | `edge`: gezogene Kante<br>`worldPoint`: Zielpunkt in Weltkoordinaten | – | – |
| `List<Vector3f> falloffPreview()` | Linien der Falloff-Vorschau (je Kante Anfang und Ende). | – | 24 Punkte der Hülle | – |

## `InfluenceVolumeGizmo.Edge`

```text
static final record InfluenceVolumeGizmo.Edge
```

Kanten-Griff.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `axis` | `int` | Achse der Kante (0 = X, 1 = Y, 2 = Z) |
| `signA` | `int` | Vorzeichen auf der ersten Querachse |
| `signB` | `int` | Vorzeichen auf der zweiten Querachse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(int axis, int signA, int signB)` | – | `axis`<br>`signA`<br>`signB` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int axis()` | – | – | – | – |
| `int signA()` | – | – | – | – |
| `int signB()` | – | – | – | – |

## `InstancedMeshNode`

```text
final class InstancedMeshNode
```

Hardware-instanced 3D mesh node rendering hundreds or thousands of identical forest trees, pillars, or candles in a single `glDrawElementsInstanced` batch (`#0282`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLOATS_PER_MATRIX` | `int` | `16` | Number of floats stored per column-major 4x4 instance model matrix. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InstancedMeshNode(String id, Mesh3D mesh, Material3D material)` | Creates an `InstancedMeshNode` sharing one `Mesh3D` and `Material3D`. | `id`: unique batch node identifier<br>`mesh`: shared 3D mesh geometry<br>`material`: shared surface material | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `InstancedMeshNode addInstance(Matrix4f transform)` | Adds an instance world transform matrix to the batch. | `transform`: 4x4 model matrix (copied defensively) | `this` for fluent chaining | – |
| `InstancedMeshNode addInstance(float x, float y, float z, float yawDeg, float scale)` | Convenience helper appending a translated, Y-rotated, uniformly scaled instance. | `x`: world X<br>`y`: world Y<br>`z`: world Z<br>`yawDeg`: Y rotation in degrees<br>`scale`: uniform scale factor | `this` for fluent chaining | – |
| `void clearInstances()` | Clears all registered instance transforms. | – | – | – |
| `float[] packInstanceMatrices()` | Packs all instance 4x4 model matrices into a contiguous column-major buffer suitable for instanced VBO streaming (\`glVertexAttribDivisor\`) and updates `getLastStats()`. | – | flat `float[instanceCount * 16]` matrix buffer | – |
| `InstancedMeshNode.InstancedBatchStats submitInstancedDraw(boolean vaoBound)` | Prepares the packed matrix buffer and executes a single `GL31.glDrawElementsInstanced` call when an OpenGL 3.3 context with an active VAO is bound (`#0282`). | `vaoBound`: `true` if caller bound the mesh VAO and instanced matrix VBO | `InstancedBatchStats` for this submission | – |
| `String getId()` | Returns node identifier. | – | identifier | – |
| `Mesh3D getMesh()` | Returns shared `Mesh3D`. | – | shared mesh | – |
| `Material3D getMaterial()` | Returns shared `Material3D`. | – | shared material | – |
| `List<Matrix4f> getInstanceTransforms()` | Returns immutable copy of all instance transforms. | – | list of 4x4 model matrices | – |
| `int getInstanceCount()` | Returns instance count. | – | number of instances | – |
| `InstancedMeshNode.InstancedBatchStats getLastStats()` | Returns batch packing &amp; draw-call metrics from the latest submission. | – | `InstancedBatchStats` | – |

## `InstancedMeshNode.InstancedBatchStats`

```text
static final record InstancedMeshNode.InstancedBatchStats
```

Performance and draw-call batch telemetry recorded on submission.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `instanceCount` | `int` | number of visible instances packed |
| `drawCallCount` | `int` | total OpenGL instanced draw calls submitted (`1` when non-empty) |
| `prepareTimeMs` | `double` | CPU transform-packing time in milliseconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InstancedBatchStats(int instanceCount, int drawCallCount, double prepareTimeMs)` | – | `instanceCount`<br>`drawCallCount`<br>`prepareTimeMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int instanceCount()` | – | – | – | – |
| `int drawCallCount()` | – | – | – | – |
| `double prepareTimeMs()` | – | – | – | – |

## `InteriorMapping`

```text
final class InteriorMapping
```

Parallax-Interior-Mapping (`#1771`, CPU-Modell des Fragment-Shaders): Ein Strahl aus der Blickrichtung trifft auf einem Fensterquad den Innenraum, eine Box der Tiefe `roomDepth`. Die Funktion liefert die Wand, Decke oder Boden, die der Strahl zuerst trifft, und die Trefferposition darauf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InteriorMapping.Hit trace(double u, double v, double dirX, double dirY, double dirZ, double roomDepth)` | Verfolgt einen Strahl vom Fenster in die Box `[0, 1] x [0, 1] x [0, roomDepth]`. | `u`: Fensterposition horizontal in `[0, 1]`<br>`v`: Fensterposition vertikal in `[0, 1]`<br>`dirX`: Strahlrichtung horizontal (tangentiale Einheiten je Tiefe)<br>`dirY`: Strahlrichtung vertikal<br>`dirZ`: Strahlrichtung in den Raum hinein (`> 0`)<br>`roomDepth`: Tiefe des Raums (`> 0`) | Trefferinformation auf der zuerst getroffenen Fläche | `IllegalArgumentException`: wenn `dirZ` oder `roomDepth` nicht positiv sind |

## `InteriorMapping.Face`

```text
static final enum InteriorMapping.Face
```

Fläche des Innenraums, auf die der Strahl zuerst trifft.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BACK_WALL` | Rückwand bei maximaler Tiefe. |
| `CEILING` | Decke bei `v = 1`. |
| `FLOOR` | Boden bei `v = 0`. |
| `LEFT_WALL` | Linke Seitenwand bei `u = 0`. |
| `RIGHT_WALL` | Rechte Seitenwand bei `u = 1`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InteriorMapping.Face[] values()` | – | – | – | – |
| `static InteriorMapping.Face valueOf(String name)` | – | `name` | – | – |

## `InteriorMapping.Hit`

```text
static final record InteriorMapping.Hit
```

Trefferinformation eines Interior-Strahls.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `face` | `InteriorMapping.Face` | getroffene Fläche |
| `u` | `double` | Trefferposition auf der Fläche, horizontal in `[0, 1]` |
| `v` | `double` | Trefferposition auf der Fläche, vertikal in `[0, 1]` |
| `depth` | `double` | Tiefe des Treffers im Raum (gleiche Einheit wie `roomDepth`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(InteriorMapping.Face face, double u, double v, double depth)` | – | `face`<br>`u`<br>`v`<br>`depth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `InteriorMapping.Face face()` | – | – | – | – |
| `double u()` | – | – | – | – |
| `double v()` | – | – | – | – |
| `double depth()` | – | – | – | – |

## `InverseKinematics2D`

```text
final class InverseKinematics2D
```

Zielgenaue 2D-IK (`#1484`) für Arme, Beine und Blicke: zwei Knochen analytisch über `TwoBoneIk2D`, längere Ketten mit `FabrikSolver2D` in höchstens `{@value #MAX_ITERATIONS}` Iterationen. Konvergiert FABRIK nicht (Ziele nahe der Wurzel oder an der Reichweitengrenze), wird die Kette analytisch Knochen für Knochen aufgebaut; das trifft jedes erreichbare Ziel exakt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_ITERATIONS` | `int` | `4` | Iterationsobergrenze. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InverseKinematics2D.Pose solve(double rootX, double rootY, double[] lengths, double targetX, double targetY, int bendSign)` | Löst eine Kette mit den Knochenlängen `lengths` auf ein Ziel (Mauszeiger, Item, Terrainhöhe). | `rootX`: Wurzel-X<br>`rootY`: Wurzel-Y<br>`lengths`: Knochenlängen in Pixeln, mindestens zwei, alle positiv<br>`targetX`: Ziel-X<br>`targetY`: Ziel-Y<br>`bendSign`: `+1` oder `-1`: Beugerichtung | Pose | `IllegalArgumentException`: bei weniger als zwei Knochen oder nicht positiven Längen |
| `static double aim(double rootX, double rootY, double targetX, double targetY)` | Richtwinkel für Blick oder Einzelknochen. | `rootX`: Ursprung X<br>`rootY`: Ursprung Y<br>`targetX`: Ziel X<br>`targetY`: Ziel Y | Winkel in Radiant (`atan2`) | – |

## `InverseKinematics2D.Pose`

```text
static final record InverseKinematics2D.Pose
```

Gelöste Pose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double[]` | X der Gelenke, Index 0 ist die Wurzel |
| `y` | `double[]` | Y der Gelenke |
| `iterations` | `int` | verbrauchte Iterationen (0 bei analytischer Zwei-Knochen-Lösung) |
| `reached` | `boolean` | `true`, wenn die Kettenspitze auf unter 0,1 px am Ziel liegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pose(double[] x, double[] y, int iterations, boolean reached)` | – | `x`<br>`y`<br>`iterations`<br>`reached` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] x()` | – | – | – | – |
| `double[] y()` | – | – | – | – |
| `int iterations()` | – | – | – | – |
| `boolean reached()` | – | – | – | – |

## `IRenderPipeline`

```text
interface IRenderPipeline
```

Unified rendering pipeline contract abstracting 2D and 3D stage render backends.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init(int logicalWidth, int logicalHeight)` | Initializes GPU resources and projection state for the specified logical canvas dimensions. | `logicalWidth`: logical canvas width (typically `1920`)<br>`logicalHeight`: logical canvas height (typically `1080`) | – | – |
| `void beginFrame(int windowWidth, int windowHeight)` | Prepares the render target and OpenGL pipeline state for a new frame. | `windowWidth`: physical drawable width of the target window framebuffer in pixels<br>`windowHeight`: physical drawable height of the target window framebuffer in pixels | – | – |
| `void renderSceneGraph(SceneGraph graph)` | Renders all visible layers and nodes in `graph` sorted by Z-order. | `graph`: scene graph to render | – | – |
| `void endFrame()` | Finalizes the frame (for example blitting the logical offscreen framebuffer onto the window with aspect-preserving letterboxing/pillarboxing). | – | – | – |
| `RenderMode getMode()` | Returns the `RenderMode` implemented by this pipeline. | – | render backend mode | – |
| `void dispose()` | Releases all GPU/native resources owned by this pipeline. | – | – | – |

## `IrradianceGrid2D`

```text
final class IrradianceGrid2D
```

2D-Lichtsonden-Gitter mit vier Ring-Harmonischen je Farbkanal (`#1526`). Basis: Konstante, `cos θ`, `sin θ` (Richtung in der Bildebene) und der Frontalanteil `z` (passend zu Normal-Maps). Bake-Format: Kopf (`KIG2`, Breite, Höhe, Ursprung, Abstand), danach 12 Half-Floats je Sonde.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrradianceGrid2D(int width, int height, float originX, float originY, float spacing)` | Erzeugt ein leeres Gitter. | `width`: Sonden in x<br>`height`: Sonden in y<br>`originX`: Weltposition der ersten Sonde x<br>`originY`: Weltposition der ersten Sonde y<br>`spacing`: Sondenabstand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bake(int ix, int iy, DoubleFunction<float[]> radiance, float[] front, int samples)` | Backt eine Sonde aus der Einstrahlung entlang des Rings. | `ix`: Sondenspalte<br>`iy`: Sondenzeile<br>`radiance`: Richtungswinkel (Radiant) → RGB<br>`front`: RGB-Frontallicht aus Blickrichtung<br>`samples`: Anzahl Richtungen (`>= 3`) | – | – |
| `float[] sample(float x, float y, float nx, float ny, float nz)` | Bilinear interpolierte Beleuchtung an einer Weltposition. | `x`: Welt-x (am Rand geklemmt)<br>`y`: Welt-y<br>`nx`: Normale x<br>`ny`: Normale y<br>`nz`: Normale z (1 = zur Kamera) | RGB (`>= 0`) | – |
| `byte[] toBytes()` | Serialisiert in das kompakte Bake-Format. | – | Bytes | – |
| `static IrradianceGrid2D fromBytes(byte[] data)` | Liest das Bake-Format. | `data`: Bytes aus `toBytes()` | Gitter | `IllegalArgumentException`: bei falschem Format |

## `IsoColumnPass`

```text
final class IsoColumnPass implements AutoCloseable
```

Isometrische Höhensäulen mit Tiefe je Pixel aus der Basis-Y-Linie (`#1524`). Jede Wand oder Figur ist eine senkrechte Säule über der Bodenlinie `(x0, baseY0)-(x1, baseY1)`; alle Pixel übernehmen die Tiefe der Bodenlinie unter sich, unabhängig von Höhe und Geschoss. Die Zeichenreihenfolge spielt keine Rolle. Bildschirm-y zeigt nach unten; größere Basis-Y liegt vorn. Braucht einen Tiefenpuffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IsoColumnPass()` | Erzeugt den Pass (GL-Kontext erforderlich). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin(int viewportW, int viewportH, float minBaseY, float maxBaseY)` | Beginnt den Pass und löscht den Tiefenpuffer. | `viewportW`: Zielbreite<br>`viewportH`: Zielhöhe<br>`minBaseY`: kleinste Basis-Y der Szene<br>`maxBaseY`: größte Basis-Y der Szene | – | – |
| `void draw(IsoColumnPass.Column c, int texture, float r, float g, float b)` | Zeichnet eine Säule. | `c`: Säule<br>`texture`: Textur (`v=0` unten) oder `0`<br>`r`: Rot<br>`g`: Grün<br>`b`: Blau | – | – |
| `void end()` | Beendet den Pass. | – | – | – |
| `void close()` | – | – | – | – |

## `IsoColumnPass.Column`

```text
static final record IsoColumnPass.Column
```

Eine Säule.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x0` | `float` | linker Fußpunkt x |
| `baseY0` | `float` | linker Fußpunkt y |
| `x1` | `float` | rechter Fußpunkt x |
| `baseY1` | `float` | rechter Fußpunkt y |
| `elevation` | `float` | Abstand der Unterkante über dem Boden (Geschoss) |
| `height` | `float` | Säulenhöhe |
| `layer` | `int` | Vorrang bei gleicher Tiefe (höher gewinnt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Column(float x0, float baseY0, float x1, float baseY1, float elevation, float height, int layer)` | – | `x0`<br>`baseY0`<br>`x1`<br>`baseY1`<br>`elevation`<br>`height`<br>`layer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x0()` | – | – | – | – |
| `float baseY0()` | – | – | – | – |
| `float x1()` | – | – | – | – |
| `float baseY1()` | – | – | – | – |
| `float elevation()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `int layer()` | – | – | – | – |

## `IsoMotionMapper`

```text
final record IsoMotionMapper
```

Isometrische und dimetrische Bewegungsprojektion für WASD-Eingaben (`#1093`). Weltachsen wie beim Rautenraster: `+x` zeigt auf dem Bildschirm nach rechts unten, `+y` nach links unten, `-y` ist die isometrische Nord-Achse (Bildschirm rechts oben). Die vertikale Eingabe wird um das Achsenverhältnis gestaucht, sodass Diagonalen wie `W+D` exakt auf den Weltachsen liegen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tileWidth` | `double` | Kachelbreite auf dem Bildschirm |
| `tileHeight` | `double` | Kachelhöhe auf dem Bildschirm (bei 2:1 die halbe Breite) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IsoMotionMapper(double tileWidth, double tileHeight)` | Prüft die Maße. | `tileWidth`<br>`tileHeight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IsoMotionMapper twoToOne()` | Klassisches 2:1-Raster. | – | Mapper | – |
| `IsoMotionMapper.Vector worldDirection(boolean up, boolean left, boolean down, boolean right)` | Rechnet gedrückte Tasten in eine normierte Weltrichtung um. | `up`: Taste W<br>`left`: Taste A<br>`down`: Taste S<br>`right`: Taste D | Einheitsvektor in Weltkoordinaten oder Nullvektor | – |
| `IsoMotionMapper.Vector toScreen(double wx, double wy, double height)` | Projiziert Weltkoordinaten samt Höhe auf den Bildschirm. | `wx`: Welt X in Kacheln<br>`wy`: Welt Y in Kacheln<br>`height`: Höhen-Offset in Bildschirmeinheiten (positiv = oben) | Bildschirmposition | – |
| `IsoMotionMapper.Vector toWorld(double sx, double sy, double height)` | Umkehrung von `toScreen` bei bekannter Höhe. | `sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`height`: Höhen-Offset | Weltposition in Kacheln | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double tileWidth()` | – | – | – | – |
| `double tileHeight()` | – | – | – | – |

## `IsoMotionMapper.Vector`

```text
static final record IsoMotionMapper.Vector
```

Zweidimensionaler Vektor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X-Anteil |
| `y` | `double` | Y-Anteil |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vector(double x, double y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `JerkBoundedProfile`

```text
final class JerkBoundedProfile
```

Ruckbegrenzte S-Kurven-Bewegung von Ruhe zu Ruhe entlang einer Geraden (Ziel `#1212`). Das Profil besteht aus sieben Phasen mit konstantem Ruck `+jMax`, `0` oder `−jMax`: Anlauf (Ruck +, konstant, Ruck −), Gleitflug mit der Spitzengeschwindigkeit, Abbremsen (Ruck −, konstant, Ruck +). Ist `vMax` auf der Strecke nicht erreichbar, entfällt der Gleitflug und die Spitzengeschwindigkeit wird per Bisektion so bestimmt, dass genau die Strecke zurückgelegt wird. Beschleunigung und Ruck bleiben über das ganze Profil innerhalb von `aMax` und `jMax`. Die Strecke ist eindimensional; Krümmung und Zentripetalbeschleunigung werden nicht betrachtet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JerkBoundedProfile(double distance, double vMax, double aMax, double jMax)` | Berechnet das Profil für eine Strecke. | `distance`: Strecke, nicht negativ<br>`vMax`: Geschwindigkeitsgrenze, größer als 0<br>`aMax`: Beschleunigungsgrenze, größer als 0<br>`jMax`: Ruckgrenze, größer als 0 | `IllegalArgumentException`: bei ungültigen Grenzen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double duration()` | Liefert die Gesamtdauer des Profils. | – | Dauer in Sekunden | – |
| `double distance()` | Liefert die Strecke des Profils. | – | Strecke | – |
| `void sample(double t, double[] out)` | Wertet das Profil zur Zeit `t` aus. | `t`: Zeit in Sekunden, wird auf `[0, duration()]` geklemmt<br>`out`: Ziel mit mindestens vier Elementen: Position, Geschwindigkeit, Beschleunigung, Ruck | – | – |

## `JiggleMeshDeformer`

```text
final class JiggleMeshDeformer
```

Soft-Body-Nachschwingen einzelner Vertex-Gruppen mit Flächenerhaltung (`#1528`). Jede Gruppe hat eine Y-Skalierung als gedämpfte Feder um die Ruhelage 1; die X-Skalierung ist stets `1 / sy`, sodass die Fläche um den Anker erhalten bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JiggleMeshDeformer(float[] restXy, double stiffness, double damping)` | Erzeugt den Deformer. | `restXy`: Ruhe-Vertices als `x, y`-Paare<br>`stiffness`: Federkonstante (`> 0`)<br>`damping`: Dämpfung (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addGroup(float anchorX, float anchorY, int... indices)` | Legt eine Vertex-Gruppe an. | `anchorX`: Fixpunkt x<br>`anchorY`: Fixpunkt y<br>`indices`: Vertex-Indizes | Gruppennummer | – |
| `void compress(int group, double factorY)` | Drückt eine Gruppe zusammen (oder streckt sie). | `group`: Gruppennummer<br>`factorY`: neue Y-Skalierung, z. B. `0.5` | – | – |
| `void step(double dt)` | Simuliert einen Zeitschritt. | `dt`: Sekunden | – | – |
| `double scaleX(int group)` | X-Skalierung einer Gruppe. | `group`: Gruppennummer | `1 / scaleY` | – |
| `double scaleY(int group)` | Y-Skalierung einer Gruppe. | `group`: Gruppennummer | Skalierung | – |
| `boolean atRest()` | Prüft die stabile Ruhelage. | – | `true`, wenn alle Gruppen ruhen | – |
| `void vertices(float[] out)` | Schreibt die deformierten Vertices. | `out`: Ziel gleicher Länge wie die Ruhe-Vertices | – | – |

## `JumpGravity2D`

```text
final record JumpGravity2D
```

Phasenabhängige Sprung-Schwerkraft (`#1087`): variable Sprunghöhe, Apex-Hangtime und Fast-Fall. Die Schwerkraft beim Aufstieg mit losgelassener Taste wird aus der Sprunghöhe bei gehaltener Taste (inklusive Hangtime) so berechnet, dass ein sofortiges Loslassen genau die halbe Höhe erreicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gravity` | `double` | Grundschwerkraft in px/s² (positiv) |
| `apexThreshold` | `double` | Betrag der Y-Geschwindigkeit, unter dem die Hangtime gilt, in px/s |
| `apexScale` | `double` | Schwerkraftfaktor am Scheitel bei gehaltener Taste, in `(0, 1]` |
| `fallScale` | `double` | Schwerkraftfaktor beim Fallen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JumpGravity2D(double gravity, double apexThreshold, double apexScale, double fallScale)` | Prüft die Parameter. | `gravity`<br>`apexThreshold`<br>`apexScale`<br>`fallScale` | `IllegalArgumentException`: bei nicht positiven Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double heldHeight(double jumpSpeed)` | Sprunghöhe bei dauerhaft gehaltener Taste. | `jumpSpeed`: Absprunggeschwindigkeit in px/s | Höhe in px | – |
| `double gravityAt(double vy, boolean jumpHeld, double jumpSpeed)` | Aktuelle Schwerkraft. | `vy`: Y-Geschwindigkeit (positiv = abwärts)<br>`jumpHeld`: `true`, solange die Sprungtaste gehalten wird<br>`jumpSpeed`: Absprunggeschwindigkeit in px/s | Schwerkraft in px/s² | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double gravity()` | – | – | – | – |
| `double apexThreshold()` | – | – | – | – |
| `double apexScale()` | – | – | – | – |
| `double fallScale()` | – | – | – | – |

## `JumpPointSearch2D`

```text
final class JumpPointSearch2D
```

Jump-Point-Search (`#1085`) für uniforme 8er-Kachelkarten ohne Eckenschneiden (Diagonalen nur bei zwei freien Nachbarzellen), dazu ein A\* mit identischen Regeln als Referenz. Schrittkosten 1 bzw. `sqrt(2)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static JumpPointSearch2D.Result findPath(GridPathfinder2D.GridMap map, GridPathfinder2D.GridCell start, GridPathfinder2D.GridCell goal)` | Sucht mit Jump-Point-Search. | `map`: Karte<br>`start`: Start<br>`goal`: Ziel | Ergebnis | – |
| `static JumpPointSearch2D.Result findPathAStar(GridPathfinder2D.GridMap map, GridPathfinder2D.GridCell start, GridPathfinder2D.GridCell goal)` | Sucht mit klassischem A\* (Referenz mit denselben Bewegungsregeln). | `map`: Karte<br>`start`: Start<br>`goal`: Ziel | Ergebnis | – |

## `JumpPointSearch2D.Result`

```text
static final record JumpPointSearch2D.Result
```

Ergebnis einer Suche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `List<GridPathfinder2D.GridCell>` | Wegpunkte von Start bis Ziel (bei JPS nur die Sprungpunkte), leer ohne Pfad |
| `length` | `double` | Pfadlänge oder `-1` ohne Pfad |
| `expanded` | `int` | Anzahl expandierter Knoten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<GridPathfinder2D.GridCell> path, double length, int expanded)` | – | `path`<br>`length`<br>`expanded` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<GridPathfinder2D.GridCell> path()` | – | – | – | – |
| `double length()` | – | – | – | – |
| `int expanded()` | – | – | – | – |

## `KaleidoscopeFxPass`

```text
final class KaleidoscopeFxPass
```

Kaleidoskop- und Radial-Symmetrie-Post-Pass (#1569), CPU-Referenz. Der Szenen-Output wird um den Bildmittelpunkt in `N` Radialsektoren gespiegelt. Jeder Sektor der Breite `s = 2π / N` wird auf seine erste Hälfte gefaltet. Das Ergebnis ist an allen Sektorgrenzen stetig, ohne UV-Sprung. Nur gerade Sektorzahlen ab 4 sind erlaubt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KaleidoscopeFxPass(int sectors)` | Erzeugt den Pass. | `sectors`: Anzahl der Radialsektoren; gerade und mindestens 4 | `IllegalArgumentException`: wenn die Sektorzahl ungerade oder kleiner als 4 ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] mapUv(double u, double v)` | Bildet eine Quell-UV auf die gespiegelte UV ab. Der Mittelpunkt ist (0.5, 0.5). | `u`: horizontale Koordinate 0 bis 1<br>`v`: vertikale Koordinate 0 bis 1 | `{u', v'}` im Sektor der ersten Hälfte | – |
| `int[] apply(int[] argb, int width, int height)` | Wendet den Pass auf ein Bild an (Nearest-Neighbour-Sampling). | `argb`: Eingabepixel als ARGB, Länge `width * height`<br>`width`: Bildbreite<br>`height`: Bildhöhe | gespiegeltes Bild gleicher Größe | `IllegalArgumentException`: bei falscher Pixelanzahl |

## `LaplacianToneMap`

```text
final class LaplacianToneMap
```

Lokales Tone-Mapping über eine Laplace-Pyramide der Log-Luminanz (`#1516`). Kleine Koeffizienten (Struktur) bleiben erhalten, große (Helligkeitssprünge zwischen Bereichen) werden mit `beta` gestaucht; die gröbste Stufe (Bildmittel) wird auf `key` gelegt. Eine weiche Schulter hält die Luminanz unter 1.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] apply(float[] hdr, int w, int h, LaplacianToneMap.Params p)` | CPU-Referenz. | `hdr`: lineares RGB<br>`w`: Breite<br>`h`: Höhe<br>`p`: Parameter | abgebildetes RGB in `[0, 1]` | – |

## `LaplacianToneMap.GlPass`

```text
static final class LaplacianToneMap.GlPass implements AutoCloseable
```

GPU-Pyramide in `R32F`-Stufen (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height)` | Legt Programme und Pyramide an. | `width`: Bildbreite<br>`height`: Bildhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int hdrTex, int targetFbo, LaplacianToneMap.Params p)` | Bildet ein HDR-Bild ab. | `hdrTex`: lineares HDR-Bild<br>`targetFbo`: Ziel in Bildgröße<br>`p`: Parameter | – | – |
| `void close()` | – | – | – | – |

## `LaplacianToneMap.Params`

```text
static final record LaplacianToneMap.Params
```

Parameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sigma` | `float` | Grenze zwischen Struktur und Sprung (natürlicher Logarithmus) |
| `beta` | `float` | Stauchung der Sprünge in `(0, 1]` |
| `key` | `float` | Zielwert des Bildmittels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Params(float sigma, float beta, float key)` | – | `sigma`<br>`beta`<br>`key` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LaplacianToneMap.Params defaults()` | Standardwerte. | – | σ = 0,6, β = 0,2, Mittelwert 0,22 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float sigma()` | – | – | – | – |
| `float beta()` | – | – | – | – |
| `float key()` | – | – | – | – |

## `LatticeDeformMesh`

```text
final class LatticeDeformMesh
```

Free-Form-Lattice-Deformation für Sprites (`#1436`). Der Sprite wird von einem `N×M`-Kontrollpunktgitter (`N, M ≥ 4`) überspannt. Die Abbildung `(u,v) ∈ [0,1]² → Position` ist eine bikubische B-Spline-Fläche mit geklemmtem, gleichmäßigem Knotenvektor: sie ist über die Spannen hinweg C2-stetig, interpoliert die Eckpunkte und ist im Ruhezustand (Kontrollpunkte auf den Greville-Abszissen) exakt die Identität. Das Netz besteht aus einem gemeinsamen Vertex-Gitter ohne doppelte Eckpunkte, sodass beim Verformen keine Dreiecksrisse entstehen können. `evaluate` ist die CPU-Referenz; `VERTEX_GLSL` wertet dieselbe Fläche im Vertex-Shader aus einer `RG32F`-Kontrollpunkttextur (`controlTextureData`) aus.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEGREE` | `int` | `3` | Grad der B-Spline-Basis. |
| `VERTEX_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aUv; uniform sampler2D uCtrl; uniform ivec2 uCount; out vec2 vPos; out vec2 vUv; float knot(int k, int n) { return float(clamp(k - 3, 0, n - 3)); } void basis(int s, float t, int n, out float nb[4]) { float left[4]; float right[4]; nb[0] = 1.0; for (int j = 1; j <= 3; j++) { left[j] = t - knot(s + 1 - j, n); right[j] = knot(s + j, n) - t; float saved = 0.0; for (int r = 0; r < j; r++) { float temp = nb[r] / (right[r + 1] + left[j - r]); nb[r] = saved + right[r + 1] * temp; saved = left[j - r] * temp; } nb[j] = saved; } } void main() { float tu = aUv.x * float(uCount.x - 3); float tv = aUv.y * float(uCount.y - 3); int su = min(int(floor(tu)), uCount.x - 4) + 3; int sv = min(int(floor(tv)), uCount.y - 4) + 3; float bu[4]; float bv[4]; basis(su, tu, uCount.x, bu); basis(sv, tv, uCount.y, bv); vec2 p = vec2(0.0); for (int j = 0; j < 4; j++) { for (int i = 0; i < 4; i++) { p += bu[i] * bv[j] * texelFetch(uCtrl, ivec2(su - 3 + i, sv - 3 + j), 0).rg; } } vPos = p; vUv = aUv; gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader (GLSL 3.30): wertet die Fläche für `aUv` aus und liefert `vPos`/`vUv`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LatticeDeformMesh(int nx, int ny, int subdivisions)` | Erzeugt ein Gitter im Ruhezustand. | `nx`: Kontrollpunkte in X (`≥ 4`)<br>`ny`: Kontrollpunkte in Y (`≥ 4`)<br>`subdivisions`: Netz-Unterteilungen je Spline-Spanne (`≥ 1`) | `IllegalArgumentException`: bei zu kleinem Gitter |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int countX()` | Liefert die Anzahl der Kontrollpunkte in X. | – | `N` | – |
| `int countY()` | Liefert die Anzahl der Kontrollpunkte in Y. | – | `M` | – |
| `void resetControlPoints()` | Setzt alle Kontrollpunkte auf die Ruhelage (Identitätsabbildung). | – | – | – |
| `void moveControlPoint(int i, int j, double dx, double dy)` | Verschiebt einen Kontrollpunkt relativ zu seiner aktuellen Lage und aktualisiert das Netz. | `i`: Spalte<br>`j`: Zeile<br>`dx`: Versatz X (in Sprite-Einheiten, 1 = Spritebreite)<br>`dy`: Versatz Y | – | – |
| `void setControlPoint(int i, int j, double x, double y)` | Setzt einen Kontrollpunkt absolut und aktualisiert das Netz. | `i`: Spalte<br>`j`: Zeile<br>`x`: Position X<br>`y`: Position Y | – | – |
| `double[] controlPoint(int i, int j)` | Liefert einen Kontrollpunkt. | `i`: Spalte<br>`j`: Zeile | `{x, y}` | – |
| `float[] controlTextureData()` | Liefert die Kontrollpunkte als `RG32F`-Texturdaten (`nx × ny`, zeilenweise). | – | Float-Paare `x,y` | – |
| `double[] evaluate(double u, double v)` | Wertet die Fläche aus. | `u`: Sprite-U `[0,1]`<br>`v`: Sprite-V `[0,1]` | `{x, y}` | – |
| `double[] derivative(double u, double v, int orderU, int orderV, boolean fromRight)` | Berechnet eine partielle Ableitung der Fläche nach den Parametern `t_u = u·(N−3)`, `t_v`. Unabhängige Rekursionsformel, dient als Gegenprobe zu `evaluate` und für Stetigkeitsprüfungen. | `u`: Sprite-U `[0,1]`<br>`v`: Sprite-V `[0,1]`<br>`orderU`: Ableitungsordnung nach `t_u` (`0..3`)<br>`orderV`: Ableitungsordnung nach `t_v` (`0..3`)<br>`fromRight`: bei Knotenwerten: `true` = rechtsseitiger, `false` = linksseitiger Grenzwert | `{dx, dy}` | – |
| `void refresh()` | Berechnet alle Vertexpositionen neu (Layout je Vertex: `x, y, u, v`). | – | – | – |
| `float[] vertices()` | Liefert die Vertices (`x, y, u, v` je Vertex). | – | Kopie des Vertex-Arrays | – |
| `int[] indices()` | Liefert die Dreiecksindizes (zwei Dreiecke je Gitterzelle, gemeinsame Vertices). | – | Kopie des Index-Arrays | – |
| `int vertexCount()` | Liefert die Vertexanzahl. | – | Vertices | – |

## `LayeredImage`

```text
class LayeredImage implements CustomDisplayable
```

Multi-layered composite sprite displayable built from `VJavaAst.LayeredImageDef` or via `Builder`. Supports unconditional `always` base layers, mutually exclusive `group`s with `default` fallbacks and optional conditions, standalone conditional layers (`if ...`), smooth `0.20s` crossfading when a group attribute changes, and real-time lip-sync mouth shape binding via `LipSyncAnalyzer`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CROSSFADE_DURATION_SECONDS` | `float` | `0.2` | Default duration in seconds for group attribute crossfades. |
| `DEFAULT_MOUTH_GROUP_NAME` | `String` | `"mouth"` | Default group name targeted by lip-sync mouth shape updates. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LayeredImage(VJavaAst.LayeredImageDef def)` | Creates a `LayeredImage` from a parsed `VJavaAst.LayeredImageDef` without a `TextureManager`. | `def`: layered image AST definition | – |
| `LayeredImage(VJavaAst.LayeredImageDef def, TextureManager textureManager)` | Creates a `LayeredImage` from a parsed `VJavaAst.LayeredImageDef` and optional `TextureManager`. | `def`: layered image AST definition<br>`textureManager`: optional texture manager for GPU texture loading (nullable in headless tests) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LayeredImage.Builder builder(String name)` | Creates a fluent `Builder` for constructing a `LayeredImage`. | `name`: composite image tag name | builder instance | – |
| `void setAttributes(Collection<String> attributes)` | Updates active attributes without state context (uses previously provided state or `null`). | `attributes`: requested attribute tokens | – | – |
| `void setAttributes(Collection<String> attributes, StateStore state, PersistentAccess persistent)` | Applies active attribute tokens and evaluates all `always`, `group`, and `if` layers deterministically against `state` and `persistent`. When the resolved attribute inside a `group` changes from its previous value, a smooth crossfade over `getCrossfadeDurationSeconds()` is initiated. | `attributes`: requested attribute tokens (nullable)<br>`state`: mutable variable store for condition evaluation (nullable)<br>`persistent`: persistent storage for condition evaluation (nullable) | – | – |
| `void resolve(StateStore state, PersistentAccess persistent)` | Re-evaluates all conditional and group layers against the provided state context without altering the currently selected attribute list. | `state`: mutable variable store (nullable)<br>`persistent`: persistent store (nullable) | – | – |
| `void bindLipSync(LipSyncAnalyzer analyzer)` | Binds a `LipSyncAnalyzer` whose `LipSyncAnalyzer#getMouthShape()` will automatically drive the configured mouth group during `update(double)`. | `analyzer`: lip-sync analyzer (nullable to unbind) | – | – |
| `boolean applyMouthShape(LipSyncAnalyzer.MouthShape shape)` | Applies a discrete `LipSyncAnalyzer.MouthShape` to the configured mouth group (`"closed"`, `"half"`, or `"open"`) if that group and attribute exist. | `shape`: mouth shape (nullable; null clears override) | `true` if a matching attribute was found in the mouth group | – |
| `void enableEyeBlink(String eyesGroupName, String openAttr, String closedAttr, double intervalSeconds, double blinkDurationSeconds)` | Enables automatic periodic eye-blinking by toggling the `eyes` attribute group cleanly between open and closed states. | `eyesGroupName`: attribute group name (defaults to `"eyes"`)<br>`openAttr`: open-eye attribute name (defaults to `"open"`)<br>`closedAttr`: closed-eye attribute name (defaults to `"closed"`)<br>`intervalSeconds`: period between blinks in seconds (`>= 0.5`)<br>`blinkDurationSeconds`: duration the eyes remain closed per blink in seconds (`> 0`) | – | – |
| `void enableBreathing(float amplitudeYZoom, float frequencyHz)` | Enables subtle sinusoidal `yzoom` breathing animation around 1.0. | `amplitudeYZoom`: breathing amplitude added to `1.0f` (e.g. `0.015f`)<br>`frequencyHz`: breathing cycles per second (e.g. `0.35f`) | – | – |
| `void setAutomationPaused(boolean paused)` | Pauses or resumes eye-blink and breathing automation without losing accumulated phase. | `paused`: `true` to freeze automation | – | – |
| `boolean isAutomationPaused()` | Returns whether eye-blink and breathing automation is currently paused. | – | `true` when paused | – |
| `boolean isCurrentlyBlinking()` | Returns whether an eye blink is currently mid-blink (`closed`). | – | `true` while blinking | – |
| `float getCurrentBreathingYZoom()` | Computes current vertical breathing `yzoom` factor (`1.0f` when breathing is disabled). | – | vertical zoom multiplier around `1.0f` | – |
| `byte[] compositeOfflineRgba(int width, int height, Map<String, byte[]> assetResolver)` | Headless-capable offline compositing of all currently active layers onto a premultiplied or straight RGBA8 canvas using provided layer pixel buffers (or files decoded via `TextureManager`). | `width`: output image width (`> 0`)<br>`height`: output image height (`> 0`)<br>`assetResolver`: optional explicit asset path to straight RGBA8 pixel buffer map (width x height x 4) | composited straight RGBA8 byte buffer ready for `TextureManager#writePng` | – |
| `void exportCompositedPng(Path destination, int width, int height, Map<String, byte[]> assetResolver)` | Composites active layers and writes a flat PNG snapshot directly to disk without needing an OpenGL context. | `destination`: target PNG path<br>`width`: output width (`> 0`)<br>`height`: output height (`> 0`)<br>`assetResolver`: map of layer asset paths to straight RGBA8 pixel buffers | – | `IOException`: if PNG encoding fails |
| `void update(double dt)` | – | `dt` | – | – |
| `void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)` | – | `pipeline`<br>`bounds`<br>`alpha`<br>`colorMatrix` | – | – |
| `float getPreferredWidth()` | – | – | – | – |
| `float getPreferredHeight()` | – | – | – | – |
| `List<LayeredImage.LayerRenderInfo> getActiveRenderLayers()` | Returns all currently active render layers in bottom-to-top drawing order, including outgoing (`1 -> 0`) and incoming (`0 -> 1`) crossfade layers for transitioning groups. | – | ordered list of `LayerRenderInfo` | – |
| `void registerLayerTexture(String assetPath, Texture texture)` | Registers a pre-loaded `Texture` for an explicit layer asset path. | `assetPath`: layer asset path<br>`texture`: texture instance | – | – |
| `String getName()` | Returns the composite layered image name. | – | composite layered image name | – |
| `List<String> getResolvedLayerAssets()` | Returns the ordered list of currently resolved active layer asset paths. | – | ordered list of currently resolved active layer asset paths | – |
| `List<String> getSelectedAttributes()` | Returns an unmodifiable list of requested attributes. | – | unmodifiable list of requested attributes | – |
| `String getActiveAttribute(String groupName)` | Returns the active attribute name inside `groupName`. | `groupName`: attribute group name | active attribute name inside `groupName`, or `null` | – |
| `Map<String, String> getActiveGroupAttributes()` | Returns a map of group name to currently active attribute name. | – | map of group name to currently active attribute name | – |
| `float getGroupPreviousAlpha(String groupName)` | Returns the outgoing layer alpha for `groupName` during a crossfade. | `groupName`: attribute group name | outgoing layer alpha in `[0, 1]` for `groupName` during crossfade, else `0` | – |
| `float getGroupCurrentAlpha(String groupName)` | Returns the incoming layer alpha for `groupName` during a crossfade. | `groupName`: attribute group name | incoming layer alpha in `[0, 1]` for `groupName` during crossfade, else `1` | – |
| `float getGroupFadeProgress(String groupName)` | Returns the crossfade progress for `groupName`. | `groupName`: attribute group name | crossfade progress in `[0, 1]` for `groupName` | – |
| `boolean isCrossfading()` | Returns whether any group is currently crossfading. | – | `true` if any group is currently crossfading | – |
| `float getCrossfadeDurationSeconds()` | Returns the crossfade duration in seconds. | – | crossfade duration in seconds | – |
| `void setCrossfadeDurationSeconds(float crossfadeDurationSeconds)` | Sets the crossfade duration in seconds for group attribute transitions. | `crossfadeDurationSeconds`: duration in seconds (`>= 0`) | – | – |
| `String getMouthGroupName()` | Returns the group name targeted by lip-sync mouth shape changes. | – | group name targeted by lip-sync mouth shape changes | – |
| `void setMouthGroupName(String mouthGroupName)` | Sets the group name targeted by `applyMouthShape(LipSyncAnalyzer.MouthShape)`. | `mouthGroupName`: group name (defaults to `"mouth"` if null or blank) | – | – |
| `LipSyncAnalyzer getBoundLipSync()` | Returns the currently bound lip-sync analyzer. | – | currently bound `LipSyncAnalyzer`, or `null` | – |
| `TextureManager getTextureManager()` | Returns the optional texture manager. | – | optional `TextureManager` | – |
| `void setTextureManager(TextureManager textureManager)` | Sets or replaces the `TextureManager` used to load layer textures. | `textureManager`: texture manager (nullable) | – | – |

## `LayeredImage.Builder`

```text
static final class LayeredImage.Builder
```

Fluent programmatic builder for constructing a `LayeredImage` without parsing a script file.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LayeredImage.Builder always(String assetPath)` | Adds an unconditional `always` layer. | `assetPath`: asset path | `this` | – |
| `LayeredImage.Builder group(String groupName)` | Ensures a mutually exclusive attribute group exists in declaration order. | `groupName`: group identifier | `this` | – |
| `LayeredImage.Builder attribute(String groupName, String attrName, boolean isDefault, String assetPath)` | Adds an attribute option to a named group (creating the group if needed). | `groupName`: group identifier<br>`attrName`: attribute name<br>`isDefault`: whether this attribute is the group's default<br>`assetPath`: asset path | `this` | – |
| `LayeredImage.Builder attribute(String groupName, String attrName, boolean isDefault, String assetPath, String conditionExpr)` | Adds a conditionally guarded attribute option to a named group. | `groupName`: group identifier<br>`attrName`: attribute name<br>`isDefault`: whether this attribute is the group's default<br>`assetPath`: asset path<br>`conditionExpr`: optional condition expression (nullable) | `this` | – |
| `LayeredImage.Builder conditional(String conditionExpr, String assetPath)` | Adds a conditional overlay layer (`if <conditionExpr>:`). | `conditionExpr`: boolean condition expression<br>`assetPath`: asset path | `this` | – |
| `LayeredImage.Builder textureManager(TextureManager textureManager)` | Sets an optional `TextureManager` for layer rendering. | `textureManager`: texture manager (nullable) | `this` | – |
| `LayeredImage.Builder crossfadeDuration(float seconds)` | Configures the crossfade duration in seconds when group attributes change. | `seconds`: crossfade duration in seconds (`>= 0`) | `this` | – |
| `LayeredImage.Builder mouthGroupName(String mouthGroupName)` | Sets the group name driven by lip-sync mouth shapes (default `"mouth"`). | `mouthGroupName`: group name | `this` | – |
| `LayeredImage build()` | Builds the configured `LayeredImage`. | – | constructed `LayeredImage` | – |

## `LayeredImage.LayerRenderInfo`

```text
static final record LayeredImage.LayerRenderInfo
```

Immutable render-layer snapshot describing an active layer path and effective opacity.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetPath` | `String` | resolved asset path |
| `alpha` | `float` | layer opacity multiplier in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LayerRenderInfo(String assetPath, float alpha)` | – | `assetPath`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetPath()` | – | – | – | – |
| `float alpha()` | – | – | – | – |
