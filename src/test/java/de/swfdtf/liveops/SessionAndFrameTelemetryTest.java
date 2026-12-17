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
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanzen {@code #5838} (Sitzungsdauer im Dashboard weicht weniger als 1 % von der Testmessung ab) und
 * {@code #5839} (übertragenes Frame-Zeit-Paket pro Szene ist kleiner als 1 KB).
 */
class SessionAndFrameTelemetryTest {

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
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private static void sleepMillis(long millis) throws InterruptedException {
        Thread.sleep(millis);
    }

    @Test
    void dashboardSessionDurationMatchesMeasuredActiveTimeWithinOnePercent()
            throws IOException, InterruptedException {
        SessionTimer timer = new SessionTimer(System::nanoTime);
        long measuredStart = System.nanoTime();
        timer.start();
        sleepMillis(1_200);
        long measuredPauseStart = System.nanoTime();
        timer.pause();
        sleepMillis(600);
        long measuredPauseEnd = System.nanoTime();
        TelemetryEvents.SessionPause pause = timer.resume();
        sleepMillis(800);
        TelemetryEvents.SessionEnd end = timer.end();
        long measuredEnd = System.nanoTime();

        assertTrue(recorder.recordBatch(List.of(
                new TelemetryEvents.SessionStart(TelemetryEvents.Platform.OTHER, 1, 0), pause, end)));

        double measuredActiveMillis = (measuredEnd - measuredStart - (measuredPauseEnd - measuredPauseStart))
                / 1e6;
        double shown = dashboard().getAsJsonObject("sessions").get("lastActiveMillis").getAsDouble();
        assertTrue(Math.abs(shown - measuredActiveMillis) < measuredActiveMillis * 0.01,
                "Dashboard " + shown + " ms, Testmessung " + measuredActiveMillis + " ms");
        double measuredPauseMillis = (measuredPauseEnd - measuredPauseStart) / 1e6;
        double shownPause = dashboard().getAsJsonObject("sessions").get("pauseMillisTotal").getAsDouble();
        assertTrue(Math.abs(shownPause - measuredPauseMillis) < measuredPauseMillis * 0.01 + 1,
                "Pause " + shownPause + " ms, Testmessung " + measuredPauseMillis + " ms");
    }

    @Test
    void sessionEventsAreIndependentOfTimeZoneAndCarryNoWallClock() {
        long[] ticks = {0L, 1_500_000_000L};
        TimeZone original = TimeZone.getDefault();
        String first;
        String second;
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Kiritimati"));
            first = encodedSessionEnd(ticks);
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"));
            second = encodedSessionEnd(ticks);
        } finally {
            TimeZone.setDefault(original);
        }
        assertEquals(first, second);
        assertTrue(first.contains("\"sessionMillis\":1500"), first);
        assertEquals(List.of("sessionMillis"), Arrays.stream(
                TelemetryEvents.SessionEnd.class.getRecordComponents()).map(RecordComponent::getName).toList());
    }

    private static String encodedSessionEnd(long[] ticks) {
        int[] index = {0};
        SessionTimer timer = new SessionTimer(() -> ticks[index[0]++ % ticks.length]);
        timer.start();
        return new String(TelemetrySchemaValidator.encode(timer.end()), StandardCharsets.UTF_8);
    }

    @Test
    void frameHistogramPacketPerSceneStaysBelowOneKilobyte() throws Exception {
        SceneFrameTimes frames = new SceneFrameTimes();
        for (int i = 0; i < 1_000; i++) {
            frames.record(3, 1 + (i * 37L) % 20_000);
        }
        byte[] thousand = frames.drainPacket(3).orElseThrow();

        for (int i = 0; i < 1_000_000; i++) {
            frames.record(3, 1 + (i * 37L) % 1_000_000);
        }
        byte[] million = frames.drainPacket(3).orElseThrow();

        assertTrue(thousand.length < 1024, "1k Samples: " + thousand.length + " Bytes");
        assertTrue(million.length < 1024, "1M Samples: " + million.length + " Bytes");

        assertTrue(gated.exchange(new LiveOpsRequest(ConsentCategory.TELEMETRY,
                IngestServer.HISTOGRAMS_PATH, million)).isPresent());
        assertEquals(1, dashboard().getAsJsonObject("frameHistograms").get("3").getAsInt());
    }

    @Test
    void histogramPacketCountsEveryFrameExactlyOnce() {
        FrameHistogram histogram = new FrameHistogram();
        for (int i = 0; i < 1_000; i++) {
            histogram.record(i);
        }
        assertEquals(1_000, histogram.samples());
        long sum = 0;
        for (int b = 0; b < FrameHistogram.BUCKETS; b++) {
            sum += histogram.count(b);
        }
        assertEquals(1_000, sum);
    }
}
