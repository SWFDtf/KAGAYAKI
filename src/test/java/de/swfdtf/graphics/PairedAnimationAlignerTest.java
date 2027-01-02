package de.swfdtf.graphics;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4917}: Hände beider Charaktere treffen sich mit &lt; 1 cm Abweichung im Kontaktframe.
 */
class PairedAnimationAlignerTest {

    private static SkeletonAsset armSkeleton(String name, float reachX, float reachY, float reachZ) {
        String[] names = {"root", "shoulder", "handR"};
        int[] parents = {-1, 0, 1};
        float[] bind = new float[3 * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < 3; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        bind[PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TY] = 1.4f;
        bind[2 * PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TX] = reachX;
        bind[2 * PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TY] = reachY;
        bind[2 * PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TZ] = reachZ;
        return new SkeletonAsset(name, names, parents, bind, null);
    }

    @Test
    void alignedHandsMeetWithinOneCentimeterAtContactFrame() {
        SkeletonAsset skelA = armSkeleton("actorA", 0.25f, -0.10f, 0.55f);
        SkeletonAsset skelB = armSkeleton("actorB", -0.20f, 0.05f, 0.48f);
        PoseBuffer poseA = new PoseBuffer(skelA, 1);
        PoseBuffer poseB = new PoseBuffer(skelB, 1);

        PairedAnimationAligner aligner = new PairedAnimationAligner();
        PairedAnimationAligner.Transform anchorA = new PairedAnimationAligner.Transform(2.5f, 0.0f, -1.2f, 0.7f);
        float targetYawB = 0.7f + (float) Math.PI;

        PairedAnimationAligner.AlignmentResult result = aligner.align(
                skelA, poseA, 0, skelA.indexOf("handR"), anchorA,
                skelB, poseB, 0, skelB.indexOf("handR"), targetYawB);

        assertTrue(result.contactDistance() < 0.01f, "Abstand: " + result.contactDistance() + " m");

        // Unabhängige Prüfung über Weltpositionen beider Hände
        Vector3f handA = PairedAnimationAligner.worldBonePosition(
                skelA, poseA, 0, skelA.indexOf("handR"), result.actorA(), new Vector3f());
        Vector3f handB = PairedAnimationAligner.worldBonePosition(
                skelB, poseB, 0, skelB.indexOf("handR"), result.actorB(), new Vector3f());
        assertTrue(handA.distance(handB) < 0.01f, "Hand-Differenz: " + handA.distance(handB) + " m");
    }
}
