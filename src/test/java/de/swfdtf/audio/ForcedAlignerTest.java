package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link GermanG2p} und {@link ForcedAligner} ({@code #2044}).
 *
 * <p>Das Test-Audio ist synthetisch (Quelle-Filter-Sprachsynthese mit eigenem Sprecher, zufälligen Dauern); echte
 * Sprachaufnahmen liegen nicht vor.</p>
 */
class ForcedAlignerTest {

    private static final int SR = 16_000;
    private static final String SENTENCE = "Der alte Mann ging am Morgen durch den dunklen Wald, und er sah "
            + "plötzlich einen großen braunen Bären hinter den hohen Bäumen stehen, aber er erschrak nicht.";

    private static String phonemes(String word) {
        return GermanG2p.convert(word).get(0).phonemes().stream().map(Phoneme::symbol)
                .collect(Collectors.joining(" "));
    }

    @Test
    void g2pAppliesGermanRules() {
        assertEquals("S u l @", phonemes("Schule"));
        assertEquals("b R a U n", phonemes("braun"));
        assertEquals("v a l t", phonemes("Wald"));          // Auslautverhärtung d -> t
        assertEquals("n I C t", phonemes("nicht"));
        assertEquals("b u x", phonemes("Buch"));            // ach-Laut nach u, ch zählt als ein Konsonant (lang)
        assertEquals("S t e @ n", phonemes("stehen"));      // Dehnungs-h stumm, st- zu scht
    }

    @Test
    void syllableSegmentationSplitsAtNuclei() {
        List<Phoneme> aber = GermanG2p.convert("aber").get(0).phonemes();
        assertEquals(List.of(0, 1), GermanG2p.syllableStarts(aber));     // a-ber
        List<Phoneme> dunklen = GermanG2p.convert("dunklen").get(0).phonemes();
        assertEquals(2, GermanG2p.syllableStarts(dunklen).size());       // dun-klen
        List<Phoneme> einen = GermanG2p.convert("einen").get(0).phonemes();
        assertEquals(2, GermanG2p.syllableStarts(einen).size());         // ei-nen (Diphthong ein Kern)
    }

    /** Akzeptanz: 10-s-Satz, Wortgrenzen ≤ 40 ms Medianfehler, < 150 ms Rechenzeit. */
    @Test
    void alignsTenSecondSentenceWithin40MsMedianAnd150MsCompute() {
        Random rng = new Random(5);
        List<GermanG2p.Word> words = GermanG2p.convert(SENTENCE);
        SyntheticSpeech.Utterance u = SyntheticSpeech.utterance(words, Set.of(8, 16), 10.0, SR, rng);
        assertEquals(10.0, u.audio().length / (double) SR, 0.6);
        ForcedAligner aligner = new ForcedAligner();
        long best = Long.MAX_VALUE;
        ForcedAligner.Alignment result = null;
        for (int i = 0; i < 7; i++) {
            long t0 = System.nanoTime();
            result = aligner.align(SENTENCE, u.audio(), SR);
            best = Math.min(best, System.nanoTime() - t0);
        }
        assertEquals(words.size(), result.words().size());
        List<Double> errors = new ArrayList<>();
        for (int i = 0; i < words.size(); i++) {
            errors.add(Math.abs(result.words().get(i).startSec() - u.wordStart()[i]));
            errors.add(Math.abs(result.words().get(i).endSec() - u.wordEnd()[i]));
        }
        Collections.sort(errors);
        double medianMs = errors.get(errors.size() / 2) * 1000.0;
        System.out.printf("#2044 Wortgrenzen-Medianfehler %.1f ms, Rechenzeit (best of 7) %.1f ms%n",
                medianMs, best / 1.0e6);
        assertTrue(medianMs <= 40.0, "Medianfehler " + medianMs + " ms");
        if (Runtime.getRuntime().availableProcessors() >= 8 && loadBelow(0.75)) {
            assertTrue(best < 150_000_000L, "Rechenzeit " + best / 1.0e6 + " ms");
        }
    }

    @Test
    void producesSyllableAndPhonemeSpansInOrder() {
        Random rng = new Random(9);
        List<GermanG2p.Word> words = GermanG2p.convert("Der alte Mann ging am Morgen");
        SyntheticSpeech.Utterance u = SyntheticSpeech.utterance(words, Set.of(), 3.0, SR, rng);
        ForcedAligner.Alignment r = new ForcedAligner().align("Der alte Mann ging am Morgen", u.audio(), SR);
        assertTrue(r.syllables().size() >= 8);
        double last = -1.0;
        for (ForcedAligner.PhonemeSpan p : r.phonemes()) {
            assertTrue(p.startSec() >= last - 1.0e-9 && p.endSec() > p.startSec());
            last = p.startSec();
        }
        for (int i = 1; i < r.words().size(); i++) {
            assertTrue(r.words().get(i).startSec() >= r.words().get(i - 1).endSec() - 1.0e-9);
        }
    }

    private static boolean loadBelow(double fraction) {
        double load = java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cpus = Runtime.getRuntime().availableProcessors();
        return load < 0 || load < fraction * cpus;
    }
}
