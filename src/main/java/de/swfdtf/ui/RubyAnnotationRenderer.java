package de.swfdtf.ui;

import de.swfdtf.graphics.StyledTextLayout;

import java.util.List;

/**
 * Textwidget für Furigana/Pinyin ({@code #1884}), Markup {@code {ruby:漢|かん}}. Zeilen mit Lesehilfe erhalten
 * zusätzliche Kopfhöhe; Satz und Zeichnen übernimmt {@link StyledTextLayout}.
 */
public class RubyAnnotationRenderer extends TextWidget {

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
