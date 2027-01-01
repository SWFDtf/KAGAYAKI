package de.swfdtf.audio;

/**
 * Polyphoner FM-Synthesizer (Phasenmodulation) mit vier Operatoren, acht Verschaltungen, Verstimmung,
 * Tastatur-Skalierung und Rückkopplung auf Operator 1 ({@code #2070}). Sinus aus einer Tabelle,
 * Hüllkurven in Steuerblöcken, nach der Konstruktion allokationsfrei.
 */
public final class FmSynth {

    /**
     * Ein Operator.
     *
     * @param ratio       Frequenzverhältnis zur Note
     * @param detuneCents Verstimmung in Cent
     * @param level       Ausgangspegel bzw. Modulationsindex in Perioden
     * @param attack      Anstiegszeit in s
     * @param decay       Abfallzeit in s
     * @param sustain     Haltepegel (0–1)
     * @param release     Ausklingzeit in s
     * @param keyScale    Pegeländerung je Oktave über C4 (negativ = hohe Noten leiser)
     */
    public record Operator(float ratio, float detuneCents, float level, float attack, float decay,
                           float sustain, float release, float keyScale) {
    }

    /**
     * Klang.
     *
     * @param algorithm Verschaltung 0–7
     * @param feedback  Rückkopplung von Operator 1 in Perioden
     * @param operators genau vier Operatoren
     */
    public record Patch(int algorithm, float feedback, Operator[] operators) {
        /**
         * Elektrisches Klavier.
         *
         * @return Preset
         */
        public static Patch electricPiano() {
            return new Patch(4, 0.05f, new Operator[] {
                new Operator(14f, 0, 0.08f, 0.001f, 0.2f, 0f, 0.1f, -0.2f),
                new Operator(1f, 0, 0.7f, 0.002f, 1.5f, 0.2f, 0.3f, 0),
                new Operator(1f, 3, 0.2f, 0.001f, 0.8f, 0.1f, 0.2f, -0.15f),
                new Operator(1f, -3, 0.5f, 0.002f, 1.5f, 0.2f, 0.3f, 0)});
        }

        /**
         * Bass.
         *
         * @return Preset
         */
        public static Patch bass() {
            return new Patch(0, 0.12f, new Operator[] {
                new Operator(1f, 0, 0.25f, 0.001f, 0.15f, 0.3f, 0.05f, 0),
                new Operator(1f, 0, 0.3f, 0.001f, 0.2f, 0.4f, 0.05f, 0),
                new Operator(0.5f, 0, 0.35f, 0.001f, 0.3f, 0.5f, 0.05f, 0),
                new Operator(0.5f, 0, 0.9f, 0.003f, 0.4f, 0.7f, 0.08f, 0)});
        }
    }

    // Je Verschaltung: Bitmaske der Modulatoren je Operator und Maske der Ausgänge (Operator 4 zuletzt).
    private static final int[][] MODULATORS = {
        {0, 1, 2, 4}, {0, 0, 3, 4}, {0, 0, 2, 5}, {0, 1, 0, 6},
        {0, 1, 0, 4}, {0, 1, 1, 1}, {0, 1, 0, 0}, {0, 0, 0, 0}
    };
    private static final int[] CARRIERS = {8, 8, 8, 8, 10, 14, 14, 15};

    private static final int TABLE = 4096;
    private static final float[] SINE = new float[TABLE];
    private static final int BLOCK = 32;
    private static final int OPS = 4;

    static {
        for (int i = 0; i < TABLE; i++) {
            SINE[i] = (float) Math.sin(2 * Math.PI * i / TABLE);
        }
    }

    private static final class Voice {
        private final float[] phase = new float[OPS];
        private final float[] step = new float[OPS];
        private final float[] peak = new float[OPS];
        private final float[] level = new float[OPS];
        private final int[] stage = new int[OPS];
        private float last;
        private float velocity;
        private int note = -1;
        private long age;
    }

    private final float sampleRate;
    private final Patch patch;
    private final Voice[] voices;
    private long clock;

    /**
     * Erzeugt den Synthesizer.
     *
     * @param sampleRate Abtastrate in Hz
     * @param patch      Klang
     * @param polyphony  Zahl der Stimmen
     */
    public FmSynth(float sampleRate, Patch patch, int polyphony) {
        if (patch.operators().length != OPS || patch.algorithm() < 0 || patch.algorithm() >= CARRIERS.length) {
            throw new IllegalArgumentException("patch needs 4 operators and algorithm 0-7");
        }
        this.sampleRate = sampleRate;
        this.patch = patch;
        this.voices = new Voice[polyphony];
        for (int i = 0; i < polyphony; i++) {
            voices[i] = new Voice();
        }
    }

    /**
     * Schlägt eine Note an; bei voller Polyphonie ersetzt sie die älteste.
     *
     * @param note     MIDI-Note
     * @param velocity Anschlag 0–1
     */
    public void noteOn(int note, float velocity) {
        Voice voice = voices[0];
        for (Voice v : voices) {
            if (v.note < 0) {
                voice = v;
                break;
            }
            if (v.age < voice.age) {
                voice = v;
            }
        }
        voice.note = note;
        voice.age = ++clock;
        voice.velocity = velocity;
        voice.last = 0;
        double frequency = 440 * Math.pow(2, (note - 69) / 12.0);
        for (int o = 0; o < OPS; o++) {
            Operator op = patch.operators()[o];
            voice.phase[o] = 0;
            voice.level[o] = 0;
            voice.stage[o] = 0;
            voice.step[o] = (float) (frequency * op.ratio() * Math.pow(2, op.detuneCents() / 1200) / sampleRate);
            voice.peak[o] = (float) (op.level() * Math.max(0, 1 + op.keyScale() * (note - 60) / 12.0));
        }
    }

    /**
     * Lässt eine Note los.
     *
     * @param note MIDI-Note
     */
    public void noteOff(int note) {
        for (Voice v : voices) {
            if (v.note == note) {
                for (int o = 0; o < OPS; o++) {
                    v.stage[o] = 2;
                }
            }
        }
    }

    /**
     * Zahl klingender Stimmen.
     *
     * @return Anzahl
     */
    public int activeVoices() {
        int count = 0;
        for (Voice v : voices) {
            count += v.note < 0 ? 0 : 1;
        }
        return count;
    }

    /**
     * Rendert alle Stimmen.
     *
     * @param out    Ausgang, wird überschrieben
     * @param frames Anzahl Frames
     */
    public void render(float[] out, int frames) {
        java.util.Arrays.fill(out, 0, frames, 0f);
        for (Voice v : voices) {
            for (int start = 0; start < frames && v.note >= 0; start += BLOCK) {
                renderBlock(v, out, start, Math.min(BLOCK, frames - start));
            }
        }
    }

    private void renderBlock(Voice v, float[] out, int start, int n) {
        int[] modulators = MODULATORS[patch.algorithm()];
        int carriers = CARRIERS[patch.algorithm()];
        envelopes(v, n);
        float g0 = v.level[0] * v.peak[0];
        float g1 = v.level[1] * v.peak[1];
        float g2 = v.level[2] * v.peak[2];
        float g3 = v.level[3] * v.peak[3];
        float p0 = v.phase[0];
        float p1 = v.phase[1];
        float p2 = v.phase[2];
        float p3 = v.phase[3];
        float last = v.last;
        float gain = v.velocity * 0.25f;
        // Verschaltung als Faktoren, damit die Sample-Schleife ohne Verzweigungen läuft.
        float ba = bit(modulators[1], 0);
        float ca = bit(modulators[2], 0);
        float cb = bit(modulators[2], 1);
        float da = bit(modulators[3], 0);
        float db = bit(modulators[3], 1);
        float dc = bit(modulators[3], 2);
        float outA = bit(carriers, 0) * gain;
        float outB = bit(carriers, 1) * gain;
        float outC = bit(carriers, 2) * gain;
        float outD = bit(carriers, 3) * gain;
        float feedback = patch.feedback();
        for (int i = start; i < start + n; i++) {
            float a = sine(p0 + last * feedback) * g0;
            last = a;
            float b = sine(p1 + a * ba) * g1;
            float c = sine(p2 + a * ca + b * cb) * g2;
            float d = sine(p3 + a * da + b * db + c * dc) * g3;
            out[i] += a * outA + b * outB + c * outC + d * outD;
            p0 += v.step[0];
            p1 += v.step[1];
            p2 += v.step[2];
            p3 += v.step[3];
        }
        v.phase[0] = p0 - (int) p0;
        v.phase[1] = p1 - (int) p1;
        v.phase[2] = p2 - (int) p2;
        v.phase[3] = p3 - (int) p3;
        v.last = last;
    }

    private void envelopes(Voice v, int n) {
        boolean alive = false;
        float dt = n / sampleRate;
        for (int o = 0; o < OPS; o++) {
            Operator op = patch.operators()[o];
            if (v.stage[o] == 0) {
                v.level[o] += dt / Math.max(dt, op.attack());
                if (v.level[o] >= 1) {
                    v.level[o] = 1;
                    v.stage[o] = 1;
                }
            } else if (v.stage[o] == 1) {
                v.level[o] += (op.sustain() - v.level[o]) * Math.min(1f, 3 * dt / Math.max(dt, op.decay()));
            } else {
                v.level[o] = Math.max(0, v.level[o] - dt / Math.max(dt, op.release()));
            }
            boolean carrier = (CARRIERS[patch.algorithm()] & (1 << o)) != 0;
            alive |= carrier && (v.stage[o] == 0 || v.level[o] > 1e-4f);
        }
        if (!alive) {
            v.note = -1;
        }
    }

    private static float bit(int mask, int index) {
        return (mask >> index) & 1;
    }

    private static float sine(float cycles) {
        return SINE[(int) (cycles * TABLE) & (TABLE - 1)];
    }
}
