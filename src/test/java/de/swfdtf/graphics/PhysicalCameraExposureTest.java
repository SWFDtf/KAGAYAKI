package de.swfdtf.graphics;

import de.swfdtf.graphics.PhysicalCameraExposure.CalibrationMode;
import de.swfdtf.graphics.PhysicalCameraExposure.CameraSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4702}: {@link PhysicalCameraExposure} berechnet {@code EV100} aus Blende,
 * Verschlusszeit und ISO, rechnet photometrische Einheiten korrekt um und belichtet eine 18-%-Referenz-Graukarte
 * unter 100 000 Lux Sonnenlicht bei EV 15 korrekt auf ~18 % linear.
 */
class PhysicalCameraExposureTest {

    @Test
    void sunlight100kLuxAtEv15Exposes18PercentGreyCardAccurately() {
        PhysicalCameraExposure exposure = new PhysicalCameraExposure(CalibrationMode.STANDARD_INCIDENT);

        // Exaktes EV 15: f/16, 1/128 s, ISO 100.
        double ev15 = PhysicalCameraExposure.computeEv100(CameraSettings.ev15());
        assertEquals(15.0, ev15, 1e-9);

        // 100 000 Lux senkrecht auf diffuse 18-%-Referenz-Graukarte -> L = 100000 * 0.18 / pi ≈ 5729,58 cd/m^2.
        double cardLuminance = PhysicalCameraExposure.directionalIlluminanceToLuminance(
                PhysicalCameraExposure.SUNLIGHT_LUX, PhysicalCameraExposure.MIDDLE_GREY_ALBEDO, 1.0);
        assertEquals(5729.578, cardLuminance, 0.01);

        double exposedAtEv15 = exposure.exposeLuminance(cardLuminance, ev15);
        assertEquals(0.18, exposedAtEv15, 0.01,
                "18-%-Graukarte bei 100 000 Lux und EV 15 muss nahe 0,18 linear liegen, war " + exposedAtEv15);

        // Sunny-16-Regel (f/16, 1/125 s, ISO 100 -> EV ≈ 14,966) liegt innerhalb von 1 % an 0,18.
        double exposedSunny16 = exposure.exposeLuminance(
                cardLuminance, PhysicalCameraExposure.computeEv100(CameraSettings.sunny16()));
        assertEquals(0.18, exposedSunny16, 0.002);

        // sRGB-Wert der korrekt belichteten 18-%-Graukarte liegt nahe 0,46 (~mittleres Grau).
        double srgb = PhysicalCameraExposure.linearToSrgb(exposedAtEv15);
        assertTrue(srgb > 0.44 && srgb < 0.48, "erwartetes sRGB-Mittelgrau ~0,46, war " + srgb);
    }

    @Test
    void evStopsAndPhotometricConversionsArePhysicallyConsistent() {
        PhysicalCameraExposure exposure = new PhysicalCameraExposure();

        // +1 EV halbiert die Belichtung, -1 EV verdoppelt sie.
        assertEquals(0.5, exposure.exposureFactor(16.0) / exposure.exposureFactor(15.0), 1e-12);
        assertEquals(2.0, exposure.exposureFactor(14.0) / exposure.exposureFactor(15.0), 1e-12);

        // Verdoppelung der ISO verringert EV100 um genau 1 Blendenstufe.
        double evIso100 = PhysicalCameraExposure.computeEv100(8.0, 1.0 / 250.0, 100.0);
        double evIso200 = PhysicalCameraExposure.computeEv100(8.0, 1.0 / 250.0, 200.0);
        assertEquals(1.0, evIso100 - evIso200, 1e-12);

        // Isotropes 1000-Lumen-Punktlicht in 2 m Abstand: I = 1000/(4*pi) cd, E = I / 4 Lux.
        double cd = PhysicalCameraExposure.lumensToCandela(1000.0);
        double luxAt2m = PhysicalCameraExposure.candelaToIlluminance(cd, 2.0);
        assertEquals(1000.0 / (16.0 * Math.PI), luxAt2m, 1e-9);

        // Spotlight mit 90°-Halbwinkel (Halbkugel): Raumwinkel = 2*pi -> doppelt so viele Candela wie Punktlicht.
        double spotCd = PhysicalCameraExposure.spotLumensToCandela(1000.0, Math.PI / 2.0);
        assertEquals(2.0 * cd, spotCd, 1e-9);

        // Auto-Exposure trifft den Ziel-Grauwert exakt.
        double autoEv = exposure.computeEv100FromLuminance(500.0, 0.18);
        assertEquals(0.18, exposure.exposeLuminance(500.0, autoEv), 1e-12);

        assertThrows(IllegalArgumentException.class, () -> PhysicalCameraExposure.computeEv100(0.0, 0.01, 100.0));
    }
}
