package de.swfdtf.state;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Inhaltsadressierter Merkle-DAG für verzweigte Timeline-Save-Bäume ({@code #2224}).
 *
 * <p>Jeder Story-Checkpoint ist ein unveränderlicher {@link TimelineNode}; Spielzustände werden als
 * Payload unter ihrem {@code BLAKE3}-Hash genau einmal gespeichert. Konvergieren zwei Äste in einen
 * identischen Zustand, teilen sich ihre Knoten automatisch denselben Payload. Zwei DAGs lassen sich per
 * {@link #importFrom(MerkleTimelineDag)} verlustfrei vereinigen (Grundlage des
 * {@link ThreeWayMergeEngine}). Alle Methoden sind {@code synchronized}.</p>
 */
public final class MerkleTimelineDag {

    private final Map<ContentHash, byte[]> payloads = new HashMap<>();
    private final Map<ContentHash, TimelineNode> nodes = new LinkedHashMap<>();
    private final Map<ContentHash, Integer> generations = new HashMap<>();
    private final KStateV2Codec codec = new KStateV2Codec();

    /** Erzeugt einen leeren DAG. */
    public MerkleTimelineDag() {
    }

    /**
     * Speichert einen Checkpoint mit beliebigem Payload.
     *
     * @param payload Zustands-Bytes (werden kopiert und dedupliziert)
     * @param parents vorhandene Eltern-Knoten
     * @param edge    Choice-Kante
     * @return gespeicherter (oder bereits vorhandener, inhaltsgleicher) Knoten
     */
    public synchronized TimelineNode commit(byte[] payload, List<ContentHash> parents, TimelineNode.ChoiceEdge edge) {
        for (ContentHash parent : parents) {
            if (!nodes.containsKey(parent)) {
                throw new IllegalArgumentException("Unbekannter Eltern-Knoten: " + parent);
            }
        }
        ContentHash payloadHash = ContentHash.of(payload);
        payloads.putIfAbsent(payloadHash, payload.clone());
        TimelineNode node = TimelineNode.create(payloadHash, parents, edge);
        insert(node);
        return nodes.get(node.id());
    }

    /**
     * Kodiert einen State deterministisch per {@link KStateV2Codec} und speichert ihn als Checkpoint.
     *
     * @param state   Spielzustand
     * @param parents vorhandene Eltern-Knoten
     * @param edge    Choice-Kante
     * @return gespeicherter Knoten
     */
    public synchronized TimelineNode commitState(Map<String, ?> state, List<ContentHash> parents,
                                                 TimelineNode.ChoiceEdge edge) {
        return commit(codec.encode(state), parents, edge);
    }

    /**
     * Liefert einen Knoten.
     *
     * @param id Knoten-ID
     * @return Knoten, falls vorhanden
     */
    public synchronized Optional<TimelineNode> node(ContentHash id) {
        return Optional.ofNullable(nodes.get(id));
    }

    /**
     * Liefert eine Kopie eines Payloads.
     *
     * @param payloadHash Payload-Hash
     * @return Payload-Bytes, falls vorhanden
     */
    public synchronized Optional<byte[]> payload(ContentHash payloadHash) {
        byte[] data = payloads.get(payloadHash);
        return data == null ? Optional.empty() : Optional.of(data.clone());
    }

    /**
     * Dekodiert den Zustand eines Knotens (Payload muss im {@code KST2}-Format vorliegen).
     *
     * @param nodeId Knoten-ID
     * @return Zustand in sortierter Schlüsselreihenfolge
     */
    public synchronized Map<String, Object> state(ContentHash nodeId) {
        TimelineNode node = requireNode(nodeId);
        return codec.decode(payloads.get(node.payloadHash())).values();
    }

    /**
     * Anzahl gespeicherter Knoten.
     *
     * @return Knotenzahl
     */
    public synchronized int nodeCount() {
        return nodes.size();
    }

    /**
     * Anzahl eindeutiger Payloads (nach Deduplizierung).
     *
     * @return Payload-Zahl
     */
    public synchronized int payloadCount() {
        return payloads.size();
    }

    /**
     * Generation eines Knotens (Wurzel = 0, sonst längster Pfad zur Wurzel).
     *
     * @param nodeId Knoten-ID
     * @return Generation
     */
    public synchronized int generation(ContentHash nodeId) {
        requireNode(nodeId);
        return generations.get(nodeId);
    }

    /**
     * Liefert alle Vorfahren inklusive des Knotens selbst.
     *
     * @param nodeId Knoten-ID
     * @return unveränderliche Vorfahrenmenge
     */
    public synchronized Set<ContentHash> ancestors(ContentHash nodeId) {
        requireNode(nodeId);
        Set<ContentHash> seen = new HashSet<>();
        Deque<ContentHash> work = new ArrayDeque<>();
        work.push(nodeId);
        while (!work.isEmpty()) {
            ContentHash current = work.pop();
            if (seen.add(current)) {
                for (ContentHash parent : nodes.get(current).parents()) {
                    work.push(parent);
                }
            }
        }
        return Collections.unmodifiableSet(seen);
    }

    /**
     * Bestimmt den niedrigsten gemeinsamen Vorfahren ({@code LCA}) zweier Knoten. Bei mehreren besten
     * gemeinsamen Vorfahren (Criss-Cross-Merges) gewinnt deterministisch die höchste Generation, danach der
     * kleinste Hash.
     *
     * @param a erster Knoten
     * @param b zweiter Knoten
     * @return LCA, falls die Knoten eine gemeinsame Historie haben
     */
    public synchronized Optional<ContentHash> lowestCommonAncestor(ContentHash a, ContentHash b) {
        Set<ContentHash> common = new HashSet<>(ancestors(a));
        common.retainAll(ancestors(b));
        ContentHash best = null;
        for (ContentHash candidate : common) {
            if (best == null) {
                best = candidate;
                continue;
            }
            int cmp = Integer.compare(generations.get(candidate), generations.get(best));
            if (cmp > 0 || (cmp == 0 && candidate.compareTo(best) < 0)) {
                best = candidate;
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * Übernimmt alle Knoten und Payloads eines anderen DAGs (inhaltsadressierte Vereinigung).
     *
     * @param other Quell-DAG
     * @return Anzahl neu übernommener Knoten
     */
    public int importFrom(MerkleTimelineDag other) {
        List<TimelineNode> otherNodes;
        Map<ContentHash, byte[]> otherPayloads;
        synchronized (other) {
            otherNodes = new ArrayList<>(other.nodes.values());
            otherPayloads = new HashMap<>(other.payloads);
        }
        synchronized (this) {
            int added = 0;
            for (TimelineNode node : otherNodes) {
                if (!nodes.containsKey(node.id())) {
                    if (!TimelineNode.computeId(node.payloadHash(), node.parents(), node.edge()).equals(node.id())) {
                        throw new IllegalStateException("Knoten-Hash ungültig: " + node.id());
                    }
                    payloads.putIfAbsent(node.payloadHash(), otherPayloads.get(node.payloadHash()));
                    insert(node);
                    added++;
                }
            }
            return added;
        }
    }

    /**
     * Prüft alle Payload- und Knoten-Hashes erneut.
     *
     * @return {@code true}, wenn der DAG integer ist
     */
    public synchronized boolean verify() {
        for (Map.Entry<ContentHash, byte[]> e : payloads.entrySet()) {
            if (!ContentHash.of(e.getValue()).equals(e.getKey())) {
                return false;
            }
        }
        for (TimelineNode node : nodes.values()) {
            if (!TimelineNode.computeId(node.payloadHash(), node.parents(), node.edge()).equals(node.id())
                    || !payloads.containsKey(node.payloadHash())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Liefert alle Knoten in Einfügereihenfolge; Eltern stehen stets vor ihren Kindern (topologisch sortiert).
     *
     * @return unveränderliche Knotenliste
     */
    public synchronized List<TimelineNode> nodesInTopologicalOrder() {
        return List.copyOf(nodes.values());
    }

    /**
     * Entfernt alle Knoten außerhalb von {@code keep} sowie nicht mehr referenzierte Payloads ({@code #2233}).
     * Die Menge muss vorfahren-abgeschlossen sein, damit jeder verbleibende Merkle-Subtree vollständig bleibt.
     *
     * @param keep zu behaltende Knoten
     * @return Anzahl entfernter Payloads
     */
    synchronized int retainNodes(Set<ContentHash> keep) {
        for (ContentHash id : keep) {
            TimelineNode node = requireNode(id);
            for (ContentHash parent : node.parents()) {
                if (!keep.contains(parent)) {
                    throw new IllegalArgumentException("Behaltemenge nicht vorfahren-abgeschlossen: " + parent);
                }
            }
        }
        nodes.keySet().retainAll(keep);
        generations.keySet().retainAll(keep);
        Set<ContentHash> livePayloads = new HashSet<>();
        for (TimelineNode node : nodes.values()) {
            livePayloads.add(node.payloadHash());
        }
        int before = payloads.size();
        payloads.keySet().retainAll(livePayloads);
        return before - payloads.size();
    }

    private void insert(TimelineNode node) {
        if (nodes.containsKey(node.id())) {
            return;
        }
        int generation = 0;
        for (ContentHash parent : node.parents()) {
            generation = Math.max(generation, generations.get(parent) + 1);
        }
        nodes.put(node.id(), node);
        generations.put(node.id(), generation);
    }

    private TimelineNode requireNode(ContentHash id) {
        TimelineNode node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("Unbekannter Knoten: " + id);
        }
        return node;
    }
}
