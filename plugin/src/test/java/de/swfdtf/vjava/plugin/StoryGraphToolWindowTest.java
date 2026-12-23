package de.swfdtf.vjava.plugin;

import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.testFramework.fixtures.BasePlatformTestCase;
import de.swfdtf.vjava.plugin.graph.StoryGraphPanel;

import java.awt.event.MouseEvent;

/**
 * Acceptance test of #5355: a double click on a node opens the file at the label.
 */
public class StoryGraphToolWindowTest extends BasePlatformTestCase {

    public void testDoubleClickOnNodeOpensFileAtLabel() {
        myFixture.addFileToProject("kapitel/zwei.vjava", "// Kopf\n\nlabel wald:\n    return\n");
        myFixture.configureByText("main.vjava", """
                label start:
                    menu:
                        "Los":
                            jump wald
                    call hilfe
                    return
                label hilfe:
                    return
                """);
        StoryGraphPanel panel = new StoryGraphPanel(getProject());
        panel.setSize(panel.getPreferredSize());
        assertEquals(java.util.Set.of("start", "hilfe", "wald"), panel.nodes().keySet());
        assertEquals(java.util.Set.of(new StoryGraphPanel.Edge("start", "wald", "jump"),
                new StoryGraphPanel.Edge("start", "hilfe", "call")), panel.edges());

        StoryGraphPanel.Node node = panel.nodes().get("wald");
        click(panel, node, 2);

        FileEditorManager manager = FileEditorManager.getInstance(getProject());
        Editor editor = manager.getSelectedTextEditor();
        assertNotNull(editor);
        assertEquals("zwei.vjava", FileDocumentManager.getInstance().getFile(editor.getDocument()).getName());
        int offset = editor.getCaretModel().getOffset();
        assertEquals(editor.getDocument().getText().indexOf("wald"), offset);
        assertEquals(2, editor.getDocument().getLineNumber(offset));
    }

    private static void click(StoryGraphPanel panel, StoryGraphPanel.Node node, int count) {
        int x = (int) node.bounds().getCenterX();
        int y = (int) node.bounds().getCenterY();
        for (int id : new int[] {MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) {
            panel.dispatchEvent(new MouseEvent(panel, id, System.currentTimeMillis(), 0, x, y, count, false,
                    MouseEvent.BUTTON1));
        }
    }
}
