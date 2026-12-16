package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Ungerichteter Widerspruch zwischen zwei Hinweisen ({@code #4230}). Die Enden werden sortiert abgelegt, damit
 * {@code a-b} und {@code b-a} gleich sind.
 *
 * @param first  lexikografisch kleinere Hinweis-ID
 * @param second größere Hinweis-ID
 */
public record ContradictionEdge(String first, String second) {

    /** Prüft und sortiert die Enden. */
    public ContradictionEdge {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        int order = first.compareTo(second);
        if (order == 0) {
            throw new IllegalArgumentException("Hinweis widerspricht sich selbst: " + first);
        }
        if (order > 0) {
            String swap = first;
            first = second;
            second = swap;
        }
    }
}
