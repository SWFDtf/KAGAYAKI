package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.GpuUploadQueue;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.AsyncImageStreamer;
import de.swfdtf.ui.BreadcrumbBar;
import de.swfdtf.ui.DopeSheetView;
import de.swfdtf.ui.EditorCodeLens;
import de.swfdtf.ui.EditorInlayHints;
import de.swfdtf.ui.HoverPreviewPopover;
import de.swfdtf.ui.HoverPreviewResolver;
import de.swfdtf.ui.SceneTimeline;
import de.swfdtf.ui.SmartCodeTextArea;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.stb.STBImageWrite;

import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Editor-Dekorationen, Hover-Miniatur und Spur-Schalter auf echter GPU ({@code #1255}–{@code #1260}, #1269). */
class SmartEditorGpuTest {

    private static int pixel(float x, float yFromTop) {
        ByteBuffer rgba = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels((int) x, 400 - 1 - (int) yFromTop, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba);
        return (rgba.get(0) & 255) << 16 | (rgba.get(1) & 255) << 8 | rgba.get(2) & 255;
    }

    @Test
    void editorWidgetsRenderAndHoverThumbnailIsUploaded(@TempDir Path root) throws Exception {
        Path images = Files.createDirectories(root.resolve("assets/images"));
        ByteBuffer red = BufferUtils.createByteBuffer(64 * 36 * 4);
        while (red.hasRemaining()) {
            red.put((byte) 255).put((byte) 0).put((byte) 0).put((byte) 255);
        }
        red.flip();
        STBImageWrite.stbi_write_png(images.resolve("bg_cafe_rain.png").toString(), 64, 36, 4, red, 256);

        try (GlTestContext gl = GlTestContext.create(128, 128)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(480, 400);
            try (FontManager fonts = new FontManager();
                    AsyncImageStreamer streamer = AsyncImageStreamer.forGpu(new GpuUploadQueue(2_000_000L), 1, 32L << 20, 240)) {
                String source = "label start:\n    if mut:\n        scene bg_cafe_rain\n        jump start\n"
                        + "    \"[x] {b}y\"\n".repeat(30);
                SmartCodeTextArea editor = new SmartCodeTextArea();
                editor.layout(new Rect2f(0, 0, 480, 400));
                editor.setFocused(true);
                editor.setText(source);
                editor.setCodeLenses(text -> EditorCodeLens.compute(text, List.of()), label -> { });
                editor.setInlayHints(text -> List.of(new EditorInlayHints.Hint(0, 11, "[2.8s]")));
                BreadcrumbBar bar = new BreadcrumbBar(editor, "a.vjava");
                bar.layout(new Rect2f(0, 0, 480, 22));
                AtomicLong now = new AtomicLong();
                HoverPreviewPopover popover = new HoverPreviewPopover(streamer,
                        new HoverPreviewResolver(root, List.of(source)), Runnable::run, now::get);
                popover.pointAt(source, source.indexOf("bg_cafe") + 2, 100, 100);
                now.set(HoverPreviewPopover.DWELL_NANOS);
                for (int i = 0; i < 300
                        && popover.thumbnail().orElseThrow().state() != AsyncImageStreamer.State.READY; i++) {
                    streamer.beginFrame();
                    popover.pointAt(source, source.indexOf("bg_cafe") + 2, 100, 100);
                    Thread.sleep(10);
                }
                assertEquals(AsyncImageStreamer.State.READY, popover.thumbnail().orElseThrow().state());

                pipeline.beginFrame(480, 400);
                editor.render(pipeline, fonts, null, 0.0);
                editor.revealLine(25);
                assertTrue(!editor.stickyHeader().headers().isEmpty());
                editor.render(pipeline, fonts, null, 0.0);
                bar.render(pipeline, fonts, null, 0.0);
                popover.render(pipeline, fonts, null, 0.0);
                assertEquals(0xFF0000, pixel(100 + 8 + 100, 100 + 18 + 60), "Miniatur sichtbar");

                SceneTimeline timeline = new SceneTimeline();
                SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "a", "xpos");
                track.add(1.0, 0);
                track.setLocked(true);
                DopeSheetView sheet = new DopeSheetView(timeline);
                sheet.layout(new Rect2f(0, 0, 480, 400));
                sheet.render(pipeline, fonts, null, 0.0);
                Rect2f lock = sheet.toggleBounds(0, 2);
                assertEquals(0xF0883E, pixel(lock.x() + 1, lock.y() + 1), "aktiver Lock-Schalter");
                pipeline.endFrame();
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }
}
