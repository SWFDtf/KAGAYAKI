package de.swfdtf.world;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Interior/Exterior-Portal-Graph und Seamless-Scene-Transition ({@code #3826}).
 */
class PortalGraphTest {

    private static final double DT = 1.0 / 60.0;
    private static final Vec3 UP = Vec3.UNIT_Y;
    private static final Vec3 DOOR_OUTSIDE = new Vec3(10.0, 1.0, 0.0);
    private static final Vec3 DOOR_INSIDE = new Vec3(1000.0, 1.0, 1000.0);

    private record World(PortalGraph graph, WorldSpace city, WorldSpace tavern, WorldSpace cellar,
                         WorldPortal door, WorldPortal hatch) {
    }

    private static World world() {
        PortalGraph g = new PortalGraph();
        WorldSpace city = g.addSpace("Stadt", WorldSpace.Kind.EXTERIOR);
        WorldSpace tavern = g.addSpace("Taverne", WorldSpace.Kind.INTERIOR);
        WorldSpace cellar = g.addSpace("Keller", WorldSpace.Kind.INTERIOR);
        WorldPortal door = g.link(city, DOOR_OUTSIDE, tavern, DOOR_INSIDE, Vec3.UNIT_Z, UP, 0.75, 1.0);
        WorldPortal hatch = g.link(tavern, new Vec3(1000.0, 1.0, 990.0), cellar, new Vec3(-500.0, 1.0, -500.0),
                Vec3.UNIT_Z, UP, 0.75, 1.0);
        return new World(g, city, tavern, cellar, door, hatch);
    }

    @Test
    void walkingThroughThePortalKeepsEntityIdAndVelocityWithinFrameBudget() {
        World w = world();
        Vec3 velocity = new Vec3(0.03125, 0.0, -1.4);
        PortalTraveler player = w.graph().spawn(4711L, w.city(), new Vec3(10.2, 1.0, 3.0), velocity);
        w.graph().spawn(1L, w.city(), new Vec3(40.0, 1.0, 3.0), new Vec3(0.0, 0.0, -1.0));
        long maxFrame = 0;
        int transferFrame = -1;
        Vec3 beforeTransfer = null;
        for (int frame = 0; frame < 240; frame++) {
            long start = System.nanoTime();
            Vec3 previous = player.position();
            WorldSpace space = player.space();
            int transfers = w.graph().step(DT);
            Vec3 eye = player.position().add(new Vec3(0.0, 0.6, 0.0));
            PortalFrustum frustum = PortalFrustum.perspective(eye, player.velocity(), UP, Math.toRadians(70.0),
                    16.0 / 9.0, 0.05, 500.0);
            List<PortalView> views = w.graph().visibleSpaces(player.space(), eye, frustum, 4);
            long elapsed = System.nanoTime() - start;
            if (frame > 10) {
                maxFrame = Math.max(maxFrame, elapsed);
            }
            assertFalse(views.isEmpty());
            if (transfers > 0 && player.space().equals(w.tavern()) && transferFrame < 0) {
                transferFrame = frame;
                beforeTransfer = previous;
                assertSame(w.city(), space);
            }
        }
        System.out.printf("Portal-Durchgang: Transfer in Frame %d, max. Frame %.3f ms%n", transferFrame,
                maxFrame / 1e6);
        assertTrue(transferFrame > 0, "Spieler hat das Portal durchschritten");
        assertSame(player, w.graph().traveler(4711L), "dieselbe Entity");
        assertEquals(4711L, player.entityId());
        assertEquals(w.tavern(), player.space());
        assertEquals(velocity, player.velocity(), "Geschwindigkeit bitidentisch");
        assertEquals(1, player.transferCount());
        assertEquals(w.city(), w.graph().traveler(1L).space(), "Entity neben der Tür bleibt draußen");
        assertTrue(maxFrame < 16_600_000L, "Frametime " + maxFrame / 1e6 + " ms");
        Vec3 expectedInside = beforeTransfer.addScaled(velocity, DT).add(DOOR_INSIDE.sub(DOOR_OUTSIDE));
        assertTrue(beforeTransfer.sub(DOOR_OUTSIDE).z() > 0.0);
        Vec3 inside = player.position().sub(velocity.scale(DT * (240 - 1 - transferFrame)));
        assertTrue(inside.sub(expectedInside).length() < 1e-9, "Position stetig übertragen");

        player.setVelocity(new Vec3(0.0, 0.0, 2.0));
        for (int i = 0; i < 240 && player.space().equals(w.tavern()); i++) {
            w.graph().step(DT);
        }
        assertEquals(w.city(), player.space(), "Rückweg durch dasselbe Portal (bidirektional)");
        assertEquals(2, player.transferCount());
        assertEquals(new Vec3(0.0, 0.0, 2.0), player.velocity());
    }

    @Test
    void portalOutsideTheOpeningOrFromTheWrongSideDoesNotTransfer() {
        World w = world();
        PortalTraveler beside = w.graph().spawn(1L, w.city(), new Vec3(11.0, 1.0, 1.0), new Vec3(0, 0, -2));
        PortalTraveler behind = w.graph().spawn(2L, w.city(), new Vec3(10.0, 1.0, -1.0), new Vec3(0, 0, 2));
        for (int i = 0; i < 120; i++) {
            w.graph().step(DT);
        }
        assertEquals(w.city(), beside.space(), "neben der Öffnung (halbe Breite 0,75) kein Transfer");
        assertEquals(w.city(), behind.space(), "von der Rückseite kein Transfer");
    }

    @Test
    void visibilityThroughPortalsNarrowsTheFrustumAndAssignsStencilReferences() {
        World w = world();
        Vec3 eye = new Vec3(10.0, 1.5, 6.0);
        PortalFrustum frustum = PortalFrustum.perspective(eye, new Vec3(0, 0, -1), UP, Math.toRadians(70.0),
                16.0 / 9.0, 0.05, 1000.0);
        List<PortalView> views = w.graph().visibleSpaces(w.city(), eye, frustum, 4);
        assertEquals(3, views.size(), "Stadt -> Taverne -> Keller");
        assertEquals(w.city(), views.get(0).space());
        assertEquals(0, views.get(0).stencilRef());
        assertTrue(views.get(0).clipPolygon().isEmpty());
        PortalView tavern = views.get(1);
        assertEquals(w.tavern(), tavern.space());
        assertEquals(1, tavern.depth());
        assertEquals(1, tavern.stencilRef());
        assertEquals(List.of(w.door().id()), tavern.portalPath());
        assertEquals(4, tavern.clipPolygon().size());
        for (Vec3 c : tavern.clipPolygon()) {
            assertEquals(1000.0, c.z(), 1e-9, "Clip-Polygon liegt auf der Tür im Interior-Koordinatensystem");
        }
        assertEquals(eye.add(DOOR_INSIDE.sub(DOOR_OUTSIDE)), tavern.eye());
        assertTrue(tavern.mayShow(new Vec3(1000.0, 1.0, 995.0), 0.2), "hinter der Tür sichtbar");
        assertFalse(tavern.mayShow(new Vec3(1008.0, 1.0, 999.0), 0.2), "seitlich hinter der Wand verdeckt");
        assertEquals(w.cellar(), views.get(2).space());
        assertEquals(2, views.get(2).depth());
        assertEquals(2, views.get(2).stencilRef());
        assertEquals(List.of(w.door().id(), w.hatch().id()), views.get(2).portalPath());

        assertEquals(2, w.graph().visibleSpaces(w.city(), eye, frustum, 1).size(), "maxDepth begrenzt");
        PortalFrustum away = PortalFrustum.perspective(eye, new Vec3(0, 0, 1), UP, Math.toRadians(70.0),
                16.0 / 9.0, 0.05, 1000.0);
        assertEquals(1, w.graph().visibleSpaces(w.city(), eye, away, 4).size(), "Tür außerhalb des Sichtfelds");
        Vec3 sideEye = new Vec3(40.0, 1.5, 0.5);
        PortalFrustum side = PortalFrustum.perspective(sideEye, new Vec3(-1, 0, 0), UP, Math.toRadians(70.0),
                16.0 / 9.0, 0.05, 1000.0);
        List<PortalView> grazing = w.graph().visibleSpaces(w.city(), sideEye, side, 4);
        assertTrue(grazing.size() <= 2);

        Vec3 insideEye = new Vec3(1000.0, 1.5, 995.0);
        PortalFrustum lookOut = PortalFrustum.perspective(insideEye, new Vec3(0, 0, 1), UP, Math.toRadians(70.0),
                16.0 / 9.0, 0.05, 1000.0);
        List<PortalView> fromInside = w.graph().visibleSpaces(w.tavern(), insideEye, lookOut, 4);
        assertEquals(2, fromInside.size());
        assertEquals(w.city(), fromInside.get(1).space(), "vom Interior aus nach draußen sichtbar");
    }

    @Test
    void rejectsInvalidPortals() {
        PortalGraph g = new PortalGraph();
        WorldSpace a = g.addSpace("a", WorldSpace.Kind.EXTERIOR);
        assertThrows(IllegalArgumentException.class, () -> g.link(a, Vec3.ZERO, a, Vec3.ZERO, Vec3.UNIT_Z, UP, 1, 1));
        WorldSpace b = g.addSpace("b", WorldSpace.Kind.INTERIOR);
        assertThrows(IllegalArgumentException.class, () -> g.link(a, Vec3.ZERO, b, Vec3.ZERO, UP, UP, 1, 1));
        g.spawn(1L, a, Vec3.ZERO, Vec3.ZERO);
        assertThrows(IllegalArgumentException.class, () -> g.spawn(1L, b, Vec3.ZERO, Vec3.ZERO));
    }
}
