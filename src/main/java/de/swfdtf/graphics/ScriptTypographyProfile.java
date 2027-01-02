package de.swfdtf.graphics;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Zeilenhöhe und Laufweite je Schriftsystem ({@code #2759}). Werte sind Faktoren der Schriftgröße.
 *
 * @param lineHeights Zeilenhöhe je Kürzel ({@code Latn}, {@code Han}, {@code Hang}, {@code Arab}, {@code Deva},
 *                    {@code Thai})
 * @param tracking zusätzlicher Zeichenabstand je Kürzel in Geviert
 */
public record ScriptTypographyProfile(Map<String, Float> lineHeights, Map<String, Float> tracking) {

    /** Keine Anpassungen. */
    public static final ScriptTypographyProfile NONE = new ScriptTypographyProfile(Map.of(), Map.of());

    /**
     * Kopiert die Tabellen.
     *
     * @param lineHeights Zeilenhöhen
     * @param tracking Laufweiten
     */
    public ScriptTypographyProfile {
        lineHeights = Map.copyOf(lineHeights);
        tracking = Map.copyOf(tracking);
    }

    /**
     * Liest Angaben wie {@code "Han:1.45, Arab:1.65"}; Unlesbares wird übergangen.
     *
     * @param lineHeights Zeilenhöhen
     * @param tracking Laufweiten
     * @return Profil
     */
    public static ScriptTypographyProfile parse(String lineHeights, String tracking) {
        return new ScriptTypographyProfile(table(lineHeights), table(tracking));
    }

    private static Map<String, Float> table(String text) {
        Map<String, Float> result = new HashMap<>();
        for (String part : text == null ? new String[0] : text.split(",")) {
            int colon = part.indexOf(':');
            if (colon > 0) {
                try {
                    float value = Float.parseFloat(part.substring(colon + 1).strip());
                    if (Float.isFinite(value)) {
                        result.put(part.substring(0, colon).strip().toLowerCase(Locale.ROOT), value);
                    }
                } catch (NumberFormatException ex) {
                    // übergangen
                }
            }
        }
        return result;
    }

    /**
     * Schriftsystem eines Zeichens; Ziffern, Satzzeichen und Leerzeichen gehören zu keinem.
     *
     * @param codepoint Codepoint
     * @return Kürzel in Kleinbuchstaben oder leer
     */
    static String script(int codepoint) {
        if (codepoint >= 0x0600 && codepoint <= 0x06FF || codepoint >= 0x0750 && codepoint <= 0x077F
                || codepoint >= 0xFB50 && codepoint <= 0xFDFF || codepoint >= 0xFE70 && codepoint <= 0xFEFF) {
            return "arab";
        }
        if (codepoint >= 0x3040 && codepoint <= 0x30FF || codepoint >= 0x3400 && codepoint <= 0x9FFF
                || codepoint >= 0xF900 && codepoint <= 0xFAFF || codepoint >= 0x20000 && codepoint <= 0x3FFFF) {
            return "han";
        }
        if (codepoint >= 0xAC00 && codepoint <= 0xD7AF || codepoint >= 0x1100 && codepoint <= 0x11FF) {
            return "hang";
        }
        if (codepoint >= 0x0900 && codepoint <= 0x097F) {
            return "deva";
        }
        if (codepoint >= 0x0E00 && codepoint <= 0x0E7F) {
            return "thai";
        }
        return codepoint < 0x0250 && Character.isLetter(codepoint) ? "latn" : "";
    }

    /**
     * Zeilenhöhe für ein Zeichen.
     *
     * @param codepoint Codepoint
     * @return Faktor der Schriftgröße oder {@code 0} ohne Angabe
     */
    public float lineHeight(int codepoint) {
        return lineHeights.getOrDefault(script(codepoint), 0f);
    }

    /**
     * Zusätzliche Laufweite für ein Zeichen.
     *
     * @param codepoint Codepoint
     * @return Abstand in Geviert
     */
    public float trackingOf(int codepoint) {
        return tracking.getOrDefault(script(codepoint), 0f);
    }
}
