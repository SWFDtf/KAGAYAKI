package de.swfdtf.tools;

import de.swfdtf.math.ArcLengthTable;
import de.swfdtf.math.CentripetalSpline2D;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Spline-Editor für Straßen und Pfade ({@code #3847}): Stützpunkte in der XZ-Ebene hinzufügen, einfügen, verschieben
 * und entfernen. Im Catmull-Rom-Modus (zentripetal, {@link CentripetalSpline2D#catmullRom}) ergeben sich die Tangenten
 * aus den Nachbarpunkten; im Hermite-Modus ({@link CentripetalSpline2D#hermite}) kann jeder Stützpunkt eine eigene
 * Tangente erhalten, sonst gilt {@code (P(i+1) − P(i−1)) / 2} (an den Enden die einseitige Differenz).
 *
 * <p>Die Kurve ist in beiden Modi stetig differenzierbar, die Länge kommt aus einer Gauss-Legendre-Bogenlängentabelle.
 * Nicht thread-sicher.</p>
 */
public final class RoadSplineEditor {

    /** Interpolationsart. */
    public enum Mode {
        /** Zentripetaler Catmull-Rom-Spline. */
        CATMULL_ROM,
        /** Kubischer Hermite-Spline mit (optional) eigenen Tangenten. */
        HERMITE
    }

    private static final int SUBDIVISIONS = 16;
    private static final int TABLE_SAMPLES = 4096;

    private final Mode mode;
    private final List<double[]> points = new ArrayList<>();
    private final List<double[]> tangents = new ArrayList<>();

    /**
     * Erzeugt einen leeren Editor.
     *
     * @param mode Interpolationsart
     */
    public RoadSplineEditor(Mode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    /**
     * Interpolationsart.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Anzahl Stützpunkte.
     *
     * @return Punktzahl
     */
    public int pointCount() {
        return points.size();
    }

    /**
     * X eines Stützpunkts.
     *
     * @param index Punktindex
     * @return Welt X
     */
    public double x(int index) {
        return points.get(index)[0];
    }

    /**
     * Z eines Stützpunkts.
     *
     * @param index Punktindex
     * @return Welt Z
     */
    public double z(int index) {
        return points.get(index)[1];
    }

    /**
     * Hängt einen Stützpunkt an.
     *
     * @param x Welt X
     * @param z Welt Z
     * @return Index des neuen Punkts
     */
    public int addPoint(double x, double z) {
        insertPoint(points.size(), x, z);
        return points.size() - 1;
    }

    /**
     * Fügt einen Stützpunkt vor {@code index} ein.
     *
     * @param index Position ({@code 0 .. pointCount})
     * @param x     Welt X
     * @param z     Welt Z
     */
    public void insertPoint(int index, double x, double z) {
        checkFinite(x, z);
        points.add(index, new double[] {x, z});
        tangents.add(index, null);
    }

    /**
     * Verschiebt einen Stützpunkt.
     *
     * @param index Punktindex
     * @param x     neues Welt X
     * @param z     neues Welt Z
     */
    public void movePoint(int index, double x, double z) {
        checkFinite(x, z);
        points.set(index, new double[] {x, z});
    }

    /**
     * Entfernt einen Stützpunkt samt Tangente.
     *
     * @param index Punktindex
     */
    public void removePoint(int index) {
        points.remove(index);
        tangents.remove(index);
    }

    /**
     * Setzt die Tangente eines Stützpunkts (nur im Hermite-Modus wirksam; Ableitung nach dem Kurvenparameter,
     * ein Parameterschritt entspricht einem Punktabstand).
     *
     * @param index Punktindex
     * @param tx    Tangente X
     * @param tz    Tangente Z
     * @throws IllegalStateException im Catmull-Rom-Modus
     */
    public void setTangent(int index, double tx, double tz) {
        if (mode != Mode.HERMITE) {
            throw new IllegalStateException("Tangenten gibt es nur im Hermite-Modus");
        }
        checkFinite(tx, tz);
        tangents.set(index, new double[] {tx, tz});
    }

    /**
     * Baut den Spline.
     *
     * @return Kurve über alle Stützpunkte
     * @throws IllegalArgumentException bei weniger als zwei oder zusammenfallenden Punkten
     */
    public CentripetalSpline2D build() {
        int n = points.size();
        double[] p = new double[2 * n];
        for (int i = 0; i < n; i++) {
            p[2 * i] = points.get(i)[0];
            p[2 * i + 1] = points.get(i)[1];
        }
        if (mode == Mode.CATMULL_ROM) {
            return CentripetalSpline2D.catmullRom(p);
        }
        double[] m = new double[2 * n];
        for (int i = 0; i < n; i++) {
            double[] own = tangents.get(i);
            if (own != null) {
                m[2 * i] = own[0];
                m[2 * i + 1] = own[1];
                continue;
            }
            int a = Math.max(0, i - 1);
            int b = Math.min(n - 1, i + 1);
            double scale = a == b ? 0.0 : 1.0 / (b - a);
            m[2 * i] = (p[2 * b] - p[2 * a]) * scale;
            m[2 * i + 1] = (p[2 * b + 1] - p[2 * a + 1]) * scale;
        }
        return CentripetalSpline2D.hermite(p, m);
    }

    /**
     * Bogenlängentabelle der aktuellen Kurve.
     *
     * @param spline Kurve aus {@link #build()}
     * @return Tabelle über alle Spannen
     */
    public static ArcLengthTable arcLengths(CentripetalSpline2D spline) {
        double[] knots = new double[spline.pointCount()];
        for (int i = 0; i < knots.length; i++) {
            knots[i] = spline.knot(i);
        }
        return new ArcLengthTable(spline::speed, knots, SUBDIVISIONS, TABLE_SAMPLES);
    }

    /**
     * Länge der Kurve in Metern.
     *
     * @return Bogenlänge
     */
    public double length() {
        return arcLengths(build()).totalLength();
    }

    private static void checkFinite(double a, double b) {
        if (!Double.isFinite(a) || !Double.isFinite(b)) {
            throw new IllegalArgumentException("Nicht endliche Koordinate: " + Arrays.toString(new double[] {a, b}));
        }
    }
}
