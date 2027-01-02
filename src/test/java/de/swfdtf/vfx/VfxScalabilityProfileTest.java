package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@code #4961}: Low-Profil halbiert die Partikelzahl aller Effekte ohne Asset-Änderung.
 */
class VfxScalabilityProfileTest {

    @Test
    void lowProfileHalvesParticleCountWithoutModifyingOriginalAsset() {
        EmitterAsset original = new EmitterAsset("fire", VfxSimTarget.CPU, 10, 400, 2f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(100f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(2f),
                        "max", new VfxParam.FloatValue(2f))),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));

        VfxScalabilityProfile low = new VfxScalabilityProfile(VfxScalabilityProfile.Tier.LOW);
        EmitterAsset scaled = low.applyTo(original);

        // Original-Asset bleibt unverändert
        assertEquals(400, original.maxParticles());
        assertEquals(100f, original.module(VfxModuleType.SPAWN_RATE).floatParam("rate"), 1e-6f);

        // Skaliertes Asset halbiert Rate und Obergrenze
        assertEquals(200, scaled.maxParticles());
        assertEquals(50f, scaled.module(VfxModuleType.SPAWN_RATE).floatParam("rate"), 1e-6f);

        // Laufzeitvergleich in identischen Welten über 1 Sekunde
        VfxWorld ultraWorld = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 7L);
        VfxWorld lowWorld = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 7L);
        int hUltra = ultraWorld.spawn(original, 0f, 0f, 0f, 7L);
        int hLow = lowWorld.spawn(scaled, 0f, 0f, 0f, 7L);
        for (int f = 0; f < 60; f++) {
            ultraWorld.update(1f / 60f);
            lowWorld.update(1f / 60f);
        }
        assertEquals(ultraWorld.particleCount(hUltra) / 2, lowWorld.particleCount(hLow));
    }
}
