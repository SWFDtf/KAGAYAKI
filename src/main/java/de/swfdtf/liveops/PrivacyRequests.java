package de.swfdtf.liveops;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Datenschutzanfragen aus dem Spiel über die Ingest-API ({@code #5829}): Auskunft nach Art. 15 DSGVO (Export der zur
 * Installations-ID gespeicherten Daten) und Löschung nach Art. 17 DSGVO (Entfernen aller Ereignisse dieser ID
 * serverseitig).
 *
 * <p>Beide Anfragen gehen <b>ohne</b> Telemetrie-Einwilligung direkt über den {@link LiveOpsTransport}: Auskunft und
 * Löschung sind Betroffenenrechte und müssen gerade nach einem Widerruf erreichbar bleiben. Sie werden nur auf
 * ausdrücklichen Aufruf gesendet, nutzen ausschließlich die beiden festen Endpunkte und übertragen nur die eigene,
 * aktuelle Installations-ID. Nach {@link InstallationId#reset()} sind Daten der alten ID hierüber nicht mehr
 * erreichbar. Der echte Server muss Löschungen auf genau diese ID begrenzen.
 */
public final class PrivacyRequests {

    /** Relativer Endpunkt für den Datenexport (Art. 15). */
    public static final String EXPORT_PATH = "privacy/export";

    /** Relativer Endpunkt für die Löschanfrage (Art. 17). */
    public static final String DELETION_PATH = "privacy/delete";

    private final LiveOpsTransport transport;
    private final InstallationId installation;

    /**
     * Erzeugt die Anfragen für eine Installation.
     *
     * @param transport Transport zur Ingest-API (bewusst ohne Einwilligungs-Schranke)
     * @param installation Installations-ID, auf die sich die Anfragen beziehen
     */
    public PrivacyRequests(LiveOpsTransport transport, InstallationId installation) {
        this.transport = Objects.requireNonNull(transport, "transport");
        this.installation = Objects.requireNonNull(installation, "installation");
    }

    /**
     * Fordert alle gespeicherten Daten der aktuellen Installations-ID an (Art. 15 DSGVO).
     *
     * @return Antwort des Servers mit den Daten
     * @throws IOException bei Netzwerkfehlern
     */
    public byte[] requestExport() throws IOException {
        return transport.exchange(new LiveOpsRequest(ConsentCategory.TELEMETRY, EXPORT_PATH, body()));
    }

    /**
     * Bittet den Server, alle Ereignisse der aktuellen Installations-ID zu löschen (Art. 17 DSGVO).
     *
     * @return Bestätigung des Servers
     * @throws IOException bei Netzwerkfehlern
     */
    public byte[] requestDeletion() throws IOException {
        return transport.exchange(new LiveOpsRequest(ConsentCategory.TELEMETRY, DELETION_PATH, body()));
    }

    private byte[] body() {
        return ("{\"installationId\":\"" + installation.value() + "\"}").getBytes(StandardCharsets.UTF_8);
    }
}
