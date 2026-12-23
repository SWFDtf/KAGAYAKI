package de.swfdtf.tools;

import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.ImportDecl;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreInterpreter;
import de.swfdtf.parser.VJavaCoreParser;
import de.swfdtf.parser.VJavaDiagnostic;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Führt die Code-Blöcke ({@code ```vjava}) in {@code ///}-Dokumentationskommentaren als Tests aus ({@code #5364}).
 *
 * <p>Jedes Beispiel wird mit dem echten Parser, Typprüfer und Interpreter der Kernsprache als Funktionsrumpf im
 * Modul seiner Datei übersetzt und ausgeführt; es sieht also alle Deklarationen dieser Datei. Eine Zeile
 * {@code ausdruck // => wert} prüft zusätzlich die Textdarstellung des Ergebnisses. Fehler werden mit Datei und
 * Zeilennummer im Original gemeldet.</p>
 */
public final class DocTestRunner {

    private static final String FENCE = "```";
    private static final String EXPECT = "// =>";
    private static final String LINE_MARK = "__doctest:";

    private DocTestRunner() {
    }

    /**
     * Ein Beispiel aus einem Doc-Kommentar.
     *
     * @param file      Quelldatei
     * @param fenceLine 1-basierte Zeile des öffnenden Zauns
     * @param lines     Code-Zeilen (Zeile {@code i} steht in der Datei bei {@code fenceLine + 1 + i})
     * @param closed    ob der Zaun geschlossen wurde
     */
    public record Example(Path file, int fenceLine, List<String> lines, boolean closed) {
        /** Kopiert die Zeilen. */
        public Example {
            lines = List.copyOf(lines);
        }
    }

    /**
     * Ein fehlgeschlagenes Beispiel.
     *
     * @param file    Quelldatei
     * @param line    1-basierte Zeile des Fehlers
     * @param message Beschreibung
     */
    public record Failure(Path file, int line, String message) {
        @Override
        public String toString() {
            return file + ":" + line + ": " + message;
        }
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param examples Anzahl der gefundenen Beispiele
     * @param failures Fehlschläge
     */
    public record Report(int examples, List<Failure> failures) {
        /** Kopiert die Liste. */
        public Report {
            failures = List.copyOf(failures);
        }

        /**
         * Liefert, ob alle Beispiele bestanden haben.
         *
         * @return {@code true} ohne Fehlschlag
         */
        public boolean passed() {
            return failures.isEmpty();
        }
    }

    /**
     * Sammelt die Beispiele eines Quelltexts.
     *
     * @param file   Quelldatei
     * @param source Quelltext
     * @return Beispiele in Dokumentreihenfolge
     */
    public static List<Example> extract(Path file, String source) {
        List<Example> out = new ArrayList<>();
        List<String> code = null;
        int start = 0;
        String[] lines = source.split("\r\n|\r|\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String stripped = lines[i].strip();
            String doc = null;
            if (stripped.startsWith("///")) {
                doc = stripped.substring(3);
                doc = doc.startsWith(" ") ? doc.substring(1) : doc;
            }
            if (code != null) {
                if (doc == null) {
                    out.add(new Example(file, start, code, false));
                    code = null;
                } else if (doc.strip().equals(FENCE)) {
                    out.add(new Example(file, start, code, true));
                    code = null;
                } else {
                    code.add(doc);
                }
            } else if (doc != null && doc.strip().equals(FENCE + "vjava")) {
                code = new ArrayList<>();
                start = i + 1;
            }
        }
        if (code != null) {
            out.add(new Example(file, start, code, false));
        }
        return out;
    }

    /**
     * Führt alle Beispiele aller {@code .vjava}-Dateien aus.
     *
     * @param root Datei oder Verzeichnis (rekursiv)
     * @return Ergebnis
     * @throws IOException bei Lesefehlern
     */
    public static Report run(Path root) throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(p -> p.toString().endsWith(".vjava") && Files.isRegularFile(p)).sorted().toList();
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
        List<ModuleUnit> units = new ArrayList<>();
        List<Example> examples = new ArrayList<>();
        List<Integer> owner = new ArrayList<>();
        List<Failure> failures = new ArrayList<>();
        for (Path file : files) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            List<Example> found = extract(file, source);
            try {
                ModuleUnit unit = VJavaCoreParser.parseScriptFile(VJavaParser.parse(file, source));
                for (Example e : found) {
                    examples.add(e);
                    owner.add(units.size());
                }
                units.add(unit);
            } catch (VJavaParseException e) {
                failures.add(new Failure(file, e.getLineNumber(), e.getMessage()));
            }
        }
        for (int i = 0; i < examples.size(); i++) {
            Failure failure = execute(units, owner.get(i), examples.get(i));
            if (failure != null) {
                failures.add(failure);
            }
        }
        return new Report(examples.size(), failures);
    }

    /**
     * Kommandozeileneinstieg: {@code DocTestRunner <datei|verzeichnis>}.
     *
     * @param args Argumente
     * @throws IOException bei Lesefehlern
     */
    public static void main(String[] args) throws IOException {
        int exit = runCli(args, System.out);
        if (exit != 0) {
            System.exit(exit);
        }
    }

    static int runCli(String[] args, PrintStream out) throws IOException {
        if (args.length != 1) {
            out.println("Aufruf: DocTestRunner <datei|verzeichnis>");
            return 2;
        }
        Report report = run(Path.of(args[0]));
        report.failures().forEach(out::println);
        out.println("Doc-Tests: " + report.examples() + " Beispiel(e), " + report.failures().size() + " Fehler");
        return report.passed() ? 0 : 1;
    }

    private static Failure execute(List<ModuleUnit> units, int owner, Example example) {
        if (!example.closed()) {
            return new Failure(example.file(), example.fenceLine(), "Code-Block ist nicht geschlossen");
        }
        if (example.lines().stream().allMatch(String::isBlank)) {
            return null;
        }
        String function = "__doctest" + example.fenceLine();
        try {
            // Erster Durchlauf ohne Einschübe: Übersetzungsfehler tragen exakt die Originalzeile.
            compile(units, owner, example, function, wrap(function, example.lines()));
        } catch (VJavaParseException e) {
            return new Failure(example.file(), e.getLineNumber(), e.getMessage());
        } catch (VJavaDiagnostic.CompilationFailure e) {
            VJavaDiagnostic first = e.diagnostics().stream()
                    .filter(d -> d.severity() == VJavaDiagnostic.Severity.ERROR)
                    .findFirst().orElse(e.diagnostics().get(0));
            return new Failure(example.file(), first.line(), first.code() + ": " + first.message());
        } catch (RuntimeException e) {
            return new Failure(example.file(), example.fenceLine(), String.valueOf(e.getMessage()));
        }
        VJavaCoreInterpreter interpreter = null;
        try {
            interpreter = compile(units, owner, example, function, wrap(function, instrument(example)));
            interpreter.call(units.get(owner).name(), function);
        } catch (RuntimeException e) {
            return new Failure(example.file(), lastLine(interpreter, example), "Laufzeitfehler: " + e.getMessage());
        }
        return checkExpectations(interpreter.output(), example);
    }

    private static VJavaCoreInterpreter compile(List<ModuleUnit> units, int owner, Example example,
                                                String function, String source) {
        ModuleUnit host = units.get(owner);
        // Die Wrapper-Zeile liegt auf der Zaunzeile, damit Code-Zeilen ihre Originalnummer behalten.
        ModuleUnit doc = VJavaCoreParser.parse(host.sourceFile(), source, example.fenceLine());
        List<Decl> decls = new ArrayList<>(host.decls());
        decls.addAll(doc.decls());
        List<ImportDecl> imports = new ArrayList<>(host.imports());
        imports.addAll(doc.imports());
        List<ModuleUnit> all = new ArrayList<>(units);
        all.set(owner, new ModuleUnit(host.name(), host.sourceFile(), imports, decls));
        return VJavaCoreInterpreter.fromUnits(all);
    }

    private static String wrap(String function, List<String> body) {
        StringBuilder sb = new StringBuilder("def ").append(function).append("():\n");
        for (String line : body) {
            sb.append("    ").append(line).append('\n');
        }
        return sb.toString();
    }

    /** Fügt Zeilenmarken vor Anweisungen der obersten Ebene ein und schreibt Erwartungen in Ausgaben um. */
    private static List<String> instrument(Example example) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        for (int i = 0; i < example.lines().size(); i++) {
            String line = example.lines().get(i);
            int number = example.fenceLine() + 1 + i;
            boolean statementStart = depth == 0 && !line.isBlank() && !Character.isWhitespace(line.charAt(0))
                    && !line.startsWith("else") && !line.startsWith("elif") && !line.startsWith("#")
                    && !line.startsWith("//") && !line.startsWith("@");
            depth = Math.max(0, depth + bracketDelta(line));
            if (statementStart) {
                out.add("print(\"" + LINE_MARK + number + "\")");
            }
            int at = expectationIndex(line);
            if (statementStart && at > 0) {
                out.add("print(" + line.substring(0, at).strip() + ")");
            } else {
                out.add(line);
            }
        }
        return out;
    }

    private static Failure checkExpectations(List<String> output, Example example) {
        for (int i = 0; i < example.lines().size(); i++) {
            String line = example.lines().get(i);
            int at = expectationIndex(line);
            if (at <= 0 || Character.isWhitespace(line.charAt(0))) {
                continue;
            }
            int number = example.fenceLine() + 1 + i;
            int mark = output.indexOf(LINE_MARK + number);
            if (mark < 0 || mark + 1 >= output.size()) {
                continue;
            }
            String expected = line.substring(at + EXPECT.length()).strip();
            String actual = output.get(mark + 1);
            if (!expected.equals(actual)) {
                return new Failure(example.file(), number, "erwartet " + expected + ", erhalten " + actual);
            }
        }
        return null;
    }

    private static int lastLine(VJavaCoreInterpreter interpreter, Example example) {
        if (interpreter != null) {
            List<String> output = interpreter.output();
            for (int i = output.size() - 1; i >= 0; i--) {
                if (output.get(i).startsWith(LINE_MARK)) {
                    return Integer.parseInt(output.get(i).substring(LINE_MARK.length()));
                }
            }
        }
        return example.fenceLine();
    }

    private static int expectationIndex(String line) {
        boolean inString = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inString && c == '\\') {
                i++;
            } else if (c == '"') {
                inString = !inString;
            } else if (!inString && line.startsWith(EXPECT, i)) {
                return i;
            }
        }
        return -1;
    }

    private static int bracketDelta(String line) {
        int delta = 0;
        boolean inString = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inString && c == '\\') {
                i++;
            } else if (c == '"') {
                inString = !inString;
            } else if (!inString && "([{".indexOf(c) >= 0) {
                delta++;
            } else if (!inString && ")]}".indexOf(c) >= 0) {
                delta--;
            }
        }
        return delta;
    }
}
