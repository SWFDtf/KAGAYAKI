package de.swfdtf.ai;

import de.swfdtf.ai.PerceptionSightSensor.Bone;
import de.swfdtf.ai.PerceptionSightSensor.Result;
import de.swfdtf.ai.PerceptionSightSensor.Zone;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt das Akzeptanzkriterium von {@code #4438}: Halbdeckung, Vollwand, Zonen und Stufenreihenfolge. */
final class PerceptionSightSensorTest {

    private static final double EYE_X = 0.0;
    private static final double EYE_Y = 1.7;
    private static final double EYE_Z = 0.0;

    private final PerceptionSightSensor sensor = new PerceptionSightSensor(15.0, 60.0, 30.0);

    /** Kopf, Becken und Füße eines stehenden Ziels auf (x, z). */
    private static double[] bones(double x, double z) {
        return new double[] {x, 1.7, z, x, 0.9, z, x, 0.0, z};
    }

    private Result look(double x, double z, SightOccluder occluders) {
        return sensor.evaluate(EYE_X, EYE_Y, EYE_Z, 1.0, 0.0, 0.0, bones(x, z), occluders);
    }

    @Test
    void halfHeightCoverBlocksFeetAndPelvisButHeadStaysVisible() {
        AabbOccluder cover = new AabbOccluder(5.0, 0.0, -5.0, 5.5, 1.3, 5.0);
        double[] b = bones(8.0, 0.0);

        assertTrue(cover.blocks(EYE_X, EYE_Y, EYE_Z, b[6], b[7], b[8]), "Füße müssen verdeckt sein");
        assertTrue(cover.blocks(EYE_X, EYE_Y, EYE_Z, b[3], b[4], b[5]), "Becken muss verdeckt sein");
        assertFalse(cover.blocks(EYE_X, EYE_Y, EYE_Z, b[0], b[1], b[2]), "Kopf muss frei sein");

        Result result = look(8.0, 0.0, cover);
        assertTrue(result.detected(), "Ziel hinter Halbdeckung muss erkannt werden");
        assertEquals(Bone.HEAD, result.visibleBone(), "Erkennung muss über den Kopf-Raycast erfolgen");
        assertEquals(Zone.FOVEAL, result.zone());
    }

    @Test
    void fullWallHidesTargetAcrossAWideSweepOfPositionsAndOffsets() {
        AabbOccluder wall = new AabbOccluder(5.0, 0.0, -10.0, 5.5, 3.0, 10.0);
        int checked = 0;
        for (double x = 7.0; x <= 12.0; x += 1.0) {
            for (double z = -3.0; z <= 3.0; z += 1.0) {
                Result result = look(x, z, wall);
                assertNotEquals(Zone.NONE, result.zone(), "Stufe 1 muss das Ziel im Kegel finden: x=" + x + " z=" + z);
                assertFalse(result.detected(), "Vollwand muss verdecken: x=" + x + " z=" + z);
                assertEquals(3, result.raycasts(), "alle drei Knochen müssen geprüft worden sein");
                checked++;
            }
        }
        assertEquals(42, checked, "6 Positionen x 7 Querversätze");
    }

    @Test
    void targetInsideConeWithClearLineIsDetectedOnFovealAndPeripheralBands() {
        Result foveal = look(10.0, 1.76, SightOccluder.NONE);
        assertEquals(Zone.FOVEAL, foveal.zone());
        assertTrue(foveal.detected());

        Result peripheral = look(10.0, 10.0, SightOccluder.NONE);
        assertEquals(Zone.PERIPHERAL, peripheral.zone());
        assertTrue(peripheral.detected());
        assertEquals(Bone.HEAD, peripheral.visibleBone());
        assertEquals(1, peripheral.raycasts());
    }

    @Test
    void targetOutsideConeWithClearLineIsNotDetectedAndNeedsNoRaycast() {
        Result result = look(2.0, 11.3, SightOccluder.NONE);
        assertEquals(Zone.NONE, result.zone());
        assertFalse(result.detected());
        assertNull(result.visibleBone());
        assertEquals(0, result.raycasts(), "Stufe 2 darf außerhalb des Kegels nicht laufen");
    }
}
