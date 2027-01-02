package de.swfdtf.graphics;

import de.swfdtf.graphics.IesProfileLoader.IesProfile;
import de.swfdtf.graphics.IesProfileLoader.ProfileTextureArray;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4705}: {@link IesProfileLoader} parst IES-LM-63-Dateien, packt sie in ein
 * 2D-{@link ProfileTextureArray} und moduliert Spot-/Punktlichter mit unter 3 % Abweichung zur Profilkurve.
 */
class IesProfileLoaderTest {

    @Test
    void renderedLightDistributionMatchesIesProfileCurveWithinThreePercent() {
        // 1) Rotationssymmetrisches Spotlight-Profil (0..90° vertikal, 0° horizontal).
        String spotIes = buildSymmetricSpotIes();
        // 2) Quadranten-symmetrisches Batwing-Profil (0..180° vertikal, 0/45/90° horizontal).
        String batwingIes = buildQuadrantBatwingIes();

        IesProfile spot = IesProfileLoader.parse(spotIes);
        IesProfile batwing = IesProfileLoader.parse(batwingIes);

        assertEquals("IESNA:LM-63-2002", spot.header());
        assertEquals("KAGAYAKI Lab", spot.metadata().get("MANUFAC"));
        assertEquals(1000.0, spot.peakCandela(), 1e-6);

        ProfileTextureArray array = IesProfileLoader.buildTextureArray(List.of(spot, batwing));
        assertEquals(2, array.layerCount());
        assertEquals(IesProfileLoader.DEFAULT_VERTICAL_RESOLUTION, array.verticalResolution());
        assertEquals(IesProfileLoader.DEFAULT_HORIZONTAL_RESOLUTION, array.horizontalResolution());

        // Licht in (0, 2, 0), Abstrahlachse nach unten (0, -1, 0), 0°-Referenzachse +X (1, 0, 0).
        // Wir tasten eine Halbkugel im Abstand 2 m ab und vergleichen gerenderte Lux gegen direkte IES-Kurve.
        double distance = 2.0;
        double maxRelErrorSpot = 0.0;
        double maxRelErrorBatwing = 0.0;

        for (int vDeg = 0; vDeg <= 85; vDeg += 5) {
            double vRad = Math.toRadians(vDeg);
            double sinV = Math.sin(vRad);
            double cosV = Math.cos(vRad);
            for (int hDeg = 0; hDeg < 360; hDeg += 15) {
                double hRad = Math.toRadians(hDeg);
                double dirX = sinV * Math.cos(hRad);
                double dirY = -cosV;
                double dirZ = sinV * Math.sin(hRad);

                double renderedSpotLux = array.modulateIlluminanceLux(
                        0, dirX, dirY, dirZ, 0, -1, 0, 1, 0, 0, distance);
                double expectedSpotLux = spot.sampleCandela(vDeg, hDeg) / (distance * distance);
                double spotErr = Math.abs(renderedSpotLux - expectedSpotLux)
                        / (spot.peakCandela() / (distance * distance));
                maxRelErrorSpot = Math.max(maxRelErrorSpot, spotErr);

                double renderedBatLux = array.modulateIlluminanceLux(
                        1, dirX, dirY, dirZ, 0, -1, 0, 1, 0, 0, distance);
                double expectedBatLux = batwing.sampleCandela(vDeg, hDeg) / (distance * distance);
                double batErr = Math.abs(renderedBatLux - expectedBatLux)
                        / (batwing.peakCandela() / (distance * distance));
                maxRelErrorBatwing = Math.max(maxRelErrorBatwing, batErr);
            }
        }

        assertTrue(maxRelErrorSpot < 0.03,
                "Abweichung des Spot-Profils muss < 3 % sein, war " + (maxRelErrorSpot * 100.0) + " %");
        assertTrue(maxRelErrorBatwing < 0.03,
                "Abweichung des Batwing-Profils muss < 3 % sein, war " + (maxRelErrorBatwing * 100.0) + " %");

        // Oberhalb von 90° emittiert der reine Downlight-Spot 0 Lux.
        double upwardLux = array.modulateIlluminanceLux(0, 0, 1, 0, 0, -1, 0, 1, 0, 0, distance);
        assertEquals(0.0, upwardLux, 1e-6);
    }

    @Test
    void rejectsUnsupportedTiltAndTruncatedData() {
        String withTilt = "IESNA:LM-63-2002\nTILT=INCLUDE\n1 1000 1 2 1 1 2 0 0 0\n";
        assertThrows(IllegalArgumentException.class, () -> IesProfileLoader.parse(withTilt));
        assertThrows(IllegalArgumentException.class,
                () -> IesProfileLoader.parse("IESNA:LM-63-2002\nTILT=NONE\n1 2 3"));
    }

    private static String buildSymmetricSpotIes() {
        StringBuilder sb = new StringBuilder();
        sb.append("IESNA:LM-63-2002\n");
        sb.append("[MANUFAC] KAGAYAKI Lab\n");
        sb.append("[LUMINAIRE] Narrow Spot 30deg\n");
        sb.append("TILT=NONE\n");
        sb.append("1 1200 1.0 19 1 1 2 0.1 0.1 0.05\n");
        sb.append("1.0 1.0 15.0\n");
        for (int v = 0; v <= 90; v += 5) {
            sb.append(v).append(' ');
        }
        sb.append("\n0\n");
        for (int v = 0; v <= 90; v += 5) {
            double rad = Math.toRadians(v);
            double cd = 1000.0 * Math.pow(Math.max(0.0, Math.cos(rad)), 6.0);
            sb.append(String.format(Locale.ROOT, "%.2f ", cd));
        }
        sb.append('\n');
        return sb.toString();
    }

    private static String buildQuadrantBatwingIes() {
        StringBuilder sb = new StringBuilder();
        sb.append("IESNA:LM-63-1995\n");
        sb.append("[LUMINAIRE] Asymmetric Batwing\n");
        sb.append("TILT=NONE\n");
        sb.append("1 2500 1.0 19 3 1 2 0.3 0.6 0.08\n");
        sb.append("1.0 1.0 28.0\n");
        for (int v = 0; v <= 180; v += 10) {
            sb.append(v).append(' ');
        }
        sb.append("\n0 45 90\n");
        double[] hMod = {1.0, 0.85, 0.65};
        for (double mod : hMod) {
            for (int v = 0; v <= 180; v += 10) {
                // Physikalisch konsistente LM-63-Kurve: am Pol v=0° identisch für alle Horizontalebenen,
                // seitliche Batwing-Keule (sin(2v)) variiert je Horizontalebene.
                double cd = v > 90 ? 0.0 : 500.0 + mod * 450.0 * Math.sin(Math.toRadians(v * 2.0));
                sb.append(String.format(Locale.ROOT, "%.2f ", cd));
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
