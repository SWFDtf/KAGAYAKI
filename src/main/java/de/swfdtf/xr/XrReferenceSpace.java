package de.swfdtf.xr;

/**
 * Referenzräume nach OpenXR {@code XrReferenceSpaceType} ({@code #6028}).
 */
public enum XrReferenceSpace {
    /** Spielbereich: Ursprung auf dem Boden, wird von der Neuzentrierung nicht bewegt. */
    STAGE,
    /** Sitzposition: Ursprung und Blickrichtung (nur Gierwinkel) der letzten Neuzentrierung. */
    LOCAL,
    /** Kopffest: Ursprung und Orientierung des Kopfes. */
    VIEW
}
