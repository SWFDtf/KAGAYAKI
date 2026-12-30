package de.swfdtf.audio;

import java.util.EnumMap;
import java.util.Map;

/**
 * Prioritätenkette für gleichzeitige Stimmen ({@code #2102}): Solange eine höhere Rolle spricht, wird
 * jede niedrigere um einen festen Betrag abgesenkt.
 */
public final class VoicePriorityDucker {

    /** Rollen, die wichtigste zuerst. */
    public enum Role {
        /** Hauptfigur. */
        PROTAGONIST,
        /** Erzählstimme. */
        NARRATOR,
        /** Nebenfigur. */
        NPC,
        /** Funk und Hintergrundgerede. */
        RADIO
    }

    private final Map<Role, Integer> active = new EnumMap<>(Role.class);
    private final Map<Role, Double> gains = new EnumMap<>(Role.class);
    private final double duckedGain;
    private final double attack;
    private final double release;

    /**
     * Erzeugt die Kette.
     *
     * @param sampleRate Abtastrate in Hz
     * @param duckDb     Absenkung in dB (positiv), typisch 9
     */
    public VoicePriorityDucker(float sampleRate, double duckDb) {
        this.duckedGain = Math.pow(10, -Math.abs(duckDb) / 20);
        this.attack = EnvelopeFollower.coefficient(sampleRate, 0.03);
        this.release = EnvelopeFollower.coefficient(sampleRate, 0.25);
    }

    /**
     * Meldet den Beginn einer Stimme.
     *
     * @param role Rolle
     */
    public void start(Role role) {
        active.merge(role, 1, Integer::sum);
    }

    /**
     * Meldet das Ende einer Stimme.
     *
     * @param role Rolle
     */
    public void stop(Role role) {
        active.computeIfPresent(role, (r, n) -> n > 1 ? n - 1 : null);
    }

    /**
     * Zielpegel einer Rolle.
     *
     * @param role Rolle
     * @return 1 oder der abgesenkte Pegel
     */
    public double targetGain(Role role) {
        for (Role other : active.keySet()) {
            if (other.compareTo(role) < 0) {
                return duckedGain;
            }
        }
        return 1.0;
    }

    /**
     * Wendet den geglätteten Pegel auf den Submix einer Rolle an.
     *
     * @param role   Rolle
     * @param data   Samples, an Ort und Stelle
     * @param frames Anzahl Frames
     */
    public void process(Role role, float[] data, int frames) {
        double gain = gains.getOrDefault(role, 1.0);
        double goal = targetGain(role);
        double step = goal < gain ? attack : release;
        for (int i = 0; i < frames; i++) {
            gain += (goal - gain) * step;
            data[i] *= (float) gain;
        }
        gains.put(role, gain);
    }
}
