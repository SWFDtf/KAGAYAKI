package de.swfdtf.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Barrierefreiheits-Inspektor {@code #1342}. */
class AccessibilityInspectorScreenTest {

    @Test
    void shrinkingOrUnnamingAWidgetMarksItOnTheNextUpdate() {
        ScreenManager screens = new ScreenManager();
        Screen game = new Screen("game");
        Fixed root = new Fixed();
        TextButton button = new TextButton("Start", () -> { });
        button.setPreferredSize(120, 60);
        TextButton second = new TextButton("Ende", () -> { });
        second.setPreferredSize(120, 60);
        root.addChild(button);
        root.addChild(second);
        game.setRoot(root);
        screens.showScreen(game);
        AccessibilityInspectorScreen inspector = new AccessibilityInspectorScreen(screens);
        screens.showScreen(inspector);

        screens.update(0.016, null);
        assertTrue(inspector.markers().isEmpty(), inspector.markers().toString());
        assertEquals(2, inspector.focusOrder().size());
        assertEquals("Schaltfläche: Start", inspector.focusOrder().get(0).description());

        button.setPreferredSize(30, 30);
        screens.update(0.016, null);
        assertEquals(UiAccessibilityAuditRunner.RULE_TOUCH_TARGET, inspector.markers().get(0).finding().rule());
        assertEquals(button.getBounds(), inspector.markers().get(0).bounds());

        button.setPreferredSize(120, 60);
        ImageButton image = new ImageButton("a.png", "b.png", () -> { });
        image.setPreferredSize(80, 80);
        root.addChild(image);
        screens.update(0.016, null);
        assertEquals(UiAccessibilityAuditRunner.RULE_NAME, inspector.markers().get(0).finding().rule());
        assertEquals(image.getBounds(), inspector.markers().get(0).bounds());
    }
}
