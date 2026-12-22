package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Farbwähler im Editor ({@code #5259}): {@code textDocument/documentColor} und {@code textDocument/colorPresentation}.
 *
 * <p>Erkannt werden Hex-Literale ({@code #rgb}, {@code #rgba}, {@code #rrggbb}, {@code #rrggbbaa}) und
 * {@code rgb(…)}/{@code rgba(…)} mit ganzzahligen Kanälen 0–255 oder Prozentwerten, sowohl bare als auch in Strings
 * und Dialog-Tags ({@code {color=#ff8800}}). Kommentare werden ausgelassen.</p>
 *
 * <p>Die erste {@code ColorPresentation} schreibt die gewählte Farbe im Format des ursprünglichen Literals zurück:
 * gleiche Stellenzahl und Groß-/Kleinschreibung bei Hex, gleiche Trennzeichen und Prozent-/Ganzzahl-Schreibweise bei
 * {@code rgb()}. Hat das Format keinen Alpha-Kanal, die gewählte Farbe aber Alpha &lt; 1, wechselt die erste
 * Darstellung auf die Alpha-Variante ({@code #rrggbbaa} bzw. {@code rgba()}), damit nichts verloren geht. Weitere
 * Darstellungen bieten die übrigen Formate an.</p>
 */
final class ColorPresentationProvider {

    private static final Pattern HEX = Pattern.compile(
            "(?<![A-Za-z0-9_&])#([0-9a-fA-F]{8}|[0-9a-fA-F]{6}|[0-9a-fA-F]{4}|[0-9a-fA-F]{3})(?![0-9A-Za-z_])");
    private static final String CHANNEL = "(\\d{1,3}(?:\\.\\d+)?%?)";
    private static final Pattern RGB = Pattern.compile(
            "(?<![A-Za-z0-9_])(rgba?)\\(\\s*" + CHANNEL + "(\\s*,\\s*)" + CHANNEL + "\\s*,\\s*" + CHANNEL
                    + "(?:\\s*,\\s*(\\d*\\.?\\d+%?))?\\s*\\)", Pattern.CASE_INSENSITIVE);

    private final AnalysisDatabase db;

    /**
     * Erzeugt den Provider.
     *
     * @param db Analysedatenbank
     */
    ColorPresentationProvider(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Liefert alle Farbliterale eines Dokuments.
     *
     * @param uri Dokument-URI
     * @return Array von {@code ColorInformation} ({@code range}, {@code color} mit Kanälen 0–1)
     * @throws IllegalArgumentException wenn das Dokument unbekannt ist
     */
    JsonArray documentColors(String uri) {
        String text = db.fileText(uri);
        if (text == null) {
            throw new IllegalArgumentException("Unbekanntes Dokument: " + uri);
        }
        LspTextLines lines = new LspTextLines(text);
        boolean[] comment = commentMask(uri, text);
        JsonArray out = new JsonArray();
        for (Literal l : literals(text, comment)) {
            JsonObject info = new JsonObject();
            info.add("range", lines.range(l.start, l.end));
            info.add("color", colorJson(l.red, l.green, l.blue, l.alpha));
            out.add(info);
        }
        return out;
    }

    /**
     * Liefert die Darstellungen einer gewählten Farbe für ein Literal.
     *
     * @param uri   Dokument-URI
     * @param color {@code Color} mit Kanälen 0–1
     * @param range Bereich des ursprünglichen Literals (aus {@link #documentColors(String)})
     * @return Array von {@code ColorPresentation}; die erste Darstellung behält das Format des Literals
     * @throws IllegalArgumentException wenn das Dokument unbekannt ist oder am Bereich kein Farbliteral steht
     */
    JsonArray colorPresentations(String uri, JsonObject color, JsonObject range) {
        String text = db.fileText(uri);
        if (text == null) {
            throw new IllegalArgumentException("Unbekanntes Dokument: " + uri);
        }
        int start = offsetOf(text, range.getAsJsonObject("start"));
        int end = offsetOf(text, range.getAsJsonObject("end"));
        String original = text.substring(start, end);
        double r = clamp(color.get("red").getAsDouble());
        double g = clamp(color.get("green").getAsDouble());
        double b = clamp(color.get("blue").getAsDouble());
        double a = color.has("alpha") ? clamp(color.get("alpha").getAsDouble()) : 1.0;
        boolean opaque = to255(a) == 255;

        List<String> labels = new ArrayList<>();
        Matcher hex = HEX.matcher(original);
        Matcher rgb = RGB.matcher(original);
        if (hex.matches()) {
            int digits = hex.group(1).length();
            boolean upper = isUpper(hex.group(1));
            boolean wantsAlpha = digits == 4 || digits == 8;
            boolean withAlpha = wantsAlpha || !opaque;
            boolean shorthand = digits == 3 || digits == 4;
            labels.add(hex(r, g, b, a, withAlpha, shorthand, upper));
            labels.add(hex(r, g, b, a, withAlpha, false, upper));
            labels.add(rgbCall(r, g, b, a, !opaque, ", ", false));
        } else if (rgb.matches()) {
            boolean percent = rgb.group(2).endsWith("%");
            String separator = rgb.group(3);
            boolean withAlpha = "rgba".equalsIgnoreCase(rgb.group(1)) || !opaque;
            labels.add(rgbCall(r, g, b, a, withAlpha, separator, percent));
            labels.add(rgbCall(r, g, b, a, withAlpha, separator, !percent));
            labels.add(hex(r, g, b, a, !opaque, false, false));
        } else {
            throw new IllegalArgumentException("Kein Farbliteral: " + original);
        }
        JsonArray out = new JsonArray();
        for (String label : new LinkedHashSet<>(labels)) {
            JsonObject p = new JsonObject();
            p.addProperty("label", label);
            JsonObject edit = new JsonObject();
            edit.add("range", range);
            edit.addProperty("newText", label);
            p.add("textEdit", edit);
            out.add(p);
        }
        return out;
    }

    // =================================================================================================================
    // Erkennung
    // =================================================================================================================

    /** Ein erkanntes Farbliteral. */
    private record Literal(int start, int end, double red, double green, double blue, double alpha) {
    }

    private static List<Literal> literals(String text, boolean[] comment) {
        List<Literal> out = new ArrayList<>();
        Matcher hex = HEX.matcher(text);
        while (hex.find()) {
            if (comment[hex.start()]) {
                continue;
            }
            String h = hex.group(1);
            if (h.length() <= 4) {
                StringBuilder full = new StringBuilder();
                for (char c : h.toCharArray()) {
                    full.append(c).append(c);
                }
                h = full.toString();
            }
            double a = h.length() == 8 ? Integer.parseInt(h.substring(6, 8), 16) / 255.0 : 1.0;
            out.add(new Literal(hex.start(), hex.end(), Integer.parseInt(h.substring(0, 2), 16) / 255.0,
                    Integer.parseInt(h.substring(2, 4), 16) / 255.0, Integer.parseInt(h.substring(4, 6), 16) / 255.0,
                    a));
        }
        Matcher rgb = RGB.matcher(text);
        while (rgb.find()) {
            if (comment[rgb.start()]) {
                continue;
            }
            double alpha = rgb.group(6) == null ? 1.0 : alpha(rgb.group(6));
            out.add(new Literal(rgb.start(), rgb.end(), channel(rgb.group(2)), channel(rgb.group(4)),
                    channel(rgb.group(5)), alpha));
        }
        out.sort((x, y) -> Integer.compare(x.start, y.start));
        return out;
    }

    private static double channel(String s) {
        double v = s.endsWith("%") ? Double.parseDouble(s.substring(0, s.length() - 1)) / 100.0
                : Double.parseDouble(s) / 255.0;
        return clamp(v);
    }

    private static double alpha(String s) {
        return clamp(s.endsWith("%") ? Double.parseDouble(s.substring(0, s.length() - 1)) / 100.0
                : Double.parseDouble(s));
    }

    private boolean[] commentMask(String uri, String text) {
        boolean[] mask = new boolean[text.length() + 1];
        for (SyntaxToken t : db.parse(uri).syntax().root().tokens()) {
            if (t.kind() == VJavaSyntaxKind.COMMENT) {
                for (int i = t.offset(); i < t.endOffset() && i < mask.length; i++) {
                    mask[i] = true;
                }
            }
        }
        return mask;
    }

    // =================================================================================================================
    // Formatierung
    // =================================================================================================================

    private static String hex(double r, double g, double b, double a, boolean withAlpha, boolean shorthand,
                              boolean upper) {
        StringBuilder sb = new StringBuilder("#");
        double[] channels = withAlpha ? new double[]{r, g, b, a} : new double[]{r, g, b};
        for (double c : channels) {
            if (shorthand) {
                sb.append(Integer.toHexString(Math.round((float) (c * 15))));
            } else {
                sb.append(String.format(Locale.ROOT, "%02x", to255(c)));
            }
        }
        return upper ? sb.toString().toUpperCase(Locale.ROOT) : sb.toString();
    }

    private static String rgbCall(double r, double g, double b, double a, boolean withAlpha, String separator,
                                  boolean percent) {
        StringBuilder sb = new StringBuilder(withAlpha ? "rgba(" : "rgb(");
        double[] rgb = {r, g, b};
        for (int i = 0; i < 3; i++) {
            if (i > 0) {
                sb.append(separator);
            }
            sb.append(percent ? number(rgb[i] * 100) + "%" : String.valueOf(to255(rgb[i])));
        }
        if (withAlpha) {
            sb.append(separator).append(number(a));
        }
        return sb.append(')').toString();
    }

    /** Dezimalzahl mit höchstens drei Nachkommastellen ohne überflüssige Nullen. */
    private static String number(double v) {
        String s = String.format(Locale.ROOT, "%.3f", v);
        s = s.indexOf('.') < 0 ? s : s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.isEmpty() ? "0" : s;
    }

    private static boolean isUpper(String hexDigits) {
        boolean upper = false;
        for (char c : hexDigits.toCharArray()) {
            if (c >= 'a' && c <= 'f') {
                return false;
            }
            upper |= c >= 'A' && c <= 'F';
        }
        return upper;
    }

    private static int to255(double c) {
        return (int) Math.round(clamp(c) * 255);
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static JsonObject colorJson(double r, double g, double b, double a) {
        JsonObject c = new JsonObject();
        c.addProperty("red", r);
        c.addProperty("green", g);
        c.addProperty("blue", b);
        c.addProperty("alpha", a);
        return c;
    }

    private static int offsetOf(String text, JsonObject position) {
        return LspPositions.offset(text, position.get("line").getAsInt(), position.get("character").getAsInt());
    }
}
