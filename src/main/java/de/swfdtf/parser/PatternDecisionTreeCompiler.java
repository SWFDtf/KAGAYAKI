package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Übersetzt geschachtelte Muster in einen DAG-Entscheidungsbaum nach Maranget (Ziel {@code #1209}).
 *
 * <p>Jeder {@link Switch} prüft genau eine Teilposition (Pfad von der Wurzel) und verzweigt nach deren Konstruktor.
 * Nach einem Switch entfällt die Spalte in der Mustermatrix, daher wird jede Teilposition auf jedem Ausführungspfad
 * höchstens einmal inspiziert. Gleiche Teilmatrizen werden geteilt (DAG statt Baum).
 */
final class PatternDecisionTreeCompiler {

    /** Muster: Platzhalter oder Konstruktor mit Unterarmustern. */
    sealed interface Pat permits Wild, Ctor {
    }

    /**
     * Platzhalter-Muster, passt auf jeden Wert.
     */
    record Wild() implements Pat {
    }

    /**
     * Konstruktor-Muster mit Unterarmustern.
     *
     * @param name Konstruktorname
     * @param args Unterarmuster
     */
    record Ctor(String name, List<Pat> args) implements Pat {
        /**
         * Kopiert die Argumentliste.
         */
        Ctor {
            args = List.copyOf(args);
        }
    }

    /**
     * Summentyp mit seinen Konstruktoren und deren Stelligkeit.
     *
     * @param name Typname
     * @param ctors Konstruktorname auf Stelligkeit
     */
    record Adt(String name, Map<String, Integer> ctors) {
        /**
         * Kopiert die Konstruktortabelle.
         */
        Adt {
            ctors = Map.copyOf(ctors);
        }
    }

    /**
     * Zeile der Mustermatrix.
     *
     * @param pats Muster je Spalte
     * @param arm Index des zugehörigen Match-Arms
     */
    record Row(List<Pat> pats, int arm) {
        /**
         * Kopiert die Musterliste.
         */
        Row {
            pats = List.copyOf(pats);
        }
    }

    /** Entscheidungsknoten. */
    sealed interface Node permits Leaf, Switch {
    }

    /**
     * Blatt: Ausführung des Arms oder {@link #NO_MATCH}.
     *
     * @param arm Armindex oder {@code -1}
     */
    record Leaf(int arm) implements Node {
    }

    /**
     * Verzweigung nach dem Konstruktor an der Teilposition {@code path}.
     *
     * @param path Teilposition (Argumentindizes ab der Wurzel)
     * @param cases Konstruktorname auf Unterbaum
     * @param fallback Unterbaum für nicht aufgeführte Konstruktoren, {@code null} wenn die Menge vollständig ist
     */
    record Switch(List<Integer> path, Map<String, Node> cases, Node fallback) implements Node {
        /**
         * Kopiert die Fallunterscheidung.
         */
        Switch {
            path = List.copyOf(path);
            cases = Map.copyOf(cases);
        }
    }

    /** Armindex für den Fall, dass kein Muster passt. */
    static final int NO_MATCH = -1;

    private final Map<String, Adt> typeOfCtor;

    /**
     * Erzeugt einen Compiler für die gegebenen Summentypen.
     *
     * @param types alle Typen; jeder Konstruktor darf nur in einem Typ vorkommen
     */
    PatternDecisionTreeCompiler(List<Adt> types) {
        Map<String, Adt> map = new LinkedHashMap<>();
        for (Adt type : types) {
            for (String ctor : type.ctors().keySet()) {
                if (map.put(ctor, type) != null) {
                    throw new IllegalArgumentException("Konstruktor mehrdeutig: " + ctor);
                }
            }
        }
        this.typeOfCtor = Map.copyOf(map);
    }

    /**
     * Kompiliert die Mustermatrix. Die Spalten {@code roots} geben die Teilposition jeder Spalte an.
     *
     * @param rows Zeilen in Match-Reihenfolge
     * @param roots Teilposition je Spalte (für eine Wurzelspalte {@code List.of(List.of())})
     * @return Wurzel des Entscheidungsbaums
     */
    Node compile(List<Row> rows, List<List<Integer>> roots) {
        for (Row row : rows) {
            if (row.pats().size() != roots.size()) {
                throw new IllegalArgumentException(
                        "Zeile hat " + row.pats().size() + " Spalten, erwartet " + roots.size());
            }
        }
        return build(rows, roots, new LinkedHashMap<>());
    }

    private Node build(List<Row> rows, List<List<Integer>> occs, Map<String, Node> memo) {
        if (rows.isEmpty()) {
            return new Leaf(NO_MATCH);
        }
        Row first = rows.get(0);
        int col = -1;
        for (int j = 0; j < first.pats().size(); j++) {
            if (first.pats().get(j) instanceof Ctor) {
                col = j;
                break;
            }
        }
        if (col < 0) {
            return new Leaf(first.arm());
        }
        String key = rows + "|" + occs;
        Node cached = memo.get(key);
        if (cached != null) {
            return cached;
        }
        List<Integer> path = occs.get(col);
        String firstName = ((Ctor) first.pats().get(col)).name();
        Adt type = typeOfCtor.get(firstName);
        if (type == null) {
            throw new IllegalArgumentException("Unbekannter Konstruktor: " + firstName);
        }
        Set<String> names = new LinkedHashSet<>();
        for (Row row : rows) {
            if (row.pats().get(col) instanceof Ctor ctor) {
                names.add(ctor.name());
            }
        }
        Map<String, Node> cases = new LinkedHashMap<>();
        for (String name : names) {
            int arity = type.ctors().get(name);
            List<Row> specialized = new ArrayList<>();
            for (Row row : rows) {
                Pat pat = row.pats().get(col);
                if (pat instanceof Wild) {
                    specialized.add(new Row(replaceAt(row.pats(), col, wilds(arity)), row.arm()));
                } else if (pat instanceof Ctor ctor && ctor.name().equals(name)) {
                    specialized.add(new Row(replaceAt(row.pats(), col, ctor.args()), row.arm()));
                }
            }
            List<List<Integer>> subOccs = new ArrayList<>();
            for (int k = 0; k < arity; k++) {
                List<Integer> sub = new ArrayList<>(path);
                sub.add(k);
                subOccs.add(sub);
            }
            cases.put(name, build(specialized, replaceAt(occs, col, subOccs), memo));
        }
        Node fallback = null;
        if (names.size() < type.ctors().size()) {
            List<Row> defaults = new ArrayList<>();
            for (Row row : rows) {
                if (row.pats().get(col) instanceof Wild) {
                    defaults.add(new Row(replaceAt(row.pats(), col, List.of()), row.arm()));
                }
            }
            fallback = build(defaults, replaceAt(occs, col, List.of()), memo);
        }
        Node node = new Switch(path, cases, fallback);
        memo.put(key, node);
        return node;
    }

    /**
     * Wertet den Entscheidungsbaum gegen einen Wert aus und zählt die Inspektionen je Teilposition.
     *
     * @param root Wurzel des Baums
     * @param value Wert als {@link Value}
     * @param inspections Zähler je Teilposition (wird ergänzt)
     * @return Armindex oder {@link #NO_MATCH}
     */
    static int evaluate(Node root, Value value, Map<List<Integer>, Integer> inspections) {
        Node current = root;
        while (current instanceof Switch sw) {
            Value sub = value;
            for (int index : sw.path()) {
                sub = sub.args().get(index);
            }
            inspections.merge(sw.path(), 1, Integer::sum);
            Node next = sw.cases().get(sub.ctor());
            if (next == null) {
                next = sw.fallback();
            }
            if (next == null) {
                throw new IllegalStateException("Kein Fall für Konstruktor " + sub.ctor() + " an " + sw.path());
            }
            current = next;
        }
        return ((Leaf) current).arm();
    }

    /**
     * Konkreter Wert zum Testen: Konstruktorname mit Argumenten.
     *
     * @param ctor Konstruktorname
     * @param args Argumentwerte
     */
    record Value(String ctor, List<Value> args) {
        /**
         * Kopiert die Argumentliste.
         */
        Value {
            args = List.copyOf(args);
        }
    }

    private static List<Pat> wilds(int count) {
        List<Pat> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            result.add(new Wild());
        }
        return result;
    }

    private static <T> List<T> replaceAt(List<T> list, int index, List<T> replacement) {
        List<T> result = new ArrayList<>(list.subList(0, index));
        result.addAll(replacement);
        result.addAll(list.subList(index + 1, list.size()));
        return result;
    }
}
