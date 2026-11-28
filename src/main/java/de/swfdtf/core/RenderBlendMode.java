package de.swfdtf.core;

/**
 * Mischmodus für Zeichenbefehle eines {@link RenderCommandBuffer} ({@code #5423}).
 *
 * <p>Alle Farben gelten als vormultipliziert (Premultiplied Alpha), passend zu {@code RenderPipeline2D}.</p>
 */
public enum RenderBlendMode {
    /** Quelle ersetzt das Ziel. */
    REPLACE,
    /** {@code dst = src + dst · (1 − srcA)}. */
    PREMULTIPLIED_ALPHA,
    /** {@code dst = src + dst}. */
    ADDITIVE
}
