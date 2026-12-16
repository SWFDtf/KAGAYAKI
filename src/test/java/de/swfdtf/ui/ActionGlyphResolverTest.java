package de.swfdtf.ui;

import de.swfdtf.core.InputActionSet;
import de.swfdtf.core.InputActionStack;
import de.swfdtf.core.InputDeviceAndAccessibilityServices.ControllerGlyphStyle;
import de.swfdtf.core.InputDeviceAndAccessibilityServices.GamepadDeviceProfiles;
import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.ui.ActionGlyphResolver.DeviceFamily;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #2442}: Gerätewechsel Tastatur -> DualSense aktualisiert alle sichtbaren Tags im nächsten Frame. */
class ActionGlyphResolverTest {

    private static InputActionStack gameplayStack() {
        InputActionStack stack = new InputActionStack();
        stack.pushSet(InputActionSet.builder("gameplay")
                .bind("interact", InputActionStack.key(GLFW.GLFW_KEY_E),
                        InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_A), "touch:tap")
                .bind("shoot", InputActionStack.mouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT),
                        InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER))
                .bind("grapple", InputActionStack.key(GLFW.GLFW_KEY_Q), "pad:l4")
                .bind("sprint", "hold:key:" + GLFW.GLFW_KEY_SPACE)
                .build());
        return stack;
    }

    @Test
    void tokensFollowTheLastUsedDeviceAndTheActiveActionSet() {
        ActionGlyphResolver r = new ActionGlyphResolver(gameplayStack());
        assertEquals("[E]", r.resolve("interact").orElseThrow().tag());
        assertEquals("[LMB]", r.resolve("shoot").orElseThrow().tag());
        assertEquals("[Hold Space]", r.resolve("sprint").orElseThrow().tag());
        assertTrue(r.resolve("sprint").orElseThrow().hold());

        r.setGamepadStyle(ControllerGlyphStyle.XBOX);
        r.noteGamepad();
        assertEquals("[A]", r.resolve("interact").orElseThrow().tag());
        assertEquals("[RT]", r.resolve("shoot").orElseThrow().tag());

        r.setGamepadStyle(ControllerGlyphStyle.PLAYSTATION);
        assertEquals(DeviceFamily.PLAYSTATION, r.activeDevice());
        assertEquals("[Cross]", r.resolve("interact").orElseThrow().tag());
        assertEquals("[R2]", r.resolve("shoot").orElseThrow().tag());

        r.setGamepadFamily(DeviceFamily.STEAM_DECK);
        assertEquals("[L4]", r.resolve("grapple").orElseThrow().tag());
        assertEquals("[R2]", r.resolve("shoot").orElseThrow().tag());

        r.noteTouch();
        assertEquals("[Touch]", r.resolve("interact").orElseThrow().tag());
        assertTrue(r.resolve("shoot").isEmpty(), "keine Touch-Bindung");
        assertEquals("glyph/touch/touch", r.resolve("interact").orElseThrow().atlasId());
        assertEquals("Press [Touch]; [shoot]", r.expand("Press {action:interact}; {action:shoot}", false));
    }

    @Test
    void deviceSwitchRefreshesEveryVisibleActionTagInTheNextFrame() {
        ActionGlyphResolver resolver = new ActionGlyphResolver(gameplayStack());
        ScreenManager sm = new ScreenManager();
        sm.setActionGlyphResolver(resolver);

        TextWidget hint = new TextWidget("Press {action:interact} to talk");
        TextWidget typed = new TextWidget("Hold {action:sprint}, then {action:interact}.");
        typed.setTypewriterCps(1000.0f);
        TextWidget plain = new TextWidget("No tag here");
        VBox box = new VBox();
        box.addChild(hint);
        box.addChild(typed);
        box.addChild(plain);
        Screen first = new Screen("hud_a");
        first.setRoot(box);
        TextWidget second = new TextWidget("Second box: {action:interact}");
        Screen other = new Screen("hud_b");
        other.setRoot(second);
        sm.showScreen(first);
        sm.showScreen(other);

        InputManager input = new InputManager();
        input.onKey(GLFW.GLFW_KEY_E, 0, GLFW.GLFW_PRESS, 0);
        sm.update(0.016, input);
        assertEquals(DeviceFamily.KEYBOARD_MOUSE, resolver.activeDevice());
        assertEquals("Press [E] to talk", hint.getText());
        assertEquals("Second box: [E]", second.getText());
        assertEquals("Hold {action:sprint}, then {action:interact}.".replace("{action:sprint}", "[Hold Space]")
                .replace("{action:interact}", "[E]"), typed.getText());
        assertEquals("Press {action:interact} to talk", hint.getSourceText());

        // Wechsel zu DualSense (Sony VID 0x054C): erster Gamepad-Frame
        resolver.setGamepadStyle(
                GamepadDeviceProfiles.detectGlyphStyle(0x054C, 0x0CE6, "DualSense Wireless Controller"));
        input.onKey(GLFW.GLFW_KEY_E, 0, GLFW.GLFW_RELEASE, 0);
        input.endFrame();
        boolean[] buttons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_A] = true;
        input.updateGamepadState(0, true, buttons, new float[InputManager.GAMEPAD_AXIS_COUNT]);
        int before = resolver.revision();
        sm.update(0.016, input);

        assertEquals(DeviceFamily.PLAYSTATION, resolver.activeDevice());
        assertTrue(resolver.revision() > before);
        assertEquals("Press [Cross] to talk", hint.getText());
        assertEquals("Second box: [Cross]", second.getText());
        assertTrue(typed.getText().contains("[Cross]"));
        assertFalse(typed.getText().contains("[Hold Space]"),
                "Halten ist auf dem Pad nicht gebunden: " + typed.getText());
        assertEquals("No tag here", plain.getText());
        // Klammern gehen als Literal durch den Tag-Parser (kein [variable]-Interpolieren).
        assertEquals("Press [Cross] to talk",
                TextTagParser.parse(resolver.expand("Press {action:interact} to talk", true)).plainText());

        // Rückwechsel zur Tastatur im nächsten Frame
        input.endFrame();
        input.onKey(GLFW.GLFW_KEY_SPACE, 0, GLFW.GLFW_PRESS, 0);
        sm.update(0.016, input);
        assertEquals("Press [E] to talk", hint.getText());
        assertEquals("Second box: [E]", second.getText());
    }

    @Test
    void switchingTheActionSetUpdatesTagsInTheNextFrame() {
        InputActionStack stack = gameplayStack();
        ActionGlyphResolver resolver = new ActionGlyphResolver(stack);
        ScreenManager sm = new ScreenManager();
        sm.setActionGlyphResolver(resolver);
        TextWidget hint = new TextWidget("{action:interact}");
        Screen screen = new Screen("hud");
        screen.setRoot(hint);
        sm.showScreen(screen);
        InputManager input = new InputManager();
        sm.update(0.016, input);
        assertEquals("[E]", hint.getText());

        stack.pushSet(InputActionSet.builder("dialog").priority(10)
                .bind("interact", InputActionStack.key(GLFW.GLFW_KEY_ENTER)).build());
        sm.update(0.016, input);
        assertEquals("[Enter]", hint.getText());
        stack.removeSet("dialog");
        sm.update(0.016, input);
        assertEquals("[E]", hint.getText());
    }
}
