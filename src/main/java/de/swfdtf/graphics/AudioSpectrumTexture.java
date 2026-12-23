package de.swfdtf.graphics;

import de.swfdtf.audio.AudioDsp;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

/**
 * Audio-reaktive Spektrum-Textur ({@code #1537}): Mixer-Samples werden per {@link #submit} in einen Ringpuffer
 * geschrieben (beliebiger Thread), {@link #upload()} rechnet eine Hann-gefensterte FFT und schreibt die linearen
 * Frequenz-Bins in eine 1D-{@code R32F}-Textur. Bin {@code k} entspricht {@code k * sampleRate / fftSize} Hz; ein
 * Sinus mit Amplitude 1 ergibt am Peak den Wert 1.
 */
public final class AudioSpectrumTexture implements AutoCloseable {

    private final float[] ring;
    private final float sampleRate;
    private final float[] bins;
    private int write;
    private int texture;

    /**
     * Erzeugt den Analysator; die Textur entsteht erst beim ersten {@link #upload()}.
     *
     * @param fftSize    Fensterlänge, Zweierpotenz ab 16
     * @param sampleRate Abtastrate in Hz
     */
    public AudioSpectrumTexture(int fftSize, float sampleRate) {
        if (fftSize < 16 || Integer.bitCount(fftSize) != 1 || !(sampleRate > 0)) {
            throw new IllegalArgumentException("fftSize muss Zweierpotenz >= 16, sampleRate > 0 sein");
        }
        this.ring = new float[fftSize];
        this.bins = new float[fftSize / 2];
        this.sampleRate = sampleRate;
    }

    /**
     * Hängt Mono-Samples an (nur die jüngsten {@code fftSize} bleiben).
     *
     * @param samples Samples
     * @param offset  Start
     * @param length  Anzahl
     */
    public synchronized void submit(float[] samples, int offset, int length) {
        for (int i = 0; i < length; i++) {
            ring[write] = samples[offset + i];
            write = (write + 1) % ring.length;
        }
    }

    /**
     * Berechnet die Bins aus dem aktuellen Fenster.
     *
     * @return Magnitudes (internes Array, {@code fftSize / 2} Einträge)
     */
    public synchronized float[] analyze() {
        int n = ring.length;
        double[] re = new double[n];
        double[] im = new double[n];
        double windowSum = 0;
        for (int i = 0; i < n; i++) {
            double w = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / n);
            re[i] = ring[(write + i) % n] * w;
            windowSum += w;
        }
        AudioDsp.fftInPlace(re, im);
        for (int k = 0; k < bins.length; k++) {
            bins[k] = (float) (2 * Math.hypot(re[k], im[k]) / windowSum);
        }
        return bins;
    }

    /**
     * Bin-Index einer Frequenz.
     *
     * @param hz Frequenz
     * @return nächstgelegener Bin
     */
    public int binOf(float hz) {
        return Math.round(hz * ring.length / sampleRate);
    }

    /**
     * Analysiert und lädt in die 1D-Textur hoch (GL-Kontext erforderlich).
     *
     * @return Texturname
     */
    public int upload() {
        float[] values = analyze();
        FloatBuffer data = MemoryUtil.memAllocFloat(values.length);
        try {
            data.put(values).flip();
            if (texture == 0) {
                texture = GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_1D, texture);
                GL11.glTexImage1D(GL11.GL_TEXTURE_1D, 0, GL30.GL_R32F, values.length, 0, GL11.GL_RED,
                        GL11.GL_FLOAT, data);
                GL11.glTexParameteri(GL11.GL_TEXTURE_1D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_1D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            } else {
                GL11.glBindTexture(GL11.GL_TEXTURE_1D, texture);
                GL11.glTexSubImage1D(GL11.GL_TEXTURE_1D, 0, 0, values.length, GL11.GL_RED, GL11.GL_FLOAT, data);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_1D, 0);
        } finally {
            MemoryUtil.memFree(data);
        }
        return texture;
    }

    @Override
    public void close() {
        if (texture != 0) {
            GL11.glDeleteTextures(texture);
            texture = 0;
        }
    }
}
