package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Kleine Emitter-Baukästen für die Tests der Welle P1-34 (Agent B). */
final class VfxTestAssets {

    private VfxTestAssets() {
    }

    static VfxModule burst(int count) {
        return VfxModule.of(VfxModuleType.SPAWN_BURST, Map.of("count", new VfxParam.IntValue(count)));
    }

    static VfxModule rate(float rate) {
        return VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(rate)));
    }

    static VfxModule life(float min, float max) {
        return VfxModule.of(VfxModuleType.INIT_LIFETIME,
                Map.of("min", new VfxParam.FloatValue(min), "max", new VfxParam.FloatValue(max)));
    }

    static VfxModule velocity(float x, float y, float z, float angle, float speed) {
        return VfxModule.of(VfxModuleType.INIT_VELOCITY_CONE, Map.of("direction", new VfxParam.Vec3Value(x, y, z),
                "angle", new VfxParam.FloatValue(angle), "speedMin", new VfxParam.FloatValue(speed),
                "speedMax", new VfxParam.FloatValue(speed)));
    }

    static EmitterAsset asset(String name, boolean looping, VfxModule... modules) {
        List<VfxModule> list = new ArrayList<>(List.of(modules));
        list.add(VfxModule.of(VfxModuleType.RENDER_SPRITE));
        return new EmitterAsset(name, VfxSimTarget.CPU, 1, 5000, 1f, looping, list);
    }

    /** Welt ohne Zeit-Governor, damit nichts abhängig von der Wanduhr gedrosselt wird. */
    static VfxWorld world(long seed) {
        return new VfxWorld(1_000_000, 500_000, Float.POSITIVE_INFINITY, new HeadlessGpuParticleBackend(), seed);
    }
}
