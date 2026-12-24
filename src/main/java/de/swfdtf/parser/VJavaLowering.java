package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldDecl;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.Pattern;
import de.swfdtf.parser.VJavaCoreAst.Pos;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.StringLit;
import de.swfdtf.parser.VJavaCoreAst.TypeRef;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

/**
 * Absenkung der Spracherweiterungen auf die Kernsprache direkt nach dem Parsen: Refinement-Typen ({@code #1114}),
 * {@code ensures} ({@code #1071}), Struct-Invarianten und Active Patterns ({@code #1115}).
 */
final class VJavaLowering {

    /** Interner Guard für {@code Int<lo..hi>}. */
    static final String REFINE = "__refine";
    /** Interner Guard für {@code NonEmptyList[T]}. */
    static final String NON_EMPTY = "__nonEmpty";
    /** Namenssuffix der Extraktor-Funktionen. */
    static final String UNAPPLY = ".unapply";
    /** Namenssuffix der synthetischen Invarianten-Konstruktoren. */
    static final String CHECKED = ".checked";

    private static final java.util.regex.Pattern RANGE =
            java.util.regex.Pattern.compile("Int<(-?\\d+)\\.\\.(=?)(-?\\d+)>");

    /** Refinement: {@code list} = nicht leere Liste, sonst halboffenes Intervall. */
    private record Refinement(boolean list, long lo, long hi) {
    }

    private final Set<String> extractors = new HashSet<>();
    private final Set<String> invariantTypes = new HashSet<>();
    private final Map<String, List<Refinement>> constructors = new HashMap<>();

    private VJavaLowering() {
    }

    static ModuleUnit lower(ModuleUnit unit) {
        VJavaLowering l = new VJavaLowering();
        for (Decl d : unit.decls()) {
            if (d instanceof FunctionDecl f && f.name().endsWith(UNAPPLY)) {
                l.extractors.add(f.name().substring(0, f.name().length() - UNAPPLY.length()));
            } else if (d instanceof FunctionDecl f && f.name().endsWith(CHECKED)) {
                l.invariantTypes.add(f.name().substring(0, f.name().length() - CHECKED.length()));
            } else if (d instanceof RecordDecl r) {
                List<Refinement> fields = r.fields().stream().map(x -> refinement(x.type()))
                        .collect(Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList));
                if (fields.stream().anyMatch(java.util.Objects::nonNull)) {
                    l.constructors.put(r.name(), fields);
                }
            }
        }
        List<Decl> out = new ArrayList<>();
        for (Decl d : unit.decls()) {
            out.add(switch (d) {
                case FunctionDecl f -> l.function(f);
                case LetDecl let -> l.global(let);
                case RecordDecl r -> new RecordDecl(r.name(), r.typeParams(), r.fields().stream()
                        .map(x -> new FieldDecl(x.name(), erase(x.type()), x.pos()))
                        .collect(Collectors.collectingAndThen(Collectors.toList(), Collections::unmodifiableList)),
                        r.kind(),
                        r.exported(), r.pos(), r.typeParamDecls(), r.derives());
                default -> d;
            });
        }
        return new ModuleUnit(unit.name(), unit.sourceFile(), unit.imports(), out);
    }

    private LetDecl global(LetDecl let) {
        Expr value = new VJavaAstRewriter(this::rewrite, List::of).expr(let.value());
        Refinement r = refinement(let.type());
        return new LetDecl(let.name(), erase(let.type()), guard(value, r, let.pos()), let.mutable(), let.exported(),
                let.pos());
    }

    private FunctionDecl function(FunctionDecl f) {
        // Der synthetische Konstruktor darf sich nicht selbst aufrufen
        String self = f.name().endsWith(CHECKED) ? f.name().substring(0, f.name().length() - CHECKED.length()) : null;
        boolean removed = self != null && invariantTypes.remove(self);
        Map<String, Refinement> vars = new HashMap<>();
        List<Stmt> guards = new ArrayList<>();
        List<Param> params = new ArrayList<>();
        for (Param p : f.params()) {
            Refinement r = refinement(p.type());
            if (r != null) {
                vars.put(p.name(), r);
                guards.add(new ExprStmt(guard(new Name(p.name(), p.pos()), r, p.pos()), p.pos()));
            }
            params.add(new Param(p.name(), erase(p.type()), p.pos()));
        }
        List<Stmt> ensures = new ArrayList<>();
        List<Stmt> source = new ArrayList<>();
        for (Stmt s : f.body()) {
            if (isEnsures(s)) {
                ensures.add(s);
            } else {
                source.add(s);
            }
        }
        Refinement result = refinement(f.returnType());
        List<Stmt> body = new VJavaAstRewriter(this::rewrite, s -> statement(s, vars, result, ensures)).body(source);
        if (!ensures.isEmpty() && (source.isEmpty() || !(source.get(source.size() - 1) instanceof ReturnStmt))) {
            body.addAll(ensures);
        }
        guards.addAll(body);
        if (removed) {
            invariantTypes.add(self);
        }
        return new FunctionDecl(f.name(), f.typeParams(), params, erase(f.returnType()), f.async(), f.exported(),
                guards, f.pos(), f.typeParamDecls(), f.annotations());
    }

    private List<Stmt> statement(Stmt s, Map<String, Refinement> vars, Refinement result, List<Stmt> ensures) {
        if (s instanceof LetStmt l) {
            Refinement r = refinement(l.type());
            if (r == null) {
                vars.remove(l.name());
                return List.of(s);
            }
            vars.put(l.name(), r);
            return List.of(new LetStmt(l.name(), erase(l.type()), guard(l.value(), r, l.pos()), l.mutable(), l.pos()));
        }
        if (s instanceof AssignStmt a && vars.containsKey(a.name())) {
            return List.of(new AssignStmt(a.name(), guard(a.value(), vars.get(a.name()), a.pos()), a.pos()));
        }
        if (s instanceof ReturnStmt r && r.value() != null) {
            Expr value = guard(r.value(), result, r.pos());
            if (ensures.isEmpty()) {
                return List.of(new ReturnStmt(value, r.pos()));
            }
            List<Stmt> out = new ArrayList<>();
            out.add(new LetStmt("result", null, value, false, r.pos()));
            out.addAll(ensures);
            out.add(new ReturnStmt(new Name("result", r.pos()), r.pos()));
            // eigener Block, damit mehrere Rücksprünge 'result' nicht doppelt deklarieren
            return List.of(new VJavaCoreAst.IfStmt(
                    List.of(new VJavaCoreAst.CondBranch(new VJavaCoreAst.BoolLit(true, r.pos()), out)), List.of(),
                    r.pos()));
        }
        return List.of(s);
    }

    private static boolean isEnsures(Stmt s) {
        return s instanceof ExprStmt es && es.expr() instanceof Call c && c.callee() instanceof Name n
                && n.name().equals(VJavaContracts.CONTRACT) && c.args().get(1) instanceof StringLit kind
                && kind.value().equals("ensures");
    }

    private Expr rewrite(Expr e) {
        if (e instanceof Call c && c.callee() instanceof Name n) {
            List<Expr> args = c.args();
            List<Refinement> refined = constructors.get(n.name());
            if (refined != null && refined.size() == args.size()) {
                List<Expr> guarded = new ArrayList<>();
                for (int i = 0; i < args.size(); i++) {
                    guarded.add(guard(args.get(i), refined.get(i), c.pos()));
                }
                args = guarded;
            }
            if (invariantTypes.contains(n.name())) {
                return new Call(new Name(n.name() + CHECKED, n.pos()), args, c.pos());
            }
            return new Call(n, args, c.pos());
        }
        return e instanceof Match m ? activePattern(m) : e;
    }

    /** {@code match v: Polar(r, t) => …} wird zu {@code match Polar.unapply(v): (r, t) => …}. */
    private Expr activePattern(Match m) {
        String name = null;
        for (MatchArm a : m.arms()) {
            if (a.pattern() instanceof VJavaCoreAst.CtorPattern c && extractors.contains(c.name())
                    && (name == null || name.equals(c.name()))) {
                name = c.name();
            } else if (!(a.pattern() instanceof VJavaCoreAst.WildcardPattern)) {
                return m;
            }
        }
        if (name == null) {
            return m;
        }
        List<MatchArm> arms = new ArrayList<>();
        for (MatchArm a : m.arms()) {
            Pattern p = a.pattern();
            if (p instanceof VJavaCoreAst.CtorPattern c) {
                p = c.args().size() == 1 ? c.args().get(0) : new VJavaCoreAst.TuplePattern(c.args(), c.pos());
            }
            arms.add(new MatchArm(p, a.guard(), a.body(), a.pos()));
        }
        Expr call = new Call(new Name(name + UNAPPLY, m.pos()), List.of(m.scrutinee()), m.pos());
        return new Match(call, arms, m.pos());
    }

    private static Expr guard(Expr value, Refinement r, Pos pos) {
        if (r == null) {
            return value;
        }
        if (r.list()) {
            return new Call(new Name(NON_EMPTY, pos), List.of(value), pos);
        }
        return new Call(new Name(REFINE, pos), List.of(value, new IntLit(r.lo(), pos), new IntLit(r.hi(), pos),
                new StringLit(pos.sourceFile(), pos), new IntLit(pos.line(), pos)), pos);
    }

    private static Refinement refinement(TypeRef type) {
        if (!(type instanceof NamedTypeRef n) || n.qualifier() != null) {
            return null;
        }
        if (n.name().equals("NonEmptyList")) {
            return new Refinement(true, 0, 0);
        }
        Matcher m = RANGE.matcher(n.name());
        if (!m.matches()) {
            return null;
        }
        long hi = Long.parseLong(m.group(3));
        return new Refinement(false, Long.parseLong(m.group(1)), m.group(2).isEmpty() ? hi : hi + 1);
    }

    private static TypeRef erase(TypeRef type) {
        Refinement r = refinement(type);
        if (r == null) {
            return type;
        }
        NamedTypeRef n = (NamedTypeRef) type;
        return r.list() ? new NamedTypeRef(null, "List", n.args(), n.pos())
                : new NamedTypeRef(null, "Int", List.of(), n.pos());
    }
}
