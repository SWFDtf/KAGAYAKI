package de.swfdtf.narrative;

import de.swfdtf.narrative.BlockingSolver.Facing;
import de.swfdtf.narrative.BlockingSolver.Placement;
import de.swfdtf.narrative.BlockingSolver.Slot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4239}: Slot-Wechsel zweier Charaktere aktualisiert Z-Order und Spiegelung ohne
 * Überlappungsfehler.
 */
class BlockingSolverTest {

    private static final CharacterId SNOW = CharacterId.of("snow");
    private static final CharacterId QUEEN = CharacterId.of("queen");

    @Test
    void swappingSlotsUpdatesZOrderAndMirroring() {
        BlockingSolver stage = new BlockingSolver();
        stage.place(SNOW, Slot.of("left_far"), Facing.RIGHT, 0.2f);
        stage.place(QUEEN, Slot.of("right_near"), Facing.RIGHT, 0.2f);
        Placement snow = find(stage, SNOW);
        Placement queen = find(stage, QUEEN);
        assertFalse(snow.mirrored());
        assertTrue(queen.mirrored());
        assertTrue(queen.zOrder() > snow.zOrder());

        stage.move(SNOW, Slot.RIGHT_NEAR);

        snow = find(stage, SNOW);
        queen = find(stage, QUEEN);
        assertEquals(Slot.RIGHT_NEAR, snow.slot());
        assertEquals(Slot.LEFT_FAR, queen.slot());
        assertTrue(snow.mirrored());
        assertFalse(queen.mirrored());
        assertTrue(snow.zOrder() > queen.zOrder());
        assertEquals(List.of(QUEEN, SNOW), stage.solve().stream().map(Placement::id).toList(), "hinten zuerst");
        assertNoOverlap(stage.solve());
    }

    @Test
    void sixCharactersNeverOverlapAfterRandomMoves() {
        for (float width : new float[] {0.1f, 0.16f, 0.3f}) {
            BlockingSolver stage = new BlockingSolver();
            for (int i = 0; i < BlockingSolver.MAX_CHARACTERS; i++) {
                stage.place(CharacterId.of("c" + i), Slot.values()[i], Facing.LEFT, width);
            }
            assertThrows(IllegalArgumentException.class,
                    () -> stage.place(SNOW, Slot.RIGHT_FAR, Facing.LEFT, width));
            Random random = new Random(42);
            for (int step = 0; step < 200; step++) {
                stage.move(CharacterId.of("c" + random.nextInt(6)), Slot.values()[random.nextInt(7)]);
                List<Placement> solved = stage.solve();
                assertEquals(6, solved.stream().map(Placement::slot).distinct().count());
                assertEquals(6, solved.stream().map(Placement::zOrder).distinct().count());
                assertNoOverlap(solved);
                for (Placement p : solved) {
                    if (p.slot() != Slot.CENTER) {
                        assertEquals(p.slot().compareTo(Slot.CENTER) < 0, p.mirrored(), "Blick zur Mitte");
                    }
                }
            }
        }
    }

    private static Placement find(BlockingSolver stage, CharacterId id) {
        return stage.solve().stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow();
    }

    private static void assertNoOverlap(List<Placement> placements) {
        List<Placement> row = new ArrayList<>(placements);
        row.sort(Comparator.comparingDouble(Placement::x));
        for (int i = 0; i < row.size(); i++) {
            Placement p = row.get(i);
            assertTrue(p.x() - p.width() / 2f >= -1e-5f && p.x() + p.width() / 2f <= 1f + 1e-5f, "außerhalb: " + p);
            if (i > 0) {
                Placement q = row.get(i - 1);
                assertTrue(p.x() - q.x() >= (p.width() + q.width()) / 2f - 1e-5f, "Überlappung: " + q + " / " + p);
                assertTrue(q.slot().compareTo(p.slot()) < 0, "Slot-Reihenfolge verletzt");
            }
        }
    }
}
