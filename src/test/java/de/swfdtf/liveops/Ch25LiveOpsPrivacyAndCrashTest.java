package de.swfdtf.liveops;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.EngineVersion;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Akzeptanztests für Kapitel 25 (Live-Ops, Datenschutz, Absturzberichte, Kapitelfortschritt, Datenminimierung):
 * {@code #5829}, {@code #5830}, {@code #5836}, {@code #5853}, {@code #5854}, {@code #5856}.
 */
class Ch25LiveOpsPrivacyAndCrashTest {

    @TempDir
    Path tmp;

    /**
     * Akzeptanz {@code #5829}: Auskunft (Art. 15) und Löschanfrage (Art. 17) über die Ingest-API entfernen alle
     * Ereignisse der ID serverseitig innerhalb des Testlaufs (im Speicher wie im Dateispeicher), auch nach Widerruf
     * der Telemetrie-Einwilligung.
     */
    @Test
    void privacyExportAndDeletionRemovesAllEventsOfInstallationIdServerSide() throws Exception {
        Path storeFile = tmp.resolve("ingest.ndjson");
        try (EventStore.FileStore store = new EventStore.FileStore(storeFile);
             IngestServer server = new IngestServer(new IngestPipeline(store), 0)) {
            URI base = URI.create("http://127.0.0.1:" + server.port() + "/");
            HttpLiveOpsTransport http = new HttpLiveOpsTransport(base, Duration.ofSeconds(5));

            InstallationId idA = InstallationId.loadOrCreate(tmp.resolve("id-a.txt"));
            InstallationId idB = InstallationId.loadOrCreate(tmp.resolve("id-b.txt"));

            ConsentManager consent = new ConsentManager(1);
            consent.grant(ConsentCategory.TELEMETRY, 1000L);
            ConsentGatedTransport gate = new ConsentGatedTransport(consent, http);

            TelemetryRecorder recorderA = new TelemetryRecorder(gate, idA);
            TelemetryRecorder recorderB = new TelemetryRecorder(gate, idB);

            assertTrue(recorderA.record(new TelemetryEvents.SessionStart(TelemetryEvents.Platform.LINUX, 1, 5)));
            assertTrue(recorderA.record(new TelemetryEvents.SessionEnd(42_000L)));
            assertTrue(recorderB.record(new TelemetryEvents.SessionStart(TelemetryEvents.Platform.MACOS, 1, 5)));

            assertEquals(2, store.findByInstallationId(idA.value()).size());
            assertEquals(1, store.findByInstallationId(idB.value()).size());

            // Nach Widerruf bleiben Auskunft und Löschung als Betroffenenrechte weiterhin nutzbar.
            consent.revoke(ConsentCategory.TELEMETRY);
            PrivacyRequests requestsA = new PrivacyRequests(http, idA);

            JsonObject exported = JsonParser.parseString(
                    new String(requestsA.requestExport(), StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(idA.value(), exported.get("installationId").getAsString());
            assertEquals(2, exported.get("count").getAsInt());
            assertEquals(2, exported.getAsJsonArray("events").size());

            JsonObject deleted = JsonParser.parseString(
                    new String(requestsA.requestDeletion(), StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(idA.value(), deleted.get("installationId").getAsString());
            assertEquals(2L, deleted.get("deleted").getAsLong());

            assertTrue(store.findByInstallationId(idA.value()).isEmpty(),
                    "alle Ereignisse der ID müssen serverseitig entfernt sein");
            assertEquals(1, store.findByInstallationId(idB.value()).size(),
                    "fremde Installations-IDs bleiben unberührt");

            JsonObject exportedAfter = JsonParser.parseString(
                    new String(requestsA.requestExport(), StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals(0, exportedAfter.get("count").getAsInt());
        }
    }

    /**
     * Akzeptanz {@code #5830}: Absturz in einem Skript zeigt im Bericht {@code ch02.vjava:118} als oberste Skriptzeile,
     * samt Java-Stacktrace, Engine-Version, Plattform und den letzten 200 bereinigten Logzeilen.
     */
    @Test
    void crashReportCapturesTopScriptLineCh02Line118AndCleanedLogTail() throws Exception {
        Path projectDir = Files.createDirectories(tmp.resolve("crash-project"));
        StringBuilder script = new StringBuilder();
        script.append("label start:\n");
        script.append("    call chapter2_scene\n");
        script.append("    return\n");
        for (int line = 4; line <= 116; line++) {
            script.append("# Füllzeile ").append(line).append('\n');
        }
        script.append("label chapter2_scene:\n");
        script.append("    jump nicht_vorhanden\n");
        Path scriptFile = projectDir.resolve("ch02.vjava");
        Files.writeString(scriptFile, script.toString(), StandardCharsets.UTF_8);
        assertEquals("    jump nicht_vorhanden", Files.readAllLines(scriptFile, StandardCharsets.UTF_8).get(117));

        VJavaAst.ProjectAst ast = ProjectScanner.scan(projectDir);
        EngineAPI api = new EngineAPI(EngineConfig.defaults());
        EngineLogger logger = api.getLogger();
        String home = System.getProperty("user.home", "");
        for (int i = 1; i <= 250; i++) {
            logger.info("Test", "\u001B[31mZeile " + i + " " + home + "/geheim\u0007");
        }

        ScriptRuntime runtime = new ScriptRuntime(ast, api);
        try (CrashReporter reporter = new CrashReporter(tmp.resolve("crashes"))) {
            reporter.attachLogger(logger);
            reporter.attachScriptRuntime(runtime);

            IllegalArgumentException crash = assertThrows(IllegalArgumentException.class, runtime::start);
            CrashReport report = reporter.reportFor(Thread.currentThread(), crash);

            assertTrue(report.isComplete());
            assertEquals(EngineVersion.VERSION, report.engineVersion());
            assertFalse(report.osName().isBlank());
            assertFalse(report.osArch().isBlank());
            assertTrue(report.stackTrace().contains("IllegalArgumentException"));

            assertFalse(report.scriptStack().isEmpty());
            assertTrue(report.scriptStack().get(0).startsWith("ch02.vjava:118"),
                    "oberste Skriptzeile erwartet ch02.vjava:118, war: " + report.scriptStack());
            assertEquals(2, report.scriptStack().size(), "Aufrufer-Frame muss erhalten bleiben");
            assertTrue(report.scriptStack().get(1).startsWith("ch02.vjava:2"),
                    "Aufrufer-Frame erwartet ch02.vjava:2, war: " + report.scriptStack());

            assertEquals(CrashReporter.LOG_TAIL_LINES, report.logTail().size());
            assertTrue(report.logTail().get(0).contains("Zeile 51"));
            assertTrue(report.logTail().get(199).contains("Zeile 250"));
            for (String logLine : report.logTail()) {
                assertFalse(logLine.contains("\u001B"), "ANSI-Sequenzen müssen bereinigt sein");
                assertFalse(logLine.contains("\u0007"), "Steuerzeichen müssen bereinigt sein");
                if (!home.isEmpty()) {
                    assertFalse(logLine.contains(home), "Benutzerverzeichnis muss bereinigt sein");
                }
            }
        }
    }

    /**
     * Akzeptanz {@code #5836}: Testlauf durch drei Kapitel erzeugt genau sechs Fortschrittsereignisse (Start und
     * Abschluss je Kapitel), Endungen melden {@code ENDING}, ohne Einwilligung verlässt nichts das Gerät.
     */
    @Test
    void threeChapterPlaythroughEmitsExactlySixProgressEvents() throws Exception {
        Path projectDir = Files.createDirectories(tmp.resolve("chapters-project"));
        Files.writeString(projectDir.resolve("main.vjava"), """
                label ch01:
                    "Kapitel 1"
                    jump ch02
                label ch02:
                    "Kapitel 2"
                    jump ch03
                label ch03:
                    "Kapitel 3"
                    return
                """, StandardCharsets.UTF_8);

        VJavaAst.ProjectAst ast = ProjectScanner.scan(projectDir);
        EventStore.MemoryStore store = new EventStore.MemoryStore();
        IngestPipeline pipeline = new IngestPipeline(store);
        ConsentManager consent = new ConsentManager(1);
        consent.grant(ConsentCategory.TELEMETRY, 5000L);
        ConsentGatedTransport gate = new ConsentGatedTransport(consent, request -> {
            pipeline.ingestEvents(new String(request.body(), StandardCharsets.UTF_8));
            return new byte[0];
        });
        TelemetryRecorder recorder = new TelemetryRecorder(gate);

        ScriptRuntime runtime = new ScriptRuntime(ast);
        ChapterProgressTracker tracker = new ChapterProgressTracker(
                recorder,
                Map.of("ch01", 1, "ch02", 2, "ch03", 3),
                Set.of()
        ).attach(runtime);

        runtime.start("ch01");
        while (runtime.getStatus() != ScriptRuntime.Status.ENDED) {
            runtime.advance();
        }

        assertEquals(6, tracker.emittedCount());
        assertEquals(6, store.count());
        List<String> expected = List.of("1:START", "1:COMPLETE", "2:START", "2:COMPLETE", "3:START", "3:COMPLETE");
        List<String> actual = new ArrayList<>();
        for (String line : store.lines()) {
            JsonObject fields = JsonParser.parseString(line).getAsJsonObject().getAsJsonObject("fields");
            actual.add(fields.get("chapterIndex").getAsInt() + ":" + fields.get("step").getAsString());
        }
        assertEquals(expected, actual);

        // Endung erzeugt zusätzlich ENDING; ohne Einwilligung wird nichts gesendet.
        tracker.onLabelEntered("ending_true");
        assertEquals(7, tracker.emittedCount());
        assertTrue(store.lines().get(6).contains("\"ENDING\""));

        consent.revoke(ConsentCategory.TELEMETRY);
        tracker.onLabelEntered("ch01");
        assertEquals(7, tracker.emittedCount(), "ohne Einwilligung dürfen keine Ereignisse gesendet werden");
    }

    /**
     * Akzeptanz {@code #5853}: Einwilligungsprotokoll speichert lokal Zeitpunkt, Kategorie und Datenschutztext-Version;
     * eine neue Datenschutztextversion fordert erneut zur Zustimmung auf.
     */
    @Test
    void consentAuditLogPersistsPolicyTextVersionAndPromptsReconsentOnVersionChange() throws Exception {
        Path logFile = tmp.resolve("consent-audit.log");
        ConsentManager consent = new ConsentManager(1);
        ConsentAuditLog log = new ConsentAuditLog();
        log.attachTo(consent, "2026-01-v1", () -> 1_700_000_000_000L, logFile);

        assertTrue(log.requiresReconsent("2026-01-v1"), "ohne Entscheidung muss Zustimmung angefordert werden");
        consent.grant(ConsentCategory.TELEMETRY, 1_700_000_000_000L);

        ConsentAuditLog reloaded = ConsentAuditLog.load(logFile);
        assertEquals(1, reloaded.entries().size());
        ConsentAuditLog.Entry entry = reloaded.entries().get(0);
        assertEquals(1_700_000_000_000L, entry.timestampMillis());
        assertEquals(ConsentCategory.TELEMETRY, entry.category());
        assertTrue(entry.granted());
        assertEquals("2026-01-v1", entry.policyTextVersion());

        assertFalse(reloaded.requiresReconsent("2026-01-v1"));
        assertFalse(reloaded.requiresReconsent(ConsentCategory.TELEMETRY, "2026-01-v1"));
        assertTrue(reloaded.requiresReconsent("2026-06-v2"),
                "neue Datenschutztextversion muss erneut zur Zustimmung auffordern");
        assertTrue(reloaded.requiresReconsent(ConsentCategory.TELEMETRY, "2026-06-v2"));
    }

    /**
     * Akzeptanz {@code #5854}: Angabe „15 Jahre“ aktiviert das Jugendschutzprofil und deaktiviert alle optionalen
     * Datenübertragungen sowie Community-Funktionen.
     */
    @Test
    void ageFifteenActivatesMinorProtectionAndBlocksAllOptionalTransmissions() throws Exception {
        LiveOpsTransport network = mock(LiveOpsTransport.class);
        when(network.exchange(any())).thenReturn(new byte[] {1});

        ConsentManager consent = new ConsentManager(1);
        consent.grant(ConsentCategory.TELEMETRY, 100L);
        consent.grant(ConsentCategory.CRASH_REPORTS, 100L);
        consent.grant(ConsentCategory.ANNOUNCEMENTS, 100L);
        ConsentGatedTransport gate = new ConsentGatedTransport(consent, network);

        AgeGateProfile profile = new AgeGateProfile(16);
        profile.enforceOn(consent);
        profile.submitAge(15);

        assertTrue(profile.isAgeVerified());
        assertTrue(profile.isMinorProtected());
        assertFalse(profile.isOptionalDataAllowed());
        for (AgeGateProfile.CommunityFeature feature : AgeGateProfile.CommunityFeature.values()) {
            assertFalse(profile.isFeatureAllowed(feature), "Community-Funktion muss gesperrt sein: " + feature);
        }
        for (ConsentCategory category : ConsentCategory.values()) {
            assertFalse(consent.isGranted(category));
            // Auch nachträglicher Freigabeversuch bleibt im Jugendschutzprofil wirkungslos.
            consent.grant(category, 200L);
            assertFalse(consent.isGranted(category));
            assertTrue(gate.exchange(new LiveOpsRequest(category, "test", new byte[] {1})).isEmpty());
        }
        verifyNoInteractions(network);

        Path saved = tmp.resolve("age-gate.properties");
        profile.save(saved);
        assertFalse(Files.readString(saved, StandardCharsets.UTF_8).contains("15"),
                "genaues Alter wird nicht gespeichert");
        AgeGateProfile reloaded = AgeGateProfile.load(saved, 16);
        assertTrue(reloaded.isMinorProtected());

        AgeGateProfile adult = new AgeGateProfile(16);
        adult.submitAge(18);
        assertFalse(adult.isMinorProtected());
        assertTrue(adult.isOptionalDataAllowed());
        assertTrue(adult.isFeatureAllowed(AgeGateProfile.CommunityFeature.MODS));
    }

    /**
     * Akzeptanz {@code #5856}: Clientseitige Datenminimierung aggregiert Messwerte lokal zu Zählern und Histogrammen;
     * übertragene Daten enthalten keine Einzelereignisse mit Zeitstempeln unter Minutenauflösung.
     */
    @Test
    void clientMetricsAggregatorTransmitsOnlyMinuteBucketsWithoutSubMinuteTimestamps() throws Exception {
        ClientMetricsAggregator aggregator = new ClientMetricsAggregator();
        long baseMinute = 1_700_000_040_000L; // exaktes Vielfaches von 60.000 ms
        assertEquals(0L, baseMinute % ClientMetricsAggregator.BUCKET_MILLIS);

        List<Long> rawTimestamps = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            long ts = baseMinute + 123L + (i * 197L);
            rawTimestamps.add(ts);
            aggregator.recordCounter("scene_loads", 1L, ts);
            aggregator.recordHistogramSample("scene_load_micros", 1_000L + (i * 50L), ts);
        }
        long nextMinute = baseMinute + ClientMetricsAggregator.BUCKET_MILLIS;
        for (int i = 0; i < 200; i++) {
            long ts = nextMinute + 456L + (i * 251L);
            rawTimestamps.add(ts);
            aggregator.recordCounter("scene_loads", 1L, ts);
            aggregator.recordHistogramSample("scene_load_micros", 2_000L + (i * 40L), ts);
        }

        assertEquals(2, aggregator.pendingBucketCount());
        assertEquals(1_000L, aggregator.pendingSampleCount());

        ConsentManager consent = new ConsentManager(1);
        AtomicInteger calls = new AtomicInteger();
        List<String> payloads = new ArrayList<>();
        ConsentGatedTransport gate = new ConsentGatedTransport(consent, request -> {
            calls.incrementAndGet();
            payloads.add(new String(request.body(), StandardCharsets.UTF_8));
            return new byte[0];
        });

        assertFalse(aggregator.flush(gate), "ohne Einwilligung wird nichts übertragen");
        assertEquals(0, calls.get());
        assertEquals(2, aggregator.pendingBucketCount());

        consent.grant(ConsentCategory.TELEMETRY, baseMinute);
        assertTrue(aggregator.flush(gate));
        assertEquals(1, calls.get());
        assertEquals(0, aggregator.pendingBucketCount());

        String wire = payloads.get(0);
        for (long rawTs : rawTimestamps) {
            assertFalse(wire.contains(Long.toString(rawTs)),
                    "Sub-Minuten-Zeitstempel darf nicht übertragen werden: " + rawTs);
        }

        JsonObject root = JsonParser.parseString(wire).getAsJsonObject();
        assertEquals(ClientMetricsAggregator.BUCKET_MILLIS, root.get("resolutionMillis").getAsLong());
        JsonArray buckets = root.getAsJsonArray("buckets");
        assertEquals(2, buckets.size(), "500 Messpaare müssen auf 2 Minutenfenster verdichtet sein");
        long totalCounter = 0L;
        long totalHistogramSamples = 0L;
        for (JsonElement element : buckets) {
            JsonObject b = element.getAsJsonObject();
            long minuteTs = b.get("minuteMillis").getAsLong();
            assertEquals(0L, minuteTs % ClientMetricsAggregator.BUCKET_MILLIS,
                    "jeder übertragene Zeitstempel muss volle Minutenauflösung haben");
            totalCounter += b.getAsJsonObject("counters").get("scene_loads").getAsLong();
            totalHistogramSamples += b.getAsJsonObject("histograms")
                    .getAsJsonObject("scene_load_micros").get("samples").getAsLong();
        }
        assertEquals(500L, totalCounter);
        assertEquals(500L, totalHistogramSamples);
    }
}
