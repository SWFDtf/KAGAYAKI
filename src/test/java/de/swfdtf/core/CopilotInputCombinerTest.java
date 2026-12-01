package de.swfdtf.core;

import de.swfdtf.graphics.ObjectMotionController;
import de.swfdtf.graphics.SpriteNode;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für den Copilot-Controller-Merger ({@code #2448}).
 */
class CopilotInputCombinerTest {

    @Test
    void leftStickOnControllerAAndJumpOnControllerBDriveSameArenaActor() {
        SpriteNode hero = new SpriteNode("hero", "assets/hero.png");
        hero.getTransform().setXpos(500.0f).setYpos(500.0f);
        ObjectMotionController motion = new ObjectMotionController(Map.of("hero", hero));
        motion.enableWasd("hero", 240.0f, 0.0f, 0.0f, 1920.0f, 1080.0f, true);
        motion.enablePhysics("hero", 900.0f, 450.0f, 500.0f);

        InputManager input = new InputManager();
        input.setGamepadDeadzone(0.10f);
        CopilotInputCombiner combiner = CopilotInputCombiner.twoGamepads(0, 1);

        boolean[] buttonsA = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        float[] axesA = new float[InputManager.GAMEPAD_AXIS_COUNT];
        axesA[GLFW.GLFW_GAMEPAD_AXIS_LEFT_X] = 0.75f; // Controller A steuert Links-Stick nach rechts

        boolean[] buttonsB = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        buttonsB[GLFW.GLFW_GAMEPAD_BUTTON_A] = true;  // Controller B drückt Sprungtaste
        float[] axesB = new float[InputManager.GAMEPAD_AXIS_COUNT];

        input.beginFrame();
        input.updateGamepadState(0, true, buttonsA, axesA);
        input.updateGamepadState(1, true, buttonsB, axesB);

        CopilotInputCombiner.MergedState merged = combiner.combine(input);
        assertEquals("Player1", merged.playerId());
        assertEquals(0.75f, merged.leftStickX(), 1e-5f);
        assertTrue(merged.jumpDown());
        assertTrue(merged.jumpJustPressed());

        ObjectMotionController.MotionInput motionInput = new ObjectMotionController.MotionInput(
                false, false, false, false,
                merged.jumpJustPressed(),
                merged.leftStickX(),
                merged.leftStickY(),
                merged.dashJustPressed(),
                merged.interactJustPressed()
        );
        motion.update(1.0 / 60.0, motionInput);
        input.endFrame();

        // Weitere 5 Frames ohne erneute Sprungflanke simulieren, damit Bewegung & Sprungbogen sichtbar sind
        for (int f = 0; f < 5; f++) {
            input.beginFrame();
            CopilotInputCombiner.MergedState next = combiner.combine(input);
            assertFalse(next.jumpJustPressed());
            motion.update(1.0 / 60.0, new ObjectMotionController.MotionInput(
                    false, false, false, false,
                    false, next.leftStickX(), next.leftStickY(), false, false));
            input.endFrame();
        }

        assertTrue(hero.getTransform().getXpos() > 505.0f,
                "Arena-Aktor muss durch Controller A nach rechts bewegt sein: " + hero.getTransform().getXpos());
        assertTrue(hero.getTransform().getYpos() < 495.0f,
                "Derselbe Arena-Aktor muss durch Controller B gesprungen sein: " + hero.getTransform().getYpos());
    }

    @Test
    void mergesAxesAdditivelyWithComponentAndRadialClampingAndKeyboardSupport() {
        InputManager input = new InputManager();
        input.setGamepadDeadzone(0.05f);

        // Zwei Gamepads: komponentenweise + radial geclampt
        CopilotInputCombiner dualPad = CopilotInputCombiner.twoGamepads(0, 1);
        float[] axesA = new float[InputManager.GAMEPAD_AXIS_COUNT];
        float[] axesB = new float[InputManager.GAMEPAD_AXIS_COUNT];
        axesA[GLFW.GLFW_GAMEPAD_AXIS_LEFT_X] = 0.8f;
        axesA[GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y] = 0.8f;
        axesB[GLFW.GLFW_GAMEPAD_AXIS_LEFT_X] = 0.7f;
        axesB[GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y] = -0.3f;

        input.beginFrame();
        input.updateGamepadState(0, true, null, axesA);
        input.updateGamepadState(1, true, null, axesB);
        CopilotInputCombiner.MergedState clamped = dualPad.combine(input);
        double expectedScale = 1.0 / Math.hypot(1.0, 0.5);
        assertEquals(1.0, Math.hypot(clamped.leftStickX(), clamped.leftStickY()), 1e-4);
        assertEquals((float) (1.0 * expectedScale), clamped.leftStickX(), 1e-4f);
        assertEquals((float) (0.5 * expectedScale), clamped.leftStickY(), 1e-4f);
        input.endFrame();

        // Reine X-Addition auf +1.0 geclampt
        axesA[GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y] = 0.0f;
        axesB[GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y] = 0.0f;
        input.beginFrame();
        input.updateGamepadState(0, true, null, axesA);
        input.updateGamepadState(1, true, null, axesB);
        CopilotInputCombiner.MergedState xClamped = dualPad.combine(input);
        assertEquals(1.0f, xClamped.leftStickX(), 1e-5f);
        assertEquals(0.0f, xClamped.leftStickY(), 1e-5f);
        input.endFrame();

        // Tastatur + Gamepad auf Player1
        CopilotInputCombiner kbPad = CopilotInputCombiner.keyboardAndGamepad(1);
        input.reset();
        input.setGamepadDeadzone(0.05f);
        input.beginFrame();
        input.onKey(GLFW.GLFW_KEY_D, 0, GLFW.GLFW_PRESS, 0);
        input.onKey(GLFW.GLFW_KEY_SPACE, 0, GLFW.GLFW_PRESS, 0);
        float[] pad1Axes = new float[InputManager.GAMEPAD_AXIS_COUNT];
        pad1Axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_X] = -0.4f;
        input.updateGamepadState(1, true, null, pad1Axes);

        CopilotInputCombiner.MergedState kbMerged = kbPad.combine(input);
        assertEquals(0.6f, kbMerged.leftStickX(), 1e-5f);
        assertTrue(kbMerged.jumpJustPressed());
        assertEquals(1.0f, kbMerged.toControlReader().value("pad:" + GLFW.GLFW_GAMEPAD_BUTTON_A), 1e-5f);

        InputManager target = new InputManager();
        kbPad.reset();
        kbPad.applyToInputManager(input, target, 3);
        assertTrue(target.isGamepadConnected(3));
        assertTrue(target.isGamepadButtonDown(3, GLFW.GLFW_GAMEPAD_BUTTON_A));
        assertEquals(0.6f, target.getGamepadAxis(3, GLFW.GLFW_GAMEPAD_AXIS_LEFT_X), 1e-5f);
    }
}
