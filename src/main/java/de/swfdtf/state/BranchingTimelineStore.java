package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * DAG-basierter Verlauf für Multi-Ending-Routen ({@code #2232}).
 *
 * <p>Jeder Checkpoint ist ein Knoten im {@link MerkleTimelineDag}. {@link #choose} hängt nach einer
 * {@code menu}-Entscheidung einen Kind-Knoten mit {@link TimelineNode.ChoiceEdge} an den aktuellen Kopf,
 * {@link #load} setzt den Kopf auf einen älteren Knoten zurück, <em>ohne</em> etwas zu löschen. Eine
 * abweichende Entscheidung nach dem Laden erzeugt dadurch einen permanenten Geschwister-Ast; bereits erreichte
 * Endings und ihre vollständige Vorgeschichte bleiben erhalten. Alle Methoden sind {@code synchronized}.</p>
 */
public final class BranchingTimelineStore {

    private final MerkleTimelineDag dag;
    private final Map<ContentHash, Set<ContentHash>> children = new LinkedHashMap<>();
    private final Map<String, ContentHash> endings = new LinkedHashMap<>();
    private final Map<String, ContentHash> chapters = new LinkedHashMap<>();
    private ContentHash root;
    private ContentHash head;

    /** Erzeugt einen Store mit eigenem DAG. */
    public BranchingTimelineStore() {
        this(new MerkleTimelineDag());
    }

    /**
     * Erzeugt einen Store über einem vorhandenen DAG.
     *
     * @param dag Ziel-DAG
     */
    public BranchingTimelineStore(MerkleTimelineDag dag) {
        this.dag = dag;
    }

    /**
     * Legt den Wurzel-Checkpoint an (Spielbeginn).
     *
     * @param label Beschreibung
     * @param state Anfangszustand
     * @return Wurzelknoten
     */
    public synchronized TimelineNode start(String label, Map<String, ?> state) {
        if (root != null) {
            throw new IllegalStateException("Timeline wurde bereits gestartet");
        }
        TimelineNode node = dag.commitState(state, List.of(), TimelineNode.ChoiceEdge.none(label));
        root = node.id();
        head = root;
        children.putIfAbsent(root, new LinkedHashSet<>());
        return node;
    }

    /**
     * Hängt einen linearen Checkpoint (ohne Auswahl) an den Kopf.
     *
     * @param label Beschreibung
     * @param state Zustand
     * @return neuer (oder inhaltsgleich vorhandener) Kopf
     */
    public synchronized TimelineNode advance(String label, Map<String, ?> state) {
        return append(state, TimelineNode.ChoiceEdge.none(label));
    }

    /**
     * Hängt einen Kapitelanfang an den Kopf und merkt ihn unter seinem Namen.
     *
     * @param chapter Kapitelname
     * @param state   Zustand
     * @return Kapitelknoten
     */
    public synchronized TimelineNode enterChapter(String chapter, Map<String, ?> state) {
        TimelineNode node = append(state, TimelineNode.ChoiceEdge.none("chapter:" + chapter));
        chapters.putIfAbsent(chapter, node.id());
        return node;
    }

    /**
     * Hängt das Ergebnis einer {@code menu}-Entscheidung als Kind an den Kopf.
     *
     * @param menuId      ID des Auswahlmenüs
     * @param optionIndex gewählte Option
     * @param optionLabel Optionstext
     * @param state       Zustand nach der Wahl
     * @return neuer Kopf
     */
    public synchronized TimelineNode choose(String menuId, int optionIndex, String optionLabel,
                                            Map<String, ?> state) {
        return append(state, new TimelineNode.ChoiceEdge(menuId, optionIndex, optionLabel));
    }

    /**
     * Lädt einen älteren Checkpoint: Der Kopf springt zurück, kein Knoten wird entfernt.
     *
     * @param nodeId Zielknoten
     * @return Zustand des Zielknotens
     */
    public synchronized Map<String, Object> load(ContentHash nodeId) {
        if (!children.containsKey(nodeId)) {
            throw new IllegalArgumentException("Unbekannter Checkpoint: " + nodeId);
        }
        head = nodeId;
        return dag.state(nodeId);
    }

    /**
     * Markiert den aktuellen Kopf als erreichtes Ending (bleibt dauerhaft erhalten).
     *
     * @param endingId Ending-ID
     * @return Ending-Knoten
     */
    public synchronized ContentHash markEnding(String endingId) {
        requireStarted();
        endings.putIfAbsent(endingId, head);
        return endings.get(endingId);
    }

    /**
     * Liefert den aktuellen Kopf.
     *
     * @return Kopf-ID
     */
    public synchronized ContentHash head() {
        requireStarted();
        return head;
    }

    /**
     * Liefert die Wurzel.
     *
     * @return Wurzel-ID
     */
    public synchronized ContentHash root() {
        requireStarted();
        return root;
    }

    /**
     * Liefert die Kind-Äste eines Knotens in Anlage-Reihenfolge.
     *
     * @param nodeId Knoten
     * @return Kinder
     */
    public synchronized List<ContentHash> children(ContentHash nodeId) {
        return List.copyOf(children.getOrDefault(nodeId, Set.of()));
    }

    /**
     * Liefert den Pfad von der Wurzel zum Knoten.
     *
     * @param nodeId Zielknoten
     * @return Knoten-IDs ab der Wurzel
     */
    public synchronized List<ContentHash> pathTo(ContentHash nodeId) {
        List<ContentHash> path = new ArrayList<>();
        ContentHash cursor = nodeId;
        while (cursor != null) {
            path.add(cursor);
            List<ContentHash> parents = dag.node(cursor)
                    .orElseThrow(() -> new IllegalArgumentException("Unbekannter Checkpoint"))
                    .parents();
            cursor = parents.isEmpty() ? null : parents.get(0);
        }
        Collections.reverse(path);
        return path;
    }

    /**
     * Liefert den Knoten eines Kapitelanfangs.
     *
     * @param chapter Kapitelname
     * @return Knoten, falls betreten
     */
    public synchronized Optional<ContentHash> chapter(String chapter) {
        return Optional.ofNullable(chapters.get(chapter));
    }

    /**
     * Liefert alle erreichten Endings.
     *
     * @return Ending-ID → Knoten (unveränderlich)
     */
    public synchronized Map<String, ContentHash> endings() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(endings));
    }

    /**
     * Liefert den Zustand eines Knotens.
     *
     * @param nodeId Knoten
     * @return dekodierter Zustand
     */
    public synchronized Map<String, Object> state(ContentHash nodeId) {
        return dag.state(nodeId);
    }

    /**
     * Liefert die Kante, über die ein Knoten erreicht wurde.
     *
     * @param nodeId Knoten
     * @return Choice-Kante
     */
    public synchronized TimelineNode.ChoiceEdge edge(ContentHash nodeId) {
        return dag.node(nodeId).orElseThrow(() -> new IllegalArgumentException("Unbekannter Checkpoint")).edge();
    }

    /**
     * Zählt die Blätter (Ast-Enden) des Verlaufs.
     *
     * @return Anzahl Äste
     */
    public synchronized int branchCount() {
        int leaves = 0;
        for (Set<ContentHash> c : children.values()) {
            if (c.isEmpty()) {
                leaves++;
            }
        }
        return leaves;
    }

    /**
     * Liefert den zugrunde liegenden DAG.
     *
     * @return DAG
     */
    public MerkleTimelineDag dag() {
        return dag;
    }

    private TimelineNode append(Map<String, ?> state, TimelineNode.ChoiceEdge edge) {
        requireStarted();
        TimelineNode node = dag.commitState(state, List.of(head), edge);
        children.get(head).add(node.id());
        children.putIfAbsent(node.id(), new LinkedHashSet<>());
        head = node.id();
        return node;
    }

    private void requireStarted() {
        if (root == null) {
            throw new IllegalStateException("Timeline wurde noch nicht gestartet");
        }
    }
}
