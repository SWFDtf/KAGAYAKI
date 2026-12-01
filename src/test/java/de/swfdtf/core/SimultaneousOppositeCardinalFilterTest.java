package de.swfdtf.core;

import de.swfdtf.core.SimultaneousOppositeCardinalFilter.DeviceKind;
import de.swfdtf.core.SimultaneousOppositeCardinalFilter.Mode;
import de.swfdtf.core.SimultaneousOppositeCardinalFilter.ResolvedInput;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.lwjgl.glfw.GLFW;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Parametrisierte Akzeptanztests für {@link SimultaneousOppositeCardinalFilter} ({@code #2434}).
 */
class SimultaneousOppositeCardinalFilterTest {

    static Stream<Arguments> allModesAndDevices() {
        return Stream.of(Mode.values())
                .flatMap(mode -> Stream.of(DeviceKind.values())
                        .map(device -> Arguments.of(mode, device)));
    }

    @ParameterizedTest(name = "{0} auf {1}")
    @MethodSource("allModesAndDevices")
    void allModesAndDevicesResolveSocdWithoutStuckAxes(Mode mode, DeviceKind device) {
        SimultaneousOppositeCardinalFilter filter = new SimultaneousOppositeCardinalFilter(mode);
        InputManager input = new InputManager();

        // 1. Links drücken -> -1
        ResolvedInput r1 = step(filter, input, device, true, false, false, false);
        assertAxis(r1, -1, 0);

        // 2. Links + Rechts drücken -> je nach Modus
        ResolvedInput r2 = step(filter, input, device, true, true, false, false);
        int expectedBothX = switch (mode) {
            case NEUTRAL, UP_PRIORITY -> 0;
            case LAST_INPUT_PRIORITY -> 1;
            case FIRST_INPUT_PRIORITY -> -1;
        };
        assertAxis(r2, expectedBothX, 0);

        // 3. Rechts loslassen, Links bleibt gehalten -> sofort wieder -1
        ResolvedInput r3 = step(filter, input, device, true, false, false, false);
        assertAxis(r3, -1, 0);

        // 4. Alles loslassen -> neutral, keine steckende Achse
        ResolvedInput r4 = step(filter, input, device, false, false, false, false);
        assertTrue(r4.isNeutral());
        assertAxis(r4, 0, 0);

        // 5. Umgekehrte horizontale Reihenfolge: Rechts zuerst, dann Links+Rechts, dann Links loslassen
        assertAxis(step(filter, input, device, false, true, false, false), 1, 0);
        int expectedReverseX = switch (mode) {
            case NEUTRAL, UP_PRIORITY -> 0;
            case LAST_INPUT_PRIORITY -> -1;
            case FIRST_INPUT_PRIORITY -> 1;
        };
        assertAxis(step(filter, input, device, true, true, false, false), expectedReverseX, 0);
        assertAxis(step(filter, input, device, false, true, false, false), 1, 0);
        assertAxis(step(filter, input, device, false, false, false, false), 0, 0);

        // 6. Vertikal: Unten drücken, dann Unten + Oben drücken -> je nach Modus
        assertAxis(step(filter, input, device, false, false, true, false), 0, -1);
        int expectedBothY = switch (mode) {
            case NEUTRAL -> 0;
            case LAST_INPUT_PRIORITY, UP_PRIORITY -> 1;
            case FIRST_INPUT_PRIORITY -> -1;
        };
        assertAxis(step(filter, input, device, false, false, true, true), 0, expectedBothY);

        // Oben loslassen, Unten bleibt gehalten -> sofort wieder -1
        assertAxis(step(filter, input, device, false, false, true, false), 0, -1);
        assertAxis(step(filter, input, device, false, false, false, false), 0, 0);

        // 7. Umgekehrte vertikale Reihenfolge: Oben zuerst, dann Unten + Oben
        assertAxis(step(filter, input, device, false, false, false, true), 0, 1);
        int expectedReverseY = switch (mode) {
            case NEUTRAL -> 0;
            case LAST_INPUT_PRIORITY -> -1;
            case UP_PRIORITY, FIRST_INPUT_PRIORITY -> 1;
        };
        assertAxis(step(filter, input, device, false, false, true, true), 0, expectedReverseY);
        assertAxis(step(filter, input, device, false, false, false, true), 0, 1);

        // 8. Gleichzeitiger Druck im selben Tick: alle Modi außer UP_PRIORITY (Y=+1) sind neutral
        assertAxis(step(filter, input, device, false, false, false, false), 0, 0);
        ResolvedInput sim = step(filter, input, device, true, true, true, true);
        assertAxis(sim, 0, mode == Mode.UP_PRIORITY ? 1 : 0);

        // 9. Abschließendes Loslassen lässt niemals eine Achse hängen
        ResolvedInput finalNeutral = step(filter, input, device, false, false, false, false);
        assertTrue(finalNeutral.isNeutral());
        assertEquals(5, finalNeutral.numpadDirection());

        // 10. Laufzeit-Moduswechsel bei gehaltenem Unten+Oben
        step(filter, input, device, false, false, true, false);
        step(filter, input, device, false, false, true, true);
        filter.setMode(Mode.UP_PRIORITY);
        assertAxis(filter.current(), 0, 1);
        filter.setMode(Mode.NEUTRAL);
        assertAxis(filter.current(), 0, 0);
        step(filter, input, device, false, false, false, false);
        assertTrue(filter.current().isNeutral());
    }

    private static ResolvedInput step(SimultaneousOppositeCardinalFilter filter, InputManager input,
                                      DeviceKind device, boolean left, boolean right, boolean down, boolean up) {
        return switch (device) {
            case KEYBOARD -> {
                input.beginFrame();
                applyKey(input, GLFW.GLFW_KEY_A, left);
                applyKey(input, GLFW.GLFW_KEY_D, right);
                applyKey(input, GLFW.GLFW_KEY_S, down);
                applyKey(input, GLFW.GLFW_KEY_W, up);
                ResolvedInput out = filter.filterKeyboardWasd(input);
                input.endFrame();
                yield out;
            }
            case DPAD -> {
                input.beginFrame();
                boolean[] buttons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
                buttons[GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT] = left;
                buttons[GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT] = right;
                buttons[GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN] = down;
                buttons[GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP] = up;
                input.updateGamepadState(0, true, buttons, new float[InputManager.GAMEPAD_AXIS_COUNT]);
                ResolvedInput out = filter.filterDpad(input, 0);
                input.endFrame();
                yield out;
            }
            case HITBOX -> filter.filterHitbox(left, right, down, up);
        };
    }

    private static void applyKey(InputManager input, int key, boolean down) {
        if (input.isKeyDown(key) != down) {
            input.onKey(key, 0, down ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0);
        }
    }

    private static void assertAxis(ResolvedInput input, int expectedX, int expectedY) {
        assertFalse(input.left() && input.right(), "Left+Right dürfen nie gleichzeitig aktiv sein");
        assertFalse(input.down() && input.up(), "Down+Up dürfen nie gleichzeitig aktiv sein");
        assertEquals(expectedX, input.axisX());
        assertEquals(expectedY, input.axisY());
    }
}
