package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4950}: Bass-Band moduliert Partikelgröße synchron mit unter 20 ms Latenz.
 */
class AudioReactiveModuleTest {

    private static float[] sineWave(float freqHz, float sampleRate, int length, float amp) {
        float[] out = new float[length];
        for (int i = 0; i < length; i++) {
            out[i] = amp * (float) Math.sin(2.0 * Math.PI * freqHz * i / sampleRate);
        }
        return out;
    }

    @Test
    void bassBandModulatesParticleSizeUnderTwentyMillisecondsLatency() {
        float sampleRate = 48_000f;
        int windowSize = 512; // ~10.67 ms < 20 ms
        AudioReactiveModule module = new AudioReactiveModule(sampleRate, windowSize, 1.0f, 2.0f, 10f, 30f);
        assertTrue(module.latencyMillis() < 20f, "Latenz: " + module.latencyMillis() + " ms");

        EmitterAsset asset = new EmitterAsset("pulse", VfxSimTarget.CPU, 10, 32, 2f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_BURST, Map.of("count", new VfxParam.IntValue(4))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(1.5f),
                        "max", new VfxParam.FloatValue(1.5f))),
                VfxModule.of(VfxModuleType.INIT_SIZE, Map.of(
                        "min", new VfxParam.FloatValue(1.0f),
                        "max", new VfxParam.FloatValue(1.0f))),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));

        VfxWorld world = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 5L);
        int handle = world.spawn(asset, 0f, 0f, 0f, 5L);
        world.update(1f / 60f);

        float[] quiet = new float[windowSize];
        float[] bassTone = sineWave(100f, sampleRate, windowSize, 1.0f);

        module.analyzeAndApply(quiet, world, handle);
        float[] render = new float[32 * 8];
        world.writeRenderData(handle, render);
        float quietSize = render[3];

        AudioReactiveModule.BandEnergies bands = module.analyzeAndApply(bassTone, world, handle);
        assertTrue(bands.bass() > bands.high() * 5f, "Bass soll dominieren: " + bands);
        world.writeRenderData(handle, render);
        float loudSize = render[3];
        assertTrue(loudSize > quietSize * 1.5f, "Größe soll steigen: " + quietSize + " -> " + loudSize);
        assertEquals(module.currentSizeScale(), loudSize, 1e-4f);
    }
}
