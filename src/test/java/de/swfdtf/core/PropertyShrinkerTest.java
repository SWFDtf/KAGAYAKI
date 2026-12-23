package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1163} (Java-Seite): eine fehlerhafte Invariante von {@code sort} wird innerhalb von
 * 100 Versuchen gefunden und auf eine Liste mit zwei Elementen geschrumpft.
 */
class PropertyShrinkerTest {

    /** Fehlerhaftes {@code sort}: überspringt das Sortieren, sobald das erste Paar absteigend ist. */
    static List<Integer> buggySort(List<Integer> xs) {
        List<Integer> copy = new ArrayList<>(xs);
        if (copy.size() >= 2 && copy.get(0) > copy.get(1)) {
            return copy;
        }
        copy.sort(null);
        return copy;
    }

    static boolean sortedInvariant(List<Integer> xs) {
        List<Integer> out = buggySort(xs);
        for (int i = 1; i < out.size(); i++) {
            if (out.get(i - 1) > out.get(i)) {
                return false;
            }
        }
        return true;
    }

    @Test
    void failingSortInvariantFoundWithinHundredAttemptsShrinksToTwoElements() {
        PropertyCheck.PropertyFailure failure = assertThrows(PropertyCheck.PropertyFailure.class,
                () -> PropertyCheck.forAll(42L, 100,
                        PropertyCheck.listOf(PropertyCheck.ints(-50, 50), 8),
                        PropertyShrinkerTest::sortedInvariant));

        assertTrue(failure.attempt() <= 100, "Versuch " + failure.attempt());
        @SuppressWarnings("unchecked")
        List<Integer> counterexample = (List<Integer>) failure.counterexample();
        List<Integer> minimal = PropertyShrinker.shrinkList(counterexample, PropertyShrinkerTest::sortedInvariant);

        assertEquals(2, minimal.size(), minimal.toString());
        assertTrue(minimal.get(0) > minimal.get(1), minimal.toString());
    }
}
