package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4835}: Drehung 0,2/0,3/0,5 auf drei Bones, keine Grenze wird überschritten. */
class AimConstraintChainTest {

    private static final String[] BONES = {"spine3", "neck", "head"};
    private static final float[] WEIGHTS = {0.2f, 0.3f, 0.5f};

    private final SkeletonAsset skeleton = HumanoidFixture.skeleton();

    private AimConstraintChain chain(float... limitDegrees) {
        return new AimConstraintChain(skeleton, List.of(
                new AimConstraintChain.Link(BONES[0], WEIGHTS[0], (float) Math.toRadians(limitDegrees[0])),
                new AimConstraintChain.Link(BONES[1], WEIGHTS[1], (float) Math.toRadians(limitDegrees[1])),
                new AimConstraintChain.Link(BONES[2], WEIGHTS[2], (float) Math.toRadians(limitDegrees[2]))),
                new Vector3f(0f, 0f, 1f));
    }

    private Vector3f targetAtYaw(double degrees) {
        Vector3f head = HumanoidFixture.position(skeleton, new PoseBuffer(skeleton, 1), "head");
        return new Vector3f((float) Math.sin(Math.toRadians(degrees)), 0f, (float) Math.cos(Math.toRadians(degrees)))
                .mul(3f).add(head);
    }

    @Test
    void distributesHeadTurnByWeights() {
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        float residual = chain(30f, 40f, 60f).solve(pose, 0, targetAtYaw(60));
        float total = 0f;
        for (String bone : BONES) {
            total += HumanoidFixture.localAngle(skeleton, pose, bone);
        }
        assertEquals(Math.toRadians(60), total, Math.toRadians(0.5));
        for (int i = 0; i < 3; i++) {
            assertEquals(WEIGHTS[i], HumanoidFixture.localAngle(skeleton, pose, BONES[i]) / total, 1e-4f, BONES[i]);
        }
        assertTrue(residual < Math.toRadians(0.1), "Zielfehler " + Math.toDegrees(residual));
        HumanoidFixture.assertBoneLengthsUnchanged(skeleton, pose);
    }

    @Test
    void neverExceedsJointLimits() {
        float[] limits = {10f, 20f, 35f};
        AimConstraintChain chain = chain(limits);
        Random random = new Random(4835);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        for (int i = 0; i < 500; i++) {
            pose.setBindPose(0);
            // Auch eine Animation, die selbst über die Grenze dreht, wird eingefangen.
            HumanoidFixture.rotate(skeleton, pose, "neck",
                    new Quaternionf().rotationY((random.nextFloat() - 0.5f) * 1.5f));
            Vector3f target = new Vector3f(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f,
                    random.nextFloat() - 0.5f).mul(8f).add(0f, 1.7f, 0f);
            chain.solve(pose, 0, target);
            for (int b = 0; b < 3; b++) {
                float angle = HumanoidFixture.localAngle(skeleton, pose, BONES[b]);
                assertTrue(angle <= Math.toRadians(limits[b]) + 1e-4, BONES[b] + " " + Math.toDegrees(angle));
            }
        }
        pose.setBindPose(0);
        assertTrue(chain.solve(pose, 0, targetAtYaw(150)) > Math.toRadians(60));
        for (int b = 0; b < 3; b++) {
            assertEquals(Math.toRadians(limits[b]), HumanoidFixture.localAngle(skeleton, pose, BONES[b]), 1e-4);
        }
    }

    @Test
    void rejectsUnconnectedChains() {
        assertThrows(IllegalArgumentException.class, () -> new AimConstraintChain(skeleton, List.of(
                new AimConstraintChain.Link("handL", 0.5f, 1f), new AimConstraintChain.Link("head", 0.5f, 1f)),
                new Vector3f(0f, 0f, 1f)));
    }
}
