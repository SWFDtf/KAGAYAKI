package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.Call;
import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.Expr;
import de.swfdtf.parser.VJavaCoreAst.FieldAccess;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.ImplDecl;
import de.swfdtf.parser.VJavaCoreAst.MethodSig;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.Name;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.TypeRef;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AST-Spezialisierungen vor der Bytecode-Erzeugung: Monomorphisierung skalarer generischer Funktionen
 * ({@code #1122}) und Devirtualisierung von Trait-Aufrufen auf konkreten skalaren Typen ({@code #1123}).
 * Listen und generische Structs werden vom Bytecode-Emitter nicht unterstützt und bleiben unverändert.
 */
public final class VJavaSpecializer {

    private static final Set<String> SCALARS = Set.of("Int", "Float", "Bool");

    private VJavaSpecializer() {
    }

    /**
     * Ersetzt eine generische Funktion durch die Fassung für konkrete Typargumente.
     *
     * @param unit     Modul
     * @param function generische Funktion
     * @param typeArgs konkrete skalare Typnamen in Parameterreihenfolge
     * @return Modul mit der Funktion {@code name__Typ...} anstelle der generischen
     * @throws IllegalArgumentException bei unbekannter Funktion oder unpassenden Typargumenten
     */
    public static ModuleUnit monomorphize(ModuleUnit unit, String function, List<String> typeArgs) {
        List<Decl> decls = new ArrayList<>(unit.decls());
        for (int i = 0; i < decls.size(); i++) {
            if (!(decls.get(i) instanceof FunctionDecl fd) || !fd.name().equals(function)) {
                continue;
            }
            if (fd.typeParams().size() != typeArgs.size() || !SCALARS.containsAll(typeArgs)) {
                throw new IllegalArgumentException("Typargumente passen nicht: " + typeArgs);
            }
            Map<String, String> bind = new HashMap<>();
            for (int t = 0; t < typeArgs.size(); t++) {
                bind.put(fd.typeParams().get(t), typeArgs.get(t));
            }
            List<Param> params = fd.params().stream()
                    .map(p -> new Param(p.name(), substitute(p.type(), bind), p.pos())).toList();
            decls.set(i, new FunctionDecl(mangle(function, typeArgs), List.of(), params,
                    substitute(fd.returnType(), bind), fd.async(), fd.exported(), fd.body(), fd.pos(), List.of(),
                    fd.annotations()));
            return new ModuleUnit(unit.name(), unit.sourceFile(), unit.imports(), decls);
        }
        throw new IllegalArgumentException("Unbekannte Funktion: " + function);
    }

    /**
     * Name der spezialisierten Funktion.
     *
     * @param function generischer Name
     * @param typeArgs Typargumente
     * @return Name
     */
    public static String mangle(String function, List<String> typeArgs) {
        return function + "__" + String.join("_", typeArgs);
    }

    private static TypeRef substitute(TypeRef ref, Map<String, String> bind) {
        if (ref instanceof NamedTypeRef n && n.args().isEmpty() && bind.containsKey(n.name())) {
            return new NamedTypeRef(null, bind.get(n.name()), List.of(), n.pos());
        }
        return ref;
    }

    /**
     * Macht aus Methoden in {@code impl Trait for Int|Float|Bool} Modulfunktionen und ersetzt Aufrufe, deren
     * Empfänger statisch diesen Typ hat, durch direkte Aufrufe.
     *
     * @param unit Modul (muss fehlerfrei typprüfbar sein)
     * @return umgeschriebenes Modul
     * @throws IllegalArgumentException bei Typfehlern
     */
    public static ModuleUnit devirtualize(ModuleUnit unit) {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkUnits(List.of(unit));
        if (checked.hasErrors()) {
            throw new IllegalArgumentException("Programm enthält Typfehler: " + checked.diagnostics());
        }
        Map<String, String> targets = new HashMap<>();
        List<Decl> lowered = new ArrayList<>();
        for (Decl d : unit.decls()) {
            if (d instanceof ImplDecl impl && impl.target() instanceof NamedTypeRef t && SCALARS.contains(t.name())) {
                for (MethodSig m : impl.methods()) {
                    if (!m.hasBody() || m.returnType() == null) {
                        continue;
                    }
                    String name = impl.traitName() + "__" + t.name() + "__" + m.name();
                    targets.put(t.name() + "." + m.name(), name);
                    List<Param> params = new ArrayList<>(m.params());
                    params.removeIf(p -> p.name().equals("self"));
                    params.add(0, new Param("self", t, m.pos()));
                    lowered.add(new FunctionDecl(name, List.of(), params, m.returnType(), false, false, m.body(),
                            m.pos()));
                }
            }
        }
        // Die Umschreibung läuft von unten nach oben; der Empfängertyp wird über den Originalknoten bestimmt.
        VJavaAstRewriter rewriter = new VJavaAstRewriter(e -> direct(e, checked, targets));
        List<Decl> out = new ArrayList<>();
        for (Decl d : unit.decls()) {
            if (d instanceof FunctionDecl fd) {
                out.add(withBody(fd, rewriter.stmts(fd.body())));
            } else {
                out.add(d);
            }
        }
        out.addAll(lowered);
        return new ModuleUnit(unit.name(), unit.sourceFile(), unit.imports(), out);
    }

    private static Expr direct(Expr e, VJavaTypeChecker.Result checked, Map<String, String> targets) {
        if (e instanceof Call c && c.callee() instanceof FieldAccess f) {
            VJavaType type = checked.exprType(f.target());
            String name = type == null ? null : targets.get(type + "." + f.field());
            if (name != null) {
                List<Expr> args = new ArrayList<>();
                args.add(f.target());
                args.addAll(c.args());
                return new Call(new Name(name, f.pos()), args, c.pos());
            }
        }
        return e;
    }

    static FunctionDecl withBody(FunctionDecl fd, List<VJavaCoreAst.Stmt> body) {
        return new FunctionDecl(fd.name(), fd.typeParams(), fd.params(), fd.returnType(), fd.async(), fd.exported(),
                body, fd.pos(), fd.typeParamDecls(), fd.annotations());
    }
}
