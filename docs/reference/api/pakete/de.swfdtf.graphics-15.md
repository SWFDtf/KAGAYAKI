# `de.swfdtf.graphics`: VectorPathUiCanvas bis XpbdParticleSolver2D

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `VectorPathUiCanvas`

```text
final class VectorPathUiCanvas implements AutoCloseable
```

Vektorpfade für Skill-Tree-Linien und Radial-Diagramme (`#1914`). Kurven werden zu Kanten zerlegt, die Fläche aber nicht trianguliert: der Fragment-Shader summiert je Pixel die vorzeichenbehaftete Deckung aller Kanten (analytisches Anti-Aliasing) und wendet die Füllregel an. Selbstschneidungen können so keine Löcher erzeugen. Koordinaten sind Zielpixel von oben links.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VectorPathUiCanvas()` | Legt Shader und Kantentextur an; verlangt einen aktuellen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VectorPathUiCanvas moveTo(double x, double y)` | Beginnt einen Teilpfad. | `x`: X<br>`y`: Y | `this` | – |
| `VectorPathUiCanvas lineTo(double x, double y)` | Gerade zum Punkt (auch für Polygone); ohne Teilpfad beginnt sie einen. | `x`: X<br>`y`: Y | `this` | – |
| `VectorPathUiCanvas cubicTo(double x1, double y1, double x2, double y2, double x, double y)` | Kubische Bézierkurve ab dem letzten Punkt. | `x1`: erster Kontrollpunkt<br>`y1`: erster Kontrollpunkt<br>`x2`: zweiter Kontrollpunkt<br>`y2`: zweiter Kontrollpunkt<br>`x`: Endpunkt<br>`y`: Endpunkt | `this` | – |
| `VectorPathUiCanvas arc(double cx, double cy, double radius, double start, double sweep)` | Kreisbogen; er wird mit dem letzten Punkt durch eine Gerade verbunden. | `cx`: Mittelpunkt<br>`cy`: Mittelpunkt<br>`radius`: Radius<br>`start`: Startwinkel im Bogenmaß (0 = rechts, positiv = im Uhrzeigersinn)<br>`sweep`: überstrichener Winkel | `this` | – |
| `VectorPathUiCanvas closePath()` | Schließt den letzten Teilpfad. | – | `this` | – |
| `void fill(VectorPathUiCanvas.FillRule rule, float[] rgba, int targetFbo, int viewportWidth, int viewportHeight)` | Füllt alle Teilpfade (offene gelten als geschlossen) und leert den Pfad. | `rule`: Füllregel<br>`rgba`: Farbe ohne Premultiplikation<br>`targetFbo`: Ziel<br>`viewportWidth`: Breite des Ziels<br>`viewportHeight`: Höhe des Ziels | – | – |
| `void stroke(double width, float[] rgba, int targetFbo, int viewportWidth, int viewportHeight)` | Zeichnet alle Teilpfade als Linie mit runden Enden und Ecken und leert den Pfad. | `width`: Linienbreite<br>`rgba`: Farbe ohne Premultiplikation<br>`targetFbo`: Ziel<br>`viewportWidth`: Breite des Ziels<br>`viewportHeight`: Höhe des Ziels | – | – |
| `void close()` | – | – | – | – |

## `VectorPathUiCanvas.FillRule`

```text
static final enum VectorPathUiCanvas.FillRule
```

Füllregel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVEN_ODD` | Ungerade Windungszahl ist innen. |
| `NON_ZERO` | Windungszahl ungleich null ist innen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VectorPathUiCanvas.FillRule[] values()` | – | – | – | – |
| `static VectorPathUiCanvas.FillRule valueOf(String name)` | – | `name` | – | – |

## `VectorSdfLayer`

```text
final class VectorSdfLayer
```

Auflösungsunabhängiger Bezier-Pfad-Renderer (`#1464`): Kubische und quadratische Segmente werden im Fragment-Shader ohne Zerlegung in Linien ausgewertet (Abstand per Newton-Iteration, Füllung per Bisektion auf y-monotonen Teilkurven, Gerade-Ungerade-Regel). Die Segmente liegen als `RGBA32F`-Textur mit zwei Texeln je Segment vor (`toTexels()`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uSegments; uniform int uCount; uniform vec2 uOrigin; uniform float uZoom; uniform float uHalfWidth; uniform vec4 uStroke; uniform vec4 uFill; out vec4 fragColor; vec2 a0, a1, a2, a3; vec2 point(float t) { float s = 1.0 - t; return s * s * s * a0 + 3.0 * s * s * t * a1 + 3.0 * s * t * t * a2 + t * t * t * a3; } float refine(vec2 p, float t) { for (int i = 0; i < 6; i++) { float s = 1.0 - t; vec2 q = point(t) - p; vec2 d1 = 3.0 * (s * s * (a1 - a0) + 2.0 * s * t * (a2 - a1) + t * t * (a3 - a2)); vec2 d2 = 6.0 * (s * (a2 - 2.0 * a1 + a0) + t * (a3 - 2.0 * a2 + a1)); float slope = dot(d1, d1) + dot(q, d2); if (slope <= 0.0) { slope = max(dot(d1, d1), 1e-12); } t = clamp(t - dot(q, d1) / slope, 0.0, 1.0); } return distance(point(t), p); } void main() { vec2 p = uOrigin + gl_FragCoord.xy / uZoom; float best = 1e30; int crossings = 0; for (int i = 0; i < uCount; i++) { vec4 x = texelFetch(uSegments, ivec2(2 * i, 0), 0); vec4 y = texelFetch(uSegments, ivec2(2 * i + 1, 0), 0); a0 = x.xy; a1 = x.zw; a2 = y.xy; a3 = y.zw; float before = 1e30; float here = distance(a0, p); for (int k = 1; k <= 24; k++) { float after = distance(point(float(k) / 24.0), p); if (here <= before && here <= after) { best = min(best, min(here, refine(p, float(k - 1) / 24.0))); } before = here; here = after; } if (here <= before) { best = min(best, min(here, refine(p, 1.0))); } if ((a0.y <= p.y) != (a3.y <= p.y)) { float low = 0.0; float high = 1.0; bool rising = a3.y > a0.y; for (int k = 0; k < 24; k++) { float mid = 0.5 * (low + high); if ((point(mid).y <= p.y) == rising) { low = mid; } else { high = mid; } } if (point(0.5 * (low + high)).x > p.x) { crossings++; } } } float signedDistance = (crossings % 2 == 1 ? -best : best) * uZoom; vec4 fill = uFill * clamp(0.5 - signedDistance, 0.0, 1.0); float stroke = uHalfWidth > 0.0 ? clamp(0.5 - (best - uHalfWidth) * uZoom, 0.0, 1.0) : 0.0; vec4 line = uStroke * stroke; fragColor = line + fill * (1.0 - line.a); } "` | Fragment-Shader. Pfadkoordinate = `uOrigin + gl_FragCoord.xy / uZoom`; `uHalfWidth` ist die halbe Strichbreite in Pfadeinheiten. Ausgabe vormultipliziert. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VectorSdfLayer()` | Erzeugt eine leere Ebene. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void quadratic(double x0, double y0, double cx, double cy, double x1, double y1)` | Fügt ein quadratisches Segment an (verlustfrei als kubisches). | `x0`: Start X<br>`y0`: Start Y<br>`cx`: Kontrollpunkt X<br>`cy`: Kontrollpunkt Y<br>`x1`: Ende X<br>`y1`: Ende Y | – | – |
| `void cubic(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3)` | Fügt ein kubisches Segment an und teilt es an seinen y-Extrema. | `x0`: Start X<br>`y0`: Start Y<br>`x1`: erster Kontrollpunkt X<br>`y1`: erster Kontrollpunkt Y<br>`x2`: zweiter Kontrollpunkt X<br>`y2`: zweiter Kontrollpunkt Y<br>`x3`: Ende X<br>`y3`: Ende Y | – | – |
| `int segmentCount()` | Anzahl der (y-monotonen) Segmente für `uCount`. | – | Anzahl | – |
| `float[] toTexels()` | Texturdaten: `2 * segmentCount()` RGBA-Texel in einer Zeile. | – | Floats | – |
| `double distance(double px, double py)` | CPU-Referenz des Abstands zum Pfad. | `px`: Punkt X<br>`py`: Punkt Y | Abstand in Pfadeinheiten | – |

## `VelocityBuffer2D`

```text
final class VelocityBuffer2D
```

2D-Bewegungsvektor-Puffer (`#1514`): je Pixel `aktuelle − vorherige Position` in Pixeln. Konvention wie `TemporalAntiAliasing`: Zeile `y = 0` zuerst, RG-Werte in Pixeln. Die Rechtecke müssen aus ungejitterten Transformationen stammen, damit ruhende Objekte exakt `(0, 0)` liefern. Unbedeckte Pixel sind `(0, 0)`; später gezeichnete Objekte überschreiben frühere.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VelocityBuffer2D()` | Erzeugt einen leeren Puffer ohne bekannte Vorlagen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VelocityBuffer2D.Motion track(Object key, VelocityBuffer2D.Quad quad)` | Meldet die Lage eines Objekts im aktuellen Bild. | `key`: Objekt-Schlüssel (über Bilder hinweg stabil)<br>`quad`: aktuelle Lage | Bewegung; beim ersten Auftauchen ohne Verschiebung | – |
| `void endFrame()` | Schließt das Bild ab; nicht mehr gemeldete Objekte werden vergessen. | – | – | – |
| `static float[] rasterize(List<VelocityBuffer2D.Motion> motions, int width, int height)` | CPU-Referenz des Velocity-Passes. | `motions`: Bewegungen in Zeichenreihenfolge<br>`width`: Pufferbreite<br>`height`: Pufferhöhe | `float[width·height·2]` | – |

## `VelocityBuffer2D.GlPass`

```text
static final class VelocityBuffer2D.GlPass implements AutoCloseable
```

GPU-Velocity-Pass in eine `RG32F`-Textur (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height)` | Legt Puffer und Programm an. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(List<VelocityBuffer2D.Motion> motions)` | Schreibt die Bewegungsvektoren des Bildes (Puffer wird zuvor geleert, Blending aus). | `motions`: Bewegungen in Zeichenreihenfolge | – | – |
| `int texture()` | Liefert die Velocity-Textur. | – | Textur-ID | – |
| `int framebuffer()` | Liefert das FBO (z. B. zum Auslesen). | – | FBO-ID | – |
| `void close()` | – | – | – | – |

## `VelocityBuffer2D.Motion`

```text
static final record VelocityBuffer2D.Motion
```

Bewegung eines Objekts zwischen zwei Bildern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `previous` | `VelocityBuffer2D.Quad` | Lage im Vorbild |
| `current` | `VelocityBuffer2D.Quad` | Lage im aktuellen Bild |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Motion(VelocityBuffer2D.Quad previous, VelocityBuffer2D.Quad current)` | – | `previous`<br>`current` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VelocityBuffer2D.Quad previous()` | – | – | – | – |
| `VelocityBuffer2D.Quad current()` | – | – | – | – |

## `VelocityBuffer2D.Quad`

```text
static final record VelocityBuffer2D.Quad
```

Achsenparalleles Rechteck in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | linke Kante |
| `y` | `float` | erste Zeile |
| `width` | `float` | Breite |
| `height` | `float` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quad(float x, float y, float width, float height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |

## `VerletRope2D`

```text
final class VerletRope2D
```

Verlet-Seil bzw. -Kette (`#1082`) mit Distanz- und Biege-Constraints, gepinnten Ankern und mehreren Gauss-Seidel-Relaxationen je Teilschritt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerletRope2D(double x0, double y0, double x1, double y1, int nodes)` | Erzeugt ein gerades, ruhendes Seil. | `x0`: Anfang X<br>`y0`: Anfang Y<br>`x1`: Ende X<br>`y1`: Ende Y<br>`nodes`: Anzahl der Knoten (mindestens 2) | `IllegalArgumentException`: bei weniger als zwei Knoten oder Länge 0 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void configure(double newGravity, double newDamping, double newBendStiffness, int newIterations)` | Setzt die Simulationsparameter. | `newGravity`: Schwerkraft in px/s² (positiv = abwärts)<br>`newDamping`: Geschwindigkeitsverlust je Teilschritt in `[0, 1]`<br>`newBendStiffness`: Biegesteifigkeit in `[0, 1]`<br>`newIterations`: Relaxationen je Teilschritt (mindestens 1) | – | – |
| `void pin(int node, double px, double py)` | Fixiert einen Knoten an einer Position (auch zum Bewegen eines Ankers). | `node`: Knotenindex<br>`px`: X<br>`py`: Y | – | – |
| `void unpin(int node)` | Löst einen Anker. | `node`: Knotenindex | – | – |
| `double x(int node)` | X eines Knotens. | `node`: Knotenindex | X | – |
| `double y(int node)` | Y eines Knotens. | `node`: Knotenindex | Y | – |
| `double restLength()` | Ruhelänge des gesamten Seils. | – | Länge | – |
| `double totalLength()` | Aktuelle Länge des gesamten Seils. | – | Summe der Segmentlängen | – |
| `void step(double dt)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in Sekunden | – | – |

## `VertexBaker`

```text
final class VertexBaker
```

Backt beim Mesh-Import je Vertex Ambient Occlusion (Monte-Carlo-Strahlen) und Kantenkrümmung (`#1735`). Die Strahlen werden je Vertex geseedet, das Ergebnis hängt also nicht von der Thread-Verteilung ab. Der Strahltest ist linear über alle Dreiecke und für Import-Zeit gedacht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VertexBaker.Baked bake(Mesh3D mesh, int rays, double maxDistance, long seed)` | Backt beide Attribute. | `mesh`: Mesh mit Vertex-Normalen<br>`rays`: Strahlen je Vertex<br>`maxDistance`: Reichweite der Verdeckung<br>`seed`: Zufallsstartwert | Werte je Vertex | – |

## `VertexBaker.Baked`

```text
static final record VertexBaker.Baked
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ao` | `float[]` | 0 = vollständig verdeckt, 1 = frei |
| `curvature` | `float[]` | -1 = scharfe Fuge, 0 = eben, 1 = konvexe Kante ab 90 Grad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Baked(float[] ao, float[] curvature)` | – | `ao`<br>`curvature` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] ao()` | – | – | – | – |
| `float[] curvature()` | – | – | – | – |

## `VertexPulling`

```text
final class VertexPulling
```

Vertex-Pulling-Layout und gemeinsamer Shadercode (`#4649`): Vertex-, Instanz- und Materialdaten liegen in Buffern; der Vertex-Shader liest sie über 64-Bit-Zeiger (`PointerBlock` als Push-Constants) bzw. in OpenGL über Buffer-Texturen. Die Pipeline enthält keinen Vertex-Input-Binding-Eintrag.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_FLOATS` | `int` | `8` | Floats je Vertex: Position(3), Normale(3), UV(2). |
| `INSTANCE_FLOATS` | `int` | `20` | Floats je Instanz: Modellmatrix spaltenweise(16), Material-Index(1), Padding(3). |
| `MATERIAL_FLOATS` | `int` | `4` | Floats je Material: Farbe RGBA. |
| `POINTER_BLOCK_BYTES` | `int` | `24` | Größe des `PointerBlock` in Bytes. |
| `VERTEX_INPUT_BINDING_COUNT` | `int` | `0` | Anzahl der Vertex-Input-Bindings der Pulling-Pipeline (`pVertexBindingDescriptions`). |
| `VULKAN_GLSL` | `String` | – | Vulkan-GLSL der Zeigerzugriffe (`GL_EXT_buffer_reference`); dokumentiert, wird hier nicht kompiliert. |
| `SHADE_GLSL` | `String` | – | Gemeinsame GLSL-Funktion der Beleuchtung (identisch im Attribut- und im Pulling-Pfad). |
| `GL_VERTEX_SHADER` | `String` | – | GLSL-330-Vertex-Shader des Pulling-Pfads (Buffer-Texturen, keinerlei Vertex-Attribute). |
| `GL_FRAGMENT_SHADER` | `String` | – | GLSL-330-Fragment-Shader (gemeinsam für beide Pfade). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] fetchVertex(DeviceAddressSpace space, VertexPulling.PointerBlock pointers, int vertexIndex)` | Emuliert den Shader-Zugriff: liest die Attribute eines Vertex ausschließlich über die Zeiger. | `space`: Adressraum der GPU<br>`pointers`: Zeigerblock<br>`vertexIndex`: Vertex-Index | `float[8]`: Position, Normale, UV | – |
| `static float[] fetchMaterial(DeviceAddressSpace space, VertexPulling.PointerBlock pointers, int instance)` | Emuliert den Shader-Zugriff auf die Materialfarbe einer Instanz. | `space`: Adressraum der GPU<br>`pointers`: Zeigerblock<br>`instance`: Instanz-Index | RGBA-Farbe | – |

## `VertexPulling.PointerBlock`

```text
static final record VertexPulling.PointerBlock
```

Die drei Zeiger, die als Push-Constants an den Shader gehen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `long` | Geräteadresse der Vertexdaten |
| `instances` | `long` | Geräteadresse der Instanzdaten |
| `materials` | `long` | Geräteadresse der Materialdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointerBlock(long vertices, long instances, long materials)` | – | `vertices`<br>`instances`<br>`materials` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toBytes()` | Serialisiert den Block als Push-Constant-Bytes (3 × 64 Bit, Little Endian). | – | 24 Bytes | – |
| `static VertexPulling.PointerBlock fromBytes(byte[] bytes)` | Liest einen Block aus Push-Constant-Bytes. | `bytes`: 24 Bytes | Block | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long vertices()` | – | – | – | – |
| `long instances()` | – | – | – | – |
| `long materials()` | – | – | – | – |

## `VertexQuantization`

```text
final class VertexQuantization
```

16-Bit-SNORM-Quantisierung von Vertex-Attributen relativ zur Bounding-Box (`#1761`). Ein Wert wird auf `[center - half, center + half]` abgebildet und als `short` im Bereich `-32767..32767` gespeichert. Die Normale nutzt die Oktaeder-Kodierung aus `de.swfdtf.math.OctahedralNormals`. Das ergibt pro Vertex 16 Byte (Position 4 × int16 mit Padding, Normale als int, UV 2 × int16) gegenüber 32 Byte bei Float (Position, Normale und UV je 3 bzw. 2 Floats). Der Wert wird im Shader über `x / 32767` rekonstruiert. Die Java-Funktionen sind die Referenz dafür.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SNORM16_MAX` | `int` | `32767` | Größter Betrag eines SNORM-16-Werts. |
| `FLOAT_STRIDE_BYTES` | `int` | `32` | Byte pro Vertex bei Float-Attributen (Position 3, Normale 3, UV 2). |
| `QUANTIZED_STRIDE_BYTES` | `int` | `16` | Byte pro Vertex bei quantisierten Attributen (Position 4 × int16, Normale int, UV 2 × int16). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static short quantize(double value, double min, double max)` | Quantisiert einen Wert auf eine Achse einer Bounding-Box. | `value`: Wert, wird auf `[min, max]` geklemmt<br>`min`: kleinste Koordinate der Achse<br>`max`: größte Koordinate der Achse | SNORM-16-Wert | – |
| `static double dequantize(short q, double min, double max)` | Rekonstruiert einen Wert aus einem SNORM-16-Wert. | `q`: quantisierter Wert<br>`min`: kleinste Koordinate der Achse<br>`max`: größte Koordinate der Achse | rekonstruierter Wert | – |
| `static short[] quantizePositions(float[] xyz, double[] min, double[] max)` | Quantisiert eine Position mit gegebener Bounding-Box. | `xyz`: Positionen als flaches Array `x0, y0, z0, x1, ...`<br>`min`: Bounding-Box-Minimum `{x, y, z}`<br>`max`: Bounding-Box-Maximum `{x, y, z}` | je Vertex vier Werte `x, y, z, 0` (Padding) | – |
| `static double[] dequantizePositions(short[] packed, double[] min, double[] max)` | Rekonstruiert Positionen aus quantisierten Werten (4 je Vertex). | `packed`: quantisierte Positionen aus `quantizePositions`<br>`min`: Bounding-Box-Minimum `{x, y, z}`<br>`max`: Bounding-Box-Maximum `{x, y, z}` | Positionen als flaches Array `x0, y0, z0, ...` | – |

## `VerticalOrientation`

```text
final enum VerticalOrientation
```

Unicode-Eigenschaft `Vertical_Orientation` nach UAX #50 (`#2632`). Die Tabelle liegt als Ressource `unicode/VerticalOrientation.txt` vor und enthält nur Bereiche mit einem Wert ungleich `R`; alle übrigen Code Points sind laut UAX #50 `R`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `U` | Upright: aufrecht, so wie im Zeichensatz gezeichnet. |
| `R` | Rotated: um 90 Grad im Uhrzeigersinn gedreht. |
| `Tu` | Transformed Upright: vertikale Variante, ersatzweise aufrecht. |
| `Tr` | Transformed Rotated: vertikale Variante, ersatzweise gedreht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalOrientation[] values()` | – | – | – | – |
| `static VerticalOrientation valueOf(String name)` | – | `name` | – | – |
| `static VerticalOrientation of(int codePoint)` | Liefert den `Vertical_Orientation`-Wert eines Code Points. | `codePoint`: Unicode-Skalarwert | `U`, `Tu`, `Tr` oder (Standard) `R` | – |

## `VerticalTextLayout`

```text
final class VerticalTextLayout
```

Tategaki-Layout mit UAX-#50-Orientierung und `vmtx`/`VORG`-Metriken (`#2632`) sowie Tatechuyoko-Querstellung (`#2633`). Alle Längen sind in Em (1,0 = Schriftgröße); `x` wächst nach rechts, `y` nach unten, die Spaltenmitte liegt bei `x = 0`. Pro Grapheme Cluster entsteht eine `Cell`: • `VerticalOrientation#U` und `VerticalOrientation#Tu`: aufrecht, Vorschub aus `vmtx` (`advanceHeight`), Ursprung aus `VORG`, horizontal zentriert; • `VerticalOrientation#R`: 90 Grad im Uhrzeigersinn gedreht, Vorschub ist der horizontale Vorschub, die Em-Box wird auf der Spaltenmitte zentriert; • `VerticalOrientation#Tu`/`VerticalOrientation#Tr`: bei vorhandener `vert`-Glyphe deren Form (`CellKind#VERTICAL_FORM`), sonst aufrecht bzw. gedreht; • Tatechuyoko (`{tcy}25{/tcy}` und automatisch genau zwei Ziffern): der ganze Lauf belegt exakt eine Vertikalzelle (Vorschub `1,0`), die Zeichen stehen nebeneinander im Geviert und werden bei Überbreite gestaucht. Spaltenumbrüche (`layoutColumns`) folgen UAX #14 (damit gelten die JLREQ-Kinsoku-Regeln für Klammern und schließende Satzzeichen) und trennen einen Tatechuyoko-Lauf nie.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextLayout.Metrics fromFont(OpenTypeFontFile font)` | Erzeugt Metriken aus einer OpenType-Schrift (`hmtx`, `vmtx`, `VORG`, `vert`). | `font`: geparste Schrift | Metriken in Em | – |
| `static VerticalTextLayout.Layout layout(String markup, VerticalTextLayout.Metrics metrics, VerticalTextLayout.Options options)` | Berechnet das Einspalten-Layout. | `markup`: Text, optional mit `{tcy}…{/tcy}`<br>`metrics`: Schriftmetriken<br>`options`: Optionen | Zellen mit Orientierung, Vorschüben und Ursprüngen | – |
| `static List<VerticalTextLayout.Column> layoutColumns(String markup, double maxLengthEm, VerticalTextLayout.Metrics metrics, VerticalTextLayout.Options options)` | Bricht das Layout in Spalten um: an UAX-#14-Möglichkeiten (JLREQ-Kinsoku für Klammern und schließende Zeichen), ohne einen Tatechuyoko-Lauf zu trennen. | `markup`: Text, optional mit `{tcy}…{/tcy}`<br>`maxLengthEm`: maximale Spaltenlänge in Em (`> 0`)<br>`metrics`: Schriftmetriken<br>`options`: Optionen | Spalten in Lesereihenfolge (erste Spalte steht ganz rechts) | – |

## `VerticalTextLayout.Cell`

```text
static final record VerticalTextLayout.Cell
```

Eine Layoutzelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `int` | Beginn im Klartext (UTF-16, ohne Tags) |
| `end` | `int` | Ende im Klartext (exklusiv) |
| `codePoint` | `int` | erster Code Point |
| `orientation` | `VerticalOrientation` | `Vertical_Orientation` des ersten Code Points |
| `kind` | `VerticalTextLayout.CellKind` | Darstellungsart |
| `y` | `double` | Oberkante der Zelle entlang der Spalte |
| `advance` | `double` | Länge der Zelle entlang der Spalte |
| `originX` | `double` | x des Glyphenursprungs relativ zur Spaltenmitte |
| `originY` | `double` | y des Glyphenursprungs (Grundlinie) in Spaltenrichtung |
| `rotationDegrees` | `int` | 0 oder 90 (im Uhrzeigersinn) |
| `inkAlongTop` | `double` | Beginn der Tinte entlang der Spalte |
| `inkAlongBottom` | `double` | Ende der Tinte entlang der Spalte |
| `inkCrossLeft` | `double` | linke Tintenkante quer zur Spalte |
| `inkCrossRight` | `double` | rechte Tintenkante quer zur Spalte |
| `contentWidth` | `double` | Breite des Inhalts quer zur Spalte (bei Tatechuyoko der gestauchte Lauf) |
| `tcyGlyphs` | `List<VerticalTextLayout.TcyGlyph>` | Zeichen einer Tatechuyoko-Zelle, sonst leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cell(int start, int end, int codePoint, VerticalOrientation orientation, VerticalTextLayout.CellKind kind, double y, double advance, double originX, double originY, int rotationDegrees, double inkAlongTop, double inkAlongBottom, double inkCrossLeft, double inkCrossRight, double contentWidth, List<VerticalTextLayout.TcyGlyph> tcyGlyphs)` | – | `start`<br>`end`<br>`codePoint`<br>`orientation`<br>`kind`<br>`y`<br>`advance`<br>`originX`<br>`originY`<br>`rotationDegrees`<br>`inkAlongTop`<br>`inkAlongBottom`<br>`inkCrossLeft`<br>`inkCrossRight`<br>`contentWidth`<br>`tcyGlyphs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VerticalTextLayout.Cell shifted(double dy)` | Verschiebt die Zelle entlang der Spalte. | `dy`: Verschiebung in Em | verschobene Kopie | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int start()` | – | – | – | – |
| `int end()` | – | – | – | – |
| `int codePoint()` | – | – | – | – |
| `VerticalOrientation orientation()` | – | – | – | – |
| `VerticalTextLayout.CellKind kind()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double advance()` | – | – | – | – |
| `double originX()` | – | – | – | – |
| `double originY()` | – | – | – | – |
| `int rotationDegrees()` | – | – | – | – |
| `double inkAlongTop()` | – | – | – | – |
| `double inkAlongBottom()` | – | – | – | – |
| `double inkCrossLeft()` | – | – | – | – |
| `double inkCrossRight()` | – | – | – | – |
| `double contentWidth()` | – | – | – | – |
| `List<VerticalTextLayout.TcyGlyph> tcyGlyphs()` | – | – | – | – |

## `VerticalTextLayout.CellKind`

```text
static final enum VerticalTextLayout.CellKind
```

Darstellungsart einer Zelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UPRIGHT` | Aufrecht. |
| `ROTATED` | Um 90 Grad im Uhrzeigersinn gedreht. |
| `VERTICAL_FORM` | Aufrecht mit der `vert`-Glyphe. |
| `TATECHUYOKO` | Tatechuyoko: mehrere Zeichen nebeneinander in einer Zelle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextLayout.CellKind[] values()` | – | – | – | – |
| `static VerticalTextLayout.CellKind valueOf(String name)` | – | `name` | – | – |

## `VerticalTextLayout.Column`

```text
static final record VerticalTextLayout.Column
```

Eine umgebrochene Spalte (Zellen relativ zur Spaltenoberkante).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cells` | `List<VerticalTextLayout.Cell>` | Zellen |
| `length` | `double` | Länge der Spalte in Em |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Column(List<VerticalTextLayout.Cell> cells, double length)` | – | `cells`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VerticalTextLayout.Cell> cells()` | – | – | – | – |
| `double length()` | – | – | – | – |

## `VerticalTextLayout.Layout`

```text
static final record VerticalTextLayout.Layout
```

Ergebnis eines Einspalten-Layouts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `plainText` | `String` | Klartext ohne `{tcy}`-Tags |
| `cells` | `List<VerticalTextLayout.Cell>` | Zellen in Lesereihenfolge (von oben nach unten) |
| `length` | `double` | Gesamtlänge der Spalte in Em |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(String plainText, List<VerticalTextLayout.Cell> cells, double length)` | – | `plainText`<br>`cells`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String plainText()` | – | – | – | – |
| `List<VerticalTextLayout.Cell> cells()` | – | – | – | – |
| `double length()` | – | – | – | – |

## `VerticalTextLayout.Metrics`

```text
static interface VerticalTextLayout.Metrics
```

Schriftmetriken in Em (1,0 = Schriftgröße), je Code Point.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double horizontalAdvance(int codePoint, boolean verticalForm)` | Horizontaler Vorschub. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | Vorschub in Em | – |
| `double verticalAdvance(int codePoint, boolean verticalForm)` | Vertikaler Vorschub (`vmtx`). | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | Vorschub in Em | – |
| `double verticalOriginY(int codePoint, boolean verticalForm)` | Vertikaler Ursprung (`VORG`): Abstand Oberkante der Zelle zur Grundlinie. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | y des Ursprungs in Em (nach oben positiv) | – |
| `double[] ink(int codePoint, boolean verticalForm)` | Tinten-Box der Glyphe relativ zu ihrem Ursprung. | `codePoint`: Code Point<br>`verticalForm`: `true` für die `vert`-Glyphe | `{xMin, yMin, xMax, yMax}` in Em (y nach oben) oder `null` ohne Kontur | – |
| `boolean hasVerticalForm(int codePoint)` | Gibt an, ob für den Code Point eine `vert`-Glyphe existiert. | `codePoint`: Code Point | `true`, wenn eine vertikale Form vorhanden ist | – |
| `double ascender()` | Liefert den Ascender. | – | Ascender in Em | – |
| `double descender()` | Liefert den Descender. | – | Descender in Em (negativ) | – |

## `VerticalTextLayout.Options`

```text
static final record VerticalTextLayout.Options
```

Layout-Optionen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `autoTwoDigitTatechuyoko` | `boolean` | `true`: genau zweistellige Ziffernfolgen werden automatisch Tatechuyoko |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `VerticalTextLayout.Options` | – | Standard: automatische Zwei-Ziffern-Querstellung an. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(boolean autoTwoDigitTatechuyoko)` | – | `autoTwoDigitTatechuyoko` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean autoTwoDigitTatechuyoko()` | – | – | – | – |

## `VerticalTextLayout.TcyGlyph`

```text
static final record VerticalTextLayout.TcyGlyph
```

Ein Zeichen innerhalb einer Tatechuyoko-Zelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `codePoint` | `int` | Code Point |
| `originX` | `double` | x des Glyphenursprungs relativ zur Spaltenmitte (Em) |
| `scaleX` | `double` | horizontale Stauchung (1,0 = unverändert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TcyGlyph(int codePoint, double originX, double scaleX)` | – | `codePoint`<br>`originX`<br>`scaleX` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int codePoint()` | – | – | – | – |
| `double originX()` | – | – | – | – |
| `double scaleX()` | – | – | – | – |

## `VerticalTextRenderer`

```text
final class VerticalTextRenderer
```

Setzt Text senkrecht (`#2700`): Spalten von rechts nach links nach `VerticalTextLayout`, mit Furigana rechts (`{ruby=…}`) und zusätzlich links nach `|` (`#2655`), Zhuyin neben jedem Zeichen (`#2663`) und Lesemarken links unten (`{kunten=レ}`, `#2712`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PITCH` | `float` | `2.0` | Spaltenabstand in Schriftgrößen: Zelle plus je eine halbe Lesehilfe beiderseits. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextRenderer.Layout layout(TextTagParser.ParsedRichText text, FontManager fonts, float size, float right, float top, float height, String colorHex, boolean uploadGl)` | Setzt den Text. | `text`: Text mit Tags<br>`fonts`: Schriften<br>`size`: Schriftgröße in Pixeln<br>`right`: rechte Kante der ersten Spalte<br>`top`: Oberkante<br>`height`: Spaltenhöhe<br>`colorHex`: Grundfarbe<br>`uploadGl`: Atlanten hochladen | Zeichen in Lesereihenfolge | – |
| `static void render(RenderPipeline2D pipeline, VerticalTextRenderer.Layout layout, int visible, float alpha)` | Zeichnet die Glyphen bis zum Schreibmaschinenstand. | `pipeline`: Pipeline<br>`layout`: Ergebnis von `layout`<br>`visible`: sichtbare Grundzeichen, negativ für alle<br>`alpha`: Deckkraft | – | – |

## `VerticalTextRenderer.Glyph`

```text
static final record VerticalTextRenderer.Glyph
```

Ein gesetztes Zeichen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `codePoint` | `int` | Zeichen |
| `role` | `VerticalTextRenderer.Role` | Rolle |
| `column` | `int` | Spalte, 0 steht ganz rechts (Mongolisch: ganz links) |
| `charIndex` | `int` | Zeichen des Grundtexts, für die Schreibmaschine |
| `cell` | `Rect2f` | Feld des Zeichens vor der Drehung |
| `glyph` | `Rect2f` | Bild vor der Drehung; leer ohne Kontur |
| `pivot` | `Vec2f` | Drehpunkt |
| `degrees` | `float` | Drehung im Uhrzeigersinn |
| `atlas` | `FontAtlas` | Glyphen-Seite |
| `uv` | `Rect2f` | Ausschnitt |
| `color` | `float[]` | Farbe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Glyph(int codePoint, VerticalTextRenderer.Role role, int column, int charIndex, Rect2f cell, Rect2f glyph, Vec2f pivot, float degrees, FontAtlas atlas, Rect2f uv, float[] color)` | – | `codePoint`<br>`role`<br>`column`<br>`charIndex`<br>`cell`<br>`glyph`<br>`pivot`<br>`degrees`<br>`atlas`<br>`uv`<br>`color` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int codePoint()` | – | – | – | – |
| `VerticalTextRenderer.Role role()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `int charIndex()` | – | – | – | – |
| `Rect2f cell()` | – | – | – | – |
| `Rect2f glyph()` | – | – | – | – |
| `Vec2f pivot()` | – | – | – | – |
| `float degrees()` | – | – | – | – |
| `FontAtlas atlas()` | – | – | – | – |
| `Rect2f uv()` | – | – | – | – |
| `float[] color()` | – | – | – | – |

## `VerticalTextRenderer.Layout`

```text
static final record VerticalTextRenderer.Layout
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glyphs` | `List<VerticalTextRenderer.Glyph>` | Zeichen |
| `columns` | `int` | Anzahl Spalten |
| `pitch` | `float` | Spaltenbreite in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(List<VerticalTextRenderer.Glyph> glyphs, int columns, float pitch)` | – | `glyphs`<br>`columns`<br>`pitch` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VerticalTextRenderer.Glyph> glyphs()` | – | – | – | – |
| `int columns()` | – | – | – | – |
| `float pitch()` | – | – | – | – |

## `VerticalTextRenderer.Role`

```text
static final enum VerticalTextRenderer.Role
```

Rolle eines Zeichens.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BASE` | Grundtext. |
| `OVER` | Lesehilfe rechts. |
| `UNDER` | Lesehilfe links. |
| `ZHUYIN` | Zhuyin-Zeichen. |
| `TONE` | Zhuyin-Ton neben der Zhuyin-Spalte. |
| `KUNTEN` | Lesemarke. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VerticalTextRenderer.Role[] values()` | – | – | – | – |
| `static VerticalTextRenderer.Role valueOf(String name)` | – | `name` | – | – |

## `VhsGlitchPass`

```text
final class VhsGlitchPass
```

VHS-Tracking- und Datamosh-Preset als ein Composer-Pass (`#1538`): Chroma-Unterabtastung, Zeilen-Jitter, Block-Fehler, Tracking-Band und Bandrauschen, zeitgesteuert und reproduzierbar (ganzzahliger Hash, 24 Bilder/s). Bei Intensität `0` wird der Pass im `PostFxComposer` abgeschaltet; seine Leser lesen dann direkt seinen Eingang, es entsteht weder ein Ziel-Puffer noch eine Kopie.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform float uIntensity; uniform int uFrame; out vec4 fragColor; float rnd(int a, int b, int c) { uint h = uint(a) * 374761393u + uint(b) * 668265263u + uint(c) * 2246822519u; h = (h ^ (h >> 13u)) * 1274126177u; h ^= h >> 16u; return float(h >> 8u) / 16777216.0; } void main() { ivec2 size = textureSize(uSource, 0); ivec2 p = ivec2(gl_FragCoord.xy); int shift = int(floor((rnd(p.y / 2, uFrame, 1) - 0.5) * 8.0 * uIntensity + 0.5)); if (rnd(p.x / 32, p.y / 8, 1000 + uFrame / 2) < 0.06 * uIntensity) { shift += int(rnd(p.x / 32, p.y / 8, 2000 + uFrame / 2) * 48.0) - 24; } int band = (uFrame * 3) % (size.y + 16) - 16; bool tracking = p.y >= band && p.y < band + 16; if (tracking) { shift += int(floor(12.0 * uIntensity + 0.5)); } int x = clamp(p.x + shift, 0, size.x - 1); vec3 c = texelFetch(uSource, ivec2(x, p.y), 0).rgb; vec3 sum = vec3(0.0); int base = x - x % 4; for (int i = 0; i < 4; ++i) { sum += texelFetch(uSource, ivec2(min(base + i, size.x - 1), p.y), 0).rgb; } vec3 low = sum * 0.25; vec3 weights = vec3(0.299, 0.587, 0.114); vec3 chroma = mix(c - dot(c, weights), low - dot(low, weights), uIntensity); float noise = (rnd(p.x, p.y, 3000 + uFrame) - 0.5) * (tracking ? 0.5 : 0.12) * uIntensity; fragColor = vec4(clamp(dot(c, weights) + chroma + noise, 0.0, 1.0), 1.0); } "` | Fragment-Shader. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VhsGlitchPass(PostFxComposer composer, String passName)` | Hängt den Pass an das Ende der Kette, zunächst mit Intensität `0` (umgangen). | `composer`: Ziel-Composer<br>`passName`: Name des Passes und seines Ausgangs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setIntensity(float value)` | Setzt die Stärke; der Graph wird nur beim Wechsel zwischen aus und an neu gebaut. | `value`: Stärke `0..1` | – | `IllegalArgumentException`: außerhalb des Bereichs |
| `float intensity()` | Liefert die Stärke. | – | `0..1` | – |
| `static int frameAt(double seconds)` | Bildnummer zur Zeit (24 Bilder je Sekunde). | `seconds`: Zeit | Bildnummer | – |
| `static float[] apply(float[] rgb, int width, int height, float intensity, int frame)` | CPU-Referenz des Shaders. | `rgb`: Quelle, `3·w·h`<br>`width`: Breite<br>`height`: Höhe<br>`intensity`: Stärke<br>`frame`: Bildnummer | Ausgabe | – |

## `VhsGlitchPass.GlPass`

```text
static final class VhsGlitchPass.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, float intensity, int frame, int targetFbo, int width, int height)` | Rendert den Effekt. | `sourceTexture`: Quelle<br>`intensity`: Stärke<br>`frame`: Bildnummer<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `VideoPlayer`

```text
final class VideoPlayer implements AutoCloseable
```

Video playback controller supporting pluggable `FrameSource` streams, deterministic procedural test frames (`ProceduralTestFrameSource`), live FFmpeg raw RGBA process streaming on Java 21 Virtual Threads (`FfmpegProcessFrameSource`), and optional OpenGL 2D texture uploads.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VideoPlayer()` | Creates a headless-safe `VideoPlayer` with OpenGL texture uploads disabled. | – | – |
| `VideoPlayer(boolean glEnabled)` | Creates a `VideoPlayer` with explicit OpenGL upload control. | `glEnabled`: `true` to upload decoded frames to an OpenGL `Texture` | – |
| `VideoPlayer(EngineLogger logger, boolean glEnabled)` | Creates a `VideoPlayer` with explicit logger and OpenGL upload control. | `logger`: structured engine logger (non-null)<br>`glEnabled`: `true` to upload decoded frames to an OpenGL `Texture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void play(Path videoPath)` | Begins playback from a filesystem video path using `FfmpegProcessFrameSource`. Fails gracefully without crashing if `ffmpeg` or the file is absent. | `videoPath`: path to the video file (non-null) | – | – |
| `void play(VideoPlayer.FrameSource source)` | Begins playback using a caller-supplied `FrameSource`. | `source`: frame producer (non-null) | – | – |
| `void pause()` | Pauses playback if currently playing. | – | – | – |
| `void resume()` | Resumes playback if currently paused. | – | – | – |
| `void stop()` | Stops playback and resets the active `FrameSource` back to frame 0. | – | – | – |
| `void setLoop(boolean loop)` | Enables or disables automatic looping at end-of-stream. | `loop`: `true` to restart from frame 0 at EOF | – | – |
| `boolean isLoop()` | Returns `true` if looping is enabled. | – | `true` if looping is enabled | – |
| `void update(double dt)` | Advances video frame timing by `dt` seconds, pulling new frames at the source's FPS and uploading to OpenGL if enabled. | `dt`: elapsed frame delta in seconds | – | – |
| `void close()` | – | – | – | – |
| `Texture getCurrentTexture()` | Returns latest uploaded OpenGL `Texture`, or `null` when GL is disabled or no frame uploaded. | – | latest uploaded OpenGL `Texture`, or `null` when GL is disabled or no frame uploaded | – |
| `byte[] getLatestFrameRgba()` | Returns defensive copy of the most recently decoded straight RGBA8 frame, or `null`. | – | defensive copy of the most recently decoded straight RGBA8 frame, or `null` | – |
| `VideoPlayer.FrameSource getFrameSource()` | Returns active `FrameSource`, or `null`. | – | active `FrameSource`, or `null` | – |
| `void skip()` | Immediately skips/cancels active video playback, transitions to `State#ENDED`, releases any buffered pixel array and GPU texture handle, and resets the stream. | – | – | – |
| `VideoPlayer.State getState()` | Returns current playback `State`. | – | current playback `State` | – |
| `boolean isPlaying()` | Returns whether playing is active. | – | the resulting value | – |
| `boolean isPaused()` | Returns whether paused is active. | – | the resulting value | – |
| `boolean isStopped()` | Returns whether stopped is active. | – | the resulting value | – |
| `boolean isEnded()` | Returns whether ended is active. | – | the resulting value | – |
| `long getCurrentFrameIndex()` | Returns zero-based index of the currently displayed frame, or `-1` if none. | – | zero-based index of the currently displayed frame, or `-1` if none | – |
| `int getWidth()` | Returns current video width in pixels, or `0` if no source is attached. | – | current video width in pixels, or `0` if no source is attached | – |
| `int getHeight()` | Returns current video height in pixels, or `0` if no source is attached. | – | current video height in pixels, or `0` if no source is attached | – |
| `double getFps()` | Returns nominal video frame rate, or `0.0` if no source is attached. | – | nominal video frame rate, or `0.0` if no source is attached | – |
| `boolean isGlEnabled()` | Returns `true` if OpenGL texture uploading is enabled. | – | `true` if OpenGL texture uploading is enabled | – |
| `void setGlEnabled(boolean glEnabled)` | Enables or disables OpenGL texture upload on frame updates. | `glEnabled`: `true` to upload decoded frames to OpenGL | – | – |

## `VideoPlayer.FfmpegProcessFrameSource`

```text
static final class VideoPlayer.FfmpegProcessFrameSource implements VideoPlayer.FrameSource
```

Streaming `FrameSource` backed by an external `ffmpeg` process outputting raw `rgba` frames on stdout and decoded asynchronously on a Java 21 Virtual Thread into a bounded frame queue. If `ffmpeg` is unavailable on `PATH` or the video file cannot be opened, errors are logged via `EngineLogger` and `nextRgbaFrame()` gracefully returns `null` without throwing or crashing the engine.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FfmpegProcessFrameSource(Path videoPath)` | Opens a video stream probing dimensions and frame rate via `ffprobe` when available. | `videoPath`: path to the video asset | – |
| `FfmpegProcessFrameSource(Path videoPath, int width, int height, double fps)` | Opens a video stream with explicit target dimensions and FPS. | `videoPath`: path to the video asset<br>`width`: target output width in pixels<br>`height`: target output height in pixels<br>`fps`: nominal playback FPS | – |
| `FfmpegProcessFrameSource(Path videoPath, int width, int height, double fps, EngineLogger logger)` | Opens a video stream with explicit dimensions, FPS, and logger. | `videoPath`: path to the video asset<br>`width`: target width (`<= 0` to auto-probe via `ffprobe`)<br>`height`: target height (`<= 0` to auto-probe via `ffprobe`)<br>`fps`: nominal FPS (`<= 0` to auto-probe via `ffprobe`)<br>`logger`: structured logger (nullable) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isFfmpegAvailable()` | Checks whether `ffmpeg` is executable on the system `PATH`. | – | `true` if `ffmpeg -version` exits cleanly | – |
| `int getWidth()` | – | – | – | – |
| `int getHeight()` | – | – | – | – |
| `double getFps()` | – | – | – | – |
| `byte[] nextRgbaFrame()` | – | – | – | – |
| `void reset()` | – | – | – | – |
| `void close()` | – | – | – | – |
| `boolean isAvailable()` | Returns `true` if the FFmpeg process launched successfully. | – | `true` if the FFmpeg process launched successfully | – |
| `String getErrorMessage()` | Returns diagnostic error message if launch failed, or `null`. | – | diagnostic error message if launch failed, or `null` | – |

## `VideoPlayer.FrameSource`

```text
static interface VideoPlayer.FrameSource extends AutoCloseable
```

Pluggable decoded RGBA frame producer for video playback.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int getWidth()` | Returns frame width in pixels (`> 0`). | – | frame width in pixels (`> 0`) | – |
| `int getHeight()` | Returns frame height in pixels (`> 0`). | – | frame height in pixels (`> 0`) | – |
| `double getFps()` | Returns nominal playback frame rate in frames per second (`> 0`). | – | nominal playback frame rate in frames per second (`> 0`) | – |
| `byte[] nextRgbaFrame()` | Returns the next tightly packed top-to-bottom RGBA8 frame (`4 * width * height` bytes), or `null` when end-of-stream is reached. | – | RGBA8 frame bytes, or `null` on EOF | – |
| `void reset()` | Resets the stream back to frame 0 so playback can loop or restart. | – | – | – |
| `void close()` | – | – | – | – |

## `VideoPlayer.ProceduralTestFrameSource`

```text
static final class VideoPlayer.ProceduralTestFrameSource implements VideoPlayer.FrameSource
```

Deterministic, headless-safe procedural RGBA frame generator suitable for unit tests and animated fallback backgrounds.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProceduralTestFrameSource(int width, int height, double fps)` | Creates an infinite procedural frame source. | `width`: frame width in pixels (`> 0`)<br>`height`: frame height in pixels (`> 0`)<br>`fps`: frames per second (`> 0`) | – |
| `ProceduralTestFrameSource(int width, int height, double fps, int totalFrames)` | Creates a procedural frame source with an optional finite frame limit. | `width`: frame width in pixels (`> 0`)<br>`height`: frame height in pixels (`> 0`)<br>`fps`: frames per second (`> 0`)<br>`totalFrames`: maximum frames before EOF (`<= 0` means infinite) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int getWidth()` | – | – | – | – |
| `int getHeight()` | – | – | – | – |
| `double getFps()` | – | – | – | – |
| `byte[] nextRgbaFrame()` | – | – | – | – |
| `void reset()` | – | – | – | – |
| `void close()` | – | – | – | – |
| `int getFrameIndex()` | Returns zero-based index of the next frame to be emitted. | – | zero-based index of the next frame to be emitted | – |
| `int getTotalFrames()` | Returns total finite frames, or `<= 0` if infinite. | – | total finite frames, or `<= 0` if infinite | – |

## `VideoPlayer.State`

```text
static final enum VideoPlayer.State
```

Playback lifecycle state of a `VideoPlayer`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STOPPED` | Stopped option. |
| `PLAYING` | Playing option. |
| `PAUSED` | Paused option. |
| `ENDED` | Ended option. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VideoPlayer.State[] values()` | – | – | – | – |
| `static VideoPlayer.State valueOf(String name)` | – | `name` | – | – |

## `VirtualCamera`

```text
final class VirtualCamera
```

Virtuelle Kamera für den `CameraBrain` (`#1627`): ein benannter Kamerazustand mit Priorität. Die Kamera rendert nicht selbst; der `CameraBrain` wählt unter allen aktivierten Kameras die mit der höchsten Priorität und überblendet bei einem Wechsel. Zustand und Priorität dürfen sich jederzeit ändern (z. B. eine Verfolgerkamera, die ihre Position jeden Tick nachführt).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualCamera(String name, int priority, VirtualCamera.State state)` | Erzeugt eine virtuelle Kamera. | `name`: eindeutiger Name<br>`priority`: Priorität (höher gewinnt)<br>`state`: Anfangszustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen. | – | Name | – |
| `int priority()` | Liefert die Priorität. | – | Priorität | – |
| `void setPriority(int newPriority)` | Setzt die Priorität; bei Gleichstand gewinnt die zuletzt angehobene bzw. aktivierte Kamera. | `newPriority`: neue Priorität | – | – |
| `boolean isEnabled()` | Gibt an, ob die Kamera am Auswahlverfahren teilnimmt. | – | `true`, wenn aktiviert | – |
| `void setEnabled(boolean value)` | Aktiviert oder deaktiviert die Kamera. | `value`: neuer Zustand | – | – |
| `VirtualCamera.State state()` | Liefert den aktuellen Zustand. | – | Zustand | – |
| `void setState(VirtualCamera.State newState)` | Setzt den Zustand. | `newState`: neuer Zustand | – | – |

## `VirtualCamera.State`

```text
static final record VirtualCamera.State
```

Kamerazustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vec3` | Weltposition |
| `rotation` | `Quat` | Orientierung (Kamera blickt entlang lokal `-z`, oben = lokal `+y`) |
| `fovDegrees` | `double` | vertikales Sichtfeld in Grad |
| `focusDistance` | `double` | Fokusdistanz der Tiefenunschärfe |
| `aperture` | `double` | Blendenzahl (f-Stop) der Tiefenunschärfe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(Vec3 position, Quat rotation, double fovDegrees, double focusDistance, double aperture)` | Validiert den Zustand. | `position`: Weltposition<br>`rotation`: Orientierung<br>`fovDegrees`: Sichtfeld<br>`focusDistance`: Fokusdistanz<br>`aperture`: Blendenzahl | `IllegalArgumentException`: bei Sichtfeld außerhalb `(0, 180)` oder nicht positiver DoF |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VirtualCamera.State blend(VirtualCamera.State target, double t)` | Interpoliert deterministisch zu einem Zielzustand: Position, Sichtfeld und DoF linear, Rotation per normalisierter Quaternion-Interpolation entlang des kürzeren Bogens. | `target`: Zielzustand<br>`t`: Gewicht `0..1` | Zwischenzustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 position()` | – | – | – | – |
| `Quat rotation()` | – | – | – | – |
| `double fovDegrees()` | – | – | – | – |
| `double focusDistance()` | – | – | – | – |
| `double aperture()` | – | – | – | – |

## `VirtualShadowMap`

```text
final class VirtualShadowMap
```

Virtual-Shadow-Map-Clipmap (`#1716`): je Stufe eine virtuelle 16k×16k-Karte aus Seiten; nur Seiten, die sichtbare Bildschirmpixel brauchen, belegen einen Platz im physischen Pool. Die Stufe wird abgerundet gewählt, der Schatten-Texel ist dadurch nie größer als der Pixel-Fußabdruck (Stufe 0 begrenzt nach unten: dort gilt `Texel = baseTexel`). Koordinaten sind Positionen in der Lichtebene relativ zum Clipmap-Zentrum (Kamera). Ein voller Pool wird gemeldet und nie durch heimliches Vergröbern kaschiert. Das Rendern der Seiten selbst ist Sache des Schatten-Passes.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VIRTUAL_SIZE` | `int` | `16384` | Virtuelle Auflösung je Stufe in Texeln. |
| `PAGE_SIZE` | `int` | `128` | Kantenlänge einer Seite in Texeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualShadowMap(double baseTexel, int levels, int poolPages)` | Erzeugt die Clipmap. | `baseTexel`: Welt-Texelgröße der feinsten Stufe<br>`levels`: Anzahl Stufen<br>`poolPages`: physische Seiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double pixelFootprint(double distance, double verticalFovRad, int screenHeight)` | Weltgröße eines Bildschirmpixels in gegebener Entfernung. | `distance`: Entfernung<br>`verticalFovRad`: vertikaler Öffnungswinkel<br>`screenHeight`: Bildschirmhöhe in Pixeln | Fußabdruck | – |
| `double texelSize(int level)` | Welt-Texelgröße einer Stufe. | `level`: Stufe | Texelgröße | – |
| `int levelFor(double footprint, double x, double y)` | Stufe für einen Fußabdruck und eine Lage; nie gröber als der Fußabdruck, außer die Lage liegt außerhalb. | `footprint`: Pixel-Fußabdruck<br>`x`: Lage X relativ zum Zentrum<br>`y`: Lage Y relativ zum Zentrum | Stufe | `IllegalStateException`: wenn keine ausreichend feine Stufe die Lage abdeckt |
| `VirtualShadowMap.Page mark(double x, double y, double footprint)` | Merkt die Seite vor, die ein sichtbarer Pixel braucht. | `x`: Lage X in der Lichtebene<br>`y`: Lage Y in der Lichtebene<br>`footprint`: Pixel-Fußabdruck | benötigte Seite | – |
| `Set<VirtualShadowMap.Page> allocate()` | Belegt die vorgemerkten Seiten im Pool und gibt nicht mehr benötigte frei. | – | Seiten, die neu belegt wurden und gerendert werden müssen | `IllegalStateException`: wenn der Pool nicht ausreicht |
| `int physicalSlot(VirtualShadowMap.Page page)` | Physischer Platz einer Seite. | `page`: Seite | Platz oder `-1` | – |
| `int residentPages()` | Anzahl belegter Seiten. | – | Anzahl | – |

## `VirtualShadowMap.Page`

```text
static final record VirtualShadowMap.Page
```

Adresse einer virtuellen Seite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `int` | Clipmap-Stufe |
| `x` | `int` | Seiten-Index X |
| `y` | `int` | Seiten-Index Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Page(int level, int x, int y)` | – | `level`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int level()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `VirtualTileMap2D`

```text
final class VirtualTileMap2D
```

Virtuelle 32K×32K-Kachelkarte (`#1512`): 256×256-Kacheln mit Mip-Stufen werden nach Bedarf in einen festen Pool geladen (LRU). Eine Indirection-Textur verweist je Kachel auf die feinste residente Stufe; die gröbste Kachel ist immer resident (Fallback während des Ladens). Den Bedarf liefert ein Feedback-Pass.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WORLD_SIZE` | `int` | `32768` | Kartenkante in Texeln. |
| `TILE_SIZE` | `int` | `256` | Kachelkante in Texeln. |
| `MAX_VRAM_BYTES` | `long` | `134217728` | Obergrenze des Kachel-VRAM. |
| `LEVELS` | `int` | `8` | Mip-Stufen (0 = volle Auflösung, `LEVELS − 1` = eine Kachel). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualTileMap2D(int poolTiles)` | Erzeugt die Residenzverwaltung; die Wurzelkachel belegt Layer 0 und ist vom Aufrufer zu laden. | `poolTiles`: Kacheln im Pool | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualTileMap2D.TileId root()` | Die immer residente Kachel. | – | Wurzel | – |
| `static int level(float texelsPerPixel)` | Mip-Stufe zu einer Vergrößerung. | `texelsPerPixel`: Texel je Bildschirmpixel | Stufe | – |
| `static Set<VirtualTileMap2D.TileId> visibleTiles(float centerX, float centerY, float texelsPerPixel, int width, int height)` | Sichtbare Kacheln einer Kamera (CPU-Gegenstück des Feedback-Passes). | `centerX`: Kameramitte x in Texeln<br>`centerY`: Kameramitte y<br>`texelsPerPixel`: Zoom<br>`width`: Bildbreite<br>`height`: Bildhöhe | Kacheln | – |
| `List<VirtualTileMap2D.Upload> update(Collection<VirtualTileMap2D.TileId> requested, int maxUploads)` | Verarbeitet den Bedarf eines Bildes. | `requested`: benötigte Kacheln<br>`maxUploads`: höchstens so viele Ladeaufträge (gröbste zuerst) | auszuführende Ladeaufträge | – |
| `VirtualTileMap2D.TileId resolve(VirtualTileMap2D.TileId tile)` | Feinste residente Kachel, die eine Adresse abdeckt. | `tile`: gewünschte Kachel | residente Kachel (Vorfahre oder sie selbst) | – |
| `int residentCount()` | Anzahl residenter Kacheln. | – | Kacheln | – |

## `VirtualTileMap2D.GlPass`

```text
static final class VirtualTileMap2D.GlPass implements AutoCloseable
```

GPU-Seite: Kachel-Array, Indirection-Textur und Feedback-Pass (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height, int poolTiles, VirtualTileMap2D.TileSource source)` | Legt Pool, Indirection und Feedback-Ziel an und lädt die Wurzelkachel. | `width`: Bildbreite<br>`height`: Bildhöhe<br>`poolTiles`: Kacheln im Pool<br>`source`: Kachelquelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long vramBytes()` | Aktiver VRAM von Pool, Indirection und Feedback-Ziel in Bytes. | – | Bytes | – |
| `VirtualTileMap2D cache()` | Residenzverwaltung. | – | Cache | – |
| `int render(float centerX, float centerY, float texelsPerPixel, int maxUploads, int targetFbo)` | Feedback, Nachladen und Zeichnen eines Bildes. | `centerX`: Kameramitte x<br>`centerY`: Kameramitte y<br>`texelsPerPixel`: Zoom<br>`maxUploads`: Ladeaufträge je Bild<br>`targetFbo`: Ziel in Bildgröße | Zahl geladener Kacheln | – |
| `void close()` | – | – | – | – |

## `VirtualTileMap2D.TileId`

```text
static final record VirtualTileMap2D.TileId
```

Kachel-Adresse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `int` | Mip-Stufe |
| `x` | `int` | Kachelspalte |
| `y` | `int` | Kachelzeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileId(int level, int x, int y)` | – | `level`<br>`x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int level()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `VirtualTileMap2D.TileSource`

```text
static interface VirtualTileMap2D.TileSource
```

Füllt Kachelpixel; `x/y` sind Texel der Stufe inklusive eines Rands von einem Texel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int rgb(int level, int x, int y)` | Farbe eines Texels. | `level`: Mip-Stufe<br>`x`: Texelspalte der Stufe<br>`y`: Texelzeile der Stufe | `0xRRGGBB` | – |

## `VirtualTileMap2D.Upload`

```text
static final record VirtualTileMap2D.Upload
```

Ladeauftrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tile` | `VirtualTileMap2D.TileId` | Kachel |
| `layer` | `int` | Ziel-Layer im Pool |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Upload(VirtualTileMap2D.TileId tile, int layer)` | – | `tile`<br>`layer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VirtualTileMap2D.TileId tile()` | – | – | – | – |
| `int layer()` | – | – | – | – |

## `VkDebugMessenger`

```text
final class VkDebugMessenger
```

Router für `VK_EXT_debug_utils`-Meldungen (`#4631`): leitet jede Meldung nach Schweregrad in das Engine-Log und ab Mindest-Schweregrad als `ProblemEntry` in das Studio-Problems-Panel (`ProblemsSink`) — mit Objektnamen (`vkSetDebugUtilsObjectNameEXT`, siehe `setObjectName`) und einem Hash des Java-Callstacks. Wiederholungen derselben Meldung zum selben Objekt vom selben Aufrufort erzeugen keinen zweiten Eintrag, sondern erhöhen `ProblemEntry#occurrences()`. `onMessage(Message)` entspricht dem `PFN_vkDebugUtilsMessengerCallbackEXT`; ein natives Backend ruft es aus dem Callback auf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VkDebugMessenger(EngineLogger log, VkDebugMessenger.ProblemsSink sink, VkDebugMessenger.Severity minProblemSeverity)` | Erzeugt den Router. | `log`: Engine-Log<br>`sink`: Problems-Panel<br>`minProblemSeverity`: kleinster Schweregrad, der im Problems-Panel landet (üblich: `Severity#WARNING`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setObjectName(long handle, String name)` | Vergibt einen Debug-Namen (`vkSetDebugUtilsObjectNameEXT`). | `handle`: Objekt-Handle<br>`name`: Name | – | – |
| `void clearObjectName(long handle)` | Entfernt den Namen eines zerstörten Objekts. | `handle`: Objekt-Handle | – | – |
| `void onMessage(VkDebugMessenger.Message message)` | Verarbeitet eine Meldung; der Callstack-Hash wird aus dem aktuellen Java-Callstack gebildet. | `message`: Meldung | – | – |
| `void onMessage(VkDebugMessenger.Message message, int callstackHash)` | Verarbeitet eine Meldung mit vorgegebenem Callstack-Hash (z. B. von einem Aufzeichnungs-Thread). | `message`: Meldung<br>`callstackHash`: Hash | – | – |
| `List<VkDebugMessenger.ProblemEntry> problems()` | Momentaufnahme der Problems-Einträge samt Wiederholungszähler. | – | Einträge in Eintreffensreihenfolge | – |

## `VkDebugMessenger.Message`

```text
static final record VkDebugMessenger.Message
```

Eingehende Meldung (`VkDebugUtilsMessengerCallbackDataEXT`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `VkDebugMessenger.Severity` | Schweregrad |
| `type` | `VkDebugMessenger.MessageType` | Meldungsart |
| `messageIdName` | `String` | `pMessageIdName`, z. B. eine VUID |
| `text` | `String` | `pMessage` |
| `objects` | `List<VkDebugMessenger.ObjectRef>` | betroffene Objekte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Message(VkDebugMessenger.Severity severity, VkDebugMessenger.MessageType type, String messageIdName, String text, List<VkDebugMessenger.ObjectRef> objects)` | Validiert und kopiert die Werte. | `severity`: Schweregrad<br>`type`: Meldungsart<br>`messageIdName`: Meldungs-ID<br>`text`: Text<br>`objects`: Objekte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VkDebugMessenger.Severity severity()` | – | – | – | – |
| `VkDebugMessenger.MessageType type()` | – | – | – | – |
| `String messageIdName()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `List<VkDebugMessenger.ObjectRef> objects()` | – | – | – | – |

## `VkDebugMessenger.MessageType`

```text
static final enum VkDebugMessenger.MessageType
```

`VkDebugUtilsMessageTypeFlagBitsEXT`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GENERAL` | Allgemein. |
| `VALIDATION` | Validation. |
| `PERFORMANCE` | Performance. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VkDebugMessenger.MessageType[] values()` | – | – | – | – |
| `static VkDebugMessenger.MessageType valueOf(String name)` | – | `name` | – | – |

## `VkDebugMessenger.ObjectRef`

```text
static final record VkDebugMessenger.ObjectRef
```

Ein betroffenes Vulkan-Objekt (`VkDebugUtilsObjectNameInfoEXT`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `VulkanObjectType` | Objekttyp |
| `handle` | `long` | Handle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectRef(VulkanObjectType type, long handle)` | – | `type`<br>`handle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VulkanObjectType type()` | – | – | – | – |
| `long handle()` | – | – | – | – |

## `VkDebugMessenger.ProblemEntry`

```text
static final record VkDebugMessenger.ProblemEntry
```

Eintrag im Problems-Panel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `severity` | `VkDebugMessenger.Severity` | Schweregrad |
| `messageId` | `String` | Meldungs-ID |
| `text` | `String` | Meldungstext |
| `objectNames` | `List<String>` | Namen der betroffenen Objekte (unbenannte als `TYP@0xHandle`) |
| `callstackHash` | `int` | Hash des Java-Callstacks am Auslöser |
| `occurrences` | `int` | Anzahl identischer Meldungen (mindestens 1) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProblemEntry(VkDebugMessenger.Severity severity, String messageId, String text, List<String> objectNames, int callstackHash, int occurrences)` | – | `severity`<br>`messageId`<br>`text`<br>`objectNames`<br>`callstackHash`<br>`occurrences` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VkDebugMessenger.Severity severity()` | – | – | – | – |
| `String messageId()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `List<String> objectNames()` | – | – | – | – |
| `int callstackHash()` | – | – | – | – |
| `int occurrences()` | – | – | – | – |

## `VkDebugMessenger.ProblemsSink`

```text
static interface VkDebugMessenger.ProblemsSink
```

Senke des Studio-Problems-Panels.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void report(VkDebugMessenger.ProblemEntry entry)` | Nimmt einen neuen Problems-Eintrag entgegen (einmal je eindeutiger Meldung). | `entry`: Eintrag mit `occurrences == 1` | – | – |

## `VkDebugMessenger.Severity`

```text
static final enum VkDebugMessenger.Severity
```

`VkDebugUtilsMessageSeverityFlagBitsEXT`, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERBOSE` | Ausführliche Diagnose. |
| `INFO` | Information. |
| `WARNING` | Warnung (möglicher Fehler, Performance). |
| `ERROR` | Fehler (Verstoß gegen die Spezifikation). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VkDebugMessenger.Severity[] values()` | – | – | – | – |
| `static VkDebugMessenger.Severity valueOf(String name)` | – | `name` | – | – |

## `VkMemoryAllocator`

```text
final class VkMemoryAllocator
```

GPU-Speicher-Suballokator mit TLSF-Blöcken (`#4625`). Je Memory-Type werden 256-MiB-Pages per `vkAllocateMemory` angelegt und mit je einem `TlsfAllocator` unterteilt. Große Ressourcen (ab `dedicatedThreshold`, Standard halbe Page-Größe) oder solche mit `prefersDedicatedAllocation` erhalten eine eigene Dedicated-Allocation. Vor jeder neuen Geräteallokation wird das Heap-Budget über `DeviceMemory#budget(int)` (`VK_EXT_memory_budget`) geprüft; beim Überschreiten scheitert die Anfrage mit `VK_ERROR_OUT_OF_DEVICE_MEMORY`, statt den Treiber in Paging zu treiben. Der schnelle Pfad `allocateHandle`/`free(long)` arbeitet mit gepackten `long`-Handles (`type << 48 | page << 32 | block`) und ist im eingeschwungenen Zustand allokationsfrei. Die native Anbindung erfolgt über die SPI `DeviceMemory`; mitgeliefert wird `SimulatedDeviceMemory`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PAGE_SIZE` | `long` | `268435456` | Standard-Page-Größe: 256 MiB. |
| `DEFAULT_GRANULARITY` | `long` | `256` | Standard-Granularität der Suballokationen (`bufferImageGranularity`-konservativ). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VkMemoryAllocator(VkMemoryAllocator.DeviceMemory memory)` | Erzeugt einen Allokator mit 256-MiB-Pages und Dedicated-Schwelle 128 MiB. | `memory`: Gerätespeicher-SPI | – |
| `VkMemoryAllocator(VkMemoryAllocator.DeviceMemory memory, long pageSize, long granularity, long dedicatedThreshold)` | Erzeugt einen Allokator. | `memory`: Gerätespeicher-SPI<br>`pageSize`: Page-Größe<br>`granularity`: Granularität (Zweierpotenz ≥ 16)<br>`dedicatedThreshold`: Größe, ab der eine Dedicated-Allocation gewählt wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean shouldUseDedicated(long size, boolean prefersDedicated)` | Dedicated-Allocation-Heuristik. | `size`: Ressourcengröße<br>`prefersDedicated`: `VkMemoryDedicatedRequirements::prefersDedicatedAllocation` | `true`, wenn eine eigene Geräteallokation gewählt wird | – |
| `VkMemoryAllocator.Allocation allocate(int memoryType, long size, long alignment, boolean prefersDedicated)` | Allokiert Speicher für eine Ressource (Suballokation oder Dedicated). | `memoryType`: Memory-Type<br>`size`: Bytes<br>`alignment`: Ausrichtung (Zweierpotenz)<br>`prefersDedicated`: Treiber-Hinweis auf Dedicated-Allocation | Allokation | `IllegalStateException`: bei überschrittenem Budget (`VK_ERROR_OUT_OF_DEVICE_MEMORY`) |
| `long allocateHandle(int memoryType, long size, long alignment)` | Schneller, allokationsfreier Suballokationspfad. | `memoryType`: Memory-Type<br>`size`: Bytes (≤ Page-Größe)<br>`alignment`: Ausrichtung (Zweierpotenz) | gepacktes Handle | `IllegalStateException`: bei überschrittenem Budget |
| `long offsetOf(long handle)` | Offset einer Suballokation in ihrer Page. | `handle`: Handle aus `allocateHandle` | Offset | – |
| `void free(long handle)` | Gibt eine Suballokation frei. | `handle`: Handle aus `allocateHandle` | – | – |
| `void free(VkMemoryAllocator.Allocation allocation)` | Gibt eine Allokation frei. | `allocation`: Allokation | – | – |
| `int trim()` | Gibt leere Pages an das Gerät zurück. | – | Anzahl freigegebener Pages | – |
| `VkMemoryAllocator.MemoryBudget budget(int memoryType)` | Budget des Heaps eines Memory-Types. | `memoryType`: Memory-Type | Budget | – |
| `int pageCount(int memoryType)` | Anzahl angelegter Pages eines Memory-Types. | `memoryType`: Memory-Type | Anzahl | – |
| `int dedicatedCount()` | Anzahl lebender Dedicated-Allocations. | – | Anzahl | – |
| `long usedBytes(int memoryType)` | In Pages belegte Bytes eines Memory-Types. | `memoryType`: Memory-Type | Bytes | – |
| `double fragmentation(int memoryType)` | Externe Fragmentierung eines Memory-Types: `1 − Σ größter freier Block / Σ freie Bytes` über alle Pages. | `memoryType`: Memory-Type | Anteil `0..1` | – |
| `double spanWaste(int memoryType)` | Verschnitt eines Memory-Types innerhalb der belegten Spannen: `1 − Σ belegte Bytes / Σ Spanne` über alle Pages (Fragmentierungsmaß nach Masmano et al.; siehe `TlsfAllocator#spanWaste()`). | `memoryType`: Memory-Type | Anteil `0..1` | – |
| `double totalWaste(int memoryType)` | Gesamtverschnitt eines Memory-Types inkl. internem Verschnitt: `1 − Σ angefragte Bytes / Σ Spanne`. | `memoryType`: Memory-Type | Anteil `0..1` | – |
| `long pageSize()` | Page-Größe. | – | Bytes | – |

## `VkMemoryAllocator.Allocation`

```text
static final record VkMemoryAllocator.Allocation
```

Ergebnis einer Allokation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `handle` | `long` | gepacktes Handle (für `free(Allocation)`) |
| `memoryType` | `int` | Memory-Type |
| `deviceMemory` | `long` | `VkDeviceMemory`-Handle |
| `offset` | `long` | Offset in der Geräteallokation |
| `size` | `long` | reservierte Bytes |
| `dedicated` | `boolean` | eigene Dedicated-Allocation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Allocation(long handle, int memoryType, long deviceMemory, long offset, long size, boolean dedicated)` | – | `handle`<br>`memoryType`<br>`deviceMemory`<br>`offset`<br>`size`<br>`dedicated` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long handle()` | – | – | – | – |
| `int memoryType()` | – | – | – | – |
| `long deviceMemory()` | – | – | – | – |
| `long offset()` | – | – | – | – |
| `long size()` | – | – | – | – |
| `boolean dedicated()` | – | – | – | – |

## `VkMemoryAllocator.DeviceMemory`

```text
static interface VkMemoryAllocator.DeviceMemory
```

SPI zum Gerätespeicher (`vkAllocateMemory`, `vkFreeMemory`, Budget-Abfrage).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int memoryTypeCount()` | Anzahl Memory-Types. | – | Anzahl (≤ 32) | – |
| `int heapIndex(int memoryType)` | Heap eines Memory-Types. | `memoryType`: Memory-Type | Heap-Index | – |
| `long allocate(int memoryType, long size)` | Allokiert Gerätespeicher. | `memoryType`: Memory-Type<br>`size`: Bytes | Handle oder `-1` bei `VK_ERROR_OUT_OF_DEVICE_MEMORY` | – |
| `void free(long memory)` | Gibt Gerätespeicher frei. | `memory`: Handle | – | – |
| `VkMemoryAllocator.MemoryBudget budget(int heap)` | Aktuelles Budget eines Heaps. | `heap`: Heap-Index | Budget | – |

## `VkMemoryAllocator.MemoryBudget`

```text
static final record VkMemoryAllocator.MemoryBudget
```

Budget eines Heaps laut `VkPhysicalDeviceMemoryBudgetPropertiesEXT`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `budget` | `long` | Bytes, die der Prozess nutzen sollte |
| `usage` | `long` | aktuell genutzte Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MemoryBudget(long budget, long usage)` | – | `budget`<br>`usage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long available()` | Noch verfügbare Bytes. | – | `max(0, budget − usage)` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long budget()` | – | – | – | – |
| `long usage()` | – | – | – | – |

## `VkMemoryAllocator.SimulatedDeviceMemory`

```text
static final class VkMemoryAllocator.SimulatedDeviceMemory implements VkMemoryAllocator.DeviceMemory
```

Headless Gerätespeicher mit festen Heap-Größen; Budget = Heap-Größe − Fremdnutzung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedDeviceMemory(long[] heapSizes, int[] typeToHeap)` | Erzeugt den Speicher. | `heapSizes`: Heap-Größen in Bytes<br>`typeToHeap`: Heap je Memory-Type | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int memoryTypeCount()` | – | – | – | – |
| `int heapIndex(int memoryType)` | – | `memoryType` | – | – |
| `long allocate(int memoryType, long size)` | – | `memoryType`<br>`size` | – | – |
| `void free(long memory)` | – | `memory` | – | – |
| `VkMemoryAllocator.MemoryBudget budget(int heap)` | – | `heap` | – | – |
| `void setExternalUsage(int heap, long bytes)` | Simuliert Speicherverbrauch anderer Prozesse (senkt das Budget). | `heap`: Heap<br>`bytes`: Fremdnutzung | – | – |
| `int allocateCalls()` | Anzahl erfolgreicher `vkAllocateMemory`-Aufrufe. | – | Anzahl | – |
| `int liveAllocations()` | Anzahl lebender Geräteallokationen. | – | Anzahl | – |

## `VkObjectNamer`

```text
final class VkObjectNamer
```

Ressourcen-Debugnamen und Command-Labels (`#4646`): Jedes über den Namer erzeugte Vulkan-Objekt (Images, Buffer, Pipelines, …) erhält automatisch einen `vkSetDebugUtilsObjectNameEXT`-Namen — ohne expliziten Namen einen generierten (`image_3`). Pro Render-Graph-Pass entsteht ein verschachteltes Label (`labeled(FrameGraph2D.PassExecutor)`, `scope(String)`). Nicht threadsicher: ein Namer gehört zu einem Aufzeichnungs-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VkObjectNamer(VulkanDevice device, DebugUtilsBackend backend)` | Erzeugt den Namer. | `device`: Gerät, über das Objekte erzeugt werden<br>`backend`: Debug-Utils-Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long create(VulkanObjectType type, String name)` | Erzeugt ein Objekt und benennt es. | `type`: Objekttyp<br>`name`: Anzeigename oder `null` für einen generierten Namen | Handle | – |
| `void name(VulkanObjectType type, long handle, String name)` | Benennt ein extern erzeugtes Objekt. | `type`: Objekttyp<br>`handle`: Handle<br>`name`: Anzeigename oder `null` für einen generierten Namen | – | – |
| `void destroy(long handle)` | Zerstört ein Objekt und entfernt es aus der Buchführung. | `handle`: Handle | – | – |
| `int namedCount(VulkanObjectType type)` | Liefert die Zahl benannter, lebender Objekte eines Typs. | `type`: Objekttyp | Anzahl | – |
| `double coverage(ToIntFunction<VulkanObjectType> liveCount, VulkanObjectType... types)` | Berechnet den Anteil benannter Objekte der angegebenen Typen gegenüber den insgesamt lebenden. | `liveCount`: Quelle der Gesamtzahl lebender Objekte je Typ (z. B. `driver::liveCount`)<br>`types`: betrachtete Typen | Anteil in \[0, 1\]; 1, wenn keine Objekte leben | – |
| `VkObjectNamer.Scope scope(String name)` | Öffnet ein verschachteltes Label (`vkCmdBeginDebugUtilsLabelEXT`). | `name`: Label-Name | Scope, der per `close()` das Label beendet | – |
| `int openDepth()` | Liefert die aktuelle Verschachtelungstiefe offener Labels. | – | Tiefe | – |
| `FrameGraph2D.PassExecutor labeled(FrameGraph2D.PassExecutor inner)` | Umhüllt einen Render-Graph-Pass-Executor: Pro Ausführung wird ein Label mit dem Pass-Namen geöffnet. | `inner`: eigentlicher Executor | Executor mit Label | – |

## `VkObjectNamer.Scope`

```text
final class VkObjectNamer.Scope implements AutoCloseable
```

Label-Scope; schließt das Label bei `close()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Beendet das Label. | – | – | – |

## `VkSwapchainManager`

```text
final class VkSwapchainManager implements AutoCloseable
```

Swapchain-Verwaltung mit Recreate-on-Resize (`#4632`). Behandelt `OUT_OF_DATE` (neu erzeugen und Acquire wiederholen) und `SUBOPTIMAL` (Frame noch zeigen, danach neu erzeugen), wählt Present-Modus (gewünschter Modus, sonst `FIFO`) und Surface-Format (HDR10, sonst scRGB, sonst SDR, wenn HDR gewünscht ist) und kommt mit Minimierung ohne Deadlock aus: Bei `0×0`-Surface wird kein Acquire abgesetzt (`Status#SKIPPED`), sonst nur mit endlicher Frist. Beim Neuerzeugen wird der Vorgänger übergeben, nach `vkDeviceWaitIdle` zerstört; es lebt nie mehr als eine Swapchain.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ACQUIRE_TIMEOUT_NANOS` | `long` | `50000000` | Frist eines Acquire-Aufrufs in Nanosekunden (verhindert Hängen bei plötzlicher Minimierung). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VkSwapchainManager(SwapchainDriver driver, SwapchainDriver.PresentMode preferred, boolean preferHdr)` | Erzeugt den Manager (die Swapchain entsteht beim ersten `acquire()`). | `driver`: Treiber<br>`preferred`: gewünschter Present-Modus (`FIFO` ist immer verfügbar und dient als Rückfall)<br>`preferHdr`: ob ein HDR-Format bevorzugt wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void requestResize()` | Meldet eine Größenänderung (aus dem Fenster-Callback, beliebiger Thread); die Swapchain wird beim nächsten `acquire()` neu erzeugt. | – | – | – |
| `VkSwapchainManager.Frame acquire()` | Holt den nächsten Frame; erzeugt die Swapchain bei Bedarf neu. | – | Frame; bei `Status#SKIPPED` darf nicht gerendert werden | – |
| `void present(VkSwapchainManager.Frame frame)` | Zeigt einen Frame an; `OUT_OF_DATE` und `SUBOPTIMAL` lösen das Neuerzeugen vor dem nächsten Acquire aus. | `frame`: Frame aus `acquire()` | – | `IllegalArgumentException`: wenn der Frame nicht gerendert werden sollte |
| `int width()` | Aktuelle Breite der Swapchain. | – | Breite oder `0` vor dem ersten Acquire | – |
| `int height()` | Aktuelle Höhe der Swapchain. | – | Höhe oder `0` vor dem ersten Acquire | – |
| `SwapchainDriver.SurfaceFormat format()` | Gewähltes Surface-Format. | – | Format oder `null` vor dem ersten Acquire | – |
| `SwapchainDriver.PresentMode presentMode()` | Gewählter Present-Modus. | – | Modus oder `null` vor dem ersten Acquire | – |
| `int recreateCount()` | Anzahl bisheriger Neuerzeugungen (inklusive der ersten Erzeugung). | – | Anzahl | – |
| `void close()` | Zerstört die Swapchain. | – | – | – |

## `VkSwapchainManager.Frame`

```text
static final record VkSwapchainManager.Frame
```

Ein geholter Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `status` | `VkSwapchainManager.Status` | Zustand |
| `imageIndex` | `int` | Index des Images oder `-1` |
| `width` | `int` | Breite der Swapchain |
| `height` | `int` | Höhe der Swapchain |
| `recreated` | `boolean` | ob für diesen Frame die Swapchain neu erzeugt wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(VkSwapchainManager.Status status, int imageIndex, int width, int height, boolean recreated)` | – | `status`<br>`imageIndex`<br>`width`<br>`height`<br>`recreated` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VkSwapchainManager.Status status()` | – | – | – | – |
| `int imageIndex()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `boolean recreated()` | – | – | – | – |

## `VkSwapchainManager.Status`

```text
static final enum VkSwapchainManager.Status
```

Zustand eines Frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RENDER` | Ein Image wurde geholt; es kann gerendert werden. |
| `SKIPPED` | Fenster minimiert, kein Image frei oder die Surface ändert sich noch: Frame überspringen, Events weiter pumpen, später erneut versuchen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VkSwapchainManager.Status[] values()` | – | – | – | – |
| `static VkSwapchainManager.Status valueOf(String name)` | – | `name` | – | – |

## `VolumetricCloudPass`

```text
final class VolumetricCloudPass implements AutoCloseable
```

Volumetrische Wolken per Raymarching mit Worley/Perlin-Dichte und Wetterkarte (`#1712`). Zwei Schichten, Vorwärtsstreuung (Silberrand) und Powder-Effekt. Je Frame wird nur eines der 4×4 Subpixel des Wolkenpuffers (halbe Bildauflösung) marschiert; die übrigen werden aus dem Verlauf reprojiziert. Eine Schattenkarte liefert die Transmission zur Sonne am Boden. Verlangt einen aktuellen GL-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SHADOW_SIZE` | `int` | `256` | Kantenlänge der Bodenschattenkarte in Texeln. |
| `SHADOW_EXTENT` | `float` | `8000.0` | Von der Schattenkarte abgedeckte Weltbreite. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VolumetricCloudPass(int width, int height, long seed)` | Erzeugt Rauschtexturen und Puffer. | `width`: Bildbreite<br>`height`: Bildhöhe<br>`seed`: Zufalls-Seed | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(VolumetricCloudPass.View view, Vector3f sun, float windX, float windZ, int targetFbo)` | Rechnet Wolken, Bodenschatten und das Himmelsbild eines Frames. | `view`: Kamera<br>`sun`: Richtung zur Sonne (`y > 0`)<br>`windX`: bisher zurückgelegte Windstrecke X<br>`windZ`: bisher zurückgelegte Windstrecke Z<br>`targetFbo`: Ziel in Bildauflösung | – | – |
| `int cloudTexture()` | Wolkenpuffer des letzten Frames (`rgb` Streulicht, `a` Transmission). | – | Textur-ID | – |
| `int shadowTexture()` | Wolkenschattenkarte am Boden (`r` = Sonnentransmission). | – | Textur-ID | – |
| `void close()` | – | – | – | – |

## `VolumetricCloudPass.View`

```text
static final record VolumetricCloudPass.View
```

Kamerabasis eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vector3f` | Position |
| `forward` | `Vector3f` | Blickrichtung (normiert) |
| `right` | `Vector3f` | rechts (normiert) |
| `up` | `Vector3f` | oben (normiert) |
| `tanHalfFovY` | `float` | `tan(fov/2)` vertikal |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `View(Vector3f position, Vector3f forward, Vector3f right, Vector3f up, float tanHalfFovY)` | – | `position`<br>`forward`<br>`right`<br>`up`<br>`tanHalfFovY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f position()` | – | – | – | – |
| `Vector3f forward()` | – | – | – | – |
| `Vector3f right()` | – | – | – | – |
| `Vector3f up()` | – | – | – | – |
| `float tanHalfFovY()` | – | – | – | – |

## `VoronoiShatterPass`

```text
final class VoronoiShatterPass
```

Prozeduraler Voronoi-Bruch (`#1469`): Zerlegt ein Sprite in `cells x cells` Scherben, verschiebt sie und bricht das Licht an den Kanten. Die Stützpunkte stammen aus einem Ganzzahl-Hash über Zelle und Saat (reproduzierbar auf CPU und GPU) und wiederholen sich mit der Gitterweite, die Grenzen schließen also an den Rändern nahtlos ab. Ohne Versatz und Brechung entsteht bitgenau das Originalbild.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uSprite; uniform int uCells; uniform uint uSeed; uniform float uExplode; uniform float uRefract; uniform float uEdgeWidth; uniform int uDebug; out vec4 fragColor; uint hash(ivec2 c, uint salt) { uvec2 w = uvec2((c % uCells + uCells) % uCells); uint h = (w.x * 1597334673u) ^ (w.y * 3812015801u) ^ ((uSeed + salt) * 2654435761u); h *= 1274126177u; return h ^ (h >> 16u); } vec2 site(ivec2 c, uint salt) { uint h = hash(c, salt); return vec2(float(h & 0xFFFFu), float(h >> 16u)) / 65536.0; } ivec2 nearest(vec2 p, out vec2 delta) { ivec2 base = ivec2(floor(p)); float best = 1e9; ivec2 cell = base; for (int y = -2; y <= 2; y++) { for (int x = -2; x <= 2; x++) { ivec2 c = base + ivec2(x, y); vec2 r = vec2(c) + site(c, 0u) - p; float d = dot(r, r); if (d < best) { best = d; cell = c; delta = r; } } } return cell; } vec3 edge(vec2 p, ivec2 cell, vec2 delta) { float best = 1e9; vec2 normal = vec2(0.0); for (int y = -2; y <= 2; y++) { for (int x = -2; x <= 2; x++) { ivec2 c = cell + ivec2(x, y); if (c != cell) { vec2 r = vec2(c) + site(c, 0u) - p; vec2 n = normalize(r - delta); float d = dot(0.5 * (delta + r), n); if (d < best) { best = d; normal = n; } } } } return vec3(normal, best); } void main() { vec2 p = vUv * float(uCells); vec2 delta; ivec2 base = ivec2(floor(p)); bool found = uExplode <= 0.0; vec2 q = p; ivec2 cell = nearest(p, delta); for (int y = -2; y <= 2 && !found; y++) { for (int x = -2; x <= 2 && !found; x++) { ivec2 c = base + ivec2(x, y); vec2 candidate = p - (site(c, 7u) * 2.0 - 1.0) * uExplode; vec2 d; if (nearest(candidate, d) == c && all(greaterThanEqual(candidate, vec2(0.0))) && all(lessThanEqual(candidate, vec2(float(uCells))))) { found = true; q = candidate; cell = c; delta = d; } } } if (!found) { fragColor = vec4(0.0); return; } vec3 e = edge(q, cell, delta); if (uDebug == 1) { fragColor = vec4(vec2((cell % uCells + uCells) % uCells), e.z, 1.0); return; } vec2 bend = e.z < uEdgeWidth ? e.xy * uRefract * (1.0 - e.z / uEdgeWidth) : vec2(0.0); fragColor = texture(uSprite, q / float(uCells) + bend); } "` | Fragment-Shader. `uExplode` ist der größte Scherbenversatz in Zellbreiten (höchstens 1), `uRefract` die Verschiebung der Abtastung innerhalb `uEdgeWidth` (Zelleinheiten). `uDebug = 1` schreibt Zellindex `(x, y)` und Kantenabstand statt Farbe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int cellAt(float u, float v, int cells, int seed)` | CPU-Referenz der Zellzuordnung. | `u`: U in `[0, 1]`<br>`v`: V in `[0, 1]`<br>`cells`: Zellen je Achse<br>`seed`: Zufallssaat | Index `y * cells + x` der (umgebrochenen) Zelle | – |

## `VrsFocusPass`

```text
final class VrsFocusPass
```

Variable-Rate-Shading-Maske für den Vignette-Rand (`#1614`). Die Klasse berechnet, welche 2x2-Pixelblöcke außerhalb einer elliptischen Fokuszone liegen und grob schattiert werden dürfen. Eine Hardware-VRS-Anbindung und eine Messung der Fragment-Zeit enthält sie nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COARSE_BLOCK` | `int` | `2` | Kantenlänge eines Grobblocks in Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VrsFocusPass(int width, int height, double innerRadius)` | Berechnet die Maske. Der Radius ist normiert, sodass die Bildmitte 0 und die Ecken 1 ergeben. | `width`: Bildbreite in Pixeln (&gt; 0)<br>`height`: Bildhöhe in Pixeln (&gt; 0)<br>`innerRadius`: Radius der Fokuszone in (0, 1\]; Blöcke außerhalb werden grob geschattiert | `IllegalArgumentException`: bei ungültiger Größe oder ungültigem Radius |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int blocksX()` | Anzahl Blöcke in x-Richtung. | – | Blockanzahl x | – |
| `int blocksY()` | Anzahl Blöcke in y-Richtung. | – | Blockanzahl y | – |
| `boolean isCoarse(int bx, int by)` | Ob ein Block grob schattiert wird. | `bx`: Blockspalte<br>`by`: Blockzeile | true, wenn der Block außerhalb der Fokuszone liegt | `IndexOutOfBoundsException`: bei Koordinaten außerhalb der Maske |
| `double coarseFraction()` | Anteil grob schattierter Blöcke. | – | Anteil in \[0, 1\] | – |

## `VulkanDevice`

```text
final class VulkanDevice implements AutoCloseable
```

Vulkan-1.3-Backend-Kern: Instance, Wahl des physischen Geräts, Queue-Familien (Graphics/Compute/Transfer) und logisches Gerät mit Feature-Chain (`#4622`). Die Auswahl- und Aufbaulogik ist reines Java und arbeitet gegen die SPI `VulkanDriver`; der Build liefert nur die headless Referenz `HeadlessVulkanDriver` mit. Ablauf von `create`: • `vkCreateInstance` mit API 1.3 (optional mit Validation-Layern), • Gerätewahl: Vulkan ≥ 1.3, alle geforderten Merkmale, mindestens eine Grafik-Queue; Präferenz diskret → integriert → virtuell → CPU, bei Gleichstand höhere API-Version, • Queue-Familien: Grafik; Compute bevorzugt asynchron (ohne Grafik-Bit); Transfer bevorzugt dediziert (weder Grafik noch Compute) — sonst Rückfall auf eine gemeinsame Familie, • Feature-Chain nach Struktur gruppiert (`VkPhysicalDeviceVulkan12Features` → `VkPhysicalDeviceVulkan13Features`) plus Extensions wie `VK_EXT_memory_budget`. `close()` zerstört alle über `createObject` angelegten Objekte, dann Gerät und Instance.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `API_VERSION_1_3` | `int` | – | `VK_API_VERSION_1_3`. |
| `DEFAULT_FEATURES` | `Set<VulkanFeature>` | – | Standardmerkmale des KAGAYAKI-Vulkan-Pfads. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanDevice create(VulkanDriver driver, String applicationName, Set<VulkanFeature> required, boolean validation)` | Initialisiert Instance und logisches Gerät. | `driver`: Loader-SPI<br>`applicationName`: Anwendungsname<br>`required`: geforderte Merkmale<br>`validation`: Validation-Layer aktivieren | Gerät | `VulkanUnavailableException`: ohne Loader oder ohne geeignetes Gerät |
| `static VulkanPhysicalDeviceInfo selectPhysicalDevice(List<VulkanPhysicalDeviceInfo> candidates, Set<VulkanFeature> required)` | Wählt das beste geeignete physische Gerät. | `candidates`: Geräte<br>`required`: geforderte Merkmale | Gerät oder `null`, wenn keines geeignet ist | – |
| `static VulkanDevice.QueueFamilies selectQueueFamilies(VulkanPhysicalDeviceInfo device)` | Wählt Grafik-, Compute- und Transfer-Familie. | `device`: physisches Gerät | Familien | `IllegalArgumentException`: ohne Grafik-Familie |
| `static List<VulkanDriver.FeatureStruct> buildFeatureChain(Set<VulkanFeature> features)` | Baut die `pNext`-Feature-Chain, gruppiert nach Struktur in aufsteigender Kern-Version. | `features`: Merkmale | Chain (ohne reine Extensions) | – |
| `long createObject(VulkanObjectType type)` | Erzeugt ein Kind-Objekt, das beim `close()` automatisch zerstört wird. | `type`: Objekttyp | Handle | – |
| `void destroyObject(long handle)` | Zerstört ein Kind-Objekt vorzeitig. | `handle`: Handle | – | – |
| `VulkanDriver driver()` | Treiber-SPI. | – | Treiber | – |
| `VulkanPhysicalDeviceInfo physicalDevice()` | Gewähltes physisches Gerät. | – | Gerät | – |
| `VulkanDevice.QueueFamilies queueFamilies()` | Gewählte Queue-Familien. | – | Familien | – |
| `Set<VulkanFeature> enabledFeatures()` | Aktivierte Merkmale. | – | Merkmale | – |
| `boolean isEnabled(VulkanFeature feature)` | Prüft ein aktiviertes Merkmal. | `feature`: Merkmal | `true`, wenn aktiviert | – |
| `List<VulkanDriver.FeatureStruct> featureChain()` | Verwendete Feature-Chain. | – | Chain | – |
| `List<String> extensions()` | Aktivierte Geräte-Extensions. | – | Extensions | – |
| `long handle()` | Logisches Geräte-Handle. | – | Handle | – |
| `boolean isClosed()` | Gibt an, ob das Gerät bereits zerstört ist. | – | `true` nach `close()` | – |
| `void close()` | Zerstört Kind-Objekte (in umgekehrter Erzeugungsreihenfolge), Gerät und Instance. | – | – | – |

## `VulkanDevice.QueueFamilies`

```text
static final record VulkanDevice.QueueFamilies
```

Gewählte Queue-Familien.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `graphics` | `int` | Grafik-Familie |
| `compute` | `int` | Compute-Familie |
| `transfer` | `int` | Transfer-Familie |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueFamilies(int graphics, int compute, int transfer)` | – | `graphics`<br>`compute`<br>`transfer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean asyncCompute()` | Gibt an, ob Compute auf einer eigenen Familie läuft. | – | `true` bei asynchronem Compute | – |
| `boolean dedicatedTransfer()` | Gibt an, ob Transfers auf einer eigenen Familie laufen. | – | `true` bei dedizierter Transfer-Familie | – |
| `List<Integer> distinct()` | Liefert die verschiedenen Familien in der Reihenfolge Grafik, Compute, Transfer. | – | eindeutige Familienindizes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int graphics()` | – | – | – | – |
| `int compute()` | – | – | – | – |
| `int transfer()` | – | – | – | – |

## `VulkanDevice.VulkanUnavailableException`

```text
static final class VulkanDevice.VulkanUnavailableException extends RuntimeException
```

Kein passendes Gerät bzw. kein Loader vorhanden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanUnavailableException(String message, Throwable cause)` | Erzeugt die Ausnahme. | `message`: Grund<br>`cause`: Ursache oder `null` | – |

## `VulkanDriver`

```text
interface VulkanDriver
```

Service-Provider-Schnittstelle zum Vulkan-Loader (`#4622`). Ein natives Backend (LWJGL-`vulkan`-Bindings bzw. FFM gegen `libvulkan`/MoltenVK) bildet diese Aufrufe eins zu eins auf `vkCreateInstance`, `vkEnumeratePhysicalDevices`, `vkCreateDevice`, `vkCreate*`/`vkDestroy*` und den `VK_EXT_debug_utils`-Messenger ab. Der Build enthält bewusst keine `lwjgl-vulkan`-Abhängigkeit; mitgeliefert wird die headless Referenz `HeadlessVulkanDriver`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String loaderName()` | Name des Loaders bzw. der Implementierung. | – | Name | – |
| `boolean loaderAvailable()` | Gibt an, ob die Loader-Bibliothek (`libvulkan`, `vulkan-1.dll`, MoltenVK) geladen werden konnte. | – | `true`, wenn verfügbar | – |
| `long createInstance(String applicationName, int apiVersion, boolean validation)` | Erzeugt eine Instance. | `applicationName`: Anwendungsname<br>`apiVersion`: angeforderte API-Version<br>`validation`: ob die Validation-Layer (inkl. Synchronization-Validation) aktiviert werden | Instance-Handle | `VulkanException`: wenn kein Loader vorhanden ist (`VK_ERROR_INCOMPATIBLE_DRIVER`) |
| `List<VulkanPhysicalDeviceInfo> enumeratePhysicalDevices(long instance)` | Zählt die physischen Geräte auf. | `instance`: Instance | Geräte | – |
| `long createDevice(long instance, VulkanPhysicalDeviceInfo physical, List<VulkanDriver.QueueRequest> queues, List<VulkanDriver.FeatureStruct> featureChain, List<String> extensions)` | Erzeugt ein logisches Gerät. | `instance`: Instance<br>`physical`: physisches Gerät<br>`queues`: Queue-Anforderungen<br>`featureChain`: Feature-Chain<br>`extensions`: Geräte-Extensions | Device-Handle | `VulkanException`: bei `VK_ERROR_FEATURE_NOT_PRESENT` u. ä. |
| `long createObject(long device, VulkanObjectType type)` | Erzeugt ein Kind-Objekt eines Geräts. | `device`: Gerät<br>`type`: Objekttyp | Handle | – |
| `void destroyObject(long device, long handle)` | Zerstört ein Kind-Objekt. | `device`: Gerät<br>`handle`: Objekt-Handle | – | – |
| `void destroyDevice(long device)` | Zerstört ein logisches Gerät (`vkDestroyDevice`). | `device`: Gerät | – | – |
| `void destroyInstance(long instance)` | Zerstört eine Instance. | `instance`: Instance | – | – |
| `List<String> validationMessages()` | Bisher gemeldete Validation-Meldungen (Fehler und Warnungen der Validation-Layer). | – | Meldungen in Meldungsreihenfolge | – |

## `VulkanDriver.FeatureStruct`

```text
static final record VulkanDriver.FeatureStruct
```

Ein Glied der `pNext`-Feature-Chain von `VkDeviceCreateInfo`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `structure` | `String` | Strukturname (z. B. `VkPhysicalDeviceVulkan13Features`) |
| `enabled` | `Set<VulkanFeature>` | in dieser Struktur eingeschaltete Merkmale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FeatureStruct(String structure, Set<VulkanFeature> enabled)` | Validiert und kopiert die Werte. | `structure`: Strukturname<br>`enabled`: Merkmale | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String structure()` | – | – | – | – |
| `Set<VulkanFeature> enabled()` | – | – | – | – |

## `VulkanDriver.QueueRequest`

```text
static final record VulkanDriver.QueueRequest
```

Anforderung von Queues einer Familie (`VkDeviceQueueCreateInfo`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `familyIndex` | `int` | Familienindex |
| `queueCount` | `int` | Anzahl Queues |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueRequest(int familyIndex, int queueCount)` | – | `familyIndex`<br>`queueCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int familyIndex()` | – | – | – | – |
| `int queueCount()` | – | – | – | – |

## `VulkanDriver.VulkanException`

```text
static final class VulkanDriver.VulkanException extends RuntimeException
```

Fehler eines Vulkan-Aufrufs (`VkResult` ungleich `VK_SUCCESS`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung inkl. `VkResult` | – |

## `VulkanFeature`

```text
final enum VulkanFeature
```

Für KAGAYAKI relevante Vulkan-Gerätemerkmale samt Feature-Struktur bzw. Extension, über die sie aktiviert werden (`#4622`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DYNAMIC_RENDERING` | `dynamicRendering` (Vulkan 1.3) — Rendering ohne `VkRenderPass`/`VkFramebuffer`. |
| `SYNCHRONIZATION_2` | `synchronization2` (Vulkan 1.3) — `vkQueueSubmit2` und 64-Bit-Stage-Masks. |
| `TIMELINE_SEMAPHORE` | `timelineSemaphore` (Vulkan 1.2). |
| `DESCRIPTOR_INDEXING` | `descriptorIndexing` inkl. `UPDATE_AFTER_BIND` und `PARTIALLY_BOUND` (Vulkan 1.2). |
| `BUFFER_DEVICE_ADDRESS` | `bufferDeviceAddress` (Vulkan 1.2). |
| `MEMORY_BUDGET` | Speicherbudget-Abfrage über die Geräte-Extension `VK_EXT_memory_budget`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanFeature[] values()` | – | – | – | – |
| `static VulkanFeature valueOf(String name)` | – | `name` | – | – |
| `String featureStructure()` | Name der `pNext`-Feature-Struktur, in der das Merkmal eingeschaltet wird. | – | Strukturname oder `null` bei reinen Extensions | – |
| `String extension()` | Name der zu aktivierenden Geräte-Extension. | – | Extension-Name oder `null` bei Kern-Merkmalen | – |
| `int minMinorVersion()` | Kleinste Vulkan-1.x-Minor-Version, ab der das Merkmal zum Kern gehört. | – | Minor-Version (`0` für Extensions) | – |

## `VulkanObjectType`

```text
final enum VulkanObjectType
```

Vulkan-Objekttypen, die ein `VulkanDriver` je Gerät buchführt (`#4622`, `#4627`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMAGE` | `VkImage`. |
| `IMAGE_VIEW` | `VkImageView`. |
| `BUFFER` | `VkBuffer`. |
| `DEVICE_MEMORY` | `VkDeviceMemory`. |
| `SAMPLER` | `VkSampler`. |
| `PIPELINE` | `VkPipeline`. |
| `PIPELINE_LAYOUT` | `VkPipelineLayout`. |
| `DESCRIPTOR_SET_LAYOUT` | `VkDescriptorSetLayout`. |
| `DESCRIPTOR_POOL` | `VkDescriptorPool`. |
| `SEMAPHORE` | `VkSemaphore` (binär oder Timeline). |
| `COMMAND_POOL` | `VkCommandPool`. |
| `RENDER_PASS` | `VkRenderPass` — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. |
| `FRAMEBUFFER` | `VkFramebuffer` — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanObjectType[] values()` | – | – | – | – |
| `static VulkanObjectType valueOf(String name)` | – | `name` | – | – |

## `VulkanPhysicalDeviceInfo`

```text
final record VulkanPhysicalDeviceInfo
```

Beschreibung eines physischen Vulkan-Geräts, wie sie `vkGetPhysicalDeviceProperties2`, `vkGetPhysicalDeviceQueueFamilyProperties` und `vkGetPhysicalDeviceFeatures2` liefern (`#4622`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Gerätename |
| `type` | `VulkanPhysicalDeviceInfo.DeviceType` | Gerätetyp |
| `apiVersion` | `int` | unterstützte API-Version (gepackt, siehe `apiVersion(int, int, int)`) |
| `queueFamilies` | `List<VulkanPhysicalDeviceInfo.QueueFamily>` | Queue-Familien in Indexreihenfolge |
| `features` | `Set<VulkanFeature>` | unterstützte Merkmale |
| `maxImageDimension2D` | `int` | maximale 2D-Bildkantenlänge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanPhysicalDeviceInfo(String name, VulkanPhysicalDeviceInfo.DeviceType type, int apiVersion, List<VulkanPhysicalDeviceInfo.QueueFamily> queueFamilies, Set<VulkanFeature> features, int maxImageDimension2D)` | Validiert und kopiert die Werte. | `name`: Gerätename<br>`type`: Gerätetyp<br>`apiVersion`: API-Version<br>`queueFamilies`: Queue-Familien<br>`features`: Merkmale<br>`maxImageDimension2D`: maximale Bildkantenlänge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int apiVersion(int major, int minor, int patch)` | Packt eine Version wie `VK_MAKE_API_VERSION(0, major, minor, patch)`. | `major`: Major-Version<br>`minor`: Minor-Version<br>`patch`: Patch-Version | gepackte Version | – |
| `static int major(int version)` | Major-Version einer gepackten Version. | `version`: gepackte Version | Major | – |
| `static int minor(int version)` | Minor-Version einer gepackten Version. | `version`: gepackte Version | Minor | – |
| `boolean supportsVulkan13()` | Prüft, ob das Gerät mindestens Vulkan 1.3 unterstützt. | – | `true` ab 1.3 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VulkanPhysicalDeviceInfo.DeviceType type()` | – | – | – | – |
| `int apiVersion()` | – | – | – | – |
| `List<VulkanPhysicalDeviceInfo.QueueFamily> queueFamilies()` | – | – | – | – |
| `Set<VulkanFeature> features()` | – | – | – | – |
| `int maxImageDimension2D()` | – | – | – | – |

## `VulkanPhysicalDeviceInfo.DeviceType`

```text
static final enum VulkanPhysicalDeviceInfo.DeviceType
```

Gerätetyp (`VkPhysicalDeviceType`); die Reihenfolge entspricht absteigender Präferenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DISCRETE_GPU` | Diskrete GPU. |
| `INTEGRATED_GPU` | Integrierte GPU. |
| `VIRTUAL_GPU` | Virtuelle GPU. |
| `CPU` | Software-Implementierung auf der CPU (z. B. Lavapipe). |
| `OTHER` | Sonstiges Gerät. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanPhysicalDeviceInfo.DeviceType[] values()` | – | – | – | – |
| `static VulkanPhysicalDeviceInfo.DeviceType valueOf(String name)` | – | `name` | – | – |

## `VulkanPhysicalDeviceInfo.QueueFamily`

```text
static final record VulkanPhysicalDeviceInfo.QueueFamily
```

Queue-Familie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Familienindex |
| `queueCount` | `int` | Anzahl Queues |
| `graphics` | `boolean` | `VK_QUEUE_GRAPHICS_BIT` |
| `compute` | `boolean` | `VK_QUEUE_COMPUTE_BIT` |
| `transfer` | `boolean` | `VK_QUEUE_TRANSFER_BIT` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueFamily(int index, int queueCount, boolean graphics, boolean compute, boolean transfer)` | Validiert die Werte. | `index`: Familienindex (≥ 0)<br>`queueCount`: Anzahl Queues (≥ 1)<br>`graphics`: Grafikfähigkeit<br>`compute`: Compute-Fähigkeit<br>`transfer`: Transferfähigkeit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `int queueCount()` | – | – | – | – |
| `boolean graphics()` | – | – | – | – |
| `boolean compute()` | – | – | – | – |
| `boolean transfer()` | – | – | – | – |

## `VulkanRenderDevice`

```text
final class VulkanRenderDevice implements RenderDevice
```

Vulkan-1.3-Implementierung von `RenderDevice` auf Basis von `VulkanDevice` und `DynamicRenderingEncoder` (`#4626`, `#4627`). Jeder `submit` baut einen `FrameGraph3D` mit dem importierten Ziel als Color-Attachment eines `FrameGraph3D.PassKind#FORWARD_PLUS`-Passes, übersetzt den backend-neutralen Befehlspuffer in Dynamic-Rendering-Befehle (führender Clear → `LOAD_OP_CLEAR`, späterer Clear → `vkCmdClearAttachments`, GL-Viewport → Vulkan-Viewport mit negativer Höhe, Blend-Modus → Pipeline) und führt sie aus. Pipelines werden je Blend-Modus einmal über das Gerät erzeugt; `VkRenderPass`- oder `VkFramebuffer`-Objekte entstehen nie. Headless läuft die Ausführung über `DynamicRenderingEncoder#replay` auf dem `SoftwareRasterizer` mit voller Float-Genauigkeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanRenderDevice(VulkanDevice device)` | Erzeugt das Render-Gerät. | `device`: Vulkan-Gerät mit `VulkanFeature#DYNAMIC_RENDERING` | `IllegalArgumentException`: ohne Dynamic Rendering |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |
| `List<DynamicRenderingEncoder.Command> lastCommands()` | Befehle des letzten `submit`. | – | Befehle | – |
| `int pipelineCount()` | Anzahl erzeugter Pipelines. | – | Anzahl | – |
| `VulkanDevice device()` | Zugrunde liegendes Vulkan-Gerät. | – | Gerät | – |

## `WatercolorPostPass`

```text
final class WatercolorPostPass
```

Aquarell- und Tusche-Stilisierung (`#1539`): Kuwahara-Filter, Pigment-Randsaum und Papierfaser. Der Saum entsteht innen an der Kante dunkler Striche: Ein Pixel wird um den Betrag abgedunkelt, um den seine Umgebung heller ist; das Innere eines Strichs bleibt unberührt. Pixel unter der UI-Maske (Wert ab `0,5`) werden bitgleich durchgereicht, damit Text lesbar bleibt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KUWAHARA_RADIUS` | `int` | `3` | Radius der Kuwahara-Quadranten. |
| `RIM_RADIUS` | `int` | `3` | Reichweite des Randsaums in Pixeln. |
| `KUWAHARA_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; out vec4 fragColor; void main() { ivec2 size = textureSize(uSource, 0); ivec2 p = ivec2(gl_FragCoord.xy); float best = 1.0e20; vec3 result = vec3(0.0); for (int q = 0; q < 4; ++q) { ivec2 origin = ivec2(q % 2 == 0 ? -3 : 0, q < 2 ? -3 : 0); vec3 sum = vec3(0.0); float sl = 0.0; float sl2 = 0.0; for (int j = 0; j <= 3; ++j) { for (int i = 0; i <= 3; ++i) { vec3 c = texelFetch(uSource, clamp(p + origin + ivec2(i, j), ivec2(0), size - 1), 0).rgb; float l = dot(c, vec3(0.2126, 0.7152, 0.0722)); sum += c; sl += l; sl2 += l * l; } } float variance = sl2 / 16.0 - (sl / 16.0) * (sl / 16.0); if (variance < best - 1.0e-6) { best = variance; result = sum / 16.0; } } fragColor = vec4(result, 1.0); } "` | Erster Pass: Kuwahara-Filter. |
| `COMPOSE_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform sampler2D uPainted; uniform sampler2D uUiMask; uniform float uRim; uniform float uPaper; out vec4 fragColor; float rnd(int a, int b) { uint h = uint(a) * 374761393u + uint(b) * 668265263u; h = (h ^ (h >> 13u)) * 1274126177u; h ^= h >> 16u; return float(h >> 8u) / 16777216.0; } void main() { ivec2 size = textureSize(uSource, 0); ivec2 p = ivec2(gl_FragCoord.xy); if (texelFetch(uUiMask, p, 0).r >= 0.5) { fragColor = texelFetch(uSource, p, 0); return; } vec3 c = texelFetch(uPainted, p, 0).rgb; vec3 w = vec3(0.2126, 0.7152, 0.0722); float own = dot(c, w); float brightest = own; for (int d = 1; d <= 3; ++d) { brightest = max(brightest, dot(texelFetch(uPainted, clamp(p + ivec2(d, 0), ivec2(0), size - 1), 0).rgb, w)); brightest = max(brightest, dot(texelFetch(uPainted, clamp(p - ivec2(d, 0), ivec2(0), size - 1), 0).rgb, w)); brightest = max(brightest, dot(texelFetch(uPainted, clamp(p + ivec2(0, d), ivec2(0), size - 1), 0).rgb, w)); brightest = max(brightest, dot(texelFetch(uPainted, clamp(p - ivec2(0, d), ivec2(0), size - 1), 0).rgb, w)); } float fibre = 0.6 * rnd(p.x / 7, p.y) + 0.4 * rnd(p.x, p.y / 5); fragColor = vec4(c * (1.0 - uRim * clamp(brightest - own, 0.0, 1.0)) * (1.0 - uPaper * fibre), 1.0); } "` | Zweiter Pass: Randsaum, Papierfaser und UI-Maske. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] apply(float[] rgb, float[] uiMask, int width, int height, float rim, float paper)` | CPU-Referenz beider Pässe. | `rgb`: Quelle, `3·w·h`<br>`uiMask`: UI-Maske, `w·h` (ab `0,5` geschützt)<br>`width`: Breite<br>`height`: Höhe<br>`rim`: Stärke des Randsaums<br>`paper`: Stärke der Papierfaser | Ausgabe | – |

## `WatercolorPostPass.GlPass`

```text
static final class WatercolorPostPass.GlPass implements AutoCloseable
```

GPU-Ausführung mit internem Zwischenziel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt die Programme an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int uiMaskTexture, float rim, float paper, int targetFbo, int w, int h)` | Rendert beide Pässe. | `sourceTexture`: Quelle<br>`uiMaskTexture`: UI-Maske (Rotkanal)<br>`rim`: Randsaum<br>`paper`: Papierfaser<br>`targetFbo`: Ziel<br>`w`: Breite<br>`h`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `WaypointEdgeClamp`

```text
final class WaypointEdgeClamp
```

Projektion von Quest-Zielen in das 2D-HUD (`#1777`, CPU): Ziele vor der Kamera werden an den Bildrand elliptisch geklemmt. Ziele hinter der Kamera (`w < 0`) werden nicht gespiegelt in die Mitte projiziert, sondern kleben am unteren Rand. Ein Höhen-Indikator zeigt `↑` oder `↓`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ARROW_UP` | `String` | `"↑"` | Pfeil für ein Ziel oberhalb des Beobachters. |
| `ARROW_DOWN` | `String` | `"↓"` | Pfeil für ein Ziel unterhalb des Beobachters. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WaypointEdgeClamp.Placement place(double clipX, double clipY, double clipW, double screenWidth, double screenHeight, double margin, double heightDelta)` | Platziert ein Ziel anhand seiner Clip-Koordinaten im HUD. | `clipX`: Clip-X des Ziels<br>`clipY`: Clip-Y des Ziels<br>`clipW`: Clip-W des Ziels (negativ oder null bedeutet hinter der Kamera)<br>`screenWidth`: Breite des HUD in Pixeln (`> 0`)<br>`screenHeight`: Höhe des HUD in Pixeln (`> 0`)<br>`margin`: Randabstand in Pixeln (`>= 0`, kleiner als die halbe Ausdehnung)<br>`heightDelta`: Höhendifferenz Ziel minus Beobachter in Welteinheiten | Platzierung im HUD | `IllegalArgumentException`: wenn Größen oder Rand ungültig sind |

## `WaypointEdgeClamp.Placement`

```text
static final record WaypointEdgeClamp.Placement
```

Ergebnis einer Platzierung im HUD.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Bildschirm-X in Pixeln (Ursprung oben links) |
| `y` | `double` | Bildschirm-Y in Pixeln |
| `onScreen` | `boolean` | `true`, wenn das Ziel direkt im sichtbaren Bereich liegt |
| `behindCamera` | `boolean` | `true`, wenn das Ziel hinter der Kamera liegt |
| `heightArrow` | `String` | `ARROW_UP`, `ARROW_DOWN` oder leer bei gleicher Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(double x, double y, boolean onScreen, boolean behindCamera, String heightArrow)` | – | `x`<br>`y`<br>`onScreen`<br>`behindCamera`<br>`heightArrow` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `boolean onScreen()` | – | – | – | – |
| `boolean behindCamera()` | – | – | – | – |
| `String heightArrow()` | – | – | – | – |

## `WboitPass`

```text
final class WboitPass
```

Weighted-Blended Order-Independent Transparency (`#1450`, McGuire/Bavoil): löst Überlappungsartefakte bei tausenden halbtransparenten Rauch- und Magiepartikeln ohne CPU-Sortierung. Jedes transparente Fragment mit Farbe `c`, Alpha `a` und Betrachtertiefe `z` schreibt in zwei Ziele: `accum += (c·a, a) · w(z, a)` (additiv) und `reveal *= (1 − a)` (multiplikativ). Beides ist kommutativ — die Zeichenreihenfolge ändert das Ergebnis nur um Gleitkomma-Rundung. Die Auflösung berechnet `Σ(c·a·w) / Σ(a·w)` als mittlere Farbe und mischt sie mit der Abdeckung `1 − reveal` über den Hintergrund. Die Klasse enthält die CPU-Referenz (`Accumulator`) und denselben Algorithmus als GLSL-Bausteine (`ACCUMULATE_GLSL`, `COMPOSITE_FRAGMENT_GLSL`); `GlPass` verwaltet Ziele, Blend-Zustand und Auflösung auf der GPU (GL 4.1, `glBlendFunci`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ACCUMULATE_GLSL` | `String` | `"layout(location = 0) out vec4 outAccum; layout(location = 1) out float outReveal; float wboitWeight(float viewDepth, float alpha) { float z = viewDepth; float s = z / 5.0; float t = z / 200.0; float w = 10.0 / (1.0e-5 + s * s + t * t * t * t * t * t); return alpha * clamp(w, 1.0e-2, 3.0e3); } void wboitWrite(vec4 color, float viewDepth) { float w = wboitWeight(viewDepth, color.a); outAccum = vec4(color.rgb * color.a, color.a) * w; outReveal = color.a; } "` | GLSL-Baustein für Fragment-Shader transparenter Objekte: deklariert `outAccum`/`outReveal` und liefert `wboitWrite(color, viewDepth)`. `viewDepth` ist die positive Betrachtertiefe. |
| `COMPOSITE_VERTEX_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader der Auflösung: Vollbilddreieck ohne Vertexdaten. |
| `COMPOSITE_FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uAccum; uniform sampler2D uReveal; uniform sampler2D uBackground; out vec4 fragColor; void main() { ivec2 p = ivec2(gl_FragCoord.xy); vec4 bg = texelFetch(uBackground, p, 0); float reveal = texelFetch(uReveal, p, 0).r; if (reveal >= 1.0) { fragColor = bg; return; } vec4 accum = texelFetch(uAccum, p, 0); vec3 average = accum.rgb / max(accum.a, 1.0e-5); fragColor = vec4(average * (1.0 - reveal) + bg.rgb * reveal, bg.a); } "` | Fragment-Shader der Auflösung: mittlere Farbe über den Hintergrund mit Abdeckung `1 − reveal`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float weight(float viewDepth, float alpha)` | Gewichtungsfunktion `w(z, a)` (McGuire/Bavoil, Gleichung 10): nahe Fragmente zählen stärker. | `viewDepth`: positive Betrachtertiefe<br>`alpha`: Alpha des Fragments | Gewicht | – |

## `WboitPass.Accumulator`

```text
static final class WboitPass.Accumulator
```

CPU-Referenz: akkumuliert Fragmente in `float`-Genauigkeit in beliebiger Reihenfolge und löst sie über einen Hintergrund auf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Accumulator(int width, int height)` | Erzeugt einen geleerten Akkumulator. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void clear()` | Leert beide Ziele (`accum = 0`, `reveal = 1`). | – | – | – |
| `void add(int x, int y, float r, float g, float b, float a, float viewDepth)` | Akkumuliert ein Fragment. | `x`: Spalte<br>`y`: Zeile<br>`r`: Rot (nicht vormultipliziert)<br>`g`: Grün<br>`b`: Blau<br>`a`: Alpha `0..1`<br>`viewDepth`: positive Betrachtertiefe | – | – |
| `float[] resolve(float[] backgroundRgba)` | Löst die Akkumulation über einen Hintergrund auf. | `backgroundRgba`: Hintergrund `RGBA` als Float (`width · height · 4`) | Ergebnis `RGBA` als Float | – |
| `int width()` | Liefert die Breite. | – | Pixel | – |
| `int height()` | Liefert die Höhe. | – | Pixel | – |

## `WboitPass.GlPass`

```text
static final class WboitPass.GlPass implements AutoCloseable
```

GPU-Ausführung (aktueller GL-Kontext, GL 4.1): zwei Ziele (`accum`, `reveal`), Blend-Zustand für die Akkumulation und Auflösung in ein Ziel-FBO.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height, WboitPass.Precision precision)` | Legt die Akkumulationsziele an. | `width`: Breite<br>`height`: Höhe<br>`precision`: Genauigkeit der Ziele | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin(int opaqueDepthTexture)` | Beginnt die Akkumulation: bindet die Ziele (und die Opak-Tiefe zum Testen), leert sie und setzt den Blend-Zustand (`accum`: `ONE, ONE`; `reveal`: `ZERO, ONE_MINUS_SRC_COLOR`). Tiefenschreiben ist aus. | `opaqueDepthTexture`: Tiefentextur der opaken Geometrie (`DEPTH_COMPONENT`) oder `0` für keinen Tiefentest | – | – |
| `void end()` | Beendet die Akkumulation und stellt Blend-/Tiefenzustand zurück. | – | – | – |
| `void composite(int backgroundTexture, int targetFbo)` | Löst die Akkumulation über den Hintergrund auf. | `backgroundTexture`: Hintergrund (opak gerendert, `NEAREST`)<br>`targetFbo`: Ziel-Framebuffer | – | – |
| `void close()` | – | – | – | – |

## `WboitPass.Precision`

```text
static final enum WboitPass.Precision
```

Genauigkeit der Akkumulationsziele.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT32` | `RGBA32F`/`R32F`: Reihenfolgeabweichung weit unter 1 LSB, auch bei tausenden Schichten. |
| `FLOAT16` | `RGBA16F`/`R16F`: halber Speicher; wegen der 11-Bit-Mantisse streut das Endbild bei umgekehrter Reihenfolge um bis zu 2 LSB (gemessen, Apple M3), Überlauf bei sehr vielen hellen Schichten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WboitPass.Precision[] values()` | – | – | – | – |
| `static WboitPass.Precision valueOf(String name)` | – | `name` | – | – |

## `WeatherOverlayController`

```text
final class WeatherOverlayController
```

Controller for atmospheric weather overlays, wind velocities, color-grading tint matrices, and optional headless-safe synchronization with a `ParticleSystem`. Supports smooth frame-rate-independent transitions between `WeatherPreset` states and intensity levels in `[0.0f, 1.0f]`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WeatherOverlayController()` | Creates a `WeatherOverlayController` initialized to `WeatherPreset#CLEAR` with `0.0f` intensity and zero wind. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWeather(WeatherOverlayController.WeatherPreset preset, float targetIntensity, double transitionSeconds)` | Transitions the weather state to `preset` and `targetIntensity` over `transitionSeconds`. When `transitionSeconds == 0.0`, the target state and tint matrix are applied immediately. If a `ParticleSystem` is attached, its emitters are synchronized without requiring an OpenGL context. | `preset`: target weather preset (must not be `null`)<br>`targetIntensity`: target effect intensity in `[0.0f, 1.0f]`<br>`transitionSeconds`: transition duration in seconds (`>= 0.0`) | – | `NullPointerException`: if `preset` is `null`<br>`IllegalArgumentException`: if `targetIntensity` is outside `[0.0f, 1.0f]` or non-finite, or if `transitionSeconds < 0.0` or non-finite |
| `void setWind(float windX, float windY)` | Sets the global atmospheric wind velocity in logical pixels per second. If a `ParticleSystem` is attached, all emitters are updated with `windX`. | `windX`: horizontal wind velocity in px/s (must be finite)<br>`windY`: vertical wind velocity in px/s (must be finite) | – | `IllegalArgumentException`: if `windX` or `windY` is non-finite |
| `void attachParticleSystem(ParticleSystem particles)` | Attaches a `ParticleSystem` to keep its emitters synchronized with the active weather preset and wind velocity. | `particles`: particle system to attach (must not be `null`) | – | `NullPointerException`: if `particles` is `null` |
| `void detachParticleSystem()` | Detaches any currently attached `ParticleSystem`. | – | – | – |
| `void update(double deltaSeconds)` | Advances active weather transitions and updates any attached `ParticleSystem`. | `deltaSeconds`: elapsed frame time in seconds (`>= 0.0`) | – | `IllegalArgumentException`: if `deltaSeconds < 0.0` or non-finite |
| `WeatherOverlayController.WeatherPreset getCurrentPreset()` | Returns the currently active `WeatherPreset`. | – | current weather preset | – |
| `float getCurrentIntensity()` | Returns the current interpolated weather intensity in `[0.0f, 1.0f]`. | – | current intensity | – |
| `float getTargetIntensity()` | Returns the target weather intensity in `[0.0f, 1.0f]`. | – | target intensity | – |
| `float getWindX()` | Returns the configured horizontal wind velocity in logical pixels per second. | – | horizontal wind velocity | – |
| `float getWindY()` | Returns the configured vertical wind velocity in logical pixels per second. | – | vertical wind velocity | – |
| `boolean isTransitioning()` | Returns whether a weather transition is currently in progress. | – | `true` if transitioning toward a target intensity/tint | – |
| `ColorMatrix4f computeTintMatrix()` | Computes the current 4x4 premultiplied-alpha color grading and fog tint matrix. | – | current `ColorMatrix4f` tint matrix | – |
| `Optional<ParticleSystem> getAttachedParticleSystem()` | Returns the attached `ParticleSystem`, if present. | – | `Optional` containing the attached particle system, or empty if none is attached | – |

## `WeatherOverlayController.WeatherPreset`

```text
static final enum WeatherOverlayController.WeatherPreset
```

Built-in atmospheric weather presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLEAR` | Clear atmosphere with neutral tint and no active weather particles. |
| `RAIN` | Cool overcast rain streaks with desaturated slate tint. |
| `SNOW` | Gentle drifting snow with crisp cool-white tint. |
| `SAKURA` | Falling cherry blossoms with soft spring-pink ambient tint. |
| `FOG` | Dense hazy mist with lifted brightness, reduced contrast, and floating motes. |
| `EMBERS` | Warm glowing rising embers with amber-orange color grading. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WeatherOverlayController.WeatherPreset[] values()` | – | – | – | – |
| `static WeatherOverlayController.WeatherPreset valueOf(String name)` | – | `name` | – | – |

## `WeatherSurfaceOverlay`

```text
final class WeatherSurfaceOverlay
```

Nässe- und Schnee-Overlay für PBR-Materialien, gesteuert über globale Wetterwerte (`#1684`). Überdachte Stellen erkennt eine Vertikal-Occlusion-Karte: je Zelle die Höhe des höchsten Hindernisses. Liegt ein Punkt darunter, sind Schnee- und Nässemaske exakt `0`. Dieselbe Karte liegt im Shader als `R32F`-Textur vor.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FUNCTION_GLSL` | `String` | `"uniform sampler2D uOcclusion; uniform vec2 uOrigin; uniform vec2 uSize; uniform float uWetness; uniform float uSnow; uniform float uTime; vec2 rainRipple(vec2 xz, float time) { vec2 cell = floor(xz * 4.0); vec2 d = fract(xz * 4.0) - 0.5; float phase = fract(time + fract(sin(dot(cell, vec2(12.9898, 78.233))) * 43758.5453)); float r = length(d); float wave = sin((r - phase * 0.5) * 60.0) * (1.0 - phase) * step(abs(r - phase * 0.5), 0.05); return d / max(r, 1e-4) * wave * 0.3; } float applyWeather(vec3 world, inout vec3 albedo, inout float rough, inout vec3 n) { float roof = texture(uOcclusion, (world.xz - uOrigin) / uSize).r; float exposed = world.y >= roof - 0.01 ? 1.0 : 0.0; float wet = uWetness * exposed; albedo *= mix(1.0, 0.6, wet); rough = mix(rough, 0.05, wet); vec2 ripple = rainRipple(world.xz, uTime) * wet * step(0.9, n.y); n = normalize(n + vec3(ripple.x, 0.0, ripple.y)); float snow = uSnow * exposed * smoothstep(0.5, 0.9, n.y); albedo = mix(albedo, vec3(0.92, 0.94, 0.98), snow); rough = mix(rough, 0.8, snow); return snow; } "` | Fragment-Funktion `applyWeather`: verändert Albedo, Roughness und Normale und liefert die Schneemaske. `uOcclusion` bildet `(world.xz - uOrigin) / uSize` ab. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WeatherSurfaceOverlay(float originX, float originZ, float cellSize, int columns, int rows)` | Erzeugt eine leere Occlusion-Karte. | `originX`: Weltkoordinate X der ersten Zelle<br>`originZ`: Weltkoordinate Z der ersten Zelle<br>`cellSize`: Kantenlänge einer Zelle<br>`columns`: Zellen in X<br>`rows`: Zellen in Z | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addOccluder(float minX, float minZ, float maxX, float maxZ, float height)` | Trägt ein Hindernis (Dach) als Rechteck mit Oberkante ein. | `minX`: linke Kante<br>`minZ`: vordere Kante<br>`maxX`: rechte Kante<br>`maxZ`: hintere Kante<br>`height`: Höhe des Hindernisses | – | – |
| `float snowMask(float x, float y, float z, float normalY, float amount)` | Schneemaske eines Punkts (CPU-Referenz). | `x`: Welt X<br>`y`: Welt Y<br>`z`: Welt Z<br>`normalY`: Y-Anteil der normierten Flächennormale<br>`amount`: globale Schneemenge in `[0, 1]` | Maske; `0` unter einem Dach | – |
| `boolean isExposed(float x, float y, float z)` | Prüft, ob von oben nichts über dem Punkt liegt. | `x`: Welt X<br>`y`: Welt Y<br>`z`: Welt Z | `true`, wenn der Punkt dem Wetter ausgesetzt ist | – |
| `float[] occlusionHeights()` | Karte für die `R32F`-Textur (Zeile = Z). | – | Kopie der Hindernishöhen | – |

## `WebpVp8lDecoder`

```text
final class WebpVp8lDecoder
```

Pure-Java decoder for lossless `RIFF/WEBP/VP8L` WebP images producing straight RGBA8 pixels. Validates container framing, `VP8L` bitstream headers, prefix trees (both 1/2-symbol simple codes and canonical Huffman tables), LZ77 back-references, and optional color caches without any dependency on `java.awt` or `javax.imageio`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isWebp(byte[] data)` | Returns `true` if `data` begins with a `RIFF....WEBP` signature. | `data`: raw encoded image bytes | `true` when `data` has a RIFF/WEBP header | – |
| `static WebpVp8lDecoder.DecodedRgba decode(byte[] data)` | Decodes a lossless `RIFF/WEBP/VP8L` byte stream into straight RGBA8 pixels. | `data`: encoded WebP container bytes | decoded width, height, and straight RGBA8 pixels | `IllegalStateException`: if the RIFF/WEBP container or VP8L bitstream is malformed or unsupported |

## `WebpVp8lDecoder.DecodedRgba`

```text
static final record WebpVp8lDecoder.DecodedRgba
```

Decoded WebP image result containing pixel dimensions and tightly packed straight RGBA8 bytes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | image width in pixels (`> 0`) |
| `height` | `int` | image height in pixels (`> 0`) |
| `straightRgba` | `byte[]` | tightly packed top-to-bottom straight RGBA8 byte array |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DecodedRgba(int width, int height, byte[] straightRgba)` | Validates dimensions and copies the RGBA byte buffer defensively. | `width`<br>`height`<br>`straightRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] straightRgba()` | Returns a defensive copy of the straight RGBA8 byte array. | – | cloned RGBA8 byte array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `WindowManager`

```text
final class WindowManager
```

Manages the GLFW subsystem lifecycle and creates either dual Studio/Game windows (Window A + Window B sharing texture/buffer namespaces) or a single standalone game window.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowManager()` | Creates a `WindowManager` backed by an internal default `EngineLogger`. | – | – |
| `WindowManager(EngineLogger logger)` | Creates a `WindowManager` that forwards GLFW error callbacks to `logger`. | `logger`: structured logger (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void initDualWindows(String studioTitle, String gameTitle, int gameWidth, int gameHeight, boolean vsync)` | Initializes GLFW (if not yet initialized) and creates both Window B (Live Game) and Window A (Studio) using default Studio dimensions (`1280x800`). Window A shares OpenGL object namespaces (textures, buffers, programs) with Window B while retaining its own OpenGL 3.3 Core context, capabilities, VAOs, and FBOs. | `studioTitle`: title for Window A (Studio)<br>`gameTitle`: title for Window B (Live Game)<br>`gameWidth`: initial Window B width in screen coordinates (`> 0`)<br>`gameHeight`: initial Window B height in screen coordinates (`> 0`)<br>`vsync`: whether VSync should be enabled on both windows | – | – |
| `void initDualWindows(String studioTitle, int studioWidth, int studioHeight, String gameTitle, int gameWidth, int gameHeight, boolean vsync)` | Initializes GLFW and creates both Window B (Live Game) and Window A (Studio) with explicit sizes. | `studioTitle`: title for Window A (Studio)<br>`studioWidth`: initial Window A width (`> 0`)<br>`studioHeight`: initial Window A height (`> 0`)<br>`gameTitle`: title for Window B (Live Game)<br>`gameWidth`: initial Window B width (`> 0`)<br>`gameHeight`: initial Window B height (`> 0`)<br>`vsync`: whether VSync should be enabled on both windows | – | – |
| `void initStandaloneWindow(String gameTitle, int width, int height, boolean vsync)` | Initializes GLFW and creates only Window B (Live Game) for standalone runtime execution. | `gameTitle`: title for Window B<br>`width`: initial window width (`> 0`)<br>`height`: initial window height (`> 0`)<br>`vsync`: whether VSync should be enabled | – | – |
| `GlfwWindow getGameWindow()` | Returns the live game window (Window B). | – | live game window (Window B), or `null` if not initialized | – |
| `GlfwWindow getStudioWindow()` | Returns the studio authoring window (Window A). | – | studio authoring window (Window A), or `null` in standalone mode | – |
| `boolean hasStudioWindow()` | Returns whether a Studio window (Window A) is currently open. | – | `true` if a Studio window (Window A) is currently open | – |
| `void pollEvents()` | Polls pending OS/GLFW window and input events. | – | – | – |
| `boolean anyWindowShouldClose()` | Returns whether any managed window has its close flag set. | – | `true` if the game window or (when present) studio window should close | – |
| `void cancelCloseRequests()` | Verwirft Schließanfragen aller Fenster, z. B. wenn ein Speichern-Dialog das Beenden aufhält (`#5455`). | – | – | – |
| `boolean isGlfwInitialized()` | Returns whether GLFW has been initialized by this manager. | – | `true` if GLFW has been initialized by this manager | – |
| `List<WindowManager.MonitorInfo> enumerateMonitors()` | Enumerates available monitors when GLFW is initialized (returning empty list in headless environments without GLFW active). | – | immutable list of `MonitorInfo` entries | – |
| `static long resolveMonitorHandle(int monitorIndex)` | Resolves a GLFW monitor handle by clamped zero-based index, falling back to the primary monitor. | `monitorIndex`: zero-based monitor index | native monitor handle or `MemoryUtil#NULL` if unavailable | – |
| `void dispose()` | Destroys all managed windows, frees the GLFW error callback, and terminates GLFW. Safe to invoke multiple times. | – | – | – |

## `WindowManager.MonitorInfo`

```text
static final record WindowManager.MonitorInfo
```

Descriptor for an available OS display monitor connected to GLFW.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | zero-based monitor index |
| `name` | `String` | human-readable monitor name |
| `width` | `int` | native mode width in pixels |
| `height` | `int` | native mode height in pixels |
| `refreshRate` | `int` | native vertical refresh rate in Hz |
| `primary` | `boolean` | whether this monitor is the primary desktop display |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MonitorInfo(int index, String name, int width, int height, int refreshRate, boolean primary)` | – | `index`<br>`name`<br>`width`<br>`height`<br>`refreshRate`<br>`primary` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int refreshRate()` | – | – | – | – |
| `boolean primary()` | – | – | – | – |

## `WrapLight2D`

```text
final class WrapLight2D
```

Subsurface-Scattering-Näherung für 2D-Haut und Laub (`#1458`): Wrapped-Diffuse plus Durchlicht über eine Dickenmaske (`0` = dünn, `1` = massiv). Der Lichtvektor zeigt zum Licht; `z < 0` heißt Licht hinter dem Sprite. Vorder- und Streulicht werden per Screen-Blend (`1 − (1 − a)(1 − b)`) gemischt, das Ergebnis bleibt damit in `[0, 1]`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform vec3 uAlbedo; uniform vec3 uNormal; uniform vec3 uLightDir; uniform vec3 uLightColor; uniform float uWrap; uniform sampler2D uThickness; out vec4 fragColor; void main() { float thickness = clamp(texelFetch(uThickness, ivec2(gl_FragCoord.xy), 0).r, 0.0, 1.0); vec3 l = normalize(uLightDir); float wrap = clamp((dot(normalize(uNormal), l) + uWrap) / (1.0 + uWrap), 0.0, 1.0); vec3 front = clamp(uAlbedo * uLightColor * wrap, 0.0, 1.0); vec3 scatter = clamp(uAlbedo * uLightColor * vec3(1.0, 0.35, 0.2) * (max(-l.z, 0.0) * (1.0 - thickness)), 0.0, 1.0); fragColor = vec4(1.0 - (1.0 - front) * (1.0 - scatter), 1.0); } "` | GLSL-Pendant zu `shade`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] shade(double[] albedo, double[] normal, double[] lightDir, double[] lightColor, double wrap, double thickness)` | Schattiert einen Texel. | `albedo`: Albedo RGB<br>`normal`: Normale<br>`lightDir`: Richtung zum Licht<br>`lightColor`: Lichtfarbe RGB<br>`wrap`: Wrap-Faktor (`0` = Lambert)<br>`thickness`: Dickenmaske | RGB in `[0, 1]` | – |

## `XpbdParticleSolver2D`

```text
final class XpbdParticleSolver2D
```

Echtzeit-2D-XPBD-Solver für Partikelfluide mit Substepping (Ziel `#1213`). Jeder Partikel trägt eine unilaterale Dichte-Constraint `C = ρ/ρ₀ − 1 ≥ 0` mit dem Spiky-artigen Kern `W(r) = (1 − r²/h²)³`. Die Lösung folgt XPBD: `Δλ = (−C − α̃·λ) / (Σ|∇C|² + α̃)` mit `α̃ = α / Δt²` und sequenzieller Aktualisierung. Nachbarn kommen aus einem flachen Zellgitter ohne Allokation pro Schritt. Die Ruhedichte `ρ₀` wird aus der Startanordnung bestimmt, so dass eine ruhende Anordnung keine Dichtefehler hat. Das Feld ist ein Rechteck `[0, W] × [0, H]` mit Boden bei `y = 0`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XpbdParticleSolver2D(double[] positions, double width, double height, double h, double compliance, double gravity, int substeps, int iterations)` | Erzeugt den Solver aus Startpositionen; die Ruhedichte wird aus diesen Positionen bestimmt. | `positions`: Startpositionen als flaches Array `x0, y0, …`<br>`width`: Feldbreite, größer als 0<br>`height`: Feldhöhe, größer als 0<br>`h`: Glättungsradius des Kerns, größer als 0<br>`compliance`: XPBD-Nachgiebigkeit der Dichte-Constraint, nicht negativ<br>`gravity`: Erdbeschleunigung nach unten, positiv<br>`substeps`: Anzahl der Teilschritte je Frame, mindestens 1<br>`iterations`: Constraint-Iterationen je Teilschritt, mindestens 1 | `IllegalArgumentException`: bei ungültigen Argumenten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double dt)` | Schreitet die Simulation um `dt` Sekunden voran. | `dt`: Frame-Zeit in Sekunden, größer als 0 | – | `IllegalArgumentException`: wenn `dt` nicht positiv ist |
| `void position(int index, double[] out)` | Liefert die Position eines Partikels. | `index`: Partikelindex<br>`out`: Ziel mit mindestens zwei Elementen: x und y | – | – |
| `double meanDensityError()` | Liefert den mittleren absoluten Dichtefehler `\|ρ/ρ₀ − 1\|` über alle Partikel. | – | mittlerer Dichtefehler | – |
| `int particleCount()` | Liefert die Anzahl der Partikel. | – | Partikelanzahl | – |
