package de.swfdtf.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Ereignisgetriebene Laufzeit für {@link QuestDefinition}s ({@code #4041}, {@code #4042}, {@code #4043}).
 *
 * <p>Das Journal abonniert die Eingangsereignisse des {@link QuestEventBus} genau einmal je Typ; ein Ereignis
 * erreicht nur die Ziele der aktiven Phasen, deren {@link ObjectiveTrigger} auf diesen Typ gebunden ist — es gibt
 * kein Polling pro Frame. Fortschritt meldet {@link QuestEvent.ObjectiveProgressed} (je Inkrement), Abschluss
 * sofort {@link QuestEvent.ObjectiveCompleted}. Danach werden die Übergänge der Phase geprüft (die erste erfüllte
 * gewinnt). Scheitert ein Pflichtziel, wechselt die Quest nach {@link Status#FAILED} und die Folge-Quests der
 * {@link QuestDefinition.FailTransition}s werden aktiviert. Beim Abschluss wird die Haupt-Belohnung und für jedes
 * abgeschlossene optionale Ziel dessen Bonus-Belohnung ({@link QuestEvent.RewardGranted}) ausgeschüttet.</p>
 */
public final class QuestJournal {

    /** Quest-Status. */
    public enum Status {
        /** Gesperrt, bis eine Kante sie freischaltet. */
        LOCKED,
        /** Registriert, nicht begonnen. */
        INACTIVE,
        /** Läuft. */
        ACTIVE,
        /** Regulär abgeschlossen. */
        COMPLETED,
        /** Gescheitert. */
        FAILED
    }

    /**
     * Sichtbarer Journal-Eintrag eines Ziels.
     *
     * @param objectiveId Ziel
     * @param title       Titel
     * @param optional    optional
     * @param progress    Zählerstand
     * @param target      Zielwert
     * @param done        abgeschlossen
     * @param failed      gescheitert
     */
    public record JournalEntry(String objectiveId, String title, boolean optional, int progress, int target,
                               boolean done, boolean failed) {
    }

    private static final class Run {
        private final QuestDefinition def;
        private Status status;
        private String phase;
        private final Map<String, Integer> progress = new HashMap<>();
        private final Set<String> done = new HashSet<>();
        private final Set<String> failed = new HashSet<>();

        private Run(QuestDefinition def, Status status) {
            this.def = def;
            this.status = status;
        }
    }

    private final QuestEventBus bus;
    private final Map<String, Run> runs = new LinkedHashMap<>();
    private final Set<Class<? extends QuestEvent>> subscribed = new HashSet<>();

    /**
     * Erzeugt ein Journal am Bus.
     *
     * @param bus Ereignis-Bus
     */
    public QuestJournal(QuestEventBus bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    /**
     * Registriert eine Quest.
     *
     * @param def    Definition
     * @param locked {@code true} = {@link Status#LOCKED} (nur über Kanten aktivierbar), sonst {@link Status#INACTIVE}
     */
    public void register(QuestDefinition def, boolean locked) {
        if (runs.putIfAbsent(def.id(), new Run(def, locked ? Status.LOCKED : Status.INACTIVE)) != null) {
            throw new IllegalArgumentException("Quest bereits registriert: " + def.id());
        }
        for (String phaseId : def.phaseIds()) {
            for (String o : def.phase(phaseId).objectives()) {
                QuestDefinition.Objective obj = def.objective(o);
                bind(obj.trigger().eventType());
                if (obj.failTrigger() != null) {
                    bind(obj.failTrigger().eventType());
                }
            }
        }
    }

    /**
     * Startet eine nicht begonnene Quest.
     *
     * @param questId Quest
     * @throws IllegalStateException wenn die Quest nicht {@link Status#INACTIVE} ist
     */
    public void start(String questId) {
        Run run = run(questId);
        if (run.status != Status.INACTIVE) {
            throw new IllegalStateException("Quest nicht startbar (" + run.status + "): " + questId);
        }
        activate(run);
    }

    /**
     * Alle angemeldeten Quests in Anmeldereihenfolge ({@code #2001}).
     *
     * @return Quest-IDs
     */
    public List<String> questIds() {
        return List.copyOf(runs.keySet());
    }

    /**
     * Liefert den Status.
     *
     * @param questId Quest
     * @return Status
     */
    public Status status(String questId) {
        return run(questId).status;
    }

    /**
     * Liefert die aktive bzw. letzte Phase.
     *
     * @param questId Quest
     * @return Phasen-ID oder {@code null}, wenn nie aktiv
     */
    public String phase(String questId) {
        return run(questId).phase;
    }

    /**
     * Liefert den Zählerstand eines Ziels.
     *
     * @param questId     Quest
     * @param objectiveId Ziel
     * @return Zählerstand
     */
    public int progress(String questId, String objectiveId) {
        return run(questId).progress.getOrDefault(objectiveId, 0);
    }

    /**
     * Liefert die im Journal sichtbaren Ziele der aktiven bzw. letzten Phase; verborgene Ziele erst ab Fortschritt.
     *
     * @param questId Quest
     * @return Einträge in Deklarationsreihenfolge
     */
    public List<JournalEntry> journal(String questId) {
        Run run = run(questId);
        List<JournalEntry> out = new ArrayList<>();
        if (run.phase == null) {
            return out;
        }
        for (String o : run.def.phase(run.phase).objectives()) {
            QuestDefinition.Objective obj = run.def.objective(o);
            int p = run.progress.getOrDefault(o, 0);
            boolean revealed = p > 0 || run.done.contains(o) || run.failed.contains(o);
            if (!obj.hidden() || revealed) {
                out.add(new JournalEntry(o, obj.title(), obj.kind() == QuestDefinition.ObjectiveKind.OPTIONAL, p,
                        obj.target(), run.done.contains(o), run.failed.contains(o)));
            }
        }
        return out;
    }

    private void bind(Class<? extends QuestEvent> type) {
        if (subscribed.add(type)) {
            bus.subscribe(type, this::onEvent);
        }
    }

    private void onEvent(QuestEvent event) {
        for (Run run : List.copyOf(runs.values())) {
            if (run.status != Status.ACTIVE) {
                continue;
            }
            String phase = run.phase;
            for (String o : run.def.phase(phase).objectives()) {
                if (run.status != Status.ACTIVE || !phase.equals(run.phase)) {
                    break;
                }
                if (run.done.contains(o) || run.failed.contains(o)) {
                    continue;
                }
                QuestDefinition.Objective obj = run.def.objective(o);
                if (obj.failTrigger() != null && obj.failTrigger().eventType() == event.getClass()
                        && obj.failTrigger().increment(event) > 0) {
                    fail(run, obj);
                } else if (obj.trigger().eventType() == event.getClass()) {
                    int inc = obj.trigger().increment(event);
                    if (inc > 0) {
                        progress(run, obj, inc);
                    }
                }
            }
        }
    }

    private void progress(Run run, QuestDefinition.Objective obj, int inc) {
        int value = Math.min(obj.target(), run.progress.getOrDefault(obj.id(), 0) + inc);
        run.progress.put(obj.id(), value);
        bus.publish(new QuestEvent.ObjectiveProgressed(run.def.id(), obj.id(), value, obj.target()));
        if (value >= obj.target()) {
            run.done.add(obj.id());
            bus.publish(new QuestEvent.ObjectiveCompleted(run.def.id(), obj.id(),
                    obj.kind() == QuestDefinition.ObjectiveKind.OPTIONAL));
            evaluate(run);
        }
    }

    private void fail(Run run, QuestDefinition.Objective obj) {
        run.failed.add(obj.id());
        bus.publish(new QuestEvent.ObjectiveFailed(run.def.id(), obj.id()));
        if (obj.kind() != QuestDefinition.ObjectiveKind.REQUIRED) {
            return;
        }
        setStatus(run, Status.FAILED);
        for (QuestDefinition.FailTransition f : run.def.failTransitions()) {
            if (f.objectiveId().equals(obj.id())) {
                f.unlockQuests().forEach(this::unlock);
            }
        }
    }

    private void evaluate(Run run) {
        while (run.status == Status.ACTIVE) {
            QuestDefinition.Transition chosen = null;
            for (QuestDefinition.Transition t : run.def.transitions(run.phase)) {
                if (t.when().test(run.done::contains)) {
                    chosen = t;
                    break;
                }
            }
            if (chosen == null) {
                return;
            }
            if (chosen.toPhase() == null) {
                complete(run);
                return;
            }
            String from = run.phase;
            run.phase = chosen.toPhase();
            bus.publish(new QuestEvent.PhaseChanged(run.def.id(), from, run.phase));
        }
    }

    private void complete(Run run) {
        setStatus(run, Status.COMPLETED);
        if (run.def.reward() != null) {
            bus.publish(new QuestEvent.RewardGranted(run.def.id(), run.def.reward(), false));
        }
        for (String phaseId : run.def.phaseIds()) {
            for (String o : run.def.phase(phaseId).objectives()) {
                QuestDefinition.Objective obj = run.def.objective(o);
                if (obj.bonusReward() != null && run.done.contains(o)) {
                    bus.publish(new QuestEvent.RewardGranted(run.def.id(), obj.bonusReward(), true));
                }
            }
        }
        run.def.unlockOnSuccess().forEach(this::unlock);
    }

    private void unlock(String questId) {
        Run target = run(questId);
        if (target.status == Status.LOCKED || target.status == Status.INACTIVE) {
            activate(target);
        }
    }

    private void activate(Run run) {
        run.phase = run.def.startPhase();
        setStatus(run, Status.ACTIVE);
        evaluate(run);
    }

    private void setStatus(Run run, Status to) {
        Status from = run.status;
        run.status = to;
        bus.publish(new QuestEvent.QuestStatusChanged(run.def.id(), from, to));
    }

    private Run run(String questId) {
        Run run = runs.get(questId);
        if (run == null) {
            throw new IllegalArgumentException("Unbekannte Quest: " + questId);
        }
        return run;
    }
}
