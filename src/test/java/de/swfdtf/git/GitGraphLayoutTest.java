package de.swfdtf.git;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1273}: topologische Reihenfolge und Spurzuordnung des Commit-Graphen. */
class GitGraphLayoutTest {

    @Test
    void graphLayout1273MergeGetsTwoLanesAndChildrenComeBeforeParents() {
        List<GitGraphLayout.Commit> commits = List.of(
                new GitGraphLayout.Commit("R", List.of(), 1L),
                new GitGraphLayout.Commit("A", List.of("R"), 2L),
                new GitGraphLayout.Commit("B", List.of("R"), 3L),
                new GitGraphLayout.Commit("M", List.of("A", "B"), 4L));
        List<GitGraphLayout.Row> rows = GitGraphLayout.layout(commits);
        assertEquals(List.of("M", "B", "A", "R"), rows.stream().map(GitGraphLayout.Row::id).toList());
        assertEquals(0, rows.get(0).lane());
        assertEquals(2, rows.get(0).width());
    }

    @Test
    void graphLayout1273FiveThousandCommitsThirtyBranchesStayTopologicalWithBoundedLanes() {
        int n = 5000;
        List<GitGraphLayout.Commit> commits = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            List<String> parents = new ArrayList<>();
            if (i >= 30) {
                parents.add("c" + (i - 30));
            }
            if (i % 50 == 0 && i >= 31) {
                parents.add("c" + (i - 1));
            }
            commits.add(new GitGraphLayout.Commit("c" + i, parents, i));
        }
        List<GitGraphLayout.Row> rows = GitGraphLayout.layout(commits);
        assertEquals(n, rows.size());
        Map<String, Integer> position = new HashMap<>();
        for (int i = 0; i < rows.size(); i++) {
            position.put(rows.get(i).id(), i);
        }
        for (GitGraphLayout.Commit c : commits) {
            for (String p : c.parents()) {
                assertTrue(position.get(c.id()) < position.get(p), c.id() + " muss vor " + p + " stehen");
            }
        }
        assertTrue(rows.stream().mapToInt(GitGraphLayout.Row::width).max().orElseThrow() <= 32);
    }
}
