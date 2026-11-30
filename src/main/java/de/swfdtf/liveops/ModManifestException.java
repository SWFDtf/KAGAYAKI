package de.swfdtf.liveops;

/**
 * Fehler beim Lesen einer {@code mod.toml} – mit verständlicher Meldung inklusive Datei und Zeile ({@code #5826}).
 */
public final class ModManifestException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param message verständliche Meldung
     */
    public ModManifestException(String message) {
        super(message);
    }
}
