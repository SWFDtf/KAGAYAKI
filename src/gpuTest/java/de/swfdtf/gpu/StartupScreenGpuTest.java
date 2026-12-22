package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.GameHost;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.StartupConfig;
import de.swfdtf.core.StartupOverlay;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.tools.ProjectTemplateGenerator;
import de.swfdtf.tools.StartupConfigLoader;
import de.swfdtf.tools.StartupScreen;
import de.swfdtf.tools.StudioWindowController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echte-GPU-Belege für {@code #5621d}: Der Startbildschirm steht im ersten gerenderten Frame nach der
 * Fenstererzeugung (Standalone und Studio), mit Hintergrund aus dem {@code startup}-Block der {@code main.vjava}.
 */
class StartupScreenGpuTest {

    private static final String SCRIPT = """
            startup:
                title = "GPU Test"
                subtitle = "Untertitel"
                background = "#203040"
                min_duration = 0.4
                skip_key = enter

            label start:
                pause 0.1
            """;

    /** Zeichnet den Startbildschirm und liest direkt danach ein Eckpixel und die Titelhelligkeit aus dem Frame. */
    private static final class ProbeOverlay implements StartupOverlay {
        record Probe(RenderPipeline2D pipeline, int[] corner, int maxBrightnessNearCenter, double appear) {
        }

        final StartupScreen delegate;
        final List<Probe> probes = new ArrayList<>();

        ProbeOverlay(StartupScreen delegate) {
            this.delegate = delegate;
        }

        @Override
        public void update(double dtSeconds, InputManager input) {
            delegate.update(dtSeconds, input);
        }

        @Override
        public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textures) {
            delegate.render(pipeline, fontManager, textures);
            int w = pipeline.getLogicalWidth();
            int h = pipeline.getLogicalHeight();
            int[] corner = pixel(5, 5);
            int max = 0;
            ByteBuffer buf = ByteBuffer.allocateDirect(200 * 100 * 4);
            GL11.glReadPixels(w / 2 - 100, h / 2 - 50, 200, 100, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
            for (int i = 0; i < 200 * 100; i++) {
                int sum = (buf.get(i * 4) & 0xFF) + (buf.get(i * 4 + 1) & 0xFF) + (buf.get(i * 4 + 2) & 0xFF);
                max = Math.max(max, sum / 3);
            }
            probes.add(new Probe(pipeline, corner, max, delegate.appearValue()));
        }

        private static int[] pixel(int x, int y) {
            ByteBuffer px = ByteBuffer.allocateDirect(4);
            GL11.glReadPixels(x, y, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, px);
            return new int[]{px.get(0) & 0xFF, px.get(1) & 0xFF, px.get(2) & 0xFF};
        }

        @Override
        public boolean isActive() {
            return delegate.isActive();
        }

        @Override
        public void reportProgress(float fraction) {
            delegate.reportProgress(fraction);
        }

        @Override
        public void markLoadingComplete() {
            delegate.markLoadingComplete();
        }
    }

    private static void assertBackground(int[] rgb, String label) {
        assertEquals(0x20, rgb[0], 3, label + " R");
        assertEquals(0x30, rgb[1], 3, label + " G");
        assertEquals(0x40, rgb[2], 3, label + " B");
    }

    @Test
    void pipelineDrawsBackgroundCardAndTitleWithoutGlError() {
        try (GlTestContext gl = GlTestContext.create(960, 540)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(1920, 1080);
            StartupConfig cfg = new StartupConfig(true, "KAGAYAKI", "Studio", "", "#203040", 1.0, true, "space",
                    StartupConfig.ReducedMotion.OFF);
            StartupScreen screen = new StartupScreen(cfg, () -> false, false);
            FontManager fonts = new FontManager(Path.of("build/none"), true);
            ProbeOverlay probe = new ProbeOverlay(screen);

            pipeline.beginFrame(960, 540);
            probe.render(pipeline, fonts, new TextureManager());
            pipeline.endFrame();

            assertBackground(probe.probes.get(0).corner(), "Ecke im ersten Frame");
            assertTrue(probe.probes.get(0).maxBrightnessNearCenter() > 0x40 + 12,
                    "Titel/Karte sind im ersten Frame heller als der Hintergrund: "
                            + probe.probes.get(0).maxBrightnessNearCenter());
            gl.assertNoGlError();

            // Cross-Fade-Modus zeichnet ebenfalls.
            StartupConfig auto = new StartupConfig(true, "KAGAYAKI", "Studio", "", "#203040", 1.0, true, "space",
                    StartupConfig.ReducedMotion.AUTO);
            StartupScreen reduced = new StartupScreen(auto, () -> true, false);
            ProbeOverlay reducedProbe = new ProbeOverlay(reduced);
            pipeline.beginFrame(960, 540);
            reducedProbe.render(pipeline, fonts, new TextureManager());
            pipeline.endFrame();
            assertTrue(reduced.isReducedMotion());
            assertBackground(reducedProbe.probes.get(0).corner(), "Reduced Motion Ecke");
            gl.assertNoGlError();
            pipeline.dispose();
        }
    }

    @Test
    void standaloneShowsStartupBlockInFirstRenderedFrameBeforeProjectLoads(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(dir, "GpuStartup", "2D",
                ProjectTemplateGenerator.TemplateType.MINIMAL);
        Files.writeString(root.resolve("main.vjava"), SCRIPT, StandardCharsets.UTF_8);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).renderModeName("2D")
                .projectDir(root).vsync(false).build();
        int[] probesSeenByHost = {-1};
        ProbeOverlay[] holder = new ProbeOverlay[1];
        GameHost host = new GameHost() {
            @Override
            public void init(EngineApplication app, boolean glEnabled) {
                probesSeenByHost[0] = holder[0].probes.size();
            }

            @Override
            public void update(double dt, InputManager input) {
            }

            @Override
            public void renderUi(double elapsedSeconds) {
            }

            @Override
            public void onReload() {
            }

            @Override
            public void dispose() {
            }
        };
        try (EngineApplication app = new EngineApplication(config, null, host)) {
            StartupScreen screen = StartupConfigLoader.install(app, config).orElseThrow();
            assertEquals("GPU Test", screen.config().title());
            holder[0] = new ProbeOverlay(screen);
            app.setStartupOverlay(holder[0]);

            app.initialize();

            assertTrue(probesSeenByHost[0] >= 1,
                    "Der Startbildschirm war schon gerendert, bevor der Game-Host geladen wurde");
            ProbeOverlay.Probe first = holder[0].probes.get(0);
            assertBackground(first.corner(), "erster gerenderter Frame");
            assertTrue(first.maxBrightnessNearCenter() > 0x40 + 12, "Titel im ersten Frame sichtbar");
            assertTrue(first.appear() < 0.5, "erster Frame ist der Beginn der Einblendung: " + first.appear());

            int framesAfterInit = holder[0].probes.size();
            long start = System.nanoTime();
            while (holder[0].isActive() && System.nanoTime() - start < 5_000_000_000L) {
                app.stepOnce(1.0 / 60.0);
            }
            assertFalse(holder[0].isActive(), "nach der Mindestdauer ausgeblendet");
            assertTrue(holder[0].probes.size() > framesAfterInit, "Frames der Einblendung/Ausblendung gezeichnet");
            int drawn = holder[0].probes.size();
            app.stepOnce(1.0 / 60.0);
            assertEquals(drawn, holder[0].probes.size(), "danach wird nicht mehr gezeichnet");
        }
    }

    @Test
    void studioShowsStartupScreenInBothWindowsInTheirFirstRenderedFrame(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(dir.resolve("p"), "GpuStudio", "2D",
                ProjectTemplateGenerator.TemplateType.MINIMAL);
        Files.writeString(root.resolve("main.vjava"), SCRIPT, StandardCharsets.UTF_8);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STUDIO_DUAL_WINDOW).renderModeName("2D")
                .projectDir(root).vsync(false).build();
        StudioWindowController studio = new StudioWindowController();
        studio.setWorkspaceStateFile(dir.resolve("studio.json"));
        try (EngineApplication app = new EngineApplication(config, studio)) {
            StartupScreen screen = StartupConfigLoader.install(app, config).orElseThrow();
            ProbeOverlay overlay = new ProbeOverlay(screen);
            app.setStartupOverlay(overlay);

            app.initialize();
            assertFalse(overlay.probes.isEmpty(), "Spielfenster zeigt den Startbildschirm schon während des Ladens");
            RenderPipeline2D gamePipeline = overlay.probes.get(0).pipeline();
            assertBackground(overlay.probes.get(0).corner(), "Spielfenster erster Frame");
            long studioFramesBefore = overlay.probes.stream().filter(p -> p.pipeline() != gamePipeline).count();
            assertEquals(0L, studioFramesBefore, "Studio-Fenster hat vor der Schleife noch nichts gerendert");

            app.stepOnce(1.0 / 60.0);

            ProbeOverlay.Probe studioFirst = overlay.probes.stream()
                    .filter(p -> p.pipeline() != gamePipeline).findFirst().orElseThrow();
            assertNotSame(gamePipeline, studioFirst.pipeline());
            assertBackground(studioFirst.corner(), "Studio-Fenster erster Frame");
            assertTrue(studioFirst.maxBrightnessNearCenter() > 0x40 + 12, "Titel im Studio-Frame sichtbar");
        }
    }
}
