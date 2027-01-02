package de.swfdtf.physics;

/**
 * Auswahl des Broadphase-Algorithmus der {@link PhysicsWorld} ({@code #3623}, {@code #3652}, {@code #3653}).
 */
public enum BroadphaseMode {

    /** Inkrementeller Dynamic-AABB-Tree mit Pair-Cache (Standard). */
    BVH,

    /** Zeitkohärentes 3-Achsen-Sweep-and-Prune mit Insertion-Sort auf Endpunkt-Listen. */
    SAP_3D,

    /** 1-Achsen-Sweep-and-Prune (X-Achse sortiert, Y/Z beim Sweep geprüft). */
    SAP_1D,

    /** Deterministisches Spatial-Hashing-Gitter mit fester Zellgröße. */
    SPATIAL_HASH
}
