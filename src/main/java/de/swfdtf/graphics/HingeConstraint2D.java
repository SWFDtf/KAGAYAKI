package de.swfdtf.graphics;

/**
 * Winkelschranke eines 2D-IK-Gelenks ({@code #1080}): der Winkel eines Segments relativ zu seinem Elternsegment bleibt
 * im Intervall {@code [minDeg, maxDeg]}. Wird von {@link FabrikSolver2D} und {@link CcdIkSolver2D} angewendet.
 *
 * @param minDeg kleinster Winkel in Grad, mindestens {@code -180}
 * @param maxDeg größter Winkel in Grad, höchstens {@code 180}
 */
public record HingeConstraint2D(double minDeg, double maxDeg) {

    /**
     * Prüft die Grenzen.
     *
     * @throws IllegalArgumentException wenn nicht {@code -180 <= minDeg <= maxDeg <= 180} gilt
     */
    public HingeConstraint2D {
        if (!(minDeg >= -180.0 && minDeg <= maxDeg && maxDeg <= 180.0)) {
            throw new IllegalArgumentException("Erwartet -180 <= minDeg <= maxDeg <= 180: " + minDeg + ", " + maxDeg);
        }
    }

    /**
     * Klemmt einen Winkel auf die nächstgelegene gültige Stellung.
     *
     * @param radians Winkel in Radiant (beliebig oft umlaufend)
     * @return gültiger Winkel in Radiant
     */
    public double clamp(double radians) {
        double angle = wrap(radians);
        double min = Math.toRadians(minDeg);
        double max = Math.toRadians(maxDeg);
        if (angle >= min && angle <= max) {
            return angle;
        }
        return Math.abs(wrap(angle - min)) <= Math.abs(wrap(angle - max)) ? min : max;
    }

    static double wrap(double radians) {
        double a = Math.IEEEremainder(radians, 2.0 * Math.PI);
        return a <= -Math.PI ? a + 2.0 * Math.PI : a;
    }
}
