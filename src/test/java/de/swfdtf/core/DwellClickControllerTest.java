package de.swfdtf.core;

import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für die Dwell-Click- &amp; Fixations-Aktivierungs-Engine ({@code #2447}).
 */
class DwellClickControllerTest {

    @Test
    void gazing800MsWithin15PxOnChoiceButtonFiresSinglePointerClickWithCooldown(@TempDir Path tempDir)
            throws IOException {
        ProjectDescriptor desc = ProjectDescriptor.createDefault("DwellChoiceTest");
        ProjectDescriptor.save(tempDir, desc);
        String script = """
                label start:
                    menu "Wähle deinen Pfad":
                        "Linker Pfad":
                            jump left_branch
                        "Rechter Pfad":
                            jump right_branch

                label left_branch:
                    "Links gewählt."
                    return

                label right_branch:
                    "Rechts gewählt."
                    return
                """;
        Files.writeString(tempDir.resolve("main.vjava"), script, StandardCharsets.UTF_8);

        VJavaAst.ProjectAst project = ProjectScanner.scan(tempDir);
        EngineAPI api = new EngineAPI(EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(tempDir)
                .headless(true)
                .build());
        ScriptSession session = new ScriptSession(project, api);
        session.start("start");
        assertEquals(ScriptRuntime.Status.WAITING_MENU, session.getRuntime().getStatus());

        ScreenManager screenManager = new ScreenManager();
        screenManager.setLogicalSize(1920.0f, 1080.0f);
        ChoiceMenuScreen choiceScreen = new ChoiceMenuScreen(session);
        screenManager.registerScreen(choiceScreen);
        screenManager.showScreen(choiceScreen);
        choiceScreen.syncFromRuntime(true);
        choiceScreen.layout(1920.0f, 1080.0f);

        List<TextButton> buttons = choiceScreen.getOptionButtons();
        assertEquals(2, buttons.size());
        Rect2f btnBounds = buttons.get(0).getBounds();
        float centerX = btnBounds.x() + btnBounds.width() * 0.5f;
        float centerY = btnBounds.y() + btnBounds.height() * 0.5f;

        DwellClickController dwell = new DwellClickController(0.8, 15.0f, 0.5);
        List<DwellClickController.PointerClick> firedClicks = new ArrayList<>();

        // 79 Schritte à 10 ms (= 790 ms) mit leichtem Mikro-Jitter <= 10 px (< 15 px Radius): kein Klick
        for (int i = 0; i < 79; i++) {
            float jitterX = centerX + ((i % 2 == 0) ? 4.0f : -4.0f);
            float jitterY = centerY + ((i % 3 == 0) ? 3.0f : -3.0f);
            Optional<DwellClickController.PointerClick> click = dwell.update(jitterX, jitterY, 0.010, i * 10_000_000L);
            assertTrue(click.isEmpty(), "Vor 800 ms darf noch kein Klick feuern (Schritt " + i + ")");
        }
        assertEquals(ScriptRuntime.Status.WAITING_MENU, session.getRuntime().getStatus());

        // Schritt 80 (= 800 ms): exakt ein PointerClick feuert und wählt den Choice-Button
        Optional<DwellClickController.PointerClick> trigger = dwell.update(centerX, centerY, 0.010, 800_000_000L);
        assertTrue(trigger.isPresent(), "Bei 800 ms muss PointerClick feuern");
        DwellClickController.PointerClick click = trigger.get();
        firedClicks.add(click);
        assertEquals(DwellClickController.ClickKind.LEFT_CLICK, click.kind());
        assertEquals(GLFW.GLFW_MOUSE_BUTTON_LEFT, click.button());
        assertTrue(dwell.isCooldownActive(), "Cooldown-Sperre muss direkt nach Auslösung aktiv sein");

        assertTrue(screenManager.dispatchMouseDown(click.x(), click.y(), click.button()));
        assertTrue(screenManager.dispatchMouseUp(click.x(), click.y(), click.button()));
        assertEquals("left_branch", session.getRuntime().getCurrentLabel());

        // Weitere 1000 ms Verweilen am selben Punkt innerhalb des Radius: Cooldown/Exit-Sperre verhindert Doppelklick
        for (int i = 0; i < 100; i++) {
            Optional<DwellClickController.PointerClick> extra =
                    dwell.update(centerX + 2.0f, centerY - 2.0f, 0.010, 900_000_000L + i * 10_000_000L);
            extra.ifPresent(firedClicks::add);
        }
        assertEquals(1, firedClicks.size(), "Es darf exakt ein PointerClick ausgelöst werden");
    }

    @Test
    void supportsRightClickDragToggleJitterResetAndParameterValidation() {
        assertThrows(IllegalArgumentException.class, () -> new DwellClickController(0.29, 15.0f, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new DwellClickController(2.51, 15.0f, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new DwellClickController(0.8, 11.9f, 0.5));
        assertThrows(IllegalArgumentException.class, () -> new DwellClickController(0.8, 40.1f, 0.5));

        DwellClickController dwell = new DwellClickController(0.4, 15.0f, 0.2);
        dwell.setMode(DwellClickController.DwellMode.RIGHT_CLICK);
        dwell.update(100.0f, 100.0f, 0.25, 1L);
        // Bewegung außerhalb 15 px setzt Verweil-Timer zurück
        assertTrue(dwell.update(120.0f, 100.0f, 0.25, 2L).isEmpty());
        assertTrue(dwell.dwellProgress() < 0.1);

        Optional<DwellClickController.PointerClick> rightClick = dwell.update(122.0f, 100.0f, 0.4, 3L);
        assertTrue(rightClick.isPresent());
        assertEquals(DwellClickController.ClickKind.RIGHT_CLICK, rightClick.get().kind());
        assertEquals(GLFW.GLFW_MOUSE_BUTTON_RIGHT, rightClick.get().button());

        // Drag-Modus: Erstauslösung startet Drag, nach Verlassen + Cooldown beendet Zweitauslösung Drag
        dwell.reset();
        dwell.setMode(DwellClickController.DwellMode.DRAG);
        Optional<DwellClickController.PointerClick> dragStart = dwell.update(200.0f, 200.0f, 0.4, 10L);
        assertTrue(dragStart.isPresent());
        assertEquals(DwellClickController.ClickKind.DRAG_START, dragStart.get().kind());
        assertTrue(dwell.isDragging());

        // Cooldown ablaufen lassen & Radius verlassen
        dwell.update(260.0f, 200.0f, 0.25, 20L);
        Optional<DwellClickController.PointerClick> dragEnd = dwell.update(260.0f, 200.0f, 0.4, 30L);
        assertTrue(dragEnd.isPresent());
        assertEquals(DwellClickController.ClickKind.DRAG_END, dragEnd.get().kind());
        assertFalse(dwell.isDragging());
    }
}
