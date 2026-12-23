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
import de.swfdtf.parser.VJavaCoreAst.IfExpr;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.Lambda;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Strukturerhaltende Umschreibung der skalaren Teilsprache (Grundlage für {@code #1122} bis {@code #1124}).
 * Kinder werden zuerst umgeschrieben; nicht aufgeführte Knoten (z. B. {@code match}) bleiben unverändert.
 */
final class VJavaAstRewriter {

    private final UnaryOperator<Expr> fn;

    VJavaAstRewriter(UnaryOperator<Expr> fn) {
        this.fn = fn;
    }

    Expr expr(Expr e) {
        if (e == null) {
            return null;
        }
        Expr out = switch (e) {
            case Binary b -> new Binary(b.op(), expr(b.left()), expr(b.right()), b.pos());
            case Unary u -> new Unary(u.op(), expr(u.operand()), u.pos());
            case Call c -> new Call(expr(c.callee()), c.args().stream().map(this::expr).toList(), c.pos());
            case FieldAccess f -> new FieldAccess(expr(f.target()), f.field(), f.pos());
            case IfExpr i -> new IfExpr(expr(i.condition()), expr(i.then()), expr(i.otherwise()), i.pos());
            case Lambda l -> new Lambda(l.params(), expr(l.body()), l.pos());
            case Elvis v -> new Elvis(expr(v.left()), expr(v.right()), v.pos());
            case Await a -> new Await(expr(a.operand()), a.pos());
            case TupleLit t -> new TupleLit(t.items().stream().map(this::expr).toList(), t.pos());
            case ListLit l -> new ListLit(l.items().stream().map(this::expr).toList(), l.pos());
            default -> e;
        };
        return fn.apply(out);
    }

    List<Stmt> stmts(List<Stmt> body) {
        List<Stmt> out = new ArrayList<>(body.size());
        for (Stmt s : body) {
            out.add(stmt(s));
        }
        return out;
    }

    Stmt stmt(Stmt s) {
        return switch (s) {
            case LetStmt l -> new LetStmt(l.name(), l.type(), expr(l.value()), l.mutable(), l.pos());
            case AssignStmt a -> new AssignStmt(a.name(), expr(a.value()), a.pos());
            case FieldAssignStmt f -> new FieldAssignStmt(expr(f.target()), f.field(), expr(f.value()), f.pos());
            case ExprStmt x -> new ExprStmt(expr(x.expr()), x.pos());
            case ReturnStmt r -> new ReturnStmt(expr(r.value()), r.pos());
            case IfStmt i -> new IfStmt(i.branches().stream()
                    .map(b -> new CondBranch(expr(b.condition()), stmts(b.body()))).toList(), stmts(i.elseBody()),
                    i.pos());
            case WhileStmt w -> new WhileStmt(expr(w.condition()), stmts(w.body()), w.pos());
            default -> s;
        };
    }
}
