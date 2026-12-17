package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Offline-Lektorat für deutsche Skripttexte ({@code #6038}): häufige Fehlschreibungen, typische Grammatikfehler,
 * Zeichensetzung und Wortwiederholungen, jeweils mit annehmbarem Korrekturvorschlag.
 *
 * <p>Regelbasiert, ohne Wörterbuch und ohne Sprachmodell: beliebige Tippfehler außerhalb der Regelliste werden
 * nicht erkannt. Textmarken ({@code {…}}, {@code […]}) werden übersprungen.</p>
 */
public final class ScriptProofreader {

    private static final Map<String, String> MISSPELLINGS = pairs(
            "standart standard seperat separat vorraus voraus nähmlich nämlich rythmus rhythmus addresse adresse "
            + "entgültig endgültig maschiene maschine allmählig allmählich garnicht gar_nicht wärend während "
            + "vieleicht vielleicht villeicht vielleicht intressant interessant eigendlich eigentlich "
            + "terasse terrasse gallerie galerie agressiv aggressiv symphatisch sympathisch tolleranz toleranz "
            + "warscheinlich wahrscheinlich wahrscheinlig wahrscheinlich wiederspiegeln widerspiegeln "
            + "wiedersprechen widersprechen wiederstand widerstand orginal original projeckt projekt "
            + "ziehmlich ziemlich nämlig nämlich zumindestens zumindest aufjedenfall auf_jeden_fall "
            + "ausserdem außerdem gruss gruß strasse straße weiss weiß heisst heißt draussen draußen "
            + "entäuscht enttäuscht endlos endlos parralel parallel paralel parallel vorallem vor_allem "
            + "tatsächlig tatsächlich plötzlig plötzlich schliesslich schließlich geheimniss geheimnis "
            + "ergebniss ergebnis zeugniss zeugnis kenntniss kenntnis atmosfäre atmosphäre "
            + "spiegle spiegele irgentwann irgendwann irgentwie irgendwie mittlerweilen mittlerweile "
            + "wiederlich widerlich brilliant brillant intresse interesse lizens lizenz packet paket");

    private static final List<String> INFLECTIONS = List.of("e", "en", "er", "es", "em", "n", "s");

    private record Rule(ProofreadFinding.Category category, Pattern pattern, Function<MatchResult, String> fix,
                        String message) {
    }

    private static final int FLAGS = Pattern.UNICODE_CHARACTER_CLASS;

    private static final List<Rule> RULES = List.of(
            grammar("\\b([Ss])eid(?=\\s+(?:gestern|heute|damals|langem|einem|einer|zwei|drei|vielen|Tagen|Wochen|"
                    + "Monaten|Jahren)\\b)", m -> m.group(1) + "eit", "Zeitangabe verlangt „seit“"),
            grammar("\\b([Ss])eit(?=\\s+ihr\\s+(?:da|bereit|hier|sicher|wirklich|gekommen)\\b)",
                    m -> m.group(1) + "eid", "Verbform von „sein“ ist „seid“"),
            grammar("(?<=\\b(?:hoffe|glaube|denke|weiß|weißt|sagte|sagt|meine|finde|fürchte),?\\s)das"
                    + "(?=\\s+(?:du|er|sie|es|ich|wir|ihr)\\b)", m -> "dass", "Konjunktion „dass“"),
            grammar("\\bals wie\\b", m -> "als", "Doppelte Vergleichspartikel"),
            grammar("\\b(größer|kleiner|besser|schneller|älter|mehr|schöner|stärker|weniger|lieber)\\s+wie\\b",
                    m -> m.group(1) + " als", "Komparativ verlangt „als“"),
            grammar("\\b([Ww]ir)\\s+(?:ist|bin|bist)\\b", m -> m.group(1) + " sind", "Subjekt und Verb"),
            grammar("\\b([Ii]ch)\\s+(?:bist|ist|sind)\\b", m -> m.group(1) + " bin", "Subjekt und Verb"),
            grammar("\\b([Dd]u)\\s+(?:bin|ist|sind)\\b", m -> m.group(1) + " bist", "Subjekt und Verb"),
            grammar("\\b([Ee]r)\\s+(?:bin|bist)\\b", m -> m.group(1) + " ist", "Subjekt und Verb"),
            grammar("(?<!\\b(?:und|oder|aber|so|als|außer|ohne|statt|auch|nur|erst|gerade|vor allem))"
                    + "(?<=\\p{L}) (dass|weil|obwohl)\\b", m -> ", " + m.group(1), "Komma vor Nebensatz"),
            typography("(?<=[^\\s·]) {2,}(?=[^\\s·])", m -> " ", "Doppeltes Leerzeichen"),
            typography(" +(?=[,;:!?]|\\.(?!\\.))", m -> "", "Leerzeichen vor Satzzeichen"),
            typography("(?<=\\p{L}),(?=\\p{L})", m -> ", ", "Leerzeichen nach Komma fehlt"),
            typography("(?<=\\p{Ll}{2})([.!?])(?=\\p{Lu}\\p{Ll})", m -> m.group(1) + " ",
                    "Leerzeichen nach Satzende fehlt"),
            typography("(?<=\\p{L}{3}[.!?] )\\p{Ll}", m -> m.group().toUpperCase(Locale.GERMAN),
                    "Satzanfang großschreiben"),
            new Rule(ProofreadFinding.Category.REPETITION,
                    Pattern.compile("(?<!,\\s)\\b(\\p{L}+)\\s+\\1\\b", FLAGS | Pattern.CASE_INSENSITIVE),
                    m -> m.group(1), "Wort doppelt"));

    private static final Pattern WORD = Pattern.compile("\\p{L}+", FLAGS);
    private static final Pattern MARKUP = Pattern.compile("\\{[^}]*}|\\[[^\\]]*]");

    /** Erzeugt das Lektorat. */
    public ScriptProofreader() {
    }

    /**
     * Prüft alle Textzeilen eines Skripts.
     *
     * @param script Skripttext
     * @return Funde, nach Zeile und Spalte sortiert
     */
    public List<ProofreadFinding> check(String script) {
        List<ProofreadFinding> findings = new ArrayList<>();
        for (DialogueLine line : DialogueLine.parse(script)) {
            String text = mask(line.text());
            for (Rule rule : RULES) {
                Matcher m = rule.pattern().matcher(text);
                while (m.find()) {
                    findings.add(new ProofreadFinding(line.line(), line.column() + m.start(), m.end() - m.start(),
                            rule.category(), rule.message(), rule.fix().apply(m.toMatchResult())));
                }
            }
            checkWords(line, text, findings);
        }
        findings.sort(Comparator.comparingInt(ProofreadFinding::line).thenComparingInt(ProofreadFinding::column));
        return findings;
    }

    private static void checkWords(DialogueLine line, String text, List<ProofreadFinding> findings) {
        Map<String, Integer> counts = new HashMap<>();
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            String word = m.group();
            String lower = word.toLowerCase(Locale.GERMAN);
            String right = correction(lower);
            if (right != null && !right.equals(lower)) {
                String fixed = Character.isUpperCase(word.charAt(0))
                        ? Character.toUpperCase(right.charAt(0)) + right.substring(1) : right;
                findings.add(new ProofreadFinding(line.line(), line.column() + m.start(), word.length(),
                        ProofreadFinding.Category.SPELLING, "Falsch geschrieben: " + word, fixed));
            }
            if (word.length() >= 5 && counts.merge(lower, 1, Integer::sum) == 3) {
                findings.add(new ProofreadFinding(line.line(), line.column() + m.start(), word.length(),
                        ProofreadFinding.Category.REPETITION, "„" + word + "“ dreimal in einer Zeile", null));
            }
        }
    }

    /** Schlägt auch gebeugte Formen ({@code seperate}, {@code Addressen}) nach. */
    private static String correction(String word) {
        String right = MISSPELLINGS.get(word);
        for (String ending : INFLECTIONS) {
            if (right == null && word.endsWith(ending)) {
                String stem = MISSPELLINGS.get(word.substring(0, word.length() - ending.length()));
                right = stem == null ? null : stem + ending;
            }
        }
        return right;
    }

    /**
     * Übernimmt den Vorschlag eines Fundes.
     *
     * @param script Skripttext, auf dem der Fund ermittelt wurde
     * @param finding Fund mit Vorschlag
     * @return geänderter Skripttext
     * @throws IllegalArgumentException wenn der Fund keinen Vorschlag hat
     */
    public String apply(String script, ProofreadFinding finding) {
        if (finding.suggestion() == null) {
            throw new IllegalArgumentException("Fund ohne Korrekturvorschlag");
        }
        int offset = 0;
        for (int i = 1; i < finding.line(); i++) {
            offset = script.indexOf('\n', offset) + 1;
        }
        int start = offset + finding.column();
        return script.substring(0, start) + finding.suggestion() + script.substring(start + finding.length());
    }

    /** Ersetzt Textmarken durch gleich lange Füllzeichen, damit Spalten erhalten bleiben. */
    private static String mask(String text) {
        Matcher m = MARKUP.matcher(text);
        StringBuilder result = new StringBuilder(text);
        while (m.find()) {
            for (int i = m.start(); i < m.end(); i++) {
                result.setCharAt(i, '·');
            }
        }
        return result.toString();
    }

    private static Rule grammar(String regex, Function<MatchResult, String> fix, String message) {
        return new Rule(ProofreadFinding.Category.GRAMMAR, Pattern.compile(regex, FLAGS), fix, message);
    }

    private static Rule typography(String regex, Function<MatchResult, String> fix, String message) {
        return new Rule(ProofreadFinding.Category.TYPOGRAPHY, Pattern.compile(regex, FLAGS), fix, message);
    }

    private static Map<String, String> pairs(String list) {
        String[] tokens = list.trim().split("\\s+");
        Map<String, String> result = new HashMap<>();
        for (int i = 0; i < tokens.length; i += 2) {
            result.put(tokens[i], tokens[i + 1].replace('_', ' '));
        }
        return Map.copyOf(result);
    }
}
