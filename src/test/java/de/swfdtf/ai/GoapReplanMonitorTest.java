package de.swfdtf.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * GOAP-Replanning-Monitor ({@code #4433}).
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class GoapReplanMonitorTest {

    private static final int HAS_WEAPON = 0;
    private static final int IN_RANGE = 1;
    private static final int THREAT_GONE = 2;
    private static final int SHORTCUT = 3;

    private static final GoapAction APPROACH = new GoapAction("approach", 1,
            new GoapState().set(HAS_WEAPON, true), new GoapState().set(IN_RANGE, true));
    private static final GoapAction ATTACK = new GoapAction("attack", 1,
            new GoapState().set(HAS_WEAPON, true).set(IN_RANGE, true), new GoapState().set(THREAT_GONE, true));
    private static final GoapAction FLEE = new GoapAction("flee", 10,
            new GoapState(), new GoapState().set(THREAT_GONE, true));

    private static GoapState goal() {
        return new GoapState().set(THREAT_GONE, true);
    }

    @Test
    void losingTheWeaponReplansToFleeWithinOneTick() {
        GoapReplanMonitor monitor = new GoapReplanMonitor(
                new GoapPlanner(List.of(APPROACH, ATTACK, FLEE)), goal(), 1, 1);
        GoapState world = new GoapState().set(HAS_WEAPON, true);
        assertEquals(GoapReplanMonitor.Event.PLANNED, monitor.tick(world));
        assertEquals(List.of(APPROACH, ATTACK), monitor.remaining());
        world.set(IN_RANGE, true);
        assertEquals(GoapReplanMonitor.Event.KEPT, monitor.tick(world));
        assertEquals(List.of(ATTACK), monitor.remaining(), "erledigte Aktion entfernt");

        world.set(HAS_WEAPON, false);
        assertEquals(GoapReplanMonitor.Event.INVALIDATED, monitor.tick(world), "genau ein Tick nach dem Verlust");
        assertEquals("flee", monitor.current().orElseThrow().name());

        world.set(THREAT_GONE, true);
        assertEquals(GoapReplanMonitor.Event.DONE, monitor.tick(world));
        assertEquals(List.of(), monitor.remaining());
    }

    @Test
    void hysteresisSwitchesOnlyForClearlyCheaperPlans() {
        GoapAction slightly = new GoapAction("slightly", 8,
                new GoapState().set(SHORTCUT, true), new GoapState().set(THREAT_GONE, true));
        GoapReplanMonitor steady = new GoapReplanMonitor(
                new GoapPlanner(List.of(FLEE, slightly)), goal(), 2, 1);
        GoapState world = new GoapState();
        steady.tick(world);
        world.set(SHORTCUT, true);
        assertEquals(GoapReplanMonitor.Event.KEPT, steady.tick(world), "Ersparnis 2 überschreitet 2 nicht");
        assertEquals(List.of(FLEE), steady.remaining());

        GoapReplanMonitor eager = new GoapReplanMonitor(
                new GoapPlanner(List.of(FLEE, slightly)), goal(), 1, 1);
        world.set(SHORTCUT, false);
        eager.tick(world);
        world.set(SHORTCUT, true);
        assertEquals(GoapReplanMonitor.Event.CHEAPER, eager.tick(world));
        assertEquals(List.of(slightly), eager.remaining());
    }

    @Test
    void reportsMissingPlan() {
        GoapReplanMonitor monitor = new GoapReplanMonitor(new GoapPlanner(List.of(ATTACK)), goal(), 0, 1);
        assertEquals(GoapReplanMonitor.Event.NO_PLAN, monitor.tick(new GoapState()));
    }
}
