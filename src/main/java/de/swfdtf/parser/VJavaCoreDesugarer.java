package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.BindPattern;
import de.swfdtf.parser.VJavaCoreAst.BoolLit;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.CondBranch;
import de.swfdtf.parser.VJavaCoreAst.CtorPattern;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FieldAssignStmt;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.ImplDecl;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.LocalFunStmt;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.MethodSig;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.Pattern;
import de.swfdtf.parser.VJavaCoreAst.Pos;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.TypeRef;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.UnitLit;
import de.swfdtf.parser.VJavaCoreAst.WildcardPattern;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Löst Spracherweiterungen der Kernsprache auf den bestehenden AST auf, sodass Typprüfer, Interpreter und
 * Bytecode-Emitter sie ohne eigene Knotenarten verarbeiten: hygienische Makros ({@code #1052}), Destructuring
 * ({@code #1054}), {@code ?}-Operator ({@code #1057}) sowie benannte Argumente, Standardwerte und variadische
 * Parameter ({@code #1062}).
 *
 * <p>Erzeugte Namen enthalten {@code $} bzw. {@code #} und sind damit im Quelltext nicht schreibbar (gensym).
 * Synthetische Knoten tragen Spalte 0; der Typprüfer prüft deren {@code match} nicht auf Vollständigkeit.</p>
 */
final class VJavaCoreDesugarer {

    /** Markiert ein benanntes Argument ({@code name: wert}) bis zur Auflösung. */
    static final String NAMED = "$named$";
    /** Markiert ein gespreiztes Argument ({@code ..liste}). */
    static final String SPREAD = "$spread";
    /** Markiert den {@code ?}-Operator. */
    static final String TRY = "$try";
    /** Markiert ein unzulässiges {@code ?}; der Typprüfer meldet {@code INVALID_TRY_OPERATOR}. */
    static final String INVALID_TRY = "$invalidTry";

    /** Hygienisches Makro: Parameter und zitierter Rumpf. */
    record Macro(List<String> params, List<Stmt> body) {
    }

    /** Beim Parsen gesammelte Angaben, die nicht im AST stehen (deklarationsübergreifend je Datei). */
    static final class Sugar {
        final Map<String, Macro> macros = new LinkedHashMap<>();
        final Map<Param, Expr> defaults = new IdentityHashMap<>();
        final Map<Param, Boolean> variadic = new IdentityHashMap<>();
        private int counter;

        /** Frisches Symbol, das mit keinem Quelltext-Bezeichner kollidieren kann. */
        String gensym(String base) {
            return base + "$" + ++counter;
        }
    }

    private static final int MAX_MACRO_DEPTH = 32;

    private final Sugar sugar;
    private final Map<String, FunctionDecl> functions = new HashMap<>();

    private VJavaCoreDesugarer(Sugar sugar) {
        this.sugar = sugar;
    }

    static List<Decl> apply(List<Decl> decls, Sugar sugar) {
        VJavaCoreDesugarer d = new VJavaCoreDesugarer(sugar);
        for (Decl decl : decls) {
            if (decl instanceof FunctionDecl fd) {
                d.functions.put(fd.name(), fd);
            }
        }
        List<Decl> out = new ArrayList<>();
        for (Decl decl : decls) {
            out.add(d.decl(decl));
        }
        return out;
    }

    private Decl decl(Decl decl) {
        if (decl instanceof FunctionDecl fd) {
            return function(fd);
        }
        if (decl instanceof ImplDecl impl) {
            List<MethodSig> methods = new ArrayList<>();
            for (MethodSig m : impl.methods()) {
                methods.add(!m.hasBody() ? m : new MethodSig(m.name(), m.params(), m.returnType(), m.pos(),
                        body(m.body(), m.params(), m.returnType())));
            }
            return new ImplDecl(impl.traitName(), impl.target(), methods, impl.pos());
        }
        if (decl instanceof LetDecl let) {
            Expr value = new Body(Set.of(), null).expr(let.value());
            return new LetDecl(let.name(), let.type(), value, let.mutable(), let.exported(), let.pos());
        }
        return decl;
    }

    private FunctionDecl function(FunctionDecl fd) {
        return new FunctionDecl(fd.name(), fd.typeParams(), fd.params(), fd.returnType(), fd.async(), fd.exported(),
                body(fd.body(), fd.params(), fd.returnType()), fd.pos(), fd.typeParamDecls(), fd.annotations());
    }

    private List<Stmt> body(List<Stmt> body, List<Param> params, TypeRef returnType) {
        Set<String> locals = new HashSet<>();
        for (Param p : params) {
            locals.add(p.name());
        }
        VJavaAstMapper collector = new VJavaAstMapper() {
            @Override
            String binder(String name) {
                locals.add(name);
                return name;
            }
        };
        collector.block(body);
        return new Body(locals, returnType).block(body);
    }

    /** Destructuring: eine Zwischenvariable und je gebundenem Namen ein einarmiges {@code match}. */
    static void destructure(Sugar sugar, Pattern pattern, Expr value, boolean mutable, Pos pos, List<Stmt> out) {
        Pos syn = new Pos(pos.sourceFile(), pos.line(), 0);
        String tmp = sugar.gensym("$d");
        out.add(new LetStmt(tmp, null, value, false, syn));
        Set<String> names = new java.util.LinkedHashSet<>();
        new VJavaAstMapper() {
            @Override
            String binder(String name) {
                names.add(name);
                return name;
            }
        }.pattern(pattern);
        for (String name : names) {
            out.add(new LetStmt(name, null, matchOne(new Name(tmp, syn), pattern, new Name(name, syn), syn), mutable,
                    syn));
        }
    }

    static Expr matchOne(Expr scrutinee, Pattern pattern, Expr body, Pos syn) {
        return new Match(scrutinee, List.of(new MatchArm(pattern, null, body, syn)), syn);
    }

    /** Umschreibung eines Funktionsrumpfs. */
    private final class Body extends VJavaAstMapper {
        private final Set<String> locals;
        private final TypeRef returnType;
        /** Ziel für vorgezogene {@code ?}-Anweisungen der laufenden Anweisung, sonst {@code null}. */
        private List<Stmt> hoist;
        private int depth;

        Body(Set<String> locals, TypeRef returnType) {
            this.locals = locals;
            this.returnType = returnType;
        }

        @Override
        void statement(Stmt s, List<Stmt> out) {
            if (s instanceof ExprStmt es && es.expr() instanceof Call c && c.callee() instanceof Name n
                    && !locals.contains(n.name()) && sugar.macros.containsKey(n.name())) {
                expand(n.name(), c, out);
                return;
            }
            if (s instanceof LocalFunStmt lf) {
                out.add(new LocalFunStmt(function(lf.decl()), lf.pos()));
                return;
            }
            List<Stmt> saved = hoist;
            hoist = hoistable(s) ? out : null;
            List<Stmt> result = new ArrayList<>();
            super.statement(s, result);
            out.addAll(result);
            hoist = saved;
        }

        /**
         * {@code ?} darf nur vorgezogen werden, wenn davor nichts mit Seiteneffekt ausgewertet würde; bei
         * {@code if}/{@code while}-Bedingungen ist das Vorziehen nicht zulässig.
         */
        private boolean hoistable(Stmt s) {
            Expr root = switch (s) {
                case LetStmt l -> l.value();
                case ExprStmt e -> e.expr();
                case ReturnStmt r -> r.value();
                case VJavaCoreAst.AssignStmt a -> a.value();
                case FieldAssignStmt f -> isPure(f.target()) ? f.value() : null;
                default -> null;
            };
            return root != null && tryIsFirst(root);
        }

        private boolean tryIsFirst(Expr e) {
            if (e instanceof Call c) {
                if (c.callee() instanceof Name n && n.name().equals(TRY)) {
                    return tryIsFirst(c.args().get(0));
                }
                return orderedTries(c.callee(), c.args());
            }
            return switch (e) {
                case VJavaCoreAst.Binary b -> b.op().equals("&&") || b.op().equals("||")
                        ? tryIsFirst(b.left()) && !containsTry(b.right())
                        : orderedTries(b.left(), List.of(b.right()));
                case Unary u -> tryIsFirst(u.operand());
                case FieldAccess f -> tryIsFirst(f.target());
                case TupleLit t -> orderedTries(null, t.items());
                case ListLit l -> orderedTries(null, l.items());
                default -> !containsTry(e);
            };
        }

        private boolean orderedTries(Expr first, List<Expr> rest) {
            List<Expr> items = new ArrayList<>();
            if (first != null) {
                items.add(first);
            }
            items.addAll(rest);
            boolean impureSeen = false;
            for (Expr item : items) {
                if (containsTry(item) && (impureSeen || !tryIsFirst(item))) {
                    return false;
                }
                impureSeen |= !containsTry(item) && !isPure(item);
            }
            return true;
        }

        private boolean isPure(Expr e) {
            return e instanceof Name || isConstant(e);
        }

        private boolean containsTry(Expr e) {
            boolean[] found = new boolean[1];
            new VJavaAstMapper() {
                @Override
                String reference(String name) {
                    found[0] |= name.equals(TRY);
                    return name;
                }
            }.expr(e);
            return found[0];
        }

        @Override
        Expr expr(Expr e) {
            // Unterhalb bedingt oder später ausgewerteter Knoten darf nichts vorgezogen werden
            if (e instanceof Lambda || e instanceof VJavaCoreAst.IfExpr || e instanceof Match
                    || e instanceof VJavaCoreAst.Elvis) {
                List<Stmt> saved = hoist;
                hoist = null;
                Expr out = super.expr(e);
                hoist = saved;
                return out;
            }
            return super.expr(e);
        }

        @Override
        Expr call(Call c) {
            if (c.callee() instanceof Name n) {
                if (n.name().equals(TRY)) {
                    return tryOperator(expr(c.args().get(0)), c.pos());
                }
                FunctionDecl fd = functions.get(n.name());
                if (fd != null && !locals.contains(n.name()) && needsBinding(fd, c.args())) {
                    return new Call(n, bind(fd, c), c.pos());
                }
            }
            for (Expr a : c.args()) {
                if (a instanceof Call m && m.callee() instanceof Name n
                        && (n.name().startsWith(NAMED) || n.name().equals(SPREAD))) {
                    throw error(c.pos(), "Benannte und gespreizte Argumente sind nur beim direkten Aufruf einer "
                            + "Funktion desselben Moduls möglich");
                }
            }
            return super.call(c);
        }

        private Expr tryOperator(Expr operand, Pos pos) {
            String kind = returnType instanceof NamedTypeRef t ? t.name() : "";
            if (!kind.equals("Result") && !kind.equals("Option") || hoist == null) {
                return new Call(new Name(INVALID_TRY, pos), List.of(operand), pos);
            }
            Pos syn = new Pos(pos.sourceFile(), pos.line(), 0);
            String tmp = sugar.gensym("$r");
            String payload = sugar.gensym("$e");
            boolean result = kind.equals("Result");
            Pattern failure = new CtorPattern(result ? "Err" : "None",
                    result ? List.of(new WildcardPattern(syn)) : List.of(), syn);
            Expr isFailure = new Match(new Name(tmp, syn), List.of(
                    new MatchArm(failure, null, new BoolLit(true, syn), syn),
                    new MatchArm(new WildcardPattern(syn), null, new BoolLit(false, syn), syn)), syn);
            Expr propagated = result
                    ? matchOne(new Name(tmp, syn),
                            new CtorPattern("Err", List.of(new BindPattern(payload, syn)), syn),
                            new Call(new Name("Err", syn), List.of(new Name(payload, syn)), syn), syn)
                    : new Name("None", syn);
            hoist.add(new LetStmt(tmp, null, operand, false, syn));
            hoist.add(new IfStmt(List.of(new CondBranch(isFailure,
                    List.of(new ReturnStmt(propagated, syn)))), List.of(), syn));
            Pattern success = new CtorPattern(result ? "Ok" : "Some", List.of(new BindPattern(payload, syn)), syn);
            return matchOne(new Name(tmp, syn), success, new Name(payload, syn), syn);
        }

        private boolean needsBinding(FunctionDecl fd, List<Expr> args) {
            for (Param p : fd.params()) {
                if (sugar.variadic.containsKey(p)) {
                    return true;
                }
            }
            for (Expr a : args) {
                if (a instanceof Call m && m.callee() instanceof Name n && n.name().startsWith(NAMED)) {
                    return true;
                }
            }
            return args.size() < fd.params().size()
                    && fd.params().stream().anyMatch(sugar.defaults::containsKey);
        }

        private List<Expr> bind(FunctionDecl fd, Call c) {
            Expr[] slots = new Expr[fd.params().size()];
            List<Expr> rest = new ArrayList<>();
            Expr spread = null;
            int position = 0;
            boolean named = false;
            for (Expr a : c.args()) {
                String marker = a instanceof Call m && m.callee() instanceof Name n ? n.name() : "";
                if (marker.startsWith(NAMED)) {
                    named = true;
                    String name = marker.substring(NAMED.length());
                    int index = indexOf(fd, name);
                    if (index < 0) {
                        throw error(c.pos(), "'" + fd.name() + "' hat keinen Parameter '" + name + "'");
                    }
                    if (slots[index] != null) {
                        throw error(c.pos(), "Parameter '" + name + "' ist doppelt belegt");
                    }
                    slots[index] = expr(((Call) a).args().get(0));
                } else if (named) {
                    throw error(c.pos(), "Positionsargument nach benanntem Argument");
                } else if (position < fd.params().size()
                        && sugar.variadic.containsKey(fd.params().get(position))) {
                    if (marker.equals(SPREAD)) {
                        spread = expr(((Call) a).args().get(0));
                    } else {
                        rest.add(expr(a));
                    }
                } else if (position >= fd.params().size()) {
                    throw error(c.pos(), "Zu viele Argumente für '" + fd.name() + "'");
                } else if (marker.equals(SPREAD)) {
                    throw error(c.pos(), "'..' ist nur für variadische Parameter erlaubt");
                } else {
                    slots[position++] = expr(a);
                }
            }
            if (spread != null && !rest.isEmpty()) {
                throw error(c.pos(), "Gespreizte Liste und Einzelargumente lassen sich nicht mischen");
            }
            for (int i = 0; i < slots.length; i++) {
                Param p = fd.params().get(i);
                if (sugar.variadic.containsKey(p)) {
                    if (slots[i] != null && (spread != null || !rest.isEmpty())) {
                        throw error(c.pos(), "Parameter '" + p.name() + "' ist doppelt belegt");
                    }
                    if (slots[i] == null) {
                        slots[i] = spread != null ? spread : new ListLit(rest, c.pos());
                    }
                } else if (slots[i] == null) {
                    slots[i] = sugar.defaults.get(p);
                    if (slots[i] == null) {
                        throw error(c.pos(), "Argument für Parameter '" + p.name() + "' fehlt");
                    }
                }
            }
            return List.of(slots);
        }

        private void expand(String name, Call c, List<Stmt> out) {
            Macro macro = sugar.macros.get(name);
            if (c.args().size() != macro.params().size()) {
                throw error(c.pos(), "Makro '" + name + "' erwartet " + macro.params().size() + " Argument(e)");
            }
            if (++depth > MAX_MACRO_DEPTH) {
                throw error(c.pos(), "Makro '" + name + "' expandiert zu tief (Rekursion?)");
            }
            Set<String> bound = new HashSet<>();
            new VJavaAstMapper() {
                @Override
                String binder(String n) {
                    bound.add(n);
                    return n;
                }
            }.block(macro.body());
            Map<String, String> fresh = new HashMap<>();
            for (String n : bound) {
                fresh.put(n, sugar.gensym(n));
            }
            VJavaAstMapper hygiene = new VJavaAstMapper() {
                @Override
                String binder(String n) {
                    return fresh.getOrDefault(n, n);
                }

                @Override
                String reference(String n) {
                    return fresh.getOrDefault(n, n);
                }

                @Override
                Expr call(Call inner) {
                    if (inner.callee() instanceof Name n && n.name().equals("unquote")) {
                        return argument(inner);
                    }
                    return super.call(inner);
                }

                @Override
                void statement(Stmt s, List<Stmt> result) {
                    if (s instanceof VJavaCoreAst.AssignStmt a && a.name().startsWith("$unquote$")) {
                        String param = a.name().substring("$unquote$".length());
                        if (!(c.args().get(index(param, a.pos())) instanceof Name target)) {
                            throw error(c.pos(), "Zuweisungsziel '" + param + "' muss eine Variable sein");
                        }
                        result.add(new VJavaCoreAst.AssignStmt(target.name(), expr(a.value()), a.pos()));
                        return;
                    }
                    super.statement(s, result);
                }

                private Expr argument(Call unquote) {
                    if (unquote.args().size() != 1 || !(unquote.args().get(0) instanceof Name p)) {
                        throw error(unquote.pos(), "unquote erwartet genau einen Makroparameter");
                    }
                    return c.args().get(index(p.name(), unquote.pos()));
                }

                private int index(String param, Pos pos) {
                    int i = macro.params().indexOf(param);
                    if (i < 0) {
                        throw error(pos, "'" + param + "' ist kein Parameter von '" + name + "'");
                    }
                    return i;
                }
            };
            // unquote-Argumente stammen aus dem Aufrufer und werden bewusst nicht umbenannt
            for (Stmt s : hygiene.block(macro.body())) {
                statement(s, out);
            }
            depth--;
        }
    }

    private static int indexOf(FunctionDecl fd, String name) {
        for (int i = 0; i < fd.params().size(); i++) {
            if (fd.params().get(i).name().equals(name)) {
                return i;
            }
        }
        return -1;
    }

    /** Konstante Ausdrücke: als Standardwert zulässig, weil sie im Aufrufer nichts einfangen können. */
    static boolean isConstant(Expr e) {
        return switch (e) {
            case VJavaCoreAst.IntLit ignored -> true;
            case VJavaCoreAst.FloatLit ignored -> true;
            case VJavaCoreAst.StringLit ignored -> true;
            case BoolLit ignored -> true;
            case UnitLit ignored -> true;
            case VJavaCoreAst.NullLit ignored -> true;
            case Unary u -> isConstant(u.operand());
            case TupleLit t -> t.items().stream().allMatch(VJavaCoreDesugarer::isConstant);
            case ListLit l -> l.items().stream().allMatch(VJavaCoreDesugarer::isConstant);
            default -> false;
        };
    }

    private static VJavaParseException error(Pos pos, String message) {
        return new VJavaParseException(pos.sourceFile(), pos.line(), message);
    }
}
