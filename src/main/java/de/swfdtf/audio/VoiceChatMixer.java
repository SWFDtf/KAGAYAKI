package de.swfdtf.audio;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;

/**
 * Lautstärke und Bus je Mitspieler ({@code #2160}). Für stumme Spieler wird das Paket gar nicht erst dekodiert.
 */
public final class VoiceChatMixer {

    /** Ziel eines Spielers. */
    public enum Channel {
        /** Räumlich in der Nähe. */
        PROXIMITY,
        /** Team-Funk. */
        TEAM_RADIO
    }

    private record Setting(float volume, Channel channel) {
    }

    private static final Setting DEFAULT = new Setting(1, Channel.PROXIMITY);

    private final Map<Integer, Setting> settings = new HashMap<>();

    /** Erzeugt einen Mischer, in dem alle Spieler voll in der Nähe zu hören sind. */
    public VoiceChatMixer() {
    }

    /**
     * Stellt einen Spieler ein.
     *
     * @param player  Spielernummer
     * @param volume  {@code 0..1}
     * @param channel Ziel
     */
    public void set(int player, float volume, Channel channel) {
        settings.put(player, new Setting(Math.clamp(volume, 0, 1), channel));
    }

    /**
     * Mischt die Stimmen eines Blocks.
     *
     * @param players   sendende Spieler
     * @param decode    dekodiert den Block eines Spielers
     * @param proximity Ausgang Nähe, wird überschrieben
     * @param radio     Ausgang Funk gleicher Länge, wird überschrieben
     */
    public void mix(int[] players, IntFunction<float[]> decode, float[] proximity, float[] radio) {
        java.util.Arrays.fill(proximity, 0);
        java.util.Arrays.fill(radio, 0);
        for (int player : players) {
            Setting setting = settings.getOrDefault(player, DEFAULT);
            if (setting.volume() <= 0) {
                continue;
            }
            float[] voice = decode.apply(player);
            float[] out = setting.channel() == Channel.TEAM_RADIO ? radio : proximity;
            for (int i = 0; i < Math.min(out.length, voice.length); i++) {
                out[i] += setting.volume() * voice[i];
            }
        }
    }
}
