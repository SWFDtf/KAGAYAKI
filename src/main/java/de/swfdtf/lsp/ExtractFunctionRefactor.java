package de.swfdtf.lsp;

import de.swfdtf.lsp.RefactoringSupport.Decl;
import de.swfdtf.lsp.RefactoringSupport.Scan;
import de.swfdtf.lsp.RefactoringSupport.Use;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Extract-Function-Refactoring ({@code #5274}): zieht vollständige Anweisungen aus einem {@code def}-Rumpf in eine
 * neue Top-Level-Funktion.
 *
 * <p>Parameter sind alle Variablen des umschließenden Gültigkeitsbereichs, die die Auswahl liest oder
 * zuweist. Rückgabewerte sind die in der Auswahl zugewiesenen äußeren {@code var}s und die in der Auswahl
 * deklarierten Namen, die danach noch gebraucht werden: ein Wert wird direkt zurückgegeben, mehrere als Tupel und
 * an der Aufrufstelle per {@code match} wieder aufgeteilt. Endet die Auswahl mit {@code return} (alle Pfade
 * kehren zurück), wird der Aufruf selbst zurückgegeben. Abgelehnt werden: unvollständige Anweisungen, vorzeitiges
 * {@code return} in der Mitte, Aufrufe lokaler Funktionen des Rumpfes, schreibende Closures auf äußere Variablen,
 * Namenskonflikte sowie Ergebnisse, die mehr Fehler als das Original hätten (Typprüfung). Parameter erhalten die
 * Typannotation des Originals; ohne Annotation bleibt der Typ der Inferenz überlassen.</p>
 */
public final class ExtractFunctionRefactor {

    private final AnalysisDatabase db;

    /**
     * Erzeugt das Refactoring.
     *
     * @param db Analyse-Datenbank
     */
    public ExtractFunctionRefactor(AnalysisDatabase db) {
        this.db = db;
    }

    /** Ein Rückgabewert der extrahierten Funktion. */
    private record Output(String name, boolean declared, boolean mutable, int offset) {
    }

    /**
     * Extrahiert die Anweisungen im Bereich in eine neue Funktion.
     *
     * @param file  Datei
     * @param start Beginn der Auswahl (Leerraum am Rand ist erlaubt)
     * @param end   Ende der Auswahl (exklusiv)
     * @param name  Name der neuen Funktion
     * @return Ergebnis mit Änderung oder Verweigerungsgrund
     */
    public RefactoringResult extract(String file, int start, int end, String name) {
        String text = db.fileText(file);
        if (text == null) {
            return RefactoringResult.refused("Unbekanntes Dokument: " + file);
        }
        if (!RefactoringSupport.isIdentifier(name)) {
            return RefactoringResult.refused("Ungültiger Funktionsname: " + name);
        }
        int s = start;
        int e = end;
        while (s < e && Character.isWhitespace(text.charAt(s))) {
            s++;
        }
        while (e > s && Character.isWhitespace(text.charAt(e - 1))) {
            e--;
        }
        if (s >= e) {
            return RefactoringResult.refused("Leere Auswahl");
        }
        SyntaxNode root = db.parse(file).syntax().root();
        SyntaxNode block = RefactoringSupport.innermost(root, s, e, VJavaSyntaxKind.BLOCK);
        SyntaxNode fn = block == null ? null : RefactoringSupport.enclosing(block, VJavaSyntaxKind.FN_DECL);
        if (fn == null) {
            return RefactoringResult.refused("Die Auswahl liegt in keinem Funktionsrumpf mit Anweisungsblock");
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
        for (SyntaxNode n : selected) {
            if (RefactoringSupport.hasError(n)) {
                return RefactoringResult.refused("Die Auswahl enthält Syntaxfehler");
            }
        }
        if (text.substring(RefactoringSupport.lineStart(text, s), s).indexOf('\t') >= 0) {
            return RefactoringResult.refused("Tabulatoren in der Einrückung werden nicht unterstützt");
        }

        Scan scan = new Scan();
        for (SyntaxNode n : selected) {
            Scan one = RefactoringSupport.scan(n);
            scan.uses.addAll(one.uses);
            scan.decls.addAll(one.decls);
        }
        Map<String, Decl> scopeVars = new LinkedHashMap<>();
        Set<String> localFunctions = new HashSet<>();
        collectScope(block, s, scopeVars, localFunctions);

        Set<String> params = new LinkedHashSet<>();
        List<Output> outputs = new ArrayList<>();
        String problem = analyse(selected, scan, scopeVars, localFunctions, params, outputs);
        if (problem != null) {
            return RefactoringResult.refused(problem);
        }
        // Rückgabewerte, die nach der Auswahl noch gebraucht werden
        Scan after = RefactoringSupport.scan(block);
        final int selectionEnd = RefactoringSupport.contentEnd(text, selected.get(selected.size() - 1));
        for (SyntaxNode n : selected) {
            if (n.kind() == VJavaSyntaxKind.LET_STMT) {
                String declared = RefactoringSupport.declaredName(n);
                boolean usedAfter = after.uses.stream()
                        .anyMatch(u -> u.name().equals(declared) && u.offset() >= selectionEnd);
                if (usedAfter) {
                    outputs.add(new Output(declared, true, RefactoringSupport.hasToken(n, VJavaSyntaxKind.VAR_KW),
                            RefactoringSupport.nameNode(n).offset()));
                }
            } else if (n.kind() == VJavaSyntaxKind.FN_DECL) {
                String declared = RefactoringSupport.declaredName(n);
                if (after.uses.stream().anyMatch(u -> u.name().equals(declared) && u.offset() >= selectionEnd)) {
                    return RefactoringResult.refused("Die lokale Funktion '" + declared
                            + "' wird nach der Auswahl noch verwendet");
                }
            }
        }
        outputs.sort((a, b) -> Integer.compare(a.offset(), b.offset()));
        boolean hasReturn = containsReturn(selected);
        boolean endsWithReturn = selected.get(selected.size() - 1).kind() == VJavaSyntaxKind.RETURN_STMT;
        if (hasReturn && !endsWithReturn) {
            return RefactoringResult.refused("Die Auswahl enthält ein vorzeitiges 'return' und endet nicht damit");
        }
        if (hasReturn && !outputs.isEmpty()) {
            return RefactoringResult.refused("Die Auswahl endet mit 'return' und ändert zugleich Variablen");
        }
        for (Decl d : scopeVars.values()) {
            if (d.name().equals(name)) {
                return RefactoringResult.refused("Der Name '" + name + "' ist im Rumpf bereits eine Variable");
            }
        }
        if (topLevelNames().contains(name)) {
            return RefactoringResult.refused("Der Name '" + name + "' ist im Projekt bereits deklariert");
        }
        return build(file, text, root, fn, selected, name, new ArrayList<>(params), outputs, scopeVars, hasReturn);
    }

    private static void collectScope(SyntaxNode block, int s, Map<String, Decl> vars, Set<String> fns) {
        for (SyntaxNode a = block; a != null && a.kind() != VJavaSyntaxKind.SOURCE_FILE; a = a.parent()) {
            if (a.kind() == VJavaSyntaxKind.BLOCK) {
                for (SyntaxNode c : RefactoringSupport.statements(a)) {
                    if (c.offset() >= s) {
                        break;
                    }
                    if (c.kind() == VJavaSyntaxKind.LET_STMT) {
                        vars.putIfAbsent(RefactoringSupport.declaredName(c), new Decl(RefactoringSupport
                                .declaredName(c), c.offset(), RefactoringSupport.hasToken(c, VJavaSyntaxKind.VAR_KW),
                                VJavaSyntaxKind.LET_STMT));
                    } else if (c.kind() == VJavaSyntaxKind.FN_DECL) {
                        fns.add(RefactoringSupport.declaredName(c));
                    }
                }
            } else if (a.kind() == VJavaSyntaxKind.FN_DECL) {
                for (SyntaxNode list : a.childNodes()) {
                    if (list.kind() == VJavaSyntaxKind.PARAM_LIST) {
                        for (SyntaxNode p : list.childNodes()) {
                            if (p.kind() == VJavaSyntaxKind.PARAM) {
                                String pn = RefactoringSupport.declaredName(p);
                                vars.putIfAbsent(pn, new Decl(pn, p.offset(), false, VJavaSyntaxKind.PARAM));
                            }
                        }
                    }
                }
            }
        }
    }

    private static String analyse(List<SyntaxNode> selected, Scan scan, Map<String, Decl> scopeVars,
                                  Set<String> localFunctions, Set<String> params, List<Output> outputs) {
        List<Use> uses = new ArrayList<>(scan.uses);
        uses.sort((a, b) -> Integer.compare(a.offset(), b.offset()));
        List<SyntaxNode> nested = new ArrayList<>();
        for (SyntaxNode n : selected) {
            for (SyntaxNode d : n.descendants()) {
                if (d.kind() == VJavaSyntaxKind.FN_DECL || d.kind() == VJavaSyntaxKind.LAMBDA_EXPR) {
                    nested.add(d);
                }
            }
        }
        Set<String> assigned = new HashSet<>();
        for (Use u : uses) {
            boolean shadowed = scan.decls.stream().anyMatch(d -> d.name().equals(u.name()) && d.offset() < u.offset()
                    && (d.kind() == VJavaSyntaxKind.LET_STMT || d.kind() == VJavaSyntaxKind.FN_DECL));
            if (shadowed) {
                continue;
            }
            if (localFunctions.contains(u.name())) {
                return "Die Auswahl verwendet die lokale Funktion '" + u.name() + "' des umschließenden Rumpfes";
            }
            Decl d = scopeVars.get(u.name());
            if (d == null) {
                continue;
            }
            params.add(u.name());
            if (u.write()) {
                if (!d.mutable()) {
                    return "Die Auswahl weist '" + u.name() + "' zu, das nicht als 'var' deklariert ist";
                }
                for (SyntaxNode f : nested) {
                    if (u.offset() >= f.offset() && u.offset() < f.endOffset()) {
                        return "Eine Closure in der Auswahl schreibt die äußere Variable '" + u.name() + "'";
                    }
                }
                if (assigned.add(u.name())) {
                    outputs.add(new Output(u.name(), false, true, u.offset()));
                }
            }
        }
        return null;
    }

    private static boolean containsReturn(List<SyntaxNode> selected) {
        for (SyntaxNode n : selected) {
            for (SyntaxNode d : n.descendants()) {
                if (d.kind() != VJavaSyntaxKind.RETURN_STMT) {
                    continue;
                }
                boolean inNested = false;
                for (SyntaxNode a = d.parent(); a != null && a != n.parent(); a = a.parent()) {
                    if (a.kind() == VJavaSyntaxKind.FN_DECL) {
                        inNested = true;
                        break;
                    }
                }
                if (!inNested) {
                    return true;
                }
            }
        }
        return false;
    }

    private Set<String> topLevelNames() {
        Set<String> out = new HashSet<>();
        for (String f : db.files()) {
            for (SyntaxNode n : db.parse(f).syntax().root().childNodes()) {
                if (n.kind() == VJavaSyntaxKind.FN_DECL || n.kind() == VJavaSyntaxKind.RECORD_DECL
                        || n.kind() == VJavaSyntaxKind.ENUM_DECL || n.kind() == VJavaSyntaxKind.LET_STMT
                        || n.kind() == VJavaSyntaxKind.LABEL_DECL) {
                    out.add(RefactoringSupport.declaredName(n));
                } else if (n.kind() == VJavaSyntaxKind.DEFINE_DECL) {
                    n.childNodes().stream().filter(c -> c.kind() == VJavaSyntaxKind.PATH)
                            .forEach(c -> out.add(c.text().strip()));
                }
            }
        }
        return out;
    }

    private RefactoringResult build(String file, String text, SyntaxNode root, SyntaxNode fn,
                                    List<SyntaxNode> selected, String name, List<String> params,
                                    List<Output> outputs, Map<String, Decl> scopeVars, boolean hasReturn) {
        int s = selected.get(0).offset();
        int e = RefactoringSupport.contentEnd(text, selected.get(selected.size() - 1));
        String indent = RefactoringSupport.indentOf(text, s);
        String region = text.substring(RefactoringSupport.lineStart(text, s), e);
        StringBuilder def = new StringBuilder("def ").append(name).append('(');
        List<String> typed = new ArrayList<>();
        StringBuilder copies = new StringBuilder();
        for (String p : params) {
            boolean assigned = outputs.stream().anyMatch(o -> !o.declared() && o.name().equals(p));
            // Parameter sind unveränderlich: zugewiesene äußere Variablen kommen als Kopie in eine lokale var
            String paramName = assigned ? freshName(text, p + "_in") : p;
            typed.add(paramName + annotation(fn, p));
            if (assigned) {
                copies.append("    var ").append(p).append(" = ").append(paramName).append('\n');
            }
        }
        def.append(String.join(", ", typed)).append("):\n").append(copies);
        def.append(RefactoringSupport.reindent(region, indent, "    ")).append('\n');
        if (outputs.size() == 1) {
            def.append("    return ").append(outputs.get(0).name()).append('\n');
        } else if (outputs.size() > 1) {
            def.append("    return (").append(String.join(", ", outputs.stream().map(Output::name).toList()))
                    .append(")\n");
        }
        String call = name + "(" + String.join(", ", params) + ")";
        String site;
        if (hasReturn) {
            site = "return " + call;
        } else if (outputs.isEmpty()) {
            site = call;
        } else if (outputs.size() == 1) {
            site = binding(outputs.get(0)) + call;
        } else {
            String tmp = freshName(text, name + "_result");
            StringBuilder sb = new StringBuilder("let ").append(tmp).append(" = ").append(call);
            for (int i = 0; i < outputs.size(); i++) {
                List<String> slots = new ArrayList<>();
                for (int k = 0; k < outputs.size(); k++) {
                    slots.add(k == i ? "value" : "_");
                }
                sb.append('\n').append(indent).append(binding(outputs.get(i))).append("match ").append(tmp)
                        .append(":\n").append(indent).append("    (").append(String.join(", ", slots))
                        .append(") => value");
            }
            site = sb.toString();
        }
        SyntaxNode top = fn;
        while (top.parent() != null && top.parent().kind() != VJavaSyntaxKind.SOURCE_FILE) {
            top = top.parent();
        }
        int insertAt = top.endOffset();
        String insert = (insertAt > 0 && text.charAt(insertAt - 1) != '\n' ? "\n" : "") + "\n" + def;
        List<LspWorkspaceEdit.TextEdit> edits = List.of(new LspWorkspaceEdit.TextEdit(s, e - s, site),
                new LspWorkspaceEdit.TextEdit(insertAt, 0, insert));
        String result = LspWorkspaceEdit.apply(text, edits);
        Map<String, String> before = Map.of(file, text);
        if (RefactoringSupport.errorCount(Map.of(file, result)) > RefactoringSupport.errorCount(before)) {
            return RefactoringResult.refused("Das Ergebnis würde Fehler einführen (z. B. nicht ableitbare "
                    + "Parametertypen); Refactoring verworfen");
        }
        return RefactoringResult.applied(new LspWorkspaceEdit(Map.of(file, edits), Map.of()));
    }

    private static String binding(Output o) {
        if (!o.declared()) {
            return o.name() + " = ";
        }
        return (o.mutable() ? "var " : "let ") + o.name() + " = ";
    }

    private static String freshName(String text, String base) {
        String candidate = base;
        for (int i = 2; text.contains(candidate); i++) {
            candidate = base + i;
        }
        return candidate;
    }

    /** Typannotation des Originals, wenn der Name ein Parameter einer umschließenden Funktion ist. */
    private static String annotation(SyntaxNode fn, String name) {
        for (SyntaxNode f = fn; f != null; f = f.parent()) {
            if (f.kind() != VJavaSyntaxKind.FN_DECL) {
                continue;
            }
            for (SyntaxNode list : f.childNodes()) {
                if (list.kind() != VJavaSyntaxKind.PARAM_LIST) {
                    continue;
                }
                for (SyntaxNode p : list.childNodes()) {
                    if (p.kind() == VJavaSyntaxKind.PARAM && RefactoringSupport.declaredName(p).equals(name)) {
                        for (SyntaxNode c : p.childNodes()) {
                            if (c.kind() == VJavaSyntaxKind.TYPE_ANNOTATION) {
                                return c.text().strip().replaceAll("\\s+", " ").replaceFirst("^:\\s*", ": ");
                            }
                        }
                    }
                }
            }
        }
        return "";
    }
}
