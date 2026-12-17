package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prüfung der Figurenstimme ({@code #6037}): vergleicht neue Zeilen mit dem Stil der etablierten Zeilen einer
 * Figur und begründet deutliche Abweichungen.
 *
 * <p>Stilmessung ohne Sprachmodell: Umgangssprache, gehobene Wendungen, Anrede (du/Sie/Ihr), Ausrufe sowie Satz-
 * und Wortlänge. Inhaltliche oder ironische Brüche ohne diese Merkmale werden nicht erkannt.</p>
 */
public final class CharacterVoiceChecker {

    /** Mindestzahl etablierter Zeilen, unterhalb derer nicht geurteilt wird. */
    public static final int MIN_BASELINE = 5;

    private static final double THRESHOLD = 1.0;

    private static final Set<String> SLANG = Set.of("ey", "krass", "geil", "alter", "digga", "cool", "okay", "ok",
            "nee", "nö", "jo", "hä", "mega", "voll", "chillen", "chill", "lol", "scheiße", "scheiß", "bock", "kumpel",
            "checkst", "safe", "cringe", "yo", "hey", "tschüss", "klar", "ne", "nix", "isso", "hammer");
    private static final Set<String> CONTRACTIONS = Set.of("isn", "hab", "haste", "biste", "gibts", "gehts", "is",
            "nich", "ner", "nem", "nen", "ham", "kannste", "willste", "son", "sone");
    private static final Set<String> ELEVATED = Set.of("wahrlich", "gewiss", "fürwahr", "sodann", "indes", "nunmehr",
            "gestatten", "geruhen", "vernehmt", "majestät", "wohlan", "dennoch", "gleichwohl", "hochverehrt",
            "gnädig", "gnädige", "untertänigst", "sprecht", "seht", "hört", "eure", "euer");
    private static final Set<String> DU = Set.of("du", "dich", "dir", "dein", "deine", "deinen", "deinem", "deiner");
    private static final Set<String> FORMAL = Set.of("Sie", "Ihnen", "Ihr", "Ihre", "Ihren", "Ihrem", "Ihrer",
            "Euch", "Eure", "Euer", "Euren", "Eurem", "Eurer");

    private static final Pattern WORD = Pattern.compile("[\\p{L}’']+");
    private static final Pattern MARKUP = Pattern.compile("\\{[^}]*}|\\[[^\\]]*]");

    private record Style(int words, double sentenceLength, double wordLength, List<String> slang,
                         List<String> elevated, boolean du, boolean formal, boolean shout) {
    }

    /**
     * Deutliche Abweichung einer Zeile.
     *
     * @param line beanstandete Zeile
     * @param score Stärke der Abweichung (ab 1,0 gemeldet)
     * @param reasons Begründungen
     */
    public record Deviation(String line, double score, List<String> reasons) {
    }

    private final List<Style> baseline = new ArrayList<>();
    private final Set<String> knownMarkers = new HashSet<>();

    /**
     * Erzeugt ein Stilprofil.
     *
     * @param establishedLines etablierte Zeilen der Figur
     */
    public CharacterVoiceChecker(List<String> establishedLines) {
        for (String line : establishedLines) {
            Style style = analyze(line);
            if (style.words() > 0) {
                baseline.add(style);
                knownMarkers.addAll(style.slang());
                knownMarkers.addAll(style.elevated());
            }
        }
    }

    /**
     * Prüft alle Zeilen eines Sprechers, die im neuen Skript hinzugekommen sind.
     *
     * @param established bisheriger Skripttext
     * @param updated neuer Skripttext
     * @param speaker Sprecher-Kennung
     * @return Abweichungen
     */
    public static List<Deviation> checkNewLines(String established, String updated, String speaker) {
        List<String> old = DialogueLine.parse(established).stream()
                .filter(l -> l.speaker().equals(speaker)).map(DialogueLine::text).toList();
        CharacterVoiceChecker checker = new CharacterVoiceChecker(old);
        return DialogueLine.parse(updated).stream()
                .filter(l -> l.speaker().equals(speaker) && !old.contains(l.text()))
                .map(l -> checker.check(l.text()))
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    /**
     * Prüft eine neue Zeile.
     *
     * @param line Zeile
     * @return Abweichung oder {@code null}, wenn die Zeile passt oder das Profil zu klein ist
     */
    public Deviation check(String line) {
        if (baseline.size() < MIN_BASELINE) {
            return null;
        }
        Style style = analyze(line);
        List<String> reasons = new ArrayList<>();
        double score = 0;
        List<String> slang = style.slang().stream().filter(w -> !knownMarkers.contains(w)).toList();
        if (!slang.isEmpty() && share(s -> !s.slang().isEmpty()) < 0.1) {
            score += 1.0 + 0.25 * (slang.size() - 1);
            reasons.add("Umgangssprache, die die Figur sonst nicht verwendet: " + String.join(", ", slang));
        }
        if (!style.elevated().isEmpty() && share(s -> !s.elevated().isEmpty()) < 0.1
                && share(s -> !s.slang().isEmpty()) > 0.2) {
            score += 1.0;
            reasons.add("Gehobene Wendung bei sonst lockerem Ton: " + String.join(", ", style.elevated()));
        }
        if (style.du() && share(Style::formal) >= 0.2 && share(Style::du) == 0) {
            score += 1.0;
            reasons.add("Duzt, obwohl die Figur sonst förmlich anredet");
        }
        if (style.formal() && share(Style::du) >= 0.2 && share(Style::formal) == 0) {
            score += 1.0;
            reasons.add("Redet förmlich an, obwohl die Figur sonst duzt");
        }
        if (style.shout() && share(Style::shout) < 0.05) {
            score += 0.5;
            reasons.add("Ausruf in Großbuchstaben oder gehäufte Ausrufezeichen");
        }
        double sentence = baseline.stream().mapToDouble(Style::sentenceLength).average().orElse(0);
        if (style.sentenceLength() > sentence * 2.5 || style.sentenceLength() * 3 < sentence) {
            score += 0.5;
            reasons.add(String.format(Locale.GERMAN, "Satzlänge %.0f Wörter statt üblich %.0f",
                    style.sentenceLength(), sentence));
        }
        double word = baseline.stream().mapToDouble(Style::wordLength).average().orElse(0);
        if (Math.abs(style.wordLength() - word) > 1.8) {
            score += 0.5;
            reasons.add(String.format(Locale.GERMAN, "Wortlänge %.1f Zeichen statt üblich %.1f",
                    style.wordLength(), word));
        }
        return score >= THRESHOLD ? new Deviation(line, score, List.copyOf(reasons)) : null;
    }

    private double share(java.util.function.Predicate<Style> predicate) {
        return (double) baseline.stream().filter(predicate).count() / baseline.size();
    }

    private static Style analyze(String raw) {
        String text = MARKUP.matcher(raw).replaceAll("");
        List<String> slang = new ArrayList<>();
        List<String> elevated = new ArrayList<>();
        boolean du = false;
        boolean formal = false;
        int words = 0;
        int letters = 0;
        int shouted = 0;
        boolean sentenceStart = true;
        int previousEnd = 0;
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            String word = m.group();
            String between = text.substring(previousEnd, m.start());
            sentenceStart |= between.indexOf('.') >= 0 || between.indexOf('!') >= 0 || between.indexOf('?') >= 0;
            previousEnd = m.end();
            String lower = word.toLowerCase(Locale.GERMAN);
            words++;
            letters += word.length();
            if (SLANG.contains(lower) || CONTRACTIONS.contains(lower) || word.indexOf('\'') >= 0
                    || word.indexOf('’') >= 0) {
                slang.add(lower);
            }
            if (ELEVATED.contains(lower)) {
                elevated.add(lower);
            }
            du |= DU.contains(lower);
            // „Sie“ am Satzanfang ist meist die dritte Person.
            formal |= FORMAL.contains(word) && !(sentenceStart && (word.equals("Sie") || word.startsWith("Ihr")));
            if (word.length() > 3 && word.equals(word.toUpperCase(Locale.GERMAN))) {
                shouted++;
            }
            sentenceStart = false;
        }
        int sentences = Math.max(1, (int) Pattern.compile("[.!?…]+").matcher(text).results().count());
        return new Style(words, (double) words / sentences, words == 0 ? 0 : (double) letters / words, slang,
                elevated, du, formal, shouted > 0 || text.contains("!!"));
    }
}
