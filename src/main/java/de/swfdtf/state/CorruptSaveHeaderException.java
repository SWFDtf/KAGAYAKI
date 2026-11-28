package de.swfdtf.state;

/**
 * Ungeprüfte Ausnahme für manipulierte oder beschädigte {@code KST2}-Container (Magic, Header-CRC32C,
 * reservierte Bytes, Längen oder Payload-Prüfsumme) im {@link KStateV2Codec} ({@code #2222}).
 */
public class CorruptSaveHeaderException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Erzeugt die Ausnahme mit Beschreibung.
     *
     * @param message Fehlerbeschreibung
     */
    public CorruptSaveHeaderException(String message) {
        super(message);
    }
}
