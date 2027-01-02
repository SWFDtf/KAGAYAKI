package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Automatische Lint-Fixes für {@code vjlint --fix} ({@code #5312}): wendet sichere, idempotente Korrekturen
 * projektweit über alle {@code .vjava}-Dateien auf Basis von {@link VJavaLintEngine} an.
 *
 * <p>Behebt sicher und deterministisch:</p>
 * <ul>
 *   <li>unbekannte Sprecher ({@code UNDEFINED_SPEAKER} / {@code VJ0037}) durch {@code Character}-Definitionen,</li>
 *   <li>fehlende Sprung-, Aufruf-, Menü-, Kollisions-, Timer-, Trigger-, Event-, Interaktions-, Overlap-,
 *   Cutscene-, Timeout-, Tween-End- und Einstiegs-Labels ({@code MISSING_*_TARGET}, {@code MISSING_ENTRY_LABEL})
 *   durch Stub-Labels mit {@code return},</li>
 *   <li>negative Fade-Dauern ({@code NEGATIVE_FADE_DURATION} / {@code VJ0031}) durch Klemmen auf {@code 0.0}.</li>
 * </ul>
 */
public final class LintAutofixer {

    /** Interne Lint-Codes, für die eine sichere automatische Korrektur existiert. */
    public static final Set<String> AUTO_FIXABLE_LINT_CODES = Set.of(
            "UNDEFINED_SPEAKER",
            "MISSING_ENTRY_LABEL",
            "MISSING_JUMP_TARGET",
            "MISSING_CALL_TARGET",
            "MISSING_MENU_TARGET",
            "MISSING_COLLIDE_TARGET",
            "MISSING_TIMEOUT_TARGET",
            "MISSING_TIMER_TARGET",
            "MISSING_TRIGGER_TARGET",
            "MISSING_INTERACT_TARGET",
            "MISSING_OVERLAP_TARGET",
            "MISSING_EVENT_TARGET",
            "MISSING_CUTSCENE_TARGET",
            "MISSING_TWEEN_END_TARGET",
            "NEGATIVE_FADE_DURATION"
    );

    /** Katalog-Codes ({@code VJxxxx}), die zu {@link #AUTO_FIXABLE_LINT_CODES} gehören. */
    public static final Set<String> AUTO_FIXABLE_CODES = buildCatalogCodes();

    private static final String USAGE = "Verwendung: vjlint [--fix] <projektverzeichnis>";
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_.]*");
    private static final Pattern QUOTED_NAME = Pattern.compile("'([^']+)'");
    private static final Pattern NEGATIVE_FADE = Pattern.compile(
            "\\b(fadein|fadeout)\\s+-[0-9]+(?:\\.[0-9]+)?", Pattern.CASE_INSENSITIVE);

    /**
     * Ergebnis eines {@code vjlint --fix}-Laufs.
     *
     * @param appliedFixes         Anzahl angewandter Korrekturen
     * @param modifiedFiles        relative Pfade aller geänderten Dateien
     * @param descriptions         lesbare Beschreibungen je Korrektur
     * @param remainingDiagnostics alle verbleibenden Diagnosen nach dem Korrekturlauf
     * @param remainingAutoFixable verbleibende automatisch behebbare Diagnosen (nach Erfolg leer)
     */
    public record FixResult(
            int appliedFixes,
            List<String> modifiedFiles,
            List<String> descriptions,
            List<VJavaDiagnostic> remainingDiagnostics,
            List<VJavaDiagnostic> remainingAutoFixable
    ) {
        /**
         * Kopiert die Listen unveränderlich.
         *
         * @param appliedFixes         Anzahl angewandter Korrekturen
         * @param modifiedFiles        geänderte Dateien
         * @param descriptions         Beschreibungen
         * @param remainingDiagnostics verbleibende Diagnosen
         * @param remainingAutoFixable verbleibende automatisch behebbare Diagnosen
         */
        public FixResult {
            modifiedFiles = List.copyOf(modifiedFiles);
            descriptions = List.copyOf(descriptions);
            remainingDiagnostics = List.copyOf(remainingDiagnostics);
            remainingAutoFixable = List.copyOf(remainingAutoFixable);
        }
    }

    private LintAutofixer() {
    }

    /**
     * Prüft, ob eine Diagnose aus {@link VJavaLintEngine} automatisch sicher behebbar ist.
     *
     * @param diagnostic Diagnose
     * @return {@code true}, wenn ein sicherer Auto-Fix existiert
     */
    public static boolean isAutoFixable(VJavaDiagnostic diagnostic) {
        Objects.requireNonNull(diagnostic, "diagnostic must not be null");
        return AUTO_FIXABLE_CODES.contains(diagnostic.code())
                || AUTO_FIXABLE_LINT_CODES.contains(diagnostic.code());
    }

    /**
     * Wendet alle sicheren Korrekturen projektweit an und lintet danach erneut.
     *
     * @param projectRoot Projektwurzelverzeichnis
     * @return Ergebnis mit angewandten Korrekturen und verbleibenden Diagnosen
     * @throws IOException wenn das Verzeichnis fehlt oder Dateien nicht gelesen/geschrieben werden können
     */
    public static FixResult fixProject(Path projectRoot) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot must not be null");
        Path root = projectRoot.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            throw new IOException("Projektverzeichnis existiert nicht: " + root);
        }

        List<VJavaDiagnostic> initial = VJavaLintEngine.run(root);
        List<VJavaDiagnostic> fixable = initial.stream().filter(LintAutofixer::isAutoFixable).toList();
        if (fixable.isEmpty()) {
            return new FixResult(0, List.of(), List.of(), initial, List.of());
        }

        VJavaAst.ProjectAst project = ProjectScanner.scan(root);
        Path mainScript = resolveMainScript(root, project);
        if (mainScript == null) {
            return new FixResult(0, List.of(), List.of(), initial, fixable);
        }

        Set<String> speakersToAdd = new LinkedHashSet<>();
        Map<Path, Set<String>> labelsPerFile = new LinkedHashMap<>();
        Map<Path, Set<Integer>> negativeFadeLines = new LinkedHashMap<>();
        Set<String> allPlannedLabels = new LinkedHashSet<>(project.labels().keySet());

        for (VJavaDiagnostic d : fixable) {
            String lintCode = toLintCode(d.code());
            Path sourceFile = resolveSourceFile(root, d.file(), mainScript);
            switch (lintCode) {
                case "UNDEFINED_SPEAKER" -> {
                    extractQuotedIdentifier(d.message()).ifPresent(speaker -> {
                        if (!project.characters().containsKey(speaker)) {
                            speakersToAdd.add(speaker);
                        }
                    });
                }
                case "MISSING_ENTRY_LABEL" -> {
                    String entry = project.descriptor() != null && project.descriptor().getEntryLabel() != null
                            && !project.descriptor().getEntryLabel().isBlank()
                            ? project.descriptor().getEntryLabel().trim() : "start";
                    if (allPlannedLabels.add(entry)) {
                        labelsPerFile.computeIfAbsent(mainScript, k -> new LinkedHashSet<>()).add(entry);
                    }
                }
                case "NEGATIVE_FADE_DURATION" -> {
                    if (d.span().startLine() >= 1 && Files.isRegularFile(sourceFile)) {
                        negativeFadeLines.computeIfAbsent(sourceFile, k -> new TreeSet<>())
                                .add(d.span().startLine());
                    }
                }
                default -> {
                    if (lintCode.startsWith("MISSING_") && lintCode.endsWith("_TARGET")) {
                        extractQuotedIdentifier(d.message()).ifPresent(label -> {
                            if (allPlannedLabels.add(label)) {
                                labelsPerFile.computeIfAbsent(sourceFile, k -> new LinkedHashSet<>()).add(label);
                            }
                        });
                    }
                }
            }
        }

        List<String> descriptions = new ArrayList<>();
        Set<String> modified = new TreeSet<>();

        for (Map.Entry<Path, Set<Integer>> entry : negativeFadeLines.entrySet()) {
            Path file = entry.getKey();
            String original = Files.readString(file, StandardCharsets.UTF_8);
            String[] lines = original.split("\n", -1);
            boolean changed = false;
            String rel = relative(root, file);
            for (int lineNo : entry.getValue()) {
                int idx = lineNo - 1;
                if (idx >= 0 && idx < lines.length) {
                    String replaced = NEGATIVE_FADE.matcher(lines[idx]).replaceAll("$1 0.0");
                    if (!replaced.equals(lines[idx])) {
                        lines[idx] = replaced;
                        changed = true;
                        descriptions.add("Negative Fade-Dauer in " + rel + ":" + lineNo + " auf 0.0 gesetzt");
                    }
                }
            }
            if (changed) {
                writeAtomically(file, String.join("\n", lines));
                modified.add(rel);
            }
        }

        if (!speakersToAdd.isEmpty()) {
            String existing = Files.readString(mainScript, StandardCharsets.UTF_8);
            StringBuilder header = new StringBuilder();
            String rel = relative(root, mainScript);
            for (String speaker : speakersToAdd) {
                header.append("define ").append(speaker).append(" = Character(\"")
                        .append(capitalize(speaker)).append("\")\n");
                descriptions.add("Charakter '" + speaker + "' in " + rel + " ergänzt");
            }
            String updated = existing.isEmpty() ? header.toString() : header + "\n" + existing;
            writeAtomically(mainScript, updated);
            modified.add(rel);
        }

        for (Map.Entry<Path, Set<String>> entry : labelsPerFile.entrySet()) {
            Path file = entry.getKey();
            String existing = Files.readString(file, StandardCharsets.UTF_8);
            StringBuilder additions = new StringBuilder();
            String rel = relative(root, file);
            for (String label : entry.getValue()) {
                if (additions.length() > 0) {
                    additions.append('\n');
                }
                additions.append("label ").append(label).append(":\n");
                additions.append("    return\n");
                descriptions.add("Stub-Label '" + label + "' in " + rel + " ergänzt");
            }
            String base = stripTrailingLineBreaks(existing);
            String updated = base.isEmpty() ? additions.toString() : base + "\n\n" + additions;
            writeAtomically(file, updated);
            modified.add(rel);
        }

        List<VJavaDiagnostic> after = VJavaLintEngine.run(root);
        List<VJavaDiagnostic> remainingFixable = after.stream().filter(LintAutofixer::isAutoFixable).toList();
        return new FixResult(descriptions.size(), new ArrayList<>(modified), descriptions, after, remainingFixable);
    }

    /**
     * Kommandozeileneinstieg für {@code vjlint [--fix] <projektverzeichnis>}.
     *
     * @param args Argumente
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return Exit-Code: {@code 0} fehlerfrei, {@code 1} bei verbleibenden Fehlern, {@code 2} bei Aufruffehlern
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        if (args == null || args.length == 0) {
            err.println(USAGE);
            return 2;
        }
        if ("--explain".equals(args[0]) || "--list".equals(args[0])) {
            return DiagnosticCatalog.runCli(args, out, err);
        }
        boolean fix = false;
        Path projectDir = null;
        for (String arg : args) {
            if ("--fix".equals(arg)) {
                fix = true;
            } else if (arg.startsWith("-")) {
                err.println("Unbekannte Option: " + arg);
                err.println(USAGE);
                return 2;
            } else if (projectDir == null) {
                projectDir = Path.of(arg);
            } else {
                err.println(USAGE);
                return 2;
            }
        }
        if (projectDir == null) {
            err.println(USAGE);
            return 2;
        }
        Path root = projectDir.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            err.println("Projektverzeichnis existiert nicht: " + root);
            return 2;
        }
        try {
            if (fix) {
                FixResult result = fixProject(root);
                out.println("vjlint --fix: " + result.appliedFixes() + " Korrektur(en) in "
                        + result.modifiedFiles().size() + " Datei(en).");
                for (String desc : result.descriptions()) {
                    out.println("  - " + desc);
                }
                return reportDiagnostics(root, result.remainingDiagnostics(), out, err);
            }
            List<VJavaDiagnostic> diagnostics = VJavaLintEngine.run(root);
            return reportDiagnostics(root, diagnostics, out, err);
        } catch (IOException ex) {
            err.println("vjlint fehlgeschlagen: " + ex.getMessage());
            return 2;
        }
    }

    /**
     * Hauptmethode für den direkten Aufruf als {@code vjlint}-CLI.
     *
     * @param args Kommandozeilenargumente
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    private static int reportDiagnostics(Path root, List<VJavaDiagnostic> diagnostics, PrintStream out,
                                         PrintStream err) {
        long errors = diagnostics.stream().filter(d -> d.severity() == VJavaLinter.Severity.ERROR).count();
        long warnings = diagnostics.stream().filter(d -> d.severity() == VJavaLinter.Severity.WARNING).count();
        for (VJavaDiagnostic d : diagnostics) {
            Path file = root.resolve(d.file());
            List<String> lines = List.of();
            if (Files.isRegularFile(file)) {
                try {
                    lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                } catch (IOException ignored) {
                    // Quelle optional für die Diagnoseausgabe.
                }
            }
            PrintStream target = d.severity() == VJavaLinter.Severity.ERROR ? err : out;
            target.print(DiagnosticRenderer.render(d, lines, false));
        }
        out.println("vjlint: " + errors + " Fehler, " + warnings + " Warnung(en).");
        return errors > 0 ? 1 : 0;
    }

    private static Set<String> buildCatalogCodes() {
        Set<String> codes = new TreeSet<>();
        for (String lintCode : AUTO_FIXABLE_LINT_CODES) {
            DiagnosticCatalog.byLintCode(lintCode).ifPresent(e -> codes.add(e.code()));
        }
        return Set.copyOf(codes);
    }

    private static String toLintCode(String code) {
        return DiagnosticCatalog.byCode(code).map(DiagnosticCatalog.Entry::lintCode).orElse(code);
    }

    private static Optional<String> extractQuotedIdentifier(String message) {
        Matcher m = QUOTED_NAME.matcher(message);
        if (m.find()) {
            String candidate = m.group(1).trim();
            if (IDENTIFIER.matcher(candidate).matches()) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    private static Path resolveMainScript(Path root, VJavaAst.ProjectAst project) {
        ProjectDescriptor desc = project.descriptor();
        if (desc != null && desc.getEntryLabel() != null) {
            VJavaAst.LabelNode entry = project.labels().get(desc.getEntryLabel());
            if (entry != null && entry.sourceFile() != null && !entry.sourceFile().isBlank()) {
                Path candidate = root.resolve(entry.sourceFile()).normalize();
                if (Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
        }
        Path main = root.resolve("main.vjava");
        if (Files.isRegularFile(main)) {
            return main;
        }
        return project.scriptFiles().isEmpty() ? null : project.scriptFiles().get(0);
    }

    private static Path resolveSourceFile(Path root, String relativeFile, Path fallback) {
        if (relativeFile != null && !relativeFile.isBlank() && relativeFile.endsWith(".vjava")) {
            Path candidate = root.resolve(relativeFile).normalize();
            if (candidate.startsWith(root) && Files.isRegularFile(candidate)) {
                return candidate;
            }
        }
        return fallback;
    }

    private static String relative(Path root, Path file) {
        return root.relativize(file.toAbsolutePath().normalize()).toString().replace('\\', '/');
    }

    private static String capitalize(String id) {
        if (id.isEmpty()) {
            return "Character";
        }
        return Character.toUpperCase(id.charAt(0)) + id.substring(1).toLowerCase(Locale.ROOT);
    }

    private static String stripTrailingLineBreaks(String text) {
        int end = text.length();
        while (end > 0 && (text.charAt(end - 1) == '\n' || text.charAt(end - 1) == '\r')) {
            end--;
        }
        return text.substring(0, end);
    }

    private static void writeAtomically(Path target, String content) throws IOException {
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = Files.createTempFile(parent != null ? parent : Path.of("."), ".vjlint-fix-", ".tmp");
        try {
            Files.writeString(tmp, content, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
