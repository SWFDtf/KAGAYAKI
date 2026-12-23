package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Snapshot-Diff-Inspektor ({@code #1199}): vergleicht zwei verschachtelte Momentaufnahmen und liefert jede abweichende
 * Stelle als pfadgenauen Eintrag. Verschachtelte {@link Map}s werden mit Punkt-Pfaden durchlaufen, alle anderen Werte
 * mit {@link Objects#deepEquals(Object, Object)} verglichen (Arrays inhaltlich, Gleitkommawerte über ihre Bits).
 */
public final class StateDiffInspector {

    /**
     * Ein abweichender Wert.
     *
     * @param path Punkt-Pfad zum Wert, etwa {@code pos.x}
     * @param before Wert in der ersten Momentaufnahme ({@code null}, wenn der Schlüssel fehlt)
     * @param after Wert in der zweiten Momentaufnahme ({@code null}, wenn der Schlüssel fehlt)
     */
    public record Change(String path, Object before, Object after) {
    }

    private StateDiffInspector() {
    }

    /**
     * Vergleicht zwei Momentaufnahmen.
     *
     * @param before erste Momentaufnahme
     * @param after zweite Momentaufnahme
     * @return abweichende Stellen, sortiert nach Pfad; leer bei identischen Zuständen
     */
    public static List<Change> diff(Map<?, ?> before, Map<?, ?> after) {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        List<Change> changes = new ArrayList<>();
        compareMaps("", before, after, changes);
        return changes;
    }

    private static void compareMaps(String prefix, Map<?, ?> before, Map<?, ?> after, List<Change> out) {
        Set<String> keys = new TreeSet<>();
        for (Object k : before.keySet()) {
            keys.add(String.valueOf(k));
        }
        for (Object k : after.keySet()) {
            keys.add(String.valueOf(k));
        }
        for (String key : keys) {
            String path = prefix.isEmpty() ? key : prefix + "." + key;
            boolean inBefore = before.containsKey(key);
            boolean inAfter = after.containsKey(key);
            Object a = before.get(key);
            Object b = after.get(key);
            if (inBefore && inAfter && a instanceof Map<?, ?> ma && b instanceof Map<?, ?> mb) {
                compareMaps(path, ma, mb, out);
            } else if (inBefore != inAfter || !Objects.deepEquals(a, b)) {
                out.add(new Change(path, a, b));
            }
        }
    }
}
