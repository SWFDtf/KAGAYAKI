package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Await;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.CondBranch;
import de.swfdtf.parser.VJavaCoreAst.Decl;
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
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.ReturnStmt;
import de.swfdtf.parser.VJavaCoreAst.SafeFieldAccess;
import de.swfdtf.parser.VJavaCoreAst.SelectArm;
import de.swfdtf.parser.VJavaCoreAst.SelectStmt;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.TaskScopeStmt;
import de.swfdtf.parser.VJavaCoreAst.TupleLit;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;
import de.swfdtf.parser.VJavaDiagnostic.Code;

import java.util.ArrayList;
import java.util.List;

/**
 * Kognitive Komplexität ({@code #1167}) für Funktionen des typisierten vJava-Kerns.
 *
 * <p>Bewertung: {@code if}, {@code while}, {@code select}, {@code match} und bedingter Ausdruck erhalten
 * {@code +1 + Verschachtelungstiefe}; jedes {@code else if} und das {@code else} je {@code +1} ohne
 * Tiefenzuschlag; jede linksassoziative Kette gleicher logischer Operatoren {@code &&}/{@code ||} zählt
 * {@code +1}. Lambdas erhöhen die Tiefe, zählen selbst aber nicht. Funktionen mit einem Score über
 * {@link #THRESHOLD} erzeugen die Warnung {@link Code#HIGH_COGNITIVE_COMPLEXITY}.</p>
 */
public final class VJavaCognitiveComplexity {

    /** Schwellwert: nur Scores über diesem Wert erzeugen eine Warnung. */
    public static final int THRESHOLD = 15;

    private VJavaCognitiveComplexity() {
    }

    /**
     * Berechnet den kognitiven Komplexitäts-Score einer Funktion.
     *
     * @param fd Funktionsdeklaration
     * @return Score ({@code >= 0})
     */
    public static int score(FunctionDecl fd) {
        Counter counter = new Counter();
        counter.stmts(fd.body(), 0);
        return counter.total;
    }

    /**
     * Liefert je Funktion des Moduls mit Score über {@link #THRESHOLD} eine Warnung.
     *
     * @param unit geparstes Modul
     * @return Warnungen in Deklarationsreihenfolge
     */
    public static List<VJavaDiagnostic> analyze(ModuleUnit unit) {
        List<VJavaDiagnostic> out = new ArrayList<>();
        for (Decl decl : unit.decls()) {
            if (decl instanceof FunctionDecl fd) {
                int score = score(fd);
                if (score > THRESHOLD) {
                    out.add(VJavaDiagnostic.warning(Code.HIGH_COGNITIVE_COMPLEXITY,
                            "Funktion '" + fd.name() + "' hat kognitive Komplexität " + score
                                    + " (Schwellwert " + THRESHOLD + ")", fd.pos()));
                }
            }
        }
        return List.copyOf(out);
    }

    private static boolean isLogical(String op) {
        return "&&".equals(op) || "||".equals(op);
    }

    /** Akkumulator; lokale Funktionen werden separat bewertet und hier übersprungen. */
    private static final class Counter {

        private int total;

        void stmts(List<Stmt> list, int nesting) {
            for (Stmt stmt : list) {
                stmt(stmt, nesting);
            }
        }

        private void stmt(Stmt stmt, int n) {
            switch (stmt) {
                case LetStmt let -> expr(let.value(), n);
                case AssignStmt assign -> expr(assign.value(), n);
                case FieldAssignStmt field -> {
                    expr(field.target(), n);
                    expr(field.value(), n);
                }
                case ExprStmt exprStmt -> expr(exprStmt.expr(), n);
                case ReturnStmt ret -> expr(ret.value(), n);
                case IfStmt ifStmt -> {
                    boolean first = true;
                    for (CondBranch branch : ifStmt.branches()) {
                        total += first ? 1 + n : 1;
                        first = false;
                        expr(branch.condition(), n);
                        stmts(branch.body(), n + 1);
                    }
                    if (!ifStmt.elseBody().isEmpty()) {
                        total += 1;
                        stmts(ifStmt.elseBody(), n + 1);
                    }
                }
                case WhileStmt loop -> {
                    total += 1 + n;
                    expr(loop.condition(), n);
                    stmts(loop.body(), n + 1);
                }
                case SelectStmt select -> {
                    total += 1 + n;
                    for (SelectArm arm : select.arms()) {
                        expr(arm.channel(), n);
                        expr(arm.value(), n);
                        stmts(arm.body(), n + 1);
                    }
                    if (!select.elseBody().isEmpty()) {
                        total += 1;
                        stmts(select.elseBody(), n + 1);
                    }
                }
                case TaskScopeStmt scope -> stmts(scope.body(), n);
                case LocalFunStmt localFun -> {
                    // lokale Funktionen werden nicht in den Score der umgebenden Funktion eingerechnet
                }
                default -> {
                    // weitere Statements tragen nicht zum Score bei
                }
            }
        }

        private void expr(Expr expr, int n) {
            if (expr == null) {
                return;
            }
            switch (expr) {
                case Binary bin -> {
                    if (isLogical(bin.op()) && !(bin.left() instanceof Binary l && bin.op().equals(l.op()))) {
                        total += 1;
                    }
                    expr(bin.left(), n);
                    expr(bin.right(), n);
                }
                case IfExpr ifExpr -> {
                    total += 1 + n;
                    expr(ifExpr.condition(), n);
                    expr(ifExpr.then(), n + 1);
                    expr(ifExpr.otherwise(), n + 1);
                }
                case Match match -> {
                    total += 1 + n;
                    expr(match.scrutinee(), n);
                    for (MatchArm arm : match.arms()) {
                        expr(arm.guard(), n + 1);
                        expr(arm.body(), n + 1);
                    }
                }
                case Lambda lambda -> expr(lambda.body(), n + 1);
                case Unary unary -> expr(unary.operand(), n);
                case Await await -> expr(await.operand(), n);
                case Call call -> {
                    expr(call.callee(), n);
                    for (Expr arg : call.args()) {
                        expr(arg, n);
                    }
                }
                case FieldAccess access -> expr(access.target(), n);
                case SafeFieldAccess access -> expr(access.target(), n);
                case Elvis elvis -> {
                    expr(elvis.left(), n);
                    expr(elvis.right(), n);
                }
                case TupleLit tuple -> {
                    for (Expr item : tuple.items()) {
                        expr(item, n);
                    }
                }
                case ListLit list -> {
                    for (Expr item : list.items()) {
                        expr(item, n);
                    }
                }
                default -> {
                    // Literale und Namen tragen nicht zum Score bei
                }
            }
        }
    }
}
