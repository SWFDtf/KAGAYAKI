package de.swfdtf.git;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1368}: Bisect über eine lineare 16-Commit-Historie. */
class GitBisectorTest {

    @TempDir
    Path tmp;

    @Test
    void bisect1368FindsEveryCulpritInLinear16CommitHistoryWithAtMostFourRuns() throws Exception {
        GitRepositoryService svc = GitRepositoryService.init(tmp, GitRepositoryService.HashAlgorithm.SHA1);
        List<String> chain = new ArrayList<>();
        String parent = null;
        for (int i = 0; i < 16; i++) {
            List<String> parents = parent == null ? List.of() : List.of(parent);
            parent = GitGoalTestSupport.commit(svc, parents, Map.of("v.txt", "v" + i + "\n"), 1000L + i);
            chain.add(parent);
        }
        List<String> history = GitBisector.firstParentHistory(svc, chain.get(15));
        assertEquals(chain, history);
        for (int culprit = 1; culprit < 16; culprit++) {
            int bad = culprit;
            GitBisector.Result r = GitBisector.find(history, id -> history.indexOf(id) >= bad);
            assertEquals(history.get(culprit), r.culprit(), "Schuldiger Commit " + culprit);
            assertTrue(r.testRuns() <= 4, "Mehr als 4 Testläufe: " + r.testRuns());
        }
    }

    @Test
    void bisect1368RejectsHistoryWithoutGoodAndBadEndpoints() {
        assertThrows(IllegalArgumentException.class, () -> GitBisector.find(List.of("only"), id -> true));
    }
}
