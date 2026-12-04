package de.swfdtf.graphics;

import de.swfdtf.math.KagayakiMath2D.Mat3x2;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1042}: Vorwärtskinematik über beliebig tiefe Knochenbäume. */
class Skeleton2DTest {

    private static Mat3x2 trs(double x, double y, double rot, double sx, double sy) {
        double c = de.swfdtf.math.KagayakiMath2D.cos(rot);
        double s = de.swfdtf.math.KagayakiMath2D.sin(rot);
        return new Mat3x2().set(c * sx, -s * sy, s * sx, c * sy, x, y);
    }

    @Test
    void rootRotationTransformsAllLeafJointsExactlyAccordingToComposedMat3x2Chain() {
        Skeleton2D sk = new Skeleton2D();
        int depth = 12;
        List<BoneNode2D> bones = new ArrayList<>();
        List<double[]> locals = new ArrayList<>();
        BoneNode2D parent = null;
        for (int i = 0; i < depth; i++) {
            BoneNode2D b = sk.addBone("b" + i, parent, 10.0);
            double[] l = {i == 0 ? 5.0 : 10.0 + i, i == 0 ? -3.0 : 0.5 * i, 0.1 * i - 0.3, 1.0 + 0.02 * i, 1.0};
            b.setLocal(l[0], l[1], l[2], l[3], l[4]);
            locals.add(l);
            bones.add(b);
            parent = b;
        }
        // Wurzel rotieren: Wurzeldrehung 1,2 rad
        bones.get(0).setLocal(5.0, -3.0, 1.2, 1.0, 1.0);
        locals.set(0, new double[] {5.0, -3.0, 1.2, 1.0, 1.0});
        sk.update();

        Mat3x2 expected = new Mat3x2().identity();
        for (int i = 0; i < depth; i++) {
            double[] l = locals.get(i);
            expected = new Mat3x2().mul(expected, trs(l[0], l[1], l[2], l[3], l[4]));
            Mat3x2 w = bones.get(i).worldMatrix();
            assertEquals(expected.m00, w.m00, 0.0);
            assertEquals(expected.m01, w.m01, 0.0);
            assertEquals(expected.m10, w.m10, 0.0);
            assertEquals(expected.m11, w.m11, 0.0);
            assertEquals(expected.tx, w.tx, 0.0);
            assertEquals(expected.ty, w.ty, 0.0);
        }
    }

    @Test
    void rotatingTheRootByNinetyDegreesTurnsAStraightChainOntoTheYAxis() {
        Skeleton2D sk = new Skeleton2D();
        BoneNode2D parent = null;
        List<BoneNode2D> chain = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            BoneNode2D b = sk.addBone("c" + i, parent, 10.0);
            b.setLocal(i == 0 ? 0.0 : 10.0, 0.0, 0.0, 1.0, 1.0);
            chain.add(b);
            parent = b;
        }
        sk.update();
        assertEquals(50.0, chain.get(5).worldX(), 1e-12);
        chain.get(0).setRotation(Math.PI / 2.0);
        sk.update();
        for (int i = 0; i < 6; i++) {
            assertEquals(0.0, chain.get(i).worldX(), 1e-9);
            assertEquals(10.0 * i, chain.get(i).worldY(), 1e-9);
        }
        assertEquals(0.0, chain.get(5).tipX(), 1e-9);
        assertEquals(60.0, chain.get(5).tipY(), 1e-9);
    }

    @Test
    void scaleOfAParentScalesChildOffsets() {
        Skeleton2D sk = new Skeleton2D();
        BoneNode2D root = sk.addBone("root", null, 1.0);
        root.setLocal(0.0, 0.0, 0.0, 2.0, 3.0);
        BoneNode2D child = sk.addBone("child", root, 1.0);
        child.setLocal(10.0, 10.0, 0.0, 1.0, 1.0);
        sk.update();
        assertEquals(20.0, child.worldX(), 1e-12);
        assertEquals(30.0, child.worldY(), 1e-12);
    }

    @Test
    void veryDeepTreesAreEvaluatedIteratively() {
        Skeleton2D sk = new Skeleton2D();
        BoneNode2D parent = null;
        BoneNode2D last = null;
        for (int i = 0; i < 50_000; i++) {
            last = sk.addBone("d" + i, parent, 1.0);
            last.setLocal(i == 0 ? 0.0 : 1.0, 0.0, 0.0, 1.0, 1.0);
            parent = last;
        }
        sk.update();
        assertEquals(49_999.0, last.worldX(), 1e-6);
    }

    @Test
    void reparentingKeepsParentsBeforeChildrenAndRejectsCycles() {
        Skeleton2D sk = new Skeleton2D();
        BoneNode2D a = sk.addBone("a", null, 1.0);
        BoneNode2D b = sk.addBone("b", null, 1.0);
        BoneNode2D c = sk.addBone("c", a, 1.0);
        sk.reparent(a, b);
        List<BoneNode2D> order = sk.topologicalOrder();
        assertTrue(order.indexOf(b) < order.indexOf(a));
        assertTrue(order.indexOf(a) < order.indexOf(c));
        assertSame(b, a.parent());
        assertThrows(IllegalArgumentException.class, () -> sk.reparent(b, c));
        assertThrows(IllegalArgumentException.class, () -> sk.addBone("a", null, 1.0));
    }
}
