package de.swfdtf.world;

/**
 * Agentengrößen mit eigenem NavMesh ({@code #4462}).
 */
public enum NavAgentProfile {
    /** Kleine Wesen. */
    SMALL(0.2f, 1.0f, 0.25f, 50f),
    /** Menschengroß; passt durch eine 1,2-m-Tür. */
    HUMAN(0.4f, 2.0f, 0.5f, 45f),
    /** Große Gegner. */
    LARGE(1.0f, 3.0f, 0.5f, 40f),
    /** Fahrzeuge. */
    VEHICLE(1.2f, 2.0f, 0.25f, 25f);

    private final float radius;
    private final float height;
    private final float climb;
    private final float slope;

    NavAgentProfile(float radius, float height, float climb, float slope) {
        this.radius = radius;
        this.height = height;
        this.climb = climb;
        this.slope = slope;
    }

    /**
     * Radius in Metern.
     *
     * @return Radius
     */
    public float radius() {
        return radius;
    }

    /**
     * Steigungsgrenze in Grad.
     *
     * @return Grad
     */
    public float slopeDegrees() {
        return slope;
    }

    /**
     * Bau-Konfiguration für dieses Profil.
     *
     * @param cellSize   horizontale Zellgröße
     * @param cellHeight vertikale Zellgröße
     * @return Konfiguration
     */
    public NavMeshConfig config(float cellSize, float cellHeight) {
        return new NavMeshConfig(cellSize, cellHeight, slope, (int) Math.ceil(height / cellHeight - 1e-4f),
                (int) Math.floor(climb / cellHeight + 1e-4f), (int) Math.ceil(radius / cellSize - 1e-4f), 8, 60,
                1.3f, 6);
    }
}
