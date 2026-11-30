package de.swfdtf.xr;

/**
 * Fehler einer OpenXR-Laufzeit, benannt nach dem {@code XrResult}-Code ({@code #6023}).
 */
public final class XrException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** OpenXR-Ergebniscode, z. B. {@code XR_ERROR_CALL_ORDER_INVALID}. */
    private final String result;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param result OpenXR-Ergebniscode
     * @param message Beschreibung
     */
    public XrException(String result, String message) {
        super(result + ": " + message);
        this.result = result;
    }

    /**
     * OpenXR-Ergebniscode.
     *
     * @return Code
     */
    public String result() {
        return result;
    }
}
