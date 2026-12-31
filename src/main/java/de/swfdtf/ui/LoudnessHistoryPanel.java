package de.swfdtf.ui;

import de.swfdtf.audio.LoudnessMeter;
import de.swfdtf.audio.TruePeakDetector;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * EBU-R128-Verlauf ({@code #2092}): misst Stereo-Audio in 100-ms-Schritten und zeichnet Momentary (blau),
 * Short-Term (grün) und Integrated (gelb). Zeitmarken mit True Peak über {@value #LIMIT_DBTP} dBTP sind rot und
 * anklickbar.
 */
public final class LoudnessHistoryPanel extends UiNode {

    /** Grenze für True Peak. */
    public static final double LIMIT_DBTP = -1.0;

    private static final double FLOOR_LUFS = -48.0;
    private static final float HIT_PIXELS = 6.0f;

    /**
     * Messwerte am Ende eines 100-ms-Schritts.
     *
     * @param seconds      Zeit seit Messbeginn
     * @param momentary    Momentary-Lautheit in LUFS
     * @param shortTerm    Short-Term-Lautheit in LUFS
     * @param integrated   Integrated-Lautheit in LUFS
     * @param range        Loudness Range in LU
     * @param truePeakDbtp True Peak dieses Schritts in dBTP
     */
    public record Point(double seconds, double momentary, double shortTerm, double integrated, double range,
                        double truePeakDbtp) {
        /**
         * Ob die Grenze überschritten ist.
         *
         * @return {@code true} über {@value LoudnessHistoryPanel#LIMIT_DBTP} dBTP
         */
        public boolean over() {
            return truePeakDbtp > LIMIT_DBTP;
        }
    }

    private final int sampleRate;
    private final int stepFrames;
    private final LoudnessMeter meter;
    private final TruePeakDetector detector = new TruePeakDetector(2);
    private final List<Point> points = new ArrayList<>();
    private final List<Double> shortTerms = new ArrayList<>();
    private final float[][] step;
    private int filled;
    private long frames;
    private float peak;
    private Point selected;
    private Consumer<Point> onSelect = point -> {
    };

    /**
     * Erzeugt das Panel.
     *
     * @param sampleRate Abtastrate des gemessenen Stereo-Signals
     */
    public LoudnessHistoryPanel(int sampleRate) {
        this.sampleRate = sampleRate;
        this.stepFrames = sampleRate / 10;
        this.meter = new LoudnessMeter(sampleRate, 2);
        this.step = new float[2][stepFrames];
        setPreferredSize(640.0f, 200.0f);
    }

    /**
     * Reagiert auf angeklickte Zeitmarken.
     *
     * @param listener Empfänger
     */
    public void setOnSelect(Consumer<Point> listener) {
        onSelect = listener;
    }

    /**
     * Misst einen Block.
     *
     * @param left  linker Kanal
     * @param right rechter Kanal gleicher Länge
     */
    public void process(float[] left, float[] right) {
        for (int i = 0; i < left.length; i++) {
            step[0][filled] = left[i];
            step[1][filled] = right[i];
            peak = Math.max(peak, Math.max(Math.abs(detector.process(0, left[i])),
                    Math.abs(detector.process(1, right[i]))));
            if (++filled == stepFrames) {
                finishStep();
            }
        }
    }

    private void finishStep() {
        meter.processPlanar(step, 0, stepFrames);
        frames += stepFrames;
        filled = 0;
        double shortTerm = meter.shortTermLufs();
        if (frames >= 3L * sampleRate && shortTerm > -70.0) {
            shortTerms.add(shortTerm);
        }
        points.add(new Point((double) frames / sampleRate, meter.momentaryLufs(), shortTerm, meter.integratedLufs(),
                loudnessRange(), 20.0 * Math.log10(Math.max(peak, 1e-9f))));
        peak = 0.0f;
    }

    // EBU Tech 3342: relatives Gate 20 LU unter dem Mittel, Abstand zwischen 10. und 95. Perzentil.
    private double loudnessRange() {
        if (shortTerms.isEmpty()) {
            return 0.0;
        }
        double power = shortTerms.stream().mapToDouble(v -> Math.pow(10.0, v / 10.0)).average().orElse(0.0);
        double gate = 10.0 * Math.log10(power) - 20.0;
        double[] gated = shortTerms.stream().mapToDouble(Double::doubleValue).filter(v -> v >= gate).sorted()
                .toArray();
        return gated[(int) Math.round(0.95 * (gated.length - 1))] - gated[(int) Math.round(0.10 * (gated.length - 1))];
    }

    /**
     * Verlauf.
     *
     * @return ein Punkt je 100 ms
     */
    public List<Point> points() {
        return List.copyOf(points);
    }

    /**
     * Zuletzt angeklickte Übersteuerung.
     *
     * @return Punkt oder {@code null}
     */
    public Point selected() {
        return selected;
    }

    /**
     * Horizontale Position eines Punkts.
     *
     * @param index Index in {@link #points()}
     * @return x in Widget-Koordinaten
     */
    public float xOf(int index) {
        Rect2f b = getBounds();
        return b.x() + b.width() * (index + 0.5f) / points.size();
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        int best = -1;
        for (int i = 0; i < points.size(); i++) {
            if (points.get(i).over() && Math.abs(xOf(i) - lx) <= HIT_PIXELS
                    && (best < 0 || Math.abs(xOf(i) - lx) < Math.abs(xOf(best) - lx))) {
                best = i;
            }
        }
        if (best < 0) {
            return false;
        }
        selected = points.get(best);
        onSelect.accept(selected);
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float alpha = getAlpha();
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), "#0d1117", alpha);
        for (int i = 0; i < points.size(); i++) {
            Point p = points.get(i);
            float x = xOf(i);
            if (p.over()) {
                UiRenderSupport.drawRect(pipeline, x - 1, b.y(), 2, b.height(), "#f85149", alpha);
            }
            dot(pipeline, x, p.momentary(), "#58a6ff", alpha);
            dot(pipeline, x, p.shortTerm(), "#3fb950", alpha);
            dot(pipeline, x, p.integrated(), "#d29922", alpha);
        }
        if (!points.isEmpty()) {
            Point last = points.getLast();
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, String.format(Locale.GERMANY,
                    "I %.1f LUFS  LRA %.1f LU  TP %.1f dBTP", last.integrated(), last.range(), last.truePeakDbtp()),
                    new Rect2f(b.x() + 6, b.y() + 4, b.width() - 12, 18), 14.0f, "#e6edf3", alpha);
        }
    }

    private void dot(RenderPipeline2D pipeline, float x, double lufs, String hex, float alpha) {
        Rect2f b = getBounds();
        double level = Math.clamp((lufs - FLOOR_LUFS) / -FLOOR_LUFS, 0.0, 1.0);
        UiRenderSupport.drawRect(pipeline, x - 1, (float) (b.y() + b.height() * (1.0 - level)) - 1, 2, 2, hex, alpha);
    }
}
