package de.swfdtf.tools;

import com.google.gson.GsonBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Historie der Zustandsänderungen zwischen Debugger-Schritten als aufklappbarer Delta-Baum ({@code #1296}).
 *
 * <p>Jeder Schritt speichert nur die gegenüber dem vorherigen Schritt geänderten Schlüssel; verschachtelte
 * Maps und Schlüssel mit Punkten werden zu Teilbäumen.</p>
 */
public final class StateWatchHistory {

    /** Änderungsart mit Anzeigefarbe. */
    public enum Change {
        /** Neu (grün). */
        ADDED("green"),
        /** Geändert (gelb). */
        MODIFIED("yellow"),
        /** Entfernt (rot). */
        REMOVED("red");

        private final String color;

        Change(String color) {
            this.color = color;
        }

        /**
         * Anzeigefarbe.
         *
         * @return Farbname
         */
        public String color() {
            return color;
        }
    }

    /** Knoten des Delta-Baums. */
    public static final class Node {
        private final Map<String, Node> children = new TreeMap<>();
        private Change change;
        private Object before;
        private Object after;
        private boolean expanded = true;

        private Node() {
        }

        /**
         * Unterknoten.
         *
         * @return Name auf Knoten
         */
        public Map<String, Node> children() {
            return java.util.Collections.unmodifiableMap(children);
        }

        /**
         * Änderungsart eines Blatts.
         *
         * @return Art oder {@code null} bei reinen Gruppenknoten
         */
        public Change change() {
            return change;
        }

        /**
         * Klappt den Knoten auf oder zu.
         *
         * @param open {@code true} = aufgeklappt
         */
        public void setExpanded(boolean open) {
            expanded = open;
        }
    }

    private final List<Integer> steps = new ArrayList<>();
    private final List<Node> deltas = new ArrayList<>();
    private final List<String> json = new ArrayList<>();
    private Map<String, Object> previous = Map.of();
    private final StateSnapshotDiffService differ = new StateSnapshotDiffService();

    /** Erzeugt eine leere Historie. */
    public StateWatchHistory() {
    }

    /**
     * Speichert den Zustand nach einem Debugger-Schritt.
     *
     * @param step     Schrittnummer
     * @param snapshot vollständiger Zustand
     */
    public void record(int step, Map<String, Object> snapshot) {
        Map<String, Object> flat = new LinkedHashMap<>();
        flatten("", snapshot, flat);
        StateSnapshotDiffService.StateDiff diff = differ.diff(previous, flat);
        Node root = new Node();
        diff.added().forEach((k, v) -> insert(root, k, Change.ADDED, null, v));
        diff.removed().forEach((k, v) -> insert(root, k, Change.REMOVED, v, null));
        diff.modified().forEach((k, v) -> insert(root, k, Change.MODIFIED, v.beforeValue(), v.afterValue()));
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("step", step);
        entry.put("added", diff.added());
        entry.put("modified", diff.modified());
        entry.put("removed", diff.removed());
        steps.add(step);
        deltas.add(root);
        json.add(new GsonBuilder().serializeNulls().create().toJson(entry));
        previous = flat;
    }

    /**
     * Delta-Baum eines Schritts.
     *
     * @param step Schrittnummer
     * @return Wurzel
     * @throws IllegalArgumentException bei unbekanntem Schritt
     */
    public Node delta(int step) {
        return deltas.get(index(step));
    }

    /**
     * JSON-Diff eines Schritts.
     *
     * @param step Schrittnummer
     * @return JSON-Objekt mit {@code added}, {@code modified}, {@code removed}
     */
    public String toJson(int step) {
        return json.get(index(step));
    }

    /**
     * Textdarstellung des Baums unter Beachtung zugeklappter Knoten.
     *
     * @param step Schrittnummer
     * @return eingerückte Zeilen mit Farbmarke
     */
    public String render(int step) {
        StringBuilder out = new StringBuilder();
        render(delta(step), "", out);
        return out.toString();
    }

    private int index(int step) {
        int i = steps.lastIndexOf(step);
        if (i < 0) {
            throw new IllegalArgumentException("Unbekannter Schritt: " + step);
        }
        return i;
    }

    private static void render(Node node, String indent, StringBuilder out) {
        node.children.forEach((name, child) -> {
            out.append(indent).append(child.children.isEmpty() ? "" : child.expanded ? "v " : "> ").append(name);
            if (child.change != null) {
                out.append(" [").append(child.change.color()).append("] ")
                        .append(child.before).append(" -> ").append(child.after);
            }
            out.append('\n');
            if (child.expanded) {
                render(child, indent + "  ", out);
            }
        });
    }

    private static void insert(Node root, String key, Change change, Object before, Object after) {
        Node node = root;
        for (String part : key.split("\\.")) {
            node = node.children.computeIfAbsent(part, k -> new Node());
        }
        node.change = change;
        node.before = before;
        node.after = after;
    }

    private static void flatten(String prefix, Map<?, ?> map, Map<String, Object> out) {
        map.forEach((key, value) -> {
            if (value instanceof Map<?, ?> nested && !nested.isEmpty()) {
                flatten(prefix + key + ".", nested, out);
            } else if (value instanceof List<?> list) {
                out.put(prefix + key, new ArrayList<Object>(list));
            } else if (value instanceof Map<?, ?>) {
                out.put(prefix + key, Map.of());
            } else {
                out.put(prefix + key, value);
            }
        });
    }
}
