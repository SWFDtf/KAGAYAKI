package de.swfdtf.graphics;

import java.util.List;
import java.util.Objects;

/**
 * SPI für OpenType-Textformung ({@code #2622}). Ergebnisse entsprechen dem HarfBuzz-Modell:
 * je Glyphe eine {@code hb_glyph_info_t}-artige Glyph-ID plus Cluster (UTF-16-Index des ersten Zeichens
 * im Cluster) und eine {@code hb_glyph_position_t}-artige Position (Vorschub/Offset in Font-Einheiten).
 * Die Glyphen liegen wie bei HarfBuzz in visueller Reihenfolge vor (RTL-Läufe also gespiegelt).
 */
public interface TextShaper {

    /** Laufrichtung eines Shaping-Laufs. */
    enum Direction {
        /** Links nach rechts. */
        LTR,
        /** Rechts nach links. */
        RTL
    }

    /**
     * Geformte Glyphe (entspricht {@code hb_glyph_info_t} + {@code hb_glyph_position_t}).
     *
     * @param glyphId  Glyph-ID in der Schrift
     * @param cluster  Cluster-ID (UTF-16-Index im Eingabetext)
     * @param xAdvance horizontaler Vorschub (Font-Einheiten)
     * @param yAdvance vertikaler Vorschub (Font-Einheiten)
     * @param xOffset  horizontaler Zeichenversatz (Font-Einheiten)
     * @param yOffset  vertikaler Zeichenversatz (Font-Einheiten)
     */
    record ShapedGlyph(int glyphId, int cluster, int xAdvance, int yAdvance, int xOffset, int yOffset) {
    }

    /**
     * Ergebnis eines Shaping-Laufs.
     *
     * @param glyphs    Glyphen in visueller Reihenfolge
     * @param script    verwendetes OpenType-Skript-Tag (z. B. {@code latn}, {@code arab}, {@code dev2})
     * @param direction Laufrichtung
     */
    record ShapedRun(List<ShapedGlyph> glyphs, String script, Direction direction) {
        /**
         * Validiert und kopiert die Glyphenliste.
         *
         * @param glyphs    Glyphen
         * @param script    Skript-Tag
         * @param direction Richtung
         */
        public ShapedRun {
            glyphs = List.copyOf(glyphs);
            Objects.requireNonNull(script, "script");
            Objects.requireNonNull(direction, "direction");
        }

        /**
         * Liefert die Summe aller Vorschübe.
         *
         * @return Gesamtbreite in Font-Einheiten
         */
        public int totalAdvance() {
            return glyphs.stream().mapToInt(ShapedGlyph::xAdvance).sum();
        }

        /**
         * Liefert die Glyph-IDs in visueller Reihenfolge.
         *
         * @return Glyph-IDs
         */
        public int[] glyphIds() {
            return glyphs.stream().mapToInt(ShapedGlyph::glyphId).toArray();
        }

        /**
         * Liefert die Cluster-IDs in visueller Reihenfolge.
         *
         * @return Cluster-IDs
         */
        public int[] clusters() {
            return glyphs.stream().mapToInt(ShapedGlyph::cluster).toArray();
        }
    }

    /**
     * Formt einen Textlauf.
     *
     * @param text      Eingabetext (ein Skript, eine Richtung)
     * @param script    OpenType-Skript-Tag oder {@code null} für automatische Erkennung
     * @param direction Richtung oder {@code null} für die Standardrichtung des Skripts
     * @return geformter Lauf
     */
    ShapedRun shape(String text, String script, Direction direction);

    /**
     * Formt einen Text unter zusätzlicher OpenType-Feature-Steuerung ({@code #2649}).
     *
     * <p>Die Standardimplementierung ignoriert die Feature-Menge und delegiert an
     * {@link #shape(String, String, Direction)}; Shaper mit Feature-Unterstützung überschreiben sie.</p>
     *
     * @param text      Eingabetext
     * @param script    OpenType-Skript-Tag oder {@code null} für automatische Erkennung
     * @param direction Laufrichtung oder {@code null} für die Skript-Standardrichtung
     * @param features  zu aktivierende/deaktivierende Features
     * @return visuell geordneter Lauf
     */
    default ShapedRun shape(String text, String script, Direction direction, FontFeatureSet features) {
        return shape(text, script, direction);
    }

    /**
     * Liefert den Namen des Backends (z. B. {@code harfbuzz} oder {@code opentype-java-reference}).
     *
     * @return Backend-Name
     */
    String backendName();
}
