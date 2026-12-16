package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #1850}: Magnetische Zielverlangsamung verkürzt die Trefferzeit im Fitts-Law-Benchmark um mindestens
 * {@code 30 %}.
 *
 * <p>Der Benchmark ist eine Simulation, keine Nutzerstudie: Ein nachgebildeter Spieler (visuelle Verzögerung
 * {@code 100 ms}, Steuerbefehle im Takt von {@code 150 ms}, Sehrauschen, multiplikatives Stick-Rauschen) steuert den
 * echten {@link GamepadVirtualCursor} mit einem Proportionalgesetz zum Ziel und bestätigt mit {@code A}, sobald er
 * den Zeiger im Ziel ruhig sieht. Die Spielerpopulation variiert in der Aggressivität {@code k} der Steuerung;
 * Trefferzeiten über {@value #GIVE_UP_SECONDS} s gelten als aufgegeben.</p>
 */
class GamepadVirtualCursorTest {

    private static final double GIVE_UP_SECONDS = 5.0;
    private static final double DT = 1.0 / 60.0;
    private static final int LAG_FRAMES = 6;
    private static final double SAMPLE_PERIOD = 0.15;
    private static final float[] DISTANCES = {300.0f, 600.0f, 1000.0f};
    private static final float[] WIDTHS = {32.0f, 48.0f, 80.0f};
    private static final double[] POPULATION_GAINS = {3, 4, 5, 6, 8, 10};
    private static final int TRIALS_PER_CELL = 7;

    // ---- Verhalten --------------------------------------------------------------------------------------------

    @Test
    void deadZoneAndSpeedFollowTheStick() {
        GamepadVirtualCursor cursor = new GamepadVirtualCursor();
        cursor.setArea(new Rect2f(0.0f, 0.0f, 5000.0f, 5000.0f));
        cursor.setPosition(100.0f, 100.0f);
        cursor.update(1.0, 0.1f, 0.0f);
        assertEquals(100.0f, cursor.getX(), 0.0f, "innerhalb der Totzone keine Bewegung");
        cursor.update(1.0, 1.0f, 0.0f);
        assertEquals(100.0f + GamepadVirtualCursor.DEFAULT_SPEED, cursor.getX(), 0.01f);
        assertEquals(100.0f, cursor.getY(), 0.0f);
        cursor.setPosition(0.0f, 0.0f);
        cursor.update(1.0, 0.0f, 1.0f);
        assertEquals(GamepadVirtualCursor.DEFAULT_SPEED, cursor.getY(), 0.01f, "y positiv = nach unten");
    }

    @Test
    void cursorStaysInsideTheArea() {
        GamepadVirtualCursor cursor = new GamepadVirtualCursor();
        cursor.setPosition(1900.0f, 20.0f);
        cursor.update(2.0, 1.0f, -1.0f);
        assertEquals(1920.0f, cursor.getX(), 0.0f);
        assertEquals(0.0f, cursor.getY(), 0.0f);
    }

    @Test
    void slowdownGrowsSmoothlyTowardsTheTargetAndNeverChangesDirection() {
        GamepadVirtualCursor cursor = new GamepadVirtualCursor();
        Rect2f target = new Rect2f(1000.0f, 500.0f, 100.0f, 60.0f);
        cursor.setTargets(List.of(target));
        float radius = cursor.getMagnetRadius();

        cursor.setPosition(target.x() - radius - 10.0f, 530.0f);
        assertEquals(1.0f, cursor.currentSpeedFactor(), 0.0f, "außerhalb der Zone volle Geschwindigkeit");

        float previous = 1.0f;
        for (float d = radius; d >= 0.0f; d -= 5.0f) {
            cursor.setPosition(target.x() - d, 530.0f);
            float factor = cursor.currentSpeedFactor();
            assertTrue(factor <= previous + 1.0e-6f, "Faktor fällt monoton: d=" + d);
            assertTrue(factor >= cursor.getMinSpeedFactor() - 1.0e-6f);
            previous = factor;
        }
        cursor.setPosition(1050.0f, 530.0f);
        assertEquals(cursor.getMinSpeedFactor(), cursor.currentSpeedFactor(), 1.0e-6f, "im Ziel konstant minimal");
        assertNotNull(cursor.targetUnderCursor());

        // Bewegung im Ziel: Richtung bleibt, Betrag ist gedämpft; herausbewegen bleibt möglich.
        cursor.setPosition(1050.0f, 530.0f);
        cursor.update(0.1, -0.7071f, -0.7071f);
        float moved = (float) Math.hypot(1050.0f - cursor.getX(), 530.0f - cursor.getY());
        assertEquals(GamepadVirtualCursor.DEFAULT_SPEED * cursor.getMinSpeedFactor() * 0.1f, moved, 0.5f,
                "volle Auslenkung, aber nur der Restfaktor der Geschwindigkeit");
        assertEquals(1050.0f - cursor.getX(), 530.0f - cursor.getY(), 0.01f, "Diagonale bleibt eine Diagonale");

        for (int i = 0; i < 120 && cursor.targetUnderCursor() != null; i++) {
            cursor.update(DT, -1.0f, 0.0f);
        }
        assertNull(cursor.targetUnderCursor(), "der Zeiger lässt sich aus dem Ziel herausbewegen");
    }

    @Test
    void disabledMagnetismKeepsFullSpeedEverywhere() {
        GamepadVirtualCursor cursor = new GamepadVirtualCursor();
        cursor.setTargets(List.of(new Rect2f(500.0f, 500.0f, 100.0f, 100.0f)));
        cursor.setPosition(550.0f, 550.0f);
        cursor.setMagnetismEnabled(false);
        assertEquals(1.0f, cursor.currentSpeedFactor(), 0.0f);
    }

    @Test
    void targetsAreCollectedFromFocusableVisibleEnabledNodes() {
        VBox root = new VBox();
        TextButton a = new TextButton("A", () -> { });
        TextButton hidden = new TextButton("B", () -> { });
        hidden.setVisible(false);
        TextButton disabled = new TextButton("C", () -> { });
        disabled.setEnabled(false);
        TextWidget label = new TextWidget("kein Ziel");
        root.addChild(a);
        root.addChild(hidden);
        root.addChild(disabled);
        root.addChild(label);
        root.layout(new Rect2f(0.0f, 0.0f, 400.0f, 400.0f));
        List<Rect2f> targets = GamepadVirtualCursor.collectTargets(root);
        assertEquals(List.of(a.getBounds()), targets);
    }

    @Test
    void pollMovesWithTheStickAndClicksWithA() {
        AtomicInteger clicks = new AtomicInteger();
        TextButton button = new TextButton("OK", clicks::incrementAndGet);
        Fixed root = new Fixed();
        root.addChildAt(button, 400.0f, 300.0f, 200.0f, 80.0f);
        root.layout(new Rect2f(0.0f, 0.0f, 1920.0f, 1080.0f));

        GamepadVirtualCursor cursor = new GamepadVirtualCursor();
        cursor.setTargetSource(() -> GamepadVirtualCursor.collectTargets(root));
        cursor.setPosition(100.0f, 340.0f);
        InputManager input = new InputManager();
        float[] axes = new float[InputManager.GAMEPAD_AXIS_COUNT];
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_X] = 1.0f;
        boolean[] buttons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        for (int i = 0; i < 200 && cursor.getX() < 450.0f; i++) {
            input.beginFrame();
            input.updateGamepadState(0, true, buttons, axes);
            assertFalse(cursor.poll(DT, input, root));
            input.endFrame();
        }
        assertTrue(cursor.getX() >= 450.0f, "x=" + cursor.getX());
        assertNotNull(cursor.targetUnderCursor());

        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_X] = 0.0f;
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_A] = true;
        input.beginFrame();
        input.updateGamepadState(0, true, buttons, axes);
        assertTrue(cursor.poll(DT, input, root), "A klickt den Knopf unter dem Zeiger");
        input.endFrame();
        assertEquals(1, clicks.get());
    }

    // ---- Fitts-Law-Benchmark ---------------------------------------------------------------------------------

    private record Outcome(double seconds, int misses) {
    }

    /**
     * Ein Zielvorgang des simulierten Spielers.
     *
     * @param seed      Startwert des Zufallsstroms (je Versuch fest)
     * @param distance  Startabstand zum Ziel in Pixeln
     * @param width     Zielbreite in Pixeln
     * @param gain      Aggressivität {@code k} des Proportionalgesetzes in 1/s
     * @param magnetism magnetische Dämpfung ein oder aus
     */
    private static Outcome trial(long seed, float distance, float width, double gain, boolean magnetism) {
        Random random = new Random(seed);
        float cx = 960.0f;
        float cy = 540.0f;
        Rect2f target = new Rect2f(cx - width / 2.0f, cy - width / 2.0f, width, width);
        double angle = random.nextDouble() * 2.0 * Math.PI;
        GamepadVirtualCursor cursor = new GamepadVirtualCursor();
        cursor.setMagnetismEnabled(magnetism);
        cursor.setTargets(List.of(target));
        cursor.setPosition(
                (float) Math.clamp(cx + distance * Math.cos(angle), 20.0, 1900.0),
                (float) Math.clamp(cy + distance * Math.sin(angle), 20.0, 1060.0));
        double[][] history = new double[(int) (GIVE_UP_SECONDS / DT) + LAG_FRAMES + 8][2];
        int frame = 0;
        history[0] = new double[]{cursor.getX(), cursor.getY()};
        double startDelay = Math.max(0.05, 0.2 + 0.03 * random.nextGaussian());
        double nextSample = 0.0;
        double stickX = 0.0;
        double stickY = 0.0;
        double pressAt = Double.NaN;
        int misses = 0;
        for (double t = 0.0; t < GIVE_UP_SECONDS; ) {
            t += DT;
            frame++;
            double[] seen = history[Math.max(0, frame - 1 - LAG_FRAMES)];
            double[] seenBefore = history[Math.max(0, frame - 2 - LAG_FRAMES)];
            double seenSpeed = Math.hypot(seen[0] - seenBefore[0], seen[1] - seenBefore[1]) / DT;
            boolean seenInside = target.contains((float) seen[0], (float) seen[1]);
            if (!Double.isNaN(pressAt) && t >= pressAt) {
                if (target.contains(cursor.getX(), cursor.getY())) {
                    return new Outcome(t, misses);
                }
                misses++;
                pressAt = Double.NaN;
            } else if (Double.isNaN(pressAt) && seenInside && seenSpeed < 150.0 && t > startDelay) {
                pressAt = t + Math.max(0.05, 0.15 + 0.02 * random.nextGaussian());
            }
            if (t > startDelay && t >= nextSample) {
                nextSample = t + SAMPLE_PERIOD;
                stickX = 0.0;
                stickY = 0.0;
                double ex = cx - seen[0] + 1.5 * random.nextGaussian();
                double ey = cy - seen[1] + 1.5 * random.nextGaussian();
                double magnitude = Math.hypot(ex, ey);
                double wanted = Math.min(GamepadVirtualCursor.DEFAULT_SPEED, gain * magnitude);
                if (wanted > 1.0e-6) {
                    double dead = GamepadVirtualCursor.DEFAULT_DEAD_ZONE;
                    double deflection = dead + (1.0 - dead) * wanted / GamepadVirtualCursor.DEFAULT_SPEED;
                    deflection = Math.clamp(deflection * (1.0 + 0.1 * random.nextGaussian()), 0.0, 1.0);
                    stickX = ex / magnitude * deflection;
                    stickY = ey / magnitude * deflection;
                }
            }
            cursor.update(DT, (float) stickX, (float) stickY);
            history[frame] = new double[]{cursor.getX(), cursor.getY()};
        }
        return new Outcome(GIVE_UP_SECONDS, misses);
    }

    private static double meanSeconds(double gain, boolean magnetism) {
        double sum = 0.0;
        int count = 0;
        for (int d = 0; d < DISTANCES.length; d++) {
            for (int w = 0; w < WIDTHS.length; w++) {
                for (int i = 0; i < TRIALS_PER_CELL; i++) {
                    long seed = 1850_000L + (long) gain * 100_003L + d * 10_007L + w * 1_009L + i;
                    sum += trial(seed, DISTANCES[d], WIDTHS[w], gain, magnetism).seconds();
                    count++;
                }
            }
        }
        return sum / count;
    }

    @Test
    void magneticSlowdownCutsFittsHitTimeByAtLeastThirtyPercent() {
        double baseline = 0.0;
        double magnetic = 0.0;
        double bestBaseline = Double.MAX_VALUE;
        double bestMagnetic = Double.MAX_VALUE;
        StringBuilder table = new StringBuilder();
        for (double gain : POPULATION_GAINS) {
            double off = meanSeconds(gain, false);
            double on = meanSeconds(gain, true);
            baseline += off;
            magnetic += on;
            bestBaseline = Math.min(bestBaseline, off);
            bestMagnetic = Math.min(bestMagnetic, on);
            table.append(String.format(Locale.ROOT, " k=%.0f: %.3f s -> %.3f s;", gain, off, on));
        }
        baseline /= POPULATION_GAINS.length;
        magnetic /= POPULATION_GAINS.length;
        double reduction = 1.0 - magnetic / baseline;
        System.out.printf(Locale.ROOT,
                "[#1850] Fitts-Benchmark (%d Gains x 9 Bedingungen x %d Versuche): ohne %.3f s, mit Magnet %.3f s, "
                        + "Reduktion %.1f %%; je Nutzer bestes k: %.3f s -> %.3f s (%.1f %%);%s%n",
                POPULATION_GAINS.length, TRIALS_PER_CELL, baseline, magnetic, reduction * 100.0,
                bestBaseline, bestMagnetic, (1.0 - bestMagnetic / bestBaseline) * 100.0, table);
        assertTrue(reduction >= 0.30, String.format(Locale.ROOT, "Reduktion nur %.1f %%", reduction * 100.0));
    }

    @Test
    void benchmarkIsDeterministicAndEveryTrialEventuallyHitsOrGivesUp() {
        Outcome a = trial(42L, 600.0f, 48.0f, 5.0, true);
        Outcome b = trial(42L, 600.0f, 48.0f, 5.0, true);
        assertEquals(a, b);
        assertTrue(a.seconds() > 0.2 && a.seconds() <= GIVE_UP_SECONDS);
    }
}
