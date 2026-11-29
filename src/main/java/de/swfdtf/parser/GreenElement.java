package de.swfdtf.parser;

/**
 * Unveränderliches, positionsfreies Element des Green-Trees ({@code #5224}).
 *
 * <p>Green-Elemente kennen nur ihre Art, ihre Breite in UTF-16-Zeichen und (bei Knoten) ihre Kinder, aber weder
 * Eltern noch absolute Positionen. Dadurch können unveränderte Teilbäume zwischen zwei Versionen eines Dokuments
 * strukturell geteilt werden; Positionen und Elternzeiger liefern erst die Red-Fassaden ({@link SyntaxNode},
 * {@link SyntaxToken}).</p>
 */
public sealed interface GreenElement permits GreenNode, GreenToken {

    /**
     * Liefert die Art.
     *
     * @return Token- oder Knotenart
     */
    VJavaSyntaxKind kind();

    /**
     * Liefert die Textbreite in UTF-16-Zeichen.
     *
     * @return Breite
     */
    int width();

    /**
     * Hängt den verlustfreien Quelltext des Elements an.
     *
     * @param out Ziel
     */
    void appendText(StringBuilder out);
}
