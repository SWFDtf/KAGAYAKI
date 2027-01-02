package de.swfdtf.state;

import com.sun.management.ThreadMXBean;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SaveBuildingBlocksTest {

    @Test
    void internPoolShrinksDialogStateByMoreThanAThird() {
        List<String> body = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            body.addAll(List.of("speaker", "lena", "textKey", "line_" + i, "expression", "neutral"));
        }
        int plain = body.stream().mapToInt(s -> 1 + s.length()).sum();
        byte[] pooled = StringInternPoolSegment.encode(body);
        assertTrue(pooled.length <= plain * 0.65, pooled.length + " of " + plain);
        assertEquals(body, StringInternPoolSegment.decode(pooled));
        assertThrows(IllegalArgumentException.class, () -> StringInternPoolSegment.decode(new byte[] {50}));
    }

    @Test
    void countingSixtyFiveThousandFlagsTakesUnderTwoMicroseconds() {
        BitPackedFlagVector flags = new BitPackedFlagVector(65_536);
        for (int i = 0; i < 65_536; i += 3) {
            flags.set(i, true);
        }
        flags.set(0, false);
        long best = Long.MAX_VALUE;
        int sum = 0;
        for (int round = 0; round < 5_000; round++) {
            long start = System.nanoTime();
            sum += flags.cardinality();
            best = Math.min(best, System.nanoTime() - start);
        }
        assertEquals(5_000 * 21_845, sum);
        assertTrue(best < 2_000, best + " ns");
        assertTrue(flags.get(3) && !flags.get(0));
    }

    @Test
    void primitiveArraysRoundTripWithoutWrapperAllocations() {
        int[] values = new int[100_000];
        for (int i = 0; i < values.length; i++) {
            values[i] = i * 31;
        }
        ThreadMXBean bean = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        PrimitiveTypedArrayCodec.encode(values);
        long before = bean.getCurrentThreadAllocatedBytes();
        byte[] data = PrimitiveTypedArrayCodec.encode(values);
        long allocated = bean.getCurrentThreadAllocatedBytes() - before;
        // Nur das Byte-Array selbst; 100.000 Wrapper wären mindestens 1,6 MB zusätzlich.
        assertTrue(allocated < data.length + 4_096, "allocated " + allocated);
        assertArrayEquals(values, PrimitiveTypedArrayCodec.decodeInts(data));
        double[] doubles = {1.5, -2.25, Double.MIN_VALUE};
        assertArrayEquals(doubles, PrimitiveTypedArrayCodec.decodeDoubles(PrimitiveTypedArrayCodec.encode(doubles)));
    }

    @Test
    void snapshotsSurviveLaterMutation() {
        CopyOnWriteListView<String> inventory = new CopyOnWriteListView<>();
        inventory.add("apfel");
        List<String> snapshot = inventory.takeSnapshot();
        inventory.add("kamm");
        inventory.set(0, "spiegel");
        inventory.remove("spiegel");
        assertEquals(List.of("apfel"), snapshot);
        assertEquals(List.of("kamm"), inventory);
        CopyOnWriteMapView<String, Integer> stats = new CopyOnWriteMapView<>();
        stats.put("hp", 3);
        Map<String, Integer> frozen = stats.takeSnapshot();
        stats.put("hp", 1);
        stats.put("mp", 2);
        assertEquals(Map.of("hp", 3), frozen);
        assertEquals(Map.of("hp", 1, "mp", 2), stats);
        assertThrows(UnsupportedOperationException.class, () -> stats.entrySet().clear());
    }

    @Test
    void diffReportsOnlyChangedPathsInOrder() {
        Map<String, Object> a = Map.of("z", 1, "hero", Map.of("hp", 3, "name", "Lena"), "same", 4);
        Map<String, Object> b = Map.of("z", 2, "hero", Map.of("hp", 2, "name", "Lena"), "same", 4, "new", true);
        List<String> paths = StateDiffInspector.diff(a, b).stream().map(StateDiffInspector.Change::path).toList();
        assertEquals(List.of("hero.hp", "new", "z"), paths);
    }

    @Test
    void deviceWithFastClockCannotOverwriteAYoungerEvent() {
        long[] wall = {1_000_000};
        HybridLogicalClock fast = new HybridLogicalClock("a", () -> wall[0] + 7_200_000);
        HybridLogicalClock slow = new HybridLogicalClock("b", () -> wall[0]);
        HybridLogicalClock.Stamp first = fast.now();
        HybridLogicalClock.Stamp later = slow.observe(first);
        assertTrue(later.compareTo(first) > 0);
        assertTrue(slow.now().compareTo(later) > 0);
    }

    @Test
    void offlineSetAndCounterConvergeInAnyOrder() {
        ObservedRemoveSet<String> base = new ObservedRemoveSet<>();
        base.add("karte");
        ObservedRemoveSet<String> desktop = copy(base);
        ObservedRemoveSet<String> laptop = copy(base);
        desktop.add("apfel");
        desktop.remove("karte");
        laptop.add("kamm");
        laptop.add("karte");
        ObservedRemoveSet<String> one = copy(desktop);
        one.merge(laptop);
        ObservedRemoveSet<String> two = copy(laptop);
        two.merge(desktop);
        two.merge(desktop);
        assertEquals(Set.of("apfel", "kamm", "karte"), one.elements());
        assertEquals(one.elements(), two.elements());

        PnCounterStateValue pc = new PnCounterStateValue();
        PnCounterStateValue mac = new PnCounterStateValue();
        pc.add("desktop", 30);
        mac.add("laptop", 20);
        pc.merge(mac);
        pc.merge(mac);
        assertEquals(50, pc.value());
        pc.add("desktop", -5);
        assertEquals(45, pc.value());
    }

    private static ObservedRemoveSet<String> copy(ObservedRemoveSet<String> source) {
        ObservedRemoveSet<String> copy = new ObservedRemoveSet<>();
        copy.merge(source);
        return copy;
    }

    @Test
    void noncesNeverRepeatAndRandomStreamsStayApart() {
        PerSlotNonceGenerator nonces = new PerSlotNonceGenerator(new SecureRandom());
        Set<ByteBuffer> seen = java.util.stream.IntStream.range(0, 100_000)
                .mapToObj(i -> ByteBuffer.wrap(nonces.next())).collect(Collectors.toSet());
        assertEquals(100_000, seen.size());
        assertEquals(PerSlotNonceGenerator.LENGTH, nonces.next().length);

        PrngStreamIsolator sparse = new PrngStreamIsolator(42);
        PrngStreamIsolator dense = new PrngStreamIsolator(42);
        for (int tick = 0; tick < 1_000; tick++) {
            sparse.stream("particles").nextLong();
            for (int i = 0; i < 20; i++) {
                dense.stream("particles").nextLong();
            }
            assertEquals(sparse.stream("story").nextLong(), dense.stream("story").nextLong());
        }
    }

    @Test
    void nanIsNamedBeforeItReachesASnapshot() {
        Map<String, Object> state = Map.of("hero", Map.of("stats", List.of(1.0, 2.0, Double.NaN)));
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> FloatingPointStateSanitizer.requireFinite(state));
        assertTrue(error.getMessage().contains("hero.stats[2]"), error.getMessage());
        FloatingPointStateSanitizer.requireFinite(Map.of("x", 1.0));
    }

    @Test
    void freshProjectWithFiveHundredDefaultsSavesAlmostNothing() {
        Map<String, Object> defaults = new LinkedHashMap<>();
        for (int i = 0; i < 500; i++) {
            defaults.put("flag_" + i, i % 2 == 0 ? Boolean.FALSE : Integer.valueOf(i));
        }
        assertTrue(DefaultValueOmissionEncoder.encode(defaults, defaults).length < 128);
        Map<String, Object> changed = new LinkedHashMap<>(defaults);
        changed.put("flag_0", true);
        changed.put("flag_1", -7);
        changed.put("flag_2", 5_000_000_000L);
        changed.put("flag_3", 0.5);
        changed.put("flag_4", "ja");
        changed.put("flag_5", null);
        byte[] body = DefaultValueOmissionEncoder.encode(defaults, changed);
        assertEquals(changed, DefaultValueOmissionEncoder.decode(defaults, body));
    }
}
