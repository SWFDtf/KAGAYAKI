package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.Objects;

/**
 * Übersetzt einen Browser-Gamepad mit Standard-Belegung in den {@link InputManager} ({@code #2484}).
 */
public final class W3cGamepadBridge {

    private static final int[] BUTTONS = {
        GLFW.GLFW_GAMEPAD_BUTTON_A, GLFW.GLFW_GAMEPAD_BUTTON_B, GLFW.GLFW_GAMEPAD_BUTTON_X,
        GLFW.GLFW_GAMEPAD_BUTTON_Y, GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER, GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER,
        -1, -1, GLFW.GLFW_GAMEPAD_BUTTON_BACK, GLFW.GLFW_GAMEPAD_BUTTON_START,
        GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB, GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB,
        GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN,
        GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT,
        GLFW.GLFW_GAMEPAD_BUTTON_GUIDE
    };

    private W3cGamepadBridge() {
    }

    /**
     * Übernimmt einen Frame.
     *
     * @param input   Eingabezustand
     * @param slot    Controller-Platz
     * @param pressed {@code buttons[i].pressed}
     * @param values  {@code buttons[i].value}; Plätze 6 und 7 sind die Trigger
     * @param axes    vier Stick-Achsen
     */
    public static void apply(InputManager input, int slot, boolean[] pressed, float[] values, float[] axes) {
        Objects.requireNonNull(input, "input");
        boolean[] buttons = new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1];
        for (int i = 0; i < Math.min(pressed.length, BUTTONS.length); i++) {
            if (BUTTONS[i] >= 0) {
                buttons[BUTTONS[i]] = pressed[i];
            }
        }
        float[] glfw = new float[GLFW.GLFW_GAMEPAD_AXIS_LAST + 1];
        System.arraycopy(axes, 0, glfw, 0, Math.min(4, axes.length));
        glfw[GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER] = values.length > 6 ? values[6] * 2.0f - 1.0f : -1.0f;
        glfw[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER] = values.length > 7 ? values[7] * 2.0f - 1.0f : -1.0f;
        input.updateGamepadState(slot, true, buttons, glfw);
    }
}
