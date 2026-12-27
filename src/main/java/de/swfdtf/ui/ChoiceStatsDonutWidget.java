package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Donut-Diagramm einer Entscheidung ({@code #1991}). Die Prozentwerte entstehen nach dem Verfahren der größten Reste
 * und ergeben zusammen immer 100; die Segmentwinkel folgen denselben gerundeten Werten.
 */
public final class ChoiceStatsDonutWidget extends UiNode {

    private static final String[] COLORS = {"#58a6ff", "#d29922", "#3fb950", "#bc8cff", "#f85149", "#39c5cf"};

    /**
     * Segment.
     *
     * @param label        Antworttext
     * @param percent      gerundeter Anteil
     * @param startDegrees Anfang, 0 oben
     * @param sweepDegrees Winkel
     * @param own          selbst gewählt
     */
    public record Segment(String label, int percent, float startDegrees, float sweepDegrees, boolean own) {
    }

    private final String title;
    private final List<Segment> segments = new ArrayList<>();

    /**
     * Erzeugt das Diagramm.
     *
     * @param title  Überschrift
     * @param labels Antworten
     * @param counts Häufigkeit je Antwort, mindestens eine größer 0
     * @param own    Index der eigenen Wahl
     */
    public ChoiceStatsDonutWidget(String title, List<String> labels, List<Integer> counts, int own) {
        this.title = title;
        int[] percent = percentages(counts);
        float start = 0.0f;
        for (int i = 0; i < labels.size(); i++) {
            float sweep = percent[i] * 3.6f;
            segments.add(new Segment(labels.get(i), percent[i], start, sweep, i == own));
            start += sweep;
        }
    }

    /**
     * Ganzzahlige Anteile mit Summe 100.
     *
     * @param counts Häufigkeiten
     * @return Prozentwerte; alle 0, wenn es nichts zu zählen gibt
     */
    public static int[] percentages(List<Integer> counts) {
        long total = counts.stream().mapToLong(Integer::longValue).sum();
        int[] result = new int[counts.size()];
        if (total <= 0) {
            return result;
        }
        long[] rest = new long[result.length];
        int sum = 0;
        for (int i = 0; i < result.length; i++) {
            long scaled = counts.get(i) * 100L;
            result[i] = (int) (scaled / total);
            rest[i] = scaled % total;
            sum += result[i];
        }
        for (; sum < 100; sum++) {
            int best = 0;
            for (int i = 1; i < rest.length; i++) {
                if (rest[i] > rest[best]) {
                    best = i;
                }
            }
            result[best]++;
            rest[best] = -1;
        }
        return result;
    }

    /**
     * Segmente im Uhrzeigersinn.
     *
     * @return Segmente
     */
    public List<Segment> segments() {
        return List.copyOf(segments);
    }

    /**
     * Beschriftungen der Legende.
     *
     * @return je Segment eine Zeile
     */
    public List<String> legend() {
        return segments.stream().map(s -> String.format(Locale.ROOT, "%d %% %s%s", s.percent(), s.label(),
                s.own() ? "  (deine Wahl)" : "")).toList();
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = getBounds();
        CodeTextPainter.draw(pipeline, fontManager, textureManager, title, b.x(), b.y(), 20.0f,
                ThemePalette.TEXT_PRIMARY, getAlpha());
        float radius = Math.min(70.0f, (b.height() - 30.0f) / 2.0f);
        float cx = b.x() + radius;
        float cy = b.y() + 30.0f + radius;
        List<String> legend = legend();
        for (int i = 0; i < segments.size(); i++) {
            Segment s = segments.get(i);
            float[] color = ThemePalette.premultipliedRgba(COLORS[i % COLORS.length], getAlpha());
            float thickness = s.own() ? 24.0f : 16.0f;
            for (float a = s.startDegrees(); a < s.startDegrees() + s.sweepDegrees(); a += 2.0f) {
                double rad = Math.toRadians(a + 1.0f - 90.0f);
                for (float r = radius - thickness; r < radius; r += 4.0f) {
                    pipeline.drawRect((float) (cx + Math.cos(rad) * r) - 2.0f,
                            (float) (cy + Math.sin(rad) * r) - 2.0f, 4.0f, 4.0f, color);
                }
            }
            CodeTextPainter.draw(pipeline, fontManager, textureManager, legend.get(i), cx + radius + 24.0f,
                    b.y() + 34.0f + i * 26.0f, 18.0f, COLORS[i % COLORS.length], getAlpha());
        }
    }
}
