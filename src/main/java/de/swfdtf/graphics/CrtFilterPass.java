package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import java.util.stream.IntStream;

/**
 * CRT-Phosphor- und Scanline-Display-Pipeline ({@code #1439}): simuliert Aperture-Grille und Shadow-Mask,
 * Strahl-Konvergenz, Halation und eine subtile Glaswölbung auflösungsunabhängig.
 *
 * <p><b>Moiré-Freiheit durch analytische Integration.</b> Maske und Scanlines sind Kosinusfunktionen der
 * Bildschirmposition. Statt sie am Pixelmittelpunkt abzutasten, wird ihr Mittelwert über die Pixelfläche
 * ({@code Boxfilter}) exakt berechnet: Der Mittelwert von {@code cos(2π(a·x + c))} über ein Intervall der Breite
 * {@code w} ist {@code sinc(a·w) · cos(2π(a·xc + c))} mit der Intervallmitte {@code xc}. Die abgetastete Maske
 * enthält damit nur die Grundfrequenz der Maske (und bei der Shadow-Mask deren Summen-/Differenzfrequenz) und keine
 * Oberwellen, die an der Pixelgrenze auf niedrige Frequenzen falten würden (Interferenzstreifen). Das gilt für
 * beliebige, auch nicht ganzzahlige Verhältnisse von Maskenabstand zu Pixelraster. Alle Größen sind relativ
 * angegeben: der Triadenabstand ist {@code Ausgabebreite / triadsAcross}, der Scanline-Abstand eine Quellzeile.</p>
 *
 * <p>Je Pixel: Glaswölbung (Rückwärts-Verzerrung der Quellkoordinate) → Konvergenz (R/B horizontal um
 * {@code ±convergence} Quellpixel versetzt) → Halation (16 Abtastungen auf zwei Ringen, additiv) → Scanline- und
 * Maskenmodulation (mittelwert-erhaltend, {@code 1 + s·cos(…)}). Es wird nicht geklemmt; ein {@code RGBA8}-Ziel
 * klemmt selbst. Der GLSL-Shader ({@link #FRAGMENT_SHADER_GLSL}) und die CPU-Referenz ({@link #apply}) rechnen
 * identisch.</p>
 */
public final class CrtFilterPass {

    /** Phosphor-Maskentyp. */
    public enum Mask {
        /** Keine Maske. */
        NONE(0),
        /** Aperture-Grille: senkrechte RGB-Streifen (Trinitron-artig). */
        APERTURE_GRILLE(1),
        /** Shadow-Mask: versetztes Punktgitter. */
        SHADOW_MASK(2);

        private final int shaderValue;

        Mask(int shaderValue) {
            this.shaderValue = shaderValue;
        }
    }

    /**
     * Einstellungen des Filters.
     *
     * @param mask             Maskentyp
     * @param maskStrength     Maskenstärke {@code 0..1} (Modulationstiefe um den Mittelwert 1)
     * @param triadsAcross     Zahl der RGB-Triaden über die Bildschirmbreite ({@code > 0}); Triadenabstand =
     *                         Ausgabebreite / {@code triadsAcross}
     * @param scanlineStrength Scanline-Stärke {@code 0..1}
     * @param convergence      Versatz von Rot/Blau in Quellpixeln (Rot nach links, Blau nach rechts)
     * @param halation         Stärke des Halation-Glühens {@code >= 0}
     * @param halationRadius   Radius des inneren Rings in Quellpixeln
     * @param curvature        Wölbung {@code >= 0} ({@code 0} = flach)
     */
    public record Settings(Mask mask, float maskStrength, float triadsAcross, float scanlineStrength,
                           float convergence, float halation, float halationRadius, float curvature) {

        /**
         * Validiert die Einstellungen.
         *
         * @param mask             Maskentyp
         * @param maskStrength     Maskenstärke
         * @param triadsAcross     Triaden über die Breite
         * @param scanlineStrength Scanline-Stärke
         * @param convergence      Konvergenzversatz
         * @param halation         Halation
         * @param halationRadius   Halation-Radius
         * @param curvature        Wölbung
         */
        public Settings {
            if (mask == null) {
                throw new IllegalArgumentException("mask");
            }
            if (maskStrength < 0.0f || maskStrength > 1.0f || scanlineStrength < 0.0f || scanlineStrength > 1.0f
                    || triadsAcross <= 0.0f || halation < 0.0f || halationRadius < 0.0f || curvature < 0.0f) {
                throw new IllegalArgumentException("Ungültige CRT-Einstellungen");
            }
        }

        /**
         * Liefert die Standardeinstellungen (Aperture-Grille, 640 Triaden, moderate Effekte).
         *
         * @return Einstellungen
         */
        public static Settings defaults() {
            return new Settings(Mask.APERTURE_GRILLE, 0.5f, 640.0f, 0.5f, 0.35f, 0.12f, 3.0f, 0.04f);
        }

        /**
         * Liefert Einstellungen nur mit Maske und Scanlines (keine Konvergenz, Halation, Wölbung).
         *
         * @param mask         Maskentyp
         * @param maskStrength Maskenstärke
         * @param scanline     Scanline-Stärke
         * @return Einstellungen
         */
        public static Settings maskOnly(Mask mask, float maskStrength, float scanline) {
            return new Settings(mask, maskStrength, 640.0f, scanline, 0.0f, 0.0f, 0.0f, 0.0f);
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

    /** Fragment-Shader der CRT-Pipeline (Quelle mit {@code GL_LINEAR} und {@code CLAMP_TO_EDGE}). */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform vec2 uSrcSize;
            uniform vec2 uOutSize;
            uniform int uMask;
            uniform float uMaskStrength;
            uniform float uTriadsAcross;
            uniform float uScan;
            uniform float uConvergence;
            uniform float uHalation;
            uniform float uHalationRadius;
            uniform float uCurvature;
            out vec4 fragColor;

            const float TAU = 6.28318530718;
            const vec2 DIRS[8] = vec2[8](vec2(1.0, 0.0), vec2(0.70710678, 0.70710678), vec2(0.0, 1.0),
                    vec2(-0.70710678, 0.70710678), vec2(-1.0, 0.0), vec2(-0.70710678, -0.70710678),
                    vec2(0.0, -1.0), vec2(0.70710678, -0.70710678));

            float sinc(float z) {
                return abs(z) < 1.0e-6 ? 1.0 : sin(3.14159265359 * z) / (3.14159265359 * z);
            }
            float wave(float x, float period, float offset) {
                return cos(TAU * fract(x / period - offset));
            }
            void main() {
                vec2 outPx = gl_FragCoord.xy;
                vec2 c = outPx / uOutSize * 2.0 - 1.0;
                vec2 d = c * c;
                c = c * vec2(1.0 + uCurvature * d.y, 1.0 + uCurvature * d.x);
                vec2 suv = c * 0.5 + 0.5;
                float inside = (suv.x >= 0.0 && suv.x <= 1.0 && suv.y >= 0.0 && suv.y <= 1.0) ? 1.0 : 0.0;
                vec2 texel = 1.0 / uSrcSize;
                vec3 col = vec3(texture(uSource, suv + vec2(uConvergence * texel.x, 0.0)).r,
                        texture(uSource, suv).g,
                        texture(uSource, suv - vec2(uConvergence * texel.x, 0.0)).b);
                if (uHalation > 0.0) {
                    vec3 halo = vec3(0.0);
                    for (int k = 0; k < 8; k++) {
                        vec2 o = DIRS[k] * texel * uHalationRadius;
                        halo += texture(uSource, suv + o).rgb + 0.5 * texture(uSource, suv + 2.0 * o).rgb;
                    }
                    col += uHalation * halo / 12.0;
                }
                float lineH = uOutSize.y / uSrcSize.y;
                float scan = 1.0 + uScan * sinc(1.0 / lineH) * wave(outPx.y, lineH, 0.5);
                vec3 mask = vec3(1.0);
                float pitch = uOutSize.x / uTriadsAcross;
                if (uMask == 1) {
                    float att = sinc(1.0 / pitch);
                    mask = vec3(1.0 + uMaskStrength * att * wave(outPx.x, pitch, 0.0),
                            1.0 + uMaskStrength * att * wave(outPx.x, pitch, 1.0 / 3.0),
                            1.0 + uMaskStrength * att * wave(outPx.x, pitch, 2.0 / 3.0));
                } else if (uMask == 2) {
                    float att = sinc(1.0 / pitch) * sinc(1.0 / pitch) * wave(outPx.y, pitch, 0.0);
                    mask = vec3(1.0 + uMaskStrength * att * wave(outPx.x, pitch, 0.0),
                            1.0 + uMaskStrength * att * wave(outPx.x, pitch, 1.0 / 3.0),
                            1.0 + uMaskStrength * att * wave(outPx.x, pitch, 2.0 / 3.0));
                }
                fragColor = vec4(col * scan * mask * inside, 1.0);
            }
            """;

    private CrtFilterPass() {
    }

    /**
     * Liefert den Triadenabstand in Ausgabepixeln.
     *
     * @param outWidth Ausgabebreite
     * @param s        Einstellungen
     * @return Pixel je Triade
     */
    public static double triadPitch(int outWidth, Settings s) {
        return outWidth / (double) s.triadsAcross();
    }

    /**
     * Liefert den Scanline-Abstand in Ausgabepixeln (eine Quellzeile).
     *
     * @param outHeight Ausgabehöhe
     * @param srcHeight Quellhöhe
     * @return Pixel je Scanline
     */
    public static double scanlinePitch(int outHeight, int srcHeight) {
        return outHeight / (double) srcHeight;
    }

    // ---------------------------------------------------------------------------------------------------------
    // CPU-Referenz
    // ---------------------------------------------------------------------------------------------------------

    private static float sinc(float z) {
        return Math.abs(z) < 1.0e-6f ? 1.0f : (float) (Math.sin(Math.PI * z) / (Math.PI * z));
    }

    private static float wave(float x, float period, float offset) {
        float u = x / period - offset;
        u -= (float) Math.floor(u);
        return (float) Math.cos(2.0 * Math.PI * u);
    }

    private static float sample(float[] src, int sw, int sh, float u, float v, int ch) {
        float x = u * sw - 0.5f;
        float y = v * sh - 0.5f;
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        float fx = x - x0;
        float fy = y - y0;
        float a = at(src, sw, sh, x0, y0, ch);
        float b = at(src, sw, sh, x0 + 1, y0, ch);
        float c = at(src, sw, sh, x0, y0 + 1, ch);
        float d = at(src, sw, sh, x0 + 1, y0 + 1, ch);
        return (a * (1.0f - fx) + b * fx) * (1.0f - fy) + (c * (1.0f - fx) + d * fx) * fy;
    }

    private static float at(float[] src, int sw, int sh, int x, int y, int ch) {
        int cx = Math.max(0, Math.min(sw - 1, x));
        int cy = Math.max(0, Math.min(sh - 1, y));
        return src[(cy * sw + cx) * 3 + ch];
    }

    private static final float[][] DIRS = {{1.0f, 0.0f}, {0.70710678f, 0.70710678f}, {0.0f, 1.0f},
        {-0.70710678f, 0.70710678f}, {-1.0f, 0.0f}, {-0.70710678f, -0.70710678f}, {0.0f, -1.0f},
        {0.70710678f, -0.70710678f}};

    /**
     * Wendet den Filter an (CPU-Referenz, zeilenparallel).
     *
     * @param srcRgb Quellbild, {@code 3 · sw · sh} Werte
     * @param sw     Quellbreite
     * @param sh     Quellhöhe
     * @param ow     Ausgabebreite
     * @param oh     Ausgabehöhe
     * @param s      Einstellungen
     * @return Ausgabe, {@code 3 · ow · oh} Werte (ungeklemmt)
     */
    public static float[] apply(float[] srcRgb, int sw, int sh, int ow, int oh, Settings s) {
        float[] out = new float[ow * oh * 3];
        float lineH = (float) oh / sh;
        float pitch = ow / s.triadsAcross();
        float attLine = sinc(1.0f / lineH);
        float attX = sinc(1.0f / pitch);
        IntStream.range(0, oh).parallel().forEach(oy -> {
            float py = oy + 0.5f;
            float scan = 1.0f + s.scanlineStrength() * attLine * wave(py, lineH, 0.5f);
            float rowShadow = s.mask() == Mask.SHADOW_MASK ? attX * attX * wave(py, pitch, 0.0f) : 0.0f;
            for (int ox = 0; ox < ow; ox++) {
                float px = ox + 0.5f;
                float cx = px / ow * 2.0f - 1.0f;
                float cy = py / oh * 2.0f - 1.0f;
                float dx = cx * cx;
                float dy = cy * cy;
                cx = cx * (1.0f + s.curvature() * dy);
                cy = cy * (1.0f + s.curvature() * dx);
                float u = cx * 0.5f + 0.5f;
                float v = cy * 0.5f + 0.5f;
                boolean inside = u >= 0.0f && u <= 1.0f && v >= 0.0f && v <= 1.0f;
                float tx = 1.0f / sw;
                float ty = 1.0f / sh;
                float r = sample(srcRgb, sw, sh, u + s.convergence() * tx, v, 0);
                float g = sample(srcRgb, sw, sh, u, v, 1);
                float b = sample(srcRgb, sw, sh, u - s.convergence() * tx, v, 2);
                if (s.halation() > 0.0f) {
                    float hr = 0.0f;
                    float hg = 0.0f;
                    float hb = 0.0f;
                    for (float[] dir : DIRS) {
                        float ox1 = dir[0] * tx * s.halationRadius();
                        float oy1 = dir[1] * ty * s.halationRadius();
                        for (int ch = 0; ch < 3; ch++) {
                            float inner = sample(srcRgb, sw, sh, u + ox1, v + oy1, ch);
                            float outer = sample(srcRgb, sw, sh, u + 2.0f * ox1, v + 2.0f * oy1, ch);
                            float val = inner + 0.5f * outer;
                            if (ch == 0) {
                                hr += val;
                            } else if (ch == 1) {
                                hg += val;
                            } else {
                                hb += val;
                            }
                        }
                    }
                    r += s.halation() * hr / 12.0f;
                    g += s.halation() * hg / 12.0f;
                    b += s.halation() * hb / 12.0f;
                }
                float mr = 1.0f;
                float mg = 1.0f;
                float mb = 1.0f;
                if (s.mask() == Mask.APERTURE_GRILLE) {
                    mr = 1.0f + s.maskStrength() * attX * wave(px, pitch, 0.0f);
                    mg = 1.0f + s.maskStrength() * attX * wave(px, pitch, 1.0f / 3.0f);
                    mb = 1.0f + s.maskStrength() * attX * wave(px, pitch, 2.0f / 3.0f);
                } else if (s.mask() == Mask.SHADOW_MASK) {
                    mr = 1.0f + s.maskStrength() * rowShadow * wave(px, pitch, 0.0f);
                    mg = 1.0f + s.maskStrength() * rowShadow * wave(px, pitch, 1.0f / 3.0f);
                    mb = 1.0f + s.maskStrength() * rowShadow * wave(px, pitch, 2.0f / 3.0f);
                }
                float in = inside ? 1.0f : 0.0f;
                int o = (oy * ow + ox) * 3;
                out[o] = r * scan * mr * in;
                out[o + 1] = g * scan * mg * in;
                out[o + 2] = b * scan * mb * in;
            }
        });
        return out;
    }

    // ---------------------------------------------------------------------------------------------------------
    // GPU-Ausführung
    // ---------------------------------------------------------------------------------------------------------

    /** GPU-Ausführung des CRT-Filters (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private final ShaderProgram program;
        private final int vao;

        /** Übersetzt das Programm und legt das leere VAO an. */
        public GlPass() {
            this.program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
            this.vao = GL30.glGenVertexArrays();
        }

        /**
         * Rendert die Quelltextur durch den CRT-Filter.
         *
         * @param sourceTexture Quelltextur ({@code GL_LINEAR}, {@code CLAMP_TO_EDGE})
         * @param srcWidth      Quellbreite
         * @param srcHeight     Quellhöhe
         * @param s             Einstellungen
         * @param targetFbo     Ziel-Framebuffer
         * @param outWidth      Zielbreite
         * @param outHeight     Zielhöhe
         */
        public void render(int sourceTexture, int srcWidth, int srcHeight, Settings s, int targetFbo, int outWidth,
                           int outHeight) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
            GL11.glViewport(0, 0, outWidth, outHeight);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            program.bind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, sourceTexture);
            program.setUniformInt("uSource", 0);
            program.setUniformVec2("uSrcSize", srcWidth, srcHeight);
            program.setUniformVec2("uOutSize", outWidth, outHeight);
            program.setUniformInt("uMask", s.mask().shaderValue);
            program.setUniformFloat("uMaskStrength", s.maskStrength());
            program.setUniformFloat("uTriadsAcross", s.triadsAcross());
            program.setUniformFloat("uScan", s.scanlineStrength());
            program.setUniformFloat("uConvergence", s.convergence());
            program.setUniformFloat("uHalation", s.halation());
            program.setUniformFloat("uHalationRadius", s.halationRadius());
            program.setUniformFloat("uCurvature", s.curvature());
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
