package de.swfdtf.state;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.function.UnaryOperator;

/** Picks the shortest path over registered migration steps and applies it in memory ({@code #2303}). */
public final class SchemaMigrationChain {

    private record Step(int from, int to, UnaryOperator<Map<String, Object>> transform) {
    }

    private final Map<Integer, List<Step>> steps = new HashMap<>();

    /** Creates an empty chain. */
    public SchemaMigrationChain() {
    }

    /**
     * Registers a step.
     *
     * @param from      source version
     * @param to        target version, greater than {@code from}
     * @param transform rewrites the fields; untouched fields stay
     * @return this chain
     */
    public SchemaMigrationChain register(int from, int to, UnaryOperator<Map<String, Object>> transform) {
        if (to <= from) {
            throw new IllegalArgumentException("steps go upwards: " + from + " -> " + to);
        }
        steps.computeIfAbsent(from, v -> new ArrayList<>()).add(new Step(from, to, transform));
        return this;
    }

    /**
     * Versions passed on the shortest way.
     *
     * @param from version of the save
     * @param to   wanted version
     * @return versions including both ends
     */
    public List<Integer> path(int from, int to) {
        List<Integer> versions = new ArrayList<>(List.of(from));
        search(from, to).forEach(step -> versions.add(step.to()));
        return versions;
    }

    /**
     * Migrates a save.
     *
     * @param fields fields of the save; not modified
     * @param from   version of the save
     * @param to     wanted version
     * @return migrated fields
     */
    public Map<String, Object> migrate(Map<String, Object> fields, int from, int to) {
        Map<String, Object> current = new LinkedHashMap<>(fields);
        for (Step step : search(from, to)) {
            current = new LinkedHashMap<>(step.transform().apply(current));
        }
        return current;
    }

    private List<Step> search(int from, int to) {
        Map<Integer, Step> reachedBy = new HashMap<>();
        Queue<Integer> open = new ArrayDeque<>(List.of(from));
        while (!open.isEmpty()) {
            for (Step step : steps.getOrDefault(open.poll(), List.of())) {
                if (step.to() != from && reachedBy.putIfAbsent(step.to(), step) == null) {
                    open.add(step.to());
                }
            }
        }
        List<Step> path = new ArrayList<>();
        for (int version = to; version != from;) {
            Step step = reachedBy.get(version);
            if (step == null) {
                throw new IllegalStateException("no migration path from v" + from + " to v" + to);
            }
            path.add(0, step);
            version = step.from();
        }
        return path;
    }
}
