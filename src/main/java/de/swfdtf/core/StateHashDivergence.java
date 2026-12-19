package de.swfdtf.core;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Findet den ersten divergierenden Tick zwischen zwei Referenzläufen ({@code #5499}). Meldet Tick und die erste
 * abweichende Variable, damit CI-Berichte die Ursache benennen.
 *
 * <p>Der Vergleich ist rein datengetrieben. Das Laden goldener Referenzdateien und das CI-Gate sind nicht Teil dieser
 * Klasse.</p>
 */
public final class StateHashDivergence {

    /**
     * Erster Unterschied zwischen zwei Läufen.
     *
     * @param tick         Logik-Tick der ersten Abweichung
     * @param variable     erste abweichende Variable in alphabetischer Reihenfolge, {@code <hash>} wenn nur der
     *                     Tick-Hash abweicht
     * @param expectedHash Referenz-Hash
     * @param actualHash   Hash des aktuellen Laufs
     */
    public record Divergence(long tick, String variable, long expectedHash, long actualHash) {
    }

    private StateHashDivergence() {
    }

    /**
     * Vergleicht Hash-Sequenzen und liefert die erste Abweichung.
     *
     * @param expectedHashes Hashes der Referenz pro Tick
     * @param actualHashes   Hashes des aktuellen Laufs pro Tick
     * @param expectedVars   Variablenzustand der Referenz pro Tick (Name zu kanonischem Wert)
     * @param actualVars     Variablenzustand des aktuellen Laufs pro Tick
     * @return erste Abweichung oder leer, wenn alle Ticks übereinstimmen
     * @throws IllegalArgumentException bei ungleich langen Eingaben
     */
    public static Optional<Divergence> firstDivergence(
            long[] expectedHashes,
            long[] actualHashes,
            List<Map<String, String>> expectedVars,
            List<Map<String, String>> actualVars) {
        if (expectedHashes.length != actualHashes.length
                || expectedHashes.length != expectedVars.size()
                || expectedHashes.length != actualVars.size()) {
            throw new IllegalArgumentException("Eingaben haben unterschiedliche Länge");
        }
        for (int tick = 0; tick < expectedHashes.length; tick++) {
            if (expectedHashes[tick] == actualHashes[tick]) {
                continue;
            }
            return Optional.of(new Divergence(
                    tick,
                    firstDifferingVariable(expectedVars.get(tick), actualVars.get(tick)),
                    expectedHashes[tick],
                    actualHashes[tick]));
        }
        return Optional.empty();
    }

    private static String firstDifferingVariable(Map<String, String> expected, Map<String, String> actual) {
        TreeSet<String> names = new TreeSet<>(expected.keySet());
        names.addAll(actual.keySet());
        for (String name : names) {
            if (!Objects.equals(expected.get(name), actual.get(name))) {
                return name;
            }
        }
        return "<hash>";
    }
}
