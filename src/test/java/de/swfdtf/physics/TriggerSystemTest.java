package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3638}: Ein-, Durch- und Austritt (inklusive Body-Despawn im Trigger) feuert exakt
 * {@code Enter → Stay*N → Exit} ohne hängende Stay-Ereignisse; Trigger lösen keine Impulse auf.
 */
class TriggerSystemTest {

    private static final double DT = 1.0 / 60.0;

    /** Protokolliert die Ereignisse als Zeichenkette ({@code E}, {@code S}, {@code X}) je Körper-ID. */
    private static final class Recorder implements TriggerListener {
        private final List<String> events = new ArrayList<>();

        @Override
        public void onTriggerEnter(RigidBody trigger, RigidBody other) {
            events.add("E" + other.id());
        }

        @Override
        public void onTriggerStay(RigidBody trigger, RigidBody other) {
            events.add("S" + other.id());
        }

        @Override
        public void onTriggerExit(RigidBody trigger, RigidBody other) {
            events.add("X" + other.id());
        }

        String sequence() {
            return String.join("", events);
        }
    }

    private static RigidBody triggerBox(PhysicsWorld world) {
        RigidBody trigger = world.createBody(new BoxShape(new Vec3(2, 1, 2)), 0, Vec3.ZERO, Quat.IDENTITY);
        trigger.setTrigger(true);
        return trigger;
    }

    @Test
    void fallingThroughFiresEnterStayExitOnceWithoutImpulse() {
        PhysicsWorld world = new PhysicsWorld();
        triggerBox(world);
        RigidBody ball = world.createBody(new SphereShape(0.25), 1.0, new Vec3(0, 3, 0), Quat.IDENTITY);
        Recorder recorder = new Recorder();
        TriggerSystem system = new TriggerSystem(world, recorder);
        int steps = 120;
        for (int i = 0; i < steps; i++) {
            world.step(DT);
            system.update();
        }
        String id = String.valueOf(ball.id());
        // Genau ein Enter, dann nur Stay, genau ein Exit, danach nichts mehr.
        String sequence = recorder.sequence();
        assertTrue(sequence.matches("E" + id + "(S" + id + ")+X" + id), sequence);
        // Keine Impulsauflösung: freier Fall (semi-implizit): v = g · n · dt.
        assertEquals(-9.81 * steps * DT, ball.linearVelocity().y(), 1e-9);
        assertEquals(0.0, ball.linearVelocity().x(), 0.0);
        assertEquals(0, system.overlapCount());
        // Wie viele Stays: Überlappung dauert vom Eintritt (y ≈ 1,25) bis zum Austritt (y ≈ −1,25).
        long stays = recorder.events.stream().filter(e -> e.startsWith("S")).count();
        assertTrue(stays > 10, "Stays: " + stays);
    }

    @Test
    void despawnInsideTriggerFiresExitAndNoDanglingStay() {
        PhysicsWorld world = new PhysicsWorld();
        triggerBox(world);
        RigidBody ball = world.createBody(new SphereShape(0.25), 0.0, new Vec3(0.5, 0, 0), Quat.IDENTITY);
        Recorder recorder = new Recorder();
        TriggerSystem system = new TriggerSystem(world, recorder);
        for (int i = 0; i < 5; i++) {
            world.step(DT);
            system.update();
        }
        String id = String.valueOf(ball.id());
        assertEquals("E" + id + ("S" + id).repeat(4), recorder.sequence());
        world.removeBody(ball);
        for (int i = 0; i < 5; i++) {
            world.step(DT);
            system.update();
        }
        assertEquals("E" + id + ("S" + id).repeat(4) + "X" + id, recorder.sequence());
        assertEquals(0, system.overlapCount());
    }

    @Test
    void despawnOfTheTriggerItselfFiresExitForAllInsideBodies() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody trigger = triggerBox(world);
        RigidBody a = world.createBody(new SphereShape(0.25), 0.0, new Vec3(-1, 0, 0), Quat.IDENTITY);
        RigidBody b = world.createBody(new SphereShape(0.25), 0.0, new Vec3(1, 0, 0), Quat.IDENTITY);
        Recorder recorder = new Recorder();
        TriggerSystem system = new TriggerSystem(world, recorder);
        system.update();
        system.update();
        assertEquals("E" + a.id() + "E" + b.id() + "S" + a.id() + "S" + b.id(), recorder.sequence());
        world.removeBody(trigger);
        system.update();
        system.update();
        assertEquals("E" + a.id() + "E" + b.id() + "S" + a.id() + "S" + b.id() + "X" + a.id() + "X" + b.id(),
                recorder.sequence());
    }

    @Test
    void reenteringProducesAFreshEnterAndTriggersDoNotCollideWithBodies() {
        PhysicsWorld world = new PhysicsWorld();
        triggerBox(world);
        RigidBody ball = world.createBody(new SphereShape(0.25), 1.0, new Vec3(0, 0, 0), Quat.IDENTITY);
        world.setGravity(Vec3.ZERO);
        Recorder recorder = new Recorder();
        TriggerSystem system = new TriggerSystem(world, recorder);
        system.update();
        // Heraus- und wieder hineinteleportieren.
        ball.setPosition(new Vec3(10, 0, 0));
        system.update();
        ball.setPosition(new Vec3(0, 0, 0));
        system.update();
        String id = String.valueOf(ball.id());
        assertEquals("E" + id + "X" + id + "E" + id, recorder.sequence());
        // Kein Kontakt mit dem Trigger entsteht, auch bei Durchdringung über viele Schritte.
        for (int i = 0; i < 30; i++) {
            world.step(DT);
        }
        assertTrue(world.manifolds().isEmpty());
        assertEquals(0.0, ball.position().length(), 0.0);
    }
}
