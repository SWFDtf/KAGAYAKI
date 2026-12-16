package de.swfdtf.ui;

import de.swfdtf.state.QuestEvent;
import de.swfdtf.state.QuestEventBus;
import de.swfdtf.state.QuestJournal;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reaktives ViewModel des Quest-Journals ({@code #4044}). Es hört auf die Ausgangsereignisse des
 * {@link QuestJournal} und führt je Quest eine Kategorie, den Log-Verlauf pro Phase (neueste Phase und neuester
 * Eintrag zuerst), die Ziel-Häkchen und den Tracking-Pin. Es muss vor dem Start der Quests erzeugt werden, da
 * frühere Ereignisse nicht nachgeholt werden.
 */
public final class QuestJournalViewModel {

    /** Journal-Kategorie. */
    public enum Category {
        /** Laufende Quests. */
        ACTIVE,
        /** Abgeschlossene Quests. */
        COMPLETED,
        /** Gescheiterte Quests. */
        FAILED
    }

    /**
     * Ein Ziel mit Häkchen-Zustand.
     *
     * @param objectiveId Ziel-ID
     * @param title       Titel
     * @param optional    optionales Ziel
     * @param progress    Zählerstand
     * @param target      Zielwert
     * @param checked     abgeschlossen
     * @param failed      gescheitert
     */
    public record ObjectiveView(String objectiveId, String title, boolean optional, int progress, int target,
                                boolean checked, boolean failed) {
    }

    /**
     * Verlauf einer Phase.
     *
     * @param phaseId    Phasen-ID
     * @param log        Log-Einträge, neuester zuerst
     * @param objectives sichtbare Ziele der Phase
     */
    public record PhaseView(String phaseId, List<String> log, List<ObjectiveView> objectives) {
    }

    /**
     * Momentaufnahme einer Quest.
     *
     * @param questId  Quest-ID
     * @param category Kategorie
     * @param pinned   für das Tracking angeheftet
     * @param phases   Phasen, neueste zuerst
     */
    public record QuestView(String questId, Category category, boolean pinned, List<PhaseView> phases) {
    }

    private static final class Phase {
        private final String id;
        private final List<String> log = new ArrayList<>();
        private List<ObjectiveView> objectives = List.of();

        private Phase(String id) {
            this.id = id;
        }
    }

    private static final class Quest {
        private final List<Phase> phases = new ArrayList<>();
        private Category category = Category.ACTIVE;
        private boolean pinned;
    }

    private final QuestJournal journal;
    private final Map<String, Quest> quests = new LinkedHashMap<>();
    private final List<Runnable> listeners = new ArrayList<>();

    /**
     * Erzeugt das ViewModel und abonniert die Journal-Ereignisse.
     *
     * @param journal Quest-Laufzeit
     * @param bus     Ereignisbus des Journals
     */
    public QuestJournalViewModel(QuestJournal journal, QuestEventBus bus) {
        this.journal = Objects.requireNonNull(journal, "journal");
        Objects.requireNonNull(bus, "bus");
        bus.subscribe(QuestEvent.QuestStatusChanged.class, this::onStatus);
        bus.subscribe(QuestEvent.PhaseChanged.class, e -> enterPhase(e.questId(), e.to()));
        bus.subscribe(QuestEvent.ObjectiveProgressed.class, e -> onObjective(e.questId(),
                e.objectiveId() + ": " + e.progress() + "/" + e.target()));
        bus.subscribe(QuestEvent.ObjectiveCompleted.class,
                e -> onObjective(e.questId(), "Ziel erfüllt: " + e.objectiveId()));
        bus.subscribe(QuestEvent.ObjectiveFailed.class,
                e -> onObjective(e.questId(), "Ziel gescheitert: " + e.objectiveId()));
    }

    /**
     * Registriert einen Beobachter, der nach jeder Änderung aufgerufen wird.
     *
     * @param listener Beobachter
     */
    public void addChangeListener(Runnable listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Liefert die Quests einer Kategorie, angeheftete zuerst.
     *
     * @param category Kategorie
     * @return Momentaufnahmen
     */
    public List<QuestView> quests(Category category) {
        List<QuestView> pinned = new ArrayList<>();
        List<QuestView> others = new ArrayList<>();
        quests.forEach((id, quest) -> {
            if (quest.category == category) {
                (quest.pinned ? pinned : others).add(view(id, quest));
            }
        });
        pinned.addAll(others);
        return pinned;
    }

    /**
     * Schaltet den Tracking-Pin um.
     *
     * @param questId im Journal sichtbare Quest
     * @return neuer Pin-Zustand
     * @throws IllegalArgumentException bei unbekannter Quest
     */
    public boolean togglePin(String questId) {
        Quest quest = quests.get(questId);
        if (quest == null) {
            throw new IllegalArgumentException("Quest nicht im Journal: " + questId);
        }
        quest.pinned = !quest.pinned;
        changed();
        return quest.pinned;
    }

    private static QuestView view(String id, Quest quest) {
        List<PhaseView> phases = new ArrayList<>(quest.phases.size());
        for (Phase p : quest.phases) {
            phases.add(new PhaseView(p.id, List.copyOf(p.log), p.objectives));
        }
        return new QuestView(id, quest.category, quest.pinned, List.copyOf(phases));
    }

    private void onStatus(QuestEvent.QuestStatusChanged event) {
        switch (event.to()) {
            case ACTIVE -> {
                quests.computeIfAbsent(event.questId(), id -> new Quest());
                enterPhase(event.questId(), journal.phase(event.questId()));
            }
            case COMPLETED -> finish(event.questId(), Category.COMPLETED, "Quest abgeschlossen");
            case FAILED -> finish(event.questId(), Category.FAILED, "Quest gescheitert");
            default -> {
            }
        }
    }

    private void finish(String questId, Category category, String entry) {
        Quest quest = quests.get(questId);
        if (quest != null) {
            quest.category = category;
            quest.phases.get(0).log.add(0, entry);
            changed();
        }
    }

    private void enterPhase(String questId, String phaseId) {
        Quest quest = quests.get(questId);
        if (quest != null) {
            Phase phase = new Phase(phaseId);
            phase.log.add("Neue Phase: " + phaseId);
            quest.phases.add(0, phase);
            refresh(questId, phase);
            changed();
        }
    }

    private void onObjective(String questId, String entry) {
        Quest quest = quests.get(questId);
        if (quest != null) {
            Phase phase = quest.phases.get(0);
            phase.log.add(0, entry);
            refresh(questId, phase);
            changed();
        }
    }

    private void refresh(String questId, Phase phase) {
        phase.objectives = journal.journal(questId).stream()
                .map(e -> new ObjectiveView(e.objectiveId(), e.title(), e.optional(), e.progress(), e.target(),
                        e.done(), e.failed()))
                .toList();
    }

    private void changed() {
        listeners.forEach(Runnable::run);
    }
}
