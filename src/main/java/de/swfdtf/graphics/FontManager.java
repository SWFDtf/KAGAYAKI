package de.swfdtf.graphics;

import de.swfdtf.core.ResourceProvider;
import de.swfdtf.core.SystemGlyphSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Central font registry and {@link FontAtlas} cache for KAGAYAKI.
 *
 * <p>Manages default, asset, in-memory, and optional system-discovered TrueType/OpenType fonts
 * keyed by {@code (fontKey, pixelSize)}, always falling back cleanly to
 * {@link FontAtlas#createBuiltinFallback(float, boolean)} when no font file is present.
 * Exposes global accessibility controls for dyslexia-friendly typography and text scaling.</p>
 */
public final class FontManager implements AutoCloseable {

    private FontPack fontPack;
    private boolean fontPackRead;
    private static final String BUILTIN_KEY = "__builtin_fallback__";
    private static final float MIN_TEXT_SCALE = 0.5f;
    private static final float MAX_TEXT_SCALE = 3.0f;

    private static final List<String> STANDARD_SYSTEM_FONT_CANDIDATES = List.of(
            "/System/Library/Fonts/Supplemental/Arial.ttf",
            "/System/Library/Fonts/Supplemental/Verdana.ttf",
            "/System/Library/Fonts/Helvetica.ttc",
            "/Library/Fonts/Arial.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
            "/usr/share/fonts/TTF/DejaVuSans.ttf",
            "C:/Windows/Fonts/segoeui.ttf",
            "C:/Windows/Fonts/arial.ttf"
    );

    private static final List<String> DYSLEXIA_SYSTEM_FONT_CANDIDATES = List.of(
            "/Library/Fonts/OpenDyslexic-Regular.otf",
            "/Library/Fonts/OpenDyslexic-Regular.ttf",
            "/usr/share/fonts/opentype/opendyslexic/OpenDyslexic-Regular.otf",
            "/usr/share/fonts/truetype/opendyslexic/OpenDyslexic-Regular.ttf",
            "/System/Library/Fonts/Supplemental/Verdana.ttf",
            "/System/Library/Fonts/Supplemental/Comic Sans MS.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
            "C:/Windows/Fonts/verdana.ttf",
            "C:/Windows/Fonts/comic.ttf"
    );

    private record AtlasKey(String fontKey, int pixelSize) {
    }

    private static final AtomicInteger ATLAS_GENERATION = new AtomicInteger();

    private final Map<String, byte[]> registeredFontBytes = new HashMap<>();
    private final Map<AtlasKey, FontAtlas> atlasCache = new HashMap<>();
    private final List<String> fallbackFontChain = new ArrayList<>();
    private final Map<String, List<String>> opticalFamilies = new HashMap<>();

    private Path assetRoot;
    private ResourceProvider resourceProvider;
    private String defaultFontPath;
    private String dyslexiaFontPath;
    private boolean systemFontFallbackEnabled;
    private boolean dyslexiaFriendlyMode = false;
    private float globalTextScale = 1.0f;
    private float deviceTextScale = 1.0f;
    private float localeTextScale = 1.0f;
    private float minimumFontSize = 6.0f;
    private boolean disposed = false;
    private float letterSpacing = 1.5f;
    private float wordSpacing = 0.0f;
    private float minimumLineHeight = 0.0f;

    /**
     * Creates a {@code FontManager} using the built-in CPU bitmap fallback unless custom fonts
     * are registered or a default font path is configured.
     */
    public FontManager() {
        this(null, false);
    }

    /**
     * Creates a {@code FontManager} rooted at an optional project/assets directory.
     *
     * @param assetRoot                 optional root path for resolving relative font paths (may be {@code null})
     * @param systemFontFallbackEnabled whether missing fonts may fall back to OS system font discovery
     */
    public FontManager(Path assetRoot, boolean systemFontFallbackEnabled) {
        this.assetRoot = assetRoot;
        this.systemFontFallbackEnabled = systemFontFallbackEnabled;
    }

    /**
     * Bindet das Spielpaket an: Fehlt eine Schrift als lose Datei, wird sie von dort gelesen.
     *
     * @param resourceProvider Paketinhalt ({@code .vpak} oder JAR), {@code null} ohne Paket
     * @return {@code this} for fluent chaining
     */
    public FontManager setResourceProvider(ResourceProvider resourceProvider) {
        this.resourceProvider = resourceProvider;
        return this;
    }

    /**
     * Probes common OS font locations and returns the first readable TrueType/OpenType font file.
     *
     * @param dyslexiaFriendly when {@code true}, prioritizes OpenDyslexic / Verdana / high-legibility faces
     * @return first discovered font {@link Path}, or empty if none exist
     */
    public static Optional<Path> discoverSystemFontPath(boolean dyslexiaFriendly) {
        List<String> candidates = new ArrayList<>();
        if (dyslexiaFriendly) {
            candidates.addAll(DYSLEXIA_SYSTEM_FONT_CANDIDATES);
        }
        candidates.addAll(STANDARD_SYSTEM_FONT_CANDIDATES);
        for (String candidate : candidates) {
            Path p = Path.of(candidate);
            if (Files.isRegularFile(p) && Files.isReadable(p)) {
                return Optional.of(p);
            }
        }
        return Optional.empty();
    }

    /**
     * Registers an in-memory {@code .ttf}/{@code .otf} byte array under {@code fontKey}.
     *
     * @param fontKey   logical font path or identifier
     * @param fontBytes raw TrueType/OpenType bytes
     * @return {@code this} for fluent chaining
     */
    public FontManager registerFont(String fontKey, byte[] fontBytes) {
        checkNotDisposed();
        Objects.requireNonNull(fontKey, "fontKey must not be null");
        Objects.requireNonNull(fontBytes, "fontBytes must not be null");
        if (fontKey.isBlank()) {
            throw new IllegalArgumentException("fontKey must not be blank");
        }
        if (fontBytes.length == 0) {
            throw new IllegalArgumentException("fontBytes must not be empty");
        }
        String normalized = normalizeFontKey(fontKey);
        registeredFontBytes.put(normalized, fontBytes.clone());
        evictAtlasesForKey(normalized);
        return this;
    }

    /**
     * Loads and registers a {@code .ttf}/{@code .otf} file from disk under {@code fontKey}.
     *
     * @param fontKey  logical font path or identifier
     * @param filePath disk path to font file
     * @return {@code this} for fluent chaining
     * @throws IOException if the file cannot be read
     */
    public FontManager registerFont(String fontKey, Path filePath) throws IOException {
        Objects.requireNonNull(filePath, "filePath must not be null");
        return registerFont(fontKey, Files.readAllBytes(filePath));
    }

    /**
     * Sets the base directory used to resolve relative font paths.
     *
     * @param assetRoot project or assets directory (may be {@code null})
     * @return {@code this} for fluent chaining
     */
    public FontManager setAssetRoot(Path assetRoot) {
        this.assetRoot = assetRoot;
        return this;
    }

    /**
     * Returns the configured asset root directory.
     *
     * @return configured asset root directory, or {@code null}
     */
    public Path getAssetRoot() {
        return assetRoot;
    }

    /**
     * Sets the default font path used when no {@code {font=...}} tag is active.
     *
     * @param defaultFontPath font path or registered key (may be {@code null} for built-in fallback)
     * @return {@code this} for fluent chaining
     */
    public FontManager setDefaultFontPath(String defaultFontPath) {
        this.defaultFontPath = (defaultFontPath == null || defaultFontPath.isBlank())
                ? null
                : normalizeFontKey(defaultFontPath);
        return this;
    }

    /**
     * Returns the configured default font path.
     *
     * @return configured default font path, or {@code null}
     */
    public String getDefaultFontPath() {
        return defaultFontPath;
    }

    /**
     * Sets a dedicated font path used when {@link #isDyslexiaFriendlyMode()} is enabled.
     *
     * @param dyslexiaFontPath font path or registered key (may be {@code null})
     * @return {@code this} for fluent chaining
     */
    public FontManager setDyslexiaFontPath(String dyslexiaFontPath) {
        this.dyslexiaFontPath = (dyslexiaFontPath == null || dyslexiaFontPath.isBlank())
                ? null
                : normalizeFontKey(dyslexiaFontPath);
        return this;
    }

    /**
     * Returns the configured dyslexia-friendly font path.
     *
     * @return configured dyslexia-friendly font path, or {@code null}
     */
    public String getDyslexiaFontPath() {
        return dyslexiaFontPath;
    }

    /**
     * Enables or disables automatic OS system font discovery as a fallback when no explicit
     * font file is found.
     *
     * @param enabled {@code true} to allow system font fallback
     * @return {@code this} for fluent chaining
     */
    public FontManager setSystemFontFallbackEnabled(boolean enabled) {
        this.systemFontFallbackEnabled = enabled;
        return this;
    }

    /**
     * Returns whether OS system font fallback is enabled.
     *
     * @return {@code true} if OS system font fallback is enabled
     */
    public boolean isSystemFontFallbackEnabled() {
        return systemFontFallbackEnabled;
    }

    /**
     * Enables or disables accessibility dyslexia-friendly typography mode (prefers high-legibility
     * fonts when available and adds extra inter-character tracking / line spacing in layouts).
     *
     * @param dyslexiaFriendlyMode {@code true} to enable dyslexia-friendly mode
     * @return {@code this} for fluent chaining
     */
    public FontManager setDyslexiaFriendlyMode(boolean dyslexiaFriendlyMode) {
        this.dyslexiaFriendlyMode = dyslexiaFriendlyMode;
        return this;
    }

    /**
     * Returns whether dyslexia-friendly typography mode is active.
     *
     * @return {@code true} if dyslexia-friendly typography mode is active
     */
    public boolean isDyslexiaFriendlyMode() {
        return dyslexiaFriendlyMode;
    }

    /**
     * Sets the global accessibility text scale multiplier (clamped to {@code [0.5, 3.0]}).
     *
     * @param globalTextScale scale multiplier ({@code > 0}, finite)
     * @return {@code this} for fluent chaining
     * @throws IllegalArgumentException if {@code globalTextScale} is not finite or {@code <= 0}
     */
    public FontManager setGlobalTextScale(float globalTextScale) {
        if (!Float.isFinite(globalTextScale) || globalTextScale <= 0.0f) {
            throw new IllegalArgumentException("globalTextScale must be finite and > 0, got " + globalTextScale);
        }
        // Raster in 5-%-Schritten: ein gezogener Regler backt sonst für jeden Zwischenwert neue Atlanten.
        float scale = Math.clamp(Math.round(globalTextScale * 20.0f) / 20.0f, MIN_TEXT_SCALE, MAX_TEXT_SCALE);
        if (scale != this.globalTextScale) {
            this.globalTextScale = scale;
            // Atlanten der alten Größe freigeben; gemerkte Layouts verfallen über atlasGeneration().
            atlasCache.values().forEach(FontAtlas::dispose);
            atlasCache.clear();
            ATLAS_GENERATION.incrementAndGet();
        }
        return this;
    }

    /**
     * Zurzeit gebackene Glyphen-Atlanten, benannt nach Schrift und Größe ({@code #1993}).
     *
     * @return Name zu Atlas
     */
    public Map<String, FontAtlas> cachedAtlases() {
        Map<String, FontAtlas> result = new java.util.TreeMap<>();
        atlasCache.forEach((key, atlas) -> result.put(key.toString(), atlas));
        return result;
    }

    /**
     * Zähler, der steigt, sobald Atlanten verworfen werden. Wer ein Layout aufbewahrt, baut es dann neu.
     *
     * @return aktueller Stand
     */
    public static int atlasGeneration() {
        return ATLAS_GENERATION.get();
    }

    /**
     * Returns the active global text scale multiplier.
     *
     * @return active global text scale multiplier (default {@code 1.0f})
     */
    public float getGlobalTextScale() {
        return globalTextScale;
    }

    /**
     * Setzt den Schriftfaktor der Sprache ({@code #1980}).
     *
     * @param factor Faktor ({@code > 0})
     */
    public void setLocaleTextScale(float factor) {
        if (!Float.isFinite(factor) || factor <= 0.0f) {
            throw new IllegalArgumentException("factor must be finite and > 0, got " + factor);
        }
        if (factor != localeTextScale) {
            localeTextScale = factor;
            atlasCache.values().forEach(FontAtlas::dispose);
            atlasCache.clear();
            ATLAS_GENERATION.incrementAndGet();
        }
    }

    /**
     * Setzt den gerätebedingten Schriftfaktor ({@code #5553}); er wirkt zusätzlich zur Spielereinstellung.
     *
     * @param deviceTextScale Faktor größer 0
     */
    public void setDeviceTextScale(float deviceTextScale) {
        if (!Float.isFinite(deviceTextScale) || deviceTextScale <= 0.0f) {
            throw new IllegalArgumentException("deviceTextScale must be finite and > 0, got " + deviceTextScale);
        }
        this.deviceTextScale = deviceTextScale;
    }

    /**
     * Legt die kleinste Schriftgröße in logischen Pixeln fest, etwa für Handhelds ({@code #1958}).
     *
     * @param sizePx Mindestgröße; unter 6 gilt 6
     * @return {@code this}
     */
    public FontManager setMinimumFontSize(float sizePx) {
        float value = Float.isFinite(sizePx) ? Math.max(6.0f, sizePx) : 6.0f;
        if (value != minimumFontSize) {
            minimumFontSize = value;
            ATLAS_GENERATION.incrementAndGet();
        }
        return this;
    }

    /**
     * Computes an accessibility-scaled pixel font size using {@link #getGlobalTextScale()}.
     *
     * @param requestedSizePx requested pixel font size
     * @return scaled pixel size clamped to at least {@code 6.0f}
     */
    public float scaleFontSize(float requestedSizePx) {
        return Math.max(minimumFontSize, requestedSizePx * globalTextScale * deviceTextScale * localeTextScale);
    }

    /**
     * Returns extra per-character kerning added by accessibility settings.
     *
     * @return {@code 1.5f} when {@link #isDyslexiaFriendlyMode()} is active, otherwise {@code 0.0f}
     */
    public float getAccessibilityExtraKerning() {
        return dyslexiaFriendlyMode ? letterSpacing : 0.0f;
    }

    private boolean koreanKeepAll;
    private boolean looseKinsoku;

    /**
     * Umbruchregeln aus dem Projekt ({@code #2662}, {@code #2707}).
     *
     * @param keepAll Koreanisch nur an Leerzeichen trennen ({@code ko.wordBreak=keep-all})
     * @param loose kleine Kana und {@code ー} dürfen eine Zeile beginnen ({@code kinsoku=loose})
     * @return diese Instanz
     */
    public FontManager setLineBreakRules(boolean keepAll, boolean loose) {
        this.koreanKeepAll = keepAll;
        this.looseKinsoku = loose;
        return this;
    }

    /** Koreanischer Umbruch nur an Leerzeichen.
     * @return {@code true}, wenn Koreanisch nur an Leerzeichen getrennt wird */
    public boolean isKoreanKeepAll() {
        return koreanKeepAll;
    }

    private ScriptTypographyProfile scriptProfile = ScriptTypographyProfile.NONE;

    /** Setzt Zeilenhöhe und Laufweite je Schriftsystem.
     * @param profile Profil ({@code #2759}) */
    public void setScriptTypographyProfile(ScriptTypographyProfile profile) {
        this.scriptProfile = java.util.Objects.requireNonNull(profile, "profile");
    }

    /** Zeilenhöhe und Laufweite je Schriftsystem.
     * @return Profil */
    public ScriptTypographyProfile getScriptTypographyProfile() {
        return scriptProfile;
    }

    private boolean optimalWrap;
    private boolean justifyText;

    /**
     * Absatzsatz für danach gesetzte Layouts ({@code #2654}, {@code #2665}).
     *
     * @param optimal Umbruch mit gleichmäßigen Zeilen statt Wort für Wort
     * @param justify Blocksatz mit Wortabständen zwischen 0,75 und 1,8 Leerzeichen, schließt {@code optimal} ein
     */
    public void setParagraphLayout(boolean optimal, boolean justify) {
        this.optimalWrap = optimal || justify;
        this.justifyText = justify;
    }

    boolean isOptimalWrap() {
        return optimalWrap;
    }

    boolean isJustifyText() {
        return justifyText;
    }

    private boolean bionicReading;

    /** Schaltet fette Wortanfänge als Lesehilfe ({@code #2773}).
     * @param enabled {@code true} zum Einschalten */
    public void setBionicReading(boolean enabled) {
        this.bionicReading = enabled;
    }

    /** Fette Wortanfänge.
     * @return {@code true}, wenn eingeschaltet */
    public boolean isBionicReading() {
        return bionicReading;
    }

    private boolean opticalMarginAlignment;

    /** Schaltet hängende Interpunktion.
     * @param enabled Satzzeichen am Zeilenende dürfen über den Rand ragen ({@code #2653}) */
    public void setOpticalMarginAlignment(boolean enabled) {
        this.opticalMarginAlignment = enabled;
    }

    /** Hängende Interpunktion.
     * @return {@code true} bei hängender Interpunktion */
    public boolean isOpticalMarginAlignment() {
        return opticalMarginAlignment;
    }

    /** Lockere Regeln für kleine Kana.
     * @return {@code true} im lockeren Kinsoku-Modus */
    public boolean isLooseKinsoku() {
        return looseKinsoku;
    }

    /**
     * Legt Zeichenabstand, zusätzlichen Wortabstand und Mindestzeilenhöhe des Lesbarkeitsmodus fest
     * ({@code #1835}). Wirkt nur bei {@link #isDyslexiaFriendlyMode()}.
     *
     * @param newLetterSpacing Pixel zwischen Zeichen
     * @param newWordSpacing   zusätzliche Pixel je Leerzeichen
     * @param newLineHeight    Mindest-Zeilenfaktor ({@code 0} = keiner)
     * @return {@code this}
     */
    public FontManager setReadingTypography(float newLetterSpacing, float newWordSpacing, float newLineHeight) {
        this.letterSpacing = newLetterSpacing;
        this.wordSpacing = newWordSpacing;
        this.minimumLineHeight = newLineHeight;
        return this;
    }

    /**
     * Zusätzlicher Wortabstand.
     *
     * @return Pixel, außerhalb des Lesbarkeitsmodus {@code 0}
     */
    public float getAccessibilityWordSpacing() {
        return dyslexiaFriendlyMode ? wordSpacing : 0.0f;
    }

    /**
     * Mindest-Zeilenfaktor.
     *
     * @return Faktor, außerhalb des Lesbarkeitsmodus {@code 0}
     */
    public float getAccessibilityMinimumLineHeight() {
        return dyslexiaFriendlyMode ? minimumLineHeight : 0.0f;
    }

    /**
     * Returns the accessibility line spacing multiplier.
     *
     * @return {@code 1.25f} when {@link #isDyslexiaFriendlyMode()} is active, otherwise {@code 1.0f}
     */
    public float getAccessibilityLineSpacingMultiplier() {
        return dyslexiaFriendlyMode ? 1.25f : 1.0f;
    }

    /**
     * Retrieves or bakes a cached {@link FontAtlas} for the given font path and pixel size.
     *
     * <p>If {@code fontPath} is {@code null} or blank, the configured default (or dyslexia font when
     * active) is resolved, falling back cleanly to {@link FontAtlas#createBuiltinFallback(float, boolean)}
     * if no font asset is available.</p>
     *
     * @param fontPath optional font path/key ({@code null} selects default font)
     * @param sizePx   requested pixel height
     * @param uploadGl whether to ensure the returned atlas is uploaded to OpenGL
     * @return non-null cached {@link FontAtlas}
     */
    public FontAtlas getAtlas(String fontPath, float sizePx, boolean uploadGl) {
        checkNotDisposed();
        if (!Float.isFinite(sizePx) || sizePx <= 0.0f) {
            throw new IllegalArgumentException("sizePx must be finite and > 0, got " + sizePx);
        }
        int quantizedPx = Math.max(6, Math.round(sizePx));
        String effectiveKey = opticalCut(resolveEffectiveFontKey(fontPath), quantizedPx);
        AtlasKey cacheKey = new AtlasKey(effectiveKey, quantizedPx);

        FontAtlas cached = atlasCache.get(cacheKey);
        if (cached != null && !cached.isDisposed()) {
            if (uploadGl && cached.getGlTextureId() == 0) {
                cached.uploadToOpenGl();
            }
            return cached;
        }

        FontAtlas created = createAtlasForKey(effectiveKey, quantizedPx, uploadGl);
        atlasCache.put(cacheKey, created);
        return created;
    }

    /**
     * Familie mit optischen Schnitten ({@code #2664}): Wird {@code family} verlangt, wählt die Pixelgröße den
     * Schnitt. Bis 13 px gilt {@code caption}, ab 36 px {@code display}, dazwischen {@code text}.
     *
     * @param family  Name, unter dem Skripte die Schrift verlangen
     * @param caption Schnitt für kleine Größen
     * @param text    Schnitt für Fließtext
     * @param display Schnitt für Titel
     * @return {@code this} for fluent chaining
     */
    public FontManager registerOpticalFamily(String family, String caption, String text, String display) {
        opticalFamilies.put(normalizeFontKey(family),
                List.of(normalizeFontKey(caption), normalizeFontKey(text), normalizeFontKey(display)));
        return this;
    }

    String opticalCut(String key, int sizePx) {
        List<String> cuts = opticalFamilies.get(key);
        if (cuts == null) {
            return key;
        }
        return cuts.get(sizePx <= 13 ? 0 : sizePx >= 36 ? 2 : 1);
    }

    /**
     * Appends a secondary fallback font path/key (e.g. {@code NotoSansCJK} or an Emoji font) to the
     * glyph fallback chain consulted when the primary font lacks a codepoint.
     *
     * @param fontKey font key or path (non-blank)
     * @return {@code this} for fluent chaining
     */
    public FontManager addFallbackFont(String fontKey) {
        if (fontKey != null && !fontKey.isBlank()) {
            String normalized = normalizeFontKey(fontKey);
            if (!fallbackFontChain.contains(normalized)) {
                fallbackFontChain.add(normalized);
            }
        }
        return this;
    }

    /**
     * Returns an unmodifiable view of configured secondary fallback font keys in priority order.
     *
     * @return ordered fallback font keys
     */
    public List<String> getFallbackFontChain() {
        return List.copyOf(fallbackFontChain);
    }

    /**
     * Clears the secondary fallback font chain.
     */
    public void clearFallbackFonts() {
        fallbackFontChain.clear();
    }

    /**
     * Resolves the first {@link FontAtlas} (primary font, then configured fallback chain) containing a real
     * glyph for {@code codepoint}, avoiding replacement tofu boxes ({@code U+25A1}) when a fallback font covers
     * CJK, symbol, or Emoji codepoints.
     *
     * @param primaryFontKey optional primary font key
     * @param sizePx         target pixel height
     * @param codepoint      Unicode codepoint
     * @param uploadGl       whether to ensure GL texture upload
     * @return primary or fallback {@link FontAtlas}
     */
    public FontAtlas resolveAtlasForCodepoint(String primaryFontKey, float sizePx, int codepoint, boolean uploadGl) {
        FontAtlas primary = getAtlas(primaryFontKey, sizePx, uploadGl);
        if (codepoint < 0x80 || primary.supportsCodepoint(codepoint)) {
            return primary;
        }
        for (String fallbackKey : fallbackFontChain) {
            FontAtlas candidate = getAtlas(fallbackKey, sizePx, uploadGl);
            if (candidate.supportsCodepoint(codepoint)) {
                return candidate;
            }
        }
        if (systemFontFallbackEnabled) {
            Optional<Path> systemFont = SystemGlyphSource.installed().flatMap(source -> source.fontFor(codepoint));
            if (systemFont.isPresent()) {
                FontAtlas candidate = getAtlas(systemFont.get().toString(), sizePx, uploadGl);
                if (candidate.supportsCodepoint(codepoint)) {
                    return candidate;
                }
            }
        }
        return primary;
    }

    /**
     * Disposes all cached {@link FontAtlas} instances and clears font caches.
     */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        for (FontAtlas atlas : atlasCache.values()) {
            if (!atlas.isDisposed()) {
                atlas.dispose();
            }
        }
        atlasCache.clear();
        registeredFontBytes.clear();
    }

    /**
     * Alias for {@link #dispose()} supporting try-with-resources.
     */
    @Override
    public void close() {
        dispose();
    }

    /**
     * Returns whether this font manager has been disposed.
     *
     * @return {@code true} if {@link #dispose()} has been called
     */
    public boolean isDisposed() {
        return disposed;
    }

    /**
     * Returns the number of cached {@link FontAtlas} entries.
     *
     * @return number of cached {@link FontAtlas} entries currently held
     */
    public int getCachedAtlasCount() {
        return atlasCache.size();
    }

    private String resolveEffectiveFontKey(String requestedPath) {
        if (requestedPath != null && !requestedPath.isBlank()) {
            return normalizeFontKey(requestedPath);
        }
        if (dyslexiaFriendlyMode && dyslexiaFontPath != null) {
            return dyslexiaFontPath;
        }
        if (defaultFontPath != null) {
            return defaultFontPath;
        }
        if (systemFontFallbackEnabled) {
            Optional<Path> systemFont = discoverSystemFontPath(dyslexiaFriendlyMode);
            if (systemFont.isPresent()) {
                return normalizeFontKey(systemFont.get().toString());
            }
        }
        return BUILTIN_KEY;
    }

    private FontAtlas createAtlasForKey(String fontKey, int sizePx, boolean uploadGl) {
        if (!BUILTIN_KEY.equals(fontKey)) {
            byte[] bytes = loadFontBytes(fontKey);
            if (bytes != null && bytes.length > 0) {
                FontAtlas baked = fontPack() == null ? null : fontPack().atlas(fontKey, sizePx, bytes);
                if (baked != null) {
                    if (uploadGl) {
                        baked.uploadToOpenGl();
                    }
                    return baked;
                }
                try {
                    return FontAtlas.fromTrueTypeBytes(bytes, sizePx, uploadGl);
                } catch (IllegalArgumentException ignored) {
                    // Corrupted or unsupported font file falls back safely below.
                }
            }
            if (systemFontFallbackEnabled) {
                Optional<Path> sysFont = discoverSystemFontPath(dyslexiaFriendlyMode);
                if (sysFont.isPresent()) {
                    try {
                        return FontAtlas.fromTrueTypeFile(sysFont.get(), sizePx, uploadGl);
                    } catch (IOException | IllegalArgumentException ignored) {
                        // Fall through to built-in CPU bitmap fallback.
                    }
                }
            }
        }
        return FontAtlas.createBuiltinFallback(sizePx, uploadGl);
    }

    /** Vorgebackenes Paket aus {@code assets/fonts} ({@code #2721}), einmal gelesen. */
    private FontPack fontPack() {
        if (!fontPackRead && assetRoot != null) {
            fontPackRead = true;
            for (Path candidate : List.of(assetRoot.resolve(FontPack.FILE_NAME),
                    assetRoot.resolve("assets").resolve("fonts").resolve(FontPack.FILE_NAME))) {
                if (Files.isRegularFile(candidate)) {
                    try {
                        fontPack = FontPack.read(candidate);
                    } catch (IOException ignored) {
                        // Unlesbares Paket: es wird wie ohne Paket gerastert.
                    }
                    break;
                }
            }
        }
        return fontPack;
    }

    private byte[] loadFontBytes(String fontKey) {
        byte[] registered = registeredFontBytes.get(fontKey);
        if (registered != null) {
            return registered;
        }

        Path direct = Path.of(fontKey);
        byte[] directBytes = tryReadRegularFile(direct);
        if (directBytes != null) {
            registeredFontBytes.put(fontKey, directBytes);
            return directBytes;
        }

        if (assetRoot != null) {
            List<Path> candidates = List.of(
                    assetRoot.resolve(fontKey),
                    assetRoot.resolve("assets").resolve(fontKey),
                    assetRoot.resolve("assets").resolve("fonts").resolve(fontKey),
                    assetRoot.resolve("fonts").resolve(fontKey)
            );
            for (Path candidate : candidates) {
                byte[] bytes = tryReadRegularFile(candidate);
                if (bytes != null) {
                    registeredFontBytes.put(fontKey, bytes);
                    return bytes;
                }
            }
        }

        if (resourceProvider != null) {
            for (String candidate : List.of(fontKey, "assets/" + fontKey, "assets/fonts/" + fontKey,
                    "fonts/" + fontKey)) {
                if (resourceProvider.contains(candidate)) {
                    try {
                        byte[] bytes = resourceProvider.readBytes(candidate);
                        registeredFontBytes.put(fontKey, bytes);
                        return bytes;
                    } catch (IOException ignored) {
                        // Fall through to classpath and fallback.
                    }
                }
            }
        }

        String resourcePath = fontKey.startsWith("/") ? fontKey : "/" + fontKey;
        try (InputStream stream = FontManager.class.getResourceAsStream(resourcePath)) {
            if (stream != null) {
                byte[] bytes = stream.readAllBytes();
                registeredFontBytes.put(fontKey, bytes);
                return bytes;
            }
        } catch (IOException ignored) {
            // Fall through to fallback.
        }
        return null;
    }

    private static byte[] tryReadRegularFile(Path path) {
        try {
            if (Files.isRegularFile(path) && Files.isReadable(path)) {
                return Files.readAllBytes(path);
            }
        } catch (IOException ignored) {
            // Ignore unreadable paths.
        }
        return null;
    }

    private void evictAtlasesForKey(String fontKey) {
        atlasCache.entrySet().removeIf(entry -> {
            if (entry.getKey().fontKey().equals(fontKey)) {
                entry.getValue().dispose();
                ATLAS_GENERATION.incrementAndGet();
                return true;
            }
            return false;
        });
    }

    private static String normalizeFontKey(String raw) {
        return raw.trim().replace('\\', '/');
    }

    private void checkNotDisposed() {
        if (disposed) {
            throw new IllegalStateException("FontManager has already been disposed");
        }
    }
}
