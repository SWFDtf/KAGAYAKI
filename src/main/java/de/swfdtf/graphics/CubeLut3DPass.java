package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.Locale;
import java.util.Objects;

/**
 * 3D-Cube-LUT-Color-Grading ({@code #1449}): lädt {@code .cube}-Dateien (Adobe/Resolve-Format, {@code LUT_3D_SIZE})
 * und wendet sie per Tetrahedral-Interpolation an. Der Würfel liegt auf der GPU als {@code GL_TEXTURE_3D}.
 *
 * <p>Die Interpolation arbeitet auf dem <em>Residuum</em> {@code LUT(g) − g} an den Gitterpunkten {@code g}; das
 * Ergebnis ist {@code v + Interpolation(Residuum)}. Für eine Identitäts-LUT ist das Residuum überall exakt
 * {@code 0}, der Pixelwert bleibt damit auf RGB8- wie HDR-Puffern <em>bitgleich</em> (0 Bit Abweichung); bei
 * beliebigen LUTs ist das Ergebnis mathematisch identisch zur klassischen Tetrahedral-Interpolation. Werte
 * außerhalb der Domain werden für die Suche geklammert und mit Steigung 1 fortgesetzt, damit HDR-Highlights
 * oberhalb der Domain erhalten bleiben.</p>
 *
 * <p>Die Klasse enthält die CPU-Referenz ({@link Lut#apply}, {@link #applyHdr}, {@link #applyRgb8}) und denselben
 * Algorithmus als GLSL-Shader ({@link #FRAGMENT_SHADER_GLSL}); {@link GlPass} führt ihn auf der GPU aus.</p>
 */
public final class CubeLut3DPass {

    /** Kleinste zulässige Kantenlänge ({@code LUT_3D_SIZE}). */
    public static final int MIN_SIZE = 2;
    /** Größte zulässige Kantenlänge ({@code LUT_3D_SIZE}). */
    public static final int MAX_SIZE = 129;

    /** Vertex-Shader: Vollbilddreieck ohne Vertexdaten. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader: Tetrahedral-Interpolation des Residuums per {@code texelFetch} (kein Filter). */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform sampler3D uLut;
            uniform int uSize;
            uniform vec3 uDomainMin;
            uniform vec3 uDomainMax;
            out vec4 fragColor;
            vec3 corner(ivec3 base, int dx, int dy, int dz) {
                return texelFetch(uLut, base + ivec3(dx, dy, dz), 0).rgb;
            }
            void main() {
                vec4 src = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0);
                vec3 v = src.rgb;
                vec3 t = clamp((v - uDomainMin) / (uDomainMax - uDomainMin), 0.0, 1.0) * float(uSize - 1);
                vec3 fl = min(floor(t), vec3(float(uSize - 2)));
                vec3 f = t - fl;
                ivec3 b = ivec3(fl);
                vec3 c000 = corner(b, 0, 0, 0);
                vec3 c111 = corner(b, 1, 1, 1);
                vec3 d;
                if (f.x >= f.y) {
                    if (f.y >= f.z) {
                        vec3 c100 = corner(b, 1, 0, 0);
                        vec3 c110 = corner(b, 1, 1, 0);
                        d = c000 + f.x * (c100 - c000) + f.y * (c110 - c100) + f.z * (c111 - c110);
                    } else if (f.x >= f.z) {
                        vec3 c100 = corner(b, 1, 0, 0);
                        vec3 c101 = corner(b, 1, 0, 1);
                        d = c000 + f.x * (c100 - c000) + f.z * (c101 - c100) + f.y * (c111 - c101);
                    } else {
                        vec3 c001 = corner(b, 0, 0, 1);
                        vec3 c101 = corner(b, 1, 0, 1);
                        d = c000 + f.z * (c001 - c000) + f.x * (c101 - c001) + f.y * (c111 - c101);
                    }
                } else {
                    if (f.z >= f.y) {
                        vec3 c001 = corner(b, 0, 0, 1);
                        vec3 c011 = corner(b, 0, 1, 1);
                        d = c000 + f.z * (c001 - c000) + f.y * (c011 - c001) + f.x * (c111 - c011);
                    } else if (f.z >= f.x) {
                        vec3 c010 = corner(b, 0, 1, 0);
                        vec3 c011 = corner(b, 0, 1, 1);
                        d = c000 + f.y * (c010 - c000) + f.z * (c011 - c010) + f.x * (c111 - c011);
                    } else {
                        vec3 c010 = corner(b, 0, 1, 0);
                        vec3 c110 = corner(b, 1, 1, 0);
                        d = c000 + f.y * (c010 - c000) + f.x * (c110 - c010) + f.z * (c111 - c110);
                    }
                }
                vec3 graded = vec3(d.x == 0.0 ? v.x : v.x + d.x, d.y == 0.0 ? v.y : v.y + d.y,
                        d.z == 0.0 ? v.z : v.z + d.z);
                fragColor = vec4(graded, src.a);
            }
            """;

    private CubeLut3DPass() {
    }

    /**
     * Geladener 3D-Würfel samt Domain. Das Gitter ist rot-schnellst-laufend abgelegt (wie im {@code .cube}-Format).
     */
    public static final class Lut {

        private final String title;
        private final int size;
        private final float[] domainMin;
        private final float[] domainMax;
        private final float[] data;
        private final float[] residual;

        private Lut(String title, int size, float[] domainMin, float[] domainMax, float[] data) {
            this.title = title;
            this.size = size;
            this.domainMin = domainMin;
            this.domainMax = domainMax;
            this.data = data;
            this.residual = new float[data.length];
            for (int k = 0; k < size; k++) {
                for (int j = 0; j < size; j++) {
                    for (int i = 0; i < size; i++) {
                        int o = ((k * size + j) * size + i) * 3;
                        residual[o] = (float) (data[o] - grid(0, i));
                        residual[o + 1] = (float) (data[o + 1] - grid(1, j));
                        residual[o + 2] = (float) (data[o + 2] - grid(2, k));
                    }
                }
            }
        }

        private double grid(int channel, int index) {
            double lo = domainMin[channel];
            double hi = domainMax[channel];
            return lo + (hi - lo) * index / (size - 1);
        }

        /**
         * Liefert den Titel ({@code TITLE}) oder einen leeren String.
         *
         * @return Titel
         */
        public String title() {
            return title;
        }

        /**
         * Liefert die Kantenlänge.
         *
         * @return {@code LUT_3D_SIZE}
         */
        public int size() {
            return size;
        }

        /**
         * Liefert die Domain-Untergrenze.
         *
         * @param channel Kanal {@code 0..2}
         * @return {@code DOMAIN_MIN}
         */
        public float domainMin(int channel) {
            return domainMin[channel];
        }

        /**
         * Liefert die Domain-Obergrenze.
         *
         * @param channel Kanal {@code 0..2}
         * @return {@code DOMAIN_MAX}
         */
        public float domainMax(int channel) {
            return domainMax[channel];
        }

        /**
         * Liefert einen Gitterwert der Datei.
         *
         * @param r Index rot
         * @param g Index grün
         * @param b Index blau
         * @param channel Ausgabekanal {@code 0..2}
         * @return LUT-Wert
         */
        public float value(int r, int g, int b, int channel) {
            return data[((b * size + g) * size + r) * 3 + channel];
        }

        /**
         * Liefert eine Kopie des Residuums {@code LUT − Gitterkoordinate} (Texelreihenfolge wie das Gitter,
         * {@code size³ · 3} Floats) — der Inhalt der GPU-Textur.
         *
         * @return Residuum
         */
        public float[] residual() {
            return residual.clone();
        }

        /**
         * Wendet die LUT per Tetrahedral-Interpolation auf einen Pixel an.
         *
         * @param r   rot
         * @param g   grün
         * @param b   blau
         * @param out Ausgabe {@code (r, g, b)}, mindestens 3 Elemente
         * @return {@code out}
         */
        public float[] apply(float r, float g, float b, float[] out) {
            int n = size;
            float[] in = {r, g, b};
            int[] base = new int[3];
            float[] f = new float[3];
            for (int c = 0; c < 3; c++) {
                float lo = domainMin[c];
                float hi = domainMax[c];
                float t = Math.min(1.0f, Math.max(0.0f, (in[c] - lo) / (hi - lo))) * (n - 1);
                float fl = Math.min((float) Math.floor(t), (float) (n - 2));
                base[c] = (int) fl;
                f[c] = t - fl;
            }
            for (int c = 0; c < 3; c++) {
                float d = tetra(c, base, f);
                out[c] = d == 0.0f ? in[c] : in[c] + d;
            }
            return out;
        }

        private float corner(int c, int[] base, int dx, int dy, int dz) {
            return residual[(((base[2] + dz) * size + base[1] + dy) * size + base[0] + dx) * 3 + c];
        }

        private float tetra(int c, int[] base, float[] f) {
            float fx = f[0];
            float fy = f[1];
            float fz = f[2];
            float c000 = corner(c, base, 0, 0, 0);
            float c111 = corner(c, base, 1, 1, 1);
            if (fx >= fy) {
                if (fy >= fz) {
                    float c100 = corner(c, base, 1, 0, 0);
                    float c110 = corner(c, base, 1, 1, 0);
                    return c000 + fx * (c100 - c000) + fy * (c110 - c100) + fz * (c111 - c110);
                } else if (fx >= fz) {
                    float c100 = corner(c, base, 1, 0, 0);
                    float c101 = corner(c, base, 1, 0, 1);
                    return c000 + fx * (c100 - c000) + fz * (c101 - c100) + fy * (c111 - c101);
                }
                float c001 = corner(c, base, 0, 0, 1);
                float c101 = corner(c, base, 1, 0, 1);
                return c000 + fz * (c001 - c000) + fx * (c101 - c001) + fy * (c111 - c101);
            }
            if (fz >= fy) {
                float c001 = corner(c, base, 0, 0, 1);
                float c011 = corner(c, base, 0, 1, 1);
                return c000 + fz * (c001 - c000) + fy * (c011 - c001) + fx * (c111 - c011);
            } else if (fz >= fx) {
                float c010 = corner(c, base, 0, 1, 0);
                float c011 = corner(c, base, 0, 1, 1);
                return c000 + fy * (c010 - c000) + fz * (c011 - c010) + fx * (c111 - c011);
            }
            float c010 = corner(c, base, 0, 1, 0);
            float c110 = corner(c, base, 1, 1, 0);
            return c000 + fy * (c010 - c000) + fx * (c110 - c010) + fz * (c111 - c110);
        }
    }

    /**
     * Erzeugt die Identitäts-LUT mit Domain {@code 0..1}.
     *
     * @param size Kantenlänge {@code 2..129}
     * @return Identitäts-LUT
     * @throws IllegalArgumentException bei ungültiger Kantenlänge
     */
    public static Lut identity(int size) {
        checkSize(size);
        float[] data = new float[size * size * size * 3];
        for (int k = 0; k < size; k++) {
            for (int j = 0; j < size; j++) {
                for (int i = 0; i < size; i++) {
                    int o = ((k * size + j) * size + i) * 3;
                    data[o] = (float) i / (size - 1);
                    data[o + 1] = (float) j / (size - 1);
                    data[o + 2] = (float) k / (size - 1);
                }
            }
        }
        return new Lut("", size, new float[]{0, 0, 0}, new float[]{1, 1, 1}, data);
    }

    /**
     * Serialisiert eine LUT im {@code .cube}-Format (sechs Nachkommastellen).
     *
     * @param lut LUT
     * @return Dateiinhalt
     */
    public static String toCube(Lut lut) {
        StringBuilder sb = new StringBuilder();
        if (!lut.title().isEmpty()) {
            sb.append("TITLE \"").append(lut.title()).append("\"\n");
        }
        sb.append("LUT_3D_SIZE ").append(lut.size()).append('\n');
        sb.append(String.format(Locale.ROOT, "DOMAIN_MIN %f %f %f%n", lut.domainMin(0), lut.domainMin(1),
                lut.domainMin(2)));
        sb.append(String.format(Locale.ROOT, "DOMAIN_MAX %f %f %f%n", lut.domainMax(0), lut.domainMax(1),
                lut.domainMax(2)));
        int n = lut.size();
        for (int b = 0; b < n; b++) {
            for (int g = 0; g < n; g++) {
                for (int r = 0; r < n; r++) {
                    sb.append(String.format(Locale.ROOT, "%.6f %.6f %.6f%n", lut.value(r, g, b, 0),
                            lut.value(r, g, b, 1), lut.value(r, g, b, 2)));
                }
            }
        }
        return sb.toString();
    }

    /**
     * Liest eine {@code .cube}-Datei. Unterstützt {@code TITLE}, {@code LUT_3D_SIZE}, {@code DOMAIN_MIN},
     * {@code DOMAIN_MAX}, Kommentare ({@code #}) und Leerzeilen; Datenzeilen sind {@code r g b} mit rot
     * am schnellsten laufend.
     *
     * @param text Dateiinhalt
     * @return LUT
     * @throws IllegalArgumentException bei 1D-LUTs, fehlender/ungültiger Größe, falscher Datenzeilenzahl oder
     *                                  unlesbaren Zahlen (mit Zeilennummer)
     */
    public static Lut parse(String text) {
        Objects.requireNonNull(text, "text");
        String title = "";
        int size = -1;
        float[] dmin = {0, 0, 0};
        float[] dmax = {1, 1, 1};
        float[] data = null;
        int filled = 0;
        int lineNo = 0;
        for (String raw : text.split("\\R")) {
            lineNo++;
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] tok = line.split("\\s+");
            try {
                switch (tok[0]) {
                    case "TITLE" -> title = line.substring(5).strip().replaceAll("^\"|\"$", "");
                    case "LUT_1D_SIZE", "LUT_1D_INPUT_RANGE", "LUT_3D_INPUT_RANGE" ->
                            throw new IllegalArgumentException("nur 3D-LUTs mit DOMAIN_MIN/MAX werden unterstützt");
                    case "LUT_3D_SIZE" -> {
                        size = Integer.parseInt(tok[1]);
                        checkSize(size);
                        data = new float[size * size * size * 3];
                    }
                    case "DOMAIN_MIN" -> dmin = triple(tok);
                    case "DOMAIN_MAX" -> dmax = triple(tok);
                    default -> {
                        if (data == null) {
                            throw new IllegalArgumentException("Datenzeile vor LUT_3D_SIZE");
                        }
                        if (filled >= data.length) {
                            throw new IllegalArgumentException("mehr Datenzeilen als size³");
                        }
                        if (tok.length != 3) {
                            throw new IllegalArgumentException("unbekannte Anweisung oder keine Datenzeile");
                        }
                        float[] rgb = triple(new String[]{"", tok[0], tok[1], tok[2]});
                        System.arraycopy(rgb, 0, data, filled, 3);
                        filled += 3;
                    }
                }
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                throw new IllegalArgumentException("Zeile " + lineNo + ": ungültig: '" + line + "'", e);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Zeile " + lineNo + ": " + e.getMessage(), e);
            }
        }
        if (data == null) {
            throw new IllegalArgumentException("LUT_3D_SIZE fehlt");
        }
        if (filled != data.length) {
            throw new IllegalArgumentException("erwartet " + data.length / 3 + " Datenzeilen, gefunden "
                    + filled / 3);
        }
        for (int c = 0; c < 3; c++) {
            if (!(dmax[c] > dmin[c])) {
                throw new IllegalArgumentException("DOMAIN_MAX muss größer als DOMAIN_MIN sein");
            }
        }
        return new Lut(title, size, dmin, dmax, data);
    }

    private static float[] triple(String[] tok) {
        if (tok.length != 4) {
            throw new IllegalArgumentException("drei Zahlen erwartet");
        }
        return new float[]{Float.parseFloat(tok[1]), Float.parseFloat(tok[2]), Float.parseFloat(tok[3])};
    }

    private static void checkSize(int size) {
        if (size < MIN_SIZE || size > MAX_SIZE) {
            throw new IllegalArgumentException("LUT_3D_SIZE " + size + " außerhalb " + MIN_SIZE + ".." + MAX_SIZE);
        }
    }

    /**
     * Wendet die LUT auf einen HDR-Puffer ({@code RGBA} als Float, Alpha bleibt) an.
     *
     * @param lut    LUT
     * @param rgba   Pixel {@code r, g, b, a} je Pixel (wird nicht verändert)
     * @return neuer Puffer gleicher Länge
     */
    public static float[] applyHdr(Lut lut, float[] rgba) {
        float[] out = new float[rgba.length];
        float[] px = new float[3];
        for (int i = 0; i + 3 < rgba.length; i += 4) {
            lut.apply(rgba[i], rgba[i + 1], rgba[i + 2], px);
            out[i] = px[0];
            out[i + 1] = px[1];
            out[i + 2] = px[2];
            out[i + 3] = rgba[i + 3];
        }
        return out;
    }

    /**
     * Wendet die LUT auf einen RGB8-Puffer ({@code RGBA}, 8 Bit UNORM, Alpha bleibt) an.
     *
     * @param lut  LUT
     * @param rgba Pixel {@code r, g, b, a} je Pixel (wird nicht verändert)
     * @return neuer Puffer gleicher Länge
     */
    public static byte[] applyRgb8(Lut lut, byte[] rgba) {
        byte[] out = new byte[rgba.length];
        float[] px = new float[3];
        for (int i = 0; i + 3 < rgba.length; i += 4) {
            lut.apply((rgba[i] & 0xFF) / 255.0f, (rgba[i + 1] & 0xFF) / 255.0f, (rgba[i + 2] & 0xFF) / 255.0f, px);
            for (int c = 0; c < 3; c++) {
                out[i + c] = (byte) Math.round(Math.min(1.0f, Math.max(0.0f, px[c])) * 255.0f);
            }
            out[i + 3] = rgba[i + 3];
        }
        return out;
    }

    /**
     * GPU-Ausführung des Passes (verlangt einen aktuellen GL-Kontext): Residuum als {@code GL_TEXTURE_3D}
     * ({@code GL_RGB32F}, {@code NEAREST}); Quelle und Ziel dürfen beliebige Farbformate haben (RGBA8, RGBA16F,
     * RGBA32F).
     */
    public static final class GlPass implements AutoCloseable {

        private final ShaderProgram program;
        private final int lutTexture;
        private final int vao;
        private final Lut lut;

        /**
         * Lädt die LUT als 3D-Textur und kompiliert den Shader.
         *
         * @param lut LUT
         */
        public GlPass(Lut lut) {
            this.lut = Objects.requireNonNull(lut, "lut");
            this.program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
            int n = lut.size();
            FloatBuffer fb = MemoryUtil.memAllocFloat(n * n * n * 3);
            fb.put(lut.residual()).flip();
            lutTexture = GL11.glGenTextures();
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, lutTexture);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL12.GL_TEXTURE_3D, GL12.GL_TEXTURE_WRAP_R, GL12.GL_CLAMP_TO_EDGE);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
            GL12.glTexImage3D(GL12.GL_TEXTURE_3D, 0, GL30.GL_RGB32F, n, n, n, 0, GL11.GL_RGB, GL11.GL_FLOAT, fb);
            MemoryUtil.memFree(fb);
            vao = GL30.glGenVertexArrays();
        }

        /**
         * Liefert die GL-Textur-ID des 3D-Würfels.
         *
         * @return Textur-ID
         */
        public int lutTexture() {
            return lutTexture;
        }

        /**
         * Rendert die Quelltextur graduiert in das Ziel-FBO.
         *
         * @param sourceTexture 2D-Quelltextur (Filter {@code NEAREST}, gleiche Größe wie das Ziel)
         * @param width         Breite
         * @param height        Höhe
         * @param targetFbo     Ziel-Framebuffer
         */
        public void render(int sourceTexture, int width, int height, int targetFbo) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
            GL11.glViewport(0, 0, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            program.bind();
            program.setUniformInt("uSource", 0);
            program.setUniformInt("uLut", 1);
            program.setUniformInt("uSize", lut.size());
            GL20.glUniform3f(program.getUniformLocation("uDomainMin"), lut.domainMin(0),
                    lut.domainMin(1), lut.domainMin(2));
            GL20.glUniform3f(program.getUniformLocation("uDomainMax"), lut.domainMax(0),
                    lut.domainMax(1), lut.domainMax(2));
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, sourceTexture);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL12.GL_TEXTURE_3D, lutTexture);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            program.unbind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        }

        @Override
        public void close() {
            program.dispose();
            GL11.glDeleteTextures(lutTexture);
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
