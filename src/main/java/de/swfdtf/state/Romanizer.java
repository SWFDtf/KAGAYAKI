package de.swfdtf.state;

import java.util.HashMap;
import java.util.Map;

/**
 * Lesespur in lateinischer Schrift für Lernende ({@code #2767}): Kana nach Hepburn, Hangul Silbe für Silbe nach
 * der Revidierten Romanisierung (ohne Lautangleichung). Wortgrenzen kommen aus den Leerzeichen des Skripts und
 * der Interpunktion; Kanji bleiben stehen.
 */
public final class Romanizer {

    private static final Map<String, String> KANA = new HashMap<>();

    static {
        String[] rows = {"あいうえお", "a i u e o", "かきくけこ", "ka ki ku ke ko", "さしすせそ", "sa shi su se so",
            "たちつてと", "ta chi tsu te to", "なにぬねの", "na ni nu ne no", "はひふへほ", "ha hi fu he ho",
            "まみむめも", "ma mi mu me mo", "やゆよ", "ya yu yo", "らりるれろ", "ra ri ru re ro", "わをん", "wa o n",
            "がぎぐげご", "ga gi gu ge go", "ざじずぜぞ", "za ji zu ze zo", "だぢづでど", "da ji zu de do",
            "ばびぶべぼ", "ba bi bu be bo", "ぱぴぷぺぽ", "pa pi pu pe po", "ぁぃぅぇぉゔ", "a i u e o vu"};
        for (int r = 0; r < rows.length; r += 2) {
            String[] latin = rows[r + 1].split(" ");
            for (int i = 0; i < latin.length; i++) {
                KANA.put(rows[r].substring(i, i + 1), latin[i]);
            }
        }
        for (String first : new String[] {"き", "し", "ち", "に", "ひ", "み", "り", "ぎ", "じ", "ぢ", "び", "ぴ"}) {
            String stem = KANA.get(first).substring(0, KANA.get(first).length() - 1);
            String glide = stem.equals("sh") || stem.equals("ch") || stem.equals("j") ? "" : "y";
            KANA.put(first + "ゃ", stem + glide + "a");
            KANA.put(first + "ゅ", stem + glide + "u");
            KANA.put(first + "ょ", stem + glide + "o");
        }
        String[] foreign = {"ふぁ", "fa", "ふぃ", "fi", "ふぇ", "fe", "ふぉ", "fo", "てぃ", "ti", "でぃ", "di", "しぇ", "she",
            "じぇ", "je", "ちぇ", "che", "うぃ", "wi", "うぇ", "we", "うぉ", "wo"};
        for (int i = 0; i < foreign.length; i += 2) {
            KANA.put(foreign[i], foreign[i + 1]);
        }
    }

    private static final String[] LEAD = {"g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj",
        "ch", "k", "t", "p", "h"};
    private static final String[] VOWEL = {"a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe",
        "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i"};
    private static final String[] TAIL = {"", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "p",
        "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t"};

    private Romanizer() {
    }

    /**
     * Ob der Text Kana oder Hangul enthält.
     *
     * @param text Text
     * @return {@code true}, wenn es etwas zu umschreiben gibt
     */
    public static boolean applies(String text) {
        return text.codePoints().anyMatch(c -> c >= 0x3041 && c <= 0x30FA || c >= 0xAC00 && c <= 0xD7A3);
    }

    /**
     * Umschreibt Kana und Hangul.
     *
     * @param text Dialogzeile
     * @return Lesespur; leer, wenn nichts umzuschreiben ist
     */
    public static String romanize(String text) {
        if (!applies(text)) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        // Partikeln は, へ, を als eigenes Wort werden wa, e, o gelesen.
        String[] words = text.strip().split("(?<=[、。！？])[ \\u3000]*|[ \\u3000]+");
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            String bare = word.replaceAll("[、。！？]+$", "");
            String particle = bare.equals("は") ? "wa" : bare.equals("へ") ? "e" : null;
            out.append(particle != null ? particle + punctuation(word.substring(bare.length())) : word(word));
        }
        return out.toString();
    }

    private static String punctuation(String marks) {
        return marks.replace("、", ",").replace("。", ".").replace("！", "!").replace("？", "?");
    }

    private static String word(String word) {
        StringBuilder out = new StringBuilder();
        boolean doubled = false;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c >= 0xAC00 && c <= 0xD7A3) {
                int index = c - 0xAC00;
                out.append(LEAD[index / 588]).append(VOWEL[index % 588 / 28]).append(TAIL[index % 28]);
                continue;
            }
            String kana = hiragana(c);
            if (kana.equals("っ")) {
                doubled = true;
                continue;
            }
            if (c == 'ー' && !out.isEmpty()) {
                out.append(out.charAt(out.length() - 1));
                continue;
            }
            String latin = i + 1 < word.length() ? KANA.get(kana + hiragana(word.charAt(i + 1))) : null;
            if (latin != null) {
                i++;
            } else {
                latin = KANA.get(kana);
            }
            if (latin == null) {
                out.append(punctuation(String.valueOf(c)));
                doubled = false;
                continue;
            }
            if (doubled) {
                out.append(latin.startsWith("ch") ? 't' : latin.charAt(0));
                doubled = false;
            }
            // ん vor Vokal oder y: Apostroph trennt die Silben.
            if (out.length() > 0 && out.charAt(out.length() - 1) == 'n' && i > 0 && hiragana(word.charAt(i - 1))
                    .equals("ん") && "aiueoy".indexOf(latin.charAt(0)) >= 0) {
                out.append('\'');
            }
            out.append(latin);
        }
        return out.toString();
    }

    private static String hiragana(char c) {
        return String.valueOf(c >= 0x30A1 && c <= 0x30F6 ? (char) (c - 0x60) : c);
    }
}
