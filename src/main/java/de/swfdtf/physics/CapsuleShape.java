package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Vec3;

/**
 * Kapsel (Zylinder mit Halbkugel-Kappen) entlang der lokalen Y-Achse ({@code #3632}).
 *
 * <p>Die Kernstrecke liegt von {@code (0, -halfHeight, 0)} bis {@code (0, +halfHeight, 0)}; alle Punkte der Form haben
 * höchstens {@code radius} Abstand zu dieser Strecke. {@code halfHeight == 0} ergibt eine Kugel. Die Stützfunktion ist
 * {@code ±halfHeight·ŷ + radius·d/|d|}, die Trägheit setzt sich aus Zylinder und zwei Halbkugeln zusammen (Parallel-
 * Axis-Theorem für die Kappen).</p>
 *
 * @param halfHeight halbe Länge der Kernstrecke (nicht negativ)
 * @param radius     Radius (positiv)
 */
public record CapsuleShape(double halfHeight, double radius) implements ConvexShape {

    /**
     * Validiert die Maße.
     *
     * @param halfHeight halbe Länge der Kernstrecke (nicht negativ)
     * @param radius     Radius (positiv)
     */
    public CapsuleShape {
        if (!(halfHeight >= 0.0) || Double.isInfinite(halfHeight)) {
            throw new IllegalArgumentException("halfHeight must be finite and >= 0");
        }
        if (!(radius > 0.0) || Double.isInfinite(radius)) {
            throw new IllegalArgumentException("radius must be finite and positive");
        }
    }

    @Override
    public Vec3 localSupport(Vec3 direction) {
        double length = direction.length();
        Vec3 cap = new Vec3(0.0, direction.y() >= 0.0 ? halfHeight : -halfHeight, 0.0);
        return length == 0.0 ? cap.add(new Vec3(radius, 0.0, 0.0)) : cap.addScaled(direction, radius / length);
    }

    @Override
    public Mat3 localInertia(double mass) {
        double cylinderVolume = Math.PI * radius * radius * 2.0 * halfHeight;
        double sphereVolume = 4.0 / 3.0 * Math.PI * radius * radius * radius;
        double mc = mass * cylinderVolume / (cylinderVolume + sphereVolume);
        double ms = mass - mc;
        double length = 2.0 * halfHeight;
        double r2 = radius * radius;
        double iy = 0.5 * mc * r2 + 0.4 * ms * r2;
        double ix = mc * (r2 / 4.0 + length * length / 12.0)
                + ms * (0.4 * r2 + length * length / 4.0 + 3.0 * length * radius / 8.0);
        return Mat3.diagonal(ix, iy, ix);
    }
}
