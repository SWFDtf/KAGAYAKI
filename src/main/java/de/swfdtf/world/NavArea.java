package de.swfdtf.world;

/**
 * Semantische Flächenart eines NavMesh-Polygons ({@code #4461}).
 */
public enum NavArea {
    /** Normaler Boden. */
    GROUND,
    /** Straße. */
    ROAD,
    /** Schlamm. */
    MUD,
    /** Wasser. */
    WATER,
    /** Gefahrenbereich. */
    HAZARD
}
