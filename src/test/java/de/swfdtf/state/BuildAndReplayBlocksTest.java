package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.ObjLongConsumer;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildAndReplayBlocksTest {

    @Test
    void seekingToMinute45StartsAtAKeyframe() throws IOException {
        int perSecond = 60;
        ObjLongConsumer<Map<String, Object>> step =
                (state, tick) -> state.put("sum", (Long) state.get("sum") * 31 + tick);
        Map<String, Object> state = new LinkedHashMap<>(Map.of("sum", 0L));
        Map<Long, byte[]> keyframes = new LinkedHashMap<>();
        KStateV2Codec codec = new KStateV2Codec();
        keyframes.put(0L, codec.encode(state));
        long target = 45L * 60 * perSecond + 7;
        long expected = 0;
        for (long tick = 1; tick <= 60L * 60 * perSecond; tick++) {
            step.accept(state, tick);
            if (tick % (10 * perSecond) == 0) {
                keyframes.put(tick, codec.encode(state));
            }
            if (tick == target) {
                expected = (Long) state.get("sum");
            }
        }
        ReplayBundle bundle = new ReplayBundle("p", "s", "b", new byte[0], new byte[] {1}, new TreeMap<>());
        byte[] file = ReplayKeyframeSeekIndex.embed(bundle, keyframes);
        assertArrayEquals(bundle.inputs(), ReplayBundle.read(file).inputs());
        long start = System.nanoTime();
        var found = ReplayKeyframeSeekIndex.read(file).seek(target, step);
        assertTrue(System.nanoTime() - start < 120_000_000L);
        assertEquals(expected, found.get("sum"));
    }

    @Test
    void reusedFieldIdWithNewTypeFailsTheBuild(@TempDir Path dir) throws IOException {
        Path ledger = Files.writeString(dir.resolve("ledger"), "Hero 1 int\nHero 2 removed java.lang.String\n");
        assertEquals(List.of(), compile(dir, ledger, "@FieldId(1) int hp, @FieldId(3) int mp"));
        assertTrue(compile(dir, ledger, "@FieldId(1) int hp, @FieldId(2) int mp").get(0).startsWith("KSCHEMA003"));
        assertTrue(compile(dir, ledger, "@FieldId(1) long hp").get(0).startsWith("KSCHEMA002"));
        assertTrue(compile(dir, ledger, "@FieldId(4) int hp").get(0).startsWith("KSCHEMA004"));
        assertTrue(compile(dir, ledger, "@FieldId(1) int hp, @FieldId(1) int mp").get(0).startsWith("KSCHEMA001"));
    }

    private static List<String> compile(Path dir, Path ledger, String components) {
        var source = new SimpleJavaFileObject(URI.create("string:///Hero.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignore) {
                return "import de.swfdtf.state.*;\n@SaveRecord record Hero(" + components + ") { }";
            }
        };
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        var task = ToolProvider.getSystemJavaCompiler().getTask(null, null, diagnostics,
                List.of("-proc:only", "-classpath", System.getProperty("java.class.path"),
                        "-Akagayaki.schemaLedger=" + ledger, "-d", dir.toString()), null, List.of(source));
        task.setProcessors(List.of(new SchemaRegistryDiffLinter()));
        boolean ok = task.call();
        List<String> errors = diagnostics.getDiagnostics().stream()
                .filter(d -> d.getKind() == Diagnostic.Kind.ERROR).map(d -> d.getMessage(null)).toList();
        assertEquals(errors.isEmpty(), ok);
        return errors;
    }

    @Test
    void twentyQuickRollbacksNeverClip() {
        float[] loud = new float[48_000];
        for (int i = 0; i < loud.length; i++) {
            loud[i] = (float) Math.sin(i * 0.05);
        }
        RollbackAudioCrossfader fader = new RollbackAudioCrossfader(48_000, 20);
        float[] block = new float[300];
        fader.jump(loud, 0);
        float last = 0;
        for (int click = 0; click < 20; click++) {
            fader.render(block);
            for (float sample : block) {
                assertTrue(Math.abs(sample) <= 1.0f);
                // No click: a hard cut would step by up to 2.
                assertTrue(Math.abs(sample - last) < 0.06f, "step " + Math.abs(sample - last));
                last = sample;
            }
            fader.jump(loud, (int) RollbackAudioCrossfader.sampleOffset(click * 7L % 50, 60, 48_000));
        }
    }

    @Test
    void dryRunReportsAndLeavesTheFilesAlone(@TempDir Path dir) throws IOException {
        SaveManager manager = new SaveManager(dir);
        manager.saveSlot("good", new SaveSlotData(null, Map.of("gold", 1), null, List.of(), null, List.of(), null));
        Files.writeString(dir.resolve("bad.ksav"), "not a save");
        byte[] good = Files.readAllBytes(dir.resolve("good.ksav"));
        long files;
        try (var list = Files.list(dir)) {
            files = list.count();
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        int code = SaveMigrationDryRunCli.run(new String[] {"migrate", "--dry-run", dir.toString()},
                new SaveMigrationService(), out);
        String report = bytes.toString(StandardCharsets.UTF_8);
        assertEquals(1, code, report);
        assertTrue(report.contains("PASS 1 FAIL 0"), report);
        assertTrue(report.contains("unreadable PASS 0 FAIL 1"), report);
        assertArrayEquals(good, Files.readAllBytes(dir.resolve("good.ksav")));
        try (var list = Files.list(dir)) {
            assertEquals(files, list.count());
        }
    }
}
