package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Headless-Tests der Modul-Übersetzung und Spawn-Planung zu {@code #4842}. */
class GpuEmitterShaderTest {

    @Test
    void onlyPresentModulesGenerateShaderCode() {
        EmitterAsset bare = new EmitterAsset("bare", VfxSimTarget.GPU, 1, 10, 1f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE), VfxModule.of(VfxModuleType.RENDER_SPRITE)));
        EmitterAsset full = new EmitterAsset("full", VfxSimTarget.GPU, 1, 10, 1f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE), VfxModule.of(VfxModuleType.INIT_POSITION_SPHERE),
                VfxModule.of(VfxModuleType.INIT_VELOCITY_CONE), VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
                VfxModule.of(VfxModuleType.UPDATE_DRAG), VfxModule.of(VfxModuleType.RENDER_SPRITE)));
        String small = GpuEmitterExecutor.updateShader(bare);
        String large = GpuEmitterExecutor.updateShader(full);
        for (String code : new String[] {"pos = onSphere()", "vec3 axis", "vel += vec3", "vel *= max"}) {
            assertFalse(small.contains(code), code);
            assertTrue(large.contains(code), code);
        }
    }

    @Test
    void spawnWindowAdvancesAroundTheRingOnTheDevice() {
        List<String> calls = new ArrayList<>();
        ParticleDevice device = new ParticleDevice() {
            @Override
            public void create(String updateShader, int capacity) {
                calls.add("create " + capacity);
            }

            @Override
            public void dispatch(float dt, int spawnStart, int spawnCount, int seed) {
                calls.add(spawnStart + "+" + spawnCount);
            }

            @Override
            public void draw() {
                calls.add("draw");
            }

            @Override
            public void readPositionAge(float[] out) {
                calls.add("read");
            }

            @Override
            public void close() {
                calls.add("close");
            }
        };
        EmitterAsset rate = new EmitterAsset("r", VfxSimTarget.GPU, 1, 10, 100f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(16f))),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
        try (GpuParticleSimulator simulator = new GpuParticleSimulator(rate, 10, device)) {
            for (int i = 0; i < 3; i++) {
                simulator.step(0.25f);
            }
            simulator.draw();
        }
        assertEquals(List.of("create 10", "0+4", "4+4", "8+4", "draw", "close"), calls);
    }
}
