package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1818}: Eine zehnfach größere Steifigkeit (Compliance durch zehn geteilt) bleibt bei 60 Hz
 * numerisch stabil; nichts explodiert.
 */
class XpbdSystem3DTest {

    private static final double DT = 1.0 / 60.0;
    private static final int STEPS = 600;
    private static final Vec3 GRAVITY = new Vec3(0.0, -9.81, 0.0);

    private static XpbdSystem3D rope(int n, double segment, double compliance) {
        XpbdSystem3D sys = new XpbdSystem3D(n, n - 1);
        for (int i = 0; i < n; i++) {
            sys.setParticle(i, new Vec3(0.0, -i * segment, 0.0), i == 0 ? 0.0 : 1.0);
        }
        for (int i = 0; i + 1 < n; i++) {
            sys.addDistance(i, i + 1, segment, compliance);
        }
        return sys;
    }

    private static XpbdSystem3D cloth(int side, double spacing, double compliance) {
        int n = side * side;
        int edges = 2 * side * (side - 1);
        XpbdSystem3D sys = new XpbdSystem3D(n, edges);
        for (int j = 0; j < side; j++) {
            for (int i = 0; i < side; i++) {
                sys.setParticle(j * side + i, new Vec3(i * spacing, 0.0, -j * spacing), j == 0 ? 0.0 : 1.0);
            }
        }
        for (int j = 0; j < side; j++) {
            for (int i = 0; i < side; i++) {
                int p = j * side + i;
                if (i + 1 < side) {
                    sys.addDistance(p, p + 1, spacing, compliance);
                }
                if (j + 1 < side) {
                    sys.addDistance(p, p + side, spacing, compliance);
                }
            }
        }
        return sys;
    }

    @Test
    void tenTimesStifferRopeStaysFiniteAndBoundedAt60Hz() {
        double soft = 1e-4;
        double stiff = soft / 10.0;
        XpbdSystem3D softRope = rope(30, 0.5, soft);
        XpbdSystem3D stiffRope = rope(30, 0.5, stiff);
        for (int s = 0; s < STEPS; s++) {
            softRope.step(DT, 20, GRAVITY);
            stiffRope.step(DT, 20, GRAVITY);
        }
        assertTrue(stiffRope.isFinite(), "steifes Seil nicht endlich");
        assertTrue(stiffRope.maxSpeed() < 50.0, "Geschwindigkeit " + stiffRope.maxSpeed());
        assertTrue(stiffRope.maxStretch() < 1.1, "Dehnung " + stiffRope.maxStretch());
        assertTrue(softRope.isFinite() && softRope.maxStretch() < 1.5, "weiches Seil");
    }

    @Test
    void tenTimesStifferClothStaysFiniteAndBoundedAt60Hz() {
        double soft = 1e-4;
        double stiff = soft / 10.0;
        XpbdSystem3D softCloth = cloth(8, 0.25, soft);
        XpbdSystem3D stiffCloth = cloth(8, 0.25, stiff);
        for (int s = 0; s < STEPS; s++) {
            softCloth.step(DT, 20, GRAVITY);
            stiffCloth.step(DT, 20, GRAVITY);
        }
        assertTrue(stiffCloth.isFinite(), "steifer Stoff nicht endlich");
        assertTrue(stiffCloth.maxSpeed() < 50.0, "Geschwindigkeit " + stiffCloth.maxSpeed());
        assertTrue(stiffCloth.maxStretch() < 1.1, "Dehnung " + stiffCloth.maxStretch());
    }
}
