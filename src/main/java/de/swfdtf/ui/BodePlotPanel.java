package de.swfdtf.ui;

import de.swfdtf.audio.AudioDsp;
import de.swfdtf.audio.DspNode;
import de.swfdtf.audio.PeakingEq;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Supplier;

/**
 * Amplituden- und Phasengang einer DSP-Kette von 20 Hz bis 20 kHz ({@code #2131}), gemessen aus ihrer
 * Impulsantwort. {@link PeakingEq}-Knoten lassen sich mit der Maus ziehen.
 */
public final class BodePlotPanel extends UiNode {

    private static final int SIZE = 8192;
    private static final double RANGE_DB = 24.0;
    private static final float HIT_PIXELS = 10.0f;

    private final float sampleRate;
    private final Supplier<List<DspNode>> chain;
    private final double[] magnitudeDb = new double[SIZE / 2];
    private final double[] phase = new double[SIZE / 2];
    private PeakingEq dragged;

    /**
     * Erzeugt das Panel.
     *
     * @param sampleRate Abtastrate in Hz
     * @param chain      liefert die Kette; jeder Aufruf frische Knoten, wenn sie Zustand haben
     */
    public BodePlotPanel(float sampleRate, Supplier<List<DspNode>> chain) {
        this.sampleRate = sampleRate;
        this.chain = chain;
        setPreferredSize(640.0f, 240.0f);
        analyze();
    }

    /** Misst die Kette neu. */
    public void analyze() {
        float[] block = new float[SIZE];
        block[0] = 1;
        for (DspNode node : chain.get()) {
            // Ein Filter mit Restzustand verfälscht die Messung: nach dem Impuls schwingt er mit Stille aus.
            node.process(new float[SIZE], new float[SIZE], SIZE);
            float[] out = new float[SIZE];
            node.process(block, out, SIZE);
            block = out;
        }
        double[] re = new double[SIZE];
        double[] im = new double[SIZE];
        for (int i = 0; i < SIZE; i++) {
            re[i] = block[i];
        }
        AudioDsp.fftInPlace(re, im);
        for (int k = 0; k < SIZE / 2; k++) {
            magnitudeDb[k] = 20 * Math.log10(Math.max(1e-9, Math.hypot(re[k], im[k])));
            phase[k] = Math.atan2(im[k], re[k]);
        }
    }

    /**
     * Verstärkung bei einer Frequenz.
     *
     * @param hz Frequenz
     * @return dB
     */
    public double magnitudeDb(double hz) {
        return magnitudeDb[bin(hz)];
    }

    /**
     * Phase bei einer Frequenz.
     *
     * @param hz Frequenz
     * @return Radiant
     */
    public double phase(double hz) {
        return phase[bin(hz)];
    }

    private int bin(double hz) {
        return (int) Math.clamp(Math.round(hz * SIZE / sampleRate), 0, SIZE / 2 - 1);
    }

    /**
     * Horizontale Position einer Frequenz (logarithmisch).
     *
     * @param hz Frequenz
     * @return x
     */
    public float xOf(double hz) {
        Rect2f b = getBounds();
        return (float) (b.x() + b.width() * Math.log(hz / 20) / Math.log(1000));
    }

    /**
     * Vertikale Position einer Verstärkung.
     *
     * @param db Verstärkung
     * @return y
     */
    public float yOf(double db) {
        Rect2f b = getBounds();
        return (float) (b.y() + b.height() * (0.5 - db / (2 * RANGE_DB)));
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        for (DspNode node : chain.get()) {
            if (node instanceof PeakingEq eq
                    && Math.abs(xOf(eq.getParameter(PeakingEq.FREQUENCY)) - lx) <= HIT_PIXELS
                    && Math.abs(yOf(eq.getParameter(PeakingEq.GAIN_DB)) - ly) <= HIT_PIXELS) {
                dragged = eq;
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragged == null) {
            return;
        }
        Rect2f b = getBounds();
        dragged.setParameter(PeakingEq.FREQUENCY, (float) (20 * Math.pow(1000, (lx - b.x()) / b.width())));
        dragged.setParameter(PeakingEq.GAIN_DB, (float) ((0.5 - (ly - b.y()) / b.height()) * 2 * RANGE_DB));
        analyze();
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean was = dragged != null;
        dragged = null;
        return was;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float alpha = getAlpha();
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), "#0d1117", alpha);
        UiRenderSupport.drawRect(pipeline, b.x(), yOf(0), b.width(), 1, "#30363d", alpha);
        for (float x = 0; x < b.width(); x += 2) {
            double hz = 20 * Math.pow(1000, x / b.width());
            float y = (float) Math.clamp(yOf(magnitudeDb(hz)), b.y(), b.y() + b.height());
            UiRenderSupport.drawRect(pipeline, b.x() + x, y - 1, 2, 2, "#58a6ff", alpha);
            float py = (float) (b.y() + b.height() * (0.5 - phase(hz) / (2 * Math.PI)));
            UiRenderSupport.drawRect(pipeline, b.x() + x, py, 1, 1, "#d29922", alpha);
        }
        for (DspNode node : chain.get()) {
            if (node instanceof PeakingEq eq) {
                UiRenderSupport.drawRect(pipeline, xOf(eq.getParameter(PeakingEq.FREQUENCY)) - 4,
                        yOf(eq.getParameter(PeakingEq.GAIN_DB)) - 4, 8, 8, "#3fb950", alpha);
            }
        }
    }
}
