package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den persistenten 32-Wege-HAMT {@link PersistentStateTrie} ({@code #2223}).
 */
class PersistentStateTrieTest {

    /**
     * Akzeptanz {@code #2223}: 1.000 aufeinanderfolgende Mutationen teilen jeweils >= 92 % der Baumknoten
     * (Identitätsvergleich über den Heap-Objektgraphen) mit ihrer Vorgängerversion; ältere Versionen bleiben
     * unverändert.
     */
    @Test
    void thousandMutationsShareAtLeastNinetyTwoPercentOfNodes() {
        PersistentStateTrie trie = PersistentStateTrie.empty();
        for (int i = 0; i < 10_000; i++) {
            trie = trie.put("flag." + i, i);
        }
        PersistentStateTrie initial = trie;
        Random random = new Random(7);
        double minRatio = 1.0;
        double sum = 0;
        for (int m = 0; m < 1_000; m++) {
            PersistentStateTrie next = switch (m % 3) {
                case 0 -> trie.put("flag." + random.nextInt(10_000), -m);
                case 1 -> trie.put("new." + m, m);
                default -> trie.remove("flag." + random.nextInt(10_000));
            };
            double ratio = PersistentStateTrie.sharedNodeRatio(trie, next);
            minRatio = Math.min(minRatio, ratio);
            sum += ratio;
            trie = next;
        }
        System.out.printf("HAMT-Sharing: min %.4f, Mittel %.4f%n", minRatio, sum / 1_000);
        assertTrue(minRatio >= 0.92, "Sharing zu gering: " + minRatio);
        for (int i = 0; i < 10_000; i++) {
            assertEquals(i, initial.get("flag." + i), "Ausgangsversion unverändert");
        }
    }

    /** Akzeptanz {@code #2223}: Forks sind O(1) und teilen die Wurzel ohne Tiefenkopie. */
    @Test
    void forkIsConstantTimeWithoutDeepCopy() {
        PersistentStateTrie trie = PersistentStateTrie.empty();
        for (int i = 0; i < 50_000; i++) {
            trie = trie.put("k" + i, i);
        }
        PersistentStateTrie fork = trie.fork();
        assertTrue(fork.sharesRootWith(trie));
        assertEquals(1.0, PersistentStateTrie.sharedNodeRatio(trie, fork));
        PersistentStateTrie mutated = fork.put("k1", "neu");
        assertEquals(1, trie.get("k1"));
        assertEquals("neu", mutated.get("k1"));
        assertEquals(trie.size(), mutated.size());
    }

    @Test
    void behavesLikeAMapIncludingCollisionsAndRemoval() {
        Map<String, Object> reference = new HashMap<>();
        PersistentStateTrie trie = PersistentStateTrie.empty();
        trie = trie.put("Aa", 1).put("BB", 2);
        reference.put("Aa", 1);
        reference.put("BB", 2);
        Random random = new Random(11);
        for (int i = 0; i < 20_000; i++) {
            String key = "key" + random.nextInt(3_000);
            if (random.nextInt(3) == 0) {
                trie = trie.remove(key);
                reference.remove(key);
            } else {
                trie = trie.put(key, i);
                reference.put(key, i);
            }
        }
        assertEquals(reference.size(), trie.size());
        Map<String, Object> collected = new HashMap<>();
        trie.forEach(collected::put);
        assertEquals(reference, collected);
        assertEquals(1, trie.get("Aa"));
        assertEquals(2, trie.get("BB"));
        PersistentStateTrie withoutA = trie.remove("Aa");
        assertFalse(withoutA.containsKey("Aa"));
        assertEquals(2, withoutA.get("BB"));
        assertNull(withoutA.get("missing"));
        assertSame(trie, trie.put("BB", 2), "identischer Wert erzeugt keine neue Version");
        assertSame(trie, trie.remove("missing"));
    }
}
