package de.swfdtf.git;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #1236}: Akzeptanz "Nach Auflösen aller Konfliktblöcke verschwinden sämtliche {@code <<<<<<<}-Marker und
 * die Datei lässt sich direkt stagen" gegen ein echtes Repository (Gegenprobe mit der git-CLI).
 */
class GitMergeConflictEditorTest {

    private static final String FILE = "src/Story.vjava";

    @TempDir
    Path tmp;

    @BeforeAll
    static void requireGit() {
        GitTestSupport.requireGit();
    }

    /** Baut ein Repository mit drei echten Konfliktblöcken plus einer konfliktfreien Änderung. */
    private GitRepositoryService conflictRepo() throws Exception {
        GitTestSupport.git(tmp, "init", "-q", "-b", "main");
        List<String> base = GitTestSupport.numbered("zeile ", 20);
        GitTestSupport.write(tmp, FILE, String.join("", base));
        GitTestSupport.write(tmp, "other.txt", "unberuehrt\n");
        GitTestSupport.git(tmp, "add", "-A");
        GitTestSupport.git(tmp, "commit", "-q", "-m", "basis");
        GitTestSupport.git(tmp, "checkout", "-q", "-b", "feature");
        List<String> theirs = new ArrayList<>(base);
        theirs.set(1, "theirs A\n");
        theirs.set(8, "theirs B\n");
        theirs.set(14, "theirs C\n");
        theirs.set(19, "nur theirs am Ende\n");
        GitTestSupport.write(tmp, FILE, String.join("", theirs));
        GitTestSupport.git(tmp, "commit", "-q", "-am", "feature");
        GitTestSupport.git(tmp, "checkout", "-q", "main");
        List<String> ours = new ArrayList<>(base);
        ours.set(1, "ours A\n");
        ours.set(8, "ours B\n");
        ours.set(14, "ours C\n");
        GitTestSupport.write(tmp, FILE, String.join("", ours));
        GitTestSupport.git(tmp, "commit", "-q", "-am", "main");
        return GitRepositoryService.open(tmp, tmp.resolve(".git"));
    }

    private static GitRepositoryService.IndexEntry conflictEntry(GitRepositoryService svc, String rev, int stage)
            throws Exception {
        String blob = svc.readObject(svc.resolve(rev).orElseThrow()).type() == GitRepositoryService.ObjectType.COMMIT
                ? svc.writeObject(GitRepositoryService.ObjectType.BLOB,
                        GitBlobs.atRevision(svc, rev, FILE).orElseThrow())
                : rev;
        return new GitRepositoryService.IndexEntry(FILE, GitRepositoryService.MODE_FILE, blob, stage,
                0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    @Test
    void resolvingAllConflictBlocksRemovesMarkersAndFileIsStageable() throws Exception {
        GitRepositoryService svc = conflictRepo();
        String base = svc.mergeBase(svc.resolve("HEAD").orElseThrow(), svc.resolve("feature").orElseThrow())
                .orElseThrow();
        GitRepositoryService.MergeOutcome outcome = svc.merge("feature", "merge", null, null);
        assertEquals(List.of(FILE), outcome.conflicts(), "Ausgangslage: git-Kern meldet den Konflikt");

        // Konfliktzustand wie nach "git merge": Stufen 1/2/3 im Index, Marker im Arbeitsbaum.
        GitMergeConflictEditor editor = GitMergeConflictEditor.fromRevisions(svc, base, "HEAD", "feature", FILE);
        List<GitRepositoryService.IndexEntry> index = new ArrayList<>();
        for (GitRepositoryService.IndexEntry e : svc.readIndex()) {
            if (!e.path().equals(FILE)) {
                index.add(e);
            }
        }
        index.add(conflictEntry(svc, base, 1));
        index.add(conflictEntry(svc, "HEAD", 2));
        index.add(conflictEntry(svc, "feature", 3));
        svc.writeIndex(index);
        Files.write(tmp.resolve(FILE), editor.resultBytes());
        assertTrue(GitMergeConflictEditor.hasMarkers(svc, FILE), "vor dem Auflösen stehen Marker in der Datei");
        assertFalse(GitTestSupport.git(tmp, "ls-files", "-u").isEmpty(), "git sieht ungelöste Konflikte");
        assertThrows(java.io.IOException.class, svc::writeTreeFromIndex, "Index mit Konflikt nicht schreibbar");

        // Dreispaltig + Zähler.
        assertEquals(3, editor.totalConflicts());
        assertEquals(3, editor.remainingConflicts());
        assertEquals(String.join("", GitTestSupport.numbered("zeile ", 20)),
                String.join("", editor.baseLines()), "Base-Spalte = gemeinsame Basis");
        assertTrue(editor.oursLines().contains("ours B\n"));
        assertTrue(editor.theirsLines().contains("theirs B\n"));
        assertTrue(editor.resultLines().stream().anyMatch(l -> l.startsWith("<<<<<<<")));
        assertThrows(IllegalStateException.class, () -> editor.stageResolved(svc, FILE),
                "Staging mit offenen Konflikten wird abgelehnt");

        // Hunk-Aktionen Left / Right / Both; Zähler sinkt je Aktion.
        List<Integer> blocks = editor.conflictIndices();
        editor.acceptLeft(blocks.get(0));
        assertEquals(2, editor.remainingConflicts());
        editor.acceptRight(blocks.get(1));
        assertEquals(1, editor.remainingConflicts());
        assertTrue(editor.resultLines().stream().anyMatch(l -> l.startsWith("<<<<<<<")),
                "ein offener Block zeigt weiter Marker");
        editor.acceptBoth(blocks.get(2));
        assertEquals(0, editor.remainingConflicts());

        // Akzeptanz: alle Marker weg ...
        for (String line : editor.resultLines()) {
            assertFalse(line.startsWith("<<<<<<<") || line.startsWith("=======") || line.startsWith(">>>>>>>"),
                    "Marker übrig: " + line);
        }
        String expected = "zeile 1\nours A\nzeile 3\nzeile 4\nzeile 5\nzeile 6\nzeile 7\nzeile 8\ntheirs B\n"
                + "zeile 10\nzeile 11\nzeile 12\nzeile 13\nzeile 14\nours C\ntheirs C\nzeile 16\nzeile 17\n"
                + "zeile 18\nzeile 19\nnur theirs am Ende\n";
        assertEquals(expected, new String(editor.resultBytes(), StandardCharsets.UTF_8));

        // ... und die Datei lässt sich direkt stagen.
        editor.stageResolved(svc, FILE);
        assertFalse(GitMergeConflictEditor.hasMarkers(svc, FILE), "keine Marker mehr im Arbeitsbaum");
        assertEquals("", GitTestSupport.git(tmp, "ls-files", "-u"), "git: keine ungelösten Konflikte mehr");
        assertTrue(GitTestSupport.git(tmp, "ls-files", "-s", FILE).matches("^100644 \\S+ 0\\t" + FILE + "$"));
        assertArrayEquals(expected.getBytes(StandardCharsets.UTF_8),
                GitTestSupport.git(tmp, "show", ":" + FILE).concat("\n").getBytes(StandardCharsets.UTF_8));
        assertEquals("", GitTestSupport.git(tmp, "diff", "--name-only"), "Arbeitsbaum == Index");
        String tree = svc.writeTreeFromIndex();
        assertEquals(GitTestSupport.git(tmp, "write-tree"), tree, "Index ist commitbar");
    }

    @Test
    void markerFileParsesIntoSameEditorIncludingDiff3Style() throws Exception {
        GitRepositoryService svc = conflictRepo();
        String base = svc.mergeBase(svc.resolve("HEAD").orElseThrow(), svc.resolve("feature").orElseThrow())
                .orElseThrow();
        GitMergeConflictEditor fromRevs = GitMergeConflictEditor.fromRevisions(svc, base, "HEAD", "feature", FILE);
        GitMergeConflictEditor fromFile = GitMergeConflictEditor.fromMarkers(fromRevs.resultBytes());
        assertEquals(3, fromFile.totalConflicts());
        fromFile.acceptRight(fromFile.conflictIndices().get(0));
        fromFile.acceptLeft(fromFile.conflictIndices().get(1));
        fromFile.acceptBoth(fromFile.conflictIndices().get(2));
        assertEquals(0, fromFile.remainingConflicts());
        assertFalse(fromFile.resultLines().stream().anyMatch(l -> l.startsWith("<<<<<<<")));

        String diff3 = "a\n<<<<<<< HEAD\nx\n||||||| base\nb\n=======\ny\n>>>>>>> topic\nz\n";
        GitMergeConflictEditor d3 = GitMergeConflictEditor.fromMarkers(diff3.getBytes(StandardCharsets.UTF_8));
        assertEquals(1, d3.totalConflicts());
        assertEquals(List.of("a\n", "b\n", "z\n"), d3.baseLines());
        d3.acceptBoth(d3.conflictIndices().get(0));
        assertEquals("a\nx\ny\nz\n", new String(d3.resultBytes(), StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class,
                () -> GitMergeConflictEditor.fromMarkers("<<<<<<< a\nx\n".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void unsafePathsAreRejected() throws Exception {
        GitRepositoryService svc = conflictRepo();
        GitMergeConflictEditor e = GitMergeConflictEditor.fromVersions(List.of("a\n"), List.of("b\n"), List.of("c\n"));
        e.acceptLeft(0);
        assertThrows(IllegalArgumentException.class, () -> e.stageResolved(svc, "../evil.txt"));
        assertThrows(IllegalArgumentException.class, () -> e.stageResolved(svc, ".git/config"));
        assertThrows(IllegalArgumentException.class, () -> e.stageResolved(svc, "/etc/passwd"));
    }
}
