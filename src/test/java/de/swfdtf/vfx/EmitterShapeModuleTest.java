package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.function.Consumer;
import java.util.function.Predicate;

import static de.swfdtf.vfx.VfxTestAssets.asset;
import static de.swfdtf.vfx.VfxTestAssets.burst;
import static de.swfdtf.vfx.VfxTestAssets.life;
import static de.swfdtf.vfx.VfxTestAssets.world;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #4846}: Chi-Quadrat-Test der Gleichverteilung auf der Kugeloberfläche. */
class EmitterShapeModuleTest {

    private static final int SAMPLES = 100_000;
    private static final int BANDS = 10;
    private static final int SECTORS = 20;

    /** Kritischer Wert nach Wilson-Hilferty für Signifikanzniveau 0,001. */
    private static double critical(int df) {
        double c = 2.0 / (9.0 * df);
        return df * Math.pow(1.0 - c + 3.0902 * Math.sqrt(c), 3);
    }

    /**
     * Chi-Quadrat über flächengleiche Zellen (Höhenbänder × Sektoren um die Achse {@code axis}).
     */
    private static double chiSquare(Consumer<float[]> source, int axis) {
        int[] cells = new int[BANDS * SECTORS];
        float[] p = new float[3];
        for (int i = 0; i < SAMPLES; i++) {
            source.accept(p);
            double len = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
            double z = p[axis] / len;
            double phi = Math.atan2(p[(axis + 2) % 3], p[(axis + 1) % 3]) + Math.PI;
            int band = Math.min(BANDS - 1, (int) ((z + 1.0) / 2.0 * BANDS));
            int sector = Math.min(SECTORS - 1, (int) (phi / (2.0 * Math.PI) * SECTORS));
            cells[band * SECTORS + sector]++;
        }
        double expected = (double) SAMPLES / cells.length;
        double chi = 0;
        for (int observed : cells) {
            chi += (observed - expected) * (observed - expected) / expected;
        }
        return chi;
    }

    @Test
    void sphereSurfaceIsUniformByChiSquareWithHundredThousandSamples() {
        assertEquals(149.45, critical(100), 0.2, "Näherung gegen Tabellenwert");
        double limit = critical(BANDS * SECTORS - 1);
        EmitterShapeModule sphere = new EmitterShapeModule.Sphere(2.5f);
        for (int axis = 0; axis < 3; axis++) {
            VfxRandomStream source = new VfxRandomStream(7L, 1L);
            double chi = chiSquare(out -> sphere.sample(source, out), axis);
            System.out.printf("#4846 chi² Achse %d = %.1f (kritisch %.1f)%n", axis, chi, limit);
            assertTrue(chi < limit, "chi² " + chi);
        }
        VfxRandomStream rng = new VfxRandomStream(1L, 1L);
        float[] p = new float[3];
        for (int i = 0; i < 1000; i++) {
            sphere.sample(rng, p);
            assertEquals(2.5, Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]), 1e-5);
        }
    }

    @Test
    void chiSquareRejectsProjectedCubeSamples() {
        // Negativkontrolle: auf die Kugel projizierte Würfelpunkte sind nicht gleichverteilt
        VfxRandomStream rng = new VfxRandomStream(7L, 1L);
        double chi = chiSquare(out -> {
            for (int k = 0; k < 3; k++) {
                out[k] = rng.nextFloat() * 2f - 1f;
            }
        }, 2);
        assertTrue(chi > critical(BANDS * SECTORS - 1), "chi² " + chi);
    }

    private static double fraction(EmitterShapeModule shape, Predicate<float[]> condition) {
        VfxRandomStream rng = new VfxRandomStream(11L, 3L);
        float[] p = new float[3];
        int hits = 0;
        for (int i = 0; i < SAMPLES; i++) {
            shape.sample(rng, p);
            if (condition.test(p)) {
                hits++;
            }
        }
        return (double) hits / SAMPLES;
    }

    @Test
    void otherShapesAreDistributedByAreaOrLength() {
        assertEquals(1.0, fraction(new EmitterShapeModule.Point(), p -> p[0] == 0f && p[1] == 0f && p[2] == 0f));
        // Kegel: halbe Mantelfläche liegt oberhalb der Höhe h·sqrt(1/2)
        assertEquals(0.5, fraction(new EmitterShapeModule.Cone(1f, 2f), p -> p[1] < 2.0 * Math.sqrt(0.5)), 0.01);
        // Quader 1×2×3 (halbe Maße): Flächenanteil der X-Seiten = 6/11
        assertEquals(6.0 / 11.0, fraction(new EmitterShapeModule.Box(1f, 2f, 3f), p -> Math.abs(p[0]) == 1f), 0.01);
        // Torus: Außenhälfte hat den Anteil 1/2 + r/(π R)
        assertEquals(0.5 + 1.0 / (Math.PI * 2.0), fraction(new EmitterShapeModule.Torus(2f, 1f),
                p -> Math.hypot(p[0], p[2]) > 2.0), 0.01);
        // Netz: zwei Dreiecke mit Fläche 0,5 und 1,5
        EmitterShapeModule mesh = new EmitterShapeModule.MeshSurface(
                new float[] {0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 5, 3, 0, 5, 0, 1, 5}, new int[] {0, 1, 2, 3, 4, 5});
        assertEquals(0.75, fraction(mesh, p -> p[2] == 5f), 0.01);
        // Knochen: Längen 1 und 3
        float[] bones = {0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 4, 0};
        assertEquals(0.75, fraction(new EmitterShapeModule.Bones(() -> bones), p -> p[0] == 0f), 0.01);
    }

    @Test
    void worldSpawnsParticlesOnTheShape() {
        VfxWorld world = world(5L);
        int handle = world.spawn(asset("ring", false, burst(500), life(10f, 10f)), 1f, 2f, 3f);
        world.setShape(handle, new EmitterShapeModule.Sphere(2f));
        world.update(1f / 60f);
        float[] data = new float[8 * 500];
        assertEquals(500, world.writeRenderData(handle, data));
        for (int i = 0; i < 500; i++) {
            double dx = data[i * 8] - 1f;
            double dy = data[i * 8 + 1] - 2f;
            double dz = data[i * 8 + 2] - 3f;
            assertEquals(2.0, Math.sqrt(dx * dx + dy * dy + dz * dz), 1e-4);
        }
    }
}
