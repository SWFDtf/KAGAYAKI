package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static de.swfdtf.ui.AnchorConstraints.Edge.BOTTOM;
import static de.swfdtf.ui.AnchorConstraints.Edge.CENTER_X;
import static de.swfdtf.ui.AnchorConstraints.Edge.CENTER_Y;
import static de.swfdtf.ui.AnchorConstraints.Edge.LEFT;
import static de.swfdtf.ui.AnchorConstraints.Edge.RIGHT;
import static de.swfdtf.ui.AnchorConstraints.Edge.TOP;
import static de.swfdtf.ui.AnchorConstraints.Offset.dp;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1830}: HUD-Ankerabstände überstehen den Sprung von 1280x720 auf 3440x1440. */
class AnchorLayoutTest {

    private static final float EPS = 0.001f;

    private static UiNode box(AnchorLayout hud, String id, AnchorConstraints spec) {
        Fixed node = new Fixed();
        node.setId(id);
        node.setPreferredSize(100.0f, 40.0f);
        hud.add(node, spec);
        return node;
    }

    @Test
    void anchorDistancesSurviveAspectRatioJump() {
        float dpScale = 1.5f;
        AnchorLayout hud = new AnchorLayout().setDpScale(dpScale).setSafeZone(
                new AnchorConstraints.Offset(2.0f, 8.0f), dp(12.0f), new AnchorConstraints.Offset(2.0f, 8.0f), dp(12));
        Map<String, UiNode> nodes = new LinkedHashMap<>();
        // Geschwister bewusst vor ihrem Ziel eingefügt.
        nodes.put("hint", box(hud, "hint", new AnchorConstraints()
                .toSibling(LEFT, "health", RIGHT, dp(10)).toSibling(CENTER_Y, "health", CENTER_Y, dp(0))));
        nodes.put("health", box(hud, "health", new AnchorConstraints()
                .toParent(LEFT, LEFT, dp(16)).toParent(TOP, TOP, dp(16))));
        nodes.put("mana", box(hud, "mana", new AnchorConstraints()
                .toSibling(LEFT, "health", LEFT, dp(0)).toSibling(TOP, "health", BOTTOM, dp(6))));
        nodes.put("map", box(hud, "map", new AnchorConstraints()
                .toParent(RIGHT, RIGHT, dp(-20)).toParent(TOP, TOP, AnchorConstraints.Offset.percent(5))));
        nodes.put("bar", box(hud, "bar", new AnchorConstraints()
                .toParent(LEFT, LEFT, new AnchorConstraints.Offset(10, 4))
                .toParent(RIGHT, RIGHT, new AnchorConstraints.Offset(-10, -4))
                .toParent(BOTTOM, BOTTOM, new AnchorConstraints.Offset(-1, -8))));
        nodes.put("cross", box(hud, "cross", new AnchorConstraints()
                .toParent(CENTER_X, CENTER_X, dp(0)).toParent(CENTER_Y, CENTER_Y, dp(0))));
        Screen screen = new Screen("hud");
        screen.setRoot(hud);

        for (float[] size : new float[][]{{1280, 720}, {3440, 1440}, {1280, 720}}) {
            screen.layout(size[0], size[1]);
            Rect2f safe = hud.safeZone();
            assertEquals(size[0] * 0.02f + 12.0f, safe.x(), EPS);
            assertEquals(18.0f, safe.y(), EPS);
            Rect2f health = nodes.get("health").getBounds();
            Rect2f hint = nodes.get("hint").getBounds();
            Rect2f mana = nodes.get("mana").getBounds();
            Rect2f map = nodes.get("map").getBounds();
            Rect2f bar = nodes.get("bar").getBounds();
            Rect2f cross = nodes.get("cross").getBounds();
            assertEquals(16 * dpScale, health.x() - safe.x(), EPS);
            assertEquals(16 * dpScale, health.y() - safe.y(), EPS);
            assertEquals(10 * dpScale, hint.x() - health.right(), EPS);
            assertEquals(health.centerY(), hint.centerY(), EPS);
            assertEquals(health.x(), mana.x(), EPS);
            assertEquals(6 * dpScale, mana.y() - health.bottom(), EPS);
            assertEquals(20 * dpScale, safe.right() - map.right(), EPS);
            assertEquals(safe.height() * 0.05f, map.y() - safe.y(), EPS);
            assertEquals(safe.width() * 0.1f + 4 * dpScale, bar.x() - safe.x(), EPS);
            assertEquals(safe.width() * 0.1f + 4 * dpScale, safe.right() - bar.right(), EPS);
            assertEquals(safe.height() * 0.01f + 8 * dpScale, safe.bottom() - bar.bottom(), EPS);
            assertEquals(safe.centerX(), cross.centerX(), EPS);
            assertEquals(safe.centerY(), cross.centerY(), EPS);
            for (UiNode node : nodes.values()) {
                Rect2f b = node.getBounds();
                assertTrue(b.x() >= safe.x() - EPS && b.y() >= safe.y() - EPS
                        && b.right() <= safe.right() + EPS && b.bottom() <= safe.bottom() + EPS, node.getId());
            }
        }
    }

    @Test
    void cyclesUnknownTargetsAndWrongAxesAreRejected() {
        AnchorLayout cyclic = new AnchorLayout();
        box(cyclic, "a", new AnchorConstraints().toSibling(LEFT, "b", RIGHT, dp(0)));
        box(cyclic, "b", new AnchorConstraints().toSibling(LEFT, "a", RIGHT, dp(0)));
        assertThrows(IllegalStateException.class, () -> cyclic.layout(new Rect2f(0, 0, 100, 100)));
        AnchorLayout unknown = new AnchorLayout();
        box(unknown, "a", new AnchorConstraints().toSibling(TOP, "nope", BOTTOM, dp(0)));
        assertThrows(IllegalStateException.class, () -> unknown.layout(new Rect2f(0, 0, 100, 100)));
        assertThrows(IllegalArgumentException.class, () -> new AnchorConstraints().toParent(LEFT, TOP, dp(0)));
    }
}
