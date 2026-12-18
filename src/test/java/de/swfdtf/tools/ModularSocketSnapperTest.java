package de.swfdtf.tools;

import de.swfdtf.tools.ModularSocketSnapper.Point;
import de.swfdtf.tools.ModularSocketSnapper.Prefab;
import de.swfdtf.tools.ModularSocketSnapper.Socket;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3848}: Zwei modulare Korridor-Prefabs rasten per Socket-Snap mit exakt {@code 0.0f}
 * Positionsabweichung aneinander. Dazu Grid-, Winkel-, Vertex- und Surface-Ray-Snap.
 */
class ModularSocketSnapperTest {

    /** Korridor-Modul: 4 m lang, Anschlüsse bei ±2 m auf der X-Achse. */
    private static final Socket EAST = new Socket("east", new Point(2f, 0f, 0f));
    private static final Socket WEST = new Socket("west", new Point(-2f, 0f, 0f));

    @Test
    void unrotatedCorridorSocketSnapHasExactlyZeroDeviation() {
        Prefab fixed = new Prefab(new Point(0f, 0f, 0f), 0);
        Prefab moving = new Prefab(new Point(9.25f, 1f, 5f), 0);

        Prefab snapped = ModularSocketSnapper.snapSocket(moving, WEST, fixed, EAST);

        assertEquals(new Point(4f, 0f, 0f), snapped.position());
        assertEquals(0.0f, ModularSocketSnapper.socketDeviation(snapped, WEST, fixed, EAST), 0.0f);
    }

    @Test
    void rotatedCorridorSocketSnapHasExactlyZeroDeviation() {
        Socket north = new Socket("north", new Point(0f, 0f, 2f));
        Socket south = new Socket("south", new Point(0f, 0f, -2f));
        Prefab fixed = new Prefab(new Point(1.5f, 0f, -2.25f), 1);
        Prefab moving = new Prefab(new Point(-7f, 0f, 12.5f), 3);

        Prefab snapped = ModularSocketSnapper.snapSocket(moving, south, fixed, north);

        assertEquals(0.0f, ModularSocketSnapper.socketDeviation(snapped, south, fixed, north), 0.0f);
        assertEquals(3, snapped.quarterTurnsY());
    }

    @Test
    void quarterTurnsAreExactRotations() {
        Point p = new Point(1f, 2f, 3f);
        assertEquals(new Point(3f, 2f, -1f), ModularSocketSnapper.rotateY(p, 1));
        assertEquals(new Point(-1f, 2f, -3f), ModularSocketSnapper.rotateY(p, 2));
        assertEquals(new Point(-3f, 2f, 1f), ModularSocketSnapper.rotateY(p, 3));
        assertEquals(p, ModularSocketSnapper.rotateY(p, 0));
    }

    @Test
    void invalidQuarterTurnsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Prefab(new Point(0f, 0f, 0f), 4));
    }

    @Test
    void gridSnapRoundsToStep() {
        assertEquals(1.5f, ModularSocketSnapper.snapToGrid(1.26f, 0.5f), 0.0f);
        assertEquals(-0.5f, ModularSocketSnapper.snapToGrid(-0.7f, 0.5f), 0.0f);
        assertThrows(IllegalArgumentException.class, () -> ModularSocketSnapper.snapToGrid(1f, 0f));
    }

    @Test
    void angleSnapUsesOnlyAllowedIncrements() {
        assertEquals(45f, ModularSocketSnapper.snapAngle(50f, 45), 0.0f);
        assertEquals(180f, ModularSocketSnapper.snapAngle(170f, 90), 0.0f);
        assertEquals(15f, ModularSocketSnapper.snapAngle(14f, 15), 0.0f);
        assertThrows(IllegalArgumentException.class, () -> ModularSocketSnapper.snapAngle(10f, 30));
    }

    @Test
    void vertexSnapFindsNearestVertexWithinRadiusOnly() {
        float[] vertices = {0f, 0f, 0f, 1f, 0f, 0f, 5f, 5f, 5f};

        assertEquals(new Point(1f, 0f, 0f),
                ModularSocketSnapper.snapToVertex(new Point(0.9f, 0f, 0f), vertices, 0.5f));
        Point far = new Point(3f, 0f, 0f);
        assertEquals(far, ModularSocketSnapper.snapToVertex(far, vertices, 0.5f));
    }

    @Test
    void surfaceRaySnapHitsHorizontalSurfaceOnlyForwards() {
        Optional<Point> hit = ModularSocketSnapper.raySurfaceHit(
                new Point(0f, 2f, 0f), new Point(0f, -1f, 0f), 0f);
        assertTrue(hit.isPresent());
        assertEquals(new Point(0f, 0f, 0f), hit.get());

        assertEquals(Optional.empty(), ModularSocketSnapper.raySurfaceHit(
                new Point(0f, 2f, 0f), new Point(0f, 1f, 0f), 0f));
    }
}
