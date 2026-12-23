package de.swfdtf.graphics;

import de.swfdtf.math.CentripetalSpline2D;

import java.util.Objects;

/**
 * Kamera auf einer Autoren-Spline-Schiene mit Look-Target-Blending ({@code #1149}).
 *
 * <p>Die Kameraposition ist immer ein Punkt der Schiene: Eine Spielerposition wird auf den Parameter der
 * nächstgelegenen
 * Schienenstelle projiziert und dort abgelegt. Das Blickziel blendet zwischen Spieler und Point-of-Interest mit einer
 * Smoothstep-Gewichtung; Sichtfeldübergänge verwenden dieselbe Gewichtung und sind dadurch an den Grenzen C1-stetig,
 * weil die Ableitung der Smoothstep-Funktion dort null ist.
 */
public final class CameraRail2D {

    private static final int SAMPLES = 512;
    private static final int REFINE_STEPS = 60;
    private static final double INV_PHI = (Math.sqrt(5.0) - 1.0) / 2.0;

    private final CentripetalSpline2D rail;
    private final double[] scratch = new double[2];

    /**
     * Erzeugt eine Kamera-Schiene über einer Spline.
     *
     * @param rail Autoren-Spline, deren Definitionsbereich die Schiene bildet
     * @throws NullPointerException wenn {@code rail} null ist
     */
    public CameraRail2D(CentripetalSpline2D rail) {
        this.rail = Objects.requireNonNull(rail, "rail");
    }

    /**
     * Projiziert eine Weltposition auf den nächstgelegenen Schienenparameter.
     *
     * @param px Spieler-X
     * @param py Spieler-Y
     * @return Schienenparameter im Definitionsbereich der Spline
     */
    public double project(double px, double py) {
        double a = rail.domainStart();
        double b = rail.domainEnd();
        double bestU = a;
        double bestDist = Double.POSITIVE_INFINITY;
        for (int i = 0; i <= SAMPLES; i++) {
            double u = a + (b - a) * i / SAMPLES;
            double dist = squaredDistance(u, px, py);
            if (dist < bestDist) {
                bestDist = dist;
                bestU = u;
            }
        }
        double h = (b - a) / SAMPLES;
        double lo = Math.max(a, bestU - h);
        double hi = Math.min(b, bestU + h);
        double c = hi - INV_PHI * (hi - lo);
        double d = lo + INV_PHI * (hi - lo);
        for (int k = 0; k < REFINE_STEPS; k++) {
            if (squaredDistance(c, px, py) < squaredDistance(d, px, py)) {
                hi = d;
            } else {
                lo = c;
            }
            c = hi - INV_PHI * (hi - lo);
            d = lo + INV_PHI * (hi - lo);
        }
        return (lo + hi) / 2.0;
    }

    /**
     * Liefert die Kameraposition auf der Schiene zum Parameter {@code u}.
     *
     * @param u Schienenparameter
     * @param out Ziel für {@code x, y}; wird neu angelegt, wenn null
     * @return Feld mit {@code x, y} der Kameraposition
     */
    public double[] position(double u, double[] out) {
        return rail.point(u, out == null ? new double[2] : out);
    }

    /**
     * Berechnet das Blickziel als Blend zwischen Spieler und Point-of-Interest.
     *
     * @param px Spieler-X
     * @param py Spieler-Y
     * @param poiX Point-of-Interest-X
     * @param poiY Point-of-Interest-Y
     * @param poiWeight Gewicht des Point-of-Interest in {@code [0, 1]}, wird begrenzt
     * @param out Ziel für {@code x, y}; wird neu angelegt, wenn null
     * @return Feld mit {@code x, y} des Blickziels
     */
    public static double[] lookTarget(double px, double py, double poiX, double poiY, double poiWeight, double[] out) {
        double w = smoothstep(poiWeight);
        double[] target = out == null ? new double[2] : out;
        target[0] = px + (poiX - px) * w;
        target[1] = py + (poiY - py) * w;
        return target;
    }

    /**
     * Interpoliert das Sichtfeld C1-stetig zwischen zwei Werten.
     *
     * @param fovFrom Sichtfeld am Anfang
     * @param fovTo Sichtfeld am Ende
     * @param t Fortschritt in {@code [0, 1]}, wird begrenzt
     * @return interpoliertes Sichtfeld
     */
    public static double blendFov(double fovFrom, double fovTo, double t) {
        return fovFrom + (fovTo - fovFrom) * smoothstep(t);
    }

    /**
     * Smoothstep-Gewichtung {@code 3t² - 2t³} mit verschwindender Ableitung an den Grenzen.
     *
     * @param t Eingabe, wird auf {@code [0, 1]} begrenzt
     * @return geglättete Gewichtung in {@code [0, 1]}
     */
    public static double smoothstep(double t) {
        double c = Math.min(1.0, Math.max(0.0, t));
        return c * c * (3.0 - 2.0 * c);
    }

    private double squaredDistance(double u, double px, double py) {
        rail.point(u, scratch);
        double dx = scratch[0] - px;
        double dy = scratch[1] - py;
        return dx * dx + dy * dy;
    }
}
