package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * 2D-Temporal-Anti-Aliasing ({@code #1513}): Halton-Jitter für 2D-Projektionen und Historie über
 * {@link TemporalAntiAliasing} (Reprojektion, YCoCg-Variance-Clipping). Bewegungsvektoren liefert
 * {@link VelocityBuffer2D} aus ungejitterten Transformationen.
 */
public final class Taa2DPass {

    /** Länge der Halton-Sequenz. */
    public static final int SAMPLES = 16;

    private final int width;
    private final int height;
    private final TemporalAntiAliasing.Params params;
    private float[] history;
    private int frame;

    /**
     * Erzeugt den Pass.
     *
     * @param width Breite
     * @param height Höhe
     * @param params Resolve-Parameter
     */
    public Taa2DPass(int width, int height, TemporalAntiAliasing.Params params) {
        this.width = width;
        this.height = height;
        this.params = params;
    }

    /**
     * Jitter des aktuellen Bildes in Pixeln.
     *
     * @return {@code {dx, dy}}
     */
    public double[] jitter() {
        return TemporalAntiAliasing.jitter(frame, SAMPLES);
    }

    /**
     * Liefert eine Kopie der orthografischen Projektion, die um den aktuellen Jitter verschoben ist
     * (Verschiebungsterme, anders als bei der Perspektivprojektion).
     *
     * @param ortho column-major 4×4
     * @return gejitterte Kopie
     */
    public float[] jitteredOrtho(float[] ortho) {
        return shift(ortho, jitter(), width, height);
    }

    private static float[] shift(float[] ortho, double[] j, int width, int height) {
        float[] out = ortho.clone();
        out[12] += (float) (2.0 * j[0] / width);
        out[13] += (float) (2.0 * j[1] / height);
        return out;
    }

    /**
     * CPU-Resolve: verrechnet das gejittert gerenderte Bild mit der Historie und schaltet den Jitter weiter.
     *
     * @param current RGB-Bild
     * @param velocity Bewegungsvektoren in Pixeln
     * @return aufgelöstes Bild
     */
    public float[] resolve(float[] current, float[] velocity) {
        history = TemporalAntiAliasing.resolve(current, history, velocity, width, height, params);
        frame++;
        return history.clone();
    }

    /** Verwirft die Historie (z. B. nach einem Szenenschnitt). */
    public void reset() {
        history = null;
        frame = 0;
    }

    /** GPU-Variante mit Ping-Pong-Historie (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private final int width;
        private final int height;
        private final TemporalAntiAliasing.GlPass resolver = new TemporalAntiAliasing.GlPass();
        private final int[] textures = new int[2];
        private final int[] fbos = new int[2];
        private int write;
        private boolean hasHistory;
        private int frame;

        /**
         * Jitter des als Nächstes zu rendernden Bildes.
         *
         * @return {@code {dx, dy}} in Pixeln
         */
        public double[] jitter() {
            return TemporalAntiAliasing.jitter(frame, SAMPLES);
        }

        /**
         * Gejitterte Orthoprojektion des nächsten Bildes.
         *
         * @param ortho column-major 4×4
         * @return Kopie mit Jitter
         */
        public float[] jitteredOrtho(float[] ortho) {
            return shift(ortho, jitter(), width, height);
        }

        /** Verwirft die Historie (z. B. nach einem Szenenschnitt). */
        public void reset() {
            hasHistory = false;
            frame = 0;
        }

        /**
         * Legt die Historienpuffer an.
         *
         * @param width Breite
         * @param height Höhe
         */
        public GlPass(int width, int height) {
            this.width = width;
            this.height = height;
            for (int i = 0; i < 2; i++) {
                textures[i] = PassGl.texture(GL30.GL_RGBA16F, width, height, GL11.GL_NEAREST);
                fbos[i] = PassGl.framebuffer(textures[i]);
            }
        }

        /**
         * Löst ein Bild auf; das erste Bild wird unverändert übernommen.
         *
         * @param currentTex gejittert gerendertes Bild
         * @param velocityTex Bewegungsvektoren
         * @param params Parameter
         * @return Textur mit dem Ergebnis (bis zum nächsten Aufruf gültig)
         */
        public int resolve(int currentTex, int velocityTex, TemporalAntiAliasing.Params params) {
            int previous = hasHistory ? textures[1 - write] : currentTex;
            resolver.render(currentTex, previous, velocityTex, width, height, params, fbos[write]);
            int result = textures[write];
            write = 1 - write;
            hasHistory = true;
            frame++;
            return result;
        }

        /**
         * Liefert das FBO des zuletzt geschriebenen Ergebnisses.
         *
         * @return FBO-ID
         */
        public int resultFramebuffer() {
            return fbos[1 - write];
        }

        @Override
        public void close() {
            resolver.close();
            for (int i = 0; i < 2; i++) {
                GL30.glDeleteFramebuffers(fbos[i]);
                GL11.glDeleteTextures(textures[i]);
            }
        }
    }
}
