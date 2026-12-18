package de.swfdtf.demo.bench;

import com.google.gson.JsonObject;
import de.swfdtf.tools.ShowcaseBenchmarkSuite;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless-Test {@code #3048}: Die Szene enthält 64 dynamische Lichter, Normal-Map und Schattenwurf-Polygone; die
 * {@link ShowcaseBenchmarkSuite} erfasst die Pass-Dauer getrennt für Light-Culling und Shadow-Map (CPU-Referenz);
 * die CPU-Referenzpässe sind gegen analytische Fälle geprüft. Die echte GPU-Messung steht in
 * {@code BenchDynamicLighting2DGpuTest}.
 */
class BenchDynamicLighting2DTest {

    @Test
    void suiteReportsLightCullingAndShadowMapPassesSeparately() throws Exception {
        BenchDynamicLighting2D scene = new BenchDynamicLighting2D();
        JsonObject report = new ShowcaseBenchmarkSuite(List.of(scene),
                new ShowcaseBenchmarkSuite.SimulatedGpuProbe()).run(40, 10);
        assertEquals(List.of(), ShowcaseBenchmarkSuite.validateReport(report));
        JsonObject s = report.getAsJsonArray("scenes").get(0).getAsJsonObject();
        assertEquals(BenchDynamicLighting2D.ID, s.get("id").getAsString());
        JsonObject passes = s.getAsJsonObject("gpuPassMs");
        assertEquals(Set.of("light_culling", "shadow_map"), passes.keySet());
        for (String pass : passes.keySet()) {
            assertEquals(40, passes.getAsJsonObject(pass).get("samples").getAsInt(), pass);
            assertTrue(passes.getAsJsonObject(pass).get("avg").getAsDouble() > 0.0, pass);
        }
    }

    @Test
    void sceneHas64LightsNormalMapAndShadowPolygons() {
        BenchDynamicLighting2D scene = new BenchDynamicLighting2D();
        float[] lights = new float[BenchDynamicLighting2D.LIGHT_COUNT * 4];
        float[] later = new float[lights.length];
        scene.lightsAt(0f, lights);
        scene.lightsAt(2f, later);
        assertEquals(64, BenchDynamicLighting2D.LIGHT_COUNT);
        int moving = 0;
        for (int i = 0; i < 64; i++) {
            if (lights[i * 4] != later[i * 4] || lights[i * 4 + 1] != later[i * 4 + 1]) {
                moving++;
            }
            assertTrue(lights[i * 4 + 2] >= 70f, "Lichtradius");
        }
        assertEquals(64, moving, "alle Lichter sind dynamisch");
        assertEquals(BenchDynamicLighting2D.OCCLUDER_COUNT, scene.polygons().size());
        assertTrue(scene.segments().length / 4 >= 40 && scene.segments().length / 4
                <= BenchDynamicLighting2D.MAX_SEGMENTS);

        byte[] normals = BenchDynamicLighting2D.normalMapRgb();
        double minZ = 1;
        double sumXy = 0;
        for (int i = 0; i < normals.length; i += 3) {
            double x = (normals[i] & 0xff) / 255.0 * 2 - 1;
            double y = (normals[i + 1] & 0xff) / 255.0 * 2 - 1;
            double z = (normals[i + 2] & 0xff) / 255.0 * 2 - 1;
            assertEquals(1.0, Math.sqrt(x * x + y * y + z * z), 0.03, "Normale ist normiert");
            minZ = Math.min(minZ, z);
            sumXy += Math.hypot(x, y);
        }
        assertTrue(minZ < 0.99, "Normal-Map ist nicht flach");
        assertTrue(sumXy / (normals.length / 3.0) > 0.02, "Normal-Map hat Neigung");
    }

    @Test
    void lightCullingMarksExactlyTheTilesTouchedByTheLightRadius() {
        float[] lights = new float[8];
        lights[0] = 100f;
        lights[1] = 100f;
        lights[2] = 20f;
        lights[4] = 500f;
        lights[5] = 500f;
        lights[6] = 1f;
        long[] masks = LightCulling2D.cull(lights, 20, 20, 32);
        for (int ty = 0; ty < 20; ty++) {
            for (int tx = 0; tx < 20; tx++) {
                double nearX = Math.max(tx * 32.0, Math.min(100.0, tx * 32.0 + 32));
                double nearY = Math.max(ty * 32.0, Math.min(100.0, ty * 32.0 + 32));
                boolean first = Math.hypot(100.0 - nearX, 100.0 - nearY) <= 20.0;
                boolean second = tx == 15 && ty == 15;
                long expected = (first ? 1L : 0L) | (second ? 2L : 0L);
                assertEquals(expected, masks[ty * 20 + tx], "Kachel " + tx + "," + ty);
            }
        }
    }

    @Test
    void shadowMapHitsTheWallAtTheAnalyticDistance() {
        float[] lights = {0f, 0f, 100f, 0f};
        // Senkrechte Wand bei x = 30 von y = -50 bis y = 50.
        float[] wall = {30f, -50f, 30f, 50f};
        int angles = 360;
        float[] map = ShadowMap2D.build(lights, wall, angles);
        for (int a = 0; a < angles; a++) {
            double angle = (a + 0.5) / angles * 2 * Math.PI;
            double expected = 100.0;
            if (Math.cos(angle) > 1e-3) {
                double t = 30.0 / Math.cos(angle);
                if (Math.abs(t * Math.sin(angle)) <= 50.0 && t < 100.0) {
                    expected = t;
                }
            }
            assertEquals(expected, map[a], 1e-2, "Winkel " + a);
        }
    }
}
