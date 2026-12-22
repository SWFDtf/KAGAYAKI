package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link PrecacheManifest} ({@code #5466}); der DevTools-Offline-Modus ist ohne Browser nicht prüfbar. */
class PrecacheManifestTest {

    private static void write(Path root, String rel, String content) throws IOException {
        Path file = root.resolve(rel);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    @Test
    void manifestCoversEveryFileGroupedByChapterAndIsDeterministic(@TempDir Path root) throws IOException {
        write(root, "index.html", "<html>");
        write(root, "game.wasm", "wasm");
        write(root, "chapters/ch1/script.vpak", "c1");
        write(root, "chapters/ch1/music.ogg", "m1");
        write(root, "chapters/ch2/script.vpak", "c2");
        PrecacheManifest first = PrecacheManifest.scan(root);
        assertEquals(5, first.entries().size());
        assertEquals(List.of("chapters/ch1/music.ogg", "chapters/ch1/script.vpak"),
                first.group("ch1").stream().map(PrecacheManifest.Entry::url).toList());
        assertEquals(2, first.group(PrecacheManifest.CORE_GROUP).size());
        assertEquals(first.version(), PrecacheManifest.scan(root).version());
        assertEquals(first.toJson(), PrecacheManifest.scan(root).toJson());
    }

    @Test
    void changedContentChangesVersionAndServiceWorkerCacheName(@TempDir Path root) throws IOException {
        write(root, "index.html", "a");
        write(root, "chapters/ch1/script.vpak", "x");
        PrecacheManifest before = PrecacheManifest.scan(root);
        write(root, "chapters/ch1/script.vpak", "y");
        PrecacheManifest after = PrecacheManifest.scan(root);
        assertNotEquals(before.version(), after.version());
        String sw = after.serviceWorkerScript();
        assertTrue(sw.contains("kagayaki-" + after.version()));
        assertTrue(sw.contains("\"chapters/ch1/script.vpak\""));
        assertTrue(sw.contains("caches.delete"));
    }

    @Test
    void writeToCreatesManifestAndWorkerAndExcludesWorkerItself(@TempDir Path root) throws IOException {
        write(root, "index.html", "a");
        PrecacheManifest manifest = PrecacheManifest.scan(root);
        manifest.writeTo(root);
        assertTrue(Files.exists(root.resolve("sw.js")));
        assertTrue(Files.readString(root.resolve("precache-manifest.json")).contains("index.html"));
        assertEquals(manifest.version(), PrecacheManifest.scan(root).version());
    }
}
