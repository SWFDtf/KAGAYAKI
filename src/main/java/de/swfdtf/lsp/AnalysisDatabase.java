package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaCoreAst;
import de.swfdtf.parser.VJavaCoreParser;
import de.swfdtf.parser.VJavaCstNodes;
import de.swfdtf.parser.VJavaCstParser;
import de.swfdtf.parser.VJavaDiagnostic;
import de.swfdtf.parser.VJavaModuleSystem;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.parser.VJavaSyntaxTree;
import de.swfdtf.parser.VJavaTypeChecker;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Abfragebasierte, Salsa-artige Analyse-Datenbank für vJava-Dateien ({@code #5225}).
 *
 * <p><b>Modell:</b> Eingaben sind die Dateitexte (plus die Dateimenge); jede Eingabe trägt die Revision ihrer
 * letzten Änderung. Abgeleitete Abfragen ({@link QueryKind}) werden memoisiert und zeichnen beim Ausführen
 * automatisch auf, welche Abfragen/Eingaben sie gelesen haben. Eine Änderung erhöht nur die globale Revision —
 * Invalidierung geschieht lazy: Beim nächsten Zugriff prüft die Datenbank rekursiv, ob sich eine Abhängigkeit
 * nach der letzten Verifikation geändert hat ({@link EventKind#VALIDATED} = wiederverwendet ohne Neuberechnung).
 * Wird neu berechnet und ist das Ergebnis gleich dem alten, bleibt dessen Änderungsrevision erhalten
 * ({@link EventKind#BACKDATED}, „Early Cutoff“) — abhängige Abfragen gelten dann als unverändert.</p>
 *
 * <p><b>Abfragen:</b> {@code PARSE} (verlustfreier CST plus Kern-AST), {@code MODULE_INDEX} (Modulname → Datei),
 * {@code MODULE_INTERFACE} (Schnittstelle einer Datei: Importe, Typen, Signaturen; Rümpfe vollständig annotierter
 * Funktionen werden durch einen typgleichen Selbstaufruf ersetzt, Positionen ausgeblendet), {@code SYMBOLS},
 * {@code TYPES} (Typprüfung einer Datei gegen die <em>Schnittstellen</em> ihrer transitiven Importe) und
 * {@code DIAGNOSTICS}. Deshalb invalidiert eine Rumpfänderung in einer Datei keine Typabfragen anderer Dateien:
 * deren Schnittstellenabfrage wird zwar neu berechnet, aber zurückdatiert. Jeder Zugriff landet im
 * {@link #trace() Query-Trace}.</p>
 *
 * <p>Die Datenbank ist über {@code synchronized} threadsicher (eine Revision zur Zeit).</p>
 */
public final class AnalysisDatabase {

    /** Art einer Abfrage. */
    public enum QueryKind {
        /** Eingabe: Dateitext. */
        TEXT,
        /** Eingabe: Dateimenge. */
        FILE_SET,
        /** CST und Kern-AST einer Datei. */
        PARSE,
        /** Modulname → Datei über alle Dateien. */
        MODULE_INDEX,
        /** Schnittstelle (Signaturen) einer Datei. */
        MODULE_INTERFACE,
        /** Dokumentsymbole einer Datei. */
        SYMBOLS,
        /** Typen und Typdiagnosen einer Datei. */
        TYPES,
        /** Alle Diagnosen einer Datei. */
        DIAGNOSTICS
    }

    /** Ereignisart im Query-Trace. */
    public enum EventKind {
        /** Bereits in der aktuellen Revision verifiziert (Memo-Treffer). */
        CACHED,
        /** Abhängigkeiten geprüft und unverändert: wiederverwendet ohne Neuberechnung. */
        VALIDATED,
        /** Neu berechnet, Ergebnis gleich dem alten: Änderungsrevision bleibt erhalten. */
        BACKDATED,
        /** Neu berechnet mit neuem Ergebnis. */
        EXECUTED
    }

    /**
     * Schlüssel einer Abfrage.
     *
     * @param kind Abfrageart
     * @param file Datei oder {@code null} bei globalen Abfragen
     */
    public record QueryKey(QueryKind kind, String file) {
        @Override
        public String toString() {
            return kind + (file == null ? "" : "(" + file + ")");
        }
    }

    /**
     * Eintrag im Query-Trace.
     *
     * @param revision Revision des Zugriffs
     * @param key      Abfrage
     * @param kind     Ereignisart
     */
    public record QueryEvent(long revision, QueryKey key, EventKind kind) {
    }

    /** Schweregrad einer Diagnose. */
    public enum Severity {
        /** Fehler. */
        ERROR,
        /** Warnung. */
        WARNING,
        /** Unaufdringlicher Hinweis (Stil, Stimme). */
        HINT
    }

    /**
     * Diagnose mit 1-basierter Position ({@code 0} = unbekannt).
     *
     * @param severity Schweregrad
     * @param code     Code (z. B. {@code SYNTAX}, {@code TYPE_MISMATCH})
     * @param message  Meldung
     * @param line     Zeile
     * @param column   Spalte
     */
    public record Diagnostic(Severity severity, String code, String message, int line, int column) {
    }

    /**
     * Ergebnis der Parse-Abfrage.
     *
     * @param file        Datei
     * @param syntax      verlustfreier CST
     * @param unit        Kern-AST oder {@code null} bei Syntaxfehler
     * @param diagnostics Syntaxdiagnosen
     */
    public record ParsedFile(String file, VJavaSyntaxTree syntax, VJavaCoreAst.ModuleUnit unit,
                             List<Diagnostic> diagnostics) {
        /**
         * Kopiert die Liste.
         *
         * @param file        Datei
         * @param syntax      CST
         * @param unit        Kern-AST
         * @param diagnostics Diagnosen
         */
        public ParsedFile {
            diagnostics = List.copyOf(diagnostics);
        }
    }

    /**
     * Schnittstelle einer Datei. Gleichheit nur über Modulname, Importe und positionsfreien Fingerabdruck.
     *
     * @param module      Modulname oder {@code null}
     * @param imports     importierte Module
     * @param fingerprint positionsfreier Fingerabdruck der Schnittstelle
     * @param stub        Stellvertreter-Einheit für die Typprüfung abhängiger Dateien
     */
    public record ModuleInterface(String module, List<String> imports, String fingerprint,
                                  VJavaCoreAst.ModuleUnit stub) {
        /**
         * Kopiert die Liste.
         *
         * @param module      Modulname
         * @param imports     Importe
         * @param fingerprint Fingerabdruck
         * @param stub        Stellvertreter-Einheit
         */
        public ModuleInterface {
            imports = List.copyOf(imports);
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof ModuleInterface m && Objects.equals(module, m.module) && imports.equals(m.imports)
                    && fingerprint.equals(m.fingerprint);
        }

        @Override
        public int hashCode() {
            return Objects.hash(module, imports, fingerprint);
        }
    }

    /**
     * Dokumentsymbol.
     *
     * @param name   Name
     * @param kind   Art ({@code label}, {@code function}, {@code record}, {@code enum}, {@code variable},
     *               {@code define}, {@code module})
     * @param line   1-basierte Zeile
     * @param column 1-basierte Spalte
     */
    public record Symbol(String name, String kind, int line, int column) {
    }

    /**
     * Ergebnis der Typabfrage.
     *
     * @param module      Modulname oder {@code null}
     * @param types       Top-Level-Name → angezeigter Typ
     * @param diagnostics Typdiagnosen dieser Datei
     */
    public record TypeInfo(String module, Map<String, String> types, List<Diagnostic> diagnostics) {
        /**
         * Kopiert die Sammlungen.
         *
         * @param module      Modulname
         * @param types       Typen
         * @param diagnostics Diagnosen
         */
        public TypeInfo {
            types = Map.copyOf(types);
            diagnostics = List.copyOf(diagnostics);
        }
    }

    private record Input(String text, long changedAt) {
    }

    private static final class Memo {
        private final Object value;
        private final long changedAt;
        private long verifiedAt;
        private final List<QueryKey> deps;

        Memo(Object value, long changedAt, long verifiedAt, List<QueryKey> deps) {
            this.value = value;
            this.changedAt = changedAt;
            this.verifiedAt = verifiedAt;
            this.deps = deps;
        }
    }

    private final Map<String, Input> inputs = new HashMap<>();
    private final Map<String, VJavaSyntaxTree> syntaxTrees = new HashMap<>();
    private final Map<QueryKey, Memo> memos = new HashMap<>();
    private final Deque<Set<QueryKey>> active = new ArrayDeque<>();
    private final List<QueryEvent> trace = new ArrayList<>();
    private static final int TRACE_LIMIT = 50_000;
    private long revision = 1;
    private long fileSetChangedAt = 1;

    /** Erzeugt eine leere Datenbank. */
    public AnalysisDatabase() {
    }

    // =================================================================================================================
    // Eingaben
    // =================================================================================================================

    /**
     * Setzt den Text einer Datei (neue Revision, falls sich etwas ändert).
     *
     * @param file Datei (Pfad oder URI)
     * @param text Inhalt
     * @return {@code true}, wenn sich der Text geändert hat
     */
    public synchronized boolean setFileText(String file, String text) {
        Input old = inputs.get(file);
        if (old != null && Objects.equals(old.text(), text)) {
            return false;
        }
        revision++;
        if (old == null || old.text() == null) {
            fileSetChangedAt = revision;
        }
        inputs.put(file, new Input(text, revision));
        return true;
    }

    /**
     * Wendet eine Textänderung an; der CST der Datei wird dabei inkrementell fortgeschrieben ({@code #5224}).
     *
     * @param file Datei
     * @param edit Änderung
     * @throws IllegalArgumentException wenn die Datei unbekannt ist oder die Änderung außerhalb liegt
     */
    public synchronized void applyEdit(String file, VJavaSyntaxTree.Edit edit) {
        String text = fileText(file);
        if (text == null) {
            throw new IllegalArgumentException("Unbekannte Datei: " + file);
        }
        VJavaSyntaxTree tree = syntaxTrees.get(file);
        if (tree == null || !tree.text().equals(text)) {
            tree = VJavaCstParser.parse(text);
        }
        VJavaSyntaxTree next = VJavaCstParser.reparse(tree, edit);
        syntaxTrees.put(file, next);
        setFileText(file, next.text());
    }

    /**
     * Entfernt eine Datei.
     *
     * @param file Datei
     */
    public synchronized void removeFile(String file) {
        Input old = inputs.get(file);
        if (old == null || old.text() == null) {
            return;
        }
        revision++;
        fileSetChangedAt = revision;
        inputs.put(file, new Input(null, revision));
        syntaxTrees.remove(file);
    }

    /**
     * Liefert den aktuellen Text einer Datei.
     *
     * @param file Datei
     * @return Text oder {@code null}
     */
    public synchronized String fileText(String file) {
        Input in = inputs.get(file);
        return in == null ? null : in.text();
    }

    /**
     * Liefert alle bekannten Dateien.
     *
     * @return sortierte Dateien
     */
    public synchronized Set<String> files() {
        Set<String> out = new TreeSet<>();
        for (Map.Entry<String, Input> e : inputs.entrySet()) {
            if (e.getValue().text() != null) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    /**
     * Liefert die aktuelle Revision.
     *
     * @return Revision
     */
    /**
     * Anzahl der gespeicherten abgeleiteten Ergebnisse (Memos).
     *
     * @return Anzahl der Memo-Einträge
     */
    public synchronized int memoCount() {
        return memos.size();
    }

    /**
     * Verwirft abgeleitete Ergebnisse, die in der aktuellen Revision nicht geprüft wurden ({@code #5264}).
     * Eingaben (Dateitexte, Dateiliste) bleiben erhalten; ein verworfenes Ergebnis wird bei der nächsten Anfrage
     * neu berechnet, abhängige Abfragen erkennen die Änderung über die Revision.
     *
     * @return Anzahl der verworfenen Einträge
     */
    public synchronized int evictColdMemos() {
        int before = memos.size();
        memos.entrySet().removeIf(entry -> {
            if (entry.getValue().verifiedAt < revision) {
                if (entry.getKey().kind() == QueryKind.PARSE && entry.getKey().file() != null) {
                    syntaxTrees.remove(entry.getKey().file());
                }
                return true;
            }
            return false;
        });
        return before - memos.size();
    }

    /**
     * Liefert die aktuelle Revision der Datenbank.
     *
     * @return Revisionszähler, der mit jeder Änderung steigt
     */
    public synchronized long revision() {
        return revision;
    }

    // =================================================================================================================
    // Abfragen
    // =================================================================================================================

    /**
     * Parse-Abfrage.
     *
     * @param file Datei
     * @return CST, Kern-AST und Syntaxdiagnosen
     */
    public synchronized ParsedFile parse(String file) {
        return (ParsedFile) fetch(new QueryKey(QueryKind.PARSE, file));
    }

    /**
     * Modulindex-Abfrage.
     *
     * @return Modulname → Datei
     */
    @SuppressWarnings("unchecked")
    public synchronized Map<String, String> moduleIndex() {
        return (Map<String, String>) fetch(new QueryKey(QueryKind.MODULE_INDEX, null));
    }

    /**
     * Schnittstellen-Abfrage.
     *
     * @param file Datei
     * @return Schnittstelle
     */
    public synchronized ModuleInterface moduleInterface(String file) {
        return (ModuleInterface) fetch(new QueryKey(QueryKind.MODULE_INTERFACE, file));
    }

    /**
     * Symbol-Abfrage.
     *
     * @param file Datei
     * @return Symbole in Quellreihenfolge
     */
    @SuppressWarnings("unchecked")
    public synchronized List<Symbol> symbols(String file) {
        return (List<Symbol>) fetch(new QueryKey(QueryKind.SYMBOLS, file));
    }

    /**
     * Typ-Abfrage.
     *
     * @param file Datei
     * @return Typen und Typdiagnosen
     */
    public synchronized TypeInfo types(String file) {
        return (TypeInfo) fetch(new QueryKey(QueryKind.TYPES, file));
    }

    /**
     * Diagnose-Abfrage.
     *
     * @param file Datei
     * @return Syntax- und Typdiagnosen
     */
    @SuppressWarnings("unchecked")
    public synchronized List<Diagnostic> diagnostics(String file) {
        return (List<Diagnostic>) fetch(new QueryKey(QueryKind.DIAGNOSTICS, file));
    }

    /**
     * Liefert eine Kopie des Query-Traces.
     *
     * @return Ereignisse in Zugriffsreihenfolge
     */
    public synchronized List<QueryEvent> trace() {
        return List.copyOf(trace);
    }

    /**
     * Liefert die Trace-Ereignisse ab einer Marke.
     *
     * @param mark frühere {@code trace().size()}
     * @return Ereignisse ab der Marke
     */
    public synchronized List<QueryEvent> traceSince(int mark) {
        return List.copyOf(trace.subList(Math.min(mark, trace.size()), trace.size()));
    }

    /** Leert den Query-Trace. */
    public synchronized void clearTrace() {
        trace.clear();
    }

    // =================================================================================================================
    // Engine
    // =================================================================================================================

    private Object fetch(QueryKey key) {
        Object value = key.kind() == QueryKind.TEXT ? inputText(key.file())
                : key.kind() == QueryKind.FILE_SET ? null : refresh(key).value;
        if (!active.isEmpty()) {
            active.peek().add(key);
        }
        return value;
    }

    private void record(QueryEvent event) {
        trace.add(event);
        if (trace.size() > TRACE_LIMIT) {
            trace.subList(0, trace.size() - TRACE_LIMIT).clear();
        }
    }

    private String inputText(String file) {
        Input in = inputs.get(file);
        return in == null ? null : in.text();
    }

    private long changedAt(QueryKey key) {
        if (key.kind() == QueryKind.TEXT) {
            Input in = inputs.get(key.file());
            return in == null ? 0 : in.changedAt();
        }
        if (key.kind() == QueryKind.FILE_SET) {
            return fileSetChangedAt;
        }
        return refresh(key).changedAt;
    }

    private Memo refresh(QueryKey key) {
        Memo memo = memos.get(key);
        if (memo != null && memo.verifiedAt == revision) {
            record(new QueryEvent(revision, key, EventKind.CACHED));
            return memo;
        }
        if (memo != null) {
            boolean unchanged = true;
            for (QueryKey dep : memo.deps) {
                if (changedAt(dep) > memo.verifiedAt) {
                    unchanged = false;
                    break;
                }
            }
            if (unchanged) {
                memo.verifiedAt = revision;
                record(new QueryEvent(revision, key, EventKind.VALIDATED));
                return memo;
            }
        }
        active.push(new LinkedHashSet<>());
        Object value;
        Set<QueryKey> recorded;
        try {
            value = compute(key);
        } finally {
            recorded = active.pop();
        }
        List<QueryKey> deps = List.copyOf(recorded);
        Memo next;
        if (memo != null && Objects.equals(memo.value, value)) {
            next = new Memo(memo.value, memo.changedAt, revision, deps);
            record(new QueryEvent(revision, key, EventKind.BACKDATED));
        } else {
            next = new Memo(value, revision, revision, deps);
            record(new QueryEvent(revision, key, EventKind.EXECUTED));
        }
        memos.put(key, next);
        return next;
    }

    private Object compute(QueryKey key) {
        return switch (key.kind()) {
            case PARSE -> computeParse(key.file());
            case MODULE_INDEX -> computeModuleIndex();
            case MODULE_INTERFACE -> computeInterface(key.file());
            case SYMBOLS -> computeSymbols(key.file());
            case TYPES -> computeTypes(key.file());
            case DIAGNOSTICS -> computeDiagnostics(key.file());
            default -> throw new IllegalStateException("Keine abgeleitete Abfrage: " + key);
        };
    }

    // =================================================================================================================
    // Abfrage-Implementierungen
    // =================================================================================================================

    private ParsedFile computeParse(String file) {
        String text = (String) fetch(new QueryKey(QueryKind.TEXT, file));
        if (text == null) {
            return new ParsedFile(file, VJavaCstParser.parse(""), null, List.of());
        }
        VJavaSyntaxTree tree = syntaxTrees.get(file);
        if (tree == null || !tree.text().equals(text)) {
            tree = VJavaCstParser.parse(text);
            syntaxTrees.put(file, tree);
        }
        try {
            VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of(file), text);
            return new ParsedFile(file, tree, VJavaCoreParser.parseScriptFile(ast), List.of());
        } catch (VJavaParseException e) {
            String msg = e.getMessage() == null ? "Syntaxfehler" : e.getMessage();
            return new ParsedFile(file, tree, null,
                    List.of(new Diagnostic(Severity.ERROR, "SYNTAX", msg, Math.max(0, e.getLineNumber()), 1)));
        } catch (RuntimeException e) {
            return new ParsedFile(file, tree, null, List.of(new Diagnostic(Severity.ERROR, "SYNTAX",
                    String.valueOf(e.getMessage()), 0, 0)));
        }
    }

    private Map<String, String> computeModuleIndex() {
        fetch(new QueryKey(QueryKind.FILE_SET, null));
        Map<String, String> index = new TreeMap<>();
        for (String file : files()) {
            ParsedFile p = parse(file);
            if (p.unit() != null) {
                index.putIfAbsent(p.unit().name(), file);
            }
        }
        return index;
    }

    private ModuleInterface computeInterface(String file) {
        ParsedFile p = parse(file);
        VJavaCoreAst.ModuleUnit unit = p.unit();
        if (unit == null) {
            return new ModuleInterface(null, List.of(), "", null);
        }
        List<VJavaCoreAst.Decl> decls = new ArrayList<>();
        for (VJavaCoreAst.Decl d : unit.decls()) {
            decls.add(d instanceof VJavaCoreAst.FunctionDecl fd && fullyAnnotated(fd) ? stubBody(fd) : d);
        }
        VJavaCoreAst.ModuleUnit stub = new VJavaCoreAst.ModuleUnit(unit.name(), unit.sourceFile(), unit.imports(),
                decls);
        String fingerprint = stub.toString().replaceAll("Pos\\[sourceFile=[^\\]]*, line=\\d+, column=\\d+]", "@");
        return new ModuleInterface(unit.name(), VJavaModuleSystem.dependenciesOf(unit), fingerprint, stub);
    }

    private static boolean fullyAnnotated(VJavaCoreAst.FunctionDecl fd) {
        if (fd.async() || fd.returnType() == null) {
            return false;
        }
        for (VJavaCoreAst.Param p : fd.params()) {
            if (p.type() == null) {
                return false;
            }
        }
        return true;
    }

    /** Ersetzt den Rumpf durch {@code return name(params...)} — typgleich, aber unabhängig vom Original-Rumpf. */
    private static VJavaCoreAst.FunctionDecl stubBody(VJavaCoreAst.FunctionDecl fd) {
        VJavaCoreAst.Pos pos = fd.pos();
        List<VJavaCoreAst.Expr> args = new ArrayList<>();
        for (VJavaCoreAst.Param p : fd.params()) {
            args.add(new VJavaCoreAst.Name(p.name(), pos));
        }
        VJavaCoreAst.Stmt body = new VJavaCoreAst.ReturnStmt(
                new VJavaCoreAst.Call(new VJavaCoreAst.Name(fd.name(), pos), args, pos), pos);
        return new VJavaCoreAst.FunctionDecl(fd.name(), fd.typeParams(), fd.params(), fd.returnType(), fd.async(),
                fd.exported(), List.of(body), pos);
    }

    private List<Symbol> computeSymbols(String file) {
        ParsedFile p = parse(file);
        String text = p.syntax().text();
        List<Symbol> out = new ArrayList<>();
        for (VJavaCstNodes.Item item : p.syntax().sourceFile().items()) {
            String kind = null;
            VJavaCstNodes.AstNode nameNode = null;
            if (item instanceof VJavaCstNodes.LabelDecl d) {
                kind = "label";
                nameNode = d.name();
            } else if (item instanceof VJavaCstNodes.FnDecl d) {
                kind = "function";
                nameNode = d.name();
            } else if (item instanceof VJavaCstNodes.RecordDecl d) {
                kind = "record";
                nameNode = d.name();
            } else if (item instanceof VJavaCstNodes.EnumDecl d) {
                kind = "enum";
                nameNode = d.name();
            } else if (item instanceof VJavaCstNodes.LetStmt d) {
                kind = "variable";
                nameNode = d.name();
            } else if (item instanceof VJavaCstNodes.DefineDecl d) {
                kind = "define";
                nameNode = d.path();
            } else if (item instanceof VJavaCstNodes.ModuleDecl d) {
                kind = "module";
                nameNode = d.path();
            }
            if (kind != null && nameNode != null) {
                int offset = nameNode.syntax().offset();
                int[] lc = lineColumn(text, offset);
                out.add(new Symbol(nameNode.text().strip(), kind, lc[0], lc[1]));
            }
        }
        return out;
    }

    private TypeInfo computeTypes(String file) {
        ParsedFile p = parse(file);
        VJavaCoreAst.ModuleUnit unit = p.unit();
        if (unit == null) {
            return new TypeInfo(null, Map.of(), List.of());
        }
        Map<String, String> index = moduleIndex();
        List<VJavaCoreAst.ModuleUnit> units = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        Deque<String> queue = new ArrayDeque<>(VJavaModuleSystem.dependenciesOf(unit));
        while (!queue.isEmpty()) {
            String module = queue.poll();
            String depFile = index.get(module);
            if (!seen.add(module) || depFile == null || depFile.equals(file)) {
                continue;
            }
            ModuleInterface iface = moduleInterface(depFile);
            if (iface.stub() != null) {
                units.add(iface.stub());
                queue.addAll(iface.imports());
            }
        }
        units.add(unit);
        VJavaTypeChecker.Result result = VJavaTypeChecker.checkUnits(units);
        Map<String, String> types = new TreeMap<>();
        for (VJavaCoreAst.Decl d : unit.decls()) {
            String name = switch (d) {
                case VJavaCoreAst.FunctionDecl fd -> fd.name();
                case VJavaCoreAst.LetDecl ld -> ld.name();
                default -> null;
            };
            if (name != null) {
                String t = result.typeOf(unit.name(), name);
                if (t != null) {
                    types.put(name, t);
                }
            }
        }
        List<Diagnostic> diags = new ArrayList<>();
        for (VJavaDiagnostic d : result.diagnostics()) {
            if (Objects.equals(d.sourceFile(), unit.sourceFile())) {
                diags.add(new Diagnostic(d.severity() == VJavaDiagnostic.Severity.ERROR ? Severity.ERROR
                        : Severity.WARNING, d.code().name(), d.message(), d.line(), d.column()));
            }
        }
        return new TypeInfo(unit.name(), types, diags);
    }

    private List<Diagnostic> computeDiagnostics(String file) {
        List<Diagnostic> out = new ArrayList<>(parse(file).diagnostics());
        out.addAll(types(file).diagnostics());
        return List.copyOf(out);
    }

    private static int[] lineColumn(String text, int offset) {
        int line = 1;
        int lineStart = 0;
        for (int i = 0; i < offset && i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                line++;
                lineStart = i + 1;
            }
        }
        return new int[]{line, offset - lineStart + 1};
    }
}
