package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Code-Actions und Quickfixes ({@code #5237}): undefinierte Labels anlegen, Tippfehler korrigieren und fehlende
 * {@code from … import …}-Zeilen ergänzen — jeweils als {@link LspWorkspaceEdit}.
 */
public final class CodeActionProvider {

    /** Diagnosecode für Sprünge auf unbekannte Labels. */
    public static final String UNDEFINED_LABEL = "UNDEFINED_LABEL";

    /**
     * Ein ungelöster Name.
     *
     * @param code   Diagnosecode
     * @param name   Name
     * @param offset Offset
     */
    public record Problem(String code, String name, int offset) {
    }

    /**
     * Ein Quickfix.
     *
     * @param title Titel
     * @param edit  Änderung
     */
    public record Action(String title, LspWorkspaceEdit edit) {
    }

    private static final Pattern HEADER_LINE = Pattern.compile("(?m)^(?:module|import|from)\\b[^\\n]*(?:\\n|$)");

    private final AnalysisDatabase db;

    /**
     * Erzeugt den Provider.
     *
     * @param db Analyse-Datenbank
     */
    public CodeActionProvider(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Liefert Sprünge auf Labels, die keine Workspace-Datei definiert.
     *
     * @param file Datei
     * @return Probleme in Quellreihenfolge
     */
    public List<Problem> undefinedLabels(String file) {
        Map<String, String> labels = definitions(VJavaReferences.Namespace.LABEL);
        List<Problem> out = new ArrayList<>();
        for (VJavaReferences.Occurrence o : VJavaReferences.scan(db.parse(file).syntax())) {
            if (o.namespace() == VJavaReferences.Namespace.LABEL && !labels.containsKey(o.name())) {
                out.add(new Problem(UNDEFINED_LABEL, o.name(), o.offset()));
            }
        }
        return out;
    }

    /**
     * {@code textDocument/codeAction} für einen Bereich.
     *
     * @param file  Datei
     * @param start Bereichsbeginn
     * @param end   Bereichsende
     * @return Quickfixes
     */
    public List<Action> codeActions(String file, int start, int end) {
        List<Action> out = new ArrayList<>();
        if (db.fileText(file) == null) {
            return out;
        }
        String text = db.fileText(file);
        Map<String, String> labels = definitions(VJavaReferences.Namespace.LABEL);
        for (Problem p : undefinedLabels(file)) {
            if (p.offset() > end || p.offset() + p.name().length() < start) {
                continue;
            }
            for (String candidate : labels.keySet()) {
                if (isTypo(p.name(), candidate)) {
                    out.add(replace("Tippfehler korrigieren: " + candidate, file, p, candidate));
                }
            }
            if (!p.name().matches("[A-Za-z_]\\w*")) {
                continue;
            }
            String stub = (text.isEmpty() || text.endsWith("\n") ? "" : "\n") + "\nlabel " + p.name() + ":\n"
                    + "    return\n";
            out.add(new Action("Label '" + p.name() + "' anlegen", new LspWorkspaceEdit(
                    Map.of(file, List.of(new LspWorkspaceEdit.TextEdit(text.length(), 0, stub))), Map.of())));
        }
        functionActions(file, start, end, out);
        return out;
    }

    private void functionActions(String file, int start, int end, List<Action> out) {
        String text = db.fileText(file);
        Map<String, String> values = definitions(VJavaReferences.Namespace.VALUE);
        List<VJavaReferences.Occurrence> local = VJavaReferences.scan(db.parse(file).syntax());
        for (VJavaReferences.Occurrence o : local) {
            if (o.namespace() != VJavaReferences.Namespace.VALUE || o.role() != VJavaReferences.Role.REFERENCE
                    || o.offset() > end || o.end() < start || !text.startsWith("(", o.end())) {
                continue;
            }
            boolean imported = local.stream().anyMatch(d -> d.name().equals(o.name())
                    && (d.role() == VJavaReferences.Role.DEFINITION || isImport(file, d.offset())));
            if (imported) {
                continue;
            }
            String definer = values.get(o.name());
            String module = definer == null ? null : moduleOf(definer);
            if (module != null) {
                Matcher m = HEADER_LINE.matcher(text);
                int at = 0;
                while (m.find()) {
                    at = m.end();
                }
                String line = (at > 0 && text.charAt(at - 1) != '\n' ? "\n" : "") + "from " + module + " import "
                        + o.name() + "\n";
                out.add(new Action("Import hinzufügen: from " + module + " import " + o.name(),
                        new LspWorkspaceEdit(Map.of(file, List.of(new LspWorkspaceEdit.TextEdit(at, 0, line))),
                                Map.of())));
            } else if (definer == null) {
                for (String candidate : values.keySet()) {
                    if (isTypo(o.name(), candidate)) {
                        out.add(replace("Tippfehler korrigieren: " + candidate, file,
                                new Problem("UNKNOWN_FUNCTION", o.name(), o.offset()), candidate));
                    }
                }
            }
        }
    }

    private boolean isImport(String file, int offset) {
        for (SyntaxNode n : db.parse(file).syntax().root().descendants()) {
            if (n.kind() == VJavaSyntaxKind.IMPORT_ITEM && offset >= n.offset() && offset < n.endOffset()) {
                return true;
            }
        }
        return false;
    }

    private String moduleOf(String file) {
        for (SyntaxNode n : db.parse(file).syntax().root().descendants()) {
            if (n.kind() == VJavaSyntaxKind.MODULE_DECL) {
                return n.text().strip().substring("module".length()).strip();
            }
        }
        return null;
    }

    private Map<String, String> definitions(VJavaReferences.Namespace namespace) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String f : db.files()) {
            for (VJavaReferences.Occurrence o : VJavaReferences.scan(db.parse(f).syntax())) {
                if (o.namespace() == namespace && o.scope() < 0
                        && o.role() == VJavaReferences.Role.DEFINITION) {
                    out.putIfAbsent(o.name(), f);
                }
            }
        }
        return out;
    }

    private static Action replace(String title, String file, Problem p, String replacement) {
        return new Action(title, new LspWorkspaceEdit(Map.of(file,
                List.of(new LspWorkspaceEdit.TextEdit(p.offset(), p.name().length(), replacement))), Map.of()));
    }

    /** Levenshtein-Abstand 1, ab fünf Zeichen auch 2. */
    private static boolean isTypo(String a, String b) {
        int max = a.length() >= 5 ? 2 : 1;
        if (a.length() < 3 || Math.abs(a.length() - b.length()) > max) {
            return false;
        }
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            row[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int diagonal = row[0];
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int up = row[j];
                row[j] = Math.min(Math.min(up, row[j - 1]) + 1,
                        diagonal + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
                diagonal = up;
            }
        }
        return row[b.length()] <= max;
    }
}
