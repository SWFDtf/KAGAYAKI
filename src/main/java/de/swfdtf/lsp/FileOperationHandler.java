package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxElement;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaCoreParser;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.net.URI;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reaktion auf Dateiumbenennungen ({@code #5260}): {@code workspace/willRenameFiles}. Aus den angekündigten
 * Umbenennungen und Verschiebungen entsteht ein {@link LspWorkspaceEdit}, das alle Verweise nachzieht, bevor der
 * Client die Dateien bewegt. Die Änderungen beziehen sich daher auf die alten URIs.
 *
 * <p>Angepasst werden drei Arten von Verweisen:</p>
 * <ul>
 *   <li><b>Importe:</b> Eine Skriptdatei ohne eigene {@code module}-Deklaration trägt den Dateinamen als Modulnamen.
 *       Ändert sich der Dateiname, zeigen {@code import alt} und {@code from alt import …} auf das neue Modul. Ein
 *       {@code import alt} ohne {@code as} wird zu {@code import neu as alt}, damit qualifizierte Zugriffe
 *       ({@code alt.f()}) gültig bleiben. Dateien mit {@code module}-Deklaration behalten ihren Modulnamen; ihre
 *       Importe bleiben unverändert.</li>
 *   <li><b>{@code include}-Pfade:</b> {@code include "pfad.vjava"} wird relativ zu einem Arbeitsbereichsordner oder zur
 *       einbindenden Datei aufgelöst; zeigt er auf eine verschobene Datei oder wandert die einbindende Datei, wird er
 *       im selben Stil neu geschrieben.</li>
 *   <li><b>Asset-Referenzen:</b> String-Literale mit dem alten Arbeitsbereichs-Pfad ({@code "bg/park.png"}) bekommen
 *       den neuen Pfad. Bei Ordnerumbenennungen wird das Präfix ersetzt.</li>
 * </ul>
 */
final class FileOperationHandler {

    /**
     * Eine angekündigte Umbenennung oder Verschiebung.
     *
     * @param oldUri bisherige URI (Datei oder Ordner)
     * @param newUri künftige URI
     */
    record Rename(String oldUri, String newUri) {
    }

    private static final Pattern INCLUDE = Pattern.compile("(?m)^([ \\t]*include[ \\t]+[\"'])([^\"'\\n]+)([\"'])");
    private static final Pattern MODULE_DECL = Pattern.compile("(?m)^[ \\t]*module[ \\t]+[A-Za-z_]");

    private final AnalysisDatabase db;
    private final Supplier<List<String>> roots;

    /**
     * Erzeugt den Handler.
     *
     * @param db    Analysedatenbank mit allen Projektdateien
     * @param roots liefert die URIs der Arbeitsbereichsordner
     */
    FileOperationHandler(AnalysisDatabase db, Supplier<List<String>> roots) {
        this.db = db;
        this.roots = roots;
    }

    /**
     * Berechnet die Änderungen für angekündigte Umbenennungen.
     *
     * @param renames Umbenennungen (Dateien oder Ordner)
     * @return Änderungen je Datei (bezogen auf die alten URIs); leer, wenn nichts nachzuziehen ist
     */
    LspWorkspaceEdit willRename(List<Rename> renames) {
        Map<String, List<LspWorkspaceEdit.TextEdit>> changes = new LinkedHashMap<>();
        List<Rename> fileMoves = expandFolders(renames);
        List<Path> rootPaths = new ArrayList<>();
        for (String r : roots.get()) {
            Path p = path(r);
            if (p != null) {
                rootPaths.add(p);
            }
        }
        Map<String, String> moduleIndex = db.moduleIndex();
        for (Rename mv : fileMoves) {
            updateImports(mv, moduleIndex, changes);
        }
        updateIncludes(fileMoves, rootPaths, changes);
        for (Rename mv : renames) {
            updateAssetStrings(mv, rootPaths, changes);
        }
        return new LspWorkspaceEdit(changes, Map.of());
    }

    // =================================================================================================================
    // Ordner
    // =================================================================================================================

    /** Ersetzt Ordnerumbenennungen durch Umbenennungen der darin liegenden, bekannten Dateien. */
    private List<Rename> expandFolders(List<Rename> renames) {
        List<Rename> out = new ArrayList<>();
        for (Rename r : renames) {
            String prefix = r.oldUri().endsWith("/") ? r.oldUri() : r.oldUri() + "/";
            String newPrefix = r.newUri().endsWith("/") ? r.newUri() : r.newUri() + "/";
            boolean folder = false;
            for (String f : new TreeSet<>(db.files())) {
                if (f.startsWith(prefix)) {
                    folder = true;
                    out.add(new Rename(f, newPrefix + f.substring(prefix.length())));
                }
            }
            if (!folder && db.fileText(r.oldUri()) != null) {
                out.add(r);
            }
        }
        return out;
    }

    // =================================================================================================================
    // Importe
    // =================================================================================================================

    private void updateImports(Rename mv, Map<String, String> moduleIndex,
                               Map<String, List<LspWorkspaceEdit.TextEdit>> changes) {
        String text = db.fileText(mv.oldUri());
        if (text == null || MODULE_DECL.matcher(text).find() || db.parse(mv.oldUri()).unit() == null) {
            return;
        }
        String oldModule = db.parse(mv.oldUri()).unit().name();
        String newModule = VJavaCoreParser.defaultModuleName(mv.newUri());
        if (oldModule.equals(newModule) || !mv.oldUri().equals(moduleIndex.get(oldModule))
                || moduleIndex.containsKey(newModule)) {
            return;
        }
        String oldAlias = oldModule.substring(oldModule.lastIndexOf('.') + 1);
        for (String file : db.files()) {
            for (SyntaxNode n : db.parse(file).syntax().root().childNodes()) {
                boolean plain = n.kind() == VJavaSyntaxKind.IMPORT_DECL;
                if (!plain && n.kind() != VJavaSyntaxKind.FROM_IMPORT_DECL) {
                    continue;
                }
                SyntaxNode pathNode = firstChild(n, VJavaSyntaxKind.PATH);
                int[] span = pathNode == null ? null : span(pathNode);
                if (span == null || !db.fileText(file).substring(span[0], span[1]).equals(oldModule)) {
                    continue;
                }
                boolean aliased = hasDirectToken(n, VJavaSyntaxKind.AS_KW);
                String replacement = plain && !aliased ? newModule + " as " + oldAlias : newModule;
                add(changes, file, span[0], span[1] - span[0], replacement);
            }
        }
    }

    // =================================================================================================================
    // include
    // =================================================================================================================

    /**
     * Schreibt {@code include}-Pfade neu. Ein Pfad ändert sich, wenn sein Ziel verschoben wird oder wenn die
     * einbindende Datei verschoben wird und der Pfad relativ zu ihr gilt. Verschieben sich beide gemeinsam
     * (Ordnerumbenennung), bleibt der relative Pfad unverändert.
     */
    private void updateIncludes(List<Rename> moves, List<Path> rootPaths,
                                Map<String, List<LspWorkspaceEdit.TextEdit>> changes) {
        Map<Path, Path> moved = new LinkedHashMap<>();
        for (Rename mv : moves) {
            Path from = path(mv.oldUri());
            Path to = path(mv.newUri());
            if (from != null && to != null) {
                moved.put(from, to);
            }
        }
        Set<Path> known = new HashSet<>();
        for (String f : db.files()) {
            Path p = path(f);
            if (p != null) {
                known.add(p);
            }
        }
        for (String file : db.files()) {
            Path self = path(file);
            if (self == null) {
                continue;
            }
            Path selfDir = self.getParent();
            Path newSelfDir = moved.getOrDefault(self, self).getParent();
            Matcher m = INCLUDE.matcher(db.fileText(file));
            while (m.find()) {
                String written = m.group(2);
                String clean = written.replace('\\', '/');
                List<Path> bases = new ArrayList<>(rootPaths);
                if (selfDir != null) {
                    bases.add(selfDir);
                }
                for (Path base : bases) {
                    Path target = base.resolve(clean).normalize();
                    if (!known.contains(target) && !moved.containsKey(target)) {
                        continue;
                    }
                    Path newBase = base == selfDir ? newSelfDir : base;
                    String updated = newBase.relativize(moved.getOrDefault(target, target)).toString()
                            .replace('\\', '/');
                    if (clean.startsWith("./") && !updated.startsWith("../")) {
                        updated = "./" + updated;
                    }
                    if (!updated.equals(clean)) {
                        add(changes, file, m.start(2), written.length(), updated);
                    }
                    break;
                }
            }
        }
    }

    // =================================================================================================================
    // Asset-Strings
    // =================================================================================================================

    private void updateAssetStrings(Rename mv, List<Path> rootPaths,
                                    Map<String, List<LspWorkspaceEdit.TextEdit>> changes) {
        Path oldPath = path(mv.oldUri());
        Path newPath = path(mv.newUri());
        if (oldPath == null || newPath == null) {
            return;
        }
        for (Path root : rootPaths) {
            if (!oldPath.startsWith(root) || !newPath.startsWith(root)) {
                continue;
            }
            String oldRel = root.relativize(oldPath).toString().replace('\\', '/');
            String newRel = root.relativize(newPath).toString().replace('\\', '/');
            if (oldRel.isEmpty() || oldRel.equals(newRel)) {
                continue;
            }
            for (String file : db.files()) {
                rewriteStrings(file, oldRel, newRel, changes);
            }
        }
    }

    private void rewriteStrings(String file, String oldRel, String newRel,
                                Map<String, List<LspWorkspaceEdit.TextEdit>> changes) {
        String text = db.fileText(file);
        LspTextLines lines = new LspTextLines(text);
        for (SyntaxToken t : db.parse(file).syntax().root().tokens()) {
            if (t.kind() != VJavaSyntaxKind.STRING || t.text().length() < 3) {
                continue;
            }
            if (lines.lineText(lines.lineOf(t.offset())).stripLeading().startsWith("include")) {
                continue;
            }
            String content = t.text().substring(1, t.text().length() - 1);
            String body = content.startsWith("./") ? content.substring(2) : content;
            int skipped = content.length() - body.length();
            if (body.equals(oldRel) || body.startsWith(oldRel + "/")) {
                add(changes, file, t.offset() + 1 + skipped, oldRel.length(), newRel);
            }
        }
    }

    // =================================================================================================================
    // Hilfen
    // =================================================================================================================

    private static void add(Map<String, List<LspWorkspaceEdit.TextEdit>> changes, String file, int offset, int length,
                            String text) {
        List<LspWorkspaceEdit.TextEdit> list = changes.computeIfAbsent(file, k -> new ArrayList<>());
        LspWorkspaceEdit.TextEdit edit = new LspWorkspaceEdit.TextEdit(offset, length, text);
        if (!list.contains(edit)) {
            list.add(edit);
        }
    }

    private static Path path(String uri) {
        try {
            return Path.of(URI.create(uri)).normalize();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static SyntaxNode firstChild(SyntaxNode n, VJavaSyntaxKind kind) {
        for (SyntaxNode c : n.childNodes()) {
            if (c.kind() == kind) {
                return c;
            }
        }
        return null;
    }

    private static boolean hasDirectToken(SyntaxNode n, VJavaSyntaxKind kind) {
        for (SyntaxElement e : n.children()) {
            if (e instanceof SyntaxToken t && t.kind() == kind) {
                return true;
            }
        }
        return false;
    }

    /** Bereich vom ersten bis zum letzten nicht-trivialen Token eines Knotens, {@code null} wenn leer. */
    private static int[] span(SyntaxNode n) {
        int start = -1;
        int end = -1;
        for (SyntaxToken t : n.tokens()) {
            if (t.kind().isTrivia() || t.text().isEmpty()) {
                continue;
            }
            if (start < 0) {
                start = t.offset();
            }
            end = t.endOffset();
        }
        return start < 0 ? null : new int[]{start, end};
    }
}
