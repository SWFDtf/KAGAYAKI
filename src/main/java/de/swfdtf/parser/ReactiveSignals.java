package de.swfdtf.parser;

import de.swfdtf.state.PersistentAccess;
import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Abgeleitete Werte {@code signal $hpRatio = $hp / $maxHp} mit Abhängigkeits-DAG ({@code #1118}). Änderungen
 * laufen über {@link #set(String, Object)} und werden in einem Durchlauf topologisch weitergereicht; jedes
 * betroffene Signal wird genau einmal berechnet. Nicht threadsicher.
 */
public final class ReactiveSignals {

    private static final Pattern DECLARATION = Pattern.compile("^\\s*signal\\s+\\$(\\w+)\\s*=\\s*(.+?)\\s*$");
    private static final Pattern REFERENCE = Pattern.compile("\"(?:[^\"\\\\]|\\\\.)*\"|\\$(\\w+)");

    /** Fehler im Signalgraphen mit stabilem Code. */
    public static final class SignalException extends IllegalArgumentException {
        /** Serialisierungsversion. */
        private static final long serialVersionUID = 1L;
        /** Fehlercode. */
        private final String code;

        SignalException(String code, String message) {
            super(code + ": " + message);
            this.code = code;
        }

        /**
         * Liefert den Fehlercode ({@code CYCLIC_SIGNAL_GRAPH}, {@code DUPLICATE_SIGNAL}, {@code INVALID_SIGNAL},
         * {@code READONLY_SIGNAL}).
         *
         * @return Code
         */
        public String code() {
            return code;
        }
    }

    private record Signal(String expression, Set<String> dependencies) {
    }

    private final StateStore state;
    private final PersistentAccess persistent;
    private final Map<String, Signal> signals = new LinkedHashMap<>();
    private final List<String> order = new ArrayList<>();
    private final List<String> evaluations = new ArrayList<>();

    /**
     * Liest die Deklarationen, prüft den Graphen und berechnet alle Signale einmal.
     *
     * @param declarations Zeilen {@code signal $name = ausdruck}
     * @param state        Zustand mit den Quellvariablen; Signalwerte werden dort abgelegt
     * @param persistent   persistenter Speicher für die Auswertung (darf {@code null} sein)
     * @throws SignalException bei Zyklen, Duplikaten oder Syntaxfehlern
     */
    public ReactiveSignals(List<String> declarations, StateStore state, PersistentAccess persistent) {
        this.state = state;
        this.persistent = persistent;
        for (String line : declarations) {
            Matcher m = DECLARATION.matcher(line);
            if (!m.matches()) {
                throw new SignalException("INVALID_SIGNAL", line);
            }
            Set<String> deps = new LinkedHashSet<>();
            StringBuilder expression = new StringBuilder();
            Matcher r = REFERENCE.matcher(m.group(2));
            while (r.find()) {
                if (r.group(1) != null) {
                    deps.add(r.group(1));
                }
                r.appendReplacement(expression, Matcher.quoteReplacement(r.group(1) != null ? r.group(1)
                        : r.group()));
            }
            r.appendTail(expression);
            if (signals.put(m.group(1), new Signal(expression.toString(), deps)) != null) {
                throw new SignalException("DUPLICATE_SIGNAL", m.group(1));
            }
        }
        Set<String> done = new HashSet<>();
        List<String> path = new ArrayList<>();
        for (String name : signals.keySet()) {
            visit(name, done, path);
        }
        order.forEach(this::evaluate);
    }

    private void visit(String name, Set<String> done, List<String> path) {
        if (done.contains(name) || !signals.containsKey(name)) {
            return;
        }
        if (path.contains(name)) {
            throw new SignalException("CYCLIC_SIGNAL_GRAPH",
                    String.join(" -> ", path.subList(path.indexOf(name), path.size())) + " -> " + name);
        }
        path.add(name);
        for (String dep : signals.get(name).dependencies()) {
            visit(dep, done, path);
        }
        path.remove(path.size() - 1);
        done.add(name);
        order.add(name);
    }

    /**
     * Schreibt eine Quellvariable und aktualisiert alle davon abhängigen Signale.
     *
     * @param variable Name ohne {@code $}
     * @param value    neuer Wert
     * @throws SignalException wenn {@code variable} selbst ein Signal ist
     */
    public void set(String variable, Object value) {
        if (signals.containsKey(variable)) {
            throw new SignalException("READONLY_SIGNAL", variable);
        }
        state.set(variable, value);
        Set<String> dirty = new HashSet<>(Set.of(variable));
        for (String name : order) {
            if (signals.get(name).dependencies().stream().anyMatch(dirty::contains)) {
                evaluate(name);
                dirty.add(name);
            }
        }
    }

    private void evaluate(String name) {
        evaluations.add(name);
        state.set(name, ConditionEvaluator.evaluate(signals.get(name).expression(), state, persistent));
    }

    /**
     * Protokoll aller Neuberechnungen in Ausführungsreihenfolge (Diagnose).
     *
     * @return unveränderliche Kopie
     */
    public List<String> evaluations() {
        return List.copyOf(evaluations);
    }
}
