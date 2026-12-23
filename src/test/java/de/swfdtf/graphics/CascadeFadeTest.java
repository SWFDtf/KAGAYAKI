package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1666}: Entlang des Bodens kein Sprung der Kantenschärfe an Kaskadengrenzen; sauberes Ausblenden. */
class CascadeFadeTest {

    private static final Vec3 LIGHT = new Vec3(0, -1, 0);

    /** Schattenwerfer in y = 2: Halbraum x &lt; 0. */
    private static double caster(Vec3 o, Vec3 d, double max) {
        double t = (2.0 - o.y()) / d.y();
        return t >= 0 && t <= max && o.x() + d.x() * t < 0 ? t : Double.POSITIVE_INFINITY;
    }

    private static CascadedShadowMaps maps() {
        CascadedShadowMaps maps = new CascadedShadowMaps(256, 0.5, 20).blendOverlap(0.25);
        maps.update(new Vec3(0, 1.7, 0), new Vec3(0, 0, -1), 60, 1.0, 0.1, 60, LIGHT, CascadeFadeTest::caster);
        return maps;
    }

    /** Breite der Schattenkante quer zum Boden in der Tiefe {@code depth}. */
    private static double edgeWidth(double depth, java.util.function.ToDoubleFunction<Vec3> vis) {
        double sum = 0;
        double step = 0.002;
        for (double x = -0.8; x < 0.8; x += step) {
            double v = vis.applyAsDouble(new Vec3(x, 0, -depth));
            sum += v * (1 - v) * step;
        }
        return sum;
    }

    @Test
    void edgeSharpnessHasNoKinkAtSplitsUnlikeHardSelection() {
        CascadedShadowMaps maps = maps();
        CascadeFade fade = new CascadeFade(maps, 0.2);
        double split = maps.cascade(1).splitFar();
        double blendedJump = 0;
        double hardJump = 0;
        double lastBlended = -1;
        double lastHard = -1;
        for (double z = split * 0.75; z < split * 1.05; z += split * 0.002) {
            double depth = z;
            double b = edgeWidth(z, p -> fade.visibility(p, depth, 0.05));
            double h = edgeWidth(z, p -> maps.visibility(maps.selectCascade(depth), p, 0.05));
            if (lastBlended >= 0) {
                blendedJump = Math.max(blendedJump, Math.abs(b - lastBlended));
                hardJump = Math.max(hardJump, Math.abs(h - lastHard));
            }
            lastBlended = b;
            lastHard = h;
        }
        assertTrue(hardJump > 0, "Kontrollfall zeigt einen Knick");
        assertTrue(blendedJump < hardJump * 0.3, blendedJump + " vs " + hardJump);
    }

    @Test
    void shadowFadesToLitAtTheMaximumRadius() {
        CascadedShadowMaps maps = maps();
        CascadeFade fade = new CascadeFade(maps, 0.2);
        Vec3 shadowed = new Vec3(-0.5, 0, -50);
        assertEquals(0.0, fade.visibility(shadowed, 45, 0.05), 1e-9);
        double half = fade.visibility(shadowed, 54, 0.05);
        assertTrue(half > 0.1 && half < 0.9);
        assertEquals(1.0, fade.visibility(shadowed, 59.9999, 0.05), 1e-6);
    }
}
