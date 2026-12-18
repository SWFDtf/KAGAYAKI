package de.swfdtf.tools;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt #3238 End-to-End: Der echte Pre-Push-Hook blockiert einen Test-Commit mit Dummy-RSA-Schlüssel (Exit 1),
 * ein sauberer Commit wird gepusht. Alles läuft in temporären Repositorys; das Repo des Entwicklers bleibt
 * unberührt.
 */
class PrePushSecretGateTest {

    private static final String PEM_HEADER = "-----BEGIN " + "RSA PRIVATE KEY-----";
    private static final int TIMEOUT_SECONDS = 60;

    @Test
    void dummyRsaKeyCommitIsBlockedWithExitCodeOne(@TempDir Path tmp) throws Exception {
        Assumptions.assumeTrue(commandAvailable("git"), "git nicht verfügbar");
        Path remote = newBareRepo(tmp.resolve("remote.git"));
        Path work = newWorkRepo(tmp.resolve("work"), remote);

        Files.createDirectories(work.resolve("src/main/resources"));
        Files.writeString(work.resolve("src/main/resources/deploy.key"),
                PEM_HEADER + "\nMIIBOgIBAAJBAKj34GkxFhD90vcNLYLInFEX6Ppy1tPf9Cnzj4p4\n", StandardCharsets.UTF_8);
        git(work, "add", "src/main/resources/deploy.key");
        git(work, "commit", "-m", "test: dummy key");

        Result push = git(work, "push", "origin", "HEAD:refs/heads/main");

        assertEquals(1, push.exitCode(), push.output());
        assertTrue(push.output().contains("privater Schlüssel (PEM)") || push.output().contains("blockiert"),
                push.output());
        assertEquals(0, remoteRefCount(remote), "Blockierter Push darf keine Ref im Remote anlegen");
    }

    @Test
    void cleanCommitIsPushedSuccessfully(@TempDir Path tmp) throws Exception {
        Assumptions.assumeTrue(commandAvailable("git"), "git nicht verfügbar");
        Path remote = newBareRepo(tmp.resolve("remote.git"));
        Path work = newWorkRepo(tmp.resolve("work"), remote);

        Files.writeString(work.resolve("README.md"), "# Test\n", StandardCharsets.UTF_8);
        git(work, "add", "README.md");
        git(work, "commit", "-m", "docs: clean");

        Result push = git(work, "push", "origin", "HEAD:refs/heads/main");

        assertEquals(0, push.exitCode(), push.output());
        assertNotEquals(0, remoteRefCount(remote));
    }

    private static Path newBareRepo(Path dir) throws Exception {
        Files.createDirectories(dir);
        run(dir, List.of("git", "init", "--bare", "-q", dir.toString()));
        return dir;
    }

    private static Path newWorkRepo(Path dir, Path remote) throws Exception {
        Files.createDirectories(dir);
        git(dir, "init", "-q");
        git(dir, "remote", "add", "origin", remote.toString());
        Path hook = Path.of(System.getProperty("user.dir"), "scripts", "hooks", "pre-push");
        Path target = dir.resolve(".git/hooks/pre-push");
        Files.copy(hook, target);
        assertTrue(target.toFile().setExecutable(true));
        return dir;
    }

    private static int remoteRefCount(Path remote) throws Exception {
        Result refs = run(remote, List.of("git", "for-each-ref", "--format=%(refname)"));
        return refs.output().isBlank() ? 0 : refs.output().strip().split("\\R").length;
    }

    private static boolean commandAvailable(String command) {
        try {
            return run(Path.of(System.getProperty("user.dir")), List.of(command, "--version")).exitCode() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static Result git(Path dir, String... args) throws Exception {
        List<String> cmd = new ArrayList<>();
        cmd.add("git");
        cmd.add("-c");
        cmd.add("commit.gpgsign=false");
        cmd.addAll(List.of(args));
        return run(dir, cmd);
    }

    private static Result run(Path dir, List<String> cmd) throws Exception {
        ProcessBuilder builder = new ProcessBuilder(cmd).directory(dir.toFile()).redirectErrorStream(true);
        Map<String, String> env = builder.environment();
        env.put("GIT_AUTHOR_NAME", "Test");
        env.put("GIT_AUTHOR_EMAIL", "test@example.invalid");
        env.put("GIT_COMMITTER_NAME", "Test");
        env.put("GIT_COMMITTER_EMAIL", "test@example.invalid");
        env.put("KAGAYAKI_SCANNER", Path.of(System.getProperty("user.dir"),
                "src/main/java/de/swfdtf/tools/SecretScanner.java").toString());
        env.put("PATH", Path.of(System.getProperty("java.home"), "bin") + File.pathSeparator
                + env.getOrDefault("PATH", ""));
        Process process = builder.start();
        String output;
        try (InputStream in = process.getInputStream()) {
            output = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("Zeitüberschreitung: " + cmd);
        }
        return new Result(process.exitValue(), output);
    }

    private record Result(int exitCode, String output) {
    }
}
