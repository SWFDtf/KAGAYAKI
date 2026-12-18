package de.swfdtf.git;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #1238}: Akzeptanz "Nach Stagen eines einzelnen Hunks verbleibt der zweite Hunk derselben Datei sauber als
 * unstaged im Working-Tree", gegengeprüft mit der git-CLI.
 */
class GitHunkStagerTest {

    private static final String FILE = "Scene.vjava";

    @TempDir
    Path tmp;

    @BeforeAll
    static void requireGit() {
        GitTestSupport.requireGit();
    }

    private GitRepositoryService repo(List<String> base) throws Exception {
        GitTestSupport.git(tmp, "init", "-q", "-b", "main");
        GitTestSupport.write(tmp, FILE, String.join("", base));
        GitTestSupport.git(tmp, "add", "-A");
        GitTestSupport.git(tmp, "commit", "-q", "-m", "basis");
        return GitRepositoryService.open(tmp, tmp.resolve(".git"));
    }

    private void modifyWork(List<String> lines) throws IOException {
        GitTestSupport.write(tmp, FILE, String.join("", lines));
    }

    private static List<String> twoHunks(List<String> base) {
        List<String> work = new ArrayList<>(base);
        work.set(2, "erste Aenderung\n");
        work.set(24, "zweite Aenderung\n");
        return work;
    }

    @Test
    void stagingOneHunkLeavesSecondHunkUnstagedInWorkTree() throws Exception {
        List<String> base = GitTestSupport.numbered("zeile ", 30);
        GitRepositoryService svc = repo(base);
        List<String> work = twoHunks(base);
        modifyWork(work);
        GitHunkStager stager = new GitHunkStager(svc);

        List<GitHunkStager.Hunk> hunks = stager.unstagedHunks(FILE);
        assertEquals(2, hunks.size(), "zwei getrennte Hunks");
        assertEquals(" M " + FILE, GitTestSupport.git(tmp, "status", "--porcelain"), "Ausgangslage: nur ungestagt");

        stager.stageHunk(hunks.get(0));

        // Index enthält genau die erste Änderung ...
        List<String> expectedIndex = new ArrayList<>(base);
        expectedIndex.set(2, "erste Aenderung\n");
        assertEquals(String.join("", expectedIndex),
                GitTestSupport.git(tmp, "show", ":" + FILE) + "\n", "git liest den Index mit nur Hunk 1");
        assertEquals("MM " + FILE, GitTestSupport.git(tmp, "status", "--porcelain"),
                "Datei ist teils gestagt, teils im Working-Tree geändert");
        String cached = GitTestSupport.git(tmp, "diff", "--cached", "-U0");
        assertTrue(cached.contains("+erste Aenderung") && !cached.contains("zweite"), cached);

        // ... und der zweite Hunk bleibt sauber unstaged im Working-Tree.
        String unstaged = GitTestSupport.git(tmp, "diff", "-U0");
        assertTrue(unstaged.contains("+zweite Aenderung") && !unstaged.contains("erste"), unstaged);
        assertEquals(String.join("", work), Files.readString(tmp.resolve(FILE), StandardCharsets.UTF_8),
                "Working-Tree-Datei bleibt unverändert");
        List<GitHunkStager.Hunk> rest = stager.unstagedHunks(FILE);
        assertEquals(1, rest.size());
        assertTrue(rest.get(0).lines().stream().anyMatch(l -> l.kind() == GitHunkStager.LineKind.ADDED
                && l.text().equals("zweite Aenderung")));
        assertEquals(1, stager.stagedHunks(FILE).size());
        GitTestSupport.git(tmp, "fsck", "--no-dangling");

        // Zweiten Hunk ebenfalls stagen: Working-Tree und Index sind danach gleich.
        stager.stageHunk(rest.get(0));
        assertEquals("M  " + FILE, GitTestSupport.git(tmp, "status", "--porcelain"));
    }

    @Test
    void unstageAndDiscardWholeHunks() throws Exception {
        List<String> base = GitTestSupport.numbered("zeile ", 30);
        GitRepositoryService svc = repo(base);
        modifyWork(twoHunks(base));
        GitHunkStager stager = new GitHunkStager(svc);
        GitTestSupport.git(tmp, "add", FILE);
        assertEquals(2, stager.stagedHunks(FILE).size());

        stager.unstageHunk(stager.stagedHunks(FILE).get(1));
        String cached = GitTestSupport.git(tmp, "diff", "--cached", "-U0");
        assertTrue(cached.contains("erste") && !cached.contains("zweite"), cached);
        assertTrue(GitTestSupport.git(tmp, "diff", "-U0").contains("+zweite Aenderung"));

        stager.discardHunk(stager.unstagedHunks(FILE).get(0));
        assertEquals("", GitTestSupport.git(tmp, "diff"), "verworfen: Working-Tree == Index");
        assertFalse(Files.readString(tmp.resolve(FILE)).contains("zweite"));
        assertTrue(Files.readString(tmp.resolve(FILE)).contains("erste Aenderung"));
        assertEquals("M  " + FILE, GitTestSupport.git(tmp, "status", "--porcelain"));
    }

    @Test
    void partialLineStagingStagesOnlySelectedLines() throws Exception {
        List<String> base = GitTestSupport.numbered("zeile ", 12);
        GitRepositoryService svc = repo(base);
        List<String> work = new ArrayList<>(base);
        work.add(4, "neu A\n");
        work.add(5, "neu B\n");
        work.add(6, "neu C\n");
        work.remove("zeile 9\n");
        work.remove("zeile 10\n");
        modifyWork(work);
        GitHunkStager stager = new GitHunkStager(svc);

        GitHunkStager.Hunk hunk = stager.unstagedHunks(FILE).get(0);
        int ordA = ordinalOf(hunk, GitHunkStager.LineKind.ADDED, "neu A");
        int ordC = ordinalOf(hunk, GitHunkStager.LineKind.ADDED, "neu C");
        stager.stageLines(hunk, Set.of(ordA, ordC));

        String index = GitTestSupport.git(tmp, "show", ":" + FILE) + "\n";
        assertTrue(index.contains("neu A\n") && index.contains("neu C\n") && !index.contains("neu B"), index);
        assertTrue(index.contains("zeile 9\n"), "entfernte Zeilen nicht ausgewählt -> bleiben im Index");
        String rest = GitTestSupport.git(tmp, "diff", "-U0");
        assertTrue(rest.contains("+neu B") && !rest.contains("+neu A") && !rest.contains("+neu C"), rest);

        // Nur eine der beiden entfernten Zeilen stagen.
        GitHunkStager.Hunk next = stager.unstagedHunks(FILE).stream()
                .filter(h -> h.lines().stream().anyMatch(l -> l.text().equals("zeile 9"))).findFirst().orElseThrow();
        stager.stageLines(next, Set.of(ordinalOf(next, GitHunkStager.LineKind.REMOVED, "zeile 9")));
        String idx2 = GitTestSupport.git(tmp, "show", ":" + FILE) + "\n";
        assertFalse(idx2.contains("zeile 9\n"));
        assertTrue(idx2.contains("zeile 10\n"));

        // Unstage einer einzelnen Zeile aus dem gestagten Hunk.
        GitHunkStager.Hunk staged = stager.stagedHunks(FILE).stream()
                .filter(h -> h.lines().stream().anyMatch(l -> l.text().equals("neu A"))).findFirst().orElseThrow();
        stager.unstageLines(staged, Set.of(ordinalOf(staged, GitHunkStager.LineKind.ADDED, "neu A")));
        String idx3 = GitTestSupport.git(tmp, "show", ":" + FILE) + "\n";
        assertFalse(idx3.contains("neu A"));
        assertTrue(idx3.contains("neu C\n"));

        // Einzelne Zeile verwerfen: "neu B" fliegt aus dem Working-Tree.
        GitHunkStager.Hunk work2 = stager.unstagedHunks(FILE).stream()
                .filter(h -> h.lines().stream().anyMatch(l -> l.text().equals("neu B"))).findFirst().orElseThrow();
        stager.discardLines(work2, Set.of(ordinalOf(work2, GitHunkStager.LineKind.ADDED, "neu B")));
        assertFalse(Files.readString(tmp.resolve(FILE)).contains("neu B"));
        assertTrue(Files.readString(tmp.resolve(FILE)).contains("neu A"), "nicht gewählte Zeile bleibt");
        GitTestSupport.git(tmp, "fsck", "--no-dangling");
    }

    @Test
    void staleHunkAndUnsafePathsAreRejected() throws Exception {
        List<String> base = GitTestSupport.numbered("zeile ", 30);
        GitRepositoryService svc = repo(base);
        modifyWork(twoHunks(base));
        GitHunkStager stager = new GitHunkStager(svc);
        GitHunkStager.Hunk hunk = stager.unstagedHunks(FILE).get(0);
        List<String> changed = twoHunks(base);
        changed.set(10, "heimlich geaendert\n");
        modifyWork(changed);
        assertThrows(IOException.class, () -> stager.stageHunk(hunk), "veralteter Hunk");
        assertThrows(IllegalArgumentException.class, () -> stager.unstagedHunks("../x"));
        assertThrows(IllegalArgumentException.class, () -> stager.unstagedHunks(".git/HEAD"));
        GitHunkStager.Hunk wrongArea =
                new GitHunkStager.Hunk(FILE, GitHunkStager.Area.STAGED, 1, 0, 1, 0, List.of(), List.of(), "", "");
        assertThrows(IllegalArgumentException.class, () -> stager.stageHunk(wrongArea), "falscher Bereich");
    }

    private static int ordinalOf(GitHunkStager.Hunk hunk, GitHunkStager.LineKind kind, String text) {
        return hunk.lines().stream().filter(l -> l.kind() == kind && l.text().equals(text))
                .findFirst().orElseThrow().ordinal();
    }
}
