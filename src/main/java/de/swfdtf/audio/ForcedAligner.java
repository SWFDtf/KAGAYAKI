package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Forced-Alignment von Dialogtext gegen Sprach-Audio ({@code #2044}).
 *
 * <p>Der Text wird per {@link GermanG2p} in Phoneme zerlegt. Aus dem Audio werden 10-ms-Frames mit mittlerer
 * spektraler Leistungsdichte in {@value #BANDS} Mel-Bändern (dB, relativ zum 95-%-Perzentil der Bandmaxima)
 * extrahiert. Jedes Phonem besitzt einen analytischen Spektralprototyp (Formantresonanzen, Rauschgrenzen, Pegel aus
 * {@link Phoneme}); Verschlusslaute bestehen aus Verschluss- und Burst-Zustand, zwischen Wörtern liegt eine optionale
 * Pause. Ein Viterbi-Durchlauf über die links-nach-rechts-Zustandskette (Mindestdauern als Knotenketten, quadratische
 * dB-Distanz als Emissionskosten) liefert die Zeitgrenzen. Aus den Phonemspans werden Wort- und Silbenspans
 * abgeleitet (Silbenkerne nach {@link GermanG2p#syllableStarts}).</p>
 */
public final class ForcedAligner {

    /** Zahl der Mel-Bänder. */
    public static final int BANDS = 20;

    private static final double FLOOR_DB = -60.0;
    private static final double SIGMA_DB = 10.0;
    private static final double HOP_SEC = 0.010;
    private static final double WINDOW_SEC = 0.025;

    /**
     * Erzeugt einen Aligner (zustandslos, wiederverwendbar).
     */
    public ForcedAligner() {
        // zustandslos
    }

    /**
     * Zeitspan eines Phonems.
     *
     * @param phoneme   Phonem
     * @param wordIndex Index des Wortes im Text
     * @param startSec  Beginn in Sekunden
     * @param endSec    Ende in Sekunden
     */
    public record PhonemeSpan(Phoneme phoneme, int wordIndex, double startSec, double endSec) { }

    /**
     * Zeitspan eines Wortes.
     *
     * @param text     Wort
     * @param startSec Beginn in Sekunden
     * @param endSec   Ende in Sekunden
     */
    public record WordSpan(String text, double startSec, double endSec) { }

    /**
     * Zeitspan einer Silbe.
     *
     * @param wordIndex Index des Wortes
     * @param startSec  Beginn in Sekunden
     * @param endSec    Ende in Sekunden
     */
    public record SyllableSpan(int wordIndex, double startSec, double endSec) { }

    /**
     * Ergebnis des Alignments.
     *
     * @param words     Wortspans
     * @param syllables Silbenspans
     * @param phonemes  Phonemspans
     */
    public record Alignment(List<WordSpan> words, List<SyllableSpan> syllables, List<PhonemeSpan> phonemes) { }

    /** Ein Zustand der Kette (Phonemteil oder Pause). */
    private record State(Phoneme phoneme, int wordIndex, int phonemeIndex, boolean burst, boolean pause,
                         double[] prototype, int minFrames) { }

    /**
     * Richtet Text und Audio aus.
     *
     * @param text       Dialogtext
     * @param audio      Mono-Audio
     * @param sampleRate Abtastrate in Hz
     * @return Alignment
     */
    public Alignment align(String text, float[] audio, int sampleRate) {
        Objects.requireNonNull(audio, "audio must not be null");
        List<GermanG2p.Word> words = GermanG2p.convert(text);
        double[] centers = bandCenters(sampleRate);
        double[][] feats = features(audio, sampleRate, centers);
        int frames = feats.length;
        List<State> states = buildStates(words, centers);
        if (frames < states.stream().mapToInt(State::minFrames).sum() / 2 || states.isEmpty()) {
            throw new IllegalArgumentException("audio too short for text");
        }
        // Knotenkette: jeder Zustand besteht aus minFrames Knoten, nur der letzte Knoten hat eine Selbstschleife.
        int nodeCount = 0;
        int[] firstNode = new int[states.size()];
        for (int s = 0; s < states.size(); s++) {
            firstNode[s] = nodeCount;
            nodeCount += states.get(s).minFrames();
        }
        int[] nodeState = new int[nodeCount];
        for (int s = 0; s < states.size(); s++) {
            Arrays.fill(nodeState, firstNode[s], firstNode[s] + states.get(s).minFrames(), s);
        }
        double[] prev = new double[nodeCount];
        double[] cur = new double[nodeCount];
        int[][] back = new int[frames][nodeCount];
        Arrays.fill(prev, Double.MAX_VALUE);
        int firstReal = states.get(0).pause() && states.size() > 1 ? 1 : 0;
        prev[firstNode[0]] = emission(feats[0], states.get(0).prototype());
        if (firstReal == 1) {
            prev[firstNode[1]] = emission(feats[0], states.get(1).prototype());
        }
        for (int t = 1; t < frames; t++) {
            for (int s = 0; s < states.size(); s++) {
                State st = states.get(s);
                double e = emission(feats[t], st.prototype());
                int base = firstNode[s];
                int last = base + st.minFrames() - 1;
                for (int k = 0; k <= st.minFrames() - 1; k++) {
                    int node = base + k;
                    double best = Double.MAX_VALUE;
                    int from = -1;
                    if (k == 0) {
                        if (s > 0) {
                            int p = firstNode[s - 1] + states.get(s - 1).minFrames() - 1;
                            best = prev[p];
                            from = p;
                            if (states.get(s - 1).pause() && s > 1) {
                                int p2 = firstNode[s - 2] + states.get(s - 2).minFrames() - 1;
                                if (prev[p2] < best) {
                                    best = prev[p2];
                                    from = p2;
                                }
                            }
                        }
                    } else {
                        best = prev[node - 1];
                        from = node - 1;
                    }
                    if (node == last && prev[node] < best) {
                        best = prev[node];
                        from = node;
                    }
                    cur[node] = best == Double.MAX_VALUE ? Double.MAX_VALUE : best + e;
                    back[t][node] = from;
                }
            }
            double[] swap = prev;
            prev = cur;
            cur = swap;
        }
        int lastState = states.size() - 1;
        if (states.get(lastState).pause() && lastState > 0) {
            int a = firstNode[lastState] + states.get(lastState).minFrames() - 1;
            int b = firstNode[lastState - 1] + states.get(lastState - 1).minFrames() - 1;
            lastState = prev[b] < prev[a] ? lastState - 1 : lastState;
        }
        int node = firstNode[lastState] + states.get(lastState).minFrames() - 1;
        int[] frameState = new int[frames];
        for (int t = frames - 1; t >= 0; t--) {
            frameState[t] = nodeState[node];
            node = t > 0 ? back[t][node] : node;
        }
        return buildResult(words, states, frameState, frames);
    }

    private static double emission(double[] x, double[] proto) {
        double sum = 0.0;
        for (int b = 0; b < BANDS; b++) {
            double d = x[b] - proto[b];
            sum += d * d;
        }
        return sum / (BANDS * SIGMA_DB * SIGMA_DB);
    }

    private Alignment buildResult(List<GermanG2p.Word> words, List<State> states, int[] frameState, int frames) {
        int[] startFrame = new int[states.size()];
        int[] endFrame = new int[states.size()];
        Arrays.fill(startFrame, -1);
        for (int t = 0; t < frames; t++) {
            int s = frameState[t];
            if (startFrame[s] < 0) {
                startFrame[s] = t;
            }
            endFrame[s] = t + 1;
        }
        double total = frames * HOP_SEC + (WINDOW_SEC - HOP_SEC);
        List<PhonemeSpan> phonemes = new ArrayList<>();
        for (int s = 0; s < states.size(); s++) {
            State st = states.get(s);
            if (st.pause() || startFrame[s] < 0) {
                continue;
            }
            double a = boundary(startFrame[s]);
            double b = endFrame[s] >= frames ? total : boundary(endFrame[s]);
            if (st.burst() && !phonemes.isEmpty()) {
                PhonemeSpan p = phonemes.get(phonemes.size() - 1);
                phonemes.set(phonemes.size() - 1, new PhonemeSpan(p.phoneme(), p.wordIndex(), p.startSec(), b));
            } else {
                phonemes.add(new PhonemeSpan(st.phoneme(), st.wordIndex(), a, b));
            }
        }
        List<WordSpan> wordSpans = new ArrayList<>();
        List<SyllableSpan> syllables = new ArrayList<>();
        int idx = 0;
        for (int w = 0; w < words.size(); w++) {
            int n = words.get(w).phonemes().size();
            if (n == 0 || idx + n > phonemes.size()) {
                continue;
            }
            List<PhonemeSpan> ps = phonemes.subList(idx, idx + n);
            wordSpans.add(new WordSpan(words.get(w).text(), ps.get(0).startSec(), ps.get(n - 1).endSec()));
            List<Integer> starts = GermanG2p.syllableStarts(words.get(w).phonemes());
            for (int k = 0; k < starts.size(); k++) {
                int from = starts.get(k);
                int to = k + 1 < starts.size() ? starts.get(k + 1) : n;
                syllables.add(new SyllableSpan(w, ps.get(from).startSec(), ps.get(to - 1).endSec()));
            }
            idx += n;
        }
        return new Alignment(wordSpans, syllables, phonemes);
    }

    /** Zeit der Grenze vor Frame {@code k} (Mitte zwischen den Frame-Mittelpunkten). */
    private static double boundary(int k) {
        return k * HOP_SEC + (WINDOW_SEC - HOP_SEC) / 2.0;
    }

    private List<State> buildStates(List<GermanG2p.Word> words, double[] centers) {
        List<State> states = new ArrayList<>();
        states.add(pause(centers));
        for (int w = 0; w < words.size(); w++) {
            List<Phoneme> ps = words.get(w).phonemes();
            for (int i = 0; i < ps.size(); i++) {
                Phoneme p = ps.get(i);
                if (p.isStop()) {
                    states.add(new State(p, w, i, false, false, prototype(p, false, centers), 3));
                    states.add(new State(p, w, i, true, false, prototype(p, true, centers), 1));
                } else {
                    states.add(new State(p, w, i, false, false, prototype(p, false, centers), p.minFrames()));
                }
            }
            states.add(pause(centers));
        }
        return states;
    }

    private static State pause(double[] centers) {
        double[] flat = new double[BANDS];
        Arrays.fill(flat, FLOOR_DB);
        return new State(null, -1, -1, false, true, flat, 1);
    }

    private static double[] bandCenters(int sampleRate) {
        double lo = 100.0;
        double hi = Math.min(7600.0, sampleRate * 0.475);
        double[] c = new double[BANDS + 1];
        double mLo = mel(lo);
        double mHi = mel(hi);
        for (int i = 0; i <= BANDS; i++) {
            c[i] = inverseMel(mLo + (mHi - mLo) * i / BANDS);
        }
        return c;
    }

    private static double mel(double f) {
        return 2595.0 * Math.log10(1.0 + f / 700.0);
    }

    private static double inverseMel(double m) {
        return 700.0 * (Math.pow(10.0, m / 2595.0) - 1.0);
    }

    /** Spektralprototyp in dB relativ zum Vokalmaximum. */
    private static double[] prototype(Phoneme p, boolean burst, double[] edges) {
        double[] raw = new double[BANDS];
        boolean formantLike = p.kind() == Phoneme.Kind.VOWEL || p.kind() == Phoneme.Kind.LIQUID
                || p.kind() == Phoneme.Kind.GLIDE || p.kind() == Phoneme.Kind.NASAL;
        double max = -200.0;
        for (int b = 0; b < BANDS; b++) {
            double f = Math.sqrt(edges[b] * edges[b + 1]);
            double db;
            switch (p.kind()) {
                case VOWEL, LIQUID, GLIDE -> db = formantEnvelope(f, p.f1(), p.f2(), p.f3(),
                        p.kind() == Phoneme.Kind.VOWEL ? 1.0 : 1.8);
                case NASAL -> db = f < 400.0 ? 0.0 : -30.0 - 10.0 * Math.log(f / 400.0) / Math.log(2.0);
                case FRICATIVE, VOICED_FRICATIVE -> db = noiseEnvelope(f, p.noiseHz());
                default -> db = burst ? noiseEnvelope(f, p.noiseHz()) : -40.0;
            }
            if (!burst && f < 400.0) {
                if (p.kind() == Phoneme.Kind.VOICED_FRICATIVE) {
                    db = Math.max(db, -14.0);
                } else if (p.kind() == Phoneme.Kind.VOICED_STOP) {
                    db = Math.max(db, -32.0);
                }
            }
            raw[b] = db;
            max = Math.max(max, db);
        }
        boolean hasLevel = burst || p.kind() != Phoneme.Kind.STOP && p.kind() != Phoneme.Kind.VOICED_STOP;
        double[] out = new double[BANDS];
        for (int b = 0; b < BANDS; b++) {
            double shifted = formantLike ? raw[b] - max : raw[b];
            out[b] = Math.max(FLOOR_DB, shifted + (hasLevel ? p.levelDb() : 0.0));
        }
        return out;
    }

    private static double formantEnvelope(double f, double f1, double f2, double f3, double damping) {
        double best = -60.0;
        double[] fm = {f1, f2, f3};
        for (double c : fm) {
            double bw = (80.0 + 0.1 * c) * damping;
            double g = -10.0 * Math.log10(1.0 + sq((f - c) / bw));
            best = Math.max(best, g);
        }
        double tilt = -6.0 * Math.log(Math.max(f, 300.0) / 300.0) / Math.log(2.0);
        return Math.max(-45.0, best * 0.8 + tilt);
    }

    private static double noiseEnvelope(double f, double cutoff) {
        double slope = f >= cutoff ? 0.0 : -12.0 * Math.log(cutoff / f) / Math.log(2.0);
        return Math.max(-40.0, slope);
    }

    private static double sq(double v) {
        return v * v;
    }

    private double[][] features(float[] audio, int sampleRate, double[] edges) {
        int win = (int) Math.round(WINDOW_SEC * sampleRate);
        int hop = (int) Math.round(HOP_SEC * sampleRate);
        int fft = Integer.highestOneBit(win - 1) << 1;
        int frames = Math.max(0, (audio.length - win) / hop + 1);
        double[][] out = new double[frames][BANDS];
        double[] re = new double[fft];
        double[] im = new double[fft];
        double[] hann = new double[win];
        for (int i = 0; i < win; i++) {
            hann[i] = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * i / (win - 1));
        }
        double[] frameMax = new double[frames];
        for (int t = 0; t < frames; t++) {
            Arrays.fill(re, 0.0);
            Arrays.fill(im, 0.0);
            for (int i = 0; i < win; i++) {
                re[i] = audio[t * hop + i] * hann[i];
            }
            fft(re, im);
            double[] power = new double[fft / 2];
            for (int k = 0; k < power.length; k++) {
                power[k] = re[k] * re[k] + im[k] * im[k];
            }
            double max = -200.0;
            for (int b = 0; b < BANDS; b++) {
                int k0 = (int) Math.ceil(edges[b] * fft / sampleRate);
                int k1 = Math.max(k0 + 1, (int) Math.ceil(edges[b + 1] * fft / sampleRate));
                double sum = 0.0;
                for (int k = k0; k < k1 && k < power.length; k++) {
                    sum += power[k];
                }
                out[t][b] = 10.0 * Math.log10(sum / (k1 - k0) + 1.0e-12);
                max = Math.max(max, out[t][b]);
            }
            frameMax[t] = max;
        }
        double[] sorted = frameMax.clone();
        Arrays.sort(sorted);
        double ref = sorted.length == 0 ? 0.0 : sorted[(int) (0.95 * (sorted.length - 1))];
        for (double[] row : out) {
            for (int b = 0; b < BANDS; b++) {
                row[b] = Math.max(FLOOR_DB, row[b] - ref);
            }
        }
        return out;
    }

    private static void fft(double[] re, double[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) {
                j ^= bit;
            }
            j ^= bit;
            if (i < j) {
                double t = re[i];
                re[i] = re[j];
                re[j] = t;
                t = im[i];
                im[i] = im[j];
                im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = -2.0 * Math.PI / len;
            double wr = Math.cos(ang);
            double wi = Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                double cr = 1.0;
                double ci = 0.0;
                for (int k = 0; k < len / 2; k++) {
                    int u = i + k;
                    int v = u + len / 2;
                    double tr = re[v] * cr - im[v] * ci;
                    double ti = re[v] * ci + im[v] * cr;
                    re[v] = re[u] - tr;
                    im[v] = im[u] - ti;
                    re[u] += tr;
                    im[u] += ti;
                    double ncr = cr * wr - ci * wi;
                    ci = cr * wi + ci * wr;
                    cr = ncr;
                }
            }
        }
    }
}
