package de.swfdtf.narrative;

import java.util.Objects;
import java.util.Set;

/**
 * N-zu-1-Schlussregel ({@code #4230}, {@code #4231}).
 *
 * @param id        eindeutige ID
 * @param inputs    benötigte Hinweis-IDs (mindestens zwei)
 * @param output    ID der erschlossenen Erkenntnis
 * @param storyFlag beim Erfolg gesetztes Story-Flag
 */
public record DeductionRule(String id, Set<String> inputs, String output, String storyFlag) {

    /** Prüft die Komponenten. */
    public DeductionRule {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(output, "output");
        Objects.requireNonNull(storyFlag, "storyFlag");
        inputs = Set.copyOf(inputs);
        if (inputs.size() < 2) {
            throw new IllegalArgumentException("Regel braucht mindestens zwei Eingaben: " + id);
        }
    }
}
