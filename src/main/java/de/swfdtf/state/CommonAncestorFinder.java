package de.swfdtf.state;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Exakte LCA-Suche per Binary Lifting im Save-DAG ({@code #2235}).
 *
 * <p>Beim Aufbau wird über den {@link MerkleTimelineDag} ein Spannbaum gelegt: Jeder Knoten erhält als
 * Primär-Elternteil den Elternknoten mit der höchsten DAG-Generation (bei Gleichstand den ersten). Darauf werden
 * Jump-Pointer-Tabellen {@code up[k][i]} (2<sup>k</sup>-ter Primär-Vorfahr) vorberechnet; eine Baum-LCA-Anfrage
 * benötigt {@code O(log N)} Sprünge auf {@code int}-Arrays.</p>
 *
 * <p><b>Merge-Knoten.</b> Die Vorfahrenmenge eines Knotens {@code x} ist die Vereinigung der Primär-Wurzelpfade
 * {@code P(v)} aller Knoten {@code v} aus der <em>Stützmenge</em> {@code S(x)}: {@code x} selbst plus die
 * Neben-Eltern aller Merge-Knoten unter den Vorfahren von {@code x}. {@code S(x)} wird über vorberechnete
 * Zeiger „nächster Merge-Knoten auf dem Primärpfad" gesammelt, ohne die Ketten dazwischen zu durchlaufen. Die
 * gemeinsamen Vorfahren von {@code a} und {@code b} sind dann die Vereinigung der Pfade
 * {@code P(treeLca(u, v))} für {@code u ∈ S(a)}, {@code v ∈ S(b)}; da die Generation entlang eines Primärpfads
 * streng fällt, ist der jüngste gemeinsame Vorfahr exakt der Kandidat {@code treeLca(u, v)} mit höchster
 * Generation (Gleichstand: kleinster Hash). Das Ergebnis ist damit identisch mit
 * {@link MerkleTimelineDag#lowestCommonAncestor} — auch bei Merges und Criss-Cross-Historien. Paare, deren
 * Generationsschranke {@code min(gen u, gen v)} das bisher beste Ergebnis nicht mehr erreichen kann, werden
 * übersprungen (bidirektionale Suche, absteigend nach Generation). Aufwand je Anfrage
 * {@code O(m + |S(a)|·|S(b)|·log N)} mit {@code m} = erreichbare Merge-Knoten; ohne Merges {@code O(log N)}.</p>
 *
 * <p>Die Tabellen sind ein unveränderlicher Schnappschuss; nach neuen Commits wird per {@link #build} neu
 * aufgebaut. Instanzen sind threadsicher lesbar.</p>
 */
public final class CommonAncestorFinder {

    private static final int[] NO_PARENTS = new int[0];

    private final Map<ContentHash, Integer> index;
    private final ContentHash[] ids;
    private final int[] depth;
    private final int[] generation;
    private final int[][] up;
    /** Nächster Merge-Knoten auf dem Primärpfad (inklusive), sonst {@code -1}. */
    private final int[] nearestMerge;
    /** Merge-Knoten → laufende Merge-Nummer (sonst {@code -1}). */
    private final int[] mergeOrdinal;
    /** Neben-Eltern je Merge-Nummer. */
    private final int[][] secondaryParents;

    private CommonAncestorFinder(Map<ContentHash, Integer> index, ContentHash[] ids, int[] depth, int[] generation,
                                 int[][] up, int[] nearestMerge, int[] mergeOrdinal, int[][] secondaryParents) {
        this.index = index;
        this.ids = ids;
        this.depth = depth;
        this.generation = generation;
        this.up = up;
        this.nearestMerge = nearestMerge;
        this.mergeOrdinal = mergeOrdinal;
        this.secondaryParents = secondaryParents;
    }

    /**
     * Baut die Jump-Pointer-Tabellen für den aktuellen Stand eines DAGs.
     *
     * @param dag Quell-DAG
     * @return LCA-Index
     */
    public static CommonAncestorFinder build(MerkleTimelineDag dag) {
        List<TimelineNode> nodes;
        int[] generation;
        synchronized (dag) {
            nodes = dag.nodesInTopologicalOrder();
            generation = new int[nodes.size()];
            for (int i = 0; i < nodes.size(); i++) {
                generation[i] = dag.generation(nodes.get(i).id());
            }
        }
        int n = nodes.size();
        Map<ContentHash, Integer> index = new HashMap<>(Math.max(16, n * 2));
        ContentHash[] ids = new ContentHash[n];
        int[] depth = new int[n];
        int[] nearestMerge = new int[n];
        int[] mergeOrdinal = new int[n];
        int[][] secondary = new int[16][];
        int merges = 0;
        int levels = 1;
        while ((1 << levels) < Math.max(2, n)) {
            levels++;
        }
        int[][] up = new int[levels][n];
        for (int i = 0; i < n; i++) {
            TimelineNode node = nodes.get(i);
            ids[i] = node.id();
            index.put(node.id(), i);
            int primary = i;
            int bestGeneration = -1;
            for (ContentHash parent : node.parents()) {
                int p = index.get(parent);
                if (generation[p] > bestGeneration) {
                    bestGeneration = generation[p];
                    primary = p;
                }
            }
            int[] others = NO_PARENTS;
            if (node.parents().size() > 1) {
                others = removeValue(node.parents().stream().mapToInt(index::get).distinct().toArray(), primary);
            }
            up[0][i] = primary;
            depth[i] = primary == i ? 0 : depth[primary] + 1;
            for (int k = 1; k < levels; k++) {
                up[k][i] = up[k - 1][up[k - 1][i]];
            }
            if (others.length > 0) {
                if (merges == secondary.length) {
                    secondary = Arrays.copyOf(secondary, merges * 2);
                }
                secondary[merges] = others;
                mergeOrdinal[i] = merges++;
                nearestMerge[i] = i;
            } else {
                mergeOrdinal[i] = -1;
                nearestMerge[i] = primary == i ? -1 : nearestMerge[primary];
            }
        }
        return new CommonAncestorFinder(index, ids, depth, generation, up, nearestMerge, mergeOrdinal,
                Arrays.copyOf(secondary, merges));
    }

    private static int[] removeValue(int[] values, int value) {
        int count = 0;
        int[] out = new int[values.length];
        for (int v : values) {
            if (v != value) {
                out[count++] = v;
            }
        }
        return Arrays.copyOf(out, count);
    }

    /**
     * Anzahl indizierter Knoten.
     *
     * @return Knotenzahl
     */
    public int size() {
        return ids.length;
    }

    /**
     * Anzahl der Merge-Knoten (mehr als ein verschiedener Elternteil) im Schnappschuss.
     *
     * @return Merge-Knoten
     */
    public int mergeCount() {
        return secondaryParents.length;
    }

    /**
     * Tiefe eines Knotens im Primär-Spannbaum (Wurzel = 0).
     *
     * @param node Knoten-ID
     * @return Tiefe
     */
    public int depth(ContentHash node) {
        return depth[require(node)];
    }

    /**
     * Ermittelt den jüngsten gemeinsamen Vorfahren zweier Knoten: den gemeinsamen Vorfahren mit der höchsten
     * Generation, bei Gleichstand (Criss-Cross-Merges) den mit dem kleinsten Hash — exakt wie
     * {@link MerkleTimelineDag#lowestCommonAncestor}, aber über Binary Lifting.
     *
     * @param a erster Knoten
     * @param b zweiter Knoten
     * @return LCA, oder leer, wenn die Knoten keine gemeinsame Historie haben
     */
    public Optional<ContentHash> lowestCommonAncestor(ContentHash a, ContentHash b) {
        int ia = require(a);
        int ib = require(b);
        int lca;
        if (nearestMerge[ia] < 0 && nearestMerge[ib] < 0) {
            lca = treeLca(ia, ib);
        } else {
            lca = dagLca(ia, ib);
        }
        return lca < 0 ? Optional.empty() : Optional.of(ids[lca]);
    }

    private int dagLca(int a, int b) {
        boolean[] seenA = new boolean[secondaryParents.length];
        boolean[] seenB = new boolean[secondaryParents.length];
        int[] supportA = support(a, seenA);
        int[] supportB = support(b, seenB);
        int best = -1;
        for (int u : supportA) {
            if (best >= 0 && generation[u] < generation[best]) {
                break;
            }
            for (int v : supportB) {
                if (best >= 0 && Math.min(generation[u], generation[v]) < generation[best]) {
                    break;
                }
                int c = treeLca(u, v);
                if (c >= 0 && (best < 0 || generation[c] > generation[best]
                        || (generation[c] == generation[best] && ids[c].compareTo(ids[best]) < 0))) {
                    best = c;
                }
            }
        }
        return best;
    }

    /** Stützmenge {@code S(x)}, absteigend nach Generation sortiert. */
    private int[] support(int x, boolean[] seen) {
        int[] result = new int[8];
        int count = 0;
        result[count++] = x;
        for (int cursor = 0; cursor < count; cursor++) {
            int m = nearestMerge[result[cursor]];
            while (m >= 0) {
                int ordinal = mergeOrdinal[m];
                if (seen[ordinal]) {
                    break;
                }
                seen[ordinal] = true;
                for (int p : secondaryParents[ordinal]) {
                    if (count == result.length) {
                        result = Arrays.copyOf(result, count * 2);
                    }
                    result[count++] = p;
                }
                int primary = up[0][m];
                m = primary == m ? -1 : nearestMerge[primary];
            }
        }
        // Absteigend nach Generation sortieren (Generation in den oberen Bits, Index in den unteren).
        long[] keyed = new long[count];
        for (int i = 0; i < count; i++) {
            keyed[i] = ((long) generation[result[i]] << 32) | result[i];
        }
        Arrays.sort(keyed);
        int[] sorted = new int[count];
        int out = 0;
        int previous = -1;
        for (int i = count - 1; i >= 0; i--) {
            int node = (int) keyed[i];
            if (node != previous) {
                sorted[out++] = node;
                previous = node;
            }
        }
        return out == count ? sorted : Arrays.copyOf(sorted, out);
    }

    private int treeLca(int a, int b) {
        if (depth[a] < depth[b]) {
            int t = a;
            a = b;
            b = t;
        }
        int diff = depth[a] - depth[b];
        for (int k = 0; diff != 0; k++, diff >>>= 1) {
            if ((diff & 1) != 0) {
                a = up[k][a];
            }
        }
        if (a == b) {
            return a;
        }
        for (int k = up.length - 1; k >= 0; k--) {
            if (up[k][a] != up[k][b]) {
                a = up[k][a];
                b = up[k][b];
            }
        }
        return up[0][a] == up[0][b] && up[0][a] != a ? up[0][a] : -1;
    }

    private int require(ContentHash node) {
        Integer i = index.get(node);
        if (i == null) {
            throw new IllegalArgumentException("Unbekannter Knoten: " + node);
        }
        return i;
    }
}
