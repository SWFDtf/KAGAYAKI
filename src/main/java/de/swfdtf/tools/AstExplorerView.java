package de.swfdtf.tools;

import de.swfdtf.parser.LineIndex;
import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaCstParser;
import de.swfdtf.parser.VJavaParser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Explorer-Modell für CST, AST und KIR eines {@code .vjava}-Skripts ({@code #5388}). Jeder Knoten trägt seinen
 * Quelltextbereich, sodass ein Klick auf einen Knoten den zugehörigen Quelltext markiert.
 *
 * <p>CST-Knoten sind exakt auf Token-Bereiche abgebildet. AST-Knoten (Labels) und KIR-Funktionen sind auf ihre
 * Quellzeile abgebildet, weil die Positionsdaten dieser Ebenen nur Zeilen liefern. Die Ansicht selbst fehlt:
 * {@code java.awt} ist verboten, und das Studio hat noch kein Widget für die drei Spalten.</p>
 */
public final class AstExplorerView {

    /** Ebenen des Explorers. */
    public enum Pane {
        /** Konkreter Syntaxbaum mit Token-Bereichen. */
        CST,
        /** Abstrakter Syntaxbaum auf Label-Ebene. */
        AST,
        /** Zwischensprache des Kompilers, auf Funktionsebene. */
        KIR
    }

    /**
     * Ein Knoten im Explorer.
     *
     * @param pane        Ebene des Knotens
     * @param label       Anzeigetext
     * @param startOffset inklusiver Startoffset im Quelltext
     * @param endOffset   exklusiver Endoffset im Quelltext
     */
    public record Node(Pane pane, String label, int startOffset, int endOffset) {

        /**
         * Prüft, dass der Bereich gültig ist.
         *
         * @param pane        Ebene
         * @param label       Anzeigetext
         * @param startOffset Startoffset
         * @param endOffset   Endoffset
         */
        public Node {
            Objects.requireNonNull(pane, "pane");
            Objects.requireNonNull(label, "label");
            if (startOffset < 0 || endOffset < startOffset) {
                throw new IllegalArgumentException("Ungültiger Bereich: " + startOffset + ".." + endOffset);
            }
        }
    }

    private final String source;
    private final LineIndex lines;

    /**
     * Erzeugt einen Explorer für ein Skript.
     *
     * @param source Quelltext des {@code .vjava}-Skripts
     */
    public AstExplorerView(String source) {
        this.source = Objects.requireNonNull(source, "source");
        this.lines = new LineIndex(source);
    }

    /**
     * Liefert alle CST-Elemente: zuerst die Knoten in Präordnung (Wurzel zuerst), danach die Tokens in
     * Quellreihenfolge. Schlüsselwörter wie {@code label} sind Tokens.
     *
     * @return Elemente mit exakten Bereichen
     */
    public List<Node> cstNodes() {
        SyntaxNode root = SyntaxNode.root(VJavaCstParser.parse(source).green());
        List<Node> out = new ArrayList<>();
        for (SyntaxNode node : root.descendants()) {
            out.add(new Node(Pane.CST, node.kind().name(), node.offset(), node.endOffset()));
        }
        for (SyntaxToken token : root.tokens()) {
            out.add(new Node(Pane.CST, token.kind().name(), token.offset(), token.endOffset()));
        }
        return out;
    }

    /**
     * Liefert die AST-Knoten auf Label-Ebene.
     *
     * @param file Dateipfad, der in den Quellpositionen des AST steht
     * @return je Label ein Knoten über seine Quellzeile
     */
    public List<Node> astNodes(Path file) {
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(file, source);
        List<Node> out = new ArrayList<>();
        for (VJavaAst.LabelNode label : ast.labels()) {
            out.add(lineNode(Pane.AST, "label " + label.name(), label.lineNumber()));
        }
        return out;
    }

    /**
     * Liefert die KIR-Funktionen des Skripts. Die KIR-Pipeline versteht die Kernsyntax ({@code module}, {@code def}),
     * keine Dialog-Labels; bei Labels wirft sie eine {@code VJavaParseException}.
     *
     * @return je Funktion mit Quellposition ein Knoten über ihre Quellzeile
     */
    public List<Node> kirNodes() {
        KagayakiIr.Module module = IrLowering.lowerSource("explorer.vjava", source);
        List<Node> out = new ArrayList<>();
        for (KagayakiIr.Function function : module.functions()) {
            if (function.anchor() != null) {
                out.add(lineNode(Pane.KIR, "fn " + function.name(), function.anchor().line()));
            }
        }
        return out;
    }

    /**
     * Liefert den Quelltext, den ein Klick auf den Knoten markiert.
     *
     * @param node Knoten dieses Explorers
     * @return Quelltextausschnitt
     */
    public String highlightedText(Node node) {
        Objects.requireNonNull(node, "node");
        if (node.endOffset() > source.length()) {
            throw new IllegalArgumentException("Knoten liegt außerhalb des Quelltexts");
        }
        return source.substring(node.startOffset(), node.endOffset());
    }

    private Node lineNode(Pane pane, String label, int line) {
        int start = lines.lineStart(line - 1);
        int end = line < lines.lineCount() ? lines.lineStart(line) : source.length();
        return new Node(pane, label, start, end);
    }
}
