package de.swfdtf.ui;

import de.swfdtf.math.ArcLengthTable;

import java.util.ArrayList;
import java.util.List;

/**
 * Kamerafahrt durch Stützpunkte als Catmull-Rom- oder kubische Bezier-Kurve in 3D (2D: {@code z = 0}), nach
 * Bogenlänge parametrisiert ({@code #1324}).
 */
public final class CameraRail {

    /** Kurventyp. */
    public enum Kind {
        /** Glatt durch alle Stützpunkte. */
        CATMULL_ROM,
        /** Kubisch mit freien Anfassern je Stützpunkt. */
        BEZIER
    }

    /**
     * Stützpunkt; Anfasser sind Versätze zum Punkt und wirken nur bei {@link Kind#BEZIER}.
     *
     * @param x    x
     * @param y    y
     * @param z    z
     * @param inX  eingehender Anfasser x
     * @param inY  eingehender Anfasser y
     * @param outX ausgehender Anfasser x
     * @param outY ausgehender Anfasser y
     */
    public record Anchor(double x, double y, double z, double inX, double inY, double outX, double outY) {
    }

    private static final int SUBDIVISIONS = 32;
    private static final int SAMPLES = 1024;

    private final Kind kind;
    private final List<Anchor> anchors;
    private ArcLengthTable table;

    /**
     * Erzeugt eine Fahrt.
     *
     * @param kind    Kurventyp
     * @param anchors mindestens zwei Stützpunkte
     */
    public CameraRail(Kind kind, List<Anchor> anchors) {
        if (anchors.size() < 2) {
            throw new IllegalArgumentException("Mindestens zwei Stützpunkte");
        }
        this.kind = kind;
        this.anchors = new ArrayList<>(anchors);
        rebuild();
    }

    /**
     * Liefert die Stützpunkte.
     *
     * @return unveränderliche Kopie
     */
    public List<Anchor> anchors() {
        return List.copyOf(anchors);
    }

    /**
     * Ersetzt einen Stützpunkt und berechnet die Bogenlänge neu.
     *
     * @param index  Index
     * @param anchor neuer Punkt
     */
    public void setAnchor(int index, Anchor anchor) {
        Anchor previous = anchors.set(index, anchor);
        try {
            rebuild();
        } catch (IllegalArgumentException ex) {
            anchors.set(index, previous);
            throw ex;
        }
    }

    private void rebuild() {
        int segments = anchors.size() - 1;
        double[] breaks = new double[segments + 1];
        for (int i = 0; i <= segments; i++) {
            breaks[i] = i;
        }
        table = new ArcLengthTable(this::parametricSpeed, breaks, SUBDIVISIONS, SAMPLES);
    }

    /**
     * Gesamtlänge der Fahrt.
     *
     * @return Länge
     */
    public double length() {
        return table.totalLength();
    }

    /**
     * Parameterbereich ist {@code [0, Stützpunkte - 1]}.
     *
     * @param u Parameter
     * @return Position {@code {x, y, z}}
     */
    public double[] positionAtParameter(double u) {
        double[][] c = controls(segment(u));
        double t = u - segment(u);
        double s = 1.0 - t;
        double[] out = new double[3];
        for (int d = 0; d < 3; d++) {
            out[d] = s * s * s * c[0][d] + 3 * s * s * t * c[1][d] + 3 * s * t * t * c[2][d] + t * t * t * c[3][d];
        }
        return out;
    }

    /**
     * Position nach zurückgelegter Strecke.
     *
     * @param distance Strecke, wird auf die Länge begrenzt
     * @return Position
     */
    public double[] positionAtDistance(double distance) {
        return positionAtParameter(table.parameterAt(Math.clamp(distance, 0.0, length())));
    }

    /**
     * Position bei konstanter Zielgeschwindigkeit.
     *
     * @param seconds Zeit seit Start
     * @param speed   Einheiten je Sekunde
     * @return Position
     */
    public double[] positionAtTime(double seconds, double speed) {
        return positionAtDistance(seconds * speed);
    }

    private double parametricSpeed(double u) {
        double[][] c = controls(segment(u));
        double t = u - segment(u);
        double s = 1.0 - t;
        double sum = 0.0;
        for (int d = 0; d < 3; d++) {
            double v = 3 * (s * s * (c[1][d] - c[0][d]) + 2 * s * t * (c[2][d] - c[1][d])
                    + t * t * (c[3][d] - c[2][d]));
            sum += v * v;
        }
        return Math.sqrt(sum);
    }

    private int segment(double u) {
        return Math.clamp((int) Math.floor(u), 0, anchors.size() - 2);
    }

    private double[][] controls(int i) {
        Anchor a = anchors.get(i);
        Anchor b = anchors.get(i + 1);
        double[] p0 = {a.x(), a.y(), a.z()};
        double[] p3 = {b.x(), b.y(), b.z()};
        if (kind == Kind.BEZIER) {
            return new double[][] {p0, {a.x() + a.outX(), a.y() + a.outY(), a.z()},
                {b.x() + b.inX(), b.y() + b.inY(), b.z()}, p3};
        }
        Anchor before = anchors.get(Math.max(0, i - 1));
        Anchor after = anchors.get(Math.min(anchors.size() - 1, i + 2));
        double[] prev = {before.x(), before.y(), before.z()};
        double[] next = {after.x(), after.y(), after.z()};
        double[] c1 = new double[3];
        double[] c2 = new double[3];
        for (int d = 0; d < 3; d++) {
            c1[d] = p0[d] + (p3[d] - prev[d]) / 6.0;
            c2[d] = p3[d] - (next[d] - p0[d]) / 6.0;
        }
        return new double[][] {p0, c1, c2, p3};
    }
}
