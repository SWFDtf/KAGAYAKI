package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4904}: Änderung eines State-Keys passt die Effektfarbe im selben Frame an.
 */
class VfxParameterBindingTest {

    private static EmitterAsset burstEmitter() {
        return new EmitterAsset("orb", VfxSimTarget.CPU, 10, 64, 5f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_BURST, Map.of("count", new VfxParam.IntValue(8))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(2f),
                        "max", new VfxParam.FloatValue(2f))),
                VfxModule.of(VfxModuleType.INIT_COLOR, Map.of(
                        "color", new VfxParam.ColorValue(1f, 1f, 1f, 1f))),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }

    @Test
    void stateKeyChangeUpdatesEffectColorInSameFrame() {
        VfxWorld world = new VfxWorld(10_000, 10_000, Float.POSITIVE_INFINITY,
                new HeadlessGpuParticleBackend(), 1L);
        int handle = world.spawn(burstEmitter(), 0f, 0f, 0f, 1L);

        Map<String, Object> state = new HashMap<>();
        state.put("fx.color", new VfxParameterBinding.ColorRgba(1f, 0f, 0f, 1f));
        state.put("fx.size", 2.0f);
        state.put("fx.rate", 10f);

        VfxParameterBinding binding = new VfxParameterBinding()
                .bindColor("tint", "fx.color")
                .bindFloat("scale", "fx.size", VfxParameterBinding.Target.SIZE_SCALE)
                .bindFloat("rate", "fx.rate", VfxParameterBinding.Target.SPAWN_RATE);

        assertEquals(3, binding.apply(world, handle, state::get));
        world.update(1f / 60f);

        float[] render = new float[64 * 8];
        int count = world.writeRenderData(handle, render);
        assertTrue(count >= 8);
        assertEquals(1f, render[4], 1e-4f);
        assertEquals(0f, render[5], 1e-4f);
        assertEquals(0f, render[6], 1e-4f);

        // State-Key ändern -> im selben Frame ohne Verzögerung blau
        state.put("fx.color", "#0000FF");
        assertEquals(3, binding.apply(world, handle, state::get));
        count = world.writeRenderData(handle, render);
        assertTrue(count >= 8);
        assertEquals(0f, render[4], 1e-4f);
        assertEquals(0f, render[5], 1e-4f);
        assertEquals(1f, render[6], 1e-4f);
        assertEquals(1f, render[7], 1e-4f);
    }
}
