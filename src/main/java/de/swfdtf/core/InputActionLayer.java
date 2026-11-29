package de.swfdtf.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Additiver Input-Layer (z. B. {@code AimingLayer}), der über einem Eltern-{@link InputActionSet} liegt und nur die
 * selbst definierten Aktionen überschattet ({@code #2422}). Alle übrigen Aktionen des Eltern-Sets bleiben aktiv.
 * Ein Layer wirkt nur, solange sein Eltern-Set im {@link InputActionStack} liegt.
 *
 * @param name          eindeutiger Name
 * @param parentSet     Name des Eltern-Sets
 * @param priority      Priorität unter den Layern desselben Sets (höher = weiter oben)
 * @param bindings      Aktion → Steuer-IDs in Deklarationsreihenfolge
 * @param consumesInput ob ausgelöste Aktionen ihre Steuerelemente verbrauchen
 */
public record InputActionLayer(String name, String parentSet, int priority, Map<String, List<String>> bindings,
                               boolean consumesInput) implements InputActionContext {

    /**
     * Validiert und kopiert die Bindungen defensiv.
     *
     * @param name          eindeutiger Name
     * @param parentSet     Eltern-Set
     * @param priority      Priorität
     * @param bindings      Aktion → Steuer-IDs
     * @param consumesInput Consume-Semantik
     */
    public InputActionLayer {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(parentSet, "parentSet");
        bindings = InputActionSet.copyBindings(bindings);
    }

    /**
     * Startet einen Builder (Priorität 0, verbrauchend).
     *
     * @param name      Name des Layers
     * @param parentSet Name des Eltern-Sets
     * @return Builder
     */
    public static Builder builder(String name, String parentSet) {
        return new Builder(name, parentSet);
    }

    /** Fluent-Builder für {@link InputActionLayer}. */
    public static final class Builder {

        private final String name;
        private final String parentSet;
        private final Map<String, List<String>> bindings = new LinkedHashMap<>();
        private int priority;
        private boolean consumesInput = true;

        private Builder(String name, String parentSet) {
            this.name = Objects.requireNonNull(name, "name");
            this.parentSet = Objects.requireNonNull(parentSet, "parentSet");
        }

        /**
         * Setzt die Priorität.
         *
         * @param value Priorität
         * @return dieser Builder
         */
        public Builder priority(int value) {
            this.priority = value;
            return this;
        }

        /**
         * Setzt die Consume-Semantik.
         *
         * @param value {@code true}, wenn ausgelöste Aktionen Steuerelemente verbrauchen
         * @return dieser Builder
         */
        public Builder consumesInput(boolean value) {
            this.consumesInput = value;
            return this;
        }

        /**
         * Bindet eine Aktion an ein oder mehrere Steuerelemente (weitere Aufrufe ergänzen).
         *
         * @param action   Aktionsname
         * @param controls Steuer-IDs
         * @return dieser Builder
         */
        public Builder bind(String action, String... controls) {
            bindings.computeIfAbsent(action, k -> new ArrayList<>()).addAll(List.of(controls));
            return this;
        }

        /**
         * Erzeugt den Layer.
         *
         * @return unveränderlicher Layer
         */
        public InputActionLayer build() {
            return new InputActionLayer(name, parentSet, priority, bindings, consumesInput);
        }
    }
}
