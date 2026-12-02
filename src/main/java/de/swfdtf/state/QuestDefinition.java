package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Unveränderliche Definition einer phasenbasierten Quest ({@code #4041}, {@code #4042}): Phasen bilden einen
 * zyklenfreien Graphen, verbunden über {@link Transition}s mit kombinierten {@link QuestCondition}s
 * ({@code AllOf}/{@code AnyOf}/{@code AtLeastN}); {@link FailTransition}s schalten beim Scheitern eines Ziels
 * alternative Folge-Quests frei. Ziele sind {@link ObjectiveKind#REQUIRED} oder nicht-blockierend
 * {@link ObjectiveKind#OPTIONAL} (mit eigener Bonus-Belohnung) und können {@link Objective#hidden() verborgen} sein.
 * Laufzeit: {@link QuestJournal}.
 */
public final class QuestDefinition {

    /** Art eines Ziels. */
    public enum ObjectiveKind {
        /** Pflichtziel; sein Scheitern lässt die Quest scheitern. */
        REQUIRED,
        /** Nicht-blockierendes optionales Ziel ({@code OptionalObjective}). */
        OPTIONAL
    }

    /**
     * Quest-Ziel.
     *
     * @param id          ID
     * @param title       Journal-Titel
     * @param kind        Pflicht oder optional
     * @param hidden      erst bei Fortschritt im Journal sichtbar
     * @param trigger     Fortschritts-Trigger
     * @param target      Zielwert ({@code >= 1})
     * @param failTrigger Fehlschlag-Trigger oder {@code null}
     * @param bonusReward Bonus-Belohnung (nur optionale Ziele) oder {@code null}
     */
    public record Objective(String id, String title, ObjectiveKind kind, boolean hidden, ObjectiveTrigger trigger,
                            int target, ObjectiveTrigger failTrigger, String bonusReward) {
        /** Prüft die Komponenten. */
        public Objective {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(trigger, "trigger");
            title = title == null ? id : title;
            if (target < 1) {
                throw new IllegalArgumentException("target < 1: " + target);
            }
            if (bonusReward != null && kind != ObjectiveKind.OPTIONAL) {
                throw new IllegalArgumentException("Bonus-Belohnung nur für optionale Ziele: " + id);
            }
        }

        /**
         * Pflichtziel.
         *
         * @param id      ID
         * @param trigger Trigger
         * @param target  Zielwert
         * @return Ziel
         */
        public static Objective required(String id, ObjectiveTrigger trigger, int target) {
            return new Objective(id, id, ObjectiveKind.REQUIRED, false, trigger, target, null, null);
        }

        /**
         * Optionales Ziel mit Bonus-Belohnung.
         *
         * @param id          ID
         * @param trigger     Trigger
         * @param target      Zielwert
         * @param bonusReward Bonus-Belohnung
         * @return Ziel
         */
        public static Objective optional(String id, ObjectiveTrigger trigger, int target, String bonusReward) {
            return new Objective(id, id, ObjectiveKind.OPTIONAL, false, trigger, target, null, bonusReward);
        }

        /**
         * Liefert eine verborgene Kopie.
         *
         * @return Ziel
         */
        public Objective asHidden() {
            return new Objective(id, title, kind, true, trigger, target, failTrigger, bonusReward);
        }

        /**
         * Liefert eine Kopie mit Fehlschlag-Trigger.
         *
         * @param fail Trigger
         * @return Ziel
         */
        public Objective failingOn(ObjectiveTrigger fail) {
            return new Objective(id, title, kind, hidden, trigger, target, fail, bonusReward);
        }
    }

    /**
     * Phasenübergang; die erste erfüllte Transition der aktiven Phase gewinnt.
     *
     * @param when    Bedingung
     * @param toPhase Zielphase oder {@code null} = Quest abgeschlossen
     */
    public record Transition(QuestCondition when, String toPhase) {
        /** Prüft die Komponenten. */
        public Transition {
            Objects.requireNonNull(when, "when");
        }
    }

    /**
     * Phase.
     *
     * @param id          ID
     * @param objectives  Ziele der Phase
     * @param transitions Übergänge; leer = {@code AllOf(Pflichtziele)} schließt die Quest ab
     */
    public record Phase(String id, List<String> objectives, List<Transition> transitions) {
        /** Prüft und kopiert die Komponenten. */
        public Phase {
            Objects.requireNonNull(id, "id");
            objectives = List.copyOf(objectives);
            transitions = List.copyOf(transitions);
        }
    }

    /**
     * Fehlschlag-Kante: scheitert {@code objectiveId}, wechselt die Quest nach {@link QuestJournal.Status#FAILED}
     * und die Folge-Quests werden aktiviert.
     *
     * @param objectiveId  Ziel
     * @param unlockQuests Folge-Quests
     */
    public record FailTransition(String objectiveId, List<String> unlockQuests) {
        /** Prüft und kopiert die Komponenten. */
        public FailTransition {
            Objects.requireNonNull(objectiveId, "objectiveId");
            unlockQuests = List.copyOf(unlockQuests);
        }
    }

    private final String id;
    private final String startPhase;
    private final Map<String, Phase> phases;
    private final Map<String, Objective> objectives;
    private final List<FailTransition> failTransitions;
    private final List<String> unlockOnSuccess;
    private final String reward;

    private QuestDefinition(Builder b, String startPhase) {
        this.id = b.id;
        this.startPhase = startPhase;
        this.phases = Collections.unmodifiableMap(new LinkedHashMap<>(b.phases));
        this.objectives = Map.copyOf(b.objectives);
        this.failTransitions = List.copyOf(b.failTransitions);
        this.unlockOnSuccess = List.copyOf(b.unlockOnSuccess);
        this.reward = b.reward;
    }

    /**
     * Erzeugt einen Builder.
     *
     * @param questId Quest-ID
     * @return Builder
     */
    public static Builder builder(String questId) {
        return new Builder(questId);
    }

    /**
     * Liefert die Quest-ID.
     *
     * @return ID
     */
    public String id() {
        return id;
    }

    /**
     * Liefert die Startphase.
     *
     * @return Phasen-ID
     */
    public String startPhase() {
        return startPhase;
    }

    /**
     * Liefert alle Phasen-IDs in Deklarationsreihenfolge (die erste ist die Startphase).
     *
     * @return Phasen-IDs
     */
    public List<String> phaseIds() {
        return List.copyOf(phases.keySet());
    }

    /**
     * Liefert eine Phase.
     *
     * @param phaseId Phasen-ID
     * @return Phase
     */
    public Phase phase(String phaseId) {
        Phase p = phases.get(phaseId);
        if (p == null) {
            throw new IllegalArgumentException("Unbekannte Phase: " + phaseId);
        }
        return p;
    }

    /**
     * Liefert ein Ziel.
     *
     * @param objectiveId Ziel-ID
     * @return Ziel
     */
    public Objective objective(String objectiveId) {
        Objective o = objectives.get(objectiveId);
        if (o == null) {
            throw new IllegalArgumentException("Unbekanntes Ziel: " + objectiveId);
        }
        return o;
    }

    /**
     * Liefert die Fehlschlag-Kanten.
     *
     * @return Kanten
     */
    public List<FailTransition> failTransitions() {
        return failTransitions;
    }

    /**
     * Liefert die bei Erfolg freigeschalteten Folge-Quests.
     *
     * @return Quest-IDs
     */
    public List<String> unlockOnSuccess() {
        return unlockOnSuccess;
    }

    /**
     * Liefert die Haupt-Belohnung.
     *
     * @return Belohnung oder {@code null}
     */
    public String reward() {
        return reward;
    }

    /**
     * Liefert die effektiven Übergänge einer Phase (leer definiert = alle Pflichtziele schließen die Quest ab).
     *
     * @param phaseId Phase
     * @return Übergänge
     */
    public List<Transition> transitions(String phaseId) {
        Phase p = phase(phaseId);
        if (!p.transitions().isEmpty()) {
            return p.transitions();
        }
        List<QuestCondition> required = new ArrayList<>();
        for (String o : p.objectives()) {
            if (objective(o).kind() == ObjectiveKind.REQUIRED) {
                required.add(QuestCondition.done(o));
            }
        }
        return List.of(new Transition(new QuestCondition.AllOf(required), null));
    }

    /** Builder mit Validierung beim {@link #build()}. */
    public static final class Builder {
        private final String id;
        private final Map<String, Phase> phases = new LinkedHashMap<>();
        private final Map<String, Objective> objectives = new LinkedHashMap<>();
        private final List<FailTransition> failTransitions = new ArrayList<>();
        private final List<String> unlockOnSuccess = new ArrayList<>();
        private String reward;

        private Builder(String id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        /**
         * Fügt ein Ziel hinzu.
         *
         * @param objective Ziel
         * @return dieser Builder
         */
        public Builder objective(Objective objective) {
            if (objectives.putIfAbsent(objective.id(), objective) != null) {
                throw new IllegalArgumentException("Doppeltes Ziel: " + objective.id());
            }
            return this;
        }

        /**
         * Fügt eine Phase hinzu (die erste ist die Startphase).
         *
         * @param phase Phase
         * @return dieser Builder
         */
        public Builder phase(Phase phase) {
            if (phases.putIfAbsent(phase.id(), phase) != null) {
                throw new IllegalArgumentException("Doppelte Phase: " + phase.id());
            }
            return this;
        }

        /**
         * Fügt eine Fehlschlag-Kante hinzu.
         *
         * @param objectiveId  Ziel
         * @param unlockQuests Folge-Quests
         * @return dieser Builder
         */
        public Builder onFail(String objectiveId, String... unlockQuests) {
            failTransitions.add(new FailTransition(objectiveId, List.of(unlockQuests)));
            return this;
        }

        /**
         * Setzt die bei Erfolg freigeschalteten Folge-Quests.
         *
         * @param questIds Quest-IDs
         * @return dieser Builder
         */
        public Builder onSuccess(String... questIds) {
            unlockOnSuccess.addAll(List.of(questIds));
            return this;
        }

        /**
         * Setzt die Haupt-Belohnung.
         *
         * @param rewardId Belohnung
         * @return dieser Builder
         */
        public Builder reward(String rewardId) {
            this.reward = rewardId;
            return this;
        }

        /**
         * Validiert und baut: mindestens eine Phase, bekannte Ziele/Phasen in Phasen, Bedingungen und
         * Fehlschlag-Kanten, jedes Ziel in genau einer Phase, zyklenfreier Phasengraph.
         *
         * @return Definition
         * @throws IllegalArgumentException bei Strukturfehlern
         * @throws IllegalStateException    bei Zyklen
         */
        public QuestDefinition build() {
            if (phases.isEmpty()) {
                throw new IllegalArgumentException("Quest " + id + " hat keine Phase");
            }
            Set<String> assigned = new HashSet<>();
            for (Phase p : phases.values()) {
                for (String o : p.objectives()) {
                    if (!objectives.containsKey(o) || !assigned.add(o)) {
                        throw new IllegalArgumentException("Ziel unbekannt oder mehrfach zugeordnet: " + o);
                    }
                }
                for (Transition t : p.transitions()) {
                    if (t.toPhase() != null && !phases.containsKey(t.toPhase())) {
                        throw new IllegalArgumentException("Unbekannte Zielphase: " + t.toPhase());
                    }
                    Set<String> refs = new HashSet<>();
                    t.when().collectObjectives(refs);
                    if (!p.objectives().containsAll(refs)) {
                        throw new IllegalArgumentException("Bedingung referenziert phasenfremde Ziele: " + refs);
                    }
                }
            }
            for (FailTransition f : failTransitions) {
                if (!objectives.containsKey(f.objectiveId())) {
                    throw new IllegalArgumentException("Fehlschlag-Kante für unbekanntes Ziel: " + f.objectiveId());
                }
            }
            for (String p : phases.keySet()) {
                checkAcyclic(p, new ArrayList<>());
            }
            return new QuestDefinition(this, phases.keySet().iterator().next());
        }

        private void checkAcyclic(String phase, List<String> path) {
            if (path.contains(phase)) {
                throw new IllegalStateException("Zyklus in Quest " + id + ": " + String.join(" -> ", path) + " -> "
                        + phase);
            }
            path.add(phase);
            for (Transition t : phases.get(phase).transitions()) {
                if (t.toPhase() != null) {
                    checkAcyclic(t.toPhase(), path);
                }
            }
            path.remove(path.size() - 1);
        }
    }
}
