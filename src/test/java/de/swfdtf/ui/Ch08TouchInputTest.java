package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.platform.PointerFrameStream;
import de.swfdtf.platform.PointerFrameStream.Phase;
import de.swfdtf.platform.PointerFrameStream.PointerKind;
import de.swfdtf.platform.PointerFrameStream.RawPointer;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 8: Handballen-Abweisung ({@code #2466}) und automatisches Ausblenden ({@code #2467}). */
class Ch08TouchInputTest {

    private static PointerFrameStream stream() {
        return new PointerFrameStream(PointerFrameStream.Units.PIXELS,
                new PointerFrameStream.Letterbox(1920, 1080, 1920, 1080, 1.0f));
    }

    private static RawPointer finger(int id, Phase phase, float x, float y, float majorAxis) {
        return new RawPointer(PointerKind.TOUCH, id, phase, x, y, 1.0f, 0, 0, 0, 1, majorAxis);
    }

    @Test
    void palmAndEdgeContactsProduceNoEventsWhilePenIsUsed() {
        PointerFrameStream stream = stream();
        stream.submit(new RawPointer(PointerKind.PEN, 1, Phase.DOWN, 900, 500, 0.5f, 0, 0, 0, 0));
        stream.drainFrame();

        assertFalse(stream.submit(finger(2, Phase.DOWN, 900, 900, 60)), "Handballen");
        assertFalse(stream.submit(finger(2, Phase.MOVE, 700, 900, 60)));
        assertFalse(stream.submit(finger(3, Phase.DOWN, 10, 500, 10)), "Rand");
        assertTrue(stream.drainFrame().events().isEmpty(), "weder Klick noch Pan");
        assertEquals(2, stream.rejectedContacts());

        assertTrue(stream.submit(finger(4, Phase.DOWN, 500, 500, 10)), "normaler Finger zählt");
        assertFalse(stream.submit(finger(4, Phase.MOVE, 500, 500, 80)), "wird zum Handballen");
        var events = stream.drainFrame().events();
        assertEquals(Phase.CANCEL, events.get(events.size() - 1).phase());
        assertEquals(0, stream.touchCount());
    }

    @Test
    void edgeTouchCountsWithoutPen() {
        assertTrue(stream().submit(finger(1, Phase.DOWN, 10, 500, 10)));
    }

    @Test
    void overlayFadesOnPhysicalInputAndReturnsOnTouch() {
        VirtualTouchOverlay overlay = new VirtualTouchOverlay();
        InputManager input = new InputManager();
        input.beginFrame();
        overlay.observePhysicalInput(input);
        assertEquals(1.0f, overlay.getTouchHudTargetAlpha());

        input.onKey(GLFW.GLFW_KEY_W, 0, GLFW.GLFW_PRESS, 0);
        overlay.observePhysicalInput(input);
        assertEquals(0.0f, overlay.getTouchHudTargetAlpha());
        overlay.advanceFade(0.2);
        assertEquals(0.5f, overlay.getTouchHudAlpha(), 1e-5f);
        overlay.advanceFade(0.2);
        assertEquals(0.0f, overlay.getTouchHudAlpha(), 1e-5f);

        overlay.touchDown(1, 100, 100);
        assertEquals(1.0f, overlay.getTouchHudTargetAlpha());
        assertEquals(1.0f, overlay.getTouchHudAlpha());
    }

    /** {@code #2508}: Stick nach rechts, Knöpfe nach links, mit gespiegelten Trefferflächen. */
    @Test
    void leftHandedModeMirrorsStickAndButtons() {
        VirtualTouchOverlay overlay = new VirtualTouchOverlay().addActionButton("jump", "A");
        overlay.setBounds(new de.swfdtf.math.Rect2f(0, 0, 1920, 1080));
        float rightX = overlay.buttonCenter("jump").x;
        float y = overlay.buttonCenter("jump").y;
        overlay.setLeftHandedMode(true);
        assertEquals(1920 - rightX, overlay.buttonCenter("jump").x, 1e-3f);
        assertTrue(overlay.touchDown(1, 1920 - rightX, y));
        assertTrue(overlay.isButtonDown("jump"));
        assertFalse(overlay.touchDown(2, 300, 300), "links ist keine Stick-Zone mehr");
        assertTrue(overlay.touchDown(3, 1600, 300));
        assertTrue(overlay.isStickActive());
    }

    /** Beim Umschalten werden gehaltene Knöpfe losgelassen. */
    @Test
    void switchingHandsReleasesHeldButtons() {
        java.util.List<Boolean> events = new java.util.ArrayList<>();
        VirtualTouchOverlay overlay = new VirtualTouchOverlay().addActionButton("jump", "A")
                .setOnButton((id, down) -> events.add(down));
        overlay.setBounds(new de.swfdtf.math.Rect2f(0, 0, 1920, 1080));
        var center = overlay.buttonCenter("jump");
        overlay.touchDown(1, center.x, center.y);
        overlay.setLeftHandedMode(true);
        assertFalse(overlay.isButtonDown("jump"));
        assertEquals(java.util.List.of(true, false), events);
    }

    /** {@code #2554}: der Anker folgt dem Finger, der Ausschlag bleibt voll. */
    @Test
    void stickOriginChasesTheFinger() {
        VirtualTouchOverlay overlay = new VirtualTouchOverlay().setStickRadius(80);
        overlay.setBounds(new de.swfdtf.math.Rect2f(0, 0, 1920, 1080));
        overlay.touchDown(1, 100, 500);
        overlay.touchMove(1, 300, 500);
        assertEquals(220.0f, overlay.stickOrigin().x(), 1e-3f);
        assertEquals(1.0f, overlay.getAxes().x(), 1e-5f);
    }

    @Test
    void nearMissInsideTheToleranceStillPressesTheButton() {
        VirtualTouchOverlay overlay = new VirtualTouchOverlay().addActionButton("jump", "A");
        overlay.setBounds(new de.swfdtf.math.Rect2f(0, 0, 1920, 1080));
        var center = overlay.buttonCenter("jump");
        float radius = overlay.getButtonSize() * 0.5f;
        assertTrue(overlay.touchDown(1, center.x + radius + 6, center.y));
        assertTrue(overlay.isButtonDown("jump"));
        overlay.touchUp(1);
        assertTrue(overlay.hitboxBias("jump").x > 0);
        overlay.touchDown(2, center.x - radius - VirtualTouchOverlay.HIT_TOLERANCE_PX - 1, center.y);
        assertFalse(overlay.isButtonDown("jump"));
    }
}
