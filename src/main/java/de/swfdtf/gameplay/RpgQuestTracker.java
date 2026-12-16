package de.swfdtf.gameplay;

import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Quest- und Dialogzustandsautomat für Top-Down-RPGs ({@code #3029}). Quests bestehen aus Stufen mit
 * Zielzählern; sind alle Ziele einer Stufe erfüllt, steigt die Quest auf und meldet das konfigurierte
 * {@code .vjava}-Label an den Hook. Nach der letzten Stufe werden die Belohnungen genau einmal gutgeschrieben.
 *
 * <p>Der Tracker hält selbst keinen Laufzeitzustand: Status, Stufe, Zähler und Kontostände stehen unter
 * {@code rpgquest.*} im {@link StateStore} und werden dadurch von Save/Load ({@code .ksav}) und Rollback erfasst.</p>
 */
public final class RpgQuestTracker {

    private static final String PREFIX = "rpgquest.";

    /** Status einer Quest. */
    public enum Status {
        /** Nicht angenommen. */
        INACTIVE,
        /** Angenommen und offen. */
        ACTIVE,
        /** Erfolgreich abgeschlossen. */
        COMPLETED,
        /** Gescheitert. */
        FAILED
    }

    /**
     * Zählziel.
     *
     * @param id     ID (eindeutig je Stufe, ohne Punkt)
     * @param target benötigter Zählerstand ({@code >= 1})
     */
    public record Objective(String id, int target) {
        /** Prüft die Werte. */
        public Objective {
            requireId(id);
            if (target < 1) {
                throw new IllegalArgumentException("target < 1: " + target);
            }
        }
    }

    /**
     * Queststufe.
     *
     * @param objectives   Ziele, die alle erfüllt sein müssen (nicht leer)
     * @param advanceLabel Label beim Abschluss dieser Stufe ({@code null} = kein Hook)
     */
    public record Stage(List<Objective> objectives, String advanceLabel) {
        /** Kopiert die Ziele. */
        public Stage {
            objectives = List.copyOf(objectives);
            if (objectives.isEmpty()) {
                throw new IllegalArgumentException("Stufe ohne Ziele");
            }
        }
    }

    /**
     * Questdefinition.
     *
     * @param id        ID (ohne Punkt)
     * @param stages    Stufen in Reihenfolge (nicht leer)
     * @param rewards   Belohnungen je Name (z. B. {@code gold}, {@code xp})
     * @param failLabel Label beim Scheitern ({@code null} = kein Hook)
     */
    public record Quest(String id, List<Stage> stages, Map<String, Long> rewards, String failLabel) {
        /** Kopiert und prüft die Werte. */
        public Quest {
            requireId(id);
            stages = List.copyOf(stages);
            rewards = Map.copyOf(rewards);
            if (stages.isEmpty() || rewards.values().stream().anyMatch(v -> v < 0)) {
                throw new IllegalArgumentException("Quest ohne Stufen oder mit negativer Belohnung: " + id);
            }
        }
    }

    private final StateStore state;
    private final Consumer<String> labelHook;
    private final Map<String, Quest> quests = new LinkedHashMap<>();

    /**
     * Erzeugt den Tracker.
     *
     * @param state     Spielzustand
     * @param labelHook Empfänger der {@code .vjava}-Label-Sprünge
     */
    public RpgQuestTracker(StateStore state, Consumer<String> labelHook) {
        this.state = Objects.requireNonNull(state, "state");
        this.labelHook = Objects.requireNonNull(labelHook, "labelHook");
    }

    /**
     * Registriert eine Definition.
     *
     * @param quest Quest
     * @throws IllegalArgumentException bei doppelter ID
     */
    public void register(Quest quest) {
        if (quests.putIfAbsent(quest.id(), quest) != null) {
            throw new IllegalArgumentException("Doppelte Quest: " + quest.id());
        }
    }

    /**
     * Nimmt eine noch nicht begonnene Quest an.
     *
     * @param questId Quest-ID
     * @return {@code true}, wenn angenommen
     */
    public boolean accept(String questId) {
        quest(questId);
        if (status(questId) != Status.INACTIVE) {
            return false;
        }
        state.set(PREFIX + questId + ".status", Status.ACTIVE.name());
        state.set(PREFIX + questId + ".stage", 0);
        return true;
    }

    /**
     * Erhöht einen Zielzähler der aktuellen Stufe (gedeckelt auf das Ziel) und steigt ggf. auf.
     *
     * @param questId     Quest-ID
     * @param objectiveId Ziel-ID
     * @param amount      Zuwachs ({@code >= 1})
     * @return {@code true}, wenn sich der Zähler geändert hat
     */
    public boolean progress(String questId, String objectiveId, int amount) {
        if (amount < 1) {
            throw new IllegalArgumentException("amount < 1: " + amount);
        }
        Quest quest = quest(questId);
        if (status(questId) != Status.ACTIVE) {
            return false;
        }
        int stageIndex = stage(questId);
        Stage stage = quest.stages().get(stageIndex);
        for (Objective objective : stage.objectives()) {
            if (!objective.id().equals(objectiveId)) {
                continue;
            }
            int before = count(questId, stageIndex, objectiveId);
            int after = (int) Math.min(objective.target(), (long) before + amount);
            if (after == before) {
                return false;
            }
            state.set(countKey(questId, stageIndex, objectiveId), after);
            advanceIfDone(quest, stageIndex);
            return true;
        }
        return false;
    }

    /**
     * Lässt eine aktive Quest scheitern.
     *
     * @param questId Quest-ID
     * @return {@code true}, wenn sie aktiv war
     */
    public boolean fail(String questId) {
        Quest quest = quest(questId);
        if (status(questId) != Status.ACTIVE) {
            return false;
        }
        state.set(PREFIX + questId + ".status", Status.FAILED.name());
        fire(quest.failLabel());
        return true;
    }

    /**
     * Liefert den Status.
     *
     * @param questId Quest-ID
     * @return Status
     */
    public Status status(String questId) {
        return Status.valueOf(state.getString(PREFIX + questId + ".status", Status.INACTIVE.name()));
    }

    /**
     * Liefert die aktuelle Stufe.
     *
     * @param questId Quest-ID
     * @return nullbasierter Stufenindex
     */
    public int stage(String questId) {
        return state.getInt(PREFIX + questId + ".stage", 0);
    }

    /**
     * Liefert den Zählerstand eines Ziels.
     *
     * @param questId     Quest-ID
     * @param stageIndex  Stufenindex
     * @param objectiveId Ziel-ID
     * @return Zählerstand
     */
    public int count(String questId, int stageIndex, String objectiveId) {
        return state.getInt(countKey(questId, stageIndex, objectiveId), 0);
    }

    /**
     * Listet die registrierten Quests mit einem Status in Registrierungsreihenfolge.
     *
     * @param status Status
     * @return Quest-IDs
     */
    public List<String> questIds(Status status) {
        List<String> result = new ArrayList<>();
        for (String id : quests.keySet()) {
            if (status(id) == status) {
                result.add(id);
            }
        }
        return result;
    }

    /**
     * Liefert den gutgeschriebenen Stand einer Belohnungsart.
     *
     * @param reward Name
     * @return Betrag
     */
    public long balance(String reward) {
        return state.get(PREFIX + "balance." + reward) instanceof Number n ? n.longValue() : 0L;
    }

    private void advanceIfDone(Quest quest, int stageIndex) {
        Stage stage = quest.stages().get(stageIndex);
        for (Objective objective : stage.objectives()) {
            if (count(quest.id(), stageIndex, objective.id()) < objective.target()) {
                return;
            }
        }
        if (stageIndex + 1 < quest.stages().size()) {
            state.set(PREFIX + quest.id() + ".stage", stageIndex + 1);
        } else {
            state.set(PREFIX + quest.id() + ".status", Status.COMPLETED.name());
            quest.rewards().forEach((name, amount) ->
                    state.set(PREFIX + "balance." + name, Math.addExact(balance(name), amount)));
        }
        // Hook erst nach vollständigem Zustandswechsel, damit Skripte den neuen Stand sehen.
        fire(stage.advanceLabel());
    }

    private void fire(String label) {
        if (label != null) {
            labelHook.accept(label);
        }
    }

    private Quest quest(String id) {
        Quest quest = quests.get(id);
        if (quest == null) {
            throw new IllegalArgumentException("Unbekannte Quest: " + id);
        }
        return quest;
    }

    private static String countKey(String questId, int stageIndex, String objectiveId) {
        return PREFIX + questId + ".count." + stageIndex + "." + objectiveId;
    }

    private static void requireId(String id) {
        if (id == null || id.isEmpty() || id.indexOf('.') >= 0) {
            throw new IllegalArgumentException("Ungültige ID: " + id);
        }
    }
}
