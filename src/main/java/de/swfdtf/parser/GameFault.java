package de.swfdtf.parser;

/** Eine Ausnahme aus einer eigenen Java-Klasse; {@code getCause()} ist die urspruengliche. */
public final class GameFault extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Verpackt eine Ausnahme.
     *
     * @param message Meldung
     * @param cause   urspruengliche Ausnahme
     */
    public GameFault(String message, Throwable cause) {
        super(message, cause);
    }
}
