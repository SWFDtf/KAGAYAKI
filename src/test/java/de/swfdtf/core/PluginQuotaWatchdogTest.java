package de.swfdtf.core;

import de.swfdtf.core.api.IsolatedPlugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #2839}: Eine Endlosschleife in einem isoliert geladenen Test-Plugin wird nach mehr als
 * 16 ms unterbrochen, das Plugin suspendiert, und der Renderloop läuft stabil weiter.
 */
class PluginQuotaWatchdogTest {

    private static final int FRAMES = 120;

    @TempDir
    Path work;

    @Test
    void endlessLoopIsInterruptedAfterSixteenMillisPluginSuspendedAndRenderLoopKeepsRunning() throws Exception {
        // Schleife ohne eigene Abbruchbedingung: endet ausschließlich durch die Unterbrechung des Wächters.
        Path evilJar = PluginTestModules.compileModuleJar(work, "plugin.spin", Map.of(
                "module-info.java", "module plugin.spin { }",
                "plugin/spin/SpinPlugin.java", PluginTestModules.pluginSource("plugin.spin", "SpinPlugin",
                        "long n = 0;\n"
                                + "while (!Thread.currentThread().isInterrupted()) { n++; }\n"
                                + "return \"unterbrochen nach \" + n;")
        ), List.of(), true);
        Path goodJar = PluginTestModules.compileModuleJar(work, "plugin.calm", Map.of(
                "module-info.java", "module plugin.calm { }",
                "plugin/calm/CalmPlugin.java", PluginTestModules.pluginSource("plugin.calm", "CalmPlugin",
                        "long h = command.hashCode();\nfor (int i = 0; i < 1000; i++) { h = h * 31 + i; }\n"
                                + "return Long.toString(h);")
        ), List.of(), true);
        Path plugins = work.resolve("plugins");
        PluginTestModules.pluginDir(plugins, "spin", "plugin.spin", "plugin.spin.SpinPlugin", "", evilJar);
        PluginTestModules.pluginDir(plugins, "calm", "plugin.calm", "plugin.calm.CalmPlugin", "", goodJar);

        EngineLogger logger = new EngineLogger();
        try (PluginModuleLayerLoader loader = new PluginModuleLayerLoader(logger);
             PluginQuotaWatchdog watchdog = new PluginQuotaWatchdog(logger)) {
            loader.loadAll(plugins);
            IsolatedPlugin spin = loader.get("spin").plugin();
            IsolatedPlugin calm = loader.get("calm").plugin();

            long[] frameNanos = new long[FRAMES];
            PluginQuotaWatchdog.TickReport firstSpin = null;
            int calmCompleted = 0;
            int spinSkipped = 0;
            long renderChecksum = 0;
            for (int frame = 0; frame < FRAMES; frame++) {
                long t0 = System.nanoTime();
                PluginQuotaWatchdog.TickReport c = watchdog.tick("calm", () -> calm.invoke("frame"));
                PluginQuotaWatchdog.TickReport s = watchdog.tick("spin", () -> spin.invoke("tick"));
                if (frame == 0) {
                    firstSpin = s;
                } else if (s.outcome() == PluginQuotaWatchdog.Outcome.SKIPPED_SUSPENDED) {
                    spinSkipped++;
                }
                if (c.outcome() == PluginQuotaWatchdog.Outcome.COMPLETED) {
                    calmCompleted++;
                }
                renderChecksum += renderFrame(frame);
                frameNanos[frame] = System.nanoTime() - t0;
            }

            assertEquals(PluginQuotaWatchdog.Outcome.CPU_BUDGET_EXCEEDED, firstSpin.outcome());
            assertTrue(firstSpin.wallNanos() > PluginQuotaWatchdog.DEFAULT_CPU_BUDGET_NANOS,
                    "Abbruch erst nach > 16 ms: " + firstSpin.wallNanos());
            assertEquals(PluginQuotaWatchdog.Status.SUSPENDED, watchdog.status("spin"));
            assertEquals(PluginQuotaWatchdog.Status.ACTIVE, watchdog.status("calm"));
            assertEquals(FRAMES - 1, spinSkipped, "suspendiertes Plugin wird nicht mehr getickt");
            assertEquals(FRAMES, calmCompleted, "andere Plugins ticken weiter");
            assertTrue(watchdog.awaitWorkerTermination("spin", 2_000), "Endlosschleife wurde unterbrochen");
            assertTrue(renderChecksum != 0);

            long maxLater = 0;
            for (int frame = 1; frame < FRAMES; frame++) {
                maxLater = Math.max(maxLater, frameNanos[frame]);
            }
            System.out.printf("#2839 Abbruch nach %.2f ms (CPU %.2f ms), Frame 0 = %.2f ms, "
                            + "max. Folgeframe = %.3f ms, harte Grenze aktiv: %b%n",
                    firstSpin.wallNanos() / 1e6, firstSpin.cpuNanos() / 1e6, frameNanos[0] / 1e6, maxLater / 1e6,
                    quietMachine());
            if (quietMachine()) {
                assertTrue(firstSpin.wallNanos() < 50_000_000L, "Renderloop höchstens kurz blockiert");
                assertTrue(maxLater < PluginQuotaWatchdog.DEFAULT_CPU_BUDGET_NANOS,
                        "Folgeframes stabil unter einem Frame-Budget: " + maxLater);
            }
        }
    }

    @Test
    void allocationBudgetSuspendsAllocatingHandler() {
        try (PluginQuotaWatchdog watchdog = new PluginQuotaWatchdog(new EngineLogger(), 2_000_000_000L,
                1L << 20)) {
            PluginQuotaWatchdog.TickReport ok = watchdog.tick("lean", () -> {
            });
            assertEquals(PluginQuotaWatchdog.Outcome.COMPLETED, ok.outcome());
            byte[][] keep = new byte[1][];
            PluginQuotaWatchdog.TickReport fat = watchdog.tick("fat", () -> keep[0] = new byte[8 << 20]);
            if (fat.allocatedBytes() >= 0) {
                assertEquals(PluginQuotaWatchdog.Outcome.HEAP_BUDGET_EXCEEDED, fat.outcome());
                assertTrue(fat.allocatedBytes() >= 8 << 20);
                assertEquals(PluginQuotaWatchdog.Status.SUSPENDED, watchdog.status("fat"));
                assertEquals(PluginQuotaWatchdog.Outcome.SKIPPED_SUSPENDED,
                        watchdog.tick("fat", () -> { }).outcome());
            }
            assertEquals(PluginQuotaWatchdog.Status.ACTIVE, watchdog.status("lean"));
            PluginQuotaWatchdog.TickReport failing = watchdog.tick("boom", () -> {
                throw new IllegalStateException("kaputt");
            });
            assertEquals(PluginQuotaWatchdog.Outcome.FAILED, failing.outcome());
            assertEquals(PluginQuotaWatchdog.Status.SUSPENDED, watchdog.status("boom"));
        }
    }

    /** Simulierte Render-Arbeit eines Frames. */
    private static long renderFrame(int frame) {
        long acc = frame;
        for (int i = 0; i < 20_000; i++) {
            acc = acc * 6364136223846793005L + 1442695040888963407L;
        }
        return acc | 1;
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}
