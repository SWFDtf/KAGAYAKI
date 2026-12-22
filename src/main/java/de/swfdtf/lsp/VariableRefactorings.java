package de.swfdtf.lsp;

import de.swfdtf.lsp.RefactoringSupport.Decl;
import de.swfdtf.lsp.RefactoringSupport.Scan;
import de.swfdtf.lsp.RefactoringSupport.Use;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Inline-Variable und Introduce-Variable ({@code #5276}) für lokale {@code let}/{@code var} in {@code def}-Rümpfen,
 * jeweils mit Seiteneffekt-Prüfung.
 *
 * <p><b>Inline:</b> ersetzt jede Verwendung einer lokalen Variablen durch ihren Initialisierer und entfernt die
 * Deklaration. Das Inlining wird <em>mit Warnung verweigert</em>, wenn der Initialisierer einen Seiteneffekt haben
 * kann (Aufruf einer Funktion, die schreibt oder unbekannt ist, {@code print}, {@code await}, Lesen veränderlichen
 * globalen Zustands): Verschieben oder Vervielfachen würde das Verhalten ändern. Ebenfalls verweigert wird, wenn die
 * Variable neu zugewiesen wird, ein Operand des Initialisierers zwischen Deklaration und Verwendung verändert wird,
 * der Name verdeckt wird oder die Deklaration eine Typannotation trägt.</p>
 *
 * <p><b>Introduce:</b> zieht einen exakt markierten Ausdruck in ein neues {@code let} vor die umschließende
 * Anweisung. Verweigert wird bei Zuweisungszielen, Schleifenbedingungen, Lambda-Rümpfen, Mustervariablen und
 * Ausdrücken in lokalen Funktionen; bedingt ausgewertete Ausdrücke ({@code &&}/{@code ||}-Operand rechts,
 * {@code if}-Zweige, {@code elif}) werden nur hochgezogen, wenn sie frei von Seiteneffekten sind, und ein
 * Ausdruck mit Seiteneffekt nur, wenn davor in derselben Anweisung kein Seiteneffekt ausgewertet wird.</p>
 */
public final class VariableRefactorings {

    private static final Set<VJavaSyntaxKind> ATOMIC = Set.of(VJavaSyntaxKind.NAME_REF, VJavaSyntaxKind.LITERAL,
            VJavaSyntaxKind.CALL_EXPR, VJavaSyntaxKind.FIELD_EXPR, VJavaSyntaxKind.PAREN_EXPR,
            VJavaSyntaxKind.LIST_EXPR, VJavaSyntaxKind.INDEX_EXPR);
    private static final Set<VJavaSyntaxKind> EXPRESSIONS = Set.of(VJavaSyntaxKind.NAME_REF, VJavaSyntaxKind.LITERAL,
            VJavaSyntaxKind.CALL_EXPR, VJavaSyntaxKind.FIELD_EXPR, VJavaSyntaxKind.PAREN_EXPR,
            VJavaSyntaxKind.LIST_EXPR, VJavaSyntaxKind.INDEX_EXPR, VJavaSyntaxKind.BIN_EXPR,
            VJavaSyntaxKind.PREFIX_EXPR, VJavaSyntaxKind.IF_EXPR, VJavaSyntaxKind.LAMBDA_EXPR);

    private final AnalysisDatabase db;

    /**
     * Erzeugt die Refactorings.
     *
     * @param db Analyse-Datenbank
     */
    public VariableRefactorings(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Inlinet eine lokale Variable.
     *
     * @param file   Datei
     * @param offset Offset im Namen der Deklaration oder einer Verwendung
     * @return Ergebnis mit Änderung oder Verweigerung samt Warnung
     */
    public RefactoringResult inlineVariable(String file, int offset) {
        String text = db.fileText(file);
        if (text == null) {
            return RefactoringResult.refused("Unbekanntes Dokument: " + file);
        }
        SyntaxNode root = db.parse(file).syntax().root();
        SyntaxToken token = root.tokenAt(offset);
        if (token == null || token.parent() == null) {
            return RefactoringResult.refused("An dieser Stelle steht kein Name");
        }
        String name = token.text();
        SyntaxNode let = declarationOf(token, name);
        SyntaxNode block = let == null ? null : let.parent();
        if (let == null || block == null || block.kind() != VJavaSyntaxKind.BLOCK
                || RefactoringSupport.enclosing(block, VJavaSyntaxKind.FN_DECL) == null) {
            return RefactoringResult.refused("'" + name + "' ist keine lokale Variable eines Funktionsrumpfs");
        }
        SyntaxNode value = null;
        for (SyntaxNode c : let.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.TYPE_ANNOTATION) {
                return RefactoringResult.refused("Inlining verweigert: '" + name + "' hat eine Typannotation");
            }
            if (c.kind() != VJavaSyntaxKind.NAME) {
                value = c;
            }
        }
        if (value == null || RefactoringSupport.hasError(let)) {
            return RefactoringResult.refused("Die Deklaration von '" + name + "' ist unvollständig");
        }
        String effect = new RefactoringSupport.Purity(db.parse(file).syntax()).reason(value);
        if (effect != null) {
            return RefactoringResult.refused("Inlining von '" + name + "' verweigert: Der Ausdruck hat einen "
                    + "Seiteneffekt (" + effect + ")");
        }
        Scan blockScan = RefactoringSupport.scan(block);
        int letEnd = let.endOffset();
        List<Use> uses = new ArrayList<>();
        for (Use u : blockScan.uses) {
            if (u.name().equals(name) && u.offset() >= letEnd) {
                if (u.write()) {
                    return RefactoringResult.refused("Inlining von '" + name + "' verweigert: Die Variable wird neu "
                            + "zugewiesen");
                }
                uses.add(u);
            }
        }
        for (Decl d : blockScan.decls) {
            if (d.name().equals(name) && d.offset() > RefactoringSupport.nameNode(let).offset()) {
                return RefactoringResult.refused("Inlining von '" + name + "' verweigert: Der Name wird später "
                        + "erneut deklariert");
            }
        }
        Set<String> operands = new HashSet<>();
        for (Use u : RefactoringSupport.scan(value).uses) {
            operands.add(u.name());
        }
        for (Use u : blockScan.uses) {
            if (u.write() && u.offset() >= letEnd && operands.contains(u.name())) {
                return RefactoringResult.refused("Inlining von '" + name + "' verweigert: Der Operand '" + u.name()
                        + "' wird nach der Deklaration verändert");
            }
        }
        String valueText = text.substring(value.offset(), RefactoringSupport.contentEnd(text, value));
        if (valueText.indexOf('\n') >= 0) {
            return RefactoringResult.refused("Inlining verweigert: Der Ausdruck erstreckt sich über mehrere Zeilen");
        }
        String replacement = ATOMIC.contains(value.kind()) ? valueText : "(" + valueText + ")";
        List<LspWorkspaceEdit.TextEdit> edits = new ArrayList<>();
        for (Use u : uses) {
            edits.add(new LspWorkspaceEdit.TextEdit(u.offset(), name.length(), replacement));
        }
        int from = RefactoringSupport.lineStart(text, let.offset());
        int to = RefactoringSupport.contentEnd(text, let);
        if (to < text.length() && text.charAt(to) == '\n') {
            to++;
        }
        edits.add(new LspWorkspaceEdit.TextEdit(from, to - from, ""));
        return verified(file, text, edits);
    }

    private static SyntaxNode declarationOf(SyntaxToken token, String name) {
        SyntaxNode p = token.parent();
        if (p.kind() == VJavaSyntaxKind.NAME && p.parent() != null && p.parent().kind() == VJavaSyntaxKind.LET_STMT) {
            return p.parent();
        }
        if (p.kind() != VJavaSyntaxKind.NAME_REF) {
            return null;
        }
        for (SyntaxNode a = p.parent(); a != null; a = a.parent()) {
            if (a.kind() == VJavaSyntaxKind.BLOCK) {
                SyntaxNode found = null;
                for (SyntaxNode c : RefactoringSupport.statements(a)) {
                    if (c.offset() < p.offset() && c.kind() == VJavaSyntaxKind.LET_STMT
                            && RefactoringSupport.declaredName(c).equals(name)) {
                        found = c;
                    }
                }
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * Zieht einen Ausdruck in eine neue lokale Variable.
     *
     * @param file  Datei
     * @param start Beginn des Ausdrucks
     * @param end   Ende des Ausdrucks (exklusiv)
     * @param name  Name der neuen Variablen
     * @return Ergebnis mit Änderung oder Verweigerung samt Warnung
     */
    public RefactoringResult introduceVariable(String file, int start, int end, String name) {
        String text = db.fileText(file);
        if (text == null) {
            return RefactoringResult.refused("Unbekanntes Dokument: " + file);
        }
        if (!RefactoringSupport.isIdentifier(name)) {
            return RefactoringResult.refused("Ungültiger Variablenname: " + name);
        }
        int s = start;
        int e = end;
        while (s < e && Character.isWhitespace(text.charAt(s))) {
            s++;
        }
        while (e > s && Character.isWhitespace(text.charAt(e - 1))) {
            e--;
        }
        SyntaxNode root = db.parse(file).syntax().root();
        SyntaxNode expr = null;
        for (SyntaxNode n : root.descendants()) {
            if (EXPRESSIONS.contains(n.kind()) && n.offset() == s && RefactoringSupport.contentEnd(text, n) == e) {
                expr = n;
                break;
            }
        }
        if (expr == null || RefactoringSupport.hasError(expr)) {
            return RefactoringResult.refused("Die Auswahl ist kein vollständiger Ausdruck");
        }
        if (text.substring(s, e).indexOf('\n') >= 0) {
            return RefactoringResult.refused("Mehrzeilige Ausdrücke werden nicht unterstützt");
        }
        SyntaxNode anchor = expr;
        while (anchor.parent() != null && anchor.parent().kind() != VJavaSyntaxKind.BLOCK) {
            anchor = anchor.parent();
        }
        SyntaxNode fn = RefactoringSupport.enclosing(anchor, VJavaSyntaxKind.FN_DECL);
        if (anchor.parent() == null || fn == null) {
            return RefactoringResult.refused("Der Ausdruck liegt in keiner Anweisung eines Funktionsrumpfs");
        }
        boolean conditional = false;
        for (SyntaxNode a = expr; a != anchor; a = a.parent()) {
            SyntaxNode up = a.parent();
            switch (up.kind()) {
                case LAMBDA_EXPR -> {
                    return RefactoringResult.refused("Der Ausdruck liegt in einem Lambda und kann nicht hochgezogen "
                            + "werden");
                }
                case FN_DECL -> {
                    return RefactoringResult.refused("Der Ausdruck liegt in einer lokalen Funktion");
                }
                case MATCH_ARM, MATCH_EXPR -> {
                    return RefactoringResult.refused("Der Ausdruck liegt in einem match und kann Mustervariablen "
                            + "verwenden");
                }
                case WHILE_STMT -> {
                    return RefactoringResult.refused("Der Ausdruck liegt in einer Schleifenbedingung; Hochziehen "
                            + "würde ihn nur einmal auswerten");
                }
                case ASSIGN_STMT -> {
                    if (up.childNodes().get(0) == a) {
                        return RefactoringResult.refused("Der Ausdruck ist ein Zuweisungsziel");
                    }
                }
                case ELIF_CLAUSE, ELSE_CLAUSE, IF_EXPR -> conditional = true;
                case BIN_EXPR -> {
                    List<SyntaxNode> kids = up.childNodes();
                    boolean shortCircuit = up.tokens().stream().anyMatch(t -> t.kind() == VJavaSyntaxKind.AMP2
                            || t.kind() == VJavaSyntaxKind.PIPE2);
                    if (shortCircuit && kids.size() == 2 && kids.get(1) == a) {
                        conditional = true;
                    }
                }
                default -> {
                }
            }
        }
        if (expr.parent().kind() == VJavaSyntaxKind.ASSIGN_STMT && expr.parent().childNodes().get(0) == expr) {
            return RefactoringResult.refused("Der Ausdruck ist ein Zuweisungsziel");
        }
        RefactoringSupport.Purity purity = new RefactoringSupport.Purity(db.parse(file).syntax());
        String effect = purity.reason(expr);
        if (effect != null) {
            if (conditional) {
                return RefactoringResult.refused("Introduce verweigert: Der Ausdruck wird nur bedingt ausgewertet "
                        + "und hat einen Seiteneffekt (" + effect + ")");
            }
            for (SyntaxNode d : anchor.descendants()) {
                if (d.kind() == VJavaSyntaxKind.CALL_EXPR && d.endOffset() <= s) {
                    String before = purity.reason(d);
                    if (before != null) {
                        return RefactoringResult.refused("Introduce verweigert: Vor dem Ausdruck wird in derselben "
                                + "Anweisung ein Seiteneffekt ausgewertet (" + before + ") und die Reihenfolge "
                                + "würde sich ändern");
                    }
                }
            }
        }
        SyntaxNode top = fn;
        while (top.parent() != null && top.parent().kind() != VJavaSyntaxKind.SOURCE_FILE) {
            top = top.parent();
        }
        Scan fnScan = RefactoringSupport.scan(top);
        boolean taken = fnScan.uses.stream().anyMatch(u -> u.name().equals(name))
                || fnScan.declaredNames().contains(name) || topLevelNames().contains(name);
        if (taken) {
            return RefactoringResult.refused("Der Name '" + name + "' ist bereits vergeben");
        }
        String indent = RefactoringSupport.indentOf(text, anchor.offset());
        List<LspWorkspaceEdit.TextEdit> edits = List.of(
                new LspWorkspaceEdit.TextEdit(RefactoringSupport.lineStart(text, anchor.offset()), 0,
                        indent + "let " + name + " = " + text.substring(s, e) + "\n"),
                new LspWorkspaceEdit.TextEdit(s, e - s, name));
        return verified(file, text, edits);
    }

    private Set<String> topLevelNames() {
        Set<String> out = new HashSet<>();
        for (String f : db.files()) {
            for (SyntaxNode n : db.parse(f).syntax().root().childNodes()) {
                if (n.kind() == VJavaSyntaxKind.FN_DECL || n.kind() == VJavaSyntaxKind.RECORD_DECL
                        || n.kind() == VJavaSyntaxKind.LET_STMT || n.kind() == VJavaSyntaxKind.ENUM_DECL) {
                    out.add(RefactoringSupport.declaredName(n));
                }
            }
        }
        return out;
    }

    private RefactoringResult verified(String file, String text, List<LspWorkspaceEdit.TextEdit> edits) {
        String result = LspWorkspaceEdit.apply(text, edits);
        if (RefactoringSupport.errorCount(Map.of(file, result)) > RefactoringSupport.errorCount(Map.of(file, text))) {
            return RefactoringResult.refused("Das Ergebnis würde Fehler einführen; Refactoring verworfen");
        }
        return RefactoringResult.applied(new LspWorkspaceEdit(Map.of(file, edits), Map.of()));
    }
}
