package de.swfdtf.graphics;

import de.swfdtf.graphics.SkinnedMesh2D.Mode;
import de.swfdtf.graphics.SkinnedMesh2D.Rigid2D;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1437}: Eine 180°-Gelenkdrehung zeigt mit Dual-Quaternion-Blending 0 % Candy-Wrapper-Volumenverlust
 * (Querschnittsbreite des Schlauchs bleibt exakt), während Linear-Blend-Skinning an der Gelenkmitte auf 0 kollabiert.
 */
class SkinnedMesh2DTest {

    private static final int COLUMNS = 61;
    private static final int ROWS = 5;
    private static final double HALF_WIDTH = 0.2;

    /** Schlauch entlang x in [-3, 3], Gelenk bei (px, py); Gewichtsrampe über 2 Einheiten um das Gelenk. */
    private static final class Tube {
        final SkinnedMesh2D mesh;
        final float[] rest;

        Tube(double px, double py) {
            int n = COLUMNS * ROWS;
            rest = new float[n * 2];
            int[] bones = new int[n * 4];
            float[] weights = new float[n * 4];
            for (int c = 0; c < COLUMNS; c++) {
                double x = -3.0 + 6.0 * c / (COLUMNS - 1);
                double w1 = Math.max(0.0, Math.min(1.0, (x + 1.0) / 2.0));
                for (int r = 0; r < ROWS; r++) {
                    int v = c * ROWS + r;
                    double y = -HALF_WIDTH + 2.0 * HALF_WIDTH * r / (ROWS - 1);
                    rest[2 * v] = (float) (px + x);
                    rest[2 * v + 1] = (float) (py + y);
                    bones[4 * v] = 0;
                    bones[4 * v + 1] = 1;
                    weights[4 * v] = (float) (1.0 - w1);
                    weights[4 * v + 1] = (float) w1;
                }
            }
            List<Integer> tris = new ArrayList<>();
            for (int c = 0; c < COLUMNS - 1; c++) {
                for (int r = 0; r < ROWS - 1; r++) {
                    int a = c * ROWS + r;
                    int b = (c + 1) * ROWS + r;
                    int d = a + 1;
                    int e = b + 1;
                    tris.addAll(List.of(a, b, d, d, b, e));
                }
            }
            int[] t = tris.stream().mapToInt(Integer::intValue).toArray();
            mesh = new SkinnedMesh2D(rest, bones, weights, t,
                    new Rigid2D[]{Rigid2D.IDENTITY, Rigid2D.IDENTITY});
        }

        /** Unterer Knochen bleibt stehen, oberer dreht um das Gelenk. */
        Rigid2D[] pose(double angle, double px, double py) {
            double c = Math.cos(angle);
            double s = Math.sin(angle);
            return new Rigid2D[]{Rigid2D.IDENTITY,
                new Rigid2D(angle, px - (c * px - s * py), py - (s * px + c * py))};
        }

        /** Kleinste Querschnittsbreite relativ zur Ruhebreite (1 = kein Verlust). */
        double minWidthRatio(float[] p) {
            double min = Double.MAX_VALUE;
            for (int c = 0; c < COLUMNS; c++) {
                int lo = c * ROWS;
                int hi = lo + ROWS - 1;
                double width = Math.hypot((double) p[2 * hi] - p[2 * lo], (double) p[2 * hi + 1] - p[2 * lo + 1]);
                min = Math.min(min, width / (2.0 * HALF_WIDTH));
            }
            return min;
        }
    }

    @Test
    void bindPoseReproducesRestMeshInBothModes() {
        Tube tube = new Tube(0.5, -1.0);
        Rigid2D[] bind = tube.pose(0.0, 0.5, -1.0);
        for (Mode mode : Mode.values()) {
            float[] out = tube.mesh.skin(bind, mode, null);
            for (int i = 0; i < out.length; i++) {
                assertEquals(tube.rest[i], out[i], 1e-5f, mode + " Bindepose Index " + i);
            }
        }
    }

    @Test
    void halfTurnJointKeepsFullCrossSectionWithDualQuaternionsAndCollapsesWithLinearBlend() {
        double px = 0.5;
        double py = -1.0;
        Tube tube = new Tube(px, py);
        Rigid2D[] pose = tube.pose(Math.PI, px, py);

        float[] lbs = tube.mesh.skin(pose, Mode.LINEAR_BLEND, null);
        float[] dqb = tube.mesh.skin(pose, Mode.DUAL_QUATERNION, null);

        double lbsRatio = tube.minWidthRatio(lbs);
        double dqbRatio = tube.minWidthRatio(dqb);
        double dqbVolumeLoss = Math.max(0.0, 1.0 - dqbRatio);
        double lbsVolumeLoss = 1.0 - lbsRatio;
        double restArea = tube.mesh.area(tube.rest);
        double lbsAreaLoss = 1.0 - tube.mesh.area(lbs) / restArea;
        double dqbAreaLoss = 1.0 - tube.mesh.area(dqb) / restArea;
        System.out.printf("[#1437] 180 Grad: Querschnittsverlust LBS = %.4f %%, DQB = %.6f %%; "
                        + "Flaechenverlust LBS = %.2f %%, DQB = %.2f %%%n",
                lbsVolumeLoss * 100.0, dqbVolumeLoss * 100.0, lbsAreaLoss * 100.0, dqbAreaLoss * 100.0);

        assertEquals(0.0, dqbVolumeLoss, 1e-5, "DQB: 0 % Querschnittsverlust bei 180°");
        assertEquals(1.0, dqbRatio, 1e-5, "DQB behält die volle Breite");
        assertTrue(lbsVolumeLoss > 0.99, "LBS kollabiert an der Gelenkmitte (Candy-Wrapper): " + lbsVolumeLoss);
        assertTrue(lbsAreaLoss > 0.05, "LBS verliert messbar Fläche: " + lbsAreaLoss);
        assertTrue(dqbAreaLoss < lbsAreaLoss / 5.0, "DQB verliert weit weniger Fläche als LBS");
    }

    @Test
    void dualQuaternionKeepsCrossSectionForEveryJointAngleUpToHalfTurn() {
        Tube tube = new Tube(0.0, 0.0);
        for (int deg = 0; deg <= 180; deg += 15) {
            float[] dqb = tube.mesh.skin(tube.pose(Math.toRadians(deg), 0.0, 0.0), Mode.DUAL_QUATERNION, null);
            assertEquals(1.0, tube.minWidthRatio(dqb), 1e-5, deg + "°");
        }
    }

    @Test
    void jointAngleSweepStaysFinite() {
        Tube tube = new Tube(0.0, 0.0);
        float[] out = new float[tube.rest.length];
        for (int i = 0; i <= 64; i++) {
            tube.mesh.skin(tube.pose(Math.PI * i / 64.0, 0.0, 0.0), Mode.DUAL_QUATERNION, out);
            for (float f : out) {
                assertTrue(Float.isFinite(f));
            }
        }
    }

    @Test
    void fourBonesPerVertexAreBlendedAndWeightsAreNormalized() {
        // Ein Vertex, 4 Knochen mit Gewicht 2/2/2/2 (nicht normiert) -> effektiv je 0,25.
        Rigid2D[] bind = {Rigid2D.IDENTITY, Rigid2D.IDENTITY, Rigid2D.IDENTITY, Rigid2D.IDENTITY};
        SkinnedMesh2D mesh = new SkinnedMesh2D(new float[]{1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f},
                new int[]{0, 1, 2, 3, 0, 0, 0, 0, 0, 0, 0, 0}, new float[]{2, 2, 2, 2, 1, 0, 0, 0, 1, 0, 0, 0},
                new int[]{0, 1, 2}, bind);
        Rigid2D shift = new Rigid2D(0.0, 4.0, 0.0);
        Rigid2D[] pose = {shift, Rigid2D.IDENTITY, Rigid2D.IDENTITY, Rigid2D.IDENTITY};
        float[] lbs = mesh.skin(pose, Mode.LINEAR_BLEND, null);
        assertEquals(2.0f, lbs[0], 1e-6f, "x = 1 + 0,25 · 4");
        float[] dqb = mesh.skin(pose, Mode.DUAL_QUATERNION, null);
        assertEquals(2.0f, dqb[0], 1e-5f, "reine Translation: DQB = LBS");
        assertEquals(4.0f, lbs[2], 1e-6f, "voll an Knochen 0 gebunden: 0 + 4");
        assertEquals(SkinnedMesh2D.MAX_BONES_PER_VERTEX, 4);
        assertEquals(1, mesh.triangleCount());
        assertEquals(3, mesh.vertexCount());
        assertEquals(4, mesh.boneCount());
    }

    @Test
    void invalidInputsAreRejected() {
        Rigid2D[] bind = {Rigid2D.IDENTITY};
        float[] xy = {0, 0, 1, 0, 0, 1};
        int[] tri = {0, 1, 2};
        assertThrows(IllegalArgumentException.class, () -> new SkinnedMesh2D(xy, new int[12],
                new float[]{1, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0}, tri, bind), "Vertex ohne Gewicht");
        assertThrows(IllegalArgumentException.class, () -> new SkinnedMesh2D(xy, new int[]{0, 5, 0, 0, 0, 0, 0, 0,
            0, 0, 0, 0}, new float[]{1, 1, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0}, tri, bind), "Knochenindex");
        assertThrows(IllegalArgumentException.class, () -> new SkinnedMesh2D(xy, new int[12],
                new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0}, new int[]{0, 1, 7}, bind), "Dreiecksindex");
        SkinnedMesh2D ok = new SkinnedMesh2D(xy, new int[12], new float[]{1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0}, tri,
                bind);
        assertThrows(IllegalArgumentException.class, () -> ok.skin(new Rigid2D[2], Mode.LINEAR_BLEND, null));
    }

    @Test
    void rigidPoseFollowsSkeletonBones() {
        Skeleton2D skeleton = new Skeleton2D();
        BoneNode2D root = skeleton.addBone("root", null, 1.0);
        BoneNode2D child = skeleton.addBone("child", root, 1.0);
        child.setLocal(1.0, 0.0, Math.PI / 2.0, 1.0, 1.0);
        skeleton.update();
        Rigid2D[] pose = SkinnedMesh2D.rigidPose(skeleton);
        assertEquals(2, pose.length);
        assertEquals(Math.PI / 2.0, pose[1].angle(), 1e-9);
        assertEquals(1.0, pose[1].tx(), 1e-9);
    }
}
