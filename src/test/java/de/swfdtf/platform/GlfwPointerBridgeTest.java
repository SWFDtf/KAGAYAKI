package de.swfdtf.platform;

import de.swfdtf.core.InputManager;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Anbindung der {@link PointerFrameStream}-Pipeline an die GLFW-Maus-Ereignisse des {@link InputManager}s
 * (P0-Welle 9b, {@code #2427}).
 */
class GlfwPointerBridgeTest {

    @Test
    void glfwMouseEventsFlowIntoPointerFrameStreamWithInputManagerCoordinates() {
        InputManager input = new InputManager();
        input.setLogicalSize(1920, 1080);
        GlfwPointerBridge bridge = new GlfwPointerBridge(1920, 1080);
        bridge.attach(input);
        assertSame(bridge, input.getRawPointerListener());
        // Pillarbox: 1600×900-Viewport in einem 2000×900-Fenster → Viewport x = 200..1800
        input.updateLetterboxViewport(2000, 900);

        input.beginFrame();
        input.onCursorPos(1000.0, 450.0);
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
        input.onCursorPos(1200.0, 600.0);
        input.completeFrameInput();
        input.endFrame();
        List<PointerFrameStream.PointerEvent> events = bridge.lastFrame().events();
        assertEquals(List.of(PointerFrameStream.Phase.HOVER, PointerFrameStream.Phase.DOWN,
                PointerFrameStream.Phase.MOVE), events.stream().map(PointerFrameStream.PointerEvent::phase).toList());
        PointerFrameStream.PointerEvent move = events.get(2);
        assertEquals(input.getLogicalMouseX(), move.logicalX(), 1e-3);
        assertEquals(input.getLogicalMouseY(), move.logicalY(), 1e-3);
        assertEquals(1200.0, move.logicalX(), 1e-3);
        assertEquals(720.0, move.logicalY(), 1e-3);
        assertTrue(move.insideViewport());
        assertEquals(1, move.buttons());

        input.beginFrame();
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
        input.onCursorPos(100.0, 10.0);
        input.completeFrameInput();
        events = bridge.lastFrame().events();
        assertEquals(List.of(PointerFrameStream.Phase.UP, PointerFrameStream.Phase.HOVER),
                events.stream().map(PointerFrameStream.PointerEvent::phase).toList());
        assertEquals(move.pointerId(), events.get(0).pointerId(), "mouse keeps one persistent pointer id");
        assertTrue(!events.get(1).insideViewport(), "cursor in the pillarbox bar is outside the viewport");

        input.completeFrameInput();
        assertTrue(bridge.lastFrame().events().isEmpty(), "frames are drained, nothing accumulates");
    }
}
