package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Vec3;

/**
 * Kugel um den Körperursprung ({@code #3628}); Stützfunktion {@code r · d/|d|}.
 *
 * @param radius Radius in Metern (positiv)
 */
public record SphereShape(double radius) implements ConvexShape {

    /**
     * Validiert den Radius.
     *
     * @param radius Radius in Metern (positiv)
     */
    public SphereShape {
        if (!(radius > 0.0)) {
            throw new IllegalArgumentException("radius must be positive");
        }
    }

    @Override
    public Vec3 localSupport(Vec3 direction) {
        double length = direction.length();
        return length == 0.0 ? new Vec3(radius, 0.0, 0.0) : direction.scale(radius / length);
    }

    @Override
    public Mat3 localInertia(double mass) {
        double i = 0.4 * mass * radius * radius;
        return Mat3.diagonal(i, i, i);
    }
}
