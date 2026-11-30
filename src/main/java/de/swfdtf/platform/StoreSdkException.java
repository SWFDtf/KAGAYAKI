package de.swfdtf.platform;

/**
 * Fehler eines Store-SDK-Adapters (SDK nicht initialisiert, Client beendet, Netzwerk weg) ({@code #2826}).
 * {@link SdkStorefrontService} fängt ihn ab und fällt auf den Offline-Dienst zurück.
 */
public final class StoreSdkException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param message Beschreibung
     */
    public StoreSdkException(String message) {
        super(message);
    }
}
