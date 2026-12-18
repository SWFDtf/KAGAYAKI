package de.swfdtf.tools;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Durchsucht Text (Repository-Diffs, Ressourcen-Dateien) nach privaten Schlüsseln, Cloud- und Plattform-Tokens
 * sowie offensichtlich hartcodierten Zugangsdaten (#3238).
 *
 * <p>Aufruf: {@code SecretScanner [--stdin] [Datei ...]}. Der Prozess endet mit Exit-Code 1, sobald mindestens
 * ein Fund existiert, sonst mit 0. Die Klasse hat keine Abhängigkeiten und läuft auch als Single-File-Programm
 * ({@code java SecretScanner.java}), damit der Pre-Push-Hook keinen Gradle-Lauf benötigt.</p>
 */
public final class SecretScanner {

    /** Exit-Code, wenn mindestens ein Fund gemeldet wurde. */
    public static final int EXIT_FINDINGS = 1;

    /** Exit-Code, wenn kein Fund vorliegt. */
    public static final int EXIT_CLEAN = 0;

    private static final Pattern PRIVATE_KEY =
            Pattern.compile("-----BEGIN (?:[A-Z0-9]+ )*PRIVATE KEY(?: BLOCK)?-----");
    private static final Pattern AWS_ACCESS_KEY = Pattern.compile("\\bAKIA[0-9A-Z]{16}\\b");
    private static final Pattern GITHUB_TOKEN = Pattern.compile("\\bgh[pousr]_[A-Za-z0-9]{36,}\\b");
    private static final Pattern GENERIC_SECRET = Pattern.compile(
            "(?i)\\b(?:api[_-]?key|secret|token|password|passwd)\\s*[:=]\\s*[\"'][A-Za-z0-9/+_\\-]{16,}[\"']");

    /** Nur statische Einstiegspunkte. */
    private SecretScanner() {
    }

    /**
     * Ein einzelner Fund.
     *
     * @param source Quelle (Dateiname oder {@code stdin})
     * @param line    Zeilennummer, beginnend bei 1
     * @param rule    menschenlesbare Regel, die angeschlagen hat
     */
    public record Finding(String source, int line, String rule) {
    }

    /**
     * Sucht alle Funde in einem Text.
     *
     * @param source Quelle für die Ausgabe
     * @param text   zu durchsuchender Text
     * @return Funde in Zeilenreihenfolge, nie {@code null}
     */
    public static List<Finding> scan(String source, String text) {
        List<Finding> findings = new ArrayList<>();
        String[] lines = text.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            addIfMatches(findings, source, i + 1, line, PRIVATE_KEY, "privater Schlüssel (PEM)");
            addIfMatches(findings, source, i + 1, line, AWS_ACCESS_KEY, "AWS-Access-Key");
            addIfMatches(findings, source, i + 1, line, GITHUB_TOKEN, "GitHub-Token");
            addIfMatches(findings, source, i + 1, line, GENERIC_SECRET, "hartcodiertes Zugangsdatum");
        }
        return findings;
    }

    /**
     * Führt den Scan für Dateien oder stdin aus und schreibt Funde nach {@code out}.
     *
     * @param args  Kommandozeilenargumente: {@code --stdin} und/oder Dateipfade
     * @param stdin Eingabestrom für {@code --stdin}
     * @param out   Ausgabe für Funde
     * @return {@link #EXIT_FINDINGS} bei Funden, sonst {@link #EXIT_CLEAN}
     * @throws IOException wenn eine Datei nicht gelesen werden kann
     */
    public static int run(String[] args, InputStream stdin, PrintStream out) throws IOException {
        List<Finding> all = new ArrayList<>();
        for (String arg : args) {
            if ("--stdin".equals(arg)) {
                all.addAll(scan("stdin", new String(stdin.readAllBytes(), StandardCharsets.UTF_8)));
            } else {
                Path file = Path.of(arg);
                all.addAll(scan(arg, Files.readString(file, StandardCharsets.UTF_8)));
            }
        }
        for (Finding finding : all) {
            out.println(finding.source() + ":" + finding.line() + ": " + finding.rule());
        }
        return all.isEmpty() ? EXIT_CLEAN : EXIT_FINDINGS;
    }

    /**
     * Einstiegspunkt für Hook und CLI.
     *
     * @param args Argumente, siehe {@link #run(String[], InputStream, PrintStream)}
     * @throws IOException bei Lesefehlern
     */
    public static void main(String[] args) throws IOException {
        System.exit(run(args, System.in, System.out));
    }

    private static void addIfMatches(List<Finding> findings, String source, int line, String text,
                                     Pattern pattern, String rule) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            findings.add(new Finding(source, line, rule));
        }
    }
}
