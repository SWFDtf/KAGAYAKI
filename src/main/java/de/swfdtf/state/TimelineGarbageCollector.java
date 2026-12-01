package de.swfdtf.state;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Mark-and-Sweep-Bereinigung des {@link MerkleTimelineDag} mit Pinning ({@code #2233}).
 *
 * <p>Wurzeln der Markierungsphase sind alle angepinnten Knoten (Story-Anker, Enden, benannte Saves, Bookmarks,
 * aktive Köpfe) sowie optionale Zusatzwurzeln (z. B. {@link ConflictQuarantineStore#pinnedNodes()}). Markiert
 * wird jeweils der komplette Merkle-Subtree, also alle Vorfahren, da die Knoten-ID eines Checkpoints über seine
 * Eltern gebildet wird. Alle übrigen Knoten (verworfene Auto-Abzweige) und deren nicht mehr referenzierte
 * Payloads werden entfernt. Die Bereinigung läuft atomar unter dem Monitor des DAGs.</p>
 */
public final class TimelineGarbageCollector {

    /** Art eines Pins. */
    public enum PinKind {
        /** Story-Anker (z. B. Kapitelbeginn). */
        STORY_ANCHOR,
        /** Erreichtes Ende. */
        ENDING,
        /** Benannter, manueller Spielstand. */
        NAMED_SAVE,
        /** Lesezeichen. */
        BOOKMARK,
        /** Aktiver Timeline-Kopf. */
        HEAD
    }

    /**
     * Angepinnter Knoten.
     *
     * @param node Knoten-ID
     * @param kind Pin-Art
     * @param name eindeutiger Name innerhalb der Pin-Art
     */
    public record Pin(ContentHash node, PinKind kind, String name) {

        /**
         * Validiert den Pin.
         *
         * @param node Knoten-ID
         * @param kind Pin-Art
         * @param name Name
         */
        public Pin {
            Objects.requireNonNull(node, "node");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(name, "name");
        }
    }

    /**
     * Ergebnis eines Bereinigungslaufs.
     *
     * @param markedNodes   Anzahl markierter (behaltener) Knoten
     * @param sweptNodes    Anzahl entfernter Knoten
     * @param sweptPayloads Anzahl entfernter Payloads
     * @param swept         IDs der entfernten Knoten
     */
    public record GcReport(int markedNodes, int sweptNodes, int sweptPayloads, Set<ContentHash> swept) {

        /**
         * Kopiert die Menge entfernter Knoten.
         *
         * @param markedNodes   markierte Knoten
         * @param sweptNodes    entfernte Knoten
         * @param sweptPayloads entfernte Payloads
         * @param swept         entfernte Knoten-IDs
         */
        public GcReport {
            swept = Set.copyOf(swept);
        }
    }

    private final Map<String, Pin> pins = new LinkedHashMap<>();

    /** Erzeugt einen Collector ohne Pins. */
    public TimelineGarbageCollector() {
    }

    /**
     * Pinnt einen Knoten; ein vorhandener Pin gleicher Art und gleichen Namens wird ersetzt.
     *
     * @param node Knoten-ID
     * @param kind Pin-Art
     * @param name Name
     * @return dieser Collector
     */
    public synchronized TimelineGarbageCollector pin(ContentHash node, PinKind kind, String name) {
        Pin pin = new Pin(node, kind, name);
        pins.put(key(kind, name), pin);
        return this;
    }

    /**
     * Entfernt einen Pin.
     *
     * @param kind Pin-Art
     * @param name Name
     * @return {@code true}, wenn der Pin existierte
     */
    public synchronized boolean unpin(PinKind kind, String name) {
        return pins.remove(key(kind, name)) != null;
    }

    /**
     * Liefert alle Pins in Anlegereihenfolge.
     *
     * @return unveränderliche Pin-Liste
     */
    public synchronized List<Pin> pins() {
        return List.copyOf(pins.values());
    }

    /**
     * Markierungsphase: alle Knoten der gepinnten Merkle-Subtrees.
     *
     * @param dag        DAG
     * @param extraRoots zusätzliche Wurzeln
     * @return markierte Knoten
     * @throws IllegalStateException wenn ein Pin auf einen unbekannten Knoten zeigt
     */
    public Set<ContentHash> mark(MerkleTimelineDag dag, Collection<ContentHash> extraRoots) {
        List<ContentHash> roots = new ArrayList<>();
        synchronized (this) {
            for (Pin pin : pins.values()) {
                roots.add(pin.node());
            }
        }
        roots.addAll(extraRoots);
        synchronized (dag) {
            Set<ContentHash> marked = new HashSet<>();
            Deque<ContentHash> work = new ArrayDeque<>(roots);
            while (!work.isEmpty()) {
                ContentHash current = work.pop();
                if (marked.add(current)) {
                    TimelineNode node = dag.node(current).orElseThrow(
                            () -> new IllegalStateException("Gepinnter Knoten fehlt im DAG: " + current));
                    for (ContentHash parent : node.parents()) {
                        work.push(parent);
                    }
                }
            }
            return marked;
        }
    }

    /**
     * Führt Mark-and-Sweep ohne Zusatzwurzeln aus.
     *
     * @param dag DAG
     * @return Bericht
     */
    public GcReport collect(MerkleTimelineDag dag) {
        return collect(dag, List.of());
    }

    /**
     * Führt Mark-and-Sweep aus: entfernt alle Knoten außerhalb der gepinnten Subtrees.
     *
     * @param dag        DAG
     * @param extraRoots zusätzliche Wurzeln (z. B. Quarantäne-Äste)
     * @return Bericht
     */
    public GcReport collect(MerkleTimelineDag dag, Collection<ContentHash> extraRoots) {
        synchronized (dag) {
            Set<ContentHash> marked = mark(dag, extraRoots);
            Set<ContentHash> swept = new HashSet<>();
            for (TimelineNode node : dag.nodesInTopologicalOrder()) {
                if (!marked.contains(node.id())) {
                    swept.add(node.id());
                }
            }
            int sweptPayloads = dag.retainNodes(marked);
            return new GcReport(marked.size(), swept.size(), sweptPayloads, swept);
        }
    }

    private static String key(PinKind kind, String name) {
        return kind.name() + '\u0000' + name;
    }
}
