package de.swfdtf.graphics;

import de.swfdtf.math.CentripetalSpline2D;

import java.util.Objects;

/**
 * Orient-to-Path und Frenet-Tangent-Ausrichtung für Spline-Mover ({@code #1049}).
 *
 * <p>Aus Position und Ableitung eines {@link CentripetalSpline2D} wird der Tangentenwinkel
 * {@code atan2(y', x')} bestimmt, um {@code angleOffsetDeg} versetzt und optional weich nachgeführt. Der
 * ausgegebene Winkel ist <em>entfaltet</em> (kontinuierlich, ohne Sprung an der {@code ±180°}-Nahtstelle): die
 * Differenz zum Ziel wird stets auf den kürzesten Weg ({@code -180°..180°}) reduziert. Zusätzlich liefert
 * {@link Pose#normalizedDeg()} den Winkel in {@code [0, 360)}. Das Banking (Rollwinkel) folgt der Krümmung der
 * Kurve (Frenet-Normale): {@code bank = clamp(bankFactor * Krümmung)}.</p>
 *
 * <p>Instanzen halten den zuletzt ausgegebenen Winkel und sind nicht threadsicher.</p>
 */
public final class OrientToPath {

    private static final double CURVATURE_STEP = 1.0e-3;

    /**
     * Geschlossene Kurve mit periodischem Parameterbereich {@code [uStart, uEnd)}.
     *
     * @param spline Spline mit Wrap-Stützpunkten an beiden Enden
     * @param uStart Parameter des ersten Originalpunkts
     * @param uEnd Parameter, an dem sich die Kurve schließt (entspricht {@code uStart})
     */
    public record ClosedPath(CentripetalSpline2D spline, double uStart, double uEnd) {

        /**
         * Liefert die Periodenlänge im Parameterraum.
         *
         * @return {@code uEnd - uStart}
         */
        public double period() {
            return uEnd - uStart;
        }

        /**
         * Faltet einen beliebigen Parameter in den Bereich {@code [uStart, uEnd)}.
         *
         * @param u beliebiger Parameter
         * @return gefalteter Parameter
         */
        public double wrap(double u) {
            double p = period();
            double r = (u - uStart) % p;
            return uStart + (r < 0.0 ? r + p : r);
        }
    }

    /**
     * Pose eines Movers auf dem Pfad.
     *
     * @param x Position x
     * @param y Position y
     * @param angleDeg entfalteter, kontinuierlicher Winkel in Grad ({@code 0°} = +x, gegen den Uhrzeigersinn)
     * @param normalizedDeg Winkel in {@code [0, 360)}
     * @param bankDeg Banking-Rollwinkel in Grad (positiv = Linkskurve)
     */
    public record Pose(double x, double y, double angleDeg, double normalizedDeg, double bankDeg) {
    }

    private final CentripetalSpline2D spline;
    private final double angleOffsetDeg;
    private final double bankFactor;
    private final double maxBankDeg;
    private final double smoothingSeconds;
    private double current;
    private boolean initialized;

    /**
     * Erzeugt einen Orientierer.
     *
     * @param spline Pfad
     * @param angleOffsetDeg konstanter Winkelversatz (z. B. {@code -90}, wenn das Sprite nach oben zeigt)
     * @param bankFactor Grad Rollwinkel je {@code 1/Längeneinheit} Krümmung (0 = kein Banking)
     * @param maxBankDeg Betragsgrenze des Banking in Grad
     * @param smoothingSeconds Zeitkonstante der Winkelglättung ({@code 0} = exakt der Tangente folgen)
     * @throws IllegalArgumentException bei negativen Parametern
     */
    public OrientToPath(CentripetalSpline2D spline, double angleOffsetDeg, double bankFactor, double maxBankDeg,
                        double smoothingSeconds) {
        this.spline = Objects.requireNonNull(spline, "spline");
        if (bankFactor < 0.0 || maxBankDeg < 0.0 || smoothingSeconds < 0.0) {
            throw new IllegalArgumentException("Banking- und Glättungsparameter dürfen nicht negativ sein");
        }
        this.angleOffsetDeg = angleOffsetDeg;
        this.bankFactor = bankFactor;
        this.maxBankDeg = maxBankDeg;
        this.smoothingSeconds = smoothingSeconds;
    }

    /**
     * Baut aus geschlossenen Stützpunkten (ohne Wiederholung des ersten Punkts) eine periodische Kurve, deren
     * Tangente an der Nahtstelle stetig ist.
     *
     * @param points verschränkte Punkte {@code x0, y0, …} (mindestens drei)
     * @return geschlossener Pfad
     * @throws IllegalArgumentException bei weniger als drei Punkten
     */
    public static ClosedPath closedLoop(double[] points) {
        Objects.requireNonNull(points, "points");
        int n = points.length / 2;
        if (n < 3 || points.length % 2 != 0) {
            throw new IllegalArgumentException("Mindestens drei Punkte erforderlich");
        }
        double[] ext = new double[(n + 3) * 2];
        System.arraycopy(points, (n - 1) * 2, ext, 0, 2);
        System.arraycopy(points, 0, ext, 2, n * 2);
        System.arraycopy(points, 0, ext, (n + 1) * 2, 4);
        CentripetalSpline2D s = CentripetalSpline2D.catmullRom(ext);
        return new ClosedPath(s, s.knot(1), s.knot(n + 1));
    }

    /**
     * Setzt die Winkelhistorie zurück; der nächste Aufruf springt auf die Tangente.
     */
    public void reset() {
        initialized = false;
    }

    /**
     * Bestimmt die Pose bei Parameter {@code u} und führt den Winkel um {@code dt} nach.
     *
     * @param u Kurvenparameter (außerhalb des Definitionsbereichs wird begrenzt)
     * @param dt Zeitschritt in Sekunden (nicht negativ)
     * @return Pose mit entfaltetem Winkel
     */
    public Pose update(double u, double dt) {
        double[] p = spline.point(u, new double[2]);
        double target = tangentAngleDeg(u) + angleOffsetDeg;
        if (!initialized) {
            current = target;
            initialized = true;
        } else {
            double delta = shortestDelta(target - current);
            double k = smoothingSeconds <= 0.0 ? 1.0 : 1.0 - Math.exp(-dt / smoothingSeconds);
            current += delta * k;
        }
        double norm = current % 360.0;
        if (norm < 0.0) {
            norm += 360.0;
        }
        return new Pose(p[0], p[1], current, norm, bankAt(u));
    }

    /**
     * Liefert den ungeglätteten Tangentenwinkel der Kurve.
     *
     * @param u Kurvenparameter
     * @return {@code atan2(y', x')} in Grad im Bereich {@code (-180, 180]}
     */
    public double tangentAngleDeg(double u) {
        double[] d = spline.derivative(u, new double[2]);
        return Math.toDegrees(Math.atan2(d[1], d[0]));
    }

    /**
     * Reduziert eine Winkeldifferenz auf den kürzesten Weg.
     *
     * @param deltaDeg beliebige Differenz in Grad
     * @return äquivalente Differenz in {@code [-180, 180]}
     */
    public static double shortestDelta(double deltaDeg) {
        double d = deltaDeg % 360.0;
        if (d > 180.0) {
            d -= 360.0;
        } else if (d < -180.0) {
            d += 360.0;
        }
        return d;
    }

    private double bankAt(double u) {
        if (bankFactor == 0.0 || maxBankDeg == 0.0) {
            return 0.0;
        }
        double h = CURVATURE_STEP;
        double a0 = tangentAngleDeg(u - h);
        double a1 = tangentAngleDeg(u + h);
        double[] d = spline.derivative(u, new double[2]);
        double speed = Math.hypot(d[0], d[1]);
        if (speed < 1.0e-12) {
            return 0.0;
        }
        double curvature = Math.toRadians(shortestDelta(a1 - a0)) / (2.0 * h * speed);
        double bank = bankFactor * curvature;
        return Math.max(-maxBankDeg, Math.min(maxBankDeg, bank));
    }
}
