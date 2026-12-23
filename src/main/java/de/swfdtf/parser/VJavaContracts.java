package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.ExprStmt;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.Stmt;

import java.util.ArrayList;
import java.util.List;

/**
 * Debug/Release-Schalter der Checked Contracts ({@code #1071}). Der Parser liefert das Debug-Profil (alle Prüfungen
 * aktiv); {@link #release(ModuleUnit)} entfernt sämtliche Prüfaufrufe samt Bedingungsausdrücken aus dem AST.
 */
public final class VJavaContracts {

    /** Name des internen Prüf-Builtins. */
    static final String CONTRACT = "__contract";

    private VJavaContracts() {
    }

    /**
     * Erzeugt das Release-Profil einer Moduleinheit.
     *
     * @param unit geparste Moduleinheit
     * @return Einheit ohne Vertragsprüfungen
     */
    public static ModuleUnit release(ModuleUnit unit) {
        VJavaAstRewriter strip = new VJavaAstRewriter(e -> e, s -> isContract(s) ? List.of() : List.of(s));
        List<Decl> decls = new ArrayList<>();
        for (Decl d : unit.decls()) {
            decls.add(d instanceof FunctionDecl f ? VJavaAstRewriter.withBody(f, strip.body(f.body())) : d);
        }
        return new ModuleUnit(unit.name(), unit.sourceFile(), unit.imports(), decls);
    }

    private static boolean isContract(Stmt s) {
        return s instanceof ExprStmt es && es.expr() instanceof Call c && c.callee() instanceof Name n
                && n.name().equals(CONTRACT);
    }
}
