package de.swfdtf.liveops;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Sendet Telemetrie-Ereignisse ausschließlich über die Einwilligungs-Schranke ({@code #5836}, {@code #5838}).
 *
 * <p>Ohne aktive Zustimmung zur Kategorie {@link ConsentCategory#TELEMETRY} wird nichts übertragen. Ereignisse
 * werden über {@link TelemetrySchemaValidator#encode(TelemetryEvent)} validiert und als NDJSON (eine Zeile je
 * Ereignis) an {@link #EVENTS_PATH} gesendet.
 */
public final class TelemetryRecorder {

    /** Ingest-Pfad für Ereignisse (NDJSON, je Zeile ein Ereignis). */
    public static final String EVENTS_PATH = "/v1/events";

    private final ConsentGatedTransport transport;
    private final InstallationId installationId;

    /**
     * Erstellt den Recorder über einer einwilligungsgeschützten Übertragung.
     *
     * @param transport einwilligungsgeschützte Übertragung
     */
    public TelemetryRecorder(ConsentGatedTransport transport) {
        this(transport, null);
    }

    /**
     * Erstellt den Recorder mit optionaler pseudonymer Installations-ID im Umschlag ({@code #5829}).
     * Anonyme Ereignisse ({@link TelemetryEvents.ChoiceSelected}) tragen die ID nie.
     *
     * @param transport      einwilligungsgeschützte Übertragung
     * @param installationId pseudonyme Installations-ID oder {@code null}
     */
    public TelemetryRecorder(ConsentGatedTransport transport, InstallationId installationId) {
        this.transport = transport;
        this.installationId = installationId;
    }

    /**
     * Sendet ein einzelnes Ereignis.
     *
     * @param event Ereignis
     * @return {@code true}, wenn es übertragen wurde; {@code false} ohne Einwilligung
     * @throws IOException bei Transportfehlern
     */
    public boolean record(TelemetryEvent event) throws IOException {
        return recordBatch(List.of(event));
    }

    /**
     * Sendet mehrere Ereignisse in einer Anfrage.
     *
     * @param events Ereignisse
     * @return {@code true}, wenn die Anfrage übertragen wurde; {@code false} ohne Einwilligung
     * @throws IOException bei Transportfehlern
     */
    public boolean recordBatch(List<? extends TelemetryEvent> events) throws IOException {
        if (events.isEmpty()) {
            return false;
        }
        StringBuilder ndjson = new StringBuilder();
        for (TelemetryEvent event : events) {
            String line = new String(TelemetrySchemaValidator.encode(event), StandardCharsets.UTF_8);
            if (installationId != null && !(event instanceof TelemetryEvents.ChoiceSelected)
                    && line.endsWith("}")) {
                line = line.substring(0, line.length() - 1)
                        + ",\"installationId\":\"" + installationId.value() + "\"}";
            }
            ndjson.append(line).append('\n');
        }
        byte[] body = ndjson.toString().getBytes(StandardCharsets.UTF_8);
        return transport.exchange(new LiveOpsRequest(ConsentCategory.TELEMETRY, EVENTS_PATH, body)).isPresent();
    }
}
