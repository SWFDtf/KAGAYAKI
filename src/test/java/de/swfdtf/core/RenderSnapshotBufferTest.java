package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link RenderSnapshotBuffer} und {@link RenderSnapshot} ({@code #1623}).
 */
class RenderSnapshotBufferTest {

    private static final int MAX_INSTANCES = 4096;
    private static final int STRESS_FRAMES = 1000;
    /** Frames, die der Render-Thread vor Beginn der Allokationsmessung verarbeitet (Klassenladen, JIT). */
    private static final int WARMUP_FRAMES = 50;

    /** Vom Simulations-Thread mutierte 3D-Szene (Struktur und Transformationen ändern sich jeden Tick). */
    private static final class MutableScene {
        private final float[] x = new float[MAX_INSTANCES];
        private final float[] y = new float[MAX_INSTANCES];
        private final int[] mesh = new int[MAX_INSTANCES];
        private int count;

        void step(long tick) {
            count = 1000 + (int) ((tick * 37) % 3000);
            for (int i = 0; i < count; i++) {
                x[i] = tick * 0.5f + i;
                y[i] = (float) tick;
                mesh[i] = (int) ((i + tick) % 17);
            }
        }
    }

    /** Ergebnis des Render-Threads; nur primitive Felder, damit der Render-Pfad nichts allokiert. */
    private static final class RenderStats {
        private long framesRendered;
        private long lastFrame = -1;
        private long checksumFailures;
        private long tornInstances;
        private long nonMonotonic;
        private long allocatedBytes = -1;
        private long allocationBaseline = -1;
        private double accumulator;
        private com.sun.management.ThreadMXBean mx;
    }

    @Test
    void thousandFrameStressTestHasNoDataRacesAndNoRenderPathAllocations() throws Exception {
        RenderSnapshotBuffer buffer = new RenderSnapshotBuffer(MAX_INSTANCES);
        AtomicBoolean simulationDone = new AtomicBoolean();
        RenderStats stats = new RenderStats();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch renderReady = new CountDownLatch(1);

        Thread render = new Thread(() -> {
            try {
                com.sun.management.ThreadMXBean mx =
                        (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
                // Messaufruf vorwärmen, damit seine eigene Erstinitialisierung nicht mitgezählt wird.
                for (int i = 0; i < 3; i++) {
                    mx.getCurrentThreadAllocatedBytes();
                }
                stats.mx = mx;
                renderReady.countDown();
                renderLoop(buffer, simulationDone, stats);
                stats.allocatedBytes = mx.getCurrentThreadAllocatedBytes() - stats.allocationBaseline;
            } catch (Throwable t) {
                failure.set(t);
            }
        }, "render-thread");
        render.start();
        assertTrue(renderReady.await(10, TimeUnit.SECONDS));

        MutableScene scene = new MutableScene();
        float[] model = new float[16];
        float[] view = new float[16];
        float[] proj = new float[16];
        for (long tick = 0; tick < STRESS_FRAMES; tick++) {
            scene.step(tick);
            RenderSnapshot.Writer writer = buffer.beginWrite(tick);
            view[0] = tick;
            proj[0] = -tick;
            writer.setCamera(view, proj);
            for (int i = 0; i < scene.count; i++) {
                model[0] = 1.0f;
                model[5] = 1.0f;
                model[10] = 1.0f;
                model[12] = scene.x[i];
                model[13] = scene.y[i];
                model[14] = i;
                model[15] = 1.0f;
                writer.addInstance(tick * 100_000L + i, scene.mesh[i], i & 7, model);
            }
            buffer.publish();
            // Die Szene wird sofort weiter mutiert, während der Render-Thread den Snapshot liest.
            scene.step(tick + 7);
        }
        simulationDone.set(true);
        render.join(30_000);
        assertFalse(render.isAlive());
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }

        System.out.printf("RenderSnapshot: %d Frames gerendert (%d gemessen), %d Writer-Wartefälle, "
                + "%d Byte im Render-Pfad%n",
                stats.framesRendered, stats.framesRendered - WARMUP_FRAMES, buffer.writerWaits(), stats.allocatedBytes);
        assertEquals(STRESS_FRAMES - 1, stats.lastFrame, "letzter Frame muss gerendert werden");
        assertTrue(stats.framesRendered > WARMUP_FRAMES + 100, "zu wenige gemessene Render-Frames");
        assertEquals(0, stats.checksumFailures, "Prüfsummenfehler = Data-Races");
        assertEquals(0, stats.tornInstances, "zerrissene Instanzen = Data-Races");
        assertEquals(0, stats.nonMonotonic);
        assertEquals(0, stats.allocatedBytes, "Heap-Allokationen im Render-Pfad");
        assertTrue(stats.accumulator != 0.0);
    }

    private static void renderLoop(RenderSnapshotBuffer buffer, AtomicBoolean simulationDone, RenderStats stats) {
        while (true) {
            boolean done = simulationDone.get();
            RenderSnapshot s = buffer.acquire();
            if (s != null && s.frameIndex() != stats.lastFrame) {
                consume(s, stats);
            }
            if (s != null) {
                buffer.release(s);
            }
            if (done && stats.lastFrame == STRESS_FRAMES - 1) {
                return;
            }
            Thread.onSpinWait();
        }
    }

    private static void consume(RenderSnapshot s, RenderStats stats) {
        long frame = s.frameIndex();
        if (frame <= stats.lastFrame) {
            stats.nonMonotonic++;
        }
        long tick = s.simulationTick();
        if (s.viewMatrix(0) != (float) tick || s.projectionMatrix(0) != (float) -tick) {
            stats.tornInstances++;
        }
        int expectedCount = 1000 + (int) ((tick * 37) % 3000);
        if (s.instanceCount() != expectedCount) {
            stats.tornInstances++;
        }
        for (int i = 0; i < s.instanceCount(); i++) {
            if (s.entityId(i) != tick * 100_000L + i
                    || s.meshId(i) != (int) ((i + tick) % 17)
                    || s.materialId(i) != (i & 7)
                    || s.modelMatrix(i, 12) != tick * 0.5f + i
                    || s.modelMatrix(i, 13) != (float) tick
                    || s.modelMatrix(i, 14) != i) {
                stats.tornInstances++;
            }
            stats.accumulator += s.modelMatrix(i, 12);
        }
        if (!s.verifyChecksum()) {
            stats.checksumFailures++;
        }
        stats.lastFrame = frame;
        stats.framesRendered++;
        if (stats.framesRendered == WARMUP_FRAMES) {
            stats.allocationBaseline = stats.mx.getCurrentThreadAllocatedBytes();
        }
    }

    @Test
    void writerWaitsWhileRenderThreadHoldsTheTargetSlot() throws Exception {
        RenderSnapshotBuffer buffer = new RenderSnapshotBuffer(4);
        assertNull(buffer.acquire());
        buffer.beginWrite(0).addInstance(1, 2, 3, new float[16]);
        buffer.publish();
        RenderSnapshot held = buffer.acquire();
        assertEquals(0, held.frameIndex());
        buffer.beginWrite(1);
        buffer.publish();
        // Frame 2 müsste in den gehaltenen Slot schreiben: der Writer muss warten.
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch written = new CountDownLatch(1);
        Thread sim = new Thread(() -> {
            started.countDown();
            buffer.beginWrite(2).addInstance(9, 9, 9, new float[16]);
            buffer.publish();
            written.countDown();
        });
        sim.start();
        assertTrue(started.await(5, TimeUnit.SECONDS));
        assertFalse(written.await(200, TimeUnit.MILLISECONDS),
                "Writer darf den gehaltenen Snapshot nicht überschreiben");
        assertEquals(1, held.instanceCount());
        assertEquals(1L, held.entityId(0));
        assertTrue(held.verifyChecksum());
        buffer.release(held);
        assertTrue(written.await(5, TimeUnit.SECONDS));
        sim.join();
        RenderSnapshot latest = buffer.acquire();
        assertSame(held, latest);
        assertEquals(2, latest.frameIndex());
        assertEquals(9L, latest.entityId(0));
        buffer.release(latest);
    }

    @Test
    void publishedSnapshotsAreImmutableAndProtocolIsEnforced() {
        RenderSnapshotBuffer buffer = new RenderSnapshotBuffer(1);
        RenderSnapshot.Writer writer = buffer.beginWrite(5);
        assertThrows(IllegalStateException.class, () -> buffer.beginWrite(6));
        writer.addInstance(1, 1, 1, new float[16]);
        assertThrows(IllegalStateException.class, () -> writer.addInstance(2, 2, 2, new float[16]));
        buffer.publish();
        assertThrows(IllegalStateException.class, buffer::publish);
        assertThrows(IllegalStateException.class, () -> writer.addInstance(3, 3, 3, new float[16]));
        RenderSnapshot s = buffer.acquire();
        assertEquals(5, s.simulationTick());
        assertEquals(1.0f, s.viewMatrix(0));
        assertEquals(1.0f, s.projectionMatrix(15));
        assertThrows(IllegalStateException.class, buffer::acquire);
        assertThrows(IndexOutOfBoundsException.class, () -> s.entityId(1));
        buffer.release(s);
        assertThrows(IllegalStateException.class, () -> buffer.release(s));
    }
}
