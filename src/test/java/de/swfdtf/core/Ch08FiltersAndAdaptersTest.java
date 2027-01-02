package de.swfdtf.core;

import de.swfdtf.ui.ScreenManager;
import org.joml.Vector2f;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch08FiltersAndAdaptersTest {

    @Test
    void eightEighthNotchesAreExactlyOneStep() {
        ScrollStepAccumulator scroll = new ScrollStepAccumulator();
        for (int i = 0; i < 7; i++) {
            assertEquals(0, scroll.add(0.125));
        }
        assertEquals(1, scroll.add(0.125));
        assertEquals(0.0, scroll.remainder(), 1e-9);
        int steps = 0;
        for (int i = 0; i < 10; i++) {
            steps += scroll.add(-0.1);
        }
        assertEquals(-1, steps);
    }

    @Test
    void wakeUpSpikeIsDropped() {
        ConnectSpikeGate gate = new ConnectSpikeGate();
        assertEquals(new Vector2f(), gate.filter(1.0f, -1.0f));
        assertEquals(new Vector2f(), gate.filter(0.5f, 0.5f));
        assertEquals(new Vector2f(), gate.filter(0.5f, 0.5f));
        assertEquals(new Vector2f(0.5f, 0.5f), gate.filter(0.5f, 0.5f));
        gate.arm();
        assertEquals(new Vector2f(), gate.filter(1.0f, -1.0f));
    }

    @Test
    void dancePadReportsOppositePanelsTogether() {
        DancePadProfile pad = new DancePadProfile(4);
        pad.update(EnumSet.of(DancePadProfile.Panel.LEFT, DancePadProfile.Panel.RIGHT,
                DancePadProfile.Panel.UP_LEFT));
        assertTrue(pad.isActive(DancePadProfile.Panel.LEFT));
        assertTrue(pad.isActive(DancePadProfile.Panel.RIGHT));
        assertFalse(pad.isActive(DancePadProfile.Panel.UP_LEFT));
    }

    @Test
    void stickSwapRoutesRightStickToMove() {
        StickSwap swap = new StickSwap(0b11);
        Vector2f left = new Vector2f(-1, 0);
        Vector2f right = new Vector2f(0, 1);
        assertEquals(left, swap.route(0b01, left, right).move());
        StickSwap.Routed swapped = swap.route(0b11, left, right);
        assertEquals(right, swapped.move());
        assertEquals(left, swapped.look());
        assertEquals(right, swap.route(0b11, left, right).move(), "Halten schaltet nicht erneut um");
        swap.route(0, left, right);
        assertEquals(left, swap.route(0b11, left, right).move());
        swap.setSwapSticks(true);
        assertEquals(right, swap.route(0, left, right).move());
    }

    @Test
    void halfMixWeighsYawAndRollEqually() {
        GyroRollYawMix mix = new GyroRollYawMix(0.5f);
        assertEquals(mix.horizontal(45, 0), mix.horizontal(0, 45), 1e-4f);
        assertEquals(45.0f, mix.horizontal(45, 45), 1e-4f);
    }

    @Test
    void tremorAtEightHertzIsReducedButTurnsAreNot() {
        TremorFilter filter = new TremorFilter();
        float peak = 0;
        for (int i = 0; i < 2000; i++) {
            float in = 1.5f * (float) Math.sin(2 * Math.PI * 8 * i / 1000.0);
            float out = filter.filter(in, 0.001);
            if (i > 500) {
                peak = Math.max(peak, Math.abs(out));
            }
        }
        assertTrue(peak < 1.5f * 0.15f, "Rest " + peak);
        float turn = 0;
        for (int i = 0; i < 150; i++) {
            turn = filter.filter(90.0f, 0.001);
        }
        assertEquals(90.0f, turn, 0.5f);
    }

    @Test
    void twoMissingPacketsStayWithinThreePercent() {
        RemoteStickPredictor predictor = new RemoteStickPredictor();
        double radius = 0.8;
        double radiansPerTick = 2 * Math.PI / 60;
        for (int tick = 0; tick < 30; tick++) {
            predictor.receive(tick, (float) (radius * Math.cos(tick * radiansPerTick)),
                    (float) (radius * Math.sin(tick * radiansPerTick)));
        }
        for (int tick = 30; tick <= 31; tick++) {
            Vector2f p = predictor.predict(tick);
            double error = Math.hypot(p.x - radius * Math.cos(tick * radiansPerTick),
                    p.y - radius * Math.sin(tick * radiansPerTick));
            assertTrue(error < 0.03 * radius, "Fehler " + error);
        }
    }

    @Test
    void oneBitAtTick305IsReportedWithActionDiff() {
        InputReplayStream a = new InputReplayStream(1);
        InputReplayStream b = new InputReplayStream(1);
        for (int tick = 0; tick < 400; tick++) {
            a.recordInput(tick, 3, tick % 2);
            b.recordInput(tick, 3, tick == 305 ? (tick % 2) ^ 1 : tick % 2);
            a.completeTick(tick);
            b.completeTick(tick);
        }
        LockstepValidator.Mismatch mismatch = LockstepValidator.compare(a, b).orElseThrow();
        assertEquals(305, mismatch.tick());
        assertTrue(mismatch.describe().contains("A=[Aktion 3=1] B=[Aktion 3=0]"), mismatch.describe());
        assertTrue(LockstepValidator.compare(a, a).isEmpty());
    }

    @Test
    void hapticTexturesAreDeterministicInRangeAndFast() {
        ProceduralHapticSynth synth = new ProceduralHapticSynth(5);
        float[] first = new float[2];
        float[] second = new float[2];
        for (ProceduralHapticSynth.Texture texture : ProceduralHapticSynth.Texture.values()) {
            float sum = 0;
            for (int i = 0; i < 2000; i++) {
                synth.sample(texture, i * 0.002, 1.0f, first);
                new ProceduralHapticSynth(5).sample(texture, i * 0.002, 1.0f, second);
                assertArrayEquals(first, second);
                assertTrue(first[0] >= 0 && first[0] <= 1 && first[1] >= 0 && first[1] <= 1);
                sum += first[0] + first[1];
            }
            assertTrue(sum > 0, texture.name());
        }
        long start = System.nanoTime();
        for (int i = 0; i < 100_000; i++) {
            synth.sample(ProceduralHapticSynth.Texture.ENGINE, i * 0.001, 1.0f, first);
        }
        double millisPerTick = (System.nanoTime() - start) / 1e6 / 100_000;
        assertTrue(millisPerTick < 0.02, "ms je Tick " + millisPerTick);
    }

    @Test
    void jumpBufferSurvivesFrameSpikes() {
        InputJitterSimulator jitter = new InputJitterSimulator(9, 1.0 / 60, 0.004, 0.033, 0.3);
        InputDeviceAndAccessibilityServices.ActionInputBuffer buffer =
                new InputDeviceAndAccessibilityServices.ActionInputBuffer();
        for (int jump = 0; jump < 500; jump++) {
            buffer.enqueue("jump");
            double airborne = 0;
            while (true) {
                double dt = jitter.nextFrameSeconds();
                if (airborne + dt > 0.080) {
                    break;
                }
                airborne += dt;
                buffer.update(dt);
            }
            assertTrue(buffer.consume("jump"), "Sprung " + jump);
        }
    }

    @Test
    void retroPresetScalesTriggerWithEndClick() {
        RetroAdapterPreset cube = RetroAdapterPreset.GAMECUBE;
        assertEquals(0.0f, cube.trigger(-1.0f, false));
        assertEquals(0.5f, cube.trigger(0.0f, false));
        assertEquals(1.0f, cube.trigger(0.6f, true));
        assertEquals(1.0f, cube.trigger(3.0f, false));
        assertTrue(cube.octagonGate());
        assertEquals(6, RetroAdapterPreset.SATURN.faceButtons());
    }

    @Test
    void alternateStrummingCountsEveryChangeOnce() {
        StrumFretMapper guitar = new StrumFretMapper();
        int strums = 0;
        long time = 0;
        for (int i = 0; i < 40; i++) {
            boolean up = i % 2 == 0;
            if (guitar.strum(up, !up, time) != StrumFretMapper.Strum.NONE) {
                strums++;
            }
            assertEquals(StrumFretMapper.Strum.NONE, guitar.strum(false, false, time + 3));
            assertEquals(StrumFretMapper.Strum.NONE, guitar.strum(up, !up, time + 6), "Prellen");
            guitar.strum(false, false, time + 9);
            time += 40;
        }
        assertEquals(40, strums);
        assertEquals(0b10001, StrumFretMapper.frets(true, false, false, false, true));
        assertEquals(1.0f, StrumFretMapper.whammy(1.0f));
        assertTrue(StrumFretMapper.starPower(0.9f));
    }

    @Test
    void scrollModeTurnsGazeIntoListScrolling() {
        GazeScrollMenu menu = new GazeScrollMenu();
        assertEquals(0.0f, menu.scrollDelta(990, 0, 1000, 0.1));
        menu.select(GazeScrollMenu.Mode.SCROLL);
        assertTrue(menu.scrollDelta(990, 0, 1000, 0.1) > 0);
        assertTrue(menu.scrollDelta(10, 0, 1000, 0.1) < 0);
        assertEquals(0.0f, menu.scrollDelta(500, 0, 1000, 0.1));
        assertEquals(0.0f, menu.scrollDelta(1200, 0, 1000, 0.1));
    }

    @Test
    void fuzzedInputNeverSticksOrThrows() {
        InputManager input = new InputManager();
        ScreenManager screens = new ScreenManager();
        InputFuzzer fuzzer = new InputFuzzer(input, 42);
        long start = System.nanoTime();
        InputFuzzer.Report report = fuzzer.run(50_000, () -> {
            screens.routeInput(input);
            screens.update(1.0 / 60, input);
        });
        double seconds = (System.nanoTime() - start) / 1e9;
        assertEquals(java.util.List.of(), report.failures());
        assertEquals(java.util.List.of(), report.stuck());
        assertEquals(50_000, report.ticks());
        assertTrue(seconds < 3.0, "Dauer " + seconds);
    }
}
