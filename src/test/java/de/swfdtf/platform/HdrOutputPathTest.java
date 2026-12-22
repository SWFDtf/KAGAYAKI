package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft Modusauswahl, Headroom und Begrenzung des HDR-Ausgabepfads ({@code #5537}) rechnerisch. Eine Messung über
 * SDR-Weiß auf einem HDR-Monitor ist damit nicht belegt.
 */
class HdrOutputPathTest {

    private static final float EPS = 1e-4f;

    @Test
    void selectsScrgbOnWindowsEdrOnMacAndSdrOtherwise() {
        assertEquals(HdrOutputPath.Mode.SCRGB_WINDOWS, HdrOutputPath.select(HostOs.WINDOWS, true));
        assertEquals(HdrOutputPath.Mode.EDR_MACOS, HdrOutputPath.select(HostOs.MACOS, true));
        assertEquals(HdrOutputPath.Mode.SDR, HdrOutputPath.select(HostOs.LINUX, true));
        assertEquals(HdrOutputPath.Mode.SDR, HdrOutputPath.select(HostOs.WINDOWS, false));
    }

    @Test
    void headroomIsPeakOverSdrWhiteAndAtLeastOne() {
        assertEquals(1000f / 203f, HdrOutputPath.headroom(1000f, 203f), EPS);
        assertEquals(1f, HdrOutputPath.headroom(100f, 203f), EPS);
        assertThrows(IllegalArgumentException.class, () -> HdrOutputPath.headroom(0f, 203f));
    }

    @Test
    void hdrValuesAboveSdrWhiteSurviveUpToTheCeiling() {
        float ceiling = HdrOutputPath.ceiling(HdrOutputPath.Mode.SCRGB_WINDOWS, 1000f, 203f);
        assertEquals(2f, HdrOutputPath.clamp(2f, ceiling), EPS);
        assertEquals(ceiling, HdrOutputPath.clamp(10f, ceiling), EPS);
        assertEquals(0f, HdrOutputPath.clamp(Float.NaN, ceiling), EPS);
    }

    @Test
    void sdrModeClampsToSdrWhite() {
        float ceiling = HdrOutputPath.ceiling(HdrOutputPath.Mode.SDR, 1000f, 203f);
        assertEquals(1f, ceiling, EPS);
        assertEquals(1f, HdrOutputPath.clamp(3f, ceiling), EPS);
    }
}
