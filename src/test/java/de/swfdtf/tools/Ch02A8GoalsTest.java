package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests der Kapitel-2-Ziele des Pakets tools (Agent A8, siehe Methodennamen je Ziel). */
class Ch02A8GoalsTest {

    private static final double DELTA = 1e-9;

    /** #1338: nicht freigegebener Listener nach Szenenwechsel erzeugt eine Leak-Warnung mit Label. */
    @Test
    void goal1338UnreleasedListenerAfterSceneChangeReportsLeakWithLabel() {
        ResourceLeakDetector detector = new ResourceLeakDetector();
        ResourceLeakDetector.Handle texture = detector.acquire("texture", "hud_bar", "epilog");
        detector.acquire("listener", "epilog_1", "epilog");
        detector.release(texture);
        detector.release(texture);

        List<ResourceLeakDetector.Leak> leaks = detector.leaksAfterSceneChange("epilog");

        assertEquals(List.of(new ResourceLeakDetector.Leak("listener", "epilog_1", "epilog")), leaks);
        assertTrue(detector.leaksAfterSceneChange("intro").isEmpty());
    }

    /** #1340: Umbenennung einer Fraktion im Skript markiert veraltete Lore-Verweise sofort. */
    @Test
    void goal1340RenamingFactionInScriptMarksStaleLoreReferences() {
        LoreCrossReferenceIndex index = new LoreCrossReferenceIndex();
        index.putLoreDocument("bible/fraktionen.md", "# Fraktionen\nDie Rotmark kämpft.\nRotmarkers sind Söldner.\n");
        index.putScript("main.vjava", "label start:\n    say \"Die Rotmark naht\"\n");

        assertEquals(List.of("bible/fraktionen.md", "main.vjava"), index.referencingDocuments("Rotmark"));

        List<LoreCrossReferenceIndex.StaleReference> stale = index.renameInScripts("Rotmark", "Blutmark");

        assertEquals(List.of(new LoreCrossReferenceIndex.StaleReference(
                "bible/fraktionen.md", 2, "Die Rotmark kämpft.", "Rotmark")), stale);
        assertEquals(List.of("bible/fraktionen.md"), index.referencingDocuments("Rotmark"));
        assertEquals(List.of("main.vjava"), index.referencingDocuments("Blutmark"));
    }

    /** #1346: genutzte Assets ohne Lizenz werden gemeldet; CREDITS enthält alle genutzten Fremdassets. */
    @Test
    void goal1346ReleaseCheckFlagsUnlicensedAssetsAndCreditsListsAllForeignAssets() {
        AssetLicenseRegister register = new AssetLicenseRegister();
        register.register(new AssetLicenseRegister.Entry("art/hero.png", "SWFD", "CC0-1.0", "", false));
        register.register(new AssetLicenseRegister.Entry("bg/room.png", "Fremd", "", "https://example.invalid/r",
                true));
        register.register(new AssetLicenseRegister.Entry("sfx/bell.ogg", "Klangmeister", "CC-BY-4.0",
                "https://example.invalid/bell", true));
        register.markUsed("art/hero.png");
        register.markUsed("bg/room.png");
        register.markUsed("sfx/bell.ogg");
        register.markUsed("music/unknown.ogg");

        assertEquals(List.of("bg/room.png", "music/unknown.ogg"), register.releaseViolations());

        String credits = register.creditsText();
        assertTrue(credits.contains("bg/room.png"));
        assertTrue(credits.contains("sfx/bell.ogg"));
        assertTrue(credits.contains("Lizenz: CC-BY-4.0"));
        assertFalse(credits.contains("art/hero.png"));
    }

    /** #1351: das mobile-Profil lädt deterministisch die niedrige Textur-Variante ohne Dateikopie. */
    @Test
    void goal1351MobileProfileResolvesLowResolutionVariantDeterministically() {
        AssetVariantResolver resolver = new AssetVariantResolver();
        resolver.addRule(new AssetVariantResolver.Rule("bg/room.png", "mobile", "bg/room_low.png"));

        assertEquals("bg/room_low.png", resolver.resolve("mobile", "bg/room.png"));
        assertEquals("bg/room_low.png", resolver.resolve("mobile", "bg/room.png"));
        assertEquals("bg/room.png", resolver.resolve("4k", "bg/room.png"));
        assertEquals("bg/other.png", resolver.resolve("mobile", "bg/other.png"));
        assertThrows(IllegalArgumentException.class, () -> resolver.resolve("tv", "bg/room.png"));
    }

    /** #1356: Tageszeit-Bruch über eine Sprungkante ohne Übergangsszene wird gemeldet, Nachbarzeiten nicht. */
    @Test
    void goal1356DirectTimeJumpAcrossEdgeIsReportedAndAdjacentTimesAreNot() {
        Map<String, ContinuityChecker.SceneState> scenes = Map.of(
                "night", new ContinuityChecker.SceneState("night", ContinuityChecker.TimeOfDay.NIGHT, "coat"),
                "noon", new ContinuityChecker.SceneState("noon", ContinuityChecker.TimeOfDay.NOON, "coat"),
                "dawn", new ContinuityChecker.SceneState("dawn", ContinuityChecker.TimeOfDay.DAWN, "coat"));
        List<ContinuityChecker.Edge> edges = List.of(
                new ContinuityChecker.Edge("night", "noon", false),
                new ContinuityChecker.Edge("night", "dawn", false),
                new ContinuityChecker.Edge("night", "noon", true));

        List<ContinuityChecker.Violation> violations = ContinuityChecker.check(scenes, edges);

        assertEquals(1, violations.size());
        assertEquals("TIME_JUMP", violations.get(0).code());
        assertEquals("night", violations.get(0).from());
        assertEquals("noon", violations.get(0).to());
    }

    /** #1348: ein Frame-Spike wird exakt dem zeitgleichen Szenenwechsel zugeordnet, außerhalb des Fensters nicht. */
    @Test
    void goal1348FrameSpikeIsCorrelatedWithSimultaneousSceneChange() {
        List<TelemetryCorrelator.FrameSample> frames = List.of(
                new TelemetryCorrelator.FrameSample(1_000, 5.0),
                new TelemetryCorrelator.FrameSample(2_000, 40.0),
                new TelemetryCorrelator.FrameSample(10_000, 50.0));
        List<TelemetryCorrelator.Event> events = List.of(
                new TelemetryCorrelator.Event(2_000, "scene", "epilog"),
                new TelemetryCorrelator.Event(9_000, "asset-upload", "bg/room.png"));

        List<TelemetryCorrelator.Correlation> near = TelemetryCorrelator.correlate(frames, events, 16.0, 1_000);
        assertEquals(2, near.size());
        assertEquals(new TelemetryCorrelator.Event(2_000, "scene", "epilog"), near.get(0).cause());
        assertEquals(new TelemetryCorrelator.Event(9_000, "asset-upload", "bg/room.png"), near.get(1).cause());

        List<TelemetryCorrelator.Correlation> tight = TelemetryCorrelator.correlate(frames, events, 16.0, 500);
        assertNull(tight.get(1).cause());
    }

    /** #1358: ein 3-Sekunden-Intervall bei 60 FPS ergibt exakt 180 Frames mit festen Zeitpunkten. */
    @Test
    void goal1358ThreeSecondsAt60FpsYieldsExactly180Frames() {
        assertEquals(180, TimelineFrameSchedule.frameCount(0, 3_000_000, 60));
        assertEquals(16_666, TimelineFrameSchedule.frameTimeMicros(0, 1, 60));
        assertEquals("cutscene_00007.png", TimelineFrameSchedule.frameFileName("cutscene", 7, "png"));
        assertThrows(IllegalArgumentException.class, () -> TimelineFrameSchedule.frameCount(0, 1, 0));
    }

    /** #1343: die Absenkung folgt Attack, Hold und Release in dB exakt. */
    @Test
    void goal1343DuckCurveFollowsAttackHoldReleaseInDecibel() {
        DuckCurve curve = new DuckCurve(12.0, 100, 200, 300);

        assertEquals(0.0, curve.gainDbAt(-1), DELTA);
        assertEquals(-6.0, curve.gainDbAt(50), DELTA);
        assertEquals(-12.0, curve.gainDbAt(100), DELTA);
        assertEquals(-12.0, curve.gainDbAt(299), DELTA);
        assertEquals(-8.0, curve.gainDbAt(400), DELTA);
        assertEquals(0.0, curve.gainDbAt(600), DELTA);
    }

    /** #1365: MIDI-CC-Eingaben bewegen den Playhead; nur der neueste Wert bleibt erhalten, ohne Queue-Stau. */
    @Test
    void goal1365ControllerValuesMoveScrubbingWithoutQueueBacklog() {
        assertEquals(1.0, ScrubInputMapper.normalizeCc(127), DELTA);
        assertEquals(0.0, ScrubInputMapper.applyDeadZone(0.05, 0.1), DELTA);
        assertEquals(-0.5, ScrubInputMapper.applyDeadZone(-0.55, 0.1), 1e-2);
        assertEquals(2_000_000L, ScrubInputMapper.playheadMicros(0.5, 4_000_000L));
        assertThrows(IllegalArgumentException.class, () -> ScrubInputMapper.normalizeCc(128));

        ScrubInputMapper mapper = new ScrubInputMapper();
        for (int i = 0; i < 10_000; i++) {
            mapper.offer(i / 10_000.0);
        }
        mapper.offer(0.9);
        assertEquals(0.9, mapper.drain().orElseThrow(), DELTA);
        assertTrue(mapper.drain().isEmpty());
    }

    /** #1353: zweiter Autor sieht die Belegung sofort; die Meldung erreicht Beobachter unter 500 ms. */
    @Test
    void goal1353SecondAuthorSeesLabelClaimWithinHalfASecond() {
        LabelEditHints hints = new LabelEditHints();
        List<LabelEditHints.Hint> seen = new ArrayList<>();
        hints.subscribe(seen::add);

        long start = System.nanoTime();
        assertTrue(hints.claim("epilog_1", "A").isEmpty());
        assertEquals("A", hints.claim("epilog_1", "B").orElseThrow());
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000L;

        assertTrue(elapsedMillis < 500);
        assertEquals(2, seen.size());
        assertEquals("A", hints.holder("epilog_1").orElseThrow());
        hints.release("epilog_1", "A");
        assertTrue(hints.holder("epilog_1").isEmpty());
        assertEquals(new LabelEditHints.Hint("epilog_1", "A", false), seen.get(seen.size() - 1));
    }

    /** #1364: Fountain-Export wird topologisch geordnet geschrieben und vom Importer wieder vollständig gelesen. */
    @Test
    void goal1364FountainExportParsesBackWithAllScenesInTopologicalOrder() {
        List<FountainExporter.ScriptScene> scenes = List.of(
                new FountainExporter.ScriptScene("end", "EXT. HOF - TAG",
                        List.of(new FountainExporter.Line(null, "Regen fällt.")), List.of()),
                new FountainExporter.ScriptScene("start", "INT. KÜCHE - TAG",
                        List.of(new FountainExporter.Line("Anna", "Hallo"),
                                new FountainExporter.Line(null, "Stille.")), List.of("mid")),
                new FountainExporter.ScriptScene("mid", "INT. FLUR - NACHT",
                        List.of(new FountainExporter.Line("Bob", "Gehen wir?")), List.of("end")));

        assertEquals(List.of("start", "mid", "end"), FountainExporter.topologicalOrder(scenes));

        String fountain = FountainExporter.export(scenes);
        FountainImporter.Result parsed = assertDoesNotThrow(() -> FountainImporter.importScript(fountain));

        assertEquals(List.of("INT. KÜCHE - TAG", "INT. FLUR - NACHT", "EXT. HOF - TAG"),
                List.copyOf(parsed.scenes().values()));
        assertEquals(2, parsed.dialogues());
    }

    /** #1360: ungebremster jump-Zyklus erzeugt INFINITE_SCRIPT_LOOP; Wartepunkt oder Ausstieg hebt ihn auf. */
    @Test
    void goal1360UnguardedJumpCycleReportsInfiniteScriptLoop() {
        List<InfiniteScriptLoopDetector.Finding> unguarded = InfiniteScriptLoopDetector.analyze(List.of(
                new InfiniteScriptLoopDetector.LabelBlock("loop_start", List.of("loop_start"), false)));
        assertEquals(1, unguarded.size());
        assertEquals("INFINITE_SCRIPT_LOOP", unguarded.get(0).code());
        assertEquals(Set.of("loop_start"), unguarded.get(0).labels());

        assertTrue(InfiniteScriptLoopDetector.analyze(List.of(
                new InfiniteScriptLoopDetector.LabelBlock("a", List.of("b"), false),
                new InfiniteScriptLoopDetector.LabelBlock("b", List.of("a"), true))).isEmpty());
        assertTrue(InfiniteScriptLoopDetector.analyze(List.of(
                new InfiniteScriptLoopDetector.LabelBlock("x", List.of("y"), false),
                new InfiniteScriptLoopDetector.LabelBlock("y", List.of("x", "end"), false),
                new InfiniteScriptLoopDetector.LabelBlock("end", List.of(), false))).isEmpty());
    }
}
