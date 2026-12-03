package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3635}: Gesamtmasse, Schwerpunkt und Trägheitstensor eines L-förmigen Compound-Bodies
 * stimmen exakt mit der analytischen Rechnung (Parallel-Axis-Theorem) überein.
 */
class CompoundShapeTest {

    private static final double TOL = 1.0e-12;

    /** L-Profil: waagerechter Balken 4×1×1 (4 kg) und senkrechter 1×3×1 (3 kg) darüber. */
    private static CompoundShape lShape() {
        return new CompoundShape(List.of(
                new CompoundShape.Child(new BoxShape(new Vec3(2.0, 0.5, 0.5)), new Vec3(2.0, 0.5, 0), Quat.IDENTITY,
                        4.0),
                new CompoundShape.Child(new BoxShape(new Vec3(0.5, 1.5, 0.5)), new Vec3(0.5, 2.5, 0), Quat.IDENTITY,
                        3.0)));
    }

    @Test
    void massCenterAndTensorMatchAnalyticParallelAxisResult() {
        CompoundShape l = lShape();
        // analytisch (von Hand): M = 7, COM = (9,5/7 | 9,5/7 | 0)
        double cx = (4.0 * 2.0 + 3.0 * 0.5) / 7.0;
        double cy = (4.0 * 0.5 + 3.0 * 2.5) / 7.0;
        assertEquals(7.0, l.totalMass(), TOL);
        assertEquals(cx, l.centerOfMass().x(), TOL);
        assertEquals(cy, l.centerOfMass().y(), TOL);
        assertEquals(0.0, l.centerOfMass().z(), TOL);

        double[][] box = {{4, 1, 1, 4.0, 2.0, 0.5}, {1, 3, 1, 3.0, 0.5, 2.5}};
        double ixx = 0;
        double iyy = 0;
        double izz = 0;
        double ixy = 0;
        for (double[] b : box) {
            double w = b[0];
            double h = b[1];
            double d = b[2];
            double m = b[3];
            double dx = b[4] - cx;
            double dy = b[5] - cy;
            ixx += m / 12.0 * (h * h + d * d) + m * dy * dy;
            iyy += m / 12.0 * (w * w + d * d) + m * dx * dx;
            izz += m / 12.0 * (w * w + h * h) + m * (dx * dx + dy * dy);
            ixy += -m * dx * dy;
        }
        Mat3 t = l.inertiaAboutCenterOfMass();
        assertEquals(ixx, t.m00(), TOL);
        assertEquals(iyy, t.m11(), TOL);
        assertEquals(izz, t.m22(), TOL);
        assertEquals(ixy, t.m01(), TOL);
        assertEquals(ixy, t.m10(), TOL);
        assertEquals(0.0, t.m02(), TOL);
        assertEquals(0.0, t.m12(), TOL);
        assertEquals(0.0, t.m20(), TOL);
        assertEquals(0.0, t.m21(), TOL);
        // Skalierung auf die Körpermasse
        assertEquals(ixx * 2.0, l.localInertia(14.0).m00(), 1.0e-11);
    }

    @Test
    void childPositionsAreExpressedRelativeToCenterOfMass() {
        CompoundShape l = lShape();
        Vec3 weighted = Vec3.ZERO;
        for (CompoundShape.Child c : l.children()) {
            weighted = weighted.addScaled(c.position(), c.mass());
        }
        assertEquals(0.0, weighted.length(), 1.0e-12);
    }

    @Test
    void rotatedChildEqualsEquivalentUnrotatedChild() {
        Quat quarterTurn = Quat.fromAxisAngle(Vec3.UNIT_Z, Math.PI / 2.0);
        CompoundShape rotated = new CompoundShape(List.of(
                new CompoundShape.Child(new BoxShape(new Vec3(1.0, 0.5, 0.25)), new Vec3(1, 2, 0.5), quarterTurn, 2.0),
                new CompoundShape.Child(new SphereShape(0.4), new Vec3(-1, 0, 0), Quat.IDENTITY, 1.0)));
        CompoundShape plain = new CompoundShape(List.of(
                new CompoundShape.Child(new BoxShape(new Vec3(0.5, 1.0, 0.25)), new Vec3(1, 2, 0.5), Quat.IDENTITY,
                        2.0),
                new CompoundShape.Child(new SphereShape(0.4), new Vec3(-1, 0, 0), Quat.IDENTITY, 1.0)));
        Mat3 a = rotated.inertiaAboutCenterOfMass();
        Mat3 b = plain.inertiaAboutCenterOfMass();
        assertEquals(b.m00(), a.m00(), 1.0e-9);
        assertEquals(b.m11(), a.m11(), 1.0e-9);
        assertEquals(b.m22(), a.m22(), 1.0e-9);
        assertEquals(b.m01(), a.m01(), 1.0e-9);
        assertEquals(b.m02(), a.m02(), 1.0e-9);
        assertEquals(b.m12(), a.m12(), 1.0e-9);
    }

    @Test
    void capsuleInertiaMatchesNumericIntegration() {
        CapsuleShape capsule = new CapsuleShape(0.6, 0.3);
        double mass = 2.0;
        int n = 120;
        double ext = 0.9;
        double cell = 2.0 * ext / n;
        double ixx = 0;
        double iyy = 0;
        long count = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                for (int k = 0; k < n; k++) {
                    double x = -ext + (i + 0.5) * cell;
                    double y = -ext + (j + 0.5) * cell;
                    double z = -ext + (k + 0.5) * cell;
                    double cy = Math.max(-0.6, Math.min(0.6, y));
                    if (x * x + (y - cy) * (y - cy) + z * z <= 0.09) {
                        count++;
                        ixx += y * y + z * z;
                        iyy += x * x + z * z;
                    }
                }
            }
        }
        double dm = mass / count;
        Mat3 inertia = capsule.localInertia(mass);
        assertEquals(ixx * dm, inertia.m00(), 0.01 * inertia.m00());
        assertEquals(iyy * dm, inertia.m11(), 0.01 * inertia.m11());
        assertEquals(new SphereShape(0.3).localInertia(1.0).m00(), new CapsuleShape(0.0, 0.3).localInertia(1.0).m00(),
                1.0e-12);
    }

    @Test
    void supportFunctionIsHullOfAllChildren() {
        CompoundShape l = lShape();
        Vec3 far = l.localSupport(new Vec3(1, 1, 0));
        // (4, 1) bzw. (1, 4) liegen auf der Hülle; Stützpunkt in Richtung (1,1) ist die Ecke (4,1,.) oder (1,4,.)
        Vec3 com = l.centerOfMass();
        assertEquals(5.0, far.x() + com.x() + far.y() + com.y(), 1.0e-9);
        assertThrows(IllegalArgumentException.class, () -> new CompoundShape(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new CompoundShape(List.of(
                new CompoundShape.Child(l, Vec3.ZERO, Quat.IDENTITY, 1.0))));
    }

    @Test
    void sphereDropsIntoTheConcaveNotchOfAStaticCompound() {
        CompoundShape l = lShape();
        PhysicsWorld world = new PhysicsWorld();
        Vec3 com = l.centerOfMass();
        world.createBody(l, 0.0, com, Quat.IDENTITY);
        // Kerbe: x in (1,4), y > 1; die konvexe Hülle würde hier bei x = 2,5 erst bei y ≈ 2,5 tragen.
        RigidBody ball = world.createBody(new SphereShape(0.3), 0.5, new Vec3(2.5, 3.5, 0), Quat.IDENTITY);
        for (int i = 0; i < 300; i++) {
            world.step(1.0 / 60.0);
        }
        assertEquals(1.3, ball.position().y(), 0.03, "Kugel liegt auf dem waagerechten Balken, nicht auf der Hülle");
    }

    @Test
    void dynamicCompoundSettlesOnTheGroundOnItsLongBar() {
        CompoundShape l = lShape();
        PhysicsWorld world = new PhysicsWorld();
        world.createBody(new BoxShape(new Vec3(20, 0.5, 20)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        RigidBody body = world.createBody(l, 7.0, new Vec3(0, 3.0, 0), Quat.IDENTITY);
        for (int i = 0; i < 360; i++) {
            world.step(1.0 / 60.0);
        }
        assertEquals(l.centerOfMass().y(), body.position().y(), 0.02, "Balkenunterseite liegt auf dem Boden");
        assertTrue(Math.abs(body.orientation().w()) > 0.999, "nicht gekippt");
    }
}
