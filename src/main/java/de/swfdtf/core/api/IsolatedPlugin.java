package de.swfdtf.core.api;

/**
 * Einstiegspunkt eines in einem eigenen {@link ModuleLayer} isolierten Plugins ({@code #2822}). Das Paket
 * {@code de.swfdtf.core.api} ist die einzige Engine-Oberfläche, die Plugins sehen.
 */
public interface IsolatedPlugin {

    /**
     * Startet das Plugin.
     *
     * @param context Host-Kontext mit Capability-geprüften Diensten
     */
    void start(PluginContext context);

    /**
     * Führt einen Plugin-Befehl aus und liefert dessen Ergebnis als Text.
     *
     * @param command Befehl (plugin-spezifisch)
     * @return Ergebnis
     */
    String invoke(String command);

    /**
     * Stoppt das Plugin; Standard: nichts zu tun.
     */
    default void stop() {
    }
}
