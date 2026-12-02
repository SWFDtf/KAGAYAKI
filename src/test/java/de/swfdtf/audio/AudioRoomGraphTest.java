package de.swfdtf.audio;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den portal-basierten Raum- und Schallausbreitungs-Graph ({@code #2031}).
 */
class AudioRoomGraphTest {

    private static final Vector3f LISTENER = new Vector3f(0f, 1.5f, 0f);
    private static final Vector3f SOURCE = new Vector3f(6f, 1.5f, 0f);

    /** Raum A (Hörer) und Raum B (Quelle) teilen die massive Wand bei x = 4; Tür bei z = -3. */
    private static AudioRoomGraph twoRoomsWithDoorLeftOfListener() {
        AudioRoomGraph g = new AudioRoomGraph();
        g.addRoom(new AudioRoomGraph.AudioRoom("A", new Vector3f(-4f, 0f, -4f), new Vector3f(4f, 3f, 4f)));
        g.addRoom(new AudioRoomGraph.AudioRoom("B", new Vector3f(4f, 0f, -4f), new Vector3f(12f, 3f, 4f)));
        g.addPortal(new AudioRoomGraph.AudioPortal("door", "A", "B", new Vector3f(4f, 1.2f, -3f)));
        return g;
    }

    private static float panFor(Vector3f virtualSource) throws Exception {
        try (AudioEngine engine = new AudioEngine(null, true)) {
            // Hörer blickt in +X (auf die Wand): rechts = forward x up = +Z, die Tür bei z=-3 liegt links
            engine.setListenerTransform(0f, 1.5f, 0f, 1f, 0f, 0f, 0f, 1f, 0f);
            return engine.computeSpatialPan(virtualSource.x, virtualSource.y, virtualSource.z);
        }
    }

    /**
     * Akzeptanz {@code #2031}: Schall aus dem Nachbarraum wandert virtuell in Richtung des offenen Türportals,
     * statt durch die massive Wand zu panen.
     */
    @Test
    void soundFromNeighbourRoomPansTowardsTheOpenDoorInsteadOfThroughTheWall() throws Exception {
        AudioRoomGraph g = twoRoomsWithDoorLeftOfListener();
        AudioRoomGraph.PropagationPath path = g.findPath(SOURCE, LISTENER);
        assertTrue(path.reachable());
        assertEquals(List.of("door"), path.portalIds());

        double expectedLength = SOURCE.distance(new Vector3f(4f, 1.2f, -3f))
                + new Vector3f(4f, 1.2f, -3f).distance(LISTENER);
        assertEquals(expectedLength, path.length(), 1e-4);
        assertEquals(path.length(), LISTENER.distance(path.virtualSourcePosition()), 1e-4);

        float straightPan = panFor(SOURCE);
        float graphPan = panFor(new Vector3f(path.virtualSourcePosition()));
        assertEquals(0.0f, straightPan, 1e-5f, "durch die Wand: Quelle direkt voraus");
        assertTrue(graphPan < -0.5f, "Tür links => Pan nach links, war " + graphPan);
        double expectedPan = -3.0 / Math.sqrt(16.0 + 0.09 + 9.0);
        assertEquals(expectedPan, graphPan, 1e-3);
    }

    @Test
    void closedDoorBlocksPathAndSecondDoorTakesOver() {
        AudioRoomGraph g = twoRoomsWithDoorLeftOfListener();
        g.addPortal(new AudioRoomGraph.AudioPortal("door2", "A", "B", new Vector3f(4f, 1.2f, 3f)));
        Vector3f source = new Vector3f(6f, 1.5f, 3f);
        // Quelle nahe z=3: die zweite Tür ist kürzer als die erste
        assertEquals(List.of("door2"), g.findPath(source, LISTENER).portalIds());
        g.setPortalOpen("door2", false);
        assertFalse(g.isPortalOpen("door2"));
        assertEquals(List.of("door"), g.findPath(source, LISTENER).portalIds());
        g.setPortalOpen("door", false);
        AudioRoomGraph.PropagationPath blocked = g.findPath(source, LISTENER);
        assertFalse(blocked.reachable());
        assertTrue(Double.isInfinite(blocked.length()));
    }

    @Test
    void curvedCorridorUsesShortestChainOfPortals() {
        AudioRoomGraph g = new AudioRoomGraph();
        g.addRoom(new AudioRoomGraph.AudioRoom("A", new Vector3f(0f, 0f, 0f), new Vector3f(4f, 3f, 4f)));
        g.addRoom(new AudioRoomGraph.AudioRoom("B", new Vector3f(4f, 0f, 0f), new Vector3f(8f, 3f, 4f)));
        g.addRoom(new AudioRoomGraph.AudioRoom("C", new Vector3f(4f, 0f, 4f), new Vector3f(8f, 3f, 8f)));
        g.addPortal(new AudioRoomGraph.AudioPortal("ab", "A", "B", new Vector3f(4f, 1f, 2f)));
        g.addPortal(new AudioRoomGraph.AudioPortal("bc", "B", "C", new Vector3f(6f, 1f, 4f)));
        Vector3f listener = new Vector3f(1f, 1f, 2f);
        Vector3f source = new Vector3f(6f, 1f, 6f);
        AudioRoomGraph.PropagationPath p = g.findPath(source, listener);
        assertEquals(List.of("bc", "ab"), p.portalIds(), "Quelle in C: erst Tür bc, dann ab");
        double expected = source.distance(new Vector3f(6f, 1f, 4f))
                + new Vector3f(6f, 1f, 4f).distance(new Vector3f(4f, 1f, 2f))
                + new Vector3f(4f, 1f, 2f).distance(listener);
        assertEquals(expected, p.length(), 1e-4);
        // Der Hörer nimmt den Schall aus der Richtung der letzten Tür "ab" wahr (entlang +X)
        Vector3f dir = new Vector3f(p.virtualSourcePosition()).sub(listener).normalize();
        assertEquals(1.0f, dir.x, 1e-5f);
    }

    @Test
    void sameRoomIsDirectAndOutsideRoomsIsUnreachable() {
        AudioRoomGraph g = twoRoomsWithDoorLeftOfListener();
        Vector3f inA = new Vector3f(-2f, 1.5f, 1f);
        AudioRoomGraph.PropagationPath direct = g.findPath(inA, LISTENER);
        assertTrue(direct.reachable());
        assertTrue(direct.portalIds().isEmpty());
        assertEquals(inA.distance(LISTENER), direct.length(), 1e-5);
        assertEquals(0.0f, new Vector3f(direct.virtualSourcePosition()).distance(inA), 1e-4f);
        assertFalse(g.findPath(new Vector3f(100f, 0f, 0f), LISTENER).reachable());
    }
}
