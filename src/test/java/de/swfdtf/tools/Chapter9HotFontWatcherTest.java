package de.swfdtf.tools;

import de.swfdtf.graphics.FontAtlas;
import de.swfdtf.graphics.FontManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

/** {@code #2795}: Schriftdateien im laufenden Studio neu laden. */
class Chapter9HotFontWatcherTest {

    private static final Path FONTS = Path.of("src/test/resources/fonts");

    @Test
    void anOverwrittenFontReplacesTheAtlasWithinAQuarterSecond(@TempDir Path project)
            throws IOException, InterruptedException {
        byte[] first;
        byte[] second;
        try (var files = Files.walk(FONTS)) {
            var fonts = files.filter(f -> f.toString().endsWith(".ttf")).sorted().limit(2).toList();
            first = Files.readAllBytes(fonts.get(0));
            second = Files.readAllBytes(fonts.get(1));
        }
        Path font = Files.createDirectories(project.resolve("fonts")).resolve("game.ttf");
        Files.write(font, first);
        try (FontManager manager = new FontManager(project, false)) {
            HotFontWatcher watcher = new HotFontWatcher(project, manager);
            FontAtlas before = manager.getAtlas("fonts/game.ttf", 20.0f, false);

            Files.write(font, Arrays.copyOf(second, second.length / 2));
            watcher.run();
            assertSame(before, manager.getAtlas("fonts/game.ttf", 20.0f, false));

            Files.write(font, second);
            long written = System.nanoTime();
            FontAtlas after = before;
            while (after == before && System.nanoTime() - written < 250_000_000L) {
                Thread.sleep(10);
                watcher.run();
                after = manager.getAtlas("fonts/game.ttf", 20.0f, false);
            }
            assertNotSame(before, after);
        }
    }
}
