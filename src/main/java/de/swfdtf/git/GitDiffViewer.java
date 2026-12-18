package de.swfdtf.git;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Side-by-Side- und Unified-Diff-Viewer ({@code #1237}) für Arbeitsbaum, Index und beliebige Commits mit
 * Intra-Line-Wort-Highlighting, einklappbaren unveränderten Kontextblöcken und Syntax-Highlighting
 * ({@link GitSyntaxHighlighter}).
 *
 * <p>Der Zeilenvergleich nutzt den Myers-Diff aus {@link GitLineDiff}, nachdem gemeinsamer Anfang und gemeinsames
 * Ende abgeschnitten wurden. {@link #compareAsync(Executor, Source, Source, String)} rechnet vollständig auf dem
 * übergebenen Executor, damit der UI-Thread nicht blockiert; das Syntax-Highlighting entsteht erst beim ersten
 * Zugriff auf {@link DiffModel#oldTokens()} bzw. {@link DiffModel#newTokens()}.</p>
 */
public final class GitDiffViewer {

    /** Anzahl unveränderter Zeilen, die um Änderungen herum sichtbar bleiben. */
    public static final int CONTEXT_LINES = 3;

    private static final int MIN_COLLAPSE = 2;
    private static final int MAX_WORD_DIFF_CHARS = 4000;
    private static final Pattern WORD = Pattern.compile("\\w+|\\s+|[^\\w\\s]");

    /** Art einer vergleichbaren Quelle. */
    public enum SourceKind {
        /** Datei im Arbeitsbaum. */
        WORK_TREE,
        /** Stufe-0-Fassung im Index. */
        INDEX,
        /** Datei in einem Commit. */
        REVISION
    }

    /**
     * Eine Vergleichsseite.
     *
     * @param kind Quellenart
     * @param rev  Revision (nur bei {@link SourceKind#REVISION})
     */
    public record Source(SourceKind kind, String rev) {

        /**
         * Arbeitsbaum als Quelle.
         *
         * @return Quelle
         */
        public static Source workTree() {
            return new Source(SourceKind.WORK_TREE, null);
        }

        /**
         * Index als Quelle.
         *
         * @return Quelle
         */
        public static Source index() {
            return new Source(SourceKind.INDEX, null);
        }

        /**
         * Commit (oder Branch/Tag) als Quelle.
         *
         * @param rev Revision
         * @return Quelle
         */
        public static Source revision(String rev) {
            return new Source(SourceKind.REVISION, Objects.requireNonNull(rev, "rev"));
        }
    }

    /** Zeilenstatus einer Side-by-Side-Zeile. */
    public enum RowKind {
        /** Links und rechts identisch. */
        UNCHANGED,
        /** Links und rechts unterschiedlich (Wort-Highlighting). */
        CHANGED,
        /** Nur links vorhanden. */
        REMOVED,
        /** Nur rechts vorhanden. */
        ADDED
    }

    /**
     * Zeichenbereich {@code [start, end)} eines Anzeigetexts.
     *
     * @param start erstes Zeichen
     * @param end   exklusives Ende
     */
    public record Range(int start, int end) {
    }

    /**
     * Eine Side-by-Side-Zeile; fehlende Seiten haben Nummer 0 und leeren Text.
     *
     * @param kind       Zeilenstatus
     * @param oldNo      1-basierte Zeilennummer links (0 = keine)
     * @param newNo      1-basierte Zeilennummer rechts (0 = keine)
     * @param oldText    Text links ohne Zeilenende
     * @param newText    Text rechts ohne Zeilenende
     * @param oldChanges geänderte Wortbereiche links
     * @param newChanges geänderte Wortbereiche rechts
     */
    public record DiffRow(RowKind kind, int oldNo, int newNo, String oldText, String newText,
                          List<Range> oldChanges, List<Range> newChanges) {
    }

    /** Art eines Eintrags der sichtbaren Liste. */
    public enum ItemKind {
        /** Normale Diff-Zeile. */
        ROW,
        /** Eingeklappter Kontextblock. */
        COLLAPSED
    }

    /**
     * Eintrag der sichtbaren Side-by-Side-Liste.
     *
     * @param kind       Zeile oder eingeklappter Block
     * @param row        Zeile (nur bei {@link ItemKind#ROW})
     * @param blockIndex Index des Kontextblocks (nur bei {@link ItemKind#COLLAPSED})
     * @param hidden     Anzahl verborgener Zeilen (nur bei {@link ItemKind#COLLAPSED})
     */
    public record Item(ItemKind kind, DiffRow row, int blockIndex, int hidden) {
    }

    /** Art einer Unified-Zeile. */
    public enum UnifiedKind {
        /** Unveränderte Kontextzeile. */
        CONTEXT,
        /** Entfernte Zeile ({@code -}). */
        REMOVED,
        /** Hinzugefügte Zeile ({@code +}). */
        ADDED,
        /** Eingeklappter Kontextblock. */
        COLLAPSED
    }

    /**
     * Zeile der Unified-Ansicht.
     *
     * @param kind    Zeilenart
     * @param oldNo   Nummer in der alten Fassung (0 = keine)
     * @param newNo   Nummer in der neuen Fassung (0 = keine)
     * @param text    Text ohne Zeilenende (bei {@link UnifiedKind#COLLAPSED} leer)
     * @param changes geänderte Wortbereiche
     * @param hidden  verborgene Zeilen (nur bei {@link UnifiedKind#COLLAPSED})
     */
    public record UnifiedLine(UnifiedKind kind, int oldNo, int newNo, String text, List<Range> changes, int hidden) {
    }

    /** Ergebnis eines Vergleichs mit Zeilen, einklappbaren Kontextblöcken und Syntax-Highlighting. */
    public static final class DiffModel {

        private final List<DiffRow> rows;
        private final List<int[]> blocks;
        private final boolean[] expanded;
        private final GitSyntaxHighlighter.Language language;
        private final List<String> oldDisplay;
        private final List<String> newDisplay;
        private List<List<GitSyntaxHighlighter.Token>> oldTokens;
        private List<List<GitSyntaxHighlighter.Token>> newTokens;

        private DiffModel(List<DiffRow> rows, GitSyntaxHighlighter.Language language, List<String> oldDisplay,
                           List<String> newDisplay) {
            this.rows = rows;
            this.language = language;
            this.oldDisplay = oldDisplay;
            this.newDisplay = newDisplay;
            this.blocks = computeBlocks(rows);
            this.expanded = new boolean[blocks.size()];
        }

        /**
         * Liefert alle Zeilen (ungefaltet).
         *
         * @return Side-by-Side-Zeilen
         */
        public List<DiffRow> rows() {
            return rows;
        }

        /**
         * Zählt die geänderten Zeilen (alles außer {@link RowKind#UNCHANGED}).
         *
         * @return Anzahl
         */
        public int changedRows() {
            int n = 0;
            for (DiffRow r : rows) {
                if (r.kind() != RowKind.UNCHANGED) {
                    n++;
                }
            }
            return n;
        }

        /**
         * Anzahl der einklappbaren Kontextblöcke.
         *
         * @return Blockanzahl
         */
        public int collapsibleBlocks() {
            return blocks.size();
        }

        /**
         * Liefert, ob ein Kontextblock aufgeklappt ist.
         *
         * @param blockIndex Blockindex
         * @return {@code true}, wenn aufgeklappt
         */
        public boolean isExpanded(int blockIndex) {
            return expanded[blockIndex];
        }

        /**
         * Klappt einen Kontextblock auf oder zu.
         *
         * @param blockIndex Blockindex
         */
        public void toggle(int blockIndex) {
            expanded[blockIndex] = !expanded[blockIndex];
        }

        /**
         * Klappt alle Kontextblöcke auf oder zu.
         *
         * @param open {@code true} = aufklappen
         */
        public void setAllExpanded(boolean open) {
            java.util.Arrays.fill(expanded, open);
        }

        /**
         * Liefert die aktuell sichtbare Side-by-Side-Liste mit Platzhaltern für eingeklappte Blöcke.
         *
         * @return sichtbare Einträge
         */
        public List<Item> visibleItems() {
            List<Item> out = new ArrayList<>();
            int b = 0;
            int i = 0;
            while (i < rows.size()) {
                if (b < blocks.size() && blocks.get(b)[0] == i) {
                    int[] block = blocks.get(b);
                    if (expanded[b]) {
                        for (int r = block[0]; r < block[1]; r++) {
                            out.add(new Item(ItemKind.ROW, rows.get(r), -1, 0));
                        }
                    } else {
                        out.add(new Item(ItemKind.COLLAPSED, null, b, block[1] - block[0]));
                    }
                    i = block[1];
                    b++;
                } else {
                    out.add(new Item(ItemKind.ROW, rows.get(i), -1, 0));
                    i++;
                }
            }
            return out;
        }

        /**
         * Liefert die Unified-Ansicht: je Änderungsgruppe zuerst alle entfernten, dann alle hinzugefügten Zeilen;
         * eingeklappte Kontextblöcke erscheinen als Platzhalter.
         *
         * @return Unified-Zeilen
         */
        public List<UnifiedLine> unifiedLines() {
            List<UnifiedLine> out = new ArrayList<>();
            List<DiffRow> group = new ArrayList<>();
            for (Item item : visibleItems()) {
                if (item.kind() == ItemKind.ROW && item.row().kind() != RowKind.UNCHANGED) {
                    group.add(item.row());
                    continue;
                }
                flushGroup(out, group);
                if (item.kind() == ItemKind.COLLAPSED) {
                    out.add(new UnifiedLine(UnifiedKind.COLLAPSED, 0, 0, "", List.of(), item.hidden()));
                } else {
                    DiffRow r = item.row();
                    out.add(new UnifiedLine(UnifiedKind.CONTEXT, r.oldNo(), r.newNo(), r.oldText(), List.of(), 0));
                }
            }
            flushGroup(out, group);
            return out;
        }

        private static void flushGroup(List<UnifiedLine> out, List<DiffRow> group) {
            for (DiffRow r : group) {
                if (r.oldNo() > 0) {
                    out.add(new UnifiedLine(UnifiedKind.REMOVED, r.oldNo(), 0, r.oldText(), r.oldChanges(), 0));
                }
            }
            for (DiffRow r : group) {
                if (r.newNo() > 0) {
                    out.add(new UnifiedLine(UnifiedKind.ADDED, 0, r.newNo(), r.newText(), r.newChanges(), 0));
                }
            }
            group.clear();
        }

        /**
         * Syntax-Token der alten Fassung je Zeile (lazy berechnet, Index = Zeilennummer - 1).
         *
         * @return Token je Zeile
         */
        public synchronized List<List<GitSyntaxHighlighter.Token>> oldTokens() {
            if (oldTokens == null) {
                oldTokens = GitSyntaxHighlighter.highlight(oldDisplay, language);
            }
            return oldTokens;
        }

        /**
         * Syntax-Token der neuen Fassung je Zeile (lazy berechnet, Index = Zeilennummer - 1).
         *
         * @return Token je Zeile
         */
        public synchronized List<List<GitSyntaxHighlighter.Token>> newTokens() {
            if (newTokens == null) {
                newTokens = GitSyntaxHighlighter.highlight(newDisplay, language);
            }
            return newTokens;
        }

        private static List<int[]> computeBlocks(List<DiffRow> rows) {
            List<int[]> blocks = new ArrayList<>();
            int n = rows.size();
            int i = 0;
            while (i < n) {
                if (rows.get(i).kind() != RowKind.UNCHANGED) {
                    i++;
                    continue;
                }
                int start = i;
                while (i < n && rows.get(i).kind() == RowKind.UNCHANGED) {
                    i++;
                }
                int from = start == 0 ? 0 : start + CONTEXT_LINES;
                int to = i == n ? n : i - CONTEXT_LINES;
                if (to - from >= MIN_COLLAPSE) {
                    blocks.add(new int[] {from, to});
                }
            }
            return blocks;
        }
    }

    private final GitRepositoryService svc;

    /**
     * Erzeugt einen Viewer für ein Repository.
     *
     * @param svc Pure-Java-Git-Kern
     */
    public GitDiffViewer(GitRepositoryService svc) {
        this.svc = Objects.requireNonNull(svc, "svc");
    }

    /**
     * Vergleicht zwei Quellen einer Datei (blockiert den aufrufenden Thread, siehe
     * {@link #compareAsync(Executor, Source, Source, String)}).
     *
     * @param oldSource linke Seite
     * @param newSource rechte Seite
     * @param path      Repository-relativer Pfad
     * @return Diff-Modell
     * @throws IOException              bei Lesefehlern
     * @throws IllegalArgumentException bei unsicherem Pfad oder Binärdatei
     */
    public DiffModel compare(Source oldSource, Source newSource, String path) throws IOException {
        String p = GitBlobs.checkPath(path);
        byte[] a = read(oldSource, p);
        byte[] b = read(newSource, p);
        if (isBinary(a) || isBinary(b)) {
            throw new IllegalArgumentException("Binärdatei: " + p);
        }
        return compareLines(GitLineDiff.splitLines(a), GitLineDiff.splitLines(b),
                GitSyntaxHighlighter.Language.forPath(p));
    }

    /**
     * Wie {@link #compare(Source, Source, String)}, rechnet aber vollständig auf {@code executor}; der Aufruf
     * kehrt sofort zurück.
     *
     * @param executor  Hintergrund-Executor (nicht der UI-Thread)
     * @param oldSource linke Seite
     * @param newSource rechte Seite
     * @param path      Repository-relativer Pfad
     * @return Future mit dem Diff-Modell
     */
    public CompletableFuture<DiffModel> compareAsync(Executor executor, Source oldSource, Source newSource,
                                                      String path) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return compare(oldSource, newSource, path);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }, executor);
    }

    /**
     * Vergleicht zwei Zeilenlisten (aus {@link GitLineDiff#splitLines(byte[])}).
     *
     * @param oldLines alte Zeilen
     * @param newLines neue Zeilen
     * @param language Sprache für das Syntax-Highlighting
     * @return Diff-Modell
     */
    public static DiffModel compareLines(List<String> oldLines, List<String> newLines,
                                         GitSyntaxHighlighter.Language language) {
        List<GitLineDiff.Edit> edits = diffEdits(oldLines, newLines);
        List<String> oldDisplay = display(oldLines);
        List<String> newDisplay = display(newLines);
        List<DiffRow> rows = new ArrayList<>(Math.max(oldLines.size(), newLines.size()) + 16);
        int i = 0;
        int j = 0;
        for (GitLineDiff.Edit e : edits) {
            while (i < e.aStart()) {
                rows.add(new DiffRow(RowKind.UNCHANGED, i + 1, j + 1, oldDisplay.get(i), newDisplay.get(j),
                        List.of(), List.of()));
                i++;
                j++;
            }
            int removed = e.aEnd() - e.aStart();
            int added = e.bEnd() - e.bStart();
            int paired = Math.min(removed, added);
            for (int k = 0; k < paired; k++) {
                int ai = e.aStart() + k;
                int bj = e.bStart() + k;
                List<List<Range>> words = wordRanges(oldDisplay.get(ai), newDisplay.get(bj));
                rows.add(new DiffRow(RowKind.CHANGED, ai + 1, bj + 1, oldDisplay.get(ai), newDisplay.get(bj),
                        words.get(0), words.get(1)));
            }
            for (int k = paired; k < removed; k++) {
                int ai = e.aStart() + k;
                rows.add(new DiffRow(RowKind.REMOVED, ai + 1, 0, oldDisplay.get(ai), "",
                        List.of(new Range(0, oldDisplay.get(ai).length())), List.of()));
            }
            for (int k = paired; k < added; k++) {
                int bj = e.bStart() + k;
                rows.add(new DiffRow(RowKind.ADDED, 0, bj + 1, "", newDisplay.get(bj),
                        List.of(), List.of(new Range(0, newDisplay.get(bj).length()))));
            }
            i = e.aEnd();
            j = e.bEnd();
        }
        while (i < oldLines.size()) {
            rows.add(new DiffRow(RowKind.UNCHANGED, i + 1, j + 1, oldDisplay.get(i), newDisplay.get(j),
                    List.of(), List.of()));
            i++;
            j++;
        }
        return new DiffModel(rows, language, oldDisplay, newDisplay);
    }

    /**
     * Berechnet das Edit-Skript: gemeinsamer Anfang und gemeinsames Ende werden abgeschnitten, bei völlig
     * verschiedenen Mittelteilen entsteht ein einzelner Ersetzungsbereich, sonst rechnet Myers.
     *
     * @param a alte Zeilen
     * @param b neue Zeilen
     * @return Änderungsbereiche in aufsteigender Reihenfolge
     */
    static List<GitLineDiff.Edit> diffEdits(List<String> a, List<String> b) {
        int prefix = 0;
        int max = Math.min(a.size(), b.size());
        while (prefix < max && a.get(prefix).equals(b.get(prefix))) {
            prefix++;
        }
        int suffix = 0;
        while (suffix < max - prefix && a.get(a.size() - 1 - suffix).equals(b.get(b.size() - 1 - suffix))) {
            suffix++;
        }
        List<String> ma = a.subList(prefix, a.size() - suffix);
        List<String> mb = b.subList(prefix, b.size() - suffix);
        if (ma.isEmpty() && mb.isEmpty()) {
            return List.of();
        }
        if (ma.isEmpty() || mb.isEmpty() || disjoint(ma, mb)) {
            return List.of(new GitLineDiff.Edit(prefix, prefix + ma.size(), prefix, prefix + mb.size()));
        }
        List<GitLineDiff.Edit> out = new ArrayList<>();
        for (GitLineDiff.Edit e : GitLineDiff.diff(ma, mb)) {
            out.add(new GitLineDiff.Edit(e.aStart() + prefix, e.aEnd() + prefix, e.bStart() + prefix,
                    e.bEnd() + prefix));
        }
        return out;
    }

    private static boolean disjoint(List<String> a, List<String> b) {
        Set<String> seen = new HashSet<>(a);
        for (String s : b) {
            if (seen.contains(s)) {
                return false;
            }
        }
        return true;
    }

    private static List<List<Range>> wordRanges(String a, String b) {
        if (a.length() > MAX_WORD_DIFF_CHARS || b.length() > MAX_WORD_DIFF_CHARS) {
            return List.of(List.of(new Range(0, a.length())), List.of(new Range(0, b.length())));
        }
        List<String> ta = tokens(a);
        List<String> tb = tokens(b);
        List<Range> ra = new ArrayList<>();
        List<Range> rb = new ArrayList<>();
        int[] offA = offsets(ta);
        int[] offB = offsets(tb);
        for (GitLineDiff.Edit e : GitLineDiff.diff(ta, tb)) {
            addRange(ra, offA[e.aStart()], offA[e.aEnd()]);
            addRange(rb, offB[e.bStart()], offB[e.bEnd()]);
        }
        return List.of(ra, rb);
    }

    private static void addRange(List<Range> out, int start, int end) {
        if (end <= start) {
            return;
        }
        if (!out.isEmpty() && out.get(out.size() - 1).end() == start) {
            Range last = out.remove(out.size() - 1);
            out.add(new Range(last.start(), end));
        } else {
            out.add(new Range(start, end));
        }
    }

    private static List<String> tokens(String s) {
        List<String> out = new ArrayList<>();
        Matcher m = WORD.matcher(s);
        while (m.find()) {
            out.add(m.group());
        }
        return out;
    }

    private static int[] offsets(List<String> tokens) {
        int[] off = new int[tokens.size() + 1];
        for (int i = 0; i < tokens.size(); i++) {
            off[i + 1] = off[i] + tokens.get(i).length();
        }
        return off;
    }

    private static List<String> display(List<String> lines) {
        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            int end = line.length();
            if (end > 0 && line.charAt(end - 1) == '\n') {
                end--;
            }
            if (end > 0 && line.charAt(end - 1) == '\r') {
                end--;
            }
            String s = end == line.length() ? line : line.substring(0, end);
            out.add(isAscii(s) ? s : new String(s.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8));
        }
        return out;
    }

    private static boolean isAscii(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) >= 0x80) {
                return false;
            }
        }
        return true;
    }

    private static boolean isBinary(byte[] data) {
        int limit = Math.min(data.length, 8000);
        for (int i = 0; i < limit; i++) {
            if (data[i] == 0) {
                return true;
            }
        }
        return false;
    }

    private byte[] read(Source source, String path) throws IOException {
        Optional<byte[]> data = switch (source.kind()) {
            case WORK_TREE -> GitBlobs.inWorkTree(svc, path);
            case INDEX -> GitBlobs.inIndex(svc, path);
            case REVISION -> GitBlobs.atRevision(svc, source.rev(), path);
        };
        return data.orElse(new byte[0]);
    }
}
