package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;

/**
 * Einhand-Bedienung ({@code #1907}): {@code Shift}, {@code Ctrl} und {@code Alt} rasten beim Drücken ein und gelten
 * für genau die nächste Taste (erneutes Drücken löst). Die Modifier- und Schnellaktions-Leiste liegt wahlweise
 * links oder rechts.
 */
public final class OneHandedAccessibilityMode {

    /** Registername der Leiste. */
    public static final String BAR_SCREEN_NAME = "__one_handed_bar__";
    private static final float WIDTH = 150.0f;
    private static final float ROW = 44.0f;

    /** Bildschirmseite. */
    public enum Side {
        /** Links. */
        LEFT,
        /** Rechts. */
        RIGHT
    }

    private boolean enabled = true;
    private Side side = Side.RIGHT;
    private int latched;

    /** Erzeugt den aktiven Modus. */
    public OneHandedAccessibilityMode() {
    }

    /**
     * Aktivzustand.
     *
     * @return {@code true}, wenn aktiv
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Schaltet den Modus; Abschalten löst alle Modifier.
     *
     * @param value aktiv
     */
    public void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            latched = 0;
        }
    }

    /**
     * Wählt die Seite der Leiste.
     *
     * @param value Seite
     */
    public void setSide(Side value) {
        side = java.util.Objects.requireNonNull(value, "value");
    }

    /**
     * Eingerastete Modifier.
     *
     * @return GLFW-Maske
     */
    public int latchedMods() {
        return latched;
    }

    /**
     * Rastet eine Modifier-Taste ein oder löst sie.
     *
     * @param key GLFW-Taste
     * @return {@code true}, wenn es eine Modifier-Taste war
     */
    public boolean latch(int key) {
        int bit = switch (key) {
            case GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT -> GLFW.GLFW_MOD_SHIFT;
            case GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL -> GLFW.GLFW_MOD_CONTROL;
            case GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT -> GLFW.GLFW_MOD_ALT;
            default -> 0;
        };
        latched ^= bit;
        return bit != 0;
    }

    /**
     * Verbraucht die eingerasteten Modifier.
     *
     * @param mods tatsächlich gehaltene Modifier
     * @return vereinigte Maske
     */
    public int consume(int mods) {
        int result = mods | latched;
        latched = 0;
        return result;
    }

    /**
     * Erzeugt die Leiste aus Modifier-Tasten und Schnellaktionen.
     *
     * @param actions      Schnellaktionen in Anzeigereihenfolge
     * @param logicalWidth Canvas-Breite
     * @return nicht-modaler Screen
     */
    public Screen createBar(Map<String, Runnable> actions, float logicalWidth) {
        Screen screen = new Screen(BAR_SCREEN_NAME, 550, false);
        Fixed root = new Fixed();
        float x = side == Side.LEFT ? 8.0f : logicalWidth - WIDTH - 8.0f;
        float y = 240.0f;
        for (String name : List.of("Shift", "Ctrl", "Alt")) {
            int key = switch (name) {
                case "Shift" -> GLFW.GLFW_KEY_LEFT_SHIFT;
                case "Ctrl" -> GLFW.GLFW_KEY_LEFT_CONTROL;
                default -> GLFW.GLFW_KEY_LEFT_ALT;
            };
            root.addChildAt(new TextButton(name, () -> latch(key)), x, y, WIDTH, ROW);
            y += ROW + 8.0f;
        }
        for (Map.Entry<String, Runnable> action : actions.entrySet()) {
            root.addChildAt(new TextButton(action.getKey(), action.getValue()), x, y, WIDTH, ROW);
            y += ROW + 8.0f;
        }
        screen.setRoot(root);
        return screen;
    }

    /**
     * Fläche, die die Leiste belegt.
     *
     * @param logicalWidth  Canvas-Breite
     * @param logicalHeight Canvas-Höhe
     * @return Streifen an der gewählten Seite
     */
    public Rect2f barArea(float logicalWidth, float logicalHeight) {
        float x = side == Side.LEFT ? 0.0f : logicalWidth - WIDTH - 16.0f;
        return new Rect2f(x, 0.0f, WIDTH + 16.0f, logicalHeight);
    }
}
