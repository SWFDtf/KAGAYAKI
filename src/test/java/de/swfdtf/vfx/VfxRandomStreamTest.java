package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static de.swfdtf.vfx.VfxTestAssets.asset;
import static de.swfdtf.vfx.VfxTestAssets.life;
import static de.swfdtf.vfx.VfxTestAssets.rate;
import static de.swfdtf.vfx.VfxTestAssets.velocity;
import static de.swfdtf.vfx.VfxTestAssets.world;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #4849}: gleicher Seed erzeugt nach 1000 Frames bitidentische Partikelpositionen. */
class VfxRandomStreamTest {

    private static final EmitterAsset EMITTER = asset("fountain", true, rate(300f), life(0.5f, 2f),
            VfxModule.of(VfxModuleType.INIT_POSITION_SPHERE, Map.of("radius", new VfxParam.FloatValue(0.3f))),
            velocity(0f, 1f, 0f, 40f, 3f), VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
            VfxModule.of(VfxModuleType.UPDATE_DRAG));

    private static int[] positionBits(VfxWorld world, int handle) {
        float[] data = new float[8 * EMITTER.maxParticles()];
        int n = world.writeRenderData(handle, data);
        int[] bits = new int[n * 3];
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < 3; k++) {
                bits[i * 3 + k] = Float.floatToRawIntBits(data[i * 8 + k]);
            }
        }
        return bits;
    }

    private static int[] run(long seed) {
        VfxWorld world = world(seed);
        int handle = world.spawn(EMITTER, 1f, 2f, 3f);
        for (int f = 0; f < 1000; f++) {
            world.update(1f / 60f);
        }
        return positionBits(world, handle);
    }

    @Test
    void sameSeedGivesBitIdenticalPositionsAfterThousandFrames() {
        int[] first = run(1234L);
        assertTrue(first.length > 300, "Vergleich braucht lebende Partikel: " + first.length);
        assertArrayEquals(first, run(1234L));
        assertFalse(java.util.Arrays.equals(first, run(1235L)), "anderer Seed muss andere Positionen liefern");
    }

    @Test
    void explicitInstanceSeedIsIndependentOfEarlierSpawns() {
        VfxWorld a = world(1L);
        VfxWorld b = world(2L);
        b.spawn(EMITTER, 0f, 0f, 0f);
        b.spawn(EMITTER, 0f, 0f, 0f);
        int ha = a.spawn(EMITTER, 0f, 0f, 0f, 99L);
        int hb = b.spawn(EMITTER, 0f, 0f, 0f, 99L);
        for (int f = 0; f < 200; f++) {
            a.update(1f / 60f);
            b.update(1f / 60f);
        }
        assertArrayEquals(positionBits(a, ha), positionBits(b, hb));
    }

    @Test
    void matchesPcg32ReferenceVectorAndRestoresState() {
        VfxRandomStream rng = new VfxRandomStream(42L, 54L);
        int[] reference = {0xa15c02b7, 0x7b47f409, 0xba1d3330, 0x83d2f293, 0xbfa4784b, 0xcbed606e};
        for (int expected : reference) {
            assertEquals(expected, rng.nextInt());
        }
        long saved = rng.state();
        float next = rng.nextFloat();
        rng.restore(saved);
        assertEquals(next, rng.nextFloat());
    }
}
