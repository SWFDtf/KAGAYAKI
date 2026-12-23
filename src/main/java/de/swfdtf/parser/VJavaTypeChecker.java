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
import de.swfdtf.parser.VJavaCoreAst.Elvis;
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
import de.swfdtf.parser.VJavaCoreAst.ImplDecl;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.ListPattern;
import de.swfdtf.parser.VJavaCoreAst.LiteralPattern;
import de.swfdtf.parser.VJavaCoreAst.LocalFunStmt;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.MethodSig;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.NewtypeDecl;
import de.swfdtf.parser.VJavaCoreAst.NullLit;
import de.swfdtf.parser.VJavaCoreAst.NullableTypeRef;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.Pattern;
import de.swfdtf.parser.VJavaCoreAst.Pos;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.RecordKind;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.SafeFieldAccess;
import de.swfdtf.parser.VJavaCoreAst.SelectArm;
import de.swfdtf.parser.VJavaCoreAst.SelectKind;
import de.swfdtf.parser.VJavaCoreAst.SelectStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.StringLit;
import de.swfdtf.parser.VJavaCoreAst.TaskScopeStmt;
import de.swfdtf.parser.VJavaCoreAst.TraitDecl;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.TuplePattern;
import de.swfdtf.parser.VJavaCoreAst.TupleTypeRef;
import de.swfdtf.parser.VJavaCoreAst.TypeAliasDecl;
import de.swfdtf.parser.VJavaCoreAst.TypeParam;
import de.swfdtf.parser.VJavaCoreAst.TypePattern;
import de.swfdtf.parser.VJavaCoreAst.TypeRef;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.UnionTypeRef;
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
            "print", "str", "toFloat", "toInt", "sqrt", "frame", "sleep", "trace", "map", "filter", "fold",
            "channel", "send", "recv", "close", "spawn", "cancel", "cancel_task", "is_cancelled", "await_all",
            "await_race", "take", "$map", "$filter", "atan2", "__contract", "__refine", "__nonEmpty");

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
    private String boundViolation;
    private final Map<String, TraitInfo> traits = new LinkedHashMap<>();
    private final Map<String, Set<String>> implementors = new HashMap<>();
    private final Map<String, Map<String, Fun>> implMethods = new HashMap<>();
    private final Map<String, Map<String, String>> methodOwners = new HashMap<>();
    private final Map<String, LinkedModule> modulesByName = new HashMap<>();
    private final Map<String, VJavaType> newtypeUnderlying = new HashMap<>();
    private final Set<String> newtypeIds = new HashSet<>();
    private final Set<FieldAccess> methodRefs = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<ImplDecl, Con> implTargets = new IdentityHashMap<>();
    private final Map<TypePattern, VJavaType> typePatternTypes = new IdentityHashMap<>();
    private final Deque<String> aliasStack = new ArrayDeque<>();
    private final Map<MethodSig, Fun> implMethodTypes = new IdentityHashMap<>();

    private VJavaTypeChecker() {
        Var a = new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE);
        builtins.put("print", new Scheme(List.of(a), new Fun(List.of(a), VJavaType.UNIT)));
        Var b = new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE);
        builtins.put("str", new Scheme(List.of(b), new Fun(List.of(b), VJavaType.STRING)));
        builtins.put("toFloat", Scheme.mono(new Fun(List.of(VJavaType.INT), VJavaType.FLOAT)));
        builtins.put("toInt", Scheme.mono(new Fun(List.of(VJavaType.FLOAT), VJavaType.INT)));
        builtins.put("sqrt", Scheme.mono(new Fun(List.of(VJavaType.FLOAT), VJavaType.FLOAT)));
        builtins.put("atan2", Scheme.mono(new Fun(List.of(VJavaType.FLOAT, VJavaType.FLOAT), VJavaType.FLOAT)));
        builtins.put("__contract", Scheme.mono(new Fun(
                List.of(VJavaType.BOOL, VJavaType.STRING, VJavaType.STRING, VJavaType.INT), VJavaType.UNIT)));
        builtins.put("__refine", Scheme.mono(new Fun(List.of(VJavaType.INT, VJavaType.INT, VJavaType.INT,
                VJavaType.STRING, VJavaType.INT), VJavaType.INT)));
        Var n = new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE);
        builtins.put("__nonEmpty", new Scheme(List.of(n), new Fun(List.of(VJavaType.list(n)), VJavaType.list(n))));
        builtins.put("frame", Scheme.mono(new Fun(List.of(), VJavaType.async(VJavaType.FLOAT))));
        builtins.put("sleep", Scheme.mono(new Fun(List.of(VJavaType.FLOAT), VJavaType.async(VJavaType.UNIT))));
        builtins.put("trace", Scheme.mono(new Fun(List.of(VJavaType.INT), VJavaType.UNIT)));
        registerConcurrencyBuiltins();
    }

    /** Typschemata der Higher-Order-Funktionen ({@code #1031}) sowie der Kanal- und Task-Builtins. */
    private void registerConcurrencyBuiltins() {
        Var a = generic();
        Var b = generic();
        builtins.put("map", new Scheme(List.of(a, b), new Fun(
                List.of(VJavaType.list(a), new Fun(List.of(a), b)), VJavaType.list(b))));
        Var c = generic();
        builtins.put("filter", new Scheme(List.of(c), new Fun(
                List.of(VJavaType.list(c), new Fun(List.of(c), VJavaType.BOOL)), VJavaType.list(c))));
        Var d = generic();
        Var e = generic();
        builtins.put("fold", new Scheme(List.of(d, e), new Fun(
                List.of(VJavaType.list(e), d, new Fun(List.of(d, e), d)), d)));
        Var f = generic();
        builtins.put("channel", new Scheme(List.of(f), new Fun(List.of(VJavaType.INT), VJavaType.channel(f))));
        Var g = generic();
        builtins.put("send", new Scheme(List.of(g), new Fun(List.of(VJavaType.channel(g), g),
                VJavaType.async(VJavaType.UNIT))));
        Var h = generic();
        builtins.put("recv", new Scheme(List.of(h), new Fun(List.of(VJavaType.channel(h)),
                VJavaType.async(VJavaType.nullable(h)))));
        Var i = generic();
        builtins.put("close", new Scheme(List.of(i), new Fun(List.of(VJavaType.channel(i)), VJavaType.UNIT)));
        Var j = generic();
        builtins.put("spawn", new Scheme(List.of(j), new Fun(List.of(VJavaType.TASK_SCOPE, VJavaType.async(j)),
                VJavaType.async(j))));
        builtins.put("cancel", Scheme.mono(new Fun(List.of(VJavaType.TASK_SCOPE), VJavaType.UNIT)));
        Var k = generic();
        builtins.put("cancel_task", new Scheme(List.of(k), new Fun(List.of(VJavaType.async(k)), VJavaType.UNIT)));
        Var l = generic();
        builtins.put("is_cancelled", new Scheme(List.of(l), new Fun(List.of(VJavaType.async(l)), VJavaType.BOOL)));
        Var m = generic();
        builtins.put("await_all", new Scheme(List.of(m), new Fun(List.of(VJavaType.list(VJavaType.async(m))),
                VJavaType.async(VJavaType.list(m)))));
        builtins.put("$map", builtins.get("map"));
        builtins.put("$filter", builtins.get("filter"));
        Var o = generic();
        builtins.put("take", new Scheme(List.of(o), new Fun(
                List.of(new Con("Gen", "Gen", List.of(o)), VJavaType.INT), VJavaType.list(o))));
        Var n = generic();
        builtins.put("await_race", new Scheme(List.of(n), new Fun(List.of(VJavaType.list(VJavaType.async(n))),
                VJavaType.async(n))));
    }

    private Var generic() {
        return new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE);
    }

    // ---- Öffentliche API ----

    /** Ergebnis der Typprüfung. */
    public static final class Result {
        private final List<VJavaDiagnostic> diagnostics;
        private final Map<String, Scheme> globals;
        private final Map<Expr, VJavaType> exprTypes;
        private final LinkResult link;
        private final VJavaTypeChecker meta;

        Result(List<VJavaDiagnostic> diagnostics, Map<String, Scheme> globals, Map<Expr, VJavaType> exprTypes,
               LinkResult link, VJavaTypeChecker meta) {
            this.diagnostics = List.copyOf(diagnostics);
            this.globals = Collections.unmodifiableMap(globals);
            this.exprTypes = exprTypes;
            this.link = link;
            this.meta = meta;
        }

        /**
         * Prüft, ob ein Feldzugriff eine über {@code impl}/Trait aufgelöste Methode bezeichnet ({@code #1037}).
         *
         * @param access Feldzugriff (Identität)
         * @return {@code true} bei Methodenreferenz
         */
        public boolean isMethodRef(FieldAccess access) {
            return meta.methodRefs.contains(access);
        }

        /**
         * Liefert die Typkennung des Zieltyps eines {@code impl}-Blocks ({@code #1037}).
         *
         * @param impl {@code impl}-Deklaration (Identität)
         * @return Typkennung ({@code Int}, {@code modul.Name}, …) oder {@code null}, wenn der Block verworfen wurde
         */
        public String implTarget(ImplDecl impl) {
            Con c = meta.implTargets.get(impl);
            return c == null ? null : c.id();
        }

        /**
         * Prüft, ob eine Typkennung ein {@code newtype} bezeichnet ({@code #1036}).
         *
         * @param typeId Typkennung ({@code modul.Name})
         * @return {@code true} bei Newtype
         */
        public boolean isNewtype(String typeId) {
            return meta.newtypeIds.contains(typeId);
        }

        /**
         * Liefert den zugrunde liegenden Typ eines {@code newtype} ({@code #1036}).
         *
         * @param typeId Typkennung ({@code modul.Name})
         * @return Grundtyp oder {@code null}
         */
        public VJavaType newtypeUnderlying(String typeId) {
            VJavaType t = meta.newtypeUnderlying.get(typeId);
            return t == null ? null : VJavaType.resolve(t);
        }

        /**
         * Liefert den aufgelösten Typ eines Typmusters {@code x: T} ({@code #1036}).
         *
         * @param pattern Typmuster (Identität)
         * @return Typ oder {@code null}
         */
        public VJavaType typePatternType(TypePattern pattern) {
            VJavaType t = meta.typePatternTypes.get(pattern);
            return t == null ? null : VJavaType.resolve(t);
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
        tc.registerPrelude();
        tc.diags.addAll(linked.diagnostics());
        for (LinkedModule m : linked.modules()) {
            tc.modulesByName.put(m.name(), m);
        }
        for (LinkedModule m : linked.modules()) {
            tc.checkModule(m);
        }
        tc.diags.addAll(VJavaSemanticChecks.run(linked));
        return new Result(tc.diags, tc.globals, tc.exprTypes, linked, tc);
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
        declareTraits(mod, decls);
        Map<String, AdtInfo> local = new LinkedHashMap<>();
        for (Decl d : decls) {
            if (d instanceof RecordDecl r) {
                AdtInfo info = new AdtInfo(mod + "." + r.name(), r.name(), false, r.kind() == RecordKind.STRUCT,
                        false);
                addTypeParams(info, r.typeParamDecls());
                local.put(r.name(), info);
                adts.put(info.id, info);
            } else if (d instanceof EnumDecl e) {
                AdtInfo info = new AdtInfo(mod + "." + e.name(), e.name(), true, false, e.sealed());
                addTypeParams(info, e.typeParamDecls());
                local.put(e.name(), info);
                adts.put(info.id, info);
            }
        }
        for (Decl d : decls) {
            if (d instanceof NewtypeDecl nd) {
                newtypeIds.add(mod + "." + nd.name());
            }
        }
        for (Decl d : decls) {
            if (d instanceof NewtypeDecl nd) {
                newtypeUnderlying.put(mod + "." + nd.name(), resolveType(nd.underlying(), Map.of()));
            }
        }
        registerTraitMethods(mod, decls);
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
        registerImpls(decls);
        for (List<Decl> scc : valueSccs(decls)) {
            checkScc(mod, scc);
        }
        checkMethodBodies(decls);
    }

    private void addTypeParams(AdtInfo info, List<TypeParam> decls) {
        for (TypeParam tp : decls) {
            Var v = new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE);
            addBounds(v, tp);
            info.params.add(v);
        }
    }

    /** Hängt die deklarierten Trait-Schranken an eine Typparameter-Variable (unbekannte Traits sind Fehler). */
    private void addBounds(Var v, TypeParam tp) {
        for (String bound : tp.bounds()) {
            TraitInfo t = findTrait(bound);
            if (t == null) {
                error(Code.UNKNOWN_TYPE, "Unbekannte Trait-Schranke '" + bound + "' für Typparameter '"
                        + tp.name() + "'", tp.pos());
            } else {
                v.addBound(t.id);
            }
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
                for (TypeParam tp : f.typeParamDecls()) {
                    Var tv = fresh(Constraint.NONE);
                    addBounds(tv, tp);
                    tps.put(tp.name(), tv);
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
                if (f.hasAnnotation("tailrec")) {
                    checkTailrec(f);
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

    // ---- @tailrec ----

    /** Jeder rekursive Aufruf einer {@code @tailrec}-Funktion muss in Endposition stehen ({@code #1035}). */
    private void checkTailrec(FunctionDecl f) {
        if (f.async()) {
            error(Code.INVALID_TAILREC, "@tailrec ist für 'async def' nicht erlaubt ('" + f.name() + "')", f.pos());
            return;
        }
        Set<Call> tail = tailCalls(f);
        for (Call c : selfCalls(f)) {
            if (!tail.contains(c)) {
                error(Code.INVALID_TAILREC, "Rekursiver Aufruf von '" + f.name()
                        + "' steht nicht in Endposition (@tailrec erlaubt nur 'return " + f.name() + "(…)')",
                        c.pos());
            }
        }
    }

    /**
     * Ermittelt die Selbstaufrufe in Endposition: {@code return f(…)}, auch als Zweig eines {@code if}-Ausdrucks
     * oder {@code match}.
     *
     * @param fd Funktion
     * @return Aufrufe in Endposition (Identität)
     */
    static Set<Call> tailCalls(FunctionDecl fd) {
        Set<Call> out = Collections.newSetFromMap(new IdentityHashMap<>());
        collectTail(fd.body(), fd.name(), out);
        return out;
    }

    private static void collectTail(List<Stmt> body, String self, Set<Call> out) {
        for (Stmt s : body) {
            switch (s) {
                case ReturnStmt r -> {
                    if (r.value() != null) {
                        tailExpr(r.value(), self, out);
                    }
                }
                case IfStmt i -> {
                    for (CondBranch b : i.branches()) {
                        collectTail(b.body(), self, out);
                    }
                    collectTail(i.elseBody(), self, out);
                }
                case WhileStmt w -> collectTail(w.body(), self, out);
                default -> {
                }
            }
        }
    }

    private static void tailExpr(Expr e, String self, Set<Call> out) {
        switch (e) {
            case Call c when isSelfCall(c, self) -> out.add(c);
            case IfExpr i -> {
                tailExpr(i.then(), self, out);
                tailExpr(i.otherwise(), self, out);
            }
            case Match m -> {
                for (MatchArm a : m.arms()) {
                    tailExpr(a.body(), self, out);
                }
            }
            default -> {
            }
        }
    }

    /**
     * Prüft, ob ein Aufruf die Funktion {@code self} direkt aufruft.
     *
     * @param c    Aufruf
     * @param self Funktionsname
     * @return {@code true} bei {@code self(…)}
     */
    static boolean isSelfCall(Call c, String self) {
        return c.callee() instanceof Name n && n.name().equals(self);
    }

    private static List<Call> selfCalls(FunctionDecl f) {
        List<Call> out = new ArrayList<>();
        for (Stmt s : f.body()) {
            walkCalls(s, f.name(), out);
        }
        return out;
    }

    private static void walkCalls(Stmt s, String self, List<Call> out) {
        switch (s) {
            case LetStmt l -> walkCalls(l.value(), self, out);
            case AssignStmt a -> walkCalls(a.value(), self, out);
            case FieldAssignStmt fa -> {
                walkCalls(fa.target(), self, out);
                walkCalls(fa.value(), self, out);
            }
            case ExprStmt es -> walkCalls(es.expr(), self, out);
            case ReturnStmt r -> {
                if (r.value() != null) {
                    walkCalls(r.value(), self, out);
                }
            }
            case IfStmt i -> {
                for (CondBranch b : i.branches()) {
                    walkCalls(b.condition(), self, out);
                    b.body().forEach(x -> walkCalls(x, self, out));
                }
                i.elseBody().forEach(x -> walkCalls(x, self, out));
            }
            case WhileStmt w -> {
                walkCalls(w.condition(), self, out);
                w.body().forEach(x -> walkCalls(x, self, out));
            }
            case LocalFunStmt lf -> lf.decl().body().forEach(x -> walkCalls(x, self, out));
            case SelectStmt sel -> {
                for (SelectArm arm : sel.arms()) {
                    walkCalls(arm.channel(), self, out);
                    if (arm.value() != null) {
                        walkCalls(arm.value(), self, out);
                    }
                    arm.body().forEach(x -> walkCalls(x, self, out));
                }
                if (sel.elseBody() != null) {
                    sel.elseBody().forEach(x -> walkCalls(x, self, out));
                }
            }
            case TaskScopeStmt ts -> ts.body().forEach(x -> walkCalls(x, self, out));
        }
    }

    private static void walkCalls(Expr e, String self, List<Call> out) {
        switch (e) {
            case Call c -> {
                if (isSelfCall(c, self)) {
                    out.add(c);
                }
                walkCalls(c.callee(), self, out);
                c.args().forEach(a -> walkCalls(a, self, out));
            }
            case FieldAccess fa -> walkCalls(fa.target(), self, out);
            case SafeFieldAccess sa -> walkCalls(sa.target(), self, out);
            case Lambda l -> walkCalls(l.body(), self, out);
            case Binary b -> {
                walkCalls(b.left(), self, out);
                walkCalls(b.right(), self, out);
            }
            case Unary u -> walkCalls(u.operand(), self, out);
            case IfExpr i -> {
                walkCalls(i.condition(), self, out);
                walkCalls(i.then(), self, out);
                walkCalls(i.otherwise(), self, out);
            }
            case Match m -> {
                walkCalls(m.scrutinee(), self, out);
                for (MatchArm a : m.arms()) {
                    if (a.guard() != null) {
                        walkCalls(a.guard(), self, out);
                    }
                    walkCalls(a.body(), self, out);
                }
            }
            case Await a -> walkCalls(a.operand(), self, out);
            case Elvis el -> {
                walkCalls(el.left(), self, out);
                walkCalls(el.right(), self, out);
            }
            case TupleLit tl -> tl.items().forEach(x -> walkCalls(x, self, out));
            case ListLit ll -> ll.items().forEach(x -> walkCalls(x, self, out));
            default -> {
            }
        }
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
                    boolean generator = VJavaType.prune(ctx.ret) instanceof Con gen && gen.id().equals("Gen");
                    if (!generator) {
                        expect(VJavaType.UNIT, ctx.ret, r.pos(), "return");
                    }
                } else {
                    ctx.sawValueReturn = true;
                    check(r.value(), ctx.ret, env, ctx);
                }
            }
            case IfStmt i -> {
                Env cur = env;
                for (CondBranch b : i.branches()) {
                    check(b.condition(), VJavaType.BOOL, cur, ctx);
                    checkBlock(b.body(), new Env(narrow(cur, nonNull(b.condition(), true))), ctx);
                    cur = narrow(cur, nonNull(b.condition(), false));
                }
                checkBlock(i.elseBody(), new Env(cur), ctx);
                if (i.elseBody().isEmpty() && i.branches().stream().allMatch(b -> terminates(b.body()))) {
                    // 'if x == null: return …' → danach ist x nicht null
                    Set<String> after = new LinkedHashSet<>();
                    for (CondBranch b : i.branches()) {
                        after.addAll(nonNull(b.condition(), false));
                    }
                    narrowInPlace(env, after);
                }
            }
            case WhileStmt w -> {
                check(w.condition(), VJavaType.BOOL, env, ctx);
                checkBlock(w.body(), new Env(env), ctx);
            }
            case LocalFunStmt lf -> checkLocalFunction(lf.decl(), env, ctx);
            case SelectStmt sel -> {
                if (!ctx.async) {
                    error(Code.AWAIT_OUTSIDE_ASYNC, "'select' ist nur in 'async def' erlaubt", sel.pos());
                }
                for (SelectArm arm : sel.arms()) {
                    VJavaType elem = fresh(Constraint.NONE);
                    check(arm.channel(), VJavaType.channel(elem), env, ctx);
                    Env armEnv = new Env(env);
                    if (arm.kind() == SelectKind.SEND) {
                        check(arm.value(), elem, env, ctx);
                    } else if (arm.bind() != null) {
                        armEnv.define(arm.bind(), Scheme.mono(VJavaType.nullable(elem)), false);
                    }
                    checkBlock(arm.body(), armEnv, ctx);
                }
                if (sel.elseBody() != null) {
                    checkBlock(sel.elseBody(), new Env(env), ctx);
                }
            }
            case TaskScopeStmt ts -> {
                if (!ctx.async) {
                    error(Code.AWAIT_OUTSIDE_ASYNC, "'task_scope' ist nur in 'async def' erlaubt", ts.pos());
                }
                Env inner = new Env(env);
                inner.define(ts.name(), Scheme.mono(VJavaType.TASK_SCOPE), false);
                checkBlock(ts.body(), inner, ctx);
            }
        }
    }

    /** Lokale Funktion: monomorph (rekursiv nutzbar), ihr Rumpf sieht und verändert Variablen der Umgebung. */
    private void checkLocalFunction(FunctionDecl fd, Env env, Ctx ctx) {
        Map<String, VJavaType> tps = new HashMap<>(ctx.typeParams);
        for (TypeParam tp : fd.typeParamDecls()) {
            Var tv = fresh(Constraint.NONE);
            addBounds(tv, tp);
            tps.put(tp.name(), tv);
        }
        List<VJavaType> ps = new ArrayList<>();
        for (Param p : fd.params()) {
            ps.add(p.type() != null ? resolveType(p.type(), tps) : fresh(Constraint.NONE));
        }
        VJavaType ret = fd.returnType() != null ? resolveType(fd.returnType(), tps) : fresh(Constraint.NONE);
        env.define(fd.name(), Scheme.mono(new Fun(ps, ret)), false);
        Env inner = new Env(env);
        for (int i = 0; i < fd.params().size(); i++) {
            inner.define(fd.params().get(i).name(), Scheme.mono(ps.get(i)), false);
        }
        Ctx local = new Ctx(ret, false, tps);
        checkBlock(fd.body(), inner, local);
        if (!local.sawValueReturn) {
            expect(ret, VJavaType.UNIT, fd.pos(), "Rückgabetyp von '" + fd.name() + "'");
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
            check(ie.then(), exp, narrow(env, nonNull(ie.condition(), true)), ctx);
            check(ie.otherwise(), exp, narrow(env, nonNull(ie.condition(), false)), ctx);
            exprTypes.put(e, exp);
            return;
        }
        if (e instanceof Match m) {
            inferMatch(m, exp, env, ctx);
            exprTypes.put(e, exp);
            return;
        }
        VJavaType actual = infer(e, env, ctx);
        VJavaType pa = VJavaType.prune(actual);
        if (VJavaType.isNullable(exp) && !VJavaType.isNullable(pa) && !(pa instanceof Var)) {
            // T lässt sich implizit zu T? erweitern (nie umgekehrt)
            expect(pa, ((Con) exp).args().get(0), e.pos(), null);
            return;
        }
        if (VJavaType.isUnion(exp) && !(pa instanceof Var)) {
            // ein Mitgliedstyp (oder eine Teilmenge der Mitglieder) lässt sich implizit zur Union erweitern
            if (VJavaType.isUnion(pa)) {
                for (VJavaType member : ((Con) pa).args()) {
                    if (unionMember(exp, member) == null) {
                        error(Code.TYPE_MISMATCH, "Typfehler: erwartet " + VJavaType.show(exp) + ", gefunden "
                                + VJavaType.show(pa), e.pos());
                        return;
                    }
                }
                return;
            }
            VJavaType member = unionMember(exp, pa);
            if (member != null) {
                expect(pa, member, e.pos(), null);
                return;
            }
        }
        expect(actual, exp, e.pos(), null);
    }

    /** Mitglied der Union, das zum Typ passt (gleicher Konstruktor bzw. Funktionstyp), sonst {@code null}. */
    private static VJavaType unionMember(VJavaType union, VJavaType actual) {
        VJavaType a = VJavaType.prune(actual);
        for (VJavaType m : ((Con) VJavaType.prune(union)).args()) {
            VJavaType pm = VJavaType.prune(m);
            if (pm instanceof Con mc && a instanceof Con ac && mc.id().equals(ac.id())
                    && (mc.args().size() == ac.args().size())) {
                return m;
            }
            if (pm instanceof Fun && a instanceof Fun) {
                return m;
            }
        }
        return null;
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
            case StringLit s -> s.constant() == null ? VJavaType.STRING : VJavaQuasiQuotes.typeOf(s.constant());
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
                VJavaType t = infer(ie.then(), narrow(env, nonNull(ie.condition(), true)), ctx);
                check(ie.otherwise(), t, narrow(env, nonNull(ie.condition(), false)), ctx);
                yield t;
            }
            case NullLit ignored -> VJavaType.nullable(fresh(Constraint.NONE));
            case SafeFieldAccess sa -> {
                VJavaType tt = VJavaType.prune(infer(sa.target(), env, ctx));
                VJavaType inner = VJavaType.isNullable(tt) ? ((Con) tt).args().get(0) : tt;
                FieldRes res = fieldOf(inner, sa.field(), sa.pos());
                yield res != null ? VJavaType.nullable(res.type) : fresh(Constraint.NONE);
            }
            case Elvis el -> inferElvis(el, env, ctx);
            case TupleLit tl -> {
                List<VJavaType> items = new ArrayList<>();
                for (Expr item : tl.items()) {
                    items.add(infer(item, env, ctx));
                }
                yield VJavaType.tuple(items);
            }
            case ListLit ll -> {
                VJavaType elem = fresh(Constraint.NONE);
                for (Expr item : ll.items()) {
                    check(item, elem, env, ctx);
                }
                yield VJavaType.list(elem);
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
                // Smart Cast: rechts von '&&' gilt 'x != null', rechts von '||' gilt 'x == null'
                check(b.right(), VJavaType.BOOL, narrow(env, nonNull(b.left(), b.op().equals("&&"))), ctx);
                return VJavaType.BOOL;
            }
            case "==", "!=" -> {
                if (b.left() instanceof NullLit || b.right() instanceof NullLit) {
                    infer(b.left(), env, ctx);
                    infer(b.right(), env, ctx);
                    return VJavaType.BOOL;
                }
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
        if (c.callee() instanceof Name n && n.name().equals(VJavaCoreDesugarer.INVALID_TRY)) {
            error(Code.INVALID_TRY_OPERATOR, "'?' ist nur in Funktionen mit Rückgabetyp Result oder Option "
                    + "erlaubt, und dort nur als zuerst ausgewerteter Teil einer Anweisung", c.pos());
            infer(c.args().get(0), env, ctx);
            exprTypes.put(c.callee(), VJavaType.UNIT);
            return fresh(Constraint.NONE);
        }
        if (c.callee() instanceof Name n && n.name().equals("$yield")) {
            if (VJavaType.prune(ctx.ret) instanceof Con gen && gen.id().equals("Gen")) {
                check(c.args().get(0), gen.args().get(0), env, ctx);
                ctx.sawValueReturn = true;
            } else {
                error(Code.TYPE_MISMATCH, "'yield' ist nur in 'gen fn' erlaubt", c.pos());
                infer(c.args().get(0), env, ctx);
            }
            exprTypes.put(c.callee(), VJavaType.UNIT);
            return VJavaType.UNIT;
        }
        VJavaType callee = VJavaType.prune(infer(c.callee(), env, ctx));
        if (VJavaType.isNullable(callee)) {
            error(Code.NULLABLE_DEREF, "Aufruf eines Werts vom Typ '" + VJavaType.show(callee)
                    + "' ohne Null-Prüfung", c.pos());
            callee = VJavaType.prune(((Con) callee).args().get(0));
        }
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
        VJavaType tt = VJavaType.prune(infer(fa.target(), env, ctx));
        if (VJavaType.isNullable(tt)) {
            nullableDeref(tt, fa.field(), fa.pos());
            tt = VJavaType.prune(((Con) tt).args().get(0));
        }
        if (tt instanceof Con nc && fa.field().equals("value") && newtypeUnderlying.containsKey(nc.id())) {
            return newtypeUnderlying.get(nc.id());
        }
        Fun method = methodOf(tt, fa.field());
        if (method != null) {
            methodRefs.add(fa);
            return method;
        }
        FieldRes res = fieldOf(tt, fa.field(), fa.pos());
        return res != null ? res.type : fresh(Constraint.NONE);
    }

    private void nullableDeref(VJavaType nullableType, String member, Pos pos) {
        error(Code.NULLABLE_DEREF, "Zugriff auf '." + member + "' von '" + VJavaType.show(nullableType)
                + "' ohne Null-Prüfung (mit '?.', '?:' oder 'if x != null:' absichern)", pos);
    }

    private VJavaType inferElvis(Elvis el, Env env, Ctx ctx) {
        VJavaType lt = VJavaType.prune(infer(el.left(), env, ctx));
        if (lt instanceof Var) {
            expect(lt, VJavaType.nullable(fresh(Constraint.NONE)), el.pos(), "Elvis-Operator");
            lt = VJavaType.prune(lt);
        }
        if (!VJavaType.isNullable(lt)) {
            check(el.right(), lt, env, ctx);
            return lt;
        }
        VJavaType inner = ((Con) lt).args().get(0);
        VJavaType rt = VJavaType.prune(infer(el.right(), env, ctx));
        if (VJavaType.isNullable(rt)) {
            expect(((Con) rt).args().get(0), inner, el.right().pos(), "Elvis-Operator");
            return rt;
        }
        expect(rt, inner, el.right().pos(), "Elvis-Operator");
        return inner;
    }

    private record FieldRes(VJavaType type, AdtInfo owner) {
    }

    private FieldRes fieldOf(VJavaType targetType, String field, Pos pos) {
        VJavaType tt = VJavaType.prune(targetType);
        if (VJavaType.isNullable(tt)) {
            nullableDeref(tt, field, pos);
            tt = VJavaType.prune(((Con) tt).args().get(0));
        }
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
            Env bodyEnv = armEnv;
            if (arm.guard() != null) {
                check(arm.guard(), VJavaType.BOOL, armEnv, ctx);
                bodyEnv = narrow(armEnv, nonNull(arm.guard(), true));
            }
            check(arm.body(), result, bodyEnv, ctx);
        }
        checkExhaustive(m, st);
    }

    private void checkPattern(Pattern p, VJavaType t, Env env, Ctx ctx) {
        switch (p) {
            case WildcardPattern ignored -> {
            }
            case BindPattern b -> env.define(b.name(), Scheme.mono(t), false);
            case LiteralPattern l -> check(l.literal(), t, env, ctx);
            case TuplePattern tp -> {
                List<VJavaType> items = new ArrayList<>();
                for (int i = 0; i < tp.items().size(); i++) {
                    items.add(fresh(Constraint.NONE));
                }
                expect(VJavaType.tuple(items), t, tp.pos(), "Tupelmuster");
                for (int i = 0; i < tp.items().size(); i++) {
                    checkPattern(tp.items().get(i), items.get(i), env, ctx);
                }
            }
            case ListPattern lp -> {
                VJavaType elem = fresh(Constraint.NONE);
                expect(VJavaType.list(elem), t, lp.pos(), "Listenmuster");
                for (Pattern item : lp.items()) {
                    checkPattern(item, elem, env, ctx);
                }
                if (lp.rest() != null) {
                    env.define(lp.rest(), Scheme.mono(VJavaType.list(elem)), false);
                }
            }
            case TypePattern tp -> {
                VJavaType pt = resolveType(tp.type(), ctx.typeParams);
                typePatternTypes.put(tp, pt);
                VJavaType rp = VJavaType.prune(pt);
                if (rp instanceof Con pc && newtypeIds.contains(pc.id())) {
                    error(Code.INVALID_TYPE_DECLARATION, "Typmuster auf Newtype '" + VJavaType.show(pt)
                            + "' ist zur Laufzeit nicht unterscheidbar", tp.pos());
                }
                VJavaType st = VJavaType.prune(t);
                if (VJavaType.isUnion(st)) {
                    List<VJavaType> parts = VJavaType.isUnion(rp) ? ((Con) rp).args() : List.of(pt);
                    for (VJavaType part : parts) {
                        if (unionMember(st, part) == null) {
                            error(Code.TYPE_MISMATCH, "Typ '" + VJavaType.show(part) + "' ist kein Mitglied von '"
                                    + VJavaType.show(st) + "'", tp.pos());
                        }
                    }
                } else {
                    expect(pt, t, tp.pos(), "Typmuster");
                }
                if (tp.name() != null) {
                    env.define(tp.name(), Scheme.mono(pt), false);
                }
            }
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

    /** Vollständigkeit und Redundanz verschachtelter Muster ({@code #1063}). */
    private void checkExhaustive(Match m, VJavaType scrutineeType) {
        if (m.pos().column() == 0) {
            return; // synthetisches match aus Destructuring bzw. '?'
        }
        VJavaType st = VJavaType.prune(scrutineeType);
        VJavaPatternCoverage coverage = new VJavaPatternCoverage(this::signature);
        List<List<VJavaPatternCoverage.Pat>> rows = new ArrayList<>();
        for (MatchArm arm : m.arms()) {
            boolean useful = false;
            for (VJavaPatternCoverage.Pat p : normalize(arm.pattern(), st)) {
                useful |= coverage.witness(rows, List.of(p), List.of(st)) != null;
                if (arm.guard() == null) {
                    rows.add(List.of(p)); // ein Guard kann fehlschlagen: zählt nie zur Abdeckung
                }
            }
            if (!useful) {
                diags.add(VJavaDiagnostic.warning(Code.UNREACHABLE_MATCH_ARM,
                        "match-Zweig ist unerreichbar: frühere Zweige decken ihn ab", arm.pos()));
            }
        }
        List<String> example = coverage.witness(rows, List.of(VJavaPatternCoverage.Pat.ANY), List.of(st));
        if (example == null) {
            return;
        }
        if (st instanceof Con c && adts.containsKey(c.id())) {
            AdtInfo info = adts.get(c.id());
            List<String> missing = new ArrayList<>();
            boolean untouched = false;
            for (VJavaPatternCoverage.Ctor ctor : signature(st)) {
                List<String> w = coverage.specializedWitness(rows, ctor,
                        Collections.nCopies(ctor.argTypes().size(), VJavaPatternCoverage.Pat.ANY),
                        List.of(VJavaPatternCoverage.Pat.ANY), List.of(st));
                if (w != null) {
                    missing.add(w.get(0));
                    untouched |= rows.stream().noneMatch(r -> ctor.head().equals(r.get(0).head()));
                }
            }
            String msg = "match über '" + info.display + "' deckt nicht ab: " + String.join(", ", missing);
            if (info.sealed && untouched) {
                error(Code.NON_EXHAUSTIVE_MATCH, msg, m.pos());
            } else {
                diags.add(VJavaDiagnostic.warning(Code.NON_EXHAUSTIVE_MATCH, msg, m.pos()));
            }
        } else if (VJavaType.isUnion(st)) {
            List<String> missing = new ArrayList<>();
            for (VJavaType member : ((Con) st).args()) {
                String head = "type:" + VJavaType.show(member);
                if (rows.stream().noneMatch(r -> r.get(0).head() == null || head.equals(r.get(0).head()))) {
                    missing.add(VJavaType.show(member));
                }
            }
            error(Code.NON_EXHAUSTIVE_MATCH, "match über '" + VJavaType.show(st) + "' deckt nicht ab: "
                    + String.join(", ", missing), m.pos());
        } else {
            diags.add(VJavaDiagnostic.warning(Code.NON_EXHAUSTIVE_MATCH,
                    "match ohne '_'-Zweig ist möglicherweise nicht erschöpfend, z. B. " + example.get(0), m.pos()));
        }
    }

    /** Alle Konstruktoren eines Typs für die Abdeckungsprüfung oder {@code null}, wenn nicht aufzählbar. */
    private List<VJavaPatternCoverage.Ctor> signature(VJavaType type) {
        VJavaType t = VJavaType.prune(type);
        if (t.equals(VJavaType.BOOL)) {
            return List.of(new VJavaPatternCoverage.Ctor("true", List.of(), a -> "true"),
                    new VJavaPatternCoverage.Ctor("false", List.of(), a -> "false"));
        }
        if (VJavaType.isUnion(t)) {
            List<VJavaPatternCoverage.Ctor> out = new ArrayList<>();
            for (VJavaType member : ((Con) t).args()) {
                String name = VJavaType.show(member);
                out.add(new VJavaPatternCoverage.Ctor("type:" + name, List.of(), a -> "_: " + name));
            }
            return out;
        }
        if (!(t instanceof Con c)) {
            return null;
        }
        if (c.id().equals(VJavaType.LIST)) {
            return List.of(new VJavaPatternCoverage.Ctor("[]", List.of(), a -> "[]"),
                    new VJavaPatternCoverage.Ctor("::", List.of(c.args().get(0), t),
                            a -> "[" + a.get(0) + ", .._]"));
        }
        if (c.id().startsWith(VJavaType.TUPLE) && c.displayName().equals(VJavaType.TUPLE)) {
            return List.of(new VJavaPatternCoverage.Ctor("()", c.args(), a -> "(" + String.join(", ", a) + ")"));
        }
        AdtInfo info = adts.get(c.id());
        if (info == null) {
            return null;
        }
        Map<Var, VJavaType> subst = new IdentityHashMap<>();
        for (int i = 0; i < info.params.size() && i < c.args().size(); i++) {
            subst.put(info.params.get(i), c.args().get(i));
        }
        List<VJavaPatternCoverage.Ctor> out = new ArrayList<>();
        for (CtorInfo ctor : info.ctors.values()) {
            List<VJavaType> args = new ArrayList<>();
            for (VJavaType f : ctor.fieldTypes) {
                args.add(substitute(f, subst));
            }
            String name = ctor.name();
            out.add(new VJavaPatternCoverage.Ctor(name, args,
                    a -> a.isEmpty() ? name : name + "(" + String.join(", ", a) + ")"));
        }
        return out;
    }

    /** Muster in die Normalform der Abdeckungsprüfung; mehrere Ergebnisse bei Union-Typmustern. */
    private List<VJavaPatternCoverage.Pat> normalize(Pattern p, VJavaType type) {
        VJavaPatternCoverage.Pat any = VJavaPatternCoverage.Pat.ANY;
        VJavaType t = VJavaType.prune(type);
        switch (p) {
            case WildcardPattern ignored -> {
                return List.of(any);
            }
            case BindPattern ignored -> {
                return List.of(any);
            }
            case LiteralPattern l -> {
                Object value = switch (l.literal()) {
                    case BoolLit b -> b.value();
                    case IntLit i -> i.value();
                    case FloatLit f -> f.value();
                    case StringLit s -> "\"" + s.value() + "\"";
                    case Unary u when u.operand() instanceof IntLit i -> "-" + i.value();
                    case Unary u when u.operand() instanceof FloatLit f -> "-" + f.value();
                    default -> l.literal();
                };
                return List.of(new VJavaPatternCoverage.Pat(String.valueOf(value), List.of()));
            }
            case TypePattern tp -> {
                if (!VJavaType.isUnion(t) || !typePatternTypes.containsKey(tp)) {
                    return List.of(any);
                }
                VJavaType pt = VJavaType.prune(typePatternTypes.get(tp));
                List<VJavaPatternCoverage.Pat> out = new ArrayList<>();
                for (VJavaType part : VJavaType.isUnion(pt) ? ((Con) pt).args() : List.of(pt)) {
                    out.add(new VJavaPatternCoverage.Pat("type:" + VJavaType.show(part), List.of()));
                }
                return out;
            }
            case TuplePattern tp -> {
                List<VJavaType> types = t instanceof Con c && c.args().size() == tp.items().size() ? c.args() : null;
                return product("()", tp.items(), types);
            }
            case ListPattern lp -> {
                VJavaType elem = t instanceof Con c && c.id().equals(VJavaType.LIST) ? c.args().get(0) : null;
                VJavaPatternCoverage.Pat tail = lp.hasRest() ? any : new VJavaPatternCoverage.Pat("[]", List.of());
                for (int i = lp.items().size() - 1; i >= 0; i--) {
                    tail = new VJavaPatternCoverage.Pat("::",
                            List.of(normalize(lp.items().get(i), elem != null ? elem : t).get(0), tail));
                }
                return List.of(tail);
            }
            case CtorPattern cp -> {
                List<VJavaPatternCoverage.Ctor> ctors = signature(t);
                if (ctors != null) {
                    for (VJavaPatternCoverage.Ctor ctor : ctors) {
                        if (ctor.head().equals(cp.name()) && ctor.argTypes().size() == cp.args().size()) {
                            return product(cp.name(), cp.args(), ctor.argTypes());
                        }
                    }
                }
                // Newtype u. Ä.: trifft alles, wenn die Teilmuster unwiderlegbar sind
                boolean irrefutable = cp.args().stream()
                        .allMatch(a -> a instanceof WildcardPattern || a instanceof BindPattern);
                return List.of(irrefutable ? any : new VJavaPatternCoverage.Pat("new:" + cp.args(), List.of()));
            }
        }
    }

    private List<VJavaPatternCoverage.Pat> product(String head, List<Pattern> items, List<VJavaType> types) {
        List<List<VJavaPatternCoverage.Pat>> combos = new ArrayList<>(List.of(List.of()));
        for (int i = 0; i < items.size(); i++) {
            List<List<VJavaPatternCoverage.Pat>> next = new ArrayList<>();
            for (VJavaPatternCoverage.Pat alternative : normalize(items.get(i),
                    types != null ? types.get(i) : VJavaType.UNIT)) {
                for (List<VJavaPatternCoverage.Pat> prefix : combos) {
                    List<VJavaPatternCoverage.Pat> row = new ArrayList<>(prefix);
                    row.add(alternative);
                    next.add(row);
                }
            }
            combos = next;
        }
        List<VJavaPatternCoverage.Pat> out = new ArrayList<>();
        for (List<VJavaPatternCoverage.Pat> args : combos) {
            out.add(new VJavaPatternCoverage.Pat(head, args));
        }
        return out;
    }

    // ---- Traits, Schranken & Null-Safety-Hilfen ----

    /** Methode eines Traits: Parameternamen und Funktionstyp mit {@code Self} als Variable. */
    private record TraitMethod(String name, List<String> paramNames, Var self, Fun type, MethodSig sig) {
        boolean hasDefault() {
            return sig.hasBody();
        }
    }

    private static final class TraitInfo {
        private final String id;
        private final String name;
        private final TraitDecl decl;
        private final List<TraitMethod> methods = new ArrayList<>();

        TraitInfo(String id, String name, TraitDecl decl) {
            this.id = id;
            this.name = name;
            this.decl = decl;
        }
    }

    private static final String PRELUDE = String.join("\n",
            "trait Comparable:",
            "    def compare(other: Self) -> Int",
            "",
            "trait Clone:",
            "    def clone() -> Self",
            "",
            "impl Comparable for Int:",
            "    def compare(other: Int) -> Int",
            "",
            "impl Comparable for Float:",
            "    def compare(other: Float) -> Int",
            "",
            "impl Comparable for String:",
            "    def compare(other: String) -> Int",
            "",
            "impl Clone for Int:",
            "    def clone() -> Int",
            "",
            "impl Clone for Float:",
            "    def clone() -> Float",
            "",
            "impl Clone for Bool:",
            "    def clone() -> Bool",
            "",
            "impl Clone for String:",
            "    def clone() -> String",
            "");

    /** Registriert die eingebauten Traits {@code Comparable} und {@code Clone} samt Implementierungen. */
    private void registerPrelude() {
        List<Decl> decls = VJavaCoreParser.parse("<prelude>", PRELUDE).decls();
        module = null;
        declareTraits("prelude", decls);
        registerTraitMethods("prelude", decls);
        registerImpls(decls);
    }

    private void declareTraits(String mod, List<Decl> decls) {
        for (Decl d : decls) {
            if (d instanceof TraitDecl t) {
                TraitInfo info = new TraitInfo(mod + "." + t.name(), t.name(), t);
                if (traits.putIfAbsent(info.id, info) != null) {
                    error(Code.DUPLICATE_SYMBOL, "Trait '" + t.name() + "' ist mehrfach deklariert", t.pos());
                }
            }
        }
    }

    /** Löst die Methodensignaturen der Traits auf (nach der Registrierung aller ADTs des Moduls). */
    private void registerTraitMethods(String mod, List<Decl> decls) {
        for (Decl d : decls) {
            if (!(d instanceof TraitDecl t)) {
                continue;
            }
            TraitInfo info = traits.get(mod + "." + t.name());
            if (info == null || info.decl != t) {
                continue;
            }
            Set<String> seen = new HashSet<>();
            for (MethodSig sig : t.methods()) {
                if (!seen.add(sig.name())) {
                    error(Code.DUPLICATE_SYMBOL, "Methode '" + sig.name() + "' ist im Trait '" + t.name()
                            + "' mehrfach deklariert", sig.pos());
                    continue;
                }
                Var self = new Var(nextVarId++, Integer.MAX_VALUE, Constraint.NONE);
                Fun type = methodType(sig, Map.of("Self", self));
                info.methods.add(new TraitMethod(sig.name(), paramNames(sig), self, type, sig));
            }
        }
    }

    private static List<String> paramNames(MethodSig sig) {
        List<String> names = new ArrayList<>();
        for (Param p : sig.params()) {
            names.add(p.name());
        }
        return names;
    }

    private Fun methodType(MethodSig sig, Map<String, VJavaType> typeParams) {
        List<VJavaType> ps = new ArrayList<>();
        for (Param p : sig.params()) {
            ps.add(p.type() != null ? resolveType(p.type(), typeParams) : fresh(Constraint.NONE));
        }
        VJavaType ret = sig.returnType() != null ? resolveType(sig.returnType(), typeParams) : VJavaType.UNIT;
        return new Fun(ps, ret);
    }

    private void registerImpls(List<Decl> decls) {
        for (Decl d : decls) {
            if (!(d instanceof ImplDecl impl)) {
                continue;
            }
            TraitInfo trait = findTrait(impl.traitName());
            if (trait == null) {
                error(Code.UNKNOWN_TYPE, "Unbekannter Trait '" + impl.traitName() + "'", impl.pos());
                continue;
            }
            VJavaType target = VJavaType.prune(resolveType(impl.target(), Map.of()));
            if (!(target instanceof Con con)) {
                error(Code.TYPE_MISMATCH, "impl " + trait.name + " benötigt einen konkreten Zieltyp", impl.pos());
                continue;
            }
            Map<String, Fun> provided = new LinkedHashMap<>();
            for (MethodSig sig : impl.methods()) {
                Fun type = methodType(sig, Map.of("Self", con));
                implMethodTypes.put(sig, type);
                if (provided.put(sig.name(), type) != null) {
                    error(Code.DUPLICATE_SYMBOL, "Methode '" + sig.name() + "' ist im impl mehrfach definiert",
                            sig.pos());
                }
            }
            Map<String, Fun> all = new LinkedHashMap<>(provided);
            List<String> absent = new ArrayList<>();
            List<String> mismatched = new ArrayList<>();
            for (TraitMethod tm : trait.methods) {
                Fun expected = (Fun) substitute(tm.type, selfMap(tm, con));
                Fun actual = provided.get(tm.name);
                if (actual == null) {
                    if (tm.hasDefault()) {
                        all.put(tm.name, expected);
                    } else {
                        absent.add(render(tm, con));
                    }
                } else if (!VJavaType.show(actual).equals(VJavaType.show(expected))) {
                    mismatched.add(render(tm, con));
                }
            }
            if (!absent.isEmpty()) {
                error(Code.MISSING_TRAIT_METHOD, "impl " + trait.name + " für '" + VJavaType.show(con)
                        + "' lässt Pflichtmethode(n) aus; fehlende Signatur: " + String.join("; ", absent),
                        impl.pos());
            }
            if (!mismatched.isEmpty()) {
                error(Code.UNSATISFIED_TYPE_BOUND, "impl " + trait.name + " für '" + VJavaType.show(con)
                        + "' ist unvollständig; fehlende Signatur: " + String.join("; ", mismatched), impl.pos());
            }
            if (!absent.isEmpty() || !mismatched.isEmpty()) {
                continue;
            }
            Map<String, String> owners = methodOwners.computeIfAbsent(con.id(), k -> new HashMap<>());
            for (String name : all.keySet()) {
                String other = owners.putIfAbsent(name, trait.name);
                if (other != null && (other.startsWith("$ext$") || trait.name.startsWith("$ext$"))) {
                    error(Code.AMBIGUOUS_METHOD, "Methode '" + name + "' ist für '" + VJavaType.show(con)
                            + "' mehrdeutig (mehrfach durch 'extend'/'impl' definiert)", impl.pos());
                }
            }
            implementors.computeIfAbsent(trait.id, k -> new HashSet<>()).add(con.id());
            implMethods.computeIfAbsent(con.id(), k -> new LinkedHashMap<>()).putAll(all);
            implTargets.put(impl, con);
        }
    }

    /** Prüft die Rümpfe von {@code impl}-Methoden und Default-Methoden ({@code #1037}). */
    private void checkMethodBodies(List<Decl> decls) {
        for (Decl d : decls) {
            if (d instanceof ImplDecl impl) {
                Con con = implTargets.get(impl);
                if (con == null) {
                    continue;
                }
                for (MethodSig sig : impl.methods()) {
                    if (sig.hasBody()) {
                        checkMethodBody(sig, implMethodTypes.get(sig), con, Map.of("Self", con));
                    }
                }
            } else if (d instanceof TraitDecl t) {
                TraitInfo info = traits.get(module.name() + "." + t.name());
                if (info == null || info.decl != t) {
                    continue;
                }
                for (MethodSig sig : t.methods()) {
                    if (sig.hasBody()) {
                        Var self = fresh(Constraint.NONE);
                        self.addBound(info.id);
                        Map<String, VJavaType> tps = Map.of("Self", self);
                        checkMethodBody(sig, methodType(sig, tps), self, tps);
                    }
                }
            }
        }
    }

    private void checkMethodBody(MethodSig sig, Fun type, VJavaType selfType, Map<String, VJavaType> tps) {
        level++;
        Env env = new Env(null);
        env.define("self", Scheme.mono(selfType), false);
        for (int i = 0; i < sig.params().size(); i++) {
            env.define(sig.params().get(i).name(), Scheme.mono(type.params().get(i)), false);
        }
        Ctx ctx = new Ctx(type.result(), false, tps);
        checkBlock(sig.body(), env, ctx);
        if (!ctx.sawValueReturn) {
            expect(type.result(), VJavaType.UNIT, sig.pos(), "Rückgabetyp von '" + sig.name() + "'");
        }
        level--;
    }

    private static Map<Var, VJavaType> selfMap(TraitMethod tm, VJavaType self) {
        Map<Var, VJavaType> m = new IdentityHashMap<>();
        m.put(tm.self, self);
        return m;
    }

    /** Signatur-Text einer Trait-Methode für einen Implementierer, z. B. {@code def compare(other: Box) -> Int}. */
    private String render(TraitMethod tm, VJavaType self) {
        Fun f = (Fun) substitute(tm.type, selfMap(tm, self));
        StringBuilder sb = new StringBuilder("def ").append(tm.name).append('(');
        for (int i = 0; i < f.params().size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(tm.paramNames.get(i)).append(": ").append(VJavaType.show(f.params().get(i)));
        }
        sb.append(')');
        if (!VJavaType.UNIT.equals(VJavaType.prune(f.result()))) {
            sb.append(" -> ").append(VJavaType.show(f.result()));
        }
        return sb.toString();
    }

    private TraitInfo findTrait(String name) {
        if (module != null) {
            TraitInfo local = traits.get(module.name() + "." + name);
            if (local != null) {
                return local;
            }
        }
        TraitInfo builtin = traits.get("prelude." + name);
        if (builtin != null) {
            return builtin;
        }
        for (TraitInfo t : traits.values()) {
            if (t.name.equals(name)) {
                return t;
            }
        }
        return null;
    }

    private boolean satisfies(String traitId, VJavaType type) {
        VJavaType t = VJavaType.prune(type);
        if (t instanceof Var v) {
            return v.bounds().contains(traitId);
        }
        return t instanceof Con c && implementors.getOrDefault(traitId, Set.of()).contains(c.id());
    }

    private String violationMessage(String traitId, VJavaType type) {
        TraitInfo trait = traits.get(traitId);
        List<String> sigs = new ArrayList<>();
        for (TraitMethod tm : trait.methods) {
            sigs.add(render(tm, type));
        }
        return "Typ '" + VJavaType.show(type) + "' erfüllt die Schranke '" + trait.name
                + "' nicht; fehlende Signatur: " + String.join("; ", sigs);
    }

    /** Prüft explizite Typargumente gegen die Schranken des Typparameters (offene Variablen erben die Schranke). */
    private void requireBounds(VJavaType arg, Var param, Pos pos) {
        for (String bound : param.bounds()) {
            VJavaType a = VJavaType.prune(arg);
            if (a instanceof Var v) {
                v.addBound(bound);
            } else if (!satisfies(bound, a)) {
                error(Code.UNSATISFIED_TYPE_BOUND, violationMessage(bound, a), pos);
            }
        }
    }

    /** Typ einer über {@code impl} bzw. Schranke verfügbaren Methode oder {@code null}. */
    private Fun methodOf(VJavaType target, String name) {
        VJavaType t = VJavaType.prune(target);
        if (t instanceof Con c) {
            Map<String, Fun> methods = implMethods.get(c.id());
            return methods != null ? methods.get(name) : null;
        }
        if (t instanceof Var v) {
            for (String bound : v.bounds()) {
                for (TraitMethod tm : traits.get(bound).methods) {
                    if (tm.name.equals(name)) {
                        return (Fun) substitute(tm.type, selfMap(tm, v));
                    }
                }
            }
        }
        return null;
    }

    /** Variablen, die unter der Bedingung {@code cond} (wahr bzw. falsch) sicher nicht {@code null} sind. */
    private static Set<String> nonNull(Expr cond, boolean whenTrue) {
        Set<String> out = new LinkedHashSet<>();
        switch (cond) {
            case Binary b when b.op().equals("!=") || b.op().equals("==") -> {
                String name = null;
                if (b.left() instanceof Name n && b.right() instanceof NullLit) {
                    name = n.name();
                } else if (b.right() instanceof Name n && b.left() instanceof NullLit) {
                    name = n.name();
                }
                if (name != null && whenTrue == b.op().equals("!=")) {
                    out.add(name);
                }
            }
            case Binary b when b.op().equals("&&") && whenTrue -> {
                out.addAll(nonNull(b.left(), true));
                out.addAll(nonNull(b.right(), true));
            }
            case Binary b when b.op().equals("||") && !whenTrue -> {
                out.addAll(nonNull(b.left(), false));
                out.addAll(nonNull(b.right(), false));
            }
            case Unary u when u.op().equals("!") -> out.addAll(nonNull(u.operand(), !whenTrue));
            default -> {
            }
        }
        return out;
    }

    /** Neue Umgebung, in der die genannten unveränderlichen optionalen Bindungen auf {@code T} verengt sind. */
    private Env narrow(Env env, Set<String> names) {
        if (names.isEmpty()) {
            return env;
        }
        Env inner = new Env(env);
        narrowInPlace(inner, names);
        return inner;
    }

    private static void narrowInPlace(Env env, Set<String> names) {
        for (String n : names) {
            Binding b = env.lookup(n);
            if (b == null || b.mutable || !b.scheme.quantified().isEmpty()
                    || !VJavaType.isNullable(b.scheme.body())) {
                continue;
            }
            env.define(n, Scheme.mono(((Con) VJavaType.prune(b.scheme.body())).args().get(0)), false);
        }
    }

    private static boolean terminates(List<Stmt> body) {
        if (body.isEmpty()) {
            return false;
        }
        Stmt last = body.get(body.size() - 1);
        if (last instanceof ReturnStmt) {
            return true;
        }
        if (last instanceof IfStmt i && !i.elseBody().isEmpty() && terminates(i.elseBody())) {
            for (CondBranch b : i.branches()) {
                if (!terminates(b.body())) {
                    return false;
                }
            }
            return true;
        }
        return false;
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
                if (ref.declaration() instanceof NewtypeDecl) {
                    String id = ref.module() + "." + ref.name();
                    return new Fun(List.of(newtypeUnderlying.get(id)), new Con(id, ref.name(), List.of()));
                }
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
        if (ref instanceof UnionTypeRef ut) {
            return resolveUnion(ut, typeParams);
        }
        if (ref instanceof NullableTypeRef nt) {
            return VJavaType.nullable(resolveType(nt.inner(), typeParams));
        }
        if (ref instanceof TupleTypeRef tt) {
            List<VJavaType> items = new ArrayList<>();
            for (TypeRef item : tt.items()) {
                items.add(resolveType(item, typeParams));
            }
            return VJavaType.tuple(items);
        }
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
            if (n.name().equals(VJavaType.CHANNEL)) {
                if (args.size() != 1) {
                    error(Code.ARITY_MISMATCH, "Channel erwartet genau ein Typargument", n.pos());
                    return fresh(Constraint.NONE);
                }
                return VJavaType.channel(args.get(0));
            }
            if (n.name().equals("Gen") && args.size() == 1) {
                return new Con("Gen", "Gen", args);
            }
            if (n.name().equals("TaskScope") && args.isEmpty()) {
                return VJavaType.TASK_SCOPE;
            }
        }
        Lookup lk = n.qualifier() == null ? module.lookupType(n.name())
                : module.lookupQualifiedType(n.qualifier(), n.name());
        if (!lk.found() && n.qualifier() == null && n.name().equals(VJavaType.LIST)) {
            // eingebauter Listentyp; eine benutzerdefinierte Deklaration 'List' hat Vorrang
            if (args.size() != 1) {
                error(Code.ARITY_MISMATCH, "List erwartet genau ein Typargument", n.pos());
                return fresh(Constraint.NONE);
            }
            return VJavaType.list(args.get(0));
        }
        if (!lk.found()) {
            reportLookup(new Lookup(null, lk.error() == Code.UNKNOWN_SYMBOL ? Code.UNKNOWN_TYPE : lk.error()),
                    (n.qualifier() != null ? n.qualifier() + "." : "") + n.name(), n.pos());
            return fresh(Constraint.NONE);
        }
        if (lk.symbol().declaration() instanceof TypeAliasDecl alias) {
            return resolveAlias(alias, lk.symbol(), args, n.pos());
        }
        if (lk.symbol().declaration() instanceof NewtypeDecl) {
            if (!args.isEmpty()) {
                error(Code.ARITY_MISMATCH, "Newtype '" + n.name() + "' hat keine Typparameter", n.pos());
            }
            return new Con(lk.symbol().module() + "." + lk.symbol().name(), n.name(), List.of());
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
        for (int i = 0; i < args.size(); i++) {
            requireBounds(args.get(i), info.params.get(i), n.pos());
        }
        return info.type(args);
    }

    /** Expandiert einen transparenten Alias im Modulkontext seiner Definition. */
    private VJavaType resolveAlias(TypeAliasDecl alias, SymbolRef sym, List<VJavaType> args, Pos pos) {
        if (alias.typeParams().size() != args.size()) {
            error(Code.ARITY_MISMATCH, "Alias '" + alias.name() + "' erwartet " + alias.typeParams().size()
                    + " Typargument(e), gefunden " + args.size(), pos);
            return fresh(Constraint.NONE);
        }
        if (aliasStack.contains(sym.key())) {
            error(Code.INVALID_TYPE_DECLARATION, "Typ-Alias '" + alias.name() + "' ist zirkulär definiert", pos);
            return fresh(Constraint.NONE);
        }
        Map<String, VJavaType> tps = new HashMap<>();
        for (int i = 0; i < args.size(); i++) {
            tps.put(alias.typeParams().get(i), args.get(i));
        }
        LinkedModule saved = module;
        LinkedModule home = modulesByName.get(sym.module());
        aliasStack.push(sym.key());
        try {
            module = home != null ? home : saved;
            return resolveType(alias.target(), tps);
        } finally {
            module = saved;
            aliasStack.pop();
        }
    }

    /** Flache Union: verschachtelte Unions werden verflacht, Duplikate entfernt, Mitglieder sortiert. */
    private VJavaType resolveUnion(UnionTypeRef ut, Map<String, VJavaType> typeParams) {
        Map<String, VJavaType> members = new java.util.TreeMap<>();
        for (TypeRef m : ut.members()) {
            VJavaType t = VJavaType.prune(resolveType(m, typeParams));
            List<VJavaType> parts = VJavaType.isUnion(t) ? ((Con) t).args() : List.of(t);
            for (VJavaType part : parts) {
                if (VJavaType.prune(part) instanceof Con pc && newtypeIds.contains(pc.id())) {
                    error(Code.INVALID_TYPE_DECLARATION, "Newtype '" + VJavaType.show(part)
                            + "' kann nicht Mitglied einer Union sein (zur Laufzeit nicht unterscheidbar)", ut.pos());
                }
                members.putIfAbsent(VJavaType.show(part), part);
            }
        }
        if (members.size() == 1) {
            return members.values().iterator().next();
        }
        return VJavaType.union(new ArrayList<>(members.values()));
    }

    // ---- Unifikation & Generalisierung ----

    private Var fresh(Constraint c) {
        return new Var(nextVarId++, level, c);
    }

    private void expect(VJavaType actual, VJavaType expected, Pos pos, String context) {
        occursFailure = false;
        boundViolation = null;
        if (!unify(actual, expected)) {
            String where = context != null ? " (" + context + ")" : "";
            if (boundViolation != null) {
                error(Code.UNSATISFIED_TYPE_BOUND, boundViolation + where, pos);
                return;
            }
            VJavaType pa = VJavaType.prune(actual);
            VJavaType pe = VJavaType.prune(expected);
            if (VJavaType.isNullable(pa) && !VJavaType.isNullable(pe)
                    && unify(((Con) pa).args().get(0), pe)) {
                error(Code.NULLABLE_DEREF, "Wert vom Typ '" + VJavaType.show(pa) + "' wird ohne Null-Prüfung als '"
                        + VJavaType.show(pe) + "' verwendet (mit '?:' oder 'if x != null:' absichern)" + where, pos);
                return;
            }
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
            for (String bound : v.bounds()) {
                tv.addBound(bound);
            }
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
        for (String bound : v.bounds()) {
            if (!satisfies(bound, t)) {
                // trotzdem binden, damit weitere Argumente keinen Folgefehler melden
                v.bind(t);
                boundViolation = violationMessage(bound, t);
                return false;
            }
        }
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
            Var nv = fresh(q.constraint());
            for (String bound : q.bounds()) {
                nv.addBound(bound);
            }
            subst.put(q, nv);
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
            case LocalFunStmt lf -> {
                for (Stmt x : lf.decl().body()) {
                    collectRefs(x, out);
                }
            }
            case SelectStmt sel -> {
                for (SelectArm arm : sel.arms()) {
                    collectRefs(arm.channel(), out);
                    if (arm.value() != null) {
                        collectRefs(arm.value(), out);
                    }
                    for (Stmt x : arm.body()) {
                        collectRefs(x, out);
                    }
                }
                if (sel.elseBody() != null) {
                    for (Stmt x : sel.elseBody()) {
                        collectRefs(x, out);
                    }
                }
            }
            case TaskScopeStmt ts -> {
                for (Stmt x : ts.body()) {
                    collectRefs(x, out);
                }
            }
        }
    }

    /** Sammelt alle Namen, die ein Ausdruck referenziert (für die Rekursionsprüfung von {@code @inline}). */
    static void collectNames(Expr e, Set<String> out) {
        collectRefs(e, out);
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
                    if (a.guard() != null) {
                        collectRefs(a.guard(), out);
                    }
                    collectRefs(a.body(), out);
                }
            }
            case Await a -> collectRefs(a.operand(), out);
            case SafeFieldAccess sa -> collectRefs(sa.target(), out);
            case Elvis el -> {
                collectRefs(el.left(), out);
                collectRefs(el.right(), out);
            }
            case TupleLit tl -> {
                for (Expr item : tl.items()) {
                    collectRefs(item, out);
                }
            }
            case ListLit ll -> {
                for (Expr item : ll.items()) {
                    collectRefs(item, out);
                }
            }
            default -> {
            }
        }
    }
}
