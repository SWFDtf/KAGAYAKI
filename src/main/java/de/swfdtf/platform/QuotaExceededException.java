package de.swfdtf.platform;

import java.io.IOException;

/** Der Browser-Speicher ist erschöpft ({@code QuotaExceededError}, {@code #5438}). */
public final class QuotaExceededException extends IOException {

    private static final long serialVersionUID = 1L;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param message Beschreibung
     */
    public QuotaExceededException(String message) {
        super(message);
    }
}
