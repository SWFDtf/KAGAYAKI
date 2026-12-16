package de.swfdtf.gameplay;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #3029}: Annahme, Teilziel-Fortschritt, Save/Load und Belohnungsgutschrift. */
class RpgQuestTrackerTest {

    private static final RpgQuestTracker.Quest WOLVES = new RpgQuestTracker.Quest("wolves", List.of(
            new RpgQuestTracker.Stage(List.of(new RpgQuestTracker.Objective("kill", 3),
                    new RpgQuestTracker.Objective("pelt", 2)), "wolves_stage2"),
            new RpgQuestTracker.Stage(List.of(new RpgQuestTracker.Objective("report", 1)), "wolves_done")),
            Map.of("gold", 50L, "xp", 120L), "wolves_failed");

    @Test
    void acceptProgressSaveLoadAndReward(@TempDir Path dir) throws Exception {
        SimpleStateStore state = new SimpleStateStore();
        List<String> labels = new ArrayList<>();
        RpgQuestTracker tracker = tracker(state, labels);

        assertFalse(tracker.progress("wolves", "kill", 1), "ohne Annahme kein Fortschritt");
        assertTrue(tracker.accept("wolves"));
        assertFalse(tracker.accept("wolves"));
        assertTrue(tracker.progress("wolves", "kill", 2));
        assertTrue(tracker.progress("wolves", "pelt", 9));
        assertEquals(2, tracker.count("wolves", 0, "pelt"));
        assertEquals(0, tracker.stage("wolves"));

        SaveManager saves = new SaveManager(dir);
        saves.saveSlot("slot_1", snapshot(state));
        SimpleStateStore loaded = new SimpleStateStore();
        loaded.restoreMap(new SaveManager(dir).loadSlot("slot_1").variables());
        RpgQuestTracker restored = tracker(loaded, labels);

        assertEquals(RpgQuestTracker.Status.ACTIVE, restored.status("wolves"));
        assertEquals(List.of("wolves"), restored.questIds(RpgQuestTracker.Status.ACTIVE));
        assertEquals(2, restored.count("wolves", 0, "kill"));
        assertEquals(0, restored.balance("gold"));
        restored.progress("wolves", "kill", 1);
        assertEquals(1, restored.stage("wolves"));
        assertEquals(List.of("wolves_stage2"), labels);
        restored.progress("wolves", "report", 1);
        assertEquals(RpgQuestTracker.Status.COMPLETED, restored.status("wolves"));
        assertEquals(50, restored.balance("gold"));
        assertEquals(120, restored.balance("xp"));
        assertEquals(List.of("wolves_stage2", "wolves_done"), labels);
        assertFalse(restored.progress("wolves", "report", 1));
        assertEquals(50, restored.balance("gold"), "keine Doppelauszahlung");

        saves.saveSlot("slot_2", snapshot(loaded));
        SimpleStateStore again = new SimpleStateStore();
        again.restoreMap(saves.loadSlot("slot_2").variables());
        assertEquals(50, tracker(again, labels).balance("gold"));
    }

    @Test
    void failedQuestPaysNothing() {
        List<String> labels = new ArrayList<>();
        RpgQuestTracker tracker = tracker(new SimpleStateStore(), labels);
        tracker.accept("wolves");
        assertTrue(tracker.fail("wolves"));
        assertEquals(List.of("wolves"), tracker.questIds(RpgQuestTracker.Status.FAILED));
        assertFalse(tracker.progress("wolves", "kill", 3));
        assertEquals(0, tracker.balance("gold"));
        assertEquals(List.of("wolves_failed"), labels);
    }

    private static RpgQuestTracker tracker(SimpleStateStore state, List<String> labels) {
        RpgQuestTracker tracker = new RpgQuestTracker(state, labels::add);
        tracker.register(WOLVES);
        return tracker;
    }

    private static SaveSlotData snapshot(SimpleStateStore state) {
        return new SaveSlotData(
                new SaveSlotData.SaveMetadata("slot", null, Instant.parse("2026-12-16T10:00:00Z"), "town", "",
                        1.0, "1.0.0", 0, 0, null),
                state.snapshotMap(),
                new SaveSlotData.SavedScriptPosition("town", 0, List.of(), "WAITING_DIALOGUE", null, null, "",
                        false, List.of(), null, null),
                List.of());
    }
}
