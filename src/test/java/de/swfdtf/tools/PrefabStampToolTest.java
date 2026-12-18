package de.swfdtf.tools;

import de.swfdtf.math.Vec3;
import de.swfdtf.tools.PrefabStampTool.Hit;
import de.swfdtf.tools.PrefabStampTool.Part;
import de.swfdtf.tools.PrefabStampTool.Placement;
import de.swfdtf.tools.PrefabStampTool.Prefab;
import de.swfdtf.tools.PrefabStampTool.Settings;
import de.swfdtf.tools.PrefabStampTool.Surface;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3846}: 50 gestempelte Baum-Prefabs auf einem 35°-Hang sitzen bündig ohne schwebende Wurzeln
 * (größter Vertikalspalt unter 2 cm), auf Terrain und auf Meshes.
 */
class PrefabStampToolTest {

    private static final double SLOPE = Math.tan(Math.toRadians(35.0));
    private static final double SPACING = 0.5;
    private static final double RANGE = 100.0;
    private static final Prefab TREE = new Prefab("tree", 0.4, List.of(
            new Part("trunk", Vec3.ZERO), new Part("crown", new Vec3(0.0, 4.0, 0.0))));

    /** Hang: Höhe steigt in +X um {@code tan 35°} je Meter (auf 16 Bit quantisiert, Auflösung 1,5 mm). */
    private static TerrainSculptor slopeTerrain() {
        int n = 257;
        TerrainSculptor t = new TerrainSculptor(n, n, SPACING, RANGE);
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                t.setHeight16(x, z, (int) Math.round(SLOPE * x * SPACING / RANGE * 65535.0));
            }
        }
        return t;
    }

    private static Surface slopeMesh() {
        int n = 33;
        float[] v = new float[n * n * 3];
        for (int z = 0; z < n; z++) {
            for (int x = 0; x < n; x++) {
                int i = 3 * (z * n + x);
                v[i] = x * 4.0f;
                v[i + 1] = (float) (SLOPE * x * 4.0);
                v[i + 2] = z * 4.0f;
            }
        }
        List<Integer> tri = new ArrayList<>();
        for (int z = 0; z < n - 1; z++) {
            for (int x = 0; x < n - 1; x++) {
                int a = z * n + x;
                int b = a + 1;
                int c = a + n;
                int d = c + 1;
                tri.addAll(List.of(a, c, b, b, c, d));
            }
        }
        return PrefabStampTool.mesh(v, tri.stream().mapToInt(Integer::intValue).toArray());
    }

    /** Größter Betrag des Vertikalspalts zwischen 16 Wurzelringpunkten (anderer Versatz als im Werkzeug) und Fläche. */
    private static double maxRootGap(List<Placement> placements, Surface surface) {
        double max = 0.0;
        for (Placement p : placements) {
            for (int i = 0; i < 16; i++) {
                Vec3 local = PrefabStampTool.ringPoint(TREE.rootRadius(), i, 16, 0.3);
                Vec3 world = p.toWorld(local);
                Hit hit = surface.hitDown(world.x(), world.z());
                assertNotNull(hit, "Wurzelpunkt außerhalb der Fläche");
                max = Math.max(max, Math.abs(world.y() - hit.point().y()));
            }
        }
        return max;
    }

    private static List<Placement> stamp50(Surface surface, Settings settings, double x0, double x1, double z0,
                                           double z1) {
        PrefabStampTool tool = new PrefabStampTool(settings);
        Random rnd = new Random(3846);
        List<Placement> out = new ArrayList<>();
        while (out.size() < 50) {
            double x = x0 + rnd.nextDouble() * (x1 - x0);
            double z = z0 + rnd.nextDouble() * (z1 - z0);
            tool.stamp(TREE, surface, x, z).ifPresent(out::add);
        }
        return out;
    }

    @Test
    void fiftyTreesOnA35DegreeTerrainSlopeSitFlushWithGapBelow2Cm() {
        Surface surface = PrefabStampTool.terrain(slopeTerrain(), 0.0, 0.0, 0.0);
        List<Placement> trees = stamp50(surface, new Settings(true, true, 0.3, 1L), 10, 110, 10, 110);

        assertEquals(50, trees.size());
        double gap = maxRootGap(trees, surface);
        System.out.printf("[#3846] Terrain 35 Grad: max. Vertikalspalt %.2f mm über 50 Bäume x 16 Wurzelpunkte%n",
                gap * 1000.0);
        assertTrue(gap < 0.02, "Vertikalspalt " + gap * 1000.0 + " mm");

        double expectedTilt = 35.0;
        for (Placement p : trees) {
            Vec3 up = p.rotation().rotate(Vec3.UNIT_Y);
            double tilt = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, up.dot(Vec3.UNIT_Y)))));
            assertEquals(expectedTilt, tilt, 0.5, "Hochachse folgt der Hangnormale");
            assertEquals(2, p.parts().size());
            Vec3 crown = p.parts().get(1).position().sub(p.position());
            assertEquals(4.0 * p.scale(), crown.length(), 1e-9, "Krone sitzt skaliert über der Wurzel");
            assertEquals(1.0, crown.normalize().dot(up), 1e-9, "Krone liegt auf der Prefab-Hochachse");
        }
    }

    @Test
    void fiftyTreesOnA35DegreeMeshSlopeSitFlushWithGapBelow2Cm() {
        Surface surface = slopeMesh();
        List<Placement> trees = stamp50(surface, new Settings(true, true, 0.3, 2L), 10, 110, 10, 110);
        double gap = maxRootGap(trees, surface);
        System.out.printf("[#3846] Mesh 35 Grad: max. Vertikalspalt %.4f mm über 50 Bäume x 16 Wurzelpunkte%n",
                gap * 1000.0);
        assertTrue(gap < 0.02, "Vertikalspalt " + gap * 1000.0 + " mm");
    }

    @Test
    void withoutNormalAlignmentTheRootsFloatOrSinkByMoreThan2Cm() {
        Surface surface = PrefabStampTool.terrain(slopeTerrain(), 0.0, 0.0, 0.0);
        List<Placement> upright = stamp50(surface, new Settings(false, true, 0.3, 3L), 10, 110, 10, 110);
        double gap = maxRootGap(upright, surface);
        // Ring mit 0,4 m Radius auf 35°: mindestens 2 · 0,4 · tan 35° · 0,7 ≈ 0,39 m Höhenunterschied.
        assertTrue(gap > 0.1, "senkrechte Prefabs müssen die Prüfung verletzen, Spalt " + gap);
    }

    @Test
    void randomYawScaleJitterAndSeedAreHonoured() {
        Surface surface = PrefabStampTool.terrain(slopeTerrain(), 0.0, 0.0, 0.0);
        List<Placement> a = stamp50(surface, new Settings(true, true, 0.3, 5L), 10, 110, 10, 110);
        List<Placement> b = stamp50(surface, new Settings(true, true, 0.3, 5L), 10, 110, 10, 110);
        List<Placement> c = stamp50(surface, new Settings(true, true, 0.3, 6L), 10, 110, 10, 110);
        assertEquals(a, b, "gleicher Seed, gleiche Platzierungen");
        assertFalse(a.equals(c));
        Set<Double> scales = new HashSet<>();
        Set<Long> yaws = new HashSet<>();
        for (Placement p : a) {
            assertTrue(p.scale() >= 0.7 - 1e-12 && p.scale() <= 1.3 + 1e-12, "Maßstab " + p.scale());
            scales.add(p.scale());
            Vec3 forward = p.rotation().rotate(Vec3.UNIT_X);
            yaws.add(Math.round(Math.atan2(forward.z(), forward.x()) * 100.0));
        }
        assertTrue(scales.size() > 40, "Maßstab streut");
        assertTrue(yaws.size() > 30, "Zufallsdrehung streut");

        List<Placement> fixed = stamp50(surface, new Settings(true, false, 0.0, 5L), 10, 110, 10, 110);
        for (Placement p : fixed) {
            assertEquals(1.0, p.scale());
        }
        Vec3 f0 = fixed.get(0).rotation().rotate(Vec3.UNIT_X);
        for (Placement p : fixed) {
            // Die Hangnormalen streuen durch die 16-Bit-Quantisierung minimal (< 0,3 mrad), die Drehung nicht darüber.
            assertEquals(f0.x(), p.rotation().rotate(Vec3.UNIT_X).x(), 2e-3, "ohne Zufallsdrehung gleiche Drehung");
        }
    }

    @Test
    void pointsOutsideTheSurfaceProduceNoStamp() {
        Surface surface = PrefabStampTool.terrain(slopeTerrain(), 0.0, 0.0, 0.0);
        PrefabStampTool tool = new PrefabStampTool(new Settings(true, false, 0.0, 1L));
        assertTrue(tool.stamp(TREE, surface, -5.0, 10.0).isEmpty());
        assertTrue(tool.stamp(TREE, slopeMesh(), 1000.0, 10.0).isEmpty());
    }
}
