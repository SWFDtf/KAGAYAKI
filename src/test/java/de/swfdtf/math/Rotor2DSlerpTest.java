package de.swfdtf.math;

import de.swfdtf.math.KagayakiMath2D.Rotor2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanz {@code #1099}: Rotor-Norm nach 10 000 Multiplikationen und Kürzestweg-SLERP. */
class Rotor2DSlerpTest {

    @Test
    void tenThousandMultiplicationsKeepUnitNormAfterRenormalization() {
        double step = 0.00123;
        Rotor2D acc = new Rotor2D();
        Rotor2D rot = new Rotor2D().setAngle(step);
        Rotor2D tmp = new Rotor2D();
        for (int i = 0; i < 10_000; i++) {
            tmp.mul(acc, rot);
            acc.set(tmp).normalize();
        }
        assertEquals(1.0, Math.sqrt(acc.s * acc.s + acc.b * acc.b), 1e-6);
        double total = 10_000 * step;
        assertEquals(Math.cos(total), Math.cos(acc.angle()), 1e-6);
        assertEquals(Math.sin(total), Math.sin(acc.angle()), 1e-6);
    }

    @Test
    void slerpTakesShortestPathAndIsUnitAtAllParameters() {
        Rotor2D p = new Rotor2D().setAngle(0.1);
        Rotor2D q = new Rotor2D().setAngle(2.0 * Math.PI - 0.1);
        Rotor2D mid = new Rotor2D().slerp(p, q, 0.5);
        assertEquals(1.0, Math.sqrt(mid.s * mid.s + mid.b * mid.b), 1e-12);
        assertEquals(1.0, Math.abs(Math.cos(mid.angle())), 1e-9);
        assertEquals(0.0, Math.sin(mid.angle()), 1e-9);
        for (double t = 0.0; t <= 1.0; t += 0.1) {
            Rotor2D r = new Rotor2D().slerp(p, q, t);
            assertEquals(1.0, Math.sqrt(r.s * r.s + r.b * r.b), 1e-12);
        }
        Rotor2D target = new Rotor2D().setAngle(1.0);
        Rotor2D end = new Rotor2D().slerp(p, target, 1.0);
        assertEquals(target.s, end.s, 1e-12);
        assertEquals(target.b, end.b, 1e-12);
    }
}
