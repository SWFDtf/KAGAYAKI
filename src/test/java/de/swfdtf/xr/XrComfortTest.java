package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Komfortoptionen ohne GPU ({@code #6031}); die Sichtfeld-Messung liegt im {@code gpuTest}. */
class XrComfortTest {

    private static final Vector3f NO_SHAKE = new Vector3f();
    private static final float DT = 1f / 90;

    private static XrComfortSettings settings(boolean vignette, boolean snap, boolean reduce, boolean horizon) {
        return new XrComfortSettings(vignette, 30, snap, 45, reduce, horizon);
    }

    private static float yawDegrees(XrPose p) {
        Vector3f f = new Quaternionf(p.qx(), p.qy(), p.qz(), p.qw()).transform(new Vector3f(0, 0, -1));
        return (float) Math.toDegrees(Math.atan2(-f.x, -f.z));
    }

    @Test
    void vignetteClosesWhileMovingAndReopensAtRest() {
        XrComfort comfort = new XrComfort(settings(true, false, false, false));
        assertEquals(XrComfort.OPEN_DEGREES, comfort.update(XrPose.at(0, 0, 0), NO_SHAKE, 0, DT).apertureDegrees());
        assertEquals(30, comfort.update(XrPose.at(0, 0, -0.02f), NO_SHAKE, 0, DT).apertureDegrees());
        float aperture = 30;
        for (int i = 0; i < 90; i++) {
            aperture = comfort.update(XrPose.at(0, 0, -0.02f), NO_SHAKE, 0, DT).apertureDegrees();
        }
        assertEquals(XrComfort.OPEN_DEGREES, aperture);
        XrComfort off = new XrComfort(XrComfortSettings.OFF);
        off.update(XrPose.at(0, 0, 0), NO_SHAKE, 0, DT);
        assertEquals(XrComfort.OPEN_DEGREES, off.update(XrPose.at(1, 0, 0), NO_SHAKE, 0, DT).apertureDegrees());
    }

    @Test
    void snapTurnStepsOncePerStickDeflection() {
        XrComfort snap = new XrComfort(settings(false, true, false, false));
        for (int i = 0; i < 10; i++) {
            assertEquals(-45, yawDegrees(snap.update(XrPose.IDENTITY, NO_SHAKE, 1, DT).rig()), 1e-3);
        }
        snap.update(XrPose.IDENTITY, NO_SHAKE, 0, DT);
        assertEquals(-90, yawDegrees(snap.update(XrPose.IDENTITY, NO_SHAKE, 1, DT).rig()), 1e-3);
        XrComfort smooth = new XrComfort(XrComfortSettings.OFF);
        assertEquals(-1, yawDegrees(smooth.update(XrPose.IDENTITY, NO_SHAKE, 1, DT).rig()), 1e-3);
    }

    @Test
    void motionReductionDropsShakeAndHorizonLockRemovesPitchAndRoll() {
        Vector3f shake = new Vector3f(0, 0.05f, 0);
        XrComfortFrame reduced = new XrComfort(settings(false, false, true, false))
                .update(XrPose.at(0, 1, 0), shake, 0, DT);
        assertEquals(1, reduced.rig().py(), 1e-6);
        assertEquals(1.05f, new XrComfort(XrComfortSettings.OFF).update(XrPose.at(0, 1, 0), shake, 0, DT).rig().py(),
                1e-6);
        Quaternionf q = new Quaternionf().rotationYXZ(0.5f, 0.4f, 0.3f);
        XrPose tilted = new XrPose(0, 0, 0, q.x, q.y, q.z, q.w);
        XrPose level = new XrComfort(settings(false, false, false, true)).update(tilted, NO_SHAKE, 0, DT).rig();
        float[] horizon = XrComfort.horizonLine(level);
        assertEquals(0, horizon[0], 1e-6);
        assertEquals(1, horizon[1], 1e-6);
        assertEquals(0, horizon[2], 1e-6);
    }
}
