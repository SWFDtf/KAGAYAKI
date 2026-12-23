package de.swfdtf.graphics;

/**
 * Zoomabhängige Tessellierung kubischer und quadratischer 2D-Bézierkurven ({@code #1549}).
 *
 * <p>Die Sehnenabweichung eines Teilstücks der Parameterlänge {@code h} ist höchstens {@code h²/8 · max|B''|}. Daraus
 * folgt die Segmentzahl, die die Abweichung beim aktuellen Zoom (Bildschirmpixel je Welteinheit) unter
 * {@link #TOLERANCE_PX} hält; die Reserve zu 0,5 px deckt die spätere Rundung auf {@code float} ab. Es gibt bewusst
 * keine Obergrenze, die das Fehlerbudget brechen könnte.</p>
 */
public final class BezierTessellator {

    /** Angestrebte größte Sehnenabweichung in Bildschirmpixeln (unter der Zusage von 0,5 px). */
    public static final double TOLERANCE_PX = 0.4;

    private BezierTessellator() {
    }

    /**
     * Liefert die nötige Segmentzahl einer kubischen Kurve.
     *
     * @param p    Kontrollpunkte {@code x0,y0,x1,y1,x2,y2,x3,y3}
     * @param zoom Bildschirmpixel je Welteinheit ({@code > 0})
     * @return Segmentzahl ({@code >= 1})
     * @throws IllegalArgumentException bei falscher Länge oder ungültigem Zoom
     */
    public static int segmentCount(double[] p, double zoom) {
        check(p, 8, zoom);
        double a = Math.hypot(p[0] - 2.0 * p[2] + p[4], p[1] - 2.0 * p[3] + p[5]);
        double b = Math.hypot(p[2] - 2.0 * p[4] + p[6], p[3] - 2.0 * p[5] + p[7]);
        double secondDerivative = 6.0 * Math.max(a, b);
        return (int) Math.max(1.0, Math.ceil(Math.sqrt(secondDerivative * zoom / (8.0 * TOLERANCE_PX))));
    }

    /**
     * Tesselliert eine kubische Kurve.
     *
     * @param p    Kontrollpunkte {@code x0,y0,…,x3,y3}
     * @param zoom Bildschirmpixel je Welteinheit
     * @return Polylinie {@code x,y,…} in Weltkoordinaten mit {@code segmentCount + 1} Punkten
     */
    public static double[] tessellate(double[] p, double zoom) {
        int n = segmentCount(p, zoom);
        double[] out = new double[(n + 1) * 2];
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double u = 1.0 - t;
            double c0 = u * u * u;
            double c1 = 3.0 * u * u * t;
            double c2 = 3.0 * u * t * t;
            double c3 = t * t * t;
            out[2 * i] = c0 * p[0] + c1 * p[2] + c2 * p[4] + c3 * p[6];
            out[2 * i + 1] = c0 * p[1] + c1 * p[3] + c2 * p[5] + c3 * p[7];
        }
        return out;
    }

    /**
     * Tesselliert eine quadratische Kurve (exakt als kubische angehoben).
     *
     * @param p    Kontrollpunkte {@code x0,y0,x1,y1,x2,y2}
     * @param zoom Bildschirmpixel je Welteinheit
     * @return Polylinie {@code x,y,…}
     */
    public static double[] tessellateQuadratic(double[] p, double zoom) {
        check(p, 6, zoom);
        double[] c = {p[0], p[1],
            p[0] + 2.0 / 3.0 * (p[2] - p[0]), p[1] + 2.0 / 3.0 * (p[3] - p[1]),
            p[4] + 2.0 / 3.0 * (p[2] - p[4]), p[5] + 2.0 / 3.0 * (p[3] - p[5]),
            p[4], p[5]};
        return tessellate(c, zoom);
    }

    private static void check(double[] p, int length, double zoom) {
        if (p.length != length || !(zoom > 0.0) || !Double.isFinite(zoom)) {
            throw new IllegalArgumentException("Kontrollpunkte oder Zoom ungültig");
        }
    }
}
