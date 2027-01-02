# `de.swfdtf.graphics`: GlyphAtlas bis IndirectCountSubmitter.Backend

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `GlyphAtlas`

```text
final class GlyphAtlas implements AutoCloseable
```

LRU-Glyphenatlas mit festem Speicherbudget und Seiten-Defragmentierung (`#2647`). Verwaltet quadratische Atlas-Seiten (Standard 2048×2048) im Format `Format#R8` (Raster-Coverage) oder `Format#RGBA8` (MSDF/Farbe). Die Gesamtgröße aller allokierten Seiten bleibt strikt unter dem Budget (`seiten × seitenbytes < budget`); ist das Budget erschöpft, werden die am längsten ungenutzten Glyphen verdrängt (Least Recently Used). Platz wird per Shelf-Packing in Bändern vergeben; leere Bänder verschmelzen vertikal. `compact()` packt alle lebenden Glyphen höhensortiert neu und gibt leere Seiten an den `PageStorage` zurück (Aufruf bei Szenenwechseln). Die Pixel liegen zusätzlich in einem CPU-Schatten (`byte[]` je Seite), damit die Kompaktierung ohne zusätzlichen GPU-Speicher und ohne `glCopyImageSubData` (GL 4.3) auskommt. Die Klasse ist nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphAtlas(GlyphAtlas.PageStorage storage, GlyphAtlas.Format format, int pageSize, long budgetBytes)` | Erzeugt einen Atlas. | `storage`: Seitenspeicher<br>`format`: Pixelformat aller Seiten<br>`pageSize`: Kantenlänge einer Seite (z. B. 2048)<br>`budgetBytes`: Budget für alle Seiten zusammen; die Summe bleibt strikt darunter | `IllegalArgumentException`: wenn nicht einmal eine Seite strikt unter das Budget passt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GlyphAtlas.Format format()` | Liefert das Pixelformat der Seiten. | – | Format | – |
| `void setEvictionListener(LongConsumer listener)` | Registriert einen Beobachter, der bei jeder Verdrängung den Schlüssel erhält. | `listener`: Beobachter | – | – |
| `GlyphAtlas.GlyphRegion put(long key, int width, int height, byte[] pixels)` | Fügt eine Glyphe ein oder ersetzt sie; verdrängt bei Bedarf die am längsten ungenutzten Glyphen. | `key`: Glyphen-Schlüssel (frei wählbar, z. B. Font/Codepoint/Größe)<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`pixels`: zeilenweise Pixel (`width*height*bytesPerPixel` Bytes) | Atlas-Position | `IllegalArgumentException`: wenn die Glyphe größer als eine Seite ist oder die Pixelmenge nicht passt |
| `GlyphAtlas.GlyphRegion get(long key)` | Sucht eine Glyphe und markiert sie als zuletzt benutzt. | `key`: Glyphen-Schlüssel | Position oder `null`, wenn nicht (mehr) vorhanden | – |
| `boolean contains(long key)` | Prüft die Existenz einer Glyphe, ohne die LRU-Reihenfolge zu ändern. | `key`: Glyphen-Schlüssel | `true`, wenn vorhanden | – |
| `byte[] readPixels(long key)` | Liest die gespeicherten Pixel einer Glyphe (aus dem CPU-Schatten); ändert die LRU-Reihenfolge nicht. | `key`: Glyphen-Schlüssel | Pixelkopie oder `null` | – |
| `boolean remove(long key)` | Entfernt eine Glyphe und gibt ihren Platz frei. | `key`: Glyphen-Schlüssel | `true`, wenn sie vorhanden war | – |
| `GlyphAtlas.CompactionResult compact()` | Packt alle lebenden Glyphen neu (höhensortiert, ohne Lücken) und gibt leere Seiten frei. Gedacht für Szenenwechsel; die LRU-Reihenfolge bleibt erhalten. Nach dem Aufruf können sich `GlyphRegion`s geändert haben (`generation()` steigt). | – | Kennzahlen der Kompaktierung | – |
| `long allocatedBytes()` | Liefert die aktuell allokierten Seitenbytes (Summe aller Seiten). | – | Bytes | – |
| `long peakAllocatedBytes()` | Liefert den Höchststand der allokierten Seitenbytes seit Erzeugung. | – | Bytes | – |
| `int pageSize()` | Liefert die Kantenlänge einer Seite in Pixeln. | – | Pixel | – |
| `long budgetBytes()` | Liefert das konfigurierte Budget. | – | Bytes | – |
| `int pageCount()` | Liefert die aktuelle Seitenzahl. | – | Seiten | – |
| `int maxPages()` | Liefert die maximal erlaubte Seitenzahl (strikt unter dem Budget). | – | Seiten | – |
| `int glyphCount()` | Liefert die Zahl gespeicherter Glyphen. | – | Glyphen | – |
| `long hits()` | Liefert die Zahl der Treffer von `get(long)`. | – | Treffer | – |
| `long misses()` | Liefert die Zahl der Einfügungen (`put`). | – | Einfügungen | – |
| `long evictions()` | Liefert die Zahl verdrängter Glyphen. | – | Verdrängungen | – |
| `long compactions()` | Liefert die Zahl der Kompaktierungen. | – | Kompaktierungen | – |
| `int generation()` | Liefert den Layout-Zähler; er steigt, wenn `compact()` Regionen verschoben hat. | – | Generation | – |
| `double occupancy()` | Liefert den Anteil belegter Fläche an der Gesamtfläche der Seiten (0..1). | – | Belegungsgrad | – |
| `void close()` | – | – | – | – |

## `GlyphAtlas.CompactionResult`

```text
static final record GlyphAtlas.CompactionResult
```

Ergebnis einer Kompaktierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pagesBefore` | `int` | Seitenzahl vor der Kompaktierung |
| `pagesAfter` | `int` | Seitenzahl danach |
| `glyphsMoved` | `int` | neu platzierte Glyphen |
| `glyphsLost` | `int` | Glyphen, die nicht mehr passten und verdrängt wurden |
| `bytesFreed` | `long` | an den Speicher zurückgegebene Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompactionResult(int pagesBefore, int pagesAfter, int glyphsMoved, int glyphsLost, long bytesFreed)` | – | `pagesBefore`<br>`pagesAfter`<br>`glyphsMoved`<br>`glyphsLost`<br>`bytesFreed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int pagesBefore()` | – | – | – | – |
| `int pagesAfter()` | – | – | – | – |
| `int glyphsMoved()` | – | – | – | – |
| `int glyphsLost()` | – | – | – | – |
| `long bytesFreed()` | – | – | – | – |

## `GlyphAtlas.Format`

```text
static final enum GlyphAtlas.Format
```

Pixelformat einer Atlas-Seite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `R8` | Ein Byte je Pixel (Coverage / SDF). |
| `RGBA8` | Vier Bytes je Pixel (MSDF, Farbglyphen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlyphAtlas.Format[] values()` | – | – | – | – |
| `static GlyphAtlas.Format valueOf(String name)` | – | `name` | – | – |
| `int bytesPerPixel()` | Liefert die Bytes je Pixel. | – | 1 oder 4 | – |

## `GlyphAtlas.GlyphRegion`

```text
static final record GlyphAtlas.GlyphRegion
```

Position einer Glyphe im Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `page` | `int` | Index der Seite (Handle des `PageStorage`) |
| `x` | `int` | linke Kante in Pixeln |
| `y` | `int` | obere Kante in Pixeln |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphRegion(int page, int x, int y, int width, int height)` | – | `page`<br>`x`<br>`y`<br>`width`<br>`height` | – |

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

## `GlyphAtlas.PageStorage`

```text
static interface GlyphAtlas.PageStorage
```

Austauschbarer Speicher der Atlas-Seiten (GPU-Texturen oder Zähler für Headless-Läufe).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int allocatePage(int size, GlyphAtlas.Format format)` | Legt eine neue, leere Seite an. | `size`: Kantenlänge in Pixeln<br>`format`: Pixelformat | Seiten-Handle (z. B. GL-Textur-Name) | – |
| `void upload(int page, int x, int y, int width, int height, byte[] pixels)` | Schreibt einen Pixelblock in eine Seite. | `page`: Seiten-Handle<br>`x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe<br>`pixels`: Zeilenweise Pixeldaten (`width*height*bytesPerPixel` Bytes) | – | – |
| `void freePage(int page)` | Gibt eine Seite frei. | `page`: Seiten-Handle | – | – |

## `GlyphAtlasGlStorage`

```text
final class GlyphAtlasGlStorage implements GlyphAtlas.PageStorage
```

OpenGL-Seitenspeicher für `GlyphAtlas` (`#2647`): jede Seite ist eine `GL_TEXTURE_2D` im Format `R8` oder `RGBA8`. Benötigt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphAtlasGlStorage()` | Erzeugt einen leeren Speicher; Texturen entstehen erst durch `allocatePage(int, GlyphAtlas.Format)`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int allocatePage(int size, GlyphAtlas.Format format)` | – | `size`<br>`format` | – | – |
| `void upload(int page, int x, int y, int width, int height, byte[] pixels)` | – | `page`<br>`x`<br>`y`<br>`width`<br>`height`<br>`pixels` | – | – |
| `void freePage(int page)` | – | `page` | – | – |
| `int livePages()` | Liefert die Anzahl derzeit allokierter Seiten dieses Speichers. | – | Seitenzahl | – |

## `GoboProjector2D`

```text
final class GoboProjector2D
```

Gobo-Projektion durch 2D-Punkt- und Spotlichter (`#1461`). Die Maske wird auf die komponierte Bühne (Hintergrund und Figuren) multipliziert und gefiltert addiert. Außerhalb des Kegels und der Reichweite ist der Beitrag exakt 0; die Textur-UV wird auf die Texelmitten geklemmt, sodass auch `GL_REPEAT` nicht wiederholt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_HALF_ANGLE` | `double` | – | Größter halber Öffnungswinkel eines Spots in Radiant. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core in vec2 vUv; uniform sampler2D uScene; uniform sampler2D uGobo; uniform vec2 uSize; uniform vec2 uLightPos; uniform vec2 uLightDir; uniform float uTanHalf; uniform float uRange; uniform vec3 uColor; out vec4 fragColor; void main() { vec4 scene = texture(uScene, vUv); vec2 rel = vUv * uSize - uLightPos; vec2 uv; float fall; if (uTanHalf > 0.0) { float forward = dot(rel, uLightDir); float lateral = dot(rel, vec2(-uLightDir.y, uLightDir.x)); if (forward <= 0.0 \|\| forward >= uRange \|\| abs(lateral) > forward * uTanHalf) { fragColor = scene; return; } uv = vec2(0.5 + 0.5 * lateral / (forward * uTanHalf), forward / uRange); fall = 1.0 - forward / uRange; } else { float d = length(rel); if (d >= uRange) { fragColor = scene; return; } uv = rel / (2.0 * uRange) + 0.5; fall = 1.0 - d / uRange; } vec2 halfTexel = 0.5 / vec2(textureSize(uGobo, 0)); vec3 gobo = textureLod(uGobo, clamp(uv, halfTexel, 1.0 - halfTexel), 0.0).rgb; fragColor = vec4(scene.rgb + scene.rgb * gobo * uColor * fall, scene.a); } "` | Fragment-Shader; `uSize` ist die Bühnengröße in Weltpixeln, `vUv` läuft über die Bühne. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] project(GoboProjector2D.Light light, double px, double py)` | CPU-Referenz der Projektion. | `light`: Licht<br>`px`: Punkt X<br>`py`: Punkt Y | `{u, v, abfall}` oder `null` außerhalb des Lichts | – |

## `GoboProjector2D.Light`

```text
static final record GoboProjector2D.Light
```

Licht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Position X |
| `y` | `double` | Position Y |
| `dirX` | `double` | Richtung X (normiert), bei Punktlicht ohne Bedeutung |
| `dirY` | `double` | Richtung Y |
| `halfAngle` | `double` | halber Öffnungswinkel in Radiant, `0` = Punktlicht |
| `range` | `double` | Reichweite in Weltpixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(double x, double y, double dirX, double dirY, double halfAngle, double range)` | Prüft und normiert. | `x`<br>`y`<br>`dirX`<br>`dirY`<br>`halfAngle`<br>`range` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double tanHalf()` | Wert des Uniforms `uTanHalf`. | – | Tangens des halben Winkels, 0 beim Punktlicht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double dirX()` | – | – | – | – |
| `double dirY()` | – | – | – | – |
| `double halfAngle()` | – | – | – | – |
| `double range()` | – | – | – | – |

## `GpuDebugMarker`

```text
final class GpuDebugMarker
```

Debug-Marker für Render-Graph-Pässe (`#1510`): hierarchische Klartext-Gruppen über `DebugUtilsBackend` – für OpenGL per `glPushDebugGroup` (`KHR_debug`), für Vulkan per `vkCmdBeginDebugUtilsLabelEXT` eines entsprechenden Backends. Ohne Unterstützung (macOS-OpenGL) wirkungslos.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuDebugMarker(DebugUtilsBackend backend)` | Erzeugt einen Marker. | `backend`: Ziel oder `null` für wirkungslose Marker | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuDebugMarker openGl()` | Marker für den aktuellen GL-Kontext; wirkungslos ohne `KHR_debug`/GL 4.3. | – | Marker | – |
| `boolean isActive()` | Ob Marker wirklich ankommen. | – | `true` mit Backend | – |
| `GpuDebugMarker.Group group(String name)` | Öffnet eine (verschachtelbare) Gruppe. | `name`: Klartextname | Gruppe | – |
| `FrameGraph2D.PassExecutor labeled(FrameGraph2D.PassExecutor inner)` | Umhüllt einen Render-Graph-Pass mit einer Gruppe seines Namens. | `inner`: Pass | annotierter Pass | – |

## `GpuDebugMarker.Group`

```text
static interface GpuDebugMarker.Group extends AutoCloseable
```

Offene Gruppe; `close()` beendet sie.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | – | – | – | – |

## `GpuFoliageInstancer`

```text
final class GpuFoliageInstancer implements AutoCloseable
```

GPU-Foliage-Instancing mit GPU-Culling (Entfernung, Frustum, Hierarchical-Z) und LOD-Auswahl für hunderttausende Gras- und Strauch-Instanzen (`#3837`). Ablauf je Frame: `beginFrame` lädt die Per-Frame-Daten (View-Projection, Frustum-Ebenen, Kamera, LOD-/Hi-Z-Parameter) in einen Uniform-Buffer; `draw` setzt dann genau einen `glDrawArraysInstanced`-Aufruf über die gesamte statische Instanzliste ab. Das Culling findet vollständig im Vertex-Shader statt: Je Instanz werden Sichtweite, LOD-Klasse, Hüllkugel gegen die sechs Frustum-Ebenen und die projizierte Hüllbox gegen die Hi-Z-Pyramide (Mip passend zur Bildschirmgröße, vier Abtastungen) geprüft; verworfene Instanzen und die von der LOD-Klasse nicht benötigten Quads (LOD 0: 3, LOD 1: 2, LOD 2: 1 gekreuzte Quads) erzeugen entartete Dreiecke, die vor der Rasterisierung entfallen. Die CPU kennt die sichtbare Menge nie, liest nichts zurück und löst keine Synchronisation aus. Abweichung von der Beschreibung: Compute-Shader und `glMultiDrawElementsIndirect` benötigen OpenGL ≥ 4.3 und fehlen auf OpenGL 4.1 (macOS). Ein Geometry-Shader-/Transform-Feedback-Pfad mit `glDrawTransformFeedback` wurde gemessen und verworfen, weil der Treiber dabei auf die GPU wartet (mehrere Millisekunden CPU-Zeit). Ein 4.3-Pfad mit Compute-Culling, Kompaktierung und MDI ist nicht implementiert. `countVisible` bestimmt zu Diagnosezwecken per Geometry-Shader und `GL_PRIMITIVES_GENERATED`-Query dieselbe Sichtbarkeitsentscheidung (gemeinsamer GLSL-Code) je LOD-Klasse; das ist kein Teil des Frame-Pfads. Instanzdaten: `INSTANCE_FLOATS` Floats (`x, y, z, scale, yaw, variation, 0, 0`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INSTANCE_FLOATS` | `int` | `8` | Floats je Instanz: `(x, y, z, scale)` und `(yaw, variation, reserviert, reserviert)`. |
| `LODS` | `int` | `3` | Anzahl der LOD-Klassen. |
| `HALF_WIDTH` | `float` | `0.35` | Halbe Büschelbreite relativ zur Skalierung. |
| `HEIGHT` | `float` | `0.8` | Büschelhöhe relativ zur Skalierung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuFoliageInstancer(int capacity)` | Legt Shader und Puffer an (aktueller GL-Kontext 3.3 Core oder neuer). | `capacity`: maximale Instanzzahl | `IllegalArgumentException`: bei `capacity < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setRanges(float lod0, float lod1, float max, float bias)` | Setzt die LOD- und Sichtweiten. | `lod0`: Entfernung, bis zu der LOD 0 (3 Quads) gilt<br>`lod1`: Entfernung, bis zu der LOD 1 (2 Quads) gilt; darüber LOD 2 (1 Quad)<br>`max`: Sichtweite; weiter entfernte Instanzen werden verworfen<br>`bias`: Tiefen-Toleranz des Hi-Z-Tests (in Tiefenpuffereinheiten) | – | `IllegalArgumentException`: wenn `0 < lod0 < lod1 < max` nicht gilt |
| `void setInstances(float[] data, int count)` | Lädt die (statischen) Instanzen hoch. | `data`: `INSTANCE_FLOATS` Floats je Instanz<br>`count`: Instanzzahl (`<= capacity`) | – | `IllegalArgumentException`: bei zu kleinem Array oder zu vielen Instanzen |
| `int count()` | Anzahl der geladenen Instanzen. | – | Instanzen | – |
| `static float[] frustumPlanes(float[] m)` | Sechs normierte Frustum-Ebenen `(nx, ny, nz, d)` (innen: `n·p + d >= 0`) aus einer View-Projection-Matrix (spaltenweise, OpenGL-Clip-Raum `-w <= z <= w`). | `m`: View-Projection-Matrix, 16 Floats | 24 Floats (links, rechts, unten, oben, nah, fern) | – |
| `void beginFrame(float[] viewProjection, double camX, double camY, double camZ, int hizTexture, int hizWidth, int hizHeight, int hizLevels)` | Lädt die Per-Frame-Daten (ein Buffer-Upload, keine weiteren Uniforms). | `viewProjection`: View-Projection-Matrix (spaltenweise)<br>`camX`: Kamera X<br>`camY`: Kamera Y<br>`camZ`: Kamera Z<br>`hizTexture`: `R32F`-Hi-Z-Pyramide mit Mips (`HiZPyramid.GlBuilder#texture()`) oder `0` ohne Verdeckungstest<br>`hizWidth`: Breite von Mip 0<br>`hizHeight`: Höhe von Mip 0<br>`hizLevels`: Anzahl der Mips | – | – |
| `void draw()` | Zeichnet alle Instanzen mit einem einzigen instanziierten Draw-Call; das Culling (Entfernung, Frustum, Hi-Z) und die LOD-Auswahl passieren im Vertex-Shader. Nutzt die Daten des letzten `beginFrame`. Verändert Programm-, VAO- und Texturbindung (Einheit 0); Tiefentest und Culling steuert der Aufrufer. | – | – | – |
| `int[] countVisible()` | Zählt die nach Culling sichtbaren Instanzen je LOD-Klasse mit derselben Entscheidungslogik wie `draw` (Diagnose, wartet auf die GPU, nicht für den Frame-Pfad). Nutzt die Daten des letzten `beginFrame`. | – | Zähler für LOD 0, 1 und 2 | – |
| `void close()` | – | – | – | – |

## `GpuImageDiff`

```text
final class GpuImageDiff
```

Bildvergleich für Render-Tests in CI (`#1554`): SSIM, PSNR und Pixel-Delta-Heatmap, gerechnet in Fragment-Shadern (OpenGL 4.1 auf macOS kennt keine Compute-Shader). SSIM wird in Differenzform über 8×8-Blöcke der Luminanz bestimmt (`(1 − Δμ²/D1)·(1 − Var(Δ)/D2)`), damit identische Bilder exakt `1.0` ergeben. Bestanden oder nicht entscheidet allein das Pixel-Delta: Schon ein um 1/255 geändertes Pixel schlägt fehl.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BLOCK` | `int` | `8` | Kantenlänge eines SSIM-Blocks. |
| `MAX_REPORTED` | `int` | `16` | Höchstzahl gemeldeter Koordinaten. |
| `DELTA_GLSL` | `String` | `"#version 330 core uniform sampler2D uExpected; uniform sampler2D uActual; out vec4 fragColor; void main() { ivec2 p = ivec2(gl_FragCoord.xy); vec4 d = abs(texelFetch(uExpected, p, 0) - texelFetch(uActual, p, 0)); fragColor = vec4(max(max(d.r, d.g), max(d.b, d.a)), 0.0, 0.0, 1.0); } "` | Heatmap: größte Kanalabweichung je Pixel. |
| `BLOCK_GLSL` | `String` | `"#version 330 core uniform sampler2D uExpected; uniform sampler2D uActual; out vec4 fragColor; void main() { ivec2 size = textureSize(uExpected, 0); ivec2 origin = ivec2(gl_FragCoord.xy) * 8; float sa = 0.0; float sb = 0.0; float sd = 0.0; float sse = 0.0; float n = 0.0; vec3 w = vec3(0.2126, 0.7152, 0.0722); for (int j = 0; j < 8; ++j) { for (int i = 0; i < 8; ++i) { ivec2 p = origin + ivec2(i, j); if (p.x >= size.x \|\| p.y >= size.y) { continue; } vec3 a = texelFetch(uExpected, p, 0).rgb; vec3 b = texelFetch(uActual, p, 0).rgb; sa += dot(a, w); sb += dot(b, w); sd += dot(a - b, w); sse += dot(a - b, a - b); n += 1.0; } } float ma = sa / n; float mb = sb / n; float md = sd / n; float va = 0.0; float vb = 0.0; float vd = 0.0; for (int j = 0; j < 8; ++j) { for (int i = 0; i < 8; ++i) { ivec2 p = origin + ivec2(i, j); if (p.x >= size.x \|\| p.y >= size.y) { continue; } vec3 a = texelFetch(uExpected, p, 0).rgb; vec3 b = texelFetch(uActual, p, 0).rgb; va += (dot(a, w) - ma) * (dot(a, w) - ma); vb += (dot(b, w) - mb) * (dot(b, w) - mb); vd += (dot(a - b, w) - md) * (dot(a - b, w) - md); } } float t1 = md * md / (ma * ma + mb * mb + 0.0001); float t2 = vd / n / ((va + vb) / n + 0.0009); fragColor = vec4(t1 + t2 - t1 * t2, sse, n, 1.0); } "` | Blockstatistik: `1 − SSIM` (R), Summe der Fehlerquadrate (G), Pixelzahl (B). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuImageDiff.Result compare(float[] expected, float[] actual, int width, int height)` | CPU-Referenz. | `expected`: Soll, `3·w·h` in `0..1`<br>`actual`: Ist, gleiche Größe<br>`width`: Breite<br>`height`: Höhe | Ergebnis | – |

## `GpuImageDiff.GlPass`

```text
static final class GpuImageDiff.GlPass implements AutoCloseable
```

GPU-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt die Programme an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GpuImageDiff.Result compare(int expected, int actual, int width, int height)` | Vergleicht zwei Texturen gleicher Größe. | `expected`: Soll-Textur<br>`actual`: Ist-Textur<br>`width`: Breite<br>`height`: Höhe | Ergebnis | – |
| `void close()` | – | – | – | – |

## `GpuImageDiff.Result`

```text
static final record GpuImageDiff.Result
```

Vergleichsergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ssim` | `double` | mittlere strukturelle Ähnlichkeit |
| `psnr` | `double` | Signal-Rausch-Abstand in dB (`+∞` bei identischen Bildern) |
| `changedPixels` | `int` | Zahl abweichender Pixel |
| `coordinates` | `List<int[]>` | erste abweichende Koordinaten `{x, y}` (Zeile 0 = erste Datenzeile) |
| `heatmap` | `float[]` | größte Kanalabweichung je Pixel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(double ssim, double psnr, int changedPixels, List<int[]> coordinates, float[] heatmap)` | – | `ssim`<br>`psnr`<br>`changedPixels`<br>`coordinates`<br>`heatmap` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int exitCode()` | Exit-Code für CI. | – | `0` bei identischen Bildern, sonst `1` | – |
| `String report()` | Fehlermeldung mit Koordinaten. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double ssim()` | – | – | – | – |
| `double psnr()` | – | – | – | – |
| `int changedPixels()` | – | – | – | – |
| `List<int[]> coordinates()` | – | – | – | – |
| `float[] heatmap()` | – | – | – | – |

## `GpuTextureFormat`

```text
final enum GpuTextureFormat
```

Texturformate für Render-Graph-Ressourcen und G-Buffer-Attachments (`#1422`, `#1423`) mit zugehörigem OpenGL-Internal-Format und Speicherbedarf pro Pixel. Seit `#1622` auch Tiefenformate für den 3D-Render-Graphen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | 8 Bit UNORM je Kanal, vier Kanäle (`GL_RGBA8`). |
| `RGBA16` | 16 Bit UNORM je Kanal, vier Kanäle (`GL_RGBA16`) — bandingfreie Normalen. |
| `RGB10_A2` | 10 Bit UNORM je Farbkanal, 2 Bit Alpha (`GL_RGB10_A2`) — Albedo im Deferred-G-Buffer. |
| `RGBA16F` | 16-Bit-Halbfloat je Kanal, vier Kanäle (`GL_RGBA16F`) — HDR-Farbe. |
| `RG16F` | 16-Bit-Halbfloat, zwei Kanäle (`GL_RG16F`). |
| `R16F` | 16-Bit-Halbfloat, ein Kanal (`GL_R16F`) — z. B. Distanzfelder. |
| `R32F` | 32-Bit-Float, ein Kanal (`GL_R32F`). |
| `DEPTH32F` | 32-Bit-Float-Tiefe (`GL_DEPTH_COMPONENT32F`) — Reversed-Z-Tiefenpuffer und Shadow-Maps. |
| `DEPTH24_STENCIL8` | 24-Bit-Tiefe mit 8-Bit-Stencil (`GL_DEPTH24_STENCIL8`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuTextureFormat[] values()` | – | – | – | – |
| `static GpuTextureFormat valueOf(String name)` | – | `name` | – | – |
| `boolean isDepth()` | Gibt an, ob es sich um ein Tiefen-(Stencil-)Format handelt (Depth-Attachment statt Color-Attachment). | – | `true` für Tiefenformate | – |
| `int bytesPerPixel()` | Liefert den Speicherbedarf eines Pixels. | – | Bytes pro Pixel | – |
| `int glInternalFormat()` | Liefert die OpenGL-Konstante des Internal-Formats (für `glTexImage2D`/`glTexStorage2D`). | – | GL-Internal-Format | – |

## `GpuUploadQueue`

```text
final class GpuUploadQueue
```

Zeitbudgetierte GPU-Upload-Warteschlange (`#5645`). Beliebige Threads reihen Uploads ein; nur `processFrame()` führt GL-Aufrufe aus und muss daher auf dem Render-Thread laufen. Große Uploads werden in Scheiben zu höchstens `{@value #SLICE_BYTES}` Bytes zerlegt. Ein Frame führt mindestens einen Schritt aus (Fortschritt auch bei sehr kleinem Budget) und beginnt weitere nur, solange das Budget nicht verbraucht ist; das Budget kann also um einen Schritt überschritten werden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SLICE_BYTES` | `int` | `262144` | Maximale Bytes je Upload-Scheibe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuUploadQueue(long budgetNanos)` | Erzeugt eine Warteschlange mit `System#nanoTime()` als Uhr. | `budgetNanos`: Zeitbudget je Frame in Nanosekunden | – |
| `GpuUploadQueue(long budgetNanos, LongSupplier clock)` | Erzeugt eine Warteschlange mit eigener Uhr. | `budgetNanos`: Zeitbudget je Frame in Nanosekunden (`> 0`)<br>`clock`: monotone Uhr in Nanosekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enqueue(Runnable step)` | Reiht einen einzelnen Upload-Schritt ein. | `step`: auf dem Render-Thread auszuführende Arbeit | – | – |
| `int processFrame()` | Führt Schritte aus, bis das Zeitbudget verbraucht oder die Warteschlange leer ist. | – | Anzahl ausgeführter Schritte | – |
| `int pendingSteps()` | Anzahl noch ausstehender Schritte. | – | Warteschlangenlänge | – |
| `CompletableFuture<Texture> uploadTexture(String name, int width, int height, byte[] straightRgba)` | Reiht einen RGBA8-Textur-Upload ein. Die Premultiplication läuft im aufrufenden Thread. | `name`: Diagnosename<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`straightRgba`: nicht vormultipliziertes RGBA8 | wird auf dem Render-Thread mit der fertigen Textur abgeschlossen | `IllegalArgumentException`: bei unpassender Puffergröße |
| `CompletableFuture<Integer> uploadBuffer(byte[] data)` | Reiht einen Puffer-Upload ein (`GL_STATIC_DRAW`; die ID kann an jedes Ziel gebunden werden). | `data`: Pufferinhalt (wird kopiert, nicht leer) | wird auf dem Render-Thread mit der Puffer-ID abgeschlossen | – |

## `GraphemeClusterCursor`

```text
final class GraphemeClusterCursor
```

UAX-#29-Grapheme-Cluster-Cursor und -Typewriter (`#2630`). Segmentiert Text strikt nach Extended Grapheme Clusters statt nach UTF-16-Codeunits, damit Typewriter-Fortschritt, Textselektion, Cursorbewegung und Löschvorgänge Emoji-ZWJ-Sequenzen (`👨‍👩‍👧‍👦`), Flaggen, Hautton-Modifier, Hangul-Silben und Devanagari-Konjunkte (`क्ष`) niemals zerschneiden. Basis ist die JDK-21-UAX-#29-Segmentierung (`BreakIterator`, Unicode 15.0); die Indic-Konjunkt-Regel `GB9c` (Unicode 15.1) wird hier ergänzt: ein Konsonant, gefolgt von Extend/Linker-Zeichen mit mindestens einem Linker (Virama), bindet den folgenden Konsonanten an. Eine Instanz ist unveränderlich und thread-sicher; die Grenzen werden einmal beim Erzeugen berechnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GraphemeClusterCursor(String text)` | Erzeugt einen Cursor über dem Text. | `text`: Text (nicht `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> clusters(String text)` | Segmentiert den Text in Grapheme Cluster. | `text`: Text | Cluster in Textreihenfolge; ihre Verkettung ergibt `text` | – |
| `List<String> clusters()` | Liefert alle Cluster dieser Instanz. | – | Cluster in Textreihenfolge | – |
| `int clusterCount()` | Liefert die Anzahl der Grapheme Cluster. | – | Anzahl (0 bei leerem Text) | – |
| `int boundaryAt(int clusterIndex)` | Liefert den UTF-16-Offset der Clustergrenze mit dem gegebenen Index. | `clusterIndex`: Index `0..clusterCount()` | UTF-16-Offset der Grenze | `IndexOutOfBoundsException`: bei ungültigem Index |
| `boolean isBoundary(int offset)` | Prüft, ob ein UTF-16-Offset eine Clustergrenze ist. | `offset`: Offset `0..text.length()` | `true`, wenn dort kein Cluster beginnt oder endet, ist `false` | – |
| `int snapDown(int offset)` | Liefert die größte Clustergrenze kleiner oder gleich `offset`. | `offset`: beliebiger Offset (wird auf `0..text.length()` begrenzt) | Clustergrenze | – |
| `int snapUp(int offset)` | Liefert die kleinste Clustergrenze größer oder gleich `offset`. | `offset`: beliebiger Offset (wird auf `0..text.length()` begrenzt) | Clustergrenze | – |
| `int next(int offset)` | Cursor einen Cluster nach rechts (logisch vorwärts). | `offset`: aktuelle Position | nächste Clustergrenze oder `text.length()` | – |
| `int previous(int offset)` | Cursor einen Cluster nach links (logisch rückwärts). | `offset`: aktuelle Position | vorherige Clustergrenze oder `0` | – |
| `String typewriterPrefix(int revealedClusters)` | Typewriter-Präfix nach vollständig aufgedeckten Clustern. | `revealedClusters`: Anzahl aufgedeckter Cluster (wird auf `0..clusterCount()` begrenzt) | Teilstring, der nie mitten in einem Cluster endet | – |
| `String typewriterPrefixForCodeUnits(int revealedCodeUnits)` | Typewriter-Präfix für einen in UTF-16-Codeunits zählenden Fortschritt: ein Cluster wird erst sichtbar, wenn alle seine Codeunits aufgedeckt sind. | `revealedCodeUnits`: aufgedeckte Codeunits | Teilstring, der nie mitten in einem Cluster endet | – |
| `int[] expandSelection(int start, int end)` | Normalisiert eine Selektion auf Clustergrenzen (Anfang abrunden, Ende aufrunden). | `start`: Selektionsanfang<br>`end`: Selektionsende | Feld `{start, end}` mit `start <= end`, beide auf Clustergrenzen | – |
| `GraphemeClusterCursor.EditResult deleteBackward(int caret)` | Löscht rückwärts (Backspace) genau einen Cluster vor dem Cursor. | `caret`: Cursorposition | neuer Text und Cursor | – |
| `GraphemeClusterCursor.EditResult deleteForward(int caret)` | Löscht vorwärts (Entf) genau einen Cluster hinter dem Cursor. | `caret`: Cursorposition | neuer Text und Cursor | – |
| `GraphemeClusterCursor.EditResult deleteSelection(int start, int end)` | Löscht die auf Clustergrenzen erweiterte Selektion. | `start`: Selektionsanfang<br>`end`: Selektionsende | neuer Text und Cursor am Selektionsanfang | – |

## `GraphemeClusterCursor.EditResult`

```text
static final record GraphemeClusterCursor.EditResult
```

Ergebnis einer Bearbeitung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | neuer Text |
| `caret` | `int` | neue Cursorposition (UTF-16-Offset) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EditResult(String text, int caret)` | – | `text`<br>`caret` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int caret()` | – | – | – | – |

## `GraphicsQualityAndFramingServices`

```text
final class GraphicsQualityAndFramingServices
```

Graphics sanitization, premultiplied alpha color blending math, multi-monitor dual-window layout planning, transition refresh-rate convergence verification, rule-of-thirds dialog camera framing, gamma calibration assistant, and smooth HUD dissolve fading (`#0955`, `#0976`, `#0985`, `#0993`, `#0998`, `#1001`, `#1007`, `#1015`).

## `GraphicsQualityAndFramingServices.ColorBlendMath`

```text
static final class GraphicsQualityAndFramingServices.ColorBlendMath
```

Premultiplied-alpha Porter-Duff color math aligning CPU calculations with the fragment shader (`#0976`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ColorBlendMath()` | Creates a `ColorBlendMath` utility. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] premultiply(float r, float g, float b, float a)` | Converts straight RGBA in `[0, 1]` (clamping out-of-range alpha &gt; 1 or &lt; 0) to premultiplied RGBA (`#0976`). | `r`: red channel<br>`g`: green channel<br>`b`: blue channel<br>`a`: alpha channel | premultiplied `[r*a, g*a, b*a, a]` | – |
| `static float[] blendOver(float[] srcPremul, float[] dstPremul)` | Performs Porter-Duff `SRC_OVER` compositing on two premultiplied RGBA pixels. | `srcPremul`: foreground premultiplied RGBA<br>`dstPremul`: background premultiplied RGBA | composited premultiplied RGBA | – |

## `GraphicsQualityAndFramingServices.DialogCameraFramingPresets`

```text
static final class GraphicsQualityAndFramingServices.DialogCameraFramingPresets
```

Rule-of-thirds dialog composition presets automating `two_shot` and `establishing_shot` sprite framing (`#1001`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `THIRD_LEFT` | `float` | `0.33333334` | Horizontal left third factor (1/3). |
| `THIRD_RIGHT` | `float` | `0.6666667` | Horizontal right third factor (2/3). |
| `PORTRAIT_VERTICAL_RATIO` | `float` | `0.85` | Standard baseline vertical anchor ratio for standing dialogue portraits. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogCameraFramingPresets()` | Creates a `DialogCameraFramingPresets` helper. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void frameTwoShot(SpriteNode left, SpriteNode right, float logicalWidth, float logicalHeight)` | Frames two dialog partners symmetrically along vertical thirds (`#1001`). | `left`: left-side speaker sprite (must not be `null`)<br>`right`: right-side speaker sprite (must not be `null`)<br>`logicalWidth`: canvas logical width<br>`logicalHeight`: canvas logical height | – | – |
| `static void frameEstablishingShot(SpriteNode subject, float logicalWidth, float logicalHeight)` | Frames a wide establishing shot centering the focal sprite cleanly (`#1001`). | `subject`: focal sprite node (must not be `null`)<br>`logicalWidth`: canvas logical width<br>`logicalHeight`: canvas logical height | – | – |

## `GraphicsQualityAndFramingServices.DisplayCalibrationAssistant`

```text
static final class GraphicsQualityAndFramingServices.DisplayCalibrationAssistant
```

Brightness &amp; contrast calibration assistant storing user-selected gamma into `PreferencesState` (`#1007`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_GAMMA` | `float` | `0.5` | Minimum supported display gamma. |
| `MAX_GAMMA` | `float` | `2.2` | Maximum supported display gamma. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DisplayCalibrationAssistant()` | Creates a `DisplayCalibrationAssistant`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float applyGamma(PreferencesState prefs, float gamma)` | Applies clamped display gamma to `prefs` (`#1007`). | `prefs`: target preferences instance (must not be `null`)<br>`gamma`: requested display gamma | effective clamped gamma saved to preferences | – |
| `static float computeCalibrationStarLuminance(float gamma)` | Computes perceived star pattern luminance on dark background for calibration feedback. | `gamma`: display gamma | perceived contrast score in `[0, 1]` | – |

## `GraphicsQualityAndFramingServices.DualWindowLayoutPlanner`

```text
static final class GraphicsQualityAndFramingServices.DualWindowLayoutPlanner
```

Computes clean side-by-side Dual-Window coordinates for Studio Window A (left) and Game Window B (right) inside `glfwGetMonitorWorkarea` without edge overflow (`#0993`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WINDOW_GAP_PX` | `float` | `16.0` | Standard gap between Window A and Window B in workarea pixels. |
| `OUTER_MARGIN_PX` | `float` | `24.0` | Outer workarea padding keeping window decorations clear of taskbars/docks. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DualWindowLayoutPlanner()` | Creates a `DualWindowLayoutPlanner`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Rect2f[] computeSideBySideLayout(Rect2f workarea)` | Places Window A on the left half and Window B on the right half inside `workarea` (`#0993`). | `workarea`: usable monitor workarea rect | 2-element array `[windowARect, windowBRect]` | – |

## `GraphicsQualityAndFramingServices.HudFadeController`

```text
static final class GraphicsQualityAndFramingServices.HudFadeController
```

Smooth HUD alpha fade controller for `window hide` / `window show` cutscene transitions (`0.2 s` default dissolve) (`#1015`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DISSOLVE_SECONDS` | `double` | `0.2` | Default smooth dissolve fade duration in seconds for `window hide/show`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HudFadeController()` | Creates a `HudFadeController` initially visible at full opacity `1.0f`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void hideWithDissolve(double fadeSeconds)` | Starts smoothly fading the HUD dialogue window out to `0.0f` (`#1015`). | `fadeSeconds`: duration in seconds (`<= 0` uses `DEFAULT_DISSOLVE_SECONDS`) | – | – |
| `void showWithDissolve(double fadeSeconds)` | Starts smoothly fading the HUD dialogue window back in to `1.0f` (`#1015`). | `fadeSeconds`: duration in seconds (`<= 0` uses `DEFAULT_DISSOLVE_SECONDS`) | – | – |
| `void update(double dt)` | Advances active HUD opacity interpolation by `dt` seconds. | `dt`: frame delta time in seconds | – | – |
| `float getAlpha()` | Returns current HUD textbox opacity in `[0, 1]`. | – | current HUD alpha | – |

## `GraphicsQualityAndFramingServices.TransformSanitizer`

```text
static final class GraphicsQualityAndFramingServices.TransformSanitizer
```

Sanitizes `Transform2D` fields against `NaN`, `Infinity`, negative zoom, and out-of-range opacity so corrupted calculations never poison a render frame (`#0955`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SAFE_ZOOM` | `float` | `0.01` | Minimum non-degenerate zoom floor applied during sanitization. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransformSanitizer()` | Creates a `TransformSanitizer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Transform2D sanitize(Transform2D transform)` | Repairs any non-finite or unsafe negative transform properties in place (`#0955`). | `transform`: mutable `Transform2D` (must not be `null`) | the sanitized `transform` instance | – |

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

## `HitReactionLayer`

```text
final class HitReactionLayer
```

Additive Impulsantwort für prozedurale Treffer-Reaktionen (`#4860`). Speichert je Bone eine gedämpfte Drehfederschwingung (Achse-Winkel-Auslenkung `theta` und Winkelgeschwindigkeit `omega` im Modellraum). Ein Treffer berechnet das Drehmoment physikalisch über das Kreuzprodukt `r × impulse` vom Gelenk zum Trefferpunkt, verteilt es auf Wunsch auf den getroffenen Bone und dessen Elternkette und klingt anschließend glatt auf null ab. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HitReactionLayer(SkeletonAsset skeleton)` | Erzeugt eine Treffer-Schicht mit Standard-Federwerten (`stiffness = 120`, kritische Dämpfung, Maximalwinkel `45°`). | `skeleton`: Skelett | – |
| `HitReactionLayer(SkeletonAsset skeleton, float stiffness, float damping, float maxAngleRad)` | Erzeugt eine Treffer-Schicht mit konfigurierbaren Federparametern. | `skeleton`: Skelett<br>`stiffness`: Federsteifigkeit (&gt; 0)<br>`damping`: Dämpfung (&ge; 0)<br>`maxAngleRad`: maximal erlaubter Auslenkungswinkel je Bone in Radiant (&gt; 0) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addHit(PoseBuffer basePose, int poseIndex, int hitBone, float impulseX, float impulseY, float impulseZ, int chainDepth, float falloff)` | Fügt einem Bone einen Trefferimpuls anhand einer Basispose hinzu und verteilt ihn entlang der Elternkette. Das Drehmoment ergibt sich aus `(hitWorldPos - jointWorldPos) × impulse`. Je weiter der Trefferpunkt vom Gelenk entfernt ist und je stärker der Impuls, desto größer fällt die Drehbewegung aus. | `basePose`: aktuelle Pose zur Berechnung der Gelenk- und Trefferpositionen<br>`poseIndex`: Pose-Index in `basePose`<br>`hitBone`: Index des getroffenen Bones<br>`impulseX`: Impuls X im Modellraum<br>`impulseY`: Impuls Y im Modellraum<br>`impulseZ`: Impuls Z im Modellraum<br>`chainDepth`: Anzahl der übergeordneten Gelenke (inkl. `hitBone`), die anteilig reagieren (&ge; 1)<br>`falloff`: Gewichtsabfall je Stufe nach oben in `(0, 1]` | – | `IllegalArgumentException`: bei ungültigem `chainDepth` oder `falloff` |
| `void addAngularImpulse(int bone, float angularImpulseX, float angularImpulseY, float angularImpulseZ)` | Fügt einem einzelnen Bone direkt einen Drehimpuls (Achse × Stärke) im Modellraum hinzu. | `bone`: Bone-Index<br>`angularImpulseX`: Drehimpuls X in rad/s<br>`angularImpulseY`: Drehimpuls Y in rad/s<br>`angularImpulseZ`: Drehimpuls Z in rad/s | – | – |
| `void update(float dt)` | Simuliert alle Federn um `dt` Sekunden weiter (mit Substepping für Stabilität). | `dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `void apply(PoseBuffer pose, int poseIndex)` | Addiert die aktuellen Feder-Auslenkungen in-place auf die übergebene Pose. | `pose`: Pose-Puffer (wird in-place verändert)<br>`poseIndex`: Pose-Index | – | – |
| `Vector3f deflection(int bone)` | Liefert die aktuelle Auslenkung eines Bones in Radiant (Achse-Winkel-Vektor im Modellraum). | `bone`: Bone-Index | Kopie des Auslenkungsvektors | – |
| `boolean isActive()` | Prüft, ob mindestens ein Bone noch spürbar schwingt. | – | `true`, solange eine Auslenkung oder Geschwindigkeit aktiv ist | – |
| `void reset()` | Setzt alle Feder-Auslenkungen und Geschwindigkeiten auf null zurück. | – | – | – |
| `SkeletonAsset skeleton()` | Liefert das Skelett. | – | Skelett | – |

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

## `IesProfileLoader`

```text
final class IesProfileLoader
```

Parser, Profil-Texturarray und Licht-Modulation für IES-LM-63-Lichtprofile (`#4705`). Liest photometrische Dateien im Standardformat `IESNA:LM-63-1995` / `LM-63-2002` (`TILT=NONE`), unterstützt rotations-, quadranten-, spiegel- und vollsymmetrische Horizontalwinkel-Tabellen, packt mehrere Profile in ein GPU-uploadfähiges 2D-`ProfileTextureArray` (`R32F`-Ebenen) und moduliert Spot- und Punktlichter physikalisch in Candela bzw. Lux.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_VERTICAL_RESOLUTION` | `int` | `256` | Standard-Auflösung entlang der Vertikalwinkel-Achse (`0°..180°`). |
| `DEFAULT_HORIZONTAL_RESOLUTION` | `int` | `64` | Standard-Auflösung entlang der Horizontalwinkel-Achse (`0°..360°`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IesProfileLoader.IesProfile parse(String source)` | Parst eine IES-LM-63-Textdatei mit `TILT=NONE`. | `source`: Inhalt der `.ies`-Datei | geparstes Lichtprofil | `IllegalArgumentException`: bei ungültiger Struktur, nicht unterstütztem TILT oder fehlenden Daten |
| `static IesProfileLoader.ProfileTextureArray buildTextureArray(List<IesProfileLoader.IesProfile> profiles)` | Packt eine Liste geparster IES-Profile mit Standardauflösung in ein 2D-Profil-Texturarray. | `profiles`: zu packende Profile (nicht leer) | gepacktes Texturarray | – |
| `static IesProfileLoader.ProfileTextureArray buildTextureArray(List<IesProfileLoader.IesProfile> profiles, int verticalResolution, int horizontalResolution)` | Packt eine Liste geparster IES-Profile mit konfigurierbarer Auflösung in ein 2D-Profil-Texturarray. | `profiles`: zu packende Profile (nicht leer)<br>`verticalResolution`: Texel entlang `0°..180°` (`>= 2`)<br>`horizontalResolution`: Texel entlang `0°..360°` (`>= 1`) | gepacktes Texturarray | – |

## `IesProfileLoader.IesProfile`

```text
static final class IesProfileLoader.IesProfile
```

Geparstes photometrisches IES-LM-63-Profil.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String header()` | Liefert die IES-Kopfzeile (z. B. `IESNA:LM-63-2002`). | – | Kopfzeile | – |
| `Map<String, String> metadata()` | Liefert die geparsten Schlüsselwort-Metadaten (`[MANUFAC]`, `[LUMINAIRE]`, …). | – | unveränderliche Metadaten-Map | – |
| `int numLamps()` | Liefert die Lampenanzahl. | – | Lampenzahl | – |
| `double lumensPerLamp()` | Liefert den Lichtstrom pro Lampe in Lumen. | – | Lumen je Lampe | – |
| `int photometricType()` | Liefert den photometrischen Typ (1 = Typ C, 2 = Typ B, 3 = Typ A). | – | photometrischer Typ | – |
| `int unitsType()` | Liefert die Längeneinheit (1 = Fuß, 2 = Meter). | – | Einheitencode | – |
| `double inputWatts()` | Liefert die elektrische Leistungsaufnahme in Watt. | – | Leistung in Watt | – |
| `double peakCandela()` | Liefert die maximale Lichtstärke des Profils in Candela (inklusive Multiplikator und Ballastfaktor). | – | Spitzen-Candela | – |
| `double[] verticalAngles()` | Liefert eine Kopie der Vertikalwinkel in Grad. | – | Vertikalwinkel | – |
| `double[] horizontalAngles()` | Liefert eine Kopie der Horizontalwinkel in Grad. | – | Horizontalwinkel | – |
| `double sampleCandela(double verticalDeg, double horizontalDeg)` | Wertet die Lichtstärke in Candela bei dem angegebenen Vertikalwinkel (`0°..180°`) und Horizontalwinkel (`0°..360°`) per bilinearer Interpolation aus. | `verticalDeg`: Vertikalwinkel in Grad (`0°` = Nadir/Abstrahlachse, `180°` = Zenit)<br>`horizontalDeg`: Horizontalwinkel (Azimut) in Grad | Lichtstärke in Candela (`>= 0`) | – |
| `double sampleNormalized(double verticalDeg, double horizontalDeg)` | Wertet die auf `peakCandela()` normierte Intensität in `[0, 1]` aus. | `verticalDeg`: Vertikalwinkel in Grad<br>`horizontalDeg`: Horizontalwinkel in Grad | normierte Intensität in `[0, 1]` | – |

## `IesProfileLoader.ProfileTextureArray`

```text
static final class IesProfileLoader.ProfileTextureArray
```

Gepacktes 2D-Profil-Texturarray (`R32F`) für den GPU-Upload und die Licht-Modulation.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int verticalResolution()` | Liefert die Texturbreite (Vertikalwinkel `0°..180°`). | – | Breite in Texeln | – |
| `int horizontalResolution()` | Liefert die Texturhöhe (Horizontalwinkel `0°..360°`). | – | Höhe in Texeln | – |
| `int layerCount()` | Liefert die Anzahl der gepackten Profile (Array-Ebenen). | – | Ebenenanzahl | – |
| `double peakCandela(int layer)` | Liefert die Spitzen-Lichtstärke in Candela für die angegebene Profil-Ebene. | `layer`: Ebenenindex in `[0, layerCount)` | Spitzen-Candela | – |
| `float[] texelDataCopy()` | Liefert eine Kopie der eng gepackten `R32F`-Texeldaten aller Ebenen für den Textur-Upload. | – | Float-Array der Länge `layerCount * horizontalResolution * verticalResolution` | – |
| `double sampleNormalized(int layer, double verticalDeg, double horizontalDeg)` | Tastet die normierte Profil-Intensität in `[0, 1]` bilinear aus der angegebenen Ebene ab. | `layer`: Ebenenindex<br>`verticalDeg`: Vertikalwinkel in Grad (`0°..180°`)<br>`horizontalDeg`: Horizontalwinkel in Grad (`0°..360°`) | normierte Intensität in `[0, 1]` | – |
| `double sampleCandela(int layer, double verticalDeg, double horizontalDeg)` | Tastet die Lichtstärke in Candela über die gepackte Profil-Textur ab. | `layer`: Ebenenindex<br>`verticalDeg`: Vertikalwinkel in Grad<br>`horizontalDeg`: Horizontalwinkel in Grad | Lichtstärke in Candela | – |
| `double modulateIlluminanceLux(int layer, double dirX, double dirY, double dirZ, double axisX, double axisY, double axisZ, double rightX, double rightY, double rightZ, double distanceMeters)` | Moduliert ein Punkt- oder Spotlight anhand des gepackten IES-Profils und liefert die Beleuchtungsstärke in Lux im Abstand `distanceMeters`. | `layer`: Profil-Ebene<br>`dirX`: normierter Richtungsvektor vom Licht zum Punkt (X)<br>`dirY`: normierter Richtungsvektor vom Licht zum Punkt (Y)<br>`dirZ`: normierter Richtungsvektor vom Licht zum Punkt (Z)<br>`axisX`: Abstrahlachse (Nadir) des Lichts (X)<br>`axisY`: Abstrahlachse (Nadir) des Lichts (Y)<br>`axisZ`: Abstrahlachse (Nadir) des Lichts (Z)<br>`rightX`: lokale 0°-Referenzachse senkrecht zur Abstrahlachse (X)<br>`rightY`: lokale 0°-Referenzachse senkrecht zur Abstrahlachse (Y)<br>`rightZ`: lokale 0°-Referenzachse senkrecht zur Abstrahlachse (Z)<br>`distanceMeters`: Abstand zum Licht in Metern (`> 0`) | modulierte Beleuchtungsstärke in Lux | – |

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
