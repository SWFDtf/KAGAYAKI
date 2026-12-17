package de.swfdtf.gpu;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineLogger;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.state.SimplePersistentAccess;
import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Echte GL-Pixel: {@code Step Back} stellt die Bühnengrafik wieder her ({@code #1242}). */
class StepBackStageGpuTest {

    private static final int WIDTH = 640;
    private static final int HEIGHT = 360;

    private static ByteBuffer render(RenderPipeline2D pipeline, SceneGraph graph) {
        pipeline.beginFrame(WIDTH, HEIGHT);
        pipeline.renderSceneGraph(graph);
        pipeline.endFrame();
        GL11.glFinish();
        ByteBuffer pixels = ByteBuffer.allocateDirect(WIDTH * HEIGHT * 4);
        GL11.glReadPixels(0, 0, WIDTH, HEIGHT, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        return pixels;
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void stepBackRestoresRenderedStage() {
        String source = "label start:\n    $gold = 10\n    show lena at left\n    \"Hallo\"\n"
                + "    $gold += 5\n    move lena 900 100\n    \"Danke\"\n";
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("t.vjava"), source);
        Map<String, VJavaAst.LabelNode> labels = new LinkedHashMap<>();
        ast.labels().forEach(l -> labels.put(l.name(), l));
        VJavaAst.ProjectAst project = new VJavaAst.ProjectAst(Path.of("."), null, List.of(Path.of("t.vjava")),
                Map.of(), Map.of(), Map.of(), Map.of(), labels,
                Map.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        try (GlTestContext gl = GlTestContext.create(WIDTH, HEIGHT)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(1920, 1080);
            TextureManager textures = new TextureManager(Path.of("."));
            try {
                SceneGraph graph = new SceneGraph();
                SceneController scene =
                        new SceneController(graph, textures, new EngineLogger(), Path.of("."), true);
                ScriptRuntime runtime = new ScriptRuntime(project, new EngineAPI(EngineConfig.defaults()), new SimpleStateStore(),
                        new SimplePersistentAccess(), scene);
                ScriptDebugger debugger = new ScriptDebugger();
                debugger.attach(runtime);
                debugger.addBreakpoint("start", 3);
                debugger.continueExecution(runtime);
                debugger.continueExecution(runtime);
                ByteBuffer before = render(pipeline, graph);

                debugger.stepInto(runtime);
                debugger.stepInto(runtime);
                assertEquals(15, runtime.getStateStore().getInt("gold", -1));
                assertNotEquals(before, render(pipeline, graph), "Sprite-Bewegung muss sichtbar sein");

                assertTrue(debugger.stepBack());
                assertTrue(debugger.stepBack());
                assertEquals(10, runtime.getStateStore().getInt("gold", -1));
                assertEquals(before, render(pipeline, graph), "Bühnengrafik pixelgleich");
                gl.assertNoGlError();
            } finally {
                textures.dispose();
                pipeline.dispose();
            }
        }
    }
}
