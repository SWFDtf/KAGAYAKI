package de.swfdtf.ui;

import java.util.regex.Pattern;

/**
 * Streamer- und Datenschutz-Modus ({@code #1966}): ersetzt Dateipfade und den Benutzernamen durch neutrale Angaben.
 * Ab dem Beginn eines absoluten Pfads fällt der Rest der Zeile weg, damit auch Pfade mit Leerzeichen verschwinden.
 */
public final class StreamerPrivacyMaskMode {

    /** Ersatz für einen Pfad. */
    public static final String PATH = "‹Pfad›";

    /** Ersatz für den Benutzernamen. */
    public static final String USER = "‹Profil›";

    private static final Pattern PATH_START = Pattern.compile(
            "(?i)(?:file:|\\\\\\\\(?=[^\\\\\\s])|(?<![a-z])[a-z]:[\\\\/]|~[\\\\/]"
                    + "|(?<![\\p{L}\\p{N}_./\\\\<])/(?=[^/\\s]))[^\\r\\n]*");

    private StreamerPrivacyMaskMode() {
    }

    /**
     * Maskiert einen Anzeigetext.
     *
     * @param text Text oder {@code null}
     * @return Text ohne Pfade und Benutzernamen
     */
    public static String mask(String text) {
        return mask(text, System.getProperty("user.name"));
    }

    static String mask(String text, String user) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String out = PATH_START.matcher(text).replaceAll(PATH);
        if (user != null && user.length() > 2) {
            out = Pattern.compile("(?i)(?<![\\p{L}\\p{N}])" + Pattern.quote(user) + "(?![\\p{L}\\p{N}])")
                    .matcher(out).replaceAll(USER);
        }
        return out;
    }
}
