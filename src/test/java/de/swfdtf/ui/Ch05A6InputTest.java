package de.swfdtf.ui;

import de.swfdtf.core.InputActionStack;
import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.MsdfGlyphGenerator;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1941}, {@code #1950} und {@code #1953}. */
class Ch05A6InputTest {

    private static InputManager padInput(float leftX, float rightY, int button) {
        InputManager input = new InputManager();
        input.setVirtualGamepadSlot(0, true);
        boolean[] buttons = new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1];
        if (button >= 0) {
            buttons[button] = true;
        }
        float[] axes = new float[GLFW.GLFW_GAMEPAD_AXIS_LAST + 1];
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_X] = leftX;
        axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y] = rightY;
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER] = -1.0f;
        axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER] = -1.0f;
        input.updateGamepadState(0, true, buttons, axes);
        return input;
    }

    @Test
    void interactResolvesOnAllFiveHardwareFamiliesDependingOnTheLastInput() {
        ActionGlyphResolver resolver = new ActionGlyphResolver(GamepadHintScreen.padActions());
        TextWidget prompt = new TextWidget("{btn:interact}").setActionGlyphResolver(resolver);
        List<String> shown = new ArrayList<>();
        resolver.noteKeyboardMouse();
        shown.add(resolver.expand("{btn:interact}", false));
        for (String name : List.of("Xbox Wireless Controller", "DualSense Wireless Controller",
                "Nintendo Switch Pro Controller", "Steam Deck Controller")) {
            resolver.setGamepadName(name);
            resolver.observe(padInput(0.0f, 0.0f, GLFW.GLFW_GAMEPAD_BUTTON_A));
            shown.add(resolver.expand("{btn:interact}", false));
        }
        assertEquals(List.of("[E]", "[A]", "[Cross]", "[B]", "[A]"), shown);
        assertEquals(ActionGlyphResolver.DeviceFamily.STEAM_DECK, resolver.activeDevice());
        prompt.update(0.016);
        assertEquals("[A]", prompt.getText());
    }

    @Test
    void atlasHasADistinctVectorSymbolForEveryResolvableControl() {
        ControllerGlyphAtlas atlas = new ControllerGlyphAtlas();
        List<String> controls = new ArrayList<>();
        for (int b = 0; b <= GLFW.GLFW_GAMEPAD_BUTTON_LAST; b++) {
            controls.add(InputActionStack.gamepadButton(b));
        }
        for (int a = 0; a <= GLFW.GLFW_GAMEPAD_AXIS_LAST; a++) {
            controls.add("axis:" + a);
        }
        for (int m = 0; m < 5; m++) {
            controls.add("mouse:" + m);
        }
        for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST; key += 1) {
            controls.add(InputActionStack.key(key));
        }
        int generated = 0;
        for (ActionGlyphResolver.DeviceFamily family : ActionGlyphResolver.DeviceFamily.values()) {
            for (String control : controls) {
                var glyph = ActionGlyphResolver.glyphFor("a", control, family);
                if (glyph.isPresent()) {
                    assertTrue(!ControllerGlyphAtlas.outline(glyph.get()).isEmpty(), glyph.get().atlasId());
                    if (family.isGamepad() || control.startsWith("mouse:")) {
                        assertTrue(atlas.bitmap(glyph.get()).width() > 0, glyph.get().atlasId());
                    }
                    generated++;
                }
            }
        }
        assertTrue(generated > 100);
        for (ActionGlyphResolver.DeviceFamily family : ActionGlyphResolver.DeviceFamily.values()) {
            Map<String, String> labelById = new HashMap<>();
            for (String control : controls) {
                ActionGlyphResolver.glyphFor("a", control, family).ifPresent(glyph -> {
                    String previous = labelById.put(glyph.atlasId(), glyph.label());
                    assertTrue(previous == null || previous.equalsIgnoreCase(glyph.label()),
                            glyph.atlasId() + ": " + previous + " / " + glyph.label());
                });
            }
        }
        var plus = ActionGlyphResolver.glyphFor("a", InputActionStack.gamepadButton(
                GLFW.GLFW_GAMEPAD_BUTTON_START), ActionGlyphResolver.DeviceFamily.NINTENDO).orElseThrow();
        var minus = ActionGlyphResolver.glyphFor("a", InputActionStack.gamepadButton(
                GLFW.GLFW_GAMEPAD_BUTTON_BACK), ActionGlyphResolver.DeviceFamily.NINTENDO).orElseThrow();
        assertTrue(!plus.atlasId().equals(minus.atlasId()), plus.atlasId());
        var circle = ActionGlyphResolver.glyphFor("a", InputActionStack.gamepadButton(
                GLFW.GLFW_GAMEPAD_BUTTON_B), ActionGlyphResolver.DeviceFamily.PLAYSTATION).orElseThrow();
        MsdfGlyphGenerator.MsdfBitmap bitmap = atlas.bitmap(circle);
        double ring = distance(bitmap, 315, 500);
        double centre = distance(bitmap, 500, 500);
        assertTrue(ring > 0 && centre < 0, "Ring gefüllt, Mitte leer: " + ring + "/" + centre);
    }

    private static double distance(MsdfGlyphGenerator.MsdfBitmap bitmap, int x, int y) {
        return bitmap.medianDistance((x + bitmap.translateX()) * bitmap.scale(),
                (y + bitmap.translateY()) * bitmap.scale());
    }

    private static Screen bound(String name, int z, boolean modal, int mods) {
        Screen screen = new Screen(name, z, modal);
        screen.addKeyBinding(GLFW.GLFW_KEY_S, mods, () -> { });
        return screen;
    }

    @Test
    void duplicateCtrlSOnTwoActiveLayersIsReportedExactly() {
        ScreenManager manager = new ScreenManager();
        manager.showScreen(bound("hud", 1, false, GLFW.GLFW_MOD_CONTROL));
        manager.showScreen(bound("quick_menu", 2, false, GLFW.GLFW_MOD_CONTROL));
        assertEquals(List.of(new ShortcutCollisionAuditor.Conflict("Ctrl+S", "quick_menu", "hud")),
                ShortcutCollisionAuditor.audit(manager, List.of()));
        ScreenManager nested = new ScreenManager();
        nested.showScreen(bound("low", 1, false, GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SHIFT));
        nested.showScreen(bound("high", 2, false, GLFW.GLFW_MOD_CONTROL));
        assertEquals("Ctrl+Shift+S: high <-> low",
                ShortcutCollisionAuditor.audit(nested, List.of()).get(0).toString());
        manager.showScreen(bound("dialog", 3, true, GLFW.GLFW_MOD_SHIFT));
        assertEquals(List.of(), ShortcutCollisionAuditor.audit(manager, List.of()));
        assertEquals("Shift+S: dialog <-> studio", ShortcutCollisionAuditor.audit(manager, List.of(
                new ShortcutCollisionAuditor.Layer("studio", List.of(
                        new ShortcutCollisionAuditor.Binding(GLFW.GLFW_KEY_S, GLFW.GLFW_MOD_SHIFT)))))
                .get(0).toString());
    }

    @Test
    void bothSticksScrollTheCardWithoutLeavingTheSlot() {
        DualStickInventoryMode mode = new DualStickInventoryMode(4, 3, 64.0f,
                item -> "Zeile\n".repeat(60));
        mode.grid().place(new InventoryMatrixWidget.Item("Schwert", "weapon", 1, 1, 1, 1), 1, 0);
        Fixed root = new Fixed();
        root.addChildAt(mode, 0.0f, 0.0f, 600.0f, 192.0f);
        Screen screen = new Screen("inventory", 5, true);
        screen.setRoot(root);
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        manager.cycleFocus(screen, false);
        assertEquals(mode, manager.getFocusedNode());

        manager.update(0.5, padInput(1.0f, 0.0f, -1));
        assertEquals(1, mode.selectedColumn());
        assertTrue(mode.infoCard().getMaxScrollY() > 0.0f);

        InputManager both = padInput(1.0f, 1.0f, -1);
        for (int i = 0; i < 30; i++) {
            manager.update(0.05, both);
        }
        assertTrue(mode.infoCard().getScrollY() > 0.0f);
        assertEquals(1, mode.selectedColumn());
        assertEquals(0, mode.selectedRow());
        assertEquals(mode, manager.getFocusedNode());
    }
}
