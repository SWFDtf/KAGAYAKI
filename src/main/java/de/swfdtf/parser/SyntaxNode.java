package de.swfdtf.parser;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Red-Fassade eines {@link GreenNode}: absolute Position und Elternzeiger, Kinder werden bei Bedarf erzeugt
 * ({@code #5224}).
 */
public final class SyntaxNode implements SyntaxElement {

    private final GreenNode green;
    private final SyntaxNode parent;
    private final int offset;
    private List<SyntaxElement> children;

    private SyntaxNode(GreenNode green, SyntaxNode parent, int offset) {
        this.green = green;
        this.parent = parent;
        this.offset = offset;
    }

    /**
     * Erzeugt die Red-Wurzel über einem Green-Baum.
     *
     * @param green Green-Wurzel
     * @return Red-Wurzel mit Offset 0
     */
    public static SyntaxNode root(GreenNode green) {
        return new SyntaxNode(green, null, 0);
    }

    @Override
    public VJavaSyntaxKind kind() {
        return green.kind();
    }

    @Override
    public SyntaxNode parent() {
        return parent;
    }

    @Override
    public int offset() {
        return offset;
    }

    @Override
    public int endOffset() {
        return offset + green.width();
    }

    @Override
    public String text() {
        return green.text();
    }

    @Override
    public GreenNode green() {
        return green;
    }

    /**
     * Liefert alle Kinder (Knoten und Token) in Quellreihenfolge.
     *
     * @return unveränderliche Kinderliste
     */
    public List<SyntaxElement> children() {
        if (children == null) {
            List<SyntaxElement> out = new ArrayList<>(green.childCount());
            int off = offset;
            for (int i = 0; i < green.childCount(); i++) {
                GreenElement c = green.child(i);
                out.add(c instanceof GreenNode n ? new SyntaxNode(n, this, off)
                        : new SyntaxToken((GreenToken) c, this, off));
                off += c.width();
            }
            children = Collections.unmodifiableList(out);
        }
        return children;
    }

    /**
     * Liefert nur die Kindknoten.
     *
     * @return Kindknoten
     */
    public List<SyntaxNode> childNodes() {
        List<SyntaxNode> out = new ArrayList<>();
        for (SyntaxElement e : children()) {
            if (e instanceof SyntaxNode n) {
                out.add(n);
            }
        }
        return out;
    }

    /**
     * Liefert diesen Knoten und alle Nachfahren-Knoten in Präordnung.
     *
     * @return Knoten
     */
    public List<SyntaxNode> descendants() {
        List<SyntaxNode> out = new ArrayList<>();
        Deque<SyntaxNode> stack = new ArrayDeque<>();
        stack.push(this);
        while (!stack.isEmpty()) {
            SyntaxNode n = stack.pop();
            out.add(n);
            List<SyntaxNode> kids = n.childNodes();
            for (int i = kids.size() - 1; i >= 0; i--) {
                stack.push(kids.get(i));
            }
        }
        return out;
    }

    /**
     * Liefert alle Token des Teilbaums in Quellreihenfolge.
     *
     * @return Token
     */
    public List<SyntaxToken> tokens() {
        List<SyntaxToken> out = new ArrayList<>();
        collectTokens(this, out);
        return out;
    }

    private static void collectTokens(SyntaxNode n, List<SyntaxToken> out) {
        for (SyntaxElement e : n.children()) {
            if (e instanceof SyntaxToken t) {
                out.add(t);
            } else {
                collectTokens((SyntaxNode) e, out);
            }
        }
    }

    /**
     * Liefert das Token, das den Offset überdeckt.
     *
     * @param position Offset im Dokument
     * @return Token oder {@code null}, wenn der Offset außerhalb liegt
     */
    public SyntaxToken tokenAt(int position) {
        if (position < offset || position >= endOffset()) {
            return null;
        }
        for (SyntaxElement e : children()) {
            if (position >= e.offset() && position < e.endOffset()) {
                return e instanceof SyntaxToken t ? t : ((SyntaxNode) e).tokenAt(position);
            }
        }
        return null;
    }

    /**
     * Liefert die Vorfahren vom Elternknoten bis zur Wurzel.
     *
     * @return Vorfahren
     */
    public List<SyntaxNode> ancestors() {
        List<SyntaxNode> out = new ArrayList<>();
        for (SyntaxNode p = parent; p != null; p = p.parent) {
            out.add(p);
        }
        return out;
    }

    /**
     * Liefert eine eingerückte Debug-Darstellung des Teilbaums (Arten, Bereiche, Token-Texte).
     *
     * @return Darstellung
     */
    public String dump() {
        StringBuilder sb = new StringBuilder();
        dump(this, 0, sb);
        return sb.toString();
    }

    private static void dump(SyntaxNode n, int depth, StringBuilder sb) {
        sb.append("  ".repeat(depth)).append(n.kind()).append('@').append(n.offset()).append("..")
                .append(n.endOffset()).append('\n');
        for (SyntaxElement e : n.children()) {
            if (e instanceof SyntaxNode child) {
                dump(child, depth + 1, sb);
            } else {
                sb.append("  ".repeat(depth + 1)).append(e.kind()).append('@').append(e.offset()).append(' ')
                        .append(e.text().replace("\n", "\\n").replace("\r", "\\r")).append('\n');
            }
        }
    }

    @Override
    public String toString() {
        return kind() + "@" + offset + ".." + endOffset();
    }
}
