package de.swfdtf.ui;

import de.swfdtf.graphics.StyledTextLayout;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Textwidget für Furigana/Pinyin ({@code #1884}), Markup {@code {ruby:漢|かん}}. Zeilen mit Lesehilfe erhalten
 * zusätzliche Kopfhöhe; Satz und Zeichnen übernimmt {@link StyledTextLayout}.
 */
public class RubyAnnotationRenderer extends TextWidget {

    // Nur Kanji-Basis mit Kana-Lesung, damit [variable] und Text in eckigen Klammern unberührt bleiben.
    private static final Pattern BRACKET = Pattern.compile(
            "\\[([\\p{IsHan}々]+)\\|([\\p{IsHiragana}\\p{IsKatakana}ー]+)]");

    /**
     * Wandelt die Untertitel-Kurzform {@code [漢字|かんじ]} in Ruby-Markup um ({@code #2083}).
     *
     * @param text Text mit Kurzform
     * @return Text mit {@code {ruby:…|…}}
     */
    public static String fromBrackets(String text) {
        return BRACKET.matcher(text).replaceAll("{ruby:$1|$2}");
    }

    /**
     * Erzeugt das Widget.
     *
     * @param markup Text mit Ruby-Markup
     */
    public RubyAnnotationRenderer(String markup) {
        super(markup);
    }

    /**
     * Platzierte Lesehilfen.
     *
     * @return je Basis-Glyphfolge eine zentrierte Anmerkung
     */
    public List<StyledTextLayout.RubyLayout> annotations() {
        return getLayout().getRubyLayouts();
    }
}
