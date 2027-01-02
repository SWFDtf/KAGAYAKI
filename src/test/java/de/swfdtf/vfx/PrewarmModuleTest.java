package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4900}: Vorgewärmter Effekt entspricht statistisch einem nach 5 s gestarteten Effekt.
 */
class PrewarmModuleTest {

    private static EmitterAsset smokeEmitter() {
        return new EmitterAsset("smoke", VfxSimTarget.CPU, 10, 500, 2f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(60f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(1.0f),
                        "max", new VfxParam.FloatValue(2.0f))),
                VfxModule.of(VfxModuleType.INIT_POSITION_SPHERE, Map.of("radius", new VfxParam.FloatValue(0.5f))),
                VfxModule.of(VfxModuleType.INIT_VELOCITY_CONE),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }

    private static double mean(float[] values, int count) {
        double sum = 0.0;
        for (int i = 0; i < count; i++) {
            sum += values[i];
        }
        return count == 0 ? 0.0 : sum / count;
    }

    @Test
    void prewarmedEffectMatchesFiveSecondLiveSimulation() {
        EmitterAsset asset = smokeEmitter();
        float dt = 1f / 60f;
        PrewarmModule prewarm = new PrewarmModule(5.0f, dt);

        VfxWorld prewarmed = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 77L);
        int hPre = prewarmed.spawn(asset, 0f, 0f, 0f, 77L);
        int steps = prewarm.prewarm(prewarmed);
        assertEquals(300, steps);

        // Exakter Vergleich gegen Live-Simulation mit identischem Seed
        VfxWorld liveSame = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 77L);
        int hLiveSame = liveSame.spawn(asset, 0f, 0f, 0f, 77L);
        for (int i = 0; i < 300; i++) {
            liveSame.update(dt);
        }
        assertEquals(liveSame.particleCount(hLiveSame), prewarmed.particleCount(hPre));
        assertTrue(prewarmed.particleCount(hPre) > 60);

        float[] agesPre = new float[500];
        float[] agesLiveSame = new float[500];
        int nPre = prewarmed.writeAges(hPre, agesPre);
        int nSame = liveSame.writeAges(hLiveSame, agesLiveSame);
        assertEquals(nSame, nPre);
        assertEquals(mean(agesLiveSame, nSame), mean(agesPre, nPre), 1e-6);

        // Statistischer Vergleich gegen anderen Seed nach 5 s
        VfxWorld liveOther = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 999L);
        int hLiveOther = liveOther.spawn(asset, 0f, 0f, 0f, 999L);
        for (int i = 0; i < 300; i++) {
            liveOther.update(dt);
        }
        float[] agesOther = new float[500];
        int nOther = liveOther.writeAges(hLiveOther, agesOther);
        assertTrue(Math.abs(nPre - nOther) <= 30, "Partikelanzahl weicht stark ab: " + nPre + " vs. " + nOther);
        assertEquals(mean(agesOther, nOther), mean(agesPre, nPre), 0.15);

        // Zero prewarm macht keine Schritte
        assertEquals(0, new PrewarmModule(0f, dt).prewarm(prewarmed));
    }
}
