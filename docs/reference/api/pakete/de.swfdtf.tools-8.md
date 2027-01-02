# `de.swfdtf.tools`: Studio3DInspectorService bis TemplateEcosystemServices.TemplateValidationReport

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `Studio3DInspectorService`

```text
final class Studio3DInspectorService
```

Studio-only 3D authoring and inspection service (`#0323`, `#0324`, `#0325`, `#0327`, `#0331`). Provides a live `Camera3D` parameter inspector, X/Y/Z axis gizmo prop dragging with `.vjava` snippet formatting, live `Material3D` uniform editing and JSON export, and Studio-gated 3D nav-path debug line generation.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Studio3DInspectorService()` | Creates a new Studio 3D inspector service with debug visualization enabled. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setStudioDebugEnabled(boolean enabled)` | Enables or disables Studio-only 3D debug visualizations (`#0331`). | `enabled`: `true` when running inside Studio debug view | – | – |
| `boolean isStudioDebugEnabled()` | Returns whether Studio 3D debug overlays are currently enabled. | – | `true` if Studio debug lines may be emitted | – |
| `Studio3DInspectorService.CameraSnapshot inspectCamera(Camera3D camera)` | Captures live parameters from `camera` (`#0323`). | `camera`: active 3D camera | immutable `CameraSnapshot` | – |
| `Studio3DInspectorService.CameraSnapshot applyCameraEdit(Camera3D camera, float x, float y, float z, float fovDegrees)` | Applies edited position and FOV values directly to `camera` in real time (`#0323`). | `camera`: target 3D camera<br>`x`: new world X<br>`y`: new world Y<br>`z`: new world Z<br>`fovDegrees`: new vertical FOV (clamped cleanly by `Camera3D`) | refreshed `CameraSnapshot` | – |
| `Studio3DInspectorService.PropDragResult dragNodeAlongAxis(Scene3DWorld world, String nodeId, Studio3DInspectorService.GizmoAxis axis, float delta, float snapStep)` | Moves an existing prop node in `world` along a single gizmo axis with optional grid snapping and returns an updated `spawn3d` DSL snippet (`#0324`). | `world`: active 3D scene world<br>`nodeId`: identifier of the prop node to move<br>`axis`: selected gizmo axis<br>`delta`: signed distance delta in world units<br>`snapStep`: grid snap increment in world units (`<= 0` disables snapping) | `PropDragResult` with updated coordinates and DSL snippet | – |
| `Material3D updateNodeMaterial(Scene3DWorld world, String nodeId, Material3D.ShaderStyle style, String albedoHex, Float metallic, Float roughness, Float emissiveFactor)` | Edits material shader style and uniform parameters on a 3D node at runtime (`#0325`). | `world`: active 3D scene world<br>`nodeId`: node identifier<br>`style`: optional new shader style (null preserves existing)<br>`albedoHex`: optional hex tint override (null preserves existing)<br>`metallic`: optional metallic override in `[0..1]` (null preserves existing)<br>`roughness`: optional roughness override in `[0..1]` (null preserves existing)<br>`emissiveFactor`: optional emissive multiplier (`>= 0`, null preserves existing) | updated `Material3D` instance attached to the node | – |
| `String exportMaterialsJson(Scene3DWorld world)` | Serializes all node material configurations in `world` to formatted JSON (`#0325`). | `world`: source 3D scene world | pretty-printed JSON map keyed by node ID | – |
| `List<Studio3DInspectorService.DebugLine3D> buildNavPathLines(List<Vector3f> waypoints, float halfWidth)` | Generates Studio-only debug segments for a 3D navigation path and waypoint markers (`#0331`). Returns an empty list when Studio debug visualization is disabled (e.g., standalone release builds). | `waypoints`: ordered 3D path points<br>`halfWidth`: corridor half-width indicator around waypoints | list of `DebugLine3D` segments, empty outside Studio debug mode | – |

## `Studio3DInspectorService.CameraSnapshot`

```text
static final record Studio3DInspectorService.CameraSnapshot
```

Immutable snapshot of `Camera3D` parameters for live Studio UI binding (`#0323`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | camera world X position |
| `y` | `float` | camera world Y position |
| `z` | `float` | camera world Z position |
| `yawDegrees` | `float` | camera yaw angle in degrees |
| `pitchDegrees` | `float` | camera pitch angle in degrees |
| `fovDegrees` | `float` | vertical FOV in degrees |
| `nearClip` | `float` | near plane distance |
| `farClip` | `float` | far plane distance |
| `projectionMode` | `Camera3D.ProjectionMode` | active projection mode |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraSnapshot(float x, float y, float z, float yawDegrees, float pitchDegrees, float fovDegrees, float nearClip, float farClip, Camera3D.ProjectionMode projectionMode)` | – | `x`<br>`y`<br>`z`<br>`yawDegrees`<br>`pitchDegrees`<br>`fovDegrees`<br>`nearClip`<br>`farClip`<br>`projectionMode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatSummary()` | Formats a human-readable Studio inspector summary string. | – | formatted camera inspector text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float yawDegrees()` | – | – | – | – |
| `float pitchDegrees()` | – | – | – | – |
| `float fovDegrees()` | – | – | – | – |
| `float nearClip()` | – | – | – | – |
| `float farClip()` | – | – | – | – |
| `Camera3D.ProjectionMode projectionMode()` | – | – | – | – |

## `Studio3DInspectorService.DebugLine3D`

```text
static final record Studio3DInspectorService.DebugLine3D
```

Debug line segment rendered exclusively in Studio for nav-path and collider inspection (`#0331`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ax` | `float` | start X |
| `ay` | `float` | start Y |
| `az` | `float` | start Z |
| `bx` | `float` | end X |
| `by` | `float` | end Y |
| `bz` | `float` | end Z |
| `colorHex` | `String` | hex color tag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DebugLine3D(float ax, float ay, float az, float bx, float by, float bz, String colorHex)` | – | `ax`<br>`ay`<br>`az`<br>`bx`<br>`by`<br>`bz`<br>`colorHex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float ax()` | – | – | – | – |
| `float ay()` | – | – | – | – |
| `float az()` | – | – | – | – |
| `float bx()` | – | – | – | – |
| `float by()` | – | – | – | – |
| `float bz()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |

## `Studio3DInspectorService.GizmoAxis`

```text
static final enum Studio3DInspectorService.GizmoAxis
```

Gizmo translation axis for 3D prop dragging in Studio.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `X` | World X axis. |
| `Y` | World Y axis. |
| `Z` | World Z axis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Studio3DInspectorService.GizmoAxis[] values()` | – | – | – | – |
| `static Studio3DInspectorService.GizmoAxis valueOf(String name)` | – | `name` | – | – |

## `Studio3DInspectorService.PropDragResult`

```text
static final record Studio3DInspectorService.PropDragResult
```

Result of dragging a 3D scene node along a gizmo axis (`#0324`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeId` | `String` | moved node identifier |
| `x` | `float` | updated world X position |
| `y` | `float` | updated world Y position |
| `z` | `float` | updated world Z position |
| `vjavaSnippet` | `String` | copy-ready `spawn3d` line for scripts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PropDragResult(String nodeId, float x, float y, float z, String vjavaSnippet)` | – | `nodeId`<br>`x`<br>`y`<br>`z`<br>`vjavaSnippet` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String nodeId()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `String vjavaSnippet()` | – | – | – | – |

## `StudioAuthoringToolkit`

```text
final class StudioAuthoringToolkit
```

Authoring utilities for KAGAYAKI Studio covering LayeredImage preview &amp; snippet building (`#0113`), keyframe timeline scrubbing (`#0114`), aspect-ratio Screen simulation (`#0123`), WCAG AA character contrast validation (`#0124`), form-based `project.vjava.json` editing (`#0134`), voice auto-matching (`#0137`), LipSync calibration (`#0142`), Transform presets (`#0143`), pixel screenshot diff (`#0152`), audio clipping diagnostics (`#0160`), and Character/Codex Markdown export (`#0167`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioAuthoringToolkit()` | Creates a new `StudioAuthoringToolkit`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map.Entry<List<String>, String> buildLayeredPreviewAndSnippet(VJavaAst.LayeredImageDef def, List<String> attributes, String position)` | Resolves LayeredImage asset layer paths and builds the matching `show` command (`#0113`). | `def`: parsed `VJavaAst.LayeredImageDef`<br>`attributes`: selected attribute list<br>`position`: optional position name (nullable) | resolved layer asset list plus formatted `show` snippet | – |
| `List<StudioAuthoringToolkit.TimelineCue> buildTimelineCues(VJavaAst.LabelNode label)` | Extracts keyframe cues from a script label into a linear timeline (`#0114`). | `label`: source script label node | immutable list of `TimelineCue` entries | – |
| `float[] sampleStageAt(List<StudioAuthoringToolkit.TimelineCue> cues, String targetTag, double timeSeconds, float originX, float originY)` | Deterministically samples a sprite's interpolated X/Y position along timeline `move` cues at `timeSeconds` (`#0114`). | `cues`: timeline cue list<br>`targetTag`: sprite tag<br>`timeSeconds`: scrub timestamp in seconds<br>`originX`: initial sprite X<br>`originY`: initial sprite Y | interpolated `[x, y]` array | – |
| `List<StudioAuthoringToolkit.ScreenAspectSimulation> simulateScreenAspects()` | Simulates letterbox viewport and anchor coordinates across all `ScreenAspectPreset` ratios (`#0123`). | – | list of aspect ratio simulations | – |
| `StudioAuthoringToolkit.CharacterColorCheck checkCharacterContrast(String characterId, String colorHex, String backgroundHex)` | Checks character display color against `backgroundHex` for WCAG 2.1 AA contrast compliance (`#0124`). | `characterId`: character identifier<br>`colorHex`: foreground color hex<br>`backgroundHex`: panel background hex (defaults to `ThemePalette#PANEL_SURFACE`) | `CharacterColorCheck` result | – |
| `List<StudioAuthoringToolkit.VoiceMatchProposal> matchVoiceFiles(VJavaAst.ProjectAst project)` | Matches numbered voice files under `assets/audio/voice/` sequentially against project dialogue lines (`#0137`). | `project`: scanned project AST | ordered list of `VoiceMatchProposal` entries | – |
| `StudioAuthoringToolkit.LipSyncCalibration calibrateLipSync(Path audioFile)` | Computes an RMS curve and recommends optimal `closed`, `half_open`, and `open` mouth animation thresholds from a voice WAV/OGG asset (`#0142`). | `audioFile`: path to WAV/OGG file | `LipSyncCalibration` profile | `IOException`: if decoding fails |
| `String buildTransformPresetBlock(String presetName, float xalign, float yalign, float zoom)` | Generates a valid `transform <name>:` DSL block for built-in or custom positions (`#0143`). | `presetName`: transform identifier<br>`xalign`: horizontal align fraction<br>`yalign`: vertical align fraction<br>`zoom`: sprite zoom factor | valid parser-ready `.vjava` transform block | – |
| `StudioAuthoringToolkit.ScreenshotDiffResult diffRgbaImages(int width, int height, byte[] reference, byte[] candidate, int tolerance)` | Compares two equal-sized RGBA buffers pixel-by-pixel and returns high-contrast visual diff data (`#0152`). | `width`: image width<br>`height`: image height<br>`reference`: reference RGBA bytes<br>`candidate`: candidate RGBA bytes<br>`tolerance`: per-channel delta tolerance (`>= 0`) | `ScreenshotDiffResult` | – |
| `List<StudioAuthoringToolkit.AudioPeakDiagnostic> checkAudioClipping(Path projectDir)` | Checks all WAV/OGG audio files in `projectDir` for PCM clipping (`> 0.99f` FS) and returns structured `AUDIO_CLIPPING` diagnostics (`#0160`). | `projectDir`: project root directory | immutable list of audio diagnostics across discovered audio assets | `IOException`: if scanning or decoding fails |
| `String exportCharacterAndCodexMarkdown(VJavaAst.ProjectAst project, Map<String, String> codexEntries)` | Generates a Markdown character sheet &amp; Codex glossary export from AST and Codex entries (`#0167`). | `project`: parsed project AST<br>`codexEntries`: optional map of codex entry ID to description | formatted Markdown overview | – |

## `StudioAuthoringToolkit.AudioPeakDiagnostic`

```text
static final record StudioAuthoringToolkit.AudioPeakDiagnostic
```

Audio clipping / peak diagnostic entry emitted when a WAV sample exceeds `0.99f` FS (`#0160`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetPath` | `String` | relative asset path |
| `code` | `String` | diagnostic code (`"AUDIO_CLIPPING"` or `"OK"`) |
| `peakLevel` | `float` | peak absolute normalized sample amplitude |
| `rmsLevel` | `float` | overall RMS amplitude |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioPeakDiagnostic(String assetPath, String code, float peakLevel, float rmsLevel)` | – | `assetPath`<br>`code`<br>`peakLevel`<br>`rmsLevel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetPath()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `float peakLevel()` | – | – | – | – |
| `float rmsLevel()` | – | – | – | – |

## `StudioAuthoringToolkit.CharacterColorCheck`

```text
static final record StudioAuthoringToolkit.CharacterColorCheck
```

WCAG AA character color check result (`#0124`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `characterId` | `String` | character identifier |
| `colorHex` | `String` | configured display color hex |
| `contrastRatio` | `double` | contrast against `backgroundHex` |
| `wcagAaPassed` | `boolean` | `true` if `contrastRatio >= 4.5` |
| `warningText` | `String` | human-readable warning when failing WCAG AA, else empty |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CharacterColorCheck(String characterId, String colorHex, double contrastRatio, boolean wcagAaPassed, String warningText)` | – | `characterId`<br>`colorHex`<br>`contrastRatio`<br>`wcagAaPassed`<br>`warningText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String characterId()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `double contrastRatio()` | – | – | – | – |
| `boolean wcagAaPassed()` | – | – | – | – |
| `String warningText()` | – | – | – | – |

## `StudioAuthoringToolkit.LipSyncCalibration`

```text
static final record StudioAuthoringToolkit.LipSyncCalibration
```

Lip-sync RMS curve &amp; recommended thresholds calibrated from a WAV sample (`#0142`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rmsCurve` | `List<Float>` | sampled RMS envelope windows |
| `peakRms` | `float` | maximum measured RMS |
| `recommendedClosedMax` | `float` | suggested noise floor (`closed`) threshold |
| `recommendedHalfOpen` | `float` | suggested `half_open` threshold |
| `recommendedOpen` | `float` | suggested `open` threshold |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LipSyncCalibration(List<Float> rmsCurve, float peakRms, float recommendedClosedMax, float recommendedHalfOpen, float recommendedOpen)` | – | `rmsCurve`<br>`peakRms`<br>`recommendedClosedMax`<br>`recommendedHalfOpen`<br>`recommendedOpen` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Float> rmsCurve()` | – | – | – | – |
| `float peakRms()` | – | – | – | – |
| `float recommendedClosedMax()` | – | – | – | – |
| `float recommendedHalfOpen()` | – | – | – | – |
| `float recommendedOpen()` | – | – | – | – |

## `StudioAuthoringToolkit.ProjectDescriptorFormModel`

```text
static final class StudioAuthoringToolkit.ProjectDescriptorFormModel
```

Form-backed editable model for `project.vjava.json` avoiding raw JSON typos (`#0134`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectDescriptorFormModel(ProjectDescriptor descriptor)` | Initializes a form model from an existing `ProjectDescriptor`. | `descriptor`: source descriptor | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StudioAuthoringToolkit.ProjectDescriptorFormModel setTitle(String title)` | Sets the project display title. | `title`: updated title | `this` for fluent chaining | – |
| `StudioAuthoringToolkit.ProjectDescriptorFormModel setVersion(String version)` | Sets the semantic project version string. | `version`: updated version string | `this` for fluent chaining | – |
| `StudioAuthoringToolkit.ProjectDescriptorFormModel setAuthor(String author)` | Sets the author or studio name. | `author`: updated author | `this` for fluent chaining | – |
| `StudioAuthoringToolkit.ProjectDescriptorFormModel setEntryLabel(String entryLabel)` | Sets the initial entry script label. | `entryLabel`: updated entry label | `this` for fluent chaining | – |
| `StudioAuthoringToolkit.ProjectDescriptorFormModel setResolution(int logicalWidth, int logicalHeight)` | Updates target logical canvas dimensions. | `logicalWidth`: width in pixels (`> 0`)<br>`logicalHeight`: height in pixels (`> 0`) | `this` | – |
| `StudioAuthoringToolkit.ProjectDescriptorFormModel setIconPath(String iconPath)` | Sets the relative window icon asset path. | `iconPath`: relative icon path | `this` for fluent chaining | – |
| `StudioAuthoringToolkit.ProjectDescriptorFormModel setRenderMode(String renderMode)` | Sets the target render mode (`"2D"` or `"3D"`). | `renderMode`: `"2D"` or `"3D"` | `this` for fluent chaining | – |
| `ProjectDescriptor applyAndSave(Path projectDir)` | Validates fields and persists normalized `project.vjava.json` into `projectDir`. | `projectDir`: target project root directory | normalized `ProjectDescriptor` saved to disk | `IOException`: if validation or saving fails |

## `StudioAuthoringToolkit.ScreenAspectPreset`

```text
static final enum StudioAuthoringToolkit.ScreenAspectPreset
```

Target aspect ratio presets supported by the Studio Screen preview simulator (`#0123`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RATIO_16_9` | Standard 16:9 widescreen (`1920x1080`). |
| `RATIO_16_10` | Tall 16:10 laptop/tablet viewport (`1920x1200`). |
| `RATIO_4_3` | Classic 4:3 viewport (`1600x1200`). |
| `RATIO_21_9` | Ultrawide 21:9 cinema viewport (`2560x1080`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioAuthoringToolkit.ScreenAspectPreset[] values()` | – | – | – | – |
| `static StudioAuthoringToolkit.ScreenAspectPreset valueOf(String name)` | – | `name` | – | – |
| `String label()` | Returns the human-readable aspect ratio label. | – | aspect ratio label | – |
| `int width()` | Returns the simulated viewport width in pixels. | – | simulated viewport width in pixels | – |
| `int height()` | Returns the simulated viewport height in pixels. | – | simulated viewport height in pixels | – |

## `StudioAuthoringToolkit.ScreenAspectSimulation`

```text
static final record StudioAuthoringToolkit.ScreenAspectSimulation
```

Computed letterbox viewport &amp; anchor simulation result (`#0123`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `preset` | `StudioAuthoringToolkit.ScreenAspectPreset` | tested aspect preset |
| `letterboxViewport` | `Rect2f` | letterboxed stage rectangle inside simulated screen |
| `hasLetterboxBars` | `boolean` | `true` when vertical or horizontal pillarbox/letterbox bars appear |
| `centerAnchorX` | `float` | center anchor X in screen pixels |
| `centerAnchorY` | `float` | center anchor Y in screen pixels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenAspectSimulation(StudioAuthoringToolkit.ScreenAspectPreset preset, Rect2f letterboxViewport, boolean hasLetterboxBars, float centerAnchorX, float centerAnchorY)` | – | `preset`<br>`letterboxViewport`<br>`hasLetterboxBars`<br>`centerAnchorX`<br>`centerAnchorY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StudioAuthoringToolkit.ScreenAspectPreset preset()` | – | – | – | – |
| `Rect2f letterboxViewport()` | – | – | – | – |
| `boolean hasLetterboxBars()` | – | – | – | – |
| `float centerAnchorX()` | – | – | – | – |
| `float centerAnchorY()` | – | – | – | – |

## `StudioAuthoringToolkit.ScreenshotDiffResult`

```text
static final record StudioAuthoringToolkit.ScreenshotDiffResult
```

Pixel-level screenshot comparison report with RGBA diff visualization buffer (`#0152`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | image width in pixels |
| `height` | `int` | image height in pixels |
| `differedPixels` | `int` | number of pixels exceeding channel tolerance |
| `diffPercentage` | `double` | percentage of differing pixels in `[0, 100]` |
| `diffRgba` | `byte[]` | high-contrast highlight RGBA image buffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenshotDiffResult(int width, int height, int differedPixels, double diffPercentage, byte[] diffRgba)` | – | `width`<br>`height`<br>`differedPixels`<br>`diffPercentage`<br>`diffRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int differedPixels()` | – | – | – | – |
| `double diffPercentage()` | – | – | – | – |
| `byte[] diffRgba()` | – | – | – | – |

## `StudioAuthoringToolkit.TimelineCue`

```text
static final record StudioAuthoringToolkit.TimelineCue
```

Single keyframe cue item on the Studio timeline scrubber (`#0114`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | cue category (`move`, `audio`, `say`) |
| `target` | `String` | sprite tag, channel, or speaker |
| `startSeconds` | `double` | cue start time on label timeline |
| `durationSeconds` | `double` | cue duration in seconds |
| `startX` | `Double` | optional start X for motion cues |
| `startY` | `Double` | optional start Y for motion cues |
| `endX` | `Double` | optional end X for motion cues |
| `endY` | `Double` | optional end Y for motion cues |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineCue(String kind, String target, double startSeconds, double durationSeconds, Double startX, Double startY, Double endX, Double endY)` | – | `kind`<br>`target`<br>`startSeconds`<br>`durationSeconds`<br>`startX`<br>`startY`<br>`endX`<br>`endY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `double startSeconds()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |
| `Double startX()` | – | – | – | – |
| `Double startY()` | – | – | – | – |
| `Double endX()` | – | – | – | – |
| `Double endY()` | – | – | – | – |

## `StudioAuthoringToolkit.VoiceMatchProposal`

```text
static final record StudioAuthoringToolkit.VoiceMatchProposal
```

Automatic voice-to-dialogue pairing proposal (`#0137`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | script file containing the dialogue |
| `lineNumber` | `int` | 1-based line number of dialogue |
| `speaker` | `String` | speaker ID (nullable for narrator) |
| `dialogueText` | `String` | line text |
| `matchedVoice` | `String` | matched voice file relative path, or `null` if missing |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceMatchProposal(String sourceFile, int lineNumber, String speaker, String dialogueText, String matchedVoice)` | – | `sourceFile`<br>`lineNumber`<br>`speaker`<br>`dialogueText`<br>`matchedVoice` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String dialogueText()` | – | – | – | – |
| `String matchedVoice()` | – | – | – | – |

## `StudioCliRunner`

```text
final class StudioCliRunner
```

Headless CI/CD command-line runner exposing Studio checks (lint, build, pack, test, bench, preflight, flow-graph export, standalone build, release-readiness, localization audit, and HTML production dashboard) with deterministic exit codes (`0` on clean success, `!= 0` on validation failure) and optional `--json` reports conforming to `{@value CliReportSchema#SCHEMA_RESOURCE}` (`#0170`, `#3265`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | CLI entrypoint delegating to `run(String[], PrintStream, PrintStream)` and exiting via `System#exit(int)` on non-zero return codes. | `args`: CLI command arguments | – | – |
| `static int run(String[] args)` | Executes a headless Studio command writing diagnostics to standard output streams. | `args`: command arguments (e.g., `lint <dir>`, `preflight <dir>`) | `0` on clean success, non-zero exit code on errors or invalid usage | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Executes a headless Studio command writing diagnostics to supplied streams. | `args`: command arguments<br>`out`: standard output stream<br>`err`: error output stream | `0` on clean success, non-zero on failure | – |

## `StudioCommandPalette`

```text
final class StudioCommandPalette
```

Searchable Studio command registry and execution history tracker for quick command palette workflows (e.g., running lint checks, triggering live reload, or exporting builds).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_RECENT_COMMANDS` | `int` | `20` | Default maximum number of recent executed command IDs retained in history. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioCommandPalette()` | Creates a `StudioCommandPalette` retaining up to `DEFAULT_MAX_RECENT_COMMANDS` recent command executions. | – | – |
| `StudioCommandPalette(int maxRecentCommands)` | Creates a `StudioCommandPalette` with a configurable recent history limit. | `maxRecentCommands`: maximum number of recent command IDs to retain (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(StudioCommandPalette.PaletteCommand command)` | Registers or replaces a `PaletteCommand` by its unique `PaletteCommand#id()`. | `command`: command to register (must not be `null`) | – | – |
| `boolean unregister(String id)` | Unregisters the command identified by `id`. | `id`: command identifier (must not be `null`) | `true` if a command was removed, `false` if not found or blank | – |
| `Optional<StudioCommandPalette.PaletteCommand> findById(String id)` | Looks up a registered command by its exact identifier. | `id`: command identifier (must not be `null`) | matching `PaletteCommand`, or `Optional#empty()` if absent | – |
| `List<StudioCommandPalette.PaletteCommand> search(String query)` | Searches registered commands using a case-insensitive substring match across `title`, `category`, and `id`, returning results sorted cleanly by category, title, and id. | `query`: search query string (must not be `null`; blank returns all commands) | unmodifiable sorted list of matching `PaletteCommand` instances | – |
| `boolean executeById(String id)` | Executes the command registered under `id` and records it at the front of the bounded recent-command history. | `id`: command identifier (must not be `null`) | `true` if the command existed and ran, `false` otherwise | – |
| `List<String> getRecentCommandIds()` | Returns an unmodifiable snapshot of recently executed command IDs ordered from most recent to least recent. | – | unmodifiable list of recent command IDs | – |
| `List<StudioCommandPalette.PaletteCommand> listAll()` | Returns an unmodifiable list of all currently registered commands sorted by category, title, and id. | – | unmodifiable list of all registered commands | – |

## `StudioCommandPalette.PaletteCommand`

```text
static final record StudioCommandPalette.PaletteCommand
```

Single executable command entry registered in `StudioCommandPalette`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique non-blank command identifier |
| `title` | `String` | human-readable command title |
| `category` | `String` | logical category label (defaults to `"General"` if null/blank) |
| `shortcut` | `String` | optional keyboard shortcut display label (empty if null) |
| `action` | `Runnable` | callback invoked when the command is executed |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PaletteCommand(String id, String title, String category, String shortcut, Runnable action)` | Validates command ID, title, and action, trimming display fields. | `id`<br>`title`<br>`category`<br>`shortcut`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String shortcut()` | – | – | – | – |
| `Runnable action()` | – | – | – | – |

## `StudioReportAndQaService`

```text
final class StudioReportAndQaService
```

Studio analysis, matrix editing, save inspection/fixture generation, Java-block diagnostic mapping, ending verification, release-readiness checklists, and self-contained HTML dashboard reporting (`#0105`, `#0106`, `#0139`, `#0140`, `#0146`, `#0159`, `#0161`, `#0165`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioReportAndQaService()` | Creates a new `StudioReportAndQaService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<StudioReportAndQaService.TranslationMatrixRow> buildTranslationMatrix(VJavaAst.ProjectAst project, String targetLanguage)` | Builds the translation matrix rows for `targetLanguage` flagging missing entries in red (`missing=true`) (`#0105`). | `project`: parsed project AST<br>`targetLanguage`: target language identifier (e.g., `"english"`) | immutable list of `TranslationMatrixRow` rows | – |
| `Path upsertTranslationMatrixEntry(Path projectDir, String targetLanguage, String originalText, String translatedText)` | Saves or updates a single translation entry inside `tl/<lang>/translations.vjava` (`#0105`). | `projectDir`: project root directory<br>`targetLanguage`: target language code<br>`originalText`: source dialogue line<br>`translatedText`: updated translation string | path to updated translation script file | `IOException`: if file I/O fails |
| `List<StudioReportAndQaService.ProfilerHotspot> rankHotspots(ScriptProfiler profiler, int limit)` | Ranks labels from `ScriptProfiler` descending by total execution duration (`#0106`). | `profiler`: populated script profiler<br>`limit`: max entries to return | ordered list of `ProfilerHotspot` records | – |
| `List<StudioReportAndQaService.SaveSlotInspectionEntry> inspectSaveDirectory(Path savesDir)` | Inspects all `.ksav` slots in `savesDir`, catching broken/incompatible files with clear migration messages (`#0139`). | `savesDir`: saves directory path | list of `SaveSlotInspectionEntry` records | `IOException`: if directory listing fails |
| `Path exportSaveAsTestFixture(SaveSlotData slotData, Path fixtureFile)` | Exports a `SaveSlotData` snapshot as a reproducible JSON regression test fixture (`#0140`). | `slotData`: source save slot data<br>`fixtureFile`: destination JSON fixture file path | normalized path to written fixture file | `IOException`: if serialization fails |
| `SaveSlotData loadTestFixture(Path fixtureFile)` | Loads a previously exported JSON regression test fixture back into `SaveSlotData` (`#0140`). | `fixtureFile`: JSON fixture file path | deserialized `SaveSlotData` | `IOException`: if reading or JSON parsing fails |
| `List<StudioReportAndQaService.JavaBlockDiagnostic> diagnoseJavaBlocks(VJavaAst.ProjectAst project)` | Compiles all `@->{ ... }<<` blocks and returns 1:1 mapped `.vjava` source line diagnostics (`#0146`). | `project`: scanned project AST | empty list if compilation succeeds, or mapped `JavaBlockDiagnostic` errors | – |
| `Path exportHtmlDashboard(Path projectDir, Path outputHtml)` | Generates a self-contained HTML project production dashboard with zero external CDN links (`#0159`). | `projectDir`: project root directory<br>`outputHtml`: target HTML file path | normalized path to written HTML file | `IOException`: if scanning or writing fails |
| `StudioReportAndQaService.EndingCoverageSummary testAllEndings(VJavaAst.ProjectAst ast, List<String> expectedLabels)` | Runs `AutomatedPlaythroughRunner` with all three strategies (`FIRST_CHOICE`, `LAST_CHOICE`, `ROUND_ROBIN`) and summarizes reached vs. missing endings (`#0161`). | `ast`: parsed project AST<br>`expectedLabels`: list of expected ending label names to check | `EndingCoverageSummary` | – |
| `StudioReportAndQaService.ReleaseReadinessReport evaluateReleaseReadiness(Path projectDir)` | Evaluates full Release-Readiness checklist: icon present, license file present, minimum translation coverage `> 90%`, and `0` lint errors (`#0165`). | `projectDir`: project root directory | `ReleaseReadinessReport` | `IOException`: if project inspection fails |

## `StudioReportAndQaService.EndingCoverageSummary`

```text
static final record StudioReportAndQaService.EndingCoverageSummary
```

Multi-strategy endings checklist report (`#0161`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `reachedEndings` | `Set<String>` | immutable set of reached ending labels |
| `missingEndings` | `List<String>` | immutable list of expected endings never reached |
| `reports` | `List<AutomatedPlaythroughRunner.PlaythroughReport>` | per-strategy playthrough reports |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EndingCoverageSummary(Set<String> reachedEndings, List<String> missingEndings, List<AutomatedPlaythroughRunner.PlaythroughReport> reports)` | – | `reachedEndings`<br>`missingEndings`<br>`reports` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> reachedEndings()` | – | – | – | – |
| `List<String> missingEndings()` | – | – | – | – |
| `List<AutomatedPlaythroughRunner.PlaythroughReport> reports()` | – | – | – | – |

## `StudioReportAndQaService.JavaBlockDiagnostic`

```text
static final record StudioReportAndQaService.JavaBlockDiagnostic
```

Compiler diagnostic mapped directly to a `.vjava` file and 1-based line (`#0146`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | project-relative `.vjava` path |
| `lineNumber` | `int` | 1-based line inside the `.vjava` file |
| `message` | `String` | compiler diagnostic message |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JavaBlockDiagnostic(String sourceFile, int lineNumber, String message)` | – | `sourceFile`<br>`lineNumber`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `StudioReportAndQaService.ProfilerHotspot`

```text
static final record StudioReportAndQaService.ProfilerHotspot
```

Ranked execution profiler hotspot item (`#0106`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | label identifier |
| `hitCount` | `long` | total execution count |
| `totalMillis` | `double` | cumulative time in milliseconds |
| `maxMillis` | `double` | single-step peak time in milliseconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProfilerHotspot(String label, long hitCount, double totalMillis, double maxMillis)` | – | `label`<br>`hitCount`<br>`totalMillis`<br>`maxMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `long hitCount()` | – | – | – | – |
| `double totalMillis()` | – | – | – | – |
| `double maxMillis()` | – | – | – | – |

## `StudioReportAndQaService.ReleaseReadinessReport`

```text
static final record StudioReportAndQaService.ReleaseReadinessReport
```

Release-readiness evaluation report (`#0165`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ready` | `boolean` | `true` when icon, license, `>90%` i18n, and 0 lint errors pass |
| `hasIcon` | `boolean` | whether a valid icon file exists |
| `hasLicense` | `boolean` | whether `LICENSE` / `LICENSE.txt` / `LICENSE.md` exists |
| `minTranslationPct` | `double` | minimum language coverage percentage (100.0 if no target translations) |
| `lintErrors` | `int` | error count from `VJavaLinter` |
| `summary` | `String` | formatted checklist summary |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReleaseReadinessReport(boolean ready, boolean hasIcon, boolean hasLicense, double minTranslationPct, int lintErrors, String summary)` | – | `ready`<br>`hasIcon`<br>`hasLicense`<br>`minTranslationPct`<br>`lintErrors`<br>`summary` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean ready()` | – | – | – | – |
| `boolean hasIcon()` | – | – | – | – |
| `boolean hasLicense()` | – | – | – | – |
| `double minTranslationPct()` | – | – | – | – |
| `int lintErrors()` | – | – | – | – |
| `String summary()` | – | – | – | – |

## `StudioReportAndQaService.SaveSlotInspectionEntry`

```text
static final record StudioReportAndQaService.SaveSlotInspectionEntry
```

Save-slot inspection entry including graceful migration guidance for broken slots (`#0139`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotId` | `String` | slot file base name |
| `valid` | `boolean` | `true` if deserialization succeeded |
| `currentLabel` | `String` | active script label if valid |
| `playtimeSeconds` | `double` | recorded playtime in seconds |
| `variableCount` | `int` | number of stored state variables |
| `migrationHint` | `String` | diagnostic or migration guidance if invalid or version-mismatched |
| `slotData` | `SaveSlotData` | loaded `SaveSlotData` when valid, else `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSlotInspectionEntry(String slotId, boolean valid, String currentLabel, double playtimeSeconds, int variableCount, String migrationHint, SaveSlotData slotData)` | – | `slotId`<br>`valid`<br>`currentLabel`<br>`playtimeSeconds`<br>`variableCount`<br>`migrationHint`<br>`slotData` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String slotId()` | – | – | – | – |
| `boolean valid()` | – | – | – | – |
| `String currentLabel()` | – | – | – | – |
| `double playtimeSeconds()` | – | – | – | – |
| `int variableCount()` | – | – | – | – |
| `String migrationHint()` | – | – | – | – |
| `SaveSlotData slotData()` | – | – | – | – |

## `StudioReportAndQaService.TranslationMatrixRow`

```text
static final record StudioReportAndQaService.TranslationMatrixRow
```

Single editable row in the Studio Translation Matrix (`#0105`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceText` | `String` | source dialogue line |
| `speakerId` | `String` | optional speaker ID |
| `targetLanguage` | `String` | target language code |
| `translatedText` | `String` | existing translated string, or empty if missing |
| `missing` | `boolean` | `true` when target translation is absent/blank |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationMatrixRow(String sourceText, String speakerId, String targetLanguage, String translatedText, boolean missing)` | – | `sourceText`<br>`speakerId`<br>`targetLanguage`<br>`translatedText`<br>`missing` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceText()` | – | – | – | – |
| `String speakerId()` | – | – | – | – |
| `String targetLanguage()` | – | – | – | – |
| `String translatedText()` | – | – | – | – |
| `boolean missing()` | – | – | – | – |

## `StudioTutorialOverlay`

```text
final class StudioTutorialOverlay extends UiNode
```

Interaktiver Studio-Onboarding-Coach (`#3045`): ein `UiNode`-Overlay, das kontextabhängige Schritt-für-Schritt-Markierungen direkt über Editor, Szene-Canvas und Inspector einblendet und auf echte Nutzeraktionen wartet. Das Studio meldet jede Aktion als `StudioEvent`; nur das für den aktuellen `Step` erwartete Ereignis schaltet die Lektion weiter – alles andere lässt den Zustand unverändert, sodass der Fortschritt bei gleicher Ereignisfolge deterministisch ist. Abgeschlossene Lektionen und der laufende Schritt werden atomar in einer JSON-Datei gespeichert und beim nächsten Start wieder geladen. Die Markierung ist ein Kind-Widget, das beim `layout(Rect2f)` über den Panel-Bereich gelegt und auf die Overlay-Fläche begrenzt wird; ohne aktive Lektion ist sie unsichtbar. Die Anbindung an das `StudioWindowController`-Event-System ist noch nicht verdrahtet: das Studio muss `onStudioEvent(StudioEvent)` und `bindPanel(Panel, Rect2f)` aufrufen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROGRESS_SCHEMA` | `String` | `"kagayaki.tutorial-progress/v1"` | Schema-Kennung der Fortschrittsdatei. |
| `MARKER_OUTSET` | `float` | `4.0` | Abstand der Markierung zum Panel in Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioTutorialOverlay(Path progressFile)` | Erzeugt das Overlay und lädt gespeicherten Fortschritt. | `progressFile`: Fortschrittsdatei (darf noch nicht existieren) | `IOException`: bei Lesefehlern oder ungültigem Inhalt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bindPanel(StudioTutorialOverlay.Panel panel, Rect2f bounds)` | Setzt den Bildschirmbereich eines Panels (logische Overlay-Koordinaten). | `panel`: Panel<br>`bounds`: Bereich | – | – |
| `void start(StudioTutorialOverlay.Lesson lesson)` | Startet eine Lektion neu oder setzt sie fort, falls sie bereits läuft; abgeschlossene Lektionen starten von vorn. | `lesson`: Lektion | – | `IOException`: wenn der Zustand nicht gespeichert werden kann |
| `void resume(StudioTutorialOverlay.Lesson lesson)` | Setzt eine gespeicherte laufende Lektion fort, falls `lesson` die gespeicherte ID und Schrittzahl hat. | `lesson`: Lektionsdefinition | – | `IOException`: wenn der Zustand nicht gespeichert werden kann |
| `boolean onStudioEvent(StudioTutorialOverlay.StudioEvent event)` | Verarbeitet ein Studio-Ereignis. Nur das vom aktuellen Schritt erwartete Ereignis schaltet weiter. | `event`: Ereignis | `true`, wenn der Fortschritt vorgerückt ist | `IOException`: wenn der Zustand nicht gespeichert werden kann |
| `boolean isCompleted(String lessonId)` | Gibt an, ob eine Lektion abgeschlossen wurde. | `lessonId`: Lektions-ID | `true`, wenn abgeschlossen (auch aus früheren Sitzungen) | – |
| `SortedSet<String> completedLessons()` | Liefert die abgeschlossenen Lektionen. | – | sortierte, unveränderliche Menge | – |
| `Optional<StudioTutorialOverlay.Step> currentStep()` | Liefert den aktuellen Schritt. | – | Schritt oder leer ohne laufende Lektion | – |
| `int stepIndex()` | Liefert den Index des aktuellen Schritts. | – | Index ab 0 (0 ohne laufende Lektion) | – |
| `Optional<Rect2f> markerBounds()` | Liefert den Bereich der Markierung. | – | Markierungsrechteck oder leer, wenn keine Lektion läuft oder das Panel nicht gebunden ist | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `static StudioTutorialOverlay.Lesson firstSceneLesson()` | Liefert die Standard-Lektion „Erste Szene“ (Editor → Canvas → Inspector → Start). | – | Lektion `first_scene` | – |

## `StudioTutorialOverlay.Lesson`

```text
static final record StudioTutorialOverlay.Lesson
```

Eine Lektion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Lektions-ID |
| `title` | `String` | Titel |
| `steps` | `List<StudioTutorialOverlay.Step>` | Schritte in Reihenfolge (mindestens einer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lesson(String id, String title, List<StudioTutorialOverlay.Step> steps)` | Kopiert die Schritte unveränderlich. | `id`<br>`title`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `List<StudioTutorialOverlay.Step> steps()` | – | – | – | – |

## `StudioTutorialOverlay.Panel`

```text
static final enum StudioTutorialOverlay.Panel
```

Studio-Bereiche, über denen markiert wird.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EDITOR` | Skript-Editor. |
| `SCENE_CANVAS` | Szene-Canvas. |
| `INSPECTOR` | Inspector. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioTutorialOverlay.Panel[] values()` | – | – | – | – |
| `static StudioTutorialOverlay.Panel valueOf(String name)` | – | `name` | – | – |

## `StudioTutorialOverlay.Step`

```text
static final record StudioTutorialOverlay.Step
```

Ein Lektionsschritt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Schritt-ID |
| `panel` | `StudioTutorialOverlay.Panel` | Panel, über dem markiert wird |
| `expected` | `StudioTutorialOverlay.StudioEventType` | erwartete Ereignisart |
| `expectedTarget` | `String` | erwartetes Ziel oder leer für „beliebig“ |
| `hint` | `String` | Anweisungstext für den Nutzer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(String id, StudioTutorialOverlay.Panel panel, StudioTutorialOverlay.StudioEventType expected, String expectedTarget, String hint)` | Prüft Pflichtfelder. | `id`<br>`panel`<br>`expected`<br>`expectedTarget`<br>`hint` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean accepts(StudioTutorialOverlay.StudioEvent event)` | Prüft, ob ein Ereignis diesen Schritt erfüllt. | `event`: Ereignis | `true` bei passender Art und passendem Ziel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `StudioTutorialOverlay.Panel panel()` | – | – | – | – |
| `StudioTutorialOverlay.StudioEventType expected()` | – | – | – | – |
| `String expectedTarget()` | – | – | – | – |
| `String hint()` | – | – | – | – |

## `StudioTutorialOverlay.StudioEvent`

```text
static final record StudioTutorialOverlay.StudioEvent
```

Ein Studio-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `StudioTutorialOverlay.StudioEventType` | Art |
| `target` | `String` | betroffenes Element (z. B. Dateiname oder Knoten-ID), leer wenn nicht relevant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioEvent(StudioTutorialOverlay.StudioEventType type, String target)` | Normalisiert `null` zu leer. | `type`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StudioTutorialOverlay.StudioEventType type()` | – | – | – | – |
| `String target()` | – | – | – | – |

## `StudioTutorialOverlay.StudioEventType`

```text
static final enum StudioTutorialOverlay.StudioEventType
```

Ereignisarten, die das Studio meldet.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FILE_OPENED` | Eine Datei wurde im Editor geöffnet. |
| `TEXT_EDITED` | Text im Editor wurde geändert. |
| `SCENE_NODE_SELECTED` | Ein Knoten im Szene-Canvas wurde ausgewählt. |
| `SCENE_NODE_MOVED` | Ein Knoten wurde verschoben. |
| `INSPECTOR_FIELD_EDITED` | Ein Inspector-Feld wurde geändert. |
| `PROJECT_RUN` | Das Projekt wurde im Live-Fenster gestartet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioTutorialOverlay.StudioEventType[] values()` | – | – | – | – |
| `static StudioTutorialOverlay.StudioEventType valueOf(String name)` | – | `name` | – | – |

## `StudioUiStylePanel`

```text
final class StudioUiStylePanel
```

Inspector-Abschnitt „Live UI Style“ (`#1937`): Regler und Zahlenfeld ändern Abstände, Größen und Flex-Eigenschaften eines Knotens (ID) oder ein Theme-Token (`--name`) im laufenden Spiel über die `UiStyleHotPatchBridge`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioUiStylePanel(Supplier<UiStyleHotPatchBridge> bridge)` | Erzeugt den Abschnitt. | `bridge`: Brücke des laufenden Spiels, `null` solange keines läuft | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiNode node()` | Widget des Abschnitts. | – | Wurzel | – |
| `TextInput targetInput()` | Knoten-ID- bzw. Token-Feld. | – | Eingabe | – |
| `Slider slider()` | Wertregler (Anteil am Höchstwert der Eigenschaft). | – | Regler | – |
| `void bindPipette(Supplier<StudioThemePipetteTool> tool)` | Hängt die Pipette mit Kontrastprüfung an (`#1973`): Textfarbe eingeben, „Pipette“, dann in der Vorschau auf den Hintergrund klicken. | `tool`: Werkzeug des laufenden Spiels, sonst `null` | – | – |
| `void close()` | Trennt die Verbindung. | – | – | – |

## `StudioUndockedWindowManager`

```text
final class StudioUndockedWindowManager
```

Manages optional undocked secondary/tertiary Studio windows (Flow Graph, Live Variables, Script Linter, Console) with strict OpenGL context isolation from Window B (`#0163`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioUndockedWindowManager()` | Creates a `StudioUndockedWindowManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StudioUndockedWindowManager.UndockedPanelWindow undock(StudioUndockedWindowManager.DockablePanel panel, List<WindowManager.MonitorInfo> monitors, int targetMonitorIndex, long gameWindowHandle)` | Undocks `panel` onto the target monitor index while preserving strict OpenGL context isolation from `gameWindowHandle`. | `panel`: panel to detach into a dedicated window<br>`monitors`: available OS display monitors (may be empty in headless mode)<br>`targetMonitorIndex`: preferred zero-based monitor index (clamped safely)<br>`gameWindowHandle`: Window B GLFW handle used only as shared texture owner reference | descriptor of the opened `UndockedPanelWindow` | – |
| `boolean redock(StudioUndockedWindowManager.DockablePanel panel)` | Re-docks `panel` back into the main Studio window and closes its detached descriptor. | `panel`: panel to re-dock | `true` if the panel was previously undocked | – |
| `boolean isUndocked(StudioUndockedWindowManager.DockablePanel panel)` | Checks whether `panel` is currently undocked. | `panel`: panel identifier | `true` if undocked | – |
| `List<StudioUndockedWindowManager.UndockedPanelWindow> getUndockedWindows()` | Returns an immutable list of all currently open undocked panel windows. | – | immutable list of `UndockedPanelWindow` | – |
| `void closeAll()` | Closes and clears all undocked Studio windows. | – | – | – |

## `StudioUndockedWindowManager.DockablePanel`

```text
static final enum StudioUndockedWindowManager.DockablePanel
```

Studio tool panels eligible for multi-monitor undocking.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOW_GRAPH` | Interactive Story Flow Graph panel. |
| `LIVE_VARIABLES` | Live StateStore / Persistent variable inspector panel. |
| `SCRIPT_LINTER` | Project lint diagnostics panel. |
| `CONSOLE` | Engine log and live Java evaluation console panel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioUndockedWindowManager.DockablePanel[] values()` | – | – | – | – |
| `static StudioUndockedWindowManager.DockablePanel valueOf(String name)` | – | `name` | – | – |
| `String getDefaultTitle()` | Returns the window title for this undocked panel. | – | panel window title | – |
| `int getDefaultWidth()` | Returns the default window width in screen coordinates. | – | width | – |
| `int getDefaultHeight()` | Returns the default window height in screen coordinates. | – | height | – |

## `StudioUndockedWindowManager.GlContextIsolationToken`

```text
static final record StudioUndockedWindowManager.GlContextIsolationToken
```

Explicit OpenGL 3.3 context isolation descriptor enforcing context-current switching and separate VAO/FBO namespaces between Window B (Live Game) and each undocked panel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `contextId` | `String` | unique logical OpenGL context identifier |
| `shareGroupOwnerHandle` | `long` | optional shared texture-namespace owner handle (Window B) |
| `isolatedFromGameContext` | `boolean` | always `true` to enforce context isolation |
| `requiresContextSwitchOnDraw` | `boolean` | always `true` so callers bind this window context before draw |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlContextIsolationToken(String contextId, long shareGroupOwnerHandle, boolean isolatedFromGameContext, boolean requiresContextSwitchOnDraw)` | Enforces strict context isolation invariants. | `contextId`<br>`shareGroupOwnerHandle`<br>`isolatedFromGameContext`<br>`requiresContextSwitchOnDraw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String contextId()` | – | – | – | – |
| `long shareGroupOwnerHandle()` | – | – | – | – |
| `boolean isolatedFromGameContext()` | – | – | – | – |
| `boolean requiresContextSwitchOnDraw()` | – | – | – | – |

## `StudioUndockedWindowManager.UndockedPanelWindow`

```text
static final record StudioUndockedWindowManager.UndockedPanelWindow
```

State descriptor for an active undocked Studio panel window.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `panel` | `StudioUndockedWindowManager.DockablePanel` | dockable panel type |
| `title` | `String` | native window title |
| `monitorIndex` | `int` | clamped target display monitor index |
| `x` | `int` | logical screen X offset on target monitor |
| `y` | `int` | logical screen Y offset on target monitor |
| `width` | `int` | window width in logical screen coordinates |
| `height` | `int` | window height in logical screen coordinates |
| `glContext` | `StudioUndockedWindowManager.GlContextIsolationToken` | isolated OpenGL context token |
| `open` | `boolean` | whether this undocked window is currently open |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UndockedPanelWindow(StudioUndockedWindowManager.DockablePanel panel, String title, int monitorIndex, int x, int y, int width, int height, StudioUndockedWindowManager.GlContextIsolationToken glContext, boolean open)` | – | `panel`<br>`title`<br>`monitorIndex`<br>`x`<br>`y`<br>`width`<br>`height`<br>`glContext`<br>`open` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StudioUndockedWindowManager.DockablePanel panel()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `int monitorIndex()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `StudioUndockedWindowManager.GlContextIsolationToken glContext()` | – | – | – | – |
| `boolean open()` | – | – | – | – |

## `StudioWindowController`

```text
final class StudioWindowController implements StudioBridge
```

Dual-Window Studio controller rendering Window A ("KAGAYAKI Studio") side-by-side with Window B (Live Game Preview). Provides Project Explorer, Starter Template Generator, Asset Scanner, Live Lint Checker, Variable/State Inspector, Live Console, RenderMode (2D / 3D) switcher, Live Reload, and Standalone Distribution Exporter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAIN_MENU_SCREEN_NAME` | `String` | `"studio_main_menu"` | Screen name of the Studio Main Menu / Project Hub. |
| `WORKSPACE_SCREEN_NAME` | `String` | `"studio_workspace"` | Screen name of the 3-column Studio Workspace. |
| `NEW_PROJECT_DIALOG_NAME` | `String` | `"studio_new_project_dialog"` | Modal screen name for the interactive New Project creation dialog. |
| `QUIT_DIALOG_NAME` | `String` | `"studio_quit_dialog"` | Modal screen name for the save prompt shown when quitting with unsaved changes (`#5455`). |
| `IR_EXPLORER_SCREEN_NAME` | `String` | `"studio_ir_explorer"` | Modal screen name of the KIR explorer overlay (`#5305`). |
| `COMMAND_PALETTE_SCREEN_NAME` | `String` | `"studio_command_palette"` | Modal screen name for the `Ctrl+Shift+P` interactive Command Palette. |
| `SHORTCUT_OVERLAY_SCREEN_NAME` | `String` | `"studio_shortcut_overlay"` | Modal screen name for the `F1` keyboard shortcut cheat-sheet overlay (`#0120`). |
| `LATENCY_OVERLAY_SCREEN_NAME` | `String` | `"studio_input_latency_overlay"` | Non-modal HUD overlay screen name displaying live `P50`/`P95`/`P99` input latency (`#2446`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioWindowController()` | Creates a new `StudioWindowController` instance. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init(EngineAPI api, long studioWindowHandle, long gameWindowHandle)` | – | `api`<br>`studioWindowHandle`<br>`gameWindowHandle` | – | – |
| `CompilerPluginHost getCompilerPlugins()` | Liefert den Host der Compiler-Plugins (`#5344`); ihre Passes erscheinen im KIR-Explorer. | – | Plugin-Host | – |
| `Optional<IrExplorerView> openIrExplorer()` | Öffnet den KIR-Explorer für das Skript im Editor (`#5305`); die Pipeline stammt aus `[ir] passes` der `kagayaki.toml` des Projekts, sonst aus den Standard-Passes. | – | die angezeigte Ansicht oder leer, wenn keine Datei offen ist oder sie nicht gesenkt werden kann | – |
| `void setSystemThemeProbe(SystemThemeProbe probe)` | Setzt die Quelle für Wechsel des Betriebssystem-Themas; die bisherige wird geschlossen. | `probe`: Probe oder `null` | – | – |
| `StudioUiStylePanel uiStylePanel()` | Abschnitt „Live UI Style“ im Inspektor (`#1937`). | – | Abschnitt | – |
| `RpgBalancePreview rpgBalancePreview()` | Abschnitt „RPG Loot- &amp; Gegner-Balancer“ im Studio-Inspector (`#3054`). | – | RPG-Balancer-Inspector | – |
| `DetachedWindowManager detachedPanels()` | Ausdocken von Inspektor (`"inspector"`) und Konsole (`"log"`) in eigene Fenster (`#1920`), auch durch Ziehen der Titelleiste aus dem Studio-Fenster. | – | Verwalter oder `null` ohne Fenster-Backend | – |
| `void setWindowBackend(NativeWindowBackend backend, long primaryWindow)` | Legt das Fenster-Backend fest (Tests verwenden das simulierte). | `backend`: Backend<br>`primaryWindow`: Handle des Studio-Fensters | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void attachStartupOverlay(StartupOverlay overlay)` | – | `overlay` | – | – |
| `void render(int windowWidth, int windowHeight)` | – | `windowWidth`<br>`windowHeight` | – | – |
| `void onReload()` | – | – | – | – |
| `Path generateStarterProject(Path targetDir, String title, String renderMode)` | Generates a playable starter template in `targetDir` using `ProjectTemplateGenerator.TemplateType#FULL_DEMO` and refreshes diagnostics. | `targetDir`: destination directory for the new project<br>`title`: project display title<br>`renderMode`: render backend mode (`"2D"` or `"3D"`) | normalized path to the generated project root | – |
| `Path createNewProject(Path targetDir, String title, ProjectTemplateGenerator.TemplateType templateType)` | Creates a new project from the specified `ProjectTemplateGenerator.TemplateType`, switches the active Studio project root, updates Recent Projects, runs `VJavaLinter`, and navigates into `StudioView#WORKSPACE`. | `targetDir`: destination directory for the new project<br>`title`: project title<br>`templateType`: template preset (`FULL_DEMO` or `MINIMAL`) | normalized path to the created project directory | – |
| `boolean openProject(Path projectDir)` | Switches `getActiveProjectRoot()` to `projectDir`, reloads Window B Live Preview, and updates Recent Projects buttons in the Studio Main Menu (`#0087`). | `projectDir`: target project directory containing `project.vjava.json` | `true` if the directory exists and was opened | – |
| `boolean openRecentProject(int index)` | Clicks the `index`-th clickable Recent Project button in the Studio Main Menu (`#0087`). | `index`: zero-based index in the recent project button list | `true` if a valid button existed and was clicked | – |
| `List<TextButton> getRecentProjectButtons()` | Returns the interactive Recent Project buttons rendered in the Studio Main Menu (`#0087`). | – | unmodifiable list of clickable `TextButton`s | – |
| `int getLivePreviewReloadCount()` | Returns the number of live-preview reloads triggered when switching projects (`#0087`). | – | live preview reload count | – |
| `void showMainMenu()` | Switches Studio Window A to the `StudioView#MAIN_MENU` Project Hub screen. | – | – | – |
| `void showWorkspace()` | Switches Studio Window A to the `StudioView#WORKSPACE` IDE view. | – | – | – |
| `VJavaLinter.LintReport runLint()` | Scans the active project directory and executes `VJavaLinter`. | – | latest lint report | – |
| `RenderMode switchRenderMode(RenderMode targetMode)` | Switches the owning `EngineApplication` between `RenderMode#MODE_2D` and `RenderMode#MODE_3D` (the 3D stage is drawn in both modes). | `targetMode`: desired render mode | active render mode after switching | – |
| `StandaloneBuilder.BuildResult exportStandalone(Path outputDir, Path optionalStandaloneJar)` | Exports the active project into a standalone Game-only bundle in `outputDir`. | `outputDir`: target standalone distribution directory<br>`optionalStandaloneJar`: optional prebuilt standalone JAR to bundle (nullable) | standalone build result metadata | – |
| `void selectTargetProfile(String id)` | Schaltet den Plattform-Simulator (`#5485`, `#5486`): Safe-Area und Fenstergröße des Spielfensters sowie die Warnungen im Studio ändern sich sofort. | `id`: Profil-ID der `DeviceProfileLibrary` oder `null` für keine Simulation | – | `IllegalArgumentException`: bei unbekannter ID |
| `List<String> getPlatformWarnings()` | Warnungen des aktiven Zielprofils. | – | Warnungen; leer ohne Simulation | – |
| `String getPlatformStatusText()` | Text, den der Simulator im Studio anzeigt. | – | Anzeigetext | – |
| `CompletableFuture<AdbDeployTask.Result> runOnDevice()` | „Auf Gerät ausführen“ (`#5487`): installiert und startet das Debug-APK im Hintergrund. | – | Ergebnis, sobald ADB fertig ist | – |
| `void refreshInspectors()` | Refreshes the inspector text widgets from current AST, lint, and runtime state. | – | – | – |
| `TestRunMatrixPanel createTestRunMatrix()` | Erzeugt die Test-Run-Matrix, deren Fehlschläge im eingebetteten Editor geöffnet werden (`#1309`). | – | neues Panel | – |
| `boolean confirmQuit()` | Behandelt eine Beenden-Anfrage (Cmd+Q, Fenster schließen): bei ungespeicherten Änderungen erscheint der Speichern-Dialog statt eines sofortigen Beendens (`#5455`). | – | `true`, wenn die Engine sofort beenden darf | – |
| `void dispose()` | – | – | – | – |
| `StudioWindowController.StudioView getActiveView()` | Returns the currently active top-level Studio view. | – | currently active top-level Studio view (`StudioView#MAIN_MENU` or `StudioView#WORKSPACE`) | – |
| `ProjectTemplateGenerator.TemplateType getSelectedTemplateType()` | Returns the currently selected scaffolding template preset. | – | currently selected scaffolding template preset | – |
| `void setSelectedTemplateType(ProjectTemplateGenerator.TemplateType templateType)` | Updates the selected template preset for the "Neues Projekt" action. | `templateType`: template preset (non-null) | – | – |
| `void setWorkspaceStateFile(Path workspaceStateFile)` | Overrides the JSON file path used to persist `StudioWorkspaceState` on Studio exit and reload (`#0086`). Primarily intended for isolated automated testing. | `workspaceStateFile`: custom path to `studio.json` (or `null` to restore default) | – | – |
| `Path getWorkspaceStateFile()` | Returns the configured override persistence path for `StudioWorkspaceState`, or the standard `~/.kagayaki/studio.json` location when none is set (`#0086`). | – | persistence file path | – |
| `boolean saveWorkspaceState()` | Persists recent projects, active project, and selected template preset to disk (`#0086`). | – | `true` if written to disk cleanly | – |
| `String getEngineVersionBanner()` | Returns the formatted engine and DSL version banner. | – | formatted engine and `.vjava` specification version banner | – |
| `String getActiveProjectVersion()` | Returns the active project semantic version string. | – | active project semantic version string | – |
| `Path getActiveProjectRoot()` | Returns the active Studio project root directory. | – | active Studio project root directory | – |
| `List<String> getRecentProjects()` | Returns an unmodifiable list of recently opened or created project paths. | – | unmodifiable list of recently opened or created project paths | – |
| `VJavaAst.ProjectAst getLastScannedAst()` | Returns the most recently scanned project AST. | – | latest `VJavaAst.ProjectAst`, or `null` if not yet scanned | – |
| `VJavaLinter.LintReport getLastLintReport()` | Returns the most recent project lint report. | – | latest `VJavaLinter.LintReport`, or `null` if not yet linted | – |
| `StandaloneBuilder.BuildResult getLastExportResult()` | Returns the most recent standalone export build result. | – | latest `StandaloneBuilder.BuildResult`, or `null` if not yet exported | – |
| `long getStudioWindowHandle()` | Returns the native GLFW handle of Studio Window A. | – | native Studio window handle, or `0L` when headless | – |
| `long getGameWindowHandle()` | Returns the native GLFW handle of Game Window B. | – | native Game window handle, or `0L` when headless | – |
| `boolean isGlReady()` | Returns whether an OpenGL context is ready for Studio rendering. | – | `true` if OpenGL rendering is enabled for the Studio window | – |
| `boolean isDisposed()` | Returns whether this controller has been disposed. | – | `true` if `dispose()` has been called | – |
| `ScreenManager getStudioScreenManager()` | Returns the Studio Window A screen manager. | – | Studio `ScreenManager`, or `null` before `init` | – |
| `InputManager getStudioInput()` | Returns the Studio Window A input manager used to route mouse and keyboard events. | – | the Studio `InputManager`, or `null` before `init` or after `dispose` | – |
| `List<ProjectSearchService.SearchMatch> searchProject(String query, boolean caseSensitive)` | Searches project script/text files for `query` and returns deterministic matches (`#0101`). | `query`: literal search query<br>`caseSensitive`: whether matching is case-sensitive | immutable list of `ProjectSearchService.SearchMatch` | – |
| `ProjectSearchService.ReplaceResult replaceProjectText(String query, String replacement, boolean caseSensitive, boolean dryRun)` | Executes plain-text search-and-replace across the active project (`#0101`). | `query`: search query<br>`replacement`: replacement string<br>`caseSensitive`: whether matching is case-sensitive<br>`dryRun`: when `true`, returns preview without writing files | `ProjectSearchService.ReplaceResult` | – |
| `void openSearchMatch(ProjectSearchService.SearchMatch match)` | Opens a matched search result directly in the embedded editor at its 1-based line (`#0101`). | `match`: search match entry | – | – |
| `LabelBookmarkManager getBookmarkManager()` | Returns the Studio label bookmark manager (`#0102`). | – | active `LabelBookmarkManager` | – |
| `LabelBookmarkManager.LabelBookmark addBookmark(String labelName, String category, String note)` | Saves a label bookmark and optionally jumps directly to it in editor and preview (`#0102`). | `labelName`: target script label<br>`category`: bookmark category<br>`note`: authoring note | created/updated bookmark | – |
| `void jumpToBookmark(String labelName)` | Jumps to a bookmarked label in both the embedded script editor and active preview session (`#0102`). | `labelName`: target label name | – | – |
| `ExportPreFlightChecker.PreFlightReport runPreFlightCheck()` | Runs `ExportPreFlightChecker` checklist validation on the active project (`#0103`). | – | preflight validation report | – |
| `VpakManifestInspector.VpakInspectionReport inspectVpakArchive(Path vpakFile)` | Inspects a packed `.vpak` archive via `VpakManifestInspector` (`#0104`). | `vpakFile`: archive path | inspection report | `IOException`: if reading archive fails |
| `List<StudioReportAndQaService.TranslationMatrixRow> buildTranslationMatrix(String targetLanguage)` | Builds editable Translation Matrix rows for `targetLanguage` (`#0105`). | `targetLanguage`: target language identifier | translation matrix rows | – |
| `List<StudioReportAndQaService.ProfilerHotspot> getProfilerHotspots(ScriptProfiler profiler, int limit)` | Ranks label profiling hotspots from an active `ScriptProfiler` (`#0106`). | `profiler`: script profiler<br>`limit`: max entries | sorted list of `StudioReportAndQaService.ProfilerHotspot` | – |
| `Path exportDiagnosticZipBundle(Path outputZip)` | Exports a full ZIP diagnostic bundle containing logs, lint report, AST summary, and system info (`#0107`). | `outputZip`: destination ZIP file path | path to exported ZIP archive | `IOException`: if ZIP assembly fails |
| `void setConsoleMinLevel(EngineLogger.Level minLevel)` | Sets the minimum severity level shown in the Studio live console (`#0108`). | `minLevel`: minimum log severity | – | – |
| `void setConsoleCategoryFilter(String category)` | Filters the Studio live console by subsystem category (empty string disables filter) (`#0108`). | `category`: subsystem filter text | – | – |
| `List<EngineLogger.LogEntry> getFilteredConsoleEntries(int limit)` | Returns filtered recent log entries matching active level and category filters (`#0108`). | `limit`: maximum entries to return | filtered log entry list | – |
| `void applyLayoutPreset(String preset)` | Applies a Studio workspace layout preset (`DOCKING`, `COMPACT`, `DEBUG`) and persists it in `StudioWorkspaceState` (`#0109`). | `preset`: layout preset name | – | – |
| `StudioWorkspaceState getWorkspaceState()` | Returns the persistent Studio workspace preferences object (`#0109`, `#0164`). | – | workspace state instance | – |
| `CompletableFuture<AutomatedPlaythroughRunner.PlaythroughReport> runPlaythroughAsync(AutomatedPlaythroughRunner.ChoiceStrategy strategy, int maxSteps)` | Runs `AutomatedPlaythroughRunner` asynchronously without blocking Window A (`#0110`). | `strategy`: choice selection strategy<br>`maxSteps`: maximum interaction steps | future yielding `AutomatedPlaythroughRunner.PlaythroughReport` | – |
| `StateSnapshotDiffService.StateDiff diffSaveStates(SaveSlotData before, SaveSlotData after)` | Computes structural differences between two `SaveSlotData` snapshots (`#0111`). | `before`: baseline save slot<br>`after`: target save slot | structured state diff | – |
| `List<VJavaAutocompleteEngine.Suggestion> autocompleteAtCursor(String linePrefix)` | Returns context-aware \`.vjava\` autocomplete suggestions for `linePrefix` (`#0112`). | `linePrefix`: line text before cursor | completion suggestion list | – |
| `ScriptWordCountAnalyzer.ScriptStatsReport getWordCountReport()` | Returns real-time script word counts and reading-time statistics (`#0115`). | – | word count report | – |
| `void refreshAssetManifestBaseline()` | Captures an updated SHA-256 baseline manifest for project assets (`#0116`). | – | – | – |
| `AssetChecksumVerifier.VerificationReport checkAssetIntegrity()` | Verifies project assets against the recorded SHA-256 baseline (`#0116`). | – | verification report showing valid, missing, modified, or unexpected assets | `IOException`: if verification fails |
| `void refreshGitStatusBadge()` | Refreshes the header Git status badge (`#0118`). | – | – | – |
| `String getGitStatusBadge()` | Returns the formatted Studio header Git status badge text (`#0118`). | – | formatted Git badge string | – |
| `boolean safeReloadScripts()` | Safely reloads project scripts while retaining `lastGoodSession` active if parsing or compilation fails, surfacing a clear diagnostic toast instead of crashing Window B (`#0119`). | – | `true` if reload succeeded cleanly, `false` if rolled back to previous session | – |
| `String getLastToastMessage()` | Returns the latest Studio status/rollback toast message (`#0119`). | – | latest toast message | – |
| `void toggleShortcutOverlay()` | Toggles the `F1` keyboard shortcut cheat-sheet overlay (`#0120`). | – | – | – |
| `boolean isShortcutOverlayVisible()` | Returns whether the `F1` keyboard shortcut overlay is currently open (`#0120`). | – | `true` if shortcut overlay is visible | – |
| `void dismissOverlays()` | Closes open modal Studio overlays (`Escape`) (`#0120`). | – | – | – |
| `void setUiScale(float scale)` | Updates the Studio High-DPI UI scaling factor clamped to `[0.80, 1.50]` (`#0121`). | `scale`: scaling multiplier (e.g., `1.25f`) | – | – |
| `float getUiScale()` | Returns the current Studio High-DPI UI scale factor (`#0121`). | – | UI scale factor in `[0.80, 1.50]` | – |
| `void switchActiveProject(Path targetProjectRoot)` | Switches the active Studio project directory without restarting Studio (`#0122`). | `targetProjectRoot`: existing project root directory | – | – |
| `void applyThemeVariant(ThemePalette.ThemeVariant variant)` | Applies one of the curated Studio `ThemePalette.ThemeVariant` themes immediately across registered `WindowBox` and `TextButton` controls (`#0129`). | `variant`: target theme variant | – | – |
| `ThemePalette.ThemeVariant getThemeVariant()` | Returns the currently active Studio `ThemePalette.ThemeVariant` (`#0129`). | – | active theme variant | – |
| `String getInputLatencyOverlayText()` | Liefert den aktuellen Text des Live-Input-Latenz-Overlays (`P50`, `P95`, `P99` in ms) (`#2446`). | – | formatierter Latenz-Overlay-Text | – |
| `InputLatencyTracker.LatencySnapshot getLastInputLatencySnapshot()` | Liefert den zuletzt ausgelesenen Latenz-Schnappschuss des Overlays (`#2446`). | – | `InputLatencyTracker.LatencySnapshot` | – |
| `boolean isInputLatencyOverlayVisible()` | Prüft, ob das Studio-Input-Latenz-Overlay sichtbar ist (`#2446`). | – | `true`, wenn sichtbar | – |
| `void setInputLatencyOverlayVisible(boolean visible)` | Schaltet die Sichtbarkeit des Input-Latenz-Overlays um (`#2446`). | `visible`: `true` zum Anzeigen | – | – |
| `boolean toggleInputLatencyOverlay()` | Wechselt die Sichtbarkeit des Input-Latenz-Overlays (`#2446`). | – | neuer Sichtbarkeitszustand | – |
| `String getLiveTelemetryText()` | Returns formatted FPS, texture cache, and heap telemetry refreshed on a 0.5s cadence (`#0130`). | – | formatted telemetry string | – |
| `boolean jumpToLabelInPreview(String labelName)` | Warps the active preview `ScriptSession` directly to the label surrounding the active editor line while keeping state defaults intact (`#0133`). | `labelName`: target label name | `true` if jump succeeded | – |
| `void switchPreviewLanguage(String language)` | Switches the active preview language immediately via `LocalizationManager` (`#0135`). | `language`: target language code (e.g., `"english"`, `"deutsch"`) | – | – |
| `void setAutoReloadEnabled(boolean enabled)` | Enables or disables automatic polling of external `.vjava` edits via `HotReloadWatcher` (`#0136`). | `enabled`: auto-reload mode flag | – | – |
| `boolean isAutoReloadEnabled()` | Returns whether automatic `HotReloadWatcher` polling is active (`#0136`). | – | `true` if enabled | – |
| `Path exportFlowGraphFile(Path outputFile, boolean asDot)` | Exports the active Story Flow Graph as Mermaid (`.mmd`) or Graphviz DOT (`.dot`) (`#0138`). | `outputFile`: target output file path<br>`asDot`: `true` for DOT, `false` for Mermaid | written file path | `IOException`: if writing fails |
| `void setAudioChannelMuted(String channelName, boolean muted)` | Mutes or unmutes a live OpenAL channel in real time (`#0141`). | `channelName`: channel identifier (`music`, `sound`, `voice`, `ambient`)<br>`muted`: mute state | – | – |
| `void setAccessibilityPreview(ColorBlindnessFilter.AccessibilityMode mode, boolean dyslexiaFont)` | Configures live Studio accessibility preview (colorblindness simulation matrix and dyslexia-font preference flag) without mutating saved game files on disk (`#0144`). | `mode`: accessibility matrix mode<br>`dyslexiaFont`: whether high-contrast dyslexia font toggle is previewed | – | – |
| `ColorBlindnessFilter.AccessibilityMode getAccessibilityPreviewMode()` | Returns the active colorblindness preview mode. | – | active colorblindness preview mode | – |
| `boolean isDyslexiaFontPreview()` | Returns whether dyslexia-friendly font preview is active. | – | `true` if dyslexia font preview is active | – |
| `boolean jumpToRollbackHistoryEntry(HistoryLog.HistoryEntry entry)` | Jumps directly back to a historical rollback entry from `HistoryLog` (`#0145`). | `entry`: history log entry clicked in the rollback timeline | `true` if rollback restored cleanly | – |
| `void setExplorerFilterQuery(String query)` | Sets the live Project Explorer search filter query (`#0154`). | `query`: substring filter (nullable clears filter) | – | – |
| `List<String> filterExplorerEntries(List<String> items, String query)` | Fast case-insensitive substring filter over arbitrarily large asset/script lists (`#0154`). | `items`: source entries<br>`query`: filter substring | matching entries preserving order | – |
| `void setPreviewSpeedMultiplier(float multiplier)` | Configures preview dialogue speed multiplier (`0.5x`..`4.0x`) inside Studio without overwriting persisted player save preferences (`#0156`). | `multiplier`: speed multiplier (clamped `[0.5f, 4.0f]`) | – | – |
| `float getPreviewSpeedMultiplier()` | Returns the active Studio preview dialogue speed multiplier. | – | active Studio preview dialogue speed multiplier | – |
| `List<String> listRegisteredPluginsSummary()` | Lists all plugins registered in `PluginRegistry` with ID, version, and enabled state (`#0157`). | – | immutable list of plugin metadata lines | – |
| `void setKeybindingTestOverlayVisible(boolean visible)` | Enables or disables the live keybinding input tester overlay (`#0158`). | `visible`: overlay toggle | – | – |
| `boolean isKeybindingTestOverlayVisible()` | Returns whether the keybinding test overlay is enabled. | – | `true` when keybinding test overlay is enabled | – |
| `void recordKeybindingTestKey(String keyLabel)` | Records a key press sample into the bounded keybinding test buffer (`#0158`). | `keyLabel`: human-readable key name | – | – |
| `List<String> getRecordedTestKeys()` | Returns an unmodifiable list of recently captured test keys. | – | unmodifiable list of recently captured test keys | – |
| `void subscribeEventBusSniffer()` | Subscribes the Studio EventBus Live Sniffer if an `EngineEventBus` service is registered (`#0162`). | – | – | – |
| `List<String> getCapturedBusEvents()` | Returns an immutable list of captured `EngineEventBus` events. | – | immutable list of sniffed `EngineEventBus` events | – |
| `boolean isOnboardingTourVisible()` | Returns whether the Studio onboarding tour is visible. | – | `true` when the Studio onboarding tour is visible | – |
| `void completeOnboardingTour()` | Marks the Studio onboarding tour completed/dismissed and stores preference (`#0164`). | – | – | – |
| `String bumpActiveProjectVersion(ProjectRefactorService.VersionBump bump)` | Increments the active project's semantic version and updates descriptor &amp; UI views (`#0166`). | `bump`: semantic bump component | updated version string | `IOException`: if persistence fails |
| `void focusNextButton()` | Moves keyboard focus forward across active Studio Main Menu or Toolbar buttons (`Tab`) (`#0168`). | – | – | – |
| `void focusPrevButton()` | Moves keyboard focus backward across active Studio Main Menu or Toolbar buttons (`Shift+Tab`) (`#0168`). | – | – | – |
| `void activateFocusedButton()` | Activates the currently focused Studio button (`Enter`) (`#0168`). | – | – | – |
| `TextButton getFocusedButton()` | Returns the currently keyboard-focused `TextButton`, or `null` if none (`#0168`). | – | focused button or `null` | – |
| `StudioUndockedWindowManager.UndockedPanelWindow undockPanel(StudioUndockedWindowManager.DockablePanel panel, List<WindowManager.MonitorInfo> monitors, int targetMonitorIndex)` | Undocks a Studio workspace box onto an optional secondary/tertiary display monitor while maintaining strict OpenGL context isolation from Window B (`#0163`). | `panel`: Studio panel to detach<br>`monitors`: available display monitors<br>`targetMonitorIndex`: zero-based target monitor index | opened `StudioUndockedWindowManager.UndockedPanelWindow` | – |
| `boolean redockPanel(StudioUndockedWindowManager.DockablePanel panel)` | Re-docks a previously detached Studio panel window (`#0163`). | `panel`: Studio panel to reattach | `true` if the panel was previously undocked | – |
| `StudioUndockedWindowManager getUndockedWindowManager()` | Returns the multi-monitor undocking manager for Window A panels (`#0163`). | – | `StudioUndockedWindowManager` | – |

## `StudioWindowController.StudioView`

```text
static final enum StudioWindowController.StudioView
```

Active top-level Studio view in Window A.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MAIN_MENU` | Project Hub / Main Menu showing engine &amp; project versions, New Project, and Recent Projects. |
| `WORKSPACE` | Full 3-column Studio IDE workspace with Explorer, Linter, Live Variables, and Console. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioWindowController.StudioView[] values()` | – | – | – | – |
| `static StudioWindowController.StudioView valueOf(String name)` | – | `name` | – | – |

## `StudioWorkspaceAutoRecovery`

```text
final class StudioWorkspaceAutoRecovery
```

Crash-safe auto-recovery service periodically checkpointing dirty Studio editor buffers at a 30-second interval and restoring unsaved changes after abrupt termination (`#0150`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BACKUP_INTERVAL_SECONDS` | `double` | `30.0` | Default auto-save backup cadence in seconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioWorkspaceAutoRecovery(Path projectRoot)` | Creates an auto-recovery manager storing temporary backups under `projectRoot/.studio_autosave` using `DEFAULT_BACKUP_INTERVAL_SECONDS`. | `projectRoot`: project root directory | – |
| `StudioWorkspaceAutoRecovery(Path projectRoot, double backupIntervalSeconds)` | Creates an auto-recovery manager with custom backup interval. | `projectRoot`: project root directory<br>`backupIntervalSeconds`: interval between periodic backups (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int tick(double dt, Map<Path, String> dirtyBuffers)` | Advances the backup timer and flushes all provided dirty buffers whenever the 30s interval elapses. | `dt`: elapsed frame delta in seconds<br>`dirtyBuffers`: map of target script path to unsaved editor text | number of backup files written on this tick (`0` if interval not yet reached) | `IOException`: if writing backup snapshots fails |
| `Path writeBackup(Path scriptFile, String content)` | Immediately writes an auto-recovery snapshot for `scriptFile`. | `scriptFile`: target script file<br>`content`: unsaved buffer contents | path to written recovery file | `IOException`: if writing fails |
| `boolean hasBackup(Path scriptFile)` | Checks whether a recovery snapshot exists for `scriptFile`. | `scriptFile`: target script file | `true` if an unsaved backup snapshot exists | – |
| `Optional<String> restoreBackup(Path scriptFile)` | Reads a pending recovery snapshot for `scriptFile`, if one exists. | `scriptFile`: target script file | optional recovered buffer text | `IOException`: if reading fails |
| `void clearBackup(Path scriptFile)` | Deletes the recovery snapshot for `scriptFile` (typically after an explicit `Ctrl+S` save). | `scriptFile`: saved script file | – | `IOException`: if deletion fails |
| `Map<String, String> listPendingBackups()` | Discovers all existing recovery snapshot files mapped by filename. | – | map of backup filename to snapshot contents | `IOException`: if scanning fails |

## `StudioWorkspaceState`

```text
final class StudioWorkspaceState
```

Persistent Studio workspace preferences model storing the last opened project, bounded recent-project history, auto-lint behavior, active Studio panel, layout preset, theme variant, UI scaling, onboarding state, user templates, and window dimensions. Persists atomically to JSON via Gson and provides fluent configuration builders, unmodifiable history views, and defensive normalization on load.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_RECENT_PROJECTS` | `int` | `10` | Maximum number of recent project paths retained in workspace preferences. |
| `DEFAULT_WINDOW_WIDTH` | `int` | `1600` | Default Studio window width in pixels. |
| `DEFAULT_WINDOW_HEIGHT` | `int` | `900` | Default Studio window height in pixels. |
| `DEFAULT_SELECTED_PANEL` | `String` | `"explorer"` | Default selected Studio panel identifier. |
| `DEFAULT_LAYOUT_PRESET` | `String` | `"DOCKING"` | Default Studio workspace layout preset. |
| `DEFAULT_THEME_VARIANT` | `String` | `"DARK_SLATE"` | Default Studio color theme identifier. |
| `MIN_UI_SCALE` | `float` | `0.8` | Minimum allowed Studio UI scale factor (`80%`). |
| `MAX_UI_SCALE` | `float` | `1.5` | Maximum allowed Studio UI scale factor (`150%`). |
| `DEFAULT_UI_SCALE` | `float` | `1.0` | Default Studio UI scale factor (`100%`). |
| `DEFAULT_TEMPLATE_TYPE` | `String` | `"FULL_DEMO"` | Default scaffolding template preset name (`#0086`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioWorkspaceState()` | Creates a `StudioWorkspaceState` initialized with default preferences. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path defaultPersistencePath()` | Returns the canonical user-home persistence path (`~/.kagayaki/studio.json`) used when Studio Window A exits (`#0086`). | – | normalized path to `~/.kagayaki/studio.json` | – |
| `static StudioWorkspaceState defaults()` | Creates a new `StudioWorkspaceState` with default Studio preferences. | – | default workspace state instance | – |
| `static StudioWorkspaceState.Builder builder()` | Returns a new fluent `Builder` initialized with default Studio preferences. | – | new builder instance | – |
| `StudioWorkspaceState.Builder toBuilder()` | Returns a `Builder` pre-populated with this state's current values. | – | copied builder instance | – |
| `static StudioWorkspaceState load(Path file)` | Loads and normalizes a `StudioWorkspaceState` from a JSON file. | `file`: source JSON file path (must not be `null`) | deserialized and normalized `StudioWorkspaceState` | `IOException`: if the file does not exist, cannot be read, or contains invalid JSON |
| `void save(Path file)` | Atomically serializes this workspace state as pretty-printed JSON to `file`, creating parent directories if needed. | `file`: destination JSON file path (must not be `null`) | – | `IOException`: if directory creation, temp-file write, or atomic move fails |
| `void recordOpenedProject(Path projectDir)` | Records `projectDir` as the most recently opened project, moving it to the front of `getRecentProjectPaths()` and bounding history to `MAX_RECENT_PROJECTS`. | `projectDir`: opened project directory (must not be `null`) | – | – |
| `Optional<String> getLastProjectPath()` | Returns the last opened project path if present. | – | optional last opened project path | – |
| `StudioWorkspaceState setLastProjectPath(String lastProjectPath)` | Sets the last opened project path (nullable or blank clears it). | `lastProjectPath`: last opened project path | `this` for fluent chaining | – |
| `List<String> getRecentProjectPaths()` | Returns an unmodifiable snapshot of recent project paths ordered from most recent to oldest. | – | unmodifiable list of recent project paths | – |
| `StudioWorkspaceState setRecentProjectPaths(List<String> recentProjectPaths)` | Replaces the recent project list, deduplicating blank entries and bounding to `MAX_RECENT_PROJECTS`. | `recentProjectPaths`: recent project paths (must not be `null`) | `this` for fluent chaining | – |
| `boolean isAutoLintOnReload()` | Returns whether automatic linting is enabled on live script reload. | – | `true` if auto-lint on reload is enabled | – |
| `StudioWorkspaceState setAutoLintOnReload(boolean autoLintOnReload)` | Sets whether automatic linting runs on live script reload. | `autoLintOnReload`: auto-lint toggle | `this` for fluent chaining | – |
| `String getSelectedPanel()` | Returns the currently selected Studio panel identifier. | – | non-blank selected panel identifier | – |
| `StudioWorkspaceState setSelectedPanel(String selectedPanel)` | Sets the active Studio panel identifier (falls back to `DEFAULT_SELECTED_PANEL` if null or blank). | `selectedPanel`: panel identifier | `this` for fluent chaining | – |
| `int getWindowWidth()` | Returns the preferred Studio window width in pixels. | – | positive window width | – |
| `StudioWorkspaceState setWindowWidth(int windowWidth)` | Sets the preferred Studio window width in pixels. | `windowWidth`: positive window width (`> 0`) | `this` for fluent chaining | – |
| `int getWindowHeight()` | Returns the preferred Studio window height in pixels. | – | positive window height | – |
| `StudioWorkspaceState setWindowHeight(int windowHeight)` | Sets the preferred Studio window height in pixels. | `windowHeight`: positive window height (`> 0`) | `this` for fluent chaining | – |
| `String getLayoutPreset()` | Returns the active Studio layout preset name (`DOCKING`, `COMPACT`, or `DEBUG`). | – | non-blank layout preset name | – |
| `StudioWorkspaceState setLayoutPreset(String layoutPreset)` | Sets the active Studio layout preset and updates default panel visibility weights. | `layoutPreset`: preset identifier (falls back to `DEFAULT_LAYOUT_PRESET` if null/blank) | `this` for fluent chaining | – |
| `Map<String, Boolean> getPanelVisibility()` | Returns an unmodifiable snapshot of panel visibility flags keyed by panel identifier. | – | unmodifiable panel visibility map | – |
| `StudioWorkspaceState setPanelVisible(String panelId, boolean visible)` | Updates visibility of an individual Studio panel. | `panelId`: panel key (`explorer`, `linter`, `variables`, `flowGraph`)<br>`visible`: visibility flag | `this` for fluent chaining | – |
| `String getThemeVariant()` | Returns the configured Studio theme variant name. | – | theme variant identifier | – |
| `StudioWorkspaceState setThemeVariant(String themeVariant)` | Sets the Studio theme variant name. | `themeVariant`: variant name (e.g., `DARK_SLATE`, `MIDNIGHT_HIGH_CONTRAST`, `DAYLIGHT`) | `this` for fluent chaining | – |
| `float getUiScale()` | Returns the Studio High-DPI UI scaling factor in `[0.80, 1.50]`. | – | clamped UI scale factor | – |
| `StudioWorkspaceState setUiScale(float uiScale)` | Sets the Studio UI scaling factor, clamped to `[0.80, 1.50]`. | `uiScale`: scale multiplier | `this` for fluent chaining | – |
| `boolean isOnboardingTourCompleted()` | Returns whether the Studio onboarding tour has been completed or skipped. | – | `true` if completed or dismissed | – |
| `StudioWorkspaceState setOnboardingTourCompleted(boolean onboardingTourCompleted)` | Marks whether the Studio onboarding tour has been completed or dismissed. | `onboardingTourCompleted`: completion state | `this` for fluent chaining | – |
| `List<String> getUserTemplatePaths()` | Returns an unmodifiable list of user-saved custom project template directories. | – | unmodifiable list of custom template directories | – |
| `StudioWorkspaceState recordUserTemplate(Path templateDir)` | Registers a custom user template directory path without duplicates. | `templateDir`: custom template directory path | `this` for fluent chaining | – |
| `String getSelectedTemplateType()` | Returns the persisted New-Project template preset name (`#0086`). | – | template preset name (never `null` or blank) | – |
| `StudioWorkspaceState setSelectedTemplateType(String templateType)` | Sets the persisted New-Project template preset name (`#0086`). | `templateType`: template preset identifier (blank resets to default) | `this` for fluent chaining | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `StudioWorkspaceState.Builder`

```text
static final class StudioWorkspaceState.Builder
```

Fluent builder for constructing `StudioWorkspaceState` instances.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StudioWorkspaceState.Builder lastProjectPath(String lastProjectPath)` | Sets the last opened project path. | `lastProjectPath`: last opened project path (nullable) | `this` | – |
| `StudioWorkspaceState.Builder recentProjectPaths(List<String> recentProjectPaths)` | Sets the recent project path list. | `recentProjectPaths`: recent project paths (must not be `null`) | `this` | – |
| `StudioWorkspaceState.Builder autoLintOnReload(boolean autoLintOnReload)` | Sets whether auto-lint on reload is enabled. | `autoLintOnReload`: auto-lint toggle | `this` | – |
| `StudioWorkspaceState.Builder selectedPanel(String selectedPanel)` | Sets the selected Studio panel identifier. | `selectedPanel`: panel identifier | `this` | – |
| `StudioWorkspaceState.Builder layoutPreset(String layoutPreset)` | Sets the Studio layout preset name. | `layoutPreset`: preset identifier | `this` | – |
| `StudioWorkspaceState.Builder panelVisibility(Map<String, Boolean> panelVisibility)` | Sets the panel visibility map. | `panelVisibility`: visibility map | `this` | – |
| `StudioWorkspaceState.Builder themeVariant(String themeVariant)` | Sets the Studio theme variant name. | `themeVariant`: theme variant identifier | `this` | – |
| `StudioWorkspaceState.Builder uiScale(float uiScale)` | Sets the Studio UI scale factor. | `uiScale`: scale multiplier clamped to `[0.80, 1.50]` | `this` | – |
| `StudioWorkspaceState.Builder onboardingTourCompleted(boolean onboardingTourCompleted)` | Sets whether the Studio onboarding tour has been completed. | `onboardingTourCompleted`: tour completion flag | `this` | – |
| `StudioWorkspaceState.Builder userTemplatePaths(List<String> userTemplatePaths)` | Sets custom user template directory paths. | `userTemplatePaths`: user template paths | `this` | – |
| `StudioWorkspaceState.Builder windowWidth(int windowWidth)` | Sets the preferred Studio window width in pixels. | `windowWidth`: positive window width (`> 0`) | `this` | – |
| `StudioWorkspaceState.Builder windowHeight(int windowHeight)` | Sets the preferred Studio window height in pixels. | `windowHeight`: positive window height (`> 0`) | `this` | – |
| `StudioWorkspaceState.Builder selectedTemplateType(String selectedTemplateType)` | Sets the preferred New-Project template preset name. | `selectedTemplateType`: template preset name | `this` | – |
| `StudioWorkspaceState build()` | Builds a normalized `StudioWorkspaceState`. | – | configured `StudioWorkspaceState` | – |

## `SubtitleExporter`

```text
final class SubtitleExporter
```

Untertitel als SRT, WebVTT und ASS (`#2688`); `{color=#rrggbb}` bleibt als Farbe erhalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String srt(List<VoiceSubtitleSyncService.SubtitleCue> cues)` | Schreibt SubRip. | `cues`: Untertitel | SubRip-Text | – |
| `static String vtt(List<VoiceSubtitleSyncService.SubtitleCue> cues)` | Schreibt WebVTT. | `cues`: Untertitel | WebVTT-Text | – |
| `static String ass(List<VoiceSubtitleSyncService.SubtitleCue> cues)` | Schreibt ASS. | `cues`: Untertitel | Advanced-SubStation-Alpha-Text | – |

## `SubtitleReadabilityCheck`

```text
final class SubtitleReadabilityCheck
```

Zwei-Zeilen-Grenze und Lesetempo von Untertiteln (`#2690`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_LINES` | `int` | `2` | Höchstzahl der Zeilen je Untertitel. |
| `MAX_CHARS_PER_LINE` | `int` | `42` | Höchstzahl der Zeichen je Zeile. |
| `MAX_CPS` | `double` | `20.0` | Höchstes Lesetempo in Zeichen je Sekunde. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(List<VoiceSubtitleSyncService.SubtitleCue> cues)` | Prüft die Lesbarkeit der Untertitel. | `cues`: Untertitel | `SUBTITLE_LINE_LIMIT` und `SUBTITLE_CPS` mit Timecode und Überschuss | – |

## `SubtitleRetimer`

```text
final class SubtitleRetimer
```

Verschiebt Untertitel, wenn eine Aufnahme am Anfang gekürzt oder verlängert wurde (`#2745`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VoiceSubtitleSyncService.SubtitleCue> retime(List<VoiceSubtitleSyncService.SubtitleCue> cues, Path oldTake, Path newTake)` | Passt Untertitel an eine neue Aufnahme an. | `cues`: Untertitel zur alten Aufnahme<br>`oldTake`: alte Aufnahme<br>`newTake`: neu gemasterte Aufnahme | verschobene Untertitel | `IOException`: wenn eine Aufnahme nicht lesbar ist |

## `SymbolicStoryExecutor`

```text
final class SymbolicStoryExecutor
```

Ermittelt für jedes erreichbare Ende eine Entscheidungsfolge samt Flag-Belegung (`#5409`). Die Suche läuft als Breitensuche über den Zustandsraum der echten `ScriptRuntime` (Position, Aufrufstapel, Variablen) und liefert damit je Ende eine kürzeste Folge. Es wird kein SMT-Solver eingesetzt. Texteingaben werden mit den Zeichenkettenliteralen der Skriptbedingungen, dem Vorgabewert und einem Fremdwert belegt. Nicht erfasst sind Bedingungen auf `persistent`-Daten aus früheren Spielständen; bei Zufallsanweisungen gilt die Folge nur für den Zufallsstartwert `{@value #SEED}`. `Exploration#complete()` ist nur dann wahr, wenn das Zustandslimit nicht erreicht wurde und kein Zufall im Spiel ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SEED` | `long` | `5409` | Zufallsstartwert aller Durchläufe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SymbolicStoryExecutor(VJavaAst.ProjectAst project, String entryLabel)` | Erzeugt den Ausführer mit höchstens 20 000 Zuständen. | `project`: geladenes Projekt<br>`entryLabel`: Startlabel | – |
| `SymbolicStoryExecutor(VJavaAst.ProjectAst project, String entryLabel, int maxStates)` | Erzeugt den Ausführer. | `project`: geladenes Projekt<br>`entryLabel`: Startlabel<br>`maxStates`: maximale Zahl untersuchter Zustände | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SymbolicStoryExecutor.Exploration explore()` | Untersucht den Zustandsraum. | – | Nachweise je erreichbarem Ende | – |
| `String endingOf(List<StoryDecision> decisions)` | Spielt eine Entscheidungsfolge ab. | `decisions`: Folge | End-Label oder `null`, wenn die Story danach noch nicht beendet ist | – |

## `SymbolicStoryExecutor.Exploration`

```text
static final record SymbolicStoryExecutor.Exploration
```

Ergebnis der Suche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `endings` | `Map<String, SymbolicStoryExecutor.Witness>` | End-Label auf Nachweis |
| `states` | `int` | Zahl untersuchter Zustände |
| `complete` | `boolean` | ob der Zustandsraum vollständig untersucht wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Exploration(Map<String, SymbolicStoryExecutor.Witness> endings, int states, boolean complete)` | – | `endings`<br>`states`<br>`complete` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, SymbolicStoryExecutor.Witness> endings()` | – | – | – | – |
| `int states()` | – | – | – | – |
| `boolean complete()` | – | – | – | – |

## `SymbolicStoryExecutor.Witness`

```text
static final record SymbolicStoryExecutor.Witness
```

Nachweis für ein Ende.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ending` | `String` | Label, in dem die Story endet |
| `decisions` | `List<StoryDecision>` | Entscheidungsfolge ab dem Startlabel |
| `flags` | `Map<String, Object>` | Variablenbelegung am Ende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Witness(String ending, List<StoryDecision> decisions, Map<String, Object> flags)` | – | `ending`<br>`decisions`<br>`flags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String ending()` | – | – | – | – |
| `List<StoryDecision> decisions()` | – | – | – | – |
| `Map<String, Object> flags()` | – | – | – | – |

## `SyntheticSpeechPlaceholderGenerator`

```text
final class SyntheticSpeechPlaceholderGenerator
```

Erzeugt lokal und ohne Netzverbindung Platzhalter-Sprachclips für das Prototyping (`#1420`). Jedes Zeichen belegt einen festen Zeitabschnitt von 80 ms bei Sprechtempo 1,0; Vokale werden als gedämpfte Sinustöne in der gewählten Tonhöhe gesprochen, Konsonanten als kurzes leises Rauschen und Leerzeichen als Pause. Die Länge der WAV-Datei ist damit exakt proportional zur Textlänge. Ausgabe ist 16-Bit-Mono-PCM mit 16 kHz, ohne `java.awt`. Lip-Sync-Spuren erzeugt diese Klasse nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLE_RATE` | `int` | `16000` | Abtastrate der Platzhalter-Clips in Hertz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int frameCount(String text, SyntheticSpeechPlaceholderGenerator.Voice voice)` | Anzahl der Sample-Frames für einen Text. | `text`: Text, dessen Zeichen je einen Zeitabschnitt belegen<br>`voice`: Sprechparameter | Anzahl der Frames (Länge in Samples bei Mono) | – |
| `static byte[] generateWav(String text, SyntheticSpeechPlaceholderGenerator.Voice voice)` | Erzeugt einen Platzhalter-Clip als WAV-Datei. | `text`: Text des Clips<br>`voice`: Sprechparameter | vollständige RIFF/WAVE-Datei | – |
| `static List<Path> writeBatch(List<String> lines, SyntheticSpeechPlaceholderGenerator.Voice voice, Path outDir)` | Schreibt je Zeile einen Platzhalter-Clip als `line-NNN.wav` in ein Verzeichnis. | `lines`: Textzeilen, eine Datei je Zeile<br>`voice`: Sprechparameter für alle Zeilen<br>`outDir`: Zielverzeichnis, wird angelegt falls nötig | Pfade der geschriebenen Dateien in Zeilenreihenfolge | `IOException`: wenn eine Datei nicht geschrieben werden kann |

## `SyntheticSpeechPlaceholderGenerator.Voice`

```text
static final record SyntheticSpeechPlaceholderGenerator.Voice
```

Sprechparameter eines Platzhalter-Clips.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rate` | `double` | Sprechtempo, 0,5 bis 2,0 (größer ist schneller) |
| `pitchHz` | `double` | Grundfrequenz der Vokale in Hertz, 60 bis 400 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Voice(double rate, double pitchHz)` | Prüft die Sprechparameter. | `rate`<br>`pitchHz` | `IllegalArgumentException`: wenn ein Wert außerhalb des zulässigen Bereichs liegt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double rate()` | – | – | – | – |
| `double pitchHz()` | – | – | – | – |

## `TabularAligner`

```text
final class TabularAligner
```

Richtet eine Zahlenspalte am Dezimaltrennzeichen der Sprache aus (`#2723`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] offsets(List<String> cells, Locale locale, ToDoubleFunction<String> width)` | Berechnet die Einzüge einer Zahlenspalte. | `cells`: Zellen der Spalte<br>`locale`: Sprache, bestimmt das Dezimaltrennzeichen<br>`width`: gemessene Textbreite | Einzug je Zelle, sodass alle Trennzeichen (bzw. Zahlenenden) übereinanderstehen | – |

## `TabularLocalizationBridge`

```text
final class TabularLocalizationBridge
```

CSV/TSV- und XLSX-Lokalisierungsbrücke mit Spaltenschutz (`#2646`). Tabellenaufbau: `id`, `context`, `original`, `comment`, danach eine Spalte je Sprache. `id`, `context` und `original` sind schreibgeschützt. Beim Import gelten die Werte aus der Referenz (dem Projektstand), nicht die Datei. Geänderte Kontext- oder Originalspalten werden ignoriert und mit `CODE_READONLY_CHANGED` gemeldet. Zellen mit Formel (Text beginnt mit `=` oder XLSX-Formelzelle) werden ignoriert (`CODE_FORMULA_IGNORED`). Eine ungültige oder unbekannte ID verwirft die Zeile und meldet `CODE_CORRUPT_ROW_ID` mit der Zeilennummer (bei CSV/TSV die physische Zeile des Datensatzes, bei XLSX die Excel-Zeile). CSV und TSV werden als UTF-8 mit BOM geschrieben; das BOM zählt nicht als Zeile. Kommentare sind eine eigene Spalte (`comment`) und keine Excel-Notizen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_CORRUPT_ROW_ID` | `String` | `"CORRUPT_ROW_ID"` | Diagnosecode für ungültige oder unbekannte Zeilen-IDs. |
| `CODE_READONLY_CHANGED` | `String` | `"READONLY_COLUMN_CHANGED"` | Diagnosecode für geänderte, ignorierte schreibgeschützte Spalten. |
| `CODE_FORMULA_IGNORED` | `String` | `"FORMULA_CELL_IGNORED"` | Diagnosecode für ignorierte Formelzellen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabularLocalizationBridge()` | Erstellt eine `TabularLocalizationBridge`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] export(List<TabularLocalizationBridge.LocRow> rows, List<String> languages, TabularLocalizationBridge.Format format)` | Exportiert Zeilen als Tabelle im gewünschten Format. | `rows`: Übersetzungszeilen<br>`languages`: Sprachkürzel in Spaltenreihenfolge<br>`format`: Zielformat | Dateiinhalt als Bytes | `IOException`: bei Fehlern beim XLSX-Schreiben<br>`NullPointerException`: wenn ein Argument `null` ist |
| `static TabularLocalizationBridge.ImportResult importTable(byte[] data, TabularLocalizationBridge.Format format, List<TabularLocalizationBridge.LocRow> reference)` | Importiert eine exportierte Tabelle gegen den Projektstand. | `data`: Dateiinhalt<br>`format`: Format der Datei<br>`reference`: Referenzzeilen (Projektstand) je ID; bestimmen Kontext und Original | übernommene Zeilen und Befunde | `IOException`: bei ungültiger Kopfzeile, ungültigem XLSX oder unlesbarer Datei<br>`NullPointerException`: wenn ein Argument `null` ist |

## `TabularLocalizationBridge.Format`

```text
static final enum TabularLocalizationBridge.Format
```

Unterstützte Dateiformate.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CSV` | Komma-getrennt, UTF-8 mit BOM. |
| `TSV` | Tab-getrennt, UTF-8 mit BOM. |
| `XLSX` | Office Open XML, erstes Arbeitsblatt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TabularLocalizationBridge.Format[] values()` | – | – | – | – |
| `static TabularLocalizationBridge.Format valueOf(String name)` | – | `name` | – | – |

## `TabularLocalizationBridge.ImportResult`

```text
static final record TabularLocalizationBridge.ImportResult
```

Ergebnis eines Imports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rows` | `List<TabularLocalizationBridge.LocRow>` | übernommene Zeilen mit Referenzwerten für geschützte Spalten |
| `issues` | `List<TabularLocalizationBridge.Issue>` | Befunde in Dateireihenfolge |
| `languages` | `List<String>` | Sprachkürzel aus der Kopfzeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportResult(List<TabularLocalizationBridge.LocRow> rows, List<TabularLocalizationBridge.Issue> issues, List<String> languages)` | Erzeugt ein unveränderliches Ergebnis. | `rows`: übernommene Zeilen<br>`issues`: Befunde<br>`languages`: Sprachkürzel | `NullPointerException`: wenn ein Argument `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TabularLocalizationBridge.LocRow> rows()` | – | – | – | – |
| `List<TabularLocalizationBridge.Issue> issues()` | – | – | – | – |
| `List<String> languages()` | – | – | – | – |

## `TabularLocalizationBridge.Issue`

```text
static final record TabularLocalizationBridge.Issue
```

Ein Befund beim Import.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rowNumber` | `int` | Zeilennummer (CSV/TSV: physische Zeile, XLSX: Excel-Zeile) |
| `code` | `String` | Diagnosecode |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Issue(int rowNumber, String code, String message)` | Prüft die Felder. | `rowNumber`: Zeilennummer<br>`code`: Diagnosecode<br>`message`: Beschreibung | `NullPointerException`: wenn `code` oder `message` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int rowNumber()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `TabularLocalizationBridge.LocRow`

```text
static final record TabularLocalizationBridge.LocRow
```

Eine Übersetzungszeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Zeilen-ID |
| `context` | `String` | Kontext (schreibgeschützt) |
| `original` | `String` | Originaltext (schreibgeschützt) |
| `comment` | `String` | Kommentar des Übersetzers |
| `translations` | `Map<String, String>` | Übersetzungen je Sprachkürzel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocRow(String id, String context, String original, String comment, Map<String, String> translations)` | Prüft Pflichtfelder und kopiert die Übersetzungen. | `id`: ID<br>`context`: Kontext<br>`original`: Originaltext<br>`comment`: Kommentar<br>`translations`: Übersetzungen | `NullPointerException`: wenn ein Feld `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String context()` | – | – | – | – |
| `String original()` | – | – | – | – |
| `String comment()` | – | – | – | – |
| `Map<String, String> translations()` | – | – | – | – |

## `TargetBuildPlanner`

```text
final class TargetBuildPlanner
```

Erstellt den Build-Plan eines `TargetTriple` (`#5426`); Einstiegspunkt des Gradle-Tasks `buildTarget -Ptarget=<triple>`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PLAN_FILE` | `String` | `"build-plan.properties"` | Dateiname des geschriebenen Plans. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetBuildPlanner.Plan plan(TargetTriple target)` | Leitet den Plan für ein Ziel ab. | `target`: Ziel | Plan | – |
| `static Path writePlan(TargetTriple target, Path outputRoot)` | Schreibt den Plan nach `<outputRoot>/<triple>/build-plan.properties`. | `target`: Ziel<br>`outputRoot`: Ausgabewurzel | Pfad der Plandatei | `IOException`: bei Schreibfehlern |
| `static void main(String[] args)` | CLI: `TargetBuildPlanner <triple> <outputRoot>`. | `args`: Ziel-Tripel und Ausgabewurzel | – | `IOException`: bei Schreibfehlern |

## `TargetBuildPlanner.Plan`

```text
static final record TargetBuildPlanner.Plan
```

Build-Plan eines Ziels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `TargetTriple` | Ziel |
| `modules` | `List<BuildModule>` | ausgewählte Module |
| `natives` | `Optional<String>` | Native-Classifier bzw. ABI-Verzeichnis |
| `renderBackend` | `String` | einfacher Klassenname des Render-Backends |
| `shaderDialect` | `ShaderDialect` | Shader-Dialekt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plan(TargetTriple target, List<BuildModule> modules, Optional<String> natives, String renderBackend, ShaderDialect shaderDialect)` | Kopiert die Modulliste. | `target`: Ziel<br>`modules`: ausgewählte Module<br>`natives`: Native-Classifier<br>`renderBackend`: Render-Backend<br>`shaderDialect`: Shader-Dialekt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toProperties()` | Deterministische Properties-Darstellung. | – | Text mit `target`, `modules`, `natives`, `renderBackend`, `shaderDialect` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TargetTriple target()` | – | – | – | – |
| `List<BuildModule> modules()` | – | – | – | – |
| `Optional<String> natives()` | – | – | – | – |
| `String renderBackend()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |

## `TargetProfile`

```text
final record TargetProfile
```

Zielgerät der Geräteprofil-Bibliothek (`#5486`), Maße im Querformat in physischen Pixeln. Die Werte sind gerundete Herstellerangaben bzw. Näherungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Profil-ID |
| `name` | `String` | Anzeigename |
| `category` | `String` | `web`, `desktop`, `phone`, `tablet` oder `handheld` |
| `platform` | `String` | Plattformfamilie |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `dpi` | `int` | Pixeldichte |
| `safeArea` | `TargetProfile.SafeInsets` | Abstände des sicheren Bereichs vom Rand |
| `gpuClass` | `String` | `low`, `mid` oder `high` |
| `textureLimit` | `int` | größte Texturkante in Pixeln |
| `singleThread` | `boolean` | ob das Ziel nur einen Thread bietet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetProfile(String id, String name, String category, String platform, int width, int height, int dpi, TargetProfile.SafeInsets safeArea, String gpuClass, int textureLimit, boolean singleThread)` | – | `id`<br>`name`<br>`category`<br>`platform`<br>`width`<br>`height`<br>`dpi`<br>`safeArea`<br>`gpuClass`<br>`textureLimit`<br>`singleThread` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String platform()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int dpi()` | – | – | – | – |
| `TargetProfile.SafeInsets safeArea()` | – | – | – | – |
| `String gpuClass()` | – | – | – | – |
| `int textureLimit()` | – | – | – | – |
| `boolean singleThread()` | – | – | – | – |

## `TargetProfile.SafeInsets`

```text
static final record TargetProfile.SafeInsets
```

Abstände vom Bildschirmrand in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `int` | links |
| `top` | `int` | oben |
| `right` | `int` | rechts |
| `bottom` | `int` | unten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SafeInsets(int left, int top, int right, int bottom)` | – | `left`<br>`top`<br>`right`<br>`bottom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int left()` | – | – | – | – |
| `int top()` | – | – | – | – |
| `int right()` | – | – | – | – |
| `int bottom()` | – | – | – | – |

## `TargetTriple`

```text
final record TargetTriple
```

Ziel-Deskriptor `<os>-<arch>` für Cross-Builds (`#5426`), z. B. `macos-aarch64`, `linux-x86_64`, `windows-x86_64`, `web-wasm32`, `android-arm64`. Aus dem Tripel leitet die Build-Pipeline LWJGL-Natives, Render-Backend, Shader-Dialekt und die Menge der lauffähigen `BuildModule`s ab.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `os` | `TargetTriple.Os` | Betriebssystem |
| `arch` | `TargetTriple.Arch` | Architektur |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetTriple(TargetTriple.Os os, TargetTriple.Arch arch)` | Validiert die Kombination. | `os`: Betriebssystem<br>`arch`: Architektur | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetTriple parse(String text)` | Parst `<os>-<arch>` (Groß-/Kleinschreibung egal). | `text`: Tripel, z. B. `web-wasm32` | Ziel | `IllegalArgumentException`: bei unbekanntem Format, Betriebssystem, Architektur oder Kombination |
| `String id()` | Kanonische ID, z. B. `macos-aarch64`. | – | ID | – |
| `String toString()` | – | – | – | – |
| `boolean isWeb()` | Gibt an, ob das Ziel ein Browser ist. | – | `true` für `web-*` | – |
| `Optional<String> nativesClassifier()` | Native Bibliotheken des Ziels: LWJGL-Classifier auf Desktop, JNI-ABI-Verzeichnis auf Android, leer im Web. | – | Classifier bzw. ABI-Verzeichnis | – |
| `Class<? extends RenderDevice> renderBackend()` | Render-Backend des Ziels. | – | Backend-Klasse | – |
| `ShaderDialect shaderDialect()` | Shader-Dialekt des Ziels. | – | Dialekt | – |
| `Set<BuildModule> modules()` | Alle auf dem Ziel lauffähigen Module. | – | Module in Deklarationsreihenfolge | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TargetTriple.Os os()` | – | – | – | – |
| `TargetTriple.Arch arch()` | – | – | – | – |

## `TargetTriple.Arch`

```text
static final enum TargetTriple.Arch
```

Zielarchitektur.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AARCH64` | 64-Bit-ARM (Desktop-Bezeichnung). |
| `X86_64` | 64-Bit-x86. |
| `WASM32` | 32-Bit-WebAssembly. |
| `ARM64` | 64-Bit-ARM (Android-Bezeichnung). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetTriple.Arch[] values()` | – | – | – | – |
| `static TargetTriple.Arch valueOf(String name)` | – | `name` | – | – |

## `TargetTriple.Os`

```text
static final enum TargetTriple.Os
```

Zielbetriebssystem.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS. |
| `LINUX` | Linux. |
| `WINDOWS` | Windows. |
| `WEB` | Browser (WebAssembly). |
| `ANDROID` | Android. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetTriple.Os[] values()` | – | – | – | – |
| `static TargetTriple.Os valueOf(String name)` | – | `name` | – | – |

## `TbxGlossary`

```text
final record TbxGlossary
```

Terminologiedatenbank im TBX-Basic-Format (ISO 30042, `termEntry`/`langSet`/`tig`) für den `GlossaryVerifier` (`#2640`). Gelesen werden `term`, `descrip` und die `termNote`-Typen `administrativeStatus`/`normativeAuthorization`, `grammaticalGender`, `grammaticalNumber` und `partOfSpeech`. DTD und externe Entities werden nicht aufgelöst. Ein `tig` mit `grammaticalNumber=plural` nennt die Pluralform des unmittelbar vorangehenden Singular-`tig` desselben `langSet`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<TbxGlossary.Entry>` | Begriffseinträge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TbxGlossary(List<TbxGlossary.Entry> entries)` | – | `entries` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TbxGlossary load(Path file)` | Lädt eine TBX-Datei. | `file`: Datei | Glossar | `IOException`: bei Lesefehlern oder ungültigem XML |
| `static TbxGlossary parse(InputStream in)` | Liest TBX aus einem Stream. | `in`: Quelle | Glossar | `IOException`: bei ungültigem XML oder ohne `termEntry`-fähige Wurzel |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TbxGlossary.Entry> entries()` | – | – | – | – |

## `TbxGlossary.Entry`

```text
static final record TbxGlossary.Entry
```

Ein `termEntry`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung oder leerer Text |
| `description` | `String` | erster `descrip`-Text oder leerer Text |
| `languages` | `List<TbxGlossary.LangSet>` | Sprachblöcke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String id, String description, List<TbxGlossary.LangSet> languages)` | – | `id`<br>`description`<br>`languages` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `List<TbxGlossary.LangSet> languages()` | – | – | – | – |

## `TbxGlossary.LangSet`

```text
static final record TbxGlossary.LangSet
```

Benennungen einer Sprache.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | Sprachcode |
| `terms` | `List<TbxGlossary.Term>` | Benennungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LangSet(String language, List<TbxGlossary.Term> terms)` | – | `language`<br>`terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `List<TbxGlossary.Term> terms()` | – | – | – | – |

## `TbxGlossary.Term`

```text
static final record TbxGlossary.Term
```

Eine Benennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Benennung in Grundform |
| `plural` | `String` | Pluralform oder `null` |
| `gender` | `String` | `masculine`, `feminine`, `neuter` oder `null` |
| `partOfSpeech` | `String` | Wortart oder `null` |
| `forbidden` | `boolean` | `true` bei Status „deprecated“, „superseded“, „notRecommended“ oder „forbidden“ |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Term(String text, String plural, String gender, String partOfSpeech, boolean forbidden)` | – | `text`<br>`plural`<br>`gender`<br>`partOfSpeech`<br>`forbidden` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `String plural()` | – | – | – | – |
| `String gender()` | – | – | – | – |
| `String partOfSpeech()` | – | – | – | – |
| `boolean forbidden()` | – | – | – | – |

## `TeaVmReflectionScanner`

```text
final class TeaVmReflectionScanner
```

Ermittelt per Bytecode-Analyse die von Gson und `Class.forName` benötigten Klassen (`#5469`). Erfasst werden Klassenkonstanten vor `Gson.fromJson`, Typargumente von `TypeToken`-Unterklassen, eine Ebene von Hilfsmethoden mit `Class`-Parameter und String-Konstanten vor `Class.forName`; danach transitiv alle Feldtypen. Nicht auflösbare Aufrufstellen werden gemeldet. `scanEngineJson` liefert die im Web-Build erprobte Liste.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TeaVmReflectionScanner.Report scanEngine(Map<String, byte[]> extra)` | Analysiert den Produktionscode der Engine und zusätzliche Klassen. | `extra`: zusätzlicher Bytecode je binärem Namen, z. B. aus Java-Blöcken | Bericht | `IOException`: bei Lesefehlern |
| `static TeaVmReflectionScanner.Report scanEngineJson(Map<String, byte[]> extra)` | Wie `scanEngine(Map)`, aber nur mit den per Gson deserialisierten Typen samt Feldtypen (ohne `Class.forName`-Wurzeln): die Keep-Liste für die Projekt-JSON-Typen des Web-Builds. | `extra`: zusätzlicher Bytecode je binärem Namen | Bericht | `IOException`: bei Lesefehlern |
| `static TeaVmReflectionScanner.Report scan(Map<String, byte[]> bytecode, ClassLoader loader)` | Analysiert die übergebenen Klassen. | `bytecode`: Bytecode je binärem Namen<br>`loader`: Loader, der die gefundenen Typen für die Feldanalyse auflöst | Bericht | `IOException`: bei ungültigem Bytecode |
| `static void write(TeaVmReflectionScanner.Report report, Path file)` | Schreibt die Keep-Konfiguration. | `report`: Ergebnis<br>`file`: Zieldatei | – | `IOException`: bei Schreibfehlern |

## `TeaVmReflectionScanner.Report`

```text
static final record TeaVmReflectionScanner.Report
```

Ergebnis einer Analyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `classes` | `SortedSet<String>` | zu erhaltende Klassen (binäre Namen) |
| `unresolved` | `SortedSet<String>` | Methoden mit `fromJson`, deren Zieltyp nicht bestimmt werden konnte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(SortedSet<String> classes, SortedSet<String> unresolved)` | – | `classes`<br>`unresolved` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toKeepConfig()` | Keep-Konfiguration als JSON. | – | JSON mit `preservedClasses` und `unresolved` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SortedSet<String> classes()` | – | – | – | – |
| `SortedSet<String> unresolved()` | – | – | – | – |

## `TelemetryCorrelator`

```text
final class TelemetryCorrelator
```

Korreliert Frame-Spikes mit Ereignissen auf gemeinsamer Mikrosekunden-Zeitachse (`#1348`). Ein Frame über dem Schwellwert wird dem zeitlich nächsten Ereignis (Szenenwechsel, Asset-Upload, GC-Pause, Label-Wechsel) im Toleranzfenster zugeordnet; ohne Treffer bleibt die Zuordnung leer.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TelemetryCorrelator.Correlation> correlate(List<TelemetryCorrelator.FrameSample> frames, List<TelemetryCorrelator.Event> events, double spikeMillis, long windowMicros)` | Ordnet jeden Frame über dem Schwellwert dem nächsten Ereignis innerhalb des Fensters zu. | `frames`: Frame-Messungen, aufsteigend nach Zeit<br>`events`: Ereignisse, beliebige Reihenfolge<br>`spikeMillis`: Schwellwert in Millisekunden<br>`windowMicros`: maximale Entfernung zwischen Frame und Ereignis in Mikrosekunden | Zuordnungen je Spike in Frame-Reihenfolge | – |

## `TelemetryCorrelator.Correlation`

```text
static final record TelemetryCorrelator.Correlation
```

Zuordnung eines Spikes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frame` | `TelemetryCorrelator.FrameSample` | der Spike-Frame |
| `cause` | `TelemetryCorrelator.Event` | nächstes Ereignis im Fenster, `null` wenn keines zugeordnet werden konnte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Correlation(TelemetryCorrelator.FrameSample frame, TelemetryCorrelator.Event cause)` | – | `frame`<br>`cause` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TelemetryCorrelator.FrameSample frame()` | – | – | – | – |
| `TelemetryCorrelator.Event cause()` | – | – | – | – |

## `TelemetryCorrelator.Event`

```text
static final record TelemetryCorrelator.Event
```

Ereignis auf der Zeitachse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeMicros` | `long` | Zeitpunkt in Mikrosekunden |
| `kind` | `String` | Art, z. B. `scene`, `asset-upload`, `gc`, `label` |
| `detail` | `String` | Detail, z. B. Szenen- oder Assetname |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(long timeMicros, String kind, String detail)` | Prüft die Pflichtfelder. | `timeMicros`<br>`kind`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long timeMicros()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `TelemetryCorrelator.FrameSample`

```text
static final record TelemetryCorrelator.FrameSample
```

Frame-Messung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeMicros` | `long` | Zeitpunkt des Frame-Endes in Mikrosekunden |
| `frameMillis` | `double` | Frame-Zeit in Millisekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameSample(long timeMicros, double frameMillis)` | – | `timeMicros`<br>`frameMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long timeMicros()` | – | – | – | – |
| `double frameMillis()` | – | – | – | – |

## `TemplateBotRunner`

```text
final class TemplateBotRunner
```

Deterministische Headless-Playthrough-Engine für Vorlagen (`#3023`). Ein skriptgesteuerter Bot wählt mit festem `SeededRandom`-Seed in jedem 60-Hz-Tick eine Aktion – Bewegung (über die Input-Map des Manifests), Kampf, Kartenwahl, Dialog/Menüwahl im `ScriptRuntime` oder einen Genre-Modul-Befehl – und führt anschließend alle aktiven Genre-Module (`GenreSubsystemRegistry`) sowie die Skriptzeit um einen festen Schritt weiter. Nach jedem Tick fließt ein kanonischer Zustandsdatensatz in eine fortlaufende SHA-256-Prüfsumme; gleicher Seed ergibt bitidentische Prüfsummen. Nicht-primitive Skriptvariablen (Java-Objekte aus `@->{ }<<`-Blöcken) gehen nur mit ihrem Klassennamen in die Prüfsumme ein, da ihre `toString()`-Darstellung Identitäts-Hashes enthalten kann.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TICK_SECONDS` | `double` | `0.016666666666666666` | Fester Simulationsschritt in Sekunden (60 Hz). |
| `CHECKPOINT_INTERVAL` | `int` | `500` | Abstand der Zwischen-Prüfsummen in Ticks. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemplateBotRunner()` | Erzeugt einen Runner. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TemplateBotRunner.BotRun run(Path templateDir, TemplateManifest manifest)` | Führt einen Lauf mit dem Bot-Profil des Manifests aus. | `templateDir`: Vorlagen-Wurzel<br>`manifest`: validiertes Manifest | Ergebnis | – |
| `TemplateBotRunner.BotRun run(Path templateDir, TemplateManifest manifest, long seed, int ticks)` | Führt einen deterministischen Bot-Lauf aus. | `templateDir`: Vorlagen-Wurzel (mit `project.vjava.json`)<br>`manifest`: validiertes Manifest<br>`seed`: PRNG-Seed<br>`ticks`: Anzahl Ticks (`> 0`) | Ergebnis mit Prüfsummen | – |

## `TemplateBotRunner.BotAction`

```text
static final enum TemplateBotRunner.BotAction
```

Aktionskategorie des Bots.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Bewegungseingabe über `move_*`-Aktionen der Input-Map. |
| `COMBAT` | Kampfaktion (Grid-/Party-Modul oder eingebautes Duell). |
| `CARDS` | Kartenwahl im Deckbuilding-Modul. |
| `DIALOGUE` | Dialog fortsetzen bzw. Menüoption wählen. |
| `GENRE` | Sonstiger Befehl eines aktiven Genre-Moduls. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TemplateBotRunner.BotAction[] values()` | – | – | – | – |
| `static TemplateBotRunner.BotAction valueOf(String name)` | – | `name` | – | – |

## `TemplateBotRunner.BotRun`

```text
static final record TemplateBotRunner.BotRun
```

Ergebnis eines Bot-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `templateId` | `String` | Vorlagen-ID |
| `seed` | `long` | verwendeter Seed |
| `ticks` | `int` | simulierte Ticks |
| `finalChecksum` | `String` | SHA-256 über alle Tick-Zustände (hexadezimal) |
| `checkpoints` | `List<String>` | Zwischen-Prüfsummen alle `CHECKPOINT_INTERVAL` Ticks |
| `actionCounts` | `SortedMap<String, Integer>` | Anzahl ausgeführter Aktionen je Kategorie |
| `dialogueSteps` | `int` | fortgesetzte Dialogzeilen |
| `choicesTaken` | `int` | gewählte Menüoptionen |
| `scriptRestarts` | `int` | Neustarts nach Skriptende |
| `errors` | `List<String>` | aufgetretene Laufzeitfehler (leer = sauber) |
| `finalState` | `SortedMap<String, String>` | kanonischer Endzustand |
| `variables` | `SortedMap<String, Object>` | primitive Skriptvariablen am Ende (Zahlen, Strings, Booleans; ohne `null`) |
| `scriptPosition` | `SaveSlotData.SavedScriptPosition` | gespeicherte Skriptposition am Ende (`null`, falls kein Skript lief) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BotRun(String templateId, long seed, int ticks, String finalChecksum, List<String> checkpoints, SortedMap<String, Integer> actionCounts, int dialogueSteps, int choicesTaken, int scriptRestarts, List<String> errors, SortedMap<String, String> finalState, SortedMap<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition)` | Kopiert alle Sammlungen unveränderlich. | `templateId`<br>`seed`<br>`ticks`<br>`finalChecksum`<br>`checkpoints`<br>`actionCounts`<br>`dialogueSteps`<br>`choicesTaken`<br>`scriptRestarts`<br>`errors`<br>`finalState`<br>`variables`<br>`scriptPosition` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String templateId()` | – | – | – | – |
| `long seed()` | – | – | – | – |
| `int ticks()` | – | – | – | – |
| `String finalChecksum()` | – | – | – | – |
| `List<String> checkpoints()` | – | – | – | – |
| `SortedMap<String, Integer> actionCounts()` | – | – | – | – |
| `int dialogueSteps()` | – | – | – | – |
| `int choicesTaken()` | – | – | – | – |
| `int scriptRestarts()` | – | – | – | – |
| `List<String> errors()` | – | – | – | – |
| `SortedMap<String, String> finalState()` | – | – | – | – |
| `SortedMap<String, Object> variables()` | – | – | – | – |
| `SaveSlotData.SavedScriptPosition scriptPosition()` | – | – | – | – |

## `TemplateEcosystemServices`

```text
final class TemplateEcosystemServices
```

Community template validator CLI report, HTML team showcase dashboard exporter, Studio Hub static changelog/explorer helpers, and procedural demo WAV sound kit (`#0881`, `#0896`, `#0907`, `#0911`, `#0916`, `#0931`, `#0933`).

## `TemplateEcosystemServices.CommunityTemplateValidator`

```text
static final class TemplateEcosystemServices.CommunityTemplateValidator
```

Validates starter and community templates strictly for zero lint issues, valid descriptor, and 100% asset completeness (`#0881`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CommunityTemplateValidator()` | Creates a `CommunityTemplateValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TemplateEcosystemServices.TemplateValidationReport validateTemplate(Path templateDir)` | Validates `templateDir` and returns structured JSON/plaintext report (`#0881`). | `templateDir`: template project directory | immutable `TemplateValidationReport` | `IOException`: if scanning or reading files fails |

## `TemplateEcosystemServices.EngineShowcaseReportExporter`

```text
static final class TemplateEcosystemServices.EngineShowcaseReportExporter
```

Generates a single-file HTML showcase dashboard combining metrics, linter health, and word counts for teams (`#0907`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineShowcaseReportExporter()` | Creates an `EngineShowcaseReportExporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path exportHtmlDashboard(Path outputHtml, String projectTitle, int lintErrors, int totalWords, double avgFrameMs)` | Renders standalone HTML dashboard and writes it to `outputHtml` (`#0907`). | `outputHtml`: target HTML file under `build/reports/`<br>`projectTitle`: project display name<br>`lintErrors`: linter error count<br>`totalWords`: dialogue word count<br>`avgFrameMs`: measured average frame time in ms | normalized written HTML path | `IOException`: if writing fails |

## `TemplateEcosystemServices.ProceduralDemoSoundKit`

```text
static final class TemplateEcosystemServices.ProceduralDemoSoundKit
```

Synthesizes crisp 16-bit PCM WAV UI click, save chime, and victory fanfare samples via `AudioDecoder` (`#0896`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProceduralDemoSoundKit()` | Creates a `ProceduralDemoSoundKit`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Path> generateSoundKit(Path assetsAudioDir)` | Generates harmonic click, save-chime, and goal-fanfare WAV files under `assetsDir` (`#0896`). | `assetsAudioDir`: target directory | list of generated WAV file paths | `IOException`: if WAV encoding/writing fails |

## `TemplateEcosystemServices.StudioHubExtras`

```text
static final class TemplateEcosystemServices.StudioHubExtras
```

Offline Studio Hub changelog news, OS explorer launcher without shell injection, and smart demo fallback resolver (`#0911`, `#0916`, `#0931`, `#0933`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioHubExtras()` | Creates a `StudioHubExtras`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> getOfflineChangelogHighlights()` | Returns static offline release highlights for installed `EngineVersion` (`#0916`). | – | immutable list of release highlight strings | – |
| `static List<String> buildSafeOpenExplorerCommand(Path projectDir, String osName, boolean headless)` | Builds safe argument list for opening a project folder in OS file explorer without shell invocation (returns empty when running headless) (`#0933`). | `projectDir`: validated directory<br>`osName`: OS name<br>`headless`: true when headless tests run | safe command token list or empty when headless | – |
| `static Path resolveInitialOrFallbackProject(Path explicitDir, Path defaultDemo)` | Resolves effective startup project directory falling back from explicit CLI path to `demo/project`, or signalling Studio Hub New-Project creation when absent (`#0931`). | `explicitDir`: optional explicit path<br>`defaultDemo`: default demo path | resolved existing project path, or `null` to open Hub wizard | – |

## `TemplateEcosystemServices.TemplateValidationReport`

```text
static final record TemplateEcosystemServices.TemplateValidationReport
```

Report produced by `CommunityTemplateValidator#validateTemplate(Path)` (`#0881`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `templateDir` | `String` | validated template root directory |
| `passed` | `boolean` | `true` when zero lint errors, zero warnings, and clean assets |
| `lintErrors` | `int` | linter error count |
| `lintWarnings` | `int` | linter warning count |
| `missingAssets` | `int` | missing asset paths count |
| `summaryLines` | `List<String>` | diagnostic detail lines |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemplateValidationReport(String templateDir, boolean passed, int lintErrors, int lintWarnings, int missingAssets, List<String> summaryLines)` | – | `templateDir`<br>`passed`<br>`lintErrors`<br>`lintWarnings`<br>`missingAssets`<br>`summaryLines` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toJson()` | Formats validation report as machine-readable JSON (`#0881`). | – | JSON report string | – |
| `String toPlainText()` | Formats validation report as concise plaintext summary (`#0881`). | – | plaintext report string | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String templateDir()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `int lintErrors()` | – | – | – | – |
| `int lintWarnings()` | – | – | – | – |
| `int missingAssets()` | – | – | – | – |
| `List<String> summaryLines()` | – | – | – | – |
