package de.swfdtf.graphics.stage3d.render;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectStage3DAssetsTest {

    @Test
    @DisplayName("Geaenderte, neue und geloeschte Dateien werden genau einmal gemeldet")
    void reportsChanges(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("assets/models"));
        Path model = Files.writeString(dir.resolve("assets/models/a.glb"), "eins");
        ProjectStage3DAssets assets = new ProjectStage3DAssets(dir, null);
        assets.bytes("a.glb");
        assertThrows(IOException.class, () -> assets.bytes("fehlt.glb"));
        assertFalse(assets.changed());

        Files.writeString(model, "laenger als vorher");
        assertTrue(assets.changed());
        assertFalse(assets.changed());

        assertThrows(IOException.class, () -> assets.bytes("fehlt.glb"));
        Files.writeString(dir.resolve("fehlt.glb"), "jetzt da");
        assertTrue(assets.changed());

        assets.bytes("a.glb");
        Files.delete(model);
        assertTrue(assets.changed());
    }
}
