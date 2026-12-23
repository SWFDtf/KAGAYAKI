package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Multi-Cursor ({@code #1254}), Klammern ({@code #1259}) und Snippets ({@code #1261}) im Editor. */
class EditorEditingTest {

    private static SmartCodeTextArea editor(String text, int caret) {
        SmartCodeTextArea editor = new SmartCodeTextArea();
        editor.layout(new Rect2f(0, 0, 800, 600));
        editor.setFocused(true);
        editor.setText(text);
        editor.setSelection(caret, caret);
        return editor;
    }

    private static void type(SmartCodeTextArea editor, String text) {
        for (char c : text.toCharArray()) {
            editor.dispatchCharTyped(c);
        }
    }

    private static void key(SmartCodeTextArea editor, int key, int mods) {
        editor.dispatchKeyPressed(key, mods);
    }

    private static void click(SmartCodeTextArea editor, int offset) {
        Rect2f r = editor.caretRect(offset);
        editor.dispatchMouseDown(r.x() + 1, r.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        editor.dispatchMouseUp(r.x() + 1, r.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    @AfterEach
    void releaseModifiers() {
        UiNode.setActiveModifiers(0);
    }

    @Test
    void pasting25LinesOn25CaretsAssignsLineIToCaretI() {
        SmartCodeTextArea editor = editor("x=\n".repeat(25), 2);
        AtomicReference<String> clipboard = new AtomicReference<>();
        List<String> values = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            values.add("wert" + i);
        }
        clipboard.set(String.join("\n", values));
        editor.setClipboard(clipboard::get, clipboard::set);
        UiNode.setActiveModifiers(GLFW.GLFW_MOD_ALT);
        for (int i = 1; i < 25; i++) {
            click(editor, i * 3 + 2);
        }
        assertEquals(25, editor.cursorModel().cursors().size());
        UiNode.setActiveModifiers(0);

        key(editor, GLFW.GLFW_KEY_V, GLFW.GLFW_MOD_CONTROL);

        String[] lines = editor.getText().split("\n");
        for (int i = 0; i < 25; i++) {
            assertEquals("x=wert" + i, lines[i]);
        }
        assertTrue(editor.undo(), "ein einziger Schritt");
        assertEquals("x=\n".repeat(25), editor.getText());
    }

    @Test
    void ctrlDColumnDragAndPerCursorClipboardStacks() {
        SmartCodeTextArea editor = editor("ab cd\nab cd\nab cd\n", 0);
        key(editor, GLFW.GLFW_KEY_D, GLFW.GLFW_MOD_CONTROL);
        key(editor, GLFW.GLFW_KEY_D, GLFW.GLFW_MOD_CONTROL);
        key(editor, GLFW.GLFW_KEY_D, GLFW.GLFW_MOD_CONTROL);
        assertEquals(3, editor.cursorModel().cursors().size());
        type(editor, "z");
        assertEquals("z cd\nz cd\nz cd\n", editor.getText());

        editor.setText("a1\nb2\nc3");
        key(editor, GLFW.GLFW_KEY_ESCAPE, 0);
        editor.setSelection(0, 0);
        UiNode.setActiveModifiers(GLFW.GLFW_MOD_ALT);
        Rect2f from = editor.caretRect(0);
        Rect2f to = editor.caretRect(7);
        editor.dispatchMouseDown(from.x() + 1, from.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        editor.dispatchMouseMove(to.x() + 1, to.y() + 2);
        editor.dispatchMouseUp(to.x() + 1, to.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        UiNode.setActiveModifiers(0);
        assertEquals(3, editor.cursorModel().cursors().size());
        MultiCursorModel model = editor.cursorModel();
        assertEquals("a\nb\nc", model.copy(editor.getText()), "Spaltenblock");
    }

    @Test
    void eachCursorPastesItsOwnClipboard() {
        MultiCursorModel model = new MultiCursorModel(0);
        model.reset(0, 1);
        model.add(2, 3);
        assertEquals("a\nb", model.copy("a b"));
        String cleared = model.insert("a b", "");
        assertEquals(" ", cleared);
        assertEquals("a b", model.pasteOwn(cleared));
    }

    @Test
    void typingJavaBlockOpenerCreatesDelimiterWithCenteredCaretAndMatches() {
        SmartCodeTextArea editor = editor("", 0);
        type(editor, "@->{");
        assertEquals("@->{ }<<", editor.getText());
        assertEquals(4, editor.caret());
        BracketPairs.Pair pair = BracketPairs.activePair(editor.getText(), editor.caret()).orElseThrow();
        assertEquals(3, pair.open());
        assertEquals(5, pair.close());
        List<RichCodeTextArea.Span> spans = editor.spans();
        assertEquals(0, spans.get(0).start(), "@-> gehört zum Delimiter");
        assertEquals(8, spans.get(1).end(), "<< gehört zum Delimiter");
        type(editor, "}");
        assertEquals("@->{ }<<", editor.getText(), "schließende Klammer wird übersprungen");
        assertEquals(6, editor.caret());
    }

    @Test
    void quotesCloseAndRainbowLevelsCycleIgnoringStrings() {
        SmartCodeTextArea editor = editor("", 0);
        type(editor, "\"a(");
        assertEquals("\"a()\"", editor.getText());
        type(editor, ")\"");
        assertEquals("\"a()\"", editor.getText());
        assertEquals(5, editor.caret());

        List<BracketPairs.Pair> pairs = BracketPairs.pairs("f([{(x)}], \")\") // (");
        assertEquals(List.of(0, 1, 2, 3), pairs.stream().map(BracketPairs.Pair::depth).toList());
        List<RichCodeTextArea.Span> spans = BracketPairs.spans("((()))");
        assertEquals(3, spans.stream().map(RichCodeTextArea.Span::colorHex).distinct().count());
    }

    @Test
    void renamingPlaceholderOneUpdatesAllLinkedSpotsAndTabJumpsToTwo() {
        SmartCodeTextArea editor = editor("label a:\n    screen", 19);
        key(editor, GLFW.GLFW_KEY_TAB, 0);
        assertEquals("screen name:", editor.getText().lines().toList().get(1).strip().substring(0, 12));
        assertEquals("name", editor.selectedText());
        type(editor, "inventar");
        assertTrue(editor.getText().contains("    screen inventar:\n        # Screen inventar\n"), editor.getText());
        key(editor, GLFW.GLFW_KEY_BACKSPACE, 0);
        assertTrue(editor.getText().contains("# Screen inventa\n"), "Löschen spiegelt ebenfalls");
        type(editor, "r");
        key(editor, GLFW.GLFW_KEY_TAB, 0);
        assertEquals("Inhalt", editor.selectedText());
        assertEquals(2, editor.snippetSession().activeStop());
    }

    @Test
    void allSnippetTemplatesExpandToParsableScripts() {
        for (String name : SnippetSession.TEMPLATES.keySet()) {
            boolean top = name.equals("screen");
            String head = top ? "" : name.equals("choice") ? "label start:\n    menu:\n        " : "label start:\n    ";
            String text = head + name;
            SnippetSession session = SnippetSession.expand(text, head.length(), text.length(),
                    SnippetSession.TEMPLATES.get(name));
            String source = session.text() + "\nlabel ziel:\n    return\n";
            VJavaParser.parse(Path.of("snippet.vjava"), source);
            assertFalse(session.text().contains("$"), name);
        }
    }
}
