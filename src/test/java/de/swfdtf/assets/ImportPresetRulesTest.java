package de.swfdtf.assets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests der {@link ImportPresetRules} ({@code #5632}). */
class ImportPresetRulesTest {

    private static final String RULES = """
            # Voreinstellungen
            preset.background.texture.filter = linear
            preset.background.texture.mipmaps = false
            preset.sprite.texture.filter = nearest
            rule assets/bg/** -> preset:background
            rule assets/**/*.png → preset:sprite
            """;

    @TempDir
    Path root;

    @Test
    void globSemantics() {
        ImportPresetRules deep = new ImportPresetRules();
        deep.definePreset(new ImportPreset("p", ImportSettings.EMPTY));
        deep.addRule("**/x.ppm", "p");
        assertEquals(List.of("p"), deep.matchingPresets("x.ppm"));
        assertEquals(List.of("p"), deep.matchingPresets("a/b/x.ppm"));
        assertEquals(List.of(), deep.matchingPresets("a/bx.ppm"));
        ImportPresetRules rules = ImportPresetRules.parse(RULES);
        assertEquals(List.of("background"), rules.matchingPresets("assets/bg/a/b/c.ppm"));
        assertEquals(List.of("background"), rules.matchingPresets("assets/bg/x.ppm"));
        assertEquals(List.of("background", "sprite"), rules.matchingPresets("assets/bg/x.png"));
        assertEquals(List.of("sprite"), rules.matchingPresets("assets/ui/x.png"));
        assertEquals(List.of(), rules.matchingPresets("assets/bgx/x.ppm"));
        assertEquals(List.of(), rules.matchingPresets("other/bg/x.ppm"));
    }

    @Test
    void vmetaValuesOverrideSingleKeysOfThePreset() {
        ImportPresetRules rules = ImportPresetRules.parse(RULES);
        ImportSettings meta = ImportSettings.of(Map.of("texture.filter", "nearest", "custom", "1"));
        ImportSettings effective = rules.effective("assets/bg/sky.ppm", meta);
        assertEquals("nearest", effective.get("texture.filter", ""));
        assertEquals("false", effective.get("texture.mipmaps", ""));
        assertEquals("1", effective.get("custom", ""));
        assertEquals(ImportSettings.EMPTY, rules.effective("misc/x.ppm", ImportSettings.EMPTY));
    }

    @Test
    void invalidInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ImportPresetRules.parse("rule a/** -> preset:nope"));
        assertThrows(IllegalArgumentException.class, () -> ImportPresetRules.parse("bogus"));
        assertThrows(IllegalArgumentException.class, () -> ImportPresetRules.parse("rule a/** => b"));
    }

    /** Akzeptanz: neue Datei unter {@code assets/bg/} erhält automatisch die Hintergrund-Voreinstellung. */
    @Test
    void newFileUnderBackgroundFolderAutomaticallyGetsBackgroundPreset() throws IOException {
        ImportPresetRules rules = ImportPresetRules.parse(RULES);
        Files.createDirectories(root.resolve("assets/bg"));
        Files.createDirectories(root.resolve("assets/other"));
        AssetGuidIndex index = new AssetGuidIndex(root, p -> PpmTextureImporter.ID);
        index.scan();

        Files.write(root.resolve("assets/bg/sky.ppm"), CountingImporter.ppm(2, 2, 1));
        Files.write(root.resolve("assets/other/tree.ppm"), CountingImporter.ppm(2, 2, 2));
        index.scan();

        Path bg = Path.of("assets/bg/sky.ppm");
        Path other = Path.of("assets/other/tree.ppm");
        AssetMeta bgMeta = index.metaOf(index.guidOf(bg).orElseThrow()).orElseThrow();
        AssetMeta otherMeta = index.metaOf(index.guidOf(other).orElseThrow()).orElseThrow();
        ImportSettings bgSettings = rules.effective("assets/bg/sky.ppm", bgMeta);
        assertEquals("linear", bgSettings.get("texture.filter", ""));
        assertEquals("false", bgSettings.get("texture.mipmaps", ""));
        assertTrue(rules.effective("assets/other/tree.ppm", otherMeta).asMap().isEmpty());

        // Die Voreinstellung fließt bis in den Einstellungs-Hash des Importlaufs.
        AssetGuid guid = index.guidOf(bg).orElseThrow();
        SourceAsset source = new SourceAsset(guid, "assets/bg/sky.ppm", PpmTextureImporter.ID, bgSettings,
                CountingImporter.ppm(2, 2, 1));
        try (ImportDatabase db = ImportDatabase.open(root)) {
            AssetImportPipeline pipeline = new AssetImportPipeline(db, new AssetDependencyGraph(), g -> source);
            pipeline.registerImporter(new PpmTextureImporter());
            pipeline.importAll(List.of(guid));
            assertEquals(bgSettings.hash(), db.get(guid).orElseThrow().settingsHash());
        }
    }
}
