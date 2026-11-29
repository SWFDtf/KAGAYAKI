package de.swfdtf.parser;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Unveränderlicher innerer Knoten des Green-Trees ({@code #5224}).
 *
 * <p>Ein Knoten speichert Art, Kinder und die summierte Breite. Gleichheit ist Identität: zwei Versionen eines
 * Dokuments teilen einen Teilbaum genau dann, wenn sie dasselbe Objekt referenzieren.</p>
 */
public final class GreenNode implements GreenElement {

    private final VJavaSyntaxKind kind;
    private final GreenElement[] children;
    private final int width;

    /**
     * Erzeugt einen Knoten.
     *
     * @param kind     Knotenart
     * @param children Kinder in Quellreihenfolge
     * @throws IllegalArgumentException wenn {@code kind} eine Token-Art ist
     */
    public GreenNode(VJavaSyntaxKind kind, List<? extends GreenElement> children) {
        if (kind.isToken()) {
            throw new IllegalArgumentException("Keine Knotenart: " + kind);
        }
        this.kind = kind;
        this.children = children.toArray(new GreenElement[0]);
        int w = 0;
        for (GreenElement c : this.children) {
            w += c.width();
        }
        this.width = w;
    }

    @Override
    public VJavaSyntaxKind kind() {
        return kind;
    }

    @Override
    public int width() {
        return width;
    }

    /**
     * Liefert die Anzahl der Kinder.
     *
     * @return Anzahl
     */
    public int childCount() {
        return children.length;
    }

    /**
     * Liefert ein Kind.
     *
     * @param index Index
     * @return Kind
     */
    public GreenElement child(int index) {
        return children[index];
    }

    /**
     * Liefert die Kinder als unveränderliche Sicht.
     *
     * @return Kinder
     */
    public List<GreenElement> children() {
        return Collections.unmodifiableList(Arrays.asList(children));
    }

    /**
     * Liefert das erste Token des Teilbaums.
     *
     * @return erstes Token oder {@code null} bei leerem Teilbaum
     */
    public GreenToken firstToken() {
        for (GreenElement c : children) {
            if (c instanceof GreenToken t) {
                return t;
            }
            GreenToken t = ((GreenNode) c).firstToken();
            if (t != null) {
                return t;
            }
        }
        return null;
    }

    /**
     * Liefert den verlustfreien Quelltext des Teilbaums.
     *
     * @return Text
     */
    public String text() {
        StringBuilder sb = new StringBuilder(width);
        appendText(sb);
        return sb.toString();
    }

    @Override
    public void appendText(StringBuilder out) {
        for (GreenElement c : children) {
            c.appendText(out);
        }
    }

    @Override
    public String toString() {
        return kind + "[" + width + "]";
    }
}
