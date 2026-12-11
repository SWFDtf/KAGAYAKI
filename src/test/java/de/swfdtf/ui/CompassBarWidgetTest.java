package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kompassband {@code #1837}. */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class CompassBarWidgetTest {

    private static final float PX_PER_DEGREE = 10.0f;

    private static Vector3f atAzimuth(double degrees, float distance) {
        double rad = Math.toRadians(degrees);
        return new Vector3f((float) Math.sin(rad) * distance, 0.0f, (float) -Math.cos(rad) * distance);
    }

    private static CompassBarWidget compass() {
        CompassBarWidget compass = new CompassBarWidget();
        compass.layout(new Rect2f(0.0f, 0.0f, 1800.0f, 60.0f));
        compass.putMarker("north", CompassBarWidget.MarkerKind.WAYPOINT, atAzimuth(0.0, 100.0f));
        compass.putMarker("west-of-north", CompassBarWidget.MarkerKind.NPC, atAzimuth(359.95, 42.0f));
        compass.putMarker("east-of-north", CompassBarWidget.MarkerKind.NPC, atAzimuth(0.1, 7.0f));
        return compass;
    }

    private static Map<String, Float> positions(CompassBarWidget compass) {
        Map<String, Float> result = new HashMap<>();
        compass.visibleMarkers().forEach(p -> result.put(p.id(), p.x()));
        compass.visibleCardinals().forEach(p -> result.put(p.id(), p.x()));
        return result;
    }

    @Test
    void wrapAroundInterpolatesWithoutMarkerJump() {
        assertWrap(359.9f, 0.1f, 0.2f);
        assertWrap(0.1f, 359.9f, -0.2f);
    }

    private void assertWrap(float from, float to, float expectedTurn) {
        CompassBarWidget compass = compass();
        compass.snapHeading(from);
        compass.setHeading(to);
        Map<String, Float> previous = positions(compass);
        float heading = compass.getHeading();
        float turned = 0.0f;
        for (int frame = 0; frame < 120; frame++) {
            compass.update(1.0 / 60.0);
            float step = CompassBarWidget.shortestDelta(heading, compass.getHeading());
            heading = compass.getHeading();
            turned += step;
            assertTrue(step * Math.signum(expectedTurn) >= -1e-4f, "Richtung wechselt nicht: " + step);
            assertTrue(Math.abs(step) <= 0.05f, "kleine Schritte: " + step);
            Map<String, Float> now = positions(compass);
            assertOnlyEdgeChanges(previous, now);
            assertOnlyEdgeChanges(now, previous);
            for (Map.Entry<String, Float> entry : now.entrySet()) {
                if (previous.containsKey(entry.getKey())) {
                    float moved = entry.getValue() - previous.get(entry.getKey());
                    assertEquals(-step * PX_PER_DEGREE, moved, 0.01f, entry.getKey());
                }
            }
            previous = now;
        }
        assertEquals(expectedTurn, turned, 1e-3f);
        assertEquals(to, compass.getHeading(), 1e-3f);
    }

    /** Marken dürfen nur an der Bandkante ein- oder austreten. */
    private static void assertOnlyEdgeChanges(Map<String, Float> from, Map<String, Float> to) {
        from.forEach((id, x) -> assertTrue(to.containsKey(id) || x < 2.0f || x > 1798.0f, id + " bei " + x));
    }

    @Test
    void projectsAzimuthsAndDistanceBadges() {
        CompassBarWidget compass = compass();
        compass.putMarker("east", CompassBarWidget.MarkerKind.WAYPOINT, new Vector3f(50.0f, 0.0f, 0.0f));
        compass.putMarker("behind", CompassBarWidget.MarkerKind.NPC, atAzimuth(180.0, 5.0f));
        compass.snapHeading(0.0f);
        Map<String, Float> now = positions(compass);
        assertEquals(900.0f, now.get("north"), 0.01f);
        assertEquals(1800.0f, now.get("east"), 0.01f);
        assertEquals(899.5f, now.get("west-of-north"), 0.01f);
        assertTrue(!now.containsKey("behind"));
        assertEquals("42 m", compass.visibleMarkers().stream()
                .filter(p -> "west-of-north".equals(p.id())).findFirst().orElseThrow().badge());
        compass.setForward(new Vector3f(1.0f, 0.0f, 0.0f));
        compass.update(10.0);
        assertEquals(90.0f, compass.getHeading(), 1e-3f);
    }
}
