package de.swfdtf.assets;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;

/**
 * Erkennt zyklische Abhängigkeiten in Importketten (z. B. sich gegenseitig referenzierende Prefabs) und meldet
 * den vollständigen Zykluspfad ({@code #5688}).
 *
 * <p>Arbeitet deterministisch per Tiefensuche in sortierter Knotenreihenfolge.</p>
 */
public final class ImportCycleDetector {

    private static final int UNVISITED = 0;
    private static final int VISITING = 1;
    private static final int DONE = 2;

    /** Ausnahme bei erkanntem Abhängigkeitszyklus inklusive vollständigem Zykluspfad. */
    public static final class ImportCycleException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        /** Vollständiger Zykluspfad. */
        private final List<String> cyclePath;

        /**
         * Erzeugt die Ausnahme für einen erkannten Zyklus.
         *
         * @param cyclePath vollständiger Zyklus (Startknoten steht am Anfang und Ende)
         */
        public ImportCycleException(List<String> cyclePath) {
            super("Zyklische Asset-Abhängigkeit erkannt: " + String.join(" -> ", cyclePath));
            this.cyclePath = List.copyOf(cyclePath);
        }

        /**
         * Liefert den vollständigen Zykluspfad.
         *
         * @return unveränderliche Liste der Knotennamen
         */
        public List<String> cyclePath() {
            return cyclePath;
        }
    }

    private ImportCycleDetector() {
    }

    /**
     * Sucht einen Zyklus im Abhängigkeitsgraphen ({@code asset -> referenzierte Assets}).
     *
     * @param dependencies Adjazenzliste der Abhängigkeiten
     * @return vollständiger Zykluspfad (z. B. {@code [a, b, a]}) oder leer, wenn azyklisch
     */
    public static Optional<List<String>> findCycle(Map<String, ? extends Collection<String>> dependencies) {
        Objects.requireNonNull(dependencies, "dependencies");
        Map<String, Integer> state = new HashMap<>();
        List<String> stack = new ArrayList<>();
        TreeSet<String> roots = new TreeSet<>(dependencies.keySet());

        for (String root : roots) {
            if (state.getOrDefault(root, UNVISITED) == UNVISITED) {
                Optional<List<String>> found = dfs(root, dependencies, state, stack);
                if (found.isPresent()) {
                    return found;
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Prüft, ob der Abhängigkeitsgraph azyklisch ist, und wirft andernfalls {@link ImportCycleException} mit
     * dem vollständigen Zykluspfad.
     *
     * @param dependencies Adjazenzliste der Abhängigkeiten
     * @throws ImportCycleException bei erkanntem Zyklus
     */
    public static void assertAcyclic(Map<String, ? extends Collection<String>> dependencies) {
        findCycle(dependencies).ifPresent(cycle -> {
            throw new ImportCycleException(cycle);
        });
    }

    private static Optional<List<String>> dfs(String node,
            Map<String, ? extends Collection<String>> dependencies,
            Map<String, Integer> state, List<String> stack) {
        state.put(node, VISITING);
        stack.add(node);

        Collection<String> nextNodes = dependencies.get(node);
        if (nextNodes != null) {
            TreeSet<String> sorted = new TreeSet<>(nextNodes);
            for (String next : sorted) {
                int nextState = state.getOrDefault(next, UNVISITED);
                if (nextState == VISITING) {
                    int startIndex = stack.indexOf(next);
                    List<String> cycle = new ArrayList<>(stack.subList(startIndex, stack.size()));
                    cycle.add(next);
                    return Optional.of(List.copyOf(cycle));
                }
                if (nextState == UNVISITED) {
                    Optional<List<String>> found = dfs(next, dependencies, state, stack);
                    if (found.isPresent()) {
                        return found;
                    }
                }
            }
        }

        stack.remove(stack.size() - 1);
        state.put(node, DONE);
        return Optional.empty();
    }
}
