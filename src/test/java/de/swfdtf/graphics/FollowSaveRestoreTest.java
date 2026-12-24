package de.swfdtf.graphics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.swfdtf.core.EngineLogger;
import de.swfdtf.state.SaveValueCodec;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that a running {@code follow} movement (vJava statement) survives quickSave/quickLoad and
 * that saves written before follow state was persisted still load without follow movement.
 */
class FollowSaveRestoreTest {

    private static final String FOLLOW_KEY = "follows";

    private static SceneController stageWithFollowingDwarf() {
        SceneController sc = new SceneController(new SceneGraph(), null, new EngineLogger(), null, false);
        sc.spawnSprite("player", "assets/images/player.png", 500.0f, 200.0f).setSize(40.0f, 40.0f);
        sc.spawnSprite("dwarf", "assets/images/dwarf.png", 100.0f, 200.0f).setSize(40.0f, 40.0f);
        sc.getMotionController().startFollow("dwarf", "player", 200.0f, 50.0f, 90.0f);
        return sc;
    }

    private static void removeKeyRecursively(JsonElement element, String key) {
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            object.remove(key);
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                removeKeyRecursively(entry.getValue(), key);
            }
        } else if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(item -> removeKeyRecursively(item, key));
        }
    }

    @Test
    void runningFollowKeepsMovingAfterSnapshotAndRestore() {
        SceneController original = stageWithFollowingDwarf();
        original.getMotionController().update(0.1, ObjectMotionController.MotionInput.NONE);
        float dwarfXBeforeSave = original.getActiveSprite("dwarf").getTransform().getXpos();
        assertTrue(dwarfXBeforeSave > 100.0f, "Dwarf must already be following before the save");

        JsonElement encoded = SaveValueCodec.encode(original.snapshotState());
        Object decoded = SaveValueCodec.decode(encoded, null);
        SceneController restored = new SceneController(new SceneGraph(), null, new EngineLogger(), null, false);
        restored.restoreState((SceneController.StageSnapshot) decoded);

        float dwarfXAfterLoad = restored.getActiveSprite("dwarf").getTransform().getXpos();
        restored.getMotionController().update(0.1, ObjectMotionController.MotionInput.NONE);
        float dwarfXAfterFurtherUpdate = restored.getActiveSprite("dwarf").getTransform().getXpos();

        assertTrue(dwarfXAfterFurtherUpdate > dwarfXAfterLoad,
                "Restored follower must keep moving toward the target, was " + dwarfXAfterLoad
                        + " -> " + dwarfXAfterFurtherUpdate);
    }

    @Test
    void saveWithoutFollowDataStillLoadsAndDoesNotFollow() {
        JsonElement encoded = SaveValueCodec.encode(stageWithFollowingDwarf().snapshotState());
        removeKeyRecursively(encoded, FOLLOW_KEY);
        Object decoded = SaveValueCodec.decode(encoded, null);

        SceneController legacy = new SceneController(new SceneGraph(), null, new EngineLogger(), null, false);
        legacy.restoreState((SceneController.StageSnapshot) decoded);
        legacy.getMotionController().update(0.1, ObjectMotionController.MotionInput.NONE);

        assertEquals(100.0f, legacy.getActiveSprite("dwarf").getTransform().getXpos(), 0.01f);
    }
}
