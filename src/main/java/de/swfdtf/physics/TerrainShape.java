package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Vec3;

/**
 * Gemeinsame Basis statischer, nicht konvexer Terrain-Kollider ({@code #3645}, {@code #3646}).
 *
 * <p>Ein Terrain besteht aus Dreiecken mit stabilen Indizes, einer AABB-Abfrage und der Kantennachbarschaft der
 * Dreiecke. Als {@link ConvexShape} liefert es nur die Hüllbox (für Broadphase und Welt-AABB); die eigentlichen
 * Kontakte erzeugt {@link TerrainContacts} dreiecksweise. Terrain-Körper müssen statisch sein (Masse 0).</p>
 */
public abstract sealed class TerrainShape implements ConvexShape permits TriangleMeshShape, HeightfieldShape {

    /**
     * Besucher für Dreiecke einer AABB-Abfrage.
     */
    @FunctionalInterface
    public interface TriangleVisitor {

        /**
         * Wird je Dreieck aufgerufen, dessen Bounds die Abfragebox überlappen.
         *
         * @param triangle Dreiecksindex
         */
        void accept(int triangle);
    }

    /** Paketinterner Konstruktor ({@link TriangleMeshShape} und {@link HeightfieldShape} sind die einzigen Erben). */
    TerrainShape() {
    }

    /**
     * Lokale Hüllbox des gesamten Terrains.
     *
     * @return Bounds im Körperraum
     */
    public abstract Aabb localBounds();

    /**
     * Besucht alle Dreiecke, deren Bounds die (lokale) Box überlappen.
     *
     * @param box     Abfragebox im Körperraum
     * @param visitor Besucher
     */
    public abstract void query(Aabb box, TriangleVisitor visitor);

    /**
     * Anzahl der Dreiecke.
     *
     * @return Dreieckszahl
     */
    public abstract int triangleCount();

    /**
     * Eckpunkt eines Dreiecks im Körperraum.
     *
     * @param triangle Dreiecksindex
     * @param corner   Ecke 0..2 (Umlauf gegen den Uhrzeigersinn von der Vorderseite)
     * @return Eckpunkt
     */
    public abstract Vec3 vertex(int triangle, int corner);

    /**
     * Nachbardreieck über eine Kante. Kante {@code e} verbindet Ecke {@code e} mit Ecke {@code (e + 1) % 3}.
     *
     * @param triangle Dreiecksindex
     * @param edge     Kante 0..2
     * @return Index des Nachbarn oder {@code -1} am Rand bzw. bei nicht-mannigfaltiger Kante
     */
    public abstract int neighbor(int triangle, int edge);

    /**
     * Optional geglättete Kontaktnormale (Körperraum) am Punkt eines Dreiecks.
     *
     * @param triangle   Dreiecksindex
     * @param localPoint Punkt auf dem Dreieck im Körperraum
     * @param faceNormal Flächennormale (Körperraum, zur Kontaktseite orientiert)
     * @return geglättete Einheitsnormale oder {@code null}, wenn die Flächennormale gilt
     */
    Vec3 smoothedNormal(int triangle, Vec3 localPoint, Vec3 faceNormal) {
        return null;
    }

    @Override
    public final Vec3 localSupport(Vec3 d) {
        Aabb b = localBounds();
        return new Vec3(d.x() >= 0 ? b.maxX() : b.minX(), d.y() >= 0 ? b.maxY() : b.minY(),
                d.z() >= 0 ? b.maxZ() : b.minZ());
    }

    @Override
    public final Mat3 localInertia(double mass) {
        throw new IllegalArgumentException("terrain shapes are static only (mass must be 0)");
    }
}
