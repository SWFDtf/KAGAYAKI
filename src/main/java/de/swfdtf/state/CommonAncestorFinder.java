package de.swfdtf.state;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * LCA-Suche per Binary Lifting im Save-DAG ({@code #2235}).
 *
 * <p>Beim Aufbau wird über den {@link MerkleTimelineDag} ein Spannbaum gelegt: Jeder Knoten erhält als
 * Primär-Elternteil den Elternknoten mit der höchsten DAG-Generation (bei Gleichstand den ersten). Darauf werden
 * Jump-Pointer-Tabellen {@code up[k][i]} (2<sup>k</sup>-ter Primär-Vorfahr) vorberechnet; eine Anfrage benötigt
 * dann {@code O(log N)} Sprünge auf {@code int}-Arrays. Für baumförmige Historien (keine Merge-Knoten unter den
 * Vorfahren) ist das Ergebnis identisch mit {@link MerkleTimelineDag#lowestCommonAncestor}; liegen Merge-Knoten
 * dazwischen, liefert die Suche den jüngsten gemeinsamen Vorfahren entlang der Primär-Eltern-Linien.</p>
 *
 * <p>Die Tabellen sind ein unveränderlicher Schnappschuss; nach neuen Commits wird per {@link #build} neu
 * aufgebaut. Instanzen sind threadsicher lesbar.</p>
 */
public final class CommonAncestorFinder {

    private final Map<ContentHash, Integer> index;
    private final ContentHash[] ids;
    private final int[] depth;
    private final int[][] up;

    private CommonAncestorFinder(Map<ContentHash, Integer> index, ContentHash[] ids, int[] depth, int[][] up) {
        this.index = index;
        this.ids = ids;
        this.depth = depth;
        this.up = up;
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
            up[0][i] = primary;
            depth[i] = primary == i ? 0 : depth[primary] + 1;
            for (int k = 1; k < levels; k++) {
                up[k][i] = up[k - 1][up[k - 1][i]];
            }
        }
        return new CommonAncestorFinder(index, ids, depth, up);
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
     * Tiefe eines Knotens im Primär-Spannbaum (Wurzel = 0).
     *
     * @param node Knoten-ID
     * @return Tiefe
     */
    public int depth(ContentHash node) {
        return depth[require(node)];
    }

    /**
     * Ermittelt den jüngsten gemeinsamen Vorfahren zweier Knoten in {@code O(log N)}.
     *
     * @param a erster Knoten
     * @param b zweiter Knoten
     * @return LCA, oder leer, wenn die Knoten in getrennten Wurzelbäumen liegen
     */
    public Optional<ContentHash> lowestCommonAncestor(ContentHash a, ContentHash b) {
        int lca = lowestCommonAncestorIndex(require(a), require(b));
        return lca < 0 ? Optional.empty() : Optional.of(ids[lca]);
    }

    private int lowestCommonAncestorIndex(int a, int b) {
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
