package de.swfdtf.gpu;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.RenderCommandBuffer;
import de.swfdtf.core.RenderTarget;
import de.swfdtf.core.RenderTargetFormat;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.graphics.SpriteNode;
import de.swfdtf.graphics.Texture;
import de.swfdtf.math.Rect2f;
import de.swfdtf.tools.DrawCallInspector;
import de.swfdtf.tools.GlShaderPipelineFactory;
import de.swfdtf.tools.SceneHierarchyInspector;
import de.swfdtf.tools.ShaderTuningEditor;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Echte GL-Pixel zu {@code #1321}, {@code #1323} und {@code #1334}. */
class Ch02InspectorToolsGpuTest {

    private static final int SIZE = 64;

    @Test
    void selectingDrawCallFourteenHighlightsExactlyItsQuad() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            RenderCommandBuffer frame = new RenderCommandBuffer().clear(0, 0, 0, 1);
            for (int i = 0; i < 16; i++) {
                float x = -1.0f + (i % 4) * 0.5f;
                float y = -1.0f + (i / 4) * 0.5f;
                frame.drawTriangles(quad(x, y, 0.5f));
            }
            Gl33RenderDevice device = new Gl33RenderDevice();
            RenderTarget target = device.createRenderTarget(SIZE, SIZE, RenderTargetFormat.RGBA8);
            DrawCallInspector inspector = new DrawCallInspector(device, frame, target);
            assertEquals(16, inspector.draws().size());

            inspector.highlight(14);

            // Draw #14 (Index 13): Spalte 1, Zeile 3, je 16 Pixel.
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    boolean inside = x >= 16 && x < 32 && y >= 48;
                    assertEquals(inside, target.channel(x, y, 0) > 0.9f && target.channel(x, y, 2) > 0.9f,
                            x + "," + y);
                    if (!inside) {
                        assertTrue(target.channel(x, y, 1) < 0.3f);
                    }
                }
            }
            gl.assertNoGlError();
        }
    }

    private static float[] quad(float x, float y, float s) {
        float[][] c = {{x, y}, {x + s, y}, {x + s, y + s}, {x, y}, {x + s, y + s}, {x, y + s}};
        float[] out = new float[36];
        for (int i = 0; i < 6; i++) {
            out[i * 6] = c[i][0];
            out[i * 6 + 1] = c[i][1];
            out[i * 6 + 3] = 1.0f;
            out[i * 6 + 5] = 1.0f;
        }
        return out;
    }

    @Test
    void syntaxErrorKeepsPreviousShaderAndUnderlinesExactLine() {
        String vertex = "#version 330 core\nvoid main() { gl_Position = vec4(0.0); }\n";
        String valid = "#version 330 core\nuniform float strength; // @uniform min=0 max=2 default=0.5\n"
                + "out vec4 color;\nvoid main() {\n    color = vec4(strength);\n}\n";
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE);
             ShaderTuningEditor<ShaderProgram> editor = new ShaderTuningEditor<>(
                     new GlShaderPipelineFactory(gl.window()), vertex)) {
            editor.layout(new Rect2f(0, 0, 400, 300));
            assertTrue(editor.apply(valid), editor.error());
            ShaderProgram first = editor.current();
            assertEquals(0.5f, editor.values().get("strength"));
            assertNotNull(editor.sliders().get("strength"));

            assertFalse(editor.apply(valid.replace("vec4(strength);", "vec4(strength)) ;")));
            assertSame(first, editor.current());
            assertTrue(first.isCompiled());
            assertEquals(5, editor.codeArea().errorLine(), editor.error());
            assertNotNull(editor.codeArea().underline());
        }
    }

    @Test
    void disablingLayerInInspectorHidesItInNextFrame() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(SIZE, SIZE);
            Texture white = Texture.createFromRgba(1, 1, new byte[] {-1, -1, -1, -1}, true, "white");
            try {
                SceneGraph graph = new SceneGraph();
                SpriteNode sprite = new SpriteNode("s", "eva");
                sprite.setTexture(white);
                sprite.setSize(SIZE, SIZE);
                graph.addNode(SceneGraph.LAYER_MASTER, sprite);
                int background = renderedRed(pipeline, new SceneGraph());
                SceneHierarchyInspector inspector = new SceneHierarchyInspector(graph);
                assertTrue(renderedRed(pipeline, graph) > 200);

                int master = inspector.rows().indexOf("[x] Ebene master");
                inspector.toggle(master);

                assertEquals("[ ] Ebene master", inspector.rows().get(master));
                assertEquals(background, renderedRed(pipeline, graph));
            } finally {
                white.dispose();
                pipeline.dispose();
            }
            gl.assertNoGlError();
        }
    }

    private static int renderedRed(RenderPipeline2D pipeline, SceneGraph graph) {
        pipeline.beginFrame(SIZE, SIZE);
        pipeline.renderSceneGraph(graph);
        pipeline.endFrame();
        GL11.glFinish();
        ByteBuffer out = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(SIZE / 2, SIZE / 2, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, out);
        return out.get(0) & 0xFF;
    }
}
