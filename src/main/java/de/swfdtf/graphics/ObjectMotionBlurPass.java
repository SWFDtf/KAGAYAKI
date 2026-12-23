package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Per-Objekt-Bewegungsunschärfe ({@code #1515}): verwischt ein Sprite entlang seines Bewegungsvektors
 * (aus {@link VelocityBuffer2D.Motion}). Gemittelt werden ausschließlich Abtastungen des Sprites selbst
 * (premultiplied Alpha), der Hintergrund wird nie abgetastet und kann daher nicht verschmieren; außerhalb der
 * Spur bleibt das Ziel bitgleich.
 */
public final class ObjectMotionBlurPass {

    /** Obergrenze der Abtastungen je Pixel. */
    public static final int MAX_SAMPLES = 64;

    private ObjectMotionBlurPass() {
    }

    /**
     * Abtastanzahl für eine Verschiebung: etwa eine Probe je Pixel, ruhend genau eine.
     *
     * @param vx Verschiebung x in Pixeln
     * @param vy Verschiebung y in Pixeln
     * @return Anzahl in {@code [1, MAX_SAMPLES]}
     */
    public static int sampleCount(float vx, float vy) {
        return Math.min(MAX_SAMPLES, 1 + (int) Math.ceil(Math.hypot(vx, vy)));
    }

    /**
     * CPU-Referenz: zeichnet das verwischte Sprite in ein RGB-Bild.
     *
     * @param target RGB-Ziel, wird verändert
     * @param width Zielbreite
     * @param height Zielhöhe
     * @param sprite premultiplied RGBA-Sprite, Größe wie {@code motion.current()}
     * @param motion Bewegung (Verschiebung der linken oberen Ecke)
     */
    public static void composite(float[] target, int width, int height, float[] sprite,
                                 VelocityBuffer2D.Motion motion) {
        VelocityBuffer2D.Quad c = motion.current();
        int sw = (int) c.width();
        int sh = (int) c.height();
        float vx = c.x() - motion.previous().x();
        float vy = c.y() - motion.previous().y();
        int n = sampleCount(vx, vy);
        float[] sum = new float[4];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                sum[0] = 0f;
                sum[1] = 0f;
                sum[2] = 0f;
                sum[3] = 0f;
                for (int i = 0; i < n; i++) {
                    float t = n == 1 ? 0f : i / (float) (n - 1);
                    int u = (int) Math.floor(x + 0.5f + vx * t - c.x());
                    int v = (int) Math.floor(y + 0.5f + vy * t - c.y());
                    if (u >= 0 && v >= 0 && u < sw && v < sh) {
                        for (int k = 0; k < 4; k++) {
                            sum[k] += sprite[(v * sw + u) * 4 + k];
                        }
                    }
                }
                if (sum[3] > 0f) {
                    int o = (y * width + x) * 3;
                    float a = sum[3] / n;
                    for (int k = 0; k < 3; k++) {
                        target[o + k] = sum[k] / n + target[o + k] * (1f - a);
                    }
                }
            }
        }
    }

    /** GPU-Variante (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private static final String VERTEX = """
                #version 330 core
                uniform vec4 uBounds;
                uniform vec2 uTarget;
                void main() {
                    vec2 c = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                    gl_Position = vec4(mix(uBounds.xy, uBounds.zw, c) / uTarget * 2.0 - 1.0, 0.0, 1.0);
                }
                """;

        private static final String FRAGMENT = """
                #version 330 core
                uniform sampler2D uSprite;
                uniform vec4 uRect;
                uniform vec2 uVelocity;
                uniform int uSamples;
                out vec4 color;
                void main() {
                    vec4 sum = vec4(0.0);
                    for (int i = 0; i < uSamples; i++) {
                        float t = uSamples == 1 ? 0.0 : float(i) / float(uSamples - 1);
                        vec2 p = floor(gl_FragCoord.xy + uVelocity * t - uRect.xy);
                        if (all(greaterThanEqual(p, vec2(0.0))) && all(lessThan(p, uRect.zw))) {
                            sum += texelFetch(uSprite, ivec2(p), 0);
                        }
                    }
                    if (sum.a <= 0.0) {
                        discard;
                    }
                    color = sum / float(uSamples);
                }
                """;

        private final int program = VfxGlSupport.program(VERTEX, FRAGMENT);
        private final int vao = GL30.glGenVertexArrays();

        /** Legt Shader und Vertex-Array an. */
        public GlPass() {
            // Initialisierung erfolgt in den Feldern.
        }

        /**
         * Zeichnet ein verwischtes Sprite über das Ziel.
         *
         * @param spriteTex premultiplied Sprite-Textur
         * @param motion Bewegung
         * @param targetFbo Ziel
         * @param width Zielbreite
         * @param height Zielhöhe
         */
        public void render(int spriteTex, VelocityBuffer2D.Motion motion, int targetFbo, int width, int height) {
            VelocityBuffer2D.Quad c = motion.current();
            float vx = c.x() - motion.previous().x();
            float vy = c.y() - motion.previous().y();
            PassGl.target(targetFbo, width, height);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL20.glUseProgram(program);
            PassGl.uniform(program, "uBounds", c.x() - Math.max(vx, 0f), c.y() - Math.max(vy, 0f),
                    c.x() + c.width() - Math.min(vx, 0f), c.y() + c.height() - Math.min(vy, 0f));
            PassGl.uniform(program, "uTarget", width, height);
            PassGl.uniform(program, "uRect", c.x(), c.y(), c.width(), c.height());
            PassGl.uniform(program, "uVelocity", vx, vy);
            PassGl.uniformInt(program, "uSamples", sampleCount(vx, vy));
            PassGl.uniformInt(program, "uSprite", 0);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, spriteTex);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
            GL11.glDisable(GL11.GL_BLEND);
        }

        @Override
        public void close() {
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(program);
        }
    }
}
