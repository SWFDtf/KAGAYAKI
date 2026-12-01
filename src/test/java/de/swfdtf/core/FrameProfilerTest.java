package de.swfdtf.core;

import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.management.ManagementFactory;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link FrameProfiler} ({@code #3446}).
 */
class FrameProfilerTest {

    private static final int MARKERS_PER_FRAME = 10_000;
    private static final long BUDGET_NANOS = 50_000L;

    /**
     * Akzeptanz: 10.000 Scope-Marker pro Frame verursachen &lt; 0,05 ms Overhead und 0 Heap-Allokationen.
     * Zeit als best-of-N (harte Grenze nur auf ruhiger Maschine mit ≥ 8 Kernen), Allokationen per
     * {@code ThreadMXBean#getCurrentThreadAllocatedBytes()} über 1000 warme Frames.
     */
    @Test
    void tenThousandMarkersPerFrameUnderFiftyMicrosAndZeroAllocations() {
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        try (FrameProfiler profiler = new FrameProfiler()) {
            int marker = profiler.registerMarker("update");
            for (int i = 0; i < 3_000; i++) {
                runFrame(profiler, marker);
            }
            // Kalibrierung: Kosten der Messung selbst
            long c0 = threads.getCurrentThreadAllocatedBytes();
            long c1 = threads.getCurrentThreadAllocatedBytes();
            long calibration = c1 - c0;

            long best = Long.MAX_VALUE;
            long allocated = 0L;
            for (int run = 0; run < 1000; run++) {
                long a0 = threads.getCurrentThreadAllocatedBytes();
                long t0 = System.nanoTime();
                runFrame(profiler, marker);
                long dt = System.nanoTime() - t0;
                long a1 = threads.getCurrentThreadAllocatedBytes();
                allocated += Math.max(0L, a1 - a0 - calibration);
                best = Math.min(best, dt);
            }
            assertEquals(2 * MARKERS_PER_FRAME, profiler.lastFrameEventCount());
            assertEquals(0L, allocated, "Heap-Allokationen im Marker-Pfad");
            System.out.printf("FrameProfiler: 10.000 Scopes/Frame best-of-1000 = %d ns (%.4f ms)%n",
                    best, best / 1e6);
            if (quietMachine()) {
                assertTrue(best < BUDGET_NANOS, "Overhead " + best + " ns ≥ 50.000 ns");
            }
        }
    }

    private static void runFrame(FrameProfiler profiler, int marker) {
        profiler.beginFrame();
        for (int i = 0; i < MARKERS_PER_FRAME; i++) {
            profiler.begin(marker);
            profiler.end(marker);
        }
        profiler.endFrame();
    }

    @Test
    void nestedScopesAreRecordedInOrderAndAutoExportedToJfr(@TempDir Path dir) throws Exception {
        try (FrameProfiler profiler = new FrameProfiler(FrameProfiler.ClockMode.PRECISE, 64);
             Recording recording = new Recording()) {
            int frame = profiler.registerMarker("frame");
            int physics = profiler.registerMarker("physics");
            recording.enable("de.swfdtf.ProfilerScope");
            recording.start();
            profiler.beginFrame();
            try (FrameProfiler.Scope outer = profiler.scope(frame)) {
                try (FrameProfiler.Scope inner = profiler.scope(physics)) {
                    Thread.onSpinWait();
                }
            }
            assertEquals(4, profiler.endFrame());
            assertEquals(frame, profiler.lastFrameMarker(0));
            assertFalse(profiler.lastFrameIsEnd(0));
            assertEquals(physics, profiler.lastFrameMarker(2));
            assertTrue(profiler.lastFrameIsEnd(2));
            assertTrue(profiler.lastFrameNanos(3) >= profiler.lastFrameNanos(0));
            recording.stop();
            // endFrame() hat automatisch exportiert; ohne aktive Aufzeichnung erzeugt der Export nichts
            assertEquals(0, profiler.exportLastFrameToJfr());
            Path file = dir.resolve("scopes.jfr");
            recording.dump(file);
            List<RecordedEvent> events = RecordingFile.readAllEvents(file).stream()
                    .filter(e -> e.getEventType().getName().equals("de.swfdtf.ProfilerScope")).toList();
            assertEquals(2, events.size());
            assertEquals("physics", events.get(0).getString("marker"));
            assertEquals(1, events.get(0).getInt("depth"));
            assertEquals("frame", events.get(1).getString("marker"));
        }
    }

    @Test
    void ringOverflowKeepsNewestEventsAndCountsDropped() {
        try (FrameProfiler profiler = new FrameProfiler(FrameProfiler.ClockMode.PRECISE, 8)) {
            int m = profiler.registerMarker("m");
            profiler.beginFrame();
            for (int i = 0; i < 10; i++) {
                profiler.begin(m);
                profiler.end(m);
            }
            assertEquals(8, profiler.endFrame());
            assertEquals(12, profiler.droppedEvents());
        }
    }

    @Test
    void framesStreamOverSocketInDocumentedFormat() throws Exception {
        try (FrameProfiler profiler = new FrameProfiler(FrameProfiler.ClockMode.PRECISE, 64);
             ServerSocketChannel server = ServerSocketChannel.open()) {
            server.bind(new InetSocketAddress("127.0.0.1", 0));
            int m = profiler.registerMarker("render");
            profiler.beginFrame();
            profiler.begin(m);
            profiler.end(m);
            profiler.endFrame();
            try (SocketChannel client = SocketChannel.open(server.getLocalAddress());
                 SocketChannel accepted = server.accept()) {
                int written = profiler.streamLastFrame(client);
                assertEquals(16 + 2 * 12, written);
                ByteBuffer in = ByteBuffer.allocate(written).order(ByteOrder.LITTLE_ENDIAN);
                while (in.hasRemaining()) {
                    accepted.read(in);
                }
                in.flip();
                assertEquals(FrameProfiler.STREAM_MAGIC, in.getInt());
                assertEquals(0L, in.getLong());
                assertEquals(2, in.getInt());
                assertEquals(m << 1, in.getInt());
                in.getLong();
                assertEquals((m << 1) | 1, in.getInt());
            }
        }
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}
