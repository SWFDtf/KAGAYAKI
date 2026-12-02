package de.swfdtf.platform;

/**
 * Eine native Bibliothek stimmt nicht mit dem erwarteten SHA-256-Wert überein ({@code #5428}); sie wird nicht
 * geladen.
 */
public final class NativeIntegrityException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Relativer Pfad laut Manifest. */
    private final String libraryPath;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param libraryPath relativer Pfad der Bibliothek im Manifest
     * @param message     Beschreibung
     */
    public NativeIntegrityException(String libraryPath, String message) {
        super(message);
        this.libraryPath = libraryPath;
    }

    /**
     * Relativer Pfad der betroffenen Bibliothek.
     *
     * @return Pfad
     */
    public String libraryPath() {
        return libraryPath;
    }
}
