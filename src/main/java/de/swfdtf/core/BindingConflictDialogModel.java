package de.swfdtf.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Daten für den Konflikt-Dialog beim Neubelegen ({@code #2500}).
 *
 * @param action    Aktion, die neu belegt wird
 * @param setName   ihr Action-Set
 * @param control   gewünschtes Steuerelement
 * @param conflicts bereits belegte Stellen in allen geprüften Sets
 */
public record BindingConflictDialogModel(String action, String setName, String control, List<Conflict> conflicts) {

    /** Auswahl im Dialog. */
    public enum Choice {
        /** Tauschen: die andere Aktion bekommt die bisherige Belegung. */
        SWAP,
        /** Doppelt belegen. */
        DUPLICATE,
        /** Abbrechen. */
        CANCEL
    }

    /**
     * Eine bestehende Belegung.
     *
     * @param setName Action-Set
     * @param action  Aktion
     */
    public record Conflict(String setName, String action) {
    }

    /** Kopiert die Konfliktliste. */
    public BindingConflictDialogModel {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(setName, "setName");
        Objects.requireNonNull(control, "control");
        conflicts = List.copyOf(conflicts);
    }

    /**
     * Prüft eine neue Belegung gegen alle Sets.
     *
     * @param sets    übergeordnete und parallele Sets einschließlich des eigenen
     * @param setName Set der Aktion
     * @param action  Aktion
     * @param control gewünschtes Steuerelement
     * @return Dialogdaten, leer ohne Konflikt
     */
    public static Optional<BindingConflictDialogModel> check(List<InputActionSet> sets, String setName, String action,
            String control) {
        List<Conflict> found = new ArrayList<>();
        for (InputActionSet set : sets) {
            set.bindings().forEach((other, controls) -> {
                if (controls.contains(control) && !(set.name().equals(setName) && other.equals(action))) {
                    found.add(new Conflict(set.name(), other));
                }
            });
        }
        return found.isEmpty() ? Optional.empty()
                : Optional.of(new BindingConflictDialogModel(action, setName, control, found));
    }

    /**
     * Wendet die Auswahl an.
     *
     * @param sets   dieselben Sets wie bei {@link #check}
     * @param choice Auswahl
     * @return neue Sets in gleicher Reihenfolge
     */
    public List<InputActionSet> apply(List<InputActionSet> sets, Choice choice) {
        if (choice == Choice.CANCEL) {
            return List.copyOf(sets);
        }
        List<String> current = sets.stream()
                .filter(set -> set.name().equals(setName))
                .map(set -> set.bindings().getOrDefault(action, List.of()))
                .findFirst().orElse(List.of());
        // Nur Belegungen derselben Geräteart werden ersetzt; die übrigen bleiben erhalten.
        List<String> replaced = current.stream()
                .filter(old -> !old.equals(control) && isPad(old) == isPad(control))
                .toList();
        List<InputActionSet> result = new ArrayList<>();
        for (InputActionSet set : sets) {
            Map<String, List<String>> bindings = new LinkedHashMap<>(set.bindings());
            if (choice == Choice.SWAP) {
                for (Conflict conflict : conflicts) {
                    if (!conflict.setName().equals(set.name())) {
                        continue;
                    }
                    List<String> swapped = new ArrayList<>(bindings.get(conflict.action()));
                    swapped.remove(control);
                    swapped.addAll(replaced);
                    if (swapped.isEmpty()) {
                        bindings.remove(conflict.action());
                    } else {
                        bindings.put(conflict.action(), swapped.stream().distinct().toList());
                    }
                }
            }
            if (set.name().equals(setName)) {
                List<String> updated = new ArrayList<>(bindings.getOrDefault(action, List.of()));
                updated.removeAll(replaced);
                updated.remove(control);
                updated.add(control);
                bindings.put(action, updated);
            }
            result.add(new InputActionSet(set.name(), set.priority(), bindings, set.consumesInput(), set.blocking()));
        }
        return result;
    }

    private static boolean isPad(String controlId) {
        return controlId.startsWith("pad:") || controlId.startsWith("axis") || controlId.startsWith("hold:pad:");
    }
}
