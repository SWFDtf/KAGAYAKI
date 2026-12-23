package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

/**
 * Framing, Turntable-Position und Drei-Punkt-Licht für eine Diorama-Ansicht ({@code #1763}).
 *
 * <p>Das Framing nutzt die Bounding-Sphere des Props. Der Abstand ist {@code r / sin(θ)}, mit {@code θ} als halbem
 * kleineren Blickwinkel. Damit füllt die Sphere die Bildbreite oder -höhe unabhängig von ihrer Größe. Der Turntable
 * dreht die Kamera um den Mittelpunkt der Sphere, nicht um den Ursprung des Meshes. Das Drei-Punkt-Licht besteht aus
 * Key, Fill und Rim. Der Renderer-Anschluss fehlt in diesem Paket.
 */
public final class DioramaTurntable {

    /** Verhältnis Fill zu Key. */
    public static final double FILL_RATIO = 0.5;

    /** Intensität des Rimlichts relativ zum Key. */
    public static final double RIM_RATIO = 0.8;

    private DioramaTurntable() {
    }

    /**
     * Kameraabstand, bei dem die Bounding-Sphere den kleineren Blickwinkel genau ausfüllt.
     *
     * @param radius      Radius der Bounding-Sphere in Metern, größer 0
     * @param fovYRadians vertikaler Blickwinkel in Radiant, zwischen 0 und π
     * @param aspect      Breite zu Höhe, größer 0
     * @param margin      Randfaktor: 1 füllt den Rahmen genau aus, größer als 1 lässt Rand
     * @return Abstand in Metern
     */
    public static double framingDistance(double radius, double fovYRadians, double aspect, double margin) {
        double hFov = 2.0 * Math.atan(Math.tan(fovYRadians * 0.5) * aspect);
        double halfMin = Math.min(fovYRadians, hFov) * 0.5;
        return margin * radius / Math.sin(halfMin);
    }

    /**
     * Kameraposition auf der Turntable-Bahn um den Mittelpunkt der Sphere.
     *
     * @param center   Mittelpunkt der Sphere
     * @param distance Abstand zum Mittelpunkt
     * @param yaw      Drehung um die Hochachse in Radiant
     * @param pitch    Neigung in Radiant, zwischen {@code -π/2} und {@code π/2}
     * @return Kameraposition
     */
    public static Vec3 cameraOnTurntable(Vec3 center, double distance, double yaw, double pitch) {
        double cp = Math.cos(pitch);
        return new Vec3(
                center.x() + distance * cp * Math.sin(yaw),
                center.y() + distance * Math.sin(pitch),
                center.z() + distance * cp * Math.cos(yaw));
    }

    /**
     * Richtung und relative Intensität eines Lichts im Drei-Punkt-Rig.
     *
     * @param direction Richtung vom Objekt zur Lichtquelle, normiert
     * @param intensity relative Intensität, Key ist 1
     */
    public record Light(Vec3 direction, double intensity) {
    }

    /**
     * Drei-Punkt-Licht: Key vorne oben links, Fill vorne rechts, Rim hinten oben.
     *
     * @return Lichter in der Reihenfolge Key, Fill, Rim
     */
    public static Light[] threePointRig() {
        double s = Math.sqrt(0.5);
        return new Light[] {
            new Light(normalize(-s, s * 0.5, s), 1.0),
            new Light(normalize(s, 0.1, s), FILL_RATIO),
            new Light(normalize(0.0, s, -1.0), RIM_RATIO),
        };
    }

    private static Vec3 normalize(double x, double y, double z) {
        double len = Math.sqrt(x * x + y * y + z * z);
        return new Vec3(x / len, y / len, z / len);
    }
}
