package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

/**
 * Konvexe Kollisionsform, definiert über ihre lokale Stützfunktion ({@code #3624}).
 */
public interface ConvexShape {

    /**
     * Stützpunkt im lokalen Körperraum.
     *
     * @param direction lokale Suchrichtung
     * @return lokaler Stützpunkt
     */
    Vec3 localSupport(Vec3 direction);

    /**
     * Trägheitstensor im Körperraum für die gegebene Masse.
     *
     * @param mass Masse in kg (positiv)
     * @return lokaler Trägheitstensor
     */
    Mat3 localInertia(double mass);

    /**
     * Welt-Stützfunktion für eine Pose.
     *
     * @param position    Weltposition des Körperursprungs
     * @param orientation Weltorientierung
     * @return Stützfunktion im Weltraum
     */
    default SupportFunction transformed(Vec3 position, Quat orientation) {
        return d -> position.add(orientation.rotate(localSupport(orientation.inverseRotate(d))));
    }

    /**
     * Exakte Welt-AABB über sechs Stützabfragen entlang der Koordinatenachsen.
     *
     * @param position    Weltposition
     * @param orientation Weltorientierung
     * @return Welt-AABB
     */
    default Aabb worldBounds(Vec3 position, Quat orientation) {
        SupportFunction s = transformed(position, orientation);
        return new Aabb(
                s.support(Vec3.UNIT_X.negate()).x(), s.support(Vec3.UNIT_Y.negate()).y(),
                s.support(Vec3.UNIT_Z.negate()).z(),
                s.support(Vec3.UNIT_X).x(), s.support(Vec3.UNIT_Y).y(), s.support(Vec3.UNIT_Z).z());
    }
}
