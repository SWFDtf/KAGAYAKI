package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Radialmenü {@code #1838}. */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class RadialMenuWidgetTest {

    private static RadialMenuWidget menu(List<String> fired) {
        List<RadialMenuWidget.Item> items = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            String label = "s" + i;
            items.add(new RadialMenuWidget.Item(label, () -> fired.add(label), List.of()));
        }
        RadialMenuWidget menu = new RadialMenuWidget(items);
        menu.layout(new Rect2f(0.0f, 0.0f, 600.0f, 600.0f));
        menu.open();
        return menu;
    }

    private static void stick(RadialMenuWidget menu, double degrees, double magnitude) {
        double rad = Math.toRadians(degrees);
        menu.applyStick((float) (Math.sin(rad) * magnitude), (float) (-Math.cos(rad) * magnitude));
    }

    @Test
    void hysteresisHoldsSelectionUnderJitterAtEveryBoundary() {
        RadialMenuWidget menu = menu(new ArrayList<>());
        Random random = new Random(1838L);
        for (int sector = 0; sector < 12; sector++) {
            double boundary = sector * 30.0 + 15.0;
            for (int side : new int[] {sector, (sector + 1) % 12}) {
                menu.open();
                stick(menu, side * 30.0, 0.9);
                assertEquals(side, menu.getSelectedIndex());
                for (int i = 0; i < 500; i++) {
                    stick(menu, boundary + random.nextDouble() * 7.8 - 3.9, 0.5 + random.nextDouble() * 0.5);
                    assertEquals(side, menu.getSelectedIndex(), "Grenze " + boundary);
                }
            }
            menu.open();
            stick(menu, sector * 30.0, 0.9);
            stick(menu, boundary + 4.5, 0.9);
            assertEquals((sector + 1) % 12, menu.getSelectedIndex(), "jenseits der Hysterese");
            stick(menu, boundary - 4.5, 0.9);
            assertEquals(sector, menu.getSelectedIndex());
        }
    }

    @Test
    void deadZoneIsConfigurableAndIgnoresJitter() {
        RadialMenuWidget menu = menu(new ArrayList<>());
        Random random = new Random(7L);
        for (int i = 0; i < 500; i++) {
            stick(menu, random.nextDouble() * 360.0, random.nextDouble() * 0.34);
        }
        assertEquals(-1, menu.getSelectedIndex());
        stick(menu, 90.0, 0.8);
        for (int i = 0; i < 500; i++) {
            stick(menu, random.nextDouble() * 360.0, random.nextDouble() * 0.34);
        }
        assertEquals(3, menu.getSelectedIndex());
        menu.setDeadZone(0.6f);
        stick(menu, 270.0, 0.5);
        assertEquals(3, menu.getSelectedIndex());
        menu.setDeadZone(0.2f);
        stick(menu, 270.0, 0.5);
        assertEquals(9, menu.getSelectedIndex());
    }

    @Test
    void gamepadMouseSubmenuAndSlowMotion() {
        List<String> fired = new ArrayList<>();
        RadialMenuWidget.Item leaf = new RadialMenuWidget.Item("leaf", () -> fired.add("leaf"), List.of());
        RadialMenuWidget menu = new RadialMenuWidget(List.of(
                new RadialMenuWidget.Item("sub", null, List.of(leaf, leaf, leaf, leaf)),
                new RadialMenuWidget.Item("other", () -> fired.add("other"), List.of())));
        menu.layout(new Rect2f(0.0f, 0.0f, 600.0f, 600.0f));
        menu.open();
        for (int i = 0; i < 120; i++) {
            menu.update(1.0 / 60.0);
        }
        assertEquals(0.2f, menu.getTimeScale(), 0.01f);

        InputManager input = new InputManager();
        float[] axes = new float[InputManager.GAMEPAD_AXIS_COUNT];
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y] = -1.0f;
        boolean[] buttons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_A] = true;
        input.updateGamepadState(0, true, buttons, axes);
        menu.pollGamepad(input);
        assertEquals(1, menu.getDepth(), "Untermenü-Ring geöffnet");

        menu.dispatchMouseMove(450.0f, 300.0f);
        assertEquals(1, menu.getSelectedIndex(), "Maus rechts = Sektor 1 von 4");
        menu.dispatchMouseDown(450.0f, 300.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(List.of("leaf"), fired);
        assertFalse(menu.isOpen());
        for (int i = 0; i < 120; i++) {
            menu.update(1.0 / 60.0);
        }
        assertTrue(menu.getTimeScale() > 0.99f);
    }
}
