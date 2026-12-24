package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.core.ProjectDescriptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Erzeugt {@code manifest.webmanifest} samt Icons aus den Projekteinstellungen ({@code #5467}).
 */
public final class WebManifestGenerator {

    /** Dateiname des Manifests. */
    public static final String FILE_NAME = "manifest.webmanifest";

    /** Standardfarbe ohne Akzentfarbe; auch für das Android-Icon genutzt. */
    static final String DEFAULT_COLOR = "#0d0e15";
    private static final int[] SIZES = {192, 512};
    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");

    private WebManifestGenerator() {
    }

    /**
     * Schreibt Manifest und Icons (192 und 512 px). Ohne {@code iconPath} entsteht ein einfarbiges Icon in der
     * Akzentfarbe.
     *
     * @param descriptor  Projekteinstellungen
     * @param projectRoot Projektwurzel für den Icon-Pfad
     * @param outputDir   Zielverzeichnis des Web-Builds
     * @return Manifestdatei
     * @throws IOException wenn das Icon fehlt, kein unterstütztes PNG ist oder nicht geschrieben werden kann
     */
    public static Path generate(ProjectDescriptor descriptor, Path projectRoot, Path outputDir) throws IOException {
        String accent = descriptor.getAccentColorHex();
        String theme = accent != null && HEX.matcher(accent).matches() ? accent : DEFAULT_COLOR;
        String iconPath = descriptor.getIconPath();
        PngImageCodec.Image source = iconPath == null || iconPath.isBlank()
                ? solid(Integer.parseInt(theme.substring(1), 16))
                : PngImageCodec.decode(Files.readAllBytes(projectRoot.resolve(iconPath)));

        Files.createDirectories(outputDir);
        JsonArray icons = new JsonArray();
        for (int size : SIZES) {
            String name = "icon-" + size + ".png";
            Files.write(outputDir.resolve(name), PngImageCodec.encode(scaleToSquare(source, size)));
            JsonObject icon = new JsonObject();
            icon.addProperty("src", name);
            icon.addProperty("sizes", size + "x" + size);
            icon.addProperty("type", "image/png");
            icon.addProperty("purpose", "any");
            icons.add(icon);
        }
        JsonObject manifest = new JsonObject();
        manifest.addProperty("name", descriptor.getTitle());
        String title = descriptor.getTitle();
        manifest.addProperty("short_name",
                title.codePointCount(0, title.length()) <= 12 ? title
                        : title.substring(0, title.offsetByCodePoints(0, 12)).strip());
        manifest.addProperty("start_url", "./index.html");
        manifest.addProperty("scope", "./");
        manifest.addProperty("display", "standalone");
        manifest.addProperty("orientation",
                descriptor.getLogicalWidth() >= descriptor.getLogicalHeight() ? "landscape" : "portrait");
        manifest.addProperty("theme_color", theme);
        manifest.addProperty("background_color", DEFAULT_COLOR);
        manifest.add("icons", icons);
        Path file = outputDir.resolve(FILE_NAME);
        Files.writeString(file, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(manifest)
                + "\n", StandardCharsets.UTF_8);
        return file;
    }

    /** Box-Filter; nicht quadratische Vorlagen werden zentriert mit transparentem Rand eingepasst. */
    static PngImageCodec.Image scaleToSquare(PngImageCodec.Image source, int size) {
        byte[] in = source.rgba();
        byte[] out = new byte[size * size * 4];
        int edge = Math.max(source.width(), source.height());
        int offsetX = (edge - source.width()) / 2;
        int offsetY = (edge - source.height()) / 2;
        for (int y = 0; y < size; y++) {
            int y0 = (int) ((long) y * edge / size);
            int y1 = Math.max(y0 + 1, (int) ((long) (y + 1) * edge / size));
            for (int x = 0; x < size; x++) {
                int x0 = (int) ((long) x * edge / size);
                int x1 = Math.max(x0 + 1, (int) ((long) (x + 1) * edge / size));
                long[] sum = new long[4];
                for (int sy = y0 - offsetY; sy < y1 - offsetY; sy++) {
                    for (int sx = x0 - offsetX; sx < x1 - offsetX; sx++) {
                        if (sx >= 0 && sy >= 0 && sx < source.width() && sy < source.height()) {
                            int i = (sy * source.width() + sx) * 4;
                            int alpha = in[i + 3] & 0xFF;
                            for (int c = 0; c < 3; c++) {
                                sum[c] += (long) (in[i + c] & 0xFF) * alpha;
                            }
                            sum[3] += alpha;
                        }
                    }
                }
                int o = (y * size + x) * 4;
                for (int c = 0; c < 3; c++) {
                    out[o + c] = (byte) (sum[3] == 0 ? 0 : sum[c] / sum[3]);
                }
                out[o + 3] = (byte) (sum[3] / ((long) (x1 - x0) * (y1 - y0)));
            }
        }
        return new PngImageCodec.Image(size, size, out);
    }

    static PngImageCodec.Image solid(int rgb) {
        byte[] pixel = {(byte) (rgb >> 16), (byte) (rgb >> 8), (byte) rgb, (byte) 255};
        return new PngImageCodec.Image(1, 1, pixel);
    }
}
