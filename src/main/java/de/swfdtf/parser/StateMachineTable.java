package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Zustandsautomat aus Übergangszeilen {@code zustand -> ereignis -> nächster} als Sprungtabelle (Ziel {@code #1176}).
 *
 * <p>Die Tabelle {@code [Zustand][Ereignis]} enthält den Folgezustand oder {@link #NO_TRANSITION}. Der Linter
 * meldet im Strict-Modus jeden Ereignisablauf, der an einem undeklarierten Übergang scheitert, bereits vor der
 * Laufzeit. Eine vJava-Schlüsselwort-Syntax ist nicht enthalten; die Zeilen werden direkt aus Text gelesen.
 */
final class StateMachineTable {

    /** Kennzeichnet einen Übergang, der nicht deklariert ist. */
    static final int NO_TRANSITION = -1;

    /**
     * Linterbefund.
     *
     * @param code Fehlercode, etwa {@code FSM_UNDECLARED_TRANSITION}
     * @param message menschenlesbare Meldung mit Zustand und Ereignis
     */
    record Diagnostic(String code, String message) {
    }

    private final List<String> states;
    private final List<String> events;
    private final int[][] jump;

    private StateMachineTable(List<String> states, List<String> events, int[][] jump) {
        this.states = List.copyOf(states);
        this.events = List.copyOf(events);
        this.jump = jump;
    }

    /**
     * Liest die Übergangszeilen. Leere Zeilen und Zeilen mit {@code #} sind Kommentare.
     *
     * @param text Quelltext der Übergänge
     * @return Sprungtabelle
     * @throws IllegalArgumentException bei malformed Zeilen oder widersprüchlichen Übergängen
     */
    static StateMachineTable parse(String text) {
        Set<String> states = new LinkedHashSet<>();
        Set<String> events = new LinkedHashSet<>();
        Map<String, String> transitions = new LinkedHashMap<>();
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\\s*->\\s*");
            if (parts.length != 3 || parts[0].isEmpty() || parts[1].isEmpty() || parts[2].isEmpty()) {
                throw new IllegalArgumentException("Zeile " + (i + 1) + " ist kein Übergang: " + line);
            }
            String key = parts[0] + "\u0000" + parts[1];
            String previous = transitions.putIfAbsent(key, parts[2]);
            if (previous != null && !previous.equals(parts[2])) {
                throw new IllegalArgumentException("Zeile " + (i + 1) + " widerspricht einem früheren Übergang: "
                        + parts[0] + " -> " + parts[1]);
            }
            states.add(parts[0]);
            states.add(parts[2]);
            events.add(parts[1]);
        }
        List<String> stateList = new ArrayList<>(states);
        List<String> eventList = new ArrayList<>(events);
        int[][] table = new int[stateList.size()][eventList.size()];
        for (int[] row : table) {
            Arrays.fill(row, NO_TRANSITION);
        }
        for (Map.Entry<String, String> entry : transitions.entrySet()) {
            String[] key = entry.getKey().split("\u0000", 2);
            table[stateList.indexOf(key[0])][eventList.indexOf(key[1])] = stateList.indexOf(entry.getValue());
        }
        return new StateMachineTable(stateList, eventList, table);
    }

    /**
     * Liefert den Folgezustand oder {@code null}, wenn der Übergang nicht deklariert ist.
     *
     * @param state aktueller Zustand
     * @param event Ereignis
     * @return Folgezustand oder {@code null}
     */
    String next(String state, String event) {
        int s = states.indexOf(state);
        int e = events.indexOf(event);
        if (s < 0 || e < 0 || jump[s][e] == NO_TRANSITION) {
            return null;
        }
        return states.get(jump[s][e]);
    }

    /**
     * Liefert die Sprungtabelle als Kopie, Zeilen sind Zustände, Spalten Ereignisse in Deklarationsreihenfolge.
     *
     * @return Kopie der Tabelle
     */
    int[][] jumpTable() {
        int[][] copy = new int[jump.length][];
        for (int i = 0; i < jump.length; i++) {
            copy[i] = jump[i].clone();
        }
        return copy;
    }

    /**
     * Liefert die Zustände in Deklarationsreihenfolge.
     *
     * @return Zustände
     */
    List<String> states() {
        return states;
    }

    /**
     * Statische Prüfung eines Ereignisablaufs ab einem Startzustand. Im Strict-Modus wird jeder undeklarierte
     * Übergang gemeldet; im permissiven Modus gibt es keine statischen Befunde.
     *
     * @param start Startzustand
     * @param plannedEvents geplante Ereignisse in Reihenfolge
     * @param strict Strict-Modus
     * @return Befunde, leer wenn der Ablauf gültig ist
     */
    List<Diagnostic> lint(String start, List<String> plannedEvents, boolean strict) {
        List<Diagnostic> findings = new ArrayList<>();
        if (!strict) {
            return findings;
        }
        if (!states.contains(start)) {
            findings.add(new Diagnostic("FSM_UNKNOWN_STATE", "Startzustand nicht deklariert: " + start));
            return findings;
        }
        String current = start;
        for (String event : plannedEvents) {
            String next = next(current, event);
            if (next == null) {
                findings.add(new Diagnostic("FSM_UNDECLARED_TRANSITION",
                        "Unerlaubter Übergang: " + current + " -> " + event));
                return findings;
            }
            current = next;
        }
        return findings;
    }

    /**
     * Laufzeitinstanz mit Hooks. Ein Ereignis ruft zuerst {@code onExit} des alten und danach {@code onEnter} des
     * neuen Zustands auf.
     */
    static final class Runner {
        private final StateMachineTable table;
        private final boolean strict;
        private final Consumer<String> onEnter;
        private final Consumer<String> onExit;
        private String current;

        /**
         * Erzeugt eine Instanz im Startzustand.
         *
         * @param table Sprungtabelle
         * @param start Startzustand
         * @param strict bei {@code true} wirft {@link #fire(String)} bei undeklarierten Übergängen
         * @param onEnter Hook beim Betreten eines Zustands
         * @param onExit Hook beim Verlassen eines Zustands
         */
        Runner(StateMachineTable table, String start, boolean strict,
               Consumer<String> onEnter, Consumer<String> onExit) {
            if (!table.states.contains(start)) {
                throw new IllegalArgumentException("Startzustand nicht deklariert: " + start);
            }
            this.table = table;
            this.strict = strict;
            this.onEnter = onEnter;
            this.onExit = onExit;
            this.current = start;
        }

        /**
         * Liefert den aktuellen Zustand.
         *
         * @return Zustand
         */
        String state() {
            return current;
        }

        /**
         * Verarbeitet ein Ereignis. Ohne deklarierten Übergang bleibt der Zustand bei permissivem Modus unverändert.
         *
         * @param event Ereignis
         * @throws IllegalStateException im Strict-Modus bei undeklariertem Übergang
         */
        void fire(String event) {
            String next = table.next(current, event);
            if (next == null) {
                if (strict) {
                    throw new IllegalStateException("Unerlaubter Übergang: " + current + " -> " + event);
                }
                return;
            }
            onExit.accept(current);
            current = next;
            onEnter.accept(current);
        }
    }
}
