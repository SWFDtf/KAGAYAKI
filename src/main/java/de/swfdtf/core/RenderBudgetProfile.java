package de.swfdtf.core;

/**
 * Gebündelte Render-Budgets für Zielgerätklassen ({@code #1791}): Cluster-Gitter, Volumetric-Samples,
 * Shadow-Cascades, LOD-Bias und Auflösungsfaktor der Render-Pässe.
 */
public enum RenderBudgetProfile {

    /** Mobile bzw. Handheld-Geräte: kleinste Budgets, stärkerer LOD-Bias. */
    HANDHELD(8, 6, 16, 32, 2, 1.5f, 0.5),

    /** Notebooks: mittlere Budgets. */
    LAPTOP(16, 9, 24, 64, 3, 0.5f, 0.75),

    /** Leistungsstarke Desktop-Systeme: volle Budgets ohne LOD-Bias. */
    DESKTOP_ULTRA(32, 18, 48, 128, 4, 0.0f, 1.0);

    private final int clusterTilesX;
    private final int clusterTilesY;
    private final int clusterDepthSlices;
    private final int volumetricSamples;
    private final int shadowCascades;
    private final float lodBias;
    private final double passResolutionScale;

    RenderBudgetProfile(int clusterTilesX, int clusterTilesY, int clusterDepthSlices, int volumetricSamples,
                        int shadowCascades, float lodBias, double passResolutionScale) {
        this.clusterTilesX = clusterTilesX;
        this.clusterTilesY = clusterTilesY;
        this.clusterDepthSlices = clusterDepthSlices;
        this.volumetricSamples = volumetricSamples;
        this.shadowCascades = shadowCascades;
        this.lodBias = lodBias;
        this.passResolutionScale = passResolutionScale;
    }

    /**
     * Anzahl Cluster-Kacheln in X-Richtung.
     *
     * @return Kacheln X
     */
    public int clusterTilesX() {
        return clusterTilesX;
    }

    /**
     * Anzahl Cluster-Kacheln in Y-Richtung.
     *
     * @return Kacheln Y
     */
    public int clusterTilesY() {
        return clusterTilesY;
    }

    /**
     * Anzahl Tiefenscheiben der Cluster.
     *
     * @return Tiefenscheiben
     */
    public int clusterDepthSlices() {
        return clusterDepthSlices;
    }

    /**
     * Stichprobenanzahl für Volumetric-Fog bzw. Volumetric-Licht.
     *
     * @return Samples je Strahl
     */
    public int volumetricSamples() {
        return volumetricSamples;
    }

    /**
     * Anzahl der Schatten-Cascades.
     *
     * @return Cascades
     */
    public int shadowCascades() {
        return shadowCascades;
    }

    /**
     * LOD-Verschiebung; positive Werte wählen gröbere Detailstufen.
     *
     * @return LOD-Bias
     */
    public float lodBias() {
        return lodBias;
    }

    /**
     * Faktor, mit dem die Auflösung aller Render-Pässe relativ zur Basisauflösung skaliert wird.
     *
     * @return Auflösungsfaktor im Bereich (0, 1]
     */
    public double passResolutionScale() {
        return passResolutionScale;
    }
}
