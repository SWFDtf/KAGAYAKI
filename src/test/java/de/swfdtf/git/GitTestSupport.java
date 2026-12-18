package de.swfdtf.git;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Gemeinsame Testhelfer für die Git-Panel-Tests ({@code #1236}–{@code #1238}): Aufruf der git-CLI als
 * Gegenprobe und Aufbau kleiner Referenz-Repositories.
 */
final class GitTestSupport {

    private GitTestSupport() {
    }

    /** Überspringt den Test, wenn keine git-CLI verfügbar ist. */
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

    /**
     * Führt git in {@code dir} aus und erwartet Exit-Code 0.
     *
     * @param dir  Arbeitsverzeichnis
     * @param args Argumente
     * @return Standardausgabe (getrimmt)
     * @throws Exception bei Prozessfehlern
     */
    static String git(Path dir, String... args) throws Exception {
        List<String> cmd = new ArrayList<>(List.of("git", "-c", "commit.gpgsign=false", "-c", "core.autocrlf=false",
                "-c", "gc.auto=0", "-c", "core.hooksPath=/dev/null", "-c", "user.name=T", "-c", "user.email=t@e"));
        cmd.addAll(List.of(args));
        ProcessBuilder pb = new ProcessBuilder(cmd).directory(dir.toFile());
        pb.environment().put("GIT_CONFIG_NOSYSTEM", "1");
        pb.environment().put("GIT_CONFIG_GLOBAL", "/dev/null");
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(p.waitFor(120, TimeUnit.SECONDS), "git-Timeout");
        assertEquals(0, p.exitValue(), () -> String.join(" ", cmd) + " fehlgeschlagen:\n" + out);
        return out.stripTrailing();
    }

    /**
     * Schreibt eine UTF-8-Datei.
     *
     * @param dir  Basisverzeichnis
     * @param rel  relativer Pfad
     * @param text Inhalt
     * @throws IOException bei Schreibfehlern
     */
    static void write(Path dir, String rel, String text) throws IOException {
        Path f = dir.resolve(rel);
        Files.createDirectories(f.getParent());
        Files.writeString(f, text, StandardCharsets.UTF_8);
    }

    /**
     * Erzeugt {@code count} Zeilen {@code prefix + index}.
     *
     * @param prefix Zeilenpräfix
     * @param count  Anzahl
     * @return Zeilenliste mit {@code \n}
     */
    static List<String> numbered(String prefix, int count) {
        List<String> lines = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            lines.add(prefix + i + "\n");
        }
        return lines;
    }
}
