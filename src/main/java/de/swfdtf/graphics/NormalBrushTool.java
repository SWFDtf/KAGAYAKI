package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Pinsel für 2D-Normal-Maps ({@code #1527}): malt Lichtwinkel oder Bevels, hält die Vektoren normiert, schreibt
 * jeden Strich sofort in die {@code _n.png} neben dem Sprite und meldet den geänderten Bereich synchron an die
 * Vorschau. Konvention: R = x (rechts), G = y (oben), B = z (zur Kamera); Zeile 0 oben.
 */
public final class NormalBrushTool {

    /** Live-Vorschau; wird innerhalb des Pinselstrichs aufgerufen. */
    @FunctionalInterface
    public interface Preview {
        /**
         * Übernimmt die neue Normal-Map.
         *
         * @param width  Breite
         * @param height Höhe
         * @param rgba   RGBA8-Pixel
         */
        void update(int width, int height, byte[] rgba);
    }

    private final int width;
    private final int height;
    private final Path file;
    private final byte[] rgba;
    private final float[] normals;
    private final Preview preview;

    /**
     * Öffnet die Normal-Map eines Sprites (vorhandene wird geladen, sonst flach).
     *
     * @param sprite  Pfad des Sprites ({@code name.png})
     * @param width   Sprite-Breite
     * @param height  Sprite-Höhe
     * @param preview Vorschau
     */
    public NormalBrushTool(Path sprite, int width, int height, Preview preview) {
        this.width = width;
        this.height = height;
        this.preview = preview;
        this.file = normalMapPath(sprite);
        this.rgba = new byte[width * height * 4];
        this.normals = new float[width * height * 3];
        byte[] existing = null;
        if (Files.isRegularFile(file)) {
            int[] size = new int[2];
            existing = TextureManager.readImageFileRgba(file, size);
            if (size[0] != width || size[1] != height) {
                throw new IllegalStateException("Größe von " + file + " passt nicht zum Sprite");
            }
        }
        for (int i = 0; i < width * height; i++) {
            float x = 0;
            float y = 0;
            float z = 1;
            if (existing != null) {
                x = decode(existing[i * 4]);
                y = decode(existing[i * 4 + 1]);
                z = decode(existing[i * 4 + 2]);
            }
            store(i, x, y, z);
        }
    }

    /**
     * Pfad der Normal-Map zu einem Sprite.
     *
     * @param sprite Sprite
     * @return {@code name_n.png}
     */
    public static Path normalMapPath(Path sprite) {
        String name = String.valueOf(sprite.getFileName());
        int dot = name.lastIndexOf('.');
        return sprite.resolveSibling((dot < 0 ? name : name.substring(0, dot)) + "_n.png");
    }

    /**
     * Malt einen Lichtwinkel.
     *
     * @param cx       Mittelpunkt x
     * @param cy       Mittelpunkt y
     * @param radius   Pinselradius
     * @param strength Deckkraft im Zentrum ({@code 0..1})
     * @param nx       Zielrichtung x
     * @param ny       Zielrichtung y
     * @param nz       Zielrichtung z
     */
    public void paint(float cx, float cy, float radius, float strength, float nx, float ny, float nz) {
        stroke(cx, cy, radius, strength, (dx, dy) -> new float[] {nx, ny, nz});
    }

    /**
     * Malt eine runde Abschrägung: die Normalen kippen vom Mittelpunkt weg nach außen.
     *
     * @param cx       Mittelpunkt x
     * @param cy       Mittelpunkt y
     * @param radius   Pinselradius
     * @param slope    Neigung am Rand in Radiant ({@code 0..π/2})
     */
    public void bevel(float cx, float cy, float radius, float slope) {
        stroke(cx, cy, radius, 1, (dx, dy) -> {
            float len = (float) Math.hypot(dx, dy);
            if (len == 0) {
                return new float[] {0, 0, 1};
            }
            double angle = slope * Math.min(1, len / radius);
            float s = (float) Math.sin(angle) / len;
            return new float[] {dx * s, -dy * s, (float) Math.cos(angle)};
        });
    }

    private interface Target {
        float[] at(float dx, float dy);
    }

    private void stroke(float cx, float cy, float radius, float strength, Target target) {
        for (int y = Math.max(0, (int) (cy - radius)); y <= Math.min(height - 1, (int) (cy + radius)); y++) {
            for (int x = Math.max(0, (int) (cx - radius)); x <= Math.min(width - 1, (int) (cx + radius)); x++) {
                float dx = x + 0.5f - cx;
                float dy = y + 0.5f - cy;
                float d = (float) Math.hypot(dx, dy) / radius;
                if (d > 1) {
                    continue;
                }
                float[] t = target.at(dx, dy);
                float len = (float) Math.sqrt(t[0] * t[0] + t[1] * t[1] + t[2] * t[2]);
                if (len == 0) {
                    continue;
                }
                float w = Math.clamp(strength * Math.min(1, 2 * (1 - d)), 0, 1);
                int i = y * width + x;
                store(i, normals[i * 3] * (1 - w) + t[0] / len * w, normals[i * 3 + 1] * (1 - w) + t[1] / len * w,
                        normals[i * 3 + 2] * (1 - w) + t[2] / len * w);
            }
        }
        TextureManager.writePng(file, width, height, rgba);
        preview.update(width, height, rgba.clone());
    }

    private void store(int i, float x, float y, float z) {
        float len = (float) Math.sqrt(x * x + y * y + z * z);
        float inv = len == 0 ? 0 : 1 / len;
        normals[i * 3] = x * inv;
        normals[i * 3 + 1] = y * inv;
        normals[i * 3 + 2] = len == 0 ? 1 : z * inv;
        for (int c = 0; c < 3; c++) {
            rgba[i * 4 + c] = (byte) Math.round((normals[i * 3 + c] * 0.5f + 0.5f) * 255);
        }
        rgba[i * 4 + 3] = (byte) 255;
    }

    private static float decode(byte b) {
        return (b & 0xFF) / 255f * 2 - 1;
    }

    /**
     * Normale eines Pixels.
     *
     * @param x Spalte
     * @param y Zeile
     * @return Einheitsvektor
     */
    public float[] normal(int x, int y) {
        int i = (y * width + x) * 3;
        return new float[] {normals[i], normals[i + 1], normals[i + 2]};
    }

    /** PBR-Vorschau mit {@link LitSpriteMaterial}; GL-Kontext erforderlich. */
    public static final class GlPreview implements Preview, AutoCloseable {

        private static final String VERTEX = """
                #version 330 core
                out vec2 vUv;
                void main() {
                    vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                    vUv = vec2(p.x, 1.0 - p.y);
                    gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
                }
                """;

        private final ShaderProgram program = new ShaderProgram(VERTEX, LitSpriteMaterial.FRAGMENT_GLSL);
        private final int vao = GL30.glGenVertexArrays();
        private final int[] textures = new int[4];

        /**
         * Erzeugt die Vorschau.
         *
         * @param albedo RGBA8 des Sprites
         * @param width  Breite
         * @param height Höhe
         */
        public GlPreview(byte[] albedo, int width, int height) {
            textures[0] = texture(width, height, albedo);
            textures[1] = texture(1, 1, new byte[] {(byte) 128, (byte) 128, (byte) 255, (byte) 255});
            textures[2] = texture(1, 1, new byte[] {(byte) 153, 0, (byte) 255, (byte) 255});
            textures[3] = texture(1, 1, new byte[] {0, 0, 0, (byte) 255});
        }

        private static int texture(int w, int h, byte[] data) {
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            upload(w, h, data);
            return tex;
        }

        private static void upload(int w, int h, byte[] data) {
            ByteBuffer buffer = MemoryUtil.memAlloc(data.length);
            try {
                buffer.put(data).flip();
                GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA,
                        GL11.GL_UNSIGNED_BYTE, buffer);
            } finally {
                MemoryUtil.memFree(buffer);
            }
        }

        @Override
        public void update(int width, int height, byte[] rgba) {
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[1]);
            upload(width, height, rgba);
        }

        /**
         * Zeichnet die beleuchtete Vorschau in den aktuellen Viewport.
         *
         * @param lx Lichtrichtung x
         * @param ly Lichtrichtung y
         * @param lz Lichtrichtung z
         */
        public void render(float lx, float ly, float lz) {
            program.bind();
            String[] names = {"uAlbedo", "uNormal", "uMaterial", "uEmission"};
            for (int i = 0; i < 4; i++) {
                program.setUniformInt(names[i], i);
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
            }
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL20.glUniform3f(program.getUniformLocation("uLightDir"), lx, ly, lz);
            GL20.glUniform3f(program.getUniformLocation("uIrradiance"), 3, 3, 3);
            program.setUniformFloat("uEmissionScale", 0);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            program.unbind();
        }

        @Override
        public void close() {
            program.dispose();
            GL30.glDeleteVertexArrays(vao);
            for (int t : textures) {
                GL11.glDeleteTextures(t);
            }
        }
    }
}
