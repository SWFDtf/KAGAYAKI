package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Matrix-Inventar {@code #1839}. */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class InventoryMatrixWidgetTest {

    private static InventoryMatrixWidget.Item item(String id, int w, int h, int count) {
        return new InventoryMatrixWidget.Item(id, id.startsWith("potion") ? "potion" : "gear", w, h, count, 20);
    }

    @Test
    void collisionCheckReadsAtMostItemAreaAndRejectsOverlapDeterministically() {
        InventoryMatrixWidget grid = new InventoryMatrixWidget(10, 6, 40.0f);
        assertTrue(grid.place(item("armor", 2, 3, 1), 2, 1) > 0);
        assertTrue(grid.place(item("sword", 1, 4, 1), 7, 2) > 0);
        for (int pass = 0; pass < 2; pass++) {
            for (int y = -1; y <= 6; y++) {
                for (int x = -1; x <= 10; x++) {
                    boolean expected = x >= 0 && y >= 0 && x + 2 <= 10 && y + 3 <= 6
                            && !overlaps(x, y, 2, 3, 2, 1, 2, 3) && !overlaps(x, y, 2, 3, 7, 2, 1, 4);
                    assertEquals(expected, grid.canPlace(2, 3, x, y), x + "," + y);
                    assertTrue(grid.getLastProbeCount() <= 6);
                }
            }
        }
        List<InventoryMatrixWidget.Placement> before = grid.getPlacements();
        assertEquals(0, grid.place(item("shield", 2, 2, 1), 3, 2));
        assertEquals(before, grid.getPlacements());
        assertFalse(grid.move(before.get(0).handle(), 6, 2));
        assertEquals(before, grid.getPlacements());
        assertTrue(grid.move(before.get(0).handle(), 3, 1), "Überlappung mit sich selbst ist erlaubt");

        InventoryMatrixWidget full = new InventoryMatrixWidget(10, 6, 40.0f);
        for (int i = 0; i < 59; i++) {
            assertTrue(full.place(item("gem" + i, 1, 1, 1), i % 10, i / 10) > 0);
        }
        assertTrue(full.canPlace(1, 1, 9, 5));
        assertEquals(1, full.getLastProbeCount(), "unabhängig von 59 abgelegten Items");
    }

    private static boolean overlaps(int ax, int ay, int aw, int ah, int bx, int by, int bw, int bh) {
        return ax < bx + bw && bx < ax + aw && ay < by + bh && by < ay + ah;
    }

    @Test
    void stacksSplitSortAndFilter() {
        InventoryMatrixWidget grid = new InventoryMatrixWidget(10, 6, 40.0f);
        int potion = grid.place(item("potion", 1, 1, 10), 9, 5);
        assertTrue(grid.split(potion, 4));
        assertEquals(6, grid.placementAt(9, 5).item().count());
        assertEquals(4, grid.placementAt(0, 0).item().count());
        assertEquals(0, grid.add(item("potion", 1, 1, 18)));
        assertEquals(28, grid.getPlacements().stream().mapToInt(p -> p.item().count()).sum());
        grid.place(item("armor", 2, 3, 1), 4, 2);
        assertTrue(grid.autoSort());
        assertEquals("armor", grid.placementAt(0, 0).item().id());
        List<InventoryMatrixWidget.Placement> sorted = grid.getPlacements();
        assertTrue(grid.autoSort());
        assertEquals(sorted, grid.getPlacements());
        grid.setCategoryFilter("potion");
        assertEquals(2, grid.getVisiblePlacements().size());
        grid.dispatchMouseDown(5.0f, 5.0f, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        assertEquals(0, grid.getHeldHandle());
    }

    @Test
    void realInputRoutingPicksUpDropsAndShiftTransfers() {
        InventoryMatrixWidget bag = new InventoryMatrixWidget(10, 6, 40.0f);
        InventoryMatrixWidget chest = new InventoryMatrixWidget(10, 6, 40.0f);
        bag.setTransferTarget(chest);
        bag.place(item("armor", 2, 3, 1), 0, 0);
        bag.place(item("potion", 1, 1, 5), 5, 0);
        Fixed root = new Fixed();
        root.addChildAt(bag, 100.0f, 100.0f, 400.0f, 240.0f);
        Screen screen = new Screen("inv", 10, true);
        screen.setRoot(root);
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        InputManager input = new InputManager();
        input.updateLetterboxViewport(1920, 1080);

        click(manager, input, 150.0, 150.0);
        assertTrue(bag.getHeldHandle() > 0);
        click(manager, input, 305.0, 105.0);
        assertTrue(bag.getHeldHandle() > 0, "Überlappung mit dem Trank wird abgelehnt");
        click(manager, input, 385.0, 185.0);
        assertEquals(0, bag.getHeldHandle());
        assertEquals("armor", bag.placementAt(6, 1).item().id(), "Griffpunkt (1,1) bleibt unter dem Zeiger");

        input.onKey(GLFW.GLFW_KEY_LEFT_SHIFT, 0, GLFW.GLFW_PRESS, GLFW.GLFW_MOD_SHIFT);
        click(manager, input, 305.0, 105.0);
        input.onKey(GLFW.GLFW_KEY_LEFT_SHIFT, 0, GLFW.GLFW_RELEASE, 0);
        assertEquals(null, bag.placementAt(5, 0));
        assertEquals(5, chest.placementAt(0, 0).item().count());
    }

    private static void click(ScreenManager manager, InputManager input, double x, double y) {
        input.onCursorPos(x, y);
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
        manager.update(0.016, input);
        input.endFrame();
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
        manager.update(0.016, input);
        input.endFrame();
    }

    @Test
    void layoutRectangleMatchesGridSize() {
        InventoryMatrixWidget grid = new InventoryMatrixWidget(10, 6, 40.0f);
        grid.layout(new Rect2f(0.0f, 0.0f, 400.0f, 240.0f));
        assertEquals(400.0f, grid.measure(1000.0f, 1000.0f).x());
        assertEquals(240.0f, grid.measure(1000.0f, 1000.0f).y());
    }
}
