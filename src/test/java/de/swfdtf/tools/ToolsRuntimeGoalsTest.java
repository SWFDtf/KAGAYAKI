package de.swfdtf.tools;

import de.swfdtf.audio.AudioGraphCompiler;
import de.swfdtf.audio.AudioRenderThread;
import de.swfdtf.audio.CompiledAudioGraph;
import de.swfdtf.audio.DspNodes;
import de.swfdtf.audio.LipSyncAnalyzer;
import de.swfdtf.audio.SpscParameterRing;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineLogger;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 2: Laufzeit-Werkzeuge (#1286, #1288, #1296, #1297, #1305, #1309, #1313). */
class ToolsRuntimeGoalsTest {

    @TempDir
    private Path dir;

    @Test
    @Timeout(30)
    void audioThreadStallIncrementsUnderrunCounterAndLogsChannel() throws Exception {
        EngineLogger logger = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build())
                .getLogger();
        logger.setConsoleOutputEnabled(false);
        AudioUnderrunMonitor monitor = new AudioUnderrunMonitor(logger);
        AtomicBoolean stall = new AtomicBoolean(true);
        AudioGraphCompiler compiler = new AudioGraphCompiler();
        compiler.setOutput(compiler.addNode("gain", new DspNodes.Gain(1.0f)));
        CompiledAudioGraph graph = compiler.compile(256);
        AudioRenderThread thread = new AudioRenderThread(graph, new SpscParameterRing(8),
                monitor.monitor("music", (block, frames) -> {
                    if (stall.getAndSet(false)) {
                        try {
                            Thread.sleep(200);
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }, 48_000), 48_000, 2);
        thread.start(6, true);
        thread.awaitCompletion(10_000);
        thread.close();
        assertTrue(monitor.stats().get("music").underruns() >= 1);
        assertTrue(monitor.render().contains("music | Underruns: "));
        assertTrue(logger.getRecentEntries(50).stream()
                .anyMatch(e -> e.message().contains("Underrun") && e.message().contains("'music'")));
    }

    @Test
    void regressionOfTwoMillisecondsIsRedWithExactPercent() throws IOException {
        KagProfile base = new KagProfile();
        KagProfile current = new KagProfile();
        base.add(new KagProfile.Frame(1 << 20, Map.of("shadow", new KagProfile.Pass(1_000_000, 8_000_000))));
        current.add(new KagProfile.Frame(1 << 20, Map.of("shadow", new KagProfile.Pass(1_000_000, 10_000_000))));
        base.save(dir.resolve("a.kagprof"));
        current.save(dir.resolve("b.kagprof"));
        var rows = KagProfile.compare(KagProfile.load(dir.resolve("a.kagprof")),
                KagProfile.load(dir.resolve("b.kagprof")), 0.5);
        var gpu = rows.stream().filter(r -> r.metric().equals("shadow GPU ms")).findFirst().orElseThrow();
        assertEquals(KagProfile.Highlight.RED, gpu.highlight());
        assertEquals(25.0, gpu.percent(), 1e-9);
        assertTrue(KagProfile.render(rows).contains("\u001B[31mshadow GPU ms | 8.000 | 10.000 | +2.000 | +25.0%"));
    }

    @Test
    void stepShowsOnlyItsOwnChangesColored() {
        StateWatchHistory history = new StateWatchHistory();
        history.record(41, Map.of("gold", 5, "old", true, "inv", Map.of("key", 1, "map", 1)));
        history.record(42, Map.of("gold", 7, "new", "x", "inv", Map.of("key", 1, "map", 1)));
        String tree = history.render(42);
        assertEquals("gold [yellow] 5 -> 7\nnew [green] null -> x\nold [red] true -> null\n", tree);
        assertFalse(history.toJson(42).contains("inv"));
        history.record(43, Map.of("gold", 7, "new", "x", "inv", Map.of("key", 2, "map", 1)));
        history.delta(43).children().get("inv").setExpanded(false);
        assertEquals("> inv\n", history.render(43));
    }

    @Test
    void deletingLabelOnCallStackYieldsHintInsteadOfCrash() throws IOException {
        Path file = dir.resolve("s.vjava");
        Files.writeString(file, "default n = 1\nlabel start:\n    call sub\n    \"zurück\"\n"
                + "label sub:\n    \"in sub\"\n    return\n");
        var running = ProjectScanner.scan(dir);
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        engine.getLogger().setConsoleOutputEnabled(false);
        ScriptSession session = new ScriptSession(running, engine);
        session.getRuntime().start("start");
        assertEquals("sub", session.getRuntime().getCurrentLabel());
        Files.writeString(file, "default n = \"eins\"\nlabel start:\n    \"zurück\"\n");
        var report = new HotSwapCompatibilityCheck().applyIfSafe(session, running, ProjectScanner.scan(dir));
        assertFalse(report.seamless());
        assertTrue(report.warnings().stream().anyMatch(w -> w.contains("'sub'") && w.contains("Soft-Reset")));
        assertTrue(report.warnings().stream().anyMatch(w -> w.contains("'n'")));
        assertEquals("sub", session.getRuntime().getCurrentLabel());
    }

    @Test
    void movingVisemeBlockUpdatesScrubbedRenderingFrameExactly() {
        List<VisemeTrackEditor.Mouth> rendered = new ArrayList<>();
        VisemeTrackEditor editor = new VisemeTrackEditor(30, rendered::add);
        editor.load(new LipSyncAnalyzer.BakedLipSync(30, List.of(LipSyncAnalyzer.MouthShape.OPEN,
                LipSyncAnalyzer.MouthShape.OPEN, LipSyncAnalyzer.MouthShape.CLOSED,
                LipSyncAnalyzer.MouthShape.CLOSED)));
        editor.scrub(3 / 30.0);
        assertEquals(VisemeTrackEditor.Mouth.CLOSED, rendered.get(rendered.size() - 1));
        editor.move(editor.blocks().get(0), 2);
        assertEquals(VisemeTrackEditor.Mouth.OPEN, rendered.get(rendered.size() - 1));
        assertEquals(VisemeTrackEditor.Mouth.CLOSED, editor.sampleAt(1 / 30.0));
        editor.put(new VisemeTrackEditor.Block(3, 1, VisemeTrackEditor.Mouth.SMILE));
        assertEquals(VisemeTrackEditor.Mouth.SMILE, rendered.get(rendered.size() - 1));
        assertEquals(VisemeTrackEditor.Mouth.OPEN, editor.sampleAt(2 / 30.0));
    }

    @Test
    @Timeout(60)
    void failingChoiceAssertIsRedAndOpensLabel() throws Exception {
        Files.writeString(dir.resolve("s.vjava"), "label start:\n    jump fork\nlabel fork:\n    menu:\n"
                + "        \"Links\":\n            return\n");
        List<String> opened = new ArrayList<>();
        TestRunMatrixPanel panel = new TestRunMatrixPanel((file, line) -> opened.add(file.getFileName() + ":" + line));
        var results = panel.runPlaythroughs(dir, List.of(
                        new TestRunMatrixPanel.Fixture("gut", "start", List.of("Links")),
                        new TestRunMatrixPanel.Fixture("schlecht", "start", List.of("Rechts"))),
                Runnable::run).get(30, TimeUnit.SECONDS);
        assertTrue(results.get(0).passed(), results.get(0).message());
        assertEquals("red", results.get(1).color());
        assertTrue(panel.open(results.get(1)));
        assertEquals(List.of("s.vjava:3"), opened);
        assertTrue(panel.render().contains("[red] schlecht"));
        Path reports = Files.createDirectory(dir.resolve("reports"));
        Files.writeString(reports.resolve("T.xml"), "<testsuite><testcase classname=\"a.B\" name=\"ok\"/>"
                + "<testcase classname=\"a.B\" name=\"no\"><failure message=\"boom\"/></testcase></testsuite>",
                StandardCharsets.UTF_8);
        var junit = TestRunMatrixPanel.readReports(reports);
        assertEquals(List.of(true, false), junit.stream().map(TestRunMatrixPanel.TestNode::passed).toList());
    }

    @Test
    void slightlyBrighterPngAndReencodedWavAreReported() throws IOException {
        byte[] original = new byte[128 * 128 * 4];
        byte[] brighter = new byte[original.length];
        byte[] other = new byte[original.length];
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                int i = (y * 128 + x) * 4;
                int value = (int) (110 + 90 * Math.sin(x / 9.0) * Math.cos(y / 13.0));
                for (int c = 0; c < 3; c++) {
                    original[i + c] = (byte) value;
                    brighter[i + c] = (byte) Math.min(255, Math.round(value * 1.02f));
                    other[i + c] = (byte) (220 - value);
                }
                original[i + 3] = (byte) 255;
                brighter[i + 3] = (byte) 255;
                other[i + 3] = (byte) 255;
            }
        }
        TextureManager.writePng(dir.resolve("a.png"), 128, 128, original);
        TextureManager.writePng(dir.resolve("b.png"), 128, 128, brighter);
        TextureManager.writePng(dir.resolve("c.png"), 128, 128, other);
        wav(dir.resolve("a.wav"), 0.8);
        wav(dir.resolve("b.wav"), 0.4);
        var pairs = new DuplicateAssetDetector().find(List.of(dir.resolve("a.png"), dir.resolve("b.png"),
                dir.resolve("c.png"), dir.resolve("a.wav"), dir.resolve("b.wav")));
        assertEquals(2, pairs.size(), pairs.toString());
        assertEquals(dir.resolve("b.png"), pairs.get(0).second());
        assertTrue(pairs.stream().allMatch(p -> p.similarity() >= 0.95));
    }

    private static void wav(Path file, double gain) throws IOException {
        int samples = 8000;
        ByteBuffer out = ByteBuffer.allocate(44 + samples * 2).order(ByteOrder.LITTLE_ENDIAN);
        out.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + samples * 2)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1)
                .putShort((short) 1).putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(samples * 2);
        for (int i = 0; i < samples; i++) {
            double envelope = 0.5 + 0.5 * Math.sin(i / 137.0);
            out.putShort((short) (Math.sin(i / 3.0) * envelope * gain * 30_000));
        }
        Files.write(file, out.array());
    }
}
