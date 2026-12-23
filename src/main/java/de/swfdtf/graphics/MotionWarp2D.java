package de.swfdtf.graphics;

/**
 * Motion-Warping ({@code #1146}): verformt laufende Root-Motion in einem Zeitfenster so, dass die Position (und
 * optional die Drehung) am Fensterende auf einem beweglichen Anker endet. Die verbleibende Abweichung wird nach
 * dem Anteil der verbleibenden Autorenbewegung verteilt, ohne Autorenbewegung nach Zeit.
 */
public final class MotionWarp2D {

    private final RootMotion2D motion;
    private final double start;
    private final double end;

    /**
     * Erstellt das Warp-Fenster.
     *
     * @param motion Autorenbewegung
     * @param start Fensteranfang in Sekunden
     * @param end Fensterende in Sekunden
     */
    public MotionWarp2D(RootMotion2D motion, double start, double end) {
        if (!(end > start) || start < 0) {
            throw new IllegalArgumentException("Fenster muss 0 <= start < end erfüllen");
        }
        this.motion = motion;
        this.start = start;
        this.end = end;
    }

    /**
     * Warpt den Abschnitt eines Ticks.
     *
     * @param pose aktuelle Weltpose (x, y, Drehung)
     * @param from Tickanfang
     * @param to Tickende
     * @param anchor aktueller Zielanker (x, y, Drehung)
     * @return neue Weltpose
     */
    public RootMotion2D.Delta advance(RootMotion2D.Delta pose, double from, double to, RootMotion2D.Delta anchor) {
        RootMotion2D.Delta p = pose;
        double a = Math.max(from, start);
        double b = Math.min(to, end);
        if (from < a) {
            p = add(p, motion.extract(from, Math.min(to, a)));
        }
        if (b > a) {
            RootMotion2D.Delta step = motion.extract(a, b);
            RootMotion2D.Delta rest = motion.extract(a, end);
            double length = 0;
            double covered = 0;
            // Weglänge entlang der Kurve, damit Hin- und Rückbewegungen mitzählen.
            double dt = (end - a) / 64;
            for (int i = 0; i < 64; i++) {
                RootMotion2D.Delta s = motion.extract(a + i * dt, a + (i + 1) * dt);
                double l = Math.hypot(s.dx(), s.dy());
                length += l;
                covered += l * Math.max(0, Math.min(1, (b - a - i * dt) / dt));
            }
            double f = b >= end ? 1 : length > 1e-9 ? covered / length : (b - a) / (end - a);
            p = new RootMotion2D.Delta(
                    p.dx() + step.dx() + f * (anchor.dx() - p.dx() - rest.dx()),
                    p.dy() + step.dy() + f * (anchor.dy() - p.dy() - rest.dy()),
                    p.rotation() + step.rotation()
                            + f * Math.IEEEremainder(anchor.rotation() - p.rotation() - rest.rotation(), 2 * Math.PI));
        }
        if (to > end) {
            p = add(p, motion.extract(Math.max(from, end), to));
        }
        return p;
    }

    private static RootMotion2D.Delta add(RootMotion2D.Delta a, RootMotion2D.Delta b) {
        return new RootMotion2D.Delta(a.dx() + b.dx(), a.dy() + b.dy(), a.rotation() + b.rotation());
    }
}
