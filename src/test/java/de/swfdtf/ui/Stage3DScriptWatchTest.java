package de.swfdtf.ui;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Stage3DScriptWatchTest {

    @Test
    @DisplayName("Nur Dateien mit 3D-Definitionen loesen ein Neuladen aus, auch wenn die Definition verschwindet")
    void watchesDeclarationsOnly(@TempDir Path dir) throws IOException {
        Path objects = Files.writeString(dir.resolve("obj.vjava"), "object3d a:\n    box 1 1 1\n");
        Path story = Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"a\"\n");
        Stage3DScriptWatch watch = new Stage3DScriptWatch(dir);
        assertFalse(watch.poll(1));

        Files.writeString(story, "label start:\n    \"laenger\"\n");
        assertFalse(watch.poll(1));

        Files.writeString(objects, "object3d a:\n    box 2 22 2\n");
        assertFalse(watch.poll(0.1), "noch nicht an der Reihe");
        assertTrue(watch.poll(1));

        Files.writeString(objects, "# leer\n");
        assertTrue(watch.poll(1));

        Files.writeString(dir.resolve("raum.vjava"), "room3d r:\n    floor 1 1\n");
        assertTrue(watch.poll(1));
    }
}
