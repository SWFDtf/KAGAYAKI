package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fokus-Käfig {@code #1841}. */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class FocusTrapContainerTest {

    private final List<TextButton> outside = new ArrayList<>();
    private final List<TextButton> inside = new ArrayList<>();
    private final FocusTrapContainer trap = new FocusTrapContainer();

    private Screen screen(boolean modal) {
        VBox root = new VBox();
        VBox modalBody = new VBox();
        outside.add(new TextButton("before", () -> { }));
        for (int i = 0; i < 3; i++) {
            inside.add(new TextButton("in" + i, () -> { }));
            modalBody.addChild(inside.get(i));
        }
        outside.add(new TextButton("after", () -> { }));
        trap.addChild(modalBody);
        root.addChild(outside.get(0));
        root.addChild(trap);
        root.addChild(outside.get(1));
        Screen screen = new Screen("dialog", 10, modal);
        screen.setRoot(root);
        return screen;
    }

    @Test
    void fiftyTabEventsNeverLeaveTheModalSubtree() {
        ScreenManager manager = new ScreenManager();
        trap.setTrapActive(false);
        manager.showScreen(screen(true));
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, 0);
        assertEquals(outside.get(0), manager.getFocusedNode(), "Ausgangslage: Fokus außerhalb");
        trap.setTrapActive(true);

        for (int mods : new int[] {0, GLFW.GLFW_MOD_SHIFT}) {
            Set<UiNode> visited = new HashSet<>();
            for (int i = 0; i < 50; i++) {
                manager.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, mods);
                assertTrue(inside.contains(manager.getFocusedNode()), "Tab " + i + " mods " + mods);
                visited.add(manager.getFocusedNode());
            }
            assertEquals(3, visited.size(), "alle Elemente im Käfig erreichbar");
        }
        for (int key : new int[] {GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT}) {
            for (int i = 0; i < 8; i++) {
                manager.dispatchKeyPressed(key, 0);
                assertTrue(inside.contains(manager.getFocusedNode()), "Pfeil " + key);
            }
        }
    }

    @Test
    void popoverInNonModalScreenTrapsGamepadEvenBelowOtherScreens() {
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen(false));
        Screen hud = new Screen("hud", 20, false);
        VBox hudRoot = new VBox();
        hudRoot.addChild(new TextButton("hud", () -> { }));
        hud.setRoot(hudRoot);
        manager.showScreen(hud);
        InputManager input = new InputManager();
        int[] dpad = {
            GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP,
            GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT,
        };
        Set<UiNode> visited = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            boolean[] buttons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
            buttons[dpad[i % 10 < 5 ? 0 : i % dpad.length]] = true;
            input.updateGamepadState(0, true, buttons, new float[InputManager.GAMEPAD_AXIS_COUNT]);
            manager.update(0.016, input);
            input.endFrame();
            assertTrue(inside.contains(manager.getFocusedNode()), "D-Pad " + i);
            visited.add(manager.getFocusedNode());
            input.updateGamepadState(0, true, new boolean[InputManager.GAMEPAD_BUTTON_COUNT],
                    new float[InputManager.GAMEPAD_AXIS_COUNT]);
            manager.update(0.016, input);
            input.endFrame();
        }
        assertTrue(visited.size() > 1);

        trap.setVisible(false);
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, 0);
        assertTrue(!inside.contains(manager.getFocusedNode()), "geschlossenes Popover gibt den Fokus frei");
    }
}
