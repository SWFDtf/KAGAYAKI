package de.swfdtf.ui;

import org.lwjgl.glfw.GLFW;

/**
 * Merkt die letzte Eingabeart für {@code :focus-visible} ({@code #1861}): Tab, Pfeiltasten und Gamepad-Navigation
 * zeigen den Fokus, ein Mausklick blendet ihn aus. Gemeldet wird vom {@link ScreenManager}.
 */
public final class InputModality {

    private static boolean keyboard;

    private InputModality() {
    }

    /**
     * Liefert, ob zuletzt per Tastatur oder Gamepad navigiert wurde.
     *
     * @return {@code true} bei Tastatur-/Gamepad-Navigation
     */
    public static boolean keyboardNavigation() {
        return keyboard;
    }

    /** Meldet eine Zeigereingabe. */
    public static void pointerUsed() {
        keyboard = false;
    }

    /** Meldet eine Gamepad-Navigation. */
    public static void navigationUsed() {
        keyboard = true;
    }

    /**
     * Meldet eine Taste; nur Navigationstasten schalten auf Tastaturbedienung.
     *
     * @param key GLFW-Tastencode
     */
    public static void keyUsed(int key) {
        if (key == GLFW.GLFW_KEY_TAB || key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN
                || key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            keyboard = true;
        }
    }
}
