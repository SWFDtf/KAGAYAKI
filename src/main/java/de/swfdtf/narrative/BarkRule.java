package de.swfdtf.narrative;

import java.util.Objects;
import java.util.Set;

/**
 * Regel der kontextsensitiven Bark-Datenbank ({@code #4224}). {@code null} bzw. {@code -1} bedeutet „beliebig“.
 *
 * @param id             eindeutige Regel-ID
 * @param line           Bark-/Ambient-Zeile
 * @param priority       Priorität (höher gewinnt)
 * @param location       geforderter Ort oder {@code null}
 * @param weather        gefordertes Wetter oder {@code null}
 * @param fromMinute     Beginn des Tageszeitfensters in Minuten {@code [0, 1440)} oder {@code -1}
 * @param toMinute       Ende (exklusiv) des Tageszeitfensters; über Mitternacht erlaubt ({@code from > to})
 * @param requiredParty  Charaktere, die in der Gruppe sein müssen
 * @param requiredFlags  Story-Flags, die gesetzt sein müssen
 * @param forbiddenFlags Story-Flags, die nicht gesetzt sein dürfen
 */
public record BarkRule(String id, String line, int priority, String location, String weather,
                       int fromMinute, int toMinute, Set<String> requiredParty, Set<String> requiredFlags,
                       Set<String> forbiddenFlags) {

    /** Minuten pro Tag. */
    public static final int MINUTES_PER_DAY = 1440;

    /** Prüft und kopiert die Komponenten. */
    public BarkRule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(line, "line");
        requiredParty = Set.copyOf(requiredParty == null ? Set.of() : requiredParty);
        requiredFlags = Set.copyOf(requiredFlags == null ? Set.of() : requiredFlags);
        forbiddenFlags = Set.copyOf(forbiddenFlags == null ? Set.of() : forbiddenFlags);
        boolean anyTime = fromMinute == -1 && toMinute == -1;
        if (!anyTime && (fromMinute < 0 || fromMinute >= MINUTES_PER_DAY || toMinute < 0
                || toMinute > MINUTES_PER_DAY || fromMinute == toMinute)) {
            throw new IllegalArgumentException("ungültiges Zeitfenster " + fromMinute + ".." + toMinute);
        }
    }

    /**
     * Erzeugt eine Regel ohne Kriterien (nur Priorität).
     *
     * @param id       Regel-ID
     * @param line     Zeile
     * @param priority Priorität
     * @return Regel, die in jedem Kontext passt
     */
    public static BarkRule any(String id, String line, int priority) {
        return new BarkRule(id, line, priority, null, null, -1, -1, Set.of(), Set.of(), Set.of());
    }

    /**
     * Prüft, ob die Regel ein Tageszeitfenster hat.
     *
     * @return {@code true}, falls ein Fenster gesetzt ist
     */
    public boolean hasTimeWindow() {
        return fromMinute >= 0;
    }

    /**
     * Prüft, ob eine Minute im Tageszeitfenster liegt.
     *
     * @param minute Minute des Tages
     * @return {@code true}, falls ohne Fenster oder innerhalb
     */
    public boolean timeMatches(int minute) {
        if (!hasTimeWindow()) {
            return true;
        }
        return fromMinute < toMinute ? minute >= fromMinute && minute < toMinute
                : minute >= fromMinute || minute < toMinute;
    }

    /**
     * Spezifität = Anzahl der gesetzten Kriterien (Ort, Wetter, Zeit, je Gruppenmitglied, je Flag).
     *
     * @return Spezifität
     */
    public int specificity() {
        return (location != null ? 1 : 0) + (weather != null ? 1 : 0) + (hasTimeWindow() ? 1 : 0)
                + requiredParty.size() + requiredFlags.size() + forbiddenFlags.size();
    }

    /**
     * Best-Match-Score: Priorität dominiert, Spezifität entscheidet bei gleicher Priorität.
     *
     * @return Score
     */
    public long score() {
        return (long) priority * 1024L + specificity();
    }
}
