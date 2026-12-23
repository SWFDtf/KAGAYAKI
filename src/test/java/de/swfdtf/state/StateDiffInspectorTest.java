package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den Snapshot-Diff-Inspektor ({@code #1199}).
 */
class StateDiffInspectorTest {

    private static Map<String, Object> tick(float posX) {
        return Map.of(
                "hp", 87,
                "pos", Map.of("x", posX, "y", 2.0f),
                "anim", "walk");
    }

    @Test
    void identicalTicksProduceEmptyDiff() {
        assertTrue(StateDiffInspector.diff(tick(1.5f), tick(1.5f)).isEmpty());
    }

    @Test
    void singleChangedFieldProducesExactlyOneEntryWithPath() {
        List<StateDiffInspector.Change> changes = StateDiffInspector.diff(tick(1.5f), tick(1.75f));
        assertEquals(1, changes.size());
        assertEquals("pos.x", changes.get(0).path());
        assertEquals(1.5f, changes.get(0).before());
        assertEquals(1.75f, changes.get(0).after());
    }

    @Test
    void missingKeysAndArrayContentsAreCompared() {
        Map<String, Object> before = Map.of("hp", 1, "cells", new int[] {1, 2, 3});
        Map<String, Object> after = Map.of("hp", 1, "cells", new int[] {1, 2, 3}, "stamina", 100.0f);
        List<StateDiffInspector.Change> changes = StateDiffInspector.diff(before, after);
        assertEquals(1, changes.size());
        assertEquals("stamina", changes.get(0).path());
        assertEquals(1, StateDiffInspector.diff(before, Map.of("hp", 1, "cells", new int[] {1, 2, 4})).size());
    }
}
