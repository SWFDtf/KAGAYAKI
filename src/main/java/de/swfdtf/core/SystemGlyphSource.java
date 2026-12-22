package de.swfdtf.core;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Liefert eine Systemschrift für Glyphen, die keine Projektschrift abdeckt ({@code #5503}).
 *
 * <p>Die Implementierung liegt in {@code de.swfdtf.platform} und wird beim Start einmal per
 * {@link #install(SystemGlyphSource)} registriert; {@code graphics} fragt sie nur ab.</p>
 */
@FunctionalInterface
public interface SystemGlyphSource {

    /**
     * Sucht eine Systemschrift mit sichtbarem Glyph.
     *
     * @param codepoint Unicode-Codepoint
     * @return Schriftdatei oder leer
     */
    Optional<Path> fontFor(int codepoint);

    /**
     * Registriert die prozessweite Quelle.
     *
     * @param source Quelle oder {@code null} zum Entfernen
     */
    static void install(SystemGlyphSource source) {
        Holder.current = source;
    }

    /**
     * Liefert die registrierte Quelle.
     *
     * @return Quelle oder leer
     */
    static Optional<SystemGlyphSource> installed() {
        return Optional.ofNullable(Holder.current);
    }

    /** Ablage der registrierten Quelle. */
    final class Holder {
        private static volatile SystemGlyphSource current;

        private Holder() {
        }
    }
}
