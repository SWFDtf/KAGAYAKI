package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Morsezeichen als Ton und Blink-Ereignisse ({@code #2167}): Punkt 1, Strich 3, Pausen 1, 3 und 7 Einheiten; eine
 * Einheit sind {@code 1,2 / WPM} Sekunden.
 */
public final class MorseEncoder {

    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String[] CODES = {".-", "-...", "-.-.", "-..", ".", "..-.", "--.", "....", "..", ".---",
        "-.-", ".-..", "--", "-.", "---", ".--.", "--.-", ".-.", "...", "-", "..-", "...-", ".--", "-..-", "-.--",
        "--..", "-----", ".----", "..---", "...--", "....-", ".....", "-....", "--...", "---..", "----."};

    private MorseEncoder() {
    }

    /**
     * Ein Leuchten oder Tönen.
     *
     * @param start    Beginn in Sekunden
     * @param duration Dauer in Sekunden
     */
    public record Blink(double start, double duration) {
    }

    /**
     * Zeitplan eines Textes; unbekannte Zeichen werden ausgelassen.
     *
     * @param text Text
     * @param wpm  Wörter je Minute
     * @return Ton-Abschnitte in Zeitfolge
     */
    public static List<Blink> schedule(String text, double wpm) {
        double unit = 1.2 / wpm;
        List<Blink> blinks = new ArrayList<>();
        int at = 0;
        int gap = 0;
        for (char c : text.toUpperCase(Locale.ROOT).toCharArray()) {
            int index = LETTERS.indexOf(c);
            if (index < 0) {
                gap = c == ' ' && !blinks.isEmpty() ? 7 : gap;
                continue;
            }
            at += gap;
            String code = CODES[index];
            for (int i = 0; i < code.length(); i++) {
                int length = code.charAt(i) == '.' ? 1 : 3;
                at += i > 0 ? 1 : 0;
                blinks.add(new Blink(at * unit, length * unit));
                at += length;
            }
            gap = 3;
        }
        return blinks;
    }

    /**
     * Rendert den Mithörton mit 5 ms Rampen.
     *
     * @param blinks     Zeitplan
     * @param hz         Tonhöhe
     * @param sampleRate Abtastrate in Hz
     * @return Mono-Signal
     */
    public static float[] render(List<Blink> blinks, double hz, int sampleRate) {
        double end = blinks.isEmpty() ? 0 : blinks.getLast().start() + blinks.getLast().duration();
        float[] out = new float[(int) Math.round(end * sampleRate)];
        int ramp = sampleRate / 200;
        for (Blink blink : blinks) {
            int from = (int) Math.round(blink.start() * sampleRate);
            int length = (int) Math.round(blink.duration() * sampleRate);
            for (int i = 0; i < length && from + i < out.length; i++) {
                double envelope = Math.min(1.0, Math.min(i, length - 1 - i) / (double) ramp);
                out[from + i] = (float) (0.5 * envelope * Math.sin(2 * Math.PI * hz * i / sampleRate));
            }
        }
        return out;
    }
}
