package de.swfdtf.parser;

/**
 * Red-Fassade eines Green-Elements mit absoluter Position und Elternzeiger ({@code #5224}).
 */
public sealed interface SyntaxElement permits SyntaxNode, SyntaxToken {

    /**
     * Liefert die Art.
     *
     * @return Art
     */
    VJavaSyntaxKind kind();

    /**
     * Liefert den Elternknoten.
     *
     * @return Elternknoten oder {@code null} für die Wurzel
     */
    SyntaxNode parent();

    /**
     * Liefert den Startoffset (UTF-16) im Dokument.
     *
     * @return Startoffset
     */
    int offset();

    /**
     * Liefert den Endoffset (exklusiv).
     *
     * @return Endoffset
     */
    int endOffset();

    /**
     * Liefert den exakten Quelltext.
     *
     * @return Text
     */
    String text();

    /**
     * Liefert das zugrunde liegende Green-Element.
     *
     * @return Green-Element
     */
    GreenElement green();
}
