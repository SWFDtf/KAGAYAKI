package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extrahiert und prüft Beispiele aus {@code ///}-Dokumentationskommentaren ({@code #1164}).
 *
 * <p>Format: Ein Block {@code ```vjava ... ```} innerhalb einer Folge von {@code ///}-Zeilen ist ein
 * vollständiges Modul mit {@code module <name>}-Kopfzeile und einer Funktion {@code example() -> …}.
 * Die optionale Zeile {@code /// expect: <text>} nach dem schließenden Fence legt die erwartete
 * Ausgabe fest, verglichen mit {@code String.valueOf(result)}. Fehler werden mit der Zeile des
 * öffnenden Fence gemeldet.</p>
 */
public final class VJavaDocExamples {

    private static final String DOC_PREFIX = "///";
    private static final String FENCE = "```";
    private static final String FENCE_OPEN = "```vjava";
    private static final Pattern MODULE_LINE =
            Pattern.compile("^\\s*module\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*$", Pattern.MULTILINE);
    private static final Pattern EXPECT_LINE = Pattern.compile("^expect:\\s?(.*)$");

    private VJavaDocExamples() {
    }

    /**
     * Beispiel aus einem Dokumentationskommentar.
     *
     * @param file       Quelldatei
     * @param line       Zeile des öffnenden Fence (1-basiert)
     * @param moduleName Modulname aus der {@code module}-Kopfzeile, {@code null} wenn fehlend
     * @param code       Modulquelltext des Beispiels
     * @param expected   erwartete Ausgabe, {@code null} wenn nur Übersetzung und Lauf geprüft werden
     */
    public record Example(String file, int line, String moduleName, String code, String expected) {
    }

    /**
     * Liest alle {@code ///}-Beispiele einer Quelldatei.
     *
     * @param file   Dateiname für Meldungen
     * @param source Quelltext
     * @return Beispiele in Dateireihenfolge
     */
    public static List<Example> extract(String file, String source) {
        List<Example> out = new ArrayList<>();
        List<Example> pending = new ArrayList<>();
        List<String> code = null;
        int fenceLine = 0;
        String[] lines = source.split("\n", -1);
        for (int idx = 0; idx < lines.length; idx++) {
            String doc = docText(lines[idx]);
            if (doc == null) {
                out.addAll(pending);
                pending.clear();
                continue;
            }
            String stripped = doc.strip();
            if (code != null) {
                if (FENCE.equals(stripped)) {
                    pending.add(new Example(file, fenceLine, moduleOf(code), String.join("\n", code), null));
                    code = null;
                } else {
                    code.add(doc);
                }
            } else if (stripped.startsWith(FENCE_OPEN)) {
                code = new ArrayList<>();
                fenceLine = idx + 1;
            } else {
                Matcher expect = EXPECT_LINE.matcher(stripped);
                if (expect.matches() && !pending.isEmpty()) {
                    Example last = pending.remove(pending.size() - 1);
                    pending.add(new Example(last.file(), last.line(), last.moduleName(), last.code(),
                            expect.group(1)));
                }
            }
        }
        out.addAll(pending);
        return List.copyOf(out);
    }

    /**
     * Übersetzt das Beispiel, führt {@code example()} aus und vergleicht das Ergebnis.
     *
     * @param example Beispiel
     * @return Fehlermeldung oder leer, wenn das Beispiel besteht
     */
    public static Optional<String> check(Example example) {
        if (example.moduleName() == null) {
            return Optional.of("fehlender module-Header im Beispiel");
        }
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(example.file(), example.code());
        if (checked.hasErrors()) {
            return Optional.of("Übersetzung fehlgeschlagen: " + checked.diagnostics());
        }
        try {
            Object value = VJavaCoreInterpreter.fromChecked(checked).call(example.moduleName(), "example");
            String actual = String.valueOf(value);
            if (example.expected() != null && !example.expected().equals(actual)) {
                return Optional.of("erwartet " + example.expected() + ", erhalten " + actual);
            }
            return Optional.empty();
        } catch (RuntimeException e) {
            return Optional.of("Laufzeitfehler: " + e);
        }
    }

    private static String docText(String line) {
        String trimmed = line.stripLeading();
        if (!trimmed.startsWith(DOC_PREFIX)) {
            return null;
        }
        String rest = trimmed.substring(DOC_PREFIX.length());
        return rest.startsWith(" ") ? rest.substring(1) : rest;
    }

    private static String moduleOf(List<String> code) {
        Matcher m = MODULE_LINE.matcher(String.join("\n", code));
        return m.find() ? m.group(1) : null;
    }
}
