package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Split-Editor und Tab-Leiste über echte Maus- und Tastaturereignisse ({@code #1228}, {@code #1229}). */
class SplitEditorManagerTest {

    private static final int LEFT = GLFW.GLFW_MOUSE_BUTTON_LEFT;

    private static SplitEditorDocument document(String path) {
        return new SplitEditorDocument(path, IntStream.range(0, 200).mapToObj(i -> "line " + i)
                .collect(Collectors.joining("\n")));
    }

    private static SplitEditorManager editor(float width) {
        SplitEditorManager editor = new SplitEditorManager();
        editor.layout(new Rect2f(10.0f, 20.0f, width, 600.0f));
        return editor;
    }

    @Test
    void splitsOfSameFileShareEditsInSameFrameWithIndependentScroll() {
        SplitEditorManager editor = editor(1200.0f);
        SplitEditorDocument doc = document("demo/script.vjava");
        SplitEditorManager.Tab left = editor.open(doc, false);
        SplitEditorManager.Tab right = editor.split(left.id(), SplitNode.Orientation.HORIZONTAL);
        SplitEditorPane a = left.pane();
        SplitEditorPane b = right.pane();
        a.scrollTo(0.0, 40 * SplitEditorPane.LINE_HEIGHT);
        b.scrollTo(0.0, 45 * SplitEditorPane.LINE_HEIGHT);
        assertEquals("line 40", a.visibleLines().get(0));
        assertEquals("line 45", b.visibleLines().get(0));

        // Klick in die linke Ansicht auf Zeile 50, dann tippen: ohne update()/layout() dazwischen.
        Rect2f area = a.getBounds();
        assertTrue(editor.dispatchMouseDown(area.x() + 300.0f, area.y() + 10.5f * SplitEditorPane.LINE_HEIGHT, LEFT));
        assertTrue(editor.dispatchCharTyped('!'));
        assertEquals("line 50!", b.visibleLines().get(5));
        assertEquals("line 50!", a.visibleLines().get(10));
        assertEquals(40 * SplitEditorPane.LINE_HEIGHT, a.scrollY(), 1e-6);
        assertEquals(45 * SplitEditorPane.LINE_HEIGHT, b.scrollY(), 1e-6);

        // Zeilenumbruch oberhalb des rechten Ausschnitts: dessen Inhalt bleibt stehen.
        a.setCursor(0);
        editor.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        assertEquals("line 45", b.visibleLines().get(0));
        editor.dispatchKeyPressed(GLFW.GLFW_KEY_Z, GLFW.GLFW_MOD_CONTROL);
        assertEquals("line 45", b.visibleLines().get(0));
        assertEquals(200, doc.table().lineCount());

        // Scrollen mit dem Mausrad wirkt nur auf die Ansicht unter dem Zeiger.
        Rect2f other = b.getBounds();
        editor.dispatchMouseScroll(other.x() + 5.0f, other.y() + 5.0f, -2.0);
        assertEquals(51 * SplitEditorPane.LINE_HEIGHT, b.scrollY(), 1e-6);
        assertEquals(40 * SplitEditorPane.LINE_HEIGHT, a.scrollY(), 1e-6);
    }

    @Test
    void panesCanBeNested() {
        SplitEditorManager editor = editor(1200.0f);
        SplitEditorManager.Tab first = editor.open(document("a.vjava"), false);
        SplitEditorManager.Tab second = editor.split(first.id(), SplitNode.Orientation.HORIZONTAL);
        editor.split(second.id(), SplitNode.Orientation.VERTICAL);
        assertEquals(3, editor.groups().size());
        List<Rect2f> rects = editor.groups().stream().map(editor::groupBounds).toList();
        for (int i = 0; i < rects.size(); i++) {
            for (int j = i + 1; j < rects.size(); j++) {
                assertFalse(rects.get(i).intersects(rects.get(j)));
            }
        }
    }

    @Test
    void draggingTabIntoOtherGroupKeepsCursorAndScroll() {
        SplitEditorManager editor = editor(1200.0f);
        SplitEditorManager.Tab a = editor.open(document("a.vjava"), false);
        SplitEditorManager.Tab b = editor.open(document("b.vjava"), false);
        SplitEditorManager.Tab copy = editor.split(a.id(), SplitNode.Orientation.HORIZONTAL);
        String target = editor.groupOf(copy.id());
        b.pane().setCursor(321);
        b.pane().scrollTo(37.0, 555.0);

        drag(editor, editor.tabBounds(b.id()).orElseThrow(), editor.groupBounds(target).x() + 400.0f,
                editor.groupBounds(target).y() + 10.0f);

        assertEquals(target, editor.groupOf(b.id()));
        assertSame(b, editor.activeTab(target).orElseThrow());
        assertEquals(321, b.pane().cursor());
        assertEquals(37.0, b.pane().scrollX());
        assertEquals(555.0, b.pane().scrollY());
        assertTrue(b.pane().isVisible());

        // Zurück auf die Fläche (nicht die Leiste) der linken Gruppe.
        Rect2f left = editor.groupBounds(editor.groupOf(a.id()));
        drag(editor, editor.tabBounds(b.id()).orElseThrow(), left.x() + 100.0f, left.y() + 300.0f);
        assertEquals(editor.groupOf(a.id()), editor.groupOf(b.id()));
        assertEquals(321, b.pane().cursor());
        assertEquals(555.0, b.pane().scrollY());

        // Der letzte Reiter verlässt eine Gruppe: sie klappt ein.
        Rect2f home = editor.groupBounds(editor.groupOf(a.id()));
        drag(editor, editor.tabBounds(copy.id()).orElseThrow(), home.x() + 100.0f, home.y() + 300.0f);
        assertEquals(1, editor.groups().size());
    }

    @Test
    void reorderPinPreviewDirtyMiddleClickAndOverflow() {
        SplitEditorManager editor = editor(600.0f);
        String group = editor.activeGroup();
        SplitEditorManager.Tab a = editor.open(document("a.vjava"), false);
        SplitEditorManager.Tab b = editor.open(document("b.vjava"), false);
        SplitEditorManager.Tab c = editor.open(document("c.vjava"), false);

        drag(editor, editor.tabBounds(c.id()).orElseThrow(), editor.tabBounds(a.id()).orElseThrow().x() + 5.0f, 25.0f);
        assertEquals(List.of(c, a, b), editor.tabs(group));

        editor.setPinned(b.id(), true);
        assertEquals(List.of(b, c, a), editor.tabs(group));
        Rect2f pinned = editor.tabBounds(b.id()).orElseThrow();
        editor.dispatchMouseDown(pinned.x() + 5.0f, pinned.y() + 5.0f, GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
        assertEquals(3, editor.tabs(group).size());
        Rect2f closable = editor.tabBounds(a.id()).orElseThrow();
        editor.dispatchMouseDown(closable.x() + 5.0f, closable.y() + 5.0f, GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
        assertEquals(List.of(b, c), editor.tabs(group));

        SplitEditorManager.Tab p1 = editor.open(document("p1.vjava"), true);
        assertTrue(p1.preview());
        SplitEditorManager.Tab p2 = editor.open(document("p2.vjava"), true);
        assertFalse(editor.tabs(group).contains(p1));
        assertFalse(p2.pane().document().isDirty());
        editor.dispatchCharTyped('x');
        assertTrue(p2.pane().document().isDirty());
        assertFalse(p2.preview(), "Bearbeiten macht aus der Vorschau einen festen Reiter");
        p2.pane().document().undo();
        assertFalse(p2.pane().document().isDirty());

        for (int i = 0; i < 6; i++) {
            editor.open(document("extra" + i + ".vjava"), false);
        }
        List<SplitEditorManager.Tab> hidden = editor.overflowTabs(group);
        assertEquals(editor.tabs(group).size() - editor.visibleTabs(group).size(), hidden.size());
        assertFalse(hidden.isEmpty());
        Rect2f g = editor.groupBounds(group);
        editor.dispatchMouseDown(g.right() - 5.0f, g.y() + 5.0f, LEFT);
        editor.dispatchMouseDown(g.right() - 20.0f, g.y() + SplitEditorManager.TAB_HEIGHT + 5.0f, LEFT);
        assertSame(hidden.get(0), editor.activeTab(group).orElseThrow());
        assertTrue(editor.visibleTabs(group).contains(hidden.get(0)));
    }

    private static void drag(SplitEditorManager editor, Rect2f from, float toX, float toY) {
        float x = from.x() + from.width() * 0.5f;
        float y = from.y() + from.height() * 0.5f;
        editor.dispatchMouseDown(x, y, LEFT);
        editor.dispatchMouseMove((x + toX) * 0.5f, (y + toY) * 0.5f + 10.0f);
        editor.dispatchMouseMove(toX, toY);
        editor.dispatchMouseUp(toX, toY, LEFT);
    }
}
