package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;

/**
 * Verlustfreier Concrete-Syntax-Tree einer {@code .vjava}-Datei ({@code #5223}, {@code #5224}).
 *
 * <p>Hält den Quelltext, die Green-Wurzel und den {@link GreenNodeCache} des Dokuments. {@link #print()} liefert
 * exakt den Quelltext (inklusive Whitespace, Kommentaren und fehlerhafter Passagen); Syntaxfehler stehen als
 * {@link VJavaSyntaxKind#ERROR}-Knoten bzw. {@link VJavaSyntaxKind#ERROR_TOKEN}-Token im Baum und werden über
 * {@link #errors()} gemeldet. Neue Versionen entstehen über {@link VJavaCstParser#reparse(VJavaSyntaxTree, Edit)}.</p>
 */
public final class VJavaSyntaxTree {

    private final String text;
    private final GreenNode green;
    private final GreenNodeCache cache;
    private final Reparse reparse;
    private SyntaxNode root;

    /**
     * Erzeugt einen Baum.
     *
     * @param text    Quelltext
     * @param green   Green-Wurzel ({@link VJavaSyntaxKind#SOURCE_FILE})
     * @param cache   Internierungs-Cache des Dokuments
     * @param reparse Informationen zum letzten (Re-)Parse
     */
    public VJavaSyntaxTree(String text, GreenNode green, GreenNodeCache cache, Reparse reparse) {
        this.text = text;
        this.green = green;
        this.cache = cache;
        this.reparse = reparse;
    }

    /**
     * Textänderung: ersetzt {@code deletedLength} Zeichen ab {@code offset} durch {@code insertedText}.
     *
     * @param offset        Startoffset (UTF-16)
     * @param deletedLength Anzahl gelöschter Zeichen
     * @param insertedText  eingefügter Text
     */
    public record Edit(int offset, int deletedLength, String insertedText) {
        /**
         * Validiert die Parameter.
         *
         * @param offset        Startoffset
         * @param deletedLength gelöschte Zeichen
         * @param insertedText  eingefügter Text
         * @throws IllegalArgumentException bei negativen Werten
         */
        public Edit {
            if (offset < 0 || deletedLength < 0 || insertedText == null) {
                throw new IllegalArgumentException("Ungültige Änderung");
            }
        }

        /**
         * Wendet die Änderung auf einen Text an.
         *
         * @param source alter Text
         * @return neuer Text
         * @throws IllegalArgumentException wenn die Änderung außerhalb des Texts liegt
         */
        public String apply(String source) {
            if (offset + deletedLength > source.length()) {
                throw new IllegalArgumentException("Änderung außerhalb des Texts: " + this);
            }
            return source.substring(0, offset) + insertedText + source.substring(offset + deletedLength);
        }
    }

    /**
     * Beschreibt, wie der Baum entstanden ist.
     *
     * @param incremental        {@code true} bei inkrementellem Reparse
     * @param reparsedOffset     Start des neu gelexten/geparsten Bereichs
     * @param reparsedLength     Länge des neu gelexten/geparsten Bereichs
     * @param reusedRootChildren unverändert übernommene Kinder der Wurzel
     */
    public record Reparse(boolean incremental, int reparsedOffset, int reparsedLength, int reusedRootChildren) {
    }

    /**
     * Syntaxfehler im Baum.
     *
     * @param offset  Startoffset
     * @param length  Länge (0 bei fehlendem Element)
     * @param message Meldung
     */
    public record SyntaxError(int offset, int length, String message) {
    }

    /**
     * Liefert den Quelltext.
     *
     * @return Quelltext
     */
    public String text() {
        return text;
    }

    /**
     * Liefert die Green-Wurzel.
     *
     * @return Green-Wurzel
     */
    public GreenNode green() {
        return green;
    }

    /**
     * Liefert den Internierungs-Cache des Dokuments.
     *
     * @return Cache
     */
    public GreenNodeCache cache() {
        return cache;
    }

    /**
     * Liefert Informationen zum letzten (Re-)Parse.
     *
     * @return Reparse-Information
     */
    public Reparse reparse() {
        return reparse;
    }

    /**
     * Liefert die Red-Wurzel.
     *
     * @return Wurzelknoten
     */
    public SyntaxNode root() {
        if (root == null) {
            root = SyntaxNode.root(green);
        }
        return root;
    }

    /**
     * Liefert die typisierte Fassade der Wurzel.
     *
     * @return {@code SourceFile}-Fassade
     */
    public VJavaCstNodes.SourceFile sourceFile() {
        return VJavaCstNodes.SourceFile.cast(root());
    }

    /**
     * Rekonstruiert den Quelltext aus dem Baum.
     *
     * @return Quelltext (identisch zu {@link #text()})
     */
    public String print() {
        return green.text();
    }

    /**
     * Sammelt alle Syntaxfehler.
     *
     * @return Fehler in Quellreihenfolge
     */
    public List<SyntaxError> errors() {
        List<SyntaxError> out = new ArrayList<>();
        collectErrors(root(), out);
        return out;
    }

    private static void collectErrors(SyntaxNode node, List<SyntaxError> out) {
        if (node.kind() == VJavaSyntaxKind.ERROR) {
            int width = node.endOffset() - node.offset();
            String where = node.parent() == null ? "Datei" : node.parent().kind().name();
            if (width == 0) {
                out.add(new SyntaxError(node.offset(), 0, "Fehlendes Element in " + where));
            } else {
                String t = node.text().strip();
                out.add(new SyntaxError(node.offset(), width, "Unerwartete Eingabe in " + where + ": '"
                        + (t.length() > 40 ? t.substring(0, 40) + "…" : t) + "'"));
            }
            return;
        }
        for (SyntaxElement e : node.children()) {
            if (e instanceof SyntaxNode n) {
                collectErrors(n, out);
            } else if (e.kind() == VJavaSyntaxKind.ERROR_TOKEN) {
                String t = e.text();
                String msg = t.startsWith("@->{") ? "Nicht geschlossener Java-Block (fehlendes '}<<')"
                        : t.startsWith("\"") || t.startsWith("'") ? "Nicht geschlossener String"
                        : "Ungültiges Zeichen '" + t + "'";
                out.add(new SyntaxError(e.offset(), e.endOffset() - e.offset(), msg));
            }
        }
    }
}
