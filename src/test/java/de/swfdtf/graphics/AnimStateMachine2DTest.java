package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziel {@code #1482}. */
class AnimStateMachine2DTest {

    private static final AnimStateMachine2D.Clip IDLE = new AnimStateMachine2D.Clip("idle", 4, 0.1, true);
    private static final AnimStateMachine2D.Clip HIT = new AnimStateMachine2D.Clip("attack", 3, 0.1, false);

    private static AnimStateMachine2D machine(List<String> log) {
        AnimStateMachine2D m = new AnimStateMachine2D();
        m.addState("idle", IDLE);
        m.addState("attack", HIT);
        m.addTransition("idle", "attack", "hit", 0.1);
        m.addFinishTransition("attack", "idle", 0.1);
        for (int f = 0; f < 4; f++) {
            int frame = f;
            m.onFrame("idle", f, () -> log.add("i" + frame));
            m.onFrame("attack", f, () -> log.add("a" + frame));
        }
        return m;
    }

    @Test
    void eachFrameFiresExactlyOncePerPassRegardlessOfStepSize() {
        List<String> expected = List.of("i0", "a0", "a1", "a2", "i0", "i1", "i2", "i3", "i0", "i1");
        Random random = new Random(7);
        for (int run = 0; run < 200; run++) {
            List<String> log = new ArrayList<>();
            AnimStateMachine2D m = machine(log);
            m.update(0);
            m.trigger("hit");
            long remaining = 800_000_000L;
            while (remaining > 0) {
                long step = run == 0 ? remaining : Math.min(remaining, 1 + random.nextInt(60_000_000));
                m.update(step / 1e9);
                m.update(0);
                remaining -= step;
            }
            assertEquals(expected, log, "Lauf " + run);
        }
    }

    @Test
    void crossfadeAndBlendTreeWeightsSumToOne() {
        AnimStateMachine2D m = machine(new ArrayList<>());
        m.addBlendState("move", "vx", "vy", List.of(
                new AnimStateMachine2D.BlendPoint(new AnimStateMachine2D.Clip("walk", 8, 0.1, true), 1, 0),
                new AnimStateMachine2D.BlendPoint(new AnimStateMachine2D.Clip("run", 8, 0.1, true), 2, 0)));
        m.addTransition("idle", "move", "go", 0.2);
        m.setParameter("vx", 1.5);
        m.trigger("go");
        m.update(0.1);
        List<AnimStateMachine2D.Layer> layers = m.layers();
        assertEquals("move", m.state());
        assertEquals(3, layers.size());
        assertEquals(0.5, layers.get(0).weight(), 1e-9);
        assertTrue(layers.stream().anyMatch(l -> l.clip().equals("run")));
        assertEquals(1.0, layers.stream().mapToDouble(AnimStateMachine2D.Layer::weight).sum(), 1e-9);
        m.update(1.0);
        m.setParameter("vx", 1.0);
        assertEquals(List.of("walk"), m.layers().stream().map(AnimStateMachine2D.Layer::clip).toList());
    }
}
