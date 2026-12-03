package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kinematischer Character-Controller ({@code #3643}).
 */
class CharacterControllerTest {

    private static final double DT = 1.0 / 60.0;
    private static final double RADIUS = 0.4;
    private static final double HEIGHT = 1.8;

    private static CharacterController controller(PhysicsWorld world, Vec3 position) {
        return new CharacterController(new SceneQuery(world), RADIUS, HEIGHT, position);
    }

    private static PhysicsWorld worldWithFloor() {
        PhysicsWorld world = new PhysicsWorld();
        world.createBody(new BoxShape(new Vec3(60, 0.5, 60)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        return world;
    }

    private static void settle(CharacterController c) {
        for (int i = 0; i < 120 && !c.isGrounded(); i++) {
            c.update(Vec3.ZERO, DT);
        }
        for (int i = 0; i < 10; i++) {
            c.update(Vec3.ZERO, DT);
        }
    }

    /** Rampe als um Z gedrehter Quader, die zu +X ansteigt (Neigung {@code degrees}). */
    private static void addRamp(PhysicsWorld world, double degrees, Vec3 center) {
        world.createBody(new BoxShape(new Vec3(8, 0.5, 8)), 0.0, center,
                Quat.fromAxisAngle(Vec3.UNIT_Z, Math.toRadians(degrees)));
    }

    /**
     * Akzeptanz {@code #3643} (Teil 1): Der Charakter rutscht auf einer 30°-Rampe nicht ab (Maximalneigung 45°), kann
     * sie hochlaufen und rutscht auf einer 50°-Rampe mit Limit 45° ab.
     */
    @Test
    void characterDoesNotSlideOffThirtyDegreeRamp() {
        PhysicsWorld world = new PhysicsWorld();
        addRamp(world, 30, Vec3.ZERO);
        CharacterController c = controller(world, new Vec3(0, 3, 0));
        settle(c);
        assertTrue(c.isGrounded());
        assertEquals(30.0, Math.toDegrees(Math.acos(c.groundNormal().y())), 0.5);
        Vec3 rest = c.position();
        double maxDrift = 0;
        for (int i = 0; i < 600; i++) {
            c.update(Vec3.ZERO, DT);
            maxDrift = Math.max(maxDrift, c.position().sub(rest).length());
            assertTrue(c.isGrounded(), "lost ground at step " + i);
        }
        System.out.println("character on 30 deg ramp: maxDrift=" + maxDrift);
        assertTrue(maxDrift < 1e-3, "slid by " + maxDrift);

        // bergauf gehen: folgt der Schräge (dy/dx = tan 30°)
        Vec3 before = c.position();
        for (int i = 0; i < 30; i++) {
            c.update(new Vec3(2, 0, 0), DT);
            assertTrue(c.isGrounded());
        }
        Vec3 moved = c.position().sub(before);
        assertEquals(Math.tan(Math.toRadians(30)), moved.y() / moved.x(), 0.02);
        assertTrue(moved.x() > 0.8, "walked " + moved.x());

        // 50° ist steiler als maxSlopeAngle: kein Halt
        PhysicsWorld steep = new PhysicsWorld();
        addRamp(steep, 50, Vec3.ZERO);
        CharacterController s = controller(steep, new Vec3(0, 3, 0));
        for (int i = 0; i < 240; i++) {
            s.update(Vec3.ZERO, DT);
        }
        assertFalse(s.isGrounded(), "a 50 degree slope must not count as ground");
    }

    /** Die Maximalneigung ist konfigurierbar. */
    @Test
    void maxSlopeAngleIsConfigurable() {
        PhysicsWorld world = new PhysicsWorld();
        addRamp(world, 50, Vec3.ZERO);
        CharacterController c = controller(world, new Vec3(0, 3, 0));
        c.setMaxSlopeAngle(Math.toRadians(55));
        assertEquals(Math.toRadians(55), c.maxSlopeAngle(), 1e-12);
        settle(c);
        assertTrue(c.isGrounded());
        Vec3 rest = c.position();
        for (int i = 0; i < 300; i++) {
            c.update(Vec3.ZERO, DT);
        }
        assertTrue(c.position().sub(rest).length() < 1e-3);
        assertThrows(IllegalArgumentException.class, () -> c.setMaxSlopeAngle(0.0));
    }

    /**
     * Akzeptanz {@code #3643} (Teil 2): Eine 60°-Wand stoppt den Charakter – er dringt nicht ein und erklimmt sie
     * nicht.
     */
    @Test
    void characterIsStoppedBySixtyDegreeWall() {
        PhysicsWorld world = worldWithFloor();
        // Platte, deren Oberseite bei x = 5 mit 60° Steigung aus dem Boden steigt
        Vec3 normal = new Vec3(-Math.sin(Math.toRadians(60)), Math.cos(Math.toRadians(60)), 0);
        Vec3 axis = new Vec3(Math.cos(Math.toRadians(60)), Math.sin(Math.toRadians(60)), 0);
        Vec3 center = new Vec3(5, 0, 0).add(axis.scale(4)).sub(normal.scale(0.5));
        world.createBody(new BoxShape(new Vec3(4, 0.5, 20)), 0.0, center,
                Quat.fromAxisAngle(Vec3.UNIT_Z, Math.toRadians(60)));
        CharacterController c = controller(world, new Vec3(0, 0.95, 0));
        settle(c);
        double startY = c.position().y();
        double maxY = startY;
        for (int i = 0; i < 240; i++) {
            c.update(new Vec3(4, 0, 0), DT);
            maxY = Math.max(maxY, c.position().y());
        }
        // Mittelpunkt der unteren Halbkugel (y = r) hat zur Wandebene den Abstand r
        double touchX = 5 - (RADIUS - normal.y() * RADIUS) / -normal.x();
        System.out.println("character vs 60 deg wall: x=" + c.position().x() + " touchX=" + touchX + " dy="
                + (maxY - startY));
        assertTrue(c.position().x() <= touchX + 1e-3, "penetrated the wall: x=" + c.position().x());
        assertTrue(c.position().x() >= touchX - 0.1, "stopped too early: x=" + c.position().x());
        assertTrue(maxY - startY < 0.03, "climbed the wall by " + (maxY - startY));
        assertTrue(c.isGrounded());
    }

    /** Schräg gegen die 60°-Wand laufen: Der Charakter gleitet horizontal an ihr entlang. */
    @Test
    void characterSlidesAlongSteepWallWhenApproachingObliquely() {
        PhysicsWorld world = worldWithFloor();
        world.createBody(new BoxShape(new Vec3(0.5, 3, 20)), 0.0, new Vec3(5.5, 3, 0), Quat.IDENTITY);
        CharacterController c = controller(world, new Vec3(0, 0.95, 0));
        settle(c);
        double z0 = c.position().z();
        for (int i = 0; i < 120; i++) {
            c.update(new Vec3(3, 0, 3), DT);
        }
        assertTrue(c.position().x() <= 5.0 - RADIUS + 1e-3, "x=" + c.position().x());
        assertTrue(c.position().z() - z0 > 4.0, "slid only " + (c.position().z() - z0));
    }

    private static List<Vec3> run(CharacterController c, Vec3 velocity, int steps) {
        List<Vec3> displacements = new ArrayList<>();
        for (int i = 0; i < steps; i++) {
            displacements.add(c.update(velocity, DT));
        }
        return displacements;
    }

    private static void assertSmooth(List<Vec3> displacements) {
        Vec3 previous = null;
        double previousLength = Double.MAX_VALUE;
        for (Vec3 d : displacements) {
            double length = d.length();
            if (previous != null && previous.length() > 1e-6 && length > 1e-6) {
                assertTrue(previous.dot(d) >= -1e-9, "direction reversed (jitter)");
            }
            if (previous != null) {
                assertTrue(length <= previousLength + 0.004 || length < 1e-4,
                        "speed jumped from " + previousLength + " to " + length);
            }
            previous = d;
            previousLength = length;
        }
    }

    /**
     * Akzeptanz {@code #3643} (Teil 3): Der Charakter gleitet an spitzen Ecken ruckfrei entlang – (a) in einer
     * spitzen (40°) konkaven Ecke bis zum Stillstand ohne Hin-und-Her, (b) an der Kante eines spitzen (40°) Keils
     * vorbei.
     */
    @Test
    void characterSlidesSmoothlyAlongAcuteCorners() {
        // (a) konkaver Keil: Wand 1 entlang x (z = 0.1 Vorderseite), Wand 2 unter 40°
        PhysicsWorld world = worldWithFloor();
        world.createBody(new BoxShape(new Vec3(20, 3, 0.1)), 0.0, new Vec3(0, 3, 0), Quat.IDENTITY);
        world.createBody(new BoxShape(new Vec3(20, 3, 0.1)), 0.0, new Vec3(0, 3, 0),
                Quat.fromAxisAngle(Vec3.UNIT_Y, -Math.toRadians(40)));
        CharacterController c = controller(world, new Vec3(8, 0.95, 1.2));
        settle(c);
        List<Vec3> concave = run(c, new Vec3(-3, 0, 0), 240);
        assertSmooth(concave);
        Vec3 apexPosition = c.position();
        List<Vec3> rest = run(c, new Vec3(-3, 0, 0), 60);
        double drift = c.position().sub(apexPosition).length();
        System.out.println("acute concave corner: rest drift=" + drift + " position=" + c.position());
        assertTrue(drift < 2e-3, "character keeps moving in the corner: " + drift);
        assertTrue(rest.stream().allMatch(d -> d.length() < 2e-3));

        // (b) konvexer 40°-Keil, Spitze zeigt zum Charakter (Prisma aus QuickHull-Hülle)
        PhysicsWorld convexWorld = worldWithFloor();
        double half = 12 * Math.tan(Math.toRadians(20));
        List<Vec3> points = new ArrayList<>();
        for (double y : new double[] {0, 4}) {
            points.add(new Vec3(0, y, 0));
            points.add(new Vec3(12, y, half));
            points.add(new Vec3(12, y, -half));
        }
        convexWorld.createBody(ConvexHullShape.quickHull(points), 0.0, new Vec3(0, 0, 0), Quat.IDENTITY);
        CharacterController w = controller(convexWorld, new Vec3(-4, 0.95, 0.15));
        settle(w);
        List<Vec3> around = run(w, new Vec3(3, 0, 0), 240);
        assertSmooth(around);
        double along = Math.tan(Math.toRadians(20));
        System.out.println("acute convex wedge: end=" + w.position() + " slope=" + along);
        assertTrue(w.position().z() > 0.15 + 0.5, "must have been deflected along the face: " + w.position());
        assertTrue(w.position().x() > 2.0, "must have slid past the tip: " + w.position());
        for (Vec3 d : around) {
            assertTrue(d.y() > -1e-3 && d.y() < 1e-3, "vertical jitter " + d.y());
        }
    }

    /** Der Controller fällt, landet, springt (Vertikalgeschwindigkeit) und stößt an die Decke. */
    @Test
    void fallsLandsAndJumps() {
        PhysicsWorld world = worldWithFloor();
        world.createBody(new BoxShape(new Vec3(5, 0.5, 5)), 0.0, new Vec3(0, 4.0, 0), Quat.IDENTITY);
        CharacterController c = controller(world, new Vec3(10, 3, 0));
        assertFalse(c.isGrounded());
        settle(c);
        assertTrue(c.isGrounded());
        assertEquals(0.9, c.position().y(), 0.05);
        c.setVerticalVelocity(20.0);
        assertFalse(c.isGrounded());
        c.setPosition(new Vec3(0, 0.95, 0));
        c.setVerticalVelocity(20.0);
        double maxY = 0;
        for (int i = 0; i < 60; i++) {
            c.update(Vec3.ZERO, DT);
            maxY = Math.max(maxY, c.position().y() + HEIGHT / 2);
        }
        assertTrue(maxY < 3.5 + 0.05, "head went through the ceiling: " + maxY);
    }
}
