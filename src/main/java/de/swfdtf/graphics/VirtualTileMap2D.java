package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Virtuelle 32K×32K-Kachelkarte ({@code #1512}): 256×256-Kacheln mit Mip-Stufen werden nach Bedarf in einen
 * festen Pool geladen (LRU). Eine Indirection-Textur verweist je Kachel auf die feinste residente Stufe; die
 * gröbste Kachel ist immer resident (Fallback während des Ladens). Den Bedarf liefert ein Feedback-Pass.
 */
public final class VirtualTileMap2D {

    /** Kartenkante in Texeln. */
    public static final int WORLD_SIZE = 32768;
    /** Kachelkante in Texeln. */
    public static final int TILE_SIZE = 256;
    /** Obergrenze des Kachel-VRAM. */
    public static final long MAX_VRAM_BYTES = 128L * 1024 * 1024;
    /** Mip-Stufen (0 = volle Auflösung, {@code LEVELS − 1} = eine Kachel). */
    public static final int LEVELS = 8;

    /**
     * Kachel-Adresse.
     *
     * @param level Mip-Stufe
     * @param x Kachelspalte
     * @param y Kachelzeile
     */
    public record TileId(int level, int x, int y) {
        private TileId parent() {
            return new TileId(level + 1, x / 2, y / 2);
        }
    }

    /**
     * Ladeauftrag.
     *
     * @param tile Kachel
     * @param layer Ziel-Layer im Pool
     */
    public record Upload(TileId tile, int layer) {
    }

    private final int poolTiles;
    private final Map<TileId, Integer> resident = new LinkedHashMap<>(16, 0.75f, true);

    /**
     * Erzeugt die Residenzverwaltung; die Wurzelkachel belegt Layer 0 und ist vom Aufrufer zu laden.
     *
     * @param poolTiles Kacheln im Pool
     */
    public VirtualTileMap2D(int poolTiles) {
        if (poolTiles < 2) {
            throw new IllegalArgumentException("Pool braucht mindestens 2 Kacheln");
        }
        this.poolTiles = poolTiles;
        resident.put(root(), 0);
    }

    /**
     * Die immer residente Kachel.
     *
     * @return Wurzel
     */
    public static TileId root() {
        return new TileId(LEVELS - 1, 0, 0);
    }

    /**
     * Mip-Stufe zu einer Vergrößerung.
     *
     * @param texelsPerPixel Texel je Bildschirmpixel
     * @return Stufe
     */
    public static int level(float texelsPerPixel) {
        return Math.min(LEVELS - 1, Math.max(0, (int) Math.floor(Math.log(texelsPerPixel) / Math.log(2.0))));
    }

    /**
     * Sichtbare Kacheln einer Kamera (CPU-Gegenstück des Feedback-Passes).
     *
     * @param centerX Kameramitte x in Texeln
     * @param centerY Kameramitte y
     * @param texelsPerPixel Zoom
     * @param width Bildbreite
     * @param height Bildhöhe
     * @return Kacheln
     */
    public static Set<TileId> visibleTiles(float centerX, float centerY, float texelsPerPixel, int width,
                                           int height) {
        int level = level(texelsPerPixel);
        int span = TILE_SIZE << level;
        int count = WORLD_SIZE / span;
        int x0 = Math.max(0, (int) Math.floor((centerX - width * 0.5f * texelsPerPixel) / span));
        int x1 = Math.min(count - 1, (int) Math.floor((centerX + width * 0.5f * texelsPerPixel) / span));
        int y0 = Math.max(0, (int) Math.floor((centerY - height * 0.5f * texelsPerPixel) / span));
        int y1 = Math.min(count - 1, (int) Math.floor((centerY + height * 0.5f * texelsPerPixel) / span));
        Set<TileId> out = new LinkedHashSet<>();
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                out.add(new TileId(level, x, y));
            }
        }
        return out;
    }

    /**
     * Verarbeitet den Bedarf eines Bildes.
     *
     * @param requested benötigte Kacheln
     * @param maxUploads höchstens so viele Ladeaufträge (gröbste zuerst)
     * @return auszuführende Ladeaufträge
     */
    public List<Upload> update(Collection<TileId> requested, int maxUploads) {
        Objects.requireNonNull(requested, "requested");
        resident.get(root());
        Set<TileId> needed = new LinkedHashSet<>(requested);
        List<TileId> missing = new ArrayList<>();
        for (TileId t : needed) {
            if (resident.get(t) == null) {
                missing.add(t);
            }
        }
        missing.sort(Comparator.comparingInt(TileId::level).reversed());
        List<Upload> uploads = new ArrayList<>();
        for (TileId t : missing) {
            if (uploads.size() >= maxUploads) {
                break;
            }
            int layer = resident.size() < poolTiles ? resident.size() : evict(needed);
            if (layer < 0) {
                break;
            }
            resident.put(t, layer);
            uploads.add(new Upload(t, layer));
        }
        return uploads;
    }

    private int evict(Set<TileId> needed) {
        for (Map.Entry<TileId, Integer> e : resident.entrySet()) {
            if (!needed.contains(e.getKey()) && !e.getKey().equals(root())) {
                int layer = e.getValue();
                resident.remove(e.getKey());
                return layer;
            }
        }
        return -1;
    }

    /**
     * Feinste residente Kachel, die eine Adresse abdeckt.
     *
     * @param tile gewünschte Kachel
     * @return residente Kachel (Vorfahre oder sie selbst)
     */
    public TileId resolve(TileId tile) {
        TileId t = tile;
        while (!resident.containsKey(t)) {
            t = t.parent();
        }
        return t;
    }

    /**
     * Anzahl residenter Kacheln.
     *
     * @return Kacheln
     */
    public int residentCount() {
        return resident.size();
    }

    /** Füllt Kachelpixel; {@code x/y} sind Texel der Stufe inklusive eines Rands von einem Texel. */
    @FunctionalInterface
    public interface TileSource {
        /**
         * Farbe eines Texels.
         *
         * @param level Mip-Stufe
         * @param x Texelspalte der Stufe
         * @param y Texelzeile der Stufe
         * @return {@code 0xRRGGBB}
         */
        int rgb(int level, int x, int y);
    }

    /** GPU-Seite: Kachel-Array, Indirection-Textur und Feedback-Pass (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private static final int PADDED = TILE_SIZE + 2;
        private static final int FEEDBACK_DIVISOR = 8;

        private static final String FEEDBACK = """
                #version 330 core
                uniform vec2 uCenter;
                uniform float uZoom;
                uniform vec2 uView;
                uniform float uScale;
                uniform int uLevel;
                out vec4 color;
                void main() {
                    vec2 w = uCenter + (gl_FragCoord.xy * uScale - 0.5 * uView) * uZoom;
                    if (any(lessThan(w, vec2(0.0))) || any(greaterThanEqual(w, vec2(32768.0)))) {
                        color = vec4(0.0);
                        return;
                    }
                    ivec2 t = ivec2(w) / (256 << uLevel);
                    color = vec4(vec2(t), float(uLevel), 255.0) / 255.0;
                }
                """;

        private static final String DRAW = """
                #version 330 core
                uniform sampler2DArray uPool;
                uniform sampler2D uIndirection;
                uniform vec2 uCenter;
                uniform float uZoom;
                uniform vec2 uView;
                uniform int uLevel;
                out vec4 color;
                void main() {
                    vec2 w = uCenter + (gl_FragCoord.xy - 0.5 * uView) * uZoom;
                    if (any(lessThan(w, vec2(0.0))) || any(greaterThanEqual(w, vec2(32768.0)))) {
                        color = vec4(0.0, 0.0, 0.0, 1.0);
                        return;
                    }
                    ivec4 e = ivec4(texelFetch(uIndirection, ivec2(w) / (256 << uLevel), uLevel) * 255.0 + 0.5);
                    float span = float(256 << e.b);
                    vec2 local = mod(w, span) / span * 256.0;
                    color = texture(uPool, vec3((local + 1.0) / 258.0, float(e.r + 256 * e.g)));
                }
                """;

        private final int width;
        private final int height;
        private final int poolTiles;
        private final TileSource source;
        private final VirtualTileMap2D cache;
        private final int pool;
        private final int indirection;
        private final int feedbackTex;
        private final int feedbackFbo;
        private final int vao = GL30.glGenVertexArrays();
        private final int feedbackProgram = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FEEDBACK);
        private final int drawProgram = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, DRAW);

        /**
         * Legt Pool, Indirection und Feedback-Ziel an und lädt die Wurzelkachel.
         *
         * @param width Bildbreite
         * @param height Bildhöhe
         * @param poolTiles Kacheln im Pool
         * @param source Kachelquelle
         */
        public GlPass(int width, int height, int poolTiles, TileSource source) {
            this.width = width;
            this.height = height;
            this.poolTiles = poolTiles;
            this.source = Objects.requireNonNull(source, "source");
            this.cache = new VirtualTileMap2D(poolTiles);
            if (vramBytes() > MAX_VRAM_BYTES) {
                GL30.glDeleteVertexArrays(vao);
                GL20.glDeleteProgram(feedbackProgram);
                GL20.glDeleteProgram(drawProgram);
                throw new IllegalArgumentException("Pool überschreitet 128 MB: " + poolTiles + " Kacheln");
            }
            pool = GL11.glGenTextures();
            GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, pool);
            GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL12.glTexImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, GL11.GL_RGBA8, PADDED, PADDED, poolTiles, 0,
                    GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            indirection = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, indirection);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST_MIPMAP_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, LEVELS - 1);
            for (int l = 0; l < LEVELS; l++) {
                int n = (WORLD_SIZE / TILE_SIZE) >> l;
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, l, GL11.GL_RGBA8, n, n, 0, GL11.GL_RGBA,
                        GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            }
            feedbackTex = PassGl.texture(GL11.GL_RGBA8, width / FEEDBACK_DIVISOR, height / FEEDBACK_DIVISOR,
                    GL11.GL_NEAREST);
            feedbackFbo = PassGl.framebuffer(feedbackTex);
            upload(new Upload(root(), 0));
            writeIndirection();
        }

        /**
         * Aktiver VRAM von Pool, Indirection und Feedback-Ziel in Bytes.
         *
         * @return Bytes
         */
        public long vramBytes() {
            long indirectionBytes = 0;
            for (int l = 0; l < LEVELS; l++) {
                long n = (WORLD_SIZE / TILE_SIZE) >> l;
                indirectionBytes += n * n * 4;
            }
            return 4L * PADDED * PADDED * poolTiles + indirectionBytes
                    + 4L * (width / FEEDBACK_DIVISOR) * (height / FEEDBACK_DIVISOR);
        }

        /**
         * Residenzverwaltung.
         *
         * @return Cache
         */
        public VirtualTileMap2D cache() {
            return cache;
        }

        /**
         * Feedback, Nachladen und Zeichnen eines Bildes.
         *
         * @param centerX Kameramitte x
         * @param centerY Kameramitte y
         * @param texelsPerPixel Zoom
         * @param maxUploads Ladeaufträge je Bild
         * @param targetFbo Ziel in Bildgröße
         * @return Zahl geladener Kacheln
         */
        public int render(float centerX, float centerY, float texelsPerPixel, int maxUploads, int targetFbo) {
            GL11.glDisable(GL11.GL_BLEND);
            GL30.glBindVertexArray(vao);
            int level = level(texelsPerPixel);
            List<Upload> uploads = cache.update(feedback(centerX, centerY, texelsPerPixel, level), maxUploads);
            for (Upload u : uploads) {
                upload(u);
            }
            if (!uploads.isEmpty()) {
                writeIndirection();
            }
            PassGl.target(targetFbo, width, height);
            GL20.glUseProgram(drawProgram);
            camera(drawProgram, centerX, centerY, texelsPerPixel, level);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, indirection);
            PassGl.uniformInt(drawProgram, "uIndirection", 1);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, pool);
            PassGl.uniformInt(drawProgram, "uPool", 0);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
            return uploads.size();
        }

        private void camera(int program, float cx, float cy, float zoom, int level) {
            PassGl.uniform(program, "uCenter", cx, cy);
            PassGl.uniform(program, "uZoom", zoom);
            PassGl.uniform(program, "uView", width, height);
            PassGl.uniformInt(program, "uLevel", level);
        }

        private Set<TileId> feedback(float cx, float cy, float zoom, int level) {
            int fw = width / FEEDBACK_DIVISOR;
            int fh = height / FEEDBACK_DIVISOR;
            PassGl.target(feedbackFbo, fw, fh);
            GL20.glUseProgram(feedbackProgram);
            camera(feedbackProgram, cx, cy, zoom, level);
            PassGl.uniform(feedbackProgram, "uScale", FEEDBACK_DIVISOR);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            ByteBuffer pixels = MemoryUtil.memAlloc(fw * fh * 4);
            Set<TileId> out = new LinkedHashSet<>();
            try {
                GL11.glReadPixels(0, 0, fw, fh, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
                for (int i = 0; i < fw * fh; i++) {
                    if (pixels.get(i * 4 + 3) != 0) {
                        out.add(new TileId(pixels.get(i * 4 + 2) & 0xFF, pixels.get(i * 4) & 0xFF,
                                pixels.get(i * 4 + 1) & 0xFF));
                    }
                }
            } finally {
                MemoryUtil.memFree(pixels);
            }
            return out;
        }

        private void upload(Upload u) {
            ByteBuffer data = MemoryUtil.memAlloc(PADDED * PADDED * 4);
            try {
                TileId t = u.tile();
                for (int y = 0; y < PADDED; y++) {
                    for (int x = 0; x < PADDED; x++) {
                        int rgb = source.rgb(t.level(), t.x() * TILE_SIZE + x - 1, t.y() * TILE_SIZE + y - 1);
                        data.put((byte) (rgb >> 16)).put((byte) (rgb >> 8)).put((byte) rgb).put((byte) 255);
                    }
                }
                data.flip();
                GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, pool);
                GL12.glTexSubImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, 0, 0, u.layer(), PADDED, PADDED, 1,
                        GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
            } finally {
                MemoryUtil.memFree(data);
            }
        }

        private void writeIndirection() {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, indirection);
            // Schnappschuss: get() auf der Zugriffs-Reihenfolge-Map wuerde die LRU-Ordnung verfaelschen
            Map<TileId, Integer> layers = new HashMap<>(cache.resident);
            for (int l = 0; l < LEVELS; l++) {
                int n = (WORLD_SIZE / TILE_SIZE) >> l;
                ByteBuffer data = MemoryUtil.memAlloc(n * n * 4);
                try {
                    for (int y = 0; y < n; y++) {
                        for (int x = 0; x < n; x++) {
                            TileId t = cache.resolve(new TileId(l, x, y));
                            int layer = layers.get(t);
                            data.put((byte) layer).put((byte) (layer >> 8)).put((byte) t.level()).put((byte) 255);
                        }
                    }
                    data.flip();
                    GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, l, 0, 0, n, n, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                            data);
                } finally {
                    MemoryUtil.memFree(data);
                }
            }
        }

        @Override
        public void close() {
            GL30.glDeleteFramebuffers(feedbackFbo);
            GL11.glDeleteTextures(feedbackTex);
            GL11.glDeleteTextures(indirection);
            GL11.glDeleteTextures(pool);
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(feedbackProgram);
            GL20.glDeleteProgram(drawProgram);
        }
    }
}
