package de.swfdtf.ui;

import de.swfdtf.core.EngineEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Benannte Marker auf der Zeitachse, die beim Abspielen Ereignisse auslösen ({@code #1271}). */
public final class TimelineCues {

    /** Was ein Marker auslöst. */
    public enum Action {
        /** {@code play sfx}. */
        PLAY_SFX,
        /** {@code screen}. */
        SCREEN,
        /** Benutzerdefiniertes Signal. */
        EVENT
    }

    /**
     * Marker und zugleich das beim Durchlaufen ausgelöste Ereignis.
     *
     * @param name     Markername
     * @param time     Sekunden ({@code >= 0})
     * @param action   Art
     * @param argument Asset-Pfad, Screen-Name oder Signalnutzlast
     */
    public record Cue(String name, double time, Action action, String argument) implements EngineEvent {
        /** Prüft Name und Zeit. */
        public Cue {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(action, "action");
            if (!(time >= 0.0)) {
                throw new IllegalArgumentException("time muss >= 0 sein: " + time);
            }
        }
    }

    private final List<Cue> cues = new ArrayList<>();

    /** Zeitachse ohne Marker. */
    public TimelineCues() {
    }

    /**
     * Fügt einen Marker hinzu.
     *
     * @param cue Marker
     */
    public void add(Cue cue) {
        cues.add(Objects.requireNonNull(cue, "cue"));
        cues.sort(Comparator.comparingDouble(Cue::time));
    }

    /**
     * Alle Marker nach Zeit.
     *
     * @return unveränderliche Sicht
     */
    public List<Cue> cues() {
        return Collections.unmodifiableList(cues);
    }

    /**
     * Löst alle Marker im Intervall {@code (from, to]} aus; lückenlos aneinandergereihte Intervalle feuern jeden
     * Marker genau einmal.
     *
     * @param from Start (exklusiv; {@code -1} zu Beginn der Wiedergabe)
     * @param to   Ende (inklusiv)
     * @param sink Empfänger, z. B. {@code bus::publish}
     */
    public void fire(double from, double to, Consumer<? super Cue> sink) {
        for (Cue cue : cues) {
            if (cue.time() > from && cue.time() <= to) {
                sink.accept(cue);
            }
        }
    }
}
