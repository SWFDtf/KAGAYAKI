package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4863}: eine 180°-Unterarmdrehung behält mit Twist-Bones mindestens 80 % der
 * Querschnittsfläche (des Volumens) im Handgelenkbereich.
 */
class TwistBoneDistributorTest {

    private static SkeletonAsset forearmWithTwistBones() {
        String[] names = {"elbow", "twist0", "twist1", "twist2", "hand"};
        int[] parents = {-1, 0, 0, 0, 0};
        float[] bind = new float[names.length * PoseBuffer.FLOATS_PER_BONE];
        float[] yPos = {0f, 0.07f, 0.14f, 0.21f, 0.28f};
        for (int b = 0; b < names.length; b++) {
            int o = b * PoseBuffer.FLOATS_PER_BONE;
            bind[o + 1] = yPos[b];
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("forearm", names, parents, bind, null);
    }

    private static float crossSectionArea(float[] skinMatrices, int boneA, int boneB, float wA, float wB,
                                          float y, float radius) {
        int ring = 16;
        float[] px = new float[ring];
        float[] pz = new float[ring];
        Matrix4f mA = new Matrix4f().set(skinMatrices, boneA * 16);
        Matrix4f mB = new Matrix4f().set(skinMatrices, boneB * 16);
        Vector3f vA = new Vector3f();
        Vector3f vB = new Vector3f();
        for (int i = 0; i < ring; i++) {
            float a = (float) (2.0 * Math.PI * i / ring);
            float x = radius * (float) Math.cos(a);
            float z = radius * (float) Math.sin(a);
            mA.transformPosition(x, y, z, vA);
            mB.transformPosition(x, y, z, vB);
            px[i] = wA * vA.x + wB * vB.x;
            pz[i] = wA * vA.z + wB * vB.z;
        }
        float area = 0f;
        for (int i = 0; i < ring; i++) {
            int j = (i + 1) % ring;
            area += px[i] * pz[j] - px[j] * pz[i];
        }
        return Math.abs(area) * 0.5f;
    }

    @Test
    void oneHundredEightyDegreeTwistRetainsAtLeastEightyPercentVolume() {
        SkeletonAsset skeleton = forearmWithTwistBones();
        PoseBuffer pose = new PoseBuffer(skeleton, 1);

        int hand = skeleton.indexOf("hand");
        Quaternionf twist180 = new Quaternionf().rotateY((float) Math.PI).normalize();
        pose.set(PoseBuffer.QX, 0, hand, twist180.x);
        pose.set(PoseBuffer.QY, 0, hand, twist180.y);
        pose.set(PoseBuffer.QZ, 0, hand, twist180.z);
        pose.set(PoseBuffer.QW, 0, hand, twist180.w);

        float[] bindSkin = new float[skeleton.boneCount() * 16];
        new PoseBuffer(skeleton, 1).skeleton().computeSkinningMatrices(new PoseBuffer(skeleton, 1), 0, bindSkin);
        float restArea = crossSectionArea(bindSkin, 3, 4, 0.5f, 0.5f, 0.245f, 0.04f);

        // Kontrollfall ohne Twist-Verteilung: Kollaps auf ~0 %
        float[] noTwistSkin = new float[skeleton.boneCount() * 16];
        skeleton.computeSkinningMatrices(pose, 0, noTwistSkin);
        float collapsedArea = crossSectionArea(noTwistSkin, 0, 4, 0.5f, 0.5f, 0.14f, 0.04f);
        assertTrue(collapsedArea / restArea < 0.05f, "Ohne Twist-Bones muss LBS einschnüren");

        TwistBoneDistributor distributor = new TwistBoneDistributor(
                skeleton, "hand", new String[] {"twist0", "twist1", "twist2"}, 0f, 1f, 0f);
        float extracted = distributor.distribute(pose, 0);
        assertEquals(Math.PI, Math.abs(extracted), 1e-4);

        float[] twistSkin = new float[skeleton.boneCount() * 16];
        skeleton.computeSkinningMatrices(pose, 0, twistSkin);
        float wristRatio = crossSectionArea(twistSkin, 3, 4, 0.5f, 0.5f, 0.245f, 0.04f) / restArea;
        assertTrue(wristRatio >= 0.80f, "Flächenerhalt war nur " + (wristRatio * 100f) + "% (Limit >= 80%)");
    }
}
