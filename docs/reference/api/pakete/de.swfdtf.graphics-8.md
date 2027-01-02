# `de.swfdtf.graphics`: Material3D bis ObjectMotionBlurPass.GlPass

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `MaterialDomain`

```text
final enum MaterialDomain
```

Material-Domänen, Blend-Modi, Master-Knoten-Definitionen und automatische Render-Queue-Zuordnung (`#4676`). Jede Domäne definiert die zulässigen Blend-Modi, ihren zugehörigen Master-Knoten (`MasterNodeSpec`) und wählt über `defaultQueue(BlendMode)` automatisch die passende `RenderQueue`: Post-Process-Materialien landen stets im `RenderQueue#POST_STACK`, Decal-Materialien im `RenderQueue#DECAL_PASS`, UI-Materialien im `RenderQueue#UI_OVERLAY` und Sprite-Materialien in der `RenderQueue#SPRITE_LAYER`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SURFACE` | Physikalisch beleuchtete 3D-Oberfläche (PBR-G-Buffer / Forward+). |
| `UNLIT` | Unbeleuchtete 3D-Oberfläche (Emission, Skybox, VFX-Meshes). |
| `DECAL` | Projiziertes Oberflächen-Decal auf bestehende G-Buffer-Geometrie. |
| `POST_PROCESS` | Vollbild-Nachbearbeitung im Post-Processing-Stack. |
| `UI` | Benutzeroberflächen-Material im Screen-/HUD-Overlay. |
| `SPRITE` | 2D-Sprite-Material für Bühnenfiguren, Kacheln und 2D-Effekte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialDomain[] values()` | – | – | – | – |
| `static MaterialDomain valueOf(String name)` | – | `name` | – | – |
| `MaterialDomain.MasterNodeSpec masterNode()` | Liefert die Master-Knoten-Spezifikation für diese Domäne. | – | Master-Knoten-Beschreibung | – |
| `Set<MaterialDomain.BlendMode> supportedBlendModes()` | Liefert alle in dieser Domäne erlaubten Blend-Modi. | – | unveränderliche Menge der unterstützten Blend-Modi | – |
| `boolean supportsBlendMode(MaterialDomain.BlendMode blendMode)` | Prüft, ob ein Blend-Modus in dieser Domäne zulässig ist. | `blendMode`: zu prüfender Blend-Modus | `true`, wenn unterstützt | – |
| `MaterialDomain.RenderQueue defaultQueue(MaterialDomain.BlendMode blendMode)` | Wählt automatisch die Render-Queue für diese Domäne und den angegebenen Blend-Modus. | `blendMode`: gewählter Blend-Modus | Ziel-Render-Queue | `IllegalArgumentException`: wenn der Blend-Modus für diese Domäne ungültig ist |
| `boolean writesDepth(MaterialDomain.BlendMode blendMode)` | Gibt an, ob Materialien dieser Domäne bei dem angegebenen Blend-Modus in den Tiefenpuffer schreiben. | `blendMode`: gewählter Blend-Modus | `true`, wenn Depth-Write aktiv ist | – |

## `MaterialDomain.BlendMode`

```text
static final enum MaterialDomain.BlendMode
```

Mischmodus eines Materials.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPAQUE` | Vollständig deckend, Tiefenschreibzugriff aktiv. |
| `MASKED` | Alpha-Test / Cutout ohne Teiltransparenz. |
| `TRANSLUCENT` | Standard-Alpha-Blending (`srcAlpha, 1 - srcAlpha`). |
| `ADDITIVE` | Additives Licht-Blending (`srcAlpha, 1`). |
| `MODULATE` | Multiplikatives Abdunkeln (`dstColor, 0`). |
| `PREMULTIPLIED_ALPHA` | Vormultipliziertes Alpha (`1, 1 - srcAlpha`) für 2D/UI. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialDomain.BlendMode[] values()` | – | – | – | – |
| `static MaterialDomain.BlendMode valueOf(String name)` | – | `name` | – | – |

## `MaterialDomain.MasterNodeInput`

```text
static final record MaterialDomain.MasterNodeInput
```

Eingangsport eines Domänen-Master-Knotens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Portname |
| `valueType` | `String` | Typbezeichnung (z. B. `FLOAT3`) |
| `required` | `boolean` | ob der Port belegt sein muss |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MasterNodeInput(String name, String valueType, boolean required)` | Prüft Name und Typ auf Nicht-Null. | `name`<br>`valueType`<br>`required` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String valueType()` | – | – | – | – |
| `boolean required()` | – | – | – | – |

## `MaterialDomain.MasterNodeSpec`

```text
static final record MaterialDomain.MasterNodeSpec
```

Beschreibung des Master-Knotens einer Material-Domäne.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `domain` | `MaterialDomain` | zugehörige Domäne |
| `nodeKind` | `String` | Knotentyp im Shader-Graph |
| `inputs` | `List<MaterialDomain.MasterNodeInput>` | Eingangsports des Master-Knotens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MasterNodeSpec(MaterialDomain domain, String nodeKind, List<MaterialDomain.MasterNodeInput> inputs)` | Prüft die Komponenten und kopiert die Eingangsliste defensiv. | `domain`<br>`nodeKind`<br>`inputs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MaterialDomain domain()` | – | – | – | – |
| `String nodeKind()` | – | – | – | – |
| `List<MaterialDomain.MasterNodeInput> inputs()` | – | – | – | – |

## `MaterialDomain.MaterialDescriptor`

```text
static final record MaterialDomain.MaterialDescriptor
```

Deskriptor eines Materials mit Domäne und Blend-Modus.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Materialname |
| `domain` | `MaterialDomain` | Material-Domäne |
| `blendMode` | `MaterialDomain.BlendMode` | Mischmodus (muss von `domain` unterstützt werden) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialDescriptor(String name, MaterialDomain domain, MaterialDomain.BlendMode blendMode)` | Validiert Name, Domäne und die Verträglichkeit des Blend-Modus. | `name`<br>`domain`<br>`blendMode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialDomain.RenderQueue resolveQueue()` | Ermittelt die automatische Render-Queue für dieses Material. | – | Ziel-Render-Queue | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `MaterialDomain domain()` | – | – | – | – |
| `MaterialDomain.BlendMode blendMode()` | – | – | – | – |

## `MaterialDomain.QueueRouter`

```text
static final class MaterialDomain.QueueRouter
```

Verteilt Materialien anhand ihrer Domäne und ihres Blend-Modus automatisch in Render-Queues.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueRouter(Collection<MaterialDomain.MaterialDescriptor> materials)` | Erzeugt einen Router und ordnet die übergebenen Materialien direkt ein. | `materials`: einzuordnende Materialien | – |
| `QueueRouter()` | Erzeugt einen leeren Queue-Router. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialDomain.RenderQueue register(MaterialDomain.MaterialDescriptor material)` | Ordnet ein einzelnes Material seiner automatischen Render-Queue zu. | `material`: Materialdeskriptor | zugewiesene Render-Queue | `IllegalArgumentException`: bei doppeltem Materialnamen |
| `List<MaterialDomain.MaterialDescriptor> materialsIn(MaterialDomain.RenderQueue queue)` | Liefert alle Materialien einer bestimmten Render-Queue in Einfügereihenfolge. | `queue`: Ziel-Queue | unveränderliche Materialliste | – |
| `MaterialDomain.RenderQueue queueOf(String materialName)` | Liefert die zugeordnete Render-Queue eines registrierten Materials. | `materialName`: Materialname | zugewiesene Queue oder `null`, falls unbekannt | – |
| `List<MaterialDomain.RenderQueue> activeQueuesInOrder()` | Liefert alle belegten Queues in Ausführungsreihenfolge. | – | unveränderliche Liste der aktiven Queues | – |

## `MaterialDomain.RenderQueue`

```text
static final enum MaterialDomain.RenderQueue
```

Ziel-Render-Queue in aufsteigender Ausführungsreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPAQUE_GEOMETRY` | Deckende 3D-Geometrie. |
| `ALPHA_TEST` | Alpha-getestete 3D-Geometrie (Cutout). |
| `DECAL_PASS` | Deferred-/Forward-Decal-Pass auf bereits gezeichneter Geometrie. |
| `TRANSPARENT_GEOMETRY` | Sortierte transparente 3D-Geometrie. |
| `POST_STACK` | Post-Processing-Stack nach dem Szenen-Rendering. |
| `SPRITE_LAYER` | 2D-Sprite-Ebene. |
| `UI_OVERLAY` | UI- und HUD-Overlay als letzter Schritt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialDomain.RenderQueue[] values()` | – | – | – | – |
| `static MaterialDomain.RenderQueue valueOf(String name)` | – | `name` | – | – |
| `int sortOrder()` | Liefert die numerische Sortierpriorität der Queue. | – | Sortierwert (kleinere Werte laufen früher) | – |

## `MaterialInstance`

```text
final class MaterialInstance
```

Material-Instanz-System mit Parameter-Overrides (`#4638`): trennt das Material-Template (Shader-Graph) von Instanzen mit überschriebenen Skalaren, Farben und Texturen, die in einem bindless Material-SSBO landen. Ein `Template` beschreibt den Shader (`ShaderGraphCompiler.Result`) und die Parameter mit Standardwerten. Der `Store` registriert ein Template einmal (= genau eine Pipeline, gleich viele Instanzen) und hält den CPU-Spiegel des Material-SSBO. Jede neue Instanz zeigt zunächst auf den gemeinsamen Standard-Datensatz des Templates (kein eigener SSBO-Platz, kein Upload). Der erste Override legt einen eigenen Datensatz an (Copy-on-Write); `Store#flush()` lädt genau einen Upload pro geänderter Instanz hoch, unabhängig davon, wie viele Parameter sich geändert haben. Die Shader lesen die Parameter über den Datensatz-Index (bindless: ein Index statt Descriptor-Sets). Layout eines Datensatzes (std430-artig): `float`/Textur-Index 4 Byte, `vec2` 8 Byte ausgerichtet, `vec3`/`vec4`/Farbe 16 Byte ausgerichtet; Datensatzgröße auf 16 Byte aufgerundet. Der Upload geht über `Sink` (echter Puffer-Upload, im Test ein Zähler).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MaterialInstance.Template template()` | Template der Instanz. | – | Template | – |
| `int recordIndex()` | Index des Datensatzes im Material-SSBO (Slot, nicht Byte-Offset). | – | Slot-Index | – |
| `int pipelineId()` | Pipeline-Id des Templates. | – | Pipeline-Id | – |
| `MaterialInstance set(String param, float... values)` | Überschreibt einen Skalar-, Vektor- oder Farbparameter. | `param`: Parametername<br>`values`: Werte (`kind.components()` Stück) | diese Instanz | – |
| `MaterialInstance setTexture(String param, int bindlessIndex)` | Überschreibt einen Textur-Parameter mit einem Bindless-Index. | `param`: Parametername<br>`bindlessIndex`: Index im Bindless-Heap | diese Instanz | – |

## `MaterialInstance.Param`

```text
static final record MaterialInstance.Param
```

Parameter eines Templates.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `kind` | `MaterialInstance.ParamKind` | Art |
| `defaults` | `float[]` | Standardwerte (`kind.components()` Werte; bei `TEXTURE` der Standard-Texturindex) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Param(String name, MaterialInstance.ParamKind kind, float[] defaults)` | Prüft und kopiert die Standardwerte. | `name`: Name<br>`kind`: Art<br>`defaults`: Standardwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `MaterialInstance.ParamKind kind()` | – | – | – | – |
| `float[] defaults()` | – | – | – | – |

## `MaterialInstance.ParamKind`

```text
static final enum MaterialInstance.ParamKind
```

Art eines Parameters.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | Skalar. |
| `VEC2` | `vec2`. |
| `VEC3` | `vec3`. |
| `VEC4` | `vec4`. |
| `COLOR` | RGBA-Farbe (wie `vec4`). |
| `TEXTURE` | Bindless-Texturindex (`uint`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MaterialInstance.ParamKind[] values()` | – | – | – | – |
| `static MaterialInstance.ParamKind valueOf(String name)` | – | `name` | – | – |
| `int components()` | Anzahl der Komponenten. | – | 1..4 | – |

## `MaterialInstance.Sink`

```text
static interface MaterialInstance.Sink
```

Ziel der SSBO-Uploads (`glBufferSubData`/`vkCmdCopyBuffer`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(long byteOffset, ByteBuffer data)` | Lädt Bytes in den Material-SSBO. | `byteOffset`: Ziel-Offset im SSBO<br>`data`: Daten (`remaining()` Bytes) | – | – |

## `MaterialInstance.Store`

```text
static final class MaterialInstance.Store
```

Material-SSBO: CPU-Spiegel, Slot-Verwaltung, Pipeline-Registrierung und Upload-Zähler.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Store(int maxSlots, int stride, MaterialInstance.Sink sink)` | Erzeugt den Store. | `maxSlots`: Zahl der Datensätze im Material-SSBO<br>`stride`: Größe eines Datensatzes in Bytes (Vielfaches von 16, mindestens jede Template-Größe)<br>`sink`: Ziel der Uploads | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int register(MaterialInstance.Template template)` | Registriert ein Template: legt seine Pipeline (je verschiedenem Shader genau eine) und den Standard-Datensatz an. | `template`: Template | Pipeline-Id | `IllegalArgumentException`: wenn der Datensatz des Templates größer als der Stride ist |
| `MaterialInstance instantiate(MaterialInstance.Template template)` | Erzeugt eine Instanz, die zunächst den Standard-Datensatz des Templates teilt. | `template`: registriertes Template | Instanz | `IllegalStateException`: wenn das Template nicht registriert ist |
| `int flush()` | Lädt die Standard-Datensätze neu registrierter Templates (je Template ein Upload) und je geänderter Instanz genau einen Datensatz hoch. | – | Zahl der Uploads dieses Aufrufs | – |
| `int pipelineCount()` | Anzahl der erzeugten Pipelines (eine je verschiedenem Template-Shader). | – | Pipeline-Zahl | – |
| `long uploadCount()` | Gesamtzahl der SSBO-Uploads seit Erzeugung. | – | Uploads | – |
| `long uploadedBytes()` | Gesamtzahl der hochgeladenen Bytes. | – | Bytes | – |
| `ByteBuffer record(MaterialInstance instance)` | Liest den CPU-Spiegel des Datensatzes einer Instanz. | `instance`: Instanz | Kopie des Datensatzes (`stride` Bytes) | – |

## `MaterialInstance.Template`

```text
static final class MaterialInstance.Template
```

Material-Template: Shader-Graph, Parameter und Datensatz-Layout.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Template(String name, ShaderGraphCompiler.Result shader, List<MaterialInstance.Param> params)` | Erzeugt ein Template. | `name`: Name<br>`shader`: kompilierter Shader-Graph<br>`params`: Parameter (eindeutige Namen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name des Templates. | – | Name | – |
| `ShaderGraphCompiler.Result shader()` | Shader des Templates. | – | kompilierter Shader-Graph | – |
| `int recordSize()` | Datensatzgröße im SSBO. | – | Bytes (Vielfaches von 16) | – |
| `int offsetOf(String param)` | Byte-Offset eines Parameters im Datensatz. | `param`: Parametername | Offset | `IllegalArgumentException`: bei unbekanntem Parameter |

## `MeasureTape3D`

```text
final class MeasureTape3D
```

Messband und Winkelmesser für den 3D-Szenen-Viewport (Kapitel 4, `#1779`). Misst metrische Abstände, Höhen und Neigungswinkel zwischen Raycast-Treffern auf orientierte Quader. Quader besitzen orthonormale Achsen und positive Halbkantenlängen, damit sind Rotation und Skalierung abgedeckt. Alle Rechnungen laufen in doppelter Genauigkeit; die Einheit ist Meter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXACT_TOLERANCE_METERS` | `double` | `0.001` | Toleranz in Metern, mit der gemessene Abstände zwischen Raycast-Treffern exakt sein müssen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<MeasureTape3D.Hit> raycast(MeasureTape3D.Ray ray, MeasureTape3D.Box box)` | Schneidet einen Strahl mit einem orientierten Quader (Slab-Test im lokalen Quadersystem). Nur Treffer vor dem Strahlursprung zählen. Liegt der Ursprung im Quader oder verfehlt der Strahl ihn, ist das Ergebnis leer. | `ray`: Strahl<br>`box`: Quader | der vorderste Treffer, falls vorhanden | – |
| `static Optional<MeasureTape3D.Hit> nearestHit(MeasureTape3D.Ray ray, List<MeasureTape3D.Box> boxes)` | Liefert den vordersten Treffer über mehrere Quader. | `ray`: Strahl<br>`boxes`: Messziele | der nächste Treffer, falls vorhanden | – |
| `static double distance(Vec3 a, Vec3 b)` | Euklidischer Abstand zweier Punkte in Metern. | `a`: erster Punkt<br>`b`: zweiter Punkt | Abstand | – |
| `static double height(Vec3 from, Vec3 to)` | Höhenunterschied entlang der Welt-Y-Achse, etwa für Türhöhen. | `from`: unterer Punkt<br>`to`: oberer Punkt | absoluter Höhenunterschied in Metern | – |
| `static double angleDegrees(Vec3 a, Vec3 vertex, Vec3 c)` | Winkel am Scheitelpunkt zwischen den Strecken zu `a` und `c`. | `a`: erster Endpunkt<br>`vertex`: Scheitelpunkt<br>`c`: zweiter Endpunkt | Winkel in Grad im Bereich 0 bis 180 | – |
| `static double inclinationDegrees(Vec3 from, Vec3 to)` | Neigungswinkel einer Strecke gegen die horizontale Ebene (XZ). | `from`: Startpunkt<br>`to`: Endpunkt | Neigung in Grad im Bereich 0 bis 90 | – |

## `MeasureTape3D.Box`

```text
static final record MeasureTape3D.Box
```

Orientierter Quader als Messziel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `center` | `Vec3` | Mittelpunkt in Weltkoordinaten |
| `axisX` | `Vec3` | normierte lokale X-Achse |
| `axisY` | `Vec3` | normierte lokale Y-Achse |
| `axisZ` | `Vec3` | normierte lokale Z-Achse |
| `halfExtents` | `Vec3` | positive Halbkantenlängen entlang der drei Achsen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Box(Vec3 center, Vec3 axisX, Vec3 axisY, Vec3 axisZ, Vec3 halfExtents)` | Prüft Achsen und Halbkanten. | `center`<br>`axisX`<br>`axisY`<br>`axisZ`<br>`halfExtents` | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Achsen nicht orthonormal oder die Halbkanten nicht positiv sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MeasureTape3D.Box axisAligned(Vec3 center, Vec3 halfExtents)` | Achsenparalleler Quader. | `center`: Mittelpunkt<br>`halfExtents`: Halbkanten | der Quader | – |
| `static MeasureTape3D.Box yawRotated(Vec3 center, double yawRadians, Vec3 halfExtents)` | Quader, um die Welt-Y-Achse gedreht. | `center`: Mittelpunkt<br>`yawRadians`: Drehung um die Y-Achse in Radiant<br>`halfExtents`: Halbkanten in lokalen Koordinaten | der Quader | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 center()` | – | – | – | – |
| `Vec3 axisX()` | – | – | – | – |
| `Vec3 axisY()` | – | – | – | – |
| `Vec3 axisZ()` | – | – | – | – |
| `Vec3 halfExtents()` | – | – | – | – |

## `MeasureTape3D.Hit`

```text
static final record MeasureTape3D.Hit
```

Raycast-Treffer auf einem Quader.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `box` | `MeasureTape3D.Box` | getroffener Quader |
| `distance` | `double` | Abstand entlang des Strahls ab dessen Ursprung in Metern |
| `point` | `Vec3` | Trefferpunkt in Weltkoordinaten |
| `normal` | `Vec3` | Flächennormale am Treffer, zeigt vom Quader weg |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(MeasureTape3D.Box box, double distance, Vec3 point, Vec3 normal)` | – | `box`<br>`distance`<br>`point`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MeasureTape3D.Box box()` | – | – | – | – |
| `double distance()` | – | – | – | – |
| `Vec3 point()` | – | – | – | – |
| `Vec3 normal()` | – | – | – | – |

## `MeasureTape3D.Ray`

```text
static final record MeasureTape3D.Ray
```

Strahl für den Viewport-Raycast. Die Richtung wird beim Erzeugen normiert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `origin` | `Vec3` | Startpunkt in Weltkoordinaten |
| `direction` | `Vec3` | Richtung, darf nicht null-lang sein |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ray(Vec3 origin, Vec3 direction)` | Normiert die Richtung. | `origin`<br>`direction` | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Richtung die Länge null hat |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vec3 origin()` | – | – | – | – |
| `Vec3 direction()` | – | – | – | – |

## `Mesh3D`

```text
final class Mesh3D
```

3D geometry mesh container supporting procedural primitives (plane, cube, sphere, cylinder), Wavefront `.obj`/`.mtl` and binary glTF 2.0 (`.glb`) loading, multi-material `SubMesh` groups, automatic AABB/bounding-sphere computation, MikkTSpace-style orthogonal tangent generation, smooth average normals for gap-free toon outlines, and frame-budgeted async upload.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh3D(String name, float[] positions, float[] normals, float[] uvs, int[] indices, List<Mesh3D.SubMesh> subMeshes, Map<String, Material3D> parsedMaterials)` | Constructs a validated `Mesh3D` with automatic tangent, smooth-normal, and bounding computation. | `name`: mesh identifier<br>`positions`: vertex XYZ triplets (`vertexCount * 3`)<br>`normals`: vertex normal XYZ triplets (nullable; defaults to +Y)<br>`uvs`: vertex UV pairs (`vertexCount * 2`, nullable)<br>`indices`: triangle index list (divisible by 3)<br>`subMeshes`: optional multi-material submesh groups<br>`parsedMaterials`: optional material map loaded from `.mtl` or `.glb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Mesh3D createPlane(float width, float depth)` | Generates a unit XZ plane mesh with exact normalized normals and tangents. | `width`: width along X<br>`depth`: depth along Z | plane `Mesh3D` | – |
| `static Mesh3D createCube(float size)` | Generates a unit box/cube mesh centered at the origin with outward face normals and UVs. | `size`: edge length (`> 0`) | cube `Mesh3D` | – |
| `static Mesh3D createSphere(float radius, int rings, int sectors)` | Generates a UV-mapped sphere primitive centered at origin. | `radius`: sphere radius (`> 0`)<br>`rings`: latitude rings (`>= 4`)<br>`sectors`: longitude sectors (`>= 6`) | sphere `Mesh3D` | – |
| `static Mesh3D createCylinder(float radius, float height, int segments)` | Generates a vertical cylinder primitive centered at origin with unit-length side normals. | `radius`: cylinder radius (`> 0`)<br>`height`: cylinder height (`> 0`)<br>`segments`: radial segments (`>= 6`) | cylinder `Mesh3D` | – |
| `static Mesh3D parseObj(String objSource, String mtlSource, String meshName)` | Parses a Wavefront `.obj` string with optional `.mtl` material definitions cleanly headlessly. | `objSource`: contents of the `.obj` file<br>`mtlSource`: optional contents of sibling `.mtl` file (nullable)<br>`meshName`: diagnostic mesh name | parsed `Mesh3D` with multi-material submeshes | – |
| `static Mesh3D loadObj(Path objPath)` | Loads a Wavefront `.obj` file from disk and automatically loads any referenced sibling `mtllib`. | `objPath`: path to `.obj` file | loaded `Mesh3D` | `IOException`: if file reading fails |
| `static Mesh3D parseGlb(byte[] glbBytes, String meshName)` | Parses a binary glTF 2.0 (`.glb`) container byte array extracting its header, JSON chunk, and binary vertex position/normal/UV/index slices without heavy external dependencies. | `glbBytes`: raw binary glTF 2.0 bytes<br>`meshName`: diagnostic mesh name | parsed `Mesh3D` | – |
| `static Mesh3D loadGlb(Path glbPath)` | Reads and parses a `.glb` file from disk. | `glbPath`: path to binary `.glb` file | loaded `Mesh3D` | `IOException`: if reading fails |
| `static float[] computeTangents(float[] pos, float[] norm, float[] uv, int[] indices)` | Computes MikkTSpace-style orthogonal vertex tangents `(tx, ty, tz, sign)` per vertex. | `pos`: position XYZ array<br>`norm`: normal XYZ array<br>`uv`: UV array<br>`indices`: triangle index list | 4-component tangent array per vertex | – |
| `static float[] computeSmoothNormals(float[] pos, float[] norm)` | Averages coincident-position normals across split hard edges so inverted-hull Toon outlines never tear apart at sharp cube corners. | `pos`: vertex positions<br>`norm`: vertex normals | smoothed average normals per vertex | – |
| `String getName()` | Returns mesh identifier. | – | mesh name | – |
| `int getVertexCount()` | Returns total vertex count. | – | vertex count | – |
| `int getTriangleCount()` | Returns triangle count. | – | triangle count | – |
| `float[] getPositions()` | Returns a copy of XYZ positions. | – | vertex positions | – |
| `float[] getNormals()` | Returns a copy of XYZ normals. | – | vertex normals | – |
| `float[] getUvs()` | Returns a copy of UV coordinates. | – | vertex UVs | – |
| `float[] getTangents()` | Returns a copy of orthogonal XYZW tangents. | – | vertex tangents | – |
| `float[] getSmoothNormals()` | Returns a copy of smooth averaged outline normals. | – | smooth outline normals | – |
| `int[] getIndices()` | Returns a copy of triangle indices. | – | triangle indices | – |
| `List<Mesh3D.SubMesh> getSubMeshes()` | Returns multi-material submesh ranges. | – | unmodifiable list of `SubMesh` | – |
| `Map<String, Material3D> getParsedMaterials()` | Returns parsed materials embedded or referenced alongside the mesh. | – | material map | – |
| `Mesh3D.BoundingBox3D getBoundingBox()` | Returns axis-aligned bounding box. | – | `BoundingBox3D` | – |
| `Mesh3D.BoundingSphere3D getBoundingSphere()` | Returns enclosing bounding sphere. | – | `BoundingSphere3D` | – |

## `Mesh3D.BoundingBox3D`

```text
static final record Mesh3D.BoundingBox3D
```

Immutable axis-aligned 3D bounding box.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minX` | `float` | minimum X |
| `minY` | `float` | minimum Y |
| `minZ` | `float` | minimum Z |
| `maxX` | `float` | maximum X |
| `maxY` | `float` | maximum Y |
| `maxZ` | `float` | maximum Z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoundingBox3D(float minX, float minY, float minZ, float maxX, float maxY, float maxZ)` | – | `minX`<br>`minY`<br>`minZ`<br>`maxX`<br>`maxY`<br>`maxZ` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean intersects(Mesh3D.BoundingBox3D o)` | Tests intersection between this AABB and another AABB. | `o`: other bounding box | `true` if overlapping on all 3 axes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float minX()` | – | – | – | – |
| `float minY()` | – | – | – | – |
| `float minZ()` | – | – | – | – |
| `float maxX()` | – | – | – | – |
| `float maxY()` | – | – | – | – |
| `float maxZ()` | – | – | – | – |

## `Mesh3D.BoundingSphere3D`

```text
static final record Mesh3D.BoundingSphere3D
```

Immutable 3D bounding sphere centered around the mesh bounds.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `centerX` | `float` | center X |
| `centerY` | `float` | center Y |
| `centerZ` | `float` | center Z |
| `radius` | `float` | enclosing radius (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoundingSphere3D(float centerX, float centerY, float centerZ, float radius)` | – | `centerX`<br>`centerY`<br>`centerZ`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float centerX()` | – | – | – | – |
| `float centerY()` | – | – | – | – |
| `float centerZ()` | – | – | – | – |
| `float radius()` | – | – | – | – |

## `Mesh3D.MeshUploadQueue`

```text
static final class Mesh3D.MeshUploadQueue
```

Frame-budgeted incremental mesh upload scheduler capping GPU upload work per frame (default `2.0 ms`) to avoid frame hitches when streaming 3D sectors.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MeshUploadQueue()` | Creates a queue with default `2.0 ms` per-frame budget. | – | – |
| `MeshUploadQueue(double maxFrameBudgetMs)` | Creates a queue with an explicit per-frame upload time budget. | `maxFrameBudgetMs`: time budget in milliseconds (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enqueue(Mesh3D mesh)` | Enqueues a mesh for budgeted upload preparation. | `mesh`: 3D mesh to prepare | – | – |
| `int processFrameBudget()` | Processes pending uploads until empty or the per-frame budget expires. | – | number of meshes processed in this frame slice | – |
| `int getPendingCount()` | Returns remaining queued meshes. | – | queued count | – |
| `int getUploadedCount()` | Returns total processed meshes so far. | – | uploaded count | – |
| `double getMaxFrameBudgetMs()` | Returns configured per-frame upload budget in ms. | – | budget ms | – |

## `Mesh3D.SubMesh`

```text
static final record Mesh3D.SubMesh
```

Sub-range of triangle indices bound to a named material slot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `materialName` | `String` | assigned material name |
| `firstIndex` | `int` | starting element offset in `getIndices()` |
| `indexCount` | `int` | number of triangle indices in this submesh |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubMesh(String materialName, int firstIndex, int indexCount)` | – | `materialName`<br>`firstIndex`<br>`indexCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String materialName()` | – | – | – | – |
| `int firstIndex()` | – | – | – | – |
| `int indexCount()` | – | – | – | – |

## `MeshIndirectDrawer`

```text
final class MeshIndirectDrawer
```

Zeichnet viele Meshes eines Material-Archetyps aus gemeinsamen Puffern: mit `glMultiDrawElementsIndirect`, sonst als CPU-Schleife mit `glDrawElementsBaseVertex` (`#1672`). VAO samt Indexpuffer und Programm bindet der Aufrufer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COMMAND_INTS` | `int` | `5` | Ints je `DrawElementsIndirectCommand`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MeshIndirectDrawer()` | Prüft die Fähigkeit des aktuellen Kontexts einmalig. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean usesIndirect()` | Gibt an, ob der Indirect-Pfad genutzt wird. | – | `true` mit Multi-Draw-Indirect | – |
| `static int[] commands(List<MeshIndirectDrawer.Draw> draws)` | Baut die Indirect-Commands (`count, instanceCount, firstIndex, baseVertex, baseInstance`). | `draws`: Meshes | Command-Daten | – |
| `int draw(List<MeshIndirectDrawer.Draw> draws)` | Zeichnet die Meshes (32-Bit-Indizes, Dreiecke). | `draws`: Meshes | abgesetzte Draw-Aufrufe | – |

## `MeshIndirectDrawer.Draw`

```text
static final record MeshIndirectDrawer.Draw
```

Ein sichtbares Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `indexCount` | `int` | Indexzahl |
| `firstIndex` | `int` | erster Index |
| `baseVertex` | `int` | Vertex-Offset |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Draw(int indexCount, int firstIndex, int baseVertex)` | – | `indexCount`<br>`firstIndex`<br>`baseVertex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int indexCount()` | – | – | – | – |
| `int firstIndex()` | – | – | – | – |
| `int baseVertex()` | – | – | – | – |

## `MeshletMesh`

```text
final class MeshletMesh
```

Zerlegt ein Mesh beim Import in Meshlets mit höchstens 64 Vertices samt Bounding-Sphere und Normalenkegel, damit abgewandte Gruppen vor dem Draw-Call entfallen (`#1734`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_VERTICES` | `int` | `64` | Höchstzahl verschiedener Vertices je Meshlet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MeshletMesh build(Mesh3D mesh)` | Zerlegt ein Mesh (Dreiecke gegen den Uhrzeigersinn = Vorderseite). | `mesh`: Quelle | Meshlets | – |
| `int[] indices()` | `{@return Dreiecksindizes, nach Meshlets gruppiert}` | – | – | – |
| `List<MeshletMesh.Meshlet> meshlets()` | `{@return Meshlets}` | – | – | – |
| `List<MeshletMesh.Meshlet> visible(Vec3 eye)` | Wählt die sichtbaren Meshlets für einen Augpunkt im Objektraum. | `eye`: Kameraposition | nicht abgewandte Meshlets (Bereiche für `glMultiDrawElements`) | – |

## `MeshletMesh.Meshlet`

```text
static final record MeshletMesh.Meshlet
```

Ein Meshlet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `firstIndex` | `int` | erster Index in `indices()` |
| `indexCount` | `int` | Zahl der Indizes |
| `vertexCount` | `int` | verschiedene Vertices |
| `center` | `Vec3` | Mittelpunkt der Kugel |
| `radius` | `double` | Radius der Kugel |
| `axis` | `Vec3` | Kegelachse |
| `halfAngle` | `double` | halber Öffnungswinkel der Normalen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Meshlet(int firstIndex, int indexCount, int vertexCount, Vec3 center, double radius, Vec3 axis, double halfAngle)` | – | `firstIndex`<br>`indexCount`<br>`vertexCount`<br>`center`<br>`radius`<br>`axis`<br>`halfAngle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isBackfacing(Vec3 eye)` | Konservativer Test: true nur, wenn alle Dreiecke vom Augpunkt abgewandt sind. | `eye`: Kameraposition | ob das Meshlet entfallen darf | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int firstIndex()` | – | – | – | – |
| `int indexCount()` | – | – | – | – |
| `int vertexCount()` | – | – | – | – |
| `Vec3 center()` | – | – | – | – |
| `double radius()` | – | – | – | – |
| `Vec3 axis()` | – | – | – | – |
| `double halfAngle()` | – | – | – | – |

## `MeshSlicer`

```text
final class MeshSlicer
```

Schneidet geschlossene 3D-Dreiecksmeshes an Ebenen und schließt die Schnittflächen mit UV-Deckeln (`#1723`); Voronoi-Zerlegung entsteht durch wiederholtes Schneiden an Mittelsenkrechten-Ebenen. Eckpunkte werden positionsgleich verschweißt, Schnittpunkte je Kante nur einmal erzeugt. Konvexe und einfach konkave Querschnitte (auch mehrere getrennte Schleifen) sind abgedeckt; Querschnitte mit Löchern (Schleife in Schleife) werden mit `UnsupportedOperationException` abgelehnt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MeshSlicer.Piece weld(float[] positions, int[] indices, float[] uvs)` | Baut ein verschweißtes Ausgangsmesh. | `positions`: Positionen `x,y,z`<br>`indices`: Dreiecks-Indizes<br>`uvs`: `u,v` je Position oder `null` | verschweißtes Mesh | – |
| `static MeshSlicer.Cut slice(MeshSlicer.Piece mesh, double nx, double ny, double nz, double d)` | Schneidet ein geschlossenes Mesh an der Ebene `n·x = d`. | `mesh`: Ausgangsmesh<br>`nx`: Normale X<br>`ny`: Normale Y<br>`nz`: Normale Z<br>`d`: Ebenenabstand | beide Teile | – |
| `static List<MeshSlicer.Piece> shatter(MeshSlicer.Piece mesh, List<double[]> sites)` | Voronoi-Zerlegung: je Keim die Zelle aus dem Mesh herausschneiden. | `mesh`: geschlossenes Mesh<br>`sites`: Keime `{x,y,z}` | nichtleere Scherben | – |

## `MeshSlicer.Cut`

```text
static final record MeshSlicer.Cut
```

Ergebnis eines Schnitts; eine leere Seite ist `null`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positive` | `MeshSlicer.Piece` | Teil auf der Normalenseite |
| `negative` | `MeshSlicer.Piece` | Teil auf der Gegenseite |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Cut(MeshSlicer.Piece positive, MeshSlicer.Piece negative)` | – | `positive`<br>`negative` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `MeshSlicer.Piece positive()` | – | – | – | – |
| `MeshSlicer.Piece negative()` | – | – | – | – |

## `MeshSlicer.Piece`

```text
static final record MeshSlicer.Piece
```

Mesh mit UVs je Dreiecks-Ecke.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `double[]` | verschweißte Positionen `x,y,z` |
| `indices` | `int[]` | Dreiecks-Indizes (außen gegen den Uhrzeigersinn) |
| `cornerUvs` | `double[]` | `u,v` je Index, gleiche Reihenfolge wie `indices` |
| `capFirstTriangle` | `int` | erstes Deckel-Dreieck des letzten Schnitts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Piece(double[] positions, int[] indices, double[] cornerUvs, int capFirstTriangle)` | – | `positions`<br>`indices`<br>`cornerUvs`<br>`capFirstTriangle` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int triangleCount()` | Anzahl Dreiecke. | – | Anzahl | – |
| `boolean isWatertight()` | Prüft, ob jede gerichtete Kante genau eine Gegenkante hat (geschlossene, orientierte Mannigfaltigkeit). | – | `true`, wenn wasserdicht | – |
| `double volume()` | Eingeschlossenes Volumen (Divergenzsatz). | – | Volumen, positiv bei Außenorientierung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double[] positions()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `double[] cornerUvs()` | – | – | – | – |
| `int capFirstTriangle()` | – | – | – | – |

## `MipmapGenerator`

```text
final class MipmapGenerator
```

Gammakorrekte Mipmap-Erzeugung beim Import (`#5649`). Gefiltert wird im linearen Farbraum (sRGB-Dekodierung vor, -Kodierung nach dem Filtern) mit einem separierbaren Kaiser-gefensterten Sinc. Die Farbe wird mit Alpha gewichtet, damit transparente Texel nicht abfärben. Je Stufe wird Alpha so skaliert, dass der Anteil der Texel mit `alpha >= 128` dem der Stufe 0 entspricht (Alpha-Coverage-Erhalt). Ein- und Ausgabe sind nicht vormultipliziertes RGBA8. Alle Methoden sind zustandslos und threadsicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ALPHA_CUTOFF` | `int` | `128` | Alpha-Schwelle (8 Bit), ab der ein Texel als bedeckt zählt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<MipmapGenerator.Level> generate(int width, int height, byte[] rgba, boolean preserveCoverage)` | Erzeugt die vollständige Mip-Kette bis 1×1. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: `width * height * 4` Bytes, nicht vormultipliziert<br>`preserveCoverage`: `true`, um die Alpha-Coverage der Stufe 0 zu erhalten | Stufen ab Stufe 0 (unveränderte Kopie der Eingabe) | `IllegalArgumentException`: bei unpassender Puffergröße |
| `static double coverage(byte[] rgba)` | Anteil der Texel mit `alpha >=` `ALPHA_CUTOFF`. | `rgba`: RGBA8-Puffer | Coverage in `[0, 1]` | – |

## `MipmapGenerator.Level`

```text
static final record MipmapGenerator.Level
```

Eine Mip-Stufe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `rgba` | `byte[]` | nicht vormultipliziertes RGBA8 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Level(int width, int height, byte[] rgba)` | – | `width`<br>`height`<br>`rgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] rgba()` | – | – | – | – |

## `MipPriorityQueue`

```text
final class MipPriorityQueue
```

Textur-Streaming-Priorisierung (`#1600`): sortiert Textur-Anforderungen so, dass sichtbare Vordergrund-Charaktere vor Story-Vorschauen und vor entfernten Hintergrund-Tiles bedient werden. Vordergrund- Anforderungen erhalten immer die höchste Mip-Stufe (Stufe 0, volle Auflösung). Die Warteschlange arbeitet rein auf CPU-Seite und hat keine GPU-Abhängigkeit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_MIP_LEVEL` | `int` | `8` | Größte ausgegebene Mip-Stufe für entfernte Tiles. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MipPriorityQueue()` | Erstellt eine leere Warteschlange. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void offer(MipPriorityQueue.Request request)` | Reiht eine Anforderung ein. | `request`: Anforderung, darf nicht null sein | – | `NullPointerException`: bei null |
| `Optional<MipPriorityQueue.Request> poll()` | Entnimmt die Anforderung mit der höchsten Priorität. | – | höchstpriorisierte Anforderung oder leer, wenn die Warteschlange leer ist | – |
| `int size()` | Anzahl wartender Anforderungen. | – | Anzahl der Einträge | – |
| `static int mipLevelFor(MipPriorityQueue.Request request)` | Liefert die Mip-Stufe für eine Anforderung. Vordergrund-Charaktere erhalten Stufe 0. Andere Tiles werden mit dem Abstand gröber, Stufe `floor(log2(max(1, Abstand)))` bis `MAX_MIP_LEVEL`. | `request`: Anforderung | Mip-Stufe, 0 = volle Auflösung | – |

## `MipPriorityQueue.Request`

```text
static final record MipPriorityQueue.Request
```

Eine Textur-Anforderung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Textur- oder Tile-Kennung |
| `distance` | `double` | Abstand zur Kamera in Welteinheiten (&gt;= 0) |
| `screenArea` | `double` | belegte Bildschirmfläche in Pixeln (&gt;= 0) |
| `foreground` | `boolean` | true für sichtbare Vordergrund-Charaktere |
| `storyPreview` | `boolean` | true für Vorschauen auf kommende Story-Knoten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Request(String id, double distance, double screenArea, boolean foreground, boolean storyPreview)` | Prüft die Eingaben der Anforderung. | `id`<br>`distance`<br>`screenArea`<br>`foreground`<br>`storyPreview` | `IllegalArgumentException`: bei leerer Kennung oder negativen Abständen/Flächen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double distance()` | – | – | – | – |
| `double screenArea()` | – | – | – | – |
| `boolean foreground()` | – | – | – | – |
| `boolean storyPreview()` | – | – | – | – |

## `MixingCamera`

```text
final class MixingCamera
```

MixingCamera (`#1664`): mischt bis zu acht Sub-Kameras über Gewichte zu einer normierten Pose; Orientierungen werden vorzeichenangeglichen gewichtet summiert und normalisiert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_CAMERAS` | `int` | `8` | Höchstzahl der Sub-Kameras. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MixingCamera(List<VirtualCamera> cameras)` | Erzeugt die Kamera; anfangs zählt nur die erste Sub-Kamera. | `cameras`: ein bis acht Kameras | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWeight(int index, double weight)` | Setzt ein Gewicht. | `index`: Kameraindex<br>`weight`: Gewicht `>= 0` | – | – |
| `VirtualCamera.State state()` | Mischt die Sub-Kameras. | – | gemischter Zustand | `IllegalStateException`: wenn alle Gewichte null sind |

## `Mode7HorizonPass`

```text
final class Mode7HorizonPass
```

CPU-Referenz für die 2D-Mode-7-Horizontebene (`#1586`). Oberhalb der Horizontlinie liegt ein Himmelsgradient von `skyTop` bis `skyHorizon`. Unterhalb wird eine Bodenkarte mit perspektivischer Projektion gezeichnet: Die Tiefe `z = cameraHeight / dy` wächst zum Horizont hin. Ein tiefenbasierter Nebel `f = 1 - exp(-fogDensity * z)` mischt den Boden zur Horizontfarbe, sodass die Linie ohne Kante in den Himmel übergeht. Die GPU-Variante mit Shader ist noch nicht gebaut; diese Klasse liefert die Referenzfarben für Tests.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mode7HorizonPass(int width, int height, double horizonRow, double cameraHeight, double fogDensity, int skyTop, int skyHorizon, int groundA, int groundB)` | Konfiguriert die Ebene. | `width`: Breite in Pixeln, positiv<br>`height`: Höhe in Pixeln, positiv<br>`horizonRow`: Zeile der Horizontlinie, im Bereich `(0, height)`<br>`cameraHeight`: Kamerahöhe über der Ebene, positiv<br>`fogDensity`: Nebeldichte, nicht negativ<br>`skyTop`: Himmelsfarbe am oberen Bildrand als `ARGB`<br>`skyHorizon`: Himmelsfarbe an der Horizontlinie als `ARGB`<br>`groundA`: erste Farbe des Bodenschachbretts als `ARGB`<br>`groundB`: zweite Farbe des Bodenschachbretts als `ARGB` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] render()` | Rendert die komplette Ebene. | – | Pixel als `ARGB`, zeilenweise von oben nach unten | – |

## `MorphTargetGpu`

```text
final class MorphTargetGpu implements AutoCloseable
```

Blendshapes vollständig im Vertex-Shader (`#1688`): Deltas liegen einmalig in einem Texture-Buffer, je Frame werden nur 64 Byte Gewichte in ein UBO geladen. Die CPU verarbeitet keine Vertices.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_TARGETS` | `int` | `16` | Höchstzahl paralleler Targets. |
| `FUNCTION_GLSL` | `String` | `"uniform samplerBuffer uMorphDeltas; uniform int uVertexCount; layout(std140) uniform MorphWeights { vec4 uWeights[4]; }; vec3 morphedPosition(vec3 base) { vec3 p = base; for (int t = 0; t < 16; t++) { float w = uWeights[t / 4][t % 4]; if (w != 0.0) p += w * texelFetch(uMorphDeltas, t * uVertexCount + gl_VertexID).xyz; } return p; } "` | GLSL-Funktion `morphedPosition(base)`; nutzt `gl_VertexID`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MorphTargetGpu(float[][] deltas, int vertexCount)` | Lädt die Deltas. | `deltas`: je Target `vertexCount·3` Werte (xyz)<br>`vertexCount`: Vertices des Meshes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWeights(float[] values)` | Setzt die Gewichte des Frames. | `values`: Gewichte je Target; fehlende sind `0` | – | – |
| `void bind(int program, int textureUnit)` | Bindet Deltas und Gewichte für das aktive Programm. | `program`: Programm mit `FUNCTION_GLSL`<br>`textureUnit`: freie Textureinheit für den Texture-Buffer | – | – |
| `long uploadedBytes()` | Liefert: seit Erzeugung je Frame hochgeladene Bytes (nur Gewichte). | – | seit Erzeugung je Frame hochgeladene Bytes (nur Gewichte) | – |
| `void close()` | – | – | – | – |

## `MotionMatcher`

```text
final class MotionMatcher
```

Motion-Matching-Laufzeit mit KD-Baum für schnelle Pose-Suche (`#4852`). Speichert normalisierte Feature-Vektoren (z. B. Trajektorie, Fußpositionen und Fußgeschwindigkeiten) in Blattreihenfolge des KD-Baums, sodass die Suche cache-freundlich und allokationsfrei über primitive Arrays läuft. Der KD-Baum teilt jeweils entlang der Achse mit der größten Spannweite am Median (iterative Quickselect-Partitionierung). Die Abfrage traversiert zuerst den näheren Teilbaum und schneidet den ferneren ab, sobald die quadratische Achsdistanz den bisherigen Bestwert erreicht. Nach dem Bau unveränderlich und thread-sicher lesbar; pro Aufrufer/Worker wird ein eigenes `SearchScratch` verwendet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionMatcher(int dim, int entryCount, float[] normalizedFeatures, float[] means, float[] stdDevs, int[] clipIds, int[] frameIndices)` | Erzeugt einen Matcher ohne Tags und Ausschlüsse. | `dim`: Feature-Dimension (&ge; 1)<br>`entryCount`: Anzahl Einträge (&ge; 1)<br>`normalizedFeatures`: normalisierte Feature-Matrix (`entryCount * dim`)<br>`means`: Mittelwerte je Feature-Dimension (`dim`)<br>`stdDevs`: Standardabweichungen je Feature-Dimension (`dim`)<br>`clipIds`: Clip-ID je Eintrag (`entryCount`)<br>`frameIndices`: Frame-Index je Eintrag (`entryCount`) | – |
| `MotionMatcher(int dim, int entryCount, float[] normalizedFeatures, float[] means, float[] stdDevs, int[] clipIds, int[] frameIndices, long[] tagMasks, boolean[] excluded)` | Erzeugt einen Matcher mit optionalen Tag-Bitmasken und Ausschlussmarkierungen. | `dim`: Feature-Dimension (&ge; 1)<br>`entryCount`: Anzahl Einträge (&ge; 1)<br>`normalizedFeatures`: normalisierte Feature-Matrix (`entryCount * dim`)<br>`means`: Mittelwerte je Feature-Dimension (`dim`)<br>`stdDevs`: Standardabweichungen je Feature-Dimension (`dim`)<br>`clipIds`: Clip-ID je Eintrag (`entryCount`)<br>`frameIndices`: Frame-Index je Eintrag (`entryCount`)<br>`tagMasks`: optionale 64-Bit-Tagmaske je Eintrag oder `null`<br>`excluded`: optionale Ausschlussmarkierung je Eintrag oder `null` | `IllegalArgumentException`: bei inkonsistenten Array-Längen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int featureDim()` | Liefert die Feature-Dimension. | – | Dimension | – |
| `int entryCount()` | Liefert die Anzahl der indizierten Einträge. | – | Einträge | – |
| `int nodeCount()` | Liefert die Anzahl der erzeugten KD-Baum-Knoten. | – | Knoten | – |
| `MotionMatcher.SearchScratch newScratch()` | Erzeugt einen passenden Arbeitspuffer für diesen Matcher. | – | neuer Arbeitspuffer | – |
| `void normalize(float[] raw, float[] out)` | Normalisiert einen Roh-Feature-Vektor mit Mittelwert und Standardabweichung dieser Datenbank. | `raw`: Eingangsvektor (`featureDim`)<br>`out`: Zielvektor (`featureDim`) | – | – |
| `MotionMatcher.Match search(float[] rawQuery)` | Sucht den nächsten Eintrag zu einem Roh-Feature-Vektor (bequem, erzeugt einen Record). | `rawQuery`: Roh-Feature-Vektor | nächster Treffer | – |
| `void searchNormalized(float[] normalizedQuery, long requiredTags, int currentClipId, int currentFrame, int excludeRadius, MotionMatcher.SearchScratch scratch)` | Sucht allokationsfrei den nächsten Eintrag im normalisierten Feature-Raum. | `normalizedQuery`: normalisierter Abfragevektor (Länge `featureDim()`)<br>`requiredTags`: Bitmaske erforderlicher Tags (`0L` = beliebig)<br>`currentClipId`: aktuelle Clip-ID für Selbst-Ausschluss (`-1` deaktiviert)<br>`currentFrame`: aktueller Frame-Index für Selbst-Ausschluss<br>`excludeRadius`: Radius um `currentFrame` im selben Clip, der übersprungen wird<br>`scratch`: wiederverwendbarer Arbeitspuffer (enthält anschließend das Ergebnis) | – | – |

## `MotionMatcher.Match`

```text
static final record MotionMatcher.Match
```

Ergebnis einer Feature-Suche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryIndex` | `int` | Index des Eintrags in den Eingangsdaten (`-1`, falls kein Eintrag passte) |
| `clipId` | `int` | Clip-Kennung (`-1`, falls kein Eintrag passte) |
| `frameIndex` | `int` | Frame-Index im Clip (`-1`, falls kein Eintrag passte) |
| `distanceSq` | `float` | quadratische euklidische Distanz im normalisierten Feature-Raum |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Match(int entryIndex, int clipId, int frameIndex, float distanceSq)` | – | `entryIndex`<br>`clipId`<br>`frameIndex`<br>`distanceSq` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int entryIndex()` | – | – | – | – |
| `int clipId()` | – | – | – | – |
| `int frameIndex()` | – | – | – | – |
| `float distanceSq()` | – | – | – | – |

## `MotionMatcher.SearchScratch`

```text
static final class MotionMatcher.SearchScratch
```

Wiederverwendbarer Arbeitspuffer für allokationsfreie Suchen. Nicht zwischen Threads teilen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SearchScratch(int featureDim)` | Erzeugt einen Arbeitspuffer für die angegebene Feature-Dimension. | `featureDim`: Anzahl Feature-Komponenten (&ge; 1) | `IllegalArgumentException`: bei `featureDim < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int bestEntry()` | Liefert den zuletzt gefundenen Eintragsindex. | – | Index oder `-1` | – |
| `int bestClipId()` | Liefert die Clip-ID des letzten Treffers. | – | Clip-ID oder `-1` | – |
| `int bestFrameIndex()` | Liefert den Frame-Index des letzten Treffers. | – | Frame-Index oder `-1` | – |
| `float bestDistanceSq()` | Liefert die quadratische Distanz des letzten Treffers. | – | Distanz² oder `Float#POSITIVE_INFINITY` | – |
| `int visitedNodes()` | Liefert die Anzahl der besuchten KD-Knoten bei der letzten Suche. | – | Knotenzahl | – |
| `MotionMatcher.Match toMatch()` | Liefert das Ergebnis als unveränderlichen Record. | – | Treffer | – |

## `MotionMatchingDatabase`

```text
final class MotionMatchingDatabase
```

2D-Motion-Matching-Datenbank für Skelett-Transitionen (Ziel `#1210`). Jeder Animationsframe ist ein Merkmalsvektor, etwa Geschwindigkeit, Blickrichtung und Trajektorie in der Zukunft. Die Merkmale werden über die Datenbank hinweg normiert (Mittelwert und Standardabweichung) und gewichtet. `query` sucht bei jedem Frame den Frame mit minimalem gewichteten Abstand; es gibt keine Übergangskanten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionMatchingDatabase(int dimensions, double[] weights)` | Erzeugt eine leere Datenbank. | `dimensions`: Anzahl der Merkmale je Frame, größer als 0<br>`weights`: Gewicht je Merkmal, Länge gleich `dimensions`, alle nicht negativ | `IllegalArgumentException`: bei ungültigen Angaben |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addFrame(String clip, int frame, double[] feature)` | Fügt einen Animationsframe hinzu; nach dem Hinzufügen muss `build()` erneut aufgerufen werden. | `clip`: Name des Clips<br>`frame`: Frame-Index innerhalb des Clips<br>`feature`: Merkmalsvektor der Länge `dimensions` | – | `IllegalArgumentException`: bei falscher Merkmalslänge |
| `void build()` | Berechnet Normierungsparameter und speichert die normierten Merkmale. | – | – | `IllegalStateException`: wenn die Datenbank leer ist |
| `int query(double[] feature)` | Sucht den Frame mit minimalem gewichteten Abstand zum Anfragevektor (Brute-Force über alle Frames). | `feature`: Anfragevektor in Rohwerten | Index des besten Frames; bei Gleichstand der kleinste Index | `IllegalStateException`: wenn `build()` nicht aufgerufen wurde |
| `int size()` | Liefert die Anzahl der Frames. | – | Frame-Anzahl | – |
| `String clipOf(int index)` | Liefert den Clipnamen eines Frames. | `index`: Frame-Index in der Datenbank | Clipname | – |
| `int frameOf(int index)` | Liefert den Clip-internen Frame-Index. | `index`: Frame-Index in der Datenbank | Frame innerhalb des Clips | – |

## `MotionWarp2D`

```text
final class MotionWarp2D
```

Motion-Warping (`#1146`): verformt laufende Root-Motion in einem Zeitfenster so, dass die Position (und optional die Drehung) am Fensterende auf einem beweglichen Anker endet. Die verbleibende Abweichung wird nach dem Anteil der verbleibenden Autorenbewegung verteilt, ohne Autorenbewegung nach Zeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionWarp2D(RootMotion2D motion, double start, double end)` | Erstellt das Warp-Fenster. | `motion`: Autorenbewegung<br>`start`: Fensteranfang in Sekunden<br>`end`: Fensterende in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RootMotion2D.Delta advance(RootMotion2D.Delta pose, double from, double to, RootMotion2D.Delta anchor)` | Warpt den Abschnitt eines Ticks. | `pose`: aktuelle Weltpose (x, y, Drehung)<br>`from`: Tickanfang<br>`to`: Tickende<br>`anchor`: aktueller Zielanker (x, y, Drehung) | neue Weltpose | – |

## `MotionWarpWindow`

```text
final class MotionWarpWindow
```

Root-Motion-Warping innerhalb eines markierten Zeitfensters (`#4857`). Verzerrt die Root-Position und optional den Yaw eines Clips innerhalb `[startTime, endTime]` additiv so, dass die Animation am Fensterende exakt am gewünschten Zielpunkt (z. B. Hinderniskante bei Sprung oder Vault) ankommt. Vor dem Fenster bleibt die Bewegung unverändert, am Fensterbeginn ist der Übergang stetig (Offset 0) und nach dem Fenster bleibt der Endversatz erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionWarpWindow(float startTime, float endTime)` | Erzeugt ein lineares Warp-Fenster für Translation und Rotation. | `startTime`: Startzeit des Fensters in Sekunden (&ge; 0)<br>`endTime`: Endzeit des Fensters in Sekunden (&gt; `startTime`) | `IllegalArgumentException`: bei ungültigen Grenzen |
| `MotionWarpWindow(float startTime, float endTime, boolean warpTranslation, boolean warpRotation, boolean smoothStep)` | Erzeugt ein konfigurierbares Warp-Fenster. | `startTime`: Startzeit des Fensters in Sekunden (&ge; 0)<br>`endTime`: Endzeit des Fensters in Sekunden (&gt; `startTime`)<br>`warpTranslation`: `true`, um die Translation zu warpen<br>`warpRotation`: `true`, um den Yaw zu warpen<br>`smoothStep`: `true` für Smoothstep-Verlauf statt linearer Verteilung | `IllegalArgumentException`: bei ungültigen Grenzen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float startTime()` | Liefert die Startzeit des Fensters. | – | Sekunden | – |
| `float endTime()` | Liefert die Endzeit des Fensters. | – | Sekunden | – |
| `boolean warpTranslation()` | Prüft, ob die Translation gewarpt wird. | – | `true`, wenn Translation aktiv | – |
| `boolean warpRotation()` | Prüft, ob der Yaw gewarpt wird. | – | `true`, wenn Rotation aktiv | – |
| `double weightAt(double time)` | Berechnet das normierte Warp-Gewicht `alpha ∈ [0, 1]` zum Zeitpunkt `time`. | `time`: Clip-Zeit in Sekunden | Gewicht `0` vor dem Fenster, steigend im Fenster, `1` ab dem Fensterende | – |
| `MotionWarpWindow.WarpedPose evaluate(SkeletonAsset skeleton, PoseSource clip, int rootBone, MotionWarpWindow.Target startOrigin, MotionWarpWindow.Target target, double time)` | Wertet die gewarpte Welt-Root-Transform eines Clips zum Zeitpunkt `time` aus. | `skeleton`: zugehöriges Skelett<br>`clip`: Animations-Clip mit Root-Motion<br>`rootBone`: Index des Root-Bones<br>`startOrigin`: Startposition des Charakters im Weltraum bei Clipzeit `0`<br>`target`: gewünschte Weltposition/-ausrichtung am Fensterende<br>`time`: abzufragende Clip-Zeit in Sekunden | gewarpte Weltposition und Yaw | – |
| `RootMotionExtractor.Delta delta(SkeletonAsset skeleton, PoseSource clip, int rootBone, MotionWarpWindow.Target startOrigin, MotionWarpWindow.Target target, double fromTime, double toTime)` | Berechnet den gewarpten Root-Motion-Versatz zwischen zwei Zeitpunkten. | `skeleton`: zugehöriges Skelett<br>`clip`: Animations-Clip mit Root-Motion<br>`rootBone`: Index des Root-Bones<br>`startOrigin`: Startposition des Charakters im Weltraum bei Clipzeit `0`<br>`target`: gewünschte Weltposition/-ausrichtung am Fensterende<br>`fromTime`: Intervallbeginn in Sekunden<br>`toTime`: Intervallende in Sekunden | Welt-Differenz zwischen `fromTime` und `toTime` | – |

## `MotionWarpWindow.Target`

```text
static final record MotionWarpWindow.Target
```

Ziel-Transform für das Ende des Warp-Fensters im Weltraum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Ziel-X |
| `y` | `double` | Ziel-Y |
| `z` | `double` | Ziel-Z |
| `yaw` | `double` | Ziel-Yaw in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Target(double x, double y, double z, double yaw)` | – | `x`<br>`y`<br>`z`<br>`yaw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double yaw()` | – | – | – | – |

## `MotionWarpWindow.WarpedPose`

```text
static final record MotionWarpWindow.WarpedPose
```

Gewarpte Root-Position und Ausrichtung zu einem Zeitpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | gewarpte Welt-X-Position |
| `y` | `double` | gewarpte Welt-Y-Position |
| `z` | `double` | gewarpte Welt-Z-Position |
| `yaw` | `double` | gewarpter Yaw in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WarpedPose(double x, double y, double z, double yaw)` | – | `x`<br>`y`<br>`z`<br>`yaw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double yaw()` | – | – | – | – |

## `MovieSprite`

```text
class MovieSprite extends SpriteNode implements AutoCloseable
```

Animated `SpriteNode` wrapping a `VideoPlayer` for cutscenes and looping video backgrounds in the scene graph. Calling `update(double)` advances the underlying `VideoPlayer`, automatically synchronizes sprite dimensions from the active `VideoPlayer.FrameSource`, and binds the latest OpenGL `Texture` when GL uploads are enabled.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MovieSprite()` | Creates a headless-safe `MovieSprite` backed by an internal `VideoPlayer`. | – | – |
| `MovieSprite(String id)` | Creates a headless-safe `MovieSprite` with an optional node identifier. | `id`: optional scene node identifier | – |
| `MovieSprite(boolean glEnabled)` | Creates a `MovieSprite` with explicit OpenGL upload control. | `glEnabled`: `true` to upload decoded video frames to OpenGL textures | – |
| `MovieSprite(String id, boolean glEnabled)` | Creates a `MovieSprite` with an identifier and explicit OpenGL upload control. | `id`: optional scene node identifier<br>`glEnabled`: `true` to upload decoded video frames to OpenGL textures | – |
| `MovieSprite(String id, VideoPlayer videoPlayer)` | Creates a `MovieSprite` wrapping an existing `VideoPlayer`. | `id`: optional scene node identifier<br>`videoPlayer`: backing video player (non-null) | – |
| `MovieSprite(String id, String tag, VideoPlayer videoPlayer)` | Creates a `MovieSprite` wrapping an existing `VideoPlayer` with identifier and tag. | `id`: optional scene node identifier<br>`tag`: optional scene lookup tag<br>`videoPlayer`: backing video player (non-null) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MovieSprite play(Path videoPath)` | Starts playing a video file from disk via `VideoPlayer#play(Path)` and syncs metadata. | `videoPath`: path to the video file | `this` for fluent chaining | – |
| `MovieSprite play(VideoPlayer.FrameSource source)` | Starts playing a custom `VideoPlayer.FrameSource` and syncs sprite state. | `source`: frame source (non-null) | `this` for fluent chaining | – |
| `void pause()` | Pauses video playback on the backing player. | – | – | – |
| `void resume()` | Resumes video playback on the backing player. | – | – | – |
| `void stop()` | Stops video playback and resets the playback cursor. | – | – | – |
| `MovieSprite setLoop(boolean loop)` | Enables or disables looping video playback. | `loop`: `true` to loop playback | `this` for fluent chaining | – |
| `boolean isLoop()` | Returns whether looping video playback is enabled. | – | `true` if looping is enabled | – |
| `void update(double dt)` | – | `dt` | – | – |
| `VideoPlayer getVideoPlayer()` | Returns the backing `VideoPlayer` instance. | – | backing `VideoPlayer` instance | – |
| `void close()` | – | – | – | – |

## `MsdfFontAtlas`

```text
final class MsdfFontAtlas
```

CPU-seitiger MSDF-Schriftatlas für den `MsdfFontRenderer` (`#1847`). Erzeugt je Glyphe ein MTSDF (`MsdfGlyphGenerator`), packt alle Glyphen mit Shelf-Packing in eine Bitmap (Zeile 0 unten, y nach oben) und berechnet das Layout als Instanzdaten für `MsdfTextGlRenderer` (`{@value MsdfTextGlRenderer#INSTANCE_FLOATS}` Floats je Glyphe: Rechteck und UV-Rechteck). Alle Stil- und Layoutgrößen sind in Em angegeben und damit unabhängig von der Atlasauflösung — eine Vergrößerung ändert nur den Em-Pixelfaktor, nie die Atlasdaten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MsdfFontAtlas build(OpenTypeFontFile font, int[] codePoints, int atlasEmPx, double pxRange)` | Erzeugt den Atlas für die gegebenen Code Points. | `font`: geparste Schrift<br>`codePoints`: Code Points, die der Atlas enthalten soll<br>`atlasEmPx`: Atlasauflösung in Pixeln je Em (`>= 8`)<br>`pxRange`: Distanzbereich in Texeln (`> 0`); Effekte (Kontur, Schatten, Glühen) wirken bis `pxRange / 2` Texel | Atlas | – |
| `MsdfGlyphGenerator.MsdfBitmap bitmap()` | Liefert die Atlas-Bitmap (für `MsdfTextGlRenderer#uploadRgba16f`). | – | Atlas-Bitmap, Zeile 0 unten | – |
| `int atlasEmPx()` | Liefert die Atlasauflösung. | – | Pixel je Em im Atlas | – |
| `double pxRange()` | Liefert den Distanzbereich. | – | Distanzbereich in Texeln | – |
| `double maxEffectEm()` | Liefert die größte Wirkdistanz für Kontur, Schatten und Glühen. | – | Distanz in Em (`pxRange / 2 / atlasEmPx`) | – |
| `boolean contains(int codePoint)` | Prüft, ob der Atlas den Code Point enthält (auch Leerzeichen ohne Kontur). | `codePoint`: Code Point | `true`, wenn enthalten | – |
| `MsdfFontAtlas.TextLayout layout(String text, float penX, float penY, float emPx)` | Berechnet das Layout eines Texts (ein Vorschub je Code Point plus Legacy-`kern`). | `text`: Text<br>`penX`: x der Grundlinie am Textanfang in Pixeln<br>`penY`: y der Grundlinie in Pixeln (y nach oben wie im Framebuffer)<br>`emPx`: Schriftgröße in Pixeln je Em (Atlasgröße mal Vergrößerungsfaktor) | Instanzdaten, Anzahl und Vorschub | – |

## `MsdfFontAtlas.TextLayout`

```text
static final record MsdfFontAtlas.TextLayout
```

Ergebnis eines Text-Layouts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `instances` | `float[]` | Instanzdaten (`{@value MsdfTextGlRenderer#INSTANCE_FLOATS}` Floats je Glyphe) |
| `count` | `int` | Anzahl der sichtbaren Glyphen |
| `advancePx` | `float` | Gesamtvorschub des Texts in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextLayout(float[] instances, int count, float advancePx)` | – | `instances`<br>`count`<br>`advancePx` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] instances()` | – | – | – | – |
| `int count()` | – | – | – | – |
| `float advancePx()` | – | – | – | – |

## `MsdfFontRenderer`

```text
final class MsdfFontRenderer implements AutoCloseable
```

Multi-Channel-Signed-Distance-Field-Schriftrenderer (`#1847`). Rendert die Glyphen eines `MsdfFontAtlas` mit einem einzigen instanzierten Draw-Call, inklusive auflösungsunabhängiger Kontur, Schlagschatten und Leuchteffekt. Alle Stilgrößen sind in Em angegeben; der Fragment-Shader rechnet sie über die Bildschirm-Pixelreichweite (`fwidth`) in Pixel um, sodass die Kanten bei jeder Vergrößerung (Minifizierung ab `0,4x` bis Vergrößerung auf `6,0x` und darüber) und während UI-Animationen scharf bleiben und Kontur, Schatten und Glühen proportional mitwachsen. Benötigt einen aktuellen OpenGL-3.3-Kontext. Koordinaten sind Framebuffer-Pixel (y nach oben); Premultiplied-Alpha-Blending (`GL_ONE, GL_ONE_MINUS_SRC_ALPHA`) wird vom Aufrufer eingestellt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 v_uv; out vec4 fragColor; uniform sampler2D u_msdf; uniform float u_pxRange; uniform vec4 u_textColor; uniform vec4 u_outlineColor; uniform float u_outlineWidth; uniform vec4 u_shadowColor; uniform vec2 u_shadowOffset; uniform float u_shadowSoftness; uniform vec4 u_glowColor; uniform float u_glowWidth; float median(float r, float g, float b) { return max(min(r, g), min(max(r, g), b)); } float screenPxRange() { vec2 unitRange = vec2(u_pxRange) / vec2(textureSize(u_msdf, 0)); vec2 screenTexSize = vec2(1.0) / fwidth(v_uv); return max(0.5 * dot(unitRange, screenTexSize), 1.0); } void main() { vec4 s = texture(u_msdf, v_uv); float spr = screenPxRange(); float d = median(s.r, s.g, s.b) - 0.5; float fill = clamp(spr * d + 0.5, 0.0, 1.0); float outline = clamp(spr * (d + u_outlineWidth) + 0.5, 0.0, 1.0); float sd = texture(u_msdf, v_uv - u_shadowOffset).a - 0.5; float shadow = smoothstep(-u_shadowSoftness, u_shadowSoftness, sd); float glow = 0.0; if (u_glowWidth > 0.0) { float g = clamp(1.0 + (d + u_outlineWidth) / u_glowWidth, 0.0, 1.0); glow = u_glowColor.a * g * g; } vec4 glowLayer = vec4(u_glowColor.rgb * glow, glow); vec4 base = glowLayer + (u_shadowColor * shadow) * (1.0 - glow); base = mix(base, u_outlineColor, outline); fragColor = mix(base, u_textColor, fill); } "` | GLSL-3.30-Fragment-Shader: `MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL` plus Leuchteffekt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MsdfFontRenderer(MsdfFontAtlas atlas, int maxGlyphs)` | Lädt den Atlas auf die GPU und erzeugt den Renderer. | `atlas`: MSDF-Atlas<br>`maxGlyphs`: maximale Glyphen je Draw-Call | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int draw(String text, float x, float y, float scale, MsdfFontRenderer.Style style, int viewportW, int viewportH)` | Zeichnet einen Text mit einem Draw-Call. | `text`: Text<br>`x`: x der Grundlinie am Textanfang (Pixel)<br>`y`: y der Grundlinie (Pixel, nach oben)<br>`scale`: Vergrößerung relativ zur Atlasgröße (`1,0` = `MsdfFontAtlas#atlasEmPx()` Pixel je Em; `0,4`…`6,0` und darüber)<br>`style`: Stil in Em<br>`viewportW`: Zielbreite in Pixeln<br>`viewportH`: Zielhöhe in Pixeln | Anzahl gezeichneter Glyphen | `IllegalArgumentException`: bei `scale <= 0` oder Effekten jenseits von `MsdfFontAtlas#maxEffectEm()` |
| `void close()` | – | – | – | – |

## `MsdfFontRenderer.Style`

```text
static final record MsdfFontRenderer.Style
```

Stil eines Texts; alle Längen in Em.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fillColor` | `float[]` | Füllfarbe RGBA |
| `outlineColor` | `float[]` | Konturfarbe RGBA |
| `outlineWidthEm` | `float` | Konturbreite in Em (`0` = keine) |
| `shadowColor` | `float[]` | Schattenfarbe RGBA |
| `shadowOffsetXEm` | `float` | Schattenversatz in Em nach rechts |
| `shadowOffsetYEm` | `float` | Schattenversatz in Em nach oben (Framebuffer-Richtung) |
| `shadowSoftnessEm` | `float` | Schattenweichheit in Em |
| `glowColor` | `float[]` | Leuchtfarbe RGBA |
| `glowWidthEm` | `float` | Leuchtbreite in Em jenseits der Kontur (`0` = kein Leuchten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Style(float[] fillColor, float[] outlineColor, float outlineWidthEm, float[] shadowColor, float shadowOffsetXEm, float shadowOffsetYEm, float shadowSoftnessEm, float[] glowColor, float glowWidthEm)` | – | `fillColor`<br>`outlineColor`<br>`outlineWidthEm`<br>`shadowColor`<br>`shadowOffsetXEm`<br>`shadowOffsetYEm`<br>`shadowSoftnessEm`<br>`glowColor`<br>`glowWidthEm` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MsdfFontRenderer.Style fill(float r, float g, float b, float a)` | Einfacher Stil: nur Füllung. | `r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Alpha | Stil ohne Kontur, Schatten und Leuchten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] fillColor()` | – | – | – | – |
| `float[] outlineColor()` | – | – | – | – |
| `float outlineWidthEm()` | – | – | – | – |
| `float[] shadowColor()` | – | – | – | – |
| `float shadowOffsetXEm()` | – | – | – | – |
| `float shadowOffsetYEm()` | – | – | – | – |
| `float shadowSoftnessEm()` | – | – | – | – |
| `float[] glowColor()` | – | – | – | – |
| `float glowWidthEm()` | – | – | – | – |

## `MsdfGlyphGenerator`

```text
final class MsdfGlyphGenerator
```

Reine-Java-Erzeugung von Multi-Channel- und Multi-Channel-True-Signed-Distance-Fields (MSDF/MTSDF) aus TrueType-Umrissen (`#2625`), angelehnt an Chlumskys `msdfgen`: • Umriss → Kanten (Linien und quadratische Béziers inklusive impliziter On-Curve-Punkte). • Kantenfärbung (`edgeColoringSimple`): Ecken (Richtungswechsel über ca. 8°, `sin(3 rad)`) wechseln zwischen `CYAN`/`MAGENTA`/`YELLOW`; Konturen ohne Ecke sind `WHITE`; Konturen mit genau einer Ecke werden in Drittel geteilt. • Je Texel und Kanal: nächstgelegene Kante dieses Kanals (Tiebreak über Orthogonalität), Wert = vorzeichenbehaftete Pseudo-Distanz; Alpha (MTSDF) = echte vorzeichenbehaftete Distanz. • Fehlerkorrektur (Clash-Erkennung zwischen Nachbartexeln, Gleichsetzen auf den Median). Die Felder sind normiert: `wert = distanz_px / pxRange + 0.5` (innen &gt; 0.5). Zeile 0 des Bitmaps liegt unten (y nach oben wie im Font); `MsdfBitmap#toRgba8TopDown()` liefert die GPU-Upload-Reihenfolge. `FRAGMENT_SHADER_GLSL` enthält den passenden GLSL-3.30-Fragment-Shader mit Outline und Drop-Shadow.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RED` | `int` | `1` | Kanalmaske Rot. |
| `GREEN` | `int` | `2` | Kanalmaske Grün. |
| `BLUE` | `int` | `4` | Kanalmaske Blau. |
| `CYAN` | `int` | `6` | Farbe Cyan (Grün+Blau). |
| `MAGENTA` | `int` | `5` | Farbe Magenta (Rot+Blau). |
| `YELLOW` | `int` | `3` | Farbe Gelb (Rot+Grün). |
| `WHITE` | `int` | `7` | Farbe Weiß (alle Kanäle). |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 v_uv; out vec4 fragColor; uniform sampler2D u_msdf; uniform float u_pxRange; uniform vec4 u_textColor; uniform vec4 u_outlineColor; uniform float u_outlineWidth; uniform vec4 u_shadowColor; uniform vec2 u_shadowOffset; uniform float u_shadowSoftness; float median(float r, float g, float b) { return max(min(r, g), min(max(r, g), b)); } float screenPxRange() { vec2 unitRange = vec2(u_pxRange) / vec2(textureSize(u_msdf, 0)); vec2 screenTexSize = vec2(1.0) / fwidth(v_uv); return max(0.5 * dot(unitRange, screenTexSize), 1.0); } void main() { vec4 s = texture(u_msdf, v_uv); float spr = screenPxRange(); float d = median(s.r, s.g, s.b) - 0.5; float fill = clamp(spr * d + 0.5, 0.0, 1.0); float outline = clamp(spr * (d + u_outlineWidth) + 0.5, 0.0, 1.0); float sd = texture(u_msdf, v_uv - u_shadowOffset).a - 0.5; float shadow = smoothstep(-u_shadowSoftness, u_shadowSoftness, sd); vec4 base = mix(u_shadowColor * shadow, u_outlineColor, outline); fragColor = mix(base, u_textColor, fill); } "` | GLSL-3.30-Fragment-Shader für MSDF/MTSDF-Text mit Outline und Drop-Shadow (Uniforms `u_msdf`, `u_pxRange`, `u_textColor`, `u_outlineColor`, `u_outlineWidth`, `u_shadowColor`, `u_shadowOffset`, `u_shadowSoftness`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float median(float r, float g, float b)` | Median dreier Werte (`max(min(r, g), min(max(r, g), b))`). | `r`: Rot<br>`g`: Grün<br>`b`: Blau | Median | – |
| `static MsdfGlyphGenerator.MsdfBitmap generate(OpenTypeFontFile.GlyphOutline outline, double scale, double pxRange)` | Erzeugt ein MTSDF eines Umrisses mit automatischem Rahmen. | `outline`: Glyphumriss (Font-Einheiten)<br>`scale`: Pixel je Font-Einheit<br>`pxRange`: Distanzbereich in Texeln (typisch 4) | Bitmap mit Rand von `ceil(pxRange)` Texeln | – |
| `static MsdfGlyphGenerator.MsdfBitmap generate(OpenTypeFontFile.GlyphOutline outline, int width, int height, double scale, double translateX, double translateY, double pxRange)` | Erzeugt ein MTSDF mit expliziter Abbildung `texel = (font + translate) · scale`. | `outline`: Glyphumriss<br>`width`: Breite in Texeln<br>`height`: Höhe in Texeln<br>`scale`: Pixel je Font-Einheit<br>`translateX`: Verschiebung x (Font-Einheiten)<br>`translateY`: Verschiebung y (Font-Einheiten)<br>`pxRange`: Distanzbereich in Texeln | Bitmap | – |
| `static double referenceSignedDistance(OpenTypeFontFile.GlyphOutline outline, double x, double y)` | Exakte vorzeichenbehaftete Distanz zum Umriss (Font-Einheiten, innen positiv nach Nonzero-Windungsregel). | `outline`: Umriss<br>`x`: x (Font-Einheiten)<br>`y`: y (Font-Einheiten) | Distanz | – |
| `static MsdfGlyphGenerator.EdgeErrorReport measureEdgeError(OpenTypeFontFile.GlyphOutline outline, MsdfGlyphGenerator.MsdfBitmap bitmap, int magnification, int unitsPerEm)` | Misst den Kantenfehler eines MSDF bei Vergrößerung gegen die exakte Vektor-Referenz: Beide Seiten werden mit demselben 1-Pixel-Antialiasing-Filter (`clamp(d + 0.5, 0, 1)`) gerastert; ausgewertet wird das Kantenband (`\|d_ref\| < 1.5` Ausgabepixel). Zusätzlich wird die Kantenverschiebung (`\|d_msdf - d_ref\|`) als RMS in Ausgabepixeln und relativ zur Em-Größe ausgewiesen. | `outline`: Umriss<br>`bitmap`: MSDF (z. B. `MsdfBitmap#quantizedToHalfFloat()`)<br>`magnification`: Vergrößerungsfaktor (z. B. 8)<br>`unitsPerEm`: Em-Größe der Schrift in Font-Einheiten | Fehlerbericht | – |

## `MsdfGlyphGenerator.EdgeErrorReport`

```text
static final record MsdfGlyphGenerator.EdgeErrorReport
```

Ergebnis der Kantenfehler-Messung gegen die Vektor-Referenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rmsEdgeErrorEm` | `double` | RMS der Kantenverschiebung (Distanzfehler im Kantenband) relativ zur Em-Größe |
| `rmsEdgeErrorPx` | `double` | RMS der Kantenverschiebung in Ausgabepixeln |
| `rmsCoverageError` | `double` | RMS der Abdeckungsdifferenz im Kantenband (0..1) |
| `maxCoverageError` | `double` | maximale Abdeckungsdifferenz im Kantenband |
| `edgePixels` | `int` | Anzahl Pixel im Kantenband |
| `magnification` | `int` | Vergrößerungsfaktor |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EdgeErrorReport(double rmsEdgeErrorEm, double rmsEdgeErrorPx, double rmsCoverageError, double maxCoverageError, int edgePixels, int magnification)` | – | `rmsEdgeErrorEm`<br>`rmsEdgeErrorPx`<br>`rmsCoverageError`<br>`maxCoverageError`<br>`edgePixels`<br>`magnification` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double rmsEdgeErrorEm()` | – | – | – | – |
| `double rmsEdgeErrorPx()` | – | – | – | – |
| `double rmsCoverageError()` | – | – | – | – |
| `double maxCoverageError()` | – | – | – | – |
| `int edgePixels()` | – | – | – | – |
| `int magnification()` | – | – | – | – |

## `MsdfGlyphGenerator.MsdfBitmap`

```text
static final record MsdfGlyphGenerator.MsdfBitmap
```

MSDF/MTSDF-Ergebnis (Fließkomma, je Texel `r, g, b, a`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Texeln |
| `height` | `int` | Höhe in Texeln |
| `channels` | `float[]` | normierte Kanalwerte (Zeile 0 unten) |
| `scale` | `double` | Pixel je Font-Einheit |
| `translateX` | `double` | Verschiebung x in Font-Einheiten (Texel = (font + translate) · scale) |
| `translateY` | `double` | Verschiebung y in Font-Einheiten |
| `pxRange` | `double` | Distanzbereich in Texeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MsdfBitmap(int width, int height, float[] channels, double scale, double translateX, double translateY, double pxRange)` | Validiert und kopiert die Kanaldaten. | `width`: Breite<br>`height`: Höhe<br>`channels`: Kanaldaten<br>`scale`: Skalierung<br>`translateX`: Verschiebung x<br>`translateY`: Verschiebung y<br>`pxRange`: Distanzbereich | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] channels()` | Liefert eine Kopie der Kanaldaten. | – | Kanaldaten | – |
| `float texel(int x, int y, int channel)` | Liest einen Kanal eines Texels (mit Randbegrenzung). | `x`: Spalte<br>`y`: Zeile (0 unten)<br>`channel`: 0..3 | Kanalwert | – |
| `float[] sample(double tx, double ty)` | Bilineares Sampling wie `GL_LINEAR` (Texelzentren bei `i + 0.5`). | `tx`: x in Texeln<br>`ty`: y in Texeln | `r, g, b, a` | – |
| `double medianDistance(double tx, double ty)` | Rekonstruiert die vorzeichenbehaftete Distanz in Texeln (Median der RGB-Kanäle). | `tx`: x in Texeln<br>`ty`: y in Texeln | Distanz in Texeln (innen positiv) | – |
| `MsdfGlyphGenerator.MsdfBitmap quantizedToHalfFloat()` | Liefert eine auf IEEE-754-Halbgenauigkeit quantisierte Kopie (entspricht einer `RGBA16F`-Textur). | – | quantisiertes Bitmap | – |
| `byte[] toRgba8TopDown()` | Liefert `RGBA8`-Bytes in GPU-Upload-Reihenfolge (oberste Zeile zuerst), Werte auf `[0, 1]` begrenzt. | – | RGBA8-Daten | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `double scale()` | – | – | – | – |
| `double translateX()` | – | – | – | – |
| `double translateY()` | – | – | – | – |
| `double pxRange()` | – | – | – | – |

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

## `MultiScatterGgx`

```text
final class MultiScatterGgx
```

Energieerhaltender Multi-Scattering-GGX-BRDF nach Kulla und Conty (`#4703`). Kompensiert den starken Energieverlust des klassischen Single-Scattering-GGX bei hoher Rauheit über eine vorberechnete Richtungsalbedo-Tabelle `E(mu, roughness)` (erzeugt per Heitz-VNDF-Importance-Sampling) sowie das hemisphärische Mittel `E_avg(roughness)`. Der zusätzliche Multi-Scattering-Term lautet für einen weißen Leiter (`F0 = 1`): f\_ms(mu\_o, mu\_i) = (1 - E(mu\_o)) \* (1 - E(mu\_i)) / (pi \* (1 - E\_avg)) Im weißen Furnace-Test (`F0 = 1`, konstante Umgebungsleuchtdichte `1`) ergibt die Summe `f_ss + f_ms` auch bei maximaler Rauheit (`roughness = 1.0`) zwischen 98 % und 100 % reflektierte Energie.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_LUT_SIZE` | `int` | `65` | Standardauflösung der 2D-Richtungsalbedo-LUT je Achse (`mu` und `roughness`). |
| `DEFAULT_LUT_SAMPLES` | `int` | `512` | Standardanzahl der VNDF-Quasi-Monte-Carlo-Samples pro LUT-Texel. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiScatterGgx()` | Erzeugt das Multi-Scattering-GGX-Modell und berechnet die Energie-LUTs mit Standardauflösung. | – | – |
| `MultiScatterGgx(int lutSize, int sampleCount)` | Erzeugt das Multi-Scattering-GGX-Modell mit konfigurierbarer LUT-Auflösung und Sample-Anzahl. | `lutSize`: Auflösung je Achse (`>= 4`)<br>`sampleCount`: VNDF-Samples je Texel (`>= 16`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int lutSize()` | Liefert die Achsenauflösung der vorberechneten LUT. | – | Texel pro Achse | – |
| `float[] directionalAlbedoLutCopy()` | Liefert eine Kopie der 2D-Richtungsalbedo-LUT `E(mu, roughness)` für GPU-Uploads (Zeilen = `roughness`, Spalten = `mu`). | – | Kopie der `lutSize * lutSize` Floats | – |
| `float[] averageAlbedoLutCopy()` | Liefert eine Kopie der 1D-LUT `E_avg(roughness)`. | – | Kopie der `lutSize` Floats | – |
| `double sampleDirectionalAlbedo(double cosTheta, double roughness)` | Liest die bilineare Richtungsalbedo `E(cosTheta, roughness)` aus der LUT. | `cosTheta`: Kosinus des Einfalls- oder Blickwinkels in `[0, 1]`<br>`roughness`: perzeptuelle Rauheit in `[0, 1]` | Richtungsalbedo in `[0, 1]` | – |
| `double sampleAverageAlbedo(double roughness)` | Liest die mittlere hemisphärische Albedo `E_avg(roughness)` aus der 1D-LUT. | `roughness`: perzeptuelle Rauheit in `[0, 1]` | mittlere Albedo in `[0, 1]` | – |
| `static double evaluateSingleScatter(double nDotV, double nDotL, double nDotH, double vDotH, double roughness, double f0)` | Wertet den klassischen Single-Scattering-GGX-BRDF für einen einzelnen Farbkanal aus. | `nDotV`: `N·V` in `(0, 1]`<br>`nDotL`: `N·L` in `(0, 1]`<br>`nDotH`: `N·H` in `[0, 1]`<br>`vDotH`: `V·H` in `[0, 1]`<br>`roughness`: perzeptuelle Rauheit in `[0, 1]`<br>`f0`: Basis-Fresnel-Reflexion bei senkrechtem Einfall in `[0, 1]` | BRDF-Wert `f_ss` | – |
| `double evaluateMultiScatterTerm(double nDotV, double nDotL, double roughness, double f0)` | Wertet ausschließlich den Kulla-Conty-Multi-Scattering-Korrekturterm aus. | `nDotV`: `N·V` in `(0, 1]`<br>`nDotL`: `N·L` in `(0, 1]`<br>`roughness`: perzeptuelle Rauheit in `[0, 1]`<br>`f0`: Basis-Fresnel-Reflexion in `[0, 1]` | zusätzlicher BRDF-Term `f_ms` | – |
| `double evaluate(double nDotV, double nDotL, double nDotH, double vDotH, double roughness, double f0)` | Wertet den vollständigen energieerhaltenden Multi-Scattering-GGX-BRDF (`f_ss + f_ms`) aus. | `nDotV`: `N·V` in `(0, 1]`<br>`nDotL`: `N·L` in `(0, 1]`<br>`nDotH`: `N·H` in `[0, 1]`<br>`vDotH`: `V·H` in `[0, 1]`<br>`roughness`: perzeptuelle Rauheit in `[0, 1]`<br>`f0`: Basis-Fresnel-Reflexion in `[0, 1]` | vollständiger BRDF-Wert | – |
| `double whiteFurnaceTest(double cosThetaV, double roughness, int thetaSteps, int phiSteps, boolean includeMultiScatter)` | Führt einen numerischen weißen Furnace-Test (`F0 = 1`, konstante Umgebungsleuchtdichte `1`) über die obere Halbkugel aus. | `cosThetaV`: Kosinus des Blickwinkels in `(0, 1]`<br>`roughness`: perzeptuelle Rauheit in `[0, 1]`<br>`thetaSteps`: Stützstellen entlang des Polarwinkels (`>= 8`)<br>`phiSteps`: Stützstellen entlang des Azimutwinkels (`>= 8`)<br>`includeMultiScatter`: `true` für Multi-Scattering-GGX, `false` für Single-Scattering-Referenz | Anteil der reflektierten Energie (Zielwert nahe `1.0`) | – |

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

## `MuscleDeformer`

```text
final class MuscleDeformer
```

Volumenerhaltende Ellipsoid-Muskel-Simulation mit Kontraktion und optionaler Jiggle-Dynamik (`#4920`). Bei Beugung eines Gelenks verkürzt sich die Längsachse (Y) des Muskel-Ellipsoids exakt so, dass sich die Querachsen (X/Z) um den konfigurierten Prozentsatz wölben und das Volumen `(4/3) · π · rx · ry · rz` konstant bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MuscleDeformer(MuscleDeformer.MuscleSpec spec)` | Erzeugt einen Muskel-Deformer mit moderater Jiggle-Dämpfung. | `spec`: Muskel-Spezifikation | – |
| `MuscleDeformer(MuscleDeformer.MuscleSpec spec, float stiffness, float damping)` | Erzeugt einen Muskel-Deformer mit konfigurierbarer Sekundärfeder. | `spec`: Muskel-Spezifikation<br>`stiffness`: Federsteifigkeit (&gt; 0)<br>`damping`: Dämpfung (&ge; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MuscleDeformer.MuscleState evaluateStatic(float flexAngleRad)` | Berechnet den statischen, volumenerhaltenden Zustand für einen gegebenen Beugewinkel. | `flexAngleRad`: aktueller Gelenk-Beugewinkel in Radiant | Muskelzustand | – |
| `MuscleDeformer.MuscleState update(float dt, float flexAngleRad)` | Aktualisiert den Zustand inklusive gedämpfter Jiggle-Dynamik um `dt`. | `dt`: Zeitschritt in Sekunden (&ge; 0)<br>`flexAngleRad`: aktueller Gelenk-Beugewinkel in Radiant | neuer Muskelzustand | – |
| `MuscleDeformer.MuscleState reset(float flexAngleRad)` | Setzt Kontraktion und Jiggle-Geschwindigkeit auf den statischen Zielzustand zurück. | `flexAngleRad`: Beugewinkel in Radiant | gesetzter Muskelzustand | – |
| `Vector3f deformPoint(Vector3f localPoint, MuscleDeformer.MuscleState state, Vector3f out)` | Verformt einen Punkt im lokalen Muskelraum entsprechend dem gegebenen Zustand. | `localPoint`: Punkt im Ruhe-Muskelraum<br>`state`: Muskelzustand<br>`out`: Zielvektor | `out` | – |
| `MuscleDeformer.MuscleSpec spec()` | Liefert die Muskel-Spezifikation. | – | Spezifikation | – |

## `MuscleDeformer.MuscleSpec`

```text
static final record MuscleDeformer.MuscleSpec
```

Beschreibung eines Muskel-Ellipsoids in Ruhe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Muskelname |
| `restRadiusX` | `float` | Ruhe-Radius X (quer) (&gt; 0) |
| `restRadiusY` | `float` | Ruhe-Radius Y (längs) (&gt; 0) |
| `restRadiusZ` | `float` | Ruhe-Radius Z (quer) (&gt; 0) |
| `maxFlexAngleRad` | `float` | Beugewinkel in Radiant für volle Kontraktion (&gt; 0) |
| `maxBulgeFraction` | `float` | maximale relative Querwölbung (z. B. `0.25f` für +25 %) (&ge; 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MuscleSpec(String name, float restRadiusX, float restRadiusY, float restRadiusZ, float maxFlexAngleRad, float maxBulgeFraction)` | Validiert Name und Abmessungen. | `name`: Muskelname<br>`restRadiusX`: Ruhe-Radius X<br>`restRadiusY`: Ruhe-Radius Y<br>`restRadiusZ`: Ruhe-Radius Z<br>`maxFlexAngleRad`: maximaler Beugewinkel<br>`maxBulgeFraction`: maximale Querwölbung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `float restRadiusX()` | – | – | – | – |
| `float restRadiusY()` | – | – | – | – |
| `float restRadiusZ()` | – | – | – | – |
| `float maxFlexAngleRad()` | – | – | – | – |
| `float maxBulgeFraction()` | – | – | – | – |

## `MuscleDeformer.MuscleState`

```text
static final record MuscleDeformer.MuscleState
```

Momentaner Verformungszustand eines Muskels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `radiusX` | `float` | aktueller Quer-Radius X |
| `radiusY` | `float` | aktueller Längs-Radius Y |
| `radiusZ` | `float` | aktueller Quer-Radius Z |
| `bulgeFraction` | `float` | aktuelle relative Querwölbung |
| `volumeRatio` | `float` | Verhältnis `aktuellesVolumen / ruheVolumen` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MuscleState(float radiusX, float radiusY, float radiusZ, float bulgeFraction, float volumeRatio)` | – | `radiusX`<br>`radiusY`<br>`radiusZ`<br>`bulgeFraction`<br>`volumeRatio` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float radiusX()` | – | – | – | – |
| `float radiusY()` | – | – | – | – |
| `float radiusZ()` | – | – | – | – |
| `float bulgeFraction()` | – | – | – | – |
| `float volumeRatio()` | – | – | – | – |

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
| `void setMirrored(boolean value)` | Zeichnet seitenverkehrt, für Rechts-nach-links-Sprachen: Ecken-Ornamente und Anschrägungen wechseln die Seite (`#2748`). | `value`: seitenverkehrt | – | – |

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
