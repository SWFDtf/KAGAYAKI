package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Binary;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FieldAssignStmt;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.ImplDecl;
import de.swfdtf.parser.VJavaCoreAst.IntLit;
import de.swfdtf.parser.VJavaCoreAst.LetDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ListLit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.Pos;
import de.swfdtf.parser.VJavaCoreAst.Stmt;
import de.swfdtf.parser.VJavaCoreAst.TraitDecl;
import de.swfdtf.parser.VJavaCoreAst.Unary;
import de.swfdtf.parser.VJavaDiagnostic.Code;
import de.swfdtf.parser.VJavaModuleSystem.LinkResult;
import de.swfdtf.parser.VJavaModuleSystem.LinkedModule;
import de.swfdtf.parser.VJavaModuleSystem.Lookup;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Zusätzliche statische Prüfungen über dem gelinkten Programm: Orphan-Rule ({@code #1112}), Effekte
 * ({@code #1113}), {@code @pure} ({@code #1070}), {@code @deprecated} ({@code #1069}) und konstante
 * Refinement-Verletzungen ({@code #1114}).
 */
final class VJavaSemanticChecks {

    private static final String EFFECT = "effect:";
    private static final String DEPRECATED = "deprecated:";

    private final List<VJavaDiagnostic> diags = new ArrayList<>();

    private VJavaSemanticChecks() {
    }

    static List<VJavaDiagnostic> run(LinkResult linked) {
        VJavaSemanticChecks checks = new VJavaSemanticChecks();
        for (LinkedModule m : linked.modules()) {
            checks.module(m);
        }
        return checks.diags;
    }

    private void module(LinkedModule m) {
        Set<String> traits = new HashSet<>();
        Set<String> globals = new HashSet<>();
        for (Decl d : m.unit().decls()) {
            if (d instanceof TraitDecl t) {
                traits.add(t.name());
            } else if (d instanceof LetDecl l) {
                globals.add(l.name());
            }
        }
        for (Decl d : m.unit().decls()) {
            if (d instanceof ImplDecl impl) {
                orphan(m, impl, traits);
            } else if (d instanceof FunctionDecl f) {
                calls(m, f);
                if (f.hasAnnotation("pure")) {
                    purity(m, f, f, globals, new HashSet<>());
                }
            } else if (d instanceof LetDecl l) {
                new VJavaAstRewriter(e -> {
                    refinement(m, e);
                    return e;
                }, List::of).expr(l.value());
            }
        }
    }

    private void orphan(LinkedModule m, ImplDecl impl, Set<String> traits) {
        String target = impl.target() instanceof NamedTypeRef n && n.qualifier() == null ? n.name() : null;
        if (!traits.contains(impl.traitName()) && (target == null || !m.ownTypes().containsKey(target))) {
            diags.add(VJavaDiagnostic.error(Code.ORPHAN_IMPL_FORBIDDEN, "impl " + impl.traitName() + " for "
                    + (target != null ? target : "<Typ>") + ": weder Trait noch Zieltyp stammen aus Modul '"
                    + m.name() + "'", impl.pos()));
        }
    }

    private static FunctionDecl callee(LinkedModule m, Expr callee) {
        Lookup lookup = null;
        if (callee instanceof Name n) {
            lookup = m.lookupValue(n.name());
        } else if (callee instanceof FieldAccess fa && fa.target() instanceof Name alias
                && m.isNamespace(alias.name())) {
            lookup = m.lookupQualifiedValue(alias.name(), fa.field());
        }
        return lookup != null && lookup.found() && lookup.symbol().declaration() instanceof FunctionDecl f ? f : null;
    }

    private static Set<String> effects(FunctionDecl f) {
        return f.annotations().stream().filter(a -> a.startsWith(EFFECT)).map(a -> a.substring(EFFECT.length()))
                .collect(Collectors.toCollection(java.util.TreeSet::new));
    }

    private void calls(LinkedModule m, FunctionDecl f) {
        Set<String> declared = effects(f);
        VJavaAstRewriter.visit(f.body(), s -> {
        }, e -> {
            refinement(m, e);
            if (!(e instanceof Call c)) {
                return;
            }
            FunctionDecl target = callee(m, c.callee());
            if (target == null) {
                return;
            }
            Set<String> missing = effects(target);
            missing.removeAll(declared);
            if (!missing.isEmpty()) {
                diags.add(VJavaDiagnostic.error(Code.UNDECLARED_EFFECT, "'" + f.name() + "' ruft '" + target.name()
                        + "' mit Effekt !" + String.join(" !", missing) + " auf, deklariert ihn aber nicht",
                        c.pos()));
            }
            String hint = target.annotations().stream().filter(a -> a.startsWith(DEPRECATED)).findFirst()
                    .orElse(null);
            if (hint != null && target != f) {
                diags.add(VJavaDiagnostic.warning(Code.DEPRECATED_SYMBOL, "'" + target.name() + "' ist veraltet: "
                        + hint.substring(DEPRECATED.length()), c.pos()));
            }
        });
    }

    /** Meldet Schreibzugriffe auf globalen Zustand, auch über aufgerufene Funktionen desselben Moduls. */
    private void purity(LinkedModule m, FunctionDecl root, FunctionDecl f, Set<String> globals,
                        Set<FunctionDecl> visited) {
        if (!visited.add(f)) {
            return;
        }
        Set<String> locals = new HashSet<>();
        f.params().forEach(p -> locals.add(p.name()));
        VJavaAstRewriter.visit(f.body(), s -> {
            if (s instanceof LetStmt l) {
                locals.add(l.name());
            }
        }, e -> {
        });
        VJavaAstRewriter.visit(f.body(), s -> {
            String written = null;
            Pos pos = s.pos();
            if (s instanceof AssignStmt a) {
                written = a.name();
            } else if (s instanceof FieldAssignStmt fa) {
                Expr target = fa.target();
                while (target instanceof FieldAccess inner) {
                    target = inner.target();
                }
                written = target instanceof Name n ? n.name() : null;
            }
            if (written != null
                    && (written.startsWith("$") || globals.contains(written) && !locals.contains(written))) {
                diags.add(VJavaDiagnostic.error(Code.IMPURE_IN_PURE_FN, "@pure fn '" + root.name()
                        + "' schreibt globale Variable '" + written + "'"
                        + (f == root ? "" : " (über '" + f.name() + "')"), pos));
            }
        }, e -> {
            if (e instanceof Call c && callee(m, c.callee()) instanceof FunctionDecl target) {
                purity(m, root, target, globals, visited);
            }
        });
    }

    private void refinement(LinkedModule m, Expr e) {
        if (!(e instanceof Call c) || !(c.callee() instanceof Name n)) {
            return;
        }
        if (n.name().equals(VJavaLowering.REFINE)) {
            outOfRange(c.args().get(0), ((IntLit) c.args().get(1)).value(), ((IntLit) c.args().get(2)).value());
        } else if (n.name().equals(VJavaLowering.NON_EMPTY) && c.args().get(0) instanceof ListLit list
                && list.items().isEmpty()) {
            diags.add(VJavaDiagnostic.error(Code.REFINEMENT_OUT_OF_RANGE, "Leere Liste für NonEmptyList", list.pos()));
        } else if (callee(m, c.callee()) instanceof FunctionDecl target) {
            // Konstante Argumente gegen die Parameter-Guards der Zielfunktion prüfen
            for (Stmt s : target.body()) {
                if (s instanceof VJavaCoreAst.ExprStmt es && es.expr() instanceof Call g
                        && g.callee() instanceof Name gn && gn.name().equals(VJavaLowering.REFINE)
                        && g.args().get(0) instanceof Name param) {
                    for (int i = 0; i < c.args().size() && i < target.params().size(); i++) {
                        if (target.params().get(i).name().equals(param.name())) {
                            outOfRange(c.args().get(i), ((IntLit) g.args().get(1)).value(),
                                    ((IntLit) g.args().get(2)).value());
                        }
                    }
                }
            }
        }
    }

    private void outOfRange(Expr value, long lo, long hi) {
        Long v = constant(value);
        if (v != null && (v < lo || v >= hi)) {
            diags.add(VJavaDiagnostic.error(Code.REFINEMENT_OUT_OF_RANGE,
                    "Wert " + v + " liegt außerhalb von Int<" + lo + ".." + hi + ">", value.pos()));
        }
    }

    private static Long constant(Expr e) {
        if (e instanceof IntLit i) {
            return i.value();
        }
        if (e instanceof Unary u && u.op().equals("-")) {
            Long v = constant(u.operand());
            return v == null ? null : -v;
        }
        if (e instanceof Binary b) {
            Long l = constant(b.left());
            Long r = constant(b.right());
            if (l != null && r != null) {
                return switch (b.op()) {
                    case "+" -> l + r;
                    case "-" -> l - r;
                    case "*" -> l * r;
                    default -> null;
                };
            }
        }
        return null;
    }
}
