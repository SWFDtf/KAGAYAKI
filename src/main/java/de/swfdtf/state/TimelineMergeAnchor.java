package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;

/** Joins two played routes in one node with both as parents and checks flags along its history ({@code #2315}). */
public final class TimelineMergeAnchor {

    private TimelineMergeAnchor() {
    }

    /**
     * Commits the merge node.
     *
     * @param dag    timeline
     * @param routeA end of the first route
     * @param routeB end of the second route
     * @param label  description
     * @return merge node; its state holds the variables of A, overwritten by those of B
     */
    public static TimelineNode merge(MerkleTimelineDag dag, ContentHash routeA, ContentHash routeB, String label) {
        var state = dag.state(routeA);
        state.putAll(dag.state(routeB));
        return dag.commitState(state, List.of(routeA, routeB), TimelineNode.ChoiceEdge.none(label));
    }

    /**
     * Tests whether every flag was true somewhere among the node and its ancestors.
     *
     * @param dag   timeline
     * @param node  node, for example the merge anchor
     * @param flags boolean variables
     * @return {@code true} if all were set
     */
    public static boolean allSet(MerkleTimelineDag dag, ContentHash node, String... flags) {
        var history = new ArrayList<>(dag.ancestors(node));
        history.add(node);
        var states = history.stream().map(dag::state).toList();
        for (String flag : flags) {
            if (states.stream().noneMatch(state -> Boolean.TRUE.equals(state.get(flag)))) {
                return false;
            }
        }
        return true;
    }
}
