package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static de.swfdtf.ui.SpatialFocusNavigator.Direction.DOWN;
import static de.swfdtf.ui.SpatialFocusNavigator.Direction.RIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1833}: Der Fokusgraph erreicht von jedem Start aus alle aktiven Widgets. */
class SpatialFocusNavigatorTest {

    private static TextButton button(String label) {
        TextButton b = new TextButton(label, () -> { });
        b.setPreferredSize(90.0f, 40.0f);
        return b;
    }

    /** Raster links, Radialmenü rechts, mit deaktivierten und unsichtbaren Widgets. */
    private static Fixed mixed(int columns, int rows, int radial) {
        Fixed root = new Fixed();
        Grid grid = new Grid(columns, rows);
        grid.setSpacing(8, 8);
        for (int i = 0; i < columns * rows; i++) {
            TextButton b = button("g" + i);
            b.setEnabled(i != 4);
            b.setVisible(i != 7);
            grid.addChild(b);
        }
        root.addChildAt(grid, 40, 100, columns * 100, rows * 50);
        for (int i = 0; i < radial; i++) {
            double angle = 2 * Math.PI * i / radial;
            root.addChildAt(button("r" + i), (float) (1300 + 320 * Math.sin(angle)),
                    (float) (500 - 320 * Math.cos(angle)), 90, 40);
        }
        root.addChildAt(button("center"), 1300, 500, 90, 40);
        root.layout(new Rect2f(0, 0, 1920, 1080));
        return root;
    }

    private static void assertAllReachable(List<UiNode> active) {
        SpatialFocusNavigator navigator = SpatialFocusNavigator.of(active);
        for (UiNode start : active) {
            Set<UiNode> seen = new HashSet<>();
            Deque<UiNode> queue = new ArrayDeque<>(List.of(start));
            seen.add(start);
            while (!queue.isEmpty()) {
                UiNode node = queue.poll();
                for (SpatialFocusNavigator.Direction d : SpatialFocusNavigator.Direction.values()) {
                    UiNode next = navigator.next(node, d);
                    if (seen.add(next)) {
                        queue.add(next);
                    }
                }
            }
            assertEquals(new HashSet<>(active), seen, "100 % ab " + start.getBounds());
        }
    }

    @Test
    void everyActiveWidgetIsReachableInMixedGridAndRadialLayouts() {
        for (int radial = 3; radial <= 12; radial++) {
            for (int columns = 2; columns <= 5; columns++) {
                Fixed root = mixed(columns, 3, radial);
                List<UiNode> active = SpatialFocusNavigator.activeWidgets(root);
                int expected = columns * 3 + radial + 1 - (columns * 3 > 4 ? 1 : 0) - (columns * 3 > 7 ? 1 : 0);
                assertEquals(expected, active.size());
                assertAllReachable(active);
                assertFalse(SpatialFocusNavigator.of(active).usesReadingOrderFallback(),
                        "rein räumlich erreichbar: " + columns + " Spalten, " + radial + " Radial");
            }
        }
    }

    @Test
    void everyWidgetIsReachableInRandomFreeLayouts() {
        Random random = new Random(1833);
        for (int run = 0; run < 400; run++) {
            Fixed root = new Fixed();
            int count = 2 + random.nextInt(25);
            for (int i = 0; i < count; i++) {
                root.addChildAt(button("f" + i), random.nextInt(1800), random.nextInt(1000),
                        20 + random.nextInt(200), 20 + random.nextInt(100));
            }
            root.layout(new Rect2f(0, 0, 1920, 1080));
            assertAllReachable(SpatialFocusNavigator.activeWidgets(root));
        }
    }

    @Test
    void gridNeighboursFollowTheArrowKeysThroughTheScreenManager() {
        Grid grid = new Grid(3, 3);
        List<TextButton> buttons = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            buttons.add(button("b" + i));
            grid.addChild(buttons.get(i));
        }
        SpatialFocusNavigator.of(List.of()).next(null, RIGHT);
        Screen screen = new Screen("grid");
        screen.setRoot(grid);
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        screen.layout(900, 600);
        assertFalse(SpatialFocusNavigator.of(new ArrayList<>(buttons)).usesReadingOrderFallback());
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_DOWN, 0);
        assertSame(buttons.get(0), manager.getFocusedNode());
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_DOWN, 0);
        assertSame(buttons.get(3), manager.getFocusedNode());
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_RIGHT, 0);
        assertSame(buttons.get(4), manager.getFocusedNode());
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_UP, 0);
        assertSame(buttons.get(1), manager.getFocusedNode());
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_LEFT, 0);
        assertSame(buttons.get(0), manager.getFocusedNode());
        manager.dispatchKeyPressed(GLFW.GLFW_KEY_UP, 0);
        assertSame(buttons.get(8), manager.getFocusedNode(), "Umlauf: nächste Spalte links, unten");
        SpatialFocusNavigator navigator = SpatialFocusNavigator.of(new ArrayList<>(buttons));
        assertSame(buttons.get(2), navigator.next(buttons.get(7), DOWN), "Abwärts-Umlauf in die nächste Spalte");
        assertTrue(navigator.singleDirectionReachesAll(buttons.get(0), DOWN));
    }

    /** {@code #2481}: frei platzierte Knöpfe, rechts gewinnt der nächste im Kegel, nicht die Einfügereihenfolge. */
    @Test
    void rightPicksTheNearestFreelyPlacedButton() {
        TextButton current = button("current");
        TextButton far = button("far");
        TextButton above = button("above");
        TextButton near = button("near");
        current.setBounds(new de.swfdtf.math.Rect2f(100, 300, 100, 40));
        far.setBounds(new de.swfdtf.math.Rect2f(700, 300, 100, 40));
        above.setBounds(new de.swfdtf.math.Rect2f(130, 20, 100, 40));
        near.setBounds(new de.swfdtf.math.Rect2f(320, 360, 100, 40));
        SpatialFocusNavigator navigator = SpatialFocusNavigator.of(List.of(current, far, above, near));
        assertSame(near, navigator.next(current, RIGHT));
    }
}
