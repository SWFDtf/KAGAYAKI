package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Fallback-Kette aus beliebigen Schriften ({@code #1935}): die erste ist die Hauptschrift, die Rolle jeder weiteren
 * folgt aus ihrem Inhalt (Farbglyphen, Han, Arabisch). Auswahl je Grapheme-Cluster, Formung und Bidi übernimmt
 * {@link FontCascadeResolver}.
 *
 * <p>Die Engine liefert keine Schriften mit: Zeichen, die keine Schrift der Kette kennt, meldet {@link #missing}.
 * Farbglyphen dekodiert {@link ColorGlyphDecoder} (COLR, CBDT, sbix; COLRv1 nur teilweise).</p>
 */
public final class UnicodeFallbackFontChain {

    private final FontCascadeResolver resolver;

    /**
     * Baut die Kette.
     *
     * @param fonts Schriften in Reihenfolge des Vorrangs, mindestens eine
     * @throws IllegalArgumentException bei leerer Liste
     */
    public UnicodeFallbackFontChain(List<OpenTypeFontFile> fonts) {
        List<FontCascadeResolver.FontSlot> slots = new ArrayList<>();
        for (OpenTypeFontFile font : Objects.requireNonNull(fonts, "fonts")) {
            FontCascadeResolver.Role role = slots.isEmpty() ? FontCascadeResolver.Role.PRIMARY : role(font);
            slots.add(FontCascadeResolver.FontSlot.of(role, "font" + slots.size(), font));
        }
        this.resolver = new FontCascadeResolver(slots);
    }

    private static FontCascadeResolver.Role role(OpenTypeFontFile font) {
        if (font.hasTable("COLR") || font.hasTable("CBDT") || font.hasTable("sbix")) {
            return FontCascadeResolver.Role.EMOJI;
        }
        if (font.glyphForCodepoint(0x4E00) != 0 || font.glyphForCodepoint(0x3042) != 0
                || font.glyphForCodepoint(0xAC00) != 0) {
            return FontCascadeResolver.Role.CJK;
        }
        return font.glyphForCodepoint(0x0627) != 0 ? FontCascadeResolver.Role.ARABIC
                : FontCascadeResolver.Role.PRIMARY;
    }

    /**
     * Liefert den Resolver der Kette, etwa zum Zeichnen mit {@link ColorTextBatch}.
     *
     * @return Resolver
     */
    public FontCascadeResolver resolver() {
        return resolver;
    }

    /**
     * Setzt eine Zeile, jedes Zeichen in der ersten passenden Schrift.
     *
     * @param text      Text
     * @param pixelSize Schriftgröße in Pixeln
     * @return Layout
     */
    public FontCascadeResolver.Layout layout(String text, float pixelSize) {
        return resolver.layout(text, pixelSize);
    }

    /**
     * Zeichen, für die keine Schrift der Kette eine Glyphe hat (sonst erschiene {@code □}).
     *
     * @param text Text
     * @return fehlende Codepoints ohne Wiederholungen
     */
    public int[] missing(String text) {
        return text.codePoints()
                .filter(cp -> Character.getType(cp) != Character.FORMAT && (cp < 0xFE00 || cp > 0xFE0F))
                .filter(cp -> resolver.chain().stream().allMatch(s -> s.font().glyphForCodepoint(cp) == 0))
                .distinct()
                .toArray();
    }
}
