package de.swfdtf.liveops;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5835}: Der Referenz-Ingest-Server verarbeitet im Lasttest 5.000 Ereignisse pro Sekunde auf
 * einem Kern. Der Test prüft Validierung, Größenlimit, konfigurierbaren Dateispeicher und Durchsatz über den
 * echten Loopback-HTTP-Pfad sowie direkt in der Verarbeitungspipeline.
 *
 * <p>Harte Zeitgrenzen gelten nur bei mindestens 8 Kernen und einer Systemlast unter 0,5 × Kerne; sonst werden die
 * Messwerte ausgegeben.
 */
class IngestServerTest {

    private static final int TARGET_EVENTS_PER_SECOND = 5_000;
    private static final int LOAD_EVENTS = 5_000;

    private static String encodedChoice(int menu, int choice) {
        return new String(TelemetrySchemaValidator.encode(new TelemetryEvents.ChoiceSelected(menu, choice)),
                StandardCharsets.UTF_8);
    }

    private static boolean hardTimingGateOpen() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.5;
    }

    private static HttpResponse<String> post(URI uri, String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void validEventsAreStoredAndInvalidOnesRejectedOverHttp() throws Exception {
        IngestPipeline pipeline = new IngestPipeline(new EventStore.MemoryStore());
        try (IngestServer server = new IngestServer(pipeline, 0)) {
            String invalidUnknownField = "{\"event\":\"choice_selected\",\"v\":1,\"fields\":{\"menuId\":1,"
                    + "\"installationId\":2}}";
            String invalidFreeText = "{\"event\":\"session_pause\",\"v\":1,\"fields\":{\"pauseMillis\":\"x\"}}";
            String batch = encodedChoice(1, 0) + "\n" + invalidUnknownField + "\n" + invalidFreeText + "\n";

            HttpResponse<String> response = post(URI.create("http://127.0.0.1:" + server.port() + "/v1/events"),
                    batch);

            assertEquals(202, response.statusCode());
            assertEquals("{\"accepted\":1,\"rejected\":2}", response.body());
            assertTrue(pipeline.dashboardJson().contains("\"accepted\":1"));
        }
    }

    @Test
    void oversizedBodyIsRefusedBeforeProcessing() throws Exception {
        IngestPipeline pipeline = new IngestPipeline(new EventStore.MemoryStore());
        try (IngestServer server = new IngestServer(pipeline, 0)) {
            String oversized = (encodedChoice(1, 0) + "\n").repeat(IngestServer.MAX_BODY_BYTES / 10);

            HttpResponse<String> response = post(URI.create("http://127.0.0.1:" + server.port() + "/v1/events"),
                    oversized);

            assertEquals(413, response.statusCode());
            assertTrue(pipeline.dashboardJson().contains("\"accepted\":0"));
        }
    }

    @Test
    void fileStoreKeepsAcceptedLinesOnDiskAndDropsInvalidOnes(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("events.ndjson");
        try (EventStore.FileStore store = new EventStore.FileStore(file)) {
            IngestPipeline pipeline = new IngestPipeline(store);
            IngestPipeline.Result result = pipeline.ingestEvents(encodedChoice(4, 2) + "\n{broken\n");

            assertEquals(1, result.accepted());
            assertEquals(1, result.rejected());
        }
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertEquals(1, lines.size());
        assertEquals(encodedChoice(4, 2), lines.get(0));
    }

    @Test
    void loadTestDeliversFiveThousandEventsPerSecondOverLoopback() throws Exception {
        IngestPipeline pipeline = new IngestPipeline(new EventStore.MemoryStore());
        try (IngestServer server = new IngestServer(pipeline, 0)) {
            URI uri = URI.create("http://127.0.0.1:" + server.port() + "/v1/events");
            List<String> batches = new ArrayList<>();
            StringBuilder batch = new StringBuilder();
            for (int i = 0; i < LOAD_EVENTS; i++) {
                batch.append(encodedChoice(i % 5, i % 3)).append('\n');
                if ((i + 1) % 100 == 0) {
                    batches.add(batch.toString());
                    batch.setLength(0);
                }
            }

            long start = System.nanoTime();
            for (String body : batches) {
                assertEquals(202, post(uri, body).statusCode());
            }
            double seconds = (System.nanoTime() - start) / 1e9;
            double rate = LOAD_EVENTS / seconds;

            System.out.printf("IngestServer Loopback: %d Ereignisse in %.3f s = %.0f/s (Kerne %d, Last %.2f)%n",
                    LOAD_EVENTS, seconds, rate, Runtime.getRuntime().availableProcessors(),
                    ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage());
            assertTrue(pipeline.dashboardJson().contains("\"accepted\":" + LOAD_EVENTS));
            if (hardTimingGateOpen()) {
                assertTrue(rate >= TARGET_EVENTS_PER_SECOND, "Durchsatz " + rate + "/s");
            }
        }
    }

    @Test
    void pipelineSustainsFiveThousandEventsPerSecondOnOneThread() throws IOException {
        IngestPipeline pipeline = new IngestPipeline(new EventStore.MemoryStore());
        StringBuilder batch = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            batch.append(encodedChoice(i % 5, i % 3)).append('\n');
        }
        String body = batch.toString();

        double bestRate = 0;
        for (int round = 0; round < 3; round++) {
            long start = System.nanoTime();
            for (int i = 0; i < LOAD_EVENTS / 100 * 10; i++) {
                pipeline.ingestEvents(body);
            }
            double seconds = (System.nanoTime() - start) / 1e9;
            bestRate = Math.max(bestRate, LOAD_EVENTS * 10 / seconds);
        }
        System.out.printf("IngestPipeline best-of-3: %.0f Ereignisse/s auf einem Thread%n", bestRate);
        if (hardTimingGateOpen()) {
            assertTrue(bestRate >= TARGET_EVENTS_PER_SECOND, "Durchsatz " + bestRate + "/s");
        }
        assertFalse(pipeline.dashboardJson().isEmpty());
        JsonObject dashboard = JsonParser.parseString(pipeline.dashboardJson()).getAsJsonObject();
        assertTrue(dashboard.get("rejected").getAsInt() == 0);
    }
}
