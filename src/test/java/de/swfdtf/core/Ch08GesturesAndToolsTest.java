package de.swfdtf.core;

import de.swfdtf.math.Rect2f;
import org.joml.Vector2f;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch08GesturesAndToolsTest {

    private static TouchGestureRecognizer.TouchPoint touch(long id, TouchGestureRecognizer.PointerPhase phase,
            float x, long millis) {
        return new TouchGestureRecognizer.TouchPoint(id, phase, x, 100, millis * 1_000_000L);
    }

    @Test
    void twoFingerTapGoesBackOnlyWhenSimultaneousAndStill() {
        int[] backs = {0};
        TwoFingerTapBack gesture = new TwoFingerTapBack(() -> backs[0]++);
        var down = TouchGestureRecognizer.PointerPhase.DOWN;
        var up = TouchGestureRecognizer.PointerPhase.UP;
        gesture.handle(touch(1, down, 100, 0));
        gesture.handle(touch(2, down, 300, 30));
        gesture.handle(touch(1, up, 105, 90));
        gesture.handle(touch(2, up, 300, 100));
        assertEquals(1, backs[0]);
        gesture.handle(touch(1, down, 100, 1000));
        gesture.handle(touch(2, down, 300, 1060));
        gesture.handle(touch(1, up, 100, 1090));
        gesture.handle(touch(2, up, 300, 1100));
        gesture.handle(touch(1, down, 100, 2000));
        gesture.handle(touch(2, down, 300, 2010));
        gesture.handle(touch(1, up, 130, 2050));
        gesture.handle(touch(2, up, 300, 2060));
        assertEquals(1, backs[0]);
    }

    @Test
    void sprintEndsAfterForwardIsReleasedLongerThanGrace() {
        SprintLatch sprint = new SprintLatch();
        assertTrue(sprint.update(true, true, 0.016));
        assertTrue(sprint.update(false, false, 0.100));
        assertTrue(sprint.update(true, false, 0.016));
        sprint.update(false, false, 0.121);
        assertFalse(sprint.isSprinting());
    }

    @Test
    void zoomKeepsTheWorldPointUnderTheCursor() {
        Vector2f camera = new Vector2f(100, 50);
        Vector2f next = ZoomAnchor.cameraAfterZoom(camera, 1.0f, 2.5f, 800, 450);
        assertEquals(900.0f, next.x + 800 / 2.5f, 0.5f);
        assertEquals(500.0f, next.y + 450 / 2.5f, 0.5f);
    }

    @Test
    void driftAtPointFourteenSuggestsPointEighteen() {
        DriftDetector detector = new DriftDetector();
        double suggestion = 0;
        for (int i = 0; i < 200; i++) {
            suggestion += detector.sample(0.14f, 0).orElse(0);
        }
        assertEquals(0.18, suggestion, 1e-9);
        assertTrue(new DriftDetector().sample(0.9f, 0).isEmpty());
    }

    @Test
    void nibWidthFollowsPressureTimesSineOfAltitude() {
        assertEquals(10.0f * 0.5f * (float) Math.sin(Math.PI / 6),
                CalligraphyNib.width(10, 0.5f, (float) Math.PI / 6), 1e-5f);
    }

    @Test
    void coinPulseAddsCreditAndUnlocksStart() {
        CoinCredit coins = new CoinCredit();
        assertFalse(coins.start());
        coins.coin(true);
        coins.coin(true);
        coins.coin(false);
        assertEquals(1, coins.credits());
        assertTrue(coins.start());
        assertFalse(coins.start());
    }

    @Test
    void autoTimerPausesWhileGazeIsAwayAndResumes() {
        GazeAwayPause pause = new GazeAwayPause();
        for (int i = 0; i < 20; i++) {
            pause.update(true, 0.1);
        }
        assertTrue(pause.isPaused());
        double frozen = pause.autoSeconds();
        pause.update(true, 0.1);
        assertEquals(frozen, pause.autoSeconds());
        pause.update(false, 0.1);
        assertFalse(pause.isPaused());
        assertEquals(frozen + 0.1, pause.autoSeconds(), 1e-9);
    }

    @Test
    void pastedTextLosesBidiControlsAndKeepsNewlines() {
        assertEquals("ab\ncd\ne\tf", PasteSanitizer.clean("a\u202Eb\r\ncd\re\tf\u0007"));
    }

    @Test
    void highFrequencyGainZeroKeepsLowBand() {
        float[] motors = {1.0f, 1.0f};
        new RumbleBandGain(0.8f, 0.0f).apply(motors);
        assertArrayEquals(new float[] {0.8f, 0.0f}, motors);
    }

    @Test
    void fiveFastShiftTapsHintOnce() {
        ShiftTapHint hint = new ShiftTapHint();
        for (int i = 0; i < 4; i++) {
            assertFalse(hint.press(i * 0.3));
        }
        assertTrue(hint.press(1.4));
        assertFalse(hint.press(1.45));
        ShiftTapHint slow = new ShiftTapHint();
        for (int i = 0; i < 20; i++) {
            assertFalse(slow.press(i * 0.5));
        }
    }

    @Test
    void quickTurnReaches180InExactly180Millis() {
        QuickTurn turn = new QuickTurn();
        turn.trigger(0);
        float yaw = 0;
        float previousStep = Float.MAX_VALUE;
        for (int i = 0; i < 18; i++) {
            float next = turn.update(yaw, 0.010);
            assertTrue(next - yaw <= previousStep + 1e-3f, "Ease-Out");
            previousStep = next - yaw;
            assertEquals(i < 17, turn.isTurning());
            yaw = next;
        }
        assertEquals(180.0f, yaw, 1e-3f);
    }

    @Test
    void fullDeflectionAcceleratesAfterQuarterSecond() {
        StickAcceleration acceleration = new StickAcceleration();
        assertEquals(1.0f, acceleration.multiplier(1.0f, 0.2));
        assertEquals(2.2f, acceleration.multiplier(1.0f, 0.06));
        assertEquals(1.0f, acceleration.multiplier(0.4f, 1.0));
    }

    @Test
    void restZoneNeverClicks() {
        DwellClickController dwell = new DwellClickController();
        dwell.setRestZone(new Rect2f(0, 0, 200, 200));
        for (int i = 0; i < 600; i++) {
            assertTrue(dwell.update(100, 100, 1.0 / 60).isEmpty());
        }
        assertEquals(0, dwell.emittedCount());
    }

    @Test
    void threeChoicesLieOnAnArcInTheLowerCorner() {
        var points = ChoiceArcLayout.positions(3, 1920, 1080, 320, true);
        assertEquals(3, points.size());
        for (Vector2f p : points) {
            assertTrue(p.x > 960 && p.x <= 1920 && p.y > 540 && p.y <= 1080, p.toString());
        }
        var left = ChoiceArcLayout.positions(3, 1920, 1080, 320, false);
        assertEquals(1920 - points.get(0).x, left.get(0).x, 1e-3f);
    }

    @Test
    void constantTapStreamIsSuspiciousAndHumanJitterPasses() {
        double[] machine = new double[100];
        double[] human = new double[100];
        Random random = new Random(3);
        for (int i = 1; i < 100; i++) {
            machine[i] = machine[i - 1] + 50.0;
            human[i] = human[i - 1] + 150.0 + random.nextGaussian() * 8.0;
        }
        assertTrue(TapCadenceCheck.isSuspicious(machine));
        assertFalse(TapCadenceCheck.isSuspicious(human));
    }

    @Test
    void anyOfThirtyTwoFieldsNeedsAtMostSixActivations() {
        for (int target = 0; target < 32; target++) {
            BinaryScanner scanner = new BinaryScanner(32);
            while (scanner.confirm() != target) {
                scanner.choose(target >= scanner.middle());
            }
            assertTrue(scanner.activations() <= 6, "Feld " + target);
        }
    }

    @Test
    void secondTriggerStageFiresOnce() {
        TwoStageTrigger trigger = new TwoStageTrigger();
        assertEquals(TwoStageTrigger.Stage.FOCUS, trigger.update(0.45f));
        assertEquals(TwoStageTrigger.Stage.SNAP_FIRE, trigger.update(0.80f));
        assertEquals(TwoStageTrigger.Stage.FOCUS, trigger.update(0.90f));
        assertEquals(TwoStageTrigger.Stage.IDLE, trigger.update(0.05f));
        assertEquals(TwoStageTrigger.Stage.SNAP_FIRE, trigger.update(0.80f));
    }

    @Test
    void wheelStepsOncePerFifteenDegrees() {
        WheelMenuNavigator wheel = new WheelMenuNavigator();
        assertEquals(0, wheel.update(14));
        assertEquals(1, wheel.update(16));
        assertEquals(15.0f, wheel.springCenterDegrees());
        assertEquals(2, wheel.update(46));
        assertEquals(-1, wheel.update(29));
    }

    @Test
    void crossingAnOctagonAxisTicksOnce() {
        OctagonGuide guide = new OctagonGuide();
        assertFalse(guide.update(1, 0.2f));
        assertFalse(guide.update(0.9f, 0.5f));
        assertTrue(guide.update(0.5f, 0.9f));
        assertFalse(guide.update(0.45f, 0.9f));
        guide.setEnabled(false);
        assertFalse(guide.update(1, 0.2f));
    }

    @Test
    void densityGridHasFullHdSize() {
        GazeDensityGrid grid = new GazeDensityGrid();
        for (int i = 0; i < 100; i++) {
            grid.add(960, 540);
        }
        grid.add(-5, 5000);
        float[] cells = grid.export();
        assertEquals(1920 * 1080, cells.length);
        assertEquals(100.0f, cells[540 * 1920 + 960], 1e-2f);
        assertEquals(0.0f, cells[0]);
    }

    @Test
    void midiNoteMapsToActionWithStrength() {
        MidiNoteMapper midi = new MidiNoteMapper();
        midi.map(60, "drum_kick");
        var hit = midi.receive(0x90, 60, 100).orElseThrow();
        assertEquals("drum_kick", hit.action());
        assertEquals(0.787f, hit.strength(), 0.001f);
        assertTrue(midi.receive(0x90, 60, 0).isEmpty());
        assertTrue(midi.receive(0x80, 60, 100).isEmpty());
    }

    @Test
    void oscFloatPacketUpdatesTheAxis() {
        OscAxisInput osc = new OscAxisInput();
        osc.bind("/spot", "spotlight");
        ByteBuffer packet = ByteBuffer.allocate(16);
        packet.put("/spot".getBytes()).position(8);
        packet.put(",f".getBytes()).position(12);
        packet.putFloat(0.75f);
        assertTrue(osc.accept(packet.array()));
        assertEquals(0.75f, osc.value("spotlight"));
        assertFalse(osc.accept(new byte[] {1, 2, 3}));
    }

    @Test
    void lowStaminaStiffensTheRightTrigger() {
        assertEquals(AdaptiveTriggerProfile.feedback(2, 2), StaminaTriggerLink.profileFor(0.5f));
        assertEquals(AdaptiveTriggerProfile.feedback(2, 6), StaminaTriggerLink.profileFor(0.19f));
        StaminaTriggerLink link = new StaminaTriggerLink(new AdaptiveTriggerProfile.Controller());
        assertTrue(link.update(0.5f));
        assertTrue(link.update(0.1f));
        assertFalse(link.update(0.05f));
    }
}
