package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.ui.DopeSheetView;
import de.swfdtf.ui.SceneTimeline;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1235}. */
@Timeout(60)
class TimelineScriptSyncTest {

    private static final String SOURCE = String.join("\r\n",
            "# Kopfkommentar mit move lena 1 1",
            "label start:",
            "    scene park   // Hintergrund",
            "    move lena 100 200 duration 0.80 ease ease_in   # erster Schritt",
            "    pause 1.0",
            "    parallel:",
            "        # Kommentar im Block",
            "        move lena 300   200 duration 1.0",
            "        move max 50 60",
            "    \"Text mit # Raute\"",
            "",
            "label other:",
            "    move lena 1 2 duration 3",
            "");

    private static final String ATL = "transform slide:\n    linear 1.0 xpos 100 ypos 5  # rein\n"
            + "    pause 0.5\n    ease 2.0 xpos 400\n";

    /** Zieht die Raute eines Keyframes über die echte Widget-Eingabe um {@code dx} Pixel. */
    private static void drag(TimelineScriptSync sync, String track, int key, float dx) {
        DopeSheetView view = new DopeSheetView(sync.timeline());
        view.layout(new Rect2f(0, 0, 1200, 400));
        int row = 0;
        for (SceneTimeline.Track t : sync.timeline().tracks()) {
            if ((t.target() + "." + t.property()).equals(track)) {
                float x = view.keyX(t.keys().get(key).time());
                float y = view.rowY(row);
                assertTrue(view.dispatchMouseDown(x, y, GLFW.GLFW_MOUSE_BUTTON_LEFT));
                view.dispatchMouseMove(x + dx, y);
                view.dispatchMouseUp(x + dx, y, GLFW.GLFW_MOUSE_BUTTON_LEFT);
                return;
            }
            row++;
        }
        throw new AssertionError("Spur fehlt: " + track);
    }

    private static SceneTimeline.Track track(TimelineScriptSync sync, String name) {
        return sync.timeline().tracks().stream()
                .filter(t -> (t.target() + "." + t.property()).equals(name)).findFirst().orElseThrow();
    }

    @Test
    void untouchedRoundTripIsByteIdentical() {
        TimelineScriptSync sync = TimelineScriptSync.load(SOURCE, "start");
        new DopeSheetView(sync.timeline());
        assertEquals(SOURCE, sync.writeBack());
        assertEquals(4, sync.timeline().tracks().size());
    }

    @Test
    void movedKeyPatchesOnlyItsLiteral() {
        TimelineScriptSync sync = TimelineScriptSync.load(SOURCE, "start");
        // Schlüssel: 0 s, 0,8 s, 1,0 s (parallel-Start), 2,0 s. Endschlüssel des parallel-Moves um 0,5 s ziehen.
        drag(sync, "lena.xpos", 3, 50f);
        String out = sync.writeBack();
        assertEquals(SOURCE.replace("move lena 300   200 duration 1.0", "move lena 300   200 duration 1.5"), out);
        assertDoesNotThrow(() -> VJavaParser.parse(Path.of("x.vjava"), out));
        assertTrue(sync.diagnostics().isEmpty(), sync.diagnostics().toString());
    }

    @Test
    void valueCurveAndMissingDurationArePatched() {
        TimelineScriptSync sync = TimelineScriptSync.load(SOURCE, "start");
        track(sync, "max.ypos").keys().get(0).setValue(75.5f);
        drag(sync, "max.xpos", 0, 25f);
        track(sync, "lena.ypos").keys().get(0).setEase(0f, 0f, 0.58f, 1f);
        String out = sync.writeBack();
        assertEquals(SOURCE.replace("ease ease_in   #", "ease ease_out   #")
                .replace("move max 50 60", "move max 50 75.5 duration 0.25"), out);
        assertDoesNotThrow(() -> VJavaParser.parse(Path.of("x.vjava"), out));
    }

    @Test
    void atlEaseStepsRoundTrip() {
        TimelineScriptSync sync = TimelineScriptSync.load(ATL, "slide");
        assertEquals(ATL, sync.writeBack());
        track(sync, "slide.xpos").keys().get(3).setValue(450f);
        String out = sync.writeBack();
        assertEquals(ATL.replace("ease 2.0 xpos 400", "ease 2.0 xpos 450"), out);
        assertDoesNotThrow(() -> VJavaParser.parse(Path.of("x.vjava"), out));
    }
}
