package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Chaikin-Corner-Cutting für Gitterpfade (Ziel {@code #1190}).
 *
 * <p>Jede Kante {@code A→B} wird durch {@code Q = A + t·(B−A)} und {@code R = A + (1−t)·(B−A)} ersetzt.
 * Ein Durchlauf wird nur übernommen, wenn kein neues Segment eine gesperrte Zelle im offenen Inneren
 * schneidet (exakter Segment-gegen-Zelle-Test statt Punktproben). Sonst wird {@code t} halbiert; ist auch dann
 * kein gültiger Schnitt möglich, bleibt der Durchlauf aus und der Pfad unverändert.
 */
public final class ChaikinPathSmoother {

    /** Anfangsanteil des Schnitts je Kante; Chaikin-Standard ist 1/4. */
    private static final double INITIAL_CUT = 0.25;
    /** Mindestanteil, unterhalb dessen kein Schnitt mehr versucht wird. */
    private static final double MIN_CUT = 1.0 / 64.0;

    private ChaikinPathSmoother() {
    }

    /** Prüft, ob eine Gitterzelle gesperrt ist. */
    @FunctionalInterface
    public interface BlockedCell {

        /**
         * Liefert {@code true}, wenn die Zelle begehbar nicht ist.
         *
         * @param x Zellen-Index in x-Richtung, Zelle {@code x} umfasst {@code [x, x+1)}
         * @param y Zellen-Index in y-Richtung
         * @return {@code true} bei gesperrter Zelle
         */
        boolean isBlocked(int x, int y);
    }

    /**
     * Glättet einen Polygonzug über mehrere Chaikin-Durchläufe.
     *
     * @param xy Stützpunkte als flaches Array {@code x0, y0, x1, y1, …} in Zellkoordinaten, mindestens zwei Punkte
     * @param iterations Anzahl der Durchläufe, nicht negativ
     * @param blocked Sperrprüfung der Zellen
     * @return geglättete Stützpunkte; bei gesperrtem Schnitt die unveränderte Eingabe (als Kopie)
     * @throws IllegalArgumentException bei ungültigen Argumenten
     */
    public static double[] smooth(double[] xy, int iterations, BlockedCell blocked) {
        if (xy == null || xy.length < 4 || xy.length % 2 != 0) {
            throw new IllegalArgumentException("xy braucht mindestens zwei Punkte als Paare");
        }
        if (iterations < 0) {
            throw new IllegalArgumentException("iterations darf nicht negativ sein");
        }
        double[] current = Arrays.copyOf(xy, xy.length);
        for (int i = 0; i < iterations; i++) {
            double[] next = pass(current, blocked);
            if (next == null) {
                break;
            }
            current = next;
        }
        return current;
    }

    /**
     * Führt einen Chaikin-Durchlauf aus und prüft jedes entstehende Segment.
     *
     * @param p Stützpunkte als flaches Array
     * @param blocked Sperrprüfung
     * @return neuer Polygonzug oder {@code null}, wenn kein gültiger Schnitt gefunden wurde
     */
    static double[] pass(double[] p, BlockedCell blocked) {
        double cut = INITIAL_CUT;
        while (cut >= MIN_CUT) {
            double[] candidate = build(p, cut);
            if (isFree(candidate, blocked)) {
                return candidate;
            }
            cut /= 2.0;
        }
        return null;
    }

    /**
     * Baut einen Chaikin-Durchlauf: Startpunkt, zwei Schnittpunkte je Kante, Endpunkt (2n Punkte).
     *
     * @param p Stützpunkte als flaches Array mit n Punkten
     * @param t Anteil des Schnitts je Kante
     * @return neuer Polygonzug als flaches Array mit 4n Elementen
     */
    private static double[] build(double[] p, double t) {
        int n = p.length / 2;
        double[] out = new double[4 * n];
        out[0] = p[0];
        out[1] = p[1];
        int w = 2;
        for (int i = 0; i < n - 1; i++) {
            double ax = p[2 * i];
            double ay = p[2 * i + 1];
            double bx = p[2 * i + 2];
            double by = p[2 * i + 3];
            out[w++] = ax + t * (bx - ax);
            out[w++] = ay + t * (by - ay);
            out[w++] = ax + (1 - t) * (bx - ax);
            out[w++] = ay + (1 - t) * (by - ay);
        }
        out[w++] = p[p.length - 2];
        out[w] = p[p.length - 1];
        return out;
    }

    private static boolean isFree(double[] pts, BlockedCell blocked) {
        for (int i = 0; i + 3 < pts.length; i += 2) {
            if (!segmentFree(pts[i], pts[i + 1], pts[i + 2], pts[i + 3], blocked)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Prüft, ob ein Segment das offene Innere einer gesperrten Zelle berührt.
     *
     * @param x0 Startpunkt x
     * @param y0 Startpunkt y
     * @param x1 Endpunkt x
     * @param y1 Endpunkt y
     * @param blocked Sperrprüfung
     * @return {@code true}, wenn kein gesperrtes Zellinneres geschnitten wird
     */
    static boolean segmentFree(double x0, double y0, double x1, double y1, BlockedCell blocked) {
        int minI = (int) Math.floor(Math.min(x0, x1));
        int maxI = (int) Math.floor(Math.max(x0, x1));
        int minJ = (int) Math.floor(Math.min(y0, y1));
        int maxJ = (int) Math.floor(Math.max(y0, y1));
        for (int i = minI; i <= maxI; i++) {
            for (int j = minJ; j <= maxJ; j++) {
                if (blocked.isBlocked(i, j) && crossesOpenCell(x0, y0, x1, y1, i, j)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Liang-Barsky-Test gegen das offene Innere der Zelle {@code [i,i+1]×[j,j+1]}; Berührungen am Rand zählen nicht.
     *
     * @param x0 Startpunkt x
     * @param y0 Startpunkt y
     * @param x1 Endpunkt x
     * @param y1 Endpunkt y
     * @param i Zellen-Index x
     * @param j Zellen-Index y
     * @return {@code true}, wenn das Segment das offene Zellinnere schneidet
     */
    private static boolean crossesOpenCell(double x0, double y0, double x1, double y1, int i, int j) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double t0 = 0;
        double t1 = 1;
        double[] p = {-dx, dx, -dy, dy};
        double[] q = {x0 - i, i + 1 - x0, y0 - j, j + 1 - y0};
        for (int k = 0; k < 4; k++) {
            if (p[k] == 0) {
                if (q[k] <= 0) {
                    return false;
                }
            } else {
                double r = q[k] / p[k];
                if (p[k] < 0) {
                    if (r > t1) {
                        return false;
                    }
                    t0 = Math.max(t0, r);
                } else {
                    if (r < t0) {
                        return false;
                    }
                    t1 = Math.min(t1, r);
                }
            }
        }
        return t1 > t0;
    }
}
