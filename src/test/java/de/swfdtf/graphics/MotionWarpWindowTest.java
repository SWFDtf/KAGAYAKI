package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4857}: {@link MotionWarpWindow} landet eine Vault-Animation bei variabler
 * Hindernisdistanz von &plusmn;50 cm stets exakt auf der Kante.
 */
class MotionWarpWindowTest {

    private static ClipAsset vaultClip(SkeletonAsset skeleton) {
        int bones = skeleton.boneCount();
        int f10 = PoseBuffer.FLOATS_PER_BONE;
        int frames = 61;
        float rate = 60f;
        float[] bind = skeleton.bindLocalPose();
        float[] samples = new float[frames * bones * f10];
        for (int f = 0; f < frames; f++) {
            float u = f / (float) (frames - 1);
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * f10;
                System.arraycopy(bind, b * f10, samples, o, f10);
                if (b == 0) {
                    // Vault über 2.0 m nach +Z und 1.0 m hoch bei u = 0.5
                    samples[o + PoseBuffer.TZ] = 2.0f * u;
                    samples[o + PoseBuffer.TY] = 1.0f + 0.8f * (float) Math.sin(Math.PI * u);
                }
            }
        }
        return new ClipAsset("vault", bones, frames, rate, samples);
    }

    @Test
    void vaultAlwaysLandsOnObstacleEdgeAcrossPlusMinusFiftyCentimeters() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset vault = vaultClip(skeleton);
        MotionWarpWindow window = new MotionWarpWindow(0.2f, 0.8f, true, true, true);
        MotionWarpWindow.Target origin = new MotionWarpWindow.Target(0.0, 0.0, 0.0, 0.0);

        // Variiere die Kanten-Distanz um ±0.50 m um den unwarped Wert (bei t = 0.8 s ist z = 1.6 m)
        double[] deltas = {-0.50, -0.25, 0.0, 0.25, 0.50};
        for (double dz : deltas) {
            double edgeZ = 1.6 + dz;
            double edgeY = 0.5 * Math.sin(Math.PI * 0.8);
            MotionWarpWindow.Target target = new MotionWarpWindow.Target(0.0, edgeY, edgeZ, 0.35);

            // Vor dem Fenster: unverändert
            MotionWarpWindow.WarpedPose before = window.evaluate(skeleton, vault, 0, origin, target, 0.1);
            assertEquals(0.2, before.z(), 1e-4);
            assertEquals(0.0, before.yaw(), 1e-4);

            // Am Fensterende: exakt auf der Kante
            MotionWarpWindow.WarpedPose atEnd = window.evaluate(skeleton, vault, 0, origin, target, 0.8);
            assertEquals(target.x(), atEnd.x(), 1e-4);
            assertEquals(target.y(), atEnd.y(), 1e-4);
            assertEquals(target.z(), atEnd.z(), 1e-4);
            assertEquals(target.yaw(), atEnd.yaw(), 1e-4);

            // Nach dem Fenster: End-Offset bleibt erhalten (kein Zurückschnappen)
            MotionWarpWindow.WarpedPose after = window.evaluate(skeleton, vault, 0, origin, target, 1.0);
            assertEquals(2.0 + dz, after.z(), 1e-4);
        }
    }

    @Test
    void warpedDeltaAccumulatesContinuouslyWithoutJumps() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset vault = vaultClip(skeleton);
        MotionWarpWindow window = new MotionWarpWindow(0.1f, 0.9f);
        MotionWarpWindow.Target origin = new MotionWarpWindow.Target(1.0, 0.0, 2.0, 0.0);
        MotionWarpWindow.Target target = new MotionWarpWindow.Target(1.2, 0.3, 4.3, 0.0);

        double x = origin.x();
        double y = origin.y();
        double z = origin.z();
        double maxStep = 0.0;
        double dt = 1.0 / 60.0;
        for (int i = 0; i < 54; i++) {
            RootMotionExtractor.Delta d = window.delta(skeleton, vault, 0, origin, target, i * dt, (i + 1) * dt);
            maxStep = Math.max(maxStep, Math.sqrt(d.dx() * d.dx() + d.dy() * d.dy() + d.dz() * d.dz()));
            x += d.dx();
            y += d.dy();
            z += d.dz();
        }
        assertEquals(target.x(), x, 1e-3);
        assertEquals(target.y(), y, 1e-3);
        assertEquals(target.z(), z, 1e-3);
        assertTrue(maxStep < 0.12, "Unstetiger Sprung im Warp-Delta: " + maxStep);
    }
}
