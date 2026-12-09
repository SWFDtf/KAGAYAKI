package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Pixel-Art-Upscaling-Suite ({@code #1438}): vier umschaltbare Subpixel-Pässe ({@link Pass}) für Retro-Assets auf
 * hochauflösenden Monitoren, jeweils als GLSL-Fragment-Shader ({@link #FRAGMENT_SHADER_GLSL}) und als
 * CPU-Referenz ({@link #scaleRgb}) mit demselben Algorithmus.
 *
 * <p><b>Algorithmen sind Eigenentwürfe im Stil der Vorbilder, keine Portierungen</b> (xBRZ ist GPLv3 und kann in
 * dieses MIT-Projekt nicht übernommen werden; ScaleFX und OmniScale liegen nur als Shader unter eigenen Lizenzen
 * vor). Gemeinsam ist den drei kantengerichteten Pässen das Prinzip einer Zelle aus vier Quellpixeln
 * {@code A B / C D} um den Ausgabepunkt:</p>
 * <ul>
 *   <li>Alle vier Ecken ähnlich: bilineare Interpolation (weiche Verläufe bleiben weich).</li>
 *   <li>Genau eine Ecke weicht von den drei anderen ab und setzt sich nach außen fort (kein einzelner Punkt):
 *       45°-Diagonalkante, die Ecke wird als Dreieck mit Kathetenlänge {@code 0,5} abgeschnitten. Die Kante
 *       liegt exakt auf der idealen Diagonale durch die Mitten der Treppenstufen.</li>
 *   <li>Zwei benachbarte Ecken gegen zwei andere: waagerechte bzw. senkrechte Kante an der Pixelgrenze.</li>
 *   <li>Sonst (Punkte, Schachbrett, mehrere Farben): scharf gestellte Bilinear-Interpolation.</li>
 * </ul>
 * <p>Die Pässe unterscheiden sich in der Rampenbreite des Kantenübergangs und der Farbtoleranz:
 * {@link Pass#XBRZ} ({@code 1} Ausgabepixel Kantenglättung), {@link Pass#SCALEFX} (harte, scharfe Kanten ohne
 * Mischfarben), {@link Pass#OMNISCALE} ({@code 2} Pixel, großzügigere Toleranz für Verläufe).
 * {@link Pass#SHARP_BILINEAR} ist die bekannte scharfe Bilinear-Skalierung ohne Kantenerkennung (Übergang genau
 * ein Ausgabepixel breit). Quellpixel werden per {@code texelFetch} gelesen ({@code NEAREST}); die Skalierung muss
 * nicht ganzzahlig sein, die Kantenglättung rechnet in Ausgabepixeln.</p>
 */
public final class PixelScalerPipeline {

    /** Umschaltbare Upscaling-Pässe. */
    public enum Pass {
        /** Kantengerichtet, {@code 1} Ausgabepixel Kantenglättung, Toleranz {@code 0,0144}. */
        XBRZ(0.0144f, 1.0f, 0),
        /** Kantengerichtet, harte Kanten ohne Mischfarben, strenge Toleranz {@code 0,0036}. */
        SCALEFX(0.0036f, 0.0f, 1),
        /** Kantengerichtet, {@code 2} Ausgabepixel weiche Kanten, großzügige Toleranz {@code 0,04}. */
        OMNISCALE(0.04f, 2.0f, 2),
        /** Scharfe Bilinear-Skalierung ohne Kantenerkennung. */
        SHARP_BILINEAR(0.0f, 1.0f, 3);

        private final float tolerance;
        private final float aa;
        private final int shaderMode;

        Pass(float tolerance, float aa, int shaderMode) {
            this.tolerance = tolerance;
            this.aa = aa;
            this.shaderMode = shaderMode;
        }

        /**
         * Liefert die Farbtoleranz (quadrierte, luma-gewichtete Distanz).
         *
         * @return Toleranz
         */
        public float tolerance() {
            return tolerance;
        }

        /**
         * Liefert die Rampenbreite des Kantenübergangs.
         *
         * @return Ausgabepixel ({@code 0} = hart)
         */
        public float edgeWidth() {
            return aa;
        }
    }

    /** Vertex-Shader: Vollbilddreieck ohne Vertexdaten. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader aller vier Pässe (Umschaltung über {@code uMode}). */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform ivec2 uSrcSize;
            uniform float uScale;
            uniform int uMode;
            uniform float uTolerance;
            uniform float uAa;
            out vec4 fragColor;

            vec3 px(ivec2 p) {
                return texelFetch(uSource, clamp(p, ivec2(0), uSrcSize - 1), 0).rgb;
            }
            bool sim(vec3 a, vec3 b) {
                vec3 d = a - b;
                return dot(d * d, vec3(0.299, 0.587, 0.114)) <= uTolerance;
            }
            float cover(float d) {
                return uAa <= 0.0 ? (d >= 0.0 ? 1.0 : 0.0) : clamp(0.5 + d / uAa, 0.0, 1.0);
            }
            vec2 ramp(vec2 t) {
                return uAa <= 0.0 ? step(vec2(0.5), t)
                        : clamp((t - 0.5) * (uScale / uAa) + 0.5, 0.0, 1.0);
            }
            vec3 bil(vec3 a, vec3 b, vec3 c, vec3 d, vec2 w) {
                return mix(mix(a, b, w.x), mix(c, d, w.x), w.y);
            }
            vec3 cut(vec3 x, vec3 m, vec2 corner, vec2 t) {
                float d = (0.5 - (abs(t.x - corner.x) + abs(t.y - corner.y))) * 0.70710678 * uScale;
                return mix(m, x, cover(d));
            }
            vec3 edgeDirected(ivec2 i, vec2 t, vec3 a, vec3 b, vec3 c, vec3 d) {
                bool ab = sim(a, b);
                bool ac = sim(a, c);
                bool ad = sim(a, d);
                bool bc = sim(b, c);
                bool bd = sim(b, d);
                bool cd = sim(c, d);
                if (ab && ac && ad && bc && bd && cd) {
                    return bil(a, b, c, d, t);
                }
                if (bc && bd && cd && !ab && !ac && !ad) {
                    if (sim(a, px(i + ivec2(-1, 0))) || sim(a, px(i + ivec2(0, -1)))) {
                        return cut(a, d, vec2(0.0, 0.0), t);
                    }
                } else if (ac && ad && cd && !ab && !bc && !bd) {
                    if (sim(b, px(i + ivec2(2, 0))) || sim(b, px(i + ivec2(1, -1)))) {
                        return cut(b, c, vec2(1.0, 0.0), t);
                    }
                } else if (ab && ad && bd && !ac && !bc && !cd) {
                    if (sim(c, px(i + ivec2(-1, 1))) || sim(c, px(i + ivec2(0, 2)))) {
                        return cut(c, b, vec2(0.0, 1.0), t);
                    }
                } else if (ab && ac && bc && !ad && !bd && !cd) {
                    if (sim(d, px(i + ivec2(2, 1))) || sim(d, px(i + ivec2(1, 2)))) {
                        return cut(d, a, vec2(1.0, 1.0), t);
                    }
                }
                if (ab && cd && !ac && !bd) {
                    return mix(mix(c, d, t.x), mix(a, b, t.x), cover((0.5 - t.y) * uScale));
                }
                if (ac && bd && !ab && !cd) {
                    return mix(mix(b, d, t.y), mix(a, c, t.y), cover((0.5 - t.x) * uScale));
                }
                return bil(a, b, c, d, ramp(t));
            }
            void main() {
                vec2 ps = gl_FragCoord.xy / uScale - 0.5;
                ivec2 i = ivec2(floor(ps));
                vec2 t = ps - vec2(i);
                vec3 a = px(i);
                vec3 b = px(i + ivec2(1, 0));
                vec3 c = px(i + ivec2(0, 1));
                vec3 d = px(i + ivec2(1, 1));
                vec3 result = uMode == 3 ? bil(a, b, c, d, ramp(t)) : edgeDirected(i, t, a, b, c, d);
                fragColor = vec4(result, 1.0);
            }
            """;

    private PixelScalerPipeline() {
    }

    // ---------------------------------------------------------------------------------------------------------
    // CPU-Referenz (identischer Algorithmus in Float-Arithmetik)
    // ---------------------------------------------------------------------------------------------------------

    private static final class Ctx {
        final float[] src;
        final int w;
        final int h;
        final float scale;
        final float tol;
        final float aa;

        Ctx(float[] src, int w, int h, float scale, Pass pass) {
            this.src = src;
            this.w = w;
            this.h = h;
            this.scale = scale;
            this.tol = pass.tolerance();
            this.aa = pass.edgeWidth();
        }

        float[] px(int x, int y) {
            int cx = Math.max(0, Math.min(w - 1, x));
            int cy = Math.max(0, Math.min(h - 1, y));
            int o = (cy * w + cx) * 3;
            return new float[]{src[o], src[o + 1], src[o + 2]};
        }

        boolean sim(float[] a, float[] b) {
            float dr = a[0] - b[0];
            float dg = a[1] - b[1];
            float db = a[2] - b[2];
            return dr * dr * 0.299f + dg * dg * 0.587f + db * db * 0.114f <= tol;
        }

        float cover(float d) {
            if (aa <= 0.0f) {
                return d >= 0.0f ? 1.0f : 0.0f;
            }
            return clamp(0.5f + d / aa);
        }

        float ramp(float t) {
            if (aa <= 0.0f) {
                return t >= 0.5f ? 1.0f : 0.0f;
            }
            return clamp((t - 0.5f) * (scale / aa) + 0.5f);
        }
    }

    private static float clamp(float v) {
        return v < 0.0f ? 0.0f : Math.min(v, 1.0f);
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[]{a[0] * (1.0f - t) + b[0] * t, a[1] * (1.0f - t) + b[1] * t,
            a[2] * (1.0f - t) + b[2] * t};
    }

    private static float[] bil(float[] a, float[] b, float[] c, float[] d, float wx, float wy) {
        return mix(mix(a, b, wx), mix(c, d, wx), wy);
    }

    private static float[] cut(Ctx k, float[] x, float[] m, float cx, float cy, float tx, float ty) {
        float d = (0.5f - (Math.abs(tx - cx) + Math.abs(ty - cy))) * 0.70710678f * k.scale;
        return mix(m, x, k.cover(d));
    }

    private static float[] edgeDirected(Ctx k, int ix, int iy, float tx, float ty, float[] a, float[] b, float[] c,
                                        float[] d) {
        boolean ab = k.sim(a, b);
        boolean ac = k.sim(a, c);
        boolean ad = k.sim(a, d);
        boolean bc = k.sim(b, c);
        boolean bd = k.sim(b, d);
        boolean cd = k.sim(c, d);
        if (ab && ac && ad && bc && bd && cd) {
            return bil(a, b, c, d, tx, ty);
        }
        if (bc && bd && cd && !ab && !ac && !ad) {
            if (k.sim(a, k.px(ix - 1, iy)) || k.sim(a, k.px(ix, iy - 1))) {
                return cut(k, a, d, 0.0f, 0.0f, tx, ty);
            }
        } else if (ac && ad && cd && !ab && !bc && !bd) {
            if (k.sim(b, k.px(ix + 2, iy)) || k.sim(b, k.px(ix + 1, iy - 1))) {
                return cut(k, b, c, 1.0f, 0.0f, tx, ty);
            }
        } else if (ab && ad && bd && !ac && !bc && !cd) {
            if (k.sim(c, k.px(ix - 1, iy + 1)) || k.sim(c, k.px(ix, iy + 2))) {
                return cut(k, c, b, 0.0f, 1.0f, tx, ty);
            }
        } else if (ab && ac && bc && !ad && !bd && !cd) {
            if (k.sim(d, k.px(ix + 2, iy + 1)) || k.sim(d, k.px(ix + 1, iy + 2))) {
                return cut(k, d, a, 1.0f, 1.0f, tx, ty);
            }
        }
        if (ab && cd && !ac && !bd) {
            return mix(mix(c, d, tx), mix(a, b, tx), k.cover((0.5f - ty) * k.scale));
        }
        if (ac && bd && !ab && !cd) {
            return mix(mix(b, d, ty), mix(a, c, ty), k.cover((0.5f - tx) * k.scale));
        }
        return bil(a, b, c, d, k.ramp(tx), k.ramp(ty));
    }

    /**
     * Skaliert ein RGB-Bild (CPU-Referenz).
     *
     * @param rgb    Quelle, {@code 3 · width · height} Float-Werte {@code 0..1}, Zeile für Zeile
     * @param width  Quellbreite
     * @param height Quellhöhe
     * @param factor Skalierungsfaktor ({@code >= 1}); Ausgabe ist {@code width·factor × height·factor}
     * @param pass   Upscaling-Pass
     * @return Ausgabe, {@code 3 · outW · outH} Float-Werte
     */
    public static float[] scaleRgb(float[] rgb, int width, int height, int factor, Pass pass) {
        if (factor < 1) {
            throw new IllegalArgumentException("Faktor muss >= 1 sein");
        }
        int ow = width * factor;
        int oh = height * factor;
        float scale = factor;
        Ctx k = new Ctx(rgb, width, height, scale, pass);
        float[] out = new float[ow * oh * 3];
        for (int oy = 0; oy < oh; oy++) {
            for (int ox = 0; ox < ow; ox++) {
                float psx = (ox + 0.5f) / scale - 0.5f;
                float psy = (oy + 0.5f) / scale - 0.5f;
                int ix = (int) Math.floor(psx);
                int iy = (int) Math.floor(psy);
                float tx = psx - ix;
                float ty = psy - iy;
                float[] a = k.px(ix, iy);
                float[] b = k.px(ix + 1, iy);
                float[] c = k.px(ix, iy + 1);
                float[] d = k.px(ix + 1, iy + 1);
                float[] r = pass == Pass.SHARP_BILINEAR ? bil(a, b, c, d, k.ramp(tx), k.ramp(ty))
                        : edgeDirected(k, ix, iy, tx, ty, a, b, c, d);
                int o = (oy * ow + ox) * 3;
                out[o] = r[0];
                out[o + 1] = r[1];
                out[o + 2] = r[2];
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------------------
    // GPU-Ausführung
    // ---------------------------------------------------------------------------------------------------------

    /** GPU-Ausführung des Pixel-Scalers (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private final ShaderProgram program;
        private final int vao;

        /** Übersetzt das Programm und legt das leere VAO an. */
        public GlPass() {
            this.program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
            this.vao = GL30.glGenVertexArrays();
        }

        /**
         * Skaliert die Quelltextur in das Ziel-FBO.
         *
         * @param sourceTexture RGBA-Quelltextur (Filter {@code NEAREST})
         * @param srcWidth      Quellbreite
         * @param srcHeight     Quellhöhe
         * @param scale         Ausgabepixel je Quellpixel
         * @param pass          Pass
         * @param targetFbo     Ziel-Framebuffer
         * @param outWidth      Zielbreite
         * @param outHeight     Zielhöhe
         */
        public void render(int sourceTexture, int srcWidth, int srcHeight, float scale, Pass pass, int targetFbo,
                           int outWidth, int outHeight) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
            GL11.glViewport(0, 0, outWidth, outHeight);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            program.bind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, sourceTexture);
            program.setUniformInt("uSource", 0);
            GL20.glUniform2i(program.getUniformLocation("uSrcSize"), srcWidth, srcHeight);
            program.setUniformFloat("uScale", scale);
            program.setUniformInt("uMode", pass.shaderMode);
            program.setUniformFloat("uTolerance", pass.tolerance());
            program.setUniformFloat("uAa", pass.edgeWidth());
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            program.unbind();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        }

        @Override
        public void close() {
            program.dispose();
            GL30.glDeleteVertexArrays(vao);
        }
    }
}
