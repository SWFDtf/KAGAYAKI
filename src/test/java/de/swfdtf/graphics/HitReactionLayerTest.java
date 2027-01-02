package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4860}: ein Treffer an der linken Schulter dreht den Oberkörper nach rechts,
 * proportional zur Impulsstärke, und klingt gedämpft wieder ab.
 */
class HitReactionLayerTest {

    private static float peakHeadShiftX(SkeletonAsset skeleton, float impulseX) {
        PoseBuffer base = new PoseBuffer(skeleton, 1);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        RigPose rig = new RigPose(skeleton);
        int shoulderL = skeleton.indexOf("shoulderL");
        int headEnd = skeleton.indexOf("headEnd");

        rig.load(base, 0);
        float restX = rig.position[headEnd].x;

        HitReactionLayer layer = new HitReactionLayer(skeleton);
        layer.addHit(base, 0, shoulderL, impulseX, 0f, 0f, 4, 0.7f);

        float peakShift = 0f;
        float dt = 1f / 60f;
        for (int f = 0; f < 30; f++) {
            layer.update(dt);
            pose.copyPose(base, 0, 0);
            layer.apply(pose, 0);
            rig.load(pose, 0);
            float shift = rig.position[headEnd].x - restX;
            if (shift > peakShift) {
                peakShift = shift;
            }
        }
        return peakShift;
    }

    @Test
    void leftShoulderHitRotatesUpperBodyRightProportionallyToImpulse() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        float shiftLight = peakHeadShiftX(skeleton, 8f);
        float shiftStrong = peakHeadShiftX(skeleton, 16f);

        System.out.printf("HitReactionLayer head shift X: light=%.4f m, strong=%.4f m (ratio=%.2f)%n",
                shiftLight, shiftStrong, shiftStrong / shiftLight);

        assertTrue(shiftLight > 0.01f, "Treffer an linker Schulter muss Oberkörper nach rechts (+X) drehen");
        assertTrue(shiftStrong > shiftLight, "Stärkerer Impuls muss stärkere Drehung erzeugen");
        assertEquals(2.0f, shiftStrong / shiftLight, 0.12f, "Drehung muss proportional zur Impulsstärke sein");
    }

    @Test
    void hitReactionDecaysBackToRest() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        PoseBuffer base = new PoseBuffer(skeleton, 1);
        int shoulderL = skeleton.indexOf("shoulderL");
        int spine2 = skeleton.indexOf("spine2");

        HitReactionLayer layer = new HitReactionLayer(skeleton);
        layer.addHit(base, 0, shoulderL, 12f, 0f, 0f, 4, 0.7f);
        assertTrue(layer.isActive());

        float dt = 1f / 60f;
        for (int f = 0; f < 180; f++) {
            layer.update(dt);
        }
        assertTrue(layer.deflection(spine2).length() < 0.005f, "Schwingung muss abklingen");
        assertFalse(layer.isActive(), "Nach Abklingzeit muss Layer wieder ruhig sein");
    }
}
