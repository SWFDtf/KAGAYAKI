package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;

/**
 * Prüft, ob die Tastatur {@code W+A+Leertaste+Umschalt} gleichzeitig meldet ({@code #2586}).
 */
public final class KeyRolloverTestWidget {

    private static final int[] KEYS = {
        GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_LEFT_SHIFT
    };

    private final boolean[] green = new boolean[KEYS.length];
    private int best;

    /** Erzeugt den Test. */
    public KeyRolloverTestWidget() {
    }

    /**
     * Übernimmt den Tastaturzustand.
     *
     * @param input Eingabe
     */
    public void observe(InputManager input) {
        Objects.requireNonNull(input, "input");
        int held = 0;
        for (int i = 0; i < KEYS.length; i++) {
            green[i] = input.isKeyDown(KEYS[i]);
            held += green[i] ? 1 : 0;
        }
        best = Math.max(best, held);
    }

    /**
     * Liefert den Zustand eines Felds.
     *
     * @param index 0 = W, 1 = A, 2 = Leertaste, 3 = Umschalt
     * @return ob grün
     */
    public boolean isGreen(int index) {
        return green[index];
    }

    /**
     * Liefert den Hinweis zum Ergebnis.
     *
     * @return Warnung, solange noch nie alle vier zugleich ankamen, sonst leer
     */
    public String warning() {
        return best == KEYS.length ? "" : "Signal fehlt: höchstens " + best + " von 4 Tasten zugleich";
    }
}
