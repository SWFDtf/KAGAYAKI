package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SceneBackgroundSizeTest {

    @Test
    void backgroundFollowsTheConfiguredCanvas() {
        SceneController controller = new SceneController(new SceneGraph());
        controller.setCanvasSize(1280.0f, 720.0f);

        controller.setScene("bg_hall", null);

        assertEquals(1280.0f, controller.getBackgroundNode().getWidth());
        assertEquals(720.0f, controller.getBackgroundNode().getHeight());
    }
}
