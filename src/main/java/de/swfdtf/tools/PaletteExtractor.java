package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Dominante 5-Farben-Palette per Median-Cut und Ähnlichkeitssuche in OKLab ({@code #1283}). */
public final class PaletteExtractor {

    /** Farben je Palette. */
    public static final int COLORS = 5;

    private PaletteExtractor() {
    }

    /**
     * Extrahiert die Palette aus den deckenden Pixeln, häufigste Farbe zuerst.
     *
     * @param image Bild
     * @return bis zu {@value #COLORS} Farben {@code #rrggbb}
     */
    public static List<String> extract(PngImageCodec.Image image) {
        List<int[]> pixels = new ArrayList<>();
        byte[] rgba = image.rgba();
        int step = Math.max(1, image.width() * image.height() / 20_000);
        for (int i = 0; i < image.width() * image.height(); i += step) {
            if ((rgba[i * 4 + 3] & 0xFF) >= 128) {
                pixels.add(new int[] {rgba[i * 4] & 0xFF, rgba[i * 4 + 1] & 0xFF,
                        rgba[i * 4 + 2] & 0xFF});
            }
        }
        List<List<int[]>> boxes = new ArrayList<>();
        if (!pixels.isEmpty()) {
            boxes.add(pixels);
        }
        while (!boxes.isEmpty() && boxes.size() < COLORS) {
            List<int[]> widest = null;
            int channel = 0;
            long score = 0;
            for (List<int[]> box : boxes) {
                for (int c = 0; c < 3; c++) {
                    int axis = c;
                    int range = box.stream().mapToInt(p -> p[axis]).max().getAsInt()
                            - box.stream().mapToInt(p -> p[axis]).min().getAsInt();
                    if ((long) range * box.size() > score) {
                        score = (long) range * box.size();
                        widest = box;
                        channel = c;
                    }
                }
            }
            if (widest == null) {
                break;
            }
            int axis = channel;
            widest.sort(Comparator.comparingInt(p -> p[axis]));
            // Am Median teilen, aber gleiche Werte nicht auf beide Hälften verteilen.
            int cut = widest.size() / 2;
            while (cut > 0 && widest.get(cut - 1)[axis] == widest.get(cut)[axis]) {
                cut--;
            }
            while (cut == 0 || widest.get(cut - 1)[axis] == widest.get(cut)[axis]) {
                cut++;
            }
            boxes.add(new ArrayList<>(widest.subList(cut, widest.size())));
            widest.subList(cut, widest.size()).clear();
        }
        boxes.sort(Comparator.comparingInt((List<int[]> b) -> b.size()).reversed());
        return boxes.stream().map(box -> {
            long[] sum = new long[3];
            box.forEach(p -> {
                for (int c = 0; c < 3; c++) {
                    sum[c] += p[c];
                }
            });
            return String.format(Locale.ROOT, "#%02x%02x%02x", Math.round(sum[0] / (double) box.size()),
                    Math.round(sum[1] / (double) box.size()), Math.round(sum[2] / (double) box.size()));
        }).toList();
    }

    /**
     * OKLab-Koordinaten einer Farbe.
     *
     * @param hex {@code #rrggbb}
     * @return L, a, b
     */
    public static double[] oklab(String hex) {
        double[] c = new double[3];
        for (int i = 0; i < 3; i++) {
            double v = Integer.parseInt(hex.substring(1 + 2 * i, 3 + 2 * i), 16) / 255.0;
            c[i] = v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
        }
        double l = Math.cbrt(0.4122214708 * c[0] + 0.5363325363 * c[1] + 0.0514459929 * c[2]);
        double m = Math.cbrt(0.2119034982 * c[0] + 0.6806995451 * c[1] + 0.1073969566 * c[2]);
        double s = Math.cbrt(0.0883024619 * c[0] + 0.2817188376 * c[1] + 0.6299787005 * c[2]);
        double lightness = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s;
        double greenRed = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s;
        double blueYellow = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s;
        return new double[] {lightness, greenRed, blueYellow};
    }

    /**
     * Sortiert Kandidaten nach farblicher Nähe zur Referenz.
     *
     * @param reference  Referenzpalette
     * @param candidates Pfad zu Palette
     * @return Pfade, ähnlichste zuerst
     */
    public static List<String> rank(List<String> reference, Map<String, List<String>> candidates) {
        return candidates.keySet().stream()
                .sorted(Comparator.<String>comparingDouble(k -> distance(reference, candidates.get(k)))
                        .thenComparing(Comparator.naturalOrder()))
                .toList();
    }

    private static double distance(List<String> from, List<String> to) {
        double total = 0;
        for (String a : from) {
            double[] x = oklab(a);
            total += to.stream().mapToDouble(b -> {
                double[] y = oklab(b);
                return Math.sqrt(Math.pow(x[0] - y[0], 2) + Math.pow(x[1] - y[1], 2) + Math.pow(x[2] - y[2], 2));
            }).min().orElse(10.0);
        }
        return total / Math.max(1, from.size());
    }

    /**
     * Schreibt die Palette als {@code Character}-Definition: erste Farbe als {@code color}, zweite als
     * {@code outline_color}, alle Swatches als Kommentar.
     *
     * @param file        Zielskript
     * @param id          Charakter-ID
     * @param displayName Anzeigename
     * @param palette     Palette (nicht leer)
     * @throws IOException bei Schreibfehlern
     */
    public static void exportCharacter(Path file, String id, String displayName, List<String> palette)
            throws IOException {
        Files.writeString(file, "# Palette: " + String.join(" ", palette) + "\ndefine " + id + " = Character(\""
                + displayName.replace("\\", "\\\\").replace("\"", "\\\"") + "\", color=\"" + palette.get(0)
                + "\", outline_color=\"" + palette.get(Math.min(1, palette.size() - 1)) + "\")\n");
    }
}
