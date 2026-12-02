package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4041}, {@code #4042}, {@code #4043}: AND/OR-Gates, optionale/verborgene Ziele, Event-Bus. */
class QuestJournalTest {

    private final QuestEventBus bus = new QuestEventBus();
    private final QuestJournal journal = new QuestJournal(bus);
    private final List<QuestEvent> events = new ArrayList<>();

    QuestJournalTest() {
        for (Class<? extends QuestEvent> t : List.of(QuestEvent.ObjectiveProgressed.class,
                QuestEvent.ObjectiveCompleted.class, QuestEvent.ObjectiveFailed.class,
                QuestEvent.QuestStatusChanged.class, QuestEvent.RewardGranted.class)) {
            bus.subscribe(t, events::add);
        }
    }

    /** #4041: Scheitert das Eskort-Ziel, wird die Quest {@code FAILED} und der Rache-Folgepfad aktiviert. */
    @Test
    void failedEscortFailsQuestAndActivatesRevengePath() {
        journal.register(QuestDefinition.builder("escort")
                .objective(QuestDefinition.Objective.required("reach_town",
                        new ObjectiveTrigger.LocationObjective("town"), 1)
                        .failingOn(new ObjectiveTrigger.KillObjective("merchant")))
                .phase(new QuestDefinition.Phase("travel", List.of("reach_town"), List.of()))
                .onFail("reach_town", "revenge")
                .onSuccess("reward_trip")
                .build(), false);
        journal.register(QuestDefinition.builder("revenge")
                .objective(QuestDefinition.Objective.required("kill_bandits",
                        new ObjectiveTrigger.KillObjective("bandit"), 2))
                .phase(new QuestDefinition.Phase("hunt", List.of("kill_bandits"), List.of()))
                .build(), true);
        journal.register(QuestDefinition.builder("reward_trip")
                .objective(QuestDefinition.Objective.required("visit", new ObjectiveTrigger.LocationObjective("x"), 1))
                .phase(new QuestDefinition.Phase("p", List.of("visit"), List.of()))
                .build(), true);
        journal.start("escort");
        assertEquals(QuestJournal.Status.ACTIVE, journal.status("escort"));
        assertEquals(QuestJournal.Status.LOCKED, journal.status("revenge"));

        bus.publish(new QuestEvent.EntityKilled("npc", "merchant"));

        assertEquals(QuestJournal.Status.FAILED, journal.status("escort"));
        assertEquals(QuestJournal.Status.ACTIVE, journal.status("revenge"));
        assertEquals("hunt", journal.phase("revenge"));
        assertEquals(QuestJournal.Status.LOCKED, journal.status("reward_trip"));
        assertTrue(events.contains(new QuestEvent.ObjectiveFailed("escort", "reach_town")));
        assertTrue(events.contains(new QuestEvent.QuestStatusChanged("escort", QuestJournal.Status.ACTIVE,
                QuestJournal.Status.FAILED)));
        // Der Rache-Pfad ist tatsächlich spielbar, die gescheiterte Quest reagiert nicht mehr.
        bus.publish(new QuestEvent.LocationEntered("town"));
        assertEquals(QuestJournal.Status.FAILED, journal.status("escort"));
        bus.publish(new QuestEvent.EntityKilled("bandit", "b1"));
        bus.publish(new QuestEvent.EntityKilled("bandit", "b2"));
        assertEquals(QuestJournal.Status.COMPLETED, journal.status("revenge"));
    }

    /** #4041: {@code AnyOf}/{@code AllOf}/{@code AtLeastN} verzweigen in alternative Phasen. */
    @Test
    void combinedGatesBranchPhases() {
        QuestDefinition def = QuestDefinition.builder("heist")
                .objective(QuestDefinition.Objective.required("bribe", new ObjectiveTrigger.ItemObjective("gold"), 5))
                .objective(QuestDefinition.Objective.required("sneak",
                        new ObjectiveTrigger.LocationObjective("roof"), 1))
                .objective(QuestDefinition.Objective.required("a", new ObjectiveTrigger.DialogueFlagObjective("a"), 1))
                .objective(QuestDefinition.Objective.required("b", new ObjectiveTrigger.DialogueFlagObjective("b"), 1))
                .objective(QuestDefinition.Objective.required("c", new ObjectiveTrigger.DialogueFlagObjective("c"), 1))
                .phase(new QuestDefinition.Phase("entry", List.of("bribe", "sneak"), List.of(
                        new QuestDefinition.Transition(QuestCondition.anyOf("bribe", "sneak"), "vault"))))
                .phase(new QuestDefinition.Phase("vault", List.of("a", "b", "c"), List.of(
                        new QuestDefinition.Transition(QuestCondition.allOf("a", "b", "c"), null),
                        new QuestDefinition.Transition(QuestCondition.atLeast(2, "a", "b", "c"), "escape"))))
                .phase(new QuestDefinition.Phase("escape", List.of(), List.of(
                        new QuestDefinition.Transition(new QuestCondition.AllOf(List.of()), null))))
                .build();
        journal.register(def, false);
        journal.start("heist");
        bus.publish(new QuestEvent.ItemAcquired("gold", 2));
        assertEquals("entry", journal.phase("heist"));
        bus.publish(new QuestEvent.LocationEntered("roof"));
        assertEquals("vault", journal.phase("heist"));
        bus.publish(new QuestEvent.DialogueFlagSet("a", true));
        bus.publish(new QuestEvent.DialogueFlagSet("b", false));
        assertEquals("vault", journal.phase("heist"));
        bus.publish(new QuestEvent.DialogueFlagSet("c", true));
        assertEquals("escape", journal.phase("heist"));
        assertEquals(QuestJournal.Status.COMPLETED, journal.status("heist"));
        assertThrows(IllegalStateException.class, () -> QuestDefinition.builder("loop")
                .objective(QuestDefinition.Objective.required("x", new ObjectiveTrigger.LocationObjective("x"), 1))
                .phase(new QuestDefinition.Phase("p1", List.of("x"), List.of(
                        new QuestDefinition.Transition(QuestCondition.done("x"), "p2"))))
                .phase(new QuestDefinition.Phase("p2", List.of(), List.of(
                        new QuestDefinition.Transition(new QuestCondition.AllOf(List.of()), "p1"))))
                .build());
    }

    private QuestDefinition treasureQuest() {
        return QuestDefinition.builder("treasure")
                .objective(QuestDefinition.Objective.required("map", new ObjectiveTrigger.ItemObjective("map"), 1))
                .objective(QuestDefinition.Objective.required("dig", new ObjectiveTrigger.LocationObjective("x"), 1))
                .objective(QuestDefinition.Objective.optional("gems", new ObjectiveTrigger.ItemObjective("gem"), 3,
                        "bonus_gem_pouch").asHidden())
                .phase(new QuestDefinition.Phase("search", List.of("map", "dig", "gems"), List.of()))
                .reward("gold_100")
                .build();
    }

    /** #4042: Hauptziele ohne optionales Ziel beenden die Quest regulär, ohne Bonus. */
    @Test
    void mainObjectivesWithoutOptionalCompleteRegularly() {
        journal.register(treasureQuest(), false);
        journal.start("treasure");
        assertEquals(List.of("map", "dig"), journal.journal("treasure").stream()
                .map(QuestJournal.JournalEntry::objectiveId).toList());
        bus.publish(new QuestEvent.ItemAcquired("map", 1));
        bus.publish(new QuestEvent.LocationEntered("x"));
        assertEquals(QuestJournal.Status.COMPLETED, journal.status("treasure"));
        List<QuestEvent.RewardGranted> rewards = rewards();
        assertEquals(List.of(new QuestEvent.RewardGranted("treasure", "gold_100", false)), rewards);
    }

    /** #4042: mit optionalem (verborgenem) Ziel zusätzlich die Bonus-Belohnung; sichtbar erst ab Fortschritt. */
    @Test
    void optionalObjectiveAddsBonusRewardAndHiddenRevealsOnProgress() {
        journal.register(treasureQuest(), false);
        journal.start("treasure");
        bus.publish(new QuestEvent.ItemAcquired("gem", 1));
        List<QuestJournal.JournalEntry> visible = journal.journal("treasure");
        assertEquals(3, visible.size());
        assertTrue(visible.get(2).optional());
        assertEquals(1, visible.get(2).progress());
        bus.publish(new QuestEvent.ItemAcquired("gem", 2));
        assertEquals(QuestJournal.Status.ACTIVE, journal.status("treasure"));
        bus.publish(new QuestEvent.ItemAcquired("map", 1));
        bus.publish(new QuestEvent.LocationEntered("x"));
        assertEquals(QuestJournal.Status.COMPLETED, journal.status("treasure"));
        assertEquals(List.of(new QuestEvent.RewardGranted("treasure", "gold_100", false),
                new QuestEvent.RewardGranted("treasure", "bonus_gem_pouch", true)), rewards());
    }

    /** #4043: 3 besiegte Gegner inkrementieren den KillObjective-Zähler exakt dreimal; bei 3/3 sofort Completed. */
    @Test
    void killObjectiveCountsExactlyThreeAndFiresCompletedImmediately() {
        journal.register(QuestDefinition.builder("wolves")
                .objective(QuestDefinition.Objective.required("kill", new ObjectiveTrigger.KillObjective("wolf"), 3))
                .objective(QuestDefinition.Objective.required("report",
                        new ObjectiveTrigger.LocationObjective("village"), 1))
                .phase(new QuestDefinition.Phase("hunt", List.of("kill"), List.of(
                        new QuestDefinition.Transition(QuestCondition.done("kill"), "back"))))
                .phase(new QuestDefinition.Phase("back", List.of("report"), List.of()))
                .build(), false);
        journal.start("wolves");
        int[] progressAtCompletion = {-1};
        bus.subscribe(QuestEvent.ObjectiveCompleted.class,
                e -> progressAtCompletion[0] = journal.progress("wolves", e.objectiveId()));
        bus.publish(new QuestEvent.EntityKilled("rabbit", "r1"));
        bus.publish(new QuestEvent.ItemAcquired("wolf", 1));
        bus.publish(new QuestEvent.EntityKilled("wolf", "w1"));
        bus.publish(new QuestEvent.EntityKilled("wolf", "w2"));
        assertFalse(events.stream().anyMatch(e -> e instanceof QuestEvent.ObjectiveCompleted));
        bus.publish(new QuestEvent.EntityKilled("wolf", "w3"));
        // Unmittelbar im selben publish-Aufruf: Abschluss-Event mit Zähler 3/3.
        assertEquals(3, progressAtCompletion[0]);
        bus.publish(new QuestEvent.EntityKilled("wolf", "w4"));

        List<QuestEvent.ObjectiveProgressed> increments = events.stream()
                .filter(e -> e instanceof QuestEvent.ObjectiveProgressed)
                .map(e -> (QuestEvent.ObjectiveProgressed) e).toList();
        assertEquals(List.of(new QuestEvent.ObjectiveProgressed("wolves", "kill", 1, 3),
                new QuestEvent.ObjectiveProgressed("wolves", "kill", 2, 3),
                new QuestEvent.ObjectiveProgressed("wolves", "kill", 3, 3)), increments);
        assertEquals(List.of(new QuestEvent.ObjectiveCompleted("wolves", "kill", false)), events.stream()
                .filter(e -> e instanceof QuestEvent.ObjectiveCompleted).toList());
        assertEquals("back", journal.phase("wolves"));
        // Reaktive Bindung: genau ein Journal-Abonnement je Eingangs-Ereignistyp, kein Polling.
        assertEquals(1, bus.listenerCount(QuestEvent.EntityKilled.class));
    }

    private List<QuestEvent.RewardGranted> rewards() {
        return events.stream().filter(e -> e instanceof QuestEvent.RewardGranted)
                .map(e -> (QuestEvent.RewardGranted) e).toList();
    }
}
