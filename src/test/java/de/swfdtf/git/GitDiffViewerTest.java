package de.swfdtf.git;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #1237}: Side-by-Side-/Unified-Diff mit Wort-Highlighting, einklappbarem Kontext und Syntax-Highlighting;
 * Akzeptanz "Myers-Diff berechnet 5.000-Zeilen-Vergleiche in &lt;25 ms ohne UI-Thread-Blockade".
 */
class GitDiffViewerTest {

    private static final GitSyntaxHighlighter.Language JAVA = GitSyntaxHighlighter.Language.JAVA;

    @TempDir
    Path tmp;

    @BeforeAll
    static void requireGit() {
        GitTestSupport.requireGit();
    }

    private static List<String> lines(String... l) {
        List<String> out = new ArrayList<>();
        for (String s : l) {
            out.add(s + "\n");
        }
        return out;
    }

    @Test
    void intraLineWordHighlightingMarksOnlyChangedWords() {
        GitDiffViewer.DiffModel m = GitDiffViewer.compareLines(
                lines("int count = 10; // wert"), lines("int count = 25; // wert"), JAVA);
        assertEquals(1, m.rows().size());
        GitDiffViewer.DiffRow row = m.rows().get(0);
        assertEquals(GitDiffViewer.RowKind.CHANGED, row.kind());
        assertEquals(List.of(new GitDiffViewer.Range(12, 14)), row.oldChanges());
        assertEquals("10", row.oldText().substring(12, 14));
        assertEquals(List.of(new GitDiffViewer.Range(12, 14)), row.newChanges());
        assertEquals("25", row.newText().substring(12, 14));
    }

    @Test
    void sideBySideAndUnifiedShowTheSameChanges() {
        GitDiffViewer.DiffModel m = GitDiffViewer.compareLines(
                lines("a", "b", "c", "d"), lines("a", "B", "c", "d", "e"), JAVA);
        assertEquals(List.of(GitDiffViewer.RowKind.UNCHANGED, GitDiffViewer.RowKind.CHANGED,
                GitDiffViewer.RowKind.UNCHANGED, GitDiffViewer.RowKind.UNCHANGED, GitDiffViewer.RowKind.ADDED),
                m.rows().stream().map(GitDiffViewer.DiffRow::kind).toList());
        assertEquals(2, m.changedRows());
        List<GitDiffViewer.UnifiedLine> u = m.unifiedLines();
        assertEquals(List.of(GitDiffViewer.UnifiedKind.CONTEXT, GitDiffViewer.UnifiedKind.REMOVED,
                GitDiffViewer.UnifiedKind.ADDED, GitDiffViewer.UnifiedKind.CONTEXT, GitDiffViewer.UnifiedKind.CONTEXT,
                GitDiffViewer.UnifiedKind.ADDED), u.stream().map(GitDiffViewer.UnifiedLine::kind).toList());
        assertEquals("b", u.get(1).text());
        assertEquals("B", u.get(2).text());
    }

    @Test
    void unchangedContextBlocksCollapseAndExpand() {
        List<String> a = GitTestSupport.numbered("z", 100);
        List<String> b = new ArrayList<>(a);
        b.set(50, "geaendert\n");
        GitDiffViewer.DiffModel m = GitDiffViewer.compareLines(a, b, JAVA);
        assertEquals(2, m.collapsibleBlocks(), "Kontext vor und nach der Änderung");
        List<GitDiffViewer.Item> items = m.visibleItems();
        assertEquals(1 + 2 * 3 + 2, items.size(), "2 Platzhalter + Änderung + je 3 Kontextzeilen");
        assertEquals(GitDiffViewer.ItemKind.COLLAPSED, items.get(0).kind());
        assertEquals(47, items.get(0).hidden());
        assertEquals(46, items.get(items.size() - 1).hidden());
        assertTrue(m.unifiedLines().stream().anyMatch(l -> l.kind() == GitDiffViewer.UnifiedKind.COLLAPSED));

        m.toggle(0);
        assertTrue(m.isExpanded(0));
        assertEquals(items.size() - 1 + 47, m.visibleItems().size());
        m.setAllExpanded(true);
        assertEquals(100, m.visibleItems().size());
        m.setAllExpanded(false);
        assertEquals(items.size(), m.visibleItems().size());
    }

    @Test
    void syntaxHighlightingMarksKeywordsStringsCommentsAndNumbers() {
        GitDiffViewer.DiffModel m = GitDiffViewer.compareLines(
                lines("/* start", "ende */ int x = 42; String s = \"a\\\"b\"; // fertig"),
                lines("x"), JAVA);
        List<List<GitSyntaxHighlighter.Token>> tokens = m.oldTokens();
        assertEquals(List.of(new GitSyntaxHighlighter.Token(0, 8, GitSyntaxHighlighter.TokenType.COMMENT)),
                tokens.get(0), "Blockkommentar beginnt");
        List<GitSyntaxHighlighter.TokenType> types = tokens.get(1).stream()
                .map(GitSyntaxHighlighter.Token::type).toList();
        assertEquals(List.of(GitSyntaxHighlighter.TokenType.COMMENT, GitSyntaxHighlighter.TokenType.KEYWORD,
                GitSyntaxHighlighter.TokenType.NUMBER, GitSyntaxHighlighter.TokenType.STRING,
                GitSyntaxHighlighter.TokenType.COMMENT), types, "Kommentar läuft über die Zeilengrenze");
        assertEquals(GitSyntaxHighlighter.Language.JAVA, GitSyntaxHighlighter.Language.forPath("a/B.vjava"));
        assertEquals(GitSyntaxHighlighter.Language.JSON, GitSyntaxHighlighter.Language.forPath("x.json"));
        assertEquals(GitSyntaxHighlighter.Language.PLAIN, GitSyntaxHighlighter.Language.forPath("x.png"));
    }

    @Test
    void comparesWorkTreeIndexAndArbitraryCommitsLikeGit() throws Exception {
        GitTestSupport.git(tmp, "init", "-q", "-b", "main");
        List<String> v1 = GitTestSupport.numbered("eins ", 40);
        GitTestSupport.write(tmp, "a/b.java", String.join("", v1));
        GitTestSupport.git(tmp, "add", "-A");
        GitTestSupport.git(tmp, "commit", "-q", "-m", "c1");
        List<String> v2 = new ArrayList<>(v1);
        v2.set(5, "zwei 6\n");
        v2.remove(20);
        GitTestSupport.write(tmp, "a/b.java", String.join("", v2));
        GitTestSupport.git(tmp, "commit", "-q", "-am", "c2");
        List<String> v3 = new ArrayList<>(v2);
        v3.add(10, "drei neu\n");
        GitTestSupport.write(tmp, "a/b.java", String.join("", v3));
        GitTestSupport.git(tmp, "add", "a/b.java");
        List<String> v4 = new ArrayList<>(v3);
        v4.set(30, "vier\n");
        GitTestSupport.write(tmp, "a/b.java", String.join("", v4));

        GitRepositoryService svc = GitRepositoryService.open(tmp, tmp.resolve(".git"));
        GitDiffViewer viewer = new GitDiffViewer(svc);
        String c1 = GitTestSupport.git(tmp, "rev-parse", "HEAD~1");
        String c2 = GitTestSupport.git(tmp, "rev-parse", "HEAD");

        assertMatchesNumstat(viewer.compare(GitDiffViewer.Source.index(), GitDiffViewer.Source.workTree(),
                "a/b.java"), GitTestSupport.git(tmp, "diff", "--numstat"));
        assertMatchesNumstat(viewer.compare(GitDiffViewer.Source.revision("HEAD"), GitDiffViewer.Source.index(),
                "a/b.java"), GitTestSupport.git(tmp, "diff", "--cached", "--numstat"));
        assertMatchesNumstat(viewer.compare(GitDiffViewer.Source.revision(c1), GitDiffViewer.Source.revision(c2),
                "a/b.java"), GitTestSupport.git(tmp, "diff", "--numstat", c1, c2));
        assertMatchesNumstat(viewer.compare(GitDiffViewer.Source.revision(c1), GitDiffViewer.Source.workTree(),
                "a\\b.java"), GitTestSupport.git(tmp, "diff", "--numstat", c1));
        assertThrows(IllegalArgumentException.class,
                () -> viewer.compare(GitDiffViewer.Source.index(), GitDiffViewer.Source.workTree(), "../x"));
    }

    private static void assertMatchesNumstat(GitDiffViewer.DiffModel model, String numstat) {
        String[] f = numstat.split("\\s+");
        int added = Integer.parseInt(f[0]);
        int removed = Integer.parseInt(f[1]);
        int a = 0;
        int r = 0;
        for (GitDiffViewer.DiffRow row : model.rows()) {
            if (row.newNo() > 0 && row.kind() != GitDiffViewer.RowKind.UNCHANGED) {
                a++;
            }
            if (row.oldNo() > 0 && row.kind() != GitDiffViewer.RowKind.UNCHANGED) {
                r++;
            }
        }
        assertEquals(added, a, "hinzugefügte Zeilen wie git diff --numstat");
        assertEquals(removed, r, "entfernte Zeilen wie git diff --numstat");
    }

    // ------------------------------------------------------------------ Akzeptanz: 5.000 Zeilen < 25 ms

    private static List<String> bigFile(int n) {
        List<String> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            out.add("    int value" + i + " = compute(" + i + ", \"name" + (i % 97) + "\"); // Zeile " + i + "\n");
        }
        return out;
    }

    private static List<String> mutate(List<String> a, long seed) {
        Random rnd = new Random(seed);
        List<String> b = new ArrayList<>(a);
        for (int k = 0; k < 150; k++) {
            int idx = rnd.nextInt(b.size());
            switch (rnd.nextInt(3)) {
                case 0 -> b.set(idx, b.get(idx).replace("compute", "calculate"));
                case 1 -> b.remove(idx);
                default -> b.add(idx, "    // neue Zeile " + k + "\n");
            }
        }
        return b;
    }

    private static boolean machineIsQuiet() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && (load < 0 || load < cores * 0.5);
    }

    @Test
    void fiveThousandLineDiffIsComputedBelow25Milliseconds() {
        List<String> a = bigFile(5000);
        List<String> b = mutate(a, 42L);
        assertEquals(5000, a.size());
        GitDiffViewer.DiffModel check = GitDiffViewer.compareLines(a, b, JAVA);
        assertReconstructs(check, a, b);
        assertTrue(check.changedRows() > 100, "der Vergleich enthält echte Änderungen");

        long best = Long.MAX_VALUE;
        for (int i = 0; i < 40; i++) {
            long t0 = System.nanoTime();
            GitDiffViewer.DiffModel m = GitDiffViewer.compareLines(a, b, JAVA);
            best = Math.min(best, System.nanoTime() - t0);
            assertNotEquals(0, m.rows().size());
        }
        System.out.printf("GitDiffViewer 5000 Zeilen, 150 Änderungen: best-of-40 = %.2f ms%n", best / 1e6);
        if (machineIsQuiet()) {
            assertTrue(best < 25_000_000L, "best-of-40 = " + best / 1e6 + " ms");
        }
    }

    @Test
    void completelyDifferentFilesStayFastAndCorrect() {
        List<String> a = bigFile(5000);
        List<String> b = new ArrayList<>();
        for (int i = 0; i < 5000; i++) {
            b.add("voellig anders " + i + "\n");
        }
        long t0 = System.nanoTime();
        GitDiffViewer.DiffModel m = GitDiffViewer.compareLines(a, b, JAVA);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("GitDiffViewer 5000 vs 5000 voellig verschieden: " + ms + " ms");
        assertReconstructs(m, a, b);
        assertEquals(5000, m.changedRows());
    }

    @Test
    void asyncComparisonDoesNotBlockTheCallingThread() throws Exception {
        List<String> a = bigFile(5000);
        List<String> b = mutate(a, 7L);
        GitTestSupport.git(tmp, "init", "-q", "-b", "main");
        GitTestSupport.write(tmp, "big.java", String.join("", a));
        GitTestSupport.git(tmp, "add", "-A");
        GitTestSupport.git(tmp, "commit", "-q", "-m", "c");
        GitTestSupport.write(tmp, "big.java", String.join("", b));
        GitDiffViewer viewer = new GitDiffViewer(GitRepositoryService.open(tmp, tmp.resolve(".git")));

        AtomicReference<Thread> worker = new AtomicReference<>();
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService pool = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "diff-worker");
            t.setDaemon(true);
            return t;
        });
        Executor gated = task -> pool.execute(() -> {
            worker.set(Thread.currentThread());
            try {
                assertTrue(release.await(30, TimeUnit.SECONDS));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            task.run();
        });
        try {
            long t0 = System.nanoTime();
            CompletableFuture<GitDiffViewer.DiffModel> future = viewer.compareAsync(gated,
                    GitDiffViewer.Source.revision("HEAD"), GitDiffViewer.Source.workTree(), "big.java");
            long callNanos = System.nanoTime() - t0;
            // "UI-Thread" läuft weiter, während die Berechnung noch gar nicht begonnen hat.
            assertFalse(future.isDone(), "Berechnung läuft im Hintergrund");
            System.out.printf("compareAsync-Aufruf blockiert den Aufrufer %.3f ms%n", callNanos / 1e6);
            assertTrue(callNanos < 20_000_000L || !machineIsQuiet(), "Aufruf kehrt sofort zurück");
            release.countDown();
            GitDiffViewer.DiffModel model = future.get(30, TimeUnit.SECONDS);
            assertNotEquals(Thread.currentThread(), worker.get(), "Berechnung nicht auf dem aufrufenden Thread");
            assertReconstructs(model, a, b);
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
    }

    private static void assertReconstructs(GitDiffViewer.DiffModel m, List<String> a, List<String> b) {
        List<String> oldSide = new ArrayList<>();
        List<String> newSide = new ArrayList<>();
        for (GitDiffViewer.DiffRow r : m.rows()) {
            if (r.oldNo() > 0) {
                oldSide.add(r.oldText());
            }
            if (r.newNo() > 0) {
                newSide.add(r.newText());
            }
        }
        assertEquals(a.stream().map(s -> s.substring(0, s.length() - 1)).toList(), oldSide);
        assertEquals(b.stream().map(s -> s.substring(0, s.length() - 1)).toList(), newSide);
    }
}
