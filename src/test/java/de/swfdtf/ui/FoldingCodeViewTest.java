package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1248}: Code-Folding. */
class FoldingCodeViewTest {

    private static final int CTRL_SHIFT = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SHIFT;

    private static final String SOURCE = String.join("\n",
            "transform slide:",              // 1
            "    xpos 0",                    // 2
            "    linear 1.0 xpos 100",       // 3
            "",                              // 4
            "screen hud():",                 // 5
            "    vbox:",                     // 6
            "        text \"HP\"",           // 7
            "",                              // 8
            "label start:",                  // 9
            "    \"eins\"",                  // 10
            "    menu:",                     // 11
            "        \"Weiter\":",           // 12
            "            jump nirgendwo",    // 13
            "        \"Ende\":",             // 14
            "            return",            // 15
            "    @->{",                      // 16
            "        int a = 1;",            // 17
            "        int b = 2;",            // 18
            "    }<<",                       // 19
            "    \"zwei\"",                  // 20
            "",                              // 21
            "label after:",                  // 22
            "    return",                    // 23
            "");

    private static FoldingCodeView view() {
        FoldingCodeView view = new FoldingCodeView();
        view.layout(new Rect2f(0, 0, 600, 600));
        view.setDocument(Path.of("s.vjava"), SOURCE);
        return view;
    }

    private static void press(FoldingCodeView view, int key, int mods) {
        assertTrue(view.dispatchKeyPressed(key, mods));
    }

    @Test
    void foldRangesCoverAllFiveBlockKinds() {
        List<CodeFoldRange> folds = view().folds();
        assertEquals(List.of("1-3", "5-7", "9-20", "11-15", "16-19", "22-23"),
                folds.stream().map(f -> f.startLine() + "-" + f.endLine()).toList());
        assertEquals("... (2 Statements)", folds.get(4).preview());
        assertEquals("... (1 Statement)", folds.get(5).preview());
    }

    @Test
    void gutterClickCollapsesWithPreviewAndCursorSkipsHiddenLines() {
        FoldingCodeView view = view();
        float row11 = 10 * FoldingCodeView.LINE_HEIGHT + 2;
        view.dispatchMouseDown(5, row11, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertTrue(view.isCollapsed(11));
        assertTrue(view.shownText().get(10).startsWith("    menu: ... ("), view.shownText().get(10));

        view.jumpTo(11, 0);
        press(view, GLFW.GLFW_KEY_DOWN, 0);
        assertEquals(16, view.caretLine());
        press(view, GLFW.GLFW_KEY_UP, 0);
        assertEquals(11, view.caretLine());
        press(view, GLFW.GLFW_KEY_END, 0);
        press(view, GLFW.GLFW_KEY_RIGHT, 0);
        assertEquals(16, view.caretLine());
        press(view, GLFW.GLFW_KEY_LEFT, 0);
        assertEquals(11, view.caretLine());
    }

    @Test
    void collapseAllAndExpandAllShortcuts() {
        FoldingCodeView view = view();
        view.jumpTo(13, 4);
        press(view, GLFW.GLFW_KEY_LEFT_BRACKET, CTRL_SHIFT);
        assertArrayEquals(new int[]{1, 4, 5, 8, 9, 21, 22, 24}, view.visibleLines());
        assertEquals(9, view.caretLine(), "Cursor wandert auf den Kopf der Falte");
        press(view, GLFW.GLFW_KEY_RIGHT_BRACKET, CTRL_SHIFT);
        assertEquals(24, view.visibleLines().length);
        press(view, GLFW.GLFW_KEY_LEFT_BRACKET, GLFW.GLFW_MOD_CONTROL);
        assertTrue(view.isCollapsed(9));
        press(view, GLFW.GLFW_KEY_RIGHT_BRACKET, GLFW.GLFW_MOD_CONTROL);
        assertTrue(!view.isCollapsed(9));
    }

    @Test
    void linterJumpUnfoldsNestedTarget(@TempDir Path dir) throws IOException {
        Path script = dir.resolve("main.vjava");
        Files.writeString(script, SOURCE, StandardCharsets.UTF_8);
        VJavaLinter.LintIssue issue = VJavaLinter.lint(dir).issues().stream()
                .filter(i -> i.message().contains("nirgendwo"))
                .findFirst()
                .orElseThrow();
        FoldingCodeView view = view();
        view.collapseAll();
        view.jumpTo(issue.lineNumber(), 0);
        assertEquals(13, view.caretLine());
        assertTrue(!view.isCollapsed(9) && !view.isCollapsed(11));
        assertTrue(view.isCollapsed(16), "unbeteiligte Falten bleiben zu");
        assertTrue(Arrays.stream(view.visibleLines()).anyMatch(l -> l == 13));
    }
}
