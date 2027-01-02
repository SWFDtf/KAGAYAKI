package de.swfdtf.tools;

import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4883}: Fußroll-Controller rollt Ferse, Ballen und Zehen in korrekter Reihenfolge.
 */
class ControlRigBuilderTest {

    private static SkeletonAsset footSkeleton() {
        String[] names = {"hips", "footL", "ballL", "toeL", "handL", "fingerL1", "fingerL2"};
        int[] parents = {-1, 0, 1, 2, 0, 4, 5};
        float[] bind = new float[names.length * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < names.length; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        bind[PoseBuffer.TY] = 1.0f;
        bind[PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TY] = -0.95f;
        bind[2 * PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TZ] = 0.12f;
        bind[3 * PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TZ] = 0.06f;
        return new SkeletonAsset("foot-rig", names, parents, bind, null);
    }

    @Test
    void footRollActivatesHeelThenBallThenToeInStrictOrder() {
        SkeletonAsset skeleton = footSkeleton();
        ControlRigBuilder.ControlRig rig = new ControlRigBuilder(skeleton)
                .addFootRoll("footRollL", "footL", "ballL", "toeL", 0.5f, 30f, 45f, 60f)
                .addFingerCurl("curlL", List.of("fingerL1", "fingerL2"), 75f)
                .build();

        assertEquals(1, rig.footRolls().size());
        assertEquals(1, rig.fingerCurls().size());
        ControlRigBuilder.FootRollControl roll = rig.footRolls().get(0);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);

        // Negativer Roll: nur Ferse aktiv
        ControlRigBuilder.FootRollAngles heel = roll.apply(pose, 0, -0.5f);
        assertEquals(15f, heel.heelDeg(), 1e-4f);
        assertEquals(0f, heel.ballDeg(), 1e-4f);
        assertEquals(0f, heel.toeDeg(), 1e-4f);

        // Neutralstellung: alle Gelenke auf 0°
        ControlRigBuilder.FootRollAngles neutral = roll.apply(pose, 0, 0f);
        assertEquals(0f, neutral.heelDeg(), 1e-4f);
        assertEquals(0f, neutral.ballDeg(), 1e-4f);
        assertEquals(0f, neutral.toeDeg(), 1e-4f);

        // Erste positive Hälfte: nur Ballen aktiv
        ControlRigBuilder.FootRollAngles ball = roll.apply(pose, 0, 0.25f);
        assertEquals(0f, ball.heelDeg(), 1e-4f);
        assertEquals(22.5f, ball.ballDeg(), 1e-4f);
        assertEquals(0f, ball.toeDeg(), 1e-4f);

        // Zweite positive Hälfte: Ballen am Anschlag, Zehe rollt ab
        ControlRigBuilder.FootRollAngles toe = roll.apply(pose, 0, 0.75f);
        assertEquals(0f, toe.heelDeg(), 1e-4f);
        assertEquals(45f, toe.ballDeg(), 1e-4f);
        assertEquals(30f, toe.toeDeg(), 1e-4f);
        assertTrue(Math.abs(pose.get(PoseBuffer.QX, 0, skeleton.indexOf("toeL"))) > 0.2f);

        // Finger-Kurl setzt lokale X-Rotationen auf alle Glieder
        rig.fingerCurls().get(0).apply(pose, 0, 1.0f);
        float qx1 = pose.get(PoseBuffer.QX, 0, skeleton.indexOf("fingerL1"));
        float qx2 = pose.get(PoseBuffer.QX, 0, skeleton.indexOf("fingerL2"));
        assertEquals(qx1, qx2, 1e-5f);
        assertEquals((float) Math.sin(Math.toRadians(37.5)), qx1, 1e-4f);
    }
}
