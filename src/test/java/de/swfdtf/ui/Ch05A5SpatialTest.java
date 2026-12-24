package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch05A5SpatialTest {

    @Test
    void clusteringTwoThousandPinsStaysBelowPointEightMilliseconds() {
        Random random = new Random(7);
        List<MapMarkerClusterSolver.Pin> pins = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            pins.add(new MapMarkerClusterSolver.Pin(i, random.nextFloat() * 8000, random.nextFloat() * 8000));
        }
        MapMarkerClusterSolver solver = new MapMarkerClusterSolver(pins);
        float[] zooms = {0.05f, 0.1f, 0.25f, 0.5f, 1.0f, 2.0f, 4.0f, 8.0f};
        for (float zoom : zooms) {
            List<MapMarkerClusterSolver.Cluster> clusters = solver.cluster(zoom, 48.0f);
            assertEquals(2000, clusters.stream().mapToInt(MapMarkerClusterSolver.Cluster::count).sum());
        }
        assertTrue(solver.cluster(0.05f, 48.0f).size() < 200);
        for (int i = 0; i < 300; i++) {
            solver.cluster(zooms[i % zooms.length], 48.0f);
        }
        long worstMedian = 0;
        for (float zoom : zooms) {
            long[] t = new long[41];
            for (int i = 0; i < t.length; i++) {
                long start = System.nanoTime();
                solver.cluster(zoom, 48.0f);
                t[i] = System.nanoTime() - start;
            }
            java.util.Arrays.sort(t);
            worstMedian = Math.max(worstMedian, t[20]);
        }
        System.out.println("#1930 schlechtester Median je Zoomstufe: " + worstMedian + " ns");
        if (Ch05A5Timing.enforce("#1930")) {
            assertTrue(worstMedian < 800_000, "ns " + worstMedian);
        }
    }

    @Test
    void badgeClickZoomsUntilClusterSplits() {
        List<MapMarkerClusterSolver.Pin> pins = List.of(new MapMarkerClusterSolver.Pin(1, 0, 0),
                new MapMarkerClusterSolver.Pin(2, 10, 0), new MapMarkerClusterSolver.Pin(3, 4000, 4000));
        MapClusterLayer layer = new MapClusterLayer(new MapMarkerClusterSolver(pins), 0.2f, 0, 0);
        layer.layout(new Rect2f(0, 0, 800, 600));
        MapMarkerClusterSolver.Cluster badge =
                layer.clusters().stream().filter(c -> c.count() == 2).findFirst().orElseThrow();
        assertEquals("2", badge.label());
        float[] p = layer.screenPosition(badge);
        assertTrue(layer.dispatchMouseDown(p[0], p[1], 0));
        for (int i = 0; i < 120; i++) {
            layer.update(1.0 / 60.0);
        }
        assertTrue(layer.clusters().stream().allMatch(c -> c.count() == 1));
    }

    private static boolean overlaps(Vec2f a, Vec2f b) {
        return Math.abs(a.x() - b.x()) < 80 && Math.abs(a.y() - b.y()) < 30;
    }

    @Test
    void fiveNearMarkersSeparateSmoothlyWithinTwoHundredMilliseconds() {
        Rect2f dialogue = new Rect2f(0, 500, 1280, 220);
        Rect2f compass = new Rect2f(440, 0, 400, 60);
        for (float anchorY : new float[] {300, 495, 50}) {
            HudMarkerOcclusionSolver solver = new HudMarkerOcclusionSolver(new Rect2f(0, 0, 1280, 720));
            solver.setExclusions(List.of(dialogue, compass));
            List<HudMarkerOcclusionSolver.Marker> markers = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                markers.add(new HudMarkerOcclusionSolver.Marker("m" + i, 640, anchorY, 80, 30));
            }
            Map<String, Vec2f> previous = null;
            Map<String, Vec2f> now = null;
            double largestFirstStep = 0;
            for (int frame = 0; frame < 12; frame++) {
                now = solver.update(markers, 1.0 / 60.0);
                if (frame == 0) {
                    for (Vec2f v : now.values()) {
                        largestFirstStep = Math.max(largestFirstStep, Math.hypot(v.x() - 640, v.y() - anchorY));
                    }
                }
                if (previous != null) {
                    for (String id : now.keySet()) {
                        assertTrue(Math.hypot(now.get(id).x() - previous.get(id).x(),
                                now.get(id).y() - previous.get(id).y()) < 70, "Sprung bei " + id);
                    }
                }
                previous = now;
            }
            List<Vec2f> placed = new ArrayList<>(now.values());
            for (int i = 0; i < 5; i++) {
                Vec2f v = placed.get(i);
                Rect2f box = new Rect2f(v.x() - 40, v.y() - 15, 80, 30);
                for (Rect2f zone : List.of(dialogue, compass)) {
                    assertFalse(box.x() < zone.right() && zone.x() < box.right() && box.y() < zone.bottom()
                            && zone.y() < box.bottom(), "Sperrzone bei y " + anchorY + " " + v);
                }
                for (int j = i + 1; j < 5; j++) {
                    assertFalse(overlaps(v, placed.get(j)), "Überlappung " + v + " " + placed.get(j));
                }
            }
            assertTrue(largestFirstStep < 60, "Erster Frame zu sprunghaft: " + largestFirstStep);
            assertEquals(now, solver.update(markers, 0.0));
        }
    }

    @Test
    void reducedMotionJumpsWithoutSpring() {
        HudMarkerOcclusionSolver solver = new HudMarkerOcclusionSolver(new Rect2f(0, 0, 1280, 720));
        solver.setReducedMotion(true);
        List<HudMarkerOcclusionSolver.Marker> two = List.of(new HudMarkerOcclusionSolver.Marker("a", 600, 300, 80, 30),
                new HudMarkerOcclusionSolver.Marker("b", 600, 300, 80, 30));
        Map<String, Vec2f> first = solver.update(two, 0.001);
        assertFalse(overlaps(first.get("a"), first.get("b")));
        SkillTreeCanvasWidget tree = new SkillTreeCanvasWidget();
        tree.addNode(new SkillTreeCanvasWidget.Node("z", "Ziel", 500, 200, true));
        tree.setReducedMotion(true);
        tree.search("ziel");
        assertEquals(500, tree.centerX(), 0.001);
    }
}
