package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Regelbasierte deutsche Grapheme-zu-Phonem-Umsetzung und Silbentrennung ({@code #2044}).
 *
 * <p>Der Regelsatz deckt Digraphen/Trigraphen (sch, ch, ck, ng, nk, ph, qu, tz, tsch, ie, ei, eu/äu, au), Umlaute,
 * Dehnungs-h, s-Stimmhaftigkeit, Auslautverhärtung, Schwa-Endungen (-e, -en, -er) und die Kurz-/Langvokal-Regel
 * (Vokal vor mehreren Konsonanten ist kurz) ab. Ausnahmewörter (Fremdwörter, Eigennamen) werden nicht erkannt.
 * Diphthonge werden in zwei Phoneme zerlegt.</p>
 */
public final class GermanG2p {

    /**
     * Ein Wort mit Phonemen.
     *
     * @param text     Schreibweise (kleingeschrieben)
     * @param phonemes Phonemfolge
     */
    public record Word(String text, List<Phoneme> phonemes) { }

    private GermanG2p() {
    }

    /**
     * Wandelt einen Text in Wörter mit Phonemfolgen. Satzzeichen trennen Wörter.
     *
     * @param text Dialogtext
     * @return Wörter in Textreihenfolge
     */
    public static List<Word> convert(String text) {
        List<Word> words = new ArrayList<>();
        for (String raw : text.toLowerCase(Locale.GERMAN).split("[^a-zäöüß]+")) {
            if (!raw.isEmpty()) {
                words.add(new Word(raw, convertWord(raw)));
            }
        }
        return words;
    }

    private static boolean isVowelChar(char c) {
        return "aeiouäöüy".indexOf(c) >= 0;
    }

    /** Zahl der Konsonantenlaute nach Position {@code i} bis zum nächsten Vokal (Digraphen zählen einfach). */
    private static int consonantsAfter(String w, int i) {
        int n = 0;
        int k = i;
        while (k < w.length() && !isVowelChar(w.charAt(k))) {
            String r = w.substring(k);
            k += r.startsWith("sch") ? 3 : r.startsWith("ch") || r.startsWith("ph") ? 2 : 1;
            n++;
        }
        return n;
    }

    private static List<Phoneme> convertWord(String w) {
        List<Phoneme> out = new ArrayList<>();
        int i = 0;
        int n = w.length();
        while (i < n) {
            char c = w.charAt(i);
            String rest = w.substring(i);
            if (rest.startsWith("tsch")) {
                out.add(Phoneme.T);
                out.add(Phoneme.SH);
                i += 4;
            } else if (rest.startsWith("sch")) {
                out.add(Phoneme.SH);
                i += 3;
            } else if (rest.startsWith("chs")) {
                out.add(Phoneme.K);
                out.add(Phoneme.S);
                i += 3;
            } else if (rest.startsWith("ch")) {
                boolean back = i > 0 && "aou".indexOf(w.charAt(i - 1)) >= 0;
                out.add(back ? Phoneme.CH_BACK : Phoneme.CH_FRONT);
                i += 2;
            } else if (rest.startsWith("ck")) {
                out.add(Phoneme.K);
                i += 2;
            } else if (rest.startsWith("ph")) {
                out.add(Phoneme.F);
                i += 2;
            } else if (rest.startsWith("qu")) {
                out.add(Phoneme.K);
                out.add(Phoneme.V);
                i += 2;
            } else if (rest.startsWith("ng")) {
                out.add(Phoneme.NG);
                i += 2;
            } else if (rest.startsWith("nk")) {
                out.add(Phoneme.NG);
                out.add(Phoneme.K);
                i += 2;
            } else if (rest.startsWith("tz")) {
                out.add(Phoneme.T);
                out.add(Phoneme.S);
                i += 2;
            } else if (rest.startsWith("ie")) {
                out.add(Phoneme.I);
                i += 2;
            } else if (rest.startsWith("ei") || rest.startsWith("ai")) {
                out.add(Phoneme.A);
                out.add(Phoneme.IKURZ);
                i += 2;
            } else if (rest.startsWith("eu") || rest.startsWith("äu")) {
                out.add(Phoneme.OKURZ);
                out.add(Phoneme.YKURZ);
                i += 2;
            } else if (rest.startsWith("au")) {
                out.add(Phoneme.A);
                out.add(Phoneme.UKURZ);
                i += 2;
            } else if (i > 0 && c == w.charAt(i - 1) && !isVowelChar(c)) {
                i++;
            } else if (c == 'h' && i > 0 && isVowelChar(w.charAt(i - 1))) {
                i++;
            } else if (c == 'e' && i == n - 1 && n > 1) {
                out.add(Phoneme.SCHWA);
                i++;
            } else if (c == 'e' && rest.equals("en") && n > 2) {
                out.add(Phoneme.SCHWA);
                out.add(Phoneme.N);
                i += 2;
            } else if (c == 'e' && rest.equals("er") && n > 2) {
                out.add(Phoneme.VOCALIC_R);
                i += 2;
            } else if (isVowelChar(c)) {
                boolean shortVowel = consonantsAfter(w, i + 1) >= 2;
                out.add(vowel(c, shortVowel));
                i++;
            } else {
                consonant(w, i, out);
                i++;
            }
        }
        return out;
    }

    private static Phoneme vowel(char c, boolean shortVowel) {
        return switch (c) {
            case 'a' -> Phoneme.A;
            case 'e' -> shortVowel ? Phoneme.EPS : Phoneme.E;
            case 'i' -> shortVowel ? Phoneme.IKURZ : Phoneme.I;
            case 'o' -> shortVowel ? Phoneme.OKURZ : Phoneme.O;
            case 'u' -> shortVowel ? Phoneme.UKURZ : Phoneme.U;
            case 'ä' -> Phoneme.EPS;
            case 'ö' -> shortVowel ? Phoneme.OEKURZ : Phoneme.OE;
            default -> shortVowel ? Phoneme.YKURZ : Phoneme.Y;
        };
    }

    private static void consonant(String w, int i, List<Phoneme> out) {
        char c = w.charAt(i);
        int n = w.length();
        boolean beforeVowel = i + 1 < n && isVowelChar(w.charAt(i + 1));
        // b/d/g vor l/r + Vokal bleiben Teil des Onsets und damit stimmhaft (Auslautverhärtung entfällt).
        boolean onsetCluster = i + 2 < n && (w.charAt(i + 1) == 'l' || w.charAt(i + 1) == 'r')
                && isVowelChar(w.charAt(i + 2));
        boolean voicedContext = beforeVowel || onsetCluster;
        switch (c) {
            case 'b' -> out.add(!voicedContext ? Phoneme.P : Phoneme.B);
            case 'd' -> out.add(!voicedContext ? Phoneme.T : Phoneme.D);
            case 'g' -> out.add(!voicedContext ? Phoneme.K : Phoneme.G);
            case 'p' -> out.add(Phoneme.P);
            case 't' -> out.add(Phoneme.T);
            case 'k', 'c' -> out.add(Phoneme.K);
            case 'f', 'v' -> out.add(Phoneme.F);
            case 'w' -> out.add(Phoneme.V);
            case 's' -> {
                if (i == 0 && n > 2 && (w.charAt(1) == 'p' || w.charAt(1) == 't')) {
                    out.add(Phoneme.SH);
                } else {
                    out.add(beforeVowel ? Phoneme.Z : Phoneme.S);
                }
            }
            case 'ß' -> out.add(Phoneme.S);
            case 'z' -> {
                out.add(Phoneme.T);
                out.add(Phoneme.S);
            }
            case 'x' -> {
                out.add(Phoneme.K);
                out.add(Phoneme.S);
            }
            case 'j' -> out.add(Phoneme.J);
            case 'h' -> out.add(Phoneme.H);
            case 'm' -> out.add(Phoneme.M);
            case 'n' -> out.add(Phoneme.N);
            case 'l' -> out.add(Phoneme.L);
            case 'r' -> out.add(beforeVowel ? Phoneme.R : Phoneme.VOCALIC_R);
            default -> { }
        }
    }

    /**
     * Teilt die Phonemfolge eines Wortes in Silben (Onset-Maximierung mit einfacher Onset-Liste).
     *
     * @param phonemes Phonemfolge eines Wortes
     * @return Silbengrenzen als Startindizes der Silben (erste ist 0), leer bei Wort ohne Vokal
     */
    public static List<Integer> syllableStarts(List<Phoneme> phonemes) {
        List<Integer> nuclei = new ArrayList<>();
        for (int i = 0; i < phonemes.size(); i++) {
            if (phonemes.get(i).isVowel()) {
                boolean second = i > 0 && phonemes.get(i - 1).isVowel() && isDiphthongPair(phonemes, i - 1);
                if (!second) {
                    nuclei.add(i);
                }
            }
        }
        List<Integer> starts = new ArrayList<>();
        if (nuclei.isEmpty()) {
            return starts;
        }
        starts.add(0);
        for (int k = 1; k < nuclei.size(); k++) {
            int prevEnd = nuclei.get(k - 1) + (isDiphthongPair(phonemes, nuclei.get(k - 1)) ? 2 : 1);
            int nucleus = nuclei.get(k);
            int clusterLen = nucleus - prevEnd;
            int onset = clusterLen <= 1 ? clusterLen : (validOnset(phonemes, nucleus - 2) ? 2 : 1);
            starts.add(nucleus - onset);
        }
        return starts;
    }

    private static boolean isDiphthongPair(List<Phoneme> p, int i) {
        if (i + 1 >= p.size()) {
            return false;
        }
        Phoneme a = p.get(i);
        Phoneme b = p.get(i + 1);
        return (a == Phoneme.A && (b == Phoneme.IKURZ || b == Phoneme.UKURZ))
                || (a == Phoneme.OKURZ && b == Phoneme.YKURZ);
    }

    private static boolean validOnset(List<Phoneme> p, int i) {
        Phoneme a = p.get(i);
        Phoneme b = p.get(i + 1);
        boolean liquid = b == Phoneme.L || b == Phoneme.R;
        boolean obstruent = a.isStop() || a == Phoneme.F;
        boolean sh = a == Phoneme.SH && (b == Phoneme.P || b == Phoneme.T || b == Phoneme.K || b == Phoneme.M
                || b == Phoneme.N || b == Phoneme.L || b == Phoneme.V);
        return obstruent && liquid || sh;
    }
}
