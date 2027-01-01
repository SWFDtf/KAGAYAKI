package de.swfdtf.state;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Drops expired auto and quick save dead ends once the ring limit is exceeded ({@code #2268}).
 *
 * <p>Only childless nodes listed as temporary are candidates; protected nodes (manual saves, endings) stay.</p>
 */
public final class AutoPruneTempBranches {

    private AutoPruneTempBranches() {
    }

    /**
     * Prunes the oldest temporary leaves.
     *
     * @param dag           timeline to prune in place
     * @param temporary     auto and quick save nodes, oldest first
     * @param protectedIds  manual saves and ending nodes
     * @param limit         number of temporary leaves to keep
     * @return removed node ids, oldest first
     */
    public static List<ContentHash> prune(MerkleTimelineDag dag, List<ContentHash> temporary,
                                          Set<ContentHash> protectedIds, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative: " + limit);
        }
        Set<ContentHash> parents = new HashSet<>();
        Set<ContentHash> all = new LinkedHashSet<>();
        for (TimelineNode node : dag.nodesInTopologicalOrder()) {
            all.add(node.id());
            parents.addAll(node.parents());
        }
        List<ContentHash> leaves = new ArrayList<>();
        for (ContentHash id : new LinkedHashSet<>(temporary)) {
            if (all.contains(id) && !parents.contains(id) && !protectedIds.contains(id)) {
                leaves.add(id);
            }
        }
        List<ContentHash> removed = List.copyOf(leaves.subList(0, Math.max(0, leaves.size() - limit)));
        if (!removed.isEmpty()) {
            all.removeAll(removed);
            dag.retainNodes(all);
        }
        return removed;
    }
}
