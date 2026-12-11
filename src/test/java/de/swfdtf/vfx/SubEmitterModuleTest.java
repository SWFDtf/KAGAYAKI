package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static de.swfdtf.vfx.VfxTestAssets.asset;
import static de.swfdtf.vfx.VfxTestAssets.burst;
import static de.swfdtf.vfx.VfxTestAssets.life;
import static de.swfdtf.vfx.VfxTestAssets.velocity;
import static de.swfdtf.vfx.VfxTestAssets.world;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Akzeptanztest für {@code #4847}: Feuerwerk erzeugt je explodierendem Partikel genau einen Kind-Burst. */
class SubEmitterModuleTest {

    private static final EmitterAsset SPARKS = asset("sparks", false, burst(25), life(100f, 100f));

    private static void run(VfxWorld world, int frames) {
        for (int f = 0; f < frames; f++) {
            world.update(1f / 60f);
        }
    }

    @Test
    void fireworkSpawnsExactlyOneChildBurstPerExplodingParticle() {
        VfxWorld world = world(1L);
        List<Integer> children = new ArrayList<>();
        world.setSubEmitterListener(children::add);
        int rockets = world.spawn(asset("rockets", false, burst(40), life(0.5f, 1f),
                velocity(0f, 1f, 0f, 30f, 8f), VfxModule.of(VfxModuleType.UPDATE_GRAVITY)), 0f, 0f, 0f);
        world.addSubEmitter(rockets, new SubEmitterModule(SubEmitterModule.Trigger.DEATH, SPARKS, 0.5f, true));
        run(world, 120);
        assertEquals(40, world.subEmitterSpawns());
        assertEquals(40, children.stream().distinct().count());
        for (int child : children) {
            assertEquals(25, world.particleCount(child), "genau ein Burst");
        }
        run(world, 200);
        assertEquals(40, world.subEmitterSpawns());
        assertEquals(40 * 25, world.lastStats().cpuParticles());
    }

    @Test
    void childInheritsPositionVelocityAndColor() {
        VfxWorld world = world(2L);
        List<Integer> children = new ArrayList<>();
        world.setSubEmitterListener(children::add);
        int parent = world.spawn(asset("parent", false, burst(1), life(0.25f, 0.25f),
                velocity(1f, 0f, 0f, 0f, 2f), VfxModule.of(VfxModuleType.INIT_COLOR,
                        Map.of("color", new VfxParam.ColorValue(1f, 0.5f, 0.25f, 0.75f)))), 0f, 3f, 0f);
        world.addSubEmitter(parent, new SubEmitterModule(SubEmitterModule.Trigger.DEATH,
                asset("child", false, burst(1), life(10f, 10f)), 1f, true));
        for (int f = 0; f < 5; f++) {
            world.update(1f / 16f);
        }
        float[] data = new float[8];
        assertEquals(1, world.writeRenderData(children.get(0), data));
        // Tod bei x = 0,5; ein Frame des Kindes mit geerbter Geschwindigkeit 2
        assertEquals(0.625f, data[0], 1e-6f);
        assertEquals(3f, data[1], 1e-6f);
        assertEquals(1f, data[4], 1e-6f);
        assertEquals(0.5f, data[5], 1e-6f);
        assertEquals(0.25f, data[6], 1e-6f);
        assertEquals(0.75f, data[7], 1e-6f);
    }

    @Test
    void birthAndCollisionTriggerOncePerParticle() {
        VfxWorld world = world(3L);
        int born = world.spawn(asset("born", false, burst(7), life(0.2f, 0.2f)), 0f, 0f, 0f);
        world.addSubEmitter(born, new SubEmitterModule(SubEmitterModule.Trigger.BIRTH, SPARKS, 0f, false));
        run(world, 30);
        assertEquals(7, world.subEmitterSpawns());

        int falling = world.spawn(asset("falling", false, burst(9), life(5f, 5f),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY)), 0f, 1f, 0f);
        world.setCollisionPlane(falling, 0f);
        world.addSubEmitter(falling, new SubEmitterModule(SubEmitterModule.Trigger.COLLISION, SPARKS, 0f, false));
        run(world, 120);
        assertEquals(7 + 9, world.subEmitterSpawns());
    }

    @Test
    void loopingChildIsRejected() {
        EmitterAsset looping = asset("loop", true, burst(1));
        assertThrows(IllegalArgumentException.class,
                () -> new SubEmitterModule(SubEmitterModule.Trigger.DEATH, looping, 0f, false));
    }
}
