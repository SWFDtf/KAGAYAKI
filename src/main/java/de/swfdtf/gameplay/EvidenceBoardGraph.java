package de.swfdtf.gameplay;

import de.swfdtf.state.StateStore;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Indizien-Graph und Widerspruchs-Engine für Verhöre ({@code #3033}). Beweise und Aussagen sind Knoten mit
 * zeitgestempelten Behauptungen; gerichtete Kanten sagen „stützt“ oder „widerlegt“.
 *
 * <p>Ein Beweis widerspricht einer Aussage, wenn er selbst oder ein von ihm (transitiv) gestützter Knoten eine
 * {@code REFUTES}-Kante zu ihr hat oder eine Behauptung trägt, die zur selben Zeit für dasselbe Subjekt und
 * Attribut einen anderen Wert nennt. Glaubwürdigkeit und widerlegte Aussagen stehen im {@link StateStore}.</p>
 */
public final class EvidenceBoardGraph {

    /** Startwert der Glaubwürdigkeit. */
    public static final int MAX_CREDIBILITY = 100;
    private static final String CREDIBILITY = "evidence.credibility";

    /** Knotenart. */
    public enum Kind {
        /** Vorlegbares Beweisstück. */
        EVIDENCE,
        /** Zeugenaussage. */
        STATEMENT
    }

    /** Kantenart. */
    public enum Relation {
        /** Quelle stützt Ziel. */
        SUPPORTS,
        /** Quelle widerlegt Ziel. */
        REFUTES
    }

    /**
     * Zeitgestempelte Behauptung über das Intervall {@code [from, to]}.
     *
     * @param subject   Subjekt
     * @param attribute Attribut (z. B. {@code ort})
     * @param value     Wert
     * @param from      Beginn (Zeitstempel)
     * @param to        Ende (inklusive)
     */
    public record Claim(String subject, String attribute, String value, long from, long to) {
        /** Prüft die Werte. */
        public Claim {
            Objects.requireNonNull(subject, "subject");
            Objects.requireNonNull(attribute, "attribute");
            Objects.requireNonNull(value, "value");
            if (to < from) {
                throw new IllegalArgumentException("to < from");
            }
        }

        /**
         * Prüft den logischen Widerspruch zu einer anderen Behauptung.
         *
         * @param other andere Behauptung
         * @return {@code true} bei Widerspruch
         */
        public boolean contradicts(Claim other) {
            return subject.equals(other.subject) && attribute.equals(other.attribute)
                    && !value.equals(other.value) && from <= other.to && other.from <= to;
        }
    }

    /**
     * Ergebnis eines Vorlegens.
     *
     * @param contradiction ob der Beweis die Aussage widerlegt
     * @param credibility   Glaubwürdigkeit danach
     * @param counterLabel  ausgelöstes Konter-Label oder {@code null}
     */
    public record Verdict(boolean contradiction, int credibility, String counterLabel) {
    }

    private record Node(Kind kind, List<Claim> claims, String counterLabel) {
    }

    private record Edge(String to, Relation relation) {
    }

    private final StateStore state;
    private final Consumer<String> labelHook;
    private final int penalty;
    private final Map<String, Node> nodes = new LinkedHashMap<>();
    private final Map<String, Set<Edge>> edges = new LinkedHashMap<>();

    /**
     * Erzeugt einen leeren Graphen.
     *
     * @param state     Spielzustand
     * @param labelHook Empfänger der Konter-Labels
     * @param penalty   Abzug je falschem Beweisstück ({@code >= 1})
     */
    public EvidenceBoardGraph(StateStore state, Consumer<String> labelHook, int penalty) {
        this.state = Objects.requireNonNull(state, "state");
        this.labelHook = Objects.requireNonNull(labelHook, "labelHook");
        if (penalty < 1) {
            throw new IllegalArgumentException("penalty < 1");
        }
        this.penalty = penalty;
    }

    /**
     * Fügt ein Beweisstück hinzu.
     *
     * @param id     eindeutige ID
     * @param claims Behauptungen
     */
    public void addEvidence(String id, Claim... claims) {
        add(id, new Node(Kind.EVIDENCE, List.of(claims), null));
    }

    /**
     * Fügt eine Aussage hinzu.
     *
     * @param id           eindeutige ID
     * @param counterLabel Label, das beim Widerlegen ausgelöst wird
     * @param claims       Behauptungen
     */
    public void addStatement(String id, String counterLabel, Claim... claims) {
        add(id, new Node(Kind.STATEMENT, List.of(claims), Objects.requireNonNull(counterLabel, "counterLabel")));
    }

    /**
     * Fügt eine gerichtete Kante hinzu.
     *
     * @param from     Quelle
     * @param relation Art
     * @param to       Ziel
     */
    public void link(String from, Relation relation, String to) {
        node(from);
        node(to);
        edges.computeIfAbsent(from, k -> new LinkedHashSet<>()).add(new Edge(to, relation));
    }

    /**
     * Legt im Verhör ein Beweisstück gegen eine Aussage vor (Skriptbefehl {@code present_evidence}). Eine bereits
     * widerlegte Aussage ändert nichts mehr.
     *
     * @param statementId Aussage
     * @param evidenceId  Beweisstück
     * @return Ergebnis
     * @throws IllegalArgumentException bei unbekannten oder falsch typisierten IDs
     */
    public Verdict presentEvidence(String statementId, String evidenceId) {
        Node statement = node(statementId);
        if (statement.kind() != Kind.STATEMENT || node(evidenceId).kind() != Kind.EVIDENCE) {
            throw new IllegalArgumentException("Erwartet Aussage und Beweisstück: " + statementId + ", " + evidenceId);
        }
        if (isRefuted(statementId)) {
            return new Verdict(true, credibility(), null);
        }
        if (!contradicts(evidenceId, statementId)) {
            int left = Math.max(0, credibility() - penalty);
            state.set(CREDIBILITY, left);
            return new Verdict(false, left, null);
        }
        state.set("evidence.refuted." + statementId, true);
        labelHook.accept(statement.counterLabel());
        return new Verdict(true, credibility(), statement.counterLabel());
    }

    /**
     * Prüft ohne Nebenwirkung, ob ein Beweis eine Aussage widerlegt.
     *
     * @param evidenceId  Beweisstück
     * @param statementId Aussage
     * @return {@code true} bei Widerspruch
     */
    public boolean contradicts(String evidenceId, String statementId) {
        Node statement = node(statementId);
        Deque<String> open = new ArrayDeque<>(List.of(evidenceId));
        Set<String> seen = new HashSet<>(open);
        while (!open.isEmpty()) {
            String id = open.poll();
            for (Claim claim : node(id).claims()) {
                if (statement.claims().stream().anyMatch(claim::contradicts)) {
                    return true;
                }
            }
            for (Edge edge : edges.getOrDefault(id, Set.of())) {
                if (edge.relation() == Relation.REFUTES && edge.to().equals(statementId)) {
                    return true;
                }
                if (edge.relation() == Relation.SUPPORTS && !edge.to().equals(statementId) && seen.add(edge.to())) {
                    open.add(edge.to());
                }
            }
        }
        return false;
    }

    /**
     * Liefert die Glaubwürdigkeit.
     *
     * @return {@code 0..100}
     */
    public int credibility() {
        return state.getInt(CREDIBILITY, MAX_CREDIBILITY);
    }

    /**
     * Prüft, ob eine Aussage widerlegt ist.
     *
     * @param statementId Aussage
     * @return {@code true}, wenn widerlegt
     */
    public boolean isRefuted(String statementId) {
        return state.getBoolean("evidence.refuted." + statementId, false);
    }

    private void add(String id, Node node) {
        if (nodes.putIfAbsent(Objects.requireNonNull(id, "id"), node) != null) {
            throw new IllegalArgumentException("Doppelter Knoten: " + id);
        }
    }

    private Node node(String id) {
        Node node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("Unbekannter Knoten: " + id);
        }
        return node;
    }
}
