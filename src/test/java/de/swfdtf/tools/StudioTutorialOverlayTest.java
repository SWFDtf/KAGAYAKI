package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.tools.StudioTutorialOverlay.Lesson;
import de.swfdtf.tools.StudioTutorialOverlay.Panel;
import de.swfdtf.tools.StudioTutorialOverlay.StudioEvent;
import de.swfdtf.tools.StudioTutorialOverlay.StudioEventType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3045}: Lektionsfortschritt reagiert deterministisch auf simulierte Studio-Events und speichert den
 * Abschlussstatus persistent; die Markierung folgt dem echten Widget-Layout der Studio-Panels.
 */
class StudioTutorialOverlayTest {

    private static final Rect2f EDITOR = new Rect2f(0, 40, 600, 700);
    private static final Rect2f CANVAS = new Rect2f(610, 40, 800, 700);
    private static final Rect2f INSPECTOR = new Rect2f(1420, 40, 500, 700);

    private static StudioEvent e(StudioEventType type, String target) {
        return new StudioEvent(type, target);
    }

    private static List<StudioEvent> happyPath() {
        return List.of(
                e(StudioEventType.FILE_OPENED, "main.vjava"),
                e(StudioEventType.TEXT_EDITED, "main.vjava"),
                e(StudioEventType.SCENE_NODE_SELECTED, "hero"),
                e(StudioEventType.INSPECTOR_FIELD_EDITED, "x"),
                e(StudioEventType.PROJECT_RUN, ""));
    }

    private static StudioTutorialOverlay overlay(Path file) throws IOException {
        StudioTutorialOverlay overlay = new StudioTutorialOverlay(file);
        overlay.layout(new Rect2f(0, 0, 1920, 1080));
        overlay.bindPanel(Panel.EDITOR, EDITOR);
        overlay.bindPanel(Panel.SCENE_CANVAS, CANVAS);
        overlay.bindPanel(Panel.INSPECTOR, INSPECTOR);
        return overlay;
    }

    @Test
    void progressAdvancesOnlyOnTheExpectedEvent(@TempDir Path dir) throws IOException {
        StudioTutorialOverlay overlay = overlay(dir.resolve("tutorial.json"));
        overlay.start(StudioTutorialOverlay.firstSceneLesson());
        assertEquals(0, overlay.stepIndex());

        assertFalse(overlay.onStudioEvent(e(StudioEventType.PROJECT_RUN, "")), "falsche Art darf nicht weiterschalten");
        assertFalse(overlay.onStudioEvent(e(StudioEventType.FILE_OPENED, "andere.vjava")),
                "falsches Ziel darf nicht weiterschalten");
        assertEquals(0, overlay.stepIndex());

        assertTrue(overlay.onStudioEvent(e(StudioEventType.FILE_OPENED, "main.vjava")));
        assertEquals(1, overlay.stepIndex());
        assertEquals("edit", overlay.currentStep().orElseThrow().id());
    }

    @Test
    void sameEventSequenceYieldsSameStateAndSameSavedBytes(@TempDir Path dir) throws IOException {
        List<StudioEvent> noisy = new java.util.ArrayList<>();
        for (StudioEvent ev : happyPath()) {
            noisy.add(e(StudioEventType.SCENE_NODE_MOVED, "zufall"));
            noisy.add(ev);
            noisy.add(e(StudioEventType.FILE_OPENED, "irrelevant"));
        }
        StudioTutorialOverlay a = overlay(dir.resolve("a.json"));
        StudioTutorialOverlay b = overlay(dir.resolve("b.json"));
        a.start(StudioTutorialOverlay.firstSceneLesson());
        b.start(StudioTutorialOverlay.firstSceneLesson());
        for (StudioEvent ev : noisy) {
            a.onStudioEvent(ev);
        }
        for (StudioEvent ev : noisy) {
            b.onStudioEvent(ev);
        }
        assertEquals(a.stepIndex(), b.stepIndex());
        assertEquals(a.completedLessons(), b.completedLessons());
        assertTrue(a.isCompleted("first_scene"));
        assertEquals(Files.readString(dir.resolve("a.json")), Files.readString(dir.resolve("b.json")));
    }

    @Test
    void completionStatusSurvivesRestart(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("nested/tutorial.json");
        StudioTutorialOverlay first = overlay(file);
        first.start(StudioTutorialOverlay.firstSceneLesson());
        for (StudioEvent ev : happyPath()) {
            assertTrue(first.onStudioEvent(ev));
        }
        assertTrue(first.isCompleted("first_scene"));
        assertTrue(first.currentStep().isEmpty());

        StudioTutorialOverlay second = overlay(file);
        assertTrue(second.isCompleted("first_scene"));
        assertEquals(java.util.Set.of("first_scene"), second.completedLessons());
        assertTrue(second.currentStep().isEmpty());
    }

    @Test
    void runningLessonResumesAtSavedStep(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("tutorial.json");
        StudioTutorialOverlay first = overlay(file);
        first.start(StudioTutorialOverlay.firstSceneLesson());
        first.onStudioEvent(happyPath().get(0));
        first.onStudioEvent(happyPath().get(1));

        StudioTutorialOverlay second = overlay(file);
        second.resume(StudioTutorialOverlay.firstSceneLesson());
        assertEquals(2, second.stepIndex());
        assertEquals("select", second.currentStep().orElseThrow().id());
        assertFalse(second.isCompleted("first_scene"));
    }

    @Test
    void markerFollowsTheRealPanelLayout(@TempDir Path dir) throws IOException {
        StudioTutorialOverlay overlay = overlay(dir.resolve("tutorial.json"));
        assertTrue(overlay.markerBounds().isEmpty(), "ohne Lektion keine Markierung");

        overlay.start(StudioTutorialOverlay.firstSceneLesson());
        Rect2f onEditor = overlay.markerBounds().orElseThrow();
        assertEquals(0.0f, onEditor.x(), 1e-4, "an der linken Overlay-Kante begrenzt");
        assertEquals(40 - StudioTutorialOverlay.MARKER_OUTSET, onEditor.y(), 1e-4);
        assertEquals(600 + StudioTutorialOverlay.MARKER_OUTSET, onEditor.width(), 1e-4);

        overlay.onStudioEvent(happyPath().get(0));
        overlay.onStudioEvent(happyPath().get(1));
        Rect2f onCanvas = overlay.markerBounds().orElseThrow();
        assertEquals(610 - StudioTutorialOverlay.MARKER_OUTSET, onCanvas.x(), 1e-4);
        assertEquals(800 + 2 * StudioTutorialOverlay.MARKER_OUTSET, onCanvas.width(), 1e-4);

        overlay.onStudioEvent(happyPath().get(2));
        Rect2f onInspector = overlay.markerBounds().orElseThrow();
        assertEquals(1420 - StudioTutorialOverlay.MARKER_OUTSET, onInspector.x(), 1e-4);
        assertEquals(1920.0f, onInspector.right(), 1e-4, "an der rechten Overlay-Kante begrenzt");

        // Fenstergröße ändert sich: die Markierung wird beim Layout neu berechnet und begrenzt.
        overlay.layout(new Rect2f(0, 0, 1700, 900));
        assertEquals(1700.0f, overlay.markerBounds().orElseThrow().right(), 1e-4);

        overlay.onStudioEvent(happyPath().get(3));
        overlay.onStudioEvent(happyPath().get(4));
        assertTrue(overlay.markerBounds().isEmpty(), "nach Abschluss keine Markierung");
    }

    @Test
    void panelOutsideTheOverlayHidesTheMarker(@TempDir Path dir) throws IOException {
        StudioTutorialOverlay overlay = new StudioTutorialOverlay(dir.resolve("t.json"));
        overlay.layout(new Rect2f(0, 0, 500, 500));
        overlay.bindPanel(Panel.EDITOR, new Rect2f(900, 900, 100, 100));
        overlay.start(StudioTutorialOverlay.firstSceneLesson());
        assertTrue(overlay.markerBounds().isEmpty());
    }

    @Test
    void invalidProgressFileIsRejected(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("kaputt.json");
        Files.writeString(file, "{\"schema\":\"fremd\"}");
        assertThrows(IOException.class, () -> new StudioTutorialOverlay(file));
        Files.writeString(file, "kein json");
        assertThrows(IOException.class, () -> new StudioTutorialOverlay(file));
        assertThrows(IllegalArgumentException.class, () -> new Lesson("leer", "leer", List.of()));
    }
}
