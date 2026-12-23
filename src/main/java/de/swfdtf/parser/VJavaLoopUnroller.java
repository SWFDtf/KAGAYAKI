package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.IfStmt;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.WhileStmt;

import java.util.ArrayList;
import java.util.List;

/**
 * Entrollt in {@code @hot}-Funktionen Zählschleifen fester Länge ({@code #1124}): {@code var i = 0},
 * {@code while i < N:}, letzte Anweisung {@code i = i + 1}. Der Zähler wird je Kopie durch seine Konstante
 * ersetzt, sodass Indexrechnungen und Fallunterscheidungen anschließend vom {@link VJavaSsaOptimizer} gefaltet
 * werden (Multiplikationen in Indizes entfallen). Schleifen mit mehr als {@value #MAX_TRIPS} Durchläufen oder
 * mit Deklarationen im Rumpf bleiben erhalten.
 */
public final class VJavaLoopUnroller {

    /** Höchste entrollte Durchlaufzahl. */
    public static final int MAX_TRIPS = 16;

    private VJavaLoopUnroller() {
    }

    /**
     * Entrollt alle geeigneten Schleifen.
     *
     * @param unit Modul
     * @return umgeschriebenes Modul
     */
    public static ModuleUnit unroll(ModuleUnit unit) {
        List<Decl> out = new ArrayList<>();
        for (Decl d : unit.decls()) {
            out.add(d instanceof FunctionDecl fd && fd.hasAnnotation("hot")
                    ? VJavaAstRewriter.withBody(fd, block(fd.body())) : d);
        }
        return new ModuleUnit(unit.name(), unit.sourceFile(), unit.imports(), out);
    }

    private static List<Stmt> block(List<Stmt> body) {
        List<Stmt> out = new ArrayList<>();
        for (Stmt s : body) {
            if (s instanceof WhileStmt w) {
                WhileStmt inner = new WhileStmt(w.condition(), block(w.body()), w.pos());
                if (!expand(inner, out)) {
                    out.add(inner);
                }
            } else if (s instanceof IfStmt i) {
                out.add(new IfStmt(i.branches().stream()
                        .map(b -> new VJavaCoreAst.CondBranch(b.condition(), block(b.body()))).toList(),
                        block(i.elseBody()), i.pos()));
            } else {
                out.add(s);
            }
        }
        return out;
    }

    private static boolean expand(WhileStmt loop, List<Stmt> out) {
        if (!(loop.condition() instanceof Binary c && c.op().equals("<") && c.left() instanceof Name counter
                && c.right() instanceof IntLit end) || loop.body().isEmpty()) {
            return false;
        }
        Long start = null;
        for (int i = out.size() - 1; i >= 0 && start == null; i--) {
            Stmt s = out.get(i);
            if (s instanceof LetStmt l && l.name().equals(counter.name()) && l.value() instanceof IntLit v) {
                start = v.value();
            } else if (s instanceof AssignStmt a && a.name().equals(counter.name()) && a.value() instanceof IntLit v) {
                start = v.value();
            } else if (assigns(List.of(s), counter.name())) {
                return false;
            }
        }
        List<Stmt> body = loop.body().subList(0, loop.body().size() - 1);
        if (start == null || end.value() - start > MAX_TRIPS || !isIncrement(loop.body().get(loop.body().size() - 1),
                counter.name()) || assigns(body, counter.name()) || body.stream().anyMatch(s -> s instanceof LetStmt)
                || mayRebind(body)) {
            return false;
        }
        for (long i = start; i < end.value(); i++) {
            long value = i;
            VJavaAstRewriter subst = new VJavaAstRewriter(e -> e instanceof Name n && n.name().equals(counter.name())
                    ? new IntLit(value, n.pos()) : e);
            out.addAll(subst.body(body));
        }
        out.add(new AssignStmt(counter.name(), new IntLit(Math.max(start, end.value()), loop.pos()), loop.pos()));
        return true;
    }

    /** Konstrukte, die den Zählernamen neu binden können: dann wird nicht ausgerollt. */
    private static boolean mayRebind(List<Stmt> body) {
        boolean[] found = {false};
        VJavaAstRewriter.visit(body, s -> found[0] |= s instanceof VJavaCoreAst.LocalFunStmt
                || s instanceof VJavaCoreAst.SelectStmt || s instanceof VJavaCoreAst.TaskScopeStmt,
                e -> found[0] |= e instanceof VJavaCoreAst.Match);
        return found[0];
    }

    private static boolean isIncrement(Stmt s, String counter) {
        return s instanceof AssignStmt a && a.name().equals(counter) && a.value() instanceof Binary b
                && b.op().equals("+") && isName(b.left(), counter) && b.right() instanceof IntLit one
                && one.value() == 1;
    }

    private static boolean isName(Expr e, String name) {
        return e instanceof Name n && n.name().equals(name);
    }

    private static boolean assigns(List<Stmt> body, String name) {
        for (Stmt s : body) {
            boolean hit = switch (s) {
                case AssignStmt a -> a.name().equals(name);
                case WhileStmt w -> assigns(w.body(), name);
                case IfStmt i -> i.branches().stream().anyMatch(b -> assigns(b.body(), name))
                        || assigns(i.elseBody(), name);
                default -> false;
            };
            if (hit) {
                return true;
            }
        }
        return false;
    }
}
