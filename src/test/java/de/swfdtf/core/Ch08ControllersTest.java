package de.swfdtf.core;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 8: Controller-Funktionen, Profile, Eingabehilfen und Bewegungen. */
class Ch08ControllersTest {

    /** {@code #2455}: Wisch nach oben öffnet die belegte Ansicht. */
    @Test
    void touchpadSwipeUp() {
        byte[] block = {0x05, (byte) 0x80, (byte) 0x13, 0x2A};
        assertEquals(new DualSenseTouchpadMapper.Contact(true, 5, 0x380, 0x2A1),
                DualSenseTouchpadMapper.decode(block, 0));
        DualSenseTouchpadMapper touchpad = new DualSenseTouchpadMapper();
        touchpad.bind(DualSenseTouchpadMapper.Swipe.UP, "HistoryLogScreen");
        touchpad.update(new DualSenseTouchpadMapper.Contact(true, 1, 900, 800), 0);
        touchpad.update(new DualSenseTouchpadMapper.Contact(true, 1, 920, 300), 100);
        assertEquals("HistoryLogScreen",
                touchpad.update(new DualSenseTouchpadMapper.Contact(false, 1, 0, 0), 120).orElseThrow());
        assertTrue(DualSenseTouchpadMapper.isLeftZone(new DualSenseTouchpadMapper.Contact(true, 0, 100, 0)));
    }

    /** {@code #2456}: Sprecherfarbe #E53935 erscheint nach Helligkeit gedimmt. */
    @Test
    void lightbarFollowsSpeakerColour() {
        DualSenseLightController lights = new DualSenseLightController();
        lights.setSpeakerColor("#E53935");
        lights.setBrightness(0.5f);
        assertArrayEquals(new int[] {115, 29, 27}, lights.lightbarRgb(0));
        lights.setPlayerSlot(2);
        assertEquals(0b01010, lights.playerLeds());
    }

    /** {@code #2457}: eingespielter Nullpunktfehler ist nach 2 s Stillstand ausgeglichen. */
    @Test
    void gyroBiasIsCalibratedAtRest() {
        GyroCalibrator calibrator = new GyroCalibrator();
        Random random = new Random(7);
        Vector3f bias = new Vector3f(0.04f, -0.02f, 0.01f);
        Vector3f out = null;
        for (int i = 0; i < 500; i++) {
            Vector3f raw = new Vector3f(bias).add((float) (random.nextGaussian() * 0.0005),
                    (float) (random.nextGaussian() * 0.0005), (float) (random.nextGaussian() * 0.0005));
            out = calibrator.process("pad", raw, 0.004);
        }
        assertTrue(calibrator.bias("pad").distance(bias) < 0.001f);
        assertTrue(out.length() < 0.003f);
        for (int i = 0; i < 500; i++) {
            calibrator.process("pad", new Vector3f(i % 2, 0, 0), 0.004);
        }
        assertTrue(calibrator.bias("pad").distance(bias) < 0.001f, "Bewegung ändert nichts");
    }

    /** {@code #2470}: Wisch rollt abklingend bis unter 1 px je Tick. */
    @Test
    void trackballKeepsRolling() {
        TrackballEmulator ball = new TrackballEmulator(0.92f);
        ball.drag(40, 0);
        ball.lift();
        float previous = 40;
        int ticks = 0;
        for (float step = ball.tick().x(); step > 0; step = ball.tick().x()) {
            assertTrue(step < previous && step >= 1.0f);
            previous = step;
            ticks++;
        }
        assertTrue(ticks > 30);
        assertTrue(ball.drainHapticTicks() > 0);
    }

    /** {@code #2479}: nur bekannte Felder werden übernommen, andere Versionen abgelehnt. */
    @Test
    void profileRoundTrip() {
        InputProfile base = new InputProfile("v2", Map.of("Jump", 32), 0.2f, 0.15f, "LINEAR", "default",
                Map.of("toggle", false));
        InputProfile changed = new InputProfile("v2", Map.of("Jump", 74), 0.3f, 0.5f, "CUBIC", "left",
                Map.of("toggle", true));
        assertEquals(changed, base.importJson(changed.toJson()));
        InputProfile partial = base.importJson("{\"version\":\"v2\",\"deadzone\":0.4,\"virus\":1}");
        assertEquals(0.4f, partial.deadzone());
        assertEquals(base.bindings(), partial.bindings());
        assertThrows(IllegalArgumentException.class, () -> base.importJson("{\"version\":\"v1\"}"));
        assertThrows(IllegalArgumentException.class, () -> base.importJson("[]"));
    }

    /** {@code #2498}: zehn Buchstaben mit höchstens 16 Tastendrücken. */
    @Test
    void tenLetterNameWithFewPresses() {
        PredictiveNameInput input = new PredictiveNameInput(List.of("Alexander", "Alexandria", "Bernadette"));
        int presses = 0;
        for (char letter : "Alexandria".toCharArray()) {
            if (input.suggestions().contains("Alexandria")) {
                break;
            }
            input.pressGroup(PredictiveNameInput.groupOf(letter));
            presses++;
        }
        input.accept(input.suggestions().indexOf("Alexandria"));
        presses++;
        assertEquals("Alexandria", input.text());
        assertTrue(presses <= 16, presses + " Anschläge");
        input.handleButton(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER);
        assertEquals("Alexandri", input.text());
    }

    /** {@code #2517}: sieben Oktanten in 320 ms sind ein 360er, ein Hin und Her nicht. */
    @Test
    void circleWithSevenOctants() {
        CircularMotionSolver solver = new CircularMotionSolver(1, 500);
        int[] motion = {2, 3, 6, 9, 8, 7, 4};
        int hits = 0;
        for (int i = 0; i < motion.length; i++) {
            hits += solver.update(motion[i], i * 53L) ? 1 : 0;
        }
        assertEquals(1, hits);
        CircularMotionSolver wiggle = new CircularMotionSolver(1, 500);
        for (int i = 0; i < 30; i++) {
            assertFalse(wiggle.update(i % 2 == 0 ? 6 : 3, i * 10L));
        }
    }

    /** {@code #2518}: 45 Ticks laden reichen, 44 nicht. */
    @Test
    void chargeWithGraceWindow() {
        assertTrue(dash(45));
        assertFalse(dash(44));
    }

    private static boolean dash(int chargeTicks) {
        ChargeComboTracker tracker = new ChargeComboTracker(45, 10);
        for (int i = 0; i < chargeTicks; i++) {
            tracker.tick(true, false, false);
        }
        for (int i = 0; i < 9; i++) {
            tracker.tick(false, false, false);
        }
        return tracker.tick(false, true, true);
    }

    /** {@code #2519}: 6-2-3-6 + Schlag ist ein DP, mit Lockout ein Feuerball. */
    @Test
    void dragonPunchOutranksFireball() {
        for (boolean lockout : new boolean[] {false, true}) {
            MotionInputMatcher matcher = new MotionInputMatcher()
                    .register(MotionInputMatcher.MotionSpec.quarterCircleForward("QCF", "P"))
                    .register(MotionInputMatcher.MotionSpec.dragonPunch("DP", "P"));
            matcher.setLockout("DP", lockout);
            int[] motion = {6, 2, 3, 6};
            String found = null;
            for (int i = 0; i < motion.length; i++) {
                var match = matcher.record(motion[i], i == 3 ? "P" : null, i * 16_000_000L);
                found = match.map(MotionInputMatcher.Match::motionName).orElse(found);
            }
            assertEquals(lockout ? "QCF" : "DP", found);
        }
    }

    /** {@code #2530}: ein nur bis 0,86 reichender Stick erreicht in acht Richtungen 1,0. */
    @Test
    void wornStickReachesFullGate() {
        StickGateCalibration calibration = new StickGateCalibration(-0.86f, 0.86f, -0.86f, 0.86f);
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i;
            var out = calibration.apply((float) (0.86 * Math.cos(angle)), (float) (0.86 * Math.sin(angle)));
            assertEquals(1.0, Math.hypot(out.x(), out.y()), 1e-5);
        }
    }

    /** {@code #2532}: bei 30° Breite ist 20° rechts und 30° oben rechts. */
    @Test
    void stickToDpadOverlap() {
        StickToDpad dpad = new StickToDpad(30, 0.5f);
        assertEquals(6, dpad.toNumpad((float) Math.cos(Math.toRadians(20)), (float) Math.sin(Math.toRadians(20))));
        assertEquals(9, dpad.toNumpad((float) Math.cos(Math.toRadians(30)), (float) Math.sin(Math.toRadians(30))));
        assertEquals(8, new StickToDpad(0, 0.5f).toNumpad(0.6f, 0.7f));
    }

    /** {@code #2533}: fünf Preller in 10 s ergeben 35 ms. */
    @Test
    void bounceSuggestion() {
        BounceTelemetry telemetry = new BounceTelemetry();
        OptionalInt suggestion = OptionalInt.empty();
        for (int i = 0; i < 5; i++) {
            telemetry.press(1, i * 1000L);
            assertTrue(suggestion.isEmpty());
            suggestion = telemetry.press(1, i * 1000L + 24);
        }
        assertEquals(OptionalInt.of(35), suggestion);
    }

    /** {@code #2535} und {@code #2537}: kurzer Druck bleibt wirkungslos, Gehaltenes springt nicht. */
    @Test
    void holdGuardAndResumeLatch() {
        HoldToTrigger quickLoad = new HoldToTrigger();
        assertFalse(quickLoad.update(true, 0));
        assertFalse(quickLoad.update(true, 150));
        assertFalse(quickLoad.update(false, 160));
        quickLoad.update(true, 1000);
        assertTrue(quickLoad.update(true, 1400));
        assertFalse(quickLoad.update(true, 1500));

        ActionLatch latch = new ActionLatch();
        latch.onResume(Set.of("jump"));
        assertFalse(latch.filter("jump", true));
        assertFalse(latch.filter("jump", false));
        assertTrue(latch.filter("jump", true));
    }

    /** {@code #2540}: nach 12 s Volllast höchstens 0,65, nach einer Pause wieder frei. */
    @Test
    void rumbleIsThrottledAfterTwelveSeconds() {
        RumbleThermalGuard guard = new RumbleThermalGuard();
        float out = 1;
        for (int i = 0; i < 120; i++) {
            out = guard.apply(1.0f, 0.1);
        }
        assertTrue(out <= 0.65f);
        guard.apply(0.0f, 30);
        assertEquals(1.0f, guard.apply(1.0f, 0.1));
    }

    /** {@code #2546}: nach Q steht U vorn. */
    @Test
    void scanOrderPredictsNextLetter() {
        PredictiveScanOrder order = new PredictiveScanOrder(List.of("Quelle", "Quark", "Qatar"));
        assertEquals('U', order.order('q').get(0));
        assertEquals(26, order.order('q').size());
    }

    /** {@code #2549}: zehn Anschläge durch 1,5 s Halten. */
    @Test
    void holdingPassesTheMashEvent() {
        RhythmAssist assist = new RhythmAssist(10);
        for (int i = 0; i < 14; i++) {
            assist.update(true, 0.1);
        }
        assertFalse(assist.isPassed());
        assertEquals(10, assist.update(true, 0.1));
        assertTrue(assist.isPassed());
    }

    /** {@code #2560}: drei Sekunden Akkord feuern einmal, nur im Kiosk. */
    @Test
    void kioskResetNeedsThreeSeconds() {
        EngineEventBus bus = new EngineEventBus();
        List<KioskResetEvent> events = new ArrayList<>();
        bus.subscribe(KioskResetEvent.class, events::add);
        KioskResetCombo combo = new KioskResetCombo(bus, true);
        for (long t = 0; t < 3000; t += 100) {
            combo.update(button -> true, t);
        }
        assertTrue(events.isEmpty());
        combo.update(button -> true, 3000);
        combo.update(button -> true, 4000);
        assertEquals(1, events.size());
        KioskResetCombo normal = new KioskResetCombo(bus, false);
        normal.update(button -> true, 0);
        normal.update(button -> true, 5000);
        assertEquals(1, events.size());
    }

    /** {@code #2561}: 180 ms wird ignoriert, 420 ms wählt aus. */
    @Test
    void voluntaryBlinkSelects() {
        BlinkSwitchAdapter blink = new BlinkSwitchAdapter();
        AccessibilityInputBus bus = new AccessibilityInputBus().register(blink);
        InputManager input = new InputManager();
        blink.blink(180);
        bus.pump(input);
        assertTrue(bus.history().isEmpty());
        blink.blink(420);
        bus.pump(input);
        assertEquals(AccessibilityInputBus.VirtualAction.CONFIRM, bus.history().get(0).action());
    }
}
