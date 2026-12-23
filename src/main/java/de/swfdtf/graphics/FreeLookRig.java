package de.swfdtf.graphics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * FreeLook-Orbitkamera mit drei Ringen ({@code #1660}): Radius, Höhe und Sichtfeld laufen als kubischer
 * Hermite-Spline (C1-stetig) exakt durch den unteren, mittleren und oberen Ring.
 */
public final class FreeLookRig {

    /**
     * Ein Orbitalring.
     *
     * @param radius     waagrechter Abstand zum Ziel
     * @param height     Höhe über dem Ziel
     * @param fovDegrees vertikales Sichtfeld
     */
    public record Ring(double radius, double height, double fovDegrees) {

        /**
         * Validiert den Ring.
         *
         * @param radius     Radius
         * @param height     Höhe
         * @param fovDegrees Sichtfeld
         */
        public Ring {
            if (!(radius > 0.0) || !(fovDegrees > 0.0 && fovDegrees < 180.0)) {
                throw new IllegalArgumentException("Ungültiger Ring");
            }
        }
    }

    private final Ring bottom;
    private final Ring middle;
    private final Ring top;
    private final double minPitch;
    private final double maxPitch;

    /**
     * Erzeugt das Rig.
     *
     * @param bottom   unterer Ring
     * @param middle   mittlerer Ring
     * @param top      oberer Ring
     * @param minPitch Eingabe-Pitch des unteren Rings in Grad
     * @param maxPitch Eingabe-Pitch des oberen Rings in Grad
     */
    public FreeLookRig(Ring bottom, Ring middle, Ring top, double minPitch, double maxPitch) {
        this.bottom = Objects.requireNonNull(bottom, "bottom");
        this.middle = Objects.requireNonNull(middle, "middle");
        this.top = Objects.requireNonNull(top, "top");
        if (!(maxPitch > minPitch)) {
            throw new IllegalArgumentException("maxPitch muss größer als minPitch sein");
        }
        this.minPitch = minPitch;
        this.maxPitch = maxPitch;
    }

    /**
     * Interpoliert den Ring zu einem Pitch.
     *
     * @param pitchDegrees Eingabe-Pitch (wird geklemmt)
     * @return interpolierter Ring
     */
    public Ring ringAt(double pitchDegrees) {
        double v = Math.max(0.0, Math.min(1.0, (pitchDegrees - minPitch) / (maxPitch - minPitch)));
        return new Ring(spline(bottom.radius, middle.radius, top.radius, v),
                spline(bottom.height, middle.height, top.height, v),
                spline(bottom.fovDegrees, middle.fovDegrees, top.fovDegrees, v));
    }

    /**
     * Berechnet den Kamerazustand: Blick auf das Ziel.
     *
     * @param target       Zielpunkt
     * @param yawDegrees   Umlaufwinkel
     * @param pitchDegrees Eingabe-Pitch
     * @return Zustand
     */
    public VirtualCamera.State state(Vec3 target, double yawDegrees, double pitchDegrees) {
        Ring ring = ringAt(pitchDegrees);
        double yaw = Math.toRadians(yawDegrees);
        Vec3 position = target.add(new Vec3(Math.sin(yaw) * ring.radius, ring.height, Math.cos(yaw) * ring.radius));
        Quat rotation = Quat.fromAxisAngle(new Vec3(0.0, 1.0, 0.0), yaw)
                .mul(Quat.fromAxisAngle(new Vec3(1.0, 0.0, 0.0), -Math.atan2(ring.height, ring.radius)));
        return new VirtualCamera.State(position, rotation, ring.fovDegrees, Math.hypot(ring.radius, ring.height), 2.8);
    }

    private static double spline(double p0, double p1, double p2, double v) {
        boolean upper = v > 0.5;
        double t = upper ? (v - 0.5) * 2.0 : v * 2.0;
        double mid = (p2 - p0) * 0.5;
        double a = upper ? p1 : p0;
        double b = upper ? p2 : p1;
        double ma = upper ? mid : p1 - p0;
        double mb = upper ? p2 - p1 : mid;
        double t2 = t * t;
        double t3 = t2 * t;
        return (2 * t3 - 3 * t2 + 1) * a + (t3 - 2 * t2 + t) * ma + (-2 * t3 + 3 * t2) * b + (t3 - t2) * mb;
    }
}
