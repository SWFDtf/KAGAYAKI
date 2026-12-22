package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@link VJavaPreCommitHooks} ({@code #5348}): Ein Commit mit unformatierter {@code .vjava}-Datei
 * wird blockiert und die Datei automatisch korrigiert. Der End-to-End-Test läuft gegen ein echtes Git-Repository und
 * wird übersprungen, wenn kein {@code git} verfügbar ist.
 */
class VJavaPreCommitHooksTest {

    private static final String UNFORMATTED =
            "define lena = Character(\"Lena\")\nlabel start:\n\tlena \"Hallo\"   \n\treturn\n";
    private static final String INVALID = "label start\n    say\n";

    @TempDir
    Path repo;

    @Test
    void unformatierteDateiWirdKorrigiertUndBlockiert() throws IOException {
        Path file = repo.resolve("start.vjava");
        Files.writeString(file, UNFORMATTED);
        ByteArrayOutputStream err = new ByteArrayOutputStream();

        int code = VJavaPreCommitHooks.check(repo, List.of("start.vjava"), printStream(new ByteArrayOutputStream()),
                printStream(err));

        assertEquals(VJavaPreCommitHooks.EXIT_BLOCKED, code);
        assertEquals(VJavaCompilerApi.format(UNFORMATTED, FormatterConfig.DEFAULTS), Files.readString(file));
        assertTrue(err.toString(StandardCharsets.UTF_8).contains("automatisch formatiert"));
    }

    @Test
    void formatierteDateiWirdDurchgelassen() throws IOException {
        Path file = repo.resolve("ok.vjava");
        String formatted = VJavaCompilerApi.format(UNFORMATTED, FormatterConfig.DEFAULTS);
        Files.writeString(file, formatted);

        int code = VJavaPreCommitHooks.check(repo, List.of("ok.vjava"), printStream(new ByteArrayOutputStream()),
                printStream(new ByteArrayOutputStream()));

        assertEquals(VJavaPreCommitHooks.EXIT_OK, code);
        assertEquals(formatted, Files.readString(file));
    }

    @Test
    void syntaxfehlerBlockiertOhneDateiZuVeraendern() throws IOException {
        Path file = repo.resolve("kaputt.vjava");
        Files.writeString(file, INVALID);
        ByteArrayOutputStream err = new ByteArrayOutputStream();

        int code = VJavaPreCommitHooks.check(repo, List.of("kaputt.vjava"), printStream(new ByteArrayOutputStream()),
                printStream(err));

        assertEquals(VJavaPreCommitHooks.EXIT_BLOCKED, code);
        assertEquals(INVALID, Files.readString(file));
        assertTrue(err.toString(StandardCharsets.UTF_8).contains("Syntaxfehler"));
    }

    @Test
    void hookSkriptEnthaltMarkerUndEscaptePfade() {
        String script = VJavaPreCommitHooks.hookScript("/opt/j dk/bin/java", "/a'b/classes");
        assertTrue(script.startsWith("#!/bin/sh\n" + VJavaPreCommitHooks.HOOK_MARKER + "\n"));
        assertTrue(script.contains("'/opt/j dk/bin/java'"));
        assertTrue(script.contains("'/a'\\''b/classes'"));
        assertTrue(script.contains("de.swfdtf.tools.VJavaPreCommitHooks"));
    }

    @Test
    void gitCommitMitUnformatierterDateiWirdBlockiertUndKorrigiert() throws Exception {
        assumeTrue(gitAvailable(), "git nicht verfügbar");
        git("init", "-q");
        git("config", "user.email", "hook@example.invalid");
        git("config", "user.name", "hook");
        git("config", "commit.gpgsign", "false");

        String javaExe = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        VJavaPreCommitHooks.install(repo, javaExe, System.getProperty("java.class.path"));

        Path file = repo.resolve("start.vjava");
        Files.writeString(file, UNFORMATTED);
        git("add", "start.vjava");

        assertFalse(git("commit", "-q", "-m", "erster Versuch").success(), "Commit hätte blockiert werden müssen");
        assertEquals(VJavaCompilerApi.format(UNFORMATTED, FormatterConfig.DEFAULTS), Files.readString(file));

        git("add", "start.vjava");
        assertTrue(git("commit", "-q", "-m", "zweiter Versuch").success(), "korrigierte Datei muss committet werden");
    }

    private static PrintStream printStream(ByteArrayOutputStream buffer) {
        return new PrintStream(buffer, true, StandardCharsets.UTF_8);
    }

    private static boolean gitAvailable() {
        try {
            return new ProcessBuilder("git", "--version").redirectErrorStream(true).start()
                    .waitFor(10, TimeUnit.SECONDS);
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private GitResult git(String... args) throws Exception {
        String[] command = new String[args.length + 3];
        command[0] = "git";
        command[1] = "-C";
        command[2] = repo.toString();
        System.arraycopy(args, 0, command, 3, args.length);
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(120, TimeUnit.SECONDS), "git-Zeitlimit überschritten");
        return new GitResult(process.exitValue() == 0, output);
    }

    private record GitResult(boolean success, String output) {
    }
}
