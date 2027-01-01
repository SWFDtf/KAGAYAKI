package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 8: Geräteachsen, Kontexte, Scrollen und Makros. */
class Ch08DevicesAndContextsTest {

    private static InputActionStack.ControlReader held(String... controls) {
        java.util.Map<String, Float> values = new java.util.HashMap<>();
        for (String control : controls) {
            values.put(control, 1.0f);
        }
        return InputActionStack.ControlReader.of(values);
    }

    /** {@code #2480}: gehaltenes B nach dem Schließen des Menüs löst kein Dodge aus. */
    @Test
    void heldButtonDoesNotLeakIntoGameplay() {
        String b = InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_B);
        InputActionStack stack = new InputActionStack();
        stack.pushSet(InputActionSet.builder("gameplay").bind("Dodge", b).build());
        stack.pushSet(InputActionSet.builder("PauseScreen").bind("Close", b).blocking(true).build());
        assertTrue(stack.resolve(held(b)).justPressed("Close"));
        assertTrue(stack.closeSet("PauseScreen", held(b)));
        assertFalse(stack.resolve(held(b)).isActive("Dodge"));
        assertFalse(stack.resolve(held(b)).isActive("Dodge"));
        assertFalse(stack.resolve(held()).isActive("Dodge"));
        assertTrue(stack.resolve(held(b)).justPressed("Dodge"));
    }

    /** {@code #2490}: gesperrte Bewegung lässt Pause und Kamera frei. */
    @Test
    void lockedCategoryLeavesOtherActionsResponsive() {
        InputActionStack stack = new InputActionStack();
        stack.pushSet(InputActionSet.builder("gameplay").bind("Move", "key:1").bind("Pause", "key:2")
                .bind("CameraLook", "key:3").build());
        stack.assignCategory("Move", "movement");
        stack.lock("movement");
        var resolution = stack.resolve(held("key:1", "key:2", "key:3"));
        assertFalse(resolution.isActive("Move"));
        assertTrue(resolution.isActive("Pause"));
        assertTrue(resolution.isActive("CameraLook"));
        stack.unlock("movement");
        assertTrue(stack.resolve(held("key:1")).isActive("Move"));
    }

    /** {@code #2482}: invertiertes Pedal 255..0 ergibt 0..1. */
    @Test
    void invertedPedalAndWheel() {
        WheelPedalNormalizer.Pedal brake = new WheelPedalNormalizer.Pedal(255, 0);
        assertEquals(0.0f, brake.normalize(255));
        assertEquals(1.0f, brake.normalize(0));
        assertEquals(0.5f, brake.normalize(127.5f));
        assertEquals(new WheelPedalNormalizer.Pedals(0.0f, 0.4f), WheelPedalNormalizer.splitCombined(-0.4f));
        assertEquals(-450.0f, WheelPedalNormalizer.steeringDegrees(-1.0f, 900));
    }

    /** {@code #2483}: um die Raste bei 0 getrennte Vorwärts- und Rückwärtswerte. */
    @Test
    void throttleWithReverseDetent() {
        HotasThrottleMapper throttle = new HotasThrottleMapper(0.0f, 0.05f, 0.9f);
        assertEquals(new HotasThrottleMapper.Thrust(0, 0, false), throttle.thrust(0.03f));
        assertEquals(new HotasThrottleMapper.Thrust(1, 0, true), throttle.thrust(1.0f));
        assertEquals(new HotasThrottleMapper.Thrust(0, 1, false), throttle.thrust(-1.0f));
        assertTrue(throttle.thrust(0.5f).forward() > 0.4f);
        assertEquals(0.0f, HotasThrottleMapper.rudder(0.05f, 0.1f));
        assertEquals(-1.0f, HotasThrottleMapper.rudder(-1.0f, 0.1f), 1e-6f);
    }

    /** {@code #2485}: Explosion bei +90 Grad ergibt 0,15 links und 1,00 rechts. */
    @Test
    void rumbleFollowsDirection() {
        var right = SpatialRumbleMixer.fromAzimuth(90, 1.0f, 0.2);
        assertEquals(0.15f, right.lowFreqMotor(), 1e-6f);
        assertEquals(1.0f, right.highFreqMotor(), 1e-6f);
        var front = SpatialRumbleMixer.fromOffset(0, 5, 0.5f, 0.2);
        assertEquals(front.lowFreqMotor(), front.highFreqMotor(), 1e-6f);
        assertEquals(1.0f, SpatialRumbleMixer.fromOffset(-3, 0, 1.0f, 0.2).lowFreqMotor(), 1e-6f);
    }

    /** {@code #2487}: Wert 1 meldet genau einmal. */
    @Test
    void lowBatteryWarnsOncePerSession() {
        EngineEventBus bus = new EngineEventBus();
        List<LowBatteryWarningEvent> events = new ArrayList<>();
        bus.subscribe(LowBatteryWarningEvent.class, events::add);
        BatteryMonitor monitor = new BatteryMonitor(bus);
        monitor.acceptDualSenseStatus(0x11);
        monitor.acceptDualSenseStatus(0x05);
        assertTrue(events.isEmpty(), "lädt oder noch genug");
        monitor.acceptDualSenseStatus(0x01);
        monitor.acceptDualSenseStatus(0x00);
        assertEquals(1, events.size());
        assertEquals(10, events.get(0).percent());
    }

    /** {@code #2488}: x = 1905 schiebt nach rechts, proportional zur Eintauchtiefe. */
    @Test
    void edgePanningIsProportional() {
        EdgePanner panner = EdgePanner.of(1920, 1080, 1000);
        assertEquals((1905 - 1843.2f) / 76.8f * 1000, panner.velocity(1905, 540).x(), 0.1f);
        assertEquals(0.0f, panner.velocity(1905, 540).y());
        assertEquals(0.0f, panner.velocity(1800, 540).x());
        assertEquals(-1000.0f, panner.velocity(0, 540).x());
    }

    /** {@code #2492}: halbes Sichtfeld dreht im Verhältnis der Tangenten langsamer. */
    @Test
    void sensitivityFollowsFov() {
        FovSensitivity sensitivity = new FovSensitivity(90, 1.0f, 0.8f, 2.0f);
        assertEquals(10.0f, sensitivity.scale(10, FovSensitivity.Mode.HIP_FIRE, 90), 1e-5f);
        float expected = (float) (10 * 0.8 * Math.tan(Math.toRadians(22.5)));
        assertEquals(expected, sensitivity.scale(10, FovSensitivity.Mode.AIM_DOWN_SIGHTS, 45), 1e-5f);
    }

    /** {@code #2497}: 1200 px/s klingt weich aus und federt ans Ende zurück. */
    @Test
    void flickDecaysAndSnapsBackToEnd() {
        InertialScroller free = new InertialScroller(10_000);
        flick(free);
        assertEquals(1200.0, free.velocity(), 1e-6);
        double previous = free.velocity();
        for (int i = 0; i < 300; i++) {
            free.update(1.0 / 60);
            assertTrue(free.velocity() <= previous);
            previous = free.velocity();
        }
        assertEquals(0.0, free.velocity());

        InertialScroller end = new InertialScroller(100);
        flick(end);
        double peak = 0;
        for (int i = 0; i < 300; i++) {
            end.update(1.0 / 60);
            peak = Math.max(peak, end.offset());
        }
        assertTrue(peak > 100, "überdehnt: " + peak);
        assertEquals(100.0, end.offset(), 1e-9);
    }

    /** Stillhalten vor dem Loslassen gibt keinen Schwung, und ein minimiertes Fenster fährt nicht. */
    @Test
    void holdingStillAndZeroSizeDoNotMove() {
        InertialScroller scroller = new InertialScroller(1000);
        scroller.press(500, 0.0);
        scroller.drag(400, 0.05);
        scroller.release(0.6);
        assertEquals(0.0, scroller.velocity());
        assertEquals(0.0f, EdgePanner.of(0, 0, 1000).velocity(0, 0).length());
    }

    /** Nur beim Schließen Gehaltenes wird gesperrt. */
    @Test
    void buttonPressedAfterClosingCounts() {
        InputActionStack stack = new InputActionStack();
        stack.pushSet(InputActionSet.builder("gameplay").bind("Dodge", "pad:1").build());
        stack.pushSet(InputActionSet.builder("menu").bind("Close", "pad:1").blocking(true).build());
        stack.closeSet("menu", held());
        assertTrue(stack.resolve(held("pad:1")).justPressed("Dodge"));
    }

    private static void flick(InertialScroller scroller) {
        scroller.press(500, 0.0);
        for (int i = 1; i <= 6; i++) {
            scroller.drag(500 - 12 * i, i * 0.01);
        }
        scroller.release(0.07);
    }

    /** {@code #2504}: zwei Takte warten, dann A und B, takteweise über den Bus. */
    @Test
    void macroPlaysTickExactly() {
        AccessibilityMacro macro = new AccessibilityMacro("combo", List.of(
                new AccessibilityMacro.Step(2, AccessibilityInputBus.VirtualAction.CONFIRM),
                new AccessibilityMacro.Step(0, AccessibilityInputBus.VirtualAction.CANCEL)));
        AccessibilityInputBus bus = new AccessibilityInputBus().register(macro);
        InputManager input = new InputManager();
        bus.pump(input);
        macro.trigger();
        for (int i = 0; i < 5; i++) {
            bus.pump(input);
        }
        assertEquals(List.of(
                Map.entry(3L, AccessibilityInputBus.VirtualAction.CONFIRM),
                Map.entry(3L, AccessibilityInputBus.VirtualAction.CANCEL)),
                bus.history().stream().map(e -> Map.entry(e.frame(), e.action())).toList());
        assertFalse(macro.isRunning());
    }

    /** {@code #2508}: Spiegeln tauscht WASD, Maustasten und Sticks, doppelt ergibt das Original. */
    @Test
    void mirrorSwapsBindings() {
        InputActionSet set = InputActionSet.builder("gameplay")
                .bind("Up", InputActionStack.key(GLFW.GLFW_KEY_W))
                .bind("Fire", InputActionStack.mouseButton(0))
                .bind("Look", InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X))
                .build();
        InputActionSet mirrored = LeftHandedMirror.mirror(set);
        assertEquals(List.of(InputActionStack.key(GLFW.GLFW_KEY_UP)), mirrored.bindings().get("Up"));
        assertEquals(List.of(InputActionStack.mouseButton(1)), mirrored.bindings().get("Fire"));
        assertEquals(List.of(InputActionStack.gamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X)),
                mirrored.bindings().get("Look"));
        assertEquals(set, LeftHandedMirror.mirror(mirrored));
    }
}
