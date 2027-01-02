package de.swfdtf.state;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Takes over the saves and unlocks of an installed demo when the full game starts for the first time
 * ({@code #2372}). The demo is found next to the game folder as {@code <folder>-demo/saves}.
 */
public final class DemoSaveCarrier {

    private DemoSaveCarrier() {
    }

    /**
     * Copies the demo saves if the full game has none yet. The demo keeps its files.
     *
     * @param savesDir save directory of the full game, {@code <folder>/saves}
     * @return number of copied files
     * @throws IOException if copying fails
     */
    public static int carry(Path savesDir) throws IOException {
        Path game = savesDir.toAbsolutePath().normalize().getParent();
        if (game == null || game.getFileName() == null) {
            return 0;
        }
        Path demo = game.resolveSibling(game.getFileName() + "-demo").resolve(savesDir.getFileName());
        if (!Files.isDirectory(demo) || Files.exists(savesDir.resolve(PersistentState.FILE_NAME))
                || !files(savesDir).isEmpty()) {
            return 0;
        }
        List<Path> sources = files(demo);
        for (Path source : sources) {
            Path target = savesDir.resolve(demo.relativize(source).toString());
            Files.createDirectories(target.getParent());
            Files.copy(source, target);
        }
        return sources.size();
    }

    private static List<Path> files(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(directory)) {
            return walk.filter(Files::isRegularFile).sorted().toList();
        }
    }
}
