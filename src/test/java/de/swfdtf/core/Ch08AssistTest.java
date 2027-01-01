package de.swfdtf.core;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 8: Assistenzfunktionen, Konfliktdialog und Turniermodus. */
class Ch08AssistTest {

    /** {@code #2476}: Kippen bewegt den Zeiger, Zentriertaste setzt ihn zurück. */
    @Test
    void gyroPointerMovesAndRecentres() {
        GyroPointer pointer = new GyroPointer(1920, 1080, 1000);
        pointer.move(0.1f, 0.1f);
        assertEquals(1060.0f, pointer.position().x(), 1e-3f);
        assertEquals(440.0f, pointer.position().y(), 1e-3f);
        pointer.move(10.0f, -10.0f);
        assertEquals(1920.0f, pointer.position().x());
        assertEquals(1080.0f, pointer.position().y());
        pointer.recenter();
        assertEquals(960.0f, pointer.position().x());
    }

    /** {@code #2477}: 0,6 bremst auf Zielen um 60 %, im Wettbewerb nicht. */
    @Test
    void aimAssistSlowsOnTargetsOnly() {
        List<Rect2f> targets = List.of(new Rect2f(100, 100, 50, 50));
        AimAssist assist = new AimAssist(0.6f, false);
        assertEquals(4.0f, assist.slow(10, 120, 120, targets), 1e-5f);
        assertEquals(10.0f, assist.slow(10, 300, 300, targets));
        assertEquals(125.0f, assist.snap(140, 140, 40, targets).orElseThrow().x());
        AimAssist ranked = new AimAssist(0.6f, true);
        assertEquals(10.0f, ranked.slow(10, 120, 120, targets));
        assertTrue(ranked.snap(140, 140, 40, targets).isEmpty());
    }

    /** {@code #2478}: 1,0 s wird bei halbem Tempo zu 2,0 s. */
    @Test
    void qteTimeDilation() {
        assertEquals(2.0, QteAssist.HALF_SPEED.timeLimit(1.0));
        assertEquals(4.0, QteAssist.QUARTER_SPEED.timeLimit(1.0));
        assertTrue(QteAssist.AUTO_PASS.passesOnTimeout());
        assertFalse(QteAssist.NORMAL.passesOnTimeout());
    }

    /** {@code #2491}: Tippen schaltet um, Halten löst beim Loslassen. */
    @Test
    void tapTogglesAndHoldReleases() {
        StickyToggle aim = new StickyToggle();
        assertTrue(aim.update(true, 0));
        assertTrue(aim.update(false, 100), "Tippen bleibt an");
        assertTrue(aim.update(true, 1000));
        assertFalse(aim.update(false, 1100), "zweites Tippen schaltet aus");
        assertTrue(aim.update(true, 2000));
        assertTrue(aim.update(true, 2500));
        assertFalse(aim.update(false, 2600), "Halten endet beim Loslassen");
    }

    /** {@code #2500}: Kollision im selben Set nennt die Aktion; Tauschen, Doppeln, Abbrechen. */
    @Test
    void conflictDialogSwapsDuplicatesOrCancels() {
        InputActionSet set = InputActionSet.builder("gameplay").bind("Jump", "key:32").bind("Dash", "key:1").build();
        List<InputActionSet> sets = List.of(set);
        assertTrue(BindingConflictDialogModel.check(sets, "gameplay", "Jump", "key:2").isEmpty());
        BindingConflictDialogModel model =
                BindingConflictDialogModel.check(sets, "gameplay", "Jump", "key:1").orElseThrow();
        assertEquals("Jump", model.action());
        assertEquals(List.of(new BindingConflictDialogModel.Conflict("gameplay", "Dash")), model.conflicts());

        var swapped = model.apply(sets, BindingConflictDialogModel.Choice.SWAP).get(0);
        assertEquals(List.of("key:1"), swapped.bindings().get("Jump"));
        assertEquals(List.of("key:32"), swapped.bindings().get("Dash"));
        var doubled = model.apply(sets, BindingConflictDialogModel.Choice.DUPLICATE).get(0);
        assertEquals(List.of("key:1"), doubled.bindings().get("Dash"));
        assertEquals(sets, model.apply(sets, BindingConflictDialogModel.Choice.CANCEL));
    }

    /** Neubelegen einer Geräteart lässt die andere stehen; eine schon vorhandene Taste geht nicht zurück. */
    @Test
    void rebindingKeepsOtherDevices() {
        InputActionSet set = InputActionSet.builder("g").bind("Jump", "key:32", "pad:0").bind("Dash", "pad:1").build();
        List<InputActionSet> sets = List.of(set);
        var swapped = BindingConflictDialogModel.check(sets, "g", "Jump", "pad:1").orElseThrow()
                .apply(sets, BindingConflictDialogModel.Choice.SWAP).get(0);
        assertEquals(List.of("key:32", "pad:1"), swapped.bindings().get("Jump"));
        assertEquals(List.of("pad:0"), swapped.bindings().get("Dash"));

        List<InputActionSet> shared = List.of(
                InputActionSet.builder("g").bind("Jump", "key:1").bind("Dash", "key:1").build());
        var resolved = BindingConflictDialogModel.check(shared, "g", "Jump", "key:1").orElseThrow()
                .apply(shared, BindingConflictDialogModel.Choice.SWAP).get(0);
        assertEquals(List.of("key:1"), resolved.bindings().get("Jump"));
        assertFalse(resolved.bindings().containsKey("Dash"));
    }

    /** Ungültige Sensor- und Kamerawerte verderben nichts. */
    @Test
    void invalidNumbersAreIgnored() {
        GyroPointer pointer = new GyroPointer(100, 100, 10);
        pointer.move(Float.NaN, 0);
        assertEquals(50.0f, pointer.position().x());
        assertThrows(IllegalArgumentException.class, () -> new FovSensitivity(0, 1, 1, 1));
        assertTrue(Float.isFinite(new FovSensitivity(90, 1, 1, 1).scale(1, FovSensitivity.Mode.HIP_FIRE, 180)));
        assertEquals(0.0f, new WheelPedalNormalizer.Pedal(0, 1).normalize(Float.NaN));
    }

    /** {@code #2501}: von 0 auf 100 % in kleinen Schritten genau zehn Impulse. */
    @Test
    void oneMicroTickPerSliderNotch() {
        List<Object> ticks = new ArrayList<>();
        MicroHaptics haptics = new MicroHaptics(ticks::add);
        for (int i = 0; i < 100; i++) {
            haptics.sliderMoved(i / 100.0f, (i + 1) / 100.0f);
        }
        assertEquals(10, ticks.size());
        haptics.sliderMoved(0.55f, 0.56f);
        assertEquals(10, ticks.size());
        double ms = MicroHaptics.MICRO_TICK.durationSec() * 1000;
        assertTrue(ms >= 8 && ms <= 15 && MicroHaptics.MICRO_TICK.highFreqMotor() <= 0.3f);
    }

    /** {@code #2506}: im Fenster gepuffert, danach sofort, spätestens nach 2 s. */
    @Test
    void autoSaveWaitsForTheInputWindow() {
        AutoSaveSafetyLock lock = new AutoSaveSafetyLock();
        int[] saves = {0};
        lock.setCriticalInputWindow(true);
        lock.request(() -> saves[0]++, 0);
        lock.update(1999);
        assertEquals(0, saves[0]);
        lock.setCriticalInputWindow(false);
        assertEquals(1, saves[0]);
        lock.setCriticalInputWindow(true);
        lock.request(() -> saves[0]++, 5000);
        lock.update(7000);
        assertEquals(2, saves[0]);
    }

    /** {@code #2510}: Makros abgelehnt, Regel-Hash steht im Replay. */
    @Test
    void tournamentRulesRejectMacrosAndMarkTheReplay() {
        var rules = InputFairnessGuard.TournamentRuleset.STRICT;
        InputFairnessGuard guard = new InputFairnessGuard(rules);
        AccessibilityMacro macro = new AccessibilityMacro("m", List.of());
        AccessibilityInputBus bus = new AccessibilityInputBus();
        bus.setFairnessGuard(guard);
        assertThrows(IllegalStateException.class, () -> bus.register(macro));
        AccessibilityInputBus earlier = new AccessibilityInputBus().register(macro);
        earlier.setFairnessGuard(guard);
        assertTrue(earlier.sources().isEmpty());
        assertEquals(SimultaneousOppositeCardinalFilter.Mode.NEUTRAL,
                guard.socdMode(SimultaneousOppositeCardinalFilter.Mode.UP_PRIORITY));

        InputReplayStream replay = new InputReplayStream(1);
        guard.writeHeader(replay);
        var header = InputReplayStream.fromBytes(replay.toBytes()).events().get(0);
        assertEquals(InputReplayStream.Kind.RULESET, header.kind());
        assertEquals(rules.hash(), header.value());
    }
}
