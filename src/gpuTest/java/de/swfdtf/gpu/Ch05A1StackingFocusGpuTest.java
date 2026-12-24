package de.swfdtf.gpu;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.InputModality;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.UiStateStyles;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pixelnachweis für {@code #1852} (Stapelkontext) und {@code #1861} ({@code :focus-visible}) auf echter GPU. */
class Ch05A1StackingFocusGpuTest {

    private static final int W = 320;
    private static final int H = 180;

    private static int[] pixel(int x, int yFromTop) {
        ByteBuffer p = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(x, H - 1 - yFromTop, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, p);
        return new int[] {p.get(0) & 255, p.get(1) & 255, p.get(2) & 255};
    }

    private static boolean pureGreen(int[] rgb) {
        return rgb[1] > 200 && rgb[0] < 40 && rgb[2] < 40;
    }

    @Test
    void childOfLowContextStaysBehindOverlayAndFocusRingOnlyForKeyboard() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            try {
                Fixed root = new Fixed();
                Fixed parent = new Fixed();
                Fixed child = new Fixed();
                Fixed overlay = new Fixed();
                parent.setZIndex(1);
                child.setZIndex(9999);
                overlay.setZIndex(2);
                child.setBackgroundColorHex("#ff0000");
                overlay.setBackgroundColorHex("#0000ff");
                parent.addChild(child);
                root.addChild(overlay);
                root.addChild(parent);
                TextButton button = new TextButton("", () -> { });
                button.setStateStyles(UiStateStyles.of(Map.of(":focus-visible|border_color", "#00ff00",
                        ":focus-visible|border_thickness", "6")));
                button.setFocused(true);
                root.layout(new Rect2f(0, 0, 100, 100));
                button.layout(new Rect2f(150, 50, 100, 40));

                InputModality.navigationUsed();
                pipeline.beginFrame(W, H);
                root.render(pipeline, null, null, 0.0);
                button.render(pipeline, null, null, 0.0);
                pipeline.endFrame();
                int[] overlap = pixel(50, 50);
                assertTrue(overlap[2] > 200 && overlap[0] < 40, "Overlay oben");
                assertTrue(pureGreen(pixel(152, 70)), "Fokusrahmen sichtbar");

                InputModality.pointerUsed();
                pipeline.beginFrame(W, H);
                button.render(pipeline, null, null, 0.0);
                pipeline.endFrame();
                assertTrue(!pureGreen(pixel(152, 70)), "kein Fokusrahmen nach Mauseingabe");
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }
}
