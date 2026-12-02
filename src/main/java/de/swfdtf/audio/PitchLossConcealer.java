package de.swfdtf.audio;

/**
 * Pitch-basierte Paketverlust-Verschleierung (PLC) für Sprache ({@code #2047}).
 *
 * <p>Bei einem Verlust wird die Grundperiode (normierte Autokorrelation, 60–400 Hz) des zuletzt gehörten Signals
 * zyklisch wiederholt und nach einer Haltezeit linear ausgeblendet. Der erste gute Rahmen nach dem Verlust wird über
 * wenige Millisekunden mit der Fortsetzung der Verschleierung überblendet, sodass an keiner Naht ein Sprung
 * entsteht. Decoder ohne eigene PLC (oder Tests) können die Klasse direkt verwenden.</p>
 */
public final class PitchLossConcealer {

    private static final double MIN_PITCH_HZ = 60.0;
    private static final double MAX_PITCH_HZ = 400.0;
    private static final double HOLD_SECONDS = 0.020;
    private static final double DECAY_SECONDS = 0.080;
    private static final double FADE_SECONDS = 0.005;
    private static final double MATCH_SECONDS = 0.015;

    private final int sampleRate;
    private final int minLag;
    private final int maxLag;
    private final int matchLen;
    private final int fadeLen;
    private final int tailLen;
    private final float[] history;
    private int historyFill;
    private float[] tail = new float[0];
    private double lag;
    private long lostSamples;
    private int lossRun;

    /**
     * Erzeugt einen Verschleierer.
     *
     * @param sampleRate Abtastrate in Hz ({@code >= 8000})
     */
    public PitchLossConcealer(int sampleRate) {
        if (sampleRate < 8000) {
            throw new IllegalArgumentException("sampleRate must be >= 8000");
        }
        this.sampleRate = sampleRate;
        this.minLag = (int) Math.floor(sampleRate / MAX_PITCH_HZ);
        this.maxLag = (int) Math.ceil(sampleRate / MIN_PITCH_HZ);
        this.matchLen = (int) (MATCH_SECONDS * sampleRate);
        this.fadeLen = Math.max(1, (int) (FADE_SECONDS * sampleRate));
        this.tailLen = maxLag + 4;
        this.history = new float[maxLag + matchLen];
    }

    /**
     * Anzahl aufeinanderfolgend verschleierter Rahmen.
     *
     * @return Länge der aktuellen Verlustserie
     */
    public int consecutiveLosses() {
        return lossRun;
    }

    /**
     * Meldet einen korrekt dekodierten Rahmen; nach einem Verlust wird er an der Naht überblendet (in place).
     *
     * @param frame dekodierter Rahmen (wird nach Verlusten im vorderen Bereich verändert)
     */
    public void observe(float[] frame) {
        if (lossRun > 0) {
            int n = Math.min(fadeLen, frame.length);
            float[] ext = new float[n];
            extend(ext, lostSamples);
            for (int i = 0; i < n; i++) {
                float w = (i + 1f) / (n + 1f);
                frame[i] = ext[i] * gain(lostSamples + i) * (1f - w) + frame[i] * w;
            }
            lossRun = 0;
        }
        append(frame);
    }

    /**
     * Erzeugt einen Ersatzrahmen.
     *
     * @param out Ausgabe
     */
    public void conceal(float[] out) {
        if (lossRun == 0) {
            startLoss();
        }
        float[] gen = new float[out.length];
        if (tail.length > 0) {
            extend(gen, lostSamples);
        }
        for (int i = 0; i < out.length; i++) {
            out[i] = gen[i] * gain(lostSamples + i);
        }
        lostSamples += out.length;
        lossRun++;
        append(out);
    }

    /**
     * Erzeugt die ungedämpfte Fortsetzung ab dem {@code start}-ten verlorenen Sample aus der letzten Periode
     * (gebrochene Periodenlänge, kubische Interpolation direkt aus dem Original, ohne rekursive Glättung).
     */
    private void extend(float[] gen, long start) {
        if (tail.length == 0) {
            return;
        }
        double base = tail.length - lag;
        for (int i = 0; i < gen.length; i++) {
            double p = base + (start + i) % lag;
            int i0 = (int) Math.floor(p);
            double f = p - i0;
            double ym1 = at(i0 - 1);
            double y0 = at(i0);
            double y1 = at(i0 + 1);
            double y2 = at(i0 + 2);
            gen[i] = (float) (y0 + 0.5 * f * (y1 - ym1 + f * (2.0 * ym1 - 5.0 * y0 + 4.0 * y1 - y2
                    + f * (3.0 * (y0 - y1) + y2 - ym1))));
        }
    }

    private float at(int index) {
        return tail[Math.max(0, Math.min(tail.length - 1, index))];
    }

    private float gain(long position) {
        double hold = HOLD_SECONDS * sampleRate;
        double decay = DECAY_SECONDS * sampleRate;
        if (position <= hold) {
            return 1f;
        }
        return (float) Math.max(0.0, 1.0 - (position - hold) / decay);
    }

    private void append(float[] frame) {
        int n = frame.length;
        if (n >= history.length) {
            System.arraycopy(frame, n - history.length, history, 0, history.length);
            historyFill = history.length;
            return;
        }
        System.arraycopy(history, n, history, 0, history.length - n);
        System.arraycopy(frame, 0, history, history.length - n, n);
        historyFill = Math.min(history.length, historyFill + n);
    }

    private void startLoss() {
        lostSamples = 0;
        if (historyFill < maxLag + matchLen) {
            tail = new float[0];
            return;
        }
        int end = history.length;
        double[] score = new double[maxLag + 2];
        int bestLag = minLag;
        double best = -2.0;
        for (int l = minLag; l <= maxLag; l++) {
            double xy = 0;
            double xx = 0;
            double yy = 0;
            for (int i = end - matchLen; i < end; i++) {
                double a = history[i];
                double b = history[i - l];
                xy += a * b;
                xx += a * a;
                yy += b * b;
            }
            score[l] = xy / Math.sqrt(xx * yy + 1e-12);
            if (score[l] > best + 1e-9) {
                best = score[l];
                bestLag = l;
            }
        }
        // Feinsuche: lokale Periodenlänge, die die letzten 4 ms am besten aus der Vorperiode reproduziert.
        int span = Math.max(16, (int) (0.004 * sampleRate));
        double bestErr = Double.MAX_VALUE;
        lag = bestLag;
        for (double l = Math.max(minLag, bestLag - 1.0); l <= bestLag + 1.0 && l <= maxLag; l += 0.05) {
            double err = 0;
            for (int i = end - span; i < end; i++) {
                double p = i - l;
                int i0 = (int) Math.floor(p);
                double f = p - i0;
                double ym1 = history[i0 - 1];
                double y0 = history[i0];
                double y1 = history[i0 + 1];
                double y2 = history[i0 + 2];
                double v = y0 + 0.5 * f * (y1 - ym1 + f * (2.0 * ym1 - 5.0 * y0 + 4.0 * y1 - y2
                        + f * (3.0 * (y0 - y1) + y2 - ym1)));
                err += (history[i] - v) * (history[i] - v);
            }
            if (err < bestErr) {
                bestErr = err;
                lag = l;
            }
        }
        tail = new float[tailLen];
        System.arraycopy(history, end - tailLen, tail, 0, tailLen);
    }
}
