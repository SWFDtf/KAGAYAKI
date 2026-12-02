package de.swfdtf.audio;

import java.util.List;
import java.util.Random;

/**
 * Test-Hilfsklasse: Quelle-Filter-Sprachsynthese (Impulszug plus Formant-Kaskade, Rauschquellen), mit der Testkorpora
 * für Formant-, Viseme- und Alignment-Tests erzeugt werden. Es liegen keine echten Sprachaufnahmen im Repository vor;
 * alle Korpora sind daher synthetisch.
 */
final class SyntheticSpeech {

    private SyntheticSpeech() {
    }

    /** Ein Resonator nach Klatt. */
    private static final class Resonator {
        private final double a;
        private final double b;
        private final double c;
        private double y1;
        private double y2;

        Resonator(double freq, double bw, int sr) {
            double t = 1.0 / sr;
            c = -Math.exp(-2.0 * Math.PI * bw * t);
            b = 2.0 * Math.exp(-Math.PI * bw * t) * Math.cos(2.0 * Math.PI * freq * t);
            a = 1.0 - b - c;
        }

        double process(double x) {
            double y = a * x + b * y1 + c * y2;
            y2 = y1;
            y1 = y;
            return y;
        }
    }

    /**
     * Stimmhafter Vokal.
     *
     * @param f1    F1 in Hz (vor Skalierung)
     * @param f2    F2 in Hz
     * @param f3    F3 in Hz
     * @param f0    Grundfrequenz in Hz
     * @param scale Vokaltrakt-Skalierung (Frauen ca. 1,17)
     * @param sr    Abtastrate
     * @param secs  Dauer
     * @param rng   Zufall für Jitter und Rauschen
     * @param rms   Ziel-RMS
     * @return Samples
     */
    static float[] vowel(double f1, double f2, double f3, double f0, double scale, int sr, double secs,
                         Random rng, double rms) {
        int n = (int) (secs * sr);
        double[] source = new double[n];
        double next = 0.0;
        while (next < n) {
            source[(int) next] = 1.0;
            next += sr / (f0 * (1.0 + 0.02 * rng.nextGaussian()));
        }
        // Glottale Neigung: zwei Ein-Pol-Tiefpässe
        double lp1 = 0.0;
        double lp2 = 0.0;
        for (int i = 0; i < n; i++) {
            lp1 += 0.12 * (source[i] - lp1);
            lp2 += 0.12 * (lp1 - lp2);
            source[i] = lp2;
        }
        double j = 1.0 + 0.04 * rng.nextGaussian();
        Resonator[] cascade = {
            new Resonator(f1 * scale * j, 60 + 0.04 * f1, sr),
            new Resonator(f2 * scale * (1.0 + 0.03 * rng.nextGaussian()), 90 + 0.04 * f2, sr),
            new Resonator(f3 * scale * (1.0 + 0.02 * rng.nextGaussian()), 150, sr),
            new Resonator(3500 * scale, 200, sr),
            new Resonator(4500 * scale, 250, sr),
        };
        float[] out = new float[n];
        double prev = 0.0;
        for (int i = 0; i < n; i++) {
            double v = source[i];
            for (Resonator r : cascade) {
                v = r.process(v);
            }
            // Lippenabstrahlung: erste Differenz (+6 dB/Oktave)
            out[i] = (float) (v - prev);
            prev = v;
        }
        return normalize(out, rms, rng, 0.02);
    }

    /**
     * Rauschen mit einfacher spektraler Färbung (Frikativ).
     *
     * @param highpassHz Ein-Pol-Hochpass-Eckfrequenz (höher = schärfer)
     * @param sr         Abtastrate
     * @param secs       Dauer
     * @param rng        Zufall
     * @param rms        Ziel-RMS
     * @return Samples
     */
    static float[] noise(double highpassHz, int sr, double secs, Random rng, double rms) {
        int n = (int) (secs * sr);
        float[] out = new float[n];
        double a = Math.exp(-2.0 * Math.PI * highpassHz / sr);
        double px = 0.0;
        double py = 0.0;
        double qx = 0.0;
        double qy = 0.0;
        for (int i = 0; i < n; i++) {
            double x = rng.nextGaussian();
            double y = a * (py + x - px);
            px = x;
            py = y;
            double z = a * (qy + y - qx);
            qx = y;
            qy = z;
            out[i] = (float) z;
        }
        return normalize(out, rms, rng, 0.0);
    }

    /**
     * Tiefes stimmhaftes Murmeln (Nasal/Verschluss).
     *
     * @param f0   Grundfrequenz
     * @param sr   Abtastrate
     * @param secs Dauer
     * @param rng  Zufall
     * @param rms  Ziel-RMS
     * @return Samples
     */
    static float[] murmur(double f0, int sr, double secs, Random rng, double rms) {
        int n = (int) (secs * sr);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            double t = i / (double) sr;
            out[i] = (float) (Math.sin(2 * Math.PI * f0 * t) + 0.3 * Math.sin(4 * Math.PI * f0 * t));
        }
        return normalize(out, rms, rng, 0.002);
    }

    /**
     * Skaliert auf Ziel-RMS und addiert weißes Rauschen.
     *
     * @param x        Signal (wird verändert)
     * @param rms      Ziel-RMS
     * @param rng      Zufall
     * @param noiseRel Rauschanteil relativ zum Ziel-RMS
     * @return {@code x}
     */
    static float[] normalize(float[] x, double rms, Random rng, double noiseRel) {
        double e = 0.0;
        for (float v : x) {
            e += (double) v * v;
        }
        double g = e <= 0 ? 0.0 : rms / Math.sqrt(e / x.length);
        for (int i = 0; i < x.length; i++) {
            x[i] = (float) (x[i] * g + noiseRel * rms * rng.nextGaussian());
        }
        return x;
    }

    /**
     * Synthetisierte Äußerung samt Wahrheitsgrenzen.
     *
     * @param audio     Samples
     * @param wordStart Wortanfänge in Sekunden
     * @param wordEnd   Wortenden in Sekunden
     * @param phonemeStart Phonembeginne in Sekunden (alle Wörter hintereinander)
     */
    record Utterance(float[] audio, double[] wordStart, double[] wordEnd, double[] phonemeStart) { }

    private static double baseDuration(Phoneme p) {
        return switch (p.kind()) {
            case VOWEL -> p == Phoneme.SCHWA || p == Phoneme.VOCALIC_R ? 0.05
                    : p == Phoneme.E || p == Phoneme.I || p == Phoneme.O || p == Phoneme.U || p == Phoneme.Y
                    || p == Phoneme.OE ? 0.13 : 0.09;
            case NASAL -> 0.07;
            case LIQUID -> 0.06;
            case GLIDE -> 0.05;
            case FRICATIVE, VOICED_FRICATIVE -> p == Phoneme.S || p == Phoneme.SH ? 0.11 : 0.07;
            default -> 0.08;
        };
    }

    /**
     * Synthetisiert einen Satz aus Phonemen (eigener Sprecher: Skalierung 1,08, f0 140 Hz, zufällige Dauern).
     *
     * @param words        Wörter mit Phonemen
     * @param pauseAfter   Indizes der Wörter, nach denen eine Pause (150 ms) liegt
     * @param targetSeconds Zieldauer, auf die die Phonemdauern skaliert werden
     * @param sr           Abtastrate
     * @param rng          Zufall
     * @return Äußerung mit Wahrheitszeiten
     */
    static Utterance utterance(List<GermanG2p.Word> words, java.util.Set<Integer> pauseAfter, double targetSeconds,
                               int sr, Random rng) {
        double raw = 0.0;
        for (int w = 0; w < words.size(); w++) {
            for (Phoneme p : words.get(w).phonemes()) {
                raw += baseDuration(p) + (p.isStop() ? 0.02 : 0.0);
            }
            raw += pauseAfter.contains(w) ? 0.15 : 0.0;
        }
        double speed = targetSeconds / raw;
        java.util.ArrayList<float[]> chunks = new java.util.ArrayList<>();
        double[] ws = new double[words.size()];
        double[] we = new double[words.size()];
        java.util.ArrayList<Double> ps = new java.util.ArrayList<>();
        double t = 0.0;
        int total = 0;
        for (int w = 0; w < words.size(); w++) {
            ws[w] = t;
            for (Phoneme p : words.get(w).phonemes()) {
                ps.add(t);
                double d = baseDuration(p) * speed * (1.0 + 0.2 * (rng.nextDouble() - 0.5));
                float[] seg = phoneme(p, d, sr, rng);
                if (p.isStop()) {
                    seg = concat(phonemeClosure(p, 0.06 * speed, sr, rng), seg);
                    d += 0.06 * speed;
                }
                chunks.add(seg);
                total += seg.length;
                t += seg.length / (double) sr;
            }
            we[w] = t;
            if (pauseAfter.contains(w)) {
                float[] gap = new float[(int) (0.15 * sr)];
                for (int i = 0; i < gap.length; i++) {
                    gap[i] = (float) (0.0003 * rng.nextGaussian());
                }
                chunks.add(gap);
                total += gap.length;
                t += gap.length / (double) sr;
            }
        }
        float[] audio = new float[total];
        int pos = 0;
        for (float[] c : chunks) {
            System.arraycopy(c, 0, audio, pos, c.length);
            pos += c.length;
        }
        double[] pst = new double[ps.size()];
        for (int i = 0; i < pst.length; i++) {
            pst[i] = ps.get(i);
        }
        return new Utterance(audio, ws, we, pst);
    }

    private static float[] concat(float[] a, float[] b) {
        float[] out = new float[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private static double amp(Phoneme p, Random rng) {
        return 0.1 * Math.pow(10.0, (p.levelDb() + 2.0 * rng.nextGaussian()) / 20.0);
    }

    private static float[] phonemeClosure(Phoneme p, double secs, int sr, Random rng) {
        if (p.kind() == Phoneme.Kind.VOICED_STOP) {
            return murmur(140, sr, secs, rng, 0.1 * Math.pow(10.0, -32.0 / 20.0));
        }
        return noise(300, sr, secs, rng, 0.0005);
    }

    private static float[] phoneme(Phoneme p, double secs, int sr, Random rng) {
        double scale = 1.08;
        switch (p.kind()) {
            case VOWEL, LIQUID, GLIDE -> {
                return vowel(p.f1(), p.f2(), p.f3(), 140.0, scale, sr, secs, rng, amp(p, rng));
            }
            case NASAL -> {
                return murmur(140.0, sr, secs, rng, amp(p, rng));
            }
            case FRICATIVE -> {
                return noise(p.noiseHz() * 0.9, sr, secs, rng, amp(p, rng));
            }
            case VOICED_FRICATIVE -> {
                float[] n = noise(p.noiseHz() * 0.9, sr, secs, rng, amp(p, rng));
                float[] m = murmur(140.0, sr, secs, rng, 0.1 * Math.pow(10.0, -14.0 / 20.0));
                for (int i = 0; i < n.length; i++) {
                    n[i] += m[i];
                }
                return n;
            }
            default -> {
                return noise(p.noiseHz() * 0.9, sr, Math.min(secs, 0.02), rng, amp(p, rng));
            }
        }
    }
}
