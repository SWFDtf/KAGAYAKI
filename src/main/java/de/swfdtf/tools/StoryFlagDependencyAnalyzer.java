package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Statische Flag-Abhängigkeitsanalyse über alle Szenen eines Projekts ({@code #4244}).
 *
 * <p>Schreibstellen sind die Zuweisungen aus {@link VJavaAst.SetVarStatement} (auch innerhalb von
 * {@code set:}-Blöcken), ohne reine {@code default}-Deklarationen. Lesend gilt jeder Bezeichner, der in einer
 * Quellzeile irgendeines Skripts außerhalb der Zuweisungsseite vorkommt: Bedingungen, Zuweisungs-Rechte-Seiten,
 * Dialogtext mit Interpolation, {@code match}-Subjekte und eingebettete Java-Blöcke. Diese Auswertung ist
 * bewusst überapproximierend, damit keine echte Lesestelle übersehen und kein Fehlalarm erzeugt wird. Ein
 * Flag, das ausschließlich in Kommentarzeilen vorkommt, gilt als ungelesen.</p>
 *
 * <p>Jede Schreibstelle eines Flags, das im gesamten Projekt nie gelesen wird, löst eine Warnung
 * {@value #CODE_ORPHAN_FLAG} mit Datei und Zeile der Schreibstelle aus.</p>
 */
public final class StoryFlagDependencyAnalyzer {

    /** Diagnosecode für eine Schreibstelle ohne jede Lesestelle im Projekt. */
    public static final String CODE_ORPHAN_FLAG = "NAR002_ORPHAN_FLAG";

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final String COMPOUND_OPERATOR_CHARS = "+-*/%&|^<>!";

    /**
     * Eine Schreibstelle eines Flags.
     *
     * @param name       Variablenname
     * @param sourceFile Quelldatei
     * @param lineNumber 1-basierte Zeile
     */
    private record WriteSite(String name, String sourceFile, int lineNumber) {
    }

    /** Nicht instanziierbar. */
    private StoryFlagDependencyAnalyzer() {
    }

    /**
     * Analysiert die Skripte eines Projekts und meldet jede Schreibstelle ohne Lesestelle.
     *
     * @param scripts geparste Skripte
     * @return eine Diagnose je verwaister Schreibstelle, in Skriptreihenfolge
     * @throws UncheckedIOException wenn eine Skriptdatei nicht gelesen werden kann
     */
    public static List<NarrativeLinter.Diagnostic> analyze(List<VJavaAst.ScriptFileAst> scripts) {
        Set<String> reads = new HashSet<>();
        List<WriteSite> writes = new ArrayList<>();
        for (VJavaAst.ScriptFileAst script : scripts) {
            Map<Integer, String> writeLines = new HashMap<>();
            List<WriteSite> scriptWrites = new ArrayList<>();
            collectWrites(script, scriptWrites);
            for (WriteSite site : scriptWrites) {
                writeLines.putIfAbsent(site.lineNumber(), site.name());
            }
            writes.addAll(scriptWrites);
            collectReads(script.filePath(), writeLines, reads);
        }
        List<NarrativeLinter.Diagnostic> out = new ArrayList<>();
        for (WriteSite site : writes) {
            if (!reads.contains(site.name())) {
                out.add(new NarrativeLinter.Diagnostic(CODE_ORPHAN_FLAG, NarrativeLinter.Severity.WARNING,
                        site.sourceFile(), site.lineNumber(),
                        "Flag '" + site.name() + "' wird geschrieben, aber nirgends gelesen"));
            }
        }
        return out;
    }

    private static void collectWrites(VJavaAst.ScriptFileAst script, List<WriteSite> out) {
        NarrativeLinter.forEachStatementInScripts(List.of(script), statement -> {
            if (statement instanceof VJavaAst.SetVarStatement sv && !sv.isDefaultOnly()) {
                out.add(new WriteSite(sv.varName(), sv.sourceFile(), sv.lineNumber()));
            }
        });
    }

    private static void collectReads(Path file, Map<Integer, String> writeLines, Set<String> reads) {
        List<String> lines;
        try {
            lines = Files.readAllLines(file);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        for (int i = 0; i < lines.size(); i++) {
            String text = lines.get(i);
            String trimmed = text.trim();
            if (trimmed.startsWith("//") || trimmed.startsWith("::") || trimmed.startsWith("#")) {
                continue;
            }
            String scanned = writeLines.containsKey(i + 1) ? assignedValueSide(text) : text;
            Matcher matcher = IDENTIFIER.matcher(scanned);
            while (matcher.find()) {
                reads.add(matcher.group());
            }
        }
    }

    /**
     * Entfernt die Zuweisungsseite einer einfachen Zuweisung ({@code name = expr}), damit der Zielname nicht als
     * Lesestelle zählt. Zusammengesetzte Zuweisungen ({@code name += 1}) lesen den Zielnamen mit und bleiben
     * unverändert.
     *
     * @param line Quellzeile mit einer Schreibstelle
     * @return Zeile ohne Zuweisungsziel
     */
    private static String assignedValueSide(String line) {
        int eq = line.indexOf('=');
        if (eq < 0) {
            return line;
        }
        if (eq > 0 && COMPOUND_OPERATOR_CHARS.indexOf(line.charAt(eq - 1)) >= 0) {
            return line;
        }
        return line.substring(eq + 1);
    }
}
