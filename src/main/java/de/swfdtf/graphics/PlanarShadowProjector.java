package de.swfdtf.graphics;

import org.joml.Vector3f;

import java.util.Objects;

/**
 * Flacht den Polygon-Schatten einer 2.5D-Figur per Scher-Projektion auf die Terrain-Ebene unter ihr ab
 * ({@code #1721}).
 *
 * <p>Die Ebene wird aus der Höhenfunktion unter dem Fußpunkt (zentrale Differenzen) abgeleitet. Jeder Eckpunkt wird
 * entlang der Lichtrichtung auf diese Ebene gebracht und um {@code bias} entlang der Normale angehoben, liegt also
 * nie unter der Schräge.</p>
 */
public final class PlanarShadowProjector {

    /** Höhenfunktion des Terrains. */
    @FunctionalInterface
    public interface HeightFunction {
        /**
         * Liefert die Terrainhöhe.
         *
         * @param x Welt X
         * @param z Welt Z
         * @return Höhe Y
         */
        float height(float x, float z);
    }

    /**
     * Terrain-Ebene.
     *
     * @param point  Punkt auf der Ebene
     * @param normal normierte Normale nach oben
     */
    public record Plane(Vector3f point, Vector3f normal) {

        /**
         * Vorzeichenbehafteter Abstand eines Punkts.
         *
         * @param p Punkt
         * @return Abstand, positiv über der Ebene
         */
        public float distance(Vector3f p) {
            return (p.x - point.x) * normal.x + (p.y - point.y) * normal.y + (p.z - point.z) * normal.z;
        }
    }

    private final float bias;

    /**
     * Erzeugt den Projektor.
     *
     * @param bias Abstand über der Ebene gegen Z-Fighting, {@code >= 0}
     */
    public PlanarShadowProjector(float bias) {
        if (!(bias >= 0)) {
            throw new IllegalArgumentException("bias muss >= 0 sein");
        }
        this.bias = bias;
    }

    /**
     * Bestimmt die lokale Terrain-Ebene unter einem Fußpunkt.
     *
     * @param terrain Höhenfunktion
     * @param x       Fußpunkt X
     * @param z       Fußpunkt Z
     * @param step    Abtastweite der Ableitung
     * @return Ebene
     */
    public static Plane planeUnder(HeightFunction terrain, float x, float z, float step) {
        Objects.requireNonNull(terrain, "terrain");
        float dx = (terrain.height(x + step, z) - terrain.height(x - step, z)) / (2 * step);
        float dz = (terrain.height(x, z + step) - terrain.height(x, z - step)) / (2 * step);
        return new Plane(new Vector3f(x, terrain.height(x, z), z), new Vector3f(-dx, 1, -dz).normalize());
    }

    /**
     * Projiziert Polygon-Eckpunkte auf die Ebene.
     *
     * @param vertices   Eckpunkte {@code x,y,z} fortlaufend
     * @param lightTravel Ausbreitungsrichtung des Lichts (von der Lampe zum Boden)
     * @param plane      Zielebene
     * @return projizierte Eckpunkte; leeres Feld, wenn das Licht parallel zur Ebene oder von unten kommt
     */
    public float[] project(float[] vertices, Vector3f lightTravel, Plane plane) {
        Vector3f d = new Vector3f(lightTravel).normalize();
        float denom = d.dot(plane.normal());
        if (!(denom < -1e-4f)) {
            return new float[0];
        }
        float[] out = new float[vertices.length];
        for (int i = 0; i + 2 < vertices.length; i += 3) {
            Vector3f p = new Vector3f(vertices[i], vertices[i + 1], vertices[i + 2]);
            float t = -plane.distance(p) / denom;
            p.add(d.x * t, d.y * t, d.z * t).add(plane.normal().x * bias, plane.normal().y * bias,
                    plane.normal().z * bias);
            out[i] = p.x;
            out[i + 1] = p.y;
            out[i + 2] = p.z;
        }
        return out;
    }
}
