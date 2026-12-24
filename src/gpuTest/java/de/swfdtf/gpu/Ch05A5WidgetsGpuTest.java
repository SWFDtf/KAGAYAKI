package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.VideoPlayer;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.AudioSpectrumHudWidget;
import de.swfdtf.ui.EasingCurveEditorWidget;
import de.swfdtf.ui.GlfwNativeWindowBackend;
import de.swfdtf.ui.OnScreenVirtualKeyboard;
import de.swfdtf.ui.SceneTimeline;
import de.swfdtf.ui.SignLanguagePipWidget;
import de.swfdtf.ui.SkillTreeCanvasWidget;
import de.swfdtf.ui.SparklineAndRadarChartWidget;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.TimelineScrubberWidget;
import de.swfdtf.ui.UiStyleHotPatchBridge;
import de.swfdtf.ui.UiThemeTokenSheet;
import de.swfdtf.ui.VBox;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1915}, {@code #1920}, {@code #1927}, {@code #1933}, {@code #1937} auf echter GPU. */
class Ch05A5WidgetsGpuTest {

    private static final int W = 1280;
    private static final int H = 720;

    private static boolean enforce(String goal) {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        boolean on = cores >= 8 && load < cores * 0.75;
        System.out.println(goal + " Zeitgrenze aktiv: " + on + " (Kerne " + cores + ", Load " + load + ")");
        return on;
    }

    private static int[] pixel(int x, int y) {
        ByteBuffer p = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(x, H - 1 - y, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, p);
        return new int[] {p.get(0) & 255, p.get(1) & 255, p.get(2) & 255};
    }

    @Test
    void skillTreeWithThreeHundredNodesStaysAboveHundredTwentyFps() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            SkillTreeCanvasWidget tree = new SkillTreeCanvasWidget();
            for (int i = 0; i < 300; i++) {
                tree.addNode(new SkillTreeCanvasWidget.Node("n" + i, "Skill " + i, (i % 20) * 260,
                        (i / 20) * 120, i % 3 == 0));
            }
            int edges = 0;
            Random random = new Random(3);
            for (int i = 1; i < 300 && edges < 450; i++) {
                tree.addEdge("n" + (i - 1), "n" + i);
                edges++;
            }
            java.util.Set<Integer> used = new java.util.HashSet<>();
            while (edges < 450) {
                int to = 21 + random.nextInt(279);
                int from = to - 19 - random.nextInt(2);
                if (used.add(from * 1000 + to)) {
                    tree.addEdge("n" + from, "n" + to);
                    edges++;
                }
            }
            tree.layout(new Rect2f(0, 0, W, H));
            tree.select("n299");
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            // Echter FontManager, damit die Beschriftungen wirklich mitgemessen werden
            try (FontManager fonts = new FontManager()) {
                boolean on = enforce("#1915");
                for (float zoom : new float[] {1.5f, 1.0f, 0.7f, 0.69f, 0.35f, 0.2f}) {
                    long[] t = new long[120];
                    for (int f = -20; f < t.length; f++) {
                        tree.setView(1200 + f * 15, 800 + f * 3, zoom);
                        long start = System.nanoTime();
                        pipeline.beginFrame(W, H);
                        tree.render(pipeline, fonts, null, f / 120.0);
                        pipeline.endFrame();
                        GL11.glFinish();
                        if (f >= 0) {
                            t[f] = System.nanoTime() - start;
                        }
                    }
                    Arrays.sort(t);
                    System.out.println("#1915 Zoom " + zoom + ": Knoten " + tree.drawnNodes() + ", Kanten "
                            + tree.drawnEdges() + ", Median " + t[60] + " ns, p99 " + t[118] + " ns");
                    if (on) {
                        assertTrue(t[118] < 8_333_000L, "Zoom " + zoom + " p99 " + t[118]);
                    }
                }
                tree.setView(0, 0, 1.0f);
                pipeline.beginFrame(W, H);
                tree.render(pipeline, fonts, null, 0.0);
                int bright = 0;
                for (int x = W / 2 - 60; x < W / 2 + 60; x++) {
                    for (int y = H / 2 - 9; y < H / 2 + 9; y++) {
                        if (pixel(x, y)[0] > 180 && pixel(x, y)[2] > 180) {
                            bright++;
                        }
                    }
                }
                assertTrue(bright > 20, "Knotenbeschriftung sichtbar: " + bright);
                pipeline.endFrame();
                tree.setView(1200, 800, 0.1f);
                pipeline.beginFrame(W, H);
                tree.render(pipeline, fonts, null, 0.0);
                assertTrue(tree.drawnNodes() == 300 && tree.drawnEdges() == 450, "alles sichtbar");
                pipeline.endFrame();
                gl.assertNoGlError();
            } finally {
                tree.dispose();
                pipeline.dispose();
            }
        }
    }

    @Test
    void thousandPointSparklineRendersBelowPointTwoMilliseconds() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            SparklineAndRadarChartWidget chart = new SparklineAndRadarChartWidget();
            chart.layout(new Rect2f(100, 100, 600, 200));
            float[] data = new float[1000];
            Random random = new Random(1);
            for (int i = 0; i < data.length; i++) {
                data[i] = random.nextFloat();
            }
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            try {
                pipeline.beginFrame(W, H);
                long[] cpu = new long[200];
                long[] gpu = new long[200];
                for (int f = -100; f < cpu.length; f++) {
                    int frame = f;
                    long[] measured = new long[1];
                    long g = gl.gpuTimeNanos(() -> {
                        long start = System.nanoTime();
                        chart.setSeries(data);
                        chart.render(pipeline, null, null, 0.0);
                        measured[0] = System.nanoTime() - start;
                    });
                    if (frame >= 0) {
                        cpu[frame] = measured[0];
                        gpu[frame] = g;
                    }
                }
                Arrays.sort(cpu);
                Arrays.sort(gpu);
                System.out.println("#1927 CPU Median " + cpu[100] + " ns, GPU Median " + gpu[100] + " ns, Vertices "
                        + chart.lastVertexCount());
                if (enforce("#1927")) {
                    assertTrue(cpu[100] < 200_000 && gpu[100] < 200_000, "CPU " + cpu[100] + " GPU " + gpu[100]);
                }
                assertTrue(chart.lastVertexCount() > 2000);
                chart.setRadar(List.of("A", "B", "C", "D", "E"), new float[] {1, 0.5f, 0.8f, 0.3f, 0.9f});
                chart.render(pipeline, null, null, 0.0);
                pipeline.endFrame();
                gl.assertNoGlError();
            } finally {
                chart.dispose();
                pipeline.dispose();
            }
        }
    }

    @Test
    void widgetsRenderWithoutGlErrorsAndVideoMirrors() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            SceneTimeline timeline = new SceneTimeline();
            timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "a", "xpos").add(1.0, 2.0f);
            TimelineScrubberWidget scrubber = new TimelineScrubberWidget(timeline, 4.0);
            scrubber.layout(new Rect2f(0, 0, 800, 120));
            EasingCurveEditorWidget editor = new EasingCurveEditorWidget();
            editor.layout(new Rect2f(820, 0, 360, 432));
            OnScreenVirtualKeyboard keys =
                    new OnScreenVirtualKeyboard(new TextInput("", null), OnScreenVirtualKeyboard.Layout.QWERTZ);
            keys.layout(new Rect2f(0, 440, 576, 240));
            AudioSpectrumHudWidget hud = new AudioSpectrumHudWidget(8, () -> new float[] {1, 1, 1, 1, 1, 1, 1, 1});
            hud.layout(new Rect2f(0, 200, 320, 80));
            hud.update(1.0);
            SignLanguagePipWidget pip = new SignLanguagePipWidget(new Rect2f(0, 0, W, H));
            // Linke Hälfte rot, rechte grün
            byte[] frame = new byte[4 * 4 * 4];
            for (int i = 0; i < 16; i++) {
                frame[i * 4 + (i % 4 < 2 ? 0 : 1)] = (byte) 255;
                frame[i * 4 + 3] = (byte) 255;
            }
            pip.addClip("dgs", new SignLanguagePipWidget.Clip(4, 4, 10, List.of(frame),
                    Map.of("l", new SignLanguagePipWidget.Cue(0, 1))));
            pip.showLine("l");
            try {
                pipeline.beginFrame(W, H);
                scrubber.render(pipeline, null, null, 0.0);
                editor.render(pipeline, null, null, 0.0);
                keys.render(pipeline, null, null, 0.0);
                hud.render(pipeline, null, null, 0.0);
                pip.render(pipeline, null, null, 0.0);
                Rect2f b = pip.getBounds();
                int leftX = (int) (b.x() + b.width() * 0.2f);
                int y = (int) (b.y() + b.height() / 2);
                assertTrue(pixel(leftX, y)[0] > 200 && pixel(leftX, y)[1] < 50, "links rot");
                assertTrue(pixel(100, 250)[2] > 200, "Balken sichtbar");
                pip.setFlipped(true);
                pip.render(pipeline, null, null, 0.0);
                assertTrue(pixel(leftX, y)[1] > 200 && pixel(leftX, y)[0] < 50, "gespiegelt links grün");
                pipeline.endFrame();
                gl.assertNoGlError();
            } finally {
                scrubber.dispose();
                editor.dispose();
                hud.dispose();
                pip.dispose();
                pipeline.dispose();
            }
        }
    }

    @Test
    void sliderPatchChangesPixelWithinSixteenMilliseconds() throws Exception {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            VBox root = new VBox();
            root.setThemeStyle(Map.of("background", "var(--bg)"));
            UiThemeTokenSheet themes = new UiThemeTokenSheet();
            themes.defineTheme("default", null, Map.of("--bg", "#000000"));
            themes.attach(root);
            root.layout(new Rect2f(0, 0, W, H));
            try (UiStyleHotPatchBridge bridge = new UiStyleHotPatchBridge(GLFW::glfwPostEmptyEvent);
                    UiStyleHotPatchBridge.Client studio =
                            new UiStyleHotPatchBridge.Client(bridge.port(), bridge.key())) {
                long[] latency = new long[60];
                for (int i = -10; i < latency.length; i++) {
                    boolean red = (i & 1) == 0;
                    long start = System.nanoTime();
                    studio.send("", "--bg", red ? "#ff0000" : "#0000ff");
                    boolean seen = false;
                    while (!seen && System.nanoTime() - start < 2_000_000_000L) {
                        GLFW.glfwWaitEventsTimeout(0.004);
                        bridge.applyPending(root, themes);
                        pipeline.beginFrame(W, H);
                        root.render(pipeline, null, null, 0.0);
                        int[] p = pixel(10, 10);
                        seen = red ? p[0] > 200 && p[2] < 50 : p[2] > 200 && p[0] < 50;
                        pipeline.endFrame();
                    }
                    assertTrue(seen, "Patch nicht sichtbar");
                    if (i >= 0) {
                        latency[i] = System.nanoTime() - start;
                    }
                }
                Arrays.sort(latency);
                System.out.println("#1937 Senden bis Pixel: Median " + latency[30] + " ns, max " + latency[59] + " ns");
                if (enforce("#1937")) {
                    assertTrue(latency[58] < 16_000_000L, "ns " + latency[58]);
                }
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }

    @Test
    void glfwCloseRequestIsReportedByTheBackend() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            GlfwNativeWindowBackend backend = new GlfwNativeWindowBackend();
            long window = backend.createWindow("A5", 50, 50, 100, 100, 0L);
            try {
                assertFalse(backend.closeRequested(window));
                GLFW.glfwSetWindowShouldClose(window, true);
                assertTrue(backend.closeRequested(window));
            } finally {
                backend.destroyWindow(window);
                GLFW.glfwMakeContextCurrent(gl.window());
            }
        }
    }
}
