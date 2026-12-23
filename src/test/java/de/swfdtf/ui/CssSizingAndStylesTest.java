package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1852}, {@code #1855}, {@code #1856} und {@code #1861}. */
class CssSizingAndStylesTest {

    @AfterEach
    void reset() {
        InputModality.pointerUsed();
    }

    private static Screen screen(String body) {
        String source = "screen s:\n" + body.indent(4);
        VJavaAst.ScreenDef def = VJavaParser.parse(Path.of("s.vjava"), source).screens().get(0);
        return ScreenAstBuilder.build(def, null, a -> { });
    }

    private static UiNode find(UiNode node, String id) {
        if (node.getId().equals(id)) {
            return node;
        }
        for (UiNode child : node.getChildren()) {
            UiNode found = find(child, id);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static Fixed leaf(AtomicInteger clicks) {
        Fixed node = new Fixed() {
            @Override
            protected boolean onMouseDown(float lx, float ly, int button) {
                clicks.incrementAndGet();
                return true;
            }
        };
        return node;
    }

    @Test
    void highZChildOfLowParentStaysBehindHigherSiblingOverlay() {
        AtomicInteger deep = new AtomicInteger();
        AtomicInteger overlayClicks = new AtomicInteger();
        Fixed root = new Fixed();
        Fixed parent = new Fixed();
        Fixed child = leaf(deep);
        Fixed overlay = leaf(overlayClicks);
        parent.setZIndex(1);
        child.setZIndex(9999);
        overlay.setZIndex(2);
        parent.addChild(child);
        // Overlay absichtlich zuerst eingefügt: nur der z-index darf es nach oben bringen.
        root.addChild(overlay);
        root.addChild(parent);
        root.layout(new Rect2f(0, 0, 200, 200));

        assertEquals(java.util.List.of(parent, overlay), root.paintOrder());
        root.dispatchMouseDown(50, 50, 0);
        assertEquals(1, overlayClicks.get());
        assertEquals(0, deep.get());
        overlay.setVisible(false);
        root.dispatchMouseDown(50, 50, 0);
        assertEquals(1, deep.get());
    }

    @Test
    void zIndexIsReadFromVjava() {
        Screen screen = screen("fixed:\n    frame id=a:\n        z-index 2\n    frame id=b z_index=1\n");
        UiNode root = find(screen.getRoot(), "a").getParent();
        assertEquals("b", root.paintOrder().get(0).getId());
    }

    @Test
    void clampWidthFollowsWindowWidthContinuously() {
        Screen screen = screen("fixed:\n    frame id=box:\n        width: clamp(280dp, 35vw, 560dp)\n"
                + "        height 40\n");
        UiNode box = find(screen.getRoot(), "box");
        float previous = 0.0f;
        for (int width = 800; width <= 3840; width++) {
            screen.layout(width, 1080);
            float w = box.getBounds().width();
            assertEquals(Math.clamp(0.35f * width, 280.0f, 560.0f), w, 0.1f, "Fenster " + width);
            if (width > 800) {
                assertTrue(w - previous >= -0.001f && w - previous <= 0.36f, "Sprung bei " + width);
            }
            previous = w;
        }
        screen.layout(1000, 1080);
        assertEquals(350.0f, box.getBounds().width(), 0.1f);
        screen.layout(1600, 1080);
        assertEquals(560.0f, box.getBounds().width(), 0.1f);
    }

    @Test
    void expressionsMixUnitsWithoutReparsing() {
        CssExpression.Context c = new CssExpression.Context(400, 1000, 500);
        assertEquals(180.0f, CssExpression.parse("calc(50% - 20dp)").evaluate(c), 1e-4f);
        assertEquals(50.0f, CssExpression.parse("min(10vh, 2 * 4rem, 25%)").evaluate(c), 1e-4f);
        assertEquals(128.0f, CssExpression.parse("max(10vh, (2 * 4rem))").evaluate(c), 1e-4f);
        for (String bad : new String[] {"calc(", "clamp(1px, 2px)", "3 +", "foo(1)", "1pt"}) {
            assertThrows(IllegalArgumentException.class, () -> CssExpression.parse(bad), bad);
        }
    }

    @Test
    void aspectRatioDerivesTheFreeDimensionWithinATenthPixel() {
        Screen screen = screen("vbox:\n    frame id=byWidth width=320 aspect-ratio=16/9\n"
                + "    frame id=byHeight height=90 aspect-ratio=16/9\n"
                + "    hbox:\n        frame id=square height=64 aspect_ratio=1/1\n");
        screen.layout(1234, 900);
        assertRatio(find(screen.getRoot(), "byWidth"), 320, 180);
        assertRatio(find(screen.getRoot(), "byHeight"), 160, 90);
        assertRatio(find(screen.getRoot(), "square"), 64, 64);

        // Beide Dimensionen frei: die vom Container vergebene Breite führt, auch nach Größenänderung.
        VBox box = new VBox();
        box.setFillWidth(true);
        Frame card = new Frame();
        card.setAspectRatio(16f / 9f);
        box.addChild(card);
        Screen stretched = new Screen("a").setRoot(box);
        for (float width : new float[] {800, 1777, 640}) {
            stretched.layout(width, 1080);
            assertRatio(card, width, width * 9f / 16f);
        }
    }

    private static void assertRatio(UiNode node, float width, float height) {
        assertEquals(width, node.getBounds().width(), 0.1f, node.getId() + " Breite");
        assertEquals(height, node.getBounds().height(), 0.1f, node.getId() + " Höhe");
    }

    @Test
    void focusVisibleAppearsOnlyForKeyboardAndGamepadNeverForMouse() {
        Screen screen = screen("vbox:\n    textbutton \"A\" id=a:\n"
                + "        :hover:\n            background \"#111111\"\n"
                + "        :focus-visible:\n            border_color \"#ff00ff\"\n            border_thickness 3\n"
                + "            color \"#00ff00\"\n    textbutton \"B\" id=b\n");
        ScreenManager manager = new ScreenManager();
        manager.showScreen(screen);
        screen.layout(1920, 1080);
        TextButton a = (TextButton) find(screen.getRoot(), "a");
        String plainText = a.getCurrentTextColorHex();

        manager.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, 0);
        assertTrue(a.isFocused());
        assertEquals("#ff00ff", a.getBorderColorHex());
        assertEquals(3.0f, a.getBorderThickness());
        assertEquals("#00ff00", a.getCurrentTextColorHex());

        float x = a.getBounds().centerX();
        float y = a.getBounds().centerY();
        manager.dispatchMouseDown(x, y, 0);
        manager.dispatchMouseUp(x, y, 0);
        assertTrue(a.isFocused(), "Fokus bleibt, nur die Anzeige verschwindet");
        assertNotEquals("#ff00ff", a.getBorderColorHex());
        assertEquals(plainText, a.getCurrentTextColorHex());

        InputModality.navigationUsed();
        assertEquals("#ff00ff", a.getBorderColorHex());

        // Reiner Mausklick auf ein nie fokussiertes Widget.
        a.setFocused(false);
        manager.dispatchMouseDown(x, y, 0);
        assertNotEquals("#ff00ff", a.getBorderColorHex());
        a.dispatchMouseMove(x, y);
        assertEquals("#111111", a.getBackgroundColorHex());
    }

    @Test
    void checkedAndInvalidStatesStyleTheWidget() {
        Screen screen = screen("vbox:\n    checkbox \"C\" id=c:\n"
                + "        :checked:\n            background \"#222222\"\n"
                + "        :invalid:\n            border_color \"#ff0000\"\n");
        Checkbox box = (Checkbox) find(screen.getRoot(), "c");
        assertNotEquals("#222222", box.getBackgroundColorHex());
        box.setChecked(true);
        box.setInvalid(true);
        assertEquals("#222222", box.getBackgroundColorHex());
        assertEquals("#ff0000", box.getBorderColorHex());
    }
}
