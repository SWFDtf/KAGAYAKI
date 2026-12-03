package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Heightfield-Terrain-Collider ({@code #3645}).
 */
class HeightfieldColliderTest {

    private static final double DT = 1.0 / 60.0;
    private static final int SIZE = 512;
    private static final double CELL = 0.5;

    private static double surface(double x, double z) {
        return 0.4 * Math.sin(0.35 * x) * Math.cos(0.27 * z) + 0.15 * Math.sin(0.9 * x + 0.5 * z);
    }

    private static HeightfieldShape bumpy(boolean smooth) {
        float[] heights = new float[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                heights[z * SIZE + x] = (float) surface(x * CELL, z * CELL);
            }
        }
        return new HeightfieldShape(SIZE, SIZE, CELL, heights, smooth);
    }

    /**
     * Akzeptanz {@code #3645}: Eine Kugel rollt über ein 512×512-Heightfield ohne Kanten-Hüpfer; der Speicherbedarf
     * der Höhendaten liegt bei 4 Byte pro Vertex (&lt; 8).
     */
    @Test
    void sphereRollsOver512x512HeightfieldWithoutEdgeHops() {
        HeightfieldShape field = bumpy(true);
        assertEquals(SIZE * SIZE, field.columns() * field.rows());
        assertTrue(field.bytesPerVertex() < 8.0, "bytes per vertex " + field.bytesPerVertex());
        assertEquals(4.0, field.bytesPerVertex(), 0.0);
        PhysicsWorld world = new PhysicsWorld();
        world.setSleepingEnabled(false);
        world.createBody(field, 0.0, Vec3.ZERO, Quat.IDENTITY);
        double radius = 0.5;
        double startX = 20;
        double z = 60;
        RigidBody ball = world.createBody(new SphereShape(radius), 1.0,
                new Vec3(startX, field.heightAt(startX, z) + radius + 0.001, z), Quat.IDENTITY);
        ball.setLinearVelocity(new Vec3(4, 0, 0));
        double maxGapError = 0;
        double maxEnergyGain = 0;
        double maxProgress = 0;
        int airborneSteps = 0;
        double initialEnergy = Double.NaN;
        for (int step = 0; step < 420; step++) {
            world.step(DT);
            double h = field.heightAt(ball.position().x(), ball.position().z());
            Vec3 n = field.normalAt(ball.position().x(), ball.position().z());
            double gap = (ball.position().y() - h) * n.y();
            double energy = ball.kineticEnergy() + 9.81 * ball.position().y();
            if (Double.isNaN(initialEnergy)) {
                initialEnergy = energy;
            }
            maxEnergyGain = Math.max(maxEnergyGain, energy - initialEnergy);
            maxProgress = Math.max(maxProgress, ball.position().x() - startX);
            if (step > 30) {
                maxGapError = Math.max(maxGapError, Math.abs(gap - radius));
                airborneSteps += gap > radius + 0.02 ? 1 : 0;
            }
        }
        System.out.println("heightfield roll: maxProgress=" + maxProgress + " maxGapError=" + maxGapError
                + " maxEnergyGain=" + maxEnergyGain + " airborne=" + airborneSteps);
        assertTrue(maxProgress > 6.0, "ball must roll up the first hill, progress " + maxProgress);
        assertTrue(maxGapError < 0.02, "ball left/penetrated the surface by " + maxGapError);
        assertEquals(0, airborneSteps, "ball hopped");
        assertTrue(maxEnergyGain < 1e-3, "edge hops pumped energy into the ball: " + maxEnergyGain);
    }

    /** Baryzentrische Interpolation ist auf einer Ebene exakt, geglättete Normalen entsprechen der Ebenennormale. */
    @Test
    void interpolationIsExactOnPlanes() {
        float[] heights = new float[17 * 9];
        for (int z = 0; z < 9; z++) {
            for (int x = 0; x < 17; x++) {
                heights[z * 17 + x] = (float) (0.25 * x * 2.0 - 0.125 * z * 2.0);
            }
        }
        HeightfieldShape field = new HeightfieldShape(17, 9, 2.0, heights, true);
        for (double x = 0.1; x < 31.9; x += 1.37) {
            for (double z = 0.3; z < 15.9; z += 1.11) {
                assertEquals(0.25 * x - 0.125 * z, field.heightAt(x, z), 1e-5);
                Vec3 n = field.normalAt(x, z);
                assertEquals(new Vec3(-0.25, 1, 0.125).normalize().x(), n.x(), 1e-5);
                assertEquals(new Vec3(-0.25, 1, 0.125).normalize().z(), n.z(), 1e-5);
            }
        }
        assertTrue(Double.isNaN(field.heightAt(-1, 0)));
    }

    /** Die AABB-Abfrage besucht nur Zellen im Bereich und verwirft Zellen außerhalb der Höhenspanne. */
    @Test
    void queryVisitsOnlyCellsInsideTheBox() {
        HeightfieldShape field = bumpy(false);
        int[] count = {0};
        field.query(new Aabb(10, -5, 10, 11, 5, 11), t -> count[0]++);
        assertEquals(2 * 3 * 3, count[0], "1 m box = 3x3 cells of 0.5 m, two triangles each");
        count[0] = 0;
        field.query(new Aabb(10, 50, 10, 11, 60, 11), t -> count[0]++);
        assertEquals(0, count[0]);
        count[0] = 0;
        field.query(new Aabb(-100, -5, -100, -50, 5, -50), t -> count[0]++);
        assertEquals(0, count[0]);
        // Nachbarschaft: Randdreiecke ohne, Innendreiecke mit drei Nachbarn
        int interior = 2 * (100 * (SIZE - 1) + 100);
        for (int e = 0; e < 3; e++) {
            assertTrue(field.neighbor(interior, e) >= 0);
            assertEquals(interior, backReference(field, field.neighbor(interior, e), interior));
        }
        assertEquals(-1, field.neighbor(0, 0));
    }

    private static int backReference(HeightfieldShape field, int neighbor, int expected) {
        for (int e = 0; e < 3; e++) {
            if (field.neighbor(neighbor, e) == expected) {
                return expected;
            }
        }
        return -1;
    }

    /** Eine Kugel, die exakt auf einer Zelldiagonale einer geneigten Ebene rollt, bekommt keine Stöße. */
    @Test
    void sphereCrossingDiagonalsOfInclinedPlaneStaysSmooth() {
        int n = 64;
        float[] heights = new float[n * n];
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                heights[z * n + x] = (float) (0.2 * (x + z) * CELL);
            }
        }
        HeightfieldShape field = new HeightfieldShape(n, n, CELL, heights, false);
        PhysicsWorld world = new PhysicsWorld();
        world.setSleepingEnabled(false);
        RigidBody ground = world.createBody(field, 0.0, Vec3.ZERO, Quat.IDENTITY);
        ground.setFriction(0.0);
        Vec3 normal = new Vec3(-0.2, 1, -0.2).normalize();
        double x0 = 25;
        // Ebene h = 0.2 * (x + z) in Weltkoordinaten; Start exakt auf der Diagonale x = z
        RigidBody ball = world.createBody(new SphereShape(0.5), 1.0,
                new Vec3(x0, 0.2 * 2 * x0, x0).add(normal.scale(0.5)), Quat.IDENTITY);
        ball.setFriction(0.0);
        double maxNormalSpeed = 0;
        for (int step = 0; step < 120; step++) {
            world.step(DT);
            if (step > 10) {
                maxNormalSpeed = Math.max(maxNormalSpeed, Math.abs(ball.linearVelocity().dot(normal)));
            }
        }
        System.out.println("heightfield plane maxNormalSpeed=" + maxNormalSpeed);
        assertTrue(maxNormalSpeed < 0.01, "normal speed " + maxNormalSpeed);
    }
}
