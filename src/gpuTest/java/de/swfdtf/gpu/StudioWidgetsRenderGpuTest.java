package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.BezierCurveEditor;
import de.swfdtf.ui.DockLayoutEngine;
import de.swfdtf.ui.DockWorkspace;
import de.swfdtf.ui.SceneTimeline;
import de.swfdtf.ui.SplitEditorDocument;
import de.swfdtf.ui.SplitEditorManager;
import de.swfdtf.ui.SplitNode;
import de.swfdtf.ui.StudioPerspectiveManager;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rauchtest der Studio-Widgets aus {@code #1228}–{@code #1231} und {@code #1234} mit echter GL-Pipeline. */
class StudioWidgetsRenderGpuTest {

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void studioWidgetsRenderWithoutGlErrorAndOverlayIsTranslucent() {
        // Eigener FontManager: der Fallback-Atlas wäre an den Kontext eines früheren Tests gebunden.
        try (GlTestContext gl = GlTestContext.create(1280, 720); FontManager fonts = new FontManager()) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(1280, 720);
            try {
                SplitEditorManager editor = new SplitEditorManager();
                editor.layout(new Rect2f(0.0f, 0.0f, 1280.0f, 720.0f));
                SplitEditorManager.Tab tab = editor.open(
                        new SplitEditorDocument("a.vjava", "label start:\n    \"{b} [x]\"\n"), true);
                editor.split(tab.id(), SplitNode.Orientation.VERTICAL);
                for (int i = 0; i < 12; i++) {
                    editor.open(new SplitEditorDocument("f" + i + ".vjava", "x"), false);
                }
                editor.dispatchCharTyped('{');
                draw(pipeline, fonts, editor);

                SceneTimeline timeline = new SceneTimeline();
                SceneTimeline.Track track = timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, "eve", "xpos");
                track.add(0.0, 0.0f);
                track.add(1.0, 100.0f);
                BezierCurveEditor curves = new BezierCurveEditor(timeline);
                curves.layout(new Rect2f(0.0f, 0.0f, 1280.0f, 720.0f));
                curves.select(track);
                draw(pipeline, fonts, curves);

                StudioPerspectiveManager perspectives = new StudioPerspectiveManager();
                perspectives.layout(new Rect2f(0.0f, 0.0f, 1280.0f, 720.0f));
                DockWorkspace workspace = perspectives.workspace();
                Rect2f header = workspace.headerBounds("preview");
                Rect2f zone = workspace.zoneBounds("middle", DockLayoutEngine.DockSide.RIGHT);
                workspace.dispatchMouseDown(header.x() + 5.0f, header.y() + 5.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
                workspace.dispatchMouseMove(zone.x() + 5.0f, zone.y() + 5.0f);
                Rect2f preview = workspace.previewBounds().orElseThrow();

                pipeline.beginFrame(1280, 720);
                perspectives.render(pipeline, fonts, null, 0.0);
                ByteBuffer pixel = ByteBuffer.allocateDirect(4);
                GL11.glReadPixels(Math.round(preview.x() + preview.width() * 0.5f),
                        720 - Math.round(preview.bottom() - 20.0f), 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
                pipeline.endFrame();
                int blue = pixel.get(2) & 0xff;
                assertTrue(blue > 60 && blue < 200, "halbtransparentes Blau erwartet, Blauanteil " + blue);
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }

    private static void draw(RenderPipeline2D pipeline, FontManager fonts, UiNode node) {
        pipeline.beginFrame(1280, 720);
        node.render(pipeline, fonts, null, 0.0);
        pipeline.endFrame();
    }
}
