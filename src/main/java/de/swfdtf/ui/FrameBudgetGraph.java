package de.swfdtf.ui;

import de.swfdtf.core.FrameProfiler;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * CPU-Frame-Budget-Graph über die letzten {@value #HISTORY} Frames mit zwei Budgetlinien ({@code #1244}).
 *
 * <p>Oben stehen die Balken (neuester Frame rechts), unten der Call-Tree des per Klick eingefrorenen Ausreißers.
 * Ausreißer sind Frames über dem Hauptbudget (rot); nur sie sind anklickbar. Die Auswahl hält eine eigene Referenz
 * auf den Frame und bleibt deshalb auch bestehen, wenn dieser aus der Historie herausläuft.</p>
 */
public final class FrameBudgetGraph extends UiNode {

    /** Anzahl gehaltener Frames. */
    public static final int HISTORY = 240;

    /** Anteil der Widget-Höhe, den die Balken belegen. */
    public static final float GRAPH_FRACTION = 0.5f;

    private static final float LINE_HEIGHT = 16.0f;

    /**
     * Eine gemessene Zone.
     *
     * @param name          Subsystem-/Zonenname
     * @param durationNanos Dauer inklusive Kindzonen
     * @param children      Kindzonen
     */
    public record Zone(String name, long durationNanos, List<Zone> children) {

        /** Kopiert die Kindliste. */
        public Zone {
            children = List.copyOf(children);
        }

        /**
         * Eigenzeit ohne Kindzonen.
         *
         * @return Nanosekunden
         */
        public long selfNanos() {
            long self = durationNanos;
            for (Zone child : children) {
                self -= child.durationNanos;
            }
            return Math.max(0L, self);
        }
    }

    /**
     * Ein Frame der Historie.
     *
     * @param index         fortlaufende Frame-Nummer
     * @param durationNanos Frame-Dauer
     * @param zones         Wurzelzonen
     */
    public record FrameSample(long index, long durationNanos, List<Zone> zones) {

        /** Kopiert die Zonenliste. */
        public FrameSample {
            zones = List.copyOf(zones);
        }
    }

    private final Deque<FrameSample> frames = new ArrayDeque<>(HISTORY);
    private double budgetMillis = 16.6;
    private double strictBudgetMillis = 8.3;
    private long nextIndex;
    private FrameSample frozen;

    /** Erzeugt einen leeren Graphen mit den Budgets 16,6 ms und 8,3 ms. */
    public FrameBudgetGraph() {
        setFocusable(true);
    }

    /**
     * Setzt die beiden Budgetlinien.
     *
     * @param budget Hauptbudget in ms (darüber gilt ein Frame als Ausreißer)
     * @param strict strengeres Budget in ms
     * @return {@code this}
     * @throws IllegalArgumentException wenn nicht {@code 0 < strict <= budget} gilt
     */
    public FrameBudgetGraph setBudgetsMillis(double budget, double strict) {
        if (!(strict > 0.0 && budget >= strict)) {
            throw new IllegalArgumentException("0 < strict <= budget verlangt: " + strict + ", " + budget);
        }
        this.budgetMillis = budget;
        this.strictBudgetMillis = strict;
        return this;
    }

    /**
     * Nimmt einen Frame auf; der älteste fällt nach {@value #HISTORY} Frames heraus.
     *
     * @param durationNanos Frame-Dauer
     * @param zones         Wurzelzonen des Frames
     */
    public void addFrame(long durationNanos, List<Zone> zones) {
        if (frames.size() == HISTORY) {
            frames.removeFirst();
        }
        frames.addLast(new FrameSample(nextIndex++, durationNanos, zones));
    }

    /**
     * Übernimmt den zuletzt beendeten Frame eines {@link FrameProfiler}.
     *
     * @param profiler      Profiler nach {@link FrameProfiler#endFrame()}
     * @param durationNanos Frame-Dauer
     */
    public void addFrame(FrameProfiler profiler, long durationNanos) {
        Deque<List<Zone>> open = new ArrayDeque<>();
        Deque<Integer> begins = new ArrayDeque<>();
        open.push(new ArrayList<>());
        for (int i = 0; i < profiler.lastFrameEventCount(); i++) {
            if (!profiler.lastFrameIsEnd(i)) {
                open.push(new ArrayList<>());
                begins.push(i);
            } else if (!begins.isEmpty()) {
                int begin = begins.pop();
                List<Zone> children = open.pop();
                open.peek().add(new Zone(profiler.markerName(profiler.lastFrameMarker(begin)),
                        profiler.lastFrameNanos(i) - profiler.lastFrameNanos(begin), children));
            }
        }
        while (open.size() > 1) {
            List<Zone> unclosed = open.pop();
            open.peek().addAll(unclosed);
        }
        addFrame(durationNanos, open.pop());
    }

    /**
     * Frames der Historie, ältester zuerst.
     *
     * @return Kopie
     */
    public List<FrameSample> frames() {
        return List.copyOf(frames);
    }

    /**
     * Balkenfarbe eines Frames.
     *
     * @param frame Frame
     * @return Hex-Farbe: rot über dem Hauptbudget, gelb über dem strengen Budget, sonst grün
     */
    public String barColorHex(FrameSample frame) {
        double ms = frame.durationNanos() / 1e6;
        if (ms > budgetMillis) {
            return ThemePalette.ERROR;
        }
        return ms > strictBudgetMillis ? ThemePalette.WARNING : ThemePalette.SUCCESS;
    }

    /**
     * Bildschirmrechteck des Balkens eines Frames im aktuellen Layout.
     *
     * @param position Position in {@link #frames()}
     * @return Rechteck in Canvas-Koordinaten
     */
    public Rect2f barBounds(int position) {
        List<FrameSample> list = frames();
        Rect2f graph = graphBounds();
        float slot = graph.width() / HISTORY;
        float x = graph.x() + (HISTORY - list.size() + position) * slot;
        float height = (float) (list.get(position).durationNanos() / 1e6 / scaleMillis()) * graph.height();
        return new Rect2f(x, graph.y() + graph.height() - height, slot, height);
    }

    /**
     * Fläche der Balken.
     *
     * @return oberer Teil der Widget-Grenzen
     */
    public Rect2f graphBounds() {
        Rect2f b = getBounds();
        return new Rect2f(b.x(), b.y(), b.width(), b.height() * GRAPH_FRACTION);
    }

    private double scaleMillis() {
        double max = budgetMillis * 2.0;
        for (FrameSample frame : frames) {
            max = Math.max(max, frame.durationNanos() / 1e6);
        }
        return max;
    }

    /**
     * Eingefrorener Ausreißer.
     *
     * @return Frame, falls per Klick gewählt
     */
    public Optional<FrameSample> frozenFrame() {
        return Optional.ofNullable(frozen);
    }

    /**
     * Verursachende Zone des eingefrorenen Frames: die Zone mit der größten Eigenzeit.
     *
     * @return Pfad von der Wurzel bis zur Zone; leer, wenn nichts eingefroren ist oder die meiste Zeit außerhalb
     *         aller Zonen liegt
     */
    public List<String> culpritPath() {
        if (frozen == null) {
            return List.of();
        }
        long outside = frozen.durationNanos();
        for (Zone zone : frozen.zones()) {
            outside -= zone.durationNanos();
        }
        List<String> best = new ArrayList<>();
        heaviest(frozen.zones(), new ArrayList<>(), best, Math.max(0L, outside));
        return best;
    }

    private static long heaviest(List<Zone> zones, List<String> path, List<String> best, long bestNanos) {
        long result = bestNanos;
        for (Zone zone : zones) {
            path.add(zone.name());
            if (zone.selfNanos() > result) {
                result = zone.selfNanos();
                best.clear();
                best.addAll(path);
            }
            result = heaviest(zone.children(), path, best, result);
            path.remove(path.size() - 1);
        }
        return result;
    }

    /**
     * Textzeilen des Call-Trees, wie sie unter dem Graphen gezeichnet werden.
     *
     * @return Zeilen; die verursachende Zone trägt den Zusatz {@code <== Ursache}
     */
    public List<String> detailLines() {
        List<String> lines = new ArrayList<>();
        if (frozen == null) {
            return lines;
        }
        lines.add(String.format(Locale.ROOT, "Frame %d: %.2f ms", frozen.index(), frozen.durationNanos() / 1e6));
        describe(frozen.zones(), 1, new ArrayList<>(), culpritPath(), lines);
        return lines;
    }

    private static void describe(List<Zone> zones, int depth, List<String> path, List<String> culprit,
            List<String> lines) {
        for (Zone zone : zones) {
            path.add(zone.name());
            lines.add("  ".repeat(depth) + zone.name()
                    + String.format(Locale.ROOT, " %.2f ms", zone.durationNanos() / 1e6)
                    + (path.equals(culprit) ? " <== Ursache" : ""));
            describe(zone.children(), depth + 1, path, culprit, lines);
            path.remove(path.size() - 1);
        }
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        Rect2f graph = graphBounds();
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || !graph.contains(lx, ly)) {
            return false;
        }
        List<FrameSample> list = frames();
        int position = (int) ((lx - graph.x()) / (graph.width() / HISTORY)) - (HISTORY - list.size());
        if (position < 0 || position >= list.size()
                || list.get(position).durationNanos() / 1e6 <= budgetMillis) {
            return false;
        }
        frozen = list.get(position);
        return true;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE && frozen != null) {
            frozen = null;
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f graph = graphBounds();
        float alpha = getAlpha();
        List<FrameSample> list = frames();
        for (int i = 0; i < list.size(); i++) {
            Rect2f bar = barBounds(i);
            UiRenderSupport.drawRect(pipeline, bar.x(), bar.y(), Math.max(1.0f, bar.width()), bar.height(),
                    barColorHex(list.get(i)), alpha);
        }
        for (double budget : new double[]{budgetMillis, strictBudgetMillis}) {
            float y = graph.y() + graph.height() - (float) (budget / scaleMillis()) * graph.height();
            UiRenderSupport.drawRect(pipeline, graph.x(), y, graph.width(), 1.0f, ThemePalette.TEXT_MUTED, alpha);
        }
        float y = graph.y() + graph.height() + 4.0f;
        for (String line : detailLines()) {
            if (y + LINE_HEIGHT > getBounds().y() + getBounds().height()) {
                break;
            }
            CodeTextPainter.draw(pipeline, fontManager, textureManager, line, graph.x() + 4.0f, y,
                    12.0f, line.endsWith("Ursache") ? ThemePalette.ERROR : ThemePalette.TEXT_PRIMARY, alpha);
            y += LINE_HEIGHT;
        }
    }
}
