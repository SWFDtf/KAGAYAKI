package de.swfdtf.xr;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #6061}: Sitzprofil senkt die Bühne passend zur Augenhöhe ab.
 */
class XrPlayProfileLayoutTest {

    @Test
    void seatedProfileLowersStageToMatchEyeHeight() {
        XrPlayProfileLayout.Layout standing = XrPlayProfileLayout.compute(XrPlayProfile.STANDING);
        XrPlayProfileLayout.Layout seated = XrPlayProfileLayout.compute(XrPlayProfile.SEATED);

        assertEquals(0.0f, standing.stageElevationMeters(), 1e-4f);
        assertEquals(-0.50f, seated.stageElevationMeters(), 1e-4f);
        assertTrue(seated.stageOrigin().py() < standing.stageOrigin().py());

        XrPose standingChar = XrPlayProfileLayout.placeStageElement(standing, 0.0f, 1.5f, 0.0f);
        XrPose seatedChar = XrPlayProfileLayout.placeStageElement(seated, 0.0f, 1.5f, 0.0f);
        assertEquals(0.50f, standingChar.py() - seatedChar.py(), 1e-4f);
    }

    @Test
    void customMeasuredEyeHeightAndRoomScaleBehaveCorrectly() {
        XrPlayProfileLayout.Layout customSeated = XrPlayProfileLayout.compute(XrPlayProfile.SEATED, 1.05f);
        assertEquals(-0.60f, customSeated.stageElevationMeters(), 1e-4f);

        XrPlayProfileLayout.Layout roomScale = XrPlayProfileLayout.compute(XrPlayProfile.ROOM_SCALE, 1.80f);
        assertEquals(0.0f, roomScale.stageElevationMeters(), 1e-4f);
        assertEquals(2.0f, roomScale.safeRadiusMeters(), 1e-4f);
    }

    @Test
    void rejectsImplausibleEyeHeight() {
        assertThrows(IllegalArgumentException.class,
                () -> XrPlayProfileLayout.compute(XrPlayProfile.SEATED, 0.1f));
        assertThrows(IllegalArgumentException.class,
                () -> XrPlayProfileLayout.compute(XrPlayProfile.STANDING, 3.0f));
    }
}
