package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4912}: Bei 20 % höherer Geschwindigkeit steigt die Playrate und Fußrutschen bleibt
 * unter 2 cm.
 */
class PlayRateWarpTest {

    private static SkeletonAsset bipedLegs() {
        String[] names = {"hips", "upLegL", "legL", "footL", "upLegR", "legR", "footR"};
        int[] parents = {-1, 0, 1, 2, 0, 4, 5};
        float[] bind = new float[names.length * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < names.length; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        // Hüfte auf 0.90 m, Beinlängen 0.45 m + 0.42 m -> Füße knapp über Boden
        bind[PoseBuffer.TY] = 0.90f;
        setOffset(bind, 1, -0.10f, -0.03f, 0f);
        setOffset(bind, 2, 0f, -0.45f, 0f);
        setOffset(bind, 3, 0f, -0.42f, 0.10f);
        setOffset(bind, 4, 0.10f, -0.03f, 0f);
        setOffset(bind, 5, 0f, -0.45f, 0f);
        setOffset(bind, 6, 0f, -0.42f, -0.10f);
        return new SkeletonAsset("legs", names, parents, bind, null);
    }

    private static void setOffset(float[] bind, int bone, float x, float y, float z) {
        int o = bone * PoseBuffer.FLOATS_PER_BONE;
        bind[o + PoseBuffer.TX] = x;
        bind[o + PoseBuffer.TY] = y;
        bind[o + PoseBuffer.TZ] = z;
    }

    @Test
    void twentyPercentFasterSpeedRaisesPlayRateAndKeepsFootSlideBelowTwoCm() {
        SkeletonAsset skeleton = bipedLegs();
        StrideWarper strider = new StrideWarper(
                skeleton, "hips", "upLegL", "legL", "footL", "upLegR", "legR", "footR");
        float clipSpeed = 1.5f;
        float actualSpeed = clipSpeed * 1.2f; // +20 %

        // Fall 1: unbeschränkte Playrate übernimmt die vollen +20 %
        PlayRateWarp unclamped = new PlayRateWarp(strider, 0.7f, 1.5f);
        PoseBuffer pose1 = new PoseBuffer(skeleton, 1);
        PlayRateWarp.Result r1 = unclamped.apply(pose1, 0, clipSpeed, actualSpeed, 0f, 1f, 0f, 1f, 0f);
        assertEquals(1.2f, r1.playRate(), 1e-4f);
        assertEquals(1.0f, r1.strideScale(), 1e-4f);
        assertEquals(1.2f, r1.combinedRatio(), 1e-4f);

        // Fall 2: gedeckelte Playrate (1.1x) teilt den Rest exakt auf den StrideWarper auf
        PlayRateWarp clamped = new PlayRateWarp(strider, 0.7f, 1.1f);
        PoseBuffer pose2 = new PoseBuffer(skeleton, 1);
        PlayRateWarp.Result r2 = clamped.apply(pose2, 0, clipSpeed, actualSpeed, 0f, 1f, 0f, 1f, 0f);
        assertEquals(1.1f, r2.playRate(), 1e-4f);
        assertTrue(r2.playRate() > 1.0f);
        assertEquals(1.2f / 1.1f, r2.strideScale(), 1e-4f);
        assertEquals(1.2f, r2.combinedRatio(), 1e-4f);

        // Prüfe tatsächliche 3D-Fußposition (linkes Standbein bleibt am Boden auf gewarpter Z-Position)
        float[] model = new float[skeleton.boneCount() * 16];
        skeleton.computeModelMatrices(pose2, 0, model);
        int footL = skeleton.indexOf("footL") * 16;
        assertEquals(0.0f, model[footL + 13], 0.01f);
        assertEquals(0.10f * (1.2f / 1.1f), model[footL + 14], 0.01f);

        // Fußrutschen bei 1 Frame (1/60 s): Differenz zwischen effektiver Bodengeschwindigkeit und Ist-Tempo
        float dt = 1f / 60f;
        float effectiveGroundSpeed = clipSpeed * r2.playRate() * r2.strideScale();
        float footSlideMeters = Math.abs(effectiveGroundSpeed - actualSpeed) * dt;
        assertTrue(footSlideMeters < 0.02f, "Fußrutschen: " + footSlideMeters + " m");
    }
}
