package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.List;

/**
 * Linien-/Flächenverlauf mit LTTB-Downsampling und N-Achsen-Spinnennetz-Diagramm ({@code #1927}), gezeichnet in einem
 * Draw-Call.
 */
public final class SparklineAndRadarChartWidget extends UiNode {

    /** Darstellung. */
    public enum Mode {
        /** Linie mit Fläche. */
        SPARKLINE,
        /** Spinnennetz. */
        RADAR
    }

    private final UiMeshBatch mesh = new UiMeshBatch();
    private final float[] fill = ThemePalette.premultipliedRgba(ThemePalette.ACCENT_IDLE, 0.25f);
    private final float[] stroke = ThemePalette.premultipliedRgba(ThemePalette.ACCENT_HOVER, 1.0f);
    private final float[] grid = ThemePalette.premultipliedRgba(ThemePalette.BORDER, 1.0f);
    private Mode mode = Mode.SPARKLINE;
    private float[] series = new float[0];
    private int[] sampled;
    private float[] axisValues = new float[0];
    private List<String> axisLabels = List.of();
    private int maxPoints = 200;

    /** Erzeugt ein leeres Diagramm. */
    public SparklineAndRadarChartWidget() {
        setPreferredSize(400.0f, 120.0f);
    }

    /**
     * Zeigt einen Verlauf.
     *
     * @param values Messwerte in zeitlicher Folge
     */
    public void setSeries(float[] values) {
        mode = Mode.SPARKLINE;
        series = values.clone();
        sampled = null;
    }

    /**
     * Zeigt ein Spinnennetz.
     *
     * @param labels Achsennamen (mindestens drei)
     * @param values Werte je Achse in {@code [0, 1]}
     */
    public void setRadar(List<String> labels, float[] values) {
        if (labels.size() < 3 || labels.size() != values.length) {
            throw new IllegalArgumentException("Radar braucht mindestens drei Achsen mit je einem Wert");
        }
        mode = Mode.RADAR;
        axisLabels = List.copyOf(labels);
        axisValues = values.clone();
    }

    /**
     * Begrenzt die gezeichneten Punkte.
     *
     * @param points mindestens 3
     */
    public void setMaxPoints(int points) {
        maxPoints = Math.max(3, points);
        sampled = null;
    }

    /**
     * Largest-Triangle-Three-Buckets: wählt {@code threshold} Indizes und behält Anfang, Ende und Spitzen.
     *
     * @param values    Messwerte (x ist der Index)
     * @param threshold Zielanzahl ({@code >= 3})
     * @return aufsteigende Indizes
     */
    public static int[] lttb(float[] values, int threshold) {
        int n = values.length;
        if (threshold >= n || threshold < 3) {
            int[] all = new int[n];
            for (int i = 0; i < n; i++) {
                all[i] = i;
            }
            return all;
        }
        int[] out = new int[threshold];
        double every = (double) (n - 2) / (threshold - 2);
        int a = 0;
        for (int i = 0; i < threshold - 2; i++) {
            int nextStart = (int) ((i + 1) * every) + 1;
            int nextEnd = Math.min((int) ((i + 2) * every) + 1, n);
            double avgX = 0.0;
            double avgY = 0.0;
            for (int j = nextStart; j < nextEnd; j++) {
                avgX += j;
                avgY += values[j];
            }
            avgX /= nextEnd - nextStart;
            avgY /= nextEnd - nextStart;
            double best = -1.0;
            int pick = (int) (i * every) + 1;
            for (int j = pick; j < nextStart; j++) {
                double area = Math.abs((a - avgX) * (values[j] - values[a]) - (a - j) * (avgY - values[a]));
                if (area > best) {
                    best = area;
                    pick = j;
                }
            }
            out[i + 1] = pick;
            a = pick;
        }
        out[threshold - 1] = n - 1;
        return out;
    }

    /**
     * Zuletzt gezeichnete Vertexzahl.
     *
     * @return Anzahl
     */
    public int lastVertexCount() {
        return mesh.lastFlushedVertexCount();
    }

    /** Gibt GL-Ressourcen frei. */
    public void dispose() {
        mesh.dispose();
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (mode == Mode.SPARKLINE) {
            buildSparkline();
            mesh.flush(pipeline);
        } else {
            buildRadar(pipeline, fontManager, textureManager, elapsedSeconds);
        }
    }

    private void buildSparkline() {
        if (series.length < 2) {
            return;
        }
        if (sampled == null) {
            sampled = lttb(series, maxPoints);
        }
        Rect2f b = getBounds();
        float min = series[sampled[0]];
        float max = min;
        for (int i : sampled) {
            min = Math.min(min, series[i]);
            max = Math.max(max, series[i]);
        }
        float range = max > min ? max - min : 1.0f;
        float base = b.y() + b.height();
        float px = 0.0f;
        float py = 0.0f;
        for (int k = 0; k < sampled.length; k++) {
            int i = sampled[k];
            float x = b.x() + b.width() * i / (series.length - 1);
            float y = base - (series[i] - min) / range * b.height();
            if (k > 0) {
                mesh.triangle(px, py, x, y, x, base, fill);
                mesh.triangle(px, py, x, base, px, base, fill);
                mesh.line(px, py, x, y, 1.5f, stroke);
            }
            px = x;
            py = y;
        }
    }

    private void buildRadar(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                            double elapsedSeconds) {
        Rect2f b = getBounds();
        float cx = b.x() + b.width() / 2.0f;
        float cy = b.y() + b.height() / 2.0f;
        float r = Math.max(0.0f, Math.min(b.width(), b.height()) / 2.0f - 18.0f);
        int n = axisValues.length;
        float[] cos = new float[n];
        float[] sin = new float[n];
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2.0 + 2.0 * Math.PI * i / n;
            cos[i] = (float) Math.cos(a);
            sin[i] = (float) Math.sin(a);
        }
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            for (int ring = 1; ring <= 4; ring++) {
                float rr = r * ring / 4.0f;
                mesh.line(cx + cos[i] * rr, cy + sin[i] * rr, cx + cos[j] * rr, cy + sin[j] * rr, 1.0f, grid);
            }
            mesh.line(cx, cy, cx + cos[i] * r, cy + sin[i] * r, 1.0f, grid);
            float a = r * Math.clamp(axisValues[i], 0.0f, 1.0f);
            float c = r * Math.clamp(axisValues[j], 0.0f, 1.0f);
            mesh.triangle(cx, cy, cx + cos[i] * a, cy + sin[i] * a, cx + cos[j] * c, cy + sin[j] * c, fill);
            mesh.line(cx + cos[i] * a, cy + sin[i] * a, cx + cos[j] * c, cy + sin[j] * c, 2.0f, stroke);
        }
        mesh.flush(pipeline);
        for (int i = 0; i < n; i++) {
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, axisLabels.get(i),
                    new Rect2f(cx + cos[i] * (r + 10.0f) - 40.0f, cy + sin[i] * (r + 10.0f) - 7.0f, 80.0f, 14.0f),
                    11.0f, ThemePalette.TEXT_MUTED, getAlpha());
        }
    }
}
