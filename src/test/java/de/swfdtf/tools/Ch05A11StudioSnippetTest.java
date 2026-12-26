package de.swfdtf.tools;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.UiSnippetHistoryDrawer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Snippet-Schublade im Studio ({@code #1982}). */
class Ch05A11StudioSnippetTest {

    @Test
    void clickInTheStudioDrawerInsertsIntoTheOpenScript(@TempDir Path dir) throws IOException {
        Path script = dir.resolve("main.vjava");
        Files.writeString(script, "screen s():\n    vbox:\n        text \"oben\"\n\nlabel start:\n    return\n");
        try (EngineApplication app = new EngineApplication(EngineConfig.builder().projectDir(dir)
                .engineMode(EngineMode.STUDIO_DUAL_WINDOW).headless(true).build(), null,
                new GameRuntimeCoordinator(true))) {
            app.initialize();
            StudioWindowController studio = app.getApi().requireService(StudioWindowController.class);
            studio.openFileInEditor(script, 3);
            TextInput editor = studio.codeEditorForTest();
            editor.setCursorIndex(editor.getText().indexOf("oben\"") + 5);
            UiSnippetHistoryDrawer drawer = (UiSnippetHistoryDrawer) studio.uiStylePanel().node().getParent()
                    .getChildren().stream().filter(UiSnippetHistoryDrawer.class::isInstance).findFirst()
                    .orElseThrow();
            button(drawer, "snippet-0").click();
            assertTrue(editor.getText().contains("text \"oben\"\n        flexbox:\n            direction row"),
                    editor.getText());
            VJavaParser.parse(script, editor.getText());
        }
    }

    private static TextButton button(UiNode node, String id) {
        if (id.equals(node.getId())) {
            return (TextButton) node;
        }
        for (UiNode child : node.getChildren()) {
            TextButton found = button(child, id);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
