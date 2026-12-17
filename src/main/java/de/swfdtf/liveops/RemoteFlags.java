package de.swfdtf.liveops;

import de.swfdtf.core.ScriptFlags;

/**
 * Verbindet {@link RemoteConfig} mit der vJava-Funktion {@code flag("name")} ({@code #5840}).
 *
 * <p>Der Wert kommt aus der Ferneinstellung, sonst aus dem eingebauten Standard der Konfiguration. Unbekannte
 * Namen sind ausgeschaltet. Die Quelle liest bei jedem Aufruf die aktuelle Konfiguration; ein neues Dokument wird
 * aber nur beim Laden der Konfiguration übernommen, also beim Start.
 */
public final class RemoteFlags {

    private RemoteFlags() {
    }

    /**
     * Erstellt die Flag-Quelle für eine Ferneinstellung.
     *
     * @param config geladene Konfiguration mit booleschen Standardwerten
     * @return Quelle für {@link ScriptFlags#install(ScriptFlags.Source)}
     */
    public static ScriptFlags.Source fromRemoteConfig(RemoteConfig config) {
        return name -> {
            try {
                return config.getBoolean(name);
            } catch (IllegalArgumentException unknownOrWrongType) {
                return false;
            }
        };
    }
}
