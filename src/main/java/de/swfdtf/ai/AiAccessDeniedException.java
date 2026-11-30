package de.swfdtf.ai;

/**
 * Wird geworfen, wenn kein freigegebener Anbieter eine Anfrage bedienen darf ({@code #6022}).
 */
public final class AiAccessDeniedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param message Meldung
     */
    public AiAccessDeniedException(String message) {
        super(message);
    }
}
