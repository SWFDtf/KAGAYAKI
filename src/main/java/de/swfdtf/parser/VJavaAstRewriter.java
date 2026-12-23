package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Await;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.CondBranch;
import de.swfdtf.parser.VJavaCoreAst.Elvis;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FieldAssignStmt;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.IfExpr;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.LocalFunStmt;
import de.swfdtf.parser.VJavaCoreAst.Match;
import de.swfdtf.parser.VJavaCoreAst.MatchArm;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.SafeFieldAccess;
import de.swfdtf.parser.VJavaCoreAst.SelectArm;
import de.swfdtf.parser.VJavaCoreAst.SelectStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.TaskScopeStmt;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * Paketinterner Umschreiber der Kernsprach-AST: bildet Ausdrücke (von innen nach außen) und Anweisungen ab
 * (eine Anweisung darf durch mehrere ersetzt oder entfernt werden). Auch als Besucher nutzbar.
 */
final class VJavaAstRewriter {

    private final UnaryOperator<Expr> exprFn;
    private final Function<Stmt, List<Stmt>> stmtFn;

    VJavaAstRewriter(UnaryOperator<Expr> exprFn, Function<Stmt, List<Stmt>> stmtFn) {
        this.exprFn = exprFn;
        this.stmtFn = stmtFn;
    }

    /** Schreibt nur Ausdrücke um; Anweisungen bleiben erhalten. */
    VJavaAstRewriter(UnaryOperator<Expr> exprFn) {
        this(exprFn, List::of);
    }

    /** Besucht alle Anweisungen und Ausdrücke eines Rumpfs, ohne ihn zu verändern. */
    static void visit(List<Stmt> body, Consumer<Stmt> stmts, Consumer<Expr> exprs) {
        new VJavaAstRewriter(e -> {
            exprs.accept(e);
            return e;
        }, s -> {
            stmts.accept(s);
            return List.of(s);
        }).body(body);
    }

    /** Kopie einer Funktion mit neuem Rumpf. */
    static FunctionDecl withBody(FunctionDecl f, List<Stmt> body) {
        return new FunctionDecl(f.name(), f.typeParams(), f.params(), f.returnType(), f.async(), f.exported(), body,
                f.pos(), f.typeParamDecls(), f.annotations());
    }

    List<Stmt> body(List<Stmt> body) {
        if (body == null) {
            return null;
        }
        List<Stmt> out = new ArrayList<>(body.size());
        for (Stmt s : body) {
            out.addAll(stmtFn.apply(children(s)));
        }
        return out;
    }

    private Stmt children(Stmt s) {
        return switch (s) {
            case LetStmt l -> new LetStmt(l.name(), l.type(), expr(l.value()), l.mutable(), l.pos());
            case AssignStmt a -> new AssignStmt(a.name(), expr(a.value()), a.pos());
            case FieldAssignStmt f -> new FieldAssignStmt(expr(f.target()), f.field(), expr(f.value()), f.pos());
            case ExprStmt e -> new ExprStmt(expr(e.expr()), e.pos());
            case ReturnStmt r -> new ReturnStmt(expr(r.value()), r.pos());
            case IfStmt i -> {
                List<CondBranch> branches = new ArrayList<>();
                for (CondBranch b : i.branches()) {
                    branches.add(new CondBranch(expr(b.condition()), body(b.body())));
                }
                yield new IfStmt(branches, body(i.elseBody()), i.pos());
            }
            case WhileStmt w -> new WhileStmt(expr(w.condition()), body(w.body()), w.pos());
            case LocalFunStmt f -> new LocalFunStmt(withBody(f.decl(), body(f.decl().body())), f.pos());
            case SelectStmt sel -> {
                List<SelectArm> arms = new ArrayList<>();
                for (SelectArm a : sel.arms()) {
                    arms.add(new SelectArm(a.kind(), expr(a.channel()), expr(a.value()), a.bind(), body(a.body()),
                            a.pos()));
                }
                yield new SelectStmt(arms, body(sel.elseBody()), sel.pos());
            }
            case TaskScopeStmt t -> new TaskScopeStmt(t.name(), body(t.body()), t.pos());
        };
    }

    Expr expr(Expr e) {
        if (e == null) {
            return null;
        }
        Expr mapped = switch (e) {
            case FieldAccess f -> new FieldAccess(expr(f.target()), f.field(), f.pos());
            case SafeFieldAccess f -> new SafeFieldAccess(expr(f.target()), f.field(), f.pos());
            case Call c -> new Call(expr(c.callee()), exprs(c.args()), c.pos());
            case Lambda l -> new Lambda(l.params(), expr(l.body()), l.pos());
            case Binary b -> new Binary(b.op(), expr(b.left()), expr(b.right()), b.pos());
            case Unary u -> new Unary(u.op(), expr(u.operand()), u.pos());
            case IfExpr i -> new IfExpr(expr(i.condition()), expr(i.then()), expr(i.otherwise()), i.pos());
            case Match m -> {
                List<MatchArm> arms = new ArrayList<>();
                for (MatchArm a : m.arms()) {
                    arms.add(new MatchArm(a.pattern(), expr(a.guard()), expr(a.body()), a.pos()));
                }
                yield new Match(expr(m.scrutinee()), arms, m.pos());
            }
            case Await a -> new Await(expr(a.operand()), a.pos());
            case Elvis el -> new Elvis(expr(el.left()), expr(el.right()), el.pos());
            case TupleLit t -> new TupleLit(exprs(t.items()), t.pos());
            case ListLit l -> new ListLit(exprs(l.items()), l.pos());
            default -> e;
        };
        return exprFn.apply(mapped);
    }

    private List<Expr> exprs(List<Expr> list) {
        List<Expr> out = new ArrayList<>(list.size());
        for (Expr e : list) {
            out.add(expr(e));
        }
        return out;
    }
}
