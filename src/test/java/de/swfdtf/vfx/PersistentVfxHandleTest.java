package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4960}: Aura läuft beim Szenenwechsel ohne Neustart oder sichtbaren Sprung weiter.
 */
class PersistentVfxHandleTest {

    private static EmitterAsset loopEmitter(String name, float life) {
        return new EmitterAsset(name, VfxSimTarget.CPU, 10, 128, 1f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(40f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(life),
                        "max", new VfxParam.FloatValue(life))),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }

    @Test
    void persistentAuraContinuesAcrossSceneChangeWithoutRestart() {
        VfxWorld world = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 3L);
        PersistentVfxHandle manager = new PersistentVfxHandle(world);

        int aura = manager.spawn("player_aura", loopEmitter("aura", 1.5f), 0f, 0f, 0f, 11L, true);
        int dust = manager.spawn("scene_dust", loopEmitter("dust", 0.2f), 1f, 0f, 0f, 12L, false);

        for (int f = 0; f < 30; f++) {
            world.update(1f / 60f);
        }
        int particlesBefore = world.particleCount(aura);
        assertTrue(particlesBefore > 0);
        assertTrue(world.particleCount(dust) > 0);

        // Szenenwechsel: nur transiente Effekte werden gestoppt
        assertEquals(1, manager.onSceneChange());
        assertNull(manager.entry("scene_dust"));
        assertNotNull(manager.entry("player_aura"));
        assertEquals(aura, manager.entry("player_aura").handle());
        assertEquals(1, manager.entry("player_aura").spawnCount());

        // Aura läuft ohne Sprung oder Rücksetzung auf 0 weiter
        int particlesRightAfter = world.particleCount(aura);
        assertEquals(particlesBefore, particlesRightAfter);

        for (int f = 0; f < 30; f++) {
            world.update(1f / 60f);
        }
        assertTrue(world.isAlive(aura));
        assertTrue(world.particleCount(aura) >= particlesBefore);
        assertFalse(world.isAlive(dust));
    }
}
