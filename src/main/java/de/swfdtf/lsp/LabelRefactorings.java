package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extract-Label- und Inline-Label-Refactoring ({@code #5275}).
 *
 * <p><b>Extract Label:</b> verschiebt vollständige Anweisungen eines Labels in ein neues Label und ersetzt sie durch
 * {@code call neu}. Der Story-Ablauf bleibt gleich, solange die Auswahl den Kontrollfluss nicht verlässt; deshalb
 * werden Auswahlen mit {@code jump}, {@code return}, Menü-Sprüngen ({@code ->}), {@code local}-Variablen (an die
 * Aufruftiefe gebunden) und Verwendungen von Label-Parametern abgelehnt. Ein Label endet ohne {@code return}
 * implizit mit der Rückkehr zum Aufrufer, daher braucht das neue Label keinen Abschluss.</p>
 *
 * <p><b>Inline Label:</b> ersetzt jeden {@code call name} durch den Rumpf des kleinen Labels (höchstens
 * {@value #MAX_INLINE_STATEMENTS} Anweisungen, ein abschließendes bloßes {@code return} entfällt) und löscht das
 * Label. Verweigert wird, wenn das Label noch anders als per {@code call} ohne Argumente referenziert wird
 * ({@code jump}, Menü-Sprung, Screen-Aktion, String), Parameter hat, sich selbst aufruft oder Kontrollfluss
 * ({@code jump}, {@code ->}, mittleres {@code return}) bzw. {@code local} enthält.</p>
 */
public final class LabelRefactorings {

    /** Obergrenze der Anweisungen eines Labels, das noch als „klein“ gilt. */
    public static final int MAX_INLINE_STATEMENTS = 8;

    private final AnalysisDatabase db;

    /**
     * Erzeugt die Refactorings.
     *
     * @param db Analyse-Datenbank
     */
    public LabelRefactorings(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Verschiebt Anweisungen eines Labels in ein neues Label.
     *
     * @param file     Datei
     * @param start    Beginn der Auswahl
     * @param end      Ende der Auswahl (exklusiv)
     * @param newLabel Name des neuen Labels
     * @return Ergebnis mit Änderung oder Verweigerungsgrund
     */
    public RefactoringResult extractLabel(String file, int start, int end, String newLabel) {
        String text = db.fileText(file);
        if (text == null) {
            return RefactoringResult.refused("Unbekanntes Dokument: " + file);
        }
        if (!RefactoringSupport.isIdentifier(newLabel)) {
            return RefactoringResult.refused("Ungültiger Labelname: " + newLabel);
        }
        if (labelDefinitions(newLabel).size() > 0) {
            return RefactoringResult.refused("Das Label '" + newLabel + "' existiert bereits");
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
        SyntaxNode label = s >= e ? null : RefactoringSupport.innermost(root, s, e, VJavaSyntaxKind.LABEL_DECL);
        SyntaxNode block = label == null ? null : RefactoringSupport.innermost(label, s, e, VJavaSyntaxKind.BLOCK);
        if (block == null) {
            return RefactoringResult.refused("Die Auswahl liegt in keinem Label-Rumpf");
        }
        List<SyntaxNode> selected = new ArrayList<>();
        for (SyntaxNode n : RefactoringSupport.statements(block)) {
            if (n.offset() >= s && RefactoringSupport.contentEnd(text, n) <= e) {
                selected.add(n);
            }
        }
        if (selected.isEmpty() || selected.get(0).offset() != s
                || RefactoringSupport.contentEnd(text, selected.get(selected.size() - 1)) != e) {
            return RefactoringResult.refused("Die Auswahl deckt keine vollständigen Anweisungen ab");
        }
        String problem = flowProblem(selected, false);
        if (problem == null) {
            problem = parameterProblem(label, selected);
        }
        if (problem != null) {
            return RefactoringResult.refused(problem);
        }
        String indent = RefactoringSupport.indentOf(text, s);
        String body = RefactoringSupport.reindent(text.substring(RefactoringSupport.lineStart(text, s), e), indent,
                "    ");
        SyntaxNode top = label;
        int insertAt = top.endOffset();
        String insert = (insertAt > 0 && text.charAt(insertAt - 1) != '\n' ? "\n" : "") + "\nlabel " + newLabel
                + ":\n" + body + "\n";
        List<LspWorkspaceEdit.TextEdit> edits = List.of(
                new LspWorkspaceEdit.TextEdit(s, e - s, "call " + newLabel),
                new LspWorkspaceEdit.TextEdit(insertAt, 0, insert));
        return checked(Map.of(file, text), Map.of(file, LspWorkspaceEdit.apply(text, edits)),
                new LspWorkspaceEdit(Map.of(file, edits), Map.of()));
    }

    /**
     * Ersetzt alle {@code call}-Stellen eines kleinen Labels durch dessen Rumpf und löscht das Label.
     *
     * @param labelName Name des Labels
     * @return Ergebnis mit Änderung oder Verweigerungsgrund
     */
    public RefactoringResult inlineLabel(String labelName) {
        List<Object[]> defs = labelDefinitions(labelName);
        if (defs.size() != 1) {
            return RefactoringResult.refused(defs.isEmpty() ? "Label '" + labelName + "' nicht gefunden"
                    : "Label '" + labelName + "' ist mehrfach definiert");
        }
        String defFile = (String) defs.get(0)[0];
        SyntaxNode decl = (SyntaxNode) defs.get(0)[1];
        String defText = db.fileText(defFile);
        for (SyntaxNode c : decl.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.PARAM_LIST && c.childNodes().stream()
                    .anyMatch(p -> p.kind() == VJavaSyntaxKind.PARAM)) {
                return RefactoringResult.refused("Das Label '" + labelName + "' hat Parameter");
            }
        }
        SyntaxNode block = null;
        for (SyntaxNode c : decl.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.BLOCK) {
                block = c;
            }
        }
        List<SyntaxNode> stmts = block == null ? List.of() : new ArrayList<>(RefactoringSupport.statements(block));
        if (stmts.isEmpty()) {
            return RefactoringResult.refused("Das Label '" + labelName + "' hat keinen Rumpf");
        }
        if (stmts.size() > MAX_INLINE_STATEMENTS) {
            return RefactoringResult.refused("Das Label '" + labelName + "' ist mit " + stmts.size()
                    + " Anweisungen zu groß zum Inlinen (Grenze " + MAX_INLINE_STATEMENTS + ")");
        }
        SyntaxNode last = stmts.get(stmts.size() - 1);
        boolean bareReturn = last.kind() == VJavaSyntaxKind.RETURN_STMT && last.childNodes().isEmpty();
        List<SyntaxNode> kept = bareReturn ? stmts.subList(0, stmts.size() - 1) : stmts;
        String problem = flowProblem(kept, true);
        if (problem != null) {
            return RefactoringResult.refused(problem);
        }
        for (SyntaxNode n : kept) {
            for (SyntaxNode d : n.descendants()) {
                if (d.kind() == VJavaSyntaxKind.CALL_STMT && RefactoringSupport.declaredName(d).equals(labelName)) {
                    return RefactoringResult.refused("Das Label '" + labelName + "' ruft sich selbst auf");
                }
            }
        }
        String bodyIndent = kept.isEmpty() ? "" : RefactoringSupport.indentOf(defText, kept.get(0).offset());
        String body = kept.isEmpty() ? "" : defText.substring(
                RefactoringSupport.lineStart(defText, kept.get(0).offset()),
                RefactoringSupport.contentEnd(defText, kept.get(kept.size() - 1)));

        Map<String, List<LspWorkspaceEdit.TextEdit>> changes = new LinkedHashMap<>();
        int calls = 0;
        for (String f : db.files()) {
            String text = db.fileText(f);
            List<LspWorkspaceEdit.TextEdit> edits = new ArrayList<>();
            for (VJavaReferences.Occurrence o : VJavaReferences.scan(db.parse(f).syntax())) {
                if (o.namespace() != VJavaReferences.Namespace.LABEL || !o.name().equals(labelName)
                        || o.role() != VJavaReferences.Role.REFERENCE) {
                    continue;
                }
                SyntaxToken token = db.parse(f).syntax().root().tokenAt(o.offset());
                SyntaxNode name = token == null ? null : token.parent();
                SyntaxNode call = name == null ? null : name.parent();
                if (call == null || call.kind() != VJavaSyntaxKind.CALL_STMT || name.kind() != VJavaSyntaxKind.NAME
                        || call.parent() == null || call.parent().kind() != VJavaSyntaxKind.BLOCK
                        || call.childNodes().stream().anyMatch(c -> c.kind() == VJavaSyntaxKind.ARG_LIST
                        && !c.childNodes().isEmpty())) {
                    return RefactoringResult.refused("Das Label '" + labelName + "' wird in " + f + " Zeile "
                            + lineOf(text, o.offset()) + " nicht per 'call' ohne Argumente verwendet");
                }
                String callIndent = RefactoringSupport.indentOf(text, call.offset());
                String inlined = body.isEmpty() ? ""
                        : RefactoringSupport.reindent(body, bodyIndent, callIndent).substring(callIndent.length());
                edits.add(new LspWorkspaceEdit.TextEdit(call.offset(),
                        RefactoringSupport.contentEnd(text, call) - call.offset(), inlined));
                calls++;
            }
            if (f.equals(defFile)) {
                int from = decl.offset();
                int to = decl.endOffset();
                if (to < text.length() && text.charAt(to) == '\n'
                        && (from == 0 || text.charAt(from - 1) == '\n' && from >= 2 && text.charAt(from - 2) == '\n')) {
                    to++;
                }
                if (to >= text.length() && from >= 2 && text.charAt(from - 1) == '\n'
                        && text.charAt(from - 2) == '\n') {
                    from--; // am Dateiende keine verwaiste Leerzeile zurücklassen
                }
                edits.add(new LspWorkspaceEdit.TextEdit(from, to - from, ""));
            }
            if (!edits.isEmpty()) {
                changes.put(f, edits);
            }
        }
        if (calls == 0) {
            return RefactoringResult.refused("Das Label '" + labelName + "' wird nirgends per 'call' aufgerufen");
        }
        LspWorkspaceEdit edit = new LspWorkspaceEdit(changes, Map.of());
        Map<String, String> after = new LinkedHashMap<>();
        for (Map.Entry<String, String> en : RefactoringSupport.allTexts(db).entrySet()) {
            after.put(en.getKey(), changes.containsKey(en.getKey())
                    ? LspWorkspaceEdit.apply(en.getValue(), changes.get(en.getKey())) : en.getValue());
        }
        return checked(RefactoringSupport.allTexts(db), after, edit);
    }

    private RefactoringResult checked(Map<String, String> before, Map<String, String> after, LspWorkspaceEdit edit) {
        if (RefactoringSupport.errorCount(after) > RefactoringSupport.errorCount(before)) {
            return RefactoringResult.refused("Das Ergebnis würde Fehler einführen; Refactoring verworfen");
        }
        return RefactoringResult.applied(edit);
    }

    private static int lineOf(String text, int offset) {
        int line = 1;
        for (int i = 0; i < offset && i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    /** Liefert (Datei, LABEL_DECL)-Paare aller Definitionen eines Labels. */
    private List<Object[]> labelDefinitions(String name) {
        List<Object[]> out = new ArrayList<>();
        for (String f : db.files()) {
            for (SyntaxNode n : db.parse(f).syntax().root().descendants()) {
                if (n.kind() == VJavaSyntaxKind.LABEL_DECL && RefactoringSupport.declaredName(n).equals(name)) {
                    out.add(new Object[]{f, n});
                }
            }
        }
        return out;
    }

    /** Prüft, ob Anweisungen den Kontrollfluss oder die Aufruftiefe verändern würden. */
    private static String flowProblem(List<SyntaxNode> nodes, boolean inline) {
        for (SyntaxNode n : nodes) {
            if (RefactoringSupport.hasError(n)) {
                return "Die Anweisungen enthalten Syntaxfehler";
            }
            for (SyntaxToken t : n.tokens()) {
                String why = switch (t.kind()) {
                    case JUMP_KW -> "ein 'jump'";
                    case RETURN_KW -> "ein 'return'";
                    case THIN_ARROW -> "einen Menü-Sprung ('->')";
                    default -> null;
                };
                if (why != null) {
                    return "Die Anweisungen enthalten " + why + " und würden den Ablauf ändern"
                            + (inline ? " (Inline)" : "");
                }
            }
            for (SyntaxNode d : n.descendants()) {
                if (d.kind() == VJavaSyntaxKind.COMMAND_STMT && !d.childNodes().isEmpty()
                        && d.childNodes().get(0).text().strip().equals("local")) {
                    return "Die Anweisungen deklarieren eine 'local'-Variable (an die Aufruftiefe gebunden)";
                }
            }
        }
        return null;
    }

    private static String parameterProblem(SyntaxNode label, List<SyntaxNode> selected) {
        Set<String> params = new HashSet<>();
        for (SyntaxNode c : label.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.PARAM_LIST) {
                for (SyntaxNode p : c.childNodes()) {
                    if (p.kind() == VJavaSyntaxKind.PARAM) {
                        params.add(RefactoringSupport.declaredName(p));
                    }
                }
            }
        }
        if (params.isEmpty()) {
            return null;
        }
        Pattern interpolation = Pattern.compile("(?<!\\[)\\[\\s*([A-Za-z_]\\w*)");
        for (SyntaxNode n : selected) {
            for (SyntaxToken t : n.tokens()) {
                if (t.kind() == VJavaSyntaxKind.STRING) {
                    Matcher m = interpolation.matcher(t.text());
                    while (m.find()) {
                        if (params.contains(m.group(1))) {
                            return "Die Anweisungen verwenden den Label-Parameter '" + m.group(1) + "'";
                        }
                    }
                } else if (params.contains(t.text()) && t.kind() == VJavaSyntaxKind.IDENT) {
                    return "Die Anweisungen verwenden den Label-Parameter '" + t.text() + "'";
                }
            }
        }
        return null;
    }
}
