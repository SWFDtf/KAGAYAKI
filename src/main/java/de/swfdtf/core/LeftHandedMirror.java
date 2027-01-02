package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Spiegelt Belegungen für Linkshänder: WASD und Pfeile, Maus links/rechts, linker und rechter Stick
 * ({@code #2508}). Die Touch-Bedienelemente spiegelt {@code ui.VirtualTouchOverlay.setLeftHandedMode}.
 */
public final class LeftHandedMirror {

    private static final Map<String, String> PAIRS = pairs();

    private LeftHandedMirror() {
    }

    /**
     * Spiegelt ein Steuerelement; doppeltes Spiegeln ergibt wieder das Original.
     *
     * @param controlId ID wie in {@link InputActionStack}
     * @return Gegenstück oder die ID selbst
     */
    public static String mirrorControl(String controlId) {
        Objects.requireNonNull(controlId, "controlId");
        return PAIRS.getOrDefault(controlId, controlId);
    }

    /**
     * Spiegelt alle Belegungen eines Action-Sets.
     *
     * @param set Ausgangs-Set
     * @return gespiegeltes Set mit gleichem Namen, Rang und Verhalten
     */
    public static InputActionSet mirror(InputActionSet set) {
        Map<String, List<String>> mirrored = new LinkedHashMap<>();
        set.bindings().forEach((action, controls) ->
                mirrored.put(action, controls.stream().map(LeftHandedMirror::mirrorControl).toList()));
        return new InputActionSet(set.name(), set.priority(), mirrored, set.consumesInput(), set.blocking());
    }

    private static Map<String, String> pairs() {
        Map<String, String> map = new LinkedHashMap<>();
        pair(map, InputActionStack.key(GLFW.GLFW_KEY_W), InputActionStack.key(GLFW.GLFW_KEY_UP));
        pair(map, InputActionStack.key(GLFW.GLFW_KEY_A), InputActionStack.key(GLFW.GLFW_KEY_LEFT));
        pair(map, InputActionStack.key(GLFW.GLFW_KEY_S), InputActionStack.key(GLFW.GLFW_KEY_DOWN));
        pair(map, InputActionStack.key(GLFW.GLFW_KEY_D), InputActionStack.key(GLFW.GLFW_KEY_RIGHT));
        pair(map, InputActionStack.mouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT),
                InputActionStack.mouseButton(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
        pair(map, InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X),
                InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X));
        pair(map, InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y),
                InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y));
        for (String half : new String[] {"axis+:", "axis-:"}) {
            pair(map, half + GLFW.GLFW_GAMEPAD_AXIS_LEFT_X, half + GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X);
            pair(map, half + GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y, half + GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y);
        }
        return Map.copyOf(map);
    }

    private static void pair(Map<String, String> map, String a, String b) {
        map.put(a, b);
        map.put(b, a);
    }
}
