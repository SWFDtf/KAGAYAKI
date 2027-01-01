package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression tests for the review of chapter 7, blocks 1 to 3. */
class ReviewFindingsTest {

    @Test
    void oversizedStringLengthIsRejectedBeforeAllocating() {
        byte[] body = {1, 0, 6, -1, -1, -1, -1, 7};
        assertThrows(IllegalArgumentException.class,
                () -> DefaultValueOmissionEncoder.decode(Map.of("a", ""), body));
    }

    @Test
    void forgedCounterDoesNotDisableRollbackProtection(@TempDir Path dir) throws IOException {
        AntiRollbackMonotonicCounter counter = new AntiRollbackMonotonicCounter(dir.resolve("c"));
        counter.check(5, true);
        assertFalse(counter.check(Long.MAX_VALUE, false).accepted());
        assertEquals(6, counter.next());
        assertFalse(counter.check(3, true).accepted());
    }

    @Test
    void clockCounterDoesNotOverflow() {
        HybridLogicalClock clock = new HybridLogicalClock("a", () -> 0);
        HybridLogicalClock.Stamp remote = new HybridLogicalClock.Stamp(10, Integer.MAX_VALUE, "b");
        assertTrue(clock.observe(remote).compareTo(remote) > 0);
    }

    @Test
    void modSignatureCannotBeSwitchedOff() {
        assertThrows(NullPointerException.class, () -> new ModPayloadNamespaces().requireSignature("m", null));
    }

    @Test
    void segmentTypesMustBeAscii() {
        assertThrows(IllegalArgumentException.class,
                () -> SegmentDirectoryContainer.write(Map.of("AB\u00e4D", new byte[0])));
    }

    @Test
    void pausedReplayDoesNotCatchUpInOneFrame() {
        ReplaySpeedController replay = new ReplaySpeedController();
        for (int i = 0; i < 100; i++) {
            replay.frame(1, tick -> { });
        }
        assertEquals(1, replay.frame(100, tick -> { }));
    }

    @Test
    void slotPatternsMatchSlotIdsWithSeparators() {
        SelectiveSlotSyncFilter filter = new SelectiveSlotSyncFilter(List.of("debug-*"));
        assertFalse(filter.mayUpload("debug-1/auto", Map.of()));
        assertTrue(filter.mayUpload("slot:1", Map.of()));
    }

    @Test
    void successClearsTheBackoff(@TempDir Path dir) throws IOException {
        try (OfflineSyncOutboxQueue queue = OfflineSyncOutboxQueue.open(dir.resolve("o"), () -> 0)) {
            queue.enqueue(new byte[0]);
            queue.flush((key, payload) -> {
                throw new IOException("offline");
            }, 0);
            queue.flush((key, payload) -> { }, 1000);
            assertEquals(0, queue.nextAttemptMillis());
        }
    }

    @Test
    void corruptBaseSegmentIsAnIoError(@TempDir Path dir) throws IOException {
        Path base = Files.write(dir.resolve("b"), new byte[] {127, -1, -1, -1});
        assertThrows(IOException.class, () -> WalCheckpointCompactor.open(base, dir.resolve("w"), 100));
    }

    @Test
    void deviceIdSurvivesAnEmptyFile(@TempDir Path dir) throws IOException {
        Path file = Files.createFile(dir.resolve("id"));
        String id = DeviceSessionRegistry.localDeviceId(file);
        assertEquals(id, DeviceSessionRegistry.localDeviceId(file));
    }

    @Test
    void sanitizerStopsAtCycles() {
        List<Object> self = new ArrayList<>();
        self.add(self);
        assertDoesNotThrow(() -> FloatingPointStateSanitizer.requireFinite(Map.of("a", self)));
    }

    @Test
    void counterHandlesLargeIntermediateSums() {
        PnCounterStateValue counter = new PnCounterStateValue();
        counter.add("a", Long.MAX_VALUE);
        counter.add("b", Long.MAX_VALUE);
        counter.add("c", -Long.MAX_VALUE);
        assertEquals(Long.MAX_VALUE, counter.value());
    }

    @Test
    void heldEntrySetFollowsTheMapAfterASnapshot() {
        CopyOnWriteMapView<String, Integer> map = new CopyOnWriteMapView<>();
        map.put("a", 1);
        var entries = map.entrySet();
        map.takeSnapshot();
        map.put("b", 2);
        assertEquals(new LinkedHashMap<>(Map.of("a", 1, "b", 2)).size(), entries.size());
    }

    @Test
    void emptyNodeIdDoesNotAdoptRoots() {
        String graph = DotGraphTimelineExporter.mermaid(List.of(
                new DotGraphTimelineExporter.Node("", "", "x"), new DotGraphTimelineExporter.Node("r", "", "root")));
        assertFalse(graph.contains("-->"));
    }

    @Test
    void negativePruneLimitAndBadRangeAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> AutoPruneTempBranches.prune(new MerkleTimelineDag(), List.of(), java.util.Set.of(), -1));
        assertThrows(IndexOutOfBoundsException.class, () -> {
            try (var out = new BandwidthThrottledSyncAdapter(new ByteArrayOutputStream(), 1, () -> 0, n -> { })) {
                out.write(new byte[1], 0, 2);
            }
        });
    }
}
