package de.swfdtf.tools;

import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.HeadlessGpuParticleBackend;
import de.swfdtf.vfx.VfxWorld;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1328} (CPU-Anteil). */
class Ch02ParticlePresetTest {

    private static float[] simulate(EmitterAsset asset) {
        VfxWorld world = new VfxWorld(10_000, 4_096, 4.0f, new HeadlessGpuParticleBackend(), 42L);
        int handle = world.spawn(asset, 0, 0, 0, 7L);
        for (int i = 0; i < 60; i++) {
            world.update(1.0f / 60.0f);
        }
        float[] data = new float[8 * asset.maxParticles()];
        assertTrue(world.writeRenderData(handle, data) > 0);
        return data;
    }

    @Test
    void snowGentleSurvivesSaveLoadWithoutDriftAndSimulatesDeterministically() {
        EmitterAsset preset = ParticlePresets.snowGentle();
        EmitterAsset loaded = EmitterAsset.fromJson(preset.toJson());
        assertEquals(preset, loaded);
        assertEquals(preset.toJson(), loaded.toJson());
        assertArrayEquals(simulate(preset), simulate(loaded));
    }
}
