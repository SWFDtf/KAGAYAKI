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

/**
 * Safe-Delete mit Referenzprüfung ({@code #5278}): löscht ein Top-Level-Symbol (Label, Funktion, {@code record},
 * {@code enum}, {@code let}, {@code define}/{@code default}) nur, wenn es keine Verwendung gibt. Andernfalls bricht
 * die Aktion ab und liefert alle Verwendungen mit Datei, Zeile, Spalte und Quelltextzeile als Vorschau.
 *
 * <p>Als Verwendung zählen Sprünge und Aufrufe von Labels (auch als String-Aktion), Namensverweise, Importe und
 * {@code export}-Einträge sowie Typverweise; Verwendungen innerhalb der zu löschenden Deklaration selbst
 * (Rekursion) zählen nicht. Lokale Namen mit gleichem Namen in anderen Funktionen sind andere Symbole. Als letzte
 * Sicherung wird das Ergebnis erneut analysiert: führt das Löschen zu zusätzlichen Fehlern, wird abgebrochen.</p>
 */
public final class SafeDeleteAction {

    /**
     * Eine Verwendung des Symbols.
     *
     * @param file    Datei
     * @param line    1-basierte Zeile
     * @param column  1-basierte Spalte
     * @param preview Quelltextzeile (getrimmt)
     */
    public record Usage(String file, int line, int column, String preview) {
    }

    /**
     * Ergebnis der Aktion.
     *
     * @param deleted {@code true}, wenn die Änderung das Symbol löscht
     * @param edit    Änderung oder {@code null} bei Abbruch
     * @param usages  Verwendungen, die das Löschen verhindern
     * @param message Meldung für den Nutzer
     */
    public record Result(boolean deleted, LspWorkspaceEdit edit, List<Usage> usages, String message) {

        /**
         * Kopiert die Verwendungen.
         *
         * @param deleted {@code true} bei Löschung
         * @param edit    Änderung oder {@code null}
         * @param usages  Verwendungen
         * @param message Meldung
         */
        public Result {
            usages = List.copyOf(usages);
        }
    }

    private static final Set<VJavaSyntaxKind> DECLARATIONS = Set.of(VJavaSyntaxKind.LABEL_DECL,
            VJavaSyntaxKind.FN_DECL, VJavaSyntaxKind.RECORD_DECL, VJavaSyntaxKind.ENUM_DECL,
            VJavaSyntaxKind.LET_STMT, VJavaSyntaxKind.DEFINE_DECL);

    private final AnalysisDatabase db;

    /**
     * Erzeugt die Aktion.
     *
     * @param db Analyse-Datenbank
     */
    public SafeDeleteAction(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Löscht das Symbol am Offset, sofern es unbenutzt ist.
     *
     * @param file   Datei
     * @param offset Offset im Namen des Symbols (Deklaration oder Verwendung)
     * @return Ergebnis: gelöscht oder abgebrochen mit Verwendungen
     */
    public Result safeDelete(String file, int offset) {
        String text = db.fileText(file);
        if (text == null) {
            return abort("Unbekanntes Dokument: " + file);
        }
        VJavaReferences.Occurrence at = null;
        for (VJavaReferences.Occurrence o : VJavaReferences.scan(db.parse(file).syntax())) {
            if (o.offset() <= offset && offset <= o.end() && o.scope() < 0
                    && o.role() != VJavaReferences.Role.NAMED_ARGUMENT) {
                at = o;
            }
        }
        if (at == null) {
            return abort("Am Cursor steht kein löschbares Top-Level-Symbol");
        }
        String name = at.name();
        VJavaReferences.Namespace ns = at.namespace();
        String defFile = null;
        SyntaxNode decl = null;
        int definitions = 0;
        for (String f : db.files()) {
            for (VJavaReferences.Occurrence o : VJavaReferences.scan(db.parse(f).syntax())) {
                if (o.namespace() == ns && o.name().equals(name) && o.role() == VJavaReferences.Role.DEFINITION
                        && o.scope() < 0) {
                    SyntaxNode d = declarationAt(f, o.offset());
                    if (d != null) {
                        defFile = f;
                        decl = d;
                        definitions++;
                    }
                }
            }
        }
        if (definitions != 1) {
            return abort(definitions == 0 ? "Keine Definition von '" + name + "' gefunden"
                    : "'" + name + "' ist mehrfach definiert");
        }
        List<Usage> usages = usages(name, ns, defFile, decl);
        if (!usages.isEmpty()) {
            return new Result(false, null, usages, "'" + name + "' wird an " + usages.size()
                    + " Stelle(n) verwendet; Löschen abgebrochen");
        }
        String defText = db.fileText(defFile);
        int from = RefactoringSupport.lineStart(defText, decl.offset());
        while (from > 0) {
            int prev = RefactoringSupport.lineStart(defText, from - 1);
            if (!defText.substring(prev, from - 1).strip().startsWith("///")) {
                break;
            }
            from = prev;
        }
        int to = decl.endOffset();
        if (to < defText.length() && defText.charAt(to) == '\n' && (from == 0 || defText.charAt(from - 1) == '\n'
                && from >= 2 && defText.charAt(from - 2) == '\n')) {
            to++;
        }
        if (to >= defText.length() && from >= 2 && defText.charAt(from - 1) == '\n'
                && defText.charAt(from - 2) == '\n') {
            from--; // am Dateiende keine verwaiste Leerzeile zurücklassen
        }
        LspWorkspaceEdit edit = new LspWorkspaceEdit(Map.of(defFile,
                List.of(new LspWorkspaceEdit.TextEdit(from, to - from, ""))), Map.of());
        Map<String, String> before = RefactoringSupport.allTexts(db);
        Map<String, String> after = new LinkedHashMap<>(before);
        after.put(defFile, LspWorkspaceEdit.apply(defText, edit.changes().get(defFile)));
        if (RefactoringSupport.errorCount(after) > RefactoringSupport.errorCount(before)) {
            return abort("Das Löschen von '" + name + "' würde Fehler einführen; abgebrochen");
        }
        return new Result(true, edit, List.of(), "'" + name + "' gelöscht");
    }

    private SyntaxNode declarationAt(String file, int offset) {
        SyntaxToken t = db.parse(file).syntax().root().tokenAt(offset);
        for (SyntaxNode n = t == null ? null : t.parent(); n != null; n = n.parent()) {
            if (DECLARATIONS.contains(n.kind()) && n.parent() != null
                    && n.parent().kind() == VJavaSyntaxKind.SOURCE_FILE) {
                return n;
            }
        }
        return null;
    }

    private List<Usage> usages(String name, VJavaReferences.Namespace ns, String defFile, SyntaxNode decl) {
        List<Usage> out = new ArrayList<>();
        for (String f : db.files()) {
            String text = db.fileText(f);
            List<Integer> offsets = new ArrayList<>();
            Set<Integer> excluded = new HashSet<>();
            for (VJavaReferences.Occurrence o : VJavaReferences.scan(db.parse(f).syntax())) {
                if (o.namespace() == ns && o.name().equals(name) && o.scope() < 0
                        && o.role() != VJavaReferences.Role.DEFINITION
                        && o.role() != VJavaReferences.Role.NAMED_ARGUMENT) {
                    offsets.add(o.offset());
                } else if (o.name().equals(name)) {
                    excluded.add(o.offset());
                }
            }
            if (ns == VJavaReferences.Namespace.VALUE) {
                // Konservativ: auch Befehlszeilen (show eva), Typangaben und Ähnliches zählen als Verwendung
                for (SyntaxToken t : db.parse(f).syntax().root().tokens()) {
                    if (t.text().equals(name) && isNameToken(t) && !excluded.contains(t.offset())
                            && !offsets.contains(t.offset())) {
                        offsets.add(t.offset());
                    }
                }
            }
            offsets.sort(Integer::compare);
            for (int offset : offsets) {
                if (f.equals(defFile) && offset >= decl.offset() && offset < decl.endOffset()) {
                    continue;
                }
                int ls = RefactoringSupport.lineStart(text, offset);
                int line = 1;
                for (int i = 0; i < ls; i++) {
                    if (text.charAt(i) == '\n') {
                        line++;
                    }
                }
                out.add(new Usage(f, line, offset - ls + 1,
                        text.substring(ls, RefactoringSupport.lineEnd(text, offset)).strip()));
            }
        }
        return out;
    }

    /** Namensähnliches Token, das kein Feldzugriff und keine Deklaration eines Parameters ist. */
    private static boolean isNameToken(SyntaxToken t) {
        SyntaxNode p = t.parent();
        if (p == null || t.kind() == VJavaSyntaxKind.COMMENT || t.kind() == VJavaSyntaxKind.STRING) {
            return false;
        }
        if (t.kind() != VJavaSyntaxKind.IDENT && p.kind() != VJavaSyntaxKind.NAME
                && p.kind() != VJavaSyntaxKind.NAME_REF) {
            return false;
        }
        return p.parent() == null || p.parent().kind() != VJavaSyntaxKind.FIELD_EXPR
                || p.kind() != VJavaSyntaxKind.NAME;
    }

    private static Result abort(String message) {
        return new Result(false, null, List.of(), message);
    }
}
