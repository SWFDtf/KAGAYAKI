package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Laufzeit eines {@link QuestGraph} ({@code #4026}). Der Tracker hält selbst keinen Zustand: aktive Phase, Status,
 * Ende, Pfad und abgeschlossene Ziele stehen ausschließlich unter {@code quest.<id>.*} im {@link StateStore} und
 * werden bei jeder Änderung sofort dorthin geschrieben. Dadurch wirken Save/Load ({@code .ksav}, {@code KST2}) und
 * Rollback ({@link RevertableStateStore}) ohne Zusatzcode auch auf Quests; bestehende Spielstände ohne
 * {@code quest.*}-Schlüssel gelten als „nicht begonnen“.
 *
 * <p>Schlüssel: {@code quest.<id>.status} ({@code active}/{@code completed}), {@code .phase} (aktiver Knoten),
 * {@code .ending}, {@code .path} (kommagetrennte besuchte Knoten), {@code .done.<ziel>} ({@code true}).</p>
 */
public final class QuestTracker {

    /** Status einer Quest. */
    public enum Status {
        /** Nicht begonnen. */
        INACTIVE,
        /** Läuft. */
        ACTIVE,
        /** Ein Ende wurde erreicht. */
        COMPLETED
    }

    private final QuestGraph graph;
    private final StateStore state;
    private final String prefix;

    /**
     * Bindet einen Graphen an einen Spielzustand.
     *
     * @param graph Quest-Graph
     * @param state Spielzustand
     */
    public QuestTracker(QuestGraph graph, StateStore state) {
        this.graph = Objects.requireNonNull(graph, "graph");
        this.state = Objects.requireNonNull(state, "state");
        this.prefix = "quest." + graph.id() + ".";
    }

    /**
     * Liefert den Graphen.
     *
     * @return Graph
     */
    public QuestGraph graph() {
        return graph;
    }

    /**
     * Liefert den Status (aus dem Spielzustand).
     *
     * @return Status
     */
    public Status status() {
        String s = state.getString(prefix + "status", "");
        return switch (s) {
            case "" -> Status.INACTIVE;
            case "active" -> Status.ACTIVE;
            case "completed" -> Status.COMPLETED;
            default -> throw new IllegalStateException("Ungültiger Quest-Status im Spielstand: " + s);
        };
    }

    /**
     * Liefert die aktive Phase.
     *
     * @return Knoten-ID oder {@code null}, wenn nicht begonnen
     * @throws IllegalStateException wenn der Spielstand einen unbekannten Knoten enthält
     */
    public String activePhase() {
        Object phase = state.get(prefix + "phase");
        if (phase == null) {
            return null;
        }
        String id = phase.toString();
        try {
            graph.node(id);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Spielstand verweist auf unbekannten Quest-Knoten " + id, e);
        }
        return id;
    }

    /**
     * Liefert das erreichte Ende.
     *
     * @return Knoten-ID oder {@code null}
     */
    public String ending() {
        Object ending = state.get(prefix + "ending");
        return ending == null ? null : ending.toString();
    }

    /**
     * Liefert den bisher besuchten Pfad.
     *
     * @return Knoten-IDs in Besuchsreihenfolge
     */
    public List<String> path() {
        String p = state.getString(prefix + "path", "");
        return p.isEmpty() ? List.of() : List.copyOf(Arrays.asList(p.split(",")));
    }

    /**
     * Liefert, ob ein Ziel abgeschlossen ist.
     *
     * @param objectiveId Ziel
     * @return {@code true}, wenn abgeschlossen
     */
    public boolean isDone(String objectiveId) {
        return state.getBoolean(prefix + "done." + objectiveId, false);
    }

    /**
     * Startet die Quest (idempotent) und rückt so weit wie möglich vor.
     *
     * @return aktive Phase
     */
    public String start() {
        if (status() == Status.INACTIVE) {
            state.set(prefix + "status", "active");
            enter(graph.startId());
            advance();
        }
        return activePhase();
    }

    /**
     * Schließt das aktive Ziel ab und rückt vor.
     *
     * @param objectiveId Ziel (muss die aktive Phase sein)
     * @return aktive Phase danach
     * @throws IllegalStateException wenn das Ziel nicht aktiv ist
     */
    public String completeObjective(String objectiveId) {
        if (status() != Status.ACTIVE || !objectiveId.equals(activePhase())
                || graph.node(objectiveId).kind() != QuestGraph.NodeKind.OBJECTIVE) {
            throw new IllegalStateException("Ziel nicht aktiv: " + objectiveId);
        }
        state.set(prefix + "done." + objectiveId, true);
        advance();
        return activePhase();
    }

    /**
     * Rückt vor, solange eine Kante der aktiven Phase passierbar ist: der Start immer, ein Ziel erst nach seinem
     * Abschluss; die erste erfüllte Kante in Deklarationsreihenfolge gewinnt. Wird ein Ende erreicht, ist die Quest
     * abgeschlossen. Terminiert, da der Graph zyklenfrei ist.
     *
     * @return {@code true}, wenn mindestens ein Schritt erfolgte
     */
    public boolean advance() {
        boolean moved = false;
        while (status() == Status.ACTIVE) {
            String current = activePhase();
            QuestGraph.Node node = graph.node(current);
            if (node.kind() == QuestGraph.NodeKind.ENDING) {
                state.set(prefix + "status", "completed");
                state.set(prefix + "ending", current);
                break;
            }
            if (node.kind() == QuestGraph.NodeKind.OBJECTIVE && !isDone(current)) {
                break;
            }
            QuestGraph.Edge chosen = null;
            for (QuestGraph.Edge e : graph.outgoing(current)) {
                if (e.gate().test(state)) {
                    chosen = e;
                    break;
                }
            }
            if (chosen == null) {
                break;
            }
            enter(chosen.to());
            moved = true;
        }
        return moved;
    }

    private void enter(String nodeId) {
        List<String> path = new ArrayList<>(path());
        path.add(nodeId);
        state.set(prefix + "phase", nodeId);
        state.set(prefix + "path", String.join(",", path));
    }
}
