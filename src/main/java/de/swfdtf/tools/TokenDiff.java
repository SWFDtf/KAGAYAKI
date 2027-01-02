package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Unterschied zweier Texte auf Wort- und Zeichenebene, farbig ausgezeichnet ({@code #2755}). */
public final class TokenDiff {

    /** Art eines Stücks. */
    public enum Kind {
        /** In beiden Texten. */
        SAME,
        /** Nur im neuen. */
        ADDED,
        /** Nur im alten. */
        REMOVED
    }

    /**
     * Ein Stück.
     *
     * @param kind Art
     * @param text Wort, Leerraum oder einzelnes Satzzeichen
     */
    public record Part(Kind kind, String text) {
    }

    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}\\p{M}]+|\\s+|.", Pattern.DOTALL);

    private TokenDiff() {
    }

    /**
     * Vergleicht über die längste gemeinsame Teilfolge.
     *
     * @param before alter Text
     * @param after neuer Text
     * @return Stücke in Lesereihenfolge
     */
    public static List<Part> diff(String before, String after) {
        List<String> a = tokens(before);
        List<String> b = tokens(after);
        int[][] common = new int[a.size() + 1][b.size() + 1];
        for (int i = a.size() - 1; i >= 0; i--) {
            for (int j = b.size() - 1; j >= 0; j--) {
                common[i][j] = a.get(i).equals(b.get(j)) ? common[i + 1][j + 1] + 1
                        : Math.max(common[i + 1][j], common[i][j + 1]);
            }
        }
        List<Part> parts = new ArrayList<>();
        int i = 0;
        int j = 0;
        while (i < a.size() || j < b.size()) {
            if (i < a.size() && j < b.size() && a.get(i).equals(b.get(j))) {
                parts.add(new Part(Kind.SAME, a.get(i++)));
                j++;
            } else if (j == b.size() || i < a.size() && common[i + 1][j] >= common[i][j + 1]) {
                parts.add(new Part(Kind.REMOVED, a.get(i++)));
            } else {
                parts.add(new Part(Kind.ADDED, b.get(j++)));
            }
        }
        return parts;
    }

    private static List<String> tokens(String text) {
        List<String> result = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find()) {
            result.add(matcher.group());
        }
        return result;
    }

    /**
     * Auszeichnung für die Anzeige: Hinzugefügtes grün, Gelöschtes rot und durchgestrichen.
     *
     * @param parts Stücke
     * @return Text mit {@code {color}}-Tags; Klammern des Originals sind maskiert
     */
    public static String markup(List<Part> parts) {
        StringBuilder out = new StringBuilder();
        for (Part part : parts) {
            String text = escape(part.text());
            out.append(switch (part.kind()) {
                case SAME -> text;
                case ADDED -> "{color=#4caf50}" + text + "{/color}";
                case REMOVED -> "{color=#f44336}{s}" + text + "{/s}{/color}";
            });
        }
        return out.toString();
    }

    static String escape(String text) {
        return text.replace("{", "{{").replace("[", "[[");
    }
}
