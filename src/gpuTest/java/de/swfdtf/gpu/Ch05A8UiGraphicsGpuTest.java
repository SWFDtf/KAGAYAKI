package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.FrostedGlassPass;
import de.swfdtf.graphics.LinearSrgbUiCompositor;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SdfUiBoxShader;
import de.swfdtf.graphics.SdfUiBoxShader.Box;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.UiLayerPass;
import de.swfdtf.graphics.VectorPathUiCanvas;
import de.swfdtf.graphics.VectorPathUiCanvas.FillRule;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.ui.ShaderMaskUiNode;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.UiShaderEffectNode;
import de.swfdtf.ui.Viewport;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GL-Belege zu Kapitel 5, Teil A8 ({@code #1912}-{@code #1914}, {@code #1922}, {@code #1934}, {@code #1949}). */
class Ch05A8UiGraphicsGpuTest {

    private static final float[] NONE = {0, 0, 0, 0};
    private static final float[] WHITE = {1, 1, 1, 1};

    /** Bild in RGBA, Zeile 0 oben. */
    private record Image(float[] rgba, int width, int height) {
        float get(int x, int y, int channel) {
            return rgba[((height - 1 - y) * width + x) * 4 + channel];
        }
    }

    private static int target(int w, int h) {
        return GlPassSupport.framebuffer(GlPassSupport.texture(GL11.GL_RGBA8, w, h, GL11.GL_RGBA, null), w, h);
    }

    private static Image read(int fbo, int w, int h) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        return new Image(GlPassSupport.read(w, h, GL11.GL_RGBA, 4), w, h);
    }

    private static void clear(int fbo) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glClearColor(0, 0, 0, 0);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
    }

    /** {@code #1912}: Verhalten der vier Pässe; die GPU-Zeit wird nur ausgegeben, nicht belegt. */
    @Test
    void frostedGlassBlursOnlyInsidePanel() {
        int w = 256;
        int h = 128;
        float[] pixels = new float[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = w / 2; x < w; x++) {
                Arrays.fill(pixels, (y * w + x) * 4, (y * w + x) * 4 + 4, 1f);
            }
        }
        try (GlTestContext gl = GlTestContext.create(64, 64); FrostedGlassPass pass = new FrostedGlassPass(w, h)) {
            int stage = GlPassSupport.texture(GL11.GL_RGBA8, w, h, GL11.GL_RGBA, pixels);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            int fbo = target(w, h);
            clear(fbo);
            pass.render(stage, fbo, 64, 20, 128, 60, 8, NONE);
            Image out = read(fbo, w, h);
            assertTrue(out.get(126, 50, 0) > 0.1f && out.get(129, 50, 0) < 0.9f, "Kante verwischt");
            assertTrue(out.get(123, 50, 0) < out.get(128, 50, 0) && out.get(128, 50, 0) < out.get(133, 50, 0));
            assertEquals(0f, out.get(20, 50, 3), "außerhalb unberührt");
            assertEquals(0f, out.get(128, 100, 3), "unterhalb unberührt");
            assertEquals(0f, out.get(64, 20, 3), "Ecke gerundet");
            pass.render(stage, fbo, 64, 20, 128, 60, 8, new float[] {1, 0, 0, 0.5f});
            assertEquals(0.5f, read(fbo, w, h).get(80, 50, 0), 0.02f, "Tönung");
            gl.assertNoGlError();
        }
        try (GlTestContext gl = GlTestContext.create(64, 64);
                FrostedGlassPass pass = new FrostedGlassPass(1920, 1080)) {
            int stage = GlPassSupport.texture(GL11.GL_RGBA8, 1920, 1080, GL11.GL_RGBA, null);
            int fbo = target(1920, 1080);
            long nanos = gl.gpuTimeNanos(() -> pass.render(stage, fbo, 0, 0, 1920, 1080, 0, NONE));
            System.out.println("FROSTED 1080p (Software-GL, kein Beleg): " + nanos / 1e6 + " ms");
        }
    }

    /** {@code #1913}: 100 Panels mit Rahmen und weichen Schatten in einem instanziierten Draw-Call. */
    @Test
    void hundredPanelsNeedOneDrawCall() {
        List<Box> boxes = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            boxes.add(new Box(i % 10 * 60 + 10, i / 10 * 60 + 10, 40, 40, new float[] {1, 0, 0, 1},
                    new float[] {0, 0, 1, 1}, 8, i % 2 == 0 ? 2 : 5, new float[] {0, 1, 0, 1}, 3, 0,
                    new float[] {1, 1, 1, 1}, 0, 6, 4, NONE, 0));
        }
        try (GlTestContext gl = GlTestContext.create(64, 64); SdfUiBoxShader shader = new SdfUiBoxShader()) {
            int fbo = target(600, 600);
            clear(fbo);
            shader.render(boxes, 600, 600);
            assertEquals(1, shader.drawCalls());
            Image out = read(fbo, 600, 600);
            for (int i = 0; i < 100; i++) {
                int x = i % 10 * 60 + 10;
                int y = i / 10 * 60 + 10;
                assertEquals(1f, out.get(x + 1, y + 20, 1), 0.01f, "Rahmen " + i);
                assertTrue(out.get(x + 20, y + 5, 0) > out.get(x + 20, y + 5, 2), "Verlauf oben " + i);
                assertTrue(out.get(x + 20, y + 35, 2) > out.get(x + 20, y + 35, 0), "Verlauf unten " + i);
                float near = out.get(x + 20, y + 43, 3);
                float far = out.get(x + 20, y + 48, 3);
                assertTrue(near > far && far > 0f && near < 1f, "weicher Schatten " + i + " " + near + " " + far);
            }
            // Squircle (ungerade Spalte) füllt die Ecke weiter als der Kreisbogen.
            float squircle = out.get(71, 11, 1) - out.get(71, 11, 0);
            assertTrue(squircle > out.get(11, 11, 1) - out.get(11, 11, 0) + 0.3f, "Squircle");
            clear(fbo);
            shader.render(List.of(new Box(10, 10, 100, 100, WHITE, WHITE, 0, 2, new float[] {0, 0, 0, 1}, 4, 10,
                    NONE, 0, 0, 0, new float[] {1, 0, 0, 1}, 20)), 600, 600);
            Image single = read(fbo, 600, 600);
            assertEquals(0f, single.get(15, 11, 0), 0.01f, "Strich");
            assertTrue(single.get(25, 11, 0) > 0.9f, "Lücke");
            assertTrue(single.get(60, 18, 1) < single.get(60, 60, 1) - 0.1f, "Innenschatten");
            gl.assertNoGlError();
        }
    }

    /** {@code #1914}: selbstschneidende Pfade stimmen je Regel mit der Windungszahl überein, ohne Löcher. */
    @Test
    void selfIntersectingPathsFillWithoutHoles() {
        double[][] star = new double[5][];
        for (int i = 0; i < 5; i++) {
            double a = -Math.PI / 2 + i * 4 * Math.PI / 5;
            star[i] = new double[] {100 + 90 * Math.cos(a), 100 + 90 * Math.sin(a)};
        }
        try (GlTestContext gl = GlTestContext.create(64, 64); VectorPathUiCanvas canvas = new VectorPathUiCanvas()) {
            int fbo = target(200, 200);
            for (FillRule rule : FillRule.values()) {
                for (double[] p : star) {
                    canvas.lineTo(p[0], p[1]);
                }
                clear(fbo);
                canvas.fill(rule, WHITE, fbo, 200, 200);
                Image out = read(fbo, 200, 200);
                int checked = 0;
                for (int y = 0; y < 200; y++) {
                    for (int x = 0; x < 200; x++) {
                        if (distance(star, x + 0.5, y + 0.5) < 1.0) {
                            continue;
                        }
                        int winding = winding(star, x + 0.5, y + 0.5);
                        boolean inside = rule == FillRule.NON_ZERO ? winding != 0 : winding % 2 != 0;
                        assertEquals(inside ? 1f : 0f, out.get(x, y, 3), 0.01f, rule + " " + x + "," + y);
                        checked++;
                    }
                }
                assertTrue(checked > 30_000, "geprüft " + checked);
                assertEquals(rule == FillRule.NON_ZERO ? 1f : 0f, out.get(100, 100, 3), 0.01f, "Sternmitte");
            }
            // Kante bei x = 20,25: analytische Deckung 0,75.
            clear(fbo);
            canvas.moveTo(20.25, 20).lineTo(80, 20).lineTo(80, 80).lineTo(20.25, 80).closePath()
                    .fill(FillRule.NON_ZERO, WHITE, fbo, 200, 200);
            assertEquals(0.75f, read(fbo, 200, 200).get(20, 50, 3), 0.01f);
            // Bézier-Schleife und Kreisbogen.
            clear(fbo);
            canvas.moveTo(40, 150).cubicTo(220, 20, -20, 20, 160, 150).closePath()
                    .fill(FillRule.NON_ZERO, WHITE, fbo, 200, 200);
            assertEquals(1f, read(fbo, 200, 200).get(100, 135, 3), 0.01f, "Bézierfläche");
            clear(fbo);
            canvas.arc(100, 100, 50, 0, 2 * Math.PI).fill(FillRule.EVEN_ODD, WHITE, fbo, 200, 200);
            Image circle = read(fbo, 200, 200);
            assertEquals(1f, circle.get(100, 55, 3), 0.01f);
            assertEquals(0f, circle.get(60, 60, 3), 0.01f);
            // Linienzug: Gelenk und Segmente bleiben deckend.
            clear(fbo);
            canvas.moveTo(20, 20).lineTo(100, 100).lineTo(180, 20).stroke(10, WHITE, fbo, 200, 200);
            Image line = read(fbo, 200, 200);
            for (int i = 20; i <= 100; i++) {
                assertEquals(1f, line.get(i, i, 3), 0.01f, "Linie " + i);
            }
            // Mehr Kanten als eine Zeile der Kantentextur fasst.
            clear(fbo);
            canvas.moveTo(20, 180).lineTo(20, 20);
            for (int i = 1; i <= 1500; i++) {
                canvas.lineTo(20 + i * 0.1, 20);
            }
            canvas.lineTo(170, 180).fill(FillRule.NON_ZERO, WHITE, fbo, 200, 200);
            Image many = read(fbo, 200, 200);
            assertEquals(1f, many.get(100, 100, 3), 0.01f, "Fläche mit vielen Kanten");
            assertEquals(0f, many.get(185, 100, 3), 0.01f);
            gl.assertNoGlError();
        }
    }

    /** {@code #1922}: der Effekt trifft den Teilbaum; bei reduzierten Effekten entsteht das unveränderte Bild. */
    @Test
    void reducedEffectsBypassShaderWithoutLayoutChange() {
        try (GlTestContext gl = GlTestContext.create(200, 100)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(200, 100);
            UiNode plain = panel();
            plain.layout(new Rect2f(20, 20, 100, 50));
            byte[] expected = frame(pipeline, plain);
            PreferencesState preferences = new PreferencesState();
            for (UiLayerPass.Effect effect : List.of(UiLayerPass.Effect.CRT, UiLayerPass.Effect.HOLOGRAM,
                    UiLayerPass.Effect.CHROMATIC_ABERRATION, UiLayerPass.Effect.WATER)) {
                UiNode child = panel();
                try (UiShaderEffectNode node = new UiShaderEffectNode(effect, preferences::isReduceMotion)) {
                    node.add(child);
                    node.layout(new Rect2f(20, 20, 100, 50));
                    Rect2f bounds = child.getBounds();
                    preferences.setReduceMotion(false);
                    assertTrue(!Arrays.equals(expected, frame(pipeline, node)), effect + " wirkt");
                    preferences.setReduceMotion(true);
                    assertArrayEquals(expected, frame(pipeline, node), effect + " umgangen");
                    assertEquals(bounds, child.getBounds());
                    assertEquals(plain.getBounds(), child.getBounds());
                }
            }
            gl.assertNoGlError();
            pipeline.dispose();
        }
    }

    /** {@code #1949}: gescrollter Inhalt blendet entlang der Maskenkante stufenlos aus. */
    @Test
    void scrollContentFadesAlongMaskEdge() {
        float[] mask = new float[64 * 4];
        for (int y = 0; y < 64; y++) {
            Arrays.fill(mask, y * 4, y * 4 + 4, Math.min(1f, y / 32f));
        }
        try (GlTestContext gl = GlTestContext.create(200, 100)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(200, 100);
            pipeline.setClearColor(0, 0, 0, 1);
            int texture = GlPassSupport.texture(GL11.GL_RGBA8, 1, 64, GL11.GL_RGBA, mask);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            UiNode content = new UiNode() {
                @Override
                protected void renderSelf(RenderPipeline2D p, FontManager f, TextureManager t, double time) {
                    Rect2f b = getBounds();
                    p.drawRect(b.x(), b.y(), b.width(), b.height(), 1, 1, 1, 1);
                }
            };
            content.setPreferredSize(100, 300);
            Viewport scroll = new Viewport();
            scroll.addChild(content);
            scroll.setScrollbarVisible(false);
            try (ShaderMaskUiNode node = new ShaderMaskUiNode(texture)) {
                node.add(scroll);
                node.layout(new Rect2f(20, 10, 100, 64));
                scroll.setScrollY(40);
                node.layout(new Rect2f(20, 10, 100, 64));
                byte[] shot = frame(pipeline, node);
                int previous = -1;
                int steps = 0;
                for (int y = 10; y < 74; y++) {
                    // Readback liefert Zeile 0 oben.
                    int value = shot[(y * 200 + 70) * 4] & 255;
                    assertTrue(value >= previous && (previous < 0 || value - previous <= 9), "Stufe bei " + y);
                    steps += value == previous ? 0 : 1;
                    previous = value;
                }
                assertTrue((shot[(10 * 200 + 70) * 4] & 255) <= 4, "oben aus");
                assertEquals(255, previous, "unten voll");
                assertTrue(steps > 25, "Stufen " + steps);
            }
            gl.assertNoGlError();
            pipeline.dispose();
        }
    }

    /** {@code #1934}: Rot-Grün-Verlauf ohne dunkle Mitte, Mischung mit Alpha ebenfalls linear. */
    @Test
    void redGreenGradientHasNoDarkMiddle() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
                LinearSrgbUiCompositor compositor = new LinearSrgbUiCompositor(256, 16)) {
            int fbo = target(256, 16);
            compositor.begin(0, 0, 0);
            compositor.fill(0, 0, 256, 16, 0, new float[] {1, 0, 0, 1}, new float[] {0, 1, 0, 1});
            compositor.resolve(fbo);
            Image out = read(fbo, 256, 16);
            for (int x = 0; x < 256; x++) {
                double luminance = linear(out.get(x, 8, 0)) + linear(out.get(x, 8, 1));
                assertEquals(1.0, luminance, 0.02, "Lichtmenge bei " + x);
            }
            // sRGB-Mischung ergäbe 0,5.
            assertEquals(0.735f, out.get(128, 8, 0), 0.01f);
            assertEquals(0.735f, out.get(128, 8, 1), 0.01f);
            compositor.begin(0, 1, 0);
            compositor.fill(0, 0, 256, 16, 0, new float[] {1, 0, 0, 0.5f}, new float[] {1, 0, 0, 0.5f});
            compositor.resolve(fbo);
            assertEquals(0.735f, read(fbo, 256, 16).get(10, 8, 1), 0.01f, "Transparenz linear");
            gl.assertNoGlError();
        }
    }

    private static double linear(float c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static UiNode panel() {
        return new UiNode() {
            @Override
            protected void renderSelf(RenderPipeline2D p, FontManager f, TextureManager t, double time) {
                Rect2f b = getBounds();
                p.drawRect(b.x(), b.y(), b.width(), b.height(), 0.8f, 0.8f, 0.8f, 1);
                p.drawRect(b.x() + 30, b.y() + 10, 20, 30, 1, 0.2f, 0.1f, 1);
            }
        };
    }

    private static byte[] frame(RenderPipeline2D pipeline, UiNode node) {
        pipeline.beginFrame(200, 100);
        node.render(pipeline, null, null, 0.3);
        return pipeline.getOffscreenFramebuffer().readPixelsRgba();
    }

    private static int winding(double[][] poly, double x, double y) {
        int winding = 0;
        for (int i = 0; i < poly.length; i++) {
            double[] a = poly[i];
            double[] b = poly[(i + 1) % poly.length];
            double side = (b[0] - a[0]) * (y - a[1]) - (x - a[0]) * (b[1] - a[1]);
            if (a[1] <= y && b[1] > y && side > 0) {
                winding++;
            } else if (a[1] > y && b[1] <= y && side < 0) {
                winding--;
            }
        }
        return winding;
    }

    private static double distance(double[][] poly, double x, double y) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i < poly.length; i++) {
            double[] a = poly[i];
            double[] b = poly[(i + 1) % poly.length];
            double dx = b[0] - a[0];
            double dy = b[1] - a[1];
            double t = Math.clamp(((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy), 0.0, 1.0);
            best = Math.min(best, Math.hypot(x - a[0] - t * dx, y - a[1] - t * dy));
        }
        return best;
    }
}
