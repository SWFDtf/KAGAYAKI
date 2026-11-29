package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Gestapelter Input-Kontext (z. B. {@code Gameplay}, {@code UI}, {@code Vehicle}, {@code Dialogue}) für den
 * {@link InputActionStack} ({@code #2422}).
 *
 * <p>Ein Set ist entweder <em>durchlässig</em> (nicht definierte Aktionen werden an tiefere Sets weitergereicht)
 * oder <em>blockierend</em> (tiefere Sets erhalten nichts mehr, typisch für modale Dialoge).</p>
 *
 * @param name          eindeutiger Name
 * @param priority      Priorität (höher = weiter oben; bei Gleichstand gewinnt das zuletzt gepushte Set)
 * @param bindings      Aktion → Steuer-IDs in Deklarationsreihenfolge
 * @param consumesInput ob ausgelöste Aktionen ihre Steuerelemente verbrauchen
 * @param blocking      ob tiefere Sets blockiert werden
 */
public record InputActionSet(String name, int priority, Map<String, List<String>> bindings, boolean consumesInput,
                             boolean blocking) implements InputActionContext {

    /**
     * Validiert und kopiert die Bindungen defensiv.
     *
     * @param name          eindeutiger Name
     * @param priority      Priorität
     * @param bindings      Aktion → Steuer-IDs
     * @param consumesInput Consume-Semantik
     * @param blocking      blockierend
     */
    public InputActionSet {
        Objects.requireNonNull(name, "name");
        bindings = copyBindings(bindings);
    }

    /**
     * Startet einen Builder (Priorität 0, verbrauchend, durchlässig).
     *
     * @param name Name des Sets
     * @return Builder
     */
    public static Builder builder(String name) {
        return new Builder(name);
    }

    static Map<String, List<String>> copyBindings(Map<String, List<String>> bindings) {
        Objects.requireNonNull(bindings, "bindings");
        Map<String, List<String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : bindings.entrySet()) {
            if (e.getValue().isEmpty()) {
                throw new IllegalArgumentException("Aktion ohne Steuerelement: " + e.getKey());
            }
            copy.put(Objects.requireNonNull(e.getKey()), List.copyOf(e.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    /** Fluent-Builder für {@link InputActionSet}. */
    public static final class Builder {

        private final String name;
        private final Map<String, List<String>> bindings = new LinkedHashMap<>();
        private int priority;
        private boolean consumesInput = true;
        private boolean blocking;

        private Builder(String name) {
            this.name = Objects.requireNonNull(name, "name");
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
         * Markiert das Set als blockierend.
         *
         * @param value {@code true} für blockierend
         * @return dieser Builder
         */
        public Builder blocking(boolean value) {
            this.blocking = value;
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
         * Erzeugt das Set.
         *
         * @return unveränderliches Set
         */
        public InputActionSet build() {
            return new InputActionSet(name, priority, bindings, consumesInput, blocking);
        }
    }
}
