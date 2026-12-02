package de.swfdtf.audio;

/**
 * Mikrofon-Aufnahmepipeline ({@code #2048}): Resampling der Geräterate auf 48 kHz und anschließende
 * Echounterdrückung mit {@link NlmsEchoCanceller} gegen das Spielaudio-Referenzsignal.
 *
 * <p>Die Wiedergabeseite liefert ihr (mono gemischtes, 48-kHz-)Ausgabesignal über
 * {@link #feedReference(float[], int)}; die Pipeline verbraucht je Mikrofon-Sample (nach dem Resampling) ein
 * Referenzsample. Fehlt Referenz, wird Stille angenommen und {@link #referenceUnderruns()} erhöht. Konstante
 * Geräte-Latenz muss kleiner als die Filterlänge sein. Nicht thread-sicher.</p>
 */
public final class CapturePipeline {

    /** Interne Verarbeitungsrate in Hz. */
    public static final int OUTPUT_RATE = 48_000;

    private final CaptureResampler resampler;
    private final NlmsEchoCanceller canceller;
    private float[] refQueue = new float[8192];
    private int refHead;
    private int refSize;
    private float[] resampled = new float[0];
    private long underruns;

    /**
     * Erzeugt die Pipeline.
     *
     * @param deviceRate Aufnahmerate des Mikrofons in Hz
     * @param filterTaps NLMS-Filterlänge in 48-kHz-Samples
     * @param mu         NLMS-Schrittweite
     */
    public CapturePipeline(int deviceRate, int filterTaps, double mu) {
        this.resampler = new CaptureResampler(deviceRate, OUTPUT_RATE);
        this.canceller = new NlmsEchoCanceller(filterTaps, mu, 1e-3);
    }

    /**
     * Legt Referenzsamples (Spielaudio bei 48 kHz, mono) ab.
     *
     * @param samples Samples
     * @param n       Anzahl
     */
    public void feedReference(float[] samples, int n) {
        if (refSize + n > refQueue.length) {
            float[] bigger = new float[Math.max(refQueue.length * 2, refSize + n)];
            for (int i = 0; i < refSize; i++) {
                bigger[i] = refQueue[(refHead + i) % refQueue.length];
            }
            refQueue = bigger;
            refHead = 0;
        }
        for (int i = 0; i < n; i++) {
            refQueue[(refHead + refSize + i) % refQueue.length] = samples[i];
        }
        refSize += n;
    }

    /**
     * Verarbeitet einen Mikrofonblock.
     *
     * @param mic    Mikrofonsamples bei der Geräterate
     * @param n      Anzahl
     * @param out48k Ausgabe bei 48 kHz, Kapazität mindestens {@code maxOutput(n)} des Resamplers
     * @return Zahl geschriebener Samples
     */
    public int process(float[] mic, int n, float[] out48k) {
        int cap = resampler.maxOutput(n);
        if (resampled.length < cap) {
            resampled = new float[cap];
        }
        int m = resampler.process(mic, n, resampled);
        for (int i = 0; i < m; i++) {
            float r = 0f;
            if (refSize > 0) {
                r = refQueue[refHead];
                refHead = (refHead + 1) % refQueue.length;
                refSize--;
            } else {
                underruns++;
            }
            out48k[i] = canceller.process(resampled[i], r);
        }
        return m;
    }

    /**
     * Der Resampler (für Kapazitätsberechnung der Ausgabe).
     *
     * @return Resampler
     */
    public CaptureResampler resampler() {
        return resampler;
    }

    /**
     * Der Echo-Canceller.
     *
     * @return Canceller
     */
    public NlmsEchoCanceller canceller() {
        return canceller;
    }

    /**
     * Zahl der Samples, für die keine Referenz vorlag.
     *
     * @return Anzahl
     */
    public long referenceUnderruns() {
        return underruns;
    }
}
