package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt das Akzeptanzkriterium von {@code #4449}: Ziel innerhalb 0,05 m, ohne Oszillation oder Wanddurchbruch. */
final class SteeringControllerTest {

    private static final double DT = 0.05;
    private static final double RADIUS = 0.25;
    private static final double MAX_SPEED = 1.5;
    private static final double SLOW_RADIUS = 1.0;
    private static final double TOLERANCE = 0.05;
    private static final double EPS = 1e-6;
    private static final int MAX_TICKS = 4000;

    /** L-förmiger Korridor (Breite 2 m) als geschlossene Wandkante; Pfad (0,0) → (10,0) → (10,10). */
    private static final List<WallSegment> L_WALLS = List.of(
            new WallSegment(-1, -1, 11, -1),
            new WallSegment(11, -1, 11, 11),
            new WallSegment(11, 11, 9, 11),
            new WallSegment(9, 11, 9, 1),
            new WallSegment(9, 1, -1, 1),
            new WallSegment(-1, 1, -1, -1));
    private static final double[][] L_PATH = {{0, 0}, {10, 0}, {10, 10}};

    private static double distToSegment(double px, double py, WallSegment w) {
        double ex = w.bx() - w.ax();
        double ey = w.by() - w.ay();
        double len2 = ex * ex + ey * ey;
        double t = Math.max(0.0, Math.min(1.0, ((px - w.ax()) * ex + (py - w.ay()) * ey) / len2));
        return Math.hypot(px - (w.ax() + t * ex), py - (w.ay() + t * ey));
    }

    private static double cross(double ax, double ay, double bx, double by) {
        return ax * by - ay * bx;
    }

    private static boolean properlyCrosses(double px1, double py1, double px2, double py2, WallSegment w) {
        double wx = w.bx() - w.ax();
        double wy = w.by() - w.ay();
        double d1 = cross(wx, wy, px1 - w.ax(), py1 - w.ay());
        double d2 = cross(wx, wy, px2 - w.ax(), py2 - w.ay());
        double sx = px2 - px1;
        double sy = py2 - py1;
        double d3 = cross(sx, sy, w.ax() - px1, w.ay() - py1);
        double d4 = cross(sx, sy, w.bx() - px1, w.by() - py1);
        return d1 * d2 < 0 && d3 * d4 < 0;
    }

    @Test
    void agentReachesCornerGoalWithoutOscillationOrWallPenetration() {
        SteeringController agent = new SteeringController(0.0, 0.0, L_PATH, L_WALLS, MAX_SPEED, RADIUS, SLOW_RADIUS);
        List<double[]> positions = new ArrayList<>();
        List<Double> remaining = new ArrayList<>();
        List<Double> speeds = new ArrayList<>();
        positions.add(new double[] {agent.x(), agent.y()});
        remaining.add(agent.remainingPathLength());

        int ticks = 0;
        while (!agent.arrived() && ticks < MAX_TICKS) {
            agent.step(DT, new double[0][]);
            ticks++;
            positions.add(new double[] {agent.x(), agent.y()});
            remaining.add(agent.remainingPathLength());
            speeds.add(Math.hypot(agent.vx(), agent.vy()));
        }
        assertTrue(agent.arrived(), "Ziel innerhalb " + MAX_TICKS + " Schritten erreicht");
        assertTrue(Math.hypot(10.0 - agent.x(), 10.0 - agent.y()) <= TOLERANCE,
                "Abstand zum Ziel ≤ 0,05 m: " + Math.hypot(10.0 - agent.x(), 10.0 - agent.y()));

        for (int i = 0; i < 40; i++) {
            agent.step(DT, new double[0][]);
            assertEquals(10.0, agent.x(), TOLERANCE, "kein Nachdriften nach Ankunft");
            assertEquals(10.0, agent.y(), TOLERANCE, "kein Nachdriften nach Ankunft");
            assertTrue(Math.hypot(10.0 - agent.x(), 10.0 - agent.y()) <= TOLERANCE);
        }

        for (int i = 0; i < positions.size(); i++) {
            double[] p = positions.get(i);
            for (WallSegment wall : L_WALLS) {
                assertTrue(distToSegment(p[0], p[1], wall) >= RADIUS - EPS,
                        "Wanddurchdringung bei Schritt " + i + " an " + wall);
            }
            if (i > 0) {
                double[] q = positions.get(i - 1);
                for (WallSegment wall : L_WALLS) {
                    assertFalse(properlyCrosses(q[0], q[1], p[0], p[1], wall),
                            "Schritt " + i + " kreuzt Wand " + wall);
                }
                assertTrue(remaining.get(i) <= remaining.get(i - 1) + 1e-4,
                        "Reststrecke steigt bei Schritt " + i + ": " + remaining.get(i - 1)
                                + " → " + remaining.get(i));
            }
        }

        // speeds[k] gehört zur Position nach Schritt k+1, also zur Reststrecke remaining[k+1].
        for (int i = 1; i < speeds.size(); i++) {
            if (remaining.get(i + 1) < SLOW_RADIUS) {
                assertTrue(speeds.get(i) <= speeds.get(i - 1) + EPS,
                        "Ankunftsbremse muss monoton fallen bei Schritt " + (i + 1));
            }
        }
    }

    @Test
    void wallSlidesTheAgentInsteadOfLettingItPenetrate() {
        List<WallSegment> wall = List.of(new WallSegment(-5, 1, 5, 1));
        SteeringController agent = new SteeringController(0.0, 0.0, new double[][] {{0, 0}, {4, 4}}, wall,
                MAX_SPEED, RADIUS, SLOW_RADIUS);
        double limitY = 1.0 - RADIUS;
        double slidXAtLimit = Double.NaN;
        for (int i = 0; i < 200; i++) {
            agent.step(DT, new double[0][]);
            assertTrue(agent.y() <= limitY + EPS, "Wand darf nicht durchdrungen werden: y=" + agent.y());
            if (Math.abs(agent.y() - limitY) < EPS && agent.x() > 1.0 && Double.isNaN(slidXAtLimit)) {
                slidXAtLimit = agent.x();
            }
        }
        assertFalse(Double.isNaN(slidXAtLimit), "Agent muss an der Wand entlanggleiten");
    }

    @Test
    void orcaReciprocalAvoidanceKeepsHeadOnAgentsApart() {
        SteeringController a = new SteeringController(0.0, 0.0, new double[][] {{0, 0}, {10, 0}},
                List.of(), MAX_SPEED, RADIUS, SLOW_RADIUS);
        SteeringController b = new SteeringController(3.0, 0.0, new double[][] {{3, 0}, {-7, 0}},
                List.of(), MAX_SPEED, RADIUS, SLOW_RADIUS);
        double minCenterDistance = Double.MAX_VALUE;
        for (int i = 0; i < 60; i++) {
            double[][] stateOfB = {{b.x(), b.y(), b.vx(), b.vy(), RADIUS}};
            double[][] stateOfA = {{a.x(), a.y(), a.vx(), a.vy(), RADIUS}};
            a.step(DT, stateOfB);
            b.step(DT, stateOfA);
            minCenterDistance = Math.min(minCenterDistance, Math.hypot(a.x() - b.x(), a.y() - b.y()));
        }
        // Ohne Ausweichung würden die Agenten auf der Achse zusammenstoßen (Abstand 0); der Mindestabstand belegt,
        // dass RVO2 sie rechtzeitig abbremst oder zur Seite lenkt.
        assertTrue(minCenterDistance >= 2 * RADIUS - 0.05, "Mindestabstand " + minCenterDistance);
    }
}
