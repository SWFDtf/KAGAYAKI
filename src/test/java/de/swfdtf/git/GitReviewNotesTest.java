package de.swfdtf.git;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1337}: Review-Threads an Commits und Zeilenbereichen, ohne Arbeitsbaum-Änderung. */
class GitReviewNotesTest {

    private static final GitRepositoryService.PersonIdent IDENT =
            new GitRepositoryService.PersonIdent("Reviewer", "rev@example.org", 1_700_000_000L, 0);

    @TempDir
    Path tmp;

    @Test
    void reviewNotes1337ThreadsStayAnchoredToTheirCommitAndWorktreeIsUntouched() throws Exception {
        GitRepositoryService svc = GitRepositoryService.init(tmp, GitRepositoryService.HashAlgorithm.SHA1);
        String a = GitGoalTestSupport.commit(svc, List.of(), Map.of("story.vjava", "label start\n"), 1000L);
        String b = GitGoalTestSupport.commit(svc, List.of(a), Map.of("story.vjava", "label start\nsay hi\n"), 2000L);
        GitReviewNotes notes = new GitReviewNotes(svc, IDENT);

        GitReviewNotes.ReviewThread t1 = new GitReviewNotes.ReviewThread("story.vjava", 1, 1, false, "Name prüfen");
        GitReviewNotes.ReviewThread t2 = new GitReviewNotes.ReviewThread("story.vjava", 2, 2, true, "erledigt");
        notes.addThread(a, t1);
        notes.addThread(a, t2);
        notes.addThread(b, new GitReviewNotes.ReviewThread("story.vjava", 2, 2, false, "offene Frage"));

        assertEquals(List.of(t1, t2), notes.threadsFor(a));
        assertEquals(1, notes.threadsFor(b).size());
        assertEquals(List.of(), notes.threadsFor("0".repeat(40)));
        try (Stream<Path> top = Files.list(tmp)) {
            assertEquals(List.of(tmp.resolve(".git")), top.toList(), "Arbeitsbaum darf nur .git enthalten");
        }
    }

    @Test
    void reviewNotes1337RejectsInvalidThreads() {
        assertThrows(IllegalArgumentException.class,
                () -> new GitReviewNotes.ReviewThread("a.vjava", 3, 2, false, "x"));
        assertThrows(IllegalArgumentException.class,
                () -> new GitReviewNotes.ReviewThread("a.vjava", 1, 1, false, "zwei\tSpalten"));
        assertTrue(new GitReviewNotes.ReviewThread("a.vjava", 1, 1, false, "ok").text().length() > 0);
    }
}
