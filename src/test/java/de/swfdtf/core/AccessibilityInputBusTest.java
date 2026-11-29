package de.swfdtf.core;

import de.swfdtf.core.AccessibilityInputBus.Phase;
import de.swfdtf.core.AccessibilityInputBus.VirtualAction;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Unit-Tests für {@link AccessibilityInputBus} und {@link VirtualActionSources} ({@code #2427}). */
class AccessibilityInputBusTest {

    private static void frame(AccessibilityInputBus bus, InputManager input) {
        input.endFrame();
        input.beginFrame();
        bus.pump(input);
    }

    @Test
    void tapPressesForOneFrameAndMapsToVirtualGamepadAndKeys() {
        InputManager input = new InputManager();
        AccessibilityInputBus bus = new AccessibilityInputBus();
        input.beginFrame();
        bus.publish(VirtualAction.CONFIRM, Phase.TAP);
        bus.publish(VirtualAction.ADVANCE, Phase.TAP);
        bus.pump(input);
        assertEquals(bus.virtualGamepadSlot(), input.getActiveGamepadId());
        assertTrue(input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_A));
        assertTrue(input.wasKeyJustPressed(GLFW.GLFW_KEY_SPACE));
        frame(bus, input);
        assertFalse(input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_A));
        assertFalse(input.isKeyDown(GLFW.GLFW_KEY_SPACE));
        assertEquals(2, bus.totalEvents());
    }

    @Test
    void copilotHoldsAreReferenceCountedAndOpposingMovesCancel() {
        InputManager input = new InputManager();
        AccessibilityInputBus bus = new AccessibilityInputBus();
        VirtualActionSources.Queued a = new VirtualActionSources.Queued("a", VirtualActionSource.Kind.COPILOT);
        VirtualActionSources.Queued b = new VirtualActionSources.Queued("b", VirtualActionSource.Kind.SCRIPTED);
        bus.register(a).register(b);
        assertThrows(IllegalArgumentException.class, () -> bus.register(a));
        input.beginFrame();
        a.enqueue(VirtualAction.MOVE_RIGHT, Phase.PRESS);
        b.enqueue(VirtualAction.MOVE_RIGHT, Phase.PRESS);
        bus.pump(input);
        assertEquals(1.0f, input.getRawGamepadAxis(bus.virtualGamepadSlot(), GLFW.GLFW_GAMEPAD_AXIS_LEFT_X));
        a.enqueue(VirtualAction.MOVE_RIGHT, Phase.RELEASE);
        frame(bus, input);
        assertTrue(bus.isHeld(VirtualAction.MOVE_RIGHT), "zweite Quelle hält noch");
        b.enqueue(VirtualAction.MOVE_LEFT, Phase.PRESS);
        frame(bus, input);
        assertEquals(0.0f, input.getRawGamepadAxis(bus.virtualGamepadSlot(), GLFW.GLFW_GAMEPAD_AXIS_LEFT_X));
        bus.releaseAll(input);
        assertFalse(bus.isHeld(VirtualAction.MOVE_RIGHT));
        assertFalse(bus.isHeld(VirtualAction.MOVE_LEFT));
        assertTrue(bus.unregister("a"));
        assertEquals(1, bus.sources().size());
    }

    @Test
    void switchScanningAutoAdvancesAndSelectsHighlightedAction() {
        VirtualActionSources.SwitchScanning sw = new VirtualActionSources.SwitchScanning("sw",
                List.of(VirtualAction.NAV_DOWN, VirtualAction.CONFIRM, VirtualAction.CANCEL), 2);
        AccessibilityInputBus bus = new AccessibilityInputBus().register(sw);
        InputManager input = new InputManager();
        input.beginFrame();
        assertEquals(VirtualAction.NAV_DOWN, sw.highlighted());
        frame(bus, input);
        frame(bus, input);
        assertEquals(VirtualAction.CONFIRM, sw.highlighted());
        sw.pressNext();
        frame(bus, input);
        assertEquals(VirtualAction.CANCEL, sw.highlighted());
        sw.pressSelect();
        frame(bus, input);
        assertTrue(input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_B));
        assertEquals(VirtualAction.NAV_DOWN, sw.highlighted(), "nach Auswahl beginnt der Scan von vorn");
        assertEquals("sw", bus.history().get(0).sourceId());
        assertEquals(VirtualActionSource.Kind.SWITCH, sw.kind());
    }

    @Test
    void eyeGazeDwellTapsAndHoldsUntilGazeLeaves() {
        VirtualActionSources.EyeGazeDwell gaze = new VirtualActionSources.EyeGazeDwell("gaze", 3)
                .addRegion("ok", 0, 0, 100, 100, VirtualAction.CONFIRM, false)
                .addRegion("walk", 100, 0, 100, 100, VirtualAction.MOVE_UP, true);
        AccessibilityInputBus bus = new AccessibilityInputBus().register(gaze);
        InputManager input = new InputManager();
        input.beginFrame();
        gaze.gaze(50, 50);
        frame(bus, input);
        frame(bus, input);
        assertEquals(0, bus.totalEvents());
        frame(bus, input);
        assertEquals(List.of(VirtualAction.CONFIRM), bus.history().stream().map(AccessibilityInputBus.Event::action)
                .toList());
        gaze.gaze(150, 50);
        for (int i = 0; i < 3; i++) {
            frame(bus, input);
        }
        assertEquals("walk", gaze.heldRegion());
        assertEquals(-1.0f, input.getRawGamepadAxis(bus.virtualGamepadSlot(), GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y));
        for (int i = 0; i < 10; i++) {
            frame(bus, input);
        }
        assertTrue(bus.isHeld(VirtualAction.MOVE_UP), "Halte-Region feuert nicht erneut, bleibt gehalten");
        gaze.gazeLost();
        frame(bus, input);
        assertNull(gaze.heldRegion());
        assertFalse(bus.isHeld(VirtualAction.MOVE_UP));
    }

    @Test
    void voiceCommandsNormalizePhrasesAndStopReleasesHeldMoves() {
        VirtualActionSources.VoiceCommands voice = VirtualActionSources.VoiceCommands.withDefaults("voice");
        AccessibilityInputBus bus = new AccessibilityInputBus().register(voice);
        InputManager input = new InputManager();
        input.beginFrame();
        assertTrue(voice.hear("  Weiter! "));
        assertTrue(voice.hear("Geh   RECHTS."));
        assertFalse(voice.hear("tanzen"));
        assertEquals(1, voice.unrecognized());
        frame(bus, input);
        assertTrue(input.wasKeyJustPressed(GLFW.GLFW_KEY_SPACE));
        assertTrue(bus.isHeld(VirtualAction.MOVE_RIGHT));
        assertTrue(voice.hear("Stopp"));
        frame(bus, input);
        assertFalse(bus.isHeld(VirtualAction.MOVE_RIGHT));
        assertTrue(voice.hear("Menü"));
        frame(bus, input);
        assertTrue(input.wasKeyJustPressed(GLFW.GLFW_KEY_ESCAPE));
        assertThrows(IllegalArgumentException.class, () -> new AccessibilityInputBus(InputManager.MAX_JOYSTICKS));
    }
}
