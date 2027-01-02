package de.swfdtf.tools;

import de.swfdtf.graphics.FontPack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Build-Schritt für {@code assets/fonts/prebaked.msdfpack} ({@code #2721}). */
public final class FontPackBaker {

    /** Größen, die Dialog, Menüs und Überschriften verwenden. */
    static final List<Integer> SIZES = List.of(13, 14, 16, 18, 19, 20, 22, 24, 26, 28, 32, 36, 48);

    private FontPackBaker() {
    }

    /**
     * Backt alle Schriften eines Projekts.
     *
     * @param projectRoot Projektverzeichnis
     * @return Zahl der Atlanten, 0 ohne eigene Schriften
     * @throws IOException wenn Lesen oder Schreiben scheitert
     */
    public static int bake(Path projectRoot) throws IOException {
        Path folder = projectRoot.resolve("assets/fonts");
        if (!Files.isDirectory(folder)) {
            return 0;
        }
        Map<String, byte[]> fonts = new LinkedHashMap<>();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(folder)) {
            files = walk.filter(p -> p.getFileName().toString().matches("(?i).*\\.(ttf|otf)")).sorted().toList();
        }
        for (Path file : files) {
            fonts.put(folder.relativize(file).toString().replace('\\', '/'), Files.readAllBytes(file));
        }
        return fonts.isEmpty() ? 0 : FontPack.bake(folder.resolve(FontPack.FILE_NAME), fonts, SIZES);
    }

    /**
     * Einstieg für {@code ./gradlew bakeFontPack}.
     *
     * @param args Projektverzeichnis
     * @throws IOException wenn Lesen oder Schreiben scheitert
     */
    public static void main(String[] args) throws IOException {
        System.out.println(bake(Path.of(args[0])) + " Atlanten gebacken");
    }
}
