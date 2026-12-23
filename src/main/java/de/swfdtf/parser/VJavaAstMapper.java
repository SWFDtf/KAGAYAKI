package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Await;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.BindPattern;
import de.swfdtf.parser.VJavaCoreAst.BoolLit;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.CondBranch;
import de.swfdtf.parser.VJavaCoreAst.CtorPattern;
import de.swfdtf.parser.VJavaCoreAst.Elvis;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FieldAssignStmt;
import de.swfdtf.parser.VJavaCoreAst.FloatLit;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.IfExpr;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.ListPattern;
import de.swfdtf.parser.VJavaCoreAst.LiteralPattern;
import de.swfdtf.parser.VJavaCoreAst.LocalFunStmt;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NullLit;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.Pattern;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.SafeFieldAccess;
import de.swfdtf.parser.VJavaCoreAst.SelectArm;
import de.swfdtf.parser.VJavaCoreAst.SelectStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.StringLit;
import de.swfdtf.parser.VJavaCoreAst.TaskScopeStmt;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.TuplePattern;
import de.swfdtf.parser.VJavaCoreAst.TypePattern;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.UnitLit;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;
import de.swfdtf.parser.VJavaCoreAst.WildcardPattern;

import java.util.ArrayList;
import java.util.List;

/**
 * Strukturerhaltende Umschreibung von Anweisungen und Ausdrücken der Kernsprache; Unterklassen überschreiben
 * nur die Stellen, die sie ändern (Grundlage der Zucker-Auflösung, {@code #1052}, {@code #1057}, {@code #1062}).
 */
class VJavaAstMapper {

    /** Name an einer Bindungsstelle ({@code let}, Parameter, Muster). */
    String binder(String name) {
        return name;
    }

    /** Name an einer Verwendungsstelle (Lesen und Zuweisen). */
    String reference(String name) {
        return name;
    }

    /** Aufruf; Standard: Ziel und Argumente umschreiben. */
    Expr call(Call c) {
        return new Call(expr(c.callee()), exprs(c.args()), c.pos());
    }

    final List<Stmt> block(List<Stmt> body) {
        if (body == null) {
            return null;
        }
        List<Stmt> out = new ArrayList<>();
        for (Stmt s : body) {
            statement(s, out);
        }
        return out;
    }

    /** Schreibt eine Anweisung um und hängt das Ergebnis (auch mehrere Anweisungen) an. */
    void statement(Stmt s, List<Stmt> out) {
        out.add(switch (s) {
            case LetStmt l -> {
                Expr value = expr(l.value());
                yield new LetStmt(binder(l.name()), l.type(), value, l.mutable(), l.pos());
            }
            case AssignStmt a -> new AssignStmt(reference(a.name()), expr(a.value()), a.pos());
            case FieldAssignStmt f -> new FieldAssignStmt(expr(f.target()), f.field(), expr(f.value()), f.pos());
            case ExprStmt e -> new ExprStmt(expr(e.expr()), e.pos());
            case ReturnStmt r -> new ReturnStmt(r.value() == null ? null : expr(r.value()), r.pos());
            case IfStmt i -> {
                List<CondBranch> branches = new ArrayList<>();
                for (CondBranch b : i.branches()) {
                    branches.add(new CondBranch(expr(b.condition()), block(b.body())));
                }
                yield new IfStmt(branches, block(i.elseBody()), i.pos());
            }
            case WhileStmt w -> new WhileStmt(expr(w.condition()), block(w.body()), w.pos());
            case LocalFunStmt lf -> {
                FunctionDecl fd = lf.decl();
                String name = binder(fd.name());
                List<Param> params = params(fd.params());
                yield new LocalFunStmt(new FunctionDecl(name, fd.typeParams(), params, fd.returnType(), fd.async(),
                        fd.exported(), block(fd.body()), fd.pos(), fd.typeParamDecls(), fd.annotations()), lf.pos());
            }
            case SelectStmt sel -> {
                List<SelectArm> arms = new ArrayList<>();
                for (SelectArm a : sel.arms()) {
                    arms.add(new SelectArm(a.kind(), expr(a.channel()), a.value() == null ? null : expr(a.value()),
                            a.bind() == null ? null : binder(a.bind()), block(a.body()), a.pos()));
                }
                yield new SelectStmt(arms, block(sel.elseBody()), sel.pos());
            }
            case TaskScopeStmt t -> new TaskScopeStmt(binder(t.name()), block(t.body()), t.pos());
        });
    }

    final List<Param> params(List<Param> params) {
        List<Param> out = new ArrayList<>();
        for (Param p : params) {
            out.add(new Param(binder(p.name()), p.type(), p.pos()));
        }
        return out;
    }

    final List<Expr> exprs(List<Expr> items) {
        List<Expr> out = new ArrayList<>();
        for (Expr e : items) {
            out.add(expr(e));
        }
        return out;
    }

    Expr expr(Expr e) {
        return switch (e) {
            case IntLit i -> i;
            case FloatLit f -> f;
            case StringLit s -> s;
            case BoolLit b -> b;
            case UnitLit u -> u;
            case NullLit n -> n;
            case Name n -> new Name(reference(n.name()), n.pos());
            case FieldAccess f -> new FieldAccess(expr(f.target()), f.field(), f.pos());
            case SafeFieldAccess f -> new SafeFieldAccess(expr(f.target()), f.field(), f.pos());
            case Call c -> call(c);
            case Lambda l -> {
                List<Param> params = params(l.params());
                yield new Lambda(params, expr(l.body()), l.pos());
            }
            case Binary b -> new Binary(b.op(), expr(b.left()), expr(b.right()), b.pos());
            case Unary u -> new Unary(u.op(), expr(u.operand()), u.pos());
            case IfExpr i -> new IfExpr(expr(i.condition()), expr(i.then()), expr(i.otherwise()), i.pos());
            case Elvis el -> new Elvis(expr(el.left()), expr(el.right()), el.pos());
            case TupleLit t -> new TupleLit(exprs(t.items()), t.pos());
            case ListLit l -> new ListLit(exprs(l.items()), l.pos());
            case Await a -> new Await(expr(a.operand()), a.pos());
            case Match m -> {
                Expr scrutinee = expr(m.scrutinee());
                List<MatchArm> arms = new ArrayList<>();
                for (MatchArm a : m.arms()) {
                    Pattern p = pattern(a.pattern());
                    arms.add(new MatchArm(p, a.guard() == null ? null : expr(a.guard()), expr(a.body()), a.pos()));
                }
                yield new Match(scrutinee, arms, m.pos());
            }
        };
    }

    final Pattern pattern(Pattern p) {
        return switch (p) {
            case WildcardPattern w -> w;
            case LiteralPattern l -> l;
            case BindPattern b -> new BindPattern(binder(b.name()), b.pos());
            case TypePattern t -> t.name() == null ? t : new TypePattern(t.type(), binder(t.name()), t.pos());
            case CtorPattern c -> new CtorPattern(c.name(), patterns(c.args()), c.pos());
            case TuplePattern t -> new TuplePattern(patterns(t.items()), t.pos());
            case ListPattern l -> new ListPattern(patterns(l.items()), l.hasRest(),
                    l.rest() == null ? null : binder(l.rest()), l.pos());
        };
    }

    private List<Pattern> patterns(List<Pattern> items) {
        List<Pattern> out = new ArrayList<>();
        for (Pattern p : items) {
            out.add(pattern(p));
        }
        return out;
    }
}
