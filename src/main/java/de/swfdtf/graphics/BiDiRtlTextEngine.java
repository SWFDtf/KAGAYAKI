package de.swfdtf.graphics;

import java.text.Bidi;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * RTL-Textlayout ({@code #1883}): arabische Kontextformung (Darstellungsformen B samt Lam-Alef), Umbruch in
 * logischer Reihenfolge und danach visuelle Umordnung je Zeile nach UAX #9. {@link StyledTextLayout} nutzt das für
 * jeden Spieltext mit RTL-Zeichen; das Spiegeln von Flex-Reihenfolge, Abständen und Pfeilen übernimmt
 * {@code de.swfdtf.ui.RtlLayoutMirror}.
 */
public final class BiDiRtlTextEngine {

    /**
     * Eine Zeile.
     *
     * @param logical geformter Text in logischer Reihenfolge
     * @param visual Text in Anzeigereihenfolge von links nach rechts
     * @param rightToLeft Absatzrichtung
     * @param width gemessene Breite
     */
    public record Line(String logical, String visual, boolean rightToLeft, double width) {
    }

    /** Erster Codepunkt der Formentabelle. */
    private static final char FIRST = 0x0621;
    /** Isolierte Form je Buchstabe ab U+0621 (0 = keine). */
    private static final int[] ISOLATED = {
        0xFE80, 0xFE81, 0xFE83, 0xFE85, 0xFE87, 0xFE89, 0xFE8D, 0xFE8F, 0xFE93, 0xFE95, 0xFE99, 0xFE9D, 0xFEA1,
        0xFEA5, 0xFEA9, 0xFEAB, 0xFEAD, 0xFEAF, 0xFEB1, 0xFEB5, 0xFEB9, 0xFEBD, 0xFEC1, 0xFEC5, 0xFEC9, 0xFECD,
        0, 0, 0, 0, 0, 0, 0xFED1, 0xFED5, 0xFED9, 0xFEDD, 0xFEE1, 0xFEE5, 0xFEE9, 0xFEED, 0xFEEF, 0xFEF1};
    /** Anzahl Formen: 1 nur isoliert, 2 verbindet nach rechts, 4 beidseitig. */
    private static final int[] FORMS = {
        1, 2, 2, 2, 2, 4, 2, 4, 2, 4, 4, 4, 4, 4, 2, 2, 2, 2, 4, 4, 4, 4, 4, 4, 4, 4,
        0, 0, 0, 0, 0, 0, 4, 4, 4, 4, 4, 4, 4, 2, 2, 4};

    private BiDiRtlTextEngine() {
    }

    private static int forms(char c) {
        if (c == 0x0640) {
            return 4;
        }
        int i = c - FIRST;
        return i >= 0 && i < FORMS.length ? FORMS[i] : 0;
    }

    private static boolean transparent(char c) {
        return c >= 0x064B && c <= 0x065F || c == 0x0670;
    }

    private static char neighbour(String text, int from, int step) {
        for (int i = from + step; i >= 0 && i < text.length(); i += step) {
            if (!transparent(text.charAt(i))) {
                return text.charAt(i);
            }
        }
        return 0;
    }

    private static int lamAlef(char alef) {
        return switch (alef) {
            case 0x0622 -> 0xFEF5;
            case 0x0623 -> 0xFEF7;
            case 0x0625 -> 0xFEF9;
            case 0x0627 -> 0xFEFB;
            default -> 0;
        };
    }

    /**
     * Formt arabische Buchstaben kontextabhängig; anderer Text bleibt unverändert.
     *
     * @param text logischer Text
     * @return geformter logischer Text
     */
    public static String shape(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : shapeAligned(text)) {
            if (c != 0) {
                out.append(c);
            }
        }
        return out.toString();
    }

    /**
     * Zeichen je logischem Index für den Glyphensatz: geformt und in RTL-Läufen gespiegelt; {@code 0} markiert
     * ein in eine Lam-Alef-Ligatur aufgegangenes Alef. Absätze trennt {@code \n}.
     */
    static char[] glyphs(String text) {
        char[] out = shapeAligned(text);
        int start = 0;
        for (String paragraph : text.split("\n", -1)) {
            if (!paragraph.isEmpty()) {
                Bidi bidi = new Bidi(paragraph, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
                for (int i = 0; i < paragraph.length(); i++) {
                    if ((bidi.getLevelAt(i) & 1) == 1 && out[start + i] != 0) {
                        out[start + i] = mirror(String.valueOf(out[start + i])).charAt(0);
                    }
                }
            }
            start += paragraph.length() + 1;
        }
        return out;
    }

    private static char[] shapeAligned(String text) {
        char[] out = new char[text.length()];
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int count = forms(c);
            if (count == 0 || c == 0x0640) {
                out[i] = c;
                continue;
            }
            boolean joinsBefore = count > 1 && forms(neighbour(text, i, -1)) == 4;
            if (c == 0x0644 && i + 1 < text.length() && lamAlef(text.charAt(i + 1)) != 0) {
                out[i] = (char) (lamAlef(text.charAt(i + 1)) + (joinsBefore ? 1 : 0));
                i++;
                continue;
            }
            boolean joinsAfter = count == 4 && forms(neighbour(text, i, 1)) > 1;
            int offset = joinsBefore ? joinsAfter ? 3 : 1 : joinsAfter ? 2 : 0;
            out[i] = (char) (ISOLATED[c - FIRST] + offset);
        }
        return out;
    }

    /**
     * Setzt Text in Zeilen.
     *
     * @param text logischer Text, {@code \n} trennt Absätze
     * @param maxWidth größte Zeilenbreite
     * @param measure Breitenmaß
     * @return Zeilen von oben nach unten
     */
    public static List<Line> layout(String text, double maxWidth, ToDoubleFunction<String> measure) {
        List<Line> lines = new ArrayList<>();
        for (String raw : text.split("\n", -1)) {
            String paragraph = shape(raw);
            if (paragraph.isEmpty()) {
                lines.add(new Line("", "", false, 0.0));
                continue;
            }
            Bidi bidi = new Bidi(paragraph, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT);
            int start = 0;
            while (start < paragraph.length()) {
                int end = breakAfter(paragraph, start, maxWidth, measure);
                int trimmed = end;
                while (trimmed > start && paragraph.charAt(trimmed - 1) == ' ') {
                    trimmed--;
                }
                if (trimmed > start) {
                    String logical = paragraph.substring(start, trimmed);
                    lines.add(new Line(logical, visual(bidi.createLineBidi(start, trimmed), logical),
                            !bidi.baseIsLeftToRight(), measure.applyAsDouble(logical)));
                }
                start = end;
            }
        }
        return lines;
    }

    private static int breakAfter(String p, int start, double maxWidth, ToDoubleFunction<String> measure) {
        int best = -1;
        for (int i = start; i < p.length(); i++) {
            boolean boundary = i + 1 == p.length() || p.charAt(i) == ' ';
            if (boundary) {
                if (measure.applyAsDouble(p.substring(start, i + 1).stripTrailing()) > maxWidth) {
                    break;
                }
                best = i + 1;
            }
        }
        if (best > start) {
            return best;
        }
        int end = start + 1;
        while (end < p.length() && p.charAt(end) != ' '
                && measure.applyAsDouble(p.substring(start, end + 1)) <= maxWidth) {
            end++;
        }
        return end;
    }

    private static String visual(Bidi line, String logical) {
        List<String> clusters = new ArrayList<>();
        List<Byte> levels = new ArrayList<>();
        for (int i = 0; i < logical.length();) {
            int end = i + Character.charCount(logical.codePointAt(i));
            while (end < logical.length() && Character.getType(logical.charAt(end)) == Character.NON_SPACING_MARK) {
                end++;
            }
            int level = line.getLevelAt(i);
            String cluster = logical.substring(i, end);
            clusters.add((level & 1) == 1 ? mirror(cluster) : cluster);
            levels.add((byte) level);
            i = end;
        }
        byte[] array = new byte[levels.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = levels.get(i);
        }
        Object[] ordered = clusters.toArray();
        Bidi.reorderVisually(array, 0, ordered, 0, ordered.length);
        StringBuilder out = new StringBuilder();
        for (Object cluster : ordered) {
            out.append(cluster);
        }
        return out.toString();
    }

    private static String mirror(String cluster) {
        String pairs = "()[]{}<>«»‹›";
        int i = pairs.indexOf(cluster.charAt(0));
        return i < 0 ? cluster : String.valueOf(pairs.charAt(i ^ 1)) + cluster.substring(1);
    }
}
