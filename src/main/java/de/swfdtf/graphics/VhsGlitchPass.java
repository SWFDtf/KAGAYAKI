package de.swfdtf.graphics;

import java.util.Objects;

/**
 * VHS-Tracking- und Datamosh-Preset als ein Composer-Pass ({@code #1538}): Chroma-Unterabtastung, Zeilen-Jitter,
 * Block-Fehler, Tracking-Band und Bandrauschen, zeitgesteuert und reproduzierbar (ganzzahliger Hash, 24 Bilder/s).
 *
 * <p>Bei Intensität {@code 0} wird der Pass im {@link PostFxComposer} abgeschaltet; seine Leser lesen dann direkt
 * seinen Eingang, es entsteht weder ein Ziel-Puffer noch eine Kopie.</p>
 */
public final class VhsGlitchPass {

    /** Fragment-Shader. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform float uIntensity;
            uniform int uFrame;
            out vec4 fragColor;
            float rnd(int a, int b, int c) {
                uint h = uint(a) * 374761393u + uint(b) * 668265263u + uint(c) * 2246822519u;
                h = (h ^ (h >> 13u)) * 1274126177u;
                h ^= h >> 16u;
                return float(h >> 8u) / 16777216.0;
            }
            void main() {
                ivec2 size = textureSize(uSource, 0);
                ivec2 p = ivec2(gl_FragCoord.xy);
                int shift = int(floor((rnd(p.y / 2, uFrame, 1) - 0.5) * 8.0 * uIntensity + 0.5));
                if (rnd(p.x / 32, p.y / 8, 1000 + uFrame / 2) < 0.06 * uIntensity) {
                    shift += int(rnd(p.x / 32, p.y / 8, 2000 + uFrame / 2) * 48.0) - 24;
                }
                int band = (uFrame * 3) % (size.y + 16) - 16;
                bool tracking = p.y >= band && p.y < band + 16;
                if (tracking) {
                    shift += int(floor(12.0 * uIntensity + 0.5));
                }
                int x = clamp(p.x + shift, 0, size.x - 1);
                vec3 c = texelFetch(uSource, ivec2(x, p.y), 0).rgb;
                vec3 sum = vec3(0.0);
                int base = x - x % 4;
                for (int i = 0; i < 4; ++i) {
                    sum += texelFetch(uSource, ivec2(min(base + i, size.x - 1), p.y), 0).rgb;
                }
                vec3 low = sum * 0.25;
                vec3 weights = vec3(0.299, 0.587, 0.114);
                vec3 chroma = mix(c - dot(c, weights), low - dot(low, weights), uIntensity);
                float noise = (rnd(p.x, p.y, 3000 + uFrame) - 0.5) * (tracking ? 0.5 : 0.12) * uIntensity;
                fragColor = vec4(clamp(dot(c, weights) + chroma + noise, 0.0, 1.0), 1.0);
            }
            """;

    private final PostFxComposer composer;
    private final String passName;
    private float intensity;

    /**
     * Hängt den Pass an das Ende der Kette, zunächst mit Intensität {@code 0} (umgangen).
     *
     * @param composer Ziel-Composer
     * @param passName Name des Passes und seines Ausgangs
     */
    public VhsGlitchPass(PostFxComposer composer, String passName) {
        this.composer = Objects.requireNonNull(composer, "composer");
        this.passName = passName;
        composer.bypassWhenDisabled(passName);
        composer.addPass(new PostFxComposer.PassSpec(passName, java.util.List.of(), passName,
                GpuTextureFormat.RGBA16F, false));
    }

    /**
     * Setzt die Stärke; der Graph wird nur beim Wechsel zwischen aus und an neu gebaut.
     *
     * @param value Stärke {@code 0..1}
     * @throws IllegalArgumentException außerhalb des Bereichs
     */
    public void setIntensity(float value) {
        if (!(value >= 0.0f && value <= 1.0f)) {
            throw new IllegalArgumentException("Intensität außerhalb 0..1: " + value);
        }
        if (value > 0.0f != intensity > 0.0f) {
            composer.setEnabled(passName, value > 0.0f);
        }
        intensity = value;
    }

    /**
     * Liefert die Stärke.
     *
     * @return {@code 0..1}
     */
    public float intensity() {
        return intensity;
    }

    /**
     * Bildnummer zur Zeit (24 Bilder je Sekunde).
     *
     * @param seconds Zeit
     * @return Bildnummer
     */
    public static int frameAt(double seconds) {
        return (int) (Math.floor(seconds * 24.0) % 100000.0);
    }

    private static float rnd(int a, int b, int c) {
        int h = a * 374761393 + b * 668265263 + c * (int) 2246822519L;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h >>> 8) / 16777216.0f;
    }

    /**
     * CPU-Referenz des Shaders.
     *
     * @param rgb       Quelle, {@code 3·w·h}
     * @param width     Breite
     * @param height    Höhe
     * @param intensity Stärke
     * @param frame     Bildnummer
     * @return Ausgabe
     */
    public static float[] apply(float[] rgb, int width, int height, float intensity, int frame) {
        float[] out = new float[rgb.length];
        for (int y = 0; y < height; y++) {
            for (int px = 0; px < width; px++) {
                int shift = (int) Math.floor((rnd(y / 2, frame, 1) - 0.5f) * 8.0f * intensity + 0.5f);
                if (rnd(px / 32, y / 8, 1000 + frame / 2) < 0.06f * intensity) {
                    shift += (int) (rnd(px / 32, y / 8, 2000 + frame / 2) * 48.0f) - 24;
                }
                int band = (frame * 3) % (height + 16) - 16;
                boolean tracking = y >= band && y < band + 16;
                if (tracking) {
                    shift += (int) Math.floor(12.0f * intensity + 0.5f);
                }
                int x = Math.max(0, Math.min(width - 1, px + shift));
                float[] c = new float[3];
                float[] low = new float[3];
                for (int ch = 0; ch < 3; ch++) {
                    c[ch] = rgb[(y * width + x) * 3 + ch];
                    for (int i = 0; i < 4; i++) {
                        low[ch] += 0.25f * rgb[(y * width + Math.min(x - x % 4 + i, width - 1)) * 3 + ch];
                    }
                }
                float luma = 0.299f * c[0] + 0.587f * c[1] + 0.114f * c[2];
                float lowLuma = 0.299f * low[0] + 0.587f * low[1] + 0.114f * low[2];
                float noise = (rnd(px, y, 3000 + frame) - 0.5f) * (tracking ? 0.5f : 0.12f) * intensity;
                for (int ch = 0; ch < 3; ch++) {
                    float chroma = (c[ch] - luma) * (1.0f - intensity) + (low[ch] - lowLuma) * intensity;
                    out[(y * width + px) * 3 + ch] = Math.max(0.0f, Math.min(1.0f, luma + chroma + noise));
                }
            }
        }
        return out;
    }

    /** GPU-Ausführung. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT_SHADER_GLSL);

        /** Legt das Programm an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Rendert den Effekt.
         *
         * @param sourceTexture Quelle
         * @param intensity     Stärke
         * @param frame         Bildnummer
         * @param targetFbo     Ziel
         * @param width         Breite
         * @param height        Höhe
         */
        public void render(int sourceTexture, float intensity, int frame, int targetFbo, int width, int height) {
            ShaderProgram p = pass.begin(targetFbo, width, height);
            p.setUniformFloat("uIntensity", intensity);
            p.setUniformInt("uFrame", frame);
            pass.texture(0, "uSource", sourceTexture);
            pass.draw();
        }

        @Override
        public void close() {
            pass.close();
        }
    }
}
