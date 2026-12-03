package de.swfdtf.physics;

/**
 * Empfänger der Trigger-Volume-Ereignisse eines {@link TriggerSystem} ({@code #3638}).
 *
 * <p>Alle Methoden sind leer vorimplementiert; Implementierungen überschreiben nur, was sie brauchen.</p>
 */
public interface TriggerListener {

    /**
     * Ein Körper betritt ein Trigger-Volume (erster Schritt der Überlappung).
     *
     * @param trigger Trigger-Körper
     * @param other   eintretender Körper
     */
    default void onTriggerEnter(RigidBody trigger, RigidBody other) {
    }

    /**
     * Ein Körper bleibt im Trigger-Volume (jeder weitere Schritt der Überlappung).
     *
     * @param trigger Trigger-Körper
     * @param other   verweilender Körper
     */
    default void onTriggerStay(RigidBody trigger, RigidBody other) {
    }

    /**
     * Ein Körper verlässt das Trigger-Volume oder wurde samt Trigger/Körper entfernt (letztes Ereignis des Paars).
     *
     * @param trigger Trigger-Körper (möglicherweise bereits aus der Welt entfernt)
     * @param other   austretender Körper (möglicherweise bereits aus der Welt entfernt)
     */
    default void onTriggerExit(RigidBody trigger, RigidBody other) {
    }
}
