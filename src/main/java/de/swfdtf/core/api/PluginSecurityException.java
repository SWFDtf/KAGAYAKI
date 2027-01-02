package de.swfdtf.core.api;

/**
 * Wird ausgelöst, wenn ein Plugin eine nicht im Manifest gewährte Capability nutzt — beim Laden durch den
 * Bytecode-Verifier oder zur Laufzeit durch einen Capability-Proxy ({@code #2823}).
 */
public final class PluginSecurityException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Kennung des betroffenen Plugins. */
    private final String pluginId;

    /** Fehlende Capability oder {@code null}. */
    @Nullable
    private final PluginCapability missingCapability;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param pluginId          Kennung des betroffenen Plugins
     * @param missingCapability fehlende Capability oder {@code null}, wenn der Zugriff grundsätzlich verboten ist
     * @param message           Beschreibung des Verstoßes
     */
    public PluginSecurityException(String pluginId, @Nullable PluginCapability missingCapability, String message) {
        super(message);
        this.pluginId = pluginId;
        this.missingCapability = missingCapability;
    }

    /**
     * Liefert die Kennung des betroffenen Plugins.
     *
     * @return Plugin-Kennung
     */
    public String pluginId() {
        return pluginId;
    }

    /**
     * Liefert die fehlende Capability.
     *
     * @return fehlende Capability oder {@code null}
     */
    @Nullable
    public PluginCapability missingCapability() {
        return missingCapability;
    }
}
