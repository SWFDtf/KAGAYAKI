package de.swfdtf.state;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Trainiert ein projektspezifisches Zstd-Wörterbuch für kleine Save-Deltas ({@code #2231}).
 *
 * <p>Vorgehen (vereinfachter COVER-Algorithmus): Für jedes {@code d}-Gramm ({@value #DMER} Byte) wird gezählt,
 * in wie vielen Proben es vorkommt. Die Probendaten werden in Epochen geteilt; je Epoche wird das {@code k}-Byte-
 * Segment mit der höchsten Summe noch nicht abgedeckter {@code d}-Gramm-Häufigkeiten gewählt, danach werden
 * dessen {@code d}-Gramme auf 0 gesetzt. Explizit übergebene Tokens (Projekt-Keys, Labelnamen, Enum-Tokens)
 * stehen am Wörterbuch-Anfang, die wertvollsten Segmente am Ende (kleinste Offsets beim Komprimieren).</p>
 *
 * <p>Ergebnis ist ein Raw-Content-Wörterbuch für {@link ZstdBlockCodec#compress(byte[], byte[])}; es ist auch
 * mit {@code zstd -D} verwendbar. Instanzen sind nicht thread-sicher.</p>
 */
public final class ZstdDictionaryTrainer {

    /** Standardgröße des Wörterbuchs in Byte. */
    public static final int DEFAULT_DICTIONARY_SIZE = 16 * 1024;

    private static final int DMER = 8;
    private static final int SEGMENT = 48;

    private final int dictionarySize;
    private final Set<String> tokens = new LinkedHashSet<>();
    private final List<byte[]> samples = new ArrayList<>();

    /**
     * Erzeugt einen Trainer mit {@link #DEFAULT_DICTIONARY_SIZE}.
     */
    public ZstdDictionaryTrainer() {
        this(DEFAULT_DICTIONARY_SIZE);
    }

    /**
     * Erzeugt einen Trainer mit vorgegebener Zielgröße.
     *
     * @param dictionarySize maximale Wörterbuchgröße in Byte (mindestens 256)
     */
    public ZstdDictionaryTrainer(int dictionarySize) {
        if (dictionarySize < 256) {
            throw new IllegalArgumentException("Wörterbuch muss mindestens 256 Byte groß sein: " + dictionarySize);
        }
        this.dictionarySize = dictionarySize;
    }

    /**
     * Fügt Projekt-Tokens hinzu (Keys, Labelnamen, Enum-Tokens).
     *
     * @param projectTokens Tokens
     * @return dieser Trainer
     */
    public ZstdDictionaryTrainer addTokens(Collection<String> projectTokens) {
        for (String token : projectTokens) {
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
        return this;
    }

    /**
     * Fügt eine Trainingsprobe hinzu (z. B. ein reales Save-Delta).
     *
     * @param sample Probe (wird kopiert)
     * @return dieser Trainer
     */
    public ZstdDictionaryTrainer addSample(byte[] sample) {
        samples.add(sample.clone());
        return this;
    }

    /**
     * Trainiert das Wörterbuch.
     *
     * @return Raw-Content-Wörterbuch (höchstens die Zielgröße)
     */
    public byte[] train() {
        byte[] tokenBytes = String.join("\n", tokens).getBytes(StandardCharsets.UTF_8);
        int tokenBudget = Math.min(tokenBytes.length, dictionarySize / 2);
        List<Segment> segments = selectSegments(dictionarySize - tokenBudget);
        segments.sort(Comparator.comparingLong(Segment::score));
        byte[] dict = new byte[dictionarySize];
        int p = 0;
        System.arraycopy(tokenBytes, tokenBytes.length - tokenBudget, dict, 0, tokenBudget);
        p += tokenBudget;
        for (Segment s : segments) {
            int len = Math.min(s.length(), dictionarySize - p);
            System.arraycopy(s.data(), s.start(), dict, p, len);
            p += len;
        }
        return Arrays.copyOf(dict, p);
    }

    private List<Segment> selectSegments(int budget) {
        Map<Long, Integer> frequency = new HashMap<>();
        for (byte[] sample : samples) {
            Set<Long> seen = new HashSet<>();
            for (int i = 0; i + DMER <= sample.length; i++) {
                seen.add(dmer(sample, i));
            }
            for (Long key : seen) {
                frequency.merge(key, 1, Integer::sum);
            }
        }
        List<Segment> result = new ArrayList<>();
        int segmentCount = Math.max(1, budget / SEGMENT);
        long total = 0;
        for (byte[] sample : samples) {
            total += Math.max(0, sample.length - SEGMENT + 1);
        }
        if (total == 0) {
            return result;
        }
        long epochSize = Math.max(1, total / segmentCount);
        int used = 0;
        int sampleIndex = 0;
        int offset = 0;
        for (int epoch = 0; epoch < segmentCount && used + SEGMENT <= budget; epoch++) {
            long remaining = epochSize;
            Segment best = null;
            while (remaining > 0 && sampleIndex < samples.size()) {
                byte[] sample = samples.get(sampleIndex);
                int windows = Math.max(0, sample.length - SEGMENT + 1);
                if (offset >= windows) {
                    sampleIndex++;
                    offset = 0;
                    continue;
                }
                int stop = (int) Math.min(windows, offset + remaining);
                for (int w = offset; w < stop; w++) {
                    long score = score(sample, w, frequency);
                    if (score > 0 && (best == null || score > best.score())) {
                        best = new Segment(sample, w, SEGMENT, score);
                    }
                }
                remaining -= stop - offset;
                offset = stop;
            }
            if (best == null) {
                if (sampleIndex >= samples.size()) {
                    break;
                }
                continue;
            }
            for (int i = best.start(); i + DMER <= best.start() + SEGMENT; i++) {
                frequency.put(dmer(best.data(), i), 0);
            }
            result.add(best);
            used += SEGMENT;
        }
        return result;
    }

    private static long score(byte[] sample, int start, Map<Long, Integer> frequency) {
        long score = 0;
        Set<Long> seen = new HashSet<>();
        for (int i = start; i + DMER <= start + SEGMENT; i++) {
            long key = dmer(sample, i);
            if (seen.add(key)) {
                int f = frequency.getOrDefault(key, 0);
                if (f > 1) {
                    score += f;
                }
            }
        }
        return score;
    }

    private static long dmer(byte[] data, int p) {
        long v = 0;
        for (int i = 0; i < DMER; i++) {
            v = (v << 8) | (data[p + i] & 0xFF);
        }
        return v;
    }

    private record Segment(byte[] data, int start, int length, long score) {
    }
}
