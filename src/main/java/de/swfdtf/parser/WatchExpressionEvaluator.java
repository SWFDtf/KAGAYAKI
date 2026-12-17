package de.swfdtf.parser;

import de.swfdtf.state.PersistentAccess;
import de.swfdtf.state.StateStore;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Persistente Watch-Ausdrücke mit Typ- und Objektbaum-Inspektion ({@code #1241}). Die Liste bleibt über alle
 * Pause- und Step-Ereignisse erhalten; ein fehlerhafter Ausdruck liefert eine Inline-Diagnose statt einer
 * Exception. An den Debugger gehängt wird er mit
 * {@code debugger.addPauseListener(r -> watches.evaluate(r.getStateStore(), r.getPersistentAccess()))}.
 */
public final class WatchExpressionEvaluator {

    private static final int MAX_DEPTH = 4;
    private static final int MAX_CHILDREN = 100;

    /**
     * Knoten des Objektbaums.
     *
     * @param name     Name, Schlüssel oder Index
     * @param type     einfacher Typname
     * @param value    Kurzdarstellung
     * @param children Elemente, Einträge oder Felder
     */
    public record WatchNode(String name, String type, String value, List<WatchNode> children) {
    }

    /**
     * Ergebnis eines Watch-Ausdrucks.
     *
     * @param expression Ausdruck
     * @param value      Wert ({@code null} bei Fehler)
     * @param tree       Objektbaum ({@code null} bei Fehler)
     * @param diagnostic Fehlermeldung oder {@code null}
     */
    public record WatchResult(String expression, Object value, WatchNode tree, String diagnostic) {

        /**
         * Ob die Auswertung gelang.
         *
         * @return {@code true} ohne Diagnose
         */
        public boolean ok() {
            return diagnostic == null;
        }
    }

    private final List<String> expressions = new ArrayList<>();
    private List<WatchResult> results = List.of();

    /** Erzeugt eine leere Watch-Liste. */
    public WatchExpressionEvaluator() {
    }

    /**
     * Fügt einen Ausdruck hinzu.
     *
     * @param expression vJava-Ausdruck
     */
    public synchronized void add(String expression) {
        expressions.add(Objects.requireNonNull(expression, "expression"));
    }

    /**
     * Entfernt einen Ausdruck.
     *
     * @param expression Ausdruck
     * @return {@code true}, wenn vorhanden
     */
    public synchronized boolean remove(String expression) {
        return expressions.remove(expression);
    }

    /**
     * Liefert die Ergebnisse der letzten Auswertung.
     *
     * @return Ergebnisse in Eintragsreihenfolge
     */
    public synchronized List<WatchResult> results() {
        return results;
    }

    /**
     * Wertet alle Ausdrücke aus.
     *
     * @param state      Variablen
     * @param persistent persistente Werte oder {@code null}
     * @return Ergebnisse in Eintragsreihenfolge
     */
    public synchronized List<WatchResult> evaluate(StateStore state, PersistentAccess persistent) {
        List<WatchResult> out = new ArrayList<>(expressions.size());
        for (String expression : expressions) {
            try {
                Object value = ConditionEvaluator.evaluate(expression, state, persistent);
                String unknown = value == null ? unknownRoot(expression, state, persistent) : null;
                out.add(unknown != null
                        ? new WatchResult(expression, null, null, "Unbekannte Variable: " + unknown)
                        : new WatchResult(expression, value,
                                inspect(expression, value, 0, new IdentityHashMap<>()), null));
            } catch (RuntimeException | StackOverflowError e) {
                out.add(new WatchResult(expression, null, null, String.valueOf(e.getMessage())));
            }
        }
        results = List.copyOf(out);
        return results;
    }

    private static String unknownRoot(String expression, StateStore state, PersistentAccess persistent) {
        String text = expression.trim();
        int start = text.startsWith("$") ? 1 : 0;
        int end = start;
        while (end < text.length() && Character.isJavaIdentifierPart(text.charAt(end))) {
            end++;
        }
        String name = text.substring(start, end);
        if (name.isEmpty() || !Character.isJavaIdentifierStart(name.charAt(0))
                || List.of("state", "persistent", "Math", "null", "None").contains(name)
                || state != null && (state.has(name) || state.has("$" + name))
                || persistent != null && persistent.has(name)) {
            return null;
        }
        return name;
    }

    private static WatchNode inspect(String name, Object value, int depth, Map<Object, Boolean> path) {
        if (value == null) {
            return new WatchNode(name, "null", "null", List.of());
        }
        String type = value.getClass().getSimpleName();
        if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean
                || value instanceof Character || value instanceof Enum<?>) {
            return new WatchNode(name, type, value.toString(), List.of());
        }
        if (path.containsKey(value)) {
            return new WatchNode(name, type, "<Zyklus>", List.of());
        }
        if (depth >= MAX_DEPTH) {
            return new WatchNode(name, type, "…", List.of());
        }
        path.put(value, true);
        Map<String, Object> members = members(value);
        List<WatchNode> children = new ArrayList<>(members.size());
        members.forEach((k, v) -> children.add(inspect(k, v, depth + 1, path)));
        path.remove(value);
        return new WatchNode(name, type, type + "[" + children.size() + "]", List.copyOf(children));
    }

    private static Map<String, Object> members(Object value) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.entrySet().stream().limit(MAX_CHILDREN)
                    .forEach(e -> out.put(String.valueOf(e.getKey()), e.getValue()));
        } else if (value instanceof Iterable<?> iterable) {
            int i = 0;
            for (Object element : iterable) {
                if (i >= MAX_CHILDREN) {
                    break;
                }
                out.put("[" + i++ + "]", element);
            }
        } else if (value.getClass().getModule().getName() == null
                || !value.getClass().getModule().getName().startsWith("java.")) {
            for (Field field : value.getClass().getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic() && field.trySetAccessible()) {
                    try {
                        out.put(field.getName(), field.get(value));
                    } catch (IllegalAccessException e) {
                        out.put(field.getName(), "<nicht lesbar>");
                    }
                }
            }
        }
        return out;
    }
}
