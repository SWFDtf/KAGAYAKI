package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die ATB-Zeitleiste und Haste-Neuberechnung ({@code #4039}). */
class AtbTimelineTest {

    private static AtbTimeline timeline() {
        AtbTimeline t = new AtbTimeline();
        t.add("C", 25.0);
        t.add("B", 20.0);
        t.add("A", 12.0);
        t.add("X", 10.0);
        t.add("D", 8.0);
        return t;
    }

    private static int indexOfFirst(List<AtbTimeline.Turn> turns, String actorId) {
        for (int i = 0; i < turns.size(); i++) {
            if (turns.get(i).actorId().equals(actorId)) {
                return i;
            }
        }
        return -1;
    }

    private static List<String> ids(List<AtbTimeline.Turn> turns) {
        return turns.stream().map(AtbTimeline.Turn::actorId).toList();
    }

    @Test
    void hasteRecalculatesPreviewImmediatelyAndPullsTargetForward() {
        AtbTimeline t = timeline();
        List<AtbTimeline.Turn> before = t.preview(8);
        int xBefore = indexOfFirst(before, "X");
        assertEquals(100.0, before.get(xBefore).time(), 1e-9);

        t.setModifier("X", AtbTimeline.TimeModifier.HASTE);

        List<AtbTimeline.Turn> after = t.preview(8);
        assertEquals(List.of("C", "B", "X", "C", "A"), ids(after.subList(0, 5)));
        assertEquals(2, indexOfFirst(after, "X"));
        assertEquals(1000.0 / 15.0, after.get(2).time(), 1e-9);
        assertTrue(xBefore > 2);
    }

    @Test
    void nextTurnFollowsRecalculatedOrder() {
        AtbTimeline t = timeline();
        t.setModifier("X", AtbTimeline.TimeModifier.HASTE);

        assertEquals("C", t.next().actorId());
        assertEquals("B", t.next().actorId());
        AtbTimeline.Turn x = t.next();
        assertEquals("X", x.actorId());
        assertEquals(1000.0 / 15.0, x.time(), 1e-9);
    }

    @Test
    void previewDoesNotMutateState() {
        AtbTimeline t = timeline();
        assertEquals(t.preview(8), t.preview(8));
        assertEquals(0.0, t.time());
    }

    @Test
    void slowDelaysTheTargetTurn() {
        AtbTimeline t = timeline();
        t.setModifier("C", AtbTimeline.TimeModifier.SLOW);

        List<AtbTimeline.Turn> after = t.preview(5);
        assertEquals(List.of("B", "C", "A", "B", "X"), ids(after));
        assertEquals(1000.0 / 12.5, after.get(1).time(), 1e-9);
    }
}
