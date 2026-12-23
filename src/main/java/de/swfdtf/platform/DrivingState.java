package de.swfdtf.platform;

/** Fahrzustand eines Fahrzeugs ({@code #5605}). */
public enum DrivingState {
    /** Fahrzeug steht im Parkzustand. */
    PARKED,
    /** Fahrzeug fährt (oder ist fahrbereit). */
    DRIVING,
    /** Zustand unbekannt; wird wie Fahrt behandelt. */
    UNKNOWN
}
