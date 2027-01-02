# `de.swfdtf.graphics`: SpritePixelDepthOffset.GlPass bis TextStylePreset.Shadow

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SpritePixelDepthOffset.GlPass`

```text
static final class SpritePixelDepthOffset.GlPass implements AutoCloseable
```

GPU-Ausführung (verlangt einen aktuellen GL-Kontext, Tiefenpuffer am Ziel-FBO und `GL_LESS`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void draw(int colorTex, int offsetTex, float[] viewProj, float[] center, float[] halfRight, float[] halfUp, float maxOffset, float near, float far, float alphaCutoff)` | Zeichnet ein Billboard mit Tiefen-Offset in das aktuell gebundene FBO. | `colorTex`: Sprite-Farbtextur (`NEAREST` oder `LINEAR`, Alpha = Maske)<br>`offsetTex`: Offset-Textur (Kanal `R`, `0..1`)<br>`viewProj`: View-Projektionsmatrix (16 Floats, column-major)<br>`center`: Quadmitte (Welt)<br>`halfRight`: halbe Breite als Weltvektor<br>`halfUp`: halbe Höhe als Weltvektor<br>`maxOffset`: Offset-Skalierung in Weltmetern<br>`near`: Near-Ebene der Projektion<br>`far`: Far-Ebene der Projektion<br>`alphaCutoff`: Alpha-Schwelle | – | – |
| `void close()` | – | – | – | – |

## `SpritePolygonPacker`

```text
final class SpritePolygonPacker
```

Enge Polygon-Meshes um Sprites zur Einsparung von Overdraw (`#1491`). `convex` liefert die konvexe Hülle der deckenden Pixel, `concave` ein konkaves Mesh aus waagerechten Streifen. Beide decken jedes deckende Pixel vollständig ab. Koordinaten sind Pixel, Ursprung in der Ecke der ersten Zeile.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpritePolygonPacker.Mesh convex(byte[] alpha, int width, int height, int threshold)` | Konvexe Hülle aller deckenden Pixel als Dreiecksfächer. | `alpha`: Alphawerte `0..255`, zeilenweise<br>`width`: Breite<br>`height`: Höhe<br>`threshold`: Pixel mit Alpha über diesem Wert zählen | Mesh, leer bei vollständig transparentem Bild | – |
| `static SpritePolygonPacker.Mesh concave(byte[] alpha, int width, int height, int threshold, int bandSize)` | Konkaves Mesh: je Streifen ein Rechteck pro zusammenhängendem deckendem Spaltenbereich. | `alpha`: Alphawerte `0..255`, zeilenweise<br>`width`: Breite<br>`height`: Höhe<br>`threshold`: Pixel mit Alpha über diesem Wert zählen<br>`bandSize`: Streifenhöhe in Pixeln; kleiner = enger, mehr Dreiecke | Mesh | – |

## `SpritePolygonPacker.Mesh`

```text
static final record SpritePolygonPacker.Mesh
```

Dreiecksmesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | `x, y` je Vertex |
| `indices` | `int[]` | Dreiecksindizes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] vertices, int[] indices)` | – | `vertices`<br>`indices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double area()` | Gesamtfläche der Dreiecke. | – | Fläche in Pixeln | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |

## `SpriteShatterToVfx`

```text
final class SpriteShatterToVfx implements AutoCloseable
```

Löst ein Sprite in GPU-Partikel auf (`#1518`). Jeder undurchsichtige Pixel wird ein Partikel an seiner Pixelmitte mit seiner Farbe; die Simulation läuft per Transform-Feedback. Bis zum Freigabezeitpunkt zeichnet der Sprite-Pass den Pixel, ab dann das Partikel an exakt derselben Stelle: kein Sprung, keine Lücke. Koordinaten: Pixel, Ursprung oben links.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_RELEASE` | `float` | `0.6` | Größte Freigabeverzögerung in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpriteShatterToVfx(byte[] rgba, int width, int height)` | Sampelt die Pixel eines Sprites (CPU, noch ohne GL). | `rgba`: Straight-RGBA8, Zeile 0 oben<br>`width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int particleCount()` | Zahl der Partikel (= undurchsichtige Pixel). | – | Anzahl | – |
| `float[] startState()` | Startzustand `x, y, vx, vy` je Partikel. | – | Kopie | – |
| `byte[] colors()` | Partikelfarben RGBA8. | – | Kopie | – |
| `void initGl()` | Legt Puffer, Texturen und Shader an (GL-Kontext erforderlich). | – | – | – |
| `void advanceFront(float seconds)` | Rückt nur die Auflösungsfront vor: freigegebene Pixel werden Partikel, bewegen sich aber noch nicht. | `seconds`: Sekunden | – | – |
| `void step(float dt)` | Schreitet die Auflösung und die GPU-Simulation fort. | `dt`: Sekunden | – | – |
| `void render(float originX, float originY, int viewportW, int viewportH)` | Zeichnet Restsprite und freigegebene Partikel (mit Alpha-Blending). | `originX`: linke Kante in Pixeln<br>`originY`: obere Kante in Pixeln<br>`viewportW`: Zielbreite<br>`viewportH`: Zielhöhe | – | – |
| `void close()` | – | – | – | – |

## `SquashStretchDeformer`

```text
final class SquashStretchDeformer
```

Prozedurales, volumenwahrendes Squash-and-Stretch aus Beschleunigung, Aufprall und Absprung (`#1095`). `xzoom * yzoom == 1.0` gilt in `double`-Arithmetik exakt. Impulse klingen exponentiell ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SquashStretchDeformer(double referenceSpeed, double maxDeform, double halfLife)` | Erzeugt einen Verformer. | `referenceSpeed`: Aufprallgeschwindigkeit für die volle Verformung<br>`maxDeform`: größte Verformung in `(0, 1)`<br>`halfLife`: Halbwertszeit des Impulses in s | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void land(double vy)` | Landung: staucht vertikal. | `vy`: Fallgeschwindigkeit beim Aufprall | – | – |
| `void takeOff(double vy)` | Absprung: streckt vertikal. | `vy`: Absprunggeschwindigkeit | – | – |
| `void update(double ax, double ay, double dt)` | Lässt den Impuls abklingen und übernimmt die aktuelle Beschleunigung als anhaltende Streckung entlang der dominanten Achse. | `ax`: Beschleunigung X<br>`ay`: Beschleunigung Y<br>`dt`: Schrittweite in s | – | – |
| `SquashStretchDeformer.Zoom zoom()` | Aktuelle Zoomfaktoren. | – | Zoom mit Produkt exakt `1.0` | – |

## `SquashStretchDeformer.Zoom`

```text
static final record SquashStretchDeformer.Zoom
```

Zoomfaktoren.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `xzoom` | `double` | horizontal |
| `yzoom` | `double` | vertikal |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Zoom(double xzoom, double yzoom)` | – | `xzoom`<br>`yzoom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double xzoom()` | – | – | – | – |
| `double yzoom()` | – | – | – | – |

## `SquashStretchNode`

```text
final class SquashStretchNode
```

Flächenerhaltender Squash-and-Stretch entlang eines beliebigen Bewegungsvektors (`#1488`). Die Matrix ist `R(a) * diag(s, 1/s) * R(-a)`; `a` ist die Richtung des Bewegungsvektors. Ihre Determinante ist damit `1`, die Fläche jedes Sprites bleibt erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SquashStretchNode()` | Erzeugt einen unverformten Knoten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SquashStretchNode deform(double dirX, double dirY, double factor)` | Setzt Bewegungsrichtung und Streckfaktor. | `dirX`: Bewegungsvektor X (Nullvektor behält die bisherige Richtung)<br>`dirY`: Bewegungsvektor Y<br>`factor`: Streckung entlang der Bewegung; `> 1` streckt, `< 1` staucht | dieser Knoten | `IllegalArgumentException`: bei nicht positivem oder nicht endlichem Faktor |
| `double[] matrix()` | Liefert die lineare 2x2-Matrix zeilenweise `[m00, m01, m10, m11]`. | – | Matrix mit Determinante `1` | – |
| `double[] transform(double[] xy, double pivotX, double pivotY)` | Verformt Eckpunkte um einen Drehpunkt. | `xy`: Punkte als `x0, y0, x1, y1, ...`<br>`pivotX`: Drehpunkt X<br>`pivotY`: Drehpunkt Y | neue Punktliste | – |

## `Ssao2DPass`

```text
final class Ssao2DPass
```

Screen-Space-Ambient-Occlusion für 2D-Bühnen (`#1462`) aus Tiefen- und Höhenpuffer. Gewertet wird die Konkavität gegenüberliegender Abtastpaare: ebene Verläufe heben sich auf, Kontaktstellen dunkeln weich ab. Proben, deren Tiefe um mehr als `depthRange` abweicht, zählen nicht — ferne Vordergrund-Sprites erzeugen keine Halos.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLES` | `int` | `32` | Anzahl der Abtastpaare (Größe des Uniform-Arrays `uOffsets`). |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uDepth; uniform sampler2D uHeight; uniform ivec2 uOffsets[32]; uniform float uWeights[32]; uniform float uDepthRange; uniform float uHeightScale; uniform float uStrength; out float fragColor; float heightAt(ivec2 p, float depth, float fallback) { p = clamp(p, ivec2(0), textureSize(uDepth, 0) - 1); return abs(texelFetch(uDepth, p, 0).r - depth) <= uDepthRange ? texelFetch(uHeight, p, 0).r : fallback; } void main() { ivec2 p = ivec2(gl_FragCoord.xy); float depth = texelFetch(uDepth, p, 0).r; float h = texelFetch(uHeight, p, 0).r; float occlusion = 0.0; float total = 0.0; for (int i = 0; i < 32; i++) { float c = 0.5 * (heightAt(p + uOffsets[i], depth, h) + heightAt(p - uOffsets[i], depth, h)) - h; occlusion += clamp(c / uHeightScale, 0.0, 1.0) * uWeights[i]; total += uWeights[i]; } fragColor = 1.0 - clamp(uStrength * occlusion / total, 0.0, 1.0); } "` | Fragment-Shader; Ausgabe ist der Sichtbarkeitsfaktor im Rotkanal. Zeile 0 = Zeile 0 der Puffer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ssao2DPass(double radius, double depthRange, double heightScale, double strength)` | Erzeugt den Pass. | `radius`: Abtastradius in Pixeln<br>`depthRange`: größter Tiefenunterschied, der noch als Kontakt gilt<br>`heightScale`: Höhenunterschied für volle Verdeckung<br>`strength`: Stärke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] offsets()` | Ganzzahlige Versätze für `uOffsets`. | – | Kopie, `x, y` je Probe | – |
| `float[] weights()` | Gewichte für `uWeights`. | – | Kopie | – |
| `float[] render(float[] depth, float[] height, int w, int h)` | CPU-Referenz. | `depth`: Tiefe je Pixel<br>`height`: Höhe über dem Boden je Pixel<br>`w`: Breite<br>`h`: Höhe | Sichtbarkeit in `[0, 1]` je Pixel | – |

## `StateDrivenCamera`

```text
final class StateDrivenCamera
```

Wählt anhand eines Zustandsautomaten (Charakter, Dialog) eine `VirtualCamera` und blendet mit dem hinterlegten Profil (`#1728`). Der Automat bleibt unverändert: Es genügt ein `Supplier`. Ohne Bindung für einen Zustand bleibt die bisherige Kamera aktiv.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateDrivenCamera(Supplier<?> stateSource)` | Koppelt an einen Zustandsautomaten. | `stateSource`: liefert den aktuellen Zustand (Enum oder String; verglichen wird `toString()`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StateDrivenCamera bind(String state, VirtualCamera camera, CameraBrain.BlendCurve curve, double seconds)` | Hinterlegt Kamera und Blend-Profil für einen Zustand. | `state`: Zustandsname, z. B. `Aiming`<br>`camera`: Kamera<br>`curve`: Blendkurve<br>`seconds`: Blenddauer | diese Instanz | – |
| `VirtualCamera.State update(double dt)` | Liest den Zustand und führt die Blende weiter. | `dt`: Zeitschritt in Sekunden | aktueller Kamerazustand, `null` solange kein gebundener Zustand erreicht wurde | – |
| `VirtualCamera activeCamera()` | `{@return aktive Kamera oder {@code null}}` | – | – | – |

## `StaticBatchCompiler`

```text
final class StaticBatchCompiler
```

Verschmilzt statische Meshes gleichen Materials beim Szenen-Load zu einem Vertex-/Index-Puffer und behält je Quell-Mesh einen Subchunk mit AABB für das Culling (`#1673`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_FLOATS` | `int` | `8` | Floats je Vertex: Position (3), Normale (3), UV (2). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<StaticBatchCompiler.Batch> compile(List<StaticBatchCompiler.Source> sources)` | Führt die Meshes je Material zusammen; gespiegelte Transformationen behalten die Windungsrichtung. | `sources`: Quell-Meshes | ein Batch je Material in Reihenfolge des ersten Auftretens | – |

## `StaticBatchCompiler.Batch`

```text
static final record StaticBatchCompiler.Batch
```

Zusammengeführtes Mesh eines Materials.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `material` | `String` | Materialschlüssel |
| `vertices` | `float[]` | Welt-Vertices |
| `indices` | `int[]` | Indizes |
| `subchunks` | `List<StaticBatchCompiler.Subchunk>` | Abschnitte in Index-Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Batch(String material, float[] vertices, int[] indices, List<StaticBatchCompiler.Subchunk> subchunks)` | – | `material`<br>`vertices`<br>`indices`<br>`subchunks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<StaticBatchCompiler.Subchunk> visible(Predicate<StaticBatchCompiler.Subchunk> visible)` | Wählt die sichtbaren Abschnitte als Bereiche für `glMultiDrawElements`. | `visible`: Sichtbarkeitstest | sichtbare Abschnitte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String material()` | – | – | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `List<StaticBatchCompiler.Subchunk> subchunks()` | – | – | – | – |

## `StaticBatchCompiler.Source`

```text
static final record StaticBatchCompiler.Source
```

Statisches Quell-Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `material` | `String` | Materialschlüssel |
| `vertices` | `float[]` | Vertices im Objektraum (`{@value #VERTEX_FLOATS}` Floats je Vertex) |
| `indices` | `int[]` | Dreiecksindizes |
| `transform` | `Matrix4f` | Weltmatrix |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Source(String material, float[] vertices, int[] indices, Matrix4f transform)` | – | `material`<br>`vertices`<br>`indices`<br>`transform` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String material()` | – | – | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `Matrix4f transform()` | – | – | – | – |

## `StaticBatchCompiler.Subchunk`

```text
static final record StaticBatchCompiler.Subchunk
```

Cullbarer Abschnitt eines Batches.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `firstIndex` | `int` | erster Index |
| `indexCount` | `int` | Indexzahl |
| `min` | `Vector3f` | AABB-Minimum (Welt) |
| `max` | `Vector3f` | AABB-Maximum (Welt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Subchunk(int firstIndex, int indexCount, Vector3f min, Vector3f max)` | – | `firstIndex`<br>`indexCount`<br>`min`<br>`max` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int firstIndex()` | – | – | – | – |
| `int indexCount()` | – | – | – | – |
| `Vector3f min()` | – | – | – | – |
| `Vector3f max()` | – | – | – | – |

## `StaticBatchGpuMesh`

```text
final class StaticBatchGpuMesh implements AutoCloseable
```

GL-Puffer eines `StaticBatchCompiler.Batch`: ein VBO, ein IBO, ein `glMultiDrawElements` für alle sichtbaren Subchunks (`#1673`). Attribute: 0 Position, 1 Normale, 2 UV.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaticBatchGpuMesh(StaticBatchCompiler.Batch batch)` | Lädt den Batch hoch. | `batch`: Batch | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int draw(List<StaticBatchCompiler.Subchunk> chunks)` | Zeichnet die Subchunks mit dem gebundenen Programm. | `chunks`: sichtbare Subchunks | Anzahl der Draw-Calls (`0` oder `1`) | – |
| `void close()` | – | – | – | – |

## `StaticShadowCache`

```text
final class StaticShadowCache implements AutoCloseable
```

Shadow-Atlas mit persistenter Ebene für statische Werfer und kachelweiser Invalidierung (`#1667`). Die statische Ebene wird nur für ungültige Kacheln neu gezeichnet; Kacheln mit bewegten Werfern werden aus ihr kopiert und mit den dynamischen Werfern überzeichnet. Eine ruhende Szene erzeugt keinen Draw-Call. Benötigt einen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StaticShadowCache(int tileSize, int tiles)` | Legt die beiden Tiefenebenen an. | `tileSize`: Kachelkante in Pixeln<br>`tiles`: Kacheln je Atlaskante | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void invalidateAll()` | Markiert alle statischen Kacheln als ungültig (z. B. nach einer Lichtdrehung). | – | – | – |
| `void invalidate(int x, int y, int width, int height)` | Markiert die Kacheln eines Rechtecks als ungültig (geänderte Architektur). | `x`: linke Kante<br>`y`: untere Kante<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void update(List<StaticShadowCache.Caster> statics, Map<Object, StaticShadowCache.Caster> dynamics)` | Bringt den Atlas auf den Stand des Frames. | `statics`: statische Werfer<br>`dynamics`: dynamische Werfer je stabilem Schlüssel; Bewegung = geändertes Rechteck oder `Runnable` | – | – |
| `int staticDraws()` | Statische Draw-Calls des letzten `update`. | – | Anzahl | – |
| `int dynamicDraws()` | Dynamische Draw-Calls des letzten `update`. | – | Anzahl | – |
| `int depthTexture()` | Tiefentextur mit statischen und dynamischen Werfern. | – | Textur-ID | – |
| `void close()` | – | – | – | – |

## `StaticShadowCache.Caster`

```text
static final record StaticShadowCache.Caster
```

Schattenwerfer mit seinem Rechteck im Atlas (Pixel).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | untere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `draw` | `Runnable` | zeichnet den Werfer in das gebundene Tiefenziel (Viewport = ganzer Atlas) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Caster(int x, int y, int width, int height, Runnable draw)` | – | `x`<br>`y`<br>`width`<br>`height`<br>`draw` | – |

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
| `Runnable draw()` | – | – | – | – |

## `SteeringBehaviors`

```text
final class SteeringBehaviors
```

Steering-Behavior-Framework nach Reynolds (`#1050`): `Seek`, `Arrive`, `Flee`, `Pursuit`, `Evade` und `Avoid` liefern je eine Steuerkraft, `Blender` akkumuliert sie gewichtet und abgeschnitten auf `Agent#maxForce()`; `Agent#integrate(Vec2f, float)` bewegt den Agenten (semi-implizites Euler). Alle Verhalten berechnen die Kraft als `(Wunschgeschwindigkeit - Geschwindigkeit) * Masse / Reaktionszeit`. `Arrive` wählt die Reaktionszeit aus dem Bremsradius so, dass die Annäherung überdämpft ist (`k * tau <= 0,2` mit `k = maxSpeed / slowingRadius`): der Agent bremst innerhalb des Radius glatt bis zum Ziel, ohne zu überschwingen oder zu oszillieren (vorausgesetzt, `maxForce` reicht für die geforderte Beschleunigung).

## `SteeringBehaviors.Agent`

```text
static final class SteeringBehaviors.Agent
```

Beweglicher Agent mit Geschwindigkeits- und Kraftlimit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Agent(Vec2f position, float maxSpeed, float maxForce, float mass, float radius)` | Erzeugt einen ruhenden Agenten. | `position`: Startposition<br>`maxSpeed`: größte Geschwindigkeit (positiv)<br>`maxForce`: größte Steuerkraft (positiv)<br>`mass`: Masse (positiv)<br>`radius`: Körperradius für `Avoid` (nicht negativ) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f position()` | Liefert die Position. | – | aktuelle Position | – |
| `Vec2f velocity()` | Liefert die Geschwindigkeit. | – | aktuelle Geschwindigkeit | – |
| `void setVelocity(Vec2f velocity)` | Setzt die Geschwindigkeit (z. B. für Ziel-Agenten, die von außen bewegt werden). | `velocity`: neue Geschwindigkeit | – | – |
| `float maxSpeed()` | Liefert die Höchstgeschwindigkeit. | – | maxSpeed | – |
| `float maxForce()` | Liefert die größte Steuerkraft. | – | maxForce | – |
| `float mass()` | Liefert die Masse. | – | Masse | – |
| `float radius()` | Liefert den Körperradius. | – | Radius | – |
| `void integrate(Vec2f force, float dt)` | Integriert eine Kraft über `dt`: `v += F/m * dt` (auf `maxSpeed` begrenzt), danach `p += v * dt`. | `force`: Steuerkraft (wird auf `maxForce` begrenzt)<br>`dt`: Zeitschritt in Sekunden | – | – |

## `SteeringBehaviors.Arrive`

```text
static final class SteeringBehaviors.Arrive implements SteeringBehaviors.Behavior
```

Läuft auf das Ziel zu und bremst innerhalb des Bremsradius glatt bis zum Stillstand.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Arrive(Supplier<Vec2f> target, float slowingRadius, float responseTime)` | Erzeugt das Verhalten. | `target`: liefert die Zielposition<br>`slowingRadius`: Bremsradius (positiv); innerhalb sinkt die Wunschgeschwindigkeit linear auf 0<br>`responseTime`: größte Zeitkonstante in Sekunden; wird für Überdämpfung zusätzlich durch den Bremsradius begrenzt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Avoid`

```text
static final class SteeringBehaviors.Avoid implements SteeringBehaviors.Behavior
```

Weicht kreisförmigen Hindernissen seitlich aus (Ahead-Vektor-Verfahren).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Avoid(List<SteeringBehaviors.Obstacle> obstacles, float lookAhead)` | Erzeugt das Verhalten. | `obstacles`: Hindernisse (wird kopiert)<br>`lookAhead`: Vorausschau-Länge bei Höchstgeschwindigkeit (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Behavior`

```text
static interface SteeringBehaviors.Behavior
```

Einzelnes Steuerverhalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | Berechnet die Steuerkraft. | `self`: steuernder Agent<br>`dt`: Zeitschritt in Sekunden (positiv) | Kraft (noch nicht auf `maxForce` begrenzt) | – |

## `SteeringBehaviors.Blender`

```text
static final class SteeringBehaviors.Blender
```

Gewichtete Kraft-Akkumulation (gewichtete, abgeschnittene Summe).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blender()` | Erzeugt einen leeren Blender. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SteeringBehaviors.Blender add(SteeringBehaviors.Behavior behavior, float weight)` | Fügt ein Verhalten hinzu. | `behavior`: Verhalten<br>`weight`: Gewicht (nicht negativ) | dieses Objekt | `IllegalArgumentException`: bei negativem Gewicht |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | Summiert die gewichteten Kräfte und begrenzt sie auf `maxForce` des Agenten. | `self`: steuernder Agent<br>`dt`: Zeitschritt in Sekunden (positiv) | resultierende Kraft | – |
| `void update(SteeringBehaviors.Agent self, float dt)` | Berechnet die Kraft und bewegt den Agenten. | `self`: steuernder Agent<br>`dt`: Zeitschritt in Sekunden (positiv) | – | – |

## `SteeringBehaviors.Evade`

```text
static final class SteeringBehaviors.Evade implements SteeringBehaviors.Behavior
```

Weicht einem Verfolger durch Flee von dessen vorhergesagter Position aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Evade(SteeringBehaviors.Agent pursuer, float responseTime)` | Erzeugt das Verhalten. | `pursuer`: Verfolger<br>`responseTime`: Zeitkonstante in Sekunden (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Flee`

```text
static final class SteeringBehaviors.Flee implements SteeringBehaviors.Behavior
```

Läuft vom Ziel weg (optional nur innerhalb eines Panikradius).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Flee(Supplier<Vec2f> threat, float panicRadius, float responseTime)` | Erzeugt das Verhalten. | `threat`: liefert die Position der Bedrohung<br>`panicRadius`: Wirkradius (positiv; `Float#POSITIVE_INFINITY` = immer)<br>`responseTime`: Zeitkonstante in Sekunden (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

## `SteeringBehaviors.Obstacle`

```text
static final record SteeringBehaviors.Obstacle
```

Kreisförmiges Hindernis für `Avoid`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `center` | `Vec2f` | Mittelpunkt |
| `radius` | `float` | Radius |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Obstacle(Vec2f center, float radius)` | – | `center`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec2f center()` | – | – | – | – |
| `float radius()` | – | – | – | – |

## `SteeringBehaviors.Pursuit`

```text
static final class SteeringBehaviors.Pursuit implements SteeringBehaviors.Behavior
```

Fängt ein bewegtes Ziel durch Seek auf dessen vorhergesagte Position ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pursuit(SteeringBehaviors.Agent quarry, float responseTime)` | Erzeugt das Verhalten. | `quarry`: verfolgter Agent<br>`responseTime`: Zeitkonstante in Sekunden (positiv) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Vec2f steer(SteeringBehaviors.Agent self, float dt)` | – | `self`<br>`dt` | – | – |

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

## `StrideWarper`

```text
final class StrideWarper
```

Orientierungs- und Stride-Warping für Zweibeiner (`#4855`). Skaliert die horizontale Schrittauslenkung beider Füße relativ zur Hüftprojektion gemäß dem Verhältnis aus tatsächlicher Laufgeschwindigkeit und Clip-Geschwindigkeit und richtet die Schrittachse bei Bedarf auf die gewünschte Bewegungsrichtung aus. Standfüße werden über analytische Zwei-Gelenk-IK (`RigPose`) auf dem gewarpten Bodenpunkt gehalten; falls die vergrößerte Schrittweite die Beinreichweite überschreitet, wird das Becken passend abgesenkt. Nicht thread-sicher (nutzt eine interne `RigPose`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StrideWarper(SkeletonAsset skeleton, String hips, String upLegL, String legL, String footL, String upLegR, String legR, String footR)` | Erzeugt einen Stride-Warper mit Standard-Standfußschwelle (`0.08 m`). | `skeleton`: Skelett<br>`hips`: Hüft-/Becken-Bone<br>`upLegL`: linker Oberschenkel<br>`legL`: linker Unterschenkel<br>`footL`: linker Fuß<br>`upLegR`: rechter Oberschenkel<br>`legR`: rechter Unterschenkel<br>`footR`: rechter Fuß | `IllegalArgumentException`: bei unbekannten Bone-Namen |
| `StrideWarper(SkeletonAsset skeleton, String hips, String upLegL, String legL, String footL, String upLegR, String legR, String footR, float stanceHeightThreshold)` | Erzeugt einen Stride-Warper mit konfigurierbarer Standfußschwelle. | `skeleton`: Skelett<br>`hips`: Hüft-/Becken-Bone<br>`upLegL`: linker Oberschenkel<br>`legL`: linker Unterschenkel<br>`footL`: linker Fuß<br>`upLegR`: rechter Oberschenkel<br>`legR`: rechter Unterschenkel<br>`footR`: rechter Fuß<br>`stanceHeightThreshold`: Höhe über dem Boden in Metern, bis zu der ein Fuß als Standfuß gilt | `IllegalArgumentException`: bei unbekannten Bone-Namen oder negativer Schwelle |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float warp(PoseBuffer pose, int poseIndex, float clipSpeed, float actualSpeed, float clipDirX, float clipDirZ, float moveDirX, float moveDirZ, float groundY)` | Passt Schrittweite und Laufrichtung einer abgetasteten Pose in-place an. Die Schrittauslenkung entlang der horizontalen Clip-Richtung `(clipDirX, clipDirZ)` wird mit `actualSpeed / clipSpeed` skaliert und auf die gewünschte Laufrichtung `(moveDirX, moveDirZ)` gedreht (Orientierungs-Warping). Die seitliche Spurbreite bleibt erhalten. | `pose`: Pose-Puffer (wird in-place verändert)<br>`poseIndex`: Index der Pose<br>`clipSpeed`: Geschwindigkeit des Clips in m/s<br>`actualSpeed`: tatsächliche Geschwindigkeit des Charakters in m/s<br>`clipDirX`: horizontale Vorwärtsrichtung X des Clips<br>`clipDirZ`: horizontale Vorwärtsrichtung Z des Clips<br>`moveDirX`: tatsächliche Bewegungsrichtung X im Modellraum<br>`moveDirZ`: tatsächliche Bewegungsrichtung Z im Modellraum<br>`groundY`: Bodenhöhe im Modellraum | verwendeter Stride-Faktor | – |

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

## `SwingTwistLimit`

```text
final class SwingTwistLimit
```

Ellipsenförmige Swing-Kegel- und Twist-Gelenkgrenze für Schultern, Hüften und den Full-Body-Solver (`#4929`). Zerlegt eine lokale Quaternion eindeutig in Twist (Rotation um die definierte Knochenachse) und Swing (Rotation senkrecht dazu), klemmt den Twist-Winkel in `[minTwistRad, maxTwistRad]` und projiziert die beiden Swing-Komponenten bei Überschreitung exakt auf die definierte Ellipse `(u / maxSwingURad)² + (v / maxSwingVRad)² = 1`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SwingTwistLimit(float maxSwingURad, float maxSwingVRad, float minTwistRad, float maxTwistRad)` | Erzeugt eine Grenze entlang der lokalen Y-Achse. | `maxSwingURad`: maximale Swing-Auslenkung um die erste Querachse in Radiant `(0, PI)`<br>`maxSwingVRad`: maximale Swing-Auslenkung um die zweite Querachse in Radiant `(0, PI)`<br>`minTwistRad`: minimaler Twist-Winkel in Radiant `[-PI, 0]`<br>`maxTwistRad`: maximaler Twist-Winkel in Radiant `[0, PI]` | – |
| `SwingTwistLimit(Vector3f twistAxis, float maxSwingURad, float maxSwingVRad, float minTwistRad, float maxTwistRad)` | Erzeugt eine Grenze entlang einer beliebigen lokalen Twist-Achse. | `twistAxis`: lokale Knochen-/Twist-Achse (wird normiert)<br>`maxSwingURad`: maximale Swing-Auslenkung U in Radiant `(0, PI)`<br>`maxSwingVRad`: maximale Swing-Auslenkung V in Radiant `(0, PI)`<br>`minTwistRad`: minimaler Twist-Winkel in Radiant<br>`maxTwistRad`: maximaler Twist-Winkel in Radiant (&ge; `minTwistRad`) | `IllegalArgumentException`: bei ungültiger Achse oder Winkelgrenzen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Quaternionf clamp(Quaternionf q)` | Klemmt die übergebene Quaternion in-place auf den zulässigen Swing-Kegel und Twist-Bereich. | `q`: zu begrenzende Quaternion (wird normiert und überschrieben) | `q` | – |
| `boolean isWithinLimits(Quaternionf q, float tolerance)` | Prüft, ob eine Quaternion sowohl den Swing-Kegel als auch die Twist-Grenzen einhält. | `q`: zu prüfende Quaternion<br>`tolerance`: numerische Toleranz (z. B. `1e-3f`) | `true`, wenn alle Grenzen eingehalten sind | – |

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
