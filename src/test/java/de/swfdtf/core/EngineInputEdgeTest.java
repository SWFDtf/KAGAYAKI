package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tastendruecke duerfen in Bildern ohne Simulationsschritt nicht verloren gehen. */
class EngineInputEdgeTest {

    @Test
    void keyPressSurvivesFramesWithoutSimulationStep() {
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).renderModeName("2D")
                .headless(true).build();
        try (EngineApplication app = new EngineApplication(config)) {
            app.initialize();
            app.stepOnce(1.0 / 30.0);
            InputManager input = app.getApi().getInput();

            input.onKey(GLFW.GLFW_KEY_E, 0, GLFW.GLFW_PRESS, 0);
            app.stepOnce(0.001);
            assertTrue(input.wasKeyJustPressed(GLFW.GLFW_KEY_E), "Druck muss bis zum naechsten Schritt bleiben");

            app.stepOnce(1.0 / 30.0);
            assertFalse(input.wasKeyJustPressed(GLFW.GLFW_KEY_E), "nach einem Schritt verbraucht");
        }
    }
}
