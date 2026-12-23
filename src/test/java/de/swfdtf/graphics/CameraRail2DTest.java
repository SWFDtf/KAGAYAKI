package de.swfdtf.graphics;

import de.swfdtf.math.CentripetalSpline2D;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1149}: Kamera-Schiene mit Look-Target-Blending und C1-stetigem Sichtfeld.
 */
class CameraRail2DTest {

    private static CameraRail2D railFixture() {
        CentripetalSpline2D spline = CentripetalSpline2D.catmullRom(
                new double[] {0.0, 0.0, 2.0, 1.0, 4.0, 0.0, 6.0, -1.0, 8.0, 0.0});
        return new CameraRail2D(spline);
    }

    @Test
    @DisplayName("#1149 Kamera verlässt niemals die Schiene")
    void cameraStaysOnRail() {
        CameraRail2D rail = railFixture();
        CentripetalSpline2D spline = CentripetalSpline2D.catmullRom(
                new double[] {0.0, 0.0, 2.0, 1.0, 4.0, 0.0, 6.0, -1.0, 8.0, 0.0});
        Random random = new Random(7);
        for (int i = 0; i < 1000; i++) {
            double u = rail.project(random.nextDouble() * 12.0 - 2.0, random.nextDouble() * 6.0 - 3.0);
            assertTrue(u >= spline.domainStart() - 1.0e-12 && u <= spline.domainEnd() + 1.0e-12,
                    "Parameter liegt außerhalb der Schiene: " + u);
            double[] cam = rail.position(u, null);
            double[] onRail = spline.point(u, new double[2]);
            assertEquals(onRail[0], cam[0], 1.0e-12);
            assertEquals(onRail[1], cam[1], 1.0e-12);
        }
    }

    @Test
    @DisplayName("#1149 Projektion trifft die nächstgelegene Schienenstelle")
    void projectionFindsNearestRailPoint() {
        CameraRail2D rail = railFixture();
        double[] target = new double[2];
        double u = rail.project(2.0, 1.0);
        rail.position(u, target);
        assertEquals(2.0, target[0], 1.0e-3);
        assertEquals(1.0, target[1], 1.0e-3);
    }

    @Test
    @DisplayName("#1149 Look-Target blendet zwischen Spieler und Point-of-Interest")
    void lookTargetBlendsBetweenPlayerAndPoi() {
        double[] half = CameraRail2D.lookTarget(0.0, 0.0, 10.0, 4.0, 0.5, null);
        assertEquals(5.0, half[0], 1.0e-12);
        assertEquals(2.0, half[1], 1.0e-12);
        double[] none = CameraRail2D.lookTarget(1.0, 2.0, 10.0, 4.0, -3.0, null);
        assertEquals(1.0, none[0], 1.0e-12);
        assertEquals(2.0, none[1], 1.0e-12);
    }

    @Test
    @DisplayName("#1149 Sichtfeldübergang ist an den Grenzen C1-stetig")
    void fovTransitionIsC1AtBoundaries() {
        double h = 1.0e-6;
        double slopeAtStart = (CameraRail2D.blendFov(60.0, 90.0, h) - CameraRail2D.blendFov(60.0, 90.0, 0.0)) / h;
        double slopeAtEnd = (CameraRail2D.blendFov(60.0, 90.0, 1.0) - CameraRail2D.blendFov(60.0, 90.0, 1.0 - h)) / h;
        assertEquals(0.0, slopeAtStart, 1.0e-4);
        assertEquals(0.0, slopeAtEnd, 1.0e-4);
        assertEquals(60.0, CameraRail2D.blendFov(60.0, 90.0, 0.0), 1.0e-12);
        assertEquals(90.0, CameraRail2D.blendFov(60.0, 90.0, 1.0), 1.0e-12);
        assertEquals(75.0, CameraRail2D.blendFov(60.0, 90.0, 0.5), 1.0e-12);
    }
}
