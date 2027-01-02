package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SyncAndMaintenanceBlocksTest {

    @Test
    void compactionKeepsTheStateAndLaterDeltas() throws InterruptedException {
        BinaryDeltaEncoder encoder = new BinaryDeltaEncoder();
        byte[] state = new byte[4096];
        DeltaCompactionJob job = new DeltaCompactionJob(new DeltaCompactionJob.Chain(state, List.of()));
        for (int i = 0; i < 50; i++) {
            byte[] next = state.clone();
            next[i * 7] = (byte) (i + 1);
            job.append(encoder.encode(state, next));
            state = next;
        }
        Thread worker = job.start();
        assertArrayEquals(state, job.chain().latest());
        byte[] later = state.clone();
        later[4000] = 9;
        job.append(encoder.encode(state, later));
        worker.join();
        assertArrayEquals(later, job.chain().latest());
        assertTrue(job.chain().deltas().size() <= 2);
    }

    @Test
    void tooltipShowsSeenOptionsAndMasksTheRest() {
        BranchingTimelineStore timeline = new BranchingTimelineStore();
        ContentHash fork = timeline.start("start", Map.of("x", 0)).id();
        timeline.choose("door", 1, "Open", Map.of("x", 1));
        timeline.load(fork);
        assertEquals(List.of("???", "Open", "???"),
                SiblingChoicePreview.lines(timeline, fork, "door", List.of("Knock", "Open", "Leave"), "???"));
    }

    @Test
    void pruningSparesManualSavesEndingsAndInnerNodes() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        ContentHash root = dag.commitState(Map.of("n", 0), List.of(), TimelineNode.ChoiceEdge.none("root")).id();
        List<ContentHash> temporary = new ArrayList<>(List.of(root));
        for (int i = 1; i <= 6; i++) {
            temporary.add(dag.commitState(Map.of("n", i), List.of(root), TimelineNode.ChoiceEdge.none("a" + i)).id());
        }
        ContentHash manual = temporary.get(1);
        ContentHash ending = temporary.get(2);
        List<ContentHash> removed = AutoPruneTempBranches.prune(dag, temporary, Set.of(manual, ending), 2);
        assertEquals(temporary.subList(3, 5), removed);
        assertTrue(dag.node(manual).isPresent() && dag.node(ending).isPresent() && dag.node(root).isPresent());
        assertEquals(5, dag.nodeCount());
    }

    @Test
    void commandLineWritesMermaidForFiveHundredNodes(@TempDir Path dir) throws IOException {
        StringBuilder tsv = new StringBuilder("0\t\troot \"a\"\n");
        for (int i = 1; i < 500; i++) {
            tsv.append(i).append('\t').append((i - 1) / 3).append("\tnode ").append(i).append('\n');
        }
        Path in = Files.writeString(dir.resolve("tree.tsv"), tsv);
        Path out = dir.resolve("tree.mmd");
        PrintStream sink = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        assertEquals(0, DotGraphTimelineExporter.run(new String[] {in.toString(), out.toString()}, sink, sink));
        List<String> lines = Files.readAllLines(out);
        assertEquals("flowchart TD", lines.get(0));
        assertEquals(500, lines.stream().filter(l -> l.matches(" {4}n\\d+\\[\"[^\"]*\"\\]")).count());
        assertEquals(499, lines.stream().filter(l -> l.matches(" {4}n\\d+ --> n\\d+")).count());
        assertEquals(2 + 500 + 499, lines.size());
        assertEquals(2, DotGraphTimelineExporter.run(new String[0], sink, sink));
    }

    @Test
    void oldThumbnailsShrinkBeforeTheQuotaIsReached() throws IOException {
        Random random = new Random(1);
        List<byte[]> thumbnails = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            BufferedImage image = new BufferedImage(256, 256, BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < 256; x++) {
                for (int y = 0; y < 256; y++) {
                    image.setRGB(x, y, random.nextInt());
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            thumbnails.add(out.toByteArray());
        }
        long quota = thumbnails.stream().mapToLong(t -> t.length).sum() + 1000;
        List<byte[]> fitted = CloudQuotaBudgeter.fit(thumbnails, 0, quota);
        assertTrue(fitted.stream().mapToLong(t -> t.length).sum() < quota * CloudQuotaBudgeter.THRESHOLD);
        assertTrue(fitted.get(0).length < thumbnails.get(0).length);
        assertArrayEquals(thumbnails.get(2), fitted.get(2));
    }

    @Test
    void lostAcknowledgementDoesNotDuplicate(@TempDir Path dir) throws IOException {
        Map<String, byte[]> server = new HashMap<>();
        int[] calls = {0};
        OfflineSyncOutboxQueue.Endpoint flaky = (key, payload) -> {
            server.putIfAbsent(key, payload);
            if (calls[0]++ == 0) {
                throw new IOException("answer lost");
            }
        };
        Path file = dir.resolve("outbox.wal");
        try (OfflineSyncOutboxQueue queue = OfflineSyncOutboxQueue.open(file, () -> 0.5)) {
            queue.enqueue(new byte[] {1});
            assertEquals(0, queue.flush(flaky, 1000));
            assertEquals(1375, queue.nextAttemptMillis());
            assertEquals(0, queue.flush(flaky, 1100));
        }
        try (OfflineSyncOutboxQueue queue = OfflineSyncOutboxQueue.open(file, () -> 0.5)) {
            assertEquals(1, queue.size());
            assertEquals(1, queue.flush(flaky, 2000));
            assertEquals(1, server.size());
        }
        try (OfflineSyncOutboxQueue queue = OfflineSyncOutboxQueue.open(file, () -> 0.5)) {
            assertEquals(0, queue.size());
        }
    }

    @Test
    void uploadIsPacedToTheConfiguredRate() throws IOException {
        AtomicLong clock = new AtomicLong();
        ByteArrayOutputStream target = new ByteArrayOutputStream();
        try (BandwidthThrottledSyncAdapter out =
                     new BandwidthThrottledSyncAdapter(target, 1_000_000, clock::get, clock::addAndGet)) {
            out.write(new byte[2_000_000]);
        }
        assertEquals(2_000_000, target.size());
        assertEquals(2.0, clock.get() / 1e9, 0.05);
    }

    @Test
    void dryRunReportsEveryCaseWithoutWriting(@TempDir Path dir) throws IOException {
        Path base = Files.createDirectory(dir.resolve("base"));
        Path local = Files.createDirectory(dir.resolve("local"));
        Path remote = Files.createDirectory(dir.resolve("remote"));
        String ext = SaveManager.SAVE_EXTENSION;
        for (String name : List.of("l" + ext, "r" + ext, "both" + ext, "clash" + ext, "keep" + ext)) {
            for (Path side : List.of(base, local, remote)) {
                Files.writeString(side.resolve(name), "old");
            }
        }
        Files.writeString(local.resolve("l" + ext), "L");
        Files.writeString(remote.resolve("r" + ext), "R");
        Files.writeString(local.resolve("both" + ext), "B");
        Files.writeString(remote.resolve("both" + ext), "B");
        Files.writeString(local.resolve("clash" + ext), "L");
        Files.writeString(remote.resolve("clash" + ext), "R");
        CloudSyncManifest.ManifestDocument manifest = CloudSyncManifest.buildFromDirectory(base, "t");
        var before = CloudSyncManifest.buildFromDirectory(dir, "t").entries();
        var report = SyncConflictDryRunSimulator.simulate(manifest, local, remote);
        assertEquals(new SyncConflictDryRunSimulator.Report(
                List.of("l" + ext), List.of("r" + ext), List.of("both" + ext), List.of("clash" + ext)), report);
        assertEquals(before, CloudSyncManifest.buildFromDirectory(dir, "t").entries());
    }

    @Test
    void filterAndModNamespaces() throws Exception {
        SelectiveSlotSyncFilter filter = new SelectiveSlotSyncFilter(List.of("debug-*"));
        assertTrue(filter.mayUpload("slot1", Map.of()));
        assertFalse(filter.mayUpload("debug-1", Map.of()));
        assertFalse(filter.mayUpload("slot1", Map.of("developerTainted", true)));

        ModPayloadNamespaces mods = new ModPayloadNamespaces();
        mods.namespace("a").put("gold", new byte[] {1}, null);
        assertTrue(mods.namespace("b").get("gold").isEmpty());
        KeyPair keys = Ed25519.generateKeyPair();
        mods.requireSignature("b", keys.getPublic());
        var b = mods.namespace("b");
        assertThrows(SecurityException.class, () -> b.put("gold", new byte[] {2}, null));
        b.put("gold", new byte[] {2}, Ed25519.sign(keys.getPrivate(), b.signedBytes("gold", new byte[] {2})));
        assertArrayEquals(new byte[] {1}, mods.namespace("a").get("gold").orElseThrow());
    }

    @Test
    void walStaysBoundedOverTenThousandSaves(@TempDir Path dir) throws IOException {
        Path base = dir.resolve("base.seg");
        Path wal = dir.resolve("save.wal");
        try (WalCheckpointCompactor journal = WalCheckpointCompactor.open(base, wal, 4096)) {
            for (int i = 0; i < 10_000; i++) {
                journal.put("slot" + i % 5, ("value " + i).getBytes(StandardCharsets.UTF_8));
                if (i % 500 == 0) {
                    assertTrue(Files.size(wal) < 4096 + 64);
                }
            }
        }
        try (WalCheckpointCompactor journal = WalCheckpointCompactor.open(base, wal, 4096)) {
            assertEquals("value 9999", new String(journal.get("slot4"), StandardCharsets.UTF_8));
        }
    }

    @Test
    void migrationTakesTheShortestPathAndKeepsFields() {
        SchemaMigrationChain chain = new SchemaMigrationChain();
        for (int v = 2; v < 7; v++) {
            chain.register(v, v + 1, fields -> fields);
        }
        chain.register(2, 5, fields -> {
            fields.put("hp", fields.remove("health"));
            return fields;
        });
        assertEquals(List.of(2, 5, 6, 7), chain.path(2, 7));
        assertEquals(Map.of("hp", 10, "name", "Ai"), chain.migrate(Map.of("health", 10, "name", "Ai"), 2, 7));
        assertThrows(IllegalStateException.class, () -> chain.path(7, 2));
    }
}
