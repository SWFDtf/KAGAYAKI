package de.swfdtf.ai;

import de.swfdtf.state.BountyLedger;
import de.swfdtf.state.FactionReputationSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 18: Gruppen, Wahrnehmung und Alltag ({@code #4467}–{@code #4477}). */
final class Ch18AgentBehaviourTest {

    @Test
    void aHundredCrowdedAgentsStayOnANarrowBridge() {
        OrcaSimulator orca = new OrcaSimulator(0.05, 4, 10, 1.0);
        orca.addWall(-10, -1.5, 60, -1.5);
        orca.addWall(-10, 1.5, 60, 1.5);
        for (int i = 0; i < 100; i++) {
            orca.addAgent(-8 + (i / 5) * 0.65, -1.15 + (i % 5) * 0.575, 0.28, 2.0);
            orca.setGoal(i, 50, i % 2 == 0 ? 20 : -20);
        }
        for (int step = 0; step < 300; step++) {
            orca.step();
            for (int i = 0; i < 100; i++) {
                assertTrue(Math.abs(orca.y(i)) <= 1.5 - 0.28 + 1e-6, "agent " + i + " at y=" + orca.y(i));
            }
        }
        assertTrue(orca.x(99) > 5, "the crowd still moves");
    }

    @Test
    void twoAgentsMeetingInACorridorPassWithinTwoAndAHalfSeconds() {
        OrcaSimulator orca = new OrcaSimulator(0.05, 5, 4, 1.0);
        orca.addWall(-10, -0.7, 10, -0.7);
        orca.addWall(-10, 0.7, 10, 0.7);
        int a = orca.addAgent(-1.5, 0, 0.3, 2.0);
        int b = orca.addAgent(1.5, 0, 0.3, 2.0);
        orca.setGoal(a, 6, 0);
        orca.setGoal(b, -6, 0);
        CrowdDeadlockResolver resolver = new CrowdDeadlockResolver(orca);
        int steps = 0;
        while (orca.x(a) < orca.x(b) && steps < 200) {
            orca.step();
            resolver.update(0.05);
            steps++;
        }
        assertTrue(steps * 0.05 < 2.5, "passing took " + steps * 0.05 + " s");
    }

    @Test
    void lineFormationKeepsShapeThroughARightAngleTurn() {
        FormationController formation = new FormationController(FormationController.Shape.LINE, 2, p -> p);
        double speed = 2;
        double dt = 0.05;
        double radius = 6;
        FormationController.Point leader = new FormationController.Point(0, 0);
        double heading = 0;
        FormationController.Point[] followers = {formation.slot(0, 2, leader, heading),
            formation.slot(1, 2, leader, heading)};
        double[] travelled = new double[2];
        int steps = (int) (radius * Math.PI / 2 / speed / dt);
        for (int s = 0; s < steps; s++) {
            FormationController.Point[] before = {formation.slot(0, 2, leader, heading),
                formation.slot(1, 2, leader, heading)};
            heading += speed * dt / radius;
            leader = new FormationController.Point(leader.x() + Math.cos(heading) * speed * dt,
                    leader.z() + Math.sin(heading) * speed * dt);
            for (int i = 0; i < 2; i++) {
                FormationController.Point slot = formation.slot(i, 2, leader, heading);
                FormationController.Point next = formation.follow(followers[i], before[i], slot, 4, dt);
                travelled[i] += Math.hypot(next.x() - followers[i].x(), next.z() - followers[i].z());
                followers[i] = next;
                assertTrue(Math.hypot(next.x() - slot.x(), next.z() - slot.z()) < 0.2, "follower " + i + " left");
            }
        }
        double leaderWay = steps * speed * dt;
        assertTrue(travelled[0] < leaderWay * 0.8, "inner slot slows down: " + travelled[0]);
        assertTrue(travelled[1] > leaderWay * 1.2, "outer slot catches up: " + travelled[1]);
    }

    @Test
    void shadowHalvesSightAndCrouchingInGrassLeavesFortyPercent() {
        assertEquals(0.5, LightLevel.factor(0.1), 1e-9);
        assertEquals(1.0, LightLevel.factor(0.9), 1e-9);
        StealthProfile open = new StealthProfile(false, false, 1);
        StealthProfile hidden = new StealthProfile(true, true, 1);
        assertEquals(0.4, hidden.visibility(), 1e-9);
        assertEquals(0, hidden.accumulate(0, 8.1, 20, 1, 1, 1), 1e-9);
        assertTrue(hidden.accumulate(0, 7.9, 20, 1, 1, 1) > 0);
        assertTrue(open.accumulate(0, 19, 20, 1, 1, 1) > 0);
        assertEquals(0, open.accumulate(0, 10.1, 20, 0.1, 1, 1), 1e-9);
    }

    @Test
    void openDoorCarriesSoundBetterThanTheClosedWall() {
        AabbSoundOcclusion wall = new AabbSoundOcclusion()
                .addWall(-5, -2, -0.1, 5, 2, 0.1, SoundMaterial.CONCRETE);
        PortalSoundOcclusion sound = new PortalSoundOcclusion(wall);
        PortalSoundOcclusion.Door door = sound.addDoor(6, 0, 0);
        double open = sound.lossDb(0, 0, -3, 0, 0, 3);
        assertTrue(open < 12, "around the corner: " + open);
        door.setOpen(false);
        assertEquals(30, sound.lossDb(0, 0, -3, 0, 0, 3), 1e-9);
    }

    @Test
    void alertnessEscalatesDecaysAndReportsEveryTransition() {
        AlertnessStateMachine guard = new AlertnessStateMachine();
        List<String> events = new ArrayList<>();
        guard.addListener(t -> events.add(t.from() + ">" + t.to()));
        guard.stimulus(AlertnessStateMachine.Stimulus.GLIMPSE);
        guard.stimulus(AlertnessStateMachine.Stimulus.NOISE);
        guard.stimulus(AlertnessStateMachine.Stimulus.SIGHT);
        guard.update(3);
        guard.update(20);
        assertEquals(List.of("UNAWARE>SUSPICIOUS", "SUSPICIOUS>INVESTIGATING", "INVESTIGATING>COMBAT",
                "COMBAT>SEARCHING", "SEARCHING>UNAWARE"), events);
    }

    @Test
    void silentTakedownStaysUnknownUntilTheBodyIsFound() {
        SquadKnowledge squad = new SquadKnowledge(15, 1, 2);
        squad.place(1, 0, 0, false);
        squad.place(2, 5, 0, false);
        squad.place(3, 100, 0, false);
        squad.remove(1);
        squad.report(1, 0, 0, 0);
        squad.update(10);
        assertTrue(squad.knowledge(2).isEmpty(), "the victim reports nothing");
        squad.place(3, 2, 0, false);
        squad.report(3, 0, 0, 20);
        squad.update(20.5);
        assertTrue(squad.knowledge(2).isEmpty(), "the shout is still on its way");
        squad.update(21);
        assertEquals(20, squad.knowledge(2).orElseThrow().seenAt());
        squad.place(4, 500, 0, false);
        squad.report(2, 1, 1, 30);
        squad.update(99);
        assertTrue(squad.knowledge(4).isEmpty(), "out of shouting range and no radio");
    }

    @Test
    void smartObjectSlotsAreExclusiveAndReleased() {
        SmartObject chair = new SmartObject("chair", List.of(new SmartObject.Anchor(0, 0, 0)),
                BehaviorTreeProgram.builder().action(0).build());
        assertEquals(0, chair.reserve(1).orElseThrow());
        assertTrue(chair.reserve(2).isEmpty());
        assertEquals(0, chair.reserve(1).orElseThrow());
        chair.release(1);
        assertEquals(0, chair.reserve(2).orElseThrow());
    }

    @Test
    void substituteTakesOverTheNightWatchTheNextDay() {
        RoleRoster roster = new RoleRoster();
        DailySchedule nights = new DailySchedule(List.of(new DailySchedule.Entry(0, Anchor.WORK)));
        roster.define("nightwatch", nights, List.of(7, 8));
        roster.setAvailable(7, false);
        assertEquals(7, roster.holder("nightwatch").orElseThrow(), "only from the next day on");
        roster.startDay();
        assertEquals(8, roster.holder("nightwatch").orElseThrow());
        assertEquals(nights, roster.scheduleOf(8).orElseThrow());
        assertFalse(roster.scheduleOf(7).isPresent());
    }

    @Test
    void payingTheBountyReturnsTheStandingToNeutral() {
        FactionReputationSystem reputation = new FactionReputationSystem();
        reputation.registerFaction("town", 0);
        BountyLedger ledger = new BountyLedger(reputation, 5);
        ledger.commit("town", 50, 100);
        assertEquals(-50, reputation.reputation("town"));
        assertEquals(BountyLedger.Standing.HOSTILE, ledger.standing("town"));
        assertEquals(40, ledger.payBounty("town", 40));
        assertEquals(20, ledger.payBounty("town", 120));
        assertEquals(0, reputation.reputation("town"));
        assertEquals(BountyLedger.Standing.NEUTRAL, ledger.standing("town"));
        ledger.commit("town", 10, 0);
        ledger.elapse(1);
        assertEquals(-5, reputation.reputation("town"));
        ledger.elapse(10);
        assertEquals(0, reputation.reputation("town"));
    }
}
