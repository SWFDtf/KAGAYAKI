package de.swfdtf.git;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * P0-Welle 23 ({@code #1226}): Pure-Java-Git-Kern gegen Referenz-Repositories der echten git-CLI
 * (SHA-1 und SHA-256). Die CLI dient ausschließlich der Gegenprobe.
 */
class GitRepositoryServiceTest {

    private static final GitRepositoryService.PersonIdent AUTHOR =
            new GitRepositoryService.PersonIdent("Ada Tester", "ada@example.org", 1_700_000_000L, 60);
    private static final GitRepositoryService.PersonIdent COMMITTER =
            new GitRepositoryService.PersonIdent("Bob Commit", "bob@example.org", 1_700_000_100L, -330);

    @TempDir
    Path tmp;

    @BeforeAll
    static void requireGit() {
        boolean available;
        try {
            Process p = new ProcessBuilder("git", "--version").redirectErrorStream(true).start();
            available = p.waitFor(20, TimeUnit.SECONDS) && p.exitValue() == 0;
        } catch (IOException | InterruptedException e) {
            available = false;
        }
        assumeTrue(available, "git-CLI für die Gegenprobe nicht verfügbar");
    }

    @ParameterizedTest
    @EnumSource(GitRepositoryService.HashAlgorithm.class)
    void stageAndCommitProduceIdenticalTreeAndCommitHashes(GitRepositoryService.HashAlgorithm alg)
            throws Exception {
        Path ours = tmp.resolve("ours");
        Path ref = tmp.resolve("ref");
        for (Path dir : List.of(ours, ref)) {
            Files.createDirectories(dir);
            git(dir, "init", "-q", "-b", "main", "--object-format=" + format(alg));
            populate(dir);
        }
        GitRepositoryService svc = GitRepositoryService.discover(ours.resolve("src/deep")).orElseThrow();
        assertEquals(alg, svc.hashAlgorithm());
        assertEquals(ours.toRealPath(), svc.workTree().toRealPath());

        svc.stage(List.of());
        String ourTree = svc.writeTreeFromIndex();

        git(ref, "add", "-A");
        String refTree = git(ref, "write-tree");
        assertEquals(refTree, ourTree, "stage: Baumhash muss mit git übereinstimmen");
        assertEquals(refTree, git(ours, "write-tree"), "git muss unseren Index lesen können");
        assertEquals(git(ref, "ls-files", "-s"), git(ours, "ls-files", "-s"));

        String ourCommit = svc.commit("feat: erster Commit", AUTHOR, COMMITTER);
        String refCommit = gitEnv(ref, Map.of(
                "GIT_AUTHOR_NAME", AUTHOR.name(), "GIT_AUTHOR_EMAIL", AUTHOR.email(),
                "GIT_AUTHOR_DATE", "1700000000 +0100",
                "GIT_COMMITTER_NAME", COMMITTER.name(), "GIT_COMMITTER_EMAIL", COMMITTER.email(),
                "GIT_COMMITTER_DATE", "1700000100 -0530"), "commit-tree", refTree, "-m", "feat: erster Commit");
        assertEquals(refCommit, ourCommit, "commit: Commit-Hash muss mit git übereinstimmen");
        assertEquals(ourCommit, git(ours, "rev-parse", "HEAD"));
        assertEquals("", git(ours, "status", "--porcelain"));
        git(ours, "fsck", "--strict", "--no-dangling");

        GitRepositoryService.CommitInfo info = svc.readCommit(ourCommit);
        assertEquals(ourTree, info.tree());
        assertEquals(AUTHOR, info.author());
        assertEquals(COMMITTER, info.committer());
    }

    @ParameterizedTest
    @EnumSource(GitRepositoryService.HashAlgorithm.class)
    void checkoutRestoresWorkTreeIndexAndHeadOfGitCreatedCommits(GitRepositoryService.HashAlgorithm alg)
            throws Exception {
        Path repo = tmp.resolve("co");
        Files.createDirectories(repo);
        git(repo, "init", "-q", "-b", "main", "--object-format=" + format(alg));
        populate(repo);
        git(repo, "add", "-A");
        commitCli(repo, "c1");
        String c1 = git(repo, "rev-parse", "HEAD");
        Files.writeString(repo.resolve("README.md"), "geändert\n");
        Files.delete(repo.resolve("src/deep/b.vjava"));
        Files.writeString(repo.resolve("neu/datei.txt"), "x");
        git(repo, "add", "-A");
        commitCli(repo, "c2");
        String c2 = git(repo, "rev-parse", "HEAD");
        git(repo, "gc", "-q", "--aggressive");
        assertTrue(Files.list(repo.resolve(".git/objects/pack")).anyMatch(p -> p.toString().endsWith(".pack")));

        GitRepositoryService svc = GitRepositoryService.discover(repo).orElseThrow();
        assertEquals(c2, svc.resolve("HEAD").orElseThrow());
        assertEquals(c2, svc.resolve("main").orElseThrow());

        svc.checkout(c1);
        assertEquals(c1, git(repo, "rev-parse", "HEAD"));
        assertEquals("", git(repo, "status", "--porcelain"), "checkout c1 muss sauber sein");
        assertFalse(Files.exists(repo.resolve("neu/datei.txt")));
        assertEquals("print a\n", Files.readString(repo.resolve("src/deep/b.vjava")));
        assertEquals(git(repo, "rev-parse", c1 + "^{tree}"), svc.writeTreeFromIndex(),
                "checkout: Index-Baumhash = Commit-Baum");
        assertTrue(Files.isExecutable(repo.resolve("run.sh")));

        svc.checkout("main");
        assertEquals("main", svc.currentBranch().orElseThrow());
        assertEquals(c2, git(repo, "rev-parse", "HEAD"));
        assertEquals("", git(repo, "status", "--porcelain"));
        assertEquals(git(repo, "rev-parse", c2 + "^{tree}"), svc.writeTreeFromIndex());

        List<String> diff = new ArrayList<>();
        for (GitRepositoryService.TreeChange ch : svc.diffTrees(svc.readCommit(c1).tree(),
                svc.readCommit(c2).tree())) {
            diff.add(ch.type().name().charAt(0) + "\t" + ch.path());
        }
        assertEquals(git(repo, "diff-tree", "-r", "--name-status", "--no-renames", c1, c2),
                String.join("\n", diff));
    }

    @Test
    void readsPackedObjectsOfTheLocalRepository() throws Exception {
        Path cwd = Path.of("").toAbsolutePath();
        assumeTrue(Files.exists(cwd.resolve(".git")), "kein lokales Repository");
        GitRepositoryService svc = GitRepositoryService.discover(cwd.resolve("src/main/java")).orElseThrow();
        String head = svc.resolve("HEAD").orElseThrow();
        assertEquals(git(cwd, "rev-parse", "HEAD"), head);
        GitRepositoryService.CommitInfo commit = svc.readCommit(head);
        assertEquals(git(cwd, "rev-parse", "HEAD^{tree}"), commit.tree());
        String tree = commit.tree();
        assertEquals(tree, svc.hashObject(GitRepositoryService.ObjectType.TREE, svc.readObject(tree).data()));
        for (GitRepositoryService.TreeEntry e : svc.readTree(tree)) {
            GitRepositoryService.GitObject obj = svc.readObject(e.id());
            assertEquals(e.id(), svc.hashObject(obj.type(), obj.data()), e.name());
        }
        String parent = commit.parents().get(0);
        // Flache Klone (z. B. CI-Checkout mit depth 1) enthalten den Eltern-Commit nicht.
        assumeTrue(!"true".equals(git(cwd, "rev-parse", "--is-shallow-repository")),
                "Shallow clone: Eltern-Commit nicht lokal vorhanden");
        GitRepositoryService.CommitInfo pc = svc.readCommit(parent);
        assertEquals(git(cwd, "rev-parse", "HEAD~1^{tree}"), pc.tree());
        String changes = git(cwd, "diff-tree", "-r", "--name-only", "--no-renames", parent, head);
        List<String> ours = svc.diffTrees(pc.tree(), tree).stream()
                .map(GitRepositoryService.TreeChange::path).toList();
        assertEquals(changes, String.join("\n", ours));
        assertEquals(git(cwd, "ls-files", "-s").lines().count(),
                svc.readIndex().size(), "Index-Einträge des lokalen Repos");
    }

    @ParameterizedTest
    @EnumSource(GitRepositoryService.HashAlgorithm.class)
    void initStageCommitAndThreeWayMergeMatchGit(GitRepositoryService.HashAlgorithm alg) throws Exception {
        Path repo = tmp.resolve("merge");
        Files.createDirectories(repo);
        GitRepositoryService svc = GitRepositoryService.init(repo, alg);
        Files.writeString(repo.resolve("story.vjava"), "l1\nl2\nl3\nl4\nl5\nl6\nl7\n");
        Files.writeString(repo.resolve("konflikt.txt"), "basis\n");
        svc.stage(List.of("."));
        String base = svc.commit("base", AUTHOR, COMMITTER);
        assertEquals(format(alg), git(repo, "rev-parse", "--show-object-format"));
        git(repo, "fsck", "--strict", "--no-dangling");

        Files.writeString(repo.resolve("story.vjava"), "l1\nOURS\nl3\nl4\nl5\nl6\nl7\n");
        Files.writeString(repo.resolve("konflikt.txt"), "unsere\n");
        svc.stage(List.of());
        String ours = svc.commit("ours", AUTHOR, COMMITTER);

        svc.updateRef("refs/heads/feature", base);
        svc.checkout("feature");
        Files.writeString(repo.resolve("story.vjava"), "l1\nl2\nl3\nl4\nl5\nTHEIRS\nl7\n");
        Files.writeString(repo.resolve("konflikt.txt"), "fremde\n");
        Files.writeString(repo.resolve("extra.txt"), "neu\n");
        svc.stage(List.of());
        String theirs = svc.commit("theirs", AUTHOR, COMMITTER);
        assertEquals(base, svc.mergeBase(ours, theirs).orElseThrow());

        GitRepositoryService.MergeOutcome conflict = svc.mergeTrees(svc.readCommit(base).tree(),
                svc.readCommit(ours).tree(), svc.readCommit(theirs).tree());
        assertEquals(List.of("konflikt.txt"), conflict.conflicts());

        svc.checkout("main");
        Files.writeString(repo.resolve("konflikt.txt"), "fremde\n");
        svc.stage(List.of("konflikt.txt"));
        String ours2 = svc.commit("angleichen", AUTHOR, COMMITTER);
        GitRepositoryService.MergeOutcome merged = svc.merge("feature", "Merge feature", AUTHOR, COMMITTER);
        assertTrue(merged.clean());
        assertEquals("l1\nOURS\nl3\nl4\nl5\nTHEIRS\nl7\n", Files.readString(repo.resolve("story.vjava")));
        String refTree = git(repo, "merge-tree", "--write-tree", ours2, theirs);
        assertEquals(refTree, merged.treeId(), "3-Wege-Merge: Baumhash muss mit git merge-tree übereinstimmen");
        String head = git(repo, "rev-parse", "HEAD");
        assertEquals(List.of(ours2, theirs), svc.readCommit(head).parents());
        assertEquals("", git(repo, "status", "--porcelain"));
        git(repo, "fsck", "--strict", "--no-dangling");
    }

    @Test
    void lineDiffAndMergeAreByteExact() {
        byte[] a = "a\nb\nc\nd".getBytes(StandardCharsets.UTF_8);
        byte[] b = "a\nB\nc\nd\ne\n".getBytes(StandardCharsets.UTF_8);
        List<String> la = GitLineDiff.splitLines(a);
        List<String> lb = GitLineDiff.splitLines(b);
        assertArrayEquals(a, GitLineDiff.join(la));
        assertEquals(List.of(new GitLineDiff.Edit(1, 2, 1, 2), new GitLineDiff.Edit(3, 4, 3, 5)),
                GitLineDiff.diff(la, lb));
        assertTrue(GitLineDiff.unified(la, lb).startsWith("@@ -1,4 +1,5 @@\n a\n-b\n+B\n"));
        GitLineDiff.MergeText conflict = GitLineDiff.merge3(List.of("x\n"), List.of("y\n"), List.of("z\n"));
        assertEquals(1, conflict.conflicts());
        assertEquals("<<<<<<< ours\ny\n=======\nz\n>>>>>>> theirs\n",
                new String(conflict.toBytes(), StandardCharsets.UTF_8));
    }

    private static String format(GitRepositoryService.HashAlgorithm alg) {
        return alg == GitRepositoryService.HashAlgorithm.SHA256 ? "sha256" : "sha1";
    }

    private static void populate(Path dir) throws IOException {
        Files.createDirectories(dir.resolve("src/deep"));
        Files.createDirectories(dir.resolve("src/deep-er"));
        Files.createDirectories(dir.resolve("neu"));
        Files.writeString(dir.resolve("README.md"), "# Test\nÜmläüte ✓\n");
        Files.writeString(dir.resolve("src/a.vjava"), "label start:\n    \"Hallo\"\n");
        Files.writeString(dir.resolve("src/deep/b.vjava"), "print a\n");
        Files.writeString(dir.resolve("src/deep-er/c.txt"), "c");
        Files.writeString(dir.resolve("src/deep.txt"), "sortierung");
        Files.write(dir.resolve("bin.dat"), new byte[] {0, 1, 2, (byte) 0xff, 10, 0});
        Files.writeString(dir.resolve("neu/.keep"), "");
        Path run = dir.resolve("run.sh");
        Files.writeString(run, "#!/bin/sh\necho hi\n");
        Files.setPosixFilePermissions(run, PosixFilePermissions.fromString("rwxr-xr-x"));
    }

    private static void commitCli(Path repo, String msg) throws Exception {
        gitEnv(repo, Map.of("GIT_AUTHOR_NAME", "T", "GIT_AUTHOR_EMAIL", "t@e",
                "GIT_COMMITTER_NAME", "T", "GIT_COMMITTER_EMAIL", "t@e"), "commit", "-q", "-m", msg);
    }

    private static String git(Path dir, String... args) throws Exception {
        return gitEnv(dir, Map.of(), args);
    }

    private static String gitEnv(Path dir, Map<String, String> env, String... args) throws Exception {
        List<String> cmd = new ArrayList<>(List.of("git", "-c", "commit.gpgsign=false", "-c", "core.autocrlf=false",
                "-c", "gc.auto=0", "-c", "core.hooksPath=/dev/null"));
        cmd.addAll(List.of(args));
        ProcessBuilder pb = new ProcessBuilder(cmd).directory(dir.toFile());
        pb.environment().put("GIT_CONFIG_NOSYSTEM", "1");
        pb.environment().put("GIT_CONFIG_GLOBAL", "/dev/null");
        pb.environment().putAll(env);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(p.waitFor(120, TimeUnit.SECONDS), "git-Timeout");
        assertEquals(0, p.exitValue(), () -> String.join(" ", cmd) + " fehlgeschlagen:\n" + out);
        return out.strip();
    }
}
