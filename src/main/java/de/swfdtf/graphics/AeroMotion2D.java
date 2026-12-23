package de.swfdtf.graphics;

/**
 * 2D-Strömungskopplung ({@code #1147}): Auftrieb aus dem Anstellwinkel (linear bis zum Strömungsabriss),
 * Magnus-Kraft rotierender Körper, laminarer (linearer) Widerstand und statischer Auftrieb.
 *
 * <p>Koordinaten wie in {@link SolidWorld2D}: Y zeigt nach unten, „oben" ist also {@code -y}. Winkel sind
 * mathematisch positiv im Sinn „Nase nach oben bei Flug nach {@code +x}".</p>
 */
public final class AeroMotion2D {

    /**
     * Aerodynamische Kennwerte (alle Beiwerte bereits mit Dichte und Fläche verrechnet).
     *
     * @param liftSlope Auftrieb je Radiant Anstellwinkel und je (Geschwindigkeit)²
     * @param stallAngle Anstellwinkel in rad, ab dem der Auftrieb bis 90° linear auf 0 abfällt
     * @param linearDrag laminarer Widerstand je Geschwindigkeit
     * @param magnus Magnus-Kraft je (Drehrate · Geschwindigkeit)
     * @param buoyancy statischer Auftrieb als Kraft nach oben
     */
    public record Profile(double liftSlope, double stallAngle, double linearDrag, double magnus, double buoyancy) {
    }

    /**
     * Kraftvektor.
     *
     * @param x X
     * @param y Y (positiv nach unten)
     */
    public record Force(double x, double y) {
    }

    private AeroMotion2D() {
    }

    /**
     * Berechnet die Strömungskraft.
     *
     * @param p Kennwerte
     * @param vx Geschwindigkeit relativ zur Luft X
     * @param vy Geschwindigkeit relativ zur Luft Y (nach unten positiv)
     * @param pitch Lage der Flügelsehne in rad (0 = Nase nach {@code +x}, positiv = Nase oben)
     * @param spin Drehrate in rad/s (positiv = Backspin bei Flug nach {@code +x})
     * @return Kraft ohne Gewichtskraft
     */
    public static Force force(Profile p, double vx, double vy, double pitch, double spin) {
        double speed = Math.hypot(vx, vy);
        double fx = -p.linearDrag() * vx;
        double fy = -p.linearDrag() * vy - p.buoyancy();
        if (speed > 1e-9) {
            double alpha = Math.IEEEremainder(pitch - Math.atan2(-vy, vx), 2 * Math.PI);
            // Auftrieb senkrecht zur Anströmung: (vy, -vx) zeigt bei Flug nach +x nach oben.
            double magnitude = p.liftSlope() * effectiveAngle(alpha, p.stallAngle()) * speed
                    + p.magnus() * spin;
            fx += magnitude * vy;
            fy -= magnitude * vx;
        }
        return new Force(fx, fy);
    }

    private static double effectiveAngle(double alpha, double stall) {
        double a = Math.abs(alpha);
        if (a <= stall) {
            return alpha;
        }
        double half = Math.PI / 2;
        double value = a >= half ? 0.0 : stall * (half - a) / (half - stall);
        return Math.copySign(value, alpha);
    }
}
