package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4866}: {@link DqsSkinner} bewahrt bei 90°-Drehung mindestens 95 % Volumen
 * (Verlust &le; 5 %) und fällt bei nicht-uniformer Skalierung automatisch auf LBS zurück.
 */
class DqsSkinnerTest {

    private static SkeletonAsset twoBoneRig() {
        String[] names = {"root", "child"};
        int[] parents = {-1, 0};
        float[] bind = new float[2 * PoseBuffer.FLOATS_PER_BONE];
        bind[PoseBuffer.QW] = 1f;
        bind[PoseBuffer.SX] = 1f;
        bind[PoseBuffer.SY] = 1f;
        bind[PoseBuffer.SZ] = 1f;
        int o = PoseBuffer.FLOATS_PER_BONE;
        bind[o + 1] = 0.5f;
        bind[o + PoseBuffer.QW] = 1f;
        bind[o + PoseBuffer.SX] = 1f;
        bind[o + PoseBuffer.SY] = 1f;
        bind[o + PoseBuffer.SZ] = 1f;
        return new SkeletonAsset("dqs-test", names, parents, bind, null);
    }

    private static float ringArea(float[] pos, int ring) {
        float area = 0f;
        for (int i = 0; i < ring; i++) {
            int j = (i + 1) % ring;
            area += pos[i * 3] * pos[j * 3 + 2] - pos[j * 3] * pos[i * 3 + 2];
        }
        return Math.abs(area) * 0.5f;
    }

    @Test
    void ninetyDegreeRotationLosesAtMostFivePercentVolume() {
        SkeletonAsset skeleton = twoBoneRig();
        int ring = 16;
        float radius = 0.2f;
        float[] rest = new float[ring * 3];
        int[] indices = new int[ring * 2];
        float[] weights = new float[ring * 2];
        for (int i = 0; i < ring; i++) {
            float a = (float) (2.0 * Math.PI * i / ring);
            rest[i * 3] = radius * (float) Math.cos(a);
            rest[i * 3 + 1] = 0.25f;
            rest[i * 3 + 2] = radius * (float) Math.sin(a);
            indices[i * 2] = 0;
            indices[i * 2 + 1] = 1;
            weights[i * 2] = 0.5f;
            weights[i * 2 + 1] = 0.5f;
        }
        DqsSkinner skinner = new DqsSkinner(skeleton, ring, 2, rest, indices, weights);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        Quaternionf rot90 = new Quaternionf().rotateY((float) (Math.PI / 2.0)).normalize();
        pose.set(PoseBuffer.QX, 0, 1, rot90.x);
        pose.set(PoseBuffer.QY, 0, 1, rot90.y);
        pose.set(PoseBuffer.QZ, 0, 1, rot90.z);
        pose.set(PoseBuffer.QW, 0, 1, rot90.w);

        float[] out = new float[ring * 3];
        int fallbacks = skinner.skin(pose, 0, out);
        assertEquals(0, fallbacks, "Starre Drehung darf keinen LBS-Fallback nutzen");

        float restArea = ringArea(rest, ring);
        float dqsArea = ringArea(out, ring);
        float volumeLoss = 1f - (dqsArea / restArea);
        assertTrue(volumeLoss <= 0.05f, "Volumenverlust war " + (volumeLoss * 100f) + "% (Limit <= 5%)");
    }

    @Test
    void nonUniformScaleTriggersLbsFallback() {
        SkeletonAsset skeleton = twoBoneRig();
        float[] rest = {1f, 0.5f, 0f};
        int[] indices = {1};
        float[] weights = {1f};
        DqsSkinner skinner = new DqsSkinner(skeleton, 1, 1, rest, indices, weights);

        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        pose.set(PoseBuffer.SX, 0, 1, 2.0f);
        pose.set(PoseBuffer.SY, 0, 1, 0.5f);
        pose.set(PoseBuffer.SZ, 0, 1, 1.0f);

        float[] out = new float[3];
        int fallbacks = skinner.skin(pose, 0, out);
        assertEquals(1, fallbacks);
        assertEquals(1, skinner.lastLbsFallbackCount());
        assertEquals(2.0f, out[0], 1e-5f);
    }
}
