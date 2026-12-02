package de.swfdtf.audio;

/**
 * Klassifiziert LPC-Formanten in Preston-Blair-Mundformen ({@code #2043}).
 *
 * <p>Entscheidungsfolge je Frame: (1) Stille unter {@link #SILENCE_RMS} ergibt {@link Viseme#REST}; (2) stimmlose
 * Frames (hohe Nulldurchgangsrate) ergeben {@link Viseme#FV} (weiches Rauschen) bzw. {@link Viseme#ETC} (scharfes
 * Zischen); (3) leise stimmhafte Frames mit fast ausschließlich tiefer Energie ergeben {@link Viseme#MBP}
 * (Verschlussmurmeln), leise Frames mit F1 &lt; 420 Hz und F2 zwischen 1000 und 1700 Hz {@link Viseme#L}, mit tiefem
 * F2 {@link Viseme#WQ}; (4) laute stimmhafte Frames werden dem Vokal-Prototyp mit den geringsten
 * Zuordnungskosten (log-Frequenzabstand zu den LPC-Polen bei gleichzeitig geschätzter Vokaltrakt-Skalierung)
 * einer der Mundformen {@code AI},
 * {@code E}, {@code O}, {@code U} zugeordnet. Die Pegelschwellen setzen eine auf voiced RMS ≈ 0,1 normierte
 * Eingabe voraus.</p>
 */
public final class FormantVisemeClassifier {

    /** RMS unter dieser Schwelle gilt als Ruhe. */
    public static final double SILENCE_RMS = 0.003;

    private static final double WEAK_VOICED_RMS = 0.04;
    private static final double UNVOICED_ZCR = 0.25;
    private static final double SHARP_FRICATIVE_ZCR = 0.65;

    /**
     * Erzeugt einen Klassifikator (zustandslos).
     */
    public FormantVisemeClassifier() {
        // zustandslos
    }

    private record Prototype(Viseme viseme, double f1, double f2, double f3) { }

    /** Vokalprototypen (Mittelwerte aus Peterson-Barney und Pätzold-Simpson, sprachübergreifend vereinigt). */
    private static final Prototype[] PROTOTYPES = {
        new Prototype(Viseme.AI, 780, 1250, 2450), new Prototype(Viseme.AI, 700, 1700, 2400),
        new Prototype(Viseme.AI, 650, 1150, 2400),
        new Prototype(Viseme.E, 280, 2250, 3000), new Prototype(Viseme.E, 400, 2000, 2550),
        new Prototype(Viseme.E, 330, 2150, 2800), new Prototype(Viseme.E, 530, 1850, 2480),
        new Prototype(Viseme.O, 340, 800, 2400), new Prototype(Viseme.O, 560, 900, 2400),
        new Prototype(Viseme.O, 350, 1550, 2400), new Prototype(Viseme.O, 480, 1450, 2400),
        new Prototype(Viseme.U, 300, 850, 2250), new Prototype(Viseme.U, 430, 1010, 2240),
        new Prototype(Viseme.U, 290, 1700, 2200), new Prototype(Viseme.U, 380, 1600, 2300),
        new Prototype(Viseme.U, 350, 1350, 2400),
    };

    /**
     * Klassifiziert ein Segment (z. B. einen isolierten Vokal) per Mehrheitsentscheid über überlappende 32-ms-Frames
     * (Hop 8 ms); das macht die Entscheidung robust gegen einzelne fehlgeschätzte LPC-Pole.
     *
     * @param samples    Signal
     * @param offset     Startindex
     * @param length     Länge in Samples
     * @param sampleRate Abtastrate in Hz
     * @return häufigste Mundform der Frames
     */
    public Viseme classifySegment(float[] samples, int offset, int length, int sampleRate) {
        LpcFormantAnalyzer analyzer = new LpcFormantAnalyzer();
        int frame = sampleRate * 32 / 1000;
        int hop = Math.max(1, sampleRate * 8 / 1000);
        int[] votes = new int[Viseme.values().length];
        for (int start = offset; start + frame <= offset + length; start += hop) {
            votes[classify(analyzer.analyze(samples, start, frame, sampleRate)).ordinal()]++;
        }
        int best = 0;
        for (int i = 1; i < votes.length; i++) {
            if (votes[i] > votes[best]) {
                best = i;
            }
        }
        return Viseme.values()[best];
    }

    /**
     * Klassifiziert einen Frame.
     *
     * @param f Analyseergebnis von {@link LpcFormantAnalyzer#analyze}
     * @return Mundform
     */
    public Viseme classify(LpcFormantAnalyzer.Formants f) {
        if (f.rms() < SILENCE_RMS) {
            return Viseme.REST;
        }
        if (f.zeroCrossingRate() > UNVOICED_ZCR) {
            return f.zeroCrossingRate() > SHARP_FRICATIVE_ZCR ? Viseme.ETC : Viseme.FV;
        }
        boolean weak = f.rms() < WEAK_VOICED_RMS;
        if (weak && f.lowBandRatio() > 0.97) {
            return Viseme.MBP;
        }
        if (f.candidates().length < 2) {
            return Viseme.REST;
        }
        if (weak && f.f1() < 420.0) {
            if (f.f2() >= 1000.0 && f.f2() <= 1700.0) {
                return Viseme.L;
            }
            if (f.f2() < 1000.0) {
                return Viseme.WQ;
            }
        }
        Viseme best = Viseme.REST;
        double bestCost = Double.MAX_VALUE;
        for (Prototype p : PROTOTYPES) {
            double cost = matchCost(p, f.candidates(), f.f0());
            if (cost < bestCost) {
                bestCost = cost;
                best = p.viseme();
            }
        }
        return best;
    }

    /**
     * Kosten der Zuordnung eines Prototyps zu den Kandidatenpolen: F1 und F2 des Prototyps (mit F3 geringer
     * gewichtet) werden nach Skalierung um einen Vokaltrakt-Faktor {@code s} streng aufsteigenden Kandidaten
     * zugeordnet; Fehler in log-Frequenz. Die Skalierung wird an einen aus der Grundfrequenz abgeleiteten
     * Erwartungswert
     * ({@code (f0/120)^0,3}) gebunden (hohe Stimmen haben im Mittel kürzere Vokaltrakte).
     */
    private static double matchCost(Prototype p, double[] cand, double f0) {
        double prior = f0 > 0.0 ? Math.log(Math.max(0.9, Math.min(1.3, Math.pow(f0 / 120.0, 0.3)))) : 0.0;
        double best = Double.MAX_VALUE;
        double[] pf = {p.f1(), p.f2(), p.f3()};
        // F1 geringer gewichtet: LPC verzerrt tiefe F1 durch benachbarte Grundton-Obertöne.
        double[] w = {0.5, 1.0, 1.5};
        for (double s = 0.9; s <= 1.3001; s += 0.05) {
            double scalePenalty = 25.0 * sq(Math.log(s) - prior);
            for (int i = 0; i < cand.length; i++) {
                for (int j = i + 1; j < cand.length; j++) {
                    double c = scalePenalty + w[0] * sq(Math.log(cand[i] / (pf[0] * s)))
                            + w[1] * sq(Math.log(cand[j] / (pf[1] * s)));
                    double c3 = w[2] * 0.1;
                    for (int k = j + 1; k < cand.length; k++) {
                        c3 = Math.min(c3, w[2] * sq(Math.log(cand[k] / (pf[2] * s))));
                    }
                    best = Math.min(best, c + c3);
                }
            }
        }
        return best;
    }

    private static double sq(double v) {
        return v * v;
    }
}
