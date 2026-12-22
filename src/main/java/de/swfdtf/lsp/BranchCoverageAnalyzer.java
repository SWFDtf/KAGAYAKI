package de.swfdtf.lsp;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.ConditionGuard;
import de.swfdtf.narrative.GuardExpr;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pfadabdeckungs-Analyse für Verzweigungen ({@code #5315}).
 *
 * <p>Die Analyse zählt die Story-Pfade von den Einstiegsknoten bis zu einer Tiefe auf. Jede Kante trägt eine
 * Bedingung ({@link ConditionGuard}); daraus werden Flag-Forderungen abgeleitet: ein Wort {@code flag} verlangt
 * {@code flag = wahr}, {@code not flag} verlangt {@code flag = falsch}, {@code flag == true} bzw.
 * {@code flag != false} entsprechend, verknüpft über {@code &&}. Ein Pfad ist nur machbar, wenn seine Forderungen
 * widerspruchsfrei bleiben. Ein Ende (Knoten ohne ausgehende Kanten), das strukturell erreichbar ist, aber auf keinem
 * machbaren Pfad, wird als unerreichbar gemeldet, mit dem Widerspruch als Begründung.</p>
 *
 * <p>Nicht modelliert: Flags, die auf dem Pfad selbst gesetzt werden, sowie Bedingungen mit Vergleichen oder
 * Funktionsaufrufen; solche Forderungen werden nicht ausgewertet und blockieren daher nie einen Pfad. Ein Ende, das
 * nur über Pfade erreichbar ist, die die Tiefengrenze abschneidet, bleibt unbewertet und wird nicht gemeldet.</p>
 */
final class BranchCoverageAnalyzer {

    /** Ergebnis der Analyse. */
    record Report(List<StoryNode> reachableEnds, List<Unreachable> unreachableEnds) {

        /** Kopiert die Listen. */
        Report {
            reachableEnds = List.copyOf(reachableEnds);
            unreachableEnds = List.copyOf(unreachableEnds);
        }
    }

    /**
     * Ein nie erreichbares Ende.
     *
     * @param end    das Ende
     * @param reason Begründung mit dem widersprüchlichen Flag
     */
    record Unreachable(StoryNode end, String reason) {
    }

    private final StoryGraph graph;
    private final int maxDepth;
    private final Map<Integer, Set<Integer>> endCache = new HashMap<>();
    private final Set<Integer> reached = new HashSet<>();
    private final Set<Integer> truncated = new HashSet<>();
    private final Map<Integer, String> conflicts = new HashMap<>();

    private BranchCoverageAnalyzer(StoryGraph graph, int maxDepth) {
        this.graph = graph;
        this.maxDepth = maxDepth;
    }

    /**
     * Analysiert alle Pfade des Graphen bis zur angegebenen Tiefe.
     *
     * @param graph    Story-Graph
     * @param maxDepth höchste Anzahl Kanten je Pfad, ab 1
     * @return Report mit erreichbaren und unerreichbaren Enden
     * @throws IllegalArgumentException wenn {@code maxDepth} kleiner als 1 ist
     */
    static Report analyze(StoryGraph graph, int maxDepth) {
        Objects.requireNonNull(graph, "graph must not be null");
        if (maxDepth < 1) {
            throw new IllegalArgumentException("maxDepth must be >= 1");
        }
        return new BranchCoverageAnalyzer(graph, maxDepth).run();
    }

    /**
     * Leitet die Flag-Forderungen einer Bedingung ab. Nicht auswertbare Teile liefern keine Forderung.
     *
     * @param guard Bedingung, {@code null} für eine ungeknüpfte Kante
     * @return Forderungen als Paare aus Flag und Wahrheitswert
     */
    static List<Map.Entry<String, Boolean>> requirementsOf(ConditionGuard guard) {
        List<Map.Entry<String, Boolean>> out = new ArrayList<>();
        if (guard != null) {
            collect(guard.ast(), false, out);
        }
        return out;
    }

    private static void collect(GuardExpr expr, boolean negated, List<Map.Entry<String, Boolean>> out) {
        switch (expr) {
            case GuardExpr.Ref ref -> out.add(Map.entry(ref.name(), !negated));
            case GuardExpr.Unary unary when "!".equals(unary.op()) -> collect(unary.operand(), !negated, out);
            case GuardExpr.Binary binary when "&&".equals(binary.op()) && !negated -> {
                collect(binary.left(), false, out);
                collect(binary.right(), false, out);
            }
            case GuardExpr.Binary binary when ("==".equals(binary.op()) || "!=".equals(binary.op()))
                    && binary.left() instanceof GuardExpr.Ref ref
                    && binary.right() instanceof GuardExpr.Literal literal
                    && literal.kind() == GuardExpr.LiteralKind.BOOLEAN -> {
                boolean literalValue = Boolean.parseBoolean(literal.text());
                boolean equal = "==".equals(binary.op());
                out.add(Map.entry(ref.name(), (literalValue == equal) != negated));
            }
            default -> {
                // Nicht auswertbare Teile (Vergleiche, Oder, Aufrufe) erzeugen keine Forderung.
            }
        }
    }

    private Report run() {
        List<StoryNode> entries = new ArrayList<>();
        for (StoryNode node : graph.nodes()) {
            if (graph.incoming(node.id()).isEmpty()) {
                entries.add(node);
            }
        }
        for (StoryNode entry : entries) {
            structuralEnds(entry.id());
            explore(entry.id(), new LinkedHashMap<>(), new HashSet<>(), 0);
        }

        Set<Integer> allEnds = new HashSet<>();
        for (StoryNode entry : entries) {
            allEnds.addAll(structuralEnds(entry.id()));
        }
        List<StoryNode> reachable = new ArrayList<>();
        List<Unreachable> unreachable = new ArrayList<>();
        for (int endId : allEnds.stream().sorted().toList()) {
            StoryNode end = graph.node(endId);
            if (reached.contains(endId)) {
                reachable.add(end);
            } else if (!truncated.contains(endId)) {
                unreachable.add(new Unreachable(end, conflicts.getOrDefault(endId,
                        "keine widerspruchsfreie Bedingung führt zu diesem Ende")));
            }
        }
        return new Report(reachable, unreachable);
    }

    /**
     * Ein Ende ist ein Knoten ohne ausgehende Kanten. Liefert alle Enden, die ohne Rücksicht auf Bedingungen von
     * {@code id} aus erreichbar sind (Breitensuche, damit Schleifen die Ergebnisse nicht verfälschen).
     */
    private Set<Integer> structuralEnds(int id) {
        Set<Integer> cached = endCache.get(id);
        if (cached != null) {
            return cached;
        }
        Set<Integer> ends = new HashSet<>();
        Set<Integer> visited = new HashSet<>();
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(id);
        visited.add(id);
        while (!queue.isEmpty()) {
            int current = queue.poll();
            List<ChoiceEdge> outgoing = graph.outgoing(current);
            if (outgoing.isEmpty()) {
                ends.add(current);
            }
            for (ChoiceEdge edge : outgoing) {
                if (visited.add(edge.to())) {
                    queue.add(edge.to());
                }
            }
        }
        endCache.put(id, ends);
        return ends;
    }

    private void explore(int id, Map<String, Boolean> requirements, Set<Integer> onPath, int depth) {
        List<ChoiceEdge> outgoing = graph.outgoing(id);
        if (outgoing.isEmpty()) {
            reached.add(id);
            return;
        }
        if (depth >= maxDepth) {
            truncated.addAll(structuralEnds(id));
            return;
        }
        onPath.add(id);
        for (ChoiceEdge edge : outgoing) {
            if (onPath.contains(edge.to())) {
                continue;
            }
            Map<String, Boolean> next = merge(requirements, edge);
            if (next == null) {
                Set<Integer> ends = structuralEnds(edge.to());
                for (int end : ends) {
                    conflicts.putIfAbsent(end, conflictReason(requirements, edge));
                }
                continue;
            }
            explore(edge.to(), next, onPath, depth + 1);
        }
        onPath.remove(id);
    }

    /** Fügt die Forderungen der Kante hinzu; {@code null} bei Widerspruch. */
    private static Map<String, Boolean> merge(Map<String, Boolean> requirements, ChoiceEdge edge) {
        Map<String, Boolean> merged = new LinkedHashMap<>(requirements);
        for (Map.Entry<String, Boolean> entry : requirementsOf(edge.guard())) {
            Boolean previous = merged.putIfAbsent(entry.getKey(), entry.getValue());
            if (previous != null && previous != entry.getValue()) {
                return null;
            }
        }
        return merged;
    }

    private String conflictReason(Map<String, Boolean> requirements, ChoiceEdge edge) {
        for (Map.Entry<String, Boolean> entry : requirementsOf(edge.guard())) {
            Boolean previous = requirements.get(entry.getKey());
            if (previous != null && previous != entry.getValue()) {
                return "Flag '" + entry.getKey() + "' muss zugleich wahr und falsch sein (Kante "
                        + edge.from() + " -> " + edge.to() + ", Zeile " + edge.lineNumber() + ")";
            }
        }
        return "widersprüchliche Flag-Forderungen";
    }
}
