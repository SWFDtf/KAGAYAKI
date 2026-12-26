package de.swfdtf.graphics;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SVG-Icons aus dem Projektverzeichnis ({@code #1885}): wird bei Bedarf in genau der physischen Zielgröße
 * ({@code logische Größe * UI-Skalierung}) gerastert und in einen {@link DynamicTextureAtlas} gepackt, nie aus einer
 * Bitmap hochskaliert.
 *
 * <p>Unterstützte Teilmenge: {@code viewBox}, {@code <path d="...">} mit den Befehlen aus {@link SvgPathImporter}
 * ({@code M L Q C A Z}), Füllregel {@code nonzero} in einer Farbe. Striche, Transformationen, Grundformen und Stile
 * werden nicht ausgewertet.
 */
public final class SvgIconCache implements AutoCloseable {

    private static final Pattern VIEW_BOX = Pattern.compile("viewBox\\s*=\\s*[\"']([^\"']*)[\"']");
    private static final Pattern PATH = Pattern.compile("<path\\b[^>]*?\\sd\\s*=\\s*[\"']([^\"']*)[\"']");
    private static final int SAMPLES_PER_SEGMENT = 64;
    private static final int SUB_ROWS = 8;

    private final Path projectDir;
    private final DynamicTextureAtlas atlas = new DynamicTextureAtlas();

    /**
     * Erzeugt den Cache.
     *
     * @param projectDir Projektverzeichnis, aus dem die Icons stammen
     */
    public SvgIconCache(Path projectDir) {
        this.projectDir = projectDir.toAbsolutePath().normalize();
    }

    /**
     * Liefert die Atlas-Region des Icons in Zielauflösung. UVs gelten bis zum nächsten neuen Icon (der Atlas kann
     * wachsen), also je Bild neu abfragen.
     *
     * @param file        SVG-Datei relativ zum Projektverzeichnis
     * @param logicalSize Kantenlänge in logischen Einheiten
     * @param scale       physische Pixel je logischer Einheit (UI-Zoom bzw. HiDPI-Dichte)
     * @param rgb         Farbe {@code 0xRRGGBB}
     * @return Region mit {@code round(logicalSize * scale)} Pixeln Kantenlänge
     * @throws IllegalArgumentException bei Pfaden außerhalb des Projekts oder nicht unterstütztem SVG
     * @throws UncheckedIOException     wenn die Datei nicht lesbar ist
     */
    public DynamicTextureAtlas.AtlasRegion region(String file, float logicalSize, float scale, int rgb) {
        Objects.requireNonNull(file, "file");
        int pixels = Math.max(1, Math.round(logicalSize * scale));
        String key = file + "@" + pixels + "#" + rgb;
        return atlas.getRegion(key)
                .orElseGet(() -> atlas.pack(key, pixels, pixels, rasterize(read(file), pixels, rgb)));
    }

    /**
     * Lädt neue Regionen hoch und liefert die Atlas-Textur (GL-Kontext erforderlich).
     *
     * @return GL-Texturhandle
     */
    public int textureId() {
        if (atlas.isDirty()) {
            atlas.uploadToOpenGl();
        }
        return atlas.getGlTextureId();
    }

    @Override
    public void close() {
        atlas.dispose();
    }

    private String read(String file) {
        Path path = projectDir.resolve(file).normalize();
        if (!path.startsWith(projectDir)) {
            throw new IllegalArgumentException("SVG außerhalb des Projekts: " + file);
        }
        try {
            return Files.readString(path);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Rastert ein SVG-Dokument quadratisch; die {@code viewBox} wird seitentreu zentriert. Kantenglättung: je Zeile
     * {@value #SUB_ROWS} Abtastlinien mit exakter waagerechter Überdeckung.
     *
     * @param svg    SVG-Dokument
     * @param pixels Kantenlänge
     * @param rgb    Farbe {@code 0xRRGGBB}
     * @return RGBA mit geradem Alpha, zeilenweise von oben
     * @throws IllegalArgumentException ohne {@code viewBox} oder Pfad bzw. bei unbekannten Pfadbefehlen
     */
    public static byte[] rasterize(String svg, int pixels, int rgb) {
        Matcher box = VIEW_BOX.matcher(svg);
        if (!box.find()) {
            throw new IllegalArgumentException("SVG ohne viewBox");
        }
        double[] view = Arrays.stream(box.group(1).trim().split("[\\s,]+")).mapToDouble(Double::parseDouble).toArray();
        if (view.length != 4 || !(view[2] > 0) || !(view[3] > 0)) {
            throw new IllegalArgumentException("Ungültige viewBox: " + box.group(1));
        }
        List<double[]> polygons = new ArrayList<>();
        Matcher path = PATH.matcher(svg);
        while (path.find()) {
            polygons.addAll(SvgPathImporter.parse(path.group(1)).subpaths(SAMPLES_PER_SEGMENT));
        }
        if (polygons.isEmpty()) {
            throw new IllegalArgumentException("SVG ohne Pfad");
        }
        double scale = pixels / Math.max(view[2], view[3]);
        double dx = (pixels - view[2] * scale) / 2.0 - view[0] * scale;
        double dy = (pixels - view[3] * scale) / 2.0 - view[1] * scale;
        for (double[] p : polygons) {
            for (int i = 0; i < p.length; i += 2) {
                p[i] = p[i] * scale + dx;
                p[i + 1] = p[i + 1] * scale + dy;
            }
        }
        byte[] out = new byte[pixels * pixels * 4];
        double[] coverage = new double[pixels];
        List<double[]> crossings = new ArrayList<>();
        for (int y = 0; y < pixels; y++) {
            Arrays.fill(coverage, 0);
            for (int sub = 0; sub < SUB_ROWS; sub++) {
                crossings(polygons, y + (sub + 0.5) / SUB_ROWS, crossings);
                int winding = 0;
                for (int i = 0; i + 1 < crossings.size(); i++) {
                    winding += (int) crossings.get(i)[1];
                    if (winding != 0) {
                        double from = Math.max(0, crossings.get(i)[0]);
                        double to = Math.min(pixels, crossings.get(i + 1)[0]);
                        for (int x = (int) from; x < to; x++) {
                            coverage[x] += (Math.min(x + 1, to) - Math.max(x, from)) / SUB_ROWS;
                        }
                    }
                }
            }
            for (int x = 0; x < pixels; x++) {
                int i = (y * pixels + x) * 4;
                out[i] = (byte) (rgb >> 16);
                out[i + 1] = (byte) (rgb >> 8);
                out[i + 2] = (byte) rgb;
                out[i + 3] = (byte) Math.round(Math.min(1.0, coverage[x]) * 255.0);
            }
        }
        return out;
    }

    /** Schnittpunkte {@code (x, Umlaufrichtung)} aller implizit geschlossenen Polygone mit einer Abtastlinie. */
    private static void crossings(List<double[]> polygons, double y, List<double[]> out) {
        out.clear();
        for (double[] p : polygons) {
            for (int i = 0; i < p.length; i += 2) {
                int j = (i + 2) % p.length;
                double y0 = p[i + 1];
                double y1 = p[j + 1];
                if (y0 <= y != y1 <= y) {
                    out.add(new double[] {p[i] + (y - y0) / (y1 - y0) * (p[j] - p[i]), y1 > y0 ? 1 : -1});
                }
            }
        }
        out.sort((a, b) -> Double.compare(a[0], b[0]));
    }
}
