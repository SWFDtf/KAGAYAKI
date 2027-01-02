package de.swfdtf.graphics;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.ResourceProvider;
import de.swfdtf.core.TextureBudgetPolicy;
import org.lwjgl.stb.STBImage;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.UnaryOperator;

/**
 * Pure LWJGL / STB texture loader, CPU image codec helper, procedural fallback generator,
 * and canonical-path GPU texture cache.
 *
 * <p>Decodes images via {@link STBImage}, converts straight RGBA8 pixels to premultiplied RGBA8,
 * and uploads them to OpenGL 2D textures. Missing or corrupt assets never crash the engine: a
 * structured warning is logged through {@link EngineLogger} and a cached magenta/dark-purple
 * diagonal-hatched fallback {@link Texture} ({@link Texture#isFallback()}{@code == true}) is
 * returned instead.</p>
 */
public final class TextureManager {

    /** Default width in pixels for the generated missing-asset fallback texture. */
    public static final int DEFAULT_FALLBACK_WIDTH = 128;

    /** Default height in pixels for the generated missing-asset fallback texture. */
    public static final int DEFAULT_FALLBACK_HEIGHT = 128;

    private static final String LOG_CATEGORY = "TextureManager";
    private static final String FALLBACK_TEXTURE_NAME = "<missing-asset-fallback>";
    private static final int FALLBACK_BORDER_PX = 2;
    private static final int FALLBACK_STRIPE_PX = 8;

    /**
     * CPU-decoded image payload produced asynchronously during asset preloading.
     *
     * @param width        image width in pixels ({@code > 0})
     * @param height       image height in pixels ({@code > 0})
     * @param straightRgba tightly packed top-to-bottom straight RGBA8 pixel bytes
     */
    public record DecodedImage(int width, int height, byte[] straightRgba) {
        /** Validates dimensions and copies pixel bytes defensively. */
        public DecodedImage {
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("DecodedImage dimensions must be positive: " + width + "x" + height);
            }
            Objects.requireNonNull(straightRgba, "straightRgba must not be null");
            straightRgba = straightRgba.clone();
        }

        /**
         * Returns a defensive copy of the straight RGBA8 pixel bytes.
         *
         * @return cloned RGBA8 byte array
         */
        @Override
        public byte[] straightRgba() {
            return straightRgba.clone();
        }
    }

    /** Default texture VRAM budget in bytes (512 MiB). */
    public static final long DEFAULT_MEMORY_BUDGET_BYTES = 512L * 1024L * 1024L;

    /** Default cap on deferred texture uploads per frame to prevent GPU stalls. */
    public static final int DEFAULT_MAX_UPLOADS_PER_FRAME = 2;

    private final EngineLogger logger;
    private volatile Path assetRoot;
    private volatile ResourceProvider resourceProvider;
    private volatile UnaryOperator<Path> pathOverlay = UnaryOperator.identity();
    private final Map<String, Texture> cache = new LinkedHashMap<>(16, 0.75f, true);
    private final Set<String> persistentPinnedKeys = new LinkedHashSet<>();
    private final Map<String, DecodedImage> preloadedImages = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<Boolean>> inFlightPreloads = new ConcurrentHashMap<>();
    private final ExecutorService preloadExecutor;
    private long evictionCount;
    private long evictedBytes;
    private long maxMemoryBudgetBytes = DEFAULT_MEMORY_BUDGET_BYTES;
    private volatile int maxTextureDimension = Integer.MAX_VALUE;
    private volatile TextureBudgetPolicy textureBudgetPolicy = new TextureBudgetPolicy(Integer.MAX_VALUE);
    private long cacheHitCount = 0L;
    private long cacheMissCount = 0L;
    private Texture.SamplingMode defaultSamplingMode = Texture.SamplingMode.LINEAR;
    private Texture fallbackTexture;

    /**
     * Creates a {@code TextureManager} with an internal default {@link EngineLogger} and no asset root.
     */
    public TextureManager() {
        this(new EngineLogger(), null);
    }

    /**
     * Creates a {@code TextureManager} logging warnings to {@code logger} with no asset root.
     *
     * @param logger structured engine logger (must not be {@code null})
     */
    public TextureManager(EngineLogger logger) {
        this(logger, null);
    }

    /**
     * Creates a {@code TextureManager} with an internal default {@link EngineLogger} and base asset root.
     *
     * @param assetRoot optional root directory used to resolve relative asset paths (may be {@code null})
     */
    public TextureManager(Path assetRoot) {
        this(new EngineLogger(), assetRoot);
    }

    /**
     * Creates a {@code TextureManager} with an explicit {@link EngineLogger} and optional base asset root.
     *
     * @param logger    structured engine logger (must not be {@code null})
     * @param assetRoot optional root directory for resolving relative paths (may be {@code null})
     */
    public TextureManager(EngineLogger logger, Path assetRoot) {
        this.logger = Objects.requireNonNull(logger, "logger must not be null");
        this.assetRoot = assetRoot != null ? assetRoot.toAbsolutePath().normalize() : null;
        int threads = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors()));
        AtomicInteger threadIndex = new AtomicInteger(1);
        ThreadFactory factory = runnable -> {
            Thread t = new Thread(runnable, "kagayaki-tex-preload-" + threadIndex.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
        this.preloadExecutor = Executors.newFixedThreadPool(threads, factory);
    }

    /**
     * Generates a crisp magenta ({@code #FF00FF}) and dark-purple ({@code #1A0A1E}) diagonal-hatched
     * warning frame with a solid 2-pixel magenta border in tightly packed RGBA8 format.
     *
     * <p>All pixels are fully opaque ({@code A = 255}), making the generated buffer valid as both
     * straight and premultiplied RGBA8.</p>
     *
     * @param width  image width in pixels ({@code > 0})
     * @param height image height in pixels ({@code > 0})
     * @return tightly packed top-to-bottom RGBA8 pixel array of length {@code 4 * width * height}
     * @throws IllegalArgumentException if {@code width <= 0} or {@code height <= 0}
     */
    public static byte[] generateMissingAssetRgba(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "Fallback image dimensions must be positive, got " + width + "x" + height
            );
        }
        int totalBytes = Math.multiplyExact(Math.multiplyExact(width, height), 4);
        byte[] rgba = new byte[totalBytes];

        for (int y = 0; y < height; y++) {
            boolean borderY = y < FALLBACK_BORDER_PX || y >= height - FALLBACK_BORDER_PX;
            for (int x = 0; x < width; x++) {
                boolean borderX = x < FALLBACK_BORDER_PX || x >= width - FALLBACK_BORDER_PX;
                boolean magenta = borderX || borderY || (((x + y) / FALLBACK_STRIPE_PX) % 2 != 0);

                int offset = (y * width + x) * 4;
                if (magenta) {
                    rgba[offset] = (byte) 0xFF;
                    rgba[offset + 1] = (byte) 0x00;
                    rgba[offset + 2] = (byte) 0xFF;
                    rgba[offset + 3] = (byte) 0xFF;
                } else {
                    rgba[offset] = (byte) 0x1A;
                    rgba[offset + 1] = (byte) 0x0A;
                    rgba[offset + 2] = (byte) 0x1E;
                    rgba[offset + 3] = (byte) 0xFF;
                }
            }
        }
        return rgba;
    }

    /**
     * Writes straight RGBA8 pixel bytes to a PNG file via {@link STBImageWrite#stbi_write_png},
     * automatically creating missing parent directories.
     *
     * @param destination  target PNG file path (must not be {@code null})
     * @param width        image width in pixels ({@code > 0})
     * @param height       image height in pixels ({@code > 0})
     * @param straightRgba tightly packed top-to-bottom straight RGBA8 bytes ({@code 4 * width * height})
     * @throws IllegalArgumentException if dimensions are non-positive or byte array length mismatches
     * @throws UncheckedIOException     if parent directory creation fails
     * @throws IllegalStateException    if {@code stbi_write_png} fails to encode or write the file
     */
    public static void writePng(Path destination, int width, int height, byte[] straightRgba) {
        Objects.requireNonNull(destination, "destination must not be null");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                    "PNG dimensions must be positive, got " + width + "x" + height
            );
        }
        Objects.requireNonNull(straightRgba, "straightRgba must not be null");
        int expectedBytes = Math.multiplyExact(Math.multiplyExact(width, height), 4);
        if (straightRgba.length != expectedBytes) {
            throw new IllegalArgumentException(
                    "Expected " + expectedBytes + " RGBA bytes for " + width + "x" + height
                            + ", got " + straightRgba.length
            );
        }

        Path absDestination = destination.toAbsolutePath().normalize();
        Path parent = absDestination.getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException ex) {
                throw new UncheckedIOException("Failed to create parent directories for " + absDestination, ex);
            }
        }

        ByteBuffer nativePixels = MemoryUtil.memAlloc(expectedBytes);
        try {
            nativePixels.put(straightRgba).flip();
            boolean written = STBImageWrite.stbi_write_png(
                    absDestination.toString(),
                    width,
                    height,
                    4,
                    nativePixels,
                    width * 4
            );
            if (!written) {
                throw new IllegalStateException("STBImageWrite failed to write PNG: " + absDestination);
            }
        } finally {
            MemoryUtil.memFree(nativePixels);
        }
    }

    /**
     * Decodes an image file (PNG, JPG, BMP, TGA, etc.) on the CPU into straight RGBA8 bytes
     * using {@link STBImage#stbi_load_from_memory}.
     *
     * @param path    source image path (must not be {@code null})
     * @param outSize optional array of length {@code >= 2} receiving {@code [width, height]} (may be {@code null})
     * @return tightly packed top-to-bottom straight RGBA8 byte array
     * @throws IllegalArgumentException if {@code outSize != null && outSize.length < 2}
     * @throws UncheckedIOException     if the file cannot be read
     * @throws IllegalStateException    if the file is empty or cannot be decoded by {@link STBImage}
     */
    public static byte[] readImageFileRgba(Path path, int[] outSize) {
        Objects.requireNonNull(path, "path must not be null");
        if (outSize != null && outSize.length < 2) {
            throw new IllegalArgumentException(
                    "outSize array must have length >= 2, got " + outSize.length
            );
        }

        byte[] fileBytes;
        try {
            fileBytes = Files.readAllBytes(path);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read image file: " + path, ex);
        }

        if (fileBytes.length == 0) {
            throw new IllegalStateException("Image file is empty: " + path);
        }
        return decodeImageBytesRgba(fileBytes, outSize, path.toString());
    }

    /**
     * Decodes in-memory image bytes (PNG, JPEG, BMP, TGA, or lossless WebP) into straight RGBA8.
     *
     * @param fileBytes  encoded image bytes (must not be {@code null} or empty)
     * @param outSize    optional array of length {@code >= 2} receiving {@code [width, height]}
     * @param sourceName logical source name for error diagnostics
     * @return straight RGBA8 pixel bytes
     */
    public static byte[] decodeImageBytesRgba(byte[] fileBytes, int[] outSize, String sourceName) {
        Objects.requireNonNull(fileBytes, "fileBytes must not be null");
        if (outSize != null && outSize.length < 2) {
            throw new IllegalArgumentException("outSize array must have length >= 2, got " + outSize.length);
        }
        if (fileBytes.length == 0) {
            throw new IllegalStateException("Image bytes are empty: " + sourceName);
        }

        if (WebpVp8lDecoder.isWebp(fileBytes)) {
            WebpVp8lDecoder.DecodedRgba decodedWebp = WebpVp8lDecoder.decode(fileBytes);
            if (outSize != null) {
                outSize[0] = decodedWebp.width();
                outSize[1] = decodedWebp.height();
            }
            return decodedWebp.straightRgba();
        }

        ByteBuffer rawFileBuffer = MemoryUtil.memAlloc(fileBytes.length);
        ByteBuffer decoded = null;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            rawFileBuffer.put(fileBytes).flip();
            IntBuffer wBuf = stack.mallocInt(1);
            IntBuffer hBuf = stack.mallocInt(1);
            IntBuffer channelsBuf = stack.mallocInt(1);

            decoded = STBImage.stbi_load_from_memory(
                    rawFileBuffer,
                    wBuf,
                    hBuf,
                    channelsBuf,
                    STBImage.STBI_rgb_alpha
            );
            if (decoded == null) {
                String reason = STBImage.stbi_failure_reason();
                throw new IllegalStateException(
                        "Failed to decode image '" + sourceName + "': "
                                + (reason != null ? reason : "unknown STB error")
                );
            }

            int width = wBuf.get(0);
            int height = hBuf.get(0);
            if (width <= 0 || height <= 0) {
                throw new IllegalStateException(
                        "Decoded invalid image dimensions " + width + "x" + height + " for " + sourceName
                );
            }

            int totalBytes = Math.multiplyExact(Math.multiplyExact(width, height), 4);
            byte[] straightRgba = new byte[totalBytes];
            decoded.get(0, straightRgba);

            if (outSize != null) {
                outSize[0] = width;
                outSize[1] = height;
            }
            return straightRgba;
        } finally {
            if (decoded != null) {
                decoded.clear();
                STBImage.stbi_image_free(decoded);
            }
            MemoryUtil.memFree(rawFileBuffer);
        }
    }

    /**
     * Sets a redirection for resolved asset paths, e.g. the mod overlay ({@code #5844}). Redirected files get their
     * own cache entry, so switching the overlay takes effect on the next load.
     *
     * @param pathOverlay redirection of absolute paths, or {@code null} to remove it
     */
    public void setPathOverlay(UnaryOperator<Path> pathOverlay) {
        this.pathOverlay = pathOverlay != null ? pathOverlay : UnaryOperator.identity();
    }

    /**
     * Löst einen Asset-Pfad inklusive aktivem Pfad-Overlay ({@code #5844}) auf den tatsächlich geladenen Dateipfad auf.
     *
     * @param assetPath relativer oder absoluter Asset-Pfad
     * @return wirksamer normalisierter Dateipfad (Original oder Mod-Überlagerung)
     */
    public Path resolveAssetPath(String assetPath) {
        Objects.requireNonNull(assetPath, "assetPath must not be null");
        return resolvePath(Paths.get(assetPath));
    }

    /**
     * Verwirft zwischengespeicherte Vorladebilder und nicht angepinnte Szenentexturen nach einem Wechsel des
     * Mod-Overlays ({@code #5844}), sodass Änderungen sofort wirken.
     */
    public void invalidateOverlayCache() {
        inFlightPreloads.clear();
        preloadedImages.clear();
        clearTransientSceneTextures();
    }

    /**
     * Attaches an optional {@link ResourceProvider} fallback for loading textures directly
     * from packed {@code .vpak} archives when loose files are absent on disk.
     *
     * @param resourceProvider resource provider instance (may be {@code null})
     */
    public void setResourceProvider(ResourceProvider resourceProvider) {
        this.resourceProvider = resourceProvider;
    }

    /**
     * Liefert, ob das Spielpaket ({@code .vpak} oder JAR) die Datei enthält.
     *
     * @param relativePath Pfad relativ zum Projekt
     * @return {@code true}, wenn ein Paket angebunden ist und die Datei kennt
     */
    public boolean isPackaged(String relativePath) {
        ResourceProvider provider = resourceProvider;
        return provider != null && provider.contains(relativePath);
    }

    /**
     * Loads (or retrieves from cache) a premultiplied OpenGL {@link Texture} from an asset path string.
     *
     * <p>Relative paths are resolved against {@link #getAssetRoot()} when set. Missing, unreadable,
     * or corrupt assets log a structured warning via {@link EngineLogger} and return the cached
     * fallback texture ({@link Texture#isFallback()}{@code == true}).</p>
     *
     * @param assetPath path or asset key relative to {@link #getAssetRoot()} or absolute
     * @return cached or newly uploaded {@link Texture}, or the cached fallback texture on failure
     */
    public Texture loadTexture(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            logger.warn(LOG_CATEGORY, "Requested texture with null or blank asset path; returning fallback texture.");
            return getOrCreateFallbackTexture();
        }
        try {
            return loadTexture(Paths.get(assetPath));
        } catch (InvalidPathException ex) {
            logger.warn(
                    LOG_CATEGORY,
                    "Invalid texture path '" + assetPath + "' (" + ex.getMessage() + "); returning fallback texture."
            );
            return getOrCreateFallbackTexture();
        }
    }

    /**
     * Loads (or retrieves from cache) a premultiplied OpenGL {@link Texture} from a filesystem {@link Path}.
     *
     * <p>Missing, unreadable, or corrupt files log a structured warning via {@link EngineLogger}
     * and return the cached fallback texture ({@link Texture#isFallback()}{@code == true}).</p>
     *
     * @param path filesystem path to the image asset
     * @return cached or newly uploaded {@link Texture}, or the cached fallback texture on failure
     */
    public Texture loadTexture(Path path) {
        if (path == null) {
            logger.warn(LOG_CATEGORY, "Requested texture with null Path; returning fallback texture.");
            return getOrCreateFallbackTexture();
        }

        Path resolved = resolvePath(path);
        String cacheKey = toCanonicalKey(resolved);
        Texture cached = cache.get(cacheKey);
        if (cached != null && !cached.isDisposed()) {
            cacheHitCount++;
            return cached;
        }
        cacheMissCount++;

        DecodedImage preloaded = preloadedImages.remove(cacheKey);
        if (preloaded != null) {
            Texture uploadedPreloaded = upload(
                    preloaded.width(), preloaded.height(), preloaded.straightRgba(), cacheKey
            );
            uploadedPreloaded.setSamplingMode(defaultSamplingMode, true);
            cache.put(cacheKey, uploadedPreloaded);
            evictToBudget();
            return uploadedPreloaded;
        }

        int[] size = new int[2];
        byte[] straightRgba;
        try {
            if (!Files.isRegularFile(resolved) && resourceProvider != null) {
                String relKey = extractRelativeKey(path, resolved);
                if (relKey != null && resourceProvider.contains(relKey)) {
                    byte[] rawBytes = resourceProvider.readBytes(relKey);
                    straightRgba = decodeImageBytesRgba(rawBytes, size, relKey);
                } else {
                    straightRgba = readImageFileRgba(resolved, size);
                }
            } else {
                straightRgba = readImageFileRgba(resolved, size);
            }
        } catch (IOException | RuntimeException ex) {
            logger.warn(
                    LOG_CATEGORY,
                    "Missing or corrupt texture asset '" + resolved + "' (" + ex.getMessage()
                            + "); using fallback texture."
            );
            return getOrCreateFallbackTexture();
        }

        Texture uploaded = upload(size[0], size[1], straightRgba, cacheKey);
        uploaded.setSamplingMode(defaultSamplingMode, true);
        cache.put(cacheKey, uploaded);
        evictToBudget();
        return uploaded;
    }

    /** Lädt Pixel hoch und verkleinert sie vorher auf {@link #setMaxTextureDimension(int)}. */
    private Texture upload(int width, int height, byte[] straightRgba, String cacheKey) {
        DecodedImage sized = downscaleToBudget(cacheKey, width, height, straightRgba);
        Texture texture = Texture.createFromRgba(sized.width(), sized.height(), sized.straightRgba(), false, cacheKey);
        texture.setSourceSize(width, height);
        return texture;
    }

    /**
     * Skaliert Bildpixel anhand der aktiven {@link TextureBudgetPolicy} herunter und protokolliert Verkleinerungen
     * im {@link EngineLogger} sowie in {@link #getDownscaledAssets()} ({@code #5483}).
     *
     * @param cacheKey     Asset-Kennung für das Protokoll
     * @param width        Quellbreite in Pixeln
     * @param height       Quellhöhe in Pixeln
     * @param straightRgba unmultiplizierte RGBA8-Quellpixel
     * @return unveränderte oder heruntergerechnete Bilddaten
     */
    DecodedImage downscaleToBudget(String cacheKey, int width, int height, byte[] straightRgba) {
        TextureBudgetPolicy.Decision plan;
        synchronized (this) {
            plan = textureBudgetPolicy.plan(cacheKey, width, height);
        }
        byte[] pixels = straightRgba;
        int w = width;
        int h = height;
        for (int i = 0; i < plan.mipSkip(); i++) {
            pixels = halve(pixels, w, h);
            w = Math.max(1, w / 2);
            h = Math.max(1, h / 2);
        }
        if (plan.downscaled()) {
            logger.info(LOG_CATEGORY, "Downscaled texture '" + cacheKey + "' from " + width + "x" + height
                    + " to " + w + "x" + h + " (mipSkip=" + plan.mipSkip()
                    + ", limit=" + maxTextureDimension + ").");
        }
        return new DecodedImage(w, h, pixels);
    }

    /** Halbiert ein RGBA-Bild (2×2-Mittel, Farben nach Alpha gewichtet, damit keine dunklen Säume entstehen). */
    static byte[] halve(byte[] rgba, int width, int height) {
        int w = Math.max(1, width / 2);
        int h = Math.max(1, height / 2);
        byte[] out = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int alpha = 0;
                int red = 0;
                int green = 0;
                int blue = 0;
                for (int i = 0; i < 4; i++) {
                    int sx = Math.min(width - 1, x * 2 + (i & 1));
                    int sy = Math.min(height - 1, y * 2 + (i >> 1));
                    int p = (sy * width + sx) * 4;
                    int a = rgba[p + 3] & 0xFF;
                    alpha += a;
                    red += (rgba[p] & 0xFF) * a;
                    green += (rgba[p + 1] & 0xFF) * a;
                    blue += (rgba[p + 2] & 0xFF) * a;
                }
                int o = (y * w + x) * 4;
                if (alpha > 0) {
                    out[o] = (byte) (red / alpha);
                    out[o + 1] = (byte) (green / alpha);
                    out[o + 2] = (byte) (blue / alpha);
                }
                out[o + 3] = (byte) (alpha / 4);
            }
        }
        return out;
    }

    /**
     * Begrenzt die Kantenlänge neu geladener Dateitexturen ({@code #5581}, {@code #5483});
     * die logische Größe bleibt erhalten.
     *
     * @param maxTextureDimension größte Kantenlänge in Pixeln, mindestens {@code 1}
     */
    public synchronized void setMaxTextureDimension(int maxTextureDimension) {
        if (maxTextureDimension < 1) {
            throw new IllegalArgumentException("maxTextureDimension muss >= 1 sein: " + maxTextureDimension);
        }
        this.maxTextureDimension = maxTextureDimension;
        this.textureBudgetPolicy = new TextureBudgetPolicy(maxTextureDimension);
    }

    /**
     * Liefert die aktuelle Obergrenze für Texturkanten in Pixeln ({@code #5483}).
     *
     * @return maximale Kantenlänge in Pixeln
     */
    public int getMaxTextureDimension() {
        return maxTextureDimension;
    }

    /**
     * Liefert alle unter der aktiven Budget-Richtlinie verkleinerten Texturen ({@code #5483}).
     *
     * @return unveränderliche Protokollliste
     */
    public synchronized List<TextureBudgetPolicy.Decision> getDownscaledAssets() {
        return List.copyOf(textureBudgetPolicy.downscaledAssets());
    }

    private String extractRelativeKey(Path originalPath, Path resolvedPath) {
        Path root = assetRoot;
        if (root != null) {
            Path normRoot = root.toAbsolutePath().normalize();
            if (resolvedPath.startsWith(normRoot)) {
                return normRoot.relativize(resolvedPath).toString().replace('\\', '/');
            }
        }
        String raw = originalPath.toString().replace('\\', '/');
        while (raw.startsWith("./")) {
            raw = raw.substring(2);
        }
        while (raw.startsWith("/")) {
            raw = raw.substring(1);
        }
        return raw;
    }

    /**
     * Returns the cached fallback {@link Texture}, creating and uploading it on first demand.
     *
     * @return cached fallback {@link Texture} with {@link Texture#isFallback()}{@code == true}
     */
    public Texture getOrCreateFallbackTexture() {
        if (fallbackTexture == null || fallbackTexture.isDisposed()) {
            byte[] pixels = generateMissingAssetRgba(DEFAULT_FALLBACK_WIDTH, DEFAULT_FALLBACK_HEIGHT);
            fallbackTexture = Texture.createFromRgba(
                    DEFAULT_FALLBACK_WIDTH,
                    DEFAULT_FALLBACK_HEIGHT,
                    pixels,
                    true,
                    FALLBACK_TEXTURE_NAME,
                    true
            );
        }
        return fallbackTexture;
    }

    /**
     * Looks up a previously loaded texture in the cache without loading from disk.
     *
     * @param assetPath asset path string
     * @return cached {@link Texture}, or {@code null} if not cached or invalid path
     */
    public Texture getCached(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            return null;
        }
        try {
            return getCached(Paths.get(assetPath));
        } catch (InvalidPathException ignored) {
            return null;
        }
    }

    /**
     * Looks up a previously loaded texture in the cache without loading from disk.
     *
     * @param path filesystem path
     * @return cached {@link Texture}, or {@code null} if not cached
     */
    public Texture getCached(Path path) {
        if (path == null) {
            return null;
        }
        String key = toCanonicalKey(resolvePath(path));
        Texture tex = cache.get(key);
        return (tex != null && !tex.isDisposed()) ? tex : null;
    }

    /**
     * Returns the number of non-fallback textures currently stored in the cache.
     *
     * @return number of non-fallback textures currently stored in the cache
     */
    public int getCacheSize() {
        return cache.size();
    }

    /**
     * Returns the configured base asset directory for relative path resolution.
     *
     * @return configured base asset directory for relative path resolution, or {@code null}
     */
    public Path getAssetRoot() {
        return assetRoot;
    }

    /**
     * Updates the base asset directory used when resolving relative paths.
     *
     * @param assetRoot root directory, or {@code null} to resolve relative to working directory
     */
    public void setAssetRoot(Path assetRoot) {
        this.assetRoot = assetRoot != null ? assetRoot.toAbsolutePath().normalize() : null;
    }

    /**
     * Returns the logger used for missing or corrupt texture warnings.
     *
     * @return logger used for missing/corrupt texture warnings
     */
    public EngineLogger getLogger() {
        return logger;
    }

    /**
     * Disposes all cached textures (including the cached fallback texture) and clears the cache.
     */
    public void clearCache() {
        for (Texture texture : cache.values()) {
            if (texture != null) {
                texture.dispose();
            }
        }
        cache.clear();
        if (fallbackTexture != null) {
            fallbackTexture.dispose();
            fallbackTexture = null;
        }
    }

    /**
     * Disposes all OpenGL textures managed by this {@code TextureManager} and stops preload worker threads.
     * Safe to call multiple times.
     */
    public void dispose() {
        inFlightPreloads.clear();
        preloadedImages.clear();
        preloadExecutor.shutdownNow();
        clearCache();
    }

    /**
     * Queues an asset path for asynchronous CPU image decoding on a background worker thread.
     *
     * <p>Missing, invalid, or corrupt assets never throw uncaught exceptions; failures log a
     * structured warning and resolve the returned future to {@code false}.</p>
     *
     * @param assetPath relative or absolute asset path string
     * @return future completing with {@code true} if decoded or already cached, {@code false} on error
     */
    public CompletableFuture<Boolean> preloadAsync(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            logger.warn(LOG_CATEGORY, "Ignoring blank preload asset path.");
            return CompletableFuture.completedFuture(Boolean.FALSE);
        }
        try {
            return preloadAsync(Paths.get(assetPath));
        } catch (InvalidPathException ex) {
            logger.warn(LOG_CATEGORY, "Invalid preload asset path '" + assetPath + "': " + ex.getMessage());
            return CompletableFuture.completedFuture(Boolean.FALSE);
        }
    }

    /**
     * Queues a filesystem image path for asynchronous CPU image decoding on a background worker thread.
     *
     * @param path image path to decode into the CPU preload cache
     * @return future completing with {@code true} if decoded or already cached, {@code false} on error
     */
    public CompletableFuture<Boolean> preloadAsync(Path path) {
        if (path == null) {
            logger.warn(LOG_CATEGORY, "Ignoring null preload Path.");
            return CompletableFuture.completedFuture(Boolean.FALSE);
        }
        Path resolved = resolvePath(path);
        String cacheKey = toCanonicalKey(resolved);
        Texture cached = cache.get(cacheKey);
        if ((cached != null && !cached.isDisposed()) || preloadedImages.containsKey(cacheKey)) {
            return CompletableFuture.completedFuture(Boolean.TRUE);
        }
        if (preloadExecutor.isShutdown()) {
            return CompletableFuture.completedFuture(Boolean.FALSE);
        }
        return inFlightPreloads.computeIfAbsent(cacheKey, key -> CompletableFuture.supplyAsync(() -> {
            try {
                int[] dims = new int[2];
                byte[] rgba = readImageFileRgba(resolved, dims);
                preloadedImages.put(key, new DecodedImage(dims[0], dims[1], rgba));
                return Boolean.TRUE;
            } catch (RuntimeException ex) {
                logger.warn(LOG_CATEGORY, "Async preload failed for '" + resolved + "': " + ex.getMessage());
                return Boolean.FALSE;
            } finally {
                inFlightPreloads.remove(key);
            }
        }, preloadExecutor));
    }

    /**
     * Queues multiple image paths concurrently on worker threads and returns a future resolving to
     * the number of successfully decoded images.
     *
     * @param paths collection of image paths to preload
     * @return future completing with count of successfully preloaded images
     */
    public CompletableFuture<Integer> preloadAllAsync(Collection<Path> paths) {
        if (paths == null || paths.isEmpty()) {
            return CompletableFuture.completedFuture(0);
        }
        List<CompletableFuture<Boolean>> futures = new ArrayList<>(paths.size());
        for (Path p : paths) {
            futures.add(preloadAsync(p));
        }
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                .thenApply(ignored -> {
                    int okCount = 0;
                    for (CompletableFuture<Boolean> f : futures) {
                        if (Boolean.TRUE.equals(f.join())) {
                            okCount++;
                        }
                    }
                    return okCount;
                });
    }

    /**
     * Returns whether an asset path currently has a CPU-decoded image ready in the preload cache.
     *
     * @param assetPath asset path string
     * @return {@code true} if decoded in the CPU preload cache
     */
    public boolean isPreloaded(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            return false;
        }
        try {
            return isPreloaded(Paths.get(assetPath));
        } catch (InvalidPathException ignored) {
            return false;
        }
    }

    /**
     * Returns whether {@code path} currently has a CPU-decoded image ready in the preload cache.
     *
     * @param path image path
     * @return {@code true} if decoded in the CPU preload cache
     */
    public boolean isPreloaded(Path path) {
        if (path == null) {
            return false;
        }
        String key = toCanonicalKey(resolvePath(path));
        return preloadedImages.containsKey(key);
    }

    /**
     * Returns the number of CPU-decoded images waiting in the preload cache.
     *
     * @return number of preloaded CPU images
     */
    public int getPreloadedCount() {
        return preloadedImages.size();
    }

    /**
     * Uploads up to {@link Integer#MAX_VALUE} CPU-preloaded images to OpenGL on the active render thread
     * and caches the resulting GPU {@link Texture} handles.
     *
     * @return number of newly uploaded OpenGL textures
     */
    public int uploadPreloadedTextures() {
        return uploadPreloadedTextures(Integer.MAX_VALUE);
    }

    /**
     * Uploads at most {@code maxUploadsPerFrame} CPU-preloaded images to OpenGL on the active render thread,
     * keeping per-frame upload stalls bounded during fast gallery/CG scrolling.
     *
     * @param maxUploadsPerFrame maximum textures to upload in this call ({@code >= 0})
     * @return number of newly uploaded OpenGL textures
     */
    public int uploadPreloadedTextures(int maxUploadsPerFrame) {
        if (preloadedImages.isEmpty() || maxUploadsPerFrame <= 0) {
            return 0;
        }
        int uploaded = 0;
        List<String> keys = new ArrayList<>(preloadedImages.keySet());
        for (String key : keys) {
            if (uploaded >= maxUploadsPerFrame) {
                break;
            }
            DecodedImage img = preloadedImages.remove(key);
            if (img == null) {
                continue;
            }
            Texture existing = cache.get(key);
            if (existing != null && !existing.isDisposed()) {
                continue;
            }
            Texture tex = upload(img.width(), img.height(), img.straightRgba(), key);
            tex.setSamplingMode(defaultSamplingMode, true);
            cache.put(key, tex);
            evictToBudget();
            uploaded++;
        }
        return uploaded;
    }

    /**
     * Sets the maximum LRU VRAM memory budget in bytes ({@code <= 0} disables automatic eviction).
     * Immediately evicts least-recently-used unpinned entries if current usage exceeds the budget.
     *
     * @param maxMemoryBudgetBytes target memory ceiling in bytes
     */
    public void setMaxMemoryBudgetBytes(long maxMemoryBudgetBytes) {
        this.maxMemoryBudgetBytes = Math.max(0L, maxMemoryBudgetBytes);
        evictToBudget();
    }

    /**
     * Returns the configured LRU VRAM memory budget in bytes.
     *
     * @return memory budget in bytes ({@code 0} means unbounded)
     */
    public long getMaxMemoryBudgetBytes() {
        return maxMemoryBudgetBytes;
    }

    /**
     * Computes total estimated RGBA8 VRAM footprint across all live cached textures.
     *
     * @return estimated bytes held in texture cache
     */
    public long getCurrentMemoryBytes() {
        long sum = 0L;
        for (Texture tex : cache.values()) {
            if (tex != null && !tex.isDisposed()) {
                sum += tex.getEstimatedMemoryBytes();
            }
        }
        return sum;
    }

    /**
     * Pins an asset key in the unified persistent texture registry so scene transitions and LRU
     * eviction never unload shared UI frames or recurring character base textures.
     *
     * @param assetPath asset path or canonical cache key
     */
    public void pinPersistent(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            return;
        }
        persistentPinnedKeys.add(canonicalKeyForLookup(assetPath));
    }

    /**
     * Unpins a previously pinned persistent texture key.
     *
     * @param assetPath asset path or canonical cache key
     */
    public void unpinPersistent(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            return;
        }
        persistentPinnedKeys.remove(canonicalKeyForLookup(assetPath));
    }

    /**
     * Returns whether an asset key is pinned in the persistent registry or present live in the cache.
     *
     * @param assetPath asset path
     * @return {@code true} if pinned persistently
     */
    public boolean isPersistentPinned(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            return false;
        }
        return persistentPinnedKeys.contains(canonicalKeyForLookup(assetPath));
    }

    /**
     * Registers or updates a texture directly under {@code cacheKey} (useful for testing or shared runtime atlases)
     * and enforces the LRU memory budget.
     *
     * @param cacheKey unique lookup key
     * @param texture  texture handle
     */
    public void putCachedTexture(String cacheKey, Texture texture) {
        Objects.requireNonNull(cacheKey, "cacheKey must not be null");
        Objects.requireNonNull(texture, "texture must not be null");
        String resolvedKey = canonicalKeyForLookup(cacheKey);
        cache.put(resolvedKey, texture);
        evictToBudget();
    }

    /**
     * Evicts non-pinned scene textures while preserving persistent pinned textures on scene changes.
     *
     * @return number of evicted textures
     */
    public int clearTransientSceneTextures() {
        int removed = 0;
        Iterator<Map.Entry<String, Texture>> it = cache.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Texture> entry = it.next();
            if (!persistentPinnedKeys.contains(entry.getKey())) {
                Texture tex = entry.getValue();
                if (tex != null && !tex.isDisposed()) {
                    tex.dispose();
                }
                it.remove();
                removed++;
            }
        }
        return removed;
    }

    /**
     * Evicts least-recently-used unpinned textures until total cache bytes fit within {@link #maxMemoryBudgetBytes}.
     *
     * @return number of evicted entries
     */
    public int evictToBudget() {
        if (maxMemoryBudgetBytes <= 0L) {
            return 0;
        }
        long current = getCurrentMemoryBytes();
        int evicted = 0;
        Iterator<Map.Entry<String, Texture>> it = cache.entrySet().iterator();
        while (current > maxMemoryBudgetBytes && it.hasNext()) {
            Map.Entry<String, Texture> oldest = it.next();
            if (persistentPinnedKeys.contains(oldest.getKey())) {
                continue;
            }
            Texture tex = oldest.getValue();
            if (tex != null) {
                current -= tex.getEstimatedMemoryBytes();
                evictedBytes += tex.getEstimatedMemoryBytes();
                if (!tex.isDisposed()) {
                    tex.dispose();
                }
            }
            it.remove();
            evicted++;
            evictionCount++;
        }
        return evicted;
    }

    /**
     * Zurzeit auf der Grafikkarte liegende Texturen ({@code #1993}).
     *
     * @return Schlüssel zu Textur
     */
    public Map<String, Texture> cachedTextures() {
        return new java.util.LinkedHashMap<>(cache);
    }

    /**
     * Seit dem Start wegen des Budgets verdrängte Texturen ({@code #1993}).
     *
     * @return Anzahl
     */
    public long getEvictionCount() {
        return evictionCount;
    }

    /**
     * Speicher der verdrängten Texturen ({@code #1993}).
     *
     * @return Bytes
     */
    public long getEvictedBytes() {
        return evictedBytes;
    }

    /**
     * Returns whether an asset currently resolves as an active cache hit (or pinned lookup).
     *
     * @param assetPath asset path string
     * @return {@code true} if present and non-disposed in cache
     */
    public boolean isCacheHit(String assetPath) {
        if (assetPath == null || assetPath.isBlank()) {
            return false;
        }
        String key = canonicalKeyForLookup(assetPath);
        Texture direct = cache.get(key);
        if (direct != null && !direct.isDisposed()) {
            cacheHitCount++;
            return true;
        }
        return getCached(assetPath) != null;
    }

    /**
     * Sets the default {@link Texture.SamplingMode} applied to newly loaded textures.
     *
     * @param samplingMode sampling mode (must not be {@code null})
     */
    public void setDefaultSamplingMode(Texture.SamplingMode samplingMode) {
        this.defaultSamplingMode = Objects.requireNonNull(samplingMode, "samplingMode must not be null");
    }

    /**
     * Returns the default {@link Texture.SamplingMode}.
     *
     * @return default {@link Texture.SamplingMode}
     */
    public Texture.SamplingMode getDefaultSamplingMode() {
        return defaultSamplingMode;
    }

    /**
     * Returns total texture cache hits recorded.
     *
     * @return cache hit count
     */
    public long getCacheHitCount() {
        return cacheHitCount;
    }

    /**
     * Returns total texture cache misses recorded.
     *
     * @return cache miss count
     */
    public long getCacheMissCount() {
        return cacheMissCount;
    }

    private String canonicalKeyForLookup(String assetPath) {
        try {
            return toCanonicalKey(resolvePath(Paths.get(assetPath)));
        } catch (InvalidPathException ignored) {
            return assetPath;
        }
    }

    private Path resolvePath(Path path) {
        Path resolved = !path.isAbsolute() && assetRoot != null
                ? assetRoot.resolve(path).toAbsolutePath().normalize()
                : path.toAbsolutePath().normalize();
        return pathOverlay.apply(resolved);
    }

    private static String toCanonicalKey(Path normalizedAbsolutePath) {
        try {
            return normalizedAbsolutePath.toRealPath().toString();
        } catch (IOException ignored) {
            return normalizedAbsolutePath.toString();
        }
    }
}
