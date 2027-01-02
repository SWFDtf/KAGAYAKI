# `de.swfdtf.graphics`: TextTagParser.TextStyle bis UiLayerPass.Effect

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `TextTagParser.TextStyle`

```text
static final record TextTagParser.TextStyle
```

Immutable active style state attached to a `TextSpan`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bold` | `boolean` | whether bold weight/embolden rendering is active |
| `italic` | `boolean` | whether italic slant rendering is active |
| `underline` | `boolean` | whether underline decoration is active |
| `strikethrough` | `boolean` | whether strikethrough decoration is active |
| `smallCaps` | `boolean` | whether lowercase letters are rendered as small capitals |
| `colorHex` | `String` | optional hex color override (e.g. `"#RRGGBB"`), or `null` for default color |
| `alpha` | `float` | opacity multiplier in `[0, 1]` (default `1.0f`) |
| `fontSize` | `float` | absolute pixel font size override (`<= 0` inherits base size) |
| `sizeDelta` | `float` | relative pixel size offset applied after `fontSize`/base size |
| `fontPath` | `String` | optional font asset path override, or `null` for default font |
| `kerning` | `float` | extra per-character horizontal spacing in pixels |
| `cps` | `float` | local typewriter speed in chars/sec (`< 0` uses controller default, `0` = instant) |
| `wave` | `boolean` | whether sine-wave vertical animation is active |
| `jitter` | `boolean` | whether jitter/shake animation is active |
| `gradientStartHex` | `String` | optional left/start gradient hex color, or `null` |
| `gradientEndHex` | `String` | optional right/end gradient hex color, or `null` |
| `hyperlinkTarget` | `String` | optional hyperlink target action string from `{a=...}`, or `null` |
| `otFeatures` | `String` | optional OpenType feature list from `{ot=smcp,onum}` (see `FontFeatureSet#parse(String)`), or `null` |
| `axisSettings` | `String` | optional variable-font axis list from `{axis=wght:650,wdth:90}` (see `VariationAxisSettings#parse(String)`), or `null` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `TextTagParser.TextStyle` | – | Default neutral text style with no active tags. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextStyle(boolean bold, boolean italic, boolean underline, boolean strikethrough, boolean smallCaps, String colorHex, float alpha, float fontSize, float sizeDelta, String fontPath, float kerning, float cps, boolean wave, boolean jitter, String gradientStartHex, String gradientEndHex, String hyperlinkTarget, String otFeatures, String axisSettings)` | – | `bold`<br>`italic`<br>`underline`<br>`strikethrough`<br>`smallCaps`<br>`colorHex`<br>`alpha`<br>`fontSize`<br>`sizeDelta`<br>`fontPath`<br>`kerning`<br>`cps`<br>`wave`<br>`jitter`<br>`gradientStartHex`<br>`gradientEndHex`<br>`hyperlinkTarget`<br>`otFeatures`<br>`axisSettings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FontFeatureSet featureSet()` | Liefert die aktiven OpenType-Features dieses Stils (`#2649`). | – | Feature-Menge, nie `null` | – |
| `VariationAxisSettings axes()` | Liefert die Variable-Font-Achsenwerte dieses Stils (`#2637`). | – | Achsenwerte, nie `null` | – |
| `float resolveFontSize(float baseFontSize)` | Resolves the effective pixel font size given the layout's base font size. | `baseFontSize`: base font size in pixels | effective pixel font size clamped to at least `1.0f` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean bold()` | – | – | – | – |
| `boolean italic()` | – | – | – | – |
| `boolean underline()` | – | – | – | – |
| `boolean strikethrough()` | – | – | – | – |
| `boolean smallCaps()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |
| `float alpha()` | – | – | – | – |
| `float fontSize()` | – | – | – | – |
| `float sizeDelta()` | – | – | – | – |
| `String fontPath()` | – | – | – | – |
| `float kerning()` | – | – | – | – |
| `float cps()` | – | – | – | – |
| `boolean wave()` | – | – | – | – |
| `boolean jitter()` | – | – | – | – |
| `String gradientStartHex()` | – | – | – | – |
| `String gradientEndHex()` | – | – | – | – |
| `String hyperlinkTarget()` | – | – | – | – |
| `String otFeatures()` | – | – | – | – |
| `String axisSettings()` | – | – | – | – |

## `Texture`

```text
final class Texture
```

Immutable-metadata OpenGL 2D texture handle storing pixel data in premultiplied RGBA8 format. All textures uploaded via `createFromRgba(int, int, byte[], boolean, String)` use `GL_LINEAR` min/mag filtering by default and `GL_CLAMP_TO_EDGE` wrapping to avoid dark halo fringes and edge bleeding under `GL_ONE, GL_ONE_MINUS_SRC_ALPHA` blending.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Texture(int textureId, int width, int height, String name, boolean premultiplied, boolean fallback)` | Constructs a `Texture` descriptor wrapping an OpenGL texture handle. | `textureId`: OpenGL texture ID (`>= 0`)<br>`width`: texture width in pixels (`> 0`)<br>`height`: texture height in pixels (`> 0`)<br>`name`: diagnostic texture name or asset key (normalized to `""` if `null`)<br>`premultiplied`: `true` if stored texels are premultiplied RGBA<br>`fallback`: `true` if this texture is a generated missing-asset placeholder | `IllegalArgumentException`: if `textureId < 0` or dimensions are non-positive |
| `Texture(int textureId, int width, int height, String name, boolean premultiplied)` | Constructs a non-fallback `Texture` descriptor wrapping an OpenGL texture handle. | `textureId`: OpenGL texture ID (`>= 0`)<br>`width`: texture width in pixels (`> 0`)<br>`height`: texture height in pixels (`> 0`)<br>`name`: diagnostic texture name or asset key<br>`premultiplied`: `true` if stored texels are premultiplied RGBA | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] premultiplyRgba(byte[] straightRgba)` | Converts straight (unassociated) RGBA8 bytes `[R, G, B, A, ...]` into premultiplied RGBA8 bytes `[R*A, G*A, B*A, A, ...]` using rounded integer scaling `(c * a + 127) / 255`. The input array is never mutated; a new array of equal length is returned. | `straightRgba`: tightly packed straight RGBA8 byte array (length divisible by 4, non-null) | newly allocated premultiplied RGBA8 byte array | `NullPointerException`: if `straightRgba` is `null`<br>`IllegalArgumentException`: if `straightRgba.length % 4 != 0` |
| `static boolean verifyPremultipliedBuffer(byte[] rgbaBytes)` | Verifies whether a tightly packed RGBA8 buffer satisfies the premultiplied-alpha invariant (`R <= A`, `G <= A`, `B <= A` for every texel) so bilinear downscaling does not introduce dark fringe halos. | `rgbaBytes`: RGBA8 buffer to verify (length divisible by 4) | `true` if every texel has `max(R, G, B) <= A` | – |
| `static byte[] unpremultiplyRgba(byte[] premulRgba)` | Converts a premultiplied RGBA8 buffer back to straight RGBA8 bytes (zeroing RGB where `A == 0`). | `premulRgba`: premultiplied RGBA8 buffer (length divisible by 4) | newly allocated straight RGBA8 buffer | – |
| `static Texture createFromRgba(int width, int height, byte[] rgbaBytes, boolean alreadyPremultiplied, String name)` | Uploads an RGBA8 pixel buffer to a new OpenGL `GL_TEXTURE_2D` with `GL_LINEAR` filtering and `GL_CLAMP_TO_EDGE` wrapping, converting straight RGBA to premultiplied RGBA when `alreadyPremultiplied` is `false`. | `width`: texture width in pixels (`> 0`)<br>`height`: texture height in pixels (`> 0`)<br>`rgbaBytes`: tightly packed top-to-bottom RGBA8 pixel bytes (`4 * width * height`)<br>`alreadyPremultiplied`: `true` if `rgbaBytes` is already premultiplied<br>`name`: diagnostic texture name or asset key | uploaded `Texture` | – |
| `long getLastUsedNanos()` | Zeitpunkt der letzten Bindung bzw. der Erzeugung (`#1285`). | – | `System#nanoTime()` | – |
| `void bind(int textureUnit)` | Activates texture unit `GL_TEXTURE0 + textureUnit` and binds this texture to `GL_TEXTURE_2D`. | `textureUnit`: zero-based texture unit index in `[0, 31]` | – | `IllegalArgumentException`: if `textureUnit` is out of range `[0, 31]`<br>`IllegalStateException`: if this texture has been disposed or has `textureId == 0` |
| `void unbind()` | Unbinds any 2D texture from the currently active texture unit (`glBindTexture(GL_TEXTURE_2D, 0)`). | – | – | – |
| `void dispose()` | Releases the underlying OpenGL texture object. Safe to invoke multiple times or headlessly. | – | – | – |
| `int getTextureId()` | Returns the native OpenGL texture ID. | – | native OpenGL texture ID, or `0` after `dispose()` | – |
| `int getWidth()` | Returns the texture width in pixels. | – | texture width in pixels | – |
| `int getHeight()` | Returns the texture height in pixels. | – | texture height in pixels | – |
| `String getName()` | Returns the diagnostic texture name or asset key. | – | diagnostic texture name or asset key | – |
| `boolean isPremultiplied()` | Returns whether the texture stores premultiplied RGBA texels. | – | `true` if the texture stores premultiplied RGBA texels | – |
| `boolean isFallback()` | Returns whether this texture is a generated missing-asset fallback. | – | `true` if this texture is a generated missing-asset fallback | – |
| `long getEstimatedMemoryBytes()` | Returns the estimated RGBA8 VRAM footprint of this texture in bytes. | – | `(long) width * height * 4L` (plus ~33% when mipmaps are enabled) | – |
| `Texture.SamplingMode getSamplingMode()` | Returns the configured `SamplingMode`. | – | configured `SamplingMode` | – |
| `void setSamplingMode(Texture.SamplingMode samplingMode, boolean applyGlParameters)` | Sets the texture sampling mode (`SamplingMode#LINEAR` or `SamplingMode#NEAREST`) and updates OpenGL texture parameters if a live texture handle is present and `applyGlParameters` is `true`. | `samplingMode`: sampling mode (must not be `null`)<br>`applyGlParameters`: whether to issue `glTexParameteri` immediately on the current GL context | – | – |
| `boolean isMipmapsEnabled()` | Returns whether mipmap generation is enabled for downscaled CG rendering. | – | `true` if mipmaps are enabled | – |
| `void configureMipmaps(boolean enabled, float anisotropyLevel, boolean applyGlParameters)` | Configures mipmap generation and anisotropic filtering level metadata, optionally generating OpenGL mipmaps immediately when a GL context is current. | `enabled`: whether mipmaps are enabled<br>`anisotropyLevel`: requested anisotropy factor (`>= 1.0f`)<br>`applyGlParameters`: whether to generate mipmaps and apply filters immediately in OpenGL | – | – |
| `float getAnisotropyLevel()` | Returns the configured anisotropic filtering level. | – | anisotropy level (`>= 1.0f`) | – |
| `boolean isDisposed()` | Returns whether `dispose()` has been called. | – | `true` if `dispose()` has been called | – |

## `Texture.SamplingMode`

```text
static final enum Texture.SamplingMode
```

Texture magnification/minification filtering mode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Smooth bilinear interpolation suitable for illustrated art and UI. |
| `NEAREST` | Crisp nearest-neighbor sampling suitable for pixel art. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Texture.SamplingMode[] values()` | – | – | – | – |
| `static Texture.SamplingMode valueOf(String name)` | – | `name` | – | – |

## `TextureCompressionPreset`

```text
final enum TextureCompressionPreset
```

Texturkompressions-Voreinstellungen je Asset-Klasse mit plattformbezogener Zielauswahl (`#5639`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UI` | UI: verlustfrei (RGBA8, nicht vormultipliziert, ohne Mipmaps) auf allen Plattformen. |
| `BACKGROUND` | Hintergründe: BC7 auf dem Desktop, ASTC 6×6 auf Mobilgeräten. |
| `SPRITE` | Sprites: BC7 auf dem Desktop, ASTC 4×4 auf Mobilgeräten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TextureCompressionPreset[] values()` | – | – | – | – |
| `static TextureCompressionPreset valueOf(String name)` | – | `name` | – | – |
| `TextureCompressionPreset.Format formatFor(TextureCompressionPreset.TargetPlatform platform)` | Wählt das Zielformat dieses Presets für eine Plattform. | `platform`: Zielplattform | Zielformat | – |

## `TextureCompressionPreset.Format`

```text
static final enum TextureCompressionPreset.Format
```

Zielformat eines Artefakts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | Unkomprimiertes RGBA8 (`VK_FORMAT_R8G8B8A8_UNORM`). |
| `BC7` | BC7 4×4. |
| `ASTC_4X4` | ASTC LDR 4×4. |
| `ASTC_6X6` | ASTC LDR 6×6. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TextureCompressionPreset.Format[] values()` | – | – | – | – |
| `static TextureCompressionPreset.Format valueOf(String name)` | – | `name` | – | – |
| `int vkFormat()` | Liefert das Vulkan-Format für den KTX2-Header. | – | `VkFormat`-Wert | – |
| `byte[] encode(int width, int height, byte[] rgba)` | Komprimiert ein RGBA8-Bild in dieses Format. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: `width * height * 4` Bytes | Nutzdaten eines Mip-Levels | – |
| `long levelBytes(int width, int height)` | Größe eines Mip-Levels in diesem Format. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | Bytes | – |

## `TextureCompressionPreset.TargetPlatform`

```text
static final enum TextureCompressionPreset.TargetPlatform
```

Zielplattform des Imports.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Windows, Linux, macOS: BC7. |
| `MOBILE` | Android, iOS: ASTC. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TextureCompressionPreset.TargetPlatform[] values()` | – | – | – | – |
| `static TextureCompressionPreset.TargetPlatform valueOf(String name)` | – | `name` | – | – |

## `TextureImporter`

```text
final class TextureImporter
```

Textur-Import nach `TextureCompressionPreset` (`#5639`): erzeugt ein KTX2-Artefakt und schreibt Format und Größe ins Import-Log (Kategorie `{@value #LOG_CATEGORY}`). Verlustbehaftete Presets laufen durch Kantenausblutung (`PremultipliedAlpha`, `#5650`), gammakorrekte Mipmaps (`MipmapGenerator`, `#5649`), Premultiplication und Blockkompression. `TextureCompressionPreset#UI` speichert die Quellpixel unverändert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOG_CATEGORY` | `String` | `"TextureImport"` | Log-Kategorie der Import-Meldungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureImporter(EngineLogger logger)` | Erzeugt einen Importer. | `logger`: Ziel des Import-Logs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TextureImporter.ImportedTexture importTexture(String assetPath, int width, int height, byte[] rgba, TextureCompressionPreset preset, TextureCompressionPreset.TargetPlatform platform)` | Importiert eine Textur. | `assetPath`: Asset-Pfad für das Log<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln<br>`rgba`: nicht vormultipliziertes RGBA8<br>`preset`: Voreinstellung der Asset-Klasse<br>`platform`: Zielplattform | Artefakt samt Metadaten | – |

## `TextureImporter.ImportedTexture`

```text
static final record TextureImporter.ImportedTexture
```

Ergebnis eines Imports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `format` | `TextureCompressionPreset.Format` | Zielformat |
| `levelCount` | `int` | Anzahl der Mip-Stufen |
| `premultiplied` | `boolean` | `true`, wenn die Pixel vormultipliziert gespeichert sind |
| `ktx2` | `byte[]` | KTX2-Artefakt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportedTexture(TextureCompressionPreset.Format format, int levelCount, boolean premultiplied, byte[] ktx2)` | – | `format`<br>`levelCount`<br>`premultiplied`<br>`ktx2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TextureCompressionPreset.Format format()` | – | – | – | – |
| `int levelCount()` | – | – | – | – |
| `boolean premultiplied()` | – | – | – | – |
| `byte[] ktx2()` | – | – | – | – |

## `TextureManager`

```text
final class TextureManager
```

Pure LWJGL / STB texture loader, CPU image codec helper, procedural fallback generator, and canonical-path GPU texture cache. Decodes images via `STBImage`, converts straight RGBA8 pixels to premultiplied RGBA8, and uploads them to OpenGL 2D textures. Missing or corrupt assets never crash the engine: a structured warning is logged through `EngineLogger` and a cached magenta/dark-purple diagonal-hatched fallback `Texture` (`Texture#isFallback()``== true`) is returned instead.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FALLBACK_WIDTH` | `int` | `128` | Default width in pixels for the generated missing-asset fallback texture. |
| `DEFAULT_FALLBACK_HEIGHT` | `int` | `128` | Default height in pixels for the generated missing-asset fallback texture. |
| `DEFAULT_MEMORY_BUDGET_BYTES` | `long` | `536870912` | Default texture VRAM budget in bytes (512 MiB). |
| `DEFAULT_MAX_UPLOADS_PER_FRAME` | `int` | `2` | Default cap on deferred texture uploads per frame to prevent GPU stalls. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextureManager()` | Creates a `TextureManager` with an internal default `EngineLogger` and no asset root. | – | – |
| `TextureManager(EngineLogger logger)` | Creates a `TextureManager` logging warnings to `logger` with no asset root. | `logger`: structured engine logger (must not be `null`) | – |
| `TextureManager(Path assetRoot)` | Creates a `TextureManager` with an internal default `EngineLogger` and base asset root. | `assetRoot`: optional root directory used to resolve relative asset paths (may be `null`) | – |
| `TextureManager(EngineLogger logger, Path assetRoot)` | Creates a `TextureManager` with an explicit `EngineLogger` and optional base asset root. | `logger`: structured engine logger (must not be `null`)<br>`assetRoot`: optional root directory for resolving relative paths (may be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] generateMissingAssetRgba(int width, int height)` | Generates a crisp magenta (`#FF00FF`) and dark-purple (`#1A0A1E`) diagonal-hatched warning frame with a solid 2-pixel magenta border in tightly packed RGBA8 format. All pixels are fully opaque (`A = 255`), making the generated buffer valid as both straight and premultiplied RGBA8. | `width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`) | tightly packed top-to-bottom RGBA8 pixel array of length `4 * width * height` | `IllegalArgumentException`: if `width <= 0` or `height <= 0` |
| `static void writePng(Path destination, int width, int height, byte[] straightRgba)` | Writes straight RGBA8 pixel bytes to a PNG file via `STBImageWrite#stbi_write_png`, automatically creating missing parent directories. | `destination`: target PNG file path (must not be `null`)<br>`width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`)<br>`straightRgba`: tightly packed top-to-bottom straight RGBA8 bytes (`4 * width * height`) | – | `IllegalArgumentException`: if dimensions are non-positive or byte array length mismatches<br>`UncheckedIOException`: if parent directory creation fails<br>`IllegalStateException`: if `stbi_write_png` fails to encode or write the file |
| `static byte[] readImageFileRgba(Path path, int[] outSize)` | Decodes an image file (PNG, JPG, BMP, TGA, etc.) on the CPU into straight RGBA8 bytes using `STBImage#stbi_load_from_memory`. | `path`: source image path (must not be `null`)<br>`outSize`: optional array of length `>= 2` receiving `[width, height]` (may be `null`) | tightly packed top-to-bottom straight RGBA8 byte array | `IllegalArgumentException`: if `outSize != null && outSize.length < 2`<br>`UncheckedIOException`: if the file cannot be read<br>`IllegalStateException`: if the file is empty or cannot be decoded by `STBImage` |
| `static byte[] decodeImageBytesRgba(byte[] fileBytes, int[] outSize, String sourceName)` | Decodes in-memory image bytes (PNG, JPEG, BMP, TGA, or lossless WebP) into straight RGBA8. | `fileBytes`: encoded image bytes (must not be `null` or empty)<br>`outSize`: optional array of length `>= 2` receiving `[width, height]`<br>`sourceName`: logical source name for error diagnostics | straight RGBA8 pixel bytes | – |
| `void setPathOverlay(UnaryOperator<Path> pathOverlay)` | Sets a redirection for resolved asset paths, e.g. the mod overlay (`#5844`). Redirected files get their own cache entry, so switching the overlay takes effect on the next load. | `pathOverlay`: redirection of absolute paths, or `null` to remove it | – | – |
| `Path resolveAssetPath(String assetPath)` | Löst einen Asset-Pfad inklusive aktivem Pfad-Overlay (`#5844`) auf den tatsächlich geladenen Dateipfad auf. | `assetPath`: relativer oder absoluter Asset-Pfad | wirksamer normalisierter Dateipfad (Original oder Mod-Überlagerung) | – |
| `void invalidateOverlayCache()` | Verwirft zwischengespeicherte Vorladebilder und nicht angepinnte Szenentexturen nach einem Wechsel des Mod-Overlays (`#5844`), sodass Änderungen sofort wirken. | – | – | – |
| `void setResourceProvider(ResourceProvider resourceProvider)` | Attaches an optional `ResourceProvider` fallback for loading textures directly from packed `.vpak` archives when loose files are absent on disk. | `resourceProvider`: resource provider instance (may be `null`) | – | – |
| `boolean isPackaged(String relativePath)` | Liefert, ob das Spielpaket (`.vpak` oder JAR) die Datei enthält. | `relativePath`: Pfad relativ zum Projekt | `true`, wenn ein Paket angebunden ist und die Datei kennt | – |
| `Texture loadTexture(String assetPath)` | Loads (or retrieves from cache) a premultiplied OpenGL `Texture` from an asset path string. Relative paths are resolved against `getAssetRoot()` when set. Missing, unreadable, or corrupt assets log a structured warning via `EngineLogger` and return the cached fallback texture (`Texture#isFallback()``== true`). | `assetPath`: path or asset key relative to `getAssetRoot()` or absolute | cached or newly uploaded `Texture`, or the cached fallback texture on failure | – |
| `Texture loadTexture(Path path)` | Loads (or retrieves from cache) a premultiplied OpenGL `Texture` from a filesystem `Path`. Missing, unreadable, or corrupt files log a structured warning via `EngineLogger` and return the cached fallback texture (`Texture#isFallback()``== true`). | `path`: filesystem path to the image asset | cached or newly uploaded `Texture`, or the cached fallback texture on failure | – |
| `void setMaxTextureDimension(int maxTextureDimension)` | Begrenzt die Kantenlänge neu geladener Dateitexturen (`#5581`, `#5483`); die logische Größe bleibt erhalten. | `maxTextureDimension`: größte Kantenlänge in Pixeln, mindestens `1` | – | – |
| `int getMaxTextureDimension()` | Liefert die aktuelle Obergrenze für Texturkanten in Pixeln (`#5483`). | – | maximale Kantenlänge in Pixeln | – |
| `List<TextureBudgetPolicy.Decision> getDownscaledAssets()` | Liefert alle unter der aktiven Budget-Richtlinie verkleinerten Texturen (`#5483`). | – | unveränderliche Protokollliste | – |
| `Texture getOrCreateFallbackTexture()` | Returns the cached fallback `Texture`, creating and uploading it on first demand. | – | cached fallback `Texture` with `Texture#isFallback()``== true` | – |
| `Texture getCached(String assetPath)` | Looks up a previously loaded texture in the cache without loading from disk. | `assetPath`: asset path string | cached `Texture`, or `null` if not cached or invalid path | – |
| `Texture getCached(Path path)` | Looks up a previously loaded texture in the cache without loading from disk. | `path`: filesystem path | cached `Texture`, or `null` if not cached | – |
| `int getCacheSize()` | Returns the number of non-fallback textures currently stored in the cache. | – | number of non-fallback textures currently stored in the cache | – |
| `Path getAssetRoot()` | Returns the configured base asset directory for relative path resolution. | – | configured base asset directory for relative path resolution, or `null` | – |
| `void setAssetRoot(Path assetRoot)` | Updates the base asset directory used when resolving relative paths. | `assetRoot`: root directory, or `null` to resolve relative to working directory | – | – |
| `EngineLogger getLogger()` | Returns the logger used for missing or corrupt texture warnings. | – | logger used for missing/corrupt texture warnings | – |
| `void clearCache()` | Disposes all cached textures (including the cached fallback texture) and clears the cache. | – | – | – |
| `void dispose()` | Disposes all OpenGL textures managed by this `TextureManager` and stops preload worker threads. Safe to call multiple times. | – | – | – |
| `CompletableFuture<Boolean> preloadAsync(String assetPath)` | Queues an asset path for asynchronous CPU image decoding on a background worker thread. Missing, invalid, or corrupt assets never throw uncaught exceptions; failures log a structured warning and resolve the returned future to `false`. | `assetPath`: relative or absolute asset path string | future completing with `true` if decoded or already cached, `false` on error | – |
| `CompletableFuture<Boolean> preloadAsync(Path path)` | Queues a filesystem image path for asynchronous CPU image decoding on a background worker thread. | `path`: image path to decode into the CPU preload cache | future completing with `true` if decoded or already cached, `false` on error | – |
| `CompletableFuture<Integer> preloadAllAsync(Collection<Path> paths)` | Queues multiple image paths concurrently on worker threads and returns a future resolving to the number of successfully decoded images. | `paths`: collection of image paths to preload | future completing with count of successfully preloaded images | – |
| `boolean isPreloaded(String assetPath)` | Returns whether an asset path currently has a CPU-decoded image ready in the preload cache. | `assetPath`: asset path string | `true` if decoded in the CPU preload cache | – |
| `boolean isPreloaded(Path path)` | Returns whether `path` currently has a CPU-decoded image ready in the preload cache. | `path`: image path | `true` if decoded in the CPU preload cache | – |
| `int getPreloadedCount()` | Returns the number of CPU-decoded images waiting in the preload cache. | – | number of preloaded CPU images | – |
| `int uploadPreloadedTextures()` | Uploads up to `Integer#MAX_VALUE` CPU-preloaded images to OpenGL on the active render thread and caches the resulting GPU `Texture` handles. | – | number of newly uploaded OpenGL textures | – |
| `int uploadPreloadedTextures(int maxUploadsPerFrame)` | Uploads at most `maxUploadsPerFrame` CPU-preloaded images to OpenGL on the active render thread, keeping per-frame upload stalls bounded during fast gallery/CG scrolling. | `maxUploadsPerFrame`: maximum textures to upload in this call (`>= 0`) | number of newly uploaded OpenGL textures | – |
| `void setMaxMemoryBudgetBytes(long maxMemoryBudgetBytes)` | Sets the maximum LRU VRAM memory budget in bytes (`<= 0` disables automatic eviction). Immediately evicts least-recently-used unpinned entries if current usage exceeds the budget. | `maxMemoryBudgetBytes`: target memory ceiling in bytes | – | – |
| `long getMaxMemoryBudgetBytes()` | Returns the configured LRU VRAM memory budget in bytes. | – | memory budget in bytes (`0` means unbounded) | – |
| `long getCurrentMemoryBytes()` | Computes total estimated RGBA8 VRAM footprint across all live cached textures. | – | estimated bytes held in texture cache | – |
| `void pinPersistent(String assetPath)` | Pins an asset key in the unified persistent texture registry so scene transitions and LRU eviction never unload shared UI frames or recurring character base textures. | `assetPath`: asset path or canonical cache key | – | – |
| `void unpinPersistent(String assetPath)` | Unpins a previously pinned persistent texture key. | `assetPath`: asset path or canonical cache key | – | – |
| `boolean isPersistentPinned(String assetPath)` | Returns whether an asset key is pinned in the persistent registry or present live in the cache. | `assetPath`: asset path | `true` if pinned persistently | – |
| `void putCachedTexture(String cacheKey, Texture texture)` | Registers or updates a texture directly under `cacheKey` (useful for testing or shared runtime atlases) and enforces the LRU memory budget. | `cacheKey`: unique lookup key<br>`texture`: texture handle | – | – |
| `int clearTransientSceneTextures()` | Evicts non-pinned scene textures while preserving persistent pinned textures on scene changes. | – | number of evicted textures | – |
| `int evictToBudget()` | Evicts least-recently-used unpinned textures until total cache bytes fit within `maxMemoryBudgetBytes`. | – | number of evicted entries | – |
| `Map<String, Texture> cachedTextures()` | Zurzeit auf der Grafikkarte liegende Texturen (`#1993`). | – | Schlüssel zu Textur | – |
| `long getEvictionCount()` | Seit dem Start wegen des Budgets verdrängte Texturen (`#1993`). | – | Anzahl | – |
| `long getEvictedBytes()` | Speicher der verdrängten Texturen (`#1993`). | – | Bytes | – |
| `boolean isCacheHit(String assetPath)` | Returns whether an asset currently resolves as an active cache hit (or pinned lookup). | `assetPath`: asset path string | `true` if present and non-disposed in cache | – |
| `void setDefaultSamplingMode(Texture.SamplingMode samplingMode)` | Sets the default `Texture.SamplingMode` applied to newly loaded textures. | `samplingMode`: sampling mode (must not be `null`) | – | – |
| `Texture.SamplingMode getDefaultSamplingMode()` | Returns the default `Texture.SamplingMode`. | – | default `Texture.SamplingMode` | – |
| `long getCacheHitCount()` | Returns total texture cache hits recorded. | – | cache hit count | – |
| `long getCacheMissCount()` | Returns total texture cache misses recorded. | – | cache miss count | – |

## `TextureManager.DecodedImage`

```text
static final record TextureManager.DecodedImage
```

CPU-decoded image payload produced asynchronously during asset preloading.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | image width in pixels (`> 0`) |
| `height` | `int` | image height in pixels (`> 0`) |
| `straightRgba` | `byte[]` | tightly packed top-to-bottom straight RGBA8 pixel bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DecodedImage(int width, int height, byte[] straightRgba)` | Validates dimensions and copies pixel bytes defensively. | `width`<br>`height`<br>`straightRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] straightRgba()` | Returns a defensive copy of the straight RGBA8 pixel bytes. | – | cloned RGBA8 byte array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `ThetaStarPathfinder2D`

```text
final class ThetaStarPathfinder2D
```

Any-Angle-Pfadsuche Theta\* und Lazy-Theta\* auf `GridMap`-Navigationsgittern (`#1139`). Sichtlinien laufen zwischen Kachelmittelpunkten und dürfen Ecken blockierter Kacheln nicht schneiden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean lineOfSight(GridPathfinder2D.GridMap grid, GridPathfinder2D.GridCell a, GridPathfinder2D.GridCell b)` | Prüft die Sichtlinie zwischen zwei Kachelmittelpunkten (alle berührten Kacheln müssen frei sein). | `grid`: Gitter<br>`a`: Start<br>`b`: Ende | `true` bei freier Sicht | – |
| `static List<GridPathfinder2D.GridCell> findPath(GridPathfinder2D.GridMap grid, GridPathfinder2D.GridCell start, GridPathfinder2D.GridCell goal, boolean lazy)` | Sucht einen Pfad beliebiger Richtung. | `grid`: Gitter<br>`start`: Start<br>`goal`: Ziel<br>`lazy`: `true` für Lazy-Theta\* (Sichtprüfung erst beim Expandieren) | Knickpunkte einschließlich Start und Ziel, leer wenn unerreichbar | – |

## `TiledMeshSprite`

```text
final class TiledMeshSprite
```

9-Slice als ein einziges Vertex-Mesh: skalierte Ecken, gekachelte Ränder, elastisches Inneres (`#1487`). Ränder werden mit konstanter Texeldichte wiederholt; die letzte Kachel wird per UV beschnitten statt gestaucht. Jede Kachel ist ein eigenes Quad (kein `GL_REPEAT`, damit Atlas-Texturen funktionieren). Vertices liegen als `x, y, u, v` vor, je Quad vier Ecken (im Uhrzeigersinn ab links oben).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiledMeshSprite(int texWidth, int texHeight, int left, int top, int right, int bottom, float scale)` | Erzeugt das Sprite. | `texWidth`: Texturbreite in Texeln<br>`texHeight`: Texturhöhe in Texeln<br>`left`: linker Rand in Texeln<br>`top`: oberer Rand in Texeln<br>`right`: rechter Rand in Texeln<br>`bottom`: unterer Rand in Texeln<br>`scale`: Pixel je Texel für Ecken und Ränder | `IllegalArgumentException`: wenn kein Mittelbereich bleibt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TiledMeshSprite.Mesh build(float width, float height)` | Baut das Mesh für die Zielgröße. | `width`: Zielbreite in Pixeln (mindestens beide Ränder)<br>`height`: Zielhöhe in Pixeln | Mesh | `IllegalArgumentException`: wenn die Größe kleiner als die Ränder ist |

## `TiledMeshSprite.Mesh`

```text
static final record TiledMeshSprite.Mesh
```

Fertiges Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | `x, y, u, v` je Vertex |
| `indices` | `int[]` | Dreiecksindizes |
| `repeatsX` | `int` | Anzahl Kacheln (inklusive angeschnittener) je waagerechtem Rand |
| `repeatsY` | `int` | Anzahl Kacheln je senkrechtem Rand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] vertices, int[] indices, int repeatsX, int repeatsY)` | – | `vertices`<br>`indices`<br>`repeatsX`<br>`repeatsY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `int repeatsX()` | – | – | – | – |
| `int repeatsY()` | – | – | – | – |

## `TilemapChunkMeshBaker`

```text
final class TilemapChunkMeshBaker
```

Tilemap-Chunk-Mesh-Baker mit Greedy-Quad-Merging (`#3831`). Wandelt einen statischen Tile-Chunk (`columns × rows` Tile-IDs, `EMPTY` = leer) in einen optimierten Vertex-/Index-Puffer um. `greedyMerge` fasst benachbarte Tiles mit identischer ID zu möglichst wenigen Rechtecken zusammen (zeilenweise Läufe, dann nach unten erweitert); jedes Rechteck wird zu genau einem Quad. Weil ein verschmolzenes Quad mehrere Atlas-Tiles überdeckt, trägt jeder Vertex lokale Wiederholungs- koordinaten (`0..w`, `0..h`); der Fragment-Shader (`FRAGMENT_SHADER_GLSL`) bildet `fract(local)` auf das Atlas-Tile ab. Texture-Bleeding: Die gebackene UV-Box jedes Quads ist an allen Seiten um ein halbes Texel nach innen versetzt (Half-Texel-Inset); der Shader klemmt die Abtastposition darauf, sodass auch bei bilinearer Filterung und Subpixel-Kamerabewegung nie Texel des Nachbar-Tiles im Atlas gemischt werden. Alle Quad-Ecken liegen auf ganzzahligen Tile-Koordinaten; gemeinsame Kanten (auch T-Verbindungen zwischen unterschiedlich großen Quads) sind achsparallel und bitgleich, daher entstehen bei der Rasterisierung keine Nähte. Vertex-Layout (`FLOATS_PER_VERTEX` Floats): `x, y` (Chunk-Raum, Tile-Einheiten mal `tileSize`), `localU, localV` (Wiederholungen), `u0, v0, u1, v1` (UV-Box des Tiles mit Inset). Die `v`-Achse läuft wie die Zeilen der hochgeladenen Atlas-Daten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY` | `int` | `-1` | Tile-ID eines leeren Feldes. |
| `FLOATS_PER_VERTEX` | `int` | `8` | Floats je Vertex: `x, y, localU, localV, u0, v0, u1, v1`. |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core layout(location = 0) in vec2 aPos; layout(location = 1) in vec2 aLocal; layout(location = 2) in vec4 aRect; uniform mat4 uViewProjection; uniform vec2 uOrigin; out vec2 vLocal; flat out vec4 vRect; void main() { vLocal = aLocal; vRect = aRect; gl_Position = uViewProjection * vec4(aPos + uOrigin, 0.0, 1.0); } "` | GLSL-330-Vertex-Shader: Attribut 0 = `(x, y)`, 1 = `(localU, localV)`, 2 = UV-Box. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core in vec2 vLocal; flat in vec4 vRect; uniform sampler2D uAtlas; uniform vec2 uTileUv; uniform vec2 uInsetUv; out vec4 fragColor; void main() { vec2 origin = vRect.xy - uInsetUv; vec2 uv = clamp(origin + fract(vLocal) * uTileUv, vRect.xy, vRect.zw); fragColor = texture(uAtlas, uv); } "` | GLSL-330-Fragment-Shader: wiederholt das Tile per `fract` und klemmt auf die gebackene Inset-UV-Box. `uTileUv` ist die Tile-Größe im UV-Raum, `uInsetUv` das beim Backen verwendete Inset (ein halbes Texel, bzw. `0` ohne Inset). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TilemapChunkMeshBaker.Quad> greedyMerge(int[] tiles, int columns, int rows)` | Greedy-Merging: zerlegt alle nicht leeren Felder überlappungsfrei in Rechtecke gleicher ID. | `tiles`: Tile-IDs zeilenweise (`y * columns + x`), `EMPTY` für leer<br>`columns`: Spalten<br>`rows`: Zeilen | Rechtecke in Zeilen-Reihenfolge der linken oberen Ecke | `IllegalArgumentException`: bei falscher Feldgröße |
| `static TilemapChunkMeshBaker.Mesh bake(int[] tiles, int columns, int rows, TilemapChunkMeshBaker.Atlas atlas, float tileSize, boolean merge, boolean halfTexelInset)` | Backt einen Chunk zu einem Mesh. | `tiles`: Tile-IDs zeilenweise, `EMPTY` für leer<br>`columns`: Spalten<br>`rows`: Zeilen<br>`atlas`: Atlas-Aufteilung<br>`tileSize`: Kantenlänge eines Tiles im Chunk-Raum<br>`merge`: `true` = Greedy-Merging, `false` = ein Quad je Tile (Referenz)<br>`halfTexelInset`: `true` = UV-Box um ein halbes Texel einziehen | Mesh | `IllegalArgumentException`: bei falscher Feldgröße, ungültiger Tile-ID oder `tileSize <= 0` |

## `TilemapChunkMeshBaker.Atlas`

```text
static final record TilemapChunkMeshBaker.Atlas
```

Atlas-Aufteilung: gleich große Tiles zeilenweise ohne Rand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Atlasbreite in Texeln |
| `height` | `int` | Atlashöhe in Texeln |
| `tileWidth` | `int` | Tilebreite in Texeln |
| `tileHeight` | `int` | Tilehöhe in Texeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Atlas(int width, int height, int tileWidth, int tileHeight)` | Prüft die Maße. | `width`<br>`height`<br>`tileWidth`<br>`tileHeight` | `IllegalArgumentException`: wenn ein Maß nicht positiv ist oder der Atlas kein Tile fasst |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int columns()` | Tiles je Atlaszeile. | – | Spaltenzahl | – |
| `int rows()` | Tiles je Atlasspalte. | – | Zeilenzahl | – |
| `float[] uvBox(int tile, boolean halfTexelIn)` | UV-Box eines Tiles. | `tile`: Tile-ID (zeilenweise im Atlas)<br>`halfTexelIn`: `true` = an allen Seiten ein halbes Texel nach innen versetzt | `{u0, v0, u1, v1}` | `IllegalArgumentException`: wenn die ID außerhalb des Atlas liegt |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int tileWidth()` | – | – | – | – |
| `int tileHeight()` | – | – | – | – |

## `TilemapChunkMeshBaker.Mesh`

```text
static final record TilemapChunkMeshBaker.Mesh
```

Gebackenes Chunk-Mesh.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | Vertexdaten (`FLOATS_PER_VERTEX` Floats je Vertex, 4 Vertices je Quad) |
| `indices` | `int[]` | Dreiecksindizes (6 je Quad) |
| `quadCount` | `int` | Anzahl der Quads |
| `sourceTileCount` | `int` | Anzahl der nicht leeren Tiles der Quelle (= Quads ohne Merging) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] vertices, int[] indices, int quadCount, int sourceTileCount)` | – | `vertices`<br>`indices`<br>`quadCount`<br>`sourceTileCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double quadReduction()` | Anteil eingesparter Quads gegenüber einem Quad je Tile. | – | Wert in `[0, 1]`; `0` bei leerem Chunk | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `int quadCount()` | – | – | – | – |
| `int sourceTileCount()` | – | – | – | – |

## `TilemapChunkMeshBaker.Quad`

```text
static final record TilemapChunkMeshBaker.Quad
```

Ein verschmolzenes Rechteck gleicher Tiles.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Spalte |
| `y` | `int` | obere Zeile |
| `width` | `int` | Breite in Tiles |
| `height` | `int` | Höhe in Tiles |
| `tile` | `int` | Tile-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quad(int x, int y, int width, int height, int tile)` | – | `x`<br>`y`<br>`width`<br>`height`<br>`tile` | – |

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
| `int tile()` | – | – | – | – |

## `TileMotionBlurPass`

```text
final class TileMotionBlurPass implements AutoCloseable
```

Bewegungsunschärfe für Kamera und Objekte mit Velocity-Tile-Nachbarschaft (`#1691`). Geschwindigkeit ist wie beim TAA-Velocity-Buffer `aktuell − vorher` in Pixeln (RG, Float). Die Gewichtung folgt McGuire: Ein Vordergrundpixel trägt nur so weit bei, wie seine eigene Bewegung reicht, daher blutet scharfer Vordergrund nicht in einen bewegten Hintergrund.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TILE` | `int` | `16` | Kachelgröße und größte Unschärfelänge in Pixeln. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileMotionBlurPass(int width, int height)` | Legt die Kacheltextur an. | `width`: Bildbreite<br>`height`: Bildhöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] cameraVelocity(Matrix4f previous, Matrix4f current, float x, float y, float z, int width, int height)` | Kamerabedingte Geschwindigkeit eines ruhenden Weltpunkts in Pixeln (`aktuell − vorher`). | `previous`: Kameramatrix des Vorframes<br>`current`: aktuelle Kameramatrix<br>`x`: Welt X<br>`y`: Welt Y<br>`z`: Welt Z<br>`width`: Bildbreite<br>`height`: Bildhöhe | Geschwindigkeit | – |
| `void render(int colorTexture, int velocityTexture, int linearDepthTexture, int targetFbo)` | Rendert die Bewegungsunschärfe. | `colorTexture`: Szene<br>`velocityTexture`: Geschwindigkeit in Pixeln (RG, Float)<br>`linearDepthTexture`: Distanz (R, Float)<br>`targetFbo`: Ziel | – | – |
| `void close()` | – | – | – | – |

## `TiltShiftDofPass`

```text
final class TiltShiftDofPass
```

Tilt-Shift-Miniatureffekt (#1570), CPU-Referenz. Eine schräge Schärfeebene wird als Band um eine Gerade durch den Fokuspunkt definiert. Der Unschärferadius wächst linear mit dem Abstand zum Band und ist innerhalb des Bandes null. Zusätzlich wird die Sättigung angehoben, damit die Diorama-Optik entsteht. Fokuspunkt, Winkel und Bandbreite lassen sich zur Laufzeit verschieben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiltShiftDofPass(int width, int height, int maxRadius)` | Erzeugt den Pass mit einem Fokusband in der Bildmitte und horizontaler Ausrichtung. | `width`: Bildbreite<br>`height`: Bildhöhe<br>`maxRadius`: maximaler Unschärferadius in Pixeln (0 bis 16) | `IllegalArgumentException`: bei ungültigen Maßen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setFocus(double centerX, double centerY, double angleRadians, double bandHalfWidth)` | Legt das scharfe Band fest. | `centerX`: x-Koordinate des Fokuspunkts in Pixeln<br>`centerY`: y-Koordinate des Fokuspunkts in Pixeln<br>`angleRadians`: Neigung der Fokuslinie in Radiant, 0 ist horizontal<br>`bandHalfWidth`: halbe Breite des scharfen Bandes in Pixeln (mindestens 0) | – | `IllegalArgumentException`: bei nicht-endlichen Werten oder negativer Bandbreite |
| `void setSaturation(double factor)` | Legt die Sättigungsverstärkung fest. 1 lässt die Farben unverändert. | `factor`: Faktor im Bereich 0 bis 2 | – | `IllegalArgumentException`: bei Werten außerhalb des Bereichs |
| `double blurRadiusAt(int x, int y)` | Unschärferadius an einer Pixelposition. | `x`: Pixel-x<br>`y`: Pixel-y | Radius in Pixeln von 0 bis `maxRadius` | – |
| `int[] apply(int[] argb)` | Wendet Unschärfe und Sättigung auf ein Bild an. | `argb`: Eingabepixel als ARGB, Länge `width * height` | verarbeitetes Bild gleicher Größe | `IllegalArgumentException`: bei falscher Pixelanzahl |

## `TiltShiftProfile`

```text
final record TiltShiftProfile
```

Stufenlos einstellbares Tilt-Shift-Profil (`#1764`): Fokusband-Winkel, Bandbreite und Sättigungs-Boost. Alle Werte sind kontinuierlich; `lerp(TiltShiftProfile, double)` interpoliert zwischen zwei Profilen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `angleRadians` | `double` | Winkel der Fokuslinie im Bildschirmraum (Bogenmaß, beliebig, wird nicht geklemmt) |
| `bandHalfWidth` | `double` | halbe Breite des scharfen Bandes in Pixeln, geklemmt auf `[MIN_BAND, MAX_BAND]` |
| `saturation` | `double` | Sättigungsfaktor, geklemmt auf `[MIN_SATURATION, MAX_SATURATION]` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_BAND` | `double` | `0.5` | Kleinste zulässige halbe Bandbreite in Pixeln. |
| `MAX_BAND` | `double` | `512.0` | Größte zulässige halbe Bandbreite in Pixeln. |
| `MIN_SATURATION` | `double` | `0.0` | Kleinster zulässiger Sättigungsfaktor (0 = Graustufen). |
| `MAX_SATURATION` | `double` | `3.0` | Größter zulässiger Sättigungsfaktor. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiltShiftProfile(double angleRadians, double bandHalfWidth, double saturation)` | Erzeugt ein Profil und klemmt Bandbreite und Sättigung auf ihre Grenzen. | `angleRadians`<br>`bandHalfWidth`<br>`saturation` | `IllegalArgumentException`: wenn ein Wert nicht endlich ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TiltShiftProfile lerp(TiltShiftProfile other, double t)` | Interpoliert linear zwischen zwei Profilen; `t` wird auf `[0, 1]` geklemmt. | `other`: Zielprofil für `t = 1`<br>`t`: Interpolationsfaktor | interpoliertes Profil | `IllegalArgumentException`: wenn `t` nicht endlich ist |
| `void applyTo(TiltShiftDofPass pass, double centerX, double centerY)` | Schreibt dieses Profil in einen Tilt-Shift-Pass. | `pass`: Ziel-Pass<br>`centerX`: Fokuszentrum X in Pixeln<br>`centerY`: Fokuszentrum Y in Pixeln | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double angleRadians()` | – | – | – | – |
| `double bandHalfWidth()` | – | – | – | – |
| `double saturation()` | – | – | – | – |

## `TimelineFrameScheduler`

```text
final class TimelineFrameScheduler implements AutoCloseable
```

Frame-Scheduler auf Timeline-Semaphoren (`#4624`). Ersetzt Fences pro Frame durch je eine monoton steigende `TimelineSemaphore` pro Queue: Frame `n` signalisiert auf der Grafik-Queue den Wert `n`; bevor die CPU den Frame-Slot `n mod F` wieder beschreibt, wartet sie auf `n − F` (F = Frames-in-Flight). Asynchrone Uploads laufen auf der Transfer-Queue und signalisieren deren Timeline; ein Frame, der Uploads verbraucht, wartet in seinem `SubmitInfo2` (Sync2-Stage-Mask `PipelineStage#VERTEX_INPUT` | `PipelineStage#FRAGMENT_SHADER`) auf den höchsten Upload-Wert — ohne CPU-Blockade. Die Queues sind über die SPI `GpuQueue` angebunden (`vkQueueSubmit2`); mitgeliefert wird die headless `SimulatedQueue`, die Submits in Reihenfolge auf einem eigenen Thread ausführt. Alle Zugriffe auf Frame-Slots und Uploads werden dem `SynchronizationValidator` gemeldet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineFrameScheduler(int framesInFlight, TimelineFrameScheduler.GpuQueue graphics, TimelineFrameScheduler.GpuQueue transfer, SynchronizationValidator validator)` | Erzeugt den Scheduler. | `framesInFlight`: Frames-in-Flight (1..8)<br>`graphics`: Grafik-Queue<br>`transfer`: Transfer-Queue (darf gleich `graphics` sein)<br>`validator`: Synchronization-Validator | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimelineFrameScheduler.Frame beginFrame()` | Beginnt Frame `n`: wartet (nur falls nötig) auf Timeline-Wert `n − F` und beschreibt danach den Frame-Slot von der CPU aus. | – | Frame | `IllegalStateException`: wenn der vorige Frame nicht abgeschickt wurde |
| `long uploadAsync(Runnable copyCommands)` | Startet einen asynchronen Upload auf der Transfer-Queue; der nächste `submitFrame` wartet GPU-seitig darauf. | `copyCommands`: Kopierbefehle | Timeline-Wert des Uploads | – |
| `void submitFrame(TimelineFrameScheduler.Frame frame, Runnable commands)` | Schickt den offenen Frame ab: wartet GPU-seitig auf seine Uploads und signalisiert Timeline-Wert `n`. | `frame`: begonnener Frame<br>`commands`: Frame-Befehle | – | `IllegalArgumentException`: wenn `frame` nicht der offene Frame ist |
| `void waitIdle()` | Wartet, bis alle abgeschickten Frames und Uploads abgeschlossen sind. | – | – | – |
| `TimelineSemaphore graphicsTimeline()` | Timeline der Grafik-Queue (Wert = zuletzt abgeschlossener Frame). | – | Semaphore | – |
| `TimelineSemaphore transferTimeline()` | Timeline der Transfer-Queue (Wert = zuletzt abgeschlossener Upload). | – | Semaphore | – |
| `int framesInFlight()` | Konfigurierte Frames-in-Flight. | – | Anzahl | – |
| `long cpuWaits()` | Anzahl der `beginFrame()`-Aufrufe, bei denen die CPU tatsächlich warten musste. | – | Anzahl | – |
| `long maxFramesInFlight()` | Höchste beobachtete Zahl gleichzeitig unfertiger Frames direkt nach einem Submit. | – | Maximum | – |
| `void close()` | Wartet auf Leerlauf; die Queues gehören dem Aufrufer. | – | – | – |

## `TimelineFrameScheduler.Frame`

```text
static final record TimelineFrameScheduler.Frame
```

Ein begonnener Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `number` | `long` | Frame-Nummer (ab 1) |
| `slot` | `int` | Frame-Slot `number mod framesInFlight` |
| `slotResource` | `String` | Name der Slot-Ressourcen im Validator |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(long number, int slot, String slotResource)` | – | `number`<br>`slot`<br>`slotResource` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long number()` | – | – | – | – |
| `int slot()` | – | – | – | – |
| `String slotResource()` | – | – | – | – |

## `TimelineFrameScheduler.GpuQueue`

```text
static interface TimelineFrameScheduler.GpuQueue extends AutoCloseable
```

Queue-SPI (`vkQueueSubmit2`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name der Queue. | – | Name | – |
| `void submit2(TimelineFrameScheduler.SubmitInfo2 submit)` | Reiht einen Submit ein; kehrt sofort zurück. | `submit`: Submit | – | – |
| `void close()` | Arbeitet alle Submits ab und gibt die Queue frei. | – | – | – |

## `TimelineFrameScheduler.PipelineStage`

```text
static final enum TimelineFrameScheduler.PipelineStage
```

Sync2-Pipeline-Stages (`VkPipelineStageFlagBits2`) als 64-Bit-Masken.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOP_OF_PIPE` | `TOP_OF_PIPE`. |
| `DRAW_INDIRECT` | `DRAW_INDIRECT`. |
| `VERTEX_INPUT` | `VERTEX_INPUT`. |
| `VERTEX_SHADER` | `VERTEX_SHADER`. |
| `FRAGMENT_SHADER` | `FRAGMENT_SHADER`. |
| `COLOR_ATTACHMENT_OUTPUT` | `COLOR_ATTACHMENT_OUTPUT`. |
| `COMPUTE_SHADER` | `COMPUTE_SHADER`. |
| `ALL_COMMANDS` | `ALL_COMMANDS`. |
| `COPY` | `COPY` (Sync2-spezifisch). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineFrameScheduler.PipelineStage[] values()` | – | – | – | – |
| `static TimelineFrameScheduler.PipelineStage valueOf(String name)` | – | `name` | – | – |
| `long mask()` | Bitmaske der Stage. | – | Maske | – |

## `TimelineFrameScheduler.SemaphoreSubmitInfo`

```text
static final record TimelineFrameScheduler.SemaphoreSubmitInfo
```

Semaphore-Operation eines Submits (`VkSemaphoreSubmitInfo`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `semaphore` | `TimelineSemaphore` | Timeline-Semaphore |
| `value` | `long` | Wert |
| `stageMask` | `long` | Sync2-Stage-Mask |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SemaphoreSubmitInfo(TimelineSemaphore semaphore, long value, long stageMask)` | – | `semaphore`<br>`value`<br>`stageMask` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TimelineSemaphore semaphore()` | – | – | – | – |
| `long value()` | – | – | – | – |
| `long stageMask()` | – | – | – | – |

## `TimelineFrameScheduler.SimulatedQueue`

```text
static final class TimelineFrameScheduler.SimulatedQueue implements TimelineFrameScheduler.GpuQueue
```

Headless Queue: führt Submits in Reihenfolge auf einem eigenen Daemon-Thread aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedQueue(String name)` | Startet die Queue. | `name`: Name | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | – | – | – | – |
| `void submit2(TimelineFrameScheduler.SubmitInfo2 submit)` | – | `submit` | – | – |
| `Throwable failure()` | Erster in einem Submit aufgetretener Fehler. | – | Fehler oder `null` | – |
| `void close()` | – | – | – | – |

## `TimelineFrameScheduler.SubmitInfo2`

```text
static final record TimelineFrameScheduler.SubmitInfo2
```

Submit (`VkSubmitInfo2`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `waits` | `List<TimelineFrameScheduler.SemaphoreSubmitInfo>` | Wartebedingungen |
| `commands` | `Runnable` | aufgezeichnete Befehle (headless als Callback) |
| `signals` | `List<TimelineFrameScheduler.SemaphoreSubmitInfo>` | Signale nach Abschluss |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubmitInfo2(List<TimelineFrameScheduler.SemaphoreSubmitInfo> waits, Runnable commands, List<TimelineFrameScheduler.SemaphoreSubmitInfo> signals)` | Kopiert die Listen. | `waits`: Wartebedingungen<br>`commands`: Befehle<br>`signals`: Signale | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TimelineFrameScheduler.SemaphoreSubmitInfo> waits()` | – | – | – | – |
| `Runnable commands()` | – | – | – | – |
| `List<TimelineFrameScheduler.SemaphoreSubmitInfo> signals()` | – | – | – | – |

## `TimelineSemaphore`

```text
final class TimelineSemaphore
```

Timeline-Semaphore mit monoton steigendem 64-Bit-Zähler (`VK_SEMAPHORE_TYPE_TIMELINE`, `#4624`). Headless Referenz für die Semantik von `vkSignalSemaphore`/`vkWaitSemaphores`: ein Signal muss den Wert echt erhöhen, Warten blockiert, bis der Zähler mindestens den Zielwert erreicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimelineSemaphore(String name, long initialValue)` | Erzeugt eine Semaphore. | `name`: Name (Diagnose)<br>`initialValue`: Startwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name der Semaphore. | – | Name | – |
| `long value()` | Aktueller Zählerstand (`vkGetSemaphoreCounterValue`). | – | Wert | – |
| `void signal(long newValue)` | Setzt den Zähler (`vkSignalSemaphore` bzw. Signal-Operation einer Queue). | `newValue`: neuer Wert (muss größer als der aktuelle sein) | – | `IllegalStateException`: wenn der Wert nicht steigt (`VUID-VkSemaphoreSignalInfo-value-03258`) |
| `boolean await(long target)` | Wartet, bis der Zähler mindestens `target` erreicht (`vkWaitSemaphores` ohne Timeout). | `target`: Zielwert | `true`, wenn tatsächlich gewartet werden musste | – |
| `String toString()` | – | – | – | – |

## `TimeScrubCursor`

```text
final class TimeScrubCursor
```

Zeit-Cursor für Spline-Scrubbing (Ziel `#1189`). Die Zeit wird als ganzzahliger Tick-Zähler gehalten. Objektkoordinaten sind eine reine Funktion der Zeit (`Trajectory`) und werden nie integriert; Vorwärts- und Rückwärtsspulen verändern daher nur den Zähler. Gleiche Ticks liefern bitgleiche Koordinaten, unabhängig vom Spulweg.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimeScrubCursor(int ticksPerSecond)` | Erzeugt einen Cursor bei Zeit 0. | `ticksPerSecond`: Auflösung der Zeit in Ticks pro Sekunde, muss größer als 0 sein | `IllegalArgumentException`: wenn `ticksPerSecond` nicht positiv ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long tick()` | Liefert den aktuellen Tick-Zähler. | – | Tick-Zähler, nie negativ | – |
| `double time()` | Liefert die aktuelle Zeit in Sekunden. | – | Zeit als `tick / ticksPerSecond` | – |
| `void seek(double t)` | Springt auf die Zeit `t`, auf den nächsten Tick gerundet; negative Zeiten werden auf 0 geklemmt. | `t`: Zeit in Sekunden | – | – |
| `void step(long deltaTicks)` | Verschiebt den Cursor um ganze Ticks; negative Werte spulen zurück, das Ergebnis wird auf 0 geklemmt. | `deltaTicks`: Tick-Anzahl, Vorzeichen bestimmt die Richtung | – | – |
| `void evaluate(TimeScrubCursor.Trajectory trajectory, double[] out)` | Wertet die Zeitfunktion an der aktuellen Cursor-Zeit aus. | `trajectory`: Zeitfunktion des Objekts<br>`out`: Ziel mit mindestens zwei Elementen | – | – |

## `TimeScrubCursor.Trajectory`

```text
static interface TimeScrubCursor.Trajectory
```

Zeitfunktion eines Objekts (Plattform, Projektil, Aufzug).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void at(double t, double[] out)` | Schreibt die Weltkoordinaten zur Zeit `t` in `out`. | `t`: Zeit in Sekunden<br>`out`: Ziel mit mindestens zwei Elementen: `out[0]` = x, `out[1]` = y | – | – |

## `TlsfAllocator`

```text
final class TlsfAllocator
```

Two-Level-Segregated-Fit-Suballokator über einen linearen Adressbereich (`#4625`). Freie Blöcke liegen in `64 × 16` Freilisten (erste Ebene: Zweierpotenz, zweite Ebene: 16 lineare Unterteilungen); zwei Bitmaps finden die passende nicht leere Liste mit `numberOfTrailingZeros` in O(1). Gesucht wird „good fit“ (Anfrage auf die nächste Listengrenze aufgerundet), freigegebene Blöcke verschmelzen sofort mit freien physischen Nachbarn. Blockdaten stehen in parallelen Arrays, Block-IDs werden recycelt — im eingeschwungenen Zustand ist der Allokator allokationsfrei.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TlsfAllocator(long capacity, long granularity)` | Erzeugt einen Allokator über `[0, capacity)`. | `capacity`: Größe in Bytes (Vielfaches von `granularity`)<br>`granularity`: Mindestgröße/-ausrichtung jedes Blocks (Zweierpotenz ≥ 16) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int allocate(long size, long alignment)` | Belegt einen Block. | `size`: Größe in Bytes (&gt; 0, wird auf die Granularität aufgerundet)<br>`alignment`: Ausrichtung (Zweierpotenz) | Block-ID oder `-1`, wenn kein passender freier Block existiert | `IllegalArgumentException`: bei `size <= 0` oder ungültiger Ausrichtung |
| `void free(int block)` | Gibt einen Block frei und verschmilzt ihn mit freien Nachbarn. | `block`: Block-ID aus `allocate` | – | `IllegalArgumentException`: bei unbekanntem oder bereits freiem Block |
| `long offset(int block)` | Offset eines belegten Blocks. | `block`: Block-ID | Offset in Bytes | – |
| `long size(int block)` | Größe eines Blocks (aufgerundet). | `block`: Block-ID | Größe in Bytes | – |
| `long capacity()` | Gesamtgröße. | – | Bytes | – |
| `long freeBytes()` | Freie Bytes. | – | Bytes | – |
| `long usedBytes()` | Belegte Bytes. | – | Bytes | – |
| `long requestedBytes()` | Summe der ursprünglich angefragten Bytes aller lebenden Allokationen (ohne Rundung/Ausrichtung). | – | Bytes | – |
| `int liveAllocations()` | Anzahl lebender Allokationen. | – | Anzahl | – |
| `long largestFreeBlock()` | Größter freier Block. | – | Bytes (`0`, wenn voll) | – |
| `long spanBytes()` | Belegte Spanne: Ende des höchsten belegten Blocks (alles darüber ist ein zusammenhängender freier Rest). | – | Bytes | – |
| `double spanWaste()` | Verschnitt innerhalb der belegten Spanne `1 − belegte Bytes / Spanne` (Fragmentierungsmaß nach Masmano et al., TLSF). | – | Anteil `0..1` (`0` ohne Belegung) | – |
| `double fragmentation()` | Externe Fragmentierung `1 − größter freier Block / freie Bytes`. | – | Anteil `0..1` (`0` ohne freien Speicher) | – |

## `TonalArtHatchPass`

```text
final class TonalArtHatchPass implements AutoCloseable
```

Schraffur-Filter für Rückblenden: sechs ineinander geschachtelte Tonal-Art-Maps, stufenlos nach Helligkeit gemischt und nach der Flächennormale ausgerichtet (`#1738`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LEVELS` | `int` | `6` | Dichtestufen. |
| `SIZE` | `int` | `64` | Kantenlänge einer Map. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TonalArtHatchPass()` | Erzeugt und lädt die Maps. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[][] tonalArtMaps(long seed)` | Erzeugt kachelbare Maps (255 = Papier). Jede Stufe enthält alle Striche der vorigen. | `seed`: Startwert | `{@value #LEVELS}` Maps mit `SIZE*SIZE` Grauwerten | – |
| `void render(int color, int normal, int targetFbo, int width, int height)` | Wendet den Filter an. | `color`: beleuchtete Szene<br>`normal`: Normalen (RGB, -1 bis 1)<br>`targetFbo`: Ziel<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `ToneMappingPass`

```text
final class ToneMappingPass
```

Tone-Mapping für lineare HDR-Framebuffers (`GL_RGBA16F`) mit Farbtonerhalt (`#1435`). Zwei Operatoren stehen zur Wahl: • `Operator#AGX`: AgX nach Sobotka/Blender/Filament (Rec.-2020-Inset, Log2-Kodierung über `[−12,47393; 4,026069]` EV, Sigmoid-Kontrastpolynom, Outset, Gamma 2,2). • `Operator#ACES2_APPROX`: Näherung an ACES 2.0 — dessen Tonescale-Form `(x/(x+s))^g` auf der Maximumsnorm (Verhältnisse bleiben erhalten) mit Pfad zu Weiß ab Intensität `> 1`. Die Hellwig-JMh-Farberscheinung, Chroma-Kompression und Gamut-Cusp-Tabellen des echten ACES-2.0-Output-Transforms sind nicht enthalten. Beide laufen über denselben Farbtonerhalt: Nach der Kurve wird der OKLab-Farbtonwinkel des (belichteten) Eingangs auf das Ergebnis übertragen (Helligkeit und Chroma des Ergebnisses bleiben, bei Überschreiten des sRGB-Gamuts wird die Chroma bei konstantem Farbton und konstanter Helligkeit reduziert). Eingang und Ausgang sind lineares sRGB/Rec.&nbsp;709; die Ausgabe liegt in `[0, 1]`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | – | Fragment-Shader (GLSL 3.30): liest `uHdr`, wendet Belichtung, Operator und Farbtonerhalt an. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToneMappingPass(ToneMappingPass.Operator operator, boolean hueRestore)` | Erzeugt den Pass. | `operator`: Operator<br>`hueRestore`: `true` überträgt den OKLab-Farbtonwinkel des Eingangs auf das Ergebnis | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ToneMappingPass.Operator operator()` | Liefert den Operator. | – | Operator | – |
| `double[] map(double r, double g, double b)` | Bildet einen linearen HDR-Wert ab. | `r`: Rot (linear, `≥ 0`, bereits belichtet)<br>`g`: Grün<br>`b`: Blau | lineares sRGB in `[0, 1]` | – |
| `static double[] toOklab(double[] rgb)` | Wandelt lineares sRGB in OKLab. | `rgb`: lineares sRGB | `{L, a, b}` | – |
| `static double oklabHueDegrees(double r, double g, double b)` | Liefert den OKLab-Farbtonwinkel einer linearen sRGB-Farbe. | `r`: Rot (linear)<br>`g`: Grün<br>`b`: Blau | Winkel in Grad `[0, 360)` | – |
| `static double oklabChroma(double r, double g, double b)` | Liefert die OKLab-Chroma einer linearen sRGB-Farbe. | `r`: Rot (linear)<br>`g`: Grün<br>`b`: Blau | Chroma | – |
| `static double hueDistanceDegrees(double a, double b)` | Liefert den kleinsten Winkelabstand zweier Farbtonwinkel. | `a`: Winkel in Grad<br>`b`: Winkel in Grad | Abstand `[0, 180]` | – |

## `ToneMappingPass.Operator`

```text
static final enum ToneMappingPass.Operator
```

Tone-Mapping-Operator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AGX` | AgX. |
| `ACES2_APPROX` | Näherung an ACES 2.0 (siehe Klassenbeschreibung). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ToneMappingPass.Operator[] values()` | – | – | – | – |
| `static ToneMappingPass.Operator valueOf(String name)` | – | `name` | – | – |

## `ToonRampShading`

```text
final class ToonRampShading
```

Toon-Shading mit 1D-Rampe, MatCap und getönter Schattenfarbe (`#1692`). `farbe = albedo · mix(schattenton, 1, rampe(N·L)) + matcap`. Die Rampe ist eine 1D-Textur (hier als `N×1`-2D-Textur), das MatCap wird mit der View-Normale abgetastet. Ein rot-violetter Schattenton verschiebt den Hautschatten warm statt ins Grau.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FUNCTION_GLSL` | `String` | `"uniform sampler2D uRamp; uniform sampler2D uMatCap; vec3 toonShade(vec3 albedo, float nDotL, vec3 viewNormal, vec3 shadowTint, float matCapStrength) { float lit = texture(uRamp, vec2(nDotL * 0.5 + 0.5, 0.5)).r; vec3 matcap = texture(uMatCap, normalize(viewNormal).xy * 0.5 + 0.5).rgb; return albedo * mix(shadowTint, vec3(1.0), lit) + matcap * matCapStrength; } "` | GLSL-Funktion `toonShade(albedo, nDotL, viewNormal, shadowTint, matCapStrength)`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToonRampShading(float[] ramp, float[] shadowTint)` | Erzeugt das Material. | `ramp`: Helligkeitsstufen von `N·L = -1` bis `1`, mindestens zwei<br>`shadowTint`: Farbfaktor im vollen Schatten (RGB) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float ramp(float nDotL)` | Rampenwert mit linearer Interpolation zwischen Texelmitten (wie die GPU). | `nDotL`: Kosinus zwischen Normale und Licht | Lichtanteil | – |
| `float[] shade(float[] albedo, float nDotL, float[] matCap, float matCapStrength)` | CPU-Referenz zum Shader. | `albedo`: Grundfarbe<br>`nDotL`: Kosinus zwischen Normale und Licht<br>`matCap`: MatCap-Farbe an der View-Normale<br>`matCapStrength`: Stärke des MatCaps | Ausgabefarbe | – |

## `ToroidalTrailBuffer`

```text
final class ToroidalTrailBuffer
```

Kamera-zentrierter Ringpuffer für Fußabdruck-Spuren (`#1767`, CPU-Modell des `R16F`-Puffers). Das sichtbare Fenster hat die Kantenlänge `size` in Weltzellen. Eine Verschiebung des Fensters (`moveTo(int, int)`) lässt alle Spuren erhalten, die im neuen und im alten Fenster liegen; Zellen, die neu ins Fenster treten, sind leer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToroidalTrailBuffer(int size)` | Erzeugt einen leeren Ringpuffer mit dem Fenster bei `(0, 0)`. | `size`: Kantenlänge des Fensters in Zellen (`> 0`) | `IllegalArgumentException`: wenn `size <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Liefert die Kantenlänge des Fensters. | – | Kantenlänge in Zellen | – |
| `int originX()` | Liefert die X-Koordinate der linken oberen Weltzelle des Fensters. | – | Ursprung X | – |
| `int originY()` | Liefert die Y-Koordinate der linken oberen Weltzelle des Fensters. | – | Ursprung Y | – |
| `boolean contains(int worldX, int worldY)` | Prüft, ob eine Weltzelle im aktuellen Fenster liegt. | `worldX`: Weltzelle X<br>`worldY`: Weltzelle Y | `true`, wenn die Zelle im Fenster liegt | – |
| `void stamp(int worldX, int worldY, float depth)` | Drückt eine Spur in eine Weltzelle; bereits tiefere Spuren bleiben erhalten. Außerhalb des Fensters ohne Wirkung. | `worldX`: Weltzelle X<br>`worldY`: Weltzelle Y<br>`depth`: Eindrucktiefe, geklemmt auf `[0, 1]` | – | – |
| `float read(int worldX, int worldY)` | Liest die Spurtiefe einer Weltzelle. | `worldX`: Weltzelle X<br>`worldY`: Weltzelle Y | Tiefe in `[0, 1]`; `0` außerhalb des Fensters | – |
| `void moveTo(int newOriginX, int newOriginY)` | Verschiebt das Fenster toroidal zur neuen Position. Spuren in der Überlappung bleiben unverändert; Zellen, die neu ins Fenster treten, werden geleert, damit keine alten Werte wieder auftauchen. | `newOriginX`: neuer Ursprung X<br>`newOriginY`: neuer Ursprung Y | – | – |

## `TrajectoryPredictor`

```text
final class TrajectoryPredictor
```

Vorhersage von Wurf- und Dash-Bahnen mit Abprallern auf Boden und Wänden (`#1151`). Vorhersage und echtes Projektil verwenden denselben Integrator (`Projectile#step(double)`) mit fester Schrittweite. Dadurch stimmt der vorhergesagte Auftreffpunkt exakt mit dem Treffer des echten Projektils überein, wenn beide dieselben Anfangsbedingungen und dieselbe Schrittweite verwenden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrajectoryPredictor(double gravityX, double gravityY, double floorY, double minX, double maxX, double restitution)` | Erzeugt eine Welt mit Gravitation, Boden und seitlichen Wänden. | `gravityX`: Gravitation X in Einheiten pro Sekunde²<br>`gravityY`: Gravitation Y in Einheiten pro Sekunde²<br>`floorY`: Bodenhöhe, Projektile prallen unterhalb davon ab<br>`minX`: linke Wand<br>`maxX`: rechte Wand<br>`restitution`: Rückprallfaktor in `[0, 1]` für Geschwindigkeitskomponenten | `IllegalArgumentException`: bei ungültigem Rückprallfaktor oder `minX >= maxX` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TrajectoryPredictor.Projectile launch(double x, double y, double vx, double vy)` | Startet ein Projektil in dieser Welt. | `x`: Start-X<br>`y`: Start-Y<br>`vx`: Start-Geschwindigkeit X<br>`vy`: Start-Geschwindigkeit Y | neues Projektil | – |
| `Optional<TrajectoryPredictor.Impact> predictFirstFloorImpact(double x, double y, double vx, double vy, double dt, int steps)` | Simuliert `steps` Fixed-Timestep-Schritte voraus und liefert den ersten Bodentreffer. | `x`: Start-X<br>`y`: Start-Y<br>`vx`: Start-Geschwindigkeit X<br>`vy`: Start-Geschwindigkeit Y<br>`dt`: feste Schrittweite, positiv<br>`steps`: maximale Schrittanzahl, positiv | erster Bodentreffer oder leer, wenn innerhalb der Schritte keiner stattfindet | `IllegalArgumentException`: bei ungültiger Schrittweite oder Schrittanzahl |

## `TrajectoryPredictor.Impact`

```text
static final record TrajectoryPredictor.Impact
```

Ergebnis eines vorhergesagten Bodentreffers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X-Koordinate des Treffers |
| `y` | `double` | Y-Koordinate des Treffers (entspricht der Bodenhöhe) |
| `step` | `int` | Schrittindex des Treffers, beginnend bei 1 |
| `bounces` | `int` | Anzahl der Abpraller bis zum Treffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Impact(double x, double y, int step, int bounces)` | – | `x`<br>`y`<br>`step`<br>`bounces` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `int step()` | – | – | – | – |
| `int bounces()` | – | – | – | – |

## `TrajectoryPredictor.Projectile`

```text
final class TrajectoryPredictor.Projectile
```

Ein Projektil in der Welt dieses Prädiktors.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double dt)` | Integriert einen Schritt mit semi-impliziter Euler-Integration und prüft Boden und Wände. | `dt`: feste Schrittweite, positiv | – | – |
| `boolean lastStepHitFloor()` | Prüft, ob der letzte Schritt einen Bodenkontakt hatte. | – | `true` nach einem Bodenkontakt im letzten Schritt | – |
| `double x()` | Liefert die X-Position. | – | X-Koordinate | – |
| `double y()` | Liefert die Y-Position. | – | Y-Koordinate | – |
| `double vx()` | Liefert die Geschwindigkeit X. | – | Geschwindigkeit X | – |
| `double vy()` | Liefert die Geschwindigkeit Y. | – | Geschwindigkeit Y | – |
| `int bounces()` | Liefert die Anzahl der bisherigen Abpraller an Boden und Wänden. | – | Abpraller-Anzahl | – |

## `TransferStagingRing`

```text
final class TransferStagingRing implements AutoCloseable
```

Staging-Ring-Upload-Queue (`#4633`): persistent gemappter Ringpuffer auf der dedizierten Transfer-Queue mit Queue-Family-Ownership-Transfer und Timeline-Wert-Rückmeldung pro Upload. `upload(ByteBuffer, CopyCommand)` reserviert einen ausgerichteten Bereich im Ring, kopiert die Daten per Bulk-`memcpy` hinein (der Ring ist ein direkter, dauerhaft „gemappter“ `ByteBuffer`) und reiht den Kopierbefehl (`vkCmdCopyBufferToImage`) nur auf der Transfer-Queue ein; sie signalisiert danach ihre `TimelineSemaphore` mit einem eigenen Wert je Upload (`Upload#timelineValue()`). Die Grafik-Queue wartet GPU-seitig und nur im konsumierenden Submit (`waitFor(Upload...)`); sie wird weder vom Upload noch von der Ring-Verwaltung blockiert. Nur die CPU blockiert, wenn der Ring voll ist, bis die ältesten Uploads fertig sind. Gehören Transfer- und Grafik-Queue zu verschiedenen Queue-Families, tragen `Upload#release()` (auf der Transfer-Queue nach dem Kopieren) und `Upload#acquire()` (auf der Grafik-Queue vor der ersten Nutzung) das zusammengehörige Barrierenpaar des Ownership-Transfers (gleiches Layout-Paar `TRANSFER_DST → SHADER_READ_ONLY`). Nicht thread-sicher für mehrere Produzenten: `upload` wird von einem Thread aufgerufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransferStagingRing(int capacity, int alignment, TimelineFrameScheduler.GpuQueue transferQueue, int transferFamily, int graphicsFamily)` | Erzeugt den Ring. | `capacity`: Ringgröße in Bytes (&gt; 0)<br>`alignment`: Ausrichtung jedes Uploads in Bytes (Potenz von 2)<br>`transferQueue`: Transfer-Queue<br>`transferFamily`: Queue-Family-Index der Transfer-Queue<br>`graphicsFamily`: Queue-Family-Index der Grafik-Queue | `IllegalArgumentException`: bei ungültiger Größe oder Ausrichtung |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TransferStagingRing.Upload upload(ByteBuffer data, TransferStagingRing.CopyCommand copy)` | Kopiert Daten in den Ring und reiht den Kopierbefehl auf der Transfer-Queue ein. Blockiert die CPU nur, wenn der Ring voll ist. | `data`: Quelldaten (`remaining()` Bytes; Position bleibt unverändert)<br>`copy`: Kopierbefehl, der auf der Transfer-Queue aus dem Ring liest | Upload mit Timeline-Wert | `IllegalArgumentException`: wenn die Daten größer als der Ring sind |
| `TimelineFrameScheduler.SemaphoreSubmitInfo waitFor(TransferStagingRing.Upload... uploads)` | Wartebedingung für den Grafik-Submit, der die Uploads verbraucht (nur dieser Submit wartet). | `uploads`: Uploads, die der Submit verwendet | Wait-Info auf die Transfer-Timeline mit dem höchsten Wert | – |
| `TimelineSemaphore timeline()` | Timeline der Transfer-Queue (Wert = zuletzt abgeschlossener Upload). | – | Semaphore | – |
| `void waitIdle()` | Wartet, bis alle Uploads abgeschlossen sind. | – | – | – |
| `long totalBytes()` | Summe aller hochgeladenen Nutzdaten. | – | Bytes | – |
| `long cpuWaits()` | Wie oft die CPU auf freien Ringplatz warten musste. | – | Anzahl der Wartevorgänge | – |
| `int capacity()` | Ringkapazität. | – | Bytes | – |
| `void close()` | – | – | – | – |

## `TransferStagingRing.CopyCommand`

```text
static interface TransferStagingRing.CopyCommand
```

Kopierbefehl, der auf der Transfer-Queue läuft (`vkCmdCopyBufferToImage`/`...Buffer`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void copy(ByteBuffer ring, int offset, int size)` | Kopiert `size` Bytes ab `offset` aus dem Ring zum Ziel. | `ring`: gemappter Ring (nur Bereich `[offset, offset + size)` lesen)<br>`offset`: Start im Ring<br>`size`: Länge in Bytes | – | – |

## `TransferStagingRing.OwnershipTransfer`

```text
static final record TransferStagingRing.OwnershipTransfer
```

Eine Hälfte des Ownership-Transfers (`srcQueueFamilyIndex`/`dstQueueFamilyIndex`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phase` | `TransferStagingRing.Phase` | Freigabe oder Übernahme |
| `srcFamily` | `int` | abgebende Queue-Family |
| `dstFamily` | `int` | empfangende Queue-Family |
| `oldLayout` | `BarrierPlanner.Layout` | Layout vor dem Transfer |
| `newLayout` | `BarrierPlanner.Layout` | Layout danach |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OwnershipTransfer(TransferStagingRing.Phase phase, int srcFamily, int dstFamily, BarrierPlanner.Layout oldLayout, BarrierPlanner.Layout newLayout)` | – | `phase`<br>`srcFamily`<br>`dstFamily`<br>`oldLayout`<br>`newLayout` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TransferStagingRing.Phase phase()` | – | – | – | – |
| `int srcFamily()` | – | – | – | – |
| `int dstFamily()` | – | – | – | – |
| `BarrierPlanner.Layout oldLayout()` | – | – | – | – |
| `BarrierPlanner.Layout newLayout()` | – | – | – | – |

## `TransferStagingRing.Phase`

```text
static final enum TransferStagingRing.Phase
```

Seite eines Queue-Family-Ownership-Transfers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RELEASE` | Freigabe auf der abgebenden Queue-Family. |
| `ACQUIRE` | Übernahme auf der empfangenden Queue-Family. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TransferStagingRing.Phase[] values()` | – | – | – | – |
| `static TransferStagingRing.Phase valueOf(String name)` | – | `name` | – | – |

## `TransferStagingRing.Upload`

```text
static final record TransferStagingRing.Upload
```

Rückmeldung zu einem Upload.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timelineValue` | `long` | Wert der Transfer-Timeline, sobald der Upload fertig ist |
| `offset` | `long` | Start im Ring |
| `size` | `long` | Länge in Bytes |
| `release` | `TransferStagingRing.OwnershipTransfer` | Freigabe-Barriere (Transfer-Queue) oder `null` bei gleicher Family |
| `acquire` | `TransferStagingRing.OwnershipTransfer` | Übernahme-Barriere (Grafik-Queue) oder `null` bei gleicher Family |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Upload(long timelineValue, long offset, long size, TransferStagingRing.OwnershipTransfer release, TransferStagingRing.OwnershipTransfer acquire)` | – | `timelineValue`<br>`offset`<br>`size`<br>`release`<br>`acquire` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long timelineValue()` | – | – | – | – |
| `long offset()` | – | – | – | – |
| `long size()` | – | – | – | – |
| `TransferStagingRing.OwnershipTransfer release()` | – | – | – | – |
| `TransferStagingRing.OwnershipTransfer acquire()` | – | – | – | – |

## `TransientVisual`

```text
@interface TransientVisual
```

Marks a field that only holds looks, such as particle or shader buffers (`#2317`). Such fields of classes are neither saved nor part of state checksums; after loading they have their initial value. Record components cannot be marked.

## `Transition`

```text
final class Transition
```

Immutable descriptor for scene transitions in KAGAYAKI, supporting standard wipes, slides, pushes, irises, blinds, squares, pixellation, color fades, grayscale mask dissolves (`ImageDissolve`), and chained `MultipleTransition` sequences. Instances may be constructed via typed factory methods (`dissolve(float)`, `fade(float, String)`, `imageDissolve(String, float, float, boolean)`, `multiple(List)`, etc.) or parsed from `.vjava` script expressions via `parse(String)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DURATION_SECONDS` | `float` | `0.5` | Default transition duration in seconds when omitted from a script expression. |
| `DEFAULT_FADE_COLOR_HEX` | `String` | `"#000000"` | Default hex fade color (`#000000`). |
| `DEFAULT_RAMP_LENGTH` | `float` | `8.0` | Default edge ramp softness in 8-bit grayscale steps for `IMAGE_DISSOLVE`. |
| `DEFAULT_SLICE_COUNT` | `int` | `16` | Default slice/grid count for `BLINDS` and `SQUARES`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Transition none()` | Executes `none`. | – | the resulting value | – |
| `static Transition dissolve(float durationSeconds)` | Executes `dissolve`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition fade(float durationSeconds)` | Executes `fade`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition fade(float durationSeconds, String fadeColorHex)` | Executes `fade`. | `durationSeconds`: the durationSeconds argument<br>`fadeColorHex`: the fadeColorHex argument | the resulting value | – |
| `static Transition pixellate(float durationSeconds)` | Executes `pixellate`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition move(float durationSeconds)` | Executes `move`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition ease(float durationSeconds)` | Executes `ease`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition ease(float durationSeconds, Easing.EaseType easeType)` | Executes `ease`. | `durationSeconds`: the durationSeconds argument<br>`easeType`: the easeType argument | the resulting value | – |
| `static Transition wipeLeft(float durationSeconds)` | Executes `wipeLeft`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition wipeRight(float durationSeconds)` | Executes `wipeRight`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition wipeUp(float durationSeconds)` | Executes `wipeUp`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition wipeDown(float durationSeconds)` | Executes `wipeDown`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition slideLeft(float durationSeconds)` | Executes `slideLeft`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition slideRight(float durationSeconds)` | Executes `slideRight`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition pushLeft(float durationSeconds)` | Executes `pushLeft`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition pushRight(float durationSeconds)` | Executes `pushRight`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition irisIn(float durationSeconds)` | Executes `irisIn`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition irisIn(float durationSeconds, float focusX, float focusY)` | Creates an iris-in circular reveal closing around a normalized focal point `(focusX, focusY)`. | `durationSeconds`: duration in seconds<br>`focusX`: normalized center X in `[0, 1]`<br>`focusY`: normalized center Y in `[0, 1]` | configured `Transition` | – |
| `static Transition irisOut(float durationSeconds)` | Executes `irisOut`. | `durationSeconds`: the durationSeconds argument | the resulting value | – |
| `static Transition irisOut(float durationSeconds, float focusX, float focusY)` | Creates an iris-out circular reveal expanding from a normalized focal point `(focusX, focusY)`. | `durationSeconds`: duration in seconds<br>`focusX`: normalized center X in `[0, 1]`<br>`focusY`: normalized center Y in `[0, 1]` | configured `Transition` | – |
| `static Transition flashWhite(float durationSeconds)` | Two-part dissolve with a brief bright white flash peaking at `t = 0.15` (`#FFFFFF`) and smoothly resolving to the destination scene by `t = 1.0`. | `durationSeconds`: duration in seconds | configured `Transition` | – |
| `static Transition pushUp(float durationSeconds)` | Pushes the old scene upward off screen while sliding the new scene in seamlessly from below. | `durationSeconds`: duration in seconds | configured `Transition` | – |
| `static Transition shatter(float durationSeconds, int tileCols)` | Shatters the outgoing scene into `tileCols` rotating and fading mirror shards. | `durationSeconds`: duration in seconds<br>`tileCols`: horizontal shard grid density (`>= 2`) | configured `Transition` | – |
| `static Transition dissolveCurve(float durationSeconds, float curveBias)` | Creates a non-linear filmic dissolve curve whose blend weights avoid any mid-transition brightness dip. | `durationSeconds`: duration in seconds<br>`curveBias`: exposure/midtone lift bias in `[-1, 1]` (e.g. `0.25f`) | configured `Transition` | – |
| `float[] evaluateBlendWeights(float progress)` | Computes deterministic outgoing/incoming/flash weights `[fromWeight, toWeight, flashAlpha]` for normalized progress `t in [0, 1]`, supporting `Kind#FLASH_WHITE` and `Kind#DISSOLVE_CURVE` cleanly. | `progress`: normalized progress `t in [0, 1]` | 3-element array `[fromWeight, toWeight, flashWeight]` | – |
| `List<Transition.ShatterShard> computeShatterShards(float progress, int tileRows)` | Computes deterministic mirror shard transforms for `Kind#SHATTER` at normalized progress `t`. | `progress`: normalized progress `t in [0, 1]`<br>`tileRows`: number of grid rows (`>= 1`) | list of `ShatterShard` transforms | – |
| `float getFocusX()` | Returns the normalized iris focal X coordinate in `[0, 1]`. | – | iris focal X coordinate | – |
| `float getFocusY()` | Returns the normalized iris focal Y coordinate in `[0, 1]`. | – | iris focal Y coordinate | – |
| `float getCurveBias()` | Returns the parametric dissolve curve brightness bias in `[-1, 1]`. | – | curve bias | – |
| `static Transition blinds(float durationSeconds, int sliceCount)` | Executes `blinds`. | `durationSeconds`: the durationSeconds argument<br>`sliceCount`: the sliceCount argument | the resulting value | – |
| `static Transition squares(float durationSeconds, int sliceCount)` | Executes `squares`. | `durationSeconds`: the durationSeconds argument<br>`sliceCount`: the sliceCount argument | the resulting value | – |
| `static Transition imageDissolve(String maskImagePath, float durationSeconds, float rampLength, boolean reverseMask)` | Executes `imageDissolve`. | `maskImagePath`: the maskImagePath argument<br>`durationSeconds`: the durationSeconds argument<br>`rampLength`: the rampLength argument<br>`reverseMask`: the reverseMask argument | the resulting value | – |
| `static Transition multiple(Transition... subTransitions)` | Executes `multiple`. | `subTransitions`: the subTransitions argument | the resulting value | – |
| `static Transition multiple(List<Transition> subTransitions)` | Executes `multiple`. | `subTransitions`: the subTransitions argument | the resulting value | – |
| `static Transition parse(String expr)` | Parses a declarative transition expression string into a `Transition` instance. Supported forms include `"none"`, `"dissolve(0.8)"`, `"fade(0.5)"`, `"fade(0.5, #ffffff)"`, `"easein(0.4)"`, `"pixellate(0.6)"`, `"wipeleft(0.5)"`, `"wiperight(0.5)"`, `"wipeup(0.5)"`, `"wipedown(0.5)"`, `"slideleft(0.5)"`, `"slideright(0.5)"`, `"pushleft(0.5)"`, `"pushright(0.5)"`, `"irisin(0.5)"`, `"irisout(0.5)"`, `"blinds(0.6, 12)"`, `"squares(0.6, 16)"`, `"imagedissolve('mask.png', 1.0, ramplen=16)"`, and `"multiple(fade(0.3), dissolve(0.5))"`. | `expr`: transition expression (null, blank, or `"none"` returns `none()`) | parsed `Transition` | `IllegalArgumentException`: if the expression syntax or transition name is invalid |
| `Transition.Kind getKind()` | Returns transition effect kind. | – | transition effect kind | – |
| `float getDurationSeconds()` | Returns total transition duration in seconds. | – | total transition duration in seconds | – |
| `String getFadeColorHex()` | Returns fade midpoint hex color (default `"#000000"`). | – | fade midpoint hex color (default `"#000000"`) | – |
| `float[] getFadeColorRgba()` | Returns parsed 4-element straight RGBA array for `getFadeColorHex()`. | – | parsed 4-element straight RGBA array for `getFadeColorHex()` | – |
| `String getMaskImagePath()` | Returns grayscale mask image path for `Kind#IMAGE_DISSOLVE`, or `null`. | – | grayscale mask image path for `Kind#IMAGE_DISSOLVE`, or `null` | – |
| `float getRampLength()` | Returns edge ramp softness in 8-bit levels for `Kind#IMAGE_DISSOLVE` (default `8.0f`). | – | edge ramp softness in 8-bit levels for `Kind#IMAGE_DISSOLVE` (default `8.0f`) | – |
| `boolean isReverseMask()` | Returns `true` if the `Kind#IMAGE_DISSOLVE` grayscale mask threshold is inverted. | – | `true` if the `Kind#IMAGE_DISSOLVE` grayscale mask threshold is inverted | – |
| `int getSliceCount()` | Returns slice/cell count used by `Kind#BLINDS` and `Kind#SQUARES`. | – | slice/cell count used by `Kind#BLINDS` and `Kind#SQUARES` | – |
| `List<Transition> getSubTransitions()` | Returns unmodifiable list of child transitions for `Kind#MULTIPLE`. | – | unmodifiable list of child transitions for `Kind#MULTIPLE` | – |
| `Easing.EaseType getEaseType()` | Returns easing curve associated with `Kind#EASE` / `Kind#MOVE` transitions. | – | easing curve associated with `Kind#EASE` / `Kind#MOVE` transitions | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `Transition.Kind`

```text
static final enum Transition.Kind
```

Supported transition effect categories.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | None option. |
| `DISSOLVE` | Dissolve option. |
| `FADE` | Fade option. |
| `PIXELLATE` | Pixellate option. |
| `MOVE` | Move option. |
| `EASE` | Ease option. |
| `WIPE_LEFT` | Wipe Left option. |
| `WIPE_RIGHT` | Wipe Right option. |
| `WIPE_UP` | Wipe Up option. |
| `WIPE_DOWN` | Wipe Down option. |
| `SLIDE_LEFT` | Slide Left option. |
| `SLIDE_RIGHT` | Slide Right option. |
| `PUSH_LEFT` | Push Left option. |
| `PUSH_RIGHT` | Push Right option. |
| `IRIS_IN` | Iris In option. |
| `IRIS_OUT` | Iris Out option. |
| `BLINDS` | Blinds option. |
| `SQUARES` | Squares option. |
| `IMAGE_DISSOLVE` | Image Dissolve option. |
| `MULTIPLE` | Multiple option. |
| `FLASH_WHITE` | Two-part dissolve with peak white flash at `t = 0.15`. |
| `PUSH_UP` | Vertical scene push upward. |
| `SHATTER` | Shattered mirror tile dissolve effect. |
| `DISSOLVE_CURVE` | Non-linear parametric dissolve curve without mid-fade darkening dip. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Transition.Kind[] values()` | – | – | – | – |
| `static Transition.Kind valueOf(String name)` | – | `name` | – | – |

## `Transition.ShatterShard`

```text
static final record Transition.ShatterShard
```

Immutable deterministic shard state produced by `computeShatterShards(float, int)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `col` | `int` | grid column |
| `row` | `int` | grid row |
| `offsetX` | `float` | horizontal normalized displacement |
| `offsetY` | `float` | vertical normalized displacement (downward drop) |
| `rotationDegrees` | `float` | shard rotation in degrees |
| `alpha` | `float` | remaining shard opacity in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShatterShard(int col, int row, float offsetX, float offsetY, float rotationDegrees, float alpha)` | – | `col`<br>`row`<br>`offsetX`<br>`offsetY`<br>`rotationDegrees`<br>`alpha` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int col()` | – | – | – | – |
| `int row()` | – | – | – | – |
| `float offsetX()` | – | – | – | – |
| `float offsetY()` | – | – | – | – |
| `float rotationDegrees()` | – | – | – | – |
| `float alpha()` | – | – | – | – |

## `TransitionManager`

```text
final class TransitionManager
```

Runtime state machine and OpenGL 3.3 Core Dual-FBO shader compositor for `Transition` effects. Can be used purely headlessly to track active transition timelines, global progress in `[0, 1]`, and sequential sub-step indices/progress for `Transition.Kind#MULTIPLE`. When an OpenGL 3.3 Core context is active, `initGl(int, int)`, `captureFromFbo(Framebuffer)`, `renderComposite(Framebuffer, TextureManager, int, int)`, and `disposeGl()` perform hardware-accelerated compositing between the captured "from" framebuffer and the live "to" framebuffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransitionManager()` | Creates a new idle `TransitionManager` instance. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startTransition(Transition transition)` | Starts a new transition timeline. If `transition` is `null`, `Transition.Kind#NONE`, or has non-positive total duration, the transition completes immediately (`isActive() == false`, `getProgress() == 1.0f`). | `transition`: transition specification (may be `null`) | – | – |
| `void update(double dt)` | Advances the active transition timeline by `dt` seconds. | `dt`: elapsed frame delta in seconds (negative values are clamped to `0`) | – | – |
| `void cancel()` | Cancels any active transition immediately, resetting progress to `0`. | – | – | – |
| `boolean isActive()` | Returns whether a transition is currently in progress. | – | `true` if a transition is currently in progress | – |
| `float getProgress()` | Returns the overall normalized transition progress in `[0, 1]`. | – | overall normalized transition progress in `[0, 1]` | – |
| `Transition getActiveTransition()` | Returns the currently active `Transition`, if any. | – | currently active `Transition`, or `null` when idle/finished | – |
| `int getActiveStepIndex()` | Returns the zero-based sub-transition index currently executing for `Transition.Kind#MULTIPLE`, or `0` for single transitions. | – | active sub-step index | – |
| `float getActiveStepProgress()` | Returns the normalized progress in `[0, 1]` of the currently executing sub-transition (equal to `getProgress()` for non-`MULTIPLE` transitions). | – | active sub-step progress in `[0, 1]` | – |
| `Transition getCurrentEffectiveTransition()` | Resolves the single leaf `Transition` currently driving visual compositing (unwrapping `Transition.Kind#MULTIPLE`). | – | current effective `Transition`, or `null` if no transition is active | – |
| `void initGl(int logicalW, int logicalH)` | Initializes the offscreen "from" `Framebuffer`, GLSL 330 core composite shader, and fullscreen quad geometry on the current OpenGL context. | `logicalW`: logical canvas width in pixels (`> 0`)<br>`logicalH`: logical canvas height in pixels (`> 0`) | – | – |
| `void captureFromFbo(Framebuffer src)` | Copies the rendered contents of `src` into the internal "from" FBO before switching scenes. | `src`: initialized source `Framebuffer` containing the outgoing scene | – | – |
| `void renderComposite(Framebuffer toFbo, TextureManager texMgr, int targetWidth, int targetHeight)` | Composites the captured "from" FBO with `toFbo` onto the default window framebuffer using aspect-preserving letterboxing over `targetWidth x targetHeight`. | `toFbo`: initialized destination scene `Framebuffer`<br>`texMgr`: optional `TextureManager` used to load `Transition.Kind#IMAGE_DISSOLVE` masks<br>`targetWidth`: window framebuffer width in pixels<br>`targetHeight`: window framebuffer height in pixels | – | – |
| `void renderStage(Framebuffer stage, TextureManager texMgr)` | Zeichnet den laufenden Übergang in die Bühne: Aufzurufen in jedem Bild nach dem Szenengraphen und vor der Oberfläche, damit Dialogfeld und HUD nicht mitblenden. Legt die GL-Objekte beim ersten Aufruf an und bindet danach wieder `stage`. | `stage`: Framebuffer, der gerade die fertige Bühne enthält<br>`texMgr`: Lader für Masken von `imagedissolve` (nullable) | – | – |
| `void disposeGl()` | Disposes all OpenGL resources owned by this `TransitionManager`. Safe to call headlessly or repeatedly. | – | – | – |
| `boolean isGlInitialized()` | Returns whether OpenGL resources have been initialized via `initGl(int, int)`. | – | `true` if OpenGL resources have been initialized via `initGl(int, int)` | – |
| `Framebuffer getFromFramebuffer()` | Returns the internal captured "from" `Framebuffer`, if initialized. | – | internal captured "from" `Framebuffer`, or `null` if GL is uninitialized | – |

## `TransmissionPass`

```text
final class TransmissionPass implements AutoCloseable
```

PBR-Transmission mit Screen-Space-Refraktion für dickes Glas, Eis und Edelsteine (`#1717`), nach dem Modell von `KHR_materials_transmission` mit `KHR_materials_volume`. Der Sehstrahl wird mit `1/IOR` gebrochen, um die Dicke verlängert und auf die halb aufgelöste Mip-Kette der opaken Szene projiziert. Die Unschärfe folgt `log2(Breite)·roughness·clamp(2·IOR−2, 0, 1)`, abzüglich einer Stufe für die Halbauflösung. Transmittiertes Licht wird mit `(1−F)·transmission·baseColor` gewichtet. Verlangt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransmissionPass(int width, int height)` | Erzeugt den Pass. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sceneFbo, int scene, int surface, float distance, float tanHalfFov, TransmissionPass.Glass glass, int targetFbo)` | Zeichnet das Glas über die opake Szene. | `sceneFbo`: FBO der opaken Szene<br>`scene`: dessen Farbtextur (linear gefiltert)<br>`surface`: je Pixel View-Normale und Dicke (`a = 0`: kein Glas)<br>`distance`: View-Abstand der Glasfläche<br>`tanHalfFov`: `tan(fov/2)` vertikal<br>`glass`: Material<br>`targetFbo`: Ziel (nicht `sceneFbo`) | – | – |
| `void close()` | – | – | – | – |

## `TransmissionPass.Glass`

```text
static final record TransmissionPass.Glass
```

Glasmaterial.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ior` | `float` | Brechungsindex |
| `roughness` | `float` | Rauheit |
| `transmission` | `float` | `transmissionFactor` |
| `r` | `float` | Grundfarbe Rot |
| `g` | `float` | Grundfarbe Grün |
| `b` | `float` | Grundfarbe Blau |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Glass(float ior, float roughness, float transmission, float r, float g, float b)` | – | `ior`<br>`roughness`<br>`transmission`<br>`r`<br>`g`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float ior()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `float transmission()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |

## `TriplanarMapping`

```text
final class TriplanarMapping
```

Triplanares Texture-Mapping aus Weltkoordinaten (`#1683`). Die drei Projektionen `zy`, `xz` und `xy` werden mit den potenzierten Beträgen der Normale gewichtet. Jede Projektion nutzt denselben Maßstab, daher ist die Texel-Dichte auf senkrechten und waagerechten Flächen gleich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FUNCTION_GLSL` | `String` | `"vec4 triplanar(sampler2D tex, vec3 p, vec3 n, float scale, float sharpness) { vec3 w = pow(abs(normalize(n)), vec3(sharpness)); w /= w.x + w.y + w.z; return texture(tex, p.zy * scale) * w.x + texture(tex, p.xz * scale) * w.y + texture(tex, p.xy * scale) * w.z; } "` | GLSL-Funktion `triplanar(tex, worldPos, normal, scale, sharpness)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] weights(double nx, double ny, double nz, double sharpness)` | Mischgewichte der Projektionen entlang X, Y und Z. | `nx`: Normale X<br>`ny`: Normale Y<br>`nz`: Normale Z<br>`sharpness`: Exponent (größer = schmalere Übergänge) | Gewichte mit Summe 1 | – |

## `TurnInPlaceController`

```text
final class TurnInPlaceController
```

Turn-in-Place-Controller für Standdrehungen über Schwellwerten mit Root-Rotation-Kurve (`#4913`). Erkennt, wenn die Winkeldifferenz zwischen Blickziel (`targetYawDeg`) und Root-Ausrichtung (`rootYawDeg`) die Auslöseschwelle überschreitet, wählt die passende Drehrichtung (`TurnDirection`) und führt die Wurzelrotation entlang einer stetigen Root-Rotation-Kurve (Standard: Smoothstep) aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TurnInPlaceController()` | Erzeugt einen Controller mit 45°-Schwelle, 0,6 s Drehdauer und Smoothstep-Kurve. | – | – |
| `TurnInPlaceController(float thresholdDeg, float turnDurationSeconds, TurnInPlaceController.RootRotationCurve curve)` | Erzeugt einen Controller mit konfigurierbarer Schwelle und Drehdauer. | `thresholdDeg`: Auslöseschwelle in Grad (&gt; 0)<br>`turnDurationSeconds`: Dauer einer vollen Standdrehung in Sekunden (&gt; 0)<br>`curve`: monotone Root-Rotation-Kurve | `IllegalArgumentException`: bei ungültigen Grenzwerten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reset(float yawDeg)` | Setzt Root- und Zielwinkel synchron zurück und bricht eine laufende Drehung ab. | `yawDeg`: Ausgangswinkel in Grad | – | – |
| `void setTargetYaw(float targetYawDeg)` | Setzt das aktuelle Blickziel (Yaw in Grad). | `targetYawDeg`: Zielwinkel in Grad | – | – |
| `TurnInPlaceController.TurnDirection update(float dt, boolean isMoving)` | Schreitet die Turn-in-Place-Logik um `dt` fort. | `dt`: Zeitschritt in Sekunden (&ge; 0)<br>`isMoving`: `true`, wenn sich der Charakter bewegt (bricht Standdrehung ab) | aktive Drehrichtung | – |
| `float rootYawDeg()` | Liefert den aktuellen Root-Winkel in Grad (`(-180, 180]`). | – | Root-Yaw | – |
| `float targetYawDeg()` | Liefert den Zielwinkel in Grad (`(-180, 180]`). | – | Ziel-Yaw | – |
| `float remainingYawErrorDeg()` | Liefert den verbleibenden Winkelfehler zum Ziel in Grad. | – | signierter Differenzwinkel `targetYaw - rootYaw` | – |
| `boolean isTurning()` | Prüft, ob gerade eine Standdrehung läuft. | – | `true` während der Drehung | – |
| `TurnInPlaceController.TurnDirection direction()` | Liefert die aktuelle Drehrichtung. | – | Drehrichtung | – |
| `float turnProgress()` | Liefert den normierten Fortschritt `[0, 1]` der laufenden Drehung. | – | Fortschritt oder `0`, falls keine Drehung aktiv ist | – |
| `static float normalizeAngleDeg(float angleDeg)` | Normalisiert einen Winkel in Grad auf `(-180, 180]`. | `angleDeg`: Winkel in Grad | normierter Winkel | – |

## `TurnInPlaceController.RootRotationCurve`

```text
static interface TurnInPlaceController.RootRotationCurve
```

Monotone Kurve für die normierte Root-Rotation `[0, 1] -> [0, 1]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float evaluate(float t)` | Wertet den Drehfortschritt bei normierter Clip-Zeit `t ∈ [0, 1]` aus. | `t`: normierte Zeit in `[0, 1]` | normierter Drehfortschritt in `[0, 1]` | – |

## `TurnInPlaceController.TurnDirection`

```text
static final enum TurnInPlaceController.TurnDirection
```

Richtung einer aktiven Standdrehung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Drehung aktiv. |
| `LEFT` | Drehung nach links (positiver Winkel). |
| `RIGHT` | Drehung nach rechts (negativer Winkel). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TurnInPlaceController.TurnDirection[] values()` | – | – | – | – |
| `static TurnInPlaceController.TurnDirection valueOf(String name)` | – | `name` | – | – |

## `TwistBoneDistributor`

```text
final class TwistBoneDistributor
```

Verteilung der Längsachsen-Rotation (Twist) auf Hilfsknochen gegen Candy-Wrapper-Artefakte (`#4863`). Zerlegt die Rotation eines Quell-Bones per Swing-Twist-Zerlegung entlang einer lokalen Knochenachse und schreibt abgestufte Anteile des Twist-Winkels auf die registrierten Hilfs-Bones (z. B. Unterarm oder Oberschenkel). Dadurch verteilt sich eine 180°-Drehung gleichmäßig über mehrere Gelenkabschnitte und bewahrt die Querschnittsfläche beim Linear-Blend-Skinning.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TwistBoneDistributor(SkeletonAsset skeleton, String sourceBone, String[] twistBoneNames, float axisX, float axisY, float axisZ)` | Erzeugt einen Verteiler mit gleichmäßig gestaffelten Gewichten (`1/(N+1), 2/(N+1), ..., N/(N+1)`). | `skeleton`: Skelett<br>`sourceBone`: Name des End-Bones (z. B. Handgelenk)<br>`twistBoneNames`: Namen der Hilfs-Bones vom proximalen zum distalen Ende<br>`axisX`: lokale Twist-Achse X<br>`axisY`: lokale Twist-Achse Y<br>`axisZ`: lokale Twist-Achse Z | `IllegalArgumentException`: bei unbekannten Bones, leerer Liste oder Nullachse |
| `TwistBoneDistributor(SkeletonAsset skeleton, String sourceBone, String[] twistBoneNames, float[] weights, float axisX, float axisY, float axisZ)` | Erzeugt einen Verteiler mit expliziten Gewichten je Hilfs-Bone. | `skeleton`: Skelett<br>`sourceBone`: Name des End-Bones<br>`twistBoneNames`: Namen der Hilfs-Bones<br>`weights`: Anteil des Gesamt-Twists je Hilfs-Bone (in `[0, 1]`)<br>`axisX`: lokale Twist-Achse X<br>`axisY`: lokale Twist-Achse Y<br>`axisZ`: lokale Twist-Achse Z | `IllegalArgumentException`: bei inkonsistenten Arrays oder ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float extractTwistAngle(Quaternionf q, Vector3f axis)` | Berechnet den vorzeichenbehafteten Twist-Winkel eines Quaternions um eine normierte Achse. | `q`: Rotation<br>`axis`: normierte Twist-Achse | Twist-Winkel in Radiant in `[-π, π]` | – |
| `float distribute(PoseBuffer pose, int poseIndex)` | Überträgt den Twist-Anteil des Quell-Bones auf alle Hilfs-Bones im `PoseBuffer`. | `pose`: Pose-Puffer (Twist-Bones werden in-place aktualisiert)<br>`poseIndex`: Pose-Index | extrahierter Gesamt-Twistwinkel in Radiant | – |
| `float weight(int index)` | Liefert das Gewicht eines Hilfs-Bones. | `index`: Index in der Twist-Bone-Liste | Gewicht | – |
| `int twistBoneCount()` | Liefert die Anzahl der Hilfs-Bones. | – | Anzahl Twist-Bones | – |

## `TwoBoneIk2D`

```text
final class TwoBoneIk2D
```

Analytischer Two-Bone-IK-Solver (`#1043`) für Ober-/Unterarm- oder Beinpaare per Kosinussatz. Winkel sind Radiant im mathematischen Drehsinn (`atan2`). `bendSign = +1` legt das Gelenk links der Linie Wurzel→Ziel ab (Kreuzprodukt positiv), `-1` rechts davon. Alternativ bestimmt ein Pole-Target die Seite. Ziele außerhalb der Reichweite `l1 + l2` werden entlang der Sichtlinie auf gestreckte Haltung geklemmt, Ziele innerhalb von `|l1 - l2|` auf die maximal eingeklappte Haltung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TwoBoneIk2D.Solution solve(double rootX, double rootY, double upperLen, double lowerLen, double targetX, double targetY, int bendSign)` | Löst mit expliziter Beugerichtung. | `rootX`: Wurzel-X (Schulter/Hüfte)<br>`rootY`: Wurzel-Y<br>`upperLen`: Länge des Oberknochens (&gt; 0)<br>`lowerLen`: Länge des Unterknochens (&gt; 0)<br>`targetX`: Ziel-X<br>`targetY`: Ziel-Y<br>`bendSign`: `+1` oder `-1` (siehe Klassenbeschreibung) | Lösung | `IllegalArgumentException`: bei nicht positiven Längen |
| `static TwoBoneIk2D.Solution solveWithPole(double rootX, double rootY, double upperLen, double lowerLen, double targetX, double targetY, double poleX, double poleY)` | Löst mit Pole-Target: das Gelenk liegt auf der Seite der Linie Wurzel→Ziel, auf der der Pole liegt. | `rootX`: Wurzel-X<br>`rootY`: Wurzel-Y<br>`upperLen`: Länge des Oberknochens<br>`lowerLen`: Länge des Unterknochens<br>`targetX`: Ziel-X<br>`targetY`: Ziel-Y<br>`poleX`: Pole-X (Knie-/Ellbogenzielrichtung)<br>`poleY`: Pole-Y | Lösung | – |

## `TwoBoneIk2D.Solution`

```text
static final record TwoBoneIk2D.Solution
```

Lösung des Solvers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `upperAngle` | `double` | Welt-Winkel des Oberknochens |
| `lowerAngle` | `double` | Winkel des Unterknochens relativ zum Oberknochen |
| `jointX` | `double` | Welt-X des Gelenks (Knie/Ellbogen) |
| `jointY` | `double` | Welt-Y des Gelenks |
| `endX` | `double` | Welt-X des Endpunkts |
| `endY` | `double` | Welt-Y des Endpunkts |
| `reached` | `boolean` | `true`, wenn das Ziel ohne Klemmung erreicht wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Solution(double upperAngle, double lowerAngle, double jointX, double jointY, double endX, double endY, boolean reached)` | – | `upperAngle`<br>`lowerAngle`<br>`jointX`<br>`jointY`<br>`endX`<br>`endY`<br>`reached` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double upperAngle()` | – | – | – | – |
| `double lowerAngle()` | – | – | – | – |
| `double jointX()` | – | – | – | – |
| `double jointY()` | – | – | – | – |
| `double endX()` | – | – | – | – |
| `double endY()` | – | – | – | – |
| `boolean reached()` | – | – | – | – |

## `TwoHandedGripIk`

```text
final class TwoHandedGripIk
```

Hand-IK für zweihändig geführte Waffen und Requisiten (`#4836`): setzt die Nebenhand per analytischer Zwei-Gelenk-IK auf den Griff-Socket der Requisite und richtet sie wie den Socket aus. Der Ellbogen-Pole wird zwischen der animierten Ellbogenposition und einem Pole-Target überblendet. Der Griff-Socket muss an einem Bone außerhalb des Nebenarms hängen (üblicherweise an der Haupthand). Liegt er weiter weg als der Arm lang ist, bleibt ein Restabstand, den `solve` zurückgibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TwoHandedGripIk(SkeletonAsset skeleton, String upperArm, String forearm, String hand, BoneSocket grip)` | Erstellt den Constraint. | `skeleton`: Skelett<br>`upperArm`: Oberarm-Bone der Nebenhand<br>`forearm`: Unterarm-Bone der Nebenhand<br>`hand`: Nebenhand-Bone<br>`grip`: Griff-Socket der Requisite | `IllegalArgumentException`: bei unbekannten Bones |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float solve(PoseBuffer pose, int poseIndex, Vector3f poleTarget, float poleWeight)` | Löst die IK auf einer animierten Pose. | `pose`: Pose (nur Rotationen werden geändert)<br>`poseIndex`: Posenindex<br>`poleTarget`: Ellbogen-Pole im Modellraum<br>`poleWeight`: 0 = Ellbogenrichtung der Animation, 1 = Pole-Target | Abstand Nebenhand–Griff-Socket im Modellraum nach dem Lösen | – |

## `TypographyAndLayoutServices`

```text
final class TypographyAndLayoutServices
```

Chapter 9 typography, BiDi/RTL visual reordering, Furigana shorthand, per-language font mapping, auto-shrinking, soft hyphens, CJK character wrapping, WCAG contrast auditing, subpixel snapping, Tategaki column layout, typewriter span/timing preservation, and on-demand glyph atlas tracking (`#0686`, `#0687`, `#0690`–`#0695`, `#0698`, `#0699`, `#0701`, `#0705`, `#0707`, `#0709`, `#0711`, `#0714`, `#0717`, `#0718`, `#0720`, `#0723`, `#0724`, `#0726`, `#0728`–`#0730`, `#0733`, `#0735`, `#0738`–`#0740`, `#0742`, `#0744`, `#0747`, `#0749`, `#0751`, `#0754`, `#0756`, `#0759`, `#0762`, `#0764`).

## `TypographyAndLayoutServices.BidiTextReorderer`

```text
static final class TypographyAndLayoutServices.BidiTextReorderer
```

Bidirectional (BiDi / RTL) layout analyzer and UI mirroring helper for Arabic and Hebrew mixed with LTR numbers/variables (`#0686`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BidiTextReorderer()` | Creates a `BidiTextReorderer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean containsRtl(String text)` | Detects whether `text` contains strong right-to-left characters (Arabic/Hebrew). | `text`: input string | `true` if RTL characters are present | – |
| `static List<TypographyAndLayoutServices.BidiTextReorderer.VisualRun> reorderToVisualRuns(String text, boolean defaultRtl)` | Splits `text` into visually ordered runs using Java's `Bidi` engine while keeping embedded Latin words and numeric runs unreversed (`#0686`). | `text`: logical string<br>`defaultRtl`: base paragraph direction | ordered list of visual `VisualRun` chunks | – |
| `static String mirrorDirectionalGlyph(String glyph, boolean rtl)` | Mirrors directional UI glyphs/arrows cleanly when rendering in RTL locales (`#0686`). | `glyph`: arrow or bracket symbol<br>`rtl`: whether RTL locale is active | mirrored glyph for RTL, unchanged otherwise | – |

## `TypographyAndLayoutServices.BidiTextReorderer.VisualRun`

```text
static final record TypographyAndLayoutServices.BidiTextReorderer.VisualRun
```

Visual run resulting from BiDi analysis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | substring in visual order |
| `rightToLeft` | `boolean` | `true` when run direction is RTL |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VisualRun(String text, boolean rightToLeft)` | – | `text`<br>`rightToLeft` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `boolean rightToLeft()` | – | – | – | – |

## `TypographyAndLayoutServices.LanguageFontProfileRegistry`

```text
static final class TypographyAndLayoutServices.LanguageFontProfileRegistry
```

Manages per-language font selection, dyslexia font switching, Studio monospace fonts, and embedded JAR fallback resources (`#0690`, `#0711`, `#0720`, `#0740`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMBEDDED_FALLBACK_FONT` | `String` | `"fonts/kagayaki-fallback.ttf"` | Embedded engine fallback font path requiring zero OS font discovery (`#0711`). |
| `DYSLEXIA_FONT` | `String` | `"AtkinsonHyperlegible.ttf"` | Dyslexia-friendly high-legibility font identifier (`#0720`). |
| `STUDIO_MONOSPACE_FONT` | `String` | `"JetBrainsMono.ttf"` | Fixed-width monospace font for Studio code inspectors and logs (`#0740`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanguageFontProfileRegistry()` | Creates a `LanguageFontProfileRegistry` populated with sensible defaults. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerFontMapping(String language, String fontFile)` | Registers or overrides the font filename mapped to `language`. | `language`: language key (e.g. `"japanese"`, `"default"`)<br>`fontFile`: font path or filename | – | – |
| `String resolveFontForLanguage(String language, boolean highContrastDyslexiaFont)` | Resolves effective UI/dialogue font respecting dyslexia mode override and per-language mapping (`#0690`, `#0720`). | `language`: active language identifier<br>`highContrastDyslexiaFont`: whether dyslexia-friendly font mode is enabled | resolved font asset path | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers`

```text
static final class TypographyAndLayoutServices.RichTextTypographyHelpers
```

Normalization, WCAG contrast auditing, typographic quotes, auto-closing/typewriter tag splicing, dynamic glyph page tracking, variable highlighting, Wait/CPS timings, binary-search hit-testing, Tategaki layout, and sticky log header computation.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RichTextTypographyHelpers()` | Creates a `RichTextTypographyHelpers`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String normalizeNfc(String text)` | Normalizes composed/decomposed Unicode accents cleanly using `Normalizer.Form#NFC` (`#0698`). | `text`: input string | NFC-normalized string | – |
| `static String applyTypographicQuotes(String text, String language)` | Converts straight ASCII quotes into typographic quotes (`DE` vs `EN`) in prose outside `[...]` and inline `tag` braces (`#0705`). | `text`: source dialogue prose<br>`language`: active language identifier | text with localized typographic quotation marks | – |
| `static double computeWcagContrastRatio(String fgHex, String bgHex)` | Computes WCAG 2.1 contrast ratio between hex colors `fgHex` and `bgHex` (`#0695`). | `fgHex`: foreground hex string (e.g. `"#FFFFFF"`)<br>`bgHex`: background hex string (e.g. `"#0D1117"`) | contrast ratio in `[1.0, 21.0]` | – |
| `static boolean isWcagAaReadable(String fgHex, String bgHex)` | Checks whether `fgHex` on `bgHex` satisfies WCAG AA normal-text readability (&gt;= 4.5:1) (`#0695`). | `fgHex`: foreground hex color<br>`bgHex`: background hex color | `true` when contrast ratio &gt;= 4.5 | – |
| `static String autoCloseUnclosedTags(String richText)` | Automatically closes any unclosed rich-text formatting tags at sentence end so styles cannot bleed into subsequent history entries (`#0724`). | `richText`: candidate sentence | properly closed rich-text string | – |
| `static String sliceVisiblePreservingActiveTags(String richText, int visibleChars)` | Slices a rich-text string to `visibleChars` plain characters while keeping active open tags cleanly closed at the cut point so inline colors never flash/drop mid-typing (`#0717`). | `richText`: rich-text source<br>`visibleChars`: visible character count | sliced valid rich-text substring | – |
| `static int remapTypewriterOnLanguageSwitch(int oldVisible, int oldLength, int newLength)` | Proportions typewriter reveal cursor when switching language mid-dialogue (`#0709`). | `oldVisible`: previous revealed char count<br>`oldLength`: previous plain sentence length<br>`newLength`: translated plain sentence length | scaled cursor position clamped to `[0, newLength]` | – |
| `static double[] computeCharRevealTimes(String richText, double defaultCps)` | Computes cumulative reveal timestamp in seconds for each plain character respecting inline `cps=...`, `fast`, and `instant` spans (`#0723`). | `richText`: input rich text<br>`defaultCps`: base typewriter speed (chars/sec) | array of reveal timestamps (seconds) indexed by plain character position | – |
| `static float computeCharFadeAlpha(double ageMs, boolean enabled)` | Computes smooth 80 ms per-glyph fade-in alpha when enabled (`#0744`). | `ageMs`: milliseconds elapsed since character appeared<br>`enabled`: fade-in preference toggle | alpha multiplier in `[0, 1]` | – |
| `static int locateCursorBinarySearch(float[] cumulativeAdvances, float clickX)` | Locates exact character cursor index via binary search over cumulative glyph advance X offsets (`#0726`). | `cumulativeAdvances`: monotonic cumulative X positions (length N for N chars)<br>`clickX`: local mouse X relative to line start | nearest character insertion index in `[0, N]` | – |
| `static List<String> layoutVerticalTategakiColumns(String text, int charsPerColumn)` | Arranges vertical Japanese Tategaki columns top-to-bottom, right-to-left (`#0701`). | `text`: Japanese text string<br>`charsPerColumn`: max characters per vertical column | ordered list of column strings arranged visually right-to-left | – |
| `static List<String> detectUrls(String text)` | Extracts HTTP/HTTPS URLs from Help/About text for safe clipboard copy actions (`#0751`). | `text`: text block | ordered list of detected URL strings | – |
| `static List<TypographyAndLayoutServices.RichTextTypographyHelpers.MissingGlyphEntry> findMissingGlyphs(String text, Set<Integer> supportedCodepoints, String sourceRef)` | Scans text against supported font codepoints to produce a structured `MissingGlyphEntry` report (`#0718`, `#0754`). | `text`: script/UI text<br>`supportedCodepoints`: codepoints backed by active font<br>`sourceRef`: script/label identifier | immutable list of missing glyphs | – |
| `static double estimateAutoReadDurationSeconds(String plainText, String language, double wpm)` | Estimates dynamic auto-read reading duration in seconds based on language script type: CJK characters/sec vs Latin words-per-minute (`#0759`). | `plainText`: visible sentence text<br>`language`: active language<br>`wpm`: target Latin words-per-minute (e.g. `180.0`) | estimated pause duration in seconds (`>= 0.8`) | – |
| `static float snapToPixel(float value)` | Snaps floating layout coordinates to crisp integer pixel boundaries (`#0735`). | `value`: continuous pixel coordinate | pixel-snapped coordinate | – |
| `static float computeSubSupBaselineOffset(float baseFontSize, boolean superscript)` | Computes sub/superscript scale factor (`65%`) and baseline offset (`#0747`). | `baseFontSize`: base font size<br>`superscript`: `true` for sup, `false` for sub | vertical baseline delta in pixels | – |
| `static String resolveStickyChapterHeader(float scrollY, List<TypographyAndLayoutServices.RichTextTypographyHelpers.ChapterScrollAnchor> anchors)` | Resolves sticky chapter header for `HistoryLogScreen` at current scroll Y (`#0762`). | `scrollY`: current scroll position in pixels<br>`anchors`: ordered list of `ChapterScrollAnchor` | active chapter header title | – |
| `static String highlightInterpolatedPlaceholders(String template, String colorHex, boolean enabled)` | Wraps `[var]` tokens optionally in color highlight tags (`#0733`). | `template`: source string containing `[var]` placeholders<br>`colorHex`: hex color override (e.g. `"#58a6ff"`)<br>`enabled`: feature toggle | highlighted template text | – |
| `static float computeAlignedLineX(float lineWidthPx, float boxWidthPx, String alignMode)` | Checks pixel-aligned horizontal offset for LEFT, CENTER, or RIGHT paragraph alignment (`#0742`). | `lineWidthPx`: measured line width<br>`boxWidthPx`: target box width<br>`alignMode`: `"LEFT"`, `"CENTER"`, or `"RIGHT"` | X start offset within box | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.ChapterScrollAnchor`

```text
static final record TypographyAndLayoutServices.RichTextTypographyHelpers.ChapterScrollAnchor
```

Sticky chapter section marker for `HistoryLogScreen` (`#0762`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapterTitle` | `String` | localized chapter title |
| `topY` | `float` | pixel scroll offset where section begins |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterScrollAnchor(String chapterTitle, float topY)` | – | `chapterTitle`<br>`topY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String chapterTitle()` | – | – | – | – |
| `float topY()` | – | – | – | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.MissingGlyphEntry`

```text
static final record TypographyAndLayoutServices.RichTextTypographyHelpers.MissingGlyphEntry
```

Missing glyph warning entry reported for project fonts (`#0718`, `#0754`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `codepoint` | `int` | missing Unicode codepoint |
| `character` | `String` | string representation of character |
| `sourceRef` | `String` | script/label source reference |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MissingGlyphEntry(int codepoint, String character, String sourceRef)` | – | `codepoint`<br>`character`<br>`sourceRef` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int codepoint()` | – | – | – | – |
| `String character()` | – | – | – | – |
| `String sourceRef()` | – | – | – | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.OnDemandGlyphAtlasTracker`

```text
static final class TypographyAndLayoutServices.RichTextTypographyHelpers.OnDemandGlyphAtlasTracker
```

Tracks dynamically baked Unicode codepoints on demand and invalidates glyph pages upon monitor DPI content scale changes (`1x <-> 2x`) (`#0699`, `#0764`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnDemandGlyphAtlasTracker()` | Creates an `OnDemandGlyphAtlasTracker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int ensureCodepointsBaked(String text)` | Records codepoint usage so only actively displayed Kanji/symbols allocate atlas tiles (`#0699`). | `text`: rendered string | count of newly added codepoints | – |
| `boolean onWindowContentScaleChanged(float scaleX, float scaleY)` | Responds to `glfwSetWindowContentScaleCallback`; triggers clean atlas regeneration when DPI scale ratio changes (`#0764`). | `scaleX`: horizontal content scale factor<br>`scaleY`: vertical content scale factor | `true` if scale changed and atlas regeneration was triggered | – |
| `int getBakedGlyphCount()` | Returns count of baked codepoints currently in GPU cache. | – | baked codepoint count | – |
| `int getRebuildCount()` | Returns number of DPI-triggered atlas rebuilds executed. | – | rebuild counter | – |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode`

```text
static final enum TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode
```

Rendering outline technique options (`#0730`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EIGHT_TAP` | Classic 8-tap offset contour outline. |
| `SDF` | Crisp Signed-Distance-Field outline for small UI sizes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode[] values()` | – | – | – | – |
| `static TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode valueOf(String name)` | – | `name` | – | – |

## `TypographyAndLayoutServices.RubyShorthandParser`

```text
static final class TypographyAndLayoutServices.RubyShorthandParser
```

Parses concise Ruby/Furigana annotations of form `&#123;ruby=...&#125;BASE&#123;/ruby&#125;` and computes extra top line padding (`#0687`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RubyShorthandParser()` | Creates a `RubyShorthandParser`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TypographyAndLayoutServices.RubyShorthandParser.RubySpan> parseRubySpans(String text, float baseFontSize)` | Extracts all Ruby annotations and computes resulting expanded line height. | `text`: input text containing optional ruby tags<br>`baseFontSize`: normal font size in pixels | list of parsed `RubySpan`s | – |
| `static float computeAdjustedLineHeight(String text, float fontSizePx, float lineSpacing)` | Computes line height expanding automatically when `text` contains ruby annotations (`#0687`). | `text`: candidate line text<br>`fontSizePx`: base font size<br>`lineSpacing`: spacing multiplier | effective line height in pixels | – |

## `TypographyAndLayoutServices.RubyShorthandParser.RubySpan`

```text
static final record TypographyAndLayoutServices.RubyShorthandParser.RubySpan
```

Parsed Ruby base+furigana span (`#0687`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseText` | `String` | kanji or base phrase |
| `rubyText` | `String` | furigana annotation above `baseText` |
| `extraTopPaddingPx` | `float` | extra vertical space added to row height |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RubySpan(String baseText, String rubyText, float extraTopPaddingPx)` | – | `baseText`<br>`rubyText`<br>`extraTopPaddingPx` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String baseText()` | – | – | – | – |
| `String rubyText()` | – | – | – | – |
| `float extraTopPaddingPx()` | – | – | – | – |

## `TypographyAndLayoutServices.TextFitAndBoundsService`

```text
static final class TypographyAndLayoutServices.TextFitAndBoundsService
```

Pixel-accurate wrapping, auto-shrinking, soft-hyphenation, ellipsis clipping, bounds measurement, and typewriter-stable pre-wrapping (`#0691`, `#0692`, `#0693`, `#0707`, `#0728`, `#0729`, `#0738`, `#0749`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextFitAndBoundsService()` | Creates a `TextFitAndBoundsService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float fitFontSizeToRect(String text, float baseFontSizePx, float maxWidthPx, float maxShrinkFraction)` | Shrinks font size smoothly up to `maxShrinkFraction` (e.g. `0.20` for max -20%) so translated labels fit fixed-width buttons cleanly (`#0691`). | `text`: button caption<br>`baseFontSizePx`: nominal pixel size<br>`maxWidthPx`: available button width<br>`maxShrinkFraction`: max relative shrink (e.g. `0.20f`) | fitted pixel font size | – |
| `static String truncateWithEllipsis(String text, float maxWidthPx, float charWidthPx)` | Clips `text` with `"..."` based on pixel budget rather than fixed character count (`#0728`). | `text`: source title text<br>`maxWidthPx`: available pixel width<br>`charWidthPx`: average advance per glyph in pixels | fitted text with trailing ellipsis if truncated | – |
| `static List<String> wrapWithSoftHyphens(String text, float maxWidthPx, float charWidthPx)` | Wraps words splitting cleanly at Unicode soft hyphens `­` only when needed, keeping unused soft hyphens completely invisible (`#0692`). | `text`: input string possibly containing `­`<br>`maxWidthPx`: container width in pixels<br>`charWidthPx`: average character advance | wrapped lines without stray invisible soft hyphens | – |
| `static TypographyAndLayoutServices.TextFitAndBoundsService.TextBounds measureWrappedText(String fullText, float maxWidthPx, float fontSizePx, float lineSpacing, float letterSpacing)` | Wraps `fullText` safely with word or CJK character wrapping (`#0729`), strictly clamping box widths `[0..2000]` against division-by-zero or infinite loops (`#0749`), and measuring exact pixel bounds (`#0707`, `#0693`). | `fullText`: source string<br>`maxWidthPx`: target box width (safe even at 0 or 1 px)<br>`fontSizePx`: font pixel size<br>`lineSpacing`: line spacing factor `[1.0, 2.2]`<br>`letterSpacing`: extra character advance `[0, 8]` | immutable `TextBounds` without NaNs or infinite loops | – |
| `static List<String> sliceStableTypewriterLines(String fullText, int visibleChars, float maxWidthPx, float fontSizePx)` | Pre-wraps full sentence BEFORE typewriter reveals partial characters so words never pop/jump mid-typing (`#0738`). | `fullText`: complete dialogue text<br>`visibleChars`: active revealed char count<br>`maxWidthPx`: box width<br>`fontSizePx`: font size | pre-wrapped visible lines locked to final line breaks | – |

## `TypographyAndLayoutServices.TextFitAndBoundsService.TextBounds`

```text
static final record TypographyAndLayoutServices.TextFitAndBoundsService.TextBounds
```

Measured wrapped text bounds (`#0707`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `widthPx` | `float` | maximum rendered line width in pixels |
| `heightPx` | `float` | total rendered height in pixels |
| `lines` | `List<String>` | wrapped lines in order |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextBounds(float widthPx, float heightPx, List<String> lines)` | – | `widthPx`<br>`heightPx`<br>`lines` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float widthPx()` | – | – | – | – |
| `float heightPx()` | – | – | – | – |
| `List<String> lines()` | – | – | – | – |

## `UiDrawListCompiler`

```text
final class UiDrawListCompiler
```

Retained-Mode-UI-DrawList-Compiler (`#1831`): gruppiert UI-Quads, Text-Glyphs und Vektor-Primitives nach Z-Layer, Scissor-Rechteck und Atlas-ID, damit je Gruppe ein einziger `glMultiDrawElementsIndirect` (bzw. `vkCmdDrawIndexed` je Gruppe) genügt. Die Eingabe ist eine beliebig geordnete Liste von `Item`s. Der Compiler sortiert stabil nach `(zLayer, scissor, atlasId)` – Elemente innerhalb desselben Z-Layers gelten als überlappungsfrei bzw. als unabhängig; sich überdeckende Widgets gehören auf unterschiedliche Layer. Aufeinanderfolgende Gruppen mit identischem Zustand (Scissor und Atlas) werden auch über Layergrenzen hinweg zu einem Aufruf verschmolzen, da die Reihenfolge der Teilbefehle innerhalb eines Multi-Draws erhalten bleibt. Alle Geometrie landet in einem Vertex- und einem Index-Puffer; je Element entsteht ein `DrawElementsIndirectCommand` (fünf `int`: Anzahl, Instanzen, erster Index, Basis-Vertex, Basis-Instanz).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERTEX_FLOATS` | `int` | `8` | Anzahl der `float`-Werte je Vertex: `x, y, u, v, r, g, b, a`. |
| `COMMAND_INTS` | `int` | `5` | Anzahl der `int`-Werte je Indirect-Befehl. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiDrawListCompiler()` | Erzeugt den Compiler (zustandslos). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiDrawListCompiler.DrawList compile(List<UiDrawListCompiler.Item> items)` | Übersetzt die Elemente in eine DrawList. | `items`: Elemente in beliebiger Reihenfolge | DrawList | – |
| `void submit(UiDrawListCompiler.DrawList list, UiDrawListCompiler.DrawBackend backend)` | Spielt eine DrawList in Zeichenreihenfolge auf ein Backend ab. | `list`: DrawList<br>`backend`: Backend | – | – |

## `UiDrawListCompiler.Batch`

```text
static final record UiDrawListCompiler.Batch
```

Eine Gruppe mit gemeinsamem Zustand = ein GPU-Draw-Call.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zFrom` | `int` | kleinster enthaltener Z-Layer |
| `zTo` | `int` | größter enthaltener Z-Layer |
| `scissor` | `UiDrawListCompiler.Scissor` | Scissor oder `null` |
| `atlasId` | `int` | Atlas-ID |
| `firstCommand` | `int` | Index des ersten Indirect-Befehls |
| `commandCount` | `int` | Anzahl der Indirect-Befehle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Batch(int zFrom, int zTo, UiDrawListCompiler.Scissor scissor, int atlasId, int firstCommand, int commandCount)` | – | `zFrom`<br>`zTo`<br>`scissor`<br>`atlasId`<br>`firstCommand`<br>`commandCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int zFrom()` | – | – | – | – |
| `int zTo()` | – | – | – | – |
| `UiDrawListCompiler.Scissor scissor()` | – | – | – | – |
| `int atlasId()` | – | – | – | – |
| `int firstCommand()` | – | – | – | – |
| `int commandCount()` | – | – | – | – |

## `UiDrawListCompiler.DrawBackend`

```text
static interface UiDrawListCompiler.DrawBackend
```

Abstraktion der GPU-Seite (`glMultiDrawElementsIndirect` bzw. `vkCmdDrawIndexed`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setScissor(UiDrawListCompiler.Scissor scissor)` | Setzt den Scissor. | `scissor`: Scissor oder `null` für den ganzen Bildschirm | – | – |
| `void bindAtlas(int atlasId)` | Bindet den Atlas. | `atlasId`: Atlas-ID | – | – |
| `void multiDrawElementsIndirect(int firstCommand, int commandCount)` | Führt einen Multi-Draw aus. | `firstCommand`: Index des ersten Befehls<br>`commandCount`: Anzahl der Befehle | – | – |

## `UiDrawListCompiler.DrawList`

```text
static final record UiDrawListCompiler.DrawList
```

Übersetzte DrawList.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | Vertexpuffer (`{@value #VERTEX_FLOATS}` Floats je Vertex) |
| `indices` | `int[]` | Indexpuffer |
| `commands` | `int[]` | Indirect-Befehle (`{@value #COMMAND_INTS}` Ints je Befehl) |
| `batches` | `List<UiDrawListCompiler.Batch>` | Gruppen in Zeichenreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DrawList(float[] vertices, int[] indices, int[] commands, List<UiDrawListCompiler.Batch> batches)` | – | `vertices`<br>`indices`<br>`commands`<br>`batches` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int drawCalls()` | Liefert die Zahl der GPU-Draw-Calls (ein Multi-Draw je Gruppe). | – | Anzahl der Gruppen | – |
| `int commandCount()` | Liefert die Zahl der Indirect-Befehle (= UI-Elemente). | – | Anzahl | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `int[] commands()` | – | – | – | – |
| `List<UiDrawListCompiler.Batch> batches()` | – | – | – | – |

## `UiDrawListCompiler.Item`

```text
static final record UiDrawListCompiler.Item
```

Ein UI-Element mit Geometrie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `UiDrawListCompiler.Kind` | Art |
| `zLayer` | `int` | Z-Layer (größer = später gezeichnet) |
| `scissor` | `UiDrawListCompiler.Scissor` | Scissor oder `null` ohne Beschneidung |
| `atlasId` | `int` | Atlas-ID (Textur-Bindung) |
| `vertices` | `float[]` | Vertexdaten, `{@value #VERTEX_FLOATS}` Werte je Vertex |
| `indices` | `int[]` | Indizes relativ zum ersten Vertex des Elements |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(UiDrawListCompiler.Kind kind, int zLayer, UiDrawListCompiler.Scissor scissor, int atlasId, float[] vertices, int[] indices)` | Prüft die Geometrie. | `kind`<br>`zLayer`<br>`scissor`<br>`atlasId`<br>`vertices`<br>`indices` | `IllegalArgumentException`: bei falscher Vertexgröße oder Indizes außerhalb der Vertices |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiDrawListCompiler.Item rect(UiDrawListCompiler.Kind kind, int zLayer, UiDrawListCompiler.Scissor scissor, int atlasId, float x, float y, float w, float h, float... rgba)` | Erzeugt ein achsparalleles Rechteck (zwei Dreiecke). | `kind`: Art<br>`zLayer`: Z-Layer<br>`scissor`: Scissor oder `null`<br>`atlasId`: Atlas-ID<br>`x`: linke Kante<br>`y`: untere Kante<br>`w`: Breite<br>`h`: Höhe<br>`rgba`: Farbe (vier Werte) | Element | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UiDrawListCompiler.Kind kind()` | – | – | – | – |
| `int zLayer()` | – | – | – | – |
| `UiDrawListCompiler.Scissor scissor()` | – | – | – | – |
| `int atlasId()` | – | – | – | – |
| `float[] vertices()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |

## `UiDrawListCompiler.Kind`

```text
static final enum UiDrawListCompiler.Kind
```

Art eines UI-Elements.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QUAD` | Gefülltes oder texturiertes Rechteck. |
| `GLYPH` | Textglyphe. |
| `VECTOR` | Vektor-Primitive (Linie, Polygon, Kreis …). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiDrawListCompiler.Kind[] values()` | – | – | – | – |
| `static UiDrawListCompiler.Kind valueOf(String name)` | – | `name` | – | – |

## `UiDrawListCompiler.Scissor`

```text
static final record UiDrawListCompiler.Scissor
```

Scissor-Rechteck in Framebuffer-Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | Spalte links |
| `y` | `int` | Zeile unten |
| `w` | `int` | Breite |
| `h` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scissor(int x, int y, int w, int h)` | – | `x`<br>`y`<br>`w`<br>`h` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |

## `UiLayerPass`

```text
final class UiLayerPass implements AutoCloseable
```

Zwischenebene für UI-Teilbäume (`#1922`, `#1949`): zwischen `begin` und `end` landet das Gezeichnete in einer eigenen Textur, die dann mit Effekt oder Alpha-Maske in das vorige Ziel gemischt wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UiLayerPass(int width, int height)` | Legt die Ebene in der Größe des Zeichenziels an. | `width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean fits(int w, int h)` | Passt die Ebene zur Zielgröße? | `w`: Breite<br>`h`: Höhe | `true` bei gleicher Größe | – |
| `int begin()` | Leitet das Zeichnen in die geleerte Ebene um. | – | bisher gebundenes Ziel für `end` | – |
| `void end(int target, float x, float y, float w, float h, UiLayerPass.Effect effect, int maskTexture, double seconds)` | Mischt die Fläche der Ebene (Premultiplied Alpha) in das vorige Ziel. | `target`: Rückgabe von `begin`<br>`x`: linke Kante in Pixeln<br>`y`: obere Kante in Pixeln (von oben gezählt)<br>`w`: Breite<br>`h`: Höhe<br>`effect`: Effekt<br>`maskTexture`: Graustufentextur für `Effect#MASK`, sonst `0`<br>`seconds`: Uhr für bewegte Effekte | – | – |
| `void close()` | – | – | – | – |

## `UiLayerPass.Effect`

```text
static final enum UiLayerPass.Effect
```

Effekt beim Zurückmischen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRT` | Lochmaske und Zeilen einer Röhre. |
| `HOLOGRAM` | Wandernde Scanlines mit Blaustich. |
| `CHROMATIC_ABERRATION` | Farbsäume durch waagrecht versetzte Kanäle. |
| `WATER` | Wellenförmige Verzerrung. |
| `MASK` | Alpha-Maske: der Rotkanal der Maskentextur, auf die Fläche gestreckt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UiLayerPass.Effect[] values()` | – | – | – | – |
| `static UiLayerPass.Effect valueOf(String name)` | – | `name` | – | – |
