package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxElement;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;
import de.swfdtf.parser.VJavaSyntaxTree;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Gemeinsame Bausteine der Refactorings der Welle K-6 ({@code #5273}–{@code #5278}): CST-Navigation, Zeilen- und
 * Einrückungshilfen, Namensanalyse (Verwendungen, Deklarationen, Gültigkeitsbereiche), Seiteneffekt-Prüfung und
 * Differenzbildung zu {@link LspWorkspaceEdit}-Änderungen.
 */
final class RefactoringSupport {

    /** Reservierte Wörter, die nie als neuer Name dienen dürfen. */
    static final Set<String> RESERVED = Set.of("module", "import", "as", "from", "export", "pub", "async", "def",
            "record", "struct", "sealed", "enum", "let", "var", "define", "default", "label", "menu", "if", "elif",
            "else", "while", "jump", "call", "return", "then", "true", "false", "not", "await", "match", "pass",
            "local", "trait", "impl", "typealias", "newtype", "select", "task_scope", "null", "for", "in");

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    /** Eingebaute Funktionen ohne Seiteneffekt. */
    private static final Set<String> PURE_BUILTINS = Set.of("map", "filter", "fold", "str", "toFloat", "toInt",
            "sqrt");

    private RefactoringSupport() {
    }

    /**
     * Prüft einen Bezeichner.
     *
     * @param name Name
     * @return {@code true}, wenn gültig und nicht reserviert
     */
    static boolean isIdentifier(String name) {
        return name != null && IDENTIFIER.matcher(name).matches() && !RESERVED.contains(name);
    }

    /**
     * Liefert den Beginn der Zeile, die den Offset enthält.
     *
     * @param text   Text
     * @param offset Offset
     * @return Offset des ersten Zeichens der Zeile
     */
    static int lineStart(String text, int offset) {
        return text.lastIndexOf('\n', Math.max(0, offset) - 1) + 1;
    }

    /**
     * Liefert das Ende der Zeile (exklusiv, ohne Zeilenumbruch).
     *
     * @param text   Text
     * @param offset Offset
     * @return Offset des Zeilenumbruchs oder Textende
     */
    static int lineEnd(String text, int offset) {
        int nl = text.indexOf('\n', offset);
        return nl < 0 ? text.length() : nl;
    }

    /**
     * Liefert die führenden Leerzeichen der Zeile eines Offsets.
     *
     * @param text   Text
     * @param offset Offset
     * @return Einrückung
     */
    static String indentOf(String text, int offset) {
        int s = lineStart(text, offset);
        int e = s;
        while (e < text.length() && (text.charAt(e) == ' ' || text.charAt(e) == '\t')) {
            e++;
        }
        return text.substring(s, e);
    }

    /**
     * Liefert das Ende eines Knotens ohne nachgestellte Leerzeichen und Zeilenumbrüche.
     *
     * @param text Text
     * @param n    Knoten
     * @return Offset hinter dem letzten sichtbaren Zeichen
     */
    static int contentEnd(String text, SyntaxNode n) {
        int e = n.endOffset();
        while (e > n.offset() && Character.isWhitespace(text.charAt(e - 1))) {
            e--;
        }
        return e;
    }

    /**
     * Liefert die Anweisungen eines Blocks.
     *
     * @param block {@code BLOCK}-Knoten
     * @return Kindknoten ohne Fehlerknoten
     */
    static List<SyntaxNode> statements(SyntaxNode block) {
        List<SyntaxNode> out = new ArrayList<>();
        for (SyntaxNode c : block.childNodes()) {
            if (c.kind() != VJavaSyntaxKind.ERROR) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * Sucht den innersten Knoten einer Art, der den Bereich vollständig überdeckt.
     *
     * @param root  Wurzel
     * @param start Beginn
     * @param end   Ende (exklusiv)
     * @param kind  gesuchte Art
     * @return Knoten oder {@code null}
     */
    static SyntaxNode innermost(SyntaxNode root, int start, int end, VJavaSyntaxKind kind) {
        SyntaxNode best = null;
        for (SyntaxNode n : root.descendants()) {
            if (n.kind() == kind && n.offset() <= start && end <= n.endOffset()
                    && (best == null || n.offset() >= best.offset())) {
                best = n;
            }
        }
        return best;
    }

    /**
     * Sucht den nächsten Vorfahren (einschließlich des Knotens selbst) einer Art.
     *
     * @param node Ausgangsknoten
     * @param kind gesuchte Art
     * @return Knoten oder {@code null}
     */
    static SyntaxNode enclosing(SyntaxNode node, VJavaSyntaxKind kind) {
        for (SyntaxNode n = node; n != null; n = n.parent()) {
            if (n.kind() == kind) {
                return n;
            }
        }
        return null;
    }

    /**
     * Liefert den Namen einer Deklaration (erstes {@code NAME}-Kind).
     *
     * @param decl Deklarationsknoten
     * @return Name oder leer
     */
    static String declaredName(SyntaxNode decl) {
        SyntaxNode n = nameNode(decl);
        return n == null ? "" : n.text().strip();
    }

    /**
     * Liefert den {@code NAME}-Knoten einer Deklaration.
     *
     * @param decl Deklarationsknoten
     * @return Knoten oder {@code null}
     */
    static SyntaxNode nameNode(SyntaxNode decl) {
        for (SyntaxNode c : decl.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.NAME) {
                return c;
            }
        }
        return null;
    }

    /**
     * Prüft, ob ein Knoten ein direktes Token einer Art enthält.
     *
     * @param n    Knoten
     * @param kind Tokenart
     * @return {@code true}, wenn vorhanden
     */
    static boolean hasToken(SyntaxNode n, VJavaSyntaxKind kind) {
        for (SyntaxElement e : n.children()) {
            if (e instanceof SyntaxToken t && t.kind() == kind) {
                return true;
            }
        }
        return false;
    }

    /**
     * Prüft, ob ein Teilbaum Fehlerknoten oder Fehlertoken enthält.
     *
     * @param n Knoten
     * @return {@code true} bei Syntaxfehlern
     */
    static boolean hasError(SyntaxNode n) {
        for (SyntaxNode d : n.descendants()) {
            if (d.kind() == VJavaSyntaxKind.ERROR) {
                return true;
            }
        }
        for (SyntaxToken t : n.tokens()) {
            if (t.kind() == VJavaSyntaxKind.ERROR_TOKEN) {
                return true;
            }
        }
        return false;
    }

    /**
     * Rückt einen mehrzeiligen Text um: entfernt das Präfix {@code from} und setzt {@code to} davor.
     *
     * @param block Text (Zeilen getrennt durch {@code \n})
     * @param from  zu entfernende Einrückung (Zeilen ohne dieses Präfix bleiben unverändert eingerückt)
     * @param to    neue Einrückung
     * @return umgerückter Text; Leerzeilen bleiben leer
     */
    static String reindent(String block, String from, String to) {
        StringBuilder out = new StringBuilder();
        String[] lines = block.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (i > 0) {
                out.append('\n');
            }
            if (line.isBlank()) {
                continue;
            }
            out.append(to).append(line.startsWith(from) ? line.substring(from.length()) : line.stripLeading());
        }
        return out.toString();
    }

    /**
     * Bildet aus altem und neuem Text eine einzelne minimale Ersetzung (gemeinsames Präfix und Suffix entfallen).
     *
     * @param oldText alter Text
     * @param newText neuer Text
     * @return Ersetzung oder {@code null}, wenn die Texte gleich sind
     */
    static LspWorkspaceEdit.TextEdit diff(String oldText, String newText) {
        if (oldText.equals(newText)) {
            return null;
        }
        int prefix = 0;
        int max = Math.min(oldText.length(), newText.length());
        while (prefix < max && oldText.charAt(prefix) == newText.charAt(prefix)) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < max - prefix
                && oldText.charAt(oldText.length() - 1 - suffix) == newText.charAt(newText.length() - 1 - suffix)) {
            suffix++;
        }
        return new LspWorkspaceEdit.TextEdit(prefix, oldText.length() - prefix - suffix,
                newText.substring(prefix, newText.length() - suffix));
    }

    /**
     * Bildet die Änderung zwischen zwei Dateisätzen.
     *
     * @param oldTexts Dateien vor der Änderung
     * @param newTexts Dateien nach der Änderung
     * @return Änderung mit je einer minimalen Ersetzung pro geänderter Datei
     */
    static LspWorkspaceEdit editBetween(Map<String, String> oldTexts, Map<String, String> newTexts) {
        Map<String, List<LspWorkspaceEdit.TextEdit>> changes = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : newTexts.entrySet()) {
            LspWorkspaceEdit.TextEdit d = diff(oldTexts.get(e.getKey()), e.getValue());
            if (d != null) {
                changes.put(e.getKey(), List.of(d));
            }
        }
        return new LspWorkspaceEdit(changes, Map.of());
    }

    /**
     * Zählt die Fehlerdiagnosen eines Dateisatzes in einer frischen Analyse-Datenbank.
     *
     * @param texts Datei → Text
     * @return Anzahl der Fehler (Syntax und Typen)
     */
    static int errorCount(Map<String, String> texts) {
        AnalysisDatabase scratch = new AnalysisDatabase();
        texts.forEach(scratch::setFileText);
        int count = 0;
        for (String f : texts.keySet()) {
            for (AnalysisDatabase.Diagnostic d : scratch.diagnostics(f)) {
                if (d.severity() == AnalysisDatabase.Severity.ERROR) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * Sammelt die Texte aller Dateien der Datenbank.
     *
     * @param db Datenbank
     * @return Datei → Text
     */
    static Map<String, String> allTexts(AnalysisDatabase db) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String f : db.files()) {
            out.put(f, db.fileText(f));
        }
        return out;
    }

    // =================================================================================================================
    // Namensanalyse
    // =================================================================================================================

    /**
     * Verwendung eines Namens.
     *
     * @param name   Name
     * @param offset Offset
     * @param write  {@code true} bei Zuweisungsziel
     */
    record Use(String name, int offset, boolean write) {
    }

    /**
     * Deklaration eines Namens.
     *
     * @param name    Name
     * @param offset  Offset des Namens
     * @param mutable {@code true} bei {@code var}
     * @param kind    {@code LET_STMT}, {@code PARAM} oder {@code FN_DECL}
     */
    record Decl(String name, int offset, boolean mutable, VJavaSyntaxKind kind) {
    }

    /** Ergebnis von {@link #scan(SyntaxNode)}. */
    static final class Scan {
        /** Verwendungen frei vorkommender Namen (ohne durch Lambda, Funktion oder Muster gebundene). */
        final List<Use> uses = new ArrayList<>();
        /** Deklarationen innerhalb des Teilbaums. */
        final List<Decl> decls = new ArrayList<>();

        /**
         * Liefert die deklarierten Namen.
         *
         * @return Namensmenge
         */
        Set<String> declaredNames() {
            Set<String> out = new HashSet<>();
            for (Decl d : decls) {
                out.add(d.name());
            }
            return out;
        }
    }

    /**
     * Analysiert einen Teilbaum: freie Namensverwendungen und lokale Deklarationen.
     *
     * @param node Teilbaum
     * @return Ergebnis
     */
    static Scan scan(SyntaxNode node) {
        Scan out = new Scan();
        walk(node, Set.of(), out);
        return out;
    }

    private static void walk(SyntaxNode n, Set<String> inner, Scan out) {
        switch (n.kind()) {
            case NAME_REF -> {
                String name = n.text().strip();
                if (!inner.contains(name)) {
                    out.uses.add(new Use(name, n.offset(), false));
                }
            }
            case ASSIGN_STMT -> {
                boolean first = true;
                for (SyntaxNode c : n.childNodes()) {
                    if (first && c.kind() == VJavaSyntaxKind.NAME_REF) {
                        String name = c.text().strip();
                        if (!inner.contains(name)) {
                            out.uses.add(new Use(name, c.offset(), true));
                        }
                    } else {
                        walk(c, inner, out);
                    }
                    first = false;
                }
            }
            case LET_STMT -> {
                boolean mutable = hasToken(n, VJavaSyntaxKind.VAR_KW);
                for (SyntaxNode c : n.childNodes()) {
                    if (c.kind() == VJavaSyntaxKind.NAME) {
                        out.decls.add(new Decl(c.text().strip(), c.offset(), mutable, VJavaSyntaxKind.LET_STMT));
                    } else {
                        walk(c, inner, out);
                    }
                }
            }
            case FN_DECL -> walkFunction(n, inner, out);
            case LAMBDA_EXPR -> {
                Set<String> bound = new HashSet<>(inner);
                boolean first = true;
                for (SyntaxNode c : n.childNodes()) {
                    if (first) {
                        for (SyntaxNode d : c.descendants()) {
                            if (d.kind() == VJavaSyntaxKind.NAME_REF) {
                                bound.add(d.text().strip());
                                out.decls.add(new Decl(d.text().strip(), d.offset(), false, VJavaSyntaxKind.PARAM));
                            }
                        }
                        first = false;
                    } else {
                        walk(c, bound, out);
                    }
                }
            }
            case MATCH_ARM -> {
                Set<String> bound = new HashSet<>(inner);
                boolean pattern = true;
                for (SyntaxElement e : n.children()) {
                    if (e instanceof SyntaxToken t) {
                        pattern &= t.kind() != VJavaSyntaxKind.FAT_ARROW;
                    } else if (pattern) {
                        for (SyntaxNode d : ((SyntaxNode) e).descendants()) {
                            String name = d.text().strip();
                            if (d.kind() == VJavaSyntaxKind.NAME_REF && !name.isEmpty()
                                    && !Character.isUpperCase(name.charAt(0)) && !isCallee(d)) {
                                bound.add(name);
                                out.decls.add(new Decl(name, d.offset(), false, VJavaSyntaxKind.PARAM));
                            }
                        }
                    } else {
                        walk((SyntaxNode) e, bound, out);
                    }
                }
            }
            default -> {
                for (SyntaxNode c : n.childNodes()) {
                    walk(c, inner, out);
                }
            }
        }
    }

    private static void walkFunction(SyntaxNode fn, Set<String> inner, Scan out) {
        Set<String> bound = new HashSet<>(inner);
        for (SyntaxNode c : fn.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.PARAM_LIST) {
                for (SyntaxNode p : c.childNodes()) {
                    if (p.kind() == VJavaSyntaxKind.PARAM) {
                        bound.add(declaredName(p));
                        out.decls.add(new Decl(declaredName(p), nameNode(p).offset(), false,
                                VJavaSyntaxKind.PARAM));
                    }
                }
            }
        }
        if (fn.parent() != null && fn.parent().kind() != VJavaSyntaxKind.SOURCE_FILE && nameNode(fn) != null) {
            out.decls.add(new Decl(declaredName(fn), nameNode(fn).offset(), false, VJavaSyntaxKind.FN_DECL));
        }
        for (SyntaxNode c : fn.childNodes()) {
            if (c.kind() != VJavaSyntaxKind.NAME && c.kind() != VJavaSyntaxKind.PARAM_LIST
                    && c.kind() != VJavaSyntaxKind.RET_TYPE) {
                walk(c, bound, out);
            }
        }
    }

    private static boolean isCallee(SyntaxNode nameRef) {
        SyntaxNode p = nameRef.parent();
        if (p == null || p.kind() != VJavaSyntaxKind.CALL_EXPR) {
            return false;
        }
        List<SyntaxNode> kids = p.childNodes();
        return !kids.isEmpty() && kids.get(0).offset() == nameRef.offset();
    }

    // =================================================================================================================
    // Seiteneffekt-Prüfung
    // =================================================================================================================

    /** Seiteneffekt-Analyse über die Funktionen, Konstruktoren und globalen Variablen einer Datei. */
    static final class Purity {
        private final Map<String, SyntaxNode> functions = new HashMap<>();
        private final Set<String> constructors = new HashSet<>();
        private final Set<String> globalState = new HashSet<>();
        private final Map<String, String> memo = new HashMap<>();

        /**
         * Erzeugt die Analyse.
         *
         * @param tree Syntaxbaum der Datei
         */
        Purity(VJavaSyntaxTree tree) {
            for (SyntaxNode n : tree.root().descendants()) {
                switch (n.kind()) {
                    case FN_DECL -> functions.put(declaredName(n), n);
                    case RECORD_DECL, ENUM_VARIANT -> constructors.add(declaredName(n));
                    case LET_STMT -> {
                        if (n.parent() != null && n.parent().kind() == VJavaSyntaxKind.SOURCE_FILE
                                && hasToken(n, VJavaSyntaxKind.VAR_KW)) {
                            globalState.add(declaredName(n));
                        }
                    }
                    case DEFINE_DECL -> {
                        if (hasToken(n, VJavaSyntaxKind.DEFAULT_KW)) {
                            for (SyntaxNode c : n.childNodes()) {
                                if (c.kind() == VJavaSyntaxKind.PATH) {
                                    globalState.add(c.text().strip());
                                }
                            }
                        }
                    }
                    default -> {
                    }
                }
            }
        }

        /**
         * Prüft einen Ausdruck oder eine Anweisung auf mögliche Seiteneffekte.
         *
         * @param node Teilbaum
         * @return Begründung oder {@code null}, wenn nachweislich frei von Seiteneffekten
         */
        String reason(SyntaxNode node) {
            for (SyntaxNode d : node.descendants()) {
                String r = switch (d.kind()) {
                    case CALL_EXPR -> callReason(d);
                    case NAME_REF -> globalState.contains(d.text().strip())
                            ? "liest veränderlichen globalen Zustand '" + d.text().strip() + "'" : null;
                    case PREFIX_EXPR -> hasToken(d, VJavaSyntaxKind.AWAIT_KW) ? "enthält 'await'" : null;
                    default -> null;
                };
                if (r != null) {
                    return r;
                }
            }
            return null;
        }

        private String callReason(SyntaxNode call) {
            List<SyntaxNode> kids = call.childNodes();
            SyntaxNode callee = kids.isEmpty() ? null : kids.get(0);
            if (callee == null || callee.kind() != VJavaSyntaxKind.NAME_REF) {
                return "ruft '" + (callee == null ? "?" : callee.text().strip()) + "' auf (Methode oder Wert)";
            }
            String name = callee.text().strip();
            if (PURE_BUILTINS.contains(name) || constructors.contains(name)) {
                return null;
            }
            if (functions.containsKey(name)) {
                return functionReason(name);
            }
            return "ruft '" + name + "' auf (Seiteneffekt nicht ausschließbar)";
        }

        private String functionReason(String name) {
            if (memo.containsKey(name)) {
                String m = memo.get(name);
                return m.isEmpty() ? null : m;
            }
            memo.put(name, "");
            SyntaxNode fn = functions.get(name);
            String result = reason(fn);
            if (result == null) {
                Scan s = scan(fn);
                Set<String> declared = s.declaredNames();
                for (Use u : s.uses) {
                    if (u.write() && !declared.contains(u.name())) {
                        result = "schreibt '" + u.name() + "' außerhalb von '" + name + "'";
                        break;
                    }
                }
                for (SyntaxNode d : fn.descendants()) {
                    if (result == null && d.kind() == VJavaSyntaxKind.ASSIGN_STMT
                            && d.childNodes().get(0).kind() == VJavaSyntaxKind.FIELD_EXPR) {
                        result = "schreibt ein Feld in '" + name + "'";
                    }
                }
            }
            String text = result == null ? "" : "Aufruf von '" + name + "': " + result;
            memo.put(name, text);
            return result == null ? null : text;
        }
    }
}
