package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Vim-/Emacs-Belegung {@code #1362}. */
class EditorKeymapTest {

    private static RichCodeTextArea editor(String text) {
        RichCodeTextArea editor = new RichCodeTextArea();
        editor.layout(new Rect2f(0, 0, 600, 400));
        editor.setFocused(true);
        editor.setText(text);
        return editor;
    }

    /** Wie GLFW: erst der Tastendruck, dann bei druckbaren Zeichen das Zeichen. */
    private static void type(RichCodeTextArea editor, String keys) {
        for (char c : keys.toCharArray()) {
            editor.dispatchKeyPressed(Character.toUpperCase(c), Character.isUpperCase(c) ? GLFW.GLFW_MOD_SHIFT : 0);
            editor.dispatchCharTyped(c);
        }
    }

    private static void key(RichCodeTextArea editor, int key, int mods) {
        editor.dispatchKeyPressed(key, mods);
    }

    @Test
    void changeInnerQuotesReplacesExactlyTheString() {
        RichCodeTextArea editor = editor("e \"alt, text\" with x\n\"bleibt\"\n");
        EditorKeymap vim = EditorKeymap.install(editor, EditorKeymap.Style.VIM);
        type(editor, "ci\"Hello");
        key(editor, GLFW.GLFW_KEY_ESCAPE, 0);
        assertEquals("e \"Hello\" with x\n\"bleibt\"\n", editor.getText());
        assertEquals(EditorKeymap.Mode.NORMAL, vim.mode());
        type(editor, "u");
        assertEquals("e \"alt, text\" with x\n\"bleibt\"\n", editor.getText(), "eine Änderung, ein Undo");
    }

    @Test
    void visualModeExCommandsAndMotions() {
        RichCodeTextArea editor = editor("foo bar\nfoo foo\n");
        EditorKeymap vim = EditorKeymap.install(editor, EditorKeymap.Style.VIM);
        type(editor, ":%s/foo/x/g");
        key(editor, GLFW.GLFW_KEY_ENTER, 0);
        assertEquals("x bar\nx x\n", editor.getText());
        editor.setSelection(0, 0);
        type(editor, "wvlld");
        assertEquals("x \nx x\n", editor.getText());
        type(editor, "jdd");
        assertEquals("x \n", editor.getText());
        boolean[] written = new boolean[1];
        vim.onWrite(() -> written[0] = true);
        type(editor, ":w");
        key(editor, GLFW.GLFW_KEY_ENTER, 0);
        assertEquals(true, written[0]);
    }

    @Test
    void emacsMovementsAndPerProfileChoice(@TempDir Path dir) throws IOException {
        RichCodeTextArea editor = editor("abc def\nghi\n");
        EditorKeymap.install(editor, EditorKeymap.Style.EMACS);
        editor.setSelection(0, 0);
        key(editor, GLFW.GLFW_KEY_E, GLFW.GLFW_MOD_CONTROL);
        assertEquals(7, editor.caret());
        key(editor, GLFW.GLFW_KEY_A, GLFW.GLFW_MOD_CONTROL);
        key(editor, GLFW.GLFW_KEY_F, GLFW.GLFW_MOD_ALT);
        editor.dispatchCharTyped('ƒ');
        assertEquals(3, editor.caret());
        key(editor, GLFW.GLFW_KEY_K, GLFW.GLFW_MOD_CONTROL);
        assertEquals("abc\nghi\n", editor.getText());
        type(editor, "z");
        assertEquals("abcz\nghi\n", editor.getText(), "normale Eingabe bleibt");

        Path file = dir.resolve("keymaps.json");
        EditorKeymap.saveStyle(file, "anna", EditorKeymap.Style.VIM);
        assertEquals(EditorKeymap.Style.VIM, EditorKeymap.loadStyle(file, "anna"));
        assertEquals(EditorKeymap.Style.DEFAULT, EditorKeymap.loadStyle(file, "ben"));
    }
}
