package de.swfdtf.graphics;

import de.swfdtf.graphics.SphereTubeLight.SphereLight;
import de.swfdtf.graphics.SphereTubeLight.TubeLight;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4704}: {@link SphereTubeLight} vergrößert den Specular-Highlight einer Kugellampe
 * proportional zum Radius ohne Energiezuwachs und modelliert langgestreckte Röhrenlichter.
 */
class SphereTubeLightTest {

    @Test
    void sphereHighlightSizeScalesWithRadiusWithoutEnergyGain() {
        double height = 4.0;
        double roughness = 0.20;
        double f0 = 0.04;
        float intensity = 100.0f;

        SphereLight pointRef = new SphereLight(0f, (float) height, 0f, 0.0f, intensity);
        SphereLight small = new SphereLight(0f, (float) height, 0f, 0.25f, intensity);
        SphereLight medium = new SphereLight(0f, (float) height, 0f, 0.50f, intensity);
        SphereLight large = new SphereLight(0f, (float) height, 0f, 1.00f, intensity);

        double energyPoint = integratePlaneSpecular(pointRef, roughness, f0);
        double energySmall = integratePlaneSpecular(small, roughness, f0);
        double energyMedium = integratePlaneSpecular(medium, roughness, f0);
        double energyLarge = integratePlaneSpecular(large, roughness, f0);

        // Energienormierung verhindert jeden Energiezuwachs bei wachsendem Kugelradius.
        assertTrue(energySmall <= energyPoint * 1.001 && energySmall >= energyPoint * 0.80,
                "Kleine Kugel muss energieerhaltend bleiben: " + energySmall + " vs " + energyPoint);
        assertTrue(energyMedium <= energyPoint * 1.001 && energyMedium >= energyPoint * 0.80,
                "Mittlere Kugel muss energieerhaltend bleiben: " + energyMedium + " vs " + energyPoint);
        assertTrue(energyLarge <= energyPoint * 1.001 && energyLarge >= energyPoint * 0.80,
                "Große Kugel muss energieerhaltend bleiben: " + energyLarge + " vs " + energyPoint);

        // Halbwertsradius (FWHM/2) wächst monoton und nahezu proportional zum Radius.
        double fwhmSmall = measureHalfMaxRadius(small, roughness, f0);
        double fwhmMedium = measureHalfMaxRadius(medium, roughness, f0);
        double fwhmLarge = measureHalfMaxRadius(large, roughness, f0);

        assertTrue(fwhmSmall < fwhmMedium && fwhmMedium < fwhmLarge,
                "Highlight-Größe muss mit dem Radius wachsen: "
                        + fwhmSmall + " < " + fwhmMedium + " < " + fwhmLarge);
        double ratioLargeToMedium = fwhmLarge / fwhmMedium;
        assertTrue(ratioLargeToMedium > 1.5 && ratioLargeToMedium < 2.2,
                "Highlight-Wachstum von r=0,5 auf r=1,0 muss proportional sein, Verhältnis: " + ratioLargeToMedium);
    }

    @Test
    void tubeLightElongatesHighlightAlongTubeAxis() {
        TubeLight tube = new TubeLight(-1.5f, 3.0f, 0f, 1.5f, 3.0f, 0f, 0.15f, 100.0f);
        double roughness = 0.25;
        double f0 = 0.04;

        // Punkt entlang der Röhrenachse (x = 1.0, z = 0) bleibt deutlich heller als quer dazu (x = 0, z = 1.0).
        double alongAxis = SphereTubeLight.evaluateTubeSpecular(
                tube, 1.0, 0.0, 0.0, 0, 1, 0, 0, 1, 0, roughness, f0);
        double perpAxis = SphereTubeLight.evaluateTubeSpecular(
                tube, 0.0, 0.0, 1.0, 0, 1, 0, 0, 1, 0, roughness, f0);

        assertTrue(alongAxis > perpAxis * 5.0,
                "Röhrenlicht-Highlight muss entlang der X-Achse stark gestreckt sein: along="
                        + alongAxis + ", perp=" + perpAxis);
    }

    private static double integratePlaneSpecular(SphereLight light, double roughness, double f0) {
        // Radiale Integration 2*pi * int_0^R f(rho) * rho d(rho) auf der Ebene y = 0 bei V = N = (0, 1, 0).
        double maxRho = 8.0;
        int steps = 800;
        double dr = maxRho / steps;
        double sum = 0.0;
        for (int i = 0; i < steps; i++) {
            double rho = (i + 0.5) * dr;
            double spec = SphereTubeLight.evaluateSphereSpecular(
                    light, rho, 0.0, 0.0, 0, 1, 0, 0, 1, 0, roughness, f0);
            sum += 2.0 * Math.PI * rho * spec * dr;
        }
        return sum;
    }

    private static double measureHalfMaxRadius(SphereLight light, double roughness, double f0) {
        double peak = SphereTubeLight.evaluateSphereSpecular(
                light, 0.0, 0.0, 0.0, 0, 1, 0, 0, 1, 0, roughness, f0);
        double threshold = 0.5 * peak;
        double maxRho = 5.0;
        int steps = 1000;
        double dr = maxRho / steps;
        for (int i = 1; i <= steps; i++) {
            double rho = i * dr;
            double val = SphereTubeLight.evaluateSphereSpecular(
                    light, rho, 0.0, 0.0, 0, 1, 0, 0, 1, 0, roughness, f0);
            if (val <= threshold) {
                return rho;
            }
        }
        return maxRho;
    }
}
