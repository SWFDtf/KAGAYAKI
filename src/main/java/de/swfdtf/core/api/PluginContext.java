package de.swfdtf.core.api;

import java.util.Set;

/**
 * Host-Kontext, den ein isoliertes Plugin beim Start erhält ({@code #2822}/{@code #2823}). Dienste werden
 * ausschließlich als Capability-geprüfte Proxys herausgegeben.
 */
public interface PluginContext {

    /**
     * Liefert die Kennung des Plugins laut Manifest.
     *
     * @return Plugin-Kennung
     */
    String pluginId();

    /**
     * Liefert die im Manifest gewährten Capabilities.
     *
     * @return unveränderliche Capability-Menge
     */
    Set<PluginCapability> grantedCapabilities();

    /**
     * Liefert einen Host-Dienst als Capability-Proxy.
     *
     * @param serviceType Dienst-Interface
     * @param <T>         Diensttyp
     * @return Proxy, der {@link RequiresCapability} bei jedem Aufruf prüft
     * @throws IllegalArgumentException wenn der Host keinen solchen Dienst anbietet
     */
    <T> T service(Class<T> serviceType);

    /**
     * Schreibt eine Diagnosemeldung in das Host-Log.
     *
     * @param message Meldung
     */
    void log(String message);
}
