package de.swfdtf.liveops;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanzen {@code #5836} (Kapitelfortschritt: drei Kapitel erzeugen genau sechs Ereignisse) und {@code #5837}
 * (Auswahlstatistik: Dashboard zeigt die Prozentverteilung je Option).
 */
class ProgressAndChoiceStatsTest {

    private IngestPipeline pipeline;
    private IngestServer server;
    private ConsentManager consent;
    private ConsentGatedTransport gated;
    private TelemetryRecorder recorder;

    @BeforeEach
    void setUp() throws IOException {
        pipeline = new IngestPipeline(new EventStore.MemoryStore());
        server = new IngestServer(pipeline, 0);
        consent = new ConsentManager(1);
        consent.grant(ConsentCategory.TELEMETRY, 1_000L);
        gated = new ConsentGatedTransport(consent, new HttpLiveOpsTransport(
                URI.create("http://127.0.0.1:" + server.port() + "/"), Duration.ofSeconds(5)));
        recorder = new TelemetryRecorder(gated);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private JsonObject dashboard() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.port()
                + IngestServer.DASHBOARD_PATH)).timeout(Duration.ofSeconds(10)).GET().build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request,
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    @Test
    void threeChaptersProduceExactlySixProgressEvents() throws IOException, InterruptedException {
        for (int chapter = 0; chapter < 3; chapter++) {
            assertTrue(recorder.record(new TelemetryEvents.ChapterProgress(chapter,
                    TelemetryEvents.ChapterStep.START)));
            assertTrue(recorder.record(new TelemetryEvents.ChapterProgress(chapter,
                    TelemetryEvents.ChapterStep.COMPLETE)));
        }

        JsonObject dashboard = dashboard();
        assertEquals(6, dashboard.get("accepted").getAsInt());
        assertEquals(0, dashboard.get("rejected").getAsInt());
        JsonObject chapters = dashboard.getAsJsonObject("chapters");
        assertEquals(3, chapters.size());
        for (int chapter = 0; chapter < 3; chapter++) {
            JsonObject steps = chapters.getAsJsonObject(String.valueOf(chapter));
            assertEquals(1, steps.get("START").getAsInt());
            assertEquals(1, steps.get("COMPLETE").getAsInt());
        }
    }

    @Test
    void progressIsNotRecordedWithoutConsent() throws IOException, InterruptedException {
        ConsentManager denied = new ConsentManager(1);
        ConsentGatedTransport blocked = new ConsentGatedTransport(denied, new HttpLiveOpsTransport(
                URI.create("http://127.0.0.1:" + server.port() + "/"), Duration.ofSeconds(5)));
        TelemetryRecorder withoutConsent = new TelemetryRecorder(blocked);

        for (int chapter = 0; chapter < 3; chapter++) {
            assertFalse(withoutConsent.record(new TelemetryEvents.ChapterProgress(chapter,
                    TelemetryEvents.ChapterStep.START)));
        }

        assertEquals(3, blocked.blockedRequests());
        assertEquals(0, dashboard().get("accepted").getAsInt());
    }

    @Test
    void choiceDashboardShowsPercentagePerOption() throws IOException, InterruptedException {
        // Testmenü 7: Option 0 zweimal, Option 1 und 2 je einmal → 50 % / 25 % / 25 %
        recorder.recordBatch(List.of(
                new TelemetryEvents.ChoiceSelected(7, 0),
                new TelemetryEvents.ChoiceSelected(7, 0),
                new TelemetryEvents.ChoiceSelected(7, 1),
                new TelemetryEvents.ChoiceSelected(7, 2)));

        JsonObject options = dashboard().getAsJsonObject("choices").getAsJsonObject("7")
                .getAsJsonObject("options");
        assertEquals(50.0, options.getAsJsonObject("0").get("percent").getAsDouble(), 0.0);
        assertEquals(25.0, options.getAsJsonObject("1").get("percent").getAsDouble(), 0.0);
        assertEquals(25.0, options.getAsJsonObject("2").get("percent").getAsDouble(), 0.0);
        assertEquals(2, options.getAsJsonObject("0").get("count").getAsInt());
    }

    @Test
    void choiceEventCarriesOnlyMenuAndOptionWithoutIdentity() {
        List<String> fields = Arrays.stream(TelemetryEvents.ChoiceSelected.class.getRecordComponents())
                .map(RecordComponent::getName).toList();
        assertEquals(List.of("menuId", "choiceIndex"), fields);
    }
}
