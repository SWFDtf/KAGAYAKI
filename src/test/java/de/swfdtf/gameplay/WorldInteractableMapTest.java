package de.swfdtf.gameplay;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.state.StateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link WorldInteractableMap} ({@code #3053}): eindeutige Persistenz für Truhen, Hebel,
 * Minibosse und Kachel-Trigger je Map-ID und Koordinate über Map-Wechsel und Save/Load hinweg.
 */
class WorldInteractableMapTest {

    @Test
    void openedChestsStayEmptyAcrossMapSwitchesAndSaveLoad(@TempDir Path dir) throws IOException {
        StateStore state = new SimpleStateStore();
        WorldInteractableMap world = registerSampleWorld(state);

        world.enterMap("dungeon");
        assertEquals("dungeon", world.activeMap());
        assertFalse(world.isChestOpened("dungeon", 16, 4));

        // Truhe öffnen
        WorldInteractableMap.TriggerResult firstOpen = world.interact("dungeon", 16, 4);
        assertTrue(firstOpen.triggered());
        assertFalse(firstOpen.alreadyConsumed());
        assertEquals(WorldInteractableMap.InteractableKind.CHEST, firstOpen.kind());
        assertEquals("gold_key", firstOpen.rewardId());
        assertTrue(world.isChestOpened("dungeon", 16, 4));

        // Hebel umlegen und Miniboss besiegen
        WorldInteractableMap.TriggerResult leverOn = world.interact("dungeon", 6, 13);
        assertTrue(leverOn.triggered());
        assertTrue(leverOn.activeState());
        assertTrue(world.isLeverActive("dungeon", 6, 13));

        WorldInteractableMap.TriggerResult boss = world.interact("dungeon", 16, 13);
        assertTrue(boss.triggered());
        assertTrue(world.isMinibossDefeated("dungeon", 16, 13));

        // Gleiche Koordinate (16, 4) auf anderer Karte "village" bleibt unberührt
        world.enterMap("village");
        assertFalse(world.isChestOpened("village", 16, 4), "Andere Map-ID darf nicht kollidieren");

        // Zurück in den Dungeon nach Map-Wechsel: Truhe bleibt leer
        world.enterMap("dungeon");
        assertTrue(world.isChestOpened("dungeon", 16, 4));
        WorldInteractableMap.TriggerResult secondOpen = world.interact("dungeon", 16, 4);
        assertFalse(secondOpen.triggered());
        assertTrue(secondOpen.alreadyConsumed());

        // Save/Load über echten SaveManager (.ksav)
        SaveManager saves = new SaveManager(dir.resolve("saves"));
        SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata(
                "slot_1", "Dungeon", Instant.EPOCH, "dungeon_idle", "", 12.0, "1.0.0", 0, 0, new byte[0]);
        saves.saveSlot("slot_1", new SaveSlotData(meta, state.snapshotMap(), null, List.of()));

        SaveSlotData loaded = saves.loadSlot("slot_1");
        StateStore restoredState = new SimpleStateStore();
        restoredState.restoreMap(loaded.variables());
        WorldInteractableMap restoredWorld = registerSampleWorld(restoredState);

        assertEquals("dungeon", restoredWorld.activeMap());
        assertTrue(restoredWorld.isChestOpened("dungeon", 16, 4), "Truhe muss nach Save/Load geleert bleiben");
        assertTrue(restoredWorld.isLeverActive("dungeon", 6, 13), "Hebelstellung muss nach Save/Load erhalten bleiben");
        assertTrue(restoredWorld.isMinibossDefeated("dungeon", 16, 13), "Besiegter Miniboss bleibt besiegt");
        assertFalse(restoredWorld.isChestOpened("village", 16, 4), "Dorf-Truhe an gleicher Koordinate bleibt zu");

        WorldInteractableMap.TriggerResult afterReload = restoredWorld.interact("dungeon", 16, 4);
        assertFalse(afterReload.triggered());
        assertTrue(afterReload.alreadyConsumed());
    }

    @Test
    void leverTogglesAndRepeatableTileTriggersFireMultipleTimes() {
        StateStore state = new SimpleStateStore();
        WorldInteractableMap world = new WorldInteractableMap(state);
        world.registerLever("cave", 2, 3, "bridge");
        world.registerTileTrigger("cave", 5, 5, "pressure_plate", false);
        world.registerTileTrigger("cave", 6, 5, "cutscene_once", true);

        assertTrue(world.interact("cave", 2, 3).activeState());
        assertFalse(world.interact("cave", 2, 3).activeState());
        assertFalse(world.isLeverActive("cave", 2, 3));

        assertTrue(world.interact("cave", 5, 5).triggered());
        assertTrue(world.interact("cave", 5, 5).triggered());

        assertTrue(world.interact("cave", 6, 5).triggered());
        WorldInteractableMap.TriggerResult secondOnce = world.interact("cave", 6, 5);
        assertFalse(secondOnce.triggered());
        assertTrue(secondOnce.alreadyConsumed());

        assertThrows(IllegalArgumentException.class, () -> world.registerChest("cave", 2, 3, "dup"));
    }

    private static WorldInteractableMap registerSampleWorld(StateStore state) {
        WorldInteractableMap world = new WorldInteractableMap(state);
        world.registerChest("dungeon", 16, 4, "gold_key");
        world.registerChest("village", 16, 4, "herb");
        world.registerLever("dungeon", 6, 13, "gate");
        world.registerMiniboss("dungeon", 16, 13, "frost_warden");
        return world;
    }
}
