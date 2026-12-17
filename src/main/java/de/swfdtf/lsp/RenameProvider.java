package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Workspace-weites Umbenennen ({@code #5234}): {@code prepareRename} und {@code rename} für Variablen,
 * Funktionen, Labels und Charaktere mit Konfliktprüfung. Heißt eine Datei wie das umbenannte Symbol, wird sie
 * mit umbenannt und {@code include}-Zeilen werden angepasst. Namen in {@code @->{ … }<<}-Java-Blöcken bleiben
 * unberührt.
 */
public final class RenameProvider {

    /**
     * Umbenennbarer Bereich.
     *
     * @param name   aktueller Name
     * @param offset Offset
     * @param length Länge
     */
    public record Target(String name, int offset, int length) {
    }

    /** Abgelehnte Umbenennung (Konflikt, ungültiger Name, kein Symbol). */
    public static final class RenameRejectedException extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ablehnung.
         *
         * @param message Begründung
         */
        public RenameRejectedException(String message) {
            super(message);
        }
    }

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_]\\w*");

    private final AnalysisDatabase db;
    private final boolean fileRenames;

    /**
     * Erzeugt den Provider.
     *
     * @param db Analyse-Datenbank mit allen Workspace-Dateien
     */
    public RenameProvider(AnalysisDatabase db) {
        this(db, true);
    }

    /**
     * Erzeugt den Provider.
     *
     * @param db          Analyse-Datenbank
     * @param fileRenames {@code false}, wenn der Client keine Dateiumbenennungen ausführen kann
     */
    public RenameProvider(AnalysisDatabase db, boolean fileRenames) {
        this.db = db;
        this.fileRenames = fileRenames;
    }

    /**
     * {@code textDocument/prepareRename}.
     *
     * @param file   Datei
     * @param offset Cursor-Offset
     * @return Bereich oder leer, wenn dort kein umbenennbares Symbol steht
     */
    public Optional<Target> prepareRename(String file, int offset) {
        VJavaReferences.Occurrence at = occurrenceAt(file, offset);
        if (at == null || !isDeclared(file, at, scanAll())) {
            return Optional.empty();
        }
        return Optional.of(new Target(at.name(), at.offset(), at.name().length()));
    }

    /**
     * {@code textDocument/rename} ohne zusätzliche Dokumente.
     *
     * @param file    Datei
     * @param offset  Cursor-Offset
     * @param newName neuer Name
     * @return Änderungen
     */
    public LspWorkspaceEdit rename(String file, int offset, String newName) {
        return rename(file, offset, newName, Map.of());
    }

    /**
     * {@code textDocument/rename}.
     *
     * @param file         Datei
     * @param offset       Cursor-Offset
     * @param newName      neuer Name
     * @param projectFiles {@code project.vjava.json}-Dateien (URI → Text), deren {@code entryLabel} mitzieht
     * @return Änderungen
     * @throws RenameRejectedException bei Konflikt, ungültigem Namen oder fehlendem Symbol
     */
    public LspWorkspaceEdit rename(String file, int offset, String newName, Map<String, String> projectFiles) {
        VJavaReferences.Occurrence at = occurrenceAt(file, offset);
        Map<String, List<VJavaReferences.Occurrence>> all = scanAll();
        if (at == null || !isDeclared(file, at, all)) {
            throw new RenameRejectedException("An dieser Position steht kein umbenennbares Symbol");
        }
        if (newName == null || !IDENTIFIER.matcher(newName).matches() || isKeyword(newName)) {
            throw new RenameRejectedException("Ungültiger Name: " + newName);
        }
        String old = at.name();
        if (old.equals(newName)) {
            return new LspWorkspaceEdit(Map.of(), Map.of());
        }
        checkConflict(file, at, newName, all);

        Map<String, List<LspWorkspaceEdit.TextEdit>> changes = new LinkedHashMap<>();
        for (Map.Entry<String, List<VJavaReferences.Occurrence>> e : all.entrySet()) {
            if (at.scope() >= 0 && !e.getKey().equals(file)) {
                continue;
            }
            for (VJavaReferences.Occurrence o : e.getValue()) {
                if (o.namespace() == at.namespace() && o.name().equals(old) && o.scope() == at.scope()
                        && o.role() != VJavaReferences.Role.NAMED_ARGUMENT) {
                    add(changes, e.getKey(), o.offset(), old.length(), newName);
                }
            }
        }
        if (at.scope() >= 0) {
            renameNamedArguments(file, at, newName, all, changes);
        }
        Map<String, String> renames = new LinkedHashMap<>();
        if (at.scope() < 0 && fileRenames) {
            renameFiles(old, newName, changes, renames);
        }
        if (at.namespace() == VJavaReferences.Namespace.LABEL) {
            Pattern entry = Pattern.compile("\"entryLabel\"\\s*:\\s*\"(" + Pattern.quote(old) + ")\"");
            for (Map.Entry<String, String> p : projectFiles.entrySet()) {
                Matcher m = entry.matcher(p.getValue());
                if (m.find()) {
                    add(changes, p.getKey(), m.start(1), old.length(), newName);
                }
            }
        }
        return new LspWorkspaceEdit(changes, renames);
    }

    private static void add(Map<String, List<LspWorkspaceEdit.TextEdit>> changes, String file, int offset, int length,
                            String text) {
        changes.computeIfAbsent(file, k -> new ArrayList<>())
                .add(new LspWorkspaceEdit.TextEdit(offset, length, text));
    }

    private void renameNamedArguments(String file, VJavaReferences.Occurrence at, String newName,
                                      Map<String, List<VJavaReferences.Occurrence>> all,
                                      Map<String, List<LspWorkspaceEdit.TextEdit>> changes) {
        String owner = null;
        for (SyntaxNode n : db.parse(file).syntax().root().descendants()) {
            if (n.offset() == at.scope() && (n.kind() == VJavaSyntaxKind.FN_DECL
                    || n.kind() == VJavaSyntaxKind.LABEL_DECL)) {
                for (SyntaxNode c : n.childNodes()) {
                    if (c.kind() == VJavaSyntaxKind.NAME) {
                        owner = c.text().strip();
                    }
                }
            }
        }
        for (Map.Entry<String, List<VJavaReferences.Occurrence>> e : all.entrySet()) {
            for (VJavaReferences.Occurrence o : e.getValue()) {
                if (o.role() == VJavaReferences.Role.NAMED_ARGUMENT && o.name().equals(at.name())
                        && owner != null && owner.equals(o.callee())) {
                    add(changes, e.getKey(), o.offset(), o.name().length(), newName);
                }
            }
        }
    }

    private void renameFiles(String old, String newName, Map<String, List<LspWorkspaceEdit.TextEdit>> changes,
                             Map<String, String> renames) {
        String suffix = old + ".vjava";
        for (String f : db.files()) {
            if (f.equals(suffix) || f.endsWith("/" + suffix)) {
                String target = f.substring(0, f.length() - suffix.length()) + newName + ".vjava";
                if (db.fileText(target) != null) {
                    throw new RenameRejectedException("Zieldatei existiert bereits: " + target);
                }
                renames.put(f, target);
            }
        }
        if (renames.isEmpty()) {
            return;
        }
        Pattern include = Pattern.compile("(?m)^\\s*include\\s+\"(?:[^\"\\n]*/)?(" + Pattern.quote(old)
                + ")\\.vjava\"");
        for (String f : db.files()) {
            Matcher m = include.matcher(db.fileText(f));
            while (m.find()) {
                add(changes, f, m.start(1), old.length(), newName);
            }
        }
    }

    private void checkConflict(String file, VJavaReferences.Occurrence at, String newName,
                               Map<String, List<VJavaReferences.Occurrence>> all) {
        for (Map.Entry<String, List<VJavaReferences.Occurrence>> e : all.entrySet()) {
            for (VJavaReferences.Occurrence o : e.getValue()) {
                if (o.namespace() != at.namespace() || !o.name().equals(newName)) {
                    continue;
                }
                boolean declares = o.role() == VJavaReferences.Role.DEFINITION
                        || o.role() == VJavaReferences.Role.ASSIGNMENT;
                boolean clash = at.scope() < 0 ? declares
                        : e.getKey().equals(file) && (o.scope() == at.scope() || declares && o.scope() < 0);
                if (clash) {
                    throw new RenameRejectedException("Name '" + newName + "' existiert bereits in " + e.getKey());
                }
            }
        }
    }

    private static boolean isKeyword(String name) {
        for (VJavaSyntaxKind k : VJavaSyntaxKind.values()) {
            if (k.name().endsWith("_KW") && k.name().equalsIgnoreCase(name + "_KW")) {
                return true;
            }
        }
        return false;
    }

    private boolean isDeclared(String file, VJavaReferences.Occurrence at,
                               Map<String, List<VJavaReferences.Occurrence>> all) {
        if (at.scope() >= 0) {
            return true;
        }
        for (List<VJavaReferences.Occurrence> list : all.values()) {
            for (VJavaReferences.Occurrence o : list) {
                if (o.namespace() == at.namespace() && o.name().equals(at.name()) && o.scope() < 0
                        && (o.role() == VJavaReferences.Role.DEFINITION
                        || o.role() == VJavaReferences.Role.ASSIGNMENT)) {
                    return true;
                }
            }
        }
        return false;
    }

    private VJavaReferences.Occurrence occurrenceAt(String file, int offset) {
        if (db.fileText(file) == null) {
            return null;
        }
        for (VJavaReferences.Occurrence o : VJavaReferences.scan(db.parse(file).syntax())) {
            if (offset >= o.offset() && offset <= o.end() && o.role() != VJavaReferences.Role.NAMED_ARGUMENT) {
                return o;
            }
        }
        return null;
    }

    private Map<String, List<VJavaReferences.Occurrence>> scanAll() {
        Map<String, List<VJavaReferences.Occurrence>> all = new LinkedHashMap<>();
        for (String f : db.files()) {
            all.put(f, VJavaReferences.scan(db.parse(f).syntax()));
        }
        return all;
    }
}
