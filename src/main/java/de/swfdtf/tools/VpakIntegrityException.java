package de.swfdtf.tools;

import java.io.IOException;

/** Ein gelesener Block oder der Merkle-Baum eines versiegelten {@code .vpak} passt nicht ({@code #2829}). */
public final class VpakIntegrityException extends IOException {

    private static final long serialVersionUID = 1L;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param message Beschreibung des Verstoßes
     */
    public VpakIntegrityException(String message) {
        super(message);
    }
}
