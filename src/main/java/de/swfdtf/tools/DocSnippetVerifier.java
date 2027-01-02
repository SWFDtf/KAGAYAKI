package de.swfdtf.tools;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

/**
 * Prüft die Codeblöcke der Dokumentation gegen die aktuelle Engine-API (#3240).
 *
 * <p>{@code ```java}-Blöcke werden mit dem JDK-Compiler gegen den Laufzeit-Klassenpfad übersetzt; Imports stehen
 * oben, der restliche Inhalt wird in eine Klasse gelegt. {@code ```vjava}-Blöcke laufen durch den
 * {@link VJavaLinter}. Ein Block, dem unmittelbar eine Zeile {@code <!-- verify: skip ... -->} vorausgeht, ist ein
 * bewusst unvollständiges Fragment und wird nicht geprüft; die Anzahl wird ausgegeben.</p>
 */
public final class DocSnippetVerifier {

    /** Markierung, die einen Block als nicht prüfbares Fragment kennzeichnet. */
    public static final String SKIP_MARKER = "<!-- verify: skip";

    /** Nur statische Einstiegspunkte. */
    private DocSnippetVerifier() {
    }

    /**
     * Ein extrahierter Codeblock.
     *
     * @param file Markdown-Datei
     * @param line Zeilennummer der öffnenden Zeile
     * @param lang Sprache ({@code java} oder {@code vjava})
     * @param code Blockinhalt
     */
    public record Snippet(Path file, int line, String lang, String code) {
    }

    /**
     * Ein fehlgeschlagener Block mit Diagnose.
     *
     * @param snippet betroffener Block
     * @param message Fehlermeldung
     */
    public record Failure(Snippet snippet, String message) {
    }

    /**
     * Ergebnis eines Laufs über alle Markdown-Dateien.
     *
     * @param checked Anzahl geprüfter Blöcke
     * @param skipped Anzahl als Fragment übersprungener Blöcke
     * @param failures fehlgeschlagene Blöcke
     */
    public record Result(int checked, int skipped, List<Failure> failures) {
    }

    /**
     * Extrahiert alle {@code java}- und {@code vjava}-Blöcke einer Markdown-Datei.
     *
     * @param markdown Datei
     * @return Blöcke, auch übersprungene (ohne Marker-Auswertung hier, siehe {@link #verifyAll(Path)})
     * @throws IOException bei Lesefehlern
     */
    public static List<Snippet> extract(Path markdown) throws IOException {
        List<String> lines = Files.readAllLines(markdown, StandardCharsets.UTF_8);
        List<Snippet> out = new ArrayList<>();
        boolean inside = false;
        String lang = null;
        int start = 0;
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String trimmed = line.trim();
            if (!inside && (trimmed.equals("```java") || trimmed.equals("```vjava"))) {
                inside = true;
                lang = trimmed.substring(3);
                start = i + 1;
                code.setLength(0);
            } else if (inside && trimmed.startsWith("```")) {
                inside = false;
                out.add(new Snippet(markdown, start, lang, code.toString()));
            } else if (inside) {
                code.append(line).append('\n');
            }
        }
        return out;
    }

    /**
     * Prüft alle {@code .md}-Dateien in {@code docsDir} und seinen Unterordnern.
     *
     * @param docsDir Dokumentationsordner
     * @return Ergebnis mit Fehlschlägen
     * @throws IOException bei Lese- oder Schreibfehlern im Arbeitsverzeichnis
     */
    public static Result verifyAll(Path docsDir) throws IOException {
        int checked = 0;
        int skipped = 0;
        List<Failure> failures = new ArrayList<>();
        List<Path> markdownFiles;
        try (Stream<Path> files = Files.walk(docsDir)) {
            markdownFiles = files.filter(p -> p.toString().endsWith(".md")).sorted().toList();
        }
        Path scratch = Files.createTempDirectory("doc-snippets");
        try {
            for (Path markdown : markdownFiles) {
                List<String> lines = Files.readAllLines(markdown, StandardCharsets.UTF_8);
                for (Snippet snippet : extract(markdown)) {
                    if (isSkipped(lines, snippet.line() - 2)) {
                        skipped++;
                        continue;
                    }
                    checked++;
                    String fence = lines.get(snippet.line() - 1);
                    int indent = fence.length() - fence.stripLeading().length();
                    Snippet normalized = indent > 0
                            ? new Snippet(snippet.file(), snippet.line(), snippet.lang(),
                                    dedent(snippet.code(), indent))
                            : snippet;
                    String error = check(normalized, scratch);
                    if (error != null) {
                        failures.add(new Failure(snippet, error));
                    }
                }
            }
        } finally {
            deleteTree(scratch);
        }
        return new Result(checked, skipped, failures);
    }

    /**
     * Prüft einen einzelnen Block.
     *
     * @param snippet Block
     * @param scratch Arbeitsverzeichnis für vJava-Dateien
     * @return {@code null} bei Erfolg, sonst die Fehlermeldung
     * @throws IOException bei Schreibfehlern im Arbeitsverzeichnis
     */
    static String check(Snippet snippet, Path scratch) throws IOException {
        if ("java".equals(snippet.lang())) {
            return compileJava(javaSource(snippet.code()));
        }
        Path dir = Files.createTempDirectory(scratch, "vjava");
        Files.writeString(dir.resolve("snippet.vjava"), snippet.code(), StandardCharsets.UTF_8);
        VJavaLinter.LintReport report = VJavaLinter.lint(dir);
        if (report.hasErrors()) {
            return "vJava-Lint-Fehler: " + report;
        }
        return null;
    }

    /**
     * Baut eine kompilierbare Compilation-Unit: Imports nach oben, Rest in eine Klasse.
     *
     * @param code Blockinhalt
     * @return Java-Quelltext
     */
    static String javaSource(String code) {
        StringBuilder imports = new StringBuilder();
        StringBuilder body = new StringBuilder();
        for (String line : code.split("\\R", -1)) {
            if (line.startsWith("import ")) {
                imports.append(line).append('\n');
            } else {
                body.append(line).append('\n');
            }
        }
        return imports + "final class DocSnippet {\n" + body + "}\n";
    }

    /**
     * Übersetzt Quelltext im Speicher und liefert die Fehlermeldungen.
     *
     * @param source Quelltext
     * @return {@code null} bei Erfolg, sonst die Fehlermeldungen
     */
    static String compileJava(String source) throws IOException {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return "kein Java-Compiler verfügbar (JDK nötig)";
        }
        Path classes = Files.createTempDirectory("doc-snippet-classes");
        try {
            DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
            JavaFileObject unit = new Source("DocSnippet.java", source);
            List<String> options = List.of("-proc:none", "-d", classes.toString(),
                    "-classpath", System.getProperty("java.class.path"));
            JavaCompiler.CompilationTask task = compiler.getTask(null, null, diagnostics, options, null,
                    List.of(unit));
            if (task.call()) {
                return null;
            }
            StringBuilder message = new StringBuilder();
            for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
                if (d.getKind() == Diagnostic.Kind.ERROR) {
                    message.append("Zeile ").append(d.getLineNumber()).append(": ")
                            .append(d.getMessage(Locale.ROOT)).append('\n');
                }
            }
            return message.toString().strip();
        } finally {
            deleteTree(classes);
        }
    }

    /**
     * Prüft, ob der Block unmittelbar nach dem Marker steht.
     *
     * @param lines alle Zeilen der Datei
     * @param index Index der Zeile vor dem öffnenden Fence
     * @return {@code true}, wenn der Marker dort steht
     */
    private static String dedent(String code, int indent) {
        StringBuilder out = new StringBuilder();
        for (String line : code.split("\\R", -1)) {
            int strip = 0;
            while (strip < indent && strip < line.length() && line.charAt(strip) == ' ') {
                strip++;
            }
            out.append(line, strip, line.length()).append('\n');
        }
        return out.toString();
    }

    private static boolean isSkipped(List<String> lines, int index) {
        return index >= 0 && index < lines.size() && lines.get(index).trim().startsWith(SKIP_MARKER);
    }

    private static void deleteTree(Path root) throws IOException {
        try (Stream<Path> walk = Files.walk(root)) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        }
    }

    /**
     * Einstieg für Gradle ({@code verifyDocSnippets}). Beendet den Prozess mit 1 bei Fehlschlägen.
     *
     * @param args optional: Dokumentationsordner (Standard: {@code docs})
     * @throws IOException bei Lesefehlern
     */
    public static void main(String[] args) throws IOException {
        Path docs = Path.of(args.length > 0 ? args[0] : "docs");
        Result result = verifyAll(docs);
        System.out.println("[verifyDocSnippets] geprüft=" + result.checked() + " übersprungen(Fragment)="
                + result.skipped() + " fehlgeschlagen=" + result.failures().size());
        for (Failure failure : result.failures()) {
            System.out.println("FAIL " + failure.snippet().file() + ":" + failure.snippet().line()
                    + " [" + failure.snippet().lang() + "]\n" + failure.message());
        }
        if (!result.failures().isEmpty()) {
            System.exit(1);
        }
    }

    /** In-Memory-Quelldatei für den JDK-Compiler. */
    private static final class Source extends SimpleJavaFileObject {
        private final String content;

        Source(String name, String content) {
            super(URI.create("string:///" + name), JavaFileObject.Kind.SOURCE);
            this.content = content;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return content;
        }
    }
}
