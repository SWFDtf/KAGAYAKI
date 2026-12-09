package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;
import org.lwjgl.opengl.GL40;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;

/**
 * Weighted-Blended Order-Independent Transparency ({@code #1450}, McGuire/Bavoil): löst Überlappungsartefakte bei
 * tausenden halbtransparenten Rauch- und Magiepartikeln <em>ohne</em> CPU-Sortierung.
 *
 * <p>Jedes transparente Fragment mit Farbe {@code c}, Alpha {@code a} und Betrachtertiefe {@code z} schreibt in zwei
 * Ziele: {@code accum += (c·a, a) · w(z, a)} (additiv) und {@code reveal *= (1 − a)} (multiplikativ). Beides ist
 * kommutativ — die Zeichenreihenfolge ändert das Ergebnis nur um Gleitkomma-Rundung. Die Auflösung berechnet
 * {@code Σ(c·a·w) / Σ(a·w)} als mittlere Farbe und mischt sie mit der Abdeckung {@code 1 − reveal} über den
 * Hintergrund.</p>
 *
 * <p>Die Klasse enthält die CPU-Referenz ({@link Accumulator}) und denselben Algorithmus als GLSL-Bausteine
 * ({@link #ACCUMULATE_GLSL}, {@link #COMPOSITE_FRAGMENT_GLSL}); {@link GlPass} verwaltet Ziele, Blend-Zustand und
 * Auflösung auf der GPU (GL 4.1, {@code glBlendFunci}).</p>
 */
public final class WboitPass {

    /**
     * GLSL-Baustein für Fragment-Shader transparenter Objekte: deklariert {@code outAccum}/{@code outReveal} und
     * liefert {@code wboitWrite(color, viewDepth)}. {@code viewDepth} ist die positive Betrachtertiefe.
     */
    public static final String ACCUMULATE_GLSL = """
            layout(location = 0) out vec4 outAccum;
            layout(location = 1) out float outReveal;
            float wboitWeight(float viewDepth, float alpha) {
                float z = viewDepth;
                float s = z / 5.0;
                float t = z / 200.0;
                float w = 10.0 / (1.0e-5 + s * s + t * t * t * t * t * t);
                return alpha * clamp(w, 1.0e-2, 3.0e3);
            }
            void wboitWrite(vec4 color, float viewDepth) {
                float w = wboitWeight(viewDepth, color.a);
                outAccum = vec4(color.rgb * color.a, color.a) * w;
                outReveal = color.a;
            }
            """;

    /** Vertex-Shader der Auflösung: Vollbilddreieck ohne Vertexdaten. */
    public static final String COMPOSITE_VERTEX_GLSL = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader der Auflösung: mittlere Farbe über den Hintergrund mit Abdeckung {@code 1 − reveal}. */
    public static final String COMPOSITE_FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uAccum;
            uniform sampler2D uReveal;
            uniform sampler2D uBackground;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                vec4 bg = texelFetch(uBackground, p, 0);
                float reveal = texelFetch(uReveal, p, 0).r;
                if (reveal >= 1.0) {
                    fragColor = bg;
                    return;
                }
                vec4 accum = texelFetch(uAccum, p, 0);
                vec3 average = accum.rgb / max(accum.a, 1.0e-5);
                fragColor = vec4(average * (1.0 - reveal) + bg.rgb * reveal, bg.a);
            }
            """;

    private WboitPass() {
    }

    /**
     * Genauigkeit der Akkumulationsziele.
     */
    public enum Precision {
        /** {@code RGBA32F}/{@code R32F}: Reihenfolgeabweichung weit unter 1 LSB, auch bei tausenden Schichten. */
        FLOAT32(GL30.GL_RGBA32F, GL30.GL_R32F),
        /**
         * {@code RGBA16F}/{@code R16F}: halber Speicher; wegen der 11-Bit-Mantisse streut das Endbild bei
         * umgekehrter Reihenfolge um bis zu 2 LSB (gemessen, Apple M3), Überlauf bei sehr vielen hellen Schichten.
         */
        FLOAT16(GL30.GL_RGBA16F, GL30.GL_R16F);

        private final int accumFormat;
        private final int revealFormat;

        Precision(int accumFormat, int revealFormat) {
            this.accumFormat = accumFormat;
            this.revealFormat = revealFormat;
        }
    }

    /**
     * Gewichtungsfunktion {@code w(z, a)} (McGuire/Bavoil, Gleichung 10): nahe Fragmente zählen stärker.
     *
     * @param viewDepth positive Betrachtertiefe
     * @param alpha     Alpha des Fragments
     * @return Gewicht
     */
    public static float weight(float viewDepth, float alpha) {
        float s = viewDepth / 5.0f;
        float t = viewDepth / 200.0f;
        float w = 10.0f / (1.0e-5f + s * s + t * t * t * t * t * t);
        return alpha * Math.min(3.0e3f, Math.max(1.0e-2f, w));
    }

    /**
     * CPU-Referenz: akkumuliert Fragmente in {@code float}-Genauigkeit in beliebiger Reihenfolge und löst sie
     * über einen Hintergrund auf.
     */
    public static final class Accumulator {

        private final int width;
        private final int height;
        private final float[] accum;
        private final float[] reveal;

        /**
         * Erzeugt einen geleerten Akkumulator.
         *
         * @param width  Breite
         * @param height Höhe
         */
        public Accumulator(int width, int height) {
            this.width = width;
            this.height = height;
            this.accum = new float[width * height * 4];
            this.reveal = new float[width * height];
            clear();
        }

        /** Leert beide Ziele ({@code accum = 0}, {@code reveal = 1}). */
        public void clear() {
            Arrays.fill(accum, 0.0f);
            Arrays.fill(reveal, 1.0f);
        }

        /**
         * Akkumuliert ein Fragment.
         *
         * @param x         Spalte
         * @param y         Zeile
         * @param r         Rot (nicht vormultipliziert)
         * @param g         Grün
         * @param b         Blau
         * @param a         Alpha {@code 0..1}
         * @param viewDepth positive Betrachtertiefe
         */
        public void add(int x, int y, float r, float g, float b, float a, float viewDepth) {
            int p = y * width + x;
            float w = weight(viewDepth, a);
            accum[p * 4] += r * a * w;
            accum[p * 4 + 1] += g * a * w;
            accum[p * 4 + 2] += b * a * w;
            accum[p * 4 + 3] += a * w;
            reveal[p] *= 1.0f - a;
        }

        /**
         * Löst die Akkumulation über einen Hintergrund auf.
         *
         * @param backgroundRgba Hintergrund {@code RGBA} als Float ({@code width · height · 4})
         * @return Ergebnis {@code RGBA} als Float
         */
        public float[] resolve(float[] backgroundRgba) {
            Objects.requireNonNull(backgroundRgba, "backgroundRgba");
            float[] out = new float[width * height * 4];
            for (int p = 0; p < width * height; p++) {
                float rv = reveal[p];
                if (rv >= 1.0f) {
                    System.arraycopy(backgroundRgba, p * 4, out, p * 4, 4);
                    continue;
                }
                for (int c = 0; c < 3; c++) {
                    out[p * 4 + c] = accum[p * 4 + c] / Math.max(accum[p * 4 + 3], 1.0e-5f) * (1.0f - rv)
                            + backgroundRgba[p * 4 + c] * rv;
                }
                out[p * 4 + 3] = backgroundRgba[p * 4 + 3];
            }
            return out;
        }

        /**
         * Liefert die Breite.
         *
         * @return Pixel
         */
        public int width() {
            return width;
        }

        /**
         * Liefert die Höhe.
         *
         * @return Pixel
         */
        public int height() {
            return height;
        }
    }

    /**
     * GPU-Ausführung (aktueller GL-Kontext, GL 4.1): zwei Ziele ({@code accum}, {@code reveal}), Blend-Zustand
     * für die Akkumulation und Auflösung in ein Ziel-FBO.
     */
    public static final class GlPass implements AutoCloseable {

        private final int width;
        private final int height;
        private final int accumTexture;
        private final int revealTexture;
        private final int fbo;
        private final ShaderProgram composite;
        private final int vao;

        /**
         * Legt die Akkumulationsziele an.
         *
         * @param width     Breite
         * @param height    Höhe
         * @param precision Genauigkeit der Ziele
         */
        public GlPass(int width, int height, Precision precision) {
            this.width = width;
            this.height = height;
            this.accumTexture = target(precision.accumFormat, GL11.GL_RGBA);
            this.revealTexture = target(precision.revealFormat, GL11.GL_RED);
            this.fbo = GL30.glGenFramebuffers();
            this.composite = new ShaderProgram(COMPOSITE_VERTEX_GLSL, COMPOSITE_FRAGMENT_GLSL);
            this.vao = GL30.glGenVertexArrays();
        }

        private int target(int internalFormat, int format) {
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL32.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL32.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, width, height, 0, format, GL11.GL_FLOAT,
                    (ByteBuffer) null);
            return tex;
        }

        /**
         * Beginnt die Akkumulation: bindet die Ziele (und die Opak-Tiefe zum Testen), leert sie und setzt den
         * Blend-Zustand ({@code accum}: {@code ONE, ONE}; {@code reveal}: {@code ZERO, ONE_MINUS_SRC_COLOR}).
         * Tiefenschreiben ist aus.
         *
         * @param opaqueDepthTexture Tiefentextur der opaken Geometrie ({@code DEPTH_COMPONENT}) oder {@code 0}
         *                           für keinen Tiefentest
         */
        public void begin(int opaqueDepthTexture) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    accumTexture, 0);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT1, GL11.GL_TEXTURE_2D,
                    revealTexture, 0);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D,
                    opaqueDepthTexture, 0);
            GL20.glDrawBuffers(new int[]{GL30.GL_COLOR_ATTACHMENT0, GL30.GL_COLOR_ATTACHMENT1});
            GL11.glViewport(0, 0, width, height);
            GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[]{0.0f, 0.0f, 0.0f, 0.0f});
            GL30.glClearBufferfv(GL11.GL_COLOR, 1, new float[]{1.0f, 0.0f, 0.0f, 0.0f});
            GL11.glEnable(GL11.GL_BLEND);
            GL40.glBlendFunci(0, GL11.GL_ONE, GL11.GL_ONE);
            GL40.glBlendFunci(1, GL11.GL_ZERO, GL11.GL_ONE_MINUS_SRC_COLOR);
            if (opaqueDepthTexture != 0) {
                GL11.glEnable(GL11.GL_DEPTH_TEST);
            } else {
                GL11.glDisable(GL11.GL_DEPTH_TEST);
            }
            GL11.glDepthMask(false);
        }

        /** Beendet die Akkumulation und stellt Blend-/Tiefenzustand zurück. */
        public void end() {
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_BLEND);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        }

        /**
         * Löst die Akkumulation über den Hintergrund auf.
         *
         * @param backgroundTexture Hintergrund (opak gerendert, {@code NEAREST})
         * @param targetFbo         Ziel-Framebuffer
         */
        public void composite(int backgroundTexture, int targetFbo) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
            GL11.glViewport(0, 0, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            composite.bind();
            composite.setUniformInt("uAccum", 0);
            composite.setUniformInt("uReveal", 1);
            composite.setUniformInt("uBackground", 2);
            bind(0, accumTexture);
            bind(1, revealTexture);
            bind(2, backgroundTexture);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            composite.unbind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        }

        private static void bind(int unit, int texture) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        }

        @Override
        public void close() {
            composite.dispose();
            GL11.glDeleteTextures(new int[]{accumTexture, revealTexture});
            GL30.glDeleteFramebuffers(fbo);
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
