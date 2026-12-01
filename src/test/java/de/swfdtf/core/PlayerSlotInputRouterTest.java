package de.swfdtf.core;

import de.swfdtf.core.PlayerSlotInputRouter.GamepadDevice;
import de.swfdtf.core.PlayerSlotInputRouter.InputContext;
import de.swfdtf.core.PlayerSlotInputRouter.KeyboardZoneDevice;
import de.swfdtf.core.PlayerSlotInputRouter.PlayerId;
import de.swfdtf.core.PlayerSlotInputRouter.SlotEvent;
import de.swfdtf.core.PlayerSlotInputRouter.SlotEventKind;
import de.swfdtf.core.PlayerSlotInputRouter.TouchProfileDevice;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link PlayerSlotInputRouter} ({@code #2441}).
 */
class PlayerSlotInputRouterTest {

    private static InputActionSet gameplaySet() {
        return InputActionSet.builder("gameplay")
                .bind("jump", InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_A), "confirm")
                .bind("move_right", "axis+:" + GLFW.GLFW_GAMEPAD_AXIS_LEFT_X, "move_right")
                .build();
    }

    @Test
    void simultaneousStartOnTwoControllersAssignsIsolatedPlayer1AndPlayer2Contexts() {
        PlayerSlotInputRouter router = new PlayerSlotInputRouter();
        router.setDefaultActionSetSupplier(PlayerSlotInputRouterTest::gameplaySet);

        InputManager input = new InputManager();
        input.beginFrame();

        boolean[] pad0Start = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        boolean[] pad1Start = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        pad0Start[GLFW.GLFW_GAMEPAD_BUTTON_START] = true;
        pad1Start[GLFW.GLFW_GAMEPAD_BUTTON_START] = true;
        input.updateGamepadState(0, true, pad0Start, new float[InputManager.GAMEPAD_AXIS_COUNT]);
        input.updateGamepadState(1, true, pad1Start, new float[InputManager.GAMEPAD_AXIS_COUNT]);

        List<PlayerId> joined = router.pollLobbyJoin(input);
        assertEquals(List.of(PlayerId.P1, PlayerId.P2), joined);

        InputContext p1 = router.context(PlayerId.P1).orElseThrow();
        InputContext p2 = router.context(PlayerId.P2).orElseThrow();
        assertEquals("Player1", p1.playerId().displayName());
        assertEquals("Player2", p2.playerId().displayName());
        assertNotSame(p1, p2);
        assertNotSame(p1.actionStack(), p2.actionStack());
        assertEquals(new GamepadDevice(0), p1.device());
        assertEquals(new GamepadDevice(1), p2.device());
        input.endFrame();

        // Frame 2: Nur Controller 0 drückt A -> ausschließlich P1 reagiert (kein Cross-Talk zu P2)
        input.beginFrame();
        boolean[] pad0Jump = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        pad0Jump[GLFW.GLFW_GAMEPAD_BUTTON_A] = true;
        float[] pad1Move = new float[InputManager.GAMEPAD_AXIS_COUNT];
        pad1Move[GLFW.GLFW_GAMEPAD_AXIS_LEFT_X] = 0.85f;
        input.updateGamepadState(0, true, pad0Jump, new float[InputManager.GAMEPAD_AXIS_COUNT]);
        input.updateGamepadState(1, true, new boolean[InputManager.GAMEPAD_BUTTON_COUNT], pad1Move);
        router.update(input);

        assertTrue(p1.isActionActive("jump"));
        assertTrue(p1.wasActionJustPressed("jump"));
        assertEquals(0.0f, p1.actionValue("move_right"), 1e-4f);

        assertFalse(p2.isActionActive("jump"));
        assertEquals(0.85f, p2.actionValue("move_right"), 1e-4f);
        input.endFrame();
    }

    @Test
    void supportsSharedKeyboardZonesTouchProfilesMaxFourPlayersAndHotSwapLobby() {
        PlayerSlotInputRouter router = new PlayerSlotInputRouter();
        router.setDefaultActionSetSupplier(PlayerSlotInputRouterTest::gameplaySet);
        List<SlotEvent> events = new ArrayList<>();
        router.addSlotChangeListener(events::add);

        KeyboardZoneDevice wasd = KeyboardZoneDevice.wasdZone();
        KeyboardZoneDevice arrows = KeyboardZoneDevice.arrowZone();
        TouchProfileDevice touch = new TouchProfileDevice("pad_touch", "touch_join");
        router.registerKeyboardZone(wasd)
                .registerKeyboardZone(arrows)
                .registerTouchProfile(touch);

        InputManager input = new InputManager();

        // 1. Gamepad 0 (P1), WASD (P2), Arrows (P3), Touch (P4) belegen alle 4 Slots
        input.beginFrame();
        boolean[] startPad = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        startPad[GLFW.GLFW_GAMEPAD_BUTTON_START] = true;
        input.updateGamepadState(0, true, startPad, new float[InputManager.GAMEPAD_AXIS_COUNT]);
        input.onKey(GLFW.GLFW_KEY_SPACE, 0, GLFW.GLFW_PRESS, 0);
        input.onKey(GLFW.GLFW_KEY_ENTER, 0, GLFW.GLFW_PRESS, 0);
        router.setTouchControl("pad_touch", "touch_join", 1.0f);

        List<PlayerId> joined = router.pollLobbyJoin(input);
        assertEquals(List.of(PlayerId.P1, PlayerId.P2, PlayerId.P3, PlayerId.P4), joined);
        assertEquals(4, router.assignedCount());

        // 5. Gerät (Gamepad 1) wird beim 4-Spieler-Limit abgewiesen
        input.updateGamepadState(1, true, startPad, new float[InputManager.GAMEPAD_AXIS_COUNT]);
        assertTrue(router.pollLobbyJoin(input).isEmpty());
        assertEquals(4, router.assignedCount());
        input.endFrame();

        // 2. Geteilte Tastaturzonen isoliert: W/D/F beeinflusst nur P2 (WASD), nicht P3 (Arrows)
        input.beginFrame();
        input.onKey(GLFW.GLFW_KEY_F, 0, GLFW.GLFW_PRESS, 0);
        input.onKey(GLFW.GLFW_KEY_RIGHT, 0, GLFW.GLFW_PRESS, 0);
        router.setTouchControl("pad_touch", "confirm", 1.0f);
        router.update(input);

        InputContext p1 = router.context(PlayerId.P1).orElseThrow();
        InputContext p2 = router.context(PlayerId.P2).orElseThrow();
        InputContext p3 = router.context(PlayerId.P3).orElseThrow();
        InputContext p4 = router.context(PlayerId.P4).orElseThrow();

        assertTrue(p2.isActionActive("jump"));
        assertFalse(p3.isActionActive("jump"));
        assertTrue(p3.isActionActive("move_right"));
        assertTrue(p4.isActionActive("jump"));
        input.endFrame();

        // 3. Hot-Swap: Gamepad 0 trennt Verbindung -> P1 wird als getrennt markiert; Gamepad 2 übernimmt P1
        input.beginFrame();
        input.updateGamepadState(0, false, new boolean[InputManager.GAMEPAD_BUTTON_COUNT],
                new float[InputManager.GAMEPAD_AXIS_COUNT]);
        router.update(input);
        assertFalse(p1.isConnected());
        assertTrue(events.stream()
                .anyMatch(e -> e.kind() == SlotEventKind.DISCONNECTED && e.playerId() == PlayerId.P1));

        boolean[] pad2Start = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        pad2Start[GLFW.GLFW_GAMEPAD_BUTTON_START] = true;
        input.updateGamepadState(2, true, pad2Start, new float[InputManager.GAMEPAD_AXIS_COUNT]);
        List<PlayerId> reclaimed = router.pollLobbyJoin(input);
        assertEquals(List.of(PlayerId.P1), reclaimed);
        assertSame(p1, router.context(PlayerId.P1).orElseThrow());
        assertTrue(p1.isConnected());
        assertEquals(new GamepadDevice(2), p1.device());
        assertTrue(events.stream().anyMatch(e -> e.kind() == SlotEventKind.REASSIGNED && e.playerId() == PlayerId.P1));
        input.endFrame();
    }
}
