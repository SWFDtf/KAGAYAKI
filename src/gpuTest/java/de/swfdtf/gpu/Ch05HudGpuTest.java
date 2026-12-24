package de.swfdtf.gpu;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.DirectionalAudioRadarHud;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.HeroTransitionCoordinator;
import de.swfdtf.ui.StatusEffectBarWidget;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pixelbelege für {@code #1865}, {@code #1874} und {@code #1879}. */
class Ch05HudGpuTest {

    private static final int SIZE = 256;

    private static ByteBuffer pixels() {
        ByteBuffer out = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
        GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, out);
        return out;
    }

    /** RGB an Bildschirmkoordinate (Ursprung oben links). */
    private static int rgb(ByteBuffer p, int x, int y) {
        int i = ((SIZE - 1 - y) * SIZE + x) * 4;
        return (p.get(i) & 255) << 16 | (p.get(i + 1) & 255) << 8 | (p.get(i + 2) & 255);
    }

    private static UiNode box(float x, float y, float w, float h) {
        UiNode node = new Fixed();
        node.layout(new Rect2f(x, y, w, h));
        return node;
    }

    @Test
    void heroIsDrawnInEveryFrameAndEndsOnTargetPixels() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(SIZE, SIZE);
            try {
                HeroTransitionCoordinator hero = new HeroTransitionCoordinator();
                HeroTransitionCoordinator.HeroPainter red = (p, t, r, radius) -> p.drawRoundedRect(
                        r.x(), r.y(), r.width(), r.height(), radius, new float[] {1, 0, 0, 1}, 0,
                        new float[] {0, 0, 0, 0});
                UiNode from = box(8, 8, 40, 40);
                UiNode to = box(120, 130, 96, 80);
                hero.register(from, "x", 4, red);
                hero.register(to, "x", 12, red);
                hero.layout(new Rect2f(0, 0, SIZE, SIZE));
                pipeline.beginFrame(SIZE, SIZE);
                red.paint(pipeline, null, to.getBounds(), 12);
                pipeline.endFrame();
                ByteBuffer reference = pixels();
                hero.begin(from, to);
                ByteBuffer last = null;
                int frames = 0;
                while (hero.isRunning() && frames++ < 600) {
                    Rect2f area = hero.flightBounds("x");
                    pipeline.beginFrame(SIZE, SIZE);
                    hero.render(pipeline, null, null, 0);
                    pipeline.endFrame();
                    last = pixels();
                    int cx = (int) (area.x() + area.width() / 2);
                    int cy = (int) (area.y() + area.height() / 2);
                    assertEquals(0xff0000, rgb(last, cx, cy), "Frame " + frames);
                    hero.update(1.0 / 60.0);
                }
                assertEquals(0, differing(reference, last), "letzter Flug-Frame gegen Ziel");
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }

    /** Pixel, die sich deutlich unterscheiden (Toleranz für die letzte Federabweichung unter 0,1 px). */
    private static int differing(ByteBuffer a, ByteBuffer b) {
        int count = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int p = rgb(a, x, y);
                int q = rgb(b, x, y);
                if (Math.abs((p >> 16) - (q >> 16)) > 32) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    void cooldownSectorIsClippedToIconAndRadarArcSitsAtBearing() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(SIZE, SIZE);
            try {
                StatusEffectBarWidget bar = new StatusEffectBarWidget();
                bar.layout(new Rect2f(100, 100, 56, 70));
                bar.apply("a", null, "#ffffff", 4.0, 1);
                bar.update(1.0);
                pipeline.beginFrame(SIZE, SIZE);
                bar.render(pipeline, null, null, 0);
                pipeline.endFrame();
                ByteBuffer frame = pixels();
                assertTrue((rgb(frame, 140, 108) >> 16) < 130, "abgelaufenes Viertel oben rechts abgedunkelt");
                assertTrue((rgb(frame, 108, 140) >> 16) > 220, "Rest hell");
                assertEquals(rgb(frame, 20, 20), rgb(frame, 150, 98), "außerhalb des Icons unverändert");

                DirectionalAudioRadarHud radar = new DirectionalAudioRadarHud();
                radar.layout(new Rect2f(0, 0, SIZE, SIZE));
                radar.show(List.of(new DirectionalAudioRadarHud.Blip(1,
                        DirectionalAudioRadarHud.Category.ALARM, 60.0f)));
                pipeline.beginFrame(SIZE, SIZE);
                radar.render(pipeline, null, null, 0);
                pipeline.endFrame();
                ByteBuffer arc = pixels();
                int background = rgb(arc, 2, 2);
                double sumX = 0;
                double sumY = 0;
                for (int y = 0; y < SIZE; y++) {
                    for (int x = 0; x < SIZE; x++) {
                        double dx = x + 0.5 - SIZE / 2.0;
                        double dy = y + 0.5 - SIZE / 2.0;
                        double r = Math.hypot(dx, dy);
                        if (r > SIZE / 2.0 - 12 && rgb(arc, x, y) != background) {
                            sumX += dx;
                            sumY += dy;
                        }
                    }
                }
                assertEquals(60.0, Math.toDegrees(Math.atan2(sumX, -sumY)), 5.0);
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }
}
