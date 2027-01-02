package de.swfdtf.core;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Feste Plätze für Eingabeprofile ({@code #2587}): Die Wahl wendet Totzonen, Kurven und Belegung sofort an.
 */
public final class InputProfileSlots {

    private static final int SLOTS = 8;

    private final InputProfile[] profiles = new InputProfile[SLOTS];
    private final Consumer<InputProfile> apply;

    /**
     * Erzeugt die Instanz.
     *
     * @param apply übernimmt ein Profil in die laufende Eingabe
     */
    public InputProfileSlots(Consumer<InputProfile> apply) {
        this.apply = Objects.requireNonNull(apply, "apply");
    }

    /**
     * Speichert ein Profil.
     *
     * @param slot    Platz ab 1
     * @param profile Profil
     */
    public void store(int slot, InputProfile profile) {
        profiles[Objects.checkIndex(slot - 1, SLOTS)] = Objects.requireNonNull(profile, "profile");
    }

    /**
     * Wählt einen Platz.
     *
     * @param slot Platz ab 1
     * @return {@code false}, wenn er leer ist
     */
    public boolean select(int slot) {
        InputProfile profile = profiles[Objects.checkIndex(slot - 1, SLOTS)];
        if (profile == null) {
            return false;
        }
        apply.accept(profile);
        return true;
    }
}
