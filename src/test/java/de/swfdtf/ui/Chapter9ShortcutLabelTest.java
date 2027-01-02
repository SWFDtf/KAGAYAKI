package de.swfdtf.ui;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2704}: Tastennamen nach Layout. */
class Chapter9ShortcutLabelTest {

    @Test
    void germanLayoutShowsTheLocalKeyName() {
        assertEquals("Strg+Y", StudioKeymap.displayChord("Ctrl+Z", Locale.GERMANY,
                key -> key == GLFW.GLFW_KEY_Z ? "y" : null));
        assertEquals("Ctrl+Z", StudioKeymap.displayChord("Ctrl+Z", Locale.US, key -> null));
        assertEquals("Strg+Umschalt+P F1", StudioKeymap.displayChord("Ctrl+Shift+P F1", Locale.GERMANY, key -> null));
    }
}
