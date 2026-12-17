package de.swfdtf.liveops;

import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.core.VirtualFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ModOverlayTest {

    private static final String BG = "assets/bg.png";

    @TempDir
    Path tmp;

    @Test
    void modReplacesBackgroundAndDisablingRestoresTheOriginal() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game/assets")).getParent();
        Files.writeString(game.resolve(BG), "original");
        Path mods = tmp.resolve("mods");
        ModTestSupport.mod(mods, "night", "", Map.of(BG, "night"));
        VirtualFileSystem vfs = new VirtualFileSystem()
                .mount(VirtualFileSystem.RES, new DirectoryVfsSource(game, false));
        ModOverlay overlay = new ModOverlay(vfs, VirtualFileSystem.RES);
        ModLibrary library = new ModLibrary(mods);

        overlay.apply(library.loadOrder());
        assertArrayEquals("night".getBytes(), vfs.read("res://" + BG));
        assertEquals(mods.resolve("night/" + BG).toAbsolutePath(),
                overlay.pathOverlay(game).apply(game.resolve(BG).toAbsolutePath()));

        library.setEnabled("night", false);
        overlay.apply(library.loadOrder());
        assertArrayEquals("original".getBytes(), vfs.read("res://" + BG));
        assertEquals(game.resolve(BG).toAbsolutePath(),
                overlay.pathOverlay(game).apply(game.resolve(BG).toAbsolutePath()));
        assertEquals("original", Files.readString(game.resolve(BG)));
        assertEquals(List.of(), library.loadOrder());
    }
}
