package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4051}: Unlock überlebt das Löschen eines Save-Slots in der separaten Profil-Datei. */
class AchievementProfileTest {

    private static SaveSlotData slot(String slotId) {
        return new SaveSlotData(
                new SaveSlotData.SaveMetadata(null, slotId, Instant.parse("2026-12-02T10:00:00Z"),
                        "dialog", "Preview", 1.0, "1.0.0", 0, 0, null),
                new LinkedHashMap<>(Map.of("chapter", 1)),
                new SaveSlotData.SavedScriptPosition("dialog", 0, List.of(), "WAITING_DIALOGUE",
                        "x", "X", "Preview", false, List.of(), null, null),
                List.of());
    }

    private static AchievementManager manager(Path profileFile, Path savesDir, List<String> toasts)
            throws Exception {
        PersistentAccess persistent = PersistentState.load(savesDir);
        AchievementManager manager = new AchievementManager(persistent);
        manager.register(new AchievementManager.AchievementDef("first_steps", "First Steps", "", "", false));
        manager.attachProfile(AchievementProfileStore.open(profileFile));
        manager.setOnUnlockListener(t -> toasts.add(t.achievement().id()));
        return manager;
    }

    /** #4051: Unlock bleibt nach Löschen eines Slots (und des ganzen Save-Ordners) bestehen, ohne Doppel-Auslösung. */
    @Test
    void unlockSurvivesSaveSlotDeletionInSeparateProfileFileAndNeverFiresTwice(@TempDir Path root)
            throws Exception {
        Path saves = root.resolve("saves");
        Path profileFile = root.resolve("profile").resolve("achievements.json");
        SaveManager saveManager = new SaveManager(saves);
        saveManager.saveSlot("slot_1", "Eins", slot("slot_1"));
        saveManager.saveSlot("slot_2", "Zwei", slot("slot_2"));
        List<String> toasts = new ArrayList<>();
        AchievementManager first = manager(profileFile, saves, toasts);

        assertTrue(first.unlock("first_steps"));
        assertFalse(first.unlock("first_steps"));
        assertEquals(List.of("first_steps"), toasts);
        Instant unlockedAt = first.unlockTime("first_steps").orElseThrow();
        assertTrue(Files.isRegularFile(profileFile));
        assertFalse(profileFile.startsWith(saves));

        assertTrue(saveManager.deleteSlot("slot_1"));
        assertFalse(saveManager.slotExists("slot_1"));
        assertTrue(saveManager.slotExists("slot_2"));

        // Neue Sitzung, nur die Profil-Datei: Unlock ist da, Zeitstempel unverändert, kein erneuter Toast.
        List<String> secondToasts = new ArrayList<>();
        AchievementManager second = manager(profileFile, saves, secondToasts);
        assertTrue(second.isUnlocked("first_steps"));
        assertFalse(second.unlock("first_steps"));
        assertTrue(secondToasts.isEmpty());
        assertEquals(unlockedAt.toEpochMilli(), second.unlockTime("first_steps").orElseThrow().toEpochMilli());
        assertEquals(1, second.getUnlockedCount());

        // Selbst ohne jeglichen Save-Ordner (persistent.dat weg) bleibt das Achievement allein über das Profil.
        try (var files = Files.walk(saves)) {
            for (Path p : files.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
        AchievementManager third = manager(profileFile, saves, new ArrayList<>());
        assertTrue(third.isUnlocked("first_steps"));
        assertFalse(third.unlock("first_steps"));
    }

    /** Zähler-Achievements: Fortschritt wird inkrementell persistiert, Unlock beim Erreichen des Ziels. */
    @Test
    void incrementalCounterPersistsProgressAndUnlocksAtTarget(@TempDir Path root) throws Exception {
        Path profileFile = root.resolve("profile.json");
        List<String> toasts = new ArrayList<>();
        AchievementManager a = manager(profileFile, root.resolve("saves"), toasts);
        a.registerCounter("collector", 10);
        assertEquals(4, a.addProgress("collector", 4));
        assertFalse(a.isUnlocked("collector"));

        AchievementManager b = manager(profileFile, root.resolve("saves"), toasts);
        b.registerCounter("collector", 10);
        assertEquals(4, b.getProgress("collector"));
        assertEquals(10, b.addProgress("collector", 100));
        assertTrue(b.isUnlocked("collector"));
        assertEquals(List.of("collector"), toasts);
        assertEquals(10, b.addProgress("collector", 1));
        assertEquals(List.of("collector"), toasts);
        assertThrows(IllegalArgumentException.class, () -> b.addProgress("unknown", 1));
    }

    /** Sofortige Trigger-Bedingungen schalten beim Auswerten frei, genau einmal. */
    @Test
    void instantTriggerUnlocksOnceWhenConditionHolds(@TempDir Path root) throws Exception {
        List<String> toasts = new ArrayList<>();
        AchievementManager a = manager(root.resolve("profile.json"), root.resolve("saves"), toasts);
        int[] gold = {0};
        a.registerTrigger("rich", () -> gold[0] >= 100);
        assertEquals(0, a.evaluateTriggers());
        gold[0] = 150;
        assertEquals(1, a.evaluateTriggers());
        assertEquals(0, a.evaluateTriggers());
        assertEquals(List.of("rich"), toasts);
        assertTrue(a.unlockTime("rich").isPresent());
    }
}
