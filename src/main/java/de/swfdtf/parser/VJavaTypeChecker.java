package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Await;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.BindPattern;
import de.swfdtf.parser.VJavaCoreAst.BoolLit;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.CondBranch;
import de.swfdtf.parser.VJavaCoreAst.CtorPattern;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.EnumDecl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FieldAssignStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldDecl;
import de.swfdtf.parser.VJavaCoreAst.FloatLit;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.FunctionTypeRef;
import de.swfdtf.parser.VJavaCoreAst.IfExpr;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.LiteralPattern;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.Pattern;
import de.swfdtf.parser.VJavaCoreAst.Pos;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.RecordKind;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.StringLit;
import de.swfdtf.parser.VJavaCoreAst.TypeRef;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.UnitLit;
import de.swfdtf.parser.VJavaCoreAst.VariantDecl;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;
import de.swfdtf.parser.VJavaCoreAst.WildcardPattern;
import de.swfdtf.parser.VJavaDiagnostic.Code;
import de.swfdtf.parser.VJavaModuleSystem.LinkResult;
import de.swfdtf.parser.VJavaModuleSystem.LinkedModule;
import de.swfdtf.parser.VJavaModuleSystem.Lookup;
import de.swfdtf.parser.VJavaModuleSystem.SymbolKind;
import de.swfdtf.parser.VJavaModuleSystem.SymbolRef;
import de.swfdtf.parser.VJavaType.Con;
import de.swfdtf.parser.VJavaType.Constraint;
import de.swfdtf.parser.VJavaType.Fun;
import de.swfdtf.parser.VJavaType.Scheme;
import de.swfdtf.parser.VJavaType.Var;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Bidirektionaler Typprüfer mit lokaler Hindley-Milner-Typinferenz für die vJava-Kernsprache ({@code #1022}).
 *
 * <p>Verfahren: Algorithmus W mit Let-Ebenen (effiziente Generalisierung), Let-Polymorphie für Top-Level-Funktionen
 * (in SCC-Reihenfolge der Aufrufabhängigkeiten) und für lokale {@code let}-gebundene Lambdas (Value Restriction),
 * Prüfmodus ({@code check}) für Lambdas, {@code if} und {@code match} gegen erwartete Typen, sodass Lambda-Parameter
 * ihre Typen aus dem Kontext erhalten. Operatoren sind über eingeschränkte Typvariablen ({@link Constraint})
 * überladen; implizite Konvertierungen zwischen {@code Int} und {@code Float} gibt es nicht. Generische Records und
 * Enums werden bei jeder Verwendung frisch instanziiert.</p>
 */
public final class VJavaTypeChecker {

    /** Namen der eingebauten Funktionen (für Interpreter und Bytecode-Emitter maßgeblich). */
    public static final Set<String> BUILTINS = Set.of(
            "print", "str", "toFloat", "toInt", "sqrt", "frame", "sleep", "trace");

    private final List<VJavaDiagnostic> diags = new ArrayList<>();
    private final Map<String, Scheme> globals = new HashMap<>();
    private final Set<String> mutableGlobals = new HashSet<>();
    private final Map<String, AdtInfo> adts = new LinkedHashMap<>();
    private final Map<Expr, VJavaType> exprTypes = new IdentityHashMap<>();
    private final Map<String, Scheme> builtins = new HashMap<>();
    private int nextVarId;
    private int level;
    private LinkedModule module;
    private Expr allowedAwait;
    private boolean occursFailure;

    private VJavaTypeChecker() {
        Var a = new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE);
        builtins.put("print", new Scheme(List.of(a), new Fun(List.of(a), VJavaType.UNIT)));
        Var b = new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE);
        builtins.put("str", new Scheme(List.of(b), new Fun(List.of(b), VJavaType.STRING)));
        builtins.put("toFloat", Scheme.mono(new Fun(List.of(VJavaType.INT), VJavaType.FLOAT)));
        builtins.put("toInt", Scheme.mono(new Fun(List.of(VJavaType.FLOAT), VJavaType.INT)));
        builtins.put("sqrt", Scheme.mono(new Fun(List.of(VJavaType.FLOAT), VJavaType.FLOAT)));
        builtins.put("frame", Scheme.mono(new Fun(List.of(), VJavaType.async(VJavaType.FLOAT))));
        builtins.put("sleep", Scheme.mono(new Fun(List.of(VJavaType.FLOAT), VJavaType.async(VJavaType.UNIT))));
        builtins.put("trace", Scheme.mono(new Fun(List.of(VJavaType.INT), VJavaType.UNIT)));
    }

    // ---- Öffentliche API ----

    /** Ergebnis der Typprüfung. */
    public static final class Result {
        private final List<VJavaDiagnostic> diagnostics;
        private final Map<String, Scheme> globals;
        private final Map<Expr, VJavaType> exprTypes;
        private final LinkResult link;

        Result(List<VJavaDiagnostic> diagnostics, Map<String, Scheme> globals, Map<Expr, VJavaType> exprTypes,
               LinkResult link) {
            this.diagnostics = List.copyOf(diagnostics);
            this.globals = Collections.unmodifiableMap(globals);
            this.exprTypes = exprTypes;
            this.link = link;
        }

        /**
         * Liefert alle Diagnosen (Link- und Typdiagnosen).
         *
         * @return Diagnosen
         */
        public List<VJavaDiagnostic> diagnostics() {
            return diagnostics;
        }

        /**
         * Prüft auf Fehler.
         *
         * @return {@code true}, wenn mindestens ein Fehler vorliegt
         */
        public boolean hasErrors() {
            return VJavaDiagnostic.hasErrors(diagnostics);
        }

        /**
         * Prüft, ob ein Diagnosecode gemeldet wurde.
         *
         * @param code Code
         * @return {@code true}, wenn vorhanden
         */
        public boolean has(Code code) {
            for (VJavaDiagnostic d : diagnostics) {
                if (d.code() == code) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Liefert das Link-Ergebnis.
         *
         * @return Link-Ergebnis
         */
        public LinkResult link() {
            return link;
        }

        /**
         * Liefert das Typschema eines Top-Level-Symbols.
         *
         * @param module Modulname
         * @param name   Symbolname
         * @return Schema oder {@code null}
         */
        public Scheme scheme(String module, String name) {
            return globals.get(module + "::" + name);
        }

        /**
         * Liefert die lesbare Typdarstellung eines Top-Level-Symbols.
         *
         * @param module Modulname
         * @param name   Symbolname
         * @return Typ, z. B. {@code (Int) -> Int}, oder {@code null}
         */
        public String typeOf(String module, String name) {
            Scheme s = scheme(module, name);
            return s == null ? null : VJavaType.show(s.body());
        }

        /**
         * Liefert den aufgelösten Typ eines Ausdrucks.
         *
         * @param expr Ausdruck (Identität)
         * @return Typ oder {@code null}
         */
        public VJavaType exprType(Expr expr) {
            VJavaType t = exprTypes.get(expr);
            return t == null ? null : VJavaType.resolve(t);
        }
    }

    /**
     * Prüft ein gelinktes Programm.
     *
     * @param linked Link-Ergebnis
     * @return Prüfergebnis (enthält auch die Link-Diagnosen)
     */
    public static Result check(LinkResult linked) {
        VJavaTypeChecker tc = new VJavaTypeChecker();
        tc.diags.addAll(linked.diagnostics());
        for (LinkedModule m : linked.modules()) {
            tc.checkModule(m);
        }
        return new Result(tc.diags, tc.globals, tc.exprTypes, linked);
    }

    /**
     * Linkt und prüft Moduleinheiten.
     *
     * @param units Moduleinheiten
     * @return Prüfergebnis
     */
    public static Result checkUnits(List<ModuleUnit> units) {
        return check(VJavaModuleSystem.link(units));
    }

    /**
     * Parst, linkt und prüft eine einzelne Quelle.
     *
     * @param sourceFile Quelldatei
     * @param source     Quelltext
     * @return Prüfergebnis
     * @throws VJavaParseException bei Syntaxfehlern
     */
    public static Result checkSource(String sourceFile, String source) {
        return checkUnits(List.of(VJavaCoreParser.parse(sourceFile, source)));
    }

    // ---- ADT-Metadaten ----

    private static final class AdtInfo {
        private final String id;
        private final String display;
        private final List<Var> params = new ArrayList<>();
        private final boolean isEnum;
        private final boolean mutable;
        private final boolean sealed;
        private final Map<String, CtorInfo> ctors = new LinkedHashMap<>();

        AdtInfo(String id, String display, boolean isEnum, boolean mutable, boolean sealed) {
            this.id = id;
            this.display = display;
            this.isEnum = isEnum;
            this.mutable = mutable;
            this.sealed = sealed;
        }

        Con type(List<VJavaType> args) {
            return new Con(id, display, args);
        }
    }

    private record CtorInfo(String name, AdtInfo owner, List<String> fieldNames, List<VJavaType> fieldTypes) {
        Scheme scheme() {
            Con self = owner.type(new ArrayList<>(owner.params));
            VJavaType body = owner.isEnum && fieldTypes.isEmpty() ? self : new Fun(fieldTypes, self);
            return new Scheme(owner.params, body);
        }
    }

    // ---- Modulprüfung ----

    private void checkModule(LinkedModule m) {
        this.module = m;
        String mod = m.name();
        List<Decl> decls = m.unit().decls();
        Map<String, AdtInfo> local = new LinkedHashMap<>();
        for (Decl d : decls) {
            if (d instanceof RecordDecl r) {
                AdtInfo info = new AdtInfo(mod + "." + r.name(), r.name(), false, r.kind() == RecordKind.STRUCT,
                        false);
                addTypeParams(info, r.typeParams());
                local.put(r.name(), info);
                adts.put(info.id, info);
            } else if (d instanceof EnumDecl e) {
                AdtInfo info = new AdtInfo(mod + "." + e.name(), e.name(), true, false, e.sealed());
                addTypeParams(info, e.typeParams());
                local.put(e.name(), info);
                adts.put(info.id, info);
            }
        }
        for (Decl d : decls) {
            if (d instanceof RecordDecl r) {
                AdtInfo info = local.get(r.name());
                info.ctors.put(r.name(), ctorInfo(r.name(), info, r.fields(), r.typeParams()));
            } else if (d instanceof EnumDecl e) {
                AdtInfo info = local.get(e.name());
                for (VariantDecl v : e.variants()) {
                    info.ctors.put(v.name(), ctorInfo(v.name(), info, v.fields(), e.typeParams()));
                }
            }
        }
        for (List<Decl> scc : valueSccs(decls)) {
            checkScc(mod, scc);
        }
    }

    private void addTypeParams(AdtInfo info, List<String> names) {
        for (int i = 0; i < names.size(); i++) {
            info.params.add(new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE));
        }
    }

    private CtorInfo ctorInfo(String name, AdtInfo owner, List<FieldDecl> fields, List<String> typeParams) {
        Map<String, VJavaType> tps = new HashMap<>();
        for (int i = 0; i < typeParams.size(); i++) {
            tps.put(typeParams.get(i), owner.params.get(i));
        }
        List<String> names = new ArrayList<>();
        List<VJavaType> types = new ArrayList<>();
        for (FieldDecl f : fields) {
            if (names.contains(f.name())) {
                error(Code.DUPLICATE_SYMBOL, "Feld '" + f.name() + "' ist mehrfach deklariert", f.pos());
            }
            names.add(f.name());
            types.add(resolveType(f.type(), tps));
        }
        return new CtorInfo(name, owner, names, types);
    }

    private void checkScc(String mod, List<Decl> scc) {
        level++;
        Map<Decl, Sig> sigs = new LinkedHashMap<>();
        for (Decl d : scc) {
            Sig sig;
            if (d instanceof FunctionDecl f) {
                Map<String, VJavaType> tps = new HashMap<>();
                for (String tp : f.typeParams()) {
                    tps.put(tp, fresh(Constraint.NONE));
                }
                List<VJavaType> ps = new ArrayList<>();
                for (Param p : f.params()) {
                    ps.add(p.type() != null ? resolveType(p.type(), tps) : fresh(Constraint.NONE));
                }
                VJavaType ret = f.returnType() != null ? resolveType(f.returnType(), tps) : fresh(Constraint.NONE);
                VJavaType full = new Fun(ps, f.async() ? VJavaType.async(ret) : ret);
                sig = new Sig(full, ps, ret, tps);
                globals.put(mod + "::" + f.name(), Scheme.mono(full));
            } else {
                LetDecl l = (LetDecl) d;
                VJavaType t = l.type() != null ? resolveType(l.type(), Map.of()) : fresh(Constraint.NONE);
                sig = new Sig(t, List.of(), t, Map.of());
                globals.put(mod + "::" + l.name(), Scheme.mono(t));
                if (l.mutable()) {
                    mutableGlobals.add(mod + "::" + l.name());
                }
            }
            sigs.put(d, sig);
        }
        for (Map.Entry<Decl, Sig> e : sigs.entrySet()) {
            Sig sig = e.getValue();
            if (e.getKey() instanceof FunctionDecl f) {
                Ctx ctx = new Ctx(sig.ret, f.async(), sig.typeParams);
                Env env = new Env(null);
                for (int i = 0; i < f.params().size(); i++) {
                    env.define(f.params().get(i).name(), Scheme.mono(sig.params.get(i)), false);
                }
                checkBlock(f.body(), env, ctx);
                if (!ctx.sawValueReturn) {
                    expect(sig.ret, VJavaType.UNIT, f.pos(), "Rückgabetyp von '" + f.name() + "'");
                }
            } else {
                LetDecl l = (LetDecl) e.getKey();
                check(l.value(), sig.full, new Env(null), new Ctx(VJavaType.UNIT, false, Map.of()));
            }
        }
        level--;
        for (Map.Entry<Decl, Sig> e : sigs.entrySet()) {
            Decl d = e.getKey();
            boolean generalizable = d instanceof FunctionDecl
                    || (d instanceof LetDecl l && !l.mutable() && l.value() instanceof Lambda);
            String name = d instanceof FunctionDecl f ? f.name() : ((LetDecl) d).name();
            VJavaType t = e.getValue().full;
            globals.put(mod + "::" + name, generalizable ? generalize(t) : Scheme.mono(t));
        }
    }

    private record Sig(VJavaType full, List<VJavaType> params, VJavaType ret, Map<String, VJavaType> typeParams) {
    }

    // ---- Statements ----

    private static final class Ctx {
        private final VJavaType ret;
        private final boolean async;
        private final Map<String, VJavaType> typeParams;
        private boolean sawValueReturn;

        Ctx(VJavaType ret, boolean async, Map<String, VJavaType> typeParams) {
            this.ret = ret;
            this.async = async;
            this.typeParams = typeParams;
        }
    }

    private record Binding(Scheme scheme, boolean mutable) {
    }

    private static final class Env {
        private final Env parent;
        private final Map<String, Binding> map = new HashMap<>();

        Env(Env parent) {
            this.parent = parent;
        }

        void define(String name, Scheme scheme, boolean mutable) {
            map.put(name, new Binding(scheme, mutable));
        }

        Binding lookup(String name) {
            for (Env e = this; e != null; e = e.parent) {
                Binding b = e.map.get(name);
                if (b != null) {
                    return b;
                }
            }
            return null;
        }
    }

    private void checkBlock(List<Stmt> body, Env env, Ctx ctx) {
        for (Stmt s : body) {
            checkStmt(s, env, ctx);
        }
    }

    private void checkStmt(Stmt s, Env env, Ctx ctx) {
        switch (s) {
            case LetStmt l -> {
                allowedAwait = l.value() instanceof Await ? l.value() : null;
                if (l.type() != null) {
                    VJavaType t = resolveType(l.type(), ctx.typeParams);
                    check(l.value(), t, env, ctx);
                    env.define(l.name(), Scheme.mono(t), l.mutable());
                } else if (l.value() instanceof Lambda && !l.mutable()) {
                    level++;
                    VJavaType t = infer(l.value(), env, ctx);
                    level--;
                    env.define(l.name(), generalize(t), false);
                } else {
                    env.define(l.name(), Scheme.mono(infer(l.value(), env, ctx)), l.mutable());
                }
                allowedAwait = null;
            }
            case AssignStmt a -> {
                allowedAwait = a.value() instanceof Await ? a.value() : null;
                VJavaType target = assignTargetType(a.name(), env, a.pos());
                check(a.value(), target, env, ctx);
                allowedAwait = null;
            }
            case FieldAssignStmt fa -> {
                VJavaType tt = infer(fa.target(), env, ctx);
                FieldRes res = fieldOf(tt, fa.field(), fa.pos());
                if (res != null) {
                    if (!res.owner.mutable) {
                        error(Code.IMMUTABLE_ASSIGNMENT, "Feld '" + fa.field() + "' von '" + res.owner.display
                                + "' ist unveränderlich (nur 'struct'-Felder sind zuweisbar)", fa.pos());
                    }
                    check(fa.value(), res.type, env, ctx);
                } else {
                    infer(fa.value(), env, ctx);
                }
            }
            case ExprStmt es -> {
                allowedAwait = es.expr() instanceof Await ? es.expr() : null;
                infer(es.expr(), env, ctx);
                allowedAwait = null;
            }
            case ReturnStmt r -> {
                if (r.value() == null) {
                    expect(VJavaType.UNIT, ctx.ret, r.pos(), "return");
                } else {
                    ctx.sawValueReturn = true;
                    check(r.value(), ctx.ret, env, ctx);
                }
            }
            case IfStmt i -> {
                for (CondBranch b : i.branches()) {
                    check(b.condition(), VJavaType.BOOL, env, ctx);
                    checkBlock(b.body(), new Env(env), ctx);
                }
                checkBlock(i.elseBody(), new Env(env), ctx);
            }
            case WhileStmt w -> {
                check(w.condition(), VJavaType.BOOL, env, ctx);
                checkBlock(w.body(), new Env(env), ctx);
            }
        }
    }

    private VJavaType assignTargetType(String name, Env env, Pos pos) {
        Binding b = env.lookup(name);
        if (b != null) {
            if (!b.mutable) {
                error(Code.IMMUTABLE_ASSIGNMENT, "'" + name + "' ist unveränderlich (mit 'var' deklarieren)", pos);
            }
            return instantiate(b.scheme);
        }
        Lookup lk = module.lookupValue(name);
        if (lk.found()) {
            SymbolRef ref = lk.symbol();
            if (ref.kind() != SymbolKind.VALUE || !mutableGlobals.contains(ref.key())
                    || !ref.module().equals(module.name())) {
                error(Code.IMMUTABLE_ASSIGNMENT, "'" + name + "' ist nicht zuweisbar", pos);
            }
            return globalType(ref, pos);
        }
        error(Code.UNKNOWN_SYMBOL, "Unbekannte Variable '" + name + "'", pos);
        return fresh(Constraint.NONE);
    }

    // ---- Ausdrücke: Prüfmodus ----

    private void check(Expr e, VJavaType expected, Env env, Ctx ctx) {
        VJavaType exp = VJavaType.prune(expected);
        if (e instanceof Lambda lam && exp instanceof Fun f && f.params().size() == lam.params().size()) {
            Env inner = new Env(env);
            for (int i = 0; i < lam.params().size(); i++) {
                Param p = lam.params().get(i);
                VJavaType pt = f.params().get(i);
                if (p.type() != null) {
                    expect(resolveType(p.type(), ctx.typeParams), pt, p.pos(), "Lambda-Parameter '" + p.name() + "'");
                }
                inner.define(p.name(), Scheme.mono(pt), false);
            }
            check(lam.body(), f.result(), inner, new Ctx(f.result(), false, ctx.typeParams));
            exprTypes.put(e, exp);
            return;
        }
        if (e instanceof IfExpr ie) {
            check(ie.condition(), VJavaType.BOOL, env, ctx);
            check(ie.then(), exp, env, ctx);
            check(ie.otherwise(), exp, env, ctx);
            exprTypes.put(e, exp);
            return;
        }
        if (e instanceof Match m) {
            inferMatch(m, exp, env, ctx);
            exprTypes.put(e, exp);
            return;
        }
        VJavaType actual = infer(e, env, ctx);
        expect(actual, exp, e.pos(), null);
    }

    // ---- Ausdrücke: Synthesemodus ----

    private VJavaType infer(Expr e, Env env, Ctx ctx) {
        VJavaType t = inferRaw(e, env, ctx);
        exprTypes.put(e, t);
        return t;
    }

    private VJavaType inferRaw(Expr e, Env env, Ctx ctx) {
        return switch (e) {
            case IntLit ignored -> VJavaType.INT;
            case FloatLit ignored -> VJavaType.FLOAT;
            case StringLit ignored -> VJavaType.STRING;
            case BoolLit ignored -> VJavaType.BOOL;
            case UnitLit ignored -> VJavaType.UNIT;
            case Name n -> lookupValueType(n.name(), env, n.pos());
            case FieldAccess fa -> inferFieldAccess(fa, env, ctx);
            case Call c -> inferCall(c, env, ctx);
            case Lambda lam -> {
                Env inner = new Env(env);
                List<VJavaType> ps = new ArrayList<>();
                for (Param p : lam.params()) {
                    VJavaType pt = p.type() != null ? resolveType(p.type(), ctx.typeParams) : fresh(Constraint.NONE);
                    ps.add(pt);
                    inner.define(p.name(), Scheme.mono(pt), false);
                }
                VJavaType rt = fresh(Constraint.NONE);
                check(lam.body(), rt, inner, new Ctx(rt, false, ctx.typeParams));
                yield new Fun(ps, rt);
            }
            case Binary b -> inferBinary(b, env, ctx);
            case Unary u -> {
                if (u.op().equals("!")) {
                    check(u.operand(), VJavaType.BOOL, env, ctx);
                    yield VJavaType.BOOL;
                }
                VJavaType t = fresh(Constraint.NUMERIC);
                check(u.operand(), t, env, ctx);
                yield t;
            }
            case IfExpr ie -> {
                check(ie.condition(), VJavaType.BOOL, env, ctx);
                VJavaType t = infer(ie.then(), env, ctx);
                check(ie.otherwise(), t, env, ctx);
                yield t;
            }
            case Match m -> {
                VJavaType t = fresh(Constraint.NONE);
                inferMatch(m, t, env, ctx);
                yield t;
            }
            case Await a -> {
                if (!ctx.async) {
                    error(Code.AWAIT_OUTSIDE_ASYNC, "'await' ist nur in 'async def' erlaubt", a.pos());
                } else if (allowedAwait != a) {
                    error(Code.AWAIT_POSITION, "'await' ist nur als eigene Anweisung, als 'let x = await …' "
                            + "oder 'x = await …' erlaubt", a.pos());
                }
                allowedAwait = null;
                VJavaType t = fresh(Constraint.NONE);
                check(a.operand(), VJavaType.async(t), env, ctx);
                yield t;
            }
        };
    }

    private VJavaType inferBinary(Binary b, Env env, Ctx ctx) {
        switch (b.op()) {
            case "&&", "||" -> {
                check(b.left(), VJavaType.BOOL, env, ctx);
                check(b.right(), VJavaType.BOOL, env, ctx);
                return VJavaType.BOOL;
            }
            case "==", "!=" -> {
                VJavaType t = infer(b.left(), env, ctx);
                check(b.right(), t, env, ctx);
                return VJavaType.BOOL;
            }
            case "<", "<=", ">", ">=" -> {
                VJavaType t = fresh(Constraint.ORDERED);
                check(b.left(), t, env, ctx);
                check(b.right(), t, env, ctx);
                return VJavaType.BOOL;
            }
            case "+" -> {
                VJavaType t = fresh(Constraint.ADDABLE);
                check(b.left(), t, env, ctx);
                check(b.right(), t, env, ctx);
                return t;
            }
            default -> {
                VJavaType t = fresh(Constraint.NUMERIC);
                check(b.left(), t, env, ctx);
                check(b.right(), t, env, ctx);
                return t;
            }
        }
    }

    private VJavaType inferCall(Call c, Env env, Ctx ctx) {
        VJavaType callee = VJavaType.prune(infer(c.callee(), env, ctx));
        if (callee instanceof Var) {
            List<VJavaType> ps = new ArrayList<>();
            for (int i = 0; i < c.args().size(); i++) {
                ps.add(fresh(Constraint.NONE));
            }
            Fun f = new Fun(ps, fresh(Constraint.NONE));
            expect(callee, f, c.pos(), "Aufruf");
            callee = f;
        }
        if (!(callee instanceof Fun f)) {
            error(Code.TYPE_MISMATCH, "Typfehler: '" + VJavaType.show(callee) + "' ist keine Funktion", c.pos());
            for (Expr a : c.args()) {
                infer(a, env, ctx);
            }
            return fresh(Constraint.NONE);
        }
        if (f.params().size() != c.args().size()) {
            error(Code.ARITY_MISMATCH, "Erwartet " + f.params().size() + " Argument(e), gefunden "
                    + c.args().size(), c.pos());
            for (Expr a : c.args()) {
                infer(a, env, ctx);
            }
            return f.result();
        }
        for (int i = 0; i < c.args().size(); i++) {
            check(c.args().get(i), f.params().get(i), env, ctx);
        }
        return f.result();
    }

    private VJavaType inferFieldAccess(FieldAccess fa, Env env, Ctx ctx) {
        if (fa.target() instanceof Name n && env.lookup(n.name()) == null && module.isNamespace(n.name())) {
            exprTypes.put(fa.target(), VJavaType.UNIT);
            Lookup lk = module.lookupQualifiedValue(n.name(), fa.field());
            if (!lk.found()) {
                reportLookup(lk, n.name() + "." + fa.field(), fa.pos());
                return fresh(Constraint.NONE);
            }
            return globalType(lk.symbol(), fa.pos());
        }
        VJavaType tt = infer(fa.target(), env, ctx);
        FieldRes res = fieldOf(tt, fa.field(), fa.pos());
        return res != null ? res.type : fresh(Constraint.NONE);
    }

    private record FieldRes(VJavaType type, AdtInfo owner) {
    }

    private FieldRes fieldOf(VJavaType targetType, String field, Pos pos) {
        VJavaType tt = VJavaType.prune(targetType);
        if (tt instanceof Var) {
            List<AdtInfo> candidates = new ArrayList<>();
            for (AdtInfo info : adts.values()) {
                if (!info.isEnum && info.ctors.values().iterator().next().fieldNames.contains(field)) {
                    candidates.add(info);
                }
            }
            if (candidates.size() != 1) {
                error(candidates.isEmpty() ? Code.UNKNOWN_FIELD : Code.AMBIGUOUS_FIELD,
                        "Feld '" + field + "' kann keinem eindeutigen Typ zugeordnet werden (Annotation ergänzen)",
                        pos);
                return null;
            }
            AdtInfo info = candidates.get(0);
            List<VJavaType> args = new ArrayList<>();
            for (int i = 0; i < info.params.size(); i++) {
                args.add(fresh(Constraint.NONE));
            }
            expect(tt, info.type(args), pos, "Feldzugriff");
            tt = VJavaType.prune(tt);
        }
        if (tt instanceof Con c) {
            AdtInfo info = adts.get(c.id());
            if (info != null && !info.isEnum) {
                CtorInfo ctor = info.ctors.values().iterator().next();
                int idx = ctor.fieldNames.indexOf(field);
                if (idx >= 0) {
                    Map<Var, VJavaType> subst = new IdentityHashMap<>();
                    for (int i = 0; i < info.params.size(); i++) {
                        subst.put(info.params.get(i), c.args().get(i));
                    }
                    return new FieldRes(substitute(ctor.fieldTypes.get(idx), subst), info);
                }
            }
        }
        error(Code.UNKNOWN_FIELD, "Typ '" + VJavaType.show(tt) + "' hat kein Feld '" + field + "'", pos);
        return null;
    }

    private void inferMatch(Match m, VJavaType result, Env env, Ctx ctx) {
        VJavaType st = infer(m.scrutinee(), env, ctx);
        for (MatchArm arm : m.arms()) {
            Env armEnv = new Env(env);
            checkPattern(arm.pattern(), st, armEnv, ctx);
            check(arm.body(), result, armEnv, ctx);
        }
        checkExhaustive(m, st);
    }

    private void checkPattern(Pattern p, VJavaType t, Env env, Ctx ctx) {
        switch (p) {
            case WildcardPattern ignored -> {
            }
            case BindPattern b -> env.define(b.name(), Scheme.mono(t), false);
            case LiteralPattern l -> check(l.literal(), t, env, ctx);
            case CtorPattern c -> {
                CtorInfo ctor = lookupCtor(c.name(), c.pos());
                if (ctor == null) {
                    return;
                }
                Map<Var, VJavaType> subst = new IdentityHashMap<>();
                List<VJavaType> args = new ArrayList<>();
                for (Var v : ctor.owner.params) {
                    VJavaType f = fresh(Constraint.NONE);
                    subst.put(v, f);
                    args.add(f);
                }
                expect(ctor.owner.type(args), t, c.pos(), "Muster '" + c.name() + "'");
                if (c.args().size() != ctor.fieldTypes.size()) {
                    error(Code.ARITY_MISMATCH, "Muster '" + c.name() + "' erwartet " + ctor.fieldTypes.size()
                            + " Teilmuster, gefunden " + c.args().size(), c.pos());
                    return;
                }
                for (int i = 0; i < c.args().size(); i++) {
                    checkPattern(c.args().get(i), substitute(ctor.fieldTypes.get(i), subst), env, ctx);
                }
            }
        }
    }

    private CtorInfo lookupCtor(String name, Pos pos) {
        Lookup lk = module.lookupValue(name);
        if (lk.found() && (lk.symbol().kind() == SymbolKind.CONSTRUCTOR || lk.symbol().kind() == SymbolKind.VARIANT)) {
            SymbolRef ref = lk.symbol();
            AdtInfo owner = adts.get(ref.module() + "." + (ref.ownerType() != null ? ref.ownerType() : ref.name()));
            return owner != null ? owner.ctors.get(ref.name()) : null;
        }
        error(Code.UNKNOWN_SYMBOL, "Unbekannter Konstruktor '" + name + "'", pos);
        return null;
    }

    private void checkExhaustive(Match m, VJavaType scrutineeType) {
        Set<String> covered = new HashSet<>();
        for (MatchArm arm : m.arms()) {
            Pattern p = arm.pattern();
            if (p instanceof WildcardPattern || p instanceof BindPattern) {
                return;
            }
            if (p instanceof CtorPattern c && allIrrefutable(c.args())) {
                covered.add(c.name());
            }
            if (p instanceof LiteralPattern l && l.literal() instanceof BoolLit bl) {
                covered.add(String.valueOf(bl.value()));
            }
        }
        VJavaType st = VJavaType.prune(scrutineeType);
        if (st.equals(VJavaType.BOOL) && covered.contains("true") && covered.contains("false")) {
            return;
        }
        if (st instanceof Con c && adts.containsKey(c.id())) {
            AdtInfo info = adts.get(c.id());
            List<String> missing = new ArrayList<>();
            for (String ctor : info.ctors.keySet()) {
                if (!covered.contains(ctor)) {
                    missing.add(ctor);
                }
            }
            if (missing.isEmpty()) {
                return;
            }
            String msg = "match über '" + info.display + "' deckt nicht ab: " + String.join(", ", missing);
            if (info.sealed) {
                error(Code.NON_EXHAUSTIVE_MATCH, msg, m.pos());
            } else {
                diags.add(VJavaDiagnostic.warning(Code.NON_EXHAUSTIVE_MATCH, msg, m.pos()));
            }
            return;
        }
        diags.add(VJavaDiagnostic.warning(Code.NON_EXHAUSTIVE_MATCH,
                "match ohne '_'-Zweig ist möglicherweise nicht erschöpfend", m.pos()));
    }

    private boolean allIrrefutable(List<Pattern> patterns) {
        for (Pattern p : patterns) {
            if (p instanceof WildcardPattern || p instanceof BindPattern) {
                continue;
            }
            if (p instanceof CtorPattern c) {
                Lookup lk = module.lookupValue(c.name());
                if (lk.found() && lk.symbol().kind() == SymbolKind.CONSTRUCTOR && allIrrefutable(c.args())) {
                    continue;
                }
            }
            return false;
        }
        return true;
    }

    // ---- Namensauflösung ----

    private VJavaType lookupValueType(String name, Env env, Pos pos) {
        Binding b = env.lookup(name);
        if (b != null) {
            return instantiate(b.scheme);
        }
        Lookup lk = module.lookupValue(name);
        if (lk.found()) {
            return globalType(lk.symbol(), pos);
        }
        Scheme builtin = builtins.get(name);
        if (builtin != null) {
            return instantiate(builtin);
        }
        error(Code.UNKNOWN_SYMBOL, "Unbekannter Bezeichner '" + name + "'", pos);
        return fresh(Constraint.NONE);
    }

    private VJavaType globalType(SymbolRef ref, Pos pos) {
        switch (ref.kind()) {
            case CONSTRUCTOR, VARIANT -> {
                AdtInfo owner = adts.get(ref.module() + "." + (ref.ownerType() != null ? ref.ownerType()
                        : ref.name()));
                if (owner != null && owner.ctors.containsKey(ref.name())) {
                    return instantiate(owner.ctors.get(ref.name()).scheme());
                }
                return fresh(Constraint.NONE);
            }
            default -> {
                Scheme s = globals.get(ref.key());
                return s != null ? instantiate(s) : fresh(Constraint.NONE);
            }
        }
    }

    private void reportLookup(Lookup lk, String what, Pos pos) {
        Code code = lk.error() != null ? lk.error() : Code.UNKNOWN_SYMBOL;
        String msg = switch (code) {
            case SYMBOL_NOT_EXPORTED -> "Symbol '" + what + "' wird nicht exportiert";
            case UNKNOWN_MODULE -> "Unbekannter Namensraum in '" + what + "'";
            case UNKNOWN_TYPE -> "Unbekannter Typ '" + what + "'";
            default -> "Unbekanntes Symbol '" + what + "'";
        };
        error(code, msg, pos);
    }

    private VJavaType resolveType(TypeRef ref, Map<String, VJavaType> typeParams) {
        if (ref instanceof FunctionTypeRef f) {
            List<VJavaType> ps = new ArrayList<>();
            for (TypeRef p : f.params()) {
                ps.add(resolveType(p, typeParams));
            }
            return new Fun(ps, resolveType(f.result(), typeParams));
        }
        NamedTypeRef n = (NamedTypeRef) ref;
        List<VJavaType> args = new ArrayList<>();
        for (TypeRef a : n.args()) {
            args.add(resolveType(a, typeParams));
        }
        if (n.qualifier() == null) {
            VJavaType tp = typeParams.get(n.name());
            if (tp != null && args.isEmpty()) {
                return tp;
            }
            Con prim = switch (n.name()) {
                case "Int" -> VJavaType.INT;
                case "Float" -> VJavaType.FLOAT;
                case "Bool" -> VJavaType.BOOL;
                case "String" -> VJavaType.STRING;
                case "Unit" -> VJavaType.UNIT;
                default -> null;
            };
            if (prim != null) {
                return prim;
            }
            if (n.name().equals(VJavaType.ASYNC)) {
                if (args.size() != 1) {
                    error(Code.ARITY_MISMATCH, "Async erwartet genau ein Typargument", n.pos());
                    return fresh(Constraint.NONE);
                }
                return VJavaType.async(args.get(0));
            }
        }
        Lookup lk = n.qualifier() == null ? module.lookupType(n.name())
                : module.lookupQualifiedType(n.qualifier(), n.name());
        if (!lk.found()) {
            reportLookup(new Lookup(null, lk.error() == Code.UNKNOWN_SYMBOL ? Code.UNKNOWN_TYPE : lk.error()),
                    (n.qualifier() != null ? n.qualifier() + "." : "") + n.name(), n.pos());
            return fresh(Constraint.NONE);
        }
        AdtInfo info = adts.get(lk.symbol().module() + "." + lk.symbol().name());
        if (info == null) {
            return fresh(Constraint.NONE);
        }
        if (info.params.size() != args.size()) {
            error(Code.ARITY_MISMATCH, "Typ '" + n.name() + "' erwartet " + info.params.size()
                    + " Typargument(e), gefunden " + args.size(), n.pos());
            List<VJavaType> fixed = new ArrayList<>();
            for (int i = 0; i < info.params.size(); i++) {
                fixed.add(fresh(Constraint.NONE));
            }
            return info.type(fixed);
        }
        return info.type(args);
    }

    // ---- Unifikation & Generalisierung ----

    private Var fresh(Constraint c) {
        return new Var(nextVarId++, level, c);
    }

    private void expect(VJavaType actual, VJavaType expected, Pos pos, String context) {
        occursFailure = false;
        if (!unify(actual, expected)) {
            String where = context != null ? " (" + context + ")" : "";
            if (occursFailure) {
                error(Code.INFINITE_TYPE, "Unendlicher Typ: " + VJavaType.show(actual) + " = "
                        + VJavaType.show(expected) + where, pos);
            } else {
                error(Code.TYPE_MISMATCH, "Typfehler: erwartet " + VJavaType.show(expected) + ", gefunden "
                        + VJavaType.show(actual) + where, pos);
            }
        }
    }

    private boolean unify(VJavaType x, VJavaType y) {
        VJavaType a = VJavaType.prune(x);
        VJavaType b = VJavaType.prune(y);
        if (a == b) {
            return true;
        }
        if (a instanceof Var va) {
            return bindVar(va, b);
        }
        if (b instanceof Var vb) {
            return bindVar(vb, a);
        }
        if (a instanceof Con ca && b instanceof Con cb) {
            if (!ca.id().equals(cb.id()) || ca.args().size() != cb.args().size()) {
                return false;
            }
            for (int i = 0; i < ca.args().size(); i++) {
                if (!unify(ca.args().get(i), cb.args().get(i))) {
                    return false;
                }
            }
            return true;
        }
        if (a instanceof Fun fa && b instanceof Fun fb) {
            if (fa.params().size() != fb.params().size()) {
                return false;
            }
            for (int i = 0; i < fa.params().size(); i++) {
                if (!unify(fa.params().get(i), fb.params().get(i))) {
                    return false;
                }
            }
            return unify(fa.result(), fb.result());
        }
        return false;
    }

    private boolean bindVar(Var v, VJavaType t) {
        if (t instanceof Var tv) {
            tv.setConstraint(tv.constraint().merge(v.constraint()));
            tv.setLevel(Math.min(tv.level(), v.level()));
            v.bind(tv);
            return true;
        }
        if (occurs(v, t)) {
            occursFailure = true;
            return false;
        }
        if (v.constraint() != Constraint.NONE && !(t instanceof Con c && v.constraint().admits(c))) {
            return false;
        }
        adjustLevels(t, v.level());
        v.bind(t);
        return true;
    }

    private boolean occurs(Var v, VJavaType type) {
        VJavaType t = VJavaType.prune(type);
        if (t == v) {
            return true;
        }
        if (t instanceof Con c) {
            for (VJavaType a : c.args()) {
                if (occurs(v, a)) {
                    return true;
                }
            }
        } else if (t instanceof Fun f) {
            for (VJavaType p : f.params()) {
                if (occurs(v, p)) {
                    return true;
                }
            }
            return occurs(v, f.result());
        }
        return false;
    }

    private void adjustLevels(VJavaType type, int max) {
        VJavaType t = VJavaType.prune(type);
        if (t instanceof Var v) {
            if (v.level() > max) {
                v.setLevel(max);
            }
        } else if (t instanceof Con c) {
            for (VJavaType a : c.args()) {
                adjustLevels(a, max);
            }
        } else if (t instanceof Fun f) {
            for (VJavaType p : f.params()) {
                adjustLevels(p, max);
            }
            adjustLevels(f.result(), max);
        }
    }

    private Scheme generalize(VJavaType t) {
        Set<Var> vars = new LinkedHashSet<>();
        collectGeneralizable(t, vars);
        return new Scheme(new ArrayList<>(vars), t);
    }

    private void collectGeneralizable(VJavaType type, Set<Var> out) {
        VJavaType t = VJavaType.prune(type);
        if (t instanceof Var v) {
            if (v.level() > level) {
                out.add(v);
            }
        } else if (t instanceof Con c) {
            for (VJavaType a : c.args()) {
                collectGeneralizable(a, out);
            }
        } else if (t instanceof Fun f) {
            for (VJavaType p : f.params()) {
                collectGeneralizable(p, out);
            }
            collectGeneralizable(f.result(), out);
        }
    }

    private VJavaType instantiate(Scheme s) {
        if (s.quantified().isEmpty()) {
            return s.body();
        }
        Map<Var, VJavaType> subst = new IdentityHashMap<>();
        for (Var q : s.quantified()) {
            subst.put(q, fresh(q.constraint()));
        }
        return substitute(s.body(), subst);
    }

    private static VJavaType substitute(VJavaType type, Map<Var, VJavaType> subst) {
        VJavaType t = VJavaType.prune(type);
        if (t instanceof Var v) {
            VJavaType r = subst.get(v);
            return r != null ? r : v;
        }
        if (t instanceof Con c) {
            if (c.args().isEmpty()) {
                return c;
            }
            List<VJavaType> args = new ArrayList<>();
            for (VJavaType a : c.args()) {
                args.add(substitute(a, subst));
            }
            return new Con(c.id(), c.displayName(), args);
        }
        Fun f = (Fun) t;
        List<VJavaType> ps = new ArrayList<>();
        for (VJavaType p : f.params()) {
            ps.add(substitute(p, subst));
        }
        return new Fun(ps, substitute(f.result(), subst));
    }

    private void error(Code code, String message, Pos pos) {
        diags.add(VJavaDiagnostic.error(code, message, pos));
    }

    // ---- Abhängigkeitsanalyse (SCC nach Tarjan) ----

    private List<List<Decl>> valueSccs(List<Decl> decls) {
        Map<String, Decl> byName = new LinkedHashMap<>();
        for (Decl d : decls) {
            if (d instanceof FunctionDecl f) {
                byName.put(f.name(), d);
            } else if (d instanceof LetDecl l) {
                byName.put(l.name(), d);
            }
        }
        Map<Decl, Set<Decl>> edges = new LinkedHashMap<>();
        for (Decl d : byName.values()) {
            Set<String> refs = new HashSet<>();
            if (d instanceof FunctionDecl f) {
                for (Stmt s : f.body()) {
                    collectRefs(s, refs);
                }
            } else {
                collectRefs(((LetDecl) d).value(), refs);
            }
            Set<Decl> targets = new LinkedHashSet<>();
            for (String r : refs) {
                Decl t = byName.get(r);
                if (t != null) {
                    targets.add(t);
                }
            }
            edges.put(d, targets);
        }
        Tarjan tarjan = new Tarjan(edges);
        for (Decl d : byName.values()) {
            if (!tarjan.index.containsKey(d)) {
                tarjan.strongConnect(d);
            }
        }
        return tarjan.result;
    }

    private static final class Tarjan {
        private final Map<Decl, Set<Decl>> edges;
        private final Map<Decl, Integer> index = new IdentityHashMap<>();
        private final Map<Decl, Integer> low = new IdentityHashMap<>();
        private final Deque<Decl> stack = new ArrayDeque<>();
        private final Set<Decl> onStack = Collections.newSetFromMap(new IdentityHashMap<>());
        private final List<List<Decl>> result = new ArrayList<>();
        private int counter;

        Tarjan(Map<Decl, Set<Decl>> edges) {
            this.edges = edges;
        }

        void strongConnect(Decl v) {
            index.put(v, counter);
            low.put(v, counter);
            counter++;
            stack.push(v);
            onStack.add(v);
            for (Decl w : edges.get(v)) {
                if (!index.containsKey(w)) {
                    strongConnect(w);
                    low.put(v, Math.min(low.get(v), low.get(w)));
                } else if (onStack.contains(w)) {
                    low.put(v, Math.min(low.get(v), index.get(w)));
                }
            }
            if (low.get(v).equals(index.get(v))) {
                List<Decl> comp = new ArrayList<>();
                Decl w;
                do {
                    w = stack.pop();
                    onStack.remove(w);
                    comp.add(w);
                } while (w != v);
                Collections.reverse(comp);
                result.add(comp);
            }
        }
    }

    private static void collectRefs(Stmt s, Set<String> out) {
        switch (s) {
            case LetStmt l -> collectRefs(l.value(), out);
            case AssignStmt a -> {
                out.add(a.name());
                collectRefs(a.value(), out);
            }
            case FieldAssignStmt fa -> {
                collectRefs(fa.target(), out);
                collectRefs(fa.value(), out);
            }
            case ExprStmt es -> collectRefs(es.expr(), out);
            case ReturnStmt r -> {
                if (r.value() != null) {
                    collectRefs(r.value(), out);
                }
            }
            case IfStmt i -> {
                for (CondBranch b : i.branches()) {
                    collectRefs(b.condition(), out);
                    for (Stmt x : b.body()) {
                        collectRefs(x, out);
                    }
                }
                for (Stmt x : i.elseBody()) {
                    collectRefs(x, out);
                }
            }
            case WhileStmt w -> {
                collectRefs(w.condition(), out);
                for (Stmt x : w.body()) {
                    collectRefs(x, out);
                }
            }
        }
    }

    private static void collectRefs(Expr e, Set<String> out) {
        switch (e) {
            case Name n -> out.add(n.name());
            case FieldAccess fa -> collectRefs(fa.target(), out);
            case Call c -> {
                collectRefs(c.callee(), out);
                for (Expr a : c.args()) {
                    collectRefs(a, out);
                }
            }
            case Lambda l -> collectRefs(l.body(), out);
            case Binary b -> {
                collectRefs(b.left(), out);
                collectRefs(b.right(), out);
            }
            case Unary u -> collectRefs(u.operand(), out);
            case IfExpr i -> {
                collectRefs(i.condition(), out);
                collectRefs(i.then(), out);
                collectRefs(i.otherwise(), out);
            }
            case Match m -> {
                collectRefs(m.scrutinee(), out);
                for (MatchArm a : m.arms()) {
                    collectRefs(a.body(), out);
                }
            }
            case Await a -> collectRefs(a.operand(), out);
            default -> {
            }
        }
    }
}
