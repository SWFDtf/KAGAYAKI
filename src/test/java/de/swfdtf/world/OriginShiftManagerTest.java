package de.swfdtf.world;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import de.swfdtf.physics.BoxShape;
import de.swfdtf.physics.ContactInfo;
import de.swfdtf.physics.GjkEpa;
import de.swfdtf.physics.PhysicsWorld;
import de.swfdtf.physics.RigidBody;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Floating-Origin-Rebasing ({@code #3823}).
 */
class OriginShiftManagerTest {

    private static final double FAR = 100_000.0;

    @Test
    void shiftOfOneHundredThousandUnitsKeepsCameraToMeshOffsetBelowOneEMinusFive() {
        OriginShiftManager origin = new OriginShiftManager();
        Vector3d camera = new Vector3d(FAR + 0.3712345678, 1.8123456789, -0.6187654321);
        Vector3d mesh = new Vector3d(FAR + 3.1415926535, 1.2071067811, -1.4142135623);
        Vector3d farEntity = new Vector3d(12.345678901, 0.0, -98.7654321);
        List<Vector3d> entities = new ArrayList<>(List.of(camera, mesh, farEntity));
        Vector3d cameraWorld = new Vector3d(camera);
        Vector3d meshWorld = new Vector3d(mesh);
        Vector3d farWorld = new Vector3d(farEntity);
        float[] particles = {100_004.5f, 2.0f, -3.25f, 4096.0f, 0.0f, 0.0f};
        List<Matrix4f> matrices = List.of(new Matrix4f().translation(100_005.25f, 7.0f, -0.5f));
        origin.register(OriginRebasers.positions(entities));
        origin.register(OriginRebasers.particles(particles, () -> 2));
        origin.register(OriginRebasers.matrices(matrices));

        double exactX = meshWorld.x - cameraWorld.x;
        double exactY = meshWorld.y - cameraWorld.y;
        double exactZ = meshWorld.z - cameraWorld.z;
        float naiveError = Math.abs(((float) mesh.x - (float) camera.x) - (float) exactX);
        assertTrue(naiveError > 1e-3f, "ohne Rebasing ist float bei 100.000 ungenau: " + naiveError);

        assertFalse(origin.update(10.0, 0.0, 0.0), "unterhalb der Schwelle kein Shift");
        assertTrue(origin.update(camera.x, camera.y, camera.z), "Fokus jenseits 4096 löst Shift aus");
        Vector3d shift = origin.totalShift(new Vector3d());
        assertEquals(FAR, shift.x, "Shift um 100.000 Einheiten (quantisiert)");
        assertEquals(2.0, shift.y);
        assertEquals(-1.0, shift.z);

        float relX = (float) mesh.x - (float) camera.x;
        float relY = (float) mesh.y - (float) camera.y;
        float relZ = (float) mesh.z - (float) camera.z;
        assertTrue(Math.abs(relX - exactX) < 1e-5f, "Abweichung X " + Math.abs(relX - exactX));
        assertTrue(Math.abs(relY - exactY) < 1e-5f, "Abweichung Y " + Math.abs(relY - exactY));
        assertTrue(Math.abs(relZ - exactZ) < 1e-5f, "Abweichung Z " + Math.abs(relZ - exactZ));

        Vector3d back = new Vector3d();
        assertEquals(cameraWorld, origin.toWorld(camera.x, camera.y, camera.z, back), "Kamera verlustfrei");
        assertEquals(meshWorld, origin.toWorld(mesh.x, mesh.y, mesh.z, back), "Mesh verlustfrei");
        assertTrue(origin.toWorld(farEntity.x, farEntity.y, farEntity.z, back).distance(farWorld) < 1e-9);
        assertEquals(4.5f, particles[0]);
        assertEquals(0.0f, particles[1]);
        assertEquals(-2.25f, particles[2]);
        assertEquals(-95_904.0f, particles[3]);
        assertEquals(5.25f, matrices.get(0).m30());
        assertEquals(5.0f, matrices.get(0).m31());
        assertEquals(0.5f, matrices.get(0).m32());
        Vector3d local = origin.toLocal(meshWorld, new Vector3d());
        assertEquals(mesh, local);
    }

    @Test
    void movingCameraAcrossOneHundredThousandUnitsShiftsAutomaticallyAndStaysPrecise() {
        OriginShiftManager origin = new OriginShiftManager();
        Vector3d camera = new Vector3d(0.25, 1.5, 0.75);
        List<Vector3d> entities = new ArrayList<>(List.of(camera));
        origin.register(OriginRebasers.positions(entities));
        double speed = 37.123;
        int frames = (int) Math.ceil(FAR / speed);
        for (int i = 0; i < frames; i++) {
            camera.x += speed;
            origin.update(camera.x, camera.y, camera.z);
            assertTrue(Math.abs(camera.x) <= origin.threshold() + speed, "lokal bleibt nahe am Ursprung");
        }
        assertTrue(origin.shiftCount() >= 24, "Shifts: " + origin.shiftCount());
        Vector3d world = origin.toWorld(camera.x, camera.y, camera.z, new Vector3d());
        assertEquals(0.25 + frames * speed, world.x, 1e-6);
        Vector3d meshWorld = new Vector3d(world.x + 2.5, world.y - 0.25, world.z + 1.125);
        Vector3d mesh = origin.toLocal(meshWorld, new Vector3d());
        float rel = (float) mesh.x - (float) camera.x;
        assertTrue(Math.abs(rel - 2.5f) < 1e-5f, "relative Lage " + rel);
    }

    @Test
    void physicsCollisionQueriesAreLosslessAcrossTheShift() {
        PhysicsWorld shifted = scene(FAR);
        PhysicsWorld reference = scene(0.0);
        OriginShiftManager origin = new OriginShiftManager();
        origin.register(OriginRebasers.physics(shifted));
        assertTrue(origin.shiftBy(FAR, 0.0, 0.0));
        for (int b = 0; b < shifted.bodies().size(); b++) {
            assertEquals(reference.bodies().get(b).position(), shifted.bodies().get(b).position(),
                    "Shift vor der Simulation ist bitgenau");
        }
        for (int i = 0; i < 90; i++) {
            shifted.step(1.0 / 60.0);
            reference.step(1.0 / 60.0);
        }
        for (int b = 0; b < shifted.bodies().size(); b++) {
            assertEquals(reference.bodies().get(b).position(), shifted.bodies().get(b).position(),
                    "Trajektorie bitidentisch zur Referenz am Ursprung (Körper " + b + ")");
        }
        assertEquals(reference.manifolds().size(), shifted.manifolds().size());
        assertTrue(shifted.manifolds().size() >= 2, "Kontakte nach dem Shift gefunden (Broadphase nachgeführt)");

        PhysicsWorld midShift = scene(FAR);
        PhysicsWorld twin = scene(FAR);
        for (int i = 0; i < 60; i++) {
            midShift.step(1.0 / 60.0);
            twin.step(1.0 / 60.0);
        }
        RigidBody a = midShift.bodies().get(1);
        RigidBody b = midShift.bodies().get(2);
        ContactInfo before = GjkEpa.collide(a.support(), b.support());
        Vec3 relBefore = b.position().sub(a.position());
        int manifoldsBefore = midShift.manifolds().size();
        OriginShiftManager o2 = new OriginShiftManager();
        o2.register(OriginRebasers.physics(midShift));
        assertTrue(o2.update(a.position().x(), a.position().y(), a.position().z()));
        assertEquals(relBefore, b.position().sub(a.position()), "Relativlage bitgenau");
        ContactInfo after = GjkEpa.collide(a.support(), b.support());
        assertEquals(before.intersecting(), after.intersecting());
        assertEquals(before.separation(), after.separation(), 1e-9);
        assertEquals(before.normal().x(), after.normal().x(), 1e-9);
        assertEquals(before.normal().y(), after.normal().y(), 1e-9);
        assertEquals(before.normal().z(), after.normal().z(), 1e-9);
        assertEquals(manifoldsBefore, midShift.manifolds().size(), "Manifolds bleiben erhalten");
        for (int i = 0; i < 60; i++) {
            midShift.step(1.0 / 60.0);
            twin.step(1.0 / 60.0);
        }
        Vec3 offset = new Vec3(o2.origin(new Vector3d()).x, o2.origin(new Vector3d()).y,
                o2.origin(new Vector3d()).z);
        for (int i = 0; i < twin.bodies().size(); i++) {
            Vec3 d = midShift.bodies().get(i).position().add(offset).sub(twin.bodies().get(i).position());
            assertTrue(d.length() < 1e-6, "Körper " + i + " weicht ab: " + d.length());
        }
    }

    /**
     * Boden mit zwei gestapelten Boxen bei Welt-X ≈ 100.000; {@code x0 == 0} erzeugt dieselben Positionen bereits um
     * 100.000 verschoben (als {@code (FAR + dx) - FAR}, also exakt die Werte nach einem verlustfreien Shift).
     */
    private static PhysicsWorld scene(double x0) {
        PhysicsWorld w = new PhysicsWorld();
        w.createBody(new BoxShape(new Vec3(20.0, 0.5, 20.0)), 0.0, new Vec3(x(x0, 0.125), -0.5, 0.0), Quat.IDENTITY);
        w.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(x(x0, 0.3), 0.52, 0.1), Quat.IDENTITY);
        w.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(x(x0, 0.55), 1.6, 0.35), Quat.IDENTITY);
        return w;
    }

    private static double x(double x0, double dx) {
        return x0 == 0.0 ? (FAR + dx) - FAR : FAR + dx;
    }

    @Test
    void rejectsNonPowerOfTwoQuantum() {
        assertThrows(IllegalArgumentException.class, () -> new OriginShiftManager(4096.0, 0.3));
        assertThrows(IllegalArgumentException.class, () -> new OriginShiftManager(0.0, 1.0));
        OriginShiftManager m = new OriginShiftManager(100.0, 0.5);
        assertTrue(m.shiftBy(0.3, 0.0, 0.0));
        assertEquals(0.5, m.origin(new Vector3d()).x);
        assertFalse(m.shiftBy(0.2, 0.0, 0.0), "rundet auf 0");
    }
}
