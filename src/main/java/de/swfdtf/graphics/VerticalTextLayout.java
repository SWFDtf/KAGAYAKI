package de.swfdtf.graphics;

import de.swfdtf.graphics.UnicodeLineBreaker.BreakKind;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Tategaki-Layout mit UAX-#50-Orientierung und {@code vmtx}/{@code VORG}-Metriken ({@code #2632}) sowie
 * Tatechuyoko-Querstellung ({@code #2633}).
 *
 * <p>Alle Längen sind in Em (1,0 = Schriftgröße); {@code x} wächst nach rechts, {@code y} nach unten, die
 * Spaltenmitte liegt bei {@code x = 0}. Pro Grapheme Cluster entsteht eine {@link Cell}:</p>
 * <ul>
 *   <li>{@link VerticalOrientation#U} und {@link VerticalOrientation#Tu}: aufrecht, Vorschub aus {@code vmtx}
 *       ({@code advanceHeight}), Ursprung aus {@code VORG}, horizontal zentriert;</li>
 *   <li>{@link VerticalOrientation#R}: 90 Grad im Uhrzeigersinn gedreht, Vorschub ist der horizontale Vorschub,
 *       die Em-Box wird auf der Spaltenmitte zentriert;</li>
 *   <li>{@link VerticalOrientation#Tu}/{@link VerticalOrientation#Tr}: bei vorhandener {@code vert}-Glyphe deren
 *       Form ({@link CellKind#VERTICAL_FORM}), sonst aufrecht bzw. gedreht;</li>
 *   <li>Tatechuyoko ({@code {tcy}25{/tcy}} und automatisch genau zwei Ziffern): der ganze Lauf belegt exakt
 *       <em>eine</em> Vertikalzelle (Vorschub {@code 1,0}), die Zeichen stehen nebeneinander im Geviert und werden
 *       bei Überbreite gestaucht.</li>
 * </ul>
 * <p>Spaltenumbrüche ({@link #layoutColumns}) folgen UAX #14 (damit gelten die JLREQ-Kinsoku-Regeln für
 * Klammern und schließende Satzzeichen) und trennen einen Tatechuyoko-Lauf nie.</p>
 */
public final class VerticalTextLayout {

    private static final String TCY_OPEN = "{tcy}";
    private static final String TCY_CLOSE = "{/tcy}";
    private static final int TCY_PLACEHOLDER = 0x4E00;

    /** Schriftmetriken in Em (1,0 = Schriftgröße), je Code Point. */
    public interface Metrics {
        /**
         * Horizontaler Vorschub.
         *
         * @param codePoint    Code Point
         * @param verticalForm {@code true} für die {@code vert}-Glyphe
         * @return Vorschub in Em
         */
        double horizontalAdvance(int codePoint, boolean verticalForm);

        /**
         * Vertikaler Vorschub ({@code vmtx}).
         *
         * @param codePoint    Code Point
         * @param verticalForm {@code true} für die {@code vert}-Glyphe
         * @return Vorschub in Em
         */
        double verticalAdvance(int codePoint, boolean verticalForm);

        /**
         * Vertikaler Ursprung ({@code VORG}): Abstand Oberkante der Zelle zur Grundlinie.
         *
         * @param codePoint    Code Point
         * @param verticalForm {@code true} für die {@code vert}-Glyphe
         * @return y des Ursprungs in Em (nach oben positiv)
         */
        double verticalOriginY(int codePoint, boolean verticalForm);

        /**
         * Tinten-Box der Glyphe relativ zu ihrem Ursprung.
         *
         * @param codePoint    Code Point
         * @param verticalForm {@code true} für die {@code vert}-Glyphe
         * @return {@code {xMin, yMin, xMax, yMax}} in Em (y nach oben) oder {@code null} ohne Kontur
         */
        double[] ink(int codePoint, boolean verticalForm);

        /**
         * Gibt an, ob für den Code Point eine {@code vert}-Glyphe existiert.
         *
         * @param codePoint Code Point
         * @return {@code true}, wenn eine vertikale Form vorhanden ist
         */
        boolean hasVerticalForm(int codePoint);

        /**
         * Liefert den Ascender.
         *
         * @return Ascender in Em
         */
        double ascender();

        /**
         * Liefert den Descender.
         *
         * @return Descender in Em (negativ)
         */
        double descender();
    }

    /**
     * Layout-Optionen.
     *
     * @param autoTwoDigitTatechuyoko {@code true}: genau zweistellige Ziffernfolgen werden automatisch
     *                                Tatechuyoko
     */
    public record Options(boolean autoTwoDigitTatechuyoko) {
        /** Standard: automatische Zwei-Ziffern-Querstellung an. */
        public static final Options DEFAULT = new Options(true);
    }

    /** Darstellungsart einer Zelle. */
    public enum CellKind {
        /** Aufrecht. */
        UPRIGHT,
        /** Um 90 Grad im Uhrzeigersinn gedreht. */
        ROTATED,
        /** Aufrecht mit der {@code vert}-Glyphe. */
        VERTICAL_FORM,
        /** Tatechuyoko: mehrere Zeichen nebeneinander in einer Zelle. */
        TATECHUYOKO
    }

    /**
     * Ein Zeichen innerhalb einer Tatechuyoko-Zelle.
     *
     * @param codePoint Code Point
     * @param originX   x des Glyphenursprungs relativ zur Spaltenmitte (Em)
     * @param scaleX    horizontale Stauchung (1,0 = unverändert)
     */
    public record TcyGlyph(int codePoint, double originX, double scaleX) {
    }

    /**
     * Eine Layoutzelle.
     *
     * @param start           Beginn im Klartext (UTF-16, ohne Tags)
     * @param end             Ende im Klartext (exklusiv)
     * @param codePoint       erster Code Point
     * @param orientation     {@code Vertical_Orientation} des ersten Code Points
     * @param kind            Darstellungsart
     * @param y               Oberkante der Zelle entlang der Spalte
     * @param advance         Länge der Zelle entlang der Spalte
     * @param originX         x des Glyphenursprungs relativ zur Spaltenmitte
     * @param originY         y des Glyphenursprungs (Grundlinie) in Spaltenrichtung
     * @param rotationDegrees 0 oder 90 (im Uhrzeigersinn)
     * @param inkAlongTop     Beginn der Tinte entlang der Spalte
     * @param inkAlongBottom  Ende der Tinte entlang der Spalte
     * @param inkCrossLeft    linke Tintenkante quer zur Spalte
     * @param inkCrossRight   rechte Tintenkante quer zur Spalte
     * @param contentWidth    Breite des Inhalts quer zur Spalte (bei Tatechuyoko der gestauchte Lauf)
     * @param tcyGlyphs       Zeichen einer Tatechuyoko-Zelle, sonst leer
     */
    public record Cell(int start, int end, int codePoint, VerticalOrientation orientation, CellKind kind,
                       double y, double advance, double originX, double originY, int rotationDegrees,
                       double inkAlongTop, double inkAlongBottom, double inkCrossLeft, double inkCrossRight,
                       double contentWidth, List<TcyGlyph> tcyGlyphs) {

        /**
         * Verschiebt die Zelle entlang der Spalte.
         *
         * @param dy Verschiebung in Em
         * @return verschobene Kopie
         */
        public Cell shifted(double dy) {
            return new Cell(start, end, codePoint, orientation, kind, y + dy, advance, originX, originY + dy,
                    rotationDegrees, inkAlongTop + dy, inkAlongBottom + dy, inkCrossLeft, inkCrossRight,
                    contentWidth, tcyGlyphs);
        }
    }

    /**
     * Ergebnis eines Einspalten-Layouts.
     *
     * @param plainText Klartext ohne {@code {tcy}}-Tags
     * @param cells     Zellen in Lesereihenfolge (von oben nach unten)
     * @param length    Gesamtlänge der Spalte in Em
     */
    public record Layout(String plainText, List<Cell> cells, double length) {
    }

    /**
     * Eine umgebrochene Spalte (Zellen relativ zur Spaltenoberkante).
     *
     * @param cells  Zellen
     * @param length Länge der Spalte in Em
     */
    public record Column(List<Cell> cells, double length) {
    }

    private record Segment(int plainStart, String text, boolean explicitTcy) {
    }

    private VerticalTextLayout() {
    }

    /**
     * Erzeugt Metriken aus einer OpenType-Schrift ({@code hmtx}, {@code vmtx}, {@code VORG}, {@code vert}).
     *
     * @param font geparste Schrift
     * @return Metriken in Em
     */
    public static Metrics fromFont(OpenTypeFontFile font) {
        Objects.requireNonNull(font, "font");
        double upm = font.unitsPerEm();
        Map<Integer, Integer> vertical = new HashMap<>();
        Set<String> scripts = new HashSet<>(font.scriptTags(true));
        scripts.add("DFLT");
        for (String feature : List.of("vert", "vrt2")) {
            for (int index : font.lookupIndices(true, new ArrayList<>(scripts), feature)) {
                if (font.gsubLookups().get(index) instanceof OpenTypeFontFile.SingleSubstLookup single) {
                    vertical.putAll(single.mapping());
                }
            }
        }
        return new Metrics() {
            private int glyph(int cp, boolean verticalForm) {
                int g = font.glyphForCodepoint(cp);
                return verticalForm ? vertical.getOrDefault(g, g) : g;
            }

            @Override
            public double horizontalAdvance(int codePoint, boolean verticalForm) {
                return font.advanceWidth(glyph(codePoint, verticalForm)) / upm;
            }

            @Override
            public double verticalAdvance(int codePoint, boolean verticalForm) {
                return font.verticalAdvance(glyph(codePoint, verticalForm)) / upm;
            }

            @Override
            public double verticalOriginY(int codePoint, boolean verticalForm) {
                return font.verticalOriginY(glyph(codePoint, verticalForm)) / upm;
            }

            @Override
            public double[] ink(int codePoint, boolean verticalForm) {
                OpenTypeFontFile.GlyphOutline o = font.outline(glyph(codePoint, verticalForm));
                if (o.contours().isEmpty()) {
                    return null;
                }
                return new double[] {o.xMin() / upm, o.yMin() / upm, o.xMax() / upm, o.yMax() / upm};
            }

            @Override
            public boolean hasVerticalForm(int codePoint) {
                return vertical.containsKey(font.glyphForCodepoint(codePoint));
            }

            @Override
            public double ascender() {
                return font.ascender() / upm;
            }

            @Override
            public double descender() {
                return font.descender() / upm;
            }
        };
    }

    /**
     * Berechnet das Einspalten-Layout.
     *
     * @param markup  Text, optional mit {@code {tcy}…{/tcy}}
     * @param metrics Schriftmetriken
     * @param options Optionen
     * @return Zellen mit Orientierung, Vorschüben und Ursprüngen
     */
    public static Layout layout(String markup, Metrics metrics, Options options) {
        Objects.requireNonNull(markup, "markup");
        Objects.requireNonNull(metrics, "metrics");
        Objects.requireNonNull(options, "options");
        StringBuilder plain = new StringBuilder();
        List<Segment> segments = parseSegments(markup, plain);
        List<Cell> cells = new ArrayList<>();
        double[] pen = {0.0};
        for (Segment seg : segments) {
            if (seg.explicitTcy()) {
                if (!seg.text().isEmpty()) {
                    cells.add(tcyCell(seg.plainStart(), seg.text(), pen[0], metrics));
                    pen[0] += 1.0;
                }
                continue;
            }
            List<String> clusters = GraphemeClusterCursor.clusters(seg.text());
            int offset = seg.plainStart();
            for (int i = 0; i < clusters.size(); i++) {
                int run = options.autoTwoDigitTatechuyoko() ? digitRunLength(clusters, i) : 0;
                if (run == 2) {
                    String digits = clusters.get(i) + clusters.get(i + 1);
                    cells.add(tcyCell(offset, digits, pen[0], metrics));
                    pen[0] += 1.0;
                    offset += digits.length();
                    i++;
                    continue;
                }
                String cluster = clusters.get(i);
                Cell cell = glyphCell(offset, cluster, pen[0], metrics);
                cells.add(cell);
                pen[0] += cell.advance();
                offset += cluster.length();
            }
        }
        return new Layout(plain.toString(), List.copyOf(cells), pen[0]);
    }

    /**
     * Bricht das Layout in Spalten um: an UAX-#14-Möglichkeiten (JLREQ-Kinsoku für Klammern und schließende
     * Zeichen), ohne einen Tatechuyoko-Lauf zu trennen.
     *
     * @param markup       Text, optional mit {@code {tcy}…{/tcy}}
     * @param maxLengthEm  maximale Spaltenlänge in Em ({@code > 0})
     * @param metrics      Schriftmetriken
     * @param options      Optionen
     * @return Spalten in Lesereihenfolge (erste Spalte steht ganz rechts)
     */
    public static List<Column> layoutColumns(String markup, double maxLengthEm, Metrics metrics, Options options) {
        Layout layout = layout(markup, metrics, options);
        List<Cell> cells = layout.cells();
        int n = cells.size();
        if (n == 0) {
            return List.of();
        }
        int[] representatives = new int[n];
        for (int i = 0; i < n; i++) {
            Cell c = cells.get(i);
            representatives[i] = c.kind() == CellKind.TATECHUYOKO ? TCY_PLACEHOLDER : c.codePoint();
        }
        BreakKind[] kinds = UnicodeLineBreaker.classify(representatives);
        List<Column> columns = new ArrayList<>();
        int colStart = 0;
        int lastFit = -1;
        for (int i = 1; i <= n; i++) {
            if (i < n && kinds[i] == BreakKind.PROHIBITED) {
                continue;
            }
            double width = cells.get(i - 1).y() + cells.get(i - 1).advance() - cells.get(colStart).y();
            if (width <= maxLengthEm || lastFit < 0) {
                if (kinds[i] == BreakKind.MANDATORY && i < n) {
                    columns.add(column(cells, colStart, i));
                    colStart = i;
                    lastFit = -1;
                } else {
                    lastFit = i;
                }
            } else {
                columns.add(column(cells, colStart, lastFit));
                colStart = lastFit;
                lastFit = -1;
                i--;
            }
        }
        if (colStart < n) {
            columns.add(column(cells, colStart, n));
        }
        return List.copyOf(columns);
    }

    private static Column column(List<Cell> cells, int from, int to) {
        double top = cells.get(from).y();
        List<Cell> out = new ArrayList<>();
        for (int i = from; i < to; i++) {
            out.add(cells.get(i).shifted(-top));
        }
        Cell last = cells.get(to - 1);
        return new Column(List.copyOf(out), last.y() + last.advance() - top);
    }

    private static List<Segment> parseSegments(String markup, StringBuilder plain) {
        List<Segment> segments = new ArrayList<>();
        int i = 0;
        while (i < markup.length()) {
            int open = markup.indexOf(TCY_OPEN, i);
            int close = open < 0 ? -1 : markup.indexOf(TCY_CLOSE, open + TCY_OPEN.length());
            if (open < 0 || close < 0) {
                String rest = markup.substring(i);
                segments.add(new Segment(plain.length(), rest, false));
                plain.append(rest);
                break;
            }
            if (open > i) {
                String before = markup.substring(i, open);
                segments.add(new Segment(plain.length(), before, false));
                plain.append(before);
            }
            String inner = markup.substring(open + TCY_OPEN.length(), close);
            segments.add(new Segment(plain.length(), inner, true));
            plain.append(inner);
            i = close + TCY_CLOSE.length();
        }
        return segments;
    }

    private static boolean isDigit(String cluster) {
        if (cluster.codePointCount(0, cluster.length()) != 1) {
            return false;
        }
        int cp = cluster.codePointAt(0);
        return (cp >= '0' && cp <= '9') || (cp >= 0xFF10 && cp <= 0xFF19);
    }

    /** Liefert die Länge der maximalen Ziffernfolge ab {@code index}, falls dort eine beginnt (sonst 0). */
    private static int digitRunLength(List<String> clusters, int index) {
        if (!isDigit(clusters.get(index)) || (index > 0 && isDigit(clusters.get(index - 1)))) {
            return 0;
        }
        int len = 0;
        while (index + len < clusters.size() && isDigit(clusters.get(index + len))) {
            len++;
        }
        return len;
    }

    private static Cell glyphCell(int start, String cluster, double y, Metrics m) {
        int cp = cluster.codePointAt(0);
        VerticalOrientation vo = VerticalOrientation.of(cp);
        boolean hasVertical = (vo == VerticalOrientation.Tu || vo == VerticalOrientation.Tr)
                && m.hasVerticalForm(cp);
        boolean rotated = vo == VerticalOrientation.R || (vo == VerticalOrientation.Tr && !hasVertical);
        int end = start + cluster.length();
        double[] ink = m.ink(cp, hasVertical);
        double h = m.horizontalAdvance(cp, hasVertical);
        if (rotated) {
            double originX = -(m.ascender() + m.descender()) / 2.0;
            double top = ink == null ? y : y + ink[0];
            double bottom = ink == null ? y : y + ink[2];
            double left = ink == null ? originX : originX + ink[1];
            double right = ink == null ? originX : originX + ink[3];
            return new Cell(start, end, cp, vo, CellKind.ROTATED, y, h, originX, y, 90, top, bottom, left, right,
                    ink == null ? 0.0 : ink[3] - ink[1], List.of());
        }
        double advance = m.verticalAdvance(cp, hasVertical);
        double originX = -h / 2.0;
        double originY = y + m.verticalOriginY(cp, hasVertical);
        if (vo == VerticalOrientation.Tu && !hasVertical && isIdeographicStop(cp)) {
            // JLREQ: Satzzeichen oben rechts in der Zelle (Ersatz, wenn die Schrift keine vert-Glyphe hat)
            originX += 0.5;
            originY -= 0.5;
        }
        double top = ink == null ? y : originY - ink[3];
        double bottom = ink == null ? y : originY - ink[1];
        double left = ink == null ? originX : originX + ink[0];
        double right = ink == null ? originX : originX + ink[2];
        CellKind kind = hasVertical ? CellKind.VERTICAL_FORM : CellKind.UPRIGHT;
        return new Cell(start, end, cp, vo, kind, y, advance, originX, originY, 0, top, bottom, left, right,
                ink == null ? 0.0 : ink[2] - ink[0], List.of());
    }

    private static boolean isIdeographicStop(int cp) {
        return cp == 0x3001 || cp == 0x3002 || cp == 0xFF0C || cp == 0xFF0E;
    }

    private static Cell tcyCell(int start, String text, double y, Metrics m) {
        int[] cps = text.codePoints().toArray();
        double natural = 0.0;
        for (int cp : cps) {
            natural += m.horizontalAdvance(cp, false);
        }
        double scale = natural > 1.0 ? 1.0 / natural : 1.0;
        double width = natural * scale;
        double baseline = y + 0.5 + (m.ascender() + m.descender()) / 2.0;
        List<TcyGlyph> glyphs = new ArrayList<>();
        double x = -width / 2.0;
        double top = Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        double left = Double.MAX_VALUE;
        double right = -Double.MAX_VALUE;
        for (int cp : cps) {
            glyphs.add(new TcyGlyph(cp, x, scale));
            double[] ink = m.ink(cp, false);
            if (ink != null) {
                top = Math.min(top, baseline - ink[3]);
                bottom = Math.max(bottom, baseline - ink[1]);
                left = Math.min(left, x + ink[0] * scale);
                right = Math.max(right, x + ink[2] * scale);
            }
            x += m.horizontalAdvance(cp, false) * scale;
        }
        if (top == Double.MAX_VALUE) {
            top = y;
            bottom = y;
            left = -width / 2.0;
            right = -width / 2.0;
        }
        return new Cell(start, start + text.length(), cps[0], VerticalOrientation.of(cps[0]), CellKind.TATECHUYOKO,
                y, 1.0, -width / 2.0, baseline, 0, top, bottom, left, right, width, List.copyOf(glyphs));
    }
}
