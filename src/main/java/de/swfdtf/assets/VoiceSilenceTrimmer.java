package de.swfdtf.assets;

import java.util.Objects;

/**
 * Entfernt führende und nachlaufende Stille aus Voice-Aufnahmen anhand eines Pegel-Schwellenwerts mit
 * kurzer Fade-Zone gegen Knackser ({@code #5671}).
 *
 * <p>Standardwerte: Schwelle {@value #DEFAULT_THRESHOLD_DBFS} dBFS, Sicherheitsrand {@value #DEFAULT_PAD_MILLIS} ms
 * (strikt &le; 50 ms) und Fade-Zone {@value #DEFAULT_FADE_MILLIS} ms. Reines Java, mono- und mehrkanaltauglich.</p>
 */
public final class VoiceSilenceTrimmer {

    /** Standard-Stille-Schwelle in dBFS. */
    public static final double DEFAULT_THRESHOLD_DBFS = -45.0;

    /** Standard-Sicherheitsrand vor und nach dem Nutzsignal in Millisekunden. */
    public static final double DEFAULT_PAD_MILLIS = 10.0;

    /** Standard-Fade-Dauer an den Schnittkanten in Millisekunden. */
    public static final double DEFAULT_FADE_MILLIS = 5.0;

    /**
     * Ergebnis einer Stille-Trimmung.
     *
     * @param samples getrimmte interleavte Samples
     * @param trimmedLeadingFrames entfernte Frames am Anfang
     * @param trimmedTrailingFrames entfernte Frames am Ende
     * @param leadingSilenceMillis verbleibende führende Stille in Millisekunden
     * @param trailingSilenceMillis verbleibende nachlaufende Stille in Millisekunden
     * @param allSilent {@code true}, wenn kein Sample über der Schwelle lag
     */
    public record TrimResult(
            float[] samples,
            int trimmedLeadingFrames,
            int trimmedTrailingFrames,
            double leadingSilenceMillis,
            double trailingSilenceMillis,
            boolean allSilent
    ) {

        /**
         * Kopiert das Ergebnis-Array.
         *
         * @param samples Samples
         * @param trimmedLeadingFrames entfernte Anfangs-Frames
         * @param trimmedTrailingFrames entfernte End-Frames
         * @param leadingSilenceMillis führende Stille in ms
         * @param trailingSilenceMillis nachlaufende Stille in ms
         * @param allSilent komplett still
         */
        public TrimResult {
            samples = Objects.requireNonNull(samples, "samples").clone();
        }

        /**
         * Liefert eine Kopie der getrimmten Samples.
         *
         * @return Samples
         */
        @Override
        public float[] samples() {
            return samples.clone();
        }
    }

    private VoiceSilenceTrimmer() {
    }

    /**
     * Trimmt mit Standardwerten ({@value #DEFAULT_THRESHOLD_DBFS} dBFS, {@value #DEFAULT_PAD_MILLIS} ms Rand,
     * {@value #DEFAULT_FADE_MILLIS} ms Fade).
     *
     * @param interleaved interleavte Samples
     * @param channels Kanalzahl (&ge; 1)
     * @param sampleRate Abtastrate in Hz (&gt; 0)
     * @return Trimmergebnis
     */
    public static TrimResult trim(float[] interleaved, int channels, int sampleRate) {
        return trim(interleaved, channels, sampleRate,
                DEFAULT_THRESHOLD_DBFS, DEFAULT_PAD_MILLIS, DEFAULT_FADE_MILLIS);
    }

    /**
     * Trimmt führende und nachlaufende Stille mit konfigurierbaren Parametern.
     *
     * @param interleaved interleavte Samples
     * @param channels Kanalzahl (&ge; 1)
     * @param sampleRate Abtastrate in Hz (&gt; 0)
     * @param thresholdDbfs Pegelschwelle in dBFS (z. B. {@code -45.0})
     * @param padMillis Sicherheitsrand vor/nach dem Nutzsignal in ms (&ge; 0)
     * @param fadeMillis Dauer von Fade-in/Fade-out in ms (&ge; 0)
     * @return Trimmergebnis
     */
    public static TrimResult trim(float[] interleaved, int channels, int sampleRate,
            double thresholdDbfs, double padMillis, double fadeMillis) {
        Objects.requireNonNull(interleaved, "interleaved");
        if (channels < 1 || sampleRate <= 0) {
            throw new IllegalArgumentException("Ungültiges Audioformat");
        }
        if (interleaved.length % channels != 0) {
            throw new IllegalArgumentException("Sampleanzahl nicht durch Kanalzahl teilbar");
        }
        if (padMillis < 0 || fadeMillis < 0 || !Double.isFinite(thresholdDbfs)) {
            throw new IllegalArgumentException("Ungültige Trim-Parameter");
        }

        int totalFrames = interleaved.length / channels;
        float threshold = (float) Math.pow(10.0, thresholdDbfs / 20.0);
        int firstActive = -1;
        int lastActive = -1;
        for (int f = 0; f < totalFrames; f++) {
            float peak = 0.0f;
            int base = f * channels;
            for (int c = 0; c < channels; c++) {
                float abs = Math.abs(interleaved[base + c]);
                if (abs > peak) {
                    peak = abs;
                }
            }
            if (peak > threshold) {
                if (firstActive < 0) {
                    firstActive = f;
                }
                lastActive = f;
            }
        }
        if (firstActive < 0) {
            return new TrimResult(new float[0], totalFrames, 0, 0.0, 0.0, true);
        }

        int padFrames = (int) Math.round(sampleRate * padMillis / 1000.0);
        int start = Math.max(0, firstActive - padFrames);
        int endExclusive = Math.min(totalFrames, lastActive + 1 + padFrames);
        int outFrames = endExclusive - start;
        float[] out = new float[outFrames * channels];
        System.arraycopy(interleaved, start * channels, out, 0, out.length);

        int fadeFrames = Math.min((int) Math.round(sampleRate * fadeMillis / 1000.0), outFrames / 2);
        if (fadeFrames > 0) {
            for (int i = 0; i < fadeFrames; i++) {
                float gain = (float) (0.5 * (1.0 - Math.cos(Math.PI * i / fadeFrames)));
                int headBase = i * channels;
                int tailBase = (outFrames - 1 - i) * channels;
                for (int c = 0; c < channels; c++) {
                    out[headBase + c] *= gain;
                    out[tailBase + c] *= gain;
                }
            }
        }

        double leadingMs = (firstActive - start) * 1000.0 / sampleRate;
        double trailingMs = (endExclusive - 1 - lastActive) * 1000.0 / sampleRate;
        return new TrimResult(out, start, totalFrames - endExclusive, leadingMs, trailingMs, false);
    }
}
