package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4862}: auf einem 30°-Hang berühren beide Füße den Boden bei Knie-Innenwinkeln
 * unter 175°, das Becken wird abgesenkt und der Oberkörper bergauf geneigt.
 */
class PelvisAdjustSolverTest {

    @Test
    void bothFeetTouchThirtyDegreeSlopeWithKneesBelowOneHundredSeventyFiveDegrees() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        RigPose rig = new RigPose(skeleton);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);

        int footL = skeleton.indexOf("footL");
        int footR = skeleton.indexOf("footR");
        float slopeRad = (float) Math.toRadians(30.0);
        // 30°-Hang quer/längs: linker Fuß tiefer, rechter Fuß höher
        float leftGroundY = -0.10f;
        float rightGroundY = leftGroundY + 0.2f * (float) Math.tan(slopeRad);

        PelvisAdjustSolver solver = new PelvisAdjustSolver(
                skeleton, "hips", "spine1",
                "upLegL", "legL", "footL",
                "upLegR", "legR", "footR");

        PelvisAdjustSolver.Result result = solver.solve(pose, 0, leftGroundY, rightGroundY, slopeRad);
        rig.load(pose, 0);

        assertEquals(leftGroundY, rig.position[footL].y, 0.002f, "Linker Fuß muss Hang berühren");
        assertEquals(rightGroundY, rig.position[footR].y, 0.002f, "Rechter Fuß muss Hang berühren");
        assertTrue(result.pelvisDrop() > 0.05f, "Becken muss abgesenkt werden");
        assertTrue(result.spineTiltRad() > 0.0f, "Oberkörper muss bergauf geneigt sein");
        assertTrue(result.leftKneeAngleDeg() < 175f,
                "Linkes Knie war " + result.leftKneeAngleDeg() + "° (Limit < 175°)");
        assertTrue(result.rightKneeAngleDeg() < 175f,
                "Rechtes Knie war " + result.rightKneeAngleDeg() + "° (Limit < 175°)");
    }
}
