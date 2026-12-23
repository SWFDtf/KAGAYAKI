package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tests zu {@code #1615}. */
class PhotonCaustics2DTest {

    private static final double N = 1.5;
    private static final double R = 1.0;
    private static final double D = 0.2;

    @Test
    void convexLensFocusesParallelRaysOnAnalyticFocalPoint() {
        PhotonCaustics2D lens = new PhotonCaustics2D(N, R, D);
        double focal = lens.paraxialFocus();
        assertEquals(2.2, focal, 1e-12, "analytische Brennweite f = d + R/(n-1)");
        for (double height : new double[] {0.005, 0.01, 0.03, 0.05}) {
            double hit = lens.focusX(height);
            assertEquals(focal, hit, 0.01 * focal, "Strahl in Höhe " + height + " muss den Brennpunkt f treffen");
            assertEquals(focal, lens.focusX(-height), 0.01 * focal, "Symmetrie um die Achse");
        }
    }

    @Test
    void rejectsHeightsOutsideSphereAndInvalidGeometry() {
        PhotonCaustics2D lens = new PhotonCaustics2D(N, R, D);
        assertThrows(IllegalArgumentException.class, () -> lens.focusX(1.5));
        assertThrows(IllegalArgumentException.class, () -> new PhotonCaustics2D(1.0, R, D));
        assertThrows(IllegalArgumentException.class, () -> new PhotonCaustics2D(N, 0.0, D));
    }
}
