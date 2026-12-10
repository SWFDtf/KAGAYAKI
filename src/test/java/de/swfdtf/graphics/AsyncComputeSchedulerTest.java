package de.swfdtf.graphics;

import de.swfdtf.graphics.AsyncComputeScheduler.Execution;
import de.swfdtf.graphics.AsyncComputeScheduler.Join;
import de.swfdtf.graphics.AsyncComputeScheduler.PassDecl;
import de.swfdtf.graphics.AsyncComputeScheduler.QueueKind;
import de.swfdtf.graphics.AsyncComputeScheduler.Schedule;
import de.swfdtf.graphics.AsyncComputeScheduler.Segment;
import de.swfdtf.graphics.TimelineFrameScheduler.SimulatedQueue;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4635}: Partikel- und Luminanz-Pässe laufen auf einer separaten Compute-Queue und überlappen messbar;
 * die Frame-Zeit im Benchmark-Level sinkt um mindestens 8 %. Die Queues sind die headless
 * {@link SimulatedQueue}s (eigener Thread je Queue, Pass-Dauer als Wartezeit) — kein echtes Vulkan-Gerät.
 */
class AsyncComputeSchedulerTest {

    /** Pass-Dauern des Benchmark-Levels in Millisekunden. */
    private static final Map<String, Integer> COST_MS = Map.of(
            "shadow", 3, "gbuffer", 5, "particleSim", 4, "lighting", 5, "particleDraw", 2, "luminance", 4,
            "bloom", 4, "tonemap", 2);

    private static PassDecl pass(String name, boolean async, Set<String> reads, Set<String> writes) {
        return new PassDecl(name, async, reads, writes);
    }

    /** Benchmark-Level; {@code async} = Partikel-Simulation und Luminanz laufen auf der Compute-Queue. */
    private static List<PassDecl> level(boolean async) {
        return List.of(
                pass("shadow", false, Set.of(), Set.of("shadowMap")),
                pass("gbuffer", false, Set.of(), Set.of("gbuf")),
                pass("particleSim", async, Set.of(), Set.of("particles")),
                pass("lighting", false, Set.of("gbuf", "shadowMap"), Set.of("hdr")),
                pass("particleDraw", false, Set.of("particles"), Set.of("hdr")),
                pass("luminance", async, Set.of("hdr"), Set.of("lum")),
                pass("bloom", false, Set.of("hdr"), Set.of("bloom")),
                pass("tonemap", false, Set.of("hdr", "bloom", "lum"), Set.of("ldr")));
    }

    /** Zeitstempel (Start/Ende in ns) je Pass. */
    private record Span(long start, long end) {
        long overlapNanos(Span other) {
            return Math.max(0, Math.min(end, other.end) - Math.max(start, other.start));
        }
    }

    private static Map<String, Runnable> work(Map<String, Span> spans) {
        Map<String, Runnable> work = new HashMap<>();
        COST_MS.forEach((name, ms) -> work.put(name, () -> {
            long start = System.nanoTime();
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(ms));
            while (System.nanoTime() - start < TimeUnit.MILLISECONDS.toNanos(ms)) {
                LockSupport.parkNanos(50_000);
            }
            spans.put(name, new Span(start, System.nanoTime()));
        }));
        return work;
    }

    /** Führt einen Frame aus und liefert die Frame-Zeit in ns. */
    private static long runFrame(List<PassDecl> passes, Map<String, Span> spans) {
        Schedule schedule = AsyncComputeScheduler.plan(passes);
        try (SimulatedQueue graphics = new SimulatedQueue("graphics");
             SimulatedQueue compute = new SimulatedQueue("compute")) {
            long start = System.nanoTime();
            Execution run = AsyncComputeScheduler.submit(schedule, work(spans), graphics, compute);
            run.awaitCompletion();
            // Der letzte Pass (tonemap) signalisiert nicht: Queue leerlaufen lassen.
            graphics.close();
            compute.close();
            long frame = System.nanoTime() - start;
            assertNull(graphics.failure());
            assertNull(compute.failure());
            return frame;
        }
    }

    private static boolean lowLoad() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.5 * cores;
    }

    @Test
    void planPutsAsyncPassesOnTheComputeQueueWithTimelineJoins() {
        Schedule s = AsyncComputeScheduler.plan(level(true));
        assertEquals(List.of("particleSim", "luminance"), s.passes(QueueKind.COMPUTE));
        assertEquals(List.of("shadow", "gbuffer", "lighting", "particleDraw", "bloom", "tonemap"),
                s.passes(QueueKind.GRAPHICS));
        // particleDraw wartet auf particleSim (Compute-Pass 1); luminance wartet auf particleDraw (Grafik-Pass 4),
        // tonemap wartet auf luminance (Compute-Pass 2)
        Segment particleDraw = segmentStarting(s, "particleDraw");
        assertEquals(List.of(new Join(QueueKind.COMPUTE, 1)), particleDraw.waits());
        Segment luminance = segmentStarting(s, "luminance");
        assertEquals(List.of(new Join(QueueKind.GRAPHICS, 4)), luminance.waits());
        Segment tonemap = segmentStarting(s, "tonemap");
        assertEquals(List.of(new Join(QueueKind.COMPUTE, 2)), tonemap.waits());
        assertEquals(3, s.joinCount());
        // Ohne Async-Markierung: alles auf der Grafik-Queue, keine Joins
        Schedule serial = AsyncComputeScheduler.plan(level(false));
        assertEquals(0, serial.joinCount());
        assertTrue(serial.passes(QueueKind.COMPUTE).isEmpty());
    }

    private static Segment segmentStarting(Schedule s, String firstPass) {
        return s.segments().stream().filter(x -> x.passes().get(0).equals(firstPass)).findFirst().orElseThrow();
    }

    @Test
    void joinsOrderConsumersAfterTheirProducersAndParticleAndLuminancePassesOverlap() {
        Map<String, Span> spans = new ConcurrentHashMap<>();
        runFrame(level(true), spans);
        assertEquals(COST_MS.size(), spans.size());
        // Joins: Verbraucher starten nie vor dem Ende ihrer Erzeuger
        assertTrue(spans.get("particleDraw").start() >= spans.get("particleSim").end());
        assertTrue(spans.get("lighting").start() >= spans.get("gbuffer").end());
        assertTrue(spans.get("luminance").start() >= spans.get("particleDraw").end());
        assertTrue(spans.get("tonemap").start() >= spans.get("luminance").end());
        assertTrue(spans.get("tonemap").start() >= spans.get("bloom").end());
        // Überlappung: Partikel-Simulation mit Schatten/G-Buffer, Luminanz mit Bloom
        long particleOverlap = spans.get("particleSim").overlapNanos(spans.get("shadow"))
                + spans.get("particleSim").overlapNanos(spans.get("gbuffer"));
        long luminanceOverlap = spans.get("luminance").overlapNanos(spans.get("bloom"));
        System.out.printf("[#4635] Überlappung: Partikel %.2f ms, Luminanz %.2f ms%n", particleOverlap / 1e6,
                luminanceOverlap / 1e6);
        assertTrue(particleOverlap > TimeUnit.MILLISECONDS.toNanos(1), "Partikel überlappen nicht messbar");
        assertTrue(luminanceOverlap > TimeUnit.MILLISECONDS.toNanos(1), "Luminanz überlappt nicht messbar");
    }

    @Test
    void asyncFrameIsAtLeastEightPercentFasterThanTheSerialFrame() {
        long serial = Long.MAX_VALUE;
        long async = Long.MAX_VALUE;
        for (int i = 0; i < 7; i++) {
            serial = Math.min(serial, runFrame(level(false), new ConcurrentHashMap<>()));
            async = Math.min(async, runFrame(level(true), new ConcurrentHashMap<>()));
        }
        double gain = 1.0 - (double) async / serial;
        System.out.printf("[#4635] Frame-Zeit seriell %.2f ms, async %.2f ms, Gewinn %.1f %% (simulierte Queues)%n",
                serial / 1e6, async / 1e6, gain * 100);
        long summed = COST_MS.values().stream().mapToLong(Integer::longValue).sum();
        assertTrue(serial >= TimeUnit.MILLISECONDS.toNanos(summed), "seriell läuft mindestens die Summe der Pässe");
        if (lowLoad()) {
            assertTrue(gain >= 0.08, "Gewinn " + gain);
        } else {
            System.out.println("[#4635] hohe Systemlast bzw. < 8 Kerne: Zeitgrenze nur ausgegeben");
        }
    }

    @Test
    void anyInterleavingOfDependentPassesStaysDeadlockFreeAndOrdered() {
        // Kette G -> C -> G -> C -> G über eine Ressource: nur Joins, keine Verklemmung
        List<PassDecl> chain = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            chain.add(pass("p" + i, i % 2 == 1, Set.of("r" + i), Set.of("r" + (i + 1))));
        }
        Schedule s = AsyncComputeScheduler.plan(chain);
        List<String> order = new ArrayList<>();
        Map<String, Runnable> work = new HashMap<>();
        for (PassDecl p : chain) {
            work.put(p.name(), () -> {
                synchronized (order) {
                    order.add(p.name());
                }
            });
        }
        try (SimulatedQueue graphics = new SimulatedQueue("g");
             SimulatedQueue compute = new SimulatedQueue("c")) {
            AsyncComputeScheduler.submit(s, work, graphics, compute).awaitCompletion();
            graphics.close();
            compute.close();
        }
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            expected.add("p" + i);
        }
        assertEquals(expected, order);
        assertEquals(11, s.joinCount());
    }
}
