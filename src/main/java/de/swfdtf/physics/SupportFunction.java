package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

/**
 * Stützfunktion einer konvexen Menge im Weltraum ({@code #3624}).
 */
@FunctionalInterface
public interface SupportFunction {

    /**
     * Liefert den am weitesten in Richtung {@code direction} liegenden Punkt der Menge.
     *
     * @param direction Suchrichtung (muss nicht normiert sein)
     * @return Stützpunkt im Weltraum
     */
    Vec3 support(Vec3 direction);
}
