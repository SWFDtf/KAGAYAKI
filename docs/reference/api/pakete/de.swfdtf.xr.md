# `de.swfdtf.xr`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `HeadlessStereoBackend`

```text
final class HeadlessStereoBackend implements StereoRenderBackend
```

Headless Referenz für `StereoRenderBackend` (`#6024`). Zählt Draw-Calls und Durchgänge und führt die Vertex-Stufe auf der CPU aus, wie es der jeweilige Pfad auf der GPU täte: Multiview transformiert jeden Vertex einmal je Ansicht mit der Matrix `gl_ViewID_OVR`, Layered nutzt Instanz `i` für Ebene `i % 2`, Per-Eye die gerade aktive Ebene. Die normalisierten Gerätekoordinaten je Ebene sind über `layerVertices(int)` prüfbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadlessStereoBackend(boolean multiview, boolean layered)` | Erzeugt das Backend. | `multiview`: simulierte Unterstützung für `OVR_multiview2`<br>`layered`: simulierte Unterstützung für Layered-Rendering | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean supportsMultiview()` | – | – | – | – |
| `boolean supportsLayered()` | – | – | – | – |
| `void beginPass(int layerCount, int views, StereoMode passMode)` | – | `layerCount`<br>`views`<br>`passMode` | – | – |
| `void setActiveLayer(int layer)` | – | `layer` | – | – |
| `void setViewProjections(float[][] matrices)` | – | `matrices` | – | – |
| `void draw(StereoMesh mesh, int instanceCount)` | – | `mesh`<br>`instanceCount` | – | – |
| `void endPass()` | – | – | – | – |
| `List<float[]> layerVertices(int layer)` | Normalisierte Gerätekoordinaten aller Vertices einer Ebene im letzten Durchgang. | `layer`: Ebene | NDC-Tripel | – |
| `long drawCalls()` | Gesamtzahl ausgelöster Draw-Calls. | – | Zähler | – |
| `long passes()` | Gesamtzahl Durchgänge. | – | Zähler | – |

## `SimulatedXrRuntime`

```text
final class SimulatedXrRuntime implements XrRuntime
```

Headless Referenz-Laufzeit für `XrRuntime` (`#6023`), angelehnt an XR-Simulatoren. Bildet den OpenXR-Sitzungszustandsautomaten nach: nach `createSession` meldet sie `IDLE` und `READY`; nach `beginSession` steigt sie bei aufeinanderfolgenden `waitFrame`-Aufrufen über `SYNCHRONIZED` und `VISIBLE` auf `FOCUSED`; `requestExitSession` führt über `VISIBLE`/`SYNCHRONIZED` nach `STOPPING`; `endSession` meldet `IDLE` und `EXITING`. `scheduleSessionLoss(int)` simuliert `LOSS_PENDING`. Jede Verletzung der OpenXR-Aufrufreihenfolge wird als `XrException` mit passendem `XrResult` gemeldet und in `errorCount()` gezählt. Ein Gerät mit 90 Hz, 64 mm Augenabstand und asymmetrischem Sichtfeld.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAME_PERIOD_NANOS` | `long` | `11111111` | Frame-Periode des simulierten HMD (90 Hz). |
| `IPD` | `float` | `0.064` | Simulierter Augenabstand in Metern. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedXrRuntime()` | Erzeugt eine Laufzeit ohne Instanz und Sitzung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> supportedExtensions()` | – | – | – | – |
| `long createInstance(String applicationName, List<String> extensions)` | – | `applicationName`<br>`extensions` | – | – |
| `XrSystemInfo getSystem(long instanceHandle)` | – | `instanceHandle` | – | – |
| `long createSession(long instanceHandle, long systemId)` | – | `instanceHandle`<br>`systemId` | – | – |
| `Optional<XrSessionState> pollEvent(long sessionHandle)` | – | `sessionHandle` | – | – |
| `void beginSession(long sessionHandle)` | – | `sessionHandle` | – | – |
| `void endSession(long sessionHandle)` | – | `sessionHandle` | – | – |
| `void requestExitSession(long sessionHandle)` | – | `sessionHandle` | – | – |
| `XrFrameState waitFrame(long sessionHandle)` | – | `sessionHandle` | – | – |
| `void beginFrame(long sessionHandle)` | – | `sessionHandle` | – | – |
| `void endFrame(long sessionHandle, long displayTimeNanos, int layerCount)` | – | `sessionHandle`<br>`displayTimeNanos`<br>`layerCount` | – | – |
| `List<XrView> locateViews(long sessionHandle, long displayTimeNanos)` | – | `sessionHandle`<br>`displayTimeNanos` | – | – |
| `void setHeadPose(XrPose pose)` | Setzt eine feste Kopfpose im `STAGE`-Raum (`#6028`); ohne Aufruf steht der Kopf bei 1,6 m. | `pose`: Kopfpose oder `null` für das Standardverhalten | – | – |
| `long createSwapchain(long sessionHandle, int width, int height, int arraySize)` | – | `sessionHandle`<br>`width`<br>`height`<br>`arraySize` | – | – |
| `int acquireSwapchainImage(long swapchain)` | – | `swapchain` | – | – |
| `void releaseSwapchainImage(long swapchain)` | – | `swapchain` | – | – |
| `void destroySwapchain(long swapchain)` | – | `swapchain` | – | – |
| `void destroySession(long sessionHandle)` | – | `sessionHandle` | – | – |
| `void destroyInstance(long instanceHandle)` | – | `instanceHandle` | – | – |
| `void scheduleSessionLoss(int afterFrames)` | Simuliert einen Sitzungsverlust (`LOSS_PENDING`) nach einer Anzahl Frames. | `afterFrames`: Frames bis zum Verlust | – | – |
| `int errorCount()` | Anzahl gemeldeter OpenXR-Fehler. | – | Fehlerzähler | – |
| `long frameCount()` | Anzahl bisheriger `waitFrame`-Aufrufe. | – | Frames | – |
| `boolean hasLiveHandles()` | Gibt an, ob noch Instanz oder Sitzung existieren. | – | `true` bei offenen Handles | – |

## `StereoFrameStats`

```text
final record StereoFrameStats
```

Kennzahlen eines vom `StereoRenderer` gerenderten Frames (`#6024`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `StereoMode` | verwendeter Pfad |
| `drawCalls` | `int` | ausgelöste Draw-Calls |
| `passes` | `int` | Renderdurchgänge (Framebuffer-Bindungen) |
| `viewCount` | `int` | Anzahl Ansichten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StereoFrameStats(StereoMode mode, int drawCalls, int passes, int viewCount)` | – | `mode`<br>`drawCalls`<br>`passes`<br>`viewCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StereoMode mode()` | – | – | – | – |
| `int drawCalls()` | – | – | – | – |
| `int passes()` | – | – | – | – |
| `int viewCount()` | – | – | – | – |

## `StereoMesh`

```text
final record StereoMesh
```

Zu rendernde Geometrie für den `StereoRenderer` (`#6024`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Mesh-ID (z. B. VAO-Handle) |
| `positions` | `float[]` | Weltpositionen als `x, y, z`-Tripel (wird nicht kopiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StereoMesh(int id, float[] positions)` | Prüft die Komponenten. | `id`: Mesh-ID<br>`positions`: Positionen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int vertexCount()` | Anzahl Vertices. | – | Vertex-Anzahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `float[] positions()` | – | – | – | – |

## `StereoMode`

```text
final enum StereoMode
```

Stereo-Renderpfade des `StereoRenderer` (`#6024`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MONO` | Ein Auge, eine Ansicht (Referenz für Draw-Call-Vergleiche). |
| `MULTIVIEW` | `OVR_multiview2`: ein Draw-Call rendert beide Ebenen, Matrixwahl über `gl_ViewID_OVR`. |
| `LAYERED` | Layered-Rendering: ein instanzierter Draw-Call, `gl_Layer = gl_InstanceID % 2`. |
| `PER_EYE` | Naiver Rückfall: jedes Auge einzeln (doppelte Draw-Calls). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StereoMode[] values()` | – | – | – | – |
| `static StereoMode valueOf(String name)` | – | `name` | – | – |

## `StereoRenderBackend`

```text
interface StereoRenderBackend
```

Grafik-SPI des `StereoRenderer` (`#6024`). Ein GL-Backend bildet `beginPass(int, int, StereoMode)` auf ein Framebuffer-Objekt mit `glFramebufferTextureMultiviewOVR` (Multiview) bzw. eine Array-Textur mit `glFramebufferTexture` (Layered) ab, `setViewProjections(float[][])` auf einen Uniform-Puffer und `draw(StereoMesh, int)` auf `glDrawArraysInstanced`. `HeadlessStereoBackend` ist die headless Referenz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean supportsMultiview()` | Unterstützt das Backend `OVR_multiview2`? | – | `true`, wenn Multiview verfügbar ist | – |
| `boolean supportsLayered()` | Unterstützt das Backend Layered-Rendering (`gl_Layer` im Vertex-Shader)? | – | `true`, wenn Layered verfügbar ist | – |
| `void beginPass(int layerCount, int viewCount, StereoMode mode)` | Bindet das Ziel und löscht es. | `layerCount`: Ebenen des Ziels (1 = Mono, 2 = Stereo-Array)<br>`viewCount`: gleichzeitig gerenderte Ansichten (Multiview-/Layered-Breite)<br>`mode`: Renderpfad | – | – |
| `void setActiveLayer(int layer)` | Wählt beim `StereoMode#PER_EYE`-Pfad die Zielebene. | `layer`: Ebene | – | – |
| `void setViewProjections(float[][] viewProjections)` | Lädt die View-Projection-Matrizen (spaltenweise, je 16 Werte) in den Uniform-Puffer. | `viewProjections`: eine Matrix je Ansicht | – | – |
| `void draw(StereoMesh mesh, int instanceCount)` | Löst einen Draw-Call aus. | `mesh`: Geometrie<br>`instanceCount`: Instanzen (Layered: 2 je Objekt) | – | – |
| `void endPass()` | Schließt den Durchgang ab. | – | – | – |

## `StereoRenderer`

```text
final class StereoRenderer
```

Stereo-Renderpfad mit Multiview (`#6024`): rendert beide Augen in einem Durchgang über `OVR_multiview2` oder Layered-Rendering mit getrennten Projektionsmatrizen je Auge. Der bevorzugte Pfad fällt automatisch zurück: `StereoMode#MULTIVIEW` → `StereoMode#LAYERED` → `StereoMode#PER_EYE`. In den Ein-Durchgangs-Pfaden entspricht die Zahl der Draw-Calls der des Mono-Pfads; nur Per-Eye verdoppelt sie. Projektionen nach OpenXR `XrMatrix4x4f_CreateProjectionFov` (GL-Tiefenbereich −1..1), Matrizen spaltenweise.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StereoRenderer(StereoRenderBackend backend, StereoMode preferred)` | Erzeugt den Renderer. | `backend`: Grafik-Backend<br>`preferred`: bevorzugter Stereo-Pfad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StereoMode mode()` | Tatsächlich verwendeter Stereo-Pfad. | – | Pfad | – |
| `StereoFrameStats renderMono(List<StereoMesh> meshes, float[] viewProjection)` | Rendert die Szene für eine Ansicht (Desktop-/Mono-Referenz). | `meshes`: Szene<br>`viewProjection`: View-Projection-Matrix | Frame-Kennzahlen | – |
| `StereoFrameStats renderStereo(List<StereoMesh> meshes, List<XrView> views, float near, float far)` | Rendert die Szene für beide Augen. | `meshes`: Szene<br>`views`: Augen-Ansichten (genau zwei)<br>`near`: nahe Clip-Ebene<br>`far`: ferne Clip-Ebene | Frame-Kennzahlen | – |
| `static float[] projectionFromFov(XrFov fov, float near, float far)` | Projektionsmatrix aus einem asymmetrischen Sichtfeld (OpenXR, GL-Tiefenbereich −1..1). | `fov`: Sichtfeld<br>`near`: nahe Clip-Ebene (&gt; 0)<br>`far`: ferne Clip-Ebene (&gt; near) | spaltenweise 4×4-Matrix | – |
| `static float[] viewFromPose(XrPose pose)` | View-Matrix (Inverse der starren Augenpose). | `pose`: Augenpose | spaltenweise 4×4-Matrix | – |
| `static float[] multiply(float[] a, float[] b)` | Matrixprodukt `a · b` (spaltenweise). | `a`: linke Matrix<br>`b`: rechte Matrix | Produkt | – |

## `XrChoiceMenuTarget`

```text
final class XrChoiceMenuTarget implements XrMenuTarget
```

Bindet das unveränderte `ChoiceMenuScreen` an den Strahl (`#6032`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrChoiceMenuTarget(ChoiceMenuScreen screen, float width, float height)` | Erzeugt den Adapter. | `screen`: Auswahlmenü<br>`width`: logische Breite<br>`height`: logische Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Rect2f surface()` | – | – | – | – |
| `List<Rect2f> items()` | – | – | – | – |
| `void highlight(int index)` | – | `index` | – | – |
| `boolean activate(int index)` | – | `index` | – | – |

## `XrComfort`

```text
final class XrComfort
```

Wendet die `XrComfortSettings` auf die künstliche Kamera an (`#6031`). Die reale Kopfbewegung bleibt immer unverändert; beeinflusst wird nur das Kamera-Rig der Anwendung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OPEN_DEGREES` | `float` | `89.0` | Öffnungswinkel ohne Vignette (größer als jedes Augen-Sichtfeld). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrComfort(XrComfortSettings settings)` | Erzeugt die Komfortsteuerung. | `settings`: Einstellungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `XrComfortFrame update(XrPose rig, Vector3f shake, float turnStick, float seconds)` | Verarbeitet einen Frame. | `rig`: gewünschte Kamerapose der Anwendung<br>`shake`: zusätzlicher Wackel-/Wipp-Versatz (x, y, z) in Metern<br>`turnStick`: Drehachse des Sticks, `[-1, 1]`, positiv = rechts<br>`seconds`: Frame-Dauer (&gt; 0) | wirksame Kamera und Vignettenöffnung | – |
| `static float[] horizonLine(XrPose eye)` | Koeffizienten der Horizontlinie in Tangens-Koordinaten des Auges: `a·tx + b·ty + c = 0`. | `eye`: Orientierung des Auges in der Welt | `{a, b, c}` | – |

## `XrComfortFrame`

```text
final record XrComfortFrame
```

Wirkung der Komforteinstellungen in einem Frame (`#6031`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rig` | `XrPose` | wirksame Pose der künstlichen Kamera |
| `apertureDegrees` | `float` | sichtbarer halber Öffnungswinkel der Vignette (`XrComfort#OPEN_DEGREES` = offen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrComfortFrame(XrPose rig, float apertureDegrees)` | – | `rig`<br>`apertureDegrees` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `XrPose rig()` | – | – | – | – |
| `float apertureDegrees()` | – | – | – | – |

## `XrComfortPass`

```text
final class XrComfortPass implements AutoCloseable
```

GL-Durchgang für Bewegungsvignette und feste Horizontlinie (`#6031`), OpenGL 3.3 Core. Wird nach der Szene je Auge in das gebundene Ziel mit aktuellem Viewport gezeichnet. Verändert Programm, VAO und Blend-Zustand (danach ist Blending aus); Tiefen- und Cull-Test müssen nicht vorbereitet werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrComfortPass()` | Übersetzt das Programm im aktuellen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(XrFov fov, float apertureDegrees, float[] horizon)` | Zeichnet Vignette und Horizontlinie für ein Auge. | `fov`: Sichtfeld des Auges<br>`apertureDegrees`: sichtbarer halber Öffnungswinkel<br>`horizon`: Koeffizienten aus `XrComfort#horizonLine(XrPose)` oder `null` ohne Linie | – | – |
| `void close()` | – | – | – | – |

## `XrComfortSettings`

```text
final record XrComfortSettings
```

Komforteinstellungen für XR (`#6031`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vignette` | `boolean` | Bewegungsvignette aktiv |
| `vignetteHalfAngleDegrees` | `float` | sichtbarer halber Öffnungswinkel während Kamerabewegung, `[10, 60]` |
| `snapTurn` | `boolean` | Ruckdrehung statt fließender Drehung |
| `snapAngleDegrees` | `float` | Schrittweite der Ruckdrehung, `[5, 90]` |
| `motionReduction` | `boolean` | unterdrückt Kamerawackeln und Kopfwippen der künstlichen Kamera |
| `horizonLock` | `boolean` | künstliche Kamera kippt und rollt nicht, zusätzlich wird eine feste Horizontlinie gezeigt |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OFF` | `XrComfortSettings` | – | Alle Hilfen aus, Standardwerte 30° Vignette und 30° Drehschritt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrComfortSettings(boolean vignette, float vignetteHalfAngleDegrees, boolean snapTurn, float snapAngleDegrees, boolean motionReduction, boolean horizonLock)` | Prüft die Winkel. | `vignette`: Vignette<br>`vignetteHalfAngleDegrees`: Öffnungswinkel<br>`snapTurn`: Ruckdrehung<br>`snapAngleDegrees`: Drehschritt<br>`motionReduction`: Bewegungsreduktion<br>`horizonLock`: Horizont | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean vignette()` | – | – | – | – |
| `float vignetteHalfAngleDegrees()` | – | – | – | – |
| `boolean snapTurn()` | – | – | – | – |
| `float snapAngleDegrees()` | – | – | – | – |
| `boolean motionReduction()` | – | – | – | – |
| `boolean horizonLock()` | – | – | – | – |

## `XrDepthLayer`

```text
final record XrDepthLayer
```

2D-Figuren- oder Hintergrundebene für tiefengestaffelte Darstellung mit Parallaxe in XR (`#6052`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung der Ebene |
| `widthMeters` | `float` | Breite der Ebene in Metern (&gt; 0) |
| `heightMeters` | `float` | Höhe der Ebene in Metern (&gt; 0) |
| `depthMeters` | `float` | Tiefenabstand entlang der lokalen −Z-Achse in Metern (&gt; 0) |
| `offsetX` | `float` | horizontaler Versatz auf der Ebene in Metern |
| `offsetY` | `float` | vertikaler Versatz auf der Ebene in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrDepthLayer(String id, float widthMeters, float heightMeters, float depthMeters, float offsetX, float offsetY)` | Prüft die Ebenenparameter. | `id`: Kennung, nicht leer<br>`widthMeters`: Breite (&gt; 0)<br>`heightMeters`: Höhe (&gt; 0)<br>`depthMeters`: Tiefe (&gt; 0)<br>`offsetX`: X-Versatz (endlich)<br>`offsetY`: Y-Versatz (endlich) | `IllegalArgumentException`: bei ungültigen Maßen oder leerer Kennung |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `XrPose worldPose(XrPose stageOrigin)` | Berechnet die Weltpose der Ebene relativ zum Bühnenursprung. | `stageOrigin`: Bühnenursprung (Blickrichtung −Z) | Weltpose der Ebenenmitte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float widthMeters()` | – | – | – | – |
| `float heightMeters()` | – | – | – | – |
| `float depthMeters()` | – | – | – | – |
| `float offsetX()` | – | – | – | – |
| `float offsetY()` | – | – | – | – |

## `XrDepthLayerStage`

```text
final class XrDepthLayerStage
```

Verwaltet tiefengestaffelte 2D-Ebenen (Hintergrund, Figuren, Vordergrund) und berechnet deren perspektivische Projektion sowie die bei Kopfbewegung entstehende Parallaxe (`#6052`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrDepthLayerStage(XrPose stageOrigin)` | Erzeugt eine Bühne mit tiefengestaffelten Ebenen. | `stageOrigin`: Bühnenursprung (Blickrichtung −Z) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addLayer(XrDepthLayer layer)` | Fügt eine Ebene hinzu. | `layer`: Ebene | – | `IllegalArgumentException`: bei doppelter Kennung |
| `List<XrDepthLayer> layersBackToFront()` | Liefert die Ebenen in Zeichenreihenfolge von hinten (größter Tiefenabstand) nach vorne. | – | unveränderliche, tiefensortierte Liste | – |
| `XrPose stageOrigin()` | Liefert den Bühnenursprung. | – | Bühnenursprung | – |
| `float[] projectCenterNdc(XrDepthLayer layer, XrView view, float near, float far)` | Projiziert den Mittelpunkt einer Ebene für eine Augen-Ansicht in normalisierte Gerätekoordinaten (NDC). | `layer`: Ebene<br>`view`: Augen-Ansicht<br>`near`: nahe Clip-Ebene (&gt; 0)<br>`far`: ferne Clip-Ebene (&gt; near) | `{ndcX, ndcY, ndcZ}` | – |
| `float lateralParallaxNdc(XrDepthLayer foreground, XrDepthLayer background, XrView viewA, XrView viewB, float near, float far)` | Berechnet die relative horizontale Parallaxe in NDC zwischen einer vorderen und einer hinteren Ebene beim Wechsel zwischen zwei Kopf-/Augen-Ansichten. | `foreground`: vordere Ebene (z. B. Figur)<br>`background`: hintere Ebene (z. B. Hintergrund)<br>`viewA`: erste Ansicht<br>`viewB`: zweite Ansicht<br>`near`: nahe Clip-Ebene (&gt; 0)<br>`far`: ferne Clip-Ebene (&gt; near) | absolute Differenz der horizontalen Bildverschiebungen in NDC | – |

## `XrException`

```text
final class XrException extends RuntimeException
```

Fehler einer OpenXR-Laufzeit, benannt nach dem `XrResult`-Code (`#6023`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrException(String result, String message)` | Erzeugt die Ausnahme. | `result`: OpenXR-Ergebniscode<br>`message`: Beschreibung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String result()` | OpenXR-Ergebniscode. | – | Code | – |

## `XrFov`

```text
final record XrFov
```

Asymmetrisches Sichtfeld eines Auges nach OpenXR `XrFovf` (Winkel in Radiant, links/unten negativ) (`#6024`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `angleLeft` | `float` | linker Winkel |
| `angleRight` | `float` | rechter Winkel |
| `angleUp` | `float` | oberer Winkel |
| `angleDown` | `float` | unterer Winkel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrFov(float angleLeft, float angleRight, float angleUp, float angleDown)` | Prüft, dass das Sichtfeld nicht leer ist. | `angleLeft`: linker Winkel<br>`angleRight`: rechter Winkel<br>`angleUp`: oberer Winkel<br>`angleDown`: unterer Winkel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float angleLeft()` | – | – | – | – |
| `float angleRight()` | – | – | – | – |
| `float angleUp()` | – | – | – | – |
| `float angleDown()` | – | – | – | – |

## `XrFoveationPass`

```text
final class XrFoveationPass implements AutoCloseable
```

Feste oder blickgeführte Foveation (`#6033`) als Multi-Resolution-Durchgang, OpenGL 3.3 Core. Die Szene wird zuerst verkleinert gerendert und hochskaliert (Peripherie), danach nur im Fovea-Ausschnitt in voller Auflösung (Scissor, gleiche Projektion). Das ist der Rückfall ohne OpenXR-Foveation-Erweiterung; ein Erweiterungspfad (`XR_FB_foveation`) ist nicht umgesetzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrFoveationPass(int width, int height, float foveaFraction, float peripheryScale)` | Legt das Peripherie-Ziel an. | `width`: Breite eines Augenpuffers<br>`height`: Höhe eines Augenpuffers<br>`foveaFraction`: Kantenanteil des scharfen Ausschnitts, `(0, 1]`<br>`peripheryScale`: Auflösungsfaktor der Peripherie je Achse, `(0, 1]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(Runnable scene, int targetFramebuffer, float gazeU, float gazeV)` | Rendert ein Auge mit Foveation. | `scene`: zeichnet die Szene in das gebundene Ziel und lässt Viewport, Scissor und Bindung unverändert<br>`targetFramebuffer`: Augen-Ziel in voller Größe<br>`gazeU`: Blickpunkt horizontal, `[0, 1]` (fest: 0,5)<br>`gazeV`: Blickpunkt vertikal von unten, `[0, 1]` (fest: 0,5) | – | – |
| `int[] foveaRect(float gazeU, float gazeV)` | Scharfer Ausschnitt für einen Blickpunkt, immer vollständig im Bild. | `gazeU`: Blickpunkt horizontal<br>`gazeV`: Blickpunkt vertikal | `{x, y, breite, höhe}` in Pixeln | – |
| `void close()` | – | – | – | – |

## `XrFrameRenderer`

```text
interface XrFrameRenderer
```

Rendert einen XR-Frame in das erworbene Swapchain-Bild (`#6023`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(long frameIndex, List<XrView> views, int swapchainImage)` | Rendert beide Augen. | `frameIndex`: fortlaufender Index gerenderter Frames<br>`views`: Augen-Ansichten aus `xrLocateViews`<br>`swapchainImage`: Index des erworbenen Swapchain-Bildes (Array-Textur mit einer Ebene je Auge) | – | – |

## `XrFrameState`

```text
final record XrFrameState
```

Ergebnis von `xrWaitFrame` (`#6023`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `predictedDisplayTimeNanos` | `long` | vorhergesagter Anzeigezeitpunkt |
| `shouldRender` | `boolean` | ob die Laufzeit einen gerenderten Frame erwartet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrFrameState(long predictedDisplayTimeNanos, boolean shouldRender)` | – | `predictedDisplayTimeNanos`<br>`shouldRender` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long predictedDisplayTimeNanos()` | – | – | – | – |
| `boolean shouldRender()` | – | – | – | – |

## `XrHeadLockedSubtitles`

```text
final class XrHeadLockedSubtitles
```

Kopfgebundene Untertitel mit verzögerter, geglätteter Nachführung (`#6055`). Die Blickrichtung der Untertitel folgt dem Kopf exponentiell geglättet und mit begrenzter Winkelgeschwindigkeit, sodass schnelle Kopfbewegungen weder zu ruckartigen Sprüngen noch zu Kippen des Horizonts führen. Innerhalb der Totzone bleibt die Ausrichtung ruhig stehen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrHeadLockedSubtitles(float distanceMeters, float verticalOffsetMeters, float smoothingSeconds, float maxDegreesPerSecond, float deadzoneDegrees)` | Erzeugt die geglättete Untertitel-Nachführung. | `distanceMeters`: Abstand vor dem Kopf in Metern (&gt; 0)<br>`verticalOffsetMeters`: vertikaler Versatz gegenüber der Blickmitte in Metern<br>`smoothingSeconds`: Zeitkonstante der Glättung in Sekunden (&gt; 0)<br>`maxDegreesPerSecond`: maximale Nachführgeschwindigkeit in Grad/Sekunde (&gt; 0)<br>`deadzoneDegrees`: Totzone in Grad (&ge; 0), in der keine Nachführung startet | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `XrPose update(XrPose head, float seconds)` | Aktualisiert die Untertitelpose für einen Frame. | `head`: aktuelle Kopfpose<br>`seconds`: Frame-Dauer in Sekunden (&gt; 0) | geglättete, waagerecht ausgerichtete Untertitelpose | – |
| `void reset()` | Setzt die Nachführung zurück, sodass das nächste `update(XrPose, float)` direkt einrastet. | – | – | – |
| `XrPose currentPose()` | Liefert die zuletzt berechnete Untertitelpose oder `null` vor dem ersten Update. | – | Untertitelpose oder `null` | – |
| `float lastErrorDegrees()` | Liefert die aktuelle Winkelabweichung zur Ziel-Blickrichtung in Grad. | – | Abweichung in Grad | – |
| `float distanceMeters()` | Liefert den konfigurierten Abstand in Metern. | – | Abstand in Metern | – |

## `XrMenuTarget`

```text
interface XrMenuTarget
```

Bedienbare Menüfläche für den Blick-/Zeigestrahl (`#6032`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Rect2f surface()` | Logische Größe der Fläche. | – | Rechteck ab (0, 0) in logischen Pixeln | – |
| `List<Rect2f> items()` | Aktuelle Einträge in logischen Pixeln (Ursprung oben links). | – | Eintragsflächen | – |
| `void highlight(int index)` | Hebt genau einen Eintrag hervor. | `index`: Eintrag oder `-1` für keinen | – | – |
| `boolean activate(int index)` | Bestätigt einen Eintrag. | `index`: Eintrag | `true`, wenn der Eintrag aktiv war und ausgelöst wurde | – |

## `XrPassthroughLayer`

```text
final record XrPassthroughLayer
```

Eine Ebene der Passthrough-Simulation: ein ARGB-Bild (Figur oder Textbox) an einer Position der Bildfläche (`#6034`). Die Pixel sind nicht vormultipliziert; Alpha `0` lässt die reale Umgebung durchscheinen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Bezeichner der Ebene für Diagnose, nicht `null` |
| `width` | `int` | Breite in Pixeln, größer als 0 |
| `height` | `int` | Höhe in Pixeln, größer als 0 |
| `argb` | `int[]` | Pixel zeilenweise als ARGB, Länge `width * height`; wird kopiert |
| `x` | `int` | horizontale Position der linken Kante in der Bildfläche |
| `y` | `int` | vertikale Position der oberen Kante in der Bildfläche |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrPassthroughLayer(String name, int width, int height, int[] argb, int x, int y)` | Prüft die Maße und kopiert die Pixel. | `name`<br>`width`<br>`height`<br>`argb`<br>`x`<br>`y` | `IllegalArgumentException`: bei nicht positiven Maßen oder falscher Pixelanzahl |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] argb()` | Liefert eine Kopie der Pixel, damit die Ebene unveränderlich bleibt. | – | Kopie der ARGB-Pixel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `XrPassthroughSimulator`

```text
final class XrPassthroughSimulator
```

Software-Passthrough-Simulator (`#6034`): blendet Figuren und Textbox als ARGB-Ebenen über ein simuliertes Kamerabild der realen Umgebung ein. Die Überlagerung ist dort transparent (Alpha `0`), wo keine Ebene zeichnet; Ebenen werden per Porter-Duff-„over“ nicht vormultipliziert zusammengesetzt. Simuliert nur das Compositing einer Software-Ebene, keine Kamera, keine OpenXR-Umgebungsmischung (`XR_ENVIRONMENT_BLEND_MODE_ALPHA_BLEND`) und keine Hardware. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SIDE` | `int` | `8192` | Obergrenze der Bildfläche je Achse, damit Speicherbedarf begrenzt bleibt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrPassthroughSimulator(int width, int height)` | Legt eine Bildfläche mit der Größe der simulierten Kamera fest. | `width`: Breite in Pixeln, zwischen 1 und `MAX_SIDE`<br>`height`: Höhe in Pixeln, zwischen 1 und `MAX_SIDE` | `IllegalArgumentException`: bei Maßen außerhalb des Bereichs |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addLayer(XrPassthroughLayer layer)` | Fügt eine Figur- oder Textbox-Ebene oben auf den Stapel hinzu. | `layer`: die Ebene, nicht `null` | – | – |
| `List<XrPassthroughLayer> layers()` | Liefert die Ebenen in Zeichenreihenfolge. | – | unveränderliche Kopie der Ebenen | – |
| `int[] renderOverlay()` | Erzeugt nur die Überlagerung: Pixel ohne Ebene bleiben mit Alpha `0` transparent. | – | ARGB-Pixel der Bildfläche, zeilenweise | – |
| `int[] composite(int[] environment)` | Setzt die Überlagerung über ein Kamerabild der realen Umgebung. | `environment`: ARGB-Pixel des Kamerabilds, Länge `width * height`; wird nicht verändert | zusammengesetzte ARGB-Pixel, Umgebung dort, wo die Überlagerung transparent ist | `IllegalArgumentException`: bei falscher Pixelanzahl |

## `XrPlayProfile`

```text
final enum XrPlayProfile
```

Nutzungsprofil für XR-Sitzungen (`#6061`): bestimmt Standard-Augenhöhe, Bühnenabstand und sicheren Bewegungsradius.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SEATED` | Sitzende Nutzung; Bühne wird passend zur niedrigeren Augenhöhe abgesenkt. |
| `STANDING` | Stehende Nutzung auf fester Grundfläche. |
| `ROOM_SCALE` | Raumnutzung mit Bodenreferenz bei `y = 0`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static XrPlayProfile[] values()` | – | – | – | – |
| `static XrPlayProfile valueOf(String name)` | – | `name` | – | – |
| `float defaultEyeHeightMeters()` | Standard-Augenhöhe des Profils in Metern. | – | Augenhöhe in Metern | – |
| `float stageDistanceMeters()` | Empfohlener Abstand zur Bühnenmitte in Metern. | – | Bühnenabstand in Metern | – |
| `float safeRadiusMeters()` | Empfohlener sicherer Bewegungsradius um den Ursprung in Metern. | – | Radius in Metern | – |

## `XrPlayProfileLayout`

```text
final class XrPlayProfileLayout
```

Berechnet Bühnenhöhe und Objektplatzierung für Sitz-, Steh- und Raumprofile (`#6061`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STANDING_REFERENCE_EYE_HEIGHT` | `float` | `1.65` | Referenz-Augenhöhe stehend in Metern, relativ zu der die Bühne angepasst wird. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static XrPlayProfileLayout.Layout compute(XrPlayProfile profile)` | Berechnet das Layout mit der Standard-Augenhöhe des Profils. | `profile`: Nutzungsprofil | Bühnenlayout | – |
| `static XrPlayProfileLayout.Layout compute(XrPlayProfile profile, float measuredEyeHeightMeters)` | Berechnet das Layout anhand einer gemessenen Augenhöhe des Spielers. | `profile`: Nutzungsprofil<br>`measuredEyeHeightMeters`: gemessene Augenhöhe in Metern (zwischen 0,3 m und 2,5 m) | Bühnenlayout | `IllegalArgumentException`: bei unplausibler Augenhöhe |
| `static XrPose placeStageElement(XrPlayProfileLayout.Layout layout, float localX, float localY, float localZ)` | Rechnet eine lokale Bühnenkoordinate in eine Weltpose gemäß Profil um. | `layout`: aktives Bühnenlayout<br>`localX`: lokaler X-Versatz in Metern<br>`localY`: lokale Höhe über Bühnenboden in Metern<br>`localZ`: lokaler Z-Versatz relativ zur Bühnenmitte in Metern | Weltpose des Bühnenelements | – |

## `XrPlayProfileLayout.Layout`

```text
static final record XrPlayProfileLayout.Layout
```

Berechnete Bühnenparameter für ein Profil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `profile` | `XrPlayProfile` | aktives Profil |
| `eyeHeightMeters` | `float` | zugrunde gelegte Augenhöhe in Metern |
| `stageElevationMeters` | `float` | Höhenversatz des Bühnenbodens in Metern |
| `stageDistanceMeters` | `float` | Abstand der Bühnenmitte vor dem Spieler in Metern |
| `safeRadiusMeters` | `float` | sicherer Bewegungsradius in Metern |
| `stageOrigin` | `XrPose` | resultierender Bühnenursprung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(XrPlayProfile profile, float eyeHeightMeters, float stageElevationMeters, float stageDistanceMeters, float safeRadiusMeters, XrPose stageOrigin)` | – | `profile`<br>`eyeHeightMeters`<br>`stageElevationMeters`<br>`stageDistanceMeters`<br>`safeRadiusMeters`<br>`stageOrigin` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `XrPlayProfile profile()` | – | – | – | – |
| `float eyeHeightMeters()` | – | – | – | – |
| `float stageElevationMeters()` | – | – | – | – |
| `float stageDistanceMeters()` | – | – | – | – |
| `float safeRadiusMeters()` | – | – | – | – |
| `XrPose stageOrigin()` | – | – | – | – |

## `XrPose`

```text
final record XrPose
```

Pose nach OpenXR `XrPosef`: Position in Metern und Orientierung als Einheitsquaternion (`#6024`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `px` | `float` | Position x |
| `py` | `float` | Position y |
| `pz` | `float` | Position z |
| `qx` | `float` | Quaternion x |
| `qy` | `float` | Quaternion y |
| `qz` | `float` | Quaternion z |
| `qw` | `float` | Quaternion w |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDENTITY` | `XrPose` | – | Ursprung ohne Rotation. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrPose(float px, float py, float pz, float qx, float qy, float qz, float qw)` | – | `px`<br>`py`<br>`pz`<br>`qx`<br>`qy`<br>`qz`<br>`qw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static XrPose at(float x, float y, float z)` | Pose ohne Rotation an einer Position. | `x`: Position x<br>`y`: Position y<br>`z`: Position z | Pose | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float px()` | – | – | – | – |
| `float py()` | – | – | – | – |
| `float pz()` | – | – | – | – |
| `float qx()` | – | – | – | – |
| `float qy()` | – | – | – | – |
| `float qz()` | – | – | – | – |
| `float qw()` | – | – | – | – |

## `XrRayMenu`

```text
final class XrRayMenu
```

Strahl-Interaktion für ein Menü im Raum (`#6032`). Geräteunabhängig: die Zielpose kommt von Kopf, Controller oder Hand (Strahl entlang der lokalen −Z-Achse), bestätigt wird per Taste (steigende Flanke) oder, falls konfiguriert, durch Verweilen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrRayMenu(XrPose panel, float widthMeters, XrMenuTarget target, double dwellSeconds)` | Erzeugt das Raummenü. | `panel`: Mitte der Menüfläche; lokale +Z-Achse zeigt zum Spieler<br>`widthMeters`: Breite der Fläche in Metern (Höhe folgt dem Seitenverhältnis)<br>`target`: Menü<br>`dwellSeconds`: Verweildauer zur Bestätigung; `0` schaltet Verweilen ab | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int update(XrPose aim, boolean confirm, double seconds)` | Verarbeitet einen Frame. | `aim`: Zielpose<br>`confirm`: Bestätigungstaste gedrückt<br>`seconds`: Frame-Dauer | bestätigter Eintrag oder `-1` | – |
| `int hovered()` | Aktuell hervorgehobener Eintrag. | – | Index oder `-1` | – |

## `XrReadingRules`

```text
final record XrReadingRules
```

Lesbarkeitsregeln der weltverankerten Textbox (`#6030`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minAngleDegrees` | `float` | Mindestwinkelgröße der Versalhöhe in Grad, gesehen von jedem Auge, `(0, 2]` |
| `minDistance` | `float` | Mindest-Leseabstand in Metern (&gt; 0,2) |
| `maxDistance` | `float` | Höchst-Leseabstand in Metern (≥ `minDistance`) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `XrReadingRules` | – | Voreinstellung: 1° Versalhöhe bei 0,75–3 m. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrReadingRules(float minAngleDegrees, float minDistance, float maxDistance)` | Prüft die Grenzen. | `minAngleDegrees`: Mindestwinkel<br>`minDistance`: Mindestabstand<br>`maxDistance`: Höchstabstand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float minAngleDegrees()` | – | – | – | – |
| `float minDistance()` | – | – | – | – |
| `float maxDistance()` | – | – | – | – |

## `XrReferenceSpace`

```text
final enum XrReferenceSpace
```

Referenzräume nach OpenXR `XrReferenceSpaceType` (`#6028`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STAGE` | Spielbereich: Ursprung auf dem Boden, wird von der Neuzentrierung nicht bewegt. |
| `LOCAL` | Sitzposition: Ursprung und Blickrichtung (nur Gierwinkel) der letzten Neuzentrierung. |
| `VIEW` | Kopffest: Ursprung und Orientierung des Kopfes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static XrReferenceSpace[] values()` | – | – | – | – |
| `static XrReferenceSpace valueOf(String name)` | – | `name` | – | – |

## `XrRoomPlane`

```text
final record XrRoomPlane
```

Erkannte ebene Raumfläche aus dem Szenenverständnis (Boden, Tisch, Wand, Decke) (`#6064`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung der Fläche |
| `kind` | `XrRoomPlane.Kind` | Flächenart |
| `centerX` | `float` | Mittelpunkt X in Metern |
| `centerY` | `float` | Mittelpunkt Y in Metern |
| `centerZ` | `float` | Mittelpunkt Z in Metern |
| `widthMeters` | `float` | Ausdehnung entlang X in Metern (&gt; 0) |
| `depthMeters` | `float` | Ausdehnung entlang Z in Metern (&gt; 0) |
| `normalX` | `float` | Normale X |
| `normalY` | `float` | Normale Y |
| `normalZ` | `float` | Normale Z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrRoomPlane(String id, XrRoomPlane.Kind kind, float centerX, float centerY, float centerZ, float widthMeters, float depthMeters, float normalX, float normalY, float normalZ)` | Prüft die Flächenparameter. | `id`: Kennung (nicht leer)<br>`kind`: Flächenart<br>`centerX`: Mittelpunkt X<br>`centerY`: Mittelpunkt Y<br>`centerZ`: Mittelpunkt Z<br>`widthMeters`: Breite (&gt; 0)<br>`depthMeters`: Tiefe (&gt; 0)<br>`normalX`: Normale X<br>`normalY`: Normale Y<br>`normalZ`: Normale Z | `IllegalArgumentException`: bei ungültigen Maßen oder leerer Kennung |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isHorizontalSupport()` | Gibt an, ob die Fläche als waagerechte Standfläche (Boden oder Tisch) taugt. | – | `true` für nach oben zeigende Boden- oder Tischflächen | – |
| `boolean containsXZ(float x, float z)` | Prüft, ob die XZ-Position innerhalb der Flächengrenzen liegt. | `x`: Zielkoordinate X<br>`z`: Zielkoordinate Z | `true`, wenn innerhalb der Fläche | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `XrRoomPlane.Kind kind()` | – | – | – | – |
| `float centerX()` | – | – | – | – |
| `float centerY()` | – | – | – | – |
| `float centerZ()` | – | – | – | – |
| `float widthMeters()` | – | – | – | – |
| `float depthMeters()` | – | – | – | – |
| `float normalX()` | – | – | – | – |
| `float normalY()` | – | – | – | – |
| `float normalZ()` | – | – | – | – |

## `XrRoomPlane.Kind`

```text
static final enum XrRoomPlane.Kind
```

Art einer erkannten Raumfläche.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOOR` | Bodenfläche. |
| `TABLE` | Waagerechte Ablage oder Tischfläche. |
| `WALL` | Senkrechte Wandfläche. |
| `CEILING` | Deckenfläche. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static XrRoomPlane.Kind[] values()` | – | – | – | – |
| `static XrRoomPlane.Kind valueOf(String name)` | – | `name` | – | – |

## `XrRuntime`

```text
interface XrRuntime
```

SPI auf die OpenXR-Kernfunktionen, die `XrSession` benötigt (`#6023`). Eine native Implementierung bildet die Methoden 1:1 auf `xrCreateInstance`, `xrGetSystem`, `xrCreateSession`, `xrPollEvent`, `xrBeginSession`/`xrEndSession`, `xrWaitFrame`/`xrBeginFrame`/`xrEndFrame`, `xrLocateViews` und die Swapchain-Funktionen ab (LWJGL-OpenXR-Binding). `SimulatedXrRuntime` ist die headless Referenz. Fehler werden als `XrException` mit `XrResult`-Code gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> supportedExtensions()` | Unterstützte Instanz-Erweiterungen. | – | Erweiterungsnamen (z. B. `XR_KHR_opengl_enable`) | – |
| `long createInstance(String applicationName, List<String> extensions)` | Legt eine Instanz an. | `applicationName`: Anwendungsname<br>`extensions`: angeforderte Erweiterungen | Instanz-Handle | – |
| `XrSystemInfo getSystem(long instance)` | Ermittelt das HMD-System. | `instance`: Instanz-Handle | Systemeigenschaften | – |
| `long createSession(long instance, long systemId)` | Legt eine Sitzung an; die Laufzeit meldet danach `IDLE` und `READY`. | `instance`: Instanz-Handle<br>`systemId`: System-Handle | Sitzungs-Handle | – |
| `Optional<XrSessionState> pollEvent(long session)` | Holt das nächste Zustandsereignis. | `session`: Sitzungs-Handle | neuer Zustand oder leer | – |
| `void beginSession(long session)` | `xrBeginSession`. | `session`: Sitzungs-Handle | – | – |
| `void endSession(long session)` | `xrEndSession`. | `session`: Sitzungs-Handle | – | – |
| `void requestExitSession(long session)` | `xrRequestExitSession`. | `session`: Sitzungs-Handle | – | – |
| `XrFrameState waitFrame(long session)` | `xrWaitFrame`. | `session`: Sitzungs-Handle | Frame-Zustand | – |
| `void beginFrame(long session)` | `xrBeginFrame`. | `session`: Sitzungs-Handle | – | – |
| `void endFrame(long session, long displayTimeNanos, int layerCount)` | `xrEndFrame`. | `session`: Sitzungs-Handle<br>`displayTimeNanos`: Anzeigezeitpunkt aus `waitFrame(long)`<br>`layerCount`: Anzahl abgegebener Kompositionsebenen | – | – |
| `List<XrView> locateViews(long session, long displayTimeNanos)` | `xrLocateViews` für die primäre Stereo-Konfiguration. | `session`: Sitzungs-Handle<br>`displayTimeNanos`: Anzeigezeitpunkt | Ansichten (links, rechts) | – |
| `long createSwapchain(long session, int width, int height, int arraySize)` | Legt eine Swapchain an. | `session`: Sitzungs-Handle<br>`width`: Breite<br>`height`: Höhe<br>`arraySize`: Array-Ebenen (2 für Multiview/Layered) | Swapchain-Handle | – |
| `int acquireSwapchainImage(long swapchain)` | Erwirbt und wartet auf das nächste Swapchain-Bild. | `swapchain`: Swapchain-Handle | Bildindex | – |
| `void releaseSwapchainImage(long swapchain)` | Gibt das erworbene Swapchain-Bild frei. | `swapchain`: Swapchain-Handle | – | – |
| `void destroySwapchain(long swapchain)` | Zerstört eine Swapchain. | `swapchain`: Swapchain-Handle | – | – |
| `void destroySession(long session)` | Zerstört eine Sitzung. | `session`: Sitzungs-Handle | – | – |
| `void destroyInstance(long instance)` | Zerstört eine Instanz. | `instance`: Instanz-Handle | – | – |

## `XrSceneComfortAnalyzer`

```text
final class XrSceneComfortAnalyzer
```

Analysiert Kamerafahrten und Effekte einer Szene auf Übelkeitsrisiken und bewertet den XR-Komfort (`#6062`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ROTATION_WARN_DEG_PER_SEC` | `double` | `45.0` | Warnschwelle für Winkelgeschwindigkeit der Kamera in Grad/Sekunde. |
| `ROTATION_CRITICAL_DEG_PER_SEC` | `double` | `90.0` | Kritische Schwelle für Winkelgeschwindigkeit der Kamera in Grad/Sekunde. |
| `ROLL_WARN_DEGREES` | `double` | `10.0` | Warnschwelle für Horizontneigung (Roll) in Grad. |
| `ACCEL_WARN_MPS2` | `double` | `4.0` | Warnschwelle für Linearbeschleunigung in m/s². |
| `EFFECT_WARN_INTENSITY` | `float` | `0.5` | Warnschwelle für Effektintensitäten wie Kamerawackeln oder Stroboskoplicht. |
| `COMFORTABLE_MIN_SCORE` | `int` | `70` | Mindestpunktzahl für eine als komfortabel eingestufte Szene. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrSceneComfortAnalyzer()` | Erzeugt einen Analysator. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `XrSceneComfortAnalyzer.ComfortReport analyze(List<XrSceneComfortAnalyzer.CameraKeyframe> keyframes, List<XrSceneComfortAnalyzer.EffectSample> effects)` | Bewertet Kamerafahrt und Effekte einer Szene. | `keyframes`: streng aufsteigend sortierte Kameraschlüsselpunkte<br>`effects`: Effekt-Stichproben der Szene | Komfortbericht | `IllegalArgumentException`: wenn Schlüsselpunkte nicht streng aufsteigend sortiert sind |

## `XrSceneComfortAnalyzer.CameraKeyframe`

```text
static final record XrSceneComfortAnalyzer.CameraKeyframe
```

Zeitgestempelter Kameraschlüsselpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeSeconds` | `double` | Zeitpunkt in Sekunden (&ge; 0) |
| `pose` | `XrPose` | Kamerapose |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraKeyframe(double timeSeconds, XrPose pose)` | Prüft Zeitpunkt und Pose. | `timeSeconds`: Zeitpunkt (&ge; 0)<br>`pose`: Kamerapose | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double timeSeconds()` | – | – | – | – |
| `XrPose pose()` | – | – | – | – |

## `XrSceneComfortAnalyzer.ComfortReport`

```text
static final record XrSceneComfortAnalyzer.ComfortReport
```

Gesamtbewertung einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `score` | `int` | Komfortpunktzahl im Bereich `0..100` |
| `warnings` | `List<XrSceneComfortAnalyzer.ComfortWarning>` | gefundene Warnungen |
| `comfortable` | `boolean` | `true`, wenn die Szene komfortabel ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ComfortReport(int score, List<XrSceneComfortAnalyzer.ComfortWarning> warnings, boolean comfortable)` | Kopiert die Warnungsliste unveränderlich. | `score`: Komfortpunktzahl<br>`warnings`: Warnungen<br>`comfortable`: Komforturteil | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int score()` | – | – | – | – |
| `List<XrSceneComfortAnalyzer.ComfortWarning> warnings()` | – | – | – | – |
| `boolean comfortable()` | – | – | – | – |

## `XrSceneComfortAnalyzer.ComfortWarning`

```text
static final record XrSceneComfortAnalyzer.ComfortWarning
```

Einzelne Komfortwarnung mit Zeitspanne.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `XrSceneComfortAnalyzer.Severity` | Schweregrad |
| `code` | `String` | maschinenlesbarer Diagnosecode |
| `message` | `String` | verständliche Beschreibung |
| `startSeconds` | `double` | Beginn in Sekunden |
| `endSeconds` | `double` | Ende in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ComfortWarning(XrSceneComfortAnalyzer.Severity severity, String code, String message, double startSeconds, double endSeconds)` | – | `severity`<br>`code`<br>`message`<br>`startSeconds`<br>`endSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `XrSceneComfortAnalyzer.Severity severity()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `double startSeconds()` | – | – | – | – |
| `double endSeconds()` | – | – | – | – |

## `XrSceneComfortAnalyzer.EffectSample`

```text
static final record XrSceneComfortAnalyzer.EffectSample
```

Effekt-Stichprobe (z. B. `"shake"`, `"strobe"`, `"flash"`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeSeconds` | `double` | Zeitpunkt in Sekunden (&ge; 0) |
| `kind` | `String` | Effektart |
| `intensity` | `float` | normierte Intensität (&ge; 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EffectSample(double timeSeconds, String kind, float intensity)` | Prüft die Stichprobe. | `timeSeconds`: Zeitpunkt (&ge; 0)<br>`kind`: Effektart (nicht leer)<br>`intensity`: Intensität (&ge; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double timeSeconds()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `float intensity()` | – | – | – | – |

## `XrSceneComfortAnalyzer.Severity`

```text
static final enum XrSceneComfortAnalyzer.Severity
```

Schweregrad eines Komfortbefunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INFO` | Hinweis ohne akutes Risiko. |
| `WARNING` | Spürbares Risiko, sollte entschärft werden. |
| `CRITICAL` | Hohes Übelkeitsrisiko. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static XrSceneComfortAnalyzer.Severity[] values()` | – | – | – | – |
| `static XrSceneComfortAnalyzer.Severity valueOf(String name)` | – | `name` | – | – |

## `XrSession`

```text
final class XrSession implements FrameDriver.FrameCallback, AutoCloseable
```

OpenXR-Sitzungsverwaltung (`#6023`): verwaltet Instanz, System, Sitzung und Swapchain über die SPI `XrRuntime` und treibt den Sitzungszustandsautomaten als `FrameDriver.FrameCallback`. Pro Frame werden zuerst alle Zustandsereignisse verarbeitet (`READY` → `xrBeginSession`, `STOPPING` → `xrEndSession`, `EXITING`/`LOSS_PENDING` → Abbau aller Handles und Ende des Treibers). Solange die Sitzung läuft, folgt `waitFrame` → `beginFrame` → (nur in `VISIBLE`/`FOCUSED`: `locateViews`, Swapchain-Bild erwerben, `XrFrameRenderer`, freigeben) → `endFrame`. Die Swapchain ist eine Array-Textur mit einer Ebene je Auge, passend zum Multiview-/Layered-Pfad des `StereoRenderer`. Nicht thread-sicher; läuft auf dem Frame-Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GL_EXTENSION` | `String` | `"XR_KHR_opengl_enable"` | Pflicht-Erweiterung für den OpenGL-Renderpfad. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrSession(XrRuntime runtime, String applicationName, XrFrameRenderer renderer)` | Erzeugt die Sitzungsverwaltung (noch ohne OpenXR-Handles). | `runtime`: OpenXR-Laufzeit<br>`applicationName`: Anwendungsname<br>`renderer`: Frame-Renderer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open()` | Legt Instanz, System, Sitzung und Stereo-Swapchain an. | – | – | `XrException`: wenn die Laufzeit die GL-Erweiterung nicht bietet oder einen Fehler meldet<br>`IllegalStateException`: wenn bereits geöffnet |
| `void run(FrameDriver driver)` | Öffnet die Sitzung und lässt sie vom Treiber takten, bis die Laufzeit `EXITING` oder `LOSS_PENDING` meldet. | `driver`: Frame-Treiber | – | – |
| `boolean onFrame(long timestampNanos)` | – | `timestampNanos` | – | – |
| `void requestExit()` | Bittet die Laufzeit um ein geordnetes Sitzungsende (`xrRequestExitSession` im nächsten Frame). | – | – | – |
| `XrSessionState state()` | Letzter gemeldeter Sitzungszustand. | – | Zustand | – |
| `List<XrSessionState> stateHistory()` | Alle bisher gemeldeten Zustände in Reihenfolge. | – | Zustandsverlauf | – |
| `XrSystemInfo system()` | Systemeigenschaften nach `open()`. | – | System oder `null` | – |
| `long renderedFrames()` | Anzahl gerenderter Frames. | – | Zähler | – |
| `long submittedFrames()` | Anzahl abgegebener Frames (`xrEndFrame`). | – | Zähler | – |
| `boolean lost()` | Gibt an, ob die Sitzung durch `LOSS_PENDING` endete. | – | `true` nach Sitzungsverlust | – |
| `boolean ended()` | Gibt an, ob alle Handles abgebaut sind. | – | `true` nach `EXITING`/`LOSS_PENDING` oder `close()` | – |
| `void close()` | Baut alle noch offenen Handles ab (ohne geordnetes Sitzungsende). | – | – | – |

## `XrSessionState`

```text
final enum XrSessionState
```

Sitzungszustände nach OpenXR `XrSessionState` (`#6023`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNKNOWN` | Unbekannt bzw. noch nicht gemeldet. |
| `IDLE` | Sitzung angelegt, Laufzeit wartet. |
| `READY` | Laufzeit bereit; die Anwendung soll `xrBeginSession` aufrufen. |
| `SYNCHRONIZED` | Frame-Schleife mit der Laufzeit synchronisiert, nichts sichtbar. |
| `VISIBLE` | Inhalte sichtbar, aber ohne Eingabefokus. |
| `FOCUSED` | Inhalte sichtbar mit Eingabefokus. |
| `STOPPING` | Anwendung soll `xrEndSession` aufrufen. |
| `LOSS_PENDING` | Sitzung geht verloren (z. B. Gerät getrennt); Instanz neu aufbauen. |
| `EXITING` | Anwendung soll die Sitzung zerstören und beenden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static XrSessionState[] values()` | – | – | – | – |
| `static XrSessionState valueOf(String name)` | – | `name` | – | – |
| `boolean shouldRender()` | Gibt an, ob in diesem Zustand Frames gerendert und abgegeben werden sollen. | – | `true` für `VISIBLE` und `FOCUSED` | – |
| `boolean frameLoopActive()` | Gibt an, ob die Frame-Schleife (`xrWaitFrame`/`xrEndFrame`) laufen muss. | – | `true` zwischen `xrBeginSession` und `xrEndSession` | – |

## `XrSpaces`

```text
final class XrSpaces
```

Referenzräume und Neuzentrierung (`#6028`). Die Laufzeit liefert Posen im `XrReferenceSpace#STAGE`-Raum. Die Szene (Bühne) hat eigene, feste Koordinaten mit der Bühnenmitte im Ursprung und Blickrichtung −Z. `recenter(XrPose)` verschiebt nur die Abbildung zwischen Szene und Tracking-Raum (Gierwinkel und Bodenposition); Szenenzustand und -koordinaten werden nicht angefasst, der Horizont bleibt waagerecht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrSpaces(float stageDistance, float eyeHeight)` | Erzeugt die Räume mit unverschobenem `LOCAL`-Ursprung. | `stageDistance`: Abstand der Bühnenmitte vor dem Spieler in Metern (&gt; 0)<br>`eyeHeight`: Höhe des `LOCAL`-Ursprungs vor der ersten Neuzentrierung in Metern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recenter(XrPose headInStage)` | Zentriert neu: die Bühne steht danach in Blickrichtung vor dem Spieler. | `headInStage`: aktuelle Kopfpose im `STAGE`-Raum | – | – |
| `XrPose locate(XrPose poseInStage, XrPose headInStage, XrReferenceSpace space)` | Drückt eine `STAGE`-Pose in einem Referenzraum aus. | `poseInStage`: Pose im `STAGE`-Raum<br>`headInStage`: Kopfpose im `STAGE`-Raum (Ursprung von `VIEW`)<br>`space`: Zielraum | Pose im Zielraum | – |
| `XrPose toScene(XrPose poseInStage)` | Rechnet eine `STAGE`-Pose in Szenenkoordinaten um (Boden bleibt Höhe 0). | `poseInStage`: Pose im `STAGE`-Raum | Pose in Szenenkoordinaten | – |
| `List<XrView> toScene(List<XrView> stageViews)` | Rechnet die Augen-Ansichten der Laufzeit in Szenenkoordinaten um; die Szene selbst bleibt unverändert. | `stageViews`: Ansichten aus `xrLocateViews` | Ansichten zum Rendern der Szene | – |

## `XrSpatialAnchor`

```text
final record XrSpatialAnchor
```

Persistenter räumlicher Anker einer Mixed-Reality-Bühne (`#6063`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Ankerkennung |
| `pose` | `XrPose` | gespeicherte Weltpose der Bühne |
| `roomId` | `String` | Kennung des zugehörigen physischen Raums |
| `savedAt` | `Instant` | Speicherzeitpunkt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrSpatialAnchor(String id, XrPose pose, String roomId, Instant savedAt)` | Prüft die Ankerdaten. | `id`: Ankerkennung (nicht leer)<br>`pose`: Weltpose (nicht `null`)<br>`roomId`: Raumkennung (nicht leer)<br>`savedAt`: Zeitstempel (nicht `null`) | `IllegalArgumentException`: bei leerer Kennung |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `XrPose pose()` | – | – | – | – |
| `String roomId()` | – | – | – | – |
| `Instant savedAt()` | – | – | – | – |

## `XrSpatialAnchorStore`

```text
final class XrSpatialAnchorStore
```

Speichert räumliche Anker dauerhaft als JSON-Datei, damit die Bühne im Mixed-Reality-Modus nach einem Neustart wieder am selben realen Ort erscheint (`#6063`). Schreibvorgänge erfolgen atomar über eine temporäre Datei. Thread-sicher innerhalb einer Instanz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrSpatialAnchorStore(Path file)` | Öffnet den Ankerspeicher und lädt bereits vorhandene Anker von der Platte. | `file`: Zieldatei für die JSON-Speicherung | `IOException`: wenn eine vorhandene Datei nicht gelesen werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void save(XrSpatialAnchor anchor)` | Speichert oder aktualisiert einen Anker und schreibt den Bestand atomar auf die Platte. | `anchor`: zu speichernder Anker | – | `IOException`: bei Schreibfehlern |
| `Optional<XrSpatialAnchor> find(String id)` | Sucht einen Anker nach seiner Kennung. | `id`: Ankerkennung | Anker oder leer | – |
| `boolean remove(String id)` | Entfernt einen Anker und persistiert die Änderung. | `id`: Ankerkennung | `true`, wenn ein Eintrag entfernt wurde | `IOException`: bei Schreibfehlern |
| `List<XrSpatialAnchor> list()` | Liefert alle gespeicherten Anker in Einfügereihenfolge. | – | unveränderliche Ankerliste | – |
| `void reload()` | Lädt den Bestand neu aus der JSON-Datei. | – | – | `IOException`: bei Lese- oder Formatfehlern |

## `XrSurfacePlacer`

```text
final class XrSurfacePlacer
```

Platziert Figuren und Requisiten auf erkannten waagerechten Raumflächen wie Böden oder Tischen (`#6064`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<XrPose> placeOnSurface(List<XrRoomPlane> planes, float targetX, float targetZ, float maxSearchY, XrPose viewer)` | Sucht die höchste waagerechte Standfläche (Boden oder Tisch) unterhalb von `maxSearchY`, die `(targetX, targetZ)` umschließt, und liefert eine aufrecht stehende Pose auf genau dieser Höhe. | `planes`: erkannte Raumflächen<br>`targetX`: gewünschte X-Koordinate in Metern<br>`targetZ`: gewünschte Z-Koordinate in Metern<br>`maxSearchY`: maximale Suchhöhe in Metern<br>`viewer`: optionale Betrachterpose zur Ausrichtung der Figur (nullable) | platzierte Pose oder leer, falls keine passende Standfläche gefunden wurde | – |
| `static Optional<XrPose> placeOnFloor(List<XrRoomPlane> planes, float targetX, float targetZ, XrPose viewer)` | Platziert eine Figur ausschließlich auf einer erkannten Bodenfläche (`XrRoomPlane.Kind#FLOOR`). | `planes`: erkannte Raumflächen<br>`targetX`: gewünschte X-Koordinate in Metern<br>`targetZ`: gewünschte Z-Koordinate in Metern<br>`viewer`: optionale Betrachterpose zur Ausrichtung (nullable) | platzierte Bodenpose oder leer | – |

## `XrSystemInfo`

```text
final record XrSystemInfo
```

Eigenschaften eines OpenXR-Systems (HMD) (`#6023`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `systemId` | `long` | System-Handle |
| `name` | `String` | Systemname |
| `viewCount` | `int` | Anzahl Ansichten der primären Stereo-Konfiguration |
| `recommendedWidth` | `int` | empfohlene Breite je Auge in Pixeln |
| `recommendedHeight` | `int` | empfohlene Höhe je Auge in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrSystemInfo(long systemId, String name, int viewCount, int recommendedWidth, int recommendedHeight)` | – | `systemId`<br>`name`<br>`viewCount`<br>`recommendedWidth`<br>`recommendedHeight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long systemId()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int viewCount()` | – | – | – | – |
| `int recommendedWidth()` | – | – | – | – |
| `int recommendedHeight()` | – | – | – | – |

## `XrTextboxLayout`

```text
final record XrTextboxLayout
```

Platzierung der Textbox für einen Frame (`#6030`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pose` | `XrPose` | Mitte und Orientierung der Box; lokale +Z-Achse zeigt zum Kopf |
| `width` | `float` | Breite in Metern |
| `height` | `float` | Höhe in Metern |
| `fontSize` | `float` | Schriftgröße (Geviert) in Metern; Versalhöhe = `XrWorldTextbox#CAP_HEIGHT` × Geviert |
| `distance` | `float` | Abstand Kopf–Boxmitte in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrTextboxLayout(XrPose pose, float width, float height, float fontSize, float distance)` | – | `pose`<br>`width`<br>`height`<br>`fontSize`<br>`distance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `XrPose pose()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `float distance()` | – | – | – | – |

## `XrTheaterMode`

```text
final class XrTheaterMode
```

Geometrie des virtuellen Kinomodus (`#6029`): gekrümmte Leinwand um den `LOCAL`-Ursprung. Die Leinwand zeigt das fertige 2D-Bild des Spiels, das Projekt selbst bleibt unverändert. Sie ist ein Zylinderausschnitt vor dem Spieler (−Z), das Seitenverhältnis des Quellbilds bleibt erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrTheaterMode(int sourceWidth, int sourceHeight, float radius, float arcDegrees)` | Erzeugt die Leinwand. | `sourceWidth`: Breite des 2D-Bilds in Pixeln<br>`sourceHeight`: Höhe des 2D-Bilds in Pixeln<br>`radius`: Abstand der Leinwand in Metern<br>`arcDegrees`: horizontaler Öffnungswinkel, `[30, 120]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vector3f pointAt(float x, float y)` | Weltpunkt eines Quellpixels im `LOCAL`-Raum. | `x`: Pixel von links<br>`y`: Pixel von oben | Punkt auf der Leinwand | – |
| `float[] vertices()` | Dreiecksstreifen der Leinwand. | – | je Vertex `x, y, z, u, v` (`v = 0` unten) | – |
| `double capAngleDegrees(float fontPixels)` | Kleinste Winkelgröße der Versalhöhe einer Schrift, von der Leinwandmitte aus gesehen (oberer/unterer Rand). | `fontPixels`: Schriftgröße in Quellpixeln | Winkel in Grad | – |

## `XrTheaterPass`

```text
final class XrTheaterPass implements AutoCloseable
```

GL-Durchgang des Kinomodus (`#6029`), OpenGL 3.3 Core. `capture(int, int)` übernimmt das fertige 2D-Bild aus dem gebundenen Framebuffer, `render` zeichnet es je Auge auf die gekrümmte Leinwand in einer dunklen, ruhigen Umgebung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrTheaterPass(XrTheaterMode mode)` | Lädt die Leinwandgeometrie. | `mode`: Leinwand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void capture(int width, int height)` | Kopiert das 2D-Bild unten links aus dem gebundenen Lese-Framebuffer und erzeugt Mipmaps. | `width`: Breite<br>`height`: Höhe | – | – |
| `void render(XrView eye)` | Zeichnet Umgebung und Leinwand für ein Auge in das gebundene Ziel. | `eye`: Augen-Ansicht im `LOCAL`-Raum | – | – |
| `void close()` | – | – | – | – |

## `XrView`

```text
final record XrView
```

Augen-Ansicht nach OpenXR `XrView` (`#6023`, `#6024`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pose` | `XrPose` | Augenpose im Referenzraum |
| `fov` | `XrFov` | Sichtfeld des Auges |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrView(XrPose pose, XrFov fov)` | Prüft die Komponenten. | `pose`: Augenpose<br>`fov`: Sichtfeld | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `XrPose pose()` | – | – | – | – |
| `XrFov fov()` | – | – | – | – |

## `XrWorldTextbox`

```text
final class XrWorldTextbox
```

Weltverankerte Textbox mit Lesbarkeitsregeln (`#6030`). Die Box bleibt an ihrem Ankerpunkt in der Welt stehen. Verlässt der Kopf den Abstandsbereich der `XrReadingRules`, wandert der Anker entlang der Blickachse Kopf–Box mit. Die Box wendet sich dem Kopf zu (keine perspektivische Verkürzung) und ihre Schrift wird so bemessen, dass die Versalhöhe von beiden Augen aus auch in den Ecken der Box mindestens den konfigurierten Winkel einnimmt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CAP_HEIGHT` | `float` | `0.7` | Versalhöhe als Anteil der Schriftgröße (Geviert). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrWorldTextbox(XrReadingRules rules, XrPose anchor, float widthEm, float heightEm)` | Erzeugt die Box an einem Weltpunkt. | `rules`: Leseregeln<br>`anchor`: Ankerpunkt der Boxmitte (Orientierung wird ignoriert)<br>`widthEm`: Breite in Gevierten (≤ 24)<br>`heightEm`: Höhe in Gevierten (≥ 1, ≤ 8) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `XrTextboxLayout layout(XrPose head)` | Platziert die Box für die aktuelle Kopfpose. | `head`: Kopfpose im selben Raum wie der Anker | Platzierung mit Schriftgröße | – |

## `XrWristMenu`

```text
final class XrWristMenu
```

Handgelenk-Menüpanel für Schnellmenü und Lesefortschritt (`#6066`). Das Panel blendet sich mit Hysterese ein, sobald die Innenseite des Handgelenks (lokale `+Y`-Achse) zum Kopf zeigt, und blendet sich beim Wegdrehen weich wieder aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XrWristMenu(float showAngleDegrees, float hideAngleDegrees, float fadeSeconds, float panelOffsetMeters, List<XrWristMenu.Action> actions)` | Erzeugt das Handgelenk-Menüpanel. | `showAngleDegrees`: Einschaltwinkel zwischen Handgelenknormale und Blickvektor in Grad<br>`hideAngleDegrees`: Ausschaltwinkel (größer als Einschaltwinkel für Hysterese) in Grad<br>`fadeSeconds`: Ein-/Ausblenddauer in Sekunden (&gt; 0)<br>`panelOffsetMeters`: Abstand des Panels über dem Handgelenk in Metern (&ge; 0)<br>`actions`: Einträge des Schnellmenüs | `IllegalArgumentException`: bei ungültigen Winkeln oder Zeiten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setReadingProgress(float progress)` | Aktualisiert den angezeigten Lesefortschritt (wird auf `0..1` begrenzt). | `progress`: Fortschritt | – | `IllegalArgumentException`: bei `NaN` |
| `XrWristMenu.State update(XrPose wristPose, XrPose headPose, float seconds)` | Aktualisiert Sichtbarkeit, Deckkraft und Weltpose des Panels anhand von Handgelenk- und Kopfpose. | `wristPose`: Pose des Handgelenks (lokale `+Y`-Achse = Panel-Normale)<br>`headPose`: aktuelle Kopfpose<br>`seconds`: Frame-Dauer in Sekunden (&gt; 0) | neuer Panel-Zustand | – |
| `boolean isVisible()` | Gibt an, ob das Panel aktuell eingeblendet ist. | – | `true` wenn sichtbar | – |
| `float opacity()` | Aktuelle Deckkraft im Bereich `0..1`. | – | Deckkraft | – |
| `float readingProgress()` | Aktueller Lesefortschritt im Bereich `0..1`. | – | Lesefortschritt | – |
| `List<XrWristMenu.Action> actions()` | Konfigurierte Schnellmenü-Aktionen. | – | unveränderliche Aktionsliste | – |

## `XrWristMenu.Action`

```text
static final record XrWristMenu.Action
```

Eintrag im Schnellmenü am Handgelenk.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Befehlskennung |
| `label` | `String` | Beschriftung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Action(String id, String label)` | Prüft den Menüeintrag. | `id`: Befehlskennung (nicht leer)<br>`label`: Beschriftung (nicht leer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String label()` | – | – | – | – |

## `XrWristMenu.State`

```text
static final record XrWristMenu.State
```

Momentaufnahme des Handgelenk-Menüpanels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `visible` | `boolean` | ob das Panel aktuell aktiv eingeblendet ist |
| `opacity` | `float` | Deckkraft im Bereich `0..1` |
| `panelPose` | `XrPose` | Weltpose des Panels über dem Handgelenk |
| `readingProgress` | `float` | Lesefortschritt im Bereich `0..1` |
| `actions` | `List<XrWristMenu.Action>` | verfügbare Schnellmenü-Einträge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(boolean visible, float opacity, XrPose panelPose, float readingProgress, List<XrWristMenu.Action> actions)` | – | `visible`<br>`opacity`<br>`panelPose`<br>`readingProgress`<br>`actions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean visible()` | – | – | – | – |
| `float opacity()` | – | – | – | – |
| `XrPose panelPose()` | – | – | – | – |
| `float readingProgress()` | – | – | – | – |
| `List<XrWristMenu.Action> actions()` | – | – | – | – |
