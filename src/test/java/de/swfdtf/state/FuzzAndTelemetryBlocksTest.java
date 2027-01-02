package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FuzzAndTelemetryBlocksTest {

    @Test
    void routeIsCompleteOnlyWhenEveryReachableEdgeWasTaken() {
        Set<TimelineNode.ChoiceEdge> all = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            all.add(new TimelineNode.ChoiceEdge("c", i, "o"));
        }
        Set<TimelineNode.ChoiceEdge> seen = new HashSet<>(all);
        assertEquals(100.0, RouteCompletionCalculator.percent(all, seen));
        seen.remove(all.iterator().next());
        seen.add(new TimelineNode.ChoiceEdge("removed", 0, "old"));
        assertEquals(99.9, RouteCompletionCalculator.percent(all, seen));
    }

    @Test
    void fiveThousandOldSavesMigrate() {
        var schemas = new TreeMap<>(Map.of(
                1, SchemaEvolutionValidator.Snapshot.parse("record r\nfield gold int required\n"
                        + "field name java.lang.String optional\n"),
                2, SchemaEvolutionValidator.Snapshot.parse("record r\nfield gold long required\n"
                        + "field name java.lang.String optional\n"),
                3, SchemaEvolutionValidator.Snapshot.parse("record r\nfield gold long required\n"
                        + "field title java.lang.String required\n")));
        SchemaMigrationChain chain = new SchemaMigrationChain()
                .register(1, 2, in -> {
                    Map<String, Object> out = new LinkedHashMap<>(in);
                    out.put("gold", ((Integer) in.get("gold")).longValue());
                    return out;
                })
                .register(2, 3, in -> {
                    Map<String, Object> out = new LinkedHashMap<>(in);
                    Object name = out.remove("name");
                    out.put("title", name == null ? "" : name);
                    return out;
                });
        assertEquals(List.of(), SchemaMigrationFuzzHarness.run(chain, schemas, 5000, 1));
        SchemaMigrationChain broken = new SchemaMigrationChain().register(1, 3, in -> in).register(2, 3, in -> in);
        assertFalse(SchemaMigrationFuzzHarness.run(broken, schemas, 50, 1).isEmpty());
    }

    @Test
    void groupCommitSharesFlushesAndFailsTogether(@TempDir Path dir) throws Exception {
        // A slow disk is simulated with a 2 ms flush, so that the comparison does not depend on this machine.
        WalGroupCommitScheduler.Flush slow = channel -> {
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                throw new IOException(e);
            }
        };
        int commits = 200;
        long start = System.nanoTime();
        for (int i = 0; i < commits; i++) {
            slow.force(null);
        }
        long single = System.nanoTime() - start;
        Path file = dir.resolve("wal");
        try (WalGroupCommitScheduler wal = new WalGroupCommitScheduler(file, 8, slow)) {
            start = System.nanoTime();
            List<CompletableFuture<Void>> done = new ArrayList<>();
            for (int i = 0; i < commits; i++) {
                done.add(wal.commit(new byte[] {(byte) i}));
            }
            done.forEach(CompletableFuture::join);
            assertTrue((System.nanoTime() - start) * 3 <= single);
            assertTrue(wal.flushes() <= 5);
        }
        assertEquals(commits, Files.size(file));
        try (WalGroupCommitScheduler wal = new WalGroupCommitScheduler(file, 8, channel -> {
            throw new IOException("disk gone");
        })) {
            CompletableFuture<Void> lost = wal.commit(new byte[] {1});
            assertThrows(java.util.concurrent.CompletionException.class, lost::join);
        }
    }

    @Test
    void insertedOrRewrittenCheckpointBreaksTheChain() {
        TamperEvidenceReceiptChain chain = new TamperEvidenceReceiptChain();
        for (int i = 0; i < 5; i++) {
            chain.append(new byte[] {(byte) i});
        }
        var receipts = chain.receipts();
        var head = receipts.get(4).hash();
        assertTrue(TamperEvidenceReceiptChain.verify(receipts, head));
        var changed = new ArrayList<>(receipts);
        changed.set(2, new TamperEvidenceReceiptChain.Receipt(2, ContentHash.of(new byte[] {9}),
                receipts.get(2).hash()));
        assertFalse(TamperEvidenceReceiptChain.verify(changed, head));
        var inserted = new ArrayList<>(receipts);
        inserted.add(2, receipts.get(2));
        assertFalse(TamperEvidenceReceiptChain.verify(inserted, head));
        assertFalse(TamperEvidenceReceiptChain.verify(receipts.subList(0, 4), head));
    }

    @Test
    void growingListWarnsLongBeforeMemoryRunsOut() {
        SaveSizeAnomalyGuard guard = new SaveSizeAnomalyGuard(100, 10_000, 1 << 20);
        List<Integer> history = new ArrayList<>();
        List<String> warnings = List.of();
        while (warnings.isEmpty() && history.size() < 1_000_000) {
            history.add(history.size());
            warnings = guard.check(Map.of("history", history), 0);
        }
        assertEquals(10_001, history.size());
        assertTrue(warnings.get(0).startsWith("KSTATE042"));
    }

    @Test
    void disabledHistogramCostsNoAllocation() {
        DeltaChainDepthHistogram on = new DeltaChainDepthHistogram(true);
        on.record(0, 100, 10, 5);
        on.record(5, 100, 40, 15);
        assertTrue(on.toJson().contains("\"depthBuckets\":[1,0,0,1,"));
        assertTrue(on.toJson().contains("\"compressionRatio\":4.000"));
        DeltaChainDepthHistogram off = new DeltaChainDepthHistogram(false);
        var threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long before = threads.getCurrentThreadAllocatedBytes();
        for (int i = 0; i < 1_000_000; i++) {
            off.record(i, i, i, i);
        }
        assertTrue(threads.getCurrentThreadAllocatedBytes() - before < 100_000);
    }

    @Test
    void fingerprintIgnoresLayoutButNotTypes() {
        String plain = fingerprint("record R(@FieldId(1) int hp, @FieldId(2) String name) { }");
        assertEquals(plain, fingerprint("// comment\nrecord R(\n @FieldId(2) java.lang.String title,\n"
                + " @FieldId(1) int health) {\n  int twice() { return health * 2; }\n}"));
        assertNotEquals(plain, fingerprint("record R(@FieldId(1) long hp, @FieldId(2) String name) { }"));
        assertNotEquals(plain, fingerprint("record R(@FieldId(1) Integer hp, @FieldId(2) String name) { }"));
    }

    private static String fingerprint(String record) {
        String[] result = new String[1];
        var source = new SimpleJavaFileObject(URI.create("string:///R.java"), SimpleJavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignore) {
                return "import de.swfdtf.state.FieldId;\n" + record;
            }
        };
        var task = ToolProvider.getSystemJavaCompiler().getTask(null, null, null,
                List.of("-proc:only", "-classpath", System.getProperty("java.class.path")), null, List.of(source));
        task.setProcessors(List.of(new AbstractProcessor() {
            @Override
            public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
                for (var element : round.getRootElements()) {
                    result[0] = SchemaCanonicalFingerprint.of((TypeElement) element);
                }
                return false;
            }

            @Override
            public Set<String> getSupportedAnnotationTypes() {
                return Set.of("*");
            }

            @Override
            public SourceVersion getSupportedSourceVersion() {
                return SourceVersion.latest();
            }
        }));
        assertTrue(task.call());
        return result[0];
    }

    @Test
    void huffmanBeatsPlainVarintsByMoreThanThirtyPercent() {
        Random random = new Random(3);
        List<SubByteHuffmanEventEncoder.Event> events = new ArrayList<>();
        long varints = 0;
        for (int i = 0; i < 20_000; i++) {
            var event = new SubByteHuffmanEventEncoder.Event(random.nextInt(10) == 0 ? 200 + random.nextInt(500)
                    : random.nextInt(4), random.nextInt(10) == 0 ? 256 : 32);
            events.add(event);
            varints += KStateV2Codec.leb128(event.tickDelta()).length + KStateV2Codec.leb128(event.keyCode()).length;
        }
        byte[] packed = SubByteHuffmanEventEncoder.encode(events);
        assertEquals(events, SubByteHuffmanEventEncoder.decode(packed));
        assertTrue(packed.length * 1.3 <= varints, packed.length + " of " + varints);
        assertTrue(packed.length < events.size(), "less than a byte per event");
        var same = List.of(new SubByteHuffmanEventEncoder.Event(0, 0));
        assertEquals(same, SubByteHuffmanEventEncoder.decode(SubByteHuffmanEventEncoder.encode(same)));
        assertThrows(IllegalArgumentException.class,
                () -> SubByteHuffmanEventEncoder.decode(java.util.Arrays.copyOf(packed, packed.length / 2)));
    }

    @Test
    void exploredWorldMapStaysSmall() {
        SparseTileGrid grid = new SparseTileGrid();
        // 5 % of 4096×4096 as one explored region.
        for (int y = 100; y < 1016; y++) {
            for (int x = 200; x < 1116; x++) {
                grid.set(x, y, (byte) 1);
            }
        }
        assertTrue(grid.estimatedBytes() < 80 * 1024, "bytes " + grid.estimatedBytes());
        assertEquals(1, grid.get(200, 100));
        assertEquals(0, grid.get(199, 100));
        grid.set(300, 300, (byte) 7);
        grid.set(301, 300, (byte) 0);
        assertEquals(7, grid.get(300, 300));
        assertEquals(0, grid.get(301, 300));
        assertEquals(1, grid.get(302, 300));
        grid.set(4095, 4095, (byte) 2);
        grid.set(4095, 4095, (byte) 0);
        assertEquals(0, grid.get(4095, 4095));
    }

    @Test
    void signedReplayExportsLiveSplitTimes() throws Exception {
        byte[] replay = new ReplayBundle("p", "s", "b", new byte[0], new byte[0],
                new TreeMap<>(Map.of(7200L, 1L))).toBytes();
        KeyPair keys = Ed25519.generateKeyPair();
        var splits = List.of(new SpeedrunSplitExporter.Split("Prolog & 1", 3690));
        byte[] signature = SpeedrunSplitExporter.sign(keys.getPrivate(), replay, splits);
        String lss = SpeedrunSplitExporter.toLss(replay, splits, signature, keys.getPublic(), 60);
        assertTrue(lss.contains("<Name>Prolog &amp; 1</Name>"));
        assertTrue(lss.contains("<RealTime>00:01:01.500</RealTime>"));
        var forged = List.of(new SpeedrunSplitExporter.Split("Prolog & 1", 3000));
        assertThrows(IllegalArgumentException.class,
                () -> SpeedrunSplitExporter.toLss(replay, forged, signature, keys.getPublic(), 60));
    }

    @Test
    void tenThousandDamagedSavesOnlyRaiseTheControlledException() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        assertEquals(0, SaveSlotStressFuzzCli.run(new String[0], out), bytes.toString(StandardCharsets.UTF_8));
        assertEquals(0, SaveSlotStressFuzzCli.run(new String[] {"20000", "99"}, out));
        byte[] intact = new KStateV2Codec().encode(Map.of("a", new byte[] {1, 2}));
        assertArrayEquals(new byte[] {1, 2}, (byte[]) new KStateV2Codec().decode(intact).values().get("a"));
    }

    @Test
    void lowBatteryPausesMaintenanceButNotManualSaves() {
        BatteryAwareAutoSaveThrottler throttler = new BatteryAwareAutoSaveThrottler();
        List<String> ran = new ArrayList<>();
        throttler.power(10, false, false);
        throttler.maintenance(() -> ran.add("compact"));
        throttler.manualSave(() -> ran.add("save"));
        assertEquals(List.of("save"), ran);
        assertEquals(1, throttler.waiting());
        throttler.power(10, true, false);
        assertEquals(List.of("save", "compact"), ran);
    }
}
