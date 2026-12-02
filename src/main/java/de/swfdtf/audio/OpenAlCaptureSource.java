package de.swfdtf.audio;

import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALC11;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;
import java.nio.ShortBuffer;

/**
 * Mono-16-Bit-Aufnahme über {@code ALC_EXT_CAPTURE} ({@code #2048}). Setzt initialisiertes OpenAL
 * ({@code ALC.create()}) voraus; bei fehlender Erweiterung oder fehlendem Gerät liefert {@link #open(int, int)}
 * {@code null}. Die Klasse ist nicht hardware-getestet (kein Mikrofonzugriff in Tests).
 */
public final class OpenAlCaptureSource implements CaptureSource {

    private final long device;
    private final int rate;
    private boolean closed;

    private OpenAlCaptureSource(long device, int rate) {
        this.device = device;
        this.rate = rate;
    }

    /**
     * Öffnet das Standard-Aufnahmegerät.
     *
     * @param sampleRate    gewünschte Rate in Hz
     * @param bufferSamples interne Puffergröße in Samples
     * @return Quelle oder {@code null}, wenn {@code ALC_EXT_CAPTURE} oder ein Gerät fehlt
     */
    public static OpenAlCaptureSource open(int sampleRate, int bufferSamples) {
        try {
            if (!ALC10.alcIsExtensionPresent(MemoryUtil.NULL, "ALC_EXT_CAPTURE")) {
                return null;
            }
            long dev = ALC11.alcCaptureOpenDevice((java.nio.ByteBuffer) null, sampleRate, AL10.AL_FORMAT_MONO16,
                    bufferSamples);
            return dev == MemoryUtil.NULL ? null : new OpenAlCaptureSource(dev, sampleRate);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public int sampleRate() {
        return rate;
    }

    @Override
    public void start() {
        ALC11.alcCaptureStart(device);
    }

    @Override
    public int read(float[] dst) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer avail = stack.mallocInt(1);
            ALC10.alcGetIntegerv(device, ALC11.ALC_CAPTURE_SAMPLES, avail);
            int n = Math.min(avail.get(0), dst.length);
            if (n <= 0) {
                return 0;
            }
            ShortBuffer pcm = stack.mallocShort(n);
            ALC11.alcCaptureSamples(device, pcm, n);
            for (int i = 0; i < n; i++) {
                dst[i] = pcm.get(i) / 32768f;
            }
            return n;
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            ALC11.alcCaptureStop(device);
            ALC11.alcCaptureCloseDevice(device);
        }
    }
}
