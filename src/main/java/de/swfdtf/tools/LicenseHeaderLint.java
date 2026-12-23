package de.swfdtf.tools;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Lint-Regel für Lizenzköpfe in {@code .vjava}-Dateien mit {@code --fix} ({@code #5392}).
 *
 * <p>Der Kopf steht als reiner Text (ohne Kommentarzeichen) in {@value #HEADER_FILE} im Projektwurzelverzeichnis
 * oder in der mit {@code --header} angegebenen Datei. Eine Datei hat den Kopf, wenn ihre ersten Zeilen (nach einem
 * BOM) Kommentare ({@code //} oder {@code #}) mit genau diesem Text sind. Ergänzt wird der Kopf als
 * {@code //}-Block mit folgender Leerzeile; BOM, Zeilenenden und der übrige Inhalt bleiben erhalten. Aufruf:
 * {@code LicenseHeaderLint [--fix] [--header <datei>] <projekt>}; Exit-Codes: {@code 0} ok, {@code 1} Köpfe fehlen,
 * {@code 2} Fehler.</p>
 */
public final class LicenseHeaderLint implements VJavaLintEngine.LintRule {

    /** Dateiname des Kopftexts im Projekt. */
    public static final String HEADER_FILE = ".vjava-license-header";

    /** Regelkennung. */
    public static final String RULE_ID = "license-header";

    private static final String CODE = "LH0001";
    private static final char BOM = '\uFEFF';
    private static final Set<String> SKIPPED = Set.of(".git", ".gradle", "build", "saves", "out", "dist");

    private final List<String> header;

    /**
     * Erzeugt die Regel.
     *
     * @param header Kopfzeilen ohne Kommentarzeichen
     * @throws IllegalArgumentException wenn der Kopf leer ist
     */
    public LicenseHeaderLint(List<String> header) {
        this.header = header.stream().map(String::strip).toList();
        if (this.header.stream().allMatch(String::isEmpty)) {
            throw new IllegalArgumentException("Lizenzkopf ist leer");
        }
    }

    /**
     * Prüft, ob der Quelltext mit dem Kopf beginnt.
     *
     * @param source Quelltext
     * @return {@code true}, wenn der Kopf vorhanden ist
     */
    public boolean hasHeader(String source) {
        String text = !source.isEmpty() && source.charAt(0) == BOM ? source.substring(1) : source;
        String[] lines = text.split("\r\n|\n|\r", -1);
        if (lines.length < header.size()) {
            return false;
        }
        for (int i = 0; i < header.size(); i++) {
            String line = lines[i].strip();
            int marker = line.startsWith("//") ? 2 : line.startsWith("#") ? 1 : 0;
            if (marker == 0 || !line.substring(marker).strip().equals(header.get(i))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Ergänzt den Kopf, falls er fehlt.
     *
     * @param source Quelltext
     * @return Quelltext mit Kopf; unverändert, wenn er schon vorhanden ist
     */
    public String addHeader(String source) {
        if (hasHeader(source)) {
            return source;
        }
        boolean bom = !source.isEmpty() && source.charAt(0) == BOM;
        String eol = source.contains("\r\n") ? "\r\n" : "\n";
        StringBuilder out = new StringBuilder();
        if (bom) {
            out.append(BOM);
        }
        for (String line : header) {
            out.append(line.isEmpty() ? "//" : "// " + line).append(eol);
        }
        return out.append(eol).append(source, bom ? 1 : 0, source.length()).toString();
    }

    @Override
    public List<VJavaDiagnostic> check(Path projectRoot) {
        try {
            List<VJavaDiagnostic> out = new ArrayList<>();
            for (Path file : affected(projectRoot)) {
                out.add(new VJavaDiagnostic(CODE, RULE_ID, VJavaLinter.Severity.WARNING, "Lizenzkopf fehlt",
                        projectRoot.relativize(file).toString().replace('\\', '/'), VJavaDiagnostic.Span.line(1),
                        List.of(), List.of("LicenseHeaderLint --fix ergänzt den Kopf")));
            }
            return out;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Liefert alle Skripte ohne Kopf.
     *
     * @param projectRoot Projektwurzel
     * @return sortierte Dateien
     * @throws IOException bei Lesefehlern (auch bei Dateien, die kein UTF-8 sind)
     */
    public List<Path> affected(Path projectRoot) throws IOException {
        List<Path> files = new ArrayList<>();
        Files.walkFileTree(projectRoot, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                boolean skip = !dir.equals(projectRoot) && SKIPPED.contains(dir.getFileName().toString());
                return skip ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (attrs.isRegularFile() && file.getFileName().toString().endsWith(".vjava")) {
                    files.add(file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        files.sort(null);
        List<Path> missing = new ArrayList<>();
        for (Path file : files) {
            if (!hasHeader(Files.readString(file, StandardCharsets.UTF_8))) {
                missing.add(file);
            }
        }
        return missing;
    }

    /**
     * Ergänzt den Kopf in allen betroffenen Skripten.
     *
     * @param projectRoot Projektwurzel
     * @return geänderte Dateien
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public List<Path> fix(Path projectRoot) throws IOException {
        List<Path> missing = affected(projectRoot);
        for (Path file : missing) {
            Files.writeString(file, addHeader(Files.readString(file, StandardCharsets.UTF_8)),
                    StandardCharsets.UTF_8);
        }
        return missing;
    }

    /**
     * Kommandozeilenlauf ohne {@code System.exit}.
     *
     * @param args Argumente
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return Exit-Code
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        boolean fix = false;
        Path headerFile = null;
        Path root = null;
        for (int i = 0; i < args.length; i++) {
            if ("--fix".equals(args[i])) {
                fix = true;
            } else if ("--header".equals(args[i]) && i + 1 < args.length) {
                headerFile = Path.of(args[++i]);
            } else if (!args[i].startsWith("--") && root == null) {
                root = Path.of(args[i]).toAbsolutePath().normalize();
            } else {
                err.println("Aufruf: LicenseHeaderLint [--fix] [--header <datei>] <projekt>");
                return 2;
            }
        }
        if (root == null || !Files.isDirectory(root)) {
            err.println("Aufruf: LicenseHeaderLint [--fix] [--header <datei>] <projekt>");
            return 2;
        }
        try {
            Path source = headerFile != null ? headerFile : root.resolve(HEADER_FILE);
            LicenseHeaderLint lint = new LicenseHeaderLint(Files.readAllLines(source, StandardCharsets.UTF_8));
            List<Path> files = fix ? lint.fix(root) : lint.affected(root);
            for (Path file : files) {
                out.println((fix ? "Kopf ergänzt: " : "Kopf fehlt: ") + root.relativize(file));
            }
            return !fix && !files.isEmpty() ? 1 : 0;
        } catch (IOException | IllegalArgumentException e) {
            err.println("LicenseHeaderLint: " + e);
            return 2;
        }
    }

    /**
     * Einstiegspunkt.
     *
     * @param args Argumente
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }
}
