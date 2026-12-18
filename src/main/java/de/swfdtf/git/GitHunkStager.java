package de.swfdtf.git;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Interaktives Hunk- und Zeilen-Staging des Git-Panels ({@code #1238}): einzelne Diff-Hunks oder markierte
 * Teilzeilen werden direkt in den Git-Index gestagt, aus ihm entfernt (Unstage) oder im Arbeitsbaum verworfen.
 *
 * <p>Ein {@link Hunk} gehört zu einem Bereich ({@link Area#UNSTAGED}: Index → Arbeitsbaum, {@link Area#STAGED}:
 * {@code HEAD} → Index) und merkt sich den Hash der Ausgangsfassung. Hat sich die Datei seit der Berechnung
 * geändert, lehnt jede Aktion mit {@link IOException} ab, statt falsche Zeilen zu verändern.</p>
 */
public final class GitHunkStager {

    /** Bereich, in dem ein Hunk berechnet wurde. */
    public enum Area {
        /** Änderungen zwischen Index und Arbeitsbaum. */
        UNSTAGED,
        /** Änderungen zwischen {@code HEAD} und Index. */
        STAGED
    }

    /** Art einer Hunk-Zeile. */
    public enum LineKind {
        /** Unveränderter Kontext. */
        CONTEXT,
        /** Zeile der linken Seite, die entfällt. */
        REMOVED,
        /** Zeile der rechten Seite, die hinzukommt. */
        ADDED
    }

    /**
     * Eine Zeile eines Hunks.
     *
     * @param kind    Zeilenart
     * @param text    Zeilentext ohne Zeilenende
     * @param ordinal fortlaufende Nummer unter den änderbaren Zeilen des Hunks (-1 bei Kontext)
     */
    public record HunkLine(LineKind kind, String text, int ordinal) {
    }

    /**
     * Ein Diff-Hunk samt der Edits, die er umfasst.
     *
     * @param path       Repository-relativer Pfad
     * @param area       Bereich
     * @param oldStart   1-basierter Start in der linken Fassung
     * @param oldCount   Zeilenzahl links
     * @param newStart   1-basierter Start in der rechten Fassung
     * @param newCount   Zeilenzahl rechts
     * @param lines      Kontext- und Änderungszeilen
     * @param edits      Edits (linke → rechte Fassung) des Hunks
     * @param sourceHash Objekt-Hash der linken Fassung zur Erkennung veralteter Hunks
     * @param targetHash Objekt-Hash der rechten Fassung zur Erkennung veralteter Hunks
     */
    public record Hunk(String path, Area area, int oldStart, int oldCount, int newStart, int newCount,
                       List<HunkLine> lines, List<GitLineDiff.Edit> edits, String sourceHash, String targetHash) {

        /**
         * Kopiert die Listen unveränderlich.
         */
        public Hunk {
            lines = List.copyOf(lines);
            edits = List.copyOf(edits);
        }

        /**
         * Zählt die einzeln markierbaren Zeilen (entfernt und hinzugefügt).
         *
         * @return Anzahl änderbarer Zeilen
         */
        public int changeCount() {
            int n = 0;
            for (HunkLine l : lines) {
                if (l.kind() != LineKind.CONTEXT) {
                    n++;
                }
            }
            return n;
        }

        /**
         * Formatiert den Hunk als Unified-Diff-Block.
         *
         * @return Text ab {@code @@}
         */
        public String toUnified() {
            StringBuilder sb = new StringBuilder("@@ -").append(oldStart).append(',').append(oldCount)
                    .append(" +").append(newStart).append(',').append(newCount).append(" @@\n");
            for (HunkLine l : lines) {
                sb.append(l.kind() == LineKind.CONTEXT ? ' ' : l.kind() == LineKind.REMOVED ? '-' : '+')
                        .append(l.text()).append('\n');
            }
            return sb.toString();
        }
    }

    private final GitRepositoryService svc;

    /**
     * Erzeugt einen Stager für ein Repository.
     *
     * @param svc Pure-Java-Git-Kern
     */
    public GitHunkStager(GitRepositoryService svc) {
        this.svc = Objects.requireNonNull(svc, "svc");
    }

    /**
     * Berechnet die ungestagten Hunks (Index → Arbeitsbaum) einer Datei.
     *
     * @param path Repository-relativer Pfad
     * @return Hunks in Dateireihenfolge
     * @throws IOException bei Lesefehlern
     */
    public List<Hunk> unstagedHunks(String path) throws IOException {
        String p = GitBlobs.checkPath(path);
        return hunks(p, Area.UNSTAGED, indexBytes(p), GitBlobs.inWorkTree(svc, p).orElse(new byte[0]));
    }

    /**
     * Berechnet die gestagten Hunks ({@code HEAD} → Index) einer Datei.
     *
     * @param path Repository-relativer Pfad
     * @return Hunks in Dateireihenfolge
     * @throws IOException bei Lesefehlern
     */
    public List<Hunk> stagedHunks(String path) throws IOException {
        String p = GitBlobs.checkPath(path);
        return hunks(p, Area.STAGED, headBytes(p), indexBytes(p));
    }

    /**
     * Stagt einen ganzen ungestagten Hunk.
     *
     * @param hunk Hunk aus {@link #unstagedHunks(String)}
     * @throws IOException bei Fehlern oder veraltetem Hunk
     */
    public void stageHunk(Hunk hunk) throws IOException {
        stageLines(hunk, null);
    }

    /**
     * Stagt nur markierte Zeilen eines ungestagten Hunks.
     *
     * @param hunk      Hunk aus {@link #unstagedHunks(String)}
     * @param selection Ordinalzahlen ({@link HunkLine#ordinal()}) der zu stagenden Zeilen; {@code null} = alle
     * @throws IOException bei Fehlern oder veraltetem Hunk
     */
    public void stageLines(Hunk hunk, Set<Integer> selection) throws IOException {
        requireArea(hunk, Area.UNSTAGED);
        byte[] from = indexBytes(hunk.path());
        byte[] to = GitBlobs.inWorkTree(svc, hunk.path()).orElse(new byte[0]);
        verify(hunk, from, to);
        byte[] result = apply(from, to, hunk.edits(), selection);
        writeIndex(hunk.path(), result);
    }

    /**
     * Nimmt einen ganzen gestagten Hunk aus dem Index zurück (Arbeitsbaum bleibt unverändert).
     *
     * @param hunk Hunk aus {@link #stagedHunks(String)}
     * @throws IOException bei Fehlern oder veraltetem Hunk
     */
    public void unstageHunk(Hunk hunk) throws IOException {
        unstageLines(hunk, null);
    }

    /**
     * Nimmt nur markierte Zeilen eines gestagten Hunks aus dem Index zurück.
     *
     * @param hunk      Hunk aus {@link #stagedHunks(String)}
     * @param selection Ordinalzahlen der zurückzunehmenden Zeilen; {@code null} = alle
     * @throws IOException bei Fehlern oder veraltetem Hunk
     */
    public void unstageLines(Hunk hunk, Set<Integer> selection) throws IOException {
        requireArea(hunk, Area.STAGED);
        byte[] head = headBytes(hunk.path());
        byte[] index = indexBytes(hunk.path());
        verify(hunk, head, index);
        byte[] result = apply(index, head, swap(hunk.edits()), swapSelection(hunk, selection));
        boolean existsInHead = headEntryExists(hunk.path());
        if (!existsInHead && result.length == 0) {
            removeFromIndex(hunk.path());
        } else {
            writeIndex(hunk.path(), result);
        }
    }

    /**
     * Verwirft einen ganzen ungestagten Hunk im Arbeitsbaum (Index bleibt unverändert).
     *
     * @param hunk Hunk aus {@link #unstagedHunks(String)}
     * @throws IOException bei Fehlern oder veraltetem Hunk
     */
    public void discardHunk(Hunk hunk) throws IOException {
        discardLines(hunk, null);
    }

    /**
     * Verwirft nur markierte Zeilen eines ungestagten Hunks im Arbeitsbaum.
     *
     * @param hunk      Hunk aus {@link #unstagedHunks(String)}
     * @param selection Ordinalzahlen der zu verwerfenden Zeilen; {@code null} = alle
     * @throws IOException bei Fehlern oder veraltetem Hunk
     */
    public void discardLines(Hunk hunk, Set<Integer> selection) throws IOException {
        requireArea(hunk, Area.UNSTAGED);
        byte[] index = indexBytes(hunk.path());
        byte[] work = GitBlobs.inWorkTree(svc, hunk.path()).orElse(new byte[0]);
        verify(hunk, index, work);
        byte[] result = apply(work, index, swap(hunk.edits()), swapSelection(hunk, selection));
        Path file = svc.workTree().resolve(hunk.path()).normalize();
        if (!file.startsWith(svc.workTree().normalize())) {
            throw new IllegalArgumentException("Pfad außerhalb des Arbeitsbaums: " + hunk.path());
        }
        Files.write(file, result);
    }

    // ------------------------------------------------------------------ interne Helfer

    private List<Hunk> hunks(String path, Area area, byte[] from, byte[] to) {
        List<String> a = GitLineDiff.splitLines(from);
        List<String> b = GitLineDiff.splitLines(to);
        List<GitLineDiff.Edit> edits = GitDiffViewer.diffEdits(a, b);
        String sourceHash = svc.hashObject(GitRepositoryService.ObjectType.BLOB, from);
        String targetHash = svc.hashObject(GitRepositoryService.ObjectType.BLOB, to);
        int context = GitDiffViewer.CONTEXT_LINES;
        List<Hunk> out = new ArrayList<>();
        int idx = 0;
        while (idx < edits.size()) {
            int last = idx;
            while (last + 1 < edits.size()
                    && edits.get(last + 1).aStart() - edits.get(last).aEnd() <= 2 * context) {
                last++;
            }
            GitLineDiff.Edit first = edits.get(idx);
            GitLineDiff.Edit end = edits.get(last);
            int aFrom = Math.max(0, first.aStart() - context);
            int bFrom = Math.max(0, first.bStart() - context);
            int aTo = Math.min(a.size(), end.aEnd() + context);
            int bTo = Math.min(b.size(), end.bEnd() + context);
            List<HunkLine> lines = new ArrayList<>();
            int ordinal = 0;
            int ai = aFrom;
            for (int e = idx; e <= last; e++) {
                GitLineDiff.Edit edit = edits.get(e);
                while (ai < edit.aStart()) {
                    lines.add(new HunkLine(LineKind.CONTEXT, text(a.get(ai++)), -1));
                }
                for (int k = edit.aStart(); k < edit.aEnd(); k++) {
                    lines.add(new HunkLine(LineKind.REMOVED, text(a.get(k)), ordinal++));
                }
                for (int k = edit.bStart(); k < edit.bEnd(); k++) {
                    lines.add(new HunkLine(LineKind.ADDED, text(b.get(k)), ordinal++));
                }
                ai = edit.aEnd();
            }
            while (ai < aTo) {
                lines.add(new HunkLine(LineKind.CONTEXT, text(a.get(ai++)), -1));
            }
            out.add(new Hunk(path, area, aFrom + 1, aTo - aFrom, bFrom + 1, bTo - bFrom, lines,
                    new ArrayList<>(edits.subList(idx, last + 1)), sourceHash, targetHash));
            idx = last + 1;
        }
        return out;
    }

    private static String text(String line) {
        String s = line.endsWith("\n") ? line.substring(0, line.length() - 1) : line;
        return new String(s.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
    }

    private void verify(Hunk hunk, byte[] from, byte[] to) throws IOException {
        if (!svc.hashObject(GitRepositoryService.ObjectType.BLOB, from).equals(hunk.sourceHash())
                || !svc.hashObject(GitRepositoryService.ObjectType.BLOB, to).equals(hunk.targetHash())) {
            throw new IOException("Hunk ist veraltet, Datei hat sich geändert: " + hunk.path());
        }
    }

    private static void requireArea(Hunk hunk, Area expected) {
        if (hunk.area() != expected) {
            throw new IllegalArgumentException("Hunk gehört zu " + hunk.area() + ", erwartet " + expected);
        }
    }

    /** Vertauscht die Richtung der Edits (links ↔ rechts). */
    private static List<GitLineDiff.Edit> swap(List<GitLineDiff.Edit> edits) {
        List<GitLineDiff.Edit> out = new ArrayList<>(edits.size());
        for (GitLineDiff.Edit e : edits) {
            out.add(new GitLineDiff.Edit(e.bStart(), e.bEnd(), e.aStart(), e.aEnd()));
        }
        return out;
    }

    /**
     * Rechnet eine Auswahl nach Ordinalzahlen der Original-Richtung in die vertauschte Richtung um: dort sind
     * pro Edit die Rollen von entfernten und hinzugefügten Zeilen vertauscht.
     */
    private static Set<Integer> swapSelection(Hunk hunk, Set<Integer> selection) {
        if (selection == null) {
            return null;
        }
        Set<Integer> out = new HashSet<>();
        int base = 0;
        for (GitLineDiff.Edit e : hunk.edits()) {
            int removed = e.aEnd() - e.aStart();
            int added = e.bEnd() - e.bStart();
            for (int k = 0; k < removed; k++) {
                if (selection.contains(base + k)) {
                    out.add(base + added + k);
                }
            }
            for (int k = 0; k < added; k++) {
                if (selection.contains(base + removed + k)) {
                    out.add(base + k);
                }
            }
            base += removed + added;
        }
        return out;
    }

    /**
     * Wendet die Edits des Hunks teilweise an: ausgewählte entfernte Zeilen entfallen, ausgewählte hinzugefügte
     * Zeilen werden eingefügt, alles andere bleibt wie in {@code from}.
     */
    private static byte[] apply(byte[] fromBytes, byte[] toBytes, List<GitLineDiff.Edit> edits,
                                Set<Integer> selection) {
        List<String> from = GitLineDiff.splitLines(fromBytes);
        List<String> to = GitLineDiff.splitLines(toBytes);
        List<String> out = new ArrayList<>();
        int pos = 0;
        int ordinal = 0;
        for (GitLineDiff.Edit e : edits) {
            while (pos < e.aStart()) {
                out.add(from.get(pos++));
            }
            for (int k = e.aStart(); k < e.aEnd(); k++) {
                if (selection != null && !selection.contains(ordinal)) {
                    out.add(from.get(k));
                }
                ordinal++;
            }
            for (int k = e.bStart(); k < e.bEnd(); k++) {
                if (selection == null || selection.contains(ordinal)) {
                    out.add(to.get(k));
                }
                ordinal++;
            }
            pos = e.aEnd();
        }
        while (pos < from.size()) {
            out.add(from.get(pos++));
        }
        return GitLineDiff.join(out);
    }

    private byte[] indexBytes(String path) throws IOException {
        return GitBlobs.inIndex(svc, path).orElse(new byte[0]);
    }

    private byte[] headBytes(String path) throws IOException {
        return GitBlobs.atRevision(svc, "HEAD", path).orElse(new byte[0]);
    }

    private boolean headEntryExists(String path) throws IOException {
        return GitBlobs.atRevision(svc, "HEAD", path).isPresent();
    }

    private void writeIndex(String path, byte[] content) throws IOException {
        String id = svc.writeObject(GitRepositoryService.ObjectType.BLOB, content);
        List<GitRepositoryService.IndexEntry> entries = new ArrayList<>();
        Optional<GitRepositoryService.IndexEntry> old = Optional.empty();
        for (GitRepositoryService.IndexEntry e : svc.readIndex()) {
            if (e.path().equals(path) && e.stage() == 0) {
                old = Optional.of(e);
            } else {
                entries.add(e);
            }
        }
        int mode = old.map(GitRepositoryService.IndexEntry::mode).orElseGet(() -> {
            Path file = svc.workTree().resolve(path);
            return Files.isExecutable(file) ? GitRepositoryService.MODE_EXECUTABLE : GitRepositoryService.MODE_FILE;
        });
        // Stat-Felder bewusst 0: git vergleicht dann immer den Inhalt (kein Racy-Git-Fehlurteil).
        entries.add(new GitRepositoryService.IndexEntry(path, mode, id, 0, 0, 0, 0, 0, 0, 0, 0, 0, content.length));
        svc.writeIndex(entries);
    }

    private void removeFromIndex(String path) throws IOException {
        List<GitRepositoryService.IndexEntry> entries = new ArrayList<>();
        for (GitRepositoryService.IndexEntry e : svc.readIndex()) {
            if (!(e.path().equals(path) && e.stage() == 0)) {
                entries.add(e);
            }
        }
        svc.writeIndex(entries);
    }
}
