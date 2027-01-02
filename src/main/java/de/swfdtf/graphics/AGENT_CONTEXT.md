# Package `de.swfdtf.graphics` — AGENT_CONTEXT

## Zweck des Pakets
LWJGL-3 / OpenGL-3.3-Core-Grafik-, Animations-, Transitions-, Partikel-, Video- und Textsubsystem von KAGAYAKI (Meilensteine M1–M3, M5 & M6, vollständig ohne `java.awt`): Dual-Window- und Standalone-GLFW-Verwaltung mit gemeinsamen OpenGL-Objekt-Namespaces (`WindowManager`, `GlfwWindow`), Z-sortierter Szenengraph (`SceneGraph`, `SceneLayer`, `SceneNode`, `SpriteNode`, `LayeredImage`, `CustomDisplayable`) mit 8 Standard-Ebenen (`-100` bis `1000`), High-Level-Bühnensteuerung (`SceneController` inklusive `StageEntry`/`StageSnapshot` für Skript-Laufzeit und Rollback sowie `LayeredImage`-Anbindung), Offscreen-Framebuffer (`Framebuffer`), GLSL-Shader-Compiler (`ShaderProgram`), das einheitliche Pipeline-Interface `IRenderPipeline` mit `RenderPipeline2D` (Premultiplied Alpha, `ColorMatrix4f`, SDF-Rounded-Rectangles, Pivot-Rotation, Letterbox-Blit) und `RenderPipeline3DStub`, reine STB-Bild-/Texturverwaltung (`Texture`, `TextureManager`, `NineSliceDrawable`), Rich-Text-, Typografie-, Furigana- und Typewriter-Engine (`TextTagParser`, `FontAtlas`, `FontManager`, `StyledTextLayout`), deklarative ATL-Animationen (`ATLTransform`, `AnimationEngine`), GPU-Dual-FBO-Szenenübergänge (`Transition`, `TransitionManager`), prozedurales 2D-Partikelsystem (`ParticleSystem`) sowie Video-Playback (`VideoPlayer`, `MovieSprite`).

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.math` (`ColorMatrix4f`, `Easing`, `Rect2f`, `ScreenShake`, `Transform2D`, `Vec2f`)
- `de.swfdtf.core` (`EngineLogger` in `WindowManager`, `RenderPipeline3DStub`, `TextureManager`, `SceneController`, `VideoPlayer`; P0-Welle 19: `JobSystem` in `PoseBuffer`/`AnimGraphRuntime`)
- `de.swfdtf.parser` (`VJavaAst` in `ATLTransform`, `LayeredImage`, `SceneController`; `ConditionEvaluator` in `LayeredImage`)
- `de.swfdtf.state` (`StateStore`, `PersistentAccess` in `LayeredImage`, `SceneController`)
- `de.swfdtf.audio` (`LipSyncAnalyzer` in `LayeredImage`; `AudioEngine` in `Scene3DAnimationAndPhysicsServices`)
- `de.swfdtf.vfx` (`ParticleDevice`, `WaterCausticsPass`, `VolumetricLight2D` in den VFX-GL-Klassen)
- Externe Bibliotheken: `org.lwjgl.glfw.*`, `org.lwjgl.opengl.*`, `org.lwjgl.vulkan.*`, `org.lwjgl.util.shaderc.*`, `org.lwjgl.stb.*` (`STBImage`, `STBImageWrite`, `STBTruetype`, `STBTTFontinfo`), `org.lwjgl.system.*`, `org.joml.Matrix4f`.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `BezierPathTextLayout` | `final class` | `#2716`: Zeichenplätze auf einer Bézier-Kurve. |
| `ExposureMonitor` | `final class` | `#1778`: Falschfarben-Belichtung, IRE-Histogramm und Clipping strikt über `1.0` (CPU-Kern, ohne Overlay). |
| `MeasureTape3D` | `final class` | `#1779`: Messband und Winkelmesser über OBB-Raycast (CPU-Kern, ohne Viewport-Overlay). |
| `TexelDensityChecker` | `final class` | `#1780`: Texel-Dichte mit Grenzen 128 und 1024 px/m (CPU-Kern, ohne Material-Verdrahtung). |
| `PhotoModeController` | `final class` | `#1781`: Fotomodus über die echte `GameClock`, Orbit-Grenzen, Vollauflösungs-Export ohne HUD (CPU-Kern). |
| `BookPageCurl3D` | `final class` | `#1782`: isometrische Buchseiten-Biegung, Bogenlänge gleich Seitenbreite (CPU-Modell, ohne GLSL-Shader). |
| `RippleRingField` | `final class` | `#1783`: Ringe mit linearem Radius, `(1-t/T)^2`-Stärke, Gradientensumme (CPU-Modell, ohne Normalmap-Anbindung). |
| `RoofOcclusionMap` | `final class` | `#1794`: Dachhöhenkarte mit NEAREST-Abfrage und Verwerfungsprüfung (CPU-Modell, ohne GPU-Textur). |
| `ObliqueNearPlane` | `final class` | `#1795`: Lengyel-schräge Nahebene für Portale, nur die dritte Projektionszeile ändert sich (CPU-Kern). |
| `DichromacySimulation` | `final class` | `#1796`: Protanopie, Deuteranopie, Tritanopie nach Machado 2009 im linearen RGB (CPU-Kern, keine Brettel-Halbebenen). |
| `LensDropController` | `final class` | `#1797`: Linsentropfen mit Spawn-Sperre unter Dach und 2-s-Ausblendung (CPU-Modell, ohne Shader). |
| `ShadowCatcherAlpha` | `final class` | `#1798`: Schatten-Catcher-Alpha, AO mit endlichem Radius (CPU-Kern, ohne Renderpass). |
| `CameraAnimationGltf` (+ `Key`, `Track`) | `final class` | `#1800`: glTF-Kamera-Export und Import mit Elternknoten-Auswertung, ohne animiertes FOV. |
| `GlParticleDevice` | `final class` | GL-4.1-Gerät (Transform-Feedback, indirekter Draw) für `vfx.GpuEmitterExecutor`/`GpuParticleSimulator` (`#1441`, `#4842`). |
| `GlWaterCausticsRenderer` | `final class` | Fragment-Shader zu `vfx.WaterCausticsPass`; `render(int framebuffer)` (`#1443`). |
| `GlVolumetricLightRenderer` | `final class` | Fragment-Shader zu `vfx.VolumetricLight2D`; `render(int framebuffer)` (`#1448`). |
| `AreaLight2D` (+ `Segment`, `Rect`) | `final class` | `#1452`: analytische Segment-/Kapsel-/Rechtecklichter (geschlossener Diffusanteil, Specular per repräsentativem Punkt), `FRAGMENT_GLSL`. |
| `ParallaxHeightShadow` | `final class` | `#1453`: Relief-Selbstschatten per Raymarch über optionale `_h.png`-Höhenkarten (`load`, `visibility`, `FRAGMENT_GLSL`). |
| `SelectiveEmissionPass` | `final class` | `#1455`: Bloom nur aus dem MRT-Emissionskanal (`composite`, `BLUR_FRAGMENT_GLSL`, `COMPOSITE_FRAGMENT_GLSL`). |
| `SunShadow2D` (+ `Occluder`) | `final class` | `#1456`: gerichtete Schatten mit weltfest gerasterten Ortho-Kaskaden (`render`, `visibility`, `FRAGMENT_GLSL`). |
| `LightGrid2D` (+ `GlPass`) | `final class` | `#1457`: 16×16-Kacheln für bis zu 1024 Lichter, CPU-Binning, GL-4.1-Light-Pass über 2D-Datentexturen (ohne Compute, ES-300-übersetzbar). |
| `WrapLight2D` | `final class` | `#1458`: Wrapped-Diffuse mit Durchlicht über Dickenmaske (`shade`, `FRAGMENT_GLSL`). |
| `EnvProbe2D` (+ `Emitter`) | `final class` | `#1459`: 2D-Panorama-Proben und positionsabhängige Metallreflexion (`capture`, `reflect`, `FRAGMENT_GLSL`). |
| `HeightToNormalPass` (+ `Kernel`) | `final class` | `#1460`: Sobel-/Scharr-Normal-Maps aus Höhenkarten im Sprite-Tangent-Space (`generate`, `FRAGMENT_GLSL`). |
| `VfxGlSupport` | `final class` (paketintern) | Shader-/Textur-Hilfen der VFX-GL-Klassen. |
| `ClothCape3D` (+ `Capsule`, `WindField`) | `final class` | `#1724`: 3D-Verlet-Umhang mit Windfeld und dreiecksdichter Kapsel-Kollision; `step`/`stepAsync`. |
| `RibbonTrail3D` (+ `Section`) | `final class` | `#1725`: Catmull-Rom-Trail, kamera-/fest orientiert, Taper und UV-Scroll. |
| `GrassBendMap` | `final class` | `#1726`: gedämpfte Biegekarte. |
| `GrassFieldPass` | `final class` | `#1726`: instanziertes Gras. |
| `GerstnerOcean` (+ `Wave`) | `final class` | `#1727`: Gerstner-Wellen CPU/Shader identisch, Jacobi-Schaum. |
| `StateDrivenCamera` | `final class` | `#1728`: VirtualCamera und Blend-Profil je FSM-Zustand. |
| `DollyTrack` (+ `Waypoint`, `LookKey`) | `final class` | `#1729`: Tempokurven, Roll, gewichtete Blickziele. |
| `AnamorphicBokehPass` | `final class` | `#1730`: ovales Bokeh mit `squeezeRatio`. |
| `PidResolutionController` | `final class` | `#1731`: PID-Renderskalierung 65-100 %. |
| `DrsRenderTarget` | `final class` | `#1731`: Szenenziel, UI nativ. |
| `CasSharpenPass` | `final class` | `#1732`: halo-freies kontrastadaptives Schärfen. |
| `FootprintTrail` | `final class` | `#1733`: Fußspuren (Höhe und Normalen) im Ringpuffer. |
| `MeshletMesh` (+ `Meshlet`) | `final class` | `#1734`: 64-Vertex-Meshlets mit Normalenkegel-Culling. |
| `VertexBaker` (+ `Baked`) | `final class` | `#1735`: Vertex-AO und Krümmung. |
| `MultiViewRenderer` (+ `Viewport`) | `final class` | `#1736`: bis 4 Kameras, geteilter Schattenatlas. |
| `DepthNormalOutlinePass` | `final class` | `#1737`: Sobel-Umrisslinien 1-3 px. |
| `TonalArtHatchPass` | `final class` | `#1738`: Schraffur mit 6 Tonal-Art-Maps. |
| `RenderMode` | `enum` | Definiert den aktiven Render-Backend-Modus (`MODE_2D`, `MODE_3D`) inklusive String-Parser `fromString`. |
| `IRenderPipeline` | `interface` | Einheitlicher Render-Pipeline-Vertrag (`init`, `beginFrame`, `renderSceneGraph`, `endFrame`, `getMode`, `dispose`) zur Abstraktion von 2D- und 3D-Backends. |
| `RenderPipeline2D` | `final class` | Produktive OpenGL-3.3-Core-2D-Pipeline mit `1920×1080`-Offscreen-FBO, Premultiplied-Alpha-Blending, `ColorMatrix4f`, SDF-Rounded-Rectangles, Pivot-Rotation, Custom-Render-Kontext und Letterbox-/Pillarbox-Blit. 3D-Kulisse: `RenderPipeline2D.Backdrop` über `setBackdrop`; solange aktiv, entfallen die Hintergrundebenen. Batching (`#1831`): innerhalb von `batch(...)` (Szenengraph, `ScreenManager.render`) instanziert gezeichnet, 8 Texturplätze, Beschnitt je Quad; ausgegeben wird bei Wechsel von Projektion, Blend-Modus, Farbmatrix oder vollen Plätzen. Wer dort selbst GL aufruft (Zeichnen, Zielwechsel, Textur ändern/löschen), ruft vorher `RenderPipeline2D.flushPendingQuads()`. |
| `RenderPipeline3DStub` | `final class` | Architektonischer 3D-Bühnen-Stub mit Perspektiv-Projektion (`FOV = 75°`, `Z_NEAR = 100`, `Z_FAR = 100000`), LookAt-Kamera und kontrolliertem Warning-Logging. |
| `SceneGraph` | `final class` | Wurzel-Szenengraph mit 8 vorregistrierten Z-Order-Ebenen (`-100` bis `1000`), aktivem `ScreenShake` und normalisierten Mauskoordinaten für 2.5D-Parallax. |
| `SceneLayer` | `final class` | Benannte, Z-sortierte Ebene im `SceneGraph` mit Sichtbarkeit, Parallax-Faktor, Tag-/ID-Suche und stabiler Z-Sortierung der Knoten. |
| `SceneNode` | `class` | Hierarchischer Szenengraph-Knoten für texturierte Sprites, SDF-Rechtecke (mit Eckenradius und Rahmen), Container-Vererbung sowie `shouldDrawStandardQuad`/`onCustomRender`-Hooks. |
| `SpriteNode` | `class` | VN-Sprite-Knoten (`extends SceneNode`) mit `imageTag`/`attributes`/`assetPath`-Metadaten sowie nativer Unterstützung für `Texture`, `NineSliceDrawable` und `CustomDisplayable`. |
| `LayeredImage` | `class` | Mehrstufiges Composite-Sprite (`implements CustomDisplayable`) aus `VJavaAst.LayeredImageDef` oder `Builder` mit `always`-, `group`- (inkl. `0.20s`-Crossfade und `LipSyncAnalyzer`-Mundformen) und `if`-Ebenen. |
| `LayeredImage.LayerRenderInfo` & `Builder` | `record` / `final class` | Render-Snapshot einer einzelnen aktiven Ebene (`assetPath`, `alpha`) sowie Fluent-Builder zur programmatischen `LayeredImage`-Erstellung. |
| `SceneController` | `final class` | High-Level-Bühnensteuerung (`scene` in `@->{ ... }<<`) für tag-basiertes `setScene`, `showSprite` (mit Positions-/Transform-Erhalt und `LayeredImage`-Erstellung/-Aktualisierung), `hideSprite`, `update(dt)`, Bild-/Transform-/`LayeredImage`-Registry sowie sofortige Asset-Aktualisierung nach Mod-Overlay-Wechsel (`refreshActiveAssets`, `getEffectiveBackgroundPath`, `#5844`). |
| `SceneController.StageEntry` & `StageSnapshot` | `record` | Unveränderliche Schnappschüsse einzelner Bühnen-Sprites und des gesamten Bühnenzustands (Hintergrund + aktive Sprites) für deterministisches M4-Rollback und Save/Load. |
| `CustomDisplayable` | `interface` | Erweiterbarer Vertrag (`update`, `render`, `getPreferredWidth`, `getPreferredHeight`) für prozedurale Grafik, Partikel oder Live-Gauges in Java oder `.vjava`-`@->{ ... }<<`-Blöcken. |
| `Texture` | `final class` | OpenGL-2D-Textur-Handle im Premultiplied-`RGBA8`-Format (`GL_LINEAR`, `GL_CLAMP_TO_EDGE`) inklusive CPU-Premultiplication (`premultiplyRgba`) und Fallback-Markierung. |
| `TextureManager` | `final class` | Reiner `STBImage`/`STBImageWrite`-Textur-Loader, kanonischer Pfad-Cache, PNG-Exporter (`writePng`), Pfad-Overlay-Auflösung/Cache-Invalidierung (`resolveAssetPath`, `invalidateOverlayCache`, `#5844`) und prozeduraler Magenta/Dunkelviolett-Schraffur-Fallback bei fehlenden/defekten Assets. |
| `NineSliceDrawable` | `final class` | 9-Slice-Panel-Renderer (`SliceQuad`) für skalierbare Dialogboxen/UI-Rahmen mit proportionalem Clamping bei kleinen Zielgrößen und Pivot-Rotation. |
| `ShaderProgram` | `final class` | GLSL-Shader-Compiler/-Linker für OpenGL 3.3 Core mit Uniform-Location-Caching und Typ-Helfern (`mat4`, `vec4`, `vec2`, `float`, `int`). |
| `Framebuffer` | `final class` | Offscreen-OpenGL-FBO mit `RGBA8`-Farbtextur (`GL_LINEAR`, `GL_CLAMP_TO_EDGE`), Resize-Support und Top-to-Bottom-RGBA-Readback (`readPixelsRgba`). |
| `GlfwWindow` | `final class` | Objektorientierter Wrapper um ein natives GLFW-Fenster inklusive OpenGL-3.3-Core-Kontext, HiDPI-Framebuffer-Tracking und per-Window-`GLCapabilities`. |
| `WindowManager` | `final class` | Verwaltet den GLFW-Lebenszyklus und erzeugt entweder Dual-Windows (Studio A + Game B mit geteiltem Objekt-Namespace) oder ein einzelnes Standalone-Fenster. |
| `TextTagParser` | `final class` | Parser für VN-Rich-Text mit `[var]`-Interpolation, `[[`/`{{`-Escaping, Formatierungs-/Metrik-Tags, Flow-Cues (`CueKind`), Furigana (`RubyPair`), Inline-Bildern (`InlineImageSpan`), Hyperlinks und Echtzeit-Effekten (`wave`, `jitter`/`shake`, `gradient`). |
| `FontAtlas` | `final class` | Dynamischer Premultiplied-`RGBA8`-Glyphenatlas auf Basis von `STBTruetype` mit integriertem prozeduralen CPU-Bitmap-Fallback (inkl. Umlauten) für Headless/fehlende Fonts. |
| `FontManager` | `final class` | Zentrale Font-Registry und `FontAtlas`-Cache mit In-Memory-/Datei-/Ressourcen-/System-Font-Auflösung sowie globalen Barrierefreiheits-Einstellungen (`dyslexiaFriendlyMode`, `globalTextScale`, `setReadingTypography` für Zeichen-/Wortabstand und Mindestzeilenhöhe, `#1835`). |
| `TextPerfStats` (+ `Frame`) | `final class` / `record` | `#2757`: Messwerte der Text-Pipeline. |
| `TextStylePreset` (+ `Shadow`) | `record` | `#2671`: `textstyle`-Block. |
| `FontPack` | `final class` | `#2721`: vorgebackene Atlanten (`.msdfpack`). |
| `GraphemeBoundaries` | `final class` | Cluster-Grenzen; der Web-Build hat eine eigene Fassung. |
| `VerticalTextRenderer` (+ `Role`, `Glyph`, `Layout`) | `final class` / `enum` / `record` | `#2700`: senkrechter Satz mit Lesehilfen. |
| `StyledTextLayout` | `final class` | Wortumbruch-, Metrik-, Furigana-, Hyperlink-Hitbox- und Animations-Renderer (`GlyphQuad`, `LineDecoration`, `RubyLayout`, `InlineImageLayout`, `HyperlinkHitbox`, `TextLine`) inklusive `TypewriterController`. Text mit RTL-Zeichen wird geformt und je Zeile nach UAX #9 umgeordnet (`#1883`; Zeilen mit Furigana bleiben in logischer Reihenfolge). |
| `RaggednessAnalyzer` | `final class` | `#2718`: Flattersatz, Witwen und Schusterjungen eines Absatzes. |
| `ScriptTypographyProfile` | `record` | `#2759`: Zeilenhöhe und Laufweite je Schriftsystem. |
| `OptimalParagraphBreaker` | `final class` | `#2654`, `#2665`: Knuth-Plass-Umbruch und Blocksatz, noch nicht im Renderer. |
| `WordBreaks` | `final class` (paketintern) | `#2629`: UAX-#14-Umbrüche im Wort für `StyledTextLayout`, im Web-Build ersetzt. |
| `BiDiRtlTextEngine` (+ `Line`) | `final class` / `record` | Arabische Formung, Umbruch, UAX-#9-Umordnung; von `StyledTextLayout` benutzt (`#1883`). |
| `ATLTransform` | `final class` | Deklarative ATL-Transformations-Timeline (`fromAst`, `Builder`) mit `set`, `linear`/`ease*`/`cubicBezier`-Interpolation, `pause`, `repeat`, `parallel`, `block`, `choice`, `crop` und `matrixcolor`-Ausdrücken gegen `Transform2D`. |
| `AnimationEngine` | `final class` | Zentraler Timeline-Manager für aktive, per String-ID an `SceneNode`s gebundene `ATLTransform`-Animationen inklusive Abschluss-Callbacks. |
| `Transition` | `final class` | Unveränderlicher Deskriptor für 20 Szenenübergangsarten (`Kind`: `DISSOLVE`, `FADE`, `PIXELLATE`, `MOVE`, `EASE`, `WIPE_*`, `SLIDE_*`, `PUSH_*`, `IRIS_*`, `BLINDS`, `SQUARES`, `IMAGE_DISSOLVE`, `MULTIPLE`) inklusive `Transition.parse(String)`. |
| `TransitionManager` | `final class` | Headless-fähige Transitions-Timeline-State-Machine und OpenGL-3.3-Core-Dual-FBO-Shader-Compositor (`captureFromFbo`, `renderComposite`) inklusive `MULTIPLE`-Sequenzierung. |
| `ParticleSystem` | `final class` | GPU-batchbares und headless simulierbares 2D-Partikel- und Wettersystem (`implements CustomDisplayable`) mit `Particle`, `ParticleEmitter` und 5 Presets (`SNOW_BLOSSOM`, `RAIN`, `CHERRY_BLOSSOM`, `SPARKS`, `DUST`). |
| `VideoPlayer` | `final class` | Video-Playback-Controller (`implements AutoCloseable`) mit austauschbaren `FrameSource`-Streams (`ProceduralTestFrameSource`, Virtual-Thread-`FfmpegProcessFrameSource`) und optionalem OpenGL-Textur-Upload. |
| `MovieSprite` | `class` | Animierter `SpriteNode` (`extends SpriteNode implements AutoCloseable`), der einen `VideoPlayer` für Cutscenes und Video-Hintergründe in den Szenengraph einbindet. |
| `WeatherOverlayController` | `final class` | Dynamische Wetter-Presets (`CLEAR`, `RAIN`, `SNOW`, `FOG`, `EMBERS`) mit Windvektor, sanftem Intensitätsübergang, Nebel-Tint (`ColorMatrix4f`) und optionaler `ParticleSystem`-Synchronisation. |
| `ColorBlindnessFilter` | `final class` | Barrierefreiheits-Farbmatrix-Generator (`NONE`, `PROTANOPIA`, `DEUTERANOPIA`, `TRITANOPIA`, `HIGH_CONTRAST`, `GRAYSCALE`) mit Intensitätsmischung `0..1`; `setCorrection(true)`/`daltonizationMatrix` liefern die Korrektur statt der Simulation (`#1834`). |
| `CameraDirectorPresets` | `final class` | Kinematische Kamera-Presets (`ESTABLISHING`, `CLOSE_UP`, `DRAMATIC_TILT`, `PAN_LEFT_TO_RIGHT`, `ZOOM_PULSE`) mit flüssiger Interpolation zu `CameraState` und `Transform2D`. |
| `ObjectMotionController` | `final class` | Interaktive Bewegungs-, WASD-, 2D-Physik- und AABB-Kollisionssteuerung (`MotionInput`) auf aktiven `SceneController`-Sprites. |
| `ObjectMotionController.MotionInput` | `record` | Unveränderlicher Bewegungs- und Sprung-Eingabevektor (`up`, `down`, `left`, `right`, `jumpPressed`) für `ObjectMotionController.update`. |
| `ObjectMotionController.SavedFollow` | `record` | Serialisierbarer Snapshot einer laufenden `follow`-Verfolgung (Tag, Ziel, Tempo, Radien, `moving`) im `MotionSnapshot` für Save/Load. |
| `ScreenshotCaptureService` | `final class` | Schreibt RGBA8-Framebuffer-Snapshots ohne `java.awt` über `TextureManager.writePng` als PNGs inklusive Dateinamen-Bereinigung und Listing. |
| `CinematicLetterboxController` | `final class` | Animiert Kinobalken (`Rect2f` oben/unten) im logischen `1920x1080`-Koordinatenraum. |
| `DynamicTextureAtlas` | `final class` | Dynamischer Shelf-Packer für Sprite-/Icon-Atlanten (`AtlasRegion`, `BatchStats`) im Premultiplied-`RGBA8`-Format zur Minimierung von Textur-Binds. |
| `AnimatedSpriteNode` | `class` | Animierter Sprite-Sheet-`SpriteNode` (`PlayMode`: `LOOP`, `PING_PONG`, `ONCE`) mit automatischer Grid-UV-Fortschaltung über `update(dt)`. |
| `WebpVp8lDecoder` | `final class` | Reiner Java-Decoder für verlustfreie `RIFF/WEBP/VP8L`-Bilder (`DecodedRgba`) ohne `java.awt`. |
| `ParticleEmitterNode` | `class` | Szenengraph-Knoten (`extends SpriteNode`) für Schnee-, Regen-, Glühwürmchen-, Sakura- und Funken-Partikel inklusive Dialogbox-Kollision und Intensitäts-Fade. |
| `Lighting2DSystem` | `final class` | 2D-Punktlicht- und Normal-Map-(`*_n.png`)-Beleuchtungssystem mit Flacker-Modulation sowie CPU-/Shader-Auswertung. |
| `GraphicsQualityAndFramingServices` | `final class` | `TransformSanitizer`, `ViewportSanitizer`, `ColorBlendMath`, `DualWindowLayoutPlanner`, `TransitionConvergenceVerifier`, `DialogCameraFramingPresets`, `DisplayCalibrationAssistant` und `HudFadeController`. |
| `CustomShaderRegistry` | `final class` | Sicherer GLSL-Loader (`assets/shaders/`, `define shader`), Syntax-Validator mit Zeilennummer, Hot-Reload mit Fallback auf vorherigen gültigen Shader und Core-Shader-Manifestprüfung. |
| `RenderCacheNode` | `class` | Statischer UI-Unterbaum-Cache (`extends SceneNode`), der unveränderte UI-Hierarchien auf einen einzelnen Draw-Call reduziert bis Kinder oder Zustand invalidieren. |
| `GlResourceAuditor` | `final class` | OpenGL-Lebenszyklus-Auditor (`VAO`, `VBO`, `FBO`, `TEXTURE`, `SHADER`) zur Leck-Prüfung bei `dispose()` sowie Pass-Timer-Speicher mit `0.0 ms`-Headless-Fallback. |
| `GraphicsRuntimeServices` | `final class` | Gebündelte P2-Grafik-Services: `FramePacer` (FPS-Cap + `15 FPS` Idle-Throttle), `SoftwareRasterizer`, `AnimatedImageDecoder` (`stbi_load_gif_from_memory`), `VectorDebugRenderer`, `SpeechBubblePointer`, `ColorMatrixKeyframeTimeline`, `SplitViewConfig`, `SafeAreaGuides`, `AdaptiveContrastAdvisor`, `ColorLut`, `HdrToneMapper`, `FocusVignetteController`, `ReflectionZone`, `MotionTrailTracker`, `GradientSpec`, `SoftwareCursorRenderer` und `MaskConfig`. |
| `Mesh3D` | `final class` | 3D-Mesh-Container & Importer mit prozeduralen Primitiven (`Plane`, `Cube`, `Sphere`, `Cylinder`), Wavefront `.obj`/`.mtl`- & binärem `.glb`-Parser, `BoundingBox3D`/`BoundingSphere3D`, Tangenten, glatten Normalen und frame-budgetierter `MeshUploadQueue`. |
| `StaticBatchCompiler` | `final class` | `#1673`: verschmilzt statische Meshes je Material mit AABB-Subchunks. |
| `StaticBatchGpuMesh` | `final class` | `#1673`: ein VBO/IBO, ein `glMultiDrawElements` je Batch. |
| `Material3D` | `final class` | 3D-Material-Deskriptor für PBR-Cook-Torrance-GGX, Toon-Shading, Wasser, Cutout und Decal (`ShaderStyle`) inklusive Uniform-Overrides und gemeinsamer Albedo-Textur-Auflösung. |
| `Camera3D` | `final class` | JOML-`Matrix4f`-3D-Kamera mit Perspektiv-/Orthoprojektion, FOV-Clamping `[50°, 110°]`, Keyframe-`moveTo`, `wasd3d`-Steuerung (`±89°` Pitch-Clamp), SpringArm-Kollision, `CameraRail`, `ShotPreset`, Trauma-Shake, Stereo-Matrizen, Frustum-Culling und `screenPointToRay`. |
| `Scene3DWorld` | `final class` | 3D-Weltgraph mit `Node3D` (LOD-Hysterese, 2.5D-Billboards, Collider, 2D-Surface-Attach), Top-8-Lichtselektion, `Fog3DConfig`, `Skydome3D`, planarer Spiegelungsmatrix, `InspectItemOverlay`, `Minimap3DProjector`, `Scene3DSnapshot` und `Scene3DPreloader`. |
| `RenderPipeline3D` | `final class` | OpenGL-3.3-Core-3D-Render-Pipeline (`implements IRenderPipeline`) mit Composite-Reihenfolge (`Sky2D -> World3D -> Billboards -> Foreground2D -> UI`), std140-Kamera-UBO (`176 B`), Tiefen-Prepass, MSAA, Auflösungs-Skalierung und nahtlosem 2D-Backdrop-Fallback. |
| `TypographyAndLayoutServices` | `final class` | Kapitel-9-Typografie-Suite: BiDi/RTL-Visual-Reordering, Ruby-Shorthand (`{ruby=...}`), Sprach-Font-Map, Auto-Shrink, Soft-Hyphens (`\u00AD`), WCAG-Kontrastprüfung, Tategaki-Spaltenlayout, Typewriter-Span-Splicing, binäre Cursor-Suche und On-Demand-Glyph-Atlas-DPI-Tracking. |
| `GridPathfinder2D` | `final class` | Deterministischer 2D-A*-Gitter-Pfadfinder (`GridMap`, `GridCell`) mit Eckenschneide-Schutz für Begleitfiguren in Top-Down-Räumen (`#0056`). |
| `Skeletal2DAdapter` | `interface` | Modulares 2D-Skeletal-/Bone-Plugin-Interface (Spine/DragonBones-kompatibel) inklusive eingebauter `SimpleRigAdapter`-Implementierung (`#0213`). |
| `Skeletal2DDisplayable` | `final class` | `CustomDisplayable`-Brücke zur nahtlosen Einbindung beliebiger `Skeletal2DAdapter`-Rigs in `SpriteNode` (`#0213`). |
| `BoneNode2D` | `final class` | P1-Welle 25 (`#1042`): Knoten der 2D-Knochenhierarchie (lokal x/y/Rotation/Skalierung/Länge, Weltmatrix `KagayakiMath2D.Mat3x2`, `worldX/Y`, `tipX/Y`). |
| `Skeleton2D` | `final class` | `#1042`: Vorwärtskinematik-Skelett (`addBone`, `reparent` mit Zyklenprüfung, `topologicalOrder`, iteratives `update()` = `Welt(Eltern) · Lokal`, beliebig tiefe Bäume). |
| `TwoBoneIk2D` | `final class` | `#1043`: Analytischer Two-Bone-IK (Kosinussatz) mit Beugerichtung oder Pole-Target; Ziele außerhalb der Reichweite werden entlang der Sichtlinie geklemmt (`Solution`). |
| `FabrikSolver2D` | `final class` | `#1044`: FABRIK-Solver für offene und verzweigte Ketten (Baum mit fester Wurzel, mehrere Endeffektoren, Mittelwert an Verzweigungen; `Result`). |
| `HingeConstraint2D` | `record` | `#1080`: Winkelschranke `[minDeg, maxDeg]` für `FabrikSolver2D.setConstraint` und `CcdIkSolver2D.setConstraint`. |
| `CcdIkSolver2D` (+ `Result`) | `final class` | `#1079`: CCD-IK mit Winkellimit je Iteration und je Aufruf (kein 180°-Umschlagen). |
| `PathSegment2D` | `interface` | `#1077`: Bahnsegment über `u in [0,1]` (`bezier`, `hermite`, `BSplinePath2D`). |
| `BSplinePath2D` | `final class` | `#1076`: (nicht-)uniformer B-Spline mit De Boor (`evaluate`, `uniform`). |
| `SplinePathStitcher` (+ `Finding`, `Kind`) | `final class` | `#1077`: Verkettung und Audit auf G0/G1 (> 0,5°)/C2. |
| `SpeedEnvelope` (+ `Zone`) | `final class` | `#1078`: Ease-Zonen mit Rampen; `totalDuration`, `speedAt`, `positionAt`. |
| `SpringBoneSystem2D` (+ `Params`) | `final class` | `#1081`: gedämpfte Spring-Bones an `Skeleton2D` (Trägheit, Wind, Ruheschwelle). |
| `VerletRope2D` | `final class` | `#1082`: Verlet-Seil mit Ankern, Distanz- und Biege-Constraints. |
| `Flocking2D` (+ `Config`) | `final class` | `#1083`: Boids mit Sichtkegel und hartem Mindestabstand. |
| `FlowField2D` | `final class` | `#1084`: BFS-Flow-Field auf `GridPathfinder2D.GridMap`. |
| `JumpPointSearch2D` (+ `Result`) | `final class` | `#1085`: JPS und Referenz-A* ohne Eckenschneiden. |
| `CarvedNavMesh2D` | `final class` | `#1086`: lokales Ausstanzen konvexer Hindernisse aus der Triangulierung. |
| `JumpGravity2D` | `record` | `#1087`: Sprungkurve für `PlatformerMotor2D.setJumpGravity` / `step(dt, moveX, pressed, held)`. |
| `ConstrainedDelaunay2D` | `final class` | `#1045`: Constrained-Delaunay-Triangulierung von Polygonen mit Löchern (Brücken + Ear-Clipping + Lawson-Flips; `Triangulation`). |
| `NavMesh2D` | `final class` | `#1045`: NavMesh aus der Triangulierung mit Dreiecks-A* und Simple-Stupid-Funnel (`findPath`, `findTriangle`, `PathResult`). |
| `SolidWorld2D` | `interface` | `#1046`/`#1047`: Kollisionsabfrage `overlaps(minX, minY, maxX, maxY)` für Plattformer-Bausteine. |
| `PlatformerMotor2D` | `final class` | `#1046`: AABB-Platformer-Motor mit Wandgleiten, Wand-Absprung samt Input-Lock und Corner-Correction (`Config`). |
| `LedgeMantleMachine2D` | `final class` | `#1047`: Ledge-Grab-/Hang-/Mantle-Automat (`State`: `GROUNDED`, `FALLING`, `LEDGE_HANG`, `MANTLING`) mit Doppel-Raycast auf Basis des `PlatformerMotor2D` (`Config`). |
| `Advanced3DRenderingServices` | `final class` | Wave-P3-2-3D-Render-Dienste: `IblEnvironment3D` (HDR Skybox/Irradiance), `SsaoPass`, `DepthOfField3D`, `VolumetricGodRaysPass`, `AmbientLightProbeGrid`, `SubsurfaceScatteringModel`, `Scene3DPanoramaBaker` und `RenderDocMarkerScope` (`#0268`–`#0339`). |
| `InstancedMeshNode` | `final class` | Hardware-Instancing-Batch-Knoten für hunderte identische Bäume/Kerzen in einem einzigen `glDrawElementsInstanced`-Aufruf (`#0282`). |
| `Scene3DAnimationAndPhysicsServices` | `final class` | Wave-P3-3-3D-Systeme: `Skeletal3DAnimator` (bis 64 Bones + Crossfade), `ParticleSystem3D`, `Camera3DAudioListenerBridge`, `VertexWindSystem` und `RigidBody3DPropSimulator` (`#0276`–`#0328`). |
| `OpenTypeFontFile` | `final class` | P0-Welle 10 (`#2622`/`#2625`/`#2626`): reiner Java-Parser für TrueType/OpenType (`cmap` 4/12, `hmtx`, `loca`/`glyf` inkl. Composite-Glyphen, `GDEF`-Klassen, `GSUB` 1/4, `GPOS` 2/4/6, Extension-Lookups, Legacy-`kern`); Records `Contour`, `GlyphOutline`, `Anchor`, `Ligature`, `ClassPairSet`, `MarkRecord`, sealed `Lookup` (`SingleSubstLookup`, `LigatureSubstLookup`, `PairPosLookup`, `MarkAttachmentLookup`, `UnsupportedLookup`). |
| `OpenTypeFontBuilder` | `final class` | Deterministischer TrueType-Schreiber (`glyf`, `cmap` 4+12, `GDEF`, `GSUB` Single/Ligatur, `GPOS` Pair/Mark-to-Base) für prozedurale Testschriften sowie `assemble`/`cmapTable`/`headTable`/`postTable`/`checksum` als Bausteine des Subsettings. |
| `TextShaper` | `interface` | Shaping-SPI im HarfBuzz-Modell: `ShapedGlyph` (Glyph-ID, Cluster = UTF-16-Index, Vorschub, Offsets in Font-Einheiten), `ShapedRun` (visuelle Reihenfolge), `Direction`. |
| `OpenTypeShaper` | `final class` | Reine-Java-Referenz von `TextShaper`: Cluster-Bildung, Latein (`liga`/`kern`/`mark`), Arabisch (Joining-Analyse → `isol`/`init`/`medi`/`fina`, `rlig`, RTL), Devanagari (`dev2`: Silben, Reph, Halbformen, Prä-Basis-Matra, `abvm`/`blwm`); Arabisch läuft über `OpenTypeLayoutEngine`, die übrigen Schriften ohne kontextuelle Lookups. |
| `OpenTypeLayoutEngine` | `final class` (paketintern) | Vollständige `GSUB`-/`GPOS`-Anwendung inklusive Kontext-Lookups, kursiver Verbindung und Mark-Verankerung für Arabisch (`#2631`). |
| `HarfBuzzTextShaper` | `final class` | Primäre Shaping-Fassade (`#2622`): prüft `org.lwjgl.util.harfbuzz` per Klassenpfad (`isNativeBindingAvailable`, keine Abhängigkeit) und delegiert an einen austauschbaren `TextShaper` (Standard: `OpenTypeShaper`). |
| `UnicodeFallbackFontChain` | `final class` | `#1935`: Kette aus beliebigen Schriften über `FontCascadeResolver`, Rollen aus dem Inhalt; `missing` meldet Lücken. |
| `UnicodeBidiAlgorithm` | `final class` | UAX-#9-BiDi-Engine (`#2624`): P2/P3, X1–X10 inkl. `LRI`/`RLI`/`FSI`/`PDI` und Überlaufzählern, W1–W7, BD16/N0-Klammerpaare, N1/N2, I1/I2, L1, L2 (`reorderLine`, `toVisual`); `Result`, `BidiClass`, `ConformanceReport`; Läufer für `BidiTest.txt`/`BidiCharacterTest.txt` im Originalformat. |
| `MsdfGlyphGenerator` | `final class` | MSDF/MTSDF-Erzeugung aus `glyf`-Umrissen (`#2625`): Kantenfärbung, Pseudo-Distanzen, Clash-Fehlerkorrektur, `MsdfBitmap` (bilineares Sampling, `RGBA16F`-Quantisierung, `RGBA8`-Upload), `EdgeErrorReport`/`measureEdgeError` gegen exakte Vektor-Referenz, GLSL-Shader `FRAGMENT_SHADER_GLSL` mit Outline und Drop-Shadow. |
| `TerrainHeightmap` | `final class` | P0-Welle 15 (`#3825`/`#3827`): regelmäßige `float`-Höhenkarte mit bilinearem `sample` (exakt auf Gitterpunkten), `minMax`, `readRect`/`writeRect` für Editor-Deltas, `contentHash`, `toArray`. |
| `CdlodTerrain` | `final class` | P0-Welle 15 (`#3825`): CDLOD-Quadtree-Terrain — Knoten-Auswahl über LOD-Ringe (`select`), Viertelknoten mit halbem Gitter, GPU-Instancing (`gridMesh`, `instanceData`, `morphUniforms`), Vertex-Morphing im GLSL-Shader `VERTEX_SHADER_GLSL` mit CPU-Referenz `morphVertex`/`morphFactor`, `surfaceHeight` (gezeichnete Oberfläche) und Konstruktor-Prüfung der Bereichsbedingung für lückenlose LOD-Übergänge. |
| `CdlodTerrain.SelectedNode` / `CdlodTerrain.GridMesh` | `record` | Ausgewählter Knoten (Ecke, Größe, LOD, Quads, Höhenspanne); Instancing-Gitter (Positionen in Quad-Einheiten, Indizes). |
| `CdlodTerrainRenderer` | `final class` | P0-Welle GL (`#3825`): GL-3.3-Pfad des CDLOD-Terrains — `R32F`-Höhenkarten-Textur, zwei instanziierte Draw-Calls (volles Gitter / Viertelgitter), `captureVertices` führt den Vertex-Shader per Transform-Feedback aus (Shader-Unit-Test auf echter GPU: `src/gpuTest/.../CdlodTerrainGpuTest`). |
| `GpuTextureFormat` | `enum` | P0-Welle 16 (`#1422`/`#1423`): Render-Target-Formate (`RGBA8`, `RGBA16`, `RGBA16F`, `RG16F`, `R16F`, `R32F`) mit Bytes/Pixel und GL-Internal-Format; seit Welle 17 (`#1622`) auch Tiefenformate `DEPTH32F`, `DEPTH24_STENCIL8` (`isDepth()`). |
| `FrameGraph2D` | `final class` | P0-Welle 16 (`#1422`): deklarativer Render-Graph — Pässe mit `reads`/`writes`, Kahn-Sortierung, Zyklenerkennung (`FrameGraphCycleException` mit Pfad), Culling, Formataushandlung (Schreiber-Präferenz ∩ Leser-Akzeptanz ∩ Gerät, aliasing-bewusst), Lebensdauern, transientes FBO-Aliasing (`PhysicalTexture`), Read/Write-Barrieren (`Barrier`, `Access`), `Compiled.execute`. |
| `Deferred2DRenderer` | `final class` | P0-Welle 16 (`#1423`): 2D-Deferred-Pipeline mit 4-fach-MRT-G-Buffer (`RGBA8` Albedo, `RGBA16` Normale+Höhe, `RGBA8` Roughness/Metallic/Specular, `RGBA16F` Emission+Tiefe), CPU-Referenz in GPU-identischer Quantisierung (`GBuffer`, `geometryPass`, `lightingPass`), GLSL-Shader für Geometrie- und Lichtpass. |
| `RadianceCascadesGI` | `final class` | P0-Welle 16 (`#1424`): 2D-Radiance-Cascades-GI (Sonden `2^i`, `4·4^i` Richtungen, Intervalle `(4^i−1)/3`), Bilinear-Fix-Merge mit exakter DDA-Traversierung (keine Light-Leaks), Mehrfachstreuung über `bounces`, `Scene` (Emitter/Wände mit Albedo), GLSL-4.30-Compute-Shader `CASCADE_MERGE_COMPUTE_GLSL`. |
| `MultiDrawIndirectBatcher` | `final class` | P0-Welle 16 (`#1425`): AZDO-Sprite-Batcher — SoA-Staging, Counting-Sort nach Material-Bucket in persistent gemappten Triple-Buffer-SSBO, ein `glMultiDrawArraysIndirect` je Bucket, `TextureArrayIndirection` (`GL_TEXTURE_2D_ARRAY`-Ebenen), GL-SPI `IndirectDrawBackend` mit headless `RecordingBackend`, GLSL-4.60-Shader. |
| `Deferred2DGlRenderer` | `final class` | P0-Welle GL (`#1423`): echter GL-3.3-Pfad des 2D-G-Buffers — FBO mit 4 Color-Attachments (`RGBA8`/`RGBA16`/`RGBA8`/`RGBA16F`), `glDrawBuffers` + Geometrie-Shader aus `Deferred2DRenderer`, `bakeMaterial` (Normalen als `RGBA16`-Textur), `readAttachment`/`readAttachmentUnorm16` (GPU-Test: `src/gpuTest/.../Deferred2DGlRendererGpuTest`). |
| `RadianceCascadesGlPass` | `final class` | P0-Welle GL (`#1424`): GL-4.1-Fragment-Shader-Pfad der Radiance Cascades (gleiche Sonden/Richtungen/Intervalle, Bilinear-Fix, exakte DDA beschleunigt durch JFA-Distanzfeld), `RGBA16F`-Sonden-Atlas (Ping-Pong), Mehrfachstreuung, `readFluence` (GPU-Test: `RadianceCascadesGlPassGpuTest`). |
| `GlSpriteIndirectBackend` | `final class` | P0-Welle GL (`#1425`): GL-4.1-`IndirectDrawBackend` für `MultiDrawIndirectBatcher` — Instanzattribute mit Divisor statt SSBO/`gl_BaseInstance`, je Bucket ein `glDrawArraysIndirect` (GL 4.0) statt MDI, Upload per `glMapBufferRange(UNSYNCHRONIZED)` statt persistentem Mapping, Fences je Ringsegment, `GL_TEXTURE_2D_ARRAY` (GPU-Test: `MultiDrawIndirectBatcherGpuTest`). |
| `MsdfTextGlRenderer` | `final class` | P0-Welle GL (`#2625`): GL-3.3-MSDF-Textpfad — `RGBA16F`-Upload von `MsdfBitmap`s, instanzierte Glyphen-Quads in einem Draw-Call mit `MsdfGlyphGenerator.FRAGMENT_SHADER_GLSL` (Outline, Drop-Shadow), `uploadGlyphs`/`drawUploaded` (GPU-Test: `MsdfTextGlRendererGpuTest`). |
| `MsdfFontAtlas` | `final class` | P1-Welle 29 (`#1847`): CPU-MSDF-Schriftatlas — MTSDF je Glyphe, Shelf-Packing, `layout(text, x, y, emPx)` → Instanzdaten (`TextLayout`), em-relative Maße (`maxEffectEm`), unabhängig von der Vergrößerung. |
| `MsdfFontRenderer` | `final class` | P1-Welle 29 (`#1847`): GL-MSDF-Schriftrenderer — ein Draw-Call, `Style` in Em (Kontur, Schlagschatten, Leuchteffekt) mit `FRAGMENT_SHADER_GLSL`; Kantensaum `< 1 px` von 0,4x bis 6,0x (GPU-Test: `MsdfFontRendererGpuTest`). |
| `UnicodeLineBreaker` | `final class` | P1-Welle 29 (`#2629`): UAX-#14-Zeilenumbruch LB2–LB31 (`classify`, `breakOpportunities`, `segments`, `wrap`) mit Eigenschaftstabelle `unicode/LineBreak.txt`; `BreakKind`, `LineBreakClass`. |
| `GraphemeClusterCursor` | `final class` | P1-Welle 29 (`#2630`): UAX-#29-Grapheme-Cluster inkl. GB9c (Devanagari-Konjunkte) — Cursor, Selektion, Löschen, Typewriter-Präfix ohne Cluster-Schnitt; `EditResult`. |
| `VerticalOrientation` | `enum` | P1-Welle 29 (`#2632`): UAX-#50-`Vertical_Orientation` (`U`, `R`, `Tu`, `Tr`) aus `unicode/VerticalOrientation.txt`. |
| `VerticalTextLayout` | `final class` | P1-Welle 29 (`#2632`, `#2633`): Tategaki-Layout mit `vmtx`/`VORG`-Metriken, vertikalen Formen, Tatechuyoko (`{tcy}…{/tcy}`, Auto-2-Ziffern) und UAX-#14-Spaltenumbruch; `Metrics`, `Cell`, `Layout`, `Column`. |
| `ShaderTranspiler` | `final class` | P0-Welle 16 (`#1426`): Shader-Cross-Compiler — einheitliche GLSL-4.50/`.vjava`-Quellen (`define shader <name> <stufe> @->{ … }<<`) → OpenGL Core (330–460) und Vulkan-GLSL (450/460) für Vertex/Fragment/Compute, verlustfrei per `#pragma kagayaki_*`, Validierung, `roundTrip`, `engineCoreShaders`, optionale `ExternalToolchain` (`glslc`/`spirv-cross`). |
| `ShaderValidatorCli` | `final class` | P0-Welle 16 (`#1426`): CLI-Validator (`main`/`run`) mit Exit-Code 0 (gültig, verlustfrei), 1 (Fehler), 2 (Aufruf/Lesen); `--engine-core`, `--external`, Dateien `.vert/.frag/.comp/.glsl/.vjava`. |
| `FrameGraph3D` | `final class` | P0-Welle 17 (`#1622`): 3D-Render-Graph auf Basis von `FrameGraph2D` — `PassKind` (Depth-Prepass, Shadow, Light-Culling, Forward+, G-Buffer, Lighting, Volumetric, Post-FX, Present), Color-/Depth-Targets (≤ 1 Depth-Attachment je Pass), physische Handles nach Aliasing, VRAM-Bilanz (`vramBytesWithoutAliasing`/`vramBytesWithAliasing`/`vramSavings`). |
| `ClusteredForwardPlus` | `final class` | P0-Welle 17 (`#1624`): Clustered-Forward+-Lichtgitter 16×9×24 (exponentielle Tiefenscheiben, konservative View-Space-AABBs), bis 1.024 Punkt-/Spotlichter, kompakte Light-Index-List (Offset/Count je Cluster, zweiphasig, allokationsfrei), CPU-Referenz `shadeClustered`/`shadeReference`, GLSL-4.30-Shader `FRAGMENT_SHADER_GLSL`; GPU-Layout per `packLights`/`packClusterGrid`/`packLightIndices`. |
| `ClusteredForwardPlusRenderer` | `final class` | P0-Welle GL (`#1624`): OpenGL-3.3/4.1-Pfad von Forward+ — Lichter/Clustergitter/Light-Index-List in Texture-Buffern (statt SSBO), GLSL-4.10-Cluster-Shader und Brute-Force-Referenzshader mit identischer Beleuchtungsfunktion (`src/gpuTest/.../ClusteredForwardPlusGpuTest`). |
| `ReversedZDepth` | `final class` | P0-Welle 17 (`#1625`): Reversed-Z (`GL_CLIP_CONTROL` Lower-Left/Zero-to-One, `GL_GREATER`, Clear 0, `DEPTH_COMPONENT32F`) — Projektionen (unendlich/endlich/klassisch), SPI `DepthStateBackend` (`LwjglBackend`, headless `RecordingBackend`), CPU-Tiefenpuffer `DepthBuffer` mit GPU-naher Float-Präzision (`DepthMode`). |
| `CascadedShadowMaps` | `final class` | P0-Welle 17 (`#1626`): 4 Kaskaden (Practical Split Scheme log/linear), rotationsstabile Hüllkugel (Radius auf 1/16 gerundet), Texel-Snapping im Licht-Raum, CPU-Referenz der Shadow-Maps über `CasterScene`, `shadowed`, `Cascade`-Record, GLSL-Shader-Auszug. |
| `CascadeFade` | `final class` | `#1666`: Überblendung benachbarter Kaskaden und Ausblenden am Maximalradius (mit `CascadedShadowMaps.blendOverlap`). |
| `StaticShadowCache` | `final class` | `#1667`: Shadow-Atlas mit persistenter statischer Ebene und kachelweiser Invalidierung. |
| `VirtualCamera` / `VirtualCamera.State` | `final class` / `record` | P0-Welle 17 (`#1627`): virtuelle Kamera mit Name, Priorität, Aktivierung und Zustand (Position, Rotation, FOV, Fokusdistanz, Blende); `State.blend` deterministisch (lerp + nlerp). |
| `CameraBrain` | `final class` | P0-Welle 17 (`#1627`): Priority-Stack (höchste Priorität, Gleichstand → zuletzt angehoben), Überblendung vom eingefrorenen Ausgabezustand zur laufenden Zielkamera über `BlendCurve` (Polynome), View-/Projektionsmatrizen bitidentisch (nur `StrictMath`), `applyTo(Camera3D)`. |
| `VulkanFeature` / `VulkanObjectType` | `enum` | P0-Welle 18 (`#4622`): Vulkan-Merkmale mit Feature-Struktur/Extension und Mindest-Minor-Version (`DYNAMIC_RENDERING`, `SYNCHRONIZATION_2`, `TIMELINE_SEMAPHORE`, `DESCRIPTOR_INDEXING`, `BUFFER_DEVICE_ADDRESS`, `MEMORY_BUDGET`); buchgeführte Objekttypen (inkl. `RENDER_PASS`/`FRAMEBUFFER`, die nie erzeugt werden). |
| `VulkanPhysicalDeviceInfo` (+ `DeviceType`, `QueueFamily`) | `record` | P0-Welle 18 (`#4622`): physisches Gerät (Name, Typ, gepackte API-Version, Queue-Familien, Merkmale, `maxImageDimension2D`). |
| `VulkanDriver` (+ `QueueRequest`, `FeatureStruct`, `VulkanException`) | `interface` | P0-Welle 18 (`#4622`): Loader-SPI (`createInstance`, `enumeratePhysicalDevices`, `createDevice` mit Feature-Chain, `createObject`/`destroyObject`, `destroyDevice`, `destroyInstance`, `validationMessages`); keine `lwjgl-vulkan`-Abhängigkeit. |
| `HeadlessVulkanDriver` | `final class` | P0-Welle 18 (`#4622`): headless Referenztreiber (`lavapipe()`: CPU-Gerät Vulkan 1.3, eine Familie; `missingLoader()`), Validation-Prüfungen (Leaks bei `vkDestroyDevice`/`vkDestroyInstance`, Feature/Extension/Queue-Fehler), Objektzähler je Typ. |
| `VulkanDevice` (+ `QueueFamilies`, `VulkanUnavailableException`) | `final class` | P0-Welle 18 (`#4622`): Instance → Gerätewahl (≥ 1.3, Merkmale, diskret > integriert > virtuell > CPU) → Queue-Familien (Grafik, asynchrones Compute, dediziertes Transfer) → logisches Gerät mit Feature-Chain; `close()` räumt Kind-Objekte, Gerät, Instance. |
| `LwjglVulkanDriver` | `final class` | Kapitel 19 (`#4622`, `#4631`): echte LWJGL-Vulkan-1.3-Implementierung von `VulkanDriver` mit Feature-Chain (`Vulkan12Features`/`Vulkan13Features`), `VK_LAYER_KHRONOS_validation`, Synchronization-Validation (`VK_EXT_validation_features`), `VK_EXT_debug_utils`-Anbindung an `VkDebugMessenger` und `vkSetDebugUtilsObjectNameEXT`. |
| `VulkanShaderCompiler` (+ `Stage`) | `final class` | Kapitel 19 (`#4623`, `#4627`, `#4634`): kompiliert GLSL 450 über `lwjgl-shaderc` nach Vulkan-1.3-SPIR-V und erzeugt `VkShaderModule`s. |
| `VulkanTimelineScheduler` (+ `FrameSlot`) | `final class` | Kapitel 19 (`#4624`): echte Vulkan-1.3-Timeline-Semaphoren (`VK_SEMAPHORE_TYPE_TIMELINE`), `vkWaitSemaphores` und `vkQueueSubmit2` mit Sync2-Stage-Masks für Frames-in-Flight und asynchrone Uploads ohne Fences. |
| `VulkanDynamicRenderer` | `final class` | Kapitel 19 (`#4627`): führt `DynamicRenderingEncoder.Command`s per `vkCmdBeginRendering` und `VkPipelineRenderingCreateInfo` (ohne `VkRenderPass`/`VkFramebuffer`) auf der GPU aus und liest in `RenderTarget` zurück. |
| `VulkanBindlessDescriptorHeap` (+ `Limits`) | `final class` | Kapitel 19 (`#4623`): echtes globales `UPDATE_AFTER_BIND | PARTIALLY_BOUND`-Descriptor-Set (Sampled-Images, Storage-Buffer, Sampler) auf Basis von `BindlessDescriptorHeap` mit gebündeltem `vkUpdateDescriptorSets`. |
| `VulkanBarrierExecutor` (+ `ImageResource`) | `final class` | Kapitel 19 (`#4634`): führt `BarrierPlanner.Plan` per `vkCmdPipelineBarrier2`, `vkCmdSetEvent2` und `vkCmdWaitEvents2` auf einem `VkCommandBuffer` aus. |
| `ResourceLifetimeView` (+ `ResourceSpan`, `AliasingPair`, `AliasingGroup`) | `final class` | Kapitel 19 (`#4659`): Lebensdauer- und Aliasing-Analyse auf `FrameGraph2D.Compiled`/`FrameGraph3D.Compiled` mit allen Aliasing-Paaren, Byte-Einsparungen und Gantt-Export (Text/JSON). |
| `MaterialDomain` (+ `BlendMode`, `RenderQueue`, `MasterNodeInput`, `MasterNodeSpec`, `MaterialDescriptor`, `QueueRouter`) | `enum` | Kapitel 19 (`#4676`): Material-Domänen (`SURFACE`, `UNLIT`, `DECAL`, `POST_PROCESS`, `UI`, `SPRITE`), Blend-Modi, Master-Knoten und automatischer Render-Queue-Router (`POST_STACK`, `DECAL_PASS`, …). |
| `LightmapSeamFixer` (+ `SeamEdge`, `Result`) | `final class` | Kapitel 19 (`#4685`): extrahiert UV-Nahtkanten aus 3D-Meshes und gleicht Lightmap-Texel je Kanal per konjugiertem Gradienten (Least-Squares) auf unter 2 % Luminanzdifferenz an. |
| `PhysicalCameraExposure` (+ `CalibrationMode`, `CameraSettings`) | `final class` | Kapitel 19 (`#4702`): `EV100` aus Blende, Verschlusszeit und ISO, photometrische Umrechnungen (Lux, Candela, Lumen, Nit) und Belichtungsskalierung (100 000 Lux bei EV 15 → 18-%-Graukarte). |
| `MultiScatterGgx` | `final class` | Kapitel 19 (`#4703`): energieerhaltender Kulla-Conty-Multi-Scattering-GGX-BRDF mit per Heitz-VNDF vorberechneter Richtungsalbedo-LUT `E(mu, r)` und `E_avg(r)` (Furnace-Test 98–100 % bei Roughness 1,0). |
| `IesProfileLoader` (+ `IesProfile`, `ProfileTextureArray`) | `final class` | Kapitel 19 (`#4705`): IES-LM-63-Parser (`TILT=NONE`, alle Horizontalsymmetrien), 2D-Profil-Texturarray (`R32F`) und Spot-/Punktlicht-Modulation in Lux. |
| `SphereTubeLight` (+ `SphereLight`, `TubeLight`, `RepresentativePoint`) | `final class` | Kapitel 19 (`#4704`): Kugel- und Röhrenlichter nach Karis-Representative-Point-Methode mit GGX-Specular und Energienormierung (`(alpha / alpha')^2`) ohne Energiezuwachs. |
| `SpecularOcclusionTerm` (+ `MapInputs`) | `final class` | Kapitel 19 (`#4706`): Specular-Occlusion aus Bent-Normal-Maps und AO per analytischem Oat-Sander-Kegel-Kegel-Schnitt gegen Reflexions-Leaking in Innenecken. |
| `EmissiveMeshLightSampler` (+ `EmissiveTriangle`, `LightSample`) | `final class` | Kapitel 19 (`#4712`): leistungsgewichtete Vose-Alias-Tabelle (`O(1)`-Sampling) über emittierende Dreiecke samt exakter Flächen-PDF für Pfadtracing und ReSTIR. |
| `VkProfileChecker` (+ `Profile`, `Violation`, `ValidationResult`, `UnsupportedDeviceException`) | `final class` | Kapitel 19 (`#4753`): prüft `VulkanPhysicalDeviceInfo` gegen Vulkan-Profiles-JSON (`VP_KHR_roadmap_2022`, `KAGAYAKI_MIN_1_3`) und weist Geräte ohne `DESCRIPTOR_INDEXING` mit verständlicher Meldung ab. |
| `BindlessDescriptorHeap` (+ `DescriptorType`, `Binding`) | `final class` | P0-Welle 18 (`#4623`): globales `UPDATE_AFTER_BIND`/`PARTIALLY_BOUND`-Set mit je bis 500 000 Sampled-Images/Storage-Buffern/Samplern, 32-Bit-Handles (Typ/Generation/Index), verzögerte Freigabe bis `retireFrames`. |
| `TimelineSemaphore` | `final class` | P0-Welle 18 (`#4624`): monotone 64-Bit-Timeline (`signal`, `await`, `value`). |
| `SynchronizationValidator` (+ `HazardType`, `Hazard`) | `final class` | P0-Welle 18 (`#4624`): headless Synchronization-Validation (Read-after-Write / Write-after-Read über Inhaltsversionen und laufende GPU-Zugriffe). |
| `TimelineFrameScheduler` (+ `PipelineStage`, `SemaphoreSubmitInfo`, `SubmitInfo2`, `GpuQueue`, `SimulatedQueue`, `Frame`) | `final class` | P0-Welle 18 (`#4624`): Frames-in-Flight über je eine Timeline pro Queue (Grafik/Transfer), `vkQueueSubmit2`-Modell mit Sync2-Stage-Masks, asynchrone Uploads ohne CPU-Blockade. |
| `TlsfAllocator` | `final class` | P0-Welle 18 (`#4625`): TLSF-Suballokator (64×16 Freilisten, O(1)-Bitmap-Suche, Größenklassen-Rundung ≤ 1/16, begrenzte Adresspräferenz, sofortiges Verschmelzen), allokationsfrei. |
| `VkMemoryAllocator` (+ `MemoryBudget`, `DeviceMemory`, `SimulatedDeviceMemory`, `Allocation`) | `final class` | P0-Welle 18 (`#4625`): 256-MiB-Pages je Memory-Type mit TLSF, Dedicated-Heuristik (≥ halbe Page oder `prefersDedicated`), Budgetprüfung per `VK_EXT_memory_budget`-SPI, gepackte `long`-Handles, Fragmentierungs-/Verschnitt-Kennzahlen. |
| `DynamicRenderingEncoder` (+ `LoadOp`, `StoreOp`, `ImageLayout`, `ClearValue`, `AttachmentInfo`, `RenderingInfo`, `Command`-Records) | `final class` | P0-Welle 18 (`#4627`): `vkCmdBeginRendering` direkt aus `FrameGraph3D`-Pässen (Attachments, physische Images, Load/Store aus Lebensdauern, Sync2-Barrieren), ohne Render-Pass-/Framebuffer-Objekte; `replay` führt headless auf dem `SoftwareRasterizer` aus. |
| `VulkanRenderDevice` | `final class` | P0-Welle 18 / Kapitel 19 (`#4626`, `#4627`): `core.RenderDevice` „VK13“ (`AutoCloseable`) über `VulkanDevice` + `DynamicRenderingEncoder` (mit `LwjglVulkanDriver` echt per `VulkanDynamicRenderer`, sonst headless `SoftwareRasterizer`), Shader-Dialekt `GLSL_450_VULKAN`. |
| `SkeletonAsset` | `final class` | P0-Welle 19 (`#4822`, `#4827`): unveränderliches 3D-Skelett mit fester, topologisch sortierter Bone-Reihenfolge (Elternindex < Bone-Index), lokaler Bind-Pose (10 Floats je Bone) und inversen Bind-Matrizen; Modell-/Skinning-Matrizen, Serialisierung `KSKL`. |
| `PoseBuffer` | `final class` | P0-Welle 19 (`#4822`): SoA-Posen off-heap (`ByteBuffer.allocateDirect`, 16-Byte-ausgerichtet): je Pose ein Block aus 10 Kanal-Arrays (`TX…SZ`) zu `boneStride` (Vielfaches von 4) Floats; Bulk-Block-I/O, allokationsfreier Blend (lerp + kürzester nlerp) einzeln, für alle Posen seriell oder parallel über `core.JobSystem`. |
| `PoseSource` | `interface` | P0-Welle 19 (`#4823`, `#4824`): abtastbare Animationsquelle (`duration`, `boneCount`, `sample(time, PoseBuffer, pose)`), thread-sicher lesbar. |
| `ClipAsset` | `final class` | P0-Welle 19 (`#4824`, `#4827`): unkomprimierter, gleichmäßig abgetasteter Clip (AoS-Rohdaten plus interne SoA-Frame-Blöcke für blockweise Abtastung), Serialisierung `KCLP`. |
| `CompressedClip` | `final class` | P0-Welle 19 (`#4824`): komprimierter Clip — konstante Spuren als Float, animierte Spuren je Segment 16-Bit-quantisierter Teilbereich + Bitbreite 0..16/32 + bitgepackte Werte, `QW` rekonstruiert; Random-Access-Abtastung je Segment, Serialisierung `KCCL`. |
| `CompressedClipCodec` (+ `Settings`) | `final class` | P0-Welle 19 (`#4824`): Varianz-Quantisierung mit Objektraum-Fehlerschwelle (Hebelarm je Bone), Entfernen konstanter Spuren, Segmentierung, iterative Verschärfung bis der gemessene Endeffektor-Fehler eingehalten ist; `maxEndEffectorError`/`maxPositionError`. |
| `AnimGraph` (+ `NodeType`, `Builder`) | `final class` | P0-Welle 19 (`#4823`): kompilierter DAG aus Clip-, Blend-, Zwei-Gelenk-IK- und Zustandsknoten (Eingänge nur auf frühere Knoten), Erreichbarkeit, geteilte Knoten (Ergebnis-Cache) und Pool-Größe `scratchPoses`. |
| `AnimGraphRuntime` | `final class` | P0-Welle 19 (`#4823`): Pull-basierte Auswertung je Charakter (Gewicht 0/1 und inaktive Zustände werden nicht gezogen, geteilte Knoten einmal je Charakter), Zwischenposen aus einem Pool von `PoseBuffer`s, parallel in Blöcken über `core.JobSystem`; Ausgabe eine Pose je Charakter. |
| `PoseMath` | `final class` (paketintern) | P0-Welle 19: Float-Hilfen für TRS-Matrizen, affine Inversion, Quaternion-Produkt/-Rotation, Normalisierung. |
| `RigPose` | `final class` (paketintern) | P1-Welle 32 (`#4834`–`#4837`): Arbeitspose mit Vorwärtskinematik (gleichförmige Skalierung), Welt-Rotation/-Position setzen, Gelenkgrenze, analytische 3D-Zwei-Gelenk-IK mit Pole-Punkt. |
| `BoneSocket` (+ `Rig`) | `record` | P1-Welle 32 (`#4850`): benannter Socket mit Offset an einem Bone (`child` für Sockets auf Requisiten); `Rig` führt Attachments, `update(pose, index, characterWorld)` nach Animation/IK ohne Frame-Verzug. |
| `TwoHandedGripIk` | `final class` | P1-Welle 32 (`#4836`): Nebenhand per Zwei-Gelenk-IK auf den Griff-Socket (Position und Rotation), Ellbogen-Pole zwischen Animation und Pole-Target; liefert den Restabstand. |
| `AimConstraintChain` (+ `Link`) | `final class` | P1-Welle 32 (`#4835`): Look-At/Aim über eine Bone-Kette mit Gewichten und Grenze je Gelenk (gegen die Bind-Pose, Überschuss verfällt). |
| `FullBodyIkSolver` (+ `Effector`) | `final class` | P1-Welle 32 (`#4834`): Ganzkörper-IK — Jacobian-Transpose für Hände/Kopf (Rumpf erst außerhalb der Armreichweite, mit Gelenkgrenzen), Schwerpunkt-Erhaltung über das Becken, analytische Bein-IK; Bone-Längen unverändert. |
| `SkeletonRetargeter` (+ `Limb`) | `final class` | P1-Welle 32 (`#4837`, Teilumsetzung: nur synthetischer Mixamo-artiger Clip geprüft): Clip-Retargeting über Bone-Mapping und Bind-Referenz, Beinlängen-/Armspannen-Korrektur per IK gegen Fußrutschen. |
| `ComputeSkinningPass` (+ `Backend`) | `final class` | P1-Welle 32 (`#4833`, Teilumsetzung): Skinning vieler Charaktere in einen gemeinsamen Ausgabe-Buffer — Compute (GL 4.3, ungetestet) oder Transform-Feedback-Ersatz (GL 4.1, GPU-Test: `ComputeSkinningPassGpuTest`, 10 Mio. Vertices ≈ 5 ms > 1 ms), CPU-Referenz `skinCpu`. |
| `SlopeMover2D` (+ `Ground2D`, `PolylineGround2D`, `Step`) | `final class` | P1-Welle 25 (`#1048`): kinematische Slope-Normal-Projektion (konstante Horizontalgeschwindigkeit, Ground-Snapping bergauf/bergab) und Step-Up bis `stepHeight` ohne Sprung; steilere Schrägen blockieren, höhere Abbrüche → freier Fall. |
| `OrientToPath` (+ `ClosedPath`, `Pose`) | `final class` | P1-Welle 25 (`#1049`): Tangentenausrichtung (Frenet) für `CentripetalSpline2D`-Mover — entfalteter Winkel ohne Sprung an der Nahtstelle, `closedLoop` mit periodischer Tangente, Winkel-Offset, Glättung, Banking nach Krümmung. |
| `SteeringBehaviors` (+ `Agent`, `Behavior`, `Seek`, `Arrive`, `Flee`, `Pursuit`, `Evade`, `Avoid`, `Obstacle`, `Blender`) | `final class` | P1-Welle 25 (`#1050`): Reynolds-Steering mit gewichteter, abgeschnittener Kraft-Akkumulation; `Arrive` überdämpft (kein Überschwingen innerhalb `slowingRadius`). |
| `AsyncAtlasStreamer` (+ `Tile`, `Backend`, `GlBackend`) | `final class` | P1-Welle 25 (`#1428`): Atlas-Streaming über PBO-Ring und `glFenceSync` — Erzeuger-Queue mit Gegendruck, nicht blockierendes `pump(maxTiles)` im Render-Thread, Segment erst nach signalisierter Fence wiederverwendet (GPU-Test: `AsyncAtlasStreamerGpuTest`). |
| `CompressedTextureLoader` (+ `Ktx2Image`) | `final class` | P1-Welle 25 (`#1429`, Teilumsetzung): BC7-Encoder/Decoder (Modus 6), KTX2-Schreiber (Mip-Kette, seit `#5639`) und -Leser (erstes Level), ohne Supercompression, `psnr`, `bc7Bytes`; ohne Basis Universal, ETC2 (ASTC: `AstcEncoder`). |
| `PostFxComposer` (+ `PassSpec`, `TextureAllocator`, `CountingAllocator`) | `final class` | P1-Welle 26 (`#1431`): Ketten-/Verzweigungs-Engine für Post-FX — `PassSpec` (implizite Kette oder explizite Eingänge), Textdeklaration `parse`/`toDsl` (`pass <name> in=a,b out=x format=RGBA16F enabled=false`, `present <puffer>`), `addPass`/`removePass`/`movePass`/`setEnabled` kompilieren `FrameGraph2D` transaktional neu (~25 µs bei 12 Pässen); Texturpool hält nach jedem Umbau genau die Planbedarfs-Texturen (Leckprüfung über `CountingAllocator`). |
| `ShadowCaster2D` (+ `Light`, `DistanceField`) | `final class` | P1-Welle 26 (`#1432`): 2D-Soft-Shadows aus konvexen Occludern für Punkt-/Richtungslichter — analytisch (`visibility`, Winkelintervall auf Lichtscheibe projiziert, Kreissegment-Anteil) und per Sphere-Tracing im vorzeichenbehafteten JFA-Distanzfeld (`buildDistanceField`, `raymarchedVisibility`), `penumbraAngle`. |
| `LitSpriteMaterial` | `final class` | P1-Welle 26 (`#1433`): 2D-PBR-Sprite-Material — Cook-Torrance mit GGX-`D`, Smith-GGX-`V`, Schlick-Fresnel, Diffus mit `(1−F(n·v))`, HDR-Emission; CPU-Referenz `shade`/`specularBrdf` und GLSL `LIT_FUNCTIONS_GLSL`/`FRAGMENT_GLSL` (GPU-Test: `LitSpriteMaterialGpuTest`). |
| `AutoExposurePass` | `final class` | P1-Welle 26 (`#1434`, Teilumsetzung): 256-Bin-Log2-Luminanz-Histogramm (`buildHistogram`, `binOf`), mittlere Log-Luminanz mit Perzentil-Beschneidung, Ziel-EV, framerate-unabhängige Eye-Adaptation (`update`, getrennte Raten hell/dunkel); GLSL-4.30-Compute (`HISTOGRAM_COMPUTE_GLSL`, hier nicht ausführbar) und lauffähige GL-4.1-Scatter-Variante (`HISTOGRAM_POINT_VERTEX_GLSL`, GPU-Test: `AutoExposureGpuTest`). |
| `ToneMappingPass` (+ `Operator`) | `final class` | P1-Welle 26 (`#1435`, Teilumsetzung): AgX (Rec.-2020-Inset/Outset, Sigmoid-Polynom) und ACES-2.0-Näherung (Tonescale auf Maximumsnorm, Pfad zu Weiß; ohne JMh/Cusp-Tabellen) mit OKLab-Farbtonerhalt (`map`, `oklabHueDegrees`), GLSL `FRAGMENT_GLSL` für `GL_RGBA16F` (GPU-Test: `ToneMappingPassGpuTest`). |
| `LatticeDeformMesh` | `final class` | P1-Welle 26 (`#1436`): `N×M`-Kontrollgitter, bikubische geklemmte B-Spline-Fläche (C2, Ruhelage = Identität), gemeinsames Vertex-Gitter ohne Risse (`vertices`/`indices`), `evaluate`/`derivative`, GLSL-Vertex-Shader `VERTEX_GLSL` mit `RG32F`-Kontrollpunkttextur (GPU-Test: `LatticeDeformMeshGpuTest`). |
| `SkinnedMesh2D` (+ `Mode`, `Rigid2D`) | `final class` | P1-Welle 26 (`#1437`): gewichtetes 2D-Dreiecksnetz-Skinning mit bis zu 4 Knochen je Vertex, `LINEAR_BLEND` oder `DUAL_QUATERNION` (`math.DualQuatSkinning`, Rotation um z); Knochen als starre `Rigid2D(angle, tx, ty)`, `rigidPose(Skeleton2D)`; bei 180° bleibt die Querschnittsbreite mit DQB exakt (LBS kollabiert auf 0). Nur CPU, keine Skalierung. |
| `PixelScalerPipeline` (+ `Pass`, `GlPass`) | `final class` | P1-Welle 26 (`#1438`): vier umschaltbare Upscaling-Pässe `XBRZ`/`SCALEFX`/`OMNISCALE`/`SHARP_BILINEAR` als GLSL-Shader und CPU-Referenz `scaleRgb`; kantengerichtete Eigenentwürfe im Stil der Vorbilder (kein Port): 45°-Eckenschnitt, Achsenkanten, scharfe Bilinear-Rampe. |
| `CrtFilterPass` (+ `Mask`, `Settings`, `GlPass`) | `final class` | P1-Welle 26 (`#1439`): CRT-Pass mit Aperture-Grille/Shadow-Mask, Scanlines, Konvergenz, Halation und Glaswölbung; Maske/Scanlines per analytischer Boxfilter-Integration (`sinc`) und damit moiréfrei bei beliebigem Pixelraster; Shader und CPU-Referenz `apply`. |
| `PaletteDitherPass` (+ `Palette`, `Threshold`, `GlPass`) | `final class` | P1-Welle 26 (`#1440`): Ordered Dithering (Bayer 8×8 oder Void-and-Cluster-Blue-Noise 64×64) auf 16–256-Farb-Hex-Paletten (`Palette.parseHex`); jedes Ausgabepixel ist exakt ein Palettenwert; GPU-Variante mit Paletten-LUT-Textur. |
| `CubeLut3DPass` (+ `Lut`, `GlPass`) | `final class` | P1-Welle 27 (`#1449`): lädt `.cube`-3D-LUTs (`parse`, `toCube`, `identity`) und wendet sie per Tetrahedral-Interpolation auf dem Residuum `LUT − Gitter` an (Identität = 0 Bit Abweichung auf RGB8/HDR, Werte außerhalb der Domain mit Steigung 1 fortgesetzt); CPU-Referenz `applyRgb8`/`applyHdr`, GPU-Variante als `GL_TEXTURE_3D` (`RGB32F`). |
| `WboitPass` (+ `Precision`, `Accumulator`, `GlPass`) | `final class` | P1-Welle 27 (`#1450`): Weighted-Blended OIT (McGuire/Bavoil) ohne Sortierung: `ACCUMULATE_GLSL` für transparente Shader, `GlPass` mit Akkumulations-/Reveal-Zielen (`FLOAT32` Standard, `FLOAT16` sparsam) und Auflösung; CPU-Referenz `Accumulator`, Gewicht `weight`. |
| `DepthPeelingPass` | `final class` | `#1671`: Depth-Peeling transparenter Layer gegen opake Tiefe. |
| `HiZPyramid` (+ `Convention`, `GlBuilder`) | `final class` | P1-Welle 27 (`#1628`): Hi-Z-Tiefenpyramide mit konservativem Fernwert (`max` klassisch, `min` unter Reversed-Z) je 2×2-Block, Größen `max(1, w/2)`; CPU-Referenz `build`, GPU-Aufbau als `R32F`-Mip-Kette (`GlBuilder`, ein Pass je Ebene). |
| `DirectionalSpriteSelector` | `final class` | `#1720`: 8/16-Richtungs-Sprite-Wahl, Wechsel exakt an der Sektorgrenze, Hysterese nur für die Rückkehr. |
| `PlanarShadowProjector` (+ `HeightFunction`, `Plane`) | `final class` | `#1721`: Polygon-Schatten per Scher-Projektion auf die Terrain-Ebene unter der Figur. |
| `PixelSnapCamera3D` (+ `Snap`) | `final class` | `#1722`: rastet die orthografische Kamera im View-Space auf das virtuelle Pixel-Gitter. |
| `MeshSlicer` (+ `Piece`, `Cut`) | `final class` | `#1723`: Ebenenschnitt und Voronoi-Shatter mit wasserdichten Hälften und UV-Deckeln (keine Löcher im Querschnitt). |
| `VirtualShadowMap` (+ `Page`) | `final class` | `#1716`: Clipmap-Stufenwahl und Seiten-Pool (CPU); rendert selbst keine Schattenseiten. |
| `SubsurfaceBlurPass` | `final class` | `#1696`: separabler SSSSS-Pass mit Material-Maske (GL). |
| `LutZoneGrading` (+ `Zone`, `GlPass`) | `final class` | `#1710`: 32³-LUT-Grading (trilinear auf dem Residuum) mit Überblendung je Kamera-Zone. |
| `DebugVisualizerPass` (+ `Mode`, `Inputs`) | `final class` | `#1711`: Cluster-Heatmap, Cascade-Bänder, Hi-Z-Mip per Uniform; ohne `kagayaki.debug` nicht im Graphen. |
| `ParallaxOcclusionPass` | `final class` | `#1718`: POM mit Selbstschatten und Silhouette (GL). |
| `SpecularOcclusion` (+ `Sample`) | `final class` | `#1719`: Bent-Normal-Bake (CPU) und Kegelschnitt-Specular-Occlusion (CPU und GLSL). |
| `TransmissionPass` (+ `Glass`) | `final class` | `#1717`: Screen-Space-Refraktion nach `KHR_materials_transmission`/`volume` auf Halbauflösungs-Mips. |
| `DdgiProbeGrid` (+ `Box`) | `final class` | `#1714`: Probe-Gitter mit Oktaeder-Atlanten und Chebyshev-Cutoff; Tracing auf der CPU, Sampling CPU/GLSL. |
| `LightPropagationVolume` (+ `Vpl`) | `final class` | `#1713`: SH-L1-LPV, Ausbreitung auf der CPU, Auswertung per GLSL. |
| `ScreenSpaceGiPass` | `final class` | `#1715`: SSGI mit Zeit-/Raumfilter (GL). |
| `VolumetricCloudPass` (+ `View`) | `final class` | `#1712`: Wolken-Raymarching mit 4×4-Reprojektion und Bodenschattenkarte (GL). |
| `HiZOcclusionCuller` (+ `Occludee`, `Renderer`, `FrameStats`, `SoftwareRenderer`) | `final class` | P1-Welle 27 (`#1629`): zweiphasiges Hi-Z-Occlusion-Culling — Phase 1 gegen den Vorframe-Hi-Z, Hi-Z-Update, Phase 2 für neu enthüllte Nachzügler; konservativer AABB-Test `isOccluded`, `SoftwareRenderer` als Headless-Referenz auf `ReversedZDepth.DepthBuffer`. |
| `PcssShadow` (+ `Settings`, `ShadowMap`) | `final class` | P1-Welle 27 (`#1630`): Percentage-Closer Soft Shadows mit Blocker-Search und Poisson-Disk-PCF (128 Taps); Penumbra ∝ Okkluder-Empfänger-Abstand (orthografisch bzw. perspektivisch); CPU-Referenz `shadow` und GLSL-Baustein `glsl`. |
| `PbrLighting` (+ `Surface`, `Light`) | `final class` | P1-Welle 27 (`#1631`): gemeinsame Cook-Torrance-GGX-Beleuchtung für Forward+ und Deferred-Hybrid (Punktlichter über das Clustergitter), CPU-Referenz `shade` und GLSL-Baustein `GLSL`. |
| `AnisotropicSpecular` | `final class` | `#1679`: anisotroper GGX-Term (`anisotropy -1..1`). |
| `GBufferPacking` | `final class` | P1-Welle 27 (`#1631`): G-Buffer-Layout `RGB10_A2` (Albedo) + `RGBA16F` (Oktaeder-Normale, Roughness, Metallic) + `RGBA16F` (Emissive, AO); `encodeOctahedral`/`decodeOctahedral`, quantisierendes `pack`/`unpack`, GLSL-Baustein. |
| `DeferredHybridPath` (+ `RenderPath`) | `final class` | P1-Welle 27 (`#1631`): plant den Render-Graph (`FrameGraph3D`) für `FORWARD_PLUS` bzw. `DEFERRED_HYBRID` mit gemeinsamem Transparenz-/Tonemap-Teil; Pfadwechsel = neuer Plan über denselben Baukasten. |
| `DeferredHybridRenderer` | `final class` | P1-Welle 27 (`#1631`): GL-4.1-Ausführung beider Pfade (echte G-Buffer-Ziele, Tiefenrekonstruktion, Forward-Pass für Transparenzen mit Backface-Culling) als Pass-Callbacks für `DeferredHybridPath.plan`. |
| `RenderTargetPool` (+ `Desc`, `Target`, `Backend`, `GlBackend`) | `final class` | P1-Welle 26 (`#1446`): Transient-Target-Allocator — aliasiert Targets gleicher Beschreibung mit disjunkten Pass-Intervallen auf ein Backing (auch aus `FrameGraph2D.Compiled`) und gibt Backings nach 3 inaktiven Frames frei; `GlBackend` mit echten Texturen/FBOs. |
| `ShaderUniformLayout` (+ `Block`, `Member`, `GlslType`, `MaterialDecl`, `MaterialBinding`, `ShaderLayoutException`) | `final class` | P1-Welle 26 (`#1447`): liest `std140`/`std430`-Blocklayouts aus SPIR-V-Binärmodulen (eigener Parser, ohne Bibliothek) und bindet `define material <n> block <B> @->{ typ name = wert; }<<` typgeprüft; Typabweichung → `KGY-SHD-104`, unbekanntes Member/Block → `KGY-SHD-105`, ungültiges SPIR-V → `KGY-SHD-101`; `pack` schreibt Werte ins Blocklayout. |
| `SpritePixelDepthOffset` (+ `GlPass`) | `final class` | P1-Welle 27 (`#1632`): 2.5D-Pixel-Depth-Offset für Sprite-Billboards — Offset-Textur je Fragment verschiebt die View-Tiefe (`z0 + o·maxOffset`), der Shader schreibt `gl_FragDepth`; die 3D-Depth-Maske (z. B. Wasser) schneidet die Füße pixelgenau ab; CPU-Referenz `windowDepth`/`fragmentDepth`/`visible`. |
| `BillboardShadowProxy` (+ `AlphaMask`, `Sprite`, `Proxy`, `GlPass`) | `final class` | P1-Welle 27 (`#1633`): lichtausgerichtete Alpha-Test-Proxy-Ebene für 2D-Charaktere als `CascadedShadowMaps.CasterScene` (Normale folgt dem Sonnenazimut, Cutout aus der Sprite-Alpha); `GlPass` zeichnet den Proxy mit Alpha-Test in jeden Cascade-Tiefenpuffer. |
| `BillboardOrientation` | `final class` | `#1669`: sphärische und Y-gesperrte Billboards, Z-Bias-Sortierung. |
| `GroundShadowDecal` | `record` | `#1670`: Boden-Kontaktschatten mit Höhen-Falloff. |
| `FroxelVolumetricFog` (+ `Camera`, `Medium`, `DirectionalLight`, `PointLight`, `SpotLight`, `Lights`, `GlPass`) | `final class` | P1-Welle 27 (`#1634`): 160×90×64-Froxel-Volumetric-Fog — Inject (Henyey-Greenstein für Direkt-/Punkt-/Spotlichter, Halton-Jitter, Temporal-EMA mit Reprojektion), Integrate (Front-to-back, MRT-Carry), Composite; `GlPass` mit geschichtetem Rendern in `RGBA16F`-3D-Texturen (Apple M3: ~0,8 ms/Frame), CPU-Referenz inkl. `referenceRay`. |
| `LocalFogVolume` | `record` | `#1675`: orientiertes Bodennebel-Volumen; `GlPass.setLocalVolumes`, Spot-Schatten `setSpotShadow` (`#1674`). |
| `BoxProjectedProbes` (+ `Probe`, `Tracer`, `Capture`) | `final class` | P1-Welle 27 (`#1635`): parallax-korrigierte Box-Projected-Reflection-Probes — `parallaxCorrect` (Strahl gegen Proxy-AABB), glatte Proxy-Gewichte (`weight`, `weights` mit Fallback-Anteil), `capture` einer Cubemap mit Trefferstrecke, `reflection` über überlappende Probes. |
| `ReflectionProbeBaker` | `final class` | `#1678`: Cubemap-Neuberechnung, eine Seite je Frame. |
| `SplitSumIbl` (+ `EnvSampler`, `PrefilteredCube`, `GlUpload`) | `final class` | P1-Welle 27 (`#1636`): Split-Sum-PBR — GGX-importance-gesampelte Specular-Mipmaps (`prefilter`), `RG16F`-DFG-Tabelle (`buildDfgLut`, Hammersley), Energiekompensation der Mehrfachstreuung (`specular`), GLSL `splitSumSpecular`; `GlUpload` lädt `RG16F`-LUT und `RGB16F`-Cubemap. |
| `TemporalAntiAliasing` (+ `Params`, `GlPass`) | `final class` | P1-Welle 27 (`#1637`): TAA mit Halton-(2,3)-Jitter (`jitter`, `applyJitter`), Velocity-Reprojektion (Catmull-Rom) und YCoCg-Variance-Clipping (`resolve`, GLSL-Pendant als `GlPass`). |
| `AnalogFilmPass` | `final class` | Kapitel 3 (`#1501`): Korn, Halation nur an starken Kanten, Gate-Weave. |
| `AtlasGutterGenerator` | `final class` | Kapitel 3 (`#1502`): 8-px-Extrusion und Ausrichtung für Atlas-Mipmaps. |
| `DynamicScalePass` | `final class` | Kapitel 3 (`#1503`): Szenen-FBO 50–100 % (Ziel 15 ms), UI nativ. |
| `BindlessTexturePool` | `final class` | Kapitel 3 (`#1504`): Bindless-Handles bzw. Texture2DArray-Fallback. |
| `GlStateTracker` | `final class` | Kapitel 3 (`#1505`): State-Cache für Programm, FBO, Blend. |
| `AtlasDefragmenter` | `final class` | Kapitel 3 (`#1506`): Inkrementelle Neupackung mit Pixelbudget. |
| `FrontToBackSorter` | `final class` | Kapitel 3 (`#1507`): Opak vorn→hinten, transparent hinten→vorn. |
| `RenderGraphProfiler` | `final class` | Kapitel 3 (`#1508`): GPU-Zeit, Draws, Overdraw, VRAM je Pass, HUD-Zeilen. |
| `GpuDebugMarker` | `final class` | Kapitel 3 (`#1510`): `KHR_debug`/Debug-Utils-Gruppen (macOS-GL: wirkungslos). |
| `VirtualTileMap2D` | `final class` | Kapitel 3 (`#1512`): 32K-Karte, Kachel-Pool, Indirection und Feedback. |
| `Taa2DPass` | `final class` | Kapitel 3 (`#1513`): 2D-Jitter und Historie auf `TemporalAntiAliasing`. |
| `VelocityBuffer2D` | `final class` | Kapitel 3 (`#1514`): Bewegungsvektoren in Pixeln (`RG32F`). |
| `ObjectMotionBlurPass` | `final class` | Kapitel 3 (`#1515`): Sprite-Unschärfe entlang des Bewegungsvektors. |
| `LaplacianToneMap` | `final class` | Kapitel 3 (`#1516`): Lokales Tone-Mapping über Laplace-Pyramide. |
| `PassGl` | `final class` | Kapitel 3 (intern): Gemeinsame GL-Hilfen dieser Pässe. |
| `HdrAutoExposurePipeline` | `final class` | P1-Welle 28 (`#1647`): 64-Bin-Log2-Luminanzhistogramm (`buildHistogram`, `binOf`), Ziel-EV, exponentielle Augen-Adaption mit `adaptSpeed` (framerate-unabhängig), AgX-Tone-Mapping über `ToneMappingPass` (`toneMap`). |
| `PortalSectorCuller` (+ `Aabb`, `Result`) | `final class` | P1-Welle 28 (`#1648`): Sektoren, Meshes und rechteckige Portale (`setPortalOpen` für Türen); rekursive Frustum-Beschneidung durch Portale (`cull`), Zyklenschutz, Tiefenlimit. |
| `ContactShadowPass` | `final class` | P1-Welle 28 (`#1651`): 8-Schritt-Micro-Raymarch im linearen Tiefenpuffer Richtung Hauptlicht (`visibility`, `render`), GLSL `FRAGMENT_GLSL` (GPU-Test: `ContactShadowPassGpuTest`). |
| `UiDrawListCompiler` (+ `Item`, `Scissor`, `Batch`, `DrawList`, `DrawBackend`) | `final class` | P1-Welle 28 (`#1831`): sortiert UI-Quads/Glyphs/Vektoren nach Z-Layer, Scissor, Atlas-ID und erzeugt Vertex-/Indexpuffer plus `DrawElementsIndirectCommand`s; ein Multi-Draw je Zustandsgruppe (`compile`, `submit`). |
| `GlUiDrawBackend` | `final class` | GL-3.3-Backend zum Compiler, je Gruppe ein `glMultiDrawElementsBaseVertex`. Die Screens/Widgets des Spiels nutzen nicht die DrawList, sondern das Batching in `RenderPipeline2D` (`#1831`, siehe unten). |
| `SvgIconCache` | `final class` | `#1885`: rastert `<path>`-Icons (`M L Q C A Z`, nur Füllung, `nonzero`) aus dem Projekt in der physischen Zielgröße in einen `DynamicTextureAtlas` (`region`, `textureId`). |
| `UiOverdrawHeatmapPass` | `final class` | `#1887`: UI-Overdraw als Heatmap Blau (1x) bis Rot (ab 6x); `RenderPipeline2D.beginUiOverdraw`/`endUiOverdraw`, im Spiel F3 (nur Studio-Modus). |
| `FrostedGlassPass` | `final class` | `#1912` (offen, GPU-Zeit unbelegt): Milchglas-Rechteck aus vier Dual-Kawase-Pässen (Shader von `DualKawaseBlurPass`). |
| `SdfUiBoxShader` (+ `Box`) | `final class` | `#1913`: Rechtecke/Squircles mit Verlauf, gestricheltem Rahmen, Innen- und Schlagschatten, ein instanziierter Draw-Call. |
| `VectorPathUiCanvas` (+ `FillRule`) | `final class` | `#1914`: Bézier, Bögen, Polygone und Linien mit analytischer Deckung je Pixel (ohne Triangulierung). |
| `LinearSrgbUiCompositor` | `final class` | `#1934`: Verläufe und Transparenz in linearer `RGBA16F`-Ebene, sRGB-Ausgabe mit Gamut-Mapping. |
| `UiLayerPass` (+ `Effect`) | `final class` | `#1922`/`#1949`: Zwischenebene für UI-Teilbäume mit Post-Effekt oder Alpha-Maske. |
| `RoundedScissorStack` (+ `Clip`) | `final class` | P1-Welle 28 (`#1832`): unbegrenzt tiefer Stack aus Scissor-Rechtecken mit Eckenradius; Hardware-Scissor (`scissor`) plus Fragment-Shader-Maske `FRAGMENT_GLSL` über Datentextur (`shaderData`), CPU-Referenz `containsPixel` (GPU-Test: `RoundedScissorStackGpuTest`). |
| `ScreenSpaceReflections` (+ `Camera`, `Ray`, `Hit`, `GlPass`) | `final class` | P1-Welle 28 (`#1638`): SSR mit Hi-Z-Raymarching — Bildschirmraum-Strahl (`setup`, linear in Pixel und `1/z`) wird adaptiv durch die Nächste-Tiefe-Pyramide (`HiZPyramid` mit `REVERSED_Z` über linearer Tiefe) marschiert (`trace`, exakter Schnitt, keine Treppenstufen), `confidence` blendet an Bildrand/Verdeckung weich aus, `blend` mischt auf `BoxProjectedProbes`, `temporal` = TAA-Resolve; GLSL `TRACE_GLSL`, GPU-Pass `GlPass`. |
| `FramingTransposer` (+ `Settings`) | `final class` | P1-Welle 28 (`#1639`): Cinemachine-artiger Framing-Transposer — Dead-Zone (Kamera bitgenau unverändert), gedämpfte Soft-Zone (`1−e^(−dt/damping)`), harte Klemmung außerhalb der Soft-Zone, geschwindigkeitsbasierte Look-Ahead-Prädiktion; arbeitet auf `VirtualCamera.State`. |
| `TargetGroupFraming` (+ `Member`, `Sphere`, `Settings`, `Mode`) | `final class` | P1-Welle 28 (`#1640`): TargetGroup-Kamera — gewichtete Bounding-Sphere (`boundingSphere`), exakt je Akteur gelöster Abstand/FOV für den Safe-Frame (`DOLLY`/`FOV`), Vergrößern sofort, Verkleinern gedämpft; `saturated()` bei erreichten Grenzen. |
| `AtmosphereLuts` | `final class` | Kapitel 4 (`#1652`): Transmittance-, Multi-Scattering-, Sky-View- und Aerial-Perspective-LUTs (GL 4.1). |
| `BlendListCamera` (+ `Shot`) | `final class` | Kapitel 4 (`#1665`): Shot-Sequenz mit Haltezeit, Blend-Kurve und einmaligem End-Signal. |
| `CameraAimComposer` | `final class` | Kapitel 4 (`#1658`): gedämpfter Yaw/Pitch-Composer auf eine Bildschirmposition. |
| `CameraConfiner` | `final class` | Kapitel 4 (`#1663`): hält Auge und Near-Plane in Box, Polygon; verengt notfalls das Sichtfeld. |
| `CameraImpulse` (+ `Source`, `Listener`, `Offset`) | `final class` | Kapitel 4 (`#1662`): abklingende 6D-Kameraimpulse mit Reichweite. |
| `ClearShotSelector` (+ `Occlusion`) | `final class` | Kapitel 4 (`#1661`): Kamerawechsel bei verdeckter Sichtlinie. |
| `DollyCameraTracker` | `final class` | Kapitel 4 (`#1659`): Zielprojektion auf einen `DollySpline` mit Versatz. |
| `FreeLookRig` (+ `Ring`) | `final class` | Kapitel 4 (`#1660`): Orbitkamera mit drei C1-stetig verbundenen Ringen. |
| `GltfMaterialExtensions` | `record` | Kapitel 4 (`#1654`): Daten von `KHR_materials_clearcoat`, `sheen`, `iridescence`. |
| `LayeredPbr` (+ `Layers`) | `final class` | Kapitel 4 (`#1654`): Clearcoat-, Sheen- und Iridescence-BRDF (CPU und GLSL). |
| `LodGroupSelector` | `final class` | Kapitel 4 (`#1655`): LOD-Wahl nach Bildschirmhöhen-Anteil und Quality-Bias. |
| `MixingCamera` | `final class` | Kapitel 4 (`#1664`): gewichtete Mischung von bis zu acht Kameras. |
| `DitheredLodCrossfade` (+ `Selection`) | `final class` | P1-Welle 28 (`#1641`): Screen-Door-LOD-Crossfade mit 4×4-Bayer — `keepNear`/`keepFar` sind komplementär, `select` liefert Stufen und Übergang `t` über das Band um die LOD-Grenze; GLSL `FRAGMENT_GLSL` (`ditherKeep`). |
| `PointLightShadowAtlas` (+ `Light`, `Settings`, `Tile`, `Entry`, `Result`) | `final class` | P1-Welle 28 (`#1645`): fester 4096×4096-Atlas für Punktlicht-Cubemaps — 6 Kacheln je Licht (512/256/128 px nach Entfernung), Herabstufung der fernsten Lichter statt Überlauf, ausgerichtete Packung auf 128-px-Raster (`allocate`), `atlasTexel` für den Zugriff. |
| `SpriteNormalRimLighting` (+ `Params`, `Light`, `Sprite`, `GlPass`) | `final class` | P1-Welle 28 (`#1646`): 2.5D-Sprite-Beleuchtung mit Tangent-Space-Normal-Map, Emissive-Maske und tiefengeprüftem Rim aus 3D-Punktlichtern (`render` als CPU-Referenz, GLSL `FRAGMENT_SHADER_GLSL`, GPU-Pass `GlPass`). |
| `FontFeatureSet` | `final class` | P1-Welle 29 (`#2649`): unveränderliche OpenType-Feature-Menge (`parse("smcp,onum,-liga,tnum=0")`, `of`, `with`, `isEnabled`/`isDisabled`, `enabledTags`, `toSpec`); wirkt über `TextShaper.shape(text, script, dir, features)` auf GSUB/GPOS (`smcp`, `onum`, `tnum`, `pnum`, `frac` als Single-Substitution, `dlig`/`liga`, `-kern`); Inline-Tag `{ot=smcp,onum}…{/ot}` setzt `TextStyle.otFeatures`. |
| `VariationAxisSettings` | `final class` | P1-Welle 29 (`#2637`): Achsenwerte einer Variable-Font-Instanz (`parse("wght:650,wdth:90")`, `of`, `with`, `get`, `lerp`, `toSpec`); Inline-Tag `{axis=wght:650}…{/axis}` setzt `TextStyle.axisSettings`. |
| `VariableFont` (+ `Axis`, `GlyphInstance`) | `final class` | P1-Welle 29 (`#2637`): reiner Java-Interpolator für `fvar`/`avar`/`gvar` (Shared-/private Punkte, Shared-/eingebettete Tupel, Intermediate-Regionen, IUP, Phantompunkte); `instance(glyphId, settings)` liefert Umriss + Vorschub; kein `HVAR`/`MVAR`, Composite-Glyphen ohne Deltas. |
| `VariableGlyphCache` | `final class` | P1-Welle 29 (`#2637`): LRU-Cache interpolierter Glyphen mit Achsen-Quantisierung (`quantum`), Zähler `hits`/`misses`/`evictions`. |
| `FontCascadeResolver` (+ `Role`, `FontSlot`, `Segment`, `PositionedGlyph`, `Layout`) | `final class` | P1-Welle 29 (`#2636`): gewichtete Fallback-Kaskade `Primary → CJK → Arabic → Emoji → LastResort` auf Grapheme-Cluster-Ebene mit Script-Block-Affinität, Bidi-Läufen (`UnicodeBidiAlgorithm`), `OpenTypeShaper` je Lauf und gemeinsamer Grundlinie (`y = 0`, Ascent/Descent = Maximum). |
| `GlyphAtlas` (+ `Format`, `PageStorage`, `GlyphRegion`, `CompactionResult`) | `final class` | P1-Welle 29 (`#2647`): LRU-Glyphenatlas (R8/RGBA8, 2048²-Seiten, Shelf-Packing, 1-px-Rand) mit striktem Byte-Budget (`Seiten × Bytes < Budget`), Verdrängungs-Listener, `compact()` (höhensortiertes Neupacken über CPU-Schatten, leere Seiten werden freigegeben). |
| `GlyphAtlasGlStorage` | `final class` | P1-Welle 29 (`#2647`): `GlyphAtlas.PageStorage` mit echten `GL_TEXTURE_2D`-Seiten (`R8`/`RGBA8`). |
| `OutlineRasterizer` | `final class` | P1-Welle 29 (`#2651`): reiner Java-Rasterisierer (quadratische Konturen, exakte Flächenabdeckung per Akkumulation). |
| `BezierTessellator` | `final class` | `#1549`: zoomabhängige Tessellierung von Bézierkurven (Sehnenabweichung < 0,5 px). |
| `FractureMeshSplitter` (+ `Shard`) | `final class` / `record` | `#1550`: Voronoi-Zerlegung eines Sprites in triangulierte Scherben mit UVs, Schwerpunkt, Fläche, Trägheit. |
| `FullscreenProgram` | `final class` (paketintern) | Vollbild-Pass-Hilfe der Stilisierungs-Pässe. |
| `DaltonizePass` (+ `GlPass`) | `final class` | `#1558`: Daltonisierung mit Helligkeitstrennung (Kontrast ≥ 4,5:1 zwischen verwechselbaren Seiten). |
| `VhsGlitchPass` (+ `GlPass`) | `final class` | `#1538`: VHS-/Datamosh-Preset als Composer-Pass; Intensität 0 umgeht ihn (`PostFxComposer.bypassWhenDisabled`). |
| `WatercolorPostPass` (+ `GlPass`) | `final class` | `#1539`: Kuwahara, Pigment-Randsaum, Papierfaser, UI-Maske. |
| `HatchingShader2D` (+ `GlPass`) | `final class` | `#1540`: sechs verschachtelte Schraffur-Stufen mit stufenlosem Übergang. |
| `ScaleFxPass` (+ `GlPass`) | `final class` | `#1541`: 9er-Nachbarschafts-Eckenerkennung (4×) plus Jinc2-Resampling mit Anti-Ringing. |
| `StochasticAlphaPass` (+ `GlPass`) | `final class` | `#1543`: temporal geditherte Alpha-Schwelle für Schattenwerfer, Glättung per TAA. |
| `Hdr10OutputPass` (+ `Mode`, `Display`, `GlPass`) | `final class` | `#1544` (Teilumsetzung): Rec.2020-PQ-Signal bzw. sRGB8 je Monitor; keine echte HDR-Ausgabe unter OpenGL. |
| `DeepParallaxCard` (+ `GlPass`) | `final class` | `#1551`: Steep-Parallax-Raymarching innerhalb eines Portraits. |
| `SelectiveFxMask` (+ `Effect`, `GlPass`) | `final class` | `#1553`: Effekte nur auf gewählte Ebenen/Figuren per ID-Puffer. |
| `GpuImageDiff` (+ `Result`, `GlPass`) | `final class` | `#1554`: SSIM/PSNR/Delta-Heatmap per Fragment-Shader, Exit-Code und Koordinaten für CI. |
| `ColorGlyphDecoder` (+ `Kind`, `ColorBitmap`) | `final class` | P1-Welle 29 (`#2651`): dekodiert `COLR` v0/v1 (`PaintColrLayers`/`Solid`/`LinearGradient`/`Glyph`/`ColrGlyph`) mit `CPAL`, `CBLC`/`CBDT` (PNG, Formate 17/18) und `sbix` zu vormultiplizierten RGBA8-Bitmaps; andere Paint-Formate werden gezählt (`unsupportedPaintCount`). |
| `ColorTextBatch` | `final class` | P1-Welle 29 (`#2651`): Text- und Farb-Emoji-Batch über einen `RGBA8`-`GlyphAtlas`; ein instanzierter Draw-Call je Atlas-Seite, vormultipliziertes Blending (keine Alpha-Halos), `addLayout` für `FontCascadeResolver.Layout`. |
| `DebugLineBuffer` (+ `BodyState`) | `final class` | P1-Welle 29 (`#3650`): fester CPU-Linienpuffer (24 Byte je Linie) mit Helfern für Kreis, Box, Vieleck, AABB, Kontakt+Normale, Sleep- und Tiefen-Farbcodierung; Überlauf wird gezählt statt realloziert. |
| `PhysicsDebugRenderer` | `final class` | P1-Welle 29 (`#3650`): zeichnet einen `DebugLineBuffer` mit einem `GL_LINES`-Draw-Call; GPU-Puffer einmalig angelegt, danach nur `glBufferSubData` (`bufferAllocations() == 1`). Die Anbindung an `physics` (Körper → Linien) liegt bewusst nicht in `graphics` (Architektur-Guard). |
| `TimeScrubCursor` (+ `Trajectory`) | `final class` | Kapitel 1, Ziel `#1189`: Spline-Scrubbing über ganzzahlige Ticks; Objektkoordinaten sind reine Funktionen der Zeit, Vor- und Rückspulen driftet nicht. |
| `ChaikinPathSmoother` (+ `BlockedCell`) | `final class` | Kapitel 1, Ziel `#1190`: Chaikin-Corner-Cutting für Gitterpfade; ein Schnitt wird nur übernommen, wenn kein Segment das offene Innere einer gesperrten Zelle schneidet (exakter Liang-Barsky-Test), sonst halbierter Schnitt oder unveränderter Pfad. |
| `TargetLockOrbit` | `final class` | Kapitel 1, Ziel `#1191`: Strafe-Umkreisung um ein Ziel mit konstantem Abstand (Position aus dem Winkel, kein Euler-Drift); Blickrichtung zeigt exakt auf das Ziel. |
| `ShadowSkewTransform` | `final class` | Kapitel 1, Ziel `#1187`: Schattenmatrix (`KagayakiMath2D.Mat3x2`) mit linear mit der Sprunghöhe schrumpfender Skalierung, Verschiebung entlang des Lichtstrahls und Scherung entlang der Bewegung. |
| `JerkBoundedProfile` | `final class` | Kapitel 1, Ziel `#1212`: ruckbegrenzte 7-Phasen-S-Kurve von Ruhe zu Ruhe entlang einer Geraden; Spitzengeschwindigkeit per Bisektion, wenn `vMax` nicht erreichbar ist. Keine Krümmung. |
| `SpaceTimePlanner` (+ `Move`, `Step`, `Hazard`) | `final class` | Kapitel 1, Ziel `#1214`: Raumzeit-Suche über `(x, y, t)` mit WAIT/WALK/SPRINT, kontinuierliche Gefahrenprüfung entlang jeder Bewegung, früheste Ankunft. |
| `ConflictBasedSearch` | `final class` | Kapitel 1, Ziel `#1216`: CBS mit Vertex- und Kanten-Constraints, Agenten bleiben am Ziel stehen; Niedrigebene als zeitexpandierte Breitensuche (eigene Implementierung, nicht `SpaceTimePlanner`), Referenz `jointOptimalSumOfCosts`. |
| `SocketKinematicEmitter` (+ `Particle`) | `final class` | Kapitel 1, Ziel `#1192`: an einen bewegten Socket gebundener Emitter; Weltgeschwindigkeit per Rückwärtsdifferenz, erster Frame ohne Geschwindigkeit, Normalen-Emission entlang Bahntangenten. |
| `NavDebugOverlay` | `final class` | Kapitel 1, Ziel `#1188`: Debug-Overlay für NavMesh-Traversierungen (Häufigkeit, Flussvektoren, Engstellen); reiner Beobachter, ohne Aktivierung keine Aufzeichnung und keine Linien. |
| `PolicyInferenceBridge` | `final class` | Kapitel 1, Ziel `#1211`: deterministisches flaches MLP (ReLU, lineare Ausgabe) für Policy-Inferenz ohne Allokation pro Tick; kein ONNX-Import. |
| `MuscleCageDeformer` | `final class` | Kapitel 1, Ziel `#1215`: Muskelwölbung auf einem geschlossenen 2D-Cage mit Gauß-Profil und glattem Winkelverlauf; Flächenerhaltung per Bisektion des Skalierungsfaktors um den Schwerpunkt. |
| `XpbdParticleSolver2D` | `final class` | Kapitel 1, Ziel `#1213`: 2D-XPBD für Partikelfluide mit Substepping, unilateraler Dichte-Constraint, flachem Zellgitter und Ruhedichte aus der Startanordnung; eigener Solver, weil `physics.XpbdSolver` aus `graphics` nicht importierbar ist (Architektur-Guard). |
| `MotionMatchingDatabase` | `final class` | Kapitel 1, Ziel `#1210`: 2D-Motion-Matching über normierte, gewichtete Merkmalsvektoren; Brute-Force-Argmin pro Frame, keine Übergangskanten. |
| `PortalFrustumClipper` (+ `Pass`, `Plan`) | `final class` | P1-Welle 30 (`#3844`): Render-Plan aus `PortalSectorCuller` — je durchquertem Portal ein `Pass` (Sektor, Tiefe = Stencil-Referenz, Meshes im verengten Sichtkegel), `Plan.discarded()` = alle nie gezeichneten Meshes (hinter Wänden/geschlossenen Portalen/Kamera). `PortalSectorCuller` hat dafür paketinterne `walk`/`allMeshIds`. |
| `PortalStencilPass` (+ `Phase`, `Step`) | `final class` | P1-Welle 30 (`#3844`): Stencil-/Tiefen-Maskierung je Portal-Rekursion (`MARK_PORTAL` INCR, `CLEAR_DEPTH`, `DRAW_SECTOR` mit `stencil == d+1`, `RESTORE_DEPTH` DECR); `steps(depth)`, GL-`apply`/`reset`. |
| `LightProbeScene` (+ `Rgb`, `Sphere`, `Box`) | `final class` | P1-Welle 30 (`#3850`): analytische Strahlungs-Szene (Himmelsverlauf + Sonnenglanz, ≤ 8 Kugeln/Quader, ein Bounce), `radiance`, `isSolid`. |
| `LightProbeGrid` | `final class` | P1-Welle 30 (`#3850`): L2-SH-Probe-Gitter einer Welt-Zelle (`forCell` zellzentriert, `fillInvalid` für Probes in Geometrie, trilinear + Cosinus-Kernel `diffuse`). |
| `LightProbeBaker` | `final class` | P1-Welle 30 (`#3850`): CPU-Referenz (512 Fibonacci-Strahlen, SH-Basis `basis`, `bakeProbe`, `bake`). |
| `LightProbeGlBaker` | `final class` | P1-Welle 30 (`#3850`): GPU-Baker (GL 3.3/4.1, ein Fullscreen-Draw in `RGBA32F`, Fragment je Probe×Koeffizient), `FRAGMENT_GLSL`, `bake`. |
| `PipelineBackend` | `interface` | P1-Welle 30 (`#4628`): SPI für Pipeline-Erzeugung und `VkPipelineCache`-Daten (`gpuUuid`, `driverVersion`, `loadCache`, `cacheData`, `createPipeline`). |
| `PipelineLibraryBackend` (+ `Part`) | `interface` | P1-Welle 30 (`#4629`): `VK_EXT_graphics_pipeline_library`-SPI (`compilePart`, `link`, `supportsGraphicsPipelineLibrary`). |
| `SimulatedPipelineCompiler` | `final class` | P1-Welle 30 (`#4628`, `#4629`): headless Referenz-Backend mit synthetischer CPU-Compile-Last (kein echtes Vulkan), serialisiertes Cache-Verzeichnis, Zähler. |
| `PipelineCacheStore` (+ `Status`, `LoadResult`) | `final class` | P1-Welle 30 (`#4628`): `.kagcache/pipelines.bin` pro GPU-UUID + Treiberversion (Magic, Format, CRC-32), atomar geschrieben, bei Mismatch/Korruption verworfen; `restore`/`persist`. |
| `PipelineLibraryLinker` (+ `Material`, `Linked`) | `final class` | P1-Welle 30 (`#4629`): vier Pipeline-Teile je Schlüssel einmal kompilieren (`precompile`), Permutationen per `link` (Rückfall monolithisch ohne Extension). |
| `VkDebugMessenger` (+ `Severity`, `MessageType`, `ObjectRef`, `Message`, `ProblemEntry`, `ProblemsSink`) | `final class` | P1-Welle 30 (`#4631`): `VK_EXT_debug_utils`-Router → `EngineLogger` (Kategorie „Vulkan“) und Problems-Panel-Senke ab Mindest-Schweregrad, Objektnamen, Callstack-Hash, Deduplizierung mit Zähler. |
| `SimulatedValidationLayer` | `final class` | P1-Welle 30 (`#4631`): headless Image-Layout-Prüfung (`cmdImageBarrier`) → `VUID-VkImageMemoryBarrier-oldLayout-01197` über den Messenger. |
| `SwapchainDriver` (+ `PresentMode`, `ColorSpace`, `SurfaceFormat`, `SurfaceCapabilities`, `SwapchainCreateInfo`, `Result`, `Acquired`) | `interface` | P1-Welle 30 (`#4632`): `VK_KHR_swapchain`-SPI (Formate, Modi, Fähigkeiten, `createSwapchain`, `acquire(timeout)`, `present`, `destroySwapchain`). |
| `SimulatedSwapchainDriver` | `final class` | P1-Welle 30 (`#4632`): headless Surface mit veränderlicher Größe, `OUT_OF_DATE`/`SUBOPTIMAL`/`TIMEOUT`, Buchführung von Swapchains/Images/Bytes. |
| `VkSwapchainManager` (+ `Status`, `Frame`) | `final class` | P1-Welle 30 (`#4632`): Recreate-on-Resize, Present-Modus-Rückfall auf FIFO, HDR10/scRGB-Wahl, Minimierung ohne Deadlock (`SKIPPED`, nur endliche Acquire-Fristen). |
| `TilemapChunkMeshBaker` (+ `Atlas`, `Quad`, `Mesh`) | `final class` | P1-Welle 30 (`#3831`): Tile-Chunk → Vertex-/Indexpuffer mit Greedy-Quad-Merging (`greedyMerge`), lokalen Wiederholungs-UVs und Half-Texel-Inset-UV-Box je Quad; GLSL-Shader `VERTEX_SHADER_GLSL`/`FRAGMENT_SHADER_GLSL` (fract + Klemmen auf Inset-Box, nahtlos auch bei Subpixel-Kamera). |
| `TerrainHoleMask` | `final class` | P1-Welle 30 (`#3839`): Bit je Höhenkarten-Zelle (`R32UI`-Layout `words()`), `isHole`/`isHoleAt` (auch als `HeightfieldShape.HoleCells` nutzbar), GLSL `FRAGMENT_SHADER_GLSL` mit `discard` anhand exakter Weltzelle; `CdlodTerrainRenderer.setHoleMask` aktiviert sie. |
| `GeometryClipmap` (+ `HeightSource`, `UploadSink`) | `final class` | P1-Welle 30 (`#3836`): geschachtelte Clipmap-Ebenen (Fenster `size²`, auf 2·Rasterabstand gerastet), toroidale Adressierung (`texel`), `update` liefert nur eintretende L-Streifen (≤ 4 Rechtecke je Streifen) an eine `UploadSink`; `ringInnerMin/Max`, `TOROIDAL_FETCH_GLSL`. |
| `GlGeometryClipmap` | `final class` | P1-Welle 30 (`#3836`): `R32F`-Höhen- und `RG32F`-Normalen-Texturen je Ebene, `upload` per `glTexSubImage2D` aus direkten Stagingpuffern (der `float[]`-Overload kopiert jedes Mal das ganze Array). |
| `HeightGrid` | `record` | P1-Welle 30 (`#3834`): importierte Höhenkarte (`float`-Werte, `integerSource`, `toR16` verlustfrei umkehrbar). |
| `HeightmapLoader` | `final class` | P1-Welle 30 (`#3834`): `mapR16` (Datei ohne Kopie), `loadR16` (v/65535, beide Byte-Reihenfolgen), `loadExr` (Scanline, FLOAT/HALF, NONE/ZIPS/ZIP). |
| `HeightmapNormals` | `final class` | P1-Welle 30 (`#3834`): CPU-Referenz Sobel-Normal-/Tangent-Map (`bake`, parallel). |
| `GlHeightmapNormalBaker` (+ `Result`) | `final class` | P1-Welle 30 (`#3834`): `GL_R16`-Upload (`uploadR16`) und Fragment-Pass-Bake nach zwei `RG16F`-Texturen (Compute erst ab GL 4.3, auf 4.1 nicht verfügbar). |
| `GpuFoliageInstancer` | `final class` | P1-Welle 30 (`#3837`): statische Instanzliste, Culling (Distanz, Frustum, Hi-Z) und LOD-Auswahl im Vertex-Shader, ein `glDrawArraysInstanced`; `beginFrame` (UBO), `draw`, `countVisible` (Diagnose), `frustumPlanes`. Kein Compute/MDI (GL 4.1). |
| `TerrainSplatBlender` | `final class` | P1-Welle 30 (`#3835`): 8-Layer-Height-Blending (`blendWeights` CPU-Referenz) und GLSL (`VERTEX_SHADER_GLSL`, `FRAGMENT_SHADER_GLSL`, Modi PBR/Albedo/Gewichte). |
| `GlTerrainSplatMaterial` | `final class` | P1-Welle 30 (`#3835`): Programm + Texturbindung (`GL_TEXTURE_2D_ARRAY` Albedo+Höhe, Normal/Roughness/AO, zwei Splat-Texturen), `bind`. |
| `TransferStagingRing` (+ `CopyCommand`, `Phase`, `OwnershipTransfer`, `Upload`) | `final class` | P1-Welle 31 (`#4633`): direkter Ringpuffer, Upload nur auf der Transfer-Queue mit eigenem Timeline-Wert je Upload, `waitFor` für den konsumierenden Grafik-Submit, Release/Acquire-Barrieren bei verschiedenen Queue-Families; headless über `SimulatedQueue` (kein echtes Vulkan). |
| `BarrierPlanner` (+ `Layout`, `Usage`, `Use`, `Pass`, `ImageBarrier`, `Kind`, `Command`, `Plan`) | `final class` | P1-Welle 31 (`#4634`): Sync2-Barrierenplanung je Image in Epochen (Look-ahead-Vereinigung der Leser, Layout-Transitionen, Split-Barrieren `SET_EVENT`/`WAIT_EVENTS`) plus unabhängiger Sync-Hazard-Prüfer `validate`. |
| `AsyncComputeScheduler` (+ `QueueKind`, `PassDecl`, `Join`, `Segment`, `Schedule`, `Execution`) | `final class` | P1-Welle 31 (`#4635`): Pässe mit `async`-Markierung auf Compute-Queue, Segmente mit Timeline-Joins vor konsumierenden Pässen, `submit` auf `GpuQueue`s (headless `SimulatedQueue`). |
| `ShaderGraphCompiler` (+ `Graph`, `Node`, `Type`, `Result`, `GraphException`) | `final class` | P1-Welle 31 (`#4637`): Shader-Graph → GLSL-450-Fragment (topologische Ordnung, CSE, Block `Params` + `sampler2D`), `toSpirv` über `glslc` (shaderc-CLI), `pbrStandardGraph`. |
| `MaterialInstance` (+ `Template`, `Param`, `ParamKind`, `Sink`, `Store`) | `final class` | P1-Welle 31 (`#4638`): Template (Shader-Graph + Parameter-Layout) und Instanzen mit Copy-on-Write-Overrides im Material-SSBO-Spiegel; eine Pipeline je Shader, ein Upload je geänderter Instanz. |
| `SpirvReflector` (+ `Reflection`, `Binding`, `DescriptorType`, `PushConstantRange`, `SpecConstant`, `SpecKind`, `SpirvFormatException`) | `final class` | P1-Welle 31 (`#4640`): liest Descriptor-Bindings, Push-Constant-Ranges und Specialization-Constants direkt aus SPIR-V (eigener Parser), deterministisches `toJson`. |
| `SpecConstantVariantSet` (+ `Toggle`, `Type`, `ModuleCompiler`, `MapEntry`, `Specialization`) | `final class` | P1-Welle 31 (`#4641`): ein SPIR-V-Modul mit `layout(constant_id)`-Toggles statt 64 Präprozessor-Varianten (`standardMaterial`, `specialize` → `VkSpecializationInfo`-Layout, `compileAllPreprocessorVariants` als Baseline). |
| `SimulatedSpirvCompiler` | `final class` | P1-Welle 31 (`#4641`): zählende Headless-`ModuleCompiler`-Referenz (kein echtes SPIR-V, kein `glslang`). |
| `SamplerCache` (+ `Filter`, `MipmapMode`, `AddressMode`, `CompareOp`, `Description`, `Backend`) | `final class` | P1-Welle 31 (`#4647`): normalisierte Sampler-Beschreibungen (Anisotropie → Zweierpotenz) gehasht, ≤ `min(4000, maxSamplerAllocationCount)` Objekte, Rückfall auf ähnlichsten Sampler. |
| `DebugUtilsBackend` / `SimulatedDebugUtils` (+ `LabelNode`) | `interface` / `final class` | P1-Welle 31 (`#4646`): `VK_EXT_debug_utils`-SPI (Objektnamen, Begin/End-Labels) und headless Referenz mit Label-Baum (`shape()`, `isBalanced()`). |
| `VkObjectNamer` (+ `Scope`) | `final class` | P1-Welle 31 (`#4646`): benennt jedes erzeugte Objekt (generierter Name als Rückfall), `coverage`, verschachtelte Pass-Labels (`scope`, `labeled(PassExecutor)`). |
| `BreadcrumbTrail` (+ `Backend`) | `final class` | P1-Welle 31 (`#4648`): Begin/End-Marker je Pass (`VK_AMD_buffer_marker` > `VK_NV_device_diagnostic_checkpoints` > CPU), `tracked(PassExecutor)`. |
| `DeviceLostHandler` (+ `Status`, `Outcome`, `RendererControl`) / `DeviceLostReport` | `final class` / `record` | P1-Welle 31 (`#4648`): fängt `VK_ERROR_DEVICE_LOST`, schreibt Report (letzter Pass), Neuinitialisierung, dann GL-Fallback. |
| `DeviceAddressBuffer` / `DeviceAddressSpace` | `final class` | P1-Welle 31 (`#4649`): simulierter 64-Bit-Adressraum (`VK_KHR_buffer_device_address`), `loadFloat/loadInt` über Zeiger. |
| `VertexPulling` (+ `PointerBlock`) | `final class` | P1-Welle 31 (`#4649`): Vertex-Pulling-Layout, Push-Constant-Zeigerblock, `VERTEX_INPUT_BINDING_COUNT = 0`, GLSL (Vulkan-Referenz und GL 3.3 mit `samplerBuffer`). |
| `GlVertexPullingRenderer` | `final class` | P1-Welle 31 (`#4649`): OpenGL-3.3/4.1-Pfad ohne Vertex-Attribute (Buffer-Texturen), pixelgleich zum Attributpfad (`gpuTest`). |
| `LightmapBvh` | `final class` | P1-Welle 31 (`#4643`): Dreiecks-BVH (Median-Split, iterative Traversierung, `closestHit`, `occluded`, `closestHitBruteForce`). |
| `PathTracedLightmapBaker` (+ `Surface`) | `final class` | P1-Welle 31 (`#4643`): CPU-Pfadtracer-Lightmapper (BVH, Russian Roulette, geschichtete Lichtproben, Sobol-Richtung, progressiv, `bakeUntil`, `cornellBox`, `relativeRmse`); kein Compute-Shader. |
| `IndirectCountSubmitter` (+ `Backend`) | `final class` | P1-Welle 32 (`#4651`, Teilumsetzung): ein Indirect-Count-Aufruf je Material-Bucket ohne CPU-Readback; headless Culling-Referenz, kein Vulkan. |
| `MeshIndirectDrawer` | `final class` | `#1672`: `glMultiDrawElementsIndirect`, Fallback BaseVertex-Schleife. |
| `GlInstancedBucketBackend` | `final class` | P1-Welle 32 (`#4651`): OpenGL-4.1-Ersatz, ein instanziertes Draw je Bucket mit Frustum-Culling im Vertex-Shader. |
| `BlendSpace2D` (+ `Sample`, `Weights`) | `final class` | P1-Welle 32 (`#4828`): 2D-Blend-Space mit Delaunay-Triangulierung und baryzentrischen Gewichten. |
| `BlendSpace1D` (+ `Sample`, `Weights`) | `final class` | P1-Welle 32 (`#4828`): 1D-Blend-Space zwischen Nachbar-Samples. |
| `SyncMarkerTrack` (+ `Marker`, `Group`) | `final class` | P1-Welle 32 (`#4829`): Fußkontakt-Marker und Sync-Gruppe mit gemeinsamer Markerphase. |
| `InertialBlender` | `final class` | P1-Welle 32 (`#4830`): Inertialisierungs-Übergänge mit quintischem Abklingen der Pose-Differenz. |
| `RootMotionExtractor` (+ `Delta`, `Target`) | `final class` | P1-Welle 32 (`#4831`): Root-Translation und Yaw extrahieren, anwenden und aus der Pose entfernen. |
| `AdaptiveIntegrator` | `final class` | Kapitel 1 (`#1143`): Verlet / semi-implizites Euler / RK4, Auswahl je Kraftfeld. |
| `PixelSnapMotion` | `final class` | Kapitel 1 (`#1144`): ganzzahliger Subpixel-Akkumulator mit gerasterter Renderposition. |
| `AeroMotion2D` | `final class` | Kapitel 1 (`#1147`): Auftrieb, Strömungsabriss, Magnus, laminarer Widerstand (Y nach unten). |
| `ThetaStarPathfinder2D` | `final class` | Kapitel 1 (`#1139`): Theta* und Lazy-Theta* auf `GridMap`. |
| `TacticalInfluenceMap2D` | `final class` | Kapitel 1 (`#1142`): Sichtkegel, Gefahrenradius, Wanddeckung, nächste verdeckte Kachel. |
| `OrcaCrowd2D` | `final class` | Kapitel 1 (`#1138`): ORCA-Halbebenen mit linearem Programm. |
| `OffMeshLink2D` | `record` | Kapitel 1 (`#1141`): gerichtete NavMesh-Spezialkante mit Bewegungs-State. |
| `OffMeshNavigator2D` | `final class` | Kapitel 1 (`#1141`): Routenplanung über `NavMesh2D` plus Links, Wegfolger. |
| `HierarchicalPathfinder2D` | `final class` | Kapitel 1 (`#1140`): HPA* über Cluster-Portale. |
| `DampedLeastSquaresIk2D` | `final class` | Kapitel 1 (`#1135`): DLS-IK für verzweigte `Skeleton2D`-Rigs. |
| `FootPlanting2D` | `final class` | Kapitel 1 (`#1136`): Zwei-/Vierbeiner-Schritte mit Sohlen-Bodenanpassung. |
| `Ragdoll2D` | `final class` | Kapitel 1 (`#1137`): Starrkörper-Gliedmaßen, Limits, Motoren, reißende Gelenke. |
| `RootMotion2D` | `final class` | Kapitel 1 (`#1145`): 2D-Root-Kurven und Gleiten an `SolidWorld2D`. |
| `MotionWarp2D` | `final class` | Kapitel 1 (`#1146`): Root-Motion auf beweglichen Anker verformen. |
| `AnimLayerStack` (+ `Mode`) | `final class` | P1-Welle 32 (`#4832`): Override- und additive Animationsebenen mit Bone-Masken. |
| `TextureCompressionPreset` (+ `TargetPlatform`, `Format`) | `enum` | P1-Welle 33 (`#5639`): UI verlustfrei (RGBA8), Hintergrund BC7/ASTC 6×6, Sprite BC7/ASTC 4×4 je Zielplattform. |
| `TextureImporter` (+ `ImportedTexture`) | `final class` | P1-Welle 33 (`#5639`): Import nach Preset zu KTX2 mit Mip-Kette; Format und Bytes im Import-Log (`EngineLogger`, Kategorie `TextureImport`). `CompressedTextureLoader.writeKtx2` kann seither mehrere Level und andere `VkFormat`s. |
| `AstcEncoder` | `final class` | P1-Welle 33 (`#5639`): minimaler ASTC-LDR-Encoder/Decoder (4×4, 6×6; ein Blockmodus, CEM 12). |
| `GpuUploadQueue` | `final class` | P1-Welle 33 (`#5645`): threadsichere, je Frame zeitbudgetierte Textur-/Puffer-Uploads in 256-KiB-Scheiben. |
| `MipmapGenerator` (+ `Level`) | `final class` | P1-Welle 33 (`#5649`): Mipmaps im linearen Farbraum mit Kaiser-Filter und Alpha-Coverage-Erhalt. |
| `PremultipliedAlpha` | `final class` | P1-Welle 33 (`#5650`): Kantenausblutung (`bleedEdges`) und Premultiplication (`convert`). |
| `AnimUpdateLod` (+ `Tier`) | `final class` | P1-Welle 33 (`#4851`): Animations-LOD – Update-Intervall und weggelassene Blattknochen je Abstandsstufe, versetzte Auswertung, Paletten-Interpolation; `add`, `setPosition`, `update(dt, camera)`, `palettes()`. |
| `GltfImporter` | `final class` | P1-Welle 33 (`#5633`, `#5634`): `load(Path)` für `.gltf`/`.glb`; Dateien gemappt (BIN ohne Kopie), Sparse-Accessoren, externe und `data:`-Puffer. `load(byte[], GltfImporter.Resolver)` importiert aus dem Speicher (Archiv, Plattformen ohne Dateisystem). |
| `GltfModel` | `final class` | P1-Welle 33 (`#5633`): Meshes, PBR-Materialien, Skins, Kameras, Animationen; Umwandlung `toMesh3D`, `toMaterial3D`, `toCamera3D`, `toRig`, `toClip`, `worldMatrices`. |
| `GltfAccessor` | `final class` | P1-Welle 33 (`#5634`): typisierte Off-Heap-Sicht auf einen Accessor (Stride, Normalisierung). |
| `GltfGpuMesh` | `final class` | P1-Welle 33 (`#5634`): lädt BufferViews direkt per `glBufferData` hoch und zeichnet je Primitiv (GL 3.3). |
| `ComboInputBuffer` | `final class` | #1088: priorisierter, zeitgestempelter Eingabepuffer mit Cancel-Fenstern (`CancelWindow`). |
| `GrapplePendulum2D` | `final class` | #1089: Enterhaken-Pendel (energieerhaltend, Aufrollen, schlaffes Seil). |
| `BuoyancyZone2D` | `final class` | #1090: Auftrieb nach eingetauchter Fläche, quadratischer Widerstand; `Body`. |
| `RailGrindController2D` | `final class` | #1091: Einrasten und Grinden auf Spline-Schienen (`Rail`), Schienenwechsel. |
| `BicycleVehicle2D` | `final class` | #1092: Einspurmodell mit Drift und Handbremse; `Config`. |
| `IsoMotionMapper` | `record` | #1093: WASD zu isometrischen/dimetrischen Weltkoordinaten mit Höhen-Offset; `Vector`. |
| `PageCurlTransition` | `final class` (+ `CurlPoint`) | `#1517`: Page-Curl über Zylinder mit Pergament-/Textur-Rückseite und Schlagschatten; Ziel-FBO mit Tiefe. |
| `SpriteShatterToVfx` | `final class` | `#1518`: opake Sprite-Pixel als Transform-Feedback-Partikel; Sprite-Rest und Partikel sind bei Freigabe deckungsgleich. |
| `SubpixelFontPass` | `final class` | `#1522`: RGB-Subpixel-MSDF-Text mit 5-Tap-Filter und Dual-Source-Blending. |
| `AutoTileMeshBuilder` | `final class` (+ `Mesh`, `GpuBuffer`) | `#1523`: 47-Blob-Masken → ein indiziertes Netz mit abgeschrägten Ecken, statischer Puffer, ein Draw-Call. |
| `IsoColumnPass` | `final class` (+ `Column`) | `#1524`: isometrische Höhensäulen mit Tiefe je Pixel aus der Basis-Y-Linie. |
| `OverdrawHeatmapPass` | `final class` | `#1525`: additive `R16F`-Zählung der Fragment-Schreibzugriffe, Heatmap Blau→Weiß. |
| `IrradianceGrid2D` | `final class` | `#1526`: 2D-Sondengitter mit Basis {1, cos, sin, z} je RGB, bilinear, Half-Float-Bake-Format. |
| `NormalBrushTool` | `final class` (+ `Preview`, `GlPreview`) | `#1527`: Normal-Map-Pinsel (Winkel, Bevel), schreibt `_n.png` und meldet die Vorschau synchron; noch kein Studio-Panel. |
| `JiggleMeshDeformer` | `final class` | `#1528`: gedämpftes Nachschwingen je Vertex-Gruppe mit Flächenerhaltung. |
| `PortalRenderPass` | `final class` (+ `Portal`, `Scene`) | `#1530`: rekursive Portale/Spiegel per Stencil bis `maxDepth`, schräge Nahebene. |
| `ShaderVariantCache` | `final class` (+ `Compiler`, `Glslc`) | `#1531`: nur angeforderte Define-Varianten als SPIR-V, persistent auf Platte. |
| `AudioSpectrumTexture` | `final class` | `#1537`: Sample-Push → Hann-FFT → 1D-`R32F`-Textur. |
| `ForceField2D` | `record` | #1094: Förderband, Wind, Drag, Wirbel; `Kind`, `Effect`, Schritt für `PlatformerMotor2D`. |
| `SquashStretchDeformer` | `final class` | #1095: volumenwahrendes Squash-and-Stretch; `Zoom`. |
| `LookAheadCamera2D` | `final class` | #1096: Kamera-Vorlauf mit Flip-Deadzone und Glättung. |
| `FormationMovement2D` | `final class` | #1097: Keil-, Kreis- und Eskort-Slots; `Slot`, `Pose`. |
| `ProceduralGaitController` (+ `TerrainSampler`, `LegConfig`, `LegState`, `BodyPose`) | `final class` | Kapitel 20 (`#4861`): Schrittplanung für Mehrbeiner mit Gangphasen, Schritt-Raycast, penetrationsfreiem Fußbogen und Körperneigung. |
| `PelvisAdjustSolver` (+ `Result`) | `final class` | Kapitel 20 (`#4862`): Beckenabsenkung mit Knie-Winkelgrenze, Oberkörper-Hangneigung und `RigPose`-Bein-IK. |
| `TwistBoneDistributor` | `final class` | Kapitel 20 (`#4863`): Swing-Twist-Zerlegung und Verteilung auf Hilfs-Bones gegen Candy-Wrapper-Artefakte. |
| `PoseSpaceDeformer` | `final class` | Kapitel 20 (`#4864`): Gaußsche RBF-Interpolation für Korrektur-Blendshapes aus Trainingsposen. |
| `DqsSkinner` | `final class` | Kapitel 20 (`#4866`): Dual-Quaternion-Skinning auf Basis von `math.DualQuatSkinning` mit automatischem LBS-Fallback bei Skalierung. |
| `FacsFaceRig` (+ `ActionUnit`, `UnitMapping`) | `final class` | Kapitel 20 (`#4867`): FACS-Action-Units auf Blendshape-Gewichte und Kiefer-Öffnungswinkel. |
| `ArkitFaceMapper` (+ `LiveLinkFrame`) | `final class` | Kapitel 20 (`#4868`): Kanonisches ARKit-52-Mapping und Live-Link-CSV-Import. |
| `JawFromAudio` | `final class` | Kapitel 20 (`#4869`): Kieferöffnung aus RMS-Pegel und Tiefton-/Vokalanteil mit Attack/Release-Glättung. |
| `EyeGazeController` | `final class` | Kapitel 20 (`#4870`): Prozedurale Sakkaden, Fixationen, Lidmitnahme und Blinzelintervalle (Standard 4 s). |
| `PropertyCurveTrack` (+ `Interpolation`, `Keyframe`) | `final class` | Kapitel 20 (`#4871`): Keyframe-Kurven (`STEP`/`LINEAR`/`CUBIC_HERMITE`) für Material-, Licht- und Blendshape-Eigenschaften. |
| `AnimMontage` (+ `Section`, `Playback`) | `final class` | Kapitel 20 (`#4872`): Abschnittbasierte Clip-Sequenzen mit Eingabefenstern, Slot-Layer und Blend-In/Out. |
| `PoseSnapshotNode` | `final class` | Kapitel 20 (`#4874`): Bitidentisches Sichern und Wiederherstellen von Posen inkl. Übergangs-Blend. |
| `XpbdBoneChain` (+ `CapsuleCollider`) | `final class` | Kapitel 20 (`#4876`): XPBD-Sekundärphysik für 3D-Ketten mit Substepping und Kapsel-Kollidern. |
| `SkinnedClothSolver` | `final class` | Kapitel 20 (`#4877`): XPBD-Stoffgitter mit Max-Distance-Skin-Constraints, Biegung, Selbstkollision, Wind und Kapseln. |
| `SequencerAnimTrack` (+ `Segment`) | `final class` | Kapitel 20 (`#4910`): Deterministische Cutscene-Animations-Spur mit Blend-Kurven und Root-Offsets. |
| `AnimSetSelector` (+ `Variant`) | `final class` | Kapitel 20 (`#4911`): Gameplay-Tag-basierte Auswahl und Überblendung von Clip-Varianten ohne Graph-Duplikation. |
| `PlayRateWarp` (+ `Result`) | `final class` | Kapitel 20 (`#4912`): Geklemmte Playrate-Skalierung kombiniert mit `StrideWarper` gegen Fußrutschen. |
| `TurnInPlaceController` (+ `TurnDirection`, `RootRotationCurve`) | `final class` | Kapitel 20 (`#4913`): Standdrehung bei Winkeldifferenz über Schwelle entlang einer Root-Rotation-Kurve. |
| `PairedAnimationAligner` (+ `Transform`, `AlignmentResult`) | `final class` | Kapitel 20 (`#4917`): Richtet zwei Charaktere an gemeinsamen Kontakt-Bones auf den Kontaktframe aus. |
| `MuscleDeformer` (+ `MuscleSpec`, `MuscleState`) | `final class` | Kapitel 20 (`#4920`): Volumenerhaltende Ellipsoid-Muskel-Simulation mit Kontraktion und Jiggle-Feder. |
| `SoftTissueJiggle` | `final class` | Kapitel 20 (`#4921`): Shape-Matching-Weichteilcluster mit konfigurierbarer Abklingzeit und Dämpfungsmaß. |
| `CrowdAnimInstancer` (+ `InstanceState`) | `final class` | Kapitel 20 (`#4926`): Hash-basierte Varianten- und Phasenwahl mit Nachbarschafts-Entzerrung für Crowds. |
| `ClipStreamer` | `final class` | Kapitel 20 (`#4928`): Segmentbasiertes Disk-Streaming (`KCTS`) langer Clips mit begrenztem LRU-Cache (Standard 8 MiB). |
| `SwingTwistLimit` | `final class` | Kapitel 20 (`#4929`): Ellipsenförmige Swing-Kegel- und Twist-Gelenkgrenze für lokale Quaternionen. |
| `FootRollPlanter` (+ `HeightQuery`, `Placement`) | `final class` | Kapitel 20 (`#4930`): Fersen-/Zehen-Bodenanpassung für Schrägen und Treppenkanten ohne Durchdringung. |
| `PoseSearchTransition` (+ `SearchResult`) | `final class` | Kapitel 20 (`#4931`): Sucht den Frame mit geringster Pose-Distanz im Ziel-Clip als Übergangspunkt. |
| `PoseDeltaEncoder` (+ `ParamRange`, `AnimState`) | `final class` | Kapitel 20 (`#4932`): Kompakte Netzwerk-Kodierung von Zustands-ID und 16-Bit-quantisierten Parameter-Deltas. |
| `NurbsCurve2D` | `final class` | #1132: rationale B-Spline-Kurven, exakte Kreise/Ellipsen/Parabeln. |
| `ClothoidTransition2D` | `final class` | #1133: Gerade–Klothoide–Bogen mit stetiger Krümmung. |
| `OffsetSpline2D` | `final class` | #1134: Parallelkurven mit Schleifenbereinigung. |
| `PersonalSpaceAvoider2D` | `final class` | Passanten-Ausweichen mit tangentialen Umgehungskräften (`#1148`, CPU). |
| `CameraRail2D` | `final class` | Kamera auf Spline-Schiene mit Look-Target-Blending und C1-stetigem Sichtfeld (`#1149`, CPU). |
| `SurfaceGravityWalker2D` | `final class` | Wandlauf auf konvexem Polygon mit rotierender Gravitation (`#1150`, CPU). |
| `TrajectoryPredictor` | `final class` | Wurfbahn-Vorhersage mit Abprallern; `Projectile` nutzt denselben Integrator (`#1151`, CPU). |
| `SplinePath2D` | `final class` | Pfad aus kubischen Bézier-Segmenten für Bewegungs- und Kamerabahnen (`#1178`, CPU). |
| `SvgPathImporter` | `final class` | SVG-Pfad-Import (`M L Q C A Z`, absolut und relativ) nach `SplinePath2D` (`#1178`, CPU). |
| `ClothGrid2D` | `final class` | Stoffgitter als Gitter-Verlet mit Struktur-, Scher- und Biegefedern (`#1179`, CPU). |
| `SoftBodyBlob2D` | `final class` | Weicher Feder-Masse-Ring mit idealem Gasdruck (`#1180`, CPU). |
| `PeriodicPath2D` | `final class` | Orbit-, Lissajous- und Epizyklus-Pfadgeneratoren (`#1181`, CPU). |
| `AfterimageTrail2D` | `final class` | Poolbasierter Bewegungs-Trail und Ghost-Afterimage (`#1182`, CPU). |
| `IdleMicroMotion` | `final class` | Additive Idle-Schicht für Atmung, Blinzeln und Kopfmikrobewegung (`#1183`, CPU). |
| `FootstepEventDetector` | `final class` | Fußtritt-Ereignisse am Bodenkontakt im Gehzyklus (`#1184`, CPU). |
| `SkidDynamics2D` | `final class` | Seitenhalt, Driftwinkel und elastischer Stoß für Rutschen (`#1185`, CPU). |
| `TetherConstraint2D` | `final class` | Seilkopplung mit Maximalabstand und Impulsverteilung nach Masse (`#1186`, CPU). |
| `FramebufferProbe` | `final class` | `#1381`/`#1399`: Luminanz-Histogramm (Gewichte 54/183/19), RGB-Parade und Pipetten-Abtastung mit Retina-Skalierung auf top-down RGBA8. Nur Framebuffer-Readback belegt, keine Scope-Anzeige. |
| `CompositionGuides` (+ `Options`) | `final class` / `record` | `#1397`: nicht-destruktive Drittelregel und Seitenverhältnis-Maske auf einer Puffer-Kopie; keine goldene Spirale, kein Pixelraster. |
| `GoboProjector2D` (+ `Light`) | `final class` | `#1461`: `FRAGMENT_GLSL`, `project(light, px, py)`; Punkt- und Spotlicht, außerhalb exakt 0. |
| `LightCookieProjection` | `record` | `#1668`: 3D-Cookie-/Gobo-Projektion für Spot- und Richtungslichter. |
| `Ssao2DPass` | `final class` | `#1462`: `FRAGMENT_GLSL`, `offsets()`, `weights()`, `render(depth, height, w, h)`. |
| `HbaoPass` | `final class` | `#1677`: HBAO mit 4×4-Cross-Bilateral-Denoiser. |
| `AnimatedLightCookie` (+ `State`) | `record` | `#1463`: `stateAt(seconds)`, `state(GameClock)`, `transformUv`, `TRANSFORM_GLSL`. |
| `VectorSdfLayer` | `final class` | `#1464`: `quadratic`, `cubic`, `toTexels()`, `segmentCount()`, `distance`, `FRAGMENT_GLSL`. |
| `SdfStylePass` | `final class` | `#1465`: `FRAGMENT_GLSL` (Bänder, Glow, Bevel in Pixeln), `bandCoverage`. |
| `SdfShapeMorph` | `final class` | `#1466`: `morph(a, b, w, h, t)`, `components`, `holes`. |
| `BurnEdgeDissolve` (+ `Zone`) | `final class` | `#1468`: `FRAGMENT_GLSL`, `zone(mask, progress, edge, ash)`. |
| `VoronoiShatterPass` | `final class` | `#1469`: `FRAGMENT_GLSL`, `cellAt(u, v, cells, seed)`. |
| `ProceduralPatternFill` (+ `Pattern`) | `final class` | `#1471`: `FRAGMENT_GLSL` (Karo, Guilloche, Marmor, Pergament, nahtlos). |
| `AnimStateMachine2D` (+ `Clip`, `BlendPoint`, `Layer`) | `final class` | `#1482`: `addState`, `addBlendState`, `addTransition`, `addFinishTransition`, `onFrame`, `trigger`, `update`, `layers`. |
| `AsepriteAssetLoader` (+ `Sprite`, `Frame`, `Tag`, `Slice`) | `final class` | `#1483`: `load(path)`, `parse(bytes)`, `parseJson(json, sheetRgba, sheetWidth)`. |
| `InverseKinematics2D` (+ `Pose`) | `final class` | `#1484`: `solve(rootX, rootY, lengths, targetX, targetY, bendSign)`, `aim`. |
| `FaceMorphMesh2D` | `final class` | `#1485`: `addTarget`, `setWeight`, `evaluate()`. |
| `FoliageSwayShader` (+ `Wind`) | `final class` | `#1486`: `VERTEX_GLSL`, `FRAGMENT_GLSL`, `displace`. |
| `TiledMeshSprite` | `final class` | Kapitel 3 (`#1487`): 9-Slice als ein Mesh; Ränder mit konstanter Texeldichte gekachelt, Inneres gestreckt. |
| `SquashStretchNode` | `final class` | Kapitel 3 (`#1488`): flächenerhaltende 2x2-Matrix entlang eines beliebigen Bewegungsvektors. |
| `PerspectiveQuad2D` (+ `GlRenderer`) | `final class` | Kapitel 3 (`#1489`): gekippte Karte mit homogener `q`-Koordinate. |
| `SpritePolygonPacker` | `final class` | Kapitel 3 (`#1491`): konvexe Hülle bzw. konkaves Streifen-Mesh gegen Overdraw. |
| `PixelPerfectCamera` | `final class` | Kapitel 3 (`#1492`): ganzzahliger Zoom und Rasterung auf Viewport-Pixel. |
| `CleanPixelRotate` | `final class` | Kapitel 3 (`#1493`): Drehung per Shader mit geschlossener 1-px-Kontur (Konturfarbe als Parameter). |
| `DualKawaseBlurPass` | `final class` | Kapitel 3 (`#1494`): Dual-Filter-Blur über 1/4–1/16, optional Tiefenunschärfe. |
| `HdrBloomPass` | `final class` | `#1676`: auflösungsunabhängiger HDR-Bloom mit anamorphotischem Streak. |
| `AnamorphicFlarePass` | `final class` | Kapitel 3 (`#1495`): horizontale, getönte Lichtstreifen über Breiten-Mips. |
| `HexagonBokehPass` | `final class` | Kapitel 3 (`#1496`): Sechseck-/Kreis-Bokeh, sammelt jedes Texel der Öffnung. |
| `TemporalBlueNoisePass` | `final class` | Kapitel 3 (`#1497`): 64x64x16-Blue-Noise-Dithering mit Golden-Ratio-Versatz. |
| `PostFxProfileBlender` | `final class` | Kapitel 3 (`#1498`): blendet Uniforms und LUT-Gewichte zweier Composer-Graphen. |
| `ShaderCompareOverlay` | `final class` | Kapitel 3 (`#1499`): A/B-Trennregler; noch nicht in den Studio-Viewport eingebaut. |
| `IndexedPaletteSprite` | `final class` | Kapitel 3 (`#1500`): Index- plus Palettentextur, ein Draw-Call. |
| `SecondaryRenderQueue` | `final class` | Parallele Bucket-Aufnahme mit deterministischem Merge in fester Reihenfolge (`#1559`, CPU). |
| `LruGlyphAtlas` | `final class` | Guillotine-Packing dynamischer Glyphen mit Seiten-LRU-Eviction und festem Speicherbudget (`#1560`, CPU). |
| `Live2dModelBridge` | `final class` | Parameter-Registry mit Klemmung für Live2D-Cubism-Parameter (`#1562`, CPU; `.vjava`-Anweisung offen). |
| `SpineJsonImporter` | `final class` | Spine-`.atlas`-Regionen und Skeleton-JSON mit Welt-Bind-Pose (`#1563`, CPU; Mesh-Gewichte offen). |
| `LayeredPsdLoader` | `final class` | PSD-Ebenen mit Reihenfolge, Offsets, Deckkraft, Blend-Modus und Raw/PackBits (`#1564`, CPU; `.kra` offen). |
| `AnimatedExportTool` | `final class` | Animiertes GIF89a mit Alpha-Transparenz und Frame-Verzögerung, reiner Java-LZW (`#1565`, CPU; APNG offen). |
| `FxBundleArchive` | `final class` | `.kfx`-ZIP mit SHA-256-Manifest; Manipulation führt zu `KGY-FX-403` (`#1566`, CPU; keine Signatur mit Schlüssel). |
| `AsciiArtPostPass` | `final class` | Zeichenmatrix aus Luminanz-Dichte und Sobel-Kantenrichtung (`#1567`, CPU; GPU-Pass offen). |
| `RetroLcdPass` | `final class` | Nachleuchten, Vier-Stufen-Palette und Subpixel-Gitter für Handheld-Displays (`#1568`, CPU; GPU offen). |
| `KaleidoscopeFxPass` | `final class` | Radialsymmetrie mit gefalteten Sektoren, stetig an allen Grenzen (`#1569`, CPU; GPU-Pass offen). |
| `TiltShiftDofPass` | `final class` | Tilt-Shift-Schärfeband mit linearem Unschärferadius und Sättigung (`#1570`, CPU; GPU offen). |
| `ColorScopeOverlay` | `final class` | RGB-Parade und Vektorskop (BT.601-Chroma) als Auswertung (`#1571`, CPU; Studio-Widget offen). |
| `PixelOutlinePass` | `final class` | 1-px-Umriss um sichtbare Pixel, auch an inneren Löchern (`#1572`, CPU; GPU-Shader offen). |
| `SpeedLinesOverlay` | `final class` | Polarkoordinaten-Speedlines mit geglätteter Fokusnachführung (`#1573`, CPU; GPU offen). |
| `ProceduralWetMap` | `final class` | `#1574`: prozedurale, auf beiden Achsen kachelbare Nass-Normal-Map aus periodischem Wertrauschen; Pfützen mit Normale `(0,0,1)`, CPU, `ARGB`. |
| `BuildAssetOptimizer` (+ `Report`) | `final class` / `record` | `#1579` (teilweise): Mip-Stufen oberhalb der Zielkante entfernen, Speicherbilanz; Zielprofil 720p = Kante 1280; ohne CLI-Exporter. |
| `ShaderComplexityPass` (+ `FunctionCost`) | `final class` / `record` | `#1581` (teilweise): statische SPIR-V-Kostenanalyse je Funktion (ALU-Ops, Verzweigungen), Budget 64, rote Overlay-Farbe; Studio-Anschluss fehlt. |
| `EraseRevealCanvas` | `final class` | `#1587` (teilweise): CPU-Pinsel-Maske für Rubbelspiele, exakte Flächenabdeckung in Prozent; GPU-FBO und Compute-Reduktion fehlen (GL 4.3 nicht verfügbar). |
| `SpanDisplayProjector` (+ `Position`) | `final class` / `record` | `#1588`: Panorama über mehrere Displays, Rahmenbreite wird ohne oder mit Kompensation übersprungen; CPU. |
| `AutoPivotAnalyzer` (+ `Pivot`, `Result`) | `final class` / `record` | `#1589`: unterste solide Zeile als Fuß-Pivot, Batch über PNG-Ordner; nutzt `RasterImageFile`. |
| `SdfUiCompiler` (+ `Template`) | `final class` / `record` | `#1590` (teilweise): Alpha-Form in 8-Bit-Signed-Distance per Chamfer-Distanz; Darstellung bei 4K und PNG-Speicherkriterium offen. |
| `Mode7HorizonPass` | `final class` | `#1586` (teilweise): CPU-Referenz der Mode-7-Bodenebene mit tiefenbasiertem Nebel zur Horizontfarbe; GPU-Shader fehlt. |
| `GlfwCursorAnimator` | `final class` | `#1594` (teilweise): Frame-Auswahl aus der Zeit und Monitortakt-Logik, unabhängig von Game-FPS; GLFW-Cursor-Upload fehlt. |
| `PlanckBlackbodyColor` | `final class` | `#1595` (Kriterium offen): Planck-Strahler 1.800–12.000 K als lineares RGB und Chromazität, CIE-1931-Näherung; 6.500 K weicht von D65 um `5,4e-3` ab, nicht `1e-4`. |
| `PhotometricUnits` | `final class` | `#1739` (TEILWEISE): Lux/Lumen zu linearem HDR-RGB (Luminanz `lux / 683`) auf Basis von `PlanckBlackbodyColor`; ΔE*ab &lt; 1,0 gegen Kim-et-al.-Referenz nur ab 2.856 K belegt. |
| `PhysicalCameraExposure` | `final class` | `#1740` (TEILWEISE): ISO, Verschlusszeit, Blende → `EV100`, Belichtungsmultiplikator `t·ISO/(120·N²)`, Bewegungsunschärfe `v·t`; Halbieren von `t` halbiert beides exakt. Kein Unschärfekreis (CoC). |
| `AudioOcclusionRaycaster` (+ `Occluder`, `Material`, `LowpassSink`) | `final class` | `#1741` (TEILWEISE): Slab-Strahl gegen AABB-Wände, Dicke → Grenzfrequenz 200–20.000 Hz je Material (`WOOD`, `STONE`, `GLASS`); Anbindung an den Audio-Filter fehlt. |
| `TemporalHistoryGuard` | `final class` | `#1744` (TEILWEISE): Schnitt-Erkennung über Verschiebung und Blickwinkel (`isCut`), `resolve` liefert bei Schnitt bitgenau den aktuellen Frame. Die vier Verbraucher (TAA, Froxel, SSR, HBAO) sind nicht angebunden. |
| `CascadeRefreshScheduler` | `final class` | `#1760` (TEILWEISE): Render-Plan je Cascade mit Periode (Standard `1,1,2,4`), `renderCount`, `savingsRatio` (31,25 % über 4 Frames). Keine Anbindung an `CascadedShadowMaps`. |
| `VertexQuantization` | `final class` | `#1761` (TEILWEISE): SNORM16-Quantisierung je Achse relativ zur AABB (`quantize`, `dequantize`, Positions-Arrays), Stride-Konstanten 32 vs. 16 Byte; Oktaeder-Normalen über `math.OctahedralNormals`. Kein Shader-Pfad. |
| `EquirectCubeMapping` | `final class` | `#1762` (TEILWEISE): Equirectangular ↔ Richtung (`directionOf`, `uvOf`), Naht bei ±180° und Horizont geprüft. Kein `.hdr`/`.exr`-Import, kein GPU-Shader, kein Export. |
| `DioramaTurntable` (+ `Light`) | `final class` | `#1763` (TEILWEISE): Framing über Bounding-Sphere (`framingDistance`, `r / sin(θ)`), Turntable-Position um den Sphere-Mittelpunkt (`cameraOnTurntable`), Drei-Punkt-Rig (`threePointRig`). Kein Renderer-Anschluss. |
| `PeriodicGradientNoise3D` | `final class` | `#1759` (TEILWEISE): periodisches 3D-Gradientrauschen (Periode `P` je Achse, `noise`), Drift-Schleife über Phase (`driftingNoise`). Nicht in `FroxelVolumetricFog.inject` eingebunden. |
| `PaletteMatchTool` (+ `CubeLut`) | `final class` / `record` | `#1598`: 3D-LUT per regularisiertem Least-Squares-Fit (Konjugierter Gradient), `.cube`-Ausgabe, CIE-76-Delta-E. |
| `ChannelPackerCli` | `final class` | `#1597`: CLI packt Roughness/Metallic/AO/Height verlustfrei in RGBA, fehlender Kanal füllt Default, Exit-Codes `0/1/2`. |
| `RasterImageFile` (+ `Raster`) | `final class` / `record` | Gemeinsame PNG-Ein-/Ausgabe über STB (`stbi_load`, `stbi_write_png`) als `ARGB`, ohne `java.awt`; für `#1589` und `#1597`. |
| `MipPriorityQueue` | `final class` | Textur-Streaming-Warteschlange: Vordergrund vor Story-Vorschau vor Hintergrund, Vordergrund stets Mip-Stufe 0 (`#1600`, CPU). |
| `AdaptiveFallbackGraph` | `final class` | Selbstheilender Pass-Satz `FULL`/`REDUCED`/`BASIC_2D`; Frame-Fehler wirken ab dem nächsten Frame, nur abwärts (`#1621`, CPU-Modell). |
| `TemporalGiCache` | `final class` | Temporaler GI-Akkumulator: verwirft Verlauf bei starker Abweichung, glättet kleines Rauschen (`#1605`, CPU-Modell). |
| `DiffShaderOptimizer` | `final class` | Gradientenabstieg für Gain und Bias eines Post-FX-Schritts, Ziel L2 < 0.01 in höchstens 200 Schritten (`#1608`, CPU-Modell). |
| `Rt2dLightPipeline` | `final class` | Lichtpfad-Auswahl `RAY_QUERY` nur mit Vulkan und `VK_KHR_ray_query`, sonst `RADIANCE_CASCADES` (`#1602`, ohne Raytracing-Shader). |
| `GaussianSplat2D` | `final class` | Anisotrope 2D-Gauß-Splats mit Gewicht, Tiefensortierung und Over-Komposition (`#1609`, ohne GPU-Renderer). |
| `BrushStrokePainter` | `final class` | Weltverankerte Strichmaske aus einer SDF, Feld nur von Weltkoordinaten abhängig (`#1619`, CPU). |
| `VrsFocusPass` | `final class` | 2x2-Grobblock-Maske außerhalb der Fokuszone für Variable-Rate-Shading (`#1614`, ohne VRS-Hardware). |
| `SnowHeightSplat` | `final class` | `#1681`: 4-Schicht-Splatting, Schnee füllt laut Height-Channel zuerst die Fugen (`FRAGMENT_GLSL`, `snowCoverage`). |
| `ObbDecalPass` | `final class` | `#1682`: Deferred-Decals per OBB-Projektion in Albedo, Normale und Roughness (`apply`). |
| `TriplanarMapping` | `final class` | `#1683`: `FUNCTION_GLSL` und `weights` für triplanare Projektion. |
| `WeatherSurfaceOverlay` | `final class` | `#1684`: Nässe, Regen-Rippel und Schnee mit Vertikal-Occlusion-Karte (`addOccluder`, `snowMask`, `FUNCTION_GLSL`). |
| `InfluenceVolumeGizmo` (+ `Edge`) | `final class` | `#1685`: Kanten-Griffe für Probe-, Decal- und Portal-Volumen (`pick`, `drag`, `falloffPreview`); noch nicht im Studio-Viewport verdrahtet. |
| `HeadLookAtLayer` | `final class` | `#1686`: begrenzter Kopf-/Nacken-LookAt über einer `PoseBuffer`-Pose (`apply`). |
| `FootPlacementIk3D` (+ `Ground`, `Hit`, `Leg`, `Result`) | `final class` | `#1687`: analytische 3D-Fuß-IK mit Beckenabsenkung. |
| `MorphTargetGpu` | `final class` | `#1688`: bis 16 Blendshapes im Vertex-Shader (Texture-Buffer und UBO). |
| `LensEffectsPass` (+ `Lens`) | `final class` | `#1689`: invertierbare Verzeichnung, chromatische Aberration, Vignette (`toSource`, `toOutput`). |
| `HexBokehDofPass` | `final class` | `#1690`: Tiefenunschärfe mit CoC-Tile-Max und sechseckigem Gather. |
| `TileMotionBlurPass` | `final class` | `#1691`: Velocity-Tile-Motion-Blur (`cameraVelocity`, `render`). |
| `ToonRampShading` | `final class` | `#1692`: 1D-Rampe, MatCap, getönte Schatten (`FUNCTION_GLSL`, `shade`). |
| `StencilSilhouettePass` | `final class` | `#1693`: Stencil-Zustände für Röntgen-Silhouetten (obere vier Bits). |
| `PlanarWaterPass` (+ `Water`) | `final class` | `#1694`: Brechung, Beer-Lambert, Uferschaum, Kaustiken. |
| `CollisionParticleSimulator` | `final class` | `#1695`: Ping-Pong-Transform-Feedback mit Tiefenpuffer-Abprall. |
| `TiltShiftProfile` | `record` | Stufenloses Tilt-Shift-Profil (Winkel, Bandbreite, Sättigung), `lerp` und `applyTo` (`#1764`). |
| `LetterboxCameraSync` | `final class` | Startet Kamerafahrt und 2.39:1-Balken mit gleicher Dauer; Textbox und Skip-Button bleiben balkenfrei (`#1765`). |
| `LensFlareVisibility` | `final class` | Flare-Sichtbarkeit als Anteil unverdeckter Licht-Pixel; Geister auf der Achse Licht–Mitte (`#1766`). |
| `ToroidalTrailBuffer` | `final class` | Kamera-zentrierter Ringpuffer für Fußspuren; Verschiebung lässt Überlappungs-Spuren erhalten (`#1767`). |
| `HeatHazeField` | `final class` | Tiefenabhängige Noise-Verzerrung; Vordergrund vor der Volumen-Nahebene exakt unverzerrt (`#1768`). |
| `Ps1RetroMode` | `final class` | Globaler und materialbezogener Retro-Schalter für Vertex-Snapping und affine UV, rückstandslos aus (`#1769`). |
| `HologramDissolve` | `final class` | Aufbau von der Basis mit leuchtender Schnittkante, Fresnel-Rim und Scanline (`#1770`). |
| `InteriorMapping` | `final class` | Ray-Box-Schnitt für Fake-3D-Räume; liefert getroffene Fläche und Position (`#1771`). |
| `SkyCelestial` | `final class` | Polarstern-Höhe und -Azimut, Julianisches Datum, Sternzeit und Mondbeleuchtung (`#1772`). |
| `LightShaftOccluder` | `final class` | Strahlbündel aus einer Alpha-Zeile; jede Lücke zwischen Zinnen ist ein Bündel (`#1773`). |
| `StereoSbsExport` | `record` | Konvergenz über asymmetrischen Frustum-Versatz (Disparität 0 in der Konvergenzebene) und Side-by-Side-Komposition (`#1774`). |
| `CameraShakePresets` | `final class` | Register Earthquake, TrainRumble, Heartbeat; Amplituden skaliert mit globalem Intensitäts-Multiplikator `0..1` (`#1775`). |
| `AerialPerspectiveTinter` | `final class` | Luftperspektive mit Kontrastkompression; ab Fern-Tiefe exakt die Horizontfarbe (`#1776`). |
| `WaypointEdgeClamp` | `final class` | HUD-Platzierung von Zielen: elliptische Randklemmung, hinter der Kamera unten am Rand, Höhenpfeil (`#1777`). |
| `SphericalHarmonicsL2` (+ `SkyFunction`) | `final class` | CPU-Projektion der Himmelsstrahlung auf 9 SH-Koeffizienten je RGB-Kanal, Irradianz über Lambert-Faltung (`#1809`, teilweise: keine GPU-Zeitmessung, keine Architektur-Beleuchtung). |
| `RelightOptimizer` (+ `Result`) | `final class` / `record` | Gradientenabstieg für Lichtintensitäten gegen ein Zielbild, relativer Farbfehler < 5 % in höchstens 200 Schritten (`#1815`, teilweise: Lichtpositionen und Probe-Gewichte nicht optimiert). |
| `MotionMatcher` (+ `Match`, `SearchScratch`) | `final class` | `#4852`: Balancierter KD-Baum in Blattreihenfolge für allokationsfreie Feature-Suche mit Tags und Selbst-Ausschluss. |
| `StrideWarper` | `final class` | `#4855`: Orientierungs- und Stride-Warping für Zweibeiner mit Beckenabsenkung und `RigPose`-Zwei-Gelenk-IK. |
| `DistanceMatcher` | `final class` | `#4856`: Clip-Zeit-Auswahl per binärer Suche auf der kumulativen horizontalen Root-Distanz für Start/Stopp. |
| `MotionWarpWindow` (+ `WarpedPose`, `Target`) | `final class` | `#4857`: Additives Root-Motion-Warping (linear/Smoothstep) in markierten Zeitfenstern für exakte Ziel-Landungen. |
| `PoweredRagdoll` | `final class` | `#4858`: PD-Motoren je Gelenk mit Substepping und Smoothstep-Rückkehr nach Trefferimpulsen. |
| `GetUpPoseMatcher` (+ `LyingOrientation`, `MatchResult`) | `final class` | `#4859`: Erkennt Bauch-/Rückenlage aus dem Referenz-Bone, wählt passenden Aufsteh-Clip samt `alignYaw` und Pose-Blend. |
| `HitReactionLayer` | `final class` | `#4860`: Additive gedämpfte Drehfederschwingung je Bone aus `r × impulse` mit Ketten-Falloff. |

Hinweis: `#4854` (`TrajectoryPredictor`) bleibt offen, da der Klassenname in `de.swfdtf.graphics` bereits durch `#1151` belegt ist.
| `TransientVisual` | `@interface` | Field is looks only: not saved, not part of state checksums (`#2317`). |

## Öffentliche API-Signaturen

### `RenderMode`
```java
public enum RenderMode {
    MODE_2D,
    MODE_3D;

    public static RenderMode fromString(String s)
}
```

### `IRenderPipeline`
```java
public interface IRenderPipeline {
    void init(int logicalWidth, int logicalHeight);
    void beginFrame(int windowWidth, int windowHeight);
    void renderSceneGraph(SceneGraph graph);
    void endFrame();
    RenderMode getMode();
    void dispose();
}
```

### `RenderPipeline2D`
```java
public final class RenderPipeline2D implements IRenderPipeline {
    public void batch(Runnable draw)
    public static void flushPendingQuads()
    public static final int DEFAULT_LOGICAL_WIDTH = 1920;
    public static final int DEFAULT_LOGICAL_HEIGHT = 1080;
    public static final float CLEAR_R = 0x0D / 255.0f;
    public static final float CLEAR_G = 0x0E / 255.0f;
    public static final float CLEAR_B = 0x15 / 255.0f;
    public static final float CLEAR_A = 1.0f;

    public static Rect2f computeLetterboxViewport(int windowW, int windowH, int logicalW, int logicalH)

    public void setPixelDensity(float density)   // HiDPI (#1828): FBOs in logisch * density Pixeln, vor init
    @Override public void init(int logicalWidth, int logicalHeight)
    @Override public void beginFrame(int windowWidth, int windowHeight)
    @Override public void renderSceneGraph(SceneGraph graph)
    @Override public void endFrame()
    @Override public RenderMode getMode()
    public void setMode(RenderMode value)
    @Override public void dispose()

    public void drawRect(float x, float y, float width, float height, float r, float g, float b, float a)
    public void drawRect(float x, float y, float width, float height, float[] rgba)
    public void drawRoundedRect(float x, float y, float width, float height, float cornerRadius, float r, float g, float b, float a)
    public void drawRoundedRect(float x, float y, float width, float height, float cornerRadius, float[] fillRgba, float borderThickness, float[] borderRgba)
    public void drawTexturedQuad(int textureId, float x, float y, float width, float height)
    public void drawTexturedQuad(int textureId, float x, float y, float width, float height, Rect2f uvRect, float alpha)
    public void drawTexturedQuad(int textureId, float x, float y, float width, float height, Rect2f uvRect, float[] tintRgba, ColorMatrix4f colorMatrix)
    public void drawTexturedQuad(int textureId, float x, float y, float width, float height, Rect2f uvRect, float[] tintRgba, ColorMatrix4f colorMatrix, float rotateDegrees, float originX, float originY)
    public void drawTexturedQuadPivot(int textureId, float x, float y, float width, float height, Rect2f uvRect, float[] tintRgba, ColorMatrix4f colorMatrix, float rotateDegrees, float pivotX, float pivotY)

    public Matrix4f getLogicalProjection()
    public Rect2f getCurrentRenderBounds()
    public float getCurrentEffectiveAlpha()
    public ColorMatrix4f getCurrentEffectiveColorMatrix()
    public float getCurrentRotationDegrees()
    public float getCurrentAnchorX()
    public float getCurrentAnchorY()
    public Rect2f getLastLetterboxViewport()
    public Framebuffer getOffscreenFramebuffer()
    public int getLogicalWidth()
    public int getLogicalHeight()
    public boolean isInitialized()
}
```

### `RenderPipeline3DStub`
```java
public final class RenderPipeline3DStub implements IRenderPipeline {
    public static final float DEFAULT_FOV_DEGREES = 75.0f;
    public static final float Z_NEAR = 100.0f;
    public static final float Z_FAR = 100000.0f;

    public RenderPipeline3DStub()
    public RenderPipeline3DStub(EngineLogger logger)
    public RenderPipeline3DStub(EngineLogger logger, boolean glEnabled)

    public static float computeCameraDistanceZ(int logicalWidth, float fovDegrees)

    @Override public void init(int logicalWidth, int logicalHeight)
    @Override public void beginFrame(int windowWidth, int windowHeight)
    @Override public void renderSceneGraph(SceneGraph graph)
    @Override public void endFrame()
    @Override public RenderMode getMode()
    @Override public void dispose()

    public Matrix4f getProjectionMatrix()
    public Matrix4f getViewMatrix()
    public float getCameraDistanceZ()
    public float getFovDegrees()
    public int getLogicalWidth()
    public int getLogicalHeight()
    public boolean isInitialized()
    public boolean isWarningLogged()
}
```

### `SceneGraph`
```java
public final class SceneGraph {
    public static final String LAYER_BACKGROUND = "background";
    public static final String LAYER_MASTER = "master";
    public static final String LAYER_FOREGROUND = "foreground";
    public static final String LAYER_SCREENS = "screens";
    public static final String LAYER_OVERLAY = "overlay";
    public static final String LAYER_MODAL = "modal";
    public static final String LAYER_TOAST = "toast";
    public static final String LAYER_INSPECTOR = "inspector";

    public SceneGraph()
    public SceneLayer getLayer(String name)
    public SceneLayer getOrCreateLayer(String name, int zOrder)
    public List<SceneLayer> getLayersSorted()
    public void addNode(String layerName, SceneNode node)
    public int removeByTag(String layerName, String tag)
    public void clearAll()
    public ScreenShake getScreenShake()
    public void setScreenShake(ScreenShake screenShake)
    public void update(float dt)
    public void setNormalizedMouse(float nx, float ny)
    public float getNormalizedMouseX()
    public float getNormalizedMouseY()
    public Vec2f getNormalizedMouse()
}
```

### `SceneLayer`
```java
public final class SceneLayer {
    public static final int Z_BACKGROUND = -100;
    public static final int Z_MASTER = 0;
    public static final int Z_FOREGROUND = 100;
    public static final int Z_SCREENS = 200;
    public static final int Z_OVERLAY = 300;
    public static final int Z_MODAL = 400;
    public static final int Z_TOAST = 500;
    public static final int Z_INSPECTOR = 1000;

    public SceneLayer(String name, int zOrder)
    public SceneLayer(String name, int zOrder, float parallaxFactor)
    public String getName()
    public int getZOrder()
    public SceneLayer setZOrder(int zOrder)
    public boolean isVisible()
    public SceneLayer setVisible(boolean visible)
    public float getParallaxFactor()
    public SceneLayer setParallaxFactor(float parallaxFactor)
    public SceneLayer addNode(SceneNode node)
    public boolean removeNode(SceneNode node)
    public int removeByTag(String tag)
    public List<SceneNode> findByTag(String tag)
    public SceneNode findById(String id)
    public void clear()
    public int size()
    public boolean isEmpty()
    public List<SceneNode> getNodes()
    public List<SceneNode> getSortedNodes()
}
```

### `SceneNode`
```java
public class SceneNode {
    public SceneNode()
    public SceneNode(String id)
    public SceneNode(String id, String tag)
    public static float[] parseHexRgba(String hex)

    public String getId() / public SceneNode setId(String id)
    public String getTag() / public SceneNode setTag(String tag)
    public int getZOrder() / public SceneNode setZOrder(int zOrder)
    public boolean isVisible() / public SceneNode setVisible(boolean visible)
    public Transform2D getTransform() / public SceneNode setTransform(Transform2D transform)
    public float getWidth() / public SceneNode setWidth(float width)
    public float getHeight() / public SceneNode setHeight(float height)
    public SceneNode setSize(float width, float height)
    public float[] getFillColorRgba() / public SceneNode setFillColorRgba(float[] rgba)
    public SceneNode setFillColor(float r, float g, float b, float a)
    public SceneNode setFillColorPremultiplied(float rPre, float gPre, float bPre, float a)
    public SceneNode setColorHex(String hex)
    public boolean isFillColorPremultiplied()
    public float[] getPremultipliedFillColor(float additionalAlpha)
    public float getCornerRadius() / public SceneNode setCornerRadius(float cornerRadius)
    public float getBorderThickness() / public SceneNode setBorderThickness(float borderThickness)
    public float[] getBorderColorRgba() / public SceneNode setBorderColorRgba(float[] rgba)
    public SceneNode setBorderColor(float r, float g, float b, float a)
    public SceneNode setBorderColorHex(String hex)
    public float[] getPremultipliedBorderColor(float additionalAlpha)
    public int getTextureId() / public SceneNode setTextureId(int textureId)
    public Rect2f getUvRect() / public SceneNode setUvRect(Rect2f uvRect)
    public Object getUserData() / public SceneNode setUserData(Object userData)
    public SceneNode getParent()
    public SceneNode addChild(SceneNode child)
    public boolean removeChild(SceneNode child)
    public void clearChildren()
    public List<SceneNode> getChildren()
    public BiConsumer<SceneNode, RenderPipeline2D> getCustomRenderer()
    public SceneNode setCustomRenderer(BiConsumer<SceneNode, RenderPipeline2D> customRenderer)
    protected boolean shouldDrawStandardQuad()
    protected void onCustomRender(RenderPipeline2D pipeline)
}
```

### `SpriteNode`
```java
public class SpriteNode extends SceneNode {
    public SpriteNode()
    public SpriteNode(String id)
    public SpriteNode(String id, String tag)
    public SpriteNode(String id, String imageTag, List<String> attributes)

    public String getImageTag() / public SpriteNode setImageTag(String imageTag)
    public List<String> getAttributes() / public SpriteNode setAttributes(List<String> attributes)
    public String getAssetPath() / public SpriteNode setAssetPath(String assetPath)
    public Texture getTexture() / public SpriteNode setTexture(Texture texture)
    public NineSliceDrawable getNineSlice() / public SpriteNode setNineSlice(NineSliceDrawable nineSlice)
    public CustomDisplayable getCustomDisplayable() / public SpriteNode setCustomDisplayable(CustomDisplayable customDisplayable)
    public void update(double dt)

    @Override protected boolean shouldDrawStandardQuad()
    @Override protected void onCustomRender(RenderPipeline2D pipeline)
}
```

### `SceneController`
```java
public final class SceneController {
    public record StageEntry(String tag, List<String> attributes, String positionName, String assetPath, Transform2D transform) {}
    public record StageSnapshot(String backgroundTag, String backgroundAssetPath, Transform2D backgroundTransform, Map<String, StageEntry> activeSprites) {}

    public SceneController(SceneGraph sceneGraph)
    public SceneController(SceneGraph sceneGraph, TextureManager textureManager, EngineLogger logger, Path projectRoot, boolean glTextureUploadEnabled)

    public void setScene(String sceneName, String transitionExpr)
    public SpriteNode showSprite(String tag, List<String> attributes, String positionOrTransform, String transitionExpr)
    public boolean hideSprite(String tag, String transitionExpr)
    public void registerImageDefinition(String key, String assetPath)
    public void registerTransform(String name, Transform2D transform)
    public void registerLayeredImage(VJavaAst.LayeredImageDef def)
    public VJavaAst.LayeredImageDef getLayeredImageDefinition(String name)
    public void setStateContext(StateStore stateStore, PersistentAccess persistentAccess)
    public void update(double dt)
    public StageSnapshot snapshotState()
    public void restoreState(StageSnapshot snapshot)
    public void clearMasterSprites()

    public SpriteNode getActiveSprite(String tag)
    public Map<String, SpriteNode> getActiveSprites()
    public String getBackgroundTag()
    public SpriteNode getBackgroundNode()
    public String getLastTransitionExpr()
    public SceneGraph getSceneGraph()
    public void setCanvasSize(float width, float height)
    public void setTransitionListener(BiConsumer<String, String> listener)
    public void setProjectRoot(Path projectRoot)
}
```

### `LayeredImage`
```java
public class LayeredImage implements CustomDisplayable {
    public static final float DEFAULT_CROSSFADE_DURATION_SECONDS = 0.20f;
    public static final String DEFAULT_MOUTH_GROUP_NAME = "mouth";

    public record LayerRenderInfo(String assetPath, float alpha) {}

    public static final class Builder {
        public Builder always(String assetPath)
        public Builder group(String groupName)
        public Builder attribute(String groupName, String attrName, boolean isDefault, String assetPath)
        public Builder attribute(String groupName, String attrName, boolean isDefault, String assetPath, String conditionExpr)
        public Builder conditional(String conditionExpr, String assetPath)
        public Builder textureManager(TextureManager textureManager)
        public Builder crossfadeDuration(float seconds)
        public Builder mouthGroupName(String mouthGroupName)
        public LayeredImage build()
    }

    public LayeredImage(VJavaAst.LayeredImageDef def)
    public LayeredImage(VJavaAst.LayeredImageDef def, TextureManager textureManager)
    public static Builder builder(String name)

    public void setAttributes(Collection<String> attributes)
    public void setAttributes(Collection<String> attributes, StateStore state, PersistentAccess persistent)
    public void resolve(StateStore state, PersistentAccess persistent)
    public void bindLipSync(LipSyncAnalyzer analyzer)
    public boolean applyMouthShape(LipSyncAnalyzer.MouthShape shape)
    @Override public void update(double dt)
    @Override public void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)
    @Override public float getPreferredWidth()
    @Override public float getPreferredHeight()
    public List<LayerRenderInfo> getActiveRenderLayers()
    public void registerLayerTexture(String assetPath, Texture texture)

    public String getName()
    public List<String> getResolvedLayerAssets()
    public List<String> getSelectedAttributes()
    public String getActiveAttribute(String groupName)
    public Map<String, String> getActiveGroupAttributes()
    public float getGroupPreviousAlpha(String groupName)
    public float getGroupCurrentAlpha(String groupName)
    public float getGroupFadeProgress(String groupName)
    public boolean isCrossfading()
    public float getCrossfadeDurationSeconds()
    public void setCrossfadeDurationSeconds(float crossfadeDurationSeconds)
    public String getMouthGroupName()
    public void setMouthGroupName(String mouthGroupName)
    public LipSyncAnalyzer getBoundLipSync()
    public TextureManager getTextureManager()
    public void setTextureManager(TextureManager textureManager)
}
```

### `CustomDisplayable`
```java
public interface CustomDisplayable {
    void update(double dt);
    void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix);
    default float getPreferredWidth()
    default float getPreferredHeight()
}
```

### `Texture`
```java
public final class Texture {
    public Texture(int textureId, int width, int height, String name, boolean premultiplied, boolean fallback)
    public Texture(int textureId, int width, int height, String name, boolean premultiplied)

    public static byte[] premultiplyRgba(byte[] straightRgba)
    public static Texture createFromRgba(int width, int height, byte[] rgbaBytes, boolean alreadyPremultiplied, String name)

    public void bind(int textureUnit)
    public void unbind()
    public void dispose()
    public int getTextureId()
    public int getWidth()
    public int getHeight()
    public String getName()
    public boolean isPremultiplied()
    public boolean isFallback()
    public boolean isDisposed()
}
```

### `TextureManager`
```java
public final class TextureManager {
    public static final int DEFAULT_FALLBACK_WIDTH = 128;
    public static final int DEFAULT_FALLBACK_HEIGHT = 128;

    public TextureManager()
    public TextureManager(EngineLogger logger)
    public TextureManager(Path assetRoot)
    public TextureManager(EngineLogger logger, Path assetRoot)

    public static byte[] generateMissingAssetRgba(int width, int height)
    public static void writePng(Path destination, int width, int height, byte[] straightRgba)
    public static byte[] readImageFileRgba(Path path, int[] outSize)

    public boolean isPackaged(String relativePath)
    public Texture loadTexture(String assetPath)
    public Texture loadTexture(Path path)
    public Texture getOrCreateFallbackTexture()
    public Texture getCached(String assetPath)
    public Texture getCached(Path path)
    public int getCacheSize()
    public Path getAssetRoot()
    public void setAssetRoot(Path assetRoot)
    public EngineLogger getLogger()
    public void clearCache()
    public void dispose()
}
```

### `NineSliceDrawable`
```java
public final class NineSliceDrawable {
    public record SliceQuad(Rect2f destRect, Rect2f uvRect) {}

    public NineSliceDrawable(Texture texture, float inset)
    public NineSliceDrawable(Texture texture, float left, float top, float right, float bottom)
    public NineSliceDrawable(int textureId, float texWidth, float texHeight, float left, float top, float right, float bottom)

    public List<SliceQuad> computeSlices(float x, float y, float width, float height)
    public void render(RenderPipeline2D pipeline, float x, float y, float width, float height)
    public void render(RenderPipeline2D pipeline, float x, float y, float width, float height, float[] tintRgba, ColorMatrix4f colorMatrix)
    public void render(RenderPipeline2D pipeline, float x, float y, float width, float height, float[] tintRgba, ColorMatrix4f colorMatrix, float rotateDegrees, float anchorX, float anchorY)

    public Texture getTexture()
    public int getTextureId()
    public float getTexWidth()
    public float getTexHeight()
    public float getLeft()
    public float getTop()
    public float getRight()
    public float getBottom()
}
```

### `ShaderProgram`
```java
public final class ShaderProgram {
    public ShaderProgram()
    public ShaderProgram(String vertexSrc, String fragmentSrc)
    public void compile(String vertexSrc, String fragmentSrc)
    public void bind()
    public void unbind()
    public void setUniformMat4(String name, float[] columnMajorMatrix)
    public void setUniformMat4(String name, Matrix4f matrix)
    public void setUniformVec4(String name, float x, float y, float z, float w)
    public void setUniformVec2(String name, float x, float y)
    public void setUniformFloat(String name, float value)
    public void setUniformInt(String name, int value)
    public int getUniformLocation(String name)
    public int getProgramId()
    public boolean isCompiled()
    public void dispose()
}
```

### `Framebuffer`
```java
public final class Framebuffer {
    public Framebuffer()
    public Framebuffer(int width, int height)
    public void init()
    public void resize(int width, int height)
    public void bind()
    public void unbind()
    public byte[] readPixelsRgba()
    public int getTextureId()
    public int getFboId()
    public int getWidth()
    public int getHeight()
    public boolean isInitialized()
    public void dispose()
}
```

### `GlfwWindow`
```java
public final class GlfwWindow {
    public GlfwWindow(long handle, String title, int windowWidth, int windowHeight)
    public void makeCurrent()
    public void swapBuffers()
    public boolean shouldClose()
    public void setShouldClose(boolean close)
    public void setTitle(String title)
    public void setVsync(boolean vsync)
    public void pollFramebufferSize()
    public void show()
    public void hide()
    public void focus()
    public void destroy()
    public long getHandle()
    public String getTitle()
    public int getWindowWidth()
    public int getWindowHeight()
    public int getFramebufferWidth()
    public int getFramebufferHeight()
    public GLCapabilities getGlCapabilities()
    public boolean isVsync()
    public boolean isDestroyed()
}
```

### `WindowManager`
```java
public final class WindowManager {
    public WindowManager()
    public WindowManager(EngineLogger logger)
    public void initDualWindows(String studioTitle, String gameTitle, int gameWidth, int gameHeight, boolean vsync)
    public void initDualWindows(String studioTitle, int studioWidth, int studioHeight, String gameTitle, int gameWidth, int gameHeight, boolean vsync)
    public void initStandaloneWindow(String gameTitle, int width, int height, boolean vsync)
    public GlfwWindow getGameWindow()
    public GlfwWindow getStudioWindow()
    public boolean hasStudioWindow()
    public void pollEvents()
    public boolean anyWindowShouldClose()
    public boolean isGlfwInitialized()
    public void dispose()
}
```

### `TextTagParser`
```java
public final class TextTagParser {
    public static final char OBJECT_REPLACEMENT_CHAR = '\uFFFC';

    public enum CueKind { WAIT_CLICK, WAIT_TIMED, PARAGRAPH, NO_WAIT, FAST }

    public record TextStyle(
            boolean bold, boolean italic, boolean underline, boolean strikethrough, boolean smallCaps,
            String colorHex, float alpha, float fontSize, float sizeDelta, String fontPath,
            float kerning, float cps, boolean wave, boolean jitter,
            String gradientStartHex, String gradientEndHex, String hyperlinkTarget
    ) {
        public static final TextStyle DEFAULT;
        public float resolveFontSize(float baseFontSize)
    }

    public record TextCue(int index, CueKind kind, double seconds) {}
    public record RubyPair(int startIndex, int endIndex, String baseText, String rubyText) {}
    public record InlineImageSpan(int charIndex, String imagePath, float width, float height) {}
    public record TextSpan(String text, TextStyle style, String rubyReading, String inlineImagePath) {
        public TextSpan withRubyReading(String reading)
    }
    public record ParsedRichText(String plainText, List<TextSpan> spans, List<TextCue> cues, int fastPrefixEndIndex, boolean hasNoWait) {
        public List<RubyPair> rubyPairs()
        public List<InlineImageSpan> inlineImages()
        public String spokenText()
    }

    public static String interpolateVariables(String raw, Function<String, Object> lookup)
    public static ParsedRichText parse(String raw)
    public static ParsedRichText parse(String raw, Function<String, Object> lookup)
}
```

### `FontAtlas`
```java
public final class FontAtlas implements AutoCloseable {
    public record GlyphMetrics(
            int codepoint, float advanceWidth, float leftSideBearing,
            float x0, float y0, float x1, float y1,
            float u0, float v0, float u1, float v1
    ) {
        public float width()
        public float height()
    }

    public static FontAtlas createBuiltinFallback(float baseSize, boolean uploadGl)
    public static FontAtlas fromTrueTypeBytes(byte[] fontBytes, float baseSize, boolean uploadGl)
    public static FontAtlas fromTrueTypeFile(Path fontPath, float baseSize, boolean uploadGl) throws IOException

    public void uploadToOpenGl()
    public GlyphMetrics getGlyph(int codepoint)
    public void ensureCodepoints(String text)
    public float getKerning(int cp1, int cp2, float fontSize)
    public float measureTextWidth(String text, float fontSize, float extraKerning)
    public boolean hasGlyph(int codepoint)
    public boolean supportsCodepoint(int codepoint)  // cmap-Treffer, kein Tofu (#5503)
    public int getGlTextureId()
    public float getBaseSize()
    public float getAscent()
    public float getAscent(float fontSize)
    public float getDescent()
    public float getLineGap()
    public float getLineHeight()
    public float getLineHeight(float fontSize)
    public int getAtlasWidth()
    public int getAtlasHeight()
    public boolean isBuiltinFallback()
    public boolean isDisposed()
    public byte[] getAtlasRgbaCopy()
    public void dispose()
    @Override public void close()
}
```

### `FontManager`
```java
public final class FontManager implements AutoCloseable {
    public FontManager()
    public FontManager(Path assetRoot, boolean systemFontFallbackEnabled)

    public static Optional<Path> discoverSystemFontPath(boolean dyslexiaFriendly)

    public FontManager registerFont(String fontKey, byte[] fontBytes)
    public FontManager registerFont(String fontKey, Path filePath) throws IOException
    public FontManager setAssetRoot(Path assetRoot) / public Path getAssetRoot()
    public FontManager setResourceProvider(ResourceProvider resourceProvider)
    public void setLocaleTextScale(float factor)
    public FontManager setDefaultFontPath(String defaultFontPath) / public String getDefaultFontPath()
    public FontManager setDyslexiaFontPath(String dyslexiaFontPath) / public String getDyslexiaFontPath()
    public FontManager setSystemFontFallbackEnabled(boolean enabled) / public boolean isSystemFontFallbackEnabled()
    public FontManager setDyslexiaFriendlyMode(boolean dyslexiaFriendlyMode) / public boolean isDyslexiaFriendlyMode()
    public FontManager setGlobalTextScale(float globalTextScale) / public float getGlobalTextScale()
    public void setDeviceTextScale(float deviceTextScale)                 // Geraetefaktor (#5553)
    public float scaleFontSize(float requestedSizePx)
    public float getAccessibilityExtraKerning()
    public float getAccessibilityLineSpacingMultiplier()
    public FontAtlas getAtlas(String fontPath, float sizePx, boolean uploadGl)
    public void dispose()
    @Override public void close()
    public boolean isDisposed()
    public int getCachedAtlasCount()
}
```

### `StyledTextLayout`
```java
public final class StyledTextLayout {
    public enum DecorationKind { UNDERLINE, STRIKETHROUGH, DROP_SHADOW, OUTLINE }

    public record GlyphQuad(
            FontAtlas atlas, int codepoint, int charIndex, int lineIndex,
            float x, float y, float width, float height, float advance, float baselineY,
            float effectiveSizePx, Rect2f uvRect, float[] colorRgba,
            boolean bold, boolean italic, boolean smallCaps,
            boolean wave, boolean jitter, boolean hasGradient
    ) {}
    public record LineDecoration(
            DecorationKind kind, int lineIndex, float x, float y, float width, float thickness,
            float[] colorRgba, int startCharIndex, int endCharIndex
    ) {}
    public record RubyLayout(
            String rubyText, FontAtlas atlas, int lineIndex, float x, float baselineY,
            float width, float height, float baseCenterX, float fontSize,
            int startCharIndex, int endCharIndex, List<GlyphQuad> rubyQuads
    ) {}
    public record InlineImageLayout(
            String imagePath, int charIndex, int lineIndex,
            float x, float y, float width, float height, float alpha
    ) {}
    public record HyperlinkHitbox(Rect2f bounds, String actionTarget, int lineIndex) {}
    public record TextLine(int lineIndex, float y, float baselineY, float width, float height, int startCharIndex, int endCharIndex) {}

    public static final class TypewriterController {
        public static final float DEFAULT_CPS = 40.0f;

        public TypewriterController(TextTagParser.ParsedRichText richText)
        public TypewriterController(TextTagParser.ParsedRichText richText, float defaultCps)

        public void reset()
        public void advance(double dt)
        public boolean clickOrAdvance()
        public boolean isWaiting()
        public boolean isTimedWait()
        public double getWaitRemainingSeconds()
        public TextTagParser.TextCue getActiveWaitCue()
        public boolean isFinished()
        public int getVisibleCharCount()
        public int getTotalCharCount()
        public boolean hasNoWait()
        public boolean shouldAutoAdvance()
        public float getDefaultCps()
        public void setDefaultCps(float defaultCps)
    }

    public StyledTextLayout(TextTagParser.ParsedRichText richText, FontManager fontManager, float maxWidth, float baseFontSize, float lineSpacing, String baseColorHex, boolean uploadGl)
    public static StyledTextLayout layout(TextTagParser.ParsedRichText richText, FontManager fontManager, float maxWidth, float baseFontSize, float lineSpacing, String baseColorHex, boolean uploadGl)

    public StyledTextLayout setDropShadow(float offsetX, float offsetY, String shadowColorHex)
    public StyledTextLayout setOutline(float thickness, String outlineColorHex)
    public void render(RenderPipeline2D pipeline, TextureManager textureManager, float originX, float originY, double elapsedTimeSeconds)
    public void render(RenderPipeline2D pipeline, TextureManager textureManager, float originX, float originY, double elapsedTimeSeconds, int visibleCharLimit, float globalAlpha)
    public Optional<String> hitTestHyperlink(float localX, float localY)
    public Optional<String> hitTestHyperlink(float canvasX, float canvasY, float originX, float originY)

    public TextTagParser.ParsedRichText getRichText()
    public float getMaxWidth()
    public float getBaseFontSize()
    public float getLineSpacing()
    public List<GlyphQuad> getGlyphQuads()
    public List<LineDecoration> getDecorations()
    public List<RubyLayout> getRubyLayouts()
    public List<InlineImageLayout> getInlineImages()
    public List<HyperlinkHitbox> getHyperlinkHitboxes()
    public List<TextLine> getLines()
    public int getLineCount()
    public float getTotalWidth()
    public float getTotalHeight()
    public float getShadowOffsetX()
    public float getShadowOffsetY()
    public float getOutlineThickness()
}
```

### `ATLTransform`
```java
public final class ATLTransform {
    public static final class Builder {
        public Builder set()
        public Builder set(String property, String value)
        public Builder linear(double durationSeconds)
        public Builder ease(double durationSeconds)
        public Builder easein(double durationSeconds)
        public Builder easeIn(double durationSeconds)
        public Builder easeout(double durationSeconds)
        public Builder easeOut(double durationSeconds)
        public Builder easeInOut(double durationSeconds)
        public Builder smoothstep(double durationSeconds)
        public Builder interpolate(double durationSeconds, Easing.EaseType easeType)
        public Builder cubicBezier(double durationSeconds, float p1x, float p1y, float p2x, float p2y)
        public Builder pause(double durationSeconds)
        public Builder repeat()
        public Builder repeat(int count)
        public Builder repeat(int count, ATLTransform body)
        public Builder parallel(ATLTransform... branches)
        public Builder parallel(List<ATLTransform> branches)
        public Builder block(ATLTransform... children)
        public Builder block(List<ATLTransform> children)
        public Builder choice(List<ATLTransform> children)
        public Builder choice(List<ATLTransform> children, RandomGenerator random)
        public Builder choice(RandomGenerator random, ATLTransform... children)
        public Builder step(VJavaAst.AtlStep astStep)
        public Builder xpos(float xpos) / public Builder ypos(float ypos)
        public Builder xanchor(float xanchor) / public Builder yanchor(float yanchor)
        public Builder xalign(float xalign) / public Builder yalign(float yalign)
        public Builder zoom(float zoom) / public Builder xzoom(float xzoom) / public Builder yzoom(float yzoom)
        public Builder rotate(float rotateDegrees) / public Builder alpha(float alpha) / public Builder blur(float blur)
        public Builder parallaxX(float parallaxX) / public Builder parallaxY(float parallaxY)
        public Builder crop(Rect2f crop) / public Builder crop(float x, float y, float width, float height)
        public Builder colorMatrix(ColorMatrix4f colorMatrix) / public Builder matrixcolor(String expr)
        public Builder property(String key, String value)
        public ATLTransform build()
    }

    public static ATLTransform fromAst(List<VJavaAst.AtlStep> steps)
    public static ATLTransform fromAst(VJavaAst.TransformDef transformDef)
    public static Builder builder()
    public static ColorMatrix4f parseColorMatrix(String expr)
    public static Rect2f parseCropRect(String expr)

    public void start(Transform2D target)
    public void update(double dt, Transform2D target)
    public boolean isFinished()
    public boolean isStarted()
    public double getElapsedSeconds()
    public void reset()
}
```

### `AnimationEngine`
```java
public final class AnimationEngine {
    public void play(String id, SceneNode node, ATLTransform anim)
    public void play(String id, SceneNode node, ATLTransform anim, Runnable onComplete)
    public boolean stop(String id)
    public void stopAll()
    public void update(double dt)
    public boolean isPlaying(String id)
    public int getActiveCount()
    public ATLTransform getAnimation(String id)
    public List<String> getActiveIds()
}
```

### `Transition`
```java
public final class Transition {
    public enum Kind {
        NONE, DISSOLVE, FADE, PIXELLATE, MOVE, EASE,
        WIPE_LEFT, WIPE_RIGHT, WIPE_UP, WIPE_DOWN,
        SLIDE_LEFT, SLIDE_RIGHT, PUSH_LEFT, PUSH_RIGHT,
        IRIS_IN, IRIS_OUT, BLINDS, SQUARES, IMAGE_DISSOLVE, MULTIPLE
    }

    public static final float DEFAULT_DURATION_SECONDS = 0.5f;
    public static final String DEFAULT_FADE_COLOR_HEX = "#000000";
    public static final float DEFAULT_RAMP_LENGTH = 8.0f;
    public static final int DEFAULT_SLICE_COUNT = 16;

    public static Transition none()
    public static Transition dissolve(float durationSeconds)
    public static Transition fade(float durationSeconds)
    public static Transition fade(float durationSeconds, String fadeColorHex)
    public static Transition pixellate(float durationSeconds)
    public static Transition move(float durationSeconds)
    public static Transition ease(float durationSeconds)
    public static Transition ease(float durationSeconds, Easing.EaseType easeType)
    public static Transition wipeLeft(float durationSeconds) / public static Transition wipeRight(float durationSeconds)
    public static Transition wipeUp(float durationSeconds) / public static Transition wipeDown(float durationSeconds)
    public static Transition slideLeft(float durationSeconds) / public static Transition slideRight(float durationSeconds)
    public static Transition pushLeft(float durationSeconds) / public static Transition pushRight(float durationSeconds)
    public static Transition irisIn(float durationSeconds) / public static Transition irisOut(float durationSeconds)
    public static Transition blinds(float durationSeconds, int sliceCount)
    public static Transition squares(float durationSeconds, int sliceCount)
    public static Transition imageDissolve(String maskImagePath, float durationSeconds, float rampLength, boolean reverseMask)
    public static Transition multiple(Transition... subTransitions)
    public static Transition multiple(List<Transition> subTransitions)
    public static Transition parse(String expr)

    public Kind getKind()
    public float getDurationSeconds()
    public String getFadeColorHex()
    public float[] getFadeColorRgba()
    public String getMaskImagePath()
    public float getRampLength()
    public boolean isReverseMask()
    public int getSliceCount()
    public List<Transition> getSubTransitions()
    public Easing.EaseType getEaseType()
}
```

### `TransitionManager`
```java
public final class TransitionManager {
    public void startTransition(Transition transition)
    public void update(double dt)
    public void cancel()
    public boolean isActive()
    public float getProgress()
    public Transition getActiveTransition()
    public int getActiveStepIndex()
    public float getActiveStepProgress()
    public Transition getCurrentEffectiveTransition()

    public void initGl(int logicalW, int logicalH)
    public void captureFromFbo(Framebuffer src)
    public void renderComposite(Framebuffer toFbo, TextureManager texMgr, int targetWidth, int targetHeight)
    public void renderStage(Framebuffer stage, TextureManager texMgr)
    public void disposeGl()
    public boolean isGlInitialized()
    public Framebuffer getFromFramebuffer()
}
```

### `ParticleSystem`
```java
public final class ParticleSystem implements CustomDisplayable {
    public static final float DEFAULT_WIDTH = RenderPipeline2D.DEFAULT_LOGICAL_WIDTH;
    public static final float DEFAULT_HEIGHT = RenderPipeline2D.DEFAULT_LOGICAL_HEIGHT;

    public enum EmitterKind { SNOW_BLOSSOM, RAIN, CHERRY_BLOSSOM, SPARKS, DUST }

    public static final class Particle {
        public float x, y, vx, vy, rotation, angularVelocity, size, alpha, life, maxLife;
        public final float[] colorRgba;
        public float swayPhase, swayAmplitude, swayFrequency;

        public Particle(float x, float y, float vx, float vy, float rotation, float angularVelocity, float size, float alpha, float life, float maxLife, float[] colorRgba)
        public float getX() / public float getY() / public float getVx() / public float getVy()
        public float getRotation() / public float getAngularVelocity() / public float getSize()
        public float getAlpha() / public float getLife() / public float getMaxLife() / public float[] getColorRgba()
    }

    public static final class ParticleEmitter {
        public ParticleEmitter(EmitterKind kind, List<Particle> particles, float boundsWidth, float boundsHeight, float speed, float windX, Random random)
        public void update(double dt)
        public void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)
        public EmitterKind getKind() / public List<Particle> getParticles() / public int getParticleCount()
        public float getBoundsWidth() / public float getBoundsHeight() / public ParticleEmitter setBounds(float width, float height)
        public float getWindX() / public ParticleEmitter setWindX(float windX)
        public float getSpeed() / public ParticleEmitter setSpeed(float speed)
        public Texture getTexture() / public ParticleEmitter setTexture(Texture texture)
        public boolean isActive() / public ParticleEmitter setActive(boolean active)
    }

    public ParticleSystem()
    public ParticleSystem(float width, float height)

    public static ParticleEmitter snowBlossom(int count, float speed, float windX)
    public static ParticleEmitter snowBlossom(int count, float speed, float windX, Random random)
    public static ParticleEmitter rain(int count, float speed, float windX)
    public static ParticleEmitter rain(int count, float speed, float windX, Random random)
    public static ParticleEmitter cherryBlossoms(int count)
    public static ParticleEmitter cherryBlossoms(int count, Random random)
    public static ParticleEmitter sparks(int count)
    public static ParticleEmitter sparks(int count, Random random)
    public static ParticleEmitter dust(int count)
    public static ParticleEmitter dust(int count, Random random)

    public ParticleSystem addEmitter(ParticleEmitter emitter)
    public boolean removeEmitter(ParticleEmitter emitter)
    public void clearEmitters()
    public List<ParticleEmitter> getEmitters()
    public int getTotalParticleCount()
    @Override public void update(double dt)
    public void render(RenderPipeline2D pipeline)
    @Override public void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)
    @Override public float getPreferredWidth()
    @Override public float getPreferredHeight()
    public SpriteNode toSceneNode(String id)
    public SpriteNode attachToForeground(SceneGraph sceneGraph)
}
```

### `VideoPlayer`
```java
public final class VideoPlayer implements AutoCloseable {
    public enum State { STOPPED, PLAYING, PAUSED, ENDED }

    public interface FrameSource extends AutoCloseable {
        int getWidth();
        int getHeight();
        double getFps();
        byte[] nextRgbaFrame();
        void reset();
        @Override void close();
    }

    public static final class ProceduralTestFrameSource implements FrameSource {
        public ProceduralTestFrameSource(int width, int height, double fps)
        public ProceduralTestFrameSource(int width, int height, double fps, int totalFrames)
        @Override public int getWidth() / @Override public int getHeight() / @Override public double getFps()
        @Override public byte[] nextRgbaFrame() / @Override public void reset() / @Override public void close()
        public int getFrameIndex() / public int getTotalFrames()
    }

    public static final class FfmpegProcessFrameSource implements FrameSource {
        public FfmpegProcessFrameSource(Path videoPath)
        public FfmpegProcessFrameSource(Path videoPath, int width, int height, double fps)
        public FfmpegProcessFrameSource(Path videoPath, int width, int height, double fps, EngineLogger logger)
        public static boolean isFfmpegAvailable()
        @Override public int getWidth() / @Override public int getHeight() / @Override public double getFps()
        @Override public byte[] nextRgbaFrame() / @Override public void reset() / @Override public void close()
        public boolean isAvailable() / public String getErrorMessage()
    }

    public VideoPlayer()
    public VideoPlayer(boolean glEnabled)
    public VideoPlayer(EngineLogger logger, boolean glEnabled)

    public void play(Path videoPath)
    public void play(FrameSource source)
    public void pause()
    public void resume()
    public void stop()
    public void setLoop(boolean loop) / public boolean isLoop()
    public void update(double dt)
    @Override public void close()

    public Texture getCurrentTexture()
    public byte[] getLatestFrameRgba()
    public FrameSource getFrameSource()
    public State getState()
    public boolean isPlaying() / public boolean isPaused() / public boolean isStopped() / public boolean isEnded()
    public long getCurrentFrameIndex()
    public int getWidth() / public int getHeight() / public double getFps()
    public boolean isGlEnabled() / public void setGlEnabled(boolean glEnabled)
}
```

### `MovieSprite`
```java
public class MovieSprite extends SpriteNode implements AutoCloseable {
    public MovieSprite()
    public MovieSprite(String id)
    public MovieSprite(boolean glEnabled)
    public MovieSprite(String id, boolean glEnabled)
    public MovieSprite(String id, VideoPlayer videoPlayer)
    public MovieSprite(String id, String tag, VideoPlayer videoPlayer)

    public MovieSprite play(Path videoPath)
    public MovieSprite play(VideoPlayer.FrameSource source)
    public void pause()
    public void resume()
    public void stop()
    public MovieSprite setLoop(boolean loop)
    public boolean isLoop()
    @Override public void update(double dt)
    public VideoPlayer getVideoPlayer()
    @Override public void close()
}
```


### `ObjectMotionController`
Interaktive Bewegungs-, WASD-, 2D-Physik- und AABB-Kollisionssteuerung auf `SceneController`-Sprites:
```java
public final class ObjectMotionController {
    public static final Set<String> SUPPORTED_EASINGS;
    public record MotionInput(boolean up, boolean down, boolean left, boolean right, boolean jumpPressed) { ... }

    public ObjectMotionController(Map<String, SpriteNode> activeSprites)
    public void startMove(String tag, float x, float y, boolean relative, double durationSeconds, String easing)
    public void enableWasd(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY, boolean normalizeDiagonal)
    public void disableWasd(String tag)
    public void enablePhysics(String tag, float gravityPxPerSec2, float jumpForcePxPerSec, float groundY)
    public void disablePhysics(String tag)
    public void registerCollisionTrigger(String tagA, String tagB, String targetLabel)
    public void setCollisionJumpListener(Consumer<String> listener)
    public List<String> update(double dt, MotionInput input)
    public boolean hasActiveWasd()
    public boolean hasActivePhysics()
    public boolean isGrounded(String tag)
}
```
- `SceneController` ergänzt `updateMotion(double dt, ObjectMotionController.MotionInput)` und `getMotionController()`.

### `DynamicTextureAtlas`
```java
public final class DynamicTextureAtlas implements AutoCloseable {
    public record AtlasRegion(String key, int x, int y, int width, int height, Rect2f uvRect) {}
    public record BatchStats(int spriteCount, int originalBindCount, int atlasBindCount, double bindReductionRatio) {}

    public DynamicTextureAtlas()
    public DynamicTextureAtlas(int initialSize, int maxSize, int paddingPx)
    public AtlasRegion pack(String key, int width, int height, byte[] straightRgba)
    public AtlasRegion packFromFile(String key, Path imagePath)
    public Optional<AtlasRegion> getRegion(String key)
    public boolean contains(String key)
    public BatchStats computeBatchStats(List<String> drawKeys)
    public void uploadToOpenGl()
    public int getRegionCount() / public int getAtlasWidth() / public int getAtlasHeight()
    public int getGlTextureId() / public boolean isDirty() / public byte[] getAtlasRgbaCopy()
    public void dispose() / @Override public void close()
}
```

### `AnimatedSpriteNode`
```java
public class AnimatedSpriteNode extends SpriteNode {
    public enum PlayMode { LOOP, PING_PONG, ONCE }

    public AnimatedSpriteNode(String id, int columns, int rows, float fps)
    public AnimatedSpriteNode(String id, int columns, int rows, float fps, PlayMode playMode)
    public AnimatedSpriteNode(String id, String tag, int columns, int rows, float fps, PlayMode playMode)
    @Override public void update(double dt)
    public Rect2f computeFrameUv(int frameIndex)
    public void reset()
    public int getColumns() / public int getRows() / public int getFrameCount() / public AnimatedSpriteNode setFrameCount(int frameCount)
    public float getFps() / public AnimatedSpriteNode setFps(float fps)
    public PlayMode getPlayMode() / public AnimatedSpriteNode setPlayMode(PlayMode playMode)
    public int getCurrentFrame() / public AnimatedSpriteNode setCurrentFrame(int frameIndex)
    public boolean isPaused() / public AnimatedSpriteNode setPaused(boolean paused) / public boolean isFinished()
}
```

### `WebpVp8lDecoder`
```java
public final class WebpVp8lDecoder {
    public record DecodedRgba(int width, int height, byte[] straightRgba) {}

    public static boolean isWebp(byte[] data)
    public static DecodedRgba decode(byte[] data)
}
```

### Ergänzte Wave-2a-APIs in bestehenden Grafikklassen
- `RenderPipeline2D`: `PostProcessConfig`, `pushScissor`, `popScissor`, `getActiveScissor`, `getScissorDepth`, `intersectScissorRects`, `toGlScissorBox`, `drawMsdfTextQuad`, `computeSoftShadowAlpha`, `computeGaussianWeights`, `computeBloomBrightness`, `setPostProcessConfig`, `getPostProcessConfig`, `setSceneBlurRadius`, `getSceneBlurRadius`, `setBloomConfig`, `isBloomEnabled`, `getLastFrameNodeBlurRadius`
- `SceneNode`: `setShadow`, `setShadowOffset`, `getShadowOffsetX`, `getShadowOffsetY`, `getShadowRadius`, `setShadowRadius`, `getShadowColorRgba`, `setShadowColorRgba`, `setShadowColorHex`, `hasShadow`, `getPremultipliedShadowColor`
- `TextureManager`: `DecodedImage`, `preloadAsync`, `preloadAllAsync`, `isPreloaded`, `getPreloadedCount`, `uploadPreloadedTextures` sowie WebP/VP8L-Dispatch in `readImageFileRgba`
- `FontAtlas`: `GlyphFieldMode`, `createSdfBuiltinFallback`, `fromTrueTypeBytesSdf`, `computeSdfFromCoverage`, `evaluateMsdfMedian`, `evaluateSdfCoverage`, `getFieldMode`, `getSdfSpreadPx`
- `StyledTextLayout`: Japanische Kinsoku-Shori-Umbruchregeln in `wrapAtoms` (`KINSOKU_NO_START` / `KINSOKU_NO_END`)

### Wave P2-4 3D-Pipeline & Hybrid-2D/3D-Klassen
- `Mesh3D`: Prozedurale Primitiven (`createPlane`, `createCube`, `createSphere`, `createCylinder`), `.obj`/`.mtl`-Parser (`parseObj`, `loadObj`), binärer `.glb`-Parser (`parseGlb`, `loadGlb`), `BoundingBox3D`, `BoundingSphere3D`, `SubMesh`, `computeTangents`, `computeSmoothNormals`, `MeshUploadQueue`.
- `Material3D`: `ShaderStyle { PBR, TOON, WATER, CUTOUT, DECAL }`, `defaultPbr`, `withOverrides`, `evaluateCookTorranceGgxNdf`, `evaluateToonQuantization`, `evaluateFresnelSchlick`, `resolveSharedAlbedoTexture`.
- `Camera3D`: `ProjectionMode { PERSPECTIVE, ORTHOGRAPHIC }`, `Ray3D`, `CameraRail`, `ShotPreset`, FOV `[50°, 110°]`, `moveTo`, `applyWasdInput` (`±89°` Pitch-Clamp, Strafe-Tilt-Toggle), Dialog-Fokus-Blend, quadratisches Trauma-Decay, `resolveSpringArmPosition`, Stereo-Eye-Matrizen, Frustum-AABB-Culling, `screenPointToRay`, `rayIntersectsAabbDistance`.
- `Scene3DWorld`: `Node3D` (inkl. LOD-Hysterese, Billboards, Collider, 2D-Surface-Attach), `Light3D`, `Fog3DConfig`, `Skydome3D`, `InspectItemOverlay`, `Minimap3DProjector`, `Scene3DSnapshot`, `Scene3DPreloader`, `selectTopNearestLights`, `getSortedDrawNodes`, `pickNode`, `moveWithWallCollision`, `computePlanarReflectionMatrix`, `getNode`, `reset`.
- `RenderPipeline3D`: OpenGL 3.3 Core (`implements IRenderPipeline`), `ShadowQuality`, `DebugViewMode`, `COMPOSITE_PASS_ORDER`, `GLOBAL_CAMERA_UBO_STD140_BYTES = 176`, `verifyStd140UboAlignment`, `validateCore3DShaders`, `computeInternalRenderSize`, `setFallbackTo2dBackdrop`, `getMode` -> `RenderMode.MODE_3D`.

### P0-Welle 10: Shaping, BiDi, MSDF (#2622, #2624, #2625)
```java
public final class OpenTypeFontFile {
    public static OpenTypeFontFile parse(byte[] fontBytes)
    public int unitsPerEm() / numGlyphs() / ascender() / descender()
    public int glyphForCodepoint(int codepoint)
    public SortedMap<Integer, Integer> cmapEntries()
    public int advanceWidth(int glyphId) / leftSideBearing(int glyphId) / glyphClass(int glyphId)
    public boolean isMark(int glyphId) / hasTable(String tag) / hasGlyfOutlines()
    public List<String> tableTags()
    public byte[] tableBytes(String tag) / rawGlyphData(int glyphId)
    public List<Integer> compositeComponents(int glyphId)
    public GlyphOutline outline(int glyphId)
    public int[] lookupIndices(boolean gsubTable, List<String> scriptTags, String featureTag)
    public List<Lookup> gsubLookups() / gposLookups()
    public Set<String> scriptTags(boolean gsubTable)
    public int legacyKerning(int left, int right)
    public static long pairKey(int left, int right)
}

public final class OpenTypeFontBuilder {
    public OpenTypeFontBuilder(String familyName, int unitsPerEm, int ascender, int descender)
    public int addGlyph(String name, int advanceWidth, List<OpenTypeFontFile.Contour> contours)
    public OpenTypeFontBuilder mapCodepoint(int codepoint, int glyphId) / markGlyph(int glyphId)
    public OpenTypeFontBuilder addSingleSubstitution(String script, String feature, int from, int to)
    public OpenTypeFontBuilder addLigature(String script, String feature, int ligature, int... components)
    public OpenTypeFontBuilder addPairAdjustment(String script, String feature, int left, int right, int xAdvance)
    public OpenTypeFontBuilder addMarkToBase(String script, String feature, int base, Anchor baseAnchor, int mark, Anchor markAnchor)
    public byte[] build()
    public static OpenTypeFontFile.Contour rectangle(int x0, int y0, int x1, int y1) / ellipse(int cx, int cy, int rx, int ry)
    public static byte[] assemble(Map<String, byte[]> tables)
    public static byte[] cmapTable(SortedMap<Integer, Integer> mapping) / headTable(...) / postTable()
    public static long checksum(byte[] bytes)
}

public interface TextShaper {
    enum Direction { LTR, RTL }
    record ShapedGlyph(int glyphId, int cluster, int xAdvance, int yAdvance, int xOffset, int yOffset)
    record ShapedRun(List<ShapedGlyph> glyphs, String script, Direction direction) { totalAdvance(); glyphIds(); clusters(); }
    ShapedRun shape(String text, String script, Direction direction)   // script/direction null = automatisch
    default ShapedRun shape(String text, String script, Direction direction, FontFeatureSet features)   // #2649, OpenTypeShaper wertet die Features aus
    String backendName()
}
public final class OpenTypeShaper implements TextShaper { public OpenTypeShaper(OpenTypeFontFile font); public static String detectScript(String text) }
public final class HarfBuzzTextShaper implements TextShaper {
    public HarfBuzzTextShaper(OpenTypeFontFile font) / HarfBuzzTextShaper(TextShaper delegate)
    public static boolean isNativeBindingAvailable()
    public TextShaper delegate()
}

public final class UnicodeBidiAlgorithm {
    public static final int MAX_DEPTH = 125, REMOVED = -1, DIRECTION_AUTO = -1, DIRECTION_LTR = 0, DIRECTION_RTL = 1;
    public enum BidiClass { L, R, AL, EN, ES, ET, AN, CS, NSM, BN, B, S, WS, ON, LRE, LRO, RLE, RLO, PDF, LRI, RLI, FSI, PDI; static BidiClass of(int cp) }
    public record Result(int paragraphLevel, int[] levels) { public int[] visualOrder() }
    public record ConformanceReport(int total, int passed, List<String> failures) { public double passRate() }
    public static Result resolve(String text, int paragraphDirection)              // Ebenen je char
    public static Result resolveCodepoints(int[] codepoints, int paragraphDirection)
    public static Result resolveClasses(BidiClass[] classes, int paragraphDirection)
    public static String toVisual(String text, int paragraphDirection)
    public static int[] reorderLine(int[] levels)
    public static ConformanceReport runBidiTestFile(Path file) / runBidiTestLines(List<String> lines)
    public static ConformanceReport runBidiCharacterTestFile(Path file) / runBidiCharacterTestLines(List<String> lines)
}

public final class MsdfGlyphGenerator {
    public static final int RED, GREEN, BLUE, CYAN, MAGENTA, YELLOW, WHITE;
    public static final String FRAGMENT_SHADER_GLSL;
    public record MsdfBitmap(int width, int height, float[] channels, double scale, double translateX, double translateY, double pxRange) {
        public float texel(int x, int y, int channel); public float[] sample(double tx, double ty);
        public double medianDistance(double tx, double ty); public MsdfBitmap quantizedToHalfFloat(); public byte[] toRgba8TopDown();
    }
    public record EdgeErrorReport(double rmsEdgeErrorEm, double rmsEdgeErrorPx, double rmsCoverageError, double maxCoverageError, int edgePixels, int magnification)
    public static float median(float r, float g, float b)
    public static MsdfBitmap generate(OpenTypeFontFile.GlyphOutline outline, double scale, double pxRange)
    public static MsdfBitmap generate(OpenTypeFontFile.GlyphOutline outline, int width, int height, double scale, double translateX, double translateY, double pxRange)
    public static double referenceSignedDistance(OpenTypeFontFile.GlyphOutline outline, double x, double y)
    public static EdgeErrorReport measureEdgeError(OpenTypeFontFile.GlyphOutline outline, MsdfBitmap bitmap, int magnification, int unitsPerEm)
}
```

### P0-Welle 15: Terrain (`TerrainHeightmap`, `CdlodTerrain`, #3825)
```java
public final class TerrainHeightmap {
    public TerrainHeightmap(int samplesX, int samplesZ, double spacing)
    public int samplesX(); public int samplesZ(); public double spacing()
    public float height(int ix, int iz); public void setHeight(int ix, int iz, float height)
    public double sample(double x, double z)                       // bilinear, geklemmt
    public float[] minMax(int x0, int z0, int x1, int z1)
    public void readRect(int x0, int z0, int w, int h, float[] out); public void writeRect(int x0, int z0, int w, int h, float[] src)
    public long contentHash(); public float[] toArray()
}

public final class CdlodTerrain {
    public static final String VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL;
    public static final int MAX_LODS = 16, INSTANCE_FLOATS = 4;
    public record SelectedNode(double x, double z, double size, int lod, int quads, float minY, float maxY) { spacing(); contains(x, z) }
    public record GridMesh(int quads, float[] positions, int[] indices) { vertexCount() }
    public CdlodTerrain(TerrainHeightmap heightmap, int gridDim, int lodCount, double lod0Range, double morphStartRatio)
    public TerrainHeightmap heightmap(); public int gridDim(); public int lodCount()
    public double nodeSize(int lod); public double range(int lod); public double morphStart(int lod)
    public List<SelectedNode> select(double camX, double camY, double camZ)
    public static double morphFactor(double distance, double start, double end)
    public double[] morphVertex(SelectedNode node, int gx, int gz, double camX, double camY, double camZ, double[] out)
    public double surfaceHeight(List<SelectedNode> selection, double camX, double camY, double camZ, double x, double z)
    public static GridMesh gridMesh(int quads)
    public static float[] instanceData(List<SelectedNode> nodes)   // je Knoten (x, z, spacing, lod)
    public float[] morphUniforms()                                 // je LOD (morphStart, morphEnd)
}

public final class CdlodTerrainRenderer {                           // aktueller GL-Kontext (3.3 Core+) erforderlich
    public CdlodTerrainRenderer(CdlodTerrain terrain)
    public int draw(List<CdlodTerrain.SelectedNode> selection, double camX, double camY, double camZ, float[] viewProjection)
    public float[][] captureVertices(List<CdlodTerrain.SelectedNode> selection, double camX, double camY, double camZ)  // Transform-Feedback
    public float heightMin(); public float heightMax(); public void dispose()
}
```
Hinweis: Morphing in Weltkoordinaten (`world0 - fract(grid/2)·2·spacing·k`), damit Kantenvertices benachbarter Knoten
auch in Float bitgleich sind. `CdlodTerrainRenderer` ist noch nicht in `RenderPipeline3D` verdrahtet; echte GPU-Tests
im Source-Set `gpuTest`.

### P0-Welle 16: 2D-Render-Graph, Deferred-2D, GI, AZDO, Shader-Transpiler (#1422–#1426)
```java
public enum GpuTextureFormat { RGBA8, RGBA16, RGBA16F, RG16F, R16F, R32F; int bytesPerPixel(); int glInternalFormat() }

public final class FrameGraph2D {
    public record ResourceHandle(int id, String name)
    public enum Access { UNDEFINED, RENDER_TARGET_WRITE, SHADER_READ }
    public record Barrier(String resource, String physical, Access before, Access after)
    public record PhysicalTexture(int index, int width, int height, GpuTextureFormat format) { long bytes() }
    public interface PassContext { String passName(); int physicalTexture(ResourceHandle h); GpuTextureFormat format(ResourceHandle h) }
    public interface PassExecutor { void execute(PassContext context) }
    public static final class FrameGraphCycleException extends IllegalStateException { List<String> cycle() }
    public final class Pass { String name(); Pass reads(ResourceHandle h, GpuTextureFormat... accepted); Pass writes(ResourceHandle h); Pass sideEffect() }
    public FrameGraph2D aliasAwareFormatNegotiation(boolean enabled)
    public ResourceHandle createTexture(String name, int width, int height, GpuTextureFormat... preferred)
    public ResourceHandle importTexture(String name, int width, int height, GpuTextureFormat format)
    public Pass addPass(String name, PassExecutor executor)
    public Compiled compile(Set<GpuTextureFormat> supportedFormats)
    public final class Compiled {
        List<String> passOrder(); List<String> culledPasses(); int transientResourceCount(); int physicalTextureCount()
        List<PhysicalTexture> physicalTextures(); double allocationReduction(); int physicalIndex(ResourceHandle h)
        GpuTextureFormat format(ResourceHandle h); int[] lifetime(ResourceHandle h); List<Barrier> barriersBefore(String pass)
        void execute()
    }
}

public final class Deferred2DRenderer {
    public static final int ATTACHMENT_COUNT = 4, SAMPLE_FLOATS = 14;   // S_ALBEDO_R … S_EMISSION_B
    public static final List<GpuTextureFormat> ATTACHMENT_FORMATS;      // RGBA8, RGBA16, RGBA8, RGBA16F
    public static final String GEOMETRY_VERTEX_SHADER_GLSL, GEOMETRY_FRAGMENT_SHADER_GLSL, LIGHTING_FRAGMENT_SHADER_GLSL;
    public interface SurfaceSampler { void sample(float u, float v, float[] out) }
    public record MaterialSprite(float x, float y, float width, float height, float depth, SurfaceSampler surface)
    public record Light2D(float x, float y, float z, float radius, float r, float g, float b, float intensity)
    public record GeometryPassStats(int passes, int sprites, long fragments, long[] attachmentWrites)
    public static final class GBuffer { int width(); int height(); float value(int att, int x, int y, int ch); int rawNormal16(int x, int y, int ch); float[] normal(int x, int y, float[] out) }
    public Deferred2DRenderer(int width, int height)
    public GBuffer gBuffer(); public GeometryPassStats geometryPass(List<MaterialSprite> sprites)
    public float[] lightingPass(List<Light2D> lights, float ambientR, float ambientG, float ambientB)
    public static char encodeUnorm16(float v); public static float decodeUnorm16(int raw); public static int encodeUnorm8(float v)
}

public final class RadianceCascadesGI {
    public static final int BASE_RAYS = 4, BRANCHING = 4; public static final String CASCADE_MERGE_COMPUTE_GLSL;
    public static final class Scene { Scene(int w, int h); Scene emitter(x0, y0, x1, y1, r, g, b); Scene wall(x0, y0, x1, y1, r, g, b); boolean isOpaque(x, y) }
    public RadianceCascadesGI(int width, int height, int cascadeCount)
    public static int probeSpacing(int c); public static int rayCount(int c); public static float intervalStart(int c)
    public int probesX(int c); public int probesY(int c); public long raysPerCascade(int c)
    public static long raysPerCascade(int width, int height, int c)
    public float[] compute(Scene scene, int bounces)              // RGB-Fluenz je Pixel
}

public final class MultiDrawIndirectBatcher {
    public static final int INSTANCE_FLOATS = 8, COMMAND_INTS = 4, FRAMES_IN_FLIGHT = 3, VERTICES_PER_SPRITE = 4;
    public static final String VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL;   // GLSL 460, SSBO + sampler2DArray
    public record TextureSlot(int arrayIndex, int layer)
    public static final class TextureArrayIndirection { TextureArrayIndirection(int maxLayers); TextureSlot register(String key, int w, int h); int arrayCount(); int layerCount(int a) }
    public interface IndirectDrawBackend { ByteBuffer mapPersistentBuffer(int bytes, String kind); void waitForSlot(int slot); void bindMaterial(int m); void multiDrawArraysIndirect(int m, long offset, int drawCount); void fenceSlot(int slot) }
    public static final class RecordingBackend implements IndirectDrawBackend { … drawCalls(), drawOffset(i), commandBuffer(), instanceBuffer() … }
    public MultiDrawIndirectBatcher(int maxSprites, int maxMaterials, IndirectDrawBackend backend)
    public int registerMaterial(String pipeline, int arrayIndex)
    public void beginFrame(); public void submit(int material, float x, float y, float w, float h, float rotation, int layer, int rgba, float depth)
    public int endFrame()                                         // = Draw-Calls = nicht leere Buckets
}

public final class Deferred2DGlRenderer implements AutoCloseable {     // GL-Kontext erforderlich
    public record GlMaterial(int albedo, int normalHeight, int material, int emission)
    public record GlSprite(float x, float y, float width, float height, float depth, GlMaterial material)
    public Deferred2DGlRenderer(int width, int height)
    public static GlMaterial bakeMaterial(int texWidth, int texHeight, Deferred2DRenderer.SurfaceSampler surface)
    public static void deleteMaterial(GlMaterial material); public int attachmentTexture(int attachment)
    public int geometryPass(List<GlSprite> sprites); public int lastDrawCalls(); public int lastPasses()
    public float[] readAttachment(int attachment); public int[] readAttachmentUnorm16(int attachment); public void close()
}

public final class RadianceCascadesGlPass implements AutoCloseable {   // GL-4.1-Kontext erforderlich
    public static final float SKIP_MIN_DISTANCE = 4; public static final String CASCADE_FRAGMENT_GLSL;
    public RadianceCascadesGlPass(int width, int height, int cascadeCount)
    public void uploadScene(RadianceCascadesGI.Scene scene); public void buildDistanceField()
    public void compute(int bounces); public void solveCascades(); public void initRadiating()
    public int lastPasses(); public float[] readFluence(); public void close()
}

public final class GlSpriteIndirectBackend implements MultiDrawIndirectBatcher.IndirectDrawBackend, AutoCloseable {
    public static final String VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL;   // GLSL 410, Instanzattribute + sampler2DArray
    public GlSpriteIndirectBackend(int maxMaterials)
    public void setMaterialTextureArray(int material, int textureArray); public void setProjection(float[] columnMajor)
    public int drawCalls(); public int totalDrawCalls(); public int fenceWaits(); public void close()
}

public final class MsdfTextGlRenderer implements AutoCloseable {       // GL-Kontext erforderlich
    public static final int INSTANCE_FLOATS = 8; public static final String VERTEX_SHADER_GLSL;
    public MsdfTextGlRenderer(int maxGlyphs)
    public static int uploadRgba16f(MsdfGlyphGenerator.MsdfBitmap bitmap)
    public void setStyle(float pxRange, float[] textColor, float[] outlineColor, float outlineWidth, float[] shadowColor, float shadowOffsetU, float shadowOffsetV, float shadowSoftness)
    public void drawGlyphs(int texture, float[] instances, int count, int viewportW, int viewportH)
    public void uploadGlyphs(float[] instances, int count); public void drawUploaded(int texture, int count, int viewportW, int viewportH)
    public int lastDrawCalls(); public void close()
}

public final class ShaderTranspiler {
    public enum Stage { VERTEX, FRAGMENT, COMPUTE }; public enum Target { OPENGL_CORE, VULKAN }
    public record StageSource(String name, Stage stage, String glsl); public record ProgramSource(String name, List<StageSource> stages)
    public record CompiledStage(String name, Stage stage, Target target, String glsl, String sha256)
    public record RoundTripReport(String program, List<CompiledStage> outputs, List<String> errors) { boolean ok() }
    public static String unify(String glsl)
    public static CompiledStage compile(StageSource source, Target target)
    public static List<CompiledStage> compile(ProgramSource program, Target target)
    public static List<String> validate(List<CompiledStage> program)
    public static RoundTripReport roundTrip(ProgramSource program)
    public static List<ProgramSource> parseVJavaShaders(String vjava)
    public static List<ProgramSource> engineCoreShaders()
    public static final class ExternalToolchain { static Optional<ExternalToolchain> detect(); String crossCompile(CompiledStage vulkan, int glVersion) }
}
public final class ShaderValidatorCli { public static void main(String[] args); public static int run(String[] args, PrintStream out, PrintStream err) }
```
Hinweise: Die Shader-Konstanten von `RenderPipeline2D` (`QUAD_*`, `POSTFX_VERTEX_SHADER`, `GAUSSIAN_BLUR_*`,
`BLOOM_*`, `BLIT_*`) und `TransitionManager` (`COMPOSITE_*`) sind dafür paketsichtbar. `FrameGraph2D`,
`Deferred2DRenderer`, `RadianceCascadesGI` und `MultiDrawIndirectBatcher` sind headless CPU-Referenzen bzw. Planer;
die echten GL-Pfade (`Deferred2DGlRenderer`, `RadianceCascadesGlPass`, `GlSpriteIndirectBackend`,
`MsdfTextGlRenderer`; GL 4.1 statt Compute/`glBufferStorage`/MDI) sind per `gpuTest` geprüft, aber noch
nicht in `RenderPipeline2D` verdrahtet.

### P0-Welle 17: 3D-Render-Graph, Forward+, Reversed-Z, CSM, Kamera-Brain (#1622, #1624–#1627)
```java
public enum GpuTextureFormat { …, DEPTH32F, DEPTH24_STENCIL8; boolean isDepth() }

public final class FrameGraph3D {
    public enum PassKind { DEPTH_PREPASS, SHADOW, LIGHT_CULLING, FORWARD_PLUS, GBUFFER, LIGHTING, VOLUMETRIC, POST_FX, PRESENT }
    public final class Pass { String name(); PassKind kind(); Pass reads(ResourceHandle h, GpuTextureFormat... accepted); Pass writes(ResourceHandle h); Pass sideEffect() }
    public FrameGraph2D.ResourceHandle createColorTarget(String name, int w, int h, GpuTextureFormat... preferred)
    public FrameGraph2D.ResourceHandle createDepthTarget(String name, int w, int h, GpuTextureFormat... preferred)
    public FrameGraph2D.ResourceHandle importTarget(String name, int w, int h, GpuTextureFormat format)
    public Pass addPass(String name, PassKind kind, FrameGraph2D.PassExecutor executor)
    public Compiled compile(Set<GpuTextureFormat> supportedFormats)
    public final class Compiled {
        FrameGraph2D.Compiled plan(); List<String> passOrder(); PassKind passKind(String pass)
        List<ResourceHandle> colorAttachments(String pass); ResourceHandle depthAttachment(String pass)
        int physicalHandle(ResourceHandle h); long vramBytesWithoutAliasing(); long vramBytesWithAliasing(); double vramSavings(); void execute()
    }
}

public final class ClusteredForwardPlus {
    public static final int CLUSTERS_X = 16, CLUSTERS_Y = 9, CLUSTERS_Z = 24, CLUSTER_COUNT, MAX_LIGHTS = 1024;
    public static final String FRAGMENT_SHADER_GLSL;                    // GLSL 430, SSBOs Lights/ClusterGrid/LightIndices
    public ClusteredForwardPlus(double fovYDegrees, double aspect, double near, double far)
    public double sliceDepth(int k); public static int clusterIndex(int x, int y, int z); public int clusterOf(double vx, double vy, double vz)
    public double[] clusterAabb(int cluster, double[] out); public void clearLights(); public int lightCount()
    public int addPointLight(x, y, z, range, r, g, b); public int addSpotLight(x, y, z, dx, dy, dz, range, innerCos, outerCos, r, g, b)
    public void build(); public int lightOffset(int c); public int lightCount(int c); public int indexListSize(); public int lightIndex(int i); public long lastAabbTests()
    public double[] shadeClustered(x, y, z, nx, ny, nz, double[] out); public double[] shadeReference(x, y, z, nx, ny, nz, double[] out)
    public double near(); public double far()
    public void packLights(float[] out); public void packClusterGrid(int[] out); public void packLightIndices(int[] out)  // GPU-Layout
}

public final class ClusteredForwardPlusRenderer {                   // aktueller GL-Kontext erforderlich
    public static final String VERTEX_SHADER_GLSL_410, FRAGMENT_SHADER_GLSL_410, REFERENCE_FRAGMENT_SHADER_GLSL_410;
    public ClusteredForwardPlusRenderer()
    public void uploadMesh(float[] positionsNormals, int[] triangleIndices); public void uploadLights(ClusteredForwardPlus grid)
    public void draw(float[] projection, int viewportWidth, int viewportHeight, float[] albedo, boolean bruteForce); public void dispose()
}

public final class ReversedZDepth {
    public static final int GL_LOWER_LEFT, GL_ZERO_TO_ONE, GL_NEGATIVE_ONE_TO_ONE, GL_GREATER, GL_LESS; public static final float CLEAR_DEPTH = 0f;
    public interface DepthStateBackend { void clipControl(int origin, int depthMode); void depthFunc(int func); void clearDepth(double depth) }
    public static final class RecordingBackend implements DepthStateBackend { List<String> calls() }
    public static final class LwjglBackend implements DepthStateBackend { static boolean isSupported() }   // GL 4.5 / ARB_clip_control
    public static void apply(DepthStateBackend backend); public static GpuTextureFormat depthFormat()
    public static float[] infiniteProjection(double fovY, double aspect, double near)
    public static float[] finiteProjection(double fovY, double aspect, double near, double far)
    public static float[] conventionalProjection(double fovY, double aspect, double near, double far)
    public static float[] multiply(float[] a, float[] b)
    public enum DepthMode { REVERSED_FLOAT32, CONVENTIONAL_FLOAT32, CONVENTIONAL_UNORM24 }
    public static final class DepthBuffer { DepthBuffer(int w, int h, DepthMode m); void clear(); void drawTriangle(float[] viewProj, float[] a, float[] b, float[] c, int id); int id(x, y); float depth(x, y); int width(); int height() }
}

public final class CascadedShadowMaps {
    public static final int CASCADE_COUNT = 4; public static final double RADIUS_QUANTUM = 1.0 / 16.0; public static final String FRAGMENT_SHADER_GLSL;
    public interface CasterScene { double firstHit(Vec3 origin, Vec3 direction, double maxT) }
    public record Cascade(double splitNear, double splitFar, double radius, double texelSize, double originU, double originV, double depthNear, double depthRange)
    public CascadedShadowMaps(int resolution, double lambda, double casterMargin)
    public CascadedShadowMaps texelSnapping(boolean enabled)
    public static double[] computeSplits(double near, double far, int count, double lambda)
    public void update(Vec3 cameraPos, Vec3 forward, double fovY, double aspect, double near, double far, Vec3 lightDirection, CasterScene scene)
    public int selectCascade(double viewDepth); public Cascade cascade(int i); public int resolution()
    public int texelOf(int cascade, Vec3 worldPos); public int shadowed(Vec3 worldPos, double viewDepth, double bias)   // 1/0/-1
}

public final class VirtualCamera {
    public record State(Vec3 position, Quat rotation, double fovDegrees, double focusDistance, double aperture) { State blend(State target, double t) }
    public VirtualCamera(String name, int priority, State state)
    public String name(); public int priority(); public void setPriority(int p); public boolean isEnabled(); public void setEnabled(boolean v)
    public State state(); public void setState(State s)
}

public final class CameraBrain {
    public enum BlendCurve { CUT, LINEAR, EASE_IN_OUT, EASE_IN, EASE_OUT; double apply(double t) }
    public CameraBrain(BlendCurve curve, double blendSeconds)
    public void register(VirtualCamera c); public boolean unregister(VirtualCamera c); public void update(double dt)
    public VirtualCamera liveCamera(); public VirtualCamera.State output(); public boolean isBlending(); public double blendProgress()
    public float[] viewMatrix(float[] out); public float[] projectionMatrix(double aspect, double near, double far, float[] out)
    public void applyTo(Camera3D camera)
}
```
Hinweise: Alle Welle-17-Typen sind headless CPU-Referenzen bzw. Planer. Weder `FrameGraph3D` noch Forward+, Reversed-Z
oder CSM sind bisher in `RenderPipeline3D` verdrahtet (keine FBO-/SSBO-Erzeugung, kein `glClipControl`-Aufruf im
Laufzeitpfad); `ReversedZDepth.LwjglBackend` braucht einen GL-4.5-Kontext oder `ARB_clip_control`.

### P0-Welle 18: Vulkan-Backend-SPI, Bindless, Timeline, TLSF, Dynamic Rendering (#4622–#4625, #4627)
```java
public interface VulkanDriver {
    record QueueRequest(int familyIndex, int queueCount); record FeatureStruct(String structure, Set<VulkanFeature> enabled)
    final class VulkanException extends RuntimeException
    String loaderName(); boolean loaderAvailable(); long createInstance(String app, int apiVersion, boolean validation)
    List<VulkanPhysicalDeviceInfo> enumeratePhysicalDevices(long instance)
    long createDevice(long instance, VulkanPhysicalDeviceInfo physical, List<QueueRequest> queues, List<FeatureStruct> chain, List<String> extensions)
    long createObject(long device, VulkanObjectType type); void destroyObject(long device, long handle)
    void destroyDevice(long device); void destroyInstance(long instance); List<String> validationMessages()
}
public final class HeadlessVulkanDriver implements VulkanDriver {
    public HeadlessVulkanDriver(String loaderName, boolean loaderAvailable, List<VulkanPhysicalDeviceInfo> devices)
    public static HeadlessVulkanDriver lavapipe(); public static VulkanPhysicalDeviceInfo lavapipeDevice(); public static HeadlessVulkanDriver missingLoader()
    public int createdCount(VulkanObjectType t); public int liveCount(VulkanObjectType t); public int liveDeviceCount(); public int liveInstanceCount()
}
public record VulkanPhysicalDeviceInfo(String name, DeviceType type, int apiVersion, List<QueueFamily> queueFamilies, Set<VulkanFeature> features, int maxImageDimension2D) {
    enum DeviceType { DISCRETE_GPU, INTEGRATED_GPU, VIRTUAL_GPU, CPU, OTHER }
    record QueueFamily(int index, int queueCount, boolean graphics, boolean compute, boolean transfer)
    static int apiVersion(int major, int minor, int patch); static int major(int v); static int minor(int v); boolean supportsVulkan13()
}
public final class VulkanDevice implements AutoCloseable {
    public static final int API_VERSION_1_3; public static final Set<VulkanFeature> DEFAULT_FEATURES
    public record QueueFamilies(int graphics, int compute, int transfer) { boolean asyncCompute(); boolean dedicatedTransfer(); List<Integer> distinct() }
    public static VulkanDevice create(VulkanDriver driver, String app, Set<VulkanFeature> required, boolean validation)   // VulkanUnavailableException
    public static VulkanPhysicalDeviceInfo selectPhysicalDevice(List<VulkanPhysicalDeviceInfo> c, Set<VulkanFeature> required)
    public static QueueFamilies selectQueueFamilies(VulkanPhysicalDeviceInfo d); public static List<VulkanDriver.FeatureStruct> buildFeatureChain(Set<VulkanFeature> f)
    public long createObject(VulkanObjectType t); public void destroyObject(long h); public VulkanDriver driver(); public VulkanPhysicalDeviceInfo physicalDevice()
    public QueueFamilies queueFamilies(); public Set<VulkanFeature> enabledFeatures(); public boolean isEnabled(VulkanFeature f)
    public List<VulkanDriver.FeatureStruct> featureChain(); public List<String> extensions(); public long handle(); public boolean isClosed(); public void close()
}
public final class BindlessDescriptorHeap {
    public static final int MAX_DESCRIPTORS = 500_000; public static final int INVALID_HANDLE = -1
    public enum DescriptorType { SAMPLED_IMAGE, STORAGE_BUFFER, SAMPLER }; public record Binding(int binding, DescriptorType type, int count, Set<String> flags)
    public BindlessDescriptorHeap(int capacityPerType); public List<Binding> layout(); public void recordSetBind(); public int setBindCount()
    public int allocate(DescriptorType t, Object resource); public void update(int handle, Object resource); public Object resolve(int handle); public boolean isValid(int handle)
    public void release(int handle, long lastUsedInFrame); public int retireFrames(long completedFrame)
    public int liveCount(DescriptorType t); public int highWaterMark(DescriptorType t); public int pendingReleaseCount(); public long descriptorWrites(); public int capacity()
    public static DescriptorType typeOf(int h); public static int indexOf(int h); public static int generationOf(int h)
}
public final class TimelineSemaphore { public TimelineSemaphore(String name, long initial); String name(); long value(); void signal(long v); boolean await(long target) }
public final class SynchronizationValidator {
    public enum HazardType { READ_AFTER_WRITE, WRITE_AFTER_READ }; public record Hazard(HazardType type, String resource, String detail)
    public void hostWrite(String r, long version); public void deviceWrite(String r, long version)
    public void deviceReadBegin(String r, long expected); public void deviceReadEnd(String r, long expected); public void forget(String r)
    public List<Hazard> hazards(); public long checks()
}
public final class TimelineFrameScheduler implements AutoCloseable {
    public enum PipelineStage { TOP_OF_PIPE, DRAW_INDIRECT, VERTEX_INPUT, VERTEX_SHADER, FRAGMENT_SHADER, COLOR_ATTACHMENT_OUTPUT, COMPUTE_SHADER, ALL_COMMANDS, COPY; long mask() }
    public record SemaphoreSubmitInfo(TimelineSemaphore semaphore, long value, long stageMask)
    public record SubmitInfo2(List<SemaphoreSubmitInfo> waits, Runnable commands, List<SemaphoreSubmitInfo> signals)
    public interface GpuQueue extends AutoCloseable { String name(); void submit2(SubmitInfo2 s); void close() }
    public static final class SimulatedQueue implements GpuQueue { SimulatedQueue(String name); Throwable failure() }
    public record Frame(long number, int slot, String slotResource)
    public TimelineFrameScheduler(int framesInFlight, GpuQueue graphics, GpuQueue transfer, SynchronizationValidator validator)
    public Frame beginFrame(); public long uploadAsync(Runnable copy); public void submitFrame(Frame f, Runnable commands); public void waitIdle()
    public TimelineSemaphore graphicsTimeline(); public TimelineSemaphore transferTimeline(); public int framesInFlight(); public long cpuWaits(); public long maxFramesInFlight()
}
public final class TlsfAllocator {
    public TlsfAllocator(long capacity, long granularity); public int allocate(long size, long alignment) /* -1 = kein Platz */; public void free(int block)
    public long offset(int b); public long size(int b); public long capacity(); public long freeBytes(); public long usedBytes(); public long requestedBytes()
    public int liveAllocations(); public long largestFreeBlock(); public long spanBytes(); public double spanWaste(); public double fragmentation()
}
public final class VkMemoryAllocator {
    public static final long DEFAULT_PAGE_SIZE = 256 MiB; public static final long DEFAULT_GRANULARITY = 256
    public record MemoryBudget(long budget, long usage) { long available() }
    public interface DeviceMemory { int memoryTypeCount(); int heapIndex(int type); long allocate(int type, long size); void free(long memory); MemoryBudget budget(int heap) }
    public static final class SimulatedDeviceMemory implements DeviceMemory { SimulatedDeviceMemory(long[] heapSizes, int[] typeToHeap); void setExternalUsage(int heap, long bytes); int allocateCalls(); int liveAllocations() }
    public record Allocation(long handle, int memoryType, long deviceMemory, long offset, long size, boolean dedicated)
    public VkMemoryAllocator(DeviceMemory m); public VkMemoryAllocator(DeviceMemory m, long pageSize, long granularity, long dedicatedThreshold)
    public boolean shouldUseDedicated(long size, boolean prefersDedicated); public Allocation allocate(int type, long size, long alignment, boolean prefersDedicated)
    public long allocateHandle(int type, long size, long alignment); public long offsetOf(long handle); public void free(long handle); public void free(Allocation a); public int trim()
    public MemoryBudget budget(int type); public int pageCount(int type); public int dedicatedCount(); public long usedBytes(int type)
    public double fragmentation(int type); public double spanWaste(int type); public double totalWaste(int type); public long pageSize()
}
public final class DynamicRenderingEncoder {
    public enum LoadOp { LOAD, CLEAR, DONT_CARE }; public enum StoreOp { STORE, DONT_CARE }
    public enum ImageLayout { UNDEFINED, COLOR_ATTACHMENT_OPTIMAL, DEPTH_ATTACHMENT_OPTIMAL, SHADER_READ_ONLY_OPTIMAL }
    public record ClearValue(float r, float g, float b, float a)
    public record AttachmentInfo(String resource, int physicalImage, GpuTextureFormat format, ImageLayout layout, LoadOp loadOp, StoreOp storeOp, ClearValue clearValue)
    public record RenderingInfo(String pass, int width, int height, List<AttachmentInfo> colorAttachments, AttachmentInfo depthAttachment)
    public sealed interface Command permits ImageBarrier, BeginRendering, BindPipeline, BindDescriptorSet, PushConstants, SetViewport, SetScissor, ClearAttachment, Draw, EndRendering
    public DynamicRenderingEncoder(FrameGraph3D.Compiled plan)
    public RenderingInfo describe(String pass, int w, int h, Map<FrameGraph2D.ResourceHandle, ClearValue> clears)
    public DynamicRenderingEncoder beginRendering(String pass, int w, int h, Map<FrameGraph2D.ResourceHandle, ClearValue> clears)
    public DynamicRenderingEncoder bindPipeline(long pipeline, RenderBlendMode blend); public DynamicRenderingEncoder bindDescriptorHeap(BindlessDescriptorHeap heap, long set)
    public DynamicRenderingEncoder pushConstants(int... values); public DynamicRenderingEncoder setViewport(float x, float y, float w, float h)
    public DynamicRenderingEncoder setScissor(int x, int y, int w, int h); public DynamicRenderingEncoder clearAttachment(int attachment, ClearValue v)
    public DynamicRenderingEncoder draw(float[] vertices); public DynamicRenderingEncoder endRendering(); public List<Command> commands(); public int descriptorSetBinds()
    public static int replay(List<Command> commands, Function<String, RenderTarget> images, SoftwareRasterizer rasterizer, BindlessDescriptorHeap heap)
}
public final class VulkanRenderDevice implements RenderDevice {   // backendName "VK13", ShaderDialect.GLSL_450_VULKAN
    public VulkanRenderDevice(VulkanDevice device); public List<DynamicRenderingEncoder.Command> lastCommands(); public int pipelineCount(); public VulkanDevice device()
}
```
Hinweise: Kein echtes Vulkan im Build (keine `lwjgl-vulkan`-Abhängigkeit) — alle Welle-18-Typen arbeiten gegen SPIs
(`VulkanDriver`, `GpuQueue`, `VkMemoryAllocator.DeviceMemory`) mit headless Referenzen; „Lavapipe“ und
Synchronization-Validation sind nachgebildet, nicht ausgeführt. `VulkanRenderDevice` rastert über denselben
`SoftwareRasterizer` wie `Gl33RenderDevice`.

### P0-Welle 19: Pose-Buffer, Anim-Graph, Clip-Codec (#4822–#4824)
```java
public final class SkeletonAsset {
    public SkeletonAsset(String name, String[] boneNames, int[] parents, float[] bindLocal, float[] inverseBind /* null = aus Bind-Pose */)
    public String name(); public int boneCount(); public String boneName(int b); public int parent(int b); public int indexOf(String name)
    public boolean isLeaf(int b); public float bindValue(int b, int channel); public float[] bindLocalPose(); public float[] inverseBindMatrices()
    public void computeModelMatrices(float[] local, int offset, float[] out); public void computeModelMatrices(PoseBuffer pose, int p, float[] out)
    public void computeSkinningMatrices(PoseBuffer pose, int p, float[] out); public byte[] toBytes(); public static SkeletonAsset fromBytes(byte[] d)
}
public final class PoseBuffer {
    public static final int ALIGNMENT = 16, FLOATS_PER_BONE = 10, TX, TY, TZ, QX, QY, QZ, QW, SX, SY, SZ
    public PoseBuffer(SkeletonAsset skeleton, int poseCount); public SkeletonAsset skeleton(); public int boneCount(); public int poseCount()
    public int boneStride(); public int poseStride(); public long rowByteOffset(int channel, int pose); public int alignmentOffset(long byteOffset)
    public boolean isOffHeap(); public int byteSize(); public float get(int ch, int pose, int bone); public void set(int ch, int pose, int bone, float v)
    public void setBone(int pose, int bone, float tx, float ty, float tz, float qx, float qy, float qz, float qw, float sx, float sy, float sz)
    public void setBindPose(int pose); public void readPose(int pose, float[] out, int off); public void writePose(int pose, float[] in, int off)
    public void readBlock(int pose, float[] dst, int off); public void writeBlock(int pose, float[] src, int off); public void copyPose(PoseBuffer src, int sp, int dp)
    public void blend(PoseBuffer a, int pa, PoseBuffer b, int pb, float weight, int dstPose)
    public static void blendAll(PoseBuffer a, PoseBuffer b, float w, PoseBuffer dst); public static void blendAll(PoseBuffer a, PoseBuffer b, float w, PoseBuffer dst, JobSystem jobs)
}
public interface PoseSource { float duration(); int boneCount(); void sample(float time, PoseBuffer out, int pose) }
public final class ClipAsset implements PoseSource {
    public ClipAsset(String name, int boneCount, int frameCount, float frameRate, float[] samples /* [frame][bone][10] */)
    public String name(); public int frameCount(); public float frameRate(); public float value(int frame, int bone, int ch); public long rawByteSize()
    public void readFrame(int frame, float[] out, int off); public byte[] toBytes(); public static ClipAsset fromBytes(byte[] d)
}
public final class CompressedClip implements PoseSource {
    public int frameCount(); public float frameRate(); public int segmentFrames(); public int segmentCount(); public int constantTrackCount()
    public int animatedTrackCount(); public double averageBitsPerValue(); public int byteSize(); public float value(int frame, int bone, int ch)
    public byte[] toBytes(); public static CompressedClip fromBytes(byte[] d)
}
public final class CompressedClipCodec {
    public record Settings(float maxEndEffectorError, int segmentFrames, float minLeverArm) { static Settings defaults() /* 0,45 mm, 32, 0,1 m */ }
    public static CompressedClip compress(ClipAsset clip, SkeletonAsset skeleton, Settings s)
    public static double maxEndEffectorError(SkeletonAsset s, ClipAsset reference, PoseSource candidate)
    public static double maxPositionError(SkeletonAsset s, ClipAsset reference, PoseSource candidate, boolean leavesOnly)
}
public final class AnimGraph {
    public enum NodeType { CLIP, BLEND, TWO_BONE_IK, STATE }
    public static Builder builder(SkeletonAsset s); public SkeletonAsset skeleton(); public int nodeCount(); public NodeType nodeType(int n); public int outputNode()
    public boolean isReachable(int n); public int parameterCount(); public int parameterIndex(String name); public int sharedNodeCount(); public int scratchPoses()
    public static final class Builder {
        public int parameter(String name, float def); public int clip(PoseSource src, float speed, boolean loop); public int blend(int a, int b, int weightParam)
        public int twoBoneIk(int input, int root, int mid, int end, int targetParam /* x,y,z */, int weightParam)
        public int state(int stateParam, float crossfadeSeconds, int... states); public AnimGraph build(int outputNode)
    }
}
public final class AnimGraphRuntime {
    public AnimGraphRuntime(AnimGraph graph, int capacity, JobSystem jobs /* null = single-threaded */)
    public int addCharacter(); public int characterCount(); public void setParameter(int c, int p, float v); public float parameter(int c, int p)
    public float nodeTime(int c, int node); public int activeState(int c, int node); public PoseBuffer output(); public int poolEntriesCreated()
    public long lastEvaluatedNodes(); public long lastCacheHits(); public void update(float dt)
}
public final class CubeLut3DPass {
    public static Lut parse(String cubeText); public static Lut identity(int size); public static String toCube(Lut lut)
    public static float[] applyHdr(Lut lut, float[] rgba); public static byte[] applyRgb8(Lut lut, byte[] rgba)
    public static final class Lut { public int size(); public float[] apply(float r, float g, float b, float[] out); public float[] residual() }
    public static final class GlPass implements AutoCloseable { public GlPass(Lut lut); public void render(int srcTex, int w, int h, int targetFbo) }
}
public final class WboitPass {
    public enum Precision { FLOAT32, FLOAT16 }
    public static float weight(float viewDepth, float alpha)
    public static final class Accumulator { public Accumulator(int w, int h); public void add(int x, int y, float r, float g, float b, float a, float viewDepth); public float[] resolve(float[] bgRgba) }
    public static final class GlPass implements AutoCloseable { public GlPass(int w, int h, Precision p); public void begin(int opaqueDepthTex); public void end(); public void composite(int bgTex, int targetFbo) }
}
public final class HiZPyramid {
    public enum Convention { STANDARD, REVERSED_Z }
    public static HiZPyramid build(float[] depth, int w, int h, Convention c); public int levels(); public int width(int level); public int height(int level); public float get(int level, int x, int y)
    public static final class GlBuilder implements AutoCloseable { public GlBuilder(int w, int h, Convention c); public void build(int depthTex); public int texture(); public int levels() }
}
public final class HiZOcclusionCuller {
    public record Occludee(int id, float[] min, float[] max)
    public interface Renderer { void beginFrame(); void draw(int[] ids); float[] readDepth(); }
    public record FrameStats(int total, int phase1Drawn, int phase2Drawn, int culled, int[] drawnIds, boolean hadHistory)
    public HiZOcclusionCuller(int w, int h, Convention c); public FrameStats frame(List<Occludee> objects, float[] viewProj, Renderer renderer); public boolean isOccluded(HiZPyramid p, float[] viewProj, Occludee o)
}
public final class PcssShadow {
    public record Settings(float lightSizeUv, float searchRadiusUv, int blockerSamples, int filterSamples, float bias, boolean perspective)
    public record ShadowMap(int size, float[] depth)
    public static float shadow(ShadowMap map, Settings s, float u, float v, float receiverDepth); public static float penumbraRadius(Settings s, float receiver, float avgBlocker); public static String glsl(Settings s)
}
public final class PbrLighting {
    public record Surface(float[] albedo, float[] normal, float roughness, float metallic, float ao, float[] emissive)
    public record Light(float x, float y, float z, float radius, float r, float g, float b)
    public static float[] shade(Surface s, float[] viewPos, List<Light> lights)
}
public final class GBufferPacking {
    public static float[] encodeOctahedral(float[] n); public static float[] decodeOctahedral(float[] e); public static float[] pack(Surface s); public static Surface unpack(float[] packed)
}
public final class DeferredHybridPath {
    public enum RenderPath { FORWARD_PLUS, DEFERRED_HYBRID }
    public static FrameGraph3D.Compiled plan(RenderPath path, int w, int h, Function<String, FrameGraph2D.PassExecutor> executors, Set<GpuTextureFormat> device)
}
public final class DeferredHybridRenderer implements AutoCloseable {
    public DeferredHybridRenderer(int w, int h); public void setOpaqueMesh(float[] v, int[] idx); public void setTransparentMesh(float[] v, int[] idx, float alpha); public void setLights(ClusteredForwardPlus l)
    public Function<String, FrameGraph2D.PassExecutor> executors(float[] projection, int targetFbo); public int hdrTexture(); public int[] gbufferTextures(); public int depthTexture()
}
public final class SpritePixelDepthOffset {
    public static double windowDepth(double viewZ, double near, double far); public static double viewZ(double depth, double near, double far)
    public static double fragmentDepth(double spriteViewZ, double offset, double maxOffset, double near, double far); public static boolean visible(double spriteDepth, double maskDepth)
    public static final class GlPass implements AutoCloseable { public void draw(int colorTex, int offsetTex, float[] viewProj, float[] center, float[] halfRight, float[] halfUp, float maxOffset, float near, float far, float alphaCutoff) }
}
public final class BillboardShadowProxy implements CascadedShadowMaps.CasterScene {
    public record AlphaMask(int width, int height, boolean[] opaque) { public static AlphaMask fromAlpha(int w, int h, float[] alpha, float cutoff); public boolean opaqueAt(double u, double v) }
    public record Sprite(Vec3 feet, double width, double height, Vec3 cameraRight, AlphaMask mask)
    public record Proxy(Sprite sprite, Vec3 normal, Vec3 right)
    public BillboardShadowProxy(CascadedShadowMaps.CasterScene staticScene); public BillboardShadowProxy add(Sprite s); public void orient(Vec3 lightDir); public List<Proxy> proxies()
    public static Proxy orientProxy(Sprite s, Vec3 lightDir); public static double hitProxy(Proxy p, Vec3 origin, Vec3 dir, double maxT); public double firstHit(Vec3 origin, Vec3 dir, double maxT)
    public static boolean overlapsCascade(Proxy p, CascadedShadowMaps.Cascade c, Vec3 lightRight, Vec3 lightUp)
    public static final class GlPass implements AutoCloseable { public void draw(Proxy proxy, int colorTex, float[] lightViewProj, float alphaCutoff) }
}
public final class FroxelVolumetricFog {
    public static final int GRID_X = 160, GRID_Y = 90, GRID_Z = 64
    public record Camera(Vec3 position, Vec3 forward, Vec3 right, Vec3 up, double tanHalfX, double tanHalfY, double near, double far) { public static Camera lookAt(Vec3 eye, Vec3 target, double fovYDeg, double aspect, double near, double far) }
    public record Medium(double sigmaT, double albedo, double g); public record Lights(DirectionalLight directional, List<PointLight> points, List<SpotLight> spots)
    public static double henyeyGreenstein(double cosTheta, double g); public static double[] inscatter(Medium m, Lights l, Vec3 p, Vec3 view); public static float[] inject(Camera c, Medium m, Lights l, double[] jitter)
    public static float[] temporal(float[] current, float[] history, Camera cam, Camera prev, double alpha); public static float[] integrate(float[] injected, Camera cam); public static double[] referenceRay(Camera c, Medium m, Lights l, double ndcX, double ndcY, double depth, int steps)
    public static final class GlPass implements AutoCloseable { public void inject(Camera c, Medium m, Lights l, double[] jitter, boolean noise, double alpha); public void integrate(Camera c); public void composite(Camera c, int targetFbo, int w, int h, double sceneDepth, float[] sceneColor, double dither) }
}
public final class BoxProjectedProbes {
    public record Probe(Vec3 position, Vec3 boxMin, Vec3 boxMax, double blendDistance); public interface Tracer { double[] trace(Vec3 origin, Vec3 dir); }
    public record Capture(int size, float[][] color, float[][] distance) { public double[] sample(Vec3 d); public double sampleDistance(Vec3 d) }
    public static Capture capture(Probe p, Tracer t, int size); public static Vec3 parallaxCorrect(Vec3 worldPos, Vec3 reflect, Probe p); public static double weight(Vec3 worldPos, Probe p)
    public static double[] weights(List<Probe> probes, Vec3 worldPos); public static double[] reflection(List<Probe> probes, List<Capture> caps, Capture fallback, Vec3 worldPos, Vec3 reflect)
}
public final class SplitSumIbl {
    public interface EnvSampler { double[] radiance(double x, double y, double z); } public record PrefilteredCube(int baseSize, int mipCount, float[][][] data) { public double[] sample(double x, double y, double z, int mip) }
    public static PrefilteredCube prefilter(EnvSampler env, int baseSize, int mipCount, int samples); public static float[] buildDfgLut(int size, int samples); public static double[] integrateBrdf(double nDotV, double roughness, int samples)
    public static double[] lookup(float[] lut, int size, double nDotV, double roughness); public static double specular(double a, double b, double f0, boolean multiScatter); public static short[] toHalfFloat(float[] lut)
    public static double[] cubeDirection(int face, double sc, double tc); public static int[] cubeTexel(double x, double y, double z, int size)
    public static final class GlUpload { public static int uploadDfgLut(float[] lut, int size); public static int uploadCube(PrefilteredCube cube) }
}
public final class TemporalAntiAliasing {
    public record Params(double feedbackMin, double feedbackMax, double gamma, double velocityRange, boolean clipping) { public static Params defaults(); public Params withClipping(boolean e) }
    public static double halton(int index, int base); public static double[] jitter(int frame, int sampleCount); public static void applyJitter(float[] proj, double jx, double jy, int w, int h)
    public static float[] resolve(float[] current, float[] history, float[] velocity, int w, int h, Params p)
    public static final class GlPass implements AutoCloseable { public void render(int currentTex, int historyTex, int velocityTex, int w, int h, Params p, int targetFbo) }
}
public final class HdrAutoExposurePipeline {
    public static final int BINS = 64
    public HdrAutoExposurePipeline(double minEv, double maxEv, double adaptSpeed); public HdrAutoExposurePipeline(double minEv, double maxEv, double adaptSpeed, double compensationEv, ToneMappingPass toneMapper)
    public int binOf(double lum); public int[] buildHistogram(float[] rgb, int stride, int pixelCount); public double targetEvOf(int[] hist); public double update(int[] hist, double dt); public double adapt(float[] rgb, int stride, int pixelCount, double dt)
    public double[] toneMap(double r, double g, double b); public double currentEv(); public double targetEv(); public double exposureMultiplier()
}
public final class PortalSectorCuller {
    public record Aabb(double minX, double minY, double minZ, double maxX, double maxY, double maxZ); public record Result(int cameraSector, List<List<String>> visibleMeshes)
    public int addSector(String id, Aabb bounds); public void addMesh(int sector, String id, Aabb bounds); public int addPortal(int a, int b, double[][] corners); public void setPortalOpen(int portal, boolean open)
    public Result cull(Matrix4f viewProjection, double eyeX, double eyeY, double eyeZ)
}
public final class ContactShadowPass {
    public static final int STEPS = 8; public static final String FRAGMENT_GLSL
    public ContactShadowPass(double rayLength, double pixelsPerUnit, double bias, double thickness, double strength)
    public double visibility(float[] depth, int w, int h, int x, int y, double dirX, double dirY, double dirDepth); public float[] render(float[] depth, int w, int h, double dirX, double dirY, double dirDepth)
}
public final class UiDrawListCompiler {
    public enum Kind { QUAD, GLYPH, VECTOR }; public record Scissor(int x, int y, int w, int h); public record Item(Kind kind, int zLayer, Scissor scissor, int atlasId, float[] vertices, int[] indices) { public static Item rect(Kind kind, int zLayer, Scissor scissor, int atlasId, float x, float y, float w, float h, float... rgba) }
    public record Batch(int zFrom, int zTo, Scissor scissor, int atlasId, int firstCommand, int commandCount); public record DrawList(float[] vertices, int[] indices, int[] commands, List<Batch> batches) { public int drawCalls() }
    public DrawList compile(List<Item> items); public void submit(DrawList list, DrawBackend backend)
}
public final class RoundedScissorStack {
    public record Clip(int x, int y, int w, int h, float radius) { public boolean contains(double px, double py) }; public static final String FRAGMENT_GLSL
    public void push(Clip clip); public Clip pop(); public int depth(); public int[] scissor(); public boolean containsPixel(int x, int y); public List<Clip> shaderClips(); public float[] shaderData()
}
public final class ScreenSpaceReflections {
    public static final int DEFAULT_MAX_STEPS = 192; public static final double DEFAULT_THICKNESS = 0.3; public static final String TRACE_GLSL, FRAGMENT_SHADER_GLSL
    public record Camera(int width, int height, double tanHalfY, double near) { public double tanHalfX(); public double[] project(Vec3 v); public Vec3 unproject(double x, double y, double depth) }
    public record Ray(double x0, double y0, double k0, double x1, double y1, double k1); public record Hit(boolean hit, double x, double y, double depth, double s, int steps)
    public static Ray setup(Camera cam, Vec3 origin, Vec3 direction, double maxDistance); public static Hit trace(HiZPyramid nearest, Ray ray, double thickness, int maxSteps)
    public static double confidence(Camera cam, Hit hit); public static double[] blend(double[] ssr, double confidence, double[] probe); public static double[] sampleBilinear(float[] rgb, int w, int h, double x, double y)
    public static float[] temporal(float[] current, float[] history, float[] velocity, int w, int h)
    public static final class GlPass implements AutoCloseable { public void render(int hizTexture, int levels, Camera cam, float[] normal, float thickness, int maxSteps, float maxDist, float far) }
}
public final class FramingTransposer {
    public record Settings(double deadHalfWidth, double deadHalfHeight, double softHalfWidth, double softHalfHeight, double dampingX, double dampingY, double aspect, double lookAheadTime, double lookAheadSmoothing, double maxLookAhead)
    public FramingTransposer(Settings settings, VirtualCamera.State initial); public VirtualCamera.State state(); public double[] screenPosition(Vec3 point); public VirtualCamera.State update(Vec3 target, double dt)
}
public final class TargetGroupFraming {
    public enum Mode { DOLLY, FOV }; public record Member(Vec3 position, double weight, double radius); public record Sphere(Vec3 center, double radius)
    public record Settings(Mode mode, Quat rotation, double aspect, double safeFrame, double minDistance, double maxDistance, double baseFov, double minFov, double maxFov, double shrinkDamping)
    public TargetGroupFraming(Settings settings, double aperture); public static Sphere boundingSphere(List<Member> members); public VirtualCamera.State update(List<Member> members, double dt)
    public double distance(); public double fovDegrees(); public boolean saturated()
}
public final class DitheredLodCrossfade {
    public static final String FRAGMENT_GLSL; public record Selection(int lodA, int lodB, double t) { public boolean blending() }
    public static double threshold(int x, int y); public static boolean keepNear(int x, int y, double t); public static boolean keepFar(int x, int y, double t); public static Selection select(double distance, double[] boundaries, double bandHalfFraction)
}
public final class PointLightShadowAtlas {
    public static final int ATLAS_SIZE = 4096, MIN_TILE = 128, GRID = 32, FACES = 6; public record Light(int id, Vec3 position); public record Settings(double nearDistance, double midDistance)
    public record Tile(int x, int y, int size) { public double[] uvRect() }; public record Entry(int lightId, int tileSize, List<Tile> faces); public record Result(List<Entry> entries, List<Integer> unshadowed, long usedPixels)
    public static Result allocate(List<Light> lights, Vec3 camera, Settings settings); public static double[] atlasTexel(Entry entry, double dx, double dy, double dz)
}
public final class SpriteNormalRimLighting {
    public static final int MAX_LIGHTS = 4; public static final String FRAGMENT_SHADER_GLSL; public record Params(double ambient, double rimPower, double rimIntensity, double rimDepthRange, int rimReach) { public static Params defaults(); public Params withRimIntensity(double i) }
    public record Light(Vec3 position, float r, float g, float b, double radius); public record Sprite(int width, int height, float[] albedo, float[] normal, float[] emissive, double pixelsPerUnit, double depth)
    public static float[] render(Sprite sprite, List<Light> lights, float[] sceneDepth, Params params)
    public static final class GlPass implements AutoCloseable { public void render(int albedoTex, int normalTex, int emissiveTex, int depthTex, Sprite sprite, List<Light> lights, Params params) }
}
public final class FontFeatureSet {
    public static final FontFeatureSet EMPTY; public static FontFeatureSet parse(String spec); public static FontFeatureSet of(String... tags); public FontFeatureSet with(String tag, boolean enabled)
    public boolean isEnabled(String tag); public boolean isDisabled(String tag); public List<String> enabledTags(); public boolean isEmpty(); public String toSpec()
}
public final class VariationAxisSettings {
    public static final VariationAxisSettings EMPTY; public static VariationAxisSettings parse(String spec); public static VariationAxisSettings of(String tag, float value); public VariationAxisSettings with(String tag, float value)
    public float get(String tag, float fallback); public Map<String, Float> values(); public static VariationAxisSettings lerp(VariationAxisSettings from, VariationAxisSettings to, float t); public String toSpec()
}
public final class VariableFont {
    public record Axis(String tag, float min, float defaultValue, float max); public record GlyphInstance(OpenTypeFontFile.GlyphOutline outline, double advance)
    public static boolean isVariable(OpenTypeFontFile font); public static VariableFont of(OpenTypeFontFile font); public List<Axis> axes(); public float[] normalize(VariationAxisSettings settings)
    public GlyphInstance instance(int glyphId, VariationAxisSettings settings); public double advance(int glyphId, VariationAxisSettings settings)
}
public final class VariableGlyphCache {
    public VariableGlyphCache(VariableFont font, float quantum, int capacity); public VariationAxisSettings snap(VariationAxisSettings settings); public VariableFont.GlyphInstance get(int glyphId, VariationAxisSettings settings)
    public long hits(); public long misses(); public long evictions(); public int size()
}
public final class FontCascadeResolver {
    public enum Role { PRIMARY, CJK, ARABIC, EMOJI, LAST_RESORT }; public record FontSlot(Role role, String name, OpenTypeFontFile font, double weight, double sizeScale) { public static FontSlot of(Role role, String name, OpenTypeFontFile font) }
    public record Segment(int slotIndex, int start, int end); public record PositionedGlyph(int slotIndex, Role role, int glyphId, int cluster, float x, float y, float advance)
    public record Layout(List<PositionedGlyph> glyphs, List<Segment> segments, float width, float ascent, float descent) { public boolean hasMissingGlyphs() }
    public FontCascadeResolver(List<FontSlot> chain); public static int[] clusterStarts(String text); public int resolveCluster(int[] codepoints); public List<Segment> segment(String text); public Layout layout(String text, float pixelSize)
}
public final class GlyphAtlas implements AutoCloseable {
    public enum Format { R8, RGBA8 }; public interface PageStorage { int allocatePage(int size, Format format); void upload(int page, int x, int y, int width, int height, byte[] pixels); void freePage(int page) }
    public record GlyphRegion(int page, int x, int y, int width, int height); public record CompactionResult(int pagesBefore, int pagesAfter, int glyphsMoved, int glyphsLost, long bytesFreed)
    public GlyphAtlas(PageStorage storage, Format format, int pageSize, long budgetBytes); public GlyphRegion put(long key, int width, int height, byte[] pixels); public GlyphRegion get(long key); public boolean contains(long key)
    public byte[] readPixels(long key); public boolean remove(long key); public CompactionResult compact(); public void setEvictionListener(LongConsumer listener)
    public long allocatedBytes(); public long peakAllocatedBytes(); public long budgetBytes(); public int pageCount(); public int maxPages(); public int glyphCount(); public int pageSize(); public Format format()
    public long hits(); public long misses(); public long evictions(); public long compactions(); public int generation(); public double occupancy()
}
public final class GlyphAtlasGlStorage implements GlyphAtlas.PageStorage { public int livePages() }   // GL-Kontext erforderlich
public final class OutlineRasterizer { public static float[] coverage(OpenTypeFontFile.GlyphOutline outline, double scale, int width, int height, double tx, double ty) }
public final class ColorGlyphDecoder {
    public enum Kind { COLR_V0, COLR_V1, CBDT, SBIX }; public record ColorBitmap(int width, int height, byte[] rgba, float left, float top, float drawWidth, float drawHeight, Kind kind)
    public static ColorGlyphDecoder of(OpenTypeFontFile font); public Kind kind(int glyphId); public ColorBitmap render(int glyphId, float pixelSize); public int unsupportedPaintCount()
}
public final class ColorTextBatch implements AutoCloseable {       // GL-Kontext erforderlich
    public ColorTextBatch(GlyphAtlas atlas, int maxGlyphs); public void begin(); public void addMask(GlyphAtlas.GlyphRegion r, float x, float y, float w, float h, float[] rgba); public void addColor(GlyphAtlas.GlyphRegion r, float x, float y, float w, float h, float opacity)
    public void addLayout(FontCascadeResolver.Layout layout, FontCascadeResolver resolver, float originX, float baselineY, float pixelSize, float[] rgba); public int flush(int viewportW, int viewportH); public int pendingGlyphs(); public int lastDrawCalls(); public int bufferAllocations()
}
public final class DebugLineBuffer implements AutoCloseable {
    public enum BodyState { ACTIVE, SLEEPY, ASLEEP, STATIC }; public DebugLineBuffer(int maxLines); public void clear(); public int lineCount(); public int droppedLines(); public int capacity(); public ByteBuffer data()
    public void line(float x0, float y0, float x1, float y1, int rgba); public void circle(float cx, float cy, float r, float angle, int rgba, int segments); public void box(float cx, float cy, float hw, float hh, float angle, int rgba)
    public void polygon(float[] xy, int count, int rgba); public void aabb(float minX, float minY, float maxX, float maxY, int rgba); public void contact(float px, float py, float nx, float ny, float normalLen, int pointRgba, int normalRgba)
    public static int stateColor(BodyState state); public static int depthColor(int depth); public static int rgba(int r, int g, int b, int a)
}
public final class PhysicsDebugRenderer implements AutoCloseable {   // GL-Kontext erforderlich
    public PhysicsDebugRenderer(DebugLineBuffer lines); public int draw(float scaleX, float scaleY, float offX, float offY); public void upload(); public int drawUploaded(float scaleX, float scaleY, float offX, float offY)
    public int bufferAllocations(); public int bufferName(); public int bufferCapacityBytes()
}
```

### P1-Welle 29: MSDF-Font, UAX #14/#29/#50, Tategaki (#1847, #2629, #2630, #2632, #2633)

```java
public final class UnicodeLineBreaker {
    public enum BreakKind { PROHIBITED, ALLOWED, MANDATORY }
    public enum LineBreakClass { BK, CR, LF, CM, NL, WJ, ZW, GL, SP, ZWJ, B2, BA, BB, HY, CB, CL, CP, EX, IN, NS, OP, QU, IS, NU, PO, PR, SY, AL, EB, EM, H2, H3, HL, ID, JL, JV, JT, RI, AK, AP, AS, VF, VI }
    public static LineBreakClass lineBreakClassOf(int codePoint)
    public static BreakKind[] classify(int[] codePoints)            // Index i = Grenze vor codePoints[i]; [0] PROHIBITED, [n] MANDATORY
    public static List<Integer> breakOpportunities(String text)      // UTF-16-Offsets inkl. Textende
    public static List<String> segments(String text)
    public static List<String> wrap(String text, double maxWidth, ToDoubleFunction<String> measure)
}
public final class GraphemeClusterCursor {
    public record EditResult(String text, int caret)
    public GraphemeClusterCursor(String text); public static List<String> clusters(String text); public List<String> clusters(); public int clusterCount(); public int boundaryAt(int clusterIndex)
    public boolean isBoundary(int offset); public int snapDown(int offset); public int snapUp(int offset); public int next(int offset); public int previous(int offset)
    public String typewriterPrefix(int revealedClusters); public String typewriterPrefixForCodeUnits(int revealedCodeUnits); public int[] expandSelection(int start, int end)
    public EditResult deleteBackward(int caret); public EditResult deleteForward(int caret); public EditResult deleteSelection(int start, int end)
}
public enum VerticalOrientation { U, R, Tu, Tr; public static VerticalOrientation of(int codePoint) }
public final class VerticalTextLayout {
    public interface Metrics { double horizontalAdvance(int cp, boolean verticalForm); double verticalAdvance(int cp, boolean verticalForm); double verticalOriginY(int cp, boolean verticalForm); double[] ink(int cp, boolean verticalForm); boolean hasVerticalForm(int cp); double ascender(); double descender() }
    public record Options(boolean autoTwoDigitTatechuyoko) { public static final Options DEFAULT }
    public enum CellKind { UPRIGHT, ROTATED, VERTICAL_FORM, TATECHUYOKO }
    public record TcyGlyph(int codePoint, double originX, double scaleX)
    public record Cell(int start, int end, int codePoint, VerticalOrientation orientation, CellKind kind, double y, double advance, double originX, double originY, int rotationDegrees, double inkAlongTop, double inkAlongBottom, double inkCrossLeft, double inkCrossRight, double contentWidth, List<TcyGlyph> tcyGlyphs) { public Cell shifted(double dy) }
    public record Layout(String plainText, List<Cell> cells, double length)
    public record Column(List<Cell> cells, double length)
    public static Metrics fromFont(OpenTypeFontFile font)
    public static Layout layout(String markup, Metrics metrics, Options options)
    public static List<Column> layoutColumns(String markup, double maxLengthEm, Metrics metrics, Options options)
}
public final class MsdfFontAtlas {
    public record TextLayout(float[] instances, int count, float advancePx)
    public static MsdfFontAtlas build(OpenTypeFontFile font, int[] codePoints, int atlasEmPx, double pxRange)
    public MsdfGlyphGenerator.MsdfBitmap bitmap(); public int atlasEmPx(); public double pxRange(); public double maxEffectEm(); public boolean contains(int codePoint)
    public TextLayout layout(String text, float penX, float penY, float emPx)
}
public final class MsdfFontRenderer implements AutoCloseable {       // GL-Kontext erforderlich
    public static final String FRAGMENT_SHADER_GLSL
    public record Style(float[] fillColor, float[] outlineColor, float outlineWidthEm, float[] shadowColor, float shadowOffsetXEm, float shadowOffsetYEm, float shadowSoftnessEm, float[] glowColor, float glowWidthEm) { public static Style fill(float r, float g, float b, float a) }
    public MsdfFontRenderer(MsdfFontAtlas atlas, int maxGlyphs)
    public int draw(String text, float x, float y, float scale, Style style, int viewportW, int viewportH)
}
```

Ergänzungen (P1-Welle 29): `OpenTypeFontFile` liest `vhea`/`vmtx`/`VORG` (`hasVerticalMetrics`, `verticalAdvance`, `verticalOriginY`);
`OpenTypeFontBuilder` schreibt sie (`setVerticalMetrics`, `setVertOriginY`); `MsdfTextGlRenderer` hat einen Konstruktor mit eigenem
Fragment-Shader und `shader()`; `TypographyAndLayoutServices` schneidet Typewriter-Zeilen/-Rich-Text nur an Cluster-Grenzen und
bricht Zeichenfolgen ohne Leerzeichen per UAX #14 um.

### P1-Welle 30: Portal-Clipper, Light-Probe-Baker, Vulkan-Cache/Library/Debug/Swapchain (#3844, #3850, #4628, #4629, #4631, #4632)
```java
public final class PortalFrustumClipper {
    public record Pass(int sector, int viaPortal, int depth, int stencilRef, List<String> meshes)
    public record Plan(List<Pass> passes, Set<String> visible, Set<String> discarded) { int maxDepth() }
    public PortalFrustumClipper(PortalSectorCuller culler); public Plan clip(Matrix4f viewProjection, double ex, double ey, double ez)
}
public final class PortalStencilPass {
    public enum Phase { MARK_PORTAL, CLEAR_DEPTH, DRAW_SECTOR, RESTORE_DEPTH }
    public record Step(Phase phase, boolean colorWrite, boolean depthWrite, int depthFunc, int stencilRef, int stencilOpPass)
    public static List<Step> steps(int depth); public static void apply(Step s); public static void reset()
}
public final class LightProbeScene {   // MAX_PRIMITIVES = 8
    public record Rgb(double r, double g, double b); public record Sphere(x, y, z, radius, Rgb albedo, Rgb emission); public record Box(min/max xyz, Rgb albedo, Rgb emission)
    public LightProbeScene(Rgb zenith, Rgb horizon, Rgb ground, double[] sunDir, Rgb sunColor); public LightProbeScene add(Sphere s); public LightProbeScene add(Box b)
    public double[] radiance(double ox, double oy, double oz, double dx, double dy, double dz); public double[] sky(double dx, double dy, double dz); public boolean isSolid(double x, double y, double z)
}
public final class LightProbeGrid {    // COEFFS = 9, STRIDE = 27, Layout probe*27 + coeff*3 + channel
    public static LightProbeGrid forCell(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int nx, int ny, int nz)
    public int probeCount(); public int index(int i, int j, int k); public double[] position(int index); public float[] coefficients()
    public void setProbe(int index, double[] sh27); public void markInvalid(int index); public boolean isValid(int index); public int fillInvalid()
    public double[] diffuse(double x, double y, double z, double nx, double ny, double nz)
}
public final class LightProbeBaker { public static double[] direction(int i, int n); public static double[] basis(double x, double y, double z); public static double[] bakeProbe(LightProbeScene s, double x, double y, double z, int dirs); public static void bake(LightProbeGrid g, LightProbeScene s, int dirs) }
public final class LightProbeGlBaker { public static final String FRAGMENT_GLSL; public static void bake(LightProbeGrid g, LightProbeScene s, int dirs) }   // GL-Kontext erforderlich
public interface PipelineBackend { String gpuUuid(); String driverVersion(); void loadCache(byte[] d); byte[] cacheData(); long createPipeline(String key); void destroyPipeline(long h) }
public interface PipelineLibraryBackend extends PipelineBackend { enum Part { VERTEX_INPUT_INTERFACE, PRE_RASTERIZATION_SHADERS, FRAGMENT_SHADER, FRAGMENT_OUTPUT_INTERFACE }; boolean supportsGraphicsPipelineLibrary(); long compilePart(Part p, String key); long link(long[] parts) }
public final class PipelineCacheStore {
    public enum Status { LOADED, MISSING, DISCARDED_GPU_MISMATCH, DISCARDED_DRIVER_MISMATCH, DISCARDED_CORRUPT }; public record LoadResult(Status status, byte[] data)
    public PipelineCacheStore(Path root); public Path file(); public LoadResult load(String gpuUuid, String driverVersion); public void save(String gpuUuid, String driverVersion, byte[] data) throws IOException
    public LoadResult restore(PipelineBackend b); public void persist(PipelineBackend b) throws IOException
}
public final class PipelineLibraryLinker implements AutoCloseable {
    public record Material(String vertexInput, String vertexShader, String fragmentShader, String outputFormat); public record Linked(long pipeline, long linkNanos, int partsCompiled, boolean usedFallback, boolean cachedByLinker)
    public PipelineLibraryLinker(PipelineLibraryBackend b); public int precompile(Material m); public Linked link(Material m); public int permutationCount(); public int partCount(Part p); public void close()
}
public final class VkDebugMessenger {
    public enum Severity { VERBOSE, INFO, WARNING, ERROR }; public enum MessageType { GENERAL, VALIDATION, PERFORMANCE }
    public record ObjectRef(VulkanObjectType type, long handle); public record Message(Severity severity, MessageType type, String messageIdName, String text, List<ObjectRef> objects)
    public record ProblemEntry(Severity severity, String messageId, String text, List<String> objectNames, int callstackHash, int occurrences); public interface ProblemsSink { void report(ProblemEntry e) }
    public VkDebugMessenger(EngineLogger log, ProblemsSink sink, Severity minProblemSeverity); public void setObjectName(long handle, String name); public void clearObjectName(long handle)
    public void onMessage(Message m); public void onMessage(Message m, int callstackHash); public List<ProblemEntry> problems()
}
public final class SimulatedValidationLayer { public SimulatedValidationLayer(VkDebugMessenger m); public void cmdImageBarrier(long image, DynamicRenderingEncoder.ImageLayout oldLayout, DynamicRenderingEncoder.ImageLayout newLayout) }
public interface SwapchainDriver {
    enum PresentMode { FIFO, MAILBOX, IMMEDIATE }; enum ColorSpace { SRGB_NONLINEAR, HDR10_ST2084, EXTENDED_SRGB_LINEAR }; enum Result { SUCCESS, SUBOPTIMAL, OUT_OF_DATE, TIMEOUT }
    record SurfaceFormat(String format, ColorSpace colorSpace, int bytesPerPixel); record SurfaceCapabilities(int currentWidth, int currentHeight, int minImageCount, int maxImageCount, int maxExtent)
    record SwapchainCreateInfo(int width, int height, int imageCount, SurfaceFormat format, PresentMode presentMode, long oldSwapchain); record Acquired(Result result, int imageIndex)
    List<SurfaceFormat> surfaceFormats(); Set<PresentMode> presentModes(); SurfaceCapabilities capabilities(); long createSwapchain(SwapchainCreateInfo i)
    Acquired acquire(long swapchain, long timeoutNanos); Result present(long swapchain, int imageIndex); void destroySwapchain(long swapchain); void deviceWaitIdle()
}
public final class SimulatedSwapchainDriver implements SwapchainDriver { public static SimulatedSwapchainDriver desktop(int w, int h); public void setSurfaceExtent(int w, int h); public void setSuboptimalOnPresent(boolean v); public int liveSwapchains(); public int liveImages(); public long liveBytes(); public long peakBytes() }
public final class VkSwapchainManager implements AutoCloseable {
    public enum Status { RENDER, SKIPPED }; public record Frame(Status status, int imageIndex, int width, int height, boolean recreated)
    public VkSwapchainManager(SwapchainDriver d, SwapchainDriver.PresentMode preferred, boolean preferHdr); public void requestResize(); public Frame acquire(); public void present(Frame f)
    public int width(); public int height(); public SwapchainDriver.SurfaceFormat format(); public SwapchainDriver.PresentMode presentMode(); public int recreateCount(); public void close()
}
```
Hinweise: Kein echtes Vulkan im Build — `PipelineBackend`/`PipelineLibraryBackend`/`SwapchainDriver` sind SPIs mit headless Referenzen
(`SimulatedPipelineCompiler`, `SimulatedValidationLayer`, `SimulatedSwapchainDriver`); die Zeiten in den Tests belegen das Zusammenspiel,
nicht die Leistung eines echten Treibers. `LightProbeGlBaker` und `PortalStencilPass.apply` laufen auf echtem OpenGL (`gpuTest`).

### P1-Welle 30 (Agent A): Terrain & Tilemap (#3831, #3834, #3835, #3836, #3837, #3839)
```java
public final class TilemapChunkMeshBaker {
    public static final int EMPTY = -1, FLOATS_PER_VERTEX = 8; public static final String VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL
    public record Atlas(int width, int height, int tileWidth, int tileHeight) { public float[] uvBox(int tile, boolean halfTexelIn) }
    public record Quad(int x, int y, int width, int height, int tile); public record Mesh(float[] vertices, int[] indices, int quadCount, int sourceTileCount) { public double quadReduction() }
    public static List<Quad> greedyMerge(int[] tiles, int columns, int rows)
    public static Mesh bake(int[] tiles, int columns, int rows, Atlas atlas, float tileSize, boolean merge, boolean halfTexelInset)
}
public final class TerrainHoleMask {
    public TerrainHoleMask(int cellsX, int cellsZ); public void setHole(int cx, int cz, boolean hole); public void fillRect(int x0, int z0, int w, int h, boolean hole)
    public boolean isHole(int cx, int cz); public boolean isHoleAt(double x, double z, double spacing); public int[] words(); public int wordsX(); public int version(); public int holeCount()
}   // CdlodTerrainRenderer.setHoleMask(TerrainHoleMask); physics: HeightfieldShape.setHoleCells(mask::isHole)
public final class GeometryClipmap {
    public interface HeightSource { float height(int level, long ix, long iz); }
    public interface UploadSink { void upload(int level, int texX, int texZ, int width, int height, float[] heights, float[] normals); }
    public GeometryClipmap(int levels, int size /*ungerade*/, double baseSpacing, HeightSource source)
    public int update(double camX, double camZ, UploadSink sink)   // nur eintretende Streifen; liefert Texelzahl
    public long windowMinX(int level); public long windowMinZ(int level); public int texel(long index); public double spacing(int level)
    public double[] ringInnerMin(int level); public double[] ringInnerMax(int level)
}
public final class GlGeometryClipmap implements GeometryClipmap.UploadSink, AutoCloseable { public GlGeometryClipmap(int levels, int size); public int heightTexture(int level); public int normalTexture(int level) }
public record HeightGrid(int width, int height, float[] samples, boolean integerSource) { public float at(int x, int y); public short[] toR16() }
public final class HeightmapLoader { public static ByteBuffer mapR16(Path f, int w, int h); public static HeightGrid loadR16(ByteBuffer raw, int w, int h, ByteOrder order); public static HeightGrid loadExr(ByteBuffer file) throws IOException }
public final class HeightmapNormals { public static float[][] bake(HeightGrid grid, double spacing, double heightScale) /* {normals(nx,nz), tangents(tx,ty)} */ }
public final class GlHeightmapNormalBaker implements AutoCloseable {
    public int uploadR16(ByteBuffer raw, int w, int h); public int uploadFloat(FloatBuffer heights, int w, int h)
    public record Result(int normalTexture, int tangentTexture, int width, int height)
    public Result bake(int heightTexture, int w, int h, double spacing, double heightScale)
}
public final class GpuFoliageInstancer implements AutoCloseable {
    public static final int INSTANCE_FLOATS = 8; public GpuFoliageInstancer(int capacity); public void setRanges(float lod0, float lod1, float max, float hizBias)
    public void setInstances(float[] data, int count); public void beginFrame(float[] viewProj, double cx, double cy, double cz, int hizTexture, int hizW, int hizH, int hizLevels)
    public void draw(); public int[] countVisible(); public static float[] frustumPlanes(float[] viewProj)
}
public final class TerrainSplatBlender { public static final int LAYERS = 8; public static float[] blendWeights(float[] splat, float[] height, float depth) }
public final class GlTerrainSplatMaterial implements AutoCloseable {
    public void bind(int albedoHeightArray, int normalArray, int splat0, int splat1, float[] layerScales, float depth, float terrainW, float terrainD, float[] viewProj, float[] cam, float[] light, int mode)
}
```
Hinweise: `GL 4.1` (macOS) hat weder Compute-Shader noch `glMultiDrawElementsIndirect`/`GL_CLIP_CONTROL`; `GlHeightmapNormalBaker` (Fragment-Pass) und `GpuFoliageInstancer`
(Vertex-Shader-Culling, ein Instanced-Draw) sind die 4.1-Umsetzungen. Ein Geometry-Shader-/Transform-Feedback-Pfad wurde für das Foliage-Culling gemessen und
verworfen (`glDrawTransformFeedback` blockiert die CPU für die GPU-Zeit). `LWJGL`-`float[]`-Overloads von `glTexSubImage2D` kopieren das ganze Array — bei häufigen
kleinen Uploads direkte Puffer verwenden. Echte GPU-Tests: `TilemapChunkMeshBakerGpuTest`, `TerrainHoleMaskGpuTest`, `GeometryClipmapGpuTest`,
`HeightmapNormalBakerGpuTest`, `GpuFoliageInstancerGpuTest`, `TerrainSplatBlenderGpuTest`.

### P1-Welle 31 (Agent A): Transfer, Barrieren, Async-Compute, Shader-Graph, Material, Reflection (#4633, #4634, #4635, #4637, #4638, #4640)
```java
public final class TransferStagingRing implements AutoCloseable {
    public interface CopyCommand { void copy(ByteBuffer ring, int offset, int size); }
    public record OwnershipTransfer(Phase phase, int srcFamily, int dstFamily, Layout oldLayout, Layout newLayout)
    public record Upload(long timelineValue, long offset, long size, OwnershipTransfer release, OwnershipTransfer acquire)
    public TransferStagingRing(int capacity, int alignment, GpuQueue transferQueue, int transferFamily, int graphicsFamily)
    public Upload upload(ByteBuffer data, CopyCommand copy)      // blockiert nur die CPU bei vollem Ring
    public SemaphoreSubmitInfo waitFor(Upload... uploads); public TimelineSemaphore timeline(); public void waitIdle()
    public long totalBytes(); public long cpuWaits(); public int capacity()
}
public final class BarrierPlanner {
    public enum Layout { UNDEFINED, GENERAL, COLOR_ATTACHMENT, DEPTH_ATTACHMENT, DEPTH_READ_ONLY, SHADER_READ_ONLY, TRANSFER_SRC, TRANSFER_DST, PRESENT_SRC }
    public enum Usage { TRANSFER_WRITE, TRANSFER_READ, COLOR_WRITE, DEPTH_WRITE, DEPTH_READ, FRAGMENT_SAMPLE, COMPUTE_SAMPLE, FRAGMENT_STORAGE_READ, COMPUTE_STORAGE_READ, COMPUTE_STORAGE_WRITE, PRESENT }
    public record Use(String resource, Usage usage); public record Pass(String name, List<Use> uses) { static Pass of(String, Use...) }
    public record ImageBarrier(String resource, long srcStage, long srcAccess, long dstStage, long dstAccess, Layout oldLayout, Layout newLayout)
    public enum Kind { PIPELINE_BARRIER, SET_EVENT, WAIT_EVENTS }; public record Command(Kind kind, int beforePass, int event, List<ImageBarrier> barriers)
    public record Plan(List<Command> commands) { int barrierCount(); int commandCount(); int splitCount() }
    public static Plan plan(List<Pass> passes, Map<String, Usage> finalUsages)
    public static List<String> validate(List<Pass> passes, Map<String, Usage> finalUsages, Plan plan)   // leer = keine Hazards
}
public final class AsyncComputeScheduler {
    public enum QueueKind { GRAPHICS, COMPUTE }; public record PassDecl(String name, boolean async, Set<String> reads, Set<String> writes)
    public record Join(QueueKind queue, long value); public record Segment(QueueKind queue, List<String> passes, List<Join> waits, long signal)
    public record Schedule(List<Segment> segments) { List<String> passes(QueueKind q); int joinCount() }
    public static Schedule plan(List<PassDecl> passes)
    public static Execution submit(Schedule s, Map<String, Runnable> work, GpuQueue graphics, GpuQueue compute)
    public static final class Execution { TimelineSemaphore timelineOf(QueueKind q); void awaitCompletion() }
}
public final class ShaderGraphCompiler {
    public enum Type { FLOAT, VEC2, VEC3, VEC4 }; public record Node(int id); public static final class GraphException extends RuntimeException
    public static final class Graph {   // Builder, dedupliziert nicht
        Node constant(float...); Node input(String, Type); Node uniform(String, Type); Node sampler(String); Node sample(Node sampler, Node uv)
        Node add/sub/mul/div/max/min(Node, Node); Node dot(Node, Node); Node normalize/negate/saturate(Node); Node pow(Node, Node); Node mix(Node, Node, Node)
        Node swizzle(Node, String); Node compose(Node...); void output(String, Node /*vec4*/); int nodeCount()
    }
    public record Result(String glsl, List<Integer> order, int nodesReachable, int nodesEmitted, int variables)
    public static Result compile(Graph g); public static Graph pbrStandardGraph()
    public static Optional<Path> findGlslc(); public static byte[] toSpirv(String glsl) throws IOException   // glslc --target-env=vulkan1.2
}
public final class MaterialInstance {
    public enum ParamKind { FLOAT, VEC2, VEC3, VEC4, COLOR, TEXTURE }; public record Param(String name, ParamKind kind, float[] defaults)
    public static final class Template { Template(String name, ShaderGraphCompiler.Result shader, List<Param> params); int recordSize(); int offsetOf(String param) }
    public interface Sink { void upload(long byteOffset, ByteBuffer data); }
    public static final class Store {
        Store(int maxSlots, int stride, Sink sink); int register(Template t) /* Pipeline-Id */; MaterialInstance instantiate(Template t)
        int flush() /* Uploads: je Template-Standard 1, je geänderter Instanz 1 */; int pipelineCount(); long uploadCount(); long uploadedBytes(); ByteBuffer record(MaterialInstance m)
    }
    public MaterialInstance set(String param, float... v); public MaterialInstance setTexture(String param, int bindlessIndex); public int recordIndex(); public int pipelineId()
}
public final class SpirvReflector {
    public enum DescriptorType { SAMPLER, COMBINED_IMAGE_SAMPLER, SAMPLED_IMAGE, STORAGE_IMAGE, UNIFORM_TEXEL_BUFFER, STORAGE_TEXEL_BUFFER, UNIFORM_BUFFER, STORAGE_BUFFER, INPUT_ATTACHMENT, ACCELERATION_STRUCTURE }
    public record Binding(int set, int binding, DescriptorType type, int count /*0 = Runtime-Array*/, String name, int stages)
    public record PushConstantRange(int offset, int size, int stages, String name); public enum SpecKind { BOOL, INT, UINT, FLOAT }
    public record SpecConstant(int constantId, SpecKind kind, int bitWidth, long bits, String name) { Object defaultValue() }
    public record Reflection(List<String> entryPoints, int stages, List<Binding> bindings, List<PushConstantRange> pushConstants, List<SpecConstant> specConstants) { String toJson() }
    public static Reflection reflect(byte[] spirv); public static Reflection reflect(int[] words)   // SpirvFormatException bei ungültigem Modul
}
```
Hinweise: Kein Typ dieser Welle spricht ein echtes Vulkan-Gerät an — `TransferStagingRing`/`AsyncComputeScheduler` laufen über die
`SimulatedQueue`s des `TimelineFrameScheduler`, `BarrierPlanner.validate` ersetzt die Khronos-Sync-Validation nicht. `ShaderGraphCompiler` erzeugt den
„vereinheitlichten“ Dialekt (nur `binding`, kein `set`), den `ShaderTranspiler` für OpenGL und Vulkan weiterverarbeitet. Echte GPU-Tests:
`ShaderGraphCompilerGpuTest` (bitgleich zum handgeschriebenen Shader), `TransferStagingRingGpuTest` (glTexSubImage2D, integrierte GPU),
`MaterialInstanceGpuTest` (glBufferSubData je geänderter Instanz; GL 4.1 hat keine SSBOs).

### P1-Welle 31 (Agent B): Spec-Constants, Pfadtracer-Lightmapper, Debugnamen, Sampler-Cache, Device-Lost, Vertex-Pulling (#4641, #4643, #4646, #4647, #4648, #4649)
```java
public final class SpecConstantVariantSet {
    public enum Type { BOOL, INT }; public record Toggle(String name, int constantId, Type type, int valueCount)
    @FunctionalInterface public interface ModuleCompiler { long compile(String shaderName, String glslSource); }
    public record MapEntry(int constantId, int offset, int size); public record Specialization(long module, List<MapEntry> entries, byte[] data, Map<String, Integer> values)
    public SpecConstantVariantSet(String name, List<Toggle> toggles, String body, ModuleCompiler compiler); public static SpecConstantVariantSet standardMaterial(ModuleCompiler c)
    public String source(); public long module(); public int variantCount(); public int compiledModuleCount(); public Specialization specialize(Map<String, Integer> values)
    public List<Long> compileAllPreprocessorVariants(ModuleCompiler legacy); public int specializationCount()
}
public final class SamplerCache implements AutoCloseable {
    public static final int MAX_SAMPLERS = 4000; public record Description(Filter minFilter, Filter magFilter, MipmapMode mipmapMode, AddressMode addressU, AddressMode addressV, AddressMode addressW, float maxAnisotropy, CompareOp compareOp) { public Description normalized() }
    public interface Backend { long create(Description d); void destroy(long handle); }
    public SamplerCache(Backend backend, int maxSamplerAllocationCount); public int acquire(Description d); public long handle(int index); public int uniqueCount(); public int limit(); public long requestCount(); public long fallbackCount()
}
public final class VkObjectNamer {
    public VkObjectNamer(VulkanDevice device, DebugUtilsBackend backend); public long create(VulkanObjectType type, String nameOrNull); public void name(VulkanObjectType type, long handle, String nameOrNull)
    public double coverage(ToIntFunction<VulkanObjectType> liveCount, VulkanObjectType... types); public Scope scope(String label); public FrameGraph2D.PassExecutor labeled(FrameGraph2D.PassExecutor inner); public int openDepth()
}
public final class DeviceLostHandler {
    public enum Status { OK, RESTARTED, GL_FALLBACK, FAILED }; public record Outcome(Status status, DeviceLostReport report, Path reportFile)
    public interface RendererControl { void reinitialize(); boolean activateGlFallback(); }
    public DeviceLostHandler(Path crashDirectory, BreadcrumbTrail trail, RendererControl control, int maxRestartAttempts); public Outcome runFrame(Runnable frame); public static boolean isDeviceLost(Throwable t)
}
public final class BreadcrumbTrail { public enum Backend { AMD_BUFFER_MARKER, NV_CHECKPOINTS, CPU_SUBMISSION } public void begin(String pass); public void end(String pass); public FrameGraph2D.PassExecutor tracked(FrameGraph2D.PassExecutor inner) }
public final class DeviceAddressSpace { public DeviceAddressSpace(VulkanDevice d) /* braucht BUFFER_DEVICE_ADDRESS */; public DeviceAddressBuffer allocate(int size); public float loadFloat(long address); public int loadInt(long address) }
public final class VertexPulling { public static final int VERTEX_FLOATS = 8, INSTANCE_FLOATS = 20, MATERIAL_FLOATS = 4, VERTEX_INPUT_BINDING_COUNT = 0; public record PointerBlock(long vertices, long instances, long materials) { public byte[] toBytes() } }
public final class GlVertexPullingRenderer implements AutoCloseable { public void upload(float[] vertices, int[] indices, float[] instances, float[] materials); public void draw(float[] viewProj, float[] light); public int enabledVertexAttributeCount() }
public final class PathTracedLightmapBaker {
    public PathTracedLightmapBaker(List<Surface> surfaces, int texelsPerSide, boolean russianRoulette, int maxDepth, int pathsPerSample, long seed)
    public static List<Surface> cornellBox(); public void accumulate(int samples); public int bakeUntil(double targetRelativeStdError, int batch, int maxSpp); public float[] image(); public static double relativeRmse(float[] image, float[] reference)
}
```
Hinweise: Kein echtes Vulkan im Build — `SpecConstantVariantSet`/`VkObjectNamer`/`DeviceLostHandler`/`DeviceAddressSpace` arbeiten gegen headless
Referenzen (`SimulatedSpirvCompiler`, `SimulatedDebugUtils`, `HeadlessVulkanDriver`); weder echtes SPIR-V noch RenderDoc-Capture noch echtes TDR.
`PathTracedLightmapBaker` läuft auf der CPU (OpenGL 4.1 kennt keine Compute-Shader); `Test`-Referenzbild `cornell_box_reference.bin` (16384 × 4 Pfade).
`GlVertexPullingRenderer` (GL 3.3, Buffer-Texturen) und `SamplerCache` mit echten `glGenSamplers`-Objekten sind per `gpuTest` belegt
(`GlVertexPullingGpuTest`, `SamplerCacheGpuTest`).

### P1-Welle 32 (Agent A): Indirect-Count, Blend-Spaces, Sync, Inertialisierung, Root-Motion, Anim-Layer (#4651, #4828–#4832)

```java
public final class IndirectCountSubmitter {
    public static final int COMMAND_BYTES = 20; public interface Backend { void bindMaterial(int bucket); void drawIndexedIndirectCount(long commandByteOffset, long countByteOffset, int maxDrawCount, int stride); }
    public IndirectCountSubmitter(int[] bucketCapacities); public int firstSlot(int bucket); public int commandBufferBytes(); public int countBufferBytes(); public int submit(Backend backend)
    public void cullReference(float[] spheres, int[] bucketOf, float[] planes, int indexCount, ByteBuffer commands, ByteBuffer counts)
}
public final class GlInstancedBucketBackend implements IndirectCountSubmitter.Backend, AutoCloseable { public GlInstancedBucketBackend(float[][] colors); public void upload(float[] spheres); public void setCamera(float[] viewProjection, float[] planes); public int drawCalls(); }
public final class BlendSpace2D { public record Sample(float x, float y, PoseSource clip); public record Weights(int a, int b, int c, double wa, double wb, double wc)
    public BlendSpace2D(SkeletonAsset s, List<Sample> samples); public Weights weights(float x, float y); public void evaluate(float x, float y, float phase, PoseBuffer out, int pose); public int triangleCount(); public int[] triangle(int i) }
public final class BlendSpace1D { public record Sample(float x, PoseSource clip); public record Weights(int a, int b, double wa, double wb)
    public BlendSpace1D(SkeletonAsset s, List<Sample> samples); public Weights weights(float x); public void evaluate(float x, float phase, PoseBuffer out, int pose) }
public final class SyncMarkerTrack { public record Marker(String name, float time); public SyncMarkerTrack(float duration, List<Marker> markers); public float duration(); public int markerCount(); public double phaseAt(double time); public double timeAt(double phase)
    public static final class Group { public Group(List<SyncMarkerTrack> tracks); public void advance(double dt, float[] weights); public double phase(); public int leader(); public double time(int track) } }
public final class InertialBlender { public InertialBlender(SkeletonAsset s); public void transition(PoseBuffer targetAtLast, int lastPose, PoseBuffer targetBefore, int beforePose, float seconds); public void apply(PoseBuffer pose, int index, float dt); public boolean isActive() }
public final class RootMotionExtractor { public record Delta(double dx, double dy, double dz, double dyaw); public interface Target { void applyRootMotion(double dx, double dy, double dz, double dyaw); }
    public RootMotionExtractor(SkeletonAsset s, PoseSource clip, int rootBone, boolean vertical); public Delta extract(double fromTime, double toTime); public static void apply(Delta d, double characterYaw, Target t); public void strip(PoseBuffer pose, int index) }
public final class AnimLayerStack { public enum Mode { OVERRIDE, ADDITIVE } public AnimLayerStack(SkeletonAsset s); public static float[] mask(SkeletonAsset s, String... bones)
    public int addLayer(PoseSource source, Mode mode, float[] mask, float referenceTime); public void setWeight(int layer, float w); public void setTime(int layer, float t); public void apply(PoseBuffer pose, int index) }
```
Hinweise: Kein Vulkan/Compute — `IndirectCountSubmitter` ist gegen eine headless Referenz gebaut; `GlInstancedBucketBackend` (GL 4.1) zeichnet je Bucket
ein instanziertes Draw mit Culling im Vertex-Shader (`IndirectCountSubmitterGpuTest`). Layer-Masken wirken auf lokale Bone-Transformationen.
Root-Motion koppelt über `RootMotionExtractor.Target` an Controller/Physik (keine Abhängigkeit `graphics` → `physics`).

### Kapitel 1: Bewegung, IK und Navigation
```java
AdaptiveIntegrator.select(boolean damped, double omega, double dt); static void step(Method m, State s, Acceleration a, double omega, double dt)
new PixelSnapMotion(int tickRate); tick(double vx, double vy); long pixelX(), pixelY()
static AeroMotion2D.Force force(Profile p, double vx, double vy, double pitch, double spin)
static List<GridCell> ThetaStarPathfinder2D.findPath(GridMap g, GridCell start, GridCell goal, boolean lazy)
new TacticalInfluenceMap2D(GridMap g); addThreat(Threat t); Optional<GridCell> findCover(GridCell from)
new OrcaCrowd2D(double radius, double maxSpeed, double timeHorizon); add(x, y, goalX, goalY); step(double dt)
new OffMeshNavigator2D(NavMesh2D mesh); addLink(OffMeshLink2D l); List<Waypoint> plan(sx, sy, gx, gy)
new HierarchicalPathfinder2D(GridMap g, int clusterSize); Route find(GridCell s, GridCell t); List<GridCell> refine(a, b)
new DampedLeastSquaresIk2D(Skeleton2D s, double damping, double maxError, double maxStep); setTarget(bone, x, y); solve(n)
new FootPlanting2D(double[] ground, List<Leg> legs, stride, stepHeight, duty); List<Pose> update(bodyX, bodyY)
static Ragdoll2D activate(Skeleton2D previous, Skeleton2D current, dt, massPerLength); step(dt); applyTo(sk, blendTime)
new RootMotion2D(double[]... keys); Delta extract(from, to); static Body slide(SolidWorld2D w, Body b, dx, dy)
new MotionWarp2D(RootMotion2D m, double start, double end); Delta advance(Delta pose, from, to, Delta anchor)
```
### Roadmap-Ziele Graphics-Paket A4 (#1148–#1151, #1178–#1186, rein CPU, ohne GPU)

```java
public final class PersonalSpaceAvoider2D { public PersonalSpaceAvoider2D(double[] x, double[] y, double[] goalX, double[] goalY, double radius, double personalSpace, double maxSpeed, double minY, double maxY); public void step(double dt); public double x(int); public double y(int); public boolean isAtGoal(int, double); public int agentCount() }
public final class CameraRail2D { public CameraRail2D(CentripetalSpline2D rail); public double project(double px, double py); public double[] position(double u, double[] out); public static double[] lookTarget(double px, double py, double poiX, double poiY, double poiWeight, double[] out); public static double blendFov(double from, double to, double t); public static double smoothstep(double t) }
public final class SurfaceGravityWalker2D { public SurfaceGravityWalker2D(double[] polygonCcw, double cornerBlendLength, double startArc); public void move(double distance); public double[] position(double[] out); public double[] gravity(double[] out); public double perimeter(); public double arc() }
public final class TrajectoryPredictor { public record Impact(double x, double y, int step, int bounces); public TrajectoryPredictor(double gx, double gy, double floorY, double minX, double maxX, double restitution); public Projectile launch(double x, double y, double vx, double vy); public Optional<Impact> predictFirstFloorImpact(double x, double y, double vx, double vy, double dt, int steps); public final class Projectile { public void step(double dt); public boolean lastStepHitFloor(); public double x(); public double y(); public double vx(); public double vy(); public int bounces() } }
public final class SplinePath2D { public void moveTo(double x, double y); public void lineTo(double x, double y); public void quadTo(double cx, double cy, double x, double y); public void cubicTo(double c1x, double c1y, double c2x, double c2y, double x, double y); public void close(); public int segmentCount(); public double[] sample(int perSegment) }
public final class SvgPathImporter { public static SplinePath2D parse(String d) }  // M L Q C A Z, absolut und relativ
public final class ClothGrid2D { public ClothGrid2D(int cols, int rows, double spacing, double originX, double originY, double damping); public void pin(int row, int col); public void step(double dt, double windX, double windY); public double x(int row, int col); public double y(int row, int col); public int springCount(); public double maxStretch() }
public final class SoftBodyBlob2D { public SoftBodyBlob2D(int count, double cx, double cy, double radius, double pressureGain, double edgeStiffness, double damping); public void compress(double areaFactor); public void step(double dt); public double area(); public double referenceArea(); public double x(int); public double y(int) }
public final class PeriodicPath2D { public static PeriodicPath2D orbit(double r, double omega, double phase); public static PeriodicPath2D lissajous(double ax, double ay, int fx, int fy, double phaseX, double phaseY); public static PeriodicPath2D epicycle(double bigR, double smallR, int k); public double[] point(double t, double[] out); public double period() }
public final class AfterimageTrail2D { public AfterimageTrail2D(int capacity, double lifetime, double speedThreshold); public boolean emitIfFast(double px, double py, double speed); public void emit(double px, double py); public void update(double dt); public double alpha(int); public int activeCount(); public int capacity(); public double x(int); public double y(int); public boolean isAlive(int) }
public final class IdleMicroMotion { public IdleMicroMotion(int chestChannel, int headChannel, int blinkChannel, double breathAmplitude); public void apply(float[] pose, double timeSeconds, float weight); public double breathOffset(double); public double blinkOffset(double); public double headOffset(double) }
public final class FootstepEventDetector { public enum Foot { LEFT, RIGHT } public record FootstepEvent(Foot foot, double time, double worldX); public FootstepEventDetector(double threshold); public void sample(double time, double leftHeight, double leftX, double rightHeight, double rightX, List<FootstepEvent> out) }
public final class SkidDynamics2D { public static double[] applyLateralGrip(double vx, double vy, double hx, double hy, double gripPerSecond, double dt, double[] out); public static double driftAngle(double vx, double vy, double hx, double hy); public static void elasticCollision(double[] va, double[] vb, double massA, double massB, double nx, double ny) }
public final class TetherConstraint2D { public static final class Particle { public Particle(double x, double y, double mass); public double x(); public double y(); public void setVelocity(double vx, double vy); public double vx(); public double vy() } public TetherConstraint2D(double maxLength, double stiffness); public void solve(Particle a, Particle b); public double maxLength() }
```
Hinweise: Alle Typen sind CPU-Logik (`java.*` und `de.swfdtf.math`), keine GPU-Abhängigkeit. `PersonalSpaceAvoider2D` wählt die Umgehungsseite nach der Rechts-vorbei-Regel
aus der eigenen Zielrichtung, damit sich Frontalpartner trennen. `IdleMicroMotion` arbeitet auf einem generischen Pose-Array (`float[]`) und ist noch nicht an
`BoneNode2D`/`Skeleton2D` gebunden. `SkidDynamics2D` enthält keine Drehimpuls-Übertragung. `SvgPathImporter` lehnt `H V S T` ab.

### Roadmap-Ziele Graphics-Paket A7 (#1559, #1560, #1562–#1573)
```java
public final class SecondaryRenderQueue { public static <T> List<T> record(int bucketCount, int threads, IntFunction<List<T>> recorder) }
public final class LruGlyphAtlas { public LruGlyphAtlas(int pageSize, long byteBudget); public record Placement(int page, int x, int y, int width, int height); public Placement request(int codePoint, int width, int height); public boolean contains(int codePoint); public int residentGlyphs(); public long allocatedBytes() }
public final class Live2dModelBridge { public record Parameter(String id, double min, double max, double defaultValue); public void register(Parameter parameter); public double set(String id, double value); public double get(String id); public Map<String, Double> snapshot() }
public final class SpineJsonImporter { public record Region(String name, String page, int x, int y, int width, int height); public record Atlas(List<Region> regions); public record Bone(String name, SkinnedMesh2D.Rigid2D world); public record Skeleton(List<Bone> bones) { public SkinnedMesh2D.Rigid2D[] bindPose() } public static Atlas parseAtlas(String text); public static Skeleton parseSkeleton(String json) }
public final class LayeredPsdLoader { public record Layer(String name, int left, int top, int width, int height, int opacity, String blendKey, boolean visible, int[] argb); public record Document(int width, int height, List<Layer> layers); public static Document load(byte[] data) }
public final class AnimatedExportTool { public record Frame(int[] argb, int delayMs); public static void writeGif(OutputStream out, int width, int height, List<Frame> frames) throws IOException }
public final class FxBundleArchive { public static final String DIAGNOSTIC_CODE = "KGY-FX-403"; public static void write(Path target, Map<String, byte[]> entries) throws IOException; public static Map<String, byte[]> read(Path source) throws IOException }
public final class AsciiArtPostPass { public AsciiArtPostPass(int cellWidth, int cellHeight, double edgeThreshold); public char[][] render(int[] argb, int width, int height) }
public final class RetroLcdPass { public RetroLcdPass(int width, int height, float response); public int[] process(int[] argb) }
public final class KaleidoscopeFxPass { public KaleidoscopeFxPass(int sectors); public double[] mapUv(double u, double v); public int[] apply(int[] argb, int width, int height) }
public final class TiltShiftDofPass { public TiltShiftDofPass(int width, int height, int maxRadius); public void setFocus(double centerX, double centerY, double angleRadians, double bandHalfWidth); public void setSaturation(double factor); public double blurRadiusAt(int x, int y); public int[] apply(int[] argb) }
public final class ColorScopeOverlay { public record Scopes(int[][] parade, int[][] vectorscope); public static Scopes analyze(int[] argb) }
public final class PixelOutlinePass { public static int[] outline(int[] argb, int width, int height, int outlineArgb, boolean eightNeighbour) }
public final class SpeedLinesOverlay { public SpeedLinesOverlay(int width, int height, int lineCount, double innerRadius, double outerRadius, long seed); public void follow(double targetX, double targetY, double smoothing); public double focusX(); public double focusY(); public int[] render(int frame) }
```

### Roadmap-Ziele Graphics-Paket A9 (#1600, #1602, #1605, #1608, #1609, #1614, #1619, #1621)

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `MipPriorityQueue` | `final class` | Textur-Streaming-Warteschlange (`#1600`). Vordergrund vor Story-Vorschau vor Hintergrund, Vordergrund stets Mip-Stufe 0. |
| `AdaptiveFallbackGraph` | `final class` | Selbstheilender Pass-Satz (`#1621`). `FULL`, `REDUCED`, `BASIC_2D`; Fehler wirken ab dem nächsten Frame, nur abwärts. |
| `TemporalGiCache` | `final class` | CPU-Modell des temporalen GI-Akkumulators (`#1605`). Verwirft Verlauf bei starker Abweichung, glättet Rauschen. |
| `DiffShaderOptimizer` | `final class` | Gradientenabstieg für Gain und Bias eines Post-FX-Schritts (`#1608`). Ziel: L2 < 0.01 in höchstens 200 Schritten. |
| `Rt2dLightPipeline` | `final class` | Auswahl `RAY_QUERY` bzw. `RADIANCE_CASCADES` nach Fähigkeiten (`#1602`). Kein Raytracing-Shader. |
| `GaussianSplat2D` | `final class` | Anisotrope 2D-Gauß-Splats, Gewicht, Tiefensortierung, Over-Komposition (`#1609`). Kein GPU-Renderer. |
| `BrushStrokePainter` | `final class` | Weltverankerte Strichmaske aus einer SDF (`#1619`). Feld hängt nur von Weltkoordinaten ab. |
| `VrsFocusPass` | `final class` | 2x2-Grobblock-Maske außerhalb der Fokuszone (`#1614`). Keine VRS-Hardware, keine Zeitmessung. |

```java
public final class MipPriorityQueue { public record Request(String id, double distance, double screenArea, boolean foreground, boolean storyPreview); public static final int MAX_MIP_LEVEL = 8; public void offer(Request); public Optional<Request> poll(); public int size(); public static int mipLevelFor(Request) }
public final class AdaptiveFallbackGraph { public enum Tier { FULL, REDUCED, BASIC_2D }; public enum FailureKind { GPU_TIMEOUT, OUT_OF_MEMORY, MISSING_EXTENSION, SHADER_COMPILE_ERROR }; public Tier beginFrame(); public void reportFailure(FailureKind); public Tier activeTier(); public long frameIndex(); public int failureCount() }
public final class TemporalGiCache { public TemporalGiCache(int width, int height, double blend, double rejectThreshold); public void accumulate(double[] sample); public double value(int x, int y); public int frameCount() }
public final class DiffShaderOptimizer { public static final int MAX_ITERATIONS = 200; public static final double TARGET_LOSS = 0.01; public record Result(double gain, double bias, double loss, int iterations, boolean converged); public DiffShaderOptimizer(double[] source, double[] target, double learningRate); public double loss(); public Result optimize() }
public final class Rt2dLightPipeline { public enum LightPath { RAY_QUERY, RADIANCE_CASCADES }; public record Capabilities(boolean vulkan, boolean rayQueryExtension); public Rt2dLightPipeline(Capabilities); public LightPath activePath(); public static LightPath select(Capabilities) }
public final class GaussianSplat2D { public GaussianSplat2D(int count); public void set(int index, double cx, double cy, double sMajor, double sMinor, double rotation, double z, double alpha); public int count(); public double weightAt(int index, double px, double py); public int[] sortedBackToFront(); public double compositeAt(double px, double py) }
public final class BrushStrokePainter { public static final double STROKE_CELL = 4.0; public interface Sdf { double distance(double worldX, double worldY) }; public static double strokeValue(double worldX, double worldY); public static double[] paint(Sdf sdf, int width, int height, double cameraX, double cameraY) }
public final class VrsFocusPass { public static final int COARSE_BLOCK = 2; public VrsFocusPass(int width, int height, double innerRadius); public int blocksX(); public int blocksY(); public boolean isCoarse(int bx, int by); public double coarseFraction() }
```
Hinweise: Alle Typen sind reine CPU-Logik ohne GPU-Abhängigkeit. `TemporalGiCache`, `DiffShaderOptimizer`, `AdaptiveFallbackGraph` sind Modelle der
Akzeptanzkriterien und noch nicht in `RadianceCascadesGI` beziehungsweise den Post-FX-Pfad verdrahtet. `GaussianSplat2D` hat keine Zeitmessung für 120 FPS.

### Kapitel 4, Agent A6: Graphics-Ziele #1739–#1763 (CPU-Kern, TEILWEISE)

```java
public final class PhotometricUnits { static double[] rgbFromLux(double kelvin, double lux); static double[] rgbFromLumen(double kelvin, double lumen); static double luminance(double[] rgb); }
public final class PhysicalCameraExposure { PhysicalCameraExposure(double iso, double shutterSeconds, double aperture); double ev100(); double exposureMultiplier(); double frameLuminance(double sceneLuminance); double motionBlurLengthPx(double velocityPxPerSecond); }
public final class AudioOcclusionRaycaster { static double cutoffHz(Vec3 listener, Vec3 source, List<Occluder> occluders); static void update(Vec3 listener, Vec3 source, List<Occluder> occluders, LowpassSink sink); static double materialCutoffHz(Material material, double thickness); }
public final class TemporalHistoryGuard { static boolean isCut(Vec3 prevPos, Vec3 curPos, Vec3 prevForward, Vec3 curForward, double maxTranslation, double maxAngleDegrees); static float[] resolve(float[] current, float[] history, boolean cut, float historyWeight); }
public final class CascadeRefreshScheduler { CascadeRefreshScheduler(int... periods); static CascadeRefreshScheduler standard(); boolean renders(int cascade, long frame); long renderCount(long frames); double savingsRatio(long frames); }
public final class VertexQuantization { static short quantize(double value, double min, double max); static double dequantize(short q, double min, double max); static short[] quantizePositions(float[] xyz, double[] min, double[] max); static double[] dequantizePositions(short[] packed, double[] min, double[] max); }
public final class EquirectCubeMapping { static double[] directionOf(double u, double v); static double[] uvOf(double x, double y, double z); }
public final class DioramaTurntable { static double framingDistance(double radius, double fovYRadians, double aspect, double margin); static Vec3 cameraOnTurntable(Vec3 center, double distance, double yaw, double pitch); static Light[] threePointRig(); }
public final class PeriodicGradientNoise3D { PeriodicGradientNoise3D(int period, long seed); double noise(double x, double y, double z); double driftingNoise(double x, double y, double z, double phase); }
```

### Roadmap-Ziele Graphics-Paket A7 (#1764–#1777)

Alle Typen sind reine CPU-Modelle ohne GL-Abhängigkeit. Shader-, Render-Pass- und HUD-Verdrahtung ist noch offen,
die Akzeptanzkriterien sind durch JUnit-Tests belegt.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |

```java
public record TiltShiftProfile(double angleRadians, double bandHalfWidth, double saturation) { public TiltShiftProfile lerp(TiltShiftProfile other, double t); public void applyTo(TiltShiftDofPass pass, double centerX, double centerY) }
public final class LetterboxCameraSync { public LetterboxCameraSync(CinematicLetterboxController letterbox, CameraDirectorPresets camera); public void startShot(CameraDirectorPresets.CameraState target, double seconds); public void update(double deltaSeconds); public Rect2f textBoxRect(float boxHeight); public Rect2f skipButtonRect(float size) }
public final class LensFlareVisibility { public static double unoccludedFraction(boolean[] lightMask, float[] lightDepth, float[] sceneDepth); public static double flareAlpha(double unoccludedFraction, double maxAlpha); public static double[][] ghostPositions(double lightX, double lightY, double centerX, double centerY, int count) }
public final class ToroidalTrailBuffer { public ToroidalTrailBuffer(int size); public void stamp(int worldX, int worldY, float depth); public float read(int worldX, int worldY); public void moveTo(int newOriginX, int newOriginY); public boolean contains(int worldX, int worldY) }
public final class HeatHazeField { public HeatHazeField(float volumeNear, float volumeFar, float strengthPixels, float noiseScale); public double[] offsetAt(int px, int py, float sceneDepth, double time); public static double valueNoise(double x, double y) }
public final class Ps1RetroMode { public void setGlobalEnabled(boolean enabled); public void setMaterialOverride(String materialId, Boolean enabled); public boolean isEnabledFor(String materialId); public double snapCoordinate(String materialId, double value, double step); public double interpolateUv(String materialId, double uv0, double w0, double uv1, double w1, double t) }
public final class HologramDissolve { public HologramDissolve(double progress); public void setProgress(double progress); public boolean isVisible(double heightFraction); public double edgeGlow(double heightFraction); public static double fresnelRim(double nDotV, double power); public static double scanline(double heightFraction, double time, double frequency) }
public final class InteriorMapping { public enum Face { BACK_WALL, CEILING, FLOOR, LEFT_WALL, RIGHT_WALL }; public record Hit(Face face, double u, double v, double depth); public static Hit trace(double u, double v, double dirX, double dirY, double dirZ, double roomDepth) }
public final class SkyCelestial { public record AltAz(double altitudeDeg, double azimuthDeg); public static double julianDate(int year, int month, int day, int hour, int minute); public static double localSiderealDeg(double jd, double longitudeDeg); public static AltAz toHorizontal(double raDeg, double decDeg, double latDeg, double lstDeg); public static AltAz polaris(double latDeg, double lonDeg, double jd); public static double moonIllumination(double jd) }
public final class LightShaftOccluder { public record Bundle(int startX, int endX); public static List<Bundle> shaftBundles(float[] alphaRow, float threshold); public static boolean[] blockedColumns(float[] alphaRow, float threshold) }
public record StereoSbsExport(double interpupillaryDistance, double convergenceDistance) { public double eyeOffset(boolean right); public double projectX(double worldX, double worldZ, double focal, boolean right); public double disparity(double worldX, double worldZ, double focal); public static int[] sideBySide(int[] left, int[] right, int width, int height) }
public final class CameraShakePresets { public enum Preset { EARTHQUAKE, TRAIN_RUMBLE, HEARTBEAT }; public CameraShakePresets(double intensity); public void setIntensity(double intensity); public ScreenShake create(Preset preset) }
public final class AerialPerspectiveTinter { public static int tint(int argb, double depth, double farDepth, int horizonArgb, double contrastCompression) }
public final class WaypointEdgeClamp { public record Placement(double x, double y, boolean onScreen, boolean behindCamera, String heightArrow); public static Placement place(double clipX, double clipY, double clipW, double screenWidth, double screenHeight, double margin, double heightDelta) }
```
Hinweise: Der Ring-Puffer (`#1767`) bildet den `R16F`-Puffer ohne GPU-Textur ab; Vertex-Displacement und Shader-Abdunkelung fehlen.
`#1765` ist bis zur Verdrahtung in `CinematicLetterboxController` nur ein Modell. `#1772` hat keine Sternbilder und keine Milchstraße.
`#1774` erzeugt keinen GIF-Export. `#1777` ist noch nicht im HUD verdrahtet (`CompassBarWidget` bleibt unverändert).

### Kapitel 4, Paket graphics, Agent A8 (#1778–#1800, ohne #1799, #1802)

Reine CPU-Kerne ohne GL-Pipeline. Die Ziele sind nur teilweise verdrahtet; Details in `ZIELE.md`-Status und im Bericht.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `ExposureMonitor` | `final class` | Falschfarben-Belichtung, 101-Klassen-IRE-Histogramm und Clipping strikt über `1.0` (`#1778`). Kein Overlay. |
| `MeasureTape3D` | `final class` | Messband und Winkelmesser über OBB-Raycast auf orientierte Quader (`#1779`). Kein Viewport-Overlay. |
| `TexelDensityChecker` | `final class` | Texel-Dichte `sqrt(uvArea * pixels / worldArea)` mit Grenzen 128 und 1024 px/m (`#1780`). Keine Material-Verdrahtung. |
| `PhotoModeController` | `final class` | Fotomodus über die echte `GameClock` (`#1781`). Kein Export-Aufruf, kein Kamera-Wiring. |
| `BookPageCurl3D` | `final class` | Isometrische Buchseiten-Biegung, Bogenlänge gleich Seitenbreite (`#1782`). Ohne GLSL-Shader. |
| `RippleRingField` | `final class` | Ringe mit linearem Radius und `(1-t/T)^2`-Stärke, Gradientensumme, umlaufende Distanz (`#1783`). Ohne Normalmap-Anbindung. |
| `RoofOcclusionMap` | `final class` | Dachhöhenkarte mit NEAREST-Abfrage für Partikel-Verwerfung (`#1794`). Ohne GPU-Textur. |
| `ObliqueNearPlane` | `final class` | Lengyel-Schräge Nahebene für Portale (`#1795`). Nur die dritte Projektionszeile ändert sich. |
| `DichromacySimulation` | `final class` | Protanopie, Deuteranopie und Tritanopie nach Machado 2009 im linearen RGB (`#1796`). Keine Brettel-Halbebenen. |
| `LensDropController` | `final class` | Linsentropfen mit Spawn-Sperre unter Dach und 2-s-Ausblendung (`#1797`). Ohne Shader. |
| `ShadowCatcherAlpha` | `final class` | Schatten-Catcher-Alpha, endlicher AO-Radius (`#1798`). Ohne Renderpass. |
| `CameraAnimationGltf` | `final class` | glTF-Kamera-Export und Import mit Elternknoten-Auswertung (`#1800`). Kein animiertes FOV. |

```java
public final class ExposureMonitor { public static final float CLIP_LEVEL = 1.0f; public static final int CLIP_ARGB = 0xFFFF1F1F; public static int falseColor(float linearLuminance); public static int[] histogram(float[] luminance); public static int clippedCount(float[] luminance) }
public final class MeasureTape3D { public record Box(Vec3 center, Vec3 axisX, Vec3 axisY, Vec3 axisZ, Vec3 halfExtents); public record Ray(Vec3 origin, Vec3 direction); public record Hit(Box box, double distance, Vec3 point, Vec3 normal); public static Optional<Hit> raycast(Ray ray, Box box); public static Optional<Hit> nearestHit(Ray ray, List<Box> boxes); public static double distance(Vec3 a, Vec3 b); public static double angleDegrees(Vec3 a, Vec3 vertex, Vec3 c); public static double inclinationDegrees(Vec3 from, Vec3 to) }
public final class TexelDensityChecker { public static double density(double uvArea, double texturePixels, double worldArea); public static double triangleDensity(Vec3[] positions, double[] uv, Vec3 scale, int textureWidth, int textureHeight); public static Verdict classify(double pixelsPerMeter); public static int colorFor(double pixelsPerMeter) }
public final class PhotoModeController { public PhotoModeController(GameClock clock); public void enter(); public void exit(); public void orbit(double yawDelta, double pitchDelta); public void zoom(double delta); public void setFStop(double value); public double[] orbitOffset(); public static double[] thirdsGrid(int width, int height); public static CaptureRequest captureRequest(int renderWidth, int renderHeight) }
public final class BookPageCurl3D { public static Vec3 bend(double arcFromSpine, double y, double pageWidth, double t); public static double arcLength(double pageWidth, double t, double y, int samples) }
public final class RippleRingField { public RippleRingField(double speed, double lifetime, double ringWidth, double amplitude, double tilePeriod); public double radius(Ring ring, double time); public double normalStrength(Ring ring, double time); public List<Ring> pruned(List<Ring> rings, double time); public double[] gradient(double x, double y, double time, List<Ring> rings); public double height(double x, double y, double time, List<Ring> rings) }
public final class RoofOcclusionMap { public RoofOcclusionMap(int width, int height, double originX, double originZ, double cellSize); public void setRoof(int cx, int cz, float yRoof); public float roofYAt(double x, double z); public boolean discardParticle(double x, double y, double z); public boolean covered(double x, double y, double z) }
public final class ObliqueNearPlane { public static Matrix4f apply(Matrix4f projection, Vector4f clipPlane) }
public final class DichromacySimulation { public enum Type { NONE, PROTANOPIA, DEUTERANOPIA, TRITANOPIA }; public static int simulate(int argb, Type type); public static double[] simulateLinear(double r, double g, double b, Type type) }
public final class LensDropController { public static final double FADE_SECONDS = 2.0; public LensDropController(RoofOcclusionMap roof); public void updateCamera(double time, double camX, double camY, double camZ); public boolean trySpawn(double time, double u, double v); public double opacity(double time); public double totalOpacity(double time); public int dropCount() }
public final class ShadowCatcherAlpha { public static float shadowAlpha(float light, float occlusion, float strength); public static float ambientOcclusion(double distance, double radius); public static float straightChannel(float premultiplied, float alpha) }
public final class CameraAnimationGltf { public record Key(double time, Vec3 position, Vec3 forward); public record Track(double yfovRadians, List<Key> keys); public static String export(double yfovRadians, List<Key> keys); public static void write(Path file, double yfovRadians, List<Key> keys) throws IOException; public static Track read(Path file) throws IOException }
```

### Roadmap-Ziele Graphics-Paket Kapitel 4, Agent A9 (#1809, #1815)

```java
public final class SphericalHarmonicsL2 { public static final int COEFFICIENTS = 9; public static SphericalHarmonicsL2 project(SkyFunction sky, int samples); public double[] irradiance(double nx, double ny, double nz); public interface SkyFunction { void radiance(double x, double y, double z, double[] rgbOut); } }
public final class RelightOptimizer { public static final int MAX_ITERATIONS = 200; public static final double TARGET_RELATIVE_ERROR = 0.05; public RelightOptimizer(double[][] basis, double[] target, double[] initialIntensities, double learningRate); public static double[][] basisFor(double[][] points, double[][] normals, double[][] lights); public static double safeLearningRate(double[][] basis); public double relativeError(); public Result optimize(); public record Result(double[] intensities, double relativeError, int iterations, boolean converged) {} }
```
Hinweise: Beide Typen sind reine CPU-Logik ohne GPU-Anbindung. `RelightOptimizer` nutzt Lambert mit quadratischem Abstandsabfall und vorberechnete Basiswerte.

### Kapitel 5, A12 (Restliche P4)

- Für den Atlas-Profiler: `TextureManager.getEvictionCount/getEvictedBytes/cachedTextures`,
  `FontManager.cachedAtlases`, `FontAtlas.glyphRects`, `DynamicTextureAtlas.regions`.
