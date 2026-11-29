package de.swfdtf.world;

/**
 * Vollständige Recast-Voxel-NavMesh-Pipeline in reinem Java ({@code #4424}): Rasterisierung in ein
 * {@link Heightfield}, Filter, {@link CompactHeightfield} mit Erosion, Distanzfeld und Watershed-Regionen,
 * {@link ContourSet} und konvexes {@link PolyMesh}. Ab dem Heightfield arbeitet die Pipeline ausschließlich mit
 * Ganzzahlen; die Rasterisierung nutzt nur IEEE-754-Grundrechenarten in fester Reihenfolge. Gleiche Eingabe ergibt
 * daher auf jeder Plattform bitidentische Polygone.
 */
public final class NavMeshBuilder {

    private NavMeshBuilder() {
    }

    /**
     * Baut ein NavMesh.
     *
     * @param verts  Vertices (x, y, z) in Metern
     * @param tris   Dreiecksindizes (gegen den Uhrzeigersinn von oben betrachtet = begehbare Oberseite)
     * @param config Parameter
     * @return Polygon-Mesh
     */
    public static PolyMesh build(float[] verts, int[] tris, NavMeshConfig config) {
        float[] bmin = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] bmax = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        for (int i = 0; i + 2 < verts.length; i += 3) {
            for (int k = 0; k < 3; k++) {
                bmin[k] = Math.min(bmin[k], verts[i + k]);
                bmax[k] = Math.max(bmax[k], verts[i + k]);
            }
        }
        float cs = config.cellSize();
        int width = (int) ((bmax[0] - bmin[0]) / cs + 0.5f);
        int height = (int) ((bmax[2] - bmin[2]) / cs + 0.5f);
        Heightfield hf = new Heightfield(width, height, bmin, bmax, cs, config.cellHeight());
        hf.rasterizeTriangles(verts, tris, config.walkableSlopeDegrees(), config.walkableClimb());
        hf.filterLowHangingWalkableObstacles(config.walkableClimb());
        hf.filterLedgeSpans(config.walkableHeight(), config.walkableClimb());
        hf.filterWalkableLowHeightSpans(config.walkableHeight());
        CompactHeightfield chf = new CompactHeightfield(hf, config.walkableHeight(), config.walkableClimb());
        chf.erodeWalkableArea(config.walkableRadius());
        chf.buildDistanceField();
        chf.buildRegions(config.minRegionArea());
        ContourSet contours = new ContourSet(chf, config.maxSimplificationError(), config.maxEdgeLength());
        return new PolyMesh(contours, config.maxVertsPerPoly(), bmin, cs, config.cellHeight());
    }
}
