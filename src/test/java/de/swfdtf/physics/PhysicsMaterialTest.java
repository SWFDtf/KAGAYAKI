package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3651}: Auf einer schiefen Ebene geht ein Körper exakt beim Winkel
 * {@code atan(staticFriction)} vom Haften ins Rutschen über; dazu Combine-Modi und Restitutionsschwelle.
 */
class PhysicsMaterialTest {

    private static final double DT = 1.0 / 60.0;
    private static final double MU_S = 0.6;
    private static final double MU_D = 0.4;

    /** Verschiebung entlang der Ebene nach {@code ticks} Schritten für einen gegebenen Neigungswinkel. */
    private static double slideDistance(double angle, PhysicsMaterial boxMaterial, PhysicsMaterial rampMaterial,
            int ticks) {
        PhysicsWorld world = new PhysicsWorld();
        world.setSleepingEnabled(false);
        Quat tilt = Quat.fromAxisAngle(new Vec3(0, 0, 1), angle);
        RigidBody ramp = world.createBody(new BoxShape(new Vec3(50, 0.5, 5)), 0, Vec3.ZERO, tilt);
        Vec3 normal = tilt.rotate(new Vec3(0, 1, 0));
        Vec3 along = tilt.rotate(new Vec3(1, 0, 0));
        RigidBody box = world.createBody(new BoxShape(new Vec3(0.25, 0.25, 0.25)), 1.0,
                normal.scale(0.5 + 0.25), tilt);
        ramp.setMaterial(rampMaterial);
        box.setMaterial(boxMaterial);
        Vec3 start = box.position();
        for (int i = 0; i < ticks; i++) {
            world.step(DT);
        }
        return -box.position().sub(start).dot(along);
    }

    private static boolean slides(double angle) {
        PhysicsMaterial material = new PhysicsMaterial(MU_S, MU_D, 0.0);
        return slideDistance(angle, material, material, 180) > 1.0;
    }

    @Test
    void bodyHoldsJustBelowAndSlidesJustAboveAtanStaticFriction() {
        double critical = PhysicsMaterial.criticalSlideAngle(MU_S);
        assertEquals(Math.atan(MU_S), critical, 0.0);
        double half = Math.toRadians(0.25);
        assertFalse(slides(critical - half), "unterhalb von atan(mu_s) haftet der Körper");
        assertTrue(slides(critical + half), "oberhalb von atan(mu_s) rutscht der Körper");
    }

    @Test
    void transitionAngleIsFoundByBisectionWithinOneTenthOfADegree() {
        double lo = Math.toRadians(10);
        double hi = Math.toRadians(60);
        for (int i = 0; i < 20; i++) {
            double mid = 0.5 * (lo + hi);
            if (slides(mid)) {
                hi = mid;
            } else {
                lo = mid;
            }
        }
        double found = 0.5 * (lo + hi);
        assertEquals(Math.atan(MU_S), found, Math.toRadians(0.1),
                "gefunden " + Math.toDegrees(found) + " Grad, erwartet " + Math.toDegrees(Math.atan(MU_S)));
    }

    @Test
    void transitionFollowsTheMaterialForOtherCoefficients() {
        for (double mu : new double[] {0.3, 1.0}) {
            PhysicsMaterial material = new PhysicsMaterial(mu, mu * 0.5, 0.0);
            double critical = Math.atan(mu);
            double half = Math.toRadians(0.3);
            assertTrue(slideDistance(critical - half, material, material, 180) < 0.05, "mu=" + mu + " haftet");
            assertTrue(slideDistance(critical + half, material, material, 180) > 1.0, "mu=" + mu + " rutscht");
        }
    }

    @Test
    void slidingUsesTheLowerDynamicFriction() {
        // Zwischen atan(mu_d) und atan(mu_s) haftet ein ruhender Körper, ein angestoßener rutscht weiter.
        double angle = 0.5 * (Math.atan(MU_D) + Math.atan(MU_S));
        PhysicsMaterial material = new PhysicsMaterial(MU_S, MU_D, 0.0);
        assertTrue(slideDistance(angle, material, material, 180) < 0.05);

        PhysicsWorld world = new PhysicsWorld();
        world.setSleepingEnabled(false);
        Quat tilt = Quat.fromAxisAngle(new Vec3(0, 0, 1), angle);
        RigidBody ramp = world.createBody(new BoxShape(new Vec3(80, 0.5, 5)), 0, Vec3.ZERO, tilt);
        RigidBody box = world.createBody(new BoxShape(new Vec3(0.25, 0.25, 0.25)), 1.0,
                tilt.rotate(new Vec3(0, 0.75, 0)), tilt);
        ramp.setMaterial(material);
        box.setMaterial(material);
        box.setLinearVelocity(tilt.rotate(new Vec3(-3, 0, 0)));
        for (int i = 0; i < 60; i++) {
            world.step(DT);
        }
        double speed = box.linearVelocity().dot(tilt.rotate(new Vec3(-1, 0, 0)));
        // Gleitreibung: a = g (sin - mu_d cos) > 0, die Geschwindigkeit wächst über die Anfangsgeschwindigkeit.
        double expected = 3.0 + 9.81 * (Math.sin(angle) - MU_D * Math.cos(angle)) * 1.0;
        assertEquals(expected, speed, 0.25);
    }

    @Test
    void combineModesResolveByPriority() {
        PhysicsMaterial a = new PhysicsMaterial(0.8, 0.6, 0.2, 1.0, CombineMode.AVERAGE, CombineMode.AVERAGE);
        PhysicsMaterial b = new PhysicsMaterial(0.4, 0.2, 0.6, 3.0, CombineMode.AVERAGE, CombineMode.AVERAGE);
        PhysicsMaterial.Combined avg = PhysicsMaterial.combine(a, b);
        assertEquals(0.6, avg.staticFriction(), 1e-12);
        assertEquals(0.4, avg.dynamicFriction(), 1e-12);
        assertEquals(0.4, avg.restitution(), 1e-12);
        assertEquals(2.0, avg.restitutionThreshold(), 1e-12);

        assertEquals(0.4, PhysicsMaterial.combine(a.withCombine(CombineMode.MIN, CombineMode.MIN), b)
                .staticFriction(), 1e-12);
        assertEquals(0.32, PhysicsMaterial.combine(a, b.withCombine(CombineMode.MULTIPLY, CombineMode.AVERAGE))
                .staticFriction(), 1e-12);
        // MAX schlägt MULTIPLY, MULTIPLY schlägt MIN, MIN schlägt AVERAGE.
        assertEquals(0.8, PhysicsMaterial.combine(a.withCombine(CombineMode.MAX, CombineMode.MAX),
                b.withCombine(CombineMode.MULTIPLY, CombineMode.MULTIPLY)).staticFriction(), 1e-12);
        assertEquals(0.32, PhysicsMaterial.combine(a.withCombine(CombineMode.MIN, CombineMode.MIN),
                b.withCombine(CombineMode.MULTIPLY, CombineMode.MULTIPLY)).staticFriction(), 1e-12);
        assertEquals(0.6, PhysicsMaterial.combine(a.withCombine(CombineMode.AVERAGE, CombineMode.MAX), b)
                .restitution(), 1e-12);
    }

    @Test
    void combineModeChangesTheSlideAngleOfTheContact() {
        PhysicsMaterial grippy = new PhysicsMaterial(1.0, 0.8, 0.0, 1.0, CombineMode.MIN, CombineMode.AVERAGE);
        PhysicsMaterial slippery = new PhysicsMaterial(0.2, 0.1, 0.0, 1.0, CombineMode.MIN, CombineMode.AVERAGE);
        // MIN: Kontakt-mu_s = 0.2 -> kritischer Winkel atan(0.2)
        double critical = Math.atan(0.2);
        assertTrue(slideDistance(critical - Math.toRadians(0.3), grippy, slippery, 180) < 0.05);
        assertTrue(slideDistance(critical + Math.toRadians(0.3), grippy, slippery, 180) > 1.0);
    }

    @Test
    void restitutionThresholdSuppressesSlowBounces() {
        double slowRebound = reboundSpeed(0.5, 0.5);   // Annäherung 0.5 m/s < Schwelle 1.0
        double fastRebound = reboundSpeed(0.5, 3.0);   // Annäherung 3.0 m/s > Schwelle
        assertTrue(slowRebound < 0.05, "unterhalb der Schwelle kein Rückprall: " + slowRebound);
        assertEquals(1.5, fastRebound, 0.1);
        // Schwelle 0.2 lässt auch den langsamen Aufprall zurückprallen.
        assertTrue(reboundSpeed(0.5, 0.5, 0.2) > 0.2);
    }

    private static double reboundSpeed(double restitution, double impactSpeed) {
        return reboundSpeed(restitution, impactSpeed, PhysicsMaterial.DEFAULT_RESTITUTION_THRESHOLD);
    }

    private static double reboundSpeed(double restitution, double impactSpeed, double threshold) {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        world.setSleepingEnabled(false);
        RigidBody floor = world.createBody(new BoxShape(new Vec3(5, 0.5, 5)), 0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        RigidBody ball = world.createBody(new SphereShape(0.25), 1.0, new Vec3(0, 0.25 + 0.05, 0), Quat.IDENTITY);
        PhysicsMaterial material = new PhysicsMaterial(0.5, 0.5, restitution, threshold, CombineMode.AVERAGE,
                CombineMode.MAX);
        floor.setMaterial(material);
        ball.setMaterial(material);
        ball.setLinearVelocity(new Vec3(0, -impactSpeed, 0));
        double max = 0.0;
        for (int i = 0; i < 20; i++) {
            world.step(DT);
            max = Math.max(max, ball.linearVelocity().y());
        }
        return max;
    }

    @Test
    void invalidMaterialsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PhysicsMaterial(-0.1, 0.1, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new PhysicsMaterial(0.5, Double.NaN, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new PhysicsMaterial(0.5, 0.5, 1.5));
        assertThrows(IllegalArgumentException.class,
                () -> new PhysicsMaterial(0.5, 0.5, 0.5, -1.0, CombineMode.MIN, CombineMode.MIN));
        assertThrows(IllegalArgumentException.class,
                () -> new PhysicsMaterial(0.5, 0.5, 0.5, 1.0, null, CombineMode.MIN));
    }
}
