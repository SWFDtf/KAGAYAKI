package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Teilstring-Suche über alle TM-Einträge mit Trigramm-Index ({@code #2683}). */
public final class TmConcordanceIndex {

    /** Leerer Bestand. */
    public TmConcordanceIndex() {
    }

    /**
     * Ein TM-Eintrag.
     *
     * @param source Quelltext
     * @param translation Übersetzung
     */
    public record Entry(String source, String translation) {
    }

    private final List<Entry> entries = new ArrayList<>();
    private final List<String> folded = new ArrayList<>();
    private final Map<String, BitSet> trigrams = new HashMap<>();

    /**
     * Nimmt ein Übersetzungspaar auf.
     *
     * @param source Quelltext
     * @param translation Übersetzung
     */
    public void add(String source, String translation) {
        int id = entries.size();
        entries.add(new Entry(source, translation));
        String text = fold(source) + '\n' + fold(translation);
        folded.add(text);
        for (int i = 0; i + 3 <= text.length(); i++) {
            trigrams.computeIfAbsent(text.substring(i, i + 3), k -> new BitSet()).set(id);
        }
    }

    /**
     * Findet Paare, die den Suchtext enthalten.
     *
     * @param query Suchtext, Groß-/Kleinschreibung egal
     * @return alle Einträge, deren Quelle oder Übersetzung den Text enthält
     */
    public List<Entry> search(String query) {
        String needle = fold(query);
        BitSet candidates = new BitSet();
        candidates.set(0, entries.size());
        for (int i = 0; i + 3 <= needle.length(); i++) {
            BitSet hit = trigrams.get(needle.substring(i, i + 3));
            if (hit == null) {
                return List.of();
            }
            candidates.and(hit);
        }
        List<Entry> out = new ArrayList<>();
        for (int id = candidates.nextSetBit(0); id >= 0; id = candidates.nextSetBit(id + 1)) {
            if (folded.get(id).contains(needle)) {
                out.add(entries.get(id));
            }
        }
        return out;
    }

    private static String fold(String text) {
        return text.toLowerCase(Locale.ROOT);
    }
}
