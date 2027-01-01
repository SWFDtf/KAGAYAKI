package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 8: Stick-, Trigger- und D-Pad-Feinheiten ({@code #2459}–{@code #2465}, {@code #2496}, {@code #2503}). */
class Ch08InputFeelTest {

    private static final long MS = 1_000_000L;

    /** {@code #2459}: Viertelkreis bei gehaltenem Slash, Auslösen beim Loslassen. */
    @Test
    void releaseTriggerFiresAfterQuarterCircleAndRelease() {
        MotionInputMatcher.MotionSpec slash =
                MotionInputMatcher.MotionSpec.quarterCircleForward("SPECIAL", "Slash").withReleaseTrigger(3);
        MotionInputMatcher matcher = new MotionInputMatcher().register(slash);
        assertTrue(matcher.record(5, "Slash", 0).isEmpty());
        assertTrue(matcher.record(2, "Slash", 16 * MS).isEmpty());
        assertTrue(matcher.record(3, "Slash", 32 * MS).isEmpty());
        assertTrue(matcher.record(6, "Slash", 48 * MS).isEmpty());
        assertEquals("SPECIAL", matcher.record(6, (String) null, 64 * MS).orElseThrow().motionName());

        MotionInputMatcher tooShort = new MotionInputMatcher().register(slash.withReleaseTrigger(10));
        tooShort.record(2, "Slash", 0);
        tooShort.record(3, "Slash", 16 * MS);
        tooShort.record(6, "Slash", 32 * MS);
        assertTrue(tooShort.record(6, (String) null, 48 * MS).isEmpty(), "zu kurz gehalten");
    }

    /** {@code #2460}: Rechts, neutral, Rechts in 160 ms ist ein Dash, gehaltenes Rechts nicht. */
    @Test
    void doubleTapDashNeedsNeutralInBetween() {
        DirectionalDoubleTapDetector detector = new DirectionalDoubleTapDetector();
        detector.update(6, 0);
        detector.update(5, 80);
        assertEquals(OptionalInt.of(6), detector.update(6, 160));

        DirectionalDoubleTapDetector held = new DirectionalDoubleTapDetector();
        for (long t = 0; t < 2000; t += 16) {
            assertTrue(held.update(6, t).isEmpty());
        }
        DirectionalDoubleTapDetector slow = new DirectionalDoubleTapDetector();
        slow.update(6, 0);
        slow.update(5, 100);
        assertTrue(slow.update(6, 400).isEmpty());
        DirectionalDoubleTapDetector noNeutral = new DirectionalDoubleTapDetector();
        noNeutral.update(6, 0);
        noNeutral.update(9, 40);
        assertTrue(noNeutral.update(6, 80).isEmpty());
    }

    /** Links, direkt rechts, neutral, rechts ist ein Dash nach rechts. */
    @Test
    void firstTapFromOppositeDirectionCounts() {
        DirectionalDoubleTapDetector detector = new DirectionalDoubleTapDetector();
        detector.update(4, 0);
        detector.update(6, 20);
        detector.update(5, 60);
        assertEquals(OptionalInt.of(6), detector.update(6, 100));
    }

    /** Der Mode-Shift nutzt die Schwelle des Stacks. */
    @Test
    void modeShiftUsesTheStackThreshold() {
        InputActionStack stack = new InputActionStack(0.8f);
        ModeShiftModifier shift = new ModeShiftModifier("axis:4",
                InputActionLayer.builder("items", "ui").bind("UsePotion", "pad:11").build());
        assertFalse(shift.update(stack, InputActionStack.ControlReader.of(Map.of("axis:4", 0.5f))));
        assertTrue(shift.update(stack, InputActionStack.ControlReader.of(Map.of("axis:4", 0.9f))));
    }

    /** {@code #2462}: dieselbe Stellung liegt axial in der Totzone und radial außerhalb. */
    @Test
    void axialAndRadialDeadzonesDiffer() {
        var axial = new StickDeadzone(StickDeadzone.Shape.AXIAL, 0.25f, 0.25f, 0.0f).apply(0.21f, 0.21f);
        assertEquals(0.0f, axial.x());
        assertEquals(0.0f, axial.y());
        var radial = new StickDeadzone(StickDeadzone.Shape.RADIAL, 0.25f, 0.25f, 0.0f).apply(0.21f, 0.21f);
        assertEquals(0.297, Math.hypot(radial.x(), radial.y()), 0.001);
        var boosted = new StickDeadzone(StickDeadzone.Shape.RADIAL, 0.25f, 0.25f, 0.2f).apply(0.21f, 0.21f);
        assertTrue(Math.hypot(boosted.x(), boosted.y()) > 0.43);
        var hybrid = new StickDeadzone(StickDeadzone.Shape.HYBRID, 0.25f, 0.25f, 0.0f).apply(0.9f, 0.1f);
        assertEquals(0.0f, hybrid.y());
    }

    /** {@code #2463}: jede Kurve ist monoton und trifft 0 und 1. */
    @Test
    void everyCurveIsMonotonicWithExactEndpoints() {
        List<StickCurveProfile> curves = new java.util.ArrayList<>();
        for (StickCurveProfile.Type type : StickCurveProfile.Type.values()) {
            if (type != StickCurveProfile.Type.SPLINE) {
                curves.add(StickCurveProfile.of(type));
            }
        }
        curves.add(StickCurveProfile.spline(0.05, 0.1, 0.9));
        curves.add(StickCurveProfile.spline(0.6, 0.6, 0.6));
        for (StickCurveProfile curve : curves) {
            assertEquals(0.0f, curve.apply(0.0f), curve.type().name());
            assertEquals(1.0f, curve.apply(1.0f), 1e-6f, curve.type().name());
            assertEquals(-curve.apply(0.7f), curve.apply(-0.7f), 1e-6f);
            float previous = 0.0f;
            for (int i = 1; i <= 1000; i++) {
                float value = curve.apply(i / 1000.0f);
                assertTrue(value >= previous - 1e-6f && value - previous < 0.02f,
                        curve.type() + " bei " + i);
                previous = value;
            }
        }
    }

    /** {@code #2464}: mit L1 liegt D-Pad hoch auf UsePotion, nach dem Loslassen wieder auf der Basis. */
    @Test
    void modeShiftRemapsDpadWhileHeld() {
        String up = InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP);
        String bumper = InputActionStack.gamepadButton(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER);
        InputActionStack stack = new InputActionStack();
        stack.pushSet(InputActionSet.builder("ui").bind("SelectNextChoice", up).build());
        ModeShiftModifier shift = new ModeShiftModifier(bumper,
                InputActionLayer.builder("items", "ui").bind("UsePotion", up).build());

        var held = InputActionStack.ControlReader.of(Map.of(bumper, 1.0f, up, 1.0f));
        assertTrue(shift.update(stack, held));
        var resolution = stack.resolve(held);
        assertTrue(resolution.isActive("UsePotion"));
        assertFalse(resolution.isActive("SelectNextChoice"));

        var released = InputActionStack.ControlReader.of(Map.of(up, 1.0f));
        assertFalse(shift.update(stack, released));
        resolution = stack.resolve(released);
        assertTrue(resolution.isActive("SelectNextChoice"));
        assertFalse(resolution.isActive("UsePotion"));
    }

    /** {@code #2465}: 0,92 schaltet Sprint ein, erst unter 0,85 wieder aus. */
    @Test
    void outerRingHasHysteresis() {
        OuterRingAction sprint = new OuterRingAction();
        assertFalse(sprint.update(0.86f, 0.0f));
        assertTrue(sprint.update(0.92f, 0.0f));
        assertTrue(sprint.update(0.86f, 0.0f));
        assertFalse(sprint.update(0.84f, 0.0f));
        OuterRingAction walk = new OuterRingAction(0.4f, 0.5f, true);
        assertTrue(walk.update(0.0f, 0.3f));
        assertTrue(walk.update(0.0f, 0.45f));
        assertFalse(walk.update(0.0f, 0.6f));
        assertFalse(walk.update(0.0f, 0.0f));
    }

    /** {@code #2496}: Schwelle 0,15 mit Hysterese 0,05 löst bei 0,16 aus und fällt unter 0,10 ab. */
    @Test
    void triggerThresholdWithHysteresis() {
        TriggerThreshold fire = new TriggerThreshold(0.15f, 0.05f);
        assertFalse(fire.update(0.14f));
        assertTrue(fire.update(0.16f));
        assertTrue(fire.update(0.11f));
        assertFalse(fire.update(0.09f));
        assertFalse(fire.update(0.12f));
    }

    /** {@code #2503}: leicht schräges Hoch bleibt Hoch. */
    @Test
    void strictDiagonalFilterKeepsSlightlySlantedUp() {
        DpadDiagonalFilter strict = new DpadDiagonalFilter(0.7f);
        float x = (float) Math.cos(Math.toRadians(65));
        float y = (float) Math.sin(Math.toRadians(65));
        assertEquals(8, strict.toNumpad(x, y));
        assertEquals(9, new DpadDiagonalFilter(0.0f).toNumpad(x, y));
        assertEquals(9, strict.toNumpad(1.0f, 1.0f));
        assertEquals(1, strict.toNumpad(-1.0f, -1.0f));
        assertEquals(4, strict.toNumpad(-1.0f, 0.0f));
        assertEquals(5, strict.toNumpad(0.1f, 0.1f));
    }
}
