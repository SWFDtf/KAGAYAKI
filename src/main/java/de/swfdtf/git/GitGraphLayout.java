package de.swfdtf.git;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Layout-Kern des Commit-Graphen ({@code #1273}): topologische Reihenfolge (Kinder vor Eltern, neueste zuerst) und
 * Spurzuordnung je Commit. Zeichnen und Badges gehören zur Oberfläche und sind hier nicht enthalten.
 */
public final class GitGraphLayout {

    private GitGraphLayout() {
    }

    /**
     * Ein Commit mit Eltern und Zeitstempel.
     *
     * @param id           Commit-ID
     * @param parents      Eltern-IDs
     * @param epochSeconds Zeitstempel für die Reihenfolge gleichrangiger Commits
     */
    public record Commit(String id, List<String> parents, long epochSeconds) {
    }

    /**
     * Eine Zeile des Graphen.
     *
     * @param id    Commit-ID
     * @param lane  Spur, in der der Commit steht
     * @param width Anzahl gleichzeitig belegter Spuren nach diesem Commit
     */
    public record Row(String id, int lane, int width) {
    }

    /**
     * Berechnet das Layout.
     *
     * @param commits alle Commits; Eltern außerhalb der Liste werden ignoriert
     * @return Zeilen in topologischer Reihenfolge
     */
    public static List<Row> layout(List<Commit> commits) {
        Map<String, Commit> byId = new HashMap<>();
        Map<String, Integer> pendingChildren = new HashMap<>();
        for (Commit c : commits) {
            byId.put(c.id(), c);
            pendingChildren.putIfAbsent(c.id(), 0);
        }
        for (Commit c : commits) {
            for (String p : c.parents()) {
                if (byId.containsKey(p)) {
                    pendingChildren.merge(p, 1, Integer::sum);
                }
            }
        }
        PriorityQueue<Commit> ready = new PriorityQueue<>(
                Comparator.comparingLong(Commit::epochSeconds).reversed().thenComparing(Commit::id));
        for (Commit c : commits) {
            if (pendingChildren.get(c.id()) == 0) {
                ready.add(c);
            }
        }
        List<String> lanes = new ArrayList<>();
        List<Row> rows = new ArrayList<>(commits.size());
        while (!ready.isEmpty()) {
            Commit c = ready.poll();
            int lane = lanes.indexOf(c.id());
            if (lane < 0) {
                lane = firstFreeLane(lanes);
            }
            lanes.set(lane, null);
            boolean first = true;
            for (String p : c.parents()) {
                if (!byId.containsKey(p)) {
                    continue;
                }
                if (!lanes.contains(p)) {
                    int target = first ? lane : firstFreeLane(lanes);
                    lanes.set(target, p);
                }
                first = false;
            }
            trimTrailingFree(lanes);
            rows.add(new Row(c.id(), lane, lanes.size()));
            for (String p : c.parents()) {
                if (byId.containsKey(p) && pendingChildren.merge(p, -1, Integer::sum) == 0) {
                    ready.add(byId.get(p));
                }
            }
        }
        return rows;
    }

    private static int firstFreeLane(List<String> lanes) {
        int idx = lanes.indexOf(null);
        if (idx >= 0) {
            return idx;
        }
        lanes.add(null);
        return lanes.size() - 1;
    }

    private static void trimTrailingFree(List<String> lanes) {
        while (!lanes.isEmpty() && lanes.get(lanes.size() - 1) == null) {
            lanes.remove(lanes.size() - 1);
        }
    }
}
