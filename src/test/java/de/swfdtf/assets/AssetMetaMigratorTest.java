package de.swfdtf.assets;

import de.swfdtf.assets.AssetMetaMigrator.MigrationResult;
import de.swfdtf.assets.AssetMetaMigrator.ProjectReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AssetMetaMigrator} ({@code #5698}). */
class AssetMetaMigratorTest {

    @TempDir
    Path project;

    /** Akzeptanz: Ein Projekt mit {@code .vmeta} v1 öffnet nach der Migration ohne Warnungen. */
    @Test
    void projectWithV1SidecarsMigratesAndReopensWithoutWarnings() throws IOException {
        AssetGuid guid = AssetGuid.newGuid();
        Path assetDir = project.resolve("assets/bg");
        Files.createDirectories(assetDir);
        Path sidecar = assetDir.resolve("park.png.vmeta");
        String v1Text = """
                # KAGAYAKI asset meta v1
                guid=%s
                importer=kagayaki.texture.netpbm
                setting.compress=bc7
                """.formatted(guid);
        Files.writeString(sidecar, v1Text, StandardCharsets.UTF_8);

        AssetMetaMigrator migrator = new AssetMetaMigrator(Map.of("compress", "texture.compression"));
        ProjectReport first = migrator.migrateProject(project);
        assertEquals(1, first.migratedFiles().size());
        assertTrue(first.currentFiles().isEmpty());
        assertTrue(first.warnings().isEmpty());
        assertTrue(first.changes().stream().anyMatch(c -> c.contains("schema 1 -> 2")));
        assertTrue(first.changes().stream()
                .anyMatch(c -> c.contains("setting.compress -> setting.texture.compression")));

        String migratedContent = Files.readString(sidecar, StandardCharsets.UTF_8);
        assertEquals(2, AssetMetaMigrator.detectVersion(migratedContent));
        AssetMeta reloaded = AssetMeta.read(sidecar);
        assertEquals(guid, reloaded.guid());
        assertEquals("kagayaki.texture.netpbm", reloaded.importerId());
        assertEquals("bc7", reloaded.settings().get("texture.compression", ""));

        // Zweites Öffnen: keine erneute Migration, keine Warnungen.
        ProjectReport second = migrator.migrateProject(project);
        assertTrue(second.migratedFiles().isEmpty());
        assertEquals(1, second.currentFiles().size());
        assertTrue(second.warnings().isEmpty());

        MigrationResult noop = migrator.migrateText(migratedContent);
        assertFalse(noop.migrated());
        assertTrue(noop.warnings().isEmpty());
    }
}
