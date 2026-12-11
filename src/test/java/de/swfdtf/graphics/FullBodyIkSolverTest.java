package de.swfdtf.graphics;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static de.swfdtf.graphics.FullBodyIkSolver.Effector.HEAD;
import static de.swfdtf.graphics.FullBodyIkSolver.Effector.LEFT_FOOT;
import static de.swfdtf.graphics.FullBodyIkSolver.Effector.LEFT_HAND;
import static de.swfdtf.graphics.FullBodyIkSolver.Effector.PELVIS;
import static de.swfdtf.graphics.FullBodyIkSolver.Effector.RIGHT_FOOT;
import static de.swfdtf.graphics.FullBodyIkSolver.Effector.RIGHT_HAND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4834}: Ziel außerhalb der Armreichweite beugt den Oberkörper, Bone-Längen bleiben. */
class FullBodyIkSolverTest {

    private final SkeletonAsset skeleton = HumanoidFixture.skeleton();

    private FullBodyIkSolver solver() {
        return new FullBodyIkSolver(skeleton, Map.of(LEFT_HAND, "handL", RIGHT_HAND, "handR",
                LEFT_FOOT, "footL", RIGHT_FOOT, "footR", HEAD, "head", PELVIS, "pelvis"));
    }

    private Vector3f position(PoseBuffer pose, String bone) {
        return HumanoidFixture.position(skeleton, pose, bone);
    }

    @Test
    void reachingBeyondArmLengthBendsTheTorsoWithoutStretchingBones() {
        PoseBuffer bind = new PoseBuffer(skeleton, 1);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        Vector3f shoulder = position(bind, "upperArmR");
        float arm = shoulder.distance(position(bind, "forearmR"))
                + position(bind, "forearmR").distance(position(bind, "handR"));
        Vector3f target = new Vector3f(-0.15f, 1.1f, 0.65f);
        assertTrue(shoulder.distance(target) > arm * 1.3f, "Ziel liegt außerhalb der Armreichweite");

        FullBodyIkSolver solver = solver();
        solver.setTarget(RIGHT_HAND, target);
        float error = solver.solve(pose, 0);

        assertTrue(error < 0.01f, "Restfehler " + error);
        assertTrue(position(pose, "handR").distance(target) < 0.01f);
        float lean = position(pose, "spine3").z - position(pose, "pelvis").z;
        assertTrue(lean > 0.15f, "Brust neigt sich über das Becken nach vorn: " + lean);
        assertTrue(position(pose, "pelvis").z < position(bind, "pelvis").z - 0.05f, "Becken gleicht nach hinten aus");
        assertTrue(position(pose, "head").y < position(bind, "head").y - 0.02f, "Kopf senkt sich");
        // Natürlich: die Beugung verteilt sich auf mehrere Gelenke, jedes bleibt in seiner Grenze.
        int bent = 0;
        for (String bone : new String[] {"pelvis", "spine1", "spine2", "spine3"}) {
            float degrees = (float) Math.toDegrees(HumanoidFixture.localAngle(skeleton, pose, bone));
            assertTrue(degrees <= (bone.equals("pelvis") ? 45.01f : 35.01f), bone + " " + degrees);
            bent += degrees > 5f ? 1 : 0;
        }
        assertTrue(bent >= 3, "gebeugte Gelenke " + bent);
        for (String foot : new String[] {"footL", "footR"}) {
            assertTrue(position(pose, foot).distance(position(bind, foot)) < 0.005f, foot);
        }
        HumanoidFixture.assertBoneLengthsUnchanged(skeleton, pose);
        for (int b = 1; b < skeleton.boneCount(); b++) {
            for (int ch = PoseBuffer.TX; ch <= PoseBuffer.TZ; ch++) {
                assertEquals(bind.get(ch, 0, b), pose.get(ch, 0, b), 0f);
            }
        }
        System.out.printf("#4834 Restfehler %.2f mm, Rumpfneigung %.0f cm%n", error * 1000f, lean * 100f);
    }

    @Test
    void preservesCenterOfMass() {
        Vector3f target = new Vector3f(-0.15f, 1.1f, 0.65f);
        float[] drift = new float[2];
        for (int i = 0; i < 2; i++) {
            FullBodyIkSolver solver = solver();
            solver.setCenterOfMassWeight(i);
            solver.setTarget(RIGHT_HAND, target);
            PoseBuffer pose = new PoseBuffer(skeleton, 1);
            Vector3f before = solver.centerOfMass(pose, 0);
            solver.solve(pose, 0);
            Vector3f after = solver.centerOfMass(pose, 0);
            drift[i] = (float) Math.hypot(after.x - before.x, after.z - before.z);
        }
        System.out.printf("#4834 Schwerpunktdrift ohne %.1f cm, mit %.1f cm%n", drift[0] * 100f, drift[1] * 100f);
        assertTrue(drift[0] > 0.05f);
        assertTrue(drift[1] < 0.02f);
    }

    @Test
    void reachableTargetLeavesTheTorsoAlone() {
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        FullBodyIkSolver solver = solver();
        solver.setCenterOfMassWeight(0f);
        Vector3f target = position(pose, "upperArmR").add(0f, -0.25f, 0.3f);
        solver.setTarget(RIGHT_HAND, target);
        assertTrue(solver.solve(pose, 0) < 0.01f);
        for (String bone : new String[] {"pelvis", "spine1", "spine2", "spine3", "clavicleR"}) {
            assertEquals(0f, HumanoidFixture.localAngle(skeleton, pose, bone), 1e-5f, bone);
        }
    }

    @Test
    void supportsHeadFootAndPelvisEffectors() {
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        FullBodyIkSolver solver = solver();
        Vector3f pelvis = position(pose, "pelvis").add(0f, -0.2f, 0f);
        Vector3f foot = position(pose, "footL").add(0.05f, 0.1f, 0.15f);
        Vector3f head = position(pose, "head").add(0f, -0.25f, 0.15f);
        solver.setTarget(PELVIS, pelvis);
        solver.setTarget(LEFT_FOOT, foot);
        solver.setTarget(HEAD, head);
        float error = solver.solve(pose, 0);
        assertTrue(error < 0.015f, "Restfehler " + error);
        assertTrue(position(pose, "pelvis").distance(pelvis) < 1e-4f);
        assertTrue(position(pose, "footL").distance(foot) < 1e-3f);
        HumanoidFixture.assertBoneLengthsUnchanged(skeleton, pose);
    }
}
