package de.swfdtf.xr;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #6064}: Figur steht im Simulator auf der erkannten Boden- oder Tischfläche.
 */
class XrSurfacePlacerTest {

    private static final List<XrRoomPlane> ROOM = List.of(
            new XrRoomPlane("floor", XrRoomPlane.Kind.FLOOR, 0.0f, 0.0f, -2.0f, 6.0f, 6.0f, 0.0f, 1.0f, 0.0f),
            new XrRoomPlane("table", XrRoomPlane.Kind.TABLE, 1.5f, 0.75f, -2.0f, 1.2f, 0.8f, 0.0f, 1.0f, 0.0f),
            new XrRoomPlane("wall", XrRoomPlane.Kind.WALL, 0.0f, 1.5f, -5.0f, 6.0f, 3.0f, 0.0f, 0.0f, 1.0f),
            new XrRoomPlane("ceiling", XrRoomPlane.Kind.CEILING, 0.0f, 2.8f, -2.0f, 6.0f, 6.0f, 0.0f, -1.0f, 0.0f));

    @Test
    void figureLandsOnRecognizedFloorAndFacesViewer() {
        XrPose viewer = XrPose.at(0.0f, 1.6f, 0.0f);
        Optional<XrPose> placed = XrSurfacePlacer.placeOnFloor(ROOM, 0.0f, -2.0f, viewer);
        assertTrue(placed.isPresent());
        assertEquals(0.0f, placed.get().px(), 1e-5f);
        assertEquals(0.0f, placed.get().py(), 1e-5f);
        assertEquals(-2.0f, placed.get().pz(), 1e-5f);

        // Lokale +Z-Achse zeigt zum Betrachter (0, 0, 0).
        Quaternionf q = new Quaternionf(
                placed.get().qx(), placed.get().qy(), placed.get().qz(), placed.get().qw());
        Vector3f facing = q.transform(new Vector3f(0.0f, 0.0f, 1.0f));
        assertEquals(0.0f, facing.x, 1e-4f);
        assertEquals(1.0f, facing.z, 1e-4f);
    }

    @Test
    void placesPropOnTableAndIgnoresWallsCeilingsAndOutsideTargets() {
        Optional<XrPose> onTable = XrSurfacePlacer.placeOnSurface(ROOM, 1.5f, -2.0f, 2.0f, null);
        assertTrue(onTable.isPresent());
        assertEquals(0.75f, onTable.get().py(), 1e-5f);

        // Boden-only ignoriert den Tisch und landet auf dem Boden.
        Optional<XrPose> underTable = XrSurfacePlacer.placeOnFloor(ROOM, 1.5f, -2.0f, null);
        assertTrue(underTable.isPresent());
        assertEquals(0.0f, underTable.get().py(), 1e-5f);

        // Außerhalb der erkannten Boden-/Tischfläche -> leer.
        assertTrue(XrSurfacePlacer.placeOnSurface(ROOM, 10.0f, -2.0f, 3.0f, null).isEmpty());
    }
}
