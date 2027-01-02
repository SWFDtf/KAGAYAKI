package de.swfdtf.graphics;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4659}: {@link ResourceLifetimeView} zeigt für einen Testgraph alle Aliasing-Paare,
 * Aliasing-Gruppen und deren Byte-Einsparung korrekt an und exportiert ein Gantt-Diagramm.
 */
class ResourceLifetimeViewTest {

    @Test
    void detectsAllAliasingPairsAndExactByteSavingsForTestGraph() {
        FrameGraph3D graph = new FrameGraph3D();
        int width = 512;
        int height = 256;
        // Drei 512x256 RGBA8-Targets (je 524 288 B), sequentiell genutzt -> fallen auf eine physische Textur.
        FrameGraph2D.ResourceHandle stageA = graph.createColorTarget(
                "stage_a", width, height, GpuTextureFormat.RGBA8);
        FrameGraph2D.ResourceHandle stageB = graph.createColorTarget(
                "stage_b", width, height, GpuTextureFormat.RGBA8);
        FrameGraph2D.ResourceHandle stageC = graph.createColorTarget(
                "stage_c", width, height, GpuTextureFormat.RGBA8);
        // Zwei 256x256 DEPTH32F-Targets (je 262 144 B), disjunkt genutzt -> zweites Aliasing-Paar.
        FrameGraph2D.ResourceHandle shadow0 = graph.createDepthTarget(
                "shadow_0", 256, 256, GpuTextureFormat.DEPTH32F);
        FrameGraph2D.ResourceHandle shadow1 = graph.createDepthTarget(
                "shadow_1", 256, 256, GpuTextureFormat.DEPTH32F);
        FrameGraph2D.ResourceHandle backbuffer = graph.importTarget(
                "backbuffer", width, height, GpuTextureFormat.RGBA8);

        graph.addPass("shadow_pass_0", FrameGraph3D.PassKind.SHADOW, ctx -> {})
                .writes(shadow0);
        graph.addPass("pass_a", FrameGraph3D.PassKind.FORWARD_PLUS, ctx -> {})
                .reads(shadow0)
                .writes(stageA);
        graph.addPass("shadow_pass_1", FrameGraph3D.PassKind.SHADOW, ctx -> {})
                .reads(stageA)
                .writes(shadow1);
        graph.addPass("pass_b", FrameGraph3D.PassKind.LIGHTING, ctx -> {})
                .reads(stageA)
                .reads(shadow1)
                .writes(stageB);
        graph.addPass("pass_c", FrameGraph3D.PassKind.POST_FX, ctx -> {})
                .reads(stageB)
                .writes(stageC);
        graph.addPass("present", FrameGraph3D.PassKind.PRESENT, ctx -> {})
                .reads(stageC)
                .writes(backbuffer)
                .sideEffect();

        FrameGraph3D.Compiled compiled = graph.compile(EnumSet.allOf(GpuTextureFormat.class));
        ResourceLifetimeView view = ResourceLifetimeView.from(compiled);

        long colorBytes = (long) width * height * GpuTextureFormat.RGBA8.bytesPerPixel();
        long depthBytes = 256L * 256L * GpuTextureFormat.DEPTH32F.bytesPerPixel();

        assertEquals(compiled.vramBytesWithoutAliasing(), view.totalBytesWithoutAliasing());
        assertEquals(compiled.vramBytesWithAliasing(), view.totalBytesWithAliasing());
        assertEquals(compiled.vramBytesWithoutAliasing() - compiled.vramBytesWithAliasing(), view.totalSavedBytes());
        assertEquals(colorBytes + depthBytes, view.totalSavedBytes(),
                "stage_a/stage_c teilen eine Color-Textur und shadow_0/shadow_1 teilen eine Depth-Textur");

        // Alle Aliasing-Paare prüfen.
        Set<String> observedPairs = new HashSet<>();
        for (ResourceLifetimeView.AliasingPair pair : view.aliasingPairs()) {
            observedPairs.add(pair.firstResource() + "|" + pair.secondResource());
            int physA = compiled.physicalHandle(handleByName(pair.firstResource(), stageA, stageB, stageC, shadow0,
                    shadow1));
            int physB = compiled.physicalHandle(handleByName(pair.secondResource(), stageA, stageB, stageC, shadow0,
                    shadow1));
            assertEquals(physA, physB);
            assertEquals(physA, pair.physicalIndex());
            if (pair.firstResource().startsWith("shadow")) {
                assertEquals(depthBytes, pair.savedBytes());
            } else {
                assertEquals(colorBytes, pair.savedBytes());
            }
        }
        assertTrue(observedPairs.contains("stage_a|stage_c"), "stage_a und stage_c müssen aliasiert sein");
        assertTrue(observedPairs.contains("shadow_0|shadow_1"), "shadow_0 und shadow_1 müssen aliasiert sein");
        assertEquals(2, observedPairs.size(), "genau zwei Aliasing-Paare erwartet");

        // Text- und JSON-Gantt-Export prüfen.
        String text = view.toGanttText();
        assertTrue(text.contains("stage_a <-> stage_c"));
        assertTrue(text.contains("shadow_0 <-> shadow_1"));
        assertTrue(text.contains("gespart=" + view.totalSavedBytes() + " B"));

        JsonObject json = JsonParser.parseString(view.toGanttJson()).getAsJsonObject();
        assertEquals(view.totalSavedBytes(), json.get("totalSavedBytes").getAsLong());
        JsonArray jsonPairs = json.getAsJsonArray("aliasingPairs");
        assertEquals(view.aliasingPairs().size(), jsonPairs.size());
    }

    private static FrameGraph2D.ResourceHandle handleByName(
            String name,
            FrameGraph2D.ResourceHandle... candidates
    ) {
        for (FrameGraph2D.ResourceHandle h : candidates) {
            if (h.name().equals(name)) {
                return h;
            }
        }
        throw new IllegalArgumentException("Unbekanntes Handle: " + name);
    }
}
