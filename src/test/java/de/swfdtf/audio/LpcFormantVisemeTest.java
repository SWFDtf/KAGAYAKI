package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link LpcFormantAnalyzer} und {@link FormantVisemeClassifier} ({@code #2043}).
 *
 * <p>Es liegen keine echten Sprachaufnahmen vor; das Testkorpus ist synthetisch (Quelle-Filter-Synthese mit
 * Literaturformanten, 5 Sprecher mit Vokaltrakt-Skalierung 0,95 bis 1,25, f0 110 bis 240 Hz, Formant-Jitter und
 * Rauschen).</p>
 */
class LpcFormantVisemeTest {

    private static final int SR = 16_000;

    /** Sprache, Phonem, F1, F2, F3, erwartete Mundform. */
    private static final Object[][] CORPUS = {
        {"EN", "i", 270, 2290, 3010, Viseme.E}, {"EN", "I", 390, 1990, 2550, Viseme.E},
        {"EN", "E", 530, 1840, 2480, Viseme.E}, {"EN", "ae", 660, 1720, 2410, Viseme.AI},
        {"EN", "A", 730, 1090, 2440, Viseme.AI}, {"EN", "O", 570, 840, 2410, Viseme.O},
        {"EN", "U", 440, 1020, 2240, Viseme.U}, {"EN", "u", 300, 870, 2240, Viseme.U},
        {"EN", "V", 640, 1190, 2390, Viseme.AI},
        {"DE", "i", 270, 2200, 3000, Viseme.E}, {"DE", "I", 380, 2000, 2550, Viseme.E},
        {"DE", "e", 330, 2150, 2800, Viseme.E}, {"DE", "E", 520, 1850, 2480, Viseme.E},
        {"DE", "a", 780, 1300, 2450, Viseme.AI}, {"DE", "O", 500, 950, 2400, Viseme.O},
        {"DE", "o", 340, 800, 2400, Viseme.O}, {"DE", "U", 400, 1000, 2300, Viseme.U},
        {"DE", "u", 300, 800, 2250, Viseme.U}, {"DE", "2", 330, 1550, 2400, Viseme.O},
        {"DE", "9", 480, 1450, 2400, Viseme.O}, {"DE", "y", 280, 1700, 2200, Viseme.U},
        {"DE", "Y", 380, 1600, 2300, Viseme.U},
        {"JA", "a", 800, 1300, 2500, Viseme.AI}, {"JA", "i", 300, 2300, 3000, Viseme.E},
        {"JA", "u", 350, 1350, 2400, Viseme.U}, {"JA", "e", 500, 1900, 2500, Viseme.E},
        {"JA", "o", 480, 900, 2500, Viseme.O},
    };

    private static final double[][] SPEAKERS = {{120, 1.0}, {110, 0.95}, {190, 1.12}, {210, 1.17}, {240, 1.25}};

    private static double accuracy(long seed) {
        Random rng = new Random(seed);
        FormantVisemeClassifier classifier = new FormantVisemeClassifier();
        int ok = 0;
        int total = 0;
        for (Object[] v : CORPUS) {
            for (double[] spk : SPEAKERS) {
                for (int rep = 0; rep < 3; rep++) {
                    float[] x = SyntheticSpeech.vowel((int) v[2], (int) v[3], (int) v[4], spk[0], spk[1], SR,
                            0.15, rng, 0.1);
                    Viseme got = classifier.classifySegment(x, 400, 1600, SR);
                    total++;
                    if (got == v[5]) {
                        ok++;
                    }
                }
            }
        }
        return ok / (double) total;
    }

    /** Akzeptanz: Klassifikationsgenauigkeit auf isolierten de/en/ja-Vokalsamples übertrifft 85 %. */
    @Test
    void vowelClassificationAccuracyExceeds85PercentOnSyntheticCorpus() {
        double min = 1.0;
        double sum = 0.0;
        long[] seeds = {42, 7, 99};
        for (long seed : seeds) {
            double acc = accuracy(seed);
            System.out.printf("#2043 Vokal-Genauigkeit Seed %d: %.1f %%%n", seed, acc * 100.0);
            min = Math.min(min, acc);
            sum += acc;
        }
        assertTrue(min > 0.85, "Genauigkeit " + min);
        assertTrue(sum / seeds.length > 0.85);
    }

    @Test
    void estimatesFormantsOfOpenVowelWithin10Percent() {
        Random rng = new Random(1);
        float[] x = SyntheticSpeech.vowel(730, 1090, 2440, 120, 1.0, SR, 0.15, rng, 0.1);
        LpcFormantAnalyzer.Formants f = new LpcFormantAnalyzer().analyze(x, 800, 512, SR);
        assertEquals(730, f.f1(), 730 * 0.10);
        assertEquals(1090, f.f2(), 1090 * 0.10);
        assertTrue(f.f0() > 100 && f.f0() < 140, "f0 " + f.f0());
    }

    @Test
    void classifiesAllTenPrestonBlairShapes() {
        Random rng = new Random(3);
        LpcFormantAnalyzer analyzer = new LpcFormantAnalyzer();
        FormantVisemeClassifier classifier = new FormantVisemeClassifier();
        Set<Viseme> seen = EnumSet.noneOf(Viseme.class);
        float[][] frames = {
            SyntheticSpeech.noise(300, SR, 0.1, rng, 0.0005),                          // REST
            SyntheticSpeech.noise(1500, SR, 0.1, rng, 0.03),                           // FV
            SyntheticSpeech.noise(5000, SR, 0.1, rng, 0.05),                           // ETC
            SyntheticSpeech.murmur(140, SR, 0.1, rng, 0.02),                           // MBP
            SyntheticSpeech.vowel(360, 1350, 2800, 140, 1.0, SR, 0.1, rng, 0.03),      // L
            SyntheticSpeech.vowel(300, 700, 2300, 140, 1.0, SR, 0.1, rng, 0.03),       // WQ
            SyntheticSpeech.vowel(780, 1300, 2450, 120, 1.0, SR, 0.1, rng, 0.1),       // AI
            SyntheticSpeech.vowel(330, 2150, 2800, 120, 1.0, SR, 0.1, rng, 0.1),       // E
            SyntheticSpeech.vowel(340, 800, 2400, 120, 1.0, SR, 0.1, rng, 0.1),        // O
            SyntheticSpeech.vowel(440, 1020, 2240, 120, 1.0, SR, 0.1, rng, 0.1),       // U
        };
        Viseme[] expected = {Viseme.REST, Viseme.FV, Viseme.ETC, Viseme.MBP, Viseme.L, Viseme.WQ, Viseme.AI,
            Viseme.E, Viseme.O, Viseme.U};
        for (int i = 0; i < frames.length; i++) {
            Viseme v = i < 6 ? classifier.classify(analyzer.analyze(frames[i], 100, 512, SR))
                    : classifier.classifySegment(frames[i], 0, frames[i].length, SR);
            assertEquals(expected[i], v, "Frame " + i);
            seen.add(v);
        }
        assertEquals(10, seen.size());
    }
}
