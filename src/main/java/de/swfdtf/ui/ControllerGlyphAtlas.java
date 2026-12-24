package de.swfdtf.ui;

import de.swfdtf.graphics.MsdfGlyphGenerator;
import de.swfdtf.graphics.OpenTypeFontFile.Contour;
import de.swfdtf.graphics.OpenTypeFontFile.GlyphOutline;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Vektorielle MSDF-Tastensymbole für Tastatur/Maus, Xbox, DualSense, Switch Pro und Steam Deck ({@code #1941}).
 *
 * <p>Die Umrisse entstehen aus dem {@link ActionGlyphResolver.Glyph} (Rahmenform je Gerät, Beschriftung in einer
 * eigenen 3×5-Blockschrift, PlayStation-Zeichen und Steuerkreuz-Pfeile als Formen) und werden je
 * {@code atlasId} einmal mit {@link MsdfGlyphGenerator} gerastert.</p>
 */
public final class ControllerGlyphAtlas {

    private static final int EM = 1000;
    private static final double SCALE = 64.0 / EM;
    private static final double PX_RANGE = 4.0;
    private static final Map<Character, Integer> FONT = font();

    private final Map<String, MsdfGlyphGenerator.MsdfBitmap> cache = new HashMap<>();

    /** Erzeugt einen leeren Atlas. */
    public ControllerGlyphAtlas() {
    }

    /**
     * Liefert das MSDF-Bild eines Symbols.
     *
     * @param glyph aufgelöstes Symbol
     * @return MSDF-Bitmap, je {@code atlasId} nur einmal erzeugt
     */
    public MsdfGlyphGenerator.MsdfBitmap bitmap(ActionGlyphResolver.Glyph glyph) {
        Objects.requireNonNull(glyph, "glyph");
        return cache.computeIfAbsent(glyph.atlasId(),
                id -> MsdfGlyphGenerator.generate(outline(glyph), SCALE, PX_RANGE));
    }

    /**
     * Baut den Vektorumriss eines Symbols.
     *
     * @param glyph aufgelöstes Symbol
     * @return Umriss im Raster 1000×1000 (Y nach oben)
     */
    public static GlyphOutline outline(ActionGlyphResolver.Glyph glyph) {
        String label = glyph.hold() ? glyph.label().substring("Hold ".length()) : glyph.label();
        List<Contour> contours = new ArrayList<>();
        boolean round = glyph.family().isGamepad() && glyph.control().contains("pad:") && isFaceButton(label);
        if (round) {
            contours.add(circle(500, 500, 480, false));
            contours.add(circle(500, 500, 410, true));
        } else {
            contours.add(box(20, 180, 980, 820, false));
            contours.add(box(80, 240, 920, 760, true));
        }
        if (glyph.hold()) {
            contours.add(box(200, 60, 800, 120, false));
        }
        addSymbol(contours, label);
        return new GlyphOutline(contours, 0, 0, EM, EM);
    }

    private static boolean isFaceButton(String label) {
        return switch (label) {
            case "A", "B", "X", "Y", "Cross", "Circle", "Square", "Triangle" -> true;
            default -> false;
        };
    }

    private static void addSymbol(List<Contour> out, String label) {
        switch (label) {
            case "Cross" -> out.add(polygon(new int[] {300, 370, 500, 630, 700, 570, 700, 630, 500, 370, 300, 430},
                    new int[] {630, 700, 570, 700, 630, 500, 370, 300, 430, 300, 370, 500}));
            case "Circle" -> {
                out.add(circle(500, 500, 220, false));
                out.add(circle(500, 500, 150, true));
            }
            case "Square" -> {
                out.add(box(300, 300, 700, 700, false));
                out.add(box(360, 360, 640, 640, true));
            }
            case "Triangle" -> {
                out.add(polygon(new int[] {260, 500, 740}, new int[] {350, 760, 350}));
                out.add(polygon(new int[] {360, 640, 500}, new int[] {410, 410, 640}));
            }
            case "D-Pad Up" -> out.add(polygon(new int[] {300, 500, 700}, new int[] {350, 700, 350}));
            case "D-Pad Down" -> out.add(polygon(new int[] {300, 700, 500}, new int[] {650, 650, 300}));
            case "D-Pad Left" -> out.add(polygon(new int[] {300, 650, 650}, new int[] {500, 700, 300}));
            case "D-Pad Right" -> out.add(polygon(new int[] {350, 700, 350}, new int[] {700, 500, 300}));
            default -> addText(out, label.toUpperCase(Locale.ROOT).replace(" ", ""));
        }
    }

    private static void addText(List<Contour> out, String text) {
        int cell = Math.min(80, 760 / Math.max(1, text.length() * 4 - 1));
        int left = 500 - (text.length() * 4 - 1) * cell / 2;
        int top = 500 + 5 * cell / 2;
        int inset = Math.max(1, cell / 12);
        for (int c = 0; c < text.length(); c++) {
            int rows = FONT.getOrDefault(text.charAt(c), FONT.get('?'));
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 3; col++) {
                    if ((rows >> ((4 - row) * 3 + 2 - col) & 1) != 0) {
                        int x = left + (c * 4 + col) * cell;
                        int y = top - (row + 1) * cell;
                        out.add(box(x + inset, y + inset, x + cell - inset, y + cell - inset, false));
                    }
                }
            }
        }
    }

    /** Uhrzeigersinn (Y oben) füllt, Gegenuhrzeigersinn ({@code hole}) schneidet aus. */
    private static Contour box(int x0, int y0, int x1, int y1, boolean hole) {
        return hole ? polygon(new int[] {x0, x1, x1, x0}, new int[] {y0, y0, y1, y1})
                : polygon(new int[] {x0, x0, x1, x1}, new int[] {y0, y1, y1, y0});
    }

    private static Contour circle(int cx, int cy, int radius, boolean hole) {
        int n = 24;
        int[] x = new int[n];
        int[] y = new int[n];
        for (int i = 0; i < n; i++) {
            double angle = (hole ? 1 : -1) * 2.0 * Math.PI * i / n;
            x[i] = cx + (int) Math.round(radius * Math.cos(angle));
            y[i] = cy + (int) Math.round(radius * Math.sin(angle));
        }
        return polygon(x, y);
    }

    private static Contour polygon(int[] x, int[] y) {
        boolean[] on = new boolean[x.length];
        java.util.Arrays.fill(on, true);
        return new Contour(x, y, on);
    }

    private static Map<Character, Integer> font() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789+-?";
        int[] rows = {
            025755, 065656, 034443, 065556, 074647, 074644, 034553, 055755, 072227, 011152, 055655, 044447, 057755,
            065555, 025552, 065644, 025573, 065655, 034216, 072222, 055557, 055552, 055775, 055255, 055222, 071247,
            075557, 026227, 061247, 061216, 055711, 074616, 034757, 071222, 075757, 075716, 002720, 000700, 061202
        };
        Map<Character, Integer> map = new HashMap<>();
        for (int i = 0; i < chars.length(); i++) {
            map.put(chars.charAt(i), rows[i]);
        }
        return Map.copyOf(map);
    }
}
