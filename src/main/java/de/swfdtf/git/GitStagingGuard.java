package de.swfdtf.git;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Wächter gegen unerwünschtes Stagen ({@code #1304}): erkennt Build-Ausgaben, {@code .trash/}-Inhalte und
 * ungetrackte Binärdateien über 50 MB und bietet den Eintrag in {@code .gitignore} an.
 */
public final class GitStagingGuard {

    /** Schwelle für große Binärdateien in Byte (50 MB). */
    public static final long LARGE_FILE_BYTES = 50L * 1024 * 1024;

    /** Anzahl der Bytes, die zur Binärerkennung gelesen werden. */
    private static final int SNIFF_BYTES = 8000;

    private GitStagingGuard() {
    }

    /** Grund für eine Warnung. */
    public enum Reason {
        /** Pfad liegt unter {@code build/}. */
        BUILD_OUTPUT,
        /** Pfad liegt unter {@code .trash/}. */
        TRASH_DIRECTORY,
        /** Ungetrackte Binärdatei über {@link #LARGE_FILE_BYTES}. */
        LARGE_BINARY
    }

    /**
     * Eine Warnung zu einem Pfad.
     *
     * @param path      Pfad relativ zum Arbeitsbaum
     * @param reason    Grund der Warnung
     * @param sizeBytes Dateigröße in Byte (0 bei nicht vorhandenen Dateien)
     */
    public record Finding(String path, Reason reason, long sizeBytes) {

        /**
         * Liefert die Zeile, die der Ein-Klick-Eintrag in {@code .gitignore} ergänzt.
         *
         * @return Muster für {@code .gitignore}
         */
        public String gitignoreEntry() {
            return switch (reason) {
                case BUILD_OUTPUT -> "build/";
                case TRASH_DIRECTORY -> ".trash/";
                case LARGE_BINARY -> path;
            };
        }
    }

    /**
     * Prüft Pfade vor dem Stagen. Der Aufrufer übergibt nur ungetrackte Pfade.
     *
     * @param workTree      Arbeitsbaum-Wurzel
     * @param relativePaths zu stagende Pfade relativ zur Wurzel
     * @return Warnungen; leer, wenn nichts zu beanstanden ist
     * @throws IOException bei Lesefehlern
     */
    public static List<Finding> check(Path workTree, List<String> relativePaths) throws IOException {
        List<Finding> findings = new ArrayList<>();
        for (String raw : relativePaths) {
            String p = raw.replace('\\', '/');
            Path file = workTree.resolve(p);
            long size = Files.isRegularFile(file) ? Files.size(file) : 0L;
            if (p.startsWith("build/")) {
                findings.add(new Finding(p, Reason.BUILD_OUTPUT, size));
            } else if (p.startsWith(".trash/")) {
                findings.add(new Finding(p, Reason.TRASH_DIRECTORY, size));
            } else if (size > LARGE_FILE_BYTES && isBinary(file)) {
                findings.add(new Finding(p, Reason.LARGE_BINARY, size));
            }
        }
        return findings;
    }

    /**
     * Ergänzt den Eintrag am Ende von {@code .gitignore}, sofern er dort noch nicht steht.
     *
     * @param workTree Arbeitsbaum-Wurzel
     * @param entry    Muster, z. B. {@code build/}
     * @throws IOException bei Schreibfehlern
     */
    public static void addGitignoreEntry(Path workTree, String entry) throws IOException {
        Path gitignore = workTree.resolve(".gitignore");
        String existing = Files.exists(gitignore) ? Files.readString(gitignore, StandardCharsets.UTF_8) : "";
        for (String line : existing.split("\n")) {
            if (line.strip().equals(entry)) {
                return;
            }
        }
        String prefix = existing.isEmpty() || existing.endsWith("\n") ? "" : "\n";
        Files.writeString(gitignore, prefix + entry + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
    }

    private static boolean isBinary(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] head = in.readNBytes(SNIFF_BYTES);
            for (byte b : head) {
                if (b == 0) {
                    return true;
                }
            }
            return false;
        }
    }
}
