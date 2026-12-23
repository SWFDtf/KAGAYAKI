package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Parserplugins der Quasi-Quotes {@code path"..."}, {@code regex"..."} und {@code color"..."} ({@code #1117}):
 * Sie prüfen das Literal zur Übersetzungszeit und liefern ein konstantes Objekt.
 */
public final class VJavaQuasiQuotes {

    private static final Set<String> PREFIXES = Set.of("path", "regex", "color");

    private VJavaQuasiQuotes() {
    }

    /**
     * Ein Zeichenbefehl eines SVG-Pfads.
     *
     * @param command Befehlsbuchstabe
     * @param args    Zahlenargumente eines Segments
     */
    public record PathSegment(char command, List<Double> args) {
        /**
         * Kopiert die Argumente.
         *
         * @param command Befehl
         * @param args    Argumente
         */
        public PathSegment {
            args = List.copyOf(args);
        }
    }

    /**
     * Konstanter SVG-Pfad.
     *
     * @param segments Segmente in Reihenfolge
     */
    public record SvgPath(List<PathSegment> segments) {
        /**
         * Kopiert die Segmente.
         *
         * @param segments Segmente
         */
        public SvgPath {
            segments = List.copyOf(segments);
        }
    }

    /**
     * Konstante Farbe mit 8 Bit je Kanal.
     *
     * @param red   Rot
     * @param green Grün
     * @param blue  Blau
     * @param alpha Deckkraft
     */
    public record Color(int red, int green, int blue, int alpha) {
    }

    /** Fehler in einem Literal mit 0-basierter Zeichenposition. */
    public static final class QuoteError extends IllegalArgumentException {
        /** Serialisierungsversion. */
        private static final long serialVersionUID = 1L;
        /** Zeichenposition im Literal. */
        private final int index;

        QuoteError(String message, int index) {
            super(message);
            this.index = index;
        }

        /**
         * Liefert die fehlerhafte Position.
         *
         * @return 0-basierter Index im Literal
         */
        public int index() {
            return index;
        }
    }

    /**
     * Prüft, ob ein Bezeichner ein Quasi-Quote-Präfix ist.
     *
     * @param word Bezeichner
     * @return {@code true} bei {@code path}, {@code regex} oder {@code color}
     */
    public static boolean isPrefix(String word) {
        return PREFIXES.contains(word);
    }

    /**
     * Übersetzt ein Literal in sein konstantes Objekt.
     *
     * @param prefix Präfix
     * @param text   Inhalt zwischen den Anführungszeichen (unverändert)
     * @return {@link SvgPath}, {@link Pattern} oder {@link Color}
     * @throws QuoteError bei fehlerhaftem Inhalt
     */
    public static Object compile(String prefix, String text) {
        return switch (prefix) {
            case "path" -> path(text);
            case "regex" -> regex(text);
            case "color" -> color(text);
            default -> throw new QuoteError("Unbekanntes Präfix " + prefix, 0);
        };
    }

    static VJavaType typeOf(Object constant) {
        String name = constant instanceof Pattern ? "Regex" : constant.getClass().getSimpleName();
        return new VJavaType.Con(name, name, List.of());
    }

    private static Pattern regex(String text) {
        try {
            return Pattern.compile(text);
        } catch (PatternSyntaxException ex) {
            throw new QuoteError(ex.getDescription(), Math.max(0, ex.getIndex()));
        }
    }

    private static Color color(String text) {
        if (!text.startsWith("#")) {
            throw new QuoteError("'#' erwartet", 0);
        }
        for (int i = 1; i < text.length(); i++) {
            if (Character.digit(text.charAt(i), 16) < 0) {
                throw new QuoteError("Hex-Ziffer erwartet", i);
            }
        }
        if (text.length() != 7 && text.length() != 9) {
            throw new QuoteError("#RRGGBB oder #RRGGBBAA erwartet", text.length());
        }
        int alpha = text.length() == 9 ? Integer.parseInt(text.substring(7), 16) : 255;
        return new Color(Integer.parseInt(text.substring(1, 3), 16), Integer.parseInt(text.substring(3, 5), 16),
                Integer.parseInt(text.substring(5, 7), 16), alpha);
    }

    private static final Pattern NUMBER = Pattern.compile("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)([eE][+-]?\\d+)?");

    private static SvgPath path(String text) {
        List<PathSegment> out = new ArrayList<>();
        int i = skip(text, 0);
        if (i >= text.length() || Character.toUpperCase(text.charAt(i)) != 'M') {
            throw new QuoteError("Pfad muss mit 'M' beginnen", i);
        }
        while (i < text.length()) {
            char command = text.charAt(i);
            int arity = switch (Character.toUpperCase(command)) {
                case 'M', 'L', 'T' -> 2;
                case 'H', 'V' -> 1;
                case 'C' -> 6;
                case 'S', 'Q' -> 4;
                case 'A' -> 7;
                case 'Z' -> 0;
                default -> throw new QuoteError("Unbekannter Pfadbefehl '" + command + "'", i);
            };
            i = skip(text, i + 1);
            if (arity == 0) {
                out.add(new PathSegment(command, List.of()));
                continue;
            }
            do {
                List<Double> args = new ArrayList<>(arity);
                for (int a = 0; a < arity; a++) {
                    var m = NUMBER.matcher(text).region(i, text.length());
                    if (!m.lookingAt()) {
                        throw new QuoteError("Zahl erwartet für '" + command + "'", i);
                    }
                    args.add(Double.parseDouble(m.group()));
                    i = skip(text, m.end());
                }
                out.add(new PathSegment(command, args));
            } while (i < text.length() && !Character.isLetter(text.charAt(i)));
        }
        return new SvgPath(out);
    }

    private static int skip(String text, int i) {
        while (i < text.length() && (Character.isWhitespace(text.charAt(i)) || text.charAt(i) == ',')) {
            i++;
        }
        return i;
    }
}
