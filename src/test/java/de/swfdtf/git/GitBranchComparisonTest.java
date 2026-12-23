package de.swfdtf.git;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1277}: Ahead/Behind und Trockenlauf-Merge ohne Schreibzugriff. */
class GitBranchComparisonTest {

    @TempDir
    Path tmp;

    @Test
    void branchCompare1277CountsAheadBehindAndReportsExactConflictPaths() throws Exception {
        GitRepositoryService svc = GitRepositoryService.init(tmp, GitRepositoryService.HashAlgorithm.SHA1);
        String base = GitGoalTestSupport.commit(svc, List.of(),
                Map.of("a.txt", "1\n2\n3\n", "b.txt", "x\n"), 1000L);
        String target1 = GitGoalTestSupport.commit(svc, List.of(base),
                Map.of("a.txt", "A\n2\n3\n", "b.txt", "x\n"), 1001L);
        String target = GitGoalTestSupport.commit(svc, List.of(target1),
                Map.of("a.txt", "A\n2\n3\n", "b.txt", "x\ny\n"), 1002L);
        String source = GitGoalTestSupport.commit(svc, List.of(base),
                Map.of("a.txt", "B\n2\n3\n", "b.txt", "x\n", "c.txt", "new\n"), 1003L);

        GitBranchComparison.Divergence d = GitBranchComparison.aheadBehind(svc, target, source);
        assertEquals(new GitBranchComparison.Divergence(2, 1), d);

        long before = countLooseObjects(tmp);
        GitBranchComparison.MergePreview preview = GitBranchComparison.dryRunMerge(svc, source, target);
        assertEquals(before, countLooseObjects(tmp), "Trockenlauf darf keine Objekte schreiben");
        assertEquals(List.of("a.txt"), preview.conflictingPaths());
        assertFalse(preview.clean());

        String oursTree = svc.readCommit(target).tree();
        String theirsTree = svc.readCommit(source).tree();
        GitRepositoryService.MergeOutcome real =
                svc.mergeTrees(svc.readCommit(base).tree(), oursTree, theirsTree);
        assertEquals(preview.conflictingPaths(), real.conflicts(), "Trockenlauf muss den echten Merge spiegeln");
    }

    @Test
    void branchCompare1277ReportsCleanMergeWhenOnlyNonOverlappingChanges() throws Exception {
        GitRepositoryService svc = GitRepositoryService.init(tmp, GitRepositoryService.HashAlgorithm.SHA1);
        String base = GitGoalTestSupport.commit(svc, List.of(), Map.of("a.txt", "1\n2\n"), 1000L);
        String target = GitGoalTestSupport.commit(svc, List.of(base), Map.of("a.txt", "1\n2\nz\n"), 1001L);
        String source = GitGoalTestSupport.commit(svc, List.of(base), Map.of("a.txt", "1\n2\n", "c.txt", "q\n"),
                1002L);
        assertTrue(GitBranchComparison.dryRunMerge(svc, source, target).clean());
    }

    private static long countLooseObjects(Path dir) throws IOException {
        Path objects = dir.resolve(".git/objects");
        try (Stream<Path> files = Files.walk(objects)) {
            return files.filter(Files::isRegularFile).count();
        }
    }
}
