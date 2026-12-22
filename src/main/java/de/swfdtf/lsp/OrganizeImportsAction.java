package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxElement;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Organisieren von Imports ({@code #5273}) als {@code source.organizeImports}-Action: entfernt ungenutzte Imports,
 * fasst gleiche Module zusammen, sortiert und gruppiert (zuerst {@code import …}, dann {@code from … import …},
 * dazwischen eine Leerzeile).
 *
 * <p>Ein Import gilt als genutzt, wenn sein Name (Alias, sonst letztes Pfadsegment bzw. importierter Name)
 * irgendwo außerhalb der Import-Zeilen als Bezeichner, in einer Textinterpolation {@code [name]} oder in einer
 * {@code export}-Liste vorkommt. Re-Exports ({@code from m import x} samt {@code export x}) bleiben dadurch
 * erhalten, auch wenn die Datei {@code x} selbst nie verwendet. Kommentarzeilen direkt über einem Import und ein
 * Zeilenkommentar dahinter wandern mit dem Import.</p>
 */
public final class OrganizeImportsAction {

    /** LSP-Code-Action-Art. */
    public static final String KIND = "source.organizeImports";

    private static final Pattern WORD = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern INTERPOLATION = Pattern.compile("(?<!\\[)\\[\\s*([A-Za-z_]\\w*)");

    private final AnalysisDatabase db;

    /**
     * Erzeugt die Action.
     *
     * @param db Analyse-Datenbank
     */
    public OrganizeImportsAction(AnalysisDatabase db) {
        this.db = db;
    }

    /** Ein Importeintrag in Zielform. */
    private record Entry(String module, String name, String alias) {
        String bound() {
            if (name == null) {
                return alias != null ? alias : module.substring(module.lastIndexOf('.') + 1);
            }
            return alias != null ? alias : name;
        }
    }

    /** Eine Importzeile mit Kommentaren. */
    private static final class Decl {
        final boolean from;
        final String module;
        final List<Entry> entries = new ArrayList<>();
        final List<String> leading = new ArrayList<>();
        String trailing;

        Decl(boolean from, String module) {
            this.from = from;
            this.module = module;
        }
    }

    /**
     * Erzeugt die Änderung für eine Datei.
     *
     * @param file Datei
     * @return Ergebnis; bei nichts zu tun eine leere Änderung, bei Syntaxfehlern in den Imports eine Verweigerung
     */
    public RefactoringResult organize(String file) {
        String text = db.fileText(file);
        if (text == null) {
            return RefactoringResult.refused("Unbekanntes Dokument: " + file);
        }
        SyntaxNode root = db.parse(file).syntax().root();
        Set<String> used = usedNames(root);
        List<LspWorkspaceEdit.TextEdit> edits = new ArrayList<>();
        List<SyntaxNode> run = new ArrayList<>();
        int previousEnd = 0;
        for (SyntaxNode n : root.childNodes()) {
            boolean isImport = n.kind() == VJavaSyntaxKind.IMPORT_DECL || n.kind() == VJavaSyntaxKind.FROM_IMPORT_DECL;
            if (isImport) {
                if (RefactoringSupport.hasError(n)) {
                    return RefactoringResult.refused("Syntaxfehler in einer Import-Zeile bei Offset " + n.offset());
                }
                run.add(n);
            } else {
                flush(text, run, used, previousEnd, edits);
                previousEnd = n.endOffset();
            }
        }
        flush(text, run, used, previousEnd, edits);
        Map<String, List<LspWorkspaceEdit.TextEdit>> changes = new LinkedHashMap<>();
        if (!edits.isEmpty()) {
            changes.put(file, edits);
        }
        return RefactoringResult.applied(new LspWorkspaceEdit(changes, Map.of()));
    }

    private void flush(String text, List<SyntaxNode> run, Set<String> used, int previousEnd,
                       List<LspWorkspaceEdit.TextEdit> edits) {
        if (run.isEmpty()) {
            return;
        }
        List<Decl> decls = new ArrayList<>();
        int regionStart = Integer.MAX_VALUE;
        int boundary = previousEnd;
        for (SyntaxNode n : run) {
            Decl d = parse(text, n);
            int start = leadingComments(text, n, boundary, d.leading);
            regionStart = Math.min(regionStart, start);
            boundary = n.endOffset();
            decls.add(d);
        }
        SyntaxNode last = run.get(run.size() - 1);
        int regionEnd = RefactoringSupport.contentEnd(text, last);
        boolean newline = regionEnd < text.length() && text.charAt(regionEnd) == '\n';
        String rebuilt = render(merge(decls, used));
        String replacement = rebuilt.isEmpty() ? "" : rebuilt + (newline ? "\n" : "");
        int end = newline ? regionEnd + 1 : regionEnd;
        if (rebuilt.isEmpty() && end < text.length() && text.charAt(end) == '\n'
                && (regionStart == 0 || text.charAt(regionStart - 1) == '\n'
                && regionStart >= 2 && text.charAt(regionStart - 2) == '\n')) {
            end++;
        }
        run.clear();
        if (!text.substring(regionStart, end).equals(replacement)) {
            LspWorkspaceEdit.TextEdit d = RefactoringSupport.diff(text.substring(regionStart, end), replacement);
            edits.add(new LspWorkspaceEdit.TextEdit(regionStart + d.offset(), d.length(), d.newText()));
        }
    }

    private static int leadingComments(String text, SyntaxNode n, int boundary, List<String> out) {
        int start = RefactoringSupport.lineStart(text, n.offset());
        List<String> found = new ArrayList<>();
        while (start > boundary) {
            int prevStart = RefactoringSupport.lineStart(text, start - 1);
            String line = text.substring(prevStart, start - 1).strip();
            if (prevStart < boundary || !line.startsWith("//")) {
                break;
            }
            found.add(0, line);
            start = prevStart;
        }
        out.addAll(found);
        return start;
    }

    private static Decl parse(String text, SyntaxNode n) {
        boolean from = n.kind() == VJavaSyntaxKind.FROM_IMPORT_DECL;
        String module = "";
        String alias = null;
        String trailing = null;
        List<Entry> items = new ArrayList<>();
        boolean afterAs = false;
        for (SyntaxElement e : n.children()) {
            if (e instanceof SyntaxNode c) {
                if (c.kind() == VJavaSyntaxKind.PATH) {
                    module = c.text().replaceAll("\\s+", "");
                } else if (c.kind() == VJavaSyntaxKind.NAME && afterAs) {
                    alias = c.text().strip();
                } else if (c.kind() == VJavaSyntaxKind.IMPORT_ITEM) {
                    items.add(item(module, c));
                }
            } else if (e instanceof SyntaxToken t) {
                if (t.kind() == VJavaSyntaxKind.AS_KW) {
                    afterAs = true;
                } else if (t.kind() == VJavaSyntaxKind.COMMENT) {
                    trailing = t.text().strip();
                }
            }
        }
        Decl d = new Decl(from, module);
        d.trailing = trailing;
        if (from) {
            d.entries.addAll(items);
        } else {
            d.entries.add(new Entry(module, null, alias));
        }
        return d;
    }

    private static Entry item(String module, SyntaxNode itemNode) {
        String name = null;
        String alias = null;
        for (SyntaxNode c : itemNode.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.NAME) {
                if (name == null) {
                    name = c.text().strip();
                } else {
                    alias = c.text().strip();
                }
            }
        }
        return new Entry(module, name, alias);
    }

    private static Set<String> usedNames(SyntaxNode root) {
        Set<String> used = new HashSet<>();
        for (SyntaxToken t : root.tokens()) {
            SyntaxNode p = t.parent();
            boolean inImport = false;
            for (SyntaxNode a = p; a != null; a = a.parent()) {
                if (a.kind() == VJavaSyntaxKind.IMPORT_DECL || a.kind() == VJavaSyntaxKind.FROM_IMPORT_DECL) {
                    inImport = true;
                    break;
                }
            }
            if (inImport || t.kind() == VJavaSyntaxKind.COMMENT) {
                continue;
            }
            if (t.kind() == VJavaSyntaxKind.STRING) {
                Matcher m = INTERPOLATION.matcher(t.text());
                while (m.find()) {
                    used.add(m.group(1));
                }
            } else if (WORD.matcher(t.text()).matches()) {
                used.add(t.text());
            }
        }
        return used;
    }

    private static List<Decl> merge(List<Decl> decls, Set<String> used) {
        List<Decl> plain = new ArrayList<>();
        Map<String, Decl> byModule = new LinkedHashMap<>();
        Set<Entry> seen = new HashSet<>();
        for (Decl d : decls) {
            for (Entry e : d.entries) {
                if (!used.contains(e.bound()) || !seen.add(e)) {
                    continue;
                }
                Decl target;
                if (d.from) {
                    target = byModule.computeIfAbsent(d.module, m -> new Decl(true, m));
                } else {
                    target = new Decl(false, d.module);
                    plain.add(target);
                }
                target.entries.add(e);
                if (target.leading.isEmpty()) {
                    target.leading.addAll(d.leading);
                }
                if (target.trailing == null) {
                    target.trailing = d.trailing;
                }
            }
        }
        List<Decl> out = new ArrayList<>(plain);
        out.sort(Comparator.comparing((Decl d) -> d.module).thenComparing(d -> d.entries.get(0).bound()));
        List<Decl> froms = new ArrayList<>(byModule.values());
        for (Decl d : froms) {
            d.entries.sort(Comparator.comparing(Entry::name).thenComparing(e -> e.alias() == null ? "" : e.alias()));
        }
        froms.sort(Comparator.comparing((Decl d) -> d.module));
        out.addAll(froms);
        return out;
    }

    private static String render(List<Decl> decls) {
        StringBuilder sb = new StringBuilder();
        boolean wasPlain = false;
        for (int i = 0; i < decls.size(); i++) {
            Decl d = decls.get(i);
            if (i > 0) {
                sb.append(wasPlain && d.from ? "\n\n" : "\n");
            }
            wasPlain = !d.from;
            for (String c : d.leading) {
                sb.append(c).append('\n');
            }
            if (d.from) {
                sb.append("from ").append(d.module).append(" import ");
                List<String> items = new ArrayList<>();
                for (Entry e : d.entries) {
                    items.add(e.alias() == null ? e.name() : e.name() + " as " + e.alias());
                }
                sb.append(String.join(", ", items));
            } else {
                Entry e = d.entries.get(0);
                sb.append("import ").append(d.module);
                if (e.alias() != null) {
                    sb.append(" as ").append(e.alias());
                }
            }
            if (d.trailing != null) {
                sb.append("  ").append(d.trailing);
            }
        }
        return sb.toString();
    }
}
