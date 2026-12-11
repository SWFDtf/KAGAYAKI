package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4836}: Nebenhand bleibt bei Ziel-Animation unter 2 mm am Griff-Socket. */
class TwoHandedGripIkTest {

    private final SkeletonAsset skeleton = HumanoidFixture.skeleton();

    private void aimPose(float t, PoseBuffer pose) {
        float s = (float) Math.sin(t * 5f);
        float c = (float) Math.cos(t * 3f);
        HumanoidFixture.rotate(skeleton, pose, "spine2", new Quaternionf().rotationY(0.35f * s));
        HumanoidFixture.rotate(skeleton, pose, "upperArmR",
                new Quaternionf().rotationXYZ(-0.5f + 0.2f * c, 0.2f * s, 0.2f));
        HumanoidFixture.rotate(skeleton, pose, "forearmR", new Quaternionf().rotationX(-1.2f + 0.2f * s));
    }

    /** Griff so wählen, dass er in der Ausgangshaltung vor der Brust liegt. */
    private BoneSocket grip() {
        PoseBuffer base = new PoseBuffer(skeleton, 1);
        aimPose(0f, base);
        float[] model = new float[skeleton.boneCount() * 16];
        skeleton.computeModelMatrices(base, 0, model);
        Matrix4f hand = new Matrix4f().set(model, skeleton.indexOf("handR") * 16);
        Matrix4f wanted = new Matrix4f().translation(0.02f, 1.35f, 0.32f).rotateY(0.4f);
        return new BoneSocket("rifle", "handR", new Matrix4f()).child("grip", hand.invert().mul(wanted));
    }

    @Test
    void offHandStaysWithinTwoMillimetresOfTheGripSocket() {
        BoneSocket grip = grip();
        TwoHandedGripIk ik = new TwoHandedGripIk(skeleton, "upperArmL", "forearmL", "handL", grip);
        ClipAsset clip = HumanoidFixture.clip(skeleton, 121, 60f, this::aimPose);
        Vector3f pole = new Vector3f(0.6f, 0.9f, -0.2f);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        float[] model = new float[skeleton.boneCount() * 16];
        float worst = 0f;
        float travel = 0f;
        Vector3f first = null;
        for (int frame = 0; frame <= 480; frame++) {
            clip.sample(frame / 240f, pose, 0);
            ik.solve(pose, 0, pole, 0.5f);
            skeleton.computeModelMatrices(pose, 0, model);
            Matrix4f socket = grip.modelMatrix(skeleton, model);
            Vector3f target = socket.getTranslation(new Vector3f());
            Vector3f hand = HumanoidFixture.position(skeleton, pose, "handL");
            worst = Math.max(worst, hand.distance(target));
            if (first == null) {
                first = target;
            }
            travel = Math.max(travel, first.distance(target));
            Quaternionf handRotation = new Matrix4f().set(model, skeleton.indexOf("handL") * 16)
                    .getNormalizedRotation(new Quaternionf());
            assertEquals(1f, Math.abs(handRotation.dot(socket.getNormalizedRotation(new Quaternionf()))), 1e-4f);
        }
        HumanoidFixture.assertBoneLengthsUnchanged(skeleton, pose);
        System.out.printf("#4836 max. Abweichung %.5f mm bei %.1f cm Griffweg%n", worst * 1000f, travel * 100f);
        assertTrue(travel > 0.05f, "Die Animation muss den Griff bewegen");
        assertTrue(worst < 0.002f, "Abweichung " + worst);
    }

    @Test
    void elbowFollowsThePoleTarget() {
        TwoHandedGripIk ik = new TwoHandedGripIk(skeleton, "upperArmL", "forearmL", "handL", grip());
        PoseBuffer outward = new PoseBuffer(skeleton, 1);
        aimPose(0f, outward);
        PoseBuffer upward = new PoseBuffer(skeleton, 1);
        aimPose(0f, upward);
        ik.solve(outward, 0, new Vector3f(1f, 1.2f, 0f), 1f);
        ik.solve(upward, 0, new Vector3f(0.2f, 2.5f, 0f), 1f);
        assertTrue(HumanoidFixture.position(skeleton, outward, "forearmL").x
                > HumanoidFixture.position(skeleton, upward, "forearmL").x + 0.05f);
        assertTrue(HumanoidFixture.position(skeleton, upward, "forearmL").y
                > HumanoidFixture.position(skeleton, outward, "forearmL").y + 0.05f);
    }

    @Test
    void reportsResidualWhenGripIsOutOfReach() {
        BoneSocket far = new BoneSocket("far", "handR", new Matrix4f().translation(-2f, 0f, 0f));
        TwoHandedGripIk ik = new TwoHandedGripIk(skeleton, "upperArmL", "forearmL", "handL", far);
        assertTrue(ik.solve(new PoseBuffer(skeleton, 1), 0, new Vector3f(1f, 1f, 0f), 1f) > 1f);
    }
}
