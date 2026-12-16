package de.swfdtf.state;

import java.util.Objects;

/**
 * Spiel- und Quest-Ereignisse des {@link QuestEventBus} ({@code #4043}). Eingangsereignisse ({@link EntityKilled},
 * {@link ItemAcquired}, {@link LocationEntered}, {@link DialogueFlagSet}) treiben Quest-Ziele reaktiv an;
 * Ausgangsereignisse ({@link ObjectiveProgressed}, {@link ObjectiveCompleted}, {@link ObjectiveFailed},
 * {@link QuestStatusChanged}, {@link PhaseChanged}, {@link RewardGranted}) meldet das {@link QuestJournal}.
 */
public sealed interface QuestEvent {

    /**
     * Eine Entität wurde besiegt.
     *
     * @param entityType Gegnertyp (z. B. {@code wolf})
     * @param entityId   Instanz-ID
     */
    record EntityKilled(String entityType, String entityId) implements QuestEvent {
        /** Prüft die Komponenten. */
        public EntityKilled {
            Objects.requireNonNull(entityType, "entityType");
            Objects.requireNonNull(entityId, "entityId");
        }
    }

    /**
     * Gegenstände wurden erhalten.
     *
     * @param itemId Gegenstands-ID
     * @param count  Anzahl ({@code >= 1})
     */
    record ItemAcquired(String itemId, int count) implements QuestEvent {
        /** Prüft die Komponenten. */
        public ItemAcquired {
            Objects.requireNonNull(itemId, "itemId");
            if (count < 1) {
                throw new IllegalArgumentException("count < 1: " + count);
            }
        }
    }

    /**
     * Ein Ort wurde betreten.
     *
     * @param locationId Orts-ID
     */
    record LocationEntered(String locationId) implements QuestEvent {
        /** Prüft die Komponenten. */
        public LocationEntered {
            Objects.requireNonNull(locationId, "locationId");
        }
    }

    /**
     * Ein Dialog-Flag wurde gesetzt.
     *
     * @param flag  Flag-Name
     * @param value neuer Wert
     */
    record DialogueFlagSet(String flag, boolean value) implements QuestEvent {
        /** Prüft die Komponenten. */
        public DialogueFlagSet {
            Objects.requireNonNull(flag, "flag");
        }
    }

    /**
     * Fortschritt eines zählenden Quest-Ziels (ein Ereignis je Inkrement).
     *
     * @param questId     Quest
     * @param objectiveId Ziel
     * @param progress    neuer Zählerstand
     * @param target      Zielwert
     */
    record ObjectiveProgressed(String questId, String objectiveId, int progress, int target) implements QuestEvent {
    }

    /**
     * Ein Quest-Ziel wurde abgeschlossen.
     *
     * @param questId     Quest
     * @param objectiveId Ziel
     * @param optional    {@code true} bei optionalem Ziel
     */
    record ObjectiveCompleted(String questId, String objectiveId, boolean optional) implements QuestEvent {
    }

    /**
     * Ein Quest-Ziel ist gescheitert.
     *
     * @param questId     Quest
     * @param objectiveId Ziel
     */
    record ObjectiveFailed(String questId, String objectiveId) implements QuestEvent {
    }

    /**
     * Statuswechsel einer Quest.
     *
     * @param questId Quest
     * @param from    alter Status
     * @param to      neuer Status
     */
    record QuestStatusChanged(String questId, QuestJournal.Status from, QuestJournal.Status to) implements QuestEvent {
    }

    /**
     * Eine aktive Quest ist in eine neue Phase gewechselt ({@code #4044}).
     *
     * @param questId Quest
     * @param from    alte Phase
     * @param to      neue Phase
     */
    record PhaseChanged(String questId, String from, String to) implements QuestEvent {
    }

    /**
     * Eine Belohnung wurde ausgeschüttet.
     *
     * @param questId  Quest
     * @param rewardId Belohnung
     * @param bonus    {@code true} bei Bonus-Belohnung eines optionalen Ziels
     */
    record RewardGranted(String questId, String rewardId, boolean bonus) implements QuestEvent {
    }
}
