package de.swfdtf.ui;

import java.util.List;
import java.util.Map;

/**
 * Format-neutrales Datenmodell gestalteter Untertitel ({@code #2046}): Ergebnis von {@link AssSubtitleParser}
 * (ASS/SSA) und {@link TtmlSubtitleParser} (TTML), Eingabe für {@link StyledSubtitleRenderer}.
 *
 * <p>Alle Längen sind in den Koordinaten der Skriptauflösung ({@link #playResX()} x {@link #playResY()});
 * Farben sind {@code 0xAARRGGBB} (Alpha {@code 255} = deckend, also bereits in die übliche Richtung gewandelt;
 * ASS speichert die Transparenz invertiert).</p>
 *
 * @param playResX              Breite der Skriptauflösung
 * @param playResY              Höhe der Skriptauflösung
 * @param scaledBorderAndShadow {@code true}: Kontur und Schatten skalieren mit der Zielauflösung
 * @param wrapStyle             ASS-{@code WrapStyle} ({@code 0..3}; {@code 2} = kein automatischer Umbruch)
 * @param styles                benannte Stile
 * @param cues                  Ereignisse in Dateireihenfolge
 */
public record SubtitleTrack(int playResX, int playResY, boolean scaledBorderAndShadow, int wrapStyle,
                            Map<String, Style> styles, List<Cue> cues) {

    /**
     * Kopiert die Collections defensiv.
     *
     * @param playResX              Breite der Skriptauflösung
     * @param playResY              Höhe der Skriptauflösung
     * @param scaledBorderAndShadow Kontur-/Schatten-Skalierung
     * @param wrapStyle             Umbruchstil
     * @param styles                Stile
     * @param cues                  Ereignisse
     */
    public SubtitleTrack {
        styles = Map.copyOf(styles);
        cues = List.copyOf(cues);
    }

    /**
     * Stil eines Ereignisses.
     *
     * @param name         Stilname
     * @param fontName     Schriftname
     * @param fontSize     Schriftgröße in Skript-Pixeln
     * @param primary      Füllfarbe
     * @param secondary    Karaoke-Farbe vor der Hervorhebung
     * @param outlineColor Konturfarbe
     * @param backColor    Schattenfarbe
     * @param bold         fett
     * @param italic       kursiv
     * @param underline    unterstrichen
     * @param strikeOut    durchgestrichen
     * @param scaleX       horizontale Skalierung in Prozent
     * @param scaleY       vertikale Skalierung in Prozent
     * @param spacing      zusätzlicher Zeichenabstand in Skript-Pixeln
     * @param outline      Konturbreite in Skript-Pixeln
     * @param shadow       Schattenversatz in Skript-Pixeln
     * @param alignment    Ziffernblock-Ausrichtung {@code 1..9}
     * @param marginL      linker Rand
     * @param marginR      rechter Rand
     * @param marginV      vertikaler Rand
     */
    public record Style(String name, String fontName, float fontSize, int primary, int secondary,
                        int outlineColor, int backColor, boolean bold, boolean italic, boolean underline,
                        boolean strikeOut, float scaleX, float scaleY, float spacing, float outline,
                        float shadow, int alignment, int marginL, int marginR, int marginV) {
    }

    /** Karaoke-Art einer Silbe. */
    public enum KaraokeKind {
        /** Kein Karaoke. */
        NONE,
        /** {@code \k}: Silbe springt zu Beginn auf die Füllfarbe. */
        K,
        /** {@code \kf}/{@code \K}: Füllfarbe läuft während der Silbe von links nach rechts durch. */
        KF,
        /** {@code \ko}: wie {@code \k}, aber die Kontur erscheint erst zu Beginn der Silbe. */
        KO
    }

    /**
     * Animierte Änderung ({@code \t}); {@code null}-Felder bleiben unberührt.
     *
     * @param startMs      Beginn relativ zum Ereignisbeginn
     * @param endMs        Ende relativ zum Ereignisbeginn
     * @param accel        Beschleunigungsexponent ({@code 1} = linear)
     * @param primary      Ziel-Füllfarbe
     * @param outlineColor Ziel-Konturfarbe
     * @param fontSize     Ziel-Schriftgröße
     * @param outline      Ziel-Konturbreite
     * @param shadow       Ziel-Schattenversatz
     */
    public record Transform(long startMs, long endMs, float accel, Integer primary, Integer outlineColor,
                            Float fontSize, Float outline, Float shadow) {
    }

    /**
     * Zusammenhängender Text mit einheitlicher Gestaltung.
     *
     * @param text          Text ohne Steuerzeichen ({@code \h} als {@code U+00A0})
     * @param fontSize      Schriftgröße in Skript-Pixeln
     * @param bold          fett
     * @param italic        kursiv
     * @param underline     unterstrichen
     * @param strikeOut     durchgestrichen
     * @param scaleX        horizontale Skalierung in Prozent
     * @param scaleY        vertikale Skalierung in Prozent
     * @param spacing       Zeichenabstand in Skript-Pixeln
     * @param primary       Füllfarbe
     * @param secondary     Karaoke-Farbe vor der Hervorhebung
     * @param outlineColor  Konturfarbe
     * @param backColor     Schattenfarbe
     * @param outline       Konturbreite in Skript-Pixeln
     * @param shadow        Schattenversatz in Skript-Pixeln
     * @param gradient      Vier-Ecken-Verlauf {@code {oben links, oben rechts, unten links, unten rechts}}
     *                      ({@code \1vc}) oder {@code null}
     * @param karaoke       Karaoke-Art
     * @param karaokeStart  Silbenbeginn relativ zum Ereignisbeginn
     * @param karaokeLength Silbendauer
     * @param transforms    Animationen in Reihenfolge ihres Auftretens
     */
    public record Span(String text, float fontSize, boolean bold, boolean italic, boolean underline,
                       boolean strikeOut, float scaleX, float scaleY, float spacing, int primary, int secondary,
                       int outlineColor, int backColor, float outline, float shadow, int[] gradient,
                       KaraokeKind karaoke, long karaokeStart, long karaokeLength, List<Transform> transforms) {

        /**
         * Kopiert die Transformationsliste und den Verlauf defensiv.
         *
         * @param text          Text
         * @param fontSize      Schriftgröße
         * @param bold          fett
         * @param italic        kursiv
         * @param underline     unterstrichen
         * @param strikeOut     durchgestrichen
         * @param scaleX        horizontale Skalierung
         * @param scaleY        vertikale Skalierung
         * @param spacing       Zeichenabstand
         * @param primary       Füllfarbe
         * @param secondary     Karaoke-Farbe
         * @param outlineColor  Konturfarbe
         * @param backColor     Schattenfarbe
         * @param outline       Konturbreite
         * @param shadow        Schattenversatz
         * @param gradient      Verlauf oder {@code null}
         * @param karaoke       Karaoke-Art
         * @param karaokeStart  Silbenbeginn
         * @param karaokeLength Silbendauer
         * @param transforms    Animationen
         */
        public Span {
            transforms = List.copyOf(transforms);
            gradient = gradient == null ? null : gradient.clone();
        }

        /**
         * Liefert eine Kopie mit anderem Text (für Zeilenumbruch).
         *
         * @param newText neuer Text
         * @return Kopie
         */
        public Span withText(String newText) {
            return new Span(newText, fontSize, bold, italic, underline, strikeOut, scaleX, scaleY, spacing, primary,
                    secondary, outlineColor, backColor, outline, shadow, gradient, karaoke, karaokeStart,
                    karaokeLength, transforms);
        }
    }

    /**
     * Bewegung ({@code \move}).
     *
     * @param x1      Startpunkt X
     * @param y1      Startpunkt Y
     * @param x2      Endpunkt X
     * @param y2      Endpunkt Y
     * @param startMs Bewegungsbeginn relativ zum Ereignisbeginn
     * @param endMs   Bewegungsende relativ zum Ereignisbeginn ({@code <= startMs}: ganze Dauer)
     */
    public record Move(float x1, float y1, float x2, float y2, long startMs, long endMs) {
    }

    /**
     * Ein Untertitel-Ereignis.
     *
     * @param layer      Ebene (höhere Ebenen liegen oben)
     * @param startMs    Beginn in Millisekunden
     * @param endMs      Ende in Millisekunden (ausschließlich)
     * @param styleName  Stilname
     * @param alignment  Ziffernblock-Ausrichtung {@code 1..9}
     * @param marginL    linker Rand in Skript-Pixeln
     * @param marginR    rechter Rand in Skript-Pixeln
     * @param marginV    vertikaler Rand in Skript-Pixeln
     * @param posX       feste X-Position ({@code \pos}) oder {@code null}
     * @param posY       feste Y-Position oder {@code null}
     * @param move       Bewegung oder {@code null}
     * @param fadeInMs   Einblenddauer
     * @param fadeOutMs  Ausblenddauer
     * @param wrapWidth  Umbruchbreite in Skript-Pixeln bei fester Position oder {@code 0} (Ränder gelten)
     * @param lines      Zeilen ({@code \N}) mit ihren Spans
     */
    public record Cue(int layer, long startMs, long endMs, String styleName, int alignment, int marginL,
                      int marginR, int marginV, Float posX, Float posY, Move move, long fadeInMs, long fadeOutMs,
                      float wrapWidth, List<List<Span>> lines) {

        /**
         * Kopiert die Zeilenlisten defensiv.
         *
         * @param layer     Ebene
         * @param startMs   Beginn
         * @param endMs     Ende
         * @param styleName Stilname
         * @param alignment Ausrichtung
         * @param marginL   linker Rand
         * @param marginR   rechter Rand
         * @param marginV   vertikaler Rand
         * @param posX      feste X-Position
         * @param posY      feste Y-Position
         * @param move      Bewegung
         * @param fadeInMs  Einblenddauer
         * @param fadeOutMs Ausblenddauer
         * @param wrapWidth Umbruchbreite
         * @param lines     Zeilen
         */
        public Cue {
            List<List<Span>> copy = new java.util.ArrayList<>(lines.size());
            for (List<Span> line : lines) {
                copy.add(List.copyOf(line));
            }
            lines = List.copyOf(copy);
        }

        /**
         * Liefert, ob das Ereignis eine feste Position trägt ({@code \pos} oder {@code \move}) und deshalb
         * keiner Kollisionsvermeidung unterliegt.
         *
         * @return {@code true} bei fester Position
         */
        public boolean isPositioned() {
            return posX != null || move != null;
        }
    }
}
