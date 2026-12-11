package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #4843}. */
class CpuEmitterExecutorTest {

    private static EmitterAsset asset(int max, float lifetime) {
        return new EmitterAsset("cpu", VfxSimTarget.CPU, 1, max, 10f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(0f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of("min", new VfxParam.FloatValue(lifetime),
                        "max", new VfxParam.FloatValue(lifetime))),
                VfxModule.of(VfxModuleType.INIT_VELOCITY_CONE),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
                VfxModule.of(VfxModuleType.UPDATE_DRAG),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }

    @Test
    void reportsCollisionsAndDeathsAsScriptEvents() {
        CpuEmitterExecutor emitter = new CpuEmitterExecutor(asset(10, 3f), 1);
        emitter.addPlane(0f, 1f, 0f, 0f, 0.5f);
        List<Integer> hits = new ArrayList<>();
        List<Integer> deaths = new ArrayList<>();
        emitter.setListener((kind, id, x, y, z, speed) -> {
            if (kind == CpuParticleListener.Kind.COLLISION) {
                assertEquals(0f, y, 1e-5f);
                assertTrue(speed > 0f);
                hits.add(id);
            } else {
                deaths.add(id);
            }
        });
        assertEquals(10, emitter.emit(50, 0f, 1f, 0f));
        float[] positions = new float[30];
        for (int i = 0; i < 200; i++) {
            emitter.update(1f / 60f);
            int n = emitter.writePositions(positions);
            for (int p = 0; p < n; p++) {
                assertTrue(positions[p * 3 + 1] >= -1e-5f, "nie unter der Ebene");
            }
        }
        assertEquals(10, hits.stream().distinct().count(), "jedes Partikel prallt auf");
        assertEquals(10, deaths.stream().distinct().count());
        assertEquals(0, emitter.count());
        assertEquals(0, emitter.droppedEvents());
    }

    @Test
    void spawnsFromRateAndBurstModules() {
        EmitterAsset burst = new EmitterAsset("b", VfxSimTarget.CPU, 1, 1000, 1f, false, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(100f))),
                VfxModule.of(VfxModuleType.SPAWN_BURST, Map.of("count", new VfxParam.IntValue(20))),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
        CpuEmitterExecutor emitter = new CpuEmitterExecutor(burst, 2);
        emitter.update(0.25f);
        assertEquals(45, emitter.count());
        emitter.update(0.25f);
        assertEquals(70, emitter.count());
    }

    @Test
    @Timeout(value = 120, unit = TimeUnit.SECONDS)
    void updatesFiftyThousandParticlesWithCollisions() {
        CpuEmitterExecutor emitter = new CpuEmitterExecutor(asset(50_000, 1000f), 3);
        emitter.addPlane(0f, 1f, 0f, 0f, 0.8f);
        long[] events = new long[1];
        emitter.setListener((kind, id, x, y, z, speed) -> events[0]++);
        assertEquals(50_000, emitter.emit(50_000, 0f, 1f, 0f));
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 600; i++) {
            long t0 = System.nanoTime();
            emitter.update(1f / 60f);
            long t = System.nanoTime() - t0;
            if (i >= 200) {
                best = Math.min(best, t);
            }
        }
        System.out.println("#4843 50.000 Partikel, bester Schritt: " + best + " ns, Ereignisse: " + events[0]);
        assertEquals(50_000, emitter.count());
        assertTrue(events[0] > 0);
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
            assertTrue(best < 1_000_000, "unter 1 ms: " + best);
        }
    }
}
