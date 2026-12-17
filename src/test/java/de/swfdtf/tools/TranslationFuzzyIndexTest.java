package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(240)
class TranslationFuzzyIndexTest {

    private static final String[] WORDS = ("ich du er sie wir ihr nicht aber und oder doch noch schon nur heute morgen "
            + "gestern Wald Schloss Spiegel Königin Apfel Zwerg Haus Nacht Tag Weg Herz Hand Auge Stimme Traum "
            + "gehen kommen sehen sagen hören finden suchen warten laufen schlafen wissen glauben bleiben helfen "
            + "klein groß alt neu dunkel hell leise laut schön böse gut kalt warm tief weit hier dort niemals immer "
            + "vielleicht wirklich plötzlich langsam schnell zurück hinaus hinein darüber darunter Geheimnis "
            + "Versprechen Erinnerung Sehnsucht Abschied Rückkehr Jäger Prinz Mutter Schwester Bruder").split(" ");

    private static String sentence(Random random) {
        StringBuilder sb = new StringBuilder();
        int words = 4 + random.nextInt(11);
        for (int i = 0; i < words; i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(WORDS[random.nextInt(WORDS.length)]);
        }
        return sb.append(random.nextBoolean() ? '.' : '?').toString();
    }

    private static String mutate(String line, Random random, int edits) {
        StringBuilder sb = new StringBuilder(line);
        for (int i = 0; i < edits; i++) {
            int at = random.nextInt(sb.length());
            switch (random.nextInt(3)) {
                case 0 -> sb.setCharAt(at, (char) ('a' + random.nextInt(26)));
                case 1 -> sb.insert(at, (char) ('a' + random.nextInt(26)));
                default -> sb.deleteCharAt(at);
            }
        }
        return sb.toString();
    }

    private static int levenshtein(String a, String b) {
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            row[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int diagonal = row[0];
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int value = Math.min(diagonal + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1),
                        Math.min(row[j], row[j - 1]) + 1);
                diagonal = row[j];
                row[j] = value;
            }
        }
        return row[b.length()];
    }

    private static List<Integer> bruteForceTop3(List<String> corpus, String query) {
        List<Integer> scores = new ArrayList<>();
        for (String line : corpus) {
            int max = Math.max(line.length(), query.length());
            int score = line.equals(query) ? 100 : (max - levenshtein(line, query)) * 100 / max;
            if (score >= 75) {
                scores.add(score);
            }
        }
        scores.sort((x, y) -> y - x);
        return scores.subList(0, Math.min(3, scores.size()));
    }

    @Test
    void tiersContextAndInlineDiff() {
        TranslationFuzzyIndex index = new TranslationFuzzyIndex();
        index.add("Die Königin sah in den Spiegel.", "The queen looked into the mirror.", "kapitel1:koenigin");
        var inContext = index.suggest("Die Königin sah in den Spiegel.", "kapitel1:koenigin", 3).getFirst();
        assertEquals(101, inContext.score());
        assertEquals(TranslationFuzzyIndex.Tier.IN_CONTEXT, inContext.tier());
        var exact = index.suggest("Die Königin sah in den Spiegel.", "kapitel2", 3).getFirst();
        assertEquals(100, exact.score());
        assertEquals(TranslationFuzzyIndex.Tier.EXACT, exact.tier());
        var fuzzy = index.suggest("Die Königin sah in den Spiegel!", "kapitel1:koenigin", 3).getFirst();
        assertEquals(TranslationFuzzyIndex.Tier.FUZZY, fuzzy.tier());
        assertEquals(96, fuzzy.score());
        assertEquals("Die Königin sah in den Spiegel[-.-]{+!+}", fuzzy.diff());
        assertTrue(index.suggest("Der Jäger ging in den Wald.", null, 3).isEmpty(), "unter 75 % = No-Match");
        assertEquals(TranslationFuzzyIndex.Tier.NO_MATCH, TranslationFuzzyIndex.Tier.of(74));
        assertEquals(TranslationFuzzyIndex.Tier.FUZZY, TranslationFuzzyIndex.Tier.of(75));
        assertEquals(TranslationFuzzyIndex.Tier.FUZZY, TranslationFuzzyIndex.Tier.of(99));

        String longLine = "a".repeat(10) + "bcdefghij".repeat(30);
        index.add(longLine, "x", null);
        assertEquals(99, index.suggest(longLine + "k", null, 3).getFirst().score(), "99,6 % wird nie 100 %");
    }

    @Test
    void matchesBruteForceIncludingShortAndRepetitiveLines() {
        Random random = new Random(5);
        List<String> corpus = new ArrayList<>(List.of("Ja.", "Nein.", "Ha ha ha ha ha!", "Ha ha ha ha!",
                "............", "Oh!", "Oh?", "nein nein nein nein nein"));
        for (int i = 0; i < 2000; i++) {
            corpus.add(sentence(random));
        }
        TranslationFuzzyIndex index = new TranslationFuzzyIndex();
        corpus.forEach(line -> index.add(line, "t", null));
        List<String> queries = new ArrayList<>(List.of("Ja!", "Nein!", "Ha ha ha ha!!", "...........", "Oh.",
                "nein nein nein nein"));
        for (int i = 0; i < 300; i++) {
            queries.add(mutate(corpus.get(random.nextInt(corpus.size())), random, random.nextInt(9)));
        }
        for (String query : queries) {
            List<Integer> actual = index.suggest(query, null, 3).stream()
                    .map(TranslationFuzzyIndex.Suggestion::score).toList();
            assertEquals(bruteForceTop3(corpus, query), actual, query);
        }
    }

    @Test
    void top3Below2msOnTwentyThousandLines() {
        Random random = new Random(11);
        // Dialogähnlicher Wortschatz: 3000 Wörter mit Zipf-Verteilung (wenige sehr häufig, viele selten)
        String[] syllables = ("an be de ein er ge he in ka la le mi na ne ra re sch se te un ver wa zu st ch ei au or "
                + "al um ol ti ru fa do").split(" ");
        String[] words = new String[3000];
        for (int i = 0; i < words.length; i++) {
            StringBuilder word = new StringBuilder();
            for (int k = 1 + random.nextInt(3); k > 0; k--) {
                word.append(syllables[random.nextInt(syllables.length)]);
            }
            words[i] = word.toString();
        }
        List<String> corpus = new ArrayList<>(20_000);
        TranslationFuzzyIndex index = new TranslationFuzzyIndex();
        for (int i = 0; i < 20_000; i++) {
            StringBuilder line = new StringBuilder();
            for (int k = 4 + random.nextInt(11); k > 0; k--) {
                line.append(words[(int) Math.pow(words.length, random.nextDouble()) - 1]).append(' ');
            }
            corpus.add(line.toString().trim() + ".");
            index.add(corpus.get(i), "t" + i, "label" + (i / 50));
        }
        assertEquals(20_000, index.size());
        List<String> queries = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            queries.add(mutate(corpus.get(random.nextInt(corpus.size())), random, 1 + random.nextInt(4)));
        }
        long[] nanos = new long[queries.size()];
        Arrays.fill(nanos, Long.MAX_VALUE);
        int withHit = 0;
        for (int round = 0; round < 4; round++) {
            withHit = 0;
            for (int i = 0; i < queries.size(); i++) {
                long start = System.nanoTime();
                var result = index.suggest(queries.get(i), null, 3);
                nanos[i] = Math.min(nanos[i], System.nanoTime() - start);
                withHit += result.isEmpty() ? 0 : 1;
            }
        }
        assertTrue(withHit > 900, "Treffer: " + withHit);
        long[] sorted = nanos.clone();
        Arrays.sort(sorted);
        System.out.printf("TranslationFuzzyIndex 20k: p50=%.3f ms p99=%.3f ms max=%.3f ms%n",
                sorted[500] / 1e6, sorted[990] / 1e6, sorted[999] / 1e6);
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
            assertTrue(sorted[999] < 2_000_000L, "max " + sorted[999] + " ns");
            System.out.println("TranslationFuzzyIndex: harte 2-ms-Grenze geprüft (Last " + load + ")");
        }
    }
}
