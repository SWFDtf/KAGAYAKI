package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Snippet mit Tab-Stopps und gespiegelten Platzhaltern ({@code #1261}).
 *
 * <p>Vorlagen verwenden {@code $1}, {@code ${1:Vorgabe}} und {@code $0} (Endposition). Alle Vorkommen derselben
 * Nummer sind verknüpft: eine Änderung an einem wirkt synchron auf alle.</p>
 */
public final class SnippetSession {

    /** Eingebaute Kürzel. */
    public static final Map<String, String> TEMPLATES = Map.of(
            "menu", "menu \"${1:Frage}\":\n    \"${2:Antwort}\":\n        # Auswahl zu $1\n        jump ${3:ziel}\n$0",
            "choice", "\"${1:Antwort}\":\n    # $1\n    jump ${2:ziel}\n$0",
            "parallel", "parallel:\n    show ${1:figur} at ${2:center}\n    hide $1\n$0",
            "screen", "screen ${1:name}:\n    # Screen $1\n    text \"${2:Inhalt}\"\n$0");

    private static final Pattern STOP = Pattern.compile("\\$(?:(\\d+)|\\{(\\d+)(?::([^}]*))?})");

    private static final class Range {
        private final int number;
        private int start;
        private int end;

        Range(int number, int start, int end) {
            this.number = number;
            this.start = start;
            this.end = end;
        }
    }

    private final List<Range> ranges = new ArrayList<>();
    private final List<Integer> order = new ArrayList<>();
    private String text;
    private int current;

    private SnippetSession(String text) {
        this.text = text;
    }

    /**
     * Fügt ein Snippet ein; die Einrückung der Einfügezeile wird übernommen.
     *
     * @param document Text
     * @param from     Beginn des zu ersetzenden Kürzels
     * @param to       Ende des Kürzels
     * @param template Vorlage
     * @return Sitzung; {@link #text()} enthält das neue Dokument
     */
    public static SnippetSession expand(String document, int from, int to, String template) {
        int lineStart = document.lastIndexOf('\n', from - 1) + 1;
        String indent = document.substring(lineStart, lineStart + ScriptOutline.indentOf(
                document.substring(lineStart, from)));
        String body = template.replace("\n$0", "$0").replace("\n", "\n" + indent);
        Map<Integer, String> defaults = new TreeMap<>();
        Matcher scan = STOP.matcher(body);
        while (scan.find()) {
            if (scan.group(3) != null) {
                defaults.put(Integer.parseInt(scan.group(2)), scan.group(3));
            }
        }
        StringBuilder out = new StringBuilder(document.substring(0, from));
        SnippetSession session = new SnippetSession("");
        Matcher m = STOP.matcher(body);
        int last = 0;
        while (m.find()) {
            out.append(body, last, m.start());
            int number = Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(2));
            String value = defaults.getOrDefault(number, "");
            session.ranges.add(new Range(number, out.length(), out.length() + value.length()));
            out.append(value);
            last = m.end();
        }
        out.append(body.substring(last)).append(document.substring(to));
        session.text = out.toString();
        session.ranges.stream().map(r -> r.number).distinct()
                .sorted(Comparator.comparingInt(n -> n == 0 ? Integer.MAX_VALUE : n))
                .forEach(session.order::add);
        return session;
    }

    /**
     * Liefert das Dokument mit dem eingefügten Snippet.
     *
     * @return Text
     */
    public String text() {
        return text;
    }

    /**
     * Liefert die Nummer des aktiven Tab-Stopps.
     *
     * @return Nummer ({@code 0} = Endposition), {@code -1} ohne Stopps
     */
    public int activeStop() {
        return current < order.size() ? order.get(current) : -1;
    }

    /**
     * Liefert den Bereich des aktiven Stopps (erstes Vorkommen).
     *
     * @return {@code {start, ende}} oder leer
     */
    public Optional<int[]> selection() {
        return ranges.stream().filter(r -> r.number == activeStop()).findFirst()
                .map(r -> new int[] {r.start, r.end});
    }

    /**
     * Liefert alle Bereiche einer Nummer.
     *
     * @param number Tab-Stopp
     * @return je {@code {start, ende}}
     */
    public List<int[]> ranges(int number) {
        return ranges.stream().filter(r -> r.number == number).map(r -> new int[] {r.start, r.end}).toList();
    }

    /**
     * Springt zum nächsten Stopp.
     *
     * @return {@code false}, wenn die Sitzung damit beendet ist (Endposition erreicht oder keine weiteren)
     */
    public boolean next() {
        current++;
        return current < order.size() && order.get(current) != 0;
    }

    /**
     * Ersetzt einen Bereich innerhalb eines aktiven Platzhalters und spiegelt den neuen Wert.
     *
     * @param from  Beginn
     * @param to    Ende
     * @param value Einfügung
     * @return neue Cursorposition oder leer, wenn der Bereich außerhalb des aktiven Stopps liegt
     */
    public Optional<Integer> edit(int from, int to, String value) {
        Range hit = ranges.stream()
                .filter(r -> r.number == activeStop() && from >= r.start && to <= r.end).findFirst().orElse(null);
        if (hit == null) {
            return Optional.empty();
        }
        String updated = text.substring(hit.start, from) + value + text.substring(to, hit.end);
        int caretInside = from - hit.start + value.length();
        List<Range> sorted = new ArrayList<>(ranges);
        sorted.sort(Comparator.comparingInt(r -> r.start));
        StringBuilder out = new StringBuilder();
        int copied = 0;
        for (Range r : sorted) {
            out.append(text, copied, r.start);
            copied = r.end;
            boolean mirrored = r.number == hit.number;
            String content = mirrored ? updated : text.substring(r.start, r.end);
            r.start = out.length();
            out.append(content);
            r.end = out.length();
        }
        text = out.append(text.substring(copied)).toString();
        return Optional.of(hit.start + caretInside);
    }
}
