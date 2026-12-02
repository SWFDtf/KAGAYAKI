package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Linear-Predictive-Coding-Formantschätzer ({@code #2043}).
 *
 * <p>Pipeline: Pre-Emphase (0,97), Hamming-Fenster, Autokorrelation, Levinson-Durbin (Standardordnung
 * {@value #DEFAULT_ORDER}), Nullstellen des Prädiktorpolynoms per Durand-Kerner-Verfahren und Umrechnung der
 * Polpaare der oberen Halbebene in Frequenz und Bandbreite. Als Formanten gelten Pole mit Frequenz &gt; 90 Hz und
 * Bandbreite &lt; 450 Hz; die tiefsten drei ergeben F1 bis F3. Ab 12 kHz Abtastrate wird vor der Analyse auf etwa 8 kHz
 * dezimiert (12 Pole genügen dann für F1 bis F3 plus Spektralneigung).</p>
 */
public final class LpcFormantAnalyzer {

    /** Standard-LPC-Ordnung. */
    public static final int DEFAULT_ORDER = 12;

    private static final double MIN_FORMANT_HZ = 90.0;
    private static final double MAX_BANDWIDTH_HZ = 450.0;

    /**
     * Analyseergebnis eines Frames.
     *
     * @param f1          erster Formant in Hz (0 wenn nicht gefunden)
     * @param f2          zweiter Formant in Hz (0 wenn nicht gefunden)
     * @param f3          dritter Formant in Hz (0 wenn nicht gefunden)
     * @param rms         Effektivwert des Frames
     * @param zeroCrossingRate Nulldurchgangsrate (Anteil der Sample-Paare mit Vorzeichenwechsel)
     * @param lowBandRatio Energieanteil unterhalb von 500 Hz (per Goertzel-Bänder geschätzt)
     * @param f0          geschätzte Grundfrequenz in Hz (0 bei fehlender Periodizität)
     * @param candidates alle formantartigen Pole (aufsteigend, in Hz), auch über F3 hinaus
     */
    public record Formants(double f1, double f2, double f3, double rms, double zeroCrossingRate,
                           double lowBandRatio, double f0, double[] candidates) {

        /**
         * Prüft, ob drei Formanten gefunden wurden.
         *
         * @return {@code true} wenn F1, F2 und F3 vorhanden
         */
        public boolean complete() {
            return f1 > 0 && f2 > 0 && f3 > 0;
        }
    }

    private final int order;

    /**
     * Erzeugt einen Analysator der Ordnung {@value #DEFAULT_ORDER}.
     */
    public LpcFormantAnalyzer() {
        this(DEFAULT_ORDER);
    }

    /**
     * Erzeugt einen Analysator.
     *
     * @param order LPC-Ordnung (&gt;= 4)
     */
    public LpcFormantAnalyzer(int order) {
        if (order < 4) {
            throw new IllegalArgumentException("order must be >= 4");
        }
        this.order = order;
    }

    /**
     * Analysiert einen Frame.
     *
     * @param samples    Signal
     * @param offset     Startindex
     * @param length     Framelänge (mindestens {@code 8 * order * Dezimierungsfaktor})
     * @param sampleRate Abtastrate in Hz
     * @return Formanten und Zusatzmerkmale
     */
    public Formants analyze(float[] samples, int offset, int length, int sampleRate) {
        if (length < 8 * order * Math.max(1, sampleRate >= 12000 ? Math.round(sampleRate / 8000.0f) : 1)) {
            throw new IllegalArgumentException("frame too short");
        }
        double energy = 0.0;
        int crossings = 0;
        for (int i = 0; i < length; i++) {
            energy += (double) samples[offset + i] * samples[offset + i];
            if (i > 0 && (samples[offset + i] >= 0) != (samples[offset + i - 1] >= 0)) {
                crossings++;
            }
        }
        double rms = Math.sqrt(energy / length);
        double zcr = crossings / (double) (length - 1);
        double lowRatio = lowBandRatio(samples, offset, length, sampleRate);
        double f0 = estimateF0(samples, offset, length, sampleRate);
        int factor = sampleRate >= 12000 ? Math.round(sampleRate / 8000.0f) : 1;
        double[] y = factor > 1 ? decimate(samples, offset, length, factor) : toDouble(samples, offset, length);
        int rate = sampleRate / factor;
        length = y.length;
        double[] x = new double[length];
        double prev = 0.0;
        for (int i = 0; i < length; i++) {
            double s = y[i];
            double pre = s - 0.97 * prev;
            prev = s;
            double w = 0.54 - 0.46 * Math.cos(2.0 * Math.PI * i / (length - 1));
            x[i] = pre * w;
        }
        double[] r = new double[order + 1];
        for (int lag = 0; lag <= order; lag++) {
            double sum = 0.0;
            for (int i = lag; i < length; i++) {
                sum += x[i] * x[i - lag];
            }
            r[lag] = sum;
        }
        if (r[0] <= 1.0e-12) {
            return new Formants(0, 0, 0, rms, zcr, lowRatio, f0, new double[0]);
        }
        r[0] *= 1.0 + 1.0e-9;
        double[] a = levinson(r);
        List<double[]> poles = roots(a);
        List<double[]> formants = new ArrayList<>();
        for (double[] z : poles) {
            if (z[1] <= 0.0) {
                continue;
            }
            double mag = Math.hypot(z[0], z[1]);
            double freq = Math.atan2(z[1], z[0]) * rate / (2.0 * Math.PI);
            double bw = -Math.log(mag) * rate / Math.PI;
            if (freq > MIN_FORMANT_HZ && freq < rate / 2.0 - 100.0 && bw < MAX_BANDWIDTH_HZ) {
                formants.add(new double[] {freq, bw});
            }
        }
        formants.sort((p, q) -> Double.compare(p[0], q[0]));
        double f1 = formants.size() > 0 ? formants.get(0)[0] : 0.0;
        double f2 = formants.size() > 1 ? formants.get(1)[0] : 0.0;
        double f3 = formants.size() > 2 ? formants.get(2)[0] : 0.0;
        double[] cand = new double[formants.size()];
        for (int i = 0; i < cand.length; i++) {
            cand[i] = formants.get(i)[0];
        }
        return new Formants(f1, f2, f3, rms, zcr, lowRatio, f0, cand);
    }

    /** Grundfrequenz per normierter Autokorrelation (70 bis 400 Hz, Schwelle 0,3). */
    private static double estimateF0(float[] s, int off, int len, int sampleRate) {
        int minLag = sampleRate / 400;
        int maxLag = Math.min(sampleRate / 70, len / 2);
        double e0 = 0.0;
        for (int i = 0; i < len; i++) {
            e0 += (double) s[off + i] * s[off + i];
        }
        double best = 0.0;
        int bestLag = 0;
        for (int lag = minLag; lag <= maxLag; lag++) {
            double acc = 0.0;
            double e1 = 0.0;
            for (int i = lag; i < len; i++) {
                acc += (double) s[off + i] * s[off + i - lag];
                e1 += (double) s[off + i - lag] * s[off + i - lag];
            }
            double norm = acc / Math.sqrt(Math.max(1.0e-30, e0 * e1));
            if (norm > best) {
                best = norm;
                bestLag = lag;
            }
        }
        return best > 0.3 && bestLag > 0 ? (double) sampleRate / bestLag : 0.0;
    }

    private static double[] toDouble(float[] s, int off, int len) {
        double[] d = new double[len];
        for (int i = 0; i < len; i++) {
            d[i] = s[off + i];
        }
        return d;
    }

    /** Dezimierung mit Hann-gefenstertem Sinc-Tiefpass (Eckfrequenz 0,45 der neuen Abtastrate). */
    private static double[] decimate(float[] s, int off, int len, int factor) {
        int half = 4 * factor;
        double fc = 0.45 / factor;
        double[] h = new double[2 * half + 1];
        double sum = 0.0;
        for (int k = -half; k <= half; k++) {
            double sinc = k == 0 ? 2.0 * fc : Math.sin(2.0 * Math.PI * fc * k) / (Math.PI * k);
            h[k + half] = sinc * (0.5 + 0.5 * Math.cos(Math.PI * k / (half + 1)));
            sum += h[k + half];
        }
        int n = (len - 2 * half) / factor;
        double[] out = new double[Math.max(n, 0)];
        for (int i = 0; i < out.length; i++) {
            int c = half + i * factor;
            double acc = 0.0;
            for (int k = -half; k <= half; k++) {
                acc += h[k + half] * s[off + c + k];
            }
            out[i] = acc / sum;
        }
        return out;
    }

    /** Energieanteil unter 500 Hz über Goertzel-Bänder (Vielfache von 62,5 Hz bis 4 kHz). */
    private static double lowBandRatio(float[] s, int off, int len, int sampleRate) {
        double low = 0.0;
        double total = 0.0;
        for (double f = 62.5; f < 4000.0; f += 62.5) {
            double m = AudioDsp.computeGoertzelMagnitude(s, off, len, (float) f, sampleRate);
            double e = m * m;
            total += e;
            if (f < 500.0) {
                low += e;
            }
        }
        return total <= 0.0 ? 0.0 : low / total;
    }

    private double[] levinson(double[] r) {
        double[] a = new double[order + 1];
        double[] tmp = new double[order + 1];
        a[0] = 1.0;
        double err = r[0];
        for (int i = 1; i <= order; i++) {
            double acc = r[i];
            for (int j = 1; j < i; j++) {
                acc += a[j] * r[i - j];
            }
            double k = -acc / err;
            System.arraycopy(a, 0, tmp, 0, i);
            for (int j = 1; j < i; j++) {
                a[j] = tmp[j] + k * tmp[i - j];
            }
            a[i] = k;
            err *= 1.0 - k * k;
            if (err <= 1.0e-18) {
                break;
            }
        }
        return a;
    }

    /** Nullstellen von {@code z^p + a1 z^(p-1) + ... + ap} per Durand-Kerner; Rückgabe {re, im}-Paare. */
    private List<double[]> roots(double[] a) {
        int n = order;
        double[] re = new double[n];
        double[] im = new double[n];
        for (int i = 0; i < n; i++) {
            double ang = 2.0 * Math.PI * (i + 0.25) / n;
            re[i] = 0.9 * Math.cos(ang);
            im[i] = 0.9 * Math.sin(ang);
        }
        for (int iter = 0; iter < 300; iter++) {
            double maxDelta = 0.0;
            for (int i = 0; i < n; i++) {
                double pr = 1.0;
                double pi = 0.0;
                for (int k = 1; k <= n; k++) {
                    double nr = pr * re[i] - pi * im[i] + a[k];
                    double ni = pr * im[i] + pi * re[i];
                    pr = nr;
                    pi = ni;
                }
                double dr = 1.0;
                double di = 0.0;
                for (int j = 0; j < n; j++) {
                    if (j == i) {
                        continue;
                    }
                    double er = re[i] - re[j];
                    double ei = im[i] - im[j];
                    double nr = dr * er - di * ei;
                    double ni = dr * ei + di * er;
                    dr = nr;
                    di = ni;
                }
                double den = dr * dr + di * di;
                if (den < 1.0e-30) {
                    continue;
                }
                double qr = (pr * dr + pi * di) / den;
                double qi = (pi * dr - pr * di) / den;
                re[i] -= qr;
                im[i] -= qi;
                maxDelta = Math.max(maxDelta, Math.hypot(qr, qi));
            }
            if (maxDelta < 1.0e-12) {
                break;
            }
        }
        List<double[]> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            out.add(new double[] {re[i], im[i]});
        }
        return out;
    }
}
