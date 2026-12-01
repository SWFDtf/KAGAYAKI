package de.swfdtf.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #2840}: Zwei Mods patchen unterschiedliche Schlüssel derselben {@code items.json} ohne
 * Konflikt, und beide Änderungen sind aktiv.
 */
class ModJsonPatchEngineTest {

    private static final String ITEMS = """
            { "sword":  { "damage": 10, "price": 100 },
              "potion": { "heal": 20, "price": 15 },
              "tags":   ["weapon", "consumable"] }
            """;

    @TempDir
    Path work;

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    @Test
    void twoModsPatchDifferentKeysOfSameItemsJsonWithoutConflictAndBothChangesAreActive() throws Exception {
        Path mods = work.resolve("mods");
        Files.createDirectories(mods.resolve("alpha-blades/data"));
        Files.createDirectories(mods.resolve("beta-alchemy/data"));
        Files.writeString(mods.resolve("alpha-blades/data/items.vpatch.json"), """
                { "target": "data/items.json",
                  "patch": [
                    { "op": "test",    "path": "/sword/damage", "value": 10 },
                    { "op": "replace", "path": "/sword/damage", "value": 25 },
                    { "op": "add",     "path": "/sword/enchant", "value": "fire" },
                    { "op": "add",     "path": "/tags/-", "value": "blade" } ] }
                """);
        Files.writeString(mods.resolve("beta-alchemy/data/items.vpatch.json"), """
                { "target": "data/items.json",
                  "merge": { "potion": { "heal": 45, "stack": 10 }, "elixir": { "heal": 100 } } }
                """);
        Files.writeString(mods.resolve("beta-alchemy/data/ui.vpatch.json"), """
                { "target": "ui/styles.json", "merge": { "button": { "color": "#fff" } } }
                """);

        List<ModJsonPatchEngine.ModPatch> patches = ModJsonPatchEngine.loadModPatches(mods);
        assertEquals(3, patches.size());
        JsonElement base = json(ITEMS);
        ModJsonPatchEngine.Result result = ModJsonPatchEngine.apply(base, "data/items.json", patches);

        assertEquals(List.of(), result.conflicts(), "unterschiedliche Schlüssel → kein Konflikt");
        assertEquals(List.of(), result.failures());
        assertEquals(List.of("alpha-blades", "beta-alchemy"), result.appliedMods());
        assertEquals(json("""
                { "sword":  { "damage": 25, "price": 100, "enchant": "fire" },
                  "potion": { "heal": 45, "price": 15, "stack": 10 },
                  "tags":   ["weapon", "consumable", "blade"],
                  "elixir": { "heal": 100 } }
                """), result.document(), "beide Mods aktiv, unberührte Schlüssel erhalten");
        assertEquals(json(ITEMS), base, "Basisdatei bleibt unverändert");
    }

    @Test
    void overlappingPathsOfDifferentModsAreReportedAsConflictLastWins() {
        ModJsonPatchEngine.ModPatch a = ModJsonPatchEngine.ModPatch.parse("a",
                "{\"target\":\"items.json\",\"patch\":[{\"op\":\"replace\",\"path\":\"/sword/damage\",\"value\":1}]}");
        ModJsonPatchEngine.ModPatch b = ModJsonPatchEngine.ModPatch.parse("b",
                "{\"target\":\"items.json\",\"merge\":{\"sword\":{\"damage\":2}}}");
        ModJsonPatchEngine.Result result = ModJsonPatchEngine.apply(json(ITEMS), "items.json", List.of(a, b));
        assertEquals(List.of(new ModJsonPatchEngine.Conflict("items.json", "/sword/damage", "a", "b")),
                result.conflicts());
        assertEquals(2, ModJsonPatchEngine.get(result.document(), "/sword/damage").getAsInt());
    }

    @Test
    void rfc6902OperationsAreAtomicAndSupportPointerEscapes() {
        JsonElement doc = json("{\"a/b\":{\"~k\":1},\"list\":[1,2,3],\"x\":{\"y\":5}}");
        JsonElement out = ModJsonPatchEngine.applyJsonPatch(doc, json("""
                [ { "op": "copy", "from": "/a~1b/~0k", "path": "/copied" },
                  { "op": "move", "from": "/x/y", "path": "/moved" },
                  { "op": "add", "path": "/list/1", "value": 9 },
                  { "op": "remove", "path": "/list/0" } ]
                """).getAsJsonArray());
        assertEquals(json("{\"a/b\":{\"~k\":1},\"list\":[9,2,3],\"x\":{},\"copied\":1,\"moved\":5}"), out);

        ModJsonPatchEngine.ModPatch failing = ModJsonPatchEngine.ModPatch.parse("bad", """
                { "target": "items.json", "patch": [
                    { "op": "replace", "path": "/sword/price", "value": 1 },
                    { "op": "test", "path": "/sword/damage", "value": 999 } ] }
                """);
        ModJsonPatchEngine.Result result = ModJsonPatchEngine.apply(json(ITEMS), "items.json", List.of(failing));
        assertEquals(json(ITEMS), result.document(), "fehlgeschlagener Patch ändert nichts");
        assertEquals(1, result.failures().size());
        assertTrue(result.failures().get(0).startsWith("bad: test fehlgeschlagen"));

        assertEquals(json("{\"b\":2}"), ModJsonPatchEngine.applyMergePatch(json("{\"a\":1,\"b\":2}"),
                json("{\"a\":null}")));
        assertThrows(IllegalArgumentException.class, () -> ModJsonPatchEngine.applyJsonPatch(doc,
                json("[{\"op\":\"remove\",\"path\":\"/missing\"}]").getAsJsonArray()));
        assertThrows(IllegalArgumentException.class, () -> ModJsonPatchEngine.ModPatch.parse("x",
                "{\"target\":\"t\"}"));
    }
}
