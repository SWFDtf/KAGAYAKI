package de.swfdtf.parser;

/**
 * Red-Fassade eines {@link GreenToken} ({@code #5224}).
 */
public final class SyntaxToken implements SyntaxElement {

    private final GreenToken green;
    private final SyntaxNode parent;
    private final int offset;

    SyntaxToken(GreenToken green, SyntaxNode parent, int offset) {
        this.green = green;
        this.parent = parent;
        this.offset = offset;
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
    public GreenToken green() {
        return green;
    }

    @Override
    public String toString() {
        return kind() + "@" + offset + ".." + endOffset();
    }
}
