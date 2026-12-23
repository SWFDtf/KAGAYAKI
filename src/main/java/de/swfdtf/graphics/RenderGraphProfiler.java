package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * GPU-Pass-Timeline ({@code #1508}): GPU-Zeit, Draw-Calls, Overdraw und VRAM je Render-Graph-Pass.
 *
 * <p>{@code GL_TIME_ELAPSED} lässt sich nicht verschachteln. Deshalb wechseln sich Bilder ab: in geraden
 * Bildern misst <b>eine</b> Query das ganze Bild, in ungeraden je eine Query die Pässe und die Lücken dazwischen
 * (Overhead). Frame-Zeit und Pass-Summe stammen so aus unabhängigen Messungen.</p>
 */
public final class RenderGraphProfiler {

    /** GPU-Abfragen; die GL-Variante liefert {@link #openGl()}. */
    public interface Queries {
        /**
         * Startet eine Zeitmessung (nicht verschachtelbar).
         *
         * @return Handle
         */
        int beginTime();

        /** Beendet die laufende Zeitmessung. */
        void endTime();

        /**
         * Pass-Grenze: in allen Bildern gleich, damit beide Messarten denselben Befehlsstrom sehen. Kachelbasierte
         * GPUs (Apple) ordnen Zeiten ohne Flush dem falschen Intervall zu.
         */
        default void boundary() {
        }

        /**
         * Startet eine Sample-Zählung.
         *
         * @return Handle
         */
        int beginSamples();

        /** Beendet die laufende Sample-Zählung. */
        void endSamples();

        /**
         * Ob das Ergebnis ohne Warten lesbar ist.
         *
         * @param handle Handle
         * @return Verfügbarkeit
         */
        boolean available(int handle);

        /**
         * Liest das Ergebnis und gibt das Handle frei.
         *
         * @param handle Handle
         * @return Nanosekunden bzw. Samples
         */
        long result(int handle);
    }

    /**
     * Messwerte eines Passes.
     *
     * @param name Passname
     * @param nanos GPU-Zeit
     * @param drawCalls Draw-Calls
     * @param overdraw geschriebene Samples je Pixel des Ziels
     * @param vramBytes belegter Zielspeicher
     */
    public record PassStats(String name, long nanos, int drawCalls, double overdraw, long vramBytes) {
    }

    /**
     * Zuletzt vollständig ausgewertete Timeline.
     *
     * @param passes Pässe in Ausführungsreihenfolge
     * @param overheadNanos Zeit zwischen den Pässen
     * @param frameNanos unabhängig gemessene Bildzeit
     */
    public record Timeline(List<PassStats> passes, long overheadNanos, long frameNanos) {
        /**
         * Pass-Zeiten plus Overhead.
         *
         * @return Nanosekunden
         */
        public long accountedNanos() {
            return passes.stream().mapToLong(PassStats::nanos).sum() + overheadNanos;
        }
    }

    /**
     * Zeile des HUD.
     *
     * @param label Beschriftung
     * @param start Beginn des Balkens in {@code [0, 1]} der Bildzeit
     * @param length Balkenlänge in {@code [0, 1]}
     */
    public record HudRow(String label, double start, double length) {
    }

    /** Zeichenfläche des HUD, z. B. {@code RenderPipeline2D::drawRect} plus Textausgabe. */
    public interface HudCanvas {
        /**
         * Gefülltes Rechteck.
         *
         * @param x links
         * @param y oben
         * @param width Breite
         * @param height Höhe
         * @param rgba Farbe
         */
        void rect(float x, float y, float width, float height, float[] rgba);

        /**
         * Beschriftung.
         *
         * @param x links
         * @param y oben
         * @param text Text
         */
        void text(float x, float y, String text);
    }

    private static final float ROW_HEIGHT = 22f;

    private record Pending(String name, int time, int samples, int drawCalls, long pixels, long vram) {
    }

    private record Frame(List<Pending> passes, List<Integer> gaps, int whole) {
    }

    private final Queries queries;
    private final ArrayDeque<Frame> inFlight = new ArrayDeque<>();
    private long frameIndex;
    private List<Pending> passes;
    private List<Integer> gaps;
    private int whole = -1;
    private long lastFrameNanos;
    private List<PassStats> lastPasses = List.of();
    private long lastOverhead;

    /**
     * Erzeugt einen Profiler.
     *
     * @param queries Abfragen
     */
    public RenderGraphProfiler(Queries queries) {
        this.queries = Objects.requireNonNull(queries, "queries");
    }

    /**
     * GL-Abfragen ({@code GL_TIME_ELAPSED}, {@code GL_SAMPLES_PASSED}).
     *
     * @return Abfragen
     */
    public static Queries openGl() {
        return new Queries() {
            @Override
            public int beginTime() {
                int id = GL15.glGenQueries();
                GL15.glBeginQuery(GL33.GL_TIME_ELAPSED, id);
                return id;
            }

            @Override
            public void endTime() {
                GL15.glEndQuery(GL33.GL_TIME_ELAPSED);
            }

            @Override
            public void boundary() {
                GL11.glFlush();
            }

            @Override
            public int beginSamples() {
                int id = GL15.glGenQueries();
                GL15.glBeginQuery(GL15.GL_SAMPLES_PASSED, id);
                return id;
            }

            @Override
            public void endSamples() {
                GL15.glEndQuery(GL15.GL_SAMPLES_PASSED);
            }

            @Override
            public boolean available(int handle) {
                return GL15.glGetQueryObjecti(handle, GL15.GL_QUERY_RESULT_AVAILABLE) != 0;
            }

            @Override
            public long result(int handle) {
                long value = GL33.glGetQueryObjecti64(handle, GL15.GL_QUERY_RESULT);
                GL15.glDeleteQueries(handle);
                return value;
            }
        };
    }

    /** Beginnt ein Bild. */
    public void beginFrame() {
        passes = new ArrayList<>();
        gaps = new ArrayList<>();
        if (frameIndex % 2 == 0) {
            whole = queries.beginTime();
        } else {
            whole = -1;
            gaps.add(queries.beginTime());
        }
    }

    /**
     * Führt einen Pass aus und misst ihn.
     *
     * @param name Passname
     * @param pixels Pixelzahl des Ziels
     * @param vramBytes Zielspeicher, z. B. {@link FrameGraph2D.PhysicalTexture#bytes()}
     * @param drawCalls Draw-Calls des Passes
     * @param work GL-Arbeit
     */
    public void pass(String name, long pixels, long vramBytes, int drawCalls, Runnable work) {
        queries.boundary();
        if (whole >= 0) {
            work.run();
            queries.boundary();
            return;
        }
        queries.endTime();
        int time = queries.beginTime();
        int samples = queries.beginSamples();
        work.run();
        queries.boundary();
        queries.endSamples();
        queries.endTime();
        passes.add(new Pending(name, time, samples, drawCalls, pixels, vramBytes));
        gaps.add(queries.beginTime());
    }

    /** Beendet das Bild und wertet ohne Warten aus, was vorliegt. */
    public void endFrame() {
        queries.endTime();
        inFlight.add(new Frame(passes, gaps, whole));
        frameIndex++;
        collect();
    }

    /** Wertet fertige Bilder aus (nicht blockierend). */
    public void collect() {
        while (!inFlight.isEmpty()) {
            Frame f = inFlight.peek();
            boolean ready = f.whole() >= 0 ? queries.available(f.whole())
                    : f.gaps().stream().allMatch(queries::available) && f.passes().stream()
                            .allMatch(p -> queries.available(p.time()) && queries.available(p.samples()));
            if (!ready) {
                return;
            }
            inFlight.poll();
            if (f.whole() >= 0) {
                lastFrameNanos = queries.result(f.whole());
                continue;
            }
            List<PassStats> stats = new ArrayList<>();
            for (Pending p : f.passes()) {
                double overdraw = p.pixels() > 0 ? queries.result(p.samples()) / (double) p.pixels() : 0.0;
                stats.add(new PassStats(p.name(), queries.result(p.time()), p.drawCalls(), overdraw, p.vram()));
            }
            long overhead = 0;
            for (int gap : f.gaps()) {
                overhead += queries.result(gap);
            }
            lastPasses = List.copyOf(stats);
            lastOverhead = overhead;
        }
    }

    /**
     * Liefert die neuesten Messwerte.
     *
     * @return Timeline
     */
    public Timeline timeline() {
        return new Timeline(lastPasses, lastOverhead, lastFrameNanos);
    }

    /**
     * Bereitet die Timeline als HUD-Zeilen auf (Balken hintereinander, relativ zur Bildzeit).
     *
     * @return Zeilen je Pass
     */
    public List<HudRow> hudRows() {
        double total = Math.max(1L, Math.max(lastFrameNanos, timeline().accountedNanos()));
        List<HudRow> rows = new ArrayList<>();
        double start = 0.0;
        for (PassStats p : lastPasses) {
            String label = String.format(Locale.ROOT, "%s  %.2f ms  %d Draws  %.1fx  %.1f MB", p.name(),
                    p.nanos() / 1e6, p.drawCalls(), p.overdraw(), p.vramBytes() / 1048576.0);
            rows.add(new HudRow(label, start, p.nanos() / total));
            start += p.nanos() / total;
        }
        return rows;
    }

    /**
     * Zeichnet die Timeline: abgedunkelte Tafel, je Pass Beschriftung (Zeit, Draws, Overdraw, VRAM) und Balken an
     * seiner Position innerhalb der Bildzeit.
     *
     * @param canvas Zeichenfläche
     * @param x links
     * @param y oben
     * @param width Breite
     */
    public void drawHud(HudCanvas canvas, float x, float y, float width) {
        List<HudRow> rows = hudRows();
        canvas.rect(x, y, width, ROW_HEIGHT * rows.size(), new float[] {0.08f, 0.08f, 0.10f, 0.82f});
        float rowY = y;
        for (HudRow row : rows) {
            canvas.rect(x + (float) row.start() * width, rowY + ROW_HEIGHT - 6f,
                    Math.max(1f, (float) row.length() * width), 4f, new float[] {0.04f, 0.52f, 1f, 1f});
            canvas.text(x + 8f, rowY + 2f, row.label());
            rowY += ROW_HEIGHT;
        }
    }
}
