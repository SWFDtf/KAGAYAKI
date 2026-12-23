package de.swfdtf.gpu;

import de.swfdtf.core.DeviceTierClassifier;
import de.swfdtf.core.FieldProfileAdvisor;
import de.swfdtf.core.QualityPreset;
import de.swfdtf.graphics.ParticleEmitterNode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneGraph;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5620}: Das für ein unbekanntes Gerät vorgeschlagene Profil erreicht das Bildratenziel in
 * der echten {@link RenderPipeline2D}. Die Felddaten sind simuliert (Messungen dieses Rechners, skaliert auf
 * fiktive Nachbargeräte mit anderen Merkmalen); echte Messungen fremder Geräte gibt es nicht.
 */
class FieldProfileAdvisorGpuTest {

    private static final double TARGET_FPS = 30.0;
    private static final int MAX_PARTICLES = 40_000;
    private static final int FRAMES = 40;

    @Test
    void suggestedProfileForUnknownDeviceReachesTargetFrameRate() {
        List<QualityPreset> presets = List.of(
                QualityPreset.forTier(DeviceTierClassifier.Tier.HIGH),
                QualityPreset.forTier(DeviceTierClassifier.Tier.MID),
                QualityPreset.forTier(DeviceTierClassifier.Tier.LOW));
        try (GlTestContext gl = GlTestContext.create(1280, 720)) {
            FieldProfileAdvisor advisor = new FieldProfileAdvisor();
            DeviceTierClassifier.Profile own = new DeviceTierClassifier.Profile(gl.renderer(), 16L << 30,
                    Runtime.getRuntime().availableProcessors());
            FieldProfileAdvisor.Features unknown =
                    FieldProfileAdvisor.Features.of(own, DeviceTierClassifier.cpuBenchmark());
            List<Double> measured = new ArrayList<>();
            for (QualityPreset preset : presets) {
                double p95 = p95Millis(preset);
                measured.add(p95);
                double[] speed = {0.85, 1.0, 1.2};
                for (int n = 0; n < speed.length; n++) {
                    FieldProfileAdvisor.Features neighbour = new FieldProfileAdvisor.Features(unknown.gpuFamily(),
                            unknown.memoryLog2() + (n - 1), unknown.coresLog2() + 1, unknown.cpuScoreBin() + 0.5 * n);
                    advisor.submit(new FieldProfileAdvisor.Sample(neighbour, preset, p95 * speed[n]), true);
                }
            }

            FieldProfileAdvisor.Suggestion suggestion =
                    advisor.suggest(unknown, TARGET_FPS, presets).orElseThrow();
            double verified = p95Millis(suggestion.preset());
            gl.assertNoGlError();
            System.out.println(String.format(Locale.ROOT,
                    "#5620 %s: p95 je Profil %s ms, Vorschlag %s, Vorhersage %.2f ms, nachgemessen %.2f ms",
                    gl.renderer(), measured, suggestion.preset(), suggestion.predictedFrameMillis(), verified));
            assertTrue(measured.get(0) > 1000.0 / TARGET_FPS,
                    "Last zu klein: das höchste Profil hält das Ziel bereits, p95 " + measured.get(0));
            assertTrue(verified <= 1000.0 / TARGET_FPS, "p95 " + verified + " ms verfehlt das Ziel");
        }
    }

    private static double p95Millis(QualityPreset preset) {
        RenderPipeline2D pipeline = new RenderPipeline2D();
        pipeline.setPixelDensity((float) preset.resolutionScale());
        pipeline.init(1920, 1080);
        if (preset.postProcessing()) {
            pipeline.setPostProcessConfig(new RenderPipeline2D.PostProcessConfig(2.0f, 0.8f, 0.4f));
        }
        SceneGraph graph = new SceneGraph();
        graph.getOrCreateLayer("fx", 10);
        graph.addNode("fx", new ParticleEmitterNode("snow", ParticleEmitterNode.EffectKind.SNOW,
                Math.max(1, preset.particleCount(MAX_PARTICLES))));
        long[] frames = new long[FRAMES];
        for (int frame = -5; frame < FRAMES; frame++) {
            long start = System.nanoTime();
            graph.update(1f / 60f);
            pipeline.beginFrame(1280, 720);
            pipeline.renderSceneGraph(graph);
            pipeline.endFrame();
            GL11.glFinish();
            if (frame >= 0) {
                frames[frame] = System.nanoTime() - start;
            }
        }
        pipeline.dispose();
        Arrays.sort(frames);
        return frames[(int) Math.ceil(FRAMES * 0.95) - 1] / 1.0e6;
    }
}
