package de.swfdtf.xr;

import de.swfdtf.core.BlockingLoopFrameDriver;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.TextButton;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Auswahlmenü im Simulator vollständig per Strahl bedienen ({@code #6032}). */
class XrRayMenuTest {

    private static final float PANEL_WIDTH = 2.4f;
    private static final XrPose PANEL = XrPose.at(0, 1.5f, -2);

    private static final String SCRIPT = """
            label start:
                menu "Erste Wahl":
                    "Weiter" -> jump second
                    "Gesperrt" if False disabled -> jump wrong
                    "Umweg" -> jump wrong
                return
            label second:
                menu "Zweite Wahl":
                    "A" -> jump wrong
                    "B" -> jump wrong
                    "C" -> jump wrong
                    "Ziel" -> jump done
                return
            label wrong:
                "Falsch."
                return
            label done:
                "Angekommen."
                return
            """;

    private static ScriptSession session(Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        ProjectDescriptor desc = new ProjectDescriptor(
                "XR", "1.0.0", "SWFDTF", "2D", 1920, 1080, "start", "deutsch", "ADV", "Kagayaki", "");
        ProjectDescriptor.save(dir, desc);
        VJavaAst.ProjectAst project = ProjectScanner.scan(dir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        api.setProjectDescriptor(desc);
        return new ScriptSession(project, api);
    }

    /** Zielpose an {@code origin}, die auf die Mitte eines Menüeintrags zeigt. */
    private static XrPose aimAt(Vector3f origin, Rect2f item) {
        float x = (item.x() + item.width() / 2) / 1920 - 0.5f;
        float y = 0.5f - (item.y() + item.height() / 2) / 1080;
        Vector3f point = new Vector3f(x * PANEL_WIDTH, y * PANEL_WIDTH * 1080 / 1920, 0)
                .add(PANEL.px(), PANEL.py(), PANEL.pz());
        Quaternionf q = new Quaternionf().rotationTo(new Vector3f(0, 0, -1), point.sub(origin, new Vector3f()));
        return new XrPose(origin.x, origin.y, origin.z, q.x, q.y, q.z, q.w);
    }

    private static List<Boolean> hovered(ChoiceMenuScreen screen) {
        return screen.getOptionButtons().stream().map(TextButton::isHovered).toList();
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void controllerRayDrivesWholeChoiceFlowInSimulator(@TempDir Path dir) throws Exception {
        ScriptSession script = session(dir);
        ChoiceMenuScreen screen = new ChoiceMenuScreen(script);
        script.start("start");
        screen.setVisible(true);
        screen.onShow();
        XrChoiceMenuTarget target = new XrChoiceMenuTarget(screen, 1920, 1080);
        XrRayMenu menu = new XrRayMenu(PANEL, PANEL_WIDTH, target, 0);
        Vector3f hand = new Vector3f(0.3f, 1.2f, -0.2f);
        SimulatedXrRuntime runtime = new SimulatedXrRuntime();
        XrSession[] session = new XrSession[1];
        session[0] = new XrSession(runtime, "ray", (frame, views, image) -> {
            screen.update(0.011);
            if (frame == 1) {
                // Jede Option wird erreicht und als einzige hervorgehoben, auch die gesperrte.
                List<Rect2f> items = target.items();
                assertEquals(3, items.size());
                for (int i = 0; i < items.size(); i++) {
                    menu.update(aimAt(hand, items.get(i)), false, 0.011);
                    assertEquals(i, menu.hovered());
                    assertEquals(List.of(i == 0, i == 1, i == 2), hovered(screen));
                }
                // Daneben: keine Hervorhebung und kein Auslösen.
                XrPose away = XrPose.at(5, 1.5f, 0);
                assertEquals(-1, menu.update(away, true, 0.011));
                assertEquals(List.of(false, false, false), hovered(screen));
                menu.update(away, false, 0.011);
                // Gesperrte Option lässt sich nicht bestätigen.
                assertEquals(-1, menu.update(aimAt(hand, items.get(1)), true, 0.011));
                assertEquals("Erste Wahl", screen.getCaptionLabel().getText());
                menu.update(aimAt(hand, items.get(1)), false, 0.011);
            } else if (frame == 2) {
                assertEquals(0, menu.update(aimAt(hand, target.items().get(0)), true, 0.011));
                assertEquals("Zweite Wahl", screen.getCaptionLabel().getText());
                // Die gehaltene Taste löst im neuen Menü nichts aus.
                assertEquals(-1, menu.update(aimAt(hand, target.items().get(2)), true, 0.011));
                menu.update(aimAt(hand, target.items().get(2)), false, 0.011);
            } else if (frame == 3) {
                List<Rect2f> items = target.items();
                assertEquals(4, items.size());
                for (int i = 0; i < items.size(); i++) {
                    menu.update(aimAt(hand, items.get(i)), false, 0.011);
                    assertEquals(i, menu.hovered());
                }
                assertEquals(3, menu.update(aimAt(hand, items.get(3)), true, 0.011));
            } else if (frame > 4) {
                session[0].requestExit();
            }
        });
        session[0].open();
        session[0].run(new BlockingLoopFrameDriver(() -> 0L, nanos -> { }, 0));
        assertEquals(0, runtime.errorCount());
        assertTrue(screen.getOptionButtons().isEmpty());
        assertEquals("Angekommen.", script.getRuntime().getActiveDialogue().interpolatedText());
    }

    @Test
    void headGazeDwellSelectsWithoutAnyButton(@TempDir Path dir) throws Exception {
        ScriptSession script = session(dir);
        ChoiceMenuScreen screen = new ChoiceMenuScreen(script);
        script.start("start");
        screen.setVisible(true);
        screen.onShow();
        XrChoiceMenuTarget target = new XrChoiceMenuTarget(screen, 1920, 1080);
        XrRayMenu menu = new XrRayMenu(PANEL, PANEL_WIDTH, target, 1.0);
        XrPose gaze = aimAt(new Vector3f(0, 1.6f, 0), target.items().get(0));
        assertEquals(-1, menu.update(gaze, false, 0.6));
        assertEquals(0, menu.update(gaze, false, 0.6));
        assertEquals(ScriptRuntime.Status.WAITING_MENU, script.getRuntime().getStatus());
        // Unter dem ruhenden Blick liegt im neuen Menü wieder ein Eintrag: er löst nicht sofort erneut aus.
        for (int i = 0; i < 5; i++) {
            assertEquals(-1, menu.update(gaze, false, 0.6));
        }
        XrPose behind = XrPose.at(0, 1.5f, -4);
        assertEquals(-1, menu.update(behind, false, 0.6));
        assertFalse(screen.getOptionButtons().get(0).isHovered());
    }
}
