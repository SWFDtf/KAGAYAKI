package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.AssignStmt;
import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FieldAssignStmt;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.LetStmt;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.Stmt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Escape-Analyse mit Scalar-Replacement ({@code #1066}): lokale, nicht entkommende {@code struct}/{@code record}-
 * Instanzen werden vor der Typprüfung in einzelne skalare Variablen {@code name$feld} zerlegt, sodass
 * {@link VJavaBytecodeEmitter} sie ohne Heap-Allokation in JVM-Slots übersetzt. Ein Wert entkommt, sobald sein
 * Name anders als in {@code v.feld}, {@code v.feld = …} oder {@code v = Typ(…)} verwendet wird.
 */
public final class VJavaScalarReplacement {

    private final Map<String, RecordDecl> records = new HashMap<>();
    private int temps;

    private VJavaScalarReplacement() {
    }

    /**
     * Zerlegt alle nicht entkommenden lokalen Records der Funktionen eines Moduls.
     *
     * @param unit geparste Moduleinheit
     * @return umgeschriebene Einheit
     */
    public static ModuleUnit apply(ModuleUnit unit) {
        VJavaScalarReplacement sr = new VJavaScalarReplacement();
        for (Decl d : unit.decls()) {
            if (d instanceof RecordDecl r && r.typeParams().isEmpty()) {
                sr.records.put(r.name(), r);
            }
        }
        List<Decl> decls = new ArrayList<>();
        for (Decl d : unit.decls()) {
            decls.add(d instanceof FunctionDecl f ? sr.function(f) : d);
        }
        return new ModuleUnit(unit.name(), unit.sourceFile(), unit.imports(), decls);
    }

    private FunctionDecl function(FunctionDecl f) {
        Map<String, RecordDecl> candidates = new HashMap<>();
        Map<String, Integer> declarations = new HashMap<>();
        f.params().forEach(p -> declarations.merge(p.name(), 1, Integer::sum));
        VJavaAstRewriter.visit(f.body(), s -> {
            if (s instanceof LetStmt l) {
                declarations.merge(l.name(), 1, Integer::sum);
                RecordDecl r = constructed(l.value());
                if (r != null) {
                    candidates.put(l.name(), r);
                }
            }
        }, e -> {
        });
        candidates.keySet().removeIf(n -> declarations.get(n) > 1);
        // Zulässige Namensvorkommen (Ziel eines Feldzugriffs) von entkommenden trennen
        Map<Expr, Boolean> fieldTargets = new IdentityHashMap<>();
        List<String> escaped = new ArrayList<>();
        VJavaAstRewriter.visit(f.body(), s -> {
            if (s instanceof AssignStmt a && candidates.containsKey(a.name())
                    && constructed(a.value()) != candidates.get(a.name())) {
                escaped.add(a.name());
            } else if (s instanceof FieldAssignStmt fa && fa.target() instanceof Name n) {
                fieldTargets.put(n, true);
            }
        }, e -> {
            if (e instanceof FieldAccess fa && fa.target() instanceof Name n) {
                fieldTargets.put(n, true);
            }
        });
        VJavaAstRewriter.visit(f.body(), s -> {
        }, e -> {
            if (e instanceof Name n && !fieldTargets.containsKey(n)) {
                escaped.add(n.name());
            }
        });
        escaped.forEach(candidates::remove);
        if (candidates.isEmpty()) {
            return f;
        }
        return VJavaAstRewriter.withBody(f, rewrite(f.body(), candidates));
    }

    private List<Stmt> rewrite(List<Stmt> body, Map<String, RecordDecl> candidates) {
        return new VJavaAstRewriter(e -> e instanceof FieldAccess fa && fa.target() instanceof Name n
                && candidates.containsKey(n.name()) ? new Name(n.name() + "$" + fa.field(), fa.pos()) : e, s -> {
                    if (s instanceof LetStmt l && candidates.containsKey(l.name())) {
                        RecordDecl r = candidates.get(l.name());
                        List<Expr> args = ((Call) l.value()).args();
                        List<Stmt> out = new ArrayList<>();
                        for (int i = 0; i < r.fields().size(); i++) {
                            out.add(new LetStmt(l.name() + "$" + r.fields().get(i).name(), r.fields().get(i).type(),
                                    args.get(i), true, l.pos()));
                        }
                        return out;
                    }
                    if (s instanceof AssignStmt a && candidates.containsKey(a.name())) {
                        RecordDecl r = candidates.get(a.name());
                        List<Expr> args = ((Call) a.value()).args();
                        List<Stmt> out = new ArrayList<>();
                        List<Stmt> assigns = new ArrayList<>();
                        for (int i = 0; i < r.fields().size(); i++) {
                            String tmp = a.name() + "$t" + temps++;
                            out.add(new LetStmt(tmp, r.fields().get(i).type(), args.get(i), false, a.pos()));
                            assigns.add(new AssignStmt(a.name() + "$" + r.fields().get(i).name(),
                                    new Name(tmp, a.pos()), a.pos()));
                        }
                        out.addAll(assigns);
                        return out;
                    }
                    if (s instanceof FieldAssignStmt fa && fa.target() instanceof Name n
                            && candidates.containsKey(n.name())) {
                        return List.of(new AssignStmt(n.name() + "$" + fa.field(), fa.value(), fa.pos()));
                    }
                    return List.of(s);
                }).body(body);
    }

    private RecordDecl constructed(Expr e) {
        if (e instanceof Call c && c.callee() instanceof Name n) {
            RecordDecl r = records.get(n.name());
            if (r != null && r.fields().size() == c.args().size()) {
                return r;
            }
        }
        return null;
    }
}
