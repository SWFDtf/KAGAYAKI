package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1669}: Y-gesperrtes Billboard kippt in der Draufsicht nicht. */
class BillboardOrientationTest {

    @Test
    void cylindricalNormalStaysHorizontalFromTopDownWhileSphericalTilts() {
        Vec3 tree = new Vec3(2, 1, -3);
        for (Vec3 cam : new Vec3[] {new Vec3(2.1, 40, -3), new Vec3(2, 40, -3), new Vec3(-8, 25, 5)}) {
            var b = BillboardOrientation.orient(BillboardOrientation.Mode.CYLINDRICAL_Y, tree, cam,
                    new Vec3(0, -1, 0));
            assertEquals(0.0, b.normal().y(), 0.0);
            assertEquals(1.0, b.normal().length(), 1e-12);
            assertEquals(Vec3.UNIT_Y, b.up());
        }
        var s = BillboardOrientation.orient(BillboardOrientation.Mode.SPHERICAL, tree, new Vec3(2.1, 40, -3),
                new Vec3(0, -1, 0));
        assertTrue(s.normal().y() > 0.99);
    }

    @Test
    void zBiasAndIdBreakTiesDeterministically() {
        var a = new BillboardOrientation.SortKey(5, 0, 1);
        var b = new BillboardOrientation.SortKey(5, 0, 2);
        var front = new BillboardOrientation.SortKey(5, 0.01, 0);
        var order = Stream.of(front, b, a).sorted(BillboardOrientation.BACK_TO_FRONT).map(k -> k.id()).toList();
        assertEquals(java.util.List.of(1L, 2L, 0L), order);
    }
}
