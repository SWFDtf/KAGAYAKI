package de.swfdtf.audio;

import org.lwjgl.openal.AL10;

import java.util.HashMap;
import java.util.Map;

/**
 * OpenAL-Ausgabe für {@link VirtualVoiceSystem} ({@code #2096}). Braucht einen aktiven AL-Kontext im
 * aufrufenden Thread; die Klang-Kennung ist der AL-Buffer.
 */
public final class OpenAlVoiceBackend implements VirtualVoiceSystem.Backend, AutoCloseable {

    /** Erzeugt eine neue Instanz. */
    public OpenAlVoiceBackend() {
        // Nichts zu initialisieren.
    }

    /** {@code AL_SAMPLE_OFFSET} aus OpenAL 1.1. */
    private static final int SAMPLE_OFFSET = 0x1025;

    private final Map<Integer, Integer> sources = new HashMap<>();

    @Override
    public void start(int voice, int sound, long offsetFrames, float gain) {
        int source = AL10.alGenSources();
        AL10.alSourcei(source, AL10.AL_BUFFER, sound);
        AL10.alSourcei(source, AL10.AL_LOOPING, AL10.AL_TRUE);
        AL10.alSourcef(source, AL10.AL_GAIN, gain);
        AL10.alSourcei(source, SAMPLE_OFFSET, (int) offsetFrames);
        AL10.alSourcePlay(source);
        sources.put(voice, source);
    }

    @Override
    public void gain(int voice, float gain) {
        Integer source = sources.get(voice);
        if (source != null) {
            AL10.alSourcef(source, AL10.AL_GAIN, gain);
        }
    }

    @Override
    public void stop(int voice) {
        Integer source = sources.remove(voice);
        if (source != null) {
            AL10.alSourceStop(source);
            AL10.alDeleteSources(source);
        }
    }

    @Override
    public void close() {
        for (Integer voice : java.util.List.copyOf(sources.keySet())) {
            stop(voice);
        }
    }
}
