package de.swfdtf.git;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Tests zu {@code #1272}: Zeilenherkunft und asynchroner Blame-Kern. */
class GitBlameTest {

    @TempDir
    Path tmp;

    @Test
    void blame1272AttributesEachLineToTheCommitThatIntroducedIt() throws Exception {
        GitRepositoryService svc = GitRepositoryService.init(tmp, GitRepositoryService.HashAlgorithm.SHA1);
        String c1 = GitGoalTestSupport.commit(svc, List.of(), Map.of("a.txt", "a\nb\nc\n"), 1000L);
        String c2 = GitGoalTestSupport.commit(svc, List.of(c1), Map.of("a.txt", "a\nB\nc\n"), 2000L);
        String c3 = GitGoalTestSupport.commit(svc, List.of(c2), Map.of("a.txt", "a\nB\nc\nd\n"), 3000L);

        List<GitBlame.BlameLine> lines = GitBlame.blame(svc, c3, "a.txt");
        assertEquals(4, lines.size());
        assertEquals(c1, lines.get(0).commitId());
        assertEquals(c2, lines.get(1).commitId());
        assertEquals(c1, lines.get(2).commitId());
        assertEquals(c3, lines.get(3).commitId());
        assertEquals("B", lines.get(1).text());
        assertEquals(2000L, lines.get(1).epochSeconds());
        assertEquals(List.of(), GitBlame.blame(svc, c3, "missing.txt"));
    }

    @Test
    void blame1272AsyncVariantMatchesSynchronousResult() throws Exception {
        GitRepositoryService svc = GitRepositoryService.init(tmp, GitRepositoryService.HashAlgorithm.SHA1);
        String c1 = GitGoalTestSupport.commit(svc, List.of(), Map.of("a.txt", "x\n"), 1000L);
        String c2 = GitGoalTestSupport.commit(svc, List.of(c1), Map.of("a.txt", "x\ny\n"), 2000L);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            assertEquals(GitBlame.blame(svc, c2, "a.txt"),
                    GitBlame.blameAsync(pool, svc, c2, "a.txt").get(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void blame1272ThreeThousandLineFileWithinFortyMillisecondsOnIdleMachine() throws Exception {
        assumeTrue(Runtime.getRuntime().availableProcessors() >= 8, "weniger als 8 Kerne");
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        assumeTrue(load >= 0 && load < 6.0, "Systemlast zu hoch für Zeitmessung");
        GitRepositoryService svc = GitRepositoryService.init(tmp, GitRepositoryService.HashAlgorithm.SHA1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3000; i++) {
            sb.append("zeile ").append(i).append('\n');
        }
        String c1 = GitGoalTestSupport.commit(svc, List.of(), Map.of("big.txt", sb.toString()), 1000L);
        GitBlame.blame(svc, c1, "big.txt");
        long start = System.nanoTime();
        List<GitBlame.BlameLine> lines = GitBlame.blame(svc, c1, "big.txt");
        long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
        assertEquals(3000, lines.size());
        assertTrue(elapsedMs < 40, "Blame dauerte " + elapsedMs + " ms");
    }
}
