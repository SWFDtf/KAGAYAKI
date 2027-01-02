package de.swfdtf.tools;

import java.text.Collator;
import java.util.List;
import java.util.Locale;

/** Sortierung alphabetischer Listen nach den Regeln der Sprache statt nach Codepoints ({@code #2796}). */
public final class LocaleCollation {

    private LocaleCollation() {
    }

    /**
     * Sortiert mit dem {@link Collator} der Sprache.
     *
     * @param values Werte
     * @param locale Sprache
     * @return neue sortierte Liste
     */
    public static List<String> sort(List<String> values, Locale locale) {
        Collator collator = Collator.getInstance(locale);
        collator.setDecomposition(Collator.CANONICAL_DECOMPOSITION);
        return values.stream().sorted(collator::compare).toList();
    }
}
