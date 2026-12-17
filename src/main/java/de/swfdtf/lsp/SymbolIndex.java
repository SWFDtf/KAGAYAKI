package de.swfdtf.lsp;

import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.VJavaSyntaxKind;
import de.swfdtf.parser.VJavaSyntaxTree;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Dokument- und Workspace-Symbole ({@code #5235}): hierarchische Dokumentsymbole aus dem CST und ein
 * persistierbarer Trigram-Index mit unscharfer Suche (Teilzeichenkette, Trigram-Überlappung, Teilfolge).
 */
public final class SymbolIndex {

    /**
     * Hierarchisches Dokumentsymbol (Offsets).
     *
     * @param name      Name
     * @param kind      Art ({@code label}, {@code function}, {@code record}, {@code enum}, {@code variant},
     *                  {@code field}, {@code variable}, {@code define}, {@code module}, {@code menu})
     * @param start     Beginn der Deklaration
     * @param end       Ende der Deklaration
     * @param nameStart Beginn des Namens
     * @param nameEnd   Ende des Namens
     * @param children  untergeordnete Symbole
     */
    public record DocSymbol(String name, String kind, int start, int end, int nameStart, int nameEnd,
                            List<DocSymbol> children) {
    }

    /**
     * Eintrag des Workspace-Index.
     *
     * @param name      Name
     * @param kind      Art
     * @param container übergeordnetes Symbol oder leer
     * @param file      Datei
     * @param offset    Offset des Namens
     */
    public record WorkspaceSymbol(String name, String kind, String container, String file, int offset) {
    }

    private static final int MAGIC = 0x564A5349;

    private static final class Postings {
        private int[] ids = new int[4];
        private int size;

        void add(int id) {
            if (size > 0 && ids[size - 1] == id) {
                return;
            }
            if (size == ids.length) {
                ids = Arrays.copyOf(ids, size * 2);
            }
            ids[size++] = id;
        }
    }

    private record Scored(int score, WorkspaceSymbol symbol) {
    }

    private static final Comparator<Scored> BEST_FIRST = Comparator.<Scored>comparingInt(s -> -s.score())
            .thenComparingInt(s -> s.symbol().name().length())
            .thenComparing(s -> s.symbol().name())
            .thenComparing(s -> s.symbol().file())
            .thenComparingInt(s -> s.symbol().offset());

    private final Map<String, List<WorkspaceSymbol>> byFile = new LinkedHashMap<>();
    private final Map<String, String> hashes = new HashMap<>();
    private final Map<Long, Postings> trigrams = new HashMap<>();
    private final List<WorkspaceSymbol> entries = new ArrayList<>();
    private final List<String> lower = new ArrayList<>();
    private final Map<String, int[]> ids = new HashMap<>();
    private final BitSet dead = new BitSet();

    /** Erzeugt einen leeren Index. */
    public SymbolIndex() {
    }

    /**
     * Hierarchische Symbole eines Dokuments.
     *
     * @param tree CST
     * @return Wurzelsymbole in Quellreihenfolge
     */
    public static List<DocSymbol> documentSymbols(VJavaSyntaxTree tree) {
        List<DocSymbol> out = new ArrayList<>();
        collect(tree.root(), out);
        return out;
    }

    private static void collect(SyntaxNode node, List<DocSymbol> out) {
        for (SyntaxNode child : node.childNodes()) {
            String kind = kindOf(child);
            SyntaxNode name = kind == null ? null : nameOf(child);
            if (name == null) {
                collect(child, out);
                continue;
            }
            List<DocSymbol> children = new ArrayList<>();
            if (child.kind() == VJavaSyntaxKind.RECORD_DECL) {
                for (SyntaxNode p : child.descendants()) {
                    if (p.kind() == VJavaSyntaxKind.PARAM && nameOf(p) != null) {
                        children.add(symbol(p, nameOf(p), "field", List.of()));
                    }
                }
            } else if (child.kind() == VJavaSyntaxKind.ENUM_DECL) {
                variants(child, children);
            } else {
                collect(child, children);
            }
            out.add(symbol(child, name, kind, children));
        }
    }

    private static void variants(SyntaxNode enumDecl, List<DocSymbol> out) {
        for (SyntaxNode block : enumDecl.childNodes()) {
            if (block.kind() != VJavaSyntaxKind.BLOCK) {
                continue;
            }
            for (SyntaxNode item : block.childNodes()) {
                String text = item.text();
                int lead = text.length() - text.stripLeading().length();
                int end = lead;
                while (end < text.length() && Character.isUnicodeIdentifierPart(text.charAt(end))) {
                    end++;
                }
                if (end > lead) {
                    int at = item.offset() + lead;
                    out.add(new DocSymbol(text.substring(lead, end), "variant", at,
                            item.offset() + text.stripTrailing().length(), at, item.offset() + end, List.of()));
                }
            }
        }
    }

    private static DocSymbol symbol(SyntaxNode node, SyntaxNode name, String kind, List<DocSymbol> children) {
        String text = node.text();
        String n = name.text();
        int nameStart = name.offset() + n.length() - n.stripLeading().length();
        return new DocSymbol(n.strip(), kind, node.offset() + text.length() - text.stripLeading().length(),
                node.offset() + text.stripTrailing().length(), nameStart, nameStart + n.strip().length(), children);
    }

    private static String kindOf(SyntaxNode n) {
        return switch (n.kind()) {
            case LABEL_DECL -> "label";
            case FN_DECL -> "function";
            case RECORD_DECL -> "record";
            case ENUM_DECL -> "enum";
            case LET_STMT -> "variable";
            case DEFINE_DECL -> "define";
            case MODULE_DECL -> "module";
            case MENU_STMT -> "menu";
            default -> null;
        };
    }

    private static SyntaxNode nameOf(SyntaxNode decl) {
        for (SyntaxNode c : decl.childNodes()) {
            if (c.kind() == VJavaSyntaxKind.NAME || c.kind() == VJavaSyntaxKind.PATH) {
                return c;
            }
        }
        return null;
    }

    /**
     * Indiziert eine Datei neu, falls sich ihr Inhalt geändert hat.
     *
     * @param file Datei
     * @param tree CST der Datei
     * @return {@code true}, wenn neu indiziert wurde
     */
    public synchronized boolean update(String file, VJavaSyntaxTree tree) {
        String hash = hash(tree.text());
        if (hash.equals(hashes.get(file))) {
            return false;
        }
        List<WorkspaceSymbol> symbols = new ArrayList<>();
        flatten(file, "", documentSymbols(tree), symbols);
        retire(file);
        byFile.put(file, symbols);
        hashes.put(file, hash);
        append(file, symbols);
        compact();
        return true;
    }

    /**
     * Entfernt eine Datei.
     *
     * @param file Datei
     */
    public synchronized void remove(String file) {
        hashes.remove(file);
        retire(file);
        byFile.remove(file);
        compact();
    }

    private void retire(String file) {
        int[] range = ids.remove(file);
        if (range != null) {
            dead.set(range[0], range[1]);
        }
    }

    private void append(String file, List<WorkspaceSymbol> symbols) {
        int from = entries.size();
        symbols.forEach(this::insert);
        ids.put(file, new int[]{from, entries.size()});
    }

    /** Baut erst neu auf, wenn mehr als die Hälfte der Einträge verwaist ist. */
    private void compact() {
        if (dead.cardinality() > entries.size() / 2) {
            rebuild();
        }
    }

    /**
     * Gleicht den Index mit allen Dateien der Datenbank ab.
     *
     * @param db Datenbank
     */
    public synchronized void sync(AnalysisDatabase db) {
        for (String gone : new ArrayList<>(byFile.keySet())) {
            if (db.fileText(gone) == null) {
                remove(gone);
            }
        }
        for (String f : db.files()) {
            if (!hash(db.fileText(f)).equals(hashes.get(f))) {
                update(f, db.parse(f).syntax());
            }
        }
    }

    /**
     * Liefert die Anzahl indizierter Symbole.
     *
     * @return Anzahl
     */
    public synchronized int size() {
        return byFile.values().stream().mapToInt(List::size).sum();
    }

    /**
     * {@code workspace/symbol}: unscharfe Suche, beste Treffer zuerst.
     *
     * @param query Suchtext
     * @param limit maximale Trefferzahl
     * @return Treffer
     */
    public synchronized List<WorkspaceSymbol> search(String query, int limit) {
        String q = query.toLowerCase(Locale.ROOT);
        PriorityQueue<Scored> top = new PriorityQueue<>(BEST_FIRST.reversed());
        boolean[] seen = new boolean[entries.size()];
        int hits = 0;
        if (q.length() >= 3) {
            int[] counts = new int[entries.size()];
            int n = q.length() - 2;
            for (int i = 0; i < n; i++) {
                Postings p = trigrams.get(trigram(q, i));
                if (p != null) {
                    for (int j = 0; j < p.size; j++) {
                        counts[p.ids[j]]++;
                    }
                }
            }
            int needed = Math.max(1, (n + 1) / 2);
            for (int id = 0; id < counts.length; id++) {
                if (counts[id] >= needed && !dead.get(id)) {
                    int at = lower.get(id).indexOf(q);
                    int score = at == 0 ? (lower.get(id).length() == q.length() ? 4000 : 3000)
                            : at > 0 ? 2000 : 500 + 400 * Math.min(counts[id], n) / n;
                    offer(top, limit, score, id);
                    seen[id] = true;
                    hits++;
                }
            }
        }
        if (hits < limit) {
            for (int id = 0; id < seen.length; id++) {
                if (!seen[id] && !dead.get(id) && isSubsequence(q, lower.get(id))) {
                    offer(top, limit, lower.get(id).startsWith(q) ? 3000 : 100, id);
                }
            }
        }
        List<Scored> sorted = new ArrayList<>(top);
        Collections.sort(sorted, BEST_FIRST);
        return sorted.stream().map(Scored::symbol).toList();
    }

    private void offer(PriorityQueue<Scored> top, int limit, int score, int id) {
        Scored s = new Scored(score, entries.get(id));
        if (top.size() < limit) {
            top.add(s);
        } else if (limit > 0 && BEST_FIRST.compare(s, top.peek()) < 0) {
            top.poll();
            top.add(s);
        }
    }

    /**
     * Schreibt den Index auf die Platte.
     *
     * @param target Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public synchronized void save(Path target) throws IOException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(target)))) {
            out.writeInt(MAGIC);
            out.writeInt(byFile.size());
            for (Map.Entry<String, List<WorkspaceSymbol>> e : byFile.entrySet()) {
                out.writeUTF(e.getKey());
                out.writeUTF(hashes.get(e.getKey()));
                out.writeInt(e.getValue().size());
                for (WorkspaceSymbol s : e.getValue()) {
                    out.writeUTF(s.name());
                    out.writeUTF(s.kind());
                    out.writeUTF(s.container());
                    out.writeInt(s.offset());
                }
            }
        }
    }

    /**
     * Lädt einen gespeicherten Index; unveränderte Dateien werden danach nicht neu indiziert.
     *
     * @param source Indexdatei
     * @return Index
     * @throws IOException bei Lesefehlern oder fremdem Format
     */
    public static SymbolIndex load(Path source) throws IOException {
        SymbolIndex index = new SymbolIndex();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(source)))) {
            if (in.readInt() != MAGIC) {
                throw new IOException("Kein Symbolindex: " + source);
            }
            int files = in.readInt();
            for (int f = 0; f < files; f++) {
                String file = in.readUTF();
                index.hashes.put(file, in.readUTF());
                int n = in.readInt();
                List<WorkspaceSymbol> symbols = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    String name = in.readUTF();
                    String kind = in.readUTF();
                    String container = in.readUTF();
                    symbols.add(new WorkspaceSymbol(name, kind, container, file, in.readInt()));
                }
                index.byFile.put(file, symbols);
            }
        }
        index.rebuild();
        return index;
    }

    private void rebuild() {
        trigrams.clear();
        entries.clear();
        lower.clear();
        ids.clear();
        dead.clear();
        byFile.forEach(this::append);
    }

    private void insert(WorkspaceSymbol s) {
        int id = entries.size();
        entries.add(s);
        String l = s.name().toLowerCase(Locale.ROOT);
        lower.add(l);
        for (int i = 0; i + 3 <= l.length(); i++) {
            trigrams.computeIfAbsent(trigram(l, i), k -> new Postings()).add(id);
        }
    }

    private static void flatten(String file, String container, List<DocSymbol> in, List<WorkspaceSymbol> out) {
        for (DocSymbol d : in) {
            out.add(new WorkspaceSymbol(d.name(), d.kind(), container, file, d.nameStart()));
            flatten(file, d.name(), d.children(), out);
        }
    }

    private static long trigram(String s, int i) {
        return (long) s.charAt(i) << 32 | (long) s.charAt(i + 1) << 16 | s.charAt(i + 2);
    }

    private static boolean isSubsequence(String q, String name) {
        int j = 0;
        for (int i = 0; i < name.length() && j < q.length(); i++) {
            if (name.charAt(i) == q.charAt(j)) {
                j++;
            }
        }
        return j == q.length();
    }

    private static String hash(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
