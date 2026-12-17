package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mindestwinkelgröße der Schrift in jeder Position ({@code #6030}). */
class XrWorldTextboxTest {

    /** Unabhängige Messung: Winkel zwischen den Sehstrahlen zu Fuß und Kopf eines Versals. */
    private static double worstCapAngleDegrees(XrTextboxLayout box, XrPose head) {
        XrPose p = box.pose();
        Quaternionf q = new Quaternionf(p.qx(), p.qy(), p.qz(), p.qw());
        Quaternionf h = new Quaternionf(head.qx(), head.qy(), head.qz(), head.qw());
        double cap = XrWorldTextbox.CAP_HEIGHT * box.fontSize();
        double worst = 360;
        for (float side : new float[] {-0.032f, 0.032f}) {
            Vector3f eye = h.transform(new Vector3f(side, 0, 0)).add(head.px(), head.py(), head.pz());
            for (int ix = 0; ix <= 10; ix++) {
                for (int iy = 0; iy <= 6; iy++) {
                    float x = (ix / 10f - 0.5f) * box.width();
                    float y = (float) (-box.height() / 2 + iy / 6.0 * (box.height() - cap));
                    Vector3f a = q.transform(new Vector3f(x, y, 0)).add(p.px(), p.py(), p.pz()).sub(eye);
                    Vector3f b = q.transform(new Vector3f(x, (float) (y + cap), 0)).add(p.px(), p.py(), p.pz())
                            .sub(eye);
                    worst = Math.min(worst, Math.toDegrees(a.angle(b)));
                }
            }
        }
        return worst;
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void fontReachesConfiguredAngleInEveryPosition() {
        for (float minAngle : new float[] {0.5f, 1.0f, 2.0f}) {
            XrReadingRules rules = new XrReadingRules(minAngle, 0.75f, 3.0f);
            float[] steps = {-8, -3, -1.2f, -0.3f, 0, 0.3f, 1.2f, 3, 8};
            for (float x : steps) {
                for (float y : steps) {
                    for (float z : steps) {
                        XrWorldTextbox box = new XrWorldTextbox(rules, XrPose.at(0, 1.4f, -1.5f), 24, 8);
                        Quaternionf q = new Quaternionf().rotationYXZ(x, y / 6, z / 8);
                        XrPose head = new XrPose(x, 1.4f + y, -1.5f + z, q.x, q.y, q.z, q.w);
                        XrTextboxLayout layout = box.layout(head);
                        double angle = worstCapAngleDegrees(layout, head);
                        assertTrue(angle >= minAngle - 1e-3, minAngle + " @ " + x + "," + y + "," + z + ": " + angle);
                        assertTrue(layout.distance() >= 0.75f && layout.distance() <= 3.0f);
                    }
                }
            }
        }
    }

    @Test
    void boxStaysAnchoredInsideComfortRangeAndFacesTheHead() {
        XrWorldTextbox box = new XrWorldTextbox(XrReadingRules.DEFAULT, XrPose.at(0, 1.4f, -1.5f), 20, 5);
        XrPose a = box.layout(XrPose.at(0, 1.6f, 0)).pose();
        XrPose b = box.layout(XrPose.at(0.8f, 1.5f, -0.2f)).pose();
        assertEquals(a.px(), b.px(), 1e-6);
        assertEquals(a.pz(), b.pz(), 1e-6);
        Vector3f normal = new Quaternionf(b.qx(), b.qy(), b.qz(), b.qw()).transform(new Vector3f(0, 0, 1));
        Vector3f toHead = new Vector3f(0.8f - b.px(), 1.5f - b.py(), -0.2f - b.pz()).normalize();
        assertEquals(1, normal.dot(toHead), 1e-5);
        XrTextboxLayout far = box.layout(XrPose.at(0, 1.6f, 10));
        assertEquals(3.0f, far.distance(), 1e-6);
        XrTextboxLayout near = box.layout(XrPose.at(far.pose().px(), far.pose().py(), far.pose().pz() + 0.1f));
        assertEquals(0.75f, near.distance(), 1e-6);
    }
}
