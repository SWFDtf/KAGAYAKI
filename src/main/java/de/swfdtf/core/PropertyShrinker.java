package de.swfdtf.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Schrumpft Gegenbeispiele von Listen-Eigenschaften ({@code #1163}), die {@link PropertyCheck} erzeugt hat.
 */
public final class PropertyShrinker {

    private PropertyShrinker() {
    }

    /**
     * Entfernt einzelne Elemente, solange die Eigenschaft weiterhin verletzt ist. Das Ergebnis ist lokal minimal:
     * das Entfernen eines beliebigen Elements macht die Eigenschaft wieder wahr.
     *
     * @param failing Gegenbeispiel, für das {@code holds} {@code false} liefert
     * @param holds   Eigenschaft; {@code true} bedeutet erfüllt
     * @param <T>     Elementtyp
     * @return kleinstes lokal minimales, weiterhin verletzendes Gegenbeispiel
     */
    public static <T> List<T> shrinkList(List<T> failing, Predicate<? super List<T>> holds) {
        List<T> current = List.copyOf(failing);
        boolean shrunk = true;
        while (shrunk) {
            shrunk = false;
            for (int i = 0; i < current.size(); i++) {
                List<T> candidate = new ArrayList<>(current);
                candidate.remove(i);
                if (!holds.test(candidate)) {
                    current = List.copyOf(candidate);
                    shrunk = true;
                    break;
                }
            }
        }
        return current;
    }
}
