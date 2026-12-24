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
    /** Dateiname des Apple-Touch-Icons (iOS nutzt kein Manifest-Icon). */
    public static final String APPLE_ICON = "apple-touch-icon.png";
    private static final int[] SIZES = {192, 512};
    /** Anteil der Vorlage im Maskable-Icon (innerhalb des Sicherheitsbereichs von 80 %). */
    private static final double SAFE_ZONE = 0.8;
    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");
    private static final Pattern BCP47 = Pattern.compile("[a-zA-Z]{2,3}(-[a-zA-Z0-9]{2,8})*");

    private WebManifestGenerator() {
    }

    /**
     * Theme-Farbe aus der Akzentfarbe oder {@link #DEFAULT_COLOR}.
     *
     * @param descriptor Projekteinstellungen
     * @return {@code #rrggbb}
     */
    public static String themeColor(ProjectDescriptor descriptor) {
        String accent = descriptor.getAccentColorHex();
        return accent != null && HEX.matcher(accent).matches() ? accent : DEFAULT_COLOR;
    }

    /**
     * Schreibt Manifest und Icons (192 und 512 px, Maskable) sowie {@value #APPLE_ICON}. Ohne {@code iconPath}
     * entsteht ein einfarbiges Icon in der Akzentfarbe.
     *
     * @param descriptor  Projekteinstellungen
     * @param projectRoot Projektwurzel für den Icon-Pfad
     * @param outputDir   Zielverzeichnis des Web-Builds
     * @return Manifestdatei
     * @throws IOException wenn das Icon fehlt, kein unterstütztes PNG ist oder nicht geschrieben werden kann
     */
    public static Path generate(ProjectDescriptor descriptor, Path projectRoot, Path outputDir) throws IOException {
        String theme = themeColor(descriptor);
        int themeRgb = Integer.parseInt(theme.substring(1), 16);
        String iconPath = descriptor.getIconPath();
        PngImageCodec.Image source = iconPath == null || iconPath.isBlank()
                ? solid(themeRgb)
                : PngImageCodec.decode(Files.readAllBytes(projectRoot.resolve(iconPath)));

        Files.createDirectories(outputDir);
        JsonArray icons = new JsonArray();
        // Maskable: Vorlage im Sicherheitsbereich auf deckendem Grund; das Apple-Icon ist ebenfalls deckend.
        for (int size : SIZES) {
            String name = "icon-" + size + ".png";
            Files.write(outputDir.resolve(name), PngImageCodec.encode(maskable(source, size, themeRgb)));
            JsonObject icon = new JsonObject();
            icon.addProperty("src", name);
            icon.addProperty("sizes", size + "x" + size);
            icon.addProperty("type", "image/png");
            icon.addProperty("purpose", "any maskable");
            icons.add(icon);
        }
        Files.write(outputDir.resolve(APPLE_ICON), PngImageCodec.encode(maskable(source, 180, themeRgb)));
        JsonObject manifest = new JsonObject();
        String title = descriptor.getTitle();
        manifest.addProperty("name", title);
        manifest.addProperty("short_name",
                title.codePointCount(0, title.length()) <= 12 ? title
                        : title.substring(0, title.offsetByCodePoints(0, 12)).strip());
        String lang = bcp47(descriptor.getDefaultLanguage());
        if (lang != null) {
            manifest.addProperty("lang", lang);
        }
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

    /** Sprachkennung für das Manifest: Projektnamen wie „deutsch“ werden übersetzt, sonst nur gültige Tags. */
    static String bcp47(String language) {
        if (language == null) {
            return null;
        }
        String name = language.strip().toLowerCase(java.util.Locale.ROOT);
        if (name.equals("deutsch") || name.equals("german")) {
            return "de";
        }
        if (name.equals("english") || name.equals("englisch")) {
            return "en";
        }
        return BCP47.matcher(name).matches() ? name : null;
    }

    /**
     * Maskable-Icon: die Vorlage liegt zentriert in den inneren 80 %, der Rest ist deckend {@code rgb}.
     *
     * @param source Vorlage
     * @param size   Kantenlänge
     * @param rgb    Hintergrundfarbe
     * @return quadratisches, undurchsichtiges Bild
     */
    static PngImageCodec.Image maskable(PngImageCodec.Image source, int size, int rgb) {
        int inner = (int) Math.round(size * SAFE_ZONE);
        PngImageCodec.Image art = scaleToSquare(source, inner);
        byte[] out = new byte[size * size * 4];
        int[] background = {(rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF};
        for (int i = 0; i < out.length; i += 4) {
            out[i] = (byte) background[0];
            out[i + 1] = (byte) background[1];
            out[i + 2] = (byte) background[2];
            out[i + 3] = (byte) 255;
        }
        int offset = (size - inner) / 2;
        byte[] pixels = art.rgba();
        for (int y = 0; y < inner; y++) {
            for (int x = 0; x < inner; x++) {
                int s = (y * inner + x) * 4;
                int d = ((y + offset) * size + x + offset) * 4;
                int alpha = pixels[s + 3] & 0xFF;
                for (int c = 0; c < 3; c++) {
                    int color = pixels[s + c] & 0xFF;
                    out[d + c] = (byte) ((color * alpha + background[c] * (255 - alpha)) / 255);
                }
            }
        }
        return new PngImageCodec.Image(size, size, out);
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
