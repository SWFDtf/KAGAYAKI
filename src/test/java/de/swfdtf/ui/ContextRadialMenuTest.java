package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kontext-Radialmenü per Rechtsklick-Geste und Pinning-Layout {@code #1370}. */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class ContextRadialMenuTest {

    private static final float AX = 400.0f;
    private static final float AY = 300.0f;

    private static ContextRadialMenu menu(List<Integer> fired) {
        List<RadialMenuWidget.Item> items = new ArrayList<>();
        for (int i = 0; i < ContextRadialMenu.SECTOR_COUNT; i++) {
            int index = i;
            items.add(new RadialMenuWidget.Item("a" + i, () -> fired.add(index), List.of()));
        }
        return new ContextRadialMenu(items, new Rect2f(0.0f, 0.0f, 800.0f, 600.0f));
    }

    @Test
    void rightPressOpensEightSectorMenuAtPointer() {
        List<Integer> fired = new ArrayList<>();
        ContextRadialMenu menu = menu(fired);
        assertFalse(menu.isOpen());
        assertTrue(menu.dispatchMouseDown(AX, AY, GLFW.GLFW_MOUSE_BUTTON_RIGHT));
        assertTrue(menu.isOpen());
        assertEquals(8, menu.getCurrentItems().size());
        assertEquals(-1, menu.getSelectedIndex());
        assertTrue(fired.isEmpty());
    }

    @Test
    void movementAndReleaseFiresEachOfTheEightDirections() {
        for (int sector = 0; sector < ContextRadialMenu.SECTOR_COUNT; sector++) {
            List<Integer> fired = new ArrayList<>();
            ContextRadialMenu menu = menu(fired);
            menu.dispatchMouseDown(AX, AY, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            double rad = Math.toRadians(sector * 45.0);
            menu.dispatchMouseMove(AX + (float) (Math.sin(rad) * 90.0), AY - (float) (Math.cos(rad) * 90.0));
            assertEquals(sector, menu.getSelectedIndex(), "Richtung " + sector * 45);
            assertTrue(menu.dispatchMouseUp(AX, AY + 300.0f, GLFW.GLFW_MOUSE_BUTTON_RIGHT));
            assertEquals(List.of(sector), fired);
            assertFalse(menu.isOpen());
        }
    }

    @Test
    void releaseWithoutSelectionClosesWithoutFiring() {
        List<Integer> fired = new ArrayList<>();
        ContextRadialMenu menu = menu(fired);
        menu.dispatchMouseDown(AX, AY, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        menu.dispatchMouseUp(AX, AY, GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        assertFalse(menu.isOpen());
        assertTrue(fired.isEmpty());
    }

    @Test
    void menuNeedsExactlyEightSectors() {
        List<RadialMenuWidget.Item> seven = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            seven.add(new RadialMenuWidget.Item("x" + i, null, List.of()));
        }
        Rect2f canvas = new Rect2f(0.0f, 0.0f, 800.0f, 600.0f);
        assertThrows(IllegalArgumentException.class, () -> new ContextRadialMenu(seven, canvas));
    }

    @Test
    void pinningAcceptsOnlyKnownActionsAndKeepsEightRadialSectors() {
        RadialPinLayout layout = new RadialPinLayout(Set.of("export", "lint"));
        layout.pinToolbar(0, "export");
        layout.pinToolbar(0, "lint");
        assertEquals("lint", layout.toolbarAction(0).orElseThrow());
        layout.unpinToolbar(0);
        assertTrue(layout.toolbarAction(0).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> layout.pinToolbar(1, "unbekannt"));

        layout.defineRadialProfile("scene");
        layout.pinRadial("scene", 7, "export");
        List<String> sectors = layout.radialActions("scene");
        assertEquals(ContextRadialMenu.SECTOR_COUNT, sectors.size());
        assertEquals("export", sectors.get(7));
        assertNull(sectors.get(0));
        assertThrows(IllegalArgumentException.class, () -> layout.pinRadial("scene", 8, "lint"));
        assertThrows(IllegalArgumentException.class, () -> layout.pinRadial("script", 0, "lint"));
    }
}
