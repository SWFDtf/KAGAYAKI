package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Portabilitäts-Linter ({@code #5508}) und verbotene-API-Gate ({@code #5509}).
 *
 * <p>Scannt Java-Quelltext (Projektcode und Plugins) auf APIs, die auf einem Zielsystem nicht verfügbar
 * sind: {@code java.awt}, {@code javax.imageio}, {@code java.io.File}, dynamisches Klassenladen und
 * hartcodierte Windows-Pfadtrenner in String-Literalen. Kommentare und Literale werden vor dem Regelabgleich
 * ausgeblendet, damit Treffer in Kommentaren nicht gemeldet werden; Pfadtrenner werden nur in Literalen
 * geprüft.</p>
 *
 * <p>Der Scanner arbeitet rein textuell und ist daher eine Heuristik: vollständige Typprüfung findet der
 * Compiler des jeweiligen Ziels.</p>
 */
public final class PortabilityLinter {

    /** Zielplattform, für die ein Finding gilt. */
    public enum Target {
        /** Browser (WebAssembly / WebGL2). */
        WEB,
        /** iOS (AOT, kein Dynamic Class Loading). */
        IOS,
        /** Android. */
        ANDROID
    }

    /**
     * Ein einzelner Verstoß.
     *
     * @param file   Pfad relativ zur Wurzel, mit {@code /} als Trenner
     * @param line   1-basierte Zeilennummer
     * @param api    Name der verbotenen API oder des Musters
     * @param reason Begründung für Ziel-Inkompatibilität
     * @param target betroffenes Ziel
     */
    public record Finding(String file, int line, String api, String reason, Target target) {
    }

    private static final String BACKSLASH_PAIR = "\\\\";
    private static final Set<Target> ALL_TARGETS = Set.of(Target.values());
    private static final Set<Target> WEB_AND_IOS = Set.of(Target.WEB, Target.IOS);
    private static final Pattern PATH_LITERAL = Pattern.compile(
            "[A-Za-z]:" + Pattern.quote(BACKSLASH_PAIR)
                    + "|" + Pattern.quote(BACKSLASH_PAIR) + "[A-Za-z0-9_.-]+"
                    + Pattern.quote(BACKSLASH_PAIR) + "[A-Za-z0-9_.-]+");
    private static final List<Rule> RULES = List.of(
            new Rule(Pattern.compile("\\bjava\\s*\\.\\s*awt\\b"), "java.awt",
                    "Desktop-AWT ist auf diesem Ziel nicht verfügbar", ALL_TARGETS),
            new Rule(Pattern.compile("\\bjavax\\s*\\.\\s*imageio\\b"), "javax.imageio",
                    "ImageIO ist auf diesem Ziel nicht verfügbar; STB-Bilder verwenden", ALL_TARGETS),
            new Rule(Pattern.compile("\\bjava\\s*\\.\\s*io\\s*\\.\\s*File\\b"), "java.io.File",
                    "Direkter Dateisystemzugriff; das virtuelle Dateisystem (VFS) verwenden", WEB_AND_IOS),
            new Rule(Pattern.compile("\\bClass\\s*\\.\\s*forName\\s*\\("), "Class.forName",
                    "Dynamisches Klassenladen ist im Browser und bei AOT nicht verfügbar", WEB_AND_IOS),
            new Rule(Pattern.compile("\\.\\s*loadClass\\s*\\("), "loadClass",
                    "Dynamisches Klassenladen ist im Browser und bei AOT nicht verfügbar", WEB_AND_IOS),
            new Rule(Pattern.compile("\\bURLClassLoader\\b"), "URLClassLoader",
                    "Dynamisches Klassenladen ist im Browser und bei AOT nicht verfügbar", WEB_AND_IOS));

    private PortabilityLinter() {
    }

    /**
     * Scannt einen einzelnen Quelltext für ein Ziel.
     *
     * @param fileName Anzeigename der Datei (für die Findings)
     * @param source   vollständiger Quelltext
     * @param target   Zielplattform
     * @return Verstöße in Zeilenreihenfolge, leer wenn portabel
     */
    public static List<Finding> scanSource(String fileName, String source, Target target) {
        ScannedSource scanned = ScannedSource.of(source);
        List<Finding> findings = new ArrayList<>();
        for (Rule rule : RULES) {
            if (!rule.targets().contains(target)) {
                continue;
            }
            Matcher matcher = rule.pattern().matcher(scanned.code());
            while (matcher.find()) {
                findings.add(new Finding(fileName, lineOf(scanned.code(), matcher.start()),
                        rule.api(), rule.reason(), target));
            }
        }
        for (ScannedSource.Literal literal : scanned.literals()) {
            if (PATH_LITERAL.matcher(literal.raw()).find()) {
                findings.add(new Finding(fileName, literal.line(), "Windows-Pfadtrenner",
                        "Hartcodierter Pfadtrenner in einem Literal; Path-API oder '/' verwenden", target));
            }
        }
        findings.sort(Comparator.comparingInt(Finding::line));
        return findings;
    }

    /**
     * Scannt alle {@code .java}-Dateien unterhalb einer Wurzel für ein Ziel.
     *
     * <p>Versteckte Verzeichnisse und {@code build}-Ordner werden übersprungen.</p>
     *
     * @param root   Projekt- oder Plugin-Wurzel
     * @param target Zielplattform
     * @return alle Verstöße, sortiert nach Datei und Zeile
     * @throws IOException wenn die Wurzel nicht gelesen werden kann
     */
    public static List<Finding> scanTree(Path root, Target target) throws IOException {
        Path base = root.toAbsolutePath().normalize();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(base)) {
            files = walk.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".java"))
                    .filter(p -> !isInSkippedDirectory(base.relativize(p)))
                    .sorted()
                    .toList();
        }
        List<Finding> all = new ArrayList<>();
        for (Path file : files) {
            String relative = base.relativize(file).toString().replace('\\', '/');
            all.addAll(scanSource(relative, Files.readString(file, StandardCharsets.UTF_8), target));
        }
        return all;
    }

    /**
     * Bricht ab, sobald der Baum für das Ziel nicht portabel ist ({@code #5509}).
     *
     * @param root   Projekt- oder Plugin-Wurzel
     * @param target Zielplattform
     * @throws IOException           wenn die Wurzel nicht gelesen werden kann
     * @throws IllegalStateException mit allen Fundstellen als Zeilen {@code datei:zeile api — Grund}
     */
    public static void requireCompatible(Path root, Target target) throws IOException {
        List<Finding> findings = scanTree(root, target);
        if (findings.isEmpty()) {
            return;
        }
        StringBuilder message = new StringBuilder("Build für Ziel ")
                .append(target).append(" abgebrochen, verbotene APIs gefunden:");
        for (Finding finding : findings) {
            message.append('\n').append(finding.file()).append(':').append(finding.line())
                    .append(' ').append(finding.api()).append(" — ").append(finding.reason());
        }
        throw new IllegalStateException(message.toString());
    }

    private static boolean isInSkippedDirectory(Path relative) {
        for (int i = 0; i < relative.getNameCount() - 1; i++) {
            String segment = relative.getName(i).toString();
            if (segment.startsWith(".") || "build".equals(segment)) {
                return true;
            }
        }
        return false;
    }

    private static int lineOf(String text, int offset) {
        int line = 1;
        for (int i = 0; i < offset; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private record Rule(Pattern pattern, String api, String reason, Set<Target> targets) {
    }

    /**
     * Quelltext mit ausgeblendeten Kommentaren und Literalen plus den gesammelten Literalen.
     *
     * @param code     Quelltext gleicher Länge; Kommentare und Literale sind durch Leerzeichen ersetzt
     * @param literals gesammelte String-Literale mit Rohinhalt und Zeile
     */
    private record ScannedSource(String code, List<Literal> literals) {

        /** Ein String-Literal mit Rohinhalt (ohne Anführungszeichen) und Startzeile. */
        private record Literal(String raw, int line) {
        }

        private static ScannedSource of(String source) {
            char[] out = source.toCharArray();
            List<Literal> literals = new ArrayList<>();
            int i = 0;
            int n = source.length();
            while (i < n) {
                char c = source.charAt(i);
                if (c == '/' && i + 1 < n && source.charAt(i + 1) == '/') {
                    int end = indexOrEnd(source, '\n', i);
                    blank(out, i, end);
                    i = end;
                } else if (c == '/' && i + 1 < n && source.charAt(i + 1) == '*') {
                    int close = source.indexOf("*/", i + 2);
                    int end = close < 0 ? n : close + 2;
                    blank(out, i, end);
                    i = end;
                } else if (source.startsWith("\"\"\"", i)) {
                    int end = findClosing(source, i + 3, "\"\"\"");
                    literals.add(new Literal(source.substring(i + 3, Math.max(i + 3, end - 3)),
                            lineOf(source, i)));
                    blank(out, i, end);
                    i = end;
                } else if (c == '"' || c == '\'') {
                    int end = findClosing(source, i + 1, String.valueOf(c));
                    if (c == '"') {
                        literals.add(new Literal(source.substring(i + 1, Math.max(i + 1, end - 1)),
                                lineOf(source, i)));
                    }
                    blank(out, i, end);
                    i = end;
                } else {
                    i++;
                }
            }
            return new ScannedSource(new String(out), List.copyOf(literals));
        }

        private static int indexOrEnd(String text, char ch, int from) {
            int index = text.indexOf(ch, from);
            return index < 0 ? text.length() : index;
        }

        /**
         * Findet das Ende eines Literals ab {@code from}; Escapes werden übersprungen, Zeilenende beendet
         * einfache Literale.
         */
        private static int findClosing(String text, int from, String delimiter) {
            int i = from;
            while (i < text.length()) {
                char c = text.charAt(i);
                if (c == '\\') {
                    i += 2;
                    continue;
                }
                if (text.startsWith(delimiter, i)) {
                    return i + delimiter.length();
                }
                if (delimiter.length() == 1 && c == '\n') {
                    return i;
                }
                i++;
            }
            return text.length();
        }

        private static void blank(char[] out, int from, int to) {
            for (int k = from; k < to && k < out.length; k++) {
                if (out[k] != '\n') {
                    out[k] = ' ';
                }
            }
        }

        private static int lineOf(String text, int offset) {
            return PortabilityLinter.lineOf(text, offset);
        }
    }
}
