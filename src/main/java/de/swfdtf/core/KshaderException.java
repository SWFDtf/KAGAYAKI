package de.swfdtf.core;

import java.io.Serial;

/**
 * Übersetzungsfehler eines {@code kshader}-Quelltexts mit Zeilennummer ({@code #5602}).
 */
public final class KshaderException extends IllegalArgumentException {

    @Serial
    private static final long serialVersionUID = 1L;

    /** Zeile des Fehlers, 1-basiert. */
    private final int line;

    KshaderException(int line, String message) {
        super("kshader Zeile " + line + ": " + message);
        this.line = line;
    }

    /**
     * Zeile des Fehlers.
     *
     * @return 1-basierte Zeilennummer
     */
    public int line() {
        return line;
    }
}
