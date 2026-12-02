package de.swfdtf.audio;

import java.util.Objects;

/**
 * Polyphoner PolyBLEP-Subtraktiv-Synthesizer ({@code #2042}).
 *
 * <p>Je Stimme: ein aliasing-reduzierter Oszillator (Sägezahn, Puls, Dreieck oder Rauschen), zwei in Reihe
 * geschaltete Topology-Preserving-Transform-State-Variable-Filter (Dual-SVF) und drei DADSR-Hüllkurven
 * (Delay, Attack, Decay, Sustain, Release): Hüllkurve 1 steuert die Lautstärke, Hüllkurve 2 die Filter-Eckfrequenz
 * (in Oktaven) und Hüllkurve 3 die Tonhöhe (in Halbtönen). Die Sprungstellen der Oszillatoren werden mit einem
 * vierpunktigen PolyBLEP-Residuum (Sprungantwort des kubischen B-Spline-Kerns, Stützweite 4 Samples) geglättet; das
 * drückt Aliasing weit stärker als das übliche zweipunktige Residuum. Sind alle Stimmen belegt, wird per
 * Voice-Stealing die am weitesten ausgeklungene Release-Stimme (sonst die älteste) übernommen.</p>
 */
public final class PolyBlepSynth {

    /** Oszillator-Wellenformen. */
    public enum Waveform {
        /** Sägezahn. */
        SAW,
        /** Puls mit einstellbarer Breite. */
        PULSE,
        /** Dreieck (integrierter bandbegrenzter Rechteck). */
        TRIANGLE,
        /** Weißes Rauschen. */
        NOISE
    }

    /** Filtermodus eines SVF. */
    public enum FilterMode {
        /** Tiefpass. */
        LOWPASS,
        /** Hochpass. */
        HIGHPASS,
        /** Bandpass. */
        BANDPASS
    }

    /**
     * DADSR-Hüllkurvenparameter.
     *
     * @param delay   Verzögerung in Sekunden
     * @param attack  Anstiegszeit in Sekunden
     * @param decay   Abfallzeit in Sekunden
     * @param sustain Haltepegel {@code 0..1}
     * @param release Ausklingzeit in Sekunden
     */
    public record Dadsr(double delay, double attack, double decay, double sustain, double release) { }

    /**
     * Klangparameter.
     *
     * @param waveform    Oszillator-Wellenform
     * @param pulseWidth  Pulsbreite {@code 0.05..0.95}
     * @param filter1     Modus des ersten SVF
     * @param cutoff1Hz   Eckfrequenz des ersten SVF
     * @param filter2     Modus des zweiten SVF
     * @param cutoff2Hz   Eckfrequenz des zweiten SVF
     * @param resonance   Resonanz beider Filter {@code 0..1}
     * @param ampEnv      Lautstärke-Hüllkurve
     * @param filterEnv   Filter-Hüllkurve
     * @param filterEnvOctaves Hub der Filter-Hüllkurve in Oktaven
     * @param pitchEnv    Tonhöhen-Hüllkurve
     * @param pitchEnvSemitones Hub der Tonhöhen-Hüllkurve in Halbtönen
     */
    public record Patch(Waveform waveform, double pulseWidth, FilterMode filter1, double cutoff1Hz,
                        FilterMode filter2, double cutoff2Hz, double resonance, Dadsr ampEnv, Dadsr filterEnv,
                        double filterEnvOctaves, Dadsr pitchEnv, double pitchEnvSemitones) {

        /**
         * Neutraler Standardklang: offener Sägezahn mit kurzer Hüllkurve.
         *
         * @param waveform Wellenform
         * @return Patch ohne wirksame Filterung
         */
        public static Patch open(Waveform waveform) {
            Dadsr amp = new Dadsr(0, 0.002, 0.1, 1.0, 0.05);
            Dadsr flat = new Dadsr(0, 0.001, 0.001, 1.0, 0.001);
            return new Patch(waveform, 0.5, FilterMode.LOWPASS, 20000.0, FilterMode.LOWPASS, 20000.0, 0.0,
                    amp, flat, 0.0, flat, 0.0);
        }
    }

    /** Taps des Dezimierungs-Tiefpasses (Kaiser-Fenster-Sinc, 2x Oversampling). */
    private static final int DECIMATOR_TAPS = 128;

    private enum Stage { DELAY, ATTACK, DECAY, SUSTAIN, RELEASE, DONE }

    /** Eine DADSR-Hüllkurve (lineare Segmente, Release exponentiell-linear vom aktuellen Pegel). */
    private static final class Envelope {
        private Stage stage = Stage.DONE;
        private double level;
        private double timer;
        private double releaseStart;

        void trigger() {
            stage = Stage.DELAY;
            level = 0.0;
            timer = 0.0;
        }

        void release() {
            if (stage != Stage.DONE) {
                stage = Stage.RELEASE;
                releaseStart = level;
                timer = 0.0;
            }
        }

        double next(Dadsr p, double dt) {
            switch (stage) {
                case DELAY -> {
                    timer += dt;
                    if (timer >= p.delay()) {
                        stage = Stage.ATTACK;
                        timer = 0.0;
                    }
                }
                case ATTACK -> {
                    timer += dt;
                    level = p.attack() <= 0 ? 1.0 : Math.min(1.0, timer / p.attack());
                    if (level >= 1.0) {
                        stage = Stage.DECAY;
                        timer = 0.0;
                    }
                }
                case DECAY -> {
                    timer += dt;
                    double f = p.decay() <= 0 ? 1.0 : Math.min(1.0, timer / p.decay());
                    level = 1.0 + (p.sustain() - 1.0) * f;
                    if (f >= 1.0) {
                        stage = Stage.SUSTAIN;
                    }
                }
                case SUSTAIN -> level = p.sustain();
                case RELEASE -> {
                    timer += dt;
                    double f = p.release() <= 0 ? 1.0 : Math.min(1.0, timer / p.release());
                    level = releaseStart * (1.0 - f);
                    if (f >= 1.0) {
                        stage = Stage.DONE;
                        level = 0.0;
                    }
                }
                default -> level = 0.0;
            }
            return level;
        }
    }

    /** TPT-State-Variable-Filter (Zavalishin). */
    private static final class Svf {
        private double s1;
        private double s2;

        double process(double x, FilterMode mode, double cutoffHz, double resonance, int sampleRate) {
            double fc = Math.max(10.0, Math.min(cutoffHz, sampleRate * 0.45));
            double g = Math.tan(Math.PI * fc / sampleRate);
            double k = 2.0 - 1.95 * Math.max(0.0, Math.min(1.0, resonance));
            double a1 = 1.0 / (1.0 + g * (g + k));
            double a2 = g * a1;
            double a3 = g * a2;
            double v3 = x - s2;
            double v1 = a1 * s1 + a2 * v3;
            double v2 = s2 + a2 * s1 + a3 * v3;
            s1 = 2.0 * v1 - s1;
            s2 = 2.0 * v2 - s2;
            return switch (mode) {
                case LOWPASS -> v2;
                case BANDPASS -> v1;
                case HIGHPASS -> x - k * v1 - v2;
            };
        }
    }

    /** Eine Stimme. */
    private static final class Voice {
        private final Envelope amp = new Envelope();
        private final Envelope filt = new Envelope();
        private final Envelope pitch = new Envelope();
        private final Svf svf1 = new Svf();
        private final Svf svf2 = new Svf();
        private boolean active;
        private boolean held;
        private int note;
        private double velocity;
        private long age;
        private double phase;
        private double integrator;
        private long noiseState = 0x2545F4914F6CDD1DL;
        private final double[] history = new double[DECIMATOR_TAPS];
        private int historyPos;
    }

    private final int sampleRate;
    private final double[] decimator;
    private final Voice[] voices;
    private Patch patch = Patch.open(Waveform.SAW);
    private long clock;

    /**
     * Erzeugt den Synthesizer.
     *
     * @param sampleRate Abtastrate in Hz
     * @param maxVoices  maximale Stimmenzahl
     */
    public PolyBlepSynth(int sampleRate, int maxVoices) {
        if (sampleRate <= 0 || maxVoices <= 0) {
            throw new IllegalArgumentException("sampleRate and maxVoices must be > 0");
        }
        this.sampleRate = sampleRate;
        this.decimator = designDecimator(sampleRate);
        this.voices = new Voice[maxVoices];
        for (int i = 0; i < maxVoices; i++) {
            voices[i] = new Voice();
        }
    }

    /**
     * Setzt den Klang für alle Stimmen.
     *
     * @param newPatch Klangparameter
     */
    public void setPatch(Patch newPatch) {
        this.patch = Objects.requireNonNull(newPatch, "patch must not be null");
    }

    /**
     * Zahl der aktuell klingenden Stimmen.
     *
     * @return aktive Stimmen
     */
    public int activeVoices() {
        int n = 0;
        for (Voice v : voices) {
            if (v.active) {
                n++;
            }
        }
        return n;
    }

    /**
     * Startet eine Note; stiehlt bei Vollbelegung eine Stimme.
     *
     * @param note     MIDI-Notennummer
     * @param velocity Anschlagstärke {@code 0..127}
     */
    public void noteOn(int note, int velocity) {
        Voice v = null;
        for (Voice c : voices) {
            if (!c.active) {
                v = c;
                break;
            }
        }
        if (v == null) {
            v = steal();
        }
        v.active = true;
        v.held = true;
        v.note = note;
        v.velocity = velocity / 127.0;
        v.age = clock++;
        v.phase = 0.0;
        v.integrator = 0.0;
        v.svf1.s1 = 0;
        v.svf1.s2 = 0;
        v.svf2.s1 = 0;
        v.svf2.s2 = 0;
        java.util.Arrays.fill(v.history, 0.0);
        v.amp.trigger();
        v.filt.trigger();
        v.pitch.trigger();
    }

    /**
     * Prüft, ob eine Note gerade gehalten (Taste gedrückt, Stimme aktiv) wird.
     *
     * @param note MIDI-Notennummer
     * @return {@code true} wenn eine aktive, nicht freigegebene Stimme diese Note spielt
     */
    public boolean isNoteHeld(int note) {
        for (Voice v : voices) {
            if (v.active && v.held && v.note == note) {
                return true;
            }
        }
        return false;
    }

    /**
     * Beendet eine Note (Release-Phase).
     *
     * @param note MIDI-Notennummer
     */
    public void noteOff(int note) {
        for (Voice v : voices) {
            if (v.active && v.held && v.note == note) {
                v.held = false;
                v.amp.release();
                v.filt.release();
                v.pitch.release();
            }
        }
    }

    private Voice steal() {
        Voice best = null;
        for (Voice v : voices) {
            if (!v.held && (best == null || v.amp.level < best.amp.level)) {
                best = v;
            }
        }
        if (best != null) {
            return best;
        }
        best = voices[0];
        for (Voice v : voices) {
            if (v.age < best.age) {
                best = v;
            }
        }
        return best;
    }

    /**
     * Rendert und addiert alle Stimmen in einen Mono-Puffer (der Puffer wird zuerst gelöscht).
     *
     * @param out    Zielpuffer
     * @param offset Startindex
     * @param frames Anzahl Frames
     */
    public void render(float[] out, int offset, int frames) {
        java.util.Arrays.fill(out, offset, offset + frames, 0.0f);
        final double dt = 1.0 / sampleRate;
        final Patch p = patch;
        for (Voice v : voices) {
            if (!v.active) {
                continue;
            }
            for (int i = 0; i < frames; i++) {
                double a = v.amp.next(p.ampEnv(), dt);
                double fe = v.filt.next(p.filterEnv(), dt);
                double pe = v.pitch.next(p.pitchEnv(), dt);
                if (v.amp.stage == Stage.DONE) {
                    v.active = false;
                    break;
                }
                double semis = v.note - 69 + pe * p.pitchEnvSemitones();
                double freq = 440.0 * Math.pow(2.0, semis / 12.0);
                double inc = Math.min(0.45, freq / sampleRate) * 0.5;
                // 2x Oversampling: zwei Oszillator-Samples je Ausgabesample, danach Kaiser-Sinc-Dezimierung.
                pushHistory(v, oscillator(v, p, inc));
                pushHistory(v, oscillator(v, p, inc));
                double s = 0.0;
                for (int k = 0; k < DECIMATOR_TAPS; k++) {
                    s += decimator[k] * v.history[(v.historyPos - 1 - k) & (DECIMATOR_TAPS - 1)];
                }
                double mod = Math.pow(2.0, fe * p.filterEnvOctaves());
                s = v.svf1.process(s, p.filter1(), p.cutoff1Hz() * mod, p.resonance(), sampleRate);
                s = v.svf2.process(s, p.filter2(), p.cutoff2Hz() * mod, p.resonance(), sampleRate);
                out[offset + i] += (float) (s * a * v.velocity * 0.5);
            }
        }
    }

    private static void pushHistory(Voice v, double sample) {
        v.history[v.historyPos] = sample;
        v.historyPos = (v.historyPos + 1) & (DECIMATOR_TAPS - 1);
    }

    private static double[] designDecimator(int sampleRate) {
        final double fs = 2.0 * sampleRate;
        final double cutoff = 0.4535 * sampleRate;
        final double beta = 8.0;
        double[] h = new double[DECIMATOR_TAPS];
        double mid = (DECIMATOR_TAPS - 1) / 2.0;
        double sum = 0.0;
        for (int n = 0; n < DECIMATOR_TAPS; n++) {
            double x = n - mid;
            double fc = cutoff / fs;
            double sinc = x == 0.0 ? 2.0 * fc : Math.sin(2.0 * Math.PI * fc * x) / (Math.PI * x);
            double r = 2.0 * n / (DECIMATOR_TAPS - 1) - 1.0;
            double w = bessel0(beta * Math.sqrt(1.0 - r * r)) / bessel0(beta);
            h[n] = sinc * w;
            sum += h[n];
        }
        for (int n = 0; n < DECIMATOR_TAPS; n++) {
            h[n] /= sum;
        }
        return h;
    }

    private static double bessel0(double x) {
        double sum = 1.0;
        double term = 1.0;
        for (int k = 1; k < 40; k++) {
            term *= (x / (2.0 * k)) * (x / (2.0 * k));
            sum += term;
        }
        return sum;
    }

    private double oscillator(Voice v, Patch p, double inc) {
        double t = v.phase;
        double y;
        switch (p.waveform()) {
            case SAW -> y = 2.0 * t - 1.0 - 2.0 * blep(t, inc);
            case PULSE -> y = pulse(t, inc, p.pulseWidth());
            case TRIANGLE -> {
                double sq = pulse(t, inc, 0.5);
                v.integrator = v.integrator * 0.9995 + sq * 4.0 * inc;
                y = v.integrator;
            }
            default -> {
                v.noiseState ^= v.noiseState << 13;
                v.noiseState ^= v.noiseState >>> 7;
                v.noiseState ^= v.noiseState << 17;
                y = (v.noiseState >> 11) / (double) (1L << 52);
            }
        }
        v.phase += inc;
        if (v.phase >= 1.0) {
            v.phase -= 1.0;
        }
        return y;
    }

    private static double pulse(double t, double inc, double width) {
        double w = Math.max(0.05, Math.min(0.95, width));
        double y = t < w ? 1.0 : -1.0;
        y += 2.0 * blep(t, inc);
        double t2 = t - w;
        if (t2 < 0.0) {
            t2 += 1.0;
        }
        y -= 2.0 * blep(t2, inc);
        return y;
    }

    /**
     * Vierpunkt-PolyBLEP-Residuum {@code S(x) - H(x)} der Sprungantwort des kubischen B-Spline-Kerns für eine
     * Sprungstelle bei Phase 0 (im Phasenbereich {@code [0,1)} umlaufend).
     *
     * @param t   Phase relativ zur Sprungstelle {@code [0,1)}
     * @param inc Phasenschritt je Sample
     * @return Residuum
     */
    static double blep(double t, double inc) {
        double x;
        if (t < 2.0 * inc) {
            x = t / inc;
        } else if (t > 1.0 - 2.0 * inc) {
            x = (t - 1.0) / inc;
        } else {
            return 0.0;
        }
        if (x < -1.0) {
            double u = x + 2.0;
            return u * u * u * u / 24.0;
        } else if (x < 0.0) {
            return 1.0 / 24.0 + 2.0 / 3.0 * (x + 1.0) - (x * x * x + 1.0) / 3.0 - (x * x * x * x - 1.0) / 8.0;
        } else if (x < 1.0) {
            return 0.5 + 2.0 * x / 3.0 - x * x * x / 3.0 + x * x * x * x / 8.0 - 1.0;
        } else {
            double u = 2.0 - x;
            return -(u * u * u * u / 24.0);
        }
    }
}
