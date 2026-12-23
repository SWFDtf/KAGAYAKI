package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Vollständigkeits- und Redundanzprüfung verschachtelter Muster ({@code #1063}) nach Maranget, „Warnings for
 * pattern matching“: Eine Zeile ist <em>nützlich</em>, wenn sie einen Wert trifft, den keine frühere Zeile
 * trifft; ist die Wildcard-Zeile noch nützlich, liefert die Suche einen Wert als Gegenbeispiel.
 */
final class VJavaPatternCoverage {

    /** Normalisiertes Muster; {@code head == null} steht für eine Wildcard. */
    record Pat(String head, List<Pat> args) {
        static final Pat ANY = new Pat(null, List.of());
    }

    /**
     * Konstruktor eines Typs.
     *
     * @param head      Kennung in {@link Pat#head()}
     * @param argTypes  Typen der Teilmuster
     * @param render    Darstellung im Gegenbeispiel
     */
    record Ctor(String head, List<VJavaType> argTypes, Function<List<String>, String> render) {
    }

    /** Liefert alle Konstruktoren eines Typs oder {@code null}, wenn er nicht aufzählbar ist. */
    private final Function<VJavaType, List<Ctor>> signature;

    VJavaPatternCoverage(Function<VJavaType, List<Ctor>> signature) {
        this.signature = signature;
    }

    /**
     * Sucht Werte, die {@code row} trifft, aber keine Zeile von {@code matrix}.
     *
     * @param matrix bisherige Zeilen
     * @param row    zu prüfende Zeile
     * @param types  Spaltentypen
     * @return Gegenbeispiel je Spalte oder {@code null}, wenn {@code row} nutzlos ist
     */
    List<String> witness(List<List<Pat>> matrix, List<Pat> row, List<VJavaType> types) {
        if (row.isEmpty()) {
            return matrix.isEmpty() ? new ArrayList<>() : null;
        }
        Pat head = row.get(0);
        List<Ctor> ctors = signature.apply(types.get(0));
        if (head.head() != null) {
            Ctor ctor = ctors == null ? null : ctors.stream().filter(c -> c.head().equals(head.head()))
                    .findFirst().orElse(null);
            if (ctor == null) {
                // Literal eines nicht aufzählbaren Typs
                return rebuild(witness(specialize(matrix, head.head(), head.args().size()),
                        concat(head.args(), row), concat(Collections.nCopies(head.args().size(), types.get(0)), types)),
                        head.args().size(), args -> head.head());
            }
            return specializedWitness(matrix, ctor, head.args(), row, types);
        }
        boolean complete = ctors != null && !ctors.isEmpty()
                && ctors.stream().allMatch(c -> matrix.stream().anyMatch(r -> c.head().equals(r.get(0).head())));
        if (complete) {
            for (Ctor c : ctors) {
                List<String> w = specializedWitness(matrix, c, Collections.nCopies(c.argTypes().size(), Pat.ANY),
                        row, types);
                if (w != null) {
                    return w;
                }
            }
            return null;
        }
        List<List<Pat>> defaults = new ArrayList<>();
        for (List<Pat> r : matrix) {
            if (r.get(0).head() == null) {
                defaults.add(r.subList(1, r.size()));
            }
        }
        List<String> rest = witness(defaults, row.subList(1, row.size()), types.subList(1, types.size()));
        if (rest == null) {
            return null;
        }
        String missing = "_";
        boolean anyHead = matrix.stream().anyMatch(r -> r.get(0).head() != null);
        if (ctors != null && anyHead) {
            for (Ctor c : ctors) {
                if (matrix.stream().noneMatch(r -> c.head().equals(r.get(0).head()))) {
                    missing = c.render().apply(Collections.nCopies(c.argTypes().size(), "_"));
                    break;
                }
            }
        }
        rest.add(0, missing);
        return rest;
    }

    /** Wie {@link #witness}, eingeschränkt auf Werte mit dem Konstruktor {@code ctor} in der ersten Spalte. */
    List<String> specializedWitness(List<List<Pat>> matrix, Ctor ctor, List<Pat> args, List<Pat> row,
                                    List<VJavaType> types) {
        int arity = ctor.argTypes().size();
        List<Pat> sub = args.size() == arity ? args : Collections.nCopies(arity, Pat.ANY);
        return rebuild(witness(specialize(matrix, ctor.head(), arity), concat(sub, row),
                concat(ctor.argTypes(), types)), arity, ctor.render());
    }

    private static List<String> rebuild(List<String> w, int arity, Function<List<String>, String> render) {
        if (w == null) {
            return null;
        }
        List<String> out = new ArrayList<>();
        out.add(render.apply(new ArrayList<>(w.subList(0, arity))));
        out.addAll(w.subList(arity, w.size()));
        return out;
    }

    private static List<List<Pat>> specialize(List<List<Pat>> matrix, String head, int arity) {
        List<List<Pat>> out = new ArrayList<>();
        for (List<Pat> r : matrix) {
            Pat p = r.get(0);
            if (p.head() == null) {
                out.add(concat(Collections.nCopies(arity, Pat.ANY), r));
            } else if (p.head().equals(head) && p.args().size() == arity) {
                out.add(concat(p.args(), r));
            }
        }
        return out;
    }

    /** {@code first} gefolgt von {@code row} ohne deren erstes Element. */
    private static <T> List<T> concat(List<T> first, List<T> row) {
        List<T> out = new ArrayList<>(first);
        out.addAll(row.subList(1, row.size()));
        return out;
    }
}
