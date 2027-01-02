package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * LQA-Prüfung übersetzter Zeilen gegen ein {@link TbxGlossary} ({@code #2640}).
 *
 * <p><b>Verbotenes Synonym:</b> Eine als veraltet/verboten markierte Benennung kommt in irgendeiner Flexionsform
 * vor. <b>Falsch gebeugt:</b> Ein Wort besteht aus dem Stamm einer erlaubten Benennung und einer
 * Flexionsendung, gehört aber nicht zu deren Paradigma (z. B. „des Schwertens“, „die Baume“ bei Plural
 * „Bäume“). Zusammensetzungen und fremde Wörter mit gleichem Anfang werden nicht gemeldet; im Deutschen zählen
 * Substantive nur großgeschrieben. Nicht erkannt werden Fehler, die selbst eine gültige Form desselben Wortes
 * sind (z. B. falscher Kasus bei korrekter Form).</p>
 */
public final class GlossaryVerifier {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{M}\\p{N}]+(?:['’\\-][\\p{L}\\p{M}\\p{N}]+)*'?");

    private static final Set<String> SINGULAR_FEMININE =
            Set.of("die", "diese", "jene", "meine", "deine", "seine", "ihre", "unsere", "keine");
    private static final Set<String> PLURAL_DETERMINERS = Set.of("die", "diese", "jene", "meine", "deine", "seine",
            "ihre", "unsere", "keine", "alle", "viele", "beide", "zwei", "drei");
    private static final Set<String> DATIVE_SIGNALS = Set.of("dem", "im", "am", "zum", "vom", "beim", "einem", "mit",
            "in", "zu", "aus", "von", "bei", "nach", "vor", "an", "auf", "unter", "über", "hinter", "neben",
            "zwischen");

    /** Art eines Befunds. */
    public enum Kind {
        /** Verbotene Benennung. */
        FORBIDDEN_SYNONYM,
        /** Falsch gebeugte Fachbenennung. */
        WRONG_INFLECTION,
        /** Abweichende Umschrift eines Namens, z. B. {@code Kagajaki} ({@code #2741}). */
        SPELLING_VARIANT
    }

    /**
     * Ein Befund.
     *
     * @param kind       Art
     * @param found      gefundene Textstelle
     * @param start      Position im Text
     * @param entryId    Kennung des Begriffseintrags
     * @param suggestion zu verwendende Benennung
     */
    public record Finding(Kind kind, String found, int start, String entryId, String suggestion) {
    }

    private record Prepared(String entryId, TbxGlossary.Term term, String suggestion, List<String> words,
            Set<String> valid) {
    }

    private final List<Prepared> terms = new ArrayList<>();
    private final GlossaryStemmer stemmer;

    /**
     * Bereitet die Prüfung für eine Zielsprache vor.
     *
     * @param glossary Glossar
     * @param language Zielsprache, {@code de*} oder {@code en*}
     */
    public GlossaryVerifier(TbxGlossary glossary, String language) {
        Objects.requireNonNull(glossary, "glossary");
        stemmer = GlossaryStemmer.forLanguage(language);
        String prefix = language.substring(0, 2);
        for (TbxGlossary.Entry entry : glossary.entries()) {
            for (TbxGlossary.LangSet set : entry.languages()) {
                if (!set.language().regionMatches(true, 0, prefix, 0, 2)) {
                    continue;
                }
                String suggestion = set.terms().stream().filter(t -> !t.forbidden())
                        .map(TbxGlossary.Term::text).findFirst().orElse("");
                for (TbxGlossary.Term term : set.terms()) {
                    List<String> words = List.of(term.text().strip().split("\\s+"));
                    String head = words.get(words.size() - 1);
                    String plural = lastWord(term.plural());
                    terms.add(new Prepared(entry.id(), term, suggestion, words,
                            stemmer.validForms(head, plural, term.gender())));
                }
            }
        }
    }

    private static String lastWord(String text) {
        return text == null ? null : text.strip().substring(text.strip().lastIndexOf(' ') + 1);
    }

    private record Token(String text, String lower, int start, int end) {
    }

    /**
     * Prüft eine Zeile.
     *
     * @param text übersetzter Text
     * @return Befunde in Textreihenfolge
     */
    public List<Finding> verify(String text) {
        List<Token> tokens = new ArrayList<>();
        Matcher matcher = WORD.matcher(text);
        while (matcher.find()) {
            String word = matcher.group().replace('’', '\'');
            tokens.add(new Token(word, word.toLowerCase(Locale.ROOT), matcher.start(), matcher.end()));
        }
        List<Finding> findings = new ArrayList<>();
        Set<Integer> accepted = new HashSet<>();
        for (int i = 0; i < tokens.size(); i++) {
            // Erst alle erlaubten Formen: Ein korrektes Wort darf nie als Fehlform eines anderen gelten.
            for (Prepared p : terms) {
                if (!p.term().forbidden() && match(p, tokens, i) == Boolean.TRUE && agrees(p, text, tokens, i)) {
                    for (int k = 0; k < p.words().size(); k++) {
                        accepted.add(i + k);
                    }
                }
            }
        }
        for (int i = 0; i < tokens.size(); i++) {
            if (accepted.contains(i)) {
                continue;
            }
            for (Prepared p : terms) {
                Boolean result = match(p, tokens, i);
                // Verbotene Benennungen nur in echten Formen melden, sonst träfe „Forst“ auch „Förster“.
                if (result == null || (p.term().forbidden() ? !result : result && agrees(p, text, tokens, i))) {
                    continue;
                }
                Token first = tokens.get(i);
                String found = text.substring(first.start(), tokens.get(i + p.words().size() - 1).end());
                findings.add(new Finding(p.term().forbidden() ? Kind.FORBIDDEN_SYNONYM : Kind.WRONG_INFLECTION,
                        found, first.start(), p.entryId(),
                        p.term().forbidden() ? p.suggestion() : p.term().text()));
                break;
            }
        }
        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            if (accepted.contains(i) || findings.stream().anyMatch(f -> f.start() == token.start())) {
                continue;
            }
            for (Prepared p : terms) {
                String term = p.term().text();
                // Nur Eigennamen: ein Wort, großgeschrieben, lang genug.
                if (!p.term().forbidden() && p.words().size() == 1 && term.length() >= 5
                        && Character.isUpperCase(term.charAt(0)) && Character.isUpperCase(token.text().charAt(0))
                        && !term.equalsIgnoreCase(token.text()) && soundKey(term).equals(soundKey(token.text()))) {
                    findings.add(new Finding(Kind.SPELLING_VARIANT, token.text(), token.start(), p.entryId(), term));
                    break;
                }
            }
        }
        findings.sort(java.util.Comparator.comparingInt(Finding::start));
        return findings;
    }

    /** Vereinheitlicht gängige Umschriften: j/y, c/k, w/v, ph/f, Doppelbuchstaben. */
    private static String soundKey(String word) {
        return word.toLowerCase(Locale.ROOT).replace("ph", "f").replace('j', 'y').replace('c', 'k')
                .replace('w', 'v').replaceAll("(.)\\1+", "$1");
    }

    /**
     * Kontextprüfung für an sich gültige deutsche Formen: Nach „die“, „alle“, „zwei“ … steht bei Maskulina und
     * Neutra nur die Pluralform; das Dativ-e („dem Walde“) braucht ein Dativ-Signal davor.
     */
    private boolean agrees(Prepared p, String text, List<Token> tokens, int at) {
        if (stemmer != GlossaryStemmer.GERMAN || p.term().plural() == null) {
            return true;
        }
        String head = tokens.get(at + p.words().size() - 1).lower();
        String singular = p.words().get(p.words().size() - 1).toLowerCase(Locale.ROOT);
        String plural = lastWord(p.term().plural()).toLowerCase(Locale.ROOT);
        boolean feminine = "feminine".equals(p.term().gender());
        if (at > 0 && PLURAL_DETERMINERS.contains(tokens.get(at - 1).lower())
                && !afterComma(text, tokens, at - 1)) {
            boolean singularAllowed = feminine && SINGULAR_FEMININE.contains(tokens.get(at - 1).lower());
            if (!head.equals(plural) && !(singularAllowed && head.equals(singular))) {
                return false;
            }
        }
        if (!feminine && head.equals(singular + "e") && !head.equals(plural)) {
            int before = at + p.words().size() - 2;
            return before >= 0 && (DATIVE_SIGNALS.contains(tokens.get(before).lower())
                    || tokens.get(before).lower().endsWith("em"));
        }
        return true;
    }

    /** Nach einem Komma ist „die“ meist Relativpronomen; dann gilt die Kongruenzregel nicht. */
    private static boolean afterComma(String text, List<Token> tokens, int at) {
        return at > 0 && text.substring(tokens.get(at - 1).end(), tokens.get(at).start()).contains(",");
    }

    /** TRUE: korrekte Form; FALSE: gleicher Stamm, unzulässige Form; null: kein Bezug zur Benennung. */
    private Boolean match(Prepared p, List<Token> tokens, int at) {
        int count = p.words().size();
        if (at + count > tokens.size()) {
            return null;
        }
        boolean correct = true;
        for (int k = 0; k < count - 1; k++) {
            Boolean attribute = stemmer.attributeForm(tokens.get(at + k).lower(), p.words().get(k));
            if (attribute == null) {
                return null;
            }
            correct &= attribute;
        }
        Token head = tokens.get(at + count - 1);
        String lemma = p.words().get(count - 1);
        if (stemmer == GlossaryStemmer.GERMAN && Character.isUpperCase(lemma.charAt(0))
                && !Character.isUpperCase(head.text().charAt(0))) {
            return null;
        }
        if (p.valid().contains(head.lower())) {
            return correct;
        }
        return stemmer.isInflectionOf(head.lower(), lemma, lastWord(p.term().plural())) ? Boolean.FALSE : null;
    }
}
