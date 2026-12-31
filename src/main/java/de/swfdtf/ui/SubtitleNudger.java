package de.swfdtf.ui;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Verschiebt Zeitmarken in {@code .srt}-, {@code .vtt}- und {@code .ass}-Text ({@code #2194}); alles andere bleibt
 * Zeichen für Zeichen erhalten.
 */
public final class SubtitleNudger {

    private static final Pattern STAMP = Pattern.compile("(?:(\\d+):)?(\\d{1,2}):(\\d{2})([,.])(\\d{2,3})(?!\\d)");
    private static final Pattern CUE_LINE = Pattern.compile("(?m)^(?:[^\\n]*-->[^\\n]*|Dialogue:[^\\n]*)$");

    private SubtitleNudger() {
    }

    /**
     * Verschiebt ausgewählte Einträge.
     *
     * @param text     Untertiteldatei
     * @param offsetMs Verschiebung, negativ früher
     * @param first    erster Eintrag, ab 0
     * @param last     letzter Eintrag, einschließlich
     * @return geänderter Text; Zeiten unter null bleiben bei null
     */
    public static String shift(String text, long offsetMs, int first, int last) {
        Matcher line = CUE_LINE.matcher(text);
        StringBuilder out = new StringBuilder();
        for (int index = 0; line.find(); index++) {
            String value = line.group();
            if (index >= first && index <= last) {
                value = shiftLine(value, offsetMs);
            }
            line.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        line.appendTail(out);
        return out.toString();
    }

    private static String shiftLine(String line, long offsetMs) {
        // Nur Start und Ende: bei ASS kann der Dialogtext selbst Zeiten enthalten.
        Matcher stamp = STAMP.matcher(line);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < 2 && stamp.find(); i++) {
            int digits = stamp.group(5).length();
            long ms = Long.parseLong(stamp.group(5)) * (digits == 2 ? 10 : 1)
                    + 1000 * Long.parseLong(stamp.group(3)) + 60_000 * Long.parseLong(stamp.group(2))
                    + (stamp.group(1) == null ? 0 : 3_600_000 * Long.parseLong(stamp.group(1)));
            ms = Math.max(0, ms + offsetMs);
            if (digits == 2) {
                ms = (ms + 5) / 10 * 10;
            }
            String hours = "";
            if (stamp.group(1) != null || ms >= 3_600_000) {
                int width = stamp.group(1) == null ? 2 : stamp.group(1).length();
                hours = String.format(Locale.ROOT, "%0" + width + "d:", ms / 3_600_000);
            }
            String moved = hours + String.format(Locale.ROOT, "%02d:%02d%s%0" + digits + "d", ms / 60_000 % 60,
                    ms / 1000 % 60, stamp.group(4), digits == 2 ? ms % 1000 / 10 : ms % 1000);
            stamp.appendReplacement(out, moved);
        }
        stamp.appendTail(out);
        return out.toString();
    }
}
