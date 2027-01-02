package de.swfdtf.state;

import com.google.gson.JsonParser;
import com.sun.management.ThreadMXBean;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SealedAndReplayBlocksTest {

    private static final byte[] KEY = filled(7);

    @Test
    void tenThousandRollbackStepsAllocateAlmostNothing() {
        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        RollbackStateRing ring = new RollbackStateRing(8, 64 * 1024);
        ByteBuffer state = ByteBuffer.allocateDirect(64 * 1024);
        ByteBuffer out = ByteBuffer.allocateDirect(64 * 1024);
        long tick = 0;
        for (int i = 0; i < 2_000; i++) {
            ring.save(tick++, state.clear());
            ring.load(tick - 1, out.clear());
        }
        long before = threads.getCurrentThreadAllocatedBytes();
        for (int i = 0; i < 10_000; i++) {
            state.putInt(i % 1000 * 64, i);
            ring.save(tick++, state.clear());
            ring.load(tick - 1, out.clear());
        }
        // 10,000 steps cover more than one second of play, so 1 MB in total is the stricter bound.
        assertTrue(threads.getCurrentThreadAllocatedBytes() - before < 1_000_000);
    }

    @Test
    void recoveryCodeRestoresTheKeyAndRejectsTypos() {
        String code = RecoveryKeyCode.encode(KEY);
        assertArrayEquals(KEY, RecoveryKeyCode.decode(code.toLowerCase(java.util.Locale.ROOT).replace("-", " ")));
        char wrong = code.charAt(0) == 'A' ? 'B' : 'A';
        assertThrows(IllegalArgumentException.class, () -> RecoveryKeyCode.decode(wrong + code.substring(1)));
    }

    @Test
    void everyDamageGetsItsOwnCode() throws SealedSaveEnvelope.OpenException {
        byte[] file = SealedSaveEnvelope.seal(3, KEY, bytes("playtime=10"), bytes("secret"));
        assertArrayEquals(bytes("playtime=10"), SealedSaveEnvelope.peekMetadata(file));
        assertArrayEquals(bytes("secret"), SealedSaveEnvelope.open(file, 3, KEY).payload());

        byte[] header = file.clone();
        header[0] ^= 1;
        assertFailure(SealedSaveEnvelope.Failure.HEADER_CORRUPT, header, 3);
        byte[] playtime = file.clone();
        playtime[24 + "playtime=".length()] = '9';
        assertFailure(SealedSaveEnvelope.Failure.AEAD_TAG_MISMATCH, playtime, 3);
        assertFailure(SealedSaveEnvelope.Failure.TRUNCATED_STREAM, Arrays.copyOf(file, file.length - 5), 3);
        assertFailure(SealedSaveEnvelope.Failure.WRONG_KEY_ID, file, 4);
    }

    @Test
    void cliReturnsZeroForGoodAndSixtyFiveForTamperedSaves(@TempDir Path dir) throws IOException {
        Path key = Files.writeString(dir.resolve("key.txt"), RecoveryKeyCode.encode(KEY) + "\n");
        byte[] file = SealedSaveEnvelope.seal(3, KEY, bytes("slot"), bytes("secret"));
        Path good = Files.write(dir.resolve("good"), file);
        file[file.length - 1] ^= 1;
        Path bad = Files.write(dir.resolve("bad"), file);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PrintStream stream = new PrintStream(out, true, StandardCharsets.UTF_8);
        PrintStream sink = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        String[] args = {"decrypt", "--key-file", key.toString(), "--format", "json", good.toString()};
        assertEquals(0, SaveInspectorDecryptionCli.run(args, stream, sink));
        assertEquals("slot", JsonParser.parseString(out.toString(StandardCharsets.UTF_8))
                .getAsJsonObject().get("metadata").getAsString());
        args[5] = bad.toString();
        assertEquals(65, SaveInspectorDecryptionCli.run(args, stream, sink));
    }

    @Test
    void jumpingBackAndForthChangesNoData() {
        BranchingTimelineStore timeline = new BranchingTimelineStore();
        ContentHash fork = timeline.start("start", Map.of("x", 0)).id();
        timeline.choose("m", 0, "left", Map.of("x", 1));
        ContentHash left = timeline.head();
        timeline.load(fork);
        timeline.choose("m", 1, "right", Map.of("x", 2));
        ContentHash right = timeline.head();
        int nodes = timeline.dag().nodeCount();
        TimelineUndoRedoStack stack = new TimelineUndoRedoStack(timeline);
        stack.jump(left);
        assertEquals(2, ((Number) stack.back().orElseThrow().get("x")).intValue());
        assertEquals(right, timeline.head());
        stack.forward().orElseThrow();
        assertEquals(left, timeline.head());
        assertEquals(nodes, timeline.dag().nodeCount());
        assertEquals(List.of(left, right), timeline.children(fork));
        assertTrue(stack.forward().isEmpty());
    }

    @Test
    void replayBundleRoundTripsAndWarnsOnOtherVersions() throws IOException {
        ReplayBundle bundle = new ReplayBundle("p", "s", "1.5.0", new byte[] {1}, new byte[] {2},
                new TreeMap<>(Map.of(60L, 5L)));
        byte[] data = bundle.toBytes();
        ReplayBundle read = ReplayBundle.read(data);
        assertEquals(bundle.checksums(), read.checksums());
        assertArrayEquals(bundle.inputs(), read.inputs());
        assertTrue(read.mismatches("p", "s", "1.5.0").isEmpty());
        assertEquals(2, read.mismatches("p", "x", "1.6.0").size());
        data[10] ^= 1;
        assertThrows(IOException.class, () -> ReplayBundle.read(data));
    }

    @Test
    void coverageJsonListsPercentagesAndGaps() {
        ReplayCoverageHeatmap coverage = new ReplayCoverageHeatmap(Set.of("start", "end"), Set.of("m:0", "m:1"));
        coverage.addRun(List.of("start", "start"), List.of("m:0"));
        var json = JsonParser.parseString(coverage.toJson()).getAsJsonObject();
        assertEquals(50.0, json.getAsJsonObject("labels").get("percent").getAsDouble());
        assertEquals(1, json.getAsJsonObject("labels").getAsJsonObject("hits").get("start").getAsInt());
        assertEquals("m:1", json.getAsJsonObject("choices").getAsJsonArray("untested").get(0).getAsString());
    }

    private static void assertFailure(SealedSaveEnvelope.Failure expected, byte[] file, int keyId) {
        var error = assertThrows(SealedSaveEnvelope.OpenException.class,
                () -> SealedSaveEnvelope.open(file, keyId, KEY));
        assertEquals(expected, error.failure());
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] filled(int value) {
        byte[] key = new byte[32];
        Arrays.fill(key, (byte) value);
        return key;
    }
}
