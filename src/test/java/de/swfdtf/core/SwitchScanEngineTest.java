package de.swfdtf.core;

import de.swfdtf.core.SwitchScanEngine.Config;
import de.swfdtf.core.SwitchScanEngine.FocusGraph;
import de.swfdtf.core.SwitchScanEngine.PositionedTarget;
import de.swfdtf.core.SwitchScanEngine.ScanMode;
import de.swfdtf.core.SwitchScanEngine.ScanRow;
import de.swfdtf.core.SwitchScanEngine.ScanStepResult;
import de.swfdtf.core.SwitchScanEngine.ScanStrategy;
import de.swfdtf.core.SwitchScanEngine.ScanTarget;
import de.swfdtf.core.SwitchScanEngine.State;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.SaveLoadScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link SwitchScanEngine} inkl. komplettem {@link ChoiceMenuScreen}- und
 * {@link SaveLoadScreen}-Durchlauf über ein einziges binäres Switch-Signal ({@code #2438}).
 */
class SwitchScanEngineTest {

    private static final String SCRIPT = """
            define lena = Character("Lena", color="#58a6ff")

            label start:
                $ blocked = false
                lena "Line one."
                menu "Choose":
                    "First choice" -> jump branch_a
                    "Locked choice" if blocked disabled -> jump branch_a
                    "Target choice" -> jump branch_b
                return

            label branch_a:
                lena "Reached branch A."
                return

            label branch_b:
                lena "Reached branch B."
                return
            """;

    private static ScriptSession createSession(Path projectDir) throws Exception {
        Files.writeString(projectDir.resolve("main.vjava"), SCRIPT);
        ProjectDescriptor desc = new ProjectDescriptor(
                "SwitchScanTest", "1.0.0", "SWFDTF",
                "2D", 1920, 1080, "start", "deutsch", "ADV", "SwitchScan", ""
        );
        ProjectDescriptor.save(projectDir, desc);
        VJavaAst.ProjectAst project = ProjectScanner.scan(projectDir);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(projectDir).headless(true).build());
        api.setProjectDescriptor(desc);
        return new ScriptSession(project, api);
    }

    private static FocusGraph extractFocusableGraph(Screen screen) {
        screen.layout(1920.0f, 1080.0f);
        List<PositionedTarget> targets = new ArrayList<>();
        collectButtons(screen.getRoot(), targets);
        return FocusGraph.fromPositioned(targets, 12.0f);
    }

    private static void collectButtons(UiNode node, List<PositionedTarget> out) {
        if (node == null || !node.isVisible()) {
            return;
        }
        if (node instanceof TextButton btn && btn.isFocusable()) {
            String id = btn.getId().isBlank() ? btn.getText() + "#" + out.size() : btn.getId();
            out.add(new PositionedTarget(
                    id,
                    btn.getText(),
                    btn.getBounds().x(),
                    btn.getBounds().y(),
                    btn.isEnabled(),
                    btn::click));
        }
        for (UiNode child : node.getChildren()) {
            collectButtons(child, out);
        }
    }

    private static ScanStepResult pulseBinarySwitch(SwitchScanEngine engine, double interval) {
        ScanStepResult pressed = engine.update(0.05, true);
        engine.update(0.05, false);
        // Sicherstellen, dass verbleibende Zeit vor weiteren Schritten sauber eingehalten wird
        assertTrue(interval > 0.0);
        return pressed;
    }

    private static void scanToTargetIdAndActivate(SwitchScanEngine engine, String targetId, double interval) {
        // Matrix-Scan: erst Zeilen durchlaufen, bis eine Zeile das Ziel enthält
        for (int step = 0; step < 30; step++) {
            if (engine.state() == State.SCANNING_ROWS) {
                ScanRow row = engine.highlightedRow();
                if (row != null && row.items().stream().anyMatch(t -> targetId.equals(t.id()))) {
                    ScanStepResult selected = pulseBinarySwitch(engine, interval);
                    if (selected.activatedTarget() != null) {
                        assertEquals(targetId, selected.activatedTarget().id());
                        return;
                    }
                    break;
                }
            } else if (engine.state() == State.SCANNING_ITEMS) {
                break;
            }
            engine.update(interval, false);
        }

        // Element-Scan innerhalb der gewählten Zeile (oder linear)
        for (int step = 0; step < 30; step++) {
            ScanTarget target = engine.highlightedTarget();
            if (target != null && targetId.equals(target.id())) {
                ScanStepResult activated = pulseBinarySwitch(engine, interval);
                assertNotNull(activated.activatedTarget());
                assertEquals(targetId, activated.activatedTarget().id());
                return;
            }
            engine.update(interval, false);
        }
        throw new AssertionError("Ziel nicht per Switch-Scan erreicht: " + targetId);
    }

    @Test
    void choiceMenuScreenFullFlowWithSingleBinarySwitch(@TempDir Path projectDir) throws Exception {
        ScriptSession session = createSession(projectDir);
        ScreenManager sm = new ScreenManager();
        ChoiceMenuScreen choiceMenu = new ChoiceMenuScreen(session);
        sm.registerScreen(choiceMenu);

        session.start("start");
        session.advance();
        assertEquals(ScriptRuntime.Status.WAITING_MENU, session.getRuntime().getStatus());
        sm.showScreen(choiceMenu);

        // Zwei aktivierte Optionen (deaktivierte Option in der Mitte wird übersprungen)
        FocusGraph graph = extractFocusableGraph(choiceMenu);
        assertEquals(2, graph.rows().size());

        double interval = 0.5;
        SwitchScanEngine engine = new SwitchScanEngine(Config.builder()
                .mode(ScanMode.SINGLE_SWITCH_AUTO)
                .strategy(ScanStrategy.LINEAR)
                .scanIntervalSeconds(interval)
                .loopLimit(3)
                .pauseSlotEnabled(true)
                .build());
        engine.setGraph(graph);

        // Mit nur einem binären Signal: warte bis "Target choice" markiert ist, dann Switch drücken
        assertEquals("First choice", engine.highlightedTarget().label());
        engine.update(interval, false);
        assertEquals("Target choice", engine.highlightedTarget().label());

        ScanStepResult result = pulseBinarySwitch(engine, interval);
        assertNotNull(result.activatedTarget());
        assertEquals("Target choice", result.activatedTarget().label());
        assertEquals("Reached branch B.", session.getRuntime().getActiveDialogue().interpolatedText());
        assertNull(session.getRuntime().getActiveMenu());
    }

    @Test
    void saveLoadScreenSaveAndLoadFlowWithSingleBinarySwitch(@TempDir Path projectDir) throws Exception {
        ScriptSession session = createSession(projectDir);
        ScreenManager sm = new ScreenManager();
        SaveLoadScreen saveLoad = new SaveLoadScreen(session, sm);
        sm.registerScreen(saveLoad);

        session.start("start");
        assertEquals("Line one.", session.getRuntime().getActiveDialogue().interpolatedText());

        // 1. Save-Modus: über Zeilen-Spalten-Matrix-Scan in slot_1 speichern
        saveLoad.setMode(SaveLoadScreen.Mode.SAVE);
        sm.showScreen(saveLoad);
        saveLoad.getVisibleCards().get(0).getActionButton().setId("save_slot_1");

        double interval = 0.5;
        SwitchScanEngine engine = new SwitchScanEngine(Config.builder()
                .mode(ScanMode.SINGLE_SWITCH_AUTO)
                .strategy(ScanStrategy.ROW_COLUMN_MATRIX)
                .scanIntervalSeconds(interval)
                .loopLimit(3)
                .pauseSlotEnabled(true)
                .build());

        FocusGraph saveGraph = extractFocusableGraph(saveLoad);
        assertTrue(saveGraph.rows().size() >= 3);
        engine.setGraph(saveGraph);

        // Per ein-binärem-Switch Zeilen-Spalten-Scan den Action-Button von slot_1 ansteuern
        for (int i = 0; i < 40; i++) {
            ScanRow row = engine.highlightedRow();
            if (row != null && row.items().stream().anyMatch(t -> "save_slot_1".equals(t.id()))) {
                pulseBinarySwitch(engine, interval);
                break;
            }
            engine.update(interval, false);
        }
        assertEquals(State.SCANNING_ITEMS, engine.state());
        for (int i = 0; i < 40; i++) {
            ScanTarget target = engine.highlightedTarget();
            if (target != null && "save_slot_1".equals(target.id())) {
                pulseBinarySwitch(engine, interval);
                break;
            }
            engine.update(interval, false);
        }

        assertTrue(session.getSaveManager().slotExists("slot_1"), "slot_1 muss per Switch gespeichert sein");
        assertTrue(saveLoad.getVisibleCards().get(0).isOccupied());

        // 2. Spielzustand weiterschalten und anschließend im LOAD-Modus slot_1 per Switch wieder laden
        session.advance();
        assertEquals(ScriptRuntime.Status.WAITING_MENU, session.getRuntime().getStatus());

        saveLoad.setMode(SaveLoadScreen.Mode.LOAD);
        saveLoad.getVisibleCards().get(0).getActionButton().setId("load_slot_1");
        engine.setGraph(extractFocusableGraph(saveLoad));

        scanToTargetIdAndActivate(engine, "load_slot_1", interval);
        assertFalse(saveLoad.isVisible(), "Laden über SaveLoadScreen schließt den Screen");
        assertEquals("Line one.", session.getRuntime().getActiveDialogue().interpolatedText());
    }

    @Test
    void supportsTwoSwitchStepSelectLoopLimitAndPauseSlot() {
        AtomicInteger hits = new AtomicInteger();
        FocusGraph graph = FocusGraph.matrix(List.of(
                new ScanRow("r0", List.of(
                        new ScanTarget("a", "A", 0, 0, true, hits::incrementAndGet),
                        new ScanTarget("b", "B", 0, 1, true, hits::incrementAndGet))),
                new ScanRow("r1", List.of(
                        new ScanTarget("c", "C", 1, 0, true, hits::incrementAndGet)))));

        // Zwei-Taster-Modus (Step + Select) + Pause-Slot in Spaltenebene (zurück zu Zeilen) & Zeilenebene (Pause)
        SwitchScanEngine twoSwitch = new SwitchScanEngine(Config.builder()
                .mode(ScanMode.TWO_SWITCH_STEP_SELECT)
                .strategy(ScanStrategy.ROW_COLUMN_MATRIX)
                .loopLimit(2)
                .pauseSlotEnabled(true)
                .debounceSeconds(0.0)
                .build());
        twoSwitch.setGraph(graph);

        assertEquals(State.SCANNING_ROWS, twoSwitch.state());
        twoSwitch.update(0.1, false, true); // Row 0 auswählen -> Spaltenscan
        assertEquals(State.SCANNING_ITEMS, twoSwitch.state());
        twoSwitch.update(0.1, true, false); // Step -> B
        twoSwitch.update(0.1, false, false);
        assertEquals("B", twoSwitch.highlightedTarget().label());
        twoSwitch.update(0.1, true, false); // Step -> Pause/Back-Slot der Zeile
        twoSwitch.update(0.1, false, false);
        assertTrue(twoSwitch.isOnPauseSlot());
        twoSwitch.update(0.1, false, true); // Select auf Back-Slot -> zurück zu SCANNING_ROWS
        twoSwitch.update(0.1, false, false);
        assertEquals(State.SCANNING_ROWS, twoSwitch.state());

        // Step bis zum Root-Pause-Slot (Row 0 -> Row 1 -> Pause)
        twoSwitch.update(0.1, true, false);
        twoSwitch.update(0.1, false, false);
        twoSwitch.update(0.1, true, false);
        twoSwitch.update(0.1, false, false);
        assertTrue(twoSwitch.isOnPauseSlot());
        twoSwitch.update(0.1, false, true); // Pause aktivieren
        twoSwitch.update(0.1, false, false);
        assertEquals(State.PAUSED, twoSwitch.state());
        twoSwitch.update(0.1, false, true); // Aufwecken
        assertEquals(State.SCANNING_ROWS, twoSwitch.state());

        // Loop-Limit im Auto-Scan: nach 2 vollen Durchläufen ohne Eingabe -> IDLE, Taster weckt wieder
        SwitchScanEngine auto = new SwitchScanEngine(Config.builder()
                .mode(ScanMode.SINGLE_SWITCH_AUTO)
                .strategy(ScanStrategy.LINEAR)
                .scanIntervalSeconds(0.25)
                .loopLimit(2)
                .pauseSlotEnabled(false)
                .build());
        auto.setGraph(FocusGraph.linear(List.of(
                new ScanTarget("x", "X", 0, 0, true, hits::incrementAndGet),
                new ScanTarget("y", "Y", 0, 1, true, hits::incrementAndGet))));
        for (int i = 0; i < 4; i++) {
            auto.update(0.25, false);
        }
        assertEquals(State.IDLE, auto.state());
        auto.update(0.05, true); // Wecken
        assertEquals(State.SCANNING_ITEMS, auto.state());
        assertEquals("X", auto.highlightedTarget().label());
    }
}
