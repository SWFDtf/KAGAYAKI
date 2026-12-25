package de.swfdtf.ui;

import de.swfdtf.core.InputActionSet;
import de.swfdtf.core.InputActionStack;
import de.swfdtf.graphics.SceneLayer;
import org.lwjgl.glfw.GLFW;

/**
 * Tastensymbol-Leiste für das Gamepad am oberen Rand. Die {@code {action:…}}-Tags löst der
 * {@link ActionGlyphResolver} passend zum Controller auf; sichtbar nur, solange ein Gamepad benutzt wird.
 */
public final class GamepadHintScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "gamepad_hint";

    private static final String PLAY_HINT = "{action:Advance} Next   {action:History} History   "
            + "{action:Auto} Auto   {action:QuickSave} Q.Save   {action:QuickLoad} Q.Load   "
            + "{action:Save} Save   {action:Menu} Menu";
    private static final String MENU_HINT = "{action:Advance} Select   {action:Cancel} Back";

    private static final String WALK_HINT = "{action:interact} Interact   {action:MenuMode} Menu mode   "
            + "{action:History} History   {action:Menu} Menu";
    private static final String WALK_MENU_HINT = "MENU MODE (movement locked)   Stick/D-Pad choose   "
            + "{action:Advance} Select   {action:Cancel} or {action:MenuMode} Walk";

    private final TextWidget label;
    private String shown = PLAY_HINT;

    /** Erzeugt die Leiste (verdeckt keine Eingaben). */
    public GamepadHintScreen() {
        super(SCREEN_NAME, SceneLayer.Z_TOAST - 10, false);
        this.label = UiMediaSupport.createMutedText(PLAY_HINT, 18.0f);
        Fixed root = new Fixed();
        root.setPadding(16.0f, 8.0f);
        root.addChild(label);
        root.setChildAlignment(label, new Fixed.AlignmentSpec(0.0f, 0.0f, 0.5f, 0.0f, false, false, true, true));
        setRoot(root);
    }

    /**
     * Liefert die Gamepad-Belegung des Spiels als Action-Set-Stapel für die Symbolauflösung.
     *
     * @return Stapel mit einem Set
     */
    public static InputActionStack padActions() {
        InputActionStack stack = new InputActionStack();
        stack.pushSet(InputActionSet.builder("game_pad")
                .bind("Advance", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_A))
                .bind("Cancel", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_B))
                .bind("History", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_Y))
                .bind("Auto", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_X))
                .bind("QuickSave", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER))
                .bind("QuickLoad", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER))
                .bind("Save", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_BACK))
                .bind("Menu", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_START))
                .bind("MenuMode", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB))
                .bind("interact", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_A),
                        InputActionStack.key(GLFW.GLFW_KEY_E))
                .build());
        return stack;
    }

    /**
     * Waehlt den Hinweis passend zur Lage.
     *
     * @param modal    ein modaler Screen ist offen
     * @param walking  die Figur der 3D-Welt wird gesteuert
     * @param menuMode Menuemodus der 3D-Welt
     * @param stage    eine 3D-Buehne steht (X schaltet dann nicht Auto)
     */
    void showHint(boolean modal, boolean walking, boolean menuMode, boolean stage) {
        String text = menuMode && !modal ? WALK_MENU_HINT : walking ? WALK_HINT
                : modal || stage ? MENU_HINT : PLAY_HINT;
        if (!text.equals(shown)) {
            shown = text;
            label.setText(text);
        }
    }
}
