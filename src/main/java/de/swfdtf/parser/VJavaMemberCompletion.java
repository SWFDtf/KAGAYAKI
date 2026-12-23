package de.swfdtf.parser;

import de.swfdtf.parser.VJavaCoreAst.Decl;
import de.swfdtf.parser.VJavaCoreAst.FieldDecl;
import de.swfdtf.parser.VJavaCoreAst.FunctionDecl;
import de.swfdtf.parser.VJavaCoreAst.FunctionTypeRef;
import de.swfdtf.parser.VJavaCoreAst.ModuleUnit;
import de.swfdtf.parser.VJavaCoreAst.NamedTypeRef;
import de.swfdtf.parser.VJavaCoreAst.Param;
import de.swfdtf.parser.VJavaCoreAst.RecordDecl;
import de.swfdtf.parser.VJavaCoreAst.TypeRef;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Typabhängige Member-Vervollständigung am Cursor ({@code #1172}): nach {@code player.pos.} liefert sie die
 * Felder des Typs von {@code player.pos} und die Funktionen, deren erster Parameter diesen Typ hat.
 *
 * <p>Verfahren: Der Empfängerausdruck wird als {@code let __probe = <Ausdruck>} an das Modul angehängt, der
 * Typchecker bestimmt seinen Typ. Die Cursorzeile selbst wird vorher entfernt, weil sie meist unvollständig ist.
 * Befindet sich der Empfänger in einer lokalen Variablen, schlägt die Probe fehl und es gibt keine Vorschläge.</p>
 */
public final class VJavaMemberCompletion {

    private static final Pattern RECEIVER =
            Pattern.compile("([A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*)*)\\.$");
    private static final Pattern MODULE =
            Pattern.compile("^\\s*module\\s+([A-Za-z_][A-Za-z0-9_]*)", Pattern.MULTILINE);
    private static final String PROBE_FILE = "completion-probe.vjava";
    private static final String PROBE_NAME = "__probe";

    private VJavaMemberCompletion() {
    }

    /**
     * Liefert die Vorschläge nach dem Punkt an {@code offset}, z. B. {@code x: Float}.
     *
     * @param source Modulquelltext mit dem Cursor
     * @param offset Cursorposition (Zeichenindex direkt nach dem Punkt)
     * @return Vorschläge in Deklarationsreihenfolge, Felder zuerst; leer wenn nichts ermittelbar
     */
    public static List<String> complete(String source, int offset) {
        String before = source.substring(0, Math.min(Math.max(offset, 0), source.length()));
        Matcher receiver = RECEIVER.matcher(before);
        Matcher module = MODULE.matcher(source);
        if (!receiver.find() || !module.find()) {
            return List.of();
        }
        int lineEnd = source.indexOf('\n', before.length());
        String withoutCursorLine = before.substring(0, before.lastIndexOf('\n') + 1)
                + (lineEnd < 0 ? "" : source.substring(lineEnd));
        String probe = withoutCursorLine + "\nlet " + PROBE_NAME + " = " + receiver.group(1) + "\n";

        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(PROBE_FILE, probe);
        if (checked.hasErrors()) {
            return List.of();
        }
        String type = checked.typeOf(module.group(1), PROBE_NAME);
        if (type == null) {
            return List.of();
        }
        String typeName = type.replaceAll("<.*", "").strip();
        ModuleUnit unit = VJavaCoreParser.parse(PROBE_FILE, probe);
        List<String> out = new ArrayList<>();
        for (Decl decl : unit.decls()) {
            if (decl instanceof RecordDecl rec && rec.name().equals(typeName)) {
                for (FieldDecl field : rec.fields()) {
                    out.add(field.name() + ": " + show(field.type()));
                }
            }
        }
        for (Decl decl : unit.decls()) {
            if (decl instanceof FunctionDecl fn && !fn.params().isEmpty()
                    && isNamed(fn.params().get(0), typeName)) {
                out.add(fn.name() + ": " + signature(fn));
            }
        }
        return List.copyOf(out);
    }

    private static boolean isNamed(Param param, String typeName) {
        return param.type() instanceof NamedTypeRef named && named.name().equals(typeName);
    }

    private static String signature(FunctionDecl fn) {
        StringBuilder sb = new StringBuilder("(");
        for (int i = 0; i < fn.params().size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(show(fn.params().get(i).type()));
        }
        return sb.append(") -> ").append(fn.returnType() == null ? "Unit" : show(fn.returnType())).toString();
    }

    private static String show(TypeRef type) {
        if (type instanceof NamedTypeRef named) {
            return named.name();
        }
        if (type instanceof FunctionTypeRef fun) {
            StringBuilder sb = new StringBuilder("(");
            for (int i = 0; i < fun.params().size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(show(fun.params().get(i)));
            }
            return sb.append(") -> ").append(show(fun.result())).toString();
        }
        return String.valueOf(type);
    }
}
