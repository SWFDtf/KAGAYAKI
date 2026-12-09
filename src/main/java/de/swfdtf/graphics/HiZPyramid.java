package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Hierarchical-Z-Tiefenpyramide ({@code #1628}) mit konservativen Fernwerten: Nach dem Depth-Pre-Pass entsteht eine
 * log2-Mip-Kette, in der jeder Texel von Mip {@code k+1} exakt der <em>fernste</em> Wert der vier Vorgänger-Texel
 * (2×2-Block in Mip {@code k}) ist — {@code max} bei klassischer Tiefe, {@code min} bei Reversed-Z
 * ({@code near = 1}, {@code far = 0}). Damit gilt für Occlusion-Culling und SSR-Raymarching: ein Objekt, dessen
 * nächster Tiefenwert hinter dem Pyramidenwert liegt, ist garantiert vollständig verdeckt.
 *
 * <p>Mip-Größen sind {@code max(1, w/2) × max(1, h/2)} (ganzzahlig abgerundet, wie es eine GL-Mip-Kette verlangt)
 * bis {@code 1×1}. Bei gerader Größe sind es exakt die vier Vorgänger; bei ungerader Breite/Höhe deckt der letzte
 * Zieltexel einer Zeile/Spalte zusätzlich den überzähligen Randtexel ab (bis zu 3×3 Vorgänger), sodass nie ein
 * Quelltexel unberücksichtigt bleibt und die Pyramide konservativ bleibt.</p>
 *
 * <p>Die Klasse enthält die CPU-Referenz ({@link #build}) und denselben Algorithmus als GLSL-Shader
 * ({@link #FRAGMENT_SHADER_GLSL}); {@link GlBuilder} erzeugt die Pyramide als {@code R32F}-Textur mit allen Mips
 * auf der GPU (nur GL 3.3-Funktionen).</p>
 */
public final class HiZPyramid {

    /** Vertex-Shader: Vollbilddreieck ohne Vertexdaten. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /**
     * Fragment-Shader: fernster Wert des 2×2-Blocks (letzter Zieltexel einer ungeraden Zeile/Spalte: bis 3 breit).
     * {@code uSrc} ist der Vorgänger-Mip (Basisebene der Textur).
     */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSrc;
            uniform ivec2 uSrcSize;
            uniform ivec2 uDstSize;
            uniform int uReversed;
            out vec4 fragColor;
            void main() {
                ivec2 d = ivec2(gl_FragCoord.xy);
                ivec2 s = min(d * 2, uSrcSize - 1);
                ivec2 e = ivec2(d.x == uDstSize.x - 1 ? uSrcSize.x - 1 : s.x + 1,
                        d.y == uDstSize.y - 1 ? uSrcSize.y - 1 : s.y + 1);
                float r = texelFetch(uSrc, s, 0).r;
                for (int y = s.y; y <= e.y; y++) {
                    for (int x = s.x; x <= e.x; x++) {
                        float v = texelFetch(uSrc, ivec2(x, y), 0).r;
                        r = uReversed != 0 ? min(r, v) : max(r, v);
                    }
                }
                fragColor = vec4(r, 0.0, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader der Kopie von Level 0 (Tiefentextur → {@code R32F}). */
    public static final String COPY_FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSrc;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(texelFetch(uSrc, ivec2(gl_FragCoord.xy), 0).r, 0.0, 0.0, 1.0);
            }
            """;

    /** Tiefenkonvention, die festlegt, welcher Wert „fern“ ist. */
    public enum Convention {
        /** Klassisch ({@code near = 0}, {@code far = 1}): fern = {@code max}. */
        STANDARD,
        /** Reversed-Z ({@code near = 1}, {@code far = 0}): fern = {@code min}. */
        REVERSED_Z;

        /**
         * Liefert den ferneren von zwei Tiefenwerten.
         *
         * @param a Wert A
         * @param b Wert B
         * @return der fernere Wert
         */
        public float farther(float a, float b) {
            return this == REVERSED_Z ? Math.min(a, b) : Math.max(a, b);
        }

        /**
         * Liefert den näheren von zwei Tiefenwerten.
         *
         * @param a Wert A
         * @param b Wert B
         * @return der nähere Wert
         */
        public float nearer(float a, float b) {
            return this == REVERSED_Z ? Math.max(a, b) : Math.min(a, b);
        }

        /**
         * Prüft, ob {@code a} strikt weiter entfernt ist als {@code b}.
         *
         * @param a Wert A
         * @param b Wert B
         * @return {@code true}, wenn {@code a} hinter {@code b} liegt
         */
        public boolean isBehind(float a, float b) {
            return this == REVERSED_Z ? a < b : a > b;
        }
    }

    private final Convention convention;
    private final List<float[]> levels = new ArrayList<>();
    private final List<int[]> sizes = new ArrayList<>();

    private HiZPyramid(Convention convention) {
        this.convention = convention;
    }

    /**
     * Baut die Pyramide aus einem Tiefenpuffer (CPU-Referenz).
     *
     * @param depth      Tiefenwerte, Zeile 0 zuerst ({@code width · height})
     * @param width      Breite
     * @param height     Höhe
     * @param convention Tiefenkonvention
     * @return Pyramide mit allen Mips bis {@code 1×1}
     * @throws IllegalArgumentException bei ungültiger Größe oder Länge
     */
    public static HiZPyramid build(float[] depth, int width, int height, Convention convention) {
        Objects.requireNonNull(depth, "depth");
        Objects.requireNonNull(convention, "convention");
        if (width < 1 || height < 1 || depth.length != width * height) {
            throw new IllegalArgumentException("Größe " + width + "x" + height + " passt nicht zu " + depth.length);
        }
        HiZPyramid pyramid = new HiZPyramid(convention);
        pyramid.levels.add(depth.clone());
        pyramid.sizes.add(new int[]{width, height});
        int w = width;
        int h = height;
        float[] src = pyramid.levels.get(0);
        while (w > 1 || h > 1) {
            int nw = Math.max(1, w / 2);
            int nh = Math.max(1, h / 2);
            float[] dst = new float[nw * nh];
            for (int y = 0; y < nh; y++) {
                for (int x = 0; x < nw; x++) {
                    int x0 = Math.min(2 * x, w - 1);
                    int y0 = Math.min(2 * y, h - 1);
                    int x1 = x == nw - 1 ? w - 1 : x0 + 1;
                    int y1 = y == nh - 1 ? h - 1 : y0 + 1;
                    float far = src[y0 * w + x0];
                    for (int yy = y0; yy <= y1; yy++) {
                        for (int xx = x0; xx <= x1; xx++) {
                            far = convention.farther(far, src[yy * w + xx]);
                        }
                    }
                    dst[y * nw + x] = far;
                }
            }
            pyramid.levels.add(dst);
            pyramid.sizes.add(new int[]{nw, nh});
            src = dst;
            w = nw;
            h = nh;
        }
        return pyramid;
    }

    /**
     * Liefert die Anzahl der Mip-Ebenen ({@code floor(log2(max(w, h))) + 1}).
     *
     * @return Ebenen
     */
    public int levels() {
        return levels.size();
    }

    /**
     * Liefert die Breite einer Ebene.
     *
     * @param level Mip-Ebene
     * @return Breite
     */
    public int width(int level) {
        return sizes.get(level)[0];
    }

    /**
     * Liefert die Höhe einer Ebene.
     *
     * @param level Mip-Ebene
     * @return Höhe
     */
    public int height(int level) {
        return sizes.get(level)[1];
    }

    /**
     * Liefert den Tiefenwert eines Texels.
     *
     * @param level Mip-Ebene
     * @param x     Spalte
     * @param y     Zeile
     * @return konservativer Fernwert
     */
    public float get(int level, int x, int y) {
        return levels.get(level)[y * sizes.get(level)[0] + x];
    }

    /**
     * Liefert eine Kopie einer Ebene.
     *
     * @param level Mip-Ebene
     * @return Werte, Zeile 0 zuerst
     */
    public float[] level(int level) {
        return levels.get(level).clone();
    }

    /**
     * Liefert die Tiefenkonvention.
     *
     * @return Konvention
     */
    public Convention convention() {
        return convention;
    }

    /**
     * GPU-Aufbau der Pyramide als {@code R32F}-Textur mit allen Mips (aktueller GL-Kontext). Jede Ebene wird in
     * einem eigenen Vollbild-Pass aus der vorherigen gerechnet; beim Lesen sind {@code GL_TEXTURE_BASE_LEVEL} und
     * {@code GL_TEXTURE_MAX_LEVEL} auf die Quellebene begrenzt (kein Feedback-Loop).
     */
    public static final class GlBuilder implements AutoCloseable {

        private final int width;
        private final int height;
        private final int levelCount;
        private final Convention convention;
        private final int texture;
        private final int fbo;
        private final int vao;
        private final ShaderProgram copy;
        private final ShaderProgram reduce;

        /**
         * Legt die Pyramiden-Textur und die Shader an.
         *
         * @param width      Breite der Tiefentextur
         * @param height     Höhe der Tiefentextur
         * @param convention Tiefenkonvention
         */
        public GlBuilder(int width, int height, Convention convention) {
            this.width = width;
            this.height = height;
            this.convention = Objects.requireNonNull(convention, "convention");
            int count = 1;
            for (int w = width, h = height; w > 1 || h > 1; w = Math.max(1, w / 2), h = Math.max(1, h / 2)) {
                count++;
            }
            this.levelCount = count;
            texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST_MIPMAP_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            int w = width;
            int h = height;
            for (int level = 0; level < levelCount; level++) {
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, level, GL30.GL_R32F, w, h, 0, GL11.GL_RED, GL11.GL_FLOAT,
                        (ByteBuffer) null);
                w = Math.max(1, w / 2);
                h = Math.max(1, h / 2);
            }
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_BASE_LEVEL, 0);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, levelCount - 1);
            fbo = GL30.glGenFramebuffers();
            vao = GL30.glGenVertexArrays();
            copy = new ShaderProgram(VERTEX_SHADER_GLSL, COPY_FRAGMENT_SHADER_GLSL);
            reduce = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
        }

        /**
         * Liefert die Zahl der Mip-Ebenen.
         *
         * @return Ebenen
         */
        public int levels() {
            return levelCount;
        }

        /**
         * Liefert die GL-Textur-ID der Pyramide ({@code R32F}, alle Mips; Basis-/Max-Level sind nach {@link #build}
         * zurückgesetzt).
         *
         * @return Textur-ID
         */
        public int texture() {
            return texture;
        }

        /**
         * Baut die Pyramide aus einer Tiefentextur (z. B. {@code DEPTH_COMPONENT32F} nach dem Depth-Pre-Pass;
         * Vergleichsmodus aus, Filter {@code NEAREST}).
         *
         * @param depthTexture Tiefentextur gleicher Größe
         */
        public void build(int depthTexture) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL30.glBindVertexArray(vao);
            attach(0);
            GL11.glViewport(0, 0, width, height);
            copy.bind();
            copy.setUniformInt("uSrc", 0);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTexture);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            copy.unbind();
            reduce.bind();
            reduce.setUniformInt("uSrc", 0);
            reduce.setUniformInt("uReversed", convention == Convention.REVERSED_Z ? 1 : 0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            int sw = width;
            int sh = height;
            for (int level = 1; level < levelCount; level++) {
                int dw = Math.max(1, sw / 2);
                int dh = Math.max(1, sh / 2);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_BASE_LEVEL, level - 1);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, level - 1);
                attach(level);
                GL11.glViewport(0, 0, dw, dh);
                GL20.glUniform2i(reduce.getUniformLocation("uSrcSize"), sw, sh);
                GL20.glUniform2i(reduce.getUniformLocation("uDstSize"), dw, dh);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                sw = dw;
                sh = dh;
            }
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_BASE_LEVEL, 0);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, levelCount - 1);
            reduce.unbind();
            GL30.glBindVertexArray(0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        }

        private void attach(int level) {
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture,
                    level);
        }

        @Override
        public void close() {
            copy.dispose();
            reduce.dispose();
            GL11.glDeleteTextures(texture);
            GL30.glDeleteFramebuffers(fbo);
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
