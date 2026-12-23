package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5388}: Ein Klick auf einen Knoten in CST, AST oder KIR liefert den Quelltext, den der Knoten
 * abdeckt. Die Darstellung als Fenster fehlt; belegt ist das Datenmodell dahinter.
 */
class AstExplorerViewTest {

    private static final String SOURCE = "label start:\n    \"Hallo Welt\"\n    return\n";

    private final AstExplorerView view = new AstExplorerView(SOURCE);

    @Test
    void clickOnCstKeywordMarksExactlyThatKeyword() {
        AstExplorerView.Node keyword = view.cstNodes().stream()
                .filter(n -> n.pane() == AstExplorerView.Pane.CST && n.label().equals("LABEL_KW"))
                .findFirst().orElseThrow();

        assertEquals("label", view.highlightedText(keyword));
    }

    @Test
    void clickOnAstLabelMarksItsSourceLine() {
        List<AstExplorerView.Node> labels = view.astNodes(Path.of("main.vjava"));

        assertEquals(1, labels.size());
        assertEquals("label start", labels.get(0).label());
        assertTrue(view.highlightedText(labels.get(0)).startsWith("label start:"));
    }

    @Test
    void clickOnKirFunctionMarksItsSourceLine() {
        AstExplorerView core = new AstExplorerView("module demo\ndef start(n: Int) -> Int:\n    return n\n");
        List<AstExplorerView.Node> functions = core.kirNodes();

        assertEquals(1, functions.size());
        assertEquals(AstExplorerView.Pane.KIR, functions.get(0).pane());
        assertEquals("fn start", functions.get(0).label());
        assertTrue(core.highlightedText(functions.get(0)).startsWith("def start(n: Int) -> Int:"));
    }

    @Test
    void cstRootCoversTheWholeSource() {
        AstExplorerView.Node root = view.cstNodes().get(0);

        assertEquals(0, root.startOffset());
        assertEquals(SOURCE, view.highlightedText(root));
    }
}
