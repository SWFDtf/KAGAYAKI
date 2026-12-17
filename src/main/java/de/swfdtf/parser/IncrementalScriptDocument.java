package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Inkrementeller Lexer und AST-Reconciler für das Echtzeit-Editieren ({@code #1232}).
 *
 * <p>{@link #apply} re-lext und re-parst über {@link VJavaCstParser#reparse} nur den Bereich zwischen den
 * Top-Level-Ankern (Labels/Blöcke) um die Änderung. Syntax-Runs und Fehler werden je Top-Level-Knoten mit relativen
 * Offsets zwischengespeichert; unveränderte Knoten (gleiche Green-Instanz) werden nicht erneut durchlaufen.</p>
 *
 * <p>Nicht thread-sicher.</p>
 */
public final class IncrementalScriptDocument {

    /**
     * Zusammenhängendes Token für die Einfärbung.
     *
     * @param offset Zeichenoffset im Dokument
     * @param length Länge
     * @param kind   Token-Art
     */
    public record SyntaxRun(int offset, int length, VJavaSyntaxKind kind) {
    }

    private record Block(List<SyntaxRun> runs, List<VJavaSyntaxTree.SyntaxError> errors) {
    }

    private VJavaSyntaxTree tree;
    private Map<GreenElement, Block> blocks = new IdentityHashMap<>();
    private Block[] order = new Block[0];
    private int[] offsets = new int[0];
    private int recomputed;

    /**
     * Öffnet ein Dokument.
     *
     * @param text Skripttext
     */
    public IncrementalScriptDocument(String text) {
        tree = VJavaCstParser.parse(Objects.requireNonNull(text, "text"));
        reconcile();
    }

    /**
     * Wendet eine Änderung an und gleicht Runs und Fehler ab.
     *
     * @param edit Textänderung
     */
    public void apply(VJavaSyntaxTree.Edit edit) {
        tree = VJavaCstParser.reparse(tree, edit);
        reconcile();
    }

    private void reconcile() {
        GreenNode root = tree.green();
        int n = root.childCount();
        Map<GreenElement, Block> next = new IdentityHashMap<>(n * 2);
        order = new Block[n];
        offsets = new int[n];
        recomputed = 0;
        int offset = 0;
        for (int i = 0; i < n; i++) {
            GreenElement child = root.child(i);
            Block block = blocks.get(child);
            if (block == null) {
                block = next.get(child);
            }
            if (block == null) {
                block = new Block(new ArrayList<>(), new ArrayList<>());
                walk(child, VJavaSyntaxKind.SOURCE_FILE, 0, block);
                recomputed++;
            }
            next.put(child, block);
            order[i] = block;
            offsets[i] = offset;
            offset += child.width();
        }
        blocks = next;
    }

    private static void walk(GreenElement element, VJavaSyntaxKind parent, int offset, Block out) {
        if (element instanceof GreenToken token) {
            VJavaSyntaxKind kind = token.kind();
            if (kind != VJavaSyntaxKind.WHITESPACE && kind != VJavaSyntaxKind.NEWLINE) {
                out.runs().add(new SyntaxRun(offset, token.width(), kind));
            }
            if (kind == VJavaSyntaxKind.ERROR_TOKEN) {
                String t = token.text();
                String message = t.startsWith("@->{") ? "Nicht geschlossener Java-Block (fehlendes '}<<')"
                        : t.startsWith("\"") || t.startsWith("'") ? "Nicht geschlossener String"
                        : "Ungültiges Zeichen '" + t + "'";
                out.errors().add(new VJavaSyntaxTree.SyntaxError(offset, token.width(), message));
            }
            return;
        }
        GreenNode node = (GreenNode) element;
        boolean error = node.kind() == VJavaSyntaxKind.ERROR;
        if (error) {
            String t = node.text().strip();
            String message = node.width() == 0 ? "Fehlendes Element in " + parent.name()
                    : "Unerwartete Eingabe in " + parent.name() + ": '"
                    + (t.length() > 40 ? t.substring(0, 40) + "…" : t) + "'";
            out.errors().add(new VJavaSyntaxTree.SyntaxError(offset, node.width(), message));
        }
        List<VJavaSyntaxTree.SyntaxError> nested = error ? new ArrayList<>() : out.errors();
        Block target = new Block(out.runs(), nested);
        int at = offset;
        for (int i = 0; i < node.childCount(); i++) {
            walk(node.child(i), node.kind(), at, target);
            at += node.child(i).width();
        }
    }

    /**
     * Aktueller Syntaxbaum.
     *
     * @return Baum
     */
    public VJavaSyntaxTree tree() {
        return tree;
    }

    /**
     * Anzahl der beim letzten Abgleich neu berechneten Top-Level-Knoten.
     *
     * @return Zahl
     */
    public int recomputedBlocks() {
        return recomputed;
    }

    /**
     * Alle Syntaxfehler in Quellreihenfolge.
     *
     * @return Fehler
     */
    public List<VJavaSyntaxTree.SyntaxError> errors() {
        List<VJavaSyntaxTree.SyntaxError> out = new ArrayList<>();
        for (int i = 0; i < order.length; i++) {
            for (VJavaSyntaxTree.SyntaxError e : order[i].errors()) {
                out.add(new VJavaSyntaxTree.SyntaxError(e.offset() + offsets[i], e.length(), e.message()));
            }
        }
        return out;
    }

    /**
     * Syntax-Runs, die den Bereich {@code [from, to)} schneiden (z. B. der sichtbare Editorausschnitt).
     *
     * @param from Startoffset
     * @param to   Endoffset
     * @return Runs in Quellreihenfolge
     */
    public List<SyntaxRun> runs(int from, int to) {
        int low = 0;
        int high = offsets.length - 1;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (offsets[mid] <= from) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        List<SyntaxRun> out = new ArrayList<>();
        for (int i = low; i < order.length && offsets[i] < to; i++) {
            for (SyntaxRun run : order[i].runs()) {
                int start = run.offset() + offsets[i];
                if (start < to && start + run.length() > from) {
                    out.add(new SyntaxRun(start, run.length(), run.kind()));
                }
            }
        }
        return out;
    }
}
