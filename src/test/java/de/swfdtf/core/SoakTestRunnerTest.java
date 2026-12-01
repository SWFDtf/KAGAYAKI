package de.swfdtf.core;

import de.swfdtf.graphics.ParticleSystem;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.math.ScreenShake;
import de.swfdtf.math.Transform2D;
import de.swfdtf.state.HistoryLog;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für den deterministischen Soak- und Stress-Test-Runner ({@code #3233}).
 */
class SoakTestRunnerTest {

    @TempDir
    Path savesDir;

    @Test
    void hundredThousandTicksWithSceneSwitchesAutoSavesAndParticlesHaveNearZeroHeapSlope() throws IOException {
        SaveManager saveManager = new SaveManager(savesDir, SaveManager.DEFAULT_AUTO_SAVE_SLOTS);
        SceneGraph sceneGraph = new SceneGraph();
        ParticleSystem particles = new ParticleSystem();
        SoakTestRunner.SoakWorkload workload = new SoakTestRunner.SoakWorkload() {
            private int currentScene;
            private long totalTicks;

            {
                applyScene(0);
            }

            private void applyScene(int sceneIndex) {
                currentScene = sceneIndex;
                sceneGraph.clearAll();
                particles.clearEmitters();
                Random rng = new Random(3233L + sceneIndex * 97L);
                particles.addEmitter(ParticleSystem.snowBlossom(48, 85.0f, 12.0f, rng));
                particles.attachToForeground(sceneGraph);
                for (int i = 0; i < 6; i++) {
                    SceneNode sprite = new SceneNode("char_" + sceneIndex + "_" + i);
                    sprite.setTransform(new Transform2D().setXpos(150.0f * i).setYpos(200.0f));
                    sprite.setSize(128.0f, 256.0f);
                    sceneGraph.addNode(SceneGraph.LAYER_MASTER, sprite);
                }
                sceneGraph.setScreenShake(ScreenShake.custom(2.0f, 2.0f, 5.0f, 20.0f, 0.15f));
            }

            @Override
            public void onTick(long tick, double dt) {
                totalTicks++;
                sceneGraph.update((float) dt);
                particles.update(dt);
            }

            @Override
            public void onSceneSwitch(long tick, int sceneIndex) {
                applyScene(sceneIndex);
            }

            @Override
            public void onAutoSave(long tick, int saveIndex) {
                Map<String, Object> vars = new LinkedHashMap<>();
                vars.put("scene", currentScene);
                vars.put("tick", tick);
                vars.put("saveIndex", saveIndex);
                vars.put("particleCount", particles.getTotalParticleCount());

                SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata(
                        SaveManager.AUTO_SAVE_PREFIX + "1",
                        "Soak Auto " + saveIndex,
                        Instant.ofEpochSecond(1_700_000_000L + tick),
                        "scene_" + currentScene,
                        "Tick " + tick,
                        tick / 60.0,
                        "1.0.0",
                        0,
                        0,
                        new byte[0]
                );
                List<HistoryLog.HistoryEntry> history = List.of(
                        new HistoryLog.HistoryEntry(tick, 1L, "Hero", "Line " + saveIndex, "#FFFFFF",
                                "scene_" + currentScene, null, Instant.ofEpochSecond(1_700_000_000L + tick))
                );
                SaveSlotData data = new SaveSlotData(meta, vars, null, history, null);
                try {
                    saveManager.autoSave(data);
                } catch (IOException ex) {
                    throw new UncheckedIOException(ex);
                }
            }

            @Override
            public long stateHash() {
                return totalTicks * 1315423911L ^ currentScene;
            }
        };

        SoakTestRunner.Config config = SoakTestRunner.Config.defaultHundredThousand();
        SoakTestRunner.SoakReport report = SoakTestRunner.run(config, workload);

        assertEquals(100_000L, report.totalTicks());
        assertEquals(99, report.sceneSwitches());
        assertEquals(39, report.autoSaves());
        assertTrue(report.samples().size() >= 9, "Zu wenige Heap-Proben: " + report.samples().size());
        assertTrue(Math.abs(report.heapSlopeMbPerHour()) < 5.0,
                "Unerwartete Heap-Steigung: " + report.heapSlopeMbPerHour() + " MB/h");
        assertNotNull(saveManager.loadSlot(SaveManager.AUTO_SAVE_PREFIX + "1"));

        System.out.printf("SOAK #3233: ticks=%d, scenes=%d, saves=%d, slope=%.4f MB/h, mean=%.4f ms, p99=%.4f ms%n",
                report.totalTicks(), report.sceneSwitches(), report.autoSaves(),
                report.heapSlopeMbPerHour(), report.meanTickMs(), report.p99TickMs());
    }

    @Test
    void syntheticMemoryLeakIsDetectedWithHighPositiveSlope() {
        List<byte[]> leaked = new ArrayList<>();
        SoakTestRunner.Config config = new SoakTestRunner.Config(
                5_000L, 1.0 / 60.0, 500L, 500L, 0L, 0L, true
        );
        SoakTestRunner.SoakReport report = SoakTestRunner.run(config, (tick, dt) -> leaked.add(new byte[4096]));
        assertTrue(report.heapSlopeMbPerHour() > 100.0,
                "Erwartete positive Leak-Steigung > 100 MB/h, erhalten: " + report.heapSlopeMbPerHour());
        assertEquals(5_000, leaked.size());
    }

    @Test
    void defaultSceneAndParticleWorkloadIsDeterministicAcrossRuns() {
        SoakTestRunner.Config config = new SoakTestRunner.Config(
                2_000L, 1.0 / 60.0, 200L, 600L, 500L, 1_000L, false
        );
        SoakTestRunner.SoakReport first = SoakTestRunner.run(
                config, SoakTestRunner.createDefaultSceneParticleWorkload(42L));
        SoakTestRunner.SoakReport second = SoakTestRunner.run(
                config, SoakTestRunner.createDefaultSceneParticleWorkload(42L));
        assertEquals(first.finalStateHash(), second.finalStateHash());
        assertEquals(first.sceneSwitches(), second.sceneSwitches());
    }
}
