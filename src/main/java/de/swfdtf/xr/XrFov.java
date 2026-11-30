package de.swfdtf.xr;

/**
 * Asymmetrisches Sichtfeld eines Auges nach OpenXR {@code XrFovf} (Winkel in Radiant, links/unten negativ)
 * ({@code #6024}).
 *
 * @param angleLeft linker Winkel
 * @param angleRight rechter Winkel
 * @param angleUp oberer Winkel
 * @param angleDown unterer Winkel
 */
public record XrFov(float angleLeft, float angleRight, float angleUp, float angleDown) {

    /**
     * Prüft, dass das Sichtfeld nicht leer ist.
     *
     * @param angleLeft linker Winkel
     * @param angleRight rechter Winkel
     * @param angleUp oberer Winkel
     * @param angleDown unterer Winkel
     */
    public XrFov {
        if (!(angleRight > angleLeft) || !(angleUp > angleDown)) {
            throw new IllegalArgumentException("Leeres Sichtfeld");
        }
    }
}
