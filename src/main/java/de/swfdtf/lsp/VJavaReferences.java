package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;
import de.swfdtf.parser.VJavaSyntaxTree;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Klassifiziert alle Namensvorkommen einer vJava-Datei über den verlustfreien CST: Labels (inklusive
 * {@code jump}/{@code call}/{@code ->}/{@code Jump("…")}) und Werte (Variablen, Funktionen, Charaktere, Typen),
 * jeweils mit exakten Offsets. Kommentare, Dialogtext und Befehlswörter zählen nicht.
 */
final class VJavaReferences {

    /** Namensraum. */
    enum Namespace {
        /** Labels. */
        LABEL,
        /** Variablen, Funktionen, Charaktere, Typen. */
        VALUE
    }

    /** Art eines Vorkommens. */
    enum Role {
        /** Deklaration. */
        DEFINITION,
        /** Zuweisungsziel (kann eine Variable implizit anlegen). */
        ASSIGNMENT,
        /** Verwendung. */
        REFERENCE,
        /** Name eines benannten Arguments. */
        NAMED_ARGUMENT
    }

    /**
     * Ein Vorkommen.
     *
     * @param namespace Namensraum
     * @param name      Name
     * @param offset    Offset
     * @param role      Art
     * @param scope     Offset der umschließenden Deklaration, die den Namen lokal bindet, sonst {@code -1}
     * @param callee    bei benannten Argumenten der Aufgerufene, sonst {@code null}
     */
    record Occurrence(Namespace namespace, String name, int offset, Role role, int scope, String callee) {
        /**
         * Liefert das Ende.
         *
         * @return Ende (exklusiv)
         */
        int end() {
            return offset + name.length();
        }
    }

    private static final Pattern INTERPOLATION = Pattern.compile("(?<!\\[)\\[\\s*([A-Za-z_]\\w*)");
    private static final Set<String> NOT_A_LABEL = Set.of("expression", "screen");

    private VJavaReferences() {
    }

    /**
     * Liefert die nicht-trivialen Token.
     *
     * @param tree CST
     * @return Token in Quellreihenfolge
     */
    static List<SyntaxToken> significant(VJavaSyntaxTree tree) {
        List<SyntaxToken> out = new ArrayList<>();
        for (SyntaxToken t : tree.root().tokens()) {
            VJavaSyntaxKind k = t.kind();
            if (k != VJavaSyntaxKind.WHITESPACE && k != VJavaSyntaxKind.NEWLINE && k != VJavaSyntaxKind.COMMENT
                    && !t.text().isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    /**
     * Sammelt alle Vorkommen einer Datei.
     *
     * @param tree CST
     * @return Vorkommen in Quellreihenfolge
     */
    static List<Occurrence> scan(VJavaSyntaxTree tree) {
        List<SyntaxToken> tokens = significant(tree);
        String text = tree.text();
        List<Occurrence> out = new ArrayList<>();
        int lineStart = 0;
        while (lineStart < tokens.size()) {
            int lineEnd = lineStart + 1;
            while (lineEnd < tokens.size()
                    && text.lastIndexOf('\n', tokens.get(lineEnd).offset() - 1) < tokens.get(lineEnd - 1).offset()) {
                lineEnd++;
            }
            scanLine(tokens.subList(lineStart, lineEnd), out);
            lineStart = lineEnd;
        }
        return bindScopes(tree, out);
    }

    private static void scanLine(List<SyntaxToken> line, List<Occurrence> out) {
        String first = line.get(0).text();
        boolean animState = first.equals("anim_state");
        boolean dollar = first.equals("$");
        boolean defLine = line.stream().anyMatch(t -> t.kind() == VJavaSyntaxKind.DEF_KW);
        for (int i = 0; i < line.size(); i++) {
            SyntaxToken t = line.get(i);
            SyntaxToken prev = i > 0 ? line.get(i - 1) : null;
            SyntaxToken next = i + 1 < line.size() ? line.get(i + 1) : null;
            boolean afterJump = !animState && prev != null
                    && (prev.kind() == VJavaSyntaxKind.JUMP_KW || prev.kind() == VJavaSyntaxKind.CALL_KW);
            if (t.kind() == VJavaSyntaxKind.STRING) {
                boolean action = prev != null && prev.text().equals("(") && i > 1
                        && (line.get(i - 2).text().equals("Jump") || line.get(i - 2).text().equals("Call"));
                boolean preload = first.equals("preload") && prev != null && prev.text().equals("chapter");
                if ((action || afterJump || preload) && t.text().length() > 2) {
                    out.add(new Occurrence(Namespace.LABEL, t.text().substring(1, t.text().length() - 1),
                            t.offset() + 1, Role.REFERENCE, -1, null));
                } else {
                    Matcher m = INTERPOLATION.matcher(t.text());
                    while (m.find()) {
                        out.add(new Occurrence(Namespace.VALUE, m.group(1), t.offset() + m.start(1),
                                Role.REFERENCE, -1, null));
                    }
                }
                continue;
            }
            if (!isName(t)) {
                continue;
            }
            if (i > 0 && (first.equals("spawn_cutscene") && i == 1 || first.equals("on_overlap") && next == null)) {
                out.add(new Occurrence(Namespace.LABEL, t.text(), t.offset(), Role.REFERENCE, -1, null));
                continue;
            }
            if (afterJump) {
                if (!NOT_A_LABEL.contains(t.text()) && (next == null || !next.text().equals("."))) {
                    out.add(new Occurrence(Namespace.LABEL, t.text(), t.offset(), Role.REFERENCE, -1, null));
                }
                continue;
            }
            if (i == 1 && prev.kind() == VJavaSyntaxKind.LABEL_KW) {
                out.add(new Occurrence(Namespace.LABEL, t.text(), t.offset(), Role.DEFINITION, -1, null));
                continue;
            }
            if (prev != null && prev.kind() == VJavaSyntaxKind.THIN_ARROW && next == null && !defLine
                    && t.parent().kind() == VJavaSyntaxKind.NAME_REF) {
                out.add(new Occurrence(Namespace.LABEL, t.text(), t.offset(), Role.REFERENCE, -1, null));
                continue;
            }
            classifyValue(t, next, dollar, out);
        }
    }

    private static boolean isName(SyntaxToken t) {
        return t.kind() == VJavaSyntaxKind.IDENT
                || t.parent() != null && t.parent().kind() == VJavaSyntaxKind.NAME;
    }

    private static void classifyValue(SyntaxToken t, SyntaxToken next, boolean dollar, List<Occurrence> out) {
        SyntaxNode p = t.parent();
        SyntaxNode g = p.parent();
        if (g == null) {
            return;
        }
        Role role = null;
        String callee = null;
        if (p.kind() == VJavaSyntaxKind.NAME) {
            switch (g.kind()) {
                case FN_DECL, RECORD_DECL, ENUM_DECL, LET_STMT -> role = Role.DEFINITION;
                case SAY_STMT, IMPORT_ITEM, EXPORT_DECL -> role = Role.REFERENCE;
                case PARAM -> {
                    SyntaxNode decl = g.parent().parent();
                    if (decl.kind() == VJavaSyntaxKind.FN_DECL || decl.kind() == VJavaSyntaxKind.LABEL_DECL) {
                        role = Role.DEFINITION;
                    }
                }
                case PATH -> {
                    // Typ-Referenz (#1128): letztes Segment eines Pfads in Annotationen und Typargumenten.
                    if (g.parent().kind() == VJavaSyntaxKind.PATH_TYPE
                            && g.text().strip().endsWith(t.text())) {
                        role = Role.REFERENCE;
                    }
                    if (g.parent().kind() == VJavaSyntaxKind.DEFINE_DECL && t.offset() == g.offset()
                            + g.text().length() - g.text().stripLeading().length()) {
                        role = Role.DEFINITION;
                    }
                }
                case ARG -> {
                    role = Role.NAMED_ARGUMENT;
                    callee = calleeOf(g.parent());
                }
                default -> {
                }
            }
        } else if (p.kind() == VJavaSyntaxKind.NAME_REF) {
            String n = next == null ? "" : next.text();
            boolean assigns = n.equals("=") || n.length() == 1 && "+-*/".contains(n);
            if (g.kind() == VJavaSyntaxKind.COMMAND_STMT && !dollar && !assigns
                    || g.kind() == VJavaSyntaxKind.SAY_STMT) {
                return;
            }
            boolean target = g.kind() == VJavaSyntaxKind.ASSIGN_STMT && n.equals("=")
                    || assigns && g.kind() == VJavaSyntaxKind.COMMAND_STMT;
            role = target ? Role.ASSIGNMENT : Role.REFERENCE;
        }
        if (role != null) {
            out.add(new Occurrence(Namespace.VALUE, t.text(), t.offset(), role, -1, callee));
        }
    }

    private static String calleeOf(SyntaxNode argList) {
        SyntaxNode call = argList.parent();
        for (SyntaxToken t : call.tokens()) {
            if (t.kind() == VJavaSyntaxKind.L_PAREN) {
                break;
            }
            if (t.kind() == VJavaSyntaxKind.IDENT) {
                return t.text();
            }
        }
        return null;
    }

    /** Bindet Parameter und funktionslokale {@code let}s an ihre Deklaration. */
    private static List<Occurrence> bindScopes(VJavaSyntaxTree tree, List<Occurrence> all) {
        List<int[]> ranges = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (SyntaxNode decl : tree.root().descendants()) {
            boolean fn = decl.kind() == VJavaSyntaxKind.FN_DECL;
            if (!fn && decl.kind() != VJavaSyntaxKind.LABEL_DECL) {
                continue;
            }
            for (SyntaxNode n : decl.descendants()) {
                SyntaxNode holder = null;
                if (n.kind() == VJavaSyntaxKind.PARAM && n.parent().parent().offset() == decl.offset()
                        || fn && n.kind() == VJavaSyntaxKind.LET_STMT) {
                    holder = n;
                }
                if (holder == null) {
                    continue;
                }
                for (SyntaxNode c : holder.childNodes()) {
                    if (c.kind() == VJavaSyntaxKind.NAME) {
                        ranges.add(new int[]{decl.offset(), decl.endOffset()});
                        names.add(c.text().strip());
                        break;
                    }
                }
            }
        }
        List<Occurrence> out = new ArrayList<>(all.size());
        for (Occurrence o : all) {
            int scope = -1;
            if (o.namespace() == Namespace.VALUE && o.role() != Role.NAMED_ARGUMENT) {
                for (int i = 0; i < names.size(); i++) {
                    int[] r = ranges.get(i);
                    if (names.get(i).equals(o.name()) && o.offset() >= r[0] && o.offset() < r[1] && r[0] > scope) {
                        scope = r[0];
                    }
                }
            }
            out.add(scope < 0 ? o : new Occurrence(o.namespace(), o.name(), o.offset(), o.role(), scope, o.callee()));
        }
        return out;
    }
}
