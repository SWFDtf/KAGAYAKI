package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inline-Parser für Timing- und Performance-Marker der Dialogregie ({@code #4247}).
 *
 * <p>Erkannte Marker (klein geschrieben, Leerraum zwischen Wort und Wert beliebig):</p>
 * <ul>
 *   <li>{@code [beat 400ms]} — Pause von 400 ms ({@link Kind#BEAT}, Wert &ge; 0),</li>
 *   <li>{@code [overlap +150ms]} / {@code [overlap -150ms]} — relative Verschiebung des Folgetextes
 *       ({@link Kind#OVERLAP}, Wert mit Vorzeichen; ohne Vorzeichen positiv),</li>
 *   <li>{@code [breath]} — Atempause ({@link Kind#BREATH}),</li>
 *   <li>{@code [cut]} — harter Schnitt/Abbruch der Zeile ({@link Kind#CUT}).</li>
 * </ul>
 *
 * <p>Der bereinigte {@link Result#displayText() Anzeigetext} enthält keinen Marker; der {@link Result#beats()
 * Beat-Track} behält jeden Marker mit seinem Millisekundenwert und der UTF-16-Position im Anzeigetext, an der er
 * greift.</p>
 *
 * <p>Abgrenzung zu vorhandenem Markup: {@code [variable]}-Interpolation und alle anderen Klammerausdrücke
 * (auch fehlerhafte Marker wie {@code [beat abc]}) bleiben unverändert Text. {@code [[} ist wie in vJava das Escape
 * für ein literales {@code [} und öffnet keinen Marker; {@code \[beat 5ms]} schreibt einen literalen Marker (der
 * Backslash entfällt im Anzeigetext).</p>
 */
public final class DialogueBeatTokenizer {

    private static final Pattern MARKER = Pattern.compile(
            "\\[(?:(beat)\\s+(\\d{1,9})ms|(overlap)\\s+([+-]?\\d{1,9})ms|(breath)|(cut))]");

    private DialogueBeatTokenizer() {
    }

    /** Art eines Regie-Markers. */
    public enum Kind {
        /** Pause ({@code [beat Nms]}). */
        BEAT,
        /** Relative Überlappung/Verschiebung ({@code [overlap +Nms]}). */
        OVERLAP,
        /** Atempause ({@code [breath]}). */
        BREATH,
        /** Harter Schnitt ({@code [cut]}). */
        CUT
    }

    /**
     * Ein Marker im Beat-Track.
     *
     * @param kind        Art des Markers
     * @param valueMs     Millisekundenwert mit Vorzeichen ({@code 0} bei {@code breath}/{@code cut})
     * @param textIndex   UTF-16-Position im Anzeigetext, an der der Marker greift
     * @param sourceStart Beginn des Markers im Originaltext
     * @param sourceEnd   Ende (exklusiv) des Markers im Originaltext
     */
    public record Beat(Kind kind, int valueMs, int textIndex, int sourceStart, int sourceEnd) {
    }

    /**
     * Ergebnis der Zerlegung.
     *
     * @param displayText Anzeigetext ohne Steuer-Tags
     * @param beats       Beat-Track in Textreihenfolge
     */
    public record Result(String displayText, List<Beat> beats) {
        /** Kopiert den Beat-Track unveränderlich. */
        public Result {
            beats = List.copyOf(beats);
        }

        /**
         * Summiert alle {@code beat}-Pausen.
         *
         * @return Gesamtpause in Millisekunden
         */
        public long totalBeatMs() {
            long sum = 0;
            for (Beat b : beats) {
                if (b.kind() == Kind.BEAT) {
                    sum += b.valueMs();
                }
            }
            return sum;
        }
    }

    /**
     * Zerlegt einen Fließtext in Anzeigetext und Beat-Track.
     *
     * @param text Dialogtext mit optionalen Markern
     * @return bereinigter Text und Beat-Track
     */
    public static Result tokenize(String text) {
        Objects.requireNonNull(text, "text");
        StringBuilder display = new StringBuilder(text.length());
        List<Beat> beats = new ArrayList<>();
        Matcher m = MARKER.matcher(text);
        int i = 0;
        int n = text.length();
        while (i < n) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < n && text.charAt(i + 1) == '[') {
                int next = i + 1;
                if (m.region(next, n).lookingAt()) {
                    display.append(text, next, m.end());
                    i = m.end();
                } else {
                    display.append('[');
                    i = next + 1;
                }
            } else if (c == '[' && i + 1 < n && text.charAt(i + 1) == '[') {
                display.append("[[");
                i += 2;
            } else if (c == '[' && m.region(i, n).lookingAt()) {
                beats.add(beat(m, display.length(), i));
                i = m.end();
            } else {
                display.append(c);
                i++;
            }
        }
        return new Result(display.toString(), beats);
    }

    /**
     * Liefert nur den bereinigten Anzeigetext.
     *
     * @param text Dialogtext mit optionalen Markern
     * @return Text ohne Marker
     */
    public static String displayText(String text) {
        return tokenize(text).displayText();
    }

    private static Beat beat(Matcher m, int textIndex, int start) {
        if (m.group(1) != null) {
            return new Beat(Kind.BEAT, Integer.parseInt(m.group(2)), textIndex, start, m.end());
        }
        if (m.group(3) != null) {
            String v = m.group(4);
            int value = Integer.parseInt(v.startsWith("+") ? v.substring(1) : v);
            return new Beat(Kind.OVERLAP, value, textIndex, start, m.end());
        }
        return new Beat(m.group(5) != null ? Kind.BREATH : Kind.CUT, 0, textIndex, start, m.end());
    }
}
