package de.swfdtf.platform;

import java.util.EnumSet;
import java.util.Set;

/**
 * Unveränderliche Laufzeit-Fähigkeitsmatrix, beim Start über eine {@link Probe} abgefragt ({@code #5425}).
 *
 * @param multithreading     echte Hintergrund-Threads verfügbar
 * @param floatRenderTargets Float-Render-Targets ({@code RGBA16F}) farbrenderbar
 * @param writableStorage    persistenter Schreibzugriff auf {@code user://}
 * @param cursor             Mauszeiger vorhanden
 * @param maxTextureSize     maximale Texturkantenlänge in Pixeln
 */
public record PlatformCapabilities(
        boolean multithreading,
        boolean floatRenderTargets,
        boolean writableStorage,
        boolean cursor,
        int maxTextureSize
) {

    /** Von OpenGL ES 3.0 garantierte Mindest-Texturgröße. */
    public static final int MIN_TEXTURE_SIZE = 2048;
    /** Texturgröße, ab der {@link Feature#LARGE_TEXTURES} als unterstützt gilt. */
    public static final int LARGE_TEXTURE_SIZE = 8192;

    /** Einzeln abschaltbares Merkmal. */
    public enum Feature {
        /** Hintergrund-Threads. */
        MULTITHREADING,
        /** Float-Render-Targets. */
        FLOAT_RENDER_TARGETS,
        /** Persistenter Schreibzugriff. */
        WRITABLE_STORAGE,
        /** Mauszeiger. */
        CURSOR,
        /** Texturen ab {@link #LARGE_TEXTURE_SIZE}. */
        LARGE_TEXTURES
    }

    /** Abfrage-Schnittstelle, die ein Backend beim Start beantwortet. */
    public interface Probe {

        /**
         * Hintergrund-Threads verfügbar.
         *
         * @return Ergebnis
         */
        boolean multithreading();

        /**
         * Float-Render-Targets verfügbar.
         *
         * @return Ergebnis
         */
        boolean floatRenderTargets();

        /**
         * Persistenter Schreibzugriff verfügbar.
         *
         * @return Ergebnis
         */
        boolean writableStorage();

        /**
         * Mauszeiger vorhanden.
         *
         * @return Ergebnis
         */
        boolean cursor();

        /**
         * Maximale Texturgröße.
         *
         * @return Kantenlänge in Pixeln
         */
        int maxTextureSize();
    }

    /**
     * Validiert die Werte.
     *
     * @param multithreading     echte Hintergrund-Threads verfügbar
     * @param floatRenderTargets Float-Render-Targets farbrenderbar
     * @param writableStorage    persistenter Schreibzugriff
     * @param cursor             Mauszeiger vorhanden
     * @param maxTextureSize     maximale Texturkantenlänge (mindestens {@link #MIN_TEXTURE_SIZE})
     */
    public PlatformCapabilities {
        if (maxTextureSize < MIN_TEXTURE_SIZE) {
            throw new IllegalArgumentException("maxTextureSize < " + MIN_TEXTURE_SIZE + ": " + maxTextureSize);
        }
    }

    /**
     * Fragt alle Fähigkeiten genau einmal ab; eine zu kleine Texturgröße wird auf {@link #MIN_TEXTURE_SIZE}
     * angehoben.
     *
     * @param probe Abfrage
     * @return unveränderliche Matrix
     */
    public static PlatformCapabilities probe(Probe probe) {
        return new PlatformCapabilities(probe.multithreading(), probe.floatRenderTargets(), probe.writableStorage(),
                probe.cursor(), Math.max(MIN_TEXTURE_SIZE, probe.maxTextureSize()));
    }

    /**
     * Matrix mit allen Merkmalen (typischer Desktop).
     *
     * @return volle Matrix
     */
    public static PlatformCapabilities full() {
        return new PlatformCapabilities(true, true, true, true, 16384);
    }

    /**
     * Prüft ein Merkmal.
     *
     * @param feature Merkmal
     * @return {@code true}, wenn verfügbar
     */
    public boolean supports(Feature feature) {
        return switch (feature) {
            case MULTITHREADING -> multithreading;
            case FLOAT_RENDER_TARGETS -> floatRenderTargets;
            case WRITABLE_STORAGE -> writableStorage;
            case CURSOR -> cursor;
            case LARGE_TEXTURES -> maxTextureSize >= LARGE_TEXTURE_SIZE;
        };
    }

    /**
     * Kopie mit einem abgeschalteten Merkmal (Simulation einer Einschränkung).
     *
     * @param feature abzuschaltendes Merkmal
     * @return eingeschränkte Matrix
     */
    public PlatformCapabilities without(Feature feature) {
        return new PlatformCapabilities(
                multithreading && feature != Feature.MULTITHREADING,
                floatRenderTargets && feature != Feature.FLOAT_RENDER_TARGETS,
                writableStorage && feature != Feature.WRITABLE_STORAGE,
                cursor && feature != Feature.CURSOR,
                feature == Feature.LARGE_TEXTURES ? Math.min(maxTextureSize, MIN_TEXTURE_SIZE) : maxTextureSize);
    }

    /**
     * Alle nicht verfügbaren Merkmale.
     *
     * @return Menge der fehlenden Merkmale
     */
    public Set<Feature> missingFeatures() {
        Set<Feature> missing = EnumSet.noneOf(Feature.class);
        for (Feature feature : Feature.values()) {
            if (!supports(feature)) {
                missing.add(feature);
            }
        }
        return missing;
    }
}
