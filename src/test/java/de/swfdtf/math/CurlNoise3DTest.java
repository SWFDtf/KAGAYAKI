package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1748}: die numerische Divergenz des abgetasteten Wirbelfeldes liegt überall unter {@code 1e-3}. */
class CurlNoise3DTest {

    private static final double H = 1e-3;

    @Test
    void sampledCurlFieldHasNumericalDivergenceBelowOneThousandth() {
        CurlNoise3D field = new CurlNoise3D(748L);
        Random rnd = new Random(2L);
        double worst = 0.0;
        double maxSpeed = 0.0;
        for (int i = 0; i < 400; i++) {
            double x = rnd.nextDouble() * 20 - 10;
            double y = rnd.nextDouble() * 20 - 10;
            double z = rnd.nextDouble() * 20 - 10;
            double div = (field.velocity(x + H, y, z).x() - field.velocity(x - H, y, z).x()) / (2 * H)
                    + (field.velocity(x, y + H, z).y() - field.velocity(x, y - H, z).y()) / (2 * H)
                    + (field.velocity(x, y, z + H).z() - field.velocity(x, y, z - H).z()) / (2 * H);
            worst = Math.max(worst, Math.abs(div));
            maxSpeed = Math.max(maxSpeed, field.velocity(x, y, z).length());
        }
        assertTrue(worst < 1e-3, "max |div| = " + worst);
        assertTrue(maxSpeed > 0.1, "Feld zu schwach: " + maxSpeed);
    }
}
