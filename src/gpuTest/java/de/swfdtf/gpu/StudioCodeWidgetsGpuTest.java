package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.FoldingCodeView;
import de.swfdtf.ui.FrameBudgetGraph;
import de.swfdtf.ui.MultiModeCommandPalette;
import de.swfdtf.ui.ProjectSymbolIndex;
import de.swfdtf.ui.ReferenceListPanel;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rendert die Widgets zu {@code #1244}, {@code #1247}, {@code #1248} und {@code #1249} auf echter GPU: der
 * Spike-Balken ist im Bild rot, Texte (auch mit {@code {…}}/{@code […]}) zeichnen ohne GL-Fehler.
 */
class StudioCodeWidgetsGpuTest {

    private static int pixel(float x, float yFromTop) {
        ByteBuffer rgba = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels((int) x, 400 - 1 - (int) yFromTop, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba);
        return (rgba.get(0) & 255) << 16 | (rgba.get(1) & 255) << 8 | rgba.get(2) & 255;
    }

    @Test
    void widgetsRenderAndSpikeBarIsRed() {
        try (GlTestContext gl = GlTestContext.create(128, 128)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(480, 400);
            // Eigener FontManager: der statische Fallback hielte Atlas-Texturen früherer Testkontexte.
            try (FontManager fonts = new FontManager()) {
                FrameBudgetGraph graph = new FrameBudgetGraph();
                graph.layout(new Rect2f(0, 0, 480, 400));
                graph.addFrame(5_000_000L, List.of());
                graph.addFrame(35_000_000L, List.of(new FrameBudgetGraph.Zone("physics", 33_000_000L, List.of())));
                Rect2f normal = graph.barBounds(0);
                Rect2f spike = graph.barBounds(1);
                graph.dispatchMouseDown(spike.x() + 1, spike.y() + 5, GLFW.GLFW_MOUSE_BUTTON_LEFT);

                pipeline.beginFrame(480, 400);
                graph.render(pipeline, fonts, null, 0.0);
                assertEquals(0xF85149, pixel(spike.x() + 0.5f, spike.y() + 5), "Spike rot");
                assertEquals(0x3FB950, pixel(normal.x() + 0.5f, normal.y() + normal.height() - 3), "normal grün");

                Path file = Path.of("a.vjava");
                String source = "label shop:\n    \"{b}x[y]\"\n    jump shop\n";
                ProjectSymbolIndex index = new ProjectSymbolIndex();
                index.putFile(file, source);
                FoldingCodeView view = new FoldingCodeView();
                view.layout(new Rect2f(0, 0, 480, 400));
                view.setDocument(file, source);
                view.setFocused(true);
                view.render(pipeline, fonts, null, 0.0);
                view.collapseAll();
                view.render(pipeline, fonts, null, 0.0);

                MultiModeCommandPalette palette = new MultiModeCommandPalette((f, l) -> { }, () -> 0L);
                palette.layout(new Rect2f(0, 0, 480, 300));
                palette.addSymbols(index);
                palette.open("@sh");
                palette.render(pipeline, fonts, null, 0.0);

                ReferenceListPanel panel = new ReferenceListPanel((f, l) -> { });
                panel.layout(new Rect2f(0, 0, 480, 300));
                panel.show(index.referencesByFile(ProjectSymbolIndex.Kind.LABEL, "shop"));
                panel.render(pipeline, fonts, null, 0.0);
                assertTrue(panel.rowTexts().size() == 2, panel.rowTexts().toString());
                pipeline.endFrame();
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }
}
