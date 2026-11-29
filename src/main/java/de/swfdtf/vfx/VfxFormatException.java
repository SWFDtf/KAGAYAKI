package de.swfdtf.vfx;

/**
 * Ungültige {@code .kagvfx}-Daten oder ungültiger Modul-Stack ({@code #4825}).
 */
public final class VfxFormatException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    /**
     * Erstellt die Ausnahme.
     *
     * @param message Beschreibung
     */
    public VfxFormatException(String message) {
        super(message);
    }

    /**
     * Erstellt die Ausnahme mit Ursache.
     *
     * @param message Beschreibung
     * @param cause Ursache
     */
    public VfxFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
