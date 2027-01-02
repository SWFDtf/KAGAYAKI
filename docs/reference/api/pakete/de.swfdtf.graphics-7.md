# `de.swfdtf.graphics`: InertialBlender bis Material3D.ShaderStyle

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `JawFromAudio`

```text
final class JawFromAudio
```

Audio-getriebene Kieferanimation als Fallback ohne Visem-Spur (`#4869`). Bestimmt die normierte Kieferöffnung `[0, 1]` aus der RMS-Lautstärke eines PCM-Fensters kombiniert mit einem einfachen Formant-/Tiefton-Anteil (Schätzer für Vokalöffnung via zeitlicher Differenzenergie) und glättet die Kurve mit getrennten Attack- und Release-Zeitkonstanten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JawFromAudio()` | Erzeugt einen Analyzer mit Standardparametern für normierte PCM-Signale in `[-1, 1]`. Kurze Zeitkonstanten (`8 ms` Attack, `16 ms` Release) halten die Kieferbewegung bei typischen Sprach-Hop-Größen (20 ms) phasentreu zur Lautstärke-Hüllkurve. | – | – |
| `JawFromAudio(float noiseFloor, float maxRms, float attackSeconds, float releaseSeconds, float maxJawAngleRad)` | Erzeugt einen konfigurierbaren Kiefer-Analyzer. | `noiseFloor`: Rauschschwelle unterhalb derer der Kiefer geschlossen bleibt (&ge; 0)<br>`maxRms`: RMS-Pegel für maximale Kieferöffnung (&gt; `noiseFloor`)<br>`attackSeconds`: Öffnungs-Glättung in Sekunden (&gt; 0)<br>`releaseSeconds`: Schließ-Glättung in Sekunden (&gt; 0)<br>`maxJawAngleRad`: maximaler Kiefer-Öffnungswinkel in Radiant (&ge; 0) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float computeRms(float[] samples, int offset, int length)` | Berechnet den RMS-Wert eines PCM-Ausschnitts. | `samples`: PCM-Samples<br>`offset`: Startindex<br>`length`: Fensterlänge | RMS-Pegel (&ge; 0) | – |
| `static float estimateVowelOpenness(float[] samples, int offset, int length)` | Schätzt den niederfrequenten Vokalanteil (F1-Näherung) in `[0, 1]` über die relative Differenzenergie. | `samples`: PCM-Samples<br>`offset`: Startindex<br>`length`: Fensterlänge | geschätzte Vokalöffnung in `[0, 1]` | – |
| `float update(float[] samples, int offset, int length, float dt)` | Aktualisiert die Kieferöffnung aus einem PCM-Fenster. | `samples`: PCM-Samples<br>`offset`: Startindex<br>`length`: Fensterlänge<br>`dt`: vergangene Zeit in Sekunden (&ge; 0) | geglättete Kieferöffnung in `[0, 1]` | – |
| `float opening()` | Liefert die aktuelle normierte Kieferöffnung. | – | Wert in `[0, 1]` | – |
| `float jawAngleRad()` | Liefert den aktuellen Kiefer-Öffnungswinkel in Radiant. | – | Winkel in Radiant | – |
| `void reset()` | Setzt den internen Glättungszustand auf geschlossen zurück. | – | – | – |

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

## `LayeredPbr`

```text
final class LayeredPbr
```

Geschichtetes Material (`#1654`): GGX-Basiskeule, darüber Charlie-Sheen und Lack-Keule (Clearcoat); die Fresnel-Farbe der Basis kann durch Dünnschicht-Interferenz (Airy, drei Wellenlängen) ersetzt werden. CPU-Referenz und GLSL-Baustein rechnen identisch. Ergebnis ist BRDF mal `NoL` für Licht der Stärke 1.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"const float LP_PI = 3.14159265358979; // sin2 = \|n x h\|^2 statt 1 - nh^2: vermeidet Auslöschung bei sehr glattem Lack float lpGgx(float nh, float sin2, float r) { float a2 = r * r * r * r; float d = sin2 + nh * nh * a2; return a2 / (LP_PI * d * d); } float lpVis(float nv, float nl, float r) { float a2 = r * r * r * r; float gv = nl * sqrt(nv * nv * (1.0 - a2) + a2); float gl = nv * sqrt(nl * nl * (1.0 - a2) + a2); return 0.5 / max(gv + gl, 1.0e-6); } vec3 lpFilm(float cosT, vec3 f0, float ior, float thickness) { float cos2 = sqrt(max(0.0, 1.0 - (1.0 - cosT * cosT) / (ior * ior))); float r12 = (1.0 - ior) / (1.0 + ior); vec3 sq = sqrt(clamp(f0, 0.0, 0.999)); vec3 base = (1.0 + sq) / (1.0 - sq); vec3 r23 = (ior - base) / (ior + base); vec3 phase = 4.0 * LP_PI * ior * thickness * cos2 / vec3(650.0, 532.0, 450.0); vec3 cross = 2.0 * r12 * r23 * cos(phase); vec3 film = (r12 * r12 + r23 * r23 + cross) / (1.0 + r12 * r12 * r23 * r23 + cross); return film + (1.0 - film) * pow(1.0 - cosT, 5.0); } vec3 layeredBrdf(vec3 n, vec3 v, vec3 l, vec3 albedo, float rough, float metal, float coat, float coatRough, vec3 sheenColor, float sheenRough, float irid, float iridIor, float thickness) { float nl = dot(n, l); float nv = max(dot(n, v), 1.0e-4); if (nl <= 0.0) { return vec3(0.0); } vec3 h = normalize(v + l); float nh = max(dot(n, h), 0.0); float vh = max(dot(v, h), 0.0); vec3 nxh = cross(n, h); float sin2 = dot(nxh, nxh); rough = max(rough, 0.04); vec3 f0 = mix(vec3(0.04), albedo, metal); vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0); if (irid > 0.0 && thickness > 0.0) { f = mix(f, lpFilm(vh, f0, iridIor, thickness), irid); } vec3 base = (1.0 - max(f.r, max(f.g, f.b))) * (1.0 - metal) * albedo / LP_PI + f * lpGgx(nh, sin2, rough) * lpVis(nv, nl, rough); float sheenMax = max(sheenColor.r, max(sheenColor.g, sheenColor.b)); if (sheenMax > 0.0) { float inv = 1.0 / max(sheenRough * sheenRough, 1.0e-3); float d = (2.0 + inv) * pow(max(1.0 - nh * nh, 0.0), inv * 0.5) / (2.0 * LP_PI); float vis = 1.0 / max(4.0 * (nl + nv - nl * nv), 1.0e-4); base = base * (1.0 - 0.157 * sheenMax) + sheenColor * d * vis; } float cr = max(coatRough, 0.04); float fc = (0.04 + 0.96 * pow(1.0 - nv, 5.0)) * coat; float lobe = lpGgx(nh, sin2, cr) * lpVis(nv, nl, cr); return (base * (1.0 - fc) + vec3(fc * lobe)) * nl; } "` | GLSL-Funktion `vec3 layeredBrdf(vec3 n, vec3 v, vec3 l, vec3 albedo, float rough, float metal, float coat, float coatRough, vec3 sheenColor, float sheenRough, float irid, float iridIor, float thickness)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] shade(double[] n, double[] v, double[] l, double[] albedo, double roughness, double metallic, LayeredPbr.Layers layers)` | CPU-Referenz. | `n`: Normale (normalisiert)<br>`v`: Richtung zur Kamera<br>`l`: Richtung zum Licht<br>`albedo`: Basisfarbe<br>`roughness`: Rauheit<br>`metallic`: Metallizität<br>`layers`: Schichten | Radianz `(r, g, b)` | – |

## `LayeredPbr.Layers`

```text
static final record LayeredPbr.Layers
```

Schichtparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `coat` | `float` | Clearcoat-Faktor |
| `coatRoughness` | `float` | Lackrauheit |
| `sheenR` | `float` | Sheen rot |
| `sheenG` | `float` | Sheen grün |
| `sheenB` | `float` | Sheen blau |
| `sheenRoughness` | `float` | Sheen-Rauheit |
| `iridescence` | `float` | Iridescence-Faktor |
| `iridescenceIor` | `float` | Film-Brechungsindex |
| `thickness` | `float` | Filmdicke in Nanometern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layers(float coat, float coatRoughness, float sheenR, float sheenG, float sheenB, float sheenRoughness, float iridescence, float iridescenceIor, float thickness)` | – | `coat`<br>`coatRoughness`<br>`sheenR`<br>`sheenG`<br>`sheenB`<br>`sheenRoughness`<br>`iridescence`<br>`iridescenceIor`<br>`thickness` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LayeredPbr.Layers of(GltfMaterialExtensions e)` | Schichten aus den glTF-Faktoren (Filmdicke = Maximum, wie ohne Dickentextur). | `e`: Erweiterungsdaten | Schichtparameter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float coat()` | – | – | – | – |
| `float coatRoughness()` | – | – | – | – |
| `float sheenR()` | – | – | – | – |
| `float sheenG()` | – | – | – | – |
| `float sheenB()` | – | – | – | – |
| `float sheenRoughness()` | – | – | – | – |
| `float iridescence()` | – | – | – | – |
| `float iridescenceIor()` | – | – | – | – |
| `float thickness()` | – | – | – | – |

## `LayeredPsdLoader`

```text
final class LayeredPsdLoader
```

Lädt Ebenen aus Photoshop-PSD-Dateien (#1564) als `Document` mit Reihenfolge, Offsets, Deckkraft und Blend-Modus. Unterstützt 8-Bit-RGB(A) im PSD-Format (Version 1) mit unkomprimierten und PackBits-(RLE-)Kanälen. Ebenen liegen in Dateireihenfolge vor: Index 0 ist die unterste Ebene. Pixel werden als nicht-vormultiplizierte RGBA-Bytes (ARGB-`int`) gespeichert. Krita-`.kra`-Dateien und PSB (Version 2) sind nicht unterstützt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LayeredPsdLoader.Document load(byte[] data)` | Lädt ein PSD-Dokument aus Bytes. | `data`: Dateiinhalt | geladenes Dokument | `IllegalArgumentException`: bei falscher Signatur, nicht unterstützter Version/Farbtiefe oder abgeschnittenen Daten |

## `LayeredPsdLoader.Document`

```text
static final record LayeredPsdLoader.Document
```

Ein geladenes PSD-Dokument.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Dokumentbreite |
| `height` | `int` | Dokumenthöhe |
| `layers` | `List<LayeredPsdLoader.Layer>` | Ebenen von unten nach oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Document(int width, int height, List<LayeredPsdLoader.Layer> layers)` | – | `width`<br>`height`<br>`layers` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `List<LayeredPsdLoader.Layer> layers()` | – | – | – | – |

## `LayeredPsdLoader.Layer`

```text
static final record LayeredPsdLoader.Layer
```

Eine Ebene des Dokuments.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Ebenenname |
| `left` | `int` | x-Offset der Ebene im Dokument |
| `top` | `int` | y-Offset der Ebene im Dokument |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `opacity` | `int` | Deckkraft 0 bis 255 |
| `blendKey` | `String` | vierstelliger Blend-Modus-Schlüssel, z. B. `norm` oder `mul` |
| `visible` | `boolean` | `true`, wenn die Ebene sichtbar ist |
| `argb` | `int[]` | Pixel als ARGB, zeilenweise, Länge `width * height` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layer(String name, int left, int top, int width, int height, int opacity, String blendKey, boolean visible, int[] argb)` | Erzeugt eine Ebene mit defensiver Kopie der Pixel. | `name`<br>`left`<br>`top`<br>`width`<br>`height`<br>`opacity`<br>`blendKey`<br>`visible`<br>`argb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] argb()` | Liefert eine Kopie der Pixel. | – | ARGB-Pixel der Ebene | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int left()` | – | – | – | – |
| `int top()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int opacity()` | – | – | – | – |
| `String blendKey()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |

## `LedgeMantleMachine2D`

```text
final class LedgeMantleMachine2D
```

Ledge-Grab-, Hang- und Mantle-Bewegungsautomat (`#1047`) für 2D-Charaktere auf Basis von `PlatformerMotor2D`. Zustände: `State#GROUNDED`, `State#FALLING` (Luft, vom Motor gesteuert), `State#LEDGE_HANG` und `State#MANTLING` (Position vom Automaten gesteuert). Die Kantenerkennung ist ein Doppel-Raycast in Blickrichtung: ein oberer Strahl auf Kopfhöhe (`headMargin` über der Oberkante) muss frei sein, ein unterer Strahl im Greifbereich (`grabBand` unter der Oberkante) muss eine Wand treffen. Die Oberfläche der Kante wird danach per senkrechtem Strahl an der Wand bestimmt; zusätzlich muss oberhalb der Kante Platz zum Stehen sein. Ablauf: `FALLING -> LEDGE_HANG` (Einhängen, Körper an die Kante geschnappt, Geschwindigkeit null), Warten mindestens `hangMinTime`, dann Hochziehen per `climbPressed` nach `MANTLING` (erst senkrecht, dann waagrecht auf die Kante, Gesamtdauer `mantleDuration`) und schließlich `GROUNDED`. `dropPressed` lässt los und sperrt das Greifen für `regrabCooldown` Sekunden. Alles ist deterministisch und ohne Zufall.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LedgeMantleMachine2D(SolidWorld2D world, PlatformerMotor2D motor, LedgeMantleMachine2D.Config config)` | Erzeugt den Automaten. | `world`: Kollisionswelt (dieselbe wie die des Motors)<br>`motor`: Motor des Charakters<br>`config`: Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LedgeMantleMachine2D.State state()` | Aktueller Zustand. | – | Zustand | – |
| `LedgeMantleMachine2D.State update(double dt, double moveX, boolean jumpPressed, boolean climbPressed, boolean dropPressed)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in s<br>`moveX`: horizontale Eingabe<br>`jumpPressed`: Sprung im Frame des Tastendrucks<br>`climbPressed`: Hochziehen im Frame des Tastendrucks (nur im Hang wirksam)<br>`dropPressed`: Loslassen im Frame des Tastendrucks (nur im Hang wirksam) | Zustand nach dem Schritt | – |
| `double[] hangPosition()` | Hang-Position (Körper-Oberkante links) der letzten erkannten Kante. | – | `{x, y}` | – |
| `double[] mantleTarget()` | Zielposition (Körper-Oberkante links) des Hochziehens auf die Kante. | – | `{x, y}` | – |

## `LedgeMantleMachine2D.Config`

```text
static final record LedgeMantleMachine2D.Config
```

Parameter der Kantenerkennung und des Hochziehens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `reach` | `double` | Reichweite der Strahlen vor dem Körper in px |
| `headMargin` | `double` | Abstand des oberen Strahls über der Körperoberkante in px |
| `grabBand` | `double` | Tiefe des Greifbereichs unter der Körperoberkante in px |
| `hangDrop` | `double` | Abstand der Körperoberkante unter der Kantenoberfläche beim Hängen in px |
| `hangMinTime` | `double` | Mindestwartezeit im Hang in s |
| `mantleDuration` | `double` | Dauer des Hochziehens in s |
| `regrabCooldown` | `double` | Sperre nach dem Loslassen in s |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double reach, double headMargin, double grabBand, double hangDrop, double hangMinTime, double mantleDuration, double regrabCooldown)` | – | `reach`<br>`headMargin`<br>`grabBand`<br>`hangDrop`<br>`hangMinTime`<br>`mantleDuration`<br>`regrabCooldown` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LedgeMantleMachine2D.Config defaults()` | Standardwerte. | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double reach()` | – | – | – | – |
| `double headMargin()` | – | – | – | – |
| `double grabBand()` | – | – | – | – |
| `double hangDrop()` | – | – | – | – |
| `double hangMinTime()` | – | – | – | – |
| `double mantleDuration()` | – | – | – | – |
| `double regrabCooldown()` | – | – | – | – |

## `LedgeMantleMachine2D.State`

```text
static final enum LedgeMantleMachine2D.State
```

Zustände des Automaten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GROUNDED` | Auf dem Boden. |
| `FALLING` | In der Luft (Sprung oder Fall). |
| `LEDGE_HANG` | An einer Kante eingehängt und wartend. |
| `MANTLING` | Zieht sich auf die Kante hoch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LedgeMantleMachine2D.State[] values()` | – | – | – | – |
| `static LedgeMantleMachine2D.State valueOf(String name)` | – | `name` | – | – |

## `LensDropController`

```text
final class LensDropController
```

Wassertropfen auf der virtuellen Linse im Kamera-PostFX (Kapitel 4, `#1797`). Tropfen entstehen nur, solange die Kamera frei ist. Befindet sich die Kamera unter einem Dach der `RoofOcclusionMap`, werden keine Tropfen mehr erzeugt, und alle bestehenden Tropfen blenden ab dem Moment des Betretens linear innerhalb von `FADE_SECONDS` aus. Ein Tropfen, der kurz vor dem Betreten entstanden ist, verschwindet daher genauso rechtzeitig. Die Anzeige im Shader wird nicht gebaut. Dies ist das CPU-Modell von Erzeugung und Ausblendung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FADE_SECONDS` | `double` | `2.0` | Ausblendzeit beim Betreten eines überdachten Raumes in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LensDropController(RoofOcclusionMap roof)` | Erzeugt einen Controller. | `roof`: Dachkarte, die bestimmt, ob die Kamera überdacht ist | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void updateCamera(double time, double camX, double camY, double camZ)` | Aktualisiert den Überdachungszustand der Kamera. | `time`: aktuelle Zeit in Sekunden<br>`camX`: Kamera-X in Weltkoordinaten<br>`camY`: Kamera-Y in Weltkoordinaten<br>`camZ`: Kamera-Z in Weltkoordinaten | – | – |
| `boolean trySpawn(double time, double u, double v)` | Versucht einen Tropfen zu erzeugen. Unter einem Dach wird nichts erzeugt. | `time`: Erzeugungszeit<br>`u`: horizontale Position, normiert<br>`v`: vertikale Position, normiert | `true`, wenn der Tropfen erzeugt wurde | – |
| `double opacity(double time)` | Deckkraft eines Tropfens zur Zeit `time`. Ohne Überdachung bleibt sie 1; unter einem Dach fällt sie linear von 1 auf 0 innerhalb von `FADE_SECONDS` ab dem Betretungszeitpunkt. | `time`: Zeit in Sekunden | Deckkraft zwischen 0 und 1 | – |
| `double totalOpacity(double time)` | Summe der Deckkräfte aller gespeicherten Tropfen. Null bedeutet, dass die Linse keine Wirkung mehr zeigt. | `time`: Zeit in Sekunden | Summe der Deckkräfte | – |
| `int dropCount()` | Anzahl gespeicherter Tropfen. | – | Tropfenzahl | – |

## `LensDropController.Drop`

```text
static final record LensDropController.Drop
```

Ein Tropfen auf der Linse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `u` | `double` | horizontale Position auf der Linse, normiert |
| `v` | `double` | vertikale Position auf der Linse, normiert |
| `spawnTime` | `double` | Erzeugungszeit in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Drop(double u, double v, double spawnTime)` | – | `u`<br>`v`<br>`spawnTime` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double u()` | – | – | – | – |
| `double v()` | – | – | – | – |
| `double spawnTime()` | – | – | – | – |

## `LensEffectsPass`

```text
final class LensEffectsPass implements AutoCloseable
```

Objektiv-Nachbearbeitung: Verzeichnung, chromatische Aberration und Vignette, an die Brennweite gekoppelt (`#1689`). Divisionsmodell: `quelle = ausgabe / (1 + k·r²)` mit `r` in halben Bildhöhen. Die Umkehrung ist geschlossen lösbar. Picking bildet den Mauspunkt mit `toSource` auf die unverzerrte Szene ab, also mit derselben Abbildung wie der Shader; `toOutput` platziert Overlays. Grün ist der Referenzkanal.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LensEffectsPass()` | Übersetzt den Shader; benötigt einen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] toSource(LensEffectsPass.Lens lens, double x, double y)` | Ausgabepunkt nach Szenenpunkt (für Picking), Koordinaten in halben Bildhöhen um die Mitte. | `lens`: Objektiv<br>`x`: Ausgabe X<br>`y`: Ausgabe Y | Punkt in der unverzerrten Szene | – |
| `static double[] toOutput(LensEffectsPass.Lens lens, double x, double y)` | Exakte Umkehrung von `toSource` für alle im Bild sichtbaren Szenenpunkte. | `lens`: Objektiv<br>`x`: Szene X<br>`y`: Szene Y | Punkt im verzerrten Bild | – |
| `void render(int sceneTexture, int targetFbo, int width, int height, LensEffectsPass.Lens lens)` | Zeichnet die Szene durch das Objektiv. | `sceneTexture`: Szene (linear gefiltert)<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe<br>`lens`: Objektiv | – | – |
| `void close()` | – | – | – | – |

## `LensEffectsPass.Lens`

```text
static final record LensEffectsPass.Lens
```

Objektivparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `k` | `double` | Verzeichnungskoeffizient (`< 0` Tonne, `> 0` Kissen) |
| `chroma` | `double` | radialer Farbversatz |
| `tanHalfFov` | `double` | Tangens des halben vertikalen Bildwinkels |
| `vignette` | `double` | Stärke der cos⁴-Vignette in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lens(double k, double chroma, double tanHalfFov, double vignette)` | – | `k`<br>`chroma`<br>`tanHalfFov`<br>`vignette` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LensEffectsPass.Lens forFocalLength(double focalMm, double strength, double aspect)` | Leitet die Werte aus der Brennweite ab (Kleinbild, 24 mm Sensorhöhe; unter 40 mm Tonne). | `focalMm`: Brennweite in Millimetern<br>`strength`: Effektstärke in `[0, 1]`<br>`aspect`: Breite durch Höhe | Objektiv mit über das ganze Bild monotoner Verzeichnung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double k()` | – | – | – | – |
| `double chroma()` | – | – | – | – |
| `double tanHalfFov()` | – | – | – | – |
| `double vignette()` | – | – | – | – |

## `LensFlareVisibility`

```text
final class LensFlareVisibility
```

Prozedurale Blendenflecken ohne Sprite-Platzierung (`#1766`, CPU-Modell): Die Sichtbarkeit der Flares ist proportional zum Anteil unverdeckter Licht-Pixel im Tiefenpuffer; Geisterpositionen liegen auf der Achse Lichtquelle–Bildmitte.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double unoccludedFraction(boolean[] lightMask, float[] lightDepth, float[] sceneDepth)` | Berechnet den Anteil der Licht-Pixel, die nicht vom Szenen-Tiefenpuffer verdeckt werden. Ein Licht-Pixel ist unverdeckt, wenn seine Tiefe kleiner oder gleich der Szenentiefe ist (näher oder gleich). | `lightMask`: `true` für Pixel, die eine Lichtquelle zeigen<br>`lightDepth`: Tiefe der Lichtquelle je Pixel (gleiche Länge wie `lightMask`)<br>`sceneDepth`: Tiefe der Szene je Pixel (gleiche Länge wie `lightMask`) | Anteil unverdeckter Licht-Pixel in `[0, 1]`; `0` wenn keine Lichtquelle sichtbar ist | `IllegalArgumentException`: wenn die Arrays unterschiedlich lang sind |
| `static double flareAlpha(double unoccludedFraction, double maxAlpha)` | Skaliert die Flare-Deckkraft proportional zur unverdeckten Fläche. | `unoccludedFraction`: Anteil aus `unoccludedFraction(boolean[], float[], float[])`<br>`maxAlpha`: Deckkraft bei voll sichtbarer Lichtquelle in `[0, 1]` | Flare-Deckkraft in `[0, maxAlpha]` | – |
| `static double[][] ghostPositions(double lightX, double lightY, double centerX, double centerY, int count)` | Berechnet Geisterpositionen entlang der Achse Lichtquelle–Bildmitte, ohne manuelle Platzierung. Geist `k` (ab 0) liegt bei `center + (center - light) * factor(k)`, mit `factor(k) = 0.5 + 0.35 k`. | `lightX`: Lichtquelle X in Pixeln<br>`lightY`: Lichtquelle Y in Pixeln<br>`centerX`: Bildmitte X in Pixeln<br>`centerY`: Bildmitte Y in Pixeln<br>`count`: Anzahl der Geister (`>= 0`) | Array aus `[x, y]`-Paaren | `IllegalArgumentException`: wenn `count` negativ ist |

## `LetterboxCameraSync`

```text
final class LetterboxCameraSync
```

Koppelt Kinobalken (`#1765`) an VirtualCamera-Übergänge: Ein Shot startet Kamerafahrt und Balkenanimation mit derselben Dauer. Dialog-Anker und Skip-Button liegen immer im Bereich zwischen den Balken.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOGICAL_WIDTH` | `float` | `1920.0` | Logische Breite des Referenz-Viewports in Pixeln. |
| `LOGICAL_HEIGHT` | `float` | `1080.0` | Logische Höhe des Referenz-Viewports in Pixeln. |
| `CINEMASCOPE_RATIO` | `double` | `2.39` | Seitenverhältnis des Kinoformats 2.39:1. |
| `CINEMASCOPE_BAR_HEIGHT` | `float` | `138.32635` | Balkenhöhe oben und unten für 2.39:1 bei 1920x1080 in logischen Pixeln. |
| `SAFE_MARGIN` | `float` | `16.0` | Abstand der Textbox und des Skip-Buttons zum unteren Balken in logischen Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LetterboxCameraSync(CinematicLetterboxController letterbox, CameraDirectorPresets camera)` | Erzeugt die Kopplung um vorhandene Balken- und Kamera-Controller. | `letterbox`: Balken-Controller<br>`camera`: Kamera-Director | `NullPointerException`: wenn ein Argument `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startShot(CameraDirectorPresets.CameraState target, double seconds)` | Startet einen Shot: Kamera fährt zum Ziel und die Balken fahren ins 2.39:1-Format, beide über `seconds`. | `target`: Kamerazustand am Ende des Übergangs<br>`seconds`: Dauer des Übergangs in Sekunden (`>= 0`) | – | `IllegalArgumentException`: wenn `seconds` negativ oder nicht endlich ist |
| `void update(double deltaSeconds)` | Treibt Kamera und Balken um `deltaSeconds` voran. | `deltaSeconds`: Zeitschritt in Sekunden | – | – |
| `Rect2f textBoxRect(float boxHeight)` | Berechnet die Textbox-Fläche am unteren Rand des freien Bereichs zwischen den aktuellen Balken. | `boxHeight`: gewünschte Höhe der Textbox in logischen Pixeln | Rechteck der Textbox; liegt vollständig zwischen den Balken, falls sie hineinpasst | – |
| `Rect2f skipButtonRect(float size)` | Berechnet die Skip-Button-Fläche in der oberen rechten Ecke des freien Bereichs. | `size`: Kantenlänge des quadratischen Buttons in logischen Pixeln | Rechteck des Skip-Buttons | – |
| `CinematicLetterboxController letterbox()` | Liefert den aktuell gültigen Balken-Controller. | – | Balken-Controller | – |

## `LightCookieProjection`

```text
final record LightCookieProjection
```

Projektion einer 2D-Maskentextur (Gobo/Cookie) durch Spot- und Richtungslichter im 3D-Raum (`#1668`). Spots teilen perspektivisch durch die Tiefe entlang der Lichtachse, Richtungslichter projizieren orthografisch; dadurch bleibt das Muster auf beliebig geneigten Flächen unverzerrt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Lichtposition (bei Richtungslicht: Ursprung des Musters) |
| `direction` | `Vec3` | normierte Strahlrichtung |
| `right` | `Vec3` | normierte u-Achse, senkrecht zu `direction` |
| `up` | `Vec3` | normierte v-Achse |
| `halfExtent` | `double` | Spot: `tan` des halben Öffnungswinkels; Richtungslicht: halbe Kantenlänge in Metern |
| `directional` | `boolean` | `true` für Richtungslicht |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"uniform sampler2D uCookie; uniform vec3 uCookiePos; uniform vec3 uCookieDir; uniform vec3 uCookieRight; uniform vec3 uCookieUp; uniform float uCookieExtent; uniform int uCookieDirectional; float cookie(vec3 p) { vec3 rel = p - uCookiePos; float z = dot(rel, uCookieDir); if (uCookieDirectional == 0 && z <= 0.0) { return 0.0; } float scale = uCookieDirectional == 0 ? z * uCookieExtent : uCookieExtent; vec2 uv = vec2(dot(rel, uCookieRight), dot(rel, uCookieUp)) / scale * 0.5 + 0.5; if (any(lessThan(uv, vec2(0.0))) \|\| any(greaterThan(uv, vec2(1.0)))) { return 0.0; } return textureLod(uCookie, uv, 0.0).r; } "` | GLSL-Baustein: `float cookie(vec3 p)` liefert den Maskenwert, außerhalb des Kegels 0. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightCookieProjection(Vec3 position, Vec3 direction, Vec3 right, Vec3 up, double halfExtent, boolean directional)` | – | `position`<br>`direction`<br>`right`<br>`up`<br>`halfExtent`<br>`directional` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] uv(Vec3 p)` | Textur-UV eines Weltpunkts. | `p`: Weltpunkt | `{u, v}` oder `null` außerhalb der Projektion bzw. hinter dem Spot | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Vec3 direction()` | – | – | – | – |
| `Vec3 right()` | – | – | – | – |
| `Vec3 up()` | – | – | – | – |
| `double halfExtent()` | – | – | – | – |
| `boolean directional()` | – | – | – | – |

## `LightGrid2D`

```text
final class LightGrid2D
```

Gekacheltes 2D-Light-Clustering (`#1457`): bis zu `{@value #MAX_LIGHTS}` Lichter in `{@value #TILE}`²-Kacheln. Die Zuordnung läuft auf der CPU (Compute-Shader gibt es erst ab GL 4.3); der Light-Pass liest Lichter, Kacheln und Indizes aus 2D-Datentexturen (`texelFetch`, damit nach GLSL ES 300 übersetzbar). Ein Licht sind `{@value #STRIDE}` Floats `x, y, radius, r, g, b` in Framebuffer-Pixeln (Ursprung unten links), Abfall `(1 − (d/r)²)²`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TILE` | `int` | `16` | Kachelkante in Pixeln. |
| `MAX_LIGHTS` | `int` | `1024` | Größte Lichterzahl. |
| `STRIDE` | `int` | `6` | Floats je Licht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightGrid2D(int width, int height)` | Erzeugt ein Gitter für ein Zielbild. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | `IllegalArgumentException`: bei nicht positiver Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bin(float[] data, int count)` | Ordnet die Lichter den Kacheln zu (Kreis gegen Kachelrechteck). | `data`: Lichtdaten, `{@value #STRIDE}` Floats je Licht<br>`count`: Zahl der Lichter | – | `IllegalArgumentException`: bei mehr als `{@value #MAX_LIGHTS}` Lichtern oder zu kurzem Array |
| `int[] lightsInTile(int tileX, int tileY)` | Lichter einer Kachel. | `tileX`: Kachelspalte<br>`tileY`: Kachelzeile | Lichtindizes | – |
| `float[] shade(int x, int y)` | CPU-Referenz des Light-Pass für ein Pixel. | `x`: Spalte<br>`y`: Zeile (0 = unten) | lineare RGB-Summe | – |

## `LightGrid2D.GlPass`

```text
static final class LightGrid2D.GlPass implements AutoCloseable
```

GL-4.1-Light-Pass; benötigt einen aktiven Kontext und zeichnet in das gebundene Framebuffer-Objekt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Kompiliert Shader und legt die Datentexturen an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(LightGrid2D grid)` | Lädt die Zuordnung hoch und zeichnet den Light-Pass. | `grid`: zuvor mit `LightGrid2D#bin` gefülltes Gitter | – | – |
| `void close()` | – | – | – | – |

## `Lighting2DSystem`

```text
final class Lighting2DSystem
```

2D point-lighting and optional normal-map (`*_n.png`) shading system for atmospheric night, lantern, and fireplace interior scenes.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIGHTING_2D_FRAGMENT_SHADER` | `String` | `"#version 330 core in vec2 vTexCoord; uniform sampler2D uAlbedoTex; uniform sampler2D uNormalTex; uniform int uHasNormalMap; uniform vec3 uAmbientColor; uniform int uLightCount; uniform vec4 uLightPosRadius[8]; uniform vec4 uLightColorIntensity[8]; uniform vec2 uCanvasSize; out vec4 fragColor; void main() { vec4 albedo = texture(uAlbedoTex, vTexCoord); vec3 normal = uHasNormalMap != 0 ? normalize(texture(uNormalTex, vTexCoord).xyz * 2.0 - 1.0) : vec3(0.0, 0.0, 1.0); vec2 fragPx = vTexCoord * uCanvasSize; vec3 accum = uAmbientColor; for (int i = 0; i < min(uLightCount, 8); i++) { vec2 lightPos = uLightPosRadius[i].xy; float radius = max(uLightPosRadius[i].z, 1.0); vec3 lightDir = vec3((lightPos - fragPx) / radius, 0.45); float distRatio = clamp(length(lightPos - fragPx) / radius, 0.0, 1.0); float att = (1.0 - distRatio) * (1.0 - distRatio); float ndl = max(dot(normal, normalize(lightDir)), 0.0); accum += uLightColorIntensity[i].rgb * (uLightColorIntensity[i].w * att * ndl); } fragColor = vec4(albedo.rgb * accum, albedo.a); } "` | GLSL 3.30 Core fragment shader supporting up to 8 dynamic 2D point lights + normal maps. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lighting2DSystem()` | Creates a `Lighting2DSystem` with soft moonlit interior ambient light. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path resolveNormalMapPath(Path baseAssetPath)` | Resolves the conventional normal-map path (`foo.png -> foo_n.png`) alongside a base sprite. | `baseAssetPath`: base image path | normal-map sibling path | – |
| `void putLight(Lighting2DSystem.PointLight2D light)` | Adds or replaces a `PointLight2D` by its `PointLight2D#id()`. | `light`: point light descriptor | – | – |
| `boolean removeLight(String id)` | Removes a light by ID. | `id`: light identifier | `true` if removed | – |
| `void clearLights()` | Removes all registered lights. | – | – | – |
| `void setAmbientColor(float r, float g, float b)` | Configures the ambient base illumination RGB multiplier. | `r`: ambient red (`>= 0`)<br>`g`: ambient green (`>= 0`)<br>`b`: ambient blue (`>= 0`) | – | – |
| `List<Lighting2DSystem.PointLight2D> getLights()` | Returns an immutable snapshot of active lights. | – | unmodifiable list of `PointLight2D` | – |
| `void update(double dt)` | Advances internal flicker clock by `dt` seconds. | `dt`: frame delta in seconds | – | – |
| `float evaluateFlickerIntensity(Lighting2DSystem.PointLight2D light)` | Evaluates instantaneous effective intensity of a light at the current flicker clock. | `light`: point light | modulated intensity (`>= 0`) | – |
| `float[] evaluateIrradianceAt(float surfaceX, float surfaceY, float normalX, float normalY, float normalZ)` | Evaluates final lit RGB radiance `[r, g, b]` at a surface coordinate and unit normal. | `surfaceX`: surface X in logical pixels<br>`surfaceY`: surface Y in logical pixels<br>`normalX`: normal X in `[-1, 1]`<br>`normalY`: normal Y in `[-1, 1]`<br>`normalZ`: normal Z in `[0, 1]` | accumulated RGB radiance `[r, g, b]` | – |

## `Lighting2DSystem.PointLight2D`

```text
static final record Lighting2DSystem.PointLight2D
```

Immutable 2D point light descriptor with optional sinusoidal flicker modulation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique light identifier |
| `x` | `float` | light X coordinate in logical canvas space |
| `y` | `float` | light Y coordinate in logical canvas space |
| `radius` | `float` | attenuation radius in pixels (`> 0`) |
| `intensity` | `float` | nominal brightness multiplier (`>= 0`) |
| `colorRgb` | `float[]` | straight RGB tint `[r, g, b]` |
| `flickerAmplitude` | `float` | normalized flicker amplitude in `[0, 1]` |
| `flickerHz` | `float` | flicker frequency in Hz (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointLight2D(String id, float x, float y, float radius, float intensity, float[] colorRgb, float flickerAmplitude, float flickerHz)` | Validates parameters and clones color array. | `id`<br>`x`<br>`y`<br>`radius`<br>`intensity`<br>`colorRgb`<br>`flickerAmplitude`<br>`flickerHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] colorRgb()` | Returns a defensive copy of the RGB tint. | – | 3-element RGB array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float radius()` | – | – | – | – |
| `float intensity()` | – | – | – | – |
| `float flickerAmplitude()` | – | – | – | – |
| `float flickerHz()` | – | – | – | – |

## `LightmapBvh`

```text
final class LightmapBvh
```

Bounding-Volume-Hierarchie über Dreiecke für den `PathTracedLightmapBaker` (`#4643`): Median-Split an der längsten Achse, Blätter mit höchstens zwei Dreiecken, iterative Traversierung mit Stack. Doppelte Genauigkeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightmapBvh(double[] triangles)` | Baut die Hierarchie. | `triangles`: Dreiecke, je 9 Doubles (`v0, v1, v2` mit je x, y, z) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Liefert die Zahl der Dreiecke. | – | Anzahl | – |
| `int nodeCount()` | Liefert die Zahl der Knoten. | – | Anzahl | – |
| `int closestHit(double ox, double oy, double oz, double dx, double dy, double dz, double tMax, double[] outT)` | Sucht das nächste Dreieck entlang eines Strahls. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x (normalisiert)<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`tMax`: maximale Strahllänge<br>`outT`: `outT[0]` erhält die Trefferdistanz | Dreiecksindex oder -1 | – |
| `boolean occluded(double ox, double oy, double oz, double dx, double dy, double dz, double tMax)` | Prüft, ob entlang des Strahls irgendein Dreieck liegt. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`tMax`: maximale Strahllänge | `true` bei Verdeckung | – |
| `int closestHitBruteForce(double ox, double oy, double oz, double dx, double dy, double dz, double tMax, double[] outT)` | Referenz ohne Hierarchie (alle Dreiecke) zur Prüfung der Traversierung. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`dx`: Richtung x<br>`dy`: Richtung y<br>`dz`: Richtung z<br>`tMax`: maximale Strahllänge<br>`outT`: `outT[0]` erhält die Trefferdistanz | Dreiecksindex oder -1 | – |

## `LightmapSeamFixer`

```text
final class LightmapSeamFixer
```

Lightmap-Seam-Stitching mittels Least-Squares-Optimierung (`#4685`). Erkennt geteilte 3D-Kanten, die im Lightmap-UV-Raum auf verschiedenen Chart-Rändern liegen, und löst je Farbkanal (R, G, B) ein dünnbesetztes lineares Gleichungssystem mit konjugierten Gradienten: (lambdaData \* I + lambdaSmooth \* L + lambdaSeam \* S^T S) \* delta = -lambdaSeam \* S^T (S \* b) Dabei ist `b` die Ausgangs-Lightmap, `delta = x - b` die Korrektur, `L` der 4-Nachbarn-Laplace-Operator (erhält innere Helligkeitsverläufe) und `S` der bilineare Naht-Differenz-Operator über alle Naht-Abtastpunkte. Das Ergebnis eliminiert sichtbare Luminanzsprünge entlang von UV-Nähten, ohne die übrige Lightmap sichtbar zu verfälschen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DATA_WEIGHT` | `double` | `1.0` | Standardgewicht der Daten-Treue. |
| `DEFAULT_SMOOTH_WEIGHT` | `double` | `4.0` | Standardgewicht der Gradienten-Glättung. |
| `DEFAULT_SEAM_WEIGHT` | `double` | `4000.0` | Standardgewicht der Naht-Angleichung. |
| `DEFAULT_MAX_ITERATIONS` | `int` | `300` | Standard-Iterationslimit für das CG-Verfahren. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightmapSeamFixer()` | Erzeugt einen `LightmapSeamFixer` mit Standardgewichten. | – | – |
| `LightmapSeamFixer(double dataWeight, double smoothWeight, double seamWeight, int maxIterations)` | Erzeugt einen `LightmapSeamFixer` mit benutzerdefinierten Optimierungsgewichten. | `dataWeight`: Gewicht der Originaltreue (`> 0`)<br>`smoothWeight`: Gewicht der Gradienten-Erhaltung (`>= 0`)<br>`seamWeight`: Gewicht der Naht-Gleichheitsbedingung (`> 0`)<br>`maxIterations`: maximale CG-Iterationen je Kanal (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LightmapSeamFixer.SeamEdge> findSeamEdges(float[] positions, float[] uvs, int[] indices)` | Extrahiert alle UV-Nahtkantenpaare eines 3D-Meshes: Kanten mit identischen 3D-Endpunkten, deren Lightmap-UVs voneinander abweichen. | `positions`: Vertex-Positionen (`vertexCount * 3`)<br>`uvs`: Lightmap-UV-Koordinaten (`vertexCount * 2`)<br>`indices`: Dreiecksindizes (durch 3 teilbar) | Liste gefundener Nahtkantenpaare | – |
| `LightmapSeamFixer.Result stitch(float[] rgb, int width, int height, List<LightmapSeamFixer.SeamEdge> seams)` | Optimiert eine lineare RGB-Lightmap entlang der angegebenen UV-Nahtkanten. | `rgb`: Eingangs-Lightmap (`width * height * 3`)<br>`width`: Breite in Texeln<br>`height`: Höhe in Texeln<br>`seams`: UV-Nahtkantenpaare | Ergebnis mit korrigierter Lightmap und Vorher-/Nachher-Luminanzdifferenz | – |
| `static float measureMaxSeamLuminanceDiff(float[] rgb, int width, int height, List<LightmapSeamFixer.SeamEdge> seams)` | Misst die maximale relative Luminanzdifferenz über alle Nahtkantenpaare. | `rgb`: lineare RGB-Lightmap (`width * height * 3`)<br>`width`: Breite in Texeln<br>`height`: Höhe in Texeln<br>`seams`: UV-Nahtkantenpaare | maximale relative Differenz `\|L_A - L_B\| / max(L_A, L_B, eps)` | – |

## `LightmapSeamFixer.Result`

```text
static final record LightmapSeamFixer.Result
```

Ergebnis des Seam-Stitchings.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stitchedRgb` | `float[]` | korrigierte lineare RGB-Lightmap (`width * height * 3`) |
| `maxRelativeDiffBefore` | `float` | maximale relative Luminanzdifferenz entlang der Nähte vor der Korrektur |
| `maxRelativeDiffAfter` | `float` | maximale relative Luminanzdifferenz entlang der Nähte nach der Korrektur |
| `seamSampleCount` | `int` | Anzahl optimierter Naht-Abtastpunkte |
| `cgIterations` | `int` | durchgeführte CG-Iterationen über alle drei Farbkanäle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(float[] stitchedRgb, float maxRelativeDiffBefore, float maxRelativeDiffAfter, int seamSampleCount, int cgIterations)` | Kopiert das Ausgabearray defensiv. | `stitchedRgb`<br>`maxRelativeDiffBefore`<br>`maxRelativeDiffAfter`<br>`seamSampleCount`<br>`cgIterations` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] stitchedRgb()` | Liefert eine defensive Kopie der korrigierten RGB-Lightmap. | – | RGB-Floats (`width * height * 3`) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float maxRelativeDiffBefore()` | – | – | – | – |
| `float maxRelativeDiffAfter()` | – | – | – | – |
| `int seamSampleCount()` | – | – | – | – |
| `int cgIterations()` | – | – | – | – |

## `LightmapSeamFixer.SeamEdge`

```text
static final record LightmapSeamFixer.SeamEdge
```

Paar zweier UV-Kanten, die derselben 3D-Kante auf verschiedenen Lightmap-Charts entsprechen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `u0A` | `float` | Start-U auf Seite A |
| `v0A` | `float` | Start-V auf Seite A |
| `u1A` | `float` | End-U auf Seite A |
| `v1A` | `float` | End-V auf Seite A |
| `u0B` | `float` | Start-U auf Seite B (entspricht Startpunkt von A in 3D) |
| `v0B` | `float` | Start-V auf Seite B |
| `u1B` | `float` | End-U auf Seite B (entspricht Endpunkt von A in 3D) |
| `v1B` | `float` | End-V auf Seite B |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SeamEdge(float u0A, float v0A, float u1A, float v1A, float u0B, float v0B, float u1B, float v1B)` | – | `u0A`<br>`v0A`<br>`u1A`<br>`v1A`<br>`u0B`<br>`v0B`<br>`u1B`<br>`v1B` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float u0A()` | – | – | – | – |
| `float v0A()` | – | – | – | – |
| `float u1A()` | – | – | – | – |
| `float v1A()` | – | – | – | – |
| `float u0B()` | – | – | – | – |
| `float v0B()` | – | – | – | – |
| `float u1B()` | – | – | – | – |
| `float v1B()` | – | – | – | – |

## `LightProbeBaker`

```text
final class LightProbeBaker
```

CPU-Referenz des Light-Probe-Bakens (`#3850`): projiziert die Strahldichte einer `LightProbeScene` über Fibonacci-Richtungen auf L2-Spherical-Harmonics. Der GPU-Pfad `LightProbeGlBaker` verwendet dieselben Richtungen und Formeln.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DIRECTIONS` | `int` | `512` | Standard-Strahlenzahl je Probe. |
| `GOLDEN_ANGLE` | `double` | `2.399963229728653` | Goldener Winkel in Radiant. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] direction(int i, int n)` | Fibonacci-Richtung `i` von `n` auf der Einheitskugel. | `i`: Index `0 ≤ i < n`<br>`n`: Gesamtzahl | normierte Richtung `[x, y, z]` | – |
| `static double[] basis(double x, double y, double z)` | Reelle SH-Basis bis L2 (Reihenfolge `Y00, Y1-1, Y10, Y11, Y2-2, Y2-1, Y20, Y21, Y22`). | `x`: Richtung X (normiert)<br>`y`: Richtung Y<br>`z`: Richtung Z | 9 Basiswerte | – |
| `static double[] bakeProbe(LightProbeScene scene, double x, double y, double z, int directions)` | Backt eine einzelne Probe. | `scene`: Szene<br>`x`: Probenposition X<br>`y`: Probenposition Y<br>`z`: Probenposition Z<br>`directions`: Strahlenzahl | 27 Koeffizienten (`coefficient · 3 + channel`) | – |
| `static void bake(LightProbeGrid grid, LightProbeScene scene, int directions)` | Backt das gesamte Gitter auf der CPU; Probes in Geometrie werden aufgefüllt. | `grid`: Gitter<br>`scene`: Szene<br>`directions`: Strahlenzahl je Probe | – | – |

## `LightProbeGlBaker`

```text
final class LightProbeGlBaker
```

GPU-Baker für Light-Probe-Gitter (`#3850`) auf OpenGL 3.3/4.1 (ohne Compute): ein Fullscreen-Draw in eine `RGBA32F`-Textur, ein Fragment je (Probe, SH-Koeffizient). Der Shader integriert `LightProbeBaker#DEFAULT_DIRECTIONS` Fibonacci-Strahlen gegen die analytische `LightProbeScene`. Die Textur ist `9 · countX` breit und `countY · countZ` hoch (Koeffizient = `x % 9`). Ein aktueller GL-Kontext ist erforderlich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core #define MAXP 8 uniform ivec3 uCount; uniform vec3 uOrigin; uniform vec3 uSpacing; uniform int uDirs; uniform vec3 uZenith; uniform vec3 uHorizon; uniform vec3 uGround; uniform vec3 uSunDir; uniform vec3 uSunColor; uniform int uSphereCount; uniform vec4 uSphere[MAXP]; uniform vec3 uSphereAlbedo[MAXP]; uniform vec3 uSphereEmit[MAXP]; uniform int uBoxCount; uniform vec3 uBoxMin[MAXP]; uniform vec3 uBoxMax[MAXP]; uniform vec3 uBoxAlbedo[MAXP]; uniform vec3 uBoxEmit[MAXP]; out vec4 oColor; vec3 sky(vec3 d) { vec3 far = d.y >= 0.0 ? uZenith : uGround; float glow = 0.25 * pow(max(dot(d, uSunDir), 0.0), 8.0); return uHorizon + (far - uHorizon) * abs(d.y) + uSunColor * glow; } vec3 radiance(vec3 o, vec3 d) { float best = 1e30; vec3 albedo = vec3(0.0); vec3 emit = vec3(0.0); vec3 n = vec3(0.0); bool hit = false; for (int s = 0; s < uSphereCount; s++) { vec3 oc = o - uSphere[s].xyz; float b = dot(oc, d); float c = dot(oc, oc) - uSphere[s].w * uSphere[s].w; float disc = b * b - c; if (disc < 0.0) { continue; } float t = -b - sqrt(disc); if (t > 1e-4 && t < best) { best = t; hit = true; albedo = uSphereAlbedo[s]; emit = uSphereEmit[s]; n = (oc + t * d) / uSphere[s].w; } } vec3 sd = vec3(abs(d.x) < 1e-8 ? (d.x < 0.0 ? -1e-8 : 1e-8) : d.x, abs(d.y) < 1e-8 ? (d.y < 0.0 ? -1e-8 : 1e-8) : d.y, abs(d.z) < 1e-8 ? (d.z < 0.0 ? -1e-8 : 1e-8) : d.z); for (int b = 0; b < uBoxCount; b++) { vec3 t1 = (uBoxMin[b] - o) / sd; vec3 t2 = (uBoxMax[b] - o) / sd; vec3 tn3 = min(t1, t2); float tn = max(max(tn3.x, tn3.y), tn3.z); vec3 tf3 = max(t1, t2); float tf = min(min(tf3.x, tf3.y), tf3.z); if (tn <= tf && tn > 1e-4 && tn < best) { best = tn; hit = true; albedo = uBoxAlbedo[b]; emit = uBoxEmit[b]; if (tn == tn3.x) { n = vec3(-sign(sd.x), 0.0, 0.0); } else if (tn == tn3.y) { n = vec3(0.0, -sign(sd.y), 0.0); } else { n = vec3(0.0, 0.0, -sign(sd.z)); } } } if (!hit) { return sky(d); } return emit + albedo * (sky(n) + uSunColor * max(dot(n, uSunDir), 0.0)); } float basis(int c, vec3 d) { if (c == 0) return 0.282095; if (c == 1) return 0.488603 * d.y; if (c == 2) return 0.488603 * d.z; if (c == 3) return 0.488603 * d.x; if (c == 4) return 1.092548 * d.x * d.y; if (c == 5) return 1.092548 * d.y * d.z; if (c == 6) return 0.315392 * (3.0 * d.z * d.z - 1.0); if (c == 7) return 1.092548 * d.x * d.z; return 0.546274 * (d.x * d.x - d.y * d.y); } void main() { ivec2 px = ivec2(gl_FragCoord.xy); int c = px.x % 9; int ix = px.x / 9; int iy = px.y % uCount.y; int iz = px.y / uCount.y; vec3 pos = uOrigin + vec3(ix, iy, iz) * uSpacing; vec3 acc = vec3(0.0); for (int i = 0; i < uDirs; i++) { float y = 1.0 - (float(i) + 0.5) * 2.0 / float(uDirs); float r = sqrt(max(0.0, 1.0 - y * y)); float phi = float(i) * 2.399963229728653; vec3 d = vec3(cos(phi) * r, y, sin(phi) * r); acc += radiance(pos, d) * basis(c, d); } oColor = vec4(acc * (4.0 * 3.14159265358979 / float(uDirs)), 1.0); } "` | Fragment-Shader: SH-Projektion der Strahldichte (gleiche Formeln wie `LightProbeScene`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void bake(LightProbeGrid grid, LightProbeScene scene, int directions)` | Backt das Gitter auf der GPU und liest das Ergebnis zurück; Probes in Geometrie werden aufgefüllt. | `grid`: Gitter (wird beschrieben)<br>`scene`: Szene<br>`directions`: Strahlenzahl je Probe | – | `IllegalStateException`: bei Shader-/FBO-Fehlern |

## `LightProbeGrid`

```text
final class LightProbeGrid
```

Regelmäßiges Gitter von L2-Spherical-Harmonics-Light-Probes über einer Welt-Zelle (`#3850`). Je Probe stehen 9 SH-Koeffizienten à RGB (Layout `probe * 27 + coefficient * 3 + channel`) im `coefficients()`-Feld. Die Probes werden automatisch zellzentriert über die Zelle verteilt (`forCell`); Probes in fester Geometrie bleiben ungültig und werden mit `fillInvalid()` aus gültigen Nachbarn aufgefüllt, damit beim Durchlaufen keine schwarzen Löcher entstehen. `diffuse` interpoliert trilinear und faltet mit dem Cosinus-Kernel.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COEFFS` | `int` | `9` | SH-Koeffizienten je Probe (L2). |
| `STRIDE` | `int` | `27` | Floats je Probe (`9 × RGB`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightProbeGrid(double originX, double originY, double originZ, double spacingX, double spacingY, double spacingZ, int countX, int countY, int countZ)` | Erzeugt ein Gitter mit expliziten Abständen. | `originX`: Position der Probe `(0,0,0)` X<br>`originY`: Position der Probe `(0,0,0)` Y<br>`originZ`: Position der Probe `(0,0,0)` Z<br>`spacingX`: Abstand in X<br>`spacingY`: Abstand in Y<br>`spacingZ`: Abstand in Z<br>`countX`: Probes in X<br>`countY`: Probes in Y<br>`countZ`: Probes in Z | `IllegalArgumentException`: wenn eine Anzahl `< 1` oder ein Abstand `<= 0` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LightProbeGrid forCell(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int countX, int countY, int countZ)` | Platziert Probes automatisch zellzentriert in einer Welt-Zelle. | `minX`: Zelle: kleinste X-Koordinate<br>`minY`: Zelle: kleinste Y-Koordinate<br>`minZ`: Zelle: kleinste Z-Koordinate<br>`maxX`: Zelle: größte X-Koordinate<br>`maxY`: Zelle: größte Y-Koordinate<br>`maxZ`: Zelle: größte Z-Koordinate<br>`countX`: Probes in X<br>`countY`: Probes in Y<br>`countZ`: Probes in Z | Gitter (noch ungebacken) | – |
| `int countX()` | Probes in X. | – | Anzahl | – |
| `int countY()` | Probes in Y. | – | Anzahl | – |
| `int countZ()` | Probes in Z. | – | Anzahl | – |
| `int probeCount()` | Gesamtzahl der Probes. | – | `countX · countY · countZ` | – |
| `int index(int i, int j, int k)` | Linearer Index einer Probe. | `i`: X-Index<br>`j`: Y-Index<br>`k`: Z-Index | Index (`(k · countY + j) · countX + i`) | – |
| `double[] position(int index)` | Weltposition einer Probe. | `index`: linearer Index | `[x, y, z]` | – |
| `float[] coefficients()` | Rohdaten der SH-Koeffizienten (Layout `probe · 27 + coefficient · 3 + channel`). | – | Feld (direkt, nicht kopiert) | – |
| `void setProbe(int index, double[] sh27)` | Setzt die 27 Koeffizienten einer Probe und markiert sie als gültig. | `index`: linearer Index<br>`sh27`: Koeffizienten (`9 × RGB`) | – | – |
| `void markInvalid(int index)` | Markiert eine Probe als ungültig (liegt in Geometrie). | `index`: linearer Index | – | – |
| `boolean isValid(int index)` | Gibt an, ob eine Probe gebacken und gültig ist. | `index`: linearer Index | `true`, wenn gültig | – |
| `int fillInvalid()` | Füllt ungültige Probes schichtweise mit dem Mittel ihrer bereits gültigen Nachbarn (6er-Nachbarschaft). | – | Anzahl aufgefüllter Probes | `IllegalStateException`: wenn keine einzige Probe gültig ist |
| `double[] diffuse(double x, double y, double z, double nx, double ny, double nz)` | Diffuse Beleuchtung (Irradiance / π, je Kanal `>= 0`) an einer Position für eine Flächennormale; die Koeffizienten werden trilinear interpoliert und mit dem Cosinus-Kernel gefaltet. | `x`: Position X<br>`y`: Position Y<br>`z`: Position Z<br>`nx`: Normale X (normiert)<br>`ny`: Normale Y<br>`nz`: Normale Z | RGB | – |

## `LightProbeScene`

```text
final class LightProbeScene
```

Analytische Strahlungs-Szene für das Baken von Light-Probes (`#3850`): Himmelsverlauf mit weichem Sonnenschein, Kugeln und Quader (Wände) mit Albedo und Emission. Dieselbe Szene liest die CPU-Referenz (`LightProbeBaker`) und der GPU-Shader (`LightProbeGlBaker`); beide rechnen mit denselben Formeln. Getroffene Flächen strahlen `Emission + Albedo · (Himmel(n) + Sonne · max(n·s, 0))` ab (ein Bounce als Näherung der indirekten Beleuchtung).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PRIMITIVES` | `int` | `8` | Höchstzahl je Primitivtyp (Größe der Shader-Uniform-Arrays). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightProbeScene(LightProbeScene.Rgb zenith, LightProbeScene.Rgb horizon, LightProbeScene.Rgb ground, double[] sunDir, LightProbeScene.Rgb sunColor)` | Erzeugt die Szene ohne Primitive. | `zenith`: Himmelsfarbe im Zenit<br>`horizon`: Himmelsfarbe am Horizont<br>`ground`: Bodenfarbe (Halbraum unterhalb des Horizonts)<br>`sunDir`: Richtung zur Sonne (wird normiert)<br>`sunColor`: Sonnenfarbe/-stärke | `IllegalArgumentException`: wenn `sunDir` der Nullvektor ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LightProbeScene add(LightProbeScene.Sphere sphere)` | Fügt eine Kugel hinzu. | `sphere`: Kugel | diese Szene | `IllegalStateException`: wenn bereits `MAX_PRIMITIVES` Kugeln vorhanden sind |
| `LightProbeScene add(LightProbeScene.Box box)` | Fügt einen Quader hinzu. | `box`: Quader | diese Szene | `IllegalStateException`: wenn bereits `MAX_PRIMITIVES` Quader vorhanden sind |
| `List<LightProbeScene.Sphere> spheres()` | Kugeln der Szene. | – | unveränderliche Liste | – |
| `List<LightProbeScene.Box> boxes()` | Quader der Szene. | – | unveränderliche Liste | – |
| `LightProbeScene.Rgb zenith()` | Himmelsfarbe im Zenit. | – | Farbe | – |
| `LightProbeScene.Rgb horizon()` | Himmelsfarbe am Horizont. | – | Farbe | – |
| `LightProbeScene.Rgb ground()` | Bodenfarbe. | – | Farbe | – |
| `double[] sunDir()` | Normierte Richtung zur Sonne. | – | Kopie von `[x, y, z]` | – |
| `LightProbeScene.Rgb sunColor()` | Sonnenfarbe. | – | Farbe | – |
| `boolean isSolid(double x, double y, double z)` | Prüft, ob ein Punkt im Inneren einer Kugel oder eines Quaders liegt (dort ist keine Probe platzierbar). | `x`: X<br>`y`: Y<br>`z`: Z | `true` bei Lage in Geometrie | – |
| `double[] sky(double dx, double dy, double dz)` | Himmelsstrahlung in Richtung `d` (normiert). | `dx`: Richtung X<br>`dy`: Richtung Y<br>`dz`: Richtung Z | RGB-Strahldichte | – |
| `double[] radiance(double ox, double oy, double oz, double dx, double dy, double dz)` | Strahldichte, die ein Strahl vom Ursprung entlang `d` (normiert) einsammelt. | `ox`: Ursprung X<br>`oy`: Ursprung Y<br>`oz`: Ursprung Z<br>`dx`: Richtung X<br>`dy`: Richtung Y<br>`dz`: Richtung Z | RGB-Strahldichte (Himmel oder beleuchtete Trefferfläche) | – |

## `LightProbeScene.Box`

```text
static final record LightProbeScene.Box
```

Achsparalleler Quader.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `double` | kleinste X-Koordinate |
| `minY` | `double` | kleinste Y-Koordinate |
| `minZ` | `double` | kleinste Z-Koordinate |
| `maxX` | `double` | größte X-Koordinate |
| `maxY` | `double` | größte Y-Koordinate |
| `maxZ` | `double` | größte Z-Koordinate |
| `albedo` | `LightProbeScene.Rgb` | diffuse Reflexion |
| `emission` | `LightProbeScene.Rgb` | Eigenstrahlung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, LightProbeScene.Rgb albedo, LightProbeScene.Rgb emission)` | – | `minX`<br>`minY`<br>`minZ`<br>`maxX`<br>`maxY`<br>`maxZ`<br>`albedo`<br>`emission` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minX()` | – | – | – | – |
| `double minY()` | – | – | – | – |
| `double minZ()` | – | – | – | – |
| `double maxX()` | – | – | – | – |
| `double maxY()` | – | – | – | – |
| `double maxZ()` | – | – | – | – |
| `LightProbeScene.Rgb albedo()` | – | – | – | – |
| `LightProbeScene.Rgb emission()` | – | – | – | – |

## `LightProbeScene.Rgb`

```text
static final record LightProbeScene.Rgb
```

RGB-Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `r` | `double` | Rot |
| `g` | `double` | Grün |
| `b` | `double` | Blau |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rgb(double r, double g, double b)` | – | `r`<br>`g`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double r()` | – | – | – | – |
| `double g()` | – | – | – | – |
| `double b()` | – | – | – | – |

## `LightProbeScene.Sphere`

```text
static final record LightProbeScene.Sphere
```

Kugel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Mittelpunkt X |
| `y` | `double` | Mittelpunkt Y |
| `z` | `double` | Mittelpunkt Z |
| `radius` | `double` | Radius |
| `albedo` | `LightProbeScene.Rgb` | diffuse Reflexion |
| `emission` | `LightProbeScene.Rgb` | Eigenstrahlung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sphere(double x, double y, double z, double radius, LightProbeScene.Rgb albedo, LightProbeScene.Rgb emission)` | – | `x`<br>`y`<br>`z`<br>`radius`<br>`albedo`<br>`emission` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double radius()` | – | – | – | – |
| `LightProbeScene.Rgb albedo()` | – | – | – | – |
| `LightProbeScene.Rgb emission()` | – | – | – | – |

## `LightPropagationVolume`

```text
final class LightPropagationVolume
```

Light-Propagation-Volume (`#1713`): virtuelle Punktlichter einer Reflective Shadow Map werden als SH-L1-Keulen in ein 3D-Gitter injiziert und iterativ an die sechs Nachbarzellen weitergegeben. Alles entsteht zur Laufzeit (keine Lightmap). Die Ausbreitung läuft auf der CPU; `upload` legt je Farbkanal eine 3D-Textur an, `GLSL` wertet sie aus. Zellen mit Geometrie leiten kein Licht weiter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLSL` | `String` | `"uniform sampler3D uR; uniform sampler3D uG; uniform sampler3D uB; uniform vec3 uOrigin; uniform vec3 uExtent; uniform float uCellArea; vec3 lpv(vec3 p, vec3 n) { vec3 uvw = (p - uOrigin) / uExtent; vec4 lobe = vec4(0.886227, -1.023328 * n); return max(vec3(dot(texture(uR, uvw), lobe), dot(texture(uG, uvw), lobe), dot(texture(uB, uvw), lobe)), 0.0) / (3.14159265 * uCellArea); } "` | GLSL-Funktion `vec3 lpv(vec3 p, vec3 n)` mit Uniforms `uR,uG,uB,uOrigin,uExtent,uCellArea`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LightPropagationVolume(Vector3f origin, float cell, int size)` | Erzeugt das Volumen. | `origin`: kleinste Ecke<br>`cell`: Zellkante<br>`size`: Zellen je Achse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LightPropagationVolume.Vpl> window(Vector3f corner, Vector3f edgeU, Vector3f edgeV, Vector3f inward, Vector3f sun, Vector3f transmission, int samples)` | Virtuelle Punktlichter eines sonnenbeschienenen Buntglasfensters. | `corner`: Ecke der Scheibe<br>`edgeU`: erste Kante<br>`edgeV`: zweite Kante<br>`inward`: Richtung in den Raum<br>`sun`: Sonnenfarbe<br>`transmission`: Glasfarbe<br>`samples`: Lichter je Kante | Lichter | – |
| `void block(Vector3f p)` | Markiert eine Zelle als Geometrie. | `p`: Punkt in der Zelle | – | – |
| `void update(List<LightPropagationVolume.Vpl> lights, int iterations)` | Injiziert die Lichter (ersetzt den vorigen Stand) und breitet sie aus. | `lights`: virtuelle Lichter<br>`iterations`: Ausbreitungsschritte | – | – |
| `int[] upload(ShaderProgram program)` | Lädt das Volumen als drei 3D-Texturen (R, G, B) und setzt die Uniforms von `GLSL`. | `program`: aktives Programm | Textur-IDs (Aufrufer gibt sie frei) | – |

## `LightPropagationVolume.Vpl`

```text
static final record LightPropagationVolume.Vpl
```

Virtuelles Punktlicht aus der Reflective Shadow Map.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vector3f` | Position |
| `normal` | `Vector3f` | Abstrahlrichtung |
| `flux` | `Vector3f` | Lichtstrom RGB |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Vpl(Vector3f position, Vector3f normal, Vector3f flux)` | – | `position`<br>`normal`<br>`flux` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f position()` | – | – | – | – |
| `Vector3f normal()` | – | – | – | – |
| `Vector3f flux()` | – | – | – | – |

## `LightShaftOccluder`

```text
final class LightShaftOccluder
```

Lichtschacht-Okkluder aus einer 2D-Alpha-Maske (`#1773`, CPU-Modell): Spalten mit einer Alpha unter dem Schwellwert lassen die Sonnenstrahlen durch, Spalten darüber (Zinnen, Mauern) blockieren sie. Jeder zusammen- hängende Durchlass ergibt ein eigenes Strahlbündel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LightShaftOccluder.Bundle> shaftBundles(float[] alphaRow, float threshold)` | Ermittelt die Strahlbündel einer Alpha-Zeile. Eine Spalte lässt Licht durch, wenn ihre Alpha kleiner als der Schwellwert ist; NaN gilt als blockierend. | `alphaRow`: Alpha-Werte einer Zeile in `[0, 1]`<br>`threshold`: Schwellwert in `[0, 1]`; Alpha darunter lässt Licht durch | zusammenhängende Durchlässe in Spaltenreihenfolge | – |
| `static boolean[] blockedColumns(float[] alphaRow, float threshold)` | Markiert pro Spalte, ob der Sonnenstrahl blockiert wird. | `alphaRow`: Alpha-Werte einer Zeile<br>`threshold`: Schwellwert; Alpha ab diesem Wert blockiert | `true` je Spalte, wenn blockiert | – |

## `LightShaftOccluder.Bundle`

```text
static final record LightShaftOccluder.Bundle
```

Strahlbündel als halb-offenes Spaltenintervall `[startX, endX)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startX` | `int` | erste durchgelassene Spalte |
| `endX` | `int` | erste nicht mehr durchgelassene Spalte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bundle(int startX, int endX)` | – | `startX`<br>`endX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startX()` | – | – | – | – |
| `int endX()` | – | – | – | – |

## `LinearSrgbUiCompositor`

```text
final class LinearSrgbUiCompositor implements AutoCloseable
```

UI-Farbmischung im linearen Farbraum (`#1934`): Verläufe, Transparenz und Kantenglättung entstehen in einer linearen `RGBA16F`-Ebene; erst `resolve(int)` wandelt nach sRGB. Werte außerhalb des Gamuts werden zur eigenen Helligkeit hin entsättigt statt kanalweise abgeschnitten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LinearSrgbUiCompositor(int width, int height)` | Legt die lineare Ebene an. | `width`: Breite des Ziels<br>`height`: Höhe des Ziels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin(float r, float g, float b)` | Füllt die Ebene deckend mit dem Hintergrund. | `r`: Rot (sRGB)<br>`g`: Grün (sRGB)<br>`b`: Blau (sRGB) | – | – |
| `void fill(float x, float y, float w, float h, float radius, float[] from, float[] to)` | Mischt ein abgerundetes Rechteck mit waagrechtem Verlauf in die Ebene. | `x`: linke Kante in Pixeln<br>`y`: obere Kante in Pixeln (von oben gezählt)<br>`w`: Breite<br>`h`: Höhe<br>`radius`: Eckenradius<br>`from`: linke Farbe, sRGB `r,g,b,a`<br>`to`: rechte Farbe, sRGB `r,g,b,a` | – | – |
| `void resolve(int targetFbo)` | Schreibt die Ebene sRGB-kodiert in das Ziel. | `targetFbo`: Ziel in der Größe der Ebene | – | – |
| `void close()` | – | – | – | – |

## `LitSpriteMaterial`

```text
final class LitSpriteMaterial
```

2D-PBR-Sprite-Material mit Normal-, Specular- und Emissionsanteil (`#1433`). Das Specular-Modell ist Cook-Torrance mit GGX-Verteilung `D`, höhenkorrelierter Smith-Sichtbarkeit `V` und Schlick-Fresnel `F`; der Diffusanteil ist Lambert mit `(1−F(n·v))(1−metallic)`-Gewichtung (blickwinkelabhängig, damit Diffus und Specular zusammen nie mehr Energie liefern als einfällt). Die Emission wird als HDR-Wert (auch `> 1`) unbeleuchtet addiert. Die Rauheit wird auf `[``{@value #MIN_ROUGHNESS}``, 1]` geklemmt, damit `D` endlich bleibt. `shade` ist die CPU-Referenz; `LIT_FUNCTIONS_GLSL` enthält dieselbe Mathematik als GLSL, und `FRAGMENT_GLSL` wendet sie auf Albedo-, Normal-, Material- und Emissionstextur an.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_ROUGHNESS` | `float` | `0.045` | Kleinste zulässige Rauheit. |
| `DIELECTRIC_F0` | `float` | `0.04` | Basis-Reflexionsgrad dielektrischer Oberflächen. |
| `LIT_FUNCTIONS_GLSL` | `String` | `"const float PI = 3.14159265358979; float ggxD(float nh, float sin2, float a2) { float d = sin2 + nh * nh * a2; return a2 / (PI * d * d); } float smithV(float nl, float nv, float a2) { float gv = nl * sqrt(nv * nv * (1.0 - a2) + a2); float gl = nv * sqrt(nl * nl * (1.0 - a2) + a2); return 0.5 / max(gv + gl, 1e-5); } vec3 shadeLit(vec3 n, vec3 l, vec3 v, vec3 albedo, float rough, float metal, vec3 emission, vec3 irradiance) { float r = clamp(rough, 0.045, 1.0); float a2 = r * r * r * r; vec3 h = normalize(l + v); float nl = clamp(dot(n, l), 0.0, 1.0); float nv = max(dot(n, v), 1e-4); float nh = clamp(dot(n, h), 0.0, 1.0); float vh = clamp(dot(v, h), 0.0, 1.0); vec3 nxh = cross(n, h); float sin2 = dot(nxh, nxh); vec3 f0 = mix(vec3(0.04), albedo, metal); vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0); vec3 fv = f0 + (1.0 - f0) * pow(1.0 - clamp(nv, 0.0, 1.0), 5.0); vec3 spec = f * (ggxD(nh, sin2, a2) * smithV(nl, nv, a2)); vec3 diff = (1.0 - fv) * (1.0 - metal) * albedo / PI; return (diff + spec) * irradiance * nl + emission; } "` | GLSL-Funktionen `shadeLit(...)` mit derselben Mathematik wie `shade`. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core const float PI = 3.14159265358979; float ggxD(float nh, float sin2, float a2) { float d = sin2 + nh * nh * a2; return a2 / (PI * d * d); } float smithV(float nl, float nv, float a2) { float gv = nl * sqrt(nv * nv * (1.0 - a2) + a2); float gl = nv * sqrt(nl * nl * (1.0 - a2) + a2); return 0.5 / max(gv + gl, 1e-5); } vec3 shadeLit(vec3 n, vec3 l, vec3 v, vec3 albedo, float rough, float metal, vec3 emission, vec3 irradiance) { float r = clamp(rough, 0.045, 1.0); float a2 = r * r * r * r; vec3 h = normalize(l + v); float nl = clamp(dot(n, l), 0.0, 1.0); float nv = max(dot(n, v), 1e-4); float nh = clamp(dot(n, h), 0.0, 1.0); float vh = clamp(dot(v, h), 0.0, 1.0); vec3 nxh = cross(n, h); float sin2 = dot(nxh, nxh); vec3 f0 = mix(vec3(0.04), albedo, metal); vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0); vec3 fv = f0 + (1.0 - f0) * pow(1.0 - clamp(nv, 0.0, 1.0), 5.0); vec3 spec = f * (ggxD(nh, sin2, a2) * smithV(nl, nv, a2)); vec3 diff = (1.0 - fv) * (1.0 - metal) * albedo / PI; return (diff + spec) * irradiance * nl + emission; } uniform sampler2D uAlbedo; uniform sampler2D uNormal; uniform sampler2D uMaterial; uniform sampler2D uEmission; uniform vec3 uLightDir; uniform vec3 uIrradiance; uniform float uEmissionScale; in vec2 vUv; out vec4 fragColor; void main() { vec4 a = texture(uAlbedo, vUv); vec3 n = normalize(texture(uNormal, vUv).xyz * 2.0 - 1.0); vec2 m = texture(uMaterial, vUv).rg; vec3 e = texture(uEmission, vUv).rgb * uEmissionScale; vec3 c = shadeLit(n, normalize(uLightDir), vec3(0.0, 0.0, 1.0), a.rgb, m.r, m.g, e, uIrradiance); fragColor = vec4(c * a.a, a.a); } "` | Fragment-Shader (GLSL 3.30) für Albedo-/Normal-/Material-/Emissionstextur. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LitSpriteMaterial(float[] albedo, float roughness, float metallic, float[] emission)` | Erzeugt ein Material. | `albedo`: Basisfarbe `r,g,b` in `[0, 1]`<br>`roughness`: Rauheit `[0, 1]` (wird auf `MIN_ROUGHNESS` geklemmt)<br>`metallic`: Metallizität `[0, 1]`<br>`emission`: HDR-Emission `r,g,b` (darf `> 1` sein) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float roughness()` | Liefert die wirksame Rauheit. | – | Rauheit nach Klemmung | – |
| `static double ggxDistribution(double nDotH, double roughness)` | GGX-Normalenverteilung. | `nDotH`: Kosinus zwischen Normale und Halbvektor<br>`roughness`: Rauheit (α = Rauheit²) | `D` | – |
| `static double smithVisibility(double nDotL, double nDotV, double roughness)` | Höhenkorrelierte Smith-GGX-Sichtbarkeit `V = G / (4 n·l n·v)`. | `nDotL`: Kosinus zum Licht<br>`nDotV`: Kosinus zum Betrachter<br>`roughness`: Rauheit | `V` | – |
| `static double fresnelSchlick(double vDotH, double f0)` | Schlick-Fresnel. | `vDotH`: Kosinus zwischen Betrachter und Halbvektor<br>`f0`: Reflexionsgrad bei senkrechtem Einfall | `F` | – |
| `static double specularBrdf(double[] n, double[] l, double[] v, double roughness, double f0)` | Skalarer Specular-Anteil `D·V·F` (ohne `n·l`) für den Kanal mit Basis-Reflexionsgrad `f0`. | `n`: Normale (normiert)<br>`l`: Lichtrichtung (normiert)<br>`v`: Blickrichtung (normiert)<br>`roughness`: Rauheit<br>`f0`: Basis-Reflexionsgrad | BRDF-Wert des Specular-Terms | – |
| `float[] shade(double[] n, double[] l, double[] v, float[] irradiance)` | Berechnet die HDR-Farbe eines Sprite-Pixels (CPU-Referenz zu `LIT_FUNCTIONS_GLSL`). | `n`: Normale (normiert)<br>`l`: Richtung zum Licht (normiert)<br>`v`: Richtung zum Betrachter (normiert)<br>`irradiance`: Lichtfarbe/Bestrahlungsstärke bei senkrechtem Einfall | linearer HDR-Wert `r,g,b` | – |

## `Live2dModelBridge`

```text
final class Live2dModelBridge
```

Parameter-Bridge für Live2D-Cubism-kompatible Modelle (#1562). Hält die Parameter eines Modells (z. B. `ParamAngleX`, `ParamEyeLOpen`) mit Wertebereich und Standardwert. Schreibzugriffe werden auf den Bereich geklemmt, sodass Slider und Skript-Ausdrücke dieselbe Gültigkeitsprüfung durchlaufen. Die Werte werden pro Frame über `snapshot()` an den Mesh-Deformer weitergereicht. Die `.vjava`-Anweisung `set param` ist in dieser Klasse noch nicht angebunden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Live2dModelBridge()` | Erzeugt eine leere Parameter-Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(Live2dModelBridge.Parameter parameter)` | Registriert einen Parameter mit seinem Standardwert. Ein bereits registrierter Name wird ersetzt. | `parameter`: Parameterdefinition | – | – |
| `double set(String id, double value)` | Setzt den Wert eines Parameters und klemmt ihn auf den Wertebereich. | `id`: Parametername<br>`value`: gewünschter Wert | der tatsächlich gesetzte, geklemmte Wert | `IllegalArgumentException`: wenn der Parameter unbekannt oder `value` nicht endlich ist |
| `double get(String id)` | Liefert den aktuellen Wert eines Parameters. | `id`: Parametername | aktueller Wert | `IllegalArgumentException`: wenn der Parameter unbekannt ist |
| `Map<String, Double> snapshot()` | Unveränderliche Momentaufnahme aller Parameterwerte in Registrierungsreihenfolge. | – | Parameternamen mit aktuellen Werten | – |

## `Live2dModelBridge.Parameter`

```text
static final record Live2dModelBridge.Parameter
```

Definition eines Modellparameters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Parametername, z. B. `ParamAngleX` |
| `min` | `double` | kleinster zulässiger Wert |
| `max` | `double` | größter zulässiger Wert |
| `defaultValue` | `double` | Wert nach dem Registrieren |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Parameter(String id, double min, double max, double defaultValue)` | Prüft die Konsistenz der Definition. | `id`<br>`min`<br>`max`<br>`defaultValue` | `IllegalArgumentException`: bei leerem Namen, nicht-endlichen Werten oder `min > max` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double min()` | – | – | – | – |
| `double max()` | – | – | – | – |
| `double defaultValue()` | – | – | – | – |

## `LocalFogVolume`

```text
final record LocalFogVolume
```

Lokales Bodennebel-Volumen als orientierte Box mit weichem Randabfall (`#1675`). Außerhalb der Box ist die Dichte exakt `0.0`; innerhalb steigt sie über die Breite `falloff` glatt auf `density`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `center` | `Vec3` | Mittelpunkt |
| `halfExtents` | `Vec3` | halbe Kantenlängen im lokalen Raum |
| `yaw` | `double` | Drehung um die Y-Achse in Radiant |
| `falloff` | `double` | Breite des Randabfalls (`> 0`) |
| `density` | `double` | Extinktion `σt` im Kern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalFogVolume(Vec3 center, Vec3 halfExtents, double yaw, double falloff, double density)` | Prüft die Parameter. | `center`<br>`halfExtents`<br>`yaw`<br>`falloff`<br>`density` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double densityAt(Vec3 p)` | Lokale Dichte an einem Weltpunkt. | `p`: Punkt | Zusatz-Extinktion | – |
| `float[] worldToLocal()` | Welt-zu-Box-Matrix für den Shader. | – | 16 Floats, spaltenweise | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 center()` | – | – | – | – |
| `Vec3 halfExtents()` | – | – | – | – |
| `double yaw()` | – | – | – | – |
| `double falloff()` | – | – | – | – |
| `double density()` | – | – | – | – |

## `LodGroupSelector`

```text
final class LodGroupSelector
```

LODGroup-Auswahl nach Bildschirmhöhen-Anteil (`#1655`): unabhängig von Auflösung und Weltgröße. Stufe `i` gilt, solange `screenHeightRatio * qualityBias >= threshold[i]`; darunter wird nicht gezeichnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LodGroupSelector(double... thresholds)` | Erzeugt die Gruppe. | `thresholds`: streng fallende Schwellen (Anteil der Bildschirmhöhe) je LOD-Stufe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setQualityBias(double bias)` | Setzt den Qualitäts-Bias (`> 1` hält feine Stufen länger). | `bias`: Multiplikator `> 0` | – | – |
| `static double screenHeightRatio(double worldHeight, double distance, double fovDegrees)` | Anteil der Bildschirmhöhe, den ein Objekt einnimmt. | `worldHeight`: Objekthöhe in Welteinheiten<br>`distance`: Abstand zur Kamera<br>`fovDegrees`: vertikales Sichtfeld | `screenHeightRatio` | – |
| `int select(double screenHeightRatio)` | Wählt die Stufe. | `screenHeightRatio`: Anteil der Bildschirmhöhe | LOD-Index oder `-1`, wenn ausgeblendet | – |

## `LookAheadCamera2D`

```text
final class LookAheadCamera2D
```

Kamera mit Vorlauf in Laufrichtung, Richtungswechsel-Hysterese und Geschwindigkeitsglättung (`#1096`). Solange sich der Spieler um weniger als die Flip-Deadzone vom weitesten Punkt in Laufrichtung zurückbewegt, bleibt das Ziel unverändert. Erst darüber schwenkt der Vorlauf um. Die Kamera folgt dem Ziel kritisch gedämpft.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LookAheadCamera2D(double playerX, double lead, double deadzone, double smoothTime)` | Erzeugt eine Kamera mit Blick nach rechts. | `playerX`: Startposition des Spielers<br>`lead`: Vorlaufstrecke<br>`deadzone`: Flip-Deadzone<br>`smoothTime`: Glättungszeit in s (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double update(double playerX, double dt)` | Führt die Kamera nach. | `playerX`: Spielerposition<br>`dt`: Schrittweite in s | neue Kameraposition | – |
| `double targetX()` | Ungeglättetes Fokusziel. | – | Ziel X | – |
| `double x()` | Kameraposition. | – | X | – |
| `int facing()` | Aktuelle Blickrichtung. | – | `-1` oder `1` | – |

## `LruGlyphAtlas`

```text
final class LruGlyphAtlas
```

Dynamischer Glyphen-Atlas mit Guillotine-Packing und LRU-Eviction (#1560). Glyphen werden on-the-fly in freie Rechtecke einer Seite gepackt. Ist kein Platz mehr und das Seitenlimit erreicht, wird die am längsten nicht benutzte Seite geleert und wiederverwendet. Der Speicherbedarf bleibt damit fest durch `pageCount * pageSize²` Bytes begrenzt (ein Byte je Pixel, Einkanal-Glyphen). Reine CPU-Verwaltung; der Textur-Upload auf die GPU liegt beim Aufrufer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PAGE_SIZE` | `int` | `1024` | Standard-Seitenkantenlänge in Pixeln. |
| `DEFAULT_BYTE_BUDGET` | `long` | `16777216` | Standard-Speicherbudget für alle Seiten (16 MB). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LruGlyphAtlas(int pageSize, long byteBudget)` | Erzeugt einen Atlas mit dem angegebenen Seitenformat und Speicherbudget. | `pageSize`: Kantenlänge einer Seite in Pixeln (mindestens 16)<br>`byteBudget`: maximaler Speicher für alle Seiten in Bytes (mindestens eine Seite) | `IllegalArgumentException`: bei ungültigen Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LruGlyphAtlas.Placement request(int codePoint, int width, int height)` | Liefert die Platzierung einer Glyphe und packt sie bei Bedarf neu. Wiederholte Anfragen aktualisieren die LRU-Reihenfolge. | `codePoint`: Unicode-Codepoint der Glyphe<br>`width`: Breite der Glyphe in Pixeln (größer 0)<br>`height`: Höhe der Glyphe in Pixeln (größer 0) | Platzierung der Glyphe | `IllegalArgumentException`: wenn die Glyphe größer als eine Seite oder nicht positiv ist |
| `boolean contains(int codePoint)` | Prüft, ob eine Glyphe aktuell im Atlas liegt. | `codePoint`: Unicode-Codepoint | `true`, wenn die Glyphe platziert ist | – |
| `int residentGlyphs()` | Anzahl aktuell platzierter Glyphen. | – | Glyphenanzahl | – |
| `long allocatedBytes()` | Speicher aller bisher angelegten Seiten in Bytes; nie größer als das Budget. | – | belegter Atlas-Speicher in Bytes | – |

## `LruGlyphAtlas.Placement`

```text
static final record LruGlyphAtlas.Placement
```

Platzierung einer Glyphe in einer Seite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `page` | `int` | Index der Seite |
| `x` | `int` | linke Kante in der Seite |
| `y` | `int` | obere Kante in der Seite |
| `width` | `int` | Breite der Glyphe |
| `height` | `int` | Höhe der Glyphe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(int page, int x, int y, int width, int height)` | – | `page`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int page()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `LutZoneGrading`

```text
final class LutZoneGrading
```

Color-Grading mit 32³-LUTs und Live-Blending zwischen Kamera-Zonen (`#1710`). Trilineare Interpolation auf dem Residuum `LUT(g) − g`; eine Identitäts-LUT ändert dadurch keinen Wert, bei jedem Mischfaktor. `update` wählt die Zonen-LUT zur Kameraposition und blendet zeitlich über; wechselt die Zone mitten in einer Blende zu einer dritten LUT, beginnt die neue Blende bei der bisherigen Zielfarbe.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LUT_SIZE` | `int` | `32` | Verlangte Gittergröße. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LutZoneGrading(List<LutZoneGrading.Zone> zones, CubeLut3DPass.Lut outside, float fadeSeconds)` | Erzeugt die Steuerung. | `zones`: Zonen, erste passende gewinnt<br>`outside`: LUT außerhalb aller Zonen<br>`fadeSeconds`: Blenddauer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(float cameraX, float cameraZ, float dt)` | Aktualisiert Zone und Blendfaktor. | `cameraX`: Kamera X<br>`cameraZ`: Kamera Z<br>`dt`: Zeitschritt in Sekunden | – | – |
| `CubeLut3DPass.Lut from()` | Ausgangs-LUT der Blende. | – | LUT | – |
| `CubeLut3DPass.Lut to()` | Ziel-LUT der Blende. | – | LUT | – |
| `float blend()` | Blendfaktor von `from()` nach `to()`. | – | `0..1` | – |

## `LutZoneGrading.GlPass`

```text
static final class LutZoneGrading.GlPass implements AutoCloseable
```

GPU-Post-Pass; verlangt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Kompiliert den Shader (verlangt einen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int source, int width, int height, int targetFbo, LutZoneGrading state)` | Graduiert die Quelle mit dem aktuellen Blendzustand. | `source`: Quelltextur<br>`width`: Breite<br>`height`: Höhe<br>`targetFbo`: Ziel<br>`state`: Zonen-Zustand | – | – |
| `void close()` | – | – | – | – |

## `LutZoneGrading.Zone`

```text
static final record LutZoneGrading.Zone
```

Kamera-Zone (Rechteck in der XZ-Ebene).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `float` | links |
| `minZ` | `float` | vorn |
| `maxX` | `float` | rechts |
| `maxZ` | `float` | hinten |
| `lut` | `CubeLut3DPass.Lut` | LUT der Zone |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Zone(float minX, float minZ, float maxX, float maxZ, CubeLut3DPass.Lut lut)` | – | `minX`<br>`minZ`<br>`maxX`<br>`maxZ`<br>`lut` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float minX()` | – | – | – | – |
| `float minZ()` | – | – | – | – |
| `float maxX()` | – | – | – | – |
| `float maxZ()` | – | – | – | – |
| `CubeLut3DPass.Lut lut()` | – | – | – | – |

## `LwjglVulkanDriver`

```text
final class LwjglVulkanDriver implements VulkanDriver
```

Echte LWJGL-Vulkan-1.3-Implementierung von `VulkanDriver` (`#4622`, `#4631`). Bindet `vkCreateInstance`, `vkEnumeratePhysicalDevices`, `vkCreateDevice` mit Vulkan-1.2-/1.3-Feature-Chain, `VK_LAYER_KHRONOS_validation` inklusive optionaler Synchronization-Validation (`VK_EXT_validation_features`) sowie den `VK_EXT_debug_utils`-Messenger mit Weiterleitung an `VkDebugMessenger` an.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VALIDATION_LAYER` | `String` | `"VK_LAYER_KHRONOS_validation"` | Name des Khronos-Validation-Layers. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LwjglVulkanDriver()` | Erzeugt einen Treiber mit aktivierter Synchronization-Validation (wenn Validation angefordert wird). | – | – |
| `LwjglVulkanDriver(VkDebugMessenger debugMessenger)` | Erzeugt einen Treiber mit angebundenem `VkDebugMessenger`. | `debugMessenger`: Router für `VK_EXT_debug_utils`-Meldungen oder `null` | – |
| `LwjglVulkanDriver(boolean requestSyncValidation, boolean requestSwapchainExtension, VkDebugMessenger debugMessenger)` | Erzeugt einen konfigurierbaren Treiber. | `requestSyncValidation`: Synchronization-Validation via `VK_EXT_validation_features` anfordern<br>`requestSwapchainExtension`: `VK_KHR_surface`/`VK_KHR_swapchain` anfordern, falls verfügbar<br>`debugMessenger`: Router für `VK_EXT_debug_utils`-Meldungen oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDebugMessenger(VkDebugMessenger messenger)` | Setzt oder ersetzt den `VkDebugMessenger` für eingehende Debug-Utils-Meldungen. | `messenger`: Router oder `null` | – | – |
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
| `void clearValidationMessages()` | Löscht bisher gesammelte Validation-Meldungen. | – | – | – |
| `VkInstance vkInstance(VulkanDevice device)` | Liefert die LWJGL-`VkInstance` zu einem `VulkanDevice`. | `device`: Gerät | Instance | – |
| `VkPhysicalDevice vkPhysicalDevice(VulkanDevice device)` | Liefert das LWJGL-`VkPhysicalDevice` zu einem `VulkanDevice`. | `device`: Gerät | physisches Gerät | – |
| `VkDevice vkDevice(VulkanDevice device)` | Liefert das LWJGL-`VkDevice` zu einem `VulkanDevice`. | `device`: Gerät | logisches Gerät | – |
| `VkQueue vkQueue(VulkanDevice device, int familyIndex, int queueIndex)` | Liefert eine `VkQueue` des Geräts. | `device`: Gerät<br>`familyIndex`: Queue-Familie<br>`queueIndex`: Queue-Index innerhalb der Familie | Queue | – |
| `void setObjectName(VulkanDevice device, VulkanObjectType type, long handle, String name)` | Vergibt einen Debug-Namen via `vkSetDebugUtilsObjectNameEXT` und aktualisiert den angeschlossenen `VkDebugMessenger`. | `device`: Gerät<br>`type`: Objekttyp<br>`handle`: Vulkan-Handle<br>`name`: Objektname | – | – |
| `boolean hasValidationLayer(VulkanDevice device)` | Gibt an, ob der Khronos-Validation-Layer auf der Instance dieses Geräts aktiv ist. | `device`: Gerät | `true`, wenn aktiv | – |
| `boolean hasSyncValidation(VulkanDevice device)` | Gibt an, ob Synchronization-Validation auf der Instance dieses Geräts aktiv ist. | `device`: Gerät | `true`, wenn aktiv | – |
| `boolean hasDebugUtils(VulkanDevice device)` | Gibt an, ob `VK_EXT_debug_utils` auf der Instance dieses Geräts aktiv ist. | `device`: Gerät | `true`, wenn aktiv | – |
| `boolean hasSwapchainExtension(VulkanDevice device)` | Gibt an, ob `VK_KHR_swapchain` auf diesem Gerät aktiv ist. | `device`: Gerät | `true`, wenn aktiv | – |
| `void recordCreated(VulkanObjectType type)` | Vermerkt die Erzeugung eines direkt über LWJGL angelegten Objekts für die Buchführung. | `type`: Objekttyp | – | – |
| `int createdCount(VulkanObjectType type)` | Anzahl bisher erzeugter Objekte eines Typs. | `type`: Objekttyp | Anzahl | – |
| `int liveDeviceCount()` | Anzahl lebender logischer Geräte. | – | Anzahl | – |
| `int liveInstanceCount()` | Anzahl lebender Instances. | – | Anzahl | – |
| `static int findMemoryType(VkPhysicalDevice physicalDevice, int typeFilter, int properties)` | Sucht einen geeigneten Speicher-Typ-Index für `typeFilter` und geforderte Flags. | `physicalDevice`: physisches Gerät<br>`typeFilter`: Bitmaske aus `VkMemoryRequirements.memoryTypeBits`<br>`properties`: geforderte `VkMemoryPropertyFlagBits` | Speicher-Typ-Index | `VulkanException`: wenn kein passender Speicher-Typ existiert |

## `Material3D`

```text
final class Material3D
```

3D surface material descriptor supporting Cook-Torrance Metallic-Roughness PBR shading, Anime/Toon Cel-shading with stepped light bands, Fresnel transparent water surfaces, alpha-discard cutouts, HDR emissive glow (`> 1.0f`), and shared `TextureManager` lookup keys.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Material3D(String name, Material3D.ShaderStyle style, float[] albedoRgba, float metallic, float roughness, float emissiveFactor, int toonBands, float alphaCutoff, boolean transparent, String albedoTexturePath, String normalTexturePath)` | Constructs an immutable `Material3D`. | `name`: material name<br>`style`: shading model<br>`albedoRgba`: 4-element RGBA color<br>`metallic`: metallic factor `[0, 1]`<br>`roughness`: roughness factor `[0, 1]` (`0`=mirror smooth, `1`=diffuse)<br>`emissiveFactor`: emissive glow strength (`> 1.0f` triggers bloom)<br>`toonBands`: quantized cel light step count (`2..3`)<br>`alphaCutoff`: cutout discard threshold `[0, 1]`<br>`transparent`: whether this material requires back-to-front alpha sorting<br>`albedoTexturePath`: shared asset path resolved via `TextureManager`<br>`normalTexturePath`: optional normal map asset path | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Material3D defaultPbr(String name, String hexColor)` | Creates a default matte PBR material with a hex color tint. | `name`: material name<br>`hexColor`: hex albedo tint | default PBR material | – |
| `Material3D withOverrides(String overrideHexColor, float newRoughness, float newMetallic)` | Produces a variant copy overriding albedo tint and/or roughness without duplicating mesh geometry. | `overrideHexColor`: optional hex tint override (nullable)<br>`newRoughness`: optional new roughness (negative retains existing)<br>`newMetallic`: optional new metallic (negative retains existing) | derived `Material3D` | – |
| `static float evaluateCookTorranceGgxNdf(float nDotH, float roughness)` | Evaluates Cook-Torrance specular GGX lobe intensity at perfect half-vector alignment (`N.H`), verifying sharp pinpoint specular highlights at roughness `0.0` vs broad diffuse response at `1.0`. | `nDotH`: half-vector cosine in `[0, 1]`<br>`roughness`: surface roughness in `[0, 1]` | specular NDF response (`>= 0`) | – |
| `static float evaluateToonQuantization(float nDotL, int bands)` | Evaluates quantized anime cel-shading intensity in discrete steps across `[2, 3]` bands. | `nDotL`: diffuse cosine in `[0, 1]`<br>`bands`: step count (`2` or `3`) | quantized cel intensity in `[0.15, 1.0]` | – |
| `static float evaluateFresnelSchlick(float vDotN, float f0)` | Evaluates Schlick Fresnel reflectance factor at viewing angle cosine `vDotN`, driving shimmering water surface reflection weight. | `vDotN`: view cosine `[0, 1]`<br>`f0`: base normal-incidence reflectance (e.g. `0.02f` for water) | Fresnel reflectance weight in `[f0, 1]` | – |
| `Texture resolveSharedAlbedoTexture(TextureManager textureManager)` | Resolves any shared albedo texture via `TextureManager` so 2D sprites and 3D materials deduplicate to the exact same OpenGL texture ID. | `textureManager`: texture cache manager | resolved `Texture`, or `null` when no texture path is configured | – |
| `String getName()` | Returns material name. | – | name | – |
| `Material3D.ShaderStyle getStyle()` | Returns shading style. | – | `ShaderStyle` | – |
| `float[] getAlbedoRgba()` | Returns defensive RGBA copy. | – | 4-element RGBA | – |
| `float getMetallic()` | Returns metallic factor. | – | metallic | – |
| `float getRoughness()` | Returns roughness factor. | – | roughness | – |
| `float getEmissiveFactor()` | Returns emissive multiplier (`> 1` triggers bloom). | – | emissive factor | – |
| `int getToonBands()` | Returns cel-shader step band count. | – | toon bands | – |
| `float getAlphaCutoff()` | Returns alpha cutout discard threshold. | – | alpha cutoff | – |
| `boolean isTransparent()` | Returns whether back-to-front alpha sorting is required. | – | `true` if transparent | – |
| `String getAlbedoTexturePath()` | Returns albedo texture asset path. | – | path or `null` | – |
| `String getNormalTexturePath()` | Returns normal map asset path. | – | path or `null` | – |

## `Material3D.ShaderStyle`

```text
static final enum Material3D.ShaderStyle
```

Rendering shading model for 3D materials.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PBR` | Cook-Torrance metallic-roughness PBR shader. |
| `TOON` | Quantized anime cel-shader paired with inverted-hull outline pass. |
| `WATER` | Fresnel-reflective animated translucent water surface. |
| `CUTOUT` | Alpha-tested foliage / lattice cutout material (`discard` when `a < alphaCutoff`). |
| `DECAL` | Projected surface decal (footprints, runes) with polygon offset. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Material3D.ShaderStyle[] values()` | – | – | – | – |
| `static Material3D.ShaderStyle valueOf(String name)` | – | `name` | – | – |
