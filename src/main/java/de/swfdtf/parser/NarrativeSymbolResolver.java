package de.swfdtf.parser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Compiler-Pass zur Auflösung narrativer Referenzen über modulare {@code .vjava}-Story-Pakete hinweg
 * ({@code #4227}).
 *
 * <p>Gesammelte Referenzen:</p>
 * <ul>
 *   <li>{@link RefKind#JUMP}/{@link RefKind#CALL}: {@code jump}, {@code call}, Menü-Sprungziele, Menü-Timeouts und
 *       Ereignis-Auslöser ({@code after}, {@code on_interact}, {@code on_collide}, {@code trigger_zone} …) gegen alle
 *       {@code label}s aller Pakete; dynamische Sprünge ({@code jump expression}) werden übersprungen.</li>
 *   <li>{@link RefKind#FLAG}: freie Bezeichner in Bedingungen ({@code if}/{@code elif}, {@code while},
 *       {@code match}, Menüoptions-Bedingungen) gegen {@code default}/{@code $}-Zuweisungen, lokale Variablen,
 *       {@code input}-Ziele, Charakter-IDs, Java-Block-Schlüssel ({@code .set*("name", …)}) und extern deklarierte
 *       Flags. Aufrufe, Feldzugriffe und eingebaute Namen ({@code persistent}, {@code True} …) zählen nicht.</li>
 *   <li>{@link RefKind#CODEX}/{@link RefKind#EVIDENCE}: URIs {@code codex://<id>} und {@code evidence://<id>} in
 *       Dialog- und Menütexten gegen extern deklarierte Einträge ({@link #declare(RefKind, String)}).</li>
 * </ul>
 *
 * <p>Jede nicht auflösbare Referenz erzeugt genau eine {@link Diagnostic} mit dem Code
 * {@link #NAR_ERR_UNRESOLVED_REF}, Datei und 1-basierter Zeile. Doppelte Label-Definitionen über Paketgrenzen
 * hinweg melden {@link #NAR_ERR_DUPLICATE_DEF}.</p>
 */
public final class NarrativeSymbolResolver {

    /** Fehlercode für unaufgelöste Ziel-IDs. */
    public static final String NAR_ERR_UNRESOLVED_REF = "NAR_ERR_UNRESOLVED_REF";
    /** Fehlercode für mehrfach definierte Labels. */
    public static final String NAR_ERR_DUPLICATE_DEF = "NAR_ERR_DUPLICATE_DEF";

    /** Art einer narrativen Referenz. */
    public enum RefKind {
        /** Sprung auf ein Label. */
        JUMP,
        /** Unterprogrammaufruf eines Labels. */
        CALL,
        /** Story-Flag bzw. -Variable. */
        FLAG,
        /** Codex-Eintrag ({@code codex://}). */
        CODEX,
        /** Beweisstück ({@code evidence://}). */
        EVIDENCE
    }

    /**
     * Gesammelte Referenz.
     *
     * @param kind       Art
     * @param target     Ziel-ID
     * @param sourceFile Quelldatei
     * @param line       1-basierte Zeile
     */
    public record Reference(RefKind kind, String target, String sourceFile, int line) {
    }

    /**
     * Diagnose des Resolvers.
     *
     * @param code       Fehlercode ({@link #NAR_ERR_UNRESOLVED_REF} oder {@link #NAR_ERR_DUPLICATE_DEF})
     * @param kind       Referenzart
     * @param target     betroffene ID
     * @param sourceFile Quelldatei
     * @param line       1-basierte Zeile
     * @param message    Meldung
     */
    public record Diagnostic(String code, RefKind kind, String target, String sourceFile, int line,
                             String message) {
        @Override
        public String toString() {
            return sourceFile + ":" + line + ": " + code + ": " + message;
        }
    }

    /**
     * Ergebnis eines Resolver-Laufs.
     *
     * @param references  alle Referenzen (Datei-/Zeilenordnung)
     * @param definitions definierte IDs je Art ({@code CALL} teilt die Label-Menge mit {@code JUMP})
     * @param diagnostics Diagnosen (Datei-/Zeilenordnung)
     */
    public record Result(List<Reference> references, Map<RefKind, Set<String>> definitions,
                         List<Diagnostic> diagnostics) {
        /** Kopiert die Komponenten. */
        public Result {
            references = List.copyOf(references);
            Map<RefKind, Set<String>> copy = new EnumMap<>(RefKind.class);
            definitions.forEach((k, v) -> copy.put(k, Collections.unmodifiableSet(new TreeSet<>(v))));
            definitions = Collections.unmodifiableMap(copy);
            diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Prüft, ob keine Diagnosen vorliegen.
         *
         * @return {@code true} ohne Diagnosen
         */
        public boolean isClean() {
            return diagnostics.isEmpty();
        }

        /**
         * Liefert nur die unaufgelösten Referenzen.
         *
         * @return Diagnosen mit {@link #NAR_ERR_UNRESOLVED_REF}
         */
        public List<Diagnostic> unresolved() {
            return diagnostics.stream().filter(d -> NAR_ERR_UNRESOLVED_REF.equals(d.code())).toList();
        }
    }

    private static final Pattern URI = Pattern.compile(
            "\\b(codex|evidence)://([\\p{L}\\p{N}_\\-]+(?:\\.[\\p{L}\\p{N}_\\-]+)*)");
    private static final Pattern JAVA_KEY = Pattern.compile(
            "\\.set[A-Za-z]*\\s*\\(\\s*\"([\\p{L}_][\\p{L}\\p{N}_]*)\"");
    private static final Set<String> BUILTINS = Set.of(
            "and", "or", "not", "in", "is", "if", "else", "true", "false", "True", "False", "None", "null",
            "persistent", "preferences", "state", "config", "renpy", "store", "engine", "scene", "len", "str",
            "int", "float", "bool", "min", "max", "abs", "round");

    private final List<VJavaAst.ScriptFileAst> scripts = new ArrayList<>();
    private final Map<RefKind, Set<String>> external = new EnumMap<>(RefKind.class);

    /** Erzeugt einen leeren Resolver. */
    public NarrativeSymbolResolver() {
        for (RefKind kind : RefKind.values()) {
            external.put(kind, new TreeSet<>());
        }
    }

    /**
     * Fügt eine geparste Skriptdatei hinzu.
     *
     * @param script Skript-AST
     * @return dieser Resolver
     */
    public NarrativeSymbolResolver addScript(VJavaAst.ScriptFileAst script) {
        scripts.add(Objects.requireNonNull(script, "script"));
        return this;
    }

    /**
     * Parst alle {@code .vjava}-Dateien eines Story-Pakets (Verzeichnis, ohne {@link ProjectScanner}-Ausnahmen).
     *
     * @param packageRoot Paketverzeichnis
     * @return dieser Resolver
     * @throws UncheckedIOException bei Lesefehlern
     */
    public NarrativeSymbolResolver addPackage(Path packageRoot) {
        try (Stream<Path> walk = Files.walk(packageRoot)) {
            List<Path> files = walk.filter(p -> p.toString().endsWith(".vjava") && Files.isRegularFile(p))
                    .filter(p -> {
                        for (Path part : packageRoot.relativize(p)) {
                            if (ProjectScanner.SKIPPED_DIRECTORIES.contains(part.toString())) {
                                return false;
                            }
                        }
                        return true;
                    })
                    .sorted(Comparator.comparing(p -> packageRoot.relativize(p).toString().replace('\\', '/')))
                    .toList();
            for (Path file : files) {
                addScript(VJavaParser.parse(file));
            }
            return this;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Deklariert eine extern definierte ID (z. B. Codex-Einträge aus {@code CodexGlossaryManager}).
     *
     * @param kind Art ({@code JUMP}/{@code CALL} deklarieren externe Labels)
     * @param id   ID
     * @return dieser Resolver
     */
    public NarrativeSymbolResolver declare(RefKind kind, String id) {
        external.get(Objects.requireNonNull(kind, "kind")).add(Objects.requireNonNull(id, "id"));
        return this;
    }

    /**
     * Führt den Auflösungs-Pass aus.
     *
     * @return Ergebnis mit Referenzen, Definitionen und Diagnosen
     */
    public Result resolve() {
        Map<RefKind, Set<String>> defs = new EnumMap<>(RefKind.class);
        for (RefKind kind : RefKind.values()) {
            defs.put(kind, new TreeSet<>(external.get(kind)));
        }
        List<Diagnostic> diagnostics = new ArrayList<>();
        Map<String, VJavaAst.LabelNode> labelOrigin = new HashMap<>();
        Set<String> labels = defs.get(RefKind.JUMP);
        labels.addAll(external.get(RefKind.CALL));
        for (VJavaAst.ScriptFileAst script : scripts) {
            for (VJavaAst.LabelNode label : script.labels()) {
                VJavaAst.LabelNode first = labelOrigin.putIfAbsent(label.name(), label);
                if (first != null) {
                    diagnostics.add(new Diagnostic(NAR_ERR_DUPLICATE_DEF, RefKind.JUMP, label.name(),
                            label.sourceFile(), label.lineNumber(), "label '" + label.name()
                            + "' bereits definiert in " + first.sourceFile() + ":" + first.lineNumber()));
                }
                labels.add(label.name());
            }
            Set<String> flags = defs.get(RefKind.FLAG);
            for (VJavaAst.SetVarStatement def : script.defaultVariables()) {
                flags.add(rootName(def.varName()));
            }
            for (VJavaAst.CharacterDef ch : script.characters()) {
                flags.add(ch.id());
            }
            for (VJavaAst.JavaBlockNode block : script.topLevelJavaBlocks()) {
                collectJavaKeys(block.code(), flags);
            }
        }
        defs.put(RefKind.CALL, labels);

        List<Reference> refs = new ArrayList<>();
        for (VJavaAst.ScriptFileAst script : scripts) {
            for (VJavaAst.LabelNode label : script.labels()) {
                collect(label.statements(), refs, defs.get(RefKind.FLAG));
            }
        }
        refs.sort(Comparator.comparing((Reference r) -> String.valueOf(r.sourceFile()))
                .thenComparingInt(Reference::line));
        Set<String> reported = new LinkedHashSet<>();
        for (Reference ref : refs) {
            if (!defs.get(ref.kind()).contains(ref.target())
                    && reported.add(ref.kind() + "|" + ref.target() + "|" + ref.sourceFile() + "|" + ref.line())) {
                diagnostics.add(new Diagnostic(NAR_ERR_UNRESOLVED_REF, ref.kind(), ref.target(), ref.sourceFile(),
                        ref.line(), "unaufgelöste " + ref.kind().name().toLowerCase(Locale.ROOT)
                        + "-Referenz '" + ref.target() + "'"));
            }
        }
        diagnostics.sort(Comparator.comparing((Diagnostic d) -> String.valueOf(d.sourceFile()))
                .thenComparingInt(Diagnostic::line));
        return new Result(refs, defs, diagnostics);
    }

    private void collect(List<VJavaAst.Statement> statements, List<Reference> refs, Set<String> flagDefs) {
        for (VJavaAst.Statement st : statements) {
            String file = st.sourceFile();
            int line = st.lineNumber();
            switch (st) {
                case VJavaAst.JumpStatement j -> {
                    if (!j.isExpression()) {
                        refs.add(new Reference(RefKind.JUMP, j.targetLabel(), file, line));
                    }
                }
                case VJavaAst.CallStatement c -> refs.add(new Reference(RefKind.CALL, c.targetLabel(), file, line));
                case VJavaAst.SayStatement s -> uris(s.text(), file, line, refs);
                case VJavaAst.SetVarStatement s -> flagDefs.add(rootName(s.varName()));
                case VJavaAst.LocalVarStatement s -> flagDefs.add(rootName(s.varName()));
                case VJavaAst.InputStatement s -> flagDefs.add(rootName(s.targetVar()));
                case VJavaAst.JavaBlockStatement s -> collectJavaKeys(s.block().code(), flagDefs);
                case VJavaAst.MenuStatement m -> {
                    if (m.timeoutJumpLabel() != null) {
                        refs.add(new Reference(RefKind.JUMP, m.timeoutJumpLabel(), file, line));
                    }
                    for (VJavaAst.MenuChoice c : m.choices()) {
                        uris(c.text(), c.sourceFile(), c.lineNumber(), refs);
                        flags(c.conditionExpr(), c.sourceFile(), c.lineNumber(), refs);
                        if (c.inlineJumpTarget() != null) {
                            refs.add(new Reference(RefKind.JUMP, c.inlineJumpTarget(), c.sourceFile(),
                                    c.lineNumber()));
                        }
                        collect(c.body(), refs, flagDefs);
                    }
                }
                case VJavaAst.IfStatement f -> {
                    for (VJavaAst.IfBranch b : f.branches()) {
                        flags(b.conditionExpr(), file, line, refs);
                        collect(b.body(), refs, flagDefs);
                    }
                }
                case VJavaAst.MatchStatement m -> {
                    flags(m.subjectExpr(), file, line, refs);
                    for (VJavaAst.MatchCase c : m.cases()) {
                        collect(c.body(), refs, flagDefs);
                    }
                    if (m.defaultBody() != null) {
                        collect(m.defaultBody(), refs, flagDefs);
                    }
                }
                case VJavaAst.WhileStatement w -> {
                    flags(w.conditionExpr(), file, line, refs);
                    collect(w.body(), refs, flagDefs);
                }
                case VJavaAst.RepeatStatement r -> collect(r.body(), refs, flagDefs);
                case VJavaAst.ParallelStatement p -> collect(p.statements(), refs, flagDefs);
                case VJavaAst.RandomStatement r -> {
                    for (VJavaAst.RandomBranch b : r.branches()) {
                        collect(b.body(), refs, flagDefs);
                    }
                }
                default -> {
                    String target = eventTarget(st);
                    if (target != null) {
                        refs.add(new Reference(RefKind.JUMP, target, file, line));
                    }
                }
            }
        }
    }

    private static String eventTarget(VJavaAst.Statement st) {
        return switch (st) {
            case VJavaAst.AfterTimerStatement s -> s.targetLabel();
            case VJavaAst.OnInteractStatement s -> s.targetLabel();
            case VJavaAst.OnCollideStatement s -> s.targetLabel();
            case VJavaAst.OnOverlapStatement s -> s.targetLabel();
            case VJavaAst.TriggerZoneStatement s -> s.targetLabel();
            case VJavaAst.OnTweenEndStatement s -> s.targetLabel();
            case VJavaAst.OnEventStatement s -> s.targetLabel();
            case VJavaAst.SpawnCutsceneStatement s -> s.targetLabel();
            default -> null;
        };
    }

    private static void uris(String text, String file, int line, List<Reference> refs) {
        if (text == null) {
            return;
        }
        Matcher m = URI.matcher(text);
        while (m.find()) {
            RefKind kind = "codex".equals(m.group(1)) ? RefKind.CODEX : RefKind.EVIDENCE;
            refs.add(new Reference(kind, m.group(2), file, line));
        }
    }

    /** Sammelt freie Bezeichner eines Bedingungsausdrucks (ohne Strings, Aufrufe, Feldzugriffe, Builtins). */
    private static void flags(String expr, String file, int line, List<Reference> refs) {
        if (expr == null) {
            return;
        }
        int i = 0;
        int n = expr.length();
        while (i < n) {
            char c = expr.charAt(i);
            if (c == '"' || c == '\'') {
                i++;
                while (i < n && expr.charAt(i) != c) {
                    i += expr.charAt(i) == '\\' ? 2 : 1;
                }
                i++;
            } else if (Character.isDigit(c)) {
                while (i < n && (Character.isLetterOrDigit(expr.charAt(i)) || expr.charAt(i) == '.')) {
                    i++;
                }
            } else if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < n && (Character.isLetterOrDigit(expr.charAt(i)) || expr.charAt(i) == '_')) {
                    i++;
                }
                String word = expr.substring(start, i);
                int prev = start - 1;
                while (prev >= 0 && expr.charAt(prev) == ' ') {
                    prev--;
                }
                int next = i;
                while (next < n && expr.charAt(next) == ' ') {
                    next++;
                }
                boolean member = prev >= 0 && expr.charAt(prev) == '.';
                boolean call = next < n && expr.charAt(next) == '(';
                if (!member && !call && !BUILTINS.contains(word)) {
                    refs.add(new Reference(RefKind.FLAG, word, file, line));
                }
            } else {
                i++;
            }
        }
    }

    private static void collectJavaKeys(String code, Set<String> flagDefs) {
        if (code == null) {
            return;
        }
        Matcher m = JAVA_KEY.matcher(code);
        while (m.find()) {
            flagDefs.add(m.group(1));
        }
    }

    private static String rootName(String varName) {
        String trimmed = varName.trim();
        int cut = trimmed.length();
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c == '.' || c == '[' || c == ' ') {
                cut = i;
                break;
            }
        }
        return trimmed.substring(0, cut);
    }
}
