package de.swfdtf.tools;

import de.swfdtf.assets.AssetDependencyGraph;
import de.swfdtf.assets.AssetGuid;
import de.swfdtf.assets.AssetImportPipeline;
import de.swfdtf.assets.AssetImporter;
import de.swfdtf.assets.ImportContext;
import de.swfdtf.assets.ImportDatabase;
import de.swfdtf.assets.ImportSettings;
import de.swfdtf.assets.SourceAsset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Timeout(60)
class AssetTagStoreTest {

    private static final List<String> DECOYS = List.of("assets/bg/night_x.jpg", "assets/bg/day_1.png",
            "assets/bg/sub/night_1.png", "assets/bgx/night_2.png", "assets/bg/midnight_3.png");

    @TempDir
    Path dir;

    private static final class CopyImporter implements AssetImporter {
        @Override
        public String id() {
            return "test.copy";
        }

        @Override
        public int version() {
            return 1;
        }

        @Override
        public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
            context.writeArtifact("data", source);
        }
    }

    /** Importiert alle Pfade in gemischter Reihenfolge über die echte Pipeline. */
    private byte[] importProject(Path project, List<String> paths, long shuffle) throws IOException {
        Files.createDirectories(project);
        AssetTagStore store = AssetTagStore.open(project);
        store.addRule(AssetTagStore.Rule.parse("assets/bg/night_*.png -> time:night"));
        List<String> order = new ArrayList<>(paths);
        Collections.shuffle(order, new Random(shuffle));
        Map<AssetGuid, SourceAsset> sources = new LinkedHashMap<>();
        for (String path : order) {
            AssetGuid guid = AssetGuid.newGuid();
            sources.put(guid, new SourceAsset(guid, path, "test.copy", ImportSettings.EMPTY,
                    path.getBytes(StandardCharsets.UTF_8)));
        }
        try (ImportDatabase database = ImportDatabase.open(project)) {
            AssetImportPipeline pipeline =
                    new AssetImportPipeline(database, new AssetDependencyGraph(), sources::get);
            pipeline.registerImporter(new CopyImporter());
            store.attach(pipeline);
            assertEquals(paths.size(), pipeline.importAll(sources.keySet()).size());
        }
        return Files.readAllBytes(project.resolve(".kagayaki/asset-tags.json"));
    }

    @Test
    void ruleTagsHundredFilesDeterministicallyDuringImport() throws IOException {
        List<String> paths = new ArrayList<>(DECOYS);
        for (int i = 0; i < 100; i++) {
            paths.add(String.format("assets/bg/night_%03d.png", i));
        }
        byte[] first = importProject(dir.resolve("a"), paths, 1);
        byte[] second = importProject(dir.resolve("b"), paths, 2);
        assertArrayEquals(first, second, "deterministisch trotz anderer Reihenfolge und GUIDs");

        AssetTagStore reopened = AssetTagStore.open(dir.resolve("a"));
        List<String> tagged = reopened.find("time", "night");
        assertEquals(100, tagged.size());
        assertEquals(paths.subList(DECOYS.size(), paths.size()), tagged);
        DECOYS.forEach(decoy -> assertEquals(Map.of(), reopened.tags(decoy), decoy));
    }

    @Test
    void manualBatchTagsOverrideRulesAndPersist() throws IOException {
        AssetTagStore store = AssetTagStore.open(dir);
        store.addRule(AssetTagStore.Rule.parse("assets/**/*.png -> mood:calm"));
        store.addRule(AssetTagStore.Rule.parse("assets/ch/akira?.png -> char:akira"));
        assertEquals(2, store.onImport(List.of("assets/a.png", "assets/ch/akira1.png", "assets/a.ogg")));
        store.assign(List.of("assets/a.png", "assets/a.ogg"), "mood", "dark");
        assertEquals(Map.of("mood", "dark"), store.tags("assets/a.ogg"));
        assertEquals(Map.of("mood", "dark"), store.tags("assets/a.png"));

        AssetTagStore reopened = AssetTagStore.open(dir);
        assertEquals(store.rules(), reopened.rules());
        assertEquals(Map.of("mood", "calm", "char", "akira"), reopened.tags("assets/ch/akira1.png"));
        reopened.onImport(List.of("assets/a.png"));
        assertEquals(Map.of("mood", "dark"), reopened.tags("assets/a.png"), "manuell schlägt Regel");
        reopened.remove(List.of("assets/a.png", "assets/a.ogg"), "mood");
        assertEquals(Map.of(), AssetTagStore.open(dir).tags("assets/a.png"));

        assertThrows(IllegalArgumentException.class, () -> AssetTagStore.Rule.parse("../*.png -> a:b"));
        assertThrows(IllegalArgumentException.class, () -> AssetTagStore.Rule.parse("/etc/* -> a:b"));
        assertThrows(IllegalArgumentException.class, () -> AssetTagStore.Rule.parse("ohne Pfeil"));
        assertThrows(IllegalArgumentException.class, () -> reopened.assign(List.of("../x"), "a", "b"));
        Files.writeString(dir.resolve(AssetTagStore.RELATIVE_PATH), "[1]");
        assertThrows(IOException.class, () -> AssetTagStore.open(dir));
    }
}
