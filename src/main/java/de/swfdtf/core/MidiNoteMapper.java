package de.swfdtf.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Bildet MIDI-Noten auf Aktionen mit Anschlagstärke ab ({@code #2522}).
 */
public final class MidiNoteMapper {

    /**
     * Ausgelöste Aktion.
     *
     * @param action   Name
     * @param strength Anschlag in {@code (0, 1]}
     */
    public record Hit(String action, float strength) {
    }

    private final Map<Integer, String> notes = new HashMap<>();

    /** Erzeugt eine leere Zuordnung. */
    public MidiNoteMapper() {
    }

    /**
     * Belegt eine Note.
     *
     * @param note   Notennummer
     * @param action Aktion
     */
    public void map(int note, String action) {
        notes.put(note, Objects.requireNonNull(action, "action"));
    }

    /**
     * Wertet eine kurze MIDI-Nachricht aus.
     *
     * @param status Statusbyte
     * @param note   Notennummer
     * @param velocity Anschlag; {@code 0} gilt als Loslassen
     * @return Treffer nur bei {@code NoteOn} auf belegter Note
     */
    public Optional<Hit> receive(int status, int note, int velocity) {
        String action = notes.get(note);
        if ((status & 0xF0) != 0x90 || velocity <= 0 || action == null) {
            return Optional.empty();
        }
        return Optional.of(new Hit(action, Math.min(127, velocity) / 127.0f));
    }
}
