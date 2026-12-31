package de.swfdtf.ui;

import de.swfdtf.audio.ForcedAligner;

import java.util.List;

/**
 * Untertitel mit Wort-für-Wort-Farbwischer ({@code #2129}) nach den Zeitmarken des Forced Alignment.
 */
public final class KaraokeCaption extends TextWidget {

    private final List<ForcedAligner.WordSpan> words;
    private final String line;
    private final String colorHex;

    /**
     * Erzeugt den Untertitel.
     *
     * @param words    Wörter mit Start und Ende
     * @param colorHex Farbe bereits gesprochener Zeichen
     */
    public KaraokeCaption(List<ForcedAligner.WordSpan> words, String colorHex) {
        super(String.join(" ", words.stream().map(ForcedAligner.WordSpan::text).toList()));
        this.words = List.copyOf(words);
        this.line = getText();
        this.colorHex = colorHex;
    }

    /**
     * Zahl der eingefärbten Zeichen zu einem Zeitpunkt; innerhalb eines Worts wächst sie gleichmäßig.
     *
     * @param seconds Wiedergabezeit
     * @return Zeichen ab Zeilenanfang
     */
    public int filledCharacters(double seconds) {
        int start = 0;
        int filled = 0;
        for (ForcedAligner.WordSpan word : words) {
            if (seconds >= word.endSec()) {
                filled = start + word.text().length();
            } else if (seconds > word.startSec()) {
                double part = (seconds - word.startSec()) / (word.endSec() - word.startSec());
                filled = start + (int) Math.floor(part * word.text().length() + 1e-9);
            }
            start += word.text().length() + 1;
        }
        return filled;
    }

    /**
     * Färbt die Zeile für die Wiedergabezeit.
     *
     * @param seconds Wiedergabezeit
     */
    public void showAt(double seconds) {
        int filled = filledCharacters(seconds);
        setText(filled == 0 ? line
                : "{color=" + colorHex + "}" + line.substring(0, filled) + "{/color}" + line.substring(filled));
    }
}
