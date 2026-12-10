package de.swfdtf.graphics;

import de.swfdtf.graphics.TargetGroupFraming.Member;
import de.swfdtf.graphics.TargetGroupFraming.Mode;
import de.swfdtf.graphics.TargetGroupFraming.Settings;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1640}: Bei Auseinanderlaufen von 2 Akteuren bleiben beide dauerhaft innerhalb des 85-%-Safe-Frames.
 */
class TargetGroupFramingTest {

    private static final double ASPECT = 16.0 / 9.0;
    private static final double SAFE = 0.85;
    private static final double RADIUS = 0.5;

    /** Leicht nach unten geneigte Kamera, damit die Tiefenstaffelung der Akteure mitgeprüft wird. */
    private static final Quat ROTATION = Quat.fromAxisAngle(new Vec3(1, 0, 0), Math.toRadians(-15.0));

    private static Settings settings(Mode mode) {
        return new Settings(mode, ROTATION, ASPECT, SAFE, 6.0, 80.0, 40.0, 25.0, 100.0, 0.5);
    }

    /** Unabhängige Projektion: größte Abweichung eines Akteurs samt Radius vom Bildmittelpunkt (normiert). */
    private static double worstNdc(VirtualCamera.State s, List<Member> members) {
        double tanY = Math.tan(Math.toRadians(s.fovDegrees()) * 0.5);
        double worst = 0.0;
        for (Member m : members) {
            Vec3 c = s.rotation().inverseRotate(m.position().sub(s.position()));
            double depth = -c.z();
            assertTrue(depth > 0.0, "Akteur liegt vor der Kamera");
            worst = Math.max(worst, (Math.abs(c.x()) + m.radius()) / (depth * tanY * ASPECT));
            worst = Math.max(worst, (Math.abs(c.y()) + m.radius()) / (depth * tanY));
        }
        return worst;
    }

    @Test
    void twoActorsDivergingStayInsideSafeFrameInEveryTickWithDolly() {
        TargetGroupFraming framing = new TargetGroupFraming(settings(Mode.DOLLY), 2.8);
        double worst = 0.0;
        double maxDistance = 0.0;
        double previousDistance = 0.0;
        double maxJump = 0.0;
        int frames = 1200;
        for (int i = 0; i < frames; i++) {
            double spread = 1.0 + 39.0 * i / (frames - 1);
            // Der zweite Akteur steht zusätzlich in der Tiefe versetzt, der erste ist doppelt so stark gewichtet.
            List<Member> group = List.of(new Member(new Vec3(-spread, 0.0, 2.0), 2.0, RADIUS),
                    new Member(new Vec3(spread, 0.5 * spread / 10.0, -3.0), 1.0, RADIUS));
            VirtualCamera.State s = framing.update(group, 1.0 / 60.0);
            assertFalse(framing.saturated(), "Grenzen in Frame " + i + " nicht erreicht");
            worst = Math.max(worst, worstNdc(s, group));
            maxDistance = Math.max(maxDistance, framing.distance());
            if (i > 0) {
                maxJump = Math.max(maxJump, Math.abs(framing.distance() - previousDistance));
            }
            previousDistance = framing.distance();
        }
        System.out.printf("[#1640] DOLLY: größte Abweichung %.4f (Grenze %.2f), größter Abstand %.1f m, größter "
                + "Abstandssprung %.3f m/Tick%n", worst, SAFE, maxDistance, maxJump);
        assertTrue(worst <= SAFE + 1e-9, "Safe-Frame eingehalten: " + worst);
        assertTrue(maxDistance > 40.0, "Kamera ist deutlich zurückgefahren: " + maxDistance);
        assertTrue(maxJump < 1.0, "Dolly stetig: " + maxJump);
    }

    @Test
    void fieldOfViewWidensWhenDollyLimitIsReached() {
        TargetGroupFraming framing = new TargetGroupFraming(settings(Mode.DOLLY), 2.8);
        double worst = 0.0;
        for (int i = 0; i < 600; i++) {
            double spread = 1.0 + 119.0 * i / 599.0;
            List<Member> group = List.of(new Member(new Vec3(-spread, 0.0, 0.0), 1.0, RADIUS),
                    new Member(new Vec3(spread, 0.0, 0.0), 1.0, RADIUS));
            VirtualCamera.State s = framing.update(group, 1.0 / 60.0);
            if (!framing.saturated()) {
                worst = Math.max(worst, worstNdc(s, group));
            }
        }
        System.out.printf("[#1640] Dolly-Grenze: Abstand %.1f m, FOV %.1f° (Basis 40°), größte Abweichung %.4f%n",
                framing.distance(), framing.fovDegrees(), worst);
        assertEquals(80.0, framing.distance(), 1e-9);
        assertTrue(framing.fovDegrees() > 40.0, "FOV wurde geweitet");
        assertTrue(worst <= SAFE + 1e-9, "Safe-Frame eingehalten bis zur Grenze: " + worst);
    }

    @Test
    void fovModeKeepsDistanceFixedAndStaysInsideSafeFrame() {
        TargetGroupFraming framing = new TargetGroupFraming(settings(Mode.FOV), 2.8);
        double worst = 0.0;
        for (int i = 0; i < 900; i++) {
            double spread = 0.5 + 6.0 * i / 899.0;
            List<Member> group = List.of(new Member(new Vec3(-spread, 0.0, 0.0), 1.0, RADIUS),
                    new Member(new Vec3(spread, 1.0, 1.0), 1.0, RADIUS));
            VirtualCamera.State s = framing.update(group, 1.0 / 60.0);
            assertFalse(framing.saturated(), "Frame " + i);
            assertEquals(6.0, framing.distance(), 1e-12);
            worst = Math.max(worst, worstNdc(s, group));
        }
        System.out.printf("[#1640] FOV-Modus: FOV %.1f°, größte Abweichung %.4f%n", framing.fovDegrees(), worst);
        assertTrue(worst <= SAFE + 1e-9, "Safe-Frame eingehalten: " + worst);
        assertTrue(framing.fovDegrees() > 25.0);
    }

    @Test
    void camerasShrinkSmoothlyWhenActorsReturnButNeverLoseVisibility() {
        TargetGroupFraming framing = new TargetGroupFraming(settings(Mode.DOLLY), 2.8);
        double worst = 0.0;
        double previous = Double.NaN;
        double maxDrop = 0.0;
        for (int i = 0; i < 1500; i++) {
            double spread = i < 600 ? 1.0 + 30.0 * i / 599.0 : Math.max(1.0, 31.0 - (i - 600) * 0.2);
            List<Member> group = List.of(new Member(new Vec3(-spread, 0.0, 0.0), 1.0, RADIUS),
                    new Member(new Vec3(spread, 0.0, 0.0), 1.0, RADIUS));
            VirtualCamera.State s = framing.update(group, 1.0 / 60.0);
            worst = Math.max(worst, worstNdc(s, group));
            if (!Double.isNaN(previous)) {
                maxDrop = Math.max(maxDrop, previous - framing.distance());
            }
            previous = framing.distance();
        }
        assertTrue(worst <= SAFE + 1e-9, "Safe-Frame eingehalten: " + worst);
        assertTrue(maxDrop < 2.0, "Rückfahrt gedämpft statt Sprung: " + maxDrop);
    }

    @Test
    void weightedBoundingSphereEnclosesAllMembersAndFollowsWeights() {
        List<Member> group = List.of(new Member(new Vec3(0, 0, 0), 3.0, 0.5), new Member(new Vec3(8, 0, 0), 1.0, 1.0),
                new Member(new Vec3(0, 6, 0), 0.0, 0.25));
        TargetGroupFraming.Sphere sphere = TargetGroupFraming.boundingSphere(group);
        assertEquals(2.0, sphere.center().x(), 1e-12, "gewichteter Schwerpunkt");
        assertEquals(0.0, sphere.center().y(), 1e-12);
        for (Member m : group) {
            assertTrue(m.position().sub(sphere.center()).length() + m.radius() <= sphere.radius() + 1e-12);
        }
        TargetGroupFraming.Sphere unweighted = TargetGroupFraming.boundingSphere(List.of(
                new Member(new Vec3(0, 0, 0), 0.0, 0.0), new Member(new Vec3(4, 0, 0), 0.0, 0.0)));
        assertEquals(2.0, unweighted.center().x(), 1e-12, "bei Gesamtgewicht 0 das ungewichtete Mittel");
    }

    @Test
    void saturationIsReportedWhenGroupExceedsAllLimits() {
        TargetGroupFraming framing = new TargetGroupFraming(settings(Mode.DOLLY), 2.8);
        List<Member> group = List.of(new Member(new Vec3(-5000, 0, 0), 1.0, 0.5), new Member(new Vec3(5000, 0, 0), 1.0,
                0.5));
        framing.update(group, 1.0 / 60.0);
        assertTrue(framing.saturated());
        assertEquals(100.0, framing.fovDegrees(), 1e-9);
    }
}
