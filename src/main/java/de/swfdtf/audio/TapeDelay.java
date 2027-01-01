package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Tempo-synchrones Stereo-Ping-Pong-Delay mit zusätzlichen Abgriffen ({@code #2062}). In der
 * Rückkopplung liegen DC-Sperre, optionaler Tiefpass und Sättigung; die Verzögerungszeit lässt sich
 * leicht modulieren, um metallische Resonanzen zu brechen.
 */
public final class TapeDelay {

    /** Notenwert der Verzögerung in Viertelschlägen. */
    public enum Division {
        /** Viertel. */
        QUARTER(1.0),
        /** Punktierte Achtel. */
        DOTTED_EIGHTH(0.75),
        /** Sechzehntel-Triole. */
        SIXTEENTH_TRIPLET(1.0 / 6.0);

        private final double beats;

        Division(double beats) {
            this.beats = beats;
        }

        /**
         * Länge in Frames.
         *
         * @param sampleRate Abtastrate in Hz
         * @param bpm        Tempo in Vierteln je Minute
         * @return gerundete Frame-Anzahl
         */
        public int frames(float sampleRate, double bpm) {
            return (int) Math.round(sampleRate * 60.0 / bpm * beats);
        }
    }

    private record Tap(int delay, float gain, float pan) {
    }

    private final float sampleRate;
    private final double bpm;
    private final int delay;
    private final float[][] line;
    private final double[] lowpass = new double[2];
    private final double[] dcIn = new double[2];
    private final double[] dcOut = new double[2];
    private final double dcPole;
    private final List<Tap> taps = new ArrayList<>();
    private float feedback;
    private float mix = 0.5f;
    private double lowpassCoefficient = 1.0;
    private float drive;
    private double modDepthFrames;
    private double modRateHz;
    private double modPhase;
    private long written;

    /**
     * Erzeugt das Delay.
     *
     * @param sampleRate Abtastrate in Hz
     * @param bpm        Tempo (mindestens 30)
     * @param division   Notenwert
     * @param feedback   Rückkopplung (0 bis 0,95)
     */
    public TapeDelay(float sampleRate, double bpm, Division division, float feedback) {
        if (!(bpm >= 30)) {
            throw new IllegalArgumentException("bpm must be >= 30");
        }
        this.sampleRate = sampleRate;
        this.bpm = bpm;
        this.delay = division.frames(sampleRate, bpm);
        this.feedback = Math.clamp(feedback, 0f, 0.95f);
        this.line = new float[2][(int) (sampleRate * 2.5)];
        this.dcPole = 1.0 - 2 * Math.PI * 5.0 / sampleRate;
    }

    /**
     * Ergänzt einen zusätzlichen Abgriff der linken Verzögerungsleitung (Eingang samt Rückkopplung).
     *
     * @param division Notenwert
     * @param gain     Pegel
     * @param pan      Position von -1 (links) bis 1 (rechts)
     */
    public void addTap(Division division, float gain, float pan) {
        taps.add(new Tap(division.frames(sampleRate, bpm), gain, Math.clamp(pan, -1f, 1f)));
    }

    /**
     * Setzt den Effektanteil.
     *
     * @param mix 0 (trocken) bis 1 (nur Echos)
     */
    public void setMix(float mix) {
        this.mix = Math.clamp(mix, 0f, 1f);
    }

    /**
     * Setzt Klangfärbung der Rückkopplung.
     *
     * @param lowpassHz Grenzfrequenz, 0 schaltet den Tiefpass ab
     * @param drive     Sättigung, 0 schaltet sie ab
     */
    public void setTone(float lowpassHz, float drive) {
        this.lowpassCoefficient = lowpassHz > 0 ? 1 - Math.exp(-2 * Math.PI * lowpassHz / sampleRate) : 1.0;
        this.drive = Math.max(0f, drive);
    }

    /**
     * Moduliert die Verzögerungszeit.
     *
     * @param depthSeconds maximale Abweichung
     * @param rateHz       Frequenz
     */
    public void setModulation(double depthSeconds, double rateHz) {
        this.modDepthFrames = Math.clamp(depthSeconds, 0, 0.01) * sampleRate;
        this.modRateHz = rateHz;
    }

    /**
     * Verarbeitet einen Stereoblock an Ort und Stelle.
     *
     * @param left   linker Kanal
     * @param right  rechter Kanal
     * @param frames Anzahl Frames
     */
    public void processStereo(float[] left, float[] right, int frames) {
        int size = line[0].length;
        for (int i = 0; i < frames; i++) {
            double d = delay + modDepthFrames * Math.sin(modPhase);
            modPhase = (modPhase + 2 * Math.PI * modRateHz / sampleRate) % (2 * Math.PI);
            double echoLeft = read(line[0], d);
            double echoRight = read(line[1], d);
            float inLeft = left[i];
            float inRight = right[i];
            int w = (int) (written % size);
            // Überkreuz: Eingang geht nach links, links speist rechts und rechts wieder links.
            line[0][w] = (float) (shape(0, echoRight * feedback) + dc(0, (inLeft + inRight) * 0.5));
            line[1][w] = (float) shape(1, echoLeft * feedback);
            double wetLeft = echoLeft;
            double wetRight = echoRight;
            for (int t = 0; t < taps.size(); t++) {
                Tap tap = taps.get(t);
                long at = written - tap.delay;
                if (at >= 0) {
                    double v = line[0][(int) (at % size)] * tap.gain;
                    wetLeft += v * Math.min(1f, 1f - tap.pan);
                    wetRight += v * Math.min(1f, 1f + tap.pan);
                }
            }
            left[i] = (float) (inLeft * (1 - mix) + wetLeft * mix);
            right[i] = (float) (inRight * (1 - mix) + wetRight * mix);
            written++;
        }
    }

    private double read(float[] buffer, double delayFrames) {
        double pos = written - delayFrames;
        if (pos < 0) {
            return 0;
        }
        return LagrangeResampler.sample(buffer, pos % buffer.length, true);
    }

    private double dc(int c, double x) {
        double y = x - dcIn[c] + dcPole * dcOut[c];
        dcIn[c] = x;
        dcOut[c] = y;
        return y;
    }

    private double shape(int c, double x) {
        lowpass[c] += (x - lowpass[c]) * lowpassCoefficient;
        double y = lowpass[c];
        return drive > 0 ? Math.tanh(y * drive) / drive : y;
    }
}
