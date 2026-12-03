package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * XPBD-Solver-Modus ({@code #3642}).
 */
class XpbdSolverTest {

    private static final double DT = 1.0 / 60.0;

    private static PhysicsWorld xpbdWorld() {
        PhysicsWorld world = new PhysicsWorld();
        world.setSolverMode(SolverMode.XPBD);
        world.setXpbdSubsteps(10);
        return world;
    }

    private static boolean finite(RigidBody b) {
        return b.position().isFinite() && b.linearVelocity().isFinite() && b.orientation().isFinite();
    }

    /**
     * Akzeptanz {@code #3642} (Teil 1): Ein Stapel mit 100:1-Massenverhältnis zwischen allen Nachbarn bleibt unter
     * XPBD (10 Substeps) ohne Explosion stabil.
     */
    @Test
    void hundredToOneMassRatioStackStaysStable() {
        PhysicsWorld world = xpbdWorld();
        assertEquals(SolverMode.XPBD, world.solverMode());
        assertEquals(10, world.xpbdSubsteps());
        world.createBody(new BoxShape(new Vec3(20, 0.5, 20)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        int boxes = 5;
        List<RigidBody> stack = new ArrayList<>();
        for (int i = 0; i < boxes; i++) {
            double mass = i % 2 == 0 ? 100.0 : 1.0;
            stack.add(world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), mass, new Vec3(0, 0.5 + i, 0),
                    Quat.IDENTITY));
        }
        double maxDrift = 0;
        double maxSpeed = 0;
        for (int step = 0; step < 300; step++) {
            world.step(DT);
            for (int i = 0; i < boxes; i++) {
                RigidBody b = stack.get(i);
                assertTrue(finite(b), "NaN/Inf in step " + step);
                if (step > 60) {
                    Vec3 drift = b.position().sub(new Vec3(0, 0.5 + i, 0));
                    maxDrift = Math.max(maxDrift, drift.length());
                    maxSpeed = Math.max(maxSpeed, b.linearVelocity().length());
                }
            }
        }
        System.out.println("XPBD 100:1 stack: maxDrift=" + maxDrift + " maxSpeed=" + maxSpeed);
        assertTrue(maxDrift < 0.06, "stack drifted by " + maxDrift);
        assertTrue(maxSpeed < 0.05, "stack jitters with " + maxSpeed + " m/s");
    }

    private static List<RigidBody> buildChain(PhysicsWorld world, int links, double heavyEndMass) {
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.2, 0.2, 0.2)), 0.0, new Vec3(0, 10, 0),
                Quat.IDENTITY);
        List<RigidBody> chain = new ArrayList<>();
        RigidBody previous = anchor;
        double half = 0.25;
        Vec3 previousPivot = Vec3.ZERO;
        for (int i = 0; i < links; i++) {
            double mass = i == links - 1 ? heavyEndMass : 1.0;
            Vec3 center = new Vec3(0.2 + half + 2 * half * i, 10, 0);
            RigidBody link = world.createBody(new BoxShape(new Vec3(half, 0.1, 0.1)), mass, center, Quat.IDENTITY);
            Vec3 pivotWorld = new Vec3(0.2 + 2 * half * i, 10, 0);
            BallSocketJoint joint = new BallSocketJoint(previous, link,
                    previous.toLocal(pivotWorld), link.toLocal(pivotWorld));
            world.addJoint(joint);
            chain.add(link);
            previous = link;
            previousPivot = pivotWorld;
        }
        assertTrue(previousPivot.isFinite());
        return chain;
    }

    private static double energy(List<RigidBody> bodies, Vec3 gravity) {
        double e = 0;
        for (RigidBody b : bodies) {
            double mass = 1.0 / b.inverseMass();
            e += b.kineticEnergy() - mass * gravity.dot(b.position());
        }
        return e;
    }

    /**
     * Akzeptanz {@code #3642} (Teil 2): Eine 15-gliedrige Kette (Endglied 100× schwerer) schwingt aus der waagrechten
     * Lage unter XPBD (10 Substeps) ohne Explosion: endliche Werte, begrenzte Geschwindigkeit, nie mehr Energie als
     * zu Beginn, Gelenke bleiben geschlossen.
     */
    @Test
    void fifteenLinkChainWithHeavyEndDoesNotExplode() {
        for (double heavy : new double[] {1.0, 100.0}) {
            PhysicsWorld world = xpbdWorld();
            List<RigidBody> chain = buildChain(world, 15, heavy);
            assertEquals(15, chain.size());
            double initialEnergy = energy(chain, PhysicsWorld.DEFAULT_GRAVITY);
            double maxEnergy = initialEnergy;
            double maxSpeed = 0;
            double maxStretch = 0;
            for (int step = 0; step < 900; step++) {
                world.step(DT);
                for (RigidBody b : chain) {
                    assertTrue(finite(b), "NaN/Inf in step " + step);
                    maxSpeed = Math.max(maxSpeed, b.linearVelocity().length());
                }
                maxEnergy = Math.max(maxEnergy, energy(chain, PhysicsWorld.DEFAULT_GRAVITY));
                for (Joint j : world.joints()) {
                    maxStretch = Math.max(maxStretch, ((BallSocketJoint) j).pivotError());
                }
            }
            System.out.println("XPBD chain heavy=" + heavy + ": maxSpeed=" + maxSpeed + " maxStretch=" + maxStretch
                    + " E0=" + initialEnergy + " Emax=" + maxEnergy);
            assertTrue(maxSpeed < 40.0, "speed " + maxSpeed);
            assertTrue(maxEnergy <= initialEnergy + 0.01 * Math.abs(initialEnergy) + 1.0,
                    "energy grew to " + maxEnergy);
            assertTrue(maxStretch < 0.25, "pivot stretch " + maxStretch);
        }
    }

    private static double hangingStretch(double alpha, int substeps) {
        PhysicsWorld world = xpbdWorld();
        world.setXpbdSubsteps(substeps);
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.2, 0.2, 0.2)), 0.0, new Vec3(0, 10, 0),
                Quat.IDENTITY);
        RigidBody weight = world.createBody(new SphereShape(0.3), 50.0, new Vec3(0, 8.5, 0), Quat.IDENTITY);
        BallSocketJoint joint = new BallSocketJoint(anchor, weight, new Vec3(0, -0.2, 0), new Vec3(0, 1.3, 0));
        joint.setCompliance(alpha);
        assertEquals(alpha, joint.compliance());
        world.addJoint(joint);
        double sum = 0;
        int samples = 0;
        for (int step = 0; step < 900; step++) {
            world.step(DT);
            assertTrue(finite(weight));
            if (step >= 600) {
                sum += joint.pivotError(); // Mittel über mehrere Schwingungsperioden = Gleichgewichtsdehnung
                samples++;
            }
        }
        return sum / samples;
    }

    /**
     * Weiche Gelenke: Die Nachgiebigkeit {@code alpha} ist physikalisch skaliert – ein Gewicht von 50 kg dehnt das
     * Gelenk im Mittel um {@code alpha · m · g}, unabhängig von der Substep-Zahl; {@code alpha = 0} ist hart.
     */
    @Test
    void complianceIsPhysicallyScaledAndIndependentOfSubsteps() {
        double alpha = 2.0e-4;
        double expected = alpha * 50.0 * 9.81;
        assertTrue(hangingStretch(0.0, 10) < 1e-3);
        for (int substeps : new int[] {5, 10, 20}) {
            double stretch = hangingStretch(alpha, substeps);
            System.out.println("XPBD compliance substeps=" + substeps + " stretch=" + stretch
                    + " expected=" + expected);
            assertTrue(Math.abs(stretch - expected) < expected * 0.1,
                    "substeps " + substeps + ": stretch " + stretch + " vs " + expected);
        }
    }

    /** Standard-Modus bleibt Sequential Impulse; Moduswechsel ist umkehrbar. */
    @Test
    void defaultModeIsSequentialImpulse() {
        PhysicsWorld world = new PhysicsWorld();
        assertEquals(SolverMode.SEQUENTIAL_IMPULSE, world.solverMode());
        world.setSolverMode(SolverMode.XPBD);
        world.setSolverMode(SolverMode.SEQUENTIAL_IMPULSE);
        assertEquals(SolverMode.SEQUENTIAL_IMPULSE, world.solverMode());
    }
}
