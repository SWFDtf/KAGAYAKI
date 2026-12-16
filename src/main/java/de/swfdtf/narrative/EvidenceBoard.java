package de.swfdtf.narrative;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Graphmodell der Ermittlung ({@code #4230}): Hinweise, Widersprüche und Schlussregeln. Die Regeln bilden stets
 * einen DAG; eine Regel, die einen Zyklus schlösse, wird abgewiesen.
 */
public final class EvidenceBoard {

    private final Map<String, ClueNode> clues = new LinkedHashMap<>();
    private final Set<ContradictionEdge> contradictions = new LinkedHashSet<>();
    private final Map<String, DeductionRule> rules = new LinkedHashMap<>();

    /** Erzeugt ein leeres Brett. */
    public EvidenceBoard() {
    }

    /**
     * Fügt einen Hinweis hinzu.
     *
     * @param clue Hinweis
     * @throws IllegalArgumentException bei doppelter ID
     */
    public void addClue(ClueNode clue) {
        if (clues.putIfAbsent(clue.id(), clue) != null) {
            throw new IllegalArgumentException("Doppelter Hinweis: " + clue.id());
        }
    }

    /**
     * Fügt einen Widerspruch zwischen zwei vorhandenen Hinweisen hinzu.
     *
     * @param first  Hinweis-ID
     * @param second Hinweis-ID
     * @return {@code false}, wenn der Widerspruch schon bestand
     */
    public boolean addContradiction(String first, String second) {
        clue(first);
        clue(second);
        return contradictions.add(new ContradictionEdge(first, second));
    }

    /**
     * Fügt eine Schlussregel hinzu.
     *
     * @param rule Regel; alle Hinweise müssen existieren, die Ausgabe vom Typ {@link ClueType#DEDUCTION} sein
     * @throws IllegalArgumentException bei unbekannten Hinweisen, doppelter ID oder Eingabemenge
     * @throws IllegalStateException    wenn die Regel einen Zyklus schlösse
     */
    public void addRule(DeductionRule rule) {
        Objects.requireNonNull(rule, "rule");
        rule.inputs().forEach(this::clue);
        if (clue(rule.output()).type() != ClueType.DEDUCTION) {
            throw new IllegalArgumentException("Ausgabe ist keine Erkenntnis: " + rule.output());
        }
        if (rules.containsKey(rule.id()) || rules.values().stream().anyMatch(r -> r.inputs().equals(rule.inputs()))) {
            throw new IllegalArgumentException("Regel-ID oder Eingabemenge doppelt: " + rule.id());
        }
        rules.put(rule.id(), rule);
        try {
            deductionOrder();
        } catch (IllegalStateException e) {
            rules.remove(rule.id());
            throw e;
        }
    }

    /**
     * Liefert alle Hinweise so sortiert, dass jede Eingabe vor ihrer Erkenntnis steht (Kahn-Algorithmus).
     *
     * @return topologische Ordnung der Hinweis-IDs
     * @throws IllegalStateException bei einem Zyklus
     */
    public List<String> deductionOrder() {
        Map<String, List<String>> successors = new HashMap<>();
        Map<String, Integer> indegree = new HashMap<>();
        for (DeductionRule rule : rules.values()) {
            for (String input : rule.inputs()) {
                successors.computeIfAbsent(input, k -> new ArrayList<>()).add(rule.output());
                indegree.merge(rule.output(), 1, Integer::sum);
            }
        }
        Deque<String> ready = new ArrayDeque<>();
        clues.keySet().stream().filter(id -> !indegree.containsKey(id)).forEach(ready::add);
        List<String> order = new ArrayList<>(clues.size());
        while (!ready.isEmpty()) {
            String id = ready.remove();
            order.add(id);
            for (String next : successors.getOrDefault(id, List.of())) {
                if (indegree.merge(next, -1, Integer::sum) == 0) {
                    ready.add(next);
                }
            }
        }
        if (order.size() != clues.size()) {
            throw new IllegalStateException("Zyklus in den Schlussregeln");
        }
        return order;
    }

    /**
     * Liefert einen Hinweis.
     *
     * @param id Hinweis-ID
     * @return Hinweis
     * @throws IllegalArgumentException bei unbekannter ID
     */
    public ClueNode clue(String id) {
        ClueNode clue = clues.get(id);
        if (clue == null) {
            throw new IllegalArgumentException("Unbekannter Hinweis: " + id);
        }
        return clue;
    }

    /**
     * Prüft, ob ein Hinweis existiert.
     *
     * @param id Hinweis-ID
     * @return {@code true}, wenn vorhanden
     */
    public boolean hasClue(String id) {
        return clues.containsKey(id);
    }

    /**
     * Liefert alle Hinweise in Einfügereihenfolge.
     *
     * @return Kopie der Hinweise
     */
    public Collection<ClueNode> clues() {
        return List.copyOf(clues.values());
    }

    /**
     * Liefert alle Widersprüche.
     *
     * @return Kopie der Widersprüche
     */
    public List<ContradictionEdge> contradictions() {
        return List.copyOf(contradictions);
    }

    /**
     * Prüft, ob zwei Hinweise sich widersprechen: per Kante oder über unvereinbare Alibis.
     *
     * @param first  Hinweis-ID
     * @param second Hinweis-ID
     * @return {@code true} bei Widerspruch
     */
    public boolean contradicts(String first, String second) {
        ClueNode a = clue(first);
        ClueNode b = clue(second);
        return !first.equals(second) && (contradictions.contains(new ContradictionEdge(first, second))
                || a.alibis().stream().anyMatch(x -> b.alibis().stream().anyMatch(x::conflictsWith)));
    }

    /**
     * Liefert alle Regeln in Einfügereihenfolge.
     *
     * @return Kopie der Regeln
     */
    public List<DeductionRule> rules() {
        return List.copyOf(rules.values());
    }
}
