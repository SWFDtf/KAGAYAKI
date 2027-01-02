package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.ref.WeakReference;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des isolierten {@code URLClassLoader}-Hot-Reloads für kompilierte {@code .vjava}-Systeme ({@code #3454}).
 */
class HotReloadableSystemLoaderTest {

    private static String movementScript(float speedMultiplier) {
        return String.join("\n",
                "@EcsSystem(\"Movement\")",
                "@Query(all = {\"Position\", \"Velocity\"})",
                "@Read({\"Velocity\"})",
                "@Write({\"Position\"})",
                "@->{",
                "    query.forEachChunk(chunk -> {",
                "        float[] p = chunk.floatColumnForWrite(Position);",
                "        float[] v = chunk.floatColumn(Velocity);",
                "        for (int i = 0; i < chunk.size() * 2; i++) {",
                "            p[i] += v[i] * (float) deltaSeconds * " + speedMultiplier + "f;",
                "        }",
                "    });",
                "}<<",
                "");
    }

    /**
     * Akzeptanz {@code #3454}: Austausch eines kompilierten {@code .vjava}-Systems im laufenden Frame erfolgt über
     * einen isolierten {@link URLClassLoader} in &lt; 5 ms ohne Verlust von Entity-Zuständen.
     */
    @Test
    void inFrameHotReloadSwapsSystemUnderFiveMillisWithoutLosingEntityState(@TempDir Path tempDir) throws Exception {
        VJavaSystemCompiler.CompiledSystems v1 = VJavaSystemCompiler.compile("move", movementScript(1.0f));
        VJavaSystemCompiler.CompiledSystems v2 = VJavaSystemCompiler.compile("move", movementScript(3.0f));
        Path dirV1 = HotReloadableSystemLoader.stageClasses(v1, tempDir.resolve("v1"));
        Path dirV2 = HotReloadableSystemLoader.stageClasses(v2, tempDir.resolve("v2"));

        // Warmup des URLClassLoader-Ladepfads auf separatem Loader, damit Klassenlader-Infrastruktur warm ist.
        try (HotReloadableSystemLoader warmup = new HotReloadableSystemLoader()) {
            warmup.reloadFromDirectory(dirV1, v1.factoryClass());
            warmup.reloadFromDirectory(dirV2, v2.factoryClass());
        }

        try (EcsWorld world = new EcsWorld(2_048);
             HotReloadableSystemLoader loader = new HotReloadableSystemLoader()) {
            ComponentType pos = world.floatComponent("Position", 2);
            ComponentType vel = world.floatComponent("Velocity", 2);
            ComponentType hp = world.component("Health", Integer.BYTES);

            long[] entities = new long[1_000];
            for (int i = 0; i < entities.length; i++) {
                long e = world.spawn(pos, vel, hp);
                entities[i] = e;
                world.setFloat(e, pos, 0, i * 1.0f);
                world.setFloat(e, pos, 1, -i * 1.0f);
                world.setFloat(e, vel, 0, 2.0f);
                world.setFloat(e, vel, 1, -4.0f);
                world.setInt(e, hp, 0, 500 + i);
            }

            PhasePipeline pipeline = new PhasePipeline();
            AtomicInteger inputTicks = new AtomicInteger();
            pipeline.add(SystemPhase.INPUT, new EcsSystem() {
                @Override
                public void update(EcsWorld w, double dt) {
                    inputTicks.incrementAndGet();
                }

                @Override
                public String name() {
                    return "InputStub";
                }
            });

            loader.attach(pipeline, SystemPhase.LOGIC);
            loader.reloadFromDirectory(dirV1, v1.factoryClass());
            URLClassLoader firstLoader = loader.currentClassLoader();
            assertEquals(1, loader.generation());

            // Frame 1 läuft mit v1 (Faktor 1.0, dt = 0.5 -> dx = +1.0, dy = -2.0).
            pipeline.runSequential(world, 0.5);
            assertEquals(1.0f, world.getFloat(entities[0], pos, 0), 1e-5f);
            assertEquals(-2.0f, world.getFloat(entities[0], pos, 1), 1e-5f);

            // Frame 2: Austausch erfolgt IM LAUFENDEN FRAME an der INPUT-Barriere vor LOGIC!
            AtomicLong swapNanos = new AtomicLong(-1L);
            pipeline.onBarrier((phase, flushed, spawned) -> {
                if (phase == SystemPhase.INPUT && inputTicks.get() == 2) {
                    long t0 = System.nanoTime();
                    loader.reloadFromDirectory(dirV2, v2.factoryClass());
                    swapNanos.set(System.nanoTime() - t0);
                }
            });

            pipeline.runSequential(world, 0.5);

            assertNotSame(firstLoader, loader.currentClassLoader(), "must load generation 2 in a fresh URLClassLoader");
            assertEquals(2, loader.generation());
            assertTrue(swapNanos.get() >= 0L, "in-frame swap must have executed");
            System.out.printf("[#3454] in-frame URLClassLoader hot-reload: %.3f ms%n", swapNanos.get() / 1_000_000.0);
            assertTrue(swapNanos.get() < 5_000_000L,
                    "in-frame system swap must complete in < 5 ms, took " + (swapNanos.get() / 1_000_000.0) + " ms");

            // Frame 2 hat bereits v2 (Faktor 3.0 -> dx = +3.0, dy = -6.0) angewendet; alle Entity-Daten erhalten.
            assertEquals(entities.length, world.entityCount());
            for (int i = 0; i < entities.length; i++) {
                long e = entities[i];
                assertEquals(i + 4.0f, world.getFloat(e, pos, 0), 1e-4f, "Position.x preserved & updated for " + i);
                assertEquals(-i - 8.0f, world.getFloat(e, pos, 1), 1e-4f, "Position.y preserved & updated for " + i);
                assertEquals(2.0f, world.getFloat(e, vel, 0), 1e-5f);
                assertEquals(500 + i, world.getInt(e, hp, 0), "Health preserved for " + i);
            }
        }
    }

    /**
     * Akzeptanz {@code #3454} (Memory-Leak-Freiheit): Nach dem Austausch sind vorherige {@link URLClassLoader} und
     * deren {@link EcsQuery}-Abonnements vollständig über den Garbage Collector freigegeben.
     */
    @Test
    void previousUrlClassLoadersAndQueriesAreGarbageCollectedAfterHotReload(@TempDir Path tempDir) throws Exception {
        VJavaSystemCompiler.CompiledSystems v1 = VJavaSystemCompiler.compile("leaktest", movementScript(1.0f));
        VJavaSystemCompiler.CompiledSystems v2 = VJavaSystemCompiler.compile("leaktest", movementScript(2.0f));
        Path dirV1 = HotReloadableSystemLoader.stageClasses(v1, tempDir.resolve("g1"));
        Path dirV2 = HotReloadableSystemLoader.stageClasses(v2, tempDir.resolve("g2"));

        try (EcsWorld world = new EcsWorld(128);
             HotReloadableSystemLoader loader = new HotReloadableSystemLoader()) {
            ComponentType pos = world.floatComponent("Position", 2);
            ComponentType vel = world.floatComponent("Velocity", 2);
            world.spawn(pos, vel);

            PhasePipeline pipeline = new PhasePipeline();
            loader.attach(pipeline, SystemPhase.LOGIC);

            WeakReference<URLClassLoader> oldLoaderRef = loadAndRunOnce(loader, pipeline, world, dirV1,
                    v1.factoryClass());

            // Mehrmals austauschen, sodass keine Referenzen auf Generation 1 verbleiben.
            for (int gen = 0; gen < 4; gen++) {
                loader.reloadFromDirectory(dirV2, v2.factoryClass());
                pipeline.runSequential(world, 0.016);
            }

            boolean collected = awaitGc(oldLoaderRef);
            assertTrue(collected, "replaced URLClassLoader must be garbage-collected (no ClassLoader leak)");
            assertNull(oldLoaderRef.get());
            assertTrue(world.liveQueryCount() <= 1,
                    "replaced systems must not leak EcsQuery subscriptions, live=" + world.liveQueryCount());
        }
    }

    @Test
    void failedReloadKeepsPreviousSystemRunningAtomically(@TempDir Path tempDir) throws Exception {
        VJavaSystemCompiler.CompiledSystems v1 = VJavaSystemCompiler.compile("safe", movementScript(1.0f));
        Path dirV1 = HotReloadableSystemLoader.stageClasses(v1, tempDir.resolve("v1"));
        Path emptyDir = tempDir.resolve("empty");
        Files.createDirectories(emptyDir);

        try (EcsWorld world = new EcsWorld(64);
             HotReloadableSystemLoader loader = new HotReloadableSystemLoader()) {
            ComponentType pos = world.floatComponent("Position", 2);
            ComponentType vel = world.floatComponent("Velocity", 2);
            long e = world.spawn(pos, vel);
            world.setFloat(e, vel, 0, 10.0f);

            PhasePipeline pipeline = new PhasePipeline();
            loader.attach(pipeline, SystemPhase.LOGIC);
            loader.reloadFromDirectory(dirV1, v1.factoryClass());

            assertThrows(IllegalStateException.class,
                    () -> loader.reloadFromDirectory(emptyDir, v1.factoryClass()));

            assertEquals(1, loader.generation());
            pipeline.runSequential(world, 1.0);
            assertEquals(10.0f, world.getFloat(e, pos, 0), 1e-5f);
        }
    }

    private static WeakReference<URLClassLoader> loadAndRunOnce(HotReloadableSystemLoader loader,
                                                                PhasePipeline pipeline, EcsWorld world,
                                                                Path dir, String factoryClass) {
        loader.reloadFromDirectory(dir, factoryClass);
        pipeline.runSequential(world, 0.016);
        return new WeakReference<>(loader.currentClassLoader());
    }

    private static boolean awaitGc(WeakReference<?> ref) throws InterruptedException {
        for (int attempt = 0; attempt < 40; attempt++) {
            System.gc();
            if (ref.get() == null) {
                return true;
            }
            byte[] pressure = new byte[512 * 1024];
            if (pressure[0] == 1) {
                return false;
            }
            Thread.sleep(25);
        }
        return ref.get() == null;
    }
}
