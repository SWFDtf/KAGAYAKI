package de.swfdtf.tools;

import de.swfdtf.parser.VJavaCoreAst;
import de.swfdtf.parser.VJavaCoreParser;
import de.swfdtf.parser.VJavaDiagnostic;
import de.swfdtf.parser.VJavaTypeChecker;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Escape- und Effektanalyse ({@code #5339}): klassifiziert Funktionen nach Seiteneffekten und meldet
 * {@code @pure}-Funktionen, die nicht rein sind.
 *
 * <p>State sind die veränderlichen Modulvariablen ({@code var}) und jede Modulvariable, deren Felder irgendwo
 * beschrieben werden. KIR selbst kennt keine Modulvariablen; die State-Analyse läuft deshalb auf dem
 * Kernsprachen-AST ({@link #analyzeSource}), {@link #analyze(KagayakiIr.Module)} erkennt in KIR nur I/O über
 * Host-Builtins. Effekte pflanzen sich über Aufrufe und als Wert weitergereichte Funktionen fort. Ein Feldschreiben
 * ist nur dann effektfrei, wenn das Ziel nachweislich nicht entkommen ist, also eine in der Funktion per
 * Konstruktor erzeugte lokale Variable. Nicht auflösbare Aufrufe (Importe, Funktionsparameter) sind
 * {@link Effect#UNKNOWN}.</p>
 */
public final class EffectAnalyzer {

    /** Seiteneffekt; eine Funktion ohne Effekte ist rein. */
    public enum Effect {
        /** Liest State. */
        READS_STATE,
        /** Schreibt State oder verändert ein von außen sichtbares Objekt. */
        WRITES_STATE,
        /** Ein-/Ausgabe, Kanäle, Tasks, Zeit. */
        IO,
        /** Aufruf, dessen Ziel nicht bekannt ist. */
        UNKNOWN
    }

    /**
     * Meldung zu einer als {@code @pure} annotierten, nicht reinen Funktion.
     *
     * @param function Funktionsname
     * @param line     1-basierte Zeile der Deklaration
     * @param column   1-basierte Spalte
     * @param effects  festgestellte Effekte
     * @param message  Meldungstext
     */
    public record Violation(String function, int line, int column, Set<Effect> effects, String message) {
    }

    /**
     * Ergebnis der Analyse.
     *
     * @param effects    Effekte je Funktion (leer = rein)
     * @param violations Meldungen zu {@code @pure}-Funktionen
     */
    public record Report(Map<String, Set<Effect>> effects, List<Violation> violations) {
    }

    private static final Set<String> IO_BUILTINS = Set.of("print", "trace", "frame", "sleep", "channel", "send",
            "recv", "close", "spawn", "cancel", "cancel_task", "is_cancelled", "await_all", "await_race");

    private EffectAnalyzer() {
    }

    /**
     * Klassifiziert KIR-Funktionen; Host-Builtins außer den rein rechnenden gelten als I/O.
     *
     * @param module KIR-Modul
     * @return Effekte je Funktion
     */
    public static Map<String, Set<Effect>> analyze(KagayakiIr.Module module) {
        Map<String, Set<Effect>> effects = new LinkedHashMap<>();
        Map<String, Set<String>> calls = new HashMap<>();
        for (KagayakiIr.Function f : module.functions()) {
            Set<Effect> own = EnumSet.noneOf(Effect.class);
            Set<String> callees = new HashSet<>();
            for (KagayakiIr.Block b : f.blocks()) {
                for (KagayakiIr.Instruction in : b.instructions()) {
                    if (in.opcode() == KagayakiIr.Opcode.CALL) {
                        if (module.function(in.callee()) == null) {
                            own.add(Effect.UNKNOWN);
                        } else {
                            callees.add(in.callee());
                        }
                    } else if (in.opcode() == KagayakiIr.Opcode.BUILTIN
                            && !Set.of("toFloat", "toInt", "sqrt").contains(in.callee())) {
                        own.add(Effect.IO);
                    }
                }
            }
            effects.put(f.name(), own);
            calls.put(f.name(), callees);
        }
        propagate(effects, calls);
        return effects;
    }

    /**
     * Prüft Typen und analysiert eine Kernsprachen-Quelle.
     *
     * @param sourceFile Dateiname für Positionen
     * @param source     vJava-Quelltext
     * @return Effekte und Meldungen
     * @throws IllegalArgumentException bei Typfehlern
     */
    public static Report analyzeSource(String sourceFile, String source) {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(sourceFile, source);
        // Reinheitsverstöße meldet diese Analyse selbst; sie brechen sie nicht ab (#1070).
        if (checked.diagnostics().stream().anyMatch(d -> d.severity() == VJavaDiagnostic.Severity.ERROR
                && d.code() != VJavaDiagnostic.Code.IMPURE_IN_PURE_FN)) {
            throw new IllegalArgumentException("Typfehler: " + checked.diagnostics());
        }
        return analyze(VJavaCoreParser.parse(sourceFile, source));
    }

    /**
     * Analysiert ein geparstes Modul.
     *
     * @param unit Modul
     * @return Effekte und Meldungen
     */
    public static Report analyze(VJavaCoreAst.ModuleUnit unit) {
        Map<String, VJavaCoreAst.FunctionDecl> functions = new LinkedHashMap<>();
        Map<String, List<String>> methods = new HashMap<>();
        Set<String> globals = new HashSet<>();
        Set<String> state = new HashSet<>();
        Set<String> constructors = new HashSet<>();
        Map<String, List<VJavaCoreAst.Stmt>> bodies = new LinkedHashMap<>();
        Map<String, List<VJavaCoreAst.Param>> params = new HashMap<>();
        for (VJavaCoreAst.Decl d : unit.decls()) {
            if (d instanceof VJavaCoreAst.FunctionDecl f) {
                functions.put(f.name(), f);
                bodies.put(f.name(), f.body());
                params.put(f.name(), f.params());
            } else if (d instanceof VJavaCoreAst.LetDecl let) {
                globals.add(let.name());
                if (let.mutable()) {
                    state.add(let.name());
                }
            } else if (d instanceof VJavaCoreAst.RecordDecl r) {
                constructors.add(r.name());
            } else if (d instanceof VJavaCoreAst.EnumDecl e) {
                e.variants().forEach(v -> constructors.add(v.name()));
            } else if (d instanceof VJavaCoreAst.NewtypeDecl n) {
                constructors.add(n.name());
            } else if (d instanceof VJavaCoreAst.ImplDecl impl) {
                addMethods(impl.traitName() + "@" + impl.pos().line(), impl.methods(), methods, bodies, params);
            } else if (d instanceof VJavaCoreAst.TraitDecl trait) {
                addMethods(trait.name(), trait.methods(), methods, bodies, params);
            }
        }
        // Zwei Durchläufe: erst beschriebene Modulobjekte finden, dann mit vollständigem State klassifizieren.
        Scan context = new Scan(functions.keySet(), methods, globals, state, constructors);
        bodies.forEach((name, body) -> context.run(params.get(name), body));
        state.addAll(context.mutatedGlobals);
        Map<String, Set<Effect>> effects = new LinkedHashMap<>();
        Map<String, Set<String>> calls = new HashMap<>();
        bodies.forEach((name, body) -> {
            context.run(params.get(name), body);
            effects.put(name, context.effects);
            calls.put(name, context.calls);
        });
        propagate(effects, calls);
        List<Violation> violations = new ArrayList<>();
        for (VJavaCoreAst.FunctionDecl f : functions.values()) {
            Set<Effect> found = effects.get(f.name());
            if (f.hasAnnotation("pure") && !found.isEmpty()) {
                violations.add(new Violation(f.name(), f.pos().line(), f.pos().column(), Set.copyOf(found),
                        "@pure-Funktion '" + f.name() + "' hat Seiteneffekte: " + found));
            }
        }
        Map<String, Set<Effect>> visible = new LinkedHashMap<>();
        functions.keySet().forEach(n -> visible.put(n, Set.copyOf(effects.get(n))));
        return new Report(visible, List.copyOf(violations));
    }

    private static void addMethods(String owner, List<VJavaCoreAst.MethodSig> sigs, Map<String, List<String>> methods,
            Map<String, List<VJavaCoreAst.Stmt>> bodies, Map<String, List<VJavaCoreAst.Param>> params) {
        for (VJavaCoreAst.MethodSig m : sigs) {
            String key = owner + "." + m.name();
            methods.computeIfAbsent(m.name(), k -> new ArrayList<>()).add(key);
            bodies.put(key, m.body() == null ? List.of() : m.body());
            params.put(key, m.params());
        }
    }

    private static void propagate(Map<String, Set<Effect>> effects, Map<String, Set<String>> calls) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Map.Entry<String, Set<String>> e : calls.entrySet()) {
                for (String callee : e.getValue()) {
                    changed |= effects.get(e.getKey()).addAll(effects.get(callee));
                }
            }
        }
    }

    /** Durchlauf über einen Funktionsrumpf. */
    private static final class Scan {
        private final Set<String> functions;
        private final Map<String, List<String>> methods;
        private final Set<String> globals;
        private final Set<String> state;
        private final Set<String> constructors;
        private final Set<String> mutatedGlobals = new HashSet<>();
        private Set<Effect> effects;
        private Set<String> calls;
        /** Lokale Namen, deren Objekt entkommen oder fremd sein kann (für die ganze Funktion). */
        private Set<String> escaped;
        private Set<String> fresh;

        Scan(Set<String> functions, Map<String, List<String>> methods, Set<String> globals, Set<String> state,
                Set<String> constructors) {
            this.functions = functions;
            this.methods = methods;
            this.globals = globals;
            this.state = state;
            this.constructors = constructors;
        }

        void run(List<VJavaCoreAst.Param> params, List<VJavaCoreAst.Stmt> body) {
            effects = EnumSet.noneOf(Effect.class);
            calls = new HashSet<>();
            escaped = new HashSet<>();
            fresh = new HashSet<>();
            Set<String> locals = new HashSet<>();
            params.forEach(p -> locals.add(p.name()));
            block(body, locals);
        }

        private void block(List<VJavaCoreAst.Stmt> body, Set<String> outer) {
            Set<String> locals = new HashSet<>(outer);
            for (VJavaCoreAst.Stmt s : body) {
                statement(s, locals);
            }
        }

        private void statement(VJavaCoreAst.Stmt stmt, Set<String> locals) {
            switch (stmt) {
                case VJavaCoreAst.LetStmt s -> {
                    expr(s.value(), locals);
                    locals.add(s.name());
                    bind(s.name(), s.value());
                }
                case VJavaCoreAst.AssignStmt s -> {
                    expr(s.value(), locals);
                    if (locals.contains(s.name())) {
                        bind(s.name(), s.value());
                    } else if (globals.contains(s.name())) {
                        effects.add(Effect.WRITES_STATE);
                    }
                }
                case VJavaCoreAst.FieldAssignStmt s -> {
                    expr(s.target(), locals);
                    expr(s.value(), locals);
                    VJavaCoreAst.Expr root = s.target();
                    while (root instanceof VJavaCoreAst.FieldAccess f) {
                        root = f.target();
                    }
                    String name = root instanceof VJavaCoreAst.Name n ? n.name() : null;
                    boolean own = name != null && locals.contains(name) && fresh.contains(name)
                            && !escaped.contains(name) && root == s.target();
                    if (!own) {
                        effects.add(Effect.WRITES_STATE);
                        if (name != null && !locals.contains(name) && globals.contains(name)) {
                            mutatedGlobals.add(name);
                        }
                    }
                }
                case VJavaCoreAst.ExprStmt s -> expr(s.expr(), locals);
                case VJavaCoreAst.ReturnStmt s -> expr(s.value(), locals);
                case VJavaCoreAst.IfStmt s -> {
                    for (VJavaCoreAst.CondBranch b : s.branches()) {
                        expr(b.condition(), locals);
                        block(b.body(), locals);
                    }
                    if (s.elseBody() != null) {
                        block(s.elseBody(), locals);
                    }
                }
                case VJavaCoreAst.WhileStmt s -> {
                    expr(s.condition(), locals);
                    block(s.body(), locals);
                }
                case VJavaCoreAst.LocalFunStmt s -> {
                    locals.add(s.decl().name());
                    Set<String> inner = new HashSet<>(locals);
                    s.decl().params().forEach(p -> inner.add(p.name()));
                    block(s.decl().body(), inner);
                }
                case VJavaCoreAst.SelectStmt s -> {
                    effects.add(Effect.IO);
                    for (VJavaCoreAst.SelectArm arm : s.arms()) {
                        expr(arm.channel(), locals);
                        expr(arm.value(), locals);
                        Set<String> inner = new HashSet<>(locals);
                        if (arm.bind() != null) {
                            inner.add(arm.bind());
                        }
                        block(arm.body(), inner);
                    }
                    if (s.elseBody() != null) {
                        block(s.elseBody(), locals);
                    }
                }
                case VJavaCoreAst.TaskScopeStmt s -> {
                    effects.add(Effect.IO);
                    Set<String> inner = new HashSet<>(locals);
                    inner.add(s.name());
                    block(s.body(), inner);
                }
                default -> effects.add(Effect.UNKNOWN);
            }
        }

        /** Merkt, ob eine lokale Variable ein selbst erzeugtes Objekt hält. */
        private void bind(String name, VJavaCoreAst.Expr value) {
            if (value instanceof VJavaCoreAst.Call c && c.callee() instanceof VJavaCoreAst.Name n
                    && constructors.contains(n.name())) {
                fresh.add(name);
            } else {
                escaped.add(name);
            }
        }

        private void expr(VJavaCoreAst.Expr e, Set<String> locals) {
            if (e == null) {
                return;
            }
            switch (e) {
                case VJavaCoreAst.Name n -> {
                    if (!locals.contains(n.name())) {
                        if (state.contains(n.name())) {
                            effects.add(Effect.READS_STATE);
                        } else if (functions.contains(n.name())) {
                            calls.add(n.name());
                        }
                    }
                }
                case VJavaCoreAst.Call c -> call(c, locals);
                case VJavaCoreAst.FieldAccess f -> expr(f.target(), locals);
                case VJavaCoreAst.SafeFieldAccess f -> expr(f.target(), locals);
                case VJavaCoreAst.Binary b -> {
                    expr(b.left(), locals);
                    expr(b.right(), locals);
                }
                case VJavaCoreAst.Unary u -> expr(u.operand(), locals);
                case VJavaCoreAst.Elvis x -> {
                    expr(x.left(), locals);
                    expr(x.right(), locals);
                }
                case VJavaCoreAst.IfExpr i -> {
                    expr(i.condition(), locals);
                    expr(i.then(), locals);
                    expr(i.otherwise(), locals);
                }
                case VJavaCoreAst.Await a -> expr(a.operand(), locals);
                case VJavaCoreAst.TupleLit t -> t.items().forEach(x -> expr(x, locals));
                case VJavaCoreAst.ListLit l -> l.items().forEach(x -> expr(x, locals));
                case VJavaCoreAst.Lambda l -> {
                    Set<String> inner = new HashSet<>(locals);
                    l.params().forEach(p -> inner.add(p.name()));
                    expr(l.body(), inner);
                }
                case VJavaCoreAst.Match m -> {
                    expr(m.scrutinee(), locals);
                    for (VJavaCoreAst.MatchArm arm : m.arms()) {
                        Set<String> inner = new HashSet<>(locals);
                        bindings(arm.pattern(), inner);
                        expr(arm.guard(), inner);
                        expr(arm.body(), inner);
                    }
                }
                default -> {
                }
            }
        }

        private void call(VJavaCoreAst.Call c, Set<String> locals) {
            c.args().forEach(a -> expr(a, locals));
            if (c.callee() instanceof VJavaCoreAst.Name n) {
                String name = n.name();
                if (locals.contains(name)) {
                    // Parameter oder lokale Funktion: die Effekte lokaler Rümpfe sind schon erfasst.
                    effects.add(Effect.UNKNOWN);
                } else if (functions.contains(name)) {
                    calls.add(name);
                } else if (IO_BUILTINS.contains(name)) {
                    effects.add(Effect.IO);
                } else if (!constructors.contains(name) && !VJavaTypeChecker.BUILTINS.contains(name)) {
                    effects.add(Effect.UNKNOWN);
                }
            } else if (c.callee() instanceof VJavaCoreAst.FieldAccess f) {
                expr(f.target(), locals);
                List<String> targets = methods.get(f.field());
                if (targets == null) {
                    effects.add(Effect.UNKNOWN);
                } else {
                    calls.addAll(targets);
                }
            } else {
                expr(c.callee(), locals);
                effects.add(Effect.UNKNOWN);
            }
        }

        private static void bindings(VJavaCoreAst.Pattern p, Set<String> locals) {
            switch (p) {
                case VJavaCoreAst.BindPattern b -> locals.add(b.name());
                case VJavaCoreAst.CtorPattern c -> c.args().forEach(x -> bindings(x, locals));
                case VJavaCoreAst.TuplePattern t -> t.items().forEach(x -> bindings(x, locals));
                case VJavaCoreAst.ListPattern l -> {
                    l.items().forEach(x -> bindings(x, locals));
                    if (l.rest() != null) {
                        locals.add(l.rest());
                    }
                }
                case VJavaCoreAst.TypePattern t -> {
                    if (t.name() != null) {
                        locals.add(t.name());
                    }
                }
                default -> {
                }
            }
        }
    }
}
