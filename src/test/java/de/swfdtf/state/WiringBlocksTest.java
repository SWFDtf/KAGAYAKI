package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WiringBlocksTest {

    private static SaveSlotData slot(Map<String, Object> variables) {
        return new SaveSlotData(null, variables, null, List.of(), null, List.of(), null);
    }

    @Test
    void cheatedSlotsStayOutOfTheSyncManifest(@TempDir Path dir) throws IOException {
        SaveManager manager = new SaveManager(dir);
        manager.saveSlot("clean", slot(Map.of("gold", 1)));
        manager.saveSlot("cheated", slot(Map.of("developerTainted", true)));
        var paths = CloudSyncManifest.buildFromDirectory(dir, "1").entries().stream()
                .map(CloudSyncManifest.SaveFileEntry::relativePath).toList();
        assertTrue(paths.contains("clean.ksav"));
        assertFalse(paths.contains("cheated.ksav"));
    }

    @Test
    void diagnosticSaveLoadsWithoutPersonalText(@TempDir Path dir) throws IOException {
        SaveSlotData original = new SaveSlotData(new SaveSlotData.SaveMetadata("s", "Erikas Lauf",
                java.time.Instant.EPOCH, "start", "Hallo Erika", 5, "1", 0, 0, null),
                Map.of("player_name", "Erika", "gold", 7), null, List.of(), null, List.of(), null);
        SaveManager manager = new SaveManager(dir);
        manager.saveSlot("diag", DiagnosticSaveRedactor.redact(original, Set.of("player_name")));
        SaveSlotData loaded = new SaveManager(dir).loadSlot("diag");
        assertEquals(7, ((Number) loaded.variables().get("gold")).intValue());
        assertEquals(DiagnosticSaveRedactor.MASK, loaded.variables().get("player_name"));
        assertFalse(loaded.toString().contains("Erika"));
    }

    @Test
    void ndjsonRoundTripKeepsEveryBit() {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("none", null);
        state.put("flag", true);
        state.put("i", Integer.MIN_VALUE);
        state.put("l", Long.MAX_VALUE);
        state.put("f", -0.0f);
        state.put("d", Double.NaN);
        state.put("s", "Zeile\nzwei ✓");
        state.put("b", new byte[] {0, -1});
        state.put("n", new BigDecimal("1234567890.1234567890123456789000"));
        byte[] image = new KStateV2Codec().encode(state);
        byte[] back = BinaryJsonDualCodecBridge.fromNdjson(BinaryJsonDualCodecBridge.toNdjson(image));
        assertArrayEquals(image, back);
    }

    @Test
    void gitIsSetUpToReadSavesAsText(@TempDir Path repo) throws Exception {
        git(repo, "init", "-q");
        assertEquals(0, BinaryJsonDualCodecBridge.run(new String[] {"--install", repo.toString()}, System.out));
        assertTrue(git(repo, "check-attr", "diff", "fixture.kstate").contains("diff: kstate"));
        String converter = git(repo, "config", "diff.kstate.textconv").strip();
        Path file = Files.write(repo.resolve("fixture.kstate"), new KStateV2Codec().encode(Map.of("gold", 2)));
        Process process = new ProcessBuilder("sh", "-c", converter + " fixture.kstate").directory(repo.toFile())
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        String text = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor());
        assertEquals(BinaryJsonDualCodecBridge.toNdjson(Files.readAllBytes(file)), text);
    }

    private static String git(Path repo, String... args) throws Exception {
        List<String> command = new java.util.ArrayList<>(List.of("git"));
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command).directory(repo.toFile()).redirectErrorStream(true).start();
        String out = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), out);
        return out;
    }

    @Test
    void fiveHundredRenpyFlagsAreConverted() {
        StringBuilder json = new StringBuilder("{\"unmapped\": 1");
        StringBuilder mapping = new StringBuilder("# flags\n");
        for (int i = 0; i < 500; i++) {
            String type = i % 2 == 0 ? "int" : "boolean";
            json.append(",\"f").append(i).append("\": ").append(i % 2 == 0 ? String.valueOf(i) : "\"True\"");
            mapping.append('f').append(i).append(": story.f").append(i).append(", ").append(type).append('\n');
        }
        byte[] image = RenpySaveMetadataImporter.importTable(json.append('}').toString(), mapping.toString());
        var values = new KStateV2Codec().decode(image).values();
        assertEquals(500, values.size());
        assertEquals(498, values.get("story.f498"));
        assertEquals(true, values.get("story.f499"));
        assertThrows(IllegalArgumentException.class,
                () -> RenpySaveMetadataImporter.importTable("{\"a\": 1.5}", "a: b, int"));
    }

    @Test
    void popularPathsAreColouredDifferently() {
        var nodes = List.of(new DotGraphTimelineExporter.Node("a", "", "A"),
                new DotGraphTimelineExporter.Node("b", "a", "B"));
        String dot = DotGraphTimelineExporter.dot(nodes, Map.of("a", 100L, "b", 50L), "#000000", "#ff8000");
        assertTrue(dot.contains("n0 [style=filled, fillcolor=\"#ff8000\"]"), dot);
        assertTrue(dot.contains("n1 [style=filled, fillcolor=\"#804000\"]"), dot);
        assertTrue(dot.endsWith("}\n"));
    }
}
