package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1180}: Weicher Blob aus Feder-Masse-Ring mit idealem Gasdruck.
 */
class SoftBodyBlob2DTest {

    @Test
    @DisplayName("#1180 Fläche erholt sich nach Stauchung innerhalb von 0,5 s um mindestens 50 % der Abweichung")
    void areaRecoversHalfTheDeficitWithinHalfSecond() {
        SoftBodyBlob2D blob = new SoftBodyBlob2D(24, 0.0, 0.0, 1.0, 40.0, 200.0, 2.0);
        blob.compress(0.8);
        double compressed = blob.area();
        double reference = blob.referenceArea();
        double target = compressed + 0.5 * (reference - compressed);
        double dt = 1.0 / 240.0;
        boolean recovered = false;
        for (int step = 0; step < 120 && !recovered; step++) {
            blob.step(dt);
            recovered = blob.area() >= target;
        }
        assertTrue(recovered, "Fläche muss innerhalb von 0,5 s um die Hälfte der Abweichung zurückkehren");
    }

    @Test
    @DisplayName("#1180 ungestauchter Blob bleibt in der Ausgangsfläche")
    void undisturbedBlobKeepsReferenceArea() {
        SoftBodyBlob2D blob = new SoftBodyBlob2D(24, 0.0, 0.0, 1.0, 40.0, 200.0, 2.0);
        for (int step = 0; step < 240; step++) {
            blob.step(1.0 / 240.0);
        }
        assertTrue(Math.abs(blob.area() - blob.referenceArea()) < 1.0e-6 * blob.referenceArea(),
                "Im Ruhezustand darf sich die Fläche nicht ändern");
    }
}
