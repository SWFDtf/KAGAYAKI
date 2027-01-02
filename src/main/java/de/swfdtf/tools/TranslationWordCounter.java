package de.swfdtf.tools;

import java.text.BreakIterator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Wortzählung nach Abrechnungskategorien ({@code #2696}). Markup zählt nicht; in Japanisch und Chinesisch zählt
 * jedes Schriftzeichen als ein Wort.
 */
public final class TranslationWordCounter {

    /** Kategorie nach bester TM-Übereinstimmung. */
    public enum Category {
        /** 100 % und besser. */
        EXACT,
        /** 95 bis 99 %. */
        HIGH,
        /** 75 bis 94 %. */
        FUZZY,
        /** Unter 75 %. */
        NEW
    }

    private TranslationWordCounter() {
    }

    /**
     * Zählt Wörter je Trefferklasse.
     *
     * @param sources neue Quelltexte
     * @param memory Translation-Memory
     * @param sourceLanguage Quellsprache
     * @return Netto-Wörter je Kategorie
     */
    public static Map<Category, Integer> count(List<String> sources, TranslationFuzzyIndex memory,
                                               Locale sourceLanguage) {
        Map<Category, Integer> words = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            words.put(category, 0);
        }
        for (String source : sources) {
            int score = memory.suggest(source, null, 1).stream().mapToInt(TranslationFuzzyIndex.Suggestion::score)
                    .max().orElse(0);
            Category category = score >= 100 ? Category.EXACT : score >= 95 ? Category.HIGH
                    : score >= 75 ? Category.FUZZY : Category.NEW;
            words.merge(category, words(source, sourceLanguage), Integer::sum);
        }
        return words;
    }

    /**
     * Zählt die Wörter eines Textes.
     *
     * @param text Text
     * @param language Sprache des Textes
     * @return Wortzahl ohne Markup
     */
    public static int words(String text, Locale language) {
        String plain = text.replaceAll("\\{[^{}]*}|\\[[^\\[\\]]*]", " ");
        if ("ja".equals(language.getLanguage()) || "zh".equals(language.getLanguage())) {
            return (int) plain.codePoints().filter(Character::isLetterOrDigit).count();
        }
        BreakIterator iterator = BreakIterator.getWordInstance(language);
        iterator.setText(plain);
        int count = 0;
        int start = iterator.first();
        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            if (plain.substring(start, end).codePoints().anyMatch(Character::isLetterOrDigit)) {
                count++;
            }
        }
        return count;
    }
}
