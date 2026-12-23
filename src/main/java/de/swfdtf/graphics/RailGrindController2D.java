package de.swfdtf.graphics;

import de.swfdtf.math.CentripetalSpline2D;

import java.util.List;

/**
 * Rail-Grinding entlang gekrümmter 2D-Splines ({@code #1091}).
 *
 * <p>Bildschirmkoordinaten (Y nach unten). Ein fallender Körper rastet ein, wenn seine Bahn eine Schiene von oben
 * kreuzt. Die Projektion der Geschwindigkeit auf die Tangente bestimmt die Fahrtrichtung; der Betrag bleibt
 * vollständig erhalten, der Fallimpuls geht also verlustfrei in Schienengeschwindigkeit über. Auf der Schiene gilt
 * Energieerhaltung.</p>
 */
public final class RailGrindController2D {

    /** Schiene als Bogenlängen-parametrisierter Streckenzug. */
    public static final class Rail {

        private final double[] pts;
        private final double[] arc;

        /**
         * Erzeugt eine Schiene aus Punkten.
         *
         * @param points Koordinaten {@code x0, y0, x1, y1, …} (mindestens zwei Punkte)
         */
        public Rail(double... points) {
            if (points.length < 4 || points.length % 2 != 0) {
                throw new IllegalArgumentException("mindestens zwei Punkte nötig");
            }
            pts = points.clone();
            arc = new double[points.length / 2];
            for (int i = 1; i < arc.length; i++) {
                arc[i] = arc[i - 1] + Math.hypot(pts[2 * i] - pts[2 * i - 2], pts[2 * i + 1] - pts[2 * i - 1]);
            }
        }

        /**
         * Tastet einen Spline ab.
         *
         * @param spline            Spline
         * @param samplesPerSegment Stützstellen je Segment
         * @return Schiene
         */
        public static Rail of(CentripetalSpline2D spline, int samplesPerSegment) {
            int n = (spline.pointCount() - 1) * samplesPerSegment;
            double[] out = new double[2 * (n + 1)];
            double[] p = new double[2];
            double from = spline.domainStart();
            double span = spline.domainEnd() - from;
            for (int i = 0; i <= n; i++) {
                spline.point(from + span * i / n, p);
                out[2 * i] = p[0];
                out[2 * i + 1] = p[1];
            }
            return new Rail(out);
        }

        /**
         * Gesamtlänge.
         *
         * @return Bogenlänge
         */
        public double length() {
            return arc[arc.length - 1];
        }

        private int segment(double s) {
            int i = 0;
            while (i < arc.length - 2 && s > arc[i + 1]) {
                i++;
            }
            return i;
        }

        private double[] tangentAt(int i) {
            double len = arc[i + 1] - arc[i];
            return new double[] {(pts[2 * i + 2] - pts[2 * i]) / len, (pts[2 * i + 3] - pts[2 * i + 1]) / len};
        }

        private double[] pointAt(double s) {
            int i = segment(s);
            double[] t = tangentAt(i);
            double d = s - arc[i];
            return new double[] {pts[2 * i] + t[0] * d, pts[2 * i + 1] + t[1] * d};
        }
    }

    private final double gravity;
    private Rail rail;
    private double s;
    private double speed;
    private double x;
    private double y;
    private double vx;
    private double vy;

    /**
     * Erzeugt einen Controller für einen fliegenden Körper.
     *
     * @param x       Position X
     * @param y       Position Y
     * @param vx      Geschwindigkeit X
     * @param vy      Geschwindigkeit Y
     * @param gravity Schwerkraft (positiv)
     */
    public RailGrindController2D(double x, double y, double vx, double vy, double gravity) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.gravity = gravity;
    }

    /**
     * Simuliert einen Schritt: im Flug mit Einrasten, sonst Grinden.
     *
     * @param rails verfügbare Schienen
     * @param dt    Schrittweite in s
     */
    public void step(List<Rail> rails, double dt) {
        if (rail == null) {
            fly(rails, dt);
        } else {
            grind(dt);
        }
    }

    private void fly(List<Rail> rails, double dt) {
        double nx = x + vx * dt;
        double ny = y + vy * dt + 0.5 * gravity * dt * dt;
        double nvy = vy + gravity * dt;
        double best = 2.0;
        Rail hit = null;
        double hitS = 0.0;
        for (Rail r : rails) {
            for (int i = 0; i < r.arc.length - 1; i++) {
                double ex = r.pts[2 * i + 2] - r.pts[2 * i];
                double ey = r.pts[2 * i + 3] - r.pts[2 * i + 1];
                double mx = nx - x;
                double my = ny - y;
                double den = mx * ey - my * ex;
                if (den == 0.0) {
                    continue;
                }
                double t = ((r.pts[2 * i] - x) * ey - (r.pts[2 * i + 1] - y) * ex) / den;
                double u = ((r.pts[2 * i] - x) * my - (r.pts[2 * i + 1] - y) * mx) / den;
                // Nur von oben: Bewegung zeigt zur Unterseite der Schiene.
                boolean fromAbove = (my * ex - mx * ey) * Math.signum(ex) > 0.0;
                if (fromAbove && t >= 0.0 && t <= 1.0 && u >= 0.0 && u <= 1.0 && t < best) {
                    best = t;
                    hit = r;
                    hitS = r.arc[i] + u * (r.arc[i + 1] - r.arc[i]);
                }
            }
        }
        if (hit == null) {
            x = nx;
            y = ny;
            vy = nvy;
        } else {
            attach(hit, hitS, vx, vy + gravity * dt * best);
        }
    }

    private void attach(Rail target, double at, double inVx, double inVy) {
        rail = target;
        s = at;
        double[] t = target.tangentAt(target.segment(at));
        double along = inVx * t[0] + inVy * t[1];
        double dir = along != 0.0 ? Math.signum(along) : t[1] >= 0.0 ? 1.0 : -1.0;
        speed = dir * Math.hypot(inVx, inVy);
        sync();
    }

    private void grind(double dt) {
        double[] before = rail.pointAt(s);
        double ty = rail.tangentAt(rail.segment(s))[1];
        double next = s + speed * dt + 0.5 * gravity * ty * dt * dt;
        double clamped = Math.max(0.0, Math.min(rail.length(), next));
        double[] after = rail.pointAt(clamped);
        double v2 = speed * speed + 2.0 * gravity * (after[1] - before[1]);
        double dir = v2 > 0.0 && speed != 0.0 ? Math.signum(speed) : Math.signum(ty);
        speed = dir * Math.sqrt(Math.max(0.0, v2));
        s = clamped;
        sync();
        if (next < 0.0 || next > rail.length()) {
            rail = null;
        }
    }

    private void sync() {
        double[] p = rail.pointAt(s);
        double[] t = rail.tangentAt(rail.segment(s));
        x = p[0];
        y = p[1];
        vx = speed * t[0];
        vy = speed * t[1];
    }

    /**
     * Wechselt auf eine andere Schiene, wenn deren nächster Punkt nah genug ist.
     *
     * @param target      Zielschiene
     * @param maxDistance größter zulässiger Abstand
     * @return {@code true} bei Wechsel
     */
    public boolean switchRail(Rail target, double maxDistance) {
        if (rail == null || target == rail) {
            return false;
        }
        double best = Double.POSITIVE_INFINITY;
        double bestS = 0.0;
        for (int i = 0; i < target.arc.length - 1; i++) {
            double[] t = target.tangentAt(i);
            double len = target.arc[i + 1] - target.arc[i];
            double u = (x - target.pts[2 * i]) * t[0] + (y - target.pts[2 * i + 1]) * t[1];
            u = Math.max(0.0, Math.min(len, u));
            double d = Math.hypot(x - target.pts[2 * i] - u * t[0], y - target.pts[2 * i + 1] - u * t[1]);
            if (d < best) {
                best = d;
                bestS = target.arc[i] + u;
            }
        }
        if (best > maxDistance) {
            return false;
        }
        attach(target, bestS, vx, vy);
        return true;
    }

    /**
     * Grindet der Körper?
     *
     * @return {@code true} auf einer Schiene
     */
    public boolean isGrinding() {
        return rail != null;
    }

    /**
     * Position X.
     *
     * @return X
     */
    public double x() {
        return x;
    }

    /**
     * Position Y.
     *
     * @return Y
     */
    public double y() {
        return y;
    }

    /**
     * Geschwindigkeit X.
     *
     * @return X-Anteil
     */
    public double vx() {
        return vx;
    }

    /**
     * Geschwindigkeit Y.
     *
     * @return Y-Anteil
     */
    public double vy() {
        return vy;
    }
}
