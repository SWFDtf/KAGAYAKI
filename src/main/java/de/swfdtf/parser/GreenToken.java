package de.swfdtf.parser;

/**
 * Unveränderliches Blatt des Green-Trees: Token-Art plus exakter Quelltext ({@code #5224}).
 *
 * <p>Instanzen werden über {@link GreenNodeCache#token(VJavaSyntaxKind, String)} interniert; gleiche Token sind
 * daher in der Regel identisch ({@code ==}).</p>
 */
public final class GreenToken implements GreenElement {

    private final VJavaSyntaxKind kind;
    private final String text;

    /**
     * Erzeugt ein Token.
     *
     * @param kind Token-Art
     * @param text exakter Quelltext
     * @throws IllegalArgumentException wenn {@code kind} eine Knotenart ist
     */
    public GreenToken(VJavaSyntaxKind kind, String text) {
        if (!kind.isToken()) {
            throw new IllegalArgumentException("Keine Token-Art: " + kind);
        }
        this.kind = kind;
        this.text = text;
    }

    @Override
    public VJavaSyntaxKind kind() {
        return kind;
    }

    /**
     * Liefert den exakten Quelltext.
     *
     * @return Text
     */
    public String text() {
        return text;
    }

    @Override
    public int width() {
        return text.length();
    }

    @Override
    public void appendText(StringBuilder out) {
        out.append(text);
    }

    @Override
    public String toString() {
        return kind + "(" + text + ")";
    }
}
