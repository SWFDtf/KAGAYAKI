package de.swfdtf.tools;

import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.VfxModule;
import de.swfdtf.vfx.VfxModuleType;
import de.swfdtf.vfx.VfxParam;
import de.swfdtf.vfx.VfxSimTarget;

import java.util.List;
import java.util.Map;

/** Mitgelieferte Partikel-Presets für den Editor ({@code #1328}). */
public final class ParticlePresets {

    private ParticlePresets() {
    }

    /**
     * Sanfter Schneefall.
     *
     * @return Emitter {@code snow_gentle}
     */
    public static EmitterAsset snowGentle() {
        return new EmitterAsset("snow_gentle", VfxSimTarget.CPU, 0, 600, 10.0f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(60.0f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME),
                VfxModule.of(VfxModuleType.INIT_POSITION_SPHERE),
                VfxModule.of(VfxModuleType.INIT_VELOCITY_CONE, Map.of(
                        "direction", new VfxParam.Vec3Value(0.0f, -1.0f, 0.0f),
                        "speedMin", new VfxParam.FloatValue(0.2f), "speedMax", new VfxParam.FloatValue(0.6f))),
                VfxModule.of(VfxModuleType.INIT_SIZE),
                VfxModule.of(VfxModuleType.INIT_COLOR),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY,
                        Map.of("acceleration", new VfxParam.Vec3Value(0.0f, -0.2f, 0.0f))),
                VfxModule.of(VfxModuleType.UPDATE_DRAG),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));
    }
}
