package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Deterministische Quaternion- und Trägheitstensor-Arithmetik ({@code #3627}).
 */
class DeterministicRigidMathTest {

    private static final int ITERATIONS = 100_000;

    /**
     * Akzeptanz {@code #3627}: identische Bitmuster der Tensoren und Quaternion-Multiplikationen über 100.000
     * Iterationen (Cross-Check zwischen unabhängigen Threads und gegen eine skalar ausgeschriebene Referenz),
     * ohne NaN und ohne Drift.
     */
    @Test
    void tensorsAndQuaternionProductsAreBitIdenticalOver100kIterations() throws Exception {
        long[] main = run();
        long[] worker = CompletableFuture.supplyAsync(DeterministicRigidMathTest::run).get();
        long[] again = run();
        assertArrayEquals(main, worker, "cross-thread bit pattern");
        assertArrayEquals(main, again, "repeat bit pattern");
    }

    @Test
    void quaternionProductMatchesScalarReferenceBitwise() {
        Quat a = Quat.fromAxisAngle(new Vec3(0.3, -1.2, 0.7), 1.1);
        Quat b = Quat.fromAxisAngle(new Vec3(-2.0, 0.4, 0.9), -0.4);
        for (int i = 0; i < ITERATIONS; i++) {
            Quat p = a.mul(b);
            // Hamilton-Produkt, identische Auswertungsreihenfolge, ohne FMA.
            double rx = a.w() * b.x() + a.x() * b.w() + a.y() * b.z() - a.z() * b.y();
            double ry = a.w() * b.y() - a.x() * b.z() + a.y() * b.w() + a.z() * b.x();
            double rz = a.w() * b.z() + a.x() * b.y() - a.y() * b.x() + a.z() * b.w();
            double rw = a.w() * b.w() - a.x() * b.x() - a.y() * b.y() - a.z() * b.z();
            assertEquals(Double.doubleToRawLongBits(rx), Double.doubleToRawLongBits(p.x()));
            assertEquals(Double.doubleToRawLongBits(ry), Double.doubleToRawLongBits(p.y()));
            assertEquals(Double.doubleToRawLongBits(rz), Double.doubleToRawLongBits(p.z()));
            assertEquals(Double.doubleToRawLongBits(rw), Double.doubleToRawLongBits(p.w()));
            a = b;
            b = p.normalize();
        }
    }

    @Test
    void longIntegrationHasNoNanAndNoDrift() {
        Mat3 local = Mat3.diagonal(1.0 / 0.4, 1.0 / 1.7, 1.0 / 2.9);
        Quat q = Quat.IDENTITY;
        Vec3 omega = new Vec3(0.7, -1.3, 2.1);
        double trace0 = local.trace();
        double det0 = local.determinant();
        for (int i = 0; i < ITERATIONS; i++) {
            q = q.integrate(omega, 1.0 / 60.0);
            Mat3 world = Mat3.worldTensor(q, local);
            assertTrue(q.isFinite() && world.isFinite());
            if (i % 997 == 0) {
                assertEquals(1.0, Math.sqrt(q.lengthSquared()), 1e-14, "quaternion norm drift");
                assertEquals(trace0, world.trace(), 1e-9, "trace invariant under rotation");
                assertEquals(det0, world.determinant(), 1e-9, "determinant invariant under rotation");
                assertEquals(world.m01(), world.m10(), 1e-12, "symmetry");
                assertEquals(world.m02(), world.m20(), 1e-12, "symmetry");
                assertEquals(world.m12(), world.m21(), 1e-12, "symmetry");
            }
        }
        // Rotation um die Achse von omega lässt die Achse invariant.
        Vec3 axis = omega.normalize();
        Vec3 rotated = q.rotate(axis);
        assertEquals(0.0, rotated.sub(axis).length(), 1e-9);
    }

    @Test
    void skewMatrixAndInverseAreConsistent() {
        Vec3 v = new Vec3(1.5, -2.0, 0.25);
        Vec3 u = new Vec3(-0.3, 0.8, 4.0);
        Vec3 viaSkew = Mat3.skew(v).transform(u);
        Vec3 cross = v.cross(u);
        assertEquals(0.0, viaSkew.sub(cross).length(), 0.0);
        Mat3 m = new Mat3(4, 1, 0, 1, 3, 0.5, 0, 0.5, 2);
        Mat3 id = m.mul(m.inverse());
        assertEquals(1.0, id.m00(), 1e-14);
        assertEquals(0.0, id.m01(), 1e-14);
        assertEquals(1.0, id.m22(), 1e-14);
        assertEquals(Mat3.ZERO, Mat3.ZERO.inverse());
        Quat small = Quat.exp(new Vec3(1e-9, 0, 0));
        assertEquals(1.0, small.w(), 1e-15);
        assertEquals(5e-10, small.x(), 1e-20);
        Mat3 r = Quat.fromAxisAngle(Vec3.UNIT_Z, Math.PI / 2).toMat3();
        Vec3 x = r.transform(Vec3.UNIT_X);
        assertEquals(1.0, x.y(), 1e-15);
    }

    private static long[] run() {
        Mat3 local = Mat3.diagonal(1.0 / 0.4, 1.0 / 1.7, 1.0 / 2.9);
        Quat q = Quat.fromAxisAngle(new Vec3(1, 2, 3), 0.25);
        Quat acc = Quat.IDENTITY;
        long hash = 0x3627L;
        Mat3 world = local;
        for (int i = 0; i < ITERATIONS; i++) {
            Vec3 omega = new Vec3(Math.sin(i * 0.001), 1.0 - (i % 17) * 0.1, (i % 5) * 0.3);
            q = q.integrate(omega, 1.0 / 60.0);
            acc = acc.mul(q).normalize();
            world = Mat3.worldTensor(q, local).add(Mat3.skew(omega).scale(1e-3));
            hash = hash * 31 + Double.doubleToRawLongBits(world.m01()) + Double.doubleToRawLongBits(acc.w());
        }
        return new long[] {
            hash,
            Double.doubleToRawLongBits(q.x()), Double.doubleToRawLongBits(q.y()),
            Double.doubleToRawLongBits(q.z()), Double.doubleToRawLongBits(q.w()),
            Double.doubleToRawLongBits(acc.x()), Double.doubleToRawLongBits(acc.w()),
            Double.doubleToRawLongBits(world.m00()), Double.doubleToRawLongBits(world.m12()),
            Double.doubleToRawLongBits(world.m22()),
        };
    }
}
