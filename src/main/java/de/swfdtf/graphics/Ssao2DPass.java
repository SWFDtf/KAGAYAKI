package de.swfdtf.graphics;

/**
 * Screen-Space-Ambient-Occlusion für 2D-Bühnen ({@code #1462}) aus Tiefen- und Höhenpuffer. Gewertet wird die
 * Konkavität gegenüberliegender Abtastpaare: ebene Verläufe heben sich auf, Kontaktstellen dunkeln weich ab.
 * Proben, deren Tiefe um mehr als {@code depthRange} abweicht, zählen nicht — ferne Vordergrund-Sprites erzeugen
 * keine Halos.
 */
public final class Ssao2DPass {

    private static final int PAIRS = 8;
    private static final int RINGS = 4;

    /** Anzahl der Abtastpaare (Größe des Uniform-Arrays {@code uOffsets}). */
    public static final int SAMPLES = PAIRS * RINGS;

    /** Fragment-Shader; Ausgabe ist der Sichtbarkeitsfaktor im Rotkanal. Zeile 0 = Zeile 0 der Puffer. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uDepth;
            uniform sampler2D uHeight;
            uniform ivec2 uOffsets[32];
            uniform float uWeights[32];
            uniform float uDepthRange;
            uniform float uHeightScale;
            uniform float uStrength;
            out float fragColor;
            float heightAt(ivec2 p, float depth, float fallback) {
                p = clamp(p, ivec2(0), textureSize(uDepth, 0) - 1);
                return abs(texelFetch(uDepth, p, 0).r - depth) <= uDepthRange ? texelFetch(uHeight, p, 0).r : fallback;
            }
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                float depth = texelFetch(uDepth, p, 0).r;
                float h = texelFetch(uHeight, p, 0).r;
                float occlusion = 0.0;
                float total = 0.0;
                for (int i = 0; i < 32; i++) {
                    float c = 0.5 * (heightAt(p + uOffsets[i], depth, h) + heightAt(p - uOffsets[i], depth, h)) - h;
                    occlusion += clamp(c / uHeightScale, 0.0, 1.0) * uWeights[i];
                    total += uWeights[i];
                }
                fragColor = 1.0 - clamp(uStrength * occlusion / total, 0.0, 1.0);
            }
            """;

    private final int[] offsets = new int[SAMPLES * 2];
    private final float[] weights = new float[SAMPLES];
    private final float depthRange;
    private final float heightScale;
    private final float strength;

    /**
     * Erzeugt den Pass.
     *
     * @param radius      Abtastradius in Pixeln
     * @param depthRange  größter Tiefenunterschied, der noch als Kontakt gilt
     * @param heightScale Höhenunterschied für volle Verdeckung
     * @param strength    Stärke
     */
    public Ssao2DPass(double radius, double depthRange, double heightScale, double strength) {
        if (!(radius >= 1.0) || !(depthRange > 0.0) || !(heightScale > 0.0)) {
            throw new IllegalArgumentException("radius >= 1, depthRange > 0 und heightScale > 0 erwartet");
        }
        this.depthRange = (float) depthRange;
        this.heightScale = (float) heightScale;
        this.strength = (float) strength;
        for (int ring = 0; ring < RINGS; ring++) {
            double r = radius * (ring + 1) / RINGS;
            for (int a = 0; a < PAIRS; a++) {
                int i = ring * PAIRS + a;
                double angle = Math.PI * a / PAIRS;
                offsets[2 * i] = (int) Math.round(r * Math.cos(angle));
                offsets[2 * i + 1] = (int) Math.round(r * Math.sin(angle));
                weights[i] = (float) (1.0 - r / (radius + 1.0));
            }
        }
    }

    /**
     * Ganzzahlige Versätze für {@code uOffsets}.
     *
     * @return Kopie, {@code x, y} je Probe
     */
    public int[] offsets() {
        return offsets.clone();
    }

    /**
     * Gewichte für {@code uWeights}.
     *
     * @return Kopie
     */
    public float[] weights() {
        return weights.clone();
    }

    /**
     * CPU-Referenz.
     *
     * @param depth Tiefe je Pixel
     * @param height Höhe über dem Boden je Pixel
     * @param w     Breite
     * @param h     Höhe
     * @return Sichtbarkeit in {@code [0, 1]} je Pixel
     */
    public float[] render(float[] depth, float[] height, int w, int h) {
        float[] out = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float d = depth[y * w + x];
                float own = height[y * w + x];
                float occlusion = 0f;
                float total = 0f;
                for (int i = 0; i < SAMPLES; i++) {
                    float a = heightAt(depth, height, w, h, x + offsets[2 * i], y + offsets[2 * i + 1], d, own);
                    float b = heightAt(depth, height, w, h, x - offsets[2 * i], y - offsets[2 * i + 1], d, own);
                    occlusion += Math.max(0f, Math.min(1f, (0.5f * (a + b) - own) / heightScale)) * weights[i];
                    total += weights[i];
                }
                out[y * w + x] = 1f - Math.max(0f, Math.min(1f, strength * occlusion / total));
            }
        }
        return out;
    }

    private float heightAt(float[] depth, float[] height, int w, int h, int x, int y, float d, float fallback) {
        int i = Math.max(0, Math.min(h - 1, y)) * w + Math.max(0, Math.min(w - 1, x));
        return Math.abs(depth[i] - d) <= depthRange ? height[i] : fallback;
    }
}
