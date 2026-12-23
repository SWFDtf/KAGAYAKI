package de.swfdtf.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Maskiert private Angaben in Log- und Fenstertexten während einer Studio-Übertragung ({@code #1385}).
 *
 * <p>Ersetzt absolute Home-Verzeichnisse durch {@code <workspace>} (macOS, Linux und Windows), Werte hinter
 * {@code token}, {@code secret}, {@code password} oder {@code api_key} durch {@code <redacted>} und
 * {@code @spoiler}-Markierungen durch {@code <spoiler>}. Der Filter ist abschaltbar; ausgeschaltet gibt
 * {@link #apply} den Originaltext unverändert zurück.</p>
 */
public final class PrivacyFilter {

    /** Ersatz für das Home-Verzeichnis. */
    public static final String WORKSPACE = "<workspace>";

    /** Ersatz für geheime Werte. */
    public static final String REDACTED = "<redacted>";

    /** Ersatz für {@code @spoiler}-Labels. */
    public static final String SPOILER = "<spoiler>";

    private static final Pattern POSIX_HOME = Pattern.compile("/(?:Users|home)/[^/\\s\"'`]+");
    private static final Pattern WINDOWS_HOME = Pattern.compile("[A-Za-z]:\\\\Users\\\\[^\\\\\\s\"']+");
    private static final Pattern SECRET = Pattern.compile(
            "(?i)\\b(token|secret|password|api[_-]?key)\\b(\\s*[=:]\\s*)\\S+");
    private static final Pattern SPOILER_LABEL = Pattern.compile("@spoiler\\s+\\S+");

    private final String homeDirectory;
    private boolean enabled;

    /**
     * Erzeugt einen ausgeschalteten Filter für das angegebene Home-Verzeichnis.
     *
     * @param homeDirectory exakter Home-Pfad, der zusätzlich ersetzt wird; {@code null} oder leer für keinen
     */
    public PrivacyFilter(String homeDirectory) {
        this.homeDirectory = homeDirectory == null || homeDirectory.isBlank() ? null : homeDirectory;
    }

    /** Erzeugt einen ausgeschalteten Filter für das Home-Verzeichnis des Benutzers. */
    public PrivacyFilter() {
        this(System.getProperty("user.home"));
    }

    /**
     * Schaltet den Filter ein oder aus.
     *
     * @param on {@code true} zum Maskieren
     */
    public void setEnabled(boolean on) {
        this.enabled = on;
    }

    /**
     * Liefert, ob der Filter maskiert.
     *
     * @return {@code true} wenn aktiv
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Maskiert einen Text, wenn der Filter aktiv ist.
     *
     * @param text Originaltext, {@code null} bleibt {@code null}
     * @return maskierter oder unveränderter Text
     */
    public String apply(String text) {
        if (!enabled || text == null || text.isEmpty()) {
            return text;
        }
        String out = text;
        if (homeDirectory != null) {
            out = out.replace(homeDirectory, WORKSPACE);
        }
        out = replace(POSIX_HOME, out, WORKSPACE);
        out = replace(WINDOWS_HOME, out, WORKSPACE);
        out = SECRET.matcher(out).replaceAll("$1$2" + REDACTED);
        out = replace(SPOILER_LABEL, out, "@spoiler " + SPOILER);
        return out;
    }

    private static String replace(Pattern pattern, String text, String replacement) {
        return pattern.matcher(text).replaceAll(Matcher.quoteReplacement(replacement));
    }
}
