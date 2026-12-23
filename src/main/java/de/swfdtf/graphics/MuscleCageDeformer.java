package de.swfdtf.graphics;

/**
 * Prozedurale Muskel-Deformation auf einem 2D-Cage mit Volumenerhaltung (Ziel {@code #1215}).
 *
 * <p>Ein geschlossener, gegen den Uhrzeigersinn orientierter Cage wird am Muskelpunkt nach außen gewölbt. Die
 * Wölbung wächst glatt mit dem Beugewinkel ({@code k = (1 − cos θ) / 2}) und klingt per Gauß-Profil über die
 * Nachbarpunkte ab. Danach wird der Cage um seinen Schwerpunkt so skaliert, dass die Gesamtfläche der
 * Ausgangsfläche entspricht. Der Skalierungsfaktor wird numerisch per Bisektion bestimmt.
 */
public final class MuscleCageDeformer {

    private static final int BISECTION_STEPS = 100;
    private static final double MIN_SCALE = 0.5;
    private static final double MAX_SCALE = 1.5;

    private final int count;
    private final double[] base;
    private final double[] normals;
    private final int muscleIndex;
    private final double sigma;
    private final double maxBulge;
    private final double baseArea;
    private final double centroidX;
    private final double centroidY;

    /**
     * Erzeugt den Deformer für einen Cage.
     *
     * @param ringXy Eckpunkte als flaches Array {@code x0, y0, …}, mindestens drei Punkte, gegen den Uhrzeigersinn
     * @param muscleIndex Index des Muskelmittelpunkts
     * @param sigma Breite des Wölbungsprofils in Punkten, größer als 0
     * @param maxBulge maximale Auswölbung in Weltkoordinaten, nicht negativ
     * @throws IllegalArgumentException bei ungültigen Eingaben
     */
    public MuscleCageDeformer(double[] ringXy, int muscleIndex, double sigma, double maxBulge) {
        if (ringXy == null || ringXy.length < 6 || ringXy.length % 2 != 0) {
            throw new IllegalArgumentException("Cage braucht mindestens drei Punkte");
        }
        if (!(sigma > 0) || maxBulge < 0) {
            throw new IllegalArgumentException("sigma > 0 und maxBulge >= 0 erforderlich");
        }
        this.count = ringXy.length / 2;
        if (muscleIndex < 0 || muscleIndex >= count) {
            throw new IllegalArgumentException("muscleIndex außerhalb des Cage");
        }
        this.base = ringXy.clone();
        this.muscleIndex = muscleIndex;
        this.sigma = sigma;
        this.maxBulge = maxBulge;
        this.normals = outwardNormals(base, count);
        this.baseArea = Math.abs(signedArea(base, count));
        double[] c = centroid(base, count);
        this.centroidX = c[0];
        this.centroidY = c[1];
    }

    /**
     * Berechnet die deformierten Cage-Punkte für einen Beugewinkel.
     *
     * @param flexionDegrees Beugewinkel in Grad, auf {@code [0, 180]} geklemmt
     * @param out Ziel mit mindestens {@code 2 · Punktzahl} Elementen
     */
    public void deform(double flexionDegrees, double[] out) {
        double theta = Math.toRadians(Math.max(0.0, Math.min(180.0, flexionDegrees)));
        double k = (1.0 - Math.cos(theta)) / 2.0;
        double[] displaced = new double[2 * count];
        for (int i = 0; i < count; i++) {
            double w = gaussian(i);
            displaced[2 * i] = base[2 * i] + maxBulge * k * w * normals[2 * i];
            displaced[2 * i + 1] = base[2 * i + 1] + maxBulge * k * w * normals[2 * i + 1];
        }
        double target = baseArea;
        double lo = MIN_SCALE;
        double hi = MAX_SCALE;
        for (int step = 0; step < BISECTION_STEPS; step++) {
            double mid = 0.5 * (lo + hi);
            if (Math.abs(scaledArea(displaced, mid)) < target) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        scaleInto(displaced, 0.5 * (lo + hi), out);
    }

    /**
     * Liefert die Fläche des Ausgangs-Cage.
     *
     * @return Fläche des unveränderten Cage
     */
    public double baseArea() {
        return baseArea;
    }

    /**
     * Berechnet die vorzeichenbehaftete Fläche eines Polygons nach der Gaußschen Flächenformel (Shoelace).
     *
     * @param ringXy Punkte als flaches Array
     * @return vorzeichenbehaftete Fläche
     */
    public static double areaOf(double[] ringXy) {
        return signedArea(ringXy, ringXy.length / 2);
    }

    /**
     * Prüft, ob alle Fächer vom Schwerpunkt aus positiv orientiert sind (keine umgeklappten Dreiecke).
     *
     * @param ringXy Punkte als flaches Array
     * @return {@code true}, wenn kein Dreieck umgeklappt ist
     */
    public static boolean hasNoFlippedFan(double[] ringXy) {
        int n = ringXy.length / 2;
        double[] c = centroid(ringXy, n);
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double ax = ringXy[2 * i] - c[0];
            double ay = ringXy[2 * i + 1] - c[1];
            double bx = ringXy[2 * j] - c[0];
            double by = ringXy[2 * j + 1] - c[1];
            if (ax * by - ay * bx <= 0) {
                return false;
            }
        }
        return true;
    }

    private double gaussian(int i) {
        int d = Math.abs(i - muscleIndex);
        d = Math.min(d, count - d);
        return Math.exp(-(d * d) / (sigma * sigma));
    }

    private double scaledArea(double[] displaced, double scale) {
        double[] scaled = new double[2 * count];
        scaleInto(displaced, scale, scaled);
        return signedArea(scaled, count);
    }

    private void scaleInto(double[] displaced, double scale, double[] out) {
        for (int i = 0; i < count; i++) {
            out[2 * i] = centroidX + scale * (displaced[2 * i] - centroidX);
            out[2 * i + 1] = centroidY + scale * (displaced[2 * i + 1] - centroidY);
        }
    }

    private static double signedArea(double[] p, int n) {
        double sum = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            sum += p[2 * i] * p[2 * j + 1] - p[2 * j] * p[2 * i + 1];
        }
        return 0.5 * sum;
    }

    private static double[] centroid(double[] p, int n) {
        double sx = 0;
        double sy = 0;
        for (int i = 0; i < n; i++) {
            sx += p[2 * i];
            sy += p[2 * i + 1];
        }
        return new double[] {sx / n, sy / n};
    }

    private static double[] outwardNormals(double[] p, int n) {
        double[] out = new double[2 * n];
        for (int i = 0; i < n; i++) {
            int prev = (i - 1 + n) % n;
            int next = (i + 1) % n;
            double tx = p[2 * next] - p[2 * prev];
            double ty = p[2 * next + 1] - p[2 * prev + 1];
            double len = Math.hypot(tx, ty);
            // Für eine CCW-Kurve zeigt (ty, -tx) nach außen.
            out[2 * i] = ty / len;
            out[2 * i + 1] = -tx / len;
        }
        return out;
    }
}
