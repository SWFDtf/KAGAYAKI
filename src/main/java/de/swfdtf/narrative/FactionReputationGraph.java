package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Fraktions-Reputations-Graph ({@code #4248}): überträgt die tatsächlich angewandten Beziehungsdeltas einzelner
 * Charaktere gewichtet auf Fraktionswerte.
 *
 * <p>Ein Delta {@code from → to} eines Mitglieds ändert die Haltung seiner Fraktion gegenüber {@code to} um
 * {@code delta · Mitgliedsfaktor}. Von dort läuft es in Breitensuche über Fraktionskanten weiter; je Sprung gilt
 * {@code Wert · Kantengewicht · Dämpfung}. Jede Fraktion wird je Delta höchstens einmal erreicht (kürzester Weg,
 * bei Gleichstand die alphabetisch erste Vorgängerfraktion), Zyklen sind daher unkritisch.</p>
 *
 * <p>Alle Faktoren sind Millionstel ({@link #PPM} = 1,0) und werden in Ganzzahlarithmetik mit Abschneiden Richtung 0
 * je Multiplikation angewandt. Fraktionswerte sind Festkomma-Einheiten wie im {@link RelationshipGraph} und
 * unbegrenzt. Rollbacks des Graphen werden bitgenau nachvollzogen. Nicht threadsicher.</p>
 */
public final class FactionReputationGraph implements RelationshipGraph.ChangeListener {

    /** Faktor 1,0 in Millionsteln. */
    public static final long PPM = 1_000_000L;

    private record Stance(String faction, CharacterId toward, RelationAxis axis) {
    }

    private record Change(long tick, Stance stance, long amount) {
    }

    private final long dampingPpm;
    private final Map<CharacterId, Map<String, Long>> members = new TreeMap<>();
    private final Map<String, Map<String, Long>> links = new TreeMap<>();
    private final Map<Stance, Long> values = new HashMap<>();
    private final List<Change> changes = new ArrayList<>();

    /**
     * Erzeugt den Graphen und meldet ihn am Beziehungsgraphen an.
     *
     * @param graph      Quelle der Deltas
     * @param dampingPpm Dämpfung je Fraktionssprung in Millionsteln ({@code 0..PPM})
     */
    public FactionReputationGraph(RelationshipGraph graph, long dampingPpm) {
        if (dampingPpm < 0 || dampingPpm > PPM) {
            throw new IllegalArgumentException("Dämpfung außerhalb 0..PPM: " + dampingPpm);
        }
        this.dampingPpm = dampingPpm;
        graph.addChangeListener(this);
    }

    /**
     * Ordnet einen Charakter einer Fraktion zu (Fraktionsführer erhalten einen höheren Faktor).
     *
     * @param faction   Fraktion
     * @param character Mitglied
     * @param factorPpm Übertragungsfaktor in Millionsteln
     */
    public void addMember(String faction, CharacterId character, long factorPpm) {
        Objects.requireNonNull(faction, "faction");
        Objects.requireNonNull(character, "character");
        members.computeIfAbsent(character, c -> new TreeMap<>()).put(faction, factorPpm);
    }

    /**
     * Verknüpft zwei Fraktionen gerichtet; negative Gewichte modellieren Rivalen.
     *
     * @param from      Quellfraktion
     * @param to        Zielfraktion
     * @param weightPpm Gewicht in Millionsteln
     */
    public void link(String from, String to, long weightPpm) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        links.computeIfAbsent(from, f -> new TreeMap<>()).put(to, weightPpm);
    }

    /**
     * Liefert die Reputation in Festkomma-Einheiten.
     *
     * @param faction Fraktion
     * @param toward  Charakter, dem die Haltung gilt
     * @param axis    Achse
     * @return Wert (0, wenn unbekannt)
     */
    public long value(String faction, CharacterId toward, RelationAxis axis) {
        return values.getOrDefault(new Stance(faction, toward, axis), 0L);
    }

    @Override
    public void onApplied(RelationshipGraph.Batch batch) {
        for (RelationDelta delta : batch.applied()) {
            Map<String, Long> factions = members.get(delta.from());
            if (factions == null || delta.amount() == 0) {
                continue;
            }
            factions.forEach((faction, factor) -> propagate(batch.tick(), faction, scale(delta.amount(), factor),
                    delta));
        }
    }

    @Override
    public void onRolledBack(long tick) {
        // Nicht nur vom Ende: verschachtelte Transaktionen aus Rückrufen stehen vor der äußeren im Log.
        changes.removeIf(c -> {
            boolean undo = c.tick() > tick;
            if (undo) {
                values.merge(c.stance(), -c.amount(), Math::addExact);
            }
            return undo;
        });
    }

    private void propagate(long tick, String source, long amount, RelationDelta delta) {
        Set<String> seen = new HashSet<>(Set.of(source));
        Map<String, Long> frontier = new TreeMap<>(Map.of(source, amount));
        while (!frontier.isEmpty()) {
            Map<String, Long> next = new TreeMap<>();
            for (Map.Entry<String, Long> e : frontier.entrySet()) {
                Stance stance = new Stance(e.getKey(), delta.to(), delta.axis());
                values.merge(stance, e.getValue(), Math::addExact);
                changes.add(new Change(tick, stance, e.getValue()));
                links.getOrDefault(e.getKey(), Map.of()).forEach((target, weight) -> {
                    long passed = scale(scale(e.getValue(), weight), dampingPpm);
                    if (passed != 0 && seen.add(target)) {
                        next.put(target, passed);
                    }
                });
            }
            frontier = next;
        }
    }

    private static long scale(long amount, long ppm) {
        return Math.multiplyExact(amount, ppm) / PPM;
    }
}
