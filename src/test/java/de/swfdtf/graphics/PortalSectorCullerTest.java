package de.swfdtf.graphics;

import de.swfdtf.graphics.PortalSectorCuller.Aabb;
import de.swfdtf.graphics.PortalSectorCuller.Result;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1648}: Eine geschlossene Eichentür zwischen zwei Räumen reduziert die gerenderte Geometrie des
 * Nachbarraums auf 0 Meshes.
 */
class PortalSectorCullerTest {

    private int roomA;
    private int roomB;
    private int roomC;
    private int doorAB;
    private int doorBC;

    private static Aabb box(double cx, double cy, double cz, double half) {
        return new Aabb(cx - half, cy - half, cz - half, cx + half, cy + half, cz + half);
    }

    /** Tür in der Ebene {@code x = wallX}, Öffnung {@code z ∈ [4,6]}, {@code y ∈ [0, 2,2]}. */
    private static double[][] door(double wallX) {
        return new double[][]{{wallX, 0, 4}, {wallX, 0, 6}, {wallX, 2.2, 6}, {wallX, 2.2, 4}};
    }

    /** Drei Räume in einer Reihe (A, B, C) à 10 m, verbunden durch zwei Türen auf der Achse {@code z = 5}. */
    private PortalSectorCuller house() {
        PortalSectorCuller culler = new PortalSectorCuller();
        roomA = culler.addSector("A", new Aabb(0, 0, 0, 10, 3, 10));
        roomB = culler.addSector("B", new Aabb(10, 0, 0, 20, 3, 10));
        roomC = culler.addSector("C", new Aabb(20, 0, 0, 30, 3, 10));
        culler.addMesh(roomA, "a-table", box(7, 0.5, 5, 0.5));
        culler.addMesh(roomA, "a-lamp", box(6, 2.5, 3, 0.3));
        culler.addMesh(roomB, "b-chest", box(14, 0.5, 5, 0.5));
        culler.addMesh(roomB, "b-bed", box(16, 0.5, 5.5, 0.8));
        culler.addMesh(roomB, "b-shelf-hidden", box(14, 1, 9, 0.5));
        culler.addMesh(roomC, "c-statue", box(25, 1, 5, 0.5));
        doorAB = culler.addPortal(roomA, roomB, door(10));
        doorBC = culler.addPortal(roomB, roomC, door(20));
        return culler;
    }

    private static Matrix4f camera(double ex, double ey, double ez, double tx, double ty, double tz) {
        return new Matrix4f().perspective((float) Math.toRadians(70), 16f / 9f, 0.1f, 100f)
                .lookAt((float) ex, (float) ey, (float) ez, (float) tx, (float) ty, (float) tz, 0f, 1f, 0f);
    }

    @Test
    void closedOakDoorReducesTheNeighbourRoomToZeroMeshes() {
        PortalSectorCuller culler = house();
        Matrix4f vp = camera(2, 1.5, 5, 20, 1.2, 5);

        culler.setPortalOpen(doorAB, true);
        Result open = culler.cull(vp, 2, 1.5, 5);
        assertEquals(roomA, open.cameraSector());
        assertTrue(open.visibleCount(roomB) >= 2, "offene Tür zeigt Truhe und Bett: " + open.visibleMeshes());

        culler.setPortalOpen(doorAB, false);
        Result closed = culler.cull(vp, 2, 1.5, 5);
        assertEquals(0, closed.visibleCount(roomB), "geschlossene Tür: Nachbarraum 0 Meshes");
        assertEquals(0, closed.visibleCount(roomC), "und alles dahinter ebenfalls");
        assertTrue(closed.visibleCount(roomA) >= 1, "eigener Raum bleibt sichtbar");
    }

    @Test
    void doorConeRestrictsTheNeighbourRoomToMeshesSeenThroughTheOpening() {
        PortalSectorCuller culler = house();
        Result r = culler.cull(camera(2, 1.5, 5, 20, 1.2, 5), 2, 1.5, 5);
        assertTrue(r.visibleMeshes().get(roomB).contains("b-chest"));
        assertTrue(r.visibleMeshes().get(roomB).contains("b-bed"));
        assertTrue(!r.visibleMeshes().get(roomB).contains("b-shelf-hidden"),
                "liegt im Kamerakegel, aber hinter der Wand neben der Tür");
        assertTrue(r.totalVisible() < culler.meshCount(), "weniger als alle Meshes gerendert");
    }

    @Test
    void recursionFollowsChainsOfPortalsAndStopsAtAnyClosedDoor() {
        PortalSectorCuller culler = house();
        Matrix4f vp = camera(2, 1.5, 5, 28, 1.0, 5);
        assertEquals(1, culler.cull(vp, 2, 1.5, 5).visibleCount(roomC), "zwei offene Türen: Statue sichtbar");
        culler.setPortalOpen(doorBC, false);
        Result r = culler.cull(vp, 2, 1.5, 5);
        assertEquals(0, r.visibleCount(roomC));
        assertTrue(r.visibleCount(roomB) >= 2);
    }

    @Test
    void openPortalOutsideTheViewFrustumDoesNotLeakTheNeighbourRoom() {
        PortalSectorCuller culler = house();
        Result r = culler.cull(camera(2, 1.5, 5, -10, 1.5, 5), 2, 1.5, 5);
        assertEquals(0, r.visibleCount(roomB));
        assertEquals(0, r.visibleCount(roomC));
    }

    @Test
    void cyclicPortalGraphsTerminate() {
        PortalSectorCuller culler = house();
        culler.addPortal(roomC, roomA, new double[][]{{15, 0, 0}, {16, 0, 0}, {16, 1, 0}, {15, 1, 0}});
        Result r = culler.cull(camera(2, 1.5, 5, 20, 1.2, 5), 2, 1.5, 5);
        assertTrue(r.totalVisible() > 0);
    }

    @Test
    void cameraOutsideEverySectorSeesNothingAndInvalidInputIsRejected() {
        PortalSectorCuller culler = house();
        Result r = culler.cull(camera(2, 1.5, 5, 20, 1.2, 5), -50, 1, 1);
        assertEquals(-1, r.cameraSector());
        assertEquals(0, r.totalVisible());
        assertThrows(IllegalArgumentException.class, () -> new PortalSectorCuller(0));
        assertThrows(IllegalArgumentException.class, () -> culler.addPortal(0, 1, new double[][]{{0, 0, 0}}));
    }
}
