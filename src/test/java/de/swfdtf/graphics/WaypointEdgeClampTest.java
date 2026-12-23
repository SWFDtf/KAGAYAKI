package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaypointEdgeClampTest {

    private static final double W = 1920.0;
    private static final double H = 1080.0;
    private static final double MARGIN = 40.0;
    private static final double CX = W / 2.0;
    private static final double CY = H / 2.0;
    private static final double RX = CX - MARGIN;
    private static final double RY = CY - MARGIN;

    @Test
    void visibleTargetInFrontStaysWhereItProjects() {
        WaypointEdgeClamp.Placement p = WaypointEdgeClamp.place(0.0, 0.0, 1.0, W, H, MARGIN, 0.0);
        assertTrue(p.onScreen());
        assertFalse(p.behindCamera());
        assertEquals(CX, p.x(), 1e-9);
        assertEquals(CY, p.y(), 1e-9);
    }

    @Test
    void offscreenTargetInFrontClampsOntoTheEllipseAtTheEdge() {
        WaypointEdgeClamp.Placement right = WaypointEdgeClamp.place(3.0, 0.0, 1.0, W, H, MARGIN, 0.0);
        assertFalse(right.onScreen());
        assertEquals(CX + RX, right.x(), 1e-6);
        assertEquals(CY, right.y(), 1e-6);

        WaypointEdgeClamp.Placement diagonal = WaypointEdgeClamp.place(2.0, 1.5, 1.0, W, H, MARGIN, 0.0);
        double ellipse = Math.pow((diagonal.x() - CX) / RX, 2) + Math.pow((diagonal.y() - CY) / RY, 2);
        assertEquals(1.0, ellipse, 1e-9, "liegt auf der Bildrand-Ellipse");
    }

    @Test
    void targetBehindTheCameraIsNotMirroredIntoTheCenterButStaysOnTheBottomEdge() {
        WaypointEdgeClamp.Placement right = WaypointEdgeClamp.place(0.5, 0.2, -1.0, W, H, MARGIN, 0.0);
        assertTrue(right.behindCamera());
        assertEquals(H - MARGIN, right.y(), 1e-9, "am unteren Rand");
        assertTrue(right.x() > CX + 100.0, "rechts bleibt rechts, keine Spiegelung: " + right.x());

        WaypointEdgeClamp.Placement left = WaypointEdgeClamp.place(-0.5, 0.2, -1.0, W, H, MARGIN, 0.0);
        assertEquals(H - MARGIN, left.y(), 1e-9);
        assertTrue(left.x() < CX - 100.0, "links bleibt links: " + left.x());
    }

    @Test
    void heightIndicatorShowsDirectionOfTheTarget() {
        assertEquals(WaypointEdgeClamp.ARROW_UP,
                WaypointEdgeClamp.place(0.0, 0.0, 1.0, W, H, MARGIN, 3.0).heightArrow());
        assertEquals(WaypointEdgeClamp.ARROW_DOWN,
                WaypointEdgeClamp.place(0.0, 0.0, 1.0, W, H, MARGIN, -1.0).heightArrow());
        assertEquals("", WaypointEdgeClamp.place(0.0, 0.0, 1.0, W, H, MARGIN, 0.0).heightArrow());
    }

    @Test
    void invalidHudSizeOrMarginIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> WaypointEdgeClamp.place(0.0, 0.0, 1.0, 0.0, H, MARGIN, 0.0));
        assertThrows(IllegalArgumentException.class,
                () -> WaypointEdgeClamp.place(0.0, 0.0, 1.0, W, H, 600.0, 0.0));
    }
}
