package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Debug-Overlay für NavMesh-Traversierungen: Häufigkeit, Flussvektoren und Engstellen (Ziel {@code #1188}).
 *
 * <p>Das Overlay ist ein reiner Beobachter. Es wird nur bei aktivem Schalter Daten aufzeichnen und Linien
 * erzeugen; die Simulation liest es nie zurück. Ohne Aktivierung erzeugt {@link #render} keine Linien.
 */
public final class NavDebugOverlay {

    /** Farbe der Flusspfeile, RGBA. */
    private static final int ARROW_RGBA = DebugLineBuffer.rgba(255, 200, 60, 255);
    /** Farbe der Engstellen-Markierung, RGBA. */
    private static final int BOTTLENECK_RGBA = DebugLineBuffer.rgba(255, 60, 60, 255);

    private final int width;
    private final int height;
    private final int[] traversals;
    private final double[] flowX;
    private final double[] flowY;
    private boolean enabled;

    /**
     * Erzeugt ein Overlay für ein Gitter von Navigationszellen.
     *
     * @param width Gitterbreite in Zellen, größer als 0
     * @param height Gitterhöhe in Zellen, größer als 0
     * @throws IllegalArgumentException bei nicht positiven Größen
     */
    public NavDebugOverlay(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Gittergröße muss größer als 0 sein");
        }
        this.width = width;
        this.height = height;
        this.traversals = new int[width * height];
        this.flowX = new double[width * height];
        this.flowY = new double[width * height];
    }

    /**
     * Schaltet das Overlay ein oder aus.
     *
     * @param enabled {@code true} zum Aufzeichnen und Zeichnen
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Liefert den Schalterzustand.
     *
     * @return {@code true}, wenn das Overlay aktiv ist
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Zeichnet eine Traversierung einer Zelle; ohne Aktivierung geschieht nichts.
     *
     * @param cellX Zellen-Index x
     * @param cellY Zellen-Index y
     * @param dirX Bewegungsrichtung x, wird zum Flussvektor aufsummiert
     * @param dirY Bewegungsrichtung y
     */
    public void recordTraversal(int cellX, int cellY, double dirX, double dirY) {
        if (!enabled || cellX < 0 || cellY < 0 || cellX >= width || cellY >= height) {
            return;
        }
        int i = cellY * width + cellX;
        traversals[i]++;
        flowX[i] += dirX;
        flowY[i] += dirY;
    }

    /**
     * Liefert die Traversierungszahl einer Zelle.
     *
     * @param cellX Zellen-Index x
     * @param cellY Zellen-Index y
     * @return Anzahl der aufgezeichneten Traversierungen
     */
    public int traversalCount(int cellX, int cellY) {
        return traversals[cellY * width + cellX];
    }

    /**
     * Prüft, ob eine Zelle eine Engstelle ist (Traversierungen mindestens {@code threshold}).
     *
     * @param cellX Zellen-Index x
     * @param cellY Zellen-Index y
     * @param threshold Schwellwert
     * @return {@code true} bei Engstelle
     */
    public boolean isBottleneck(int cellX, int cellY, int threshold) {
        return traversalCount(cellX, cellY) >= threshold;
    }

    /**
     * Zeichnet Flusspfeile für alle Zellen mit Traversierungen; Engstellen zusätzlich als Kreuz.
     *
     * @param buffer Zielpuffer für Linien
     * @param cellSize Kantenlänge einer Zelle in Weltkoordinaten
     * @param originX Weltposition der linken Gitterkante
     * @param originY Weltposition der unteren Gitterkante
     * @param bottleneckThreshold Schwellwert für Engstellen
     * @return Anzahl der erzeugten Linien, 0 wenn das Overlay inaktiv ist
     */
    public int render(DebugLineBuffer buffer, double cellSize, double originX, double originY,
                      int bottleneckThreshold) {
        if (!enabled) {
            return 0;
        }
        int before = buffer.lineCount();
        int maxTraversals = 1;
        for (int count : traversals) {
            maxTraversals = Math.max(maxTraversals, count);
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int i = y * width + x;
                if (traversals[i] == 0) {
                    continue;
                }
                float cx = (float) (originX + (x + 0.5) * cellSize);
                float cy = (float) (originY + (y + 0.5) * cellSize);
                double length = Math.hypot(flowX[i], flowY[i]);
                if (length > 0) {
                    double scale = 0.5 * cellSize * traversals[i] / maxTraversals / length;
                    float ex = (float) (cx + flowX[i] * scale);
                    float ey = (float) (cy + flowY[i] * scale);
                    buffer.line(cx, cy, ex, ey, ARROW_RGBA);
                }
                if (isBottleneck(x, y, bottleneckThreshold)) {
                    float r = (float) (0.2 * cellSize);
                    buffer.line(cx - r, cy - r, cx + r, cy + r, BOTTLENECK_RGBA);
                    buffer.line(cx - r, cy + r, cx + r, cy - r, BOTTLENECK_RGBA);
                }
            }
        }
        return buffer.lineCount() - before;
    }

    /** Setzt alle aufgezeichneten Daten zurück, der Schalterzustand bleibt erhalten. */
    public void clear() {
        Arrays.fill(traversals, 0);
        Arrays.fill(flowX, 0.0);
        Arrays.fill(flowY, 0.0);
    }
}
