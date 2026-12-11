package de.swfdtf.ui;

import de.swfdtf.core.FrameProfiler;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1244}: Frame-Budget-Graph mit Spike-Inspektion. */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class FrameBudgetGraphTest {

    private static final long MS = 1_000_000L;

    private static FrameBudgetGraph graph() {
        FrameBudgetGraph graph = new FrameBudgetGraph();
        graph.layout(new Rect2f(10, 20, 960, 400));
        return graph;
    }

    private static FrameBudgetGraph.Zone zone(String name, long millis, FrameBudgetGraph.Zone... children) {
        return new FrameBudgetGraph.Zone(name, millis * MS, List.of(children));
    }

    private static boolean click(FrameBudgetGraph graph, int position) {
        Rect2f bar = graph.barBounds(position);
        float x = bar.x() + bar.width() / 2;
        float y = bar.y() + bar.height() / 2;
        return graph.dispatchMouseDown(x, y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    private static void normalFrames(FrameBudgetGraph graph, int count) {
        for (int i = 0; i < count; i++) {
            graph.addFrame(5 * MS, List.of(zone("update", 4)));
        }
    }

    @Test
    void injectedSpikeIsRedAndClickShowsCausingZone() {
        FrameBudgetGraph graph = graph();
        normalFrames(graph, 100);
        graph.addFrame(35 * MS, List.of(zone("update", 34, zone("physics", 32), zone("ai", 1))));
        normalFrames(graph, 20);

        assertEquals(ThemePalette.ERROR, graph.barColorHex(graph.frames().get(100)));
        assertEquals(ThemePalette.SUCCESS, graph.barColorHex(graph.frames().get(99)));
        assertFalse(click(graph, 99), "Frames im Budget sind keine Ausreißer");
        assertTrue(click(graph, 100));
        assertEquals(100, graph.frozenFrame().orElseThrow().index());
        assertEquals(List.of("update", "physics"), graph.culpritPath());
        assertTrue(graph.detailLines().contains("    physics 32.00 ms <== Ursache"), graph.detailLines().toString());

        normalFrames(graph, 3 * FrameBudgetGraph.HISTORY);
        assertEquals(FrameBudgetGraph.HISTORY, graph.frames().size());
        assertEquals(100, graph.frozenFrame().orElseThrow().index(), "eingefroren bleibt eingefroren");
        assertTrue(graph.dispatchKeyPressed(GLFW.GLFW_KEY_ESCAPE, 0));
        assertTrue(graph.frozenFrame().isEmpty());
    }

    @Test
    void realProfilerSpikeIsAttributedToTheBusyZone() {
        FrameBudgetGraph graph = graph();
        try (FrameProfiler profiler = new FrameProfiler(FrameProfiler.ClockMode.PRECISE, 256)) {
            int update = profiler.registerMarker("update");
            int audio = profiler.registerMarker("audio");
            int render = profiler.registerMarker("render");
            for (int frame = 0; frame < 3; frame++) {
                long start = System.nanoTime();
                profiler.beginFrame();
                profiler.begin(update);
                profiler.begin(audio);
                spin(frame == 1 ? 35 : 1);
                profiler.end(audio);
                profiler.end(update);
                profiler.begin(render);
                spin(1);
                profiler.end(render);
                profiler.endFrame();
                graph.addFrame(profiler, System.nanoTime() - start);
            }
        }
        assertEquals(ThemePalette.ERROR, graph.barColorHex(graph.frames().get(1)));
        assertTrue(click(graph, 1));
        assertEquals(List.of("update", "audio"), graph.culpritPath());
    }

    private static void spin(long millis) {
        long end = System.nanoTime() + millis * MS;
        while (System.nanoTime() < end) {
            Thread.onSpinWait();
        }
    }

    @Test
    void budgetsAreConfigurable() {
        FrameBudgetGraph graph = graph();
        graph.addFrame(12 * MS, List.of());
        assertEquals(ThemePalette.WARNING, graph.barColorHex(graph.frames().get(0)));
        graph.setBudgetsMillis(10.0, 5.0);
        assertEquals(ThemePalette.ERROR, graph.barColorHex(graph.frames().get(0)));
        assertTrue(click(graph, 0));
        assertEquals(List.of(), graph.culpritPath(), "ohne Zonen keine Ursache");
        assertThrows(IllegalArgumentException.class, () -> graph.setBudgetsMillis(5.0, 10.0));
    }
}
