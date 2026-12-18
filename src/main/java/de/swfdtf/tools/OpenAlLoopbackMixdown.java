package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALCCapabilities;
import org.lwjgl.openal.SOFTHRTF;
import org.lwjgl.openal.SOFTLoopback;
import org.lwjgl.openal.SOFTOutputLimiter;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.List;
import java.util.Objects;

/**
 * Rendert Stimmen über das echte OpenAL-Backend ohne Audiogerät in einen Float-Puffer ({@code #3246}). Dafür dient die
 * Erweiterung {@code ALC_SOFT_loopback}: der Mixer läuft deterministisch und schneller als Echtzeit,
 * HRTF und Ausgangs-Limiter sind abgeschaltet, damit der Puffer den reinen Mixdown zeigt.
 */
public final class OpenAlLoopbackMixdown {

    /** Kanalzahl des Mixdowns (Stereo). */
    public static final int CHANNELS = 2;

    private static final int BLOCK_FRAMES = 4096;

    /**
     * Eine Mono-Stimme des Mixdowns.
     *
     * @param audio Quelle (mono, 16-Bit-PCM wird hochgeladen)
     * @param gain  Quellenlautstärke (&ge; 0)
     * @param pan   Stereoposition von {@code -1} (links) bis {@code 1} (rechts)
     */
    public record Voice(AudioDecoder.DecodedAudio audio, float gain, float pan) {

        /** Prüft Kanalzahl, Lautstärke und Panning. */
        public Voice {
            Objects.requireNonNull(audio, "audio");
            if (audio.channels() != 1) {
                throw new IllegalArgumentException("Nur Mono-Stimmen: " + audio.channels() + " Kanäle");
            }
            if (!(gain >= 0.0f) || !(pan >= -1.0f && pan <= 1.0f)) {
                throw new IllegalArgumentException("gain/pan außerhalb des Bereichs: " + gain + "/" + pan);
            }
        }
    }

    private OpenAlLoopbackMixdown() {
    }

    /**
     * Prüft, ob die OpenAL-Bibliothek Loopback-Rendering mit Stereo-Float anbietet.
     *
     * @param sampleRate Abtastrate in Hz
     * @return {@code true} wenn {@link #render} lauffähig ist
     */
    public static boolean isSupported(int sampleRate) {
        long device = MemoryUtil.NULL;
        try {
            device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((java.nio.ByteBuffer) null);
            if (device == MemoryUtil.NULL) {
                return false;
            }
            ALCCapabilities caps = ALC.createCapabilities(device);
            return caps.ALC_SOFT_loopback && SOFTLoopback.alcIsRenderFormatSupportedSOFT(device, sampleRate,
                    SOFTLoopback.ALC_STEREO_SOFT, SOFTLoopback.ALC_FLOAT_SOFT);
        } catch (Throwable t) {
            return false;
        } finally {
            if (device != MemoryUtil.NULL) {
                ALC10.alcCloseDevice(device);
            }
        }
    }

    /**
     * Rendert alle Stimmen gleichzeitig ab Zeitpunkt 0 und liefert den Stereo-Mixdown.
     *
     * @param voices     Stimmen (mindestens eine)
     * @param sampleRate Abtastrate in Hz
     * @param frames     Anzahl zu rendernder Frames ({@code > 0})
     * @return interleaved Stereo-Samples ({@code frames * 2})
     * @throws IllegalStateException wenn OpenAL kein Loopback-Rendering anbietet oder ein OpenAL-Fehler auftritt
     */
    public static float[] render(List<Voice> voices, int sampleRate, int frames) {
        if (voices.isEmpty() || frames <= 0 || sampleRate <= 0) {
            throw new IllegalArgumentException("Ungültige Mixdown-Parameter");
        }
        long device = SOFTLoopback.alcLoopbackOpenDeviceSOFT((java.nio.ByteBuffer) null);
        if (device == MemoryUtil.NULL) {
            throw new IllegalStateException("Kein OpenAL-Loopback-Gerät");
        }
        long context = MemoryUtil.NULL;
        int[] sources = new int[voices.size()];
        int[] buffers = new int[voices.size()];
        try {
            ALCCapabilities caps = ALC.createCapabilities(device);
            if (!caps.ALC_SOFT_loopback || !SOFTLoopback.alcIsRenderFormatSupportedSOFT(device, sampleRate,
                    SOFTLoopback.ALC_STEREO_SOFT, SOFTLoopback.ALC_FLOAT_SOFT)) {
                throw new IllegalStateException("OpenAL ohne Stereo-Float-Loopback");
            }
            context = createContext(device, caps, sampleRate);
            AL.createCapabilities(caps);
            AL10.alGetError();
            startVoices(voices, sources, buffers);
            float[] out = new float[frames * CHANNELS];
            FloatBuffer block = MemoryUtil.memAllocFloat(BLOCK_FRAMES * CHANNELS);
            try {
                for (int done = 0; done < frames; done += BLOCK_FRAMES) {
                    int n = Math.min(BLOCK_FRAMES, frames - done);
                    block.clear();
                    SOFTLoopback.alcRenderSamplesSOFT(device, block, n);
                    block.limit(n * CHANNELS);
                    block.get(out, done * CHANNELS, n * CHANNELS);
                }
            } finally {
                MemoryUtil.memFree(block);
            }
            int error = AL10.alGetError();
            if (error != AL10.AL_NO_ERROR) {
                throw new IllegalStateException("OpenAL-Fehler 0x" + Integer.toHexString(error));
            }
            return out;
        } finally {
            release(device, context, sources, buffers);
        }
    }

    private static long createContext(long device, ALCCapabilities caps, int sampleRate) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer attrs = stack.mallocInt(12);
            attrs.put(ALC10.ALC_FREQUENCY).put(sampleRate);
            attrs.put(SOFTLoopback.ALC_FORMAT_CHANNELS_SOFT).put(SOFTLoopback.ALC_STEREO_SOFT);
            attrs.put(SOFTLoopback.ALC_FORMAT_TYPE_SOFT).put(SOFTLoopback.ALC_FLOAT_SOFT);
            if (caps.ALC_SOFT_HRTF) {
                attrs.put(SOFTHRTF.ALC_HRTF_SOFT).put(ALC10.ALC_FALSE);
            }
            if (caps.ALC_SOFT_output_limiter) {
                attrs.put(SOFTOutputLimiter.ALC_OUTPUT_LIMITER_SOFT).put(ALC10.ALC_FALSE);
            }
            attrs.put(0).flip();
            long context = ALC10.alcCreateContext(device, attrs);
            if (context == MemoryUtil.NULL || !ALC10.alcMakeContextCurrent(context)) {
                throw new IllegalStateException("OpenAL-Kontext nicht aktivierbar");
            }
            return context;
        }
    }

    private static void startVoices(List<Voice> voices, int[] sources, int[] buffers) {
        AL10.alListener3f(AL10.AL_POSITION, 0.0f, 0.0f, 0.0f);
        AL10.alListenerf(AL10.AL_GAIN, 1.0f);
        for (int i = 0; i < voices.size(); i++) {
            Voice voice = voices.get(i);
            buffers[i] = AL10.alGenBuffers();
            sources[i] = AL10.alGenSources();
            ShortBuffer pcm = MemoryUtil.memAllocShort(voice.audio().pcm16().length);
            try {
                pcm.put(voice.audio().pcm16()).flip();
                AL10.alBufferData(buffers[i], AL10.AL_FORMAT_MONO16, pcm, voice.audio().sampleRate());
            } finally {
                MemoryUtil.memFree(pcm);
            }
            float z = -(float) Math.sqrt(1.0 - voice.pan() * voice.pan());
            AL10.alSourcei(sources[i], AL10.AL_BUFFER, buffers[i]);
            AL10.alSourcei(sources[i], AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSource3f(sources[i], AL10.AL_POSITION, voice.pan(), 0.0f, z);
            AL10.alSourcef(sources[i], AL10.AL_GAIN, voice.gain());
        }
        for (int source : sources) {
            AL10.alSourcePlay(source);
        }
    }

    private static void release(long device, long context, int[] sources, int[] buffers) {
        try {
            for (int source : sources) {
                if (source != 0) {
                    AL10.alDeleteSources(source);
                }
            }
            for (int buffer : buffers) {
                if (buffer != 0) {
                    AL10.alDeleteBuffers(buffer);
                }
            }
        } finally {
            ALC10.alcMakeContextCurrent(MemoryUtil.NULL);
            if (context != MemoryUtil.NULL) {
                ALC10.alcDestroyContext(context);
            }
            ALC10.alcCloseDevice(device);
        }
    }
}
