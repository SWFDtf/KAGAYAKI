package de.swfdtf.ui;

import de.swfdtf.core.GamepadNavigationRouter.NavigationDirection;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1862}, {@code #1863} und {@code #1864}. */
class TreeCarouselReorderTest {

    private static VirtualTreeView tree() {
        List<VirtualTreeView.TreeNode> roots = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            VirtualTreeView.TreeNode node = new VirtualTreeView.TreeNode("r" + i);
            node.add(new VirtualTreeView.TreeNode("k"));
            roots.add(node);
        }
        VirtualTreeView.TreeNode big = new VirtualTreeView.TreeNode("big");
        for (int i = 0; i < 10_000; i++) {
            big.add(new VirtualTreeView.TreeNode("c" + i));
        }
        roots.add(50, big);
        VirtualTreeView view = VirtualTreeView.of(roots);
        view.layout(new Rect2f(0, 0, 300, 280));
        return view;
    }

    @Test
    void expandingTenThousandChildrenIsFastAndKeepsTheScrollPosition() {
        VirtualTreeView view = tree();
        view.setScrollY(45 * 28 + 5);
        view.layout(view.getBounds());
        double before = view.getScrollY();
        String anchor = view.nodeAt(view.getFirstVisibleRow()).label();
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 30; i++) {
            long start = System.nanoTime();
            view.toggle(50);
            best = Math.min(best, System.nanoTime() - start);
            assertEquals(10_101, view.visibleRowCount());
            assertEquals(before, view.getScrollY(), 0.0);
            assertEquals(anchor, view.nodeAt(view.getFirstVisibleRow()).label());
            assertTrue(view.getPoolSize() <= 12, "O(sichtbar): " + view.getPoolSize());
            view.toggle(50);
        }
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        System.out.println("#1862 Aufklappen 10.000: " + best / 1e6 + " ms (Load " + load + ")");
        if (cores >= 8 && load < cores * 0.75) {
            assertTrue(best < 2_000_000L, "Aufklappen " + best / 1e6 + " ms");
        }
    }

    @Test
    void expandingAboveTheViewportKeepsTheSameRowsInPlace() {
        VirtualTreeView view = tree();
        view.setScrollY(80 * 28);
        view.layout(view.getBounds());
        String anchor = view.nodeAt(view.getFirstVisibleRow()).label();
        view.toggle(50);
        assertEquals(anchor, view.nodeAt(view.getFirstVisibleRow()).label());
        view.toggle(50);
        assertEquals(anchor, view.nodeAt(view.getFirstVisibleRow()).label());
        assertEquals(80 * 28, view.getScrollY(), 1e-9);
        view.setFocused(true);
        view.setScrollY(0);
        view.layout(view.getBounds());
        view.dispatchMouseDown(10, 10, 0);
        assertEquals(102, view.visibleRowCount());
        view.dispatchKeyPressed(GLFW.GLFW_KEY_LEFT, 0);
        assertEquals(101, view.visibleRowCount());
    }

    private static SnapCarouselWidget carousel() {
        SnapCarouselWidget c = new SnapCarouselWidget(20, 200, 20, i -> new Frame());
        c.layout(new Rect2f(0, 0, 600, 300));
        return c;
    }

    private static double run(SnapCarouselWidget c) {
        double peak = c.position();
        for (int i = 0; i < 300; i++) {
            c.update(1.0 / 60.0);
            peak = Math.max(peak, c.position());
        }
        return peak;
    }

    @Test
    void fastSwipeSnapsCentredOnTheNextCardWithSpringOvershoot() {
        SnapCarouselWidget c = carousel();
        c.beginDrag(500, 0.0);
        c.dragTo(470, 0.016);
        c.dragTo(420, 0.032);
        assertEquals(80.0, c.position(), 1e-6, "1:1 am Zeiger");
        c.endDrag(0.033);
        double peak = run(c);
        assertTrue(peak > 221.0, "Überschwinger " + peak);
        assertTrue(c.isSettled());
        assertEquals(220.0, c.position(), 0.0);
        assertEquals(1, c.currentPage());
        assertEquals(300.0f, c.card(1).getBounds().centerX(), 1e-3f);
        assertTrue(c.liveCards() <= 7, "virtualisiert: " + c.liveCards());
    }

    @Test
    void motionCanBeInterruptedAndReducedAndLoops() {
        SnapCarouselWidget c = carousel();
        c.showPage(1);
        c.update(0.05);
        double shown = c.position();
        c.beginDrag(100, 1.0);
        c.update(0.5);
        assertEquals(shown, c.position(), 0.0, "Greifen friert den sichtbaren Wert ein");
        c.endDrag(2.0);
        run(c);
        assertEquals(0.0, c.position() % 220.0, 0.0);

        SnapCarouselWidget calm = carousel().setReducedMotion(true);
        calm.showPage(3);
        assertEquals(660.0, calm.position(), 0.0);

        SnapCarouselWidget ring = carousel().setLoop(true);
        ring.showPage(-1);
        run(ring);
        assertEquals(19, ring.currentPage());
        assertEquals(300.0f, ring.card(19).getBounds().centerX(), 1e-3f);
    }

    private static final class CountingStore extends SimpleStateStore {
        private int writes;

        @Override
        public void set(String key, Object value) {
            writes++;
            super.set(key, value);
        }
    }

    private static CountingStore store(int size) {
        CountingStore store = new CountingStore();
        List<String> items = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            items.add("i" + i);
        }
        store.set("party", items);
        store.writes = 0;
        return store;
    }

    private static ReorderableVirtualList list(CountingStore store) {
        ReorderableVirtualList list = ReorderableVirtualList.bind(store, "party", String::valueOf);
        list.layout(new Rect2f(0, 0, 300, 400));
        return list;
    }

    @Test
    void dropWritesTheStoreListOnceAtTheExactGap() {
        CountingStore store = store(5);
        ReorderableVirtualList list = list(store);
        list.dispatchMouseDown(10, 50, 0);
        list.dispatchMouseMove(10, 162);
        assertEquals(4, list.targetGap());
        assertEquals(0, store.writes, "erst beim Loslassen");
        list.dispatchMouseUp(10, 162, 0);
        assertEquals(List.of("i0", "i2", "i3", "i1", "i4"), store.get("party"));
        assertEquals(1, store.writes);
        list.dispatchMouseDown(10, 130, 0);
        list.dispatchMouseUp(10, 2, 0);
        assertEquals(List.of("i1", "i0", "i2", "i3", "i4"), store.get("party"));
        // Loslassen in der eigenen Lücke schreibt nichts.
        list.dispatchMouseDown(10, 50, 0);
        list.dispatchMouseUp(10, 70, 0);
        assertEquals(2, store.writes);
    }

    @Test
    void gamepadGrabModeMovesAndCancels() {
        CountingStore store = store(4);
        ReorderableVirtualList list = list(store);
        list.setFocused(true);
        assertTrue(list.navigate(NavigationDirection.DOWN));
        list.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        assertEquals(1, list.grabbedIndex());
        list.navigate(NavigationDirection.DOWN);
        list.navigate(NavigationDirection.DOWN);
        list.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        assertEquals(List.of("i0", "i2", "i3", "i1"), store.get("party"));
        list.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        list.navigate(NavigationDirection.UP);
        assertTrue(list.navigate(NavigationDirection.CANCEL));
        assertEquals(1, store.writes);
    }

    @Test
    void draggingAtTheEdgeScrollsAutomatically() {
        CountingStore store = store(100);
        ReorderableVirtualList list = list(store);
        list.dispatchMouseDown(10, 10, 0);
        list.dispatchMouseMove(10, 395);
        for (int i = 0; i < 60; i++) {
            list.update(1.0 / 60.0);
        }
        assertEquals(600.0, list.getScrollY(), 1.0);
        list.dispatchMouseUp(10, 395, 0);
        assertEquals("i0", ((List<?>) store.get("party")).get(24));
        assertEquals(1, store.writes);
    }
}
