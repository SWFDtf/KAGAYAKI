package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Triangle-Mesh-BVH-Collider mit Internal-Edge-Normal-Welding ({@code #3646}).
 */
class TriangleMeshColliderTest {

    private static final double DT = 1.0 / 60.0;

    /** Tesselierter Boden: {@code nx * nz * 2} Dreiecke, optional mit verschobenen Innenpunkten und Steigung. */
    static TriangleMeshShape floor(int nx, int nz, double cell, boolean jitter, double slope) {
        Random random = new Random(7);
        double[] xyz = new double[(nx + 1) * (nz + 1) * 3];
        for (int z = 0; z <= nz; z++) {
            for (int x = 0; x <= nx; x++) {
                double px = x * cell;
                double pz = z * cell;
                if (jitter && x > 0 && x < nx && z > 0 && z < nz) {
                    px += (random.nextDouble() - 0.5) * cell * 0.6;
                    pz += (random.nextDouble() - 0.5) * cell * 0.6;
                }
                int i = (z * (nx + 1) + x) * 3;
                xyz[i] = px;
                xyz[i + 1] = slope * px;
                xyz[i + 2] = pz;
            }
        }
        int[] idx = new int[nx * nz * 6];
        int k = 0;
        for (int z = 0; z < nz; z++) {
            for (int x = 0; x < nx; x++) {
                int v00 = z * (nx + 1) + x;
                int v10 = v00 + 1;
                int v01 = v00 + nx + 1;
                int v11 = v01 + 1;
                // (v00, v01, v11) und (v00, v11, v10): Normale nach +Y
                idx[k++] = v00;
                idx[k++] = v01;
                idx[k++] = v11;
                idx[k++] = v00;
                idx[k++] = v11;
                idx[k++] = v10;
            }
        }
        return new TriangleMeshShape(xyz, idx);
    }

    /**
     * Akzeptanz {@code #3646}: Eine Box gleitet mit konstanter Geschwindigkeit über ein tesseliertes Floor-Mesh
     * (1.000 Dreiecke) ohne vertikale Geschwindigkeits-Spikes – gleichmäßiges und unregelmäßiges Gitter.
     */
    @Test
    void boxSlidesAtConstantSpeedOverTessellatedFloorWithoutVerticalSpikes() {
        for (boolean jitter : new boolean[] {false, true}) {
            TriangleMeshShape mesh = floor(20, 25, 1.0, jitter, 0.0);
            assertEquals(1000, mesh.triangleCount());
            PhysicsWorld world = new PhysicsWorld();
            world.setSleepingEnabled(false);
            RigidBody ground = world.createBody(mesh, 0.0, new Vec3(-10, 0, -12.5), Quat.IDENTITY);
            ground.setFriction(0.0);
            RigidBody box = world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(-8.5, 0.5, 0),
                    Quat.IDENTITY);
            box.setFriction(0.0);
            box.setLinearVelocity(new Vec3(3, 0, 0));
            double maxVy = 0;
            double maxSpeedError = 0;
            double maxHeightError = 0;
            double maxTilt = 0;
            for (int step = 0; step < 330; step++) {
                world.step(DT);
                if (step < 20) {
                    continue; // Einschwingen
                }
                maxVy = Math.max(maxVy, Math.abs(box.linearVelocity().y()));
                maxSpeedError = Math.max(maxSpeedError, Math.abs(box.linearVelocity().x() - 3.0));
                maxHeightError = Math.max(maxHeightError, Math.abs(box.position().y() - 0.5));
                maxTilt = Math.max(maxTilt, box.angularVelocity().length());
            }
            double travelled = box.position().x() + 8.5;
            System.out.println("trimesh jitter=" + jitter + " maxVy=" + maxVy + " speedErr=" + maxSpeedError
                    + " heightErr=" + maxHeightError + " maxOmega=" + maxTilt + " travelled=" + travelled);
            assertTrue(travelled > 15.0, "box must cross the whole mesh, travelled " + travelled);
            assertTrue(maxVy < 0.01, "vertical velocity spike " + maxVy);
            assertTrue(maxSpeedError < 0.005, "speed changed by " + maxSpeedError);
            assertTrue(maxHeightError < 0.005, "height changed by " + maxHeightError);
            assertTrue(maxTilt < 0.01, "box started to tumble: " + maxTilt);
        }
    }

    /** Auch auf einer geneigten, tesselierten Ebene (10°) bleibt die Normalgeschwindigkeit der Box ≈ 0. */
    @Test
    void boxSlidesDownTessellatedRampWithoutNormalVelocitySpikes() {
        double slope = Math.tan(Math.toRadians(10));
        TriangleMeshShape mesh = floor(40, 20, 1.0, true, slope);
        PhysicsWorld world = new PhysicsWorld();
        world.setSleepingEnabled(false);
        RigidBody ground = world.createBody(mesh, 0.0, new Vec3(0, 0, -10), Quat.IDENTITY);
        ground.setFriction(0.0);
        Vec3 normal = new Vec3(-slope, 1, 0).normalize();
        Quat tilt = Quat.fromAxisAngle(Vec3.UNIT_Z, Math.toRadians(10));
        Vec3 start = new Vec3(30, 30 * slope, 0).add(normal.scale(0.5));
        RigidBody box = world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, start, tilt);
        box.setFriction(0.0);
        double maxNormalSpeed = 0;
        for (int step = 0; step < 150; step++) {
            world.step(DT);
            if (step > 20) {
                maxNormalSpeed = Math.max(maxNormalSpeed, Math.abs(box.linearVelocity().dot(normal)));
            }
        }
        assertTrue(box.position().x() < 25, "box slid down, x=" + box.position().x());
        System.out.println("trimesh ramp maxNormalSpeed=" + maxNormalSpeed);
        assertTrue(maxNormalSpeed < 0.01, "normal speed spike " + maxNormalSpeed);
    }

    /** Der BVH liefert exakt die Dreiecke, deren Bounds die Abfragebox überlappen (Vergleich mit Brute Force). */
    @Test
    void bvhQueryMatchesBruteForce() {
        TriangleMeshShape mesh = floor(20, 25, 1.0, true, 0.1);
        assertTrue(mesh.bvhDepth() <= 24, "depth " + mesh.bvhDepth());
        Random random = new Random(3);
        for (int i = 0; i < 200; i++) {
            double x = random.nextDouble() * 20;
            double z = random.nextDouble() * 25;
            double r = random.nextDouble() * 3;
            Aabb box = new Aabb(x - r, -5, z - r, x + r, 5, z + r);
            Set<Integer> found = new HashSet<>();
            mesh.query(box, found::add);
            Set<Integer> expected = new HashSet<>();
            for (int t = 0; t < mesh.triangleCount(); t++) {
                double minX = Double.MAX_VALUE;
                double maxX = -Double.MAX_VALUE;
                double minY = Double.MAX_VALUE;
                double maxY = -Double.MAX_VALUE;
                double minZ = Double.MAX_VALUE;
                double maxZ = -Double.MAX_VALUE;
                for (int c = 0; c < 3; c++) {
                    Vec3 v = mesh.vertex(t, c);
                    minX = Math.min(minX, v.x());
                    maxX = Math.max(maxX, v.x());
                    minY = Math.min(minY, v.y());
                    maxY = Math.max(maxY, v.y());
                    minZ = Math.min(minZ, v.z());
                    maxZ = Math.max(maxZ, v.z());
                }
                if (new Aabb(minX, minY, minZ, maxX, maxY, maxZ).overlaps(box)) {
                    expected.add(t);
                }
            }
            assertEquals(expected, found);
        }
    }

    /** Die Kantenadjazenz ist symmetrisch; Randkanten haben keinen Nachbarn. */
    @Test
    void edgeAdjacencyIsSymmetricAndWeldsDuplicatedVertices() {
        TriangleMeshShape mesh = floor(6, 5, 1.0, false, 0.0);
        int boundaryEdges = 0;
        for (int t = 0; t < mesh.triangleCount(); t++) {
            for (int e = 0; e < 3; e++) {
                int nb = mesh.neighbor(t, e);
                if (nb < 0) {
                    boundaryEdges++;
                    continue;
                }
                boolean back = false;
                for (int f = 0; f < 3; f++) {
                    back |= mesh.neighbor(nb, f) == t;
                }
                assertTrue(back, "adjacency of " + t + " -> " + nb + " is not symmetric");
            }
        }
        assertEquals(2 * (6 + 5), boundaryEdges);
        // „Triangle Soup“: jedes Dreieck mit eigenen, identischen Eckpunkten
        List<Double> soup = new ArrayList<>();
        for (int t = 0; t < mesh.triangleCount(); t++) {
            for (int c = 0; c < 3; c++) {
                Vec3 v = mesh.vertex(t, c);
                soup.add(v.x());
                soup.add(v.y());
                soup.add(v.z());
            }
        }
        double[] xyz = soup.stream().mapToDouble(Double::doubleValue).toArray();
        int[] idx = new int[xyz.length / 3];
        for (int i = 0; i < idx.length; i++) {
            idx[i] = i;
        }
        TriangleMeshShape welded = new TriangleMeshShape(xyz, idx);
        int soupBoundary = 0;
        for (int t = 0; t < welded.triangleCount(); t++) {
            for (int e = 0; e < 3; e++) {
                soupBoundary += welded.neighbor(t, e) < 0 ? 1 : 0;
            }
        }
        assertEquals(boundaryEdges, soupBoundary);
    }
}
