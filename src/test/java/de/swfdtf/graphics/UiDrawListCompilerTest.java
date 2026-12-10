package de.swfdtf.graphics;

import de.swfdtf.graphics.UiDrawListCompiler.Batch;
import de.swfdtf.graphics.UiDrawListCompiler.DrawBackend;
import de.swfdtf.graphics.UiDrawListCompiler.DrawList;
import de.swfdtf.graphics.UiDrawListCompiler.Item;
import de.swfdtf.graphics.UiDrawListCompiler.Kind;
import de.swfdtf.graphics.UiDrawListCompiler.Scissor;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1831}: Ein Screen mit {@code 500} gemischten Widgets benötigt höchstens {@code 8} GPU-Draw-Calls pro
 * Frame.
 */
class UiDrawListCompilerTest {

    private static final int UI_ATLAS = 0;
    private static final int FONT_ATLAS = 1;
    private static final Scissor SCROLL = new Scissor(40, 60, 600, 400);

    /** Erzeugt ein Element, dessen {@code x} die laufende ID trägt (zur Rückverfolgung im Puffer). */
    private static Item item(Kind kind, int z, Scissor s, int atlas, int id) {
        return Item.rect(kind, z, s, atlas, id, 0, 4, 4, 1f, 1f, 1f, 1f);
    }

    /** Typischer Screen: Hintergrund, scrollender Inhalt, Overlay – insgesamt 500 gemischte Widgets. */
    private static List<Item> screen() {
        List<Item> items = new ArrayList<>();
        int id = 0;
        for (int i = 0; i < 100; i++) {
            items.add(item(Kind.QUAD, 0, null, UI_ATLAS, id++));
        }
        for (int i = 0; i < 40; i++) {
            items.add(item(Kind.GLYPH, 0, null, FONT_ATLAS, id++));
        }
        for (int i = 0; i < 200; i++) {
            items.add(item(Kind.QUAD, 1, SCROLL, UI_ATLAS, id++));
        }
        for (int i = 0; i < 100; i++) {
            items.add(item(Kind.GLYPH, 1, SCROLL, FONT_ATLAS, id++));
        }
        for (int i = 0; i < 20; i++) {
            items.add(item(Kind.VECTOR, 1, SCROLL, UI_ATLAS, id++));
        }
        for (int i = 0; i < 30; i++) {
            items.add(item(Kind.QUAD, 2, null, UI_ATLAS, id++));
        }
        for (int i = 0; i < 10; i++) {
            items.add(item(Kind.GLYPH, 2, null, FONT_ATLAS, id++));
        }
        return items;
    }

    @Test
    void fiveHundredMixedWidgetsNeedAtMostEightDrawCallsRegardlessOfSubmissionOrder() {
        List<Item> items = screen();
        assertEquals(500, items.size());
        UiDrawListCompiler compiler = new UiDrawListCompiler();
        for (long seed = 0; seed < 20; seed++) {
            List<Item> shuffled = new ArrayList<>(items);
            Collections.shuffle(shuffled, new Random(seed));
            DrawList list = compiler.compile(shuffled);
            assertTrue(list.drawCalls() <= 8, "Draw-Calls " + list.drawCalls());
            assertEquals(6, list.drawCalls());
            assertEquals(500, list.commandCount());
        }
        long start = System.nanoTime();
        DrawList list = compiler.compile(items);
        System.out.printf("[#1831] 500 Widgets -> %d Draw-Calls, %d Indirect-Befehle, Compile %.3f ms%n",
                list.drawCalls(), list.commandCount(), (System.nanoTime() - start) / 1e6);
    }

    @Test
    void everyWidgetKeepsItsGeometryAndBatchesAreOrderedByLayerScissorAndAtlas() {
        UiDrawListCompiler compiler = new UiDrawListCompiler();
        List<Item> shuffled = new ArrayList<>(screen());
        Collections.shuffle(shuffled, new Random(7));
        DrawList list = compiler.compile(shuffled);
        boolean[] seen = new boolean[500];
        int lastZ = -1;
        int covered = 0;
        for (Batch batch : list.batches()) {
            assertEquals(covered, batch.firstCommand(), "Batches schließen lückenlos aneinander an");
            covered += batch.commandCount();
            assertTrue(batch.zFrom() >= lastZ, "Z-Layer wachsen monoton");
            lastZ = batch.zTo();
            for (int c = batch.firstCommand(); c < batch.firstCommand() + batch.commandCount(); c++) {
                int base = c * UiDrawListCompiler.COMMAND_INTS;
                assertEquals(6, list.commands()[base]);
                assertEquals(1, list.commands()[base + 1]);
                int baseVertex = list.commands()[base + 3];
                int firstIndex = list.commands()[base + 2];
                int id = (int) list.vertices()[baseVertex * UiDrawListCompiler.VERTEX_FLOATS];
                assertTrue(!seen[id], "Widget " + id + " genau einmal");
                seen[id] = true;
                assertEquals(0, list.indices()[firstIndex]);
                assertEquals(2, list.indices()[firstIndex + 2]);
                Item original = screen().get(id);
                assertTrue(original.zLayer() >= batch.zFrom() && original.zLayer() <= batch.zTo());
                assertEquals(original.atlasId(), batch.atlasId());
                assertEquals(original.scissor(), batch.scissor());
            }
        }
        assertEquals(500, covered);
        for (boolean s : seen) {
            assertTrue(s);
        }
    }

    @Test
    void adjacentGroupsWithIdenticalStateMergeAcrossLayersAndBackendReceivesOneCallPerBatch() {
        List<Item> items = List.of(
                item(Kind.QUAD, 0, null, UI_ATLAS, 0), item(Kind.QUAD, 1, null, UI_ATLAS, 1),
                item(Kind.GLYPH, 2, null, FONT_ATLAS, 2), item(Kind.QUAD, 3, null, UI_ATLAS, 3));
        UiDrawListCompiler compiler = new UiDrawListCompiler();
        DrawList list = compiler.compile(items);
        assertEquals(3, list.drawCalls(), "Layer 0 und 1 teilen den Zustand und werden verschmolzen");
        assertEquals(2, list.batches().get(0).commandCount());
        assertEquals(0, list.batches().get(0).zFrom());
        assertEquals(1, list.batches().get(0).zTo());

        List<String> calls = new ArrayList<>();
        compiler.submit(list, new DrawBackend() {
            @Override
            public void setScissor(Scissor scissor) {
                calls.add("scissor");
            }

            @Override
            public void bindAtlas(int atlasId) {
                calls.add("atlas" + atlasId);
            }

            @Override
            public void multiDrawElementsIndirect(int firstCommand, int commandCount) {
                calls.add("draw" + firstCommand + "x" + commandCount);
            }
        });
        assertEquals(List.of("scissor", "atlas0", "draw0x2", "scissor", "atlas1", "draw2x1", "scissor", "atlas0",
                "draw3x1"), calls);
    }

    @Test
    void emptyScreensAndInvalidGeometry() {
        UiDrawListCompiler compiler = new UiDrawListCompiler();
        assertEquals(0, compiler.compile(List.of()).drawCalls());
        assertThrows(IllegalArgumentException.class,
                () -> new Item(Kind.QUAD, 0, null, 0, new float[7], new int[]{0}));
        assertThrows(IllegalArgumentException.class,
                () -> new Item(Kind.QUAD, 0, null, 0, new float[8], new int[]{1}));
    }
}
