package de.swfdtf.audio;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Ändert die Instrumentierung eines laufenden MIDI-Stücks nach Spielvariablen ({@code #2076}). Ein
 * Wechsel wird erst zum nächsten Takt wirksam: stumme Kanäle, neue Programme und Transponierung.
 */
public final class MidiOrchestrator implements SmfSequencer.EventSink {

    /**
     * Instrumentierung.
     *
     * @param programs  Programmnummer je Kanal, die die der Datei ersetzt
     * @param muted     stumme Kanäle
     * @param transpose Halbtöne je Kanal
     */
    public record Arrangement(Map<Integer, Integer> programs, Set<Integer> muted,
                              Map<Integer, Integer> transpose) {
    }

    private static final Arrangement PLAIN = new Arrangement(Map.of(), Set.of(), Map.of());

    private final SmfSequencer.EventSink target;
    private final long barFrames;
    private final Map<String, Arrangement> arrangements = new HashMap<>();
    private final Map<Integer, Integer> filePrograms = new HashMap<>();
    private final Map<Integer, Integer> sounding = new HashMap<>();
    private Arrangement current = PLAIN;
    private Arrangement pending;

    /**
     * Erzeugt den Filter.
     *
     * @param target    Empfänger, etwa ein Synthesizer
     * @param barFrames Länge eines Takts in Frames
     */
    public MidiOrchestrator(SmfSequencer.EventSink target, long barFrames) {
        this.target = target;
        this.barFrames = barFrames;
    }

    /**
     * Legt fest, welche Instrumentierung zu einem Variablenwert gehört.
     *
     * @param value       Wert, etwa {@code mood=night}
     * @param arrangement Instrumentierung
     */
    public void define(String value, Arrangement arrangement) {
        arrangements.put(value, arrangement);
    }

    /**
     * Wählt die Instrumentierung zum nächsten Takt.
     *
     * @param value Wert; unbekannte Werte stellen die der Datei wieder her
     */
    public void select(String value) {
        pending = arrangements.getOrDefault(value, PLAIN);
    }

    /**
     * Rendert einen Block des Sequencers durch den Filter.
     *
     * @param sequencer Quelle
     * @param frames    Blocklänge
     */
    public void render(SmfSequencer sequencer, int frames) {
        long start = sequencer.positionFrames();
        long boundary = Math.floorMod(-start, barFrames);
        if (pending != null && boundary < frames) {
            Arrangement next = pending;
            pending = null;
            boolean[] switched = {false};
            sequencer.render(frames, (kind, channel, d1, d2, offset) -> {
                if (!switched[0] && offset >= boundary) {
                    switchTo(next, (int) boundary);
                    switched[0] = true;
                }
                onEvent(kind, channel, d1, d2, offset);
            });
            if (!switched[0]) {
                switchTo(next, (int) boundary);
            }
        } else {
            sequencer.render(frames, this);
        }
    }

    private void switchTo(Arrangement next, int offset) {
        // Klingende Noten enden mit ihrer bisherigen Tonhöhe.
        sounding.forEach((key, note) ->
                target.onEvent(SmfParser.Kind.NOTE_OFF, key >> 8, note, 0, offset));
        sounding.clear();
        current = next;
        for (int channel = 0; channel < 16; channel++) {
            Integer program = next.programs().getOrDefault(channel, filePrograms.get(channel));
            if (program != null) {
                target.onEvent(SmfParser.Kind.PROGRAM_CHANGE, channel, program, 0, offset);
            }
        }
    }

    @Override
    public void onEvent(SmfParser.Kind kind, int channel, int d1, int d2, int frameOffset) {
        if (kind == SmfParser.Kind.PROGRAM_CHANGE) {
            filePrograms.put(channel, d1);
            target.onEvent(kind, channel, current.programs().getOrDefault(channel, d1), d2, frameOffset);
        } else if (kind == SmfParser.Kind.NOTE_ON && d2 > 0) {
            if (!current.muted().contains(channel)) {
                int note = Math.clamp(d1 + current.transpose().getOrDefault(channel, 0), 0, 127);
                sounding.put(channel << 8 | d1, note);
                target.onEvent(kind, channel, note, d2, frameOffset);
            }
        } else if (kind == SmfParser.Kind.NOTE_OFF || kind == SmfParser.Kind.NOTE_ON) {
            Integer note = sounding.remove(channel << 8 | d1);
            if (note != null) {
                target.onEvent(kind, channel, note, d2, frameOffset);
            }
        } else {
            target.onEvent(kind, channel, d1, d2, frameOffset);
        }
    }
}
