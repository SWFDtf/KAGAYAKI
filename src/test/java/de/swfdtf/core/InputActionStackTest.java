package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für die Action-Set-/Layer-Stack-Engine ({@code #2422}). */
class InputActionStackTest {

    private static final String RT = InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER);
    private static final String LOOK_X = InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X);
    private static final String START = InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_START);
    private static final String ESC = InputActionStack.key(GLFW.GLFW_KEY_ESCAPE);
    private static final String PAD_A = InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_A);
    private static final String MOUSE_L = InputActionStack.mouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT);

    private static InputActionSet gameplay() {
        return InputActionSet.builder("Gameplay")
                .bind("Move", InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X))
                .bind("Look", LOOK_X)
                .bind("Trigger", RT, MOUSE_L)
                .bind("Jump", PAD_A)
                .bind("Pause", START, ESC)
                .build();
    }

    private static InputActionLayer aimingLayer() {
        return InputActionLayer.builder("AimingLayer", "Gameplay")
                .bind("Trigger", RT, MOUSE_L)
                .bind("Look", LOOK_X)
                .build();
    }

    @Test
    void aimingLayerShadowsOnlyTriggerAndLookWhilePauseFallsThroughToBaseSet() {
        InputActionStack stack = new InputActionStack();
        stack.pushSet(gameplay());
        stack.enableLayer(aimingLayer());

        Map<String, Float> controls = new HashMap<>();
        controls.put(RT, 1.0f);
        controls.put(LOOK_X, 0.6f);
        controls.put(START, 1.0f);
        InputActionStack.Resolution r = stack.resolve(InputActionStack.ControlReader.of(controls));

        assertEquals("AimingLayer", r.owner("Trigger"));
        assertEquals("AimingLayer", r.owner("Look"));
        assertEquals("Gameplay", r.owner("Pause"));
        assertEquals("Gameplay", r.owner("Move"));
        assertEquals("Gameplay", r.owner("Jump"));
        assertTrue(r.isActive("Trigger"));
        assertEquals(0.6f, r.value("Look"), 1e-6f);
        assertTrue(r.isActive("Pause"), "Pause muss vom Basis-Set durchgereicht werden");
        assertTrue(r.justPressed("Pause"));
        assertEquals(List.of("AimingLayer", "Gameplay"), r.contextOrder());

        stack.disableLayer("AimingLayer");
        InputActionStack.Resolution plain = stack.resolve(InputActionStack.ControlReader.of(controls));
        assertEquals("Gameplay", plain.owner("Trigger"));
        assertEquals("Gameplay", plain.owner("Look"));
        assertTrue(plain.isActive("Pause"));
        assertFalse(plain.justPressed("Pause"), "gehaltene Pause darf nicht erneut flanken");
    }

    @Test
    void consumeSemanticsAndBlockingSetsBetweenGameplayUiVehicleAndDialogue() {
        InputActionStack stack = new InputActionStack();
        stack.pushSet(gameplay());
        stack.pushSet(InputActionSet.builder("Vehicle")
                .bind("Accelerate", RT)
                .bind("ExitVehicle", PAD_A)
                .build());
        Map<String, Float> controls = new HashMap<>(Map.of(RT, 1.0f, PAD_A, 1.0f, ESC, 1.0f));

        InputActionStack.Resolution driving = stack.resolve(InputActionStack.ControlReader.of(controls));
        assertTrue(driving.isActive("Accelerate"));
        assertTrue(driving.isActive("ExitVehicle"));
        assertFalse(driving.isActive("Trigger"), "RT wird vom Fahrzeug verbraucht");
        assertFalse(driving.isActive("Jump"), "A wird vom Fahrzeug verbraucht");
        assertTrue(driving.isActive("Pause"));
        assertTrue(driving.consumedControls().contains(RT));

        stack.pushSet(InputActionSet.builder("UI").priority(10)
                .bind("Confirm", PAD_A)
                .consumesInput(true)
                .build());
        InputActionStack.Resolution ui = stack.resolve(InputActionStack.ControlReader.of(controls));
        assertTrue(ui.isActive("Confirm"));
        assertFalse(ui.isActive("ExitVehicle"), "UI verbraucht A vor dem Fahrzeug");
        assertTrue(ui.isActive("Accelerate"));
        assertTrue(ui.isActive("Pause"));

        stack.pushSet(InputActionSet.builder("Dialogue").priority(20).blocking(true)
                .bind("Advance", PAD_A)
                .build());
        InputActionStack.Resolution dialogue = stack.resolve(InputActionStack.ControlReader.of(controls));
        assertEquals(List.of("Dialogue"), dialogue.contextOrder());
        assertTrue(dialogue.isActive("Advance"));
        assertNull(dialogue.owner("Pause"), "blockierender Dialog lässt nichts durch");
        assertFalse(dialogue.isActive("Accelerate"));
        assertTrue(dialogue.actions().get("Accelerate").justReleased());

        stack.popSet();
        stack.removeSet("UI");
        assertEquals(2, stack.setCount());
        InputActionStack.Resolution back = stack.resolve(InputActionStack.ControlReader.of(controls));
        assertTrue(back.justPressed("ExitVehicle"));
        assertTrue(back.justPressed("Accelerate"));
    }

    @Test
    void layerOrderingIsDeterministicAndLayersRequireTheirParentSet() {
        InputActionStack stack = new InputActionStack();
        stack.pushSet(gameplay());
        stack.enableLayer(InputActionLayer.builder("Low", "Gameplay").priority(1).bind("Jump", PAD_A).build());
        stack.enableLayer(InputActionLayer.builder("High", "Gameplay").priority(5).bind("Jump", PAD_A).build());
        stack.enableLayer(InputActionLayer.builder("Orphan", "Vehicle").bind("Jump", PAD_A).build());
        InputActionStack.ControlReader reader = InputActionStack.ControlReader.of(Map.of(PAD_A, 1.0f));

        InputActionStack.Resolution r = stack.resolve(reader);
        assertEquals(List.of("High", "Low", "Gameplay"), r.contextOrder());
        assertEquals("High", r.owner("Jump"));
        for (int i = 0; i < 20; i++) {
            assertEquals("High", stack.resolve(reader).owner("Jump"));
        }
        assertThrows(IllegalStateException.class, () -> stack.pushSet(gameplay()));
        assertThrows(IllegalArgumentException.class, () -> new InputActionStack(0.0f));
    }

    @Test
    void readerOverInputManagerUsesLiveKeyboardMouseAndGamepadState() {
        InputManager input = new InputManager();
        boolean[] buttons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        float[] axes = new float[InputManager.GAMEPAD_AXIS_COUNT];
        axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER] = 0.9f;
        input.beginFrame();
        input.updateGamepadState(0, true, buttons, axes);
        input.onKey(GLFW.GLFW_KEY_ESCAPE, 0, GLFW.GLFW_PRESS, 0);

        InputActionStack stack = new InputActionStack();
        stack.pushSet(gameplay());
        stack.enableLayer(aimingLayer());
        InputActionStack.Resolution r = stack.resolve(InputActionStack.ControlReader.of(input));
        assertTrue(r.isActive("Trigger"));
        assertEquals("AimingLayer", r.owner("Trigger"));
        assertTrue(r.isActive("Pause"));
        assertFalse(r.isActive("Jump"));
        input.endFrame();
    }
}
