package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.state.ObjectiveTrigger;
import de.swfdtf.state.QuestCondition;
import de.swfdtf.state.QuestDefinition;
import de.swfdtf.state.QuestEvent;
import de.swfdtf.state.QuestEventBus;
import de.swfdtf.state.QuestJournal;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link QuestJournalViewModel} und {@link QuestJournalPanel} ({@code #4044}). */
class QuestJournalViewModelTest {

    private final QuestEventBus bus = new QuestEventBus();
    private final QuestJournal journal = new QuestJournal(bus);
    private final QuestJournalViewModel model = new QuestJournalViewModel(journal, bus);

    private void register(String id) {
        journal.register(QuestDefinition.builder(id)
                .objective(QuestDefinition.Objective.required("talk",
                        new ObjectiveTrigger.LocationObjective("inn"), 1))
                .objective(QuestDefinition.Objective.required("hunt",
                        new ObjectiveTrigger.LocationObjective("wood"), 1))
                .phase(new QuestDefinition.Phase("p1", List.of("talk"),
                        List.of(new QuestDefinition.Transition(QuestCondition.done("talk"), "p2"))))
                .phase(new QuestDefinition.Phase("p2", List.of("hunt"), List.of()))
                .build(), false);
        journal.start(id);
    }

    @Test
    void phaseChangePutsNewLogEntryOnTopAndChecksCompletedObjectives() {
        QuestJournalPanel panel = new QuestJournalPanel(model);
        panel.layout(new Rect2f(0.0f, 0.0f, 600.0f, 800.0f));
        register("wolf");
        assertFalse(checkbox(panel, "talk").isChecked());

        bus.publish(new QuestEvent.LocationEntered("inn"));

        QuestJournalViewModel.QuestView quest = model.quests(QuestJournalViewModel.Category.ACTIVE).get(0);
        assertEquals("p2", quest.phases().get(0).phaseId());
        assertEquals("Neue Phase: p2", quest.phases().get(0).log().get(0));
        assertTrue(quest.phases().get(1).objectives().get(0).checked());
        assertFalse(quest.phases().get(0).objectives().get(0).checked());
        TextWidget top = (TextWidget) panel.getChildren().stream()
                .filter(TextWidget.class::isInstance).findFirst().orElseThrow();
        assertEquals("Neue Phase: p2", top.getText());
        assertTrue(checkbox(panel, "talk").isChecked());
        assertFalse(checkbox(panel, "hunt").isChecked());
        assertTrue(top.getBounds().y() < checkbox(panel, "talk").getBounds().y());

        bus.publish(new QuestEvent.LocationEntered("wood"));

        assertTrue(model.quests(QuestJournalViewModel.Category.ACTIVE).isEmpty());
        QuestJournalViewModel.QuestView done = model.quests(QuestJournalViewModel.Category.COMPLETED).get(0);
        assertEquals("Quest abgeschlossen", done.phases().get(0).log().get(0));
        assertTrue(done.phases().get(0).objectives().get(0).checked());
        assertTrue(panel.getChildren().isEmpty());
        panel.showCategory(QuestJournalViewModel.Category.COMPLETED);
        assertTrue(checkbox(panel, "hunt").isChecked());
    }

    @Test
    void pinToggleSortsPinnedQuestsFirst() {
        register("a");
        register("b");
        QuestJournalPanel panel = new QuestJournalPanel(model);
        assertTrue(model.togglePin("b"));
        assertEquals("b", model.quests(QuestJournalViewModel.Category.ACTIVE).get(0).questId());
        ((TextButton) panel.getChildren().get(0)).click();
        assertEquals("a", model.quests(QuestJournalViewModel.Category.ACTIVE).get(0).questId());
        assertThrows(IllegalArgumentException.class, () -> model.togglePin("x"));
    }

    @Test
    void failedObjectiveMovesQuestToFailed() {
        journal.register(QuestDefinition.builder("escort")
                .objective(QuestDefinition.Objective.required("arrive",
                        new ObjectiveTrigger.LocationObjective("city"), 1)
                        .failingOn(new ObjectiveTrigger.LocationObjective("cliff")))
                .phase(new QuestDefinition.Phase("p", List.of("arrive"), List.of()))
                .build(), false);
        journal.start("escort");
        bus.publish(new QuestEvent.LocationEntered("cliff"));
        QuestJournalViewModel.QuestView quest = model.quests(QuestJournalViewModel.Category.FAILED).get(0);
        assertTrue(quest.phases().get(0).objectives().get(0).failed());
        assertEquals("Quest gescheitert", quest.phases().get(0).log().get(0));
    }

    private static Checkbox checkbox(QuestJournalPanel panel, String label) {
        return panel.getChildren().stream()
                .filter(Checkbox.class::isInstance).map(Checkbox.class::cast)
                .filter(c -> c.getLabel().equals(label)).findFirst().orElseThrow();
    }
}
