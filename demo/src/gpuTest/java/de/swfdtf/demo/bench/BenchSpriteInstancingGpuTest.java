package de.swfdtf.demo.bench;

import com.google.gson.JsonObject;
import de.swfdtf.tools.ShowcaseBenchmarkSuite;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3047} auf echter GPU (OpenGL 4.1 Core, Apple M3): Die Szene „10.000-Glühwürmchen-Sturm“
 * erreicht mindestens 60 FPS bei höchstens 4 Draw-Calls pro Frame; zusätzlich werden Bewegung und Sichtbarkeit der
 * Sprites gegen die CPU-Referenz geprüft.
 */
class BenchSpriteInstancingGpuTest {

    private static final int WARMUP_FRAMES = 120;
    private static final int MEASURED_FRAMES = 600;

    @Test
    void tenThousandFirefliesRunAtLeast60FpsWithAtMostFourDrawCalls() throws Exception {
        try (DemoGlContext gl = DemoGlContext.create()) {
            BenchSpriteInstancing probeScene = new BenchSpriteInstancing();
            try (InstancedSpriteRenderer renderer = new InstancedSpriteRenderer(probeScene,
                    BenchSpriteInstancing.WIDTH, BenchSpriteInstancing.HEIGHT)) {
                renderer.setWaitForGpu(true);
                BenchSpriteInstancing scene = new BenchSpriteInstancing(renderer);
                ShowcaseBenchmarkSuite.SimulatedGpuProbe probe =
                        new ShowcaseBenchmarkSuite.SimulatedGpuProbe("opengl-" + gl.renderer());
                JsonObject report = new ShowcaseBenchmarkSuite(List.of(scene), probe)
                        .run(MEASURED_FRAMES, WARMUP_FRAMES);
                assertEquals(List.of(), ShowcaseBenchmarkSuite.validateReport(report));
                JsonObject s = report.getAsJsonArray("scenes").get(0).getAsJsonObject();
                double avgMs = s.getAsJsonObject("frameTimeMs").get("avg").getAsDouble();
                double p99Ms = s.getAsJsonObject("frameTimeMs").get("p99").getAsDouble();
                double maxMs = s.getAsJsonObject("frameTimeMs").get("max").getAsDouble();
                double fps = 1000.0 / avgMs;
                double fpsAtP99 = 1000.0 / p99Ms;
                double drawsPerFrame = s.getAsJsonObject("drawCalls").get("avgPerFrame").getAsDouble();
                System.out.printf("[#3047] %s: %d Sprites, avg %.3f ms (%.0f FPS), p99 %.3f ms (%.0f FPS), "
                                + "max %.3f ms, Draw-Calls/Frame %.2f%n", gl.renderer(),
                        BenchSpriteInstancing.SPRITE_COUNT, avgMs, fps, p99Ms, fpsAtP99, maxMs, drawsPerFrame);
                gl.assertNoGlError();

                assertTrue(drawsPerFrame <= BenchSpriteInstancing.MAX_DRAW_CALLS_PER_FRAME,
                        "Draw-Calls pro Frame: " + drawsPerFrame);
                assertEquals((long) (WARMUP_FRAMES + MEASURED_FRAMES), renderer.totalDrawCalls(),
                        "genau ein Draw-Call je Frame");
                assertTrue(fps >= BenchSpriteInstancing.TARGET_FPS, "FPS im Mittel: " + fps);
                assertTrue(fpsAtP99 >= BenchSpriteInstancing.TARGET_FPS, "FPS am 99. Perzentil: " + fpsAtP99);
            }
        }
    }

    @Test
    void spritesAppearAtTheirSinusPositionsAndMoveIndividually() {
        try (DemoGlContext gl = DemoGlContext.create()) {
            BenchSpriteInstancing scene = new BenchSpriteInstancing();
            try (InstancedSpriteRenderer renderer = new InstancedSpriteRenderer(scene,
                    BenchSpriteInstancing.WIDTH, BenchSpriteInstancing.HEIGHT)) {
                int w = BenchSpriteInstancing.WIDTH;
                float[] c = new float[2];
                byte[][] frames = new byte[2][];
                float[] times = {0.0f, 1.234f};
                for (int f = 0; f < 2; f++) {
                    renderer.renderFrame(times[f]);
                    frames[f] = renderer.readPixels();
                    gl.assertNoGlError();
                    int lit = 0;
                    int checked = 0;
                    for (int i = 0; i < BenchSpriteInstancing.SPRITE_COUNT; i += 10) {
                        scene.centre(i, times[f], c);
                        int x = Math.round(c[0]);
                        int y = Math.round(c[1]);
                        int o = (y * w + x) * 4;
                        int sum = (frames[f][o] & 0xff) + (frames[f][o + 1] & 0xff) + (frames[f][o + 2] & 0xff);
                        checked++;
                        if (sum > 40) {
                            lit++;
                        }
                    }
                    assertEquals(checked, lit, "Sprite-Mittelpunkte ohne Licht bei t=" + times[f]);
                }
                assertTrue(!Arrays.equals(frames[0], frames[1]), "Frames bei verschiedener Zeit sind gleich");
            }
        }
    }
}
