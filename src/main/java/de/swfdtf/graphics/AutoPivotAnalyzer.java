package de.swfdtf.graphics;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Ermittelt die unterste solide Pixelzeile eines Charakters als Fuß-Pivot ({@code #1589}).
 *
 * <p>Ein Pixel gilt als solide, wenn sein Alpha-Wert den Schwellwert erreicht. Der Pivot liegt auf der untersten
 * solchen Zeile, horizontal auf der Mitte der soliden Pixel dieser Zeile. Dort wird der Kontaktschatten gesetzt.
 */
public final class AutoPivotAnalyzer {

    private AutoPivotAnalyzer() {
    }

    /**
     * Fuß-Pivot eines Sprites.
     *
     * @param x horizontale Mitte der untersten soliden Zeile
     * @param y Index der untersten soliden Zeile
     */
    public record Pivot(int x, int y) {
    }

    /**
     * Ergebnis für eine Datei.
     *
     * @param file analysierte Datei
     * @param pivot gefundener Pivot, leer wenn kein solides Pixel existiert
     */
    public record Result(Path file, Optional<Pivot> pivot) {
    }

    /**
     * Sucht den Fuß-Pivot in einem {@code ARGB}-Pixelfeld.
     *
     * @param argb Pixel als {@code ARGB}, zeilenweise
     * @param width Breite in Pixeln, positiv
     * @param height Höhe in Pixeln, positiv
     * @param alphaThreshold Mindest-Alpha für ein solides Pixel, {@code 0..255}
     * @return Pivot, leer wenn kein solides Pixel existiert
     */
    public static Optional<Pivot> findPivot(int[] argb, int width, int height, int alphaThreshold) {
        if (argb.length != width * height) {
            throw new IllegalArgumentException("Pixelfeld passt nicht zur Größe");
        }
        for (int y = height - 1; y >= 0; y--) {
            long sumX = 0;
            int count = 0;
            for (int x = 0; x < width; x++) {
                int alpha = argb[y * width + x] >>> 24;
                if (alpha >= alphaThreshold) {
                    sumX += x;
                    count++;
                }
            }
            if (count > 0) {
                return Optional.of(new Pivot((int) Math.round((double) sumX / count), y));
            }
        }
        return Optional.empty();
    }

    /**
     * Analysiert alle PNG-Dateien eines Ordners in alphabetischer Reihenfolge.
     *
     * @param folder Ordner mit Charakter-Sprites im PNG-Format
     * @param alphaThreshold Mindest-Alpha für ein solides Pixel, {@code 0..255}
     * @return ein Ergebnis je Datei
     * @throws IOException wenn der Ordner oder eine Datei nicht gelesen werden kann
     */
    public static List<Result> analyzeFolder(Path folder, int alphaThreshold) throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> listing = Files.list(folder)) {
            listing.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .sorted()
                    .forEach(files::add);
        }
        List<Result> results = new ArrayList<>();
        for (Path file : files) {
            RasterImageFile.Raster raster = RasterImageFile.read(file);
            results.add(new Result(file, findPivot(raster.argb(), raster.width(), raster.height(), alphaThreshold)));
        }
        return results;
    }
}
