package de.swfdtf.ui;

import de.swfdtf.core.TouchGestureRecognizer.PointerPhase;
import de.swfdtf.core.TouchGestureRecognizer.TouchPoint;
import de.swfdtf.math.Rect2f;
import org.joml.Vector2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #2437}: schwebender Stick, Totzone, Ursprungs-Tracking, normierte JOML-Achsen, Aktionsbuttons. */
class VirtualTouchOverlayTest {

    private static final float EPS = 0.0005f;

    private static VirtualTouchOverlay overlay() {
        VirtualTouchOverlay o = new VirtualTouchOverlay();
        o.layout(new Rect2f(0.0f, 0.0f, 1920.0f, 1080.0f));
        return o;
    }

    private static TouchPoint point(long id, PointerPhase phase, float x, float y) {
        return new TouchPoint(id, phase, x, y, 0L);
    }

    @Test
    void touchInLeftQuadrantCentersStickAtTouchPointAndReturnsNormalizedAxes() {
        for (float[] start : new float[][]{{300.0f, 800.0f}, {200.0f, 100.0f}, {955.0f, 540.0f}, {10.0f, 1070.0f}}) {
            VirtualTouchOverlay o = overlay();
            assertTrue(o.handle(point(1, PointerPhase.DOWN, start[0], start[1])), "Start " + start[0] + "," + start[1]);
            assertEquals(start[0], o.stickOrigin().x(), EPS);
            assertEquals(start[1], o.stickOrigin().y(), EPS);
            assertEquals(new Vector2f(0.0f, 0.0f), o.getAxes());

            // halber Radius: (0.5 - 0.15) / (1 - 0.15)
            o.handle(point(1, PointerPhase.MOVE, start[0] + 55.0f, start[1]));
            float expected = (0.5f - 0.15f) / 0.85f;
            assertEquals(expected, o.getAxes().x, EPS);
            assertEquals(0.0f, o.getAxes().y, EPS);

            o.handle(point(1, PointerPhase.MOVE, start[0], start[1] - 110.0f));
            assertEquals(0.0f, o.getAxes().x, EPS);
            assertEquals(-1.0f, o.getAxes().y, EPS, "oben = -1 wie GLFW-Gamepad");

            o.handle(point(1, PointerPhase.UP, start[0], start[1]));
            assertFalse(o.isStickActive());
            assertEquals(new Vector2f(0.0f, 0.0f), o.getAxes());
        }
    }

    @Test
    void touchOutsideStickZoneIsIgnoredAndAxesStayWithinUnitRange() {
        VirtualTouchOverlay o = overlay();
        assertFalse(o.handle(point(1, PointerPhase.DOWN, 1500.0f, 500.0f)));
        assertFalse(o.isStickActive());

        assertTrue(o.handle(point(2, PointerPhase.DOWN, 400.0f, 600.0f)));
        Random random = new Random(2437L);
        for (int i = 0; i < 20_000; i++) {
            float x = random.nextFloat() * 1920.0f;
            float y = random.nextFloat() * 1080.0f;
            o.handle(point(2, PointerPhase.MOVE, x, y));
            Vector2f axes = o.getAxes();
            assertTrue(axes.x >= -1.0f && axes.x <= 1.0f && axes.y >= -1.0f && axes.y <= 1.0f, axes.toString());
            assertTrue(axes.length() <= 1.0f + EPS, "Betrag " + axes.length());
            assertTrue(Float.isFinite(axes.x) && Float.isFinite(axes.y));
        }
    }

    @Test
    void deadzoneRingSuppressesSmallDeflectionsAndRescalesTheRest() {
        VirtualTouchOverlay o = overlay().setDeadzone(0.3f);
        o.touchDown(1, 500.0f, 500.0f);
        o.touchMove(1, 500.0f + 32.0f, 500.0f);
        assertEquals(0.0f, o.getAxes().x, 0.0f, "innerhalb des Rings");
        o.touchMove(1, 500.0f + 33.0f, 500.0f);
        assertEquals(0.0f, o.getAxes().x, 0.001f, "genau am Ringrand beginnt der Bereich bei 0");
        o.touchMove(1, 500.0f + 110.0f, 500.0f);
        assertEquals(1.0f, o.getAxes().x, EPS);
    }

    @Test
    void originTrackingFollowsFingerBeyondRadius() {
        VirtualTouchOverlay tracked = overlay();
        tracked.touchDown(1, 300.0f, 700.0f);
        tracked.touchMove(1, 630.0f, 700.0f);
        assertEquals(1.0f, tracked.getAxes().x, EPS);
        assertEquals(520.0f, tracked.stickOrigin().x(), EPS, "Ursprung folgt bis Fingerposition - Radius");
        tracked.touchMove(1, 465.0f, 700.0f);
        assertEquals(-(0.5f - 0.15f) / 0.85f, tracked.getAxes().x, EPS);

        VirtualTouchOverlay fixedOrigin = overlay().setOriginTracking(false);
        fixedOrigin.touchDown(1, 300.0f, 700.0f);
        fixedOrigin.touchMove(1, 630.0f, 700.0f);
        assertEquals(300.0f, fixedOrigin.stickOrigin().x(), EPS);
        assertEquals(1.0f, fixedOrigin.getAxes().x, EPS);
    }

    @Test
    void fixedStickOnlyGrabsNearItsOrigin() {
        VirtualTouchOverlay o = overlay().setStickMode(VirtualTouchOverlay.StickMode.FIXED);
        o.setFixedOrigin(180.0f, 780.0f);
        assertFalse(o.touchDown(1, 600.0f, 300.0f), "links, aber weit vom festen Stick");
        assertTrue(o.touchDown(1, 220.0f, 780.0f));
        assertEquals(180.0f, o.stickOrigin().x(), EPS);
        o.touchMove(1, 180.0f + 110.0f, 780.0f);
        assertEquals(1.0f, o.getAxes().x, EPS);
        assertEquals(180.0f, o.stickOrigin().x(), EPS);
    }

    @Test
    void radialActionButtonsWorkInParallelWithTheStick() {
        VirtualTouchOverlay o = overlay();
        List<String> log = new ArrayList<>();
        o.setOnButton((id, down) -> log.add(id + (down ? "+" : "-")));
        o.addActionButton("jump", "A").addActionButton("attack", "B").addActionButton("use", "X");
        assertTrue(o.getButtonSize() >= 44.0f);
        Vector2f jump = o.buttonCenter("jump");
        Vector2f use = o.buttonCenter("use");
        assertTrue(jump.distance(use) > o.getButtonSize(), "Buttons überlappen nicht");

        assertTrue(o.handle(point(7, PointerPhase.DOWN, 300.0f, 700.0f)));
        assertTrue(o.handle(point(8, PointerPhase.DOWN, jump.x, jump.y)));
        assertTrue(o.isButtonDown("jump"));
        o.handle(point(7, PointerPhase.MOVE, 355.0f, 700.0f));
        assertTrue(o.getAxes().x > 0.3f);
        o.handle(point(8, PointerPhase.UP, jump.x, jump.y));
        assertFalse(o.isButtonDown("jump"));
        assertEquals(List.of("jump+", "jump-"), log);
        assertTrue(o.isStickActive());
        o.handle(point(7, PointerPhase.CANCEL, 0.0f, 0.0f));
        assertFalse(o.isStickActive());
    }

    @Test
    void mouseEmulationDrivesTheSameStickThroughUiDispatch() {
        VirtualTouchOverlay o = overlay().setMouseEmulation(true);
        assertTrue(o.dispatchMouseDown(400.0f, 500.0f, 0));
        o.dispatchMouseMove(455.0f, 500.0f);
        assertEquals((0.5f - 0.15f) / 0.85f, o.getAxes().x, EPS);
        assertTrue(o.dispatchMouseUp(455.0f, 500.0f, 0));
        assertFalse(o.isStickActive());
        VirtualTouchOverlay off = overlay();
        assertFalse(off.dispatchMouseDown(400.0f, 500.0f, 0));
    }
}
