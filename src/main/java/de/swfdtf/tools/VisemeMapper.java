package de.swfdtf.tools;

import de.swfdtf.audio.ForcedAlignment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Mundstellungen je Sprachaufnahme aus Text und Wort-Zeitstempeln ({@code #2790}). Die Wortanfänge werden
 * unverändert übernommen; über die Länge der Aufnahme summiert sich deshalb keine Abweichung.
 */
public final class VisemeMapper {

    /** Mundstellungen. */
    public enum Viseme {
        /** wie in „Vater“. */
        A,
        /** wie in „See“, auch ä. */
        E,
        /** wie in „nie“, auch y. */
        I,
        /** wie in „Ofen“, auch ö. */
        O,
        /** wie in „Uhr“, auch ü und w im Englischen. */
        U,
        /** geschlossene Lippen: m, b, p. */
        M,
        /** Ruhe und übrige Konsonanten. */
        REST
    }

    /**
     * Ein Schlüsselbild.
     *
     * @param seconds Zeit ab Aufnahmebeginn
     * @param viseme Mundstellung ab dieser Zeit
     */
    public record Keyframe(double seconds, Viseme viseme) {
    }

    private static final String[] KANA = {"あかさたなはまやらわがざだばぱゃぁ", "えけせてねへめれげぜでべぺぇ",
        "いきしちにひみりぎじぢびぴぃ", "おこそとのほもよろをごぞどぼぽょぉ", "うくすつぬふむゆるぐずづぶぷゅぅ"};
    private static final Viseme[] KANA_VISEMES = {Viseme.A, Viseme.E, Viseme.I, Viseme.O, Viseme.U};

    private VisemeMapper() {
    }

    /**
     * Berechnet die Kurve einer Aufnahme.
     *
     * @param plain Dialogtext ohne Auszeichnungen
     * @param words Wort-Zeitstempel
     * @param language Sprachcode, z. B. {@code de}, {@code en}, {@code ja} (Kana)
     * @return Schlüsselbilder nur bei Wechseln; leer, wenn Text und Wörter nicht zusammenpassen
     */
    public static List<Keyframe> map(String plain, List<ForcedAlignment.Word> words, String language) {
        double[] times = ForcedAlignment.charTimes(plain, words);
        List<Keyframe> frames = new ArrayList<>();
        if (times == null) {
            return frames;
        }
        boolean english = language.startsWith("en");
        for (int i = 0; i < plain.length(); i++) {
            Viseme viseme = of(plain.charAt(i), english);
            if (viseme == null) {
                continue;
            }
            if (frames.isEmpty() || frames.get(frames.size() - 1).viseme() != viseme) {
                frames.add(new Keyframe(times[i], viseme));
            }
        }
        if (!frames.isEmpty() && frames.get(frames.size() - 1).viseme() != Viseme.REST) {
            frames.add(new Keyframe(times[plain.length() - 1] + 0.08, Viseme.REST));
        }
        return frames;
    }

    /** {@code null} für Zeichen ohne eigene Bewegung (kleines っ, Dehnungsstrich). */
    private static Viseme of(char raw, boolean english) {
        char c = Character.toLowerCase(raw);
        if (c >= 'ァ' && c <= 'ヶ') {
            c -= 'ァ' - 'ぁ';
        }
        for (int i = 0; i < KANA.length; i++) {
            if (KANA[i].indexOf(c) >= 0) {
                return KANA_VISEMES[i];
            }
        }
        return switch (c) {
            case 'a', 'à', 'á', 'â' -> Viseme.A;
            case 'e', 'ä', 'é', 'è', 'ê' -> Viseme.E;
            case 'i', 'y', 'í', 'î' -> Viseme.I;
            case 'o', 'ö', 'ó', 'ô' -> Viseme.O;
            case 'u', 'ü', 'ú', 'û' -> Viseme.U;
            case 'm', 'b', 'p' -> Viseme.M;
            case 'w' -> english ? Viseme.U : Viseme.REST;
            case 'っ', 'ー' -> null;
            default -> Viseme.REST;
        };
    }

    /**
     * Kurve als JSON.
     *
     * @param frames Schlüsselbilder
     * @return JSON
     */
    public static String toJson(List<Keyframe> frames) {
        return frames.stream().map(f -> String.format(Locale.ROOT, "{\"t\": %.3f, \"viseme\": \"%s\"}",
                f.seconds(), f.viseme())).collect(Collectors.joining(", ", "[", "]"));
    }
}
