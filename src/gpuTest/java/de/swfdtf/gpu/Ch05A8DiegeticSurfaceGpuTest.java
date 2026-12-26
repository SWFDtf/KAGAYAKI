package de.swfdtf.gpu;

import de.swfdtf.graphics.Camera3D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import de.swfdtf.ui.DiegeticSurfaceUiProjector;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.UiNode;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1918}: auf dem um 45° gedrehten Panel trifft der Sehstrahl genau den sichtbaren Button. */
class Ch05A8DiegeticSurfaceGpuTest {

    private static final int W = 400;
    private static final int H = 300;
    private static final Rect2f BUTTON = new Rect2f(160, 40, 80, 60);

    @Test
    void obliqueRayHitsExactlyTheVisibleButton() {
        AtomicInteger clicks = new AtomicInteger();
        TextButton button = new TextButton("", clicks::incrementAndGet);
        button.setBackgroundColorHex("#ff0000");
        button.setCornerRadius(0f);
        UiNode screen = new UiNode() {
            @Override
            public void layout(Rect2f bounds) {
                super.layout(bounds);
                button.layout(BUTTON);
            }
        };
        screen.setBackgroundColorHex("#0000ff");
        screen.addChild(button);
        for (float degrees : new float[] {45f, -45f}) {
            try (GlTestContext gl = GlTestContext.create(64, 64);
                    DiegeticSurfaceUiProjector panel = new DiegeticSurfaceUiProjector(screen, 320, 240, 3.2f, 2.4f)) {
                panel.setTransform(new Matrix4f().translate(0.2f, -0.1f, 0f)
                        .rotateY((float) Math.toRadians(degrees)));
                Camera3D camera = new Camera3D();
                camera.setPosition(0f, 0.4f, 3f);
                int fbo = GlPassSupport.framebuffer(
                        GlPassSupport.texture(GL11.GL_RGBA8, W, H, GL11.GL_RGBA, null), W, H);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                GL11.glClearColor(0, 0, 0, 0);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                panel.renderScreen(null, null, 0.0);
                panel.draw(camera, fbo, W, H);
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                float[] image = GlPassSupport.read(W, H, GL11.GL_RGBA, 4);
                gl.assertNoGlError();

                int red = 0;
                int other = 0;
                double sumX = 0;
                double sumY = 0;
                for (int y = 0; y < H; y++) {
                    for (int x = 0; x < W; x++) {
                        int at = ((H - 1 - y) * W + x) * 4;
                        boolean isRed = image[at] > 0.95f && image[at + 2] < 0.05f;
                        boolean isNot = image[at] < 0.05f;
                        if (!isRed && !isNot) {
                            continue;
                        }
                        Vec2f hit = panel.hit(camera.screenPointToRay(x + 0.5f, y + 0.5f, W, H)).orElse(null);
                        assertEquals(isRed, hit != null && BUTTON.contains(hit.x(), hit.y()),
                                "Pixel " + x + "," + y + " bei " + degrees);
                        if (isRed) {
                            red++;
                            sumX += x + 0.5;
                            sumY += y + 0.5;
                        } else {
                            other++;
                        }
                    }
                }
                assertTrue(red > 500 && other > 50_000, red + " rote, " + other + " andere Pixel");

                Camera3D.Ray3D ray = camera.screenPointToRay((float) (sumX / red), (float) (sumY / red), W, H);
                int before = clicks.get();
                panel.mouseMove(ray);
                assertTrue(button.isHovered());
                panel.mouseDown(ray, 0);
                panel.mouseUp(ray, 0);
                assertEquals(before + 1, clicks.get(), "Klick auf den sichtbaren Button");
                panel.mouseDown(ray, 0);
                panel.mouseUp(camera.screenPointToRay(2, 2, W, H), 0);
                assertEquals(before + 1, clicks.get(), "Loslassen neben der Fläche klickt nicht");
            }
        }
    }
}
