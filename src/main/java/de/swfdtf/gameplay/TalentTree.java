package de.swfdtf.gameplay;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Talent- und Skill-Baum als DAG mit Abhängigkeiten, Rang-Limits, Punktkosten und Respec ({@code #4049}).
 *
 * <p>Jeder Rang eines Talents addiert einen {@link ModifierLayer#FLAT}-Modifier auf den Stat des Talents im
 * {@link StatContainer}; Quelle ist {@code "talent:<id>"}. Ein Knoten darf nur auf bereits registrierte Knoten
 * verweisen, dadurch ist der Graph azyklisch. {@link #respec()} entfernt alle Talent-Modifier und erstattet exakt
 * die investierten Punkte.
 */
public final class TalentTree {

    /** Quelle der Stat-Modifier eines Talents beginnt mit diesem Präfix. */
    public static final String SOURCE_PREFIX = "talent:";

    /** Art der Abhängigkeitsprüfung. */
    public enum Requirement {
        /** {@code RequiresAny}: mindestens eine Vorgabe erfüllt. */
        ANY,
        /** {@code RequiresAll}: alle Vorgaben erfüllt. */
        ALL
    }

    /**
     * Vorgaben-Rang eines Vorgängerknotens.
     *
     * @param nodeId  Vorgänger-ID
     * @param minRank benötigter Rang ({@code >= 1})
     */
    public record Prerequisite(String nodeId, int minRank) {
        /** Prüft die Komponenten. */
        public Prerequisite {
            Objects.requireNonNull(nodeId, "nodeId");
            if (minRank < 1) {
                throw new IllegalArgumentException("minRank < 1");
            }
        }
    }

    /**
     * Talentknoten.
     *
     * @param id             eindeutige ID
     * @param maxRank        Rang-Limit ({@code >= 1})
     * @param costPerRank    Punktkosten je Rang ({@code >= 1})
     * @param requirement    Art der Vorgabenprüfung
     * @param prerequisites  Vorgaben; leer = immer verfügbar
     * @param statName       betroffener Stat im {@link StatContainer}
     * @param valuePerRank   FLAT-Wert je Rang
     */
    public record Node(String id, int maxRank, int costPerRank, Requirement requirement,
                       List<Prerequisite> prerequisites, String statName, double valuePerRank) {
        /** Prüft die Komponenten. */
        public Node {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(requirement, "requirement");
            Objects.requireNonNull(statName, "statName");
            prerequisites = List.copyOf(prerequisites);
            if (maxRank < 1 || costPerRank < 1) {
                throw new IllegalArgumentException("Ungültiger Talentknoten " + id);
            }
        }
    }

    private final StatContainer stats;
    private final Map<String, Node> nodes = new HashMap<>();
    private final Map<String, Integer> ranks = new HashMap<>();
    private int available;
    private int spent;

    /**
     * Erzeugt einen Talentbaum.
     *
     * @param stats          Stat-Container, auf den die Ränge wirken
     * @param startingPoints verfügbare Startpunkte ({@code >= 0})
     */
    public TalentTree(StatContainer stats, int startingPoints) {
        this.stats = Objects.requireNonNull(stats, "stats");
        if (startingPoints < 0) {
            throw new IllegalArgumentException("startingPoints < 0");
        }
        this.available = startingPoints;
    }

    /**
     * Registriert einen Knoten. Vorgänger müssen bereits registriert sein und den geforderten Rang erreichen können.
     *
     * @param node Knoten
     */
    public void add(Node node) {
        Objects.requireNonNull(node, "node");
        if (nodes.containsKey(node.id())) {
            throw new IllegalArgumentException("Talent bereits registriert: " + node.id());
        }
        for (Prerequisite prerequisite : node.prerequisites()) {
            Node parent = nodes.get(prerequisite.nodeId());
            if (parent == null || parent.maxRank() < prerequisite.minRank()) {
                throw new IllegalArgumentException("Ungültige Vorgabe von " + node.id() + ": "
                        + prerequisite.nodeId());
            }
        }
        if (!stats.has(node.statName())) {
            throw new IllegalArgumentException("Unbekannter Stat: " + node.statName());
        }
        nodes.put(node.id(), node);
    }

    /**
     * Prüft, ob ein Rang gekauft werden kann.
     *
     * @param nodeId Knoten
     * @return {@code true}, wenn Vorgaben, Rang-Limit und Punkte passen
     */
    public boolean canInvest(String nodeId) {
        Node node = require(nodeId);
        return rank(nodeId) < node.maxRank() && available >= node.costPerRank() && prerequisitesMet(node);
    }

    /**
     * Kauft einen Rang und wendet den Modifier an.
     *
     * @param nodeId Knoten
     * @return {@code true}, wenn der Rang gekauft wurde
     */
    public boolean invest(String nodeId) {
        if (!canInvest(nodeId)) {
            return false;
        }
        Node node = nodes.get(nodeId);
        ranks.merge(nodeId, 1, Integer::sum);
        available -= node.costPerRank();
        spent += node.costPerRank();
        stats.addModifier(node.statName(),
                new StatModifier(SOURCE_PREFIX + nodeId, ModifierLayer.FLAT, node.valuePerRank()));
        return true;
    }

    /**
     * Setzt den Baum vollständig zurück: alle Talent-Modifier fallen weg, alle investierten Punkte werden erstattet.
     *
     * @return erstattete Punkte
     */
    public int respec() {
        int refund = spent;
        for (String nodeId : ranks.keySet()) {
            stats.removeModifiersFrom(SOURCE_PREFIX + nodeId);
        }
        ranks.clear();
        available += refund;
        spent = 0;
        return refund;
    }

    /**
     * Liefert den aktuellen Rang eines Knotens.
     *
     * @param nodeId Knoten
     * @return Rang ({@code 0} = nicht gekauft)
     */
    public int rank(String nodeId) {
        require(nodeId);
        return ranks.getOrDefault(nodeId, 0);
    }

    /**
     * Liefert die noch verfügbaren Punkte.
     *
     * @return Punkte
     */
    public int availablePoints() {
        return available;
    }

    /**
     * Liefert die investierten Punkte.
     *
     * @return Punkte
     */
    public int spentPoints() {
        return spent;
    }

    private boolean prerequisitesMet(Node node) {
        if (node.prerequisites().isEmpty()) {
            return true;
        }
        boolean any = false;
        boolean all = true;
        for (Prerequisite prerequisite : node.prerequisites()) {
            boolean met = rank(prerequisite.nodeId()) >= prerequisite.minRank();
            any |= met;
            all &= met;
        }
        return node.requirement() == Requirement.ANY ? any : all;
    }

    private Node require(String nodeId) {
        Node node = nodes.get(Objects.requireNonNull(nodeId, "nodeId"));
        if (node == null) {
            throw new IllegalArgumentException("Unbekanntes Talent: " + nodeId);
        }
        return node;
    }
}
