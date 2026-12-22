package de.swfdtf.tools;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Git-{@code pre-commit}-Hook für {@code .vjava}-Dateien ({@code #5348}).
 *
 * <p>Der Hook prüft nur die gestagten Dateien (Status Added, Copied, Modified, Renamed). Eine Datei, die syntaktisch
 * ungültig ist, blockiert den Commit und wird nicht verändert. Eine unformatierte Datei wird im Arbeitsbaum durch
 * {@link VJavaCompilerApi#format} korrigiert; der Commit wird trotzdem blockiert, damit die korrigierte Fassung
 * bewusst erneut gestaged wird. Exit-Codes: {@code 0} alles in Ordnung, {@code 1} Commit blockiert,
 * {@code 2} Ausführungsfehler.</p>
 */
public final class VJavaPreCommitHooks {

    /** Exit-Code: keine Beanstandung, der Commit darf fortgesetzt werden. */
    public static final int EXIT_OK = 0;

    /** Exit-Code: Commit blockiert (Syntaxfehler oder automatisch korrigierte Dateien). */
    public static final int EXIT_BLOCKED = 1;

    /** Exit-Code: Ausführungsfehler, etwa kein Git-Repository. */
    public static final int EXIT_ERROR = 2;

    /** Kennzeichnung im Hook-Skript; nur Hooks mit dieser Zeile dürfen überschrieben werden. */
    public static final String HOOK_MARKER = "# vjava-pre-commit";

    private static final String EXTENSION = ".vjava";
    private static final Set<PosixFilePermission> EXECUTABLE = Set.of(
            PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE,
            PosixFilePermission.GROUP_READ, PosixFilePermission.GROUP_EXECUTE,
            PosixFilePermission.OTHERS_READ, PosixFilePermission.OTHERS_EXECUTE);

    private VJavaPreCommitHooks() {
    }

    /**
     * Einstiegspunkt des Hooks. Erhält das Wurzelverzeichnis des Repositorys als erstes Argument.
     *
     * @param args {@code args[0]} ist das Repository-Wurzelverzeichnis
     */
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("vjava-pre-commit: erwartet genau ein Argument (Repository-Wurzel)");
            System.exit(EXIT_ERROR);
        }
        System.exit(run(Path.of(args[0]), System.out, System.err));
    }

    /**
     * Prüft alle gestagten {@code .vjava}-Dateien des Repositorys.
     *
     * @param repoRoot Wurzelverzeichnis des Repositorys
     * @param out      Standardausgabe für Hinweise
     * @param err      Fehlerausgabe für Blockaden
     * @return Exit-Code ({@link #EXIT_OK}, {@link #EXIT_BLOCKED} oder {@link #EXIT_ERROR})
     */
    public static int run(Path repoRoot, PrintStream out, PrintStream err) {
        Objects.requireNonNull(repoRoot, "repoRoot");
        try {
            List<String> staged = stagedVjavaFiles(repoRoot);
            return check(repoRoot, staged, out, err);
        } catch (IOException | InterruptedException e) {
            err.println("vjava-pre-commit: " + e.getMessage());
            return EXIT_ERROR;
        }
    }

    /**
     * Prüft eine explizite Dateiliste (relativ zum Wurzelverzeichnis). Unabhängig von Git testbar.
     *
     * @param repoRoot   Wurzelverzeichnis
     * @param relPaths   relative Pfade der zu prüfenden Dateien
     * @param out        Standardausgabe für Hinweise
     * @param err        Fehlerausgabe für Blockaden
     * @return Exit-Code
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static int check(Path repoRoot, List<String> relPaths, PrintStream out, PrintStream err)
            throws IOException {
        Objects.requireNonNull(repoRoot, "repoRoot");
        Objects.requireNonNull(relPaths, "relPaths");
        boolean blocked = false;
        for (String rel : relPaths) {
            if (!rel.endsWith(EXTENSION)) {
                continue;
            }
            Path file = repoRoot.resolve(rel);
            String source = Files.readString(file, StandardCharsets.UTF_8);
            List<String> errors = VJavaCompilerApi.syntaxErrors(file, source);
            if (!errors.isEmpty()) {
                blocked = true;
                for (String error : errors) {
                    err.println("vjava-pre-commit: Syntaxfehler in " + rel + ": " + error);
                }
                continue;
            }
            String formatted = VJavaCompilerApi.format(source, FormatterConfig.resolve(file, repoRoot));
            if (!formatted.equals(source)) {
                Files.writeString(file, formatted, StandardCharsets.UTF_8);
                blocked = true;
                err.println("vjava-pre-commit: " + rel + " automatisch formatiert; bitte erneut stagen");
            }
        }
        if (blocked) {
            err.println("vjava-pre-commit: Commit blockiert");
            return EXIT_BLOCKED;
        }
        out.println("vjava-pre-commit: " + relPaths.size() + " Dateien geprüft");
        return EXIT_OK;
    }

    /**
     * Installiert den Hook in {@code .git/hooks/pre-commit}. Ein fremder, nicht gekennzeichneter Hook wird nicht
     * überschrieben.
     *
     * @param repoRoot  Wurzelverzeichnis mit {@code .git}-Verzeichnis
     * @param javaExe   absoluter Pfad zur {@code java}-Executable
     * @param classpath Klassenpfad, der {@code de.swfdtf.tools.VJavaPreCommitHooks} enthält
     * @return Pfad des geschriebenen Hooks
     * @throws IOException wenn das Hook-Verzeichnis fehlt oder ein fremder Hook existiert
     */
    public static Path install(Path repoRoot, String javaExe, String classpath) throws IOException {
        Path hooksDir = repoRoot.resolve(".git").resolve("hooks");
        if (!Files.isDirectory(hooksDir)) {
            throw new IOException("kein Git-Hook-Verzeichnis: " + hooksDir);
        }
        Path hook = hooksDir.resolve("pre-commit");
        if (Files.exists(hook) && !Files.readString(hook, StandardCharsets.UTF_8).contains(HOOK_MARKER)) {
            throw new IOException("fremder pre-commit-Hook vorhanden, Installation abgebrochen: " + hook);
        }
        Files.writeString(hook, hookScript(javaExe, classpath), StandardCharsets.UTF_8);
        Files.setPosixFilePermissions(hook, EXECUTABLE);
        return hook;
    }

    /**
     * Erzeugt den Inhalt des Hook-Skripts.
     *
     * @param javaExe   absoluter Pfad zur {@code java}-Executable
     * @param classpath Klassenpfad mit dieser Klasse
     * @return POSIX-Shell-Skript
     */
    public static String hookScript(String javaExe, String classpath) {
        Objects.requireNonNull(javaExe, "javaExe");
        Objects.requireNonNull(classpath, "classpath");
        return "#!/bin/sh\n"
                + HOOK_MARKER + "\n"
                + "exec " + shellQuote(javaExe) + " -cp " + shellQuote(classpath)
                + " de.swfdtf.tools.VJavaPreCommitHooks \"$(git rev-parse --show-toplevel)\"\n";
    }

    /**
     * Liefert die gestagten {@code .vjava}-Dateien (Status A, C, M, R) relativ zum Wurzelverzeichnis.
     *
     * @param repoRoot Wurzelverzeichnis
     * @return sortierte Liste relativer Pfade
     * @throws IOException          wenn {@code git} nicht startet oder fehlschlägt
     * @throws InterruptedException wenn das Warten auf {@code git} unterbrochen wird
     */
    public static List<String> stagedVjavaFiles(Path repoRoot) throws IOException, InterruptedException {
        Process process = new ProcessBuilder("git", "-C", repoRoot.toString(), "diff", "--cached",
                "--name-only", "-z", "--diff-filter=ACMR")
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        String output;
        try (InputStream in = process.getInputStream()) {
            output = new String(readAll(in), StandardCharsets.UTF_8);
        }
        int exit = process.waitFor();
        if (exit != 0) {
            throw new IOException("git diff --cached fehlgeschlagen (Exit " + exit + ")");
        }
        List<String> files = new ArrayList<>();
        for (String entry : output.split("\0")) {
            if (entry.endsWith(EXTENSION)) {
                files.add(entry);
            }
        }
        files.sort(null);
        return files;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        in.transferTo(buffer);
        return buffer.toByteArray();
    }

    private static String shellQuote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }
}
