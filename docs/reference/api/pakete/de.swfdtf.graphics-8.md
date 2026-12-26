# `de.swfdtf.graphics`: MsdfTextGlRenderer bis ParticleSystem.EmitterKind

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `MsdfTextGlRenderer`

```text
final class MsdfTextGlRenderer implements AutoCloseable
```

Echter OpenGL-Pfad (GL 3.3 Core) der MSDF/MTSDF-Textdarstellung (`#2625`). Lädt `MsdfGlyphGenerator.MsdfBitmap`s als `RGBA16F`-Texturen (`GL_LINEAR`) hoch und zeichnet beliebig viele Glyphen-Quads mit einem einzigen instanzierten Draw-Call; der Fragment-Shader ist `MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL` (Median-Rekonstruktion, bildschirmabhängiger Distanzbereich, Outline und Drop-Shadow über den MTSDF-Alphakanal). Koordinaten in Pixeln, `y = 0` unten (Framebuffer- Zeile `y`). Alle Methoden verlangen einen aktuellen GL-Kontext.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INSTANCE_FLOATS` | `int` | `8` | Floats je Glyphen-Instanz: Rechteck `(x, y, w, h)` und UV-Rechteck `(u0, v0, u1, v1)`. |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec4 aRect; layout(location = 1) in vec4 aUv; uniform vec2 uViewport; out vec2 v_uv; void main() { vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1)); vec2 p = aRect.xy + corner * aRect.zw; v_uv = mix(aUv.xy, aUv.zw, corner); gl_Position = vec4(p / uViewport * 2.0 - 1.0, 0.0, 1.0); } "` | GLSL-3.30-Vertex-Shader für instanzierte Glyphen-Quads. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MsdfTextGlRenderer(int maxGlyphs)` | Erzeugt Shader, VAO und Instanzpuffer. | `maxGlyphs`: maximale Glyphen je Draw-Call | `IllegalArgumentException`: wenn `maxGlyphs < 1` |
| `MsdfTextGlRenderer(int maxGlyphs, String fragmentShader)` | Erzeugt Shader, VAO und Instanzpuffer mit eigenem Fragment-Shader (z. B. mit Leuchteffekt); der Shader muss die Uniforms von `MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL` und `v_uv` bereitstellen. | `maxGlyphs`: maximale Glyphen je Draw-Call<br>`fragmentShader`: GLSL-3.30-Fragment-Shader | `IllegalArgumentException`: wenn `maxGlyphs < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int uploadRgba16f(MsdfGlyphGenerator.MsdfBitmap bitmap)` | Lädt ein MSDF als `RGBA16F`-Textur hoch (Zeile 0 unten = GL-Zeile 0). | `bitmap`: MSDF/MTSDF | GL-Texturname | – |
| `void setStyle(float pxRange, float[] textColor, float[] outlineColor, float outlineWidth, float[] shadowColor, float shadowOffsetU, float shadowOffsetV, float shadowSoftness)` | Setzt Distanzbereich und Stil (Füllung, Outline, Drop-Shadow) für folgende Draws. | `pxRange`: Distanzbereich des MSDF in Texeln<br>`textColor`: Füllfarbe RGBA<br>`outlineColor`: Outline-Farbe RGBA<br>`outlineWidth`: Outline-Breite im normierten Distanzmaß (`0` = keine)<br>`shadowColor`: Schattenfarbe RGBA<br>`shadowOffsetU`: Schattenversatz in UV (x)<br>`shadowOffsetV`: Schattenversatz in UV (y)<br>`shadowSoftness`: Weichheit des Schattens im normierten Distanzmaß | – | – |
| `void drawGlyphs(int texture, float[] instances, int count, int viewportW, int viewportH)` | Lädt Glyphen-Instanzen hoch und zeichnet sie mit genau einem instanzierten Draw-Call. | `texture`: MSDF-(Atlas-)Textur<br>`instances`: Instanzdaten (`INSTANCE_FLOATS` je Glyphe)<br>`count`: Anzahl der Glyphen<br>`viewportW`: Zielbreite in Pixeln<br>`viewportH`: Zielhöhe in Pixeln | – | `IllegalArgumentException`: wenn `count` die Kapazität übersteigt |
| `void uploadGlyphs(float[] instances, int count)` | Lädt Glyphen-Instanzen in den Instanzpuffer (z. B. einmal je Textänderung). | `instances`: Instanzdaten (`INSTANCE_FLOATS` je Glyphe)<br>`count`: Anzahl der Glyphen | – | `IllegalArgumentException`: wenn `count` die Kapazität übersteigt |
| `void drawUploaded(int texture, int count, int viewportW, int viewportH)` | Zeichnet die zuvor hochgeladenen Glyphen mit genau einem instanzierten Draw-Call. | `texture`: MSDF-(Atlas-)Textur<br>`count`: Anzahl der Glyphen (höchstens die zuletzt hochgeladenen)<br>`viewportW`: Zielbreite in Pixeln<br>`viewportH`: Zielhöhe in Pixeln | – | – |
| `ShaderProgram shader()` | Liefert das Shader-Programm, um zusätzliche Uniforms eines eigenen Fragment-Shaders zu setzen. | – | Shader-Programm | – |
| `int lastDrawCalls()` | Liefert die Draw-Calls des letzten `drawGlyphs`-Aufrufs. | – | Anzahl | – |
| `void close()` | – | – | – | – |

## `MultiDrawIndirectBatcher`

```text
final class MultiDrawIndirectBatcher
```

AZDO-Sprite-Batcher (`#1425`): bündelt beliebig viele dynamische Sprites zu genau einem `glMultiDrawArraysIndirect`-Aufruf pro Material-Bucket. Pro Frame werden Sprites in Structure-of-Arrays-Stagingpuffer gesammelt, per Counting-Sort nach Bucket in den persistent gemappten Instanz-SSBO geschrieben (Triple-Buffer: Frame `n` schreibt Ringsegment `n % 3` erst, nachdem die Fence von Frame `n − 3` signalisiert hat) und je Bucket ein `DrawArraysIndirectCommand {count = 4, instanceCount, first = 0, baseInstance}` erzeugt. Texturen liegen in `GL_TEXTURE_2D_ARRAY`s; die `TextureArrayIndirection` vergibt je Größe ein Array und darin Ebenen, die Ebene steht in den Instanzdaten. Ein Material-Bucket ist (Pipeline, Textur-Array). Nach der Konstruktion arbeitet der Batcher allokationsfrei. Die GL-Aufrufe liegen hinter `IndirectDrawBackend`; `RecordingBackend` ist die headless Referenz mit direkt allokierten Puffern anstelle von `glBufferStorage(..., GL_MAP_PERSISTENT_BIT | GL_MAP_COHERENT_BIT)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INSTANCE_FLOATS` | `int` | `8` | Floats pro Sprite-Instanz: `rect (x, y, w, h)`, `params (rotation, layer, rgba, depth)`. |
| `INSTANCE_BYTES` | `int` | `32` | Bytes pro Sprite-Instanz (`std430`). |
| `COMMAND_INTS` | `int` | `4` | Ints pro `DrawArraysIndirectCommand`. |
| `COMMAND_BYTES` | `int` | `16` | Bytes pro `DrawArraysIndirectCommand`. |
| `FRAMES_IN_FLIGHT` | `int` | `3` | Anzahl der Ringsegmente (Triple-Buffering). |
| `VERTICES_PER_SPRITE` | `int` | `4` | Vertices pro Sprite (Triangle-Strip). |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 460 core struct SpriteInstance { vec4 rect; vec4 params; }; layout(std430, binding = 0) readonly buffer SpriteInstances { SpriteInstance instances[]; }; uniform mat4 uProjection; out vec2 vUv; flat out float vLayer; out vec4 vColor; void main() { SpriteInstance s = instances[gl_BaseInstance + gl_InstanceID]; vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1)); vec2 local = (corner - 0.5) * s.rect.zw; float c = cos(s.params.x); float sn = sin(s.params.x); vec2 rotated = vec2(c * local.x - sn * local.y, sn * local.x + c * local.y); vec2 world = s.rect.xy + s.rect.zw * 0.5 + rotated; vUv = corner; vLayer = s.params.y; vColor = unpackUnorm4x8(floatBitsToUint(s.params.z)); gl_Position = uProjection * vec4(world, s.params.w, 1.0); } "` | GLSL-4.60-Vertex-Shader: liest die Instanz per `gl_BaseInstance + gl_InstanceID` aus dem SSBO. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 460 core uniform sampler2DArray uTextures; in vec2 vUv; flat in float vLayer; in vec4 vColor; out vec4 fragColor; void main() { fragColor = texture(uTextures, vec3(vUv, vLayer)) * vColor; } "` | GLSL-4.60-Fragment-Shader mit `sampler2DArray`-Indirektion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiDrawIndirectBatcher(int maxSprites, int maxMaterials, MultiDrawIndirectBatcher.IndirectDrawBackend backend)` | Erzeugt einen Batcher und mappt die persistenten Ringpuffer. | `maxSprites`: maximale Sprites pro Frame<br>`maxMaterials`: maximale Material-Buckets<br>`backend`: GL-Backend | `IllegalArgumentException`: bei nicht positiven Kapazitäten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int registerMaterial(String pipeline, int arrayIndex)` | Registriert einen Material-Bucket (Pipeline + Textur-Array), idempotent. | `pipeline`: Pipeline-/Shader-Name inkl. Blendmodus<br>`arrayIndex`: Textur-Array | dichte Bucket-ID | `IllegalStateException`: wenn `maxMaterials` überschritten wird |
| `void beginFrame()` | Beginnt einen Frame: wählt das Ringsegment und wartet auf dessen Fence. | – | – | `IllegalStateException`: wenn bereits ein Frame läuft |
| `void submit(int material, float x, float y, float width, float height, float rotation, int layer, int rgba, float depth)` | Reiht ein Sprite ein. | `material`: Material-Bucket<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`rotation`: Rotation in Bogenmaß um die Mitte<br>`layer`: Ebene im Textur-Array des Materials<br>`rgba`: gepackte Farbe `0xAABBGGRR` (`unpackUnorm4x8`)<br>`depth`: Tiefe | – | `IllegalStateException`: außerhalb eines Frames oder bei voller Kapazität<br>`IllegalArgumentException`: bei unbekanntem Material |
| `int endFrame()` | Beendet den Frame: sortiert nach Bucket in den SSBO, schreibt die Indirect-Commands, gibt genau einen Multi-Draw pro nicht leerem Bucket aus und setzt die Fence. | – | Anzahl der Draw-Calls | `IllegalStateException`: ohne laufenden Frame |
| `int spriteCount()` | Liefert die Anzahl der im laufenden/letzten Frame eingereihten Sprites. | – | Sprites | – |
| `int lastDrawCalls()` | Liefert die Draw-Calls des letzten Frames. | – | Anzahl | – |
| `int lastBucketCount()` | Liefert die nicht leeren Buckets des letzten Frames. | – | Anzahl | – |
| `int currentSlot()` | Liefert das Ringsegment des laufenden/letzten Frames. | – | `0..2` | – |
| `long frameCount()` | Liefert die Anzahl der abgeschlossenen Frames. | – | Frames | – |
| `int maxSprites()` | Liefert die Kapazität an Sprites pro Frame (= Instanzen pro Ringsegment). | – | Kapazität | – |

## `MultiDrawIndirectBatcher.IndirectDrawBackend`

```text
static interface MultiDrawIndirectBatcher.IndirectDrawBackend
```

GL-Schnittstelle des Batchers (GL 4.6: `glBufferStorage`, `glFenceSync`, MDI).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ByteBuffer mapPersistentBuffer(int bytes, String kind)` | Legt einen persistent und kohärent gemappten Puffer an und liefert die Abbildung. | `bytes`: Größe in Bytes<br>`kind`: `"instances"` (SSBO) oder `"commands"` (`GL_DRAW_INDIRECT_BUFFER`) | gemappter Speicher (native Bytereihenfolge) | – |
| `void waitForSlot(int slot)` | Wartet auf die Fence des Frames, der zuletzt das Ringsegment beschrieben hat (`glClientWaitSync`). | `slot`: Ringsegment `0..2` | – | – |
| `void bindMaterial(int material)` | Bindet Pipeline und Textur-Array eines Material-Buckets. | `material`: Material-Bucket | – | – |
| `void multiDrawArraysIndirect(int material, long commandByteOffset, int drawCount)` | Führt `glMultiDrawArraysIndirect(GL_TRIANGLE_STRIP, offset, drawCount, 0)` aus. | `material`: Material-Bucket (nur Diagnose)<br>`commandByteOffset`: Byte-Offset im Command-Puffer<br>`drawCount`: Anzahl der Commands | – | – |
| `void fenceSlot(int slot)` | Setzt die Fence für ein Ringsegment (`glFenceSync`). | `slot`: Ringsegment `0..2` | – | – |

## `MultiDrawIndirectBatcher.RecordingBackend`

```text
static final class MultiDrawIndirectBatcher.RecordingBackend implements MultiDrawIndirectBatcher.IndirectDrawBackend
```

Headless Referenz-Backend: direkt allokierte Puffer, protokolliert Draw-Calls ohne Allokation.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RecordingBackend(int maxDrawsPerFrame)` | Erzeugt ein Backend. | `maxDrawsPerFrame`: Kapazität des Draw-Protokolls | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ByteBuffer mapPersistentBuffer(int bytes, String kind)` | – | `bytes`<br>`kind` | – | – |
| `void waitForSlot(int slot)` | – | `slot` | – | – |
| `void bindMaterial(int material)` | – | `material` | – | – |
| `void multiDrawArraysIndirect(int material, long commandByteOffset, int drawCount)` | – | `material`<br>`commandByteOffset`<br>`drawCount` | – | – |
| `void fenceSlot(int slot)` | – | `slot` | – | – |
| `int drawCalls()` | Liefert die Draw-Calls des laufenden/letzten Frames. | – | Anzahl | – |
| `int materialBinds()` | Liefert die Material-Binds des laufenden/letzten Frames. | – | Anzahl | – |
| `int drawMaterial(int i)` | Liefert das Material eines protokollierten Draw-Calls. | `i`: Draw-Index | Material-Bucket | – |
| `long drawOffset(int i)` | Liefert den Command-Byte-Offset eines protokollierten Draw-Calls. | `i`: Draw-Index | Byte-Offset | – |
| `int drawCount(int i)` | Liefert die Command-Anzahl eines protokollierten Draw-Calls. | `i`: Draw-Index | `drawCount` | – |
| `int waitsOnFencedSlots()` | Liefert, wie oft vor dem Beschreiben eines Segments auf dessen Fence gewartet wurde. | – | Anzahl | – |
| `int fences()` | Liefert die Anzahl gesetzter Fences. | – | Anzahl | – |
| `ByteBuffer commandBuffer()` | Liefert den gemappten Command-Puffer. | – | Puffer | – |
| `ByteBuffer instanceBuffer()` | Liefert den gemappten Instanz-SSBO. | – | Puffer | – |

## `MultiDrawIndirectBatcher.TextureArrayIndirection`

```text
static final class MultiDrawIndirectBatcher.TextureArrayIndirection
```

Vergibt Textur-Array-Ebenen: ein Array je Texturgröße, bei vollem Array ein weiteres gleicher Größe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureArrayIndirection(int maxLayers)` | Erzeugt eine Indirektion. | `maxLayers`: maximale Ebenen je Array (z. B. `GL_MAX_ARRAY_TEXTURE_LAYERS = 2048`) | `IllegalArgumentException`: wenn `maxLayers < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MultiDrawIndirectBatcher.TextureSlot register(String key, int width, int height)` | Registriert eine Textur (idempotent je Schlüssel). | `key`: Asset-Schlüssel<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | Array und Ebene | `IllegalArgumentException`: wenn derselbe Schlüssel mit anderer Größe registriert wird |
| `int arrayCount()` | Liefert die Anzahl der Textur-Arrays. | – | Anzahl | – |
| `int layerCount(int arrayIndex)` | Liefert die belegten Ebenen eines Arrays. | `arrayIndex`: Array | Ebenen | – |

## `MultiDrawIndirectBatcher.TextureSlot`

```text
static final record MultiDrawIndirectBatcher.TextureSlot
```

Position einer Textur in einem Textur-Array.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `arrayIndex` | `int` | Index des `GL_TEXTURE_2D_ARRAY` |
| `layer` | `int` | Ebene im Array |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureSlot(int arrayIndex, int layer)` | – | `arrayIndex`<br>`layer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int arrayIndex()` | – | – | – | – |
| `int layer()` | – | – | – | – |

## `MultiViewRenderer`

```text
final class MultiViewRenderer implements AutoCloseable
```

Bis zu vier unabhängige Kameras (Split-Screen, Überwachungskamera, Kristallkugel) in einem `FrameGraph3D`-Frame: gemeinsames Farb-/Tiefenziel mit Viewports und ein einmal gerenderter Schattenatlas, sodass der Texturspeicher nicht mit der Kamerazahl wächst (`#1736`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_VIEWS` | `int` | `4` | Höchstzahl Ansichten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiViewRenderer(int width, int height, int shadowSize)` | Legt die Ziele einmalig an. | `width`: Breite<br>`height`: Höhe<br>`shadowSize`: Kantenlänge des Schattenatlas | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<MultiViewRenderer.Viewport> layout(int views, int width, int height)` | Bildschirmaufteilung: 1 voll, 2 nebeneinander, 3 bis 4 in Quadranten. | `views`: Zahl der Ansichten<br>`width`: Zielbreite<br>`height`: Zielhöhe | Viewports | – |
| `<C> List<String> render(List<C> cameras, Runnable shadowPass, BiConsumer<C, MultiViewRenderer.Viewport> viewPass)` | Rendert einen Frame. | `cameras`: 1 bis 4 Kameras<br>`shadowPass`: zeichnet in den gebundenen Schattenatlas (genau einmal je Frame)<br>`viewPass`: zeichnet eine Kamera in ihren Viewport | Namen der ausgeführten Pässe in Reihenfolge | – |
| `int colorTexture()` | `{@return gemeinsame Farbtextur}` | – | – | – |
| `int shadowAtlas()` | `{@return gemeinsamer Schattenatlas}` | – | – | – |
| `int framebuffer()` | `{@return Framebuffer mit allen Ansichten}` | – | – | – |
| `long textureBytes()` | `{@return belegter Texturspeicher in Bytes (4 Byte je Texel)}` | – | – | – |
| `void close()` | – | – | – | – |

## `MultiViewRenderer.Viewport`

```text
static final record MultiViewRenderer.Viewport
```

Bereich im gemeinsamen Ziel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | links |
| `y` | `int` | unten |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Viewport(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `MuscleCageDeformer`

```text
final class MuscleCageDeformer
```

Prozedurale Muskel-Deformation auf einem 2D-Cage mit Volumenerhaltung (Ziel `#1215`). Ein geschlossener, gegen den Uhrzeigersinn orientierter Cage wird am Muskelpunkt nach außen gewölbt. Die Wölbung wächst glatt mit dem Beugewinkel (`k = (1 − cos θ) / 2`) und klingt per Gauß-Profil über die Nachbarpunkte ab. Danach wird der Cage um seinen Schwerpunkt so skaliert, dass die Gesamtfläche der Ausgangsfläche entspricht. Der Skalierungsfaktor wird numerisch per Bisektion bestimmt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MuscleCageDeformer(double[] ringXy, int muscleIndex, double sigma, double maxBulge)` | Erzeugt den Deformer für einen Cage. | `ringXy`: Eckpunkte als flaches Array `x0, y0, …`, mindestens drei Punkte, gegen den Uhrzeigersinn<br>`muscleIndex`: Index des Muskelmittelpunkts<br>`sigma`: Breite des Wölbungsprofils in Punkten, größer als 0<br>`maxBulge`: maximale Auswölbung in Weltkoordinaten, nicht negativ | `IllegalArgumentException`: bei ungültigen Eingaben |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void deform(double flexionDegrees, double[] out)` | Berechnet die deformierten Cage-Punkte für einen Beugewinkel. | `flexionDegrees`: Beugewinkel in Grad, auf `[0, 180]` geklemmt<br>`out`: Ziel mit mindestens `2 · Punktzahl` Elementen | – | – |
| `double baseArea()` | Liefert die Fläche des Ausgangs-Cage. | – | Fläche des unveränderten Cage | – |
| `static double areaOf(double[] ringXy)` | Berechnet die vorzeichenbehaftete Fläche eines Polygons nach der Gaußschen Flächenformel (Shoelace). | `ringXy`: Punkte als flaches Array | vorzeichenbehaftete Fläche | – |
| `static boolean hasNoFlippedFan(double[] ringXy)` | Prüft, ob alle Fächer vom Schwerpunkt aus positiv orientiert sind (keine umgeklappten Dreiecke). | `ringXy`: Punkte als flaches Array | `true`, wenn kein Dreieck umgeklappt ist | – |

## `NavDebugOverlay`

```text
final class NavDebugOverlay
```

Debug-Overlay für NavMesh-Traversierungen: Häufigkeit, Flussvektoren und Engstellen (Ziel `#1188`). Das Overlay ist ein reiner Beobachter. Es wird nur bei aktivem Schalter Daten aufzeichnen und Linien erzeugen; die Simulation liest es nie zurück. Ohne Aktivierung erzeugt `render` keine Linien.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavDebugOverlay(int width, int height)` | Erzeugt ein Overlay für ein Gitter von Navigationszellen. | `width`: Gitterbreite in Zellen, größer als 0<br>`height`: Gitterhöhe in Zellen, größer als 0 | `IllegalArgumentException`: bei nicht positiven Größen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setEnabled(boolean enabled)` | Schaltet das Overlay ein oder aus. | `enabled`: `true` zum Aufzeichnen und Zeichnen | – | – |
| `boolean isEnabled()` | Liefert den Schalterzustand. | – | `true`, wenn das Overlay aktiv ist | – |
| `void recordTraversal(int cellX, int cellY, double dirX, double dirY)` | Zeichnet eine Traversierung einer Zelle; ohne Aktivierung geschieht nichts. | `cellX`: Zellen-Index x<br>`cellY`: Zellen-Index y<br>`dirX`: Bewegungsrichtung x, wird zum Flussvektor aufsummiert<br>`dirY`: Bewegungsrichtung y | – | – |
| `int traversalCount(int cellX, int cellY)` | Liefert die Traversierungszahl einer Zelle. | `cellX`: Zellen-Index x<br>`cellY`: Zellen-Index y | Anzahl der aufgezeichneten Traversierungen | – |
| `boolean isBottleneck(int cellX, int cellY, int threshold)` | Prüft, ob eine Zelle eine Engstelle ist (Traversierungen mindestens `threshold`). | `cellX`: Zellen-Index x<br>`cellY`: Zellen-Index y<br>`threshold`: Schwellwert | `true` bei Engstelle | – |
| `int render(DebugLineBuffer buffer, double cellSize, double originX, double originY, int bottleneckThreshold)` | Zeichnet Flusspfeile für alle Zellen mit Traversierungen; Engstellen zusätzlich als Kreuz. | `buffer`: Zielpuffer für Linien<br>`cellSize`: Kantenlänge einer Zelle in Weltkoordinaten<br>`originX`: Weltposition der linken Gitterkante<br>`originY`: Weltposition der unteren Gitterkante<br>`bottleneckThreshold`: Schwellwert für Engstellen | Anzahl der erzeugten Linien, 0 wenn das Overlay inaktiv ist | – |
| `void clear()` | Setzt alle aufgezeichneten Daten zurück, der Schalterzustand bleibt erhalten. | – | – | – |

## `NavMesh2D`

```text
final class NavMesh2D
```

2D-NavMesh aus einer Constrained-Delaunay-Triangulierung mit Funnel-Pfadglättung (`#1045`). Die Suche läuft als A\* über den Dreiecksgraphen (Kosten über Kantenmittelpunkte) und zieht den Dreieckskorridor anschließend mit dem Simple-Stupid-Funnel-Algorithmus straff. Wegpunkte sind damit ausschließlich Start, Ziel und Polygonecken, an denen der Pfad abknickt; kollineare Zwischenpunkte werden entfernt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavMesh2D(double[] outer, List<double[]> holes)` | Erzeugt ein NavMesh aus begehbarem Außenpolygon und Hindernis-Löchern. | `outer`: Außenpolygon als `x0, y0, ...`<br>`holes`: Hindernispolygone im gleichen Format | – |
| `NavMesh2D(ConstrainedDelaunay2D.Triangulation mesh)` | Erzeugt ein NavMesh aus einer fertigen Triangulierung. | `mesh`: Triangulierung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ConstrainedDelaunay2D.Triangulation triangulation()` | Zugrunde liegende Triangulierung. | – | Triangulierung | – |
| `int findTriangle(double x, double y)` | Findet das Dreieck, das einen Punkt enthält. | `x`: X<br>`y`: Y | Dreiecksindex oder `-1` | – |
| `NavMesh2D.PathResult findPath(double sx, double sy, double gx, double gy)` | Sucht einen straff gezogenen Pfad. | `sx`: Start-X<br>`sy`: Start-Y<br>`gx`: Ziel-X<br>`gy`: Ziel-Y | Ergebnis | – |

## `NavMesh2D.PathResult`

```text
static final record NavMesh2D.PathResult
```

Ergebnis einer Pfadsuche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `found` | `boolean` | `true`, wenn Start und Ziel in der begehbaren Fläche liegen und verbunden sind |
| `path` | `double[]` | Pfad als `x0, y0, x1, y1, ...` inklusive Start und Ziel (leer, wenn nicht gefunden) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PathResult(boolean found, double[] path)` | – | `found`<br>`path` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean found()` | – | – | – | – |
| `double[] path()` | – | – | – | – |

## `NineSliceDrawable`

```text
final class NineSliceDrawable
```

9-slice scalable panel/dialogue frame drawable splitting a source texture into 9 non-overlapping regions (4 fixed corners, 4 single-axis stretched edges, and 1 center fill). When the target dimensions are smaller than the sum of opposing border insets (`width < left + right` or `height < top + bottom`), corner sizes are clamped proportionally so slices never overlap or invert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NineSliceDrawable(Texture texture, float inset)` | Creates a `NineSliceDrawable` with uniform border inset on all four sides. | `texture`: source texture (must not be `null`)<br>`inset`: border inset in source texels (`>= 0`) | – |
| `NineSliceDrawable(Texture texture, float left, float top, float right, float bottom)` | Creates a `NineSliceDrawable` backed by a `Texture`. | `texture`: source texture (must not be `null`)<br>`left`: left border width in source texels (`>= 0`)<br>`top`: top border height in source texels (`>= 0`)<br>`right`: right border width in source texels (`>= 0`)<br>`bottom`: bottom border height in source texels (`>= 0`) | – |
| `NineSliceDrawable(Texture texture, float left, float top, float right, float bottom, boolean halfTexelInset)` | Creates a `NineSliceDrawable` backed by a `Texture` with explicit edge-bleed clamping control. | `texture`: source texture (must not be `null`)<br>`left`: left border width in source texels (`>= 0`)<br>`top`: top border height in source texels (`>= 0`)<br>`right`: right border width in source texels (`>= 0`)<br>`bottom`: bottom border height in source texels (`>= 0`)<br>`halfTexelInset`: whether to inset tile UVs by half a texel to avoid bilinear edge bleeding | – |
| `NineSliceDrawable(int textureId, float texWidth, float texHeight, float left, float top, float right, float bottom)` | Creates a `NineSliceDrawable` from a raw OpenGL texture handle and texel dimensions. | `textureId`: OpenGL texture ID (`>= 0`)<br>`texWidth`: source texture width in texels (`> 0`)<br>`texHeight`: source texture height in texels (`> 0`)<br>`left`: left border width in source texels (`>= 0`)<br>`top`: top border height in source texels (`>= 0`)<br>`right`: right border width in source texels (`>= 0`)<br>`bottom`: bottom border height in source texels (`>= 0`) | – |
| `NineSliceDrawable(int textureId, float texWidth, float texHeight, float left, float top, float right, float bottom, boolean halfTexelInset)` | Creates a `NineSliceDrawable` from a raw OpenGL texture handle with explicit half-texel inset control. | `textureId`: OpenGL texture ID (`>= 0`)<br>`texWidth`: source texture width in texels (`> 0`)<br>`texHeight`: source texture height in texels (`> 0`)<br>`left`: left border width in source texels (`>= 0`)<br>`top`: top border height in source texels (`>= 0`)<br>`right`: right border width in source texels (`>= 0`)<br>`bottom`: bottom border height in source texels (`>= 0`)<br>`halfTexelInset`: whether to inset tile UVs by half a texel to avoid bilinear edge bleeding | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<NineSliceDrawable.SliceQuad> computeSlices(float x, float y, float width, float height)` | Computes the 9 row-major `SliceQuad`s covering `[x, x + width] x [y, y + height]`. Returns an empty list if `width <= 0` or `height <= 0`. When `width < left + right` or `height < top + bottom`, corner sizes are scaled proportionally so all 9 quads remain non-overlapping and sum exactly to `width` and `height`. | `x`: destination left X coordinate<br>`y`: destination top Y coordinate<br>`width`: destination width<br>`height`: destination height | immutable list of 9 row-major `SliceQuad`s (or empty list for non-positive dimensions) | – |
| `static void setWireframe(boolean value)` | Ersetzt alle 9-Slice-Texturen durch eine schwarze Fläche mit 2-px-Kontur (`#1956`). Eine Drehung des Panels entfällt dabei. | `value`: aktiv | – | – |
| `void render(RenderPipeline2D pipeline, float x, float y, float width, float height)` | Renders this 9-slice panel without tint or color transformation. | `pipeline`: active 2D render pipeline (must not be `null`)<br>`x`: destination left X coordinate<br>`y`: destination top Y coordinate<br>`width`: destination width<br>`height`: destination height | – | – |
| `void render(RenderPipeline2D pipeline, float x, float y, float width, float height, float[] tintRgba, ColorMatrix4f colorMatrix)` | Renders this 9-slice panel into `pipeline` by issuing `drawTexturedQuad` for each non-empty slice. | `pipeline`: active 2D render pipeline (must not be `null`)<br>`x`: destination left X coordinate<br>`y`: destination top Y coordinate<br>`width`: destination width<br>`height`: destination height<br>`tintRgba`: 4-element straight RGBA tint color (defaults to opaque white if `null`)<br>`colorMatrix`: 4x4 color matrix (defaults to identity if `null`) | – | – |
| `void render(RenderPipeline2D pipeline, float x, float y, float width, float height, float[] tintRgba, ColorMatrix4f colorMatrix, float rotateDegrees, float anchorX, float anchorY)` | Renders this 9-slice panel rotated around a normalized panel anchor `(anchorX, anchorY)`. | `pipeline`: active 2D render pipeline (must not be `null`)<br>`x`: destination left X coordinate<br>`y`: destination top Y coordinate<br>`width`: destination width<br>`height`: destination height<br>`tintRgba`: 4-element straight RGBA tint color (defaults to opaque white if `null`)<br>`colorMatrix`: 4x4 color matrix (defaults to identity if `null`)<br>`rotateDegrees`: clockwise rotation angle in degrees<br>`anchorX`: normalized horizontal rotation anchor (`0`=left, `0.5`=center, `1`=right)<br>`anchorY`: normalized vertical rotation anchor (`0`=top, `0.5`=center, `1`=bottom) | – | – |
| `Texture getTexture()` | Returns the backing `Texture`. | – | backing `Texture`, or `null` if constructed from a raw OpenGL texture ID | – |
| `int getTextureId()` | Returns the active OpenGL texture ID. | – | active OpenGL texture ID | – |
| `float getTexWidth()` | Returns the source texture width in texels. | – | source texture width in texels | – |
| `float getTexHeight()` | Returns the source texture height in texels. | – | source texture height in texels | – |
| `float getLeft()` | Returns the left border inset in texels. | – | left border inset in texels | – |
| `float getTop()` | Returns the top border inset in texels. | – | top border inset in texels | – |
| `float getRight()` | Returns the right border inset in texels. | – | right border inset in texels | – |
| `float getBottom()` | Returns the bottom border inset in texels. | – | bottom border inset in texels | – |

## `NineSliceDrawable.SliceQuad`

```text
static final record NineSliceDrawable.SliceQuad
```

Immutable slice pair mapping a destination rectangle in logical canvas pixels to its normalized texture UV sub-rectangle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `destRect` | `Rect2f` | destination rectangle in logical pixels |
| `uvRect` | `Rect2f` | normalized texture UV rectangle in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SliceQuad(Rect2f destRect, Rect2f uvRect)` | Validates that both rectangles are non-null. | `destRect`<br>`uvRect` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f destRect()` | – | – | – | – |
| `Rect2f uvRect()` | – | – | – | – |

## `NormalBrushTool`

```text
final class NormalBrushTool
```

Pinsel für 2D-Normal-Maps (`#1527`): malt Lichtwinkel oder Bevels, hält die Vektoren normiert, schreibt jeden Strich sofort in die `_n.png` neben dem Sprite und meldet den geänderten Bereich synchron an die Vorschau. Konvention: R = x (rechts), G = y (oben), B = z (zur Kamera); Zeile 0 oben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NormalBrushTool(Path sprite, int width, int height, NormalBrushTool.Preview preview)` | Öffnet die Normal-Map eines Sprites (vorhandene wird geladen, sonst flach). | `sprite`: Pfad des Sprites (`name.png`)<br>`width`: Sprite-Breite<br>`height`: Sprite-Höhe<br>`preview`: Vorschau | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path normalMapPath(Path sprite)` | Pfad der Normal-Map zu einem Sprite. | `sprite`: Sprite | `name_n.png` | – |
| `void paint(float cx, float cy, float radius, float strength, float nx, float ny, float nz)` | Malt einen Lichtwinkel. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`radius`: Pinselradius<br>`strength`: Deckkraft im Zentrum (`0..1`)<br>`nx`: Zielrichtung x<br>`ny`: Zielrichtung y<br>`nz`: Zielrichtung z | – | – |
| `void bevel(float cx, float cy, float radius, float slope)` | Malt eine runde Abschrägung: die Normalen kippen vom Mittelpunkt weg nach außen. | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`radius`: Pinselradius<br>`slope`: Neigung am Rand in Radiant (`0..π/2`) | – | – |
| `float[] normal(int x, int y)` | Normale eines Pixels. | `x`: Spalte<br>`y`: Zeile | Einheitsvektor | – |

## `NormalBrushTool.GlPreview`

```text
static final class NormalBrushTool.GlPreview implements NormalBrushTool.Preview, AutoCloseable
```

PBR-Vorschau mit `LitSpriteMaterial`; GL-Kontext erforderlich.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPreview(byte[] albedo, int width, int height)` | Erzeugt die Vorschau. | `albedo`: RGBA8 des Sprites<br>`width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(int width, int height, byte[] rgba)` | – | `width`<br>`height`<br>`rgba` | – | – |
| `void render(float lx, float ly, float lz)` | Zeichnet die beleuchtete Vorschau in den aktuellen Viewport. | `lx`: Lichtrichtung x<br>`ly`: Lichtrichtung y<br>`lz`: Lichtrichtung z | – | – |
| `void close()` | – | – | – | – |

## `NormalBrushTool.Preview`

```text
static interface NormalBrushTool.Preview
```

Live-Vorschau; wird innerhalb des Pinselstrichs aufgerufen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(int width, int height, byte[] rgba)` | Übernimmt die neue Normal-Map. | `width`: Breite<br>`height`: Höhe<br>`rgba`: RGBA8-Pixel | – | – |

## `NurbsCurve2D`

```text
final class NurbsCurve2D
```

NURBS-Kurve mit rationalen Gewichten, ausgewertet per De-Boor in homogenen Koordinaten (`#1132`). Der Parameterbereich ist `[start(), end()]`. Kreise, Ellipsen und Parabeln werden exakt dargestellt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NurbsCurve2D(int degree, double[] points, double[] weights, double[] knots)` | Erzeugt eine Kurve. | `degree`: Grad (mindestens 1)<br>`points`: Kontrollpunkte `x0, y0, …`<br>`weights`: positive Gewichte je Punkt<br>`knots`: nicht fallende Knoten, `Punkte + Grad + 1` Stück | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NurbsCurve2D ellipse(double cx, double cy, double rx, double ry)` | Vollellipse aus sieben Kontrollpunkten (drei 120°-Bögen). | `cx`: Mittelpunkt X<br>`cy`: Mittelpunkt Y<br>`rx`: Halbachse X<br>`ry`: Halbachse Y | Kurve über `[0, 1]` | – |
| `static NurbsCurve2D circle(double cx, double cy, double radius)` | Vollkreis aus sieben Kontrollpunkten. | `cx`: Mittelpunkt X<br>`cy`: Mittelpunkt Y<br>`radius`: Radius | Kurve über `[0, 1]` | – |
| `static NurbsCurve2D parabola(double[] points)` | Parabelbogen (quadratisch, Einheitsgewichte). | `points`: Start, Tangentenschnittpunkt, Ende als `x0, y0, x1, y1, x2, y2` | Kurve über `[0, 1]` | – |
| `double start()` | Beginn des Parameterbereichs. | – | Parameter | – |
| `double end()` | Ende des Parameterbereichs. | – | Parameter | – |
| `double[] point(double u)` | Wertet die Kurve aus. | `u`: Parameter (wird geklemmt) | `{x, y}` | – |

## `ObbDecalPass`

```text
final class ObbDecalPass implements AutoCloseable
```

Deferred-Decal-Pass über orientierte Quader (`#1682`). Die Weltposition jedes Pixels wird aus der Tiefentextur rekonstruiert und in den Decal-Raum `[-1, 1]³` transformiert; Pixel außerhalb werden verworfen. Projiziert wird entlang der lokalen `z`-Achse. Ziel ist ein G-Buffer-FBO mit drei Farbzielen (Albedo, Normale als `n·0,5+0,5`, Roughness); die Tiefentextur darf nicht an diesem FBO hängen. Es wird keine Geometrie dupliziert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObbDecalPass()` | Übersetzt den Shader; benötigt einen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(int gbuffer, int width, int height, int depthTexture, int decalTexture, Matrix4f viewProjection, Matrix4f decalBox, float[] normal, float normalStrength, float roughness)` | Projiziert ein Decal in den G-Buffer. | `gbuffer`: FBO mit Albedo, Normale und Roughness (Draw-Buffers 0 bis 2)<br>`width`: Breite<br>`height`: Höhe<br>`depthTexture`: Szenentiefe<br>`decalTexture`: Decal-Farbe, Alpha als Maske<br>`viewProjection`: Kameramatrix der Tiefentextur<br>`decalBox`: Modellmatrix des Würfels `[-1, 1]³` in der Welt<br>`normal`: Ersatz-Weltnormale<br>`normalStrength`: Stärke der Normalen-Überschreibung in `[0, 1]`<br>`roughness`: Ersatz-Roughness | – | – |
| `void close()` | – | – | – | – |

## `ObjectMotionBlurPass`

```text
final class ObjectMotionBlurPass
```

Per-Objekt-Bewegungsunschärfe (`#1515`): verwischt ein Sprite entlang seines Bewegungsvektors (aus `VelocityBuffer2D.Motion`). Gemittelt werden ausschließlich Abtastungen des Sprites selbst (premultiplied Alpha), der Hintergrund wird nie abgetastet und kann daher nicht verschmieren; außerhalb der Spur bleibt das Ziel bitgleich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SAMPLES` | `int` | `64` | Obergrenze der Abtastungen je Pixel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int sampleCount(float vx, float vy)` | Abtastanzahl für eine Verschiebung: etwa eine Probe je Pixel, ruhend genau eine. | `vx`: Verschiebung x in Pixeln<br>`vy`: Verschiebung y in Pixeln | Anzahl in `[1, MAX_SAMPLES]` | – |
| `static void composite(float[] target, int width, int height, float[] sprite, VelocityBuffer2D.Motion motion)` | CPU-Referenz: zeichnet das verwischte Sprite in ein RGB-Bild. | `target`: RGB-Ziel, wird verändert<br>`width`: Zielbreite<br>`height`: Zielhöhe<br>`sprite`: premultiplied RGBA-Sprite, Größe wie `motion.current()`<br>`motion`: Bewegung (Verschiebung der linken oberen Ecke) | – | – |

## `ObjectMotionBlurPass.GlPass`

```text
static final class ObjectMotionBlurPass.GlPass implements AutoCloseable
```

GPU-Variante (verlangt einen aktuellen GL-Kontext).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader und Vertex-Array an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int spriteTex, VelocityBuffer2D.Motion motion, int targetFbo, int width, int height)` | Zeichnet ein verwischtes Sprite über das Ziel. | `spriteTex`: premultiplied Sprite-Textur<br>`motion`: Bewegung<br>`targetFbo`: Ziel<br>`width`: Zielbreite<br>`height`: Zielhöhe | – | – |
| `void close()` | – | – | – | – |

## `ObjectMotionController`

```text
final class ObjectMotionController
```

Coordinates interactive 2D stage motion for `SceneController`-managed sprites: timed position tweens (`move` / `move_by`), cubic Bezier path tweens (`move_path`), shortest-arc rotation tweens (`rotate`), scaling tweens (`scale`), continuous WASD movement with optional acceleration/friction inertia (`wasd_init` / `wasd_stop`), lightweight 2D gravity, jump buffering, coyote-time, and solid/one-way platforms (`physics_init` / `physics_stop` / `solid_platform`), collision masks and circular/rect hitboxes, overlap phase &amp; trigger-zone callbacks, smooth camera follow, and serializable snapshot state.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SUPPORTED_EASINGS` | `Set<String>` | – | Supported easing curves for `move`, `move_path`, `rotate`, and `scale` tweens. |
| `FIXED_PHYSICS_STEP` | `double` | `0.008333333333333333` | Fixed deterministic physics substep duration (1/120 s) to prevent high-speed tunneling. |
| `COYOTE_TIME_SECONDS` | `float` | `0.1` | Coyote-time grace window after walking off a platform edge in seconds. |
| `JUMP_BUFFER_SECONDS` | `float` | `0.1` | Pre-landing jump-input buffer window in seconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectMotionController(Map<String, SpriteNode> activeSprites)` | Creates an `ObjectMotionController` backed by `activeSprites`. | `activeSprites`: live stage sprite lookup map owned by `SceneController` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startMove(String tag, float x, float y, boolean relative, double durationSeconds, String easing)` | Starts an absolute or relative linear/eased position tween for `tag`. | `tag`: semantic sprite tag<br>`x`: target X position or relative delta X<br>`y`: target Y position or relative delta Y<br>`relative`: `true` for `move_by`, `false` for `move ... to`<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`easing`: easing curve name | – | – |
| `void startMovePath(String tag, float x1, float y1, float x2, float y2, float x3, float y3, double durationSeconds, String easing)` | Starts a cubic Bezier path tween from the sprite's current position through `(x1, y1)` and `(x2, y2)` to `(x3, y3)`. | `tag`: semantic sprite tag<br>`x1`: control point 1 X<br>`y1`: control point 1 Y<br>`x2`: control point 2 X<br>`y2`: control point 2 Y<br>`x3`: end point X<br>`y3`: end point Y<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`easing`: easing curve name | – | – |
| `void startRotate(String tag, float targetDegrees, double durationSeconds, String easing)` | Starts a shortest-arc rotation tween toward `targetDegrees`. | `tag`: semantic sprite tag<br>`targetDegrees`: target rotation in degrees<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`easing`: easing curve name | – | – |
| `void startScale(String tag, float targetXZoom, float targetYZoom, double durationSeconds, String easing)` | Starts a non-uniform scale tween toward `(targetXZoom, targetYZoom)`. | `tag`: semantic sprite tag<br>`targetXZoom`: target horizontal zoom factor<br>`targetYZoom`: target vertical zoom factor<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`easing`: easing curve name | – | – |
| `boolean hasActiveTween(String tag)` | Returns whether any move, path, rotate, or scale tween is currently running for `tag`. | `tag`: sprite tag | `true` if an active tween exists for `tag` | – |
| `void enableWasd(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY, boolean normalizeDiagonal)` | Enables WASD / arrow-key movement for `tag` without inertia. | `tag`: semantic sprite tag<br>`speedPxPerSec`: movement speed in logical pixels per second<br>`minX`: optional left bound (nullable)<br>`minY`: optional top bound (nullable)<br>`maxX`: optional right bound (nullable)<br>`maxY`: optional bottom bound (nullable)<br>`normalizeDiagonal`: whether diagonal movement is scaled by `1 / sqrt(2)` | – | – |
| `void enableWasd(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY, boolean normalizeDiagonal, float friction, float acceleration)` | Enables WASD / arrow-key movement for `tag` with optional inertia, auto-flip, and dash. | `tag`: semantic sprite tag<br>`speedPxPerSec`: maximum movement speed in logical pixels per second<br>`minX`: optional left bound (nullable)<br>`minY`: optional top bound (nullable)<br>`maxX`: optional right bound (nullable)<br>`maxY`: optional bottom bound (nullable)<br>`normalizeDiagonal`: whether diagonal movement is scaled by `1 / sqrt(2)`<br>`friction`: exponential decay rate on release (`0` = instant stop)<br>`acceleration`: exponential acceleration rate when held (`0` = instant full speed) | – | – |
| `void enableWasd(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY, boolean normalizeDiagonal, float friction, float acceleration, boolean autoFlip, String dashKey)` | Enables WASD / arrow-key movement for `tag` with optional inertia, auto-flip, and dash key. | `tag`: semantic sprite tag<br>`speedPxPerSec`: maximum movement speed in logical pixels per second<br>`minX`: optional left bound (nullable)<br>`minY`: optional top bound (nullable)<br>`maxX`: optional right bound (nullable)<br>`maxY`: optional bottom bound (nullable)<br>`normalizeDiagonal`: whether diagonal movement is scaled by `1 / sqrt(2)`<br>`friction`: exponential decay rate on release (`0` = instant stop)<br>`acceleration`: exponential acceleration rate when held (`0` = instant full speed)<br>`autoFlip`: whether to mirror `xzoom` automatically along movement direction<br>`dashKey`: optional dash key identifier (nullable) | – | – |
| `void setWasdAutoFlip(String tag, boolean autoFlip)` | Configures horizontal sprite flip behavior for an existing WASD binding. | `tag`: sprite tag<br>`autoFlip`: `true` to mirror `xzoom` when walking left | – | – |
| `void configureDash(String tag, float speedMultiplier, float durationSeconds, float cooldownSeconds)` | Configures dash speed boost, burst duration, and cooldown for an existing WASD binding. | `tag`: sprite tag<br>`speedMultiplier`: speed multiplier during active dash (`>= 1`)<br>`durationSeconds`: burst duration in seconds<br>`cooldownSeconds`: cooldown duration before next dash | – | – |
| `boolean isDashing(String tag)` | Returns whether `tag` is currently inside an active dash burst. | `tag`: sprite tag | `true` while dashing | – |
| `float getDashCooldownRemaining(String tag)` | Returns remaining dash cooldown time in seconds for `tag`. | `tag`: sprite tag | remaining cooldown seconds (`0` when ready) | – |
| `void disableWasd(String tag)` | Disables WASD control for `tag`, or all sprites if `tag` is null or blank. | `tag`: target sprite tag, or null/blank to clear all WASD bindings | – | – |
| `void enablePhysics(String tag, float gravityPxPerSec2, float jumpForcePxPerSec, float groundY)` | Enables 2D gravity and jump physics for `tag`. | `tag`: semantic sprite tag<br>`gravityPxPerSec2`: downward acceleration in logical pixels/sec²<br>`jumpForcePxPerSec`: upward initial velocity when jumping from ground<br>`groundY`: Y coordinate of the floor plane in logical coordinates | – | – |
| `void disablePhysics(String tag)` | Disables 2D physics for `tag`, or all sprites if `tag` is null or blank. | `tag`: target sprite tag, or null/blank to clear all physics bodies | – | – |
| `void setCollisionMask(String tag, String layer, List<String> collidesWith)` | Registers or updates a collision layer mask for `tag`. | `tag`: sprite tag<br>`layer`: layer name this sprite belongs to<br>`collidesWith`: layer names accepted for collisions (empty matches any layer) | – | – |
| `void setCircularHitbox(String tag, float radius)` | Configures a circular collision hitbox centered on `tag`'s resolved bounds. | `tag`: sprite tag<br>`radius`: positive circle radius in logical pixels | – | – |
| `void setRectHitbox(String tag, float width, float height)` | Configures an explicit centered rectangular collision hitbox for `tag`. | `tag`: sprite tag<br>`width`: positive hitbox width<br>`height`: positive hitbox height | – | – |
| `void registerSolidPlatform(String tag, boolean oneWay)` | Marks a sprite tag as a solid or one-way collision platform for `physics_init` bodies. | `tag`: platform sprite tag<br>`oneWay`: `true` to allow upward passage from below while catching downward landings | – | – |
| `void registerCollisionTrigger(String tagA, String tagB, String targetLabel)` | Registers an AABB/hitbox collision trigger that jumps to `targetLabel` on initial overlap between `tagA` and `tagB`. | `tagA`: first sprite tag<br>`tagB`: second sprite tag<br>`targetLabel`: label to jump to on collision | – | – |
| `void registerOverlapTrigger(String tagA, String tagB, String phase, String targetLabel)` | Registers an overlap phase callback (`enter`, `stay`, or `exit`) between two sprites. | `tagA`: first sprite tag<br>`tagB`: second sprite tag<br>`phase`: overlap phase (`"enter"`, `"stay"`, or `"exit"`)<br>`targetLabel`: subroutine label to invoke | – | – |
| `void registerTriggerZone(String zoneId, float x, float y, float width, float height, boolean callAction, String targetLabel)` | Registers a rectangular trigger zone invoking or jumping to `targetLabel` on rising-edge entry. | `zoneId`: unique trigger zone ID<br>`x`: zone left X<br>`y`: zone top Y<br>`width`: zone width<br>`height`: zone height<br>`callAction`: `true` to invoke as subroutine `call`, `false` for `jump`<br>`targetLabel`: target label name | – | – |
| `void enableCameraFollow(String targetTag, float smoothFactor)` | Enables smooth camera tracking focused on `targetTag`. | `targetTag`: sprite tag to track<br>`smoothFactor`: smoothing rate (`>= 0`; negative values clamped cleanly to `0`) | – | – |
| `void disableCameraFollow()` | Disables active camera follow tracking and resets offsets to zero. | – | – | – |
| `void setCameraClamp(float minX, float minY, float maxX, float maxY)` | Clamps tracked camera viewport offsets within `[minX, maxX]` and `[minY, maxY]`. | `minX`: minimum camera X offset<br>`minY`: minimum camera Y offset<br>`maxX`: maximum camera X offset<br>`maxY`: maximum camera Y offset | – | – |
| `void clearCameraClamp()` | Clears active camera viewport clamp bounds. | – | – | – |
| `void setTimeScale(float timeScale)` | Sets time dilation scale applied to tweens, WASD, physics, patrols, and timers (`1.0f` = real-time). | `timeScale`: time multiplier (`>= 0.0f`) | – | – |
| `float getTimeScale()` | Returns the current motion/physics time scale multiplier. | – | current time scale multiplier | – |
| `void setLogicalViewport(float width, float height)` | Sets logical viewport dimensions used by `startRelativeViewportMove`. | `width`: logical viewport width<br>`height`: logical viewport height | – | – |
| `void startRelativeViewportMove(String tag, float relX, float relY, double durationSeconds, String easing)` | Starts a move tween targeting normalized viewport coordinates `(relX, relY)` in `[0, 1]`. | `tag`: sprite tag<br>`relX`: normalized horizontal viewport fraction<br>`relY`: normalized vertical viewport fraction<br>`durationSeconds`: duration in seconds<br>`easing`: easing curve name | – | – |
| `void startPatrol(String tag, float x1, float y1, float x2, float y2, float speedPxPerSec, boolean pingPong)` | Starts automated waypoint patrol between `(x1, y1)` and `(x2, y2)`. | `tag`: sprite tag<br>`x1`: start X<br>`y1`: start Y<br>`x2`: end X<br>`y2`: end Y<br>`speedPxPerSec`: travel speed in pixels/sec<br>`pingPong`: `true` to bounce back and forth, `false` to loop | – | – |
| `void stopPatrol(String tag)` | Stops active patrol behavior for `tag`. | `tag`: sprite tag | – | – |
| `void startFollow(String tag, String targetTag, float speedPxPerSec, float stopRadius, float resumeRadius)` | Starts pursuit/follow AI moving `tag` toward `targetTag` with distance hysteresis. | `tag`: follower sprite tag<br>`targetTag`: target sprite tag<br>`speedPxPerSec`: movement speed in pixels/sec<br>`stopRadius`: radius at which pursuit halts<br>`resumeRadius`: radius at which pursuit resumes (`>= stopRadius`) | – | – |
| `void stopFollow(String tag)` | Stops follow AI for `tag`. | `tag`: sprite tag | – | – |
| `void registerInteractTrigger(String targetTag, float maxDistancePx, String targetLabel, boolean callAction)` | Registers a proximity interaction trigger activated by `E`/`Enter` within `maxDistancePx`. | `targetTag`: target sprite tag<br>`maxDistancePx`: maximum Euclidean distance from active player sprite<br>`targetLabel`: label to jump or call when interacted<br>`callAction`: `true` for `call`, `false` for `jump` | – | – |
| `void registerAnimState(String tag, String idleAttr, String walkAttr, String jumpAttr)` | Registers automatic `idle`/`walk`/`jump` sprite state mapping for `tag`. | `tag`: sprite tag<br>`idleAttr`: attribute name while stationary<br>`walkAttr`: attribute name while moving horizontally<br>`jumpAttr`: attribute name while airborne | – | – |
| `void clearAnimState(String tag)` | Clears automatic animation state mapping for `tag`. | `tag`: sprite tag | – | – |
| `Optional<String> getCurrentAnimState(String tag)` | Returns the current resolved animation state attribute name for `tag`, if tracked. | `tag`: sprite tag | optional current animation state name | – |
| `void setAnimStateListener(BiConsumer<String, String> listener)` | Sets a listener invoked whenever a tracked sprite's animation state changes. | `listener`: consumer receiving `(spriteTag, attrName)` | – | – |
| `void addWallCollider(String id, float x, float y, float width, float height)` | Adds a solid rectangular wall collider that blocks WASD movement with axis sliding. | `id`: collider identifier<br>`x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: collider width<br>`height`: collider height | – | – |
| `void addCompoundCollider(String id, List<Rect2f> boxes)` | Adds a multi-box compound collider blocking WASD movement across all component rectangles. | `id`: collider identifier<br>`boxes`: non-empty list of collider rectangles | – | – |
| `void removeCollider(String id)` | Removes a wall or compound collider by `id`. | `id`: collider identifier | – | – |
| `void applyKnockback(String tag, float vx, float vy, float invulnerabilitySec, float frictionDecel)` | Applies a decaying knockback impulse and temporary invulnerability window to `tag`. | `tag`: sprite tag<br>`vx`: initial horizontal velocity<br>`vy`: initial vertical velocity<br>`invulnerabilitySec`: invulnerability window duration in seconds<br>`frictionDecel`: exponential decay rate | – | – |
| `boolean isInvulnerable(String tag)` | Returns whether `tag` is currently inside a knockback invulnerability window. | `tag`: sprite tag | `true` if invulnerable | – |
| `void applyImpulse(String tag, float vx, float vy)` | Applies an instantaneous velocity impulse to `tag` (e.g. jump pad or catapult). | `tag`: sprite tag<br>`vx`: horizontal velocity delta in pixels/sec<br>`vy`: vertical velocity delta in pixels/sec (negative launches upward) | – | – |
| `void addClimbZone(String id, float x, float y, float width, float height)` | Registers a rectangular climbing zone suspending gravity and enabling W/S vertical climb. | `id`: climb zone identifier<br>`x`: left X<br>`y`: top Y<br>`width`: width<br>`height`: height | – | – |
| `void registerMovingPlatform(String tag, float x1, float y1, float x2, float y2, float speedPxPerSec, boolean oneWay)` | Registers a moving platform oscillating along `(x1, y1) <-> (x2, y2)` and carrying riders. | `tag`: platform sprite tag<br>`x1`: start X<br>`y1`: start Y<br>`x2`: end X<br>`y2`: end Y<br>`speedPxPerSec`: speed in pixels/sec<br>`oneWay`: whether platform allows upward passage from below | – | – |
| `void registerAttract(String tag, String targetTag, float radiusPx, float speedPxPerSec)` | Registers magnetic pickup attraction pulling `tag` toward `targetTag` inside `radiusPx`. | `tag`: pickup sprite tag<br>`targetTag`: magnet target tag<br>`radiusPx`: activation radius in pixels<br>`speedPxPerSec`: pull speed in pixels/sec | – | – |
| `void registerTweenEndTrigger(String tag, String targetLabel, boolean callAction)` | Registers an automatic jump or subroutine call executed when `tag`'s tween finishes. | `tag`: sprite tag<br>`targetLabel`: label to jump or call<br>`callAction`: `true` for subroutine `call`, `false` for `jump` | – | – |
| `void attachChild(String childTag, String parentTag, float offsetX, float offsetY)` | Attaches `childTag` to `parentTag` so its position and rotation follow automatically. | `childTag`: child sprite tag<br>`parentTag`: parent sprite tag<br>`offsetX`: local X offset relative to parent<br>`offsetY`: local Y offset relative to parent | – | – |
| `void detachChild(String childTag)` | Detaches a previously attached child sprite. | `childTag`: child sprite tag | – | – |
| `void enablePointClick(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY)` | Enables point-and-click stage movement for `tag`. | `tag`: sprite tag<br>`speedPxPerSec`: walking speed in pixels/sec<br>`minX`: optional left bound<br>`minY`: optional top bound<br>`maxX`: optional right bound<br>`maxY`: optional bottom bound | – | – |
| `boolean handleStageClick(float stageX, float stageY)` | Handles a stage click at `(stageX, stageY)` by starting `MoveTween`s for all enabled `point_click_init` bindings. | `stageX`: target logical X coordinate<br>`stageY`: target logical Y coordinate | `true` if at least one sprite started moving | – |
| `void addSurfaceFrictionZone(String id, float x, float y, float width, float height, float frictionFactor)` | Registers a surface friction zone multiplying WASD acceleration and friction inside the rectangle. | `id`: zone ID<br>`x`: left X<br>`y`: top Y<br>`width`: width<br>`height`: height<br>`frictionFactor`: multiplier (`< 1.0` = slippery ice, `> 1.0` = sticky mud) | – | – |
| `void removeAllBindingsForTag(String tag)` | Removes all motion, physics, AI, trigger, and attachment bindings referencing `tag`. | `tag`: sprite tag to purge | – | – |
| `void setCollisionJumpListener(Consumer<String> listener)` | Sets the listener notified with the destination label name whenever an `on_collide` or jump `trigger_zone` fires. | `listener`: callback receiving the target label name (nullable) | – | – |
| `void setSubroutineCallListener(Consumer<String> listener)` | Sets the listener notified with the subroutine label name for `on_overlap` or `trigger_zone call`. | `listener`: callback receiving the subroutine label name (nullable) | – | – |
| `void setTweenCompleteListener(Consumer<String> listener)` | Sets the listener notified with the sprite tag whenever a motion tween completes. | `listener`: callback receiving completed sprite tag (nullable) | – | – |
| `void clearAll()` | Clears all active tweens, bindings, physics bodies, triggers, masks, hitboxes, and camera follow state. | – | – | – |
| `ObjectMotionController.MotionSnapshot snapshotState()` | Captures a serializable `MotionSnapshot` of active WASD/physics/trigger/platform/camera state. | – | immutable motion snapshot | – |
| `void restoreState(ObjectMotionController.MotionSnapshot snapshot)` | Restores all WASD, physics, collision, platform, hitbox, zone, and camera follow state from `snapshot`. Passing `null` clears all motion state cleanly (e.g., for legacy saves). | `snapshot`: saved motion snapshot (nullable) | – | – |
| `List<String> update(double dt, ObjectMotionController.MotionInput input)` | Advances tweens, WASD input movement, 2D physics (with fixed-timestep substepping), AI behaviors, camera follow/clamp, and collision/zone triggers by `dt` seconds. | `dt`: frame delta in seconds<br>`input`: frame motion input (defaults to `MotionInput#NONE` if null) | immutable list of target label names triggered by new collisions this step | – |
| `Rect2f resolveDebugHitbox(String tag, SpriteNode sprite)` | Resolves the effective debug hitbox rectangle for `tag`/`sprite` (for debug overlays). | `tag`: sprite tag<br>`sprite`: active sprite node | axis-aligned bounding box representing its active hitbox | – |
| `Map<String, Rect2f> getTriggerZoneRects()` | Returns an immutable map of registered trigger zone rectangles keyed by zone ID. | – | map of trigger zone rectangles by ID | – |
| `boolean isCameraFollowActive()` | Returns whether camera follow tracking is currently enabled. | – | `true` if camera follow is active | – |
| `float getCameraOffsetX()` | Returns the current horizontal camera offset in logical pixels. | – | horizontal camera offset | – |
| `float getCameraOffsetY()` | Returns the current vertical camera offset in logical pixels. | – | vertical camera offset | – |
| `boolean hasActiveWasd()` | Returns whether any WASD movement binding is active. | – | `true` if at least one WASD movement binding is currently active | – |
| `boolean hasActivePhysics()` | Returns whether any 2D physics body is active. | – | `true` if at least one 2D physics body is currently active | – |
| `Set<String> getActiveWasdTags()` | Returns an immutable set of sprite tags bound to WASD control. | – | immutable set of sprite tags currently bound to WASD control | – |
| `Set<String> getActivePhysicsTags()` | Returns an immutable set of sprite tags driven by 2D physics. | – | immutable set of sprite tags currently driven by 2D physics | – |
| `int getActiveTweenCount()` | Returns the number of active movement, rotation, and scale tweens. | – | number of currently running motion tweens | – |
| `int getCollisionTriggerCount()` | Returns the number of registered collision triggers. | – | number of registered collision triggers | – |
| `boolean isGrounded(String tag)` | Returns whether the physics body attached to `tag` is currently resting on ground or a platform. | `tag`: semantic sprite tag | `true` if grounded, `false` otherwise or if no physics body is attached | – |
| `String getPrimaryWasdTag()` | Returns the first active WASD-controlled sprite tag, or `null` if none is bound. | – | active WASD sprite tag or `null` | – |
| `List<String> getInteractivePartnersFor(String spriteTag)` | Returns all distinct partner sprite tags linked to `spriteTag` via `on_collide` or `on_overlap` triggers. | `spriteTag`: query sprite tag (nullable) | immutable list of interactive partner tags | – |

## `ObjectMotionController.MotionInput`

```text
static final record ObjectMotionController.MotionInput
```

Frame-level directional, analog, jump, dash, and interact input passed to `update(double, MotionInput)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `up` | `boolean` | whether upward input (W / ArrowUp) is held |
| `down` | `boolean` | whether downward input (S / ArrowDown) is held |
| `left` | `boolean` | whether leftward input (A / ArrowLeft) is held |
| `right` | `boolean` | whether rightward input (D / ArrowRight) is held |
| `jumpPressed` | `boolean` | whether jump (Space / W) transitioned down this frame |
| `analogX` | `float` | normalized analog stick horizontal deflection in `[-1, 1]` |
| `analogY` | `float` | normalized analog stick vertical deflection in `[-1, 1]` |
| `dashPressed` | `boolean` | whether dash transitioned down this frame |
| `interactPressed` | `boolean` | whether interact (E / Enter) transitioned down this frame |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `ObjectMotionController.MotionInput` | – | Neutral zero-input state used when no hardware input is sampled. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionInput(boolean up, boolean down, boolean left, boolean right, boolean jumpPressed)` | Backwards-compatible 5-argument digital-only constructor. | `up`: whether upward input is held<br>`down`: whether downward input is held<br>`left`: whether leftward input is held<br>`right`: whether rightward input is held<br>`jumpPressed`: whether jump transitioned down this frame | – |
| `MotionInput(boolean up, boolean down, boolean left, boolean right, boolean jumpPressed, float analogX, float analogY, boolean dashPressed, boolean interactPressed)` | – | `up`<br>`down`<br>`left`<br>`right`<br>`jumpPressed`<br>`analogX`<br>`analogY`<br>`dashPressed`<br>`interactPressed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean up()` | – | – | – | – |
| `boolean down()` | – | – | – | – |
| `boolean left()` | – | – | – | – |
| `boolean right()` | – | – | – | – |
| `boolean jumpPressed()` | – | – | – | – |
| `float analogX()` | – | – | – | – |
| `float analogY()` | – | – | – | – |
| `boolean dashPressed()` | – | – | – | – |
| `boolean interactPressed()` | – | – | – | – |

## `ObjectMotionController.MotionSnapshot`

```text
static final record ObjectMotionController.MotionSnapshot
```

Immutable serializable snapshot of all active motion, physics, collision, and camera state.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `wasdBindings` | `List<ObjectMotionController.SavedWasdBinding>` | active WASD bindings |
| `physicsBodies` | `List<ObjectMotionController.SavedPhysicsBody>` | active physics bodies |
| `collisionTriggers` | `List<ObjectMotionController.SavedCollisionTrigger>` | registered collision triggers |
| `overlapTriggers` | `List<ObjectMotionController.SavedOverlapTrigger>` | registered overlap phase triggers |
| `solidPlatforms` | `List<ObjectMotionController.SavedSolidPlatform>` | registered solid platforms |
| `triggerZones` | `List<ObjectMotionController.SavedTriggerZone>` | registered trigger zones |
| `collisionMasks` | `List<ObjectMotionController.SavedCollisionMask>` | configured collision masks |
| `hitboxes` | `List<ObjectMotionController.SavedHitbox>` | configured custom hitboxes |
| `follows` | `List<ObjectMotionController.SavedFollow>` | running follow pursuits |
| `cameraFollowTag` | `String` | camera follow target tag (nullable) |
| `cameraSmooth` | `float` | camera smooth rate |
| `cameraOffsetX` | `float` | current camera offset X |
| `cameraOffsetY` | `float` | current camera offset Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionSnapshot(List<ObjectMotionController.SavedWasdBinding> wasdBindings, List<ObjectMotionController.SavedPhysicsBody> physicsBodies, List<ObjectMotionController.SavedCollisionTrigger> collisionTriggers, List<ObjectMotionController.SavedOverlapTrigger> overlapTriggers, List<ObjectMotionController.SavedSolidPlatform> solidPlatforms, List<ObjectMotionController.SavedTriggerZone> triggerZones, List<ObjectMotionController.SavedCollisionMask> collisionMasks, List<ObjectMotionController.SavedHitbox> hitboxes, List<ObjectMotionController.SavedFollow> follows, String cameraFollowTag, float cameraSmooth, float cameraOffsetX, float cameraOffsetY)` | Normalizes null lists to empty immutable lists. | `wasdBindings`<br>`physicsBodies`<br>`collisionTriggers`<br>`overlapTriggers`<br>`solidPlatforms`<br>`triggerZones`<br>`collisionMasks`<br>`hitboxes`<br>`follows`<br>`cameraFollowTag`<br>`cameraSmooth`<br>`cameraOffsetX`<br>`cameraOffsetY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<ObjectMotionController.SavedWasdBinding> wasdBindings()` | – | – | – | – |
| `List<ObjectMotionController.SavedPhysicsBody> physicsBodies()` | – | – | – | – |
| `List<ObjectMotionController.SavedCollisionTrigger> collisionTriggers()` | – | – | – | – |
| `List<ObjectMotionController.SavedOverlapTrigger> overlapTriggers()` | – | – | – | – |
| `List<ObjectMotionController.SavedSolidPlatform> solidPlatforms()` | – | – | – | – |
| `List<ObjectMotionController.SavedTriggerZone> triggerZones()` | – | – | – | – |
| `List<ObjectMotionController.SavedCollisionMask> collisionMasks()` | – | – | – | – |
| `List<ObjectMotionController.SavedHitbox> hitboxes()` | – | – | – | – |
| `List<ObjectMotionController.SavedFollow> follows()` | – | – | – | – |
| `String cameraFollowTag()` | – | – | – | – |
| `float cameraSmooth()` | – | – | – | – |
| `float cameraOffsetX()` | – | – | – | – |
| `float cameraOffsetY()` | – | – | – | – |

## `ObjectMotionController.SavedCollisionMask`

```text
static final record ObjectMotionController.SavedCollisionMask
```

Serializable snapshot of a collision mask configuration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `layer` | `String` | own collision layer |
| `collidesWith` | `List<String>` | accepted target layers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedCollisionMask(String tag, String layer, List<String> collidesWith)` | Copies mask targets defensively. | `tag`<br>`layer`<br>`collidesWith` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String layer()` | – | – | – | – |
| `List<String> collidesWith()` | – | – | – | – |

## `ObjectMotionController.SavedCollisionTrigger`

```text
static final record ObjectMotionController.SavedCollisionTrigger
```

Serializable snapshot of an `on_collide` trigger.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tagA` | `String` | first tag |
| `tagB` | `String` | second tag |
| `targetLabel` | `String` | jump label |
| `wasOverlapping` | `boolean` | previous overlap state |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedCollisionTrigger(String tagA, String tagB, String targetLabel, boolean wasOverlapping)` | – | `tagA`<br>`tagB`<br>`targetLabel`<br>`wasOverlapping` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tagA()` | – | – | – | – |
| `String tagB()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `boolean wasOverlapping()` | – | – | – | – |

## `ObjectMotionController.SavedFollow`

```text
static final record ObjectMotionController.SavedFollow
```

Serializable snapshot of a running `follow` pursuit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | follower sprite tag |
| `targetTag` | `String` | target sprite tag |
| `speedPxPerSec` | `float` | movement speed in pixels/sec |
| `stopRadius` | `float` | radius at which pursuit halts |
| `resumeRadius` | `float` | radius at which pursuit resumes |
| `moving` | `boolean` | whether the follower is currently moving |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedFollow(String tag, String targetTag, float speedPxPerSec, float stopRadius, float resumeRadius, boolean moving)` | – | `tag`<br>`targetTag`<br>`speedPxPerSec`<br>`stopRadius`<br>`resumeRadius`<br>`moving` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String targetTag()` | – | – | – | – |
| `float speedPxPerSec()` | – | – | – | – |
| `float stopRadius()` | – | – | – | – |
| `float resumeRadius()` | – | – | – | – |
| `boolean moving()` | – | – | – | – |

## `ObjectMotionController.SavedHitbox`

```text
static final record ObjectMotionController.SavedHitbox
```

Serializable snapshot of a custom hitbox shape.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `shape` | `String` | `"circle"` or `"rect"` |
| `param1` | `float` | radius or width |
| `param2` | `float` | zero or height |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedHitbox(String tag, String shape, float param1, float param2)` | – | `tag`<br>`shape`<br>`param1`<br>`param2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String shape()` | – | – | – | – |
| `float param1()` | – | – | – | – |
| `float param2()` | – | – | – | – |

## `ObjectMotionController.SavedOverlapTrigger`

```text
static final record ObjectMotionController.SavedOverlapTrigger
```

Serializable snapshot of an `on_overlap` trigger.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tagA` | `String` | first tag |
| `tagB` | `String` | second tag |
| `phase` | `String` | overlap phase (`enter`, `stay`, `exit`) |
| `targetLabel` | `String` | subroutine label |
| `wasOverlapping` | `boolean` | previous overlap state |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedOverlapTrigger(String tagA, String tagB, String phase, String targetLabel, boolean wasOverlapping)` | – | `tagA`<br>`tagB`<br>`phase`<br>`targetLabel`<br>`wasOverlapping` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tagA()` | – | – | – | – |
| `String tagB()` | – | – | – | – |
| `String phase()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `boolean wasOverlapping()` | – | – | – | – |

## `ObjectMotionController.SavedPhysicsBody`

```text
static final record ObjectMotionController.SavedPhysicsBody
```

Serializable snapshot of a 2D physics body for save/load persistence.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `gravityPxPerSec2` | `float` | gravity acceleration |
| `jumpForcePxPerSec` | `float` | jump velocity |
| `groundY` | `float` | ground plane Y |
| `velocityY` | `float` | current vertical velocity |
| `grounded` | `boolean` | whether currently grounded |
| `coyoteTimer` | `float` | remaining coyote-time window |
| `jumpBufferTimer` | `float` | remaining jump-buffer window |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedPhysicsBody(String tag, float gravityPxPerSec2, float jumpForcePxPerSec, float groundY, float velocityY, boolean grounded, float coyoteTimer, float jumpBufferTimer)` | – | `tag`<br>`gravityPxPerSec2`<br>`jumpForcePxPerSec`<br>`groundY`<br>`velocityY`<br>`grounded`<br>`coyoteTimer`<br>`jumpBufferTimer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float gravityPxPerSec2()` | – | – | – | – |
| `float jumpForcePxPerSec()` | – | – | – | – |
| `float groundY()` | – | – | – | – |
| `float velocityY()` | – | – | – | – |
| `boolean grounded()` | – | – | – | – |
| `float coyoteTimer()` | – | – | – | – |
| `float jumpBufferTimer()` | – | – | – | – |

## `ObjectMotionController.SavedSolidPlatform`

```text
static final record ObjectMotionController.SavedSolidPlatform
```

Serializable snapshot of a `solid_platform` registration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | platform sprite tag |
| `oneWay` | `boolean` | whether platform is one-way from below |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedSolidPlatform(String tag, boolean oneWay)` | – | `tag`<br>`oneWay` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `boolean oneWay()` | – | – | – | – |

## `ObjectMotionController.SavedTriggerZone`

```text
static final record ObjectMotionController.SavedTriggerZone
```

Serializable snapshot of a `trigger_zone` registration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zoneId` | `String` | zone ID |
| `x` | `float` | zone X |
| `y` | `float` | zone Y |
| `width` | `float` | zone width |
| `height` | `float` | zone height |
| `callAction` | `boolean` | `true` for `call`, `false` for `jump` |
| `targetLabel` | `String` | target label |
| `wasInside` | `boolean` | previous entry state |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedTriggerZone(String zoneId, float x, float y, float width, float height, boolean callAction, String targetLabel, boolean wasInside)` | – | `zoneId`<br>`x`<br>`y`<br>`width`<br>`height`<br>`callAction`<br>`targetLabel`<br>`wasInside` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String zoneId()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `boolean callAction()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `boolean wasInside()` | – | – | – | – |

## `ObjectMotionController.SavedWasdBinding`

```text
static final record ObjectMotionController.SavedWasdBinding
```

Serializable snapshot of a WASD binding for save/load persistence.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `speedPxPerSec` | `float` | speed in pixels/sec |
| `minX` | `float` | left clamp |
| `minY` | `float` | top clamp |
| `maxX` | `float` | right clamp |
| `maxY` | `float` | bottom clamp |
| `hasBounds` | `boolean` | whether clamping bounds are active |
| `normalizeDiagonal` | `boolean` | whether diagonals are normalized |
| `friction` | `float` | release damping rate |
| `acceleration` | `float` | acceleration ramp rate |
| `velX` | `float` | current horizontal velocity |
| `velY` | `float` | current vertical velocity |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedWasdBinding(String tag, float speedPxPerSec, float minX, float minY, float maxX, float maxY, boolean hasBounds, boolean normalizeDiagonal, float friction, float acceleration, float velX, float velY)` | – | `tag`<br>`speedPxPerSec`<br>`minX`<br>`minY`<br>`maxX`<br>`maxY`<br>`hasBounds`<br>`normalizeDiagonal`<br>`friction`<br>`acceleration`<br>`velX`<br>`velY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float speedPxPerSec()` | – | – | – | – |
| `float minX()` | – | – | – | – |
| `float minY()` | – | – | – | – |
| `float maxX()` | – | – | – | – |
| `float maxY()` | – | – | – | – |
| `boolean hasBounds()` | – | – | – | – |
| `boolean normalizeDiagonal()` | – | – | – | – |
| `float friction()` | – | – | – | – |
| `float acceleration()` | – | – | – | – |
| `float velX()` | – | – | – | – |
| `float velY()` | – | – | – | – |

## `ObliqueNearPlane`

```text
final class ObliqueNearPlane
```

Schräge Nahebene nach Lengyel (Oblique View Frustum) für Portal-Fenster (Kapitel 4, `#1795`). Ersetzt die Nahebene einer Projektion durch eine beliebige Ebene im Kameraraum. Punkte mit `C · p > 0` bleiben sichtbar, Punkte mit `C · p < 0` werden verworfen. Dadurch schneidet die Portalebene nichts vor dem Portal ab, und Geometrie hinter dem Portal bleibt vollständig. Nur die dritte Zeile der Projektion ändert sich. Die Rechnung folgt Lengyel: `q = P^-1 (sgn Cx, sgn Cy, 1, 1)` im Kameraraum, `c = 2 C / (C · q)`, neue dritte Zeile `c - Zeile4`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Matrix4f apply(Matrix4f projection, Vector4f clipPlane)` | Berechnet die schräge Projektion. | `projection`: Projektionsmatrix (Kamera zu Clip), darf nicht verändert werden<br>`clipPlane`: Ebene im Kameraraum als `(nx, ny, nz, d)`, sichtbar wo `n · p + d >= 0` | neue Projektionsmatrix mit angepasster Nahebene | `IllegalArgumentException`: wenn die Kamera nahezu auf der Ebene liegt oder die Projektion ungültig ist |

## `OffMeshLink2D`

```text
final record OffMeshLink2D
```

Gerichtete Spezialkante eines NavMeshs (`#1141`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startX` | `double` | Absprung X |
| `startY` | `double` | Absprung Y |
| `endX` | `double` | Landung X |
| `endY` | `double` | Landung Y |
| `state` | `OffMeshLink2D.State` | Bewegungs-State, der beim Erreichen des Startpunkts gilt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OffMeshLink2D(double startX, double startY, double endX, double endY, OffMeshLink2D.State state)` | – | `startX`<br>`startY`<br>`endX`<br>`endY`<br>`state` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double cost()` | Wegkosten. | – | Länge, beim Teleport `0` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double startX()` | – | – | – | – |
| `double startY()` | – | – | – | – |
| `double endX()` | – | – | – | – |
| `double endY()` | – | – | – | – |
| `OffMeshLink2D.State state()` | – | – | – | – |

## `OffMeshLink2D.State`

```text
static final enum OffMeshLink2D.State
```

Bewegungs-States.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WALK` | Normales Gehen. |
| `JUMP` | Sprung. |
| `CLIMB` | Leiter. |
| `TELEPORT` | Teleport (ohne Laufweg). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OffMeshLink2D.State[] values()` | – | – | – | – |
| `static OffMeshLink2D.State valueOf(String name)` | – | `name` | – | – |

## `OffMeshNavigator2D`

```text
final class OffMeshNavigator2D
```

Routenplanung über ein `NavMesh2D` mit `OffMeshLink2D`-Kanten (`#1141`): Dijkstra über Start, Linkenden und Ziel; die Teilstücke dazwischen liefert der Funnel-Pfad des Meshs. Der `Agent` folgt der Route und schaltet am Linkanfang selbsttätig in dessen Bewegungs-State.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OffMeshNavigator2D(NavMesh2D mesh)` | Erzeugt den Navigator. | `mesh`: begehbare Fläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addLink(OffMeshLink2D link)` | Fügt eine gerichtete Kante hinzu. | `link`: Kante, beide Enden auf dem Mesh | – | `IllegalArgumentException`: wenn ein Ende außerhalb liegt |
| `List<OffMeshNavigator2D.Waypoint> plan(double sx, double sy, double gx, double gy)` | Plant die kürzeste Route. | `sx`: Start X<br>`sy`: Start Y<br>`gx`: Ziel X<br>`gy`: Ziel Y | Wegpunkte ohne den Start, leer wenn unerreichbar | – |

## `OffMeshNavigator2D.Agent`

```text
static final class OffMeshNavigator2D.Agent
```

Wegfolger mit automatischem State-Wechsel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Agent(double x, double y, List<OffMeshNavigator2D.Waypoint> route)` | Erzeugt einen Folger. | `x`: Start X<br>`y`: Start Y<br>`route`: Route aus `OffMeshNavigator2D#plan` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void advance(double distance)` | Bewegt den Agenten. | `distance`: zurücklegbare Strecke | – | – |
| `OffMeshLink2D.State state()` | Aktueller Bewegungs-State. | – | State | – |
| `double x()` | Position X. | – | X | – |
| `double y()` | Position Y. | – | Y | – |
| `boolean arrived()` | Ziel erreicht? | – | `true` am Routenende | – |

## `OffMeshNavigator2D.Waypoint`

```text
static final record OffMeshNavigator2D.Waypoint
```

Wegpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X |
| `y` | `double` | Y |
| `state` | `OffMeshLink2D.State` | State für die Bewegung zu diesem Punkt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Waypoint(double x, double y, OffMeshLink2D.State state)` | – | `x`<br>`y`<br>`state` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `OffMeshLink2D.State state()` | – | – | – | – |

## `OffsetSpline2D`

```text
final class OffsetSpline2D
```

Parallele Offset-Kurven zu dicht abgetasteten Splines mit Entfernung von Spitzen und Schleifen (`#1134`). Konvexe Ecken werden rund verbunden. Selbstschnitte des Roh-Offsets werden aufgetrennt und alle Teilstücke verworfen, die näher als `|d|` an der Mittellinie liegen. Positives `d` liegt links der Durchlaufrichtung im mathematischen Koordinatensystem; geschlossene Schleifen werden vorher gegen den Uhrzeigersinn orientiert, sodass dort positives `d` nach innen zeigt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<double[]> normalizeLoop(double[] loop)` | Normalisiert eine geschlossene Schleife: ohne doppelte Punkte, gegen den Uhrzeigersinn. | `loop`: Koordinaten `x0, y0, …` | Punkte als `{x, y}` ohne wiederholten Schlusspunkt | – |
| `static List<List<double[]>> offset(double[] center, double d, boolean closed)` | Berechnet die Parallelkurve. | `center`: Mittellinie `x0, y0, …`<br>`d`: vorzeichenbehafteter Normalabstand<br>`closed`: `true` für eine geschlossene Schleife | zusammenhängende Streckenzüge; geschlossene enden auf ihrem Startpunkt | – |
| `static double distance(double[] p, List<double[]> line)` | Kleinster Abstand eines Punktes zu einem Streckenzug. | `p`: Punkt `{x, y}`<br>`line`: Streckenzug | Abstand | – |

## `OpenTypeFontBuilder`

```text
final class OpenTypeFontBuilder
```

Deterministischer Schreiber für TrueType-Schriften mit `glyf`-Umrissen und optionalen `GDEF`/`GSUB`/`GPOS`-Tabellen. Dient als prozedurale Testfont-Quelle (kein Font-Download nötig) für Shaping (`#2622`), MSDF (`#2625`) und Subsetting (`#2626`). `assemble(Map)` wird zusätzlich vom `FontSubsetterService` genutzt, um Tabellen zu einer gültigen `sfnt`-Datei mit Prüfsummen zusammenzufügen. Zeitstempel in `head` sind 0, damit identische Eingaben bitidentische Dateien ergeben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OpenTypeFontBuilder(String familyName, int unitsPerEm, int ascender, int descender)` | Erzeugt einen Builder; Glyphe 0 (`.notdef`) wird als Rechteckrahmen angelegt. | `familyName`: Familienname für die `name`-Tabelle<br>`unitsPerEm`: Einheiten pro Em (16–16384)<br>`ascender`: Ascender in Font-Einheiten<br>`descender`: Descender in Font-Einheiten (negativ) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addGlyph(String name, int advanceWidth, List<OpenTypeFontFile.Contour> contours)` | Fügt eine Glyphe hinzu. | `name`: Glyphname (nur informativ)<br>`advanceWidth`: Vorschubbreite<br>`contours`: Konturen (leer für Leerglyphen) | neue Glyph-ID | – |
| `OpenTypeFontBuilder mapCodepoint(int codepoint, int glyphId)` | Ordnet einem Codepoint eine Glyphe zu. | `codepoint`: Unicode-Codepoint<br>`glyphId`: Glyph-ID | dieser Builder | – |
| `OpenTypeFontBuilder markGlyph(int glyphId)` | Markiert eine Glyphe in `GDEF` als Mark (Klasse 3). | `glyphId`: Glyph-ID | dieser Builder | – |
| `OpenTypeFontBuilder addSingleSubstitution(String script, String feature, int from, int to)` | Fügt eine Single-Substitution (GSUB 1) zum Lookup von Skript/Feature hinzu. | `script`: Skript-Tag<br>`feature`: Feature-Tag<br>`from`: Eingabeglyphe<br>`to`: Ersatzglyphe | dieser Builder | – |
| `OpenTypeFontBuilder addLigature(String script, String feature, int ligature, int... components)` | Fügt eine Ligatur (GSUB 4) hinzu; längere Ligaturen werden vor kürzeren geprüft. | `script`: Skript-Tag<br>`feature`: Feature-Tag<br>`ligature`: Ergebnisglyphe<br>`components`: Komponenten (mindestens zwei) | dieser Builder | – |
| `OpenTypeFontBuilder addPairAdjustment(String script, String feature, int left, int right, int xAdvance)` | Fügt eine Paar-Anpassung (GPOS 2, Format 1, XAdvance der ersten Glyphe) hinzu. | `script`: Skript-Tag<br>`feature`: Feature-Tag (typisch `kern`)<br>`left`: erste Glyphe<br>`right`: zweite Glyphe<br>`xAdvance`: Anpassung in Font-Einheiten | dieser Builder | – |
| `OpenTypeFontBuilder addMarkToBase(String script, String feature, int base, OpenTypeFontFile.Anchor baseAnchor, int mark, OpenTypeFontFile.Anchor markAnchor)` | Fügt eine Mark-to-Base-Verankerung (GPOS 4, eine Mark-Klasse) hinzu. | `script`: Skript-Tag<br>`feature`: Feature-Tag (typisch `mark`, `abvm`, `blwm`)<br>`base`: Basisglyphe<br>`baseAnchor`: Anker an der Basis<br>`mark`: Markglyphe<br>`markAnchor`: Anker an der Mark | dieser Builder | – |
| `int glyphCount()` | Liefert die aktuelle Glyphenanzahl. | – | Anzahl Glyphen | – |
| `static OpenTypeFontFile.Contour rectangle(int x0, int y0, int x1, int y1)` | Erzeugt eine gefüllte rechteckige Kontur; die Punkte laufen wie bei TrueType-Außenkonturen im Uhrzeigersinn (y nach oben). | `x0`: linke Kante<br>`y0`: untere Kante<br>`x1`: rechte Kante<br>`y1`: obere Kante | Kontur | – |
| `static OpenTypeFontFile.Contour ellipse(int cx, int cy, int rx, int ry)` | Erzeugt eine geschlossene quadratische Kreis-/Ellipsenkontur aus acht Segmenten (im Uhrzeigersinn). | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`rx`: Radius x<br>`ry`: Radius y | Kontur | – |
| `OpenTypeFontBuilder setVerticalMetrics(int glyphId, int advanceHeight, int topSideBearing)` | Setzt vertikale Metriken einer Glyphe (`vmtx`); die Tabellen `vhea`/`vmtx` werden dann mit `ascender - descender` als Standardvorschub für alle übrigen Glyphen geschrieben. | `glyphId`: Glyph-ID<br>`advanceHeight`: vertikaler Vorschub in Font-Einheiten<br>`topSideBearing`: oberer Seitenabstand in Font-Einheiten | dieser Builder | – |
| `OpenTypeFontBuilder setVertOriginY(int glyphId, int originY)` | Setzt den vertikalen Ursprung einer Glyphe (`VORG`); nicht gesetzte Glyphen erhalten den Ascender. | `glyphId`: Glyph-ID<br>`originY`: y-Koordinate des vertikalen Ursprungs (y nach oben) in Font-Einheiten | dieser Builder | – |
| `byte[] build()` | Serialisiert die Schrift. | – | TrueType-Datei | – |
| `static byte[] headTable(int unitsPerEm, int xMin, int yMin, int xMax, int yMax, int indexToLocFormat)` | Erzeugt eine `head`-Tabelle (54 Byte) mit Zeitstempeln 0 und leerer Prüfsummenanpassung. | `unitsPerEm`: Einheiten pro Em<br>`xMin`: globale Box<br>`yMin`: globale Box<br>`xMax`: globale Box<br>`yMax`: globale Box<br>`indexToLocFormat`: 0 = kurze, 1 = lange `loca`-Offsets | Tabellenbytes | – |
| `static byte[] cmapTable(SortedMap<Integer, Integer> mapping)` | Erzeugt eine `cmap`-Tabelle mit Format 4 (BMP, sofern es in 64 KiB passt) und Format 12. | `mapping`: Codepoint → Glyph-ID | Tabellenbytes | – |
| `static byte[] postTable()` | Erzeugt eine `post`-Tabelle Version 3.0 (ohne Glyphnamen). | – | Tabellenbytes | – |
| `static byte[] assemble(Map<String, byte[]> tables)` | Fügt Tabellen zu einer `sfnt`-Datei zusammen (Tags sortiert, 4-Byte-Ausrichtung, Prüfsummen, `head.checkSumAdjustment`). | `tables`: Tabellen nach Tag | Schriftdatei | – |
| `static long checksum(byte[] bytes)` | Berechnet die OpenType-Tabellenprüfsumme (Summe der Big-Endian-`uint32`, auf 4 Byte aufgefüllt). | `bytes`: Daten | Prüfsumme (32 Bit, vorzeichenlos) | – |

## `OpenTypeFontFile`

```text
final class OpenTypeFontFile
```

Reiner Java-Parser für TrueType-/OpenType-Schriften (`sfnt`) als Grundlage der Shaping-Referenz (`#2622`), der MSDF-Pipeline (`#2625`) und des Font-Subsettings (`#2626`). Unterstützt: Tabellenverzeichnis, `head`/`hhea`/`maxp`/`hmtx`, `cmap` (Formate 4 und 12), `loca`/`glyf` (einfache und zusammengesetzte Glyphen), `GDEF`-Glyphklassen, `GSUB`-Lookups 1 (Single) und 4 (Ligatur), `GPOS`-Lookups 2 (Paar-Anpassung, Formate 1 und 2), 4 (Mark-to-Base) und 6 (Mark-to-Mark) inklusive Extension-Lookups sowie die Legacy-`kern`-Tabelle (Format 0). Kontextuelle Lookups (5/6/8) werden als `UnsupportedLookup` erkannt, aber nicht angewendet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLYPH_CLASS_BASE` | `int` | `1` | GDEF-Glyphklasse „Basis“. |
| `GLYPH_CLASS_LIGATURE` | `int` | `2` | GDEF-Glyphklasse „Ligatur“. |
| `GLYPH_CLASS_MARK` | `int` | `3` | GDEF-Glyphklasse „Mark“. |
| `LOOKUP_FLAG_IGNORE_MARKS` | `int` | `8` | Lookup-Flag `IgnoreMarks`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OpenTypeFontFile parse(byte[] fontBytes)` | Parst eine TrueType-/OpenType-Schrift. | `fontBytes`: Schriftdatei | geparste Schrift | `IllegalArgumentException`: bei ungültigen oder nicht unterstützten Daten (z. B. CFF ohne `glyf`) |
| `static long pairKey(int left, int right)` | Bildet den Schlüssel einer Glyph-Paar-Tabelle. | `left`: erste Glyphe<br>`right`: zweite Glyphe | Schlüssel `(left << 32) \| right` | – |
| `boolean hasTable(String tag)` | Gibt an, ob eine Tabelle vorhanden ist. | `tag`: Tabellen-Tag | `true`, wenn vorhanden | – |
| `List<String> tableTags()` | Liefert alle Tabellen-Tags in Dateireihenfolge. | – | Tabellen-Tags | – |
| `byte[] tableBytes(String tag)` | Liefert eine Kopie der Rohdaten einer Tabelle. | `tag`: Tabellen-Tag | Tabellenbytes | `IllegalArgumentException`: wenn die Tabelle fehlt |
| `int unitsPerEm()` | Liefert die Einheiten pro Em. | – | `unitsPerEm` | – |
| `int numGlyphs()` | Liefert die Glyphenanzahl. | – | Anzahl Glyphen | – |
| `boolean hasVerticalMetrics()` | Gibt an, ob die Schrift vertikale Metriken (`vhea` und `vmtx`) enthält. | – | `true`, wenn `verticalAdvance(int)` aus `vmtx` gelesen wird | – |
| `int verticalAdvance(int glyphId)` | Liefert den vertikalen Vorschub (`advanceHeight`) einer Glyphe; ohne `vmtx` gilt laut OpenType-Spezifikation `ascender - descender`. | `glyphId`: Glyph-ID | Vorschub in Font-Einheiten | – |
| `int verticalOriginY(int glyphId)` | Liefert die y-Koordinate des vertikalen Ursprungs einer Glyphe (Abstand der Oberkante der Glyphzelle von der Grundlinie, y nach oben). Reihenfolge: `VORG`-Eintrag, `VORG`-Standardwert, sonst `topSideBearing + yMax` bei vorhandenem `vmtx`, sonst der Ascender. | `glyphId`: Glyph-ID | vertikaler Ursprung in Font-Einheiten | – |
| `int ascender()` | Liefert den typografischen Ascender (`hhea`). | – | Ascender in Font-Einheiten | – |
| `int descender()` | Liefert den typografischen Descender (`hhea`). | – | Descender in Font-Einheiten (negativ) | – |
| `int glyphForCodepoint(int codepoint)` | Liefert die Glyphe für einen Codepoint oder 0 (`.notdef`). | `codepoint`: Unicode-Codepoint | Glyph-ID | – |
| `SortedMap<Integer, Integer> cmapEntries()` | Liefert die vollständige Codepoint→Glyph-Abbildung. | – | unveränderliche, sortierte Abbildung | – |
| `int advanceWidth(int glyphId)` | Liefert die Vorschubbreite einer Glyphe. | `glyphId`: Glyph-ID | Vorschub in Font-Einheiten | – |
| `int leftSideBearing(int glyphId)` | Liefert die linke Seitenpeilung einer Glyphe. | `glyphId`: Glyph-ID | LSB in Font-Einheiten | – |
| `int glyphClass(int glyphId)` | Liefert die GDEF-Glyphklasse (0 = unklassifiziert). | `glyphId`: Glyph-ID | Glyphklasse | – |
| `boolean isMark(int glyphId)` | Gibt an, ob die Glyphe laut GDEF eine Mark ist. | `glyphId`: Glyph-ID | `true` für Marks | – |
| `boolean hasGlyfOutlines()` | Gibt an, ob die Schrift Glyphumrisse im `glyf`-Format enthält. | – | `true` bei `glyf`/`loca` | – |
| `byte[] rawGlyphData(int glyphId)` | Liefert die rohen `glyf`-Daten einer Glyphe (leer bei Glyphen ohne Umriss). | `glyphId`: Glyph-ID | Glyphdaten | – |
| `List<Integer> compositeComponents(int glyphId)` | Liefert die direkten Komponenten einer zusammengesetzten Glyphe (leer für einfache Glyphen). | `glyphId`: Glyph-ID | Komponenten-Glyph-IDs | – |
| `OpenTypeFontFile.GlyphOutline outline(int glyphId)` | Liefert den aufgelösten Umriss einer Glyphe (Komponenten werden mit ihrem Offset/Skalierung eingesetzt). | `glyphId`: Glyph-ID | Umriss, leer bei Glyphen ohne Konturen | – |
| `int[] lookupIndices(boolean gsubTable, List<String> scriptTags, String featureTag)` | Liefert die Lookup-Indizes eines Features für das erste vorhandene Skript der Kandidatenliste. Fällt auf `DFLT` und danach `latn` zurück. | `gsubTable`: `true` für GSUB, `false` für GPOS<br>`scriptTags`: Skript-Tags in Präferenzreihenfolge (z. B. `dev2`, `deva`)<br>`featureTag`: Feature-Tag (z. B. `liga`) | Lookup-Indizes in aufsteigender Reihenfolge | – |
| `List<OpenTypeFontFile.Lookup> gsubLookups()` | Liefert alle GSUB-Lookups in Lookup-Listen-Reihenfolge. | – | GSUB-Lookups | – |
| `List<OpenTypeFontFile.Lookup> gposLookups()` | Liefert alle GPOS-Lookups in Lookup-Listen-Reihenfolge. | – | GPOS-Lookups | – |
| `Set<String> scriptTags(boolean gsubTable)` | Liefert die Skript-Tags der GSUB- bzw. GPOS-Skriptliste. | `gsubTable`: `true` für GSUB | Skript-Tags | – |
| `int legacyKerning(int left, int right)` | Liefert die Kerning-Anpassung der Legacy-`kern`-Tabelle. | `left`: erste Glyphe<br>`right`: zweite Glyphe | Anpassung in Font-Einheiten (0, wenn nicht vorhanden) | – |

## `OpenTypeFontFile.Anchor`

```text
static final record OpenTypeFontFile.Anchor
```

OpenType-Anker (Format 1, Font-Einheiten).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | x-Koordinate |
| `y` | `int` | y-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Anchor(int x, int y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `OpenTypeFontFile.ClassPairSet`

```text
static final record OpenTypeFontFile.ClassPairSet
```

Klassenbasierte Paar-Anpassung (GPOS 2, Format 2).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `coverage` | `Set<Integer>` | abgedeckte erste Glyphen |
| `classDef1` | `Map<Integer, Integer>` | Klassen der ersten Glyphe |
| `classDef2` | `Map<Integer, Integer>` | Klassen der zweiten Glyphe |
| `xAdvance` | `int[][]` | XAdvance-Werte `[class1][class2]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClassPairSet(Set<Integer> coverage, Map<Integer, Integer> classDef1, Map<Integer, Integer> classDef2, int[][] xAdvance)` | Kopiert die Klassentabellen. | `coverage`: abgedeckte erste Glyphen<br>`classDef1`: Klassen der ersten Glyphe<br>`classDef2`: Klassen der zweiten Glyphe<br>`xAdvance`: XAdvance-Werte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<Integer> coverage()` | – | – | – | – |
| `Map<Integer, Integer> classDef1()` | – | – | – | – |
| `Map<Integer, Integer> classDef2()` | – | – | – | – |
| `int[][] xAdvance()` | – | – | – | – |

## `OpenTypeFontFile.Contour`

```text
static final record OpenTypeFontFile.Contour
```

Einzelne Kontur in Font-Einheiten (TrueType-Quadratik: Off-Curve-Punkte sind Bézier-Kontrollpunkte).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int[]` | x-Koordinaten |
| `y` | `int[]` | y-Koordinaten |
| `onCurve` | `boolean[]` | `true`, wenn der Punkt auf der Kurve liegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Contour(int[] x, int[] y, boolean[] onCurve)` | Validiert und kopiert die Punktfelder. | `x`: x-Koordinaten<br>`y`: y-Koordinaten<br>`onCurve`: On-Curve-Flags | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Liefert die Punktanzahl. | – | Anzahl Punkte | – |
| `int[] x()` | Liefert eine Kopie der x-Koordinaten. | – | x-Koordinaten | – |
| `int[] y()` | Liefert eine Kopie der y-Koordinaten. | – | y-Koordinaten | – |
| `boolean[] onCurve()` | Liefert eine Kopie der On-Curve-Flags. | – | On-Curve-Flags | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `OpenTypeFontFile.GlyphOutline`

```text
static final record OpenTypeFontFile.GlyphOutline
```

Glyphenumriss (bereits aufgelöste Komponenten bei zusammengesetzten Glyphen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `contours` | `List<OpenTypeFontFile.Contour>` | Konturen |
| `xMin` | `int` | minimale x-Koordinate |
| `yMin` | `int` | minimale y-Koordinate |
| `xMax` | `int` | maximale x-Koordinate |
| `yMax` | `int` | maximale y-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphOutline(List<OpenTypeFontFile.Contour> contours, int xMin, int yMin, int xMax, int yMax)` | Kopiert die Konturliste. | `contours`: Konturen<br>`xMin`: minimale x-Koordinate<br>`yMin`: minimale y-Koordinate<br>`xMax`: maximale x-Koordinate<br>`yMax`: maximale y-Koordinate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OpenTypeFontFile.GlyphOutline empty()` | Liefert einen leeren Umriss (z. B. Leerzeichen). | – | leerer Umriss | – |
| `boolean isEmpty()` | Gibt an, ob der Umriss keine Konturen hat. | – | `true` bei leerem Umriss | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<OpenTypeFontFile.Contour> contours()` | – | – | – | – |
| `int xMin()` | – | – | – | – |
| `int yMin()` | – | – | – | – |
| `int xMax()` | – | – | – | – |
| `int yMax()` | – | – | – | – |

## `OpenTypeFontFile.Ligature`

```text
static final record OpenTypeFontFile.Ligature
```

Ligaturregel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ligatureGlyph` | `int` | Ergebnisglyph |
| `components` | `List<Integer>` | vollständige Komponentenfolge inklusive erster Komponente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ligature(int ligatureGlyph, List<Integer> components)` | Kopiert die Komponentenliste. | `ligatureGlyph`: Ergebnisglyph<br>`components`: Komponenten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int ligatureGlyph()` | – | – | – | – |
| `List<Integer> components()` | – | – | – | – |

## `OpenTypeFontFile.LigatureSubstLookup`

```text
static final record OpenTypeFontFile.LigatureSubstLookup implements OpenTypeFontFile.Lookup
```

GSUB-Lookup-Typ 4 (Ligature Substitution).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `int` | Lookup-Flags |
| `byFirst` | `Map<Integer, List<OpenTypeFontFile.Ligature>>` | Ligaturen je erster Komponente in Prioritätsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LigatureSubstLookup(int flag, Map<Integer, List<OpenTypeFontFile.Ligature>> byFirst)` | Kopiert die Ligaturtabelle. | `flag`: Lookup-Flags<br>`byFirst`: Ligaturen je erster Komponente | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int flag()` | – | – | – | – |
| `Map<Integer, List<OpenTypeFontFile.Ligature>> byFirst()` | – | – | – | – |

## `OpenTypeFontFile.Lookup`

```text
static sealed interface OpenTypeFontFile.Lookup
```

Geparster GSUB-/GPOS-Lookup.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int type()` | Liefert den OpenType-Lookup-Typ (nach Auflösung von Extension-Lookups). | – | Lookup-Typ | – |
| `int flag()` | Liefert die Lookup-Flags. | – | Lookup-Flags | – |

## `OpenTypeFontFile.MarkAttachmentLookup`

```text
static final record OpenTypeFontFile.MarkAttachmentLookup implements OpenTypeFontFile.Lookup
```

GPOS-Lookup-Typ 4 (Mark-to-Base) bzw. 6 (Mark-to-Mark).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `int` | 4 oder 6 |
| `flag` | `int` | Lookup-Flags |
| `marks` | `Map<Integer, OpenTypeFontFile.MarkRecord>` | Mark-Glyphen mit Klasse und Anker |
| `bases` | `Map<Integer, List<OpenTypeFontFile.Anchor>>` | Basis- bzw. Ziel-Mark-Glyphen mit Ankern je Mark-Klasse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MarkAttachmentLookup(int type, int flag, Map<Integer, OpenTypeFontFile.MarkRecord> marks, Map<Integer, List<OpenTypeFontFile.Anchor>> bases)` | Kopiert die Tabellen. | `type`: 4 oder 6<br>`flag`: Lookup-Flags<br>`marks`: Mark-Einträge<br>`bases`: Basis-Einträge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int type()` | – | – | – | – |
| `int flag()` | – | – | – | – |
| `Map<Integer, OpenTypeFontFile.MarkRecord> marks()` | – | – | – | – |
| `Map<Integer, List<OpenTypeFontFile.Anchor>> bases()` | – | – | – | – |

## `OpenTypeFontFile.MarkRecord`

```text
static final record OpenTypeFontFile.MarkRecord
```

Mark-Eintrag eines Mark-Attachment-Lookups.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `markClass` | `int` | Mark-Klasse |
| `anchor` | `OpenTypeFontFile.Anchor` | Mark-Anker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MarkRecord(int markClass, OpenTypeFontFile.Anchor anchor)` | – | `markClass`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int markClass()` | – | – | – | – |
| `OpenTypeFontFile.Anchor anchor()` | – | – | – | – |

## `OpenTypeFontFile.PairPosLookup`

```text
static final record OpenTypeFontFile.PairPosLookup implements OpenTypeFontFile.Lookup
```

GPOS-Lookup-Typ 2 (Pair Adjustment); ausgewertet wird `XAdvance` des ersten Glyphs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `int` | Lookup-Flags |
| `pairs` | `Map<Long, Integer>` | Paarwerte (Schlüssel `(left << 32) \| right`) |
| `classPairs` | `List<OpenTypeFontFile.ClassPairSet>` | klassenbasierte Teiltabellen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PairPosLookup(int flag, Map<Long, Integer> pairs, List<OpenTypeFontFile.ClassPairSet> classPairs)` | Kopiert die Tabellen. | `flag`: Lookup-Flags<br>`pairs`: Paarwerte<br>`classPairs`: klassenbasierte Teiltabellen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int type()` | – | – | – | – |
| `Integer adjustment(int left, int right)` | Liefert die XAdvance-Anpassung für ein Paar oder `null`, wenn das Paar nicht abgedeckt ist. | `left`: erste Glyphe<br>`right`: zweite Glyphe | Anpassung in Font-Einheiten oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int flag()` | – | – | – | – |
| `Map<Long, Integer> pairs()` | – | – | – | – |
| `List<OpenTypeFontFile.ClassPairSet> classPairs()` | – | – | – | – |

## `OpenTypeFontFile.SingleSubstLookup`

```text
static final record OpenTypeFontFile.SingleSubstLookup implements OpenTypeFontFile.Lookup
```

GSUB-Lookup-Typ 1 (Single Substitution).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `int` | Lookup-Flags |
| `mapping` | `Map<Integer, Integer>` | Glyph → Ersatzglyph |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SingleSubstLookup(int flag, Map<Integer, Integer> mapping)` | Kopiert die Abbildung. | `flag`: Lookup-Flags<br>`mapping`: Glyph → Ersatzglyph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int flag()` | – | – | – | – |
| `Map<Integer, Integer> mapping()` | – | – | – | – |

## `OpenTypeFontFile.UnsupportedLookup`

```text
static final record OpenTypeFontFile.UnsupportedLookup implements OpenTypeFontFile.Lookup
```

Erkannter, aber von der Referenz nicht angewendeter Lookup (z. B. kontextuelle Lookups).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `int` | Lookup-Typ |
| `flag` | `int` | Lookup-Flags |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnsupportedLookup(int type, int flag)` | – | `type`<br>`flag` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int type()` | – | – | – | – |
| `int flag()` | – | – | – | – |

## `OpenTypeShaper`

```text
final class OpenTypeShaper implements TextShaper
```

Reine-Java-Referenzimplementierung von `TextShaper` auf Basis von `OpenTypeFontFile` (`#2622`). Bildet die HarfBuzz-Pipeline für die Grundfälle nach: • Cluster-Bildung „monotone graphemes“: kombinierende Zeichen und ZWJ/ZWNJ übernehmen den Cluster des vorherigen Zeichens; Ligaturen verschmelzen Cluster auf das Minimum. • Latein/Standard: GSUB `ccmp`, `locl`, `rlig`, `liga`, `clig`, `calt`; GPOS `kern` (sonst Legacy-`kern`-Tabelle), `mark`, `mkmk`. • Arabisch: Joining-Analyse (Joining-Typen D/R/C/T/U) → `isol`/`init`/`medi`/`fina` je Glyphe, danach `rlig`, `calt`, `liga`; Ausgabe in visueller (RTL-)Reihenfolge. • Devanagari (`dev2`): Silbensegmentierung, Reph-Erkennung (`rphf`), Halbformen (`half`), `akhn`/`pres`/`abvs`/`blws`/`psts`, Vorziehen der Prä-Basis-Matra U+093F, Reph-Endstellung hinter den Konsonanten, Cluster-Verschmelzung je Silbe. • Mark-Positionierung (GPOS 4/6) mit GDEF-Mark-Klassen; Marks erhalten Vorschub 0. Nicht abgedeckt (bewusst vereinfacht): kontextuelle Lookups (GSUB 5/6/8, GPOS 7/8), Multiple-/Alternate- Substitution, Cursive-Attachment, Thai/Khmer/Myanmar-Shaper, vertikales Layout und Varianten-Fonts.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OpenTypeShaper(OpenTypeFontFile font)` | Erzeugt einen Referenz-Shaper für eine Schrift. | `font`: geparste Schrift | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `static String detectScript(String text)` | Ermittelt das OpenType-Skript-Tag anhand des ersten Zeichens mit eindeutigem Skript. | `text`: Eingabetext | `arab`, `dev2`, `hebr` oder `latn` | – |
| `TextShaper.ShapedRun shape(String text, String script, TextShaper.Direction direction)` | – | `text`<br>`script`<br>`direction` | – | – |
| `TextShaper.ShapedRun shape(String text, String script, TextShaper.Direction direction, FontFeatureSet features)` | – | `text`<br>`script`<br>`direction`<br>`features` | – | – |

## `OrcaCrowd2D`

```text
final class OrcaCrowd2D
```

Reziproke Hindernisvermeidung nach ORCA (`#1138`): Jeder Nachbar erzeugt eine Halbebene im Geschwindigkeitsraum, ein inkrementelles lineares Programm wählt die Geschwindigkeit nahe der Wunschrichtung, bei Unerfüllbarkeit mit minimaler Verletzung. Alle neuen Geschwindigkeiten entstehen aus demselben Stand, danach bewegen sich alle Agenten. Eine Seitenvorliebe und eine deterministische Mikrostörung brechen Symmetrie-Blockaden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OrcaCrowd2D(double radius, double maxSpeed, double timeHorizon)` | Erzeugt eine leere Menge. | `radius`: Agentenradius (für die Planung intern um 5 % vergrößert)<br>`maxSpeed`: Höchstgeschwindigkeit<br>`timeHorizon`: Vorausschau in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OrcaCrowd2D.Agent add(double x, double y, double goalX, double goalY)` | Fügt einen ruhenden Agenten hinzu. | `x`: Start X<br>`y`: Start Y<br>`goalX`: Ziel X<br>`goalY`: Ziel Y | Agent | – |
| `void step(double dt)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in Sekunden | – | – |

## `OrcaCrowd2D.Agent`

```text
static final class OrcaCrowd2D.Agent
```

Agent mit Kreisform.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double x()` | Position X. | – | X | – |
| `double y()` | Position Y. | – | Y | – |

## `OrientToPath`

```text
final class OrientToPath
```

Orient-to-Path und Frenet-Tangent-Ausrichtung für Spline-Mover (`#1049`). Aus Position und Ableitung eines `CentripetalSpline2D` wird der Tangentenwinkel `atan2(y', x')` bestimmt, um `angleOffsetDeg` versetzt und optional weich nachgeführt. Der ausgegebene Winkel ist entfaltet (kontinuierlich, ohne Sprung an der `±180°`-Nahtstelle): die Differenz zum Ziel wird stets auf den kürzesten Weg (`-180°..180°`) reduziert. Zusätzlich liefert `Pose#normalizedDeg()` den Winkel in `[0, 360)`. Das Banking (Rollwinkel) folgt der Krümmung der Kurve (Frenet-Normale): `bank = clamp(bankFactor * Krümmung)`. Instanzen halten den zuletzt ausgegebenen Winkel und sind nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OrientToPath(CentripetalSpline2D spline, double angleOffsetDeg, double bankFactor, double maxBankDeg, double smoothingSeconds)` | Erzeugt einen Orientierer. | `spline`: Pfad<br>`angleOffsetDeg`: konstanter Winkelversatz (z. B. `-90`, wenn das Sprite nach oben zeigt)<br>`bankFactor`: Grad Rollwinkel je `1/Längeneinheit` Krümmung (0 = kein Banking)<br>`maxBankDeg`: Betragsgrenze des Banking in Grad<br>`smoothingSeconds`: Zeitkonstante der Winkelglättung (`0` = exakt der Tangente folgen) | `IllegalArgumentException`: bei negativen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OrientToPath.ClosedPath closedLoop(double[] points)` | Baut aus geschlossenen Stützpunkten (ohne Wiederholung des ersten Punkts) eine periodische Kurve, deren Tangente an der Nahtstelle stetig ist. | `points`: verschränkte Punkte `x0, y0, …` (mindestens drei) | geschlossener Pfad | `IllegalArgumentException`: bei weniger als drei Punkten |
| `void reset()` | Setzt die Winkelhistorie zurück; der nächste Aufruf springt auf die Tangente. | – | – | – |
| `OrientToPath.Pose update(double u, double dt)` | Bestimmt die Pose bei Parameter `u` und führt den Winkel um `dt` nach. | `u`: Kurvenparameter (außerhalb des Definitionsbereichs wird begrenzt)<br>`dt`: Zeitschritt in Sekunden (nicht negativ) | Pose mit entfaltetem Winkel | – |
| `double tangentAngleDeg(double u)` | Liefert den ungeglätteten Tangentenwinkel der Kurve. | `u`: Kurvenparameter | `atan2(y', x')` in Grad im Bereich `(-180, 180]` | – |
| `static double shortestDelta(double deltaDeg)` | Reduziert eine Winkeldifferenz auf den kürzesten Weg. | `deltaDeg`: beliebige Differenz in Grad | äquivalente Differenz in `[-180, 180]` | – |

## `OrientToPath.ClosedPath`

```text
static final record OrientToPath.ClosedPath
```

Geschlossene Kurve mit periodischem Parameterbereich `[uStart, uEnd)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `spline` | `CentripetalSpline2D` | Spline mit Wrap-Stützpunkten an beiden Enden |
| `uStart` | `double` | Parameter des ersten Originalpunkts |
| `uEnd` | `double` | Parameter, an dem sich die Kurve schließt (entspricht `uStart`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClosedPath(CentripetalSpline2D spline, double uStart, double uEnd)` | – | `spline`<br>`uStart`<br>`uEnd` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double period()` | Liefert die Periodenlänge im Parameterraum. | – | `uEnd - uStart` | – |
| `double wrap(double u)` | Faltet einen beliebigen Parameter in den Bereich `[uStart, uEnd)`. | `u`: beliebiger Parameter | gefalteter Parameter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CentripetalSpline2D spline()` | – | – | – | – |
| `double uStart()` | – | – | – | – |
| `double uEnd()` | – | – | – | – |

## `OrientToPath.Pose`

```text
static final record OrientToPath.Pose
```

Pose eines Movers auf dem Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Position x |
| `y` | `double` | Position y |
| `angleDeg` | `double` | entfalteter, kontinuierlicher Winkel in Grad (`0°` = +x, gegen den Uhrzeigersinn) |
| `normalizedDeg` | `double` | Winkel in `[0, 360)` |
| `bankDeg` | `double` | Banking-Rollwinkel in Grad (positiv = Linkskurve) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pose(double x, double y, double angleDeg, double normalizedDeg, double bankDeg)` | – | `x`<br>`y`<br>`angleDeg`<br>`normalizedDeg`<br>`bankDeg` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double angleDeg()` | – | – | – | – |
| `double normalizedDeg()` | – | – | – | – |
| `double bankDeg()` | – | – | – | – |

## `OutlineRasterizer`

```text
final class OutlineRasterizer
```

Reiner Java-Rasterisierer für TrueType-Umrisse (`#2651`): glättet quadratische Konturen und berechnet die exakte Flächenabdeckung je Pixel per vorzeichenbehafteter Akkumulation (Nonzero-Näherung für überlappungsfreie Konturen). Dient zum Zeichnen von `COLR`-Schichten und von Maskenglyphen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] coverage(OpenTypeFontFile.GlyphOutline outline, double scale, int width, int height, double tx, double ty)` | Berechnet die Abdeckung (0..1) eines Umrisses. Pixel `(px, py)` liegt bei `x = (px - tx) / scale` und `y = (ty - py) / scale` in Font-Einheiten; die Bitmap-Y-Achse zeigt also nach unten, `ty` ist die Grundlinie in Pixelzeilen. | `outline`: Umriss in Font-Einheiten<br>`scale`: Pixel je Font-Einheit<br>`width`: Bitmap-Breite<br>`height`: Bitmap-Höhe<br>`tx`: x-Versatz des Ursprungs in Pixeln<br>`ty`: y-Position der Grundlinie in Pixeln (von oben) | Abdeckung, zeilenweise (`width*height` Werte) | – |

## `OverdrawHeatmapPass`

```text
final class OverdrawHeatmapPass implements AutoCloseable
```

Overdraw-Heatmap (`#1525`): Jeder Fragment-Schreibzugriff addiert 1 in ein `R16F`-Ziel (exakt bis 2048); `resolve` färbt die Zahl von Blau (1) über Cyan nach Weiß (`scaleMax`), 0 bleibt schwarz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COUNT_FRAGMENT_GLSL` | `String` | `"#version 330 core out vec4 fragColor; void main() { fragColor = vec4(1.0, 0.0, 0.0, 0.0); } "` | Fragment-Shader zum Zählen; mit beliebigem Vertex-Shader kombinierbar. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OverdrawHeatmapPass(int width, int height)` | Erzeugt das Zählziel (GL-Kontext erforderlich). | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin()` | Bindet und leert das Zählziel und aktiviert additives Blending. | – | – | – |
| `void countQuad(float x, float y, float w, float h)` | Zählt ein Rechteck in NDC. | `x`: links<br>`y`: unten<br>`w`: Breite<br>`h`: Höhe | – | – |
| `float[] readCounts()` | Liest die Zähler (Zeile 0 unten). | – | `width * height` Werte | – |
| `void resolve(int targetFbo, float scaleMax)` | Zeichnet die Heatmap. | `targetFbo`: Ziel-Framebuffer<br>`scaleMax`: Zählwert, der Weiß ergibt | – | – |
| `void close()` | – | – | – | – |

## `PageCurlTransition`

```text
final class PageCurlTransition implements AutoCloseable
```

3D-Page-Curl-Übergang (`#1517`): Die alte Szene wird über einen Zylinder von rechts nach links umgeschlagen und gibt die neue Szene mit Schlagschatten frei. Die Rückseite zeigt gespiegeltes Pergament (oder eine eigene Textur). Das umgeschlagene Blatt liegt `2r` über der flachen Seite, daher kein Z-Fighting. Das Ziel-FBO braucht einen Tiefenpuffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PageCurlTransition(float radius)` | Erzeugt Shader und Gitter (GL-Kontext erforderlich). | `radius`: Zylinderradius in Seitenbreiten (`0..0.5`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float foldAt(float progress, float radius)` | Faltlinie zu einem Fortschritt: 1 bei 0, `-radius` bei 1 (Seite vollständig weg). | `progress`: `0..1`<br>`radius`: Zylinderradius | Faltlinie in Seitenbreiten | – |
| `static PageCurlTransition.CurlPoint curl(float u, float fold, float radius)` | CPU-Referenz der Vertex-Verformung. | `u`: Seitenkoordinate `0..1`<br>`fold`: Faltlinie<br>`radius`: Zylinderradius | verformter Punkt | – |
| `void render(int pageTexture, int nextTexture, int backTexture, float progress)` | Zeichnet den Übergang in den aktuellen Framebuffer (ganzer Viewport). | `pageTexture`: alte Szene<br>`nextTexture`: neue Szene<br>`backTexture`: Rückseiten-Textur oder `0` für Pergament<br>`progress`: `0..1` | – | – |
| `void close()` | – | – | – | – |

## `PageCurlTransition.CurlPoint`

```text
static final record PageCurlTransition.CurlPoint
```

Verformte Lage eines Seitenpunkts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Bildschirm-x in Seitenbreiten |
| `height` | `float` | Höhe über der flachen Seite |
| `theta` | `float` | Biegewinkel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CurlPoint(float x, float height, float theta)` | – | `x`<br>`height`<br>`theta` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float theta()` | – | – | – | – |

## `PaletteDitherPass`

```text
final class PaletteDitherPass
```

Ordered-Dithering- und Farbpaletten-Quantisierer (`#1440`): quantisiert ein Bild über Bayer-8×8- oder Blue-Noise-Schwellen auf eine beliebige Palette mit 16 bis 256 Farben. Jedes Ausgabepixel ist per Konstruktion ein Eintrag der geladenen Palette (nächste Palettenfarbe zu `Pixel + (Schwelle − 0,5) · Streuung`, euklidisch in sRGB). Die Klasse enthält die CPU-Referenz (`apply`) und denselben Algorithmus als GLSL-Shader (`FRAGMENT_SHADER_GLSL`); `GlPass` führt ihn auf der GPU aus. Die Palette liegt als `256×1`-`RGBA8`-Textur ("Paletten-LUT"), die Schwellen als `64×64`-`R32F`-Textur.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_COLORS` | `int` | `16` | Kleinste zulässige Palettengröße. |
| `MAX_COLORS` | `int` | `256` | Größte zulässige Palettengröße. |
| `NOISE_SIZE` | `int` | `64` | Kantenlänge der Schwellenkarten (Bayer 8×8 wird gekachelt, Blue Noise ist 64×64). |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader: Vollbilddreieck ohne Vertexdaten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform sampler2D uPalette; uniform sampler2D uThreshold; uniform int uCount; uniform float uSpread; uniform int uThresholdSize; out vec4 fragColor; void main() { ivec2 p = ivec2(gl_FragCoord.xy); vec3 c = texelFetch(uSource, p, 0).rgb; float t = texelFetch(uThreshold, p % uThresholdSize, 0).r; c = clamp(c + (t - 0.5) * uSpread, 0.0, 1.0); vec3 best = vec3(0.0); float bestD = 1.0e30; for (int i = 0; i < uCount; i++) { vec3 q = texelFetch(uPalette, ivec2(i, 0), 0).rgb; vec3 d = c - q; float dd = d.x * d.x + d.y * d.y + d.z * d.z; if (dd < bestD) { bestD = dd; best = q; } } fragColor = vec4(best, 1.0); } "` | Fragment-Shader: geordnetes Dithering mit Suche der nächsten Palettenfarbe (exakter Palettenwert). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] bayer8x8()` | Liefert die Bayer-8×8-Schwellen (`64` Werte, Zeile für Zeile, je `(rang + 0,5) / 64`). | – | Schwellenkarte | – |
| `static float[] blueNoise64()` | Liefert die Blue-Noise-Schwellenkarte (`64 × 64` Werte, je `(rang + 0,5) / 4096`); sie wird per Void-and-Cluster einmalig deterministisch erzeugt. | – | Schwellenkarte | – |
| `static int[] apply(int[] argb, int width, int height, PaletteDitherPass.Palette palette, PaletteDitherPass.Threshold threshold, float spread)` | Quantisiert ein Bild (CPU-Referenz). | `argb`: Quellpixel `0xAARRGGBB`, Zeile für Zeile (Alpha wird ignoriert)<br>`width`: Breite<br>`height`: Höhe<br>`palette`: Zielpalette<br>`threshold`: Schwellenverfahren<br>`spread`: Streuung in sRGB-Einheiten (`0` = reine Nächste-Farbe-Quantisierung) | Ausgabepixel `0xRRGGBB`, jeder Wert ist ein Palettenwert | – |

## `PaletteDitherPass.GlPass`

```text
static final class PaletteDitherPass.GlPass implements AutoCloseable
```

GPU-Ausführung des Passes (verlangt einen aktuellen GL-Kontext). Quelle ist eine Textur mit `NEAREST`-Filter; das Ziel ist ein FBO gleicher Größe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(PaletteDitherPass.Palette palette, PaletteDitherPass.Threshold threshold, float spread)` | Legt Programm, Paletten-LUT und Schwellenkarte an. | `palette`: Zielpalette<br>`threshold`: Schwellenverfahren<br>`spread`: Streuung in sRGB-Einheiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int width, int height, int targetFbo)` | Rendert die Quelltextur quantisiert in das Ziel-FBO. | `sourceTexture`: `RGBA8`-Quelltextur (Filter `NEAREST`)<br>`width`: Breite<br>`height`: Höhe<br>`targetFbo`: Ziel-Framebuffer (RGBA8) | – | – |
| `void close()` | – | – | – | – |

## `PaletteDitherPass.Palette`

```text
static final class PaletteDitherPass.Palette
```

Geladene Farbpalette (`0xRRGGBB`, 16 bis 256 verschiedene Farben).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PaletteDitherPass.Palette of(int... rgb)` | Erzeugt eine Palette aus Farbwerten; Duplikate werden unter Beibehaltung der Reihenfolge entfernt. | `rgb`: Farben als `0xRRGGBB` | Palette | `IllegalArgumentException`: wenn nach der Duplikatbereinigung weniger als `{@value #MIN_COLORS}` oder mehr als `{@value #MAX_COLORS}` Farben bleiben |
| `static PaletteDitherPass.Palette parseHex(String text)` | Liest eine Hex-Palette: je Zeile eine Farbe als `#RRGGBB`, `RRGGBB`, `0xRRGGBB` oder `#RGB`; leere Zeilen sowie Zeilen mit `;` oder `//` am Anfang werden ignoriert (das Lospec-`.hex`-Format ist abgedeckt). | `text`: Dateiinhalt | Palette | `IllegalArgumentException`: bei ungültigen Zeilen oder falscher Farbzahl |
| `int size()` | Liefert die Farbzahl. | – | `16..256` | – |
| `int color(int index)` | Liefert eine Farbe. | `index`: Index `0..size-1` | `0xRRGGBB` | – |
| `boolean contains(int rgb)` | Prüft die Zugehörigkeit einer Farbe zur Palette. | `rgb`: `0xRRGGBB` | `true`, wenn enthalten | – |
| `float defaultSpread()` | Liefert die Standard-Streuung des Ditherings: `1 / ∛Farbzahl`, der mittlere Kanalabstand einer gleichmäßig verteilten Palette. | – | Streuung in sRGB-Einheiten | – |

## `PaletteDitherPass.Threshold`

```text
static final enum PaletteDitherPass.Threshold
```

Schwellenverfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BAYER_8X8` | Bayer-Matrix 8×8 (regelmäßiges Kreuzschraffur-Muster). |
| `BLUE_NOISE` | Blue-Noise-Schwellenkarte 64×64 (Void-and-Cluster, ohne niederfrequente Muster). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PaletteDitherPass.Threshold[] values()` | – | – | – | – |
| `static PaletteDitherPass.Threshold valueOf(String name)` | – | `name` | – | – |

## `PaletteMatchTool`

```text
final class PaletteMatchTool
```

Erzeugt aus zwei pixelgleichen Referenzbildern eine 3D-LUT per Least-Squares-Fit (`#1598`). Jede Ausgabe-Farbe ist eine trilineare Interpolation über die `size^3` Stützstellen. Die Stützwerte werden so bestimmt, dass die LUT das Quellbild möglichst nah an das Zielbild bringt. Mit einem kleinen Regularisierungsterm, der zur Identität zieht, bleiben Stützstellen ohne Abtastung neutral. Der Fit läuft über die Normalengleichung mit dem Konjugierte-Gradienten-Verfahren, ohne dichte Matrix.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PaletteMatchTool.CubeLut fit(int[] source, int[] target, int size)` | Passt eine LUT an ein Quell- und Zielbild an. | `source`: Quellbild als `ARGB`<br>`target`: Zielbild als `ARGB`, gleiche Länge wie `source`<br>`size`: Stützstellen je Achse, mindestens 2 | angepasste LUT | – |
| `static int apply(PaletteMatchTool.CubeLut lut, int argb)` | Wendet eine LUT auf einen Farbwert an. | `lut`: LUT<br>`argb`: Farbe als `ARGB` | Ergebnisfarbe als `ARGB` mit unverändertem Alpha | – |
| `static String toCube(PaletteMatchTool.CubeLut lut)` | Schreibt die LUT im Format `.cube` (Rot läuft am schnellsten). | `lut`: LUT | Textinhalt der Datei | – |
| `static double deltaE(int a, int b)` | CIE-76-Farbabstand zwischen zwei `ARGB`-Farben in CIELAB (D65). | `a`: erste Farbe<br>`b`: zweite Farbe | Delta-E nach CIE 1976 | – |

## `PaletteMatchTool.CubeLut`

```text
static final record PaletteMatchTool.CubeLut
```

Fertige 3D-LUT.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `size` | `int` | Stützstellen je Achse, mindestens 2 |
| `values` | `double[]` | Stützwerte im Bereich `[0, 1]`, Länge `3 * size^3`; Index `3 * (r + size * (g + size * b)) + c` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CubeLut(int size, double[] values)` | – | `size`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int size()` | – | – | – | – |
| `double[] values()` | – | – | – | – |

## `ParallaxHeightShadow`

```text
final class ParallaxHeightShadow
```

2D-Heightmap-Self-Shadowing (`#1453`): Von jedem Texel wird in Richtung des Punktlichts marschiert; liegt die Höhenkarte unterwegs über dem Lichtstrahl, ist der Texel verschattet. Koordinaten sind Texel (Zeile 0 = `y = 0`), Höhen `0..1` werden mit `heightScale` in Texel umgerechnet. Die optionale Höhenkarte liegt als `name_h.png` neben dem Albedo.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uHeightMap; uniform float uScale; uniform vec3 uLight; out vec4 fragColor; void main() { ivec2 size = textureSize(uHeightMap, 0); ivec2 px = ivec2(gl_FragCoord.xy); float h0 = texelFetch(uHeightMap, px, 0).r * uScale; vec2 to = uLight.xy - gl_FragCoord.xy; float dist = length(to); float visible = 1.0; for (float t = 0.5; t < dist; t += 0.5) { float ray = h0 + (uLight.z - h0) * (t / dist); if (ray > uScale) { break; } ivec2 q = ivec2(floor(gl_FragCoord.xy + to * (t / dist))); if (q.x < 0 \|\| q.y < 0 \|\| q.x >= size.x \|\| q.y >= size.y) { break; } if (texelFetch(uHeightMap, q, 0).r * uScale > ray + 1e-4) { visible = 0.0; break; } } fragColor = vec4(visible, 0.0, 0.0, 1.0); } "` | GLSL-Pendant zu `visibility`: Höhenkarte als `R32F`-Textur, Ausgabe R = 0 oder 1. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path resolveHeightMapPath(Path albedo)` | Pfad der zugehörigen Höhenkarte (`stein.png` zu `stein_h.png`). | `albedo`: Albedo-Datei | Schwesterpfad mit Suffix `_h.png` | – |
| `static Optional<HeightGrid> load(Path albedo)` | Lädt die optionale Höhenkarte zu einem Albedo. | `albedo`: Albedo-Datei | Höhenkarte (Zeile 0 = oberste Bildzeile) oder leer, wenn keine `_h.png` existiert | `IOException`: wenn die vorhandene Datei nicht gelesen oder dekodiert werden kann |
| `static float[] visibility(HeightGrid grid, double heightScale, double lightX, double lightY, double lightZ)` | Berechnet die Sichtbarkeit jedes Texels zum Punktlicht. | `grid`: Höhenkarte<br>`heightScale`: Höhe in Texeln beim Wert `1`<br>`lightX`: Licht x in Texeln<br>`lightY`: Licht y in Texeln<br>`lightZ`: Lichthöhe in Texeln | je Texel `1` (beleuchtet) oder `0` (verschattet) | – |

## `ParallaxOcclusionPass`

```text
final class ParallaxOcclusionPass implements AutoCloseable
```

Parallax-Occlusion-Mapping mit Selbstverschattung (`#1718`) auf einem Quad in der Ebene `z = 0`, `x, y ∈ [−1, 1]`. Die Höhenkarte (Rot, `1` = Quad-Oberfläche) wird im Tangentenraum abgetastet; Strahlen, die den UV-Bereich vor einem Treffer verlassen, werden verworfen (Silhouette). Die Fragment-Tiefe entspricht dem Trefferpunkt. Verlangt einen aktuellen GL-Kontext; Ziel mit Tiefenpuffer ist erlaubt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParallaxOcclusionPass()` | Kompiliert den Shader (verlangt einen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void draw(Matrix4f viewProj, Vector3f camera, Vector3f light, float heightScale, int albedo, int height, boolean selfShadow)` | Zeichnet das Quad in das gebundene Ziel. | `viewProj`: View-Projektion<br>`camera`: Kameraposition<br>`light`: Richtung zum Licht<br>`heightScale`: Relieftiefe in Welteinheiten (`0` = flach)<br>`albedo`: Farbtextur<br>`height`: Höhenkarte<br>`selfShadow`: Selbstverschattung | – | – |
| `void close()` | – | – | – | – |

## `ParticleEmitterNode`

```text
class ParticleEmitterNode extends SpriteNode
```

Scene-graph emitter node wrapping a `ParticleSystem` for built-in atmospheric presets (snow, rain, fireflies, sakura blossoms, sparks) with smooth fade intensity and dialogue-box collision support.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleEmitterNode(String id, ParticleEmitterNode.EffectKind effectKind, int count)` | Creates a `ParticleEmitterNode` over the default `1920x1080` stage. | `id`: node identifier (nullable)<br>`effectKind`: atmospheric effect preset (non-null)<br>`count`: target particle count (`>= 1`) | – |
| `ParticleEmitterNode(String id, ParticleEmitterNode.EffectKind effectKind, int count, float width, float height)` | Creates a `ParticleEmitterNode` with explicit emitter canvas bounds. | `id`: node identifier (nullable)<br>`effectKind`: atmospheric effect preset (non-null)<br>`count`: target particle count (`>= 1`)<br>`width`: emitter width in logical pixels (`> 0`)<br>`height`: emitter height in logical pixels (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void configureEffect(ParticleEmitterNode.EffectKind kind, int count)` | Reconfigures this node's active particle preset and particle pool size. | `kind`: effect preset (non-null)<br>`count`: particle count (`>= 1`) | – | – |
| `void setCollisionFloorY(Float floorY, boolean bounce)` | Sets collision floor Y coordinate (for example, dialogue textbox top edge) across all emitters. | `floorY`: surface Y coordinate in logical pixels, or `null` to disable<br>`bounce`: `true` to bounce slightly, `false` to melt cleanly | – | – |
| `void update(double dt)` | Advances particle physics simulation by `dt` seconds. | `dt`: frame delta in seconds | – | – |
| `ParticleSystem getParticleSystem()` | Returns the backing `ParticleSystem`. | – | backing `ParticleSystem` | – |
| `int getActiveParticleCount()` | Returns total active particles currently managed by this node. | – | active particle count | – |
| `ParticleEmitterNode.EffectKind getEffectKind()` | Returns the configured `EffectKind`. | – | configured `EffectKind` | – |
| `void setIntensity(float intensity)` | Sets emitter blend intensity in `[0.0f, 1.0f]`. | `intensity`: intensity in `[0, 1]` | – | – |
| `float getIntensity()` | Returns current emitter intensity in `[0, 1]`. | – | intensity in `[0, 1]` | – |

## `ParticleEmitterNode.EffectKind`

```text
static final enum ParticleEmitterNode.EffectKind
```

Built-in atmospheric emitter effect presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOW` | Drifting snow crystals. |
| `RAIN` | Slanted rain streaks. |
| `FIREFLIES` | Glowing ambient fireflies / motes. |
| `SAKURA` | Drifting cherry blossom petals. |
| `SPARKS` | Rising warm embers / sparks. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ParticleEmitterNode.EffectKind[] values()` | – | – | – | – |
| `static ParticleEmitterNode.EffectKind valueOf(String name)` | – | `name` | – | – |

## `ParticleSystem`

```text
final class ParticleSystem implements CustomDisplayable
```

GPU-batchable and headless-simulatable 2D particle and weather system for KAGAYAKI. Manages one or more `ParticleEmitter` instances across built-in presets (`EmitterKind#SNOW_BLOSSOM`, `EmitterKind#RAIN`, `EmitterKind#CHERRY_BLOSSOM`, `EmitterKind#SPARKS`, `EmitterKind#DUST`). Implements `CustomDisplayable` so the system can attach cleanly to the `SceneGraph#LAYER_FOREGROUND` (`Z = 100`) layer via `attachToForeground(SceneGraph)` or render directly through `RenderPipeline2D`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WIDTH` | `float` | `1920.0` | Default logical simulation canvas width in pixels. |
| `DEFAULT_HEIGHT` | `float` | `1080.0` | Default logical simulation canvas height in pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleSystem()` | Creates an empty `ParticleSystem` configured for `1920x1080`. | – | – |
| `ParticleSystem(float width, float height)` | Creates a `ParticleSystem` with explicit preferred bounds. | `width`: logical width in pixels (`> 0`)<br>`height`: logical height in pixels (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ParticleSystem.ParticleEmitter snowBlossom(int count, float speed, float windX)` | Creates a `SnowBlossom`-style gentle falling snow/blossom emitter across `1920x1080`. | `count`: number of particles (`>= 0`)<br>`speed`: nominal downward fall speed in px/s<br>`windX`: horizontal wind speed in px/s | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter snowBlossom(int count, float speed, float windX, Random random)` | Creates a `SnowBlossom`-style emitter using an explicit `Random` source. | `count`: number of particles (`>= 0`)<br>`speed`: nominal downward fall speed in px/s<br>`windX`: horizontal wind speed in px/s<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter rain(int count, float speed, float windX)` | Creates a fast directional `RAIN` streak emitter across `1920x1080`. | `count`: number of raindrops (`>= 0`)<br>`speed`: nominal downward rain speed in px/s<br>`windX`: horizontal wind velocity in px/s | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter rain(int count, float speed, float windX, Random random)` | Creates a `RAIN` emitter using an explicit `Random` source. | `count`: number of raindrops (`>= 0`)<br>`speed`: nominal downward rain speed in px/s<br>`windX`: horizontal wind velocity in px/s<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter cherryBlossoms(int count)` | Creates a `CHERRY_BLOSSOM` sakura petal emitter with tumbling rotation and gentle wind sway. | `count`: number of sakura petals (`>= 0`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter cherryBlossoms(int count, Random random)` | Creates a `CHERRY_BLOSSOM` emitter using an explicit `Random` source. | `count`: number of sakura petals (`>= 0`)<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter sparks(int count)` | Creates an upward-rising glowing `SPARKS` ember emitter across `1920x1080`. | `count`: number of sparks (`>= 0`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter sparks(int count, Random random)` | Creates a `SPARKS` emitter using an explicit `Random` source. | `count`: number of sparks (`>= 0`)<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter dust(int count)` | Creates a slow ambient floating `DUST` mote emitter across `1920x1080`. | `count`: number of dust motes (`>= 0`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter dust(int count, Random random)` | Creates a `DUST` emitter using an explicit `Random` source. | `count`: number of dust motes (`>= 0`)<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `ParticleSystem addEmitter(ParticleSystem.ParticleEmitter emitter)` | Registers an emitter with this particle system. | `emitter`: emitter to add (non-null) | `this` for fluent chaining | – |
| `boolean removeEmitter(ParticleSystem.ParticleEmitter emitter)` | Removes an emitter from this particle system. | `emitter`: emitter to remove | `true` if present and removed | – |
| `void clearEmitters()` | Removes all emitters from this particle system. | – | – | – |
| `List<ParticleSystem.ParticleEmitter> getEmitters()` | Returns unmodifiable list of registered emitters. | – | unmodifiable list of registered emitters | – |
| `int getTotalParticleCount()` | Returns total number of particles across all registered emitters. | – | total number of particles across all registered emitters | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void render(RenderPipeline2D pipeline)` | Renders all active emitters directly into `pipeline` at full opacity over `1920x1080`. | `pipeline`: active 2D rendering pipeline | – | – |
| `void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)` | – | `pipeline`<br>`bounds`<br>`alpha`<br>`colorMatrix` | – | – |
| `float getPreferredWidth()` | – | – | – | – |
| `float getPreferredHeight()` | – | – | – | – |
| `SpriteNode toSceneNode(String id)` | Wraps this `ParticleSystem` inside a `SpriteNode` configured for foreground display. | `id`: optional node ID | configured `SpriteNode` | – |
| `SpriteNode attachToForeground(SceneGraph sceneGraph)` | Attaches this `ParticleSystem` onto `SceneGraph#LAYER_FOREGROUND` (`Z = 100`). | `sceneGraph`: target scene graph (non-null) | the newly attached `SpriteNode` | – |

## `ParticleSystem.EmitterKind`

```text
static final enum ParticleSystem.EmitterKind
```

Built-in atmospheric and FX particle presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOW_BLOSSOM` | Snow Blossom option. |
| `RAIN` | Rain option. |
| `CHERRY_BLOSSOM` | Cherry Blossom option. |
| `SPARKS` | Sparks option. |
| `DUST` | Dust option. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ParticleSystem.EmitterKind[] values()` | – | – | – | – |
| `static ParticleSystem.EmitterKind valueOf(String name)` | – | `name` | – | – |
