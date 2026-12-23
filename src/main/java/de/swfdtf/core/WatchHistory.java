package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Verlauf einer numerischen Watch-Variable über Debug-Schritte ({@code #1359}).
 *
 * <p>Hält die letzten {@code capacity} numerischen Werte als Ringpuffer. Nicht numerische und nicht endliche Werte
 * werden übersprungen. Min und Max sind exakt über das Fenster bestimmt. {@link #sparkline(int)} liefert
 * normierte Höhen für ein Mini-Diagramm, {@link #stepAtColumn(int, int)} bildet einen Klick auf eine Spalte auf
 * den aufgezeichneten Schritt ab, zu dem per Time-Travel gesprungen werden kann.</p>
 */
public final class WatchHistory {

    /**
     * Ein aufgezeichneter Wert.
     *
     * @param step  Debug-Schritt, zu dem der Wert gehört
     * @param value numerischer Wert
     */
    public record Point(long step, double value) {
    }

    private final long[] steps;
    private final double[] values;
    private int next;
    private int size;

    /**
     * Erstellt einen Verlauf mit festem Fenster.
     *
     * @param capacity Anzahl der gehaltenen Werte, mindestens 1
     * @throws IllegalArgumentException wenn {@code capacity} kleiner als 1 ist
     */
    public WatchHistory(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity muss mindestens 1 sein: " + capacity);
        }
        this.steps = new long[capacity];
        this.values = new double[capacity];
    }

    /**
     * Zeichnet den Wert eines Schritts auf.
     *
     * @param step  Debug-Schritt
     * @param value aktueller Wert der Variable
     * @return {@code true}, wenn der Wert numerisch und endlich war und aufgenommen wurde
     */
    public boolean record(long step, Object value) {
        if (!(value instanceof Number n)) {
            return false;
        }
        double d = n.doubleValue();
        if (!Double.isFinite(d)) {
            return false;
        }
        steps[next] = step;
        values[next] = d;
        next = (next + 1) % steps.length;
        if (size < steps.length) {
            size++;
        }
        return true;
    }

    /**
     * Liefert die gehaltenen Werte, ältester zuerst.
     *
     * @return unveränderliche Liste der Punkte
     */
    public List<Point> points() {
        List<Point> out = new ArrayList<>(size);
        int start = (next - size + steps.length) % steps.length;
        for (int i = 0; i < size; i++) {
            int idx = (start + i) % steps.length;
            out.add(new Point(steps[idx], values[idx]));
        }
        return List.copyOf(out);
    }

    /**
     * Kleinster gehaltener Wert.
     *
     * @return Minimum, leer wenn noch kein Wert aufgezeichnet wurde
     */
    public Optional<Double> min() {
        return points().stream().map(Point::value).min(Double::compare);
    }

    /**
     * Größter gehaltener Wert.
     *
     * @return Maximum, leer wenn noch kein Wert aufgezeichnet wurde
     */
    public Optional<Double> max() {
        return points().stream().map(Point::value).max(Double::compare);
    }

    /**
     * Normierte Höhen in {@code [0, 1]} für ein Mini-Diagramm mit {@code columns} Spalten. Jede Spalte zeigt den
     * letzten Wert, der in ihren Abschnitt fällt. Ohne Werte oder bei konstantem Verlauf sind die Höhen {@code 0.5}.
     *
     * @param columns Anzahl der Spalten, mindestens 1
     * @return Höhen, eine je Spalte
     * @throws IllegalArgumentException wenn {@code columns} kleiner als 1 ist
     */
    public double[] sparkline(int columns) {
        if (columns < 1) {
            throw new IllegalArgumentException("columns muss mindestens 1 sein: " + columns);
        }
        List<Point> pts = points();
        double[] heights = new double[columns];
        if (pts.isEmpty()) {
            Arrays.fill(heights, 0.5);
            return heights;
        }
        double lo = min().orElseThrow();
        double hi = max().orElseThrow();
        double span = hi - lo;
        for (int c = 0; c < columns; c++) {
            double v = pts.get(lastIndexInColumn(pts.size(), c, columns)).value();
            heights[c] = span == 0.0 ? 0.5 : (v - lo) / span;
        }
        return heights;
    }

    /**
     * Bildet einen Klick auf eine Spalte des Mini-Diagramms auf den zugehörigen Schritt ab. Derselbe Abschnitt
     * wie in {@link #sparkline(int)} wird verwendet.
     *
     * @param column  angeklickte Spalte, {@code 0} bis {@code columns - 1}
     * @param columns Spaltenanzahl des Diagramms
     * @return Schritt des Punkts, leer wenn kein Wert aufgezeichnet wurde
     * @throws IllegalArgumentException wenn die Spalte außerhalb des Diagramms liegt
     */
    public Optional<Long> stepAtColumn(int column, int columns) {
        if (columns < 1 || column < 0 || column >= columns) {
            throw new IllegalArgumentException("Spalte " + column + " liegt außerhalb von " + columns);
        }
        List<Point> pts = points();
        if (pts.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(pts.get(lastIndexInColumn(pts.size(), column, columns)).step());
    }

    /** Index des letzten Punkts, der in den Abschnitt der Spalte fällt (mindestens ein Punkt je Spalte). */
    private static int lastIndexInColumn(int size, int column, int columns) {
        int from = column * size / columns;
        int to = Math.max(from + 1, (column + 1) * size / columns);
        return Math.min(to, size) - 1;
    }
}
