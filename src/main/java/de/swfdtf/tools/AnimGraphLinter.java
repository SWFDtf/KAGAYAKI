package de.swfdtf.tools;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Statische Validierung für {@link AnimGraphDocument}-Graphen ({@code #4937}).
 *
 * <p>Erkennt unerreichbare Knoten und Zustände, fehlende oder defekte Übergänge, Zustandszyklen ohne Ausgang
 * (SCCs ohne ausgehende Kante) sowie deklarierte, aber ungenutzte Parameter.</p>
 */
public final class AnimGraphLinter {

    /**
     * Art eines gefundenen Graph-Fehlers.
     */
    public enum IssueKind {
        /** Kein Ausgangsknoten definiert oder Ausgang existiert nicht. */
        MISSING_OUTPUT,
        /** Knoten ist vom Ausgang nicht erreichbar. */
        UNREACHABLE_NODE,
        /** Zustand ist vom Startzustand nicht erreichbar. */
        UNREACHABLE_STATE,
        /** Übergang fehlt oder referenziert einen unbekannten Zustand. */
        MISSING_TRANSITION,
        /** Stark zusammenhängende Komponente von Zuständen besitzt keinen Ausgang. */
        CYCLE_WITHOUT_EXIT,
        /** Deklarierter Parameter wird nirgends referenziert. */
        UNUSED_PARAMETER
    }

    /**
     * Einzelner Diagnosefund.
     *
     * @param kind Fehlerart
     * @param target betroffener Knoten-, Zustands- oder Parametername
     * @param message verständliche Fehlerbeschreibung
     */
    public record Issue(IssueKind kind, String target, String message) {
    }

    /**
     * Zusammenfassung eines Lint-Laufs.
     *
     * @param issues gefundene Probleme (unveränderlich)
     */
    public record Report(List<Issue> issues) {
        /**
         * Kopiert die Befundliste unveränderlich.
         *
         * @param issues Liste der Befunde
         */
        public Report {
            issues = List.copyOf(issues);
        }

        /**
         * Prüft, ob keine Fehler gefunden wurden.
         *
         * @return {@code true} bei sauberem Graph
         */
        public boolean isClean() {
            return issues.isEmpty();
        }

        /**
         * Zählt alle Befunde einer bestimmten Art.
         *
         * @param kind Fehlerart
         * @return Anzahl
         */
        public long count(IssueKind kind) {
            return issues.stream().filter(i -> i.kind() == kind).count();
        }

        /**
         * Prüft, ob mindestens ein Befund der angegebenen Art vorliegt.
         *
         * @param kind Fehlerart
         * @return {@code true} bei Treffer
         */
        public boolean hasIssue(IssueKind kind) {
            return count(kind) > 0;
        }
    }

    /**
     * Erzeugt einen neuen Animations-Graph-Linter.
     */
    public AnimGraphLinter() {
    }

    /**
     * Prüft das übergebene {@link AnimGraphDocument} auf strukturelle und semantische Fehler.
     *
     * @param doc zu prüfendes Dokument
     * @return Lint-Bericht
     */
    public Report lint(AnimGraphDocument doc) {
        Objects.requireNonNull(doc, "doc");
        List<Issue> issues = new ArrayList<>();
        Map<String, AnimGraphDocument.Node> byId = new HashMap<>();
        for (AnimGraphDocument.Node node : doc.nodes) {
            byId.put(node.id, node);
        }

        // 1. Ausgang und Knotenerreichbarkeit
        if (doc.output == null || !byId.containsKey(doc.output)) {
            issues.add(new Issue(IssueKind.MISSING_OUTPUT, String.valueOf(doc.output),
                    "Ausgangsknoten fehlt oder existiert nicht"));
        } else {
            Set<String> reachableNodes = collectReachableNodes(doc.output, byId);
            for (AnimGraphDocument.Node node : doc.nodes) {
                if (!reachableNodes.contains(node.id)) {
                    issues.add(new Issue(IssueKind.UNREACHABLE_NODE, node.id,
                            "Knoten '" + node.id + "' ist vom Ausgang nicht erreichbar"));
                }
            }
        }

        // 2. Genutzte Parameter sammeln & Zustandsautomaten prüfen
        Set<String> usedParams = new HashSet<>();
        for (AnimGraphDocument.Node node : doc.nodes) {
            collectUsedParams(node, usedParams);
            if (node.kind == AnimGraphDocument.Kind.STATE_MACHINE) {
                lintStateMachine(node, issues);
            }
        }

        // 3. Ungenutzte Parameter
        for (String param : doc.parameters.keySet()) {
            if (!usedParams.contains(param)) {
                issues.add(new Issue(IssueKind.UNUSED_PARAMETER, param,
                        "Parameter '" + param + "' wird im Graph nicht verwendet"));
            }
        }
        return new Report(issues);
    }

    private Set<String> collectReachableNodes(String root, Map<String, AnimGraphDocument.Node> byId) {
        Set<String> visited = new HashSet<>();
        ArrayDeque<String> queue = new ArrayDeque<>();
        queue.add(root);
        visited.add(root);
        while (!queue.isEmpty()) {
            AnimGraphDocument.Node n = byId.get(queue.poll());
            if (n == null) {
                continue;
            }
            if (n.input != null && byId.containsKey(n.input) && visited.add(n.input)) {
                queue.add(n.input);
            }
            for (AnimGraphDocument.BlendEntry entry : n.entries) {
                if (entry.node != null && byId.containsKey(entry.node) && visited.add(entry.node)) {
                    queue.add(entry.node);
                }
            }
            for (AnimGraphDocument.State state : n.states) {
                if (state.node != null && byId.containsKey(state.node) && visited.add(state.node)) {
                    queue.add(state.node);
                }
            }
        }
        return visited;
    }

    private static void collectUsedParams(AnimGraphDocument.Node node, Set<String> used) {
        if (node.parameter != null) {
            used.add(node.parameter);
        }
        if (node.targetX != null) {
            used.add(node.targetX);
        }
        if (node.targetY != null) {
            used.add(node.targetY);
        }
        if (node.targetZ != null) {
            used.add(node.targetZ);
        }
        if (node.weightParameter != null) {
            used.add(node.weightParameter);
        }
        for (AnimGraphDocument.Transition t : node.transitions) {
            for (AnimGraphDocument.Condition c : t.conditions) {
                if (c.parameter != null) {
                    used.add(c.parameter);
                }
            }
        }
    }

    private static void lintStateMachine(AnimGraphDocument.Node sm, List<Issue> issues) {
        Set<String> stateNames = new HashSet<>();
        Map<String, Set<String>> adj = new HashMap<>();
        for (AnimGraphDocument.State state : sm.states) {
            stateNames.add(state.name);
            adj.put(state.name, new HashSet<>());
        }
        if (stateNames.isEmpty()) {
            return;
        }

        // Übergänge auf fehlende Zustände prüfen & Adjazenzliste bauen
        for (AnimGraphDocument.Transition t : sm.transitions) {
            boolean validFrom = "*".equals(t.from) || stateNames.contains(t.from);
            boolean validTo = stateNames.contains(t.to);
            if (!validFrom || !validTo) {
                issues.add(new Issue(IssueKind.MISSING_TRANSITION, sm.id + ":" + t.from + "->" + t.to,
                        "Übergang referenziert unbekannten Zustand: " + t.from + " -> " + t.to));
                continue;
            }
            if ("*".equals(t.from)) {
                for (String s : stateNames) {
                    if (!s.equals(t.to)) {
                        adj.get(s).add(t.to);
                    }
                }
            } else {
                adj.get(t.from).add(t.to);
            }
        }

        // Erreichbare Zustände ab defaultState
        if (sm.defaultState != null && stateNames.contains(sm.defaultState)) {
            Set<String> reachable = new HashSet<>();
            ArrayDeque<String> queue = new ArrayDeque<>();
            reachable.add(sm.defaultState);
            queue.add(sm.defaultState);
            while (!queue.isEmpty()) {
                String cur = queue.poll();
                for (String next : adj.getOrDefault(cur, Collections.emptySet())) {
                    if (reachable.add(next)) {
                        queue.add(next);
                    }
                }
            }
            for (String s : stateNames) {
                if (!reachable.contains(s)) {
                    issues.add(new Issue(IssueKind.UNREACHABLE_STATE, sm.id + ":" + s,
                            "Zustand '" + s + "' ist vom Startzustand '" + sm.defaultState + "' nicht erreichbar"));
                }
            }
        }

        // Fehlende ausgehende Übergänge
        for (String s : stateNames) {
            if (adj.get(s).isEmpty()) {
                issues.add(new Issue(IssueKind.MISSING_TRANSITION, sm.id + ":" + s,
                        "Zustand '" + s + "' hat keinen ausgehenden Übergang"));
            }
        }

        // Zyklen ohne Ausgang (Tarjan SCCs)
        List<List<String>> sccs = findSccs(stateNames, adj);
        for (List<String> scc : sccs) {
            Set<String> members = new HashSet<>(scc);
            boolean hasCycle = scc.size() > 1
                    || (scc.size() == 1 && adj.get(scc.get(0)).contains(scc.get(0)));
            if (!hasCycle) {
                continue;
            }
            boolean hasExit = false;
            for (String member : scc) {
                for (String next : adj.get(member)) {
                    if (!members.contains(next)) {
                        hasExit = true;
                        break;
                    }
                }
                if (hasExit) {
                    break;
                }
            }
            if (!hasExit && scc.size() < stateNames.size()) {
                issues.add(new Issue(IssueKind.CYCLE_WITHOUT_EXIT, sm.id + ":" + String.join(",", scc),
                        "Zustandszyklus ohne Ausgang: " + scc));
            }
        }
    }

    private static List<List<String>> findSccs(Set<String> nodes, Map<String, Set<String>> adj) {
        Map<String, Integer> index = new HashMap<>();
        Map<String, Integer> low = new HashMap<>();
        ArrayDeque<String> stack = new ArrayDeque<>();
        Set<String> onStack = new HashSet<>();
        List<List<String>> result = new ArrayList<>();
        int[] counter = {0};

        for (String node : nodes) {
            if (!index.containsKey(node)) {
                tarjan(node, adj, index, low, stack, onStack, result, counter);
            }
        }
        return result;
    }

    private static void tarjan(String v, Map<String, Set<String>> adj,
                               Map<String, Integer> index, Map<String, Integer> low,
                               ArrayDeque<String> stack, Set<String> onStack,
                               List<List<String>> result, int[] counter) {
        index.put(v, counter[0]);
        low.put(v, counter[0]);
        counter[0]++;
        stack.push(v);
        onStack.add(v);

        for (String w : adj.getOrDefault(v, Collections.emptySet())) {
            if (!index.containsKey(w)) {
                tarjan(w, adj, index, low, stack, onStack, result, counter);
                low.put(v, Math.min(low.get(v), low.get(w)));
            } else if (onStack.contains(w)) {
                low.put(v, Math.min(low.get(v), index.get(w)));
            }
        }

        if (low.get(v).equals(index.get(v))) {
            List<String> scc = new ArrayList<>();
            while (true) {
                String w = stack.pop();
                onStack.remove(w);
                scc.add(w);
                if (w.equals(v)) {
                    break;
                }
            }
            result.add(scc);
        }
    }
}
