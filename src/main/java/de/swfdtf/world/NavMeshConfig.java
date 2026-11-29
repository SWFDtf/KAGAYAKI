package de.swfdtf.world;

/**
 * Parameter der Recast-NavMesh-Pipeline ({@code #4424}). Längen in Zellen sind ganzzahlig, damit alle späteren
 * Stufen in Ganzzahl-Arithmetik und damit plattformunabhängig bitgenau laufen.
 *
 * @param cellSize               horizontale Zellgröße in Metern
 * @param cellHeight             vertikale Zellgröße in Metern
 * @param walkableSlopeDegrees   maximal begehbare Hangneigung in Grad
 * @param walkableHeight         minimale Durchgangshöhe in Zellen
 * @param walkableClimb          maximale Stufenhöhe in Zellen
 * @param walkableRadius         Agentenradius in Zellen (Erosion)
 * @param minRegionArea          minimale Regionsgröße in Spans
 * @param maxEdgeLength          maximale Konturkantenlänge in Zellen (0 = unbegrenzt)
 * @param maxSimplificationError maximale Abweichung der vereinfachten Kontur in Zellen
 * @param maxVertsPerPoly        maximale Eckenzahl konvexer Polygone (3–12)
 */
public record NavMeshConfig(float cellSize, float cellHeight, float walkableSlopeDegrees, int walkableHeight,
                            int walkableClimb, int walkableRadius, int minRegionArea, int maxEdgeLength,
                            float maxSimplificationError, int maxVertsPerPoly) {

    /**
     * Validiert die Parameter.
     *
     * @param cellSize               horizontale Zellgröße
     * @param cellHeight             vertikale Zellgröße
     * @param walkableSlopeDegrees   maximale Neigung
     * @param walkableHeight         Durchgangshöhe
     * @param walkableClimb          Stufenhöhe
     * @param walkableRadius         Agentenradius
     * @param minRegionArea          minimale Regionsgröße
     * @param maxEdgeLength          maximale Kantenlänge
     * @param maxSimplificationError maximale Abweichung
     * @param maxVertsPerPoly        maximale Eckenzahl
     */
    public NavMeshConfig {
        if (cellSize <= 0 || cellHeight <= 0 || walkableHeight < 1 || walkableClimb < 0 || walkableRadius < 0
                || minRegionArea < 0 || maxEdgeLength < 0 || maxSimplificationError < 0
                || maxVertsPerPoly < 3 || maxVertsPerPoly > 12) {
            throw new IllegalArgumentException("invalid navmesh config");
        }
    }

    /**
     * Vorgabe für menschengroße Agenten (Radius 0,5 m, Höhe 2 m, Stufe 0,5 m, 45°).
     *
     * @return Konfiguration
     */
    public static NavMeshConfig humanoid() {
        return new NavMeshConfig(0.5f, 0.25f, 45f, 8, 2, 1, 32, 24, 1.3f, 6);
    }
}
