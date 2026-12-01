package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der Double-Buffered-World-State-Snapshots ({@code #3443}).
 */
class WorldSnapshotBufferTest {

    private static final int ENTITIES = 2_000;
    private static final int FRAMES = 10_000;

    /**
     * Akzeptanz {@code #3443}: Tearing-Test über 10.000 Frames zeigt 0 inkonsistente Transform/Sprite-Paare im
     * Render-Thread, während die Simulation parallel weitere Ticks berechnet und veröffentlicht.
     */
    @Test
    void tearingTestOverTenThousandFramesShowsZeroInconsistentTransformSpritePairs() throws Exception {
        try (EcsWorld world = new EcsWorld(ENTITIES + 16)) {
            ComponentType transform = world.floatComponent("Transform", 3);
            ComponentType sprite = world.component("Sprite", 8);
            ComponentType other = world.component("Other", 4);
            for (int i = 0; i < ENTITIES; i++) {
                if (i % 4 == 0) {
                    world.spawn(transform, sprite, other);
                } else {
                    world.spawn(transform, sprite);
                }
            }
            WorldSnapshotBuffer buffer = new WorldSnapshotBuffer(transform, sprite);
            writeTick(world, transform, sprite, 0);
            buffer.publish(world, 0);

            CountDownLatch start = new CountDownLatch(1);
            CountDownLatch renderDone = new CountDownLatch(1);
            AtomicBoolean stop = new AtomicBoolean();
            AtomicLong inconsistent = new AtomicLong();
            AtomicLong distinctTicks = new AtomicLong();
            AtomicLong simTicks = new AtomicLong();
            AtomicReference<Throwable> failure = new AtomicReference<>();

            Thread render = new Thread(() -> {
                try {
                    start.await();
                    long lastTick = -1;
                    for (int frame = 0; frame < FRAMES; frame++) {
                        try (WorldSnapshotBuffer.Snapshot snapshot = buffer.acquire()) {
                            long tick = snapshot.tick();
                            if (tick != lastTick) {
                                distinctTicks.incrementAndGet();
                                lastTick = tick;
                            }
                            if (snapshot.size() != ENTITIES) {
                                inconsistent.incrementAndGet();
                            }
                            for (int i = 0; i < snapshot.size(); i++) {
                                float x = snapshot.getFloat(transform, i, 0);
                                float y = snapshot.getFloat(transform, i, 1);
                                int frameId = snapshot.getInt(sprite, i, 0);
                                int tint = snapshot.getInt(sprite, i, 1);
                                // Paar konsistent <=> Transform und Sprite stammen aus demselben Tick.
                                if (x != (float) tick || y != (float) -tick || frameId != (int) tick
                                        || tint != (int) tick * 3) {
                                    inconsistent.incrementAndGet();
                                }
                            }
                        }
                    }
                } catch (Throwable t) {
                    failure.set(t);
                } finally {
                    renderDone.countDown();
                }
            }, "render-thread");

            Thread simulation = new Thread(() -> {
                try {
                    start.await();
                    long tick = 1;
                    while (!stop.get()) {
                        // Simulation berechnet den nächsten Tick in der Live-Welt, während gerendert wird.
                        writeTick(world, transform, sprite, tick);
                        buffer.publish(world, tick);
                        tick++;
                    }
                    simTicks.set(tick);
                } catch (Throwable t) {
                    failure.set(t);
                }
            }, "simulation-thread");

            render.start();
            simulation.start();
            start.countDown();
            assertTrue(renderDone.await(120, TimeUnit.SECONDS), "render thread finished");
            stop.set(true);
            simulation.join(10_000);

            assertNull(failure.get());
            System.out.printf("#3443 %d frames, %d distinct snapshot ticks, %d simulation ticks, %d inconsistent%n",
                    FRAMES, distinctTicks.get(), simTicks.get(), inconsistent.get());
            assertEquals(0L, inconsistent.get(), "inconsistent Transform/Sprite pairs");
            assertTrue(distinctTicks.get() > 1, "simulation published concurrently while rendering");
        }
    }

    @Test
    void snapshotBeforeFirstPublishIsEmpty() {
        try (EcsWorld world = new EcsWorld(8)) {
            ComponentType transform = world.floatComponent("Transform", 3);
            WorldSnapshotBuffer buffer = new WorldSnapshotBuffer(transform);
            try (WorldSnapshotBuffer.Snapshot snapshot = buffer.acquire()) {
                assertEquals(-1L, snapshot.tick());
                assertEquals(0, snapshot.size());
            }
        }
    }

    private static void writeTick(EcsWorld world, ComponentType transform, ComponentType sprite, long tick) {
        world.forEachChunk(ComponentType.maskOf(transform, sprite), chunk -> {
            float[] t = chunk.floatColumnForWrite(transform);
            for (int row = 0; row < chunk.size(); row++) {
                t[row * 3] = tick;
                t[row * 3 + 1] = -tick;
                t[row * 3 + 2] = 0.5f;
                chunk.setInt(sprite, row, 0, (int) tick);
                chunk.setInt(sprite, row, 1, (int) tick * 3);
            }
        });
    }
}
