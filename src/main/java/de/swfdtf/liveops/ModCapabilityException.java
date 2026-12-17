package de.swfdtf.liveops;

/**
 * Laufzeitfehler, wenn ein Mod eine nicht deklarierte Fähigkeit benutzt ({@code #5843}).
 */
public final class ModCapabilityException extends SecurityException {

    private static final long serialVersionUID = 1L;

    /** Fehlende Fähigkeit. */
    private final ModCapability capability;

    /**
     * Erzeugt den Fehler.
     *
     * @param modId Mod-ID
     * @param capability fehlende Fähigkeit
     */
    public ModCapabilityException(String modId, ModCapability capability) {
        super("Mod '" + modId + "' hat die Fähigkeit '" + capability.id() + "' nicht deklariert.");
        this.capability = capability;
    }

    /**
     * Fehlende Fähigkeit.
     *
     * @return Fähigkeit
     */
    public ModCapability capability() {
        return capability;
    }
}
