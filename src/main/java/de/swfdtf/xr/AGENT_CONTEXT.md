# Package `de.swfdtf.xr` — AGENT_CONTEXT

## Zweck des Pakets
XR-Schicht von KAGAYAKI (P0-Welle 26, `#6023`, `#6024`):

- **OpenXR-Sitzungsverwaltung (`#6023`)**: `XrSession` verwaltet Instanz, System, Sitzung und eine Stereo-Swapchain
  (Array-Textur, eine Ebene je Auge) über die SPI `XrRuntime` und treibt den OpenXR-Sitzungszustandsautomaten
  (`XrSessionState`: `IDLE` → `READY` → `SYNCHRONIZED` → `VISIBLE` → `FOCUSED` → … → `STOPPING` → `IDLE` →
  `EXITING`, Sonderfall `LOSS_PENDING`) als `core.FrameDriver.FrameCallback`: pro Frame zuerst alle Ereignisse
  (`READY` → `beginSession`, `STOPPING` → `endSession`, `EXITING`/`LOSS_PENDING` → Abbau aller Handles und Ende des
  Treibers), dann `waitFrame` → `beginFrame` → (nur sichtbar: `locateViews`, Swapchain-Bild, `XrFrameRenderer`) →
  `endFrame`. `SimulatedXrRuntime` ist die headless Referenz-Laufzeit (90 Hz, 64 mm IPD, asymmetrisches FOV), die
  jede Verletzung der OpenXR-Aufrufreihenfolge als `XrException` mit `XrResult`-Code meldet und zählt.
- **Stereo-Renderpfad (`#6024`)**: `StereoRenderer` rendert beide Augen in einem Durchgang über `OVR_multiview2`
  (`StereoMode.MULTIVIEW`) bzw. Layered-Rendering (`LAYERED`, instanziert, `gl_Layer = gl_InstanceID % 2`) mit
  getrennten Projektionsmatrizen je Auge (`projectionFromFov` nach OpenXR `XrMatrix4x4f_CreateProjectionFov`,
  `viewFromPose`); Rückfall `PER_EYE` verdoppelt die Draw-Calls. Grafik über die SPI `StereoRenderBackend`;
  `HeadlessStereoBackend` zählt Draw-Calls und führt die Vertex-Stufe je Pfad auf der CPU aus.
- **Referenzräume (`#6028`)**: `XrSpaces` (`STAGE`/`LOCAL`/`VIEW`); die Neuzentrierung ändert nur die Abbildung
  Szene↔Tracking (Gierwinkel, Bodenposition), nie den Szenenzustand.
- **Kinomodus (`#6029`)**: `XrTheaterMode`/`XrTheaterPass` zeigen das fertige 2D-Bild auf einer gekrümmten Leinwand.
  Nicht in die Anwendung eingebaut, nicht im echten Headset geprüft.
- **Textbox (`#6030`)**: `XrWorldTextbox` bemisst die Versalhöhe (0,7 Geviert) für beide Augen bis in die Ecken.
- **Komfort (`#6031`)**: `XrComfort` (Vignette, Ruckdrehung, Bewegungsreduktion, Horizont) und `XrComfortPass`.
- **Strahlauswahl (`#6032`)**: `XrRayMenu` mit `XrMenuTarget`; `XrChoiceMenuTarget` bindet `ui.ChoiceMenuScreen`.
- **Foveation (`#6033`)**: `XrFoveationPass` als Multi-Resolution-Rückfall; kein `XR_FB_foveation`-Pfad.
- **Passthrough-Simulator (`#6034`)**: `XrPassthroughSimulator` setzt Figur- und Textbox-Ebenen (`XrPassthroughLayer`,
  ARGB) per Porter-Duff-„over“ über ein simuliertes Kamerabild; die Überlagerung ist ohne Ebene transparent
  (Alpha 0). Reine Software, kein GL, keine Kamera, keine OpenXR-Umgebungsmischung, nicht in das Studio eingebaut.

Kein natives OpenXR-Binding (LWJGL `lwjgl-openxr` ist keine Abhängigkeit) und kein GL-Backend für Multiview:
beides gehört hinter `XrRuntime` bzw. `StereoRenderBackend`. Nicht in `EngineApplication` verdrahtet. Nicht
thread-sicher; alles läuft auf dem Frame-Thread.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`FrameDriver`) in `XrSession`.
- `de.swfdtf.math` (`Rect2f`) in `XrMenuTarget`, `XrChoiceMenuTarget`, `XrRayMenu`.
- `de.swfdtf.ui` (`ChoiceMenuScreen`, `TextButton`) in `XrChoiceMenuTarget`.
- Externe Bibliotheken: JOML, LWJGL-OpenGL (GL-Durchgänge); beide bereits Projektabhängigkeiten.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `XrSessionState` | `enum` | OpenXR-Sitzungszustände mit `shouldRender()` und `frameLoopActive()` (`#6023`). |
| `XrException` | `final class` | Laufzeitfehler mit `XrResult`-Code (`result()`) (`#6023`). |
| `XrRuntime` | `interface` | SPI auf die OpenXR-Kernfunktionen (Instanz, System, Sitzung, Ereignisse, Frames, Views, Swapchains) (`#6023`). |
| `SimulatedXrRuntime` | `final class` | Headless Referenz-Laufzeit mit OpenXR-Zustandsautomat, Aufrufreihenfolge-Prüfung und simuliertem Sitzungsverlust (`#6023`). |
| `XrSession` | `final class` | Sitzungsverwaltung als `FrameDriver.FrameCallback` (`open`, `run`, `requestExit`, Zustandsverlauf) (`#6023`). |
| `XrFrameRenderer` | `@FunctionalInterface` | Rendert einen Frame für die gelieferten Augen-Ansichten in das Swapchain-Bild (`#6023`). |
| `XrSystemInfo` | `record` | HMD-Eigenschaften (System-ID, Name, Anzahl Ansichten, empfohlene Auflösung) (`#6023`). |
| `XrFrameState` | `record` | Ergebnis von `waitFrame` (Anzeigezeitpunkt, `shouldRender`) (`#6023`). |
| `XrView` | `record` | Augen-Ansicht (Pose + Sichtfeld) (`#6023`, `#6024`). |
| `XrPose` | `record` | Position + Quaternion (`IDENTITY`, `at`) (`#6024`). |
| `XrFov` | `record` | Asymmetrisches Sichtfeld in Radiant (`#6024`). |
| `StereoMode` | `enum` | `MONO`, `MULTIVIEW`, `LAYERED`, `PER_EYE` (`#6024`). |
| `StereoMesh` | `record` | Geometrie (ID + xyz-Positionen) (`#6024`). |
| `StereoFrameStats` | `record` | Draw-Calls, Durchgänge, Ansichten eines Frames (`#6024`). |
| `StereoRenderBackend` | `interface` | Grafik-SPI (Durchgang, Ebene, View-Projection-Uniforms, Draw-Call) (`#6024`). |
| `HeadlessStereoBackend` | `final class` | Headless Referenz-Backend: zählt Draw-Calls, CPU-Vertex-Stufe je Pfad, NDC je Ebene (`#6024`). |
| `StereoRenderer` | `final class` | Stereo-Renderpfad mit Pfadwahl/Rückfall und Matrix-Hilfen (`#6024`). |
| `XrReferenceSpace` | `enum` | `STAGE`, `LOCAL`, `VIEW` (`#6028`). |
| `XrSpaces` | `final class` | Referenzräume, Neuzentrierung, Szenen-Ansichten (`#6028`). |
| `XrTheaterMode` | `final class` | Geometrie und Schriftwinkel der gekrümmten Leinwand (`#6029`). |
| `XrTheaterPass` | `final class` | GL: 2D-Bild übernehmen und je Auge auf die Leinwand zeichnen (`#6029`). |
| `XrReadingRules` | `record` | Mindestwinkel und Abstandsbereich (`#6030`). |
| `XrTextboxLayout` | `record` | Pose, Größe, Schriftgröße, Abstand (`#6030`). |
| `XrWorldTextbox` | `final class` | Weltverankerte, zum Kopf gerichtete Textbox (`#6030`). |
| `XrComfortSettings` | `record` | Komforteinstellungen (`#6031`). |
| `XrComfortFrame` | `record` | Wirksames Kamera-Rig und Vignettenöffnung (`#6031`). |
| `XrComfort` | `final class` | Komfortlogik je Frame und Horizontlinie (`#6031`). |
| `XrComfortPass` | `final class` | GL: Vignette und Horizontlinie (`#6031`). |
| `XrGlPrograms` | `final class` | Paketintern: Shader übersetzen (`#6029`, `#6031`). |
| `XrMenuTarget` | `interface` | Per Strahl bedienbare Menüfläche (`#6032`). |
| `XrChoiceMenuTarget` | `final class` | Adapter für `ui.ChoiceMenuScreen` (`#6032`). |
| `XrRayMenu` | `final class` | Strahltreffer, Hervorhebung, Bestätigung per Taste oder Verweilen (`#6032`). |
| `XrFoveationPass` | `final class` | GL: feste/blickgeführte Foveation (`#6033`). |
| `XrPassthroughLayer` | `record` | ARGB-Ebene (Figur oder Textbox) mit Position auf der Bildfläche (`#6034`). |
| `XrPassthroughSimulator` | `final class` | Software-Passthrough: Ebenen über ein Kamerabild blenden, transparente Überlagerung (`#6034`). |
| `XrDepthLayer` | `record` | Tiefengestaffelte 2D-Ebene (Tiefe, Größe, Versatz, `worldPose`) (`#6052`). |
| `XrDepthLayerStage` | `final class` | Tiefensortierte Bühne mit NDC-Projektion und Parallaxe-Messung (`#6052`). |
| `XrHeadLockedSubtitles` | `final class` | Kopfgebundene Untertitel mit exponentieller Glättung, Winkelgeschwindigkeitslimit, Totzone und waagerechtem Horizont (`#6055`). |
| `XrPlayProfile` | `enum` | Nutzungsprofile `SEATED`, `STANDING`, `ROOM_SCALE` mit Augenhöhe, Abstand und Radius (`#6061`). |
| `XrPlayProfileLayout` (+ `Layout`) | `final class` / `record` | Berechnet Bühnenhöhe und Objektplatzierung passend zur Augenhöhe des Profils (`#6061`). |
| `XrSceneComfortAnalyzer` (+ `Severity`, `CameraKeyframe`, `EffectSample`, `ComfortWarning`, `ComfortReport`) | `final class` / `enum` / `record`s | Bewertet Kamerafahrten und Effekte auf Rotation, Roll, Beschleunigung und starke Effekte (`#6062`). |
| `XrSpatialAnchor` | `record` | Persistenter räumlicher Anker (ID, Pose, Raumkennung, Zeitpunkt) (`#6063`). |
| `XrSpatialAnchorStore` | `final class` | Atomarer JSON-Speicher für räumliche Anker über Neustarts hinweg (`#6063`). |
| `XrRoomPlane` (+ `Kind`) | `record` / `enum` | Erkannte ebene Raumfläche (Boden, Tisch, Wand, Decke) mit Standflächenprüfung (`#6064`). |
| `XrSurfacePlacer` | `final class` | Platziert Figuren/Requisiten auf Boden oder Tisch mit Ausrichtung zum Betrachter (`#6064`). |
| `XrWristMenu` (+ `Action`, `State`) | `final class` / `record`s | Handgelenk-Panel mit Hysterese, weichem Ein-/Ausblenden, Schnellmenü und Lesefortschritt (`#6066`). |

## Öffentliche API-Signaturen

### `XrRuntime` / `SimulatedXrRuntime`
```java
public interface XrRuntime {
    List<String> supportedExtensions(); long createInstance(String applicationName, List<String> extensions)
    XrSystemInfo getSystem(long instance); long createSession(long instance, long systemId)
    Optional<XrSessionState> pollEvent(long session)
    void beginSession(long session); void endSession(long session); void requestExitSession(long session)
    XrFrameState waitFrame(long session); void beginFrame(long session)
    void endFrame(long session, long displayTimeNanos, int layerCount)
    List<XrView> locateViews(long session, long displayTimeNanos)
    long createSwapchain(long session, int width, int height, int arraySize)
    int acquireSwapchainImage(long swapchain); void releaseSwapchainImage(long swapchain)
    void destroySwapchain(long swapchain); void destroySession(long session); void destroyInstance(long instance)
}
public final class SimulatedXrRuntime implements XrRuntime {   // FRAME_PERIOD_NANOS, IPD
    public void scheduleSessionLoss(int afterFrames)
    public int errorCount(); long frameCount(); boolean hasLiveHandles()
}
```

### `XrSession` / `XrFrameRenderer`
```java
public final class XrSession implements FrameDriver.FrameCallback, AutoCloseable {   // GL_EXTENSION
    public XrSession(XrRuntime runtime, String applicationName, XrFrameRenderer renderer)
    public void open(); void run(FrameDriver driver); boolean onFrame(long timestampNanos)
    public void requestExit(); void close()
    public XrSessionState state(); List<XrSessionState> stateHistory(); XrSystemInfo system()
    public long renderedFrames(); long submittedFrames(); boolean lost(); boolean ended()
}
public interface XrFrameRenderer { void render(long frameIndex, List<XrView> views, int swapchainImage); }
```

### `XrSessionState` / `XrException` / Datentypen
```java
public enum XrSessionState { UNKNOWN, IDLE, READY, SYNCHRONIZED, VISIBLE, FOCUSED, STOPPING, LOSS_PENDING, EXITING;
    boolean shouldRender(); boolean frameLoopActive() }
public XrException(String result, String message); String result()
public record XrSystemInfo(long systemId, String name, int viewCount, int recommendedWidth, int recommendedHeight)
public record XrFrameState(long predictedDisplayTimeNanos, boolean shouldRender)
public record XrView(XrPose pose, XrFov fov)
public record XrPose(float px, float py, float pz, float qx, float qy, float qz, float qw)   // IDENTITY, at(x,y,z)
public record XrFov(float angleLeft, float angleRight, float angleUp, float angleDown)
```

### `StereoRenderer` / `StereoRenderBackend` / `HeadlessStereoBackend`
```java
public final class StereoRenderer {
    public StereoRenderer(StereoRenderBackend backend, StereoMode preferred)   // MULTIVIEW → LAYERED → PER_EYE
    public StereoMode mode()
    public StereoFrameStats renderMono(List<StereoMesh> meshes, float[] viewProjection)
    public StereoFrameStats renderStereo(List<StereoMesh> meshes, List<XrView> views, float near, float far)
    public static float[] projectionFromFov(XrFov fov, float near, float far)
    public static float[] viewFromPose(XrPose pose)
    public static float[] multiply(float[] a, float[] b)
}
public interface StereoRenderBackend {
    boolean supportsMultiview(); boolean supportsLayered()
    void beginPass(int layerCount, int viewCount, StereoMode mode); void setActiveLayer(int layer)
    void setViewProjections(float[][] viewProjections); void draw(StereoMesh mesh, int instanceCount); void endPass()
}
public HeadlessStereoBackend(boolean multiview, boolean layered)
public List<float[]> layerVertices(int layer); long drawCalls(); long passes()
public enum StereoMode { MONO, MULTIVIEW, LAYERED, PER_EYE }
public record StereoMesh(int id, float[] positions)                 // vertexCount()
public record StereoFrameStats(StereoMode mode, int drawCalls, int passes, int viewCount)
```

### Referenzräume, Textbox, Komfort (#6028, #6030, #6031)
```java
public XrSpaces(float stageDistance, float eyeHeight); void recenter(XrPose headInStage)
    XrPose locate(XrPose poseInStage, XrPose headInStage, XrReferenceSpace space)
    XrPose toScene(XrPose poseInStage); List<XrView> toScene(List<XrView> stageViews)
public void SimulatedXrRuntime.setHeadPose(XrPose pose)
public XrWorldTextbox(XrReadingRules rules, XrPose anchor, float widthEm, float heightEm)
    XrTextboxLayout layout(XrPose head)
public XrComfort(XrComfortSettings settings)
    XrComfortFrame update(XrPose rig, Vector3f shake, float turnStick, float seconds)
    static float[] horizonLine(XrPose eye)
public XrComfortPass(); void render(XrFov fov, float apertureDegrees, float[] horizon)
```

### Kinomodus, Strahlauswahl, Foveation (#6029, #6032, #6033)
```java
public XrTheaterMode(int sourceWidth, int sourceHeight, float radius, float arcDegrees)
    Vector3f pointAt(float x, float y); float[] vertices(); double capAngleDegrees(float fontPixels)
public XrTheaterPass(XrTheaterMode mode); void capture(int width, int height); void render(XrView eye)
public XrRayMenu(XrPose panel, float widthMeters, XrMenuTarget target, double dwellSeconds)
    int update(XrPose aim, boolean confirm, double seconds); int hovered()
public XrChoiceMenuTarget(ChoiceMenuScreen screen, float width, float height)
public XrFoveationPass(int width, int height, float foveaFraction, float peripheryScale)
    void render(Runnable scene, int targetFramebuffer, float gazeU, float gazeV)
    int[] foveaRect(float gazeU, float gazeV)
```

## Architektur-Hinweise
- **Belege**: `XrSessionTest` (Testszene über `BlockingLoopFrameDriver`/`HostCallbackFrameDriver` durchläuft alle
  regulären Zustände bzw. `LOSS_PENDING` ohne OpenXR-Fehler, alle Handles abgebaut); `StereoRendererTest`
  (XR-Modus über `XrSession` mit 250 Meshes: 250 Draw-Calls/Frame wie Mono, also +0 % < 10 %; Layered gleich,
  Per-Eye doppelt; Multiview/Layered liefern je Auge dieselben NDC wie die Per-Eye-Referenz, Stereo-Disparität).
- **Offen**: natives OpenXR über LWJGL, Prüfung gegen eine echte OpenXR-Laufzeit/einen Hersteller-Simulator und ein
  GL-Backend mit `glFramebufferTextureMultiviewOVR`/Layered-FBO sind nicht umgesetzt (keine neue Abhängigkeit,
  headless keine GPU).

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
