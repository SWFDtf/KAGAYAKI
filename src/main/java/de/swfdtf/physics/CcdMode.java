package de.swfdtf.physics;

/**
 * Modus der kontinuierlichen Kollisionserkennung eines {@link RigidBody} ({@code #3634}).
 */
public enum CcdMode {

    /** Keine kontinuierliche Erkennung (diskrete Schritte). */
    NONE,

    /** Swept-Test mit Conservative Advancement: Die Positionsintegration wird auf den Time of Impact begrenzt. */
    SWEPT
}
