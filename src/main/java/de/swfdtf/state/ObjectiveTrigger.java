package de.swfdtf.state;

import java.util.Objects;

/**
 * Reaktive Bindung eines Quest-Ziels an ein Eingangsereignis des {@link QuestEventBus} ({@code #4043}). Ein
 * Trigger liefert je passendem Ereignis das Fortschritts-Inkrement ({@code 0} = passt nicht). Dieselben Trigger
 * dienen als Fehlschlag-Auslöser ({@link QuestDefinition.Objective#failTrigger()}).
 */
public sealed interface ObjectiveTrigger {

    /**
     * Liefert den gebundenen Ereignistyp.
     *
     * @return Ereignistyp
     */
    Class<? extends QuestEvent> eventType();

    /**
     * Liefert das Inkrement für ein Ereignis.
     *
     * @param event Ereignis
     * @return Inkrement ({@code 0}, wenn das Ereignis nicht passt)
     */
    int increment(QuestEvent event);

    /**
     * Zählt besiegte Entitäten, deren Typ oder ID {@code target} entspricht.
     *
     * @param target Entitätstyp oder -ID
     */
    record KillObjective(String target) implements ObjectiveTrigger {
        /** Prüft die Komponenten. */
        public KillObjective {
            Objects.requireNonNull(target, "target");
        }

        @Override
        public Class<? extends QuestEvent> eventType() {
            return QuestEvent.EntityKilled.class;
        }

        @Override
        public int increment(QuestEvent event) {
            return event instanceof QuestEvent.EntityKilled k
                    && (target.equals(k.entityType()) || target.equals(k.entityId())) ? 1 : 0;
        }
    }

    /**
     * Zählt erhaltene Gegenstände.
     *
     * @param itemId Gegenstands-ID
     */
    record ItemObjective(String itemId) implements ObjectiveTrigger {
        /** Prüft die Komponenten. */
        public ItemObjective {
            Objects.requireNonNull(itemId, "itemId");
        }

        @Override
        public Class<? extends QuestEvent> eventType() {
            return QuestEvent.ItemAcquired.class;
        }

        @Override
        public int increment(QuestEvent event) {
            return event instanceof QuestEvent.ItemAcquired i && itemId.equals(i.itemId()) ? i.count() : 0;
        }
    }

    /**
     * Erfüllt beim Betreten eines Ortes.
     *
     * @param locationId Orts-ID
     */
    record LocationObjective(String locationId) implements ObjectiveTrigger {
        /** Prüft die Komponenten. */
        public LocationObjective {
            Objects.requireNonNull(locationId, "locationId");
        }

        @Override
        public Class<? extends QuestEvent> eventType() {
            return QuestEvent.LocationEntered.class;
        }

        @Override
        public int increment(QuestEvent event) {
            return event instanceof QuestEvent.LocationEntered l && locationId.equals(l.locationId()) ? 1 : 0;
        }
    }

    /**
     * Erfüllt, wenn ein Dialog-Flag auf {@code true} gesetzt wird.
     *
     * @param flag Flag-Name
     */
    record DialogueFlagObjective(String flag) implements ObjectiveTrigger {
        /** Prüft die Komponenten. */
        public DialogueFlagObjective {
            Objects.requireNonNull(flag, "flag");
        }

        @Override
        public Class<? extends QuestEvent> eventType() {
            return QuestEvent.DialogueFlagSet.class;
        }

        @Override
        public int increment(QuestEvent event) {
            return event instanceof QuestEvent.DialogueFlagSet d && flag.equals(d.flag()) && d.value() ? 1 : 0;
        }
    }
}
