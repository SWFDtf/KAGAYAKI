package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OffMeshNavigator2DTest {

    /** 20×10-Raum mit Graben (x 9..11) bis fast an den oberen Rand. */
    private static NavMesh2D room(double trenchTop) {
        return new NavMesh2D(new double[] {0, 0, 9, 0, 9, trenchTop, 11, trenchTop, 11, 0, 20, 0, 20, 10, 0, 10},
                List.of());
    }

    @Test
    void companionUsesJumpLinkInsteadOfWalkingAround() {
        OffMeshNavigator2D nav = new OffMeshNavigator2D(room(9));
        assertTrue(length(nav.plan(2, 2, 18, 2), 2, 2) > 20);
        nav.addLink(new OffMeshLink2D(8.5, 2, 11.5, 2, OffMeshLink2D.State.JUMP));
        OffMeshNavigator2D.Agent agent = new OffMeshNavigator2D.Agent(2, 2, nav.plan(2, 2, 18, 2));
        boolean jumped = false;
        int ticks = 0;
        while (!agent.arrived() && ticks < 170) {
            agent.advance(0.1);
            jumped |= agent.state() == OffMeshLink2D.State.JUMP;
            assertEquals(2, agent.y(), 1e-6);
            ticks++;
        }
        assertTrue(jumped && agent.arrived());
        assertEquals(18, agent.x(), 1e-9);
        assertTrue(length(nav.plan(18, 2, 2, 2), 18, 2) > 20, "Link ist gerichtet");
    }

    @Test
    void everyLinkStateIsObservableEvenWhenShorterThanOneTick() {
        for (OffMeshLink2D.State state : new OffMeshLink2D.State[] {
                OffMeshLink2D.State.TELEPORT, OffMeshLink2D.State.CLIMB, OffMeshLink2D.State.JUMP}) {
            OffMeshNavigator2D nav = new OffMeshNavigator2D(room(9));
            double endX = state == OffMeshLink2D.State.TELEPORT ? 11.5 : 11.05;
            nav.addLink(new OffMeshLink2D(8.95, 2, endX, 2, state));
            OffMeshNavigator2D.Agent agent = new OffMeshNavigator2D.Agent(2, 2, nav.plan(2, 2, 18, 2));
            boolean seen = false;
            for (int tick = 0; tick < 100 && !agent.arrived(); tick++) {
                agent.advance(5);
                seen |= agent.state() == state;
            }
            assertTrue(seen && agent.arrived(), "State " + state);
        }
    }

    private static double length(List<OffMeshNavigator2D.Waypoint> route, double x, double y) {
        double sum = 0;
        for (OffMeshNavigator2D.Waypoint w : route) {
            sum += Math.hypot(w.x() - x, w.y() - y);
            x = w.x();
            y = w.y();
        }
        return sum;
    }
}
