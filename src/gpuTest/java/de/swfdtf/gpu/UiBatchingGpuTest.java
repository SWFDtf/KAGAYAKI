package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.NineSliceDrawable;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.UiLayerPass;
import de.swfdtf.graphics.UiOverdrawHeatmapPass;
import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.Bar;
import de.swfdtf.ui.Checkbox;
import de.swfdtf.ui.Frame;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.Slider;
import de.swfdtf.ui.StatusBadge;
import de.swfdtf.ui.StatusPalette;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ToggleSwitch;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.UiShaderEffectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1831}: UI-Batching in der Pipeline auf echter GPU. */
class UiBatchingGpuTest {

    private static final int W = 1600;
    private static final int H = 900;

    private static Texture checker(String name, int r, int g, int b) {
        byte[] rgba = new byte[16 * 16 * 4];
        for (int i = 0; i < 256; i++) {
            boolean light = ((i % 16) / 4 + (i / 16) / 4) % 2 == 0;
            rgba[i * 4] = (byte) (light ? r : r / 3);
            rgba[i * 4 + 1] = (byte) (light ? g : g / 3);
            rgba[i * 4 + 2] = (byte) (light ? b : b / 3);
            rgba[i * 4 + 3] = (byte) (i % 16 < 2 ? 128 : 255);
        }
        return Texture.createFromRgba(16, 16, rgba, false, name);
    }

    /** Knoten, der sein Bild selbst zeichnet. */
    private static UiNode painted(Consumer<RenderPipeline2D> paint) {
        return new UiNode() {
            @Override
            protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                      double seconds) {
                paint.accept(pipeline);
            }
        };
    }

    private static Screen mixedScreen(Texture red, Texture blue) {
        NineSliceDrawable nine = new NineSliceDrawable(red, 4.0f);
        List<Rect2f> cells = new ArrayList<>();
        Frame root = new Frame() {
            @Override
            public void layout(Rect2f resolved) {
                super.layout(resolved);
                for (int i = 0; i < getChildren().size(); i++) {
                    getChildren().get(i).layout(i < cells.size() ? cells.get(i) : resolved);
                }
            }
        };
        Screen screen = new Screen("mixed");
        screen.setRoot(root);
        screen.layout(W, H);
        for (int i = 0; i < 500; i++) {
            float x = 8 + (i % 20) * 79.0f;
            float y = 8 + (i / 20) * 35.5f;
            Rect2f r = new Rect2f(x, y, 74, 30);
            UiNode node = switch (i % 10) {
                case 0 -> new TextWidget("Text " + i);
                case 1 -> new TextButton("B" + i, () -> { });
                case 2 -> new Bar(i % 37, 37);
                case 3 -> new Checkbox("C" + i);
                case 4 -> new Slider(i % 11, 0, 10, v -> { });
                case 5 -> new ToggleSwitch("T" + i);
                case 6 -> painted(p -> p.drawTexturedQuad((r.x() > 700 ? red : blue).getTextureId(),
                        r.x(), r.y(), r.width(), r.height()));
                case 7 -> painted(p -> nine.render(p, r.x(), r.y(), r.width(), r.height()));
                case 8 -> new TextInput("", value -> { });
                default -> new StatusBadge(StatusPalette.Status.values()[i % StatusPalette.Status.values().length]);
            };
            if (node instanceof TextInput input) {
                input.setText("Eingabe " + i + " mit Überlauf");
            }
            cells.add(r);
            root.addChild(node);
        }
        screen.layout(W, H);
        return screen;
    }

    private static SceneNode box(String id, float x, float y, float r, float g, float b) {
        SceneNode node = new SceneNode(id);
        node.getTransform().setXpos(x);
        node.getTransform().setYpos(y);
        node.setSize(150, 100);
        node.setFillColor(r, g, b, 0.8f);
        return node;
    }

    private static SceneGraph sceneNodes() {
        Texture red = checker("red2", 230, 80, 60);
        Texture blue = checker("blue2", 60, 120, 230);
        SceneGraph graph = new SceneGraph();
        SceneLayer layer = graph.getOrCreateLayer("fx", SceneLayer.Z_SCREENS);
        for (int i = 0; i < 40; i++) {
            SceneNode n = box("n" + i, 40 + (i % 8) * 190, 40 + (i / 8) * 160, 0.2f + (i % 5) * 0.15f, 0.5f, 0.7f);
            n.setZOrder(i);
            if (i % 2 == 0) {
                n.setCornerRadius(18);
                n.setBorderThickness(3);
                n.setBorderColor(1, 1, 0, 1);
            }
            if (i % 3 == 0) {
                n.setTextureId((i % 2 == 0 ? red : blue).getTextureId());
                n.setFillColor(1, 1, 1, 1);
            }
            if (i % 5 == 0) {
                n.setShadow(6, 8, 12, new float[] {0, 0, 0, 0.6f});
            }
            if (i % 4 == 1) {
                n.getTransform().setRotate(i * 7.0f);
                n.getTransform().setXanchor(0.5f);
                n.getTransform().setYanchor(0.5f);
            }
            if (i % 7 == 3) {
                n.setOutlineHighlight(4, "#00ffff");
                n.setHovered(true);
            }
            n.setBlendMode(SceneNode.BlendMode.values()[(i / 3) % SceneNode.BlendMode.values().length]);
            if (i % 9 == 6) {
                n.setTintSolid("#ff33cc");
            }
            if (i % 11 == 4) {
                n.getTransform().setColorMatrix(ColorMatrix4f.saturation(0.0f));
            }
            layer.addNode(n);
        }
        return graph;
    }

    /** Verlauf, Nine-Slice, verschachtelter Beschnitt, Transformation, Shader-Ebene, mehr Texturen als Plätze. */
    private static UiNode effects(UiShaderEffectNode shader) {
        NineSliceDrawable nine = new NineSliceDrawable(checker("nine", 60, 200, 90), 5.0f);
        List<Texture> many = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            many.add(checker("t" + i, 40 + i * 17, 250 - i * 15, 120));
        }
        shader.add(painted(p -> p.drawRoundedRect(1000, 620, 260, 140, 40, 0.9f, 0.3f, 0.1f, 0.8f)));
        UiNode node = painted(p -> {
            p.drawGradientQuad(100, 650, 300, 120, new float[] {1, 0, 0, 1}, new float[] {0, 1, 0, 1},
                    new float[] {0, 0, 1, 1}, new float[] {1, 1, 1, 0.3f});
            nine.render(p, 430, 650, 200, 120);
            p.pushScissor(new Rect2f(660, 660, 180, 90));
            p.drawRect(640, 640, 300, 60, 0.9f, 0.6f, 0.1f, 1);
            p.pushScissor(new Rect2f(700, 690, 400, 400));
            p.drawRoundedRect(660, 660, 200, 120, 30, 0.1f, 0.9f, 0.6f, 0.7f);
            p.popScissor();
            p.popScissor();
            p.pushUiTransform(1.5f, 500, 200);
            p.drawRect(300, 300, 80, 50, 0.3f, 0.3f, 1, 0.9f);
            p.popUiTransform();
            for (int i = 0; i < many.size(); i++) {
                p.drawTexturedQuad(many.get(i).getTextureId(), 100 + i * 90, 790, 80, 80);
            }
            p.drawTexturedQuad(many.get(0).getTextureId(), 1300, 650, 120, 90, null, new float[] {1, 0.5f, 1, 0.7f},
                    ColorMatrix4f.saturation(0.0f), 25.0f, 0.5f, 0.5f);
        });
        node.addChild(shader);
        return node;
    }

    private static byte[] frame(RenderPipeline2D pipeline, Runnable draw) {
        pipeline.beginFrame(W, H);
        draw.run();
        pipeline.endFrame();
        ByteBuffer buffer = BufferUtils.createByteBuffer(W * H * 4);
        GL11.glReadPixels(0, 0, W, H, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
        byte[] pixels = new byte[W * H * 4];
        buffer.get(pixels);
        return pixels;
    }

    // Rundung zwischen den Aufrufen darf höchstens eine Stufe ausmachen.
    private static void assertSameImage(byte[] unbatched, byte[] batched, String scene) {
        int lit = 0;
        for (int i = 0; i < unbatched.length; i++) {
            assertTrue(Math.abs((unbatched[i] & 255) - (batched[i] & 255)) <= 1,
                    scene + ": Pixel " + (i / 4 % W) + "," + (H - 1 - i / 4 / W) + " weicht ab");
            if ((unbatched[i] & 255) > 120 && i % 4 != 3) {
                lit++;
            }
        }
        assertTrue(lit > 1000, scene + " ist leer");
    }

    @Test
    void engineDrawsFiveHundredMixedWidgetsWithAtMostEightDrawCalls(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), """
                label start:
                    return
                """);
        EngineConfig config = EngineConfig.builder().projectDir(dir).engineMode(EngineMode.STANDALONE_GAME)
                .headless(false).smokeTest(false).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(true))) {
            app.initialize();
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
            screens.showScreen(mixedScreen(checker("red", 230, 80, 60), checker("blue", 60, 120, 230)));
            for (int i = 0; i < 3; i++) {
                app.stepOnce(1.0 / 60);
            }
            try (GlDrawCallCounter counter = new GlDrawCallCounter()) {
                app.stepOnce(1.0 / 60);
                System.out.println("#1831 echte GL-Draw-Calls im Engine-Frame: " + counter.calls());
                assertTrue(counter.calls() >= 2 && counter.calls() <= 8, "Draw-Calls " + counter.calls());
            }
            RenderPipeline2D active = (RenderPipeline2D) app.getActivePipeline();
            byte[] shot = active.getOffscreenFramebuffer().readPixelsRgba();
            int bright = 0;
            for (int i = 0; i < shot.length; i += 4) {
                bright += (shot[i + 2] & 255) > 200 ? 1 : 0;
            }
            assertTrue(bright > 10_000, "Widgets sichtbar: " + bright);
        }
    }

    @Test
    void batchedPictureEqualsTheUnbatchedOne() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            try (FontManager fonts = new FontManager();
                    UiShaderEffectNode shader = new UiShaderEffectNode(
                            UiLayerPass.Effect.CHROMATIC_ABERRATION, () -> false);
                    UiOverdrawHeatmapPass heat = new UiOverdrawHeatmapPass()) {
                TextureManager textures = new TextureManager();
                Screen screen = mixedScreen(checker("red", 230, 80, 60), checker("blue", 60, 120, 230));
                screen.getRoot().addChild(effects(shader));
                screen.layout(W, H);
                ScreenManager screens = new ScreenManager();
                screens.showScreen(screen);
                // screen.render zeichnet Quad für Quad, ScreenManager.render gebündelt.
                Runnable single = () -> screen.render(pipeline, fonts, textures, 0.0);
                Runnable batched = () -> screens.render(pipeline, fonts, textures, 0.0);
                frame(pipeline, single);
                assertSameImage(frame(pipeline, single), frame(pipeline, batched), "Widgets");
                assertSameImage(frame(pipeline, () -> {
                    pipeline.beginUiOverdraw(heat);
                    single.run();
                    pipeline.endUiOverdraw();
                }), frame(pipeline, () -> {
                    pipeline.beginUiOverdraw(heat);
                    batched.run();
                    pipeline.endUiOverdraw();
                }), "Heatmap");

                SceneGraph graph = sceneNodes();
                byte[] together = frame(pipeline, () -> pipeline.renderSceneGraph(graph));
                // Ein eigener customRenderer erzwingt die Ausgabe vor und nach jedem Knoten.
                graph.getLayersSorted().forEach(layer -> layer.getSortedNodes()
                        .forEach(node -> node.setCustomRenderer((n, p) -> { })));
                assertSameImage(frame(pipeline, () -> pipeline.renderSceneGraph(graph)), together, "Szene");
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }
}
