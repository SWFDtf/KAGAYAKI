package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4911}: Wechsel des Tags {@code injured} tauscht Lauf-Clips ohne Übergangsfehler.
 */
class AnimSetSelectorTest {

    private static SkeletonAsset twoBoneRig() {
        String[] names = {"root", "spine"};
        int[] parents = {-1, 0};
        float[] bind = new float[2 * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < 2; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("rig", names, parents, bind, null);
    }

    private static ClipAsset constantClip(String name, SkeletonAsset rig, float rootTy) {
        int frames = 4;
        float[] samples = new float[frames * rig.boneCount() * PoseBuffer.FLOATS_PER_BONE];
        for (int f = 0; f < frames; f++) {
            for (int b = 0; b < rig.boneCount(); b++) {
                int o = (f * rig.boneCount() + b) * PoseBuffer.FLOATS_PER_BONE;
                samples[o + PoseBuffer.QW] = 1f;
                samples[o + PoseBuffer.SX] = 1f;
                samples[o + PoseBuffer.SY] = 1f;
                samples[o + PoseBuffer.SZ] = 1f;
            }
            samples[f * rig.boneCount() * PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TY] = rootTy;
        }
        return new ClipAsset(name, rig.boneCount(), frames, 10f, samples);
    }

    @Test
    void togglingInjuredTagSwapsWalkClipSmoothlyWithoutGlitch() {
        SkeletonAsset rig = twoBoneRig();
        ClipAsset normalWalk = constantClip("walk_normal", rig, 0.0f);
        ClipAsset injuredWalk = constantClip("walk_injured", rig, 0.5f);

        AnimSetSelector selector = new AnimSetSelector(0.2f)
                .register("walk", "normal", normalWalk, Set.of(), 0)
                .register("walk", "injured", injuredWalk, Set.of("injured"), 1);

        PoseBuffer out = new PoseBuffer(rig, 1);
        PoseBuffer scratch = new PoseBuffer(rig, 1);

        assertEquals("normal", selector.select("walk", Set.of()).variantId());
        assertFalse(selector.isBlending("walk"));
        selector.sample("walk", 0f, out, 0, scratch);
        assertEquals(0.0f, out.get(PoseBuffer.TY, 0, 0), 1e-5f);

        // Wechsel auf Tag "injured" startet weiche Überblendung
        assertEquals("injured", selector.select("walk", Set.of("injured")).variantId());
        assertTrue(selector.isBlending("walk"));
        assertEquals(0.0f, selector.blendProgress("walk"), 1e-5f);

        // Mitte des Übergangs (0.1 s von 0.2 s) -> exakter Mittelwert 0.25 m
        selector.update(0.1f);
        assertEquals(0.5f, selector.blendProgress("walk"), 1e-5f);
        selector.sample("walk", 0f, out, 0, scratch);
        assertEquals(0.25f, out.get(PoseBuffer.TY, 0, 0), 1e-4f);

        // Übergang abgeschlossen -> exakt verletzter Clip
        selector.update(0.1f);
        assertFalse(selector.isBlending("walk"));
        assertEquals(1.0f, selector.blendProgress("walk"), 1e-5f);
        selector.sample("walk", 0f, out, 0, scratch);
        assertEquals(0.5f, out.get(PoseBuffer.TY, 0, 0), 1e-5f);

        // Zurückwechseln ohne Graph-Duplikation
        assertEquals("normal", selector.select("walk", Set.of()).variantId());
        assertTrue(selector.isBlending("walk"));
    }
}
