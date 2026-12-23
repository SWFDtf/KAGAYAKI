package de.swfdtf.ui;

import de.swfdtf.graphics.SvgPathImporter;

import java.util.ArrayList;
import java.util.List;

/**
 * Strich-Icons als Vektorpfade auf einem 24er-Raster ({@code #1357}). Gerastert wird mit analytischer Kantenglättung
 * aus dem Abstandsfeld direkt in der Zielauflösung, nie durch Hochskalieren einer Bitmap.
 */
public enum VectorIcon {
    /** Startseite. */
    HOME("M3 11 L12 3 L21 11 M6 10 L6 21 L18 21 L18 10"),
    /** Neu. */
    NEW("M12 5 L12 19 M5 12 L19 12"),
    /** Speichern. */
    SAVE("M4 4 L17 4 L20 7 L20 20 L4 20 Z M8 4 L8 9 L15 9 L15 4 M7 20 L7 14 L17 14 L17 20"),
    /** Prüfen. */
    LINT("M4 13 L9 18 L20 6"),
    /** Abspielen. */
    PLAY("M7 4 L20 12 L7 20 Z"),
    /** Pause. */
    PAUSE("M8 5 L8 19 M16 5 L16 19"),
    /** Neu laden. */
    RELOAD("M20 12 A8 8 0 1 1 17 6 M17 2 L17 7 L12 7"),
    /** Mauszeiger (Cursor-Theme). */
    ARROW("M5 3 L5 19 L9 15 L12 21 L15 20 L12 14 L18 14 Z"),
    /** Zeigehand (Cursor-Theme). */
    HAND("M9 12 L9 4 A2 2 0 0 1 13 4 L13 11 L19 13 L18 21 L10 21 L5 14 Z"),
    /** Texteinfügemarke (Cursor-Theme). */
    IBEAM("M9 4 L15 4 M12 4 L12 20 M9 20 L15 20");

    /** Kantenlänge des Rasters. */
    public static final double GRID = 24.0;

    /** Strichbreite in Rastereinheiten. */
    public static final double STROKE = 2.0;

    private static final int SAMPLES_PER_SEGMENT = 48;

    private final String path;

    VectorIcon(String path) {
        this.path = path;
    }

    /**
     * Liefert die geglätteten Teilpfade als Streckenzüge {@code x0,y0,x1,y1,...} im 24er-Raster.
     *
     * @return Streckenzüge
     */
    public List<double[]> polylines() {
        List<double[]> lines = new ArrayList<>();
        for (String part : path.split("(?=M)")) {
            lines.add(SvgPathImporter.parse(part.trim()).sample(SAMPLES_PER_SEGMENT));
        }
        return lines;
    }

    /**
     * Abstand eines Rasterpunkts zur Strichmitte.
     *
     * @param lines Ergebnis von {@link #polylines()}
     * @param x     x
     * @param y     y
     * @return Abstand in Rastereinheiten
     */
    public static double distance(List<double[]> lines, double x, double y) {
        double best = Double.MAX_VALUE;
        for (double[] p : lines) {
            for (int i = 0; i + 3 < p.length; i += 2) {
                double dx = p[i + 2] - p[i];
                double dy = p[i + 3] - p[i + 1];
                double length = dx * dx + dy * dy;
                double t = length == 0 ? 0 : Math.clamp(((x - p[i]) * dx + (y - p[i + 1]) * dy) / length, 0.0, 1.0);
                best = Math.min(best, Math.hypot(x - p[i] - t * dx, y - p[i + 1] - t * dy));
            }
        }
        return best;
    }

    /**
     * Rastert das Icon.
     *
     * @param pixels Kantenlänge in Gerätepixeln
     * @param rgb    Farbe {@code 0xRRGGBB}
     * @return RGBA mit geradem Alpha, zeilenweise von oben
     */
    public byte[] rasterize(int pixels, int rgb) {
        List<double[]> lines = polylines();
        double unit = GRID / pixels;
        byte[] out = new byte[pixels * pixels * 4];
        for (int y = 0; y < pixels; y++) {
            for (int x = 0; x < pixels; x++) {
                double d = distance(lines, (x + 0.5) * unit, (y + 0.5) * unit);
                double coverage = Math.clamp(0.5 - (d - STROKE / 2.0) / unit, 0.0, 1.0);
                int i = (y * pixels + x) * 4;
                out[i] = (byte) (rgb >> 16);
                out[i + 1] = (byte) (rgb >> 8);
                out[i + 2] = (byte) rgb;
                out[i + 3] = (byte) Math.round(coverage * 255.0);
            }
        }
        return out;
    }
}
