package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #6055}: Kopfgebundene Untertitel bleiben bei schnellen Kopfbewegungen lesbar und ruckfrei.
 */
class XrHeadLockedSubtitlesTest {

    @Test
    void fastHeadTurnFollowsSmoothlyStaysUprightAndRespectsSpeedLimit() {
        float maxDegPerSec = 120.0f;
        float dt = 1.0f / 90.0f;
        XrHeadLockedSubtitles subs = new XrHeadLockedSubtitles(1.5f, -0.25f, 0.2f, maxDegPerSec, 3.0f);

        XrPose initial = subs.update(XrPose.IDENTITY, dt);
        assertEquals(0.0f, subs.lastErrorDegrees(), 1e-3f);
        assertEquals(-1.5f, initial.pz(), 1e-4f);
        assertEquals(-0.25f, initial.py(), 1e-4f);

        // Plötzliche 90-Grad-Kopfdrehung nach rechts mit leichtem Roll (15 Grad).
        Quaternionf headRot = new Quaternionf()
                .rotationY((float) Math.toRadians(-90.0))
                .rotateZ((float) Math.toRadians(15.0));
        XrPose turned = new XrPose(0.0f, 1.6f, 0.0f, headRot.x, headRot.y, headRot.z, headRot.w);

        XrPose firstStep = subs.update(turned, dt);
        float initialError = subs.lastErrorDegrees();
        assertTrue(initialError > 80.0f, "Untertitel darf bei 90°-Ruck nicht sofort springen: " + initialError);

        float previousError = initialError;
        Vector3f previousDir = dirToPanel(turned, firstStep);
        for (int frame = 0; frame < 180; frame++) {
            XrPose pose = subs.update(turned, dt);
            Vector3f dir = dirToPanel(turned, pose);
            float stepDeg = (float) Math.toDegrees(previousDir.angle(dir));
            assertTrue(stepDeg <= maxDegPerSec * dt + 0.05f,
                    "Winkelgeschwindigkeit überschritten: " + stepDeg + "° in " + dt + "s");

            // Horizont der Textebene bleibt waagerecht (Roll ≈ 0).
            Quaternionf panelRot = new Quaternionf(pose.qx(), pose.qy(), pose.qz(), pose.qw());
            Vector3f right = panelRot.transform(new Vector3f(1.0f, 0.0f, 0.0f));
            assertEquals(0.0f, right.y, 1e-4f, "Untertitel muss lesbar/waagerecht bleiben");

            assertTrue(subs.lastErrorDegrees() <= previousError + 1e-3f,
                    "Nachführung muss monoton ohne Überschwinger konvergieren");
            previousError = subs.lastErrorDegrees();
            previousDir = dir;
        }
        assertTrue(subs.lastErrorDegrees() < 0.5f, "Nach 2 s muss der Untertitel zentriert sein");
    }

    @Test
    void smallHeadMotionInsideDeadzoneLeavesSubtitlesCalm() {
        XrHeadLockedSubtitles subs = new XrHeadLockedSubtitles(1.5f, 0.0f, 0.15f, 180.0f, 6.0f);
        XrPose start = subs.update(XrPose.IDENTITY, 1.0f / 60.0f);
        Quaternionf slight = new Quaternionf().rotationY((float) Math.toRadians(3.0));
        XrPose head = new XrPose(0.0f, 0.0f, 0.0f, slight.x, slight.y, slight.z, slight.w);
        XrPose after = subs.update(head, 1.0f / 60.0f);
        assertEquals(start.px(), after.px(), 1e-5f);
        assertEquals(start.pz(), after.pz(), 1e-5f);
    }

    @Test
    void rejectsInvalidParameters() {
        assertThrows(IllegalArgumentException.class,
                () -> new XrHeadLockedSubtitles(0.0f, 0.0f, 0.2f, 90.0f, 2.0f));
        XrHeadLockedSubtitles subs = new XrHeadLockedSubtitles(1.5f, 0.0f, 0.2f, 90.0f, 2.0f);
        assertThrows(IllegalArgumentException.class, () -> subs.update(XrPose.IDENTITY, 0.0f));
    }

    private static Vector3f dirToPanel(XrPose head, XrPose panel) {
        return new Vector3f(
                panel.px() - head.px(),
                panel.py() - (head.py() - 0.25f),
                panel.pz() - head.pz()).normalize();
    }
}
