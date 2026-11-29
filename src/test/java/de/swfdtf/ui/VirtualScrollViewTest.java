package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1825}: virtualisierte Liste über 100.000 unterschiedlich hohe Zeilen. */
class VirtualScrollViewTest {

    private static final int ROWS = 100_000;

    /** Zeilen-Widget, das sich seine gebundene Zeile merkt. */
    private static final class RowWidget extends Fixed {
        private int row = -1;
    }

    private static final class Adapter implements VirtualScrollView.RowAdapter {
        private final float[] heights;
        private int created;

        Adapter(long seed) {
            Random random = new Random(seed);
            heights = new float[ROWS];
            for (int i = 0; i < ROWS; i++) {
                heights[i] = 18 + random.nextInt(63);
            }
        }

        @Override
        public int rowCount() {
            return ROWS;
        }

        @Override
        public float rowHeight(int row) {
            return heights[row];
        }

        @Override
        public UiNode createRowWidget() {
            created++;
            return new RowWidget();
        }

        @Override
        public void bindRow(UiNode widget, int row) {
            ((RowWidget) widget).row = row;
        }
    }

    @Test
    void fenwickTreeMatchesNaivePrefixSums() {
        Random random = new Random(7);
        double[] values = new double[1000];
        for (int i = 0; i < values.length; i++) {
            values[i] = random.nextInt(50);
        }
        FenwickTree tree = new FenwickTree(values);
        for (int round = 0; round < 200; round++) {
            int idx = random.nextInt(values.length);
            values[idx] = random.nextInt(50);
            tree.set(idx, values[idx]);
            double sum = 0;
            int probe = random.nextInt(values.length + 1);
            for (int i = 0; i < probe; i++) {
                sum += values[i];
            }
            assertEquals(sum, tree.prefixSum(probe), 1e-9);
            double offset = random.nextDouble() * tree.total();
            int found = tree.indexOf(offset);
            assertTrue(tree.prefixSum(found) <= offset && offset < tree.prefixSum(found + 1) + 1e-9,
                    "indexOf(" + offset + ") = " + found);
        }
    }

    @Test
    void scrollingThroughHundredThousandRowsStaysWithinFrameAndLayoutBudget() {
        Adapter adapter = new Adapter(1825);
        VirtualScrollView view = new VirtualScrollView(adapter);
        Rect2f viewport = new Rect2f(0, 0, 800, 600);
        view.layout(viewport);
        double total = view.getContentHeight();
        assertEquals(sum(adapter.heights), total, 1e-6);

        // Aufwärmen (JIT), dann ein vollständiger Durchlauf von oben nach unten mit festem Schritt pro Frame.
        for (int i = 0; i < 2000; i++) {
            view.scrollBy(997);
            view.layout(viewport);
            if (view.getScrollY() >= view.getMaxScrollY()) {
                view.setScrollY(0);
            }
        }
        view.setScrollY(0);
        int poolAfterWarmup = view.getPoolSize();
        double step = 1800.0;
        int frames = (int) Math.ceil(view.getMaxScrollY() / step) + 1;
        long[] layoutNanos = new long[frames];
        long frameStart = System.nanoTime();
        for (int f = 0; f < frames; f++) {
            long t0 = System.nanoTime();
            view.layout(viewport);
            view.update(1.0 / 120.0);
            layoutNanos[f] = System.nanoTime() - t0;
            verifyWindow(view, viewport);
            view.scrollBy(step);
        }
        double meanFrameMs = (System.nanoTime() - frameStart) / 1.0e6 / frames;
        assertEquals(view.getMaxScrollY(), view.getScrollY(), 1e-6, "Ende der Liste erreicht");
        assertEquals(ROWS - 1, view.getLastVisibleRow());
        Arrays.sort(layoutNanos);
        double p99 = layoutNanos[(int) (frames * 0.99)] / 1.0e6;
        double median = layoutNanos[frames / 2] / 1.0e6;
        System.out.printf("VirtualScrollView: %d Frames, Layout Median %.4f ms, p99 %.4f ms, Frame %.4f ms%n",
                frames, median, p99, meanFrameMs);
        assertTrue(p99 < 0.5, "UI-Layout-Budget überschritten: p99 = " + p99 + " ms");
        assertTrue(meanFrameMs < 1000.0 / 120.0, "< 120 FPS: " + meanFrameMs + " ms pro Frame");
        assertEquals(poolAfterWarmup, view.getPoolSize(), "Widget-Pool bleibt fest");
        assertEquals(poolAfterWarmup, adapter.created);
        assertTrue(view.getPoolSize() <= 600 / 18 + 2, "Pool deckt nur das Fenster ab: " + view.getPoolSize());
    }

    @Test
    void smallScrollsRebindOnlyNewlyVisibleRowsAndHeightChangesAreLogarithmic() {
        Adapter adapter = new Adapter(42);
        VirtualScrollView view = new VirtualScrollView(adapter);
        Rect2f viewport = new Rect2f(0, 0, 400, 300);
        view.scrollToRow(50_000);
        view.layout(viewport);
        long binds = view.getBindCount();
        int first = view.getFirstVisibleRow();
        view.scrollBy(adapter.heights[first]);
        view.layout(viewport);
        assertEquals(first + 1, view.getFirstVisibleRow());
        assertTrue(view.getBindCount() - binds <= 2, "nur neu sichtbare Zeilen werden gebunden");

        double before = view.getContentHeight();
        view.setRowHeight(10, adapter.heights[10] + 100);
        assertEquals(before + 100, view.getContentHeight(), 1e-6);
        assertEquals(sum(Arrays.copyOf(adapter.heights, 11)) + 100, view.rowTop(11), 1e-6);
        assertTrue(view.dispatchMouseScroll(10, 10, -1.0));
    }

    private static void verifyWindow(VirtualScrollView view, Rect2f viewport) {
        int first = view.getFirstVisibleRow();
        int last = view.getLastVisibleRow();
        double top = view.rowTop(first);
        assertTrue(top <= view.getScrollY() + 1e-6 && view.rowTop(first + 1) > view.getScrollY() - 1e-6);
        assertTrue(last == ROWS - 1 || view.rowTop(last + 1) >= view.getScrollY() + viewport.height() - 1e-3);
        for (int row = first; row <= last; row += Math.max(1, (last - first) / 3)) {
            UiNode widget = view.widgetForRow(row);
            assertNotNull(widget, "Zeile " + row + " ohne Widget");
            assertEquals(row, ((RowWidget) widget).row);
            assertEquals((float) (view.rowTop(row) - view.getScrollY()), widget.getBounds().y(), 0.01f);
        }
    }

    private static double sum(float[] values) {
        double s = 0;
        for (float v : values) {
            s += v;
        }
        return s;
    }
}
