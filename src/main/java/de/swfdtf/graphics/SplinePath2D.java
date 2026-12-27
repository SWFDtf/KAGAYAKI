package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Pfad aus kubischen Bézier-Segmenten für Bewegungs- und Kamerabahnen ({@code #1178}).
 *
 * <p>Quadratische Segmente werden exakt in kubische überführt, Geraden als kubische Segmente mit Kontrollpunkten auf
 * den Dritteln. Stützpunkte am Segmentanfang und -ende werden beim Sampling exakt übernommen.
 */
public final class SplinePath2D {

    private static final int CUBIC_VALUES = 8;

    private final List<double[]> segments = new ArrayList<>();
    private double currentX;
    private double currentY;
    private double startX;
    private double startY;

    /**
     * Erzeugt einen leeren Pfad ohne Segmente.
     */
    public SplinePath2D() {
    }

    /**
     * Setzt den Startpunkt eines neuen Teilpfads ohne Segment.
     *
     * @param x X-Koordinate
     * @param y Y-Koordinate
     */
    public void moveTo(double x, double y) {
        currentX = x;
        currentY = y;
        startX = x;
        startY = y;
    }

    /**
     * Fügt eine Gerade vom aktuellen Punkt zu {@code (x, y)} hinzu.
     *
     * @param x Endpunkt X
     * @param y Endpunkt Y
     */
    public void lineTo(double x, double y) {
        addCubic(
                currentX + (x - currentX) / 3.0, currentY + (y - currentY) / 3.0,
                currentX + 2.0 * (x - currentX) / 3.0, currentY + 2.0 * (y - currentY) / 3.0,
                x, y);
    }

    /**
     * Fügt ein quadratisches Bézier-Segment hinzu.
     *
     * @param cx Kontrollpunkt X
     * @param cy Kontrollpunkt Y
     * @param x Endpunkt X
     * @param y Endpunkt Y
     */
    public void quadTo(double cx, double cy, double x, double y) {
        addCubic(
                currentX + 2.0 / 3.0 * (cx - currentX), currentY + 2.0 / 3.0 * (cy - currentY),
                x + 2.0 / 3.0 * (cx - x), y + 2.0 / 3.0 * (cy - y),
                x, y);
    }

    /**
     * Fügt ein kubisches Bézier-Segment hinzu.
     *
     * @param c1x erster Kontrollpunkt X
     * @param c1y erster Kontrollpunkt Y
     * @param c2x zweiter Kontrollpunkt X
     * @param c2y zweiter Kontrollpunkt Y
     * @param x Endpunkt X
     * @param y Endpunkt Y
     */
    public void cubicTo(double c1x, double c1y, double c2x, double c2y, double x, double y) {
        addCubic(c1x, c1y, c2x, c2y, x, y);
    }

    /**
     * Schließt den Teilpfad mit einer Geraden zum Startpunkt.
     */
    public void close() {
        lineTo(startX, startY);
    }

    /**
     * Liefert die Anzahl der Segmente.
     *
     * @return Segmentanzahl
     */
    public int segmentCount() {
        return segments.size();
    }

    /**
     * Liefert die Stützpunkte jedes Segments als {@code x0, y0, ...} mit {@code perSegment} Abtastwerten je Segment.
     * Der letzte Endpunkt wird zusätzlich angehängt.
     *
     * @param perSegment Abtastwerte pro Segment, mindestens eins
     * @return Punktfolge als {@code x, y}-Paare
     * @throws IllegalArgumentException wenn {@code perSegment} kleiner als eins ist
     */
    public double[] sample(int perSegment) {
        if (perSegment < 1) {
            throw new IllegalArgumentException("perSegment muss mindestens 1 sein");
        }
        double[] out = new double[(segments.size() * perSegment + 1) * 2];
        int idx = 0;
        for (double[] s : segments) {
            for (int k = 0; k < perSegment; k++) {
                double u = (double) k / perSegment;
                double[] p = evaluate(s, u);
                out[idx++] = p[0];
                out[idx++] = p[1];
            }
        }
        if (!segments.isEmpty()) {
            double[] last = segments.get(segments.size() - 1);
            out[idx++] = last[6];
            out[idx] = last[7];
        }
        return out;
    }

    /**
     * Liefert je zusammenhängendem Teilpfad einen Streckenzug {@code x0, y0, ...} mit {@code perSegment} Abtastwerten
     * je Segment samt Endpunkt ({@code #1885}).
     *
     * @param perSegment Abtastwerte pro Segment, mindestens eins
     * @return Streckenzüge in Pfadreihenfolge
     */
    List<double[]> subpaths(int perSegment) {
        List<double[]> result = new ArrayList<>();
        SplinePath2D current = null;
        for (double[] s : segments) {
            if (current == null || s[0] != current.currentX || s[1] != current.currentY) {
                if (current != null) {
                    result.add(current.sample(perSegment));
                }
                current = new SplinePath2D();
                current.moveTo(s[0], s[1]);
            }
            current.addCubic(s[2], s[3], s[4], s[5], s[6], s[7]);
        }
        if (current != null) {
            result.add(current.sample(perSegment));
        }
        return result;
    }

    /**
     * Fügt ein kubisches Segment hinzu und setzt den aktuellen Punkt auf dessen Endpunkt.
     *
     * @param c1x erster Kontrollpunkt X
     * @param c1y erster Kontrollpunkt Y
     * @param c2x zweiter Kontrollpunkt X
     * @param c2y zweiter Kontrollpunkt Y
     * @param x Endpunkt X
     * @param y Endpunkt Y
     */
    void addCubic(double c1x, double c1y, double c2x, double c2y, double x, double y) {
        double[] seg = new double[CUBIC_VALUES];
        seg[0] = currentX;
        seg[1] = currentY;
        seg[2] = c1x;
        seg[3] = c1y;
        seg[4] = c2x;
        seg[5] = c2y;
        seg[6] = x;
        seg[7] = y;
        segments.add(seg);
        currentX = x;
        currentY = y;
    }

    private static double[] evaluate(double[] s, double u) {
        double v = 1.0 - u;
        double b0 = v * v * v;
        double b1 = 3.0 * v * v * u;
        double b2 = 3.0 * v * u * u;
        double b3 = u * u * u;
        return new double[] {
            b0 * s[0] + b1 * s[2] + b2 * s[4] + b3 * s[6],
            b0 * s[1] + b1 * s[3] + b2 * s[5] + b3 * s[7]
        };
    }
}
