# `de.swfdtf.graphics`: AdaptiveFallbackGraph bis AudioSpectrumTexture

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AdaptiveFallbackGraph`

```text
final class AdaptiveFallbackGraph
```

Selbstheilender Fallback-Render-Graph (`#1621`). Meldet ein Frame eine Fehlerursache (GPU-Timeout, VRAM-Mangel, fehlende Extension oder Shader-Compile-Fehler), wechselt der Graph ab dem nächsten Frame auf den degradierten Pass-Satz. Der Fehler selbst bricht das laufende Frame nicht ab. Der Wechsel geht nur abwärts.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdaptiveFallbackGraph()` | Erstellt den Graphen im vollen Pass-Satz. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AdaptiveFallbackGraph.Tier beginFrame()` | Beginnt ein Frame und übernimmt einen zuvor gemeldeten Degradierungswunsch. | – | der für dieses Frame aktive Pass-Satz | – |
| `void reportFailure(AdaptiveFallbackGraph.FailureKind kind)` | Meldet einen Frame-Fehler. Die Degradierung wirkt ab dem nächsten `beginFrame()`. Das aktuelle Frame läuft unverändert zu Ende, ohne Ausnahme. | `kind`: Ursache des Fehlers, darf nicht null sein | – | `NullPointerException`: bei null |
| `AdaptiveFallbackGraph.Tier activeTier()` | Liefert den aktuell aktiven Pass-Satz. | – | aktiver Pass-Satz | – |
| `long frameIndex()` | Liefert die Nummer des zuletzt begonnenen Frames. | – | Frame-Index, beginnt bei 1 nach dem ersten `beginFrame()` | – |
| `int failureCount()` | Anzahl gemeldeter Fehler. | – | Fehleranzahl | – |

## `AdaptiveFallbackGraph.FailureKind`

```text
static final enum AdaptiveFallbackGraph.FailureKind
```

Ursache eines Frame-Fehlers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GPU_TIMEOUT` | GPU-Timeout. |
| `OUT_OF_MEMORY` | Speicher der GPU reicht nicht aus. |
| `MISSING_EXTENSION` | Benötigte Extension fehlt. |
| `SHADER_COMPILE_ERROR` | Shader konnte nicht kompiliert werden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveFallbackGraph.FailureKind[] values()` | – | – | – | – |
| `static AdaptiveFallbackGraph.FailureKind valueOf(String name)` | – | `name` | – | – |

## `AdaptiveFallbackGraph.Tier`

```text
static final enum AdaptiveFallbackGraph.Tier
```

Pass-Satz, geordnet von voller Qualität bis zum 2D-Basic-Pass.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL` | Voller Pass-Satz. |
| `REDUCED` | Reduzierter Pass-Satz ohne aufwendige Effekte. |
| `BASIC_2D` | Minimaler 2D-Basic-Pass. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveFallbackGraph.Tier[] values()` | – | – | – | – |
| `static AdaptiveFallbackGraph.Tier valueOf(String name)` | – | `name` | – | – |

## `AdaptiveIntegrator`

```text
final class AdaptiveIntegrator
```

Umschaltbarer Integrator für ebene Bewegungsgleichungen `p'' = a(p, v)` (`#1143`): Velocity-Verlet, semi-implizites Euler oder RK4, wählbar je Akteur bzw. Kraftfeld über `select`. RK4 unterteilt steife Schritte selbsttätig.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveIntegrator.Method select(boolean damped, double omega, double dt)` | Wählt das Verfahren: Dämpfung/Reibung → Euler; gut aufgelöste Kraftfelder → RK4; sonst Verlet. | `damped`: ob die Kraft von der Geschwindigkeit abhängt<br>`omega`: höchste Eigenkreisfrequenz des Kraftfelds in rad/s<br>`dt`: Zeitschritt in Sekunden | Verfahren | – |
| `static void step(AdaptiveIntegrator.Method method, AdaptiveIntegrator.State s, AdaptiveIntegrator.Acceleration a, double omega, double dt)` | Führt einen Schritt aus. | `method`: Verfahren<br>`s`: Zustand (wird geändert)<br>`a`: Kraftfeld<br>`omega`: höchste Eigenkreisfrequenz (bestimmt die RK4-Unterteilung)<br>`dt`: Zeitschritt | – | – |

## `AdaptiveIntegrator.Acceleration`

```text
static interface AdaptiveIntegrator.Acceleration
```

Beschleunigung aus Ort und Geschwindigkeit.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void at(double x, double y, double vx, double vy, double[] out)` | Wertet das Kraftfeld aus. | `x`: Ort X<br>`y`: Ort Y<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y<br>`out`: Ergebnis `{ax, ay}` | – | – |

## `AdaptiveIntegrator.Method`

```text
static final enum AdaptiveIntegrator.Method
```

Verfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERLET` | Velocity-Verlet: symplektisch, für ortsabhängige Kräfte bei groben Schritten. |
| `SEMI_IMPLICIT_EULER` | Semi-implizites Euler: billig und stabil, für gedämpfte oder stoßende Bewegung. |
| `RK4` | Klassisches Runge-Kutta 4. Ordnung: höchste Genauigkeit für glatte Feder- und Orbitalbahnen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AdaptiveIntegrator.Method[] values()` | – | – | – | – |
| `static AdaptiveIntegrator.Method valueOf(String name)` | – | `name` | – | – |

## `AdaptiveIntegrator.State`

```text
static final class AdaptiveIntegrator.State
```

Veränderlicher Zustand.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `x` | `double` | – | Ort X. |
| `y` | `double` | – | Ort Y. |
| `vx` | `double` | – | Geschwindigkeit X. |
| `vy` | `double` | – | Geschwindigkeit Y. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(double x, double y, double vx, double vy)` | Erzeugt einen Zustand. | `x`: Ort X<br>`y`: Ort Y<br>`vx`: Geschwindigkeit X<br>`vy`: Geschwindigkeit Y | – |

## `Advanced3DRenderingServices`

```text
final class Advanced3DRenderingServices
```

Bundled Wave P3-2 advanced 3D rendering, post-processing, lighting, panorama baking, and RenderDoc diagnostic services (`#0268`, `#0269`, `#0270`, `#0287`, `#0292`, `#0308`, `#0314`, `#0339`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, CustomShaderRegistry.ReloadResult> validateAllAdvancedShaders()` | Validates all Wave P3-2 GLSL 3.30 Core shader sources using `CustomShaderRegistry`. | – | immutable map of shader name to `CustomShaderRegistry.ReloadResult` | – |

## `Advanced3DRenderingServices.AmbientLightProbeGrid`

```text
static final class Advanced3DRenderingServices.AmbientLightProbeGrid
```

Baked 6-face Color Box / SH-style Ambient Light Probe volume interpolating indirect room illumination smoothly across portals without hard transition jumps (`#0308`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AmbientLightProbeGrid()` | Creates an empty `AmbientLightProbeGrid`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Advanced3DRenderingServices.AmbientLightProbeGrid addProbe(Advanced3DRenderingServices.AmbientLightProbeGrid.LightProbe probe)` | Registers a baked light probe in the grid. | `probe`: light probe (must not be `null`) | `this` for fluent chaining | – |
| `List<Advanced3DRenderingServices.AmbientLightProbeGrid.LightProbe> getProbes()` | Returns an immutable view of registered probes. | – | immutable list of `LightProbe`s | – |
| `float[] sampleAmbient(Vector3f worldPos, Vector3f normal)` | Samples smooth inverse-distance-weighted ambient RGB at `worldPos` along `normal`. | `worldPos`: world evaluation point<br>`normal`: surface normal | 3-element ambient RGB array | – |

## `Advanced3DRenderingServices.AmbientLightProbeGrid.LightProbe`

```text
static final record Advanced3DRenderingServices.AmbientLightProbeGrid.LightProbe
```

Single baked 6-face ambient irradiance probe in world space.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | probe identifier |
| `position` | `Vector3f` | world-space probe coordinates |
| `sixFaceRgb` | `float[][]` | 6-row by 3-column RGB irradiance values (`+X,-X,+Y,-Y,+Z,-Z`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightProbe(String id, Vector3f position, float[][] sixFaceRgb)` | Validates 6x3 cubemap face matrix. | `id`<br>`position`<br>`sixFaceRgb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Vector3f position()` | – | – | – | – |
| `float[][] sixFaceRgb()` | – | – | – | – |

## `Advanced3DRenderingServices.DepthOfField3D`

```text
static final class Advanced3DRenderingServices.DepthOfField3D
```

Camera Depth-of-Field (Bokeh) focus controller with coordinate &amp; 3D node-tag binding (`#0270`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DOF_BOKEH_FRAGMENT_SHADER` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uColorTex; uniform sampler2D uDepthTex; uniform float uFocusDistance; uniform float uAperture; uniform float uMaxBlurRadius; out vec4 fragColor; void main() { float d = texture(uDepthTex, vUv).r * 100.0; float coc = clamp(abs(d - uFocusDistance) * uAperture * 0.05, 0.0, uMaxBlurRadius); vec2 stepUv = vec2(coc * 0.002); vec3 acc = texture(uColorTex, vUv).rgb * 0.4; acc += texture(uColorTex, vUv + vec2(stepUv.x, 0.0)).rgb * 0.15; acc += texture(uColorTex, vUv - vec2(stepUv.x, 0.0)).rgb * 0.15; acc += texture(uColorTex, vUv + vec2(0.0, stepUv.y)).rgb * 0.15; acc += texture(uColorTex, vUv - vec2(0.0, stepUv.y)).rgb * 0.15; fragColor = vec4(acc, 1.0); } "` | OpenGL 3.3 Core Bokeh Depth-of-Field post-processing fragment shader. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DepthOfField3D()` | Creates a `DepthOfField3D` controller with default cinema bokeh parameters. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bindFocusToPosition(Vector3f worldTarget)` | Binds focal plane distance dynamically to an explicit 3D world coordinate. | `worldTarget`: 3D world focus coordinate (must not be `null`) | – | – |
| `void bindFocusToNodeTag(String nodeTag)` | Binds focal plane distance dynamically to a `Scene3DWorld.Node3D` identifier/tag. | `nodeTag`: 3D node identifier in `Scene3DWorld` (must not be `null` or blank) | – | – |
| `void setManualFocusDistance(float focusDistance)` | Sets an explicit manual focus distance and clears any coordinate/tag binding. | `focusDistance`: focal distance in world units (`>= 0.1`) | – | – |
| `float updateFocusFromCamera(Camera3D camera, Scene3DWorld world)` | Resolves active focal distance from bound target position or `Scene3DWorld` node tag relative to `camera`. | `camera`: active 3D camera (must not be `null`)<br>`world`: optional 3D world graph for tag lookup (nullable when coordinate-bound) | updated focus distance in world units | – |
| `float computeCircleOfConfusion(float sampleDepth)` | Computes normalized Circle-of-Confusion blur radius in `[0, maxBlurRadius]`. | `sampleDepth`: view-space distance of the shaded fragment | CoC blur radius (`0.0f` when disabled or at exact focus plane) | – |
| `void setEnabled(boolean enabled)` | Enables or disables Depth-of-Field blur. | `enabled`: `true` to enable | – | – |
| `boolean isEnabled()` | Returns whether Depth-of-Field is enabled. | – | enabled state | – |
| `float getFocusDistance()` | Returns currently resolved focal distance in world units. | – | focus distance | – |
| `Optional<String> getBoundNodeTag()` | Returns the bound 3D node tag if tag-bound. | – | optional bound node tag | – |
| `void setLensParameters(float aperture, float maxBlurRadius)` | Configures f-stop aperture and maximum normalized bokeh radius. | `aperture`: f-stop number (`[0.8, 22.0]`)<br>`maxBlurRadius`: maximum normalized blur radius (`[0.1, 4.0]`) | – | – |

## `Advanced3DRenderingServices.IblEnvironment3D`

```text
static final class Advanced3DRenderingServices.IblEnvironment3D
```

Image-Based Lighting (IBL) HDR skybox and 6-face irradiance cubemap environment (`#0268`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SKYBOX_VERTEX_SHADER` | `String` | `"#version 330 core layout(location = 0) in vec3 aPos; uniform mat4 uProjection; uniform mat4 uViewRotationOnly; out vec3 vDir; void main() { vDir = aPos; vec4 pos = uProjection * uViewRotationOnly * vec4(aPos, 1.0); gl_Position = pos.xyww; } "` | OpenGL 3.3 Core vertex shader forcing skybox depth to exact `1.0` via `pos.xyww`. |
| `SKYBOX_FRAGMENT_SHADER` | `String` | `"#version 330 core in vec3 vDir; uniform vec3 uSkyZenith; uniform vec3 uSkyHorizon; uniform vec3 uSkyGround; uniform float uHdrExposure; out vec4 fragColor; void main() { vec3 d = normalize(vDir); float up = d.y; vec3 sky = up >= 0.0 ? mix(uSkyHorizon, uSkyZenith, clamp(up, 0.0, 1.0)) : mix(uSkyHorizon, uSkyGround, clamp(-up, 0.0, 1.0)); vec3 mapped = vec3(1.0) - exp(-sky * max(uHdrExposure, 0.1)); fragColor = vec4(mapped, 1.0); } "` | OpenGL 3.3 Core fragment shader sampling HDR cubemap with exposure scaling. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IblEnvironment3D(Advanced3DRenderingServices.IblEnvironment3D.SkyboxPreset preset)` | Creates an IBL environment using the requested preset and neutral HDR exposure. | `preset`: skybox environment preset (must not be `null`) | – |
| `IblEnvironment3D(Advanced3DRenderingServices.IblEnvironment3D.SkyboxPreset preset, float hdrExposure)` | Creates an IBL environment using the requested preset and explicit HDR exposure. | `preset`: skybox environment preset (must not be `null`)<br>`hdrExposure`: HDR exposure multiplier (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float resolveSkyboxDepthNdc()` | Returns the NDC depth value produced by `gl_Position = pos.xyww` after perspective divide. | – | exact `1.0f` deepest Z depth | – |
| `float[] sampleIrradiance(Vector3f normal)` | Samples diffuse irradiance RGB for surface `normal` across the 6 cubemap faces. | `normal`: surface world normal (must not be `null`) | 3-element HDR irradiance RGB array | – |
| `Advanced3DRenderingServices.IblEnvironment3D.SkyboxPreset getPreset()` | Returns the active skybox preset. | – | `SkyboxPreset` | – |
| `float getHdrExposure()` | Returns the configured HDR exposure multiplier. | – | HDR exposure | – |

## `Advanced3DRenderingServices.IblEnvironment3D.SkyboxPreset`

```text
static final enum Advanced3DRenderingServices.IblEnvironment3D.SkyboxPreset
```

Built-in atmospheric cubemap presets tailored to KAGAYAKI story themes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOW_VALLEY` | Crisp winter snow valley sky and snow-bounce ground. |
| `CASTLE_TWILIGHT` | Warm amber sunset castle courtyard horizon. |
| `STARRY_NIGHT` | Deep indigo starry night sky with faint moonlight rim. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Advanced3DRenderingServices.IblEnvironment3D.SkyboxPreset[] values()` | – | – | – | – |
| `static Advanced3DRenderingServices.IblEnvironment3D.SkyboxPreset valueOf(String name)` | – | `name` | – | – |

## `Advanced3DRenderingServices.RenderDocMarkerScope`

```text
static final class Advanced3DRenderingServices.RenderDocMarkerScope implements AutoCloseable
```

Scoped RenderDoc-friendly `GL_KHR_debug` group marker guard (`#0339`) structured into `World3D`, `Billboards`, `PostFX`, and `UI`. Safe no-op when debug markers or `GL_KHR_debug` are disabled.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STANDARD_GROUPS` | `List<String>` | – | Standard RenderDoc capture hierarchy groups emitted per frame. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderDocMarkerScope(int markerId, String groupName, boolean emitGlCall)` | Opens a scoped RenderDoc debug group marker. | `markerId`: numeric application marker ID<br>`groupName`: human-readable RenderDoc group label<br>`emitGlCall`: `true` when GL\_KHR\_debug is enabled and an active GL context exists | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | – | – | – | – |

## `Advanced3DRenderingServices.Scene3DPanoramaBaker`

```text
static final class Advanced3DRenderingServices.Scene3DPanoramaBaker
```

Bakes complex 3D rooms into crisp layered 2D PNG plates directly compatible with `RenderPipeline2D` for low-spec fallback devices (`#0287`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scene3DPanoramaBaker()` | Creates a `Scene3DPanoramaBaker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Advanced3DRenderingServices.Scene3DPanoramaBaker.BakedPanoramaLayer> bakeWorldTo2DLayers(Scene3DWorld world, Camera3D camera, int width, int height, Path outputDir)` | Projects 3D world skybox &amp; meshes through `camera` and writes aligned 2D RGBA8 PNG plates into `outputDir` via `TextureManager#writePng`. | `world`: 3D world graph to bake<br>`camera`: reference 3D camera viewpoint<br>`width`: target logical 2D width (e.g. `1920` or scaled)<br>`height`: target logical 2D height (e.g. `1080` or scaled)<br>`outputDir`: destination directory for generated PNG layers | immutable list of `BakedPanoramaLayer` descriptors | – |

## `Advanced3DRenderingServices.Scene3DPanoramaBaker.BakedPanoramaLayer`

```text
static final record Advanced3DRenderingServices.Scene3DPanoramaBaker.BakedPanoramaLayer
```

Single exported 2D panorama layer backed by a real PNG file.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layerName` | `String` | logical 2D scene layer name (e.g. `"sky"`, `"midground_3d"`) |
| `width` | `int` | exported width matching target `RenderPipeline2D` canvas |
| `height` | `int` | exported height matching target `RenderPipeline2D` canvas |
| `pngPath` | `Path` | written PNG file path |
| `zOrder` | `int` | target 2D layer Z-order |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BakedPanoramaLayer(String layerName, int width, int height, Path pngPath, int zOrder)` | – | `layerName`<br>`width`<br>`height`<br>`pngPath`<br>`zOrder` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String layerName()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `Path pngPath()` | – | – | – | – |
| `int zOrder()` | – | – | – | – |

## `Advanced3DRenderingServices.SsaoPass`

```text
static final class Advanced3DRenderingServices.SsaoPass
```

Screen-Space Ambient Occlusion (SSAO) quality configuration &amp; hemisphere kernel pass (`#0269`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SSAO_FRAGMENT_SHADER` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uDepthTex; uniform float uRadius; uniform float uIntensity; uniform int uEnabled; out vec4 fragColor; void main() { if (uEnabled == 0) { fragColor = vec4(1.0); return; } float baseD = texture(uDepthTex, vUv).r; float occ = 0.0; vec2 offset = vec2(max(uRadius, 0.05) * 0.0025); occ += step(texture(uDepthTex, vUv + vec2(offset.x, 0.0)).r + 0.001, baseD); occ += step(texture(uDepthTex, vUv - vec2(offset.x, 0.0)).r + 0.001, baseD); occ += step(texture(uDepthTex, vUv + vec2(0.0, offset.y)).r + 0.001, baseD); occ += step(texture(uDepthTex, vUv - vec2(0.0, offset.y)).r + 0.001, baseD); float factor = clamp(1.0 - (occ * 0.25) * uIntensity, 0.0, 1.0); fragColor = vec4(vec3(factor), 1.0); } "` | OpenGL 3.3 Core SSAO hemisphere occlusion fragment shader. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SsaoPass()` | Creates an enabled default SSAO configuration suitable for quality menus. | – | – |
| `SsaoPass(boolean enabled, float radius, float intensity, int sampleCount)` | Creates an explicit SSAO configuration. | `enabled`: whether SSAO is active<br>`radius`: world-space hemisphere radius (`[0.05, 5.0]`)<br>`intensity`: occlusion darkening strength (`[0.0, 3.0]`)<br>`sampleCount`: hemisphere tap count (`[8, 64]`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Vector3f> generateHemisphereKernel(int count)` | Generates deterministic tangent-space hemisphere sample offsets weighted toward origin. | `count`: number of kernel vectors | immutable list of tangent-space `Vector3f` offsets | – |
| `float evaluateOcclusion(float centerDepth, float[] neighborDepths)` | Evaluates CPU-equivalent ambient occlusion factor in `[0, 1]` for depth comparisons. | `centerDepth`: depth of target pixel<br>`neighborDepths`: sampled surrounding depths | visibility factor (`1.0f` when unoccluded or disabled, lower in creases) | – |
| `void setEnabled(boolean enabled)` | Toggles SSAO activation for Quality menu controls. | `enabled`: `true` to enable | – | – |
| `boolean isEnabled()` | Returns whether SSAO is enabled. | – | enabled state | – |
| `void setRadius(float radius)` | Sets SSAO hemisphere radius clamped to `[0.05f, 5.0f]`. | `radius`: radius in world units | – | – |
| `float getRadius()` | Returns SSAO hemisphere radius. | – | radius | – |
| `void setIntensity(float intensity)` | Sets SSAO occlusion intensity clamped to `[0.0f, 3.0f]`. | `intensity`: occlusion strength | – | – |
| `float getIntensity()` | Returns SSAO occlusion intensity. | – | intensity | – |
| `void setSampleCount(int sampleCount)` | Sets sample tap count clamped to `[8, 64]`. | `sampleCount`: tap count | – | – |
| `int getSampleCount()` | Returns configured sample tap count. | – | sample count | – |

## `Advanced3DRenderingServices.SubsurfaceScatteringModel`

```text
static final class Advanced3DRenderingServices.SubsurfaceScatteringModel
```

Subsurface Scattering (SSS) approximation for candle wax, foliage, and anime skin (`#0314`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SSS_FUNCTION_GLSL` | `String` | `"vec3 evalSubsurface(vec3 n, vec3 viewDir, vec3 lightDir, vec3 scatterTint, float distortion, float power, float strength, float thickness) { vec3 h = normalize(lightDir + n * distortion); float vdh = pow(clamp(dot(viewDir, -h), 0.0, 1.0), power); return scatterTint * vdh * max(strength, 0.0) * (1.0 - clamp(thickness, 0.0, 0.95)); } "` | OpenGL 3.3 Core GLSL helper snippet for Toon/PBR subsurface rim glow. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubsurfaceScatteringModel(Advanced3DRenderingServices.SubsurfaceScatteringModel.Preset preset)` | Creates an SSS model with default strength `1.0f`. | `preset`: subsurface material preset | – |
| `SubsurfaceScatteringModel(Advanced3DRenderingServices.SubsurfaceScatteringModel.Preset preset, float strength)` | Creates an SSS model with explicit rim glow strength. | `preset`: subsurface material preset<br>`strength`: parameterized translucency intensity (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] evaluateBacklitScattering(Vector3f viewDirFromSurface, Vector3f lightDirToLight, Vector3f surfaceNormal, float thickness)` | Evaluates warm backlit subsurface transmission RGB. | `viewDirFromSurface`: normalized vector from surface toward camera<br>`lightDirToLight`: normalized vector from surface toward light<br>`surfaceNormal`: normalized surface normal<br>`thickness`: normalized thickness in `[0, 1]` | 3-element warm RGB scatter contribution | – |
| `void setStrength(float strength)` | Sets parameterized subsurface glow strength. | `strength`: strength multiplier (`[0, 4.0]`) | – | – |
| `float getStrength()` | Returns configured glow strength. | – | strength | – |
| `Advanced3DRenderingServices.SubsurfaceScatteringModel.Preset getPreset()` | Returns active SSS preset. | – | `Preset` | – |

## `Advanced3DRenderingServices.SubsurfaceScatteringModel.Preset`

```text
static final enum Advanced3DRenderingServices.SubsurfaceScatteringModel.Preset
```

Material subsurface transmission presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAX` | Warm translucent candle wax. |
| `FOLIAGE` | Warm sunlit green/gold translucent tree foliage. |
| `SKIN` | Subtle warm crimson-peach skin rim translucency. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Advanced3DRenderingServices.SubsurfaceScatteringModel.Preset[] values()` | – | – | – | – |
| `static Advanced3DRenderingServices.SubsurfaceScatteringModel.Preset valueOf(String name)` | – | `name` | – | – |
| `float[] getScatterTint()` | Returns the warm subsurface RGB tint. | – | 3-element RGB tint copy | – |
| `float getDistortion()` | Returns the normal distortion factor. | – | distortion weight | – |
| `float getPower()` | Returns the backlit lobe exponent. | – | power exponent | – |

## `Advanced3DRenderingServices.VolumetricGodRaysPass`

```text
static final class Advanced3DRenderingServices.VolumetricGodRaysPass
```

Volumetric crepuscular light shafts (God Rays) post-processing pass (`#0292`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GOD_RAYS_FRAGMENT_SHADER` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uOcclusionTex; uniform vec2 uLightScreenUv; uniform float uDensity; uniform float uWeight; uniform float uDecay; uniform float uExposure; uniform float uFacingFade; out vec4 fragColor; void main() { if (uFacingFade <= 0.001) { fragColor = vec4(0.0); return; } vec2 uv = vUv; vec2 deltaUv = (uv - uLightScreenUv) * (uDensity / 16.0); float illumDecay = 1.0; vec3 acc = vec3(0.0); for (int i = 0; i < 16; i++) { uv -= deltaUv; vec3 sampleCol = texture(uOcclusionTex, clamp(uv, 0.0, 1.0)).rgb; acc += sampleCol * illumDecay * uWeight; illumDecay *= uDecay; } fragColor = vec4(acc * uExposure * uFacingFade, 1.0); } "` | OpenGL 3.3 Core radial light-shaft occlusion scatter fragment shader. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VolumetricGodRaysPass()` | Creates a `VolumetricGodRaysPass` with atmospheric castle-window defaults. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Advanced3DRenderingServices.VolumetricGodRaysPass.GodRayEvaluation evaluate(Camera3D camera, Vector3f lightWorldPos, int viewportW, int viewportH)` | Evaluates god ray screen-space origin and camera-facing fade-out so shafts fade cleanly to zero as soon as the light moves behind the camera. | `camera`: active 3D camera<br>`lightWorldPos`: light source world position (or distant sun point)<br>`viewportW`: logical viewport width<br>`viewportH`: logical viewport height | immutable `GodRayEvaluation` | – |
| `void configure(float baseExposure, float density, float weight, float decay)` | Configures God Ray scatter constants. | `baseExposure`: base additive exposure<br>`density`: ray march step density<br>`weight`: per-sample contribution weight<br>`decay`: exponential attenuation per march step | – | – |
| `float getBaseExposure()` | Returns configured base exposure. | – | base exposure | – |
| `float getDensity()` | Returns configured march density. | – | density | – |
| `float getWeight()` | Returns configured sample weight. | – | weight | – |
| `float getDecay()` | Returns configured decay factor. | – | decay | – |

## `Advanced3DRenderingServices.VolumetricGodRaysPass.GodRayEvaluation`

```text
static final record Advanced3DRenderingServices.VolumetricGodRaysPass.GodRayEvaluation
```

Evaluated radial light shaft parameters for the current frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lightVisibleInFront` | `boolean` | `true` when light source is in front of camera |
| `facingDot` | `float` | cosine angle between camera forward and light direction |
| `lightScreenU` | `float` | normalized horizontal screen coordinate |
| `lightScreenV` | `float` | normalized vertical screen coordinate |
| `effectiveIntensity` | `float` | final attenuated light shaft intensity (`0.0f` behind camera) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GodRayEvaluation(boolean lightVisibleInFront, float facingDot, float lightScreenU, float lightScreenV, float effectiveIntensity)` | – | `lightVisibleInFront`<br>`facingDot`<br>`lightScreenU`<br>`lightScreenV`<br>`effectiveIntensity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean lightVisibleInFront()` | – | – | – | – |
| `float facingDot()` | – | – | – | – |
| `float lightScreenU()` | – | – | – | – |
| `float lightScreenV()` | – | – | – | – |
| `float effectiveIntensity()` | – | – | – | – |

## `AerialPerspectiveTinter`

```text
final class AerialPerspectiveTinter
```

Luftperspektive für 2.5D-Diorama-Billboards (`#1776`, CPU): Eine Ebene wird mit wachsender Szenentiefe zur Horizontfarbe hin gemischt und dabei kontrastkomprimiert. Ab der Fern-Tiefe ist das Ergebnis exakt die Horizontfarbe der Sky-Box.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int tint(int argb, double depth, double farDepth, int horizonArgb, double contrastCompression)` | Färbt eine ARGB-Farbe anhand ihrer Tiefe ein. Der Alphakanal bleibt erhalten. | `argb`: Quellfarbe in ARGB<br>`depth`: Szenentiefe (`>= 0`)<br>`farDepth`: Tiefe, ab der die Horizontfarbe exakt erreicht ist (`> 0`)<br>`horizonArgb`: Horizontfarbe der Sky-Box in ARGB<br>`contrastCompression`: Kontrastkompression in `[0, 1]`; `0` lässt den Kontrast unberührt | eingefärbte ARGB-Farbe | `IllegalArgumentException`: wenn Tiefe oder Fern-Tiefe ungültig sind |

## `AeroMotion2D`

```text
final class AeroMotion2D
```

2D-Strömungskopplung (`#1147`): Auftrieb aus dem Anstellwinkel (linear bis zum Strömungsabriss), Magnus-Kraft rotierender Körper, laminarer (linearer) Widerstand und statischer Auftrieb. Koordinaten wie in `SolidWorld2D`: Y zeigt nach unten, „oben" ist also `-y`. Winkel sind mathematisch positiv im Sinn „Nase nach oben bei Flug nach `+x`".

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AeroMotion2D.Force force(AeroMotion2D.Profile p, double vx, double vy, double pitch, double spin)` | Berechnet die Strömungskraft. | `p`: Kennwerte<br>`vx`: Geschwindigkeit relativ zur Luft X<br>`vy`: Geschwindigkeit relativ zur Luft Y (nach unten positiv)<br>`pitch`: Lage der Flügelsehne in rad (0 = Nase nach `+x`, positiv = Nase oben)<br>`spin`: Drehrate in rad/s (positiv = Backspin bei Flug nach `+x`) | Kraft ohne Gewichtskraft | – |

## `AeroMotion2D.Force`

```text
static final record AeroMotion2D.Force
```

Kraftvektor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X |
| `y` | `double` | Y (positiv nach unten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Force(double x, double y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `AeroMotion2D.Profile`

```text
static final record AeroMotion2D.Profile
```

Aerodynamische Kennwerte (alle Beiwerte bereits mit Dichte und Fläche verrechnet).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `liftSlope` | `double` | Auftrieb je Radiant Anstellwinkel und je (Geschwindigkeit)² |
| `stallAngle` | `double` | Anstellwinkel in rad, ab dem der Auftrieb bis 90° linear auf 0 abfällt |
| `linearDrag` | `double` | laminarer Widerstand je Geschwindigkeit |
| `magnus` | `double` | Magnus-Kraft je (Drehrate · Geschwindigkeit) |
| `buoyancy` | `double` | statischer Auftrieb als Kraft nach oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Profile(double liftSlope, double stallAngle, double linearDrag, double magnus, double buoyancy)` | – | `liftSlope`<br>`stallAngle`<br>`linearDrag`<br>`magnus`<br>`buoyancy` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double liftSlope()` | – | – | – | – |
| `double stallAngle()` | – | – | – | – |
| `double linearDrag()` | – | – | – | – |
| `double magnus()` | – | – | – | – |
| `double buoyancy()` | – | – | – | – |

## `AfterimageTrail2D`

```text
final class AfterimageTrail2D
```

Poolbasierter Bewegungs-Trail und Ghost-Afterimage-Generator (`#1182`). Alle Trail-Punkte liegen in einem fest vorab angelegten Pool. Ein Punkt wird nach Ablauf seiner Lebensdauer wieder frei; ist der Pool voll, wird der älteste Punkt wiederverwendet. Dadurch entstehen während der Nutzung keine Speicherzuweisungen, und nach dem Ausblenden sind alle Punkte wieder frei. Der Alpha-Wert fällt linear über die Lebensdauer ab. Erzeugt wird nur oberhalb einer Geschwindigkeitsschwelle.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AfterimageTrail2D(int capacity, double lifetime, double speedThreshold)` | Erzeugt einen Trail mit festem Pool. | `capacity`: maximale Punktanzahl im Pool, positiv<br>`lifetime`: Lebensdauer eines Punkts in Sekunden, positiv<br>`speedThreshold`: Geschwindigkeitsschwelle, ab der Punkte erzeugt werden, nicht negativ | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean emitIfFast(double px, double py, double speed)` | Erzeugt einen Punkt, wenn die Geschwindigkeit die Schwelle erreicht. | `px`: aktuelle X-Position<br>`py`: aktuelle Y-Position<br>`speed`: aktuelle Geschwindigkeit | `true`, wenn ein Punkt erzeugt wurde | – |
| `void emit(double px, double py)` | Erzeugt unabhängig von der Geschwindigkeit einen Punkt; ist der Pool voll, wird der älteste Punkt ersetzt. | `px`: X-Position<br>`py`: Y-Position | – | – |
| `void update(double dt)` | Altert alle lebenden Punkte und gibt abgelaufene Punkte in den Pool zurück. | `dt`: vergangene Zeit in Sekunden, nicht negativ | – | `IllegalArgumentException`: wenn `dt` negativ ist |
| `double alpha(int index)` | Liefert den Alpha-Wert eines Punkts von `1` (frisch) bis `0` (abgelaufen). | `index`: Poolindex | Alpha in `[0, 1]`, `0` für freie Punkte | – |
| `int activeCount()` | Liefert die Anzahl lebender Punkte. | – | aktive Punktanzahl | – |
| `int capacity()` | Liefert die feste Poolgröße. | – | Pool-Kapazität | – |
| `double x(int index)` | Liefert die X-Position eines Pool-Eintrags. | `index`: Poolindex | X-Koordinate | – |
| `double y(int index)` | Liefert die Y-Position eines Pool-Eintrags. | `index`: Poolindex | Y-Koordinate | – |
| `boolean isAlive(int index)` | Prüft, ob ein Pool-Eintrag lebt. | `index`: Poolindex | `true`, wenn der Punkt aktiv ist | – |

## `AimConstraintChain`

```text
final class AimConstraintChain
```

Look-At-/Aim-Constraint mit Gewichtskette (`#4835`): verteilt die nötige Drehung gemäß Gewichten auf mehrere Bones (z. B. Wirbelsäule, Hals, Kopf) mit einer Grenze je Gelenk. Die Grenze ist der größte erlaubte Winkel zwischen der resultierenden lokalen Rotation und der Bind-Pose. Wird sie erreicht, verfällt der Überschuss; er wird nicht auf andere Gelenke umverteilt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AimConstraintChain(SkeletonAsset skeleton, List<AimConstraintChain.Link> links, Vector3f forwardLocal)` | Erstellt die Kette. | `skeleton`: Skelett<br>`links`: Glieder von der Wurzel zum Ende; jedes muss Vorfahre des nächsten sein<br>`forwardLocal`: Blick-/Zielachse im Raum des letzten Bones | `IllegalArgumentException`: bei leerer oder unverbundener Kette |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float solve(PoseBuffer pose, int poseIndex, Vector3f target)` | Richtet das Kettenende auf einen Punkt aus. | `pose`: animierte Pose (nur Rotationen werden geändert)<br>`poseIndex`: Posenindex<br>`target`: Ziel im Modellraum | verbleibender Winkel zwischen Zielachse und Ziel in Radiant | – |

## `AimConstraintChain.Link`

```text
static final record AimConstraintChain.Link
```

Ein Glied der Kette.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bone` | `String` | Bone-Name |
| `weight` | `float` | Anteil an der Gesamtdrehung |
| `maxAngle` | `float` | Grenze in Radiant gegenüber der Bind-Pose |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Link(String bone, float weight, float maxAngle)` | – | `bone`<br>`weight`<br>`maxAngle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String bone()` | – | – | – | – |
| `float weight()` | – | – | – | – |
| `float maxAngle()` | – | – | – | – |

## `AnalogFilmPass`

```text
final class AnalogFilmPass
```

Analogfilm-Look (`#1501`): Körnung, rote Halation und Bildstand-Zittern (Gate-Weave). Halation entsteht nur an starken Kanten: ein Pixel erhält sie, wenn im Umkreis `{@value #RADIUS}` ein Kantenpixel liegt (Helligkeitssprung zum direkten Nachbarn über dem Schwellwert), das um mehr als den Schwellwert heller ist. Flächen, weiche Verläufe und schwache Kanten bleiben unverändert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RADIUS` | `int` | `4` | Reichweite des Lichthofs in Pixeln. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] weaveOffset(int frame, AnalogFilmPass.Settings s)` | Versatz des Bildes in Pixeln (deterministisch je Bild). | `frame`: Bildzähler<br>`s`: Einstellungen | `{dx, dy}`, betragsmäßig höchstens `weave` | – |
| `static float[] halationMask(float[] rgb, int w, int h, AnalogFilmPass.Settings s)` | Halation-Maske. | `rgb`: Bild<br>`w`: Breite<br>`h`: Höhe<br>`s`: Einstellungen | Maske je Pixel in `[0, 1]` | – |
| `static float[] apply(float[] rgb, int w, int h, int frame, AnalogFilmPass.Settings s)` | CPU-Referenz des Passes (Zittern mit ganzzahligem Versatz gerundet). | `rgb`: Bild<br>`w`: Breite<br>`h`: Höhe<br>`frame`: Bildzähler<br>`s`: Einstellungen | neues Bild | – |

## `AnalogFilmPass.GlPass`

```text
static final class AnalogFilmPass.GlPass implements AutoCloseable
```

GPU-Variante (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader und Vertex-Array an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int imageTex, int targetFbo, int width, int height, int frame, AnalogFilmPass.Settings s)` | Rendert den Effekt. | `imageTex`: Eingabe<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe<br>`frame`: Bildzähler<br>`s`: Einstellungen | – | – |
| `void close()` | – | – | – | – |

## `AnalogFilmPass.Settings`

```text
static final record AnalogFilmPass.Settings
```

Einstellungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `threshold` | `float` | Kontrastschwelle (Luminanzdifferenz) |
| `halation` | `float` | Stärke des roten Lichthofs |
| `grain` | `float` | Kornamplitude |
| `weave` | `float` | maximaler Bildversatz in Pixeln |
| `seed` | `int` | Startwert für Korn und Zittern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(float threshold, float halation, float grain, float weave, int seed)` | – | `threshold`<br>`halation`<br>`grain`<br>`weave`<br>`seed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float threshold()` | – | – | – | – |
| `float halation()` | – | – | – | – |
| `float grain()` | – | – | – | – |
| `float weave()` | – | – | – | – |
| `int seed()` | – | – | – | – |

## `AnamorphicBokehPass`

```text
final class AnamorphicBokehPass implements AutoCloseable
```

Tiefenunschärfe mit ovalem Bokeh anamorpher Objektive: Zerstreuungskreise sind um `squeezeRatio` vertikal gestreckt (`#1730`). Horizontale Flares liefert `AnamorphicFlarePass`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnamorphicBokehPass()` | Übersetzt den Shader; braucht einen aktiven GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int source, int coc, float squeezeRatio, int targetFbo, int width, int height)` | Rendert die Unschärfe. | `source`: Szenenfarbe<br>`coc`: Zerstreuungsradius in Pixeln (Rotkanal, bis 16)<br>`squeezeRatio`: vertikale Streckung, z. B. 2,0<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `AnamorphicFlarePass`

```text
final class AnamorphicFlarePass implements AutoCloseable
```

Anamorpher Lichtstreifen (`#1495`): Spitzlichter über dem Schwellwert laufen durch eine reine Breiten-Mip-Kette (Höhe bleibt), werden wieder hochgefiltert und getönt auf das Bild addiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnamorphicFlarePass(int width, int height, int levels)` | Legt die Mip-Kette an. | `width`: Breite der Quelle<br>`height`: Höhe der Quelle<br>`levels`: Anzahl der Halbierungen (`>= 1`); mehr Stufen ergeben längere Streifen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int targetFbo, float threshold, float tintR, float tintG, float tintB)` | Schreibt Quelle plus getönte Streifen ins Ziel. | `sourceTexture`: HDR-Quelle in voller Größe<br>`targetFbo`: Ziel-Framebuffer in voller Größe<br>`threshold`: Helligkeitsschwelle<br>`tintR`: Tönung Rot<br>`tintG`: Tönung Grün<br>`tintB`: Tönung Blau | – | – |
| `void close()` | – | – | – | – |

## `AnimatedExportTool`

```text
final class AnimatedExportTool
```

Schreibt Frame-Folgen als animiertes GIF89a mit Alpha-Transparenz und Frame-Verzögerungen (#1565). Die Farben werden auf einen 6×6×6-Farbwürfel (216 Farben) quantisiert. Pixel mit Alpha unter 128 erhalten den reservierten Transparenz-Index 216. Jeder Frame nutzt Disposal „auf Hintergrund wiederherstellen“, damit transparente Bereiche nicht nachleuchten. Das Ergebnis ist eine endlos wiederholte Schleife. APNG und der direkte Zugriff auf den Render-Graph sind noch nicht umgesetzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void writeGif(OutputStream out, int width, int height, List<AnimatedExportTool.Frame> frames)` | Schreibt alle Frames als animiertes GIF in den Zielstrom. | `out`: Zielstrom; wird nicht geschlossen<br>`width`: Bildbreite (1 bis 65535)<br>`height`: Bildhöhe (1 bis 65535)<br>`frames`: Frames in Abspielreihenfolge, mindestens einer | – | `IOException`: bei Schreibfehlern<br>`IllegalArgumentException`: bei ungültigen Maßen, leerer Frameliste oder falscher Pixelanzahl |

## `AnimatedExportTool.Frame`

```text
static final record AnimatedExportTool.Frame
```

Ein Frame der Ausgabe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `argb` | `int[]` | Pixel als ARGB, zeilenweise, Länge `width * height` |
| `delayMs` | `int` | Anzeigedauer in Millisekunden; wird auf 10-ms-Schritte gerundet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(int[] argb, int delayMs)` | Erzeugt einen Frame mit defensiver Kopie der Pixel. | `argb`<br>`delayMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] argb()` | Liefert eine Kopie der Pixel. | – | ARGB-Pixel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int delayMs()` | – | – | – | – |

## `AnimatedLightCookie`

```text
final record AnimatedLightCookie
```

Animierte Light-Cookie-Modulation (`#1463`): Flackern, Rotation und UV-Scroll als reine Funktion der Spielzeit. Steht die Spieluhr, ist der Zustand bitgleich; nichts wird intern aufsummiert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rotationSpeed` | `double` | Drehgeschwindigkeit in Radiant je Sekunde |
| `scrollU` | `double` | UV-Scroll in U je Sekunde |
| `scrollV` | `double` | UV-Scroll in V je Sekunde |
| `baseIntensity` | `double` | Grundhelligkeit |
| `flickerAmplitude` | `double` | maximale Abweichung durch Flackern |
| `flickerHz` | `double` | Flacker-Stützstellen je Sekunde |
| `seed` | `long` | Zufallssaat des Flackerns |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TRANSFORM_GLSL` | `String` | `"vec2 cookieUv(vec2 uv, float rotation, vec2 offset) { vec2 p = uv - 0.5; float c = cos(rotation); float s = sin(rotation); return fract(vec2(c * p.x - s * p.y, s * p.x + c * p.y) + 0.5 + offset); } "` | GLSL-Gegenstück zu `transformUv`; `offset` und `rotation` stammen aus `State`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimatedLightCookie(double rotationSpeed, double scrollU, double scrollV, double baseIntensity, double flickerAmplitude, double flickerHz, long seed)` | – | `rotationSpeed`<br>`scrollU`<br>`scrollV`<br>`baseIntensity`<br>`flickerAmplitude`<br>`flickerHz`<br>`seed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnimatedLightCookie.State stateAt(double seconds)` | Zustand zu einer Spielzeit. | `seconds`: Spielzeit | Zustand | – |
| `AnimatedLightCookie.State state(GameClock clock)` | Zustand zur Zeit der Spieluhr. | `clock`: Spieluhr | Zustand | – |
| `static double[] transformUv(AnimatedLightCookie.State state, double u, double v)` | Wendet Rotation um die Texturmitte und Scroll auf eine UV an. | `state`: Zustand<br>`u`: U<br>`v`: V | `{u, v}` in `[0, 1)` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double rotationSpeed()` | – | – | – | – |
| `double scrollU()` | – | – | – | – |
| `double scrollV()` | – | – | – | – |
| `double baseIntensity()` | – | – | – | – |
| `double flickerAmplitude()` | – | – | – | – |
| `double flickerHz()` | – | – | – | – |
| `long seed()` | – | – | – | – |

## `AnimatedLightCookie.State`

```text
static final record AnimatedLightCookie.State
```

Animationszustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rotation` | `double` | Winkel in Radiant |
| `offsetU` | `double` | Scroll in `[0, 1)` |
| `offsetV` | `double` | Scroll in `[0, 1)` |
| `intensity` | `double` | Helligkeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(double rotation, double offsetU, double offsetV, double intensity)` | – | `rotation`<br>`offsetU`<br>`offsetV`<br>`intensity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double rotation()` | – | – | – | – |
| `double offsetU()` | – | – | – | – |
| `double offsetV()` | – | – | – | – |
| `double intensity()` | – | – | – | – |

## `AnimatedSpriteNode`

```text
class AnimatedSpriteNode extends SpriteNode
```

Sprite-sheet grid-animated `SpriteNode` advancing UV sub-rectangles across frames over time. Supports `PlayMode#LOOP`, `PlayMode#PING_PONG`, and `PlayMode#ONCE` playback in O(1) per frame step without drift or index overflow even for huge delta times.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimatedSpriteNode(String id, int columns, int rows, float fps)` | Creates a looping `AnimatedSpriteNode` with `PlayMode#LOOP` and `frameCount = columns * rows`. | `id`: optional node identifier<br>`columns`: number of grid columns in the sprite sheet (`> 0`)<br>`rows`: number of grid rows in the sprite sheet (`> 0`)<br>`fps`: playback speed in frames per second (`>= 0`, finite) | – |
| `AnimatedSpriteNode(String id, int columns, int rows, float fps, AnimatedSpriteNode.PlayMode playMode)` | Creates an `AnimatedSpriteNode` with explicit `PlayMode`. | `id`: optional node identifier<br>`columns`: number of grid columns in the sprite sheet (`> 0`)<br>`rows`: number of grid rows in the sprite sheet (`> 0`)<br>`fps`: playback speed in frames per second (`>= 0`, finite)<br>`playMode`: non-null playback mode | – |
| `AnimatedSpriteNode(String id, String tag, int columns, int rows, float fps, AnimatedSpriteNode.PlayMode playMode)` | Creates an `AnimatedSpriteNode` with explicit lookup tag and `PlayMode`. | `id`: optional node identifier<br>`tag`: optional scene lookup tag<br>`columns`: number of grid columns in the sprite sheet (`> 0`)<br>`rows`: number of grid rows in the sprite sheet (`> 0`)<br>`fps`: playback speed in frames per second (`>= 0`, finite)<br>`playMode`: non-null playback mode | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt)` | – | `dt` | – | – |
| `Rect2f computeFrameUv(int frameIndex)` | Computes the normalized UV sub-rectangle for zero-based grid frame index `frameIndex`. | `frameIndex`: zero-based frame index clamped into `[0, frameCount - 1]` | normalized UV sub-rectangle within the sprite sheet | – |
| `void reset()` | Resets animation time and frame back to frame `0`. | – | – | – |
| `int getColumns()` | Returns sprite-sheet grid column count. | – | column count (`> 0`) | – |
| `int getRows()` | Returns sprite-sheet grid row count. | – | row count (`> 0`) | – |
| `int getFrameCount()` | Returns active frame count played across the grid. | – | frame count in `[1, columns * rows]` | – |
| `AnimatedSpriteNode setFrameCount(int frameCount)` | Sets the active frame count when trailing cells of the grid are empty. | `frameCount`: number of valid frames in `[1, columns * rows]` | `this` for fluent chaining | – |
| `float getFps()` | Returns playback speed in frames per second. | – | frames per second | – |
| `AnimatedSpriteNode setFps(float fps)` | Updates playback speed in frames per second. | `fps`: frames per second (`>= 0`, finite) | `this` for fluent chaining | – |
| `AnimatedSpriteNode.PlayMode getPlayMode()` | Returns active `PlayMode`. | – | active `PlayMode` | – |
| `AnimatedSpriteNode setPlayMode(AnimatedSpriteNode.PlayMode playMode)` | Sets the active `PlayMode`. | `playMode`: playback progression mode (must not be `null`) | `this` for fluent chaining | – |
| `int getCurrentFrame()` | Returns the current zero-based frame index. | – | current zero-based frame index | – |
| `AnimatedSpriteNode setCurrentFrame(int frameIndex)` | Jumps immediately to the specified zero-based frame index. | `frameIndex`: frame index in `[0, frameCount - 1]` | `this` for fluent chaining | – |
| `boolean isPaused()` | Returns whether playback is paused. | – | `true` if paused | – |
| `AnimatedSpriteNode setPaused(boolean paused)` | Pauses or resumes frame progression. | `paused`: `true` to pause playback | `this` for fluent chaining | – |
| `boolean isFinished()` | Returns `true` when `PlayMode#ONCE` has reached the final frame. | – | `true` if finished | – |

## `AnimatedSpriteNode.PlayMode`

```text
static final enum AnimatedSpriteNode.PlayMode
```

Playback progression mode across sprite-sheet grid frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOOP` | Loops continuously from the last frame back to frame 0. |
| `PING_PONG` | Reverses playback direction cleanly at the first and last frames. |
| `ONCE` | Plays once from frame 0 to the final frame and stops there. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnimatedSpriteNode.PlayMode[] values()` | – | – | – | – |
| `static AnimatedSpriteNode.PlayMode valueOf(String name)` | – | `name` | – | – |

## `AnimationEngine`

```text
final class AnimationEngine
```

Central manager updating active `ATLTransform` timelines bound to `SceneNode`s. Each animation is tracked by a unique string identifier. Calling `play(String, SceneNode, ATLTransform)` immediately starts the animation against the node's `Transform2D`; subsequent calls to `update(double)` advance all active animations and automatically remove finished ones.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimationEngine()` | Creates a new `AnimationEngine` with no active animations. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void play(String id, SceneNode node, ATLTransform anim)` | Starts and registers an `ATLTransform` bound to `node` under identifier `id`. If an animation with the same `id` is already active, it is replaced. | `id`: unique animation identifier (non-null, non-blank)<br>`node`: target scene node whose `Transform2D` will be animated (non-null)<br>`anim`: ATL animation timeline (non-null) | – | – |
| `void play(String id, SceneNode node, ATLTransform anim, Runnable onComplete)` | Starts and registers an `ATLTransform` bound to `node` with an optional completion callback. | `id`: unique animation identifier (non-null, non-blank)<br>`node`: target scene node (non-null)<br>`anim`: ATL animation timeline (non-null)<br>`onComplete`: optional callback invoked when the animation completes naturally (may be `null`) | – | – |
| `boolean stop(String id)` | Stops and removes the active animation associated with `id`. | `id`: animation identifier | `true` if an active animation was stopped and removed | – |
| `void stopAll()` | Stops and clears all active animations. | – | – | – |
| `void update(double dt)` | Advances all active animations by `dt` seconds and removes any animations that finish. | `dt`: elapsed frame delta in seconds | – | – |
| `boolean isPlaying(String id)` | Returns whether an animation with `id` is currently active and unfinished. | `id`: animation identifier | `true` if currently playing | – |
| `int getActiveCount()` | Returns the number of currently active animations. | – | active animation count | – |
| `ATLTransform getAnimation(String id)` | Returns the active `ATLTransform` registered under `id`, or `null`. | `id`: animation identifier | active `ATLTransform`, or `null` | – |
| `List<String> getActiveIds()` | Returns an unmodifiable snapshot of currently active animation IDs in registration order. | – | active animation identifiers | – |

## `AnimGraph`

```text
final class AnimGraph
```

Kompilierter, unveränderlicher Animations-Graph (DAG) für `AnimGraphRuntime` (`#4823`). Knotenarten: `NodeType#CLIP` (tastet eine `PoseSource` ab), `NodeType#BLEND` (zwei Eingänge, Gewicht aus einem Parameter), `NodeType#TWO_BONE_IK` (analytische Zwei-Gelenk-IK auf eine Zielposition im Modellraum) und `NodeType#STATE` (Zustandsknoten: wählt per Parameter einen Eingang und blendet beim Wechsel über eine Crossfade-Zeit). Eingänge verweisen immer auf früher angelegte Knoten, der Graph ist damit per Konstruktion azyklisch. `Builder#build(int)` prüft Indizes und Bones, entfernt nicht erreichbare Knoten aus der Auswertung, markiert Knoten mit mehreren Verbrauchern (geteilte Teilgraphen) für den Ergebnis-Cache je Charakter und berechnet die Anzahl benötigter Zwischen- und Cache-Posen (`scratchPoses()`) für den Pose-Pool.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SkeletonAsset skeleton()` | Liefert das Skelett. | – | Skelett | – |
| `int nodeCount()` | Liefert die Knotenanzahl. | – | Knoten | – |
| `AnimGraph.NodeType nodeType(int node)` | Liefert die Art eines Knotens. | `node`: Knoten | Art | – |
| `float crossfadeSeconds(int node)` | Liefert die Überblendzeit eines Zustandsknotens. | `node`: Zustandsknoten | Crossfade in Sekunden (`0` bei anderen Knotenarten) | – |
| `String parameterName(int index)` | Liefert den Namen eines Parameters. | `index`: Parameterindex | Name | – |
| `float parameterDefault(int index)` | Liefert den Startwert eines Parameters. | `index`: Parameterindex | Standardwert | – |
| `int outputNode()` | Liefert den Ausgabeknoten. | – | Knotenindex | – |
| `boolean isReachable(int node)` | Prüft, ob ein Knoten vom Ausgabeknoten aus erreichbar ist. | `node`: Knoten | `true`, wenn er ausgewertet werden kann | – |
| `int parameterCount()` | Liefert die Parameteranzahl. | – | Parameter | – |
| `int parameterIndex(String name)` | Sucht einen Parameter per Namen. | `name`: Name | Index oder `-1` | – |
| `int sharedNodeCount()` | Liefert die Anzahl geteilter Knoten (mehr als ein Verbraucher), deren Ergebnis je Charakter nur einmal berechnet wird. | – | geteilte Knoten | – |
| `int scratchPoses()` | Liefert die Zahl benötigter Zwischen- und Cache-Posen je Auswertung (Größe eines Pool-Eintrags). | – | Zwischenposen | – |
| `static AnimGraph.Builder builder(SkeletonAsset skeleton)` | Erstellt einen Builder. | `skeleton`: Skelett aller Posen | Builder | – |

## `AnimGraph.Builder`

```text
static final class AnimGraph.Builder
```

Baut einen `AnimGraph`; Knoten können nur auf bereits angelegte Knoten verweisen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int parameter(String name, float defaultValue)` | Legt einen Parameter an. | `name`: eindeutiger Name<br>`defaultValue`: Startwert je Charakter | Parameterindex | – |
| `int clip(PoseSource source, float speed, boolean loop)` | Legt einen Clip-Knoten an. | `source`: Quelle (Bone-Anzahl muss zum Skelett passen)<br>`speed`: Abspielgeschwindigkeit<br>`loop`: Schleife statt Anhalten am Ende | Knotenindex | – |
| `int blend(int a, int b, int weightParam)` | Legt einen Blend-Knoten an. | `a`: Eingang A<br>`b`: Eingang B<br>`weightParam`: Parameter mit dem Gewicht von B (`0..1`) | Knotenindex | – |
| `int twoBoneIk(int input, int rootBone, int midBone, int endBone, int targetParam, int weightParam)` | Legt einen Zwei-Gelenk-IK-Knoten an. | `input`: Eingangspose<br>`rootBone`: erstes Gelenk (z. B. Oberarm)<br>`midBone`: mittleres Gelenk (Kind von `rootBone`)<br>`endBone`: Endeffektor (Kind von `midBone`)<br>`targetParam`: erster von drei aufeinanderfolgenden Parametern (Ziel x, y, z im Modellraum)<br>`weightParam`: Parameter mit dem IK-Gewicht (`0..1`) | Knotenindex | – |
| `int state(int stateParam, float crossfadeSeconds, int... states)` | Legt einen Zustandsknoten an. | `stateParam`: Parameter mit dem aktiven Zustandsindex<br>`crossfadeSeconds`: Überblendzeit bei Zustandswechsel<br>`states`: Eingänge je Zustand | Knotenindex | – |
| `AnimGraph build(int outputNode)` | Kompiliert den Graphen. | `outputNode`: Ausgabeknoten | Graph | – |

## `AnimGraph.NodeType`

```text
static final enum AnimGraph.NodeType
```

Knotenarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLIP` | Clip-Abtastung. |
| `BLEND` | Lineares Blending zweier Eingänge. |
| `TWO_BONE_IK` | Zwei-Gelenk-IK. |
| `STATE` | Zustandsknoten mit Crossfade. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnimGraph.NodeType[] values()` | – | – | – | – |
| `static AnimGraph.NodeType valueOf(String name)` | – | `name` | – | – |

## `AnimGraphRuntime`

```text
final class AnimGraphRuntime
```

Laufzeit für `AnimGraph`: wertet den Graphen je Charakter in einer Pull-basierten Pose-Pipeline aus (`#4823`). `update(float)` schreibt für jeden Charakter die Ausgabepose in `output()` (Pose-Index = Charakterindex). Die Auswertung beginnt am Ausgabeknoten und zieht nur benötigte Eingänge: Blend-Knoten mit Gewicht 0 oder 1 werten nur einen Eingang aus, Zustandsknoten nur den aktiven (und während des Crossfades den vorherigen) Zustand; Knoten mit mehreren Verbrauchern werden je Charakter nur einmal berechnet und danach aus einer Cache-Pose kopiert. Zwischenposen stammen aus einem Pool gemeinsam genutzter `PoseBuffer`s (`AnimGraph#scratchPoses()` Posen je Eintrag), der je laufendem Job einen Eintrag ausleiht. Mit einem `JobSystem` werden die Charaktere in Blöcke geteilt und parallel ausgewertet; ohne Job-System läuft alles auf dem aufrufenden Thread. Der Auswertungspfad ist bis auf die Job-Handles allokationsfrei. Parameter werden zwischen Updates gesetzt; `update(float)` darf nicht gleichzeitig mit anderen Methoden aufgerufen werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimGraphRuntime(AnimGraph graph, int capacity, JobSystem jobs)` | Erstellt eine Laufzeit. | `graph`: kompilierter Graph<br>`capacity`: maximale Charakteranzahl<br>`jobs`: Job-System für parallele Auswertung oder `null` für single-threaded | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addCharacter()` | Fügt einen Charakter mit den Parameter-Standardwerten hinzu. | – | Charakterindex (= Pose-Index in `output()`) | `IllegalStateException`: wenn die Kapazität erschöpft ist |
| `int characterCount()` | Liefert die Charakteranzahl. | – | Charaktere | – |
| `void setParameter(int character, int param, float value)` | Setzt einen Parameter. | `character`: Charakter<br>`param`: Parameterindex<br>`value`: Wert | – | – |
| `float parameter(int character, int param)` | Liest einen Parameter. | `character`: Charakter<br>`param`: Parameterindex | Wert | – |
| `float nodeTime(int character, int node)` | Liefert die lokale Zeit eines Clip-Knotens bzw. die Crossfade-Zeit eines Zustandsknotens. | `character`: Charakter<br>`node`: Knoten | Zeit in Sekunden | – |
| `int activeState(int character, int node)` | Liefert den aktiven Zustand eines Zustandsknotens. | `character`: Charakter<br>`node`: Zustandsknoten | Zustandsindex | – |
| `int previousState(int character, int node)` | Liefert den vorherigen Zustand eines Zustandsknotens (Quelle der laufenden Überblendung). | `character`: Charakter<br>`node`: Zustandsknoten | Zustandsindex oder `-1`, wenn noch kein Wechsel stattfand | – |
| `void restoreNode(int character, int node, int current, int previous, float time)` | Stellt den Laufzeitzustand eines Knotens wieder her (Austausch des Graphen im laufenden Spiel): Zeit eines Clips bzw. Zustand, Vorgänger und Überblendzeit eines Zustandsknotens. | `character`: Charakter<br>`node`: Knoten<br>`current`: aktueller Zustand (bei Clips `0`)<br>`previous`: vorheriger Zustand oder `-1`<br>`time`: Clipzeit bzw. Überblendzeit in Sekunden | – | – |
| `PoseBuffer output()` | Liefert den Ausgabepuffer (eine Pose je Charakter). | – | Ausgabeposen | – |
| `int poolEntriesCreated()` | Liefert die Anzahl bisher angelegter Pool-Einträge. | – | Pool-Einträge | – |
| `long lastEvaluatedNodes()` | Liefert die Summe der im letzten Update berechneten Knoten über alle Charaktere (ohne Cache-Treffer). | – | ausgewertete Knoten | – |
| `long lastCacheHits()` | Liefert die Summe der im letzten Update aus dem Ergebnis-Cache geteilter Knoten bedienten Abfragen. | – | Cache-Treffer | – |
| `void update(float deltaSeconds)` | Schreitet alle Charaktere um `dt` fort und wertet ihre Graphen aus. | `deltaSeconds`: Zeitschritt in Sekunden | – | – |

## `AnimLayerStack`

```text
final class AnimLayerStack
```

Animationsebenen mit Bone-Masken über einer Basispose (`#4832`). Jede Ebene hat einen Clip, eine Maske (Gewicht je Bone), ein Ebenengewicht und einen Modus: `Mode#OVERRIDE` blendet die Pose zum Clip, `Mode#ADDITIVE` addiert die Differenz des Clips zu seiner Referenzpose. Die Ebenen werden in Anlege-Reihenfolge angewendet. Die Maske wirkt auf die lokalen Bone-Transformationen: Bones mit effektivem Gewicht 0 werden nicht angefasst (bitgleich zur Basis); im Modellraum folgen Kinder maskierter Bones naturgemäß ihren Eltern. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimLayerStack(SkeletonAsset skeleton)` | Erzeugt einen leeren Stapel. | `skeleton`: Skelett aller Posen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] mask(SkeletonAsset skeleton, String... boneNames)` | Erzeugt eine Maske mit Gewicht 1 auf den genannten Bones und 0 sonst. | `skeleton`: Skelett<br>`boneNames`: Bone-Namen | Gewicht je Bone | `IllegalArgumentException`: bei unbekanntem Bone |
| `int addLayer(PoseSource source, AnimLayerStack.Mode mode, float[] mask, float referenceTime)` | Legt eine Ebene an (Ebenengewicht 1). Bei `Mode#ADDITIVE` ist die Referenzpose die Clip-Pose zur Zeit `referenceTime`. | `source`: Clip der Ebene<br>`mode`: Verknüpfung<br>`mask`: Gewicht je Bone (`0..1`, wird kopiert)<br>`referenceTime`: Zeit der Referenzpose in Sekunden (nur additiv) | Ebenenindex | `IllegalArgumentException`: wenn Clip oder Maske nicht zum Skelett passen |
| `void setWeight(int layer, float weight)` | Setzt das Ebenengewicht. | `layer`: Ebene<br>`weight`: Gewicht (`0..1`, wird geklemmt) | – | – |
| `void setTime(int layer, float time)` | Setzt die Abspielzeit einer Ebene. | `layer`: Ebene<br>`time`: Zeit in Sekunden | – | – |
| `void apply(PoseBuffer pose, int index)` | Wendet alle Ebenen auf eine Pose an (in place). | `pose`: Puffer mit der Basispose<br>`index`: Pose-Index | – | – |

## `AnimLayerStack.Mode`

```text
static final enum AnimLayerStack.Mode
```

Verknüpfung einer Ebene mit der darunterliegenden Pose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OVERRIDE` | Ersetzt die Pose anteilig durch die Clip-Pose. |
| `ADDITIVE` | Addiert `Clip − Referenz` anteilig. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AnimLayerStack.Mode[] values()` | – | – | – | – |
| `static AnimLayerStack.Mode valueOf(String name)` | – | `name` | – | – |

## `AnimMontage`

```text
final class AnimMontage
```

Abschnittbasiertes Montage-System für Einmal-Aktionen wie Angriffe, Combos und Emotes (`#4872`). Eine Montage gliedert einen `PoseSource`-Clip in benannte Abschnitte (`Section`) mit einem Slot-Layer, Blend-In-/Blend-Out-Zeiten sowie Eingabefenstern für Verzweigungen. Eine Combo-Eingabe über `Playback#triggerBranch(String)` wird nur innerhalb des aktiven Fensters akzeptiert und springt am Abschnittsübergang (oder sofort) deterministisch in den Zielabschnitt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimMontage(PoseSource source, String slotName, float blendInSeconds, float blendOutSeconds, List<AnimMontage.Section> sections)` | Erzeugt eine Montage über einem `PoseSource`-Clip. | `source`: Quell-Clip<br>`slotName`: Slot-Layer-Name (z. B. `"UpperBody"` oder `"FullBody"`)<br>`blendInSeconds`: Einblenddauer in Sekunden (&ge; 0)<br>`blendOutSeconds`: Ausblenddauer in Sekunden (&ge; 0)<br>`sections`: geordnete Abschnittsliste (mindestens 1) | `IllegalArgumentException`: bei ungültigen Parametern, Duplikaten oder fehlendem Verweisziel |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnimMontage.Playback play(String startSection)` | Startet die Montage am angegebenen Abschnitt. | `startSection`: Name des Startabschnitts | neue Wiedergabe-Instanz | `IllegalArgumentException`: bei unbekanntem Abschnitt |
| `String slotName()` | Liefert den Slot-Layer-Namen. | – | Slot-Name | – |
| `Map<String, AnimMontage.Section> sections()` | Liefert alle Abschnitte der Montage. | – | unveränderliche Map nach Name | – |

## `AnimMontage.Playback`

```text
final class AnimMontage.Playback
```

Laufzeitzustand einer abgespielten Montage-Instanz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnimMontage.Section currentSection()` | Liefert den aktuell aktiven Abschnitt. | – | Abschnitt oder `null`, wenn beendet | – |
| `float localTime()` | Liefert die lokale Abspielzeit innerhalb des aktuellen Abschnitts. | – | Zeit in Sekunden | – |
| `boolean isFinished()` | Prüft, ob die Montage abgeschlossen ist. | – | `true`, sobald beendet | – |
| `boolean isInBranchWindow()` | Prüft, ob die aktuelle Zeit innerhalb des Eingabe-/Combo-Fensters liegt. | – | `true` im Fenster | – |
| `boolean triggerBranch(String targetSection)` | Versucht innerhalb des Eingabefensters in den angegebenen Abschnitt zu verzweigen. | `targetSection`: Name des Zielabschnitts | `true`, falls die Eingabe im Fenster lag und vorgemerkt wurde | `IllegalArgumentException`: bei unbekanntem Zielabschnitt |
| `void jumpTo(String targetSection)` | Springt sofort in einen benannten Abschnitt. | `targetSection`: Zielabschnitt | – | `IllegalArgumentException`: bei unbekanntem Abschnitt |
| `void advance(float dt)` | Schreitet die Montage-Wiedergabe um `dt` Sekunden fort. | `dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `float blendWeight()` | Liefert das aktuelle Blend-Gewicht der Montage in `[0, 1]`. | – | Gewicht | – |
| `void sample(PoseBuffer out, int poseIndex)` | Tastet die aktuelle Montage-Pose in den übergebenen Puffer ab. | `out`: Zielpuffer<br>`poseIndex`: Pose-Index | – | – |

## `AnimMontage.Section`

```text
static final record AnimMontage.Section
```

Definition eines Montage-Abschnitts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Abschnittsname |
| `startTime` | `float` | Startzeit im Quell-Clip in Sekunden (&ge; 0) |
| `endTime` | `float` | Endzeit im Quell-Clip in Sekunden (&gt; `startTime`) |
| `defaultNext` | `String` | Standard-Folgeabschnitt oder `null`, falls die Montage hier endet |
| `windowStart` | `float` | Beginn des Eingabefensters relativ zum Abschnittsstart in Sekunden (&ge; 0) |
| `windowEnd` | `float` | Ende des Eingabefensters relativ zum Abschnittsstart in Sekunden (&ge; `windowStart`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Section(String name, float startTime, float endTime, String defaultNext, float windowStart, float windowEnd)` | Validiert Name und Zeitgrenzen des Abschnitts. | `name`: Abschnittsname<br>`startTime`: Startzeit<br>`endTime`: Endzeit<br>`defaultNext`: optionaler Folgeabschnitt<br>`windowStart`: Beginn des Fensters<br>`windowEnd`: Ende des Fensters | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float duration()` | Liefert die Dauer dieses Abschnitts in Sekunden. | – | Dauer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `float startTime()` | – | – | – | – |
| `float endTime()` | – | – | – | – |
| `String defaultNext()` | – | – | – | – |
| `float windowStart()` | – | – | – | – |
| `float windowEnd()` | – | – | – | – |

## `AnimSetSelector`

```text
final class AnimSetSelector
```

Gameplay-Tag-basierte Auswahl von Animations-Varianten ohne Duplikation des Anim-Graphen (`#4911`). Je Slot (z. B. `"walk"`, `"idle"`) können Varianten mit benötigten Gameplay-Tags (z. B. `weapon_sword`, `injured`, `mood_sad`) und Priorität registriert werden. Beim Wechsel eines Tags überblendet der Selektor weich von der vorherigen auf die neue Variante.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimSetSelector()` | Erzeugt einen Selektor mit Standard-Überblenddauer von `0.15 s`. | – | – |
| `AnimSetSelector(float defaultBlendDuration)` | Erzeugt einen Selektor mit konfigurierbarer Überblenddauer. | `defaultBlendDuration`: Dauer des Clip-Übergangs in Sekunden (&ge; 0) | `IllegalArgumentException`: bei negativer Dauer |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AnimSetSelector register(String slot, String variantId, PoseSource source, Set<String> requiredTags, int priority)` | Registriert eine Variante für einen Slot. | `slot`: Slot-Name (z. B. `"walk"`)<br>`variantId`: eindeutige ID der Variante<br>`source`: Animationsquelle<br>`requiredTags`: benötigte Tags (leer = Fallback-Default)<br>`priority`: Priorität | `this` | – |
| `AnimSetSelector.Variant resolve(String slot, Set<String> activeTags)` | Wählt die beste passende Variante anhand der aktiven Tags ohne Zustandsänderung. | `slot`: Slot-Name<br>`activeTags`: aktive Gameplay-Tags | ausgewählte Variante | `IllegalArgumentException`: wenn der Slot unbekannt ist oder keine Variante passt |
| `AnimSetSelector.Variant select(String slot, Set<String> activeTags)` | Aktualisiert die aktive Variante eines Slots und startet bei Wechsel einen weichen Übergang. | `slot`: Slot-Name<br>`activeTags`: aktive Gameplay-Tags | nun aktive Variante | – |
| `void update(float dt)` | Schreibt die Überblend-Timer aller Slots um `dt` fort. | `dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `float blendProgress(String slot)` | Liefert den aktuellen Blend-Fortschritt `[0, 1]` eines Slots (`1` = Übergang abgeschlossen). | `slot`: Slot-Name | Blend-Fortschritt | – |
| `boolean isBlending(String slot)` | Prüft, ob ein Slot sich gerade im Übergang befindet. | `slot`: Slot-Name | `true` während des Überblendens | – |
| `AnimSetSelector.Variant activeVariant(String slot)` | Liefert die aktuell aktive Variante eines Slots oder `null`, wenn noch keine gewählt wurde. | `slot`: Slot-Name | aktive Variante oder `null` | – |
| `void sample(String slot, float time, PoseBuffer out, int poseIndex, PoseBuffer scratch)` | Tastet die aktive Variante eines Slots ab und blendet bei laufendem Wechsel nahtlos mit der vorherigen. | `slot`: Slot-Name<br>`time`: Clip-Zeit in Sekunden<br>`out`: Ziel-Pose-Puffer<br>`poseIndex`: Ziel-Pose-Index<br>`scratch`: Hilfs-Pose-Puffer für den vorherigen Clip (gleiche Bone-Anzahl) | – | – |

## `AnimSetSelector.Variant`

```text
static final record AnimSetSelector.Variant
```

Einzelne Clip-Variante für einen Animations-Slot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `variantId` | `String` | eindeutige Varianten-ID innerhalb des Slots |
| `source` | `PoseSource` | zugehörige `PoseSource` |
| `requiredTags` | `Set<String>` | Tags, die alle gesetzt sein müssen |
| `priority` | `int` | Priorität (höher gewinnt; bei Gleichstand gewinnt die spezifischere Regel) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Variant(String variantId, PoseSource source, Set<String> requiredTags, int priority)` | Validiert Felder und kopiert Tags unveränderlich. | `variantId`: Varianten-ID<br>`source`: Animationsquelle<br>`requiredTags`: benötigte Tags<br>`priority`: Priorität | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean matches(Set<String> activeTags)` | Prüft, ob alle benötigten Tags im aktiven Tag-Satz enthalten sind. | `activeTags`: aktive Gameplay-Tags | `true` bei Treffer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String variantId()` | – | – | – | – |
| `PoseSource source()` | – | – | – | – |
| `Set<String> requiredTags()` | – | – | – | – |
| `int priority()` | – | – | – | – |

## `AnimStateMachine2D`

```text
final class AnimStateMachine2D
```

Zustandsautomat mit 2D-Blend-Tree für Sprite-Animationen (`#1482`). Übergänge werden durch Trigger oder das Clip-Ende ausgelöst und überblendet. `onFrame`-Callbacks feuern für jedes betretene Bild genau einmal je Durchlauf, auch wenn ein großer Zeitschritt mehrere Bilder überspringt. Gerechnet wird in ganzen Nanosekunden. Ein ausblendender Zustand feuert keine Callbacks mehr.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimStateMachine2D()` | Erzeugt einen leeren Automaten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addState(String name, AnimStateMachine2D.Clip clip)` | Legt einen Zustand mit einem Clip an; der erste Zustand ist der Startzustand. | `name`: Zustand<br>`clip`: Clip | – | – |
| `void addBlendState(String name, String paramX, String paramY, List<AnimStateMachine2D.BlendPoint> points)` | Legt einen Blend-Tree-Zustand an. Der erste Stützpunkt bestimmt Takt und Callbacks, die übrigen laufen phasengleich mit. | `name`: Zustand<br>`paramX`: Parametername der ersten Achse<br>`paramY`: Parametername der zweiten Achse<br>`points`: Stützpunkte, mindestens einer | – | – |
| `void addTransition(String from, String to, String trigger, double crossfadeSec)` | Übergang per Trigger. | `from`: Ausgangszustand<br>`to`: Zielzustand<br>`trigger`: Ereignisname<br>`crossfadeSec`: Überblendzeit in Sekunden | – | – |
| `void addFinishTransition(String from, String to, double crossfadeSec)` | Übergang beim Ende eines nicht wiederholenden Clips. | `from`: Ausgangszustand<br>`to`: Zielzustand<br>`crossfadeSec`: Überblendzeit in Sekunden | – | – |
| `void onFrame(String state, int frame, Runnable callback)` | Registriert einen Bild-Callback. | `state`: Zustand<br>`frame`: Bildindex<br>`callback`: Aktion | – | – |
| `void setParameter(String name, double value)` | Setzt einen Blend-Parameter. | `name`: Parameter<br>`value`: Wert | – | – |
| `void trigger(String name)` | Merkt einen Trigger für das nächste `update(double)` vor. | `name`: Ereignisname | – | – |
| `String state()` | Aktueller Zustand. | – | Name | – |
| `void update(double dtSeconds)` | Schreibt die Zeit fort und feuert fällige Callbacks. | `dtSeconds`: Zeitschritt, nicht negativ | – | – |
| `List<AnimStateMachine2D.Layer> layers()` | Schichten der aktuellen Pose (ausblendender Zustand zuerst); die Gewichte ergeben zusammen 1. | – | Schichten | – |

## `AnimStateMachine2D.BlendPoint`

```text
static final record AnimStateMachine2D.BlendPoint
```

Stützpunkt eines Blend-Trees.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `clip` | `AnimStateMachine2D.Clip` | Clip |
| `x` | `double` | erste Parameterkoordinate |
| `y` | `double` | zweite Parameterkoordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlendPoint(AnimStateMachine2D.Clip clip, double x, double y)` | – | `clip`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AnimStateMachine2D.Clip clip()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `AnimStateMachine2D.Clip`

```text
static final record AnimStateMachine2D.Clip
```

Animationsclip.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `frameCount` | `int` | Anzahl Bilder |
| `frameSeconds` | `double` | Dauer je Bild |
| `loop` | `boolean` | Wiederholung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clip(String name, int frameCount, double frameSeconds, boolean loop)` | Prüft die Werte. | `name`<br>`frameCount`<br>`frameSeconds`<br>`loop` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int frameCount()` | – | – | – | – |
| `double frameSeconds()` | – | – | – | – |
| `boolean loop()` | – | – | – | – |

## `AnimStateMachine2D.Layer`

```text
static final record AnimStateMachine2D.Layer
```

Zu zeichnende Schicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `state` | `String` | Zustand |
| `clip` | `String` | Clipname |
| `frame` | `int` | Bildindex |
| `weight` | `double` | Mischgewicht |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layer(String state, String clip, int frame, double weight)` | – | `state`<br>`clip`<br>`frame`<br>`weight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String state()` | – | – | – | – |
| `String clip()` | – | – | – | – |
| `int frame()` | – | – | – | – |
| `double weight()` | – | – | – | – |

## `AnimUpdateLod`

```text
final class AnimUpdateLod
```

Animations-LOD für Menschenmengen (`#4851`): Je nach Kameraabstand wird ein Charakter nur alle `updateInterval` Frames ausgewertet, ferne Stufen lassen zudem Blattknochen weg. In den Zwischenframes wird die Skinning-Palette linear vom letzten ausgegebenen Stand zur vorausberechneten nächsten Schlüsselpose interpoliert; die Schlüsselpose wird so exakt im richtigen Frame erreicht. Die Auswertungen sind über die Charaktere versetzt, damit die Last je Frame gleichmäßig bleibt. Stufen mit Intervall 1 (Nahbereich) sind identisch zur vollen Auswertung. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimUpdateLod(SkeletonAsset skeleton, int capacity, List<AnimUpdateLod.Tier> tiers)` | Legt das System an. | `skeleton`: gemeinsames Skelett aller Charaktere<br>`capacity`: maximale Charakteranzahl<br>`tiers`: Stufen mit aufsteigendem `maxDistance`; die letzte gilt auch für alles Fernere | `IllegalArgumentException`: bei leeren oder unsortierten Stufen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int add(PoseSource source, float startTime)` | Fügt einen Charakter hinzu; seine Animation läuft in Schleife. | `source`: Animation (gleiche Knochenanzahl wie das Skelett)<br>`startTime`: Startzeit in Sekunden | Charakter-Index | – |
| `void setPosition(int id, float x, float y, float z)` | Setzt die Weltposition eines Charakters. | `id`: Charakter-Index<br>`x`: X<br>`y`: Y<br>`z`: Z | – | – |
| `void update(float dt, float cameraX, float cameraY, float cameraZ)` | Rechnet einen Frame für alle Charaktere. | `dt`: Frame-Dauer in Sekunden<br>`cameraX`: Kamera X<br>`cameraY`: Kamera Y<br>`cameraZ`: Kamera Z | – | – |
| `SkeletonAsset skeleton()` | Liefert das Skelett. | – | Skelett | – |
| `float[] palettes()` | Liefert die Skinning-Paletten aller Charaktere (16 Floats je Knochen, spaltenweise). Das Array wird nicht kopiert und darf nur gelesen werden. | – | Paletten | – |
| `int paletteOffset(int id)` | Liefert den Beginn der Palette eines Charakters in `palettes()`. | `id`: Charakter-Index | Offset in Floats | – |
| `int tierOf(int id)` | Liefert die Stufe eines Charakters aus dem letzten Frame. | `id`: Charakter-Index | Stufenindex oder -1 vor dem ersten Frame | – |
| `int lastEvaluations()` | Liefert die Anzahl voller Posen-Auswertungen im letzten Frame. | – | Auswertungen | – |

## `AnimUpdateLod.Tier`

```text
static final record AnimUpdateLod.Tier
```

Eine LOD-Stufe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxDistance` | `float` | größter Kameraabstand, für den die Stufe gilt |
| `updateInterval` | `int` | Auswertung nur alle so viele Frames (mindestens 1) |
| `droppedLeafLevels` | `int` | Anzahl wegfallender Knochenebenen von den Blättern aus (0 = alle Knochen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tier(float maxDistance, int updateInterval, int droppedLeafLevels)` | Prüft die Werte. | `maxDistance`<br>`updateInterval`<br>`droppedLeafLevels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float maxDistance()` | – | – | – | – |
| `int updateInterval()` | – | – | – | – |
| `int droppedLeafLevels()` | – | – | – | – |

## `AnisotropicSpecular`

```text
final class AnisotropicSpecular
```

Anisotroper GGX-Specular-Term für gebürstetes Metall, Haare und Seide (`#1679`). Konvention: `anisotropy > 0` streckt das Glanzlicht senkrecht zur Tangente T (Bürststriche laufen entlang T), `anisotropy < 0` entlang T. Mit `a = roughness²` gilt `αt = a·(1 - anisotropy)` und `αb = a·(1 + anisotropy)`; bei `0` ist der Term identisch mit dem isotropen GGX aus `PbrLighting`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_ALPHA` | `double` | `0.002` | Untere Grenze für `αt` und `αb`. |
| `GLSL` | `String` | `"float anisoD(float th, float bh, float nh, float roughness, float anisotropy) { float a = roughness * roughness; float at = max(a * (1.0 - anisotropy), 0.002); float ab = max(a * (1.0 + anisotropy), 0.002); float d = th * th / (at * at) + bh * bh / (ab * ab) + nh * nh; return 1.0 / (3.14159265358979 * at * ab * d * d); } "` | GLSL-Baustein `float anisoD(float th, float bh, float nh, float roughness, float anisotropy)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double distribution(double th, double bh, double nh, double roughness, double anisotropy)` | Normalverteilung. | `th`: `dot(T, H)`<br>`bh`: `dot(B, H)`<br>`nh`: `dot(N, H)`<br>`roughness`: Rauheit `0..1`<br>`anisotropy`: Anisotropie `-1..1` | D-Wert | `IllegalArgumentException`: bei Anisotropie außerhalb `-1..1` |

## `AreaLight2D`

```text
final class AreaLight2D
```

Analytische 2D-Flächenlichter (`#1452`): Segment (Leuchtstoffröhre), Kapsel und Rechteck (Fenster, Portal). Die beleuchtete Ebene liegt in `z = 0`, der Betrachter blickt senkrecht darauf, das Licht schwebt in der Höhe `height`. Der Diffusanteil ist das geschlossene Integral über die Lichtform (keine Punktlichtkette), der Specular-Anteil nutzt den repräsentativen Punkt (nächster Punkt der Form zum Reflexionsstrahl). Ein Linienlicht erzeugt dadurch einen durchgehenden Streifen ohne Perlen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform int uType; uniform vec4 uShape; uniform float uHeight; uniform float uRadius; uniform float uShininess; out vec4 fragColor; float segmentDiffuse(vec2 p) { vec2 ab = uShape.zw - uShape.xy; float len = length(ab); vec2 t = ab / len; vec2 d = uShape.xy - p; float along = dot(d, t); float a2 = dot(d, d) - along * along + uHeight * uHeight; float s0 = along; float s1 = along + len; float i = (s1 / sqrt(a2 + s1 * s1) - s0 / sqrt(a2 + s0 * s0)) / a2; return 0.5 * uHeight * uHeight * i; } float rectDiffuse(vec2 p) { vec3 v[4]; v[0] = normalize(vec3(uShape.xy - p, uHeight)); v[1] = normalize(vec3(vec2(uShape.z, uShape.y) - p, uHeight)); v[2] = normalize(vec3(uShape.zw - p, uHeight)); v[3] = normalize(vec3(vec2(uShape.x, uShape.w) - p, uHeight)); float sum = 0.0; for (int i = 0; i < 4; i++) { vec3 a = v[i]; vec3 b = v[(i + 1) % 4]; vec3 c = cross(a, b); float l = length(c); if (l > 1e-7) { sum += atan(l, dot(a, b)) * c.z / l; } } return abs(sum) / 6.28318530718; } void main() { vec2 p = gl_FragCoord.xy; vec2 q; if (uType == 0) { vec2 ab = uShape.zw - uShape.xy; float k = clamp(dot(p - uShape.xy, ab) / dot(ab, ab), 0.0, 1.0); q = uShape.xy + ab * k; float dist = length(q - p); q = dist <= uRadius ? p : q + (p - q) * (uRadius / dist); } else { q = clamp(p, uShape.xy, uShape.zw); } vec3 l = normalize(vec3(q - p, uHeight)); float spec = pow(max(normalize(l + vec3(0.0, 0.0, 1.0)).z, 0.0), uShininess); fragColor = vec4(uType == 0 ? segmentDiffuse(p) : rectDiffuse(p), spec, 0.0, 1.0); } "` | GLSL-Pendant zu `diffuse(Segment, double, double, double[])`, `diffuse(Rect, double, double, double[])` und den Specular-Funktionen: Ausgabe R = Diffus, G = Specular (Normale `+z`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double diffuse(AreaLight2D.Segment light, double px, double py, double[] normal)` | Diffuse Bestrahlung durch ein Segment (unendlich lange Linie direkt darüber bei Normale `+z` = 1). | `light`: Linienlicht<br>`px`: Punkt x<br>`py`: Punkt y<br>`normal`: Einheitsnormale `{x, y, z}` | Bestrahlung `>= 0` | – |
| `static double diffuse(AreaLight2D.Rect light, double px, double py, double[] normal)` | Diffuse Bestrahlung durch ein Rechteck (Lambert-Polygonformel, `1` = den Halbraum füllend). | `light`: Rechtecklicht<br>`px`: Punkt x<br>`py`: Punkt y<br>`normal`: Einheitsnormale | Formfaktor in `[0, 1]` | – |
| `static double specular(AreaLight2D.Segment light, double px, double py, double[] normal, double shininess)` | Specular-Anteil eines Segment- oder Kapsellichts. | `light`: Linienlicht<br>`px`: Punkt x<br>`py`: Punkt y<br>`normal`: Einheitsnormale<br>`shininess`: Blinn-Phong-Exponent | Specular in `[0, 1]` | – |
| `static double specular(AreaLight2D.Rect light, double px, double py, double[] normal, double shininess)` | Specular-Anteil eines Rechtecklichts. | `light`: Rechtecklicht<br>`px`: Punkt x<br>`py`: Punkt y<br>`normal`: Einheitsnormale<br>`shininess`: Blinn-Phong-Exponent | Specular in `[0, 1]` | – |

## `AreaLight2D.Rect`

```text
static final record AreaLight2D.Rect
```

Achsenparalleles Rechtecklicht parallel zur Ebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `double` | linke Kante |
| `minY` | `double` | untere Kante |
| `maxX` | `double` | rechte Kante |
| `maxY` | `double` | obere Kante |
| `height` | `double` | Höhe über der Ebene (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rect(double minX, double minY, double maxX, double maxY, double height)` | – | `minX`<br>`minY`<br>`maxX`<br>`maxY`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `double height()` | – | – | – | – |

## `AreaLight2D.Segment`

```text
static final record AreaLight2D.Segment
```

Linien- oder Kapsellicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x1` | `double` | Anfang x |
| `y1` | `double` | Anfang y |
| `x2` | `double` | Ende x |
| `y2` | `double` | Ende y |
| `height` | `double` | Höhe über der Ebene (`> 0`) |
| `radius` | `double` | Kapselradius (`0` = reines Segment) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(double x1, double y1, double x2, double y2, double height, double radius)` | – | `x1`<br>`y1`<br>`x2`<br>`y2`<br>`height`<br>`radius` | – |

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
| `double height()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `ArkitFaceMapper`

```text
final class ArkitFaceMapper
```

Abbildung der 52 Apple-ARKit-Gesichtsblendshapes auf ein Engine-Gesichts-Rig (`#4868`). Stellt die kanonische Liste aller 52 ARKit-Kanäle bereit, bietet ein vollständiges Standard-Mapping (1:1-Identitätsnamen, überschreibbar) und liest einfache Live-Link-CSV-Aufnahmen zum direkten Abspielen ein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ARKIT_52_CHANNELS` | `List<String>` | – | Kanonische Namen aller 52 Apple-ARKit-Gesichtskanäle. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArkitFaceMapper()` | Erzeugt einen Mapper mit vollständiger 1:1-Standardzuordnung aller 52 ARKit-Kanäle. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setMapping(String arkitChannel, String targetBlendshape)` | Überschreibt den Ziel-Blendshape-Namen eines ARKit-Kanals. | `arkitChannel`: Name eines der 52 ARKit-Kanäle<br>`targetBlendshape`: Zielname im Engine-Rig | – | `IllegalArgumentException`: bei unbekanntem ARKit-Kanal |
| `Map<String, String> mappings()` | Liefert die aktuelle unveränderliche Zuordnungstabelle. | – | Map von ARKit-Kanal auf Ziel-Blendshape | – |
| `List<String> unmappedChannels()` | Liefert alle ARKit-Kanäle, die noch keinem gültigen Ziel zugeordnet sind. | – | Liste fehlender Kanäle (leer bei vollständigem Mapping) | – |
| `Map<String, Float> mapFrame(float[] arkitValues)` | Überträgt ein Kanal-Werte-Array (52 Einträge) auf Ziel-Blendshape-Namen (geklemmt auf `[0, 1]`). | `arkitValues`: Werte in Reihenfolge `ARKIT_52_CHANNELS` | Map aus Ziel-Blendshape-Namen und Gewicht | – |
| `static List<ArkitFaceMapper.LiveLinkFrame> parseLiveLinkCsv(String csv)` | Parst eine Live-Link-CSV-Aufnahme mit Kopfzeile (`Time,eyeBlinkLeft,...`) und Datenzeilen. | `csv`: CSV-Inhalt | geladene Frames in Dateireihenfolge | `IllegalArgumentException`: bei fehlenden ARKit-Spalten oder ungültigen Zahlen |

## `ArkitFaceMapper.LiveLinkFrame`

```text
static final record ArkitFaceMapper.LiveLinkFrame
```

Ein einzelner Live-Link-Aufnahme-Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeSeconds` | `float` | Zeitstempel in Sekunden |
| `values` | `float[]` | Werte aller Kanäle (Länge `52`, in Reihenfolge `ARKIT_52_CHANNELS`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveLinkFrame(float timeSeconds, float[] values)` | Kopiert das Werte-Array defensiv. | `timeSeconds`: Zeitstempel<br>`values`: 52 Kanalwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float timeSeconds()` | – | – | – | – |
| `float[] values()` | – | – | – | – |

## `AsciiArtPostPass`

```text
final class AsciiArtPostPass
```

ASCII- und Braille-Terminal-Stil-Pass (#1567), CPU-Referenz. Der Framebuffer wird in Zellen zerlegt. Je Zelle wird am Mittelpunkt der Sobel-Gradient der Luminanz berechnet. Starke Kanten erhalten ein Richtungszeichen (Strich, Schrägstrich, Balken). Flache Zellen werden über eine Dichte-Skala nach mittlerer Helligkeit gewählt. Die Zeichen werden hier als Matrix geliefert; der Glyphen-Atlas und die GPU-Ausgabe liegen beim Aufrufer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RAMP` | `String` | `" .:-=+*#%@"` | Dichte-Skala von dunkel nach hell. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AsciiArtPostPass(int cellWidth, int cellHeight, double edgeThreshold)` | Erzeugt den Pass. | `cellWidth`: Zellenbreite in Pixeln (mindestens 1)<br>`cellHeight`: Zellenhöhe in Pixeln (mindestens 1)<br>`edgeThreshold`: Mindestbetrag des Sobel-Gradienten, ab dem eine Kante gilt (Luminanz 0 bis 1) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `char[][] render(int[] argb, int width, int height)` | Wandelt ein Bild in eine Zeichenmatrix um. | `argb`: Pixel als ARGB, zeilenweise, Länge `width * height`<br>`width`: Bildbreite<br>`height`: Bildhöhe | Zeichen zeilenweise, Dimension `[ceil(height/cellHeight)][ceil(width/cellWidth)]` | `IllegalArgumentException`: bei falscher Pixelanzahl |

## `AsepriteAssetLoader`

```text
final class AsepriteAssetLoader
```

Importer für Aseprite-Dateien (`.ase`/`.aseprite`) und den JSON-Sheet-Export (`#1483`). Liefert je Bild ein komponiertes RGBA8-Bild (nicht vormultipliziert, Zeile 0 oben), Bilddauern, Tags und Slice-Anker. Unterstützt RGBA, Graustufen und Palette, rohe, verknüpfte und komprimierte Cels sowie den Blend-Modus Normal; andere Blend-Modi und Tilemaps werden mit `IllegalArgumentException` abgelehnt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AsepriteAssetLoader.Sprite load(Path file)` | Lädt eine Aseprite-Datei. | `file`: Pfad | Sprite | `IOException`: bei Lesefehlern |
| `static AsepriteAssetLoader.Sprite parse(byte[] data)` | Parst den Inhalt einer Aseprite-Datei. | `data`: Dateiinhalt | Sprite | `IllegalArgumentException`: bei defekten oder nicht unterstützten Dateien |
| `static AsepriteAssetLoader.Sprite parseJson(String json, byte[] sheetRgba, int sheetWidth)` | Lädt den JSON-Sheet-Export (Frames als Array oder Objekt). | `json`: JSON-Daten von `--data`<br>`sheetRgba`: RGBA8-Pixel des Sprite-Sheets<br>`sheetWidth`: Breite des Sheets | Sprite | `IllegalArgumentException`: bei rotierten Frames oder leerem Export |

## `AsepriteAssetLoader.Frame`

```text
static final record AsepriteAssetLoader.Frame
```

Einzelbild.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rgba` | `byte[]` | `width * height * 4` Bytes |
| `durationMs` | `int` | Anzeigedauer in Millisekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(byte[] rgba, int durationMs)` | – | `rgba`<br>`durationMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `byte[] rgba()` | – | – | – | – |
| `int durationMs()` | – | – | – | – |

## `AsepriteAssetLoader.Slice`

```text
static final record AsepriteAssetLoader.Slice
```

Slice-Schlüssel ab einem Bild.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Slice |
| `frame` | `int` | ab diesem Bild gültig |
| `x` | `int` | links |
| `y` | `int` | oben |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `pivotX` | `int` | Anker X relativ zum Slice |
| `pivotY` | `int` | Anker Y relativ zum Slice |
| `pivoted` | `boolean` | `true`, wenn ein Anker gesetzt ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Slice(String name, int frame, int x, int y, int width, int height, int pivotX, int pivotY, boolean pivoted)` | – | `name`<br>`frame`<br>`x`<br>`y`<br>`width`<br>`height`<br>`pivotX`<br>`pivotY`<br>`pivoted` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int frame()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int pivotX()` | – | – | – | – |
| `int pivotY()` | – | – | – | – |
| `boolean pivoted()` | – | – | – | – |

## `AsepriteAssetLoader.Sprite`

```text
static final record AsepriteAssetLoader.Sprite
```

Geladenes Sprite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `frames` | `List<AsepriteAssetLoader.Frame>` | Bilder |
| `tags` | `List<AsepriteAssetLoader.Tag>` | Tags |
| `slices` | `List<AsepriteAssetLoader.Slice>` | Slice-Schlüssel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sprite(int width, int height, List<AsepriteAssetLoader.Frame> frames, List<AsepriteAssetLoader.Tag> tags, List<AsepriteAssetLoader.Slice> slices)` | – | `width`<br>`height`<br>`frames`<br>`tags`<br>`slices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<AsepriteAssetLoader.Frame> frames()` | – | – | – | – |
| `List<AsepriteAssetLoader.Tag> tags()` | – | – | – | – |
| `List<AsepriteAssetLoader.Slice> slices()` | – | – | – | – |

## `AsepriteAssetLoader.Tag`

```text
static final record AsepriteAssetLoader.Tag
```

Animations-Tag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `from` | `int` | erstes Bild |
| `to` | `int` | letztes Bild (einschließlich) |
| `direction` | `String` | `forward`, `reverse`, `pingpong` oder `pingpong_reverse` |
| `repeat` | `int` | Wiederholungen, `0` = endlos |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tag(String name, int from, int to, String direction, int repeat)` | – | `name`<br>`from`<br>`to`<br>`direction`<br>`repeat` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Integer> sequence()` | Bildfolge eines Durchlaufs. | – | Bildindizes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int from()` | – | – | – | – |
| `int to()` | – | – | – | – |
| `String direction()` | – | – | – | – |
| `int repeat()` | – | – | – | – |

## `AstcEncoder`

```text
final class AstcEncoder
```

Kleiner ASTC-LDR-Encoder in reinem Java für die Presets aus `#5639` (4×4- und 6×6-Blöcke). Verwendet genau einen Blockmodus: eine Partition, CEM 12 (LDR RGBA direkt) mit 8-Bit-Endpunkten und ein 4×4-Gewichtsraster mit 2 Bit je Gewicht (Blockmodus `0x42`). Das ist spezifikationskonform, nutzt die Qualitätsreserven von ASTC aber nicht aus. `decode(int, int, byte[], int)` liest nur diesen Modus. Alle Methoden sind zustandslos und threadsicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(int width, int height, byte[] rgba, int blockSize)` | Komprimiert RGBA8 zu ASTC-Blöcken. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: `width * height * 4` Bytes<br>`blockSize`: Kantenlänge des Blocks (4 oder 6) | Blöcke zu je 16 Bytes, zeilenweise | `IllegalArgumentException`: bei unpassenden Argumenten |
| `static byte[] decode(int width, int height, byte[] blocks, int blockSize)` | Decodiert Blöcke, die `encode(int, int, byte[], int)` erzeugt hat. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`blocks`: ASTC-Daten<br>`blockSize`: Kantenlänge des Blocks (4 oder 6) | `width * height * 4` Bytes | `IllegalArgumentException`: bei zu wenigen Daten oder einem anderen Blockmodus |

## `AsyncAtlasStreamer`

```text
final class AsyncAtlasStreamer implements AutoCloseable
```

Asynchrones Streaming gekachelter Atlas-Pages über einen Ring aus Pixel Buffer Objects mit Fence-Synchronisation (`#1428`). Erzeuger-Threads liefern Kacheln per `offer(Tile, long, TimeUnit)` (begrenzte Warteschlange mit Gegendruck). Der Render-Thread ruft einmal je Frame `pump(int)` auf: Fertige Ring-Segmente werden per nicht blockierender Fence-Abfrage (`glClientWaitSync` mit Timeout 0) freigegeben, danach werden bis zu `maxTiles` Kacheln in ein freies, unsynchronisiert abgebildetes PBO kopiert, per `glTexSubImage2D` (Quelle: PBO-Offset, Treiber-DMA) in die Atlas-Textur übertragen und mit `glFenceSync` markiert. Der Render-Thread wartet nie auf die GPU; ein Segment wird erst wiederverwendet, wenn seine Fence signalisiert ist. Die Atlas-Texturen (`GL_TEXTURE_2D`, `RGBA8`) muss der Aufrufer anlegen und vor dem Streaming einmal beschreiben (der Treiber bindet den Speicher einer mit `null` angelegten Page erst beim ersten Schreiben; diese Kosten fielen sonst in einen Stream-Frame). Das Fence-Flushen übernimmt der reguläre Frame-Abschluss (`glFlush`/Swap). Der Streamer verändert nur die Bindung von `GL_PIXEL_UNPACK_BUFFER` (wird auf 0 zurückgesetzt) und `GL_TEXTURE_2D` der aktiven Textureinheit (wird wiederhergestellt). Alle Methoden außer `offer` gehören dem Render-Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BYTES_PER_PIXEL` | `int` | `4` | Bytes je Pixel (`RGBA8`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AsyncAtlasStreamer(AsyncAtlasStreamer.Backend backend, int slotCount, int slotBytes, int queueCapacity)` | Erzeugt einen Streamer. | `backend`: GL-Backend<br>`slotCount`: Anzahl Ring-Segmente (mindestens 2)<br>`slotBytes`: Segmentgröße in Bytes (muss mindestens eine Kachel fassen)<br>`queueCapacity`: Kapazität der Erzeuger-Warteschlange (mindestens 1) | `IllegalArgumentException`: bei ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean offer(AsyncAtlasStreamer.Tile tile, long timeout, TimeUnit unit)` | Reiht eine Kachel ein (threadsicher, blockiert bei voller Warteschlange bis zum Timeout). | `tile`: Kachel<br>`timeout`: Wartezeit<br>`unit`: Einheit der Wartezeit | `false`, wenn die Warteschlange voll blieb | `InterruptedException`: wenn der Thread unterbrochen wird<br>`IllegalArgumentException`: wenn die Kachel größer als ein Ring-Segment ist |
| `int pump(int maxTiles)` | Gibt abgeschlossene Segmente frei und überträgt bis zu `maxTiles` wartende Kacheln. Blockiert nie auf die GPU. Muss auf dem Render-Thread mit aktivem GL-Kontext laufen. | `maxTiles`: Obergrenze der in diesem Aufruf eingereihten Kacheln (Frame-Budget) | Anzahl der eingereihten Kacheln | – |
| `boolean isIdle()` | Liefert, ob nichts mehr wartet und keine Übertragung in Flug ist. | – | `true`, wenn Warteschlange leer und alle Fences signalisiert sind | – |
| `long uploadedTiles()` | Liefert die Zahl der eingereihten Kacheln. | – | Kachelzähler | – |
| `long uploadedBytes()` | Liefert die Zahl der eingereihten Bytes. | – | Byte-Zähler | – |
| `long completedTiles()` | Liefert die Zahl der von der GPU bestätigten Kacheln. | – | Zähler abgeschlossener Kacheln | – |
| `long deferrals()` | Liefert, wie oft `pump(int)` wegen fehlender freier Segmente Arbeit zurückstellen musste. | – | Zahl der Rückstellungen (kein Blockieren, nur Verschieben auf den nächsten Frame) | – |
| `int slotCount()` | Liefert die Zahl der Ring-Segmente. | – | Segmentanzahl | – |
| `void close()` | – | – | – | – |

## `AsyncAtlasStreamer.Backend`

```text
static interface AsyncAtlasStreamer.Backend extends AutoCloseable
```

GL-SPI des Streamers; die Implementierung `GlBackend` ruft OpenGL, Tests setzen ein Double ein.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ByteBuffer map(int slot)` | Bildet ein Ring-Segment schreibend ab. | `slot`: Segmentindex | beschreibbarer Puffer der Segmentgröße | – |
| `void unmap(int slot)` | Hebt die Abbildung des Segments auf. | `slot`: Segmentindex | – | – |
| `void upload(int slot, AsyncAtlasStreamer.Tile tile, int byteOffset)` | Überträgt eine Kachel aus dem Segment in die Textur (asynchron). | `slot`: Segmentindex<br>`tile`: Zielkachel<br>`byteOffset`: Offset der Kachel im Segment | – | – |
| `void fence(int slot)` | Setzt eine Fence hinter alle bisherigen Befehle des Segments. | `slot`: Segmentindex | – | – |
| `boolean isSignaled(int slot)` | Fragt die Fence des Segments ohne Blockieren ab. | `slot`: Segmentindex | `true`, wenn die GPU alle Übertragungen des Segments abgeschlossen hat | – |
| `void close()` | Gibt alle GL-Objekte frei. | – | – | – |

## `AsyncAtlasStreamer.GlBackend`

```text
static final class AsyncAtlasStreamer.GlBackend implements AsyncAtlasStreamer.Backend
```

OpenGL-3.2+-Backend: je Segment ein PBO (`GL_PIXEL_UNPACK_BUFFER`) und eine `GLsync`-Fence.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlBackend(int slotCount, int slotBytes)` | Legt die PBOs an (aktiver GL-Kontext erforderlich). | `slotCount`: Anzahl Segmente<br>`slotBytes`: Größe je Segment in Bytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ByteBuffer map(int slot)` | – | `slot` | – | – |
| `void unmap(int slot)` | – | `slot` | – | – |
| `void upload(int slot, AsyncAtlasStreamer.Tile tile, int byteOffset)` | – | `slot`<br>`tile`<br>`byteOffset` | – | – |
| `void fence(int slot)` | – | `slot` | – | – |
| `boolean isSignaled(int slot)` | – | `slot` | – | – |
| `void close()` | – | – | – | – |

## `AsyncAtlasStreamer.Tile`

```text
static final record AsyncAtlasStreamer.Tile
```

Eine zu übertragende Kachel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `textureId` | `int` | GL-Textur der Atlas-Page |
| `x` | `int` | linke Kante in Pixeln |
| `y` | `int` | untere Kante in Pixeln |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `rgba` | `ByteBuffer` | `width * height * 4` Bytes ab `position()`; wird beim Pumpen kopiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tile(int textureId, int x, int y, int width, int height, ByteBuffer rgba)` | Prüft die Größe des Puffers. | `textureId`<br>`x`<br>`y`<br>`width`<br>`height`<br>`rgba` | `IllegalArgumentException`: wenn der Puffer zu klein ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int textureId()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `ByteBuffer rgba()` | – | – | – | – |

## `AsyncComputeScheduler`

```text
final class AsyncComputeScheduler
```

Async-Compute-Queue-Überlappung (`#4635`): Render-Graph-Pässe lassen sich als `async` markieren und werden auf eine separate Compute-Queue geplant; Timeline-Semaphore-Joins sichern jeden konsumierenden Pass. Abhängigkeiten ergeben sich aus den gelesenen/geschriebenen Ressourcen der Pässe (Deklarationsreihenfolge = topologische Reihenfolge): RAW, WAW und WAR. Je Queue laufen die Pässe in Deklarationsreihenfolge, die Befehle werden in `Segment`e zerlegt: ein Segment beginnt vor jedem Pass mit Abhängigkeit zur anderen Queue (der Submit wartet auf deren Timeline) und endet nach jedem Pass, auf den die andere Queue wartet (der Submit signalisiert die eigene Timeline mit der Pass-Nummer innerhalb der Queue). Reine Abhängigkeiten innerhalb einer Queue brauchen keine Semaphoren. Die Queues sind über `GpuQueue` (`vkQueueSubmit2`) angebunden; mitgeliefert ist die headless `TimelineFrameScheduler.SimulatedQueue`. Ein echtes Vulkan-Gerät mit separater Compute-Familie ist hier nicht angebunden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AsyncComputeScheduler.Schedule plan(List<AsyncComputeScheduler.PassDecl> passes)` | Plant die Pässe auf Grafik- und Compute-Queue. | `passes`: Pässe in topologischer Reihenfolge | Zeitplan | – |
| `static AsyncComputeScheduler.Execution submit(AsyncComputeScheduler.Schedule schedule, Map<String, Runnable> work, TimelineFrameScheduler.GpuQueue graphics, TimelineFrameScheduler.GpuQueue compute)` | Reicht den Zeitplan bei den Queues ein; kehrt zurück, sobald alles abgeschickt ist (die Queues arbeiten asynchron). Der Aufrufer wartet auf `Execution#awaitCompletion()`. | `schedule`: Zeitplan<br>`work`: Arbeit je Pass-Name<br>`graphics`: Grafik-Queue<br>`compute`: Compute-Queue | Ausführung mit den beiden Timelines | – |

## `AsyncComputeScheduler.Execution`

```text
static final class AsyncComputeScheduler.Execution
```

Laufende Ausführung: je Queue eine Timeline mit der Nummer des zuletzt signalisierten Passes.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimelineSemaphore timelineOf(AsyncComputeScheduler.QueueKind queue)` | Timeline einer Queue. | `queue`: Queue | Semaphore (Wert = Nummer des zuletzt signalisierten Passes) | – |
| `void awaitCompletion()` | Wartet auf alle signalisierenden Segmente beider Queues. | – | – | – |

## `AsyncComputeScheduler.Join`

```text
static final record AsyncComputeScheduler.Join
```

Wartebedingung eines Segments.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `queue` | `AsyncComputeScheduler.QueueKind` | Queue, auf deren Timeline gewartet wird |
| `value` | `long` | Timeline-Wert (Nummer des Passes innerhalb der Queue, ab 1) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Join(AsyncComputeScheduler.QueueKind queue, long value)` | – | `queue`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AsyncComputeScheduler.QueueKind queue()` | – | – | – | – |
| `long value()` | – | – | – | – |

## `AsyncComputeScheduler.PassDecl`

```text
static final record AsyncComputeScheduler.PassDecl
```

Pass des Render-Graphen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `async` | `boolean` | `true`: auf die Compute-Queue legen |
| `reads` | `Set<String>` | gelesene Ressourcen |
| `writes` | `Set<String>` | geschriebene Ressourcen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PassDecl(String name, boolean async, Set<String> reads, Set<String> writes)` | Kopiert die Mengen. | `name`: Name<br>`async`: Async-Markierung<br>`reads`: gelesene Ressourcen<br>`writes`: geschriebene Ressourcen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean async()` | – | – | – | – |
| `Set<String> reads()` | – | – | – | – |
| `Set<String> writes()` | – | – | – | – |

## `AsyncComputeScheduler.QueueKind`

```text
static final enum AsyncComputeScheduler.QueueKind
```

Queue, auf der ein Pass läuft.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GRAPHICS` | Grafik-Queue. |
| `COMPUTE` | Asynchrone Compute-Queue. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AsyncComputeScheduler.QueueKind[] values()` | – | – | – | – |
| `static AsyncComputeScheduler.QueueKind valueOf(String name)` | – | `name` | – | – |

## `AsyncComputeScheduler.Schedule`

```text
static final record AsyncComputeScheduler.Schedule
```

Ergebnis der Planung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `segments` | `List<AsyncComputeScheduler.Segment>` | Segmente in globaler Submit-Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Schedule(List<AsyncComputeScheduler.Segment> segments)` | Kopiert die Segmentliste. | `segments`: Segmente | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> passes(AsyncComputeScheduler.QueueKind queue)` | Pässe einer Queue in Ausführungsreihenfolge. | `queue`: Queue | Pass-Namen | – |
| `int joinCount()` | Anzahl der Joins über Queue-Grenzen. | – | Zahl der Wartebedingungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<AsyncComputeScheduler.Segment> segments()` | – | – | – | – |

## `AsyncComputeScheduler.Segment`

```text
static final record AsyncComputeScheduler.Segment
```

Folge von Pässen einer Queue, die als ein Submit abgeschickt wird.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `queue` | `AsyncComputeScheduler.QueueKind` | Queue des Segments |
| `passes` | `List<String>` | Namen der Pässe in Reihenfolge |
| `waits` | `List<AsyncComputeScheduler.Join>` | Joins vor dem ersten Pass |
| `signal` | `long` | Timeline-Wert, den das Segment nach dem letzten Pass signalisiert (0 = kein Signal) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Segment(AsyncComputeScheduler.QueueKind queue, List<String> passes, List<AsyncComputeScheduler.Join> waits, long signal)` | Kopiert die Listen. | `queue`: Queue<br>`passes`: Pässe<br>`waits`: Joins<br>`signal`: Signalwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AsyncComputeScheduler.QueueKind queue()` | – | – | – | – |
| `List<String> passes()` | – | – | – | – |
| `List<AsyncComputeScheduler.Join> waits()` | – | – | – | – |
| `long signal()` | – | – | – | – |

## `AtlasDefragmenter`

```text
final class AtlasDefragmenter
```

Inkrementeller Defragmentierer für dynamische Sprite-Atlanten (`#1506`). Eigenes Slot-Modell mit Freigabe: freigegebene Flächen bleiben als Löcher stehen. `startDefrag()` plant eine dichte Neupackung in eine Rückseite; `step()` kopiert je Bild höchstens das Pixelbudget (große Sprites in Streifen). Erst wenn alles kopiert ist, werden Rückseite und UVs gemeinsam umgeschaltet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtlasDefragmenter(int size, int pixelBudget, AtlasDefragmenter.Copier copier)` | Erzeugt einen Defragmentierer. | `size`: Atlaskantenlänge<br>`pixelBudget`: höchstens kopierte Pixel je `step()` (mindestens `size`)<br>`copier`: Kopierziel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AtlasDefragmenter.Slot allocate(String key, int width, int height)` | Belegt Platz für ein Sprite; die Pixel lädt der Aufrufer an die gelieferte Stelle der Vorderseite. Läuft gerade eine Defragmentierung, wird das Sprite mit eingeplant. | `key`: Schlüssel<br>`width`: Breite<br>`height`: Höhe | Lage oder `null`, wenn kein Platz ist | – |
| `void free(String key)` | Gibt ein Sprite frei. | `key`: Schlüssel | – | – |
| `AtlasDefragmenter.Slot slot(String key)` | Liefert die aktuell gültige Lage. | `key`: Schlüssel | Lage oder `null` | – |
| `double fragmentation()` | Anteil toter Fläche an der belegten Regalfläche. | – | Wert in `[0, 1]` | – |
| `int freeRows()` | Noch nicht von Regalen belegte Zeilen. | – | Zeilen | – |
| `boolean isRunning()` | Ob eine Defragmentierung läuft. | – | `true` während des Kopierens | – |
| `void startDefrag()` | Plant die Neupackung (höchste Sprites zuerst). | – | – | – |
| `int step()` | Kopiert höchstens das Pixelbudget. | – | kopierte Pixel | – |

## `AtlasDefragmenter.Copier`

```text
static interface AtlasDefragmenter.Copier
```

Kopierziel; die GL-Variante ist `GlCopier`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void copy(int srcX, int srcY, int dstX, int dstY, int width, int height)` | Kopiert ein Rechteck von der Vorder- in die Rückseite. | `srcX`: Quelle x<br>`srcY`: Quelle y<br>`dstX`: Ziel x<br>`dstY`: Ziel y<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void swap()` | Tauscht Vorder- und Rückseite. | – | – | – |

## `AtlasDefragmenter.GlCopier`

```text
static final class AtlasDefragmenter.GlCopier implements AtlasDefragmenter.Copier, AutoCloseable
```

GL-Kopierziel mit zwei Texturen (`glCopyTexSubImage2D`, GL 3.3; nie innerhalb derselben Textur).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlCopier(int size)` | Legt beide Atlas-Texturen an. | `size`: Kantenlänge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int frontTexture()` | Textur, aus der gezeichnet wird und in die neue Sprites geladen werden. | – | Textur-ID | – |
| `int frontFramebuffer()` | FBO der Vorderseite. | – | FBO-ID | – |
| `void copy(int srcX, int srcY, int dstX, int dstY, int width, int height)` | – | `srcX`<br>`srcY`<br>`dstX`<br>`dstY`<br>`width`<br>`height` | – | – |
| `void swap()` | – | – | – | – |
| `void close()` | – | – | – | – |

## `AtlasDefragmenter.Slot`

```text
static final record AtlasDefragmenter.Slot
```

Lage eines Sprites.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Slot(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `AtlasGutterGenerator`

```text
final class AtlasGutterGenerator
```

Mipmap-Bleed-Guard (`#1502`): extrudiert die Randpixel jedes Sprites um `{@value #GUTTER}` px und richtet Kachelgröße und -position auf `{@value #ALIGNMENT}` px (ein Texel auf Mip-Level 3) aus, bevor es in einen `DynamicTextureAtlas` ohne zusätzliches Padding gepackt wird.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GUTTER` | `int` | `8` | Extrusionsbreite in Pixeln. |
| `ALIGNMENT` | `int` | `8` | Ausrichtung der Kacheln in Pixeln (`2^3`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AtlasGutterGenerator.Padded extrude(int width, int height, byte[] rgba)` | Extrudiert die Randpixel; der Inhalt liegt bei `(GUTTER, GUTTER)`. | `width`: Breite<br>`height`: Höhe<br>`rgba`: RGBA8-Pixel | gepolstertes Bild | `IllegalArgumentException`: bei unpassender Puffergröße |
| `static DynamicTextureAtlas createAtlas(int initialSize, int maxSize)` | Erzeugt einen passenden Atlas (Padding 0, damit die Ausrichtung erhalten bleibt). | `initialSize`: Startgröße (Vielfaches von 8)<br>`maxSize`: Höchstgröße | Atlas | – |
| `static void pack(DynamicTextureAtlas atlas, String key, int width, int height, byte[] rgba)` | Packt ein Sprite samt extrudiertem Rand. | `atlas`: Atlas aus `createAtlas`<br>`key`: Schlüssel<br>`width`: Breite<br>`height`: Höhe<br>`rgba`: RGBA8-Pixel | – | `IllegalStateException`: wenn der Atlas die Ausrichtung nicht einhält |
| `static Rect2f contentUv(DynamicTextureAtlas atlas, String key, int width, int height)` | Liefert die UVs des eigentlichen Inhalts; bei jeder Verwendung neu abfragen, da der Atlas wachsen kann. | `atlas`: Atlas<br>`key`: Schlüssel<br>`width`: Inhaltsbreite<br>`height`: Inhaltshöhe | normierte UVs | – |

## `AtlasGutterGenerator.Padded`

```text
static final record AtlasGutterGenerator.Padded
```

Gepolstertes Sprite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite inklusive Rand |
| `height` | `int` | Höhe inklusive Rand |
| `rgba` | `byte[]` | gerade RGBA8-Pixel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Padded(int width, int height, byte[] rgba)` | – | `width`<br>`height`<br>`rgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] rgba()` | – | – | – | – |

## `ATLTransform`

```text
final class ATLTransform
```

Evaluates and executes declarative ATL (Animation and Transformation Language) timelines against a target `Transform2D`. Supports construction from parsed `VJavaAst.AtlStep` lists (via `fromAst(List)`) as well as a fluent `builder()` API. Timeline steps include timed interpolations (`linear`, `ease`, `easein`, `easeout`, `easeinout`, `smoothstep`, cubic Bezier), `pause`, `repeat` (finite or infinite when `count <= 0`), `parallel`, `block`, `choice` (randomized branch selection), and instant `set` assignments. Interpolated properties on `Transform2D` include `xpos`, `ypos`, `xanchor`, `yanchor`, `xalign`, `yalign`, `zoom`, `xzoom`, `yzoom`, `rotate`, `alpha`, `blur`, `parallax_x`/`parallaxX`, `parallax_y`/`parallaxY`, `crop`, and `matrixcolor` (supporting `brightness`, `contrast`, `saturation`, `hue`, `tint`, `invert`, `opacity`, and chained `*` products).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ATLTransform fromAst(List<VJavaAst.AtlStep> steps)` | Builds an executable `ATLTransform` from a list of parsed `VJavaAst.AtlStep` nodes. | `steps`: parsed AST step list (non-null; may be empty) | new `ATLTransform` instance | – |
| `static ATLTransform fromAst(VJavaAst.TransformDef transformDef)` | Builds an executable `ATLTransform` from a `VJavaAst.TransformDef`. | `transformDef`: parsed transform definition (non-null) | new `ATLTransform` instance | – |
| `static ATLTransform.Builder builder()` | Creates a new fluent `Builder` for constructing an `ATLTransform` programmatically. | – | new `Builder` | – |
| `static ColorMatrix4f parseColorMatrix(String expr)` | Parses a `matrixcolor` expression into a premultiplied-alpha `ColorMatrix4f`. Supports `brightness(b)`, `contrast(c)`, `saturation(s)`, `hue(deg)` / `hueRotate(deg)`, `tint(r, g, b)` / `tint("#hex")`, `invert()` / `invert(t)`, `opacity(a)`, and Ren'Py equivalents (`BrightnessMatrix`, `ContrastMatrix`, `SaturationMatrix`, `HueMatrix`, `TintMatrix`, `InvertMatrix`, `OpacityMatrix`), as well as chained `*` matrix products. | `expr`: color matrix expression (non-null, non-blank) | evaluated `ColorMatrix4f` | `IllegalArgumentException`: if the expression is malformed or contains unknown operations |
| `static Rect2f parseCropRect(String expr)` | Parses a `crop` rectangle expression such as `"(10, 20, 100, 200)"`, `"10, 20, 100, 200"`, `"10 20 100 200"`, or `"null"`/`"none"`. | `expr`: crop expression string | parsed `Rect2f`, or `null` for `"null"`/`"none"` | `IllegalArgumentException`: if the expression cannot be parsed into 4 finite floats |
| `void start(Transform2D target)` | Starts or restarts evaluation of this timeline against `target`, immediately applying any leading instant `set` steps. | `target`: mutable `Transform2D` driven by this animation (non-null) | – | – |
| `void update(double dt, Transform2D target)` | Advances the animation timeline by `dt` seconds and updates `target`. If `start(Transform2D)` has not yet been called, the timeline is started automatically. | `dt`: elapsed time step in seconds (negative values are clamped to `0`)<br>`target`: mutable `Transform2D` to update (non-null) | – | – |
| `boolean isFinished()` | Returns whether all finite steps in this timeline have completed. | – | `true` if finished | – |
| `boolean isStarted()` | Returns whether `start(Transform2D)` or `update(double, Transform2D)` has begun execution. | – | `true` if started | – |
| `double getElapsedSeconds()` | Returns total accumulated playback time in seconds since the last `start(Transform2D)` or `reset()`. | – | elapsed playback time in seconds | – |
| `void reset()` | Resets all timeline state back to the beginning without mutating any `Transform2D`. | – | – | – |

## `ATLTransform.Builder`

```text
static final class ATLTransform.Builder
```

Fluent builder for creating declarative `ATLTransform` timelines in Java.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ATLTransform.Builder set()` | Begins an instant `set` property step. Subsequent property calls attach to this step. | – | `this` | – |
| `ATLTransform.Builder set(String property, String value)` | Adds a single instant property assignment step. | `property`: property name (e.g., `"alpha"`, `"matrixcolor"`)<br>`value`: string value | `this` | – |
| `ATLTransform.Builder linear(double durationSeconds)` | Begins a `linear` interpolation step over `durationSeconds`. | `durationSeconds`: duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder ease(double durationSeconds)` | Begins an `ease` interpolation step over `durationSeconds`. | `durationSeconds`: duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder easein(double durationSeconds)` | Begins an `easein` interpolation step over `durationSeconds`. | `durationSeconds`: duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder easeIn(double durationSeconds)` | Begins an `easein` interpolation step over `durationSeconds`. | `durationSeconds`: duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder easeout(double durationSeconds)` | Begins an `easeout` interpolation step over `durationSeconds`. | `durationSeconds`: duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder easeOut(double durationSeconds)` | Begins an `easeout` interpolation step over `durationSeconds`. | `durationSeconds`: duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder easeInOut(double durationSeconds)` | Begins an `easeinout` interpolation step over `durationSeconds`. | `durationSeconds`: duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder smoothstep(double durationSeconds)` | Begins a `smoothstep` interpolation step over `durationSeconds`. | `durationSeconds`: duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder interpolate(double durationSeconds, Easing.EaseType easeType)` | Begins an interpolation step with an explicit `Easing.EaseType`. | `durationSeconds`: duration in seconds (`>= 0`)<br>`easeType`: easing curve preset | `this` | – |
| `ATLTransform.Builder cubicBezier(double durationSeconds, float p1x, float p1y, float p2x, float p2y)` | Begins a custom cubic Bezier interpolation step. | `durationSeconds`: duration in seconds (`>= 0`)<br>`p1x`: first control point X in `[0, 1]`<br>`p1y`: first control point Y<br>`p2x`: second control point X in `[0, 1]`<br>`p2y`: second control point Y | `this` | – |
| `ATLTransform.Builder pause(double durationSeconds)` | Appends a timed `pause` step. | `durationSeconds`: pause duration in seconds (`>= 0`) | `this` | – |
| `ATLTransform.Builder repeat()` | Appends an infinite `repeat` directive to the current block. | – | `this` | – |
| `ATLTransform.Builder repeat(int count)` | Appends a `repeat` directive to the current block. Values `<= 0` repeat infinitely; values `>= 1` run `count` total cycles. | `count`: cycle count (`<= 0` for infinite) | `this` | – |
| `ATLTransform.Builder repeat(int count, ATLTransform body)` | Appends a scoped `block` whose child steps repeat `count` times (`<= 0` infinite). | `count`: cycle count (`<= 0` for infinite)<br>`body`: child timeline to repeat | `this` | – |
| `ATLTransform.Builder parallel(ATLTransform... branches)` | Appends a `parallel` step executing all child branches simultaneously. | `branches`: child timelines | `this` | – |
| `ATLTransform.Builder parallel(List<ATLTransform> branches)` | Appends a `parallel` step executing all child branches simultaneously. | `branches`: child timeline list | `this` | – |
| `ATLTransform.Builder block(ATLTransform... children)` | Appends a sequential `block` step wrapping child timelines in order. | `children`: child timelines | `this` | – |
| `ATLTransform.Builder block(List<ATLTransform> children)` | Appends a sequential `block` step wrapping child timelines in order. | `children`: child timeline list | `this` | – |
| `ATLTransform.Builder choice(List<ATLTransform> children)` | Appends a `choice` step that randomly picks one child timeline using a default `Random`. | `children`: candidate timelines | `this` | – |
| `ATLTransform.Builder choice(List<ATLTransform> children, RandomGenerator random)` | Appends a `choice` step that randomly picks one child timeline using `random`. | `children`: candidate timelines<br>`random`: random generator (non-null) | `this` | – |
| `ATLTransform.Builder choice(RandomGenerator random, ATLTransform... children)` | Appends a `choice` step that randomly picks one child timeline using `random`. | `random`: random generator (non-null)<br>`children`: candidate timelines | `this` | – |
| `ATLTransform.Builder step(VJavaAst.AtlStep astStep)` | Appends a parsed `VJavaAst.AtlStep` directly to this timeline. | `astStep`: AST step | `this` | – |
| `ATLTransform.Builder xpos(float xpos)` | Sets the X position property on the active ATL step. | `xpos`: X position in pixels | `this` | – |
| `ATLTransform.Builder ypos(float ypos)` | Sets the Y position property on the active ATL step. | `ypos`: Y position in pixels | `this` | – |
| `ATLTransform.Builder xanchor(float xanchor)` | Sets the horizontal anchor property on the active ATL step. | `xanchor`: horizontal anchor in `[0, 1]` | `this` | – |
| `ATLTransform.Builder yanchor(float yanchor)` | Sets the vertical anchor property on the active ATL step. | `yanchor`: vertical anchor in `[0, 1]` | `this` | – |
| `ATLTransform.Builder xalign(float xalign)` | Sets the horizontal alignment property on the active ATL step. | `xalign`: horizontal alignment in `[0, 1]` | `this` | – |
| `ATLTransform.Builder yalign(float yalign)` | Sets the vertical alignment property on the active ATL step. | `yalign`: vertical alignment in `[0, 1]` | `this` | – |
| `ATLTransform.Builder zoom(float zoom)` | Sets the uniform zoom factor on the active ATL step. | `zoom`: zoom multiplier | `this` | – |
| `ATLTransform.Builder xzoom(float xzoom)` | Sets the horizontal zoom factor on the active ATL step. | `xzoom`: horizontal zoom multiplier | `this` | – |
| `ATLTransform.Builder yzoom(float yzoom)` | Sets the vertical zoom factor on the active ATL step. | `yzoom`: vertical zoom multiplier | `this` | – |
| `ATLTransform.Builder rotate(float rotateDegrees)` | Sets the rotation angle in degrees on the active ATL step. | `rotateDegrees`: clockwise rotation in degrees | `this` | – |
| `ATLTransform.Builder alpha(float alpha)` | Sets the opacity alpha multiplier on the active ATL step. | `alpha`: opacity in `[0, 1]` | `this` | – |
| `ATLTransform.Builder blur(float blur)` | Sets the blur radius on the active ATL step. | `blur`: blur radius in pixels | `this` | – |
| `ATLTransform.Builder parallaxX(float parallaxX)` | Sets the horizontal parallax factor on the active ATL step. | `parallaxX`: horizontal parallax factor | `this` | – |
| `ATLTransform.Builder parallaxY(float parallaxY)` | Sets the vertical parallax factor on the active ATL step. | `parallaxY`: vertical parallax factor | `this` | – |
| `ATLTransform.Builder crop(Rect2f crop)` | Sets the crop rectangle on the active ATL step. | `crop`: crop rectangle (nullable) | `this` | – |
| `ATLTransform.Builder crop(float x, float y, float width, float height)` | Sets the crop rectangle from coordinates on the active ATL step. | `x`: crop X coordinate<br>`y`: crop Y coordinate<br>`width`: crop width<br>`height`: crop height | `this` | – |
| `ATLTransform.Builder colorMatrix(ColorMatrix4f colorMatrix)` | Sets the `ColorMatrix4f` on the active ATL step. | `colorMatrix`: color matrix (non-null) | `this` | – |
| `ATLTransform.Builder matrixcolor(String expr)` | Parses and sets a `matrixcolor` expression on the active ATL step. | `expr`: color matrix expression | `this` | – |
| `ATLTransform.Builder property(String key, String value)` | Parses and applies a raw ATL property key-value pair on the active ATL step. | `key`: ATL property name<br>`value`: ATL property value string | `this` | – |
| `ATLTransform build()` | Builds the immutable-timeline `ATLTransform` instance. | – | new `ATLTransform` | – |

## `AtmosphereLuts`

```text
final class AtmosphereLuts implements AutoCloseable
```

Atmosphären-LUTs nach Bruneton/Hillaire (`#1652`): Transmittance und Multi-Scattering werden einmal berechnet (sonnenstandsunabhängig parametrisiert); bei Änderung des Sonnenwinkels werden nur Sky-View und Aerial Perspective neu gerendert (Fragment-Pässe, OpenGL 4.1). Längen in Kilometern, Sonnenstärke 1. Sky-View-Koordinaten: `u = Azimut zur Sonne / π`, `v = 0,5 + 0,5·sign(e)·√(|e|/(π/2))` mit der Blickhöhe `e`. Aerial Perspective ist ein Atlas aus `{@value #SLICES}` Entfernungsscheiben nebeneinander (bis `{@value #AERIAL_KM}` km), Alpha enthält die mittlere Transmittanz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TRANSMITTANCE_WIDTH` | `int` | `256` | Breite der Transmittance-LUT. |
| `TRANSMITTANCE_HEIGHT` | `int` | `64` | Höhe der Transmittance-LUT. |
| `MULTI_SIZE` | `int` | `32` | Kantenlänge der Multi-Scattering-LUT. |
| `SKY_WIDTH` | `int` | `96` | Breite der Sky-View-LUT. |
| `SKY_HEIGHT` | `int` | `64` | Höhe der Sky-View-LUT. |
| `AERIAL_SIZE` | `int` | `32` | Kantenlänge einer Aerial-Perspective-Scheibe. |
| `SLICES` | `int` | `16` | Zahl der Entfernungsscheiben. |
| `AERIAL_KM` | `int` | `32` | Reichweite der Aerial Perspective in Kilometern. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtmosphereLuts()` | Kompiliert die Pässe und berechnet Transmittance- und Multi-Scattering-LUT; braucht einen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double sunElevationDegrees)` | Aktualisiert Sky-View und Aerial Perspective für einen Sonnenwinkel. | `sunElevationDegrees`: Sonnenhöhe über dem Horizont | – | – |
| `int transmittanceTexture()` | Transmittance-LUT. | – | Textur-ID | – |
| `int multiScatteringTexture()` | Multi-Scattering-LUT. | – | Textur-ID | – |
| `int skyViewTexture()` | Sky-View-LUT. | – | Textur-ID | – |
| `int aerialPerspectiveTexture()` | Aerial-Perspective-Atlas. | – | Textur-ID | – |
| `void close()` | – | – | – | – |

## `AudioOcclusionRaycaster`

```text
final class AudioOcclusionRaycaster
```

Berechnet die Grenzfrequenz eines Lowpass-Filters aus der Wanddicke und dem Material zwischen Hörer und Schallquelle (`#1741`). Der Strahl von der Kamera zur Quelle wird gegen achsenparallele Boxen (Wände, Türen) geprüft. Für jede getroffene Box wird die durchquerte Dicke bestimmt und daraus eine Grenzfrequenz berechnet. Maßgeblich ist die stärkste Dämpfung. Die Dämpfungskonstanten je Material sind Modellannahmen und keine Messwerte. Die Werte werden über `LowpassSink` gemeldet; die Anbindung an den Audio-Filter erfolgt nicht in diesem Paket.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OPEN_CUTOFF_HZ` | `double` | `20000.0` | Grenzfrequenz ohne Verdeckung in Hz. |
| `MIN_CUTOFF_HZ` | `double` | `200.0` | Untere Grenze der Grenzfrequenz in Hz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double cutoffHz(Vec3 listener, Vec3 source, List<AudioOcclusionRaycaster.Occluder> occluders)` | Grenzfrequenz für eine Hörer-Quelle-Verbindung. | `listener`: Position des Hörers (aktive Kamera)<br>`source`: Position der Schallquelle<br>`occluders`: Verdeckende Boxen | Grenzfrequenz in Hz zwischen `MIN_CUTOFF_HZ` und `OPEN_CUTOFF_HZ` | – |
| `static void update(Vec3 listener, Vec3 source, List<AudioOcclusionRaycaster.Occluder> occluders, AudioOcclusionRaycaster.LowpassSink sink)` | Berechnet die Grenzfrequenz und meldet sie an die Senke. | `listener`: Position des Hörers<br>`source`: Position der Schallquelle<br>`occluders`: Verdeckende Boxen<br>`sink`: Empfänger der Grenzfrequenz | – | – |
| `static double materialCutoffHz(AudioOcclusionRaycaster.Material material, double thickness)` | Grenzfrequenz für eine durchquerte Materialdicke. | `material`: Material<br>`thickness`: durchquerte Dicke in Metern, größer 0 | Grenzfrequenz in Hz | – |

## `AudioOcclusionRaycaster.LowpassSink`

```text
static interface AudioOcclusionRaycaster.LowpassSink
```

Empfänger der berechneten Grenzfrequenz, etwa ein Lowpass-Filter der Audio-Engine.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCutoffHz(double cutoffHz)` | Setzt die Grenzfrequenz. | `cutoffHz`: Grenzfrequenz in Hz | – | – |

## `AudioOcclusionRaycaster.Material`

```text
static final enum AudioOcclusionRaycaster.Material
```

Materialien mit ihrer Dämpfungskonstante in 1/m (Modellannahme).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WOOD` | Holz, mittlere Dämpfung. |
| `STONE` | Stein, starke Dämpfung. |
| `GLASS` | Glas, schwache Dämpfung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioOcclusionRaycaster.Material[] values()` | – | – | – | – |
| `static AudioOcclusionRaycaster.Material valueOf(String name)` | – | `name` | – | – |
| `double attenuationPerMetre()` | Dämpfungskonstante des Materials. | – | Dämpfung in 1/m | – |

## `AudioOcclusionRaycaster.Occluder`

```text
static final record AudioOcclusionRaycaster.Occluder
```

Achsenparallele Box mit Material, etwa eine Wand oder eine geschlossene Tür.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `min` | `Vec3` | Eckpunkt mit den kleinsten Koordinaten in Metern |
| `max` | `Vec3` | Eckpunkt mit den größten Koordinaten in Metern |
| `material` | `AudioOcclusionRaycaster.Material` | Material der Box |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Occluder(Vec3 min, Vec3 max, AudioOcclusionRaycaster.Material material)` | – | `min`<br>`max`<br>`material` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 min()` | – | – | – | – |
| `Vec3 max()` | – | – | – | – |
| `AudioOcclusionRaycaster.Material material()` | – | – | – | – |

## `AudioSpectrumTexture`

```text
final class AudioSpectrumTexture implements AutoCloseable
```

Audio-reaktive Spektrum-Textur (`#1537`): Mixer-Samples werden per `submit` in einen Ringpuffer geschrieben (beliebiger Thread), `upload()` rechnet eine Hann-gefensterte FFT und schreibt die linearen Frequenz-Bins in eine 1D-`R32F`-Textur. Bin `k` entspricht `k * sampleRate / fftSize` Hz; ein Sinus mit Amplitude 1 ergibt am Peak den Wert 1.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioSpectrumTexture(int fftSize, float sampleRate)` | Erzeugt den Analysator; die Textur entsteht erst beim ersten `upload()`. | `fftSize`: Fensterlänge, Zweierpotenz ab 16<br>`sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void submit(float[] samples, int offset, int length)` | Hängt Mono-Samples an (nur die jüngsten `fftSize` bleiben). | `samples`: Samples<br>`offset`: Start<br>`length`: Anzahl | – | – |
| `float[] analyze()` | Berechnet die Bins aus dem aktuellen Fenster. | – | Magnitudes (internes Array, `fftSize / 2` Einträge) | – |
| `int binOf(float hz)` | Bin-Index einer Frequenz. | `hz`: Frequenz | nächstgelegener Bin | – |
| `int upload()` | Analysiert und lädt in die 1D-Textur hoch (GL-Kontext erforderlich). | – | Texturname | – |
| `void close()` | – | – | – | – |
