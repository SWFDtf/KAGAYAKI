package de.swfdtf.gpu;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.LottieUiNode;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1936}: Wiedergabe von Formen und Keyframes, zehn Icons zugleich; die Framezeit ist nicht belegt. */
class Ch05A8LottieGpuTest {

    /** 100×100, 60 Bilder: rotes Quadrat wandert von links nach rechts, grüner Ring ruht oben darauf. */
    private static final String JSON = """
            {"w":100,"h":100,"fr":30,"ip":0,"op":60,"layers":[
              {"ty":4,"ks":{},"shapes":[{"ty":"gr","it":[
                {"ty":"el","p":{"k":[50,25]},"s":{"k":[30,30]}},
                {"ty":"st","c":{"k":[0,1,0,1]},"o":{"k":100},"w":{"k":6}},
                {"ty":"tr"}]}]},
              {"ty":4,"ks":{"p":{"a":1,"k":[
                  {"t":0,"s":[20,70],"o":{"x":0,"y":0},"i":{"x":1,"y":1}},
                  {"t":30,"s":[80,70]}]}},
               "shapes":[{"ty":"rc","p":{"k":[0,0]},"s":{"k":[20,20]},"r":{"k":0}},
                         {"ty":"fl","c":{"k":[1,0,0,1]},"o":{"k":100}},
                         {"ty":"gf"}]},
              {"ty":2}]}
            """;

    @Test
    void shapesAndKeyframesArePlayed() {
        try (GlTestContext gl = GlTestContext.create(200, 100);
                LottieUiNode icon = new LottieUiNode(JSON)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(200, 100);
            icon.layout(new Rect2f(0, 0, 100, 100));
            byte[] first = frame(pipeline, icon);
            assertPixel(first, 20, 70, 255, 0);
            assertPixel(first, 80, 70, 0, 0);
            assertPixel(first, 50, 10, 0, 255);
            assertPixel(first, 50, 25, 0, 0);
            icon.update(0.5);
            assertEquals(15f, icon.frame(), 0.01f);
            assertPixel(frame(pipeline, icon), 50, 70, 255, 0);
            icon.update(0.6);
            assertPixel(frame(pipeline, icon), 80, 70, 255, 0);
            icon.update(0.9);
            assertEquals(0f, icon.frame(), 0.01f, "Schleife");
            assertEquals(Set.of("layer:2", "shape:gf"), icon.ignored());

            UiNode row = new UiNode() {
            };
            List<LottieUiNode> icons = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                LottieUiNode node = new LottieUiNode(JSON);
                icons.add(node);
                row.addChild(node);
            }
            row.layout(new Rect2f(0, 0, 200, 100));
            for (int i = 0; i < 10; i++) {
                icons.get(i).layout(new Rect2f(i % 5 * 40, i / 5 * 40, 40, 40));
            }
            byte[] ten = frame(pipeline, row);
            for (int i = 0; i < 10; i++) {
                assertPixel(ten, i % 5 * 40 + 8, i / 5 * 40 + 28, 255, 0);
            }
            icons.forEach(LottieUiNode::close);
            gl.assertNoGlError();
            pipeline.dispose();
        }
    }

    private static void assertPixel(byte[] image, int x, int y, int red, int green) {
        assertTrue(Math.abs((image[(y * 200 + x) * 4] & 255) - red) < 40
                && Math.abs((image[(y * 200 + x) * 4 + 1] & 255) - green) < 40, "Pixel " + x + "," + y);
    }

    private static byte[] frame(RenderPipeline2D pipeline, UiNode node) {
        pipeline.setClearColor(0, 0, 0, 1);
        pipeline.beginFrame(200, 100);
        node.render(pipeline, null, null, 0.0);
        return pipeline.getOffscreenFramebuffer().readPixelsRgba();
    }
}
