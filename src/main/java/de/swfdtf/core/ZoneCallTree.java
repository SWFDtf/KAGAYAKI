package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Hierarchischer CPU-Call-Tree für instrumentierte Zonen ({@code #1284}).
 *
 * <p>Jede Spanne {@link #enter(String)} bis {@link #exit()} wird unter ihrem Elternknoten einsortiert. Je Knoten
 * werden Aufrufanzahl, Inklusiv- und Eigenzeit geführt sowie p95/p99 über die letzten {@link #SAMPLE_WINDOW}
 * Aufrufe (gleitendes Fenster, damit der Speicher begrenzt bleibt). Die Aufzeichnung ist single-threaded und
 * gehört dem Simulations- bzw. Render-Thread, der die Zonen öffnet und schließt.</p>
 */
public final class ZoneCallTree {

    /** Anzahl der Dauerwerte je Knoten, aus denen p95/p99 berechnet werden (gleitendes Fenster). */
    public static final int SAMPLE_WINDOW = 4096;

    /** Maximale Verschachtelungstiefe; tiefere Zonen werden abgewiesen, der Stapel wächst nicht stillschweigend. */
    public static final int MAX_DEPTH = 256;

    /** Sortierschlüssel für {@link #snapshot(SortKey)}, absteigend. */
    public enum SortKey {
        /** Nach Inklusivzeit. */
        INCLUSIVE,
        /** Nach Eigenzeit (ohne Kindzonen). */
        SELF,
        /** Nach Aufrufanzahl. */
        COUNT,
        /** Nach p99-Dauer. */
        P99
    }

    /**
     * Statistik eines Knotens.
     *
     * @param path           Pfad der Zonen von der Wurzel, mit {@code /} getrennt
     * @param depth          Tiefe (1 für Zonen direkt unter der Wurzel)
     * @param count          Anzahl der Aufrufe
     * @param inclusiveNanos Summe der Inklusivzeiten in Nanosekunden
     * @param selfNanos      Summe der Eigenzeiten in Nanosekunden
     * @param p95Nanos       p95 der Inklusivzeiten im Fenster in Nanosekunden
     * @param p99Nanos       p99 der Inklusivzeiten im Fenster in Nanosekunden
     */
    public record NodeStats(String path, int depth, long count, long inclusiveNanos, long selfNanos,
            long p95Nanos, long p99Nanos) {
    }

    /** Knoten des Baums mit Zählern und Ringpuffer für die Perzentile. */
    private static final class Node {
        private final String name;
        private final String path;
        private final int depth;
        private final Map<String, Node> children = new HashMap<>();
        private final long[] samples = new long[SAMPLE_WINDOW];
        private long count;
        private long inclusive;
        private long self;
        private int sampleNext;
        private int sampleFill;

        Node(String name, String path, int depth) {
            this.name = name;
            this.path = path;
            this.depth = depth;
        }
    }

    private final LongSupplier clock;
    private final Node root = new Node("<root>", "", 0);
    private final Node[] openNodes = new Node[MAX_DEPTH];
    private final long[] openStart = new long[MAX_DEPTH];
    private final long[] openChildNanos = new long[MAX_DEPTH];
    private int depth;

    /** Erstellt einen Call-Tree mit der Systemuhr ({@link System#nanoTime()}). */
    public ZoneCallTree() {
        this(System::nanoTime);
    }

    /**
     * Erstellt einen Call-Tree mit einer injizierbaren Uhr (Nanosekunden), etwa für deterministische Tests.
     *
     * @param clock Uhr in Nanosekunden
     * @throws NullPointerException wenn {@code clock} {@code null} ist
     */
    public ZoneCallTree(LongSupplier clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Öffnet eine Zone unter der aktuell offenen Zone.
     *
     * @param zone Name der Zone (Zeichenkette ohne {@code /})
     * @throws IllegalStateException wenn die maximale Tiefe {@link #MAX_DEPTH} überschritten würde
     */
    public void enter(String zone) {
        if (depth >= MAX_DEPTH) {
            throw new IllegalStateException("Zonentiefe überschreitet " + MAX_DEPTH + " bei " + zone);
        }
        Node parent = depth == 0 ? root : openNodes[depth - 1];
        Node node = parent.children.get(zone);
        if (node == null) {
            String path = parent.depth == 0 ? zone : parent.path + "/" + zone;
            node = new Node(zone, path, parent.depth + 1);
            parent.children.put(zone, node);
        }
        openNodes[depth] = node;
        openStart[depth] = clock.getAsLong();
        openChildNanos[depth] = 0L;
        depth++;
    }

    /**
     * Schließt die zuletzt geöffnete Zone und rechnet Inklusiv- und Eigenzeit nach.
     *
     * @throws IllegalStateException wenn keine Zone offen ist
     */
    public void exit() {
        if (depth == 0) {
            throw new IllegalStateException("exit() ohne offene Zone");
        }
        long now = clock.getAsLong();
        int top = depth - 1;
        Node node = openNodes[top];
        long elapsed = now - openStart[top];
        node.count++;
        node.inclusive += elapsed;
        node.self += elapsed - openChildNanos[top];
        node.samples[node.sampleNext] = elapsed;
        node.sampleNext = (node.sampleNext + 1) % SAMPLE_WINDOW;
        if (node.sampleFill < SAMPLE_WINDOW) {
            node.sampleFill++;
        }
        openNodes[top] = null;
        depth = top;
        if (depth > 0) {
            openChildNanos[depth - 1] += elapsed;
        }
    }

    /**
     * Liefert alle Knoten, absteigend nach dem Sortierschlüssel. Zonen, die noch offen sind, zählen erst nach
     * ihrem {@link #exit()}.
     *
     * @param sortKey Sortierschlüssel
     * @return unveränderliche Liste der Knotenstatistiken
     * @throws NullPointerException wenn {@code sortKey} {@code null} ist
     */
    public List<NodeStats> snapshot(SortKey sortKey) {
        Objects.requireNonNull(sortKey, "sortKey");
        List<NodeStats> out = new ArrayList<>();
        collect(root, out);
        out.sort(comparator(sortKey));
        return List.copyOf(out);
    }

    /** Verwirft alle Aufzeichnungen. Offene Zonen werden ebenfalls geschlossen. */
    public void reset() {
        root.children.clear();
        Arrays.fill(openNodes, null);
        depth = 0;
    }

    private static Comparator<NodeStats> comparator(SortKey key) {
        Comparator<NodeStats> byKey = switch (key) {
            case INCLUSIVE -> Comparator.comparingLong(NodeStats::inclusiveNanos);
            case SELF -> Comparator.comparingLong(NodeStats::selfNanos);
            case COUNT -> Comparator.comparingLong(NodeStats::count);
            case P99 -> Comparator.comparingLong(NodeStats::p99Nanos);
        };
        return byKey.reversed().thenComparing(NodeStats::path);
    }

    private void collect(Node node, List<NodeStats> out) {
        for (Node child : node.children.values()) {
            if (child.count > 0) {
                long[] window = Arrays.copyOf(child.samples, child.sampleFill);
                Arrays.sort(window);
                out.add(new NodeStats(child.path, child.depth, child.count, child.inclusive, child.self,
                        percentile(window, 95), percentile(window, 99)));
            }
            collect(child, out);
        }
    }

    /** Nearest-Rank-Perzentil über einen sortierten Puffer; {@code 0} bei leerem Puffer. */
    private static long percentile(long[] sorted, int percent) {
        if (sorted.length == 0) {
            return 0L;
        }
        int rank = (int) Math.ceil(percent / 100.0 * sorted.length);
        return sorted[Math.max(0, Math.min(sorted.length - 1, rank - 1))];
    }
}
