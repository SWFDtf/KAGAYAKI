package de.swfdtf.state;

import java.util.Set;

/** Completion of a story as the share of reachable choice edges that were taken ({@code #2269}). */
public final class RouteCompletionCalculator {

    private RouteCompletionCalculator() {
    }

    /**
     * Discovery percentage with one decimal, rounded down, so 100.0 means nothing is missing.
     *
     * @param reachable every reachable choice edge of the project
     * @param visited   edges taken at least once; unknown edges are ignored
     * @return 0.0 to 100.0; 100.0 for a project without choices
     */
    public static double percent(Set<TimelineNode.ChoiceEdge> reachable, Set<TimelineNode.ChoiceEdge> visited) {
        if (reachable.isEmpty()) {
            return 100.0;
        }
        long taken = reachable.stream().filter(visited::contains).count();
        return taken * 1000 / reachable.size() / 10.0;
    }
}
