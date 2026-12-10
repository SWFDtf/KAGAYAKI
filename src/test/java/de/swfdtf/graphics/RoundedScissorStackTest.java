package de.swfdtf.graphics;

import de.swfdtf.graphics.RoundedScissorStack.Clip;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1832}: Sechsfach verschachtelte Scroll-Viewports mit Rundungen clippen Kind-Widgets pixelgenau ohne
 * Ausbluten (die GPU-Variante prüft {@code RoundedScissorStackGpuTest}).
 */
class RoundedScissorStackTest {

    /** Sechs Viewports, je 10 px eingerückt, Radius von 60 auf 40 fallend (keiner ist von einem inneren verdeckt). */
    static RoundedScissorStack sixNested() {
        RoundedScissorStack stack = new RoundedScissorStack();
        int inset = 4;
        float radius = 60f;
        for (int i = 0; i < 6; i++) {
            stack.push(new Clip(inset, inset, 248 - 2 * (inset - 4), 248 - 2 * (inset - 4), radius));
            inset += 10;
            radius -= 4f;
        }
        return stack;
    }

    /** Unabhängige Referenz über explizite Eckkreise statt Signed-Distance. */
    static boolean referenceInside(Clip c, int px, int py) {
        double x = px + 0.5;
        double y = py + 0.5;
        if (x < c.x() || x > c.x() + c.w() || y < c.y() || y > c.y() + c.h()) {
            return false;
        }
        double r = c.effectiveRadius();
        double cx = x < c.x() + r ? c.x() + r : x > c.x() + c.w() - r ? c.x() + c.w() - r : x;
        double cy = y < c.y() + r ? c.y() + r : y > c.y() + c.h() - r ? c.y() + c.h() - r : y;
        return (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r;
    }

    @Test
    void sixNestedRoundedViewportsClipChildPixelsExactlyToTheIntersectionOfAllShapes() {
        RoundedScissorStack stack = sixNested();
        assertEquals(6, stack.depth());
        assertEquals(6, stack.shaderClips().size(), "keiner der sechs Einträge ist verdeckt");
        int[] sc = stack.scissor();
        assertArrayEquals(new int[]{54, 54, 148, 148}, sc);
        List<Clip> all = stack.shaderClips();
        int drawn = 0;
        int bleed = 0;
        for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
                boolean expected = true;
                for (Clip c : all) {
                    expected &= referenceInside(c, x, y);
                }
                assertEquals(expected, stack.containsPixel(x, y), "Pixel " + x + "," + y);
                if (stack.containsPixel(x, y)) {
                    drawn++;
                    boolean inScissor = x >= sc[0] && x < sc[0] + sc[2] && y >= sc[1] && y < sc[1] + sc[3];
                    assertTrue(inScissor, "gezeichnetes Pixel liegt im Scissor");
                    if (!referenceInside(all.get(all.size() - 1), x, y)) {
                        bleed++;
                    }
                }
            }
        }
        assertEquals(0, bleed, "kein Pixel außerhalb des innersten Viewports");
        // Die Rundungen der inneren Viewports (Radius 40) schneiden Ecken aus dem Scissor-Quadrat 148 x 148.
        int cornerCut = 148 * 148 - drawn;
        assertTrue(cornerCut > 4 * (int) (40 * 40 * (1 - Math.PI / 4)) - 20, "Eckenabschnitt " + cornerCut);
        assertTrue(!stack.containsPixel(54, 54) && stack.containsPixel(54 + 74, 54 + 74));
    }

    @Test
    void stackDepthIsUnlimitedAndPopRestoresTheParentClip() {
        RoundedScissorStack stack = new RoundedScissorStack();
        for (int i = 0; i < 300; i++) {
            stack.push(new Clip(i, i, 1000 - 2 * i, 1000 - 2 * i, 3f));
        }
        assertEquals(300, stack.depth());
        assertArrayEquals(new int[]{299, 299, 402, 402}, stack.scissor());
        // Nur die drei innersten Einträge sind nicht von einer inneren Maske (um >= Radius eingerückt) umschlossen.
        assertEquals(3, stack.shaderClips().size());
        for (int i = 0; i < 299; i++) {
            stack.pop();
        }
        assertEquals(1, stack.depth());
        assertArrayEquals(new int[]{0, 0, 1000, 1000}, stack.scissor());
        stack.pop();
        assertNull(stack.scissor());
        assertThrows(IllegalStateException.class, stack::pop);

        RoundedScissorStack deep = new RoundedScissorStack();
        for (int i = 0; i < 40; i++) {
            deep.push(new Clip(2 + i, 2 + i, 252 - 2 * i, 252 - 2 * i, 100f));
        }
        assertEquals(40, deep.shaderClips().size(), "40 echte Rundungen bleiben alle in den Shader-Daten");
        assertEquals(40 * RoundedScissorStack.FLOATS_PER_CLIP, deep.shaderData().length);
    }

    @Test
    void outerMasksEnclosingAnInnerOneAndUnroundedEntriesAreNotSentToTheShader() {
        RoundedScissorStack stack = new RoundedScissorStack();
        stack.push(new Clip(0, 0, 200, 200, 20f));
        stack.push(new Clip(30, 30, 100, 100, 0f));
        stack.push(new Clip(40, 40, 80, 80, 10f));
        // Beide innere Rechtecke liegen um 20 px eingerückt im äußeren: der äußere Eintrag ist überflüssig.
        assertEquals(1, stack.shaderClips().size());
        assertEquals(40, stack.shaderClips().get(0).x());
        float[] data = stack.shaderData();
        assertEquals(40f, data[0]);
        assertEquals(120f, data[2]);
        assertEquals(10f, data[4]);
        // Ergebnis bleibt identisch zur vollständigen Prüfung
        for (int y = 0; y < 200; y += 3) {
            for (int x = 0; x < 200; x += 3) {
                boolean full = true;
                for (Clip c : new Clip[]{new Clip(0, 0, 200, 200, 20f), new Clip(30, 30, 100, 100, 0f),
                    new Clip(40, 40, 80, 80, 10f)}) {
                    full &= referenceInside(c, x, y);
                }
                assertEquals(full, stack.containsPixel(x, y));
            }
        }
    }

    @Test
    void radiusIsLimitedToHalfTheShorterEdgeAndDisjointClipsYieldAnEmptyScissor() {
        Clip pill = new Clip(0, 0, 100, 20, 500f);
        assertEquals(10f, pill.effectiveRadius());
        assertTrue(pill.contains(50, 10) && !pill.contains(0.5, 0.5));
        RoundedScissorStack stack = new RoundedScissorStack();
        stack.push(new Clip(0, 0, 10, 10, 2f));
        stack.push(new Clip(50, 50, 10, 10, 2f));
        int[] sc = stack.scissor();
        assertEquals(0, sc[2]);
        assertEquals(0, sc[3]);
        assertThrows(IllegalArgumentException.class, () -> new Clip(0, 0, -1, 5, 0f));
        assertThrows(IllegalArgumentException.class, () -> new Clip(0, 0, 5, 5, -1f));
    }
}
