package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Abgestimmte Farbschemata für die Token-Typen des {@link VJavaSyntaxHighlighter} ({@code #5377}) mit
 * WCAG-2.2-AA-Prüfung: jeder Token-Typ erreicht gegen den Hintergrund mindestens 4,5:1.
 *
 * <p>Die VSCode-Ausgabe nutzt TextMate-Scopes der vJava-Grammatik ({@code source.vjava}). Die Anbindung an
 * IntelliJ fehlt noch.</p>
 */
public final class VJavaColorThemes {

    /** Mindestkontrast für normalen Text nach WCAG 2.2 Stufe AA. */
    public static final double WCAG_AA_NORMAL_TEXT = 4.5;

    /**
     * Ein Farbschema.
     *
     * @param name        Anzeigename
     * @param background  Hintergrund als {@code #rrggbb}
     * @param tokenColors Vordergrundfarbe je Token-Typ, alle Typen müssen belegt sein
     */
    public record Theme(String name, String background, Map<VJavaSyntaxHighlighter.TokenType, String> tokenColors) {

        /**
         * Kopiert die Farbtabelle unveränderlich und prüft Vollständigkeit.
         *
         * @param name        Anzeigename
         * @param background  Hintergrund
         * @param tokenColors Farben je Token-Typ
         */
        public Theme {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(background, "background");
            EnumMap<VJavaSyntaxHighlighter.TokenType, String> copy = new EnumMap<>(tokenColors);
            for (VJavaSyntaxHighlighter.TokenType type : VJavaSyntaxHighlighter.TokenType.values()) {
                if (!copy.containsKey(type)) {
                    throw new IllegalArgumentException("Keine Farbe für Token-Typ " + type);
                }
            }
            tokenColors = Map.copyOf(copy);
        }
    }

    /** Dunkles Schema auf dem Dark-Slate-Hintergrund der Studio-Oberfläche. */
    public static final Theme DARK_SLATE = new Theme("Dark Slate", "#0d0e15", Map.of(
            VJavaSyntaxHighlighter.TokenType.KEYWORD, "#58a6ff",
            VJavaSyntaxHighlighter.TokenType.STRING, "#3fb950",
            VJavaSyntaxHighlighter.TokenType.COMMENT, "#8b949e",
            VJavaSyntaxHighlighter.TokenType.VARIABLE, "#f0883e",
            VJavaSyntaxHighlighter.TokenType.JAVA_BLOCK, "#79c0ff",
            VJavaSyntaxHighlighter.TokenType.NUMBER, "#d29922",
            VJavaSyntaxHighlighter.TokenType.DEFAULT, "#f0f6fc"));

    /** Helles Schema für helle Editoren. */
    public static final Theme LIGHT = new Theme("Light", "#ffffff", Map.of(
            VJavaSyntaxHighlighter.TokenType.KEYWORD, "#0550ae",
            VJavaSyntaxHighlighter.TokenType.STRING, "#116329",
            VJavaSyntaxHighlighter.TokenType.COMMENT, "#57606a",
            VJavaSyntaxHighlighter.TokenType.VARIABLE, "#953800",
            VJavaSyntaxHighlighter.TokenType.JAVA_BLOCK, "#6639ba",
            VJavaSyntaxHighlighter.TokenType.NUMBER, "#0a3069",
            VJavaSyntaxHighlighter.TokenType.DEFAULT, "#24292f"));

    private static final Map<VJavaSyntaxHighlighter.TokenType, String> SCOPES = Map.of(
            VJavaSyntaxHighlighter.TokenType.KEYWORD, "keyword.control.vjava",
            VJavaSyntaxHighlighter.TokenType.STRING, "string.quoted.vjava",
            VJavaSyntaxHighlighter.TokenType.COMMENT, "comment.line.vjava",
            VJavaSyntaxHighlighter.TokenType.VARIABLE, "variable.other.vjava",
            VJavaSyntaxHighlighter.TokenType.JAVA_BLOCK, "meta.embedded.block.java.vjava",
            VJavaSyntaxHighlighter.TokenType.NUMBER, "constant.numeric.vjava",
            VJavaSyntaxHighlighter.TokenType.DEFAULT, "source.vjava");

    private VJavaColorThemes() {
    }

    /**
     * Berechnet das WCAG-Kontrastverhältnis zweier Farben.
     *
     * @param foregroundHex Vordergrund als {@code #rrggbb}
     * @param backgroundHex Hintergrund als {@code #rrggbb}
     * @return Verhältnis zwischen 1 und 21
     */
    public static double contrastRatio(String foregroundHex, String backgroundHex) {
        double l1 = relativeLuminance(foregroundHex);
        double l2 = relativeLuminance(backgroundHex);
        return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
    }

    /**
     * Liefert alle Token-Typen, die den AA-Mindestkontrast verfehlen.
     *
     * @param theme Schema
     * @return leere Liste, wenn das Schema konform ist
     */
    public static List<VJavaSyntaxHighlighter.TokenType> wcagFailures(Theme theme) {
        List<VJavaSyntaxHighlighter.TokenType> failures = new ArrayList<>();
        for (Map.Entry<VJavaSyntaxHighlighter.TokenType, String> entry : theme.tokenColors().entrySet()) {
            if (contrastRatio(entry.getValue(), theme.background()) < WCAG_AA_NORMAL_TEXT) {
                failures.add(entry.getKey());
            }
        }
        return failures;
    }

    /**
     * Erzeugt das Array {@code tokenColors} eines VSCode-Farbschemas mit TextMate-Scopes.
     *
     * @param theme Schema
     * @return JSON-Text mit einem Eintrag je Token-Typ
     */
    public static String toVsCodeTokenColors(Theme theme) {
        JsonArray entries = new JsonArray();
        for (Map.Entry<VJavaSyntaxHighlighter.TokenType, String> entry : theme.tokenColors().entrySet()) {
            JsonObject settings = new JsonObject();
            settings.addProperty("foreground", entry.getValue());
            JsonObject item = new JsonObject();
            item.addProperty("scope", SCOPES.get(entry.getKey()));
            item.add("settings", settings);
            entries.add(item);
        }
        return new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(entries) + "\n";
    }

    private static double relativeLuminance(String hex) {
        if (hex.length() != 7 || hex.charAt(0) != '#') {
            throw new IllegalArgumentException("Erwartet #rrggbb: " + hex);
        }
        int rgb = Integer.parseInt(hex.substring(1), 16);
        double r = linear((rgb >> 16) & 0xff);
        double g = linear((rgb >> 8) & 0xff);
        double b = linear(rgb & 0xff);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linear(int channel) {
        double s = channel / 255.0;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }
}
