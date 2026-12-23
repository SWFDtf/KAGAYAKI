package de.swfdtf.ui;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Magnetisches Fensterraster {@code #1339}. */
class WindowSnapGridTest {

    private static final DockLayoutEngine.PixelRect AREA = new DockLayoutEngine.PixelRect(-1921, 25, 1921, 1055);

    private static DockLayoutEngine.PixelRect rect(int x, int y, int w, int h) {
        return new DockLayoutEngine.PixelRect(x, y, w, h);
    }

    @Test
    void snapsFlushAtEightPixelsButNotAtNine() {
        DockLayoutEngine.PixelRect left = rect(-1500, 100, 400, 500);
        for (int gap : new int[] {-8, -3, 1, 8}) {
            WindowSnapGrid.Snap snap = WindowSnapGrid.snap(rect(-1100 + gap, 104, 300, 500), List.of(left), AREA);
            assertEquals(rect(-1100, 100, 300, 500), snap.rect(), "Versatz " + gap);
            assertEquals(Set.of(WindowSnapGrid.Edge.LEFT), snap.hiddenBorders(), "nur ein Rahmen je Stoßkante");
        }
        assertEquals(-1091, WindowSnapGrid.snap(rect(-1091, 300, 300, 500), List.of(left), AREA).rect().x());
    }

    @Test
    void snapsToWorkAreaWithNonZeroOrigin() {
        assertEquals(rect(-1921, 25, 300, 300),
                WindowSnapGrid.snap(rect(-1915, 31, 300, 300), List.of(), AREA).rect());
    }

    @Test
    void tilingCoversOddWidthWithoutGap() {
        DockLayoutEngine.PixelRect left = WindowSnapGrid.tile(AREA, WindowSnapGrid.Edge.LEFT);
        DockLayoutEngine.PixelRect right = WindowSnapGrid.tile(AREA, WindowSnapGrid.Edge.RIGHT);
        assertEquals(left.x() + left.width(), right.x());
        assertEquals(AREA.x() + AREA.width(), right.x() + right.width());
    }
}
