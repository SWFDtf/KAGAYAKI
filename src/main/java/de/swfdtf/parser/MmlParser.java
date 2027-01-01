package de.swfdtf.parser;

import java.util.ArrayList;
import java.util.List;

/**
 * Parser für Music Macro Language ({@code #2075}): {@code t} Tempo, {@code o} Oktave, {@code l}
 * Standardlänge, {@code v} Lautstärke (0–15), {@code a}–{@code g} mit {@code +}/{@code #}/{@code -},
 * {@code r} Pause, {@code >}/{@code <} Oktave wechseln, {@code .} Punktierung.
 */
public final class MmlParser {

    /**
     * Ein Ton.
     *
     * @param startSeconds Beginn
     * @param seconds      Dauer
     * @param note         MIDI-Note
     * @param velocity     Anschlag 0–1
     */
    public record Note(double startSeconds, double seconds, int note, float velocity) {
    }

    /** Fehler mit Spaltenangabe. */
    public static final class MmlException extends IllegalArgumentException {
        private static final long serialVersionUID = 1L;

        /** Spalte ab 1. */
        private final int column;

        MmlException(String message, int column) {
            super(message + " (column " + column + ")");
            this.column = column;
        }

        /**
         * Fehlerstelle.
         *
         * @return Spalte ab 1
         */
        public int column() {
            return column;
        }
    }

    private static final int[] SEMITONES = {9, 11, 0, 2, 4, 5, 7};

    private final String text;
    private int pos;

    private MmlParser(String text) {
        this.text = text;
    }

    /**
     * Übersetzt eine Notenfolge.
     *
     * @param mml Text, etwa {@code t120 o4 l8 cdefg>c}
     * @return Töne in Spielreihenfolge
     * @throws MmlException bei ungültigen Zeichen oder Werten
     */
    public static List<Note> parse(String mml) {
        return new MmlParser(mml).run();
    }

    private List<Note> run() {
        List<Note> notes = new ArrayList<>();
        int tempo = 120;
        int octave = 4;
        int length = 4;
        int volume = 12;
        double time = 0;
        while (pos < text.length()) {
            int start = pos;
            char c = Character.toLowerCase(text.charAt(pos++));
            if (Character.isWhitespace(c) || c == '|') {
                continue;
            }
            switch (c) {
                case 't' -> tempo = value(start, "tempo", 20, 400);
                case 'o' -> octave = value(start, "octave", 0, 8);
                case 'l' -> length = value(start, "length", 1, 64);
                case 'v' -> volume = value(start, "volume", 0, 15);
                case '>' -> octave = checkOctave(octave + 1, start);
                case '<' -> octave = checkOctave(octave - 1, start);
                case 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'r' -> {
                    int shift = 0;
                    if (c != 'r' && pos < text.length() && "+#-".indexOf(text.charAt(pos)) >= 0) {
                        shift = text.charAt(pos++) == '-' ? -1 : 1;
                    }
                    int own = digitsFollow() ? value(start, "length", 1, 64) : length;
                    double seconds = 240.0 / tempo / own;
                    for (double add = seconds / 2; pos < text.length() && text.charAt(pos) == '.'; add /= 2) {
                        seconds += add;
                        pos++;
                    }
                    if (c != 'r') {
                        notes.add(new Note(time, seconds, (octave + 1) * 12 + SEMITONES[c - 'a'] + shift,
                                volume / 15f));
                    }
                    time += seconds;
                }
                default -> throw new MmlException("Unknown token '" + c + "'", start + 1);
            }
        }
        return notes;
    }

    private boolean digitsFollow() {
        return pos < text.length() && Character.isDigit(text.charAt(pos));
    }

    private int value(int start, String what, int min, int max) {
        int from = pos;
        while (digitsFollow()) {
            pos++;
        }
        if (from == pos || pos - from > 4) {
            throw new MmlException("Missing or oversized " + what, start + 1);
        }
        int value = Integer.parseInt(text.substring(from, pos));
        if (value < min || value > max) {
            throw new MmlException("Invalid " + what + " " + value, start + 1);
        }
        return value;
    }

    private static int checkOctave(int octave, int start) {
        if (octave < 0 || octave > 8) {
            throw new MmlException("Octave out of range", start + 1);
        }
        return octave;
    }
}
