package de.swfdtf.core;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import de.swfdtf.math.Vec3;
import de.swfdtf.physics.BoxShape;
import de.swfdtf.physics.PhysicsWorld;
import de.swfdtf.physics.RigidBody;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Property-Based-Testing für 2D-Kollisions- und Physik-Invarianten ({@code #3230}).
 *
 * <p>Prüft Impulserhaltung, Tunneling-Freiheit und deterministische Trennungsvektoren über jeweils
 * {@value #RUNS} Simulationsläufe ohne NaN-Koordinaten oder steckengebliebene Kollisionspaare.</p>
 */
class Physics2DPropertyTest {

    private static final int RUNS = 5_000;
    private static final float DT = 1.0f / 60.0f;

    private record MomentumScenario(
            float ax, float ay, float aw, float ah, float avx, float avy, float massA,
            float bx, float by, float bw, float bh, float bvx, float bvy, float massB,
            float restitution
    ) {
    }

    private record TunnelScenario(
            float startX, float startY, float size, float vx, float vy,
            float wallX, float wallY, float wallW, float wallH, float restitution
    ) {
    }

    private record OverlapScenario(
            Rect2f a, Rect2f b, float invMassA, float invMassB, float vxA, float vyA, float vxB, float vyB
    ) {
    }

    private static PropertyCheck.Gen<MomentumScenario> momentumScenarios() {
        return (r, s) -> {
            float aw = range(r, 8.0f, 40.0f);
            float ah = range(r, 8.0f, 40.0f);
            float bw = range(r, 8.0f, 40.0f);
            float bh = range(r, 8.0f, 40.0f);
            float ax = range(r, -50.0f, 50.0f);
            float ay = range(r, -50.0f, 50.0f);
            // Rechts neben A platzieren mit geringem Abstand, sodass sie sich in 1..4 Ticks treffen
            float gap = range(r, 0.5f, 8.0f);
            float bx = ax + aw + gap;
            float by = ay + range(r, -ah * 0.4f, ah * 0.4f);
            float avx = range(r, 60.0f, 600.0f);
            float bvx = range(r, -600.0f, -10.0f);
            float avy = range(r, -120.0f, 120.0f);
            float bvy = range(r, -120.0f, 120.0f);
            return new MomentumScenario(
                    ax, ay, aw, ah, avx, avy, range(r, 0.5f, 20.0f),
                    bx, by, bw, bh, bvx, bvy, range(r, 0.5f, 20.0f),
                    range(r, 0.0f, 1.0f)
            );
        };
    }

    private static PropertyCheck.Gen<TunnelScenario> tunnelScenarios() {
        return (r, s) -> {
            float size = range(r, 4.0f, 24.0f);
            float wallX = range(r, -20.0f, 20.0f);
            float wallY = range(r, -100.0f, 100.0f);
            float wallW = range(r, 1.0f, 10.0f);
            float wallH = range(r, 60.0f, 200.0f);
            float dist = range(r, 2.0f, 20.0f);
            float startX = wallX - size - dist;
            float startY = wallY + range(r, 4.0f, wallH - size - 4.0f);
            // Hohe Geschwindigkeit: legt in einem 1/60s-Tick deutlich mehr als dist + Wandstärke zurück
            float vx = range(r, 2_500.0f, 15_000.0f);
            float vy = range(r, -60.0f, 60.0f);
            return new TunnelScenario(
                    startX, startY, size, vx, vy,
                    wallX, wallY, wallW, wallH,
                    range(r, 0.0f, 1.0f)
            );
        };
    }

    private static PropertyCheck.Gen<OverlapScenario> overlapScenarios() {
        return (r, s) -> {
            float aw = range(r, 1.0f, 80.0f);
            float ah = range(r, 1.0f, 80.0f);
            float bw = range(r, 1.0f, 80.0f);
            float bh = range(r, 1.0f, 80.0f);
            float ax = range(r, -200.0f, 200.0f);
            float ay = range(r, -200.0f, 200.0f);
            boolean identicalCenter = r.nextInt(10) == 0;
            float bx = identicalCenter
                    ? ax + (aw - bw) * 0.5f
                    : ax + range(r, -bw * 0.85f, aw * 0.85f);
            float by = identicalCenter
                    ? ay + (ah - bh) * 0.5f
                    : ay + range(r, -bh * 0.85f, ah * 0.85f);
            float invA = r.nextInt(5) == 0 ? 0.0f : range(r, 0.05f, 2.0f);
            float invB = invA == 0.0f ? range(r, 0.05f, 2.0f) : range(r, 0.05f, 2.0f);
            return new OverlapScenario(
                    new Rect2f(ax, ay, aw, ah),
                    new Rect2f(bx, by, bw, bh),
                    invA, invB,
                    range(r, -100.0f, 100.0f), range(r, -100.0f, 100.0f),
                    range(r, -100.0f, 100.0f), range(r, -100.0f, 100.0f)
            );
        };
    }

    @Test
    void momentumConservationHoldsAndNoNaNsOrStuckPairsInFiveThousandRuns() {
        int passedSwept = PropertyCheck.forAll(3230_01L, RUNS, momentumScenarios(), sc -> {
            SweptCollision2D.Body2D a = new SweptCollision2D.Body2D(
                    new Rect2f(sc.ax(), sc.ay(), sc.aw(), sc.ah()),
                    new Vec2f(sc.avx(), sc.avy()),
                    1.0f / sc.massA(),
                    sc.restitution()
            );
            SweptCollision2D.Body2D b = new SweptCollision2D.Body2D(
                    new Rect2f(sc.bx(), sc.by(), sc.bw(), sc.bh()),
                    new Vec2f(sc.bvx(), sc.bvy()),
                    1.0f / sc.massB(),
                    sc.restitution()
            );

            double pxBefore = sc.massA() * (double) sc.avx() + sc.massB() * (double) sc.bvx();
            double pyBefore = sc.massA() * (double) sc.avy() + sc.massB() * (double) sc.bvy();
            double keBefore = 0.5 * sc.massA() * (sq(sc.avx()) + sq(sc.avy()))
                    + 0.5 * sc.massB() * (sq(sc.bvx()) + sq(sc.bvy()));

            SweptCollision2D.Body2D curA = a;
            SweptCollision2D.Body2D curB = b;
            for (int tick = 0; tick < 8; tick++) {
                SweptCollision2D.PairResolution res = SweptCollision2D.resolvePair(curA, curB, DT);
                curA = res.bodyA();
                curB = res.bodyB();
                if (!isFiniteBody(curA) || !isFiniteBody(curB) || curA.bounds().intersects(curB.bounds())) {
                    return false;
                }
            }

            double pxAfter = sc.massA() * (double) curA.velocity().x() + sc.massB() * (double) curB.velocity().x();
            double pyAfter = sc.massA() * (double) curA.velocity().y() + sc.massB() * (double) curB.velocity().y();
            double keAfter = 0.5 * sc.massA() * (sq(curA.velocity().x()) + sq(curA.velocity().y()))
                    + 0.5 * sc.massB() * (sq(curB.velocity().x()) + sq(curB.velocity().y()));

            double momTol = 1e-2 * Math.max(1.0, Math.hypot(pxBefore, pyBefore));
            double keTol = 1e-2 * Math.max(1.0, keBefore);
            return Math.abs(pxAfter - pxBefore) <= momTol
                    && Math.abs(pyAfter - pyBefore) <= momTol
                    && keAfter <= keBefore + keTol;
        });
        assertEquals(RUNS, passedSwept);

        // Zusätzlich 5.000 Läufe in der deterministischen PhysicsWorld (2D in XY-Ebene ohne Schwerkraft)
        int passedWorld = PropertyCheck.forAll(3230_02L, RUNS, momentumScenarios(), sc -> {
            PhysicsWorld world = new PhysicsWorld();
            world.setGravity(Vec3.ZERO);
            RigidBody bodyA = world.createBody(
                    new BoxShape(new Vec3(sc.aw() * 0.05, sc.ah() * 0.05, 0.5)),
                    sc.massA(),
                    new Vec3(sc.ax() * 0.1, sc.ay() * 0.1, 0.0),
                    Quat.IDENTITY
            );
            RigidBody bodyB = world.createBody(
                    new BoxShape(new Vec3(sc.bw() * 0.05, sc.bh() * 0.05, 0.5)),
                    sc.massB(),
                    new Vec3((sc.ax() + sc.aw() * 0.5 + sc.bw() * 0.5 + 0.05) * 0.1, sc.ay() * 0.1, 0.0),
                    Quat.IDENTITY
            );
            bodyA.setLinearVelocity(new Vec3(sc.avx() * 0.05, sc.avy() * 0.05, 0.0));
            bodyB.setLinearVelocity(new Vec3(sc.bvx() * 0.05, sc.bvy() * 0.05, 0.0));
            bodyA.setFriction(0.0);
            bodyB.setFriction(0.0);

            double pBeforeX = sc.massA() * bodyA.linearVelocity().x() + sc.massB() * bodyB.linearVelocity().x();
            double pBeforeY = sc.massA() * bodyA.linearVelocity().y() + sc.massB() * bodyB.linearVelocity().y();

            for (int tick = 0; tick < 6; tick++) {
                world.step(DT);
                if (!bodyA.position().isFinite() || !bodyB.position().isFinite()
                        || !bodyA.linearVelocity().isFinite() || !bodyB.linearVelocity().isFinite()) {
                    return false;
                }
            }

            double pAfterX = sc.massA() * bodyA.linearVelocity().x() + sc.massB() * bodyB.linearVelocity().x();
            double pAfterY = sc.massA() * bodyA.linearVelocity().y() + sc.massB() * bodyB.linearVelocity().y();
            double tol = 1e-6 * Math.max(1.0, Math.hypot(pBeforeX, pBeforeY));
            return Math.abs(pAfterX - pBeforeX) <= tol && Math.abs(pAfterY - pBeforeY) <= tol;
        });
        assertEquals(RUNS, passedWorld);
    }

    @Test
    void fastProjectilesDoNotTunnelThroughThinWallsInFiveThousandRuns() {
        int passed = PropertyCheck.forAll(3230_03L, RUNS, tunnelScenarios(), sc -> {
            SweptCollision2D.Body2D projectile = new SweptCollision2D.Body2D(
                    new Rect2f(sc.startX(), sc.startY(), sc.size(), sc.size()),
                    new Vec2f(sc.vx(), sc.vy()),
                    1.0f,
                    sc.restitution()
            );
            SweptCollision2D.Body2D wall = new SweptCollision2D.Body2D(
                    new Rect2f(sc.wallX(), sc.wallY(), sc.wallW(), sc.wallH()),
                    new Vec2f(0.0f, 0.0f),
                    0.0f,
                    sc.restitution()
            );

            SweptCollision2D.PairResolution res = SweptCollision2D.resolvePair(projectile, wall, DT);
            SweptCollision2D.Body2D after = res.bodyA();
            if (!isFiniteBody(after) || after.bounds().intersects(wall.bounds())) {
                return false;
            }
            // Bei Frontalbewegung darf das Projektil nicht hinter die Wand (x > wallX) tunneln
            return res.collided() && after.bounds().right() <= wall.bounds().x() + 1e-3f;
        });
        assertEquals(RUNS, passed);
    }

    @Test
    void overlappingHitboxesProduceDeterministicSeparationVectorsWithoutNaNsOrStuckPairs() {
        int passed = PropertyCheck.forAll(3230_04L, RUNS, overlapScenarios(), sc -> {
            SweptCollision2D.SeparationResult sep1 = SweptCollision2D.minimumTranslationVector(sc.a(), sc.b());
            SweptCollision2D.SeparationResult sep2 = SweptCollision2D.minimumTranslationVector(sc.a(), sc.b());
            if (!sep1.equals(sep2)) {
                return false;
            }
            if (!Float.isFinite(sep1.mtvX()) || !Float.isFinite(sep1.mtvY())
                    || !Float.isFinite(sep1.normalX()) || !Float.isFinite(sep1.normalY())
                    || !Float.isFinite(sep1.penetration())) {
                return false;
            }
            if (sc.a().intersects(sc.b())) {
                if (!sep1.overlapping() || sep1.penetration() <= 0.0f) {
                    return false;
                }
                double normalLen = Math.hypot(sep1.normalX(), sep1.normalY());
                if (Math.abs(normalLen - 1.0) > 1e-5) {
                    return false;
                }
            }

            SweptCollision2D.Body2D a = new SweptCollision2D.Body2D(
                    sc.a(), new Vec2f(sc.vxA(), sc.vyA()), sc.invMassA(), 0.5f);
            SweptCollision2D.Body2D b = new SweptCollision2D.Body2D(
                    sc.b(), new Vec2f(sc.vxB(), sc.vyB()), sc.invMassB(), 0.5f);
            SweptCollision2D.PairResolution r1 = SweptCollision2D.resolvePair(a, b, DT);
            SweptCollision2D.PairResolution r2 = SweptCollision2D.resolvePair(a, b, DT);
            if (!r1.equals(r2)) {
                return false;
            }
            if (!isFiniteBody(r1.bodyA()) || !isFiniteBody(r1.bodyB())) {
                return false;
            }
            // Keine steckengebliebene Überlappung nach der Auflösung
            return !r1.bodyA().bounds().intersects(r1.bodyB().bounds());
        });
        assertEquals(RUNS, passed);
    }

    private static boolean isFiniteBody(SweptCollision2D.Body2D b) {
        return Float.isFinite(b.bounds().x()) && Float.isFinite(b.bounds().y())
                && Float.isFinite(b.bounds().width()) && Float.isFinite(b.bounds().height())
                && Float.isFinite(b.velocity().x()) && Float.isFinite(b.velocity().y());
    }

    private static double sq(float v) {
        return (double) v * v;
    }

    private static float range(SplittableRandom r, float min, float max) {
        return (float) r.nextDouble(min, max);
    }
}
