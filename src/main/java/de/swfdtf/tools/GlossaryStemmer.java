package de.swfdtf.tools;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Sprachspezifische, lemmagestützte Stammformerkennung für den {@link GlossaryVerifier} ({@code #2640}).
 *
 * <p>Statt Wörter blind auf einen Stamm zu kürzen (was „Messe“ und „Messer“ zusammenwirft), werden zu jeder
 * bekannten Benennung die erlaubten Flexionsformen und die plausiblen, aber falschen Formen gebildet. Deutsch
 * kennt Genus-Paradigmen (Genitiv, Dativ Plural, n-Deklination, Umlautplural), Englisch Plural und Genitiv.</p>
 */
public enum GlossaryStemmer {
    /** Deutsch. */
    GERMAN,
    /** Englisch. */
    ENGLISH;

    private static final List<String> GERMAN_ENDINGS =
            List.of("", "e", "en", "n", "er", "ern", "es", "s", "se", "sen", "ses", "ens", "ns", "nen", "ers", "ens");
    /** Endungen, die fälschlich an eine Pluralform gehängt werden („Armee“ zu „Arme“ zählt nicht). */
    private static final List<String> PLURAL_ENDINGS = List.of("", "n", "en", "s", "es", "ns");
    private static final List<String> MASCULINE_ER_PLURAL =
            List.of("mann", "wald", "geist", "wurm", "rand", "irrtum", "reichtum");
    private static final List<String> ADJECTIVE_ENDINGS = List.of("e", "er", "es", "en", "em");

    /**
     * Wählt den Stemmer zu einem Sprachcode.
     *
     * @param language Sprachcode wie {@code de-DE} oder {@code en}
     * @return Stemmer
     * @throws IllegalArgumentException für andere Sprachen
     */
    public static GlossaryStemmer forLanguage(String language) {
        String code = language.toLowerCase(Locale.ROOT);
        if (code.startsWith("de")) {
            return GERMAN;
        }
        if (code.startsWith("en")) {
            return ENGLISH;
        }
        throw new IllegalArgumentException("Kein Stemmer für Sprache " + language);
    }

    /**
     * Liefert die korrekt gebeugten Formen eines Substantivs (kleingeschrieben).
     *
     * @param lemma  Grundform
     * @param plural Pluralform oder {@code null} (dann werden alle regelmäßigen Plurale akzeptiert)
     * @param gender Genus oder {@code null}
     * @return erlaubte Formen
     */
    public Set<String> validForms(String lemma, String plural, String gender) {
        String base = lemma.toLowerCase(Locale.ROOT);
        String many = plural == null ? null : plural.toLowerCase(Locale.ROOT);
        Set<String> out = new HashSet<>();
        out.add(base);
        if (this == ENGLISH) {
            String pluralForm = many != null ? many : englishPlural(base);
            out.add(pluralForm);
            out.add(base + "'s");
            out.add(pluralForm.endsWith("s") ? pluralForm + "'" : pluralForm + "'s");
            return out;
        }
        if (!"feminine".equals(gender)) {
            boolean sibilant = base.endsWith("s") || base.endsWith("ß") || base.endsWith("x") || base.endsWith("z");
            out.add(base + "es");
            out.add(base + "e");
            if (!sibilant) {
                out.add(base + "s");
            }
        }
        if (many != null) {
            addPlural(out, many);
            // schwache/gemischte Deklination: „des Helden“, „dem Jungen“, „des Namens“, „des Herzens“
            if (!"feminine".equals(gender) && (many.equals(base + "n") || many.equals(base + "en"))) {
                out.add(many);
                out.add(many + "s");
            }
        } else {
            for (String ending : List.of("e", "en", "n", "er", "s", "nen", "se")) {
                addPlural(out, base + ending);
            }
            addPlural(out, umlaut(base));
            addPlural(out, umlaut(base) + "e");
            if ("neuter".equals(gender) || MASCULINE_ER_PLURAL.stream().anyMatch(base::endsWith)) {
                // Umlaut + „er“ nur für Neutra und bekannte Maskulina, sonst wäre „Förster“ Plural von „Forst“
                addPlural(out, umlaut(base) + "er");
            }
        }
        return out;
    }

    private static void addPlural(Set<String> out, String plural) {
        out.add(plural);
        if (!plural.endsWith("n") && !plural.endsWith("s")) {
            out.add(plural + "n");
        }
    }

    /**
     * Prüft, ob ein Wort wie eine Flexionsform des Lemmas aussieht – ob korrekt oder nicht.
     *
     * @param token  Wort (kleingeschrieben)
     * @param lemma  Grundform
     * @param plural Pluralform oder {@code null}
     * @return {@code true}, wenn Stamm plus Flexionsendung vorliegt
     */
    public boolean isInflectionOf(String token, String lemma, String plural) {
        String base = lemma.toLowerCase(Locale.ROOT);
        String many = plural == null ? null : plural.toLowerCase(Locale.ROOT);
        if (this == ENGLISH) {
            String stripped = token.endsWith("'") ? token.substring(0, token.length() - 1) : token;
            stripped = stripped.endsWith("'s") ? stripped.substring(0, stripped.length() - 2) : stripped;
            return stripped.equals(base) || stripped.equals(base + "s") || stripped.equals(base + "es")
                    || stripped.equals(englishPlural(base))
                    || many != null && (stripped.equals(many) || stripped.equals(many + "s")
                    || stripped.equals(many + "es"));
        }
        return suffixed(token, base, GERMAN_ENDINGS) || suffixed(token, umlaut(base), GERMAN_ENDINGS)
                || many != null && suffixed(token, many, PLURAL_ENDINGS);
    }

    private static boolean suffixed(String token, String stem, List<String> endings) {
        return token.startsWith(stem) && endings.contains(token.substring(stem.length()));
    }

    /**
     * Prüft ein Attribut (Adjektiv) einer Mehrwortbenennung.
     *
     * @param token Wort (kleingeschrieben)
     * @param lemma Adjektiv der Benennung
     * @return {@code TRUE} korrekt gebeugt, {@code FALSE} gleicher Stamm mit unzulässiger Endung, {@code null}
     *         anderes Wort
     */
    public Boolean attributeForm(String token, String lemma) {
        String base = lemma.toLowerCase(Locale.ROOT);
        if (this == ENGLISH) {
            return token.equals(base) ? Boolean.TRUE : null;
        }
        String stem = base;
        for (String ending : ADJECTIVE_ENDINGS) {
            if (base.endsWith(ending) && base.length() - ending.length() >= 3) {
                stem = base.substring(0, base.length() - ending.length());
                break;
            }
        }
        if (!token.startsWith(stem)) {
            return null;
        }
        String ending = token.substring(stem.length());
        if (ADJECTIVE_ENDINGS.contains(ending)) {
            return Boolean.TRUE;
        }
        return GERMAN_ENDINGS.contains(ending) ? Boolean.FALSE : null;
    }

    private static String englishPlural(String word) {
        if (word.endsWith("s") || word.endsWith("x") || word.endsWith("z") || word.endsWith("ch")
                || word.endsWith("sh")) {
            return word + "es";
        }
        if (word.length() > 1 && word.endsWith("y") && "aeiou".indexOf(word.charAt(word.length() - 2)) < 0) {
            return word.substring(0, word.length() - 1) + "ies";
        }
        return word + "s";
    }

    /** Lautet den letzten umlautfähigen Vokal um ({@code wald → wäld}, {@code baum → bäum}). */
    private static String umlaut(String word) {
        for (int i = word.length() - 1; i >= 0; i--) {
            char c = word.charAt(i);
            if (c == 'u' && i > 0 && word.charAt(i - 1) == 'a') {
                return word.substring(0, i - 1) + 'ä' + word.substring(i);
            }
            int at = "aou".indexOf(c);
            if (at >= 0) {
                return word.substring(0, i) + "äöü".charAt(at) + word.substring(i + 1);
            }
        }
        return word;
    }
}
