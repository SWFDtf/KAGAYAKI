package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.InputManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.PersistentState;
import de.swfdtf.state.SimpleStateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1939}, {@code #1940}, {@code #1942} bis {@code #1945}, {@code #1948}, {@code #1951}, {@code #1952}. */
class Ch05A6WidgetsTest {

    private static AccessibilityBackend silentBackend() {
        return new AccessibilityBackend() {
            @Override
            public String platform() {
                return "test";
            }

            @Override
            public void nodeCreated(AccessibilityNode node) {
            }

            @Override
            public void nodeUpdated(AccessibilityNode before, AccessibilityNode after) {
            }

            @Override
            public void nodeRemoved(int id) {
            }

            @Override
            public void focusChanged(AccessibilityNode node) {
            }

            @Override
            public void announce(int sourceId, String text, PlatformAccessibilityBridge.Politeness politeness) {
            }
        };
    }

    private static Screen screen(String name, boolean modal, UiNode child, float w, float h) {
        Fixed root = new Fixed();
        root.addChildAt(child, 0.0f, 0.0f, w, h);
        Screen screen = new Screen(name, 5, modal);
        screen.setRoot(root);
        return screen;
    }

    @Test
    void damageOrKeyRestoresOnlyTheAffectedBarWithin120Milliseconds() {
        for (double dt : new double[] {1.0 / 60.0, 1.0 / 30.0}) {
            Fixed hp = new Fixed();
            Fixed map = new Fixed();
            Screen hud = screen("hud", false, hp, 100.0f, 20.0f);
            ScreenManager manager = new ScreenManager();
            manager.showScreen(hud);
            AdaptiveHudVisibilityController controller = new AdaptiveHudVisibilityController(0.25f, 2.0)
                    .register("hp", hp).register("map", map, GLFW.GLFW_KEY_M).attach(manager, hud);
            controller.setDialogueActive(true);
            manager.update(dt, null);
            assertEquals(0.25f, hp.getAlpha(), 1e-6f);
            controller.notifyDamage("hp");
            for (double t = 0.0; t + dt <= 0.12 + 1e-9; t += dt) {
                manager.update(dt, null);
            }
            assertEquals(1.0f, hp.getAlpha(), 1e-6f);
            assertEquals(0.25f, map.getAlpha(), 1e-6f);
            manager.dispatchKeyPressed(GLFW.GLFW_KEY_M, 0);
            for (double t = 0.0; t + dt <= 0.12 + 1e-9; t += dt) {
                manager.update(dt, null);
            }
            assertEquals(1.0f, map.getAlpha(), 1e-6f);
            for (int i = 0; i < 300; i++) {
                manager.update(dt, null);
            }
            assertEquals(0.25f, hp.getAlpha(), 1e-6f);
        }
    }

    @Test
    void everyCellOfAFiveByTwentyTableHasAFullHeaderPath() {
        String[] titles = {"Name", "Art", "Gewicht", "Wert", "Zustand"};
        List<DataTableWidget.Column> columns = new ArrayList<>();
        for (String title : titles) {
            columns.add(new DataTableWidget.Column(title, DataTableWidget.ColumnType.TEXT, 100.0f));
        }
        AtomicInteger rows = new AtomicInteger(20);
        DataTableWidget table = new DataTableWidget(new DataTableWidget.Model() {
            @Override
            public int rowCount() {
                return rows.get();
            }

            @Override
            public double number(int row, int column) {
                return 0.0;
            }

            @Override
            public String text(int row, int column) {
                return row + "/" + column;
            }
        }, columns);
        ScreenManager manager = new ScreenManager();
        Screen screen = screen("inv", false, table, 500.0f, 150.0f);
        List<String> spoken = new ArrayList<>();
        new AccessibleTableNavigator(table, "Inventar", spoken::add);
        manager.showScreen(screen);
        manager.cycleFocus(screen, false);
        for (int row = 0; row < 20; row++) {
            int key = row % 2 == 0 ? GLFW.GLFW_KEY_RIGHT : GLFW.GLFW_KEY_LEFT;
            for (int i = 0; i < 4; i++) {
                manager.dispatchKeyPressed(key, 0);
            }
            manager.dispatchKeyPressed(GLFW.GLFW_KEY_DOWN, 0);
        }
        for (int row = 0; row < 20; row++) {
            for (int column = 0; column < 5; column++) {
                String expected = "Inventar, Reihe " + (row + 1) + ", " + titles[column] + ": " + row + "/" + column;
                assertTrue(spoken.contains(expected) || row == 0 && column == 0, expected);
            }
        }
        PlatformAccessibilityBridge bridge =
                new PlatformAccessibilityBridge(manager, silentBackend());
        bridge.sync();
        List<String> names = bridge.tree().values().stream().map(AccessibilityNode::name)
                .filter(n -> n.startsWith("Inventar, Reihe ")).toList();
        assertEquals(100, names.stream().distinct().count());
        rows.set(25);
        table.notifyDataChanged();
        bridge.sync();
        assertEquals(125, bridge.tree().values().stream().filter(n -> n.name().startsWith("Inventar, Reihe "))
                .count());
    }

    @Test
    void splitScreenViewportsKeepTheirOwnFocusAndModals() {
        for (int players = 2; players <= 4; players++) {
            List<Rect2f> parts = SplitScreenHudLayout.partition(players, 1920.0f, 1080.0f);
            for (int i = 0; i < parts.size(); i++) {
                for (int j = i + 1; j < parts.size(); j++) {
                    Rect2f a = parts.get(i);
                    Rect2f b = parts.get(j);
                    assertTrue(a.right() <= b.x() || b.right() <= a.x() || a.bottom() <= b.y()
                            || b.bottom() <= a.y(), a + " " + b);
                }
            }
        }
        for (int players = 2; players <= 4; players++) {
            assertIndependentFocusAndModals(players);
        }
    }

    private static void assertIndependentFocusAndModals(int players) {
        SplitScreenHudLayout layout = new SplitScreenHudLayout(players, 1920.0f, 1080.0f);
        TextButton[] buttons = new TextButton[players];
        Screen[] huds = new Screen[players];
        for (int i = 0; i < players; i++) {
            buttons[i] = new TextButton("B" + i, null);
            huds[i] = screen("hud", false, buttons[i], 200.0f, 50.0f);
            layout.manager(i).showScreen(huds[i]);
        }
        int last = players - 1;
        assertEquals(layout.viewport(last).x(), buttons[last].getBounds().x(), 1e-3f);
        assertEquals(layout.viewport(last).y(), buttons[last].getBounds().y(), 1e-3f);
        layout.manager(0).cycleFocus(huds[0], false);
        assertEquals(buttons[0], layout.manager(0).getFocusedNode());
        assertEquals(null, layout.manager(1).getFocusedNode());
        layout.manager(1).showScreen(screen("dialog", true, new TextButton("OK", null), 100.0f, 50.0f));
        for (int i = 0; i < players; i++) {
            layout.update(i, 0.016, null);
        }
        assertTrue(layout.manager(1).isModalActive());
        assertFalse(layout.manager(0).isModalActive());
        assertEquals(buttons[0], layout.manager(0).getFocusedNode());
    }

    @Test
    void draggingASaveSlotOverAWeaponTargetShowsForbiddenFeedbackAndRejects() {
        AtomicBoolean dropped = new AtomicBoolean();
        DragItem slot = new DragItem("slot", "s1").setPayloadType("save/slot");
        DragItem weapon = new DragItem("weapon", "w").setPayloadType("item/weapon").setDropTarget(true)
                .setDraggable(false).setOnDrop((a, b) -> dropped.set(true));
        slot.layout(new Rect2f(0.0f, 0.0f, 50.0f, 50.0f));
        weapon.layout(new Rect2f(200.0f, 0.0f, 80.0f, 80.0f));
        DragGroup group = new DragGroup().addDragItem(weapon).addDragItem(slot)
                .setMimeRegistry(new DragPayloadMimeRegistry());
        group.layout(new Rect2f(0.0f, 0.0f, 400.0f, 200.0f));
        group.dispatchMouseDown(10.0f, 10.0f, 0);
        group.dispatchMouseMove(230.0f, 30.0f);
        assertEquals(DragItem.DropFeedback.FORBIDDEN, weapon.getDropFeedback());
        group.dispatchMouseUp(230.0f, 30.0f, 0);
        assertFalse(dropped.get());
        assertEquals(0.0f, slot.getBounds().x(), 1e-3f);
        assertEquals(DragItem.DropFeedback.NONE, weapon.getDropFeedback());
        slot.setPayloadType("item/weapon");
        group.dispatchMouseDown(10.0f, 10.0f, 0);
        group.dispatchMouseMove(230.0f, 30.0f);
        assertEquals(DragItem.DropFeedback.ALLOWED, weapon.getDropFeedback());
        group.dispatchMouseUp(230.0f, 30.0f, 0);
        assertTrue(dropped.get());
    }

    @Test
    void movingACardUpdatesBothColumnCountersAtomically() {
        KanbanBoardWidget board = new KanbanBoardWidget();
        board.addColumn("Offen", 0);
        board.addColumn("Aktiv", 2);
        for (int i = 0; i < 500; i++) {
            board.addCard(0, new KanbanBoardWidget.Card("c" + i, "Quest " + i));
        }
        board.layout(new Rect2f(0.0f, 0.0f, 400.0f, 300.0f));
        board.update(0.016);
        assertTrue(board.view(0).getPoolSize() < 30, "virtualisiert: " + board.view(0).getPoolSize());
        List<String> seen = new ArrayList<>();
        board.addMoveListener(() -> seen.add(board.headerText(0) + "|" + board.headerText(1)));
        board.dispatchMouseDown(20.0f, 50.0f, 0);
        board.dispatchMouseUp(300.0f, 100.0f, 0);
        assertEquals(List.of("Offen (499)|Aktiv (1/2)"), seen);
        assertTrue(board.move("c1", 1));
        assertFalse(board.move("c2", 1));
        assertEquals(498, board.count(0));
        assertEquals(2, board.count(1));
        assertEquals(2, seen.size());
    }

    @Test
    void reduceMotionReplacesMarqueeScrollingWithATooltip() {
        AtomicBoolean reduce = new AtomicBoolean();
        String title = "Ein wirklich sehr langer Questtitel, der in keine schmale Spalte passt";
        SmartFocusMarqueeLabel label = new SmartFocusMarqueeLabel(title, 24.0f, reduce::get);
        ScreenManager manager = new ScreenManager();
        Screen screen = screen("s", false, label, 200.0f, 40.0f);
        manager.showScreen(screen);
        label.update(3.0);
        assertTrue(label.displayText().endsWith("…"));
        assertEquals(0.0f, label.scrollOffset(), 0.0f);
        manager.cycleFocus(screen, false);
        label.update(3.0);
        assertTrue(label.scrollOffset() > 0.0f);
        assertEquals("", label.getTooltipText());
        reduce.set(true);
        InputManager input = new InputManager();
        for (int i = 0; i < 100; i++) {
            manager.update(0.05, input);
        }
        assertEquals(0.0f, label.scrollOffset(), 0.0f);
        assertEquals(title, label.getTooltipText());
        assertTrue(manager.getVisibleScreensSorted().size() > 1, "Tooltip-Overlay sichtbar");
    }

    @Test
    void diagonalMovementToTheSubmenuNeverClosesItEarly() {
        Random random = new Random(1948L);
        List<ContextMenuOverlay.MenuEntry> children = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            children.add(new ContextMenuOverlay.MenuEntry("Kind " + i, true, null));
        }
        List<ContextMenuOverlay.MenuEntry> entries = new ArrayList<>();
        entries.add(new ContextMenuOverlay.MenuEntry("Mehr", true, null, children));
        for (int i = 0; i < 5; i++) {
            entries.add(new ContextMenuOverlay.MenuEntry("Nachbar " + i, true, null));
        }
        for (int run = 0; run < 200; run++) {
            ContextMenuOverlay menu = new ContextMenuOverlay();
            ScreenManager manager = new ScreenManager();
            manager.showScreen(menu);
            menu.openAt(run % 2 == 0 ? 100.0f : 1700.0f, 100.0f, entries);
            Rect2f owner = menu.getEntryButtons().get(0).getBounds();
            float x = owner.x() + 20 + random.nextInt((int) owner.width() - 40);
            float y = owner.y() + 5 + random.nextInt((int) owner.height() - 10);
            menu.getRoot().dispatchMouseMove(x, y);
            Rect2f sub = menu.getSubmenuBounds();
            assertNotNull(sub);
            float tx = sub.x() > x ? sub.x() + 2 : sub.right() - 2;
            float ty = sub.y() + 2 + random.nextInt((int) sub.height() - 4);
            int steps = 3 + random.nextInt(200);
            for (int i = 1; i <= steps; i++) {
                menu.getRoot().dispatchMouseMove(Math.round(x + (tx - x) * i / steps),
                        Math.round(y + (ty - y) * i / steps));
                menu.update(0.016);
                assertEquals(0, menu.getSubmenuOwner(), "run " + run + " step " + i);
            }
        }
        ContextMenuOverlay menu = new ContextMenuOverlay();
        menu.openAt(100.0f, 100.0f, entries);
        Rect2f owner = menu.getEntryButtons().get(0).getBounds();
        Rect2f neighbour = menu.getEntryButtons().get(3).getBounds();
        menu.getRoot().dispatchMouseMove(owner.centerX(), owner.centerY());
        menu.getRoot().dispatchMouseMove(neighbour.x() + 10, neighbour.centerY());
        assertEquals(null, menu.getSubmenuBounds());
    }

    @Test
    void cursorRestingOnANeighbourInsideTheCorridorSwitchesAfterAWhile() {
        ContextMenuOverlay menu = new ContextMenuOverlay();
        ScreenManager manager = new ScreenManager();
        manager.showScreen(menu);
        menu.openAt(100.0f, 100.0f, List.of(
                new ContextMenuOverlay.MenuEntry("Mehr", true, null, List.of(
                        new ContextMenuOverlay.MenuEntry("Kind", true, null),
                        new ContextMenuOverlay.MenuEntry("Kind 2", true, null),
                        new ContextMenuOverlay.MenuEntry("Kind 3", true, null))),
                new ContextMenuOverlay.MenuEntry("Nachbar", true, null)));
        InputManager input = new InputManager();
        Rect2f owner = menu.getEntryButtons().get(0).getBounds();
        Rect2f neighbour = menu.getEntryButtons().get(1).getBounds();
        input.onCursorPos(owner.right() - 60, owner.centerY());
        manager.update(0.05, input);
        input.onCursorPos(owner.right() - 20, neighbour.y() + 2);
        manager.update(0.05, input);
        assertEquals(0, menu.getSubmenuOwner());
        for (int i = 0; i < 20; i++) {
            manager.update(0.05, input);
        }
        assertEquals(null, menu.getSubmenuBounds());
    }

    @Test
    void pseudoLocaleRunFindsClippedTextBoxes(@TempDir Path project) throws Exception {
        TextWidget small = new TextWidget("Einstellungen speichern");
        TextWidget roomy = new TextWidget("Einstellungen speichern");
        small.setId("small");
        float fits = UiRenderSupport.measureText(small.getText(), small.getFontSize(), 1.0f, Float.MAX_VALUE).x();
        Fixed root = new Fixed();
        root.addChildAt(small, 0.0f, 0.0f, fits + 4.0f, small.getFontSize() * 1.6f);
        root.addChildAt(roomy, 0.0f, 100.0f, 1600.0f, 200.0f);
        Screen screen = new Screen("t", 1, false);
        screen.setRoot(root);
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        assertEquals(List.of("small"),
                PseudoLocaleStressMode.run(manager).stream().map(PseudoLocaleStressMode.Clip::nodeId).toList());

        Files.writeString(project.resolve("main.vjava"), "label start:\n    return\n");
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
        ScreenManager menus = new ScreenManager();
        MainMenuScreen menu = new MainMenuScreen(new ScriptSession(ProjectScanner.scan(project), api), menus);
        menus.showScreen(menu);
        PseudoLocaleStressMode.run(menus);
        assertTrue(menu.getStartButton().getText().startsWith("[["), menu.getStartButton().getText());
    }

    @Test
    void pseudoLocaleRunFindsClipsWithoutTranslations() {
        TextButton narrow = new TextButton("Speichern", null);
        TextButton wide = new TextButton("Laden", null);
        narrow.setId("narrow");
        narrow.setFontSize(24.0f);
        wide.setFontSize(24.0f);
        float fits = UiRenderSupport.measureText("Speichern", 24.0f, 1.0f, Float.MAX_VALUE).x() + 4.0f;
        Fixed root = new Fixed();
        root.addChildAt(narrow, 0.0f, 0.0f, fits, 50.0f);
        root.addChildAt(wide, 0.0f, 60.0f, 600.0f, 50.0f);
        Screen screen = new Screen("s", 1, false);
        screen.setRoot(root);
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        List<PseudoLocaleStressMode.Clip> clips = PseudoLocaleStressMode.run(manager);
        assertEquals(List.of("narrow"), clips.stream().map(PseudoLocaleStressMode.Clip::nodeId).toList());
        String pseudo = PseudoLocaleStressMode.pseudo("Hallo {btn:interact} [player]");
        assertTrue(pseudo.contains("{btn:interact}") && pseudo.contains("[player]"), pseudo);
        assertTrue(PseudoLocaleStressMode.pseudo("abcdefghij").length() >= 16);
    }

    @Test
    void loadoutSurvivesARestartPerProfile(@TempDir Path saves) throws IOException {
        PersistentState persistent = new PersistentState();
        RadialLoadoutCustomizer hero = new RadialLoadoutCustomizer(new SimpleStateStore(), persistent, "a", 8);
        DragGroup editor = hero.editor(List.of("Trank", "Feuerball"), 600.0f, 400.0f, 200.0f);
        editor.layout(new Rect2f(0.0f, 0.0f, 1920.0f, 1080.0f));
        DragItem source = editor.getItems().get(9);
        DragItem target = editor.getItems().get(2);
        editor.dispatchMouseDown(source.getBounds().centerX(), source.getBounds().centerY(), 0);
        editor.dispatchMouseMove(target.getBounds().centerX(), target.getBounds().centerY());
        editor.dispatchMouseUp(target.getBounds().centerX(), target.getBounds().centerY(), 0);
        hero.assign(0, "Trank");
        new RadialLoadoutCustomizer(new SimpleStateStore(), persistent, "b", 4).assign(1, "Winken");
        persistent.save(saves);

        PersistentState reloaded = PersistentState.load(saves);
        SimpleStateStore store = new SimpleStateStore();
        RadialLoadoutCustomizer again = new RadialLoadoutCustomizer(store, reloaded, "a", 8);
        assertEquals(List.of("Trank", "", "Feuerball", "", "", "", "", ""), again.sectors());
        assertTrue(store.has("radial.loadout.a"));
        assertEquals("Winken",
                new RadialLoadoutCustomizer(new SimpleStateStore(), reloaded, "b", 4).sectors().get(1));
        assertEquals(8, again.menuItems(e -> { }).size());
    }
}
